# Resumo de Execução — `20261229-195342_rolling-faulty_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-faulty` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T19:53:42Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2810 | 9.95 | 8.55 | 78.96 | 1422.19 | 10007.55 | 0.854 | 99.146 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2786`, `4xx=0`, `5xx=0`, `transporte/timeout=24`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.146 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 7 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 283 | 277 | 97.880 | 6 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T19:53:47.862Z` | `lendings_before` | 3821 |
| `2026-12-29T19:54:25.079Z` | `update_started` | lms-lendings:v3 -> lms-lendings:v3-hangs |
| `2026-12-29T19:58:02.018Z` | `update_finished` | rolled_back |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.zlwcynsvkg9g7ocls0ih4h52o` | 58 | 13.80 | 31.32 | 46.06 | 425.00 | 428.30 |
| `lms-staging_lendings.2.jdpchz2mfjec2tz9quxfga3sd` | 26 | 43.45 | 104.54 | 106.15 | 312.95 | 380.90 |
| `lms-staging_lendings.2.lt003cz8idveimus29hgme0hi` | 19 | 74.82 | 104.88 | 109.20 | 253.82 | 346.00 |
| `lms-staging_lendings.2.yzk8g9ei381o6mi28xhxnlc1v` | 19 | 11.04 | 20.44 | 39.39 | 418.54 | 419.20 |
| `lms-staging_lendings.2.znpu1zoobkfj92i833xz8a7o0` | 23 | 72.81 | 101.83 | 109.56 | 288.85 | 371.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 58 | 1–3 | 2–2 |
