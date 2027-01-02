# `campaigns/load/` — Campanha de Carga em Staging e P1 vs. P2 (`ISSUE-25` / `#54`)

Scripts reproduzíveis de teste de carga em malha aberta (`k6`), sonda de propagação CQRS (`QA-PERF-03`) e benchmark do monólito `Projeto_1`, regidos pelo [Protocolo de Medição Repetível](../../docs/ODSOFT/measurement/measurement-protocol.md) (`ISSUE-18` / `#47`).

> **Estado (`2026-12-31`):** Campanha oficial feita com 3 repetições e a `v1.0-frozen` ([Staging](../../docs/ODSOFT/measurement/load-testing-staging.md), [comparação com o P1](../../docs/ARQSOFT/evaluation/performance-experiments.md)). São **preliminares** as execuções com `protocol_version` `v0.x` (secção 1.3 do protocolo) e **exploratórias** as `*-staircase*`; nenhuma entra nas medianas.

## Ficheiros

| Ficheiro | Função |
|---|---|
| [`monolith-bench.yml`](monolith-bench.yml) | Compose standalone do monólito `Projeto_1` com porta `8080` e limites iguais a 1 réplica de `staging.env` (`1.0` CPU, `640M` RAM, `-XX:MaxRAMPercentage=55`). |
| [`load-mix.js`](load-mix.js) | Script `k6` em malha aberta (`constant-arrival-rate`) com o mix do protocolo (90% leituras / 10% auth+escritas), com as operações intercaladas (`MIX_STEP`), métricas por operação (`op_get_book_ms`, `op_search_books_ms`, `op_get_author_ms`, `op_login_ms`, `op_write_book_ms`) e ISBN dedicado `9789720000019` (VU único para evitar `409`). |
| [`measure_propagation_lag.py`](measure_propagation_lag.py) | Sonda Python 3 *stdlib* para **`QA-PERF-03`**: mede o atraso entre `PATCH /api/books/{isbn}` (*command*) e visibilidade no `GET /api/books/{isbn}` (*query*), usando o ISBN dedicado `9789720000026`. |
| [`extract_operations_summary.py`](extract_operations_summary.py) | Redige JWTs exportados pelo `k6` em `k6-summary.json` (portável Linux/Windows) e gera `operations-summary.{json,md}` com `p50/p90/p95/p99` por operação. |
| [`run-load.sh`](run-load.sh) | Runner portável (Linux / Windows Git Bash) de 1 repetição: health check → `replica-probe.sh` (Swarm) → `collect-meta.sh` → *warm-up* separado → `collect-metrics.sh` (`--mode compose\|swarm`) + sonda opcional → `k6 run` → redação JWT + compactação de `k6-timeseries.csv` → `summarize-run.py` + `extract_operations_summary.py`. Com `--stages 60:20,180:180,180:20` a carga é em patamares (`segundos:req/s`), como na [`C-ELAST`](../elasticity/README.md). |
| [`run-campaign.sh`](run-campaign.sh) | Orquestra os 3 blocos (`p1`, `staging`, `p2-1replica`) com `n = 3` repetições, *cool-down* e agregações `--compare` e `--baseline/--candidate`. |
| [`summarize_stages.py`](summarize_stages.py) | Resumo por patamar de uma execução com `--stages` (`stages-summary.md`), para encontrar o ponto de saturação. |
| [`plot_load.py`](plot_load.py) | Gera os gráficos dos relatórios (`results/charts/*.svg`) a partir dos resumos oficiais, só com a biblioteca padrão. `--check` confirma que os guardados correspondem aos dados. |
| [`run-catalog.sh`](run-catalog.sh), [`catalog_search.py`](catalog_search.py) | `C-CATALOG` (protocolo, secção 4.4): cria 5 000 livros pela API e mede a mesma pesquisa no MongoDB e no PostgreSQL do `lms-books`. |
| [`test_load_scripts.py`](test_load_scripts.py), [`test_catalog_search.py`](test_catalog_search.py), [`test_summarize_stages.py`](test_summarize_stages.py), [`test_plot_load.py`](test_plot_load.py) | Testes unitários e de contrato (Python 3 `unittest` *stdlib*). |

## Pré-requisitos e credenciais

- Docker (com Swarm ativo para `staging`/`p2-1replica`) e Bash (Git Bash no Windows).
- Python 3.8+ (usado em `summarize-run.py` e `measure_propagation_lag.py`).
- `k6` `0.54.0`, a versão fixada no protocolo. Se o do *host* for outra versão, o `run-load.sh` usa a imagem `grafana/k6:0.54.0` (`K6_RUNNER=native` força o do *host*). O `run-meta.json` regista a versão usada.
- Credenciais de bibliotecário definidas **exclusivamente em variáveis de ambiente** (nunca no repositório nem em `results/`):

```bash
export LMS_USERNAME="maria@gmail.com"
export LMS_PASSWORD="<password-de-bootstrap>"
```

## Como executar os 3 blocos

### Bloco 1 — Baseline do Monólito P1 (`C-LOAD-P1`)

Compilar o JAR de `Projeto_1` (se ainda não existir) e subir o contentor com limites equivalentes a 1 réplica de Staging:

```bash
(cd Projeto_1 && ./mvnw -B -q package -DskipTests)
docker compose -f Projeto_2/campaigns/load/monolith-bench.yml up -d --build
./Projeto_2/campaigns/load/run-campaign.sh --block p1 --repetitions 3
docker compose -f Projeto_2/campaigns/load/monolith-bench.yml down
```

Se a porta `8080` estiver ocupada (pelo Jenkins, por exemplo), usar outra: `MONOLITH_PORT=8089 docker compose ... up -d` e `run-campaign.sh ... --p1-url http://localhost:8089`.

### Bloco 2 — Staging P2 com ≥2 réplicas (`C-LOAD-STG`, `ODSOFT 3.4`)

```bash
(cd Projeto_2/infra/environments && ./environment.sh up staging && ./verify.sh staging)
./Projeto_2/campaigns/load/run-campaign.sh --block staging --repetitions 3 --propagation-lag
```

### Bloco 3 — P2 com 1 instância (`EXP-PERF-01`, `ARQSOFT 2.4`)

Reduzir temporariamente o stack para 1 réplica por serviço para isolar o *overhead* de distribuição face ao monólito P1:

```bash
(cd Projeto_2/infra/environments && \
  GATEWAY_REPLICAS=1 BOOKS_COMMAND_REPLICAS=1 BOOKS_QUERY_REPLICAS=1 \
  AUTHNUSERS_REPLICAS=1 READERS_REPLICAS=1 LENDINGS_REPLICAS=1 \
  ./environment.sh up staging)

./Projeto_2/campaigns/load/run-campaign.sh --block p2-1replica --repetitions 3 --propagation-lag

# Repor Staging com 2 réplicas no fim:
(cd Projeto_2/infra/environments && ./environment.sh up staging && ./verify.sh staging)
```

O `verify.sh` exige pelo menos 2 réplicas em *Staging*, por isso só se corre depois de repor. O `environment.sh up` já espera que as réplicas fiquem saudáveis.

### Pesquisa num catálogo grande (`C-CATALOG`)

Corre no fim, com o Staging ligado, porque enche o catálogo. Depois, **recriar o ambiente** para voltar aos 10 livros. O `destroy` apaga todos os dados do Staging:

```bash
./Projeto_2/campaigns/load/run-catalog.sh
(cd Projeto_2/infra/environments && ./environment.sh destroy staging && ./environment.sh up staging)
```

### Ponto de saturação (exploratório)

```bash
./Projeto_2/campaigns/load/run-load.sh --target staging --profile custom --scenario staging-staircase --stages 45:60,45:100,45:140,45:180,45:220
python3 Projeto_2/campaigns/load/summarize_stages.py --stages 45:60,45:100,45:140,45:180,45:220 Projeto_2/campaigns/load/results/<ts>_staging-staircase_r1
```

Só vale se, a 60 pedidos/s, o CPU do serviço for parecido com o das execuções oficiais. Caso contrário, a máquina está mais lenta.

### Execução isolada / Gate de CI (`#44`)

```bash
# Dry-run sem tráfego
./Projeto_2/campaigns/load/run-load.sh --target staging --profile peak --propagation-lag --ci-gate --dry-run

# Execução real com pass/fail pelos thresholds do k6
./Projeto_2/campaigns/load/run-load.sh --target staging --profile nominal --ci-gate
```

### Gerar os gráficos

```bash
python3 Projeto_2/campaigns/load/plot_load.py
```

### Comparar resultados já gerados

```bash
python3 Projeto_2/campaigns/common/summarize-run.py \
  --baseline Projeto_2/campaigns/load/results/<ts>_p1-peak_r1 Projeto_2/campaigns/load/results/<ts>_p1-peak_r2 Projeto_2/campaigns/load/results/<ts>_p1-peak_r3 \
  --candidate Projeto_2/campaigns/load/results/<ts>_staging-peak_r1 Projeto_2/campaigns/load/results/<ts>_staging-peak_r2 Projeto_2/campaigns/load/results/<ts>_staging-peak_r3 \
  --out-md Projeto_2/campaigns/load/results/compare-p1-vs-staging-2replicas-peak.md \
  --out-json Projeto_2/campaigns/load/results/compare-p1-vs-staging-2replicas-peak.json
```

## Notas de validade e contrato HTTP

1. **Form-encoding em `PUT`/`PATCH /api/books/{isbn}`:** tanto `Projeto_1` como `lms-books` recebem `CreateBookRequest`/`UpdateBookRequest` via parâmetros de formulário (sem `@RequestBody` JSON). Ambos `load-mix.js` e `measure_propagation_lag.py` usam `application/x-www-form-urlencoded` e `If-Match`.
2. **Isolamento de escrita:** `load-mix.js` usa `9789720000019` (VU único) e `measure_propagation_lag.py` usa `9789720000026` para evitar colisões `409 Conflict` e preservar os 10 livros de *bootstrap*.
3. **H2 *in-memory* vs. PostgreSQL + MongoDB:** `Projeto_1/pom.xml` só inclui `com.h2database:h2`. Essa vantagem do P1 está analisada na [comparação com o P1, secção 3](../../docs/ARQSOFT/evaluation/performance-experiments.md#3-validade-da-comparação-h2-in-memory-p1-vs-postgresql--mongodb--rabbitmq--traefik-p2).
