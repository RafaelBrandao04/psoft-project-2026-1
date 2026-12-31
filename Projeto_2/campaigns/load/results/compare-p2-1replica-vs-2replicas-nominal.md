# Antes / depois (`n = 3` vs. `n = 3`)

| Métrica | Baseline: mediana (mín–máx) | Candidato: mediana (mín–máx) | Variação | Leitura |
|---|---:|---:|---:|---|
| Débito (req/s) | 19.98 (19.98–19.99) | 19.97 (19.95–19.98) | -0.1 % | pior (intervalos sobrepostos) |
| Latência p50 (ms) | 6.57 (6.50–6.58) | 8.66 (8.51–10.26) | +31.8 % | pior |
| Latência p95 (ms) | 89.34 (88.98–93.80) | 107.60 (106.77–109.03) | +20.4 % | pior |
| Latência p99 (ms) | 148.01 (135.05–150.70) | 183.45 (172.95–190.59) | +23.9 % | pior |
| Taxa de Erro (%) | 0.00 (0.00–0.00) | 0.00 (0.00–0.00) | n/a | igual |
| Disponibilidade (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |
| Disponibilidade útil M4u (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |

Baseline: `20261231-001101_p2-1replica-nominal_r1`, `20261231-001428_p2-1replica-nominal_r2`, `20261231-001753_p2-1replica-nominal_r3`  
Candidato: `20261230-234810_staging-nominal_r1`, `20261230-235140_staging-nominal_r2`, `20261230-235510_staging-nominal_r3`
