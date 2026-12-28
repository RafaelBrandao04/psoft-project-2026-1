# Resumo de Execução — `20261227-234236_canary-induced-failure_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-induced-failure` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-27T23:42:36Z` |
| Commit / Branch | `3dd2b435fb20` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1423 | 9.98 | 16.87 | 63.27 | 98.86 | 186.91 | 0.632 | 100.000 | 99.37 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1414`, `4xx=9`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 144 | 144 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 5.7 | events.csv |
| TTR | 18.7 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-27T23:43:12.774Z` | `canary_started` | 2.0.2-3dd2b43 on green, live 2.0.2-d9afa3b |
| `2026-12-27T23:44:09.504Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2026-12-27T23:44:13.533Z` | `fault_injected` | candidate with SERVER_MAXHTTPREQUESTHEADERSIZE exposed to 10 % |
| `2026-12-27T23:44:13.746Z` | `step_10` | 10 % of the requests on green |
| `2026-12-27T23:44:19.253Z` | `fault_detected` | release validation failed at 10 % |
| `2026-12-27T23:44:20.326Z` | `exposure_withdrawn` | weights 100 % blue (2.0.2-d9afa3b) |
| `2026-12-27T23:44:32.199Z` | `recovered` | 100 % on blue: no requests on the candidate since +3 s, live release validated |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 63 | 3.40 | 5.90 | 8.01 | 20.81 | 23.66 |
| `lmscanary_authnusers.1.qs7rd34hlhbzdshwvlo9dlmwf` | 65 | 5.63 | 15.07 | 81.56 | 327.92 | 331.00 |
| `lmscanary_books-command-blue.1.le3oph7dd32fsdyxwockkhzl9` | 65 | 8.04 | 21.64 | 28.77 | 355.25 | 361.20 |
| `lmscanary_books-command-blue.2.tj2c480datn8x4ljrtcek6d2w` | 65 | 8.02 | 16.64 | 23.66 | 353.32 | 360.40 |
| `lmscanary_books-command-green.1.iqi6d8v8tmu12w2aashrgdp43` | 35 | 148.22 | 300.26 | 336.07 | 272.24 | 353.70 |
| `lmscanary_books-command-green.2.85rghwsoc9dge0vsyo18rtri3` | 35 | 148.55 | 324.21 | 381.85 | 271.93 | 355.90 |
| `lmscanary_books-query-blue.1.gabbcswoo6o0xfx5vybyy0hov` | 65 | 13.39 | 35.43 | 43.09 | 289.01 | 299.10 |
| `lmscanary_books-query-blue.2.nwfm5s05x57qfayt9cs9dgqo5` | 65 | 14.00 | 34.67 | 46.08 | 288.17 | 298.20 |
| `lmscanary_books-query-green.1.un9sjnx75g7x9xjvn8bykzgd5` | 35 | 118.67 | 294.90 | 308.45 | 229.45 | 275.00 |
| `lmscanary_books-query-green.2.83wbdef6vltd1gzmiaims1ppt` | 35 | 130.41 | 376.76 | 389.40 | 230.73 | 306.60 |
| `lmscanary_mongo.1.55ehkevg13gc9cfyj7vooic8s` | 65 | 21.32 | 87.51 | 115.24 | 108.87 | 212.00 |
| `lmscanary_postgres.1.q060gkvcarn2n2gqargqsuj0f` | 65 | 4.36 | 17.75 | 27.62 | 114.85 | 139.90 |
| `lmscanary_rabbitmq.1.tiwp3vdkxdqqky769p7kejj59` | 65 | 43.19 | 201.94 | 400.61 | 179.56 | 235.40 |
| `lmscanary_traefik.1.y1au2sme2y5d1i4jb731ntz8v` | 65 | 7.38 | 24.32 | 52.86 | 30.79 | 34.97 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 65 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 65 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 65 | 0–2 | 0–2 |
| `lmscanary_books-query-blue` | 65 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 65 | 0–2 | 0–2 |
| `lmscanary_mongo` | 65 | 1–1 | 1–1 |
| `lmscanary_postgres` | 65 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 65 | 1–1 | 1–1 |
| `lmscanary_traefik` | 65 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 145 | 145 | 100.00 | 12.33 | 26.69 |
