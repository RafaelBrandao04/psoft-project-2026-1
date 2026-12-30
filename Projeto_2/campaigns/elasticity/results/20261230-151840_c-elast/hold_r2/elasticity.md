# hold_r2

Perfil: 20 req/s (60 s) → 60 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,8 | 5 | 73 | 85 | 0 | 0 | 29 | 4152 |
| pico (1.ª metade) | 59,8 | 5 | 75 | 87 | 0 | 0 | 35 | 4162 |
| pico (2.ª metade) | 60,0 | 7 | 130 | 350 | 0 | 0 | 56 | 4174 |
| regresso | 20,1 | 8 | 106 | 131 | 0 | 0 | 42 | 4177 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 145 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 15 | 804 |
| fim do pico | 2,0 | 59 | 805 |
| fim do regresso | 2,0 | 29 | 806 |

Custo: 839 réplica·segundo do `authnusers`.
