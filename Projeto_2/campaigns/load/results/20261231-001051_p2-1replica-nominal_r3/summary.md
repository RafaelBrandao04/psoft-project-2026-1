# Resumo de Execução — `20261231-001753_p2-1replica-nominal_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p2-1replica-nominal` (rep. `3`) |
| Ambiente / Orquestrador | `p2-1replica` / `swarm` |
| Timestamp UTC | `2026-12-31T00:17:53Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2402 | 19.99 | 6.57 | 93.80 | 150.70 | 290.85 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 58 | 17.51 | 26.44 | 35.01 | 338.04 | 338.90 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 58 | 3.44 | 13.83 | 24.53 | 382.10 | 383.50 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 58 | 6.88 | 13.45 | 41.99 | 310.12 | 310.90 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 58 | 6.01 | 13.06 | 13.91 | 106.98 | 108.50 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 58 | 2.10 | 6.81 | 12.87 | 364.51 | 368.50 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 58 | 7.91 | 50.39 | 75.75 | 260.44 | 367.10 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 58 | 1.56 | 7.16 | 11.45 | 52.52 | 54.07 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 58 | 1.60 | 6.40 | 12.74 | 51.95 | 54.85 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 58 | 1.43 | 7.29 | 10.17 | 49.79 | 51.86 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 58 | 2.04 | 11.29 | 15.22 | 50.33 | 51.09 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 58 | 16.59 | 144.64 | 271.87 | 158.48 | 216.00 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 58 | 3.49 | 10.93 | 38.84 | 327.98 | 331.80 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 58 | 1–1 | 1–1 |
| `lms-staging_books-command` | 58 | 1–1 | 1–1 |
| `lms-staging_books-query` | 58 | 1–1 | 1–1 |
| `lms-staging_gateway` | 58 | 1–1 | 1–1 |
| `lms-staging_lendings` | 58 | 1–1 | 1–1 |
| `lms-staging_mongo-books` | 58 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 58 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 58 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 58 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 58 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 58 | 1–1 | 1–1 |
| `lms-staging_readers` | 58 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 61 | 61 | 100.00 | 19.49 | 32.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 61 | 61 | 100.00 | 20.41 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 61 | 61 | 100.00 | 15.51 | 31.00 |
| `lms-lendings_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 18.89 | 31.00 |
| `lms-readers_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 61 | 61 | 100.00 | 15.48 | 31.00 |
