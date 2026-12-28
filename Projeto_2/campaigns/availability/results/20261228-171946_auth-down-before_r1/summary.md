# Resumo de Execução — `20261228-171947_auth-down-before_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `auth-down-before` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T17:19:47Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1452 | 11.97 | 7.84 | 41.62 | 149.03 | 10001.10 | 4.063 | 99.725 | 95.94 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1393`, `4xx=55`, `5xx=0`, `transporte/timeout=4`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 118 | 96.721 | 4 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 9.9 | primeira falha observada |
| TTR | 13.9 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T17:20:54.093Z` | `fault_injected` | all replicas of lms-authnusers killed and kept down for 40 s |
| `2026-12-28T17:21:34.029Z` | `dependency_returning` | authnusers started again (2 replica(s)) |
| `2026-12-28T17:21:52.982Z` | `dependency_back` | authnusers healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 56 | 2.33 | 4.04 | 4.75 | 40.20 | 48.75 |
| `lmsavail_authnusers.1.1mnaodtckhf6dl7wvi8927lit` | 14 | 9.20 | 15.57 | 16.14 | 264.55 | 265.90 |
| `lmsavail_authnusers.1.2cvw8tgsdh5a3ewth7ntwz4d0` | 24 | 38.62 | 124.83 | 148.13 | 240.38 | 271.50 |
| `lmsavail_authnusers.2.i81ceur2hz5nd1g4384lku5jv` | 14 | 5.95 | 14.24 | 16.02 | 268.26 | 268.80 |
| `lmsavail_authnusers.2.vjeksekak3di3tjpmun3csgj3` | 24 | 37.83 | 124.32 | 141.08 | 260.33 | 291.60 |
| `lmsavail_books-command.1.skbr4chs2689tib5i6mm5135b` | 57 | 2.23 | 5.72 | 6.35 | 308.60 | 313.40 |
| `lmsavail_books-command.2.e3hl6qhojvce99pasxb9y5noz` | 57 | 2.01 | 5.29 | 5.71 | 310.28 | 311.60 |
| `lmsavail_books-query.1.bb5llnkymk4rm19ty49ixlb7f` | 57 | 3.77 | 7.59 | 17.11 | 252.36 | 253.90 |
| `lmsavail_books-query.2.wxpu2eswpfb7vihzulaqgi73j` | 57 | 3.04 | 6.63 | 8.00 | 231.06 | 231.80 |
| `lmsavail_mongo.1.ragsot99yf0hs55btmfd59zms` | 57 | 2.91 | 5.02 | 5.59 | 110.52 | 115.20 |
| `lmsavail_postgres.1.51al6tlilr5br5pz2ym3eqom0` | 57 | 2.29 | 8.04 | 11.51 | 141.62 | 155.60 |
| `lmsavail_rabbitmq.1.k2b83syqsjyvhc9dzsctn7klv` | 57 | 3.11 | 4.93 | 5.30 | 110.26 | 115.00 |
| `lmsavail_readers.1.xf168a1ja4mzbqrlewrohqlmu` | 57 | 2.33 | 5.68 | 13.16 | 268.76 | 274.10 |
| `lmsavail_readers.2.mzkryuaaabwtcozqy0yukez7w` | 57 | 2.18 | 5.31 | 15.33 | 270.83 | 273.30 |
| `lmsavail_traefik.1.74vdxv6prtw2iushyjyemolw7` | 57 | 4.54 | 11.05 | 18.12 | 46.14 | 57.23 |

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
