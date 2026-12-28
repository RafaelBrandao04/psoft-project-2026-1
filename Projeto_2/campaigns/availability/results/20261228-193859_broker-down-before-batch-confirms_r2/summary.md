# Resumo de Execução — `20261228-193859_broker-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `broker-down` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:38:59Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1421 | 11.99 | 7.59 | 124.28 | 151.12 | 193.62 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1421`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 120 | 120 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | n/a | sem falha observada |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:40:07.323Z` | `fault_injected` | RabbitMQ killed and kept down for 40 s |
| `2026-12-28T19:40:12.966Z` | `saga_requested` | RF1 consolidation accepted without broker: HTTP 202 |
| `2026-12-28T19:40:47.256Z` | `dependency_returning` | rabbitmq started again (1 replica(s)) |
| `2026-12-28T19:41:01.722Z` | `dependency_back` | rabbitmq healthy |
| `2026-12-28T19:41:02.760Z` | `saga_finished` | RF1 consolidation COMPLETED |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 56 | 2.54 | 4.56 | 6.58 | 50.04 | 61.50 |
| `lmsavail_authnusers.1.z6mg7bx4kw36jtbgoggsgw2ld` | 57 | 7.64 | 16.69 | 18.10 | 267.85 | 273.50 |
| `lmsavail_authnusers.2.m2ml1ft40fsuczmqcxid160kk` | 57 | 7.62 | 15.64 | 20.35 | 266.38 | 269.50 |
| `lmsavail_books-command.1.w75r54yliu2o7ukca83pjyv98` | 57 | 2.38 | 6.16 | 10.48 | 311.58 | 322.60 |
| `lmsavail_books-command.2.tzl747zcin3qu73h0jwzo3t2k` | 57 | 2.32 | 6.60 | 8.04 | 308.01 | 309.90 |
| `lmsavail_books-query.1.u2mez8v7qoryhwlhc52ycttgt` | 57 | 2.75 | 6.16 | 6.57 | 230.91 | 236.70 |
| `lmsavail_books-query.2.n5rldrnzoty1s1044nfiqzrwd` | 57 | 2.70 | 5.95 | 6.18 | 230.99 | 237.10 |
| `lmsavail_mongo.1.wlh1ff8e9fncoh3sb5v9pl6hb` | 57 | 4.38 | 5.36 | 83.63 | 93.87 | 95.00 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 57 | 2.55 | 7.56 | 9.81 | 174.36 | 177.00 |
| `lmsavail_rabbitmq.1.0bigbh2uyn8rjo18mckqjcad2` | 15 | 4.13 | 5.22 | 5.39 | 165.71 | 170.60 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 22 | 29.04 | 110.17 | 150.14 | 146.78 | 163.50 |
| `lmsavail_readers.1.v8zdpawmnwycp1jlct3psjx9e` | 57 | 2.55 | 5.89 | 16.16 | 286.74 | 290.30 |
| `lmsavail_readers.2.pa333ras0akb8om5oici3okgb` | 57 | 2.67 | 6.22 | 16.23 | 269.85 | 274.50 |
| `lmsavail_traefik.1.qwa2juvllm6bvg2a3mv45n2v5` | 57 | 4.05 | 10.51 | 14.09 | 49.58 | 52.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 57 | 2–2 | 2–2 |
| `lmsavail_books-command` | 57 | 2–2 | 2–2 |
| `lmsavail_books-query` | 57 | 2–2 | 2–2 |
| `lmsavail_mongo` | 57 | 1–1 | 1–1 |
| `lmsavail_postgres` | 57 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 57 | 0–1 | 0–1 |
| `lmsavail_readers` | 57 | 2–2 | 2–2 |
| `lmsavail_traefik` | 57 | 1–1 | 1–1 |
