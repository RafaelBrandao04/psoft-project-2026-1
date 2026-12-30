# Resumo de Execução — `20261230-152713_elasticity-elastic_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `elasticity` / `elasticity-elastic` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T15:27:13Z` |
| Commit / Branch | `11f92d149a9e` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 37178 | 88.50 | 16.97 | 806.72 | 18670.80 | 33053.80 | 0.100 | 100.000 | 99.90 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=37141`, `4xx=37`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.900 % (`4xx inesperados=37`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 21 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 421 | 421 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-30T15:29:44.874Z` | `scale_up_started` | lms-staging_authnusers 2/2->4 |
| `2026-12-30T15:31:22.191Z` | `scale_up_ready` | lms-staging_authnusers 4/4 em 97s |
| `2026-12-30T15:33:50.591Z` | `scale_down_started` | lms-staging_authnusers 4/4->2 |
| `2026-12-30T15:34:00.362Z` | `scale_down_ready` | lms-staging_authnusers 2/2 em 9s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.w8jfbaxvk28euxwsdvdknc7gb` | 193 | 40.33 | 108.90 | 123.25 | 418.54 | 430.60 |
| `lms-staging_authnusers.2.xoiyhvb9pxzopmcyrb92zg3yd` | 193 | 42.57 | 109.23 | 129.40 | 398.91 | 416.10 |
| `lms-staging_authnusers.3.sg0zdzmnrb9dl7x2fakpi510b` | 110 | 44.88 | 103.96 | 111.26 | 399.35 | 470.60 |
| `lms-staging_authnusers.4.0dyfpv5wywojtv1by6o7ro4ga` | 110 | 43.51 | 104.42 | 107.89 | 327.47 | 379.20 |
| `lms-staging_books-command.1.nwv4h11juoy65qy9chccwazrh` | 193 | 4.12 | 13.39 | 46.62 | 412.01 | 431.80 |
| `lms-staging_books-command.2.mr6t2b6siwobz6c1yt8myv4z1` | 193 | 5.22 | 18.14 | 48.20 | 458.07 | 481.90 |
| `lms-staging_books-query.1.qq9f225g6rd58kezl9t4dw80k` | 193 | 14.98 | 48.43 | 85.09 | 379.50 | 402.90 |
| `lms-staging_books-query.2.u6noo140y2a031d9wvob11o93` | 193 | 16.32 | 54.97 | 89.54 | 355.61 | 397.90 |
| `lms-staging_gateway.1.y5imqxoyu9wod80crow5v84gb` | 193 | 10.39 | 32.56 | 54.40 | 86.59 | 115.80 |
| `lms-staging_gateway.2.1g3wl2wvr7tbka304wf266n4z` | 193 | 10.54 | 32.41 | 51.85 | 96.03 | 124.40 |
| `lms-staging_lendings.1.jsnxhg85deph98e5duxl550r2` | 193 | 4.33 | 15.77 | 45.81 | 408.31 | 431.50 |
| `lms-staging_lendings.2.krzuyoln8aqndp6doo55r8u6l` | 193 | 4.91 | 21.23 | 49.58 | 370.55 | 408.70 |
| `lms-staging_mongo-books.1.1w2nuivn3yb4sbzyz2wfza9fu` | 193 | 12.53 | 57.20 | 78.91 | 147.09 | 260.20 |
| `lms-staging_postgres-books.1.dpegx3hf8x427v29jat6vat0c` | 193 | 2.69 | 11.61 | 33.57 | 64.04 | 76.95 |
| `lms-staging_postgres-lendings.1.eqfhhar680mm4hdn2m0pkl57k` | 193 | 1.97 | 8.22 | 16.98 | 67.02 | 73.58 |
| `lms-staging_postgres-readers.1.rq7qvyjg89iiigutplvf13oce` | 193 | 1.82 | 10.24 | 20.96 | 35.73 | 40.77 |
| `lms-staging_postgres-users.1.yv670hn9zkrjqters2l3bvler` | 193 | 2.61 | 9.46 | 21.83 | 93.31 | 114.90 |
| `lms-staging_rabbitmq.1.sb1n1206nfamksfxu6v6tlt6j` | 193 | 13.92 | 93.50 | 179.52 | 116.39 | 194.80 |
| `lms-staging_readers.1.wkbzkv89w2lsd3zxyjoi6shcu` | 193 | 2.21 | 5.70 | 58.82 | 357.27 | 371.10 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 193 | 2–4 | 2–4 |
| `lms-staging_books-command` | 193 | 2–2 | 2–2 |
| `lms-staging_books-query` | 193 | 2–2 | 2–2 |
| `lms-staging_gateway` | 193 | 2–2 | 2–2 |
| `lms-staging_lendings` | 193 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 193 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 193 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 193 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 193 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 193 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 193 | 1–1 | 1–1 |
| `lms-staging_readers` | 193 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 212 | 212 | 100.00 | 53.25 | 224.70 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 212 | 212 | 100.00 | 48.34 | 225.75 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 212 | 212 | 100.00 | 16.89 | 69.75 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 212 | 212 | 100.00 | 19.03 | 63.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 212 | 212 | 100.00 | 21.76 | 69.75 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 212 | 212 | 100.00 | 23.46 | 85.20 |
| `lms-lendings_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 212 | 212 | 100.00 | 20.24 | 63.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 212 | 212 | 100.00 | 29.79 | 94.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 212 | 212 | 100.00 | 22.56 | 54.20 |
