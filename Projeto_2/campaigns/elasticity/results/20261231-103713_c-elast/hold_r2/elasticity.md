# hold_r2

Perfil: 20 req/s (60 s) → 60 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 19,7 | 5 | 74 | 82 | 0 | 0 | 26 | 4190 |
| pico (1.ª metade) | 59,6 | 4 | 75 | 85 | 0 | 0 | 35 | 4194 |
| pico (2.ª metade) | 60,0 | 4 | 74 | 83 | 0 | 0 | 31 | 4204 |
| regresso | 20,2 | 5 | 73 | 85 | 0 | 0 | 25 | 4202 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | — |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 14 | 763 |
| fim do pico | 2,0 | 35 | 768 |
| fim do regresso | 2,0 | 13 | 768 |

Custo: 838 réplica·segundo do `authnusers`.
