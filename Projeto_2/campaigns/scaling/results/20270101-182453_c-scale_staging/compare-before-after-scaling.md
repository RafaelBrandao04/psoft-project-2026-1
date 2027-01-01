# Antes / depois (`n = 3` vs. `n = 3`)

| Métrica | Baseline: mediana (mín–máx) | Candidato: mediana (mín–máx) | Variação | Leitura |
|---|---:|---:|---:|---|
| Débito (req/s) | 110.02 (105.77–110.38) | 138.66 (138.48–138.81) | +26.0 % | melhor |
| Latência p50 (ms) | 66.98 (28.76–525.43) | 65.00 (63.41–66.86) | -3.0 % | melhor (intervalos sobrepostos) |
| Latência p95 (ms) | 25274.02 (19855.75–30088.51) | 930.75 (774.64–1128.10) | -96.3 % | melhor |
| Latência p99 (ms) | 32457.29 (31928.14–33812.66) | 2915.65 (2808.87–4271.81) | -91.0 % | melhor |
| Taxa de Erro (%) | 1.17 (0.66–2.31) | 0.00 (0.00–0.00) | -100.0 % | melhor |
| Disponibilidade (%) | 98.83 (97.69–99.34) | 100.00 (100.00–100.00) | +1.2 % | melhor |
| Disponibilidade útil M4u (%) | 98.83 (97.69–99.34) | 100.00 (100.00–100.00) | +1.2 % | melhor |

Baseline: `20270101-182508_staging-2replicas-peak_r1`, `20270101-182918_staging-2replicas-peak_r2`, `20270101-183326_staging-2replicas-peak_r3`  
Candidato: `20270101-183903_staging-4replicas-peak_r1`, `20270101-184240_staging-4replicas-peak_r2`, `20270101-184622_staging-4replicas-peak_r3`
