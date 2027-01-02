#!/usr/bin/env python3
"""Testes unitários e de contrato dos scripts de escalabilidade (ISSUE-28 / #57 — ODSOFT 3.5).

Usa apenas a biblioteca padrão de Python 3 (`unittest`).
Não requer Docker, Swarm nem `k6`.
"""

from __future__ import annotations

import copy
import importlib.util
import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from datetime import datetime, timezone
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


def _utc_now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def _write_metrics_csv(
    path: Path, rows: list[tuple[float, str, str, str, str, str]], when: str = "2026-12-29T10:00:00Z"
) -> None:
    header = (
        "timestamp_utc,elapsed_s,source,service_or_container,"
        "replicas_running,replicas_desired,cpu_pct,mem_used_mib,mem_limit_mib,"
        "mem_pct,net_rx_mb,net_tx_mb,probe_url,probe_http_code,probe_latency_ms\n"
    )
    lines = [header]
    for elapsed, source, name, r_run, r_des, cpu in rows:
        lines.append(
            f"{when},{elapsed},{source},{name},{r_run},{r_des},{cpu},300,640,46.8,1,1,,,\n"
        )
    path.write_text("".join(lines), encoding="utf-8")


def _write_host_cpu(path: Path, samples: list[tuple[str, float]]) -> None:
    lines = ["timestamp_utc,host_cpu_pct\n"] + [f"2026-12-29T{when}Z,{cpu}\n" for when, cpu in samples]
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

    def test_global_limit_allows_only_one_service_at_maximum(self) -> None:
        for env_name, env_cfg in self.policy["environments"].items():
            with self.subTest(env=env_name):
                one_at_max = env_cfg["max_replicas"] - env_cfg["min_replicas"]
                self.assertEqual(env_cfg["max_extra_replicas"], one_at_max)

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
        # Com o gargalo a precisar de reforço e o limite global atingido, retira primeiro as réplicas a mais...
        busy = decide((12.0, 4), (85.0, 2))
        self.assertEqual((busy["service"], busy["action"], busy["target_replicas"]), ("books-query", "scale_down", 2))
        self.assertIn("abre lugar para reforçar authnusers", busy["service_selection_reason"])
        # ...e, com o lugar livre, reforça o gargalo
        freed = decide((12.0, 2), (85.0, 2))
        self.assertEqual((freed["service"], freed["action"], freed["target_replicas"]), ("authnusers", "scale_up", 4))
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

    def test_scale_down_never_raises_a_service_below_the_minimum(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            d = _write_run_dir(Path(tmp), "r1", p95=90.0, cpus={"readers": 10.0}, replicas={"readers": 1})
            dec = self.ev.evaluate_decision(self.policy, "staging", "readers", run_dirs=[d])
            self.assertEqual((dec["action"], dec["current_replicas"], dec["target_replicas"]), ("hold", 1, 1))

    def test_global_limit_blocks_or_shortens_scale_up(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for books, action, target, blocked_by in ((4, "hold", 2, "max_extra_replicas"), (3, "scale_up", 3, None), (2, "scale_up", 4, None)):
                with self.subTest(books_query=books):
                    d = _write_run_dir(
                        root, f"b{books}", p95=420.0, cpus={"authnusers": 90.0, "books-query": 60.0},
                        replicas={"authnusers": 2, "books-query": books},
                    )
                    dec = self.ev.evaluate_decision(self.policy, "staging", "authnusers", run_dirs=[d])
                    self.assertEqual((dec["action"], dec["target_replicas"], dec["blocked_by"]), (action, target, blocked_by))

    def test_planned_scale_up_only_warns_about_a_full_host(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)

            policy = copy.deepcopy(self.policy)

            def decide(name: str, host: float | None, **kwargs: Any) -> dict[str, Any]:
                run = {"p95": 420.0, "cpus": {"authnusers": 90.0}, "replicas": {"authnusers": 2}, **kwargs}
                d = _write_run_dir(root, name, **run)
                # A medição é às 10:00:00; a amostra das 09:59 é do warm-up e não conta
                _write_metrics_csv(d / "container-metrics.csv", [(0.0, "swarm_service", "lms-staging_authnusers", "2", "2", "")])
                if host is not None:
                    _write_host_cpu(d / "host-cpu.csv", [("09:59:00", 5.0), ("10:00:00", host)])
                return self.ev.evaluate_decision(policy, "staging", "authnusers", run_dirs=[d])

            full = decide("full", 82.0)
            self.assertEqual((full["action"], full["target_replicas"], full["blocked_by"]), ("scale_up", 4, None))
            self.assertEqual(full["observed_metrics"]["host_cpu_avg_pct"], 82.0)
            self.assertTrue(any("82.00%" in w for w in full["warnings"]))
            self.assertIn("82.00%", self.ev.render_markdown(full))

            free = decide("free", 60.0)
            self.assertEqual((free["action"], free["target_replicas"], free["warnings"]), ("scale_up", 4, []))

            # Neste modo a CPU do host não decide nada: não ter o registo não merece aviso
            unknown = decide("unknown", None)
            self.assertEqual((unknown["action"], unknown["warnings"]), ("scale_up", []))

            # O host cheio só impede subir
            idle = decide("idle", 95.0, p95=90.0, cpus={"authnusers": 10.0}, replicas={"authnusers": 4})
            self.assertEqual((idle["action"], idle["target_replicas"]), ("scale_down", 2))

            # Uma política sem host_cpu_modes (a 1.0) recusa nos dois modos, como na campanha oficial
            policy["rules"]["scale_up"].pop("host_cpu_modes")
            old = decide("full-1.0", 82.0)
            self.assertEqual((old["action"], old["candidate_action"], old["blocked_by"]), ("hold", "scale_up", "host_cpu"))
            self.assertTrue(decide("unknown-1.0", None)["warnings"])

    def test_policy_on_the_official_campaign_data(self) -> None:
        campaigns = PROJETO2_DIR / "campaigns"
        for folder, expected in (
            (campaigns / "load" / "results" / "20261230-234758_staging-peak_r", ("hold", 2)),
            (campaigns / "scaling" / "results" / "20270101-182453_c-scale_staging" / "baseline-2r_r", ("scale_up", 4)),
        ):
            with self.subTest(runs=folder.name):
                runs = [folder.with_name(f"{folder.name}{r}") for r in (1, 2, 3)]
                dec = self.ev.evaluate_decision(self.policy, "staging", run_dirs=runs)
                self.assertEqual((dec["service"], dec["action"], dec["target_replicas"]), ("authnusers", *expected))

    def test_loop_does_not_decide_on_stale_metrics(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            csv_path = Path(tmp) / "container-metrics.csv"
            _write_metrics_csv(csv_path, [
                (100.0, "docker_stats", "lms-staging_authnusers.1.aaa", "1", "1", "90.0"),
                (100.0, "swarm_service", "lms-staging_authnusers", "2", "2", ""),
            ])
            last = datetime(2026, 12, 29, 10, 0, 0, tzinfo=timezone.utc).timestamp()

            def decide(now: float | None) -> dict[str, Any]:
                return self.ev.evaluate_decision(self.policy, "staging", "authnusers", metrics_csv=csv_path, now_epoch=now)

            limit = float(self.policy["max_sample_age_s"])
            self.assertEqual(decide(last + limit)["action"], "scale_up")
            stale = decide(last + limit + 1)
            # Nem a ação nem a candidata: a amostra não pode contar para as amostras seguidas do laço
            self.assertEqual((stale["action"], stale["candidate_action"], stale["blocked_by"]), ("hold", "hold", "stale_metrics"))
            self.assertEqual(stale["target_replicas"], 2)
            self.assertTrue(stale["warnings"])
            # Sem hora atual é a análise de um CSV arquivado
            self.assertEqual(decide(None)["action"], "scale_up")

    def test_scale_up_needs_free_host_cpu_in_rolling_window(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            csv_path = Path(tmp) / "container-metrics.csv"
            _write_metrics_csv(csv_path, [
                (100.0, "docker_stats", "lms-staging_authnusers.1.aaa", "1", "1", "90.0"),
                (100.0, "swarm_service", "lms-staging_authnusers", "2", "2", ""),
            ])

            def decide(samples: list[tuple[str, float]]) -> dict[str, Any]:
                # Ao lado do CSV das métricas, é encontrado sem ser indicado
                _write_host_cpu(Path(tmp) / "host-cpu.csv", samples)
                return self.ev.evaluate_decision(self.policy, "staging", "authnusers", metrics_csv=csv_path)

            # Só contam os 30 s antes da última amostra (10:00:00)
            self.assertEqual(decide([("09:59:00", 20.0), ("09:59:40", 88.0), ("09:59:55", 92.0)])["blocked_by"], "host_cpu")
            self.assertEqual(decide([("09:59:00", 99.0), ("09:59:55", 60.0)])["action"], "scale_up")
            # Um coletor que parou não é prova de folga
            stale = decide([("09:50:00", 10.0)])
            self.assertIsNone(stale["observed_metrics"]["host_cpu_avg_pct"])
            self.assertTrue(stale["warnings"])

            other = Path(tmp) / "other.csv"
            _write_host_cpu(other, [("09:59:55", 90.0)])
            dec = self.ev.evaluate_decision(self.policy, "staging", "authnusers", metrics_csv=csv_path, host_cpu_csv=other)
            self.assertEqual(dec["blocked_by"], "host_cpu")

    def test_scale_down_cooldown_counts_from_the_decision(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            low = _write_run_dir(root, "low", p95=90.0, cpus={"books-query": 10.0}, replicas={"books-query": 4})
            high = _write_run_dir(root, "high", p95=420.0, cpus={"books-query": 90.0}, replicas={"books-query": 2})
            # Decidida aos 1000 s, pronta aos 1100 s
            times = {"last_decision_epoch": 1000.0, "last_scale_epoch": 1100.0}
            early = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=[low], now_epoch=1110.0, **times)
            self.assertEqual((early["action"], early["cooldown_remaining_s"]), ("hold", 10.0))
            down = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=[low], now_epoch=1121.0, **times)
            self.assertEqual(down["action"], "scale_down")
            # A subida continua a contar desde que as réplicas ficaram prontas
            up = self.ev.evaluate_decision(self.policy, "staging", "books-query", run_dirs=[high], now_epoch=1121.0, **times)
            self.assertEqual((up["action"], up["cooldown_remaining_s"]), ("hold", 39.0))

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
            ], _utc_now())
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

    def _run_loop(self, down_cooldown_s: int, scale_up_takes_s: int) -> tuple[list[dict[str, Any]], list[str]]:
        """O laço real, com cooldowns curtos e um scale-service.sh que só regista o que lhe pedem.

        A carga é alta até à subida e baixa depois dela. Devolve as decisões e as chamadas ao scale-service.sh.
        """
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            shutil.copy(LOOP_SH, root / "autoscale-loop.sh")
            shutil.copy(EVALUATOR_PATH, root / "evaluate-scaling.py")
            policy = json.loads(POLICY_PATH.read_text(encoding="utf-8"))
            policy["max_sample_age_s"] = 600  # os CSV são escritos uma só vez, no início
            policy["rules"]["scale_up"].update(cooldown_s=1)
            policy["rules"]["scale_down"].update(cooldown_s=down_cooldown_s, consecutive_breaches=2)
            (root / "policy.json").write_text(json.dumps(policy), encoding="utf-8")

            def metrics(name: str, cpu: str, replicas: str) -> None:
                _write_metrics_csv(root / name, [
                    (10.0, "docker_stats", "lms-staging_books-query.1.aaa", "1", "1", cpu),
                    (10.0, "swarm_service", "lms-staging_books-query", replicas, replicas, ""),
                ], _utc_now())

            metrics("metrics.csv", "85.0", "2")
            metrics("idle.csv", "10.0", "4")
            stub = root / "scale-service.sh"
            stub.write_bytes(
                b"#!/usr/bin/env bash\n"
                b'cd "$(dirname "$0")"\n'
                b'echo "$*" >> calls.txt\n'
                b"if [[ -f idle.csv ]]; then sleep %d; mv -f idle.csv metrics.csv; else touch stop; fi\n" % scale_up_takes_s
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
            log = (root / "log" / "autoscale-decisions.jsonl").read_text(encoding="utf-8")
            return [json.loads(line) for line in log.splitlines()], (root / "calls.txt").read_text(encoding="utf-8").splitlines()

    def test_autoscale_loop_counts_samples_during_cooldown_without_acting(self) -> None:
        decisions, calls = self._run_loop(down_cooldown_s=8, scale_up_takes_s=0)
        in_cooldown = [d for d in decisions if d["cooldown_active"] and d["candidate_action"] == "scale_down"]
        self.assertGreaterEqual(len(in_cooldown), 2, "O teste precisa de amostras durante o cooldown")
        self.assertEqual({d["action"] for d in in_cooldown}, {"hold"})
        # 2 amostras para subir, as do cooldown sem agir, e a primeira avaliação depois dele já desce
        self.assertEqual([d["action"] for d in decisions], ["scale_up"] * 2 + ["hold"] * len(in_cooldown) + ["scale_down"])
        self.assertEqual(len(calls), 2)
        self.assertIn("--replicas 4", calls[0])
        self.assertIn("--replicas 2", calls[1])

    def test_autoscale_loop_counts_the_start_of_replicas_as_cooldown(self) -> None:
        # As réplicas demoram mais a ficar prontas do que o cooldown: a descida só espera pelas amostras seguidas
        decisions, calls = self._run_loop(down_cooldown_s=5, scale_up_takes_s=6)
        self.assertEqual([d["action"] for d in decisions], ["scale_up"] * 2 + ["scale_down"] * 2)
        self.assertEqual(len(calls), 2)

    def test_autoscale_loop_survives_a_failed_scale(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            shutil.copy(LOOP_SH, root / "autoscale-loop.sh")
            shutil.copy(EVALUATOR_PATH, root / "evaluate-scaling.py")
            policy = json.loads(POLICY_PATH.read_text(encoding="utf-8"))
            policy["max_sample_age_s"] = 600
            policy["rules"]["scale_up"].update(cooldown_s=2)
            (root / "policy.json").write_text(json.dumps(policy), encoding="utf-8")
            _write_metrics_csv(root / "metrics.csv", [
                (10.0, "docker_stats", "lms-staging_books-query.1.aaa", "1", "1", "85.0"),
                (10.0, "swarm_service", "lms-staging_books-query", "2", "2", ""),
            ], _utc_now())
            # A 1.ª escala falha; a 2.ª passa e manda parar
            stub = root / "scale-service.sh"
            stub.write_bytes(
                b"#!/usr/bin/env bash\n"
                b'cd "$(dirname "$0")"\n'
                b'echo "$*" >> calls.txt\n'
                b'if [[ "$(wc -l < calls.txt)" -eq 1 ]]; then exit 3; fi\n'
                b"touch stop\n"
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
            self.assertEqual(len((root / "calls.txt").read_text(encoding="utf-8").splitlines()), 2, res.stderr)
            self.assertIn("exit=3", res.stderr)
            self.assertEqual(res.returncode, 1, "A falha tem de chegar a quem lançou o laço")
            # Entre as duas há cooldown: o pedido falhado não se repete logo a seguir
            log = (root / "log" / "autoscale-decisions.jsonl").read_text(encoding="utf-8")
            self.assertTrue(any(json.loads(line)["cooldown_active"] for line in log.splitlines()))

    def test_scale_service_enforces_global_limit_with_swarm_replicas(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            stub = root / "docker"
            stub.write_bytes(
                b"#!/usr/bin/env bash\n"
                b'echo "$*" >> "$(dirname "$0")/docker-calls.txt"\n'
                b'case "$1 $2" in\n'
                b'  "stack ls") echo lms-staging ;;\n'
                b'  "service ls") printf "%s\\n" "lms-staging_books-query 4/4" "lms-staging_authnusers 2/2" "lms-staging_readers 1/1" "lms-staging_rabbitmq 1/1" ;;\n'
                b"  *) exit 1 ;;\n"
                b"esac\n"
            )
            stub.chmod(0o755)
            env = {**os.environ, "PATH": str(root) + os.pathsep + os.environ["PATH"]}
            res = subprocess.run(
                [BASH, str(SCALE_SH), "--env", "staging", "--service", "authnusers", "--replicas", "3"],
                capture_output=True, text=True, encoding="utf-8", check=False, env=env,
            )
            self.assertEqual(res.returncode, 2, res.stdout + res.stderr)
            self.assertIn("3 réplicas acima do mínimo (máximo 2)", res.stderr)
            self.assertNotIn("service scale", (root / "docker-calls.txt").read_text(encoding="utf-8"))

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
