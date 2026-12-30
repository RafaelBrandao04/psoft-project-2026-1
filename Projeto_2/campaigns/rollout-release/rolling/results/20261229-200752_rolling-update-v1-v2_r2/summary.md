# Resumo de Execução — `20261229-200758_rolling-update_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-update` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T20:07:58Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5296 | 9.99 | 10.00 | 60.92 | 222.55 | 5206.89 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5296`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 2 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 530 | 530 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T20:08:04.933Z` | `lendings_before` | 4632 |
| `2026-12-29T20:08:41.728Z` | `update_started` | lms-lendings:v1 -> lms-lendings:v2 |
| `2026-12-29T20:16:26.429Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.0cl0yrm3kv7obicee2y8xjtrv` | 99 | 27.43 | 98.29 | 103.43 | 379.16 | 404.20 |
| `lms-staging_lendings.1.dxg9dfqqxvgq5771z9vgmejd4` | 19 | 13.63 | 48.69 | 61.06 | 398.28 | 399.30 |
| `lms-staging_lendings.2.ujdh8nrm8b3utmzw0m7q2sp83` | 65 | 34.12 | 100.39 | 105.78 | 361.41 | 396.60 |
| `lms-staging_lendings.2.x7zlra1bh3zaz74b8n6l1bfhq` | 52 | 11.34 | 21.13 | 58.54 | 400.62 | 406.90 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 107 | 2–3 | 2–2 |
