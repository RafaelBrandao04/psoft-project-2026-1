# Resumo de Execução — `20261231-013047_p1-staircase-warm_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p1-staircase-warm` (rep. `2`) |
| Ambiente / Orquestrador | `p1-monolith` / `compose` |
| Timestamp UTC | `2026-12-31T01:30:47Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`True`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 13479 | 53.81 | 21371.63 | 31209.27 | 35938.75 | 48681.29 | 0.007 | 100.000 | 99.99 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=13478`, `4xx=1`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.993 % (`4xx inesperados=1`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 18017 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 251 | 251 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-monolith-bench` | 125 | 98.17 | 105.73 | 108.00 | 505.37 | 543.50 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `monolith` | `http://localhost:8089/actuator/health` | 126 | 2 | 1.59 | 2011.05 | 2031.00 |
