# Resumo de Execução — `20261229-193528_rolling-update_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-update` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T19:35:28Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5145 | 10.00 | 7.44 | 30.85 | 64.05 | 1349.88 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5145`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 515 | 515 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T19:35:32.007Z` | `lendings_before` | 2760 |
| `2026-12-29T19:36:08.156Z` | `update_started` | lms-lendings:v1 -> lms-lendings:v2 |
| `2026-12-29T19:43:37.325Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.2b13sd5gygjqqc363grt1omo8` | 17 | 7.39 | 10.60 | 12.17 | 370.36 | 374.40 |
| `lms-staging_lendings.1.og5q5kjciibivqlsmdc3017j9` | 96 | 21.84 | 97.41 | 103.72 | 406.88 | 429.70 |
| `lms-staging_lendings.2.1tkmnb25dhrpydde0ja2o88vp` | 49 | 8.42 | 20.32 | 41.36 | 388.65 | 389.40 |
| `lms-staging_lendings.2.fw34lh87u7o6hemhcd64yyivo` | 64 | 26.52 | 99.75 | 103.27 | 396.77 | 432.10 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 104 | 2–3 | 2–2 |
