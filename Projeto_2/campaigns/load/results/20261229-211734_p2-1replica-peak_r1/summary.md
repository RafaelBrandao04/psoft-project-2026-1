# Resumo de Execução — `20261229-212107_p2-1replica-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p2-1replica-peak` (rep. `1`) |
| Ambiente / Orquestrador | `p2-1replica` / `swarm` |
| Timestamp UTC | `2026-12-29T21:21:07Z` |
| Commit / Branch | `5ccbfc619053` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7202 | 58.02 | 9.55 | 1174.11 | 4328.19 | 6902.23 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=7202`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 125 | 125 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.u33hm1no2sgode7lvq55ycdp9` | 57 | 88.26 | 109.58 | 114.17 | 328.96 | 335.20 |
| `lms-staging_books-command.1.zpmn8i30o54w6is3kwzp2fmra` | 57 | 10.05 | 29.70 | 74.12 | 369.95 | 373.00 |
| `lms-staging_books-query.1.rjpel4hzu05wsfp0fbg4jd3o7` | 57 | 39.50 | 80.81 | 111.78 | 300.52 | 307.80 |
| `lms-staging_gateway.1.3uecsbdhdql8jebgj716mqgsy` | 57 | 15.08 | 29.03 | 41.52 | 40.27 | 51.74 |
| `lms-staging_lendings.1.kad6hlzg2zrwpuidx45636kl4` | 57 | 5.12 | 8.98 | 23.89 | 316.05 | 318.40 |
| `lms-staging_mongo-books.1.sgihg6g3fxfcvnyqnleumg9sc` | 57 | 13.37 | 60.51 | 108.23 | 233.96 | 341.50 |
| `lms-staging_postgres-books.1.5m6n02zy1yfbzg4k5r5waxy0q` | 57 | 3.55 | 12.85 | 39.95 | 56.19 | 56.93 |
| `lms-staging_postgres-lendings.1.hczkdgz4a8xax1kpgdjn4j7ao` | 57 | 2.78 | 12.80 | 19.48 | 52.25 | 54.50 |
| `lms-staging_postgres-readers.1.nxl8f8ecrxmyt7dnbw11qv62d` | 57 | 2.96 | 11.27 | 35.93 | 54.59 | 55.73 |
| `lms-staging_postgres-users.1.pwlgtfh8ooweg1lfu6tur8vlp` | 57 | 2.79 | 12.82 | 18.06 | 56.15 | 57.85 |
| `lms-staging_rabbitmq.1.6rypr2uoy7bha9igl4k14s91r` | 57 | 27.68 | 220.17 | 270.02 | 144.68 | 199.60 |
| `lms-staging_readers.1.z0upmye5c8woy8wcres9x6l1o` | 57 | 4.41 | 11.20 | 63.59 | 309.32 | 311.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 57 | 1–1 | 1–1 |
| `lms-staging_books-command` | 57 | 1–1 | 1–1 |
| `lms-staging_books-query` | 57 | 1–1 | 1–1 |
| `lms-staging_gateway` | 57 | 1–1 | 1–1 |
| `lms-staging_lendings` | 57 | 1–1 | 1–1 |
| `lms-staging_mongo-books` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 57 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 57 | 1–1 | 1–1 |
| `lms-staging_readers` | 57 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 63 | 63 | 100.00 | 84.10 | 201.40 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 64 | 64 | 100.00 | 22.92 | 47.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 64 | 64 | 100.00 | 23.73 | 60.60 |
| `lms-lendings_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 64 | 64 | 100.00 | 24.05 | 44.75 |
| `lms-readers_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 64 | 64 | 100.00 | 27.30 | 58.35 |
