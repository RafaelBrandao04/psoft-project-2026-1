# Resumo de Execução — `20261228-190004_auth-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `auth-down` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:00:04Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1455 | 11.97 | 7.15 | 19.38 | 133.39 | 502.42 | 4.055 | 99.725 | 95.95 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1396`, `4xx=55`, `5xx=4`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 118 | 96.721 | 4 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.0 | primeira falha observada |
| TTR | 4.0 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:01:11.981Z` | `fault_injected` | all replicas of lms-authnusers killed and kept down for 40 s |
| `2026-12-28T19:01:51.908Z` | `dependency_returning` | authnusers started again (2 replica(s)) |
| `2026-12-28T19:02:11.026Z` | `dependency_back` | authnusers healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 57 | 2.23 | 3.73 | 4.35 | 35.89 | 41.10 |
| `lmsavail_authnusers.1.i7kehhu8u1fpw08imp75fajfc` | 15 | 8.35 | 16.51 | 17.41 | 268.20 | 270.20 |
| `lmsavail_authnusers.1.j3qbhn9rryra040j1ksh09hhw` | 24 | 35.57 | 119.57 | 158.64 | 232.14 | 257.40 |
| `lmsavail_authnusers.2.ip16sfj10b41uyi7ucsje6z49` | 24 | 35.13 | 120.95 | 161.03 | 236.54 | 263.70 |
| `lmsavail_authnusers.2.w8xlv78xpdsu2ft9zm3w32z5b` | 15 | 7.99 | 14.70 | 16.06 | 287.63 | 289.40 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 58 | 1.79 | 4.81 | 5.12 | 315.97 | 321.80 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 58 | 1.96 | 5.07 | 5.65 | 313.13 | 314.50 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 58 | 2.77 | 5.94 | 8.57 | 235.89 | 237.10 |
| `lmsavail_books-query.2.t8wvnxd2zp75oo36x108g80gr` | 58 | 2.81 | 6.00 | 6.78 | 234.10 | 240.00 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 58 | 2.69 | 5.00 | 6.04 | 93.45 | 98.28 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 58 | 2.35 | 8.36 | 9.44 | 165.89 | 186.20 |
| `lmsavail_rabbitmq.1.75uw82k8x8z9y3h3wqnlw938f` | 58 | 6.43 | 4.95 | 255.47 | 147.53 | 152.40 |
| `lmsavail_readers.1.d42q7839oi4bvit57gerf1tp4` | 58 | 1.84 | 4.68 | 5.61 | 278.93 | 284.50 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 58 | 1.74 | 5.02 | 6.32 | 309.64 | 314.00 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 58 | 4.44 | 11.78 | 18.18 | 43.32 | 54.67 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 58 | 0–2 | 0–2 |
| `lmsavail_books-command` | 58 | 2–2 | 2–2 |
| `lmsavail_books-query` | 58 | 2–2 | 2–2 |
| `lmsavail_mongo` | 58 | 1–1 | 1–1 |
| `lmsavail_postgres` | 58 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 58 | 1–1 | 1–1 |
| `lmsavail_readers` | 58 | 2–2 | 2–2 |
| `lmsavail_traefik` | 58 | 1–1 | 1–1 |
