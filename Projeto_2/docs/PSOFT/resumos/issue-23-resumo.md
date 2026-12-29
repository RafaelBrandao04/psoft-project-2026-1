# Resumo da `ISSUE-23` (`#52`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-23` ([#52](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/52)) — `[ODSOFT] Release Individual (Daniel): Release Gradual + Exposição Progressiva Sem Interrupção Observável`  
> **Responsável (Individual):** Daniel Silva (`1231046`)  
> **Critérios ODSOFT:** `4.4` (*Release Gradual* — **13,5%** global, avaliação individual) e `4.1` (*Exposição gradual sem interrupção observável* — **9,0%** global, evidência principal)  
> **Serviço-alvo:** [`lms-authnusers`](../../../services/lms-authnusers/) (`enhanced-account-profile` em `GET /api/users/me`)  
> **Data de atualização:** `2026-12-29`  
> **Progresso atual:** **implementada e medida com 2 réplicas, em Swarm local e no Staging da `#43`** *(6 execuções preliminares: 9004 pedidos e 0 erros; falta repetir a campanha como oficial após `#31`, `#45` e congelamento `v1.0-frozen` de `#47`)*

---

## 1. Decisão do Serviço-Alvo e da Funcionalidade

- **Serviço escolhido:** **`lms-authnusers`** (um dos 2 serviços fornecidos no enunciado de ODSOFT).
  - Não existe requisito formal na rubrica obrigando a um serviço específico — apenas que seja um microserviço independente do LMS.
  - Pertence a Daniel (`ISSUE-08`), evita conflitos de *merge* com `lms-books` (`ISSUE-15`/`20`/`22`, Rafael), não depende de `lms-lendings` (`#39`, Gonçalo) e já possui PostgreSQL (`users_1`), RabbitMQ, Actuator/Prometheus, SpotBugs e PITest configurados.
- **Funcionalidade controlada pela flag `enhanced-account-profile`:** `GET /api/users/me` (`v1` base sem `accountSummary`; `v2` aditiva com `accountSummary`: `enabled`, `roles`, `createdAt`, `modifiedAt` + cabeçalhos `X-Feature-*` e `X-Served-By`), 100% *backward-compatible* (`ASR-COMPAT`) e sem quebrar nenhum contrato Pact existente.

---

## 2. Tudo o que foi feito (Parte A)

### Ficheiros criados / atualizados

| Ficheiro | Conteúdo |
|---|---|
| [`featureflags/model/RolloutBucket.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/featureflags/model/RolloutBucket.java) | Hash determinístico *cross-language* (`SHA-256(flagKey:subjectKey)` → `big-endian uint32 % 100`) garantindo consistência entre réplicas e monotonicidade (`0% ⊂ 10% ⊂ 25% ⊂ 50% ⊂ 100%`). |
| [`featureflags/model/FeatureFlag.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/featureflags/model/FeatureFlag.java) & [`FeatureFlagEvaluation.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/featureflags/model/FeatureFlagEvaluation.java) | Entidade JPA `T_FEATURE_FLAG` partilhada em PostgreSQL (`enabled` como *kill switch*, `rolloutPercentage` `0..100`, `@Version`, auditoria) + *record* imutável de avaliação. |
| [`featureflags/services/FeatureFlagService.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/featureflags/services/FeatureFlagService.java) (+ `Properties`, `Initializer`, `InvalidationListener`, `Repository`) | Cache local curta (`500 ms`), invalidação instantânea via RabbitMQ *fanout* (`lms.feature-flags.fanout` + `AnonymousQueue` por réplica) com *fallback* resiliente por TTL se o broker falhar, *seeding* idempotente em estado *dark* (`0%`) e métricas Prometheus (`feature_flag_evaluations_total`, `feature_flag_rollout_percentage`). |
| [`featureflags/api/FeatureFlagAdminApi.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/featureflags/api/FeatureFlagAdminApi.java) (+ `UpdateFeatureFlagRequest`, `FeatureFlagView`) | API administrativa protegida (`ROLE_ADMIN`/`ROLE_LIBRARIAN`) para listar, consultar, avaliar e atualizar percentagem/*kill switch* em runtime sem redeploy. |
| [`OwnAccountApi.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/usermanagement/api/OwnAccountApi.java), [`OwnAccountView.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/usermanagement/api/OwnAccountView.java), [`UserService.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/usermanagement/services/UserService.java) | `GET /api/users/me` (`v1`/`v2` atrás da flag, inicialização transacional de `authorities`, cabeçalhos `X-Feature-*` e `X-Served-By`), deixando `PATCH /api/users/me` intacto. |
| [`RabbitmqConfig.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/configuration/RabbitmqConfig.java), [`SecurityConfig.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/configuration/SecurityConfig.java), [`application.properties`](../../../services/lms-authnusers/src/main/resources/application.properties), [`pom.xml`](../../../services/lms-authnusers/pom.xml) | Exchange *fanout* + fila anónima por réplica, RBAC de `GET /api/users/me` e `/api/admin/feature-flags/**`, propriedades externas e inclusão de `featureflags.model.*` no PITest. |
| [`infra/gateway/dynamic/routes.yml`](../../../infra/gateway/dynamic/routes.yml) | Adicionado `PathPrefix('/api/admin/feature-flags')` à rota de `lms-authnusers` no Traefik. |
| [`FeatureFlagModelTest.java`](../../../services/lms-authnusers/src/test/java/pt/psoft/g1/psoftg1/featureflags/model/FeatureFlagModelTest.java) & [`GradualReleaseFeatureFlagTest.java`](../../../services/lms-authnusers/src/test/java/pt/psoft/g1/psoftg1/GradualReleaseFeatureFlagTest.java) | 24 testes unitários de domínio (vetores SHA-256 cruzados com Python, fronteiras, monotonicidade, *kill switch*) + testes Spring Boot (RBAC, coorte 20 utilizadores, `0% → 100%`, *kill switch*, recuo `0%`, simulação multi-réplica via BD + invalidação, Prometheus). |
| [`campaigns/rollout-release/gradual/`](../../../campaigns/rollout-release/gradual/README.md) | Campanha completa `C-ROLLOUT-REL`: `gradual_release_cohort.py` (CLI *stdlib* com zero segredos), `test_gradual_release_cohort.py` (5/5 OK), `gradual-release.js` (`k6` em malha aberta `constant-arrival-rate`) e `run-gradual-release.sh` (com `--repetition`, `--setup-grace-seconds`, `--dry-run` e `--test-rollback`). |
| [`docs/ODSOFT/rollout-release/gradual-release.md`](../../ODSOFT/rollout-release/gradual-release.md) | Documentação Nível 5 com separação *Deployment* vs. *Release*, arquitetura multi-réplica, *gates*, comparação Beta/A-B, riscos e limites/enviesamentos das métricas. |

### Problemas identificados e corrigidos na revisão da Parte A

1. **Publicação pré-commit em `FeatureFlagService.updateFlag()`:** a cache local, o *gauge* Prometheus e o broadcast RabbitMQ *fanout* disparavam antes do commit na BD. Com ≥2 réplicas sob `READ COMMITTED`, outra réplica podia recarregar a linha antiga pré-commit e cacheá-la por `500 ms` (ou receber invalidação fantasma em *rollback*). Corrigido com `TransactionSynchronization.afterCommit()` (`afterCommitOrNow`).
2. **Endpoint diagnóstico `/evaluate` poluía métricas e aceitava flags inexistentes:** `FeatureFlagAdminApi.evaluate()` chamava `evaluate()`, incrementando `feature_flag_evaluations_total` e devolvendo `200` para chaves inexistentes. Criado `previewEvaluation()` estritamente *read-only* (`404` se inexistente, sem alterar métricas) e validado em `GradualReleaseFeatureFlagTest`.
3. **Fallback Docker do `k6` e variáveis por invocação em `run-gradual-release.sh`:** o fallback `grafana/k6:0.54.0` não mapeava caminhos do host para `/campaigns` e `/results` nem encaminhava `RATE_RPS`/`DURATION` específicos do *warm-up*. Reescrito `run_k6 <rate> <duration> <args...>` com mapeamento explícito de caminhos.
4. **Filtro Prometheus omissivo e segurança de arrays vazios em Bash:** `collect-metrics.sh` filtrava apenas `^outbox_` (descartando `feature_flag_*`), e `${PROBE_ARGS[@]}`/`${PROM_ARGS[@]}` falhariam com `set -u` sem `--service-url`. Passado `--prometheus-filter '^(feature_flag_|outbox_)'` e aplicadas expansões seguras `${ARR[@]+"${ARR[@]}"}`.
5. **Repetições (`--repetition`), margem de `setup()` e ordenação/gate em `analyze-stages`:** adicionado `--repetition <n>` (`_r<n>` e `run-meta.json`), `--setup-grace-seconds 6` e margem de `+15 s` na duração do `k6`. Em `gradual_release_cohort.py`, corrigida a ordenação lexicográfica (`100%` antes de `25%`/`50%`) para ordenação numérica `(enabled desc, targetPercentage asc)` e falha explícita do *gate* (`no_requests_in_window`) quando `k6-timeseries.csv` existe mas uma janela tem `0` pedidos.
6. **Cobertura `SpotBugs` e Prometheus em testes:** substituído `user.getAuthorities().size()` por `Hibernate.initialize(user.getAuthorities())` (`RV_RETURN_VALUE_IGNORED_NO_SIDE_EFFECT` → `0` bugs) e ativado `@AutoConfigureObservability` em `GradualReleaseFeatureFlagTest` para validar `/actuator/prometheus`.

7. **Arranque simultâneo de réplicas:** com a tabela vazia, duas réplicas criavam a flag ao mesmo tempo; a exceção de chave duplicada deixava a transação só para *rollback* e a segunda terminava com `UnexpectedRollbackException`. `ensureDefaultFlags()` passou a usar `INSERT … ON CONFLICT DO NOTHING`, com um teste que falha no código anterior.
8. **Registo da coorte:** `prepare` enviava `fullName`, mas `POST /api/public/register` exige `name` e respondia `400`. O servidor *mock* aceitava o campo errado; agora exige os mesmos campos que o serviço.
9. **JWTs no `k6-summary.json`:** o `k6` exporta o que o `setup()` devolve, incluindo os tokens da coorte. O orquestrador apaga-os no fim, também quando a campanha é interrompida.
10. **Python no Windows:** o `python3` da Microsoft Store está no PATH mas não corre. O orquestrador passou a executar cada candidato antes de o escolher.

11. **O *gate* não decidia durante a campanha:** o orquestrador só verificava a audiência entre etapas; os erros e o `p95` eram avaliados no fim, com tudo já exposto. Agora `check-stage` avalia a etapa em curso e recua sozinho; `--test-rollback` passa por essa mesma decisão, em vez de a simular.
12. **`4xx` contados como disponibilidade:** um `404` do *gateway* sem réplicas não fazia falhar o *gate*. Passou a contar como pedido falhado.

### Validação técnica efetuada (`2026-12-28`)

- **Java (`lms-authnusers`, `mvn -B clean verify`):** **`BUILD SUCCESS`** — **58/58** testes OK (incl. `FeatureFlagModelTest` 24/24, `GradualReleaseFeatureFlagTest` 5/5 com Prometheus, criação simultânea da flag e validação *read-only* de `/evaluate`, contratos Pact *consumer* intactos); **PITest 92% (73/79 mortos, 0 sobreviventes, 100% *test strength*)** — `FeatureFlag` **18/18 (100%)** e `RolloutBucket` **17/17 (100%)**; **SpotBugs (`effort=Max`): 0 bugs / 0 erros**.
- **Python (`campaigns/rollout-release/gradual/`):** **5/5 OK**, incluindo vetores SHA-256 idênticos a Java, deteção de *mismatch* (`exit 1`), ordenação numérica, falha de janela vazia e validação de zero segredos em relatórios.
- **Regressão `ci/validation/`:** **18/18 OK**.
- **Bash (`run-gradual-release.sh --dry-run --repetition 2 --test-rollback`):** `exit 0` (`_r2`, `total_duration=135s`), scripts executáveis (`-rwxr-xr-x`).
- **Campanha curta em contentores locais (1 réplica, só para validar os scripts):** **PASS** nas 5 etapas, 551 pedidos medidos, 0 erros, 0 *mismatches* e 0 JWTs nos resultados.
- **Campanha preliminar em Swarm local (2 réplicas, 10 pedidos/s, protocolo `v0.10-pre-freeze`):** 2 progressões completas `0% → 100%` e 2 recuos automáticos aos `25%`. **6002 pedidos, 0 erros, 0 desvios de audiência**, `p95` total entre 13,7 e 24,2 ms, funcionalidade desligada até 1,3 s depois da decisão. Detalhe e limites na secção 6 de [`gradual-release.md`](../../ODSOFT/rollout-release/gradual-release.md).
- **Ensaio no Staging da `#43` (`2026-12-29`, stack completo com 2 réplicas por serviço):** 1 progressão e 1 recuo automático, **3002 pedidos, 0 erros, 0 desvios**, `p95` total 32,4 e 20,2 ms, funcionalidade desligada 1,2 s depois da decisão.

---

## 3. Alinhamento com as rubricas ODSOFT `4.1` e `4.4` (Nível 5: 18–20)

| Requisito da rubrica | Estado | Evidência / Bloqueio |
|---|---|---|
| Separação *Release* vs. *Deployment* e autoria individual | ✅ Feito | Motor `featureflags` partilhado em `lms-authnusers` sem redeploy + [`gradual-release.md`](../../ODSOFT/rollout-release/gradual-release.md) |
| Controlo determinístico de audiência (inclusão/exclusão) | 🟡 Preliminar ✅ | 100 contas verificadas em cada etapa, com 2 réplicas, em Swarm local e no Staging da `#43`; falta a corrida oficial |
| Tráfego contínuo medido antes/durante/depois (`4.1`, `0` erros) | 🟡 Preliminar ✅ | 0 erros em 9004 pedidos (6 execuções); a corrida oficial aguarda `#31`, `#45` e *freeze* `v1.0-frozen` de `#47` |
| Critérios objetivos de progressão e recuo sem redeploy | 🟡 Preliminar ✅ | Recuo decidido pelo *gate* em 3 execuções; falta registo oficial |
| Comparação crítica (Beta/A-B), riscos, enviesamentos e limites | ✅ Feito | Secção 7 de [`gradual-release.md`](../../ODSOFT/rollout-release/gradual-release.md) |

---

## 4. O que falta para concluir a `ISSUE-23` a 100% (Parte B)

| # | Issue bloqueante | Responsável | O que falta |
|---:|---|---|---|
| 1 | **`ISSUE-02` (`#31`)** — PO & Cenários | **Gonçalo** | Confirmar limiares oficiais (`RATE_RPS`, `MAX_P95_MS`) de `C-ROLLOUT-REL`. |
| 2 | ✅ **`ISSUE-14` (`#43`)** — IaC Dev/Staging/Prod (≥2 réplicas) | **Gonçalo** | Feito: campanha ensaiada no `lms-staging`, com as portas por réplica do [`replica-probe.sh`](../../../infra/environments/replica-probe.sh). Foi preciso acrescentar a rota `/api/admin/feature-flags` ao *gateway* dos ambientes. |
| 3 | **`ISSUE-16` (`#45`)** — Servidor Docker Remoto | **Gonçalo** | Confirmar se a campanha oficial corre em Swarm local ou remoto (`run-meta.json`). |
| 4 | **`ISSUE-18` (`#47`)** — Congelamento `v1.0-frozen` | **Daniel + colegas** | Congelar o protocolo antes da campanha oficial (`C1`: *protocol before campaigns*). |

---

## 5. Como fechar a issue

1. Assim que `#31`, `#45` e `#47` (`v1.0-frozen`) fecharem, correr `run-gradual-release.sh` (`n ≥ 2` repetições completas `0% → 10% → 25% → 50% → 100%`) e uma corrida com `--test-rollback` sobre `≥2` réplicas de `lms-authnusers`.
2. Arquivar resultados brutos e resumos em `Projeto_2/campaigns/rollout-release/gradual/results/<run_id>/`.
3. Substituir os resultados preliminares pelos oficiais na Secção 6 de [`gradual-release.md`](../../ODSOFT/rollout-release/gradual-release.md), passar `4.1` e `4.4` (Daniel) para `🟢` em [`odsoft-documentation.md`](../../ODSOFT/odsoft-documentation.md) e marcar este resumo como `✅ Concluído (100%)`.
