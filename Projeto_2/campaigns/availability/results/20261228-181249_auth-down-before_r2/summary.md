# Resumo de Execução — `20261228-181250_auth-down-before_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `auth-down-before` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:12:50Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1451 | 11.97 | 8.58 | 40.09 | 144.41 | 10000.71 | 3.997 | 99.793 | 96.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1393`, `4xx=55`, `5xx=0`, `transporte/timeout=3`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 119 | 97.541 | 3 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 9.6 | primeira falha observada |
| TTR | 12.6 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:13:59.369Z` | `fault_injected` | all replicas of lms-authnusers killed and kept down for 40 s |
| `2026-12-28T18:14:39.289Z` | `dependency_returning` | authnusers started again (2 replica(s)) |
| `2026-12-28T18:14:57.366Z` | `dependency_back` | authnusers healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 56 | 2.51 | 4.52 | 11.43 | 42.09 | 55.68 |
| `lmsavail_authnusers.1.q7ti2fwolf7cvuq9mm3sncz9e` | 23 | 38.16 | 120.02 | 152.97 | 260.89 | 290.70 |
| `lmsavail_authnusers.1.v9d0yyb9fz1xb2gf3owv59zct` | 15 | 7.11 | 14.48 | 15.59 | 258.80 | 260.20 |
| `lmsavail_authnusers.2.t1yt1efrk5fwn5qh387sxjcpn` | 23 | 37.79 | 119.22 | 153.67 | 251.42 | 278.10 |
| `lmsavail_authnusers.2.vmo0605h4qkx2fc8okegj2abr` | 15 | 9.48 | 15.87 | 18.41 | 262.73 | 263.90 |
| `lmsavail_books-command.1.rfyjimzq89ge6o6b96uq2hkjm` | 57 | 3.36 | 7.41 | 25.08 | 302.89 | 307.00 |
| `lmsavail_books-command.2.5vrn2wmodxrzrm2btgotf1skt` | 57 | 3.25 | 7.34 | 8.54 | 312.29 | 316.10 |
| `lmsavail_books-query.1.sz92aix58vou0citp6pm1kj86` | 57 | 4.07 | 8.54 | 9.69 | 230.05 | 235.60 |
| `lmsavail_books-query.2.yprqfdkmp5jed3ku3u59ryrvm` | 57 | 3.80 | 7.02 | 9.74 | 229.10 | 234.50 |
| `lmsavail_mongo.1.7csvj5xwyn285d533dp8v7jma` | 57 | 3.44 | 6.17 | 7.46 | 99.63 | 104.60 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 57 | 2.57 | 8.01 | 15.27 | 155.76 | 170.80 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 57 | 7.37 | 4.92 | 267.92 | 162.29 | 167.20 |
| `lmsavail_readers.1.qbelvfrqf6j2i92mw3a7galcg` | 57 | 2.78 | 6.81 | 8.31 | 259.97 | 265.10 |
| `lmsavail_readers.2.nw3x1e5uo74i5n8jz349em4cl` | 57 | 3.09 | 7.64 | 8.31 | 262.88 | 265.50 |
| `lmsavail_traefik.1.q5dy2mpo9myaq5bzfimou0vui` | 57 | 4.42 | 11.34 | 14.01 | 42.35 | 56.80 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 57 | 0–2 | 0–2 |
| `lmsavail_books-command` | 57 | 2–2 | 2–2 |
| `lmsavail_books-query` | 57 | 2–2 | 2–2 |
| `lmsavail_mongo` | 57 | 1–1 | 1–1 |
| `lmsavail_postgres` | 57 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 57 | 1–1 | 1–1 |
| `lmsavail_readers` | 57 | 2–2 | 2–2 |
| `lmsavail_traefik` | 57 | 1–1 | 1–1 |
