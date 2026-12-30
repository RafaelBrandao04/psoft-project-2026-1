# Resumo de Execução — `20261229-192218_rolling-faulty_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-faulty` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T19:22:18Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2544 | 9.94 | 8.10 | 48.08 | 10000.19 | 10001.16 | 1.061 | 98.939 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2517`, `4xx=0`, `5xx=0`, `transporte/timeout=27`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 98.939 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 10 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 257 | 249 | 96.887 | 8 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T19:22:22.270Z` | `lendings_before` | 1997 |
| `2026-12-29T19:22:58.511Z` | `update_started` | lms-lendings:v3 -> lms-lendings:v3-hangs |
| `2026-12-29T19:26:09.200Z` | `update_finished` | rolled_back |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.keesdlq9vuujjfccjg4vcqmmq` | 26 | 38.14 | 99.48 | 104.09 | 344.16 | 391.90 |
| `lms-staging_lendings.1.nobxvntzc0q6iioon6wh6qmtf` | 13 | 73.82 | 101.43 | 101.49 | 276.57 | 367.40 |
| `lms-staging_lendings.1.qv2gl5245vp899djyl2z9p4qp` | 17 | 68.55 | 103.29 | 103.31 | 294.50 | 365.10 |
| `lms-staging_lendings.1.ruhuk6iqh6mgjdrsupdw9qom7` | 19 | 13.14 | 22.70 | 25.63 | 354.55 | 357.90 |
| `lms-staging_lendings.2.qg3zrkdij98lijyofo8ovwpo7` | 52 | 17.99 | 32.23 | 94.91 | 372.94 | 380.10 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 52 | 1–3 | 2–2 |
