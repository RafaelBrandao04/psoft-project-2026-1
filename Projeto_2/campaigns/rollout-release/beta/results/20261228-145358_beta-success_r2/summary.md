# Resumo de Execução — `20261228-145413_beta-success_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-success` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T14:54:13Z` |
| Commit / Branch | `8f1c414bc15b` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2835 | 9.32 | 8.27 | 16.42 | 24.41 | 50.54 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1772`, `4xx=1063`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 265 | 265 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T14:54:52.078Z` | `stage_set` | OFF v10: start of the progression |
| `2026-12-28T14:54:54.534Z` | `stage_applied` | OFF v10 on 2 query replicas in 2222 ms |
| `2026-12-28T14:54:57.731Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T14:54:58.231Z` | `stage_set` | INTERNAL v11: progression OFF -> INTERNAL (criteria.env) |
| `2026-12-28T14:55:00.468Z` | `stage_applied` | INTERNAL v11 on 2 query replicas in 2080 ms |
| `2026-12-28T14:55:03.790Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T14:55:05.826Z` | `observation_started` | INTERNAL: 60 s |
| `2026-12-28T14:56:09.210Z` | `criteria_met` | INTERNAL: 124 requests and 36 answers (0.78 useful) of the internal cohort, p95 10 ms, error rate 0.0000, no leaks |
| `2026-12-28T14:56:09.753Z` | `stage_set` | BETA v12: progression INTERNAL -> BETA (criteria.env) |
| `2026-12-28T14:56:14.591Z` | `stage_applied` | BETA v12 on 2 query replicas in 4687 ms |
| `2026-12-28T14:56:18.155Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T14:56:21.354Z` | `observation_started` | BETA: 90 s |
| `2026-12-28T14:57:54.549Z` | `criteria_met` | BETA: 278 requests and 83 answers (0.81 useful) of the beta cohort, p95 10 ms, error rate 0.0000, no leaks |
| `2026-12-28T14:57:55.060Z` | `stage_set` | GENERAL v13: progression BETA -> GENERAL (criteria.env) |
| `2026-12-28T14:57:57.656Z` | `stage_applied` | GENERAL v13 on 2 query replicas in 2290 ms |
| `2026-12-28T14:58:01.430Z` | `audience_checked` | GENERAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T14:58:03.914Z` | `observation_started` | GENERAL: 45 s |
| `2026-12-28T14:58:52.107Z` | `criteria_met` | GENERAL: 143 requests and 42 answers (0.86 useful) of the public cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2026-12-28T14:58:52.209Z` | `released` | GENERAL: every user sees related-books |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 140 | 2.06 | 2.98 | 9.39 | 22.31 | 25.03 |
| `lmscanary_authnusers.1.i881llnuoe0ro4rhrzdymas92` | 141 | 3.07 | 10.43 | 35.47 | 339.33 | 344.40 |
| `lmscanary_books-command-blue.1.kt8gou3r7nsijc2b86q8e41om` | 141 | 3.36 | 8.87 | 25.19 | 380.95 | 386.10 |
| `lmscanary_books-command-blue.2.jxpige7h4gigpuvd1okjyfbj7` | 141 | 3.53 | 9.36 | 38.12 | 384.83 | 390.00 |
| `lmscanary_books-query-blue.1.hwpp6ltqpauewxkgqzekr6rv7` | 141 | 5.17 | 11.77 | 49.80 | 307.21 | 312.30 |
| `lmscanary_books-query-blue.2.a66cxkat2eylpejw596h14h40` | 141 | 4.76 | 11.38 | 44.13 | 303.39 | 311.80 |
| `lmscanary_mongo.1.b9rlaa4k4cgdi07bhetrksg84` | 141 | 12.41 | 61.70 | 94.80 | 87.19 | 198.70 |
| `lmscanary_postgres.1.hy4vsfx1io08e3v1gljduvlia` | 141 | 2.04 | 8.62 | 10.42 | 97.23 | 102.10 |
| `lmscanary_rabbitmq.1.56au8bbnitk24368osfp7cicl` | 141 | 31.93 | 260.57 | 364.08 | 148.26 | 208.80 |
| `lmscanary_traefik.1.nada40z1dxy2t3axvp0vd2xef` | 141 | 3.80 | 12.48 | 22.15 | 32.20 | 47.74 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 141 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 141 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 141 | 0–0 | 0–0 |
| `lmscanary_books-query-blue` | 141 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 141 | 0–0 | 0–0 |
| `lmscanary_mongo` | 141 | 1–1 | 1–1 |
| `lmscanary_postgres` | 141 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 141 | 1–1 | 1–1 |
| `lmscanary_traefik` | 141 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 305 | 305 | 100.00 | 8.85 | 23.39 |
