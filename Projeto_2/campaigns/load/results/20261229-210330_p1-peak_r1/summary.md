# Resumo de Execução — `20261229-210643_p1-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p1-peak` (rep. `1`) |
| Ambiente / Orquestrador | `p1-monolith` / `compose` |
| Timestamp UTC | `2026-12-29T21:06:43Z` |
| Commit / Branch | `5ccbfc619053` (`main`, dirty=`False`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7201 | 59.62 | 19.50 | 672.82 | 901.62 | 1186.65 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=7201`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 122 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-monolith-bench` | 61 | 73.87 | 96.37 | 108.46 | 427.67 | 445.70 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `monolith` | `http://localhost:8081/actuator/health` | 61 | 27 | 44.26 | 1973.08 | 2032.00 |
