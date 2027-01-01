# Resumo de Execução — `20270101-200520_gradual-release_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T20:05:20Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1351 | 9.82 | 6.59 | 12.29 | 21.04 | 52.79 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1351`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 136 | 136 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T20:06:18.288Z` | `stage_changed` | pct=0 |
| `2027-01-01T20:06:49.241Z` | `stage_changed` | pct=10 |
| `2027-01-01T20:07:20.399Z` | `stage_changed` | pct=25 |
| `2027-01-01T20:07:51.636Z` | `rollback_triggered` | gate_breach_at_25 |
| `2027-01-01T20:07:52.396Z` | `rollback_applied` | enabled=false pct=0 |
| `2027-01-01T20:07:55.455Z` | `rollback_verified` | cohort=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging-probe` | 64 | 0.76 | 1.15 | 2.68 | 23.85 | 28.09 |
| `lms-staging_authnusers.1.96bmz8zifuq5araztwekr1nqy` | 64 | 5.94 | 13.87 | 34.23 | 350.19 | 351.20 |
| `lms-staging_authnusers.2.lgj5pn2oqmnvzgfybawl0p7oo` | 64 | 5.60 | 12.25 | 32.27 | 346.53 | 347.40 |
| `lms-staging_books-command.1.wuvt6aeavl3kce5iqfar0iqc0` | 64 | 2.22 | 5.86 | 17.24 | 356.95 | 358.50 |
| `lms-staging_books-command.2.tmk64cgixu9axv22bi6t55p6o` | 64 | 2.64 | 9.97 | 19.34 | 358.30 | 359.30 |
| `lms-staging_books-query.1.ibcceib6pfe9l1cqz89wgv9os` | 64 | 2.42 | 6.85 | 20.71 | 268.37 | 269.20 |
| `lms-staging_books-query.2.jj42zgh8jdjd8kn6wgn23wug0` | 64 | 2.34 | 6.32 | 22.52 | 265.93 | 266.90 |
| `lms-staging_gateway.1.63m1g2k88ecdnntku92br6s7d` | 64 | 4.03 | 12.91 | 14.30 | 27.35 | 32.64 |
| `lms-staging_gateway.2.12haonfl8ykps0i55fxq01ki9` | 64 | 4.05 | 12.67 | 13.88 | 27.67 | 34.03 |
| `lms-staging_lendings.1.5176ysrm12suppyyqrvekotst` | 64 | 2.28 | 5.90 | 13.00 | 304.88 | 305.50 |
| `lms-staging_lendings.2.adb5kpwmt2811ik5og8i7rnwg` | 64 | 2.31 | 5.99 | 12.42 | 312.93 | 315.30 |
| `lms-staging_mongo-books.1.yek9fuyu8d86jmnf1lkype4c8` | 64 | 5.29 | 43.50 | 69.62 | 181.41 | 290.60 |
| `lms-staging_postgres-books.1.2tf7g0fc2kum3q4gvrinsle12` | 64 | 1.54 | 6.63 | 8.46 | 62.78 | 64.33 |
| `lms-staging_postgres-lendings.1.z20o2aqaqdidlrxv3qjd0wglw` | 64 | 1.80 | 9.46 | 13.69 | 56.34 | 60.46 |
| `lms-staging_postgres-readers.1.0vpelmqcixa5fkqbeze09fu41` | 64 | 1.68 | 7.92 | 12.12 | 59.89 | 60.62 |
| `lms-staging_postgres-users.1.wkji9d8svzhooit2kms50latn` | 64 | 2.31 | 6.71 | 10.70 | 57.88 | 58.80 |
| `lms-staging_rabbitmq.1.rm5pxqnoadlpofp3r8qe1v2hp` | 64 | 19.15 | 150.26 | 251.42 | 137.37 | 191.60 |
| `lms-staging_readers.1.dlttrjqwny2yc4fi8urn2e0dq` | 64 | 2.26 | 6.24 | 8.01 | 318.64 | 319.30 |
| `lms-staging_readers.2.vci83dogqcz8rn3j4o96o7l3x` | 64 | 2.31 | 6.52 | 13.12 | 316.88 | 317.50 |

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
| `users_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 137 | 137 | 100.00 | 14.01 | 31.00 |
| `users_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 137 | 137 | 100.00 | 13.18 | 31.00 |
