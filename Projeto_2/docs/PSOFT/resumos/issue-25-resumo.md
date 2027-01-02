# Resumo da `ISSUE-25` (`#54`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-25` ([#54](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/54)) — `[AMBOS] Campanha de Carga em Staging e Avaliação Comparativa Monólito (P1) vs. Microserviços (P2)`  
> **Lead:** Daniel Silva (`1231046`) · **Revisão:** Rafael Brandão (`1220879`), nas decisões `TM-01` e `TM-02`; Gonçalo Neto (`1260529`), na revisão cruzada da `#58`  
> **Critérios / ASRs:** `ODSOFT 3.4` (`30/150` de C3 = **9%** global) + `ARQSOFT 2.4` (`12,5%` nominal, até **18%** na grelha; `ASR-PERF`, `QA-PERF-01..03`)  
> **Data de atualização:** `2027-01-02`  
> **Progresso atual:** ✅ **Concluída (100%), pronta a fechar** — as 3 configurações (P1, P2 com 1 réplica e Staging com 2) correram com 3 repetições e a `v1.0-frozen`, com 0 erros. O `C-CATALOG` também está medido e os dois relatórios estão escritos. O Rafael já reviu com estes dados as decisões de que é autor (`TM-01` e `TM-02`). Os [gráficos](../../../campaigns/load/results/charts/) geram-se com o [`plot_load.py`](../../../campaigns/load/plot_load.py).

---

## 1. O que foi feito

### Ficheiros criados

| Ficheiro | Função |
|---|---|
| [`campaigns/load/monolith-bench.yml`](../../../campaigns/load/monolith-bench.yml) | Compose standalone do monólito `Projeto_1` com porta parametrizada `${MONOLITH_PORT:-8080}:8080` e limites iguais a 1 réplica de `staging.env` (`1.0` CPU, `640M` RAM, `-XX:MaxRAMPercentage=55`). |
| [`campaigns/load/load-mix.js`](../../../campaigns/load/load-mix.js) | Script `k6` em malha aberta (`constant-arrival-rate`), reutilizando `k6-helpers.js` (`measurementOptions`, `recordStatusClass`, `BOOTSTRAP_ISBNS`, `loginJwt`), com mix 90%/10%, métricas dedicadas por operação (`op_get_book_ms`, `op_search_books_ms`, `op_get_author_ms`, `op_login_ms`, `op_write_book_ms`) e cenário separado com VU único (`maxVUs: 1`) para `PATCH /api/books/9789720000019` (`application/x-www-form-urlencoded` + `If-Match`). |
| [`campaigns/load/measure_propagation_lag.py`](../../../campaigns/load/measure_propagation_lag.py) | Sonda Python 3 *stdlib* para **`QA-PERF-03`** (atraso `PATCH` *command* → `GET` *query* via Outbox/RabbitMQ/MongoDB), ISBN dedicado `9789720000026`, saída CSV/JSON/MD e zero segredos nos artefactos. |
| [`campaigns/load/extract_operations_summary.py`](../../../campaigns/load/extract_operations_summary.py) | Utilitário Python 3 *stdlib* cross-platform que **redige JWTs** exportados em `setup_data` de `k6-summary.json` (`[redacted]`) e gera `operations-summary.{json,md}` com `avg/min/p50/p90/p95/p99/max` das 5 operações. |
| [`campaigns/load/run-load.sh`](../../../campaigns/load/run-load.sh) | Runner portável (Linux / Windows Git Bash) de 1 repetição: health check prévio → `replica-probe.sh` (Swarm) → `collect-meta.sh` → *warm-up* separado → `collect-metrics.sh` (`--mode compose\|swarm`, `--stop-file`) + sonda `QA-PERF-03` opcional → `k6 run` (nativo ou Docker `grafana/k6:0.54.0`) → redação JWT + compactação de `k6-timeseries.csv` → `summarize-run.py` + `extract_operations_summary.py`, com `--ci-gate`. |
| [`campaigns/load/run-campaign.sh`](../../../campaigns/load/run-campaign.sh) | Orquestrador dos 3 blocos (`p1`, `staging`, `p2-1replica`) com `n = 3` repetições, *cool-down*, agregações `--compare` e comparações `--baseline`/`--candidate`. |
| [`campaigns/load/run-catalog.sh`](../../../campaigns/load/run-catalog.sh) e [`catalog_search.py`](../../../campaigns/load/catalog_search.py) | `C-CATALOG`: a mesma pesquisa em 5 000 livros, no MongoDB e no PostgreSQL. |
| [`campaigns/load/summarize_stages.py`](../../../campaigns/load/summarize_stages.py) | Resumo por patamar das escadas que procuram o ponto de saturação. |
| [`campaigns/load/plot_load.py`](../../../campaigns/load/plot_load.py) | Gráficos dos relatórios, gerados a partir dos resultados arquivados. |
| [`campaigns/load/test_load_scripts.py`](../../../campaigns/load/test_load_scripts.py) | Testes unitários e de contrato (Python 3 `unittest` *stdlib*) cobrindo ISBN-13, `strip_etag`, sonda end-to-end contra `http.server` mock (atraso e timeout), ausência de segredos, redação de JWT e resumo por operação, paridade `monolith-bench.yml` ↔ `staging.env`, regressão de `handleSummary`, arrays seguros em Bash e `--dry-run` limpo. |
| [`campaigns/load/README.md`](../../../campaigns/load/README.md) | Guia de reprodução dos 3 blocos, modo `--ci-gate` e notas de validade. |
| [`docs/ODSOFT/measurement/load-testing-staging.md`](../../ODSOFT/measurement/load-testing-staging.md) | Relatório operacional `ODSOFT 3.4` (ligação direta à `ISSUE-28`). |
| [`docs/ARQSOFT/evaluation/performance-experiments.md`](../../ARQSOFT/evaluation/performance-experiments.md) | Avaliação arquitetural `ARQSOFT 2.4` (`EXP-PERF-01`, `QA-PERF-01..03`, `TM-01..TM-03`, declaração H2 vs. PostgreSQL+MongoDB+RabbitMQ+Traefik). |

### Ficheiros atualizados

- [`campaigns/README.md`](../../../campaigns/README.md) — link e descrição de `campaigns/load/`.
- [`docs/ODSOFT/odsoft-documentation.md`](../../ODSOFT/odsoft-documentation.md) — mapa documental e linha `3.4`.
- [`docs/ARQSOFT/arqsoft-documentation.md`](../../ARQSOFT/arqsoft-documentation.md) — mapa documental e linha `2.4`.
- [`docs/PSOFT/plano-daniel-silva.md`](../plano-daniel-silva.md) — estado da `ISSUE-25` (`#54`).

---

## 2. Problemas encontrados e corrigidos

1. **`handleSummary()` desativava `--summary-export` no `k6` (crítico):** `load-mix.js` exportava `handleSummary()` devolvendo `{}`, o que no `k6` substitui e suprime a escrita de `--summary-export=k6-summary.json`. **Correção:** removido `handleSummary()` (seguindo `gradual-release.js`) e adicionado teste de regressão em `test_load_scripts.py`.
2. **JWT exportado em `k6-summary.json` (segurança, crítico):** o `k6` serializa o retorno de `setup()` (`setup_data.token`) dentro de `k6-summary.json`. **Correção:** criada função cross-platform `redact_k6_summary_tokens()` em `extract_operations_summary.py`, invocada logo após o `k6` e no `trap cleanup EXIT` de `run-load.sh` (com teste unitário).
3. **Proporção do mix quando `ENABLE_WRITES=false`:** `catalogMix` usava sempre `iter % 98`, distorcendo a percentagem de `login` quando as escritas estavam desligadas. **Correção:** `const totalBuckets = ENABLE_WRITES ? 98 : 100;`.
4. **SLA `QA-PERF-03` fixo em `1000 ms` mesmo em pico:** o protocolo/ADD define `p95 ≤ 1000 ms` (nominal) e `≤ 5000 ms` (pico). **Correção:** `LAG_MAX_P95_MS` passou a ser por perfil (`1000` nominal/custom, `5000` peak).
5. **Segurança Bash `set -u` em arrays vazios e preservação de *exit code*:** `"${PROBE_ARGS[@]}"` em `run-load.sh` e `"${extra[@]}"` em `run-campaign.sh` podiam falhar sob `set -u` em versões mais antigas do Bash; `cleanup()` não preservava explicitamente `exit_code`. **Correção:** expansões `${ARR[@]+"${ARR[@]}"}` e `local exit_code=$?; ... exit "$exit_code"`.
6. **Validação de VUs (`PRE_ALLOCATED_VUS <= MAX_VUS`):** passar `--max-vus` inferior a `2 * rate` faria o `k6` falhar. **Correção:** clamping automático `(( PRE_ALLOCATED_VUS > MAX_VUS )) && PRE_ALLOCATED_VUS="$MAX_VUS"`.
7. **Compactação de `k6-timeseries.csv` e `--mode` explícito no coletor:** `k6 --out csv` gera ~20 linhas por pedido. **Correção:** filtragem com `awk` para `http_reqs`/`http_req_duration` (como em `run-gradual-release.sh`) e passagem explícita de `--mode compose|swarm` para `collect-metrics.sh`.
8. **Resumo por operação em falta:** `summarize-run.py` não tabula métricas customizadas `op_*_ms` (`QA-PERF-01`/`QA-PERF-02`/`TM-02`). **Correção:** criado `extract_operations_summary.py`, chamado automaticamente no passo `[6/6]` de `run-load.sh`.
9. **`--dry-run` criava `results/` vazia:** `run-campaign.sh` executava `mkdir -p "$RESULTS_ROOT"` antes de verificar `DRY_RUN`. **Correção:** protegido com `if [[ "$DRY_RUN" == false ]]` e validado por teste.
10. **Versão do `k6` diferente entre campanhas:** `run-load.sh` usava o `k6` instalado, fosse qual fosse a versão, e as outras campanhas usam a `0.54.0`. **Correção:** só usa o nativo se for a versão de `K6_IMAGE`; caso contrário corre a imagem. O `run-meta.json` regista a versão usada.
11. **`k6` por Docker não funcionava:** no Git Bash os caminhos dos volumes eram convertidos, `localhost` era o próprio contentor e os resultados iam para um volume só de leitura. **Correção:** `host_path`, `host.docker.internal` e ordem dos volumes; verificado com a imagem real contra um servidor simulado.
12. **Bloco de 1 réplica falhava:** o [`README`](../../../campaigns/load/README.md) mandava correr o `verify.sh`, que exige 2 réplicas em *Staging*. Passou para depois da reposição.
13. **Erros por patamar sempre a 0 (`2027-01-02`):** o `summarize_stages.py` lia uma métrica que o `run-load.sh` não guarda, e o relatório dizia que a saturação não dava erros. **Correção:** conta pelo código HTTP de cada pedido; os 6 resumos foram gerados de novo e o relatório corrigido. As medições oficiais não mudaram.

---

## 3. Validação dos scripts antes da campanha (`2026-12-29`)

- `bash -n Projeto_2/campaigns/load/run-load.sh Projeto_2/campaigns/load/run-campaign.sh` → `OK`
- `python3 -m py_compile Projeto_2/campaigns/load/measure_propagation_lag.py Projeto_2/campaigns/load/extract_operations_summary.py Projeto_2/campaigns/load/test_load_scripts.py` → `OK`
- `python3 -m unittest discover -s Projeto_2/campaigns/load -p 'test_*.py' -v` → **10/10 OK** *(inclui a escolha da versão do `k6`, regressão `handleSummary`, redação de JWT e `--dry-run` sem criar `results/`)*
- Dry-runs (`run-load.sh --target p1 --profile nominal --dry-run`, `run-load.sh --target staging --profile peak --propagation-lag --ci-gate --dry-run` com `lag_max_p95=5000ms`, `run-campaign.sh --block all --dry-run` sem criar `results/`) → `exit 0`
- Verificação automática de links relativos nos 8 ficheiros Markdown criados/atualizados → **`0` links partidos**

> **Ensaio de `2026-12-29`:** os 3 blocos correram contra contentores reais, com 1 repetição e o protocolo `v0.10-pre-freeze` ([Staging](../../ODSOFT/measurement/load-testing-staging.md#21-ensaio-preliminar-de-2026-12-29-v010-pre-freeze-n--1), [comparação com o P1](../../ARQSOFT/evaluation/performance-experiments.md#23-ensaio-preliminar-de-2026-12-29-v010-pre-freeze-n--1)). As latências estão inflacionadas pelas rajadas de *logins* do `load-mix.js`, corrigidas na `v0.11`: não se comparam com execuções posteriores.

---

## 3-A. Campanha oficial (`2026-12-31`, `v1.0-frozen`)

| O que se mediu | Resultado |
|---|---|
| Staging a 20 pedidos/s | `p95` de 108 ms, `p99` de 183 ms, 0 erros: **critério cumprido** |
| `QA-PERF-01` (P2 25 % melhor do que o P1) | **Não cumprido:** a 60 pedidos/s, `p95` de 86 ms no P1 e de 117 ms no P2 |
| `QA-PERF-02` e `QA-PERF-03` | Cumpridos |
| `C-CATALOG`: MongoDB contra PostgreSQL, 5 000 livros | Empate, com índices equivalentes |
| Ponto de saturação do Staging | Entre 140 e 180 pedidos/s (exploratório); limita o *login*, que passa a falhar com `503` |

**Ficou por medir o débito máximo do P1:** quando se tentou, o portátil já estava muito mais lento do que nas medições oficiais. Não é exigido pelo `QA-PERF-01` a 60 pedidos/s, mas serviria para mostrar se o P2 aguenta mais carga. Para repetir, ver o [`README`](../../../campaigns/load/README.md#ponto-de-saturação-exploratório).

Verificação (`2027-01-02`): 21/21 testes dos scripts, e os gráficos correspondem aos dados (`plot_load.py --check`).

---

## 4. Alinhamento com as rubricas `ODSOFT 3.4` e `ARQSOFT 2.4` (Nível 5: 18–20)

| Requisito da rubrica | Estado | Evidência / Bloqueio |
|---|---|---|
| Scripts e perfis de carga versionados + *dataset* controlado | ✅ Pronto | `load-mix.js`, `monolith-bench.yml`, `run-load.sh`, `run-campaign.sh`, `measure_propagation_lag.py` |
| Execução em *Staging* (`≥2` réplicas, `n = 3`) com latência, débito, erros e recursos | ✅ Feito (`n = 3`) | [load-testing-staging](../../ODSOFT/measurement/load-testing-staging.md): critério nominal cumprido, 0 erros |
| Comparação justa `P1` vs. `P2 (1 inst.)` vs. `P2 (≥2 réplicas)` + `QA-PERF-01..03` | ✅ Feito (`n = 3`) | [performance-experiments](../../ARQSOFT/evaluation/performance-experiments.md): `QA-PERF-01` não cumprido e explicado; `QA-PERF-02` e `QA-PERF-03` cumpridos |
| Análise de gargalos, variabilidade (`IQR`), limitações (H2 vs. PG+Mongo) e base para `ISSUE-28` | ✅ Feito | O gargalo é a autenticação, e não o catálogo; o `p95` varia 2 % entre repetições em carga nominal e 11 % no pico |

---

## 5. Condições de fecho

| # | Bloqueio / Ação | Issue | Responsável |
|---:|---|---|---|
| 1 | ✅ Limiares fechados como pressupostos do grupo (`Y`, `p95`/`p99`, mix leitura/escrita) | `ISSUE-02` (`#31`) | **Gonçalo** |
| 2 | ✅ *Host* das campanhas fixado: Staging em Swarm local | `ISSUE-18` (`#47`) | **Daniel** |
| 3 | ✅ Protocolo congelado em `v1.0-frozen` (`2026-12-30`) **antes** das execuções oficiais (`C1`) | `ISSUE-18` (`#47`) | **Daniel** |
| 4 | ✅ Executar os 3 blocos (`p1`, `staging`, `p2-1replica`) com `run-campaign.sh` (`n = 3`, mesmo *hardware*) + sonda `QA-PERF-03`, arquivando CSV/JSON/MD em `campaigns/load/results/`. Depois, o cenário complementar `C-CATALOG` (protocolo, secção 4.4), com o [`run-catalog.sh`](../../../campaigns/load/run-catalog.sh) | `ISSUE-25` (`#54`) | **Daniel** |
| 5 | *(Opcional)* Ligar `./campaigns/load/run-load.sh --target staging --profile nominal --ci-gate` como etapa de carga no pipeline de *Staging* | `ISSUE-15` (`#44`) | **Rafael** + Daniel |
| 6 | ✅ Preencher tabelas e análises críticas em [`load-testing-staging.md`](../../ODSOFT/measurement/load-testing-staging.md), [`performance-experiments.md`](../../ARQSOFT/evaluation/performance-experiments.md) e registo de reutilização `C1` em [`experimental-evaluation-design.md`](../../ARQSOFT/evaluation/experimental-evaluation-design.md); atualizar índices | `ISSUE-25` (`#54`) | **Daniel** |

### Passos de fecho

1. ✅ `run-campaign.sh` ensaiado com `v0.10-pre-freeze` contra contentores reais (`2026-12-29`).
2. ✅ Com o protocolo congelado, executar `run-campaign.sh --block <bloco> --repetitions 3 --protocol-version v1.0-frozen` nos 3 blocos (com `--propagation-lag` em `staging` e `p2-1replica`).
3. ✅ Preencher os relatórios ODSOFT e ARQSOFT (incluindo o impacto de H2 *in-memory* vs. PostgreSQL+MongoDB+RabbitMQ+Traefik e a revisão de `TM-01..TM-03`).
4. Fechar a issue `#54`. A leitura do Gonçalo faz parte da revisão cruzada da `#58` e não a impede.
