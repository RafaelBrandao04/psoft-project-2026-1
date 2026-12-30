# Resumo de Execução — `20261229-185523_rolling-faulty_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `rolling-faulty` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T18:55:23Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 4122 | 9.58 | 6.89 | 103.53 | 10000.34 | 10002.41 | 26.613 | 82.945 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=3025`, `4xx=394`, `5xx=584`, `transporte/timeout=119`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 73.387 % (`4xx inesperados=394`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 30 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 431 | 306 | 70.998 | 111 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T18:55:28.082Z` | `lendings_before` | 1116 |
| `2026-12-29T18:56:04.538Z` | `update_started` | lms-lendings:v3 -> lms-lendings:v3-hangs |
| `2026-12-29T19:02:09.468Z` | `update_finished` | rolled_back |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_lendings.1.4vcgurfwp3z38vz4olk9zt0q4` | 24 | 49.54 | 98.95 | 102.29 | 327.03 | 393.00 |
| `lms-staging_lendings.1.7yq324zt0zs0eh79ualt9kfi5` | 19 | 7.41 | 15.79 | 21.93 | 440.38 | 440.90 |
| `lms-staging_lendings.1.dzm0z8c2y05gj7ox9ahrb43k3` | 26 | 43.64 | 102.61 | 103.91 | 341.60 | 385.90 |
| `lms-staging_lendings.1.kc42tv3athurc0q05t3xh51gg` | 17 | 59.96 | 101.19 | 102.17 | 281.91 | 344.50 |
| `lms-staging_lendings.1.wf480j4jyld906hx3yji28kzn` | 28 | 44.41 | 103.02 | 107.07 | 345.64 | 412.90 |
| `lms-staging_lendings.2.ffnflwbhc5yjb8xerai03bvrh` | 47 | 11.83 | 26.83 | 37.93 | 397.06 | 399.40 |
| `lms-staging_lendings.2.rfw0wu7n97h2jo3j2h2c44vzc` | 26 | 42.43 | 101.47 | 103.46 | 329.30 | 374.20 |
| `lms-staging_lendings.2.s6yoi9j8egi1p5djx1nzrb3zs` | 15 | 59.40 | 102.24 | 104.39 | 306.25 | 380.20 |
| `lms-staging_lendings.2.vwr3noaz53zy1a9lj482vj18o` | 21 | 49.87 | 101.03 | 102.07 | 294.51 | 372.30 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_lendings` | 87 | 0–4 | 2–2 |
