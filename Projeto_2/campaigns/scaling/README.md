# `campaigns/scaling/` — Campanha `C-SCALE` (`ISSUE-28` / `#57`)

Orquestrador reproduzível de escalabilidade por scripts (`ODSOFT 3.5`), encadeando os resultados de carga da [`ISSUE-25`](../load/README.md) (`#54`), a política declarativa em [`infra/scaling/`](../../infra/scaling/README.md) e o comparador estatístico [`summarize-run.py`](../common/summarize-run.py).

> **Estado (`2027-01-02`):** 🟢 **Campanha oficial feita** (`v1.0-frozen`, 3 repetições, política `1.0`): [resultados e análise](../../docs/ODSOFT/measurement/scaling-scripts.md#42-execuções-oficiais-v10-frozen-n--3-2027-01-01). As decisões da política `1.1` sobre os mesmos dados estão em [`20270102-163630_policy-1.1-reevaluation/`](results/20270102-163630_policy-1.1-reevaluation/). Os `k6-timeseries.csv` ficam comprimidos (`.gz`).

## Fluxo das 6 fases (`run-scaling-campaign.sh`)

1. **Baseline (`2` réplicas):** reutiliza pastas `--baseline-dirs` da `ISSUE-25` ou executa `n` repetições com [`run-load.sh`](../load/run-load.sh), com a CPU do *host* em `host-cpu.csv`.
2. **Decisão fundamentada:** executa [`evaluate-scaling.py`](../../infra/scaling/evaluate-scaling.py) e grava `scaling-decision.{json,md}`.
3. **Scale-up controlado:** executa [`scale-service.sh`](../../infra/scaling/scale-service.sh) (ex.: `authnusers` `2 → 4`), mede `T_scale_up` (`M8`) e valida cada réplica com [`replica-probe.sh`](../../infra/environments/replica-probe.sh).
4. **Nova medição pós-scaling:** repete exatamente o mesmo perfil de carga (`n = 3`) com as novas réplicas.
5. **Comparação antes vs. depois:** executa [`summarize-run.py`](../common/summarize-run.py) (`--baseline ... --candidate ...`) gerando `compare-before-after-scaling.{md,json}`.
6. **Scale-down e verificação:** repõe `min_replicas` (`2`), mede `T_scale_down` e valida o *stack* com [`verify.sh`](../../infra/environments/verify.sh).

## Como executar

### Simulação (`--dry-run`, não cria `results/`)

```bash
./Projeto_2/campaigns/scaling/run-scaling-campaign.sh \
  --env staging \
  --service books-query \
  --dry-run
```

### 1. Decisão a 60 req/s, com os resultados oficiais da `#54`

```bash
export LMS_USERNAME="maria@gmail.com"
export LMS_PASSWORD="<password-de-bootstrap>"

R=Projeto_2/campaigns/load/results/20261230-234758_staging-peak
./Projeto_2/campaigns/scaling/run-scaling-campaign.sh \
  --env staging \
  --service auto \
  --baseline-dirs "${R}_r1,${R}_r2,${R}_r3"
```

Espera-se `hold`: a campanha regista a decisão e termina sem escalar.

### 2. Medição antes e depois, a 140 req/s

```bash
./Projeto_2/campaigns/scaling/run-scaling-campaign.sh \
  --env staging \
  --service auto \
  --repetitions 3 \
  --rate 140 \
  --target-replicas 4
```

É o comando documentado da campanha oficial, feita com a política `1.0`.

- **A taxa** é a menor da escada da `#54` que passa um limiar ([protocolo, secção 5](../../docs/ODSOFT/measurement/measurement-protocol.md#5-critérios-de-aceitação-por-campanha)).
- **O `--target-replicas 4`** garante a nova medição, mesmo que a política decida `hold`, como fez a `1.0`. A decisão fica na mesma em `scaling-decision.{json,md}`. Com a `1.1` pode tirar-se: a subida passa a ser aplicada pela própria decisão.
- **O *warm-up*** fica nos 15 req/s por omissão, 11 % desta carga. Numa campanha nova, usar `--warmup-rate 30`, dentro dos 20 a 30 % que o protocolo sugere.
- **Antes e depois têm de vir da mesma versão do sistema e do mesmo `stack.yml`** (protocolo, secção 1.3).
