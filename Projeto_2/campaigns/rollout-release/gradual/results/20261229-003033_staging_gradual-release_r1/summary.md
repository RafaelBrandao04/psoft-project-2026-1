# Resumo de Execução — `20261229-003035_gradual-release_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T00:30:35Z` |
| Commit / Branch | `c9cf7462f642` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1651 | 9.78 | 11.38 | 32.36 | 61.51 | 139.12 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1651`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 166 | 166 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T00:32:08.302Z` | `stage_changed` | pct=0 |
| `2026-12-29T00:32:40.003Z` | `stage_changed` | pct=10 |
| `2026-12-29T00:33:11.509Z` | `stage_changed` | pct=25 |
| `2026-12-29T00:33:42.849Z` | `stage_changed` | pct=50 |
| `2026-12-29T00:34:13.581Z` | `stage_changed` | pct=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging-probe` | 74 | 1.14 | 1.71 | 2.76 | 20.73 | 22.19 |
| `lms-staging_authnusers.1.oyxk4citkwle4mi0iodaowhd0` | 74 | 18.30 | 54.67 | 78.63 | 343.50 | 354.20 |
| `lms-staging_authnusers.2.7s3orqz0sut2e8bjrjva0r9ag` | 74 | 18.80 | 47.93 | 79.94 | 338.55 | 345.60 |
| `lms-staging_books-command.1.0ckawp7l524wcqc6rge5meecb` | 74 | 3.81 | 14.62 | 30.13 | 349.42 | 351.80 |
| `lms-staging_books-command.2.ly9crhxeahwrtn74bprpl4p8s` | 74 | 3.70 | 13.04 | 31.57 | 354.84 | 357.70 |
| `lms-staging_books-query.1.0f9ogsanhujvmgsjzrci2380b` | 74 | 2.12 | 8.17 | 13.97 | 273.01 | 274.30 |
| `lms-staging_books-query.2.mssgfurs7s03hfkmeienhnfe6` | 74 | 2.30 | 9.95 | 13.97 | 268.18 | 270.10 |
| `lms-staging_gateway.1.3rnhjjzc737q2lqts8hudjhl1` | 74 | 5.93 | 19.64 | 21.74 | 26.46 | 37.40 |
| `lms-staging_gateway.2.2qhjumx6cihtxisknrzzmxmf7` | 74 | 6.24 | 16.88 | 52.46 | 26.52 | 37.02 |
| `lms-staging_lendings.1.mmg77otl4kxzjgq492gspo19f` | 74 | 3.16 | 11.26 | 17.76 | 300.37 | 302.70 |
| `lms-staging_lendings.2.8g7z4tnp1amryco9tj2w8fhn6` | 74 | 3.27 | 9.05 | 12.87 | 292.52 | 293.80 |
| `lms-staging_mongo-books.1.wkarm1ywruleie9gpiw4cj764` | 74 | 7.45 | 57.20 | 98.51 | 199.00 | 307.90 |
| `lms-staging_postgres-books.1.lbdb1jhcioysmji00alaut8ek` | 74 | 2.36 | 13.42 | 16.70 | 72.70 | 73.18 |
| `lms-staging_postgres-lendings.1.k2q99yquozp9aakdy0qhpz787` | 74 | 2.62 | 12.47 | 21.80 | 69.16 | 71.92 |
| `lms-staging_postgres-readers.1.rpth8urer3njuv5grqir8fnjj` | 74 | 2.81 | 12.56 | 23.80 | 73.17 | 76.70 |
| `lms-staging_postgres-users.1.2ahluibx5nknjfd00g9qrwl7c` | 74 | 3.96 | 14.88 | 26.23 | 71.14 | 74.50 |
| `lms-staging_rabbitmq.1.bsd17voxc6wyq9r47fpgg5l5k` | 74 | 21.98 | 170.90 | 302.09 | 147.58 | 201.90 |
| `lms-staging_readers.1.tksesailbsdyb5x7oblrojnxf` | 74 | 3.46 | 11.25 | 34.80 | 313.49 | 315.50 |
| `lms-staging_readers.2.i5s3ipj6dj57g249jkx41b1jn` | 74 | 3.76 | 12.00 | 35.51 | 318.42 | 320.10 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 74 | 2–2 | 2–2 |
| `lms-staging_books-command` | 74 | 2–2 | 2–2 |
| `lms-staging_books-query` | 74 | 2–2 | 2–2 |
| `lms-staging_gateway` | 74 | 2–2 | 2–2 |
| `lms-staging_lendings` | 74 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 74 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 74 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 74 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 74 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 74 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 74 | 1–1 | 1–1 |
| `lms-staging_readers` | 74 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `users_1` | `http://127.0.0.1:8305/actuator/health/readiness` | 167 | 167 | 100.00 | 17.05 | 32.00 |
| `users_2` | `http://127.0.0.1:8306/actuator/health/readiness` | 167 | 167 | 100.00 | 18.45 | 32.00 |
