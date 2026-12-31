# Resumo de Execução — `20261231-131119_rolling-back_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-back` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T13:11:19Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5195 | 9.98 | 10.37 | 102.80 | 271.60 | 4923.06 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5195`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 2 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 521 | 521 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T13:11:26.281Z` | `lendings_before` | 10371 |
| `2026-12-31T13:12:03.193Z` | `update_started` | lms-lendings:f503465 -> lms-lendings:e437a58 |
| `2026-12-31T13:19:38.093Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.mzgxi0itbrr9wudoqc4djxiih` | 17 | 54.24 | 103.36 | 103.45 | 415.25 | 447.80 |
| `lms-staging_lendings.1.t4osynahuk7pqe9jpox6m993s` | 97 | 26.84 | 101.54 | 107.21 | 381.58 | 406.70 |
| `lms-staging_lendings.2.o7gqfgnr9h7vp2iil6smtuf9q` | 51 | 15.07 | 33.94 | 55.87 | 445.15 | 446.60 |
| `lms-staging_lendings.2.uqzf0cnb73ns5avsy75e1bu6q` | 65 | 34.31 | 102.35 | 109.88 | 353.62 | 383.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 105 | 1–3 | 2–2 |
