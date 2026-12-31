# fixed_r1

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,9 | 6 | 78 | 114 | 0 | 0 | 41 | 4450 |
| pico (1.ª metade) | 179,4 | 5 | 96 | 261 | 0 | 0 | 65 | 4467 |
| pico (2.ª metade) | 180,0 | 5 | 99 | 311 | 0 | 0 | 64 | 4476 |
| regresso | 20,3 | 5 | 74 | 84 | 0 | 0 | 27 | 4441 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 10 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 24 | 823 |
| fim do pico | 2,0 | 145 | 830 |
| fim do regresso | 2,0 | 14 | 817 |

Custo: 838 réplica·segundo do `authnusers`.
