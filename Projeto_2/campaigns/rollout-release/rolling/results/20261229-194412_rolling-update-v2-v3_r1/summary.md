# Resumo de Execução — `20261229-194418_rolling-update_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-update` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T19:44:18Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5457 | 9.99 | 8.82 | 55.93 | 106.67 | 1610.05 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5457`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 546 | 546 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T19:44:23.185Z` | `lendings_before` | 3275 |
| `2026-12-29T19:45:00.298Z` | `update_started` | lms-lendings:v2 -> lms-lendings:v3 |
| `2026-12-29T19:53:00.811Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.og5q5kjciibivqlsmdc3017j9` | 56 | 10.25 | 25.07 | 34.86 | 428.24 | 433.80 |
| `lms-staging_lendings.1.zlwcynsvkg9g7ocls0ih4h52o` | 66 | 34.30 | 102.69 | 110.44 | 382.59 | 427.80 |
| `lms-staging_lendings.2.fw34lh87u7o6hemhcd64yyivo` | 22 | 12.16 | 20.19 | 22.32 | 432.91 | 437.90 |
| `lms-staging_lendings.2.yzk8g9ei381o6mi28xhxnlc1v` | 102 | 26.20 | 99.52 | 104.60 | 390.15 | 423.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 110 | 2–3 | 2–2 |
