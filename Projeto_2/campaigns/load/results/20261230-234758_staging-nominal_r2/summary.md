# Resumo de Execução — `20261230-235140_staging-nominal_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-nominal` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T23:51:40Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2402 | 19.95 | 8.66 | 106.77 | 190.59 | 335.36 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 56 | 11.67 | 24.32 | 37.25 | 322.37 | 323.90 |
| `lms-staging_authnusers.2.u1hfwum72tbkxnyjj7nu0d15w` | 56 | 13.63 | 28.95 | 34.18 | 325.35 | 327.40 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 56 | 5.26 | 14.32 | 38.73 | 366.33 | 367.70 |
| `lms-staging_books-command.2.bj5g31qdjs81qcrx4nxjejn0i` | 56 | 4.32 | 12.08 | 14.73 | 365.12 | 366.90 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 56 | 12.41 | 36.22 | 63.41 | 299.12 | 321.20 |
| `lms-staging_books-query.2.ji15vhvq5qjukh84aexbyckx6` | 56 | 11.50 | 41.26 | 78.60 | 294.28 | 312.70 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 56 | 5.00 | 13.40 | 21.46 | 104.16 | 105.70 |
| `lms-staging_gateway.2.pi8oc2udq5aekj90z2o6z244t` | 56 | 6.13 | 16.79 | 22.51 | 52.97 | 55.00 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 56 | 2.50 | 5.97 | 9.76 | 351.49 | 352.50 |
| `lms-staging_lendings.2.x2zmfshlpayluv0rezf3c08lr` | 56 | 3.48 | 7.18 | 16.46 | 312.06 | 313.10 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 56 | 8.59 | 57.48 | 82.96 | 257.19 | 369.70 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 56 | 2.25 | 8.21 | 11.60 | 73.92 | 77.82 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 56 | 2.51 | 10.09 | 13.46 | 69.36 | 70.04 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 56 | 2.15 | 9.57 | 12.31 | 72.81 | 75.54 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 56 | 1.89 | 7.11 | 10.95 | 69.30 | 69.67 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 56 | 22.52 | 185.31 | 217.18 | 159.83 | 214.50 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 56 | 3.68 | 9.59 | 43.96 | 319.28 | 321.40 |
| `lms-staging_readers.2.kae9wrdfzsqqsslw94mn98mj7` | 56 | 2.94 | 8.07 | 13.34 | 319.89 | 321.70 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 22.50 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 21.03 | 32.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 24.39 | 32.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 27.68 | 46.95 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 25.81 | 32.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 23.44 | 32.00 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 14.87 | 31.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 61 | 61 | 100.00 | 16.30 | 31.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 16.73 | 32.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 14.16 | 32.00 |
