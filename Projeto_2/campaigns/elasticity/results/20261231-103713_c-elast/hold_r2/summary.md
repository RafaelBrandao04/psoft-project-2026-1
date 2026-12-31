# Resumo de Execução — `20261231-110230_elasticity-hold_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-hold` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T11:02:30Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 15598 | 37.13 | 4.69 | 74.15 | 83.92 | 246.95 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=15598`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 421 | 421 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 204 | 12.18 | 22.96 | 52.71 | 357.14 | 358.70 |
| `lms-staging_authnusers.2.j0zo15ececcdly0spotm5ct6n` | 204 | 11.82 | 23.83 | 37.13 | 409.54 | 414.90 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 204 | 2.09 | 4.45 | 81.04 | 431.23 | 434.10 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 204 | 1.79 | 4.44 | 11.54 | 424.37 | 429.40 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 204 | 4.16 | 7.49 | 13.12 | 386.84 | 391.40 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 204 | 4.11 | 7.69 | 10.44 | 372.22 | 377.20 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 204 | 4.25 | 10.22 | 12.24 | 64.55 | 76.20 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 204 | 4.34 | 10.55 | 14.16 | 93.44 | 106.70 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 204 | 1.69 | 3.51 | 57.27 | 401.54 | 404.60 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 204 | 1.59 | 4.19 | 22.30 | 392.87 | 398.80 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 204 | 5.80 | 35.82 | 58.51 | 131.49 | 243.40 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 204 | 1.36 | 5.37 | 8.58 | 81.54 | 86.50 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 204 | 1.37 | 5.57 | 7.73 | 54.18 | 59.09 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 204 | 1.12 | 5.26 | 9.26 | 36.60 | 41.30 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 204 | 1.41 | 5.37 | 8.44 | 52.38 | 60.64 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 204 | 11.95 | 154.70 | 190.48 | 134.01 | 164.90 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 204 | 1.35 | 3.74 | 12.95 | 375.12 | 380.10 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 204 | 2–2 | 2–2 |
| `lms-staging_books-command` | 204 | 2–2 | 2–2 |
| `lms-staging_books-query` | 204 | 2–2 | 2–2 |
| `lms-staging_gateway` | 204 | 2–2 | 2–2 |
| `lms-staging_lendings` | 204 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 204 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 204 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 204 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 204 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 204 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 204 | 1–1 | 1–1 |
| `lms-staging_readers` | 204 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 211 | 211 | 100.00 | 8.55 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 211 | 211 | 100.00 | 6.18 | 16.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 211 | 211 | 100.00 | 8.44 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 211 | 211 | 100.00 | 6.99 | 16.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 211 | 211 | 100.00 | 6.77 | 23.50 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 211 | 211 | 100.00 | 7.63 | 31.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 211 | 211 | 100.00 | 10.72 | 31.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 211 | 211 | 100.00 | 9.06 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 211 | 211 | 100.00 | 8.79 | 31.00 |
