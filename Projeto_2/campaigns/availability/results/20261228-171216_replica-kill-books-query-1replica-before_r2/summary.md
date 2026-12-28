# Resumo de Execução — `20261228-171217_replica-kill-books-query-1replica-before_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `replica-kill-books-query-1replica-before` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T17:12:17Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 906 | 11.96 | 8.76 | 134.77 | 10000.34 | 10001.02 | 11.589 | 97.130 | 88.41 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=801`, `4xx=79`, `5xx=1`, `transporte/timeout=25`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 76 | 71 | 93.421 | 4 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 3.5 | events.csv |
| TTR | 14.2 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T17:13:24.786Z` | `fault_injected` | docker kill of 1 of 1 replicas of books-query |
| `2026-12-28T17:13:28.306Z` | `fault_detected` | the gateway stopped using the dead replica of books-query |
| `2026-12-28T17:13:38.221Z` | `redundancy_restored` | 1 replicas of books-query in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 36 | 2.37 | 4.22 | 5.60 | 33.92 | 37.83 |
| `lmsavail_authnusers.1.hanyiu9o6jn9ph6bd0fdkqqll` | 37 | 13.93 | 19.06 | 20.46 | 321.45 | 322.70 |
| `lmsavail_books-command.1.ubz9ke56gugm495jymxraytp2` | 37 | 3.12 | 6.58 | 8.58 | 328.22 | 333.20 |
| `lmsavail_books-query.1.86dzb3908ovwthtsmu2tv6hr6` | 21 | 34.70 | 115.94 | 145.34 | 207.27 | 228.10 |
| `lmsavail_books-query.1.kw44ru9tlrzx8fro59w0otjtd` | 15 | 5.34 | 8.48 | 10.50 | 230.09 | 234.80 |
| `lmsavail_mongo.1.ragsot99yf0hs55btmfd59zms` | 37 | 2.64 | 5.29 | 5.37 | 122.56 | 127.30 |
| `lmsavail_postgres.1.51al6tlilr5br5pz2ym3eqom0` | 37 | 2.11 | 7.43 | 7.82 | 100.25 | 105.70 |
| `lmsavail_rabbitmq.1.k2b83syqsjyvhc9dzsctn7klv` | 37 | 8.70 | 4.71 | 242.87 | 114.24 | 119.20 |
| `lmsavail_readers.1.ludcwvr6zdj006vwp1idmsdfo` | 37 | 2.99 | 6.18 | 17.87 | 318.41 | 324.20 |
| `lmsavail_traefik.1.74vdxv6prtw2iushyjyemolw7` | 37 | 4.70 | 11.56 | 37.70 | 33.79 | 35.71 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 37 | 1–1 | 1–1 |
| `lmsavail_books-command` | 37 | 1–1 | 1–1 |
| `lmsavail_books-query` | 37 | 0–1 | 1–1 |
| `lmsavail_mongo` | 37 | 1–1 | 1–1 |
| `lmsavail_postgres` | 37 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 37 | 1–1 | 1–1 |
| `lmsavail_readers` | 37 | 1–1 | 1–1 |
| `lmsavail_traefik` | 37 | 1–1 | 1–1 |
