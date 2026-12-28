# Resumo de Execução — `20261228-204548_mongo-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-down` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:45:48Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1402 | 11.98 | 11.03 | 3007.57 | 3009.02 | 3012.43 | 24.465 | 75.535 | 75.53 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1059`, `4xx=0`, `5xx=343`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 118 | 74 | 62.712 | 44 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.1 | primeira falha observada |
| TTR | 46.1 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:46:55.851Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2026-12-28T20:47:35.770Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T20:47:39.939Z` | `dependency_back` | mongo healthy |
| `2026-12-28T20:47:50.169Z` | `read_model_rebuilt` | the 5950 books of that moment are in MongoDB |
| `2026-12-28T20:47:50.404Z` | `outbox_drained` | no event waiting for more than 2 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 54 | 2.34 | 3.00 | 6.44 | 37.47 | 44.25 |
| `lmsavail_authnusers.1.yetoke5xbbvungzitzyw5s67l` | 55 | 7.62 | 17.44 | 18.86 | 282.79 | 287.60 |
| `lmsavail_authnusers.2.mqex6ft5292qfsfdny1933u6r` | 55 | 7.93 | 16.48 | 19.71 | 298.51 | 305.00 |
| `lmsavail_books-command.1.5o7wzp4h5lvbcleguc5yh0jx4` | 55 | 16.76 | 100.42 | 108.46 | 319.61 | 325.20 |
| `lmsavail_books-command.2.l952i4unv130qsinsd634gf6p` | 55 | 15.83 | 95.36 | 104.75 | 323.89 | 328.70 |
| `lmsavail_books-query.1.hhnf2hkobtfesxb0ii486ehl6` | 55 | 15.56 | 86.84 | 108.98 | 234.53 | 236.00 |
| `lmsavail_books-query.2.t19dqsvllhrbiq5bzgazafg5s` | 55 | 14.78 | 86.67 | 105.17 | 234.26 | 239.00 |
| `lmsavail_mongo.1.clhjirio9k519a84sajq0ebj8` | 15 | 7.90 | 30.25 | 89.53 | 182.59 | 186.90 |
| `lmsavail_mongo.1.pa0y0fj5089qz4sc4fyh3djec` | 21 | 48.07 | 89.85 | 90.80 | 193.34 | 319.90 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 55 | 13.71 | 75.00 | 86.19 | 216.13 | 223.20 |
| `lmsavail_rabbitmq.1.k3gjuk0cft0jot3jmrraff8yw` | 55 | 20.79 | 104.04 | 290.89 | 179.56 | 219.10 |
| `lmsavail_readers.1.ed8rl8p4t0d7w2ysbbu9n2q2i` | 55 | 1.99 | 5.10 | 6.66 | 305.64 | 311.00 |
| `lmsavail_readers.2.4v80d7stzege7cdzmp36n9ygr` | 55 | 2.08 | 5.34 | 9.23 | 277.61 | 278.90 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 55 | 4.67 | 10.59 | 14.62 | 60.11 | 67.73 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 55 | 2–2 | 2–2 |
| `lmsavail_books-command` | 55 | 2–2 | 2–2 |
| `lmsavail_books-query` | 55 | 2–2 | 2–2 |
| `lmsavail_mongo` | 55 | 0–1 | 0–1 |
| `lmsavail_postgres` | 55 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 55 | 1–1 | 1–1 |
| `lmsavail_readers` | 55 | 2–2 | 2–2 |
| `lmsavail_traefik` | 55 | 1–1 | 1–1 |
