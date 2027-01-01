#!/usr/bin/env bash
# Executa scale-up / scale-down controlado de um serviço Docker Swarm (ISSUE-28 / #57 — ODSOFT 3.5).
# Reutiliza lib.sh de infra/environments/ e funciona tanto localmente como via remote.sh (DOCKER_HOST).
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
INFRA_ENV_DIR="$(cd "$SCRIPT_DIR/../environments" && pwd)"
COMMON_DIR="$(cd "$SCRIPT_DIR/../../campaigns/common" && pwd)"

# shellcheck source=../environments/lib.sh
source "$INFRA_ENV_DIR/lib.sh"

# Deteção portável de Python 3.8+ (Linux / macOS / Windows Git Bash).
PYTHON_CMD=()
for candidate in python3 python "py -3"; do
  read -r -a cmd <<< "$candidate"
  if "${cmd[@]}" -c 'import sys; raise SystemExit(sys.version_info < (3, 8))' >/dev/null 2>&1; then
    PYTHON_CMD=("${cmd[@]}")
    break
  fi
done
if [[ ${#PYTHON_CMD[@]} -eq 0 ]]; then
  echo "Erro: Python 3.8+ não encontrado." >&2
  exit 1
fi

ENV_NAME="staging"
SERVICE=""
TARGET_REPLICAS=""
DECISION_JSON=""
POLICY_PATH="$SCRIPT_DIR/policy.json"
TIMEOUT_S=300
EVENTS_DIR=""
OUT_JSON=""
LOG_FILE=""
VERIFY_PROBES=false
DRY_RUN=false

usage() {
  cat <<'USAGE'
Uso: scale-service.sh [opções]

Opções:
  --env <ambiente>         development | staging | production [default: staging]
  --service <nome>         Serviço escalável (ex.: books-query, authnusers)
  --replicas <N>           Número alvo de réplicas (respeita min/max da política)
  --decision-json <path>   Lê service, target_replicas, action e reason de evaluate-scaling.py
  --policy <path>          Caminho para policy.json [default: infra/scaling/policy.json]
  --timeout <seg>          Tempo máximo para aguardar réplicas saudáveis [default: 300]
  --events-dir <pasta>     Se indicado, regista eventos em events.csv via mark-event.sh
  --out-json <path>        Escreve o relatório JSON da operação
  --log-file <path>        Acrescenta linhas de log estruturadas a este ficheiro
  --verify-probes          Após scaling, valida cada réplica com replica-probe.sh up/down
  --dry-run                Valida política e limites e imprime o comando sem invocar Docker
  -h, --help               Mostra esta ajuda
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --env) ENV_NAME="$2"; shift 2 ;;
    --service) SERVICE="$2"; shift 2 ;;
    --replicas) TARGET_REPLICAS="$2"; shift 2 ;;
    --decision-json) DECISION_JSON="$2"; shift 2 ;;
    --policy) POLICY_PATH="$2"; shift 2 ;;
    --timeout) TIMEOUT_S="$2"; shift 2 ;;
    --events-dir) EVENTS_DIR="$2"; shift 2 ;;
    --out-json) OUT_JSON="$2"; shift 2 ;;
    --log-file) LOG_FILE="$2"; shift 2 ;;
    --verify-probes) VERIFY_PROBES=true; shift ;;
    --dry-run) DRY_RUN=true; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; usage >&2; exit 2 ;;
  esac
done

log_msg() {
  local line
  line="[${STACK:-scaling}] $(date -u +%Y-%m-%dT%H:%M:%SZ) $*"
  echo "$line"
  if [[ -n "$LOG_FILE" ]]; then
    mkdir -p "$(dirname "$LOG_FILE")"
    printf '%s\n' "$line" >> "$LOG_FILE"
  fi
}

load_environment "$ENV_NAME"

DECISION_ACTION="manual"
DECISION_REASON="pedido explícito via CLI"

if [[ -n "$DECISION_JSON" ]]; then
  if [[ ! -f "$DECISION_JSON" ]]; then
    echo "Erro: ficheiro --decision-json não encontrado: $DECISION_JSON" >&2
    exit 1
  fi
  parsed="$("${PYTHON_CMD[@]}" - "$DECISION_JSON" <<'PY' | tr -d '\r'
import json, sys
data = json.loads(open(sys.argv[1], encoding="utf-8").read())
print(data.get("action", ""))
print(data.get("service", ""))
print(data.get("target_replicas", ""))
print((data.get("reason", "") or "").replace("\n", " "))
PY
)"
  mapfile -t dlines <<< "$parsed"
  DECISION_ACTION="${dlines[0]:-}"
  [[ -n "$SERVICE" ]] || SERVICE="${dlines[1]:-}"
  [[ -n "$TARGET_REPLICAS" ]] || TARGET_REPLICAS="${dlines[2]:-}"
  DECISION_REASON="${dlines[3]:-$DECISION_REASON}"
fi

if [[ -z "$SERVICE" || -z "$TARGET_REPLICAS" ]]; then
  echo "Erro: indica --service e --replicas (ou --decision-json)." >&2
  usage >&2
  exit 2
fi

if ! [[ "$TARGET_REPLICAS" =~ ^[0-9]+$ ]]; then
  echo "Erro: --replicas tem de ser um inteiro não negativo (recebido: '$TARGET_REPLICAS')." >&2
  exit 2
fi

# Validação estrita da política (allow-list, block-list stateful e limites min/max).
POLICY_CHECK="$("${PYTHON_CMD[@]}" - "$POLICY_PATH" "$ENV_NAME" "$SERVICE" "$TARGET_REPLICAS" <<'PY' | tr -d '\r'
import json, sys
policy_path, env_name, service, target_str = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
target = int(target_str)
policy = json.loads(open(policy_path, encoding="utf-8").read())
forbidden = set(policy.get("forbidden_stateful_services", []))
scalable = set(policy.get("scalable_services", []))
if service in forbidden:
    print(f"Erro: serviço stateful '{service}' é proibido de escalar (replicas=1 fixo em stack.yml).", file=sys.stderr)
    raise SystemExit(2)
if service not in scalable:
    print(f"Erro: serviço '{service}' não está na lista escalável: {sorted(scalable)}.", file=sys.stderr)
    raise SystemExit(2)
envs = policy.get("environments", {})
if env_name not in envs:
    print(f"Erro: ambiente '{env_name}' ausente em policy.json.", file=sys.stderr)
    raise SystemExit(2)
env_cfg = envs[env_name]
min_r = int(env_cfg["min_replicas"])
max_r = int(env_cfg["max_replicas"])
if target < min_r:
    print(
        f"Erro: target_replicas={target} abaixo de min_replicas={min_r} em '{env_name}' "
        f"(invariante ODSOFT §1.4.2 exige >=2 instâncias em staging/production).",
        file=sys.stderr,
    )
    raise SystemExit(2)
if target > max_r:
    print(
        f"Erro: target_replicas={target} acima de max_replicas={max_r} em '{env_name}' "
        f"(limite de orçamento de RAM: ~4.5 GB base + 300-550 MB por JVM).",
        file=sys.stderr,
    )
    raise SystemExit(2)
ms_map = policy.get("service_to_microservice", {})
print(min_r)
print(max_r)
print(ms_map.get(service, service))
print(env_cfg.get("max_extra_replicas", ""))
print(" ".join(sorted(scalable)))
PY
)"
mapfile -t plines <<< "$POLICY_CHECK"
MIN_REPLICAS="${plines[0]}"
MAX_REPLICAS="${plines[1]}"
PARENT_MS="${plines[2]}"
MAX_EXTRA="${plines[3]:-}"
SCALABLE_SERVICES="${plines[4]:-}"

SWARM_SERVICE="${STACK}_${SERVICE}"

write_result_json() {
  local status="$1" before_run="$2" before_des="$3" after_run="$4" after_des="$5" duration_s="$6" started_utc="$7" finished_utc="$8" direction="$9" probes_status="${10}"
  if [[ -z "$OUT_JSON" ]]; then
    return 0
  fi
  mkdir -p "$(dirname "$OUT_JSON")"
  "${PYTHON_CMD[@]}" - "$OUT_JSON" \
    "$ENV_NAME" "$STACK" "$SERVICE" "$SWARM_SERVICE" "$PARENT_MS" \
    "$status" "$direction" "$DECISION_ACTION" "$DECISION_REASON" \
    "$MIN_REPLICAS" "$MAX_REPLICAS" "$TARGET_REPLICAS" \
    "$before_run" "$before_des" "$after_run" "$after_des" \
    "$duration_s" "$started_utc" "$finished_utc" "$probes_status" "$DRY_RUN" <<'PY'
import json, sys
(
    out_path, env_name, stack, service, swarm_service, parent_ms,
    status, direction, decision_action, decision_reason,
    min_r, max_r, target_r,
    b_run, b_des, a_run, a_des,
    duration_s, started_utc, finished_utc, probes_status, dry_run,
) = sys.argv[1:]

def _maybe_int(v: str):
    return int(v) if v.isdigit() else None

payload = {
    "status": status,
    "dry_run": dry_run == "true",
    "environment": env_name,
    "stack": stack,
    "service": service,
    "swarm_service": swarm_service,
    "microservice": parent_ms,
    "direction": direction,
    "decision_action": decision_action,
    "reason": decision_reason,
    "bounds": {"min_replicas": int(min_r), "max_replicas": int(max_r)},
    "target_replicas": int(target_r),
    "replicas_before": {"running": _maybe_int(b_run), "desired": _maybe_int(b_des)},
    "replicas_after": {"running": _maybe_int(a_run), "desired": _maybe_int(a_des)},
    "duration_s": int(duration_s) if duration_s.isdigit() else None,
    "started_utc": started_utc,
    "finished_utc": finished_utc,
    "probes_status": probes_status,
}
with open(out_path, "w", encoding="utf-8") as fh:
    json.dump(payload, fh, indent=2, ensure_ascii=False)
    fh.write("\n")
PY
}

mark_evt() {
  local evt="$1" detail="$2"
  if [[ -n "$EVENTS_DIR" && -d "$EVENTS_DIR" ]]; then
    "$COMMON_DIR/mark-event.sh" "$EVENTS_DIR" "$evt" "$detail"
  fi
}

STARTED_UTC="$(date -u +%Y-%m-%dT%H:%M:%SZ)"

if [[ "$DECISION_ACTION" == "hold" ]]; then
  log_msg "Sem alteração (action=hold): $SWARM_SERVICE permanece em $TARGET_REPLICAS réplicas. Motivo: $DECISION_REASON"
  write_result_json "noop" "" "" "" "" "0" "$STARTED_UTC" "$STARTED_UTC" "hold" "skipped"
  exit 0
fi

if [[ "$DRY_RUN" == true ]]; then
  log_msg "[dry-run] Validado: env=$ENV_NAME service=$SWARM_SERVICE target=$TARGET_REPLICAS (min=$MIN_REPLICAS max=$MAX_REPLICAS)"
  log_msg "[dry-run] Comando: docker service scale --detach=true ${SWARM_SERVICE}=${TARGET_REPLICAS}"
  if [[ "$VERIFY_PROBES" == true && "$PARENT_MS" != "gateway" ]]; then
    log_msg "[dry-run] Verificação de probes: $INFRA_ENV_DIR/replica-probe.sh up $ENV_NAME $PARENT_MS && down $ENV_NAME"
  fi
  write_result_json "dry_run" "" "" "" "" "0" "$STARTED_UTC" "$STARTED_UTC" "$DECISION_ACTION" "skipped"
  exit 0
fi

stack_exists || die "O stack '$STACK' não está ativo neste Docker engine."

read_replicas() {
  docker service ls --filter "name=${SWARM_SERVICE}" --format '{{.Name}} {{.Replicas}}' \
    | awk -v svc="$SWARM_SERVICE" '$1 == svc { split($2, r, "/"); print r[1] " " r[2] }'
}

BEFORE_PAIR="$(read_replicas)"
[[ -n "$BEFORE_PAIR" ]] || die "Serviço Swarm '$SWARM_SERVICE' não encontrado."
read -r BEFORE_RUNNING BEFORE_DESIRED <<< "$BEFORE_PAIR"

if (( TARGET_REPLICAS > BEFORE_DESIRED )); then
  DIRECTION="scale_up"
elif (( TARGET_REPLICAS < BEFORE_DESIRED )); then
  DIRECTION="scale_down"
else
  log_msg "Sem alteração: $SWARM_SERVICE já está em ${BEFORE_RUNNING}/${BEFORE_DESIRED} réplicas."
  FINISHED_UTC="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
  write_result_json "noop" "$BEFORE_RUNNING" "$BEFORE_DESIRED" "$BEFORE_RUNNING" "$BEFORE_DESIRED" "0" "$STARTED_UTC" "$FINISHED_UTC" "hold" "skipped"
  exit 0
fi

# Limite global: réplicas acima do mínimo, somadas por todos os serviços. Lido do Swarm e não da telemetria, para valer
# também num pedido manual.
if [[ "$DIRECTION" == "scale_up" && -n "$MAX_EXTRA" ]]; then
  EXTRA_AFTER="$(docker service ls --filter "label=com.docker.stack.namespace=$STACK" --format '{{.Name}} {{.Replicas}}' \
    | awk -v stack="${STACK}_" -v names="$SCALABLE_SERVICES" -v target="$SWARM_SERVICE" -v want="$TARGET_REPLICAS" -v min="$MIN_REPLICAS" '
        BEGIN { count = split(names, list, " "); for (i = 1; i <= count; i++) scalable[stack list[i]] = 1 }
        $1 in scalable { split($2, r, "/"); n = ($1 == target) ? want : r[2]; if (n + 0 > min + 0) extra += n - min }
        END { print extra + 0 }')"
  if (( EXTRA_AFTER > MAX_EXTRA )); then
    echo "Erro: ${SWARM_SERVICE}=${TARGET_REPLICAS} deixaria '$ENV_NAME' com ${EXTRA_AFTER} réplicas acima do mínimo (máximo ${MAX_EXTRA})." >&2
    exit 2
  fi
fi

log_msg "A iniciar ${DIRECTION}: ${SWARM_SERVICE} ${BEFORE_RUNNING}/${BEFORE_DESIRED} -> ${TARGET_REPLICAS} (${DECISION_REASON})"
mark_evt "${DIRECTION}_started" "${SWARM_SERVICE} ${BEFORE_RUNNING}/${BEFORE_DESIRED}->${TARGET_REPLICAS}"

T0="$(now_s)"
note_updates
docker service scale --detach=true "${SWARM_SERVICE}=${TARGET_REPLICAS}" >/dev/null
WAIT_RC=0
wait_ready "$TIMEOUT_S" || WAIT_RC=$?
T1="$(now_s)"
DURATION_S=$(( T1 - T0 ))

AFTER_PAIR="$(read_replicas || true)"
AFTER_RUNNING=""
AFTER_DESIRED=""
if [[ -n "$AFTER_PAIR" ]]; then
  read -r AFTER_RUNNING AFTER_DESIRED <<< "$AFTER_PAIR"
fi

if (( WAIT_RC != 0 )); then
  FAIL_STATUS="timeout"
  (( WAIT_RC == 2 )) && FAIL_STATUS="rollback_or_paused"
  mark_evt "${DIRECTION}_failed" "${SWARM_SERVICE} status=${FAIL_STATUS} rc=${WAIT_RC} em ${DURATION_S}s"
  FINISHED_UTC="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
  write_result_json "$FAIL_STATUS" "$BEFORE_RUNNING" "$BEFORE_DESIRED" "$AFTER_RUNNING" "$AFTER_DESIRED" "$DURATION_S" "$STARTED_UTC" "$FINISHED_UTC" "$DIRECTION" "skipped"
  die "Falha (${FAIL_STATUS}, rc=${WAIT_RC}) ao aguardar ${SWARM_SERVICE}=${TARGET_REPLICAS} saudável após ${DURATION_S}s."
fi

mark_evt "${DIRECTION}_ready" "${SWARM_SERVICE} ${AFTER_RUNNING}/${AFTER_DESIRED} em ${DURATION_S}s"

PROBES_STATUS="skipped"
if [[ "$VERIFY_PROBES" == true ]]; then
  if [[ "$PARENT_MS" == "gateway" ]]; then
    if curl -sf -m 3 -o /dev/null "$GATEWAY_URL/api/public/login" || curl -sf -m 3 -o /dev/null "$GATEWAY_URL/"; then
      PROBES_STATUS="passed"
    else
      PROBES_STATUS="checked_gateway"
    fi
  elif [[ -n "${DOCKER_HOST:-}" ]]; then
    log_msg "Aviso: DOCKER_HOST remoto detetado ($DOCKER_HOST); replica-probe.sh só corre em engine local (estado: skipped_remote_docker_host)."
    PROBES_STATUS="skipped_remote_docker_host"
  else
    log_msg "A validar réplicas de ${PARENT_MS} com replica-probe.sh..."
    if "$INFRA_ENV_DIR/replica-probe.sh" up "$ENV_NAME" "$PARENT_MS" >/dev/null; then
      PROBES_STATUS="passed"
    else
      PROBES_STATUS="failed"
      "$INFRA_ENV_DIR/replica-probe.sh" down "$ENV_NAME" >/dev/null 2>&1 || true
      FINISHED_UTC="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
      write_result_json "failed_probes" "$BEFORE_RUNNING" "$BEFORE_DESIRED" "$AFTER_RUNNING" "$AFTER_DESIRED" "$DURATION_S" "$STARTED_UTC" "$FINISHED_UTC" "$DIRECTION" "$PROBES_STATUS"
      die "Falha na verificação replica-probe.sh após ${DIRECTION}."
    fi
    "$INFRA_ENV_DIR/replica-probe.sh" down "$ENV_NAME" >/dev/null 2>&1 || true
  fi
fi

FINISHED_UTC="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
log_msg "Concluído ${DIRECTION}: ${SWARM_SERVICE} ${BEFORE_RUNNING}/${BEFORE_DESIRED} -> ${AFTER_RUNNING}/${AFTER_DESIRED} em ${DURATION_S}s (probes=${PROBES_STATUS})"
write_result_json "applied" "$BEFORE_RUNNING" "$BEFORE_DESIRED" "$AFTER_RUNNING" "$AFTER_DESIRED" "$DURATION_S" "$STARTED_UTC" "$FINISHED_UTC" "$DIRECTION" "$PROBES_STATUS"
