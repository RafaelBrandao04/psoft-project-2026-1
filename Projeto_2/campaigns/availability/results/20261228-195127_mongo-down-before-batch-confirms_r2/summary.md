# Resumo de Execução — `20261228-195127_mongo-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-down` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:51:27Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1277 | 11.98 | 10.02 | 3007.28 | 3008.95 | 3011.29 | 26.155 | 73.845 | 73.84 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=943`, `4xx=0`, `5xx=334`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 107 | 65 | 60.748 | 42 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.9 | primeira falha observada |
| TTR | 44.9 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:52:35.145Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2026-12-28T19:53:15.073Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T19:53:19.216Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 49 | 2.16 | 3.59 | 4.31 | 38.40 | 45.15 |
| `lmsavail_authnusers.1.mqfwof0fly298p3fygc1cggse` | 51 | 7.35 | 15.36 | 16.25 | 268.24 | 272.20 |
| `lmsavail_authnusers.2.epd8xan2ahgiu2fx60bjokn8x` | 51 | 8.25 | 21.33 | 23.85 | 266.39 | 267.90 |
| `lmsavail_books-command.1.w75r54yliu2o7ukca83pjyv98` | 51 | 10.86 | 77.38 | 83.88 | 316.19 | 321.40 |
| `lmsavail_books-command.2.tzl747zcin3qu73h0jwzo3t2k` | 51 | 10.76 | 75.35 | 83.34 | 313.08 | 318.40 |
| `lmsavail_books-query.1.u2mez8v7qoryhwlhc52ycttgt` | 51 | 8.08 | 25.68 | 29.67 | 235.39 | 239.80 |
| `lmsavail_books-query.2.n5rldrnzoty1s1044nfiqzrwd` | 51 | 7.83 | 25.02 | 28.73 | 235.70 | 241.40 |
| `lmsavail_mongo.1.86dmnwl7x8rcovp9htp4calx1` | 17 | 22.22 | 39.13 | 74.18 | 220.81 | 222.60 |
| `lmsavail_mongo.1.wj0tx0ilp04kfj1vcda4e9oxn` | 15 | 7.98 | 23.51 | 63.38 | 214.25 | 218.70 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 51 | 9.21 | 59.77 | 63.13 | 192.87 | 198.30 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 51 | 11.92 | 26.55 | 233.32 | 139.52 | 142.80 |
| `lmsavail_readers.1.v8zdpawmnwycp1jlct3psjx9e` | 51 | 1.76 | 4.93 | 6.61 | 282.71 | 284.10 |
| `lmsavail_readers.2.pa333ras0akb8om5oici3okgb` | 51 | 1.74 | 5.04 | 5.21 | 271.13 | 271.80 |
| `lmsavail_traefik.1.qwa2juvllm6bvg2a3mv45n2v5` | 51 | 4.51 | 11.66 | 14.14 | 61.39 | 74.54 |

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
