# Resumo de Execução — `20261229-221734_staging-2replicas-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-2replicas-peak` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T22:17:34Z` |
| Commit / Branch | `4cda0cca001e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16801 | 120.42 | 16.74 | 8343.21 | 19493.20 | 30759.72 | 0.101 | 100.000 | 99.90 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16784`, `4xx=17`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.899 % (`4xx inesperados=17`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 140 | 140 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.u33hm1no2sgode7lvq55ycdp9` | 56 | 96.56 | 107.41 | 110.35 | 383.74 | 392.00 |
| `lms-staging_authnusers.2.xmyj0am6t8cg09nowig28o41x` | 56 | 98.87 | 108.22 | 117.17 | 389.12 | 396.60 |
| `lms-staging_books-command.1.zpmn8i30o54w6is3kwzp2fmra` | 56 | 3.35 | 7.83 | 10.63 | 390.56 | 391.90 |
| `lms-staging_books-command.2.q8gcik5cdg8fdz4ub2a3rz8ph` | 56 | 3.97 | 8.34 | 9.77 | 387.74 | 388.60 |
| `lms-staging_books-query.1.rjpel4hzu05wsfp0fbg4jd3o7` | 56 | 21.00 | 33.22 | 40.30 | 327.89 | 329.90 |
| `lms-staging_books-query.2.shnzlzm44jkpniazu6uopm07t` | 56 | 21.69 | 35.26 | 54.78 | 316.16 | 319.90 |
| `lms-staging_gateway.1.3uecsbdhdql8jebgj716mqgsy` | 56 | 15.25 | 30.93 | 37.25 | 64.97 | 81.78 |
| `lms-staging_gateway.2.ghksn74ehtgm07gmsi2lsh2te` | 56 | 15.34 | 25.39 | 32.58 | 62.26 | 74.30 |
| `lms-staging_lendings.1.kad6hlzg2zrwpuidx45636kl4` | 56 | 2.14 | 6.11 | 8.59 | 351.09 | 351.60 |
| `lms-staging_lendings.2.ivhmbxed009ayl7awp1dnyio2` | 56 | 3.02 | 8.31 | 24.93 | 323.59 | 324.20 |
| `lms-staging_mongo-books.1.sgihg6g3fxfcvnyqnleumg9sc` | 56 | 21.35 | 73.63 | 94.25 | 253.10 | 363.80 |
| `lms-staging_postgres-books.1.5m6n02zy1yfbzg4k5r5waxy0q` | 56 | 3.70 | 13.82 | 30.38 | 101.74 | 110.60 |
| `lms-staging_postgres-lendings.1.hczkdgz4a8xax1kpgdjn4j7ao` | 56 | 3.56 | 14.39 | 18.81 | 101.66 | 103.10 |
| `lms-staging_postgres-readers.1.nxl8f8ecrxmyt7dnbw11qv62d` | 56 | 2.83 | 11.04 | 12.59 | 105.84 | 108.90 |
| `lms-staging_postgres-users.1.pwlgtfh8ooweg1lfu6tur8vlp` | 56 | 2.77 | 13.22 | 19.08 | 81.11 | 82.19 |
| `lms-staging_rabbitmq.1.6rypr2uoy7bha9igl4k14s91r` | 56 | 23.38 | 155.86 | 171.85 | 153.29 | 202.30 |
| `lms-staging_readers.1.z0upmye5c8woy8wcres9x6l1o` | 56 | 2.07 | 7.45 | 9.42 | 328.94 | 329.90 |
| `lms-staging_readers.2.l4qs8z22cxz3ph3vc1ogqxonl` | 56 | 1.86 | 6.52 | 7.58 | 325.73 | 327.10 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 56 | 2–2 | 2–2 |
| `lms-staging_books-command` | 56 | 2–2 | 2–2 |
| `lms-staging_books-query` | 56 | 2–2 | 2–2 |
| `lms-staging_gateway` | 56 | 2–2 | 2–2 |
| `lms-staging_lendings` | 56 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 56 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 56 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 56 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 56 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 56 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 56 | 1–1 | 1–1 |
| `lms-staging_readers` | 56 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 71 | 71 | 100.00 | 75.08 | 172.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 71 | 71 | 100.00 | 67.65 | 179.50 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 71 | 71 | 100.00 | 30.51 | 47.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 71 | 71 | 100.00 | 33.04 | 63.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 71 | 71 | 100.00 | 37.08 | 117.50 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 71 | 71 | 100.00 | 32.17 | 70.50 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 71 | 71 | 100.00 | 22.17 | 54.50 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 71 | 71 | 100.00 | 24.20 | 47.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 71 | 71 | 100.00 | 19.20 | 47.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 71 | 71 | 100.00 | 21.14 | 47.00 |
