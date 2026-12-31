#!/usr/bin/env python3
"""QA-AVAIL-03 (ISSUE-27 / #56): what a failing notification channel does to the lendings and to the other channels.

  notification_failure.py inject  --run-dir D --stack S --sink URL   changes the SMTP server under traffic
  notification_failure.py analyze --run-dir D --stack S --sink URL   after the traffic: result.json and summary.md

Phases, by the state of the SMTP server: warm-up (ignored), ok, refuse, ok, hang, and ok until every event is delivered.
An event belongs to the phase in which lms-lendings recorded it, and a request to the phase in which it ended.
Standard library only.
"""
import argparse
import csv
import json
import math
import subprocess
import time
import urllib.request
from pathlib import Path

PHASES = [("warmup", "ok", 30), ("normal", "ok", 45), ("smtp_refuses", "refuse", 45), ("normal_again", "ok", 30),
          ("smtp_hangs", "hang", 60), ("recovery", "ok", 20)]
FAULTS = ("smtp_refuses", "smtp_hangs")
EVENTS = {"LendingCreated": "LENDING_CREATED", "LendingReturned": "LENDING_RETURNED"}
MAX_DELAY_S = 5.0            # "the other channels deliver normally": assumption of this campaign
MAX_SLOWDOWN = 1.10          # "0 % impact" on the requests, with a margin for noise


def sink(args, path, method="GET"):
    request = urllib.request.Request(args.sink + path, method=method, data=b"" if method == "POST" else None)
    with urllib.request.urlopen(request, timeout=10) as response:
        return json.load(response)


def docker_exec(args, service, *command):
    label = f"label=com.docker.swarm.service.name={args.stack}_{service}"
    container = subprocess.run(["docker", "ps", "-q", "--filter", label], capture_output=True, text=True, check=True).stdout.split()[0]
    return subprocess.run(["docker", "exec", container, *command], capture_output=True, text=True, check=True).stdout


def sql(args, owner, query):
    return docker_exec(args, f"postgres-{owner}", "psql", "-U", "lms", "-d", f"{owner}_1", "-AtF", "|", "-c", query).split("\n")[:-1]


def outbox(args, since):
    """Creation instant, type and number of the lending of each event recorded since then."""
    rows = sql(args, "lendings", "select extract(epoch from created_at), event_type, aggregate_id, status from outbox_events "
               f"where event_type in ('LendingCreated', 'LendingReturned') and created_at >= to_timestamp({since}) order by created_at")
    return [(float(at), EVENTS[kind], number, status) for at, kind, number, status in (row.split("|") for row in rows)]


def percentile(values, p):
    ordered = sorted(values)
    return ordered[max(0, math.ceil(p / 100 * len(ordered)) - 1)] if ordered else None


def inject(args):
    marks = []
    for name, mode, seconds in PHASES:
        marks.append({"phase": name, "smtp": mode, "start": sink(args, f"/smtp/{mode}", "POST")["at"]})
        print(f"{time.strftime('%H:%M:%S')} {name}: SMTP {mode} for {seconds} s", flush=True)
        time.sleep(seconds)
        if name == "warmup":
            working = {delivery["channel"] for delivery in sink(args, "/deliveries")["deliveries"]}
            if working != {"email", "sms", "webhook"}:
                raise SystemExit(f"only {sorted(working)} deliver before the fault: nothing to measure")
    (Path(args.run_dir) / "phases.json").write_text(json.dumps(marks, indent=2), encoding="utf-8")


def analyze(args):
    run = Path(args.run_dir)
    marks = json.loads((run / "phases.json").read_text(encoding="utf-8"))
    names = [mark["phase"] for mark in marks]

    def phase_of(at):
        current = None
        for mark in marks:
            if at >= mark["start"]:
                current = mark["phase"]
        return current

    # Everything published has to reach the sink before counting what is missing: wait until nothing new arrives
    count, deadline = -1, time.time() + 180
    while time.time() < deadline:
        now = len(sink(args, "/deliveries")["deliveries"])
        if now == count:
            break
        count = now
        time.sleep(8)
    received = sink(args, "/deliveries")
    events = outbox(args, marks[0]["start"])
    arrivals = {channel: {} for channel in ("email", "sms", "webhook")}
    # The SMS text is cut at 160 characters and can lose the number of the lending. The channels are called one after
    # the other for each event, so an SMS belongs to the next webhook call of the same replica (one consumer in each)
    pending_sms = {}
    for item in received["deliveries"]:
        if item["channel"] == "sms":
            pending_sms[item.get("source")] = item
            continue
        key = (item["event"], item["lending"])
        arrivals[item["channel"]].setdefault(key, item["at"])
        if item["channel"] == "webhook" and item.get("source") in pending_sms:
            arrivals["sms"].setdefault(key, pending_sms.pop(item.get("source"))["at"])

    requests = {name: {"lend": [], "return": [], "failed": 0} for name in names}
    with open(run / "k6-timeseries.csv", encoding="utf-8", newline="") as file:
        for row in csv.DictReader(file):
            if row["metric_name"] != "http_req_duration" or row["name"] not in ("lend", "return"):
                continue
            phase = phase_of(float(row["timestamp"]) / 1000)
            if phase:
                requests[phase][row["name"]].append(float(row["metric_value"]))
                requests[phase]["failed"] += not row["status"].startswith("2")

    result = {"phases": {}, "smtp_attempts": received["smtp_attempts"]}
    rows = []
    for name in names:
        own = [event for event in events if phase_of(event[0]) == name]
        entry = {"requests": len(requests[name]["lend"]) + len(requests[name]["return"]), "failed": requests[name]["failed"],
                 "events": len(own), "channels": {}}
        for operation in ("lend", "return"):
            entry[operation] = {f"p{p}_ms": round(percentile(requests[name][operation], p) or 0, 1) for p in (50, 95)}
        for channel, seen in arrivals.items():
            delays = [seen[(kind, number)] - at for at, kind, number, _ in own if (kind, number) in seen]
            entry["channels"][channel] = {"delivered": len(delays), "p50_s": round(percentile(delays, 50) or 0, 2),
                                          "p95_s": round(percentile(delays, 95) or 0, 2), "max_s": round(max(delays, default=0), 2)}
        result["phases"][name] = entry
        rows += [(name, round(at, 3), kind, number, *(round(arrivals[c][(kind, number)] - at, 3) if (kind, number) in arrivals[c]
                 else "" for c in ("email", "sms", "webhook"))) for at, kind, number, _ in own]
    with open(run / "deliveries.csv", "w", encoding="utf-8", newline="") as file:
        writer = csv.writer(file, lineterminator="\n")
        writer.writerow(("phase", "event_epoch_s", "event", "lending", "email_delay_s", "sms_delay_s", "webhook_delay_s"))
        writer.writerows(rows)

    numbers = {number for _, _, number, _ in events}
    copies = {row for row in sql(args, "readers", "select lending_number from reader_lendings")}
    dead = [line.split() for line in docker_exec(args, "rabbitmq", "rabbitmqctl", "-q", "list_queues", "name", "messages",
                                                 "--no-table-headers").splitlines() if ".dlq" in line]
    dead = {name: int(messages) for name, messages in dead if name.startswith("lms.readers") and int(messages)}
    result["dead_letters"], result["copies_missing_in_readers"] = dead, len(numbers - copies)
    phases, normal = result["phases"], result["phases"]["normal"]
    slow = {f"{p}/{op}": round(phases[p][op]["p50_ms"] / normal[op]["p50_ms"], 2) for p in FAULTS for op in ("lend", "return")}
    others = [phases[p]["channels"][c] for p in FAULTS for c in ("sms", "webhook")]
    result["criteria"] = {
        "no lending request fails": sum(p["failed"] for p in phases.values()) == 0,
        f"p50 of the lending requests at most {MAX_SLOWDOWN:.2f} times the normal one": max(slow.values()) <= MAX_SLOWDOWN,
        "SMS and webhook deliver every event": all(phases[p]["channels"][c]["delivered"] == phases[p]["events"]
                                                   for p in FAULTS for c in ("sms", "webhook")),
        f"SMS and webhook p95 within {MAX_DELAY_S:.0f} s": max(c["p95_s"] for c in others) <= MAX_DELAY_S,
        "no event in the DLQ and no lending missing in lms-readers": not dead and not result["copies_missing_in_readers"],
    }
    result["slowdown_p50"] = slow
    (run / "result.json").write_text(json.dumps(result, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    lines = [f"# {run.name}", "", "| Phase | Lending requests (failed) | Lend p50 / p95 ms | Return p50 / p95 ms | Events | Email | SMS | Webhook | Webhook delay p50 / p95 / max s |",
             "|---|---:|---:|---:|---:|---:|---:|---:|---:|"]
    for name in names:
        p, c = phases[name], phases[name]["channels"]
        lines.append(f"| {name} | {p['requests']} ({p['failed']}) | {p['lend']['p50_ms']} / {p['lend']['p95_ms']} | "
                     f"{p['return']['p50_ms']} / {p['return']['p95_ms']} | {p['events']} | {c['email']['delivered']} | {c['sms']['delivered']} | "
                     f"{c['webhook']['delivered']} | {c['webhook']['p50_s']} / {c['webhook']['p95_s']} / {c['webhook']['max_s']} |")
    lines += ["", "| Criterion | Met |", "|---|---|"] + [f"| {k} | {'yes' if v else '**no**'} |" for k, v in result["criteria"].items()]
    lines += ["", f"SMTP connections by state of the server: {received['smtp_attempts']}. DLQ of lms-readers: {dead or 0}."]
    (run / "summary.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n".join(lines))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", choices=("inject", "analyze"))
    for option in ("--run-dir", "--stack", "--sink"):
        parser.add_argument(option, required=True)
    arguments = parser.parse_args()
    {"inject": inject, "analyze": analyze}[arguments.command](arguments)
