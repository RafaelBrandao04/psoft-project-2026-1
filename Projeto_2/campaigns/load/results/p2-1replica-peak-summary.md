# Comparação / Agregação de Repetições (`n = 3`)

## Estatísticas Agregadas (Mediana, Dispersão e Limites)

| Métrica | n | Mediana | Média | Mín | Máx | Desvio Padrão | IQR |
|---|---:|---:|---:|---:|---:|---:|---:|
| Débito (req/s) | 3 | 59.93 | 59.92 | 59.90 | 59.93 | 0.02 | 0.01 |
| Latência p50 (ms) | 3 | 5.59 | 5.62 | 5.58 | 5.68 | 0.06 | 0.05 |
| Latência p95 (ms) | 3 | 94.53 | 95.35 | 93.31 | 98.21 | 2.55 | 2.45 |
| Latência p99 (ms) | 3 | 154.62 | 154.22 | 152.08 | 155.96 | 1.97 | 1.94 |
| Taxa de Erro (%) | 3 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 |
| Disponibilidade (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |
| Disponibilidade útil M4u (%) | 3 | 100.00 | 100.00 | 100.00 | 100.00 | 0.00 | 0.00 |

## Execuções Incluídas

| Run ID | Cenário | Ambiente | Débito (req/s) | p95 (ms) | p99 (ms) | Erro (%) |
|---|---|---|---:|---:|---:|---:|
| `20261231-002117_p2-1replica-peak_r1` | `p2-1replica-peak` | `p2-1replica` | 59.93 | 98.21 | 152.08 | 0.000 |
| `20261231-002440_p2-1replica-peak_r2` | `p2-1replica-peak` | `p2-1replica` | 59.90 | 93.31 | 155.96 | 0.000 |
| `20261231-002806_p2-1replica-peak_r3` | `p2-1replica-peak` | `p2-1replica` | 59.93 | 94.53 | 154.62 | 0.000 |
