# Resumo de Execução — `20261229-215122_staging-2replicas-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-2replicas-peak` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T21:51:22Z` |
| Commit / Branch | `4cda0cca001e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7202 | 59.87 | 6.62 | 112.68 | 180.31 | 396.49 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=7202`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 121 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.u33hm1no2sgode7lvq55ycdp9` | 56 | 30.20 | 45.79 | 66.03 | 342.97 | 344.60 |
| `lms-staging_authnusers.2.xmyj0am6t8cg09nowig28o41x` | 56 | 31.65 | 45.89 | 62.77 | 331.97 | 338.20 |
| `lms-staging_books-command.1.zpmn8i30o54w6is3kwzp2fmra` | 56 | 4.37 | 12.54 | 45.70 | 383.21 | 383.60 |
| `lms-staging_books-command.2.q8gcik5cdg8fdz4ub2a3rz8ph` | 56 | 4.80 | 10.95 | 31.49 | 375.11 | 378.20 |
| `lms-staging_books-query.1.rjpel4hzu05wsfp0fbg4jd3o7` | 56 | 8.86 | 13.07 | 26.33 | 305.62 | 306.50 |
| `lms-staging_books-query.2.shnzlzm44jkpniazu6uopm07t` | 56 | 13.13 | 33.85 | 42.28 | 298.14 | 299.00 |
| `lms-staging_gateway.1.3uecsbdhdql8jebgj716mqgsy` | 56 | 8.14 | 17.25 | 21.74 | 36.52 | 46.14 |
| `lms-staging_gateway.2.ghksn74ehtgm07gmsi2lsh2te` | 56 | 8.00 | 16.59 | 23.05 | 30.85 | 36.16 |
| `lms-staging_lendings.1.kad6hlzg2zrwpuidx45636kl4` | 56 | 3.41 | 8.81 | 42.92 | 342.32 | 343.80 |
| `lms-staging_lendings.2.ivhmbxed009ayl7awp1dnyio2` | 56 | 2.97 | 8.26 | 12.04 | 306.16 | 307.20 |
| `lms-staging_mongo-books.1.sgihg6g3fxfcvnyqnleumg9sc` | 56 | 11.19 | 58.88 | 83.82 | 231.94 | 341.90 |
| `lms-staging_postgres-books.1.5m6n02zy1yfbzg4k5r5waxy0q` | 56 | 2.20 | 9.61 | 12.03 | 80.41 | 84.47 |
| `lms-staging_postgres-lendings.1.hczkdgz4a8xax1kpgdjn4j7ao` | 56 | 2.57 | 9.72 | 13.28 | 80.21 | 80.80 |
| `lms-staging_postgres-readers.1.nxl8f8ecrxmyt7dnbw11qv62d` | 56 | 1.75 | 8.37 | 10.81 | 84.38 | 85.21 |
| `lms-staging_postgres-users.1.pwlgtfh8ooweg1lfu6tur8vlp` | 56 | 2.53 | 10.16 | 11.41 | 69.56 | 70.42 |
| `lms-staging_rabbitmq.1.6rypr2uoy7bha9igl4k14s91r` | 56 | 20.50 | 165.67 | 217.28 | 149.04 | 203.10 |
| `lms-staging_readers.1.z0upmye5c8woy8wcres9x6l1o` | 56 | 2.65 | 8.07 | 13.95 | 320.66 | 321.60 |
| `lms-staging_readers.2.l4qs8z22cxz3ph3vc1ogqxonl` | 56 | 2.27 | 7.20 | 15.35 | 318.26 | 319.90 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 19.89 | 32.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 61 | 61 | 100.00 | 21.48 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 20.76 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 23.16 | 31.95 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 22.34 | 32.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 19.58 | 31.00 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 61 | 61 | 100.00 | 13.36 | 31.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 61 | 61 | 100.00 | 12.59 | 32.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 61 | 61 | 100.00 | 15.44 | 31.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 61 | 61 | 100.00 | 14.02 | 32.00 |
