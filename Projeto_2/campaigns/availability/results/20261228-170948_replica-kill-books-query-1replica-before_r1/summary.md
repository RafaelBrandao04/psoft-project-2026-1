# Resumo de Execução — `20261228-170948_replica-kill-books-query-1replica-before_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `replica-kill-books-query-1replica-before` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T17:09:48Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1015 | 11.96 | 10.13 | 139.45 | 10000.26 | 10001.43 | 17.241 | 98.424 | 82.76 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=840`, `4xx=159`, `5xx=1`, `transporte/timeout=15`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 86 | 83 | 96.512 | 2 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.0 | events.csv |
| TTR | 12.1 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T17:10:55.866Z` | `fault_injected` | docker kill of 1 of 1 replicas of books-query |
| `2026-12-28T17:10:57.872Z` | `fault_detected` | the gateway stopped using the dead replica of books-query |
| `2026-12-28T17:11:18.135Z` | `redundancy_restored` | 1 replicas of books-query in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 39 | 2.21 | 2.73 | 3.03 | 34.13 | 37.25 |
| `lmsavail_authnusers.1.hanyiu9o6jn9ph6bd0fdkqqll` | 40 | 15.96 | 26.56 | 34.18 | 318.15 | 325.00 |
| `lmsavail_books-command.1.ubz9ke56gugm495jymxraytp2` | 40 | 5.04 | 9.19 | 26.84 | 323.22 | 326.80 |
| `lmsavail_books-query.1.55h4wfzhe63itf21gtjchh145` | 15 | 7.43 | 13.36 | 13.77 | 279.41 | 285.40 |
| `lmsavail_books-query.1.kw44ru9tlrzx8fro59w0otjtd` | 25 | 32.62 | 131.99 | 155.63 | 208.69 | 228.40 |
| `lmsavail_mongo.1.ragsot99yf0hs55btmfd59zms` | 40 | 3.05 | 5.20 | 5.58 | 122.73 | 126.90 |
| `lmsavail_postgres.1.51al6tlilr5br5pz2ym3eqom0` | 40 | 2.51 | 8.54 | 9.31 | 99.93 | 101.00 |
| `lmsavail_rabbitmq.1.k2b83syqsjyvhc9dzsctn7klv` | 40 | 10.32 | 5.38 | 299.82 | 114.23 | 119.40 |
| `lmsavail_readers.1.ludcwvr6zdj006vwp1idmsdfo` | 40 | 3.97 | 7.14 | 8.57 | 314.43 | 316.30 |
| `lmsavail_traefik.1.74vdxv6prtw2iushyjyemolw7` | 40 | 4.71 | 11.37 | 17.77 | 33.02 | 38.52 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 40 | 1–1 | 1–1 |
| `lmsavail_books-command` | 40 | 1–1 | 1–1 |
| `lmsavail_books-query` | 40 | 0–1 | 1–1 |
| `lmsavail_mongo` | 40 | 1–1 | 1–1 |
| `lmsavail_postgres` | 40 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 40 | 1–1 | 1–1 |
| `lmsavail_readers` | 40 | 1–1 | 1–1 |
| `lmsavail_traefik` | 40 | 1–1 | 1–1 |
