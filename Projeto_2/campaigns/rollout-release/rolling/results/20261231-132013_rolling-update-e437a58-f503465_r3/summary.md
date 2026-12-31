# Resumo de Execução — `20261231-132018_rolling-update_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-update` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T13:20:18Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5355 | 9.99 | 10.26 | 77.75 | 187.80 | 4539.88 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5355`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 1 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 536 | 536 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T13:20:24.290Z` | `lendings_before` | 10889 |
| `2026-12-31T13:21:01.088Z` | `update_started` | lms-lendings:e437a58 -> lms-lendings:f503465 |
| `2026-12-31T13:28:51.483Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.ab73vgq5guhn74p85iifm0u0r` | 64 | 34.26 | 99.50 | 102.98 | 401.54 | 440.70 |
| `lms-staging_lendings.1.t4osynahuk7pqe9jpox6m993s` | 53 | 12.22 | 33.75 | 58.88 | 401.44 | 405.90 |
| `lms-staging_lendings.2.sgx62z0p5qvazmyzsfr258d2e` | 100 | 29.38 | 102.69 | 105.98 | 411.24 | 439.40 |
| `lms-staging_lendings.2.uqzf0cnb73ns5avsy75e1bu6q` | 21 | 15.75 | 33.94 | 69.98 | 383.42 | 384.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 108 | 2–3 | 2–2 |
