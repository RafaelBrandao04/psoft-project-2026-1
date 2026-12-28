# Resumo de Execução — `20261228-202034_service-update_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `service-update` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T20:20:34Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1421 | 11.97 | 10.19 | 129.87 | 176.27 | 582.03 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1421`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 119 | 119 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T20:21:43.336Z` | `update_started` | rolling update of books-command and books-query to lms-books-local:2.0.2-paged |
| `2026-12-28T20:22:39.191Z` | `update_finished` | books-command: completed, books-query: completed |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 54 | 2.84 | 4.33 | 25.49 | 51.68 | 66.52 |
| `lmsavail_authnusers.1.eo97hcpg727jkr04csudr9irq` | 55 | 8.82 | 18.90 | 23.56 | 265.71 | 270.10 |
| `lmsavail_authnusers.2.y7i44q0ccm4v12abevks2sskt` | 55 | 9.14 | 18.84 | 26.56 | 260.44 | 264.10 |
| `lmsavail_books-command.1.ptimxmzmhuzmxfco8u6hthq0s` | 40 | 26.58 | 117.93 | 141.38 | 282.34 | 309.70 |
| `lmsavail_books-command.1.qgp1ig4c8gl96dthnkystl3wm` | 30 | 3.64 | 6.59 | 28.12 | 302.89 | 304.30 |
| `lmsavail_books-command.2.1spam6qzr7ynn20osuaer39jm` | 30 | 30.78 | 119.52 | 148.84 | 278.60 | 309.30 |
| `lmsavail_books-command.2.hqpfk4kijwllgyyqffvgefgv8` | 38 | 3.68 | 9.06 | 24.39 | 318.43 | 319.70 |
| `lmsavail_books-query.1.kohjbp6zzauiy49top0ra73af` | 40 | 22.56 | 115.70 | 142.18 | 223.31 | 239.70 |
| `lmsavail_books-query.1.xft90xd140yvp6jxcgy4kp962` | 24 | 6.05 | 12.13 | 15.86 | 227.00 | 229.60 |
| `lmsavail_books-query.2.63tecs4xu674x59hddy1vb5n8` | 32 | 24.62 | 123.21 | 128.60 | 233.73 | 253.40 |
| `lmsavail_books-query.2.swhsq6o62c4t8rwb5btd1d824` | 31 | 5.06 | 9.77 | 11.10 | 227.42 | 233.40 |
| `lmsavail_mongo.1.w0tq6nrcxfxgh5wg2sii2gg10` | 55 | 4.46 | 7.38 | 31.08 | 106.57 | 109.20 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 55 | 3.56 | 8.35 | 34.30 | 203.47 | 234.00 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 55 | 2.81 | 4.96 | 54.64 | 138.34 | 141.90 |
| `lmsavail_readers.1.jtb9q20dktocf9zdb9ilo5px8` | 55 | 2.90 | 6.29 | 8.33 | 275.63 | 280.20 |
| `lmsavail_readers.2.nla1sgqrvpjzs9z520gff4g9u` | 55 | 2.84 | 6.78 | 20.51 | 270.58 | 272.40 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 55 | 5.89 | 14.72 | 43.81 | 64.38 | 76.29 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 55 | 2–2 | 2–2 |
| `lmsavail_books-command` | 55 | 2–3 | 2–2 |
| `lmsavail_books-query` | 55 | 2–3 | 2–2 |
| `lmsavail_mongo` | 55 | 1–1 | 1–1 |
| `lmsavail_postgres` | 55 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 55 | 1–1 | 1–1 |
| `lmsavail_readers` | 55 | 2–2 | 2–2 |
| `lmsavail_traefik` | 55 | 1–1 | 1–1 |
