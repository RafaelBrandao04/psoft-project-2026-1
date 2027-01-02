# Patamares de `20261231-013044_p1-staircase-warm_r2`

| Pedidos/s previstos | Respostas/s | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erros | Por lançar | Contentor com mais CPU (média por réplica) |
|---:|---:|---:|---:|---:|---:|---:|---|
| 60 | 56.4 | 352.3 | 3808.3 | 5581.6 | 0 | 18 | `lms-monolith-bench` 99 % |
| 100 | 55.0 | 9296.3 | 17923.6 | 20869.8 | 0 | 892 | `lms-monolith-bench` 99 % |
| 140 | 51.2 | 22664.0 | 30751.7 | 36064.9 | 1 | 3908 | `lms-monolith-bench` 99 % |
| 180 | 52.2 | 25472.1 | 33272.7 | 39123.8 | 0 | 5737 | `lms-monolith-bench` 99 % |
| 220 | 55.3 | 24254.2 | 32230.7 | 37846.8 | 0 | 7402 | `lms-monolith-bench` 99 % |

Depois do último patamar chegaram mais 1324 respostas, 0 com erro: não contam na tabela.
