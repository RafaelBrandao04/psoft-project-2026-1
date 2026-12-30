# Resumo de Execução — `20261230-160131_elasticity-fixed_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-fixed` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T16:01:31Z` |
| Commit / Branch | `11f92d149a9e` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 37198 | 88.54 | 9.19 | 5756.77 | 16211.61 | 31762.03 | 0.048 | 100.000 | 99.95 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=37180`, `4xx=18`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.952 % (`4xx inesperados=18`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 1 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 420 | 420 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.w8jfbaxvk28euxwsdvdknc7gb` | 199 | 52.19 | 104.84 | 108.90 | 545.22 | 568.80 |
| `lms-staging_authnusers.2.xoiyhvb9pxzopmcyrb92zg3yd` | 199 | 52.72 | 105.06 | 108.59 | 432.51 | 442.10 |
| `lms-staging_books-command.1.nwv4h11juoy65qy9chccwazrh` | 199 | 3.04 | 7.13 | 34.58 | 384.46 | 390.60 |
| `lms-staging_books-command.2.mr6t2b6siwobz6c1yt8myv4z1` | 199 | 4.73 | 10.36 | 103.78 | 431.38 | 449.90 |
| `lms-staging_books-query.1.qq9f225g6rd58kezl9t4dw80k` | 199 | 13.01 | 28.74 | 68.20 | 375.80 | 382.20 |
| `lms-staging_books-query.2.u6noo140y2a031d9wvob11o93` | 199 | 13.42 | 30.82 | 68.70 | 361.73 | 367.60 |
| `lms-staging_gateway.1.y5imqxoyu9wod80crow5v84gb` | 199 | 10.32 | 25.07 | 29.72 | 95.64 | 116.10 |
| `lms-staging_gateway.2.1g3wl2wvr7tbka304wf266n4z` | 199 | 10.52 | 25.36 | 31.88 | 86.91 | 119.30 |
| `lms-staging_lendings.1.jsnxhg85deph98e5duxl550r2` | 199 | 3.91 | 7.01 | 101.49 | 386.00 | 390.40 |
| `lms-staging_lendings.2.krzuyoln8aqndp6doo55r8u6l` | 199 | 4.43 | 10.01 | 100.89 | 351.59 | 357.30 |
| `lms-staging_mongo-books.1.1w2nuivn3yb4sbzyz2wfza9fu` | 199 | 12.77 | 55.29 | 102.58 | 145.35 | 256.20 |
| `lms-staging_postgres-books.1.dpegx3hf8x427v29jat6vat0c` | 199 | 2.87 | 10.70 | 27.67 | 64.24 | 69.05 |
| `lms-staging_postgres-lendings.1.eqfhhar680mm4hdn2m0pkl57k` | 199 | 2.47 | 9.52 | 13.83 | 68.85 | 72.84 |
| `lms-staging_postgres-readers.1.rq7qvyjg89iiigutplvf13oce` | 199 | 1.98 | 10.21 | 12.42 | 33.24 | 37.96 |
| `lms-staging_postgres-users.1.yv670hn9zkrjqters2l3bvler` | 199 | 2.77 | 10.67 | 13.46 | 73.84 | 77.25 |
| `lms-staging_rabbitmq.1.sb1n1206nfamksfxu6v6tlt6j` | 199 | 18.67 | 151.78 | 273.59 | 95.16 | 152.10 |
| `lms-staging_readers.1.wkbzkv89w2lsd3zxyjoi6shcu` | 199 | 2.22 | 6.22 | 42.69 | 347.45 | 352.60 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 212 | 212 | 100.00 | 44.77 | 156.45 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 212 | 212 | 100.00 | 37.10 | 116.20 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 212 | 212 | 100.00 | 16.56 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 212 | 212 | 100.00 | 13.46 | 32.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 212 | 212 | 100.00 | 14.70 | 32.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 212 | 212 | 100.00 | 12.92 | 32.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 212 | 212 | 100.00 | 15.24 | 31.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 212 | 212 | 100.00 | 15.44 | 32.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 212 | 212 | 100.00 | 11.72 | 31.00 |
