#!/usr/bin/env python3
"""Baseline of EXP-AVAIL-02: the lms-books that was supplied, before the Outbox (ISSUE-27 / #56). Standard library only.

Two instances, each with its own database, that copy the catalogue to each other through RabbitMQ: the write goes to
PostgreSQL and then straight to the broker (dual write), and each instance listens on an anonymous queue. One new book
per second goes to instance 1 while the broker is killed and kept down; afterwards the databases are compared.

Usage: baseline_dual_write.py [--repetition N] [--image I] [--fault-seconds 40] [--keep]
Needs the environment of env-up.sh running, only to log in (the services share the JWT key).
"""
import argparse
import csv
import json
import subprocess
import threading
import time
import urllib.error
import urllib.request
from pathlib import Path

from scenario import docker, iso

PREFIX = "lmsavail-dualwrite"
NET = PREFIX + "-net"
PORT = 8120


def isbn13(seed: int, n: int) -> str:
    digits = f"978{seed:05d}{n:04d}"
    return digits + str((10 - sum(int(d) * (3 if i % 2 else 1) for i, d in enumerate(digits)) % 10) % 10)


def books(db: str) -> set:
    return set(docker("exec", PREFIX + "-postgres", "psql", "-U", "postgres", "-d", db, "-At", "-c", "SELECT isbn FROM book").split())


def wait(what: str, cond, timeout: float) -> None:
    end = time.time() + timeout
    while time.time() < end:
        try:
            if cond():
                return
        except (OSError, RuntimeError):
            pass
        time.sleep(0.5)
    raise TimeoutError(what)


def http(method: str, url: str, body: bytes, headers: dict, timeout: float = 30) -> tuple:
    req = urllib.request.Request(url, data=body, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            return r.status, r.headers
    except urllib.error.HTTPError as ex:
        return ex.code, ex.headers
    except OSError:
        return 0, {}


def up(image: str, init: Path) -> None:
    down()
    docker("network", "create", NET)
    docker("run", "-d", "--name", PREFIX + "-postgres", "--network", NET, "--network-alias", "postgres_in_lms_network",
           "-e", "POSTGRES_PASSWORD=password", "-v", f"{init}:/docker-entrypoint-initdb.d:ro", "postgres:16.6")
    docker("run", "-d", "--name", PREFIX + "-rabbitmq", "--hostname", "rabbitmq", "--network", NET,
           "--network-alias", "rabbitmq_in_lms_network", "rabbitmq:3.13.7-management")
    wait("databases", lambda: "books_2" in docker("exec", PREFIX + "-postgres", "psql", "-U", "postgres", "-At", "-c",
                                                  "SELECT datname FROM pg_database"), 60)
    wait("broker", broker_answers, 90)
    for n in (1, 2):
        docker("run", "-d", "--name", f"{PREFIX}-books{n}", "--network", NET, "-p", f"{PORT + n}:8080",
               "-e", f"SPRING_PROFILES_ACTIVE=instance{n},bootstrap", "-e", "SERVER_PORT=8080",
               "-e", f"SPRING_DATASOURCE_URL=jdbc:postgresql://postgres_in_lms_network:5432/books_{n}",
               "-e", "SPRING_RABBITMQ_HOST=rabbitmq_in_lms_network",
               "-e", "JAVA_TOOL_OPTIONS=-Xmx200m -XX:+UseSerialGC -XX:TieredStopAtLevel=1", image)
    wait("the two instances", lambda: len(books("books_1")) >= 10 and len(books("books_2")) >= 10, 120)
    time.sleep(5)


def broker_answers() -> bool:
    docker("exec", PREFIX + "-rabbitmq", "bash", "-c", "</dev/tcp/127.0.0.1/5672")
    return True


def down() -> None:
    docker("rm", "-f", "-v", *(f"{PREFIX}-{s}" for s in ("books1", "books2", "rabbitmq", "postgres")), check=False)
    docker("network", "rm", NET, check=False)


def main() -> None:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--repetition", type=int, default=1)
    p.add_argument("--image", default="ghcr.io/rafaelbrandao04/lms-books:2.0.2-16fae28")
    p.add_argument("--gateway", default="http://localhost:8110")
    p.add_argument("--fault-seconds", type=int, default=40)
    p.add_argument("--keep", action="store_true", help="leave the containers running")
    a = p.parse_args()
    here = Path(__file__).resolve().parent
    code, headers = http("POST", a.gateway + "/api/public/login",
                         json.dumps({"username": "maria@gmail.com", "password": "Mariaroberta!123"}).encode(),
                         {"Content-Type": "application/json"})
    if code != 200:
        raise SystemExit("No login: run env-up.sh first")
    token = headers["Authorization"].removeprefix("Bearer ").strip()
    up(a.image, here.parents[1] / "infra" / "postgres-init")

    start = time.time()
    run_dir = here / "results" / (time.strftime("%Y%m%d-%H%M%S", time.gmtime(start)) + f"_broker-down-dual-write_r{a.repetition}")
    run_dir.mkdir(parents=True)
    seed = int(start / 10) % 100000
    events, writes, threads = [], [], []

    def mark(event: str, detail: str) -> float:
        now = time.time()
        events.append((iso(now), event, detail))
        print(f"[avail] {iso(now)} event {event}: {detail}", flush=True)
        return now

    def create(n: int) -> None:
        isbn, b, t0 = isbn13(seed, n), "lmsavailability", time.time()
        fields = {"title": f"Dual write {seed} {n}", "genre": "Infantil", "authors": "1", "description": "Availability campaign"}
        body = "".join(f'--{b}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n' for k, v in fields.items()) + f"--{b}--\r\n"
        status, _ = http("PUT", f"http://localhost:{PORT + 1}/api/books/{isbn}", body.encode(),
                         {"Authorization": "Bearer " + token, "Content-Type": f"multipart/form-data; boundary={b}"})
        writes.append({"sent": t0, "isbn": isbn, "status": status, "ms": round((time.time() - t0) * 1000, 1)})

    stop = threading.Event()

    def traffic() -> None:
        n, t0 = 0, time.time()
        while not stop.wait(max(0.0, t0 + n - time.time())):
            t = threading.Thread(target=create, args=(n,))
            t.start()
            threads.append(t)
            n += 1

    gen = threading.Thread(target=traffic)
    gen.start()
    time.sleep(15)
    injected = mark("fault_injected", f"RabbitMQ killed and kept down for {a.fault_seconds} s")
    docker("kill", PREFIX + "-rabbitmq")
    time.sleep(max(0.0, injected + a.fault_seconds - time.time()))
    docker("start", PREFIX + "-rabbitmq")
    wait("broker", broker_answers, 90)
    back = mark("dependency_back", "RabbitMQ accepts connections again")
    time.sleep(30)
    stop.set()
    gen.join()
    for t in threads:
        t.join()
    time.sleep(10)

    db1, db2 = books("books_1"), books("books_2")
    for w in writes:
        w["window"] = "before" if w["sent"] < injected else "during" if w["sent"] < back else "after"
        w["in_books_1"], w["in_books_2"] = w["isbn"] in db1, w["isbn"] in db2
    writes.sort(key=lambda w: w["sent"])
    with (run_dir / "writes.csv").open("w", newline="", encoding="utf-8") as fh:
        out = csv.DictWriter(fh, fieldnames=list(writes[0]))
        out.writeheader()
        out.writerows({**w, "sent": iso(w["sent"])} for w in writes)
    with (run_dir / "events.csv").open("w", newline="", encoding="utf-8") as fh:
        csv.writer(fh).writerows([("timestamp_utc", "event", "detail"), *events])
    rows = {}
    for window in ("before", "during", "after"):
        sel = [w for w in writes if w["window"] == window]
        ok = [w for w in sel if 200 <= w["status"] < 300]
        rows[window] = {"writes": len(sel), "confirmed": len(ok), "confirmed_missing_in_books_2": sum(not w["in_books_2"] for w in ok),
                        "failed_but_committed": sum(w["in_books_1"] for w in sel if w not in ok),
                        "max_ms": max(w["ms"] for w in sel)}
    result = {"scenario": "broker-down-dual-write", "image": a.image,
              "image_id": docker("image", "inspect", "--format", "{{.Id}}", a.image), "repetition": a.repetition,
              "commit": subprocess.run(["git", "rev-parse", "HEAD"], capture_output=True, text=True, cwd=here).stdout.strip(),
              "broker_down_s": round(back - injected, 1), "windows": rows}
    (run_dir / "result.json").write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(rows, indent=2))
    if not a.keep:
        down()


if __name__ == "__main__":
    main()
