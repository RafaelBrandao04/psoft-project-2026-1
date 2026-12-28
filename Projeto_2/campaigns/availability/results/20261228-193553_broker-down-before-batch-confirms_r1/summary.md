# Resumo de Execução — `20261228-193554_broker-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `broker-down` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:35:54Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1449 | 11.97 | 8.95 | 127.81 | 152.25 | 256.81 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1449`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 122 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | n/a | sem falha observada |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:37:02.490Z` | `fault_injected` | RabbitMQ killed and kept down for 40 s |
| `2026-12-28T19:37:08.131Z` | `saga_requested` | RF1 consolidation accepted without broker: HTTP 202 |
| `2026-12-28T19:37:42.426Z` | `dependency_returning` | rabbitmq started again (1 replica(s)) |
| `2026-12-28T19:37:56.921Z` | `dependency_back` | rabbitmq healthy |
| `2026-12-28T19:38:00.218Z` | `saga_finished` | RF1 consolidation COMPLETED |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 57 | 2.44 | 4.59 | 6.32 | 44.93 | 54.82 |
| `lmsavail_authnusers.1.z6mg7bx4kw36jtbgoggsgw2ld` | 58 | 9.17 | 17.87 | 20.35 | 263.86 | 266.60 |
| `lmsavail_authnusers.2.m2ml1ft40fsuczmqcxid160kk` | 58 | 7.54 | 15.68 | 17.14 | 263.06 | 266.60 |
| `lmsavail_books-command.1.w75r54yliu2o7ukca83pjyv98` | 58 | 3.76 | 8.48 | 25.27 | 306.23 | 313.40 |
| `lmsavail_books-command.2.tzl747zcin3qu73h0jwzo3t2k` | 58 | 3.20 | 7.41 | 29.88 | 304.64 | 308.60 |
| `lmsavail_books-query.1.u2mez8v7qoryhwlhc52ycttgt` | 58 | 4.34 | 8.32 | 10.19 | 228.67 | 233.40 |
| `lmsavail_books-query.2.n5rldrnzoty1s1044nfiqzrwd` | 58 | 4.26 | 9.03 | 16.73 | 228.02 | 232.30 |
| `lmsavail_mongo.1.wlh1ff8e9fncoh3sb5v9pl6hb` | 58 | 3.10 | 5.01 | 11.71 | 94.41 | 99.79 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 58 | 2.31 | 7.71 | 8.92 | 174.55 | 175.90 |
| `lmsavail_rabbitmq.1.0bigbh2uyn8rjo18mckqjcad2` | 23 | 29.73 | 101.87 | 145.97 | 164.06 | 193.80 |
| `lmsavail_rabbitmq.1.75uw82k8x8z9y3h3wqnlw938f` | 15 | 20.98 | 88.65 | 283.75 | 139.09 | 143.60 |
| `lmsavail_readers.1.v8zdpawmnwycp1jlct3psjx9e` | 58 | 3.22 | 6.95 | 23.19 | 282.40 | 286.20 |
| `lmsavail_readers.2.pa333ras0akb8om5oici3okgb` | 58 | 2.78 | 6.92 | 8.36 | 265.36 | 269.30 |
| `lmsavail_traefik.1.qwa2juvllm6bvg2a3mv45n2v5` | 58 | 4.50 | 9.48 | 13.48 | 45.52 | 59.28 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 58 | 2–2 | 2–2 |
| `lmsavail_books-command` | 58 | 2–2 | 2–2 |
| `lmsavail_books-query` | 58 | 2–2 | 2–2 |
| `lmsavail_mongo` | 58 | 1–1 | 1–1 |
| `lmsavail_postgres` | 58 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 58 | 0–1 | 0–1 |
| `lmsavail_readers` | 58 | 2–2 | 2–2 |
| `lmsavail_traefik` | 58 | 1–1 | 1–1 |
