#!/usr/bin/env python3
"""Resume uma execução em patamares (run-load.sh --stages) patamar a patamar — ISSUE-25 / #54.

  python summarize_stages.py --stages 45:60,45:100 <pasta da execução>...

Grava stages-summary.md em cada pasta. As respostas contam no patamar em que chegaram; as que chegam depois do último
ficam numa nota. Erro é qualquer resposta que não seja 2xx, incluindo os pedidos sem resposta (status 0).
"""
from __future__ import annotations

import argparse
import csv
import datetime
import re
import sys
from collections import defaultdict
from pathlib import Path


def percentile(values: list[float], pct: float) -> float:
    ordered = sorted(values)
    k = (len(ordered) - 1) * pct / 100
    low = int(k)
    high = min(low + 1, len(ordered) - 1)
    return ordered[low] + (ordered[high] - ordered[low]) * (k - low)


def parse_stages(text: str) -> list[tuple[int, int]]:
    return [(int(s), int(r)) for s, r in (part.split(":") for part in text.split(","))]


def stage_of(elapsed: float, stages: list[tuple[int, int]]) -> int | None:
    end = 0
    for i, (seconds, _) in enumerate(stages):
        end += seconds
        if elapsed < end:
            return i
    return None


def service_name(container: str) -> str:
    return re.sub(r"^lms-staging_|\..*$", "", container)


def summarize(run_dir: Path, stages: list[tuple[int, int]]) -> str:
    durations, errors, dropped = defaultdict(list), defaultdict(float), defaultdict(float)
    late = late_errors = 0
    start = None
    with open(run_dir / "k6-timeseries.csv", encoding="utf-8", newline="") as handle:
        for row in csv.DictReader(handle):
            metric, moment = row["metric_name"], float(row["timestamp"])
            if metric == "http_req_duration" and start is None:
                start = moment
            if start is None:
                continue
            stage = stage_of(moment - start, stages)
            # O run-load.sh não guarda o http_req_failed na série: o erro vê-se no status de cada pedido
            failed = metric == "http_req_duration" and not row["status"].startswith("2")
            if stage is None:                               # respostas depois do último patamar
                late += metric == "http_req_duration"
                late_errors += failed
                continue
            if metric == "http_req_duration":
                durations[stage].append(float(row["metric_value"]))
                errors[stage] += failed
            elif metric == "dropped_iterations":
                dropped[stage] += float(row["metric_value"])

    cpu: dict[int, dict[str, list[float]]] = defaultdict(lambda: defaultdict(list))
    with open(run_dir / "container-metrics.csv", encoding="utf-8", newline="") as handle:
        for row in csv.DictReader(handle):
            if row["source"] != "docker_stats" or not row["cpu_pct"]:
                continue
            moment = datetime.datetime.fromisoformat(row["timestamp_utc"].replace("Z", "+00:00")).timestamp()
            stage = stage_of(moment - start, stages) if moment >= start else None
            if stage is not None:
                cpu[stage][service_name(row["service_or_container"])].append(float(row["cpu_pct"]))

    lines = [f"# Patamares de `{run_dir.name}`", "",
             "| Pedidos/s previstos | Respostas/s | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erros | Por lançar "
             "| Contentor com mais CPU (média por réplica) |", "|---:|---:|---:|---:|---:|---:|---:|---|"]
    for i, (seconds, rate) in enumerate(stages):
        values = durations[i]
        if not values:
            continue
        top = max(((sum(v) / len(v), name) for name, v in cpu[i].items()), default=(0, "—"))
        lines.append(f"| {rate} | {len(values) / seconds:.1f} | {percentile(values, 50):.1f} | {percentile(values, 95):.1f} "
                     f"| {percentile(values, 99):.1f} | {errors[i]:.0f} | {dropped[i]:.0f} | `{top[1]}` {top[0]:.0f} % |")
    if late:
        lines += ["", f"Depois do último patamar chegaram mais {late} respostas, {late_errors} com erro: não contam na tabela."]
    return "\n".join(lines) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--stages", type=parse_stages, required=True)
    parser.add_argument("run_dirs", type=Path, nargs="+")
    args = parser.parse_args()
    for run_dir in args.run_dirs:
        text = summarize(run_dir, args.stages)
        (run_dir / "stages-summary.md").write_text(text, encoding="utf-8")
        print(text)
    return 0


if __name__ == "__main__":
    sys.exit(main())
