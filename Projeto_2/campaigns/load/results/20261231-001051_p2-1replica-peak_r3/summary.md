# Resumo de Execução — `20261231-002806_p2-1replica-peak_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p2-1replica-peak` (rep. `3`) |
| Ambiente / Orquestrador | `p2-1replica` / `swarm` |
| Timestamp UTC | `2026-12-31T00:28:06Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7201 | 59.93 | 5.58 | 94.53 | 154.62 | 386.95 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 58 | 48.30 | 65.11 | 82.77 | 340.94 | 341.90 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 58 | 3.80 | 6.99 | 42.93 | 385.58 | 388.60 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 58 | 12.51 | 21.05 | 26.34 | 312.68 | 313.50 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 58 | 11.37 | 26.95 | 32.57 | 110.82 | 112.40 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 58 | 1.82 | 4.66 | 5.91 | 366.93 | 368.30 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 58 | 9.50 | 52.55 | 69.56 | 259.54 | 368.20 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 58 | 1.74 | 7.88 | 13.27 | 52.93 | 55.27 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 58 | 2.00 | 8.59 | 18.55 | 51.96 | 52.78 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 58 | 1.91 | 9.71 | 13.86 | 49.64 | 50.20 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 58 | 2.09 | 9.92 | 12.72 | 51.04 | 51.94 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 58 | 18.45 | 143.99 | 236.71 | 159.13 | 214.00 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 58 | 1.53 | 4.75 | 13.58 | 329.75 | 332.50 |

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
| `lms-authnusers_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 20.69 | 31.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 16.08 | 31.95 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 18.42 | 31.00 |
| `lms-lendings_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 17.92 | 32.00 |
| `lms-readers_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 18.11 | 31.00 |
