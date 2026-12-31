#!/usr/bin/env python3
"""Faults and measurements of the availability campaign (ISSUE-27 / #56, C-AVAIL). Standard library only.

  scenario.py inject  <scenario> --run-dir D ...   provokes one failure or update under traffic and waits for the end
  scenario.py analyze <scenario> --run-dir D ...   after the traffic stops: operations.csv, criteria.csv, result.json

run-availability.sh calls both on the stack of the preliminary runs (stack.yml), and run-official.sh with
"--layout environment" on a copy of infra/environments: one PostgreSQL per service, lms-lendings, two gateways. The instants go to events.csv in the format of campaigns/common/mark-event.sh, so
summarize-run.py computes TTD and TTR from them.
"""
from __future__ import annotations

import argparse
import csv
import datetime as dt
import json
import subprocess
import threading
import time
import urllib.error
import urllib.request
from collections import Counter
from pathlib import Path

APPS = ("authnusers", "readers", "books-command", "books-query")
OPERATION_OF = {"books-query": "catalog_read", "books-command": "book_create", "readers": "readers_read",
                "authnusers": "login", "lendings": "lending_write"}
OPERATIONS = ("catalog_read", "book_create", "readers_read", "login")
UTC = dt.timezone.utc
# Names in infra/environments/stack.yml of what stack.yml calls otherwise
ENVIRONMENT_NAMES = {"traefik": "gateway", "mongo": "mongo-books"}
DATABASES = ("books_1", "users_1", "readers_1", "lendings_1")
LIBRARIAN = {"username": "maria@gmail.com", "password": "Mariaroberta!123"}


def iso(ts: float) -> str:
    return dt.datetime.fromtimestamp(ts, UTC).isoformat(timespec="milliseconds").replace("+00:00", "Z")


def instant(text: str) -> float:
    return dt.datetime.fromisoformat(text.replace("Z", "+00:00")).timestamp()


def docker(*args: str, check: bool = True, timeout: int = 60) -> str:
    res = subprocess.run(["docker", *args], capture_output=True, text=True, encoding="utf-8", timeout=timeout)
    if check and res.returncode != 0:
        raise RuntimeError(f"docker {' '.join(args)}: {res.stderr.strip()}")
    return res.stdout.strip()


class Run:
    def __init__(self, a: argparse.Namespace):
        self.a = a
        self.dir = Path(a.run_dir)
        self.stack = a.stack
        self.env = a.layout == "environment"
        self.apps = APPS + (("lendings",) if self.env else ())
        self.operations = OPERATIONS + (("lending_write",) if self.env else ())
        self.gateways = 0
        self.facts: dict = {}
        self._stop = threading.Event()
        self._threads: list[threading.Thread] = []
        self._events_proc: subprocess.Popen | None = None

    # --- events and observation -------------------------------------------------------------------------------------
    def mark(self, event: str, detail: str = "") -> float:
        now = time.time()
        path = self.dir / "events.csv"
        new = not path.exists()
        with path.open("a", newline="", encoding="utf-8") as fh:
            w = csv.writer(fh)
            if new:
                w.writerow(["timestamp_utc", "event", "detail"])
            w.writerow([iso(now), event, detail])
        print(f"[avail] {iso(now)} event {event}{': ' + detail if detail else ''}", flush=True)
        return now

    def observe(self) -> None:
        """Docker events of the stack, and every change in the servers that the gateway considers UP."""
        self._events_proc = subprocess.Popen(
            ["docker", "events", "--filter", "type=container", "--filter", "type=service", "--format", "{{json .}}"],
            stdout=subprocess.PIPE, text=True, encoding="utf-8")
        for target in (self._docker_events, self._gateway_servers):
            t = threading.Thread(target=target, daemon=True)
            t.start()
            self._threads.append(t)

    def _docker_events(self) -> None:
        with (self.dir / "platform-events.csv").open("w", newline="", encoding="utf-8") as fh:
            w = csv.writer(fh)
            w.writerow(["timestamp_utc", "type", "action", "name", "detail"])
            for line in self._events_proc.stdout:
                e = json.loads(line)
                attrs = e["Actor"].get("Attributes", {})
                name, action = attrs.get("name", ""), e["Action"]
                if not name.startswith(self.stack + "_") or action.startswith("exec_"):
                    continue
                detail = "; ".join(f"{k}={v}" for k, v in attrs.items()
                                   if k in ("exitCode", "signal") or k.startswith(("updatestate", "replicas")))
                w.writerow([iso(e["timeNano"] / 1e9), e["Type"], action, name, detail])
                fh.flush()

    def servers(self) -> dict[str, tuple[int, int, int]] | None:
        """{service: (servers UP, servers known, servers UP)} as the gateway sees them, or None when the gateway is down.
        With several gateways: UP in the one that sees the fewest, known, UP in the one that sees the most."""
        if self.env:
            try:
                with urllib.request.urlopen(self.a.traefik_api, timeout=4) as r:
                    views = json.load(r)
            except (OSError, ValueError):
                views = []
            self.gateways = len(views)
            if not views:
                return None
            out = {}
            for s in self.apps:
                up = [sum(v.get(s, {}).values()) for v in views]
                out[s] = (min(up), max(len(v.get(s, {})) for v in views), max(up))
            return out
        try:
            with urllib.request.urlopen(self.a.traefik_api + "/api/http/services", timeout=2) as r:
                services = json.load(r)
        except (OSError, ValueError):
            # Docker Desktop can take minutes to forward the port of the API again after the gateway restarted, while
            # the gateway already serves: ask inside the container
            try:
                services = json.loads(docker("exec", self.containers("traefik")[0], "wget", "-qO-", "-T", "2",
                                             "http://localhost:8080/api/http/services"))
            except (RuntimeError, IndexError, ValueError):
                return None
        out = {s: (0, 0, 0) for s in APPS}
        for svc in services:
            name = svc.get("name", "").split("@")[0]
            if name in out:
                status = svc.get("serverStatus") or {}
                up = sum(1 for v in status.values() if v == "UP")
                out[name] = (up, len(status), up)
        return out

    def _gateway_servers(self) -> None:
        last = object()
        with (self.dir / "gateway-servers.csv").open("w", newline="", encoding="utf-8") as fh:
            w = csv.writer(fh)
            w.writerow(["timestamp_utc", "gateway_api"] + [f"{s}_{k}" for s in self.apps for k in ("up", "known")])
            while not self._stop.is_set():
                now = self.servers()
                if (now, self.gateways) != last:
                    last = (now, self.gateways)
                    answer = "no answer" if now is None else f"{self.gateways} gateway(s)" if self.env else "ok"
                    w.writerow([iso(time.time()), answer]
                               + ([""] * 2 * len(self.apps) if now is None else [v for s in self.apps for v in now[s][:2]]))
                    fh.flush()
                self._stop.wait(0.25)

    def stop_observing(self) -> None:
        self._stop.set()
        self._events_proc.terminate()
        for t in self._threads:
            t.join(timeout=5)

    # --- Docker helpers ---------------------------------------------------------------------------------------------
    def svc(self, name: str) -> str:
        return f"{self.stack}_{ENVIRONMENT_NAMES.get(name, name) if self.env else name}"

    def containers(self, name: str, every: bool = False) -> list[str]:
        out = docker("ps", "-q", *(["-a"] if every else []), "--filter",
                     f"label=com.docker.swarm.service.name={self.svc(name)}")
        return out.split()

    def healthy(self, name: str) -> int:
        out = docker("ps", "-q", "--filter", f"label=com.docker.swarm.service.name={self.svc(name)}",
                     "--filter", "health=healthy")
        return len(out.split())

    def update_state(self, name: str) -> str:
        return docker("service", "inspect", "--format", "{{if .UpdateStatus}}{{.UpdateStatus.State}}{{end}}", self.svc(name))

    def wait(self, what: str, cond, timeout: float, every: float = 0.25) -> float:
        """The timeouts only stop a run that hangs. In an environment each replica is watched for UPDATE_SOAK."""
        timeout *= 4 if self.env else 1
        end = time.time() + timeout
        while time.time() < end:
            if cond():
                return time.time()
            time.sleep(every)
        raise TimeoutError(f"{what} not seen in {timeout:.0f} s")

    def up(self, name: str, most: bool = False) -> int:
        """Replicas UP in the gateway: with several, in the one that sees the fewest, or the most."""
        s = self.servers()
        return -1 if s is None else s[name][2 if most else 0]

    def psql(self, db: str, sql: str) -> list[list[str]]:
        server, user = ("postgres-" + db.removesuffix("_1"), "lms") if self.env else ("postgres", "postgres")
        out = docker("exec", self.containers(server)[0], "psql", "-U", user, "-d", db, "-At", "-F", "\t", "-c", sql)
        return [line.split("\t") for line in out.splitlines() if line]

    def mongosh(self, script: str) -> str:
        # The password stays inside the container
        shell = (["bash", "-c", 'mongosh --quiet -u lms -p "$(cat /run/secrets/mongo_password)" --authenticationDatabase admin '
                  'books_query --eval "$1"', "mongosh"] if self.env else ["mongosh", "--quiet", "books_query", "--eval"])
        return docker("exec", self.containers("mongo")[0], *shell, script)

    def token(self) -> str:
        _, headers, _ = self.call("POST", "/api/public/login", LIBRARIAN)
        return headers["Authorization"].removeprefix("Bearer ").strip()

    def call(self, method: str, path: str, body=None, token: str | None = None, content_type: str = "application/json"):
        req = urllib.request.Request(self.a.gateway + path, method=method,
                                     data=body if body is None or isinstance(body, bytes) else json.dumps(body).encode())
        req.add_header("Content-Type", content_type)
        if token:
            req.add_header("Authorization", "Bearer " + token)
        try:
            with urllib.request.urlopen(req, timeout=10) as r:
                return r.status, r.headers, r.read()
        except urllib.error.HTTPError as ex:
            return ex.code, ex.headers, ex.read()

    # --- scenarios --------------------------------------------------------------------------------------------------
    def replica_kill(self) -> None:
        """EXP-AVAIL-01: docker kill (SIGKILL) of one replica."""
        t = self.a.target
        n = self.up(t)
        victim = self.containers(t)[0]
        self.mark("fault_injected", f"docker kill of 1 of {n} replicas of {t}")
        docker("kill", victim)
        self.wait("replica out of the gateway", lambda: 0 <= self.up(t, most=True) < n, 60)
        self.mark("fault_detected", f"the gateway stopped using the dead replica of {t}")
        self.wait("replica replaced", lambda: self.up(t) == n and self.healthy(t) == n, 180)
        self.mark("redundancy_restored", f"{n} replicas of {t} in the gateway again")

    def stop_service(self, name: str, detail: str) -> int:
        """Abrupt stop: SIGKILL of every replica, and 0 desired so that Swarm does not start them again."""
        ids = self.containers(name)
        self.mark("fault_injected", detail)
        docker("kill", *ids)
        docker("service", "scale", "--detach", f"{self.svc(name)}=0")
        return len(ids)

    def start_service(self, name: str, n: int) -> None:
        self.mark("dependency_returning", f"{name} started again ({n} replica(s))")
        docker("service", "scale", "--detach", f"{self.svc(name)}={n}")
        self.wait(f"{name} healthy", lambda: self.healthy(name) == n, 180)
        if name in self.apps:
            self.wait(f"{name} in the gateway", lambda: self.up(name) == n, 60)
        self.mark("dependency_back", f"{name} healthy")

    def hold(self, name: str, injected: float) -> None:
        """Keeps the dependency down. Swarm may already be replacing the replica when it is told to have none, and that
        replacement stays: without this the outage was once 18 s instead of 40 s."""
        while time.time() < injected + self.a.fault_seconds:
            for cid in self.containers(name):
                docker("kill", cid, check=False)
            time.sleep(0.5)

    def broker_down(self) -> None:
        """EXP-AVAIL-02: RabbitMQ stopped while books are created and an RF1 Saga starts."""
        run = self.a.seed
        source, target = f"AvailSource{run}", f"AvailTarget{run}"
        table = "SELECT coalesce(max(pk),0) FROM genre"
        first = int(self.psql("books_1", table)[0][0]) + 1000
        self.psql("books_1", f"INSERT INTO genre(pk, genre) VALUES ({first}, '{source}'), ({first + 1}, '{target}')")
        token = self.token()

        t0 = time.time()
        n = self.stop_service("rabbitmq", f"RabbitMQ killed and kept down for {self.a.fault_seconds} s")
        time.sleep(5)
        code, headers, body = self.call("POST", "/api/genres/consolidations", {"sourceGenre": source, "targetGenre": target}, token)
        location = headers.get("Location", "")
        self.mark("saga_requested", f"RF1 consolidation accepted without broker: HTTP {code}")
        self.facts["saga_request_http"] = code
        self.hold("rabbitmq", t0)
        self.start_service("rabbitmq", n)
        if code == 202:
            path = "/api/genres/consolidations/" + location.rsplit("/", 1)[-1]
            state: dict = {}

            def finished() -> bool:
                status, _, raw = self.call("GET", path, token=token)
                state.update(json.loads(raw) if status == 200 else {})
                return state.get("status") not in (None, "PENDING")
            self.wait("end of the saga", finished, 120, 0.5)
            self.facts["saga_status"] = state["status"]
            self.mark("saga_finished", f"RF1 consolidation {state['status']}")

    def auth_down(self) -> None:
        """EXP-AVAIL-01, second question: every replica of lms-authnusers stopped; the tokens already issued keep working."""
        t0 = time.time()
        n = self.stop_service("authnusers", f"all replicas of lms-authnusers killed and kept down for {self.a.fault_seconds} s")
        self.hold("authnusers", t0)
        self.start_service("authnusers", n)

    def new_reader(self, purpose: str) -> tuple[str, str]:
        """(username, reader number) of a reader of this run only, already known to lms-lendings."""
        user = f"avail-{purpose}-{self.a.seed}@example.org"
        fields = {"username": user, "password": f"Avail!{self.a.seed}Reader", "fullName": f"Avail {purpose.capitalize()}",
                  "birthDate": "1990-01-01", "phoneNumber": f"9{int(self.a.seed):08d}", "gdpr": "true"}
        body = "".join(f'--lms\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n' for k, v in fields.items()) + "--lms--\r\n"
        code, _, raw = self.call("POST", "/api/readers", body.encode(), content_type="multipart/form-data; boundary=lms")
        if code != 201:
            raise RuntimeError(f"reader not created: HTTP {code} {raw[:300]!r}")
        self.wait("reader known to lms-lendings",
                  lambda: self.psql("lendings_1", f"SELECT 1 FROM reader_replicas WHERE username = '{user}'"), 30)
        self.wait("account created", lambda: self.psql("users_1", f"SELECT 1 FROM t_user WHERE username = '{user}'"), 30)
        return user, self.psql("readers_1", f"SELECT reader_number FROM reader_details WHERE username = '{user}'")[0][0]

    SAGAS = {"rf2": ("readers_1", "reader_closure_sagas"), "rf3": ("lendings_1", "book_copy_losses")}

    def saga(self, name: str, saga_id: str) -> tuple[str, str]:
        db, table = self.SAGAS[name]
        return tuple(self.psql(db, "SELECT status, coalesce(round(extract(epoch FROM finished_at - requested_at)::numeric, 1)::text, '') "
                                   f"FROM {table} WHERE saga_id = '{saga_id}'")[0])

    def closure_state(self, user: str) -> str:
        """What the three services that take part in the RF2 say about the reader."""
        member = self.psql("readers_1", f"SELECT membership_status FROM reader_details WHERE username = '{user}'")[0][0]
        account = self.psql("users_1", f"SELECT enabled FROM t_user WHERE username = '{user}'")[0][0]
        replica = self.psql("lendings_1", f"SELECT membership_status FROM reader_replicas WHERE username = '{user}'")[0][0]
        return f"{member}, account {'enabled' if account == 't' else 'disabled'}, {replica or 'ACTIVE'} in lms-lendings"

    def loss_state(self, lending: str, reader: str) -> str:
        """What the three services that take part in the RF3 say about the copy and the reader."""
        lost = self.psql("lendings_1", f"SELECT lost_date IS NOT NULL FROM lendings WHERE lending_number = '{lending}'")[0][0]
        copy = self.psql("books_1", f"SELECT status FROM book_copy WHERE lending_number = '{lending}'")
        blocked = self.psql("readers_1", f"SELECT blocked_for_lending FROM reader_details WHERE reader_number = '{reader}'")[0][0]
        return (f"lending {'lost' if lost == 't' else 'active'}, copy {copy[0][0] if copy else 'unknown'}, "
                f"reader {'blocked' if blocked == 't' else 'not blocked'}")

    # Only two outcomes are consistent: every service applied the operation, or none did
    CONSISTENT = {
        "rf2": {True: "CLOSED, account disabled, CLOSED in lms-lendings", False: "ACTIVE, account enabled, ACTIVE in lms-lendings"},
        "rf3": {True: "lending lost, copy LOST, reader blocked", False: "lending active, copy LENT, reader not blocked"},
    }

    def lendings_down(self) -> None:
        """RF2 and RF3 with every replica of lms-lendings dead: the RF3 is requested just before (lms-lendings runs it), and
        the RF2 while it is down (lms-readers runs it and needs its answer)."""
        token = self.token()
        loser, loser_number = self.new_reader("loss")
        leaver, leaver_number = self.new_reader("closure")
        code, _, raw = self.call("POST", "/api/lendings", {"isbn": "9789720706386", "readerNumber": loser_number}, token)
        if code != 201:
            raise RuntimeError(f"lending not created: HTTP {code} {raw[:300]!r}")
        lending = json.loads(raw)["lendingNumber"]
        self.facts["own_lendings"] = 1
        self.wait("lending known to lms-books and lms-readers", lambda: self.psql(
            "books_1", f"SELECT 1 FROM book_copy WHERE lending_number = '{lending}'") and self.psql(
            "readers_1", f"SELECT 1 FROM reader_lendings WHERE lending_number = '{lending}'"), 30)

        def request(name: str, path: str) -> str:
            status, _, answer = self.call("POST", path, token=token)
            if status != 202:
                raise RuntimeError(f"{name} not accepted: HTTP {status} {answer[:300]!r}")
            return json.loads(answer)["sagaId"]
        states = {"rf2": lambda: self.closure_state(leaver), "rf3": lambda: self.loss_state(lending, loser_number)}
        paths = {"rf2": f"/api/readers/{leaver_number}/closure-requests", "rf3": f"/api/lendings/{lending}/loss"}
        ids = {"rf3": request("rf3", paths["rf3"])}
        t0 = time.time()
        n = self.stop_service("lendings", f"all replicas of lms-lendings killed right after accepting an RF3, down for {self.a.fault_seconds} s")
        time.sleep(5)
        ids["rf2"] = request("rf2", paths["rf2"])
        self.mark("saga_requested", "RF2 accepted without lms-lendings: HTTP 202")
        self.hold("lendings", t0)
        self.start_service("lendings", n)
        for name in ("rf3", "rf2"):
            self.wait(f"end of the {name}", lambda: self.saga(name, ids[name])[0] != "PENDING", 60, 0.5)
            self.mark(f"{name}_finished", self.saga(name, ids[name])[0])
        for name in ("rf3", "rf2"):
            status, seconds = self.saga(name, ids[name])
            # The late messages of a cancelled Saga still have to be compensated
            wanted, end = self.CONSISTENT[name][status == "COMPLETED"], time.time() + 60
            while states[name]() != wanted and time.time() < end:
                time.sleep(0.5)
            self.facts[name] = {"status": status, "seconds": seconds, "state": states[name](), "consistent": states[name]() == wanted}
            self.mark(f"{name}_settled", f"{status} after {seconds} s: {self.facts[name]['state']}")
            if status != "COMPLETED":
                again = request(name, paths[name])
                self.wait(f"end of the second {name}", lambda: self.saga(name, again)[0] != "PENDING", 60, 0.5)
                self.facts[name]["second_request"] = self.saga(name, again)[0]
                self.mark(f"{name}_requested_again", self.facts[name]["second_request"])

    def postgres_down(self) -> None:
        """The database of the command side of lms-books dies while lendings go on: their events have to wait in the queue."""
        t0 = time.time()
        n = self.stop_service("postgres-books", f"PostgreSQL of lms-books killed and kept down for {self.a.fault_seconds} s")
        self.hold("postgres-books", t0)
        self.start_service("postgres-books", n)

    def mongo_down(self, lose_data: bool = False) -> None:
        """EXP-AVAIL-03: MongoDB stopped, back with its data (A) or empty (B)."""
        t0 = time.time()
        n = self.stop_service("mongo", f"MongoDB killed and kept down for {self.a.fault_seconds} s"
                              + (", data volume deleted" if lose_data else ""))
        if lose_data:
            volume = f"{self.stack}_{'mongo_books' if self.env else 'mongo_data'}"
            self.wait("MongoDB containers stopped", lambda: not self.containers("mongo"), 30)
            for cid in self.containers("mongo", every=True):
                docker("rm", "-f", cid, check=False)
            docker("volume", "rm", volume)
        self.hold("mongo", t0)
        self.start_service("mongo", n)
        # The whole catalogue, not only the books that the traffic reads
        books, _ = self.catalogue()

        def rebuilt() -> bool:
            views = self.catalogue()[1]
            return all(views.get(i, -1) >= v for i, v in books.items())
        self.wait("read model rebuilt", rebuilt, 180, 0.5)
        self.facts["books_at_recovery"] = len(books)
        self.mark("read_model_rebuilt", f"the {len(books)} books of that moment are in MongoDB")
        self.wait("Outbox drained", lambda: int(self.psql("books_1", "SELECT count(*) FROM outbox_events WHERE status = "
                                                          "'PENDING' AND created_at < now() - interval '2 seconds'")[0][0]) == 0, 180, 0.5)
        self.mark("outbox_drained", "no event waiting for more than 2 s")

    def mongo_empty(self) -> None:
        self.mongo_down(lose_data=True)

    def gateway_kill(self) -> None:
        """QA-AVAIL-04: an instance of the gateway dies (the only one, or 1 of 2); Swarm starts another one."""
        running = self.containers("traefik")
        self.mark("fault_injected", f"docker kill of 1 of {len(running)} Traefik instances")
        docker("kill", running[0])
        self.wait("gateway noticed as dead", lambda: running[0] not in self.containers("traefik"), 30)
        self.wait("gateway back with every replica", lambda: self.whole(len(running)), 120)
        self.mark("redundancy_restored", f"{len(running)} Traefik instance(s) with every replica UP")

    def whole(self, gateways: int) -> bool:
        servers = self.servers() or {}
        return ({s: v[0] for s, v in servers.items()} == {s: self.a.replicas for s in self.apps}
                and (not self.env or self.gateways == gateways == self.healthy("traefik")))

    def ready(self) -> None:
        self.wait("every replica in every gateway", lambda: self.whole(2 if self.env else 1), 60, 1)

    def _update(self, services: list[str], args: list[str]) -> None:
        for s in services:
            docker("service", "update", "--detach", "--quiet", "--no-resolve-image", *args, self.svc(s))

    def service_update(self) -> None:
        """ODSOFT NFR 7: rolling update of both roles of lms-books, start-first, one replica at a time."""
        roles = ["books-command", "books-query"]
        old = {c for r in roles for c in self.containers(r)}
        image = self.a.update_image
        self.mark("update_started", f"rolling update of {' and '.join(roles)} to {image}")
        self._update(roles, ["--image", image, "--env-add", f"INFO_LMS_RELEASE=update-{self.a.seed}"])
        self.wait("end of the update", lambda: all(self.update_state(r) in ("completed", "paused", "rollback_completed")
                                                   for r in roles), 600, 1)
        states = {r: self.update_state(r) for r in roles}
        self.facts["update_states"] = states
        self.wait("old replicas gone", lambda: not (old & {c for r in roles for c in self.containers(r)}), 90, 1)
        self.mark("update_finished", ", ".join(f"{r}: {s}" for r, s in states.items()))

    BROKEN = ["--env-add", "SPRING_DATA_MONGODB_URI=mongodb://missing-mongo:27017/books_query?serverSelectionTimeoutMS=3000"]

    def health_rollback(self) -> None:
        """ODSOFT NFR 6: the new version never passes its health check; Swarm has to roll back on its own."""
        svc = self.svc("books-query")
        spec = "{{json .Spec.TaskTemplate.ContainerSpec}}"
        before = docker("service", "inspect", "--format", spec, svc)
        self.mark("fault_injected", "update of books-query to a version that cannot reach MongoDB and reports it in its readiness")
        self._update(["books-query"], self.BROKEN + [
            "--env-add", "MANAGEMENT_ENDPOINT_HEALTH_GROUP_READINESS_INCLUDE=readinessState,mongo"])
        self.wait("start of the rollback", lambda: self.update_state("books-query").startswith("rollback"), 300, 0.5)
        self.mark("fault_detected", "Swarm failed the health check policy and started the rollback")
        self.wait("end of the rollback", lambda: self.update_state("books-query") == "rollback_completed", 180, 0.5)
        n = self.a.replicas
        self.wait("previous version in the gateway", lambda: self.up("books-query") == n and self.healthy("books-query") == n, 120)
        self.mark("recovered", "rollback_completed, previous version on every replica")
        self.facts["previous_spec_restored"] = docker("service", "inspect", "--format", spec, svc) == before

    def undetected_release(self) -> None:
        """The same broken version with the readiness of the project (which leaves dependencies out): what Swarm misses."""
        svc = self.svc("books-query")
        self.mark("fault_injected", "update of books-query to a version that cannot reach MongoDB, with the normal readiness")
        self._update(["books-query"], self.BROKEN)
        self.wait("end of the update", lambda: self.update_state("books-query") in ("completed", "rollback_completed", "paused"), 400, 0.5)
        self.facts["update_states"] = {"books-query": self.update_state("books-query")}
        self.mark("update_finished", f"Swarm: {self.update_state('books-query')}")
        time.sleep(20)
        self.mark("operator_rollback", "docker service rollback, given by hand")
        docker("service", "rollback", "--detach", "--quiet", svc)
        self.wait("end of the rollback", lambda: self.update_state("books-query") == "rollback_completed", 300, 0.5)
        self.mark("rollback_finished", "previous version on every replica")

    def inject(self) -> None:
        # what earlier runs left behind is not a result of this one
        books, views = self.catalogue()
        self.facts["already_out_of_date"] = sorted(i for i, v in books.items() if views.get(i) != v)
        self.facts["already_dead_letters"] = self.dead_letters()
        self.facts["already_different"] = self.lending_differences() if self.env else {}
        self.observe()
        try:
            time.sleep(self.a.pre)
            getattr(self, self.a.scenario.replace("-", "_"))()
            time.sleep(self.a.post)
        finally:
            self.stop_observing()
            (self.dir / "facts.json").write_text(json.dumps(self.facts, indent=2) + "\n", encoding="utf-8")

    # --- analysis ---------------------------------------------------------------------------------------------------
    def compact_series(self) -> list[dict]:
        """One row per request of the measurement, with its duration, instead of the ~15 metric rows of k6."""
        path = self.dir / "k6-timeseries.csv"
        rows: list[dict] = []
        with path.open(newline="", encoding="utf-8") as fh:
            for r in csv.DictReader(fh):
                if r["metric_name"] == "http_reqs":
                    tags = dict(p.split("=", 1) for p in (r["extra_tags"] or "").split("&") if "=" in p)
                    rows.append({"metric_name": "http_reqs", "timestamp": iso(int(r["timestamp"]) / 1000),
                                 "status": r["status"], "error_code": r["error_code"], "duration_ms": "",
                                 "operation": tags.get("operation", ""), "isbn": tags.get("isbn", ""),
                                 "extra_tags": f"phase={tags.get('phase', '')}"})
                elif r["metric_name"] == "http_req_duration" and rows and not rows[-1]["duration_ms"]:
                    rows[-1]["duration_ms"] = f"{float(r['metric_value']):.1f}"
        with path.open("w", newline="", encoding="utf-8") as fh:
            w = csv.DictWriter(fh, fieldnames=list(rows[0]))
            w.writeheader()
            w.writerows(rows)
        out = []
        for r in rows:
            if r["operation"] in self.operations and "phase=measure" in r["extra_tags"]:
                status = int(r["status"] or 0)
                end = instant(r["timestamp"])
                out.append({"op": r["operation"], "end": end, "start": end - float(r["duration_ms"] or 0) / 1000,
                            "ms": float(r["duration_ms"] or 0), "status": status, "isbn": r["isbn"],
                            # The protocol (M4u) counts every unexpected 4xx; the preliminary runs only counted the 404
                            "failed": status == 0 or status >= (400 if self.env else 500) or status == 404, "ok": 200 <= status < 300,
                            # Everything the traffic asks for exists: a 404 is a wrong answer, although not a 5xx. It comes from an
                            # empty read model, or from the gateway when a service has no replica left (the route disappears)
                            "wrong": 400 <= status < 500 if self.env else status == 404,
                            "m4": status == 0 or status >= 500, "code": str(status) if status else f"transport {r['error_code']}"})
        return out

    def events(self) -> dict[str, float]:
        with (self.dir / "events.csv").open(newline="", encoding="utf-8") as fh:
            found: dict[str, float] = {}
            for r in csv.DictReader(fh):
                found.setdefault(r["event"], instant(r["timestamp_utc"]))
            return found

    def catalogue(self) -> tuple[dict[str, int], dict[str, int]]:
        """{isbn: version} of the books in PostgreSQL and in the read model."""
        books = {i: int(v) for i, v in self.psql("books_1", "SELECT isbn, version FROM book")}
        views = json.loads(self.mongosh(
            "JSON.stringify(db.book_views.find({}, {version: 1}).toArray().map(b => [b._id, Number(b.version)]))"))
        return books, {i: int(v) for i, v in views}

    def dead_letters(self) -> dict[str, int]:
        queues = docker("exec", self.containers("rabbitmq")[0], "rabbitmqctl", "-q", "list_queues", "name", "messages",
                        "--no-table-headers")
        return {q: int(m) for q, m in (line.split() for line in queues.splitlines()) if q.endswith(".dlq") and m != "0"}

    def lending_differences(self) -> dict[str, list[str]]:
        """Lendings on which the services disagree: lms-lendings against the copies of lms-readers and of the inventory."""
        def state(returned: str, lost: str) -> str:
            return "lost" if lost == "t" else "returned" if returned == "t" else "active"
        sql = "SELECT lending_number, returned_date IS NOT NULL, lost_date IS NOT NULL FROM "
        own = {n: state(r, x) for n, r, x in self.psql("lendings_1", sql + "lendings")}
        seen = {n: state(r, x) for n, r, x in self.psql("readers_1", sql + "reader_lendings")}
        lent = {n for n, in self.psql("books_1", "SELECT lending_number FROM book_copy WHERE status = 'LENT'")}
        return {"readers": sorted(n for n, s in own.items() if seen.get(n) != s),
                "inventory": sorted(lent ^ {n for n, s in own.items() if s == "active"})}

    def lending_check(self, reqs: list[dict]) -> dict:
        """The same questions of data_check for the lendings, after every service had time to converge."""
        before = self.facts["already_different"]
        deadline = time.time() + 90
        while True:
            different = {k: sorted(set(v) - set(before[k])) for k, v in self.lending_differences().items()}
            waiting = {db: dict(self.psql(db, "SELECT status, count(*) FROM outbox_events WHERE status <> 'PUBLISHED' GROUP BY status"))
                       for db in DATABASES}
            if not any(different.values()) and not any(waiting.values()) or time.time() > deadline:
                break
            time.sleep(1)
        first = min(r["start"] for r in reqs)
        confirmed = sum(1 for r in reqs if r["op"] == "lending_write" and r["status"] == 201)
        stored = int(self.psql("lendings_1", "SELECT count(*) FROM outbox_events WHERE routing_key = 'lendings.lending.created' "
                                             f"AND created_at >= to_timestamp({first - 1})")[0][0]) - self.facts.get("own_lendings", 0)
        return {"lendings_confirmed": confirmed, "lendings_stored": stored, "confirmed_lendings_lost": max(0, confirmed - stored),
                "lendings_different_in_readers": len(different["readers"]), "lendings_different_in_inventory": len(different["inventory"]),
                "outbox_not_published": {db: w for db, w in waiting.items() if w}}

    def data_check(self, reqs: list[dict]) -> dict:
        """Compares what the clients were told with PostgreSQL, the Outbox, the DLQ and the read model."""
        deadline = time.time() + 90
        while time.time() < deadline:
            pending = int(self.psql("books_1", "SELECT count(*) FROM outbox_events WHERE status = 'PENDING'")[0][0])
            books, views = self.catalogue()
            stale = {i for i, v in books.items() if views.get(i) != v} - set(self.facts["already_out_of_date"])
            if pending == 0 and not stale:
                break
            time.sleep(1)
        confirmed = {r["isbn"] for r in reqs if r["op"] == "book_create" and r["ok"]}
        sent = {r["isbn"] for r in reqs if r["op"] == "book_create"}
        status = dict(self.psql("books_1", "SELECT status, count(*) FROM outbox_events GROUP BY status"))
        before = self.facts["already_dead_letters"]
        dlq = {q: m - before.get(q, 0) for q, m in self.dead_letters().items() if m > before.get(q, 0)}
        return {
            "writes_confirmed": len(confirmed),
            "confirmed_missing_in_postgres": len(confirmed - books.keys()),
            "confirmed_missing_in_read_model": len(confirmed - views.keys()),
            "failed_but_committed": len((sent - confirmed) & books.keys()),
            "books_out_of_date_in_read_model": len(stale),
            "books_in_postgres": len(books), "books_in_read_model": len(views),
            "outbox": status, "dead_letters": dlq,
        }

    def outbox_times(self, since: float) -> dict:
        """Publication delay of the events written during the run (published_at - created_at)."""
        rows = [row for db in (DATABASES if self.env else DATABASES[:1]) for row in self.psql(
            db, "SELECT extract(epoch FROM created_at), extract(epoch FROM published_at), event_type FROM "
                f"outbox_events WHERE published_at IS NOT NULL AND created_at >= to_timestamp({since})")]
        times = [(float(c), float(p)) for c, p, _ in rows]
        # a new book waits behind the events of a snapshot: that is the delay that a user (or a Saga) notices
        new = [float(p) - float(c) for c, p, t in rows if t == "BOOK_CREATED"]
        return {"events": len(times), "max_delay_s": round(max((p - c for c, p in times), default=0.0), 2),
                "max_delay_new_book_s": round(max(new, default=0.0), 2),
                "rows": times}

    def analyze(self) -> None:
        reqs = self.compact_series()
        ev = self.events()
        sc = self.a.scenario
        start = ev.get("fault_injected", ev.get("update_started"))
        end_marks = [ev[k] for k in ("redundancy_restored", "dependency_back", "recovered", "update_finished",
                                     "rollback_finished") if k in ev]
        failures = [r for r in reqs if r["failed"] and r["end"] >= start]
        # The window ends when the platform is whole again or with the last failed request, whichever is later
        end = max(end_marks + [r["end"] for r in failures])

        ops = []
        for op in self.operations:
            mine = [r for r in reqs if r["op"] == op]
            for window, lo, hi in (("before", 0, start), ("during", start, end), ("after", end, float("inf"))):
                sel = [r for r in mine if lo < r["end"] <= hi]
                bad = [r for r in sel if r["failed"]]
                lat = sorted(r["ms"] for r in sel if r["ok"])
                ops.append({
                    "operation": op, "window": window, "requests": len(sel), "failed": len(bad),
                    "wrong_404": sum(r["wrong"] for r in sel),
                    "error_pct": round(100 * len(bad) / len(sel), 2) if sel else "",
                    "p50_ms": round(lat[len(lat) // 2], 1) if lat else "",
                    "max_ms": round(lat[-1], 1) if lat else "",
                    "first_failure_s": round(min(r["end"] for r in bad) - start, 1) if bad else "",
                    "last_failure_s": round(max(r["end"] for r in bad) - start, 1) if bad else "",
                    "codes": " ".join(f"{c}:{n}" for c, n in sorted(Counter(r["code"] for r in sel if not r["ok"]).items())),
                })
        with (self.dir / "operations.csv").open("w", newline="", encoding="utf-8") as fh:
            w = csv.DictWriter(fh, fieldnames=list(ops[0]))
            w.writeheader()
            w.writerows(ops)

        during = {o["operation"]: o for o in ops if o["window"] == "during"}
        facts = self.facts = json.loads((self.dir / "facts.json").read_text(encoding="utf-8"))
        data = self.data_check(reqs) | (self.lending_check(reqs) if self.env else {})
        outbox = self.outbox_times(start - 1)
        total = [r for r in reqs if start < r["end"] <= end]
        failed = sum(r["failed"] for r in total)
        measures = {
            "window_s": round(end - start, 1), "requests": len(total), "failed": failed,
            "error_pct": round(100 * failed / len(total), 2),
            # What the availability metric of the protocol (M4: 5xx and transport) sees of the same window
            "error_pct_m4": round(100 * sum(r["m4"] for r in total) / len(total), 2),
            "since_injection_s": {k: round(v - start, 1) for k, v in ev.items() if v > start},
        }
        for name in ("http_503", "http_503_retry_after"):
            k6 = json.loads((self.dir / "k6-summary.json").read_text(encoding="utf-8"))["metrics"]
            measures[name] = int(k6.get(name, {}).get("count", 0))

        crit: list[tuple[str, object, str, bool]] = []

        def add(name: str, value, limit: str, met: bool) -> None:
            crit.append((name, value, limit, met))

        def others_ok(affected: set[str]) -> None:
            n = sum(during[o]["failed"] for o in self.operations if o not in affected)
            add("failed requests of the other operations", n, "0", n == 0)

        no_loss = data["confirmed_missing_in_postgres"] + data["confirmed_missing_in_read_model"]
        stale = data["books_out_of_date_in_read_model"]
        if sc == "replica-kill":
            op = OPERATION_OF[self.a.target]
            add(f"error rate of {op} (%)", during[op]["error_pct"], "<= 1", during[op]["error_pct"] <= 1)
            r = measures["since_injection_s"]["redundancy_restored"]
            add("replica replaced (s)", r, "<= 30", r <= 30)
            others_ok({op})
        elif sc == "service-update":
            add("failed requests", failed, "0", failed == 0)
            add("update completed", facts["update_states"], "completed", set(facts["update_states"].values()) == {"completed"})
        elif sc == "health-rollback":
            add("failed requests", failed, "0", failed == 0)
            add("previous version restored without intervention", facts["previous_spec_restored"], "true", facts["previous_spec_restored"])
        elif sc == "undetected-release":
            s = facts["update_states"]["books-query"]
            add("Swarm detects the broken version", s, "rollback_completed", s == "rollback_completed")
            others_ok({"catalog_read"})
        elif sc == "broker-down":
            back = ev["dependency_back"]
            last = max((p for c, p in outbox["rows"] if c <= back), default=back)
            outbox["reconciled_after_broker_s"] = round(max(0.0, last - back), 1)
            add("failed requests", failed, "0", failed == 0)
            add("backlog published after the broker is back (s)", outbox["reconciled_after_broker_s"], "<= 15",
                outbox["reconciled_after_broker_s"] <= 15)
            add("RF1 Saga ends in a consistent state", facts.get("saga_status"), "COMPLETED or FAILED",
                facts.get("saga_status") in ("COMPLETED", "FAILED"))
        elif sc == "gateway-kill" and self.env:
            add("error rate (%)", measures["error_pct"], "<= 1", measures["error_pct"] <= 1)
            r = measures["since_injection_s"]["redundancy_restored"]
            add("gateway replaced (s)", r, "<= 30", r <= 30)
        elif sc == "lendings-down":
            others_ok({"lending_write"})
            hidden = during["lending_write"]["wrong_404"]
            add("lendings refused with a 4xx, as if the request were wrong", hidden, "0", hidden == 0)
            for name in ("rf2", "rf3"):
                add(f"{name.upper()} Saga ends in a consistent state", f"{facts[name]['status']}: {facts[name]['state']}",
                    "applied in every service or in none", facts[name]["consistent"])
        elif sc == "postgres-down":
            others_ok({"book_create"})
            late = max((r["end"] - ev["dependency_back"] for r in failures if r["op"] == "book_create"), default=0.0)
            measures["writes_ok_after_postgres_s"] = round(max(0.0, late), 1)
            n = sum(data["dead_letters"].values())
            add("events sent to a DLQ", data["dead_letters"] or 0, "0", n == 0)
        elif sc == "auth-down":
            others_ok({"login"})
            hidden = during["login"]["wrong_404"]
            add("failed logins answered as if the resource did not exist (404)", hidden, "0", hidden == 0)
        elif sc in ("mongo-down", "mongo-empty"):
            others_ok({"catalog_read"})
            wrong = sum(1 for r in reqs if r["op"] == "catalog_read" and r["failed"] and r["status"] != 503)
            back = ev["dependency_back"]
            late = max((r["end"] - back for r in failures if r["op"] == "catalog_read"), default=0.0)
            measures["reads_ok_after_mongo_s"] = round(max(0.0, late), 1)
            if "read_model_rebuilt" in ev:
                rebuilt = ev["read_model_rebuilt"] - back
                measures["read_model_rebuilt_after_mongo_s"] = round(rebuilt, 1)
                measures["outbox_drained_after_mongo_s"] = round(ev["outbox_drained"] - back, 1)
                measures["books_rebuilt"] = facts["books_at_recovery"]
                add("read model rebuilt after MongoDB is back (s)", round(rebuilt, 1),
                    "<= 25 (10 s to ask + 15 s to rebuild)", rebuilt <= 25)
            add("failed reads that were not a 503", wrong, "0", wrong == 0)
            add("503 answers with Retry-After", f"{measures['http_503_retry_after']}/{measures['http_503']}", "all",
                measures["http_503_retry_after"] == measures["http_503"])
        if sc != "gateway-kill":
            lost_dlq = sum(data["dead_letters"].values())
            data["events_in_dlq"] = lost_dlq
        add("confirmed writes lost", no_loss, "0", no_loss == 0)
        add("books out of date in the read model at the end", stale, "0", stale == 0)
        add("events left in the Outbox (PENDING/FAILED)", int(data["outbox"].get("PENDING", 0)) + int(data["outbox"].get("FAILED", 0)),
            "0", not (int(data["outbox"].get("PENDING", 0)) or int(data["outbox"].get("FAILED", 0))))

        if self.env:
            n = data["confirmed_lendings_lost"]
            add("confirmed lendings lost", n, "0", n == 0)
            n = data["lendings_different_in_readers"] + data["lendings_different_in_inventory"]
            add("lendings on which the services disagree at the end", n, "0", n == 0)
            add("events left in the Outbox of the four services", data["outbox_not_published"] or 0, "0", not data["outbox_not_published"])

        with (self.dir / "criteria.csv").open("w", newline="", encoding="utf-8") as fh:
            w = csv.writer(fh)
            w.writerow(["criterion", "value", "limit", "met"])
            w.writerows([n, v, l, "yes" if m else "no"] for n, v, l, m in crit)
        outbox.pop("rows")
        result = {"scenario": sc, "target": self.a.target if sc == "replica-kill" else "", "replicas": self.a.replicas,
                  "resilience": self.a.resilience, "repetition": self.a.repetition, "measures": measures,
                  "operations_during": during, "facts": facts, "data": data, "outbox_during": outbox,
                  "criteria_met": f"{sum(m for *_, m in crit)}/{len(crit)}"}
        (self.dir / "result.json").write_text(json.dumps(result, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(f"[avail] {failed} of {len(total)} requests failed in {measures['window_s']} s "
              f"({measures['error_pct']} %); criteria met: {result['criteria_met']}")
        for n, v, l, m in crit:
            print(f"[avail]   {'ok ' if m else 'NOT'} {n}: {v} (limit {l})")


def main() -> None:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("command", choices=["ready", "inject", "analyze"])
    p.add_argument("scenario", nargs="?", choices=["replica-kill", "service-update", "health-rollback", "undetected-release",
                                        "broker-down", "auth-down", "mongo-down", "mongo-empty", "gateway-kill",
                                        "lendings-down", "postgres-down"])
    p.add_argument("--run-dir", default=".")
    p.add_argument("--layout", default="campaign", choices=["campaign", "environment"])
    p.add_argument("--stack", default="lmsavail")
    p.add_argument("--gateway", default="http://localhost:8110")
    p.add_argument("--traefik-api", default="http://localhost:8210")
    p.add_argument("--target", default="books-query", choices=tuple(OPERATION_OF))
    p.add_argument("--replicas", type=int, default=2)
    p.add_argument("--resilience", default="on")
    p.add_argument("--repetition", type=int, default=1)
    p.add_argument("--fault-seconds", type=int, default=40)
    p.add_argument("--update-image", default="")
    p.add_argument("--seed", default="00000")
    p.add_argument("--pre", type=int, default=30)
    p.add_argument("--post", type=int, default=30)
    a = p.parse_args()
    getattr(Run(a), a.command)()


if __name__ == "__main__":
    main()
