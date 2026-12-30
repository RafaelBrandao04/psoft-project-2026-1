# elastic_r1

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,9 | 5 | 76 | 90 | 0 | 0 | 30 | 4346 |
| pico (1.ª metade) | 179,3 | 10 | 287 | 2246 | 0 | 3 | 80 | 4476 |
| pico (2.ª metade) | 179,0 | 43 | 7364 | 21810 | 37 | 18 | 98 | 5065 |
| regresso | 20,7 | 6 | 96 | 9514 | 0 | 0 | 34 | 4733 |

Mudanças de escala: `authnusers` 2 → 4 aos 114 s; `authnusers` 4 → 2 aos 360 s.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 1 |
| Limiar → decisão (janela, amostras seguidas) | 53 |
| Decisão → réplicas saudáveis (arranque) | 92 |
| **T_scale_up** (limiar → saudáveis) | 145 |
| Início do pico → réplicas saudáveis | 146 |
| Descida da procura → decisão | 120 |
| Decisão → contentores retirados | 4 |
| **T_scale_down** (descida → contentores retirados) | 124 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 15 | 819 |
| fim do pico | 4,0 | 390 | 1654 |
| fim do regresso | 2,0 | 14 | 812 |

Custo: 1333 réplica·segundo do `authnusers`.
