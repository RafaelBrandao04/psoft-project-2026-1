# Resumo de Execução — `20261228-194813_mongo-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-down` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:48:13Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1278 | 11.97 | 9.89 | 3007.52 | 3010.60 | 3048.83 | 26.526 | 73.474 | 73.47 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=939`, `4xx=0`, `5xx=339`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 108 | 65 | 60.185 | 43 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 3.1 | primeira falha observada |
| TTR | 46.1 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:49:20.913Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2026-12-28T19:50:00.829Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T19:50:05.135Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 50 | 2.23 | 3.24 | 5.08 | 41.92 | 60.20 |
| `lmsavail_authnusers.1.mqfwof0fly298p3fygc1cggse` | 51 | 8.88 | 17.19 | 36.05 | 264.36 | 266.00 |
| `lmsavail_authnusers.2.epd8xan2ahgiu2fx60bjokn8x` | 51 | 8.18 | 16.02 | 21.75 | 264.54 | 265.70 |
| `lmsavail_books-command.1.w75r54yliu2o7ukca83pjyv98` | 51 | 10.94 | 80.91 | 84.44 | 316.08 | 321.20 |
| `lmsavail_books-command.2.tzl747zcin3qu73h0jwzo3t2k` | 51 | 10.74 | 79.93 | 86.47 | 311.98 | 318.60 |
| `lmsavail_books-query.1.u2mez8v7qoryhwlhc52ycttgt` | 51 | 7.86 | 26.84 | 42.97 | 234.03 | 236.50 |
| `lmsavail_books-query.2.n5rldrnzoty1s1044nfiqzrwd` | 51 | 7.35 | 25.96 | 33.12 | 234.14 | 236.40 |
| `lmsavail_mongo.1.wj0tx0ilp04kfj1vcda4e9oxn` | 16 | 19.09 | 27.84 | 28.36 | 247.46 | 253.00 |
| `lmsavail_mongo.1.wlh1ff8e9fncoh3sb5v9pl6hb` | 15 | 1.42 | 3.31 | 5.06 | 97.52 | 102.60 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 51 | 8.59 | 58.08 | 69.06 | 177.29 | 202.10 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 51 | 12.40 | 24.28 | 290.21 | 147.56 | 154.30 |
| `lmsavail_readers.1.v8zdpawmnwycp1jlct3psjx9e` | 51 | 1.64 | 4.78 | 5.27 | 287.61 | 289.20 |
| `lmsavail_readers.2.pa333ras0akb8om5oici3okgb` | 51 | 1.95 | 5.72 | 7.21 | 271.74 | 275.90 |
| `lmsavail_traefik.1.qwa2juvllm6bvg2a3mv45n2v5` | 51 | 4.59 | 12.74 | 17.87 | 61.30 | 75.36 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 51 | 2–2 | 2–2 |
| `lmsavail_books-command` | 51 | 2–2 | 2–2 |
| `lmsavail_books-query` | 51 | 2–2 | 2–2 |
| `lmsavail_mongo` | 51 | 0–1 | 0–1 |
| `lmsavail_postgres` | 51 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 51 | 1–1 | 1–1 |
| `lmsavail_readers` | 51 | 2–2 | 2–2 |
| `lmsavail_traefik` | 51 | 1–1 | 1–1 |
