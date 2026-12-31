# Resumo de Execução — `20261231-112759_elasticity-fixed_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-fixed` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T11:27:59Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 37121 | 88.36 | 8.98 | 13545.42 | 32692.65 | 36051.28 | 0.598 | 99.402 | 99.40 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=36899`, `4xx=0`, `5xx=222`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.402 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 77 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 421 | 315 | 74.822 | 22 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 199 | 54.17 | 104.52 | 107.78 | 589.41 | 601.70 |
| `lms-staging_authnusers.2.jr5fp7mwvrpvj2694lenezesm` | 199 | 56.27 | 105.10 | 107.87 | 501.75 | 537.50 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 199 | 3.76 | 10.94 | 73.96 | 413.65 | 419.60 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 199 | 3.46 | 10.03 | 76.88 | 404.74 | 409.80 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 199 | 12.53 | 29.08 | 56.58 | 372.44 | 380.20 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 199 | 13.75 | 39.54 | 62.38 | 357.38 | 362.30 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 199 | 10.18 | 26.36 | 48.84 | 94.00 | 121.80 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 199 | 10.23 | 26.98 | 47.18 | 90.67 | 114.30 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 199 | 3.34 | 7.53 | 69.04 | 389.12 | 391.50 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 199 | 2.63 | 8.27 | 37.83 | 370.90 | 375.90 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 199 | 12.39 | 55.80 | 105.90 | 167.34 | 278.10 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 199 | 2.67 | 11.01 | 38.43 | 81.04 | 106.00 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 199 | 2.60 | 12.19 | 18.55 | 54.83 | 59.79 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 199 | 2.06 | 10.69 | 14.61 | 35.71 | 41.50 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 199 | 2.72 | 11.60 | 19.64 | 64.81 | 69.95 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 199 | 18.34 | 171.98 | 256.28 | 121.99 | 180.40 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 199 | 2.44 | 8.43 | 40.96 | 343.97 | 349.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 199 | 2–2 | 2–2 |
| `lms-staging_books-command` | 199 | 2–2 | 2–2 |
| `lms-staging_books-query` | 199 | 2–2 | 2–2 |
| `lms-staging_gateway` | 199 | 2–2 | 2–2 |
| `lms-staging_lendings` | 199 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 199 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 199 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 199 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 199 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 199 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 199 | 1–1 | 1–1 |
| `lms-staging_readers` | 199 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 212 | 189 | 89.15 | 380.82 | 2015.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 212 | 212 | 100.00 | 43.50 | 141.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 212 | 212 | 100.00 | 11.21 | 32.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 212 | 212 | 100.00 | 9.45 | 31.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 212 | 212 | 100.00 | 10.85 | 31.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 212 | 212 | 100.00 | 11.30 | 32.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 212 | 212 | 100.00 | 11.12 | 31.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 212 | 212 | 100.00 | 10.96 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 212 | 212 | 100.00 | 11.13 | 31.00 |
