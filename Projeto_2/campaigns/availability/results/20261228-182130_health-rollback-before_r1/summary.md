# Resumo de Execução — `20261228-182130_health-rollback-before_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `health-rollback-before` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:21:30Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2129 | 11.99 | 7.13 | 122.13 | 134.50 | 252.46 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2129`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 178 | 178 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 109.9 | events.csv |
| TTR | 115.0 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:22:38.132Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB and reports it in its readiness |
| `2026-12-28T18:24:28.025Z` | `fault_detected` | Swarm failed the health check policy and started the rollback |
| `2026-12-28T18:24:33.143Z` | `recovered` | rollback_completed, previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 82 | 2.51 | 4.64 | 12.10 | 59.20 | 76.88 |
| `lmsavail_authnusers.1.q7ti2fwolf7cvuq9mm3sncz9e` | 83 | 7.81 | 15.94 | 30.42 | 275.74 | 283.80 |
| `lmsavail_authnusers.2.t1yt1efrk5fwn5qh387sxjcpn` | 83 | 6.89 | 15.91 | 17.34 | 276.15 | 280.80 |
| `lmsavail_books-command.1.rfyjimzq89ge6o6b96uq2hkjm` | 83 | 1.90 | 5.20 | 5.99 | 312.82 | 316.00 |
| `lmsavail_books-command.2.5vrn2wmodxrzrm2btgotf1skt` | 83 | 2.21 | 5.77 | 6.72 | 318.52 | 320.30 |
| `lmsavail_books-query.1.2t1x6yft675iv28wswdm272r7` | 49 | 12.99 | 109.01 | 149.68 | 273.85 | 299.70 |
| `lmsavail_books-query.1.sz92aix58vou0citp6pm1kj86` | 83 | 2.89 | 6.20 | 6.71 | 235.54 | 240.40 |
| `lmsavail_books-query.2.yprqfdkmp5jed3ku3u59ryrvm` | 83 | 2.84 | 6.16 | 7.31 | 235.42 | 236.30 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 83 | 4.03 | 5.11 | 59.03 | 142.39 | 187.70 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 83 | 2.19 | 7.34 | 8.46 | 171.36 | 173.50 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 83 | 5.40 | 5.00 | 233.55 | 153.08 | 160.50 |
| `lmsavail_readers.1.qbelvfrqf6j2i92mw3a7galcg` | 83 | 2.05 | 5.26 | 9.43 | 268.71 | 273.60 |
| `lmsavail_readers.2.nw3x1e5uo74i5n8jz349em4cl` | 83 | 1.74 | 4.91 | 5.64 | 268.85 | 274.10 |
| `lmsavail_traefik.1.q5dy2mpo9myaq5bzfimou0vui` | 83 | 3.80 | 9.43 | 10.94 | 67.45 | 72.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 83 | 2–2 | 2–2 |
| `lmsavail_books-command` | 83 | 2–2 | 2–2 |
| `lmsavail_books-query` | 83 | 2–2 | 2–2 |
| `lmsavail_mongo` | 83 | 1–1 | 1–1 |
| `lmsavail_postgres` | 83 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 83 | 1–1 | 1–1 |
| `lmsavail_readers` | 83 | 2–2 | 2–2 |
| `lmsavail_traefik` | 83 | 1–1 | 1–1 |
