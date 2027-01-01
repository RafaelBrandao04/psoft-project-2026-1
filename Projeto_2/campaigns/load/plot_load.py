#!/usr/bin/env python3
"""Gráficos das medições oficiais de carga (ISSUE-25 / #54), só com a biblioteca padrão.

  python plot_load.py            grava os três SVG em results/charts/
  python plot_load.py --check    falha se os SVG guardados não forem os que os dados dão

Lê os resumos já arquivados em results/: não mede nada e dá sempre o mesmo resultado com os mesmos dados.
"""
from __future__ import annotations

import argparse
import json
import math
import statistics
import sys
from html import escape
from pathlib import Path

RESULTS = Path(__file__).resolve().parent / "results"
PROTOCOL = "v1.0-frozen"
STAIRCASE = "20261231-003400_staging-staircase_r1"
# A cor é da configuração e é a mesma em todos os gráficos (distinguíveis com daltonismo).
CONFIGS = [("p1", "Monólito P1", "#257de0"), ("p2-1replica", "P2, 1 réplica", "#f47230"), ("staging", "P2, 2 réplicas", "#00b894")]
PROFILES = [("nominal", "Nominal, 20 pedidos/s"), ("peak", "Pico, 60 pedidos/s")]
OPERATIONS = [("op_get_book_ms", "Livro por ISBN"), ("op_search_books_ms", "Pesquisa"), ("op_get_author_ms", "Autores"),
              ("op_login_ms", "Login"), ("op_write_book_ms", "Escrita")]
INK, MUTED, GRID, AXIS, SURFACE = "#191919", "#666666", "#e7e7e7", "#c2c2c2", "#ffffff"


def load(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def latency_p95(config: str, profile: str) -> tuple[float, float, float]:
    """Mediana, mínimo e máximo do p95 das três repetições oficiais."""
    stats = load(RESULTS / f"{config}-{profile}-summary.json")["aggregates"]["latency_p95_ms"]
    return stats["median"], stats["min"], stats["max"]


def operation_p95(config: str, profile: str, metric: str) -> tuple[float, float, float]:
    values = []
    for run in sorted(RESULTS.glob(f"*_{config}-{profile}_r?")):
        if load(run / "run-meta.json")["protocol_version"] != PROTOCOL:      # o ensaio preliminar não se mistura
            continue
        values += [o["p95_ms"] for o in load(run / "operations-summary.json")["operations"] if o["metric"] == metric]
    if len(values) != 3:
        raise SystemExit(f"{config}-{profile}: esperadas 3 repetições oficiais com {metric}, há {len(values)}")
    return statistics.median(values), min(values), max(values)


def stages() -> list[tuple[int, float, float, int, str]]:
    """(pedidos/s previstos, respostas/s, p95 em ms, pedidos por lançar, contentor com mais CPU) de cada patamar."""
    rows = []
    for line in (RESULTS / STAIRCASE / "stages-summary.md").read_text(encoding="utf-8").splitlines():
        cells = [c.strip() for c in line.strip("|").split("|")]
        if cells[0].isdigit():
            rows.append((int(cells[0]), float(cells[1]), float(cells[3]), int(cells[6]), cells[7].replace("`", "")))
    return rows


def number(value: float, decimals: int = 0) -> str:
    return f"{value:,.{decimals}f}".replace(",", " ").replace(".", ",")


def text(x: float, y: float, content: str, *, size: int = 12, fill: str = MUTED, anchor: str = "start", weight: int = 400) -> str:
    return (f'<text x="{x:.1f}" y="{y:.1f}" font-size="{size}" fill="{fill}" text-anchor="{anchor}" '
            f'font-weight="{weight}">{escape(content)}</text>')


def line(x1: float, y1: float, x2: float, y2: float, stroke: str, width: float = 1, dash: str = "") -> str:
    return (f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{stroke}" stroke-width="{width}"'
            + (f' stroke-dasharray="{dash}"' if dash else "") + "/>")


def document(width: int, height: int, title: str, subtitle: str, body: list[str], note: str) -> str:
    return "\n".join([
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {width} {height}" width="{width}" height="{height}" role="img" '
        f'aria-label="{escape(title, quote=True)}" font-family="system-ui, -apple-system, Segoe UI, sans-serif">',
        f'<rect width="{width}" height="{height}" fill="{SURFACE}"/>',
        text(24, 32, title, size=16, fill=INK, weight=600), text(24, 52, subtitle),
        *body, text(24, height - 16, note, size=11), "</svg>"]) + "\n"


def bars(groups: list[tuple[str, list[tuple[str, tuple[float, float, float]]]]], *, top: int, step: int, maximum: float,
         named_rows: bool) -> tuple[list[str], int]:
    """Barras horizontais com a mediana; o traço vai do mínimo ao máximo das repetições."""
    left, plot, thick = 170, 450, 16
    names = {key: (name, color) for key, name, color in CONFIGS}
    pitch, gap = thick + (8 if named_rows else 2), 34 if named_rows else 18
    height = sum(len(rows) * pitch + gap for _, rows in groups)
    scale = lambda value: left + plot * value / maximum                        # noqa: E731
    grid, marks, y = [], [], top
    for tick in range(0, int(maximum) + 1, step):
        grid += [line(scale(tick), top, scale(tick), top + height, GRID if tick else AXIS),
                 text(scale(tick), top + height + 18, number(tick), anchor="middle")]
    grid.append(text(left + plot, top + height + 36, "p95 (ms)", anchor="end"))
    grid.append(text(696, top - 4, "mediana", anchor="end"))             # à parte: junto ao traço lia-se como o máximo
    for label, rows in groups:
        if named_rows:
            marks.append(text(24, y + 18, label, size=13, fill=INK, weight=600))
            y += gap - 6
        else:
            y += gap / 2
            marks.append(text(left - 12, y + len(rows) * pitch / 2 + 4, label, size=13, fill=INK, anchor="end"))
        for key, (median, low, high) in rows:
            name, color = names[key]
            if named_rows:
                marks.append(text(left - 12, y + thick - 4, name, fill=INK, anchor="end"))
            end, middle = scale(median), y + thick / 2
            marks += [f'<path d="M{left} {y:.1f}H{end - 4:.1f}a4 4 0 0 1 4 4V{y + thick - 4:.1f}a4 4 0 0 1 -4 4H{left}Z" fill="{color}">'
                      f'<title>{escape(label)}, {escape(name)}: {number(median, 1)} ms ({number(low, 1)} a {number(high, 1)})</title></path>',
                      line(scale(low), middle, scale(high), middle, INK, 1.5),
                      line(scale(low), middle - 4, scale(low), middle + 4, INK, 1.5),
                      line(scale(high), middle - 4, scale(high), middle + 4, INK, 1.5),
                      text(696, y + thick - 4, number(median, 1), fill=INK, anchor="end")]
            y += pitch
        y += 6 if named_rows else gap / 2
    return grid + marks, int(top + height + 36)


def comparison_chart() -> str:
    groups = [(label, [(key, latency_p95(key, profile)) for key, _, _ in CONFIGS]) for profile, label in PROFILES]
    body, bottom = bars(groups, top=72, step=25, maximum=150, named_rows=True)
    return document(720, bottom + 40, "O P1 responde mais depressa do que o P2 nas duas cargas",
                    "p95 de todos os pedidos. Mediana de 3 repetições; o traço vai do mínimo ao máximo.", body,
                    f"Protocolo {PROTOCOL}, 0 erros. Nenhuma configuração satura a 60 pedidos/s: mede-se latência, e não capacidade.")


def operations_chart() -> str:
    groups = [(label, [(key, operation_p95(key, "peak", metric)) for key, _, _ in CONFIGS]) for metric, label in OPERATIONS]
    legend, x = [], 170
    for _, name, color in CONFIGS:
        legend += [f'<rect x="{x}" y="68" width="12" height="12" rx="3" fill="{color}"/>', text(x + 18, 78, name, fill=INK)]
        x += 130
    body, bottom = bars(groups, top=92, step=100, maximum=500, named_rows=False)
    return document(720, bottom + 40, "É o login que define o p95, no P1 e no P2",
                    "p95 por operação no pico, 60 pedidos/s. Mediana de 3 repetições; o traço vai do mínimo ao máximo.", legend + body,
                    f"Protocolo {PROTOCOL}. O login calcula bcrypt e é 8 % dos pedidos.")


def saturation_chart() -> str:
    data, left, plot, tall = stages(), 90, 540, 170
    low, high = 40, 240
    px = lambda rate: left + plot * (rate - low) / (high - low)                # noqa: E731
    body: list[str] = []

    def panel(top: int, title: str, ticks: list[tuple[float, str]], py, values: list[float], labels: list[str]) -> None:
        body.append(text(24, top - 14, title, size=13, fill=INK, weight=600))
        for value, label in ticks:
            body.extend([line(left, py(value), left + plot, py(value), GRID), text(left - 10, py(value) + 4, label, anchor="end")])
        body.append(line(left, top + tall, left + plot, top + tall, AXIS))
        for rate, *_ in data:
            body.append(text(px(rate), top + tall + 18, str(rate), anchor="middle"))
        points = [(px(rate), py(value)) for (rate, *_), value in zip(data, values)]
        marks = ['<polyline points="' + " ".join(f"{x:.1f},{y:.1f}" for x, y in points)
                 + f'" fill="none" stroke="{CONFIGS[2][2]}" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>']
        for (x, y), (rate, *_), label in zip(points, data, labels):
            marks += [f'<circle cx="{x:.1f}" cy="{y:.1f}" r="5" fill="{CONFIGS[2][2]}" stroke="{SURFACE}" stroke-width="2">'
                      f'<title>{rate} pedidos/s: {escape(label)}</title></circle>']
        body.extend(marks)

    top = 100
    linear = lambda value: top + tall * (1 - value / 240)                      # noqa: E731
    answers = [row[1] for row in data]
    ideal = line(px(60), linear(60), px(220), linear(220), MUTED, 1.5, "6 4")
    panel(top, "Respostas por segundo", [(t, str(t)) for t in (0, 80, 160, 240)], linear, answers, [number(a, 1) + " respostas/s" for a in answers])
    body += [ideal, text(px(220) + 8, linear(220) + 4, "pedidos"), text(px(220) + 10, linear(answers[-1]) + 4, number(answers[-1]), fill=INK),
             text(px(180) + 2, linear(answers[-2]) + 24, number(answers[-2]), fill=INK, anchor="middle")]

    second = top + tall + 76
    log = lambda value: second + tall * (1 - (math.log10(value) - 2) / 3)      # noqa: E731
    delays = [row[2] for row in data]
    panel(second, "p95, em escala logarítmica", [(100, "100 ms"), (1000, "1 s"), (10000, "10 s"), (100000, "100 s")], log, delays,
          [number(d) + " ms" for d in delays])
    shown = [f"{number(d)} ms" if d < 1000 else f"{number(d / 1000, 1)} s" for d in delays]
    for (rate, _, delay, *_), label in zip(data, shown):
        if rate >= 140:
            body.append(text(px(rate) - 4, log(delay) - 12, label, fill=INK, anchor="end"))
    bottom = second + tall
    body.append(text(left + plot, bottom + 38, "pedidos por segundo previstos", anchor="end"))
    return document(720, bottom + 80, "O Staging, com 2 réplicas, satura entre 140 e 180 pedidos/s",
                    "Escada de 60 a 220 pedidos/s, com patamares de 45 s.", body,
                    f"Exploratório, 1 repetição. Contentor com mais CPU a 180 pedidos/s: {data[3][4]}. A 220 ficaram {number(data[4][3])} por lançar.")


CHARTS = {"p1-vs-p2-p95.svg": comparison_chart, "p95-by-operation-peak.svg": operations_chart, "staging-saturation.svg": saturation_chart}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--check", action="store_true", help="compara com os SVG guardados, sem gravar")
    parser.add_argument("--out", type=Path, default=RESULTS / "charts")
    args = parser.parse_args()
    stale = []
    for name, render in CHARTS.items():
        path, svg = args.out / name, render()
        if args.check:
            if not path.is_file() or path.read_text(encoding="utf-8") != svg:
                stale.append(name)
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(svg, encoding="utf-8", newline="\n")
            print(path)
    if stale:
        print("Desatualizados: " + ", ".join(stale), file=sys.stderr)
    return 1 if stale else 0


if __name__ == "__main__":
    sys.exit(main())
