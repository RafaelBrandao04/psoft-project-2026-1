# Resumo de Execução — `20270101-200903_gradual-release_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T20:09:03Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1651 | 9.86 | 6.17 | 11.41 | 17.10 | 31.27 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1651`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 166 | 166 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T20:10:01.748Z` | `stage_changed` | pct=0 |
| `2027-01-01T20:10:32.972Z` | `stage_changed` | pct=10 |
| `2027-01-01T20:11:03.616Z` | `stage_changed` | pct=25 |
| `2027-01-01T20:11:35.226Z` | `stage_changed` | pct=50 |
| `2027-01-01T20:12:07.065Z` | `stage_changed` | pct=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging-probe` | 78 | 0.63 | 1.21 | 1.55 | 21.58 | 23.60 |
| `lms-staging_authnusers.1.96bmz8zifuq5araztwekr1nqy` | 78 | 6.79 | 21.00 | 45.31 | 351.79 | 363.00 |
| `lms-staging_authnusers.2.lgj5pn2oqmnvzgfybawl0p7oo` | 78 | 7.16 | 18.44 | 61.19 | 348.37 | 358.50 |
| `lms-staging_books-command.1.wuvt6aeavl3kce5iqfar0iqc0` | 78 | 2.04 | 6.42 | 14.00 | 358.12 | 359.30 |
| `lms-staging_books-command.2.tmk64cgixu9axv22bi6t55p6o` | 78 | 2.12 | 7.16 | 21.21 | 359.41 | 360.40 |
| `lms-staging_books-query.1.ibcceib6pfe9l1cqz89wgv9os` | 78 | 1.95 | 5.50 | 15.23 | 269.59 | 272.70 |
| `lms-staging_books-query.2.jj42zgh8jdjd8kn6wgn23wug0` | 78 | 1.54 | 4.81 | 6.87 | 266.96 | 269.10 |
| `lms-staging_gateway.1.63m1g2k88ecdnntku92br6s7d` | 78 | 3.99 | 9.46 | 15.84 | 27.19 | 34.90 |
| `lms-staging_gateway.2.12haonfl8ykps0i55fxq01ki9` | 78 | 4.38 | 13.15 | 19.76 | 27.32 | 29.31 |
| `lms-staging_lendings.1.5176ysrm12suppyyqrvekotst` | 78 | 2.02 | 5.53 | 6.94 | 306.07 | 309.20 |
| `lms-staging_lendings.2.adb5kpwmt2811ik5og8i7rnwg` | 78 | 2.38 | 5.86 | 22.46 | 313.95 | 314.80 |
| `lms-staging_mongo-books.1.yek9fuyu8d86jmnf1lkype4c8` | 78 | 5.22 | 44.13 | 87.57 | 179.25 | 291.80 |
| `lms-staging_postgres-books.1.2tf7g0fc2kum3q4gvrinsle12` | 78 | 1.68 | 6.90 | 12.78 | 62.83 | 66.71 |
| `lms-staging_postgres-lendings.1.z20o2aqaqdidlrxv3qjd0wglw` | 78 | 1.63 | 7.98 | 9.31 | 56.18 | 56.96 |
| `lms-staging_postgres-readers.1.0vpelmqcixa5fkqbeze09fu41` | 78 | 1.61 | 6.40 | 12.36 | 59.90 | 60.69 |
| `lms-staging_postgres-users.1.wkji9d8svzhooit2kms50latn` | 78 | 2.38 | 7.75 | 11.07 | 57.90 | 61.58 |
| `lms-staging_rabbitmq.1.rm5pxqnoadlpofp3r8qe1v2hp` | 78 | 18.76 | 167.45 | 231.61 | 138.30 | 193.60 |
| `lms-staging_readers.1.dlttrjqwny2yc4fi8urn2e0dq` | 78 | 2.06 | 5.31 | 8.28 | 319.80 | 322.80 |
| `lms-staging_readers.2.vci83dogqcz8rn3j4o96o7l3x` | 78 | 2.08 | 5.77 | 21.17 | 318.09 | 319.50 |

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
| `users_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 167 | 167 | 100.00 | 12.91 | 31.70 |
| `users_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 167 | 167 | 100.00 | 15.27 | 31.00 |
