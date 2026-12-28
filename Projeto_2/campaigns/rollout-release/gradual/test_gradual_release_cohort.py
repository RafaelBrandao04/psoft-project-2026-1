#!/usr/bin/env python3
"""Unit tests for gradual_release_cohort.py using a local mock HTTP server."""

from __future__ import annotations

import json
import sys
import tempfile
import threading
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))

import gradual_release_cohort as grc  # noqa: E402


class _MockState:
    def __init__(self) -> None:
        self.flag_enabled = True
        self.flag_pct = 0
        self.corrupt_flag_response = False
        self.users: dict[str, dict[str, str]] = {}
        self.next_id = 1
        self.lock = threading.Lock()


def _make_handler(state: _MockState):
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, format: str, *args) -> None:  # noqa: A002
            return

        def _send_json(self, code: int, payload: object, headers: dict[str, str] | None = None) -> None:
            body = json.dumps(payload).encode("utf-8")
            self.send_response(code)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
            for k, v in (headers or {}).items():
                self.send_header(k, v)
            self.end_headers()
            self.wfile.write(body)

        def _read_json(self) -> dict:
            length = int(self.headers.get("Content-Length", "0"))
            raw = self.rfile.read(length) if length > 0 else b"{}"
            return json.loads(raw.decode("utf-8"))

        def do_POST(self) -> None:  # noqa: N802
            data = self._read_json()
            if self.path == "/api/public/register":
                # Same required fields as CreateUserRequest in lms-authnusers
                if any(not data.get(f) for f in ("username", "name", "password", "rePassword")):
                    self._send_json(400, {"error": "Bad Request"})
                    return
                with state.lock:
                    username = data["username"]
                    if username in state.users:
                        self._send_json(409, {"error": "exists"})
                        return
                    uid = str(state.next_id)
                    state.next_id += 1
                    state.users[username] = {"id": uid, "password": data["password"], "fullName": data["name"]}
                    self._send_json(200, {"id": uid, "username": username, "fullName": data["name"]})
                return
            if self.path == "/api/public/login":
                username = data.get("username", "")
                if username == "maria@gmail.com" and data.get("password") == "secret-admin":
                    self._send_json(200, {"username": username}, {"Authorization": "mock-admin-token-SECRET"})
                    return
                with state.lock:
                    user = state.users.get(username)
                    if user and user["password"] == data.get("password"):
                        tok = f"mock-token-{user['id']}-SECRET"
                        self._send_json(200, {"id": user["id"], "username": username}, {"Authorization": tok})
                        return
                self._send_json(401, {"error": "unauthorized"})
                return
            self._send_json(404, {"error": "not found"})

        def do_PUT(self) -> None:  # noqa: N802
            if self.path == f"/api/admin/feature-flags/{grc.DEFAULT_FLAG}":
                if self.headers.get("Authorization") != "Bearer mock-admin-token-SECRET":
                    self._send_json(403, {"error": "forbidden"})
                    return
                data = self._read_json()
                with state.lock:
                    state.flag_enabled = bool(data["enabled"])
                    state.flag_pct = int(data["rolloutPercentage"])
                self._send_json(200, {
                    "flagKey": grc.DEFAULT_FLAG,
                    "enabled": state.flag_enabled,
                    "rolloutPercentage": state.flag_pct,
                    "servedBy": "mock-replica-1",
                })
                return
            self._send_json(404, {"error": "not found"})

        def do_GET(self) -> None:  # noqa: N802
            if self.path == "/api/users/me":
                auth = self.headers.get("Authorization", "")
                if not auth.startswith("Bearer mock-token-"):
                    self._send_json(401, {"error": "unauthorized"})
                    return
                uid = auth.removeprefix("Bearer mock-token-").removesuffix("-SECRET")
                with state.lock:
                    enabled = state.flag_enabled
                    pct = state.flag_pct
                    corrupt = state.corrupt_flag_response
                bucket = grc.compute_bucket(grc.DEFAULT_FLAG, uid)
                active = enabled and bucket < pct
                reported_active = (not active) if corrupt else active
                body = {
                    "id": uid,
                    "username": f"u{uid}@lms.test",
                    "fullName": f"User {uid}",
                    "profileVersion": "v2" if reported_active else "v1",
                }
                if reported_active:
                    body["accountSummary"] = {"enabled": True, "roles": ["READER"]}
                replica = "mock-replica-1" if int(uid) % 2 == 1 else "mock-replica-2"
                self._send_json(
                    200,
                    body,
                    {
                        "X-Feature-Flag": grc.DEFAULT_FLAG,
                        "X-Feature-Enabled": "true" if reported_active else "false",
                        "X-Feature-Rollout-Percentage": str(pct),
                        "X-Feature-Bucket": str(bucket),
                        "X-Served-By": replica,
                    },
                )
                return
            self._send_json(404, {"error": "not found"})

    return Handler


class GradualReleaseCohortTest(unittest.TestCase):
    def setUp(self) -> None:
        self.state = _MockState()
        self.server = ThreadingHTTPServer(("127.0.0.1", 0), _make_handler(self.state))
        self.port = self.server.server_address[1]
        self.base_url = f"http://127.0.0.1:{self.port}"
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()

    def tearDown(self) -> None:
        self.server.shutdown()
        self.server.server_close()

    def test_cross_language_sha256_vectors_match_java(self) -> None:
        vectors = [
            ("enhanced-account-profile", "1", 65),
            ("enhanced-account-profile", "42", 54),
            ("enhanced-account-profile", "100", 67),
            ("enhanced-account-profile", "user-001", 27),
            ("enhanced-account-profile", "user-050", 4),
            ("enhanced-account-profile", "user-099", 42),
        ]
        for flag, subject, expected in vectors:
            with self.subTest(flag=flag, subject=subject):
                self.assertEqual(expected, grc.compute_bucket(flag, subject))

    def test_prepare_set_verify_and_detect_mismatch_without_leaking_secrets(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            tokens_file = tmp_path / "tokens.json"
            cohort_meta = tmp_path / "cohort-meta.json"

            # Prepare 20 users
            rc = grc.main([
                "prepare",
                "--gateway-url", self.base_url,
                "--size", "20",
                "--tokens-file", str(tokens_file),
                "--cohort-meta", str(cohort_meta),
            ])
            self.assertEqual(0, rc)
            self.assertNotIn("SECRET", cohort_meta.read_text(encoding="utf-8"))

            import os
            os.environ["LMS_ADMIN_USERNAME"] = "maria@gmail.com"
            os.environ["LMS_ADMIN_PASSWORD"] = "secret-admin"
            try:
                for pct in (0, 10, 25, 50, 100):
                    self.assertEqual(0, grc.main([
                        "set-stage",
                        "--gateway-url", self.base_url,
                        "--enabled", "true",
                        "--pct", str(pct),
                        "--reason", f"test-stage-{pct}",
                    ]))
                    out_file = tmp_path / f"stage-{pct}-audience.json"
                    self.assertEqual(0, grc.main([
                        "verify-stage",
                        "--gateway-url", self.base_url,
                        "--enabled", "true",
                        "--pct", str(pct),
                        "--tokens-file", str(tokens_file),
                        "--output", str(out_file),
                    ]))
                    content = out_file.read_text(encoding="utf-8")
                    self.assertNotIn("SECRET", content)
                    self.assertNotIn("secret-admin", content)
                    parsed = json.loads(content)
                    self.assertTrue(parsed["passed"])
                    self.assertEqual(2, len(parsed["servedByDistribution"]))

                # Induce exposure mismatch and confirm verify-stage fails (exit 1)
                self.state.corrupt_flag_response = True
                fail_out = tmp_path / "stage-fail-audience.json"
                self.assertEqual(1, grc.main([
                    "verify-stage",
                    "--gateway-url", self.base_url,
                    "--enabled", "true",
                    "--pct", "50",
                    "--tokens-file", str(tokens_file),
                    "--output", str(fail_out),
                ]))
                self.assertFalse(json.loads(fail_out.read_text(encoding="utf-8"))["passed"])
            finally:
                os.environ.pop("LMS_ADMIN_USERNAME", None)
                os.environ.pop("LMS_ADMIN_PASSWORD", None)

    def test_analyze_stages_generates_json_and_markdown(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            run_dir = Path(tmp)
            (run_dir / "events.csv").write_text(
                "timestamp_utc,event,detail\n"
                "2026-12-28T15:00:00Z,stage_changed,\"pct=0\"\n"
                "2026-12-28T15:00:10Z,stage_changed,\"pct=50\"\n",
                encoding="utf-8",
            )
            t0 = int(grc._parse_iso("2026-12-28T15:00:02Z"))
            t1 = int(grc._parse_iso("2026-12-28T15:00:12Z"))
            (run_dir / "k6-timeseries.csv").write_text(
                "metric_name,timestamp,metric_value,status,extra_tags\n"
                f"http_reqs,{t0},1,200,phase=measure\n"
                f"http_req_duration,{t0},25.5,200,phase=measure\n"
                f"http_reqs,{t1},1,200,phase=measure\n"
                f"http_req_duration,{t1},40.0,200,phase=measure\n",
                encoding="utf-8",
            )
            (run_dir / "stage-0-audience.json").write_text(json.dumps({
                "targetPercentage": 0,
                "enabled": True,
                "cohortSize": 100,
                "expectedIncludedCount": 0,
                "actualIncludedCount": 0,
                "adoptionPercentage": 0.0,
                "mismatchCount": 0,
                "servedByDistribution": {"r1": 50, "r2": 50},
                "passed": True,
            }), encoding="utf-8")

            rc = grc.main(["analyze-stages", "--run-dir", str(run_dir), "--max-p95-ms", "300"])
            self.assertEqual(0, rc)
            summary = json.loads((run_dir / "stages-summary.json").read_text(encoding="utf-8"))
            self.assertTrue(summary["overall_pass"])
            self.assertEqual(2, len(summary["stage_windows"]))
            self.assertEqual(100.0, summary["stage_windows"][0]["availability_pct"])
            md = (run_dir / "stages-summary.md").read_text(encoding="utf-8")
            self.assertIn("Gradual Release Stage Analysis", md)

    def test_analyze_stages_numeric_ordering_and_empty_window_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            run_dir = Path(tmp)
            (run_dir / "events.csv").write_text(
                "timestamp_utc,event,detail\n"
                "2026-12-28T15:00:00Z,stage_changed,\"pct=0\"\n"
                "2026-12-28T15:00:20Z,stage_changed,\"pct=100\"\n",
                encoding="utf-8",
            )
            t0 = int(grc._parse_iso("2026-12-28T15:00:05Z"))
            # Window 2 (pct=100) has zero requests while k6-timeseries.csv exists -> must FAIL gate.
            (run_dir / "k6-timeseries.csv").write_text(
                "metric_name,timestamp,metric_value,status,extra_tags\n"
                f"http_reqs,{t0},1,200,phase=measure\n"
                f"http_req_duration,{t0},20.0,200,phase=measure\n",
                encoding="utf-8",
            )
            specs = [
                ("stage-100-audience.json", 100, True),
                ("stage-25-audience.json", 25, True),
                ("stage-0-rollback-audience.json", 0, False),
                ("stage-50-audience.json", 50, True),
                ("stage-10-audience.json", 10, True),
                ("stage-0-audience.json", 0, True),
            ]
            for filename, pct, enabled in specs:
                (run_dir / filename).write_text(json.dumps({
                    "targetPercentage": pct,
                    "enabled": enabled,
                    "cohortSize": 100,
                    "expectedIncludedCount": pct if enabled else 0,
                    "actualIncludedCount": pct if enabled else 0,
                    "adoptionPercentage": float(pct if enabled else 0),
                    "mismatchCount": 0,
                    "servedByDistribution": {"r1": 50, "r2": 50},
                    "passed": True,
                }), encoding="utf-8")

            rc = grc.main(["analyze-stages", "--run-dir", str(run_dir), "--max-p95-ms", "300"])
            self.assertEqual(0, rc)
            summary = json.loads((run_dir / "stages-summary.json").read_text(encoding="utf-8"))
            self.assertFalse(summary["overall_pass"])
            self.assertEqual("PASS", summary["stage_windows"][0]["gate_verdict"])
            self.assertEqual("FAIL", summary["stage_windows"][1]["gate_verdict"])
            self.assertIn("no_requests_in_window", summary["stage_windows"][1]["gate_reasons"])
            order = [(r["enabled"], r["targetPercentage"]) for r in summary["audience_reports"]]
            self.assertEqual(
                [(True, 0), (True, 10), (True, 25), (True, 50), (True, 100), (False, 0)],
                order,
            )

    def test_check_stage_stops_on_failed_requests_and_judges_p95_only_at_the_end(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            run_dir = Path(tmp)
            (run_dir / "events.csv").write_text(
                "timestamp_utc,event,detail\n2026-12-28T15:00:00Z,stage_changed,\"pct=10\"\n", encoding="utf-8")
            t0 = int(grc._parse_iso("2026-12-28T15:00:05Z"))

            def traffic(*samples: tuple[int, float]) -> None:
                rows = "".join(
                    f"http_reqs,{t0},1,{code},phase=measure\nhttp_req_duration,{t0},{ms},{code},phase=measure\n"
                    for code, ms in samples)
                # The last line is incomplete, as when k6 is still writing
                (run_dir / "k6-timeseries.csv").write_text(
                    "metric_name,timestamp,metric_value,status,extra_tags\n" + rows + "http_reqs,17", encoding="utf-8")

            def check(*extra: str) -> int:
                return grc.main(["check-stage", "--run-dir", str(run_dir), *extra])

            self.assertEqual(0, check())             # k6 has not written anything yet
            self.assertEqual(1, check("--final"))    # but a stage cannot end without traffic
            traffic((200, 20.0), (200, 900.0))
            self.assertEqual(0, check())
            self.assertEqual(1, check("--final"))
            self.assertEqual(0, check("--final", "--max-p95-ms", "1000"))
            for code in (0, 404, 503):
                with self.subTest(code=code):
                    traffic((200, 20.0), (code, 20.0))
                    self.assertEqual(1, check())


if __name__ == "__main__":
    unittest.main()
