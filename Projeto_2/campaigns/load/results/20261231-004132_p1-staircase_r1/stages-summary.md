# Patamares de `20261231-004132_p1-staircase_r1`

| Pedidos/s previstos | Respostas/s | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erros | Por lançar | Contentor com mais CPU (média por réplica) |
|---:|---:|---:|---:|---:|---:|---:|---|
| 60 | 43.6 | 5639.2 | 13317.8 | 17249.4 | 0 | 149 | `lms-monolith-bench` 97 % |
| 100 | 46.4 | 15671.7 | 24724.6 | 28200.2 | 1 | 1596 | `lms-monolith-bench` 99 % |
| 140 | 46.5 | 27500.1 | 35413.8 | 39621.3 | 1 | 4176 | `lms-monolith-bench` 98 % |
| 180 | 41.9 | 31178.7 | 40676.4 | 45673.1 | 2 | 6186 | `lms-monolith-bench` 98 % |
| 220 | 47.5 | 28767.6 | 39085.8 | 45443.3 | 1 | 7728 | `lms-monolith-bench` 100 % |

Depois do último patamar chegaram mais 1336 respostas, 0 com erro: não contam na tabela.
