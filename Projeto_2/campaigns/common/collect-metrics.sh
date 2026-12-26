#!/usr/bin/env bash
# Coletor leve de séries temporais de contentores, réplicas e health probes (ISSUE-18 / #47).
# Suporta Docker Compose local (ISSUE-01), Docker Swarm (ISSUE-14/16) e probes HTTP (/actuator/health).
# Nota Swarm: `docker stats` recolhe os contentores do nó Docker alvo (em Swarm single-node/VM única
# corresponde à totalidade das réplicas; em clusters multi-nó deve correr-se por nó ou via contexto remoto).
set -euo pipefail

OUTPUT="container-metrics.csv"
INTERVAL=2
DURATION=0
MODE="auto"
FILTER=""
PROBE_TIMEOUT=2
PROBES=()
PROMETHEUS=()
PROMETHEUS_OUTPUT=""
PROMETHEUS_FILTER="^outbox_"
STOP_FILE=""

usage() {
  cat <<'EOF'
Uso: collect-metrics.sh [opções]

Opções:
  --output <ficheiro.csv>    Ficheiro CSV de saída [default: container-metrics.csv]
  --interval <segundos>      Intervalo entre amostras (> 0) [default: 2]
  --duration <segundos>      Duração total em segundos (0 = corre até SIGINT/SIGTERM) [default: 0]
  --mode <modo>              auto | compose | swarm | probes-only [default: auto]
  --filter <regex>           Regex para filtrar contentores/serviços Docker (opcional)
  --probe <nome=url>         Probe HTTP repetível (ex.: --probe books1=http://localhost:8087/actuator/health)
  --timeout <segundos>       Timeout de cada probe HTTP [default: 2]
  --prometheus <nome=url>    Endpoint /actuator/prometheus a recolher (repetível)
  --prometheus-output <csv>  CSV dessas métricas [default: app-metrics.csv, junto ao --output]
  --prometheus-filter <re>   Regex dos nomes das métricas a guardar [default: ^outbox_]
  --stop-file <ficheiro>     Termina quando este ficheiro existir (no Windows o SIGINT não chega ao Python)
  -h, --help                 Mostra esta ajuda
EOF
}

resolve_python() {
  local cand
  for cand in python3 python; do
    if command -v "$cand" >/dev/null 2>&1 && "$cand" -c 'import sys; raise SystemExit(0 if sys.version_info >= (3, 8) else 1)' >/dev/null 2>&1; then
      echo "$cand"
      return 0
    fi
  done
  if command -v py >/dev/null 2>&1 && py -3 -c 'import sys' >/dev/null 2>&1; then
    echo "py -3"
    return 0
  fi
  echo "Erro: Python 3.8+ não encontrado no PATH (experimente instalar Python 3)." >&2
  return 1
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --output) OUTPUT="$2"; shift 2 ;;
    --interval) INTERVAL="$2"; shift 2 ;;
    --duration) DURATION="$2"; shift 2 ;;
    --mode) MODE="$2"; shift 2 ;;
    --filter) FILTER="$2"; shift 2 ;;
    --probe) PROBES+=("$2"); shift 2 ;;
    --timeout) PROBE_TIMEOUT="$2"; shift 2 ;;
    --prometheus) PROMETHEUS+=("$2"); shift 2 ;;
    --prometheus-output) PROMETHEUS_OUTPUT="$2"; shift 2 ;;
    --prometheus-filter) PROMETHEUS_FILTER="$2"; shift 2 ;;
    --stop-file) STOP_FILE="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; usage >&2; exit 2 ;;
  esac
done

PYTHON_CMD="$(resolve_python)"
mkdir -p "$(dirname "$OUTPUT")"

PROBES_JOINED=""
if [[ ${#PROBES[@]} -gt 0 ]]; then
  PROBES_JOINED="$(printf '%s\n' "${PROBES[@]}")"
fi

PROMETHEUS_JOINED=""
if [[ ${#PROMETHEUS[@]} -gt 0 ]]; then
  PROMETHEUS_JOINED="$(printf '%s\n' "${PROMETHEUS[@]}")"
fi

export PYTHONIOENCODING=utf-8
export METRICS_PROMETHEUS="$PROMETHEUS_JOINED"
export METRICS_PROMETHEUS_OUTPUT="${PROMETHEUS_OUTPUT:-$(dirname "$OUTPUT")/app-metrics.csv}"
export METRICS_PROMETHEUS_FILTER="$PROMETHEUS_FILTER"
export METRICS_STOP_FILE="$STOP_FILE"
export METRICS_OUTPUT="$OUTPUT"
export METRICS_INTERVAL="$INTERVAL"
export METRICS_DURATION="$DURATION"
export METRICS_MODE="$MODE"
export METRICS_FILTER="$FILTER"
export METRICS_PROBE_TIMEOUT="$PROBE_TIMEOUT"
export METRICS_PROBES="$PROBES_JOINED"

# exec: o PID devolvido por "&" passa a ser o do Python e "kill -INT" chega mesmo ao coletor
# shellcheck disable=SC2086
exec $PYTHON_CMD - <<'PY'
import csv
import datetime
import os
import re
import shutil
import signal
import subprocess
import threading
import time
import urllib.error
import urllib.request
from pathlib import Path

HEADER = [
    "timestamp_utc",
    "elapsed_s",
    "source",
    "service_or_container",
    "replicas_running",
    "replicas_desired",
    "cpu_pct",
    "mem_used_mib",
    "mem_limit_mib",
    "mem_pct",
    "net_rx_mb",
    "net_tx_mb",
    "probe_url",
    "probe_http_code",
    "probe_latency_ms",
]

STOP = False


def handle_stop(signum, frame):
    global STOP
    STOP = True


signal.signal(signal.SIGINT, handle_stop)
if hasattr(signal, "SIGTERM"):
    signal.signal(signal.SIGTERM, handle_stop)

SIZE_RE = re.compile(r"^\s*([0-9]+(?:\.[0-9]+)?)\s*([a-zA-Z]+)?\s*$")


def to_mib(text):
    m = SIZE_RE.match(text or "")
    if not m:
        return ""
    val = float(m.group(1))
    unit = (m.group(2) or "B").lower()
    factors = {
        "b": 1.0 / (1024 * 1024),
        "kb": 1000.0 / (1024 * 1024),
        "kib": 1.0 / 1024.0,
        "mb": 1_000_000.0 / (1024 * 1024),
        "mib": 1.0,
        "gb": 1_000_000_000.0 / (1024 * 1024),
        "gib": 1024.0,
        "tb": 1_000_000_000_000.0 / (1024 * 1024),
        "tib": 1024.0 * 1024.0,
    }
    factor = factors.get(unit)
    return f"{val * factor:.2f}" if factor is not None else ""


def to_mb(text):
    m = SIZE_RE.match(text or "")
    if not m:
        return ""
    val = float(m.group(1))
    unit = (m.group(2) or "B").lower()
    factors = {
        "b": 1e-6,
        "kb": 1e-3,
        "kib": 1024.0 / 1e6,
        "mb": 1.0,
        "mib": (1024.0 * 1024.0) / 1e6,
        "gb": 1000.0,
        "gib": (1024.0 ** 3) / 1e6,
        "tb": 1e6,
        "tib": (1024.0 ** 4) / 1e6,
    }
    factor = factors.get(unit)
    return f"{val * factor:.3f}" if factor is not None else ""


def parse_pct(text):
    cleaned = (text or "").strip().rstrip("%")
    try:
        return f"{float(cleaned):.2f}"
    except ValueError:
        return ""


def run_cmd(cmd, timeout=20):
    try:
        res = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
        return res.returncode, res.stdout.strip()
    except Exception:
        return 1, ""


def utc_now():
    return datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="milliseconds").replace("+00:00", "Z")


def named_urls(raw_lines):
    pairs = []
    for raw in raw_lines.splitlines():
        raw = raw.strip()
        if raw:
            label, url = raw.split("=", 1) if "=" in raw else (raw, raw)
            pairs.append((label.strip(), url.strip()))
    return pairs


def scrape_prometheus(url, timeout, name_re):
    """Devolve [(série, valor)] das métricas cujo nome respeita o filtro."""
    with urllib.request.urlopen(url, timeout=timeout) as resp:
        text = resp.read().decode("utf-8", "replace")
    found = []
    for line in text.splitlines():
        if line and not line.startswith("#") and name_re.search(line):
            series, _, value = line.rpartition(" ")
            found.append((series.strip(), value))
    return found


def probe_http(url, timeout):
    start = time.monotonic()
    req = urllib.request.Request(url, method="GET")
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            code = resp.getcode()
            resp.read(256)
    except urllib.error.HTTPError as exc:
        code = exc.code
    except Exception:
        code = 0
    elapsed_ms = (time.monotonic() - start) * 1000.0
    return code, f"{elapsed_ms:.2f}"


out_path = Path(os.environ["METRICS_OUTPUT"])
interval = float(os.environ["METRICS_INTERVAL"])
if interval <= 0:
    raise SystemExit("Erro: --interval tem de ser > 0.")
duration = float(os.environ["METRICS_DURATION"])
if duration < 0:
    raise SystemExit("Erro: --duration tem de ser >= 0.")
mode = os.environ["METRICS_MODE"]
if mode not in ("auto", "compose", "swarm", "probes-only"):
    raise SystemExit(f"Erro: --mode inválido '{mode}' (esperado: auto|compose|swarm|probes-only).")
filter_str = os.environ["METRICS_FILTER"]
filter_re = re.compile(filter_str) if filter_str else None
probe_timeout = float(os.environ["METRICS_PROBE_TIMEOUT"])

probes = named_urls(os.environ["METRICS_PROBES"])
prometheus = named_urls(os.environ["METRICS_PROMETHEUS"])
prometheus_re = re.compile(os.environ["METRICS_PROMETHEUS_FILTER"])
prometheus_path = Path(os.environ["METRICS_PROMETHEUS_OUTPUT"])
stop_file = Path(os.environ["METRICS_STOP_FILE"]) if os.environ["METRICS_STOP_FILE"] else None

docker_ok = False
swarm_active = False
if mode != "probes-only" and (mode != "auto" or shutil.which("docker")):
    # Com o host sob carga o Docker pode demorar: esperar, e nunca continuar sem CPU/RAM (M5) sem avisar
    rc, info = run_cmd(["docker", "info", "--format", "{{.Swarm.LocalNodeState}}"], timeout=45)
    if rc != 0:
        raise SystemExit("Erro: o Docker não respondeu. Para recolher só probes HTTP, usar --mode probes-only.")
    docker_ok = True
    swarm_active = info.strip() == "active"

if mode == "auto":
    effective_mode = "swarm" if swarm_active else ("compose" if docker_ok else "probes-only")
else:
    effective_mode = mode

print(
    f"[collect-metrics] Início: output={out_path} mode={effective_mode} "
    f"interval={interval}s duration={duration}s probes={len(probes)}",
    flush=True,
)

start_mono = time.monotonic()
samples_written = 0
docker_samples_lost = 0
write_lock = threading.Lock()


def should_stop():
    if STOP or (stop_file is not None and stop_file.exists()):
        return True
    return duration > 0 and time.monotonic() - start_mono >= duration


def wait_next(loop_start):
    """Espera pelo próximo intervalo em passos curtos, para reagir depressa à paragem."""
    while not should_stop():
        remaining = interval - (time.monotonic() - loop_start)
        if remaining <= 0:
            return
        time.sleep(min(remaining, 0.25))


def run_probe(label, url):
    # Uma thread por probe: "docker stats" demora ~2 s e um probe em timeout não pode atrasar os outros (M7)
    global samples_written
    while True:
        loop_start = time.monotonic()
        row_ts = utc_now()
        code, lat_ms = probe_http(url, probe_timeout)
        with write_lock:
            writer.writerow([
                row_ts, f"{loop_start - start_mono:.2f}", "http_probe", label,
                "", "", "", "", "", "", "", "",
                url, str(code), lat_ms,
            ])
            fh.flush()
            samples_written += 1
        wait_next(loop_start)
        if should_stop():
            return


def run_prometheus():
    prometheus_path.parent.mkdir(parents=True, exist_ok=True)
    with prometheus_path.open("w", newline="", encoding="utf-8") as app_fh:
        app_writer = csv.writer(app_fh)
        app_writer.writerow(["timestamp_utc", "elapsed_s", "service", "metric", "value"])
        while True:
            loop_start = time.monotonic()
            for label, url in prometheus:
                row_ts = utc_now()
                try:
                    series = scrape_prometheus(url, probe_timeout, prometheus_re)
                except Exception:
                    series = [("scrape_failed", "1")]
                for name, value in series:
                    app_writer.writerow([row_ts, f"{loop_start - start_mono:.2f}", label, name, value])
            app_fh.flush()
            wait_next(loop_start)
            if should_stop():
                return

with out_path.open("w", newline="", encoding="utf-8") as fh:
    writer = csv.writer(fh)
    writer.writerow(HEADER)
    fh.flush()

    threads = [threading.Thread(target=run_probe, args=probe) for probe in probes]
    if prometheus:
        threads.append(threading.Thread(target=run_prometheus))
    for thread in threads:
        thread.start()

    while not should_stop():
        loop_start = time.monotonic()
        elapsed = loop_start - start_mono
        ts = utc_now()
        elapsed_str = f"{elapsed:.2f}"
        rows = []

        if docker_ok and effective_mode in ("compose", "swarm"):
            rc_st, st_out = run_cmd([
                "docker", "stats", "--no-stream",
                "--format", "{{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}\t{{.MemPerc}}\t{{.NetIO}}"
            ])
            if rc_st != 0:
                docker_samples_lost += 1
            if rc_st == 0 and st_out:
                for line in st_out.splitlines():
                    cols = line.split("\t")
                    if len(cols) < 5:
                        continue
                    cname, cpu_raw, mem_raw, mem_pct_raw, net_raw = cols[:5]
                    if filter_re and not filter_re.search(cname):
                        continue
                    mem_parts = mem_raw.split("/")
                    mem_used = to_mib(mem_parts[0]) if len(mem_parts) >= 1 else ""
                    mem_lim = to_mib(mem_parts[1]) if len(mem_parts) >= 2 else ""
                    net_parts = net_raw.split("/")
                    net_rx = to_mb(net_parts[0]) if len(net_parts) >= 1 else ""
                    net_tx = to_mb(net_parts[1]) if len(net_parts) >= 2 else ""
                    rows.append([
                        ts, elapsed_str, "docker_stats", cname,
                        "1", "1",
                        parse_pct(cpu_raw), mem_used, mem_lim, parse_pct(mem_pct_raw),
                        net_rx, net_tx, "", "", "",
                    ])

        if docker_ok and effective_mode == "swarm" and swarm_active:
            rc_sv, sv_out = run_cmd([
                "docker", "service", "ls",
                "--format", "{{.Name}}\t{{.Replicas}}"
            ])
            if rc_sv == 0 and sv_out:
                for line in sv_out.splitlines():
                    cols = line.split("\t")
                    if len(cols) < 2:
                        continue
                    sname, rep_raw = cols[:2]
                    if filter_re and not filter_re.search(sname):
                        continue
                    rep_match = re.match(r"(\d+)/(\d+)", rep_raw.strip())
                    r_run, r_des = (rep_match.group(1), rep_match.group(2)) if rep_match else ("", "")
                    rows.append([
                        ts, elapsed_str, "swarm_service", sname,
                        r_run, r_des,
                        "", "", "", "", "", "", "", "", "",
                    ])

        if rows:
            with write_lock:
                writer.writerows(rows)
                fh.flush()
                samples_written += len(rows)

        wait_next(loop_start)

    for thread in threads:
        thread.join()

print(f"[collect-metrics] Concluído: {samples_written} linhas gravadas em {out_path}", flush=True)
if docker_samples_lost:
    print(f"[collect-metrics] AVISO: {docker_samples_lost} amostra(s) de docker stats perdida(s)", flush=True)
PY
