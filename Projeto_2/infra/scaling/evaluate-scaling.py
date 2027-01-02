#!/usr/bin/env python3
"""Avaliador declarativo de decisões de escalabilidade (ISSUE-28 / #57 — ODSOFT 3.5).

Usa apenas a biblioteca padrão de Python 3.8+ (zero dependências externas).
Suporta dois modos de entrada:
  1) Pós-campanha (`--run-dir <dir>` repetível): agrega `summary.json` (e opcionalmente
     `operations-summary.json`) gerados pela `ISSUE-25` (`#54`) via mediana.
  2) Janela deslizante (`--metrics-csv <csv> --window-s 30`): analisa as amostras mais
     recentes de `container-metrics.csv` para integração com `autoscale-loop.sh` (`ISSUE-26`).

Nos dois modos, um `host-cpu.csv` na mesma pasta (campaigns/elasticity/host_cpu.py) dá a CPU total da máquina. A
política diz em que modos ela pode recusar a subida (`host_cpu_modes`): no laço, as réplicas novas arrancam a meio do
pico e tiram CPU às que já lá estão (#55); numa decisão planeada arrancam antes dele, e o host cheio só gera um aviso (#57).

Nunca grava nem imprime segredos, credenciais ou tokens JWT.
"""

from __future__ import annotations

import argparse
import csv
import json
import statistics
import sys
import time
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Any

DEFAULT_POLICY_PATH = Path(__file__).resolve().parent / "policy.json"


class PolicyValidationError(ValueError):
    """Erro de validação de serviço ou política (mapeado para exit code 2)."""


def load_policy(policy_path: Path) -> dict[str, Any]:
    if not policy_path.is_file():
        raise FileNotFoundError(f"Política não encontrada: {policy_path}")
    data = json.loads(policy_path.read_text(encoding="utf-8"))
    for key in ("scalable_services", "forbidden_stateful_services", "environments", "rules"):
        if key not in data:
            raise PolicyValidationError(f"Chave obrigatória ausente em policy.json: {key}")
    return data


def validate_service(policy: dict[str, Any], service: str) -> None:
    if service == "auto":
        return
    forbidden = set(policy.get("forbidden_stateful_services", []))
    scalable = set(policy.get("scalable_services", []))
    if service in forbidden:
        raise PolicyValidationError(
            f"Serviço stateful '{service}' é proibido de escalar (replicas=1 fixo em stack.yml)."
        )
    if service not in scalable:
        raise PolicyValidationError(
            f"Serviço '{service}' não está na lista de serviços escaláveis: {sorted(scalable)}."
        )


def _safe_float(val: Any) -> float | None:
    if val is None or isinstance(val, bool):
        return None
    if isinstance(val, (int, float)):
        return float(val)
    text = str(val).strip()
    if not text:
        return None
    try:
        return float(text)
    except ValueError:
        return None


def _safe_int(val: Any) -> int | None:
    num = _safe_float(val)
    return int(round(num)) if num is not None else None


def _median_or_none(values: list[float]) -> float | None:
    return round(float(statistics.median(values)), 3) if values else None


def _percentile(values: list[float], pct: float) -> float | None:
    if not values:
        return None
    ordered = sorted(values)
    if len(ordered) == 1:
        return round(float(ordered[0]), 3)
    pos = (len(ordered) - 1) * (pct / 100.0)
    lo = int(pos)
    hi = min(lo + 1, len(ordered) - 1)
    frac = pos - lo
    return round(float(ordered[lo] + (ordered[hi] - ordered[lo]) * frac), 3)


def _match_service_for_container(container_name: str, stack: str, scalable: list[str]) -> str | None:
    """Extrai o nome do serviço escalável a partir de `${stack}_${svc}.<slot>.<id>`."""
    prefix = f"{stack}_"
    remainder = container_name[len(prefix):] if container_name.startswith(prefix) else container_name
    # Ordena por comprimento decrescente para evitar falsos prefixos.
    for svc in sorted(scalable, key=len, reverse=True):
        if remainder == svc or remainder.startswith(f"{svc}.") or remainder.startswith(f"{svc}-"):
            return svc
    return None


def _instant(text: Any) -> datetime | None:
    try:
        return datetime.fromisoformat(str(text).strip().replace("Z", "+00:00"))
    except ValueError:
        return None


def _host_cpu_avg(host_csv: Path, start: datetime | None, end: datetime | None) -> float | None:
    """CPU média do host entre dois instantes. None se não houver amostras: um coletor parado não conta como folga."""
    if not host_csv.is_file():
        return None
    values: list[float] = []
    with host_csv.open("r", encoding="utf-8", newline="") as fh:
        for row in csv.DictReader(fh):
            when, value = _instant(row.get("timestamp_utc")), _safe_float(row.get("host_cpu_pct"))
            if when is None or value is None:
                continue
            if (start is None or when >= start) and (end is None or when <= end):
                values.append(value)
    return round(float(statistics.fmean(values)), 3) if values else None


def _measured_interval(run_dir: Path) -> tuple[datetime | None, datetime | None]:
    """Primeira e última amostra de container-metrics.csv: a janela de medição, sem o warm-up."""
    metrics = run_dir / "container-metrics.csv"
    if not metrics.is_file():
        return None, None
    with metrics.open("r", encoding="utf-8", newline="") as fh:
        instants = [t for row in csv.DictReader(fh) if (t := _instant(row.get("timestamp_utc"))) is not None]
    return (min(instants), max(instants)) if instants else (None, None)


def _extract_from_run_dirs(
    run_dirs: list[Path],
    stack: str,
    scalable: list[str],
    op_to_service: dict[str, str],
) -> dict[str, Any]:
    lat_p95_vals: list[float] = []
    lat_p99_vals: list[float] = []
    throughput_vals: list[float] = []
    error_vals: list[float] = []
    dropped_vals: list[float] = []

    service_cpu_samples: dict[str, list[float]] = {}
    service_cpu_p95_samples: dict[str, list[float]] = {}
    service_mem_samples: dict[str, list[float]] = {}
    service_replicas: dict[str, list[float]] = {}
    op_p95_samples: dict[str, list[float]] = {}
    host_cpu_vals: list[float] = []
    sources_used: list[str] = []

    for rdir in run_dirs:
        summary_path = rdir / "summary.json"
        if not summary_path.is_file():
            raise FileNotFoundError(f"Ficheiro summary.json não encontrado em: {rdir}")
        sources_used.append(str(rdir))
        summary = json.loads(summary_path.read_text(encoding="utf-8"))

        k6 = summary.get("k6") or {}
        if isinstance(k6, dict):
            v = _safe_float(k6.get("latency_p95_ms"))
            if v is not None:
                lat_p95_vals.append(v)
            v = _safe_float(k6.get("latency_p99_ms"))
            if v is not None:
                lat_p99_vals.append(v)
            v = _safe_float(k6.get("throughput_rps"))
            if v is not None:
                throughput_vals.append(v)
            v = _safe_float(k6.get("error_rate_pct"))
            if v is not None:
                error_vals.append(v)
            v = _safe_float(k6.get("dropped_iterations"))
            if v is not None:
                dropped_vals.append(v)

        telemetry = summary.get("telemetry") or {}
        containers = telemetry.get("containers") or {}
        if isinstance(containers, dict):
            per_run_cpu: dict[str, list[float]] = {}
            per_run_cpu_p95: dict[str, list[float]] = {}
            per_run_mem: dict[str, list[float]] = {}
            for cname, cdata in containers.items():
                if not isinstance(cdata, dict):
                    continue
                svc = _match_service_for_container(cname, stack, scalable)
                if not svc:
                    continue
                cpu = _safe_float(cdata.get("cpu_avg_pct"))
                if cpu is not None:
                    per_run_cpu.setdefault(svc, []).append(cpu)
                cpu_p95 = _safe_float(cdata.get("cpu_p95_pct"))
                if cpu_p95 is not None:
                    per_run_cpu_p95.setdefault(svc, []).append(cpu_p95)
                mem = _safe_float(cdata.get("mem_avg_mib"))
                if mem is not None:
                    per_run_mem.setdefault(svc, []).append(mem)
            for svc, cpus in per_run_cpu.items():
                service_cpu_samples.setdefault(svc, []).append(float(statistics.fmean(cpus)))
            for svc, cpu_p95s in per_run_cpu_p95.items():
                service_cpu_p95_samples.setdefault(svc, []).append(float(statistics.fmean(cpu_p95s)))
            for svc, mems in per_run_mem.items():
                service_mem_samples.setdefault(svc, []).append(float(statistics.fmean(mems)))

        swarm_services = telemetry.get("swarm_services") or {}
        if isinstance(swarm_services, dict):
            for sname, sdata in swarm_services.items():
                if not isinstance(sdata, dict):
                    continue
                svc = _match_service_for_container(sname, stack, scalable)
                des = _safe_float(sdata.get("replicas_desired_max"))
                if des is None:
                    des = _safe_float(sdata.get("replicas_running_max"))
                if svc and des is not None:
                    service_replicas.setdefault(svc, []).append(des)

        host_cpu = _host_cpu_avg(rdir / "host-cpu.csv", *_measured_interval(rdir))
        if host_cpu is not None:
            host_cpu_vals.append(host_cpu)

        ops_path = rdir / "operations-summary.json"
        if ops_path.is_file():
            ops_payload = json.loads(ops_path.read_text(encoding="utf-8"))
            for op in ops_payload.get("operations", []):
                if not isinstance(op, dict):
                    continue
                metric = op.get("metric")
                p95 = _safe_float(op.get("p95_ms"))
                if metric in op_to_service and p95 is not None:
                    op_p95_samples.setdefault(metric, []).append(p95)

    service_cpu_avg = {svc: _median_or_none(vals) for svc, vals in sorted(service_cpu_samples.items())}
    service_cpu_p95 = {svc: _median_or_none(vals) for svc, vals in sorted(service_cpu_p95_samples.items())}
    service_mem_avg = {svc: _median_or_none(vals) for svc, vals in sorted(service_mem_samples.items())}
    op_p95_medians = {m: _median_or_none(vals) for m, vals in sorted(op_p95_samples.items())}
    inferred_replicas = {svc: _safe_int(statistics.median(vals)) for svc, vals in sorted(service_replicas.items())}

    return {
        "mode": "run_dir",
        "sources": sources_used,
        "runs_count": len(run_dirs),
        "window_s": None,
        "samples_in_window": len(run_dirs),
        "latency_p95_ms": _median_or_none(lat_p95_vals),
        "latency_p99_ms": _median_or_none(lat_p99_vals),
        "throughput_rps": _median_or_none(throughput_vals),
        "error_rate_pct": _median_or_none(error_vals),
        "dropped_iterations": _safe_int(statistics.median(dropped_vals)) if dropped_vals else None,
        "service_cpu_avg_pct": service_cpu_avg,
        "service_cpu_p95_pct": service_cpu_p95,
        "service_mem_avg_mib": service_mem_avg,
        "operation_p95_ms": op_p95_medians,
        "host_cpu_avg_pct": _median_or_none(host_cpu_vals),
        "inferred_replicas": inferred_replicas,
    }


def _extract_from_metrics_csv(
    csv_path: Path,
    stack: str,
    scalable: list[str],
    window_s: float,
    host_cpu_csv: Path | None = None,
) -> dict[str, Any]:
    if not csv_path.is_file():
        raise FileNotFoundError(f"Ficheiro container-metrics.csv não encontrado: {csv_path}")

    rows: list[dict[str, str]] = []
    with csv_path.open("r", encoding="utf-8", newline="") as fh:
        reader = csv.DictReader(fh)
        for row in reader:
            rows.append(row)

    elapsed_vals = [v for r in rows if (v := _safe_float(r.get("elapsed_s"))) is not None]
    if elapsed_vals:
        max_elapsed = max(elapsed_vals)
        cutoff = max(0.0, max_elapsed - max(0.0, window_s))
        window_rows = [
            r for r in rows
            if (e := _safe_float(r.get("elapsed_s"))) is not None and e >= cutoff
        ]
    else:
        window_rows = rows

    service_cpu_samples: dict[str, list[float]] = {}
    service_mem_samples: dict[str, list[float]] = {}
    service_replicas: dict[str, list[int]] = {}
    probe_latencies: list[float] = []
    probe_errors = 0
    probe_total = 0

    for row in window_rows:
        source = (row.get("source") or "").strip()
        name = (row.get("service_or_container") or "").strip()
        if source == "docker_stats":
            svc = _match_service_for_container(name, stack, scalable)
            if not svc:
                continue
            cpu = _safe_float(row.get("cpu_pct"))
            if cpu is not None:
                service_cpu_samples.setdefault(svc, []).append(cpu)
            mem = _safe_float(row.get("mem_used_mib"))
            if mem is not None:
                service_mem_samples.setdefault(svc, []).append(mem)
        elif source == "swarm_service":
            svc = _match_service_for_container(name, stack, scalable)
            des = _safe_int(row.get("replicas_desired"))
            if des is None:
                des = _safe_int(row.get("replicas_running"))
            if svc and des is not None:
                service_replicas.setdefault(svc, []).append(des)
        elif source == "http_probe":
            code = _safe_int(row.get("probe_http_code"))
            lat = _safe_float(row.get("probe_latency_ms"))
            if code is not None:
                probe_total += 1
                if code >= 400 or code == 0:
                    probe_errors += 1
            if lat is not None:
                probe_latencies.append(lat)

    service_cpu_avg = {
        svc: round(float(statistics.fmean(vals)), 3)
        for svc, vals in sorted(service_cpu_samples.items())
    }
    service_cpu_p95 = {
        svc: _percentile(vals, 95.0)
        for svc, vals in sorted(service_cpu_samples.items())
    }
    service_mem_avg = {
        svc: round(float(statistics.fmean(vals)), 3)
        for svc, vals in sorted(service_mem_samples.items())
    }
    inferred_replicas = {
        svc: vals[-1]
        for svc, vals in sorted(service_replicas.items())
    }

    error_rate_pct = None
    if probe_total > 0:
        error_rate_pct = round(probe_errors / probe_total * 100.0, 3)

    instants = [t for r in rows if (t := _instant(r.get("timestamp_utc"))) is not None]
    host_cpu = None
    last_sample_epoch = None
    if instants:
        end = max(instants)
        last_sample_epoch = end.timestamp()
        host_cpu = _host_cpu_avg(
            host_cpu_csv or csv_path.parent / "host-cpu.csv", end - timedelta(seconds=max(0.0, window_s)), end
        )

    return {
        "mode": "metrics_csv",
        "last_sample_epoch": last_sample_epoch,
        "sources": [str(csv_path)],
        "runs_count": None,
        "window_s": window_s,
        "samples_in_window": len(window_rows),
        "latency_p95_ms": None,
        "latency_p99_ms": None,
        "throughput_rps": None,
        "error_rate_pct": error_rate_pct,
        "dropped_iterations": None,
        "probe_latency_max_ms": round(max(probe_latencies), 3) if probe_latencies else None,
        "service_cpu_avg_pct": service_cpu_avg,
        "service_cpu_p95_pct": service_cpu_p95,
        "service_mem_avg_mib": service_mem_avg,
        "operation_p95_ms": {},
        "host_cpu_avg_pct": host_cpu,
        "inferred_replicas": inferred_replicas,
    }


def _scale_up_reasons(service: str, extracted: dict[str, Any], up_rule: dict[str, Any]) -> list[str]:
    """Limiares de scale_up violados (lógica OR: basta um)."""
    reasons: list[str] = []
    lat_p95 = extracted.get("latency_p95_ms")
    svc_cpu = (extracted.get("service_cpu_avg_pct") or {}).get(service)
    err_rate = extracted.get("error_rate_pct")
    dropped = extracted.get("dropped_iterations")
    if lat_p95 is not None and lat_p95 > float(up_rule["latency_p95_ms_gt"]):
        reasons.append(f"p95={lat_p95:.2f} ms > {float(up_rule['latency_p95_ms_gt']):.2f} ms")
    if svc_cpu is not None and svc_cpu > float(up_rule["cpu_avg_pct_gt"]):
        reasons.append(f"cpu_avg({service})={svc_cpu:.2f}% > {float(up_rule['cpu_avg_pct_gt']):.2f}%")
    if err_rate is not None and err_rate > float(up_rule["error_rate_pct_gt"]):
        reasons.append(f"error_rate={err_rate:.2f}% > {float(up_rule['error_rate_pct_gt']):.2f}%")
    if dropped is not None and dropped > int(up_rule["dropped_iterations_gt"]):
        reasons.append(f"dropped_iterations={dropped} > {int(up_rule['dropped_iterations_gt'])}")
    return reasons


def _extra_replicas(replicas: dict[str, Any], min_replicas: int) -> int:
    """Réplicas acima do mínimo, somadas por todos os serviços escaláveis."""
    return sum(max(0, int(n) - min_replicas) for n in replicas.values() if n is not None)


def _host_cpu_limit(policy: dict[str, Any], mode: str) -> float | None:
    """CPU máxima do host para subir neste modo. Sem `host_cpu_modes` (política 1.0) vale em todos."""
    up_rule = policy["rules"]["scale_up"]
    modes = up_rule.get("host_cpu_modes")
    return None if modes is not None and mode not in modes else _safe_float(up_rule.get("host_cpu_avg_pct_max"))


def _scale_up_block(
    service: str, current_replicas: int, extracted: dict[str, Any], policy: dict[str, Any], env_cfg: dict[str, Any]
) -> tuple[str | None, str, int | None]:
    """O que impede reforçar o serviço: (regra, explicação, réplicas que ainda cabem no ambiente)."""
    host_cpu = extracted.get("host_cpu_avg_pct")
    host_max = _host_cpu_limit(policy, extracted["mode"])
    if host_cpu is not None and host_max is not None and host_cpu > host_max:
        return "host_cpu", f"CPU do host={host_cpu:.2f}% > {host_max:.2f}%; réplicas novas tirariam CPU às atuais", None
    limit = env_cfg.get("max_extra_replicas")
    if limit is None:
        return None, "", None
    replicas = {**(extracted.get("inferred_replicas") or {}), service: current_replicas}
    extra = _extra_replicas(replicas, int(env_cfg["min_replicas"]))
    room = int(limit) - extra
    if room <= 0:
        return "max_extra_replicas", f"o ambiente já tem {extra} réplicas acima do mínimo (máximo {int(limit)})", 0
    return None, "", room


def _select_target_service(
    requested_service: str,
    extracted: dict[str, Any],
    policy: dict[str, Any],
    env_cfg: dict[str, Any],
    find_idle: bool = True,
) -> tuple[str, str]:
    if requested_service != "auto":
        return requested_service, f"serviço indicado explicitamente ({requested_service})"

    cpu_map: dict[str, float | None] = extracted.get("service_cpu_avg_pct") or {}
    valid_cpus = [(svc, val) for svc, val in cpu_map.items() if val is not None]
    if valid_cpus:
        best_svc, best_cpu = max(valid_cpus, key=lambda item: (item[1], item[0] == env_cfg["default_target_service"]))
        # O serviço com mais CPU só interessa para subir. Se não há nada a reforçar, procura o que tem réplicas a mais;
        # caso contrário, um serviço já escalado que não fosse o mais carregado nunca voltaria ao mínimo.
        # Faz o mesmo quando o gargalo precisa de reforço mas não há lugar para ele: retirar as réplicas a mais abre-o.
        # A ordem não depende da CPU, para o candidato não mudar a cada amostra e reiniciar o consecutive_breaches.
        replicas = extracted.get("inferred_replicas") or {}
        needs_more = bool(_scale_up_reasons(best_svc, extracted, policy["rules"]["scale_up"]))
        best_replicas = int(replicas.get(best_svc) or env_cfg["min_replicas"])
        blocked = needs_more and _scale_up_block(best_svc, best_replicas, extracted, policy, env_cfg)[0] is not None
        if find_idle and (not needs_more or blocked):
            max_cpu = float(policy["rules"]["scale_down"]["cpu_avg_pct_lt"])
            excess = {
                svc: int(replicas[svc]) - int(env_cfg["min_replicas"])
                for svc, val in valid_cpus
                if val < max_cpu and replicas.get(svc) is not None and not (blocked and svc == best_svc)
            }
            idle = [(extra, svc) for svc, extra in excess.items() if extra > 0]
            if idle:
                _, idle_svc = max(idle)
                return idle_svc, (
                    f"réplicas acima do mínimo com CPU baixa ({idle_svc}: {int(replicas[idle_svc])} réplicas, "
                    f"{cpu_map[idle_svc]:.2f}%)"
                    + (f"; abre lugar para reforçar {best_svc}" if blocked else "")
                )
        return best_svc, f"gargalo selecionado por maior CPU média ({best_svc}: {best_cpu:.2f}%)"

    op_map: dict[str, float | None] = extracted.get("operation_p95_ms") or {}
    op_to_svc: dict[str, str] = policy.get("operation_to_service_map", {})
    valid_ops = [(op, val) for op, val in op_map.items() if val is not None and op in op_to_svc]
    if valid_ops:
        best_op, best_p95 = max(valid_ops, key=lambda item: item[1])
        svc = op_to_svc[best_op]
        return svc, f"gargalo selecionado por maior p95 de operação ({best_op}: {best_p95:.2f} ms -> {svc})"

    fallback = str(env_cfg.get("default_target_service", "books-query"))
    return fallback, f"fallback para default_target_service ({fallback}; sem telemetria por serviço)"


def evaluate_decision(
    policy: dict[str, Any],
    env_name: str,
    requested_service: str = "auto",
    run_dirs: list[Path] | None = None,
    metrics_csv: Path | None = None,
    window_s: float = 30.0,
    current_replicas: int | None = None,
    last_scale_epoch: float | None = None,
    now_epoch: float | None = None,
    step_override: int | None = None,
    last_decision_epoch: float | None = None,
    host_cpu_csv: Path | None = None,
) -> dict[str, Any]:
    envs = policy.get("environments", {})
    if env_name not in envs:
        raise PolicyValidationError(f"Ambiente inválido '{env_name}'. Esperado: {sorted(envs)}.")
    validate_service(policy, requested_service)

    if not run_dirs and not metrics_csv:
        raise PolicyValidationError("Fornece pelo menos --run-dir ou --metrics-csv.")
    if run_dirs and metrics_csv:
        raise PolicyValidationError("Usa --run-dir OU --metrics-csv (não ambos em simultâneo).")
    if step_override is not None and step_override < 1:
        raise PolicyValidationError(f"--step tem de ser >= 1 (recebido: {step_override}).")

    env_cfg = envs[env_name]
    stack = str(env_cfg["stack"])
    min_replicas = int(env_cfg["min_replicas"])
    max_replicas = int(env_cfg["max_replicas"])
    scalable = list(policy.get("scalable_services", []))
    op_to_svc = dict(policy.get("operation_to_service_map", {}))

    if run_dirs:
        extracted = _extract_from_run_dirs(run_dirs, stack, scalable, op_to_svc)
    else:
        assert metrics_csv is not None
        extracted = _extract_from_metrics_csv(metrics_csv, stack, scalable, window_s, host_cpu_csv)

    # Com --current-replicas a contagem já se refere a um serviço: não se troca de candidato
    service, selection_reason = _select_target_service(
        requested_service, extracted, policy, env_cfg, find_idle=current_replicas is None
    )
    validate_service(policy, service)

    warnings: list[str] = []
    if current_replicas is None:
        inferred = (extracted.get("inferred_replicas") or {}).get(service)
        if inferred is not None:
            current_replicas = int(inferred)
            replicas_source = "telemetry"
        else:
            current_replicas = min_replicas
            replicas_source = "env_min_fallback"
            warnings.append(
                f"Contagem atual de réplicas de '{service}' não encontrada na telemetria; "
                f"assumido min_replicas={min_replicas}."
            )
    else:
        replicas_source = "cli"

    svc_cpu = (extracted.get("service_cpu_avg_pct") or {}).get(service)
    svc_cpu_p95 = (extracted.get("service_cpu_p95_pct") or {}).get(service)
    svc_mem_avg = (extracted.get("service_mem_avg_mib") or {}).get(service)
    lat_p95 = extracted.get("latency_p95_ms")
    lat_p99 = extracted.get("latency_p99_ms")
    throughput = extracted.get("throughput_rps")
    err_rate = extracted.get("error_rate_pct")
    dropped = extracted.get("dropped_iterations")

    observed = {
        "latency_p95_ms": lat_p95,
        "latency_p99_ms": lat_p99,
        "throughput_rps": throughput,
        "error_rate_pct": err_rate,
        "dropped_iterations": dropped,
        "service_cpu_avg_pct": svc_cpu,
        "service_cpu_p95_pct": svc_cpu_p95,
        "service_mem_avg_mib": svc_mem_avg,
        "host_cpu_avg_pct": extracted.get("host_cpu_avg_pct"),
    }

    rules = policy.get("rules", {})
    up_rule = rules.get("scale_up", {})
    down_rule = rules.get("scale_down", {})

    # 1) Avaliar scale_up (lógica OR: basta um limiar violado)
    up_reasons = _scale_up_reasons(service, extracted, up_rule)

    # 2) Avaliar scale_down (lógica AND: exige pelo menos latência p95 ou CPU, para nunca escalar para baixo sem dados)
    down_checks: list[tuple[bool, str]] = []
    has_primary_metric = lat_p95 is not None or svc_cpu is not None
    if lat_p95 is not None:
        thresh = float(down_rule["latency_p95_ms_lt"])
        down_checks.append((lat_p95 < thresh, f"p95={lat_p95:.2f} ms < {thresh:.2f} ms"))
    if svc_cpu is not None:
        thresh = float(down_rule["cpu_avg_pct_lt"])
        down_checks.append((svc_cpu < thresh, f"cpu_avg({service})={svc_cpu:.2f}% < {thresh:.2f}%"))
    if err_rate is not None:
        thresh = float(down_rule["error_rate_pct_lte"])
        down_checks.append((err_rate <= thresh, f"error_rate={err_rate:.2f}% <= {thresh:.2f}%"))
    if dropped is not None:
        thresh = int(down_rule["dropped_iterations_eq"])
        down_checks.append((dropped == thresh, f"dropped_iterations={dropped} == {thresh}"))

    candidate_action = "hold"
    decision_reason = ""
    raw_target = current_replicas

    if up_reasons:
        candidate_action = "scale_up"
        step = step_override if step_override is not None else int(up_rule.get("step", 1))
        raw_target = current_replicas + step
        decision_reason = "scale_up acionado (regra OR): " + "; ".join(up_reasons)
    elif has_primary_metric and down_checks and all(ok for ok, _ in down_checks):
        candidate_action = "scale_down"
        step = step_override if step_override is not None else int(down_rule.get("step", 1))
        raw_target = current_replicas - step
        decision_reason = "scale_down acionado (regra AND): " + "; ".join(msg for _, msg in down_checks)
    elif not has_primary_metric:
        decision_reason = "hold: sem métricas primárias suficientes (latência p95 ou CPU do serviço)"
        warnings.append("Nenhuma métrica primária (latency_p95_ms ou service_cpu_avg_pct) disponível.")
    else:
        decision_reason = "hold: métricas dentro da banda morta de histerese"

    # Um coletor que parou deixa sempre a mesma janela, e o laço decidiria para sempre sobre ela. Só se verifica com
    # --now-epoch, que o laço passa sempre: analisar um CSV arquivado não é um atraso.
    blocked_by = None
    max_age = _safe_float(policy.get("max_sample_age_s"))
    last_sample = extracted.get("last_sample_epoch")
    if now_epoch is not None and max_age is not None and last_sample is not None:
        age = float(now_epoch) - last_sample
        if age > max_age:
            blocked_by = "stale_metrics"
            candidate_action = "hold"
            raw_target = current_replicas
            decision_reason = f"hold: última amostra há {age:.0f} s (máximo {max_age:.0f} s); o coletor pode ter parado"
            warnings.append("Métricas desatualizadas: nenhuma decisão é tomada até chegarem amostras novas.")

    # 3) Verificar cooldown anti-flapping. Conta desde que as réplicas ficaram prontas ("ready") ou desde a decisão
    # ("decision"): na descida, contar desde que ficaram prontas somava-lhe o tempo de arranque da subida (#55).
    cooldown_active = False
    cooldown_remaining_s = 0.0
    effective_now = time.time() if now_epoch is None else float(now_epoch)
    action = candidate_action

    cooldown_start = last_scale_epoch
    if action in rules and rules[action].get("cooldown_from") == "decision" and last_decision_epoch is not None:
        cooldown_start = last_decision_epoch
    if action in ("scale_up", "scale_down") and cooldown_start is not None:
        required_cd = float(rules[action].get("cooldown_s", 0))
        elapsed = max(0.0, effective_now - float(cooldown_start))
        if elapsed < required_cd:
            cooldown_active = True
            cooldown_remaining_s = round(required_cd - elapsed, 2)
            action = "hold"
            raw_target = current_replicas
            decision_reason = (
                f"hold: cooldown ativo para {candidate_action} "
                f"(decorridos {elapsed:.1f}s de {required_cd:.0f}s; faltam {cooldown_remaining_s:.1f}s)"
            )

    # 4) Aplicar limites [min_replicas, max_replicas]
    target_replicas = max(min_replicas, min(max_replicas, raw_target))
    clamped = target_replicas != raw_target
    if action == "scale_up" and target_replicas == current_replicas:
        action = "hold"
        clamped = True
        decision_reason = (
            f"hold: limite máximo atingido (max_replicas={max_replicas} em {env_name}; "
            f"motivo original: {'; '.join(up_reasons)})"
        )
    elif action == "scale_down" and target_replicas >= current_replicas:
        # Também quando há menos réplicas do que o mínimo: descer nunca pode resultar em subir
        action = "hold"
        target_replicas = current_replicas
        clamped = True
        decision_reason = (
            f"hold: limite mínimo atingido (min_replicas={min_replicas} em {env_name}; "
            f"invariante ODSOFT §1.4.2)"
        )
    elif action == "hold":
        target_replicas = current_replicas

    # 5) Uma subida ainda precisa de lugar no limite global do ambiente e, no laço, de folga no host
    host_cpu = observed["host_cpu_avg_pct"]
    host_ref = _safe_float(up_rule.get("host_cpu_avg_pct_max"))
    host_applies = _host_cpu_limit(policy, extracted["mode"]) is not None
    if candidate_action == "scale_up" and host_applies and host_cpu is None:
        warnings.append("Sem amostras de CPU do host (host-cpu.csv): a folga da máquina não foi verificada.")
    elif candidate_action == "scale_up" and not host_applies and host_cpu is not None and host_ref is not None and host_cpu > host_ref:
        warnings.append(
            f"CPU do host={host_cpu:.2f}% > {host_ref:.2f}%: não impede uma subida planeada, mas as réplicas novas "
            f"devem ficar prontas antes do pico."
        )
    if action == "scale_up":
        blocked_by, block_reason, room = _scale_up_block(service, current_replicas, extracted, policy, env_cfg)
        if blocked_by:
            action = "hold"
            target_replicas = current_replicas
            decision_reason = f"hold: subida recusada ({block_reason}); motivo original: {'; '.join(up_reasons)}"
        elif room is not None and target_replicas > current_replicas + room:
            target_replicas = current_replicas + room
            clamped = True

    timestamp_utc = datetime.fromtimestamp(effective_now, tz=timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    return {
        "timestamp_utc": timestamp_utc,
        "policy_version": policy.get("policy_version"),
        "protocol_version": policy.get("protocol_version"),
        "environment": env_name,
        "stack": stack,
        "service": service,
        "service_selection_reason": selection_reason,
        "input_mode": extracted["mode"],
        "sources": extracted["sources"],
        "window_s": extracted["window_s"],
        "samples_in_window": extracted["samples_in_window"],
        "action": action,
        "candidate_action": candidate_action,
        "current_replicas": current_replicas,
        "replicas_source": replicas_source,
        "target_replicas": target_replicas,
        "min_replicas": min_replicas,
        "max_replicas": max_replicas,
        "max_extra_replicas": env_cfg.get("max_extra_replicas"),
        "clamped": clamped,
        "blocked_by": blocked_by,
        "host_cpu_rule_applies": host_applies,
        "cooldown_active": cooldown_active,
        "cooldown_remaining_s": cooldown_remaining_s,
        "observed_metrics": observed,
        "all_service_cpu_avg_pct": extracted.get("service_cpu_avg_pct") or {},
        "operation_p95_ms": extracted.get("operation_p95_ms") or {},
        "thresholds": {
            "scale_up": up_rule,
            "scale_down": down_rule,
        },
        "reason": decision_reason,
        "warnings": warnings,
    }


def _fmt(val: Any, suffix: str = "") -> str:
    if val is None:
        return "n/a"
    if isinstance(val, float):
        return f"{val:.2f}{suffix}"
    return f"{val}{suffix}"


def render_markdown(decision: dict[str, Any]) -> str:
    obs = decision["observed_metrics"]
    up = decision["thresholds"]["scale_up"]
    down = decision["thresholds"]["scale_down"]
    lines = [
        f"# Decisão de Escalabilidade — `{decision['stack']}_{decision['service']}`",
        "",
        f"- **Data (UTC):** `{decision['timestamp_utc']}`",
        f"- **Política:** `{decision['policy_version']}` · **Protocolo:** `{decision['protocol_version']}`",
        f"- **Ambiente:** `{decision['environment']}` (`min={decision['min_replicas']}`, `max={decision['max_replicas']}`, no máximo `{decision['max_extra_replicas']}` acima do mínimo no total)",
        f"- **Seleção do serviço:** {decision['service_selection_reason']}",
        f"- **Ação:** **`{decision['action']}`** (`{decision['current_replicas']}` → **`{decision['target_replicas']}`** réplicas)",
        f"- **Justificação:** {decision['reason']}",
        "",
        "## Métricas Observadas vs. Limiares",
        "",
        "| Métrica | Valor Observado | Limiar `scale_up` (OR) | Limiar `scale_down` (AND) |",
        "|---|---:|---:|---:|",
        f"| Latência p95 (`M1`) | {_fmt(obs.get('latency_p95_ms'), ' ms')} | `> {up.get('latency_p95_ms_gt')} ms` | `< {down.get('latency_p95_ms_lt')} ms` |",
        f"| CPU média `{decision['service']}` (`M5`) | {_fmt(obs.get('service_cpu_avg_pct'), '%')} | `> {up.get('cpu_avg_pct_gt')}%` | `< {down.get('cpu_avg_pct_lt')}%` |",
        f"| Taxa de erro (`M3`) | {_fmt(obs.get('error_rate_pct'), '%')} | `> {up.get('error_rate_pct_gt')}%` | `<= {down.get('error_rate_pct_lte')}%` |",
        f"| `dropped_iterations` (`k6`) | {_fmt(obs.get('dropped_iterations'))} | `> {up.get('dropped_iterations_gt')}` | `== {down.get('dropped_iterations_eq')}` |",
        f"| CPU média do *host* | {_fmt(obs.get('host_cpu_avg_pct'), '%')} | `<= {up.get('host_cpu_avg_pct_max', 'n/a')}%` ({'condição para subir' if decision['host_cpu_rule_applies'] else 'só trava o laço automático'}) | — |",
        f"| Débito (`M2`, informativo) | {_fmt(obs.get('throughput_rps'), ' req/s')} | — | — |",
        f"| Latência p99 (`M1`, informativo) | {_fmt(obs.get('latency_p99_ms'), ' ms')} | — | — |",
        f"| CPU p95 `{decision['service']}` (`M5`, informativo) | {_fmt(obs.get('service_cpu_p95_pct'), '%')} | — | — |",
        f"| RAM média `{decision['service']}` (`M5`, informativo) | {_fmt(obs.get('service_mem_avg_mib'), ' MiB')} | — | — |",
        "",
    ]
    if decision.get("warnings"):
        lines.append("## Avisos")
        lines.append("")
        for w in decision["warnings"]:
            lines.append(f"- {w}")
        lines.append("")
    return "\n".join(lines)


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Avalia regras declarativas de escalabilidade sobre resultados ISSUE-25 ou container-metrics.csv."
    )
    parser.add_argument("--policy", default=str(DEFAULT_POLICY_PATH), help="Caminho para policy.json")
    parser.add_argument("--env", default="staging", choices=["development", "staging", "production"])
    parser.add_argument("--service", default="auto", help="Nome do serviço escalável ou 'auto'")
    parser.add_argument("--current-replicas", type=int, default=None, help="Réplicas atuais (opcional)")
    parser.add_argument("--run-dir", action="append", default=[], help="Pasta de execução ISSUE-25 (repetível)")
    parser.add_argument("--metrics-csv", default=None, help="Ficheiro container-metrics.csv (modo janela deslizante)")
    parser.add_argument("--window-s", type=float, default=30.0, help="Janela deslizante em segundos [default: 30]")
    parser.add_argument("--last-scale-epoch", type=float, default=None, help="Epoch UTC em que o último scaling ficou pronto")
    parser.add_argument("--last-decision-epoch", type=float, default=None, help="Epoch UTC em que o último scaling foi decidido")
    parser.add_argument("--host-cpu-csv", default=None, help="CPU do host para --metrics-csv [default: host-cpu.csv na mesma pasta]")
    parser.add_argument("--now-epoch", type=float, default=None, help="Epoch UTC atual (para testes determinísticos)")
    parser.add_argument("--step", type=int, default=None, help="Override do passo de scaling")
    parser.add_argument("--out-json", default=None, help="Guardar decisão JSON neste ficheiro")
    parser.add_argument("--out-md", default=None, help="Guardar relatório Markdown neste ficheiro")
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    try:
        policy = load_policy(Path(args.policy))
        run_dirs = [Path(p) for p in args.run_dir] if args.run_dir else None
        metrics_csv = Path(args.metrics_csv) if args.metrics_csv else None
        decision = evaluate_decision(
            policy=policy,
            env_name=args.env,
            requested_service=args.service,
            run_dirs=run_dirs,
            metrics_csv=metrics_csv,
            window_s=args.window_s,
            current_replicas=args.current_replicas,
            last_scale_epoch=args.last_scale_epoch,
            now_epoch=args.now_epoch,
            step_override=args.step,
            last_decision_epoch=args.last_decision_epoch,
            host_cpu_csv=Path(args.host_cpu_csv) if args.host_cpu_csv else None,
        )
    except PolicyValidationError as exc:
        print(f"Erro de política/validação: {exc}", file=sys.stderr)
        return 2
    except Exception as exc:
        print(f"Erro ao avaliar decisão de scaling: {exc}", file=sys.stderr)
        return 1

    encoded = json.dumps(decision, indent=2, ensure_ascii=False) + "\n"
    if args.out_json:
        out_json = Path(args.out_json)
        out_json.parent.mkdir(parents=True, exist_ok=True)
        out_json.write_text(encoded, encoding="utf-8")
    if args.out_md:
        out_md = Path(args.out_md)
        out_md.parent.mkdir(parents=True, exist_ok=True)
        out_md.write_text(render_markdown(decision), encoding="utf-8")

    sys.stdout.write(encoded)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
