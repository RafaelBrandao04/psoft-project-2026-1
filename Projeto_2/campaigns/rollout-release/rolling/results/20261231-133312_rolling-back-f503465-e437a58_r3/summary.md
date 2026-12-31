# Resumo de Execução — `20261231-133319_rolling-back_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-back` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T13:33:19Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5223 | 9.98 | 10.46 | 116.67 | 322.94 | 5508.90 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5223`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 2 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 523 | 523 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T13:33:26.114Z` | `lendings_before` | 11621 |
| `2026-12-31T13:34:03.717Z` | `update_started` | lms-lendings:f503465 -> lms-lendings:e437a58 |
| `2026-12-31T13:41:41.361Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.md7dta6j7e84y7t7ltv2gnzu4` | 98 | 30.27 | 102.18 | 105.99 | 389.25 | 419.20 |
| `lms-staging_lendings.1.vpaawvm2dd7hxxcsio8slmhh9` | 19 | 61.73 | 104.00 | 104.75 | 425.85 | 467.90 |
| `lms-staging_lendings.2.op068jhw1a5zaw4u4xaivmrlk` | 65 | 34.14 | 101.85 | 106.62 | 384.25 | 414.40 |
| `lms-staging_lendings.2.sgx62z0p5qvazmyzsfr258d2e` | 52 | 17.22 | 49.24 | 75.85 | 445.25 | 448.30 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 106 | 1–3 | 2–2 |
