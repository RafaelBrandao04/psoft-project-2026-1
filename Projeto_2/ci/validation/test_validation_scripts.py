"""Self-tests for Projeto_2/ci/validation scripts using a local stdlib mock HTTP server."""

from __future__ import annotations

import base64
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
from pathlib import Path
import sys
import tempfile
import threading
import unittest
import xml.etree.ElementTree as ET

sys.path.insert(0, str(Path(__file__).resolve().parent))

import post_deploy_validation  # noqa: E402
import smoke_test  # noqa: E402


def _make_fake_jwt(subject: str, roles: str) -> str:
    header = base64.urlsafe_b64encode(b'{"alg":"RS256","typ":"JWT"}').decode().rstrip("=")
    payload = (
        base64.urlsafe_b64encode(json.dumps({"sub": subject, "roles": roles}).encode())
        .decode()
        .rstrip("=")
    )
    return f"{header}.{payload}.sig"


LIB_TOKEN = _make_fake_jwt("1,maria@gmail.com", "LIBRARIAN")
READER_TOKEN = _make_fake_jwt("2,manuel@gmail.com", "READER")


class _MockState:
    health_status: str = "UP"
    commit: str = "5a0c18d1234567890"
    artifact: str = "lms-service"
    lendings_search_broken: bool = False
    lendings_on_monolith: bool = False
    logins_broken: bool = False
    copies_broken: bool = False
    own_account_broken: bool = False
    # Release that answers the requests with the canary/slot header, as Traefik routers do
    candidate_release: str = "2.0.3-candidate"
    dark_slot: str = "green"

    def __init__(self) -> None:
        self.requests: list[tuple[str, str, str | None]] = []  # method, path, canary header
        self.slot_headers: list[tuple[str, str, str | None]] = []  # method, path, X-LMS-Slot header


def _build_handler(state: _MockState) -> type[BaseHTTPRequestHandler]:
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, format: str, *args) -> None:  # noqa: A002
            return

        def _send_json(
            self, status: int, body: object, extra_headers: dict[str, str] | None = None
        ) -> None:
            raw = json.dumps(body).encode("utf-8")
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(raw)))
            if extra_headers:
                for k, v in extra_headers.items():
                    self.send_header(k, v)
            self.end_headers()
            self.wfile.write(raw)

        def _auth_role(self) -> str | None:
            auth = self.headers.get("Authorization", "")
            if auth == f"Bearer {LIB_TOKEN}":
                return "LIBRARIAN"
            if auth == f"Bearer {READER_TOKEN}":
                return "READER"
            return None

        def _record(self) -> tuple[str | None, str | None]:
            canary = self.headers.get("X-LMS-Canary")
            slot = self.headers.get("X-LMS-Slot")
            state.requests.append((self.command, self.path, canary))
            state.slot_headers.append((self.command, self.path, slot))
            return canary, slot

        def do_GET(self) -> None:  # noqa: N802
            canary, slot = self._record()
            if self.path == "/actuator/health/readiness":
                code = 200 if state.health_status == "UP" else 503
                self._send_json(code, {"status": state.health_status})
                return
            if self.path == "/actuator/info":
                is_candidate = canary == "always" or (slot is not None and slot == state.dark_slot)
                self._send_json(
                    200,
                    {
                        "build": {
                            "artifact": state.artifact,
                            "version": "2.0.2",
                            "git": {"commit": state.commit},
                        },
                        "lms": {
                            "role": self.headers.get("X-LMS-Role"),
                            "slot": slot or "blue",
                            "release": state.candidate_release if is_candidate else "live",
                        },
                    },
                )
                return

            role = self._auth_role()
            if self.path == "/api/users/me":
                if not role:
                    self._send_json(401, {"error": "unauthorized"})
                    return
                if state.own_account_broken:
                    self._send_json(500, {"error": "internal"})
                    return
                username = "manuel@gmail.com" if role == "READER" else "maria@gmail.com"
                self._send_json(
                    200,
                    {"id": "2", "username": username, "fullName": "Manuel", "profileVersion": "v1"},
                    extra_headers={"X-Served-By": f"authnusers-{slot or 'blue'}-1"},
                )
                return
            if self.path == "/api/books" or self.path == "/api/books?title=":
                if not role:
                    self._send_json(401, {"error": "unauthorized"})
                    return
                if self.path == "/api/books":
                    self._send_json(404, {"message": "No books found with the provided criteria"})
                    return
                self._send_json(
                    200,
                    {
                        "items": [
                            {
                                "isbn": "9789720706386",
                                "title": "O País das Pessoas de Pernas Para o Ar",
                                "genre": "Infantil",
                            }
                        ]
                    },
                )
                return
            if self.path == "/api/books/9789720706386":
                if not role:
                    self._send_json(401, {"error": "unauthorized"})
                    return
                self._send_json(
                    200,
                    {
                        "isbn": "9789720706386",
                        "title": "O País das Pessoas de Pernas Para o Ar",
                        "genre": "Infantil",
                    },
                    extra_headers={"ETag": '"1"'},
                )
                return
            if self.path == "/api/books/9789720706386/copies":
                if not role:
                    self._send_json(401, {"error": "unauthorized"})
                elif role != "LIBRARIAN":
                    self._send_json(403, {"error": "forbidden"})
                else:
                    self._send_json(200, {"items": []})
                return
            if self.path == "/api/authors" or self.path == "/api/authors?name=":
                if not role:
                    self._send_json(401, {"error": "unauthorized"})
                    return
                if self.path == "/api/authors":
                    self._send_json(400, {"message": "Missing required parameter 'name'"})
                    return
                self._send_json(200, {"items": [{"name": "Manuel Antonio Pina"}]})
                return
            if self.path.startswith("/api/genres/consolidations/"):
                if role != "LIBRARIAN":
                    self._send_json(401 if not role else 403, {})
                    return
                self._send_json(404, {"message": "not found"})
                return
            if self.path == "/api/readers":
                if not role:
                    self._send_json(401, {"error": "unauthorized"})
                elif role == "LIBRARIAN":
                    self._send_json(200, [{"email": "manuel@gmail.com"}])
                else:
                    self._send_json(
                        200, {"email": "manuel@gmail.com"}, extra_headers={"ETag": '"0"'}
                    )
                return
            if self.path == "/api/lendings/overdue" or self.path.startswith("/api/lendings/losses/"):
                if role != "LIBRARIAN":
                    self._send_json(401 if not role else 403, {})
                    return
                # The monolith reads "losses" as the year of a lending number
                self._send_json(400 if state.lendings_on_monolith else 404, {"message": "not found"})
                return
            if self.path.startswith("/api/readers/closure-requests/"):
                if role != "LIBRARIAN":
                    self._send_json(401 if not role else 403, {})
                    return
                self._send_json(404, {"message": "not found"})
                return

            self._send_json(404, {"message": "unknown"})

        def do_POST(self) -> None:  # noqa: N802
            self._record()
            length = int(self.headers.get("Content-Length", "0"))
            raw = self.rfile.read(length) if length else b"{}"
            body = json.loads(raw.decode("utf-8")) if raw else {}
            role = self._auth_role()

            if self.path == "/api/public/login" and state.logins_broken:
                self._send_json(503, {"message": "no available server"})
                return
            if self.path.startswith("/api/books/") and self.path.endswith("/copies"):
                if role != "LIBRARIAN":
                    self._send_json(401 if not role else 403, {})
                elif state.copies_broken:
                    self._send_json(500, {"message": "database unavailable"})
                else:
                    self._send_json(201, {"copyId": "c1"})
                return
            if self.path == "/api/public/login":
                if body.get("username") == "maria@gmail.com" and body.get("password") == "Mariaroberta!123":
                    self._send_json(
                        200,
                        {"username": "maria@gmail.com"},
                        extra_headers={"Authorization": f"Bearer {LIB_TOKEN}"},
                    )
                elif body.get("username") == "manuel@gmail.com" and body.get("password") == "Manuelino123!":
                    self._send_json(
                        200,
                        {"username": "manuel@gmail.com"},
                        extra_headers={"Authorization": f"Bearer {READER_TOKEN}"},
                    )
                else:
                    self._send_json(401, {"error": "invalid credentials"})
                return
            if self.path == "/api/admin/users/search":
                if not role:
                    self._send_json(401, {})
                else:
                    self._send_json(403, {})
                return
            if self.path == "/api/books/search":
                if not role:
                    self._send_json(401, {})
                else:
                    self._send_json(
                        200, {"items": [{"isbn": "9789720706386", "title": "O Ano da Morte"}]}
                    )
                return
            if self.path == "/api/lendings/search":
                if role != "LIBRARIAN":
                    self._send_json(401 if not role else 403, {})
                elif state.lendings_search_broken:
                    self._send_json(500, {"message": "database unavailable"})
                else:
                    self._send_json(200, {"items": []})
                return
            if self.path == "/api/readers/search":
                if not role:
                    self._send_json(401, {})
                elif role != "LIBRARIAN":
                    self._send_json(403, {})
                else:
                    self._send_json(200, {"items": [{"email": "manuel@gmail.com"}]})
                return

            self._send_json(404, {})

        def do_PATCH(self) -> None:  # noqa: N802
            self._record()
            length = int(self.headers.get("Content-Length", "0"))
            if length:
                self.rfile.read(length)
            if self.path == "/api/users/me" and not self._auth_role():
                self._send_json(401, {})
                return
            self._send_json(404, {})

    return Handler


class ValidationScriptsTest(unittest.TestCase):
    def setUp(self) -> None:
        self.state = _MockState()
        self.server = ThreadingHTTPServer(("127.0.0.1", 0), _build_handler(self.state))
        self.port = self.server.server_address[1]
        self.base_url = f"http://127.0.0.1:{self.port}"
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()
        self.tmpdir = tempfile.TemporaryDirectory()

    def tearDown(self) -> None:
        self.server.shutdown()
        self.server.server_close()
        self.tmpdir.cleanup()

    def _service_url_args(self) -> list[str]:
        return [
            "--service-url", f"lms-authnusers={self.base_url}",
            "--service-url", f"lms-books={self.base_url}",
            "--service-url", f"lms-readers={self.base_url}",
            "--service-url", f"lms-lendings={self.base_url}",
        ]

    def test_smoke_pass_and_reports_clean(self) -> None:
        junit_path = Path(self.tmpdir.name) / "smoke.xml"
        json_path = Path(self.tmpdir.name) / "smoke.json"
        code = smoke_test.main(
            [
                "--env", "dev",
                "--service", "all",
                "--gateway-url", self.base_url,
                *self._service_url_args(),
                "--expected-commit", "5a0c18d",
                "--retries", "2",
                "--retry-interval", "0.05",
                "--junit-xml", str(junit_path),
                "--json-report", str(json_path),
            ]
        )
        self.assertEqual(code, 0)
        root = ET.parse(junit_path).getroot()
        self.assertEqual(root.attrib["failures"], "0")
        raw_json = json_path.read_text(encoding="utf-8")
        self.assertNotIn("Mariaroberta!123", raw_json)
        self.assertNotIn(LIB_TOKEN, raw_json)
        data = json.loads(raw_json)
        self.assertEqual(data["status"], "PASSED")

    def test_smoke_fails_on_commit_mismatch(self) -> None:
        code = smoke_test.main(
            [
                "--env", "staging",
                "--service", "lms-books",
                "--gateway-url", self.base_url,
                "--service-url", f"lms-books={self.base_url}",
                "--expected-commit", "deadbeef",
                "--retries", "1",
                "--retry-interval", "0.05",
            ]
        )
        self.assertEqual(code, 1)

    def test_smoke_fails_on_health_down(self) -> None:
        self.state.health_status = "DOWN"
        code = smoke_test.main(
            [
                "--env", "dev",
                "--service", "lms-readers",
                "--gateway-url", self.base_url,
                "--service-url", f"lms-readers={self.base_url}",
                "--retries", "1",
                "--retry-interval", "0.05",
            ]
        )
        self.assertEqual(code, 1)

    def test_smoke_fails_on_injected_failure(self) -> None:
        json_all = Path(self.tmpdir.name) / "injected-all.json"
        code = smoke_test.main(
            [
                "--env", "dev",
                "--service", "all",
                "--gateway-url", self.base_url,
                *self._service_url_args(),
                "--inject-failure", "functional-404",
                "--retries", "1",
                "--retry-interval", "0.05",
                "--json-report", str(json_all),
            ]
        )
        self.assertEqual(code, 1)
        checks_all = {c["name"]: c for c in json.loads(json_all.read_text(encoding="utf-8"))["checks"]}
        self.assertTrue(
            checks_all["injected_functional_probe"]["details"]["url"].endswith(
                "/api/books/__injected_missing_endpoint__"
            )
        )

        json_auth = Path(self.tmpdir.name) / "injected-auth.json"
        code_auth = smoke_test.main(
            [
                "--env", "staging",
                "--service", "lms-authnusers",
                "--gateway-url", self.base_url,
                "--service-url", f"lms-authnusers={self.base_url}",
                "--inject-failure", "functional-404",
                "--retries", "1",
                "--retry-interval", "0.05",
                "--json-report", str(json_auth),
            ]
        )
        self.assertEqual(code_auth, 1)
        checks_auth = {c["name"]: c for c in json.loads(json_auth.read_text(encoding="utf-8"))["checks"]}
        self.assertTrue(
            checks_auth["injected_functional_probe"]["details"]["url"].endswith(
                "/api/public/__injected_missing_endpoint__"
            )
        )

    def test_post_deploy_pass_with_probes_and_latency(self) -> None:
        junit_path = Path(self.tmpdir.name) / "post.xml"
        code = post_deploy_validation.main(
            [
                "--env", "staging",
                "--service", "all",
                "--gateway-url", self.base_url,
                *self._service_url_args(),
                "--expected-commit", "5a0c18d1234567890",
                "--probe-count", "3",
                "--max-latency-ms", "2000",
                "--retries", "1",
                "--retry-interval", "0.05",
                "--junit-xml", str(junit_path),
            ]
        )
        self.assertEqual(code, 0)
        root = ET.parse(junit_path).getroot()
        self.assertEqual(root.attrib["failures"], "0")
        self.assertGreaterEqual(int(root.attrib["tests"]), 20)

    def test_post_deploy_fails_on_latency_breach(self) -> None:
        code = post_deploy_validation.main(
            [
                "--env", "prod",
                "--service", "lms-books",
                "--gateway-url", self.base_url,
                "--service-url", f"lms-books={self.base_url}",
                "--inject-failure", "latency-breach",
                "--retries", "1",
                "--retry-interval", "0.05",
            ]
        )
        self.assertEqual(code, 1)

    def test_smoke_multi_replica_both_checked_and_mismatch_caught(self) -> None:
        alt_state = _MockState()
        alt_state.commit = "deadbeef000000000"
        alt_server = ThreadingHTTPServer(("127.0.0.1", 0), _build_handler(alt_state))
        alt_url = f"http://127.0.0.1:{alt_server.server_address[1]}"
        alt_thread = threading.Thread(target=alt_server.serve_forever, daemon=True)
        alt_thread.start()
        try:
            junit_ok = Path(self.tmpdir.name) / "multi-ok.xml"
            code_ok = smoke_test.main(
                [
                    "--env", "staging",
                    "--service", "lms-books",
                    "--gateway-url", self.base_url,
                    "--service-url", f"lms-books={self.base_url}",
                    "--service-url", f"lms-books={self.base_url}/",  # different string, same replica check
                    "--expected-commit", "5a0c18d",
                    "--retries", "1",
                    "--retry-interval", "0.05",
                    "--junit-xml", str(junit_ok),
                ]
            )
            self.assertEqual(code_ok, 0)
            root = ET.parse(junit_ok).getroot()
            names = [tc.attrib["name"] for tc in root.findall("testcase")]
            self.assertIn("readiness#1", names)
            self.assertIn("readiness#2", names)
            self.assertIn("actuator_info#1", names)
            self.assertIn("actuator_info#2", names)

            code_fail = smoke_test.main(
                [
                    "--env", "staging",
                    "--service", "lms-books",
                    "--gateway-url", self.base_url,
                    "--service-url", f"lms-books={self.base_url}",
                    "--service-url", f"lms-books={alt_url}",
                    "--expected-commit", "5a0c18d",
                    "--retries", "1",
                    "--retry-interval", "0.05",
                ]
            )
            self.assertEqual(code_fail, 1)
        finally:
            alt_server.shutdown()
            alt_server.server_close()

    def _run_lendings(self, suite, *extra: str) -> tuple[int, list[str]]:
        junit = Path(self.tmpdir.name) / "lendings.xml"
        code = suite.main(
            [
                "--env", "dev",
                "--service", "lms-lendings",
                "--gateway-url", self.base_url,
                *extra,
                "--retries", "1",
                "--retry-interval", "0.05",
                "--junit-xml", str(junit),
            ]
        )
        return code, [tc.attrib["name"] for tc in ET.parse(junit).getroot().findall("testcase")]

    def test_lendings_probed_through_the_gateway_and_on_every_replica(self) -> None:
        replicas = ["--service-url", self.base_url, "--service-url", f"{self.base_url}/"]
        code, names = self._run_lendings(smoke_test, *replicas)
        self.assertEqual(code, 0)
        self.assertIn("lendings_search_librarian@gateway", names)
        self.assertIn("lendings_search_librarian#1", names)
        self.assertIn("lendings_search_librarian#2", names)
        code, names = self._run_lendings(post_deploy_validation, *replicas)
        self.assertEqual(code, 0)
        self.assertIn("lendings_loss_rf3_route_404@gateway", names)
        self.assertIn("lendings_search_reader_403#1", names)
        self.assertIn("lendings_loss_rf3_route_404#2", names)

    def test_lendings_failure_is_caught(self) -> None:
        self.state.lendings_search_broken = True
        for suite in (smoke_test, post_deploy_validation):
            self.assertEqual(self._run_lendings(suite, "--service-url", self.base_url)[0], 1)

    def test_lendings_routed_to_the_monolith_fails(self) -> None:
        self.state.lendings_on_monolith = True
        for suite in (smoke_test, post_deploy_validation):
            self.assertEqual(self._run_lendings(suite, "--no-default-service-urls")[0], 1)

    def _run_canary(self, *extra: str) -> tuple[int, dict[str, bool]]:
        """The suite as canary-validation.sh calls it; returns the exit code and the result of each check."""
        report = Path(self.tmpdir.name) / "canary.json"
        code = post_deploy_validation.main(
            [
                "--env", "canary",
                "--service", "lms-books",
                "--no-default-service-urls",
                "--gateway-url", self.base_url,
                "--probe-count", "2",
                "--retries", "2",
                "--retry-interval", "0.05",
                "--json-report", str(report),
                *extra,
            ]
        )
        checks = json.loads(report.read_text(encoding="utf-8"))["checks"]
        return code, {c["name"]: c["passed"] for c in checks}

    CANARY_ARGS = (
        "--header", "X-LMS-Canary: always",
        "--expected-release", "2.0.3-candidate",
        "--write-probe-isbn", "9780306406157",
    )

    def test_canary_header_reaches_the_candidate_in_every_request(self) -> None:
        code, checks = self._run_canary(*self.CANARY_ARGS)
        self.assertEqual(code, 0)
        self.assertTrue(checks["release_query"] and checks["release_command"])
        self.assertEqual({canary for _, _, canary in self.state.requests}, {"always"})
        # The canary header does not route the RF1 path, so the live release could answer it
        self.assertFalse([p for _, p, _ in self.state.requests if p.startswith("/api/genres/")])
        # One write per run, whatever the probe count
        self.assertEqual(
            len([p for m, p, _ in self.state.requests if (m, p) == ("POST", "/api/books/9780306406157/copies")]), 1
        )

    def test_canary_fails_when_another_release_answers(self) -> None:
        self.state.candidate_release = "2.0.2"
        code, checks = self._run_canary(*self.CANARY_ARGS)
        self.assertEqual(code, 1)
        self.assertFalse(checks["release_query"] or checks["release_command"])

    def test_canary_fails_when_the_command_side_cannot_write(self) -> None:
        self.state.copies_broken = True
        code, checks = self._run_canary(*self.CANARY_ARGS)
        self.assertEqual(code, 1)
        self.assertEqual([name for name, passed in checks.items() if not passed], ["books_command_add_copy_201"])

    def test_without_the_write_probe_no_copy_is_added(self) -> None:
        code, checks = self._run_canary()
        self.assertEqual(code, 0)
        self.assertIn("books_command_rf1_route_404", checks)
        copies = {p for m, p, _ in self.state.requests if m == "POST" and p.endswith("/copies")}
        self.assertEqual(copies, {f"/api/books/{post_deploy_validation.UNKNOWN_ISBN}/copies"})

    def test_exit_2_only_when_the_suite_could_not_run(self) -> None:
        self.state.logins_broken = True
        code, checks = self._run_canary(*self.CANARY_ARGS)
        self.assertEqual(code, 2)
        self.assertEqual(checks, {"auth_login_librarian": False, "auth_login_reader": False})

        # The target already failed a check of its own, or the logins are what is being validated: exit 1
        self.state.health_status = "DOWN"
        self.assertEqual(self._run_canary("--service-url", self.base_url)[0], 1)
        self.state.health_status = "UP"
        self.assertEqual(self._run_canary("--service", "lms-authnusers")[0], 1)

    def test_invalid_arguments_exit_2(self) -> None:
        for extra in (("--header", "no-value"), ("--service", "lms-readers", "--expected-release", "2.0.3")):
            self.assertEqual(
                post_deploy_validation.main(["--service", "lms-books", "--gateway-url", self.base_url, *extra]), 2
            )

    def test_expected_commit_without_service_url_fails(self) -> None:
        self.assertEqual(
            smoke_test.main(
                [
                    "--env", "dev",
                    "--service", "lms-books",
                    "--gateway-url", self.base_url,
                    "--no-default-service-urls",
                    "--expected-commit", "5a0c18d",
                ]
            ),
            1,
        )
        self.assertEqual(
            post_deploy_validation.main(
                [
                    "--env", "prod",
                    "--service", "lms-books",
                    "--gateway-url", self.base_url,
                    "--no-default-service-urls",
                    "--expected-commit", "5a0c18d",
                ]
            ),
            1,
        )

    def test_health_down_without_service_url_fails(self) -> None:
        self.assertEqual(
            smoke_test.main(
                [
                    "--env", "dev",
                    "--service", "lms-books",
                    "--gateway-url", self.base_url,
                    "--no-default-service-urls",
                    "--inject-failure", "health-down",
                ]
            ),
            1,
        )


    def _run_blue_green(self, *extra: str) -> tuple[int, dict[str, bool]]:
        report = Path(self.tmpdir.name) / "blue-green.json"
        code = post_deploy_validation.main(
            [
                "--env", "blue-green",
                "--service", "lms-authnusers",
                "--no-default-service-urls",
                "--gateway-url", self.base_url,
                "--probe-count", "2",
                "--retries", "2",
                "--retry-interval", "0.05",
                "--json-report", str(report),
                *extra,
            ]
        )
        checks = json.loads(report.read_text(encoding="utf-8"))["checks"]
        return code, {c["name"]: c["passed"] for c in checks}

    def test_blue_green_header_reaches_dark_slot_in_every_request(self) -> None:
        code, checks = self._run_blue_green(
            "--header", "X-LMS-Slot: green", "--expected-release", "2.0.3-candidate"
        )
        self.assertEqual(code, 0)
        self.assertTrue(checks["release_authnusers"])
        self.assertTrue(checks["own_account_get_reader_200"])
        self.assertEqual({slot for _, _, slot in self.state.slot_headers}, {"green"})

    def test_blue_green_fails_when_wrong_release_answers(self) -> None:
        self.state.candidate_release = "0.0.1-old"
        code, checks = self._run_blue_green(
            "--header", "X-LMS-Slot: green", "--expected-release", "2.0.3-candidate"
        )
        self.assertEqual(code, 1)
        self.assertFalse(checks["release_authnusers"])

    def test_blue_green_fails_when_own_account_breaks(self) -> None:
        self.state.own_account_broken = True
        code, checks = self._run_blue_green(
            "--header", "X-LMS-Slot: green", "--expected-release", "2.0.3-candidate"
        )
        self.assertEqual(code, 1)
        self.assertEqual(
            [name for name, passed in checks.items() if not passed],
            ["own_account_get_reader_200"],
        )


if __name__ == "__main__":
    unittest.main()
