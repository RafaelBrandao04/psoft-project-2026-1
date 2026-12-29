#!/usr/bin/env python3
"""Post-deploy / post-exposure validation suite (ISSUE-17 / #46).

Designed to be reused by:
  - Service A automatic production deployment checks (ISSUE-15 / #44, ODSOFT 3.1)
  - Blue/Green dark environment validation before traffic switch (ISSUE-19 / #48, ODSOFT 3.8)
  - Canary step validation and automatic revocation trigger (ISSUE-20 / #49, ODSOFT 4.2)

Exit codes: 0 when all checks pass, 1 when any check fails, 2 when the suite could not run (the test users could not
log in, although logins are not under test, or the arguments are invalid). canary.sh only retries on 2.
"""

from __future__ import annotations

import argparse
import sys
import time
from pathlib import Path
from typing import Any, Callable, Sequence

if __package__ in (None, ""):
    sys.path.insert(0, str(Path(__file__).resolve().parent))

from common import (  # noqa: E402
    ALL_SERVICES,
    CheckResult,
    DEFAULT_BOOTSTRAP_ISBN,
    DEFAULT_GATEWAY_URL,
    HttpResponse,
    SuiteReport,
    auth_headers,
    check_actuator_info,
    decode_jwt_payload,
    http_request,
    join_url,
    lendings_probe_targets,
    login_jwt,
    parse_header,
    parse_service_urls,
    resolve_credentials,
    target_services,
    wait_for_readiness,
)

# Not in the catalogue: if the RBAC of the command side were broken, the probe would get 404 and write nothing.
UNKNOWN_ISBN = "9780000000002"
INJECT_MODES = ("none", "commit-mismatch", "latency-breach", "functional-mismatch")


def parse_args(argv: Sequence[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="LMS P2 post-deploy and post-exposure validation suite."
    )
    parser.add_argument(
        "--env", default="staging", help="Environment label (e.g. dev, staging, prod, dark)."
    )
    parser.add_argument(
        "--service",
        default="all",
        choices=("all", *ALL_SERVICES),
        help="Target microservice or 'all'.",
    )
    parser.add_argument(
        "--gateway-url",
        default=DEFAULT_GATEWAY_URL,
        help=f"Traefik gateway base URL (default: {DEFAULT_GATEWAY_URL}).",
    )
    parser.add_argument(
        "--service-url",
        action="append",
        default=None,
        help="Direct service URL for /actuator checks ('service=url', or bare URL when --service != all).",
    )
    parser.add_argument(
        "--no-default-service-urls",
        action="store_true",
        help="Skip default localhost:808x Actuator URLs when --service-url is omitted.",
    )
    parser.add_argument(
        "--expected-commit",
        default=None,
        help="Expected git commit SHA (full or short prefix) in /actuator/info.",
    )
    parser.add_argument(
        "--max-latency-ms",
        type=float,
        default=None,
        help="Optional per-request latency SLA threshold in ms (useful for auto-revoke in #49).",
    )
    parser.add_argument(
        "--probe-count",
        type=int,
        default=1,
        help="Number of repetitions for read probes (>1 increases coverage across multiple replicas).",
    )
    parser.add_argument("--retries", type=int, default=15, help="Readiness polling attempts.")
    parser.add_argument(
        "--retry-interval", type=float, default=2.0, help="Seconds between readiness retries."
    )
    parser.add_argument("--timeout", type=float, default=5.0, help="Per-request HTTP timeout (s).")
    parser.add_argument(
        "--host-header",
        default=None,
        help="Optional Host header override (auto-set to 'localhost' if hostname contains '_').",
    )
    parser.add_argument(
        "--header",
        action="append",
        default=None,
        help="Extra request header 'Name: value' (repeatable), e.g. the one that routes to the canary candidate.",
    )
    parser.add_argument(
        "--expected-release",
        default=None,
        help=(
            "lms-books or lms-authnusers: release that /actuator/info must report through the gateway "
            "(checks both CQRS roles for lms-books, or the targeted slot for lms-authnusers)."
        ),
    )
    parser.add_argument(
        "--write-probe-isbn",
        default=None,
        help="lms-books only: adds one copy to this book, reserved for tests (default: the suite writes nothing).",
    )
    parser.add_argument(
        "--bootstrap-isbn",
        default=DEFAULT_BOOTSTRAP_ISBN,
        help=f"Seeded ISBN used for read/search checks (default: {DEFAULT_BOOTSTRAP_ISBN}).",
    )
    parser.add_argument(
        "--inject-failure",
        default="none",
        choices=INJECT_MODES,
        help="Controlled failure injection mode to verify revocation/rollback gates.",
    )
    parser.add_argument("--junit-xml", default=None, help="Output path for JUnit XML report.")
    parser.add_argument("--json-report", default=None, help="Output path for JSON report.")
    return parser.parse_args(argv)


def _run_probe(
    service: str,
    name: str,
    url: str,
    method: str = "GET",
    headers: dict[str, str] | None = None,
    json_body: Any = None,
    timeout: float = 5.0,
    host_header: str | None = None,
    probe_count: int = 1,
    max_latency_ms: float | None = None,
    extra_headers: dict[str, str] | None = None,
    validator: Callable[[HttpResponse], tuple[bool, str]] | None = None,
) -> CheckResult:
    """Run an HTTP validation probe 1..N times, enforcing validator and latency budget."""
    headers = {**(extra_headers or {}), **(headers or {})}
    attempts = max(1, probe_count)
    total_ms = 0.0
    max_seen_ms = 0.0
    last_status = 0

    for idx in range(1, attempts + 1):
        resp = http_request(
            url,
            method=method,
            headers=headers,
            json_body=json_body,
            timeout=timeout,
            host_header=host_header,
        )
        total_ms += resp.duration_ms
        max_seen_ms = max(max_seen_ms, resp.duration_ms)
        last_status = resp.status

        if resp.error:
            return CheckResult(
                name=name,
                service=service,
                passed=False,
                duration_ms=total_ms,
                message=f"Probe {idx}/{attempts} network error: {resp.error}",
                details={"url": url, "probe": idx, "probes": attempts, "error": resp.error},
            )

        if validator is not None:
            ok, reason = validator(resp)
            if not ok:
                return CheckResult(
                    name=name,
                    service=service,
                    passed=False,
                    duration_ms=total_ms,
                    message=f"Probe {idx}/{attempts} failed: {reason}",
                    details={
                        "url": url,
                        "probe": idx,
                        "probes": attempts,
                        "http_status": resp.status,
                    },
                )

        if max_latency_ms is not None and resp.duration_ms > max_latency_ms:
            return CheckResult(
                name=name,
                service=service,
                passed=False,
                duration_ms=total_ms,
                message=(
                    f"Latency breach on probe {idx}/{attempts}: "
                    f"{resp.duration_ms:.1f} ms > {max_latency_ms:.1f} ms"
                ),
                details={
                    "url": url,
                    "probe": idx,
                    "probes": attempts,
                    "http_status": resp.status,
                    "duration_ms": round(resp.duration_ms, 2),
                    "max_latency_ms": max_latency_ms,
                },
            )

    details: dict[str, Any] = {
        "url": url,
        "probes": attempts,
        "http_status": last_status,
        "max_probe_ms": round(max_seen_ms, 2),
    }
    if max_latency_ms is not None:
        details["max_latency_ms"] = max_latency_ms
    return CheckResult(
        name=name,
        service=service,
        passed=True,
        duration_ms=total_ms,
        message=(
            f"OK ({attempts} probe(s), http={last_status}, max={max_seen_ms:.1f} ms)"
        ),
        details=details,
    )


def _expect_status(expected: int) -> Callable[[HttpResponse], tuple[bool, str]]:
    def check(resp: HttpResponse) -> tuple[bool, str]:
        if resp.status != expected:
            return False, f"expected HTTP {expected}, got HTTP {resp.status}"
        return True, "ok"

    return check


def _validate_items_response(
    required_fields: tuple[str, ...] = (), non_empty: bool = True
) -> Callable[[HttpResponse], tuple[bool, str]]:
    def check(resp: HttpResponse) -> tuple[bool, str]:
        if resp.status != 200:
            return False, f"expected HTTP 200, got HTTP {resp.status}"
        if not isinstance(resp.json_body, dict):
            return False, "expected JSON object with 'items'"
        items = resp.json_body.get("items")
        if not isinstance(items, list):
            return False, "'items' field is missing or not a list"
        if non_empty and len(items) == 0:
            return False, "'items' list is empty"
        if required_fields and items:
            first = items[0]
            if not isinstance(first, dict):
                return False, "first item is not a JSON object"
            missing = [f for f in required_fields if f not in first]
            if missing:
                return False, f"missing required field(s) in item: {', '.join(missing)}"
        return True, "ok"

    return check


def _validate_book_detail(expected_isbn: str) -> Callable[[HttpResponse], tuple[bool, str]]:
    def check(resp: HttpResponse) -> tuple[bool, str]:
        if resp.status != 200:
            return False, f"expected HTTP 200, got HTTP {resp.status}"
        if not isinstance(resp.json_body, dict):
            return False, "expected JSON BookView object"
        if resp.json_body.get("isbn") != expected_isbn:
            return False, f"expected isbn={expected_isbn}, got {resp.json_body.get('isbn')!r}"
        if "etag" not in resp.headers:
            return False, "missing ETag header"
        return True, "ok"

    return check


def _validate_readers_list(resp: HttpResponse) -> tuple[bool, str]:
    if resp.status != 200:
        return False, f"expected HTTP 200, got HTTP {resp.status}"
    if not isinstance(resp.json_body, list) or len(resp.json_body) == 0:
        return False, "expected non-empty JSON list of ReaderView"
    return True, "ok"


def _validate_reader_self(expected_email: str) -> Callable[[HttpResponse], tuple[bool, str]]:
    def check(resp: HttpResponse) -> tuple[bool, str]:
        if resp.status != 200:
            return False, f"expected HTTP 200, got HTTP {resp.status}"
        if not isinstance(resp.json_body, dict):
            return False, "expected JSON ReaderView object"
        if resp.json_body.get("email") != expected_email:
            return False, f"expected email={expected_email}, got {resp.json_body.get('email')!r}"
        if "etag" not in resp.headers:
            return False, "missing ETag header"
        return True, "ok"

    return check


def _validate_new_copy(resp: HttpResponse) -> tuple[bool, str]:
    if resp.status != 201:
        return False, f"expected HTTP 201, got HTTP {resp.status}"
    if not isinstance(resp.json_body, dict) or not resp.json_body.get("copyId"):
        return False, "missing 'copyId' in the new copy"
    return True, "ok"


def _validate_own_account(expected_username: str) -> Callable[[HttpResponse], tuple[bool, str]]:
    def check(resp: HttpResponse) -> tuple[bool, str]:
        if resp.status != 200:
            return False, f"expected HTTP 200, got HTTP {resp.status}"
        if not isinstance(resp.json_body, dict):
            return False, "expected JSON OwnAccountView object"
        if resp.json_body.get("username") != expected_username:
            return (
                False,
                f"expected username={expected_username}, got {resp.json_body.get('username')!r}",
            )
        return True, "ok"

    return check


def _check_release(
    args: argparse.Namespace,
    headers: dict[str, str],
    role: str | None = None,
    service: str = "lms-books",
) -> CheckResult:
    """Prove that the requests reach the expected release before trusting the other results.

    Retried because Traefik shows a new configuration shortly before the routing uses it.
    """
    url = join_url(args.gateway_url, "/actuator/info")
    attempts = max(1, args.retries)
    start = time.monotonic()
    req_headers = {**headers, "X-LMS-Role": role} if role else dict(headers)
    release: Any = None
    for attempt in range(1, attempts + 1):
        resp = http_request(
            url,
            headers=req_headers,
            timeout=args.timeout,
            host_header=args.host_header,
        )
        info = resp.json_body.get("lms") if isinstance(resp.json_body, dict) else None
        release = info.get("release") if isinstance(info, dict) else None
        if resp.status == 200 and release == args.expected_release:
            break
        if attempt < attempts:
            time.sleep(args.retry_interval)
    passed = resp.status == 200 and release == args.expected_release
    check_name = f"release_{role}" if role else "release_authnusers"
    return CheckResult(
        name=check_name,
        service=service,
        passed=passed,
        duration_ms=(time.monotonic() - start) * 1000.0,
        message=(
            f"release={release}"
            if passed
            else f"expected release '{args.expected_release}', got '{release or '<missing>'}' (http={resp.status})"
        ),
        details={"url": url, "http_status": resp.status, "attempts": attempt},
    )


def run_post_deploy_validation(args: argparse.Namespace) -> SuiteReport:
    report = SuiteReport(
        suite="post-deploy-validation",
        environment=args.env,
        service_target=args.service,
        gateway_url=args.gateway_url,
        expected_commit=args.expected_commit,
    )
    services = target_services(args.service)
    extra_headers = dict(parse_header(raw) for raw in args.header or [])
    if args.write_probe_isbn and args.service != "lms-books":
        raise ValueError("--write-probe-isbn needs --service lms-books")
    if args.expected_release and args.service not in ("lms-books", "lms-authnusers"):
        raise ValueError("--expected-release needs --service lms-books or lms-authnusers")
    service_urls = parse_service_urls(
        args.service_url,
        args.service,
        use_local_defaults=not args.no_default_service_urls,
    )

    effective_commit = args.expected_commit
    if args.inject_failure == "commit-mismatch":
        effective_commit = "0000000-injected-mismatch"
        report.expected_commit = effective_commit

    effective_latency_ms = args.max_latency_ms
    if args.inject_failure == "latency-breach":
        effective_latency_ms = 0.001

    # 1. Direct Actuator readiness and commit traceability checks (all replicas per service).
    for svc in services:
        urls = service_urls.get(svc, [])
        if not urls:
            if effective_commit:
                report.add(
                    CheckResult(
                        name="actuator_info",
                        service=svc,
                        passed=False,
                        duration_ms=0.0,
                        message=(
                            f"Cannot verify expected commit '{effective_commit}' "
                            f"without --service-url for {svc}"
                        ),
                        details={"expected_commit": effective_commit},
                    )
                )
            continue
        for idx, base_url in enumerate(urls, start=1):
            suffix = f"#{idx}" if len(urls) > 1 else ""
            report.add(
                wait_for_readiness(
                    svc,
                    base_url,
                    retries=args.retries,
                    interval=args.retry_interval,
                    timeout=min(args.timeout, 3.0),
                    host_header=args.host_header,
                    check_suffix=suffix,
                )
            )
            report.add(
                check_actuator_info(
                    svc,
                    base_url,
                    expected_commit=effective_commit,
                    timeout=min(args.timeout, 3.0),
                    host_header=args.host_header,
                    check_suffix=suffix,
                )
            )

    # 2. Authentication and role tokens.
    lib_user, lib_pass, reader_user, reader_pass = resolve_credentials()
    lib_token, lib_resp = login_jwt(
        args.gateway_url,
        lib_user,
        lib_pass,
        timeout=args.timeout,
        host_header=args.host_header,
        headers=extra_headers,
    )
    lib_ok = lib_token is not None and lib_resp.status == 200
    report.add(
        CheckResult(
            name="auth_login_librarian",
            service="lms-authnusers",
            passed=lib_ok,
            duration_ms=lib_resp.duration_ms,
            message=(
                "LIBRARIAN JWT issued (HTTP 200)"
                if lib_ok
                else f"LIBRARIAN login failed: http={lib_resp.status}, error={lib_resp.error or 'missing token'}"
            ),
            details={"http_status": lib_resp.status},
        )
    )

    reader_token, reader_resp = login_jwt(
        args.gateway_url,
        reader_user,
        reader_pass,
        timeout=args.timeout,
        host_header=args.host_header,
        headers=extra_headers,
    )
    reader_ok = reader_token is not None and reader_resp.status == 200
    report.add(
        CheckResult(
            name="auth_login_reader",
            service="lms-authnusers",
            passed=reader_ok,
            duration_ms=reader_resp.duration_ms,
            message=(
                "READER JWT issued (HTTP 200)"
                if reader_ok
                else f"READER login failed: http={reader_resp.status}, error={reader_resp.error or 'missing token'}"
            ),
            details={"http_status": reader_resp.status},
        )
    )

    # Without the test users the remaining checks say nothing about a target that is not lms-authnusers.
    if not (lib_ok and reader_ok) and "lms-authnusers" not in services:
        return report

    if args.inject_failure == "functional-mismatch":
        report.add(
            CheckResult(
                name="injected_functional_mismatch",
                service=args.service if args.service != "all" else "gateway",
                passed=False,
                duration_ms=0.0,
                message="Injected failure: simulated post-deploy functional mismatch",
                details={"injected": True, "mode": args.inject_failure},
            )
        )

    probe_kwargs = {
        "timeout": args.timeout,
        "host_header": args.host_header,
        "probe_count": args.probe_count,
        "max_latency_ms": effective_latency_ms,
        "extra_headers": extra_headers,
    }

    # 3. lms-authnusers RBAC, release traceability, own-account and JWT structure validation.
    if "lms-authnusers" in services:
        if args.expected_release:
            report.add(
                _check_release(args, extra_headers, role=None, service="lms-authnusers")
            )
        if lib_token:
            payload = decode_jwt_payload(lib_token)
            jwt_ok = payload is not None and "sub" in payload and "roles" in payload
            report.add(
                CheckResult(
                    name="jwt_structure_claims",
                    service="lms-authnusers",
                    passed=jwt_ok,
                    duration_ms=0.0,
                    message=(
                        f"JWT has 3 segments with sub and roles ({payload.get('roles')})"
                        if jwt_ok and payload
                        else "JWT structure invalid or missing sub/roles claims"
                    ),
                )
            )

        report.add(
            _run_probe(
                "lms-authnusers",
                "auth_reject_invalid_password",
                join_url(args.gateway_url, "/api/public/login"),
                method="POST",
                json_body={"username": lib_user, "password": "InvalidPassword!000"},
                validator=_expect_status(401),
                **probe_kwargs,
            )
        )
        admin_search_url = join_url(args.gateway_url, "/api/admin/users/search")
        admin_body = {"page": {"number": 1, "limit": 5}, "query": {}}
        report.add(
            _run_probe(
                "lms-authnusers",
                "admin_search_unauthenticated_401",
                admin_search_url,
                method="POST",
                json_body=admin_body,
                validator=_expect_status(401),
                **probe_kwargs,
            )
        )
        report.add(
            _run_probe(
                "lms-authnusers",
                "own_account_patch_unauthenticated_401",
                join_url(args.gateway_url, "/api/users/me"),
                method="PATCH",
                json_body={},
                validator=_expect_status(401),
                **probe_kwargs,
            )
        )
        if lib_token:
            report.add(
                _run_probe(
                    "lms-authnusers",
                    "admin_search_librarian_403",
                    admin_search_url,
                    method="POST",
                    headers=auth_headers(lib_token),
                    json_body=admin_body,
                    validator=_expect_status(403),
                    **probe_kwargs,
                )
            )
        if reader_token:
            report.add(
                _run_probe(
                    "lms-authnusers",
                    "own_account_get_reader_200",
                    join_url(args.gateway_url, "/api/users/me"),
                    headers=auth_headers(reader_token),
                    validator=_validate_own_account(reader_user),
                    **probe_kwargs,
                )
            )
            report.add(
                _run_probe(
                    "lms-authnusers",
                    "admin_search_reader_403",
                    admin_search_url,
                    method="POST",
                    headers=auth_headers(reader_token),
                    json_body=admin_body,
                    validator=_expect_status(403),
                    **probe_kwargs,
                )
            )

    # 4. lms-books (query + MongoDB + command + PostgreSQL + RBAC).
    if "lms-books" in services:
        if args.expected_release:
            for role in ("query", "command"):
                report.add(_check_release(args, extra_headers, role))
        report.add(
            _run_probe(
                "lms-books",
                "books_unauthenticated_401",
                join_url(args.gateway_url, "/api/books"),
                validator=_expect_status(401),
                **probe_kwargs,
            )
        )
        if lib_token:
            lib_hdrs = auth_headers(lib_token)
            report.add(
                _run_probe(
                    "lms-books",
                    "books_list_contract",
                    join_url(args.gateway_url, "/api/books?title="),
                    headers=lib_hdrs,
                    validator=_validate_items_response(("isbn", "title", "genre")),
                    **probe_kwargs,
                )
            )
            report.add(
                _run_probe(
                    "lms-books",
                    "books_detail_etag",
                    join_url(args.gateway_url, f"/api/books/{args.bootstrap_isbn}"),
                    headers=lib_hdrs,
                    validator=_validate_book_detail(args.bootstrap_isbn),
                    **probe_kwargs,
                )
            )
            report.add(
                _run_probe(
                    "lms-books",
                    "books_search_query",
                    join_url(args.gateway_url, "/api/books/search"),
                    method="POST",
                    headers=lib_hdrs,
                    json_body={"page": {"number": 1, "limit": 5}, "query": {}},
                    validator=_validate_items_response(("isbn", "title")),
                    **probe_kwargs,
                )
            )
            report.add(
                _run_probe(
                    "lms-books",
                    "books_copies_librarian_200",
                    join_url(args.gateway_url, f"/api/books/{args.bootstrap_isbn}/copies"),
                    headers=lib_hdrs,
                    validator=_validate_items_response(non_empty=False),
                    **probe_kwargs,
                )
            )
            report.add(
                _run_probe(
                    "lms-books",
                    "authors_list_contract",
                    join_url(args.gateway_url, "/api/authors?name="),
                    headers=lib_hdrs,
                    validator=_validate_items_response(non_empty=True),
                    **probe_kwargs,
                )
            )
            # The canary header does not route this path, so with --header it could be answered by the live release.
            if not extra_headers:
                report.add(
                    _run_probe(
                        "lms-books",
                        "books_command_rf1_route_404",
                        join_url(
                            args.gateway_url,
                            "/api/genres/consolidations/00000000-0000-0000-0000-000000000000",
                        ),
                        headers=lib_hdrs,
                        validator=_expect_status(404),
                        **probe_kwargs,
                    )
                )
            if args.write_probe_isbn:
                report.add(
                    _run_probe(
                        "lms-books",
                        "books_command_add_copy_201",
                        join_url(args.gateway_url, f"/api/books/{args.write_probe_isbn}/copies"),
                        method="POST",
                        headers=lib_hdrs,
                        validator=_validate_new_copy,
                        **{**probe_kwargs, "probe_count": 1},
                    )
                )
        if reader_token:
            report.add(
                _run_probe(
                    "lms-books",
                    "books_command_reader_403",
                    join_url(args.gateway_url, f"/api/books/{UNKNOWN_ISBN}/copies"),
                    method="POST",
                    headers=auth_headers(reader_token),
                    validator=_expect_status(403),
                    **probe_kwargs,
                )
            )
            report.add(
                _run_probe(
                    "lms-books",
                    "books_copies_reader_403",
                    join_url(args.gateway_url, f"/api/books/{args.bootstrap_isbn}/copies"),
                    headers=auth_headers(reader_token),
                    validator=_expect_status(403),
                    **probe_kwargs,
                )
            )

    # 5. lms-readers (LIBRARIAN + READER views, search, RBAC, RF2 route).
    if "lms-readers" in services:
        report.add(
            _run_probe(
                "lms-readers",
                "readers_unauthenticated_401",
                join_url(args.gateway_url, "/api/readers"),
                validator=_expect_status(401),
                **probe_kwargs,
            )
        )
        readers_search_url = join_url(args.gateway_url, "/api/readers/search")
        readers_search_body = {"page": {"number": 1, "limit": 5}, "query": {}}
        if lib_token:
            lib_hdrs = auth_headers(lib_token)
            report.add(
                _run_probe(
                    "lms-readers",
                    "readers_list_librarian_200",
                    join_url(args.gateway_url, "/api/readers"),
                    headers=lib_hdrs,
                    validator=_validate_readers_list,
                    **probe_kwargs,
                )
            )
            report.add(
                _run_probe(
                    "lms-readers",
                    "readers_search_librarian_200",
                    readers_search_url,
                    method="POST",
                    headers=lib_hdrs,
                    json_body=readers_search_body,
                    validator=_validate_items_response(non_empty=False),
                    **probe_kwargs,
                )
            )
            report.add(
                _run_probe(
                    "lms-readers",
                    "readers_closure_rf2_route_404",
                    join_url(
                        args.gateway_url,
                        "/api/readers/closure-requests/00000000-0000-0000-0000-000000000000",
                    ),
                    headers=lib_hdrs,
                    validator=_expect_status(404),
                    **probe_kwargs,
                )
            )
        if reader_token:
            reader_hdrs = auth_headers(reader_token)
            report.add(
                _run_probe(
                    "lms-readers",
                    "readers_self_reader_200_etag",
                    join_url(args.gateway_url, "/api/readers"),
                    headers=reader_hdrs,
                    validator=_validate_reader_self(reader_user),
                    **probe_kwargs,
                )
            )
            report.add(
                _run_probe(
                    "lms-readers",
                    "readers_search_reader_403",
                    readers_search_url,
                    method="POST",
                    headers=reader_hdrs,
                    json_body=readers_search_body,
                    validator=_expect_status(403),
                    **probe_kwargs,
                )
            )

    # 6. lms-lendings (PostgreSQL search, RBAC, RF3 route), through the gateway and directly on each replica.
    if "lms-lendings" in services:
        for suffix, base_url in lendings_probe_targets(args.gateway_url, service_urls.get("lms-lendings", [])):
            lendings_search_url = join_url(base_url, "/api/lendings/search")
            lendings_search_body = {"page": {"number": 1, "limit": 5}, "query": {}}
            loss_url = join_url(
                base_url, "/api/lendings/losses/00000000-0000-0000-0000-000000000000"
            )
            report.add(
                _run_probe(
                    "lms-lendings",
                    f"lendings_unauthenticated_401{suffix}",
                    join_url(base_url, "/api/lendings/overdue"),
                    validator=_expect_status(401),
                    **probe_kwargs,
                )
            )
            if lib_token:
                lib_hdrs = auth_headers(lib_token)
                report.add(
                    _run_probe(
                        "lms-lendings",
                        f"lendings_search_librarian_200{suffix}",
                        lendings_search_url,
                        method="POST",
                        headers=lib_hdrs,
                        json_body=lendings_search_body,
                        validator=_validate_items_response(non_empty=False),
                        **probe_kwargs,
                    )
                )
                report.add(
                    _run_probe(
                        "lms-lendings",
                        f"lendings_loss_rf3_route_404{suffix}",
                        loss_url,
                        headers=lib_hdrs,
                        validator=_expect_status(404),
                        **probe_kwargs,
                    )
                )
            if reader_token:
                reader_hdrs = auth_headers(reader_token)
                report.add(
                    _run_probe(
                        "lms-lendings",
                        f"lendings_search_reader_403{suffix}",
                        lendings_search_url,
                        method="POST",
                        headers=reader_hdrs,
                        json_body=lendings_search_body,
                        validator=_expect_status(403),
                        **probe_kwargs,
                    )
                )
                report.add(
                    _run_probe(
                        "lms-lendings",
                        f"lendings_loss_reader_403{suffix}",
                        loss_url,
                        headers=reader_hdrs,
                        validator=_expect_status(403),
                        **probe_kwargs,
                    )
                )

    return report


def main(argv: Sequence[str] | None = None) -> int:
    args = parse_args(argv)
    try:
        report = run_post_deploy_validation(args)
    except ValueError as exc:
        print(f"Configuration error: {exc}", file=sys.stderr)
        return 2

    if args.junit_xml:
        report.write_junit_xml(args.junit_xml)
    if args.json_report:
        report.write_json(args.json_report)

    report.print_summary()
    if report.ok:
        return 0
    failed = {check.name for check in report.checks if not check.passed}
    if args.service not in ("all", "lms-authnusers") and failed <= {"auth_login_librarian", "auth_login_reader"}:
        print("The suite could not run: the test users could not log in (exit 2)")
        return 2
    return 1


if __name__ == "__main__":
    sys.exit(main())
