# Resumo de Execução — `20261231-001101_p2-1replica-nominal_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p2-1replica-nominal` (rep. `1`) |
| Ambiente / Orquestrador | `p2-1replica` / `swarm` |
| Timestamp UTC | `2026-12-31T00:11:01Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2401 | 19.98 | 6.58 | 88.98 | 135.05 | 275.55 | 0.000 | 100.000 | 100.00 |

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
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 58 | 16.77 | 24.47 | 43.65 | 335.58 | 336.60 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 58 | 2.94 | 7.13 | 26.33 | 380.31 | 382.10 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 58 | 6.27 | 10.44 | 15.01 | 308.57 | 309.50 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 58 | 5.72 | 11.37 | 15.63 | 106.85 | 108.90 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 58 | 2.54 | 6.62 | 21.60 | 361.61 | 363.10 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 58 | 7.31 | 52.41 | 85.43 | 258.33 | 371.00 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 58 | 1.77 | 7.32 | 9.62 | 51.75 | 53.34 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 58 | 1.73 | 7.00 | 14.00 | 51.40 | 55.58 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 58 | 1.32 | 6.27 | 10.94 | 49.75 | 52.69 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 58 | 1.79 | 7.21 | 16.30 | 50.35 | 54.41 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 58 | 16.37 | 178.38 | 237.91 | 158.82 | 212.90 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 58 | 1.65 | 4.42 | 7.88 | 325.50 | 326.80 |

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
| `lms-authnusers_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 17.74 | 31.95 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 18.34 | 31.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 17.65 | 31.95 |
| `lms-lendings_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 61 | 61 | 100.00 | 17.03 | 31.00 |
| `lms-readers_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 19.06 | 31.00 |
