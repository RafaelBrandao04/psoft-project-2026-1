# Resumo de Execução — `20261228-205202_mongo-empty_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-empty` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:52:02Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1648 | 11.98 | 9.65 | 3006.92 | 3008.80 | 3012.08 | 23.604 | 79.369 | 76.40 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1259`, `4xx=49`, `5xx=340`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 138 | 94 | 68.116 | 44 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.4 | primeira falha observada |
| TTR | 46.4 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:53:09.561Z` | `fault_injected` | MongoDB killed and kept down for 40 s, data volume deleted |
| `2026-12-28T20:53:49.497Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T20:53:53.922Z` | `dependency_back` | mongo healthy |
| `2026-12-28T20:54:24.479Z` | `read_model_rebuilt` | the 6258 books of that moment are in MongoDB |
| `2026-12-28T20:54:24.696Z` | `outbox_drained` | no event waiting for more than 2 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 64 | 2.22 | 3.83 | 4.60 | 40.02 | 48.45 |
| `lmsavail_authnusers.1.yetoke5xbbvungzitzyw5s67l` | 66 | 7.63 | 16.54 | 22.99 | 283.69 | 284.40 |
| `lmsavail_authnusers.2.mqex6ft5292qfsfdny1933u6r` | 66 | 7.89 | 15.39 | 17.46 | 298.60 | 303.40 |
| `lmsavail_books-command.1.5o7wzp4h5lvbcleguc5yh0jx4` | 66 | 15.43 | 94.03 | 104.68 | 320.79 | 324.70 |
| `lmsavail_books-command.2.l952i4unv130qsinsd634gf6p` | 66 | 16.09 | 98.47 | 108.04 | 324.80 | 328.60 |
| `lmsavail_books-query.1.hhnf2hkobtfesxb0ii486ehl6` | 66 | 15.19 | 89.78 | 109.94 | 235.53 | 237.00 |
| `lmsavail_books-query.2.t19dqsvllhrbiq5bzgazafg5s` | 66 | 15.11 | 87.86 | 109.82 | 234.38 | 238.70 |
| `lmsavail_mongo.1.332fe1fux3d3e0hl2cw6w477s` | 15 | 6.08 | 23.18 | 66.88 | 101.47 | 102.40 |
| `lmsavail_mongo.1.n5rqwihq4kr8pnjmrri5fge2y` | 31 | 44.94 | 159.99 | 168.77 | 116.04 | 212.10 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 66 | 14.54 | 83.15 | 90.74 | 242.59 | 250.90 |
| `lmsavail_rabbitmq.1.k3gjuk0cft0jot3jmrraff8yw` | 66 | 19.66 | 101.78 | 267.95 | 173.13 | 207.40 |
| `lmsavail_readers.1.ed8rl8p4t0d7w2ysbbu9n2q2i` | 66 | 2.08 | 5.74 | 8.44 | 305.12 | 310.30 |
| `lmsavail_readers.2.4v80d7stzege7cdzmp36n9ygr` | 66 | 1.71 | 5.03 | 6.53 | 277.72 | 282.60 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 66 | 4.69 | 12.41 | 14.94 | 61.28 | 76.90 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 66 | 2–2 | 2–2 |
| `lmsavail_books-command` | 66 | 2–2 | 2–2 |
| `lmsavail_books-query` | 66 | 2–2 | 2–2 |
| `lmsavail_mongo` | 66 | 0–1 | 0–1 |
| `lmsavail_postgres` | 66 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 66 | 1–1 | 1–1 |
| `lmsavail_readers` | 66 | 2–2 | 2–2 |
| `lmsavail_traefik` | 66 | 1–1 | 1–1 |
