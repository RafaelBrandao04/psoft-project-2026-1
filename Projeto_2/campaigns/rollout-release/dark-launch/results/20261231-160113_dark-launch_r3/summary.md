# Resumo de Execução — `20261231-160117_dark-launch-kill-switch_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `dark-launch-kill-switch` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2026-12-31T16:01:17Z` |
| Commit / Branch | `f5034653139f` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Gonçalo Neto` |
| Host | `Windows 11`, `8` CPUs, `16078.5` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 468 | 9.96 | 7.06 | 42.42 | 69.52 | 127.74 | 0.000 | 100.000 | n/a |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=468`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 48 | 48 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-31T16:01:39.991Z` | `feature_changed` | 2 killed while dark: {'enabled': false} |
| `2026-12-31T16:01:49.123Z` | `feature_changed` | 3 dark again: {'enabled': true} |
| `2026-12-31T16:01:52.289Z` | `feature_changed` | 4 public: {'exposure': 'PUBLIC'} |
| `2026-12-31T16:02:01.669Z` | `feature_changed` | 5 killed while public: {'enabled': false} |
