# Resumo de Execução — `20261230-234810_staging-nominal_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-nominal` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T23:48:10Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2402 | 19.98 | 10.26 | 107.60 | 183.45 | 296.31 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2402`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 121 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 56 | 13.81 | 29.49 | 38.20 | 317.71 | 320.20 |
| `lms-staging_authnusers.2.u1hfwum72tbkxnyjj7nu0d15w` | 56 | 13.75 | 25.77 | 28.84 | 321.01 | 323.80 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 56 | 4.51 | 11.85 | 17.90 | 361.58 | 363.80 |
| `lms-staging_books-command.2.bj5g31qdjs81qcrx4nxjejn0i` | 56 | 3.82 | 10.77 | 12.02 | 360.28 | 362.60 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 56 | 16.13 | 48.39 | 66.16 | 291.69 | 296.80 |
| `lms-staging_books-query.2.ji15vhvq5qjukh84aexbyckx6` | 56 | 15.64 | 38.92 | 66.58 | 287.01 | 290.80 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 56 | 5.96 | 14.23 | 23.03 | 104.19 | 107.80 |
| `lms-staging_gateway.2.pi8oc2udq5aekj90z2o6z244t` | 56 | 4.42 | 13.10 | 14.35 | 51.25 | 52.98 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 56 | 4.03 | 9.13 | 22.11 | 349.27 | 353.60 |
| `lms-staging_lendings.2.x2zmfshlpayluv0rezf3c08lr` | 56 | 3.57 | 9.00 | 13.48 | 309.33 | 313.10 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 56 | 7.29 | 46.65 | 68.50 | 260.13 | 371.20 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 56 | 2.27 | 9.38 | 13.70 | 73.71 | 76.49 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 56 | 1.83 | 7.36 | 12.94 | 69.29 | 71.78 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 56 | 2.17 | 8.73 | 17.26 | 72.93 | 78.14 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 56 | 2.09 | 8.31 | 14.19 | 69.28 | 69.98 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 56 | 20.90 | 163.05 | 234.26 | 155.93 | 209.30 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 56 | 2.97 | 6.99 | 17.58 | 316.81 | 319.00 |
| `lms-staging_readers.2.kae9wrdfzsqqsslw94mn98mj7` | 56 | 2.46 | 6.05 | 6.69 | 317.65 | 318.60 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 23.34 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 20.37 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 23.00 | 31.95 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 22.90 | 31.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 23.34 | 31.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 21.84 | 32.00 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 61 | 61 | 100.00 | 17.69 | 47.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 61 | 61 | 100.00 | 17.79 | 32.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 61 | 61 | 100.00 | 15.92 | 31.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 61 | 61 | 100.00 | 16.05 | 31.00 |
