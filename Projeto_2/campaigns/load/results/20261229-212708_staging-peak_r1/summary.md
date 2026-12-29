# Resumo de Execução — `20261229-213100_staging-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-peak` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T21:31:00Z` |
| Commit / Branch | `5ccbfc619053` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7201 | 59.40 | 11.80 | 546.15 | 816.10 | 1232.43 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=7201`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 122 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.u33hm1no2sgode7lvq55ycdp9` | 52 | 45.64 | 70.05 | 103.72 | 338.83 | 350.80 |
| `lms-staging_authnusers.2.xmyj0am6t8cg09nowig28o41x` | 52 | 51.32 | 79.51 | 95.53 | 320.57 | 324.60 |
| `lms-staging_books-command.1.zpmn8i30o54w6is3kwzp2fmra` | 52 | 6.00 | 14.25 | 53.36 | 378.06 | 379.90 |
| `lms-staging_books-command.2.q8gcik5cdg8fdz4ub2a3rz8ph` | 52 | 7.48 | 20.53 | 23.30 | 363.99 | 368.20 |
| `lms-staging_books-query.1.rjpel4hzu05wsfp0fbg4jd3o7` | 52 | 12.63 | 22.25 | 36.64 | 303.99 | 305.00 |
| `lms-staging_books-query.2.shnzlzm44jkpniazu6uopm07t` | 52 | 27.66 | 60.64 | 101.11 | 292.80 | 314.10 |
| `lms-staging_gateway.1.3uecsbdhdql8jebgj716mqgsy` | 52 | 11.21 | 23.49 | 27.54 | 39.08 | 50.46 |
| `lms-staging_gateway.2.ghksn74ehtgm07gmsi2lsh2te` | 52 | 10.31 | 21.47 | 27.00 | 29.35 | 39.07 |
| `lms-staging_lendings.1.kad6hlzg2zrwpuidx45636kl4` | 52 | 5.23 | 15.31 | 28.80 | 335.75 | 336.90 |
| `lms-staging_lendings.2.ivhmbxed009ayl7awp1dnyio2` | 52 | 6.42 | 17.98 | 41.19 | 297.43 | 299.30 |
| `lms-staging_mongo-books.1.sgihg6g3fxfcvnyqnleumg9sc` | 52 | 16.87 | 94.01 | 112.27 | 224.54 | 334.20 |
| `lms-staging_postgres-books.1.5m6n02zy1yfbzg4k5r5waxy0q` | 52 | 3.38 | 14.53 | 19.05 | 75.14 | 78.58 |
| `lms-staging_postgres-lendings.1.hczkdgz4a8xax1kpgdjn4j7ao` | 52 | 3.28 | 13.99 | 18.71 | 69.58 | 71.95 |
| `lms-staging_postgres-readers.1.nxl8f8ecrxmyt7dnbw11qv62d` | 52 | 3.50 | 16.71 | 17.98 | 75.08 | 78.54 |
| `lms-staging_postgres-users.1.pwlgtfh8ooweg1lfu6tur8vlp` | 52 | 3.50 | 14.41 | 18.77 | 75.20 | 77.06 |
| `lms-staging_rabbitmq.1.6rypr2uoy7bha9igl4k14s91r` | 52 | 23.94 | 161.04 | 215.01 | 149.76 | 203.80 |
| `lms-staging_readers.1.z0upmye5c8woy8wcres9x6l1o` | 52 | 3.48 | 11.37 | 29.75 | 314.02 | 314.70 |
| `lms-staging_readers.2.l4qs8z22cxz3ph3vc1ogqxonl` | 52 | 3.98 | 11.23 | 28.43 | 310.77 | 313.10 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 52 | 2–2 | 2–2 |
| `lms-staging_books-command` | 52 | 2–2 | 2–2 |
| `lms-staging_books-query` | 52 | 2–2 | 2–2 |
| `lms-staging_gateway` | 52 | 2–2 | 2–2 |
| `lms-staging_lendings` | 52 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 52 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 52 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 52 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 52 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 52 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 52 | 1–1 | 1–1 |
| `lms-staging_readers` | 52 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 36.50 | 63.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 35.98 | 63.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 27.71 | 61.25 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 31.73 | 77.20 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 29.08 | 46.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 27.44 | 45.25 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 22.47 | 47.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 30.94 | 93.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 30.18 | 63.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 30.24 | 93.20 |
