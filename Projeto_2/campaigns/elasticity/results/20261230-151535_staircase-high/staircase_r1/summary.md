# Resumo de Execução — `20261230-151542_elasticity-staircase_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-staircase` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T15:15:42Z` |
| Commit / Branch | `11f92d149a9e` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 20396 | 165.43 | 6.13 | 116.14 | 2062.41 | 5137.54 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=20396`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 2 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 125 | 125 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.w8jfbaxvk28euxwsdvdknc7gb` | 59 | 70.24 | 101.25 | 105.82 | 415.23 | 427.90 |
| `lms-staging_authnusers.2.xoiyhvb9pxzopmcyrb92zg3yd` | 59 | 72.91 | 100.90 | 105.38 | 403.40 | 414.50 |
| `lms-staging_books-command.1.nwv4h11juoy65qy9chccwazrh` | 59 | 4.50 | 10.50 | 12.88 | 428.76 | 431.10 |
| `lms-staging_books-command.2.mr6t2b6siwobz6c1yt8myv4z1` | 59 | 8.27 | 18.70 | 38.21 | 472.45 | 476.30 |
| `lms-staging_books-query.1.qq9f225g6rd58kezl9t4dw80k` | 59 | 29.32 | 61.51 | 89.16 | 342.63 | 346.70 |
| `lms-staging_books-query.2.u6noo140y2a031d9wvob11o93` | 59 | 26.30 | 51.90 | 57.26 | 329.39 | 331.50 |
| `lms-staging_gateway.1.y5imqxoyu9wod80crow5v84gb` | 59 | 12.94 | 22.24 | 27.54 | 74.31 | 89.77 |
| `lms-staging_gateway.2.1g3wl2wvr7tbka304wf266n4z` | 59 | 13.29 | 21.68 | 25.68 | 108.72 | 115.80 |
| `lms-staging_lendings.1.jsnxhg85deph98e5duxl550r2` | 59 | 5.62 | 11.15 | 24.39 | 427.73 | 431.30 |
| `lms-staging_lendings.2.krzuyoln8aqndp6doo55r8u6l` | 59 | 5.05 | 10.49 | 14.70 | 406.14 | 410.30 |
| `lms-staging_mongo-books.1.1w2nuivn3yb4sbzyz2wfza9fu` | 59 | 15.55 | 55.27 | 73.72 | 174.99 | 276.10 |
| `lms-staging_postgres-books.1.dpegx3hf8x427v29jat6vat0c` | 59 | 2.46 | 8.90 | 9.69 | 64.63 | 68.18 |
| `lms-staging_postgres-lendings.1.eqfhhar680mm4hdn2m0pkl57k` | 59 | 2.24 | 9.20 | 10.04 | 68.78 | 70.84 |
| `lms-staging_postgres-readers.1.rq7qvyjg89iiigutplvf13oce` | 59 | 2.03 | 9.51 | 12.08 | 39.25 | 41.73 |
| `lms-staging_postgres-users.1.yv670hn9zkrjqters2l3bvler` | 59 | 2.89 | 9.21 | 12.31 | 76.32 | 82.80 |
| `lms-staging_rabbitmq.1.sb1n1206nfamksfxu6v6tlt6j` | 59 | 14.72 | 118.69 | 199.53 | 139.28 | 192.50 |
| `lms-staging_readers.1.wkbzkv89w2lsd3zxyjoi6shcu` | 59 | 1.49 | 4.41 | 4.79 | 359.36 | 364.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 59 | 2–2 | 2–2 |
| `lms-staging_books-command` | 59 | 2–2 | 2–2 |
| `lms-staging_books-query` | 59 | 2–2 | 2–2 |
| `lms-staging_gateway` | 59 | 2–2 | 2–2 |
| `lms-staging_lendings` | 59 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 59 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 59 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 59 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 59 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 59 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 59 | 1–1 | 1–1 |
| `lms-staging_readers` | 59 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 63 | 63 | 100.00 | 25.79 | 62.90 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 63 | 63 | 100.00 | 18.56 | 47.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 63 | 63 | 100.00 | 21.60 | 59.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 63 | 63 | 100.00 | 12.33 | 16.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 63 | 63 | 100.00 | 10.35 | 16.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 63 | 63 | 100.00 | 12.94 | 59.90 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 63 | 63 | 100.00 | 14.33 | 32.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 63 | 63 | 100.00 | 12.57 | 16.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 63 | 63 | 100.00 | 14.51 | 31.00 |
