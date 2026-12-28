# Resumo de Execução — `20261228-190655_mongo-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-down` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:06:55Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1278 | 11.98 | 10.67 | 3007.39 | 3008.45 | 3012.39 | 26.761 | 73.239 | 73.24 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=936`, `4xx=0`, `5xx=342`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 107 | 64 | 59.813 | 43 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 3.0 | primeira falha observada |
| TTR | 46.0 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:08:01.992Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2026-12-28T19:08:41.921Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T19:08:46.146Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 49 | 2.21 | 3.87 | 4.42 | 44.32 | 53.70 |
| `lmsavail_authnusers.1.j3qbhn9rryra040j1ksh09hhw` | 50 | 8.41 | 16.92 | 18.10 | 266.18 | 271.60 |
| `lmsavail_authnusers.2.ip16sfj10b41uyi7ucsje6z49` | 50 | 6.95 | 15.29 | 16.25 | 269.02 | 271.50 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 50 | 18.73 | 98.90 | 100.61 | 318.38 | 319.70 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 50 | 26.62 | 98.59 | 109.77 | 316.40 | 321.10 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 50 | 3.21 | 6.50 | 9.60 | 238.25 | 243.00 |
| `lmsavail_books-query.2.t8wvnxd2zp75oo36x108g80gr` | 50 | 2.94 | 6.05 | 9.08 | 237.02 | 241.90 |
| `lmsavail_mongo.1.scmwv86zif0jdzosz66uvx4pt` | 16 | 6.71 | 22.69 | 68.45 | 213.31 | 218.30 |
| `lmsavail_mongo.1.vwjimdjwx4ec9np3lv3rj0trs` | 15 | 4.20 | 5.99 | 6.10 | 197.52 | 204.60 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 50 | 4.36 | 12.01 | 16.13 | 188.87 | 194.30 |
| `lmsavail_rabbitmq.1.75uw82k8x8z9y3h3wqnlw938f` | 50 | 7.81 | 5.92 | 272.69 | 145.15 | 150.40 |
| `lmsavail_readers.1.d42q7839oi4bvit57gerf1tp4` | 50 | 1.83 | 5.04 | 5.59 | 277.87 | 282.10 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 50 | 3.32 | 6.08 | 65.73 | 301.52 | 306.80 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 50 | 4.77 | 10.48 | 11.75 | 74.65 | 88.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 50 | 2–2 | 2–2 |
| `lmsavail_books-command` | 50 | 2–2 | 2–2 |
| `lmsavail_books-query` | 50 | 2–2 | 2–2 |
| `lmsavail_mongo` | 50 | 0–1 | 0–1 |
| `lmsavail_postgres` | 50 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 50 | 1–1 | 1–1 |
| `lmsavail_readers` | 50 | 2–2 | 2–2 |
| `lmsavail_traefik` | 50 | 1–1 | 1–1 |
