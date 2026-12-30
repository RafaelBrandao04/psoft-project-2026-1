# elastic_r2

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,9 | 8 | 115 | 151 | 0 | 0 | 53 | 4188 |
| pico (1.ª metade) | 175,3 | 32 | 2635 | 22575 | 44 | 53 | 94 | 4430 |
| pico (2.ª metade) | 176,5 | 42 | 30057 | 31886 | 288 | 294 | 97 | 4999 |
| regresso | 22,2 | 9 | 24523 | 31526 | 7 | 1 | 49 | 4815 |

Mudanças de escala: `authnusers` 2 → 4 aos 104 s; `authnusers` 4 → 2 aos 365 s.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 1 |
| Limiar → decisão (janela, amostras seguidas) | 44 |
| Decisão → réplicas saudáveis (arranque) | 103 |
| **T_scale_up** (limiar → saudáveis) | 146 |
| Início do pico → réplicas saudáveis | 147 |
| Descida da procura → decisão | 125 |
| Decisão → contentores retirados | 7 |
| **T_scale_down** (descida → contentores retirados) | 132 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 27 | 806 |
| fim do pico | 4,0 | 366 | 1688 |
| fim do regresso | 2,0 | 20 | 928 |

Custo: 1360 réplica·segundo do `authnusers`.
