# Comparação / Agregação de Repetições (`n = 3`)

## Estatísticas Agregadas (Mediana, Dispersão e Limites)

| Métrica | n | Mediana | Média | Mín | Máx | Desvio Padrão | IQR |
|---|---:|---:|---:|---:|---:|---:|---:|
| Débito (req/s) | 3 | 19.98 | 19.98 | 19.98 | 19.99 | 0.01 | 0.01 |
| Latência p50 (ms) | 3 | 6.57 | 6.55 | 6.50 | 6.58 | 0.04 | 0.04 |
| Latência p95 (ms) | 3 | 89.34 | 90.71 | 88.98 | 93.80 | 2.68 | 2.41 |
| Latência p99 (ms) | 3 | 148.01 | 144.59 | 135.05 | 150.70 | 8.37 | 7.82 |
| Taxa de Erro (%) | 3 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 |
| Disponibilidade (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |
| Disponibilidade útil M4u (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |

## Execuções Incluídas

| Run ID | Cenário | Ambiente | Débito (req/s) | p95 (ms) | p99 (ms) | Erro (%) |
|---|---|---|---:|---:|---:|---:|
| `20261231-001101_p2-1replica-nominal_r1` | `p2-1replica-nominal` | `p2-1replica` | 19.98 | 88.98 | 135.05 | 0.000 |
| `20261231-001428_p2-1replica-nominal_r2` | `p2-1replica-nominal` | `p2-1replica` | 19.98 | 89.34 | 148.01 | 0.000 |
| `20261231-001753_p2-1replica-nominal_r3` | `p2-1replica-nominal` | `p2-1replica` | 19.99 | 93.80 | 150.70 | 0.000 |
