# Resumo de Execução — `20270101-200106_gradual-release_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T20:01:06Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1651 | 9.86 | 6.78 | 12.71 | 19.65 | 31.49 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1651`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 166 | 166 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T20:02:05.121Z` | `stage_changed` | pct=0 |
| `2027-01-01T20:02:36.900Z` | `stage_changed` | pct=10 |
| `2027-01-01T20:03:07.766Z` | `stage_changed` | pct=25 |
| `2027-01-01T20:03:38.961Z` | `stage_changed` | pct=50 |
| `2027-01-01T20:04:09.222Z` | `stage_changed` | pct=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging-probe` | 78 | 0.70 | 1.22 | 3.88 | 22.30 | 28.12 |
| `lms-staging_authnusers.1.96bmz8zifuq5araztwekr1nqy` | 78 | 8.91 | 22.68 | 95.59 | 348.77 | 352.80 |
| `lms-staging_authnusers.2.lgj5pn2oqmnvzgfybawl0p7oo` | 78 | 8.13 | 19.08 | 55.15 | 344.98 | 346.80 |
| `lms-staging_books-command.1.wuvt6aeavl3kce5iqfar0iqc0` | 78 | 2.13 | 5.22 | 7.72 | 356.25 | 358.20 |
| `lms-staging_books-command.2.tmk64cgixu9axv22bi6t55p6o` | 78 | 2.57 | 6.92 | 19.06 | 357.49 | 361.60 |
| `lms-staging_books-query.1.ibcceib6pfe9l1cqz89wgv9os` | 78 | 1.84 | 5.83 | 19.89 | 267.40 | 268.30 |
| `lms-staging_books-query.2.jj42zgh8jdjd8kn6wgn23wug0` | 78 | 2.00 | 5.59 | 17.06 | 264.95 | 266.30 |
| `lms-staging_gateway.1.63m1g2k88ecdnntku92br6s7d` | 78 | 3.95 | 11.08 | 15.97 | 27.37 | 29.09 |
| `lms-staging_gateway.2.12haonfl8ykps0i55fxq01ki9` | 78 | 4.10 | 11.17 | 15.76 | 27.33 | 33.99 |
| `lms-staging_lendings.1.5176ysrm12suppyyqrvekotst` | 78 | 2.52 | 7.24 | 19.65 | 304.10 | 305.40 |
| `lms-staging_lendings.2.adb5kpwmt2811ik5og8i7rnwg` | 78 | 2.41 | 6.00 | 40.82 | 311.94 | 313.10 |
| `lms-staging_mongo-books.1.yek9fuyu8d86jmnf1lkype4c8` | 78 | 4.78 | 40.10 | 54.89 | 184.79 | 284.40 |
| `lms-staging_postgres-books.1.2tf7g0fc2kum3q4gvrinsle12` | 78 | 1.57 | 5.96 | 14.09 | 62.85 | 65.50 |
| `lms-staging_postgres-lendings.1.z20o2aqaqdidlrxv3qjd0wglw` | 78 | 1.80 | 7.12 | 9.89 | 56.25 | 58.87 |
| `lms-staging_postgres-readers.1.0vpelmqcixa5fkqbeze09fu41` | 78 | 1.72 | 7.92 | 13.07 | 59.96 | 64.29 |
| `lms-staging_postgres-users.1.wkji9d8svzhooit2kms50latn` | 78 | 2.47 | 8.32 | 12.03 | 57.90 | 61.50 |
| `lms-staging_rabbitmq.1.rm5pxqnoadlpofp3r8qe1v2hp` | 78 | 19.21 | 180.86 | 256.80 | 137.82 | 192.70 |
| `lms-staging_readers.1.dlttrjqwny2yc4fi8urn2e0dq` | 78 | 2.54 | 7.04 | 16.99 | 317.58 | 319.60 |
| `lms-staging_readers.2.vci83dogqcz8rn3j4o96o7l3x` | 78 | 2.17 | 4.78 | 20.85 | 316.07 | 319.40 |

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
| `users_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 167 | 167 | 100.00 | 14.39 | 32.00 |
| `users_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 167 | 167 | 100.00 | 14.27 | 31.70 |
