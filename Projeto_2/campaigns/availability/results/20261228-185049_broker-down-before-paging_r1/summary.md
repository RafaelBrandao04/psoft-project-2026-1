# Resumo de Execução — `20261228-185050_broker-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `broker-down` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:50:50Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1426 | 11.97 | 7.41 | 122.71 | 136.17 | 169.88 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1426`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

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
| `2026-12-28T18:51:58.094Z` | `fault_injected` | RabbitMQ killed and kept down for 40 s |
| `2026-12-28T18:52:03.758Z` | `saga_requested` | RF1 consolidation accepted without broker: HTTP 202 |
| `2026-12-28T18:52:38.007Z` | `dependency_returning` | rabbitmq started again (1 replica(s)) |
| `2026-12-28T18:52:52.389Z` | `dependency_back` | rabbitmq healthy |
| `2026-12-28T18:52:53.983Z` | `saga_finished` | RF1 consolidation COMPLETED |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 56 | 2.32 | 4.20 | 5.66 | 42.60 | 48.84 |
| `lmsavail_authnusers.1.snpxjwfaxlrfyc14hzuaiulys` | 57 | 6.70 | 16.57 | 20.36 | 305.32 | 306.50 |
| `lmsavail_authnusers.2.vtq68tczrbcp95dz6fcpq72jz` | 57 | 7.94 | 15.80 | 17.54 | 266.62 | 268.30 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 57 | 2.43 | 6.58 | 10.55 | 312.26 | 319.50 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 57 | 1.94 | 5.56 | 5.79 | 309.17 | 314.40 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 57 | 2.98 | 7.04 | 9.05 | 234.38 | 235.90 |
| `lmsavail_books-query.2.t8wvnxd2zp75oo36x108g80gr` | 57 | 3.13 | 6.24 | 10.30 | 230.99 | 237.30 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 57 | 2.72 | 5.09 | 8.81 | 94.78 | 99.41 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 57 | 2.47 | 7.57 | 10.51 | 154.55 | 160.20 |
| `lmsavail_rabbitmq.1.ahs7m1xus217z3r95w1bb0o3f` | 22 | 29.26 | 109.26 | 112.06 | 156.60 | 174.80 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 15 | 17.91 | 74.16 | 235.91 | 139.28 | 139.80 |
| `lmsavail_readers.1.d42q7839oi4bvit57gerf1tp4` | 57 | 2.68 | 7.05 | 8.06 | 270.33 | 274.20 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 57 | 2.16 | 5.39 | 7.12 | 309.32 | 311.40 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 57 | 4.21 | 11.78 | 12.95 | 40.78 | 42.41 |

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
