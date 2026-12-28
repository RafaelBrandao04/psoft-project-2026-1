# Resumo de Execução — `20261228-150420_beta-low-usage_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-low-usage` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T15:04:20Z` |
| Commit / Branch | `8f1c414bc15b` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1371 | 5.60 | 5.72 | 10.77 | 15.84 | 34.99 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=546`, `4xx=825`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 204 | 204 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T15:04:57.413Z` | `stage_set` | OFF v19: start of the progression |
| `2026-12-28T15:05:01.462Z` | `stage_applied` | OFF v19 on 2 query replicas in 3897 ms |
| `2026-12-28T15:05:04.274Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:05:04.676Z` | `stage_set` | INTERNAL v20: progression OFF -> INTERNAL (criteria.env) |
| `2026-12-28T15:05:08.541Z` | `stage_applied` | INTERNAL v20 on 2 query replicas in 3717 ms |
| `2026-12-28T15:05:11.889Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:05:14.402Z` | `observation_started` | INTERNAL: 60 s |
| `2026-12-28T15:06:17.172Z` | `criteria_met` | INTERNAL: 123 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2026-12-28T15:06:17.610Z` | `stage_set` | BETA v21: progression INTERNAL -> BETA (criteria.env) |
| `2026-12-28T15:06:21.211Z` | `stage_applied` | BETA v21 on 2 query replicas in 3474 ms |
| `2026-12-28T15:06:24.191Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:06:26.142Z` | `observation_started` | BETA: 90 s |
| `2026-12-28T15:07:58.682Z` | `held` | BETA kept: 9 requests of the beta cohort < 40;3 feedback answers of the beta cohort < 8;useful ratio 0.33 < 0.6 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 119 | 1.22 | 2.01 | 2.90 | 19.84 | 22.00 |
| `lmscanary_authnusers.1.i881llnuoe0ro4rhrzdymas92` | 120 | 2.58 | 8.30 | 38.60 | 344.95 | 349.90 |
| `lmscanary_books-command-blue.1.kt8gou3r7nsijc2b86q8e41om` | 120 | 2.09 | 7.76 | 14.14 | 387.35 | 393.10 |
| `lmscanary_books-command-blue.2.jxpige7h4gigpuvd1okjyfbj7` | 120 | 1.99 | 6.54 | 21.18 | 391.76 | 396.20 |
| `lmscanary_books-query-blue.1.hwpp6ltqpauewxkgqzekr6rv7` | 120 | 2.33 | 6.83 | 10.87 | 310.20 | 315.30 |
| `lmscanary_books-query-blue.2.a66cxkat2eylpejw596h14h40` | 120 | 2.42 | 7.02 | 11.19 | 306.50 | 315.60 |
| `lmscanary_mongo.1.b9rlaa4k4cgdi07bhetrksg84` | 120 | 11.03 | 48.14 | 64.00 | 85.07 | 197.50 |
| `lmscanary_postgres.1.hy4vsfx1io08e3v1gljduvlia` | 120 | 1.80 | 7.87 | 8.83 | 97.46 | 105.50 |
| `lmscanary_rabbitmq.1.56au8bbnitk24368osfp7cicl` | 120 | 30.83 | 277.48 | 321.70 | 150.11 | 210.80 |
| `lmscanary_traefik.1.nada40z1dxy2t3axvp0vd2xef` | 120 | 2.75 | 9.46 | 12.37 | 31.62 | 38.68 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 120 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 120 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 120 | 0–0 | 0–0 |
| `lmscanary_books-query-blue` | 120 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 120 | 0–0 | 0–0 |
| `lmscanary_mongo` | 120 | 1–1 | 1–1 |
| `lmscanary_postgres` | 120 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 120 | 1–1 | 1–1 |
| `lmscanary_traefik` | 120 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 246 | 246 | 100.00 | 8.09 | 23.47 |
