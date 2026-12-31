# elastic_r3

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,8 | 7 | 90 | 137 | 0 | 0 | 36 | 4423 |
| pico (1.ª metade) | 175,1 | 16 | 2405 | 20224 | 25 | 10 | 85 | 4649 |
| pico (2.ª metade) | 175,4 | 83 | 30328 | 33449 | 594 | 348 | 99 | 5110 |
| regresso | 22,8 | 8 | 31433 | 32938 | 42 | 0 | 47 | 4927 |

Mudanças de escala: `authnusers` 2 → 4 aos 101 s; `authnusers` 4 → 2 aos 363 s.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 2 |
| Limiar → decisão (janela, amostras seguidas) | 39 |
| Decisão → réplicas saudáveis (arranque) | 126 |
| **T_scale_up** (limiar → saudáveis) | 165 |
| Início do pico → réplicas saudáveis | 167 |
| Descida da procura → decisão | 123 |
| Decisão → contentores retirados | 9 |
| **T_scale_down** (descida → contentores retirados) | 131 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 32 | 1100 |
| fim do pico | 4,0 | 332 | 1824 |
| fim do regresso | 2,0 | 23 | 1018 |

Custo: 1362 réplica·segundo do `authnusers`.
