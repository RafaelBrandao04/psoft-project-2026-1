#!/usr/bin/env bash
# Campanha C-ELAST / EXP-ELAST-01 (ISSUE-26 / #55): procura variável base -> pico -> base sobre o Staging.
#
# Cada execução usa o run-load.sh (mix, warm-up, telemetria e metadados da C-LOAD) com um perfil em patamares:
#   elastic   autoscale-loop.sh ligado: a política decide que serviço escala, quando e quando volta atrás
#   fixed     as mesmas 2 réplicas do princípio ao fim (referência)
#   hold      autoscale-loop.sh ligado, com um pico que as 2 réplicas servem: não deve haver mudanças (QA-ELAST-03)
#   staircase patamares crescentes sem autoscaling, para encontrar a taxa que ultrapassa um limiar da política
set -euo pipefail
export PYTHONIOENCODING=utf-8  # no Windows, os registos do laço saíam em cp1252

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"
LOAD_DIR="$PROJECT_DIR/campaigns/load"
SCALING_DIR="$PROJECT_DIR/infra/scaling"

PYTHON_CMD=()
for candidate in python3 python "py -3"; do
  read -r -a cmd <<< "$candidate"
  if "${cmd[@]}" -c 'import sys; raise SystemExit(sys.version_info < (3, 8))' >/dev/null 2>&1; then
    PYTHON_CMD=("${cmd[@]}"); break
  fi
done
[[ ${#PYTHON_CMD[@]} -gt 0 ]] || { echo "Erro: Python 3.8+ não encontrado." >&2; exit 1; }

MODES="fixed elastic"
REPETITIONS=2
BASE_RPS=20
PEAK_RPS=""
HOLD_RPS=60
BASE_S=60
PEAK_S=180
RETURN_S=180
STAIRS="60 80 100 120 140"
STAIR_S=45
STEP=2
INTERVAL_S=10
WINDOW_S=30
WARMUP_S=30
COOLDOWN_S=30
POLICY="$SCALING_DIR/policy.json"
BASE_URL="http://localhost:8300"
PROTOCOL_VERSION="v0.11-pre-freeze"
AUTHOR="Gonçalo Neto"
RESULTS_ROOT="$SCRIPT_DIR/results"
CAMPAIGN_DIR=""
NOTES=""
DRY_RUN=false

usage() {
  cat <<'USAGE'
Uso: run-elasticity.sh --peak <rps> [opções]
     run-elasticity.sh --modes staircase [--stairs "60 80 100 120 140"]

Opções:
  --modes "<m1 m2 ...>"     fixed | elastic | hold | staircase [default: "fixed elastic"]
  --repetitions <n>         Repetições de cada modo; a ordem inverte-se nas pares [default: 2]
  --peak <rps>              Taxa de pico de fixed e elastic: a que ultrapassa um limiar (ver staircase)
  --hold-rate <rps>         Taxa de pico de hold [default: 60]
  --base <rps>              Taxa base [default: 20]
  --profile <b> <p> <r>     Segundos de base, pico e regresso [default: 60 180 180, do protocolo]
  --stairs "<rps ...>"      Patamares de staircase [default: "60 80 100 120 140"]
  --stair-seconds <s>       Duração de cada patamar [default: 45]
  --step <n>                Réplicas por mudança de escala [default: 2, o da política]
  --interval <s>            Intervalo entre avaliações da política [default: 10]
  --window-s <s>            Janela de métricas avaliada [default: 30]
  --warmup-seconds <s>      Warm-up antes de cada execução [default: 30]
  --cooldown <s>            Pausa sem tráfego depois de cada execução [default: 30]
  --policy <path>           [default: infra/scaling/policy.json]
  --base-url <url>          [default: http://localhost:8300]
  --protocol-version <v>    [default: v0.11-pre-freeze]
  --author <nome>           [default: Gonçalo Neto]
  --notes <texto>           Condições a registar em run-meta.json
  --campaign-dir <pasta>    Pasta da campanha: junta execuções a uma já começada [default: results/<data>_c-elast]
  --dry-run                 Imprime o plano, sem Docker e sem criar pastas
  -h, --help

Exige LMS_USERNAME e LMS_PASSWORD (bibliotecário) e o Staging com as réplicas mínimas saudáveis.
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --modes) MODES="$2"; shift 2 ;;
    --repetitions) REPETITIONS="$2"; shift 2 ;;
    --peak) PEAK_RPS="$2"; shift 2 ;;
    --hold-rate) HOLD_RPS="$2"; shift 2 ;;
    --base) BASE_RPS="$2"; shift 2 ;;
    --profile) BASE_S="$2"; PEAK_S="$3"; RETURN_S="$4"; shift 4 ;;
    --stairs) STAIRS="$2"; shift 2 ;;
    --stair-seconds) STAIR_S="$2"; shift 2 ;;
    --step) STEP="$2"; shift 2 ;;
    --interval) INTERVAL_S="$2"; shift 2 ;;
    --window-s) WINDOW_S="$2"; shift 2 ;;
    --warmup-seconds) WARMUP_S="$2"; shift 2 ;;
    --cooldown) COOLDOWN_S="$2"; shift 2 ;;
    --policy) POLICY="$2"; shift 2 ;;
    --base-url) BASE_URL="$2"; shift 2 ;;
    --protocol-version) PROTOCOL_VERSION="$2"; shift 2 ;;
    --author) AUTHOR="$2"; shift 2 ;;
    --notes) NOTES="$2"; shift 2 ;;
    --campaign-dir) CAMPAIGN_DIR="$2"; shift 2 ;;
    --dry-run) DRY_RUN=true; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; usage >&2; exit 2 ;;
  esac
done

read -r -a MODE_LIST <<< "$MODES"
for mode in "${MODE_LIST[@]}"; do
  case "$mode" in
    fixed|elastic) [[ -n "$PEAK_RPS" ]] || { echo "Erro: --peak é obrigatório em '$mode'." >&2; exit 2; } ;;
    hold|staircase) ;;
    *) echo "Modo inválido: '$mode'." >&2; usage >&2; exit 2 ;;
  esac
done
[[ "$DRY_RUN" == true || ( -n "${LMS_USERNAME:-}" && -n "${LMS_PASSWORD:-}" ) ]] \
  || { echo "Erro: defina LMS_USERNAME e LMS_PASSWORD no ambiente." >&2; exit 2; }

: "${CAMPAIGN_DIR:=$RESULTS_ROOT/$(date -u +%Y%m%d-%H%M%S)_c-elast}"
[[ "$DRY_RUN" == true ]] || { mkdir -p "$CAMPAIGN_DIR"; CAMPAIGN_DIR="$(cd "$CAMPAIGN_DIR" && pwd)"; }

LOOP_PID=""
HOST_PID=""
RUN_DIR=""

stop_background() {
  [[ -n "$RUN_DIR" && -d "$RUN_DIR" ]] && touch "$RUN_DIR/.stop-elastic"
  # O laço pode estar a meio de uma mudança de escala: esperar, para não deixar o serviço entre dois estados
  [[ -z "$LOOP_PID" ]] || wait "$LOOP_PID" || echo "Aviso: o autoscale-loop.sh terminou com erro (ver autoscale-loop.log)." >&2
  [[ -z "$HOST_PID" ]] || wait "$HOST_PID" || true
  [[ -z "$RUN_DIR" ]] || rm -f "$RUN_DIR/.stop-elastic"
  LOOP_PID=""; HOST_PID=""
}
trap stop_background EXIT

# Devolve ao mínimo os serviços escalados: cada execução parte do mesmo estado
restore_minimum() {
  local stack min service current
  read -r stack min <<< "$("${PYTHON_CMD[@]}" -c 'import json,sys; e=json.load(open(sys.argv[1],encoding="utf-8"))["environments"]["staging"]; print(e["stack"], e["min_replicas"])' "$POLICY" | tr -d '\r')"
  while read -r service current; do
    if (( ${current#*/} > min )); then
      "$SCALING_DIR/scale-service.sh" --env staging --service "${service#"${stack}"_}" --replicas "$min" --policy "$POLICY" </dev/null
    fi
  done < <(docker service ls --filter "label=com.docker.stack.namespace=$stack" --format '{{.Name}} {{.Replicas}}')
}

run_one() {
  local mode="$1" repetition="$2" stages rate autoscale=false
  case "$mode" in
    staircase) stages=""; for rate in $STAIRS; do stages+="${stages:+,}${STAIR_S}:${rate}"; done ;;
    hold) stages="${BASE_S}:${BASE_RPS},${PEAK_S}:${HOLD_RPS},${RETURN_S}:${BASE_RPS}"; autoscale=true ;;
    elastic) stages="${BASE_S}:${BASE_RPS},${PEAK_S}:${PEAK_RPS},${RETURN_S}:${BASE_RPS}"; autoscale=true ;;
    fixed) stages="${BASE_S}:${BASE_RPS},${PEAK_S}:${PEAK_RPS},${RETURN_S}:${BASE_RPS}" ;;
  esac
  RUN_DIR="$CAMPAIGN_DIR/${mode}_r${repetition}"
  local load_args=(--target staging --profile custom --campaign elasticity --scenario "elasticity-$mode"
    --stages "$stages" --warmup-rate "$BASE_RPS" --warmup-seconds "$WARMUP_S" --repetition "$repetition"
    --base-url "$BASE_URL" --protocol-version "$PROTOCOL_VERSION" --author "$AUTHOR" --output-dir "$RUN_DIR"
    --notes "stages=$stages autoscale=$autoscale step=$STEP interval=${INTERVAL_S}s window=${WINDOW_S}s${NOTES:+; $NOTES}")

  echo "=== [C-ELAST] $mode r$repetition: $stages (autoscale=$autoscale) ==="
  if [[ "$DRY_RUN" == true ]]; then "$LOAD_DIR/run-load.sh" "${load_args[@]}" --dry-run; RUN_DIR=""; return; fi
  [[ ! -e "$RUN_DIR" ]] || { echo "Erro: $RUN_DIR já existe." >&2; exit 1; }

  restore_minimum
  mkdir -p "$RUN_DIR"
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/host_cpu.py" "$RUN_DIR/host-cpu.csv" "$RUN_DIR/.stop-elastic" &
  HOST_PID=$!
  if [[ "$autoscale" == true ]]; then
    # Espera pelo CSV, que o run-load.sh só cria depois do warm-up
    "$SCALING_DIR/autoscale-loop.sh" --env staging --service auto --policy "$POLICY" --step "$STEP" \
      --interval "$INTERVAL_S" --window-s "$WINDOW_S" --metrics-csv "$RUN_DIR/container-metrics.csv" \
      --stop-file "$RUN_DIR/.stop-elastic" --events-dir "$RUN_DIR" --log-dir "$RUN_DIR" \
      > "$RUN_DIR/autoscale-loop.log" 2>&1 &
    LOOP_PID=$!
  fi
  "$LOAD_DIR/run-load.sh" "${load_args[@]}"
  stop_background
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/analyze_elasticity.py" run "$RUN_DIR" --policy "$POLICY"
  # Um pedido por linha: cerca de 17 MB por execução. A análise lê os dois formatos
  gzip -9 -n -f "$RUN_DIR/k6-timeseries.csv"
  RUN_DIR=""
  echo "    Cool-down ${COOLDOWN_S}s..."; sleep "$COOLDOWN_S"
}

for (( r = 1; r <= REPETITIONS; r++ )); do
  order=("${MODE_LIST[@]}")
  if (( r % 2 == 0 )); then
    order=(); for mode in "${MODE_LIST[@]}"; do order=("$mode" ${order[@]+"${order[@]}"}); done
  fi
  for mode in "${order[@]}"; do run_one "$mode" "$r"; done
done

if [[ "$DRY_RUN" == false ]]; then
  restore_minimum
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/analyze_elasticity.py" campaign "$CAMPAIGN_DIR"
  echo ">>> C-ELAST concluída: $CAMPAIGN_DIR"
fi
