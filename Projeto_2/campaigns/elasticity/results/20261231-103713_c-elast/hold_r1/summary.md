# Resumo de Execução — `20261231-105410_elasticity-hold_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-hold` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T10:54:10Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 15598 | 37.12 | 4.95 | 75.66 | 118.20 | 301.88 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 202 | 13.62 | 28.81 | 49.70 | 354.70 | 356.10 |
| `lms-staging_authnusers.2.j0zo15ececcdly0spotm5ct6n` | 202 | 13.70 | 28.88 | 49.91 | 407.03 | 412.80 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 202 | 1.96 | 4.29 | 25.17 | 428.62 | 434.40 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 202 | 2.16 | 5.55 | 24.68 | 422.93 | 425.30 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 202 | 4.53 | 8.35 | 24.94 | 376.15 | 391.10 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 202 | 4.37 | 7.81 | 10.57 | 371.95 | 373.00 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 202 | 4.64 | 11.05 | 27.80 | 64.99 | 80.28 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 202 | 4.52 | 10.65 | 16.36 | 92.91 | 104.20 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 202 | 2.51 | 7.38 | 50.72 | 397.35 | 402.90 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 202 | 2.18 | 6.55 | 27.00 | 391.24 | 397.90 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 202 | 6.24 | 45.08 | 67.14 | 132.02 | 245.80 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 202 | 1.60 | 6.62 | 14.06 | 80.27 | 84.84 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 202 | 1.55 | 6.35 | 10.65 | 56.11 | 62.77 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 202 | 1.32 | 6.66 | 11.06 | 40.65 | 47.39 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 202 | 1.56 | 6.10 | 10.97 | 56.23 | 62.92 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 202 | 12.69 | 157.70 | 260.32 | 133.68 | 164.20 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 202 | 2.33 | 5.28 | 72.12 | 372.62 | 377.70 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 211 | 211 | 100.00 | 9.08 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 211 | 211 | 100.00 | 9.33 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 211 | 211 | 100.00 | 10.15 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 211 | 211 | 100.00 | 9.40 | 31.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 211 | 211 | 100.00 | 7.98 | 31.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 211 | 211 | 100.00 | 9.54 | 32.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 211 | 211 | 100.00 | 9.99 | 31.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 211 | 211 | 100.00 | 9.29 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 211 | 211 | 100.00 | 9.02 | 31.00 |
