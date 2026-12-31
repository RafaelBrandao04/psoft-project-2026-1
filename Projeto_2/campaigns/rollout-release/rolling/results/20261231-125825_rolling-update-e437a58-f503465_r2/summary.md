# Resumo de Execução — `20261231-125830_rolling-update_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-update` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T12:58:30Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5312 | 9.99 | 9.80 | 71.94 | 232.15 | 5662.09 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5312`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 2 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 532 | 532 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T12:58:36.331Z` | `lendings_before` | 9644 |
| `2026-12-31T12:59:13.242Z` | `update_started` | lms-lendings:e437a58 -> lms-lendings:f503465 |
| `2026-12-31T13:06:59.541Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.9nr0z0cdazej14zdj5ytptho8` | 19 | 14.36 | 55.70 | 59.59 | 376.27 | 377.10 |
| `lms-staging_lendings.1.l2jpxqo2q23dmlnozs0dtz5fu` | 99 | 25.79 | 97.59 | 103.70 | 441.99 | 484.70 |
| `lms-staging_lendings.2.o7gqfgnr9h7vp2iil6smtuf9q` | 64 | 35.43 | 102.81 | 105.23 | 409.72 | 444.00 |
| `lms-staging_lendings.2.rmg3tosffcdmyy2i3uo41fdci` | 52 | 12.09 | 42.95 | 50.26 | 398.56 | 401.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 107 | 2–3 | 2–2 |
