# Resumo de Execução — `20261230-154410_elasticity-hold_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-hold` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T15:44:10Z` |
| Commit / Branch | `11f92d149a9e` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 15598 | 37.13 | 6.38 | 101.77 | 170.61 | 1772.29 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.w8jfbaxvk28euxwsdvdknc7gb` | 199 | 16.16 | 35.14 | 91.26 | 415.97 | 417.10 |
| `lms-staging_authnusers.2.xoiyhvb9pxzopmcyrb92zg3yd` | 199 | 17.76 | 40.72 | 87.03 | 389.13 | 396.20 |
| `lms-staging_books-command.1.nwv4h11juoy65qy9chccwazrh` | 199 | 2.51 | 6.29 | 29.64 | 401.61 | 404.40 |
| `lms-staging_books-command.2.mr6t2b6siwobz6c1yt8myv4z1` | 199 | 3.33 | 7.94 | 76.51 | 444.46 | 448.10 |
| `lms-staging_books-query.1.qq9f225g6rd58kezl9t4dw80k` | 199 | 5.49 | 12.60 | 21.29 | 387.83 | 392.00 |
| `lms-staging_books-query.2.u6noo140y2a031d9wvob11o93` | 199 | 5.43 | 11.43 | 30.88 | 374.11 | 378.60 |
| `lms-staging_gateway.1.y5imqxoyu9wod80crow5v84gb` | 199 | 6.00 | 15.91 | 53.95 | 75.13 | 85.20 |
| `lms-staging_gateway.2.1g3wl2wvr7tbka304wf266n4z` | 199 | 5.84 | 15.77 | 33.02 | 76.66 | 87.01 |
| `lms-staging_lendings.1.jsnxhg85deph98e5duxl550r2` | 199 | 2.23 | 5.97 | 20.17 | 396.07 | 402.10 |
| `lms-staging_lendings.2.krzuyoln8aqndp6doo55r8u6l` | 199 | 2.78 | 7.63 | 29.12 | 360.98 | 367.20 |
| `lms-staging_mongo-books.1.1w2nuivn3yb4sbzyz2wfza9fu` | 199 | 7.55 | 44.49 | 117.31 | 156.09 | 268.20 |
| `lms-staging_postgres-books.1.dpegx3hf8x427v29jat6vat0c` | 199 | 1.93 | 8.56 | 14.02 | 64.70 | 69.30 |
| `lms-staging_postgres-lendings.1.eqfhhar680mm4hdn2m0pkl57k` | 199 | 1.89 | 8.92 | 11.78 | 67.18 | 71.88 |
| `lms-staging_postgres-readers.1.rq7qvyjg89iiigutplvf13oce` | 199 | 1.65 | 8.56 | 11.87 | 34.42 | 38.66 |
| `lms-staging_postgres-users.1.yv670hn9zkrjqters2l3bvler` | 199 | 1.95 | 9.13 | 13.44 | 74.99 | 78.73 |
| `lms-staging_rabbitmq.1.sb1n1206nfamksfxu6v6tlt6j` | 199 | 15.42 | 153.44 | 270.52 | 101.47 | 161.50 |
| `lms-staging_readers.1.wkbzkv89w2lsd3zxyjoi6shcu` | 199 | 1.79 | 5.56 | 14.36 | 348.42 | 349.60 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 212 | 212 | 100.00 | 10.40 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 212 | 212 | 100.00 | 11.71 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 212 | 212 | 100.00 | 12.33 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 212 | 212 | 100.00 | 12.40 | 22.75 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 212 | 212 | 100.00 | 8.94 | 31.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 212 | 212 | 100.00 | 10.53 | 22.75 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 212 | 212 | 100.00 | 10.87 | 31.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 212 | 212 | 100.00 | 12.80 | 32.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 212 | 212 | 100.00 | 10.46 | 31.00 |
