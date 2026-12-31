# Resumo de Execução — `20261231-005023_staging-staircase-warm_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-staircase-warm` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T00:50:23Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 30463 | 119.41 | 130.68 | 8316.02 | 35521.70 | 42583.15 | 2.534 | 97.466 | 97.47 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=29691`, `4xx=0`, `5xx=772`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 97.466 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 955 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 256 | 154 | 60.156 | 42 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.pt1vmh36fhmjkm5oelxvbj2hf` | 82 | 88.10 | 106.02 | 116.71 | 363.83 | 426.70 |
| `lms-staging_authnusers.2.mciqyao17tmnw04u5acnerh96` | 82 | 87.54 | 105.73 | 111.69 | 372.00 | 432.60 |
| `lms-staging_books-command.1.u3wy6wmtgqsfabie9ba9aow17` | 82 | 12.31 | 27.63 | 52.93 | 367.55 | 374.10 |
| `lms-staging_books-command.2.9u4ikd9c7kha9ejzif0r279p1` | 82 | 11.38 | 25.72 | 55.66 | 367.88 | 373.60 |
| `lms-staging_books-query.1.tetdobrdobkazcv4r555tic6f` | 82 | 51.50 | 92.31 | 112.70 | 311.45 | 329.40 |
| `lms-staging_books-query.2.plorcm5yc7wa09m3okak86jl0` | 82 | 52.00 | 93.20 | 102.24 | 315.42 | 334.40 |
| `lms-staging_gateway.1.72c27wqc5ykdf7a0hlje3ff0f` | 82 | 19.22 | 38.56 | 50.62 | 76.45 | 127.90 |
| `lms-staging_gateway.2.zd1nsg9vxs82otj78n6giqklf` | 82 | 17.93 | 38.36 | 48.70 | 73.46 | 127.70 |
| `lms-staging_lendings.1.3gq14g9ct0jb8j3h8fp9kjr46` | 82 | 7.98 | 16.89 | 20.92 | 310.21 | 314.10 |
| `lms-staging_lendings.2.ndihs3pqs05azw6wzmv8aovtr` | 82 | 7.88 | 16.69 | 24.46 | 311.05 | 314.80 |
| `lms-staging_mongo-books.1.kfxs6irab8lc2yr5099rtb20a` | 82 | 22.81 | 69.12 | 82.04 | 199.89 | 301.60 |
| `lms-staging_postgres-books.1.4k34k8om9gxg2lsw6361l7f7k` | 82 | 3.84 | 15.51 | 20.89 | 69.71 | 72.84 |
| `lms-staging_postgres-lendings.1.vqkxc7oburpo0urkota4i1fvq` | 82 | 3.84 | 15.55 | 18.40 | 59.61 | 64.05 |
| `lms-staging_postgres-readers.1.cihf2rq08as2h000p56gm3o2m` | 82 | 3.10 | 15.50 | 23.47 | 62.60 | 65.98 |
| `lms-staging_postgres-users.1.qb896ipeq81y3iy61g7fc4ld0` | 82 | 3.39 | 14.80 | 31.86 | 66.03 | 70.30 |
| `lms-staging_rabbitmq.1.8lt5gneuf0h8kcmubbsaatzdq` | 82 | 26.15 | 100.38 | 260.72 | 155.53 | 205.40 |
| `lms-staging_readers.1.5haajuntuepskfpmi6nylnd0v` | 82 | 5.95 | 15.31 | 48.47 | 313.80 | 317.00 |
| `lms-staging_readers.2.55iimyfyu7dbcwtv2n5rptsp1` | 82 | 5.64 | 15.07 | 21.22 | 314.82 | 318.50 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 82 | 2–2 | 2–2 |
| `lms-staging_books-command` | 82 | 2–2 | 2–2 |
| `lms-staging_books-query` | 82 | 2–2 | 2–2 |
| `lms-staging_gateway` | 82 | 2–2 | 2–2 |
| `lms-staging_lendings` | 82 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 82 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 82 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 82 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 82 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 82 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 82 | 1–1 | 1–1 |
| `lms-staging_readers` | 82 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 131 | 114 | 87.02 | 459.66 | 2015.50 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 131 | 112 | 85.50 | 533.13 | 2016.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 132 | 132 | 100.00 | 52.22 | 125.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 132 | 132 | 100.00 | 48.99 | 125.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 132 | 132 | 100.00 | 106.08 | 349.15 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 132 | 132 | 100.00 | 109.67 | 382.20 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 131 | 131 | 100.00 | 42.79 | 109.50 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 131 | 131 | 100.00 | 51.49 | 140.50 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 131 | 131 | 100.00 | 45.52 | 109.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 131 | 131 | 100.00 | 44.56 | 125.00 |
