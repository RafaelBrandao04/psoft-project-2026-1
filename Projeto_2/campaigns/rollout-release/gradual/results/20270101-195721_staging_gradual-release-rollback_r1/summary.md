# Resumo de Execução — `20270101-195722_gradual-release_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T19:57:22Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1351 | 9.75 | 7.51 | 16.87 | 28.30 | 81.21 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1351`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 136 | 136 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:58:21.385Z` | `stage_changed` | pct=0 |
| `2027-01-01T19:58:52.122Z` | `stage_changed` | pct=10 |
| `2027-01-01T19:59:23.505Z` | `stage_changed` | pct=25 |
| `2027-01-01T19:59:54.367Z` | `rollback_triggered` | gate_breach_at_25 |
| `2027-01-01T19:59:54.991Z` | `rollback_applied` | enabled=false pct=0 |
| `2027-01-01T19:59:57.989Z` | `rollback_verified` | cohort=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging-probe` | 63 | 0.78 | 1.52 | 2.50 | 19.22 | 20.73 |
| `lms-staging_authnusers.1.96bmz8zifuq5araztwekr1nqy` | 63 | 10.90 | 37.73 | 77.79 | 345.68 | 350.60 |
| `lms-staging_authnusers.2.lgj5pn2oqmnvzgfybawl0p7oo` | 63 | 9.73 | 22.32 | 61.25 | 342.80 | 350.20 |
| `lms-staging_books-command.1.wuvt6aeavl3kce5iqfar0iqc0` | 63 | 2.94 | 7.87 | 8.70 | 354.71 | 356.40 |
| `lms-staging_books-command.2.tmk64cgixu9axv22bi6t55p6o` | 63 | 3.16 | 8.12 | 14.78 | 355.79 | 358.00 |
| `lms-staging_books-query.1.ibcceib6pfe9l1cqz89wgv9os` | 63 | 2.15 | 6.72 | 15.52 | 266.01 | 267.30 |
| `lms-staging_books-query.2.jj42zgh8jdjd8kn6wgn23wug0` | 63 | 2.84 | 10.27 | 19.94 | 263.38 | 265.30 |
| `lms-staging_gateway.1.63m1g2k88ecdnntku92br6s7d` | 63 | 4.51 | 12.78 | 30.55 | 27.02 | 28.97 |
| `lms-staging_gateway.2.12haonfl8ykps0i55fxq01ki9` | 63 | 4.37 | 15.15 | 17.67 | 27.49 | 37.77 |
| `lms-staging_lendings.1.5176ysrm12suppyyqrvekotst` | 63 | 3.09 | 7.94 | 19.52 | 302.65 | 304.80 |
| `lms-staging_lendings.2.adb5kpwmt2811ik5og8i7rnwg` | 63 | 2.53 | 6.93 | 10.91 | 310.36 | 311.20 |
| `lms-staging_mongo-books.1.yek9fuyu8d86jmnf1lkype4c8` | 63 | 4.80 | 25.84 | 68.49 | 184.38 | 294.80 |
| `lms-staging_postgres-books.1.2tf7g0fc2kum3q4gvrinsle12` | 63 | 1.78 | 7.12 | 12.36 | 62.82 | 65.56 |
| `lms-staging_postgres-lendings.1.z20o2aqaqdidlrxv3qjd0wglw` | 63 | 1.92 | 8.12 | 15.30 | 56.26 | 59.60 |
| `lms-staging_postgres-readers.1.0vpelmqcixa5fkqbeze09fu41` | 63 | 2.00 | 8.35 | 14.24 | 59.95 | 61.92 |
| `lms-staging_postgres-users.1.wkji9d8svzhooit2kms50latn` | 63 | 2.57 | 7.20 | 20.34 | 57.82 | 58.56 |
| `lms-staging_rabbitmq.1.rm5pxqnoadlpofp3r8qe1v2hp` | 63 | 19.22 | 192.29 | 265.83 | 136.42 | 194.30 |
| `lms-staging_readers.1.dlttrjqwny2yc4fi8urn2e0dq` | 63 | 3.19 | 9.41 | 11.35 | 315.96 | 317.70 |
| `lms-staging_readers.2.vci83dogqcz8rn3j4o96o7l3x` | 63 | 2.62 | 6.71 | 7.34 | 314.44 | 316.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 63 | 2–2 | 2–2 |
| `lms-staging_books-command` | 63 | 2–2 | 2–2 |
| `lms-staging_books-query` | 63 | 2–2 | 2–2 |
| `lms-staging_gateway` | 63 | 2–2 | 2–2 |
| `lms-staging_lendings` | 63 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 63 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 63 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 63 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 63 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 63 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 63 | 1–1 | 1–1 |
| `lms-staging_readers` | 63 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `users_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 138 | 138 | 100.00 | 15.58 | 32.00 |
| `users_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 138 | 138 | 100.00 | 16.98 | 32.00 |
