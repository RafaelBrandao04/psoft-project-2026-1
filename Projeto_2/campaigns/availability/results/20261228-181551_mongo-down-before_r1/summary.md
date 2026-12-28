# Resumo de Execução — `20261228-181551_mongo-down-before_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-down-before` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:15:51Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1277 | 11.98 | 11.23 | 3008.03 | 3011.04 | 3026.52 | 26.782 | 73.218 | 73.22 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=935`, `4xx=0`, `5xx=342`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 108 | 63 | 58.333 | 45 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.3 | primeira falha observada |
| TTR | 47.3 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:16:59.746Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2026-12-28T18:17:39.617Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T18:17:43.847Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 49 | 2.35 | 4.07 | 4.48 | 47.20 | 60.62 |
| `lmsavail_authnusers.1.q7ti2fwolf7cvuq9mm3sncz9e` | 51 | 8.12 | 16.18 | 23.47 | 284.79 | 287.50 |
| `lmsavail_authnusers.2.t1yt1efrk5fwn5qh387sxjcpn` | 51 | 8.41 | 18.00 | 35.19 | 278.62 | 284.00 |
| `lmsavail_books-command.1.rfyjimzq89ge6o6b96uq2hkjm` | 51 | 4.79 | 10.46 | 95.59 | 308.22 | 313.30 |
| `lmsavail_books-command.2.5vrn2wmodxrzrm2btgotf1skt` | 51 | 2.93 | 8.12 | 8.58 | 316.89 | 320.60 |
| `lmsavail_books-query.1.sz92aix58vou0citp6pm1kj86` | 51 | 3.94 | 9.62 | 24.67 | 233.40 | 239.30 |
| `lmsavail_books-query.2.yprqfdkmp5jed3ku3u59ryrvm` | 51 | 4.50 | 10.29 | 28.99 | 233.21 | 237.30 |
| `lmsavail_mongo.1.7csvj5xwyn285d533dp8v7jma` | 15 | 2.06 | 4.93 | 5.08 | 101.42 | 103.30 |
| `lmsavail_mongo.1.9w5z1e6zq7u0y7rz4nq5pk77b` | 17 | 9.26 | 25.31 | 78.52 | 208.69 | 217.80 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 51 | 2.95 | 8.31 | 12.83 | 171.87 | 173.10 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 51 | 8.68 | 10.02 | 274.60 | 161.31 | 166.60 |
| `lmsavail_readers.1.qbelvfrqf6j2i92mw3a7galcg` | 51 | 2.16 | 5.16 | 5.96 | 266.02 | 270.30 |
| `lmsavail_readers.2.nw3x1e5uo74i5n8jz349em4cl` | 51 | 2.45 | 6.63 | 16.04 | 267.17 | 273.80 |
| `lmsavail_traefik.1.q5dy2mpo9myaq5bzfimou0vui` | 51 | 4.48 | 10.71 | 11.51 | 51.55 | 67.89 |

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
