# Resumo de Execução — `20261231-124441_rolling-faulty_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-faulty` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T12:44:41Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2752 | 9.95 | 9.82 | 117.09 | 1958.30 | 9998.75 | 0.872 | 99.128 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2728`, `4xx=0`, `5xx=0`, `transporte/timeout=24`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.128 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 7 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 277 | 270 | 97.473 | 7 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T12:44:47.526Z` | `lendings_before` | 8855 |
| `2026-12-31T12:45:24.552Z` | `update_started` | lms-lendings:f503465 -> lms-lendings:f503465-hangs |
| `2026-12-31T12:48:55.498Z` | `update_finished` | rolled_back |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.kca0926tjyaelybv7t3pedvnn` | 18 | 79.93 | 101.57 | 101.62 | 302.78 | 416.90 |
| `lms-staging_lendings.1.ou57js4sz77l31f9vb3vovud2` | 26 | 47.65 | 103.36 | 105.50 | 379.75 | 461.60 |
| `lms-staging_lendings.1.vhon766onvgk9f9t8hrm4z3u8` | 22 | 76.38 | 104.19 | 106.62 | 324.62 | 433.20 |
| `lms-staging_lendings.1.vurb6keg52z64olxc8o4634zi` | 18 | 15.43 | 45.62 | 48.83 | 405.77 | 406.60 |
| `lms-staging_lendings.2.amjm6lq2sxcvryp52vd1achim` | 56 | 21.03 | 50.50 | 60.29 | 376.54 | 381.90 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 56 | 1–3 | 2–2 |
