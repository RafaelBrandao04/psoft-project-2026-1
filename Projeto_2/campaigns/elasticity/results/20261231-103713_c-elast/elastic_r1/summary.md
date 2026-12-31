# Resumo de Execução — `20261231-104547_elasticity-elastic_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-elastic` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T10:45:47Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 37196 | 88.55 | 7.06 | 171.35 | 2977.94 | 8526.87 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=37196`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 3 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 420 | 420 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T10:48:29.578Z` | `scale_up_started` | lms-staging_authnusers 2/2->4 |
| `2026-12-31T10:49:39.552Z` | `scale_up_ready` | lms-staging_authnusers 4/4 em 70s |
| `2026-12-31T10:51:46.798Z` | `scale_down_started` | lms-staging_authnusers 4/4->2 |
| `2026-12-31T10:51:59.019Z` | `scale_down_ready` | lms-staging_authnusers 2/2 em 12s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.yjk9vmclwqm6ef1wlwnghum2o` | 200 | 34.37 | 100.40 | 107.41 | 363.31 | 394.50 |
| `lms-staging_authnusers.2.j0zo15ececcdly0spotm5ct6n` | 200 | 34.23 | 100.88 | 107.49 | 417.70 | 443.60 |
| `lms-staging_authnusers.3.a4yoozgpkgqx8thyafc2s78qs` | 95 | 43.11 | 100.77 | 104.09 | 364.24 | 428.80 |
| `lms-staging_authnusers.4.qjvgr12t9xuz607t2wzrtu22s` | 95 | 43.70 | 101.37 | 103.74 | 333.79 | 373.90 |
| `lms-staging_books-command.1.cuxx2jjydey48r7f4dih4u7k1` | 200 | 4.44 | 12.71 | 49.33 | 442.57 | 472.20 |
| `lms-staging_books-command.2.25gzhtq1n9a2pntz7x19vvrfp` | 200 | 4.51 | 14.37 | 56.43 | 433.98 | 453.90 |
| `lms-staging_books-query.1.37hvmjq1m9yl1m3gp9pgjdjvk` | 200 | 12.47 | 36.01 | 53.75 | 360.12 | 364.10 |
| `lms-staging_books-query.2.t5lw3b1qa10xuclbjwici2y6w` | 200 | 12.49 | 35.15 | 62.86 | 367.00 | 376.90 |
| `lms-staging_gateway.1.8fc3pfye68qz3yubid87slub7` | 200 | 8.54 | 22.59 | 34.77 | 70.07 | 99.55 |
| `lms-staging_gateway.2.gtt9wc3mrkpot868qw43zmtwo` | 200 | 8.68 | 20.25 | 48.76 | 97.98 | 109.00 |
| `lms-staging_lendings.1.1wiwsl3j2jr9l08hs2p3kq938` | 200 | 3.31 | 9.76 | 41.44 | 414.64 | 449.00 |
| `lms-staging_lendings.2.avj1lbl2fikew9tfm35bw0s71` | 200 | 3.90 | 13.00 | 73.53 | 394.89 | 433.00 |
| `lms-staging_mongo-books.1.28q17xlouz466pszkfqltq9zk` | 200 | 11.05 | 47.27 | 94.89 | 123.36 | 233.10 |
| `lms-staging_postgres-books.1.vt30dzs8svpoc7xsgd5lzeogk` | 200 | 1.97 | 8.62 | 15.46 | 84.56 | 92.95 |
| `lms-staging_postgres-lendings.1.y1gc8uwsd16b9zzy7ifo8qkoe` | 200 | 1.82 | 7.34 | 18.70 | 60.29 | 67.67 |
| `lms-staging_postgres-readers.1.mmqcqmjt65is8m5u2f6cgfm38` | 200 | 1.55 | 7.07 | 17.79 | 43.25 | 50.33 |
| `lms-staging_postgres-users.1.81xifebox8p91msq0g3da8yio` | 200 | 2.35 | 7.63 | 16.65 | 77.59 | 99.79 |
| `lms-staging_rabbitmq.1.ujstlgzner6hiu428y3zg9t1u` | 200 | 13.37 | 111.59 | 180.31 | 142.96 | 212.70 |
| `lms-staging_readers.1.7aobyd5hd56bn1q1d6bw9muq0` | 200 | 2.52 | 8.49 | 35.07 | 380.40 | 401.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 200 | 2–4 | 2–4 |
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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 211 | 211 | 100.00 | 21.12 | 94.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 211 | 211 | 100.00 | 20.03 | 70.50 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 211 | 211 | 100.00 | 13.05 | 31.50 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 211 | 211 | 100.00 | 11.20 | 32.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 211 | 211 | 100.00 | 10.02 | 32.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 211 | 211 | 100.00 | 9.69 | 31.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 211 | 211 | 100.00 | 11.16 | 31.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 211 | 211 | 100.00 | 12.07 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 211 | 211 | 100.00 | 10.42 | 31.00 |
