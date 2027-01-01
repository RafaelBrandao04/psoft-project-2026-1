# Resumo de Execução — `20270101-195251_gradual-release_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T19:52:51Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1650 | 9.82 | 9.29 | 25.19 | 49.36 | 127.42 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1650`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 166 | 166 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:54:07.381Z` | `stage_changed` | pct=0 |
| `2027-01-01T19:54:38.585Z` | `stage_changed` | pct=10 |
| `2027-01-01T19:55:09.413Z` | `stage_changed` | pct=25 |
| `2027-01-01T19:55:40.951Z` | `stage_changed` | pct=50 |
| `2027-01-01T19:56:11.720Z` | `stage_changed` | pct=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging-probe` | 76 | 0.82 | 1.29 | 2.16 | 17.49 | 19.94 |
| `lms-staging_authnusers.1.96bmz8zifuq5araztwekr1nqy` | 76 | 14.57 | 44.18 | 74.87 | 336.51 | 346.10 |
| `lms-staging_authnusers.2.lgj5pn2oqmnvzgfybawl0p7oo` | 76 | 14.67 | 40.54 | 75.69 | 333.85 | 340.10 |
| `lms-staging_books-command.1.wuvt6aeavl3kce5iqfar0iqc0` | 76 | 3.69 | 9.74 | 30.51 | 351.12 | 353.60 |
| `lms-staging_books-command.2.tmk64cgixu9axv22bi6t55p6o` | 76 | 3.31 | 10.18 | 40.60 | 352.16 | 355.20 |
| `lms-staging_books-query.1.ibcceib6pfe9l1cqz89wgv9os` | 76 | 2.26 | 7.10 | 8.03 | 263.39 | 267.00 |
| `lms-staging_books-query.2.jj42zgh8jdjd8kn6wgn23wug0` | 76 | 2.08 | 5.49 | 18.05 | 260.61 | 262.80 |
| `lms-staging_gateway.1.63m1g2k88ecdnntku92br6s7d` | 76 | 5.03 | 14.42 | 24.93 | 24.76 | 32.65 |
| `lms-staging_gateway.2.12haonfl8ykps0i55fxq01ki9` | 76 | 4.56 | 10.62 | 27.18 | 24.75 | 26.37 |
| `lms-staging_lendings.1.5176ysrm12suppyyqrvekotst` | 76 | 3.12 | 8.79 | 19.81 | 299.89 | 301.80 |
| `lms-staging_lendings.2.adb5kpwmt2811ik5og8i7rnwg` | 76 | 2.55 | 6.14 | 11.91 | 306.11 | 308.40 |
| `lms-staging_mongo-books.1.yek9fuyu8d86jmnf1lkype4c8` | 76 | 4.50 | 36.85 | 56.89 | 184.62 | 293.10 |
| `lms-staging_postgres-books.1.2tf7g0fc2kum3q4gvrinsle12` | 76 | 1.81 | 7.63 | 17.87 | 62.78 | 64.56 |
| `lms-staging_postgres-lendings.1.z20o2aqaqdidlrxv3qjd0wglw` | 76 | 2.03 | 10.57 | 18.46 | 56.17 | 58.37 |
| `lms-staging_postgres-readers.1.0vpelmqcixa5fkqbeze09fu41` | 76 | 1.75 | 8.24 | 10.60 | 59.91 | 62.00 |
| `lms-staging_postgres-users.1.wkji9d8svzhooit2kms50latn` | 76 | 2.56 | 8.21 | 18.23 | 57.66 | 58.44 |
| `lms-staging_rabbitmq.1.rm5pxqnoadlpofp3r8qe1v2hp` | 76 | 18.38 | 150.36 | 227.05 | 135.81 | 189.10 |
| `lms-staging_readers.1.dlttrjqwny2yc4fi8urn2e0dq` | 76 | 3.52 | 10.46 | 19.34 | 313.00 | 315.20 |
| `lms-staging_readers.2.vci83dogqcz8rn3j4o96o7l3x` | 76 | 3.22 | 9.06 | 12.51 | 311.51 | 314.00 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 76 | 2–2 | 2–2 |
| `lms-staging_books-command` | 76 | 2–2 | 2–2 |
| `lms-staging_books-query` | 76 | 2–2 | 2–2 |
| `lms-staging_gateway` | 76 | 2–2 | 2–2 |
| `lms-staging_lendings` | 76 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 76 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 76 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 76 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 76 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 76 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 76 | 1–1 | 1–1 |
| `lms-staging_readers` | 76 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `users_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 168 | 168 | 100.00 | 14.24 | 31.00 |
| `users_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 168 | 168 | 100.00 | 16.11 | 32.00 |
