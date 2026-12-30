# `campaigns/scaling/` — Campanha `C-SCALE` (`ISSUE-28` / `#57`)

Orquestrador reproduzível de escalabilidade por scripts (`ODSOFT 3.5`), encadeando os resultados de carga da [`ISSUE-25`](../load/README.md) (`#54`), a política declarativa em [`infra/scaling/`](../../infra/scaling/README.md) e o comparador estatístico [`summarize-run.py`](../common/summarize-run.py).

> **Estado (`2026-12-29`):** 🟡 **Ensaiada com uma repetição** (`v0.11-pre-freeze`, [resultados](../../docs/ODSOFT/measurement/scaling-scripts.md#4-resultados-c-scale)); o protocolo está congelado (`v1.0-frozen`) e as execuções oficiais dependem só dos resultados da `#54`.

## Fluxo das 6 fases (`run-scaling-campaign.sh`)

1. **Baseline (`2` réplicas):** reutiliza pastas `--baseline-dirs` da `ISSUE-25` ou executa `n` repetições com [`run-load.sh`](../load/run-load.sh).
2. **Decisão fundamentada:** executa [`evaluate-scaling.py`](../../infra/scaling/evaluate-scaling.py) e grava `scaling-decision.{json,md}`.
3. **Scale-up controlado:** executa [`scale-service.sh`](../../infra/scaling/scale-service.sh) (ex.: `books-query` `2 → 4`), mede `T_scale_up` (`M8`) e valida cada réplica com [`replica-probe.sh`](../../infra/environments/replica-probe.sh).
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

### Reutilizando os resultados oficiais da `ISSUE-25` como baseline

```bash
export LMS_USERNAME="maria@gmail.com"
export LMS_PASSWORD="<password-de-bootstrap>"

./Projeto_2/campaigns/scaling/run-scaling-campaign.sh \
  --env staging \
  --service auto \
  --baseline-dirs "Projeto_2/campaigns/load/results/<ts>_staging-peak_r1,Projeto_2/campaigns/load/results/<ts>_staging-peak_r2,Projeto_2/campaigns/load/results/<ts>_staging-peak_r3" \
  --propagation-lag
```

### Execução oficial (`v1.0-frozen`) — após calibração de `policy.json` com a `#54`

```bash
./Projeto_2/campaigns/scaling/run-scaling-campaign.sh \
  --env staging \
  --service auto \
  --repetitions 3 \
  --rate 60 \
  --protocol-version v1.0-frozen \
  --propagation-lag
```

> **Nota:** se a política devolver `hold` durante o ensaio baseline (ex.: o gargalo ainda não ultrapassou os limiares provisórios), regista-se a decisão e repete-se com `--rate` na menor taxa que ultrapassa um limiar ([protocolo, secção 5](../../docs/ODSOFT/measurement/measurement-protocol.md#5-critérios-de-aceitação-por-campanha)). Forçar a escala com `--target-replicas 4` serve só para diagnóstico.
