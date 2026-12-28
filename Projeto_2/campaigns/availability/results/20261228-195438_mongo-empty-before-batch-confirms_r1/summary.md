# Resumo de Execução — `20261228-195438_mongo-empty_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-empty` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:54:38Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1279 | 11.98 | 9.98 | 3007.28 | 3008.60 | 3013.24 | 28.694 | 73.182 | 71.31 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=912`, `4xx=24`, `5xx=343`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 108 | 64 | 59.259 | 44 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.4 | primeira falha observada |
| TTR | 46.4 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:55:45.585Z` | `fault_injected` | MongoDB killed and kept down for 40 s, data volume deleted |
| `2026-12-28T19:56:25.525Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T19:56:29.985Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 50 | 2.26 | 3.50 | 4.74 | 40.43 | 48.54 |
| `lmsavail_authnusers.1.mqfwof0fly298p3fygc1cggse` | 51 | 7.41 | 17.20 | 26.75 | 270.86 | 275.80 |
| `lmsavail_authnusers.2.epd8xan2ahgiu2fx60bjokn8x` | 51 | 8.07 | 15.55 | 17.81 | 268.21 | 273.20 |
| `lmsavail_books-command.1.w75r54yliu2o7ukca83pjyv98` | 51 | 10.41 | 76.68 | 82.33 | 316.10 | 321.20 |
| `lmsavail_books-command.2.tzl747zcin3qu73h0jwzo3t2k` | 51 | 10.79 | 77.47 | 83.85 | 313.03 | 314.00 |
| `lmsavail_books-query.1.u2mez8v7qoryhwlhc52ycttgt` | 51 | 8.01 | 24.61 | 28.38 | 236.04 | 241.50 |
| `lmsavail_books-query.2.n5rldrnzoty1s1044nfiqzrwd` | 51 | 7.88 | 23.77 | 26.59 | 235.96 | 237.70 |
| `lmsavail_mongo.1.3sqh3cv1zk4j0dn4vrk11agih` | 16 | 19.35 | 26.12 | 26.59 | 91.43 | 93.87 |
| `lmsavail_mongo.1.86dmnwl7x8rcovp9htp4calx1` | 15 | 4.15 | 7.98 | 12.14 | 216.97 | 220.20 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 51 | 9.01 | 57.53 | 68.09 | 198.76 | 205.10 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 51 | 13.75 | 27.66 | 278.95 | 140.00 | 145.10 |
| `lmsavail_readers.1.v8zdpawmnwycp1jlct3psjx9e` | 51 | 1.76 | 4.82 | 5.27 | 282.52 | 287.90 |
| `lmsavail_readers.2.pa333ras0akb8om5oici3okgb` | 51 | 1.84 | 4.82 | 5.72 | 271.19 | 272.40 |
| `lmsavail_traefik.1.qwa2juvllm6bvg2a3mv45n2v5` | 51 | 4.77 | 12.88 | 15.96 | 63.59 | 69.29 |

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
