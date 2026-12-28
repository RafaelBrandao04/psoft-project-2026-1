# Resumo de Execução — `20261228-181844_mongo-down-before_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-down-before` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:18:44Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1278 | 11.98 | 9.99 | 3007.18 | 3008.95 | 3012.06 | 26.526 | 73.474 | 73.47 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=939`, `4xx=0`, `5xx=339`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 108 | 64 | 59.259 | 44 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.3 | primeira falha observada |
| TTR | 46.3 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:19:52.738Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2026-12-28T18:20:32.679Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T18:20:36.857Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 50 | 2.42 | 4.39 | 5.68 | 42.04 | 48.73 |
| `lmsavail_authnusers.1.q7ti2fwolf7cvuq9mm3sncz9e` | 51 | 7.21 | 15.93 | 17.62 | 279.73 | 284.90 |
| `lmsavail_authnusers.2.t1yt1efrk5fwn5qh387sxjcpn` | 51 | 8.38 | 16.45 | 20.50 | 277.55 | 282.70 |
| `lmsavail_books-command.1.rfyjimzq89ge6o6b96uq2hkjm` | 51 | 3.15 | 9.91 | 22.72 | 312.13 | 314.20 |
| `lmsavail_books-command.2.5vrn2wmodxrzrm2btgotf1skt` | 51 | 3.62 | 6.17 | 65.40 | 318.44 | 324.00 |
| `lmsavail_books-query.1.sz92aix58vou0citp6pm1kj86` | 51 | 3.83 | 8.71 | 14.50 | 235.33 | 240.20 |
| `lmsavail_books-query.2.yprqfdkmp5jed3ku3u59ryrvm` | 51 | 3.56 | 7.83 | 15.05 | 235.23 | 236.30 |
| `lmsavail_mongo.1.9w5z1e6zq7u0y7rz4nq5pk77b` | 15 | 3.09 | 9.17 | 10.56 | 186.13 | 186.70 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 16 | 7.73 | 13.94 | 21.27 | 199.88 | 205.60 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 51 | 2.66 | 7.74 | 10.10 | 171.78 | 179.60 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 51 | 8.42 | 9.47 | 274.80 | 160.45 | 166.00 |
| `lmsavail_readers.1.qbelvfrqf6j2i92mw3a7galcg` | 51 | 2.06 | 5.52 | 6.98 | 267.20 | 273.40 |
| `lmsavail_readers.2.nw3x1e5uo74i5n8jz349em4cl` | 51 | 1.76 | 4.82 | 7.90 | 268.02 | 269.50 |
| `lmsavail_traefik.1.q5dy2mpo9myaq5bzfimou0vui` | 51 | 4.30 | 12.30 | 12.76 | 65.68 | 78.23 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 51 | 2–2 | 2–2 |
| `lmsavail_books-command` | 51 | 2–2 | 2–2 |
| `lmsavail_books-query` | 51 | 2–2 | 2–2 |
| `lmsavail_mongo` | 51 | 0–1 | 0–1 |
| `lmsavail_postgres` | 51 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 51 | 1–1 | 1–1 |
| `lmsavail_readers` | 51 | 2–2 | 2–2 |
| `lmsavail_traefik` | 51 | 1–1 | 1–1 |
