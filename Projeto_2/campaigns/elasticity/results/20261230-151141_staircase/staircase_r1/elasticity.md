# staircase_r1

Perfil: 60 req/s (30 s) → 80 req/s (30 s) → 100 req/s (30 s) → 120 req/s (30 s) → 140 req/s (30 s). Serviço em observação: `authnusers`. Gerado por `analyze_elasticity.py`; série de 5 em 5 s em `timeline.csv`.

| Janela | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Erros | Não lançados | CPU do host (%) | RAM do stack (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 60 req/s | 59,9 | 7 | 80 | 107 | 0 | 0 | 45 | 4278 |
| 80 req/s | 80,0 | 6 | 81 | 122 | 0 | 0 | 47 | 4282 |
| 100 req/s | 99,9 | 6 | 81 | 113 | 0 | 0 | 50 | 4304 |
| 120 req/s | 120,0 | 6 | 89 | 154 | 0 | 0 | 56 | 4322 |
| 140 req/s | 140,0 | 7 | 98 | 201 | 0 | 0 | 69 | 4331 |

CPU média por réplica (%), sem os primeiros 10 s de cada patamar:

| Patamar | books-query | books-command | authnusers | readers | lendings | gateway |
|---|---:|---:|---:|---:|---:|---:|
| 60 req/s | 25 | 5 | 25 | 1 | 4 | 6 |
| 80 req/s | 28 | 7 | 30 | 1 | 4 | 7 |
| 100 req/s | 22 | 6 | 35 | 2 | 3 | 8 |
| 120 req/s | 34 | 5 | 44 | 1 | 4 | 10 |
| 140 req/s | 44 | 8 | 59 | 3 | 8 | 12 |
