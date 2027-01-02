# Patamares de `20261231-003400_staging-staircase_r1`

| Pedidos/s previstos | Respostas/s | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erros | Por lançar | Contentor com mais CPU (média por réplica) |
|---:|---:|---:|---:|---:|---:|---:|---|
| 60 | 59.3 | 9.1 | 131.1 | 192.7 | 0 | 0 | `authnusers` 35 % |
| 100 | 99.6 | 9.6 | 148.0 | 330.4 | 0 | 0 | `authnusers` 62 % |
| 140 | 138.9 | 13.3 | 267.8 | 1890.3 | 0 | 1 | `authnusers` 92 % |
| 180 | 171.1 | 75.7 | 1056.6 | 16137.3 | 4 | 19 | `authnusers` 98 % |
| 220 | 107.9 | 173.1 | 30343.7 | 35593.9 | 173 | 4107 | `authnusers` 100 % |

Depois do último patamar chegaram mais 598 respostas, 269 com erro: não contam na tabela.
