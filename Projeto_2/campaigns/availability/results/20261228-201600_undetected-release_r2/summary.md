# Resumo de Execução — `20261228-201600_undetected-release_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `undetected-release` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:16:00Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2047 | 11.98 | 13.14 | 3011.23 | 3016.48 | 3689.43 | 25.305 | 74.695 | 74.69 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1529`, `4xx=0`, `5xx=518`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 171 | 91 | 53.216 | 80 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 28.8 | primeira falha observada |
| TTR | 108.8 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:17:08.173Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB, with the normal readiness |
| `2026-12-28T20:18:07.593Z` | `update_finished` | Swarm: completed |
| `2026-12-28T20:18:27.594Z` | `operator_rollback` | docker service rollback, given by hand |
| `2026-12-28T20:18:56.407Z` | `rollback_finished` | previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 78 | 2.37 | 4.42 | 5.00 | 43.97 | 51.75 |
| `lmsavail_authnusers.1.4vjfs6prwbv0mpqrvj8unmhjr` | 80 | 7.51 | 17.72 | 20.22 | 262.05 | 264.50 |
| `lmsavail_authnusers.2.ljcsj88dgsa4b7q8fxolo7ysh` | 80 | 9.54 | 17.48 | 34.00 | 272.53 | 280.00 |
| `lmsavail_books-command.1.7bts3qj3m38h8lf4z1kh4djmf` | 80 | 3.16 | 6.72 | 12.64 | 304.01 | 312.30 |
| `lmsavail_books-command.2.ne6m8nih32ugabkajvljrd9br` | 80 | 3.20 | 7.66 | 30.63 | 306.13 | 314.60 |
| `lmsavail_books-query.1.cu0qirix31n0vz9u33vbhwt27` | 34 | 22.12 | 112.91 | 137.50 | 217.27 | 237.90 |
| `lmsavail_books-query.1.oxdqnzitx0itmk7b35vjggipp` | 36 | 4.91 | 9.41 | 21.15 | 226.95 | 229.20 |
| `lmsavail_books-query.1.y6dplg5qgp0vdlweatw70it6i` | 28 | 26.33 | 121.32 | 142.52 | 218.20 | 236.20 |
| `lmsavail_books-query.2.o1r9gtxd9in7k5h7wg40is2og` | 26 | 5.50 | 10.55 | 17.62 | 226.43 | 229.40 |
| `lmsavail_books-query.2.sg8xvvxapu9t76sgr97w25p9f` | 49 | 16.27 | 112.15 | 148.77 | 211.23 | 225.00 |
| `lmsavail_books-query.2.t9hz9c3xv82r9o4xy4dnyhutr` | 23 | 30.37 | 113.69 | 145.78 | 207.04 | 226.20 |
| `lmsavail_mongo.1.w0tq6nrcxfxgh5wg2sii2gg10` | 80 | 2.94 | 5.17 | 6.05 | 108.68 | 113.30 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 80 | 2.50 | 8.35 | 10.67 | 196.73 | 202.50 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 80 | 3.20 | 5.04 | 82.94 | 140.53 | 146.00 |
| `lmsavail_readers.1.yraephpxz496kocjamr48w3vt` | 80 | 2.88 | 6.75 | 17.41 | 274.44 | 280.60 |
| `lmsavail_readers.2.th95atdyjdcgu90n8f2s0d1zf` | 80 | 3.05 | 6.25 | 28.66 | 267.81 | 272.50 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 80 | 4.49 | 11.32 | 15.72 | 50.93 | 56.82 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 80 | 2–2 | 2–2 |
| `lmsavail_books-command` | 80 | 2–2 | 2–2 |
| `lmsavail_books-query` | 80 | 2–3 | 2–2 |
| `lmsavail_mongo` | 80 | 1–1 | 1–1 |
| `lmsavail_postgres` | 80 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 80 | 1–1 | 1–1 |
| `lmsavail_readers` | 80 | 2–2 | 2–2 |
| `lmsavail_traefik` | 80 | 1–1 | 1–1 |
