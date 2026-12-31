# Resumo de Execução — `20261231-015208_staging-staircase-warm_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-staircase-warm` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T01:52:08Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`True`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 30246 | 118.53 | 164.48 | 14297.63 | 35453.06 | 40453.00 | 2.704 | 97.296 | 97.30 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=29428`, `4xx=0`, `5xx=818`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 97.296 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 1167 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 256 | 142 | 55.469 | 62 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.anvh3nzn39puqzzmjrwde0n8r` | 78 | 87.80 | 108.93 | 113.89 | 373.09 | 433.90 |
| `lms-staging_authnusers.2.rc8fsd67wx0sbsdz0lrp06751` | 78 | 87.54 | 108.70 | 116.09 | 372.04 | 439.60 |
| `lms-staging_books-command.1.zdahj9f59r2725adn88dw5imh` | 78 | 11.75 | 28.53 | 59.63 | 372.93 | 379.10 |
| `lms-staging_books-command.2.y3a36550nh68bxr2nxy450nmb` | 78 | 14.19 | 31.56 | 58.75 | 371.70 | 378.70 |
| `lms-staging_books-query.1.i4gwdxm6xn5gvvjhim9cghtha` | 78 | 51.84 | 96.15 | 102.00 | 307.83 | 321.80 |
| `lms-staging_books-query.2.bh3owi0lc04toi6grj23m4jd3` | 78 | 51.80 | 92.26 | 101.96 | 306.63 | 318.70 |
| `lms-staging_gateway.1.x6zdvsndx9nmsclystpis9uc8` | 78 | 19.77 | 38.00 | 47.13 | 79.13 | 128.00 |
| `lms-staging_gateway.2.p9g9hb4n5xtth1srvaqac9pdq` | 78 | 20.40 | 36.20 | 49.47 | 78.09 | 127.90 |
| `lms-staging_lendings.1.w2wkiuqa4e81z2co0p8miwm22` | 78 | 7.68 | 18.93 | 53.91 | 320.34 | 324.40 |
| `lms-staging_lendings.2.km3mrj8hs5c3zo41s9n2rehpp` | 78 | 9.43 | 20.62 | 64.63 | 311.48 | 316.90 |
| `lms-staging_mongo-books.1.4fh9nj7gzn21lfn3mj8v35j73` | 78 | 23.60 | 67.51 | 93.17 | 209.34 | 304.50 |
| `lms-staging_postgres-books.1.d6fig7asl46i128l4u79tnizt` | 78 | 4.66 | 17.57 | 19.88 | 75.47 | 79.73 |
| `lms-staging_postgres-lendings.1.sygkbfchi4xj6volo8hxqx6h3` | 78 | 4.55 | 15.94 | 22.25 | 68.69 | 72.59 |
| `lms-staging_postgres-readers.1.3kfzyrorkpa01oqj19d0ljz7r` | 78 | 3.47 | 14.16 | 18.12 | 73.20 | 76.06 |
| `lms-staging_postgres-users.1.j9r8bthctm1r13gighdse59is` | 78 | 4.53 | 16.45 | 30.01 | 75.87 | 79.62 |
| `lms-staging_rabbitmq.1.yr5ryallnvj7emfghxwn5thdt` | 78 | 23.47 | 109.69 | 212.58 | 151.35 | 199.50 |
| `lms-staging_readers.1.mnybzdtdbnoaf2zd0uqr8wqyc` | 78 | 5.90 | 14.49 | 44.16 | 320.53 | 324.80 |
| `lms-staging_readers.2.uy9269ktsqm9680c45l3knjm8` | 78 | 6.08 | 14.16 | 67.12 | 315.88 | 316.80 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 78 | 2–2 | 2–2 |
| `lms-staging_books-command` | 78 | 2–2 | 2–2 |
| `lms-staging_books-query` | 78 | 2–2 | 2–2 |
| `lms-staging_gateway` | 78 | 2–2 | 2–2 |
| `lms-staging_lendings` | 78 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 78 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 78 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 78 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 78 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 78 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 78 | 1–1 | 1–1 |
| `lms-staging_readers` | 78 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 130 | 105 | 80.77 | 584.98 | 2016.00 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 130 | 113 | 86.92 | 513.91 | 2016.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 131 | 131 | 100.00 | 47.22 | 124.50 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 131 | 131 | 100.00 | 44.49 | 109.00 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 130 | 130 | 100.00 | 90.36 | 313.60 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 130 | 130 | 100.00 | 125.56 | 523.80 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 130 | 130 | 100.00 | 55.35 | 125.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 130 | 130 | 100.00 | 56.67 | 125.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 130 | 130 | 100.00 | 46.58 | 125.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 130 | 130 | 100.00 | 52.90 | 125.00 |
