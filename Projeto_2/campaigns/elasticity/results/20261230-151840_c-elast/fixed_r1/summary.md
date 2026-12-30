# Resumo de Execução — `20261230-151848_elasticity-fixed_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-fixed` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T15:18:48Z` |
| Commit / Branch | `11f92d149a9e` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 37197 | 88.55 | 5.86 | 109.79 | 378.86 | 2113.35 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=37197`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 1 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 420 | 420 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.w8jfbaxvk28euxwsdvdknc7gb` | 202 | 35.39 | 84.48 | 103.90 | 418.06 | 426.80 |
| `lms-staging_authnusers.2.xoiyhvb9pxzopmcyrb92zg3yd` | 202 | 40.03 | 99.51 | 104.29 | 404.34 | 417.40 |
| `lms-staging_books-command.1.nwv4h11juoy65qy9chccwazrh` | 202 | 2.94 | 7.71 | 64.04 | 428.26 | 433.20 |
| `lms-staging_books-command.2.mr6t2b6siwobz6c1yt8myv4z1` | 202 | 5.48 | 14.28 | 56.27 | 478.57 | 487.10 |
| `lms-staging_books-query.1.qq9f225g6rd58kezl9t4dw80k` | 202 | 12.76 | 34.63 | 62.99 | 356.31 | 372.00 |
| `lms-staging_books-query.2.u6noo140y2a031d9wvob11o93` | 202 | 11.88 | 33.68 | 51.40 | 327.98 | 332.60 |
| `lms-staging_gateway.1.y5imqxoyu9wod80crow5v84gb` | 202 | 8.36 | 20.00 | 29.07 | 82.15 | 97.43 |
| `lms-staging_gateway.2.1g3wl2wvr7tbka304wf266n4z` | 202 | 8.18 | 20.01 | 28.09 | 101.65 | 115.00 |
| `lms-staging_lendings.1.jsnxhg85deph98e5duxl550r2` | 202 | 3.94 | 9.95 | 49.23 | 429.94 | 435.60 |
| `lms-staging_lendings.2.krzuyoln8aqndp6doo55r8u6l` | 202 | 4.21 | 11.49 | 47.59 | 406.74 | 417.40 |
| `lms-staging_mongo-books.1.1w2nuivn3yb4sbzyz2wfza9fu` | 202 | 10.23 | 47.80 | 103.55 | 164.45 | 275.50 |
| `lms-staging_postgres-books.1.dpegx3hf8x427v29jat6vat0c` | 202 | 1.94 | 8.00 | 22.93 | 65.81 | 72.76 |
| `lms-staging_postgres-lendings.1.eqfhhar680mm4hdn2m0pkl57k` | 202 | 1.77 | 7.70 | 14.77 | 71.12 | 76.47 |
| `lms-staging_postgres-readers.1.rq7qvyjg89iiigutplvf13oce` | 202 | 1.36 | 7.17 | 11.99 | 39.05 | 40.04 |
| `lms-staging_postgres-users.1.yv670hn9zkrjqters2l3bvler` | 202 | 2.16 | 8.10 | 25.15 | 81.23 | 85.19 |
| `lms-staging_rabbitmq.1.sb1n1206nfamksfxu6v6tlt6j` | 202 | 14.11 | 149.74 | 188.44 | 135.17 | 192.70 |
| `lms-staging_readers.1.wkbzkv89w2lsd3zxyjoi6shcu` | 202 | 1.61 | 4.77 | 12.53 | 368.82 | 373.90 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 202 | 2–2 | 2–2 |
| `lms-staging_books-command` | 202 | 2–2 | 2–2 |
| `lms-staging_books-query` | 202 | 2–2 | 2–2 |
| `lms-staging_gateway` | 202 | 2–2 | 2–2 |
| `lms-staging_lendings` | 202 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 202 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 202 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 202 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 202 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 202 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 202 | 1–1 | 1–1 |
| `lms-staging_readers` | 202 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 212 | 212 | 100.00 | 16.95 | 63.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 212 | 212 | 100.00 | 11.66 | 32.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 212 | 212 | 100.00 | 13.48 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 212 | 212 | 100.00 | 10.60 | 31.45 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 212 | 212 | 100.00 | 9.23 | 31.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 212 | 212 | 100.00 | 9.44 | 31.00 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 212 | 212 | 100.00 | 12.91 | 32.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 212 | 212 | 100.00 | 11.64 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 212 | 212 | 100.00 | 10.20 | 31.00 |
