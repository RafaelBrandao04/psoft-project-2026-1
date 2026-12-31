# Antes / depois (`n = 3` vs. `n = 3`)

| Métrica | Baseline: mediana (mín–máx) | Candidato: mediana (mín–máx) | Variação | Leitura |
|---|---:|---:|---:|---|
| Débito (req/s) | 59.97 (59.96–59.97) | 59.93 (59.90–59.93) | -0.1 % | pior |
| Latência p50 (ms) | 3.46 (3.37–3.58) | 5.59 (5.58–5.68) | +61.6 % | pior |
| Latência p95 (ms) | 85.63 (85.31–85.81) | 94.53 (93.31–98.21) | +10.4 % | pior |
| Latência p99 (ms) | 142.88 (131.82–181.38) | 154.62 (152.08–155.96) | +8.2 % | pior (intervalos sobrepostos) |
| Taxa de Erro (%) | 0.00 (0.00–0.00) | 0.00 (0.00–0.00) | n/a | igual |
| Disponibilidade (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |
| Disponibilidade útil M4u (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |

Baseline: `20261230-232503_p1-peak_r1`, `20261230-232818_p1-peak_r2`, `20261230-233132_p1-peak_r3`  
Candidato: `20261231-002117_p2-1replica-peak_r1`, `20261231-002440_p2-1replica-peak_r2`, `20261231-002806_p2-1replica-peak_r3`
