# Resumo de Execução — `20261231-103338_elasticity-staircase_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-staircase` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T10:33:38Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 20398 | 167.41 | 9.16 | 185.54 | 924.21 | 3026.42 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=20398`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 122 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 58 | 82.75 | 102.22 | 103.03 | 377.55 | 385.10 |
| `lms-staging_authnusers.2.j0zo15ececcdly0spotm5ct6n` | 58 | 79.24 | 100.56 | 102.72 | 436.83 | 446.50 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 58 | 9.87 | 16.89 | 28.48 | 462.49 | 471.70 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 58 | 10.68 | 19.79 | 35.03 | 448.41 | 454.20 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 58 | 54.44 | 99.35 | 104.11 | 374.28 | 382.00 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 58 | 52.97 | 98.10 | 101.99 | 374.20 | 384.50 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 58 | 13.93 | 23.60 | 28.41 | 54.02 | 67.56 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 58 | 13.99 | 23.94 | 27.31 | 79.01 | 89.10 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 58 | 6.15 | 14.73 | 35.33 | 444.28 | 447.40 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 58 | 6.64 | 16.44 | 30.72 | 427.28 | 432.20 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 58 | 18.80 | 67.46 | 96.72 | 119.80 | 223.60 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 58 | 2.76 | 10.46 | 11.86 | 92.86 | 96.88 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 58 | 2.43 | 9.72 | 10.69 | 67.36 | 68.76 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 58 | 1.83 | 8.01 | 15.50 | 46.46 | 47.71 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 58 | 2.97 | 9.57 | 11.68 | 65.83 | 70.21 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 58 | 13.70 | 92.80 | 165.34 | 152.16 | 205.40 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 58 | 4.41 | 10.36 | 33.60 | 406.08 | 411.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 58 | 2–2 | 2–2 |
| `lms-staging_books-command` | 58 | 2–2 | 2–2 |
| `lms-staging_books-query` | 58 | 2–2 | 2–2 |
| `lms-staging_gateway` | 58 | 2–2 | 2–2 |
| `lms-staging_lendings` | 58 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 58 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 58 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 58 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 58 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 58 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 58 | 1–1 | 1–1 |
| `lms-staging_readers` | 58 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 28.48 | 78.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 32.44 | 124.20 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 15.34 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 15.19 | 31.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 15.53 | 31.95 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 18.89 | 62.20 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 19.48 | 47.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 19.21 | 47.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 16.34 | 45.25 |
