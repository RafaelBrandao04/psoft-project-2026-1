# Resumo de Execução — `20261229-221241_staging-4replicas-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-4replicas-peak` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T22:12:41Z` |
| Commit / Branch | `4cda0cca001e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16760 | 138.93 | 33.35 | 1094.81 | 3541.17 | 7352.74 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16760`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 41 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 121 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.u33hm1no2sgode7lvq55ycdp9` | 39 | 63.47 | 87.02 | 102.98 | 377.64 | 379.00 |
| `lms-staging_authnusers.2.xmyj0am6t8cg09nowig28o41x` | 39 | 63.06 | 99.88 | 112.98 | 380.25 | 381.70 |
| `lms-staging_authnusers.3.lny0z04sm5ja8sg6xrj9awff7` | 39 | 71.04 | 102.63 | 105.49 | 323.22 | 328.90 |
| `lms-staging_authnusers.4.5gehwuuwvjhwtezckfoov4r1b` | 39 | 72.74 | 105.05 | 109.14 | 319.11 | 323.70 |
| `lms-staging_books-command.1.zpmn8i30o54w6is3kwzp2fmra` | 39 | 6.17 | 13.28 | 30.65 | 389.37 | 390.10 |
| `lms-staging_books-command.2.q8gcik5cdg8fdz4ub2a3rz8ph` | 39 | 8.20 | 26.74 | 66.72 | 387.31 | 394.50 |
| `lms-staging_books-query.1.rjpel4hzu05wsfp0fbg4jd3o7` | 39 | 29.28 | 44.87 | 52.27 | 333.45 | 334.70 |
| `lms-staging_books-query.2.shnzlzm44jkpniazu6uopm07t` | 39 | 30.64 | 51.99 | 71.60 | 317.30 | 321.30 |
| `lms-staging_gateway.1.3uecsbdhdql8jebgj716mqgsy` | 39 | 18.85 | 29.51 | 42.42 | 67.79 | 93.27 |
| `lms-staging_gateway.2.ghksn74ehtgm07gmsi2lsh2te` | 39 | 21.29 | 35.85 | 40.31 | 65.15 | 82.16 |
| `lms-staging_lendings.1.kad6hlzg2zrwpuidx45636kl4` | 39 | 4.35 | 8.86 | 44.59 | 350.44 | 351.60 |
| `lms-staging_lendings.2.ivhmbxed009ayl7awp1dnyio2` | 39 | 5.00 | 13.28 | 47.56 | 323.03 | 328.60 |
| `lms-staging_mongo-books.1.sgihg6g3fxfcvnyqnleumg9sc` | 39 | 26.43 | 63.98 | 93.33 | 262.90 | 362.80 |
| `lms-staging_postgres-books.1.5m6n02zy1yfbzg4k5r5waxy0q` | 39 | 5.05 | 18.86 | 27.41 | 100.95 | 101.60 |
| `lms-staging_postgres-lendings.1.hczkdgz4a8xax1kpgdjn4j7ao` | 39 | 4.38 | 15.93 | 17.69 | 101.67 | 105.10 |
| `lms-staging_postgres-readers.1.nxl8f8ecrxmyt7dnbw11qv62d` | 39 | 4.57 | 15.22 | 16.27 | 105.82 | 109.80 |
| `lms-staging_postgres-users.1.pwlgtfh8ooweg1lfu6tur8vlp` | 39 | 5.17 | 17.93 | 27.25 | 121.95 | 123.00 |
| `lms-staging_rabbitmq.1.6rypr2uoy7bha9igl4k14s91r` | 39 | 21.48 | 78.18 | 118.22 | 158.60 | 204.10 |
| `lms-staging_readers.1.z0upmye5c8woy8wcres9x6l1o` | 39 | 2.84 | 6.09 | 13.44 | 327.80 | 328.50 |
| `lms-staging_readers.2.l4qs8z22cxz3ph3vc1ogqxonl` | 39 | 2.67 | 10.24 | 29.42 | 325.63 | 329.00 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 39 | 4–4 | 4–4 |
| `lms-staging_books-command` | 39 | 2–2 | 2–2 |
| `lms-staging_books-query` | 39 | 2–2 | 2–2 |
| `lms-staging_gateway` | 39 | 2–2 | 2–2 |
| `lms-staging_lendings` | 39 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 39 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 39 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 39 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 39 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 39 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 39 | 1–1 | 1–1 |
| `lms-staging_readers` | 39 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 87.55 | 281.20 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 103.03 | 437.20 |
| `lms-authnusers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 58.53 | 141.00 |
| `lms-authnusers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 55.34 | 169.65 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 40.58 | 107.50 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 38.40 | 94.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 61.00 | 306.75 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 92.71 | 465.90 |
| `lms-lendings_11` | `http://127.0.0.1:8311/actuator/health/readiness` | 62 | 62 | 100.00 | 40.37 | 109.95 |
| `lms-lendings_12` | `http://127.0.0.1:8312/actuator/health/readiness` | 62 | 62 | 100.00 | 37.81 | 78.00 |
| `lms-readers_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 34.13 | 94.00 |
| `lms-readers_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 30.48 | 77.20 |
