# Resumo de Execução — `20261230-235838_staging-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-peak` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T23:58:38Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7202 | 59.92 | 7.79 | 123.63 | 197.03 | 519.06 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 56 | 33.56 | 50.89 | 62.12 | 329.26 | 333.80 |
| `lms-staging_authnusers.2.u1hfwum72tbkxnyjj7nu0d15w` | 56 | 31.35 | 47.88 | 54.67 | 332.81 | 335.80 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 56 | 5.02 | 12.33 | 15.45 | 373.06 | 376.20 |
| `lms-staging_books-command.2.bj5g31qdjs81qcrx4nxjejn0i` | 56 | 4.70 | 11.33 | 25.50 | 371.69 | 374.80 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 56 | 23.87 | 64.88 | 96.23 | 304.63 | 316.20 |
| `lms-staging_books-query.2.ji15vhvq5qjukh84aexbyckx6` | 56 | 20.14 | 50.65 | 83.83 | 299.67 | 307.10 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 56 | 9.07 | 16.23 | 22.18 | 106.68 | 110.90 |
| `lms-staging_gateway.2.pi8oc2udq5aekj90z2o6z244t` | 56 | 8.62 | 17.02 | 19.48 | 56.50 | 66.86 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 56 | 2.84 | 7.50 | 9.79 | 354.66 | 356.90 |
| `lms-staging_lendings.2.x2zmfshlpayluv0rezf3c08lr` | 56 | 3.85 | 9.14 | 21.64 | 316.35 | 318.40 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 56 | 11.66 | 65.25 | 79.27 | 257.82 | 367.40 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 56 | 2.90 | 10.78 | 13.95 | 74.04 | 74.45 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 56 | 2.88 | 11.04 | 13.25 | 69.33 | 70.16 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 56 | 1.89 | 8.58 | 10.10 | 72.76 | 76.23 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 56 | 2.61 | 10.96 | 12.78 | 69.66 | 70.34 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 56 | 21.78 | 166.39 | 215.20 | 160.03 | 213.30 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 56 | 3.78 | 12.59 | 32.69 | 321.26 | 323.10 |
| `lms-staging_readers.2.kae9wrdfzsqqsslw94mn98mj7` | 56 | 2.38 | 6.80 | 10.48 | 322.34 | 324.40 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 21.35 | 31.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 18.19 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 21.60 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 22.35 | 31.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 19.52 | 31.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 20.65 | 32.00 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 16.31 | 47.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 16.44 | 46.25 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 14.61 | 32.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 14.66 | 47.00 |
