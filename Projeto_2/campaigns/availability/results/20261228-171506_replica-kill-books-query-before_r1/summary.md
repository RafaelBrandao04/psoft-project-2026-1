# Resumo de Execução — `20261228-171506_replica-kill-books-query-before_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `replica-kill-books-query-before` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T17:15:06Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 960 | 11.95 | 10.00 | 137.07 | 4344.68 | 10000.86 | 1.042 | 98.958 | 98.96 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=950`, `4xx=0`, `5xx=0`, `transporte/timeout=10`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 81 | 78 | 96.296 | 3 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.7 | events.csv |
| TTR | 12.8 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T17:16:15.230Z` | `fault_injected` | docker kill of 1 of 2 replicas of books-query |
| `2026-12-28T17:16:17.921Z` | `fault_detected` | the gateway stopped using the dead replica of books-query |
| `2026-12-28T17:16:33.077Z` | `redundancy_restored` | 2 replicas of books-query in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 37 | 2.30 | 3.51 | 5.68 | 37.74 | 47.46 |
| `lmsavail_authnusers.1.1mnaodtckhf6dl7wvi8927lit` | 38 | 8.19 | 18.18 | 23.38 | 259.72 | 264.80 |
| `lmsavail_authnusers.2.i81ceur2hz5nd1g4384lku5jv` | 38 | 9.57 | 18.17 | 40.33 | 264.13 | 266.40 |
| `lmsavail_books-command.1.skbr4chs2689tib5i6mm5135b` | 38 | 3.16 | 7.18 | 18.29 | 303.25 | 309.50 |
| `lmsavail_books-command.2.e3hl6qhojvce99pasxb9y5noz` | 38 | 3.53 | 7.46 | 8.06 | 304.12 | 310.60 |
| `lmsavail_books-query.1.3r3iof2x746o519oosv2qufti` | 15 | 4.84 | 9.54 | 10.14 | 227.91 | 228.80 |
| `lmsavail_books-query.1.ufu404wrr2ewrifyly4w2d7gx` | 23 | 32.53 | 126.31 | 141.45 | 238.72 | 263.20 |
| `lmsavail_books-query.2.wxpu2eswpfb7vihzulaqgi73j` | 38 | 4.99 | 11.45 | 15.88 | 227.96 | 231.30 |
| `lmsavail_mongo.1.ragsot99yf0hs55btmfd59zms` | 38 | 2.42 | 5.57 | 6.45 | 116.86 | 120.30 |
| `lmsavail_postgres.1.51al6tlilr5br5pz2ym3eqom0` | 38 | 2.62 | 8.72 | 10.38 | 154.12 | 155.10 |
| `lmsavail_rabbitmq.1.k2b83syqsjyvhc9dzsctn7klv` | 38 | 9.06 | 5.02 | 284.23 | 112.65 | 113.60 |
| `lmsavail_readers.1.xf168a1ja4mzbqrlewrohqlmu` | 38 | 3.32 | 7.08 | 8.49 | 262.41 | 267.80 |
| `lmsavail_readers.2.mzkryuaaabwtcozqy0yukez7w` | 38 | 3.62 | 7.31 | 26.73 | 265.26 | 270.10 |
| `lmsavail_traefik.1.74vdxv6prtw2iushyjyemolw7` | 38 | 4.71 | 11.07 | 13.59 | 41.51 | 44.56 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 38 | 2–2 | 2–2 |
| `lmsavail_books-command` | 38 | 2–2 | 2–2 |
| `lmsavail_books-query` | 38 | 1–2 | 2–2 |
| `lmsavail_mongo` | 38 | 1–1 | 1–1 |
| `lmsavail_postgres` | 38 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 38 | 1–1 | 1–1 |
| `lmsavail_readers` | 38 | 2–2 | 2–2 |
| `lmsavail_traefik` | 38 | 1–1 | 1–1 |
