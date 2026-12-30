#!/usr/bin/env python3
"""QA-API-01 / QA-COMPAT-01 (ISSUE-29 / #58): the Postman collection of Projeto_1, unchanged requests, run on the
monolith and on the microservices behind the gateway, and compared request by request.

  p1_collection.py --stack <swarm-stack> --p2 http://localhost:8200 [--p1-image lmsmonolith:0.0.1-SNAPSHOT] [--delay-ms 1000]

Needs a non-production environment of infra/environments (it writes to it, also in SQL) and the image of the monolith
(infra/lms-monolith). The monolith is started here and removed at the end.

The collection depends on the start-up data of P1. In P2 the same situations are created first, through the API: the
readers 4 to 7, three copies of the books it lends, a reader with 5 active lendings (the limit) and one with a returned and an overdue lending
(a lending cannot be created overdue, so its dates are changed in the database of lms-lendings). Only the parameters
that name P1 data are replaced, in P2: the numbers of those two lendings, the period and month of the statistics and the ISBN of the new book.
A response is compared by status, by the tests of the collection and by structure: a field of P1 that is missing in P2,
or that has another type or date format, is a difference; an additional field is not.
Results in results/<date>_p1-collection/: comparison.csv and summary.md. Standard library only; Newman runs in Docker.
"""
import argparse
import csv
import datetime as dt
import json
import re
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request
import uuid
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
COLLECTION = "Docs/ARQSOFT/Postman/new/Psoft-G1.postman_collection.json"
NEWMAN = "postman/newman:6.1.3-alpine"
YEAR = dt.date.today().year
LIBRARIAN, MANUEL = ("maria@gmail.com", "Mariaroberta!123"), ("manuel@gmail.com", "Manuelino123!")
P1_READERS = [("catarina@gmail.com", "Catarinamartins!123", "Catarina Martins"), ("marcelo@gmail.com", "Marcelosousa!123", "Marcelo Sousa"),
              ("luis@gmail.com", "Luismontenegro!123", "Luis Montenegro"), ("antonio@gmail.com", "Antoniocosta!123", "Antonio Costa")]
BOOKS = ["9789720706386", "9789723716160", "9789895612864", "9782722203402", "9789722328296", "9789895702756"]


class Api:
    def __init__(self, base):
        self.base = base.rstrip("/")

    def call(self, method, path, body=None, token=None, form=None, etag=None):
        headers, data = {}, None
        if body is not None:
            headers["Content-Type"], data = "application/json", json.dumps(body).encode()
        if form is not None:
            boundary = uuid.uuid4().hex
            headers["Content-Type"] = f"multipart/form-data; boundary={boundary}"
            data = "".join(f'--{boundary}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n' for k, v in form).encode() + f"--{boundary}--\r\n".encode()
        if token:
            headers["Authorization"] = token if token.startswith("Bearer") else f"Bearer {token}"
        if etag:
            headers["If-Match"] = etag
        try:
            with urllib.request.urlopen(urllib.request.Request(self.base + "/api" + path, data, headers, method=method), timeout=20) as r:
                return r.status, r.headers, json.loads(r.read() or b"null")
        except urllib.error.HTTPError as error:
            return error.code, error.headers, error.read().decode(errors="replace")

    def login(self, account):
        status, headers, _ = self.call("POST", "/public/login", {"username": account[0], "password": account[1]})
        if status != 200:
            sys.exit(f"login of {account[0]}: HTTP {status}")
        return headers["Authorization"]


def docker(*command):
    return subprocess.run(["docker", *command], capture_output=True, text=True, encoding="utf-8", check=True).stdout.strip()


def sql(stack, owner, query):
    container = docker("ps", "-q", "--filter", f"label=com.docker.swarm.service.name={stack}_postgres-{owner}")
    return docker("exec", container, "psql", "-U", "lms", "-d", f"{owner}_1", "-Atc", query)


def expect(status, answer, wanted, what):
    if status not in wanted:
        sys.exit(f"{what}: HTTP {status} {answer}")
    return answer


def prepare(api, stack):
    """The situations of the P1 start-up data. Returns the numbers of a returned and of an overdue lending."""
    librarian = api.login(LIBRARIAN)
    for email, password, name in P1_READERS:
        if api.call("POST", "/public/login", {"username": email, "password": password})[0] != 200:
            form = [("username", email), ("password", password), ("fullName", name), ("birthDate", "1995-06-02"),
                    ("phoneNumber", "912345678"), ("gdpr", "true"), ("marketing", "false"), ("thirdParty", "false")]
            status, _, answer = api.call("POST", "/readers", form=form)
            expect(status, answer, (201,), f"register {email}")
    for isbn in BOOKS:
        copies = int(sql(stack, "lendings", f"select count(*) from book_copy_replicas where isbn = '{isbn}'"))
        for _ in range(copies, 3):
            status, _, answer = api.call("POST", f"/books/{isbn}/copies", token=librarian)
            expect(status, answer, (200, 201), f"copy of {isbn}")
    deadline = time.time() + 30
    while time.time() < deadline and int(sql(stack, "lendings", f"select count(*) from reader_replicas where reader_number = '{YEAR}/7'")) == 0:
        time.sleep(1)
    time.sleep(3)

    def lend(reader, isbn):
        status, _, answer = api.call("POST", "/lendings", {"isbn": isbn, "readerNumber": f"{YEAR}/{reader}"}, librarian)
        return expect(status, answer, (201,), f"lending of {isbn} to {reader}")["lendingNumber"]

    active = int(sql(stack, "lendings", f"select count(*) from lendings where reader_number = '{YEAR}/2' and returned_date is null"))
    for isbn in BOOKS[active:5]:
        lend(2, isbn)
    # What an earlier run left lent to the reader 1: an overdue lending refuses the new ones
    manuel = api.login(MANUEL)
    for number in sql(stack, "lendings", f"select lending_number from lendings where reader_number = '{YEAR}/1' and returned_date is null").split():
        api.call("PATCH", f"/lendings/{number}", token=manuel)
    returned = lend(1, BOOKS[0])
    status, _, answer = api.call("PATCH", f"/lendings/{returned}", token=manuel)
    expect(status, answer, (200,), "return")
    overdue = lend(1, BOOKS[4])
    sql(stack, "lendings", f"update lendings set start_date = current_date - 40, limit_date = current_date - 10 where lending_number = '{overdue}'")
    time.sleep(3)                                            # the statistics and the copies of the readers follow by events
    return returned, overdue


def new_isbn():
    digits = "978" + str(uuid.uuid4().int)[:9]
    return digits + str(-sum(int(d) * (3 if i % 2 else 1) for i, d in enumerate(digits)) % 10)


def adapt(collection, returned, overdue):
    """The collection with the parameters that name P1 start-up data pointing at the equivalent P2 data."""
    today = dt.date.today()
    text = collection
    for old, new in (("lendings/2024/1\"", f"lendings/{returned}\""), ("lendings/2024/6\"", f"lendings/{overdue}\""),
                     ("startDate=2024-01-01", f"startDate={YEAR}-01-01"), ("endDate=2024-06-30", f"endDate={YEAR}-12-31"),
                     ("9780132350884", new_isbn()), ("endDate=2024-06-01", f"endDate={YEAR}-12-31")):
        assert old in text, f"the collection has no {old}"
        text = text.replace(old, new)
    data = json.loads(text)

    def walk(items):
        for item in items:
            if "item" in item:
                walk(item["item"])
                continue
            url = item["request"]["url"]
            if isinstance(url, dict):                        # Newman uses "raw" when the parts are not there
                item["request"]["url"] = url["raw"]
            if item["name"] == "GetAverageLendingsPerGenre":
                body = item["request"]["body"]
                body["raw"] = re.sub(r'("month":\s*)5', rf"\g<1>{today.month}", body["raw"].replace("2024", str(YEAR)))
    walk(data["item"])
    return data


def newman(name, collection, host, delay, folder):
    (folder / f"{name}.json").write_text(json.dumps(collection), encoding="utf-8")
    process = subprocess.run(["docker", "run", "--rm", "--add-host", "host.docker.internal:host-gateway", "-v", f"{folder.as_posix()}:/etc/newman",
                    NEWMAN, "run", f"{name}.json", "--global-var", f"host={host}", "--global-var", "baseUrl=/api", "--env-var", f"host={host}",
                    "--env-var", "baseUrl=/api", *(["--delay-request", str(delay)] if delay else []), "--timeout-request", "20000", "-r", "json",
                    "--reporter-json-export", f"{name}-out.json"], capture_output=True, text=True, encoding="utf-8")
    if not (folder / f"{name}-out.json").is_file():
        sys.exit(f"Newman did not run on {name}: {process.stdout[-600:]} {process.stderr[-600:]}")
    run = json.loads((folder / f"{name}-out.json").read_text(encoding="utf-8"))["run"]
    rows = []
    for execution in run["executions"]:
        response = execution.get("response") or {}
        body = bytes((response.get("stream") or {}).get("data", [])).decode(errors="replace")
        rows.append({"name": execution["item"]["name"], "method": execution["request"]["method"],
                     "path": "/" + "/".join(execution["request"]["url"].get("path", [])), "status": response.get("code"),
                     "failed": [a["assertion"] for a in execution.get("assertions", []) if a.get("error")], "body": body})
    return rows


def kind(value):
    if isinstance(value, str):
        return "date" if re.fullmatch(r"\d{4}-\d{2}-\d{2}", value) else "text"
    return "number" if isinstance(value, (int, float)) and not isinstance(value, bool) else type(value).__name__


def differences(one, two, path=""):
    """What P1 has and P2 does not. A null or an empty list says nothing about the type."""
    if one is None or two is None:
        return []
    if isinstance(one, dict) and isinstance(two, dict):
        found = [f"missing {path}{key}" for key in one if key not in two]
        return found + [d for key in one if key in two for d in differences(one[key], two[key], f"{path}{key}.")]
    if isinstance(one, list) and isinstance(two, list):
        return differences(one[0], two[0], path) if one and two else []
    return [] if kind(one) == kind(two) else [f"{path.rstrip('.')}: {kind(one)} -> {kind(two)}"]


def structure(one, two):
    try:
        return differences(json.loads(one), json.loads(two))
    except ValueError:
        return []


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--stack", required=True)
    parser.add_argument("--p2", required=True)
    parser.add_argument("--p1-image", default="lmsmonolith:0.0.1-SNAPSHOT")
    parser.add_argument("--p1-port", type=int, default=8501)
    parser.add_argument("--delay-ms", type=int, default=1000, help="pause between requests: the reads of P2 follow the writes")
    args = parser.parse_args()
    if "production" in args.stack:
        sys.exit("this test writes data: not in production")
    source = next(p for p in (ROOT / "Projeto_1").glob("[Dd]ocs/ARQSOFT/Postman/new/*collection.json"))
    collection = source.read_text(encoding="utf-8")
    name = f"{args.stack}-p1-baseline"
    subprocess.run(["docker", "rm", "-f", name], capture_output=True)
    docker("run", "-d", "--name", name, "-p", f"127.0.0.1:{args.p1_port}:8080", "-e", "SPRING_PROFILES_ACTIVE=bootstrap", "-e", "PORT=8080",
           "-e", "GOOGLE_BOOKS_API_KEY=", "-e", "NINJAS_API_KEY=", args.p1_image)
    try:
        api = Api(args.p2.replace("localhost", "127.0.0.1"))
        returned, overdue = prepare(api, args.stack)
        for _ in range(60):
            try:
                if Api(f"http://127.0.0.1:{args.p1_port}").call("POST", "/public/login", {"username": LIBRARIAN[0], "password": LIBRARIAN[1]})[0] == 200:
                    break
            except OSError:
                pass
            time.sleep(2)
        with tempfile.TemporaryDirectory() as temporary:
            folder = Path(temporary)
            p1 = newman("p1", json.loads(collection), f"http://host.docker.internal:{args.p1_port}", 0, folder)
            p2 = newman("p2", adapt(collection, returned, overdue), args.p2.replace("localhost", "host.docker.internal"), args.delay_ms, folder)
    finally:
        subprocess.run(["docker", "rm", "-f", name], capture_output=True)

    rows = []
    for one, two in zip(p1, p2, strict=True):
        found = structure(one["body"], two["body"]) if one["status"] == two["status"] and one["status"] < 400 else []
        equal = one["status"] == two["status"] and not two["failed"] and not found
        rows.append([one["name"], one["method"], one["path"], one["status"], two["status"], "; ".join(one["failed"]), "; ".join(two["failed"]),
                     "; ".join(found), "yes" if equal else "no"])
        if not equal:
            print(rows[-1], "\n  P1", one["body"][:200].replace("\n", " "), "\n  P2", two["body"][:200].replace("\n", " "))
    equal = sum(row[-1] == "yes" for row in rows)
    run = HERE / "results" / f"{dt.datetime.now(dt.timezone.utc):%Y%m%d-%H%M%S}_p1-collection"
    run.mkdir(parents=True)
    with open(run / "comparison.csv", "w", encoding="utf-8", newline="") as file:
        writer = csv.writer(file, lineterminator="\n")
        writer.writerow(("request", "method", "path_p1", "status_p1", "status_p2", "failed_tests_p1", "failed_tests_p2", "structure", "equal"))
        writer.writerows(rows)
    images = sorted(set(docker("service", "ls", "--filter", f"label=com.docker.stack.namespace={args.stack}", "--format", "{{.Image}}").split()))
    summary = [f"# {run.name}", "", f"- Collection: `Projeto_1/{COLLECTION}`, {len(rows)} requests; pause between P2 requests: {args.delay_ms} ms",
               f"- Same status, tests passed and P1 structure kept: **{equal} of {len(rows)}**",
               f"- Tests of the collection failed: P1 {sum(bool(r[5]) for r in rows)}, P2 {sum(bool(r[6]) for r in rows)}",
               "- P2 images: " + ", ".join(f"`{i}`" for i in images if "lms-" in i), "", "| Request | P1 | P2 | Difference |", "|---|---:|---:|---|"]
    summary += [f"| {r[0]} `{r[1]} {r[2]}` | {r[3]} | {r[4]} | {r[6] or r[7] or 'status'} |" for r in rows if r[-1] == "no"]
    (run / "summary.md").write_text("\n".join(summary) + "\n", encoding="utf-8")
    print("\n".join(summary[2:5]), f"\nEvidence in {run}")
    return 0 if equal == len(rows) else 1


if __name__ == "__main__":
    sys.exit(main())
