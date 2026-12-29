# Resumo de Execução — `20261229-211741_p2-1replica-nominal_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p2-1replica-nominal` (rep. `1`) |
| Ambiente / Orquestrador | `p2-1replica` / `swarm` |
| Timestamp UTC | `2026-12-29T21:17:41Z` |
| Commit / Branch | `5ccbfc619053` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2402 | 19.85 | 10.09 | 781.68 | 1350.43 | 1611.19 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2402`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 122 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.u33hm1no2sgode7lvq55ycdp9` | 57 | 32.43 | 97.66 | 109.80 | 315.78 | 320.70 |
| `lms-staging_books-command.1.zpmn8i30o54w6is3kwzp2fmra` | 57 | 5.96 | 15.27 | 23.43 | 360.52 | 363.90 |
| `lms-staging_books-query.1.rjpel4hzu05wsfp0fbg4jd3o7` | 57 | 22.74 | 51.54 | 107.27 | 291.39 | 306.00 |
| `lms-staging_gateway.1.3uecsbdhdql8jebgj716mqgsy` | 57 | 8.26 | 21.43 | 29.60 | 28.94 | 33.56 |
| `lms-staging_lendings.1.kad6hlzg2zrwpuidx45636kl4` | 57 | 4.08 | 9.57 | 36.89 | 311.91 | 314.10 |
| `lms-staging_mongo-books.1.sgihg6g3fxfcvnyqnleumg9sc` | 57 | 9.07 | 57.30 | 96.15 | 231.85 | 339.10 |
| `lms-staging_postgres-books.1.5m6n02zy1yfbzg4k5r5waxy0q` | 57 | 2.63 | 12.48 | 18.92 | 55.42 | 59.09 |
| `lms-staging_postgres-lendings.1.hczkdgz4a8xax1kpgdjn4j7ao` | 57 | 2.56 | 11.64 | 31.70 | 52.16 | 55.25 |
| `lms-staging_postgres-readers.1.nxl8f8ecrxmyt7dnbw11qv62d` | 57 | 2.41 | 12.11 | 18.25 | 54.69 | 55.87 |
| `lms-staging_postgres-users.1.pwlgtfh8ooweg1lfu6tur8vlp` | 57 | 2.46 | 11.52 | 26.07 | 55.45 | 57.70 |
| `lms-staging_rabbitmq.1.6rypr2uoy7bha9igl4k14s91r` | 57 | 23.37 | 175.12 | 225.33 | 144.31 | 199.40 |
| `lms-staging_readers.1.z0upmye5c8woy8wcres9x6l1o` | 57 | 3.64 | 10.31 | 42.02 | 306.27 | 308.40 |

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
| `lms-authnusers_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 35.87 | 92.25 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 25.29 | 62.20 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 20.26 | 46.25 |
| `lms-lendings_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 22.32 | 47.00 |
| `lms-readers_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 25.82 | 61.25 |
