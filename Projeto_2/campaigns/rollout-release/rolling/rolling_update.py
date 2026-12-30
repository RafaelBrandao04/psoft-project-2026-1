#!/usr/bin/env python3
"""Rolling Update of lms-lendings (ISSUE-21 / #50): who answered each request, and what the clients saw.

watch    writes replicas.csv: every second, each container of the service, with image, address and state
analyse  joins replicas.csv, the access log of the gateway (which replica answered) and the k6 requests
         (what the client got) in rolling.json, rolling.md and versions.csv (requests per second and version)
Standard library only.
"""
import argparse
import csv
import datetime as dt
import json
import re
import subprocess
import time
from collections import Counter, defaultdict
from pathlib import Path

FIELDS = ["timestamp", "container", "image", "address", "status", "health"]
# Common log format of Traefik: ... [date] "METHOD path HTTP/1.1" status bytes "referer" "agent" n "router" "server" ms
ACCESS = re.compile(r'\[(?P<at>[^\]]+)\] "(?P<method>\S+) (?P<path>\S+) [^"]*" (?P<status>\d+|-) \S+ "[^"]*" "[^"]*" '
                    r'\d+ "[^"]*" "(?P<server>[^"]*)" (?P<ms>\d+)ms')


def docker(*args):
    result = subprocess.run(["docker", *args], capture_output=True, text=True, encoding="utf-8", errors="replace")
    return result.stdout if result.returncode == 0 else ""


def watch(args):
    network = args.service.rsplit("_", 1)[0] + "_edge"
    template = ("{{.Id}}|{{.Config.Image}}|{{with index .NetworkSettings.Networks \"" + network + "\"}}{{.IPAddress}}{{end}}"
                "|{{.State.Status}}|{{if .State.Health}}{{.State.Health.Status}}{{end}}")
    with open(args.run_dir / "replicas.csv", "w", newline="", encoding="utf-8") as out:
        writer = csv.writer(out)
        writer.writerow(FIELDS)
        while not args.stop_file.exists():
            tick = time.time()
            ids = docker("ps", "-q", "--filter", "label=com.docker.swarm.service.name=" + args.service).split()
            for line in docker("inspect", "--format", template, *ids).splitlines() if ids else []:
                container, image, address, status, health = line.split("|")
                writer.writerow([round(tick, 1), container[:12], image, address, status, health])
            out.flush()
            time.sleep(max(0.0, 1 - (time.time() - tick)))


def rows(path):
    with open(path, newline="", encoding="utf-8") as f:
        return list(csv.DictReader(f))


def analyse(args):
    run = args.run_dir
    events = {r["event"]: dt.datetime.fromisoformat(r["timestamp_utc"].replace("Z", "+00:00")).timestamp()
              for r in rows(run / "events.csv")}
    start, end = events["update_started"], events["update_finished"]

    # -- replicas: the versions alive each second, and since when each container was ready
    image_of, ready = defaultdict(list), {}
    healthy = defaultdict(set)
    for r in rows(run / "replicas.csv"):
        if r["address"]:
            image_of[r["address"]].append((float(r["timestamp"]), r["image"]))
        if r["health"] == "healthy":
            healthy[float(r["timestamp"])].add(r["container"])
            ready.setdefault(r["container"], (float(r["timestamp"]), r["image"]))
    during = [len(healthy[t]) for t in healthy if start <= t <= end]

    def version_at(address, at):
        """An address can be given to another container after the first one leaves: the latest seen until then."""
        seen = [image for t, image in image_of.get(address, []) if t <= at + 2]
        return versions.get(seen[-1], "unknown") if seen else "unknown"

    # -- gateway: which version answered
    versions = {args.from_image: "from", args.to_image: "to"}
    by_second, answered, server_errors = defaultdict(Counter), Counter(), Counter()
    with open(run / "gateway-access.log", encoding="utf-8", errors="replace") as log:
        for line in log:
            m = ACCESS.search(line)
            if not m:
                continue
            at = dt.datetime.strptime(m["at"], "%d/%b/%Y:%H:%M:%S %z").timestamp()
            address = re.sub(r"^https?://|:\d+$", "", m["server"])
            version = version_at(address, at) if address not in ("", "-") else "no replica"
            by_second[int(at)][version] += 1
            answered[version] += 1
            if m["status"] == "-" or int(m["status"]) >= 500:
                server_errors[version] += 1
    new = [s for s, c in by_second.items() if c["to"]]
    old = [s for s, c in by_second.items() if c["from"]]
    # Both versions in use: from the first answer of the new one until the last of the version that left
    coexistence = min(max(new), max(old)) - min(new) + 1 if new and old else 0
    seconds = sorted(by_second)
    with open(run / "versions.csv", "w", newline="", encoding="utf-8") as out:
        writer = csv.writer(out)
        writer.writerow(["second_from_update", "from_version", "to_version", "other"])
        for s in range(seconds[0], seconds[-1] + 1) if seconds else []:
            c = by_second[s]
            writer.writerow([s - int(start), c["from"], c["to"], c["unknown"] + c["no replica"]])

    # -- clients: each request once, as k6 saw it
    total, failed, lost_at = Counter(), defaultdict(Counter), []
    confirmed = 0
    for r in rows(run / "k6-timeseries.csv"):
        if r["metric_name"] != "http_reqs" or "phase=setup" in r.get("extra_tags", ""):
            continue
        total[r["name"]] += 1
        if r["name"] == "lend" and r["status"] == "201":
            confirmed += 1
        if not r["status"].startswith("2"):
            failed[r["name"]][r["status"] if r["status"] != "0" else "no answer (" + r["error_code"] + ")"] += 1
            lost_at.append(int(float(r["timestamp"])) - int(start))
    failures = sum(sum(c.values()) for c in failed.values())
    requests = sum(total.values())
    created = args.lendings_after - args.lendings_before
    result = {
        "from_image": args.from_image, "to_image": args.to_image,
        "expected": args.expected, "outcome": args.outcome, "as_expected": args.expected == args.outcome,
        "update_seconds": round(end - start),
        "new_version_ready_after_seconds": sorted(round(t - start) for t, image in ready.values()
                                                  if image == args.to_image and t >= start),
        "first_request_on_new_version_seconds": min(new) - int(start) if new else None,
        "coexistence_seconds": coexistence,
        "healthy_replicas_during_update": {"min": min(during), "max": max(during)} if during else None,
        "requests": requests, "failed": failures,
        "availability_percent": round(100 * (requests - failures) / requests, 3) if requests else None,
        "requests_by_operation": dict(total), "failures_by_operation": {k: dict(v) for k, v in failed.items()},
        "failures_seconds_from_update": lost_at,
        "answered_by_version": dict(answered), "server_errors_by_version": dict(server_errors),
        "lendings_confirmed": confirmed, "lendings_in_database": created, "confirmed_lendings_lost": max(0, confirmed - created),
    }
    (run / "rolling.json").write_text(json.dumps(result, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    lines = ["# " + run.name, "", "| | |", "|---|---|"]
    lines += [f"| {k.replace('_', ' ')} | {json.dumps(v, ensure_ascii=False) if isinstance(v, (dict, list)) else v} |"
              for k, v in result.items()]
    (run / "rolling.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(json.dumps(result, ensure_ascii=False))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    w = commands.add_parser("watch")
    w.add_argument("--service", required=True)
    w.add_argument("--stop-file", type=Path, required=True)
    a = commands.add_parser("analyse")
    for name in ("--from-image", "--to-image", "--expected", "--outcome"):
        a.add_argument(name, required=True)
    for name in ("--lendings-before", "--lendings-after"):
        a.add_argument(name, type=int, required=True)
    for p in (w, a):
        p.add_argument("--run-dir", type=Path, required=True)
    args = parser.parse_args()
    {"watch": watch, "analyse": analyse}[args.command](args)


if __name__ == "__main__":
    main()
