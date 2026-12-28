# Resumo de Execução — `20261227-234509_canary-induced-failure_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-induced-failure` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-27T23:45:09Z` |
| Commit / Branch | `3dd2b435fb20` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1387 | 9.99 | 10.68 | 49.41 | 82.21 | 131.75 | 0.721 | 100.000 | 99.28 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1377`, `4xx=10`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 140 | 140 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 6.3 | events.csv |
| TTR | 19.2 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-27T23:45:44.920Z` | `canary_started` | 2.0.2-3dd2b43 on green, live 2.0.2-d9afa3b |
| `2026-12-27T23:46:37.867Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2026-12-27T23:46:41.508Z` | `fault_injected` | candidate with SERVER_MAXHTTPREQUESTHEADERSIZE exposed to 10 % |
| `2026-12-27T23:46:41.690Z` | `step_10` | 10 % of the requests on green |
| `2026-12-27T23:46:47.804Z` | `fault_detected` | release validation failed at 10 % |
| `2026-12-27T23:46:49.058Z` | `exposure_withdrawn` | weights 100 % blue (2.0.2-d9afa3b) |
| `2026-12-27T23:47:00.702Z` | `recovered` | 100 % on blue: no requests on the candidate since +4 s, live release validated |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 62 | 3.40 | 6.71 | 7.75 | 22.60 | 24.61 |
| `lmscanary_authnusers.1.qs7rd34hlhbzdshwvlo9dlmwf` | 63 | 3.97 | 14.65 | 39.50 | 330.08 | 332.20 |
| `lmscanary_books-command-blue.1.le3oph7dd32fsdyxwockkhzl9` | 63 | 6.29 | 15.25 | 44.91 | 364.21 | 368.70 |
| `lmscanary_books-command-blue.2.tj2c480datn8x4ljrtcek6d2w` | 63 | 6.68 | 16.97 | 42.31 | 362.06 | 367.60 |
| `lmscanary_books-command-green.1.xzqeqv1ih89lvqqo869hyn6kd` | 33 | 141.74 | 309.91 | 360.22 | 285.94 | 358.70 |
| `lmscanary_books-command-green.2.5apbjduil6jf3dwywukzctsf5` | 33 | 142.39 | 305.12 | 349.90 | 284.49 | 363.30 |
| `lmscanary_books-query-blue.1.gabbcswoo6o0xfx5vybyy0hov` | 63 | 7.68 | 19.23 | 32.63 | 298.89 | 301.30 |
| `lmscanary_books-query-blue.2.nwfm5s05x57qfayt9cs9dgqo5` | 63 | 8.02 | 21.69 | 40.27 | 297.78 | 305.10 |
| `lmscanary_books-query-green.1.yta2l0vksbusu3ut8nab0blkc` | 33 | 125.04 | 370.95 | 386.69 | 231.52 | 293.20 |
| `lmscanary_books-query-green.2.oud6frvkbfd1zq35p4tgnb13s` | 33 | 115.18 | 350.56 | 422.83 | 240.15 | 286.40 |
| `lmscanary_mongo.1.55ehkevg13gc9cfyj7vooic8s` | 63 | 19.19 | 75.23 | 111.22 | 112.39 | 212.70 |
| `lmscanary_postgres.1.q060gkvcarn2n2gqargqsuj0f` | 63 | 3.54 | 11.49 | 23.69 | 117.97 | 143.00 |
| `lmscanary_rabbitmq.1.tiwp3vdkxdqqky769p7kejj59` | 63 | 43.49 | 246.09 | 334.19 | 179.99 | 238.10 |
| `lmscanary_traefik.1.y1au2sme2y5d1i4jb731ntz8v` | 63 | 7.53 | 23.12 | 55.92 | 34.82 | 37.28 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 63 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 63 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 63 | 0–2 | 0–2 |
| `lmscanary_books-query-blue` | 63 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 63 | 0–2 | 0–2 |
| `lmscanary_mongo` | 63 | 1–1 | 1–1 |
| `lmscanary_postgres` | 63 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 63 | 1–1 | 1–1 |
| `lmscanary_traefik` | 63 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 140 | 140 | 100.00 | 11.76 | 28.11 |
