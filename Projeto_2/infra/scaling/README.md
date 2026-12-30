# `infra/scaling/` — Scripts de Escalabilidade em Docker Swarm (`ISSUE-28` / `#57`)

Política declarativa, avaliador baseado em métricas, executor seguro de *scaling* para Docker Swarm e laço de *autoscaling* reutilizável pela campanha de elasticidade (`ISSUE-26` / `#55`).

> **Autor:** Daniel Silva (`1231046`) · **Critério:** `ODSOFT 3.5` (`20/150` de C3 = 6% global)  
> **Documentação:** [`docs/ODSOFT/measurement/scaling-scripts.md`](../../docs/ODSOFT/measurement/scaling-scripts.md)  
> **Campanha `C-SCALE`:** [`campaigns/scaling/README.md`](../../campaigns/scaling/README.md)  
> **Estado (`2026-12-29`):** 🟡 **Automação concluída e ensaiada com 1 repetição** ([resultados](../../docs/ODSOFT/measurement/scaling-scripts.md)) — limiares de `policy.json` estão marcados como `[PROVISÓRIO #31/#54]` até à calibração com os resultados oficiais da `ISSUE-25` (`#54`).

## Ficheiros

| Ficheiro | Função |
|---|---|
| [`policy.json`](policy.json) | Política declarativa: lista branca de serviços escaláveis, lista proibida de *stateful* (BDs/broker), limites `[min_replicas, max_replicas]` por ambiente, regras `scale_up` (OR) e `scale_down` (AND), banda morta de histerese, `cooldown_s` e `consecutive_breaches`. |
| [`evaluate-scaling.py`](evaluate-scaling.py) | Avaliador Python 3 *stdlib* (`0` dependências externas). Suporta `--run-dir` (resultados `ISSUE-25` agregados por mediana) e `--metrics-csv --window-s` (janela deslizante para `ISSUE-26`). |
| [`scale-service.sh`](scale-service.sh) | Executor Bash portável (Linux / Windows Git Bash) que reutiliza [`infra/environments/lib.sh`](../environments/lib.sh), valida salvaguardas, executa `docker service scale`, aguarda saúde (`wait_ready`), mede `M8` e regista eventos via [`mark-event.sh`](../../campaigns/common/mark-event.sh). |
| [`autoscale-loop.sh`](autoscale-loop.sh) | Laço periódico para acoplar à campanha `C-ELAST` (`ISSUE-26` / `#55`): monitoriza `container-metrics.csv`, exige `consecutive_breaches` e respeita `cooldown_s`. As amostras contam também durante o `cooldown`, sem agir. Usa o `step` da política, salvo com `--step`. |
| [`test_scaling_scripts.py`](test_scaling_scripts.py) | Suite de auto-testes Python 3 `unittest` (*stdlib*). |

## Exemplos de utilização

### 1. Avaliar decisão sobre resultados da `ISSUE-25` (`#54`)

```bash
python3 Projeto_2/infra/scaling/evaluate-scaling.py \
  --env staging \
  --service auto \
  --run-dir Projeto_2/campaigns/load/results/<ts>_staging-peak_r1 \
  --run-dir Projeto_2/campaigns/load/results/<ts>_staging-peak_r2 \
  --run-dir Projeto_2/campaigns/load/results/<ts>_staging-peak_r3 \
  --out-json /tmp/scaling-decision.json \
  --out-md /tmp/scaling-decision.md
```

### 2. Aplicar *scaling* controlado (ou simular com `--dry-run`)

```bash
# Dry-run seguro (não toca no Docker)
./Projeto_2/infra/scaling/scale-service.sh \
  --env staging \
  --service books-query \
  --replicas 4 \
  --dry-run

# Execução real com validação por replica-probe.sh e registo JSON
./Projeto_2/infra/scaling/scale-service.sh \
  --env staging \
  --decision-json /tmp/scaling-decision.json \
  --verify-probes \
  --out-json /tmp/scale-up-result.json

# Via servidor Docker remoto (ISSUE-16 / #45)
(cd Projeto_2/infra/environments && ./remote.sh ../scaling/scale-service.sh --env production --service books-query --replicas 4)
```

### 3. Integração com a campanha de elasticidade (`ISSUE-26` / `#55` — Gonçalo)

Em paralelo com `collect-metrics.sh`:

```bash
./Projeto_2/infra/scaling/autoscale-loop.sh \
  --env staging \
  --service books-query \
  --metrics-csv "$RUN_DIR/container-metrics.csv" \
  --interval 10 \
  --window-s 30 \
  --events-dir "$RUN_DIR" \
  --log-dir "$RUN_DIR/autoscale" \
  --stop-file "$RUN_DIR/.stop"
```

## Salvaguardas impostas

- **Serviços *stateful* bloqueados:** `postgres-books`, `postgres-users`, `postgres-readers`, `postgres-lendings`, `mongo-books` e `rabbitmq` devolvem sempre erro (`exit 2`).
- **Mínimo de 2 réplicas em `staging`/`production`:** garante o requisito `ODSOFT §1.4.2` mesmo em *scale-down*.
- **Máximo de 4 réplicas em `staging`/`production`:** respeita o orçamento de memória do *host* (`~4,5 GB` base + `300–550 MB` por JVM, conforme [`environments.md`](../../docs/ODSOFT/provisioning/environments.md)).
- **`--verify-probes` com `remote.sh` (`DOCKER_HOST` remoto):** `replica-probe.sh` só abre portas em `127.0.0.1` no engine Docker local; quando `DOCKER_HOST` está definido, `scale-service.sh` regista `probes_status="skipped_remote_docker_host"` sem gerar falso erro.
