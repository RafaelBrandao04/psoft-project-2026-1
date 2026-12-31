# Comparação / Agregação de Repetições (`n = 3`)

## Estatísticas Agregadas (Mediana, Dispersão e Limites)

| Métrica | n | Mediana | Média | Mín | Máx | Desvio Padrão | IQR |
|---|---:|---:|---:|---:|---:|---:|---:|
| Débito (req/s) | 3 | 19.97 | 19.97 | 19.95 | 19.98 | 0.02 | 0.02 |
| Latência p50 (ms) | 3 | 8.66 | 9.14 | 8.51 | 10.26 | 0.97 | 0.87 |
| Latência p95 (ms) | 3 | 107.60 | 107.80 | 106.77 | 109.03 | 1.14 | 1.13 |
| Latência p99 (ms) | 3 | 183.45 | 182.33 | 172.95 | 190.59 | 8.87 | 8.82 |
| Taxa de Erro (%) | 3 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 |
| Disponibilidade (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |
| Disponibilidade útil M4u (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |

## Execuções Incluídas

| Run ID | Cenário | Ambiente | Débito (req/s) | p95 (ms) | p99 (ms) | Erro (%) |
|---|---|---|---:|---:|---:|---:|
| `20261230-234810_staging-nominal_r1` | `staging-nominal` | `staging` | 19.98 | 107.60 | 183.45 | 0.000 |
| `20261230-235140_staging-nominal_r2` | `staging-nominal` | `staging` | 19.95 | 106.77 | 190.59 | 0.000 |
| `20261230-235510_staging-nominal_r3` | `staging-nominal` | `staging` | 19.97 | 109.03 | 172.95 | 0.000 |
