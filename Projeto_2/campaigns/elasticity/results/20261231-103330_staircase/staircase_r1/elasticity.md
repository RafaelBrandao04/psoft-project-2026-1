# staircase_r1

Perfil: 140 req/s (30 s) → 160 req/s (30 s) → 180 req/s (30 s) → 200 req/s (30 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 140 req/s | 139,5 | 13 | 148 | 307 | 0 | 0 | 81 | 4378 |
| 160 req/s | 160,1 | 7 | 120 | 260 | 0 | 0 | 74 | 4413 |
| 180 req/s | 180,1 | 10 | 305 | 710 | 0 | 0 | 79 | 4439 |
| 200 req/s | 199,4 | 8 | 429 | 1727 | 0 | 0 | 77 | 4473 |

CPU média por réplica (%), sem os primeiros 10 s de cada patamar:

| Patamar | books-query | books-command | authnusers | readers | lendings | gateway |
|---|---:|---:|---:|---:|---:|---:|
| 140 req/s | 71 | 12 | 69 | 3 | 7 | 13 |
| 160 req/s | 41 | 10 | 75 | 4 | 8 | 13 |
| 180 req/s | 62 | 11 | 93 | 3 | 7 | 15 |
| 200 req/s | 39 | 10 | 92 | 4 | 5 | 15 |
