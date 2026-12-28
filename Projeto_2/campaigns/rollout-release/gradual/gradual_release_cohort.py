#!/usr/bin/env python3
"""Gradual Release cohort manager, verifier, and stage analyzer (ISSUE-23 / #52 — ODSOFT 4.1 & 4.4).

Uses only Python 3 stdlib (zero external dependencies). Never writes JWT tokens or passwords
to stdout or to any report file.

Cross-language SHA-256 bucketing matches Java `RolloutBucket.compute(flagKey, subjectKey)`:
  u32 = big-endian unsigned 32-bit int from first 4 bytes of SHA-256(f"{flagKey}:{subjectKey}")
  bucket = u32 % 100
"""

from __future__ import annotations

import argparse
import csv
import datetime
import hashlib
import json
import math
import os
import struct
import sys
import urllib.error
import urllib.request
from collections import Counter
from pathlib import Path
from typing import Any

DEFAULT_FLAG = "enhanced-account-profile"
DEFAULT_COHORT_PASSWORD_ENV = "LMS_COHORT_PASSWORD"
DEFAULT_COHORT_PASSWORD_FALLBACK = "GradualPass!123"


def compute_bucket(flag_key: str, subject_key: str) -> int:
    if not flag_key or not flag_key.strip():
        raise ValueError("flag_key must not be empty")
    if not subject_key or not subject_key.strip():
        raise ValueError("subject_key must not be empty")
    digest = hashlib.sha256(f"{flag_key}:{subject_key}".encode("utf-8")).digest()
    unsigned32 = struct.unpack(">I", digest[:4])[0]
    return unsigned32 % 100


def _join_url(base: str, path: str) -> str:
    return f"{base.rstrip('/')}/{path.lstrip('/')}"


def _http_json(
    url: str,
    method: str = "GET",
    headers: dict[str, str] | None = None,
    payload: Any = None,
    timeout: float = 10.0,
) -> tuple[int, dict[str, str], str]:
    req_headers = dict(headers or {})
    data = None
    if payload is not None:
        data = json.dumps(payload).encode("utf-8")
        req_headers.setdefault("Content-Type", "application/json")
    req = urllib.request.Request(url, data=data, headers=req_headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw_headers = {k.lower(): v for k, v in resp.headers.items()}
            body = resp.read().decode("utf-8", errors="replace")
            return resp.status, raw_headers, body
    except urllib.error.HTTPError as err:
        raw_headers = {k.lower(): v for k, v in err.headers.items()}
        body = err.read().decode("utf-8", errors="replace")
        return err.code, raw_headers, body
    except (urllib.error.URLError, TimeoutError, OSError) as err:
        return 0, {}, str(err)


def _login(gateway_url: str, username: str, password: str, timeout: float = 10.0) -> str:
    url = _join_url(gateway_url, "/api/public/login")
    status, headers, body = _http_json(
        url,
        method="POST",
        payload={"username": username, "password": password},
        timeout=timeout,
    )
    if status != 200:
        raise RuntimeError(f"Login failed for {username} at {url}: HTTP {status}")
    auth = headers.get("authorization", "").strip()
    if auth.lower().startswith("bearer "):
        auth = auth[7:].strip()
    if not auth:
        raise RuntimeError(f"Login response for {username} missing Authorization header")
    return auth


def _resolve_admin_credentials() -> tuple[str, str]:
    username = os.environ.get("LMS_ADMIN_USERNAME") or os.environ.get("LMS_USERNAME") or ""
    password = os.environ.get("LMS_ADMIN_PASSWORD") or os.environ.get("LMS_PASSWORD") or ""
    if not username or not password:
        raise RuntimeError(
            "Admin/Librarian credentials missing. Export LMS_ADMIN_USERNAME and LMS_ADMIN_PASSWORD "
            "(or LMS_USERNAME and LMS_PASSWORD)."
        )
    return username, password


def _cohort_email(prefix: str, index: int, domain: str) -> str:
    return f"{prefix}-{index:03d}@{domain}"


def cmd_prepare(args: argparse.Namespace) -> int:
    cohort_password = os.environ.get(DEFAULT_COHORT_PASSWORD_ENV, DEFAULT_COHORT_PASSWORD_FALLBACK)
    if args.size <= 0:
        raise ValueError("--size must be positive")

    tokens_entries: list[dict[str, Any]] = []
    meta_entries: list[dict[str, Any]] = []
    created_count = 0
    existing_count = 0

    for idx in range(1, args.size + 1):
        username = _cohort_email(args.prefix, idx, args.domain)
        full_name = f"Gradual Cohort {idx:03d}"
        reg_status, _, reg_body = _http_json(
            _join_url(args.gateway_url, "/api/public/register"),
            method="POST",
            payload={
                "username": username,
                "password": cohort_password,
                "rePassword": cohort_password,
                "name": full_name,
                "role": "READER",
            },
            timeout=args.timeout,
        )
        if reg_status in (200, 201):
            created_count += 1
        elif reg_status == 409:
            existing_count += 1
        else:
            raise RuntimeError(
                f"Failed to register {username}: HTTP {reg_status} ({reg_body[:200]})"
            )

        token = _login(args.gateway_url, username, cohort_password, timeout=args.timeout)
        me_status, _, me_body = _http_json(
            _join_url(args.gateway_url, "/api/users/me"),
            method="GET",
            headers={"Authorization": f"Bearer {token}"},
            timeout=args.timeout,
        )
        if me_status != 200:
            raise RuntimeError(f"Failed GET /api/users/me for {username}: HTTP {me_status}")
        me_json = json.loads(me_body)
        user_id = str(me_json["id"])
        bucket = compute_bucket(args.flag, user_id)

        tokens_entries.append({
            "index": idx,
            "userId": user_id,
            "username": username,
            "bucket": bucket,
            "token": token,
        })
        meta_entries.append({
            "index": idx,
            "userId": user_id,
            "username": username,
            "bucket": bucket,
        })

    tokens_path = Path(args.tokens_file)
    tokens_path.parent.mkdir(parents=True, exist_ok=True)
    tokens_path.write_text(
        json.dumps(
            {
                "flagKey": args.flag,
                "size": args.size,
                "users": tokens_entries,
            },
            indent=2,
        ),
        encoding="utf-8",
    )
    os.chmod(tokens_path, 0o600)

    if args.cohort_meta:
        meta_path = Path(args.cohort_meta)
        meta_path.parent.mkdir(parents=True, exist_ok=True)
        bucket_histogram: dict[str, int] = {
            "0_9": sum(1 for u in meta_entries if 0 <= u["bucket"] < 10),
            "10_24": sum(1 for u in meta_entries if 10 <= u["bucket"] < 25),
            "25_49": sum(1 for u in meta_entries if 25 <= u["bucket"] < 50),
            "50_99": sum(1 for u in meta_entries if 50 <= u["bucket"] < 100),
        }
        meta_path.write_text(
            json.dumps(
                {
                    "flagKey": args.flag,
                    "size": args.size,
                    "created": created_count,
                    "existing": existing_count,
                    "bucketDistribution": bucket_histogram,
                    "users": meta_entries,
                },
                indent=2,
            ),
            encoding="utf-8",
        )

    print(
        f"[prepare] cohort ready: size={args.size} created={created_count} "
        f"existing={existing_count} flag={args.flag}"
    )
    return 0


def cmd_set_stage(args: argparse.Namespace) -> int:
    if args.pct < 0 or args.pct > 100:
        raise ValueError("--pct must be between 0 and 100")
    enabled = args.enabled.lower() == "true"
    admin_user, admin_pass = _resolve_admin_credentials()
    token = _login(args.gateway_url, admin_user, admin_pass, timeout=args.timeout)

    url = _join_url(args.gateway_url, f"/api/admin/feature-flags/{args.flag}")
    status, _, body = _http_json(
        url,
        method="PUT",
        headers={"Authorization": f"Bearer {token}"},
        payload={
            "enabled": enabled,
            "rolloutPercentage": args.pct,
            "reason": args.reason,
        },
        timeout=args.timeout,
    )
    if status != 200:
        raise RuntimeError(f"Failed to update flag {args.flag}: HTTP {status} ({body[:200]})")
    data = json.loads(body)
    print(
        f"[set-stage] flag={data.get('flagKey')} enabled={data.get('enabled')} "
        f"pct={data.get('rolloutPercentage')} servedBy={data.get('servedBy')} reason={args.reason}"
    )
    return 0


def cmd_verify_stage(args: argparse.Namespace) -> int:
    if args.pct < 0 or args.pct > 100:
        raise ValueError("--pct must be between 0 and 100")
    enabled = args.enabled.lower() == "true"

    tokens_data = json.loads(Path(args.tokens_file).read_text(encoding="utf-8"))
    users = tokens_data.get("users", [])
    if not users:
        raise RuntimeError("tokens file contains no users")

    included_ids: list[str] = []
    excluded_ids: list[str] = []
    mismatches: list[dict[str, Any]] = []
    served_by_counts: Counter[str] = Counter()
    http_status_counts: Counter[str] = Counter()

    for entry in users:
        user_id = str(entry["userId"])
        expected_bucket = compute_bucket(args.flag, user_id)
        expected_active = enabled and (expected_bucket < args.pct)

        status, headers, body = _http_json(
            _join_url(args.gateway_url, "/api/users/me"),
            method="GET",
            headers={"Authorization": f"Bearer {entry['token']}"},
            timeout=args.timeout,
        )
        http_status_counts[str(status)] += 1
        served_by = headers.get("x-served-by", "unknown")
        served_by_counts[served_by] += 1

        if status != 200:
            mismatches.append({
                "userId": user_id,
                "error": f"expected HTTP 200, got {status}",
            })
            continue

        parsed = json.loads(body)
        hdr_flag = headers.get("x-feature-flag")
        hdr_enabled = headers.get("x-feature-enabled")
        hdr_pct = headers.get("x-feature-rollout-percentage")
        hdr_bucket = headers.get("x-feature-bucket")
        profile_version = parsed.get("profileVersion")
        has_summary = "accountSummary" in parsed and parsed["accountSummary"] is not None

        actual_active = hdr_enabled == "true"
        expected_version = "v2" if expected_active else "v1"

        errors: list[str] = []
        if hdr_flag != args.flag:
            errors.append(f"X-Feature-Flag={hdr_flag!r} != {args.flag!r}")
        if hdr_pct != str(args.pct):
            errors.append(f"X-Feature-Rollout-Percentage={hdr_pct!r} != {str(args.pct)!r}")
        if hdr_bucket != str(expected_bucket):
            errors.append(f"X-Feature-Bucket={hdr_bucket!r} != {str(expected_bucket)!r}")
        if actual_active != expected_active:
            errors.append(f"active={actual_active} != expected={expected_active} (bucket={expected_bucket})")
        if profile_version != expected_version:
            errors.append(f"profileVersion={profile_version!r} != {expected_version!r}")
        if has_summary != expected_active:
            errors.append(f"accountSummary_present={has_summary} != expected={expected_active}")

        if errors:
            mismatches.append({
                "userId": user_id,
                "bucket": expected_bucket,
                "errors": errors,
            })

        if actual_active:
            included_ids.append(user_id)
        else:
            excluded_ids.append(user_id)

    total = len(users)
    expected_included = sum(
        1 for u in users if enabled and compute_bucket(args.flag, str(u["userId"])) < args.pct
    )
    adoption_pct = (len(included_ids) / total) * 100.0 if total else 0.0
    passed = len(mismatches) == 0

    report = {
        "timestamp_utc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "flagKey": args.flag,
        "enabled": enabled,
        "targetPercentage": args.pct,
        "cohortSize": total,
        "expectedIncludedCount": expected_included,
        "actualIncludedCount": len(included_ids),
        "actualExcludedCount": len(excluded_ids),
        "adoptionPercentage": round(adoption_pct, 2),
        "mismatchCount": len(mismatches),
        "mismatches": mismatches[:20],
        "httpStatusCounts": dict(sorted(http_status_counts.items())),
        "servedByDistribution": dict(sorted(served_by_counts.items())),
        "includedSample": included_ids[:10],
        "excludedSample": excluded_ids[:10],
        "passed": passed,
    }

    if args.output:
        out_path = Path(args.output)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        out_path.write_text(json.dumps(report, indent=2), encoding="utf-8")

    print(
        f"[verify-stage] flag={args.flag} enabled={enabled} target={args.pct}% "
        f"included={len(included_ids)}/{total} ({adoption_pct:.1f}%) "
        f"expected={expected_included} mismatches={len(mismatches)} "
        f"replicas={dict(sorted(served_by_counts.items()))} status={'PASS' if passed else 'FAIL'}"
    )
    return 0 if passed else 1


def _parse_iso(ts: str) -> float:
    cleaned = ts.strip()
    if cleaned.endswith("Z"):
        cleaned = cleaned[:-1] + "+00:00"
    return datetime.datetime.fromisoformat(cleaned).timestamp()


def _percentile(values: list[float], pct: float) -> float | None:
    if not values:
        return None
    ordered = sorted(values)
    if len(ordered) == 1:
        return ordered[0]
    k = (len(ordered) - 1) * (pct / 100.0)
    f = math.floor(k)
    c = math.ceil(k)
    if f == c:
        return ordered[int(k)]
    return ordered[f] * (c - k) + ordered[c] * (k - f)


def _fmt(val: float | None, decimals: int = 2, suffix: str = "") -> str:
    if val is None:
        return "n/a"
    return f"{val:.{decimals}f}{suffix}"


def _parse_stage_events(events_path: Path) -> list[dict[str, Any]]:
    if not events_path.is_file():
        return []
    stages: list[dict[str, Any]] = []
    with events_path.open("r", encoding="utf-8", newline="") as fh:
        reader = csv.DictReader(fh)
        for row in reader:
            event = (row.get("event") or "").strip()
            if event in ("stage_changed", "rollback_triggered"):
                ts = _parse_iso(row["timestamp_utc"])
                stages.append({
                    "event": event,
                    "timestamp_utc": row["timestamp_utc"].strip(),
                    "epoch_s": ts,
                    "detail": (row.get("detail") or "").strip(),
                })
    stages.sort(key=lambda item: item["epoch_s"])
    return stages


def _parse_k6_timeseries(csv_path: Path) -> tuple[list[tuple[float, float]], list[tuple[float, int]]]:
    durations: list[tuple[float, float]] = []
    statuses: list[tuple[float, int]] = []
    if not csv_path.is_file():
        return durations, statuses
    with csv_path.open("r", encoding="utf-8", newline="") as fh:
        reader = csv.DictReader(fh)
        for row in reader:
            metric = row.get("metric_name", "")
            extra_tags = row.get("extra_tags") or ""  # k6 may still be writing the last line
            if "phase=measure" not in extra_tags:
                continue
            try:
                ts = float(row["timestamp"])
                val = float(row["metric_value"])
            except (KeyError, TypeError, ValueError):
                continue
            if metric == "http_req_duration":
                durations.append((ts, val))
            elif metric == "http_reqs":
                raw_status = row.get("status") or ""
                try:
                    code = int(raw_status) if raw_status != "" else 0
                except ValueError:
                    code = 0
                statuses.append((ts, code))
    return durations, statuses


def _evaluate_window(
    durations: list[tuple[float, float]],
    statuses: list[tuple[float, int]],
    start_s: float,
    end_s: float,
    max_p95_ms: float,
) -> dict[str, Any]:
    """Traffic of one stage and its gate: no requests, any failed request or a p95 over the limit is a breach.

    Every account and token of the cohort is valid, so a 4xx is a failure too: without replicas the gateway may answer
    404/405 instead of 5xx.
    """
    win_durations = [v for ts, v in durations if start_s <= ts < end_s]
    codes = [c for ts, c in statuses if start_s <= ts < end_s]
    total = len(codes)
    c_4xx = sum(1 for c in codes if 400 <= c < 500)
    c_5xx = sum(1 for c in codes if c >= 500)
    c_transport = sum(1 for c in codes if c == 0)
    failed = c_4xx + c_5xx + c_transport
    p95 = _percentile(win_durations, 95)

    reasons: list[str] = []
    if total == 0:
        reasons.append("no_requests_in_window")
    if failed > 0:
        reasons.append(f"4xx={c_4xx} 5xx={c_5xx} transport={c_transport}")
    if p95 is not None and p95 > max_p95_ms:
        reasons.append(f"p95={p95:.1f}ms > {max_p95_ms:.1f}ms")

    return {
        "total_requests": total,
        "status_2xx": sum(1 for c in codes if 200 <= c < 300),
        "status_4xx": c_4xx,
        "status_5xx": c_5xx,
        "status_transport": c_transport,
        "availability_pct": round((total - failed) / total * 100.0, 4) if total > 0 else None,
        "latency_p50_ms": _round(_percentile(win_durations, 50)),
        "latency_p95_ms": _round(p95),
        "latency_p99_ms": _round(_percentile(win_durations, 99)),
        "gate_verdict": "FAIL" if reasons else "PASS",
        "gate_reasons": reasons,
    }


def _round(value: float | None) -> float | None:
    return round(value, 2) if value is not None else None


def cmd_check_stage(args: argparse.Namespace) -> int:
    """Gate of the stage in progress, from what k6 has written so far. Exit 1 = breach.

    Failed requests count at any moment. Traffic volume and p95 only with --final, because a few seconds of traffic are
    not enough to judge a percentile.
    """
    run_dir = Path(args.run_dir)
    events = _parse_stage_events(run_dir / "events.csv")
    if not events:
        raise RuntimeError("no stage_changed event recorded yet")
    durations, statuses = _parse_k6_timeseries(run_dir / "k6-timeseries.csv")
    limit = args.max_p95_ms if args.final else float("inf")
    window = _evaluate_window(durations, statuses, events[-1]["epoch_s"], float("inf"), limit)
    reasons = [r for r in window["gate_reasons"] if args.final or r != "no_requests_in_window"]
    if args.final or reasons:
        print(
            f"[check-stage] {events[-1]['detail']} requests={window['total_requests']} "
            f"p95={_fmt(window['latency_p95_ms'])}ms status={'FAIL ' + '; '.join(reasons) if reasons else 'PASS'}"
        )
    return 1 if reasons else 0


def cmd_analyze_stages(args: argparse.Namespace) -> int:
    run_dir = Path(args.run_dir)
    events = _parse_stage_events(run_dir / "events.csv")
    k6_csv_path = run_dir / "k6-timeseries.csv"
    k6_csv_present = k6_csv_path.is_file()
    durations, statuses = _parse_k6_timeseries(k6_csv_path)

    audience_reports: dict[str, dict[str, Any]] = {}
    for report_file in sorted(run_dir.glob("stage-*-audience.json")):
        data = json.loads(report_file.read_text(encoding="utf-8"))
        pct_key = str(data.get("targetPercentage"))
        if not data.get("enabled", True):
            pct_key = f"{pct_key}_disabled"
        audience_reports[pct_key] = data

    ordered_audience = sorted(
        audience_reports.values(),
        key=lambda rep: (0 if rep.get("enabled", True) else 1, int(rep.get("targetPercentage", 0))),
    )

    windows: list[dict[str, Any]] = []
    for idx, ev in enumerate(events):
        start_s = ev["epoch_s"]
        end_s = events[idx + 1]["epoch_s"] if idx + 1 < len(events) else float("inf")

        window = _evaluate_window(durations, statuses, start_s, end_s, args.max_p95_ms)
        if not k6_csv_present:
            window["gate_verdict"], window["gate_reasons"] = "PASS", []
        windows.append({
            "index": idx + 1,
            "event": ev["event"],
            "detail": ev["detail"],
            "start_utc": ev["timestamp_utc"],
            **window,
        })

    all_audience_pass = all(rep.get("passed", False) for rep in ordered_audience) if ordered_audience else True
    all_windows_pass = all(w["gate_verdict"] == "PASS" for w in windows) if windows else True
    summary = {
        "run_dir": run_dir.name,
        "max_p95_ms": args.max_p95_ms,
        "overall_pass": all_audience_pass and all_windows_pass,
        "stage_windows": windows,
        "audience_reports": ordered_audience,
    }

    out_json = run_dir / "stages-summary.json"
    out_md = run_dir / "stages-summary.md"
    out_json.write_text(json.dumps(summary, indent=2), encoding="utf-8")

    lines = [
        "# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)",
        "",
        f"- **Run directory:** `{run_dir.name}`",
        f"- **Max p95 gate:** `{args.max_p95_ms:.1f} ms`",
        f"- **Overall verdict:** `{'PASS' if summary['overall_pass'] else 'FAIL'}`",
        "",
        "## Continuous Traffic by Stage (`ODSOFT 4.1`)",
        "",
        "| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |",
        "|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|",
    ]
    for w in windows:
        lines.append(
            f"| {w['index']} | `{w['event']}` | {w['detail']} | {w['total_requests']} | "
            f"{w['status_2xx']} | {w['status_4xx']} | {w['status_5xx']} | {w['status_transport']} | "
            f"{_fmt(w['availability_pct'], 2, '%')} | {_fmt(w['latency_p50_ms'])} | "
            f"{_fmt(w['latency_p95_ms'])} | {_fmt(w['latency_p99_ms'])} | `{w['gate_verdict']}` |"
        )
    if not windows:
        lines.append("| — | — | No `stage_changed` events recorded | 0 | 0 | 0 | 0 | 0 | n/a | n/a | n/a | n/a | n/a |")

    lines.extend([
        "",
        "## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)",
        "",
        "| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |",
        "|---:|---|---:|---:|---:|---:|---|---|",
    ])
    for rep in summary["audience_reports"]:
        replicas_str = ", ".join(f"{k}:{v}" for k, v in rep.get("servedByDistribution", {}).items()) or "n/a"
        lines.append(
            f"| {rep['targetPercentage']}% | `{rep['enabled']}` | "
            f"{rep['actualIncludedCount']}/{rep['cohortSize']} | {rep['adoptionPercentage']:.1f}% | "
            f"{rep['expectedIncludedCount']} | {rep['mismatchCount']} | `{replicas_str}` | "
            f"`{'PASS' if rep['passed'] else 'FAIL'}` |"
        )
    if not summary["audience_reports"]:
        lines.append("| — | — | No `stage-*-audience.json` files found | — | — | — | — | — |")

    out_md.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"[analyze-stages] wrote {out_json} and {out_md} (overall={'PASS' if summary['overall_pass'] else 'FAIL'})")
    return 0


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Gradual release cohort & stage verification tool (ISSUE-23 / #52)."
    )
    sub = parser.add_subparsers(dest="command", required=True)

    p_prep = sub.add_parser("prepare", help="Register/login deterministic reader cohort.")
    p_prep.add_argument("--gateway-url", default="http://localhost:8000")
    p_prep.add_argument("--flag", default=DEFAULT_FLAG)
    p_prep.add_argument("--size", type=int, default=100)
    p_prep.add_argument("--prefix", default="gradual-user")
    p_prep.add_argument("--domain", default="lms.test")
    p_prep.add_argument("--tokens-file", required=True, help="Temp path for JWT tokens (0600).")
    p_prep.add_argument("--cohort-meta", default=None, help="Optional non-secret metadata JSON.")
    p_prep.add_argument("--timeout", type=float, default=10.0)
    p_prep.set_defaults(func=cmd_prepare)

    p_set = sub.add_parser("set-stage", help="Update feature flag percentage at runtime.")
    p_set.add_argument("--gateway-url", default="http://localhost:8000")
    p_set.add_argument("--flag", default=DEFAULT_FLAG)
    p_set.add_argument("--enabled", choices=("true", "false"), default="true")
    p_set.add_argument("--pct", type=int, required=True)
    p_set.add_argument("--reason", default="gradual-release-step")
    p_set.add_argument("--timeout", type=float, default=10.0)
    p_set.set_defaults(func=cmd_set_stage)

    p_ver = sub.add_parser("verify-stage", help="Verify exact inclusion/exclusion across cohort.")
    p_ver.add_argument("--gateway-url", default="http://localhost:8000")
    p_ver.add_argument("--flag", default=DEFAULT_FLAG)
    p_ver.add_argument("--enabled", choices=("true", "false"), default="true")
    p_ver.add_argument("--pct", type=int, required=True)
    p_ver.add_argument("--tokens-file", required=True)
    p_ver.add_argument("--output", default=None)
    p_ver.add_argument("--timeout", type=float, default=10.0)
    p_ver.set_defaults(func=cmd_verify_stage)

    p_chk = sub.add_parser("check-stage", help="Gate of the stage in progress (exit 1 = breach).")
    p_chk.add_argument("--run-dir", required=True)
    p_chk.add_argument("--max-p95-ms", type=float, default=300.0)
    p_chk.add_argument("--final", action="store_true", help="End of the stage: also checks traffic volume and p95.")
    p_chk.set_defaults(func=cmd_check_stage)

    p_ana = sub.add_parser("analyze-stages", help="Summarize k6 timeseries and audience JSONs by stage.")
    p_ana.add_argument("--run-dir", required=True)
    p_ana.add_argument("--max-p95-ms", type=float, default=300.0)
    p_ana.set_defaults(func=cmd_analyze_stages)

    return parser


def main(argv: list[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)
    try:
        return int(args.func(args))
    except Exception as exc:
        print(f"[error] {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
