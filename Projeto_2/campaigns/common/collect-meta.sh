#!/usr/bin/env bash
# Recolhe metadados reprodutíveis de uma execução de campanha (ISSUE-18 / #47).
# Gera run-meta.json com commit Git, specs do host, ferramentas, orquestrador
# (Compose/Swarm/host) e imagens/RepoDigests/réplicas — sem nunca exportar segredos ou env vars.
set -euo pipefail

CAMPAIGN="unspecified"
SCENARIO="unspecified"
ENVIRONMENT="local"
REPETITION=1
ORCHESTRATOR="auto"
FILTER=""
AUTHOR="${USER:-${USERNAME:-unknown}}"
PROTOCOL_VERSION="v0.10-pre-freeze"
NOTES=""
OUTPUT="run-meta.json"

usage() {
  cat <<'EOF'
Uso: collect-meta.sh [opções]

Opções:
  --campaign <nome>          Nome da campanha (ex.: load, elasticity, availability, rollout-release)
  --scenario <nome>          Nome do cenário (ex.: p1-nominal, staging-peak, blue-green)
  --env <ambiente>           Ambiente (local, dev, staging, prod) [default: local]
  --repetition <N>           Número da repetição (inteiro ≥ 1) [default: 1]
  --orchestrator <modo>      auto | compose | swarm | host [default: auto]
  --filter <regex>           Regex para filtrar contentores/serviços Docker (opcional)
  --author <nome>            Autor da execução [default: $USER]
  --protocol-version <ver>   Versão do protocolo [default: v0.10-pre-freeze]
  --notes <texto>            Notas livres sobre condições experimentais
  --output <ficheiro>        Caminho de saída JSON [default: run-meta.json]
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
    --campaign) CAMPAIGN="$2"; shift 2 ;;
    --scenario) SCENARIO="$2"; shift 2 ;;
    --env) ENVIRONMENT="$2"; shift 2 ;;
    --repetition) REPETITION="$2"; shift 2 ;;
    --orchestrator) ORCHESTRATOR="$2"; shift 2 ;;
    --filter) FILTER="$2"; shift 2 ;;
    --author) AUTHOR="$2"; shift 2 ;;
    --protocol-version) PROTOCOL_VERSION="$2"; shift 2 ;;
    --notes) NOTES="$2"; shift 2 ;;
    --output) OUTPUT="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; usage >&2; exit 2 ;;
  esac
done

PYTHON_CMD="$(resolve_python)"
mkdir -p "$(dirname "$OUTPUT")"

export META_CAMPAIGN="$CAMPAIGN"
export META_SCENARIO="$SCENARIO"
export META_ENVIRONMENT="$ENVIRONMENT"
export META_REPETITION="$REPETITION"
export META_ORCHESTRATOR="$ORCHESTRATOR"
export META_FILTER="$FILTER"
export META_AUTHOR="$AUTHOR"
export META_PROTOCOL_VERSION="$PROTOCOL_VERSION"
export META_NOTES="$NOTES"
export META_OUTPUT="$OUTPUT"
export PYTHONIOENCODING=utf-8

# shellcheck disable=SC2086
$PYTHON_CMD - <<'PY'
import ctypes
import datetime
import json
import os
import platform
import re
import socket
import subprocess
import sys
from pathlib import Path


def run_cmd(cmd):
    try:
        res = subprocess.run(cmd, capture_output=True, text=True, timeout=45)
        return res.returncode, res.stdout.strip(), res.stderr.strip()
    except Exception as exc:
        return 1, "", str(exc)


def get_ram_mb():
    # Linux
    try:
        with open("/proc/meminfo", "r", encoding="utf-8") as fh:
            for line in fh:
                if line.startswith("MemTotal:"):
                    kb = int(line.split()[1])
                    return round(kb / 1024, 1)
    except OSError:
        pass
    # Windows (incluindo Python nativo chamado a partir do Git Bash)
    if platform.system() == "Windows":
        try:
            class MEMORYSTATUSEX(ctypes.Structure):
                _fields_ = [
                    ("dwLength", ctypes.c_ulong),
                    ("dwMemoryLoad", ctypes.c_ulong),
                    ("ullTotalPhys", ctypes.c_ulonglong),
                    ("ullAvailPhys", ctypes.c_ulonglong),
                    ("ullTotalPageFile", ctypes.c_ulonglong),
                    ("ullAvailPageFile", ctypes.c_ulonglong),
                    ("ullTotalVirtual", ctypes.c_ulonglong),
                    ("ullAvailVirtual", ctypes.c_ulonglong),
                    ("ullAvailExtendedVirtual", ctypes.c_ulonglong),
                ]

            stat = MEMORYSTATUSEX()
            stat.dwLength = ctypes.sizeof(MEMORYSTATUSEX)
            if ctypes.windll.kernel32.GlobalMemoryStatusEx(ctypes.byref(stat)):
                return round(stat.ullTotalPhys / (1024 * 1024), 1)
        except Exception:
            pass
    # macOS
    rc, out, _ = run_cmd(["sysctl", "-n", "hw.memsize"])
    if rc == 0 and out.isdigit():
        return round(int(out) / (1024 * 1024), 1)
    return None


now = datetime.datetime.now(datetime.timezone.utc)
timestamp_utc = now.strftime("%Y-%m-%dT%H:%M:%SZ")
run_stamp = now.strftime("%Y%m%d-%H%M%S")

rc_sha, git_commit, _ = run_cmd(["git", "rev-parse", "HEAD"])
if rc_sha != 0:
    git_commit = "unknown"
rc_br, git_branch, _ = run_cmd(["git", "rev-parse", "--abbrev-ref", "HEAD"])
if rc_br != 0:
    git_branch = "unknown"
# Os resultados das próprias campanhas não contam: senão, todas as execuções ficavam "dirty"
rc_st, git_status, _ = run_cmd([
    "git", "status", "--porcelain", "--", ":(top)", ":(top,exclude,glob)Projeto_2/campaigns/**/results/**"
])
git_dirty = bool(git_status) if rc_st == 0 else None

# K6_VERSION_USED: indicado por quem corre o k6 em Docker, porque o k6 instalado no host pode ter outra versão
k6_version = os.environ.get("K6_VERSION_USED") or None
if k6_version is None:
    rc_k6, k6_out, _ = run_cmd(["k6", "version"])
    k6_version = k6_out.splitlines()[0] if (rc_k6 == 0 and k6_out) else None

filter_re = re.compile(os.environ["META_FILTER"]) if os.environ["META_FILTER"] else None

docker_available = False
swarm_state = "inactive"
docker_version = None
containers = []
swarm_services = []

rc_dv, dv_out, _ = run_cmd(["docker", "info", "--format", "{{.ServerVersion}}|{{.Swarm.LocalNodeState}}"])
if rc_dv != 0:
    print("[collect-meta] AVISO: o Docker não respondeu; imagens e réplicas ficam por registar", file=sys.stderr)
if rc_dv == 0 and dv_out:
    docker_available = True
    parts = dv_out.split("|")
    docker_version = parts[0] if parts else None
    swarm_state = parts[1] if len(parts) > 1 else "inactive"

    rc_ps, ps_out, _ = run_cmd([
        "docker", "ps", "--no-trunc",
        "--format", "{{.Names}}\t{{.Image}}\t{{.ID}}\t{{.Status}}\t{{.Ports}}"
    ])
    if rc_ps == 0 and ps_out:
        for line in ps_out.splitlines():
            cols = line.split("\t")
            if len(cols) < 4:
                continue
            name, image, cid, status = cols[0], cols[1], cols[2], cols[3]
            ports = cols[4] if len(cols) > 4 else ""
            if filter_re and not filter_re.search(f"{name} {image}"):
                continue
            rc_img, img_digest, _ = run_cmd([
                "docker", "inspect", "--format",
                "{{.Image}}|{{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}",
                cid,
            ])
            image_id, health = (img_digest.split("|") + ["none"])[:2] if rc_img == 0 else ("unknown", "unknown")
            repo_digests = []
            if image_id and image_id != "unknown":
                rc_rd, rd_out, _ = run_cmd(["docker", "image", "inspect", "--format", "{{json .RepoDigests}}", image_id])
                if rc_rd == 0 and rd_out:
                    try:
                        parsed = json.loads(rd_out)
                        if isinstance(parsed, list):
                            repo_digests = parsed
                    except json.JSONDecodeError:
                        pass
            containers.append({
                "name": name,
                "image": image,
                "image_id": image_id,
                "repo_digests": repo_digests,
                "container_id": cid[:12],
                "status": status,
                "health": health,
                "ports": ports,
            })

    if swarm_state == "active":
        rc_sv, sv_out, _ = run_cmd([
            "docker", "service", "ls",
            "--format", "{{.Name}}\t{{.Image}}\t{{.Replicas}}\t{{.Mode}}"
        ])
        if rc_sv == 0 and sv_out:
            for line in sv_out.splitlines():
                cols = line.split("\t")
                if len(cols) < 4:
                    continue
                sname, simage, sreplicas, smode = cols[:4]
                if filter_re and not filter_re.search(f"{sname} {simage}"):
                    continue
                swarm_services.append({
                    "name": sname,
                    "image": simage,
                    "replicas": sreplicas,
                    "mode": smode,
                })

orchestrator = os.environ["META_ORCHESTRATOR"]
if orchestrator == "auto":
    if swarm_state == "active" and swarm_services:
        orchestrator = "swarm"
    elif docker_available and containers:
        orchestrator = "compose"
    else:
        orchestrator = "host"

scenario_slug = re.sub(r"[^a-zA-Z0-9._-]+", "-", os.environ["META_SCENARIO"]).strip("-") or "run"
try:
    repetition = int(os.environ["META_REPETITION"])
    if repetition < 1:
        raise ValueError
except ValueError:
    raise SystemExit("Erro: --repetition tem de ser um número inteiro >= 1.")

run_id = f"{run_stamp}_{scenario_slug}_r{repetition}"

payload = {
    "run_id": run_id,
    "campaign": os.environ["META_CAMPAIGN"],
    "scenario": os.environ["META_SCENARIO"],
    "environment": os.environ["META_ENVIRONMENT"],
    "repetition": repetition,
    "timestamp_utc": timestamp_utc,
    "protocol_version": os.environ["META_PROTOCOL_VERSION"],
    "author": os.environ["META_AUTHOR"],
    "notes": os.environ["META_NOTES"],
    "git": {
        "commit": git_commit,
        "branch": git_branch,
        "dirty": git_dirty,
    },
    "orchestrator": orchestrator,
    "host": {
        "hostname": socket.gethostname(),
        "os": f"{platform.system()} {platform.release()}",
        "arch": platform.machine(),
        "cpu_cores": os.cpu_count(),
        "ram_mb": get_ram_mb(),
    },
    "tools": {
        "k6_version": k6_version,
        "python_version": platform.python_version(),
    },
    "docker": {
        "available": docker_available,
        "server_version": docker_version,
        "swarm_state": swarm_state,
    },
    "targets": {
        "filter": os.environ["META_FILTER"],
        "containers_count": len(containers),
        "containers": containers,
        "swarm_services_count": len(swarm_services),
        "swarm_services": swarm_services,
    },
}

out_path = Path(os.environ["META_OUTPUT"])
out_path.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print(f"[collect-meta] Metadados gravados em {out_path} (run_id={run_id}, orchestrator={orchestrator})")
PY
