#!/usr/bin/env python3
"""Medição do atraso de propagação CQRS (QA-PERF-03 — ISSUE-25 / #54).

Usa apenas a biblioteca padrão de Python 3 (zero dependências externas).
Mede o tempo entre a conclusão de uma escrita no lado command (`PATCH /api/books/{isbn}`)
e a visibilidade da nova versão/marcador no lado query (`GET /api/books/{isbn}`).

Credenciais são lidas exclusivamente de `LMS_USERNAME` / `LMS_PASSWORD` e nunca são
escritas nos ficheiros de saída (`propagation-lag.csv`, `.json`, `.md`).
"""

from __future__ import annotations

import argparse
import csv
import datetime
import json
import math
import os
import statistics
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from pathlib import Path
from typing import Any


def is_valid_isbn13(isbn: str) -> bool:
    """Valida dígito de controlo ISBN-13."""
    digits = isbn.replace("-", "").replace(" ", "")
    if len(digits) != 13 or not digits.isdigit():
        return False
    total = sum(int(d) * (1 if i % 2 == 0 else 3) for i, d in enumerate(digits[:12]))
    check_digit = (10 - (total % 10)) % 10
    return check_digit == int(digits[12])


def strip_etag(value: str | None) -> str:
    if not value:
        return ""
    cleaned = value.strip()
    if cleaned.lower().startswith("w/"):
        cleaned = cleaned[2:].strip()
    return cleaned.strip('"').strip()


def percentile(values: list[float], pct: float) -> float | None:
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


def http_request(
    method: str,
    url: str,
    headers: dict[str, str] | None = None,
    body: bytes | None = None,
    timeout_s: float = 10.0,
) -> tuple[int, dict[str, str], str]:
    req = urllib.request.Request(url, data=body, headers=headers or {}, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout_s) as resp:
            resp_headers = {k.lower(): v for k, v in resp.headers.items()}
            text = resp.read().decode("utf-8", errors="replace")
            return resp.status, resp_headers, text
    except urllib.error.HTTPError as exc:
        resp_headers = {k.lower(): v for k, v in exc.headers.items()} if exc.headers else {}
        text = exc.read().decode("utf-8", errors="replace") if exc.fp else ""
        return exc.code, resp_headers, text


def login_jwt(auth_url: str, username: str, password: str, timeout_s: float) -> str:
    url = f"{auth_url.rstrip('/')}/api/public/login"
    payload = json.dumps({"username": username, "password": password}).encode("utf-8")
    status, headers, body = http_request(
        "POST",
        url,
        headers={"Content-Type": "application/json"},
        body=payload,
        timeout_s=timeout_s,
    )
    if status != 200:
        raise RuntimeError(f"Falha no login em {url}: HTTP {status}")
    auth_header = headers.get("authorization", "")
    if auth_header.lower().startswith("bearer "):
        token = auth_header[7:].strip()
    else:
        token = auth_header.strip()
    if not token:
        raise RuntimeError(f"Resposta de login em {url} sem cabeçalho Authorization.")
    return token


def ensure_probe_book(
    base_url: str,
    token: str,
    isbn: str,
    timeout_s: float,
    poll_interval_s: float,
) -> str:
    base = base_url.rstrip("/")
    auth = {"Authorization": f"Bearer {token}"}
    status, headers, _ = http_request("GET", f"{base}/api/books/{isbn}", headers=auth, timeout_s=timeout_s)
    if status == 200:
        return strip_etag(headers.get("etag")) or "0"
    if status != 404:
        raise RuntimeError(f"Erro ao consultar ISBN de sonda {isbn}: HTTP {status}")

    a_status, _, a_body = http_request(
        "GET", f"{base}/api/authors?name=Manuel", headers=auth, timeout_s=timeout_s
    )
    if a_status != 200:
        raise RuntimeError(f"Erro ao obter autor de bootstrap: HTTP {a_status}")
    parsed = json.loads(a_body)
    items = parsed if isinstance(parsed, list) else parsed.get("items", [])
    if not items or items[0].get("authorNumber") is None:
        raise RuntimeError("Nenhum autor de bootstrap encontrado em GET /api/authors?name=Manuel.")
    author_number = str(items[0]["authorNumber"])

    # PUT /api/books/{isbn} espera application/x-www-form-urlencoded (sem JSON).
    form = urllib.parse.urlencode(
        {
            "title": "CQRS Lag Probe Book",
            "genre": "Infantil",
            "description": "Livro dedicado para sonda de propagação CQRS (QA-PERF-03).",
            "authors": author_number,
        }
    ).encode("utf-8")
    c_status, c_headers, c_body = http_request(
        "PUT",
        f"{base}/api/books/{isbn}",
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/x-www-form-urlencoded",
        },
        body=form,
        timeout_s=timeout_s,
    )
    if c_status not in (200, 201):
        raise RuntimeError(f"Falha ao criar ISBN de sonda {isbn}: HTTP {c_status} ({c_body[:200]})")

    etag = strip_etag(c_headers.get("etag")) or "0"

    # Aguarda que o livro fique visível no lado query antes de iniciar a medição.
    deadline = time.monotonic() + timeout_s
    while time.monotonic() < deadline:
        g_status, g_headers, _ = http_request(
            "GET", f"{base}/api/books/{isbn}", headers=auth, timeout_s=timeout_s
        )
        if g_status == 200:
            return strip_etag(g_headers.get("etag")) or etag
        time.sleep(poll_interval_s)

    return etag


def measure_propagation(
    base_url: str,
    auth_url: str,
    isbn: str,
    samples: int,
    poll_interval_ms: int,
    timeout_ms: int,
    interval_ms: int,
    max_p95_ms: float,
    output_dir: Path,
    label: str,
    username: str,
    password: str,
) -> dict[str, Any]:
    if not is_valid_isbn13(isbn):
        raise ValueError(f"ISBN-13 inválido: {isbn}")

    base = base_url.rstrip("/")
    poll_s = max(0.005, poll_interval_ms / 1000.0)
    timeout_s = max(0.1, timeout_ms / 1000.0)
    interval_s = max(0.0, interval_ms / 1000.0)
    http_timeout_s = max(5.0, min(30.0, timeout_s))

    token = login_jwt(auth_url, username, password, http_timeout_s)
    current_etag = ensure_probe_book(base, token, isbn, http_timeout_s, poll_s)

    run_id = uuid.uuid4().hex[:8]
    rows: list[dict[str, Any]] = []
    lags_ms: list[float] = []
    timeouts = 0
    errors = 0

    for idx in range(1, samples + 1):
        marker = f"cqrs-lag-probe-{run_id}-{idx}"
        ts_utc = datetime.datetime.now(datetime.timezone.utc).isoformat()
        form = urllib.parse.urlencode({"description": marker}).encode("utf-8")

        p_status, p_headers, _ = http_request(
            "PATCH",
            f"{base}/api/books/{isbn}",
            headers={
                "Authorization": f"Bearer {token}",
                "If-Match": current_etag,
                "Content-Type": "application/x-www-form-urlencoded",
            },
            body=form,
            timeout_s=http_timeout_s,
        )

        if p_status != 200:
            errors += 1
            rows.append(
                {
                    "sample": idx,
                    "timestamp_utc": ts_utc,
                    "marker": marker,
                    "patch_status": p_status,
                    "expected_etag": "",
                    "observed_etag": "",
                    "polls": 0,
                    "lag_ms": "",
                    "outcome": "patch_error",
                }
            )
            if p_status in (409, 412):
                g_status, g_headers, _ = http_request(
                    "GET",
                    f"{base}/api/books/{isbn}",
                    headers={"Authorization": f"Bearer {token}"},
                    timeout_s=http_timeout_s,
                )
                if g_status == 200:
                    current_etag = strip_etag(g_headers.get("etag")) or current_etag
            if idx < samples and interval_s > 0:
                time.sleep(interval_s)
            continue

        expected_etag = strip_etag(p_headers.get("etag"))
        if expected_etag:
            current_etag = expected_etag

        t_start = time.monotonic()
        deadline = t_start + timeout_s
        polls = 0
        observed_etag = ""
        outcome = "timeout"
        lag_ms: float | None = None

        while True:
            polls += 1
            g_status, g_headers, g_body = http_request(
                "GET",
                f"{base}/api/books/{isbn}",
                headers={"Authorization": f"Bearer {token}"},
                timeout_s=min(http_timeout_s, max(0.5, deadline - time.monotonic() + 0.5)),
            )
            if g_status == 200:
                observed_etag = strip_etag(g_headers.get("etag"))
                etag_match = bool(expected_etag) and observed_etag == expected_etag
                marker_match = marker in g_body
                if etag_match or marker_match:
                    lag_ms = (time.monotonic() - t_start) * 1000.0
                    outcome = "ok"
                    break

            if time.monotonic() >= deadline:
                break
            time.sleep(poll_s)

        if outcome == "ok" and lag_ms is not None:
            lags_ms.append(lag_ms)
        else:
            timeouts += 1

        rows.append(
            {
                "sample": idx,
                "timestamp_utc": ts_utc,
                "marker": marker,
                "patch_status": p_status,
                "expected_etag": expected_etag,
                "observed_etag": observed_etag,
                "polls": polls,
                "lag_ms": f"{lag_ms:.2f}" if lag_ms is not None else "",
                "outcome": outcome,
            }
        )

        if idx < samples and interval_s > 0:
            time.sleep(interval_s)

    p50 = percentile(lags_ms, 50)
    p95 = percentile(lags_ms, 95)
    p99 = percentile(lags_ms, 99)
    avg = statistics.mean(lags_ms) if lags_ms else None
    min_ms = min(lags_ms) if lags_ms else None
    max_ms = max(lags_ms) if lags_ms else None
    sla_passed = (
        len(lags_ms) == samples
        and timeouts == 0
        and errors == 0
        and p95 is not None
        and p95 <= max_p95_ms
    )

    summary: dict[str, Any] = {
        "label": label,
        "isbn": isbn,
        "base_url": base,
        "run_id": run_id,
        "samples_requested": samples,
        "samples_ok": len(lags_ms),
        "timeouts": timeouts,
        "errors": errors,
        "poll_interval_ms": poll_interval_ms,
        "timeout_ms": timeout_ms,
        "interval_ms": interval_ms,
        "max_p95_ms": max_p95_ms,
        "lag_min_ms": round(min_ms, 2) if min_ms is not None else None,
        "lag_avg_ms": round(avg, 2) if avg is not None else None,
        "lag_p50_ms": round(p50, 2) if p50 is not None else None,
        "lag_p95_ms": round(p95, 2) if p95 is not None else None,
        "lag_p99_ms": round(p99, 2) if p99 is not None else None,
        "lag_max_ms": round(max_ms, 2) if max_ms is not None else None,
        "sla_passed": sla_passed,
    }

    output_dir.mkdir(parents=True, exist_ok=True)
    csv_path = output_dir / "propagation-lag.csv"
    with csv_path.open("w", encoding="utf-8", newline="") as fh:
        writer = csv.DictWriter(
            fh,
            fieldnames=[
                "sample",
                "timestamp_utc",
                "marker",
                "patch_status",
                "expected_etag",
                "observed_etag",
                "polls",
                "lag_ms",
                "outcome",
            ],
        )
        writer.writeheader()
        writer.writerows(rows)

    json_path = output_dir / "propagation-lag.json"
    json_path.write_text(json.dumps(summary, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    def _fmt(v: float | None) -> str:
        return "n/a" if v is None else f"{v:.2f} ms"

    md_lines = [
        f"# Propagação CQRS (`QA-PERF-03`) — `{label}`",
        "",
        f"- **Alvo:** `{base}` · **ISBN de sonda:** `{isbn}` · **Run ID:** `{run_id}`",
        f"- **Amostras OK:** `{len(lags_ms)}/{samples}` · **Timeouts:** `{timeouts}` · **Erros:** `{errors}`",
        f"- **Critério (`p95 <= {max_p95_ms:.0f} ms`):** `{'PASS' if sla_passed else 'FAIL'}`",
        "",
        "| Métrica | Valor |",
        "|---|---:|",
        f"| Mínimo | {_fmt(min_ms)} |",
        f"| Média | {_fmt(avg)} |",
        f"| p50 | {_fmt(p50)} |",
        f"| p95 | {_fmt(p95)} |",
        f"| p99 | {_fmt(p99)} |",
        f"| Máximo | {_fmt(max_ms)} |",
        "",
    ]
    md_path = output_dir / "propagation-lag.md"
    md_path.write_text("\n".join(md_lines), encoding="utf-8")

    return summary


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Medição do atraso de propagação CQRS (QA-PERF-03).")
    parser.add_argument("--base-url", required=True, help="URL base do gateway/serviço")
    parser.add_argument("--auth-url", default="", help="URL de autenticação (default: --base-url)")
    parser.add_argument("--isbn", default="9789720000026", help="ISBN-13 dedicado à sonda")
    parser.add_argument("--samples", type=int, default=20, help="Número de amostras PATCH->GET")
    parser.add_argument("--poll-interval-ms", type=int, default=25, help="Intervalo entre GETs (ms)")
    parser.add_argument("--timeout-ms", type=int, default=10000, help="Timeout por amostra (ms)")
    parser.add_argument("--interval-ms", type=int, default=200, help="Pausa entre amostras (ms)")
    parser.add_argument("--max-p95-ms", type=float, default=1000.0, help="Limite SLA p95 (ms)")
    parser.add_argument("--output-dir", required=True, help="Diretório para CSV/JSON/MD")
    parser.add_argument("--label", default="nominal", help="Etiqueta do perfil (nominal/peak)")
    parser.add_argument(
        "--fail-on-sla",
        action="store_true",
        help="Terminar com código 1 se p95 exceder --max-p95-ms ou houver timeouts/erros",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    username = os.environ.get("LMS_USERNAME", "")
    password = os.environ.get("LMS_PASSWORD", "")
    if not username or not password:
        print("Erro: LMS_USERNAME e LMS_PASSWORD têm de estar definidos no ambiente.", file=sys.stderr)
        return 2

    auth_url = args.auth_url or args.base_url
    try:
        summary = measure_propagation(
            base_url=args.base_url,
            auth_url=auth_url,
            isbn=args.isbn,
            samples=args.samples,
            poll_interval_ms=args.poll_interval_ms,
            timeout_ms=args.timeout_ms,
            interval_ms=args.interval_ms,
            max_p95_ms=args.max_p95_ms,
            output_dir=Path(args.output_dir),
            label=args.label,
            username=username,
            password=password,
        )
    except Exception as exc:
        print(f"Erro na medição de propagação CQRS: {exc}", file=sys.stderr)
        return 1

    print(
        f"[propagation-lag] label={summary['label']} ok={summary['samples_ok']}/{summary['samples_requested']} "
        f"timeouts={summary['timeouts']} errors={summary['errors']} "
        f"p50={summary['lag_p50_ms']}ms p95={summary['lag_p95_ms']}ms p99={summary['lag_p99_ms']}ms "
        f"sla={'PASS' if summary['sla_passed'] else 'FAIL'}"
    )
    if args.fail_on_sla and not summary["sla_passed"]:
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
