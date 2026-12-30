#!/usr/bin/env python3
"""Checks of one run of the A/B experiment (ISSUE-24 / #53), against what the service should have done. Everything is
calculated again here, outside the service: the group of each reader (hash), who may enter and the two orders.

  ab_checks.py segments    after the traffic, with the run in progress: who entered and who did not, in which group, the
                           counts against what the readers did, and the answer to each segment in each replica
  ab_checks.py decided A   after a decision: every reader gets that variant in every replica, and nothing else is counted
Adds to checks.csv. "segments" also writes readers.csv (one line per reader) and segments.csv. Exit 0 when all pass.
"""
import argparse
import csv
import hashlib
import json
import os
import re
import statistics
import subprocess
import sys
import urllib.error
import urllib.request
from collections import Counter
from pathlib import Path

EXPERIMENT = "lending-recommendations"
SIZE = 3
SAMPLE = 8      # readers of each segment asked again in every replica

parser = argparse.ArgumentParser()
parser.add_argument("step", choices=["segments", "decided"])
parser.add_argument("variant", nargs="?", choices=["A", "B"])
parser.add_argument("--run-dir", type=Path, required=True)
parser.add_argument("--gateway-url", required=True)
parser.add_argument("--stack", required=True)
parser.add_argument("--replica", action="append", default=[])
args = parser.parse_args()
run = json.loads((args.run_dir / "run.json").read_text(encoding="utf-8"))
checks, failed = [], 0


def check(what, expected, actual):
    global failed
    ok = expected == actual
    failed += not ok
    label = args.step + (f" {args.variant}" if args.variant else "")
    checks.append([label, what, expected, actual, "PASS" if ok else "FAIL"])
    print(f"{'PASS' if ok else 'FAIL'}  [{label}] {what} ({actual}{'' if ok else f', expected {expected}'})")


def sql(query):
    name = subprocess.run(["docker", "ps", "-q", "--filter",
                           f"label=com.docker.swarm.service.name={args.stack}_postgres-lendings"],
                          capture_output=True, text=True, check=True).stdout.strip()
    out = subprocess.run(["docker", "exec", name, "psql", "-U", "lms", "-d", "lendings_1", "-At", "-F", "|", "-c", query],
                         capture_output=True, text=True, encoding="utf-8", check=True).stdout
    return [line.split("|") for line in out.splitlines() if line]


def ask(url, method="GET", token=None, body=None):
    request = urllib.request.Request(url, method=method, data=json.dumps(body).encode() if body else None)
    if token:
        request.add_header("Authorization", "Bearer " + token)
    if body:
        request.add_header("Content-Type", "application/json")
    with urllib.request.urlopen(request, timeout=15) as answer:
        return answer.read().decode("utf-8"), answer.headers


def login(user, password):
    _, headers = ask(args.gateway_url + "/api/public/login", "POST", body={"username": user, "password": password})
    return headers["Authorization"].removeprefix("Bearer ").strip()


def place(reader):
    digest = hashlib.sha256(f"{EXPERIMENT}#{run['run']}:{reader}".encode()).digest()
    return int.from_bytes(digest[:4], "big") % 100, "AB"[int.from_bytes(digest[4:8], "big") % 2]


def segment(row):
    if place(row["reader"])[0] >= run["participation"]:
        return "not_sampled"
    return place(row["reader"])[1] if row["history"] else "no_history"


def exposures():
    return {r[0]: r[1:] for r in sql("select reader_number, variant, views, lendings, coalesce(converted_item, '') "
                                     f"from experiment_exposures where run = {run['run']}")}


def expected_list(variant, history):
    """The two orders, from the tables of the service."""
    affinity = Counter(genre for _, genre in history)
    borrowed = {isbn for isbn, _ in history}
    ranked = sorted((b for b in books if b[0] not in borrowed),
                    key=lambda b: (-affinity[b[1]] if variant == "B" else 0, -int(b[2]), b[0]))
    return [b[0] for b in ranked[:SIZE]]


raw = [json.loads(line) for line in (args.run_dir / "readers.jsonl").read_text(encoding="utf-8").splitlines()]
for row in raw:
    row["segment"] = segment(row)
books = sql("""select b.isbn, b.genre, (select count(*) from lendings l where l.isbn = b.isbn) from book_replicas b
    where exists (select 1 from book_copy_replicas c where c.isbn = b.isbn and c.status <> 'LOST' and not exists
    (select 1 from lendings a where a.copy_id = c.copy_id and a.outcome is null))""")
before = exposures()

if args.step == "segments":
    entered = [r for r in raw if r["segment"] in "AB"]
    check("readers who answered", run["readers"], len(raw))
    check("readers in the experiment are the eligible ones and no other", True,
          set(before) == {r["reader"] for r in entered})
    check("readers in the wrong group", 0, sum(before.get(r["reader"], [None])[0] != r["segment"] for r in entered))
    for name in ("not_sampled", "no_history"):
        inside = [r for r in raw if r["segment"] == name]
        check(f"readers of the segment {name} (at least 1)", True, len(inside) > 0)
        check(f"readers of the segment {name} who were counted", 0, sum(r["reader"] in before for r in inside))
    wrong = [r["reader"] for r in entered if before.get(r["reader"], [None] * 4)[1:] != [
        "3", "1" if r["status"] == 201 else "0",
        r["borrowed"] if r["status"] == 201 and r["borrowed"] in r["shown"] else ""]]
    check("readers whose views, lendings or conversion differ from what they did", 0, len(wrong))
    check("lendings refused", 0, sum(r["status"] not in (None, 201) for r in raw))

    reasons, errors = Counter(), 0
    for url in args.replica:
        metrics = ask(url + "/actuator/prometheus")[0]
        for reason, value in re.findall(r'^experiment_requests_total\{[^}]*reason="(\w+)"[^}]*\} (\S+)', metrics, re.M):
            reasons[reason] += int(float(value))
        errors += sum(float(v) for v in re.findall(r"^experiment_errors_total\S* (\S+)", metrics, re.M))
    check("failures to record since the start of the replicas", 0, int(errors))
    (args.run_dir / "requests-by-reason.json").write_text(json.dumps(reasons, indent=2), encoding="utf-8")

    with open(args.run_dir / "readers.csv", "w", newline="\n", encoding="utf-8") as f:
        out = csv.writer(f, lineterminator="\n")
        out.writerow(["reader", "segment", "liked_genre", "shown", "liked_books_shown", "borrowed", "converted", "ms_1",
                      "ms_2", "ms_3"])
        for r in sorted(raw, key=lambda r: r["i"]):
            r["converted"] = int(r["status"] == 201 and r["borrowed"] in r["shown"])
            out.writerow([r["reader"], r["segment"], r["liked"] or "", " ".join(r["shown"]), r["liked_shown"],
                          r["borrowed"] or "", r["converted"], *r["ms"]])
    with open(args.run_dir / "segments.csv", "w", newline="\n", encoding="utf-8") as f:
        out = csv.writer(f, lineterminator="\n")
        out.writerow(["segment", "readers", "counted", "saw_a_liked_genre", "converted", "ms_median", "ms_p95"])
        for name in ("A", "B", "not_sampled", "no_history"):
            rows = [r for r in raw if r["segment"] == name]
            ms = sorted(x for r in rows for x in r["ms"])
            out.writerow([name, len(rows), sum(r["reader"] in before for r in rows),
                          sum(r["liked_shown"] > 0 for r in rows), sum(r["converted"] for r in rows),
                          round(statistics.median(ms), 1), round(ms[int(0.95 * (len(ms) - 1))], 1)])

# The answer to some readers of each segment, now that nothing changes, in every replica
baseline = run["baseline"] if args.step == "segments" else args.variant
served = {"A": "A", "B": "A" if run["aaTest"] else "B"} if args.step == "segments" else {}
staff = login(os.environ.get("LMS_LIBRARIAN_USER", "maria@gmail.com"),
              os.environ.get("LMS_LIBRARIAN_PASSWORD", "Mariaroberta!123"))
for name in ("A", "B", "not_sampled", "no_history"):
    good = total = 0
    for row in [r for r in raw if r["segment"] == name][:SAMPLE]:
        history = sql(f"select isbn, genre from lendings where reader_number = '{row['reader']}'")
        if name == "no_history" and history:
            # Borrowed during the traffic: from then on it is an eligible reader, and would enter now
            continue
        token = login(f"{run['prefix']}-{row['i']:04d}@example.com", os.environ["PASSWORD"])
        expected = expected_list(served.get(name, baseline), history)
        for url in args.replica:
            answer = json.loads(ask(url + "/api/lendings/recommendations", token=token)[0])
            total += 1
            good += [b["isbn"] for b in answer["items"]] == expected
    check(f"answers to readers of {name} equal to variant {served.get(name, baseline)}, in every replica", total, good)
for i, url in enumerate(args.replica, 1):
    answer = json.loads(ask(url + "/api/lendings/recommendations", token=staff)[0])
    check(f"replica {i}: the staff gets variant {baseline}", expected_list(baseline, []),
          [b["isbn"] for b in answer["items"]])

after = exposures()
check("readers in the experiment after these requests", len(before), len(after))
if args.step == "decided":
    check("views counted after the decision", 0, sum(int(after[r][1]) - int(before[r][1]) for r in before))

path = args.run_dir / "checks.csv"
new = not path.exists()
with open(path, "a", newline="\n", encoding="utf-8") as f:
    out = csv.writer(f, lineterminator="\n")
    if new:
        out.writerow(["step", "check", "expected", "actual", "result"])
    out.writerows(checks)
sys.exit(1 if failed else 0)
