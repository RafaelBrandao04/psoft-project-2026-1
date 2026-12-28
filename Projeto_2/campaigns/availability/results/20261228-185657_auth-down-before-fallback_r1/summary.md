# Resumo de Execução — `20261228-185657_auth-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `auth-down` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:56:57Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1483 | 11.98 | 7.13 | 18.99 | 132.61 | 502.76 | 4.181 | 99.865 | 95.82 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1421`, `4xx=60`, `5xx=2`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 125 | 124 | 99.200 | 1 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.3 | primeira falha observada |
| TTR | 1.3 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:58:04.706Z` | `fault_injected` | all replicas of lms-authnusers killed and kept down for 40 s |
| `2026-12-28T18:58:44.642Z` | `dependency_returning` | authnusers started again (2 replica(s)) |
| `2026-12-28T18:59:06.229Z` | `dependency_back` | authnusers healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 58 | 2.21 | 4.07 | 4.36 | 44.73 | 51.65 |
| `lmsavail_authnusers.1.i7kehhu8u1fpw08imp75fajfc` | 25 | 33.67 | 120.06 | 152.02 | 239.40 | 266.20 |
| `lmsavail_authnusers.1.snpxjwfaxlrfyc14hzuaiulys` | 15 | 8.87 | 14.20 | 16.62 | 306.07 | 307.30 |
| `lmsavail_authnusers.2.vtq68tczrbcp95dz6fcpq72jz` | 15 | 6.25 | 16.72 | 18.99 | 267.79 | 268.40 |
| `lmsavail_authnusers.2.w8xlv78xpdsu2ft9zm3w32z5b` | 25 | 33.62 | 119.91 | 150.51 | 256.11 | 284.40 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 59 | 1.90 | 5.12 | 5.77 | 315.79 | 321.00 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 59 | 2.02 | 5.22 | 7.61 | 312.94 | 318.10 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 59 | 2.98 | 6.55 | 7.75 | 235.73 | 240.00 |
| `lmsavail_books-query.2.t8wvnxd2zp75oo36x108g80gr` | 59 | 2.86 | 5.86 | 6.82 | 233.85 | 239.10 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 59 | 4.09 | 5.18 | 49.95 | 93.55 | 98.79 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 59 | 2.21 | 7.60 | 10.67 | 159.83 | 178.50 |
| `lmsavail_rabbitmq.1.75uw82k8x8z9y3h3wqnlw938f` | 59 | 7.06 | 5.42 | 243.57 | 146.70 | 209.30 |
| `lmsavail_readers.1.d42q7839oi4bvit57gerf1tp4` | 59 | 1.99 | 5.36 | 6.88 | 278.09 | 279.90 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 59 | 1.95 | 5.48 | 6.58 | 309.76 | 311.50 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 59 | 4.68 | 10.49 | 34.52 | 42.81 | 44.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 59 | 0–2 | 0–2 |
| `lmsavail_books-command` | 59 | 2–2 | 2–2 |
| `lmsavail_books-query` | 59 | 2–2 | 2–2 |
| `lmsavail_mongo` | 59 | 1–1 | 1–1 |
| `lmsavail_postgres` | 59 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 59 | 1–1 | 1–1 |
| `lmsavail_readers` | 59 | 2–2 | 2–2 |
| `lmsavail_traefik` | 59 | 1–1 | 1–1 |
