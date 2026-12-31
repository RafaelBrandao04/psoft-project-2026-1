# Resumo de Execução — `20261231-004134_p1-staircase_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `p1-staircase` (rep. `1`) |
| Ambiente / Orquestrador | `p1-monolith` / `compose` |
| Timestamp UTC | `2026-12-31T00:41:34Z` |
| Commit / Branch | `55bc04091b0a` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 11502 | 45.09 | 25883.54 | 37188.20 | 42683.02 | 55289.25 | 0.043 | 100.000 | 99.96 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=11497`, `4xx=5`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.957 % (`4xx inesperados=5`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 19963 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 256 | 256 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-monolith-bench` | 128 | 97.36 | 105.74 | 107.02 | 514.08 | 554.10 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `monolith` | `http://localhost:8089/actuator/health` | 129 | 1 | 0.78 | 2013.32 | 2031.00 |
