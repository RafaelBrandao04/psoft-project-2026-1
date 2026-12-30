#!/usr/bin/env python3
"""Análise da campanha C-ELAST / EXP-ELAST-01 (ISSUE-26 / #55). Só biblioteca padrão.

  analyze_elasticity.py run <pasta-da-execução>        timeline.csv + elasticity.{json,md}
  analyze_elasticity.py campaign <pasta-da-campanha>   campaign-summary.{json,md} + timeline-<modo>.svg

Tempos (M8 do protocolo):
  T_scale_up    da ultrapassagem do limiar de CPU da política até todas as réplicas novas estarem saudáveis
  T_scale_down  da descida da procura até os contentores a mais terem desaparecido (é aí que se liberta a memória)
O limiar é procurado nas amostras em bruto, sem a janela nem a confirmação do autoscale-loop.sh: assim o atraso
introduzido por eles faz parte do tempo medido, em vez de ficar escondido na definição.
"""

from __future__ import annotations

import argparse
import csv
import gzip
import json
import re
import statistics
import sys
from collections import defaultdict
from datetime import datetime
from pathlib import Path
from typing import Any, Iterable

BIN_S = 5
DEFAULT_POLICY = Path(__file__).resolve().parents[2] / "infra" / "scaling" / "policy.json"
OPERATIONS = ("get_book", "search_books", "get_author", "login", "write_book")


# ---------------------------------------------------------------- leitura

def instant(text: str) -> float:
    return datetime.fromisoformat(text.replace("Z", "+00:00")).timestamp()


def percentile(values: Iterable[float], pct: float) -> float | None:
    ordered = sorted(values)
    if not ordered:
        return None
    pos = (len(ordered) - 1) * pct / 100.0
    low = int(pos)
    high = min(low + 1, len(ordered) - 1)
    return ordered[low] + (ordered[high] - ordered[low]) * (pos - low)


def mean(values: Iterable[float]) -> float | None:
    items = list(values)
    return statistics.fmean(items) if items else None


def service_of(name: str) -> str:
    """lms-staging_authnusers.2.abc -> authnusers"""
    return name.split("_", 1)[-1].split(".", 1)[0]


def read_requests(path: Path) -> tuple[list[dict[str, Any]], list[tuple[float, int]]]:
    """Pedidos da medição (instante, ms, estado, operação) e pedidos que o k6 não conseguiu lançar."""
    requests, dropped = [], []
    compressed = path.with_name(path.name + ".gz")
    with path.open(encoding="utf-8", newline="") if path.is_file() \
            else gzip.open(compressed, "rt", encoding="utf-8", newline="") as fh:
        for row in csv.DictReader(fh):
            if row["metric_name"] == "dropped_iterations":
                dropped.append((float(row["timestamp"]), int(float(row["metric_value"]))))
            elif row["metric_name"] == "http_req_duration":
                tags = dict(t.split("=", 1) for t in row["extra_tags"].split("&") if "=" in t)
                if tags.get("phase") == "measure":
                    requests.append({"t": float(row["timestamp"]), "ms": float(row["metric_value"]),
                                     "status": int(row["status"] or 0), "op": tags.get("op", "")})
    return requests, dropped


def read_samples(path: Path) -> tuple[list[dict[str, Any]], dict[str, list[tuple[float, int, int]]]]:
    """Amostras do docker stats [{t, services: {nome: [(cpu, mem)]}}] e réplicas {nome: [(t, saudáveis, pedidas)]}."""
    stats: dict[float, dict[str, list[tuple[float, float]]]] = defaultdict(lambda: defaultdict(list))
    replicas: dict[str, list[tuple[float, int, int]]] = defaultdict(list)
    with path.open(encoding="utf-8", newline="") as fh:
        for row in csv.DictReader(fh):
            if row["source"] == "docker_stats" and row["cpu_pct"] and row["mem_used_mib"]:
                stats[instant(row["timestamp_utc"])][service_of(row["service_or_container"])].append(
                    (float(row["cpu_pct"]), float(row["mem_used_mib"])))
            elif row["source"] == "swarm_service" and row["replicas_desired"]:
                replicas[service_of(row["service_or_container"])].append(
                    (instant(row["timestamp_utc"]), int(row["replicas_running"]), int(row["replicas_desired"])))
    return [{"t": t, "services": dict(s)} for t, s in sorted(stats.items())], dict(replicas)


def read_host_cpu(path: Path) -> list[tuple[float, float]]:
    if not path.is_file():
        return []
    with path.open(encoding="utf-8", newline="") as fh:
        return [(instant(r["timestamp_utc"]), float(r["host_cpu_pct"])) for r in csv.DictReader(fh)]


def parse_stages(text: str) -> list[tuple[int, int]]:
    match = re.search(r"stages=([0-9:,]+)", text)
    if not match:
        raise SystemExit("Erro: run-meta.json sem 'stages=' nas notas; a execução não é do run-elasticity.sh.")
    return [(int(s), int(r)) for s, r in (part.split(":") for part in match.group(1).split(","))]


# ---------------------------------------------------------------- análise de uma execução

def scale_changes(series: list[tuple[float, int, int]]) -> list[tuple[float, int, int]]:
    """(instante, de, para) de cada mudança do número de réplicas pedidas."""
    return [(b[0], a[2], b[2]) for a, b in zip(series, series[1:]) if a[2] != b[2]]


def window_summary(start: float, end: float, requests, dropped, stats, host) -> dict[str, Any]:
    chosen = [r for r in requests if start <= r["t"] < end]
    latencies = [r["ms"] for r in chosen]
    failed = sum(1 for r in chosen if not 200 <= r["status"] < 300)
    samples = [s for s in stats if start <= s["t"] < end]
    return {
        "seconds": end - start,
        "requests": len(chosen),
        "throughput_rps": len(chosen) / (end - start),
        "p50_ms": percentile(latencies, 50),
        "p95_ms": percentile(latencies, 95),
        "p99_ms": percentile(latencies, 99),
        "errors": failed,
        "error_pct": 100.0 * failed / len(chosen) if chosen else None,
        "dropped": sum(n for t, n in dropped if start <= t < end),
        "p95_ms_by_operation": {op: percentile([r["ms"] for r in chosen if r["op"] == op], 95) for op in OPERATIONS},
        "host_cpu_pct": mean(v for t, v in host if start <= t < end),
        "stack_mem_mib": mean(sum(m for c in s["services"].values() for _, m in c) for s in samples),
        "stack_cpu_pct": mean(sum(cpu for c in s["services"].values() for cpu, _ in c) for s in samples),
    }


def analyze_run(run_dir: Path, policy: dict[str, Any]) -> dict[str, Any]:
    meta = json.loads((run_dir / "run-meta.json").read_text(encoding="utf-8"))
    stages = parse_stages(meta["notes"])
    mode = meta["scenario"].replace("elasticity-", "")
    requests, dropped = read_requests(run_dir / "k6-timeseries.csv")
    stats, replicas = read_samples(run_dir / "container-metrics.csv")
    host = read_host_cpu(run_dir / "host-cpu.csv")
    if not requests or not stats:
        raise SystemExit(f"Erro: {run_dir} sem pedidos de medição ou sem amostras de contentores.")

    # O CSV do k6 tem o instante em que cada pedido terminou, arredondado ao segundo
    t0 = min(r["t"] - r["ms"] / 1000.0 for r in requests)
    bounds, at = [], t0
    for seconds, rps in stages:
        bounds.append((at, at + seconds, rps))
        at += seconds
    end = at

    scalable = [s for s in policy["scalable_services"] if s in replicas]
    changes = {s: c for s in scalable if (c := scale_changes(replicas[s]))}
    first = min(changes, key=lambda s: changes[s][0][0]) if changes else None
    cpu_limit = float(policy["rules"]["scale_up"]["cpu_avg_pct_gt"])

    def cpu(sample: dict[str, Any], service: str) -> float | None:
        return mean(c for c, _ in sample["services"].get(service, []))

    peak_bound = max(bounds, key=lambda b: b[2])
    peak_samples = [s for s in stats if peak_bound[0] <= s["t"] < peak_bound[1]]
    peak_cpu = {s: v for s in scalable if (v := mean(c for x in peak_samples if (c := cpu(x, s)) is not None)) is not None}
    # O serviço em observação: o que escalou ou, sem mudanças, o que teve mais CPU por réplica no pico
    focus = first or max(peak_cpu, key=peak_cpu.get)
    series = replicas[focus]

    result: dict[str, Any] = {
        "run": run_dir.name, "mode": mode, "repetition": meta["repetition"], "timestamp_utc": meta["timestamp_utc"],
        "commit": meta["git"]["commit"], "dirty": meta["git"]["dirty"],
        "stages": [{"seconds": s, "rps": r} for s, r in stages],
        "focus_service": focus, "peak_cpu_per_replica_pct": peak_cpu,
        "scale_changes": [{"service": s, "t_s": round(t - t0, 1), "from": a, "to": b}
                          for s, c in changes.items() for t, a, b in c],
    }

    if mode == "staircase":
        result["windows"] = {f"{rps} req/s": window_summary(a, b, requests, dropped, stats, host)
                             | {"cpu_per_replica_pct": {s: mean(c for x in stats if a + 10 <= x["t"] < b
                                                                if (c := cpu(x, s)) is not None) for s in scalable}}
                             for a, b, rps in bounds}
    else:
        base, peak, back = bounds
        # Metades fixas do pico, iguais em todos os modos: a segunda já tem as réplicas novas (se as houver)
        middle = (peak[0] + peak[1]) / 2
        windows = {"base": base[:2], "pico (1.ª metade)": (peak[0], middle), "pico (2.ª metade)": (middle, peak[1]),
                   "regresso": back[:2]}
        result["windows"] = {n: window_summary(a, b, requests, dropped, stats, host) for n, (a, b) in windows.items()}

        crossed = next((s["t"] for s in peak_samples if (cpu(s, focus) or 0) > cpu_limit), None)
        times: dict[str, float | None] = {"threshold_crossed_s": crossed - peak[0] if crossed else None}
        up = next((c for c in changes.get(focus, []) if c[2] > c[1]), None)
        down = next((c for c in changes.get(focus, []) if c[2] < c[1]), None)
        if up:
            healthy = next((t for t, running, _ in series if t >= up[0] and running >= up[2]), None)
            times |= {"decision_after_threshold_s": up[0] - crossed if crossed else None,
                      "replicas_start_s": healthy - up[0] if healthy else None,
                      "t_scale_up_s": healthy - crossed if healthy and crossed else None,
                      "healthy_after_peak_start_s": healthy - peak[0] if healthy else None}
        if down:
            gone = next((s["t"] for s in stats if s["t"] >= down[0] and len(s["services"].get(focus, [])) <= down[2]), None)
            times |= {"decision_after_drop_s": down[0] - peak[1],
                      "replicas_removal_s": gone - down[0] if gone else None,
                      "t_scale_down_s": gone - peak[1] if gone else None}
        result["times"] = times

        def focus_resources(a: float, b: float) -> dict[str, float | None]:
            chosen = [s["services"].get(focus, []) for s in stats if a <= s["t"] < b]
            return {"containers": mean(len(c) for c in chosen), "cpu_pct_total": mean(sum(x for x, _ in c) for c in chosen),
                    "mem_mib_total": mean(sum(m for _, m in c) for c in chosen)}

        # 30 s finais de cada fase: o antes, o reforço e o depois
        result["focus_resources"] = {"antes do pico": focus_resources(base[1] - 30, base[1]),
                                     "fim do pico": focus_resources(peak[1] - 30, peak[1]),
                                     "fim do regresso": focus_resources(end - 30, end)}

    # Réplicas pedidas × tempo: o custo de cada configuração
    replica_seconds = 0.0
    for (t, _, desired), following in zip(series, series[1:] + [(end, 0, 0)]):
        replica_seconds += desired * max(0.0, min(following[0], end) - max(t, t0)) if t < end else 0
    result["focus_replica_seconds"] = replica_seconds

    write_timeline(run_dir / "timeline.csv", t0, end, bounds, focus, requests, dropped, stats, series, host)
    (run_dir / "elasticity.json").write_text(json.dumps(result, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    (run_dir / "elasticity.md").write_text(render_run(result), encoding="utf-8")
    return result


def write_timeline(path, t0, end, bounds, focus, requests, dropped, stats, series, host) -> None:
    by_bin: dict[int, list[dict[str, Any]]] = defaultdict(list)
    for r in requests:
        by_bin[int((r["t"] - t0) // BIN_S)].append(r)
    with path.open("w", encoding="utf-8", newline="") as fh:
        writer = csv.writer(fh)
        writer.writerow(["t_s", "target_rps", "throughput_rps", "p50_ms", "p95_ms", "errors", "dropped", "service",
                         "replicas_healthy", "replicas_desired", "cpu_per_replica_pct", "service_mem_mib",
                         "stack_cpu_pct", "stack_mem_mib", "host_cpu_pct"])
        for i in range(int((end - t0) // BIN_S)):
            a, b = t0 + i * BIN_S, t0 + (i + 1) * BIN_S
            chosen, samples = by_bin[i], [s for s in stats if a <= s["t"] < b]
            current = [x for x in series if x[0] < b]
            cells = [
                next(rps for x, y, rps in bounds if x <= a + 0.5 < y), len(chosen) / BIN_S,
                percentile([r["ms"] for r in chosen], 50), percentile([r["ms"] for r in chosen], 95),
                sum(1 for r in chosen if not 200 <= r["status"] < 300), sum(n for t, n in dropped if a <= t < b),
                focus, current[-1][1] if current else None, current[-1][2] if current else None,
                mean(c for s in samples for c, _ in s["services"].get(focus, [])),
                mean(sum(m for _, m in s["services"].get(focus, [])) for s in samples),
                mean(sum(c for x in s["services"].values() for c, _ in x) for s in samples),
                mean(sum(m for x in s["services"].values() for _, m in x) for s in samples),
                mean(v for t, v in host if a <= t < b),
            ]
            writer.writerow([i * BIN_S] + ["" if c is None else f"{c:.1f}" if isinstance(c, float) else c for c in cells])


def read_timeline(path: Path) -> list[dict[str, str]]:
    return list(csv.DictReader(path.read_text(encoding="utf-8").splitlines()))


# ---------------------------------------------------------------- texto

def num(value: float | None, decimals: int = 0) -> str:
    return "—" if value is None else f"{value:.{decimals}f}".replace(".", ",")


def table(header: list[str], rows: list[list[str]]) -> list[str]:
    return ["| " + " | ".join(header) + " |", "|" + "---|" + "---:|" * (len(header) - 1)] \
        + ["| " + " | ".join(r) + " |" for r in rows]


def render_run(r: dict[str, Any]) -> str:
    stages = " → ".join(f"{s['rps']} req/s ({s['seconds']} s)" for s in r["stages"])
    lines = [f"# {r['run']}", "", f"Perfil: {stages}. Serviço em observação: `{r['focus_service']}`. "
             "Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.", ""]
    lines += table(["Janela", "Débito (req/s)", "p50 (ms)", "p95 (ms)", "p99 (ms)", "Erros", "Não lançados", "CPU do host (%)",
                    "RAM do stack (MiB)"],
                   [[n, num(w["throughput_rps"], 1), num(w["p50_ms"]), num(w["p95_ms"]), num(w["p99_ms"]), str(w["errors"]),
                     str(w["dropped"]), num(w["host_cpu_pct"]), num(w["stack_mem_mib"])] for n, w in r["windows"].items()])
    if r["mode"] == "staircase":
        services = list(next(iter(r["windows"].values()))["cpu_per_replica_pct"])
        lines += ["", "CPU média por réplica (%), sem os primeiros 10 s de cada patamar:", ""]
        lines += table(["Patamar"] + services, [[n] + [num(w["cpu_per_replica_pct"][s]) for s in services]
                                                 for n, w in r["windows"].items()])
        return "\n".join(lines) + "\n"
    lines += ["", "Mudanças de escala: " + ("; ".join(
        f"`{c['service']}` {c['from']} → {c['to']} aos {num(c['t_s'])} s" for c in r["scale_changes"]) or "nenhuma") + ".", ""]
    names = {"threshold_crossed_s": "Início do pico → limiar de CPU ultrapassado",
             "decision_after_threshold_s": "Limiar → decisão (janela, amostras seguidas)",
             "replicas_start_s": "Decisão → réplicas saudáveis (arranque)",
             "t_scale_up_s": "**T_scale_up** (limiar → saudáveis)",
             "healthy_after_peak_start_s": "Início do pico → réplicas saudáveis",
             "decision_after_drop_s": "Descida da procura → decisão",
             "replicas_removal_s": "Decisão → contentores retirados",
             "t_scale_down_s": "**T_scale_down** (descida → contentores retirados)"}
    lines += table(["Tempo", "s"], [[names[k], num(v)] for k, v in r["times"].items()])
    lines += [""] + table([f"Recursos do `{r['focus_service']}` (30 s)", "Contentores", "CPU total (%)", "RAM total (MiB)"],
                          [[n, num(x["containers"], 1), num(x["cpu_pct_total"]), num(x["mem_mib_total"])]
                           for n, x in r["focus_resources"].items()])
    lines += ["", f"Custo: {num(r['focus_replica_seconds'])} réplica·segundo do `{r['focus_service']}`."]
    return "\n".join(lines) + "\n"


def values(runs: list[dict[str, Any]], *path: str) -> str:
    """Valor de cada repetição, por ordem ("61 / 64"): com n = 2 uma média esconderia a dispersão."""
    cells = []
    for run in runs:
        item: Any = run
        for key in path:
            item = (item or {}).get(key)
        cells.append(num(item))
    return " / ".join(cells)


def summarize_campaign(folder: Path) -> dict[str, Any] | None:
    runs = [json.loads(p.read_text(encoding="utf-8")) for p in sorted(folder.glob("*_r*/elasticity.json"))]
    by_mode: dict[str, list[dict[str, Any]]] = defaultdict(list)
    for run in runs:
        by_mode[run["mode"]].append(run)
    modes = [m for m in ("fixed", "elastic", "hold") if m in by_mode]
    if not modes:
        return None  # só patamares exploratórios: cada execução já tem o seu resumo

    lines = [f"# C-ELAST — {folder.name}", "", "Gerado por `analyze_elasticity.py`. Cada célula tem o valor de cada "
             "repetição, pela ordem do número (r1 / r2 / ...).", "", "## Reação", ""]
    lines += table(["Modo", "Pico (req/s)", "Mudanças de escala", "Limiar → decisão (s)", "Arranque (s)", "T_scale_up (s)",
                    "T_scale_down (s)", "Réplica·s"],
                   [[f"`{m}`", str(max(s["rps"] for s in by_mode[m][0]["stages"])),
                     " / ".join(str(len(r["scale_changes"])) for r in by_mode[m]),
                     values(by_mode[m], "times", "decision_after_threshold_s"), values(by_mode[m], "times", "replicas_start_s"),
                     values(by_mode[m], "times", "t_scale_up_s"), values(by_mode[m], "times", "t_scale_down_s"),
                     values(by_mode[m], "focus_replica_seconds")] for m in modes])
    lines += ["", "## Procura servida", ""]
    windows = list(by_mode[modes[0]][0]["windows"])
    lines += table(["Janela", "Modo", "p50 (ms)", "p95 (ms)", "p95 login (ms)", "p95 livro (ms)", "Erros", "Não lançados",
                    "CPU do host (%)"],
                   [[w, f"`{m}`", *(values(by_mode[m], "windows", w, k) for k in ("p50_ms", "p95_ms")),
                     *(values(by_mode[m], "windows", w, "p95_ms_by_operation", op) for op in ("login", "get_book")),
                     *(values(by_mode[m], "windows", w, k) for k in ("errors", "dropped", "host_cpu_pct"))]
                    for w in windows for m in modes])
    lines += ["", "## Recursos do serviço em observação (últimos 30 s de cada fase)", ""]
    lines += table(["Fase", "Modo", "Serviço", "Contentores", "CPU total (%)", "RAM total (MiB)"],
                   [[phase, f"`{m}`", " / ".join(f"`{r['focus_service']}`" for r in by_mode[m]),
                     *(values(by_mode[m], "focus_resources", phase, k) for k in ("containers", "cpu_pct_total", "mem_mib_total"))]
                    for phase in by_mode[modes[0]][0]["focus_resources"] for m in modes])
    summary = {"campaign": folder.name, "runs": runs}
    (folder / "campaign-summary.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    (folder / "campaign-summary.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    if "fixed" in by_mode and "elastic" in by_mode:
        (folder / "timeline.svg").write_text(render_svg(folder, by_mode), encoding="utf-8")
    return summary


# ---------------------------------------------------------------- gráfico

INK, MUTED, GRID = "#191919", "#666666", "#e6e6e6"
COLORS = {"fixed": "#257de0", "elastic": "#f47230"}  # validadas para daltonismo sobre fundo branco
NAMES = {"fixed": "Fixa (2 réplicas)", "elastic": "Elástica (política)"}


def nice_max(value: float) -> float:
    for magnitude in (10 ** k for k in range(0, 7)):
        for factor in (1, 1.5, 2, 3, 4, 5, 6, 8):
            if factor * magnitude >= value:
                return factor * magnitude
    return value


def render_svg(folder: Path, by_mode: dict[str, list[dict[str, Any]]]) -> str:
    """Painéis com o mesmo eixo de tempo: cada medida tem a sua escala, em vez de dois eixos no mesmo gráfico."""
    data = {(m, r["run"]): read_timeline(folder / r["run"] / "timeline.csv")
            for m in COLORS for r in by_mode[m]}
    stages = by_mode["elastic"][0]["stages"]
    total = sum(s["seconds"] for s in stages)
    policy = json.loads(DEFAULT_POLICY.read_text(encoding="utf-8"))["rules"]
    service = by_mode["elastic"][0]["focus_service"]
    panels = [
        ("throughput_rps", "Procura servida (req/s)", []),
        ("replicas_healthy", f"Réplicas saudáveis do {service}", []),
        ("cpu_per_replica_pct", f"CPU por réplica do {service} (%)",
         [(policy["scale_up"]["cpu_avg_pct_gt"], "sobe acima de"), (policy["scale_down"]["cpu_avg_pct_lt"], "desce abaixo de")]),
        ("service_mem_mib", f"RAM total do {service} (MiB)", []),
        ("p95_ms", "Latência p95 (ms)", []),
    ]
    left, width, height, gap, top = 64, 760, 104, 46, 108
    full_h = top + len(panels) * (height + gap) + 14
    x = lambda t: left + width * t / total  # noqa: E731
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {left + width + 150} {full_h}" '
           'font-family="Segoe UI, Arial, sans-serif" font-size="12">',
           f'<rect width="100%" height="100%" fill="#ffffff"/>',
           f'<text x="{left}" y="24" font-size="16" font-weight="600" fill="{INK}">Procura variável: configuração fixa e elástica</text>']
    at = left
    for mode in COLORS:
        out += [f'<line x1="{at}" x2="{at + 22}" y1="46" y2="46" stroke="{COLORS[mode]}" stroke-width="2"/>',
                f'<text x="{at + 28}" y="50" fill="{INK}">{NAMES[mode]}</text>']
        at += 170
    out.append(f'<text x="{at}" y="50" fill="{MUTED}">Traço mais claro: 2.ª repetição e seguintes</text>')
    for i, (key, title, limits) in enumerate(panels):
        y0 = top + i * (height + gap)
        points = {k: [(float(r["t_s"]), float(r[key])) for r in rows if r[key] != ""] for k, rows in data.items()}
        ymax = nice_max(max([v for p in points.values() for _, v in p] + [v for v, _ in limits]) * 1.02)
        if key == "replicas_healthy":
            ymax = 4
        y = lambda v: y0 + height * (1 - v / ymax)  # noqa: E731,B023
        out.append(f'<text x="{left}" y="{y0 - 8}" font-weight="600" fill="{INK}">{title}</text>')
        for tick in (0, ymax / 2, ymax):
            out += [f'<line x1="{left}" x2="{left + width}" y1="{y(tick):.1f}" y2="{y(tick):.1f}" stroke="{GRID}"/>',
                    f'<text x="{left - 8}" y="{y(tick) + 4:.1f}" text-anchor="end" fill="{MUTED}">{tick:g}</text>']
        t = 0
        for stage in stages[:-1]:
            t += stage["seconds"]
            out.append(f'<line x1="{x(t):.1f}" x2="{x(t):.1f}" y1="{y0}" y2="{y0 + height}" stroke="#bdbdbd"/>')
        for value, name in limits:
            out += [f'<line x1="{left}" x2="{left + width}" y1="{y(value):.1f}" y2="{y(value):.1f}" stroke="{MUTED}" '
                    'stroke-width="1.5" stroke-dasharray="6 4"/>',
                    f'<text x="{left + width + 6}" y="{y(value) + 4:.1f}" fill="{MUTED}">{name} {value:g}%</text>']
        for (mode, run), pts in points.items():
            path = " ".join(f'{"M" if n == 0 else "L"}{x(px):.1f},{y(py):.1f}' for n, (px, py) in enumerate(pts))
            if key == "replicas_healthy":  # em degrau: não há meias réplicas
                path = f"M{x(pts[0][0]):.1f},{y(pts[0][1]):.1f}" + "".join(
                    f" H{x(px):.1f} V{y(py):.1f}" for px, py in pts[1:])
            out.append(f'<path d="{path}" fill="none" stroke="{COLORS[mode]}" stroke-width="2" stroke-linejoin="round" '
                       f'opacity="{1 if run.endswith("_r1") else 0.5}"><title>{NAMES[mode]}, {run}</title></path>')
        for tick in range(0, total + 1, 60):
            out.append(f'<text x="{x(tick):.1f}" y="{y0 + height + 16}" text-anchor="middle" fill="{MUTED}">{tick}'
                       f'{" s" if tick == total else ""}</text>')
    t = 0
    for stage in stages:
        out.append(f'<text x="{x(t + stage["seconds"] / 2):.1f}" y="{top - 30}" text-anchor="middle" fill="{MUTED}">'
                   f'{stage["rps"]} req/s</text>')
        t += stage["seconds"]
    return "\n".join(out) + "\n</svg>\n"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Análise da campanha de elasticidade (C-ELAST).")
    commands = parser.add_subparsers(dest="command", required=True)
    run = commands.add_parser("run", help="analisa uma execução")
    run.add_argument("run_dir", type=Path)
    run.add_argument("--policy", type=Path, default=DEFAULT_POLICY)
    campaign = commands.add_parser("campaign", help="junta as execuções de uma campanha")
    campaign.add_argument("campaign_dir", type=Path)
    args = parser.parse_args(argv)
    sys.stdout.reconfigure(encoding="utf-8")
    if args.command == "run":
        print(render_run(analyze_run(args.run_dir, json.loads(args.policy.read_text(encoding="utf-8")))))
    else:
        if summarize_campaign(args.campaign_dir) is None:
            print(f"Sem execuções fixed, elastic ou hold em {args.campaign_dir}: nada a comparar.")
            return 0
        print((args.campaign_dir / "campaign-summary.md").read_text(encoding="utf-8"))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
