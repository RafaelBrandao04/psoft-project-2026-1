#!/usr/bin/env python3
"""Auto-testes da campanha C-ELAST (ISSUE-26 / #55). Só biblioteca padrão; não exige Docker nem k6."""

from __future__ import annotations

import csv
import gzip
import json
import subprocess
import sys
import tempfile
import unittest
from datetime import datetime, timezone
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE.parent / "common")]

import analyze_elasticity as analysis  # noqa: E402
from find_bash import find_bash  # noqa: E402

RUNNER = HERE / "run-elasticity.sh"
POLICY = json.loads(analysis.DEFAULT_POLICY.read_text(encoding="utf-8"))
T0 = 1_800_000_000.0


def iso(t: float) -> str:
    return datetime.fromtimestamp(t, tz=timezone.utc).isoformat(timespec="milliseconds").replace("+00:00", "Z")


def write_run(folder: Path, mode: str, repetition: int, scale: bool) -> Path:
    """Execução sintética 60/180/180 s: limiar aos 64 s, pedido de 4 réplicas aos 80, saudáveis aos 130, regresso a 2
    pedido aos 280 e contentores retirados aos 290."""
    run = folder / f"{mode}_r{repetition}"
    run.mkdir(parents=True)
    (run / "run-meta.json").write_text(json.dumps({
        "scenario": f"elasticity-{mode}", "repetition": repetition, "timestamp_utc": iso(T0),
        "git": {"commit": "abc", "dirty": False}, "notes": "stages=60:20,180:120,180:20 autoscale=x"}), encoding="utf-8")
    with (run / "k6-timeseries.csv").open("w", newline="", encoding="utf-8") as fh:
        writer = csv.writer(fh)
        writer.writerow(["metric_name", "timestamp", "metric_value", "status", "extra_tags"])
        writer.writerow(["http_req_duration", int(T0) - 40, 5000, 200, "phase=setup&operation=login"])
        for s in range(420):
            for n in range(12 if 60 <= s < 240 else 2):
                writer.writerow(["http_req_duration", int(T0) + s, 0 if s == 0 else 50, 500 if s == 100 and n == 0 else 200,
                                 "phase=measure&op=" + ("login" if n == 0 else "get_book")])
        writer.writerow(["dropped_iterations", int(T0) + 90, 3, "", ""])
    with (run / "container-metrics.csv").open("w", newline="", encoding="utf-8") as fh:
        writer = csv.writer(fh)
        writer.writerow(["timestamp_utc", "source", "service_or_container", "replicas_running", "replicas_desired",
                         "cpu_pct", "mem_used_mib"])
        for s in range(0, 420, 2):
            t = iso(T0 + s)
            desired = 4 if scale and 80 <= s < 280 else 2
            healthy = 4 if scale and 130 <= s < 280 else 2
            containers = 4 if scale and 80 <= s < 290 else 2
            cpu = 90 if 64 <= s < 130 or (not scale and 64 <= s < 240) else 50 if 130 <= s < 240 else 10
            for n in range(containers):
                writer.writerow([t, "docker_stats", f"lms-staging_authnusers.{n + 1}.x", 1, 1, cpu, 400])
            for n in (1, 2):
                writer.writerow([t, "docker_stats", f"lms-staging_books-query.{n}.x", 1, 1, 5, 450])
            writer.writerow([t, "swarm_service", "lms-staging_authnusers", healthy, desired, "", ""])
            writer.writerow([t, "swarm_service", "lms-staging_books-query", 2, 2, "", ""])
    return run


class AnalysisTest(unittest.TestCase):
    def test_elastic_run_times_resources_and_cost(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            run = write_run(Path(tmp), "elastic", 1, scale=True)
            result = analysis.analyze_run(run, POLICY)
            timeline = analysis.read_timeline(run / "timeline.csv")
        self.assertEqual(result["focus_service"], "authnusers")
        self.assertEqual([(c["from"], c["to"]) for c in result["scale_changes"]], [(2, 4), (4, 2)])
        times = result["times"]
        self.assertAlmostEqual(times["threshold_crossed_s"], 4)
        self.assertAlmostEqual(times["decision_after_threshold_s"], 16)
        self.assertAlmostEqual(times["replicas_start_s"], 50)
        self.assertAlmostEqual(times["t_scale_up_s"], 66)
        self.assertAlmostEqual(times["decision_after_drop_s"], 40)
        self.assertAlmostEqual(times["t_scale_down_s"], 50)
        self.assertAlmostEqual(result["focus_replica_seconds"], 2 * 420 + 2 * 200)
        self.assertAlmostEqual(result["focus_resources"]["fim do pico"]["mem_mib_total"], 1600)
        self.assertAlmostEqual(result["focus_resources"]["fim do regresso"]["mem_mib_total"], 800)
        self.assertEqual(len(timeline), 420 // analysis.BIN_S)
        self.assertEqual({r["target_rps"] for r in timeline}, {"20", "120"})

    def test_setup_requests_are_ignored_and_failures_counted(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            result = analysis.analyze_run(write_run(Path(tmp), "fixed", 1, scale=False), POLICY)
        self.assertEqual(result["windows"]["pico (1.ª metade)"]["errors"], 1)
        self.assertEqual(result["windows"]["pico (1.ª metade)"]["dropped"], 3)
        self.assertLess(result["windows"]["base"]["p99_ms"], 1000)
        # Sem mudanças de escala: observa o serviço com mais CPU no pico e não inventa tempos
        self.assertEqual(result["focus_service"], "authnusers")
        self.assertEqual(result["scale_changes"], [])
        self.assertNotIn("t_scale_up_s", result["times"])

    def test_compressed_series_gives_the_same_result(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            run = write_run(Path(tmp), "elastic", 1, scale=True)
            before = analysis.analyze_run(run, POLICY)
            raw = run / "k6-timeseries.csv"
            (run / "k6-timeseries.csv.gz").write_bytes(gzip.compress(raw.read_bytes()))
            raw.unlink()
            self.assertEqual(analysis.analyze_run(run, POLICY), before)

    def test_campaign_keeps_each_repetition_and_draws_the_chart(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            for repetition in (1, 2):
                analysis.analyze_run(write_run(folder, "fixed", repetition, scale=False), POLICY)
                analysis.analyze_run(write_run(folder, "elastic", repetition, scale=True), POLICY)
            summary = analysis.summarize_campaign(folder)
            text = (folder / "campaign-summary.md").read_text(encoding="utf-8")
            svg = (folder / "timeline.svg").read_text(encoding="utf-8")
        self.assertEqual(len(summary["runs"]), 4)
        self.assertIn("66 / 66", text)
        self.assertIn("— / —", text)
        self.assertEqual(svg.count("<path"), 5 * 4)


class RunnerTest(unittest.TestCase):
    def run_script(self, *args: str) -> subprocess.CompletedProcess[str]:
        return subprocess.run([find_bash(), str(RUNNER), *args], capture_output=True, text=True, encoding="utf-8", check=False)

    def test_syntax_and_required_peak(self) -> None:
        self.assertEqual(subprocess.run([find_bash(), "-n", str(RUNNER)], check=False).returncode, 0)
        self.assertEqual(self.run_script("--dry-run").returncode, 2)
        self.assertEqual(self.run_script("--modes", "unknown", "--dry-run").returncode, 2)

    def test_dry_run_alternates_order_and_creates_nothing(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            target = Path(tmp) / "campaign"
            result = self.run_script("--peak", "120", "--campaign-dir", str(target), "--dry-run")
            self.assertFalse(target.exists())
        self.assertEqual(result.returncode, 0, result.stderr)
        runs = [line.split()[2:4] for line in result.stdout.splitlines() if line.startswith("===")]
        self.assertEqual(runs, [["fixed", "r1:"], ["elastic", "r1:"], ["elastic", "r2:"], ["fixed", "r2:"]])
        self.assertIn("stages=60:20,180:120,180:20 campaign=elasticity", result.stdout)


if __name__ == "__main__":
    unittest.main()
