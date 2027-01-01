#!/usr/bin/env bash
# Orchestrates the Gradual Release campaign (C-ROLLOUT-REL — ISSUE-23 / #52, ODSOFT 4.1 & 4.4).
# Portable across Linux and Windows Git Bash. Never stores JWT tokens or passwords in results/.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
CAMPAIGNS_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"
COMMON_DIR="$CAMPAIGNS_DIR/common"

# Detect Python 3.8+ portably (Linux / macOS / Windows Git Bash). Each candidate is executed, because on Windows
# 'python3' may be only the Microsoft Store shortcut: it is on the PATH but does not run.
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

ENV_NAME="local-dry-run"
GATEWAY_URL="http://localhost:8000"
FLAG_KEY="enhanced-account-profile"
RATE_RPS=10
STAGE_SECONDS=30
STAGES="0,10,25,50,100"
COHORT_SIZE=100
K6_COHORT_SIZE=20
COHORT_PREFIX="gradual-user"
COHORT_DOMAIN="lms.test"
MAX_P95_MS=300
WARMUP_SECONDS=30
SETUP_GRACE_SECONDS=6
REPETITION=1
TEST_ROLLBACK=false
DRY_RUN=false
OUTPUT_DIR=""
AUTHOR="Daniel Silva"
SERVICE_URLS=()

usage() {
  cat <<'USAGE'
Uso: run-gradual-release.sh [opções]

Opções:
  --env <nome>                Etiqueta do ambiente (ex.: staging, prod, local-dry-run)
  --gateway-url <url>         URL base do Traefik gateway (default: http://localhost:8000)
  --service-url <url>         URL direta de réplica para probes readiness/prometheus (repetível)
  --flag <key>                Chave da feature flag (default: enhanced-account-profile)
  --rate <rps>                Taxa contínua k6 em req/s (default: 10)
  --stage-seconds <seg>       Duração por etapa em segundos (default: 30)
  --stages <csv>              Etapas percentuais (default: 0,10,25,50,100)
  --cohort-size <n>           Tamanho da coorte de verificação inclusão/exclusão (default: 100)
  --k6-cohort-size <n>        Subconjunto da coorte rodado pelo k6 contínuo (default: 20)
  --max-p95-ms <ms>           Gate máximo de latência p95 por etapa (default: 300)
  --warmup-seconds <seg>      Duração do warm-up separado (default: 30)
  --setup-grace-seconds <seg> Espera inicial para o setup() do k6 concluir logins (default: 6)
  --repetition <n>            Número da repetição para metadados e pasta _r<n> (default: 1)
  --test-rollback             Na etapa 25% o gate usa um limite de p95 impossível (0 ms), para provar o recuo para 0%
  --dry-run                   Imprime o plano sem executar pedidos HTTP nem iniciar contentores
  --output-dir <pasta>        Pasta de saída dos resultados
  --author <nome>             Autor registado em run-meta.json (default: Daniel Silva)
  -h, --help                  Mostra esta ajuda

Variáveis de ambiente esperadas (fora de --dry-run):
  LMS_ADMIN_USERNAME / LMS_ADMIN_PASSWORD   Credenciais LIBRARIAN ou ADMIN
  LMS_COHORT_PASSWORD                       Password das contas de teste (opcional)
  COOL_DOWN_SECONDS                         Pausa no fim da execução, antes da seguinte (default: 30)
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --env) ENV_NAME="$2"; shift 2 ;;
    --gateway-url) GATEWAY_URL="$2"; shift 2 ;;
    --service-url) SERVICE_URLS+=("$2"); shift 2 ;;
    --flag) FLAG_KEY="$2"; shift 2 ;;
    --rate) RATE_RPS="$2"; shift 2 ;;
    --stage-seconds) STAGE_SECONDS="$2"; shift 2 ;;
    --stages) STAGES="$2"; shift 2 ;;
    --cohort-size) COHORT_SIZE="$2"; shift 2 ;;
    --k6-cohort-size) K6_COHORT_SIZE="$2"; shift 2 ;;
    --max-p95-ms) MAX_P95_MS="$2"; shift 2 ;;
    --warmup-seconds) WARMUP_SECONDS="$2"; shift 2 ;;
    --setup-grace-seconds) SETUP_GRACE_SECONDS="$2"; shift 2 ;;
    --repetition) REPETITION="$2"; shift 2 ;;
    --test-rollback) TEST_ROLLBACK=true; shift ;;
    --dry-run) DRY_RUN=true; shift ;;
    --output-dir) OUTPUT_DIR="$2"; shift 2 ;;
    --author) AUTHOR="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; usage >&2; exit 2 ;;
  esac
done

IFS=',' read -r -a STAGE_LIST <<< "$STAGES"
NUM_STAGES="${#STAGE_LIST[@]}"
if [[ "$TEST_ROLLBACK" == true ]]; then
  # The stages up to 25%, where the release stops, plus one stage of traffic after the rollback
  NUM_STAGES=0
  for pct in "${STAGE_LIST[@]}"; do NUM_STAGES=$(( NUM_STAGES + 1 )); [[ "$pct" == "25" ]] && break; done
  [[ "$pct" == "25" ]] || { echo "Erro: --test-rollback precisa da etapa 25 em --stages" >&2; exit 2; }
  NUM_STAGES=$(( NUM_STAGES + 1 ))
fi
TOTAL_DURATION_S=$(( NUM_STAGES * STAGE_SECONDS + 15 ))

if [[ -z "$OUTPUT_DIR" ]]; then
  STAMP="$(date -u +%Y%m%d-%H%M%S)"
  SUFFIX="gradual-release"
  [[ "$TEST_ROLLBACK" == true ]] && SUFFIX="gradual-release-rollback"
  OUTPUT_DIR="$SCRIPT_DIR/results/${STAMP}_${ENV_NAME}_${SUFFIX}_r${REPETITION}"
fi

if [[ "$DRY_RUN" == true ]]; then
  echo "[dry-run] env=$ENV_NAME repetition=$REPETITION gateway=$GATEWAY_URL flag=$FLAG_KEY rate=${RATE_RPS}rps"
  echo "[dry-run] stages=${STAGES} stage_seconds=${STAGE_SECONDS}s setup_grace=${SETUP_GRACE_SECONDS}s total_duration=${TOTAL_DURATION_S}s"
  echo "[dry-run] warmup=${WARMUP_SECONDS}s cohort=${COHORT_SIZE} k6_cohort=${K6_COHORT_SIZE} max_p95=${MAX_P95_MS}ms"
  echo "[dry-run] test_rollback=$TEST_ROLLBACK output_dir=$OUTPUT_DIR"
  exit 0
fi

# Resolve k6 runner (native binary or Docker fallback grafana/k6:0.54.0).
# Usage: run_k6 <rate_rps> <duration> <k6 args...>
run_k6() {
  local k6_rate="$1"
  local k6_duration="$2"
  shift 2

  if command -v k6 >/dev/null 2>&1; then
    BASE_URL="$GATEWAY_URL" \
    FLAG_KEY="$FLAG_KEY" \
    RATE_RPS="$k6_rate" \
    DURATION="$k6_duration" \
    COHORT_SIZE="$K6_COHORT_SIZE" \
    COHORT_PREFIX="$COHORT_PREFIX" \
    COHORT_DOMAIN="$COHORT_DOMAIN" \
    LMS_COHORT_PASSWORD="${LMS_COHORT_PASSWORD:-GradualPass!123}" \
    MAX_P95_MS="$MAX_P95_MS" \
      k6 "$@"
  elif command -v docker >/dev/null 2>&1; then
    local mapped_args=()
    local arg
    for arg in "$@"; do
      arg="${arg//"$CAMPAIGNS_DIR"//campaigns}"
      arg="${arg//"$OUTPUT_DIR"//results}"
      mapped_args+=("$arg")
    done
    docker run --rm -i \
      --network host \
      -v "$CAMPAIGNS_DIR:/campaigns:ro" \
      -v "$OUTPUT_DIR:/results" \
      -e BASE_URL="$GATEWAY_URL" \
      -e FLAG_KEY="$FLAG_KEY" \
      -e RATE_RPS="$k6_rate" \
      -e DURATION="$k6_duration" \
      -e COHORT_SIZE="$K6_COHORT_SIZE" \
      -e COHORT_PREFIX="$COHORT_PREFIX" \
      -e COHORT_DOMAIN="$COHORT_DOMAIN" \
      -e LMS_COHORT_PASSWORD="${LMS_COHORT_PASSWORD:-GradualPass!123}" \
      -e MAX_P95_MS="$MAX_P95_MS" \
      grafana/k6:0.54.0 "${mapped_args[@]}"
  else
    echo "Erro: k6 e docker não estão disponíveis." >&2
    exit 1
  fi
}

mkdir -p "$OUTPUT_DIR"
ROLLED_BACK=""
TOKENS_FILE="$(mktemp)"
STOP_FILE="$OUTPUT_DIR/.stop"
METRICS_PID=""
K6_PID=""

# k6 exports what setup() returned, which includes the JWTs of the cohort: they never go to Git
redact_tokens() {
  if [[ -f "$OUTPUT_DIR/k6-summary.json" ]]; then
    sed -i -E 's/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/[redacted]/g' "$OUTPUT_DIR/k6-summary.json"
  fi
}

cleanup() {
  local exit_code=$?
  rm -f "$TOKENS_FILE"
  if [[ -n "$METRICS_PID" ]] && kill -0 "$METRICS_PID" 2>/dev/null; then
    touch "$STOP_FILE"
    wait "$METRICS_PID" || true
    rm -f "$STOP_FILE"
  fi
  if [[ -n "$K6_PID" ]] && kill -0 "$K6_PID" 2>/dev/null; then
    wait "$K6_PID" || true
  fi
  redact_tokens
  exit "$exit_code"
}
trap cleanup EXIT

echo "[1/7] Collecting run metadata (repetition=$REPETITION)..."
"$COMMON_DIR/collect-meta.sh" \
  --campaign rollout-release \
  --scenario "gradual-release" \
  --env "$ENV_NAME" \
  --repetition "$REPETITION" \
  --filter "lms|users|postgres|rabbitmq|traefik" \
  --author "$AUTHOR" \
  --output "$OUTPUT_DIR/run-meta.json"

echo "[2/7] Preparing deterministic cohort (size=$COHORT_SIZE)..."
"${PYTHON_CMD[@]}" "$SCRIPT_DIR/gradual_release_cohort.py" prepare \
  --gateway-url "$GATEWAY_URL" \
  --flag "$FLAG_KEY" \
  --size "$COHORT_SIZE" \
  --prefix "$COHORT_PREFIX" \
  --domain "$COHORT_DOMAIN" \
  --tokens-file "$TOKENS_FILE" \
  --cohort-meta "$OUTPUT_DIR/cohort-meta.json"

echo "[3/7] Resetting feature flag to dark state (0%)..."
"${PYTHON_CMD[@]}" "$SCRIPT_DIR/gradual_release_cohort.py" set-stage \
  --gateway-url "$GATEWAY_URL" \
  --flag "$FLAG_KEY" \
  --enabled true \
  --pct 0 \
  --reason "campaign-reset-0pct"

WARMUP_RATE="$(( RATE_RPS > 2 ? RATE_RPS / 2 : 1 ))"
echo "[4/7] Running separate warm-up (${WARMUP_SECONDS}s at ${WARMUP_RATE}rps, excluded from k6-summary.json)..."
run_k6 "$WARMUP_RATE" "${WARMUP_SECONDS}s" run "$SCRIPT_DIR/gradual-release.js" >/dev/null

echo "[5/7] Starting container/probe telemetry (1s interval) and continuous k6 (${TOTAL_DURATION_S}s at ${RATE_RPS}rps)..."
PROBE_ARGS=()
PROM_ARGS=()
idx=1
for surl in ${SERVICE_URLS[@]+"${SERVICE_URLS[@]}"}; do
  PROBE_ARGS+=(--probe "users_${idx}=${surl%/}/actuator/health/readiness")
  PROM_ARGS+=(--prometheus "users_${idx}=${surl%/}/actuator/prometheus")
  idx=$(( idx + 1 ))
done
if [[ ${#PROM_ARGS[@]} -gt 0 ]]; then
  PROM_ARGS+=(--prometheus-filter '^(feature_flag_|outbox_)')
fi

"$COMMON_DIR/collect-metrics.sh" \
  --output "$OUTPUT_DIR/container-metrics.csv" \
  --interval 1 \
  --filter "lms|users|postgres|rabbitmq|traefik" \
  ${PROBE_ARGS[@]+"${PROBE_ARGS[@]}"} \
  ${PROM_ARGS[@]+"${PROM_ARGS[@]}"} \
  --stop-file "$STOP_FILE" &
METRICS_PID=$!

run_k6 "$RATE_RPS" "${TOTAL_DURATION_S}s" run \
  --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
  --summary-export="$OUTPUT_DIR/k6-summary.json" \
  --out csv="$OUTPUT_DIR/k6-timeseries.csv" \
  "$SCRIPT_DIR/gradual-release.js" &
K6_PID=$!

echo "[6/7] Waiting ${SETUP_GRACE_SECONDS}s for k6 setup(), then stepping through stages: ${STAGES}..."
sleep "$SETUP_GRACE_SECONDS"

# Turns the feature off for everyone at runtime, without a redeploy, and confirms it with the whole cohort
roll_back() {                                              # roll_back <reason>
  ROLLED_BACK="$1"
  echo "[gate] $1 — rolling back to disabled/0% without redeploy." >&2
  "$COMMON_DIR/mark-event.sh" "$OUTPUT_DIR" rollback_triggered "$1"
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/gradual_release_cohort.py" set-stage \
    --gateway-url "$GATEWAY_URL" --flag "$FLAG_KEY" --enabled false --pct 0 --reason "auto-rollback-$1"
  "$COMMON_DIR/mark-event.sh" "$OUTPUT_DIR" rollback_applied "enabled=false pct=0"
  sleep 1
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/gradual_release_cohort.py" verify-stage \
    --gateway-url "$GATEWAY_URL" --flag "$FLAG_KEY" --enabled false --pct 0 \
    --tokens-file "$TOKENS_FILE" --output "$OUTPUT_DIR/stage-0-rollback-audience.json"
  "$COMMON_DIR/mark-event.sh" "$OUTPUT_DIR" rollback_verified "cohort=$COHORT_SIZE"
}

check_stage() {                                            # check_stage [check-stage options]
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/gradual_release_cohort.py" check-stage --run-dir "$OUTPUT_DIR" "$@"
}

for pct in "${STAGE_LIST[@]}"; do
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/gradual_release_cohort.py" set-stage \
    --gateway-url "$GATEWAY_URL" \
    --flag "$FLAG_KEY" \
    --enabled true \
    --pct "$pct" \
    --reason "stage-${pct}"
  "$COMMON_DIR/mark-event.sh" "$OUTPUT_DIR" stage_changed "pct=${pct}"
  stage_end=$(( SECONDS + STAGE_SECONDS ))
  sleep 1
  if ! "${PYTHON_CMD[@]}" "$SCRIPT_DIR/gradual_release_cohort.py" verify-stage \
    --gateway-url "$GATEWAY_URL" \
    --flag "$FLAG_KEY" \
    --enabled true \
    --pct "$pct" \
    --tokens-file "$TOKENS_FILE" \
    --output "$OUTPUT_DIR/stage-${pct}-audience.json"; then
    roll_back "audience_mismatch_at_${pct}"
    break
  fi

  # A failed request stops the stage within 3 s. The p95 is judged at the end, with the traffic of the whole stage
  while (( SECONDS < stage_end - 3 )); do
    sleep 3
    check_stage || { roll_back "failed_requests_at_${pct}"; break 2; }
  done
  (( SECONDS >= stage_end )) || sleep "$(( stage_end - SECONDS ))"

  p95_limit="$MAX_P95_MS"
  if [[ "$TEST_ROLLBACK" == true && "$pct" == "25" ]]; then p95_limit=0; fi
  check_stage --final --max-p95-ms "$p95_limit" || { roll_back "gate_breach_at_${pct}"; break; }
done

wait "$K6_PID" || true
K6_PID=""
redact_tokens
touch "$STOP_FILE"
wait "$METRICS_PID" || true
METRICS_PID=""
rm -f "$STOP_FILE"

# Only the metrics that the analysis reads: k6 writes about 20 rows per request
awk -F, 'NR == 1 || $1 ~ /^(http_reqs|http_req_duration|feature_(on|off)_requests)$/' "$OUTPUT_DIR/k6-timeseries.csv" \
  > "$OUTPUT_DIR/k6-timeseries.tmp" && mv "$OUTPUT_DIR/k6-timeseries.tmp" "$OUTPUT_DIR/k6-timeseries.csv"

echo "[7/7] Generating summaries..."
"${PYTHON_CMD[@]}" "$COMMON_DIR/summarize-run.py" --run-dir "$OUTPUT_DIR"
"${PYTHON_CMD[@]}" "$SCRIPT_DIR/gradual_release_cohort.py" analyze-stages \
  --run-dir "$OUTPUT_DIR" \
  --max-p95-ms "$MAX_P95_MS"

echo "[done] Campaign artifacts written to $OUTPUT_DIR"
sleep "${COOL_DOWN_SECONDS:-30}"   # protocol, section 4.3
if [[ "$TEST_ROLLBACK" == true ]]; then
  # The test only passes if the breach at 25% was the one that stopped the release
  [[ "$ROLLED_BACK" == "gate_breach_at_25" ]] || { echo "[rollback-test] FAIL: expected rollback at 25%, got '${ROLLED_BACK:-none}'" >&2; exit 1; }
elif [[ -n "$ROLLED_BACK" ]]; then
  echo "[gate] Release NOT completed: $ROLLED_BACK" >&2
  exit 1
fi
