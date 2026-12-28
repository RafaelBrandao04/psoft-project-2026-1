# Resumo de Execução — `20261228-184830_replica-kill-readers_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `replica-kill-readers` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:48:30Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 910 | 11.97 | 7.34 | 123.18 | 146.36 | 1514.05 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=910`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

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
| `2026-12-28T18:49:37.587Z` | `fault_injected` | docker kill of 1 of 2 replicas of readers |
| `2026-12-28T18:49:39.827Z` | `fault_detected` | the gateway stopped using the dead replica of readers |
| `2026-12-28T18:49:51.241Z` | `redundancy_restored` | 2 replicas of readers in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 35 | 2.32 | 4.00 | 4.88 | 33.89 | 38.45 |
| `lmsavail_authnusers.1.snpxjwfaxlrfyc14hzuaiulys` | 36 | 5.68 | 14.18 | 16.22 | 304.96 | 306.00 |
| `lmsavail_authnusers.2.vtq68tczrbcp95dz6fcpq72jz` | 36 | 8.84 | 16.36 | 17.32 | 265.65 | 266.30 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 36 | 1.81 | 5.33 | 5.46 | 308.58 | 309.60 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 36 | 2.44 | 5.39 | 16.56 | 308.90 | 314.40 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 36 | 2.90 | 6.06 | 6.40 | 234.36 | 234.90 |
| `lmsavail_books-query.2.t8wvnxd2zp75oo36x108g80gr` | 36 | 3.29 | 6.23 | 13.74 | 231.59 | 236.60 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 36 | 3.42 | 5.30 | 6.62 | 95.19 | 99.43 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 36 | 2.23 | 7.03 | 7.51 | 152.99 | 155.00 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 36 | 10.67 | 5.07 | 252.21 | 140.36 | 145.40 |
| `lmsavail_readers.1.6rmrm20wp7xvzqo8sakiay5fo` | 15 | 2.38 | 5.75 | 6.97 | 264.01 | 266.10 |
| `lmsavail_readers.1.d42q7839oi4bvit57gerf1tp4` | 21 | 33.00 | 124.06 | 154.72 | 237.32 | 265.80 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 36 | 2.11 | 5.28 | 5.38 | 308.24 | 309.60 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 36 | 4.61 | 10.78 | 13.61 | 35.15 | 36.38 |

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
