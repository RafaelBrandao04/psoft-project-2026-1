# Antes / depois (`n = 1` vs. `n = 1`)

> **Avisos**
>
> - Baseline: n = 1. As campanhas de carga pedem n = 3.
> - Candidato: n = 1. As campanhas de carga pedem n = 3.

| Métrica | Baseline: mediana (mín–máx) | Candidato: mediana (mín–máx) | Variação | Leitura |
|---|---:|---:|---:|---|
| Débito (req/s) | 137.42 (137.42–137.42) | 139.10 (139.10–139.10) | +1.2 % | melhor |
| Latência p50 (ms) | 10.89 (10.89–10.89) | 25.56 (25.56–25.56) | +134.7 % | pior |
| Latência p95 (ms) | 333.18 (333.18–333.18) | 449.00 (449.00–449.00) | +34.8 % | pior |
| Latência p99 (ms) | 1545.69 (1545.69–1545.69) | 1109.58 (1109.58–1109.58) | -28.2 % | melhor |
| Taxa de Erro (%) | 0.00 (0.00–0.00) | 0.00 (0.00–0.00) | n/a | igual |
| Disponibilidade (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |
| Disponibilidade útil M4u (%) | 100.00 (100.00–100.00) | 100.00 (100.00–100.00) | 0.0 % | igual |

Baseline: `20261229-220150_staging-2replicas-peak_r1`  
Candidato: `20261229-220639_staging-4replicas-peak_r1`
