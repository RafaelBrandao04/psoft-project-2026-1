# Comparação / Agregação de Repetições (`n = 3`)

## Estatísticas Agregadas (Mediana, Dispersão e Limites)

| Métrica | n | Mediana | Média | Mín | Máx | Desvio Padrão | IQR |
|---|---:|---:|---:|---:|---:|---:|---:|
| Débito (req/s) | 3 | 19.99 | 19.98 | 19.97 | 20.00 | 0.01 | 0.01 |
| Latência p50 (ms) | 3 | 4.70 | 5.30 | 4.38 | 6.81 | 1.32 | 1.21 |
| Latência p95 (ms) | 3 | 84.84 | 84.49 | 83.71 | 84.93 | 0.68 | 0.61 |
| Latência p99 (ms) | 3 | 101.06 | 105.50 | 100.61 | 114.82 | 8.08 | 7.10 |
| Taxa de Erro (%) | 3 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 |
| Disponibilidade (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |
| Disponibilidade útil M4u (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |

## Execuções Incluídas

| Run ID | Cenário | Ambiente | Débito (req/s) | p95 (ms) | p99 (ms) | Erro (%) |
|---|---|---|---:|---:|---:|---:|
| `20261230-231525_p1-nominal_r1` | `p1-nominal` | `p1-monolith` | 19.97 | 83.71 | 101.06 | 0.000 |
| `20261230-231839_p1-nominal_r2` | `p1-nominal` | `p1-monolith` | 19.99 | 84.93 | 100.61 | 0.000 |
| `20261230-232151_p1-nominal_r3` | `p1-nominal` | `p1-monolith` | 20.00 | 84.84 | 114.82 | 0.000 |
