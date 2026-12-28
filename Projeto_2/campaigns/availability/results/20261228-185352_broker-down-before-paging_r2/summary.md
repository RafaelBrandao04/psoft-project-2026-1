# Resumo de Execução — `20261228-185352_broker-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `broker-down` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:53:52Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1439 | 11.98 | 7.19 | 122.10 | 137.18 | 165.85 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1439`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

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
| `2026-12-28T18:55:00.984Z` | `fault_injected` | RabbitMQ killed and kept down for 40 s |
| `2026-12-28T18:55:06.529Z` | `saga_requested` | RF1 consolidation accepted without broker: HTTP 202 |
| `2026-12-28T18:55:40.910Z` | `dependency_returning` | rabbitmq started again (1 replica(s)) |
| `2026-12-28T18:55:55.555Z` | `dependency_back` | rabbitmq healthy |
| `2026-12-28T18:55:58.140Z` | `saga_finished` | RF1 consolidation COMPLETED |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 56 | 2.32 | 4.09 | 4.42 | 36.52 | 42.49 |
| `lmsavail_authnusers.1.snpxjwfaxlrfyc14hzuaiulys` | 58 | 7.34 | 15.18 | 15.69 | 305.67 | 306.90 |
| `lmsavail_authnusers.2.vtq68tczrbcp95dz6fcpq72jz` | 58 | 6.86 | 15.16 | 18.56 | 267.33 | 269.00 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 58 | 1.90 | 5.00 | 5.77 | 314.35 | 316.10 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 58 | 1.67 | 4.73 | 5.22 | 310.79 | 314.90 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 58 | 2.57 | 5.79 | 7.37 | 234.66 | 236.50 |
| `lmsavail_books-query.2.t8wvnxd2zp75oo36x108g80gr` | 58 | 2.63 | 5.98 | 6.57 | 232.16 | 238.70 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 58 | 2.62 | 4.75 | 5.39 | 93.58 | 98.46 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 58 | 2.31 | 7.37 | 9.68 | 155.26 | 159.90 |
| `lmsavail_rabbitmq.1.75uw82k8x8z9y3h3wqnlw938f` | 23 | 25.84 | 105.53 | 107.26 | 145.79 | 164.40 |
| `lmsavail_rabbitmq.1.ahs7m1xus217z3r95w1bb0o3f` | 15 | 4.97 | 8.97 | 16.31 | 160.27 | 187.30 |
| `lmsavail_readers.1.d42q7839oi4bvit57gerf1tp4` | 58 | 2.74 | 6.88 | 20.45 | 275.90 | 280.60 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 58 | 1.78 | 4.70 | 5.07 | 309.36 | 314.80 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 58 | 4.36 | 10.84 | 13.06 | 41.32 | 43.50 |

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
