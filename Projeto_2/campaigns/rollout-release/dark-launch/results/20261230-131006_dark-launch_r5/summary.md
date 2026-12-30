# Resumo de Execução — `20261230-131012_dark-launch-kill-switch_r5`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `dark-launch-kill-switch` (rep. `5`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-30T13:10:12Z` |
| Commit / Branch | `50ea41e075de` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.11-pre-freeze` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 487 | 9.94 | 10.62 | 168.64 | 427.24 | 1768.44 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=487`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 49 | 49 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-30T13:10:38.821Z` | `feature_changed` | 2 killed while dark: {'enabled': false} |
| `2026-12-30T13:10:48.483Z` | `feature_changed` | 3 dark again: {'enabled': true} |
| `2026-12-30T13:10:52.109Z` | `feature_changed` | 4 public: {'exposure': 'PUBLIC'} |
| `2026-12-30T13:11:01.934Z` | `feature_changed` | 5 killed while public: {'enabled': false} |
