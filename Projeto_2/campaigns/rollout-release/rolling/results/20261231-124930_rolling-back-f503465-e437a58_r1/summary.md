# Resumo de Execução — `20261231-124936_rolling-back_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-back` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T12:49:36Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5166 | 9.99 | 10.11 | 64.54 | 146.29 | 1491.78 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5166`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 518 | 518 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T12:49:41.636Z` | `lendings_before` | 9127 |
| `2026-12-31T12:50:18.507Z` | `update_started` | lms-lendings:f503465 -> lms-lendings:e437a58 |
| `2026-12-31T12:57:49.912Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.9nr0z0cdazej14zdj5ytptho8` | 63 | 27.38 | 99.38 | 104.01 | 346.69 | 375.20 |
| `lms-staging_lendings.1.vhon766onvgk9f9t8hrm4z3u8` | 50 | 20.16 | 53.63 | 74.06 | 444.65 | 450.10 |
| `lms-staging_lendings.2.amjm6lq2sxcvryp52vd1achim` | 18 | 18.93 | 49.94 | 60.28 | 377.85 | 382.90 |
| `lms-staging_lendings.2.rmg3tosffcdmyy2i3uo41fdci` | 96 | 25.75 | 99.95 | 108.73 | 376.90 | 402.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 104 | 2–3 | 2–2 |
