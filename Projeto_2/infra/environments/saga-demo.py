#!/usr/bin/env python3
"""Shows one Saga live, from the request to the same outcome in every service (defence of ARQSOFT, ISSUE-29 / #58).

  saga-demo.py <development|staging> rf1 [--timeout]             consolidation of a redundant genre
  saga-demo.py <development|staging> rf2 [--timeout | --refuse]  closure of the membership of a reader
  saga-demo.py <development|staging> rf3 [--timeout]             loss of a lent copy

  --timeout  a participant is stopped first: the Saga is cancelled after its 60 s and every service goes back
  --refuse   the reader still has a lending, and lms-lendings refuses the closure

The requests go through the gateway; the states are read in the database of each service. Each run creates its own genre,
book, reader and lending, so it can be repeated. They stay there, hence never in production.
STACK and GATEWAY_PORT in the shell win over the .env file, as in environment.sh. Standard library only.
"""
from __future__ import annotations

import argparse
import json
import os
import sys
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[1] / "campaigns" / "availability"))
from scenario import LIBRARIAN, Run, docker  # noqa: E402

ISBN_LENT = "9789720706386"
TARGET_GENRE = "Fantasia"
# The participant that --timeout stops
PARTNER = {"rf1": "readers", "rf2": "lendings", "rf3": "readers"}


def environment(name: str) -> tuple[str, str]:
    values = dict(line.split("=", 1) for line in (HERE / f"{name}.env").read_text(encoding="utf-8").splitlines()
                  if "=" in line and not line.startswith("#"))
    stack, port = (os.environ.get(k, values[k]).strip().strip('"') for k in ("STACK", "GATEWAY_PORT"))
    if "production" in stack:
        sys.exit("The demonstration creates data: not in production")
    return stack, os.environ.get("GATEWAY_URL", f"http://localhost:{port}")


class Demo(Run):
    def __init__(self, a: argparse.Namespace):
        super().__init__(a)
        self.t0 = time.time()
        self.librarian = ""

    def say(self, text: str) -> None:
        print(f"[{self.a.saga} {time.time() - self.t0:5.1f} s] {text}", flush=True)

    def form(self, method: str, path: str, fields: dict, token: str | None = None) -> bytes:
        body = "".join(f'--lms\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n' for k, v in fields.items())
        code, _, raw = self.call(method, path, (body + "--lms--\r\n").encode(), token, "multipart/form-data; boundary=lms")
        if code not in (200, 201):
            sys.exit(f"{method} {path}: HTTP {code} {raw[:300]!r}")
        return raw

    def post(self, path: str, body=None, expected: int = 201) -> dict:
        code, _, raw = self.call("POST", path, body, self.librarian)
        if code != expected:
            sys.exit(f"POST {path}: HTTP {code} {raw[:300]!r}")
        return json.loads(raw) if raw else {}

    # --- data of this run -------------------------------------------------------------------------------------------
    def reader(self, **extra) -> tuple[str, str]:
        user = f"demo-{self.a.saga}-{self.a.seed}@example.org"
        self.form("POST", "/api/readers", {"username": user, "password": f"Demo!{self.a.seed}Reader", "fullName": "Leitor Demo",
                                           "birthDate": "1990-01-01", "phoneNumber": f"9{self.a.seed:08d}", "gdpr": "true", **extra})
        self.wait("reader in lms-lendings", lambda: self.psql("lendings_1", f"SELECT 1 FROM reader_replicas WHERE username = '{user}'"), 15)
        self.wait("account", lambda: self.psql("users_1", f"SELECT 1 FROM t_user WHERE username = '{user}'"), 15)
        return user, self.psql("readers_1", f"SELECT reader_number FROM reader_details WHERE username = '{user}'")[0][0]

    def lending(self, reader: str) -> str:
        free = f"SELECT count(*) FROM book_copy_replicas WHERE isbn = '{ISBN_LENT}' AND status = 'AVAILABLE'"
        before = int(self.psql("lendings_1", free)[0][0])
        self.post(f"/api/books/{ISBN_LENT}/copies")
        self.wait("copy in lms-lendings", lambda: int(self.psql("lendings_1", free)[0][0]) > before, 15)
        number = self.post("/api/lendings", {"isbn": ISBN_LENT, "readerNumber": reader})["lendingNumber"]
        self.wait("lending in lms-books and lms-readers", lambda: self.psql(
            "books_1", f"SELECT 1 FROM book_copy WHERE lending_number = '{number}'") and self.psql(
            "readers_1", f"SELECT 1 FROM reader_lendings WHERE lending_number = '{number}'"), 15)
        return number

    # --- what each Saga needs: request, where its status is, state of every service, and the only two consistent ends ----
    def rf1(self):
        genre = f"Fantástico {self.a.seed}"
        # No endpoint creates genres on their own
        self.psql("books_1", f"INSERT INTO genre(pk, genre) SELECT max(pk) + 1000, '{genre}' FROM genre")
        digits = f"978{self.a.seed:09d}"
        isbn = digits + str(-sum(int(d) * (3 if i % 2 else 1) for i, d in enumerate(digits)) % 10)
        self.form("PUT", f"/api/books/{isbn}", {"title": f"Livro Demo {self.a.seed}", "genre": genre, "authors": "1",
                                                "description": "Saga demonstration"}, self.librarian)
        user, _ = self.reader(interestList=genre)

        def query() -> str:
            code, _, raw = self.call("GET", f"/api/books/{isbn}", token=self.librarian)
            return json.loads(raw)["genre"] if code == 200 else f"HTTP {code}"
        self.wait("book in the read model", lambda: query() == genre, 15)

        def state() -> str:
            book = self.psql("books_1", f"SELECT g.genre FROM book b JOIN genre g ON g.pk = b.genre_pk WHERE b.isbn = '{isbn}'")
            left = self.psql("books_1", f"SELECT 1 FROM genre WHERE genre = '{genre}'")
            likes = self.psql("readers_1", "SELECT * FROM reader_interests i JOIN reader_details r ON r.id = i.reader_id "
                                           f"WHERE r.username = '{user}'")
            return (f"book in {book[0][0]}, catalogue (MongoDB) in {query()}, reader interested in "
                    f"{genre if any(genre in row for row in likes) else TARGET_GENRE if any(TARGET_GENRE in row for row in likes) else likes}"
                    f", redundant genre {'exists' if left else 'removed'}")

        def ends(name: str, left: str) -> str:
            return f"book in {name}, catalogue (MongoDB) in {name}, reader interested in {name}, redundant genre {left}"
        return ("/api/genres/consolidations", {"sourceGenre": genre, "targetGenre": TARGET_GENRE}, "/api/genres/consolidations/",
                state, ends(TARGET_GENRE, "removed"), ends(genre, "exists"))

    def rf2(self):
        user, number = self.reader()
        if self.a.refuse:
            self.say(f"lending {self.lending(number)} still active")
        return (f"/api/readers/{number}/closure-requests", None, "/api/readers/closure-requests/", lambda: self.closure_state(user),
                self.CONSISTENT["rf2"][True], self.CONSISTENT["rf2"][False])

    def rf3(self):
        _, number = self.reader()
        lending = self.lending(number)
        return (f"/api/lendings/{lending}/loss", None, "/api/lendings/losses/", lambda: self.loss_state(lending, number),
                self.CONSISTENT["rf3"][True], self.CONSISTENT["rf3"][False])

    def show(self) -> int:
        self.librarian = self.token()
        path, body, status_path, state, done, undone = getattr(self, self.a.saga)()
        self.say(f"before: {state()}")
        partner, replicas = PARTNER[self.a.saga], 0
        if self.a.timeout:
            replicas = len(self.containers(partner))
            docker("service", "scale", "--detach", f"{self.svc(partner)}=0")
            self.wait(f"{partner} stopped", lambda: not self.containers(partner), 30)
            self.say(f"lms-{partner} stopped")
        try:
            self.t0 = time.time()
            saga = self.post(path, body, 202)
            self.say(f"POST {path} -> 202, saga {saga['sagaId']} {saga['status']}")
            seen = ""

            def finished() -> bool:
                nonlocal saga, seen
                code, _, raw = self.call("GET", status_path + saga["sagaId"], token=self.librarian)
                saga = json.loads(raw) if code == 200 else saga
                if (now := state()) != seen:
                    seen = now
                    self.say(f"{saga['status']}: {now}")
                return saga["status"] != "PENDING"
            self.wait("end of the saga", finished, 30, 0.1)
            reason = saga.get("failureReason") or saga.get("reason")
            self.say(f"GET {status_path}... -> {saga['status']}" + (f" ({reason})" if reason else ""))
        finally:
            if self.a.timeout:
                docker("service", "scale", "--detach", f"{self.svc(partner)}={replicas}")
        if self.a.timeout:
            self.say(f"lms-{partner} starting again: it still has the late event of this saga")
            self.wait(f"{partner} healthy", lambda: self.healthy(partner) == replicas, 60)
            self.wait("its queues empty", lambda: self.waiting(partner) == 0, 30, 1)
            # Healthy is not enough for the next request: every gateway has to see it first
            self.wait(f"{partner} in the gateway", lambda: all(self.call("GET", f"/api/{partner}", token=self.librarian)[0]
                                                               not in (404, 503) for _ in range(6)), 15, 1)
        expected = done if saga["status"] == "COMPLETED" else undone
        end = time.time() + 20
        while (last := state()) != expected and time.time() < end:
            time.sleep(0.2)
        wanted = "CANCELLED" if self.a.timeout else "REJECTED" if self.a.refuse else "COMPLETED"
        ok = last == expected and saga["status"] == wanted
        self.say(f"after: {last}")
        self.say("consistent: " + ("every service applied it" if expected == done else "no service kept it")
                 if ok else f"NOT as expected: {wanted} and '{expected}'")
        return 0 if ok else 1

    def waiting(self, service: str) -> int:
        """Messages of the queues of this service that were not confirmed yet."""
        rows = docker("exec", self.containers("rabbitmq")[0], "rabbitmqctl", "-q", "list_queues", "--no-table-headers", "name", "messages")
        return sum(int(n) for q, n in (r.split("\t") for r in rows.splitlines() if "\t" in r)
                   if q.startswith(f"lms.{service}.") and not q.endswith(".dlq"))


if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("environment", choices=("development", "staging"))
    p.add_argument("saga", choices=tuple(PARTNER))
    group = p.add_mutually_exclusive_group()
    group.add_argument("--timeout", action="store_true")
    group.add_argument("--refuse", action="store_true")
    a = p.parse_args()
    if a.refuse and a.saga != "rf2":
        p.error("--refuse is only for the rf2")
    for stream in (sys.stdout, sys.stderr):
        stream.reconfigure(encoding="utf-8")
    a.stack, a.gateway = environment(a.environment)
    a.layout, a.run_dir, a.seed = "environment", ".", int(time.time()) % 10**8
    sys.exit(Demo(a).show())
