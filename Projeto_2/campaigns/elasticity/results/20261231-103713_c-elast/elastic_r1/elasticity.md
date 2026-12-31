# elastic_r1

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 20,1 | 5 | 74 | 85 | 0 | 0 | 27 | 4436 |
| pico (1.ª metade) | 179,6 | 6 | 134 | 472 | 0 | 0 | 71 | 4497 |
| pico (2.ª metade) | 180,3 | 11 | 529 | 3822 | 0 | 3 | 85 | 4960 |
| regresso | 20,0 | 5 | 75 | 86 | 0 | 0 | 27 | 4549 |

Mudanças de escala: `authnusers` 2 → 4 aos 124 s; `authnusers` 4 → 2 aos 320 s.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 21 |
| Limiar → decisão (janela, amostras seguidas) | 42 |
| Decisão → réplicas saudáveis (arranque) | 66 |
| **T_scale_up** (limiar → saudáveis) | 109 |
| Início do pico → réplicas saudáveis | 130 |
| Descida da procura → decisão | 80 |
| Decisão → contentores retirados | 8 |
| **T_scale_down** (descida → contentores retirados) | 89 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 15 | 815 |
| fim do pico | 4,0 | 175 | 1549 |
| fim do regresso | 2,0 | 17 | 757 |

Custo: 1234 réplica·segundo do `authnusers`.
