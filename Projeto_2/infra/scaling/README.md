# `infra/scaling/` — Scripts de Escalabilidade em Docker Swarm (`ISSUE-28` / `#57`)

Política declarativa, avaliador baseado em métricas, executor seguro de *scaling* para Docker Swarm e laço de *autoscaling* reutilizável pela campanha de elasticidade (`ISSUE-26` / `#55`).

> **Autor:** Daniel Silva (`1231046`) · **Critério:** `ODSOFT 3.5` (`20/150` de C3 = 6% global)  
> **Documentação:** [`docs/ODSOFT/measurement/scaling-scripts.md`](../../docs/ODSOFT/measurement/scaling-scripts.md)  
> **Campanha `C-SCALE`:** [`campaigns/scaling/README.md`](../../campaigns/scaling/README.md)  
> **Estado (`2027-01-02`):** 🟢 **Política `1.1`.** Corrige a condição de CPU do *host* da `1.0`, que na `C-SCALE` oficial recusou uma subida útil: agora só trava o laço automático. Foi [reavaliada sobre os dados arquivados](../../docs/ODSOFT/measurement/scaling-scripts.md#43-a-regra-da-cpu-do-host-falhou), ainda sem uma carga nova.

## Ficheiros

| Ficheiro | Função |
|---|---|
| [`policy.json`](policy.json) | Política declarativa: lista branca de serviços escaláveis, lista proibida de *stateful* (BDs/broker), limites `[min_replicas, max_replicas]` por serviço e `max_extra_replicas` no total de cada ambiente, regras `scale_up` (OR) e `scale_down` (AND), CPU máxima do *host* para subir e modos em que se aplica (`host_cpu_modes`), idade máxima da última amostra (`max_sample_age_s`), banda morta de histerese, `cooldown_s` (e `cooldown_from`: desde a decisão ou desde que ficou pronto) e `consecutive_breaches`. |
| [`evaluate-scaling.py`](evaluate-scaling.py) | Avaliador Python 3 *stdlib* (`0` dependências externas). Suporta `--run-dir` (resultados `ISSUE-25` agregados por mediana) e `--metrics-csv --window-s` (janela deslizante para `ISSUE-26`). Lê a CPU do *host* de um `host-cpu.csv` na mesma pasta ou de `--host-cpu-csv`. |
| [`scale-service.sh`](scale-service.sh) | Executor Bash portável (Linux / Windows Git Bash) que reutiliza [`infra/environments/lib.sh`](../environments/lib.sh), valida salvaguardas, executa `docker service scale`, aguarda saúde (`wait_ready`), mede `M8` e regista eventos via [`mark-event.sh`](../../campaigns/common/mark-event.sh). |
| [`autoscale-loop.sh`](autoscale-loop.sh) | Laço periódico para acoplar à campanha `C-ELAST` (`ISSUE-26` / `#55`): monitoriza `container-metrics.csv`, exige `consecutive_breaches` e respeita `cooldown_s`. As amostras contam também durante o `cooldown`, sem agir. Usa o `step` da política, salvo com `--step`. Uma escala falhada não o termina: volta a avaliar depois do `cooldown` e no fim sai com erro. |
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
  --service auto \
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
- **Limite global:** no máximo 2 réplicas acima do mínimo em `staging`/`production`, somadas por todos os serviços. O `scale-service.sh` lê-as do Swarm e recusa (`exit 2`) também um pedido manual.
- **Folga no *host*:** no laço automático, a política não sobe com a CPU do *host* acima de 75 %. Numa decisão planeada (`--run-dir`) só deixa um aviso, e não se aplica a um `scale-service.sh` manual.
- **Métricas paradas:** com a última amostra há mais de 30 s, o laço não muda a escala.
- **`--verify-probes` com `remote.sh` (`DOCKER_HOST` remoto):** `replica-probe.sh` só abre portas em `127.0.0.1` no engine Docker local; quando `DOCKER_HOST` está definido, `scale-service.sh` regista `probes_status="skipped_remote_docker_host"` sem gerar falso erro.
