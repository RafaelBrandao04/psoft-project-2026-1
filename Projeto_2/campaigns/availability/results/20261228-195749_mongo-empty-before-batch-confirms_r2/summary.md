# Resumo de Execução — `20261228-195750_mongo-empty_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-empty` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:57:50Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1277 | 11.98 | 10.44 | 3007.14 | 3008.59 | 3020.47 | 27.408 | 73.375 | 72.59 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=927`, `4xx=10`, `5xx=340`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 107 | 63 | 58.879 | 44 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.8 | primeira falha observada |
| TTR | 46.8 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:58:57.195Z` | `fault_injected` | MongoDB killed and kept down for 40 s, data volume deleted |
| `2026-12-28T19:59:37.138Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T19:59:41.278Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 50 | 2.32 | 4.02 | 5.79 | 39.97 | 47.30 |
| `lmsavail_authnusers.1.mqfwof0fly298p3fygc1cggse` | 51 | 7.61 | 16.75 | 19.18 | 271.99 | 279.80 |
| `lmsavail_authnusers.2.epd8xan2ahgiu2fx60bjokn8x` | 51 | 7.82 | 15.55 | 19.07 | 269.19 | 273.80 |
| `lmsavail_books-command.1.w75r54yliu2o7ukca83pjyv98` | 51 | 10.24 | 77.86 | 86.03 | 316.15 | 318.30 |
| `lmsavail_books-command.2.tzl747zcin3qu73h0jwzo3t2k` | 51 | 10.85 | 78.91 | 82.45 | 313.16 | 314.40 |
| `lmsavail_books-query.1.u2mez8v7qoryhwlhc52ycttgt` | 51 | 8.26 | 25.36 | 32.80 | 236.22 | 240.80 |
| `lmsavail_books-query.2.n5rldrnzoty1s1044nfiqzrwd` | 51 | 7.48 | 23.92 | 27.28 | 236.39 | 237.90 |
| `lmsavail_mongo.1.3sqh3cv1zk4j0dn4vrk11agih` | 15 | 9.04 | 24.84 | 65.31 | 97.41 | 97.77 |
| `lmsavail_mongo.1.w0tq6nrcxfxgh5wg2sii2gg10` | 16 | 19.62 | 28.20 | 33.29 | 93.42 | 95.26 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 51 | 9.30 | 60.20 | 67.68 | 208.60 | 216.50 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 51 | 11.49 | 26.21 | 168.22 | 142.14 | 203.80 |
| `lmsavail_readers.1.v8zdpawmnwycp1jlct3psjx9e` | 51 | 1.76 | 4.79 | 6.00 | 282.12 | 283.50 |
| `lmsavail_readers.2.pa333ras0akb8om5oici3okgb` | 51 | 1.95 | 5.85 | 7.10 | 271.27 | 277.30 |
| `lmsavail_traefik.1.qwa2juvllm6bvg2a3mv45n2v5` | 51 | 4.63 | 11.50 | 14.08 | 79.60 | 83.08 |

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
