# Resumo de Execução — `20270101-201316_gradual-release_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T20:13:16Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1350 | 9.85 | 5.96 | 10.33 | 16.66 | 26.81 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1350`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 136 | 136 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T20:14:15.518Z` | `stage_changed` | pct=0 |
| `2027-01-01T20:14:46.210Z` | `stage_changed` | pct=10 |
| `2027-01-01T20:15:17.840Z` | `stage_changed` | pct=25 |
| `2027-01-01T20:15:48.185Z` | `rollback_triggered` | gate_breach_at_25 |
| `2027-01-01T20:15:48.898Z` | `rollback_applied` | enabled=false pct=0 |
| `2027-01-01T20:15:51.855Z` | `rollback_verified` | cohort=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging-probe` | 64 | 0.63 | 1.25 | 1.42 | 22.74 | 24.06 |
| `lms-staging_authnusers.1.96bmz8zifuq5araztwekr1nqy` | 64 | 4.26 | 11.46 | 15.64 | 352.56 | 353.40 |
| `lms-staging_authnusers.2.lgj5pn2oqmnvzgfybawl0p7oo` | 64 | 4.76 | 11.12 | 39.09 | 349.62 | 350.60 |
| `lms-staging_books-command.1.wuvt6aeavl3kce5iqfar0iqc0` | 64 | 1.68 | 4.28 | 11.17 | 359.12 | 361.50 |
| `lms-staging_books-command.2.tmk64cgixu9axv22bi6t55p6o` | 64 | 1.95 | 4.41 | 12.50 | 360.47 | 361.80 |
| `lms-staging_books-query.1.ibcceib6pfe9l1cqz89wgv9os` | 64 | 1.46 | 4.55 | 6.23 | 270.26 | 271.00 |
| `lms-staging_books-query.2.jj42zgh8jdjd8kn6wgn23wug0` | 64 | 1.38 | 4.07 | 4.96 | 267.67 | 269.40 |
| `lms-staging_gateway.1.63m1g2k88ecdnntku92br6s7d` | 64 | 3.67 | 9.82 | 13.25 | 27.45 | 37.85 |
| `lms-staging_gateway.2.12haonfl8ykps0i55fxq01ki9` | 64 | 4.13 | 11.69 | 14.12 | 27.77 | 37.46 |
| `lms-staging_lendings.1.5176ysrm12suppyyqrvekotst` | 64 | 1.73 | 4.81 | 6.62 | 307.13 | 308.10 |
| `lms-staging_lendings.2.adb5kpwmt2811ik5og8i7rnwg` | 64 | 1.63 | 4.28 | 5.10 | 315.02 | 315.80 |
| `lms-staging_mongo-books.1.yek9fuyu8d86jmnf1lkype4c8` | 64 | 5.73 | 51.67 | 81.25 | 180.02 | 293.10 |
| `lms-staging_postgres-books.1.2tf7g0fc2kum3q4gvrinsle12` | 64 | 1.61 | 6.55 | 11.08 | 62.83 | 64.81 |
| `lms-staging_postgres-lendings.1.z20o2aqaqdidlrxv3qjd0wglw` | 64 | 1.63 | 6.36 | 13.84 | 56.27 | 61.11 |
| `lms-staging_postgres-readers.1.0vpelmqcixa5fkqbeze09fu41` | 64 | 1.62 | 7.27 | 9.45 | 59.95 | 61.66 |
| `lms-staging_postgres-users.1.wkji9d8svzhooit2kms50latn` | 64 | 2.50 | 7.24 | 10.91 | 57.94 | 60.94 |
| `lms-staging_rabbitmq.1.rm5pxqnoadlpofp3r8qe1v2hp` | 64 | 18.25 | 181.68 | 213.10 | 138.06 | 194.40 |
| `lms-staging_readers.1.dlttrjqwny2yc4fi8urn2e0dq` | 64 | 1.68 | 4.73 | 5.72 | 320.80 | 322.30 |
| `lms-staging_readers.2.vci83dogqcz8rn3j4o96o7l3x` | 64 | 1.75 | 4.68 | 13.07 | 319.21 | 319.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 64 | 2–2 | 2–2 |
| `lms-staging_books-command` | 64 | 2–2 | 2–2 |
| `lms-staging_books-query` | 64 | 2–2 | 2–2 |
| `lms-staging_gateway` | 64 | 2–2 | 2–2 |
| `lms-staging_lendings` | 64 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 64 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 64 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 64 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 64 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 64 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 64 | 1–1 | 1–1 |
| `lms-staging_readers` | 64 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `users_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 137 | 137 | 100.00 | 13.50 | 31.00 |
| `users_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 137 | 137 | 100.00 | 13.99 | 31.00 |
