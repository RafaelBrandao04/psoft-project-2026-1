# Resumo de Execução — `20261230-153541_elasticity-hold_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-hold` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T15:35:41Z` |
| Commit / Branch | `11f92d149a9e` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 15599 | 37.13 | 4.89 | 75.02 | 94.91 | 473.70 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.w8jfbaxvk28euxwsdvdknc7gb` | 203 | 12.53 | 25.85 | 47.34 | 416.27 | 417.30 |
| `lms-staging_authnusers.2.xoiyhvb9pxzopmcyrb92zg3yd` | 203 | 13.46 | 25.23 | 87.11 | 388.16 | 392.30 |
| `lms-staging_books-command.1.nwv4h11juoy65qy9chccwazrh` | 203 | 2.09 | 4.00 | 75.87 | 400.85 | 406.70 |
| `lms-staging_books-command.2.mr6t2b6siwobz6c1yt8myv4z1` | 203 | 2.32 | 5.01 | 25.57 | 443.05 | 448.50 |
| `lms-staging_books-query.1.qq9f225g6rd58kezl9t4dw80k` | 203 | 4.60 | 8.36 | 23.84 | 387.28 | 392.00 |
| `lms-staging_books-query.2.u6noo140y2a031d9wvob11o93` | 203 | 4.47 | 9.24 | 16.49 | 373.48 | 378.30 |
| `lms-staging_gateway.1.y5imqxoyu9wod80crow5v84gb` | 203 | 4.57 | 11.56 | 20.89 | 74.89 | 84.65 |
| `lms-staging_gateway.2.1g3wl2wvr7tbka304wf266n4z` | 203 | 4.73 | 11.95 | 18.65 | 76.44 | 88.10 |
| `lms-staging_lendings.1.jsnxhg85deph98e5duxl550r2` | 203 | 2.36 | 5.29 | 37.89 | 393.90 | 395.60 |
| `lms-staging_lendings.2.krzuyoln8aqndp6doo55r8u6l` | 203 | 2.63 | 8.29 | 30.69 | 356.75 | 363.20 |
| `lms-staging_mongo-books.1.1w2nuivn3yb4sbzyz2wfza9fu` | 203 | 6.34 | 43.59 | 65.95 | 150.86 | 260.80 |
| `lms-staging_postgres-books.1.dpegx3hf8x427v29jat6vat0c` | 203 | 1.60 | 5.97 | 15.88 | 63.83 | 69.32 |
| `lms-staging_postgres-lendings.1.eqfhhar680mm4hdn2m0pkl57k` | 203 | 1.41 | 6.00 | 11.88 | 67.10 | 74.44 |
| `lms-staging_postgres-readers.1.rq7qvyjg89iiigutplvf13oce` | 203 | 1.21 | 5.29 | 12.29 | 34.40 | 39.61 |
| `lms-staging_postgres-users.1.yv670hn9zkrjqters2l3bvler` | 203 | 1.53 | 6.14 | 9.61 | 74.32 | 78.82 |
| `lms-staging_rabbitmq.1.sb1n1206nfamksfxu6v6tlt6j` | 203 | 12.38 | 150.62 | 199.29 | 100.99 | 158.00 |
| `lms-staging_readers.1.wkbzkv89w2lsd3zxyjoi6shcu` | 203 | 1.41 | 3.66 | 29.88 | 348.04 | 353.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 203 | 2–2 | 2–2 |
| `lms-staging_books-command` | 203 | 2–2 | 2–2 |
| `lms-staging_books-query` | 203 | 2–2 | 2–2 |
| `lms-staging_gateway` | 203 | 2–2 | 2–2 |
| `lms-staging_lendings` | 203 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 203 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 203 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 203 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 203 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 203 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 203 | 1–1 | 1–1 |
| `lms-staging_readers` | 203 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 211 | 211 | 100.00 | 7.82 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 211 | 211 | 100.00 | 7.19 | 23.50 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 211 | 211 | 100.00 | 8.65 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 211 | 211 | 100.00 | 7.51 | 16.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 211 | 211 | 100.00 | 6.93 | 16.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 211 | 211 | 100.00 | 7.73 | 31.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 211 | 211 | 100.00 | 9.48 | 31.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 211 | 211 | 100.00 | 9.29 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 211 | 211 | 100.00 | 9.21 | 31.00 |
