# Patamares de `20261231-005948_p1-staircase-warm_r1`

| Pedidos/s previstos | Respostas/s | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erros | Por lançar | Contentor com mais CPU (média por réplica) |
|---:|---:|---:|---:|---:|---:|---:|---|
| 60 | 58.5 | 16.5 | 196.4 | 1135.6 | 0 | 0 | `lms-monolith-bench` 88 % |
| 100 | 55.7 | 8277.1 | 16774.9 | 19685.0 | 0 | 807 | `lms-monolith-bench` 100 % |
| 140 | 50.9 | 22653.4 | 30779.1 | 36175.6 | 0 | 3803 | `lms-monolith-bench` 100 % |
| 180 | 48.1 | 25885.2 | 34586.7 | 39610.0 | 1 | 5895 | `lms-monolith-bench` 100 % |
| 220 | 51.2 | 26870.0 | 35082.2 | 39619.9 | 1 | 7558 | `lms-monolith-bench` 100 % |

Depois do último patamar chegaram mais 1342 respostas, 0 com erro: não contam na tabela.
