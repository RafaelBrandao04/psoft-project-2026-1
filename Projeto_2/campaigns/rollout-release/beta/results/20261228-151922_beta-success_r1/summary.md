# Resumo de Execução — `20261228-151934_beta-success_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-success` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T15:19:34Z` |
| Commit / Branch | `8f1c414bc15b` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2815 | 9.31 | 5.71 | 9.32 | 14.20 | 41.21 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1749`, `4xx=1066`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 263 | 263 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T15:20:10.840Z` | `stage_set` | OFF v33: start of the progression |
| `2026-12-28T15:20:14.605Z` | `stage_applied` | OFF v33 on 2 query replicas in 3582 ms |
| `2026-12-28T15:20:17.484Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:20:17.941Z` | `stage_set` | INTERNAL v34: progression OFF -> INTERNAL (criteria.env) |
| `2026-12-28T15:20:21.469Z` | `stage_applied` | INTERNAL v34 on 2 query replicas in 3376 ms |
| `2026-12-28T15:20:24.396Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:20:26.338Z` | `observation_started` | INTERNAL: 60 s |
| `2026-12-28T15:21:29.770Z` | `criteria_met` | INTERNAL: 124 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2026-12-28T15:21:30.207Z` | `stage_set` | BETA v35: progression INTERNAL -> BETA (criteria.env) |
| `2026-12-28T15:21:34.830Z` | `stage_applied` | BETA v35 on 2 query replicas in 4163 ms |
| `2026-12-28T15:21:38.452Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:21:41.146Z` | `observation_started` | BETA: 90 s |
| `2026-12-28T15:23:13.710Z` | `criteria_met` | BETA: 276 requests and 83 answers (0.81 useful) of the beta cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2026-12-28T15:23:14.118Z` | `stage_set` | GENERAL v36: progression BETA -> GENERAL (criteria.env) |
| `2026-12-28T15:23:17.800Z` | `stage_applied` | GENERAL v36 on 2 query replicas in 3474 ms |
| `2026-12-28T15:23:20.549Z` | `audience_checked` | GENERAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:23:22.413Z` | `observation_started` | GENERAL: 45 s |
| `2026-12-28T15:24:10.007Z` | `criteria_met` | GENERAL: 141 requests and 42 answers (0.86 useful) of the public cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2026-12-28T15:24:10.101Z` | `released` | GENERAL: every user sees related-books |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 147 | 1.66 | 2.59 | 2.97 | 22.47 | 25.63 |
| `lmscanary_authnusers.1.i881llnuoe0ro4rhrzdymas92` | 148 | 2.83 | 12.92 | 33.48 | 350.37 | 355.80 |
| `lmscanary_books-command-blue.1.kt8gou3r7nsijc2b86q8e41om` | 148 | 2.09 | 5.61 | 17.48 | 390.69 | 395.90 |
| `lmscanary_books-command-blue.2.jxpige7h4gigpuvd1okjyfbj7` | 148 | 2.06 | 6.10 | 19.48 | 395.43 | 400.80 |
| `lmscanary_books-query-blue.1.hwpp6ltqpauewxkgqzekr6rv7` | 148 | 2.58 | 6.14 | 34.94 | 313.89 | 319.10 |
| `lmscanary_books-query-blue.2.a66cxkat2eylpejw596h14h40` | 148 | 2.32 | 5.44 | 17.61 | 311.80 | 317.20 |
| `lmscanary_mongo.1.b9rlaa4k4cgdi07bhetrksg84` | 148 | 9.78 | 46.39 | 59.06 | 83.86 | 198.50 |
| `lmscanary_postgres.1.hy4vsfx1io08e3v1gljduvlia` | 148 | 1.80 | 7.31 | 8.64 | 121.62 | 128.00 |
| `lmscanary_rabbitmq.1.56au8bbnitk24368osfp7cicl` | 148 | 32.66 | 280.72 | 316.35 | 154.35 | 220.40 |
| `lmscanary_traefik.1.nada40z1dxy2t3axvp0vd2xef` | 148 | 3.17 | 10.32 | 13.79 | 33.10 | 45.25 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 148 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 148 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 148 | 0–0 | 0–0 |
| `lmscanary_books-query-blue` | 148 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 148 | 0–0 | 0–0 |
| `lmscanary_mongo` | 148 | 1–1 | 1–1 |
| `lmscanary_postgres` | 148 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 148 | 1–1 | 1–1 |
| `lmscanary_traefik` | 148 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 304 | 304 | 100.00 | 8.66 | 23.72 |
