# C-ELAST — 20261230-151840_c-elast

Gerado por `analyze_elasticity.py`. Cada célula tem o valor de cada repetição, pela ordem do número (r1 / r2 / ...).

## Reação

| Modo | Pico (req/s) | Mudanças de escala | Limiar → decisão (s) | Arranque (s) | T_scale_up (s) | T_scale_down (s) | Réplica·s |
|---|---:|---:|---:|---:|---:|---:|---:|
| `fixed` | 180 | 0 / 0 | — / — | — / — | — / — | — / — | 840 / 839 |
| `elastic` | 180 | 2 / 2 | 53 / 44 | 92 / 103 | 145 / 146 | 124 / 132 | 1333 / 1360 |
| `hold` | 60 | 0 / 0 | — / — | — / — | — / — | — / — | 838 / 839 |

## Procura servida

| Janela | Modo | p50 (ms) | p95 (ms) | p95 login (ms) | p95 livro (ms) | Erros | Não lançados | CPU do host (%) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| base | `fixed` | 5 / 7 | 74 / 109 | 87 / 145 | 10 / 11 | 0 / 0 | 0 / 0 | 28 / 40 |
| base | `elastic` | 5 / 8 | 76 / 115 | 97 / 174 | 10 / 15 | 0 / 0 | 0 / 0 | 30 / 53 |
| base | `hold` | 5 / 5 | 75 / 73 | 89 / 109 | 9 / 10 | 0 / 0 | 0 / 0 | 30 / 29 |
| pico (1.ª metade) | `fixed` | 6 / 10 | 110 / 2779 | 691 / 10252 | 20 / 29 | 0 / 0 | 0 / 0 | 70 / 75 |
| pico (1.ª metade) | `elastic` | 10 / 32 | 287 / 2635 | 2954 / 28797 | 118 / 274 | 0 / 44 | 3 / 53 | 80 / 94 |
| pico (1.ª metade) | `hold` | 5 / 5 | 75 / 75 | 98 / 108 | 6 / 6 | 0 / 0 | 0 / 0 | 35 / 35 |
| pico (2.ª metade) | `fixed` | 6 / 9 | 130 / 11523 | 799 / 20102 | 23 / 25 | 0 / 9 | 1 / 1 | 72 / 73 |
| pico (2.ª metade) | `elastic` | 43 / 42 | 7364 / 30057 | 24075 / 32971 | 331 / 389 | 37 / 288 | 18 / 294 | 98 / 97 |
| pico (2.ª metade) | `hold` | 5 / 7 | 77 / 130 | 182 / 421 | 12 / 43 | 0 / 0 | 0 / 0 | 42 / 56 |
| regresso | `fixed` | 6 / 8 | 76 / 15216 | 133 / 18335 | 10 / 13 | 0 / 9 | 0 / 0 | 35 / 41 |
| regresso | `elastic` | 6 / 9 | 96 / 24523 | 12156 / 31696 | 12 / 26 | 0 / 7 | 0 / 1 | 34 / 49 |
| regresso | `hold` | 5 / 8 | 74 / 106 | 95 / 156 | 10 / 13 | 0 / 0 | 0 / 0 | 28 / 42 |

## Recursos do serviço em observação (últimos 30 s de cada fase)

| Fase | Modo | Serviço | Contentores | CPU total (%) | RAM total (MiB) |
|---|---:|---:|---:|---:|---:|
| antes do pico | `fixed` | `authnusers` / `authnusers` | 2 / 2 | 14 / 33 | 824 / 919 |
| antes do pico | `elastic` | `authnusers` / `authnusers` | 2 / 2 | 15 / 27 | 819 / 806 |
| antes do pico | `hold` | `authnusers` / `authnusers` | 2 / 2 | 15 / 15 | 804 / 804 |
| fim do pico | `fixed` | `authnusers` / `authnusers` | 2 / 2 | 166 / 203 | 823 / 998 |
| fim do pico | `elastic` | `authnusers` / `authnusers` | 4 / 4 | 390 / 366 | 1654 / 1688 |
| fim do pico | `hold` | `authnusers` / `authnusers` | 2 / 2 | 42 / 59 | 804 / 805 |
| fim do regresso | `fixed` | `authnusers` / `authnusers` | 2 / 2 | 15 / 25 | 819 / 996 |
| fim do regresso | `elastic` | `authnusers` / `authnusers` | 2 / 2 | 14 / 20 | 812 / 928 |
| fim do regresso | `hold` | `authnusers` / `authnusers` | 2 / 2 | 15 / 29 | 805 / 806 |
