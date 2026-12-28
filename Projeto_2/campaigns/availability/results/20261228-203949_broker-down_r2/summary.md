# Resumo de Execução — `20261228-203949_broker-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `broker-down` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:39:49Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1439 | 11.96 | 7.77 | 124.67 | 142.87 | 185.13 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1439`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 120 | 120 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | n/a | sem falha observada |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:40:57.725Z` | `fault_injected` | RabbitMQ killed and kept down for 40 s |
| `2026-12-28T20:41:03.335Z` | `saga_requested` | RF1 consolidation accepted without broker: HTTP 202 |
| `2026-12-28T20:41:37.664Z` | `dependency_returning` | rabbitmq started again (1 replica(s)) |
| `2026-12-28T20:41:52.178Z` | `dependency_back` | rabbitmq healthy |
| `2026-12-28T20:41:54.771Z` | `saga_finished` | RF1 consolidation COMPLETED |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 55 | 2.34 | 4.30 | 5.12 | 35.98 | 43.28 |
| `lmsavail_authnusers.1.yetoke5xbbvungzitzyw5s67l` | 57 | 8.06 | 16.46 | 26.51 | 281.96 | 287.50 |
| `lmsavail_authnusers.2.mqex6ft5292qfsfdny1933u6r` | 57 | 7.52 | 15.78 | 16.40 | 301.62 | 307.40 |
| `lmsavail_books-command.1.5o7wzp4h5lvbcleguc5yh0jx4` | 57 | 2.36 | 6.16 | 7.17 | 309.86 | 317.70 |
| `lmsavail_books-command.2.l952i4unv130qsinsd634gf6p` | 57 | 2.40 | 6.21 | 6.78 | 315.46 | 322.10 |
| `lmsavail_books-query.1.hhnf2hkobtfesxb0ii486ehl6` | 57 | 2.95 | 6.08 | 7.16 | 229.69 | 231.80 |
| `lmsavail_books-query.2.t19dqsvllhrbiq5bzgazafg5s` | 57 | 2.93 | 6.19 | 8.33 | 229.23 | 232.50 |
| `lmsavail_mongo.1.w0tq6nrcxfxgh5wg2sii2gg10` | 57 | 2.76 | 5.26 | 5.78 | 99.49 | 104.60 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 57 | 2.62 | 7.21 | 24.24 | 197.22 | 201.10 |
| `lmsavail_rabbitmq.1.6i2w8a1kpr362krjpvq638y77` | 14 | 4.03 | 5.45 | 6.20 | 157.45 | 158.10 |
| `lmsavail_rabbitmq.1.k3gjuk0cft0jot3jmrraff8yw` | 23 | 27.31 | 102.99 | 109.94 | 157.05 | 184.50 |
| `lmsavail_readers.1.ed8rl8p4t0d7w2ysbbu9n2q2i` | 57 | 2.65 | 5.88 | 6.96 | 307.01 | 311.40 |
| `lmsavail_readers.2.4v80d7stzege7cdzmp36n9ygr` | 57 | 2.44 | 5.52 | 11.68 | 275.19 | 280.60 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 57 | 4.56 | 10.51 | 12.39 | 57.55 | 61.80 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 57 | 2–2 | 2–2 |
| `lmsavail_books-command` | 57 | 2–2 | 2–2 |
| `lmsavail_books-query` | 57 | 2–2 | 2–2 |
| `lmsavail_mongo` | 57 | 1–1 | 1–1 |
| `lmsavail_postgres` | 57 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 57 | 0–1 | 0–1 |
| `lmsavail_readers` | 57 | 2–2 | 2–2 |
| `lmsavail_traefik` | 57 | 1–1 | 1–1 |
