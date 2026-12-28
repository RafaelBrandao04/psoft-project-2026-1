# Resumo de Execução — `20261228-182730_health-rollback-before_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `health-rollback-before` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:27:30Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 3399 | 11.99 | 8.13 | 124.70 | 140.33 | 301.61 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=3399`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 284 | 284 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 215.7 | events.csv |
| TTR | 220.8 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:28:38.440Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB and reports it in its readiness |
| `2026-12-28T18:32:14.128Z` | `fault_detected` | Swarm failed the health check policy and started the rollback |
| `2026-12-28T18:32:19.278Z` | `recovered` | rollback_completed, previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 132 | 2.24 | 3.98 | 5.58 | 53.80 | 69.69 |
| `lmsavail_authnusers.1.i14pag3lhcbcnl5apg69k094r` | 133 | 8.10 | 16.82 | 17.99 | 291.02 | 305.00 |
| `lmsavail_authnusers.2.7go81cxca62cqp9ssc8uo1kkp` | 133 | 7.79 | 16.66 | 40.21 | 266.02 | 269.70 |
| `lmsavail_books-command.1.t83m05ge0h5qbumwjdmmm7cti` | 133 | 2.44 | 6.69 | 8.22 | 306.14 | 311.80 |
| `lmsavail_books-command.2.3orp7ww9353c4v2ghktrx2oyn` | 133 | 2.79 | 6.43 | 28.24 | 326.64 | 335.50 |
| `lmsavail_books-query.1.o7pei0xijlfx3xd6kllz6tqf7` | 133 | 3.58 | 7.29 | 22.57 | 235.63 | 241.70 |
| `lmsavail_books-query.1.ugg7diq1hqvt74fodxvfj8vmo` | 51 | 12.94 | 116.29 | 147.81 | 223.09 | 235.30 |
| `lmsavail_books-query.1.v77y4u8vaqgk5az8m5oh09598` | 48 | 13.71 | 112.36 | 139.66 | 218.37 | 230.20 |
| `lmsavail_books-query.2.4g7ljsjrm3uacae6uf8ejt273` | 133 | 3.22 | 6.83 | 7.77 | 230.42 | 236.20 |
| `lmsavail_books-query.2.uh83tq7vrncvx5ed8c28ueo64` | 48 | 13.49 | 112.86 | 137.02 | 217.00 | 226.90 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 133 | 2.99 | 5.22 | 9.84 | 115.96 | 133.00 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 133 | 2.50 | 8.14 | 10.42 | 163.90 | 170.00 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 133 | 4.06 | 4.90 | 213.15 | 146.21 | 151.20 |
| `lmsavail_readers.1.iy7g4fe0gkrx6nkw52b8jy0y8` | 133 | 2.52 | 6.15 | 23.21 | 266.15 | 273.60 |
| `lmsavail_readers.2.8km5qg8e9pqt2bhyg9ayp8g5q` | 133 | 2.43 | 5.71 | 8.65 | 296.97 | 322.00 |
| `lmsavail_traefik.1.q5dy2mpo9myaq5bzfimou0vui` | 133 | 4.08 | 11.24 | 14.78 | 72.68 | 85.57 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 133 | 2–2 | 2–2 |
| `lmsavail_books-command` | 133 | 2–2 | 2–2 |
| `lmsavail_books-query` | 133 | 2–2 | 2–2 |
| `lmsavail_mongo` | 133 | 1–1 | 1–1 |
| `lmsavail_postgres` | 133 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 133 | 1–1 | 1–1 |
| `lmsavail_readers` | 133 | 2–2 | 2–2 |
| `lmsavail_traefik` | 133 | 1–1 | 1–1 |
