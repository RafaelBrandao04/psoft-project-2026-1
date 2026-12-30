# fixed_r1

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 20,0 | 5 | 74 | 83 | 0 | 0 | 28 | 4344 |
| pico (1.ª metade) | 180,0 | 6 | 110 | 311 | 0 | 0 | 70 | 4360 |
| pico (2.ª metade) | 179,9 | 6 | 130 | 545 | 0 | 1 | 72 | 4378 |
| regresso | 20,0 | 6 | 76 | 105 | 0 | 0 | 35 | 4356 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 11 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 14 | 824 |
| fim do pico | 2,0 | 166 | 823 |
| fim do regresso | 2,0 | 15 | 819 |

Custo: 840 réplica·segundo do `authnusers`.
