#!/usr/bin/env python3
"""Testes unitários e de contrato dos scripts de escalabilidade (ISSUE-28 / #57 — ODSOFT 3.5).

Usa apenas a biblioteca padrão de Python 3 (`unittest`).
Não requer Docker, Swarm nem `k6`.
"""

from __future__ import annotations

import importlib.util
import json
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from typing import Any

SCALING_DIR = Path(__file__).resolve().parent
PROJETO2_DIR = SCALING_DIR.parent.parent
POLICY_PATH = SCALING_DIR / "policy.json"
EVALUATOR_PATH = SCALING_DIR / "evaluate-scaling.py"
SCALE_SH = SCALING_DIR / "scale-service.sh"
LOOP_SH = SCALING_DIR / "autoscale-loop.sh"
CAMPAIGN_SH = PROJETO2_DIR / "campaigns" / "scaling" / "run-scaling-campaign.sh"
CAMPAIGN_RESULTS_DIR = PROJETO2_DIR / "campaigns" / "scaling" / "results"

sys.path.insert(0, str(PROJETO2_DIR / "campaigns" / "common"))
from find_bash import find_bash  # noqa: E402

BASH = find_bash()


def _load_evaluator():
    spec = importlib.util.spec_from_file_location("evaluate_scaling", EVALUATOR_PATH)
    assert spec and spec.loader
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def _write_run_dir(
    root: Path,
    name: str,
    *,
    p95: float = 200.0,
    p99: float = 400.0,
    throughput: float = 55.0,
    error_rate: float = 0.0,
    dropped: int = 0,
    cpus: dict[str, float] | None = None,
    replicas: dict[str, int] | None = None,
    ops_p95: dict[str, float] | None = None,
    stack: str = "lms-staging",
) -> Path:
    rdir = root / name
    rdir.mkdir(parents=True, exist_ok=True)
    containers = {}
    for svc, cpu in (cpus or {}).items():
        containers[f"{stack}_{svc}.1.abc123"] = {
            "samples": 10,
            "cpu_avg_pct": cpu,
            "cpu_p95_pct": cpu + 5.0,
            "mem_avg_mib": 410.5,
        }
    swarm_services = {}
    for svc, rep in (replicas or {}).items():
        swarm_services[f"{stack}_{svc}"] = {"replicas_running_max": rep, "replicas_desired_max": rep}
    summary = {
        "k6": {
            "latency_p95_ms": p95,
            "latency_p99_ms": p99,
            "throughput_rps": throughput,
            "error_rate_pct": error_rate,
            "dropped_iterations": dropped,
        },
        "telemetry": {
            "containers": containers,
            "swarm_services": swarm_services,
        },
    }
    (rdir / "summary.json").write_text(json.dumps(summary), encoding="utf-8")
    if ops_p95 is not None:
        ops_payload = {
            "operations": [{"metric": m, "operation": m, "p95_ms": v} for m, v in ops_p95.items()]
        }
        (rdir / "operations-summary.json").write_text(json.dumps(ops_payload), encoding="utf-8")
    return rdir


def _write_metrics_csv(path: Path, rows: list[tuple[float, str, str, str, str, str]]) -> None:
    header = (
        "timestamp_utc,elapsed_s,source,service_or_container,"
        "replicas_running,replicas_desired,cpu_pct,mem_used_mib,mem_limit_mib,"
        "mem_pct,net_rx_mb,net_tx_mb,probe_url,probe_http_code,probe_latency_ms\n"
    )
    lines = [header]
    for elapsed, source, name, r_run, r_des, cpu in rows:
        lines.append(
            f"2026-12-29T10:00:00Z,{elapsed},{source},{name},{r_run},{r_des},{cpu},300,640,46.8,1,1,,,\n"
        )
    path.write_text("".join(lines), encoding="utf-8")


class PolicySchemaTests(unittest.TestCase):
    def setUp(self) -> None:
        self.policy = json.loads(POLICY_PATH.read_text(encoding="utf-8"))

    def test_required_keys_and_disjoint_service_lists(self) -> None:
        scalable = set(self.policy["scalable_services"])
        forbidden = set(self.policy["forbidden_stateful_services"])
        self.assertTrue(scalable)
        self.assertTrue(forbidden)
        self.assertEqual(scalable & forbidden, set())
        for stateful in ("postgres-books", "postgres-users", "postgres-readers", "postgres-lendings", "mongo-books", "rabbitmq"):
            self.assertIn(stateful, forbidden)

    def test_environment_bounds_respect_odsoft_minimum(self) -> None:
        for env_name in ("staging", "production"):
            env_cfg = self.policy["environments"][env_name]
            self.assertGreaterEqual(env_cfg["min_replicas"], 2)
            self.assertGreater(env_cfg["max_replicas"], env_cfg["min_replicas"])

    def test_hysteresis_deadband(self) -> None:
        up = self.policy["rules"]["scale_up"]
        down = self.policy["rules"]["scale_down"]
        self.assertLess(down["latency_p95_ms_lt"], up["latency_p95_ms_gt"])
        self.assertLess(down["cpu_avg_pct_lt"], up["cpu_avg_pct_gt"])
        self.assertLess(down["error_rate_pct_lte"], up["error_rate_pct_gt"])
        self.assertGreater(down["cooldown_s"], 0)
        self.assertGreater(up["cooldown_s"], 0)


class EvaluatorTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.ev = _load_evaluator()
        cls.policy = cls.ev.load_policy(POLICY_PATH)

    def test_scale_up_on_each_or_condition_with_median_aggregation(self) -> None:
        cases: list[tuple[str, list[dict[str, Any]]]] = [
            ("p95", [{"p95": 350}, {"p95": 340}, {"p95": 280}]),
            ("cpu", [{"p95": 220, "cpus": {"books-query": 82}}, {"p95": 210, "cpus": {"books-query": 76}}, {"p95": 215, "cpus": {"books-query": 50}}]),
            ("error", [{"p95": 220, "error_rate": 1.8}, {"p95": 220, "error_rate": 1.5}, {"p95": 220, "error_rate": 0.1}]),
            ("dropped", [{"p95": 220, "dropped": 12}, {"p95": 220, "dropped": 5}, {"p95": 220, "dropped": 0}]),
        ]
        for label, runs_kw in cases:
            with self.subTest(case=label), tempfile.TemporaryDirectory() as tmp:
                root = Path(tmp)
                dirs = [
                    _write_run_dir(root, f"r{i}", replicas={"books-query": 2}, **kw)
                    for i, kw in enumerate(runs_kw, start=1)
                ]
                dec = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=dirs)
                self.assertEqual(dec["action"], "scale_up")
                self.assertEqual(dec["current_replicas"], 2)
                self.assertEqual(dec["target_replicas"], 4)

    def test_auto_selects_bottleneck_by_cpu_then_operations(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            d_cpu = _write_run_dir(
                root, "cpu", p95=360, cpus={"books-query": 40.0, "authnusers": 84.5},
                replicas={"books-query": 2, "authnusers": 2},
            )
            dec_cpu = self.ev.evaluate_decision(self.policy, "staging", "auto", run_dirs=[d_cpu])
            self.assertEqual(dec_cpu["service"], "authnusers")
            self.assertEqual(dec_cpu["action"], "scale_up")

            d_ops = _write_run_dir(
                root, "ops", p95=360, cpus={}, replicas={"authnusers": 2},
                ops_p95={"op_get_book_ms": 110.0, "op_login_ms": 480.0},
            )
            dec_ops = self.ev.evaluate_decision(self.policy, "staging", "auto", run_dirs=[d_ops])
            self.assertEqual(dec_ops["service"], "authnusers")
            self.assertIn("op_login_ms", dec_ops["service_selection_reason"])

    def test_auto_scales_down_service_above_minimum_that_is_not_the_busiest(self) -> None:
        def decide(books: tuple[float, int], auth: tuple[float, int], **kwargs: Any) -> dict[str, Any]:
            with tempfile.TemporaryDirectory() as tmp:
                csv_path = Path(tmp) / "container-metrics.csv"
                rows = []
                for svc, (cpu, reps) in {"books-query": books, "authnusers": auth}.items():
                    rows.append((100.0, "docker_stats", f"lms-staging_{svc}.1.aaa", "1", "1", str(cpu)))
                    rows.append((100.0, "swarm_service", f"lms-staging_{svc}", str(reps), str(reps), ""))
                _write_metrics_csv(csv_path, rows)
                return self.ev.evaluate_decision(self.policy, "staging", "auto", metrics_csv=csv_path, **kwargs)

        idle = decide((12.0, 4), (45.0, 2))
        self.assertEqual((idle["service"], idle["action"], idle["target_replicas"]), ("books-query", "scale_down", 2))
        # Reforçar o gargalo vem antes de retirar réplicas a outro serviço
        busy = decide((12.0, 4), (85.0, 2))
        self.assertEqual((busy["service"], busy["action"]), ("authnusers", "scale_up"))
        # No mínimo de réplicas, ou com CPU acima do limiar de descida, não há nada a retirar
        self.assertEqual(decide((12.0, 2), (45.0, 2))["action"], "hold")
        self.assertEqual(decide((35.0, 4), (45.0, 2))["action"], "hold")
        # O candidato é o mesmo quando a ordem das CPU se inverte entre amostras (consecutive_breaches)
        self.assertEqual(decide((12.0, 4), (14.0, 4))["service"], decide((14.0, 4), (12.0, 4))["service"])

    def test_hold_in_hysteresis_deadband(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            d = _write_run_dir(
                Path(tmp), "deadband", p95=240.0, cpus={"books-query": 50.0},
                error_rate=0.1, dropped=0, replicas={"books-query": 2},
            )
            dec = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=[d])
            self.assertEqual(dec["action"], "hold")
            self.assertEqual(dec["target_replicas"], 2)

    def test_scale_down_and_logic(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            d_low = _write_run_dir(
                root, "low", p95=120.0, cpus={"books-query": 18.0},
                error_rate=0.0, dropped=0, replicas={"books-query": 4},
            )
            dec_low = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=[d_low])
            self.assertEqual(dec_low["action"], "scale_down")
            self.assertEqual(dec_low["target_replicas"], 2)

            # Apenas CPU baixa, mas p95 ainda na banda morta -> hold (lógica AND).
            d_mixed = _write_run_dir(
                root, "mixed", p95=220.0, cpus={"books-query": 18.0},
                error_rate=0.0, dropped=0, replicas={"books-query": 4},
            )
            dec_mixed = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=[d_mixed])
            self.assertEqual(dec_mixed["action"], "hold")

    def test_clamping_at_max_and_min_replicas(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            d_high = _write_run_dir(root, "high", p95=450.0, cpus={"books-query": 90.0}, replicas={"books-query": 4})
            dec_max = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=[d_high])
            self.assertEqual(dec_max["action"], "hold")
            self.assertTrue(dec_max["clamped"])
            self.assertEqual(dec_max["target_replicas"], 4)

            d_low = _write_run_dir(root, "low", p95=90.0, cpus={"books-query": 10.0}, replicas={"books-query": 2})
            dec_min = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=[d_low])
            self.assertEqual(dec_min["action"], "hold")
            self.assertTrue(dec_min["clamped"])
            self.assertEqual(dec_min["target_replicas"], 2)

    def test_cooldown_blocks_scaling(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            d = _write_run_dir(Path(tmp), "cd", p95=420.0, cpus={"books-query": 88.0}, replicas={"books-query": 2})
            dec = self.ev.evaluate_decision(
                self.policy, "staging", "books-query", run_dirs=[d],
                last_scale_epoch=1000.0, now_epoch=1030.0,
            )
            self.assertEqual(dec["action"], "hold")
            self.assertEqual(dec["candidate_action"], "scale_up")
            self.assertTrue(dec["cooldown_active"])
            self.assertAlmostEqual(dec["cooldown_remaining_s"], 30.0)

    def test_rolling_window_ignores_stale_samples(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            csv_path = Path(tmp) / "container-metrics.csv"
            _write_metrics_csv(csv_path, [
                # Amostras antigas (> 30s atrás) com CPU alta — devem ser ignoradas.
                (10.0, "docker_stats", "lms-staging_books-query.1.aaa", "1", "1", "95.0"),
                (20.0, "docker_stats", "lms-staging_books-query.1.aaa", "1", "1", "92.0"),
                # Janela recente (elapsed >= 70s) com CPU baixa -> scale_down.
                (80.0, "docker_stats", "lms-staging_books-query.1.aaa", "1", "1", "15.0"),
                (100.0, "docker_stats", "lms-staging_books-query.1.aaa", "1", "1", "20.0"),
                (100.0, "swarm_service", "lms-staging_books-query", "4", "4", ""),
            ])
            dec = self.ev.evaluate_decision(
                self.policy, "staging", "books-query", metrics_csv=csv_path, window_s=30.0
            )
            self.assertEqual(dec["input_mode"], "metrics_csv")
            self.assertEqual(dec["current_replicas"], 4)
            self.assertEqual(dec["observed_metrics"]["service_cpu_avg_pct"], 17.5)
            self.assertAlmostEqual(dec["observed_metrics"]["service_cpu_p95_pct"], 19.75)
            self.assertEqual(dec["observed_metrics"]["service_mem_avg_mib"], 300.0)
            self.assertEqual(dec["action"], "scale_down")
            self.assertEqual(dec["target_replicas"], 2)

    def test_run_dir_extracts_cpu_p95_and_mem_avg(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            d = _write_run_dir(
                Path(tmp), "mem", p95=240.0, cpus={"books-query": 55.0}, replicas={"books-query": 2}
            )
            dec = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=[d])
            self.assertEqual(dec["observed_metrics"]["service_cpu_avg_pct"], 55.0)
            self.assertEqual(dec["observed_metrics"]["service_cpu_p95_pct"], 60.0)
            self.assertEqual(dec["observed_metrics"]["service_mem_avg_mib"], 410.5)

    def test_rejects_stateful_services_with_exit_2_and_no_secret_leakage(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            d = _write_run_dir(Path(tmp), "sec", p95=400.0, cpus={"books-query": 85.0}, replicas={"books-query": 2})
            out_json = Path(tmp) / "dec.json"
            out_md = Path(tmp) / "dec.md"
            for stateful in ("postgres-books", "mongo-books", "rabbitmq"):
                res = subprocess.run(
                    [sys.executable, str(EVALUATOR_PATH), "--env", "staging", "--service", stateful, "--run-dir", str(d)],
                    capture_output=True, text=True, check=False,
                )
                self.assertEqual(res.returncode, 2, f"Expected exit 2 for {stateful}, got {res.returncode}")

            res_ok = subprocess.run(
                [
                    sys.executable, str(EVALUATOR_PATH), "--env", "staging", "--service", "books-query",
                    "--run-dir", str(d), "--out-json", str(out_json), "--out-md", str(out_md),
                ],
                capture_output=True, text=True, check=False,
            )
            self.assertEqual(res_ok.returncode, 0, res_ok.stderr)
            for p in (out_json, out_md):
                content = p.read_text(encoding="utf-8")
                self.assertNotIn("eyJ", content)
                self.assertNotIn("LMS_PASSWORD", content)


class ShellScriptTests(unittest.TestCase):
    def test_bash_syntax(self) -> None:
        for script in (SCALE_SH, LOOP_SH, CAMPAIGN_SH):
            res = subprocess.run([BASH, "-n", str(script)], capture_output=True, text=True, check=False)
            self.assertEqual(res.returncode, 0, f"bash -n falhou em {script}: {res.stderr}")

    def test_scale_service_dry_run_and_safeguards(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            out_up = Path(tmp) / "up.json"
            res = subprocess.run(
                [BASH, str(SCALE_SH), "--env", "staging", "--service", "books-query", "--replicas", "4", "--out-json", str(out_up), "--dry-run"],
                capture_output=True, text=True, check=False,
            )
            self.assertEqual(res.returncode, 0, res.stderr)
            payload = json.loads(out_up.read_text(encoding="utf-8"))
            self.assertEqual(payload["status"], "dry_run")
            self.assertEqual(payload["target_replicas"], 4)

            # --decision-json com scale_up
            dec_up = Path(tmp) / "dec_up.json"
            dec_up.write_text(json.dumps({"action": "scale_up", "service": "books-query", "target_replicas": 4, "reason": "p95 alto"}), encoding="utf-8")
            out_dec_up = Path(tmp) / "res_dec_up.json"
            res_du = subprocess.run(
                [BASH, str(SCALE_SH), "--env", "staging", "--decision-json", str(dec_up), "--out-json", str(out_dec_up), "--dry-run"],
                capture_output=True, text=True, check=False,
            )
            self.assertEqual(res_du.returncode, 0, res_du.stderr)
            self.assertEqual(json.loads(out_dec_up.read_text(encoding="utf-8"))["status"], "dry_run")

            # --decision-json com hold -> noop
            dec_hold = Path(tmp) / "dec_hold.json"
            dec_hold.write_text(json.dumps({"action": "hold", "service": "books-query", "target_replicas": 2, "reason": "banda morta"}), encoding="utf-8")
            out_hold = Path(tmp) / "res_hold.json"
            res_h = subprocess.run(
                [BASH, str(SCALE_SH), "--env", "staging", "--decision-json", str(dec_hold), "--out-json", str(out_hold), "--dry-run"],
                capture_output=True, text=True, check=False,
            )
            self.assertEqual(res_h.returncode, 0, res_h.stderr)
            self.assertEqual(json.loads(out_hold.read_text(encoding="utf-8"))["status"], "noop")

            # Rejeições (exit 2)
            for bad_args in (
                ["--env", "staging", "--service", "postgres-books", "--replicas", "2", "--dry-run"],
                ["--env", "staging", "--service", "books-query", "--replicas", "1", "--dry-run"],
                ["--env", "staging", "--service", "books-query", "--replicas", "8", "--dry-run"],
            ):
                res_bad = subprocess.run([BASH, str(SCALE_SH), *bad_args], capture_output=True, text=True, check=False)
                self.assertEqual(res_bad.returncode, 2, f"Esperado exit 2 para {bad_args}, obtido {res_bad.returncode}: {res_bad.stderr}")

    def test_autoscale_loop_and_campaign_dry_run_do_not_create_results(self) -> None:
        res_loop = subprocess.run(
            [BASH, str(LOOP_SH), "--env", "staging", "--service", "books-query", "--dry-run"],
            capture_output=True, text=True, check=False,
        )
        self.assertEqual(res_loop.returncode, 0, res_loop.stderr)

        with tempfile.TemporaryDirectory() as tmp:
            csv_path = Path(tmp) / "container-metrics.csv"
            _write_metrics_csv(csv_path, [
                (10.0, "docker_stats", "lms-staging_books-query.1.aaa", "1", "1", "85.0"),
                (20.0, "swarm_service", "lms-staging_books-query", "2", "2", ""),
            ])
            res_loop_csv = subprocess.run(
                [BASH, str(LOOP_SH), "--env", "staging", "--service", "books-query", "--metrics-csv", str(csv_path), "--dry-run"],
                capture_output=True, text=True, check=False,
            )
            self.assertEqual(res_loop_csv.returncode, 0, res_loop_csv.stderr)
            self.assertIn("action=scale_up svc=books-query 2->4", res_loop_csv.stdout)  # o passo é o da política

            res_step = subprocess.run(
                [BASH, str(LOOP_SH), "--env", "staging", "--service", "books-query", "--metrics-csv", str(csv_path), "--step", "1", "--dry-run"],
                capture_output=True, text=True, check=False,
            )
            self.assertEqual(res_step.returncode, 0, res_step.stderr)
            self.assertIn("action=scale_up svc=books-query 2->3", res_step.stdout)

        existed_before = CAMPAIGN_RESULTS_DIR.exists()
        res_camp = subprocess.run(
            [BASH, str(CAMPAIGN_SH), "--env", "staging", "--service", "books-query", "--dry-run"],
            capture_output=True, text=True, check=False,
        )
        self.assertEqual(res_camp.returncode, 0, res_camp.stderr)
        if not existed_before:
            self.assertFalse(CAMPAIGN_RESULTS_DIR.exists(), "run-scaling-campaign.sh --dry-run não pode criar results/.")

    def test_autoscale_loop_counts_samples_during_cooldown_without_acting(self) -> None:
        # O laço real, com uma política de cooldown curto e um scale-service.sh que só regista o que lhe pedem
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            shutil.copy(LOOP_SH, root / "autoscale-loop.sh")
            shutil.copy(EVALUATOR_PATH, root / "evaluate-scaling.py")
            policy = json.loads(POLICY_PATH.read_text(encoding="utf-8"))
            policy["rules"]["scale_up"].update(cooldown_s=1)
            policy["rules"]["scale_down"].update(cooldown_s=8, consecutive_breaches=2)
            (root / "policy.json").write_text(json.dumps(policy), encoding="utf-8")

            def metrics(name: str, cpu: str, replicas: str) -> None:
                _write_metrics_csv(root / name, [
                    (10.0, "docker_stats", "lms-staging_books-query.1.aaa", "1", "1", cpu),
                    (10.0, "swarm_service", "lms-staging_books-query", replicas, replicas, ""),
                ])

            metrics("metrics.csv", "85.0", "2")
            metrics("idle.csv", "10.0", "4")
            stub = root / "scale-service.sh"
            stub.write_bytes(
                b"#!/usr/bin/env bash\n"
                b'cd "$(dirname "$0")"\n'
                b'echo "$*" >> calls.txt\n'
                b"if [[ -f idle.csv ]]; then mv -f idle.csv metrics.csv; else touch stop; fi\n"
            )
            stub.chmod(0o755)

            res = subprocess.run(
                [
                    BASH, (root / "autoscale-loop.sh").as_posix(), "--service", "books-query",
                    "--policy", (root / "policy.json").as_posix(), "--metrics-csv", (root / "metrics.csv").as_posix(),
                    "--interval", "0", "--duration", "60", "--stop-file", (root / "stop").as_posix(),
                    "--log-dir", (root / "log").as_posix(),
                ],
                capture_output=True, text=True, encoding="utf-8", check=False,
            )
            self.assertEqual(res.returncode, 0, res.stderr)

            decisions = [json.loads(line) for line in (root / "log" / "autoscale-decisions.jsonl").read_text(encoding="utf-8").splitlines()]
            in_cooldown = [d for d in decisions if d["cooldown_active"] and d["candidate_action"] == "scale_down"]
            self.assertGreaterEqual(len(in_cooldown), 2, "O teste precisa de amostras durante o cooldown")
            self.assertEqual({d["action"] for d in in_cooldown}, {"hold"})
            # 2 amostras para subir, as do cooldown sem agir, e a primeira avaliação depois dele já desce
            self.assertEqual([d["action"] for d in decisions], ["scale_up"] * 2 + ["hold"] * len(in_cooldown) + ["scale_down"])
            calls = (root / "calls.txt").read_text(encoding="utf-8").splitlines()
            self.assertEqual(len(calls), 2)
            self.assertIn("--replicas 4", calls[0])
            self.assertIn("--replicas 2", calls[1])

    def test_campaign_production_and_baseline_dirs_dry_run(self) -> None:
        existed_before = CAMPAIGN_RESULTS_DIR.exists()
        res_prod = subprocess.run(
            [BASH, str(CAMPAIGN_SH), "--env", "production", "--service", "books-query", "--dry-run"],
            capture_output=True, text=True, check=False,
        )
        self.assertEqual(res_prod.returncode, 0, res_prod.stderr)
        self.assertIn("base_url=http://localhost:8400", res_prod.stdout)
        self.assertIn("filter=^lms-production_", res_prod.stdout)
        self.assertIn("replica_probe=false", res_prod.stdout)

        res_base = subprocess.run(
            [BASH, str(CAMPAIGN_SH), "--env", "staging", "--baseline-dirs", "/tmp/a, /tmp/b", "--dry-run"],
            capture_output=True, text=True, check=False,
        )
        self.assertEqual(res_base.returncode, 0, res_base.stderr)
        self.assertIn("A reutilizar 2 pasta(s) baseline", res_base.stdout)
        self.assertNotIn("baseline-2r_r1", res_base.stdout)

        if not existed_before:
            self.assertFalse(CAMPAIGN_RESULTS_DIR.exists(), "run-scaling-campaign.sh --dry-run não pode criar results/.")


if __name__ == "__main__":
    unittest.main()
