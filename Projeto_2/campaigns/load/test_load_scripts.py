#!/usr/bin/env python3
"""Testes unitários e de contrato dos scripts de carga (ISSUE-25 / #54).

Usa apenas a biblioteca padrão de Python 3 (unittest + http.server).
"""

from __future__ import annotations

import csv
import http.server
import json
import os
import re
import subprocess
import sys
import tempfile
import threading
import time
import unittest
import urllib.parse
from pathlib import Path

LOAD_DIR = Path(__file__).resolve().parent
if str(LOAD_DIR) not in sys.path:
    sys.path.insert(0, str(LOAD_DIR))

sys.path.insert(0, str(LOAD_DIR.parent / "common"))

import extract_operations_summary as ops_mod  # noqa: E402
import measure_propagation_lag as lag_mod  # noqa: E402
from find_bash import find_bash  # noqa: E402


class _MockCatalogState:
    def __init__(self, delay_s: float = 0.04, always_stale: bool = False) -> None:
        self.lock = threading.Lock()
        self.delay_s = delay_s
        self.always_stale = always_stale
        self.books: dict[str, dict] = {}
        self.pending_visible_at: dict[str, tuple[float, dict]] = {}
        self.last_content_types: list[tuple[str, str]] = []
        self.last_if_matches: list[str] = []


def _make_handler(state: _MockCatalogState):
    class Handler(http.server.BaseHTTPRequestHandler):
        def log_message(self, format, *args):  # noqa: A002
            return

        def _send_json(self, code: int, payload: dict, headers: dict[str, str] | None = None) -> None:
            raw = json.dumps(payload).encode("utf-8")
            self.send_response(code)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(raw)))
            for k, v in (headers or {}).items():
                self.send_header(k, v)
            self.end_headers()
            self.wfile.write(raw)

        def do_POST(self) -> None:  # noqa: N802
            if self.path == "/api/public/login":
                length = int(self.headers.get("Content-Length", "0"))
                _ = self.rfile.read(length)
                self._send_json(
                    200,
                    {"username": "mock-user"},
                    headers={"Authorization": "Bearer mock-jwt-token"},
                )
                return
            self._send_json(404, {"error": "not found"})

        def do_GET(self) -> None:  # noqa: N802
            if self.headers.get("Authorization") != "Bearer mock-jwt-token":
                self._send_json(401, {"error": "unauthorized"})
                return
            if self.path.startswith("/api/authors"):
                self._send_json(200, {"items": [{"authorNumber": 1, "name": "Manuel Antonio Pina"}]})
                return
            if self.path.startswith("/api/books/"):
                isbn = self.path.split("/api/books/", 1)[1].split("?", 1)[0]
                with state.lock:
                    pending = state.pending_visible_at.get(isbn)
                    if pending and not state.always_stale and time.monotonic() >= pending[0]:
                        state.books[isbn] = pending[1]
                        del state.pending_visible_at[isbn]
                    book = state.books.get(isbn)
                if not book:
                    self._send_json(404, {"error": "not found"})
                    return
                self._send_json(200, book, headers={"ETag": f'"{book["version"]}"'})
                return
            self._send_json(404, {"error": "not found"})

        def do_PUT(self) -> None:  # noqa: N802
            if self.headers.get("Authorization") != "Bearer mock-jwt-token":
                self._send_json(401, {"error": "unauthorized"})
                return
            if self.path.startswith("/api/books/"):
                isbn = self.path.split("/api/books/", 1)[1]
                ctype = self.headers.get("Content-Type", "")
                length = int(self.headers.get("Content-Length", "0"))
                body = self.rfile.read(length).decode("utf-8")
                form = urllib.parse.parse_qs(body)
                with state.lock:
                    state.last_content_types.append(("PUT", ctype))
                    book = {
                        "isbn": isbn,
                        "title": form.get("title", [""])[0],
                        "genre": form.get("genre", [""])[0],
                        "description": form.get("description", [""])[0],
                        "version": 0,
                    }
                    state.books[isbn] = book
                self._send_json(201, book, headers={"ETag": '"0"'})
                return
            self._send_json(404, {"error": "not found"})

        def do_PATCH(self) -> None:  # noqa: N802
            if self.headers.get("Authorization") != "Bearer mock-jwt-token":
                self._send_json(401, {"error": "unauthorized"})
                return
            if self.path.startswith("/api/books/"):
                isbn = self.path.split("/api/books/", 1)[1]
                ctype = self.headers.get("Content-Type", "")
                if_match = self.headers.get("If-Match", "")
                length = int(self.headers.get("Content-Length", "0"))
                body = self.rfile.read(length).decode("utf-8")
                form = urllib.parse.parse_qs(body)
                with state.lock:
                    state.last_content_types.append(("PATCH", ctype))
                    state.last_if_matches.append(if_match)
                    current = state.books.get(isbn)
                    if not current:
                        self._send_json(404, {"error": "not found"})
                        return
                    expected = str(current["version"])
                    if if_match.strip('"') != expected and not state.always_stale:
                        self._send_json(409, {"error": "version conflict"})
                        return
                    updated = dict(current)
                    updated["version"] = current["version"] + 1
                    updated["description"] = form.get("description", [""])[0]
                    # Simula atraso assíncrono command -> Outbox -> RabbitMQ -> query
                    state.pending_visible_at[isbn] = (time.monotonic() + state.delay_s, updated)
                self._send_json(200, updated, headers={"ETag": f'"{updated["version"]}"'})
                return
            self._send_json(404, {"error": "not found"})

    return Handler


class LoadScriptsTest(unittest.TestCase):
    def test_isbn13_checksums(self) -> None:
        self.assertTrue(lag_mod.is_valid_isbn13("9789720000019"))
        self.assertTrue(lag_mod.is_valid_isbn13("9789720000026"))
        self.assertFalse(lag_mod.is_valid_isbn13("9789720000010"))
        self.assertFalse(lag_mod.is_valid_isbn13("123"))

    def test_strip_etag(self) -> None:
        self.assertEqual(lag_mod.strip_etag('W/"42"'), "42")
        self.assertEqual(lag_mod.strip_etag('"7"'), "7")
        self.assertEqual(lag_mod.strip_etag("3"), "3")
        self.assertEqual(lag_mod.strip_etag(None), "")

    def test_propagation_lag_end_to_end_and_no_secrets(self) -> None:
        state = _MockCatalogState(delay_s=0.04)
        server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), _make_handler(state))
        port = server.server_address[1]
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        secret_pw = "SuperSecretLoadTestPass!999"
        try:
            with tempfile.TemporaryDirectory() as tmp:
                out_dir = Path(tmp)
                summary = lag_mod.measure_propagation(
                    base_url=f"http://127.0.0.1:{port}",
                    auth_url=f"http://127.0.0.1:{port}",
                    isbn="9789720000026",
                    samples=3,
                    poll_interval_ms=15,
                    timeout_ms=2000,
                    interval_ms=10,
                    max_p95_ms=500.0,
                    output_dir=out_dir,
                    label="unit-test",
                    username="test@example.com",
                    password=secret_pw,
                )

                self.assertEqual(summary["samples_ok"], 3)
                self.assertEqual(summary["timeouts"], 0)
                self.assertEqual(summary["errors"], 0)
                self.assertTrue(summary["sla_passed"])
                self.assertGreaterEqual(summary["lag_p50_ms"], 20.0)
                self.assertIsNotNone(summary["lag_p95_ms"])
                self.assertIsNotNone(summary["lag_p99_ms"])

                # Verifica form-urlencoded e If-Match
                for method, ctype in state.last_content_types:
                    self.assertIn(method, ("PUT", "PATCH"))
                    self.assertIn("application/x-www-form-urlencoded", ctype)
                self.assertEqual(state.last_if_matches, ["0", "1", "2"])

                # Verifica ficheiros gerados e ausência de credenciais
                for fname in ("propagation-lag.csv", "propagation-lag.json", "propagation-lag.md"):
                    fpath = out_dir / fname
                    self.assertTrue(fpath.is_file(), f"Missing {fname}")
                    content = fpath.read_text(encoding="utf-8")
                    self.assertNotIn(secret_pw, content)
                    self.assertNotIn("mock-jwt-token", content)
                    self.assertNotIn("test@example.com", content)

                with (out_dir / "propagation-lag.csv").open(encoding="utf-8") as fh:
                    rows = list(csv.DictReader(fh))
                self.assertEqual(len(rows), 3)
                self.assertTrue(all(r["outcome"] == "ok" for r in rows))
        finally:
            server.shutdown()
            server.server_close()

    def test_propagation_lag_timeout_handling(self) -> None:
        state = _MockCatalogState(always_stale=True)
        server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), _make_handler(state))
        port = server.server_address[1]
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            with tempfile.TemporaryDirectory() as tmp:
                out_dir = Path(tmp)
                summary = lag_mod.measure_propagation(
                    base_url=f"http://127.0.0.1:{port}",
                    auth_url=f"http://127.0.0.1:{port}",
                    isbn="9789720000026",
                    samples=2,
                    poll_interval_ms=20,
                    timeout_ms=150,
                    interval_ms=10,
                    max_p95_ms=100.0,
                    output_dir=out_dir,
                    label="timeout-test",
                    username="test@example.com",
                    password="unused-password",
                )
                self.assertEqual(summary["samples_ok"], 0)
                self.assertEqual(summary["timeouts"], 2)
                self.assertFalse(summary["sla_passed"])
        finally:
            server.shutdown()
            server.server_close()

    def test_load_mix_js_contract_and_no_hardcoded_secrets(self) -> None:
        text = (LOAD_DIR / "load-mix.js").read_text(encoding="utf-8")
        self.assertIn("../common/k6-helpers.js", text)
        for symbol in (
            "measurementOptions",
            "recordStatusClass",
            "BOOTSTRAP_ISBNS",
            "pickBootstrapIsbn",
            "loginJwt",
            "authHeaders",
            "constant-arrival-rate",
        ):
            self.assertIn(symbol, text, f"Missing {symbol} in load-mix.js")
        # Não deve conter credenciais conhecidas hardcoded
        for forbidden in ("Mariaroberta!123", "Manuelino123!", "Joaoratao!123", "GradualPass!123"):
            self.assertNotIn(forbidden, text)
        # PUT/PATCH não deve usar JSON
        self.assertIn("application/x-www-form-urlencoded", text)
        self.assertIn("9789720000019", text)
        # Regressão crítica: handleSummary desativa --summary-export no k6
        self.assertNotIn("handleSummary", text)
        # Bucket math exata quando ENABLE_WRITES=false (100) ou true (98)
        self.assertIn("const totalBuckets = ENABLE_WRITES ? 98 : 100;", text)

    def test_load_mix_spreads_logins_and_keeps_the_proportions(self) -> None:
        # Logins seguidos formam fila no CPU do bcrypt e a latência medida passa a ser a da rajada
        text = (LOAD_DIR / "load-mix.js").read_text(encoding="utf-8")
        step = re.search(r"const MIX_STEP = (\d+);", text)
        self.assertIsNotNone(step, "MIX_STEP em falta: as operações do mix saem em blocos seguidos")
        self.assertIn("const bucket = (iter * MIX_STEP) % totalBuckets;", text)
        for total in (98, 100):
            buckets = [(i * int(step[1])) % total for i in range(total)]
            self.assertEqual(sorted(buckets), list(range(total)), "o passo tem de percorrer todos os buckets")
            logins = [i for i, bucket in enumerate(buckets) if bucket >= 90]
            gaps = [b - a for a, b in zip(logins, logins[1:] + [logins[0] + total])]
            self.assertGreaterEqual(min(gaps), 8, f"logins demasiado juntos com {total} buckets")

    def test_extract_operations_summary_and_jwt_redaction(self) -> None:
        fake_jwt = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJtYXJpYUBnbWFpbC5jb20ifQ.c2lnbmF0dXJlMTIz"
        sample_summary = {
            "setup_data": {"token": fake_jwt, "writeEtag": "0"},
            "metrics": {
                "op_get_book_ms": {
                    "values": {"avg": 12.3, "min": 4.0, "med": 10.5, "p(90)": 20.0, "p(95)": 25.4, "p(99)": 40.1, "max": 55.0}
                },
                "op_search_books_ms": {
                    "values": {"avg": 18.0, "min": 5.0, "med": 16.0, "p(90)": 28.0, "p(95)": 32.0, "p(99)": 48.0, "max": 60.0}
                },
                "op_get_author_ms": {
                    "values": {"avg": 9.1, "min": 3.0, "med": 8.0, "p(90)": 14.0, "p(95)": 17.2, "p(99)": 22.0, "max": 30.0}
                },
                "op_login_ms": {
                    "values": {"avg": 80.5, "min": 50.0, "med": 78.0, "p(90)": 99.0, "p(95)": 110.0, "p(99)": 130.0, "max": 145.0}
                },
                "op_write_book_ms": {
                    "values": {"avg": 24.0, "min": 10.0, "med": 22.0, "p(90)": 35.0, "p(95)": 41.0, "p(99)": 52.0, "max": 70.0}
                },
            },
        }
        with tempfile.TemporaryDirectory() as tmp:
            run_dir = Path(tmp)
            summary_path = run_dir / "k6-summary.json"
            summary_path.write_text(json.dumps(sample_summary), encoding="utf-8")

            payload = ops_mod.summarize_operations(run_dir)
            self.assertEqual(payload["jwt_tokens_redacted"], 1)
            self.assertEqual(len(payload["operations"]), 5)

            # JWT redigido no próprio k6-summary.json e ausente em todos os artefactos
            self.assertNotIn(fake_jwt, summary_path.read_text(encoding="utf-8"))
            self.assertIn("[redacted]", summary_path.read_text(encoding="utf-8"))

            ops_json = (run_dir / "operations-summary.json").read_text(encoding="utf-8")
            ops_md = (run_dir / "operations-summary.md").read_text(encoding="utf-8")
            self.assertNotIn(fake_jwt, ops_json)
            self.assertNotIn(fake_jwt, ops_md)
            for op_name in (
                "op_get_book_ms",
                "op_search_books_ms",
                "op_get_author_ms",
                "op_login_ms",
                "op_write_book_ms",
            ):
                self.assertIn(op_name, ops_md)

    def test_run_load_uses_the_same_k6_version_as_the_other_campaigns(self) -> None:
        def k6_mode(installed: str, runner: str = "auto") -> str:
            with tempfile.TemporaryDirectory() as tmp:
                stub = Path(tmp) / "k6"
                stub.write_text(f"#!/bin/sh\necho 'k6 {installed} (go1.23.1, linux/amd64)'\n", encoding="utf-8", newline="\n")
                stub.chmod(0o755)
                script = (
                    f'cd "{Path(tmp).as_posix()}" && PATH="$PWD:$PATH" K6_RUNNER={runner} '
                    f'bash "{(LOAD_DIR / "run-load.sh").as_posix()}" --dry-run'
                )
                env = {k: v for k, v in os.environ.items() if k != "K6_IMAGE"}
                res = subprocess.run([find_bash(), "-c", script], env=env, capture_output=True, text=True,
                                     encoding="utf-8", check=False)
                self.assertEqual(res.returncode, 0, res.stderr)
                return re.search(r"k6_mode=(\w+)", res.stdout)[1]

        self.assertEqual(k6_mode("v0.54.0"), "native")
        self.assertEqual(k6_mode("v1.8.1"), "docker")
        self.assertEqual(k6_mode("v1.8.1", "native"), "native")

    def test_monolith_bench_matches_staging_limits(self) -> None:
        text = (LOAD_DIR / "monolith-bench.yml").read_text(encoding="utf-8")
        self.assertRegex(text, r'cpus:\s*["\']?1\.0["\']?')
        self.assertRegex(text, r"mem_limit:\s*640M")
        self.assertIn("${MONOLITH_PORT:-8080}:8080", text)
        self.assertIn("SPRING_PROFILES_ACTIVE: bootstrap", text)
        self.assertIn("MaxRAMPercentage=55", text)

    def test_runners_exist_safe_arrays_and_dry_run_clean(self) -> None:
        for script_name in ("run-load.sh", "run-campaign.sh"):
            path = LOAD_DIR / script_name
            self.assertTrue(path.is_file(), f"Missing {script_name}")
            if os.name == "posix":
                self.assertTrue(os.access(path, os.X_OK), f"{script_name} is not executable")
            content = path.read_text(encoding="utf-8")
            # Evita CRLF em scripts shell
            self.assertNotIn("\r\n", content)
            self.assertTrue(re.match(r"^#!/usr/bin/env bash\n", content))

        run_load_text = (LOAD_DIR / "run-load.sh").read_text(encoding="utf-8")
        run_campaign_text = (LOAD_DIR / "run-campaign.sh").read_text(encoding="utf-8")
        self.assertIn('${PROBE_ARGS[@]+"${PROBE_ARGS[@]}"}', run_load_text)
        self.assertIn('${METRICS_MODE_ARGS[@]+"${METRICS_MODE_ARGS[@]}"}', run_load_text)
        self.assertIn("redact_tokens", run_load_text)
        self.assertIn("extract_operations_summary.py", run_load_text)
        self.assertIn('${extra[@]+"${extra[@]}"}', run_campaign_text)

        if os.name == "posix":
            with tempfile.TemporaryDirectory() as tmp:
                ghost_dir = Path(tmp) / "should-not-exist"
                res = subprocess.run(
                    [str(LOAD_DIR / "run-campaign.sh"), "--block", "all", "--results-root", str(ghost_dir), "--dry-run"],
                    capture_output=True,
                    text=True,
                    check=True,
                )
                self.assertEqual(res.returncode, 0)
                self.assertFalse(ghost_dir.exists())


if __name__ == "__main__":
    unittest.main()
