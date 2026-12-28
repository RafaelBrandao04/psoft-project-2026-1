#!/usr/bin/env python3
"""Agregador e gerador de relatórios de campanhas (ISSUE-18 / #47).

Usa apenas a biblioteca padrão de Python 3 (zero dependências externas).
Suporta:
  1) Resumo de uma execução individual (`--run-dir <dir>`):
     Lê `run-meta.json`, `k6-summary.json` (opcional) e `container-metrics.csv` (opcional)
     e gera `summary.json` + `summary.md`.
  2) Comparação/agregação de múltiplas execuções ou repetições (`--compare <dir1> <dir2> ...`):
     Calcula mediana, mínimo, máximo e desvio padrão/IQR entre repetições (ODSOFT 3.4 / ARQSOFT 2.4).
  3) Antes/depois (`--baseline <dirs> --candidate <dirs>`): variação percentual entre as medianas dos dois grupos.

Com `k6-timeseries.csv` (`k6 run --out csv=...`) calcula também a disponibilidade por segundo e, com `events.csv`
(`mark-event.sh`), os tempos de deteção e recuperação (M7).
"""

from __future__ import annotations

import argparse
import csv
import datetime
import json
import math
import statistics
import sys
from collections import defaultdict
from pathlib import Path
from typing import Any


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


def safe_float(val: Any) -> float | None:
    if val is None or val == "":
        return None
    try:
        return float(val)
    except (TypeError, ValueError):
        return None


def fmt(val: float | None, decimals: int = 2, suffix: str = "") -> str:
    if val is None:
        return "n/a"
    return f"{val:.{decimals}f}{suffix}"


def parse_k6_summary(path: Path) -> dict[str, Any] | None:
    if not path.is_file():
        return None
    raw = json.loads(path.read_text(encoding="utf-8"))
    metrics = raw.get("metrics", {})

    # Pedidos da janela de medição (k6-helpers.js: measurementOptions). Sem essa etiqueta, usa o total do ensaio.
    def is_measured(metric_name: str) -> bool:
        m = metrics.get(metric_name + "{phase:measure}")
        return isinstance(m, dict) and bool(m)

    measured_only = is_measured("http_reqs")

    def mval(metric_name: str, key: str) -> float | None:
        if measured_only and is_measured(metric_name):
            metric_name += "{phase:measure}"
        m = metrics.get(metric_name, {})
        # Suporta formato k6 padrão (`values: {...}`) e formato plano (`med`, `p(95)`, ...)
        if isinstance(m, dict) and "values" in m and isinstance(m["values"], dict):
            return safe_float(m["values"].get(key))
        return safe_float(m.get(key)) if isinstance(m, dict) else None

    total_reqs = mval("http_reqs", "count")
    throughput_rps = mval("http_reqs", "rate")
    failed_rate = mval("http_req_failed", "rate")
    if failed_rate is None:
        failed_rate = mval("http_req_failed", "value")
    error_rate_pct = failed_rate * 100.0 if failed_rate is not None else None

    # Contadores discriminados por classe (emitidos por campaigns/common/k6-helpers.js)
    c_2xx = mval("http_status_2xx", "count")
    c_4xx = mval("http_status_4xx", "count")
    c_5xx = mval("http_status_5xx", "count")
    c_transport = mval("http_status_transport", "count")
    # Ausente nas execuções anteriores a este contador: M4u fica por calcular, em vez de repetir a M4
    c_unexpected = mval("http_status_unexpected_4xx", "count")
    has_status_classes = any(v is not None for v in (c_2xx, c_4xx, c_5xx, c_transport))

    if has_status_classes and total_reqs and total_reqs > 0:
        server_or_transport = (c_5xx or 0.0) + (c_transport or 0.0)
        availability_pct = (1.0 - (server_or_transport / total_reqs)) * 100.0
        availability_basis = "5xx+transport"
    else:
        availability_pct = (100.0 - error_rate_pct) if error_rate_pct is not None else None
        availability_basis = "http_req_failed"

    useful_pct = None
    if c_unexpected is not None and total_reqs:
        wrong = (c_5xx or 0.0) + (c_transport or 0.0) + c_unexpected
        useful_pct = (1.0 - wrong / total_reqs) * 100.0

    checks_rate = mval("checks", "rate")
    if checks_rate is None:
        checks_rate = mval("checks", "value")
    checks_pass_pct = checks_rate * 100.0 if checks_rate is not None else None

    return {
        "requests_scope": "phase:measure" if measured_only else "ensaio completo (inclui setup)",
        "total_requests": int(total_reqs) if total_reqs is not None else None,
        "throughput_rps": throughput_rps,
        "latency_avg_ms": mval("http_req_duration", "avg"),
        "latency_p50_ms": mval("http_req_duration", "med"),
        "latency_p90_ms": mval("http_req_duration", "p(90)"),
        "latency_p95_ms": mval("http_req_duration", "p(95)"),
        "latency_p99_ms": mval("http_req_duration", "p(99)"),
        "latency_max_ms": mval("http_req_duration", "max"),
        "error_rate_pct": error_rate_pct,
        "status_2xx": int(c_2xx) if c_2xx is not None else None,
        "status_4xx": int(c_4xx) if c_4xx is not None else None,
        "status_5xx": int(c_5xx) if c_5xx is not None else None,
        "status_transport": int(c_transport) if c_transport is not None else None,
        "status_unexpected_4xx": int(c_unexpected) if c_unexpected is not None else None,
        "observed_availability_pct": availability_pct,
        "useful_availability_pct": useful_pct,
        "availability_basis": availability_basis,
        "checks_pass_pct": checks_pass_pct,
        "dropped_iterations": int(mval("dropped_iterations", "count") or 0),
        "vus_max": int(mval("vus_max", "max") or mval("vus_max", "value") or 0) or None,
    }


def parse_container_metrics(path: Path) -> dict[str, Any] | None:
    if not path.is_file():
        return None

    docker_by_name: dict[str, dict[str, list[float]]] = defaultdict(
        lambda: {"cpu": [], "mem_mib": [], "mem_pct": [], "net_rx": [], "net_tx": []}
    )
    swarm_by_name: dict[str, dict[str, list[int]]] = defaultdict(
        lambda: {"running": [], "desired": []}
    )
    probes_by_name: dict[str, dict[str, Any]] = defaultdict(
        lambda: {"url": "", "codes": [], "latencies": []}
    )
    elapsed_vals: list[float] = []

    with path.open("r", encoding="utf-8", newline="") as fh:
        reader = csv.DictReader(fh)
        for row in reader:
            el = safe_float(row.get("elapsed_s"))
            if el is not None:
                elapsed_vals.append(el)
            source = (row.get("source") or "").strip()
            name = (row.get("service_or_container") or "unknown").strip()

            if source == "docker_stats":
                cpu = safe_float(row.get("cpu_pct"))
                mem = safe_float(row.get("mem_used_mib"))
                mpct = safe_float(row.get("mem_pct"))
                nrx = safe_float(row.get("net_rx_mb"))
                ntx = safe_float(row.get("net_tx_mb"))
                if cpu is not None:
                    docker_by_name[name]["cpu"].append(cpu)
                if mem is not None:
                    docker_by_name[name]["mem_mib"].append(mem)
                if mpct is not None:
                    docker_by_name[name]["mem_pct"].append(mpct)
                if nrx is not None:
                    docker_by_name[name]["net_rx"].append(nrx)
                if ntx is not None:
                    docker_by_name[name]["net_tx"].append(ntx)

            elif source == "swarm_service":
                rr = safe_float(row.get("replicas_running"))
                rd = safe_float(row.get("replicas_desired"))
                if rr is not None:
                    swarm_by_name[name]["running"].append(int(rr))
                if rd is not None:
                    swarm_by_name[name]["desired"].append(int(rd))

            elif source == "http_probe":
                probes_by_name[name]["url"] = (row.get("probe_url") or "").strip()
                code = safe_float(row.get("probe_http_code"))
                lat = safe_float(row.get("probe_latency_ms"))
                if code is not None:
                    probes_by_name[name]["codes"].append(int(code))
                if lat is not None:
                    probes_by_name[name]["latencies"].append(lat)

    containers_summary = {}
    for name, data in sorted(docker_by_name.items()):
        cpus = data["cpu"]
        mems = data["mem_mib"]
        containers_summary[name] = {
            "samples": max(len(cpus), len(mems)),
            "cpu_avg_pct": statistics.fmean(cpus) if cpus else None,
            "cpu_p95_pct": percentile(cpus, 95),
            "cpu_max_pct": max(cpus) if cpus else None,
            "mem_avg_mib": statistics.fmean(mems) if mems else None,
            "mem_max_mib": max(mems) if mems else None,
            "net_rx_max_mb": max(data["net_rx"]) if data["net_rx"] else None,
            "net_tx_max_mb": max(data["net_tx"]) if data["net_tx"] else None,
        }

    swarm_summary = {}
    for name, data in sorted(swarm_by_name.items()):
        r_run = data["running"]
        r_des = data["desired"]
        swarm_summary[name] = {
            "samples": max(len(r_run), len(r_des)),
            "replicas_running_min": min(r_run) if r_run else None,
            "replicas_running_max": max(r_run) if r_run else None,
            "replicas_desired_min": min(r_des) if r_des else None,
            "replicas_desired_max": max(r_des) if r_des else None,
        }

    probes_summary = {}
    for name, data in sorted(probes_by_name.items()):
        codes = data["codes"]
        lats = data["latencies"]
        ok_count = sum(1 for c in codes if 200 <= c < 300)
        probes_summary[name] = {
            "url": data["url"],
            "samples": len(codes),
            "ok_2xx": ok_count,
            "availability_pct": (ok_count / len(codes) * 100.0) if codes else None,
            "latency_avg_ms": statistics.fmean(lats) if lats else None,
            "latency_p95_ms": percentile(lats, 95),
        }

    return {
        "duration_observed_s": (max(elapsed_vals) - min(elapsed_vals)) if len(elapsed_vals) >= 2 else 0.0,
        "containers": containers_summary,
        "swarm_services": swarm_summary,
        "http_probes": probes_summary,
    }


def parse_instant(text: str | None) -> float | None:
    """Converte ISO 8601 ou segundos Unix em segundos Unix."""
    if not text:
        return None
    number = safe_float(text)
    if number is not None:
        return number
    try:
        return datetime.datetime.fromisoformat(text.strip().replace("Z", "+00:00")).timestamp()
    except ValueError:
        return None


def parse_k6_timeseries(path: Path) -> list[tuple[int, bool]] | None:
    """Lista (segundo, disponível) da janela de medição. Disponível = pelo menos um 2xx e nenhum 5xx/transporte (M4)."""
    if not path.is_file():
        return None
    ok: dict[int, int] = defaultdict(int)
    failed: dict[int, int] = defaultdict(int)
    with path.open("r", encoding="utf-8", newline="") as fh:
        for row in csv.DictReader(fh):
            if row.get("metric_name") != "http_reqs" or "phase=setup" in (row.get("extra_tags") or ""):
                continue
            instant = parse_instant(row.get("timestamp"))
            if instant is None:
                continue
            status = int(safe_float(row.get("status")) or 0)
            if 200 <= status < 300:
                ok[int(instant)] += 1
            elif status == 0 or status >= 500:
                failed[int(instant)] += 1
    seconds = set(ok) | set(failed)
    if not seconds:
        return None
    return [(s, ok[s] > 0 and failed[s] == 0) for s in range(min(seconds), max(seconds) + 1)]


def summarize_seconds(seconds: list[tuple[int, bool]]) -> dict[str, Any]:
    longest = current = 0
    for _, available in seconds:
        current = 0 if available else current + 1
        longest = max(longest, current)
    up = sum(1 for _, available in seconds if available)
    return {
        "seconds": len(seconds),
        "seconds_available": up,
        "availability_pct": up / len(seconds) * 100.0,
        "longest_outage_s": longest,
    }


def parse_events(path: Path) -> list[dict[str, Any]]:
    if not path.is_file():
        return []
    with path.open("r", encoding="utf-8", newline="") as fh:
        rows = [{"instant": parse_instant(r.get("timestamp_utc")), "event": (r.get("event") or "").strip(),
                 "detail": r.get("detail") or "", "timestamp_utc": r.get("timestamp_utc")}
                for r in csv.DictReader(fh)]
    return sorted((r for r in rows if r["instant"] is not None), key=lambda r: r["instant"])


def read_probe_samples(path: Path) -> dict[str, list[tuple[float, bool]]]:
    if not path.is_file():
        return {}
    samples: dict[str, list[tuple[float, bool]]] = defaultdict(list)
    with path.open("r", encoding="utf-8", newline="") as fh:
        for row in csv.DictReader(fh):
            instant = parse_instant(row.get("timestamp_utc"))
            if row.get("source") == "http_probe" and instant is not None:
                name = (row.get("service_or_container") or "probe").strip()
                code = safe_float(row.get("probe_http_code")) or 0
                samples[f"probe:{name}"].append((instant, 200 <= code < 300))
    return dict(samples)


def compute_recovery(events: list[dict[str, Any]], probes: dict[str, list[tuple[float, bool]]],
                     seconds: list[tuple[int, bool]] | None) -> dict[str, Any] | None:
    """TTD e TTR desde a primeira fault_injected. Instantes marcados têm prioridade sobre os deduzidos.

    A recuperação deduzida é avaliada por fonte (cada probe HTTP e a série k6): um probe que nunca falhou não pode
    mascarar outro que continua em baixo, e todas as fontes que falharam têm de voltar a responder bem.
    """
    injected = next((e["instant"] for e in events if e["event"] == "fault_injected"), None)
    if injected is None:
        return None

    def marked(name: str) -> float | None:
        return next((e["instant"] for e in events if e["event"] == name and e["instant"] >= injected), None)

    sources: dict[str, list[tuple[float, bool]]] = {
        name: sorted(s for s in series if s[0] >= injected) for name, series in probes.items()
    }
    if seconds:
        # O segundo que contém a injeção conta como posterior a ela
        sources["k6"] = sorted((max(float(s), injected), up) for s, up in seconds if s + 1 > injected)

    first_failures: list[float] = []
    source_recoveries: list[float | None] = []
    for series in sources.values():
        fails = [t for t, up in series if not up]
        if not fails:
            continue
        first_failures.append(fails[0])
        source_recoveries.append(next((t for t, up in series if up and t > fails[-1]), None))

    detected, detected_by = marked("fault_detected"), "events.csv"
    if detected is None:
        detected, detected_by = (min(first_failures) if first_failures else None), "primeira falha observada"
    recovered, recovered_by = marked("recovered"), "events.csv"
    if recovered is None and first_failures:
        if all(t is not None for t in source_recoveries):
            recovered = max(t for t in source_recoveries if t is not None)
            recovered_by = "primeira amostra boa de cada fonte depois da última falha"
    return {
        "ttd_s": None if detected is None else detected - injected,
        "ttd_basis": detected_by if detected is not None else "sem falha observada",
        "ttr_s": None if recovered is None else recovered - injected,
        "ttr_basis": recovered_by if recovered is not None
        else ("não recuperou durante o ensaio" if first_failures else "sem falha observada"),
    }


def render_single_markdown(summary: dict[str, Any]) -> str:
    meta = summary.get("meta") or {}
    k6 = summary.get("k6")
    tel = summary.get("telemetry")

    lines = [
        f"# Resumo de Execução — `{meta.get('run_id', 'sem-id')}`",
        "",
        "## Metadados",
        "",
        "| Campo | Valor |",
        "|---|---|",
        f"| Campanha / Cenário | `{meta.get('campaign', 'n/a')}` / `{meta.get('scenario', 'n/a')}` (rep. `{meta.get('repetition', 'n/a')}`) |",
        f"| Ambiente / Orquestrador | `{meta.get('environment', 'n/a')}` / `{meta.get('orchestrator', 'n/a')}` |",
        f"| Timestamp UTC | `{meta.get('timestamp_utc', 'n/a')}` |",
        f"| Commit / Branch | `{(meta.get('git') or {}).get('commit', 'n/a')[:12]}` (`{(meta.get('git') or {}).get('branch', 'n/a')}`, dirty=`{(meta.get('git') or {}).get('dirty', 'n/a')}`) |",
        f"| Protocolo / Autor | `{meta.get('protocol_version', 'n/a')}` / `{meta.get('author', 'n/a')}` |",
        f"| Host | `{(meta.get('host') or {}).get('os', 'n/a')}`, `{(meta.get('host') or {}).get('cpu_cores', 'n/a')}` CPUs, `{(meta.get('host') or {}).get('ram_mb', 'n/a')}` MB RAM |",
        "",
    ]

    if k6:
        lines += [
            "## Métricas HTTP (k6)",
            "",
            "| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |",
            "|---:|---:|---:|---:|---:|---:|---:|---:|---:|",
            f"| {k6['total_requests'] if k6['total_requests'] is not None else 'n/a'} "
            f"| {fmt(k6['throughput_rps'])} "
            f"| {fmt(k6['latency_p50_ms'])} "
            f"| {fmt(k6['latency_p95_ms'])} "
            f"| {fmt(k6['latency_p99_ms'])} "
            f"| {fmt(k6['latency_max_ms'])} "
            f"| {fmt(k6['error_rate_pct'], 3)} "
            f"| {fmt(k6['observed_availability_pct'], 3)} "
            f"| {fmt(k6['checks_pass_pct'], 2)} |",
            "",
        ]
        if any(k6.get(k) is not None for k in ("status_2xx", "status_4xx", "status_5xx", "status_transport")):
            lines += [
                f"*Discriminação de respostas (base de disponibilidade: `{k6['availability_basis']}`):* "
                f"`2xx={k6['status_2xx'] or 0}`, `4xx={k6['status_4xx'] or 0}`, "
                f"`5xx={k6['status_5xx'] or 0}`, `transporte/timeout={k6['status_transport'] or 0}`.",
                "",
            ]
        if k6.get("useful_availability_pct") is not None:
            lines += [
                f"*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* "
                f"{fmt(k6['useful_availability_pct'], 3)} % (`4xx inesperados={k6['status_unexpected_4xx']}`).",
                "",
            ]
        elif k6.get("status_4xx"):
            lines += [
                f"> **Aviso:** houve {k6['status_4xx']} respostas `4xx` e esta execução não distingue as inesperadas. "
                "A disponibilidade (M4) não as conta como falha.",
                "",
            ]

    if k6:
        lines += [f"*Âmbito dos pedidos:* {k6['requests_scope']}.", ""]
        if k6["dropped_iterations"]:
            lines += [f"> **Aviso:** o k6 não conseguiu lançar {k6['dropped_iterations']} pedidos previstos (VUs esgotados). "
                      "A carga aplicada foi menor do que a pretendida.", ""]

    per_second = summary.get("availability_per_second")
    if per_second:
        lines += [
            "## Disponibilidade por segundo (`k6-timeseries.csv`)",
            "",
            "| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |",
            "|---:|---:|---:|---:|",
            f"| {per_second['seconds']} | {per_second['seconds_available']} "
            f"| {fmt(per_second['availability_pct'], 3)} | {per_second['longest_outage_s']} |",
            "",
        ]

    recovery = summary.get("recovery")
    if recovery:
        lines += [
            "## Deteção e recuperação (M7)",
            "",
            "| Tempo | Valor (s) | Origem do instante |",
            "|---|---:|---|",
            f"| TTD | {fmt(recovery['ttd_s'], 1)} | {recovery['ttd_basis']} |",
            f"| TTR | {fmt(recovery['ttr_s'], 1)} | {recovery['ttr_basis']} |",
            "",
        ]
    if summary.get("events"):
        lines += ["| Instante (UTC) | Evento | Detalhe |", "|---|---|---|"]
        lines += [f"| `{e['timestamp_utc']}` | `{e['event']}` | {e['detail']} |" for e in summary["events"]]
        lines.append("")

    if tel and tel.get("containers"):
        lines += [
            "## Recursos de Contentores (`docker stats`)",
            "",
            "| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |",
            "|---|---:|---:|---:|---:|---:|---:|",
        ]
        for name, c in tel["containers"].items():
            lines.append(
                f"| `{name}` | {c['samples']} | {fmt(c['cpu_avg_pct'])} | {fmt(c['cpu_p95_pct'])} "
                f"| {fmt(c['cpu_max_pct'])} | {fmt(c['mem_avg_mib'])} | {fmt(c['mem_max_mib'])} |"
            )
        lines.append("")

    if tel and tel.get("swarm_services"):
        lines += [
            "## Réplicas Docker Swarm",
            "",
            "| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |",
            "|---|---:|---:|---:|",
        ]
        for name, s in tel["swarm_services"].items():
            lines.append(
                f"| `{name}` | {s['samples']} | {s['replicas_running_min']}–{s['replicas_running_max']} "
                f"| {s['replicas_desired_min']}–{s['replicas_desired_max']} |"
            )
        lines.append("")

    if tel and tel.get("http_probes"):
        lines += [
            "## Probes HTTP (`/actuator/health`)",
            "",
            "| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |",
            "|---|---|---:|---:|---:|---:|---:|",
        ]
        for name, p in tel["http_probes"].items():
            lines.append(
                f"| `{name}` | `{p['url']}` | {p['samples']} | {p['ok_2xx']} "
                f"| {fmt(p['availability_pct'])} | {fmt(p['latency_avg_ms'])} | {fmt(p['latency_p95_ms'])} |"
            )
        lines.append("")

    return "\n".join(lines)


def summarize_single(run_dir: Path, meta_file: Path | None, k6_file: Path | None, metrics_file: Path | None) -> dict[str, Any]:
    meta_path = meta_file or (run_dir / "run-meta.json")
    k6_path = k6_file or (run_dir / "k6-summary.json")
    metrics_path = metrics_file or (run_dir / "container-metrics.csv")

    meta = json.loads(meta_path.read_text(encoding="utf-8")) if meta_path.is_file() else {}
    k6 = parse_k6_summary(k6_path)
    telemetry = parse_container_metrics(metrics_path)
    seconds = parse_k6_timeseries(run_dir / "k6-timeseries.csv")
    events = parse_events(run_dir / "events.csv")

    return {
        "meta": meta,
        "k6": k6,
        "availability_per_second": summarize_seconds(seconds) if seconds else None,
        "recovery": compute_recovery(events, read_probe_samples(metrics_path), seconds),
        "events": events,
        "telemetry": telemetry,
    }


def group_warnings(runs: list[dict[str, Any]], label: str) -> list[str]:
    """Só são repetições execuções com o mesmo cenário, ambiente e commit, e com o repositório limpo."""
    found = []
    checks = [
        ("cenário", lambda m: m.get("scenario")),
        ("ambiente", lambda m: m.get("environment")),
        ("commit", lambda m: (m.get("git") or {}).get("commit")),
    ]
    for name, getter in checks:
        values = sorted({str(getter(r.get("meta") or {})) for r in runs})
        if len(values) > 1:
            found.append(f"{label}: mistura mais de um {name} ({', '.join(v[:40] for v in values)}); não são repetições.")
    if any((r.get("meta") or {}).get("git", {}).get("dirty") for r in runs):
        found.append(f"{label}: há execuções com alterações por commitar (dirty), que não se conseguem repetir.")
    if len(runs) < 3:
        found.append(f"{label}: n = {len(runs)}. As campanhas de carga pedem n = 3.")
    if any(not r.get("k6") for r in runs):
        found.append(f"{label}: há execuções sem k6-summary.json, que ficam fora das estatísticas.")
    return found


def render_warnings(warnings: list[str]) -> list[str]:
    return ["> **Avisos**", ">"] + [f"> - {w}" for w in warnings] + [""] if warnings else []


def summarize_before_after(baseline: list[Path], candidate: list[Path]) -> tuple[dict[str, Any], str]:
    before, _ = summarize_comparison(baseline)
    after, _ = summarize_comparison(candidate)
    higher_is_better = {"throughput_rps", "observed_availability_pct", "useful_availability_pct"}
    warnings = group_warnings(before["runs"], "Baseline") + group_warnings(after["runs"], "Candidato")
    rows = {}
    lines = []
    for key, label in METRIC_KEYS:
        b, c = before["aggregates"].get(key), after["aggregates"].get(key)
        if not b or not c:
            continue
        change = (c["median"] - b["median"]) / b["median"] * 100.0 if b["median"] else None
        # Sem sobreposição entre os intervalos observados, a diferença não se explica só pela variação entre repetições
        overlap = b["min"] <= c["max"] and c["min"] <= b["max"]
        if c["median"] == b["median"]:
            verdict = "igual"
        else:
            better = (c["median"] > b["median"]) == (key in higher_is_better)
            verdict = ("melhor" if better else "pior") + (" (intervalos sobrepostos)" if overlap else "")
        rows[key] = {"baseline_median": b["median"], "candidate_median": c["median"], "change_pct": change,
                     "ranges_overlap": overlap, "verdict": verdict}
        sign = "+" if change is not None and change > 0 else ""
        lines.append(
            f"| {label} | {fmt(b['median'])} ({fmt(b['min'])}–{fmt(b['max'])}) "
            f"| {fmt(c['median'])} ({fmt(c['min'])}–{fmt(c['max'])}) "
            f"| {sign}{fmt(change, 1, ' %')} | {verdict} |")
    header = [
        f"# Antes / depois (`n = {len(baseline)}` vs. `n = {len(candidate)}`)", "",
        *render_warnings(warnings),
        "| Métrica | Baseline: mediana (mín–máx) | Candidato: mediana (mín–máx) | Variação | Leitura |",
        "|---|---:|---:|---:|---|",
    ]
    footer = ["", f"Baseline: {', '.join(f'`{i}`' for i in before['run_ids'])}  ",
              f"Candidato: {', '.join(f'`{i}`' for i in after['run_ids'])}", ""]
    report = {"warnings": warnings, "metrics": rows, "baseline": before, "candidate": after}
    return report, "\n".join(header + lines + footer)


METRIC_KEYS = [
    ("throughput_rps", "Débito (req/s)"),
    ("latency_p50_ms", "Latência p50 (ms)"),
    ("latency_p95_ms", "Latência p95 (ms)"),
    ("latency_p99_ms", "Latência p99 (ms)"),
    ("error_rate_pct", "Taxa de Erro (%)"),
    ("observed_availability_pct", "Disponibilidade (%)"),
    ("useful_availability_pct", "Disponibilidade útil M4u (%)"),
]


def summarize_comparison(run_dirs: list[Path]) -> tuple[dict[str, Any], str]:
    runs = [summarize_single(d, None, None, None) for d in run_dirs]
    metric_keys = METRIC_KEYS
    warnings = group_warnings(runs, "Repetições")

    aggregates: dict[str, Any] = {}
    for key, _ in metric_keys:
        vals = [r["k6"][key] for r in runs if r.get("k6") and r["k6"].get(key) is not None]
        if vals:
            q25 = percentile(vals, 25)
            q75 = percentile(vals, 75)
            aggregates[key] = {
                "n": len(vals),
                "median": statistics.median(vals),
                "mean": statistics.fmean(vals),
                "min": min(vals),
                "max": max(vals),
                "stdev": statistics.stdev(vals) if len(vals) >= 2 else 0.0,
                "iqr": (q75 - q25) if (q25 is not None and q75 is not None) else 0.0,
            }
        else:
            aggregates[key] = None

    report = {
        "runs_count": len(runs),
        "warnings": warnings,
        "run_ids": [(r.get("meta") or {}).get("run_id", str(d)) for r, d in zip(runs, run_dirs)],
        "aggregates": aggregates,
        "runs": runs,
    }

    lines = [
        f"# Comparação / Agregação de Repetições (`n = {len(runs)}`)",
        "",
        *render_warnings(warnings),
        "## Estatísticas Agregadas (Mediana, Dispersão e Limites)",
        "",
        "| Métrica | n | Mediana | Média | Mín | Máx | Desvio Padrão | IQR |",
        "|---|---:|---:|---:|---:|---:|---:|---:|",
    ]
    for key, label in metric_keys:
        agg = aggregates.get(key)
        if agg:
            lines.append(
                f"| {label} | {agg['n']} | {fmt(agg['median'])} | {fmt(agg['mean'])} "
                f"| {fmt(agg['min'])} | {fmt(agg['max'])} | {fmt(agg['stdev'])} | {fmt(agg['iqr'])} |"
            )
    lines += [
        "",
        "## Execuções Incluídas",
        "",
        "| Run ID | Cenário | Ambiente | Débito (req/s) | p95 (ms) | p99 (ms) | Erro (%) |",
        "|---|---|---|---:|---:|---:|---:|",
    ]
    for r, d in zip(runs, run_dirs):
        m = r.get("meta") or {}
        k = r.get("k6") or {}
        lines.append(
            f"| `{m.get('run_id', d.name)}` | `{m.get('scenario', 'n/a')}` | `{m.get('environment', 'n/a')}` "
            f"| {fmt(k.get('throughput_rps'))} | {fmt(k.get('latency_p95_ms'))} "
            f"| {fmt(k.get('latency_p99_ms'))} | {fmt(k.get('error_rate_pct'), 3)} |"
        )
    lines.append("")

    return report, "\n".join(lines)


def main() -> int:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="Sumariza resultados de campanhas ODSOFT/ARQSOFT (ISSUE-18).")
    parser.add_argument("--run-dir", type=Path, help="Diretório de uma execução contendo run-meta.json, k6-summary.json e container-metrics.csv")
    parser.add_argument("--meta", type=Path, help="Caminho explícito para run-meta.json")
    parser.add_argument("--k6", type=Path, help="Caminho explícito para k6-summary.json")
    parser.add_argument("--metrics", type=Path, help="Caminho explícito para container-metrics.csv")
    parser.add_argument("--compare", type=Path, nargs="+", help="Lista de diretórios de execução para agregar/comparar (n repetições)")
    parser.add_argument("--baseline", type=Path, nargs="+", help="Execuções de referência (ex.: P1, 2 réplicas)")
    parser.add_argument("--candidate", type=Path, nargs="+", help="Execuções a comparar com --baseline (ex.: P2, 4 réplicas)")
    parser.add_argument("--out-md", type=Path, help="Ficheiro Markdown de saída")
    parser.add_argument("--out-json", type=Path, help="Ficheiro JSON de saída")
    args = parser.parse_args()

    if bool(args.baseline) != bool(args.candidate):
        parser.error("--baseline e --candidate têm de ser usados em conjunto")
    for run_dir in (args.compare or []) + (args.baseline or []) + (args.candidate or []):
        if not run_dir.is_dir():
            parser.error(f"a pasta '{run_dir}' não existe")

    if args.baseline:
        report, md = summarize_before_after(args.baseline, args.candidate)
        out_json = args.out_json or Path("before-after.json")
        out_md = args.out_md or Path("before-after.md")
    elif args.compare:
        report, md = summarize_comparison(args.compare)
        out_json = args.out_json or Path("comparison-summary.json")
        out_md = args.out_md or Path("comparison-summary.md")
    else:
        run_dir = args.run_dir or Path(".")
        report = summarize_single(run_dir, args.meta, args.k6, args.metrics)
        md = render_single_markdown(report)
        out_json = args.out_json or (run_dir / "summary.json")
        out_md = args.out_md or (run_dir / "summary.md")

    out_json.parent.mkdir(parents=True, exist_ok=True)
    out_md.parent.mkdir(parents=True, exist_ok=True)
    out_json.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    out_md.write_text(md, encoding="utf-8")
    print(f"[summarize-run] Gerados: {out_md} e {out_json}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
