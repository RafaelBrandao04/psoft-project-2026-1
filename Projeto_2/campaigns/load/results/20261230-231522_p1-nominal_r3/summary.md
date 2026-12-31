# Resumo de Execução — `20261230-232151_p1-nominal_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p1-nominal` (rep. `3`) |
| Ambiente / Orquestrador | `p1-monolith` / `compose` |
| Timestamp UTC | `2026-12-30T23:21:51Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2402 | 20.00 | 4.38 | 84.84 | 114.82 | 235.16 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2402`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 121 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-monolith-bench` | 60 | 25.91 | 54.50 | 91.78 | 422.07 | 433.50 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `monolith` | `http://localhost:8089/actuator/health` | 61 | 61 | 100.00 | 1694.02 | 1750.00 |
