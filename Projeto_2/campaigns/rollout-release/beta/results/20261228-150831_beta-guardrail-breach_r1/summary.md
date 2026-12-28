# Resumo de Execução — `20261228-150845_beta-guardrail-breach_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-guardrail-breach` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T15:08:45Z` |
| Commit / Branch | `8f1c414bc15b` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2244 | 8.85 | 6.23 | 11.11 | 16.89 | 80.48 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=955`, `4xx=1289`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 213 | 213 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T15:09:21.932Z` | `stage_set` | OFF v23: start of the progression |
| `2026-12-28T15:09:25.901Z` | `stage_applied` | OFF v23 on 2 query replicas in 3867 ms |
| `2026-12-28T15:09:29.191Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:09:29.642Z` | `stage_set` | INTERNAL v24: progression OFF -> INTERNAL (criteria.env) |
| `2026-12-28T15:09:31.849Z` | `stage_applied` | INTERNAL v24 on 2 query replicas in 1950 ms |
| `2026-12-28T15:09:35.070Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:09:37.165Z` | `observation_started` | INTERNAL: 60 s |
| `2026-12-28T15:10:40.098Z` | `criteria_met` | INTERNAL: 124 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2026-12-28T15:10:40.545Z` | `stage_set` | BETA v25: progression INTERNAL -> BETA (criteria.env) |
| `2026-12-28T15:10:44.747Z` | `stage_applied` | BETA v25 on 2 query replicas in 3899 ms |
| `2026-12-28T15:10:47.835Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:10:49.945Z` | `observation_started` | BETA: 90 s |
| `2026-12-28T15:12:24.607Z` | `guardrail_broken` | BETA: p95 5 ms > 1 ms |
| `2026-12-28T15:12:25.250Z` | `stage_set` | INTERNAL v26: reduced: p95 5 ms > 1 ms |
| `2026-12-28T15:12:27.918Z` | `stage_applied` | INTERNAL v26 on 2 query replicas in 2485 ms |
| `2026-12-28T15:12:31.668Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:12:31.919Z` | `stage_reduced` | back to INTERNAL in 7080 ms (all query replicas) |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 122 | 1.75 | 2.68 | 3.62 | 21.86 | 24.27 |
| `lmscanary_authnusers.1.i881llnuoe0ro4rhrzdymas92` | 123 | 3.36 | 14.01 | 62.38 | 346.11 | 351.30 |
| `lmscanary_books-command-blue.1.kt8gou3r7nsijc2b86q8e41om` | 123 | 2.36 | 6.64 | 24.55 | 387.88 | 392.70 |
| `lmscanary_books-command-blue.2.jxpige7h4gigpuvd1okjyfbj7` | 123 | 2.12 | 6.38 | 15.43 | 392.30 | 397.20 |
| `lmscanary_books-query-blue.1.hwpp6ltqpauewxkgqzekr6rv7` | 123 | 4.35 | 13.74 | 45.10 | 312.06 | 316.80 |
| `lmscanary_books-query-blue.2.a66cxkat2eylpejw596h14h40` | 123 | 5.02 | 15.61 | 72.40 | 308.32 | 311.30 |
| `lmscanary_mongo.1.b9rlaa4k4cgdi07bhetrksg84` | 123 | 10.62 | 54.04 | 68.51 | 86.81 | 197.80 |
| `lmscanary_postgres.1.hy4vsfx1io08e3v1gljduvlia` | 123 | 1.89 | 8.23 | 11.94 | 97.37 | 101.50 |
| `lmscanary_rabbitmq.1.56au8bbnitk24368osfp7cicl` | 123 | 33.29 | 256.55 | 331.70 | 150.47 | 210.80 |
| `lmscanary_traefik.1.nada40z1dxy2t3axvp0vd2xef` | 123 | 3.46 | 11.87 | 17.55 | 32.55 | 44.06 |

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
| `gateway` | `http://localhost:8190/ping` | 255 | 255 | 100.00 | 7.89 | 23.45 |
