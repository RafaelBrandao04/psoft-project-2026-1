# Resumo de Execução — `20261229-195846_rolling-back_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-back` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T19:58:46Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5314 | 9.99 | 9.93 | 59.09 | 144.88 | 3038.48 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5314`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 533 | 533 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T19:58:51.374Z` | `lendings_before` | 4100 |
| `2026-12-29T19:59:28.420Z` | `update_started` | lms-lendings:v3 -> lms-lendings:v1 |
| `2026-12-29T20:07:14.759Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.dxg9dfqqxvgq5771z9vgmejd4` | 100 | 22.69 | 97.79 | 102.91 | 377.84 | 417.80 |
| `lms-staging_lendings.1.zlwcynsvkg9g7ocls0ih4h52o` | 18 | 12.99 | 34.29 | 55.19 | 425.87 | 426.60 |
| `lms-staging_lendings.2.x7zlra1bh3zaz74b8n6l1bfhq` | 67 | 32.10 | 102.11 | 105.12 | 363.63 | 399.10 |
| `lms-staging_lendings.2.znpu1zoobkfj92i833xz8a7o0` | 54 | 18.31 | 38.26 | 73.07 | 385.17 | 391.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 108 | 2–3 | 2–2 |
