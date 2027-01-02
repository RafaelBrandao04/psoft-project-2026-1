#!/usr/bin/env python3
"""Fast smoke test suite for Dev and Staging pipelines (ODSOFT 3.6).

Checks:
  1. Direct Actuator readiness (/actuator/health/readiness) and /actuator/info (optional commit match).
  2. Authentication via Traefik gateway (/api/public/login) and rejection of unauthenticated access.
  3. Essential read-only functional probes per service behind the gateway (lms-lendings: also on each replica).
  4. Optional controlled-failure injection (--inject-failure) to prove pipeline gating without editing code.

Exit codes: 0 when all checks pass, 1 when any check fails.
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path
from typing import Sequence

if __package__ in (None, ""):
    sys.path.insert(0, str(Path(__file__).resolve().parent))

from common import (  # noqa: E402
    ALL_SERVICES,
    CheckResult,
    DEFAULT_BOOTSTRAP_ISBN,
    DEFAULT_GATEWAY_URL,
    SuiteReport,
    auth_headers,
    check_actuator_info,
    http_request,
    join_url,
    lendings_probe_targets,
    login_jwt,
    parse_service_urls,
    resolve_credentials,
    target_services,
    wait_for_readiness,
)

INJECT_MODES = ("none", "commit-mismatch", "health-down", "functional-404")


def parse_args(argv: Sequence[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="LMS P2 smoke tests for Dev and Staging environments (ODSOFT 3.6)."
    )
    parser.add_argument("--env", default="dev", help="Environment label (e.g. dev, staging, local).")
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
        "--bootstrap-isbn",
        default=DEFAULT_BOOTSTRAP_ISBN,
        help=f"Seeded ISBN used for read check (default: {DEFAULT_BOOTSTRAP_ISBN}).",
    )
    parser.add_argument(
        "--inject-failure",
        default="none",
        choices=INJECT_MODES,
        help="Controlled failure injection mode to verify pipeline gating.",
    )
    parser.add_argument("--junit-xml", default=None, help="Output path for JUnit XML report.")
    parser.add_argument("--json-report", default=None, help="Output path for JSON report.")
    return parser.parse_args(argv)


def _check_expect_status(
    service: str,
    name: str,
    url: str,
    expected_status: int,
    method: str = "GET",
    headers: dict[str, str] | None = None,
    json_body: object = None,
    timeout: float = 5.0,
    host_header: str | None = None,
    note: str = "",
) -> CheckResult:
    resp = http_request(
        url,
        method=method,
        headers=headers,
        json_body=json_body,
        timeout=timeout,
        host_header=host_header,
    )
    passed = resp.status == expected_status
    suffix = f" ({note})" if note else ""
    msg = (
        f"{method} {url} -> HTTP {resp.status} (expected {expected_status}){suffix}"
        if resp.error is None
        else f"{method} {url} -> error: {resp.error}"
    )
    return CheckResult(
        name=name,
        service=service,
        passed=passed,
        duration_ms=resp.duration_ms,
        message=msg,
        details={"url": url, "http_status": resp.status, "expected_status": expected_status},
    )


def run_smoke_tests(args: argparse.Namespace) -> SuiteReport:
    report = SuiteReport(
        suite="smoke-tests",
        environment=args.env,
        service_target=args.service,
        gateway_url=args.gateway_url,
        expected_commit=args.expected_commit,
    )
    services = target_services(args.service)
    service_urls = parse_service_urls(
        args.service_url,
        args.service,
        use_local_defaults=not args.no_default_service_urls,
    )

    effective_commit = args.expected_commit
    if args.inject_failure == "commit-mismatch":
        effective_commit = "0000000-injected-mismatch"
        report.expected_commit = effective_commit

    # 1. Direct Actuator readiness and version/commit checks (all replicas per service).
    for svc in services:
        urls = service_urls.get(svc, [])
        if args.inject_failure == "health-down":
            if not urls:
                report.add(
                    CheckResult(
                        name="readiness",
                        service=svc,
                        passed=False,
                        duration_ms=0.0,
                        message="Injected failure: simulated readiness DOWN (health-down mode)",
                        details={"injected": True},
                    )
                )
            else:
                for idx, base_url in enumerate(urls, start=1):
                    suffix = f"#{idx}" if len(urls) > 1 else ""
                    report.add(
                        CheckResult(
                            name=f"readiness{suffix}",
                            service=svc,
                            passed=False,
                            duration_ms=0.0,
                            message="Injected failure: simulated readiness DOWN (health-down mode)",
                            details={
                                "url": join_url(base_url, "/actuator/health/readiness"),
                                "injected": True,
                            },
                        )
                    )
            continue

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
            ready = wait_for_readiness(
                svc,
                base_url,
                retries=args.retries,
                interval=args.retry_interval,
                timeout=min(args.timeout, 3.0),
                host_header=args.host_header,
                check_suffix=suffix,
            )
            report.add(ready)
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

    # 2. Authentication via gateway (needed for protected API smoke checks).
    lib_user, lib_pass, _, _ = resolve_credentials()
    token, login_resp = login_jwt(
        args.gateway_url,
        lib_user,
        lib_pass,
        timeout=args.timeout,
        host_header=args.host_header,
    )
    login_ok = token is not None and login_resp.status == 200
    report.add(
        CheckResult(
            name="auth_login_librarian",
            service="lms-authnusers",
            passed=login_ok,
            duration_ms=login_resp.duration_ms,
            message=(
                "POST /api/public/login -> HTTP 200 with JWT"
                if login_ok
                else f"Login failed: http={login_resp.status}, error={login_resp.error or 'missing Authorization header'}"
            ),
            details={"url": join_url(args.gateway_url, "/api/public/login"), "http_status": login_resp.status},
        )
    )

    # 3. Unauthenticated request rejection (distinct from admin_search_requires_auth).
    if args.service == "lms-readers":
        protected_path, protected_method, protected_body = "/api/readers", "GET", None
    elif args.service == "lms-authnusers":
        protected_path, protected_method, protected_body = "/api/users/me", "PATCH", {}
    elif args.service == "lms-lendings":
        protected_path = None  # checked in step 4
    else:
        protected_path, protected_method, protected_body = "/api/books", "GET", None
    if protected_path:
        report.add(
            _check_expect_status(
                service=args.service if args.service != "all" else "gateway",
                name="auth_reject_unauthenticated",
                url=join_url(args.gateway_url, protected_path),
                expected_status=401,
                method=protected_method,
                json_body=protected_body,
                timeout=args.timeout,
                host_header=args.host_header,
            )
        )

    if args.inject_failure == "functional-404":
        injected_paths = {
            "lms-authnusers": "/api/public/__injected_missing_endpoint__",
            "lms-readers": "/api/readers/__injected_missing_endpoint__",
            "lms-lendings": "/api/lendings/__injected_missing_endpoint__",
        }
        injected_path = injected_paths.get(
            args.service, "/api/books/__injected_missing_endpoint__"
        )
        report.add(
            _check_expect_status(
                service=args.service if args.service != "all" else "gateway",
                name="injected_functional_probe",
                url=join_url(args.gateway_url, injected_path),
                expected_status=200,
                headers=auth_headers(token) if token else None,
                timeout=args.timeout,
                host_header=args.host_header,
                note="injected failure mode functional-404",
            )
        )

    # 4. Essential read-only functional probes per service behind Traefik.
    if "lms-authnusers" in services:
        report.add(
            _check_expect_status(
                service="lms-authnusers",
                name="auth_reject_invalid_credentials",
                url=join_url(args.gateway_url, "/api/public/login"),
                expected_status=401,
                method="POST",
                json_body={"username": lib_user, "password": "WrongPassword!999"},
                timeout=args.timeout,
                host_header=args.host_header,
            )
        )
        report.add(
            _check_expect_status(
                service="lms-authnusers",
                name="admin_search_requires_auth",
                url=join_url(args.gateway_url, "/api/admin/users/search"),
                expected_status=401,
                method="POST",
                json_body={"page": {"number": 1, "limit": 1}, "query": {}},
                timeout=args.timeout,
                host_header=args.host_header,
            )
        )

    lendings_targets = lendings_probe_targets(args.gateway_url, service_urls.get("lms-lendings", []))
    if "lms-lendings" in services:
        for suffix, base_url in lendings_targets:
            report.add(
                _check_expect_status(
                    service="lms-lendings",
                    name=f"lendings_reject_unauthenticated{suffix}",
                    url=join_url(base_url, "/api/lendings/overdue"),
                    expected_status=401,
                    timeout=args.timeout,
                    host_header=args.host_header,
                )
            )

    if not token:
        return report

    hdrs = auth_headers(token)

    if "lms-books" in services:
        list_url = join_url(args.gateway_url, "/api/books?title=")
        list_resp = http_request(
            list_url, headers=hdrs, timeout=args.timeout, host_header=args.host_header
        )
        items = list_resp.json_body.get("items") if isinstance(list_resp.json_body, dict) else None
        list_ok = list_resp.status == 200 and isinstance(items, list) and len(items) > 0
        report.add(
            CheckResult(
                name="books_list_query",
                service="lms-books",
                passed=list_ok,
                duration_ms=list_resp.duration_ms,
                message=(
                    f"GET /api/books?title= -> HTTP 200 ({len(items)} items)"
                    if list_ok
                    else f"GET /api/books?title= failed: http={list_resp.status}, items_type={type(items).__name__}"
                ),
                details={
                    "url": list_url,
                    "http_status": list_resp.status,
                    "item_count": len(items) if isinstance(items, list) else 0,
                },
            )
        )

        isbn_url = join_url(args.gateway_url, f"/api/books/{args.bootstrap_isbn}")
        isbn_resp = http_request(
            isbn_url, headers=hdrs, timeout=args.timeout, host_header=args.host_header
        )
        isbn_ok = (
            isbn_resp.status == 200
            and isinstance(isbn_resp.json_body, dict)
            and isbn_resp.json_body.get("isbn") == args.bootstrap_isbn
        )
        report.add(
            CheckResult(
                name="books_get_by_isbn_query",
                service="lms-books",
                passed=isbn_ok,
                duration_ms=isbn_resp.duration_ms,
                message=(
                    f"GET /api/books/{args.bootstrap_isbn} -> HTTP 200"
                    if isbn_ok
                    else f"GET /api/books/{args.bootstrap_isbn} failed: http={isbn_resp.status}"
                ),
                details={"url": isbn_url, "http_status": isbn_resp.status},
            )
        )

        # Read-only probe routed to books-command (PostgreSQL) via Traefik priority rule.
        cmd_url = join_url(
            args.gateway_url, "/api/genres/consolidations/00000000-0000-0000-0000-000000000000"
        )
        report.add(
            _check_expect_status(
                service="lms-books",
                name="books_command_route_probe",
                url=cmd_url,
                expected_status=404,
                headers=hdrs,
                timeout=args.timeout,
                host_header=args.host_header,
                note="books-command/Postgres reachable without mutating state",
            )
        )

    if "lms-readers" in services:
        readers_url = join_url(args.gateway_url, "/api/readers")
        readers_resp = http_request(
            readers_url, headers=hdrs, timeout=args.timeout, host_header=args.host_header
        )
        readers_ok = (
            readers_resp.status == 200
            and isinstance(readers_resp.json_body, list)
            and len(readers_resp.json_body) > 0
        )
        report.add(
            CheckResult(
                name="readers_list_librarian",
                service="lms-readers",
                passed=readers_ok,
                duration_ms=readers_resp.duration_ms,
                message=(
                    f"GET /api/readers -> HTTP 200 ({len(readers_resp.json_body)} readers)"
                    if readers_ok
                    else f"GET /api/readers failed: http={readers_resp.status}, body_type={type(readers_resp.json_body).__name__}"
                ),
                details={
                    "url": readers_url,
                    "http_status": readers_resp.status,
                    "item_count": len(readers_resp.json_body)
                    if isinstance(readers_resp.json_body, list)
                    else 0,
                },
            )
        )

    if "lms-lendings" in services:
        for suffix, base_url in lendings_targets:
            search_url = join_url(base_url, "/api/lendings/search")
            search_resp = http_request(
                search_url,
                method="POST",
                headers=hdrs,
                json_body={"page": {"number": 1, "limit": 1}, "query": {}},
                timeout=args.timeout,
                host_header=args.host_header,
            )
            found = search_resp.json_body.get("items") if isinstance(search_resp.json_body, dict) else None
            search_ok = search_resp.status == 200 and isinstance(found, list)
            report.add(
                CheckResult(
                    name=f"lendings_search_librarian{suffix}",
                    service="lms-lendings",
                    passed=search_ok,
                    duration_ms=search_resp.duration_ms,
                    message=(
                        f"POST /api/lendings/search -> HTTP 200 ({len(found)} items; empty is valid)"
                        if search_ok
                        else f"POST /api/lendings/search failed: http={search_resp.status}, items_type={type(found).__name__}"
                    ),
                    details={"url": search_url, "http_status": search_resp.status},
                )
            )
            report.add(
                _check_expect_status(
                    service="lms-lendings",
                    name=f"lendings_loss_route_probe{suffix}",
                    url=join_url(
                        base_url, "/api/lendings/losses/00000000-0000-0000-0000-000000000000"
                    ),
                    expected_status=404,
                    headers=hdrs,
                    timeout=args.timeout,
                    host_header=args.host_header,
                    note="RF3 Saga table reachable without mutating state",
                )
            )

    return report


def main(argv: Sequence[str] | None = None) -> int:
    args = parse_args(argv)
    try:
        report = run_smoke_tests(args)
    except ValueError as exc:
        print(f"Configuration error: {exc}", file=sys.stderr)
        return 1

    if args.junit_xml:
        report.write_junit_xml(args.junit_xml)
    if args.json_report:
        report.write_json(args.json_report)

    report.print_summary()
    return 0 if report.ok else 1


if __name__ == "__main__":
    sys.exit(main())
