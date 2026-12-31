# Antes / depois (`n = 3` vs. `n = 3`)

| Métrica | Baseline: mediana (mín–máx) | Candidato: mediana (mín–máx) | Variação | Leitura |
|---|---:|---:|---:|---|
| Débito (req/s) | 59.97 (59.96–59.97) | 59.92 (59.90–59.93) | -0.1 % | pior |
| Latência p50 (ms) | 3.46 (3.37–3.58) | 6.93 (6.90–7.79) | +100.3 % | pior |
| Latência p95 (ms) | 85.63 (85.31–85.81) | 116.95 (110.89–123.63) | +36.6 % | pior |
| Latência p99 (ms) | 142.88 (131.82–181.38) | 189.01 (175.62–197.03) | +32.3 % | pior (intervalos sobrepostos) |
| Taxa de Erro (%) | 0.00 (0.00–0.00) | 0.00 (0.00–0.00) | n/a | igual |
| Disponibilidade (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |
| Disponibilidade útil M4u (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |

Baseline: `20261230-232503_p1-peak_r1`, `20261230-232818_p1-peak_r2`, `20261230-233132_p1-peak_r3`  
Candidato: `20261230-235838_staging-peak_r1`, `20261231-000209_staging-peak_r2`, `20261231-000539_staging-peak_r3`
