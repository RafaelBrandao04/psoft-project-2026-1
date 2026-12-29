#!/usr/bin/env python3
"""Redige JWTs e gera resumo de latência por operação a partir de k6-summary.json (ISSUE-25 / #54).

Usa apenas a biblioteca padrão de Python 3 (zero dependências externas).
- Redação cross-platform (Linux / macOS / Windows Git Bash) de JWTs exportados em `setup_data`.
- Extração das métricas por operação (`op_get_book_ms`, `op_search_books_ms`, `op_get_author_ms`,
  `op_login_ms`, `op_write_book_ms`) para `operations-summary.json` e `operations-summary.md`.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Any

JWT_RE = re.compile(r"eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+")

OPERATION_METRICS: list[tuple[str, str]] = [
    ("op_get_book_ms", "GET /api/books/{isbn}"),
    ("op_search_books_ms", "POST /api/books/search"),
    ("op_get_author_ms", "GET /api/authors?name=..."),
    ("op_login_ms", "POST /api/public/login"),
    ("op_write_book_ms", "PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)"),
]


def redact_k6_summary_tokens(summary_path: Path) -> int:
    """Substitui qualquer JWT presente em `k6-summary.json` por `[redacted]`.

    Devolve o número de tokens substituídos. Se o ficheiro não existir, devolve 0.
    """
    if not summary_path.is_file():
        return 0
    raw = summary_path.read_text(encoding="utf-8")
    redacted, count = JWT_RE.subn("[redacted]", raw)
    if count > 0:
        summary_path.write_text(redacted, encoding="utf-8")
    return count


def _metric_values(metrics: dict[str, Any], name: str) -> dict[str, float | None] | None:
    entry = metrics.get(name)
    if not isinstance(entry, dict):
        return None
    source = entry.get("values") if isinstance(entry.get("values"), dict) else entry
    if not isinstance(source, dict):
        return None

    def _get(key: str) -> float | None:
        val = source.get(key)
        if isinstance(val, (int, float)):
            return round(float(val), 2)
        return None

    return {
        "avg_ms": _get("avg"),
        "min_ms": _get("min"),
        "p50_ms": _get("med"),
        "p90_ms": _get("p(90)"),
        "p95_ms": _get("p(95)"),
        "p99_ms": _get("p(99)"),
        "max_ms": _get("max"),
    }


def _fmt(val: float | None) -> str:
    return "n/a" if val is None else f"{val:.2f}"


def summarize_operations(run_dir: Path) -> dict[str, Any]:
    summary_path = run_dir / "k6-summary.json"
    if not summary_path.is_file():
        raise FileNotFoundError(f"Ficheiro não encontrado: {summary_path}")

    redacted_count = redact_k6_summary_tokens(summary_path)
    raw = json.loads(summary_path.read_text(encoding="utf-8"))
    metrics = raw.get("metrics", {}) if isinstance(raw, dict) else {}

    operations: list[dict[str, Any]] = []
    for metric_name, label in OPERATION_METRICS:
        vals = _metric_values(metrics, metric_name)
        if vals is not None:
            operations.append({"metric": metric_name, "operation": label, **vals})

    payload: dict[str, Any] = {
        "run_dir": run_dir.name,
        "jwt_tokens_redacted": redacted_count,
        "operations": operations,
    }

    (run_dir / "operations-summary.json").write_text(
        json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
    )

    lines = [
        f"# Latência por Operação — `{run_dir.name}`",
        "",
        "| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |",
        "|---|---|---:|---:|---:|---:|---:|---:|---:|",
    ]
    if operations:
        for op in operations:
            lines.append(
                f"| `{op['operation']}` | `{op['metric']}` | {_fmt(op['avg_ms'])} | {_fmt(op['min_ms'])} | "
                f"{_fmt(op['p50_ms'])} | {_fmt(op['p90_ms'])} | {_fmt(op['p95_ms'])} | {_fmt(op['p99_ms'])} | {_fmt(op['max_ms'])} |"
            )
    else:
        lines.append("| *(sem métricas `op_*` em `k6-summary.json`)* | — | n/a | n/a | n/a | n/a | n/a | n/a | n/a |")
    lines.append("")

    (run_dir / "operations-summary.md").write_text("\n".join(lines), encoding="utf-8")
    return payload


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Redige JWTs e gera operations-summary.{json,md} a partir de k6-summary.json."
    )
    parser.add_argument("--run-dir", required=True, help="Diretório da execução com k6-summary.json")
    parser.add_argument(
        "--redact-only",
        action="store_true",
        help="Apenas redige JWTs em k6-summary.json sem gerar operations-summary.*",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    run_dir = Path(args.run_dir)
    if args.redact_only:
        redact_k6_summary_tokens(run_dir / "k6-summary.json")
        return 0
    try:
        payload = summarize_operations(run_dir)
    except Exception as exc:
        print(f"Erro ao extrair resumo por operação: {exc}", file=sys.stderr)
        return 1
    print(
        f"[operations-summary] ops={len(payload['operations'])} "
        f"jwt_redacted={payload['jwt_tokens_redacted']} dir={run_dir}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
