# Resumo de Execução — `20261231-132933_rolling-faulty_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-faulty` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T13:29:33Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2022 | 9.90 | 9.63 | 121.15 | 10000.28 | 10003.42 | 1.335 | 98.665 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1995`, `4xx=0`, `5xx=0`, `transporte/timeout=27`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 98.665 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 10 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 205 | 198 | 96.585 | 7 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T13:29:39.567Z` | `lendings_before` | 11424 |
| `2026-12-31T13:30:16.668Z` | `update_started` | lms-lendings:f503465 -> lms-lendings:f503465-hangs |
| `2026-12-31T13:32:35.092Z` | `update_finished` | rolled_back |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.ab73vgq5guhn74p85iifm0u0r` | 18 | 12.21 | 35.83 | 52.64 | 437.08 | 437.80 |
| `lms-staging_lendings.1.n9yad3fmi7j1qgqi96gwpmtvn` | 26 | 44.48 | 101.60 | 104.23 | 372.90 | 442.00 |
| `lms-staging_lendings.1.vpaawvm2dd7hxxcsio8slmhh9` | 7 | 101.19 | 107.59 | 108.67 | 168.28 | 240.30 |
| `lms-staging_lendings.2.sgx62z0p5qvazmyzsfr258d2e` | 42 | 15.63 | 30.66 | 32.44 | 441.32 | 443.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 42 | 1–3 | 2–2 |
