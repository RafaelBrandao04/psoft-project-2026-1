#!/usr/bin/env bash
# Regista um instante do ensaio em events.csv, para o summarize-run.py calcular TTD e TTR (M7).
set -euo pipefail

usage() {
  cat <<'USAGE'
Uso: mark-event.sh <pasta-da-execução> <evento> [detalhe]

Eventos usados no cálculo (qualquer outro nome fica só registado):
  fault_injected   falha provocada (obrigatório para haver TTD/TTR)
  fault_detected   falha detetada pelo sistema (ex.: réplica unhealthy, alerta, rollback iniciado)
  recovered        serviço de novo saudável e sem erros

Sem fault_detected ou recovered, o instante é deduzido dos probes e do k6-timeseries.csv.
USAGE
}

if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]; then usage; exit 0; fi
if [[ $# -lt 2 ]]; then usage >&2; exit 2; fi

run_dir="$1"; event="$2"; detail="${3:-}"
[[ "$event" =~ ^[a-z0-9_]+$ ]] || { echo "Erro: evento só pode ter a-z, 0-9 e _." >&2; exit 2; }
[[ -d "$run_dir" ]] || { echo "Erro: a pasta '$run_dir' não existe." >&2; exit 2; }

file="$run_dir/events.csv"
[[ -f "$file" ]] || echo "timestamp_utc,event,detail" > "$file"
# %N não existe no date do macOS: nesse caso fica com precisão de 1 s
stamp="$(date -u +%Y-%m-%dT%H:%M:%S.%3NZ)"
[[ "$stamp" == *N* ]] && stamp="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
printf '%s,%s,"%s"\n' "$stamp" "$event" "${detail//\"/\"\"}" >> "$file"
echo "[mark-event] $stamp $event"
