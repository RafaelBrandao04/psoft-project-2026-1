# Resumo de Execução — `20261231-001428_p2-1replica-nominal_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p2-1replica-nominal` (rep. `2`) |
| Ambiente / Orquestrador | `p2-1replica` / `swarm` |
| Timestamp UTC | `2026-12-31T00:14:28Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2401 | 19.98 | 6.50 | 89.34 | 148.01 | 226.06 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 58 | 19.18 | 34.36 | 66.19 | 337.50 | 343.40 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 58 | 3.47 | 14.11 | 41.35 | 381.35 | 387.10 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 58 | 6.54 | 12.39 | 26.55 | 309.39 | 310.40 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 58 | 6.24 | 12.07 | 13.16 | 107.88 | 108.70 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 58 | 2.65 | 7.51 | 16.63 | 363.63 | 365.00 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 58 | 7.18 | 45.06 | 71.95 | 260.43 | 363.20 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 58 | 1.71 | 7.93 | 11.38 | 52.48 | 55.89 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 58 | 1.43 | 5.70 | 6.85 | 51.87 | 53.89 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 58 | 1.14 | 6.26 | 8.99 | 49.75 | 51.54 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 58 | 1.48 | 6.34 | 10.88 | 50.32 | 51.05 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 58 | 16.19 | 139.56 | 237.94 | 160.32 | 215.40 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 58 | 2.10 | 6.55 | 20.83 | 326.64 | 327.20 |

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
| `lms-authnusers_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 18.50 | 31.95 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 17.35 | 31.95 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 22.16 | 32.00 |
| `lms-lendings_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 20.65 | 32.00 |
| `lms-readers_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 20.18 | 31.95 |
