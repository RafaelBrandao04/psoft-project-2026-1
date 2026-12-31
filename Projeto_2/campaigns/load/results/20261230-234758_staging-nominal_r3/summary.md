# Resumo de Execução — `20261230-235510_staging-nominal_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-nominal` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T23:55:10Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2401 | 19.97 | 8.51 | 109.03 | 172.95 | 352.21 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2401`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 121 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 56 | 13.44 | 30.45 | 38.18 | 325.35 | 326.60 |
| `lms-staging_authnusers.2.u1hfwum72tbkxnyjj7nu0d15w` | 56 | 12.19 | 25.25 | 42.68 | 328.94 | 330.20 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 56 | 4.70 | 10.73 | 27.76 | 369.50 | 370.80 |
| `lms-staging_books-command.2.bj5g31qdjs81qcrx4nxjejn0i` | 56 | 3.76 | 7.47 | 22.42 | 368.18 | 369.20 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 56 | 7.08 | 13.73 | 36.74 | 300.69 | 302.60 |
| `lms-staging_books-query.2.ji15vhvq5qjukh84aexbyckx6` | 56 | 7.80 | 16.82 | 45.62 | 296.23 | 299.90 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 56 | 5.26 | 13.42 | 22.72 | 105.44 | 107.30 |
| `lms-staging_gateway.2.pi8oc2udq5aekj90z2o6z244t` | 56 | 5.11 | 12.95 | 22.22 | 52.93 | 61.04 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 56 | 4.03 | 15.52 | 17.66 | 353.01 | 354.10 |
| `lms-staging_lendings.2.x2zmfshlpayluv0rezf3c08lr` | 56 | 3.45 | 7.30 | 21.66 | 314.04 | 315.10 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 56 | 8.37 | 52.70 | 85.53 | 259.27 | 363.70 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 56 | 2.82 | 12.01 | 24.12 | 73.93 | 75.11 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 56 | 1.78 | 7.11 | 15.76 | 69.47 | 73.00 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 56 | 1.92 | 7.48 | 27.79 | 72.78 | 73.59 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 56 | 1.56 | 6.38 | 10.79 | 69.44 | 72.86 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 56 | 21.02 | 139.51 | 258.38 | 159.58 | 216.80 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 56 | 2.88 | 6.95 | 21.36 | 320.15 | 320.80 |
| `lms-staging_readers.2.kae9wrdfzsqqsslw94mn98mj7` | 56 | 2.67 | 6.51 | 23.41 | 321.06 | 321.90 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 21.08 | 32.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 17.94 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 20.76 | 46.25 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 22.95 | 46.25 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 20.90 | 47.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 20.31 | 46.25 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 15.98 | 31.95 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 14.44 | 32.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 14.50 | 31.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 13.84 | 32.00 |
