# Resumo de Execução — `20261229-220639_staging-4replicas-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-4replicas-peak` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T22:06:39Z` |
| Commit / Branch | `4cda0cca001e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16797 | 139.10 | 25.56 | 449.00 | 1109.58 | 4580.49 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16797`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 4 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 121 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.u33hm1no2sgode7lvq55ycdp9` | 46 | 58.65 | 91.51 | 101.13 | 377.60 | 381.60 |
| `lms-staging_authnusers.2.xmyj0am6t8cg09nowig28o41x` | 46 | 56.90 | 89.64 | 97.39 | 379.79 | 388.50 |
| `lms-staging_authnusers.3.c6uo0oq9mhzwjuzw8nuflndf9` | 46 | 66.36 | 88.96 | 100.08 | 313.04 | 318.80 |
| `lms-staging_authnusers.4.8fx88o36zum2z1ekrefwkb7z2` | 46 | 67.24 | 91.40 | 96.07 | 318.70 | 324.70 |
| `lms-staging_books-command.1.zpmn8i30o54w6is3kwzp2fmra` | 46 | 7.07 | 16.34 | 67.24 | 388.12 | 390.10 |
| `lms-staging_books-command.2.q8gcik5cdg8fdz4ub2a3rz8ph` | 46 | 9.08 | 25.91 | 61.59 | 384.17 | 386.20 |
| `lms-staging_books-query.1.rjpel4hzu05wsfp0fbg4jd3o7` | 46 | 24.59 | 32.49 | 38.54 | 314.03 | 315.70 |
| `lms-staging_books-query.2.shnzlzm44jkpniazu6uopm07t` | 46 | 27.13 | 43.50 | 53.87 | 309.51 | 311.10 |
| `lms-staging_gateway.1.3uecsbdhdql8jebgj716mqgsy` | 46 | 16.73 | 27.92 | 33.00 | 48.34 | 53.87 |
| `lms-staging_gateway.2.ghksn74ehtgm07gmsi2lsh2te` | 46 | 19.03 | 32.62 | 35.75 | 53.28 | 61.16 |
| `lms-staging_lendings.1.kad6hlzg2zrwpuidx45636kl4` | 46 | 3.08 | 8.34 | 15.34 | 348.46 | 350.10 |
| `lms-staging_lendings.2.ivhmbxed009ayl7awp1dnyio2` | 46 | 5.47 | 11.07 | 59.74 | 318.52 | 325.40 |
| `lms-staging_mongo-books.1.sgihg6g3fxfcvnyqnleumg9sc` | 46 | 24.97 | 69.69 | 81.12 | 262.85 | 358.10 |
| `lms-staging_postgres-books.1.5m6n02zy1yfbzg4k5r5waxy0q` | 46 | 4.75 | 14.91 | 15.94 | 89.24 | 89.99 |
| `lms-staging_postgres-lendings.1.hczkdgz4a8xax1kpgdjn4j7ao` | 46 | 4.13 | 14.74 | 16.29 | 90.28 | 93.15 |
| `lms-staging_postgres-readers.1.nxl8f8ecrxmyt7dnbw11qv62d` | 46 | 3.42 | 15.17 | 17.00 | 93.24 | 95.21 |
| `lms-staging_postgres-users.1.pwlgtfh8ooweg1lfu6tur8vlp` | 46 | 3.87 | 14.59 | 20.23 | 119.87 | 121.90 |
| `lms-staging_rabbitmq.1.6rypr2uoy7bha9igl4k14s91r` | 46 | 22.16 | 98.63 | 148.56 | 152.71 | 201.30 |
| `lms-staging_readers.1.z0upmye5c8woy8wcres9x6l1o` | 46 | 2.87 | 8.95 | 15.86 | 326.79 | 328.90 |
| `lms-staging_readers.2.l4qs8z22cxz3ph3vc1ogqxonl` | 46 | 5.00 | 20.48 | 46.60 | 324.33 | 330.50 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 46 | 4–4 | 4–4 |
| `lms-staging_books-command` | 46 | 2–2 | 2–2 |
| `lms-staging_books-query` | 46 | 2–2 | 2–2 |
| `lms-staging_gateway` | 46 | 2–2 | 2–2 |
| `lms-staging_lendings` | 46 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 46 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 46 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 46 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 46 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 46 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 46 | 1–1 | 1–1 |
| `lms-staging_readers` | 46 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 62.27 | 139.45 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 84.00 | 203.95 |
| `lms-authnusers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 31.97 | 77.25 |
| `lms-authnusers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 29.95 | 78.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 37.15 | 62.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 37.18 | 77.25 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 39.85 | 79.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 40.85 | 124.20 |
| `lms-lendings_11` | `http://127.0.0.1:8311/actuator/health/readiness` | 62 | 62 | 100.00 | 31.77 | 77.25 |
| `lms-lendings_12` | `http://127.0.0.1:8312/actuator/health/readiness` | 62 | 62 | 100.00 | 32.50 | 92.25 |
| `lms-readers_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 32.39 | 93.20 |
| `lms-readers_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 30.27 | 62.00 |
