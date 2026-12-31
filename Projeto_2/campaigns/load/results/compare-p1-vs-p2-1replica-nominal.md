# Antes / depois (`n = 3` vs. `n = 3`)

| Métrica | Baseline: mediana (mín–máx) | Candidato: mediana (mín–máx) | Variação | Leitura |
|---|---:|---:|---:|---|
| Débito (req/s) | 19.99 (19.97–20.00) | 19.98 (19.98–19.99) | -0.0 % | pior (intervalos sobrepostos) |
| Latência p50 (ms) | 4.70 (4.38–6.81) | 6.57 (6.50–6.58) | +39.6 % | pior (intervalos sobrepostos) |
| Latência p95 (ms) | 84.84 (83.71–84.93) | 89.34 (88.98–93.80) | +5.3 % | pior |
| Latência p99 (ms) | 101.06 (100.61–114.82) | 148.01 (135.05–150.70) | +46.5 % | pior |
| Taxa de Erro (%) | 0.00 (0.00–0.00) | 0.00 (0.00–0.00) | n/a | igual |
| Disponibilidade (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |
| Disponibilidade útil M4u (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |

Baseline: `20261230-231525_p1-nominal_r1`, `20261230-231839_p1-nominal_r2`, `20261230-232151_p1-nominal_r3`  
Candidato: `20261231-001101_p2-1replica-nominal_r1`, `20261231-001428_p2-1replica-nominal_r2`, `20261231-001753_p2-1replica-nominal_r3`
