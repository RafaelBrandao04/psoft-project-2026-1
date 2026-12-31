# Resumo de Execução — `20261231-002117_p2-1replica-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p2-1replica-peak` (rep. `1`) |
| Ambiente / Orquestrador | `p2-1replica` / `swarm` |
| Timestamp UTC | `2026-12-31T00:21:17Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7202 | 59.93 | 5.68 | 98.21 | 152.08 | 505.76 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 57 | 50.76 | 69.18 | 87.25 | 339.38 | 346.10 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 57 | 3.10 | 7.52 | 9.01 | 383.52 | 387.10 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 57 | 13.19 | 17.80 | 21.17 | 311.12 | 312.70 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 57 | 11.78 | 18.06 | 20.16 | 108.02 | 118.50 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 57 | 2.14 | 5.32 | 9.07 | 365.45 | 366.40 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 57 | 10.32 | 63.16 | 87.07 | 257.03 | 363.50 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 57 | 1.73 | 7.68 | 10.69 | 52.63 | 55.82 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 57 | 2.02 | 7.89 | 10.97 | 51.87 | 52.82 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 57 | 1.76 | 8.26 | 9.83 | 49.61 | 50.26 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 57 | 2.11 | 9.19 | 10.40 | 50.91 | 51.39 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 57 | 18.83 | 136.53 | 243.38 | 160.07 | 200.80 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 57 | 3.26 | 9.16 | 65.56 | 328.64 | 330.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 57 | 1–1 | 1–1 |
| `lms-staging_books-command` | 57 | 1–1 | 1–1 |
| `lms-staging_books-query` | 57 | 1–1 | 1–1 |
| `lms-staging_gateway` | 57 | 1–1 | 1–1 |
| `lms-staging_lendings` | 57 | 1–1 | 1–1 |
| `lms-staging_mongo-books` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 57 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 57 | 1–1 | 1–1 |
| `lms-staging_readers` | 57 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 19.60 | 61.45 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 18.92 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 17.27 | 31.00 |
| `lms-lendings_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 16.00 | 31.00 |
| `lms-readers_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 18.52 | 31.95 |
