# `campaigns/elasticity/` — Campanha `C-ELAST` (`ISSUE-26` / `#55`)

Procura variável (`base → pico → base`) sobre o Staging, com a política de [`infra/scaling/`](../../infra/scaling/README.md) a decidir sozinha quando acrescentar e retirar réplicas. Os resultados estão interpretados em [elasticity-campaign](../../docs/ODSOFT/measurement/elasticity-campaign.md) (operação) e [elasticity-experiments](../../docs/ARQSOFT/evaluation/elasticity-experiments.md) (arquitetura).

| Ficheiro | Função |
|---|---|
| [`run-elasticity.sh`](run-elasticity.sh) | Corre a campanha: repõe as réplicas mínimas, liga o `autoscale-loop.sh`, gera a carga com o [`run-load.sh`](../load/run-load.sh) (`--stages`) e analisa |
| [`analyze_elasticity.py`](analyze_elasticity.py) | Série temporal de 5 em 5 s, `T_scale_up`, `T_scale_down`, recursos libertados, resumo da campanha e gráfico |
| [`host_cpu.py`](host_cpu.py) | CPU total da máquina, para se ver quando é ela o limite |
| [`test_elasticity_scripts.py`](test_elasticity_scripts.py) | Auto-testes, sem Docker nem k6 |

| Modo | Pico | Escala automática | Para quê |
|---|---|---|---|
| `fixed` | acima do limiar | não | Referência: 2 réplicas do princípio ao fim |
| `elastic` | acima do limiar | sim | `QA-ELAST-01` e `QA-ELAST-02` |
| `hold` | 60 req/s | sim | `QA-ELAST-03`: não deve haver mudanças |
| `staircase` | patamares crescentes | não | Encontrar a menor taxa que ultrapassa um limiar |

## Como executar

Na pasta `Projeto_2/`, com o Staging de pé, Python 3.8+ e Git Bash no Windows:

```bash
export LMS_USERNAME="maria@gmail.com"
export LMS_PASSWORD="<password-de-bootstrap>"

./campaigns/elasticity/run-elasticity.sh --peak 180 --dry-run                      # só mostra o plano
./campaigns/elasticity/run-elasticity.sh --modes staircase --repetitions 1 \
  --stairs "140 160 180 200" --stair-seconds 30                                    # escolher o pico (cerca de 3 min)
./campaigns/elasticity/run-elasticity.sh --modes "fixed elastic hold" --peak 180   # campanha (cerca de 50 min; 75 com --repetitions 3)
```

A taxa de pico depende da máquina: repetir a escada antes de cada campanha. A ordem dos modos inverte-se nas repetições pares. Durante a campanha a máquina deve estar livre e não se devem alterar os scripts.

## Resultados

| Pasta | Conteúdo |
|---|---|
| [`20261230-151141_staircase`](results/20261230-151141_staircase/staircase_r1/elasticity.md) | 60 a 140 req/s: nenhum limiar ultrapassado |
| [`20261230-151535_staircase-high`](results/20261230-151535_staircase-high/staircase_r1/elasticity.md) | 140 a 200 req/s: o limiar de CPU é ultrapassado a 180 |
| [`20261230-151840_c-elast`](results/20261230-151840_c-elast/campaign-summary.md) | Campanha preliminar (`v0.11-pre-freeze`): 3 modos, 2 repetições |
| [`20261231-103330_staircase`](results/20261231-103330_staircase/staircase_r1/elasticity.md) | 140 a 200 req/s, antes da campanha oficial: a 180 passam os dois limiares |
| [`20261231-103713_c-elast`](results/20261231-103713_c-elast/campaign-summary.md) | **Campanha oficial** (`v1.0-frozen`): 3 modos, 3 repetições |

Além dos ficheiros do [protocolo](../../docs/ODSOFT/measurement/measurement-protocol.md), cada execução tem `timeline.csv` (série temporal), `elasticity.{md,json}`, `host-cpu.csv` e, com escala automática, `autoscale-decisions.jsonl` (cada decisão e os valores que a justificam). O `k6-timeseries.csv` fica comprimido (`.gz`).
