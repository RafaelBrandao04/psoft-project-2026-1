# Resumo de Execução — `20261228-183757_service-update-before_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `service-update-before` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T18:37:57Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1344 | 11.96 | 10.16 | 127.39 | 161.12 | 535.31 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1344`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 113 | 113 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T18:39:04.802Z` | `update_started` | rolling update of books-command and books-query to lms-books-local:2.0.2-gate |
| `2026-12-28T18:39:54.474Z` | `update_finished` | books-command: completed, books-query: completed |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 52 | 2.48 | 4.15 | 6.38 | 41.87 | 53.88 |
| `lmsavail_authnusers.1.gclrb889szifi37f6k65acb6r` | 53 | 9.61 | 17.02 | 20.05 | 260.93 | 263.50 |
| `lmsavail_authnusers.2.tjy0f36goapimjbh7uiu1cx3c` | 53 | 7.32 | 16.83 | 18.66 | 274.49 | 282.30 |
| `lmsavail_books-command.1.5cad5pll1moerkbogq9byp9k0` | 38 | 25.37 | 116.85 | 143.71 | 298.98 | 327.60 |
| `lmsavail_books-command.1.ummho9fc7ps1h4q20x5g97a5r` | 24 | 2.99 | 7.43 | 10.26 | 302.38 | 304.00 |
| `lmsavail_books-command.2.67v9onaq8tc065twomhdjt4ld` | 30 | 31.50 | 116.57 | 137.69 | 302.34 | 337.00 |
| `lmsavail_books-command.2.trk4khlp471p31hkc0tzjynj1` | 31 | 4.30 | 7.87 | 27.39 | 300.25 | 301.60 |
| `lmsavail_books-query.1.64s60wa95h2f87k0m68mpx3fk` | 31 | 4.27 | 7.71 | 11.31 | 226.26 | 228.90 |
| `lmsavail_books-query.1.zxemcvmzw9qce5o5bmf026fsb` | 30 | 25.29 | 116.78 | 137.75 | 223.47 | 244.00 |
| `lmsavail_books-query.2.papcadh7e6qnxbyu1iu8mzds3` | 24 | 4.55 | 8.31 | 8.40 | 226.41 | 227.60 |
| `lmsavail_books-query.2.qckiea6horh2yqynrz54bj7qe` | 38 | 20.49 | 115.41 | 143.32 | 230.49 | 248.30 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 53 | 3.96 | 5.59 | 5.84 | 97.82 | 105.50 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 53 | 2.84 | 8.40 | 9.54 | 156.65 | 171.80 |
| `lmsavail_rabbitmq.1.rxz2x8eupeuxuqbjilprspz8k` | 53 | 5.76 | 6.23 | 171.44 | 141.47 | 143.70 |
| `lmsavail_readers.1.0dcdnay4de9o1de8zapyb1u20` | 53 | 3.29 | 7.01 | 32.57 | 260.55 | 266.50 |
| `lmsavail_readers.2.zx5fjh17ry1gful7yuki5z6k2` | 53 | 3.40 | 7.30 | 29.65 | 271.70 | 275.10 |
| `lmsavail_traefik.1.q5dy2mpo9myaq5bzfimou0vui` | 53 | 5.09 | 13.49 | 29.49 | 70.59 | 80.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 53 | 2–2 | 2–2 |
| `lmsavail_books-command` | 53 | 2–3 | 2–2 |
| `lmsavail_books-query` | 53 | 2–3 | 2–2 |
| `lmsavail_mongo` | 53 | 1–1 | 1–1 |
| `lmsavail_postgres` | 53 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 53 | 1–1 | 1–1 |
| `lmsavail_readers` | 53 | 2–2 | 2–2 |
| `lmsavail_traefik` | 53 | 1–1 | 1–1 |
