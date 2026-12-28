# Resumo de Execução — `20261228-184126_replica-kill-books-query_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `replica-kill-books-query` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:41:26Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 954 | 11.97 | 9.62 | 127.12 | 146.22 | 294.34 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=954`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 80 | 80 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.4 | events.csv |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:42:33.923Z` | `fault_injected` | docker kill of 1 of 2 replicas of books-query |
| `2026-12-28T18:42:34.295Z` | `fault_detected` | the gateway stopped using the dead replica of books-query |
| `2026-12-28T18:42:51.139Z` | `redundancy_restored` | 2 replicas of books-query in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 37 | 2.50 | 4.37 | 5.23 | 33.90 | 35.93 |
| `lmsavail_authnusers.1.snpxjwfaxlrfyc14hzuaiulys` | 39 | 9.01 | 17.96 | 19.58 | 300.51 | 304.90 |
| `lmsavail_authnusers.2.vtq68tczrbcp95dz6fcpq72jz` | 39 | 7.79 | 17.02 | 19.51 | 260.02 | 266.40 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 39 | 3.84 | 7.25 | 22.26 | 301.65 | 303.80 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 39 | 3.68 | 7.35 | 28.01 | 302.02 | 304.00 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 39 | 5.12 | 11.80 | 13.22 | 232.21 | 241.90 |
| `lmsavail_books-query.2.3axshhe0p1ou31d36sacsf14m` | 15 | 4.82 | 9.08 | 9.12 | 226.32 | 230.50 |
| `lmsavail_books-query.2.sn33jmhgrxwytndsnguvnzrxr` | 23 | 29.89 | 118.87 | 146.63 | 204.73 | 224.60 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 39 | 3.14 | 5.67 | 24.19 | 92.98 | 93.91 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 39 | 2.12 | 7.27 | 9.05 | 152.99 | 154.60 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 39 | 9.93 | 5.29 | 295.09 | 142.41 | 204.20 |
| `lmsavail_readers.1.qvkdcbo6knfdxo0e0cowk94ad` | 39 | 3.75 | 7.31 | 26.43 | 262.75 | 268.30 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 39 | 3.42 | 7.65 | 20.03 | 302.66 | 309.10 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 39 | 4.37 | 9.73 | 10.62 | 33.66 | 37.77 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 39 | 2–2 | 2–2 |
| `lmsavail_books-command` | 39 | 2–2 | 2–2 |
| `lmsavail_books-query` | 39 | 1–2 | 2–2 |
| `lmsavail_mongo` | 39 | 1–1 | 1–1 |
| `lmsavail_postgres` | 39 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 39 | 1–1 | 1–1 |
| `lmsavail_readers` | 39 | 2–2 | 2–2 |
| `lmsavail_traefik` | 39 | 1–1 | 1–1 |
