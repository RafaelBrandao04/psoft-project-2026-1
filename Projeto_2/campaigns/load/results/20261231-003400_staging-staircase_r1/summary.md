# Resumo de Execução — `20261231-003411_staging-staircase_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-staircase` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T00:34:11Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 26552 | 104.01 | 29.43 | 5985.44 | 49393.54 | 60007.96 | 1.680 | 98.320 | 98.32 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=26106`, `4xx=0`, `5xx=226`, `transporte/timeout=220`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 98.320 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 4218 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 256 | 184 | 71.875 | 32 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.jqf8zd0vk998tfo0l0epqn0hd` | 105 | 63.24 | 105.44 | 112.80 | 369.20 | 422.90 |
| `lms-staging_authnusers.2.en429g9y4slcgqrjif83mchpn` | 105 | 69.80 | 105.00 | 113.76 | 351.66 | 416.70 |
| `lms-staging_books-command.1.io4pdnvjt4sgk9agwhuzhk5kj` | 105 | 3.71 | 9.73 | 19.74 | 386.65 | 387.70 |
| `lms-staging_books-command.2.j4tj3etga3ogoncck8209fc2g` | 105 | 10.00 | 26.91 | 40.27 | 366.52 | 374.50 |
| `lms-staging_books-query.1.rkoukxrjm09g55ng0psti5ss2` | 105 | 17.20 | 47.49 | 67.39 | 314.82 | 318.90 |
| `lms-staging_books-query.2.mxcyf91ymr0q8rcqbejbbo18t` | 105 | 42.24 | 87.60 | 97.64 | 304.91 | 323.50 |
| `lms-staging_gateway.1.gzhmd8qu6n2dfhjkklmhz7aaz` | 105 | 14.48 | 30.62 | 47.97 | 110.21 | 122.90 |
| `lms-staging_gateway.2.bg8gjm0atvlklwmg16xdxb7d7` | 105 | 14.38 | 29.77 | 40.60 | 70.78 | 118.80 |
| `lms-staging_lendings.1.paegohawfd80xonmtw5odfnpf` | 105 | 2.90 | 8.37 | 19.49 | 368.59 | 371.40 |
| `lms-staging_lendings.2.z051c81e0p7xjcdu60214h93n` | 105 | 6.67 | 17.91 | 26.08 | 308.47 | 314.20 |
| `lms-staging_mongo-books.1.so4k9rdzd6cpxi8x8hzkuxxjl` | 105 | 16.60 | 75.27 | 93.80 | 266.50 | 376.40 |
| `lms-staging_postgres-books.1.shyc2e5fpwgc8b0g8zicgb83w` | 105 | 3.11 | 13.79 | 16.57 | 72.13 | 76.56 |
| `lms-staging_postgres-lendings.1.wyb99emczbfxypxrx4rcw65s8` | 105 | 3.06 | 12.75 | 21.07 | 68.18 | 71.07 |
| `lms-staging_postgres-readers.1.jjfrrbikgqxhml316pyd4m1az` | 105 | 2.81 | 13.25 | 17.15 | 69.43 | 72.68 |
| `lms-staging_postgres-users.1.wvyga48r3qph7oi08z9c8jd0m` | 105 | 2.87 | 12.45 | 15.57 | 71.67 | 75.80 |
| `lms-staging_rabbitmq.1.a7ppgrg62pga2djreo10wlijh` | 105 | 22.63 | 131.47 | 279.62 | 164.06 | 216.20 |
| `lms-staging_readers.1.39j0qj7e20j8gtzzi0ot5qfmi` | 105 | 2.47 | 8.76 | 24.92 | 330.64 | 331.80 |
| `lms-staging_readers.2.wf4evh9ch31peepi7fxjkq85w` | 105 | 4.77 | 12.01 | 18.76 | 310.50 | 315.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 105 | 2–2 | 2–2 |
| `lms-staging_books-command` | 105 | 2–2 | 2–2 |
| `lms-staging_books-query` | 105 | 2–2 | 2–2 |
| `lms-staging_gateway` | 105 | 2–2 | 2–2 |
| `lms-staging_lendings` | 105 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 105 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 105 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 105 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 105 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 105 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 105 | 1–1 | 1–1 |
| `lms-staging_readers` | 105 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 140 | 127 | 90.71 | 298.87 | 2015.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 139 | 131 | 94.24 | 215.22 | 2001.50 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 140 | 139 | 99.29 | 82.60 | 486.40 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 140 | 139 | 99.29 | 70.56 | 362.90 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 140 | 139 | 99.29 | 93.41 | 455.55 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 140 | 139 | 99.29 | 78.91 | 456.15 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 139 | 139 | 100.00 | 53.15 | 178.20 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 139 | 138 | 99.28 | 68.31 | 159.20 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 140 | 139 | 99.29 | 70.03 | 253.15 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 139 | 139 | 100.00 | 52.92 | 153.50 |
