#!/usr/bin/env python3
"""Dark launch and kill switch of a feature of lms-lendings, checked through the gateway (ISSUE-21 / #50, ODSOFT 4.3).

The feature is GET /api/lendings/eligibility. Six states, each one checked for every audience and in every replica:
  1 dark       as deployed: hidden from everyone, except from the staff that asks for the preview; runs in shadow
  2 killed     kill switch: hidden from the staff too, and the shadow stops
  3 dark again on: back to the state before the kill, not to a wider one
  4 public     everyone sees it (each reader, only his own answer)
  5 killed     the emergency that matters: a feature that is in use disappears
  6 dark       the state it is left in
Before and after each change the requests go on at a high rate, to measure how long the old state is still seen. No
container may start or be updated during the test: that is what tells a switch from a deployment.

Writes checks.csv (every check), switch-probes.csv (every request around each change), shadow.csv, history.json,
replicas-before.txt / replicas-after.txt and dark-launch.json. Exit 0 when every check passes. Standard library only.
"""
import argparse
import csv
import http.client
import json
import os
import re
import subprocess
import sys
import threading
import time
from pathlib import Path
from urllib.parse import urlparse

FEATURE = "lending-eligibility"
ROUTE = "/api/lendings/eligibility"
ADMIN = "/api/lendings/features/" + FEATURE
PREVIEW = {"X-LMS-Preview": FEATURE}


class Client:
    def __init__(self, base):
        self.address = urlparse(base).netloc
        self.connection = None

    def __call__(self, method, path, token=None, headers=None, body=None):
        headers = dict(headers or {})
        if token:
            headers["Authorization"] = "Bearer " + token
        if body is not None:
            body = json.dumps(body)
            headers["Content-Type"] = "application/json"
        for attempt in (1, 2):
            try:
                if self.connection is None:
                    self.connection = http.client.HTTPConnection(self.address, timeout=10)
                self.connection.request(method, path, body, headers)
                response = self.connection.getresponse()
                return response.status, response.read().decode("utf-8", "replace"), response.headers
            except (http.client.HTTPException, OSError):
                # A connection that the server closed while idle: once more, only for reads
                self.connection = None
                if attempt == 2 or method != "GET":
                    raise


def docker(*args):
    return subprocess.run(["docker", *args], capture_output=True, text=True, encoding="utf-8", check=True).stdout


class Test:
    def __init__(self, args):
        self.args, self.run = args, args.run_dir
        self.call = Client(args.gateway_url)
        self.replicas = [Client(url) for url in args.replica]
        self.checks, self.probes, self.shadows, self.switches = [], [], [], []
        self.stage = "0 setup"
        password = os.environ.get("LMS_LIBRARIAN_PASSWORD", "Mariaroberta!123")
        self.staff = self.login(os.environ.get("LMS_LIBRARIAN_USER", "maria@gmail.com"), password)
        self.reader = self.login("manuel@gmail.com", "Manuelino123!")
        self.number = json.loads(self.call("GET", "/api/readers", self.reader)[1])["readerNumber"]
        others = json.loads(self.call("GET", "/api/readers", self.staff)[1])
        self.other = next(r["readerNumber"] for r in others if r["readerNumber"] != self.number)

    def login(self, user, password):
        status, _, headers = self.call("POST", "/api/public/login", body={"username": user, "password": password})
        token = (headers.get("Authorization") or "").removeprefix("Bearer ").strip()
        if status != 200 or not token:
            sys.exit(f"login of {user} failed: HTTP {status}")
        return token

    def check(self, where, what, expected, actual):
        ok = expected == actual
        self.checks.append([self.stage, where, what, expected, actual, "PASS" if ok else "FAIL"])
        print(f"{'PASS' if ok else 'FAIL'}  [{self.stage}] {where}: {what} ({actual}{'' if ok else f', expected {expected}'})",
              flush=True)

    def event(self, name, detail=""):
        with open(self.run / "events.csv", "a", encoding="utf-8", newline="\n") as f:
            if f.tell() == 0:
                f.write("timestamp_utc,event,detail\n")
            now = time.time()
            stamp = time.strftime("%Y-%m-%dT%H:%M:%S", time.gmtime(now)) + f".{int(now % 1 * 1000):03d}Z"
            f.write(f'{stamp},{name},"{detail}"\n')

    # ---------------------------------------------------------------- what each audience sees
    def audiences(self, staff, preview, reader):
        """Expected status for: staff without the header, staff with it, reader with his own number."""
        path = f"{ROUTE}?readerNumber={self.number}"
        for where, call in [("gateway", self.call)] + [(f"replica {i}", c) for i, c in enumerate(self.replicas, 1)]:
            self.check(where, "staff without the preview header", staff, call("GET", path, self.staff)[0])
            self.check(where, "staff with the preview header", preview, call("GET", path, self.staff, PREVIEW)[0])
            self.check(where, "reader", reader, call("GET", path, self.reader)[0])
            self.check(where, "reader with the preview header", reader, call("GET", path, self.reader, PREVIEW)[0])
            self.check(where, "without a token", 401, call("GET", path)[0])
            if reader == 404:
                # Hidden means equal to a route that does not exist, also when the parameter is missing
                unknown = call("GET", "/api/lendings/nothing", self.reader)
                hidden = call("GET", ROUTE, self.reader)
                self.check(where, "same answer as an unknown route", "yes",
                           "yes" if (hidden[0], hidden[1]) == (unknown[0], unknown[1].replace("nothing", "eligibility")) else "no")
            else:
                self.check(where, "reader asking for another reader", 403,
                           call("GET", f"{ROUTE}?readerNumber={self.other}", self.reader)[0])
            # The rest of the service does not notice
            self.check(where, "GET /api/lendings/avgDuration", 200, call("GET", "/api/lendings/avgDuration", self.staff)[0])

    # ---------------------------------------------------------------- shadow
    def shadow(self):
        """Comparisons of all the replicas, from their metrics."""
        total = {"match": 0, "mismatch": 0, "error": 0, "dropped": 0}
        seconds = count = 0.0
        for replica in self.replicas:
            text = replica("GET", "/actuator/prometheus")[1]
            for outcome in total:
                m = re.search(r'^feature_shadow_comparisons_total\{[^}]*outcome="' + outcome + r'"[^}]*\} (\S+)', text, re.M)
                total[outcome] += int(float(m[1])) if m else 0
            m = re.search(r"^feature_shadow_duration_seconds_sum\S* (\S+)", text, re.M)
            seconds += float(m[1]) if m else 0
            m = re.search(r"^feature_shadow_duration_seconds_count\S* (\S+)", text, re.M)
            count += float(m[1]) if m else 0
        total["average_ms"] = round(1000 * seconds / count, 2) if count else None
        self.shadows.append([self.stage, *total.values()])
        return total

    def shadow_runs(self, expected, seconds=6):
        before = self.shadow()
        time.sleep(seconds)
        after = self.shadow()
        compared = sum(after[k] - before[k] for k in ("match", "mismatch", "error"))
        self.check("replicas", f"shadow comparisons in {seconds} s of real lendings", "some" if expected else "none",
                   "some" if compared else "none")
        for outcome in ("mismatch", "error", "dropped"):
            self.check("replicas", f"shadow: {outcome} since the start", 0, after[outcome])

    # ---------------------------------------------------------------- change of state, under requests
    def switch(self, stage, change, reason, visible_after, token, headers=None):
        """Asks for the change through the gateway while probing every replica, from 1 s before to 2 s after it, as the
        user of token and headers."""
        self.stage = stage
        path = f"{ROUTE}?readerNumber={self.number}"
        stop, lines, errors = threading.Event(), [], []

        def probe(index, url, token, headers):
            call = Client(url)
            while not stop.is_set():
                sent = time.time()
                try:
                    status = call("GET", path, token, headers)[0]
                except (http.client.HTTPException, OSError) as ex:
                    errors.append(repr(ex))
                    status = 0
                lines.append((sent, time.time(), index, status))
                time.sleep(0.005)

        threads = [threading.Thread(target=probe, args=(i, url, token, headers))
                   for i, url in enumerate(self.args.replica * 2)]
        for t in threads:
            t.start()
        time.sleep(1)
        asked = time.time()
        status, body, _ = self.call("PATCH", ADMIN, self.staff, body={**change, "reason": reason})
        done = time.time()
        self.event("feature_changed", f"{stage}: {json.dumps(change)}".replace('"', "'"))
        time.sleep(2)
        stop.set()
        for t in threads:
            t.join()
        self.check("gateway", "change accepted", 200, status)
        seen = 200 if visible_after else 404
        # Sent after the change was confirmed: nobody may still get the previous state
        late = [x for x in lines if x[0] >= done and x[3] != seen]
        self.check("replicas", "requests with the old state after the confirmation", 0, len(late))
        self.check("replicas", "requests without an answer", 0, sum(x[3] == 0 for x in lines))
        first = min((x[1] for x in lines if x[1] >= asked and x[3] == seen), default=None)
        last_old = max((x[1] for x in lines if x[3] != seen), default=None)
        previous = {x[3] for x in lines if x[1] < asked}
        self.switches.append({
            "stage": stage, "change": change, "revision": json.loads(body).get("revision") if status == 200 else None,
            "status_before": sorted(previous), "status_after": seen,
            "change_confirmed_ms": round(1000 * (done - asked)),
            "first_new_answer_ms": round(1000 * (first - asked)) if first else None,
            "last_old_answer_ms": round(1000 * (last_old - asked)) if last_old and last_old > asked else None,
            "requests": len(lines), "requests_after_confirmation": sum(x[0] >= done for x in lines)})
        self.probes += [[stage, round(1000 * (sent - asked), 1), round(1000 * (got - asked), 1),
                         1 + index % len(self.args.replica), code] for sent, got, index, code in sorted(lines)]

    def containers(self):
        ids = docker("ps", "-q", "--no-trunc", "--filter", "label=com.docker.swarm.service.name=" + self.args.service).split()
        lines = sorted(docker("inspect", "--format", "{{.Name}} {{.Config.Image}} started={{.State.StartedAt}} "
                              "restarts={{.RestartCount}} {{.State.Status}}", *ids).splitlines())
        version = docker("service", "inspect", "--format", "service version={{.Version.Index}}", self.args.service).strip()
        return "\n".join(lines + [version]) + "\n"

    def execute(self):
        before = self.containers()
        (self.run / "replicas-before.txt").write_text(before, encoding="utf-8")
        state = json.loads(self.call("GET", ADMIN, self.staff)[1])
        first_revision = state["revision"]
        if not state["enabled"] or state["exposure"] != "DARK":
            sys.exit(f"the feature must start dark and on: {state}")

        self.stage = "1 dark"
        self.audiences(staff=404, preview=200, reader=404)
        self.shadow_runs(True)
        self.check("gateway", "a reader cannot change the feature", 403,
                   self.call("PATCH", ADMIN, self.reader, body={"exposure": "PUBLIC", "reason": "x"})[0])

        self.switch("2 killed while dark", {"enabled": False}, "drill: kill switch while dark", False, self.staff, PREVIEW)
        self.audiences(staff=404, preview=404, reader=404)
        self.shadow_runs(False)

        self.switch("3 dark again", {"enabled": True}, "drill: on again", True, self.staff, PREVIEW)
        self.audiences(staff=404, preview=200, reader=404)

        self.switch("4 public", {"exposure": "PUBLIC"}, "drill: public", True, self.reader)
        self.audiences(staff=200, preview=200, reader=200)
        self.shadow_runs(False)

        self.switch("5 killed while public", {"enabled": False}, "drill: kill switch while public", False, self.reader)
        self.audiences(staff=404, preview=404, reader=404)

        self.stage = "6 left dark"
        self.check("gateway", "dark before on", 200,
                   self.call("PATCH", ADMIN, self.staff, body={"exposure": "DARK", "reason": "drill: end"})[0])
        self.check("gateway", "on", 200,
                   self.call("PATCH", ADMIN, self.staff, body={"enabled": True, "reason": "drill: end"})[0])
        self.audiences(staff=404, preview=200, reader=404)
        self.shadow_runs(True)

        history = json.loads(self.call("GET", ADMIN + "/history", self.staff)[1])
        history = [h for h in history if h["revision"] > first_revision]
        self.check("gateway", "changes in the history", 6, len(history))
        (self.run / "history.json").write_text(json.dumps(history, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        after = self.containers()
        (self.run / "replicas-after.txt").write_text(after, encoding="utf-8")
        self.check("swarm", "same containers, start times and service version (no deployment)", "yes",
                   "yes" if after == before else "no")

    def write(self):
        def table(name, header, lines):
            with open(self.run / name, "w", newline="", encoding="utf-8") as f:
                csv.writer(f).writerows([header, *lines])
        table("checks.csv", ["stage", "where", "check", "expected", "actual", "result"], self.checks)
        table("switch-probes.csv", ["stage", "sent_ms", "answered_ms", "replica", "status"], self.probes)
        table("shadow.csv", ["stage", "match", "mismatch", "error", "dropped", "average_ms"], self.shadows)
        failed = sum(c[-1] == "FAIL" for c in self.checks)
        result = {"checks": len(self.checks), "failed": failed, "switches": self.switches,
                  "shadow_at_the_end": dict(zip(["match", "mismatch", "error", "dropped", "average_ms"], self.shadows[-1][1:]))}
        (self.run / "dark-launch.json").write_text(json.dumps(result, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(json.dumps(result, ensure_ascii=False))
        return failed


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--gateway-url", required=True)
    parser.add_argument("--replica", action="append", required=True, help="url of one replica (repeat for each one)")
    parser.add_argument("--service", required=True, help="Swarm service, e.g. lms-staging_lendings")
    parser.add_argument("--run-dir", type=Path, required=True)
    args = parser.parse_args()
    test = Test(args)
    try:
        test.execute()
    finally:
        failed = test.write()
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
