# Resumo de Execução — `20261231-111101_elasticity-elastic_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-elastic` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T11:11:01Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 36715 | 87.40 | 43.48 | 17058.18 | 33452.41 | 38492.31 | 2.634 | 97.366 | 97.37 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=35748`, `4xx=0`, `5xx=967`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 97.366 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 483 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 421 | 286 | 67.933 | 65 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T11:13:22.467Z` | `scale_up_started` | lms-staging_authnusers 2/2->4 |
| `2026-12-31T11:16:07.621Z` | `scale_up_ready` | lms-staging_authnusers 4/4 em 165s |
| `2026-12-31T11:18:17.150Z` | `scale_down_started` | lms-staging_authnusers 4/4->2 |
| `2026-12-31T11:18:31.605Z` | `scale_down_ready` | lms-staging_authnusers 2/2 em 14s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 184 | 48.95 | 103.02 | 110.23 | 489.02 | 601.90 |
| `lms-staging_authnusers.2.j0zo15ececcdly0spotm5ct6n` | 184 | 49.39 | 104.41 | 108.50 | 440.83 | 486.80 |
| `lms-staging_authnusers.3.8nzfo3lc71pat9ccn62vwho2n` | 126 | 39.44 | 99.01 | 105.15 | 328.36 | 405.60 |
| `lms-staging_authnusers.4.o6muotv961kjzt8d4dfdy1yfg` | 126 | 37.79 | 98.64 | 104.88 | 342.95 | 448.00 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 184 | 5.18 | 14.80 | 71.92 | 421.28 | 438.00 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 184 | 5.10 | 19.03 | 42.86 | 411.40 | 429.90 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 184 | 16.72 | 47.49 | 74.05 | 378.82 | 391.70 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 184 | 16.66 | 46.22 | 65.28 | 360.60 | 375.70 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 184 | 17.10 | 56.24 | 88.16 | 87.79 | 126.70 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 184 | 16.67 | 56.43 | 77.85 | 95.97 | 125.30 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 184 | 4.08 | 12.44 | 63.13 | 388.93 | 410.80 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 184 | 3.85 | 13.83 | 41.17 | 379.14 | 397.30 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 184 | 16.72 | 66.84 | 88.96 | 135.53 | 253.90 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 184 | 3.46 | 15.01 | 33.31 | 80.68 | 89.08 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 184 | 3.15 | 15.17 | 28.44 | 55.05 | 60.05 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 184 | 2.62 | 14.66 | 25.73 | 35.86 | 41.36 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 184 | 3.86 | 15.63 | 30.72 | 76.96 | 98.09 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 184 | 20.62 | 144.14 | 211.00 | 128.76 | 193.60 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 184 | 3.12 | 10.49 | 39.98 | 357.39 | 380.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 184 | 2–4 | 2–4 |
| `lms-staging_books-command` | 184 | 2–2 | 2–2 |
| `lms-staging_books-query` | 184 | 2–2 | 2–2 |
| `lms-staging_gateway` | 184 | 2–2 | 2–2 |
| `lms-staging_lendings` | 184 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 184 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 184 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 184 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 184 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 184 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 184 | 1–1 | 1–1 |
| `lms-staging_readers` | 184 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 212 | 207 | 97.64 | 243.75 | 1426.10 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 212 | 209 | 98.58 | 240.83 | 1302.15 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 212 | 212 | 100.00 | 20.83 | 62.45 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 212 | 212 | 100.00 | 19.49 | 63.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 212 | 212 | 100.00 | 37.25 | 147.75 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 212 | 212 | 100.00 | 36.03 | 172.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 212 | 212 | 100.00 | 20.65 | 69.20 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 212 | 212 | 100.00 | 20.19 | 47.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 212 | 212 | 100.00 | 21.98 | 69.75 |
