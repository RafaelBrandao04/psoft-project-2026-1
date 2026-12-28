# Resumo de Execução — `20261228-210524_broker-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `broker-down` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T21:05:24Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1447 | 11.98 | 8.31 | 129.27 | 159.75 | 284.58 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1447`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 121 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | n/a | sem falha observada |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T21:06:33.092Z` | `fault_injected` | RabbitMQ killed and kept down for 40 s |
| `2026-12-28T21:06:39.021Z` | `saga_requested` | RF1 consolidation accepted without broker: HTTP 202 |
| `2026-12-28T21:07:13.297Z` | `dependency_returning` | rabbitmq started again (1 replica(s)) |
| `2026-12-28T21:07:30.114Z` | `dependency_back` | rabbitmq healthy |
| `2026-12-28T21:07:30.660Z` | `saga_finished` | RF1 consolidation COMPLETED |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 56 | 2.50 | 4.08 | 4.33 | 44.69 | 50.14 |
| `lmsavail_authnusers.1.wpik6e7453rwkx4madjcu1tgu` | 57 | 7.44 | 18.65 | 23.76 | 269.63 | 270.70 |
| `lmsavail_authnusers.2.ox6gk5751fke356ax0p8uxuru` | 57 | 9.25 | 18.43 | 25.05 | 292.44 | 298.10 |
| `lmsavail_books-command.1.3l6aume46vveoh7l7zi0wnisd` | 57 | 2.93 | 9.63 | 19.11 | 315.07 | 321.50 |
| `lmsavail_books-command.2.vg4pjxzdnslzzcmhakyloitv3` | 57 | 2.74 | 6.44 | 14.48 | 308.36 | 312.60 |
| `lmsavail_books-query.1.6xo9yvh4get8saj79a7olcxfb` | 57 | 3.23 | 7.17 | 14.24 | 229.90 | 231.80 |
| `lmsavail_books-query.2.m6m1hkd3rsdamn3dcj12mikuu` | 57 | 3.22 | 6.40 | 14.75 | 229.60 | 232.10 |
| `lmsavail_mongo.1.n5rqwihq4kr8pnjmrri5fge2y` | 57 | 2.80 | 5.69 | 7.11 | 118.27 | 122.90 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 57 | 2.72 | 7.92 | 20.79 | 238.54 | 240.20 |
| `lmsavail_rabbitmq.1.k3gjuk0cft0jot3jmrraff8yw` | 15 | 3.56 | 13.91 | 35.24 | 161.79 | 164.80 |
| `lmsavail_rabbitmq.1.z8ktt39tz1g6s9adz352lrl01` | 23 | 32.70 | 110.35 | 116.27 | 170.15 | 199.50 |
| `lmsavail_readers.1.wr6vqsd5466clk7lsbqr4507q` | 57 | 2.50 | 6.34 | 9.54 | 277.33 | 278.90 |
| `lmsavail_readers.2.ii81frlfj4t8t3vf60zt14nlr` | 57 | 2.39 | 6.15 | 8.10 | 276.90 | 281.90 |
| `lmsavail_traefik.1.nb7b10j5yswx901gdh034261q` | 57 | 4.76 | 11.23 | 21.08 | 33.97 | 44.51 |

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
