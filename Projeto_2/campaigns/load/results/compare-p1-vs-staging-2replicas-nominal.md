# Antes / depois (`n = 3` vs. `n = 3`)

| Métrica | Baseline: mediana (mín–máx) | Candidato: mediana (mín–máx) | Variação | Leitura |
|---|---:|---:|---:|---|
| Débito (req/s) | 19.99 (19.97–20.00) | 19.97 (19.95–19.98) | -0.1 % | pior (intervalos sobrepostos) |
| Latência p50 (ms) | 4.70 (4.38–6.81) | 8.66 (8.51–10.26) | +84.0 % | pior |
| Latência p95 (ms) | 84.84 (83.71–84.93) | 107.60 (106.77–109.03) | +26.8 % | pior |
| Latência p99 (ms) | 101.06 (100.61–114.82) | 183.45 (172.95–190.59) | +81.5 % | pior |
| Taxa de Erro (%) | 0.00 (0.00–0.00) | 0.00 (0.00–0.00) | n/a | igual |
| Disponibilidade (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |
| Disponibilidade útil M4u (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |

Baseline: `20261230-231525_p1-nominal_r1`, `20261230-231839_p1-nominal_r2`, `20261230-232151_p1-nominal_r3`  
Candidato: `20261230-234810_staging-nominal_r1`, `20261230-235140_staging-nominal_r2`, `20261230-235510_staging-nominal_r3`
