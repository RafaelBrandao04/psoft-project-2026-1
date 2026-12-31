# Comparação / Agregação de Repetições (`n = 3`)

## Estatísticas Agregadas (Mediana, Dispersão e Limites)

| Métrica | n | Mediana | Média | Mín | Máx | Desvio Padrão | IQR |
|---|---:|---:|---:|---:|---:|---:|---:|
| Débito (req/s) | 3 | 59.97 | 59.97 | 59.96 | 59.97 | 0.00 | 0.00 |
| Latência p50 (ms) | 3 | 3.46 | 3.47 | 3.37 | 3.58 | 0.11 | 0.11 |
| Latência p95 (ms) | 3 | 85.63 | 85.58 | 85.31 | 85.81 | 0.25 | 0.25 |
| Latência p99 (ms) | 3 | 142.88 | 152.03 | 131.82 | 181.38 | 26.01 | 24.78 |
| Taxa de Erro (%) | 3 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 |
| Disponibilidade (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |
| Disponibilidade útil M4u (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |

## Execuções Incluídas

| Run ID | Cenário | Ambiente | Débito (req/s) | p95 (ms) | p99 (ms) | Erro (%) |
|---|---|---|---:|---:|---:|---:|
| `20261230-232503_p1-peak_r1` | `p1-peak` | `p1-monolith` | 59.96 | 85.63 | 142.88 | 0.000 |
| `20261230-232818_p1-peak_r2` | `p1-peak` | `p1-monolith` | 59.97 | 85.81 | 131.82 | 0.000 |
| `20261230-233132_p1-peak_r3` | `p1-peak` | `p1-monolith` | 59.97 | 85.31 | 181.38 | 0.000 |
