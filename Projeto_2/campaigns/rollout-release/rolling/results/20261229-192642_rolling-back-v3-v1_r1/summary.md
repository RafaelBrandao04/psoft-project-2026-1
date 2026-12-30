# Resumo de Execução — `20261229-192646_rolling-back_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-back` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T19:26:46Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5095 | 10.00 | 7.12 | 28.32 | 50.78 | 1047.16 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5095`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 510 | 510 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T19:26:50.183Z` | `lendings_before` | 2250 |
| `2026-12-29T19:27:26.356Z` | `update_started` | lms-lendings:v3 -> lms-lendings:v1 |
| `2026-12-29T19:34:50.572Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.2b13sd5gygjqqc363grt1omo8` | 95 | 19.13 | 96.93 | 105.33 | 355.32 | 370.20 |
| `lms-staging_lendings.1.qv2gl5245vp899djyl2z9p4qp` | 17 | 12.89 | 27.46 | 32.42 | 373.32 | 377.40 |
| `lms-staging_lendings.2.1tkmnb25dhrpydde0ja2o88vp` | 64 | 22.69 | 98.73 | 103.65 | 355.72 | 389.80 |
| `lms-staging_lendings.2.qg3zrkdij98lijyofo8ovwpo7` | 50 | 7.63 | 22.50 | 37.12 | 378.60 | 379.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 103 | 2–3 | 2–2 |
