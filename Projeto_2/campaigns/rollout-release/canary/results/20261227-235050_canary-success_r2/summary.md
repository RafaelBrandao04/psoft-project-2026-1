# Resumo de Execução — `20261227-235050_canary-success_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-success` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-27T23:50:50Z` |
| Commit / Branch | `3dd2b435fb20` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2867 | 10.00 | 9.16 | 29.01 | 49.21 | 335.79 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2867`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 288 | 288 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-27T23:51:25.253Z` | `canary_started` | 2.0.2-3dd2b43 on green, live 2.0.2-d9afa3b |
| `2026-12-27T23:52:14.926Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2026-12-27T23:52:18.237Z` | `step_10` | 10 % of the requests on green |
| `2026-12-27T23:52:58.769Z` | `step_25` | 25 % of the requests on green |
| `2026-12-27T23:53:38.233Z` | `step_50` | 50 % of the requests on green |
| `2026-12-27T23:54:17.891Z` | `step_100` | 100 % of the requests on green |
| `2026-12-27T23:55:10.822Z` | `promoted` | 2.0.2-3dd2b43 live on green; 2.0.2-d9afa3b scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 136 | 2.68 | 4.03 | 6.72 | 21.77 | 23.35 |
| `lmscanary_authnusers.1.qs7rd34hlhbzdshwvlo9dlmwf` | 137 | 3.33 | 10.23 | 68.58 | 340.27 | 345.10 |
| `lmscanary_books-command-blue.1.le3oph7dd32fsdyxwockkhzl9` | 123 | 3.09 | 8.51 | 25.08 | 376.13 | 382.10 |
| `lmscanary_books-command-blue.2.tj2c480datn8x4ljrtcek6d2w` | 123 | 3.31 | 9.22 | 48.14 | 373.25 | 376.20 |
| `lmscanary_books-command-green.1.747ewciztxhx61hmlj1xdzvqf` | 121 | 42.65 | 289.55 | 345.33 | 350.47 | 382.60 |
| `lmscanary_books-command-green.2.sskhm9d8xyftspeeiwaa35r2b` | 121 | 40.25 | 274.20 | 366.00 | 349.26 | 387.10 |
| `lmscanary_books-query-blue.1.gabbcswoo6o0xfx5vybyy0hov` | 123 | 5.83 | 14.05 | 99.18 | 305.77 | 312.20 |
| `lmscanary_books-query-blue.2.nwfm5s05x57qfayt9cs9dgqo5` | 123 | 4.96 | 14.28 | 74.60 | 305.19 | 310.10 |
| `lmscanary_books-query-green.1.v3bcagimpy67frrd3o4di9hz5` | 121 | 37.15 | 285.84 | 302.51 | 264.64 | 289.60 |
| `lmscanary_books-query-green.2.bq8gdirfyx4m9icqxz39snjmo` | 121 | 36.09 | 290.02 | 302.46 | 266.31 | 291.20 |
| `lmscanary_mongo.1.55ehkevg13gc9cfyj7vooic8s` | 137 | 14.16 | 65.42 | 89.45 | 112.08 | 223.60 |
| `lmscanary_postgres.1.q060gkvcarn2n2gqargqsuj0f` | 137 | 2.85 | 10.71 | 18.28 | 134.02 | 150.00 |
| `lmscanary_rabbitmq.1.tiwp3vdkxdqqky769p7kejj59` | 137 | 36.77 | 281.58 | 353.62 | 177.13 | 237.00 |
| `lmscanary_traefik.1.y1au2sme2y5d1i4jb731ntz8v` | 137 | 5.06 | 13.96 | 25.55 | 44.18 | 58.28 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 137 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 137 | 0–2 | 0–2 |
| `lmscanary_books-command-green` | 137 | 0–2 | 0–2 |
| `lmscanary_books-query-blue` | 137 | 0–2 | 0–2 |
| `lmscanary_books-query-green` | 137 | 0–2 | 0–2 |
| `lmscanary_mongo` | 137 | 1–1 | 1–1 |
| `lmscanary_postgres` | 137 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 137 | 1–1 | 1–1 |
| `lmscanary_traefik` | 137 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 287 | 286 | 99.65 | 15.42 | 24.74 |
