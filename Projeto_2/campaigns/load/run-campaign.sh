#!/usr/bin/env bash
# Orquestra os 3 blocos da campanha de carga ISSUE-25 (#54):
#   - Bloco 1 (p1):          Monólito P1 (C-LOAD-P1 / ARQSOFT 2.4)
#   - Bloco 2 (staging):     Microserviços P2 >=2 réplicas (C-LOAD-STG / ODSOFT 3.4 & ARQSOFT 2.4)
#   - Bloco 3 (p2-1replica): Microserviços P2 1 instância (EXP-PERF-01 / ARQSOFT 2.4)
#
# Gera agregações por configuração (--compare) e comparações cruzadas (--baseline/--candidate).
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
COMMON_DIR="$(cd "$SCRIPT_DIR/../common" && pwd)"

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

BLOCK="all"
REPETITIONS=3
COOLDOWN_S=30
NOMINAL_RATE=20
PEAK_RATE=60
DURATION_S=120
WARMUP_S=30
PROTOCOL_VERSION="v0.11-pre-freeze"
P1_URL="http://localhost:8080"
STAGING_URL="http://localhost:8300"
P2_1R_URL="http://localhost:8300"
RUN_PROPAGATION_LAG=false
RESULTS_ROOT="$SCRIPT_DIR/results"
AUTHOR="Daniel Silva"
DRY_RUN=false

usage() {
  cat <<'USAGE'
Uso: run-campaign.sh [opções]

Opções:
  --block <bloco>             p1 | staging | p2-1replica | all [default: all]
  --repetitions <n>           Repetições por configuração/perfil [default: 3]
  --cooldown <seg>            Pausa sem tráfego entre repetições [default: 30]
  --nominal-rate <rps>        Taxa nominal [default: 20]
  --peak-rate <rps>           Taxa de pico (>Y) [default: 60]
  --duration <seg>            Duração da janela de medição [default: 120]
  --warmup-seconds <seg>      Duração do warm-up separado [default: 30]
  --protocol-version <ver>    Versão do protocolo [default: v0.11-pre-freeze]
  --p1-url <url>              URL do monólito P1 [default: http://localhost:8080]
  --staging-url <url>         URL de Staging (2 réplicas) [default: http://localhost:8300]
  --p2-1replica-url <url>     URL de P2 (1 instância) [default: http://localhost:8300]
  --propagation-lag           Corre sonda QA-PERF-03 em Staging e P2 1-réplica
  --results-root <pasta>      Diretório raiz dos resultados [default: campaigns/load/results]
  --author <nome>             Autor registado em run-meta.json [default: Daniel Silva]
  --dry-run                   Imprime o plano sem executar testes
  -h, --help                  Mostra esta ajuda

Nota: para --block all, o operador deve assegurar que o stack ativo corresponde à
configuração pedida ou correr cada bloco isoladamente após ajustar as réplicas:
  ./run-campaign.sh --block p1
  ./run-campaign.sh --block staging --propagation-lag
  # ajustar stack para 1 réplica por serviço e correr:
  ./run-campaign.sh --block p2-1replica --propagation-lag
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --block) BLOCK="$2"; shift 2 ;;
    --repetitions) REPETITIONS="$2"; shift 2 ;;
    --cooldown) COOLDOWN_S="$2"; shift 2 ;;
    --nominal-rate) NOMINAL_RATE="$2"; shift 2 ;;
    --peak-rate) PEAK_RATE="$2"; shift 2 ;;
    --duration) DURATION_S="$2"; shift 2 ;;
    --warmup-seconds) WARMUP_S="$2"; shift 2 ;;
    --protocol-version) PROTOCOL_VERSION="$2"; shift 2 ;;
    --p1-url) P1_URL="$2"; shift 2 ;;
    --staging-url) STAGING_URL="$2"; shift 2 ;;
    --p2-1replica-url) P2_1R_URL="$2"; shift 2 ;;
    --propagation-lag) RUN_PROPAGATION_LAG=true; shift ;;
    --results-root) RESULTS_ROOT="$2"; shift 2 ;;
    --author) AUTHOR="$2"; shift 2 ;;
    --dry-run) DRY_RUN=true; shift ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; usage >&2; exit 2 ;;
  esac
done

case "$BLOCK" in
  p1|staging|p2-1replica|all) ;;
  *) echo "Bloco inválido: $BLOCK (esperado: p1 | staging | p2-1replica | all)" >&2; exit 2 ;;
esac

BLOCKS=()
if [[ "$BLOCK" == "all" ]]; then
  BLOCKS=(p1 staging p2-1replica)
else
  BLOCKS=("$BLOCK")
fi

if [[ "$DRY_RUN" == false ]]; then
  mkdir -p "$RESULTS_ROOT"
fi
STAMP="$(date -u +%Y%m%d-%H%M%S)"

run_block_profile() {
  local blk="$1"
  local profile="$2"
  local rate="$3"
  local url="$4"
  local -n out_dirs_ref="$5"
  local warmup_rate=5
  [[ "$profile" == "peak" ]] && warmup_rate=15

  local extra=()
  if [[ "$RUN_PROPAGATION_LAG" == true && "$blk" != "p1" ]]; then
    extra+=(--propagation-lag)
  fi
  if [[ "$DRY_RUN" == true ]]; then
    extra+=(--dry-run)
  fi

  local r run_dir
  for (( r = 1; r <= REPETITIONS; r++ )); do
    run_dir="$RESULTS_ROOT/${STAMP}_${blk}-${profile}_r${r}"
    out_dirs_ref+=("$run_dir")
    echo "=== Bloco=$blk | Perfil=$profile | Repetição=$r/$REPETITIONS ==="
    "$SCRIPT_DIR/run-load.sh" \
      --target "$blk" \
      --profile "$profile" \
      --base-url "$url" \
      --rate "$rate" \
      --warmup-rate "$warmup_rate" \
      --duration "$DURATION_S" \
      --warmup-seconds "$WARMUP_S" \
      --repetition "$r" \
      --protocol-version "$PROTOCOL_VERSION" \
      --author "$AUTHOR" \
      --output-dir "$run_dir" \
      ${extra[@]+"${extra[@]}"}

    if [[ "$DRY_RUN" == false && "$COOLDOWN_S" -gt 0 ]]; then
      echo "    Cool-down ${COOLDOWN_S}s..."
      sleep "$COOLDOWN_S"
    fi
  done

  if [[ "$DRY_RUN" == false ]]; then
    "${PYTHON_CMD[@]}" "$COMMON_DIR/summarize-run.py" \
      --compare "${out_dirs_ref[@]}" \
      --out-md "$RESULTS_ROOT/${blk}-${profile}-summary.md" \
      --out-json "$RESULTS_ROOT/${blk}-${profile}-summary.json"
  else
    echo "[dry-run] compare -> $RESULTS_ROOT/${blk}-${profile}-summary.{md,json}"
  fi
}

compare_pair() {
  local label="$1"
  local -n base_ref="$2"
  local -n cand_ref="$3"
  if (( ${#base_ref[@]} == 0 || ${#cand_ref[@]} == 0 )); then
    return
  fi
  if [[ "$DRY_RUN" == false ]]; then
    "${PYTHON_CMD[@]}" "$COMMON_DIR/summarize-run.py" \
      --baseline "${base_ref[@]}" \
      --candidate "${cand_ref[@]}" \
      --out-md "$RESULTS_ROOT/compare-${label}.md" \
      --out-json "$RESULTS_ROOT/compare-${label}.json"
  else
    echo "[dry-run] baseline/candidate -> $RESULTS_ROOT/compare-${label}.{md,json}"
  fi
}

P1_NOM=(); P1_PEAK=()
STG_NOM=(); STG_PEAK=()
P2_1R_NOM=(); P2_1R_PEAK=()

for blk in "${BLOCKS[@]}"; do
  case "$blk" in
    p1)
      run_block_profile p1 nominal "$NOMINAL_RATE" "$P1_URL" P1_NOM
      run_block_profile p1 peak "$PEAK_RATE" "$P1_URL" P1_PEAK
      ;;
    staging)
      run_block_profile staging nominal "$NOMINAL_RATE" "$STAGING_URL" STG_NOM
      run_block_profile staging peak "$PEAK_RATE" "$STAGING_URL" STG_PEAK
      ;;
    p2-1replica)
      run_block_profile p2-1replica nominal "$NOMINAL_RATE" "$P2_1R_URL" P2_1R_NOM
      run_block_profile p2-1replica peak "$PEAK_RATE" "$P2_1R_URL" P2_1R_PEAK
      ;;
  esac
done

compare_pair "p1-vs-p2-1replica-nominal" P1_NOM P2_1R_NOM
compare_pair "p1-vs-p2-1replica-peak" P1_PEAK P2_1R_PEAK
compare_pair "p1-vs-staging-2replicas-nominal" P1_NOM STG_NOM
compare_pair "p1-vs-staging-2replicas-peak" P1_PEAK STG_PEAK
compare_pair "p2-1replica-vs-2replicas-nominal" P2_1R_NOM STG_NOM
compare_pair "p2-1replica-vs-2replicas-peak" P2_1R_PEAK STG_PEAK

echo ">>> Campanha concluída (block=$BLOCK, dry_run=$DRY_RUN). Resultados em $RESULTS_ROOT"
