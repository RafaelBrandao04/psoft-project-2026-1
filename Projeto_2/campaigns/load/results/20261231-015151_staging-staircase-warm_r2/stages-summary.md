# Patamares de `20261231-015151_staging-staircase-warm_r2`

| Pedidos/s previstos | Respostas/s | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erros | Por lançar | Contentor com mais CPU (média por réplica) |
|---:|---:|---:|---:|---:|---:|---:|---|
| 60 | 59.3 | 18.9 | 241.5 | 514.9 | 0 | 0 | `authnusers` 54 % |
| 100 | 98.5 | 54.5 | 3767.5 | 6707.1 | 0 | 1 | `authnusers` 103 % |
| 140 | 134.6 | 109.7 | 1518.3 | 20334.8 | 10 | 3 | `authnusers` 97 % |
| 180 | 168.7 | 195.1 | 28425.8 | 32561.8 | 244 | 267 | `authnusers` 95 % |
| 220 | 198.2 | 398.4 | 31088.2 | 34871.2 | 420 | 896 | `authnusers` 89 % |

Depois do último patamar chegaram mais 577 respostas, 144 com erro: não contam na tabela.
