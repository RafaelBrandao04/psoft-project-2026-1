# campaigns/

Campanhas automatizadas e repetíveis (carga, falha controlada, update/rollback, elasticidade e exposição progressiva), com scripts, configuração e resultados brutos e resumidos, regidas pelo [Protocolo de Medição Repetível](../docs/ODSOFT/measurement-protocol.md) (`ISSUE-18` / `#47`).

## Estrutura

| Pasta | Conteúdo | Issue |
|---|---|---|
| [`common/`](common/) | Scripts partilhados de metadados (`collect-meta.sh`), telemetria (`collect-metrics.sh`), módulo `k6` (`k6-helpers.js`) e agregação (`summarize-run.py`) | `ISSUE-18` (`#47`) |
| `load/` | Scripts `k6` e resultados brutos/resumidos de Staging e P1 vs. P2 | `ISSUE-25` (`#54`) |
| `elasticity/` | Perfil variável (`base → >Y → base`) + scaling e resultados | `ISSUE-26` (`#55`) |
| `availability/` | Cenários de update, queda de réplica, falha de health check/rollback e broker | `ISSUE-27` (`#56`) |
| `rollout-release/` | Medições contínuas de zero-downtime em Blue/Green, Release Gradual (`4.1`) e estratégias `4.2–4.4` | `ISSUE-19` (`#48`), `ISSUE-23` (`#52`) |

## Uso Rápido dos Scripts Partilhados (`common/`)

A partir da raiz `Projeto_2/`:

```bash
RUN_DIR="campaigns/load/results/$(date -u +%Y%m%d-%H%M%S)_staging-nominal_r1"
mkdir -p "$RUN_DIR"

# 1) Registar metadados do ensaio (commit, imagens/RepoDigests, host, réplicas)
./campaigns/common/collect-meta.sh \
  --campaign load --scenario staging-nominal --env staging --repetition 1 \
  --filter "lms|books|users|postgres|rabbitmq|traefik" \
  --author "Daniel Silva" \
  --output "$RUN_DIR/run-meta.json"

# 2) Warm-up separado (30s, excluído de k6-summary.json)
# k6 run --duration 30s campaigns/load/<script>.js

# 3) Iniciar telemetria de contentores/réplicas/health em background
./campaigns/common/collect-metrics.sh \
  --output "$RUN_DIR/container-metrics.csv" \
  --interval 2 \
  --filter "lms|books|users|postgres|rabbitmq|traefik" \
  --probe books1=http://localhost:8087/actuator/health &
METRICS_PID=$!

# 4) Executar a medição k6 (exportando p(99) e contadores 2xx/4xx/5xx/transporte)
# k6 run \
#   --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
#   --summary-export="$RUN_DIR/k6-summary.json" \
#   campaigns/load/<script>.js

# 5) Terminar telemetria e gerar summary.md + summary.json
kill -INT "$METRICS_PID" && wait "$METRICS_PID"
./campaigns/common/summarize-run.py --run-dir "$RUN_DIR"

# 6) Agregar n repetições (mediana, min, max, desvio padrão e IQR)
# ./campaigns/common/summarize-run.py --compare "$RUN_DIR_R1" "$RUN_DIR_R2" "$RUN_DIR_R3" \
#   --out-md campaigns/load/results/staging-nominal-summary.md \
#   --out-json campaigns/load/results/staging-nominal-summary.json
```

