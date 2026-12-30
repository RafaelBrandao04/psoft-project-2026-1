# Resumo de Execução — `20261230-151150_elasticity-staircase_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-staircase` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T15:11:50Z` |
| Commit / Branch | `11f92d149a9e` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 14998 | 99.90 | 6.42 | 86.14 | 152.44 | 550.17 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=14998`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 151 | 151 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.w8jfbaxvk28euxwsdvdknc7gb` | 72 | 35.33 | 62.60 | 101.04 | 398.29 | 413.70 |
| `lms-staging_authnusers.2.xoiyhvb9pxzopmcyrb92zg3yd` | 72 | 41.24 | 69.19 | 91.57 | 389.59 | 409.00 |
| `lms-staging_books-command.1.nwv4h11juoy65qy9chccwazrh` | 72 | 5.59 | 15.68 | 28.26 | 431.37 | 436.30 |
| `lms-staging_books-command.2.mr6t2b6siwobz6c1yt8myv4z1` | 72 | 7.12 | 16.61 | 40.66 | 468.44 | 471.70 |
| `lms-staging_books-query.1.qq9f225g6rd58kezl9t4dw80k` | 72 | 31.65 | 59.55 | 86.59 | 333.41 | 343.70 |
| `lms-staging_books-query.2.u6noo140y2a031d9wvob11o93` | 72 | 32.37 | 67.62 | 79.72 | 331.49 | 343.50 |
| `lms-staging_gateway.1.y5imqxoyu9wod80crow5v84gb` | 72 | 8.77 | 16.75 | 22.99 | 66.94 | 74.94 |
| `lms-staging_gateway.2.1g3wl2wvr7tbka304wf266n4z` | 72 | 8.57 | 16.10 | 19.98 | 105.11 | 119.20 |
| `lms-staging_lendings.1.jsnxhg85deph98e5duxl550r2` | 72 | 4.70 | 11.75 | 17.83 | 429.37 | 431.50 |
| `lms-staging_lendings.2.krzuyoln8aqndp6doo55r8u6l` | 72 | 4.88 | 8.49 | 39.74 | 409.72 | 415.10 |
| `lms-staging_mongo-books.1.1w2nuivn3yb4sbzyz2wfza9fu` | 72 | 11.59 | 53.68 | 94.71 | 180.75 | 287.30 |
| `lms-staging_postgres-books.1.dpegx3hf8x427v29jat6vat0c` | 72 | 1.88 | 6.61 | 15.39 | 60.82 | 67.24 |
| `lms-staging_postgres-lendings.1.eqfhhar680mm4hdn2m0pkl57k` | 72 | 1.79 | 6.62 | 8.19 | 68.53 | 72.34 |
| `lms-staging_postgres-readers.1.rq7qvyjg89iiigutplvf13oce` | 72 | 1.41 | 5.95 | 7.90 | 39.16 | 40.72 |
| `lms-staging_postgres-users.1.yv670hn9zkrjqters2l3bvler` | 72 | 1.94 | 6.85 | 11.90 | 73.74 | 77.93 |
| `lms-staging_rabbitmq.1.sb1n1206nfamksfxu6v6tlt6j` | 72 | 13.99 | 129.76 | 174.53 | 141.36 | 199.90 |
| `lms-staging_readers.1.wkbzkv89w2lsd3zxyjoi6shcu` | 72 | 1.64 | 4.98 | 8.50 | 375.37 | 379.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 72 | 2–2 | 2–2 |
| `lms-staging_books-command` | 72 | 2–2 | 2–2 |
| `lms-staging_books-query` | 72 | 2–2 | 2–2 |
| `lms-staging_gateway` | 72 | 2–2 | 2–2 |
| `lms-staging_lendings` | 72 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 72 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 72 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 72 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 72 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 72 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 72 | 1–1 | 1–1 |
| `lms-staging_readers` | 72 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 76 | 76 | 100.00 | 11.30 | 32.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 76 | 76 | 100.00 | 7.89 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 76 | 76 | 100.00 | 12.50 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 76 | 76 | 100.00 | 12.08 | 32.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 76 | 76 | 100.00 | 12.46 | 32.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 76 | 76 | 100.00 | 13.91 | 32.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 76 | 76 | 100.00 | 12.50 | 32.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 76 | 76 | 100.00 | 11.25 | 32.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 76 | 76 | 100.00 | 8.49 | 19.75 |
