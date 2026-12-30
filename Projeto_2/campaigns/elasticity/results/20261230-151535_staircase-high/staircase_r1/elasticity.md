# staircase_r1

Perfil: 140 req/s (30 s) → 160 req/s (30 s) → 180 req/s (30 s) → 200 req/s (30 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 140 req/s | 136,1 | 5 | 83 | 131 | 0 | 0 | 55 | 4321 |
| 160 req/s | 159,4 | 6 | 105 | 188 | 0 | 0 | 65 | 4331 |
| 180 req/s | 179,5 | 6 | 120 | 216 | 0 | 0 | 73 | 4328 |
| 200 req/s | 197,9 | 8 | 841 | 2854 | 0 | 2 | 76 | 4340 |

CPU média por réplica (%), sem os primeiros 10 s de cada patamar:

| Patamar | books-query | books-command | authnusers | readers | lendings | gateway |
|---|---:|---:|---:|---:|---:|---:|
| 140 req/s | 24 | 6 | 51 | 2 | 6 | 10 |
| 160 req/s | 27 | 6 | 67 | 1 | 5 | 14 |
| 180 req/s | 24 | 8 | 78 | 2 | 5 | 14 |
| 200 req/s | 30 | 8 | 100 | 2 | 6 | 15 |
