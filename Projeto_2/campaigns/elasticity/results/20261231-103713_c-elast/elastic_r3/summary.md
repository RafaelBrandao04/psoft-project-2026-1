# Resumo de Execução — `20261231-113628_elasticity-elastic_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-elastic` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T11:36:28Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 36840 | 87.69 | 28.58 | 12266.15 | 32374.48 | 38716.26 | 1.794 | 98.206 | 98.21 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=36179`, `4xx=0`, `5xx=661`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 98.206 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 358 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 421 | 303 | 71.971 | 51 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T11:38:49.731Z` | `scale_up_started` | lms-staging_authnusers 2/2->4 |
| `2026-12-31T11:41:00.588Z` | `scale_up_ready` | lms-staging_authnusers 4/4 em 130s |
| `2026-12-31T11:43:11.203Z` | `scale_down_started` | lms-staging_authnusers 4/4->2 |
| `2026-12-31T11:43:25.609Z` | `scale_down_ready` | lms-staging_authnusers 2/2 em 14s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 187 | 49.95 | 106.65 | 110.80 | 574.93 | 589.90 |
| `lms-staging_authnusers.2.jr5fp7mwvrpvj2694lenezesm` | 187 | 51.72 | 106.24 | 109.90 | 489.92 | 526.60 |
| `lms-staging_authnusers.3.zbkopmvcmhqdpijqxyki6t6gj` | 113 | 42.45 | 99.45 | 101.95 | 347.71 | 432.60 |
| `lms-staging_authnusers.4.rfebjlm2lch8ggnmvgnjm3hys` | 113 | 46.91 | 99.76 | 104.81 | 332.65 | 398.20 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 187 | 4.59 | 16.40 | 45.88 | 408.91 | 415.30 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 187 | 3.70 | 10.49 | 38.39 | 395.27 | 410.00 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 187 | 15.73 | 44.15 | 68.66 | 363.72 | 374.10 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 187 | 16.96 | 47.11 | 62.16 | 368.54 | 385.80 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 187 | 15.15 | 41.53 | 76.66 | 84.79 | 127.90 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 187 | 16.69 | 58.26 | 88.12 | 89.66 | 127.80 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 187 | 2.49 | 7.75 | 15.79 | 384.76 | 391.70 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 187 | 3.47 | 8.94 | 87.56 | 379.95 | 410.10 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 187 | 15.96 | 69.50 | 98.01 | 156.32 | 283.70 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 187 | 2.80 | 12.11 | 21.50 | 79.00 | 86.02 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 187 | 2.69 | 11.37 | 21.20 | 57.18 | 64.26 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 187 | 2.29 | 12.75 | 18.32 | 34.51 | 40.23 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 187 | 3.33 | 13.61 | 22.23 | 81.65 | 104.50 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 187 | 18.53 | 98.76 | 258.70 | 118.48 | 183.00 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 187 | 2.13 | 7.34 | 10.56 | 338.07 | 346.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 187 | 2–4 | 2–4 |
| `lms-staging_books-command` | 187 | 2–2 | 2–2 |
| `lms-staging_books-query` | 187 | 2–2 | 2–2 |
| `lms-staging_gateway` | 187 | 2–2 | 2–2 |
| `lms-staging_lendings` | 187 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 187 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 187 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 187 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 187 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 187 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 187 | 1–1 | 1–1 |
| `lms-staging_readers` | 187 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 212 | 211 | 99.53 | 231.40 | 1411.15 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 212 | 212 | 100.00 | 79.17 | 357.40 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 212 | 212 | 100.00 | 15.60 | 47.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 212 | 212 | 100.00 | 15.36 | 47.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 212 | 212 | 100.00 | 35.00 | 140.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 212 | 212 | 100.00 | 31.83 | 125.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 212 | 212 | 100.00 | 16.38 | 53.75 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 212 | 212 | 100.00 | 20.07 | 47.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 212 | 212 | 100.00 | 16.04 | 47.00 |
