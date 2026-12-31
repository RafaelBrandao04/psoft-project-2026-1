# hold_r1

Perfil: 20 req/s (60 s) → 60 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,8 | 7 | 94 | 152 | 0 | 0 | 37 | 4152 |
| pico (1.ª metade) | 59,8 | 5 | 83 | 140 | 0 | 0 | 41 | 4163 |
| pico (2.ª metade) | 60,0 | 4 | 74 | 83 | 0 | 0 | 31 | 4187 |
| regresso | 20,1 | 5 | 74 | 83 | 0 | 0 | 26 | 4193 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | — |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 20 | 760 |
| fim do pico | 2,0 | 39 | 762 |
| fim do regresso | 2,0 | 15 | 764 |

Custo: 839 réplica·segundo do `authnusers`.
