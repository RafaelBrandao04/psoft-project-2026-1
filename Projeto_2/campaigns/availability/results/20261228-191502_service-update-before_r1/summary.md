# Resumo de Execução — `20261228-191502_service-update-before_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `service-update-before` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:15:02Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1407 | 11.97 | 10.11 | 130.36 | 159.55 | 658.14 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1407`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 118 | 118 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:16:10.174Z` | `update_started` | rolling update of books-command and books-query to lms-books-local:2.0.2-gate |
| `2026-12-28T19:17:05.033Z` | `update_finished` | books-command: completed, books-query: completed |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 54 | 2.32 | 4.25 | 6.81 | 53.38 | 64.61 |
| `lmsavail_authnusers.1.33qm9k608a3c44wb2jgk12uxk` | 55 | 8.10 | 18.07 | 23.95 | 261.07 | 264.70 |
| `lmsavail_authnusers.2.kp17z0sazhtpbbko1b2bvk0uw` | 55 | 8.89 | 17.84 | 32.64 | 261.19 | 264.70 |
| `lmsavail_books-command.1.fgwioaylrcy2su8g8717tjrx5` | 26 | 4.38 | 10.01 | 31.89 | 304.35 | 309.70 |
| `lmsavail_books-command.1.s8j3pg3eznc1prnzbhxernesh` | 40 | 27.51 | 116.53 | 140.85 | 299.52 | 330.40 |
| `lmsavail_books-command.2.opgsiccsvci05vb0o4799cz12` | 34 | 3.54 | 7.04 | 15.13 | 345.59 | 358.40 |
| `lmsavail_books-command.2.yvajx905jnjscpneuzipjzhz9` | 30 | 30.21 | 121.80 | 129.87 | 284.47 | 319.80 |
| `lmsavail_books-query.1.m1lnodpyojc1ul7zu9i7r4c2v` | 32 | 24.49 | 120.91 | 135.63 | 249.96 | 271.20 |
| `lmsavail_books-query.1.nog36i08nldz2ndl7bl0kv3eh` | 31 | 4.44 | 8.52 | 13.21 | 229.79 | 234.50 |
| `lmsavail_books-query.2.7y61746u8rqc9cldjc3ikzm2t` | 24 | 4.95 | 11.16 | 20.22 | 228.17 | 233.40 |
| `lmsavail_books-query.2.i5vw1gn9k0pcymvnb4vkpx3ek` | 40 | 23.50 | 120.88 | 139.06 | 240.17 | 259.40 |
| `lmsavail_mongo.1.phhyyiuauocmfjnq53fdb5f4d` | 55 | 3.20 | 5.22 | 5.48 | 89.30 | 98.10 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 55 | 2.45 | 7.35 | 16.88 | 148.57 | 162.40 |
| `lmsavail_rabbitmq.1.75uw82k8x8z9y3h3wqnlw938f` | 55 | 7.46 | 7.33 | 260.31 | 140.93 | 145.00 |
| `lmsavail_readers.1.1kz9vgus5wrmdxgfknzcviwl8` | 55 | 2.81 | 6.85 | 24.63 | 261.31 | 266.40 |
| `lmsavail_readers.2.0jy69apgmmb56sm3sa2949ir8` | 55 | 2.99 | 6.94 | 8.39 | 262.71 | 268.20 |
| `lmsavail_traefik.1.q1tkext52h8q8iuy7q9oa18wy` | 55 | 4.81 | 13.80 | 20.22 | 41.74 | 59.82 |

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
