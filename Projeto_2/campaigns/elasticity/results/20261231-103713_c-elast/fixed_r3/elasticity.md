# fixed_r3

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,7 | 7 | 94 | 147 | 0 | 0 | 36 | 4336 |
| pico (1.ª metade) | 175,2 | 9 | 3611 | 18106 | 17 | 0 | 75 | 4435 |
| pico (2.ª metade) | 177,8 | 10 | 22987 | 32723 | 172 | 76 | 76 | 4504 |
| regresso | 23,1 | 7 | 32667 | 34329 | 33 | 1 | 38 | 4478 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 0 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 21 | 1039 |
| fim do pico | 2,0 | 202 | 1118 |
| fim do regresso | 2,0 | 18 | 1107 |

Custo: 838 réplica·segundo do `authnusers`.
