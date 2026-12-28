# Resumo de Execução — `20261228-204849_mongo-empty_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-empty` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:48:49Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1545 | 11.99 | 10.06 | 3007.27 | 3009.20 | 3017.73 | 22.589 | 78.447 | 77.41 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1196`, `4xx=16`, `5xx=333`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 129 | 86 | 66.667 | 43 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.1 | primeira falha observada |
| TTR | 45.1 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:49:55.855Z` | `fault_injected` | MongoDB killed and kept down for 40 s, data volume deleted |
| `2026-12-28T20:50:35.783Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T20:50:40.235Z` | `dependency_back` | mongo healthy |
| `2026-12-28T20:51:02.105Z` | `read_model_rebuilt` | the 6098 books of that moment are in MongoDB |
| `2026-12-28T20:51:02.386Z` | `outbox_drained` | no event waiting for more than 2 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 60 | 2.42 | 4.31 | 5.47 | 39.53 | 54.19 |
| `lmsavail_authnusers.1.yetoke5xbbvungzitzyw5s67l` | 62 | 8.14 | 15.69 | 22.27 | 283.34 | 288.80 |
| `lmsavail_authnusers.2.mqex6ft5292qfsfdny1933u6r` | 62 | 6.99 | 15.38 | 24.48 | 298.29 | 303.30 |
| `lmsavail_books-command.1.5o7wzp4h5lvbcleguc5yh0jx4` | 62 | 16.41 | 98.01 | 102.82 | 320.95 | 325.10 |
| `lmsavail_books-command.2.l952i4unv130qsinsd634gf6p` | 62 | 16.37 | 99.87 | 103.00 | 324.92 | 328.70 |
| `lmsavail_books-query.1.hhnf2hkobtfesxb0ii486ehl6` | 62 | 15.74 | 96.35 | 97.49 | 235.22 | 236.70 |
| `lmsavail_books-query.2.t19dqsvllhrbiq5bzgazafg5s` | 62 | 15.89 | 92.56 | 99.18 | 234.31 | 235.90 |
| `lmsavail_mongo.1.332fe1fux3d3e0hl2cw6w477s` | 27 | 47.11 | 157.38 | 165.03 | 112.86 | 209.60 |
| `lmsavail_mongo.1.pa0y0fj5089qz4sc4fyh3djec` | 15 | 9.01 | 28.84 | 83.75 | 185.65 | 186.80 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 62 | 14.45 | 77.90 | 87.37 | 230.48 | 274.40 |
| `lmsavail_rabbitmq.1.k3gjuk0cft0jot3jmrraff8yw` | 62 | 20.82 | 91.19 | 285.68 | 175.62 | 209.10 |
| `lmsavail_readers.1.ed8rl8p4t0d7w2ysbbu9n2q2i` | 62 | 1.81 | 4.72 | 7.22 | 305.01 | 310.80 |
| `lmsavail_readers.2.4v80d7stzege7cdzmp36n9ygr` | 62 | 2.04 | 5.57 | 6.43 | 278.51 | 283.20 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 62 | 4.75 | 10.80 | 14.88 | 59.48 | 64.41 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 62 | 2–2 | 2–2 |
| `lmsavail_books-command` | 62 | 2–2 | 2–2 |
| `lmsavail_books-query` | 62 | 2–2 | 2–2 |
| `lmsavail_mongo` | 62 | 0–1 | 0–1 |
| `lmsavail_postgres` | 62 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 62 | 1–1 | 1–1 |
| `lmsavail_readers` | 62 | 2–2 | 2–2 |
| `lmsavail_traefik` | 62 | 1–1 | 1–1 |
