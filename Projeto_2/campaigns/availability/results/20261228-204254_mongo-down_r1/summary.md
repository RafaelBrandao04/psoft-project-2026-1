# Resumo de Execução — `20261228-204255_mongo-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-down` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:42:55Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1306 | 11.96 | 12.18 | 3007.61 | 3009.62 | 3017.42 | 25.498 | 74.502 | 74.50 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=973`, `4xx=0`, `5xx=333`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 109 | 67 | 61.468 | 42 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.9 | primeira falha observada |
| TTR | 44.9 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:44:02.060Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2026-12-28T20:44:41.993Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T20:44:46.164Z` | `dependency_back` | mongo healthy |
| `2026-12-28T20:44:48.538Z` | `read_model_rebuilt` | the 5810 books of that moment are in MongoDB |
| `2026-12-28T20:44:48.877Z` | `outbox_drained` | no event waiting for more than 2 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 50 | 2.35 | 3.90 | 4.63 | 37.58 | 49.68 |
| `lmsavail_authnusers.1.yetoke5xbbvungzitzyw5s67l` | 52 | 8.77 | 19.28 | 29.76 | 282.86 | 288.30 |
| `lmsavail_authnusers.2.mqex6ft5292qfsfdny1933u6r` | 52 | 7.13 | 16.47 | 19.80 | 300.84 | 302.60 |
| `lmsavail_books-command.1.5o7wzp4h5lvbcleguc5yh0jx4` | 52 | 17.81 | 104.82 | 113.88 | 314.71 | 323.00 |
| `lmsavail_books-command.2.l952i4unv130qsinsd634gf6p` | 52 | 18.49 | 104.43 | 112.96 | 320.83 | 332.80 |
| `lmsavail_books-query.1.hhnf2hkobtfesxb0ii486ehl6` | 52 | 17.50 | 103.89 | 112.84 | 232.62 | 237.80 |
| `lmsavail_books-query.2.t19dqsvllhrbiq5bzgazafg5s` | 52 | 17.13 | 101.43 | 115.31 | 232.03 | 234.90 |
| `lmsavail_mongo.1.clhjirio9k519a84sajq0ebj8` | 18 | 49.98 | 98.85 | 108.53 | 193.47 | 203.30 |
| `lmsavail_mongo.1.w0tq6nrcxfxgh5wg2sii2gg10` | 15 | 1.83 | 4.89 | 5.05 | 99.39 | 100.20 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 52 | 16.05 | 82.62 | 99.34 | 201.69 | 247.70 |
| `lmsavail_rabbitmq.1.k3gjuk0cft0jot3jmrraff8yw` | 52 | 22.01 | 100.78 | 279.66 | 167.53 | 224.80 |
| `lmsavail_readers.1.ed8rl8p4t0d7w2ysbbu9n2q2i` | 52 | 2.17 | 5.89 | 12.49 | 308.02 | 314.10 |
| `lmsavail_readers.2.4v80d7stzege7cdzmp36n9ygr` | 52 | 2.26 | 6.58 | 7.84 | 276.20 | 282.50 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 52 | 4.91 | 11.20 | 21.43 | 60.61 | 65.01 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 52 | 2–2 | 2–2 |
| `lmsavail_books-command` | 52 | 2–2 | 2–2 |
| `lmsavail_books-query` | 52 | 2–2 | 2–2 |
| `lmsavail_mongo` | 52 | 0–1 | 0–1 |
| `lmsavail_postgres` | 52 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 52 | 1–1 | 1–1 |
| `lmsavail_readers` | 52 | 2–2 | 2–2 |
| `lmsavail_traefik` | 52 | 1–1 | 1–1 |
