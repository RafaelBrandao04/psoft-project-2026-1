# Resumo de Execução — `20261231-000539_staging-peak_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-peak` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T00:05:39Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7202 | 59.90 | 6.93 | 116.95 | 189.01 | 430.81 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 55 | 31.46 | 49.67 | 70.88 | 333.61 | 338.40 |
| `lms-staging_authnusers.2.u1hfwum72tbkxnyjj7nu0d15w` | 55 | 34.62 | 52.75 | 86.99 | 337.69 | 343.50 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 55 | 4.23 | 11.16 | 19.83 | 378.97 | 384.10 |
| `lms-staging_books-command.2.bj5g31qdjs81qcrx4nxjejn0i` | 55 | 4.68 | 11.76 | 38.69 | 377.78 | 379.00 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 55 | 13.65 | 37.92 | 80.04 | 307.31 | 313.70 |
| `lms-staging_books-query.2.ji15vhvq5qjukh84aexbyckx6` | 55 | 11.14 | 17.66 | 53.08 | 302.22 | 304.80 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 55 | 8.79 | 19.68 | 23.53 | 107.89 | 110.20 |
| `lms-staging_gateway.2.pi8oc2udq5aekj90z2o6z244t` | 55 | 9.29 | 20.21 | 25.07 | 57.71 | 60.00 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 55 | 3.12 | 10.69 | 16.30 | 358.67 | 360.20 |
| `lms-staging_lendings.2.x2zmfshlpayluv0rezf3c08lr` | 55 | 4.33 | 13.17 | 43.88 | 320.84 | 322.80 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 55 | 11.35 | 48.09 | 103.89 | 261.10 | 370.30 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 55 | 2.72 | 12.08 | 14.80 | 74.56 | 77.50 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 55 | 2.77 | 11.77 | 15.53 | 69.35 | 71.55 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 55 | 1.91 | 9.36 | 13.29 | 72.69 | 73.09 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 55 | 2.15 | 8.34 | 14.15 | 70.46 | 72.78 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 55 | 20.35 | 171.84 | 239.61 | 160.92 | 216.30 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 55 | 1.97 | 5.56 | 8.03 | 323.42 | 326.20 |
| `lms-staging_readers.2.kae9wrdfzsqqsslw94mn98mj7` | 55 | 2.09 | 6.67 | 10.06 | 324.35 | 324.80 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 55 | 2–2 | 2–2 |
| `lms-staging_books-command` | 55 | 2–2 | 2–2 |
| `lms-staging_books-query` | 55 | 2–2 | 2–2 |
| `lms-staging_gateway` | 55 | 2–2 | 2–2 |
| `lms-staging_lendings` | 55 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 55 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 55 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 55 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 55 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 55 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 55 | 1–1 | 1–1 |
| `lms-staging_readers` | 55 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 18.39 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 12.95 | 31.95 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 17.24 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 23.55 | 31.95 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 16.58 | 31.95 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 16.58 | 32.00 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 15.71 | 32.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 13.06 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 12.79 | 32.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 13.27 | 31.00 |
