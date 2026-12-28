# Resumo de Execução — `20261228-184351_replica-kill-books-query_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `replica-kill-books-query` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:43:51Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 906 | 11.97 | 8.76 | 124.91 | 152.26 | 1008.05 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=906`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 76 | 76 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.7 | events.csv |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:44:57.942Z` | `fault_injected` | docker kill of 1 of 2 replicas of books-query |
| `2026-12-28T18:44:59.640Z` | `fault_detected` | the gateway stopped using the dead replica of books-query |
| `2026-12-28T18:45:11.323Z` | `redundancy_restored` | 2 replicas of books-query in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 35 | 2.50 | 4.38 | 6.06 | 34.04 | 37.18 |
| `lmsavail_authnusers.1.snpxjwfaxlrfyc14hzuaiulys` | 36 | 7.89 | 16.16 | 16.74 | 303.62 | 304.50 |
| `lmsavail_authnusers.2.vtq68tczrbcp95dz6fcpq72jz` | 36 | 7.28 | 16.45 | 16.83 | 263.76 | 266.80 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 36 | 3.15 | 6.89 | 15.94 | 305.65 | 309.80 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 36 | 2.99 | 6.04 | 15.18 | 306.18 | 307.30 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 36 | 3.39 | 6.96 | 7.42 | 234.58 | 238.20 |
| `lmsavail_books-query.2.sn33jmhgrxwytndsnguvnzrxr` | 15 | 4.77 | 8.97 | 11.97 | 228.82 | 233.90 |
| `lmsavail_books-query.2.t8wvnxd2zp75oo36x108g80gr` | 21 | 32.71 | 125.61 | 141.81 | 202.32 | 225.40 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 36 | 2.65 | 5.16 | 5.46 | 95.74 | 96.76 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 36 | 2.26 | 7.79 | 9.22 | 154.63 | 155.40 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 36 | 8.13 | 4.76 | 244.76 | 140.29 | 142.20 |
| `lmsavail_readers.1.qvkdcbo6knfdxo0e0cowk94ad` | 36 | 2.27 | 5.13 | 5.26 | 266.29 | 272.00 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 36 | 2.25 | 5.53 | 5.83 | 306.41 | 312.50 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 36 | 5.20 | 12.24 | 32.23 | 34.02 | 39.59 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 36 | 2–2 | 2–2 |
| `lmsavail_books-command` | 36 | 2–2 | 2–2 |
| `lmsavail_books-query` | 36 | 1–2 | 2–2 |
| `lmsavail_mongo` | 36 | 1–1 | 1–1 |
| `lmsavail_postgres` | 36 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 36 | 1–1 | 1–1 |
| `lmsavail_readers` | 36 | 2–2 | 2–2 |
| `lmsavail_traefik` | 36 | 1–1 | 1–1 |
