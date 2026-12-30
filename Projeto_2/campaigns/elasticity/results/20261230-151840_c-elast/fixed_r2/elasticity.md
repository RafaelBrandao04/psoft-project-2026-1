# fixed_r2

Perfil: 20 req/s (60 s) → 180 req/s (180 s) → 20 req/s (180 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | 20,0 | 7 | 109 | 128 | 0 | 0 | 40 | 4170 |
| pico (1.ª metade) | 178,3 | 10 | 2779 | 8774 | 0 | 0 | 75 | 4262 |
| pico (2.ª metade) | 179,1 | 9 | 11523 | 16625 | 9 | 1 | 73 | 4327 |
| regresso | 21,3 | 8 | 15216 | 17975 | 9 | 0 | 41 | 4301 |

Mudanças de escala: nenhuma.

| Tempo | s |
|---|---:|
| Início do pico → limiar de CPU ultrapassado | 2 |

| Recursos do `authnusers` (30 s) | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|
| antes do pico | 2,0 | 33 | 919 |
| fim do pico | 2,0 | 203 | 998 |
| fim do regresso | 2,0 | 25 | 996 |

Custo: 839 réplica·segundo do `authnusers`.
