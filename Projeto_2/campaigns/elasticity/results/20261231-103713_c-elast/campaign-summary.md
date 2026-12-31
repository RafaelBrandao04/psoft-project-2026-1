# C-ELAST — 20261231-103713_c-elast

Gerado por `analyze_elasticity.py`. Cada célula tem o valor de cada repetição, pela ordem do número (r1 / r2 / ...).

## Reação

| Modo | Pico (req/s) | Mudanças de escala | Limiar → decisão (s) | Arranque (s) | T_scale_up (s) | T_scale_down (s) | Réplica·s |
|---|---:|---:|---:|---:|---:|---:|---:|
| `fixed` | 180 | 0 / 0 / 0 | — / — / — | — / — / — | — / — / — | — / — / — | 838 / 839 / 838 |
| `elastic` | 180 | 2 / 2 / 2 | 42 / 39 / 39 | 66 / 161 / 126 | 109 / 200 / 165 | 89 / 164 / 131 | 1234 / 1430 / 1362 |
| `hold` | 60 | 0 / 0 / 0 | — / — / — | — / — / — | — / — / — | — / — / — | 839 / 838 / 839 |

## Procura servida

| Janela | Modo | p50 (ms) | p95 (ms) | p95 login (ms) | p95 livro (ms) | Erros | Não lançados | CPU do host (%) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | `fixed` | 6 / 6 / 7 | 78 / 84 / 94 | 133 / 160 / 163 | 11 / 11 / 10 | 0 / 0 / 0 | 0 / 0 / 0 | 41 / 33 / 36 |
| base | `elastic` | 5 / 6 / 7 | 74 / 88 / 90 | 90 / 177 / 157 | 9 / 10 / 11 | 0 / 0 / 0 | 0 / 0 / 0 | 27 / 34 / 36 |
| base | `hold` | 7 / 5 / 7 | 94 / 74 / 85 | 161 / 88 / 160 | 10 / 10 / 10 | 0 / 0 / 0 | 0 / 0 / 0 | 37 / 26 / 37 |
| pico (1.ª metade) | `fixed` | 5 / 9 / 9 | 96 / 3482 / 3611 | 419 / 18563 / 23085 | 22 / 33 / 29 | 0 / 3 / 17 | 0 / 2 / 0 | 65 / 74 / 75 |
| pico (1.ª metade) | `elastic` | 6 / 21 / 16 | 134 / 2034 / 2405 | 755 / 30790 / 25818 | 59 / 176 / 118 | 0 / 64 / 25 | 0 / 260 / 10 | 71 / 88 / 85 |
| pico (1.ª metade) | `hold` | 5 / 4 / 6 | 83 / 75 / 99 | 163 / 95 / 180 | 9 / 6 / 10 | 0 / 0 / 0 | 0 / 0 / 0 | 41 / 35 / 45 |
| pico (2.ª metade) | `fixed` | 5 / 9 / 10 | 99 / 23178 / 22987 | 473 / 30948 / 33692 | 15 / 30 / 29 | 0 / 347 / 172 | 0 / 56 / 76 | 64 / 75 / 76 |
| pico (2.ª metade) | `elastic` | 11 / 123 / 83 | 529 / 30666 / 30328 | 4427 / 35349 / 34573 | 88 / 537 / 494 | 0 / 765 / 594 | 3 / 223 / 348 | 85 / 99 / 99 |
| pico (2.ª metade) | `hold` | 4 / 4 / 6 | 74 / 74 / 99 | 89 / 90 / 177 | 6 / 6 / 10 | 0 / 0 / 0 | 0 / 0 / 0 | 31 / 31 / 44 |
| regresso | `fixed` | 5 / 7 / 7 | 74 / 30283 / 32667 | 94 / 32647 / 34423 | 9 / 14 / 14 | 0 / 25 / 33 | 0 / 0 / 1 | 27 / 40 / 38 |
| regresso | `elastic` | 5 / 9 / 8 | 75 / 32832 / 31433 | 97 / 34515 / 32984 | 9 / 40 / 24 | 0 / 138 / 42 | 0 / 0 / 0 | 27 / 51 / 47 |
| regresso | `hold` | 5 / 5 / 6 | 74 / 73 / 84 | 89 / 92 / 137 | 9 / 9 / 10 | 0 / 0 / 0 | 0 / 0 / 0 | 26 / 25 / 33 |

## Recursos do serviço em observação (últimos 30 s de cada fase)

| Fase | Modo | Serviço | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|---:|---:|
| antes do pico | `fixed` | `authnusers` / `authnusers` / `authnusers` | 2 / 2 / 2 | 24 / 30 / 21 | 823 / 1101 / 1039 |
| antes do pico | `elastic` | `authnusers` / `authnusers` / `authnusers` | 2 / 2 / 2 | 15 / 31 / 32 | 815 / 769 / 1100 |
| antes do pico | `hold` | `authnusers` / `authnusers` / `authnusers` | 2 / 2 / 2 | 20 / 14 / 20 | 760 / 763 / 1006 |
| fim do pico | `fixed` | `authnusers` / `authnusers` / `authnusers` | 2 / 2 / 2 | 145 / 178 / 202 | 830 / 1095 / 1118 |
| fim do pico | `elastic` | `authnusers` / `authnusers` / `authnusers` | 4 / 4 / 4 | 175 / 298 / 332 | 1549 / 1643 / 1824 |
| fim do pico | `hold` | `authnusers` / `authnusers` / `authnusers` | 2 / 2 / 2 | 39 / 35 / 51 | 762 / 768 / 1004 |
| fim do regresso | `fixed` | `authnusers` / `authnusers` / `authnusers` | 2 / 2 / 2 | 14 / 20 / 18 | 817 / 1036 / 1107 |
| fim do regresso | `elastic` | `authnusers` / `authnusers` / `authnusers` | 2 / 3 / 2 | 17 / 26 / 23 | 757 / 1416 / 1018 |
| fim do regresso | `hold` | `authnusers` / `authnusers` / `authnusers` | 2 / 2 / 2 | 15 / 13 / 17 | 764 / 768 / 1004 |
