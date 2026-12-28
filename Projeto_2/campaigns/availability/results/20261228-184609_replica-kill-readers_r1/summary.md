# Resumo de Execução — `20261228-184610_replica-kill-readers_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `replica-kill-readers` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:46:10Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 915 | 11.98 | 8.05 | 125.23 | 159.23 | 1016.52 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=915`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 77 | 77 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.2 | events.csv |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:47:17.596Z` | `fault_injected` | docker kill of 1 of 2 replicas of readers |
| `2026-12-28T18:47:19.758Z` | `fault_detected` | the gateway stopped using the dead replica of readers |
| `2026-12-28T18:47:31.486Z` | `redundancy_restored` | 2 replicas of readers in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 35 | 2.42 | 4.23 | 5.39 | 33.86 | 36.46 |
| `lmsavail_authnusers.1.snpxjwfaxlrfyc14hzuaiulys` | 36 | 7.49 | 15.17 | 15.91 | 305.32 | 311.30 |
| `lmsavail_authnusers.2.vtq68tczrbcp95dz6fcpq72jz` | 36 | 7.84 | 16.71 | 16.86 | 265.62 | 276.70 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 36 | 2.23 | 5.73 | 9.25 | 307.29 | 312.40 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 36 | 2.15 | 5.29 | 6.50 | 307.29 | 311.30 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 36 | 2.70 | 6.44 | 6.67 | 234.48 | 235.20 |
| `lmsavail_books-query.2.t8wvnxd2zp75oo36x108g80gr` | 36 | 3.77 | 6.82 | 9.12 | 228.95 | 233.90 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 36 | 2.44 | 5.04 | 6.13 | 95.94 | 101.50 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 36 | 2.79 | 7.78 | 9.11 | 152.98 | 158.60 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 36 | 6.87 | 4.79 | 155.13 | 140.65 | 146.10 |
| `lmsavail_readers.1.6rmrm20wp7xvzqo8sakiay5fo` | 21 | 33.90 | 128.39 | 161.61 | 237.97 | 265.90 |
| `lmsavail_readers.1.qvkdcbo6knfdxo0e0cowk94ad` | 14 | 2.23 | 4.96 | 5.46 | 267.56 | 268.50 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 36 | 2.17 | 5.90 | 7.59 | 307.88 | 309.00 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 36 | 4.90 | 10.95 | 35.15 | 34.97 | 45.59 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 36 | 2–2 | 2–2 |
| `lmsavail_books-command` | 36 | 2–2 | 2–2 |
| `lmsavail_books-query` | 36 | 2–2 | 2–2 |
| `lmsavail_mongo` | 36 | 1–1 | 1–1 |
| `lmsavail_postgres` | 36 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 36 | 1–1 | 1–1 |
| `lmsavail_readers` | 36 | 1–2 | 2–2 |
| `lmsavail_traefik` | 36 | 1–1 | 1–1 |
