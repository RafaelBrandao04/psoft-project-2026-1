# Resumo de Execução — `20261231-002440_p2-1replica-peak_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p2-1replica-peak` (rep. `2`) |
| Ambiente / Orquestrador | `p2-1replica` / `swarm` |
| Timestamp UTC | `2026-12-31T00:24:40Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7201 | 59.90 | 5.59 | 93.31 | 155.96 | 427.36 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=7201`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 121 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 58 | 48.12 | 63.70 | 69.85 | 340.15 | 340.70 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 58 | 3.45 | 7.30 | 26.16 | 384.47 | 385.10 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 58 | 13.02 | 21.42 | 25.43 | 312.20 | 313.80 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 58 | 11.49 | 18.96 | 24.87 | 110.12 | 111.70 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 58 | 2.11 | 4.52 | 6.82 | 366.40 | 367.50 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 58 | 8.96 | 57.15 | 66.45 | 255.98 | 362.90 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 58 | 1.97 | 9.74 | 12.13 | 52.84 | 54.41 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 58 | 2.11 | 9.10 | 11.03 | 51.89 | 52.49 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 58 | 2.10 | 9.02 | 12.51 | 49.68 | 52.59 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 58 | 2.25 | 8.98 | 10.74 | 51.06 | 52.70 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 58 | 19.93 | 181.62 | 252.70 | 160.77 | 219.30 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 58 | 1.51 | 6.05 | 9.55 | 329.21 | 330.30 |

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
| `lms-authnusers_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 16.02 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 17.00 | 30.25 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 15.56 | 30.25 |
| `lms-lendings_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 18.21 | 31.00 |
| `lms-readers_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 16.06 | 31.00 |
