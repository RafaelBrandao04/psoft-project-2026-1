# Resumo de Execução — `20261228-205525_health-rollback_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `health-rollback` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:55:25Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2009 | 11.99 | 7.47 | 124.52 | 157.25 | 182.11 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2009`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 168 | 168 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 99.6 | events.csv |
| TTR | 104.8 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:56:33.858Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB and reports it in its readiness |
| `2026-12-28T20:58:13.464Z` | `fault_detected` | Swarm failed the health check policy and started the rollback |
| `2026-12-28T20:58:18.669Z` | `recovered` | rollback_completed, previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 78 | 2.42 | 4.35 | 4.60 | 50.15 | 61.17 |
| `lmsavail_authnusers.1.yetoke5xbbvungzitzyw5s67l` | 79 | 7.15 | 15.86 | 19.89 | 282.82 | 288.60 |
| `lmsavail_authnusers.2.mqex6ft5292qfsfdny1933u6r` | 79 | 8.34 | 16.48 | 17.99 | 296.07 | 301.30 |
| `lmsavail_books-command.1.5o7wzp4h5lvbcleguc5yh0jx4` | 79 | 2.00 | 5.63 | 6.51 | 318.74 | 320.20 |
| `lmsavail_books-command.2.l952i4unv130qsinsd634gf6p` | 79 | 1.89 | 5.46 | 6.19 | 322.69 | 324.20 |
| `lmsavail_books-query.1.hhnf2hkobtfesxb0ii486ehl6` | 79 | 3.18 | 7.47 | 8.98 | 235.31 | 240.10 |
| `lmsavail_books-query.2.5wlkk584my9cuh1ybe7vd9p5q` | 46 | 14.47 | 118.25 | 137.39 | 222.49 | 237.00 |
| `lmsavail_books-query.2.t19dqsvllhrbiq5bzgazafg5s` | 79 | 3.01 | 6.76 | 9.01 | 234.16 | 239.40 |
| `lmsavail_mongo.1.n5rqwihq4kr8pnjmrri5fge2y` | 79 | 3.80 | 5.70 | 79.88 | 103.29 | 109.00 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 79 | 2.38 | 8.23 | 12.97 | 243.27 | 244.40 |
| `lmsavail_rabbitmq.1.k3gjuk0cft0jot3jmrraff8yw` | 79 | 6.18 | 5.90 | 277.45 | 167.11 | 173.20 |
| `lmsavail_readers.1.ed8rl8p4t0d7w2ysbbu9n2q2i` | 79 | 1.85 | 5.24 | 5.81 | 301.44 | 306.50 |
| `lmsavail_readers.2.4v80d7stzege7cdzmp36n9ygr` | 79 | 1.91 | 5.34 | 9.46 | 277.27 | 283.60 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 79 | 4.82 | 12.28 | 15.99 | 58.57 | 69.91 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 79 | 2–2 | 2–2 |
| `lmsavail_books-command` | 79 | 2–2 | 2–2 |
| `lmsavail_books-query` | 79 | 2–2 | 2–2 |
| `lmsavail_mongo` | 79 | 1–1 | 1–1 |
| `lmsavail_postgres` | 79 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 79 | 1–1 | 1–1 |
| `lmsavail_readers` | 79 | 2–2 | 2–2 |
| `lmsavail_traefik` | 79 | 1–1 | 1–1 |
