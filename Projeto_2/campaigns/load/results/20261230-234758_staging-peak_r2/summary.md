# Resumo de Execução — `20261231-000209_staging-peak_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-peak` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T00:02:09Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7202 | 59.93 | 6.90 | 110.89 | 175.62 | 328.64 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 56 | 29.30 | 51.37 | 62.14 | 331.72 | 334.10 |
| `lms-staging_authnusers.2.u1hfwum72tbkxnyjj7nu0d15w` | 56 | 29.41 | 42.40 | 50.81 | 335.62 | 336.70 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 56 | 3.94 | 11.26 | 22.02 | 376.33 | 380.00 |
| `lms-staging_books-command.2.bj5g31qdjs81qcrx4nxjejn0i` | 56 | 4.72 | 12.38 | 33.18 | 375.15 | 378.70 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 56 | 13.35 | 33.68 | 79.52 | 305.92 | 307.00 |
| `lms-staging_books-query.2.ji15vhvq5qjukh84aexbyckx6` | 56 | 12.95 | 34.02 | 50.12 | 301.10 | 308.30 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 56 | 8.49 | 18.70 | 19.75 | 107.13 | 115.10 |
| `lms-staging_gateway.2.pi8oc2udq5aekj90z2o6z244t` | 56 | 8.42 | 17.68 | 22.68 | 57.07 | 64.54 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 56 | 2.68 | 7.20 | 12.09 | 356.53 | 358.80 |
| `lms-staging_lendings.2.x2zmfshlpayluv0rezf3c08lr` | 56 | 2.94 | 7.41 | 8.78 | 318.99 | 321.50 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 56 | 10.77 | 47.03 | 98.81 | 259.01 | 369.60 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 56 | 2.91 | 9.58 | 15.27 | 74.26 | 75.10 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 56 | 2.63 | 10.31 | 12.01 | 69.59 | 72.41 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 56 | 2.04 | 7.76 | 13.86 | 72.69 | 73.52 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 56 | 2.55 | 8.89 | 14.51 | 69.96 | 70.91 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 56 | 22.86 | 144.38 | 237.18 | 159.31 | 214.30 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 56 | 1.90 | 4.67 | 7.70 | 322.29 | 322.90 |
| `lms-staging_readers.2.kae9wrdfzsqqsslw94mn98mj7` | 56 | 2.38 | 7.49 | 18.01 | 323.57 | 324.10 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 20.29 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 15.06 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 22.68 | 32.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 24.27 | 31.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 20.61 | 46.25 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 19.61 | 32.00 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 13.89 | 32.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 13.42 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 13.26 | 31.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 14.69 | 46.25 |
