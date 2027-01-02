#!/usr/bin/env bash
# Laço de autoscaling baseado em janela deslizante de container-metrics.csv (ISSUE-28 / #57 -> ponte para ISSUE-26 / #55).
# Exige K amostras consecutivas (consecutive_breaches de policy.json) e cooldown antes de invocar scale-service.sh.
# As amostras contam também durante o cooldown, sem agir: a primeira avaliação depois dele já pode mudar a escala.
# Uma escala que falha não termina o laço: conta como mudança para o cooldown e, no fim, o laço sai com erro.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
# No Windows o Python escreve em cp1252 quando a saída é redirecionada, e o registo de decisões tem acentos
export PYTHONIOENCODING=utf-8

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
POLICY_PATH="$SCRIPT_DIR/policy.json"
METRICS_CSV=""
HOST_CPU_CSV=""
INTERVAL_S=10
WINDOW_S=30
DURATION_S=0
STEP_OVERRIDE=""
STOP_FILE=""
EVENTS_DIR=""
LOG_DIR=""
DRY_RUN=false

usage() {
  cat <<'USAGE'
Uso: autoscale-loop.sh [opções]

Opções:
  --env <ambiente>        staging | production | development [default: staging]
  --service <nome|auto>   Serviço escalável ou 'auto' [default: auto]
  --policy <path>         Caminho para policy.json [default: infra/scaling/policy.json]
  --metrics-csv <path>    CSV contínuo de collect-metrics.sh (obrigatório fora de --dry-run)
  --host-cpu-csv <path>   CPU do host [default: host-cpu.csv na pasta do --metrics-csv, se existir]
  --interval <seg>        Intervalo entre avaliações [default: 10]
  --window-s <seg>        Janela deslizante de métricas em segundos [default: 30]
  --duration <seg>        Duração total (0 = até --stop-file ou SIGINT) [default: 0]
  --step <n>              Override do passo de réplicas [default: o 'step' de policy.json]
  --stop-file <path>      Termina de forma limpa quando este ficheiro existir
  --events-dir <pasta>    Passado a scale-service.sh para marcar eventos em events.csv
  --log-dir <pasta>       Guarda autoscale-decisions.jsonl e logs de scaling
  --dry-run               Executa 1 iteração de simulação sem alterar réplicas
  -h, --help              Mostra esta ajuda
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --env) ENV_NAME="$2"; shift 2 ;;
    --service) SERVICE="$2"; shift 2 ;;
    --policy) POLICY_PATH="$2"; shift 2 ;;
    --metrics-csv) METRICS_CSV="$2"; shift 2 ;;
    --host-cpu-csv) HOST_CPU_CSV="$2"; shift 2 ;;
    --interval) INTERVAL_S="$2"; shift 2 ;;
    --window-s) WINDOW_S="$2"; shift 2 ;;
    --duration) DURATION_S="$2"; shift 2 ;;
    --step) STEP_OVERRIDE="$2"; shift 2 ;;
    --stop-file) STOP_FILE="$2"; shift 2 ;;
    --events-dir) EVENTS_DIR="$2"; shift 2 ;;
    --log-dir) LOG_DIR="$2"; shift 2 ;;
    --dry-run) DRY_RUN=true; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; usage >&2; exit 2 ;;
  esac
done

STEP_LABEL="${STEP_OVERRIDE:-policy}"

if [[ "$DRY_RUN" == true && -z "$METRICS_CSV" ]]; then
  echo "[autoscale-loop] [dry-run] Sem --metrics-csv: a validar policy.json e interface de scale-service.sh."
  "$SCRIPT_DIR/scale-service.sh" \
    --env "$ENV_NAME" \
    --service "$([[ "$SERVICE" == "auto" ]] && echo books-query || echo "$SERVICE")" \
    --replicas 2 \
    --policy "$POLICY_PATH" \
    --dry-run
  echo "[autoscale-loop] [dry-run] Ciclo simulado concluído (interval=${INTERVAL_S}s window=${WINDOW_S}s step=${STEP_LABEL})."
  exit 0
fi

if [[ -z "$METRICS_CSV" ]]; then
  echo "Erro: --metrics-csv é obrigatório fora de --dry-run." >&2
  usage >&2
  exit 2
fi

# Ler consecutive_breaches de policy.json.
THRESHOLDS="$("${PYTHON_CMD[@]}" - "$POLICY_PATH" <<'PY' | tr -d '\r'
import json, sys
p = json.loads(open(sys.argv[1], encoding="utf-8").read())
print(int(p["rules"]["scale_up"].get("consecutive_breaches", 2)))
print(int(p["rules"]["scale_down"].get("consecutive_breaches", 3)))
PY
)"
mapfile -t tlines <<< "$THRESHOLDS"
UP_STREAK_REQ="${tlines[0]}"
DOWN_STREAK_REQ="${tlines[1]}"

if [[ "$DRY_RUN" == false && -n "$LOG_DIR" ]]; then
  mkdir -p "$LOG_DIR"
fi

START_EPOCH="$(date +%s)"
LAST_SCALE_EPOCH=""     # quando a última mudança ficou pronta
LAST_DECISION_EPOCH=""  # quando foi decidida; a política diz de qual dos dois conta o cooldown de cada regra
LAST_CANDIDATE_SVC=""
UP_STREAK=0
DOWN_STREAK=0
ITER=0
FAILED_SCALES=0

echo "[autoscale-loop] A iniciar env=$ENV_NAME service=$SERVICE csv=$METRICS_CSV interval=${INTERVAL_S}s window=${WINDOW_S}s step=$STEP_LABEL up_req=$UP_STREAK_REQ down_req=$DOWN_STREAK_REQ dry_run=$DRY_RUN"

while true; do
  if [[ -n "$STOP_FILE" && -f "$STOP_FILE" ]]; then
    echo "[autoscale-loop] Stop-file detetado ($STOP_FILE). A terminar."
    break
  fi
  NOW_EPOCH="$(date +%s)"
  if (( DURATION_S > 0 && NOW_EPOCH - START_EPOCH >= DURATION_S )); then
    echo "[autoscale-loop] Duração máxima atingida (${DURATION_S}s). A terminar."
    break
  fi

  ITER=$(( ITER + 1 ))
  if [[ ! -f "$METRICS_CSV" ]]; then
    echo "[autoscale-loop] Iter $ITER: a aguardar criação de $METRICS_CSV..."
    [[ "$DRY_RUN" == true ]] && break
    sleep "$INTERVAL_S"
    continue
  fi

  EVAL_ARGS=(
    --policy "$POLICY_PATH"
    --env "$ENV_NAME"
    --service "$SERVICE"
    --metrics-csv "$METRICS_CSV"
    --window-s "$WINDOW_S"
    --now-epoch "$NOW_EPOCH"
  )
  if [[ -n "$STEP_OVERRIDE" ]]; then
    EVAL_ARGS+=(--step "$STEP_OVERRIDE")
  fi
  if [[ -n "$LAST_SCALE_EPOCH" ]]; then
    EVAL_ARGS+=(--last-scale-epoch "$LAST_SCALE_EPOCH" --last-decision-epoch "$LAST_DECISION_EPOCH")
  fi
  if [[ -n "$HOST_CPU_CSV" ]]; then
    EVAL_ARGS+=(--host-cpu-csv "$HOST_CPU_CSV")
  fi

  DECISION_RAW="$("${PYTHON_CMD[@]}" "$SCRIPT_DIR/evaluate-scaling.py" "${EVAL_ARGS[@]+"${EVAL_ARGS[@]}"}")"
  if [[ "$DRY_RUN" == false && -n "$LOG_DIR" ]]; then
    printf '%s\n' "$DECISION_RAW" | "${PYTHON_CMD[@]}" -c 'import json,sys; print(json.dumps(json.loads(sys.stdin.read()), ensure_ascii=False))' >> "$LOG_DIR/autoscale-decisions.jsonl"
  fi

  PARSED="$("${PYTHON_CMD[@]}" -c '
import json, sys
d = json.loads(sys.stdin.read())
print(d.get("action", "hold"))
print(d.get("service", ""))
print(d.get("current_replicas", ""))
print(d.get("target_replicas", ""))
print((d.get("reason", "") or "").replace("\n", " "))
# O que a amostra pede: em cooldown a ação é hold, mas a amostra conta na mesma. Uma subida recusada por falta de
# folga no host ou de lugar no ambiente não conta: para subir são precisas amostras seguidas em que era possível
print(d.get("candidate_action" if d.get("cooldown_active") else "action", "hold"))
' <<< "$DECISION_RAW" | tr -d '\r')"
  mapfile -t dlines <<< "$PARSED"
  ACTION="${dlines[0]:-hold}"
  RES_SVC="${dlines[1]:-}"
  CUR_R="${dlines[2]:-}"
  TGT_R="${dlines[3]:-}"
  REASON="${dlines[4]:-}"
  BREACH="${dlines[5]:-hold}"

  case "$BREACH" in
    scale_up)
      if [[ "$RES_SVC" != "$LAST_CANDIDATE_SVC" ]]; then
        UP_STREAK=1
        DOWN_STREAK=0
      else
        UP_STREAK=$(( UP_STREAK + 1 ))
        DOWN_STREAK=0
      fi
      LAST_CANDIDATE_SVC="$RES_SVC"
      ;;
    scale_down)
      if [[ "$RES_SVC" != "$LAST_CANDIDATE_SVC" ]]; then
        DOWN_STREAK=1
        UP_STREAK=0
      else
        DOWN_STREAK=$(( DOWN_STREAK + 1 ))
        UP_STREAK=0
      fi
      LAST_CANDIDATE_SVC="$RES_SVC"
      ;;
    *)
      UP_STREAK=0
      DOWN_STREAK=0
      LAST_CANDIDATE_SVC=""
      ;;
  esac

  echo "[autoscale-loop] Iter $ITER: action=$ACTION svc=$RES_SVC ${CUR_R}->${TGT_R} streaks=(up=$UP_STREAK/$UP_STREAK_REQ down=$DOWN_STREAK/$DOWN_STREAK_REQ) | $REASON"

  TRIGGER=false
  if [[ "$ACTION" == "scale_up" && "$UP_STREAK" -ge "$UP_STREAK_REQ" ]]; then
    TRIGGER=true
  elif [[ "$ACTION" == "scale_down" && "$DOWN_STREAK" -ge "$DOWN_STREAK_REQ" ]]; then
    TRIGGER=true
  fi

  if [[ "$TRIGGER" == true ]]; then
    SCALE_ARGS=(
      --env "$ENV_NAME"
      --service "$RES_SVC"
      --replicas "$TGT_R"
      --policy "$POLICY_PATH"
    )
    if [[ -n "$EVENTS_DIR" ]]; then
      SCALE_ARGS+=(--events-dir "$EVENTS_DIR")
    fi
    if [[ "$DRY_RUN" == false && -n "$LOG_DIR" ]]; then
      SCALE_ARGS+=(--out-json "$LOG_DIR/scale-iter-${ITER}.json" --log-file "$LOG_DIR/autoscale.log")
    fi
    if [[ "$DRY_RUN" == true ]]; then
      SCALE_ARGS+=(--dry-run)
    fi

    if "$SCRIPT_DIR/scale-service.sh" "${SCALE_ARGS[@]+"${SCALE_ARGS[@]}"}"; then
      :
    else
      RC=$?
      FAILED_SCALES=$(( FAILED_SCALES + 1 ))
      echo "[autoscale-loop] Aviso: scale-service.sh falhou (exit=$RC) em $RES_SVC ${CUR_R}->${TGT_R}. O laço continua e volta a avaliar depois do cooldown." >&2
    fi
    UP_STREAK=0
    DOWN_STREAK=0
    LAST_CANDIDATE_SVC=""
    if [[ "$DRY_RUN" == false ]]; then
      LAST_SCALE_EPOCH="$(date +%s)"
      LAST_DECISION_EPOCH="$NOW_EPOCH"
    fi
  fi

  if [[ "$DRY_RUN" == true ]]; then
    break
  fi
  sleep "$INTERVAL_S"
done

if (( FAILED_SCALES > 0 )); then
  echo "[autoscale-loop] Terminado com $FAILED_SCALES operação(ões) de escala falhada(s)." >&2
  exit 1
fi
