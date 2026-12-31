# Comparação / Agregação de Repetições (`n = 3`)

## Estatísticas Agregadas (Mediana, Dispersão e Limites)

| Métrica | n | Mediana | Média | Mín | Máx | Desvio Padrão | IQR |
|---|---:|---:|---:|---:|---:|---:|---:|
| Débito (req/s) | 3 | 59.92 | 59.92 | 59.90 | 59.93 | 0.02 | 0.02 |
| Latência p50 (ms) | 3 | 6.93 | 7.21 | 6.90 | 7.79 | 0.51 | 0.45 |
| Latência p95 (ms) | 3 | 116.95 | 117.16 | 110.89 | 123.63 | 6.37 | 6.37 |
| Latência p99 (ms) | 3 | 189.01 | 187.22 | 175.62 | 197.03 | 10.82 | 10.71 |
| Taxa de Erro (%) | 3 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 |
| Disponibilidade (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |
| Disponibilidade útil M4u (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |

## Execuções Incluídas

| Run ID | Cenário | Ambiente | Débito (req/s) | p95 (ms) | p99 (ms) | Erro (%) |
|---|---|---|---:|---:|---:|---:|
| `20261230-235838_staging-peak_r1` | `staging-peak` | `staging` | 59.92 | 123.63 | 197.03 | 0.000 |
| `20261231-000209_staging-peak_r2` | `staging-peak` | `staging` | 59.93 | 110.89 | 175.62 | 0.000 |
| `20261231-000539_staging-peak_r3` | `staging-peak` | `staging` | 59.90 | 116.95 | 189.01 | 0.000 |
