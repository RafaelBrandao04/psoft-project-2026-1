# fixed_r2

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,9 | 6 | 84 | 143 | 0 | 0 | 33 | 4327 |
| pico (1.ª metade) | 176,4 | 9 | 3482 | 16117 | 3 | 2 | 74 | 4445 |
| pico (2.ª metade) | 179,9 | 9 | 23178 | 30162 | 347 | 56 | 75 | 4523 |
| regresso | 21,5 | 7 | 30283 | 32254 | 25 | 0 | 40 | 4316 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 2 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 30 | 1101 |
| fim do pico | 1,8 | 178 | 1095 |
| fim do regresso | 2,0 | 20 | 1036 |

Custo: 839 réplica·segundo do `authnusers`.
