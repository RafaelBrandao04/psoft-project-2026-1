# Resumo de Execução — `20261229-184311_dark-launch-kill-switch_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `dark-launch-kill-switch` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-29T18:43:11Z` |
| Commit / Branch | `87c3f6d456c7` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 595 | 9.09 | 5.82 | 2467.24 | 9997.82 | 9998.79 | 3.697 | 96.303 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=573`, `4xx=0`, `5xx=0`, `transporte/timeout=22`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 96.303 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 49 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 66 | 57 | 86.364 | 6 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T18:43:34.930Z` | `feature_changed` | 2 killed while dark: {'enabled': false} |
| `2026-12-29T18:43:44.144Z` | `feature_changed` | 3 dark again: {'enabled': true} |
| `2026-12-29T18:43:47.907Z` | `feature_changed` | 4 public: {'exposure': 'PUBLIC'} |
| `2026-12-29T18:44:15.599Z` | `feature_changed` | 5 killed while public: {'enabled': false} |
