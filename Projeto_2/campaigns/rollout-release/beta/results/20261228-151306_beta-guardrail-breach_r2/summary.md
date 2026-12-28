# Resumo de Execução — `20261228-151318_beta-guardrail-breach_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-guardrail-breach` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T15:13:18Z` |
| Commit / Branch | `8f1c414bc15b` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2477 | 8.77 | 7.34 | 49.15 | 953.16 | 4121.99 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=981`, `4xx=1496`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 3 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 224 | 224 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T15:14:06.634Z` | `stage_set` | OFF v28: start of the progression |
| `2026-12-28T15:14:12.481Z` | `stage_applied` | OFF v28 on 2 query replicas in 5800 ms |
| `2026-12-28T15:14:19.009Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:14:19.747Z` | `stage_set` | INTERNAL v29: progression OFF -> INTERNAL (criteria.env) |
| `2026-12-28T15:14:26.160Z` | `stage_applied` | INTERNAL v29 on 2 query replicas in 5571 ms |
| `2026-12-28T15:14:33.802Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:14:38.543Z` | `observation_started` | INTERNAL: 60 s |
| `2026-12-28T15:15:42.022Z` | `criteria_met` | INTERNAL: 126 requests and 37 answers (0.78 useful) of the internal cohort, p95 10 ms, error rate 0.0000, no leaks |
| `2026-12-28T15:15:42.461Z` | `stage_set` | BETA v30: progression INTERNAL -> BETA (criteria.env) |
| `2026-12-28T15:15:46.280Z` | `stage_applied` | BETA v30 on 2 query replicas in 3696 ms |
| `2026-12-28T15:15:49.660Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:15:52.701Z` | `observation_started` | BETA: 90 s |
| `2026-12-28T15:17:25.651Z` | `guardrail_broken` | BETA: p95 10 ms > 1 ms |
| `2026-12-28T15:17:26.156Z` | `stage_set` | INTERNAL v31: reduced: p95 10 ms > 1 ms |
| `2026-12-28T15:17:30.335Z` | `stage_applied` | INTERNAL v31 on 2 query replicas in 4040 ms |
| `2026-12-28T15:17:33.812Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:17:33.947Z` | `stage_reduced` | back to INTERNAL in 8165 ms (all query replicas) |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 122 | 2.26 | 4.71 | 6.08 | 23.06 | 25.03 |
| `lmscanary_authnusers.1.i881llnuoe0ro4rhrzdymas92` | 123 | 4.35 | 16.64 | 89.09 | 348.40 | 354.70 |
| `lmscanary_books-command-blue.1.kt8gou3r7nsijc2b86q8e41om` | 123 | 5.48 | 25.71 | 87.15 | 388.86 | 394.10 |
| `lmscanary_books-command-blue.2.jxpige7h4gigpuvd1okjyfbj7` | 123 | 4.75 | 19.52 | 57.99 | 393.35 | 398.10 |
| `lmscanary_books-query-blue.1.hwpp6ltqpauewxkgqzekr6rv7` | 123 | 8.27 | 23.51 | 131.85 | 313.65 | 317.90 |
| `lmscanary_books-query-blue.2.a66cxkat2eylpejw596h14h40` | 123 | 6.69 | 18.98 | 166.46 | 311.33 | 315.70 |
| `lmscanary_mongo.1.b9rlaa4k4cgdi07bhetrksg84` | 123 | 16.64 | 77.60 | 123.09 | 94.02 | 197.80 |
| `lmscanary_postgres.1.hy4vsfx1io08e3v1gljduvlia` | 123 | 2.79 | 11.11 | 33.37 | 118.01 | 128.10 |
| `lmscanary_rabbitmq.1.56au8bbnitk24368osfp7cicl` | 123 | 44.11 | 292.06 | 347.92 | 157.57 | 215.30 |
| `lmscanary_traefik.1.nada40z1dxy2t3axvp0vd2xef` | 123 | 4.77 | 15.21 | 49.43 | 34.72 | 44.01 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 123 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 123 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 123 | 0–0 | 0–0 |
| `lmscanary_books-query-blue` | 123 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 123 | 0–0 | 0–0 |
| `lmscanary_mongo` | 123 | 1–1 | 1–1 |
| `lmscanary_postgres` | 123 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 123 | 1–1 | 1–1 |
| `lmscanary_traefik` | 123 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 283 | 283 | 100.00 | 14.06 | 36.56 |
