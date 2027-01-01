# Resumo da `ISSUE-28` (`#57`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-28` ([#57](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/57)) — `[ODSOFT] Scripts de Escalabilidade Fundamentados nos Testes de Carga`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Critério ODSOFT:** `3.5` (`20/150` de C3 = **6%** global) · **Desbloqueia:** `ISSUE-26` (`#55`, Elasticidade — Gonçalo)  
> **Data de atualização:** `2027-01-01`  
> **Progresso atual:** 🟡 **Política `1.0` calibrada, campanha oficial por correr** — limiares confirmados com os [números oficiais da `#54`](../../ODSOFT/measurement/load-testing-staging.md#4-ligação-direta-à-issue-28-57--escalabilidade-por-scripts-odsoft-35) e três regras novas vindas da elasticidade (`#55`). As 6 fases da `C-SCALE` já correram no Staging local com 1 repetição.

---

## 1. Tudo o que foi feito (Fase A)

### Ficheiros criados

| Ficheiro | Função |
|---|---|
| [`infra/scaling/policy.json`](../../../infra/scaling/policy.json) | Política declarativa (`1.0`): lista branca `scalable_services`, lista bloqueada `forbidden_stateful_services`, limites `[min_replicas, max_replicas]` por serviço (`staging`/`production`: `2..4`) e 2 réplicas acima do mínimo no total (`max_extra_replicas`), CPU máxima do *host* para subir, regras `scale_up` (OR) / `scale_down` (AND), banda morta de histerese, `cooldown_s` e `consecutive_breaches`. |
| [`infra/scaling/evaluate-scaling.py`](../../../infra/scaling/evaluate-scaling.py) | Avaliador Python 3 *stdlib* com dois modos: `--run-dir` (resultados `ISSUE-25` agregados por mediana) e `--metrics-csv --window-s` (janela deslizante para `ISSUE-26`), seleção automática de gargalo (`--service auto`), extração de `service_cpu_avg_pct`, `service_cpu_p95_pct` e `service_mem_avg_mib`, *cooldown*, *clamping* e saída JSON/Markdown. |
| [`infra/scaling/scale-service.sh`](../../../infra/scaling/scale-service.sh) | Executor Bash portável (Linux / Windows Git Bash) que reutiliza [`infra/environments/lib.sh`](../../../infra/environments/lib.sh), valida allow-list/block-list e limites `min/max`, executa `docker service scale`, aguarda saúde (`wait_ready` com registo estruturado de timeout/rollback), mede `M8`, marca eventos via [`mark-event.sh`](../../../campaigns/common/mark-event.sh) e suporta `--verify-probes` (com guarda `DOCKER_HOST` remoto), `--decision-json` e `--dry-run`. |
| [`infra/scaling/autoscale-loop.sh`](../../../infra/scaling/autoscale-loop.sh) | Laço periódico (ponte direta para a campanha `C-ELAST` da `ISSUE-26` / `#55`) com `consecutive_breaches` isolado por serviço (`LAST_CANDIDATE_SVC`), `cooldown_s` e log `.jsonl`. |
| [`infra/scaling/test_scaling_scripts.py`](../../../infra/scaling/test_scaling_scripts.py) | Suite `unittest` (*stdlib*) cobrindo esquema da política, regras OR/AND, histerese, cooldown, clamping, modo janela deslizante, seleção automática de gargalo, telemetria CPU p95/RAM, rejeição de *stateful* (`exit 2`), `bash -n` e `--dry-run` limpos (`staging`, `production`, `--baseline-dirs` e `--metrics-csv`). |
| [`infra/scaling/README.md`](../../../infra/scaling/README.md) | Guia de utilização standalone, via `remote.sh` (incluindo comportamento de `--verify-probes`) e contrato de integração com a `ISSUE-26`. |
| [`campaigns/scaling/run-scaling-campaign.sh`](../../../campaigns/scaling/run-scaling-campaign.sh) | Orquestrador das 6 fases da campanha `C-SCALE` (baseline → decisão → scale-up com `--decision-json` → medição pós-scaling → comparação `summarize-run.py` → scale-down + `verify.sh`), com *trap* de aviso caso falhe após *scale-up*. |
| [`campaigns/scaling/README.md`](../../../campaigns/scaling/README.md) | Guia de execução preliminar e oficial de `C-SCALE`. |
| [`docs/ODSOFT/measurement/scaling-scripts.md`](../../ODSOFT/measurement/scaling-scripts.md) | Documentação Nível 5: justificação da política, diagrama Mermaid, tabelas prontas para resultados e análise crítica (alternativas, efeitos adversos, limites e melhorias). |

### Ficheiros atualizados

- [`campaigns/README.md`](../../../campaigns/README.md) — entrada `scaling/` (`ISSUE-28` / `#57`).
- [`docs/ODSOFT/measurement/load-testing-staging.md`](../../ODSOFT/measurement/load-testing-staging.md) — ligação cruzada na Secção 4 para `scaling-scripts.md` e `policy.json`.
- [`docs/ODSOFT/odsoft-documentation.md`](../../ODSOFT/odsoft-documentation.md) — mapa documental, linha `3.5` e pendentes imediatos.
- [`docs/PSOFT/plano-daniel-silva.md`](../plano-daniel-silva.md) — estado da `ISSUE-28` (`#57`) e Passo 14.
- [`docs/PSOFT/planeamento.md`](../planeamento.md) — notas de estado da Fase A em `ISSUE-28`.

---

## 2. Problemas identificados e corrigidos durante a revisão da Fase A

1. **Incompatibilidade de `--env production` em `run-scaling-campaign.sh` com `run-load.sh` (crítico):** `run-scaling-campaign.sh` passava `--target "$ENV_NAME"` e fixava `BASE_URL="http://localhost:8300"`, mas [`run-load.sh`](../../../campaigns/load/run-load.sh) só aceita `p1|staging|p2-1replica|local`, fixa `FILTER=^lms-staging_` e `REPLICA_PROBE_ENV="staging"`. **Correção:** `BASE_URL` passa a ser dinâmico (`:8300` em `staging`, `:8400` em `production`), `run_load_group()` envia `--target staging --env "$ENV_NAME" --filter "^${STACK}_"` e adiciona `--no-replica-probe` quando `ENV_NAME != staging`.
2. **Segurança CRLF em Windows Git Bash (`tr -d '\r'`):** saídas multilinha de Python lidas via `mapfile -t` em `scale-service.sh`, `autoscale-loop.sh` e `run-scaling-campaign.sh` podiam manter `\r` no Windows. **Correção:** adicionado `| tr -d '\r'` em todos os `mapfile` provenientes de Python.
3. **Perda de metadados da decisão na Fase 3 de `run-scaling-campaign.sh`:** a chamada a `scale-service.sh` usava `--service`/`--replicas` mesmo quando não havia `--target-replicas` override, gravando `"decision_action": "manual"` em `scale-up-result.json`. **Correção:** sem override (e fora de `--dry-run`), passa `--decision-json "$DECISION_JSON"`, preservando a justificação real das métricas; adicionado também *trim*/validação de `--baseline-dirs` e *trap* `EXIT` com comando de reposição caso falhe após *scale-up*.
4. **`--verify-probes` sobre `remote.sh` (`DOCKER_HOST` remoto):** `replica-probe.sh` só abre portas em `127.0.0.1` no engine Docker local. **Correção:** quando `DOCKER_HOST` está definido (exceto `gateway`), `scale-service.sh` regista `probes_status="skipped_remote_docker_host"` com aviso explícito em vez de falhar falsamente.
5. **Falhas em `wait_ready` sem evento nem relatório JSON (`scale-service.sh`):** se `wait_ready` devolvesse timeout (`rc=1`) ou rollback/paused (`rc=2`), o script terminava imediatamente sem gravar `events.csv` nem `--out-json`. **Correção:** `WAIT_RC` capturado explicitamente, registando `${DIRECTION}_failed` e gravando o relatório JSON (`timeout` / `rollback_or_paused`) antes de terminar.
6. **Contagem cruzada de `consecutive_breaches` em `--service auto` (`autoscale-loop.sh`):** dois serviços diferentes em iterações seguidas acumulavam no mesmo *streak*. **Correção:** introduzido `LAST_CANDIDATE_SVC`, reiniciando o *streak* para `1` sempre que o serviço candidato muda (e para `0` em `hold` ou após *scaling*).
7. **Métricas `service_cpu_p95_pct` e `service_mem_avg_mib` ausentes (`evaluate-scaling.py`):** o relatório de decisão não incluía p95 de CPU nem consumo médio de RAM por serviço para apoiar a análise do orçamento de memória. **Correção:** extraídos em ambos os modos (`--run-dir` e `--metrics-csv` com cálculo linear de p95), expostos em `observed_metrics` e tabelados em `render_markdown()`.
8. **`--service auto` podia nunca reduzir um serviço (`evaluate-scaling.py`):** o candidato era sempre o serviço com mais CPU, também para descer. **Correção:** sem nada a reforçar, escolhe um serviço acima de `min_replicas` com CPU abaixo do limiar de descida; o candidato não depende da ordem das CPU, para não reiniciar o `consecutive_breaches`.
9. **Três defeitos do `autoscale-loop.sh` (`2026-12-30`):** sem `--step` usava passo 1 em vez do 2 da política; recomeçava a contagem das amostras durante o `cooldown`, o que atrasava a descida cerca de 21 s na campanha da `#55`; e no Windows gravava o `autoscale-decisions.jsonl` em cp1252. **Correção:** o passo vem da política, as amostras contam durante o `cooldown` sem agir, e o registo é sempre UTF-8. Um teste novo corre o laço completo e falha com a versão anterior.
10. **Política `1.0` (`2027-01-01`), com os dados da `#54` e da `#55`** ([justificação](../../ODSOFT/measurement/scaling-scripts.md#21-de-onde-vem-cada-valor)):
    - Os limiares provisórios mantêm-se, agora com dados oficiais, e o serviço por omissão passa a ser o `authnusers`.
    - Não sobe com a CPU do *host* acima de 75 %. A `C-SCALE` passa a gravar `host-cpu.csv`.
    - Limite global de réplicas, também no `scale-service.sh`. Com ele atingido, a política retira primeiro réplicas a mais de outro serviço.
    - O `cooldown` da descida conta desde a decisão: pelos registos da `#55`, a descida passaria de 89 · 164 · 131 s para 45 · 87 · 86 s.
11. **Uma descida podia subir réplicas (`evaluate-scaling.py`):** com menos réplicas do que o mínimo (o `lms-readers` a arrancar, na `#55`), a ação era `scale_down` de 1 para 2. **Correção:** passa a `hold`.

---

## 3. Validação técnica efetuada (`2026-12-29`)

- `bash -n Projeto_2/infra/scaling/scale-service.sh Projeto_2/infra/scaling/autoscale-loop.sh Projeto_2/campaigns/scaling/run-scaling-campaign.sh` → `exit 0`
- `python3 -m py_compile Projeto_2/infra/scaling/evaluate-scaling.py Projeto_2/infra/scaling/test_scaling_scripts.py` → `exit 0`
- `python3 -m unittest discover -s Projeto_2/infra/scaling -p 'test_*.py' -v` → **17/17 OK** (**18/18** em `2026-12-30`, com o teste do ponto 9; **26/26** em `2027-01-01`, com os dos pontos 10 e 11)
- `python3 -m unittest discover -s Projeto_2/campaigns/load -p 'test_*.py' -v` → **9/9 OK** (sem regressões)
- Dry-runs de `scale-service.sh`, `autoscale-loop.sh` (com e sem `--metrics-csv`) e `run-scaling-campaign.sh` (`staging`, `production` e `--baseline-dirs`) → `exit 0` e `Projeto_2/campaigns/scaling/results/` **não criada**
- Verificação de links relativos nos 9 ficheiros Markdown criados/atualizados → **`0` links partidos**

> **Ensaio de `2026-12-29`:** a `C-SCALE` correu no Staging local com o protocolo `v0.11-pre-freeze` ([resultados](../../ODSOFT/measurement/scaling-scripts.md#41-execuções-preliminares-v011-pre-freeze-n--1-2026-12-29)). A `60 req/s` a política manteve 2 réplicas; a `140 req/s` escalou o `lms-authnusers` de 2 para 4.

---

## 4. Alinhamento com a rubrica `ODSOFT 3.5` (Nível 5: 18–20)

| Requisito da rubrica | Estado | Evidência / Pendência |
|---|---|---|
| Scripts versionados, limites e decisão reproduzível | ✅ Pronto | `infra/scaling/policy.json`, `evaluate-scaling.py`, `scale-service.sh`, `autoscale-loop.sh` |
| Decisão diretamente ligada aos testes de carga (`#54`) | ✅ Pronto | Cada limiar tem o número da `#54` que o justifica; aplicada às 3 execuções oficiais de pico, a política decide `hold` a 60 req/s |
| Logs antes/depois, tempos `M8` e nova medição comparada (`C-SCALE`) | 🟡 Ensaiado (`n = 1`) | `2 → 4` réplicas em 61 s e retorno em 10 s. O *login* melhorou, mas o `p95` global não: o *host* não tinha folga de CPU. Falta a execução oficial |
| Análise de alternativas, efeitos adversos, limites e melhorias | ✅ Base redigida | Secção 5 de [`scaling-scripts.md`](../../ODSOFT/measurement/scaling-scripts.md); refinar com os números oficiais |

---

## 5. Tudo o que falta para concluir a `ISSUE-28` a 100% (Fase B)

| # | Bloqueio / Ação | Issue | Responsável |
|---:|---|---|---|
| 1 | ✅ Limiares fechados como pressupostos do grupo (`Y`, `p95`/`p99`, mix leitura/escrita) | `ISSUE-02` (`#31`) | **Gonçalo** |
| 2 | ✅ *Host* das campanhas fixado: Staging em Swarm local | `ISSUE-18` (`#47`) | **Daniel** |
| 3 | ✅ Protocolo congelado em `v1.0-frozen` (`2026-12-30`) **antes** das execuções oficiais (`C1`) | `ISSUE-18` (`#47`) | **Daniel** |
| 4 | ✅ Executar `C-LOAD-STG` (`n = 3`) e identificar gargalo real + curva `p95`/CPU | `ISSUE-25` (`#54`) | **Daniel** |
| 5 | ✅ Calibrar [`policy.json`](../../../infra/scaling/policy.json) com os números da `#54` (`policy_version: 1.0`) | `ISSUE-28` (`#57`) | **Daniel** |
| 6 | Executar `run-scaling-campaign.sh` (`n = 3`, `v1.0-frozen`) | `ISSUE-28` (`#57`) | **Daniel** |
| 7 | Preencher tabelas e análise final em [`scaling-scripts.md`](../../ODSOFT/measurement/scaling-scripts.md), passar `3.5` para `🟢` em [`odsoft-documentation.md`](../../ODSOFT/odsoft-documentation.md) e confirmar integração com `ISSUE-26` (`#55`, Gonçalo) | `ISSUE-28` (`#57`) | **Daniel** |

### Passos exatos de fecho

1. ✅ Fluxo completo validado em Swarm com `run-scaling-campaign.sh` e a `v0.11-pre-freeze` (`2026-12-29`); serve de apoio ao Gonçalo em `#55`.
2. Gravar as alterações, para o `run-meta.json` ficar com `dirty: false`, e instalar o Staging com o `stack.yml` atual.
3. Correr a `C-SCALE` como no [README da campanha](../../../campaigns/scaling/README.md): decisão a 60 req/s com as pastas da `#54` e, a 140 req/s, 3 repetições antes e 3 depois.
4. Preencher a Secção 4 e rever a Secção 5 de [`scaling-scripts.md`](../../ODSOFT/measurement/scaling-scripts.md) com os resultados reais (`T_scale_up`, `T_scale_down`, delta `p95`/débito/CPU/RAM e limites observados), atualizar [`odsoft-documentation.md`](../../ODSOFT/odsoft-documentation.md) para `🟢` e fechar a issue `#57`.
