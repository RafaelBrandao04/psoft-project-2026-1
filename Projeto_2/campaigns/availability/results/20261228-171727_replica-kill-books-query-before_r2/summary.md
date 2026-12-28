# Resumo de Execução — `20261228-171727_replica-kill-books-query-before_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `replica-kill-books-query-before` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T17:17:27Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 965 | 11.98 | 8.84 | 132.59 | 10000.26 | 10001.05 | 1.347 | 98.653 | 98.65 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=952`, `4xx=0`, `5xx=1`, `transporte/timeout=12`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 82 | 78 | 95.122 | 3 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 3.5 | events.csv |
| TTR | 13.3 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T17:18:34.700Z` | `fault_injected` | docker kill of 1 of 2 replicas of books-query |
| `2026-12-28T17:18:38.177Z` | `fault_detected` | the gateway stopped using the dead replica of books-query |
| `2026-12-28T17:18:52.981Z` | `redundancy_restored` | 2 replicas of books-query in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 37 | 2.26 | 3.14 | 4.43 | 38.62 | 44.71 |
| `lmsavail_authnusers.1.1mnaodtckhf6dl7wvi8927lit` | 38 | 6.49 | 16.64 | 18.19 | 263.45 | 267.70 |
| `lmsavail_authnusers.2.i81ceur2hz5nd1g4384lku5jv` | 38 | 9.52 | 16.60 | 20.32 | 267.17 | 268.80 |
| `lmsavail_books-command.1.skbr4chs2689tib5i6mm5135b` | 38 | 2.67 | 6.55 | 16.47 | 307.68 | 312.70 |
| `lmsavail_books-command.2.e3hl6qhojvce99pasxb9y5noz` | 38 | 2.72 | 6.28 | 22.31 | 309.09 | 312.00 |
| `lmsavail_books-query.1.bb5llnkymk4rm19ty49ixlb7f` | 23 | 31.32 | 124.87 | 139.63 | 223.56 | 248.70 |
| `lmsavail_books-query.1.ufu404wrr2ewrifyly4w2d7gx` | 15 | 3.98 | 7.05 | 7.36 | 262.41 | 264.00 |
| `lmsavail_books-query.2.wxpu2eswpfb7vihzulaqgi73j` | 38 | 3.72 | 8.25 | 13.34 | 230.84 | 232.00 |
| `lmsavail_mongo.1.ragsot99yf0hs55btmfd59zms` | 38 | 2.28 | 5.18 | 5.91 | 111.83 | 116.30 |
| `lmsavail_postgres.1.51al6tlilr5br5pz2ym3eqom0` | 38 | 2.48 | 8.39 | 8.97 | 154.38 | 158.80 |
| `lmsavail_rabbitmq.1.k2b83syqsjyvhc9dzsctn7klv` | 38 | 9.62 | 5.25 | 302.03 | 111.11 | 115.40 |
| `lmsavail_readers.1.xf168a1ja4mzbqrlewrohqlmu` | 38 | 2.30 | 5.66 | 7.21 | 266.33 | 270.40 |
| `lmsavail_readers.2.mzkryuaaabwtcozqy0yukez7w` | 38 | 2.53 | 5.54 | 6.32 | 268.83 | 270.10 |
| `lmsavail_traefik.1.74vdxv6prtw2iushyjyemolw7` | 38 | 4.48 | 11.53 | 15.15 | 44.28 | 58.58 |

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
