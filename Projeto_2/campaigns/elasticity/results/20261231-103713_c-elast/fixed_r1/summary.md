# Resumo de Execução — `20261231-103723_elasticity-fixed_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-fixed` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T10:37:23Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 37198 | 88.54 | 5.32 | 93.24 | 260.33 | 1655.87 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=37198`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 421 | 421 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 202 | 34.51 | 94.10 | 102.16 | 381.97 | 395.30 |
| `lms-staging_authnusers.2.j0zo15ececcdly0spotm5ct6n` | 202 | 35.45 | 93.36 | 103.96 | 441.72 | 453.50 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 202 | 4.27 | 11.11 | 36.60 | 467.55 | 471.50 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 202 | 4.27 | 11.32 | 30.16 | 454.73 | 460.60 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 202 | 11.50 | 32.21 | 55.46 | 369.30 | 375.70 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 202 | 12.35 | 37.92 | 50.63 | 371.11 | 379.60 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 202 | 7.53 | 17.74 | 32.33 | 55.74 | 67.29 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 202 | 7.69 | 18.01 | 26.27 | 92.40 | 113.10 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 202 | 3.87 | 12.01 | 53.76 | 444.32 | 449.20 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 202 | 3.38 | 9.25 | 28.55 | 427.85 | 439.60 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 202 | 9.82 | 48.69 | 96.52 | 116.51 | 232.40 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 202 | 1.85 | 8.24 | 12.27 | 93.43 | 105.10 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 202 | 1.80 | 7.35 | 13.44 | 66.57 | 72.00 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 202 | 1.37 | 6.88 | 10.53 | 46.54 | 51.88 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 202 | 2.05 | 8.15 | 12.28 | 69.65 | 75.70 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 202 | 12.60 | 143.04 | 174.70 | 153.98 | 209.90 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 202 | 2.65 | 7.19 | 28.98 | 401.62 | 409.30 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 202 | 2–2 | 2–2 |
| `lms-staging_books-command` | 202 | 2–2 | 2–2 |
| `lms-staging_books-query` | 202 | 2–2 | 2–2 |
| `lms-staging_gateway` | 202 | 2–2 | 2–2 |
| `lms-staging_lendings` | 202 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 202 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 202 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 202 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 202 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 202 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 202 | 1–1 | 1–1 |
| `lms-staging_readers` | 202 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 211 | 211 | 100.00 | 15.23 | 63.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 211 | 211 | 100.00 | 13.65 | 32.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 211 | 211 | 100.00 | 10.79 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 211 | 211 | 100.00 | 12.85 | 31.50 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 211 | 211 | 100.00 | 9.55 | 31.50 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 211 | 211 | 100.00 | 10.92 | 32.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 211 | 211 | 100.00 | 12.53 | 32.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 211 | 211 | 100.00 | 13.42 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 211 | 211 | 100.00 | 13.73 | 31.00 |
