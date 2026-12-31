# Antes / depois (`n = 3` vs. `n = 3`)

| Métrica | Baseline: mediana (mín–máx) | Candidato: mediana (mín–máx) | Variação | Leitura |
|---|---:|---:|---:|---|
| Débito (req/s) | 59.93 (59.90–59.93) | 59.92 (59.90–59.93) | -0.0 % | pior (intervalos sobrepostos) |
| Latência p50 (ms) | 5.59 (5.58–5.68) | 6.93 (6.90–7.79) | +23.9 % | pior |
| Latência p95 (ms) | 94.53 (93.31–98.21) | 116.95 (110.89–123.63) | +23.7 % | pior |
| Latência p99 (ms) | 154.62 (152.08–155.96) | 189.01 (175.62–197.03) | +22.2 % | pior |
| Taxa de Erro (%) | 0.00 (0.00–0.00) | 0.00 (0.00–0.00) | n/a | igual |
| Disponibilidade (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |
| Disponibilidade útil M4u (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |

Baseline: `20261231-002117_p2-1replica-peak_r1`, `20261231-002440_p2-1replica-peak_r2`, `20261231-002806_p2-1replica-peak_r3`  
Candidato: `20261230-235838_staging-peak_r1`, `20261231-000209_staging-peak_r2`, `20261231-000539_staging-peak_r3`
