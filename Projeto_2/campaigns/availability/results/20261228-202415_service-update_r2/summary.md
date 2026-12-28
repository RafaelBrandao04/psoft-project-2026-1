# Resumo de Execução — `20261228-202416_service-update_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `service-update` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:24:16Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1408 | 11.98 | 10.29 | 128.03 | 151.75 | 1012.07 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1408`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 118 | 118 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:25:24.218Z` | `update_started` | rolling update of books-command and books-query to lms-books-local:2.0.2-paged |
| `2026-12-28T20:26:18.887Z` | `update_finished` | books-command: completed, books-query: completed |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 54 | 2.54 | 4.73 | 10.42 | 42.67 | 53.23 |
| `lmsavail_authnusers.1.m5wp0zlxs7c0gbo83xnpomwvz` | 56 | 8.30 | 16.49 | 17.67 | 295.65 | 303.60 |
| `lmsavail_authnusers.2.drb4cjy55ukidqojig3062q5m` | 56 | 7.65 | 15.55 | 16.63 | 260.91 | 267.70 |
| `lmsavail_books-command.1.dzlyyyc4ryq0nnjmw3l03ptg6` | 29 | 3.16 | 7.84 | 9.72 | 302.02 | 306.70 |
| `lmsavail_books-command.1.pnvddw0rsugreyfn24wlz5nd7` | 41 | 24.90 | 120.10 | 142.62 | 278.74 | 307.80 |
| `lmsavail_books-command.2.ttepvl2usf746t6r3qi2s88m9` | 39 | 2.59 | 6.89 | 7.26 | 302.93 | 309.30 |
| `lmsavail_books-command.2.voxzyhdkp0nevr0txiyc83jd0` | 33 | 29.99 | 115.65 | 142.88 | 292.70 | 328.00 |
| `lmsavail_books-query.1.84mvrwwsydemrwzcux8azqz21` | 22 | 5.79 | 9.27 | 15.37 | 227.21 | 231.60 |
| `lmsavail_books-query.1.lwznxy61xjko8xyzlu03qqd5k` | 41 | 20.05 | 118.38 | 141.02 | 212.56 | 231.80 |
| `lmsavail_books-query.2.wn4ijhh9sx22qsrz8pvmzoyb2` | 35 | 22.55 | 113.84 | 152.17 | 224.02 | 241.00 |
| `lmsavail_books-query.2.zm2p032jezny5wbd51ql0jyzv` | 29 | 5.00 | 8.74 | 14.72 | 226.61 | 232.20 |
| `lmsavail_mongo.1.w0tq6nrcxfxgh5wg2sii2gg10` | 56 | 3.79 | 5.44 | 24.33 | 114.26 | 123.90 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 56 | 2.63 | 7.70 | 22.19 | 204.01 | 234.40 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 56 | 7.26 | 5.24 | 302.57 | 135.03 | 139.50 |
| `lmsavail_readers.1.b2bqvzd19gqeaq82k2v9ix1rm` | 56 | 3.13 | 6.71 | 23.38 | 262.03 | 267.10 |
| `lmsavail_readers.2.qscb2fje3z7sc3ickpu7cah2z` | 56 | 2.77 | 6.75 | 8.43 | 299.14 | 306.70 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 56 | 4.67 | 11.12 | 19.91 | 72.01 | 86.55 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 56 | 2–2 | 2–2 |
| `lmsavail_books-command` | 56 | 2–3 | 2–2 |
| `lmsavail_books-query` | 56 | 2–3 | 2–2 |
| `lmsavail_mongo` | 56 | 1–1 | 1–1 |
| `lmsavail_postgres` | 56 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 56 | 1–1 | 1–1 |
| `lmsavail_readers` | 56 | 2–2 | 2–2 |
| `lmsavail_traefik` | 56 | 1–1 | 1–1 |
