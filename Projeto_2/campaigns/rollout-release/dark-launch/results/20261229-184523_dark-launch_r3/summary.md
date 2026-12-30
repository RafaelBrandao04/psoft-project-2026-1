# Resumo de Execução — `20261229-184524_dark-launch-kill-switch_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `dark-launch-kill-switch` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T18:45:24Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 464 | 9.97 | 5.21 | 24.18 | 56.81 | 82.63 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=464`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 48 | 48 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T18:45:48.610Z` | `feature_changed` | 2 killed while dark: {'enabled': false} |
| `2026-12-29T18:45:57.770Z` | `feature_changed` | 3 dark again: {'enabled': true} |
| `2026-12-29T18:46:00.956Z` | `feature_changed` | 4 public: {'exposure': 'PUBLIC'} |
| `2026-12-29T18:46:10.290Z` | `feature_changed` | 5 killed while public: {'enabled': false} |
