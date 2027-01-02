# Patamares de `20261231-005003_staging-staircase-warm_r1`

| Pedidos/s previstos | Respostas/s | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erros | Por lançar | Contentor com mais CPU (média por réplica) |
|---:|---:|---:|---:|---:|---:|---:|---|
| 60 | 59.0 | 18.1 | 254.3 | 615.4 | 0 | 0 | `authnusers` 49 % |
| 100 | 98.8 | 33.4 | 1180.8 | 2562.9 | 0 | 0 | `authnusers` 98 % |
| 140 | 134.0 | 72.4 | 2378.9 | 14034.0 | 0 | 4 | `authnusers` 100 % |
| 180 | 168.0 | 154.2 | 5792.8 | 31608.4 | 167 | 279 | `authnusers` 95 % |
| 220 | 202.9 | 311.1 | 30782.4 | 34445.5 | 464 | 671 | `authnusers` 92 % |

Depois do último patamar chegaram mais 644 respostas, 141 com erro: não contam na tabela.
