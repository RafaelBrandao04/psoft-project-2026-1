# Resumo de Execução — `20261229-212725_staging-nominal_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-nominal` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T21:27:25Z` |
| Commit / Branch | `5ccbfc619053` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2401 | 19.76 | 10.92 | 525.83 | 908.77 | 1363.93 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2401`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 122 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.u33hm1no2sgode7lvq55ycdp9` | 52 | 17.76 | 78.90 | 93.50 | 336.10 | 339.00 |
| `lms-staging_authnusers.2.xmyj0am6t8cg09nowig28o41x` | 52 | 22.18 | 80.39 | 107.24 | 310.72 | 316.30 |
| `lms-staging_books-command.1.zpmn8i30o54w6is3kwzp2fmra` | 52 | 3.74 | 8.98 | 10.66 | 375.83 | 378.00 |
| `lms-staging_books-command.2.q8gcik5cdg8fdz4ub2a3rz8ph` | 52 | 8.77 | 21.10 | 33.88 | 353.85 | 357.50 |
| `lms-staging_books-query.1.rjpel4hzu05wsfp0fbg4jd3o7` | 52 | 7.83 | 14.98 | 100.52 | 302.83 | 304.70 |
| `lms-staging_books-query.2.shnzlzm44jkpniazu6uopm07t` | 52 | 20.32 | 49.78 | 83.61 | 280.91 | 286.50 |
| `lms-staging_gateway.1.3uecsbdhdql8jebgj716mqgsy` | 52 | 5.94 | 17.57 | 26.39 | 33.27 | 38.76 |
| `lms-staging_gateway.2.ghksn74ehtgm07gmsi2lsh2te` | 52 | 6.27 | 22.67 | 28.52 | 25.58 | 38.01 |
| `lms-staging_lendings.1.kad6hlzg2zrwpuidx45636kl4` | 52 | 3.33 | 9.78 | 13.84 | 333.48 | 335.70 |
| `lms-staging_lendings.2.ivhmbxed009ayl7awp1dnyio2` | 52 | 5.82 | 14.68 | 24.54 | 291.80 | 294.40 |
| `lms-staging_mongo-books.1.sgihg6g3fxfcvnyqnleumg9sc` | 52 | 9.65 | 48.78 | 124.83 | 226.42 | 336.20 |
| `lms-staging_postgres-books.1.5m6n02zy1yfbzg4k5r5waxy0q` | 52 | 3.09 | 12.05 | 13.12 | 74.83 | 76.64 |
| `lms-staging_postgres-lendings.1.hczkdgz4a8xax1kpgdjn4j7ao` | 52 | 2.90 | 16.00 | 22.66 | 69.71 | 72.99 |
| `lms-staging_postgres-readers.1.nxl8f8ecrxmyt7dnbw11qv62d` | 52 | 2.43 | 10.97 | 18.31 | 74.16 | 76.19 |
| `lms-staging_postgres-users.1.pwlgtfh8ooweg1lfu6tur8vlp` | 52 | 3.16 | 17.99 | 24.85 | 74.58 | 76.62 |
| `lms-staging_rabbitmq.1.6rypr2uoy7bha9igl4k14s91r` | 52 | 15.50 | 124.15 | 171.77 | 145.86 | 201.20 |
| `lms-staging_readers.1.z0upmye5c8woy8wcres9x6l1o` | 52 | 3.22 | 9.51 | 12.97 | 312.82 | 313.80 |
| `lms-staging_readers.2.l4qs8z22cxz3ph3vc1ogqxonl` | 52 | 5.95 | 15.65 | 30.22 | 303.08 | 307.30 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 38.56 | 93.20 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 26.26 | 46.95 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 35.95 | 63.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 31.92 | 61.25 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 36.40 | 77.20 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 29.21 | 62.20 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 26.47 | 62.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 28.58 | 62.20 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 30.95 | 78.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 25.27 | 63.00 |
