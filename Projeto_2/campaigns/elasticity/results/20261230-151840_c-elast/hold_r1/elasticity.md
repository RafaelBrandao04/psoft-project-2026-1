# hold_r1

Perfil: 20 req/s (60 s) → 60 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,7 | 5 | 75 | 84 | 0 | 0 | 30 | 4142 |
| pico (1.ª metade) | 59,7 | 5 | 75 | 88 | 0 | 0 | 35 | 4152 |
| pico (2.ª metade) | 60,0 | 5 | 77 | 122 | 0 | 0 | 42 | 4151 |
| regresso | 20,2 | 5 | 74 | 87 | 0 | 0 | 28 | 4153 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | — |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 15 | 804 |
| fim do pico | 2,0 | 42 | 804 |
| fim do regresso | 2,0 | 15 | 805 |

Custo: 838 réplica·segundo do `authnusers`.
