# Resumo de Execução — `20261230-155254_elasticity-elastic_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-elastic` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T15:52:54Z` |
| Commit / Branch | `11f92d149a9e` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 36851 | 87.73 | 29.97 | 14870.64 | 31142.59 | 37913.38 | 0.920 | 100.000 | 99.08 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=36512`, `4xx=339`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.080 % (`4xx inesperados=339`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 348 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 421 | 421 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-30T15:55:23.890Z` | `scale_up_started` | lms-staging_authnusers 2/2->4 |
| `2026-12-30T15:57:12.097Z` | `scale_up_ready` | lms-staging_authnusers 4/4 em 107s |
| `2026-12-30T15:59:45.768Z` | `scale_down_started` | lms-staging_authnusers 4/4->2 |
| `2026-12-30T15:59:56.049Z` | `scale_down_ready` | lms-staging_authnusers 2/2 em 10s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.w8jfbaxvk28euxwsdvdknc7gb` | 186 | 49.24 | 109.11 | 130.67 | 447.64 | 493.90 |
| `lms-staging_authnusers.2.xoiyhvb9pxzopmcyrb92zg3yd` | 186 | 49.11 | 110.50 | 136.49 | 417.87 | 452.40 |
| `lms-staging_authnusers.3.serwusvgz158pgyllz0xoxrwp` | 114 | 51.38 | 105.48 | 109.49 | 340.36 | 405.80 |
| `lms-staging_authnusers.4.sux75sf87xi6yttbmgl091beb` | 113 | 45.04 | 100.88 | 107.82 | 369.30 | 441.10 |
| `lms-staging_books-command.1.nwv4h11juoy65qy9chccwazrh` | 186 | 5.14 | 13.87 | 82.34 | 392.39 | 406.50 |
| `lms-staging_books-command.2.mr6t2b6siwobz6c1yt8myv4z1` | 186 | 5.55 | 15.71 | 50.81 | 436.84 | 446.50 |
| `lms-staging_books-query.1.qq9f225g6rd58kezl9t4dw80k` | 186 | 16.93 | 47.83 | 77.97 | 380.92 | 391.70 |
| `lms-staging_books-query.2.u6noo140y2a031d9wvob11o93` | 186 | 18.42 | 50.87 | 146.57 | 366.81 | 379.90 |
| `lms-staging_gateway.1.y5imqxoyu9wod80crow5v84gb` | 186 | 15.32 | 46.19 | 73.02 | 94.14 | 126.80 |
| `lms-staging_gateway.2.1g3wl2wvr7tbka304wf266n4z` | 186 | 15.59 | 48.26 | 79.33 | 92.21 | 124.20 |
| `lms-staging_lendings.1.jsnxhg85deph98e5duxl550r2` | 186 | 3.67 | 11.86 | 21.63 | 390.74 | 401.10 |
| `lms-staging_lendings.2.krzuyoln8aqndp6doo55r8u6l` | 186 | 4.17 | 12.24 | 35.21 | 354.82 | 366.00 |
| `lms-staging_mongo-books.1.1w2nuivn3yb4sbzyz2wfza9fu` | 186 | 16.51 | 64.03 | 84.19 | 158.53 | 278.20 |
| `lms-staging_postgres-books.1.dpegx3hf8x427v29jat6vat0c` | 186 | 3.16 | 12.68 | 29.01 | 63.37 | 69.14 |
| `lms-staging_postgres-lendings.1.eqfhhar680mm4hdn2m0pkl57k` | 186 | 2.96 | 12.54 | 24.24 | 67.78 | 73.74 |
| `lms-staging_postgres-readers.1.rq7qvyjg89iiigutplvf13oce` | 186 | 2.51 | 12.75 | 23.84 | 33.91 | 39.52 |
| `lms-staging_postgres-users.1.yv670hn9zkrjqters2l3bvler` | 186 | 3.82 | 14.67 | 38.99 | 92.00 | 110.60 |
| `lms-staging_rabbitmq.1.sb1n1206nfamksfxu6v6tlt6j` | 186 | 20.20 | 116.08 | 256.44 | 103.35 | 160.10 |
| `lms-staging_readers.1.wkbzkv89w2lsd3zxyjoi6shcu` | 186 | 3.05 | 7.32 | 99.42 | 348.42 | 355.80 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 186 | 2–4 | 2–4 |
| `lms-staging_books-command` | 186 | 2–2 | 2–2 |
| `lms-staging_books-query` | 186 | 2–2 | 2–2 |
| `lms-staging_gateway` | 186 | 2–2 | 2–2 |
| `lms-staging_lendings` | 186 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 186 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 186 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 186 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 186 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 186 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 186 | 1–1 | 1–1 |
| `lms-staging_readers` | 186 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 212 | 212 | 100.00 | 81.99 | 350.75 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 212 | 212 | 100.00 | 78.26 | 375.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 212 | 212 | 100.00 | 24.55 | 78.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 212 | 212 | 100.00 | 24.76 | 94.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 212 | 212 | 100.00 | 30.18 | 140.45 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 212 | 212 | 100.00 | 28.87 | 116.75 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 212 | 212 | 100.00 | 27.36 | 85.30 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 212 | 212 | 100.00 | 19.96 | 62.45 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 212 | 212 | 100.00 | 22.02 | 63.00 |
