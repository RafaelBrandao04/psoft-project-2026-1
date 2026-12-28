# Resumo de Execução — `20261228-200651_health-rollback_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `health-rollback` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:06:51Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2085 | 11.99 | 7.11 | 121.48 | 133.16 | 154.76 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2085`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 174 | 174 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 106.3 | events.csv |
| TTR | 111.4 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:07:58.010Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB and reports it in its readiness |
| `2026-12-28T20:09:44.313Z` | `fault_detected` | Swarm failed the health check policy and started the rollback |
| `2026-12-28T20:09:49.452Z` | `recovered` | rollback_completed, previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 81 | 2.22 | 4.54 | 5.22 | 54.68 | 64.29 |
| `lmsavail_authnusers.1.mqfwof0fly298p3fygc1cggse` | 83 | 6.99 | 15.15 | 17.30 | 274.46 | 279.70 |
| `lmsavail_authnusers.2.epd8xan2ahgiu2fx60bjokn8x` | 83 | 7.28 | 14.64 | 15.75 | 271.61 | 277.20 |
| `lmsavail_books-command.1.w75r54yliu2o7ukca83pjyv98` | 83 | 1.83 | 5.14 | 5.97 | 316.26 | 318.20 |
| `lmsavail_books-command.2.tzl747zcin3qu73h0jwzo3t2k` | 83 | 1.82 | 5.22 | 10.25 | 313.29 | 317.90 |
| `lmsavail_books-query.1.u2mez8v7qoryhwlhc52ycttgt` | 83 | 2.70 | 5.83 | 7.07 | 235.58 | 241.70 |
| `lmsavail_books-query.2.5thtuyggfwa3d3df783xatlny` | 49 | 13.16 | 116.91 | 129.23 | 280.44 | 295.50 |
| `lmsavail_books-query.2.n5rldrnzoty1s1044nfiqzrwd` | 83 | 2.82 | 6.11 | 6.34 | 236.47 | 241.00 |
| `lmsavail_mongo.1.w0tq6nrcxfxgh5wg2sii2gg10` | 83 | 3.44 | 5.96 | 8.92 | 101.02 | 108.00 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 83 | 2.18 | 7.36 | 9.24 | 191.71 | 196.40 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 83 | 5.65 | 4.98 | 269.74 | 140.79 | 145.30 |
| `lmsavail_readers.1.v8zdpawmnwycp1jlct3psjx9e` | 83 | 1.76 | 4.62 | 5.50 | 282.29 | 287.60 |
| `lmsavail_readers.2.pa333ras0akb8om5oici3okgb` | 83 | 1.80 | 5.27 | 5.99 | 272.26 | 278.00 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 83 | 4.57 | 11.47 | 13.36 | 37.62 | 41.29 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 83 | 2–2 | 2–2 |
| `lmsavail_books-command` | 83 | 2–2 | 2–2 |
| `lmsavail_books-query` | 83 | 2–2 | 2–2 |
| `lmsavail_mongo` | 83 | 1–1 | 1–1 |
| `lmsavail_postgres` | 83 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 83 | 1–1 | 1–1 |
| `lmsavail_readers` | 83 | 2–2 | 2–2 |
| `lmsavail_traefik` | 83 | 1–1 | 1–1 |
