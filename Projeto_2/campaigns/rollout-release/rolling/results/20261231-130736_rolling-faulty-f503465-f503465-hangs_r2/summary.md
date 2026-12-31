# Resumo de Execução — `20261231-130741_rolling-faulty_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-faulty` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T13:07:41Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1983 | 9.94 | 9.13 | 102.35 | 9997.87 | 9998.87 | 1.261 | 98.739 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1958`, `4xx=0`, `5xx=0`, `transporte/timeout=25`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 98.739 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 8 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 200 | 194 | 97.000 | 6 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T13:07:47.211Z` | `lendings_before` | 10174 |
| `2026-12-31T13:08:24.063Z` | `update_started` | lms-lendings:f503465 -> lms-lendings:f503465-hangs |
| `2026-12-31T13:10:38.064Z` | `update_finished` | rolled_back |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.5ky8jfdhvy1tjolla709try0w` | 26 | 47.64 | 104.66 | 106.29 | 351.26 | 409.80 |
| `lms-staging_lendings.1.l2jpxqo2q23dmlnozs0dtz5fu` | 18 | 9.08 | 13.56 | 15.91 | 480.36 | 481.20 |
| `lms-staging_lendings.1.mzgxi0itbrr9wudoqc4djxiih` | 6 | 98.70 | 101.91 | 102.13 | 187.45 | 276.40 |
| `lms-staging_lendings.2.o7gqfgnr9h7vp2iil6smtuf9q` | 41 | 19.11 | 47.51 | 58.12 | 445.07 | 453.00 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 41 | 1–3 | 2–2 |
