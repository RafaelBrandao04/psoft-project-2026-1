# Resumo de Execução — `20261231-123608_rolling-update_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-update` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T12:36:08Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 4959 | 9.99 | 8.62 | 50.28 | 146.56 | 2433.98 | 0.040 | 99.960 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=4957`, `4xx=0`, `5xx=2`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.960 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 496 | 495 | 99.798 | 1 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T12:36:12.257Z` | `lendings_before` | 8360 |
| `2026-12-31T12:36:48.752Z` | `update_started` | lms-lendings:e437a58 -> lms-lendings:f503465 |
| `2026-12-31T12:43:59.689Z` | `update_finished` | accepted |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.nw1g5rxwp5eg200d04xryaliw` | 15 | 27.53 | 95.59 | 99.17 | 415.25 | 417.80 |
| `lms-staging_lendings.1.vurb6keg52z64olxc8o4634zi` | 92 | 20.60 | 95.69 | 104.28 | 391.48 | 410.90 |
| `lms-staging_lendings.2.amjm6lq2sxcvryp52vd1achim` | 62 | 25.48 | 101.43 | 102.12 | 355.84 | 383.50 |
| `lms-staging_lendings.2.xllx2w4w3ezp5isecwp3e8gqc` | 45 | 13.78 | 35.86 | 60.70 | 408.25 | 414.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 100 | 2–3 | 2–2 |
