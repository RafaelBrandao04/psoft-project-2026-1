# elastic_r2

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,9 | 6 | 88 | 150 | 0 | 0 | 34 | 4225 |
| pico (1.ª metade) | 171,9 | 21 | 2034 | 25440 | 64 | 260 | 88 | 4455 |
| pico (2.ª metade) | 177,6 | 123 | 30666 | 34124 | 765 | 223 | 99 | 4960 |
| regresso | 22,6 | 9 | 32832 | 34351 | 138 | 0 | 51 | 5072 |

Mudanças de escala: `authnusers` 2 → 4 aos 101 s; `authnusers` 4 → 2 aos 396 s.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 2 |
| Limiar → decisão (janela, amostras seguidas) | 39 |
| Decisão → réplicas saudáveis (arranque) | 161 |
| **T_scale_up** (limiar → saudáveis) | 200 |
| Início do pico → réplicas saudáveis | 202 |
| Descida da procura → decisão | 156 |
| Decisão → contentores retirados | 8 |
| **T_scale_down** (descida → contentores retirados) | 164 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 31 | 769 |
| fim do pico | 4,0 | 298 | 1643 |
| fim do regresso | 2,9 | 26 | 1416 |

Custo: 1430 réplica·segundo do `authnusers`.
