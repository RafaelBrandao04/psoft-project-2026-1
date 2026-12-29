# Resumo de Execução — `20261229-003454_gradual-release_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T00:34:54Z` |
| Commit / Branch | `c9cf7462f642` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1351 | 9.78 | 9.82 | 20.20 | 31.30 | 68.98 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1351`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 136 | 136 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T00:36:01.163Z` | `stage_changed` | pct=0 |
| `2026-12-29T00:36:33.225Z` | `stage_changed` | pct=10 |
| `2026-12-29T00:37:05.813Z` | `stage_changed` | pct=25 |
| `2026-12-29T00:37:37.266Z` | `rollback_triggered` | gate_breach_at_25 |
| `2026-12-29T00:37:38.506Z` | `rollback_applied` | enabled=false pct=0 |
| `2026-12-29T00:37:42.517Z` | `rollback_verified` | cohort=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging-probe` | 62 | 1.14 | 1.56 | 9.46 | 23.08 | 25.54 |
| `lms-staging_authnusers.1.oyxk4citkwle4mi0iodaowhd0` | 62 | 11.11 | 25.17 | 68.84 | 351.07 | 353.90 |
| `lms-staging_authnusers.2.7s3orqz0sut2e8bjrjva0r9ag` | 62 | 12.52 | 34.55 | 43.41 | 346.44 | 354.50 |
| `lms-staging_books-command.1.0ckawp7l524wcqc6rge5meecb` | 62 | 2.90 | 8.10 | 23.68 | 352.06 | 353.80 |
| `lms-staging_books-command.2.ly9crhxeahwrtn74bprpl4p8s` | 62 | 2.59 | 7.78 | 10.87 | 356.85 | 358.60 |
| `lms-staging_books-query.1.0f9ogsanhujvmgsjzrci2380b` | 62 | 1.96 | 7.15 | 8.75 | 275.16 | 276.60 |
| `lms-staging_books-query.2.mssgfurs7s03hfkmeienhnfe6` | 62 | 1.78 | 5.27 | 11.09 | 269.98 | 271.50 |
| `lms-staging_gateway.1.3rnhjjzc737q2lqts8hudjhl1` | 62 | 5.07 | 14.21 | 21.77 | 26.23 | 37.53 |
| `lms-staging_gateway.2.2qhjumx6cihtxisknrzzmxmf7` | 62 | 5.07 | 14.93 | 22.79 | 26.51 | 29.12 |
| `lms-staging_lendings.1.mmg77otl4kxzjgq492gspo19f` | 62 | 3.44 | 9.27 | 40.94 | 301.87 | 306.40 |
| `lms-staging_lendings.2.8g7z4tnp1amryco9tj2w8fhn6` | 62 | 2.86 | 8.88 | 33.34 | 294.29 | 295.60 |
| `lms-staging_mongo-books.1.wkarm1ywruleie9gpiw4cj764` | 62 | 8.25 | 68.87 | 111.23 | 200.15 | 312.30 |
| `lms-staging_postgres-books.1.lbdb1jhcioysmji00alaut8ek` | 62 | 2.70 | 12.07 | 14.66 | 72.78 | 75.36 |
| `lms-staging_postgres-lendings.1.k2q99yquozp9aakdy0qhpz787` | 62 | 2.50 | 11.14 | 16.44 | 69.28 | 71.41 |
| `lms-staging_postgres-readers.1.rpth8urer3njuv5grqir8fnjj` | 62 | 2.16 | 10.89 | 13.32 | 73.02 | 75.05 |
| `lms-staging_postgres-users.1.2ahluibx5nknjfd00g9qrwl7c` | 62 | 3.69 | 12.22 | 14.23 | 71.29 | 74.36 |
| `lms-staging_rabbitmq.1.bsd17voxc6wyq9r47fpgg5l5k` | 62 | 24.48 | 221.97 | 273.29 | 148.50 | 204.20 |
| `lms-staging_readers.1.tksesailbsdyb5x7oblrojnxf` | 62 | 3.32 | 10.21 | 20.74 | 315.89 | 317.30 |
| `lms-staging_readers.2.i5s3ipj6dj57g249jkx41b1jn` | 62 | 3.21 | 9.18 | 23.62 | 320.44 | 323.00 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 62 | 2–2 | 2–2 |
| `lms-staging_books-command` | 62 | 2–2 | 2–2 |
| `lms-staging_books-query` | 62 | 2–2 | 2–2 |
| `lms-staging_gateway` | 62 | 2–2 | 2–2 |
| `lms-staging_lendings` | 62 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 62 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 62 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 62 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 62 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 62 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 62 | 1–1 | 1–1 |
| `lms-staging_readers` | 62 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `users_1` | `http://127.0.0.1:8305/actuator/health/readiness` | 137 | 137 | 100.00 | 15.55 | 32.00 |
| `users_2` | `http://127.0.0.1:8306/actuator/health/readiness` | 137 | 137 | 100.00 | 15.99 | 47.00 |
