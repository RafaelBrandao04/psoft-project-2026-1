"""Shared helpers for P2 smoke tests and post-deploy validation suites (ISSUE-17 / #46).

Uses Python 3 standard library only so the exact same scripts run on Jenkins Windows (bat),
Linux (sh), and developer machines without extra runtime dependencies.
"""

from __future__ import annotations

import base64
from dataclasses import dataclass, field
from datetime import datetime, timezone
import json
import os
from pathlib import Path
import time
import urllib.error
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from typing import Any, Sequence

DEFAULT_GATEWAY_URL = "http://localhost:8000"
DEFAULT_BOOTSTRAP_ISBN = "9789720706386"
DEFAULT_SERVICE_URLS: dict[str, tuple[str, ...]] = {
    "lms-authnusers": ("http://localhost:8084",),
    "lms-readers": ("http://localhost:8085",),
    "lms-books": ("http://localhost:8087", "http://localhost:8088"),
    "lms-lendings": ("http://localhost:8089", "http://localhost:8091"),
}
ALL_SERVICES: tuple[str, ...] = ("lms-authnusers", "lms-books", "lms-readers", "lms-lendings")


@dataclass
class HttpResponse:
    """Normalized result of an HTTP call without raising on 4xx/5xx or network errors."""

    url: str
    method: str
    status: int
    headers: dict[str, str]
    body_text: str
    json_body: Any
    duration_ms: float
    error: str | None = None


@dataclass
class CheckResult:
    """Outcome of a single validation check."""

    name: str
    service: str
    passed: bool
    duration_ms: float
    message: str
    details: dict[str, Any] = field(default_factory=dict)


@dataclass
class SuiteReport:
    """Aggregated execution report for JUnit XML, JSON, and console output."""

    suite: str
    environment: str
    service_target: str
    gateway_url: str
    expected_commit: str | None = None
    started_at: str = field(
        default_factory=lambda: datetime.now(timezone.utc).isoformat()
    )
    checks: list[CheckResult] = field(default_factory=list)
    _start_monotonic: float = field(default_factory=time.monotonic, repr=False)

    def add(self, result: CheckResult) -> CheckResult:
        self.checks.append(result)
        return result

    @property
    def passed_count(self) -> int:
        return sum(1 for c in self.checks if c.passed)

    @property
    def failed_count(self) -> int:
        return sum(1 for c in self.checks if not c.passed)

    @property
    def ok(self) -> bool:
        return len(self.checks) > 0 and self.failed_count == 0

    @property
    def total_duration_ms(self) -> float:
        return round((time.monotonic() - self._start_monotonic) * 1000.0, 2)

    def to_dict(self) -> dict[str, Any]:
        return {
            "suite": self.suite,
            "environment": self.environment,
            "service_target": self.service_target,
            "gateway_url": self.gateway_url,
            "expected_commit": self.expected_commit,
            "started_at": self.started_at,
            "total_duration_ms": self.total_duration_ms,
            "total_checks": len(self.checks),
            "passed": self.passed_count,
            "failed": self.failed_count,
            "status": "PASSED" if self.ok else "FAILED",
            "checks": [
                {
                    "name": c.name,
                    "service": c.service,
                    "passed": c.passed,
                    "duration_ms": round(c.duration_ms, 2),
                    "message": c.message,
                    "details": c.details,
                }
                for c in self.checks
            ],
        }

    def write_json(self, path: str | os.PathLike[str]) -> None:
        target = Path(path)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(
            json.dumps(self.to_dict(), indent=2, ensure_ascii=False) + "\n",
            encoding="utf-8",
        )

    def write_junit_xml(self, path: str | os.PathLike[str]) -> None:
        target = Path(path)
        target.parent.mkdir(parents=True, exist_ok=True)

        total_seconds = self.total_duration_ms / 1000.0
        testsuite = ET.Element(
            "testsuite",
            attrib={
                "name": f"{self.suite}.{self.environment}.{self.service_target}",
                "tests": str(len(self.checks)),
                "failures": str(self.failed_count),
                "errors": "0",
                "skipped": "0",
                "time": f"{total_seconds:.3f}",
                "timestamp": self.started_at,
            },
        )
        properties = ET.SubElement(testsuite, "properties")
        for key, value in (
            ("environment", self.environment),
            ("service", self.service_target),
            ("gateway_url", self.gateway_url),
            ("expected_commit", self.expected_commit or ""),
        ):
            ET.SubElement(properties, "property", attrib={"name": key, "value": value})

        for check in self.checks:
            testcase = ET.SubElement(
                testsuite,
                "testcase",
                attrib={
                    "classname": f"{self.suite}.{check.service}",
                    "name": check.name,
                    "time": f"{check.duration_ms / 1000.0:.3f}",
                },
            )
            if not check.passed:
                failure = ET.SubElement(
                    testcase,
                    "failure",
                    attrib={"message": check.message, "type": "AssertionError"},
                )
                detail_text = check.message
                if check.details:
                    detail_text += "\n" + json.dumps(check.details, ensure_ascii=False)
                failure.text = detail_text

        tree = ET.ElementTree(testsuite)
        ET.indent(tree, space="  ")
        tree.write(target, encoding="utf-8", xml_declaration=True)

    def print_summary(self) -> None:
        print(
            f"\n=== {self.suite} | env={self.environment} | "
            f"service={self.service_target} | gateway={self.gateway_url} ==="
        )
        if self.expected_commit:
            print(f"Expected commit: {self.expected_commit}")
        for check in self.checks:
            tag = "PASS" if check.passed else "FAIL"
            print(
                f"  [{tag}] {check.service} :: {check.name} "
                f"({check.duration_ms:.1f} ms) - {check.message}"
            )
        verdict = "PASSED" if self.ok else "FAILED"
        print(
            f"--- Verdict: {verdict} "
            f"({self.passed_count}/{len(self.checks)} passed, "
            f"{self.failed_count} failed, {self.total_duration_ms:.1f} ms total) ---"
        )


def join_url(base_url: str, path: str) -> str:
    return f"{base_url.rstrip('/')}/{path.lstrip('/')}"


def _try_parse_json(raw: str) -> Any:
    if not raw:
        return None
    try:
        return json.loads(raw)
    except ValueError:
        return None


def http_request(
    url: str,
    method: str = "GET",
    headers: dict[str, str] | None = None,
    json_body: Any = None,
    timeout: float = 5.0,
    host_header: str | None = None,
) -> HttpResponse:
    """Perform an HTTP request using stdlib urllib without failing on HTTP error codes."""
    req_headers: dict[str, str] = {"Accept": "application/json"}
    if headers:
        req_headers.update(headers)

    parsed = urllib.parse.urlparse(url)
    # Tomcat rejects Host headers containing '_' (common in Docker container names) with HTTP 400.
    effective_host = host_header
    if effective_host is None and parsed.hostname and "_" in parsed.hostname:
        effective_host = "localhost"
    if effective_host:
        req_headers["Host"] = effective_host

    data: bytes | None = None
    if json_body is not None:
        data = json.dumps(json_body).encode("utf-8")
        req_headers.setdefault("Content-Type", "application/json")

    req = urllib.request.Request(url, data=data, headers=req_headers, method=method.upper())
    start = time.monotonic()
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw_bytes = resp.read()
            duration_ms = (time.monotonic() - start) * 1000.0
            body_text = raw_bytes.decode("utf-8", errors="replace")
            resp_headers = {k.lower(): v for k, v in resp.headers.items()}
            return HttpResponse(
                url=url,
                method=method.upper(),
                status=int(resp.status),
                headers=resp_headers,
                body_text=body_text,
                json_body=_try_parse_json(body_text),
                duration_ms=duration_ms,
            )
    except urllib.error.HTTPError as exc:
        raw_bytes = exc.read()
        duration_ms = (time.monotonic() - start) * 1000.0
        body_text = raw_bytes.decode("utf-8", errors="replace")
        resp_headers = {k.lower(): v for k, v in exc.headers.items()} if exc.headers else {}
        return HttpResponse(
            url=url,
            method=method.upper(),
            status=int(exc.code),
            headers=resp_headers,
            body_text=body_text,
            json_body=_try_parse_json(body_text),
            duration_ms=duration_ms,
        )
    except (urllib.error.URLError, TimeoutError, OSError) as exc:
        duration_ms = (time.monotonic() - start) * 1000.0
        return HttpResponse(
            url=url,
            method=method.upper(),
            status=0,
            headers={},
            body_text="",
            json_body=None,
            duration_ms=duration_ms,
            error=str(exc),
        )


def wait_for_readiness(
    service: str,
    service_url: str,
    retries: int = 15,
    interval: float = 2.0,
    timeout: float = 3.0,
    host_header: str | None = None,
    check_suffix: str = "",
) -> CheckResult:
    """Poll /actuator/health/readiness (fallback to /actuator/health on 404) until UP."""
    start = time.monotonic()
    readiness_url = join_url(service_url, "/actuator/health/readiness")
    health_url = join_url(service_url, "/actuator/health")
    last_status = 0
    last_body_status: Any = None
    last_error: str | None = None
    used_url = readiness_url

    attempts = max(1, retries)
    for attempt in range(1, attempts + 1):
        used_url = readiness_url
        resp = http_request(readiness_url, timeout=timeout, host_header=host_header)
        if resp.status == 404:
            used_url = health_url
            resp = http_request(health_url, timeout=timeout, host_header=host_header)
        last_status = resp.status
        last_error = resp.error
        if isinstance(resp.json_body, dict):
            last_body_status = resp.json_body.get("status")
        else:
            last_body_status = None

        if resp.status == 200 and last_body_status == "UP":
            return CheckResult(
                name=f"readiness{check_suffix}",
                service=service,
                passed=True,
                duration_ms=(time.monotonic() - start) * 1000.0,
                message=f"UP on attempt {attempt}/{attempts} ({used_url})",
                details={"url": used_url, "status": 200, "attempts": attempt},
            )
        if attempt < attempts:
            time.sleep(interval)

    detail: dict[str, Any] = {
        "url": used_url,
        "http_status": last_status,
        "health_status": last_body_status,
        "attempts": attempts,
    }
    if last_error:
        detail["error"] = last_error
    return CheckResult(
        name=f"readiness{check_suffix}",
        service=service,
        passed=False,
        duration_ms=(time.monotonic() - start) * 1000.0,
        message=(
            f"Not ready after {attempts} attempt(s): "
            f"http={last_status}, status={last_body_status!r}"
            + (f", error={last_error}" if last_error else "")
        ),
        details=detail,
    )


def _extract_git_commit(info_json: dict[str, Any]) -> str | None:
    """Extract build git commit from Spring Boot /actuator/info (nested or flat)."""
    build = info_json.get("build")
    if isinstance(build, dict):
        git_section = build.get("git")
        if isinstance(git_section, dict) and git_section.get("commit"):
            return str(git_section["commit"]).strip()
        if build.get("git.commit"):
            return str(build["git.commit"]).strip()
    top_git = info_json.get("git")
    if isinstance(top_git, dict):
        commit = top_git.get("commit")
        if isinstance(commit, dict) and commit.get("id"):
            return str(commit["id"]).strip()
        if isinstance(commit, str) and commit.strip():
            return commit.strip()
    return None


def _commits_match(actual: str | None, expected: str) -> bool:
    if not actual:
        return False
    a = actual.strip().lower()
    e = expected.strip().lower()
    if not a or not e:
        return False
    return a == e or a.startswith(e) or e.startswith(a)


def check_actuator_info(
    service: str,
    service_url: str,
    expected_commit: str | None = None,
    timeout: float = 3.0,
    host_header: str | None = None,
    check_suffix: str = "",
) -> CheckResult:
    """Check /actuator/info availability and optional git commit traceability."""
    info_url = join_url(service_url, "/actuator/info")
    resp = http_request(info_url, timeout=timeout, host_header=host_header)
    if resp.status != 200 or not isinstance(resp.json_body, dict):
        return CheckResult(
            name=f"actuator_info{check_suffix}",
            service=service,
            passed=False,
            duration_ms=resp.duration_ms,
            message=(
                f"Expected HTTP 200 JSON from {info_url}, got http={resp.status}"
                + (f", error={resp.error}" if resp.error else "")
            ),
            details={"url": info_url, "http_status": resp.status},
        )

    build = resp.json_body.get("build") if isinstance(resp.json_body.get("build"), dict) else {}
    artifact = build.get("artifact")
    version = build.get("version")
    actual_commit = _extract_git_commit(resp.json_body)
    role = None
    lms_info = resp.json_body.get("lms")
    if isinstance(lms_info, dict):
        role = lms_info.get("role")

    details: dict[str, Any] = {
        "url": info_url,
        "artifact": artifact,
        "version": version,
        "commit": actual_commit,
    }
    if role:
        details["role"] = role

    if expected_commit:
        if not _commits_match(actual_commit, expected_commit):
            details["expected_commit"] = expected_commit
            return CheckResult(
                name=f"actuator_info{check_suffix}",
                service=service,
                passed=False,
                duration_ms=resp.duration_ms,
                message=(
                    f"Commit mismatch: expected '{expected_commit}', "
                    f"got '{actual_commit or '<missing>'}'"
                ),
                details=details,
            )

    commit_label = actual_commit[:12] if actual_commit else "<not set>"
    return CheckResult(
        name=f"actuator_info{check_suffix}",
        service=service,
        passed=True,
        duration_ms=resp.duration_ms,
        message=f"artifact={artifact}, version={version}, commit={commit_label}",
        details=details,
    )


def resolve_credentials() -> tuple[str, str, str, str]:
    """Read test credentials from env vars, falling back to local bootstrap accounts."""
    lib_user = os.environ.get("LMS_LIBRARIAN_USER", "maria@gmail.com")
    lib_pass = os.environ.get("LMS_LIBRARIAN_PASS", "Mariaroberta!123")
    reader_user = os.environ.get("LMS_READER_USER", "manuel@gmail.com")
    reader_pass = os.environ.get("LMS_READER_PASS", "Manuelino123!")
    return lib_user, lib_pass, reader_user, reader_pass


def login_jwt(
    gateway_url: str,
    username: str,
    password: str,
    timeout: float = 5.0,
    host_header: str | None = None,
    headers: dict[str, str] | None = None,
) -> tuple[str | None, HttpResponse]:
    """Authenticate against /api/public/login and return (token_without_bearer, response)."""
    url = join_url(gateway_url, "/api/public/login")
    resp = http_request(
        url,
        method="POST",
        headers=headers,
        json_body={"username": username, "password": password},
        timeout=timeout,
        host_header=host_header,
    )
    if resp.status != 200:
        return None, resp
    raw_auth = resp.headers.get("authorization", "")
    token = raw_auth.strip()
    if token.lower().startswith("bearer "):
        token = token[7:].strip()
    return (token or None), resp


def decode_jwt_payload(token: str) -> dict[str, Any] | None:
    """Decode JWT payload segment without verifying signature (for structural checks only)."""
    parts = token.split(".")
    if len(parts) != 3:
        return None
    payload_b64 = parts[1]
    padding = "=" * ((4 - len(payload_b64) % 4) % 4)
    try:
        decoded = base64.urlsafe_b64decode((payload_b64 + padding).encode("ascii"))
        parsed = json.loads(decoded.decode("utf-8"))
        return parsed if isinstance(parsed, dict) else None
    except (ValueError, UnicodeDecodeError):
        return None


def parse_service_urls(
    raw_values: list[str] | None,
    target_service: str,
    use_local_defaults: bool = True,
) -> dict[str, list[str]]:
    """Parse repeatable --service-url arguments ('service=url' or bare 'url' for 1 service).

    Multiple entries for the same service are preserved in order (exact duplicates removed)
    so Staging/Prod runs verify every replica individually.
    """
    selected = list(ALL_SERVICES) if target_service == "all" else [target_service]
    result: dict[str, list[str]] = {}

    def _append(svc: str, url: str) -> None:
        bucket = result.setdefault(svc, [])
        if url not in bucket:
            bucket.append(url)

    if raw_values:
        for item in raw_values:
            if "=" in item:
                svc, url = item.split("=", 1)
                svc = svc.strip()
                url = url.strip()
                if svc and url:
                    _append(svc, url)
            elif len(selected) == 1:
                _append(selected[0], item.strip())
            else:
                raise ValueError(
                    f"Ambiguous --service-url '{item}': use service=url format when --service=all"
                )
    elif use_local_defaults:
        for svc in selected:
            for url in DEFAULT_SERVICE_URLS.get(svc, ()):
                _append(svc, url)

    return {svc: urls for svc, urls in result.items() if svc in selected and urls}


def lendings_probe_targets(gateway_url: str, replica_urls: Sequence[str]) -> list[tuple[str, str]]:
    """Where to probe lms-lendings, as (check suffix, base URL): through the gateway and directly on each replica.

    The gateway probes prove that /api/lendings goes to lms-lendings and not to the monolith, which has no
    /api/lendings/losses. The direct ones find a broken replica that the load balancer would hide.
    """
    suffixes = [f"#{idx}" for idx in range(1, len(replica_urls) + 1)] if len(replica_urls) > 1 else ["#direct"]
    return [("@gateway", gateway_url), *zip(suffixes, replica_urls)]


def parse_header(raw: str) -> tuple[str, str]:
    """Parse a 'Name: value' request header (ValueError when it has no name or no value)."""
    name, _, value = raw.partition(":")
    name, value = name.strip(), value.strip()
    if not name or not value:
        raise ValueError(f"Invalid header '{raw}': use 'Name: value'")
    return name, value


def target_services(service_arg: str) -> list[str]:
    return list(ALL_SERVICES) if service_arg == "all" else [service_arg]


def auth_headers(token: str) -> dict[str, str]:
    return {"Authorization": f"Bearer {token}"}
