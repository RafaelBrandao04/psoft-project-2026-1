# Resumo de Execução — `20261231-114458_elasticity-hold_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-hold` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T11:44:58Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 15599 | 37.12 | 6.13 | 94.14 | 149.16 | 1145.90 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=15599`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 421 | 421 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 200 | 16.09 | 32.68 | 96.03 | 552.36 | 556.90 |
| `lms-staging_authnusers.2.jr5fp7mwvrpvj2694lenezesm` | 200 | 17.53 | 39.09 | 68.56 | 452.03 | 459.60 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 200 | 3.31 | 5.85 | 102.10 | 453.96 | 534.20 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 200 | 2.61 | 5.35 | 80.45 | 432.23 | 449.10 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 200 | 4.85 | 10.12 | 13.49 | 352.81 | 354.60 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 200 | 5.03 | 10.61 | 24.43 | 377.10 | 378.80 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 200 | 5.69 | 14.59 | 21.10 | 54.91 | 64.04 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 200 | 5.88 | 14.50 | 19.51 | 65.04 | 77.11 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 200 | 1.70 | 4.94 | 12.41 | 379.53 | 386.00 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 200 | 1.62 | 4.94 | 11.82 | 407.10 | 412.90 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 200 | 7.39 | 51.51 | 78.27 | 161.97 | 274.60 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 200 | 2.08 | 8.21 | 24.77 | 76.82 | 82.45 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 200 | 1.86 | 8.86 | 12.99 | 59.73 | 63.41 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 200 | 1.60 | 7.42 | 14.28 | 36.01 | 40.53 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 200 | 1.87 | 7.97 | 10.95 | 60.52 | 65.25 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 200 | 17.07 | 153.14 | 228.85 | 110.16 | 168.50 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 200 | 1.72 | 5.22 | 22.82 | 330.91 | 336.00 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 200 | 2–2 | 2–2 |
| `lms-staging_books-command` | 200 | 2–2 | 2–2 |
| `lms-staging_books-query` | 200 | 2–2 | 2–2 |
| `lms-staging_gateway` | 200 | 2–2 | 2–2 |
| `lms-staging_lendings` | 200 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 200 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 200 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 200 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 200 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 200 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 200 | 1–1 | 1–1 |
| `lms-staging_readers` | 200 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 211 | 211 | 100.00 | 10.87 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 211 | 211 | 100.00 | 10.99 | 32.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 211 | 211 | 100.00 | 10.59 | 31.50 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 211 | 211 | 100.00 | 10.03 | 32.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 211 | 211 | 100.00 | 9.61 | 31.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 211 | 211 | 100.00 | 8.68 | 23.50 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 211 | 211 | 100.00 | 10.91 | 32.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 211 | 211 | 100.00 | 8.52 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 211 | 211 | 100.00 | 9.31 | 31.00 |
