# hold_r3

Perfil: 20 req/s (60 s) → 60 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,9 | 7 | 85 | 144 | 0 | 0 | 37 | 4249 |
| pico (1.ª metade) | 59,9 | 6 | 99 | 156 | 0 | 0 | 45 | 4365 |
| pico (2.ª metade) | 60,0 | 6 | 99 | 155 | 0 | 0 | 44 | 4389 |
| regresso | 20,0 | 6 | 84 | 128 | 0 | 0 | 33 | 4388 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | — |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 20 | 1006 |
| fim do pico | 2,0 | 51 | 1004 |
| fim do regresso | 2,0 | 17 | 1004 |

Custo: 839 réplica·segundo do `authnusers`.
