# Resumo de Execução — `20261227-234735_canary-not-ready_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-not-ready` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-27T23:47:35Z` |
| Commit / Branch | `3dd2b435fb20` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1868 | 9.99 | 10.13 | 30.10 | 47.60 | 85.44 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1868`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 188 | 188 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-27T23:48:10.098Z` | `canary_started` | 2.0.2-3dd2b43 on green, live 2.0.2-d9afa3b |
| `2026-12-27T23:50:14.506Z` | `candidate_not_ready` | no exposure: not ready in 120 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 85 | 2.83 | 4.23 | 5.34 | 21.07 | 22.66 |
| `lmscanary_authnusers.1.qs7rd34hlhbzdshwvlo9dlmwf` | 87 | 2.81 | 10.45 | 14.41 | 338.38 | 343.90 |
| `lmscanary_books-command-blue.1.le3oph7dd32fsdyxwockkhzl9` | 87 | 4.77 | 11.15 | 22.37 | 370.13 | 374.40 |
| `lmscanary_books-command-blue.2.tj2c480datn8x4ljrtcek6d2w` | 87 | 5.24 | 13.11 | 32.11 | 368.01 | 374.60 |
| `lmscanary_books-command-green.1.0jchdvfo5opcsfkpdsjfxfkoz` | 6 | 316.73 | 371.49 | 379.93 | 157.34 | 227.10 |
| `lmscanary_books-command-green.1.5muoivs446x3ss0ty1mc1g42k` | 6 | 293.30 | 344.14 | 355.46 | 146.36 | 211.20 |
| `lmscanary_books-command-green.1.98ee8lwpslgglujky7i8cnf3z` | 9 | 246.38 | 332.54 | 345.45 | 158.13 | 222.60 |
| `lmscanary_books-command-green.1.eaea6vzc7nb6kossucj6i604n` | 7 | 274.07 | 394.47 | 401.69 | 152.73 | 219.70 |
| `lmscanary_books-command-green.1.k46a2lleai8ghenwb5plfzaey` | 6 | 286.49 | 307.44 | 309.37 | 145.28 | 207.80 |
| `lmscanary_books-command-green.1.w1c60ig8z0g2csu7hzxbc08ju` | 6 | 308.87 | 385.29 | 393.79 | 151.75 | 223.50 |
| `lmscanary_books-command-green.2.13t5oonvr4iopvuw28k7tjvlf` | 6 | 288.70 | 345.42 | 346.74 | 154.71 | 219.70 |
| `lmscanary_books-command-green.2.k6n76n8paolrc9230qexecm80` | 6 | 299.31 | 394.69 | 405.66 | 151.40 | 219.60 |
| `lmscanary_books-command-green.2.shi41k4pd3c9m159ldv3c18qj` | 6 | 276.64 | 336.16 | 337.55 | 155.75 | 212.20 |
| `lmscanary_books-command-green.2.sl7uy823dgr317j3a622eo4l5` | 9 | 250.87 | 347.90 | 353.63 | 156.41 | 219.00 |
| `lmscanary_books-command-green.2.suqdbow8wx69xkoxi04t6x4vx` | 6 | 288.83 | 383.40 | 405.17 | 160.09 | 225.20 |
| `lmscanary_books-command-green.2.t5xaf8gffhbw0a9tx09v3uevx` | 6 | 278.73 | 345.17 | 358.98 | 155.10 | 215.20 |
| `lmscanary_books-query-blue.1.gabbcswoo6o0xfx5vybyy0hov` | 87 | 6.83 | 17.32 | 59.77 | 302.59 | 309.50 |
| `lmscanary_books-query-blue.2.nwfm5s05x57qfayt9cs9dgqo5` | 87 | 8.01 | 21.67 | 65.53 | 302.19 | 308.30 |
| `lmscanary_books-query-green.1.rpnrgqmvgbn2p59y5fmk8hgu9` | 57 | 63.89 | 307.88 | 389.82 | 249.08 | 281.40 |
| `lmscanary_books-query-green.2.mji8b5teiww06na1yizjm16as` | 57 | 65.32 | 381.27 | 410.70 | 249.40 | 297.70 |
| `lmscanary_mongo.1.55ehkevg13gc9cfyj7vooic8s` | 87 | 16.60 | 73.36 | 108.12 | 110.28 | 218.20 |
| `lmscanary_postgres.1.q060gkvcarn2n2gqargqsuj0f` | 87 | 2.66 | 10.81 | 15.16 | 105.79 | 106.80 |
| `lmscanary_rabbitmq.1.tiwp3vdkxdqqky769p7kejj59` | 87 | 38.08 | 265.37 | 368.08 | 181.21 | 238.70 |
| `lmscanary_traefik.1.y1au2sme2y5d1i4jb731ntz8v` | 87 | 5.73 | 17.58 | 57.66 | 37.29 | 43.74 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 87 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 87 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 87 | 0–0 | 0–2 |
| `lmscanary_books-query-blue` | 87 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 87 | 0–2 | 0–2 |
| `lmscanary_mongo` | 87 | 1–1 | 1–1 |
| `lmscanary_postgres` | 87 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 87 | 1–1 | 1–1 |
| `lmscanary_traefik` | 87 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 188 | 188 | 100.00 | 9.46 | 23.89 |
