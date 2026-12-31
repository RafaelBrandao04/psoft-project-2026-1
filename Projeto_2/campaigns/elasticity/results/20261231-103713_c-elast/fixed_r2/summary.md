# Resumo de Execução — `20261231-111932_elasticity-fixed_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-fixed` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T11:19:32Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 37141 | 88.41 | 8.85 | 10873.84 | 30156.12 | 34416.15 | 1.010 | 98.990 | 98.99 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=36766`, `4xx=0`, `5xx=375`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 98.990 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 58 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 421 | 334 | 79.335 | 17 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 199 | 56.15 | 102.94 | 108.09 | 588.79 | 603.70 |
| `lms-staging_authnusers.2.j0zo15ececcdly0spotm5ct6n` | 109 | 76.98 | 102.89 | 105.88 | 564.23 | 638.50 |
| `lms-staging_authnusers.2.jr5fp7mwvrpvj2694lenezesm` | 87 | 41.14 | 101.52 | 103.93 | 396.75 | 448.20 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 199 | 3.10 | 7.15 | 48.49 | 411.09 | 413.40 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 199 | 4.02 | 12.24 | 66.71 | 403.02 | 421.90 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 199 | 12.29 | 27.68 | 60.40 | 370.54 | 375.70 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 199 | 12.42 | 29.95 | 72.73 | 353.02 | 357.90 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 199 | 10.47 | 26.45 | 60.89 | 90.43 | 117.90 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 199 | 9.92 | 25.19 | 35.42 | 87.94 | 121.50 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 199 | 2.57 | 7.21 | 23.55 | 380.72 | 388.30 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 199 | 2.69 | 8.17 | 23.45 | 369.24 | 373.80 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 199 | 12.30 | 59.03 | 101.03 | 161.19 | 275.00 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 199 | 2.84 | 12.19 | 20.54 | 79.78 | 85.83 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 199 | 2.63 | 12.07 | 17.76 | 54.75 | 59.52 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 199 | 1.91 | 9.57 | 14.19 | 35.57 | 41.19 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 199 | 2.73 | 11.16 | 15.81 | 59.45 | 64.49 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 199 | 18.44 | 143.32 | 244.89 | 118.23 | 173.10 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 199 | 2.25 | 6.31 | 44.44 | 341.73 | 345.90 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 199 | 1–2 | 2–2 |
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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 211 | 118 | 55.92 | 727.95 | 2031.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 212 | 211 | 99.53 | 70.49 | 172.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 212 | 212 | 100.00 | 14.32 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 212 | 212 | 100.00 | 10.95 | 31.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 212 | 212 | 100.00 | 13.09 | 31.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 212 | 212 | 100.00 | 12.69 | 32.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 212 | 212 | 100.00 | 11.42 | 32.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 212 | 212 | 100.00 | 9.74 | 31.45 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 212 | 212 | 100.00 | 9.85 | 31.00 |
