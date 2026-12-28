# Resumo de Execução — `20261228-201133_undetected-release_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `undetected-release` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:11:33Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1991 | 11.98 | 13.57 | 3010.70 | 3013.57 | 3214.80 | 26.067 | 73.933 | 73.93 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1472`, `4xx=0`, `5xx=519`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 167 | 86 | 51.497 | 81 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 23.5 | primeira falha observada |
| TTR | 104.5 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:12:42.496Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB, with the normal readiness |
| `2026-12-28T20:13:36.893Z` | `update_finished` | Swarm: completed |
| `2026-12-28T20:13:56.895Z` | `operator_rollback` | docker service rollback, given by hand |
| `2026-12-28T20:14:26.112Z` | `rollback_finished` | previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 75 | 2.37 | 4.15 | 4.98 | 45.35 | 54.43 |
| `lmsavail_authnusers.1.l4xktdrdfbw0d9v4zijlvcdbg` | 77 | 8.79 | 17.38 | 33.78 | 303.07 | 310.20 |
| `lmsavail_authnusers.2.t3hoio0isfrlc27egrudprdc8` | 77 | 7.72 | 16.54 | 31.13 | 262.36 | 269.20 |
| `lmsavail_books-command.1.xl1b06qlshf758v1cnb91ju0r` | 77 | 3.17 | 6.95 | 7.65 | 304.44 | 307.70 |
| `lmsavail_books-command.2.tplurw4zenvfkw95m28u056m3` | 77 | 2.87 | 6.78 | 20.91 | 317.05 | 324.50 |
| `lmsavail_books-query.1.lyysh26e4eadj7ubjgn04tmeh` | 27 | 27.53 | 122.62 | 146.75 | 212.37 | 231.10 |
| `lmsavail_books-query.1.xua5jjmeie3l59ou10vut3pbz` | 34 | 4.66 | 8.15 | 9.16 | 228.86 | 234.90 |
| `lmsavail_books-query.1.z8cx45fi9hdrifulxkew3mlz6` | 34 | 21.73 | 120.78 | 130.62 | 207.08 | 225.50 |
| `lmsavail_books-query.2.mtmnhv9wtenlctmvuzso73ck5` | 46 | 16.66 | 111.87 | 139.46 | 218.75 | 233.10 |
| `lmsavail_books-query.2.xg1mpk4is8d7qh44iebyfmxpe` | 22 | 26.96 | 120.79 | 143.92 | 206.85 | 228.00 |
| `lmsavail_books-query.2.yd74g35xa8xfejbebymjq0qpo` | 24 | 5.28 | 9.00 | 20.23 | 228.83 | 236.80 |
| `lmsavail_mongo.1.w0tq6nrcxfxgh5wg2sii2gg10` | 77 | 2.30 | 5.37 | 6.48 | 111.18 | 118.50 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 77 | 2.53 | 7.81 | 9.60 | 196.95 | 198.20 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 77 | 6.19 | 5.34 | 276.91 | 141.57 | 147.10 |
| `lmsavail_readers.1.j3t5mngob8u5nt5agz7ym962c` | 77 | 2.82 | 6.61 | 11.46 | 269.34 | 271.60 |
| `lmsavail_readers.2.2u1uum68sf0jsm7ollqikma0s` | 77 | 3.09 | 6.64 | 26.51 | 294.29 | 296.00 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 77 | 4.91 | 11.91 | 26.23 | 44.94 | 53.50 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 77 | 2–2 | 2–2 |
| `lmsavail_books-command` | 77 | 2–2 | 2–2 |
| `lmsavail_books-query` | 77 | 2–3 | 2–2 |
| `lmsavail_mongo` | 77 | 1–1 | 1–1 |
| `lmsavail_postgres` | 77 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 77 | 1–1 | 1–1 |
| `lmsavail_readers` | 77 | 2–2 | 2–2 |
| `lmsavail_traefik` | 77 | 1–1 | 1–1 |
