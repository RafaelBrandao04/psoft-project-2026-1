# Resumo de Execução — `20261229-201711_rolling-update_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-update` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T20:17:11Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5674 | 9.98 | 11.74 | 112.71 | 456.15 | 6641.53 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5674`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 3 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 569 | 569 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T20:17:17.964Z` | `lendings_before` | 5160 |
| `2026-12-29T20:17:55.476Z` | `update_started` | lms-lendings:v2 -> lms-lendings:v3 |
| `2026-12-29T20:26:18.051Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.0cl0yrm3kv7obicee2y8xjtrv` | 19 | 19.05 | 50.28 | 84.32 | 402.93 | 403.70 |
| `lms-staging_lendings.1.sbnc4v9rid1iej387vl9hu4nk` | 107 | 34.76 | 100.39 | 106.33 | 356.47 | 381.10 |
| `lms-staging_lendings.2.m4c5uploxizwmo1uhaou0oakx` | 73 | 51.37 | 117.45 | 122.11 | 327.72 | 379.10 |
| `lms-staging_lendings.2.ujdh8nrm8b3utmzw0m7q2sp83` | 61 | 17.66 | 37.11 | 93.90 | 392.79 | 399.90 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 115 | 2–3 | 2–2 |
