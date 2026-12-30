#!/usr/bin/env bash
# Executa uma repetição de carga (ISSUE-25 / #54 — ODSOFT 3.4 & ARQSOFT 2.4).
# Portável entre Linux e Windows Git Bash. Nunca guarda credenciais ou JWT em results/.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
CAMPAIGNS_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
COMMON_DIR="$CAMPAIGNS_DIR/common"
INFRA_ENV_DIR="$(cd "$CAMPAIGNS_DIR/../infra/environments" && pwd)"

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

TARGET="staging"
PROFILE="nominal"
ENV_NAME=""
SCENARIO=""
BASE_URL=""
AUTH_URL=""
RATE_RPS=""
WARMUP_RATE_RPS=""
DURATION_S=""
STAGES=""
CAMPAIGN="load"
WARMUP_S=""
MAX_VUS=""
P95_MS=""
P99_MS=""
WRITE_P95_MS="300"
ERR_RATE="0.01"
ENABLE_WRITES="true"
REPETITION=1
PROTOCOL_VERSION="v0.11-pre-freeze"
FILTER=""
ORCHESTRATOR=""
USE_REPLICA_PROBE="auto"
REPLICA_PROBE_ENV="staging"
RUN_PROPAGATION_LAG=false
LAG_SAMPLES=20
LAG_MAX_P95_MS=""
CI_GATE=false
DRY_RUN=false
OUTPUT_DIR=""
K6_IMAGE="${K6_IMAGE:-grafana/k6:0.54.0}"
K6_RUNNER="${K6_RUNNER:-auto}"
AUTHOR="Daniel Silva"
NOTES=""

usage() {
  cat <<'USAGE'
Uso: run-load.sh [opções]

Opções:
  --target <alvo>             p1 | staging | p2-1replica | local [default: staging]
  --profile <perfil>          nominal | peak | custom [default: nominal]
  --env <nome>                Etiqueta de ambiente para run-meta.json
  --scenario <nome>           Etiqueta do cenário (default: <target>-<profile>)
  --base-url <url>            URL base do serviço/gateway
  --auth-url <url>            URL de autenticação (default: --base-url)
  --rate <rps>                Taxa de medição em req/s (nominal: 20, peak: 60)
  --warmup-rate <rps>         Taxa de warm-up em req/s (nominal: 5, peak: 15)
  --duration <seg>            Duração da janela de medição (default: 120)
  --stages <s:rps,...>        Perfil em patamares (ex.: 60:20,180:120,180:20); substitui --rate e --duration
  --campaign <nome>           Campanha registada em run-meta.json (default: load)
  --warmup-seconds <seg>      Duração do warm-up separado (default: 30)
  --max-vus <n>               maxVUs para executor constante do k6 (opcional)
  --p95-ms <ms>               Critério p95 global (default: 300)
  --p99-ms <ms>               Critério p99 global (default: 600)
  --write-p95-ms <ms>         Critério p95 das escritas QA-PERF-02 (default: 300)
  --err-rate <float>          Taxa de erro máxima (default: 0.01 = 1%)
  --enable-writes <bool>      true | false (default: true)
  --repetition <n>            Número da repetição (default: 1)
  --protocol-version <ver>    Versão do protocolo (default: v0.11-pre-freeze)
  --filter <regex>            Filtro de contentores/serviços Docker
  --orchestrator <modo>       auto | compose | swarm | host
  --use-replica-probe         Ativa replica-probe.sh (por omissão em staging/p2-1replica)
  --no-replica-probe          Desativa replica-probe.sh
  --propagation-lag           Corre sonda QA-PERF-03 em paralelo durante a medição
  --lag-samples <n>           Número de amostras da sonda QA-PERF-03 (default: 20)
  --lag-max-p95-ms <ms>       SLA p95 da sonda QA-PERF-03 (default: 1000 nominal / 5000 peak)
  --ci-gate                   Ativa ENFORCE_THRESHOLDS=true e propaga exit code do k6
  --dry-run                   Imprime o plano sem executar pedidos nem contentores
  --output-dir <pasta>        Pasta de saída dos resultados
  --author <nome>             Autor registado em run-meta.json (default: Daniel Silva)
  --notes <texto>             Notas opcionais em run-meta.json
  -h, --help                  Mostra esta ajuda

Variáveis de ambiente esperadas (fora de --dry-run):
  LMS_USERNAME / LMS_PASSWORD Credenciais LIBRARIAN (ex.: maria@gmail.com)

Variáveis opcionais:
  K6_RUNNER                   auto | docker | native [default: auto = k6 do host só se for a versão de K6_IMAGE]
  K6_IMAGE                    Imagem do k6 [default: grafana/k6:0.54.0, a mesma das outras campanhas]
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --target) TARGET="$2"; shift 2 ;;
    --profile) PROFILE="$2"; shift 2 ;;
    --env) ENV_NAME="$2"; shift 2 ;;
    --scenario) SCENARIO="$2"; shift 2 ;;
    --base-url) BASE_URL="$2"; shift 2 ;;
    --auth-url) AUTH_URL="$2"; shift 2 ;;
    --rate) RATE_RPS="$2"; shift 2 ;;
    --warmup-rate) WARMUP_RATE_RPS="$2"; shift 2 ;;
    --duration) DURATION_S="$2"; shift 2 ;;
    --stages) STAGES="$2"; shift 2 ;;
    --campaign) CAMPAIGN="$2"; shift 2 ;;
    --warmup-seconds) WARMUP_S="$2"; shift 2 ;;
    --max-vus) MAX_VUS="$2"; shift 2 ;;
    --p95-ms) P95_MS="$2"; shift 2 ;;
    --p99-ms) P99_MS="$2"; shift 2 ;;
    --write-p95-ms) WRITE_P95_MS="$2"; shift 2 ;;
    --err-rate) ERR_RATE="$2"; shift 2 ;;
    --enable-writes) ENABLE_WRITES="$2"; shift 2 ;;
    --repetition) REPETITION="$2"; shift 2 ;;
    --protocol-version) PROTOCOL_VERSION="$2"; shift 2 ;;
    --filter) FILTER="$2"; shift 2 ;;
    --orchestrator) ORCHESTRATOR="$2"; shift 2 ;;
    --use-replica-probe) USE_REPLICA_PROBE="true"; shift ;;
    --no-replica-probe) USE_REPLICA_PROBE="false"; shift ;;
    --propagation-lag) RUN_PROPAGATION_LAG=true; shift ;;
    --lag-samples) LAG_SAMPLES="$2"; shift 2 ;;
    --lag-max-p95-ms) LAG_MAX_P95_MS="$2"; shift 2 ;;
    --ci-gate) CI_GATE=true; shift ;;
    --dry-run) DRY_RUN=true; shift ;;
    --output-dir) OUTPUT_DIR="$2"; shift 2 ;;
    --author) AUTHOR="$2"; shift 2 ;;
    --notes) NOTES="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; usage >&2; exit 2 ;;
  esac
done

case "$TARGET" in
  p1)
    : "${BASE_URL:=http://localhost:8080}"
    : "${ENV_NAME:=p1-monolith}"
    : "${ORCHESTRATOR:=compose}"
    : "${FILTER:=monolith}"
    [[ "$USE_REPLICA_PROBE" == "auto" ]] && USE_REPLICA_PROBE="false"
    ;;
  staging)
    : "${BASE_URL:=http://localhost:8300}"
    : "${ENV_NAME:=staging}"
    : "${ORCHESTRATOR:=swarm}"
    : "${FILTER:=^lms-staging_}"
    [[ "$USE_REPLICA_PROBE" == "auto" ]] && USE_REPLICA_PROBE="true"
    ;;
  p2-1replica)
    : "${BASE_URL:=http://localhost:8300}"
    : "${ENV_NAME:=p2-1replica}"
    : "${ORCHESTRATOR:=swarm}"
    : "${FILTER:=^lms-staging_}"
    [[ "$USE_REPLICA_PROBE" == "auto" ]] && USE_REPLICA_PROBE="true"
    ;;
  local)
    : "${BASE_URL:=http://localhost:8000}"
    : "${ENV_NAME:=local-compose}"
    : "${ORCHESTRATOR:=compose}"
    : "${FILTER:=lms|books|users|readers|lendings|postgres|mongo|rabbitmq|gateway}"
    [[ "$USE_REPLICA_PROBE" == "auto" ]] && USE_REPLICA_PROBE="false"
    ;;
  *)
    echo "Alvo inválido: $TARGET (esperado: p1 | staging | p2-1replica | local)" >&2
    exit 2
    ;;
esac

case "$PROFILE" in
  nominal)
    : "${RATE_RPS:=20}"
    : "${WARMUP_RATE_RPS:=5}"
    : "${DURATION_S:=120}"
    : "${WARMUP_S:=30}"
    : "${P95_MS:=300}"
    : "${P99_MS:=600}"
    : "${LAG_MAX_P95_MS:=1000}"
    ;;
  peak)
    : "${RATE_RPS:=60}"
    : "${WARMUP_RATE_RPS:=15}"
    : "${DURATION_S:=120}"
    : "${WARMUP_S:=30}"
    : "${P95_MS:=300}"
    : "${P99_MS:=600}"
    : "${LAG_MAX_P95_MS:=5000}"
    ;;
  custom)
    : "${RATE_RPS:=20}"
    : "${WARMUP_RATE_RPS:=5}"
    : "${DURATION_S:=120}"
    : "${WARMUP_S:=30}"
    : "${P95_MS:=300}"
    : "${P99_MS:=600}"
    : "${LAG_MAX_P95_MS:=1000}"
    ;;
  *)
    echo "Perfil inválido: $PROFILE (esperado: nominal | peak | custom)" >&2
    exit 2
    ;;
esac

if [[ -n "$STAGES" ]]; then
  [[ "$STAGES" =~ ^[1-9][0-9]*:[1-9][0-9]*(,[1-9][0-9]*:[1-9][0-9]*)*$ ]] \
    || { echo "--stages inválido: '$STAGES' (esperado segundos:req/s,..., ex.: 60:20,180:120,180:20)" >&2; exit 2; }
  # RATE_RPS passa a ser o patamar mais alto: dimensiona os VUs
  RATE_RPS=0; DURATION_S=0
  for stage in ${STAGES//,/ }; do
    DURATION_S=$(( DURATION_S + ${stage%%:*} ))
    if (( ${stage##*:} > RATE_RPS )); then RATE_RPS="${stage##*:}"; fi
  done
fi

: "${AUTH_URL:=$BASE_URL}"
: "${SCENARIO:=${TARGET}-${PROFILE}}"
if [[ -z "$MAX_VUS" ]]; then
  MAX_VUS=$(( RATE_RPS * 6 ))
  (( MAX_VUS < 80 )) && MAX_VUS=80
fi
PRE_ALLOCATED_VUS=$(( RATE_RPS * 2 ))
(( PRE_ALLOCATED_VUS < 20 )) && PRE_ALLOCATED_VUS=20
(( PRE_ALLOCATED_VUS > MAX_VUS )) && PRE_ALLOCATED_VUS="$MAX_VUS"
# Todas as campanhas usam a mesma versão do k6: resultados de versões diferentes não são comparáveis
case "$K6_RUNNER" in
  docker|native) K6_MODE="$K6_RUNNER" ;;
  auto) if [[ "$(k6 version 2>/dev/null)" == *"v${K6_IMAGE##*:} "* ]]; then K6_MODE=native; else K6_MODE=docker; fi ;;
  *) echo "K6_RUNNER inválido: $K6_RUNNER (esperado: auto | docker | native)" >&2; exit 2 ;;
esac
ENFORCE_THRESHOLDS=false
[[ "$CI_GATE" == true ]] && ENFORCE_THRESHOLDS=true

if [[ -z "$OUTPUT_DIR" ]]; then
  STAMP="$(date -u +%Y%m%d-%H%M%S)"
  OUTPUT_DIR="$SCRIPT_DIR/results/${STAMP}_${SCENARIO}_r${REPETITION}"
fi

if [[ "$DRY_RUN" == true ]]; then
  echo "[dry-run] target=$TARGET profile=$PROFILE env=$ENV_NAME scenario=$SCENARIO repetition=$REPETITION"
  echo "[dry-run] base_url=$BASE_URL auth_url=$AUTH_URL orchestrator=$ORCHESTRATOR filter=$FILTER"
  echo "[dry-run] rate=${RATE_RPS}rps duration=${DURATION_S}s warmup=${WARMUP_S}s@${WARMUP_RATE_RPS}rps pre_vus=$PRE_ALLOCATED_VUS max_vus=$MAX_VUS"
  [[ -z "$STAGES" ]] || echo "[dry-run] stages=$STAGES campaign=$CAMPAIGN"
  echo "[dry-run] enable_writes=$ENABLE_WRITES p95<=${P95_MS}ms p99<=${P99_MS}ms write_p95<=${WRITE_P95_MS}ms err<=${ERR_RATE}"
  echo "[dry-run] replica_probe=$USE_REPLICA_PROBE propagation_lag=$RUN_PROPAGATION_LAG lag_max_p95=${LAG_MAX_P95_MS}ms ci_gate=$CI_GATE protocol=$PROTOCOL_VERSION"
  echo "[dry-run] k6_mode=$K6_MODE k6_image=$K6_IMAGE"
  echo "[dry-run] output_dir=$OUTPUT_DIR"
  exit 0
fi

if [[ -z "${LMS_USERNAME:-}" || -z "${LMS_PASSWORD:-}" ]]; then
  echo "Erro: defina LMS_USERNAME e LMS_PASSWORD no ambiente." >&2
  exit 2
fi

mkdir -p "$OUTPUT_DIR"
OUTPUT_DIR="$(cd "$OUTPUT_DIR" && pwd)"

METRICS_PID=""
LAG_PID=""
REPLICA_PROBE_ACTIVE=false

redact_tokens() {
  if [[ -f "$OUTPUT_DIR/k6-summary.json" ]]; then
    "${PYTHON_CMD[@]}" "$SCRIPT_DIR/extract_operations_summary.py" --redact-only --run-dir "$OUTPUT_DIR" >/dev/null 2>&1 || true
  fi
}

cleanup() {
  local exit_code=$?
  if [[ -n "$METRICS_PID" ]] && kill -0 "$METRICS_PID" 2>/dev/null; then
    touch "$OUTPUT_DIR/.stop"
    wait "$METRICS_PID" 2>/dev/null || true
    rm -f "$OUTPUT_DIR/.stop"
  fi
  if [[ -n "$LAG_PID" ]] && kill -0 "$LAG_PID" 2>/dev/null; then
    wait "$LAG_PID" 2>/dev/null || true
  fi
  if [[ "$REPLICA_PROBE_ACTIVE" == true ]]; then
    "$INFRA_ENV_DIR/replica-probe.sh" down "$REPLICA_PROBE_ENV" >/dev/null 2>&1 || true
    REPLICA_PROBE_ACTIVE=false
  fi
  redact_tokens
  exit "$exit_code"
}
trap cleanup EXIT

# 1) Health check prévio
echo ">>> [1/6] Health check prévio em $BASE_URL ($TARGET)..."
if [[ "$TARGET" == "p1" ]]; then
  curl -sf -m 5 "${BASE_URL%/}/actuator/health" | grep -q '"UP"' \
    || { echo "Erro: Monólito P1 não está saudável em ${BASE_URL%/}/actuator/health" >&2; exit 1; }
else
  # No gateway Traefik dos ambientes Swarm, /actuator não é exposto: validamos login real.
  "${PYTHON_CMD[@]}" - "$AUTH_URL" <<'PY'
import json, os, sys, urllib.request
url = sys.argv[1].rstrip("/") + "/api/public/login"
data = json.dumps({"username": os.environ["LMS_USERNAME"], "password": os.environ["LMS_PASSWORD"]}).encode("utf-8")
req = urllib.request.Request(url, data=data, headers={"Content-Type": "application/json"}, method="POST")
with urllib.request.urlopen(req, timeout=10) as resp:
    if resp.status != 200:
        raise SystemExit(f"Login check falhou: HTTP {resp.status}")
PY
fi

# 2) Probes por réplica (em Swarm Staging / P2 1-replica)
PROBE_ARGS=()
if [[ "$USE_REPLICA_PROBE" == "true" ]]; then
  echo ">>> [2/6] A abrir probes por réplica (replica-probe.sh up $REPLICA_PROBE_ENV)..."
  REPLICA_LINES="$("$INFRA_ENV_DIR/replica-probe.sh" up "$REPLICA_PROBE_ENV")"
  REPLICA_PROBE_ACTIVE=true
  idx=0
  while IFS= read -r line; do
    [[ -z "$line" ]] && continue
    svc="${line%%=*}"
    url="${line#*=}"
    idx=$(( idx + 1 ))
    PROBE_ARGS+=(--probe "${svc}_${idx}=${url}/actuator/health/readiness")
  done <<< "$REPLICA_LINES"
  echo "    ${idx} réplicas descobertas."
else
  echo ">>> [2/6] Probes por réplica desativados para target=$TARGET."
  if [[ "$TARGET" == "p1" ]]; then
    PROBE_ARGS+=(--probe "monolith=${BASE_URL%/}/actuator/health")
  fi
fi

# 3) Metadados reprodutíveis (zero segredos)
echo ">>> [3/6] A recolher metadados em $OUTPUT_DIR/run-meta.json..."
META_ARGS=(
  --campaign "$CAMPAIGN"
  --scenario "$SCENARIO"
  --env "$ENV_NAME"
  --repetition "$REPETITION"
  --orchestrator "$ORCHESTRATOR"
  --filter "$FILTER"
  --author "$AUTHOR"
  --protocol-version "$PROTOCOL_VERSION"
  --output "$OUTPUT_DIR/run-meta.json"
)
[[ -n "$NOTES" ]] && META_ARGS+=(--notes "$NOTES")
K6_VERSION_USED="$([[ "$K6_MODE" == native ]] && k6 version | head -1 || echo "$K6_IMAGE (Docker)")" \
  "$COMMON_DIR/collect-meta.sh" "${META_ARGS[@]}"

# Dentro do contentor, "localhost" é o próprio contentor
container_url() { sed -E 's#://(localhost|127\.0\.0\.1)([:/]|$)#://host.docker.internal\2#' <<< "$1"; }
# Git Bash: o docker precisa do caminho Windows
host_path() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }

# Executor k6 portável (binário do host ou Docker, conforme K6_MODE)
run_k6() {
  local mode="$1"
  local rate="$2"
  local duration="$3"
  local enforce="$4"
  shift 4

  if [[ "$K6_MODE" == native ]]; then
    BASE_URL="$BASE_URL" \
    AUTH_URL="$AUTH_URL" \
    LMS_USERNAME="$LMS_USERNAME" \
    LMS_PASSWORD="$LMS_PASSWORD" \
    MODE="$mode" \
    RATE_RPS="$rate" \
    DURATION="${duration}s" \
    STAGES="$([[ "$mode" == measure ]] && echo "$STAGES")" \
    PRE_ALLOCATED_VUS="$PRE_ALLOCATED_VUS" \
    MAX_VUS="$MAX_VUS" \
    ENABLE_WRITES="$ENABLE_WRITES" \
    P95_THRESHOLD_MS="$P95_MS" \
    P99_THRESHOLD_MS="$P99_MS" \
    WRITE_P95_THRESHOLD_MS="$WRITE_P95_MS" \
    ERR_RATE_THRESHOLD="$ERR_RATE" \
    ENFORCE_THRESHOLDS="$enforce" \
      k6 "$@"
  elif command -v docker >/dev/null 2>&1; then
    local mapped_args=()
    local arg
    for arg in "$@"; do
      # A pasta de resultados primeiro: por omissão fica dentro de campaigns/, que é montada só para leitura
      arg="${arg//"$OUTPUT_DIR"//results}"
      arg="${arg//"$CAMPAIGNS_DIR"//campaigns}"
      mapped_args+=("$arg")
    done
    # Em Linux, o utilizador k6 da imagem não consegue escrever numa pasta do utilizador do host
    local user_args=()
    [[ "$(uname -s)" == Linux ]] && user_args=(--user "$(id -u):$(id -g)")
    MSYS_NO_PATHCONV=1 docker run --rm -i \
      ${user_args[@]+"${user_args[@]}"} \
      --add-host host.docker.internal:host-gateway \
      -v "$(host_path "$CAMPAIGNS_DIR"):/campaigns:ro" \
      -v "$(host_path "$OUTPUT_DIR"):/results" \
      -e BASE_URL="$(container_url "$BASE_URL")" \
      -e AUTH_URL="$(container_url "$AUTH_URL")" \
      -e LMS_USERNAME="$LMS_USERNAME" \
      -e LMS_PASSWORD="$LMS_PASSWORD" \
      -e MODE="$mode" \
      -e RATE_RPS="$rate" \
      -e DURATION="${duration}s" \
      -e STAGES="$([[ "$mode" == measure ]] && echo "$STAGES")" \
      -e PRE_ALLOCATED_VUS="$PRE_ALLOCATED_VUS" \
      -e MAX_VUS="$MAX_VUS" \
      -e ENABLE_WRITES="$ENABLE_WRITES" \
      -e P95_THRESHOLD_MS="$P95_MS" \
      -e P99_THRESHOLD_MS="$P99_MS" \
      -e WRITE_P95_THRESHOLD_MS="$WRITE_P95_MS" \
      -e ERR_RATE_THRESHOLD="$ERR_RATE" \
      -e ENFORCE_THRESHOLDS="$enforce" \
      "$K6_IMAGE" "${mapped_args[@]}"
  else
    echo "Erro: o docker não está disponível e o k6 do host não é a versão de $K6_IMAGE." >&2
    return 1
  fi
}

# 4) Warm-up separado (excluído de k6-summary.json)
if (( WARMUP_S > 0 )); then
  echo ">>> [4/6] Warm-up separado: ${WARMUP_S}s @ ${WARMUP_RATE_RPS} req/s..."
  run_k6 warmup "$WARMUP_RATE_RPS" "$WARMUP_S" false run --quiet "$SCRIPT_DIR/load-mix.js"
  sleep 2
else
  echo ">>> [4/6] Warm-up ignorado (warmup-seconds=0)."
fi

# 5) Telemetria + sonda opcional QA-PERF-03 + medição k6
echo ">>> [5/6] Medição: ${DURATION_S}s @ ${STAGES:-$RATE_RPS} req/s (writes=$ENABLE_WRITES, ci_gate=$CI_GATE)..."
rm -f "$OUTPUT_DIR/.stop"
METRICS_MODE_ARGS=()
if [[ "$ORCHESTRATOR" == "compose" || "$ORCHESTRATOR" == "swarm" ]]; then
  METRICS_MODE_ARGS=(--mode "$ORCHESTRATOR")
fi
"$COMMON_DIR/collect-metrics.sh" \
  --output "$OUTPUT_DIR/container-metrics.csv" \
  --interval 2 \
  --filter "$FILTER" \
  ${METRICS_MODE_ARGS[@]+"${METRICS_MODE_ARGS[@]}"} \
  ${PROBE_ARGS[@]+"${PROBE_ARGS[@]}"} \
  --stop-file "$OUTPUT_DIR/.stop" &
METRICS_PID=$!

if [[ "$RUN_PROPAGATION_LAG" == true ]]; then
  echo "    A iniciar sonda CQRS QA-PERF-03 em paralelo..."
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/measure_propagation_lag.py" \
    --base-url "$BASE_URL" \
    --auth-url "$AUTH_URL" \
    --samples "$LAG_SAMPLES" \
    --max-p95-ms "$LAG_MAX_P95_MS" \
    --label "$SCENARIO" \
    --output-dir "$OUTPUT_DIR" &
  LAG_PID=$!
fi

k6_rc=0
run_k6 measure "$RATE_RPS" "$DURATION_S" "$ENFORCE_THRESHOLDS" \
  run \
  --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
  --summary-export="$OUTPUT_DIR/k6-summary.json" \
  --out csv="$OUTPUT_DIR/k6-timeseries.csv" \
  "$SCRIPT_DIR/load-mix.js" || k6_rc=$?

# Redige JWTs exportados em setup_data pelo k6 antes de qualquer sumarização/arquivamento
redact_tokens

# Compacta k6-timeseries.csv mantendo só as métricas usadas pelo summarize-run.py
if [[ -f "$OUTPUT_DIR/k6-timeseries.csv" ]]; then
  awk -F, 'NR == 1 || $1 ~ /^(http_reqs|http_req_duration|dropped_iterations)$/' "$OUTPUT_DIR/k6-timeseries.csv" \
    > "$OUTPUT_DIR/k6-timeseries.tmp" && mv "$OUTPUT_DIR/k6-timeseries.tmp" "$OUTPUT_DIR/k6-timeseries.csv"
fi

# Termina telemetria e aguarda sonda antes de sumarizar
touch "$OUTPUT_DIR/.stop"
wait "$METRICS_PID" 2>/dev/null || true
METRICS_PID=""
rm -f "$OUTPUT_DIR/.stop"

lag_rc=0
if [[ -n "$LAG_PID" ]]; then
  wait "$LAG_PID" || lag_rc=$?
  LAG_PID=""
  if (( lag_rc != 0 )); then
    echo "Aviso: sonda propagation-lag terminou com código $lag_rc." >&2
  fi
fi

# 6) Sumarização (sempre gerada, mesmo que threshold k6 tenha falhado)
echo ">>> [6/6] A gerar summary.md, summary.json e operations-summary.{md,json}..."
"${PYTHON_CMD[@]}" "$COMMON_DIR/summarize-run.py" --run-dir "$OUTPUT_DIR"
if [[ -f "$OUTPUT_DIR/k6-summary.json" ]]; then
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/extract_operations_summary.py" --run-dir "$OUTPUT_DIR"
fi

echo ">>> Concluído: $OUTPUT_DIR (k6_rc=$k6_rc)"
if [[ "$CI_GATE" == true ]]; then
  exit "$k6_rc"
fi
if (( k6_rc != 0 && k6_rc != 99 )); then
  exit "$k6_rc"
fi
exit 0
