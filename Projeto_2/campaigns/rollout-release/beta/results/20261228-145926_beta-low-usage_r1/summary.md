# Resumo de Execução — `20261228-145942_beta-low-usage_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-low-usage` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T14:59:42Z` |
| Commit / Branch | `8f1c414bc15b` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1398 | 5.61 | 6.28 | 13.45 | 32.38 | 3198.29 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=560`, `4xx=838`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 209 | 209 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T15:00:20.336Z` | `stage_set` | OFF v15: start of the progression |
| `2026-12-28T15:00:24.162Z` | `stage_applied` | OFF v15 on 2 query replicas in 3699 ms |
| `2026-12-28T15:00:26.940Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:00:27.451Z` | `stage_set` | INTERNAL v16: progression OFF -> INTERNAL (criteria.env) |
| `2026-12-28T15:00:31.204Z` | `stage_applied` | INTERNAL v16 on 2 query replicas in 3588 ms |
| `2026-12-28T15:00:34.062Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:00:35.974Z` | `observation_started` | INTERNAL: 60 s |
| `2026-12-28T15:01:39.849Z` | `criteria_met` | INTERNAL: 124 requests and 36 answers (0.78 useful) of the internal cohort, p95 10 ms, error rate 0.0000, no leaks |
| `2026-12-28T15:01:40.877Z` | `stage_set` | BETA v17: progression INTERNAL -> BETA (criteria.env) |
| `2026-12-28T15:01:45.687Z` | `stage_applied` | BETA v17 on 2 query replicas in 4588 ms |
| `2026-12-28T15:01:50.982Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T15:01:53.063Z` | `observation_started` | BETA: 90 s |
| `2026-12-28T15:03:26.400Z` | `held` | BETA kept: 9 requests of the beta cohort < 40;2 feedback answers of the beta cohort < 8;useful ratio 0.50 < 0.6 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 120 | 1.54 | 2.64 | 8.12 | 20.10 | 22.62 |
| `lmscanary_authnusers.1.i881llnuoe0ro4rhrzdymas92` | 121 | 3.86 | 14.03 | 88.33 | 343.07 | 344.70 |
| `lmscanary_books-command-blue.1.kt8gou3r7nsijc2b86q8e41om` | 121 | 3.45 | 7.88 | 100.35 | 385.82 | 387.70 |
| `lmscanary_books-command-blue.2.jxpige7h4gigpuvd1okjyfbj7` | 121 | 3.38 | 10.29 | 104.17 | 390.06 | 398.10 |
| `lmscanary_books-query-blue.1.hwpp6ltqpauewxkgqzekr6rv7` | 121 | 2.49 | 6.95 | 27.12 | 309.56 | 314.10 |
| `lmscanary_books-query-blue.2.a66cxkat2eylpejw596h14h40` | 121 | 2.58 | 7.64 | 18.43 | 305.61 | 310.90 |
| `lmscanary_mongo.1.b9rlaa4k4cgdi07bhetrksg84` | 121 | 11.68 | 60.36 | 107.08 | 90.39 | 192.40 |
| `lmscanary_postgres.1.hy4vsfx1io08e3v1gljduvlia` | 121 | 1.98 | 8.10 | 14.01 | 97.25 | 101.20 |
| `lmscanary_rabbitmq.1.56au8bbnitk24368osfp7cicl` | 121 | 34.69 | 271.72 | 344.57 | 150.64 | 213.30 |
| `lmscanary_traefik.1.nada40z1dxy2t3axvp0vd2xef` | 121 | 3.40 | 10.79 | 40.65 | 31.93 | 43.36 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 121 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 121 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 121 | 0–0 | 0–0 |
| `lmscanary_books-query-blue` | 121 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 121 | 0–0 | 0–0 |
| `lmscanary_mongo` | 121 | 1–1 | 1–1 |
| `lmscanary_postgres` | 121 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 121 | 1–1 | 1–1 |
| `lmscanary_traefik` | 121 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 251 | 251 | 100.00 | 8.13 | 23.44 |
