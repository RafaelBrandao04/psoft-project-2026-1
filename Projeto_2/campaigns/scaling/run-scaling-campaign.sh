#!/usr/bin/env bash
# Orquestrador da campanha C-SCALE (ISSUE-28 / #57 — ODSOFT 3.5).
# Fases:
#   1) Baseline (2 réplicas): reutiliza --baseline-dirs (ISSUE-25) ou executa n repetições via run-load.sh
#   2) Decisão: invoca evaluate-scaling.py sobre as pastas baseline -> scaling-decision.{json,md}
#   3) Scale-up: invoca scale-service.sh (ex.: 2 -> 4 réplicas) e regista logs/M8
#   4) Nova medição pós-scaling: repete o mesmo perfil de carga via run-load.sh
#   5) Comparação antes/depois: summarize-run.py --baseline ... --candidate ...
#   6) Scale-down & verificação: regressa a min_replicas e valida com verify.sh
#
# Em --dry-run NUNCA cria Projeto_2/campaigns/scaling/results/.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
CAMPAIGNS_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
COMMON_DIR="$CAMPAIGNS_DIR/common"
LOAD_DIR="$CAMPAIGNS_DIR/load"
INFRA_ENV_DIR="$(cd "$CAMPAIGNS_DIR/../infra/environments" && pwd)"
SCALING_DIR="$(cd "$CAMPAIGNS_DIR/../infra/scaling" && pwd)"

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
SERVICE="auto"
BASELINE_DIRS_CSV=""
POLICY_PATH="$SCALING_DIR/policy.json"
TARGET_REPLICAS_OVERRIDE=""
REPETITIONS=3
COOLDOWN_S=30
RATE_RPS=60
WARMUP_RATE_RPS=15
DURATION_S=120
WARMUP_S=30
BASE_URL=""
PROTOCOL_VERSION="v1.0-frozen"
RUN_PROPAGATION_LAG=false
RESULTS_ROOT="$SCRIPT_DIR/results"
AUTHOR="Daniel Silva"
SKIP_SCALE_DOWN=false
DRY_RUN=false

usage() {
  cat <<'USAGE'
Uso: run-scaling-campaign.sh [opções]

Opções:
  --env <ambiente>              staging | production [default: staging]
  --service <nome|auto>         Serviço escalável ou 'auto' [default: auto]
  --baseline-dirs <d1,d2,...>   Pastas existentes da ISSUE-25 (opcional; se omitido corre run-load.sh)
  --policy <path>               Caminho para policy.json [default: infra/scaling/policy.json]
  --target-replicas <N>         Mede com N réplicas mesmo que a política decida hold (a decisão fica registada)
  --repetitions <n>             Número de repetições por configuração [default: 3]
  --cooldown <seg>              Pausa sem tráfego entre repetições [default: 30]
  --rate <rps>                  Taxa de carga de pico (>Y) [default: 60]
  --warmup-rate <rps>           Taxa de warm-up separado [default: 15]
  --duration <seg>              Duração da janela de medição [default: 120]
  --warmup-seconds <seg>        Duração do warm-up separado [default: 30]
  --base-url <url>              URL base do gateway [default: :8300 staging | :8400 production]
  --protocol-version <ver>      Versão do protocolo [default: v1.0-frozen]
  --propagation-lag             Ativa sonda QA-PERF-03 nas execuções k6
  --results-root <pasta>        Pasta raiz de saída [default: campaigns/scaling/results]
  --author <nome>               Autor registado em run-meta.json [default: Daniel Silva]
  --skip-scale-down             Não repõe min_replicas no fim (apenas diagnóstico)
  --dry-run                     Imprime o plano sem executar Docker nem criar results/
  -h, --help                    Mostra esta ajuda
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --env) ENV_NAME="$2"; shift 2 ;;
    --service) SERVICE="$2"; shift 2 ;;
    --baseline-dirs) BASELINE_DIRS_CSV="$2"; shift 2 ;;
    --policy) POLICY_PATH="$2"; shift 2 ;;
    --target-replicas) TARGET_REPLICAS_OVERRIDE="$2"; shift 2 ;;
    --repetitions) REPETITIONS="$2"; shift 2 ;;
    --cooldown) COOLDOWN_S="$2"; shift 2 ;;
    --rate) RATE_RPS="$2"; shift 2 ;;
    --warmup-rate) WARMUP_RATE_RPS="$2"; shift 2 ;;
    --duration) DURATION_S="$2"; shift 2 ;;
    --warmup-seconds) WARMUP_S="$2"; shift 2 ;;
    --base-url) BASE_URL="$2"; shift 2 ;;
    --protocol-version) PROTOCOL_VERSION="$2"; shift 2 ;;
    --propagation-lag) RUN_PROPAGATION_LAG=true; shift ;;
    --results-root) RESULTS_ROOT="$2"; shift 2 ;;
    --author) AUTHOR="$2"; shift 2 ;;
    --skip-scale-down) SKIP_SCALE_DOWN=true; shift ;;
    --dry-run) DRY_RUN=true; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; usage >&2; exit 2 ;;
  esac
done

case "$ENV_NAME" in
  staging|production) ;;
  *) echo "Ambiente inválido para C-SCALE: '$ENV_NAME' (esperado: staging | production)." >&2; exit 2 ;;
esac

ENV_BOUNDS="$("${PYTHON_CMD[@]}" - "$POLICY_PATH" "$ENV_NAME" <<'PY' | tr -d '\r'
import json, sys
p = json.loads(open(sys.argv[1], encoding="utf-8").read())
env_cfg = p["environments"][sys.argv[2]]
print(env_cfg["min_replicas"])
print(env_cfg["max_replicas"])
print(env_cfg["default_target_service"])
print(env_cfg["stack"])
PY
)"
mapfile -t ebounds <<< "$ENV_BOUNDS"
MIN_REPLICAS="${ebounds[0]}"
MAX_REPLICAS="${ebounds[1]}"
DEFAULT_SVC="${ebounds[2]}"
STACK="${ebounds[3]}"

if [[ -z "$BASE_URL" ]]; then
  if [[ "$ENV_NAME" == "production" ]]; then
    BASE_URL="http://localhost:8400"
  else
    BASE_URL="http://localhost:8300"
  fi
fi

STAMP="$(date -u +%Y%m%d-%H%M%S)"
CAMPAIGN_DIR="$RESULTS_ROOT/${STAMP}_c-scale_${ENV_NAME}"

if [[ "$DRY_RUN" == false ]]; then
  mkdir -p "$CAMPAIGN_DIR"
fi

RESOLVED_TARGET="${TARGET_REPLICAS_OVERRIDE:-$MAX_REPLICAS}"
RESOLVED_SERVICE="$([[ "$SERVICE" == "auto" ]] && echo "$DEFAULT_SVC" || echo "$SERVICE")"
SCALED_UP_PENDING_RESTORE=false
HOST_PID=""
HOST_STOP_FILE=""

# CPU total da máquina durante cada medição: fica na decisão, que avisa se o host não tiver folga
start_host_cpu() {
  HOST_STOP_FILE="$1/.stop-host-cpu"
  rm -f "$HOST_STOP_FILE"
  "${PYTHON_CMD[@]}" "$CAMPAIGNS_DIR/elasticity/host_cpu.py" "$1/host-cpu.csv" "$HOST_STOP_FILE" &
  HOST_PID=$!
}

stop_host_cpu() {
  [[ -n "$HOST_PID" ]] || return 0
  touch "$HOST_STOP_FILE"
  wait "$HOST_PID" || echo "Aviso: o registo da CPU do host terminou com erro." >&2
  rm -f "$HOST_STOP_FILE"
  HOST_PID=""
}

on_exit() {
  local rc=$?
  stop_host_cpu
  if (( rc != 0 )) && [[ "$SCALED_UP_PENDING_RESTORE" == true ]]; then
    echo "AVISO: campanha terminou com erro (exit=$rc) após scale-up. Repor manualmente:" >&2
    echo "  $SCALING_DIR/scale-service.sh --env $ENV_NAME --service $RESOLVED_SERVICE --replicas $MIN_REPLICAS --policy $POLICY_PATH" >&2
  fi
  exit "$rc"
}
trap on_exit EXIT

LOAD_EXTRA=()
if [[ "$ENV_NAME" != "staging" ]]; then
  # run-load.sh fixa replica-probe.sh em 'staging'; para outros ambientes validamos via scale-service.sh --verify-probes.
  LOAD_EXTRA+=(--no-replica-probe)
fi
if [[ "$RUN_PROPAGATION_LAG" == true ]]; then
  LOAD_EXTRA+=(--propagation-lag)
fi
if [[ "$DRY_RUN" == true ]]; then
  LOAD_EXTRA+=(--dry-run)
fi

run_load_group() {
  local label="$1"
  local out_prefix="$2"
  local -n out_arr_ref="$3"
  local r run_dir
  for (( r = 1; r <= REPETITIONS; r++ )); do
    run_dir="$CAMPAIGN_DIR/${out_prefix}_r${r}"
    out_arr_ref+=("$run_dir")
    echo "=== [C-SCALE] Fase=${label} | Repetição=${r}/${REPETITIONS} ==="
    if [[ "$DRY_RUN" == false ]]; then
      mkdir -p "$run_dir"
      start_host_cpu "$run_dir"
    fi
    "$LOAD_DIR/run-load.sh" \
      --target staging \
      --env "$ENV_NAME" \
      --filter "^${STACK}_" \
      --profile peak \
      --scenario "$label" \
      --base-url "$BASE_URL" \
      --rate "$RATE_RPS" \
      --warmup-rate "$WARMUP_RATE_RPS" \
      --duration "$DURATION_S" \
      --warmup-seconds "$WARMUP_S" \
      --repetition "$r" \
      --protocol-version "$PROTOCOL_VERSION" \
      --author "$AUTHOR" \
      --output-dir "$run_dir" \
      ${LOAD_EXTRA[@]+"${LOAD_EXTRA[@]}"}
    stop_host_cpu

    if [[ "$DRY_RUN" == false && "$COOLDOWN_S" -gt 0 ]]; then
      echo "    Cool-down ${COOLDOWN_S}s..."
      sleep "$COOLDOWN_S"
    fi
  done
}

# Fase 1: Baseline (2 réplicas)
BASELINE_DIRS=()
if [[ -n "$BASELINE_DIRS_CSV" ]]; then
  IFS=',' read -r -a RAW_BASELINE_DIRS <<< "$BASELINE_DIRS_CSV"
  for d in "${RAW_BASELINE_DIRS[@]}"; do
    trimmed="$(echo "$d" | sed -e 's/^[[:space:]]*//' -e 's/[[:space:]]*$//')"
    [[ -n "$trimmed" ]] || continue
    if [[ "$DRY_RUN" == false && ! -d "$trimmed" ]]; then
      echo "Erro: pasta baseline não encontrada: '$trimmed'" >&2
      exit 1
    fi
    BASELINE_DIRS+=("$trimmed")
  done
  if (( ${#BASELINE_DIRS[@]} == 0 )); then
    echo "Erro: --baseline-dirs não contém nenhuma pasta válida." >&2
    exit 2
  fi
  echo "=== [C-SCALE] Fase 1: A reutilizar ${#BASELINE_DIRS[@]} pasta(s) baseline da ISSUE-25 ==="
else
  run_load_group "${ENV_NAME}-${MIN_REPLICAS}replicas-peak" "baseline-${MIN_REPLICAS}r" BASELINE_DIRS
fi

# Fase 2: Avaliação declarativa da decisão
echo "=== [C-SCALE] Fase 2: Avaliação da política de scaling ==="
DECISION_JSON="$CAMPAIGN_DIR/scaling-decision.json"
DECISION_MD="$CAMPAIGN_DIR/scaling-decision.md"

if [[ "$DRY_RUN" == true ]]; then
  echo "[dry-run] python3 $SCALING_DIR/evaluate-scaling.py --policy $POLICY_PATH --env $ENV_NAME --service $SERVICE --run-dir <baseline...> --out-json $DECISION_JSON --out-md $DECISION_MD"
else
  EVAL_ARGS=(--policy "$POLICY_PATH" --env "$ENV_NAME" --service "$SERVICE" --out-json "$DECISION_JSON" --out-md "$DECISION_MD")
  for d in "${BASELINE_DIRS[@]}"; do
    EVAL_ARGS+=(--run-dir "$d")
  done
  "${PYTHON_CMD[@]}" "$SCALING_DIR/evaluate-scaling.py" "${EVAL_ARGS[@]+"${EVAL_ARGS[@]}"}" >/dev/null
  PARSED_DEC="$("${PYTHON_CMD[@]}" - "$DECISION_JSON" <<'PY' | tr -d '\r'
import json, sys
d = json.loads(open(sys.argv[1], encoding="utf-8").read())
print(d.get("service", ""))
print(d.get("target_replicas", ""))
print(d.get("action", ""))
print((d.get("reason", "") or "").replace("\n", " "))
PY
)"
  mapfile -t dec_lines <<< "$PARSED_DEC"
  RESOLVED_SERVICE="${dec_lines[0]:-$RESOLVED_SERVICE}"
  DEC_TARGET="${dec_lines[1]:-$RESOLVED_TARGET}"
  DEC_ACTION="${dec_lines[2]:-hold}"
  if [[ -n "$TARGET_REPLICAS_OVERRIDE" ]]; then
    RESOLVED_TARGET="$TARGET_REPLICAS_OVERRIDE"
  else
    RESOLVED_TARGET="$DEC_TARGET"
  fi
  echo "[C-SCALE] Decisão: action=$DEC_ACTION service=$RESOLVED_SERVICE target=$DEC_TARGET | ${dec_lines[3]:-}"
  if [[ "$DEC_ACTION" != "scale_up" && -z "$TARGET_REPLICAS_OVERRIDE" ]]; then
    echo "[C-SCALE] Aviso: política devolveu '$DEC_ACTION' (sem --target-replicas override). A campanha regista hold e termina sem escalar."
    exit 0
  elif [[ "$DEC_ACTION" != "scale_up" ]]; then
    echo "[C-SCALE] Escala pedida por --target-replicas ($RESOLVED_TARGET) contra a decisão '$DEC_ACTION' da política, que fica registada em scaling-decision.json."
  fi
fi

# Fase 3: Scale-up
echo "=== [C-SCALE] Fase 3: Scale-up (${RESOLVED_SERVICE} -> ${RESOLVED_TARGET} réplicas) ==="
if [[ "$DRY_RUN" == true ]]; then
  SCALE_UP_ARGS=(
    --env "$ENV_NAME"
    --service "$RESOLVED_SERVICE"
    --replicas "$RESOLVED_TARGET"
    --policy "$POLICY_PATH"
    --dry-run
  )
elif [[ -n "$TARGET_REPLICAS_OVERRIDE" ]]; then
  SCALE_UP_ARGS=(
    --env "$ENV_NAME"
    --service "$RESOLVED_SERVICE"
    --replicas "$RESOLVED_TARGET"
    --policy "$POLICY_PATH"
    --events-dir "$CAMPAIGN_DIR"
    --verify-probes
    --out-json "$CAMPAIGN_DIR/scale-up-result.json"
    --log-file "$CAMPAIGN_DIR/scaling.log"
  )
else
  SCALE_UP_ARGS=(
    --env "$ENV_NAME"
    --decision-json "$DECISION_JSON"
    --policy "$POLICY_PATH"
    --events-dir "$CAMPAIGN_DIR"
    --verify-probes
    --out-json "$CAMPAIGN_DIR/scale-up-result.json"
    --log-file "$CAMPAIGN_DIR/scaling.log"
  )
fi
if [[ "$DRY_RUN" == false ]]; then
  SCALED_UP_PENDING_RESTORE=true
fi
"$SCALING_DIR/scale-service.sh" "${SCALE_UP_ARGS[@]+"${SCALE_UP_ARGS[@]}"}"

# Fase 4: Nova medição pós-scaling sob a mesma carga
AFTER_DIRS=()
run_load_group "${ENV_NAME}-${RESOLVED_TARGET}replicas-peak" "scaled-${RESOLVED_TARGET}r" AFTER_DIRS

# Fase 5: Comparação quantitativa antes vs. depois
echo "=== [C-SCALE] Fase 5: Comparação antes vs. depois ==="
CMP_MD="$CAMPAIGN_DIR/compare-before-after-scaling.md"
CMP_JSON="$CAMPAIGN_DIR/compare-before-after-scaling.json"
if [[ "$DRY_RUN" == true ]]; then
  echo "[dry-run] python3 $COMMON_DIR/summarize-run.py --baseline <baseline...> --candidate <scaled...> --out-md $CMP_MD --out-json $CMP_JSON"
else
  "${PYTHON_CMD[@]}" "$COMMON_DIR/summarize-run.py" \
    --baseline "${BASELINE_DIRS[@]}" \
    --candidate "${AFTER_DIRS[@]}" \
    --out-md "$CMP_MD" \
    --out-json "$CMP_JSON"
fi

# Fase 6: Scale-down de retorno e verificação final do ambiente
if [[ "$SKIP_SCALE_DOWN" == false ]]; then
  echo "=== [C-SCALE] Fase 6: Scale-down (${RESOLVED_SERVICE} -> ${MIN_REPLICAS} réplicas) e verify.sh ==="
  SCALE_DOWN_ARGS=(
    --env "$ENV_NAME"
    --service "$RESOLVED_SERVICE"
    --replicas "$MIN_REPLICAS"
    --policy "$POLICY_PATH"
  )
  if [[ "$DRY_RUN" == true ]]; then
    SCALE_DOWN_ARGS+=(--dry-run)
    echo "[dry-run] $INFRA_ENV_DIR/verify.sh $ENV_NAME"
  else
    SCALE_DOWN_ARGS+=(--events-dir "$CAMPAIGN_DIR" --verify-probes --out-json "$CAMPAIGN_DIR/scale-down-result.json" --log-file "$CAMPAIGN_DIR/scaling.log")
  fi
  "$SCALING_DIR/scale-service.sh" "${SCALE_DOWN_ARGS[@]+"${SCALE_DOWN_ARGS[@]}"}"
  SCALED_UP_PENDING_RESTORE=false
  if [[ "$DRY_RUN" == false ]]; then
    "$INFRA_ENV_DIR/verify.sh" "$ENV_NAME"
  fi
else
  echo "=== [C-SCALE] Fase 6: Ignorada (--skip-scale-down) ==="
fi

echo ">>> Campanha C-SCALE concluída (env=$ENV_NAME, service=$RESOLVED_SERVICE, dry_run=$DRY_RUN)."
if [[ "$DRY_RUN" == false ]]; then
  echo "    Resultados em: $CAMPAIGN_DIR"
fi
