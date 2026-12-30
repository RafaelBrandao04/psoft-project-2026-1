# Resumo de Execução — `20261229-184805_rolling-update_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-update` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T18:48:05Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 4262 | 9.99 | 7.28 | 36.82 | 272.53 | 4950.29 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=4262`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 1 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 427 | 426 | 99.766 | 1 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T18:48:09.266Z` | `lendings_before` | 690 |
| `2026-12-29T18:48:45.896Z` | `update_started` | lms-lendings:v2 -> lms-lendings:v3 |
| `2026-12-29T18:54:47.115Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.0g3edzgytj0fkmgow761xag76` | 17 | 3.63 | 5.72 | 6.03 | 457.12 | 457.70 |
| `lms-staging_lendings.1.7yq324zt0zs0eh79ualt9kfi5` | 78 | 23.86 | 97.07 | 106.77 | 412.88 | 444.10 |
| `lms-staging_lendings.2.d2awo7defi44dk0ngtcufjmw7` | 45 | 7.90 | 8.71 | 125.68 | 433.16 | 437.00 |
| `lms-staging_lendings.2.ffnflwbhc5yjb8xerai03bvrh` | 53 | 36.81 | 103.64 | 132.66 | 357.30 | 395.00 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 86 | 2–3 | 2–2 |
