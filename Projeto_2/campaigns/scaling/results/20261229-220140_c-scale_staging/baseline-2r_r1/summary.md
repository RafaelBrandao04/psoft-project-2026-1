# Resumo de Execução — `20261229-220150_staging-2replicas-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-2replicas-peak` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T22:01:50Z` |
| Commit / Branch | `4cda0cca001e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16800 | 137.42 | 10.89 | 333.18 | 1545.69 | 4608.86 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16800`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 1 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 123 | 123 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.u33hm1no2sgode7lvq55ycdp9` | 54 | 85.13 | 104.56 | 109.48 | 377.32 | 382.00 |
| `lms-staging_authnusers.2.xmyj0am6t8cg09nowig28o41x` | 54 | 92.20 | 106.56 | 108.55 | 379.45 | 389.50 |
| `lms-staging_books-command.1.zpmn8i30o54w6is3kwzp2fmra` | 54 | 5.20 | 14.24 | 41.05 | 386.87 | 387.60 |
| `lms-staging_books-command.2.q8gcik5cdg8fdz4ub2a3rz8ph` | 54 | 6.61 | 19.99 | 40.54 | 383.08 | 385.20 |
| `lms-staging_books-query.1.rjpel4hzu05wsfp0fbg4jd3o7` | 54 | 20.98 | 30.69 | 31.23 | 313.45 | 316.40 |
| `lms-staging_books-query.2.shnzlzm44jkpniazu6uopm07t` | 54 | 24.23 | 39.97 | 52.50 | 308.51 | 311.50 |
| `lms-staging_gateway.1.3uecsbdhdql8jebgj716mqgsy` | 54 | 15.36 | 26.10 | 32.11 | 45.64 | 50.57 |
| `lms-staging_gateway.2.ghksn74ehtgm07gmsi2lsh2te` | 54 | 16.04 | 30.66 | 33.64 | 43.00 | 56.35 |
| `lms-staging_lendings.1.kad6hlzg2zrwpuidx45636kl4` | 54 | 3.60 | 7.57 | 40.84 | 348.08 | 348.80 |
| `lms-staging_lendings.2.ivhmbxed009ayl7awp1dnyio2` | 54 | 4.54 | 12.10 | 18.46 | 315.60 | 317.00 |
| `lms-staging_mongo-books.1.sgihg6g3fxfcvnyqnleumg9sc` | 54 | 21.82 | 81.66 | 101.07 | 252.57 | 359.10 |
| `lms-staging_postgres-books.1.5m6n02zy1yfbzg4k5r5waxy0q` | 54 | 3.68 | 14.52 | 16.69 | 88.94 | 93.02 |
| `lms-staging_postgres-lendings.1.hczkdgz4a8xax1kpgdjn4j7ao` | 54 | 3.40 | 11.87 | 18.71 | 90.29 | 91.82 |
| `lms-staging_postgres-readers.1.nxl8f8ecrxmyt7dnbw11qv62d` | 54 | 2.28 | 10.16 | 12.53 | 93.22 | 93.63 |
| `lms-staging_postgres-users.1.pwlgtfh8ooweg1lfu6tur8vlp` | 54 | 3.52 | 13.26 | 15.74 | 81.11 | 84.68 |
| `lms-staging_rabbitmq.1.6rypr2uoy7bha9igl4k14s91r` | 54 | 19.22 | 124.34 | 168.78 | 151.15 | 205.10 |
| `lms-staging_readers.1.z0upmye5c8woy8wcres9x6l1o` | 54 | 2.59 | 6.91 | 23.89 | 325.54 | 326.60 |
| `lms-staging_readers.2.l4qs8z22cxz3ph3vc1ogqxonl` | 54 | 4.35 | 14.67 | 57.11 | 323.27 | 331.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 54 | 2–2 | 2–2 |
| `lms-staging_books-command` | 54 | 2–2 | 2–2 |
| `lms-staging_books-query` | 54 | 2–2 | 2–2 |
| `lms-staging_gateway` | 54 | 2–2 | 2–2 |
| `lms-staging_lendings` | 54 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 54 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 54 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 54 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 54 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 54 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 54 | 1–1 | 1–1 |
| `lms-staging_readers` | 54 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 63 | 63 | 100.00 | 48.75 | 125.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 63 | 63 | 100.00 | 34.76 | 107.40 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 63 | 63 | 100.00 | 23.32 | 32.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 63 | 63 | 100.00 | 26.62 | 47.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 63 | 63 | 100.00 | 24.13 | 32.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 63 | 63 | 100.00 | 24.48 | 45.50 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 63 | 63 | 100.00 | 19.81 | 47.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 63 | 63 | 100.00 | 21.17 | 60.50 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 63 | 63 | 100.00 | 19.59 | 47.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 63 | 63 | 100.00 | 20.13 | 60.50 |
