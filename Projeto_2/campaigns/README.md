# campaigns/

Campanhas automatizadas e repetíveis (carga, falha controlada, update/rollback, elasticidade e exposição progressiva), com scripts, configuração e resultados brutos e resumidos, regidas pelo [Protocolo de Medição Repetível](../docs/ODSOFT/measurement/measurement-protocol.md) (`ISSUE-18` / `#47`).

## Estrutura

| Pasta | Conteúdo | Issue |
|---|---|---|
| [`common/`](common/) | Scripts partilhados de metadados (`collect-meta.sh`), telemetria (`collect-metrics.sh`), registo de falhas (`mark-event.sh`), módulo `k6` (`k6-helpers.js`) e agregação (`summarize-run.py`) | `ISSUE-18` (`#47`) |
| [`load/`](load/README.md) | Scripts `k6` (`load-mix.js`), benchmark P1 (`monolith-bench.yml`), sonda `QA-PERF-03` (`measure_propagation_lag.py`), runners (`run-load.sh`, `run-campaign.sh`), pesquisa num catálogo grande (`run-catalog.sh`) e testes unitários; Staging e P1 vs. P2 medidos com 3 repetições (`v1.0-frozen`) | `ISSUE-25` (`#54`) |
| [`scaling/`](scaling/README.md) | Orquestrador `C-SCALE` (`run-scaling-campaign.sh`: baseline → decisão → scale-up → medição pós-scaling → comparação → scale-down) sobre [`infra/scaling/`](../infra/scaling/README.md) | `ISSUE-28` (`#57`) |
| [`elasticity/`](elasticity/README.md) | Procura variável (`base → >Y → base`) com a política de escala ligada: `run-elasticity.sh`, análise da série temporal e [resultados](elasticity/results/20261231-103713_c-elast/campaign-summary.md) | `ISSUE-26` (`#55`) |
| [`availability/`](availability/) | Atualização, queda de réplica, *rollback* por *health check*, RabbitMQ, MongoDB, `lms-authnusers` e *gateway* em baixo: `run-official.sh` corre a campanha oficial, com os quatro serviços e também com o `lms-lendings` e o PostgreSQL em baixo; `run-campaign.sh` e `run-availability.sh` são da preliminar; [resultados](availability/results/campaign-summary.md) | `ISSUE-27` (`#56`) |
| [`compatibility/`](compatibility/) | Coleção Postman do P1 executada no monólito e nos microserviços, com as respostas comparadas uma a uma (`QA-API-01`): `p1_collection.py`; [resultado](compatibility/results/20261230-192520_p1-collection/summary.md) | `ISSUE-29` (`#58`) |
| [`rollout-release/`](rollout-release/) | Medições contínuas de zero-downtime em Blue/Green, Release Gradual (`4.1`) e estratégias `4.2–4.4`; [`blue-green/`](rollout-release/blue-green/README.md): Blue/Green Deployment do `lms-authnusers` com validação *dark* (`#46`) e *switch-back*; [`gradual/`](rollout-release/gradual/README.md): *release* gradual por *feature flags*; [`canary/`](rollout-release/canary/): tráfego k6, `run-canary.sh` e resultados do Canary com revogação automática; [`beta/`](rollout-release/beta/): tráfego por *cohort*, `run-beta.sh` e resultados da *release* Beta; [`rolling/`](rollout-release/rolling/): *rolling update* do `lms-lendings`; [`dark-launch/`](rollout-release/dark-launch/): *dark launch* e *kill switch*; [`ab-testing/`](rollout-release/ab-testing/): A/B Testing, com ensaio A/A | `ISSUE-19` (`#48`), `ISSUE-20` (`#49`), `ISSUE-21` (`#50`), `ISSUE-22` (`#51`), `ISSUE-23` (`#52`), `ISSUE-24` (`#53`) |

## Uso Rápido dos Scripts Partilhados (`common/`)

Requer Python 3.8+ e k6. No Windows, correr no Git Bash; o Python instala-se com `winget install Python.Python.3.12 --scope user` (e reabrir o terminal), e nos comandos abaixo usa-se `python` em vez de `python3`.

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
  --probe books1=http://localhost:8087/actuator/health \
  --probe readers=http://localhost:8085/actuator/health/readiness \
  --prometheus readers=http://localhost:8085/actuator/prometheus \
  --stop-file "$RUN_DIR/.stop" &
METRICS_PID=$!

# 4) Executar a medição k6 (exportando p(99) e contadores 2xx/4xx/5xx/transporte)
# k6 run \
#   --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
#   --summary-export="$RUN_DIR/k6-summary.json" \
#   --out csv="$RUN_DIR/k6-timeseries.csv" \
#   campaigns/load/<script>.js
# Nas campanhas com falhas, imediatamente antes de a provocar:
# ./campaigns/common/mark-event.sh "$RUN_DIR" fault_injected "docker kill readers_in_lms_network"

# 5) Terminar telemetria e gerar summary.md + summary.json
touch "$RUN_DIR/.stop" && wait "$METRICS_PID"
rm "$RUN_DIR/.stop"
python3 campaigns/common/summarize-run.py --run-dir "$RUN_DIR"

# 6) Agregar n repetições (mediana, min, max, desvio padrão e IQR)
# python3 campaigns/common/summarize-run.py --compare "$RUN_DIR_R1" "$RUN_DIR_R2" "$RUN_DIR_R3" \
#   --out-md campaigns/load/results/staging-nominal-summary.md \
#   --out-json campaigns/load/results/staging-nominal-summary.json

# 7) Comparar antes e depois (ex.: P1 vs. P2, 2 vs. 4 réplicas)
# python3 campaigns/common/summarize-run.py --baseline "$P1_R1" "$P1_R2" "$P1_R3" --candidate "$P2_R1" "$P2_R2" "$P2_R3" \
#   --out-md campaigns/load/results/p1-vs-p2.md --out-json campaigns/load/results/p1-vs-p2.json
```

Um script k6 mínimo, com o login fora das métricas:

```js
import http from 'k6/http';
import { authHeaders, loginJwt, measurementOptions, recordStatusClass } from '../common/k6-helpers.js';

export const options = measurementOptions(
  { nominal: { executor: 'constant-arrival-rate', rate: 20, timeUnit: '1s', duration: '120s', preAllocatedVUs: 50, maxVUs: 200 } },
  { 'http_req_duration{phase:measure}': ['p(95)<300'] },
);
export const setup = () => ({ token: loginJwt(__ENV.AUTH_URL, __ENV.LMS_USERNAME, __ENV.LMS_PASSWORD) });
export default (data) => recordStatusClass(http.get(`${__ENV.BASE_URL}/api/books/9789720706386`, { headers: authHeaders(data.token) }));
```
