# Plano Passo a Passo — Daniel Silva (`1231046`) | Projeto 2 (ARQSOFT & ODSOFT)

> **Autor / Destinatário:** Daniel Silva (`1231046` · `daniel41silva05`)  
> **Equipa:** Daniel Silva, Rafael Brandão (`1220879`), Gonçalo Neto (`1260529`)  
> **Prazo de entrega:** `2027-01-03` (ARQSOFT e ODSOFT — avaliações individuais e independentes)  
> **Data da análise:** `2026-12-20` *(14 dias até à entrega — **atenção: atravessa Natal e Ano Novo**)*  
> **Última atualização:** `2026-12-29` — Com a `#43` no `main`, suites da `#46`, coletores da `#47`, campanha da `#52` e RF2 (`#38`) executados nos ambientes separados, e nomes RabbitMQ verificados no *broker*. Em `2026-12-28`: Implementada a **Parte A da `ISSUE-09` (`#38` — RF2)** em `lms-readers` (`202`, `PENDING_CLOSURE`, *fan-out/fan-in*, rejeição, compensação, *timeout*, bloqueio `PATCH` em `PENDING_CLOSURE`, 21 testes RF2/domínio, PITest 85.6%, diagramas `VP_N1..N3` + estados e [rf2-encerramento-leitor.md](../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md)) e fechados os contratos Pact mútuos `lms-readers ↔ lms-authnusers` (**`can-i-deploy` verde nos 3 serviços**). Com a entrada do `lms-lendings` (`#39`, Gonçalo), a RF2 foi ensaiada com os 4 serviços e as suites da `#46` passaram a cobri-lo. Faltam 5 dias para `2027-01-03`.  
> **Regra de trabalho nas 6 issues `[AMBOS]` partilhadas:** cada uma tem um **Lead** designado — **o Lead executa e os outros dois revisam**.  
> **Documentos base analisados:**
> - [planeamento.md](planeamento.md)
> - [ARQSOFT 2026-2027 Project 2 for Students.pdf](../enunciado/ARQSOFT%202026-2027%20Project%202%20for%20Students.pdf) e [ARQSOFT 2026-2027 Evaluation Criteria.xlsx](../enunciado/ARQSOFT%202026-2027%20Evaluation%20Criteria.xlsx)
> - [ODSOFT 2026-2027 Project 2 for Students.pdf](../enunciado/ODSOFT%202026-2027%20Project%202%20for%20Students.pdf) e [ODSOFT 2026-2027 Evaluation Criteria.xlsx](../enunciado/ODSOFT%202026-2027%20Evaluation%20Criteria.xlsx)
> - [C1 Objectives and responsibilities.pdf](../enunciado/C1%20Objectives%20and%20responsibilities.pdf) e [C2 Architecturally Significant Requirements.pdf](../enunciado/C2%20Architecturally%20Significant%20Requirements.pdf)

---

## 0. Ponto de Situação Atual do Repositório (`2026-12-28`)

- **Serviços existentes em `Projeto_2/services/`:** 4 microserviços (`lms-books`, `lms-authnusers`, `lms-readers`, `lms-lendings`), todos com `Jenkinsfile`, `.dockerignore`, SpotBugs (`failOnError=true`), JaCoCo e PITest ativos no `./mvnw -B clean verify` (`-Punit-only` para ciclos rápidos locais). O *gateway* já envia `/api/lendings` para o `lms-lendings`.
- **Ambiente base local:** `./infra/dev-up.sh` (a partir de `Projeto_2/`, Docker + JDK 21) compila os 4 serviços e o monólito P1 (`infra/lms-monolith/`) e sobe tudo atrás do **Gateway Traefik `v3.6.2`** em `http://localhost:8000` (dashboard `:8090`): PostgreSQL (`01-create-databases.sql` agora idempotente e aplicado em cada arranque), RabbitMQ (`:15672`), MongoDB, `lms-books` (2 réplicas *command* `:8087`/`:8088` + 2 *query*), `lms-authnusers` (`:8084`), `lms-readers` (`:8085`), `lms-lendings` (2 réplicas `:8089`/`:8091`) e monólito P1 como fallback Strangler Fig.
- **Documentação consolidada:** índices mestres em [arqsoft-documentation.md](../ARQSOFT/arqsoft-documentation.md) e [odsoft-documentation.md](../ODSOFT/odsoft-documentation.md). Os teus artefactos foram movidos para:
  - ADD Iteração 2: [add-iteracao-2-avail-compat.md](../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md)
  - Catálogo de eventos: [domain-events-catalog.md](../ARQSOFT/system-to-be/domain-events-catalog.md)
  - Vistas N3 e fluxo de eventos: `Projeto_2/docs/ARQSOFT/system-to-be/` (`Vista Arquitetural/`, `Vista Implementação/`, `Manifestação/`)
  - Desenho experimental ARQSOFT: [experimental-evaluation-design.md](../ARQSOFT/evaluation/experimental-evaluation-design.md)
  - Protocolo de medição ODSOFT: [measurement-protocol.md](../ODSOFT/measurement/measurement-protocol.md)
  - Resumos por issue: `Projeto_2/docs/PSOFT/resumos/`
- **Estado do trabalho por colega:**
  - **Rafael:** fechou a parte técnica de `#30`, `#32`, `#35`, `#36` (RF1 validado ponta-a-ponta contra o teu `lms-readers`), `#42` (etapa `Contracts` + `canIDeploy`/`recordDeployment` prontos; falta só registar builds de falha controlada no Jenkins) e a sua parte da `#41`. Na `#44`, a [promoção](../ODSOFT/pipelines/promotion.md) dos serviços A e B já usa as tuas suites da `#46` e foi ensaiada num Jenkins temporário; faltam os builds no Jenkins do grupo. Migrou também as [estatísticas, as sugestões e as políticas do P1](../ARQSOFT/system-to-be/functional-requirements/p1-capacidades.md) para os serviços: o teu `lms-readers` passou a enviar `interests` e `version` nos eventos de leitor e a responder a `LibrarySnapshotRequested`.
  - **Daniel:** `#37` e `#38` concluídas; `#33` e `#47` concluídas em tudo o que não depende do Gonçalo.
  - **Gonçalo:** `lms-lendings` (`#39`) e RF3 (`#40`) com código no `main` desde `2026-12-28`; ambientes da `#43` e *scripts* do servidor remoto da `#45` também no `main`; `#31` (PO/ASR), `#34` (ADD3/Sagas) e o servidor real da `#45` são agora o que falta.
- **Armadilhas técnicas / pontos ainda em aberto:**
  - O ficheiro antigo [docker-compose-swarm.yml](../../infra/lms-books/docker-compose-swarm.yml) continua com `postgres` a **`replicas: 2`**: não o usar em medições. Os ambientes da `#43` têm uma só BD por serviço e o Traefik já validado em Swarm.
  - **Notas técnicas do Rafael a reutilizar em `ISSUE-19` (Blue/Green) e `ISSUE-17` (Smoke):**
    - Traefik `v3.1.0` falha com Docker 29 → usar **`traefik:v3.6.2`**.
    - Contentores com `_` no nome levam o Tomcat a devolver `400` nos *health checks* do Traefik sem `hostname: localhost`.
    - Em Windows, editar `infra/gateway/dynamic/routes.yml` requer `docker restart gateway_in_lms_network`.
    - Os scripts em `Projeto_2/infra/rollout/` ainda têm imagens hardcoded (`lmsbooks:1.3.0`/`2.0.2`, `postgres` sem tag), `activateService.sh` só com `/actuator` e typo em `100requests.sh` (a corrigir na `ISSUE-19`).
  - **Pact (`ISSUE-12`):** **Fase A concluída nos 3 serviços existentes (`2026-12-27`)** — `lms-books` (Rafael, 4 *pacts*), `lms-readers` (Daniel, 3 *pacts*) e `lms-authnusers` (Daniel, 2 *pacts*) com publicação/verificação no Pact Broker (`13` interações verificadas: `books ↔ query`, `books ↔ readers` RF1 e `readers → authnusers`), ensaios de `can-i-deploy` (`lms-readers` já fora de `PACT_CAN_I_DEPLOY_IGNORE`), 2 demonstrações de falha *breaking* a bloquear a etapa `Contracts` e análise crítica em [cdc-contracts.md](../ODSOFT/pipelines/cdc-contracts.md). Os contratos RF2 do `lms-readers` e os do `lms-lendings` foram feitos a `2026-12-28` e os das estatísticas a `2026-12-29` (15 *pacts*, 51 interações no total). O `can-i-deploy` já está ligado à promoção da `#44`; falta correr os *builds* de CI dos 4 serviços no Jenkins do grupo.

---

## 1. Mapa Resumo das Issues do Daniel (Execução vs. Revisão)

### Divisão das 6 Issues `[AMBOS]` com Lead *(o Lead faz, os outros revisam)*

| Lead (Executa) | Issues `[AMBOS]` | Papel do Daniel |
|---|---|---|
| **Daniel** | **`ISSUE-18` (`#47`)** (Protocolo & Métricas) · **`ISSUE-25` (`#54`)** (Carga Staging + P1 vs. P2) | **Executa** (Rafael e Gonçalo revisam) |
| **Rafael** | **`ISSUE-01` (`#30`)** (Infra Base & Baseline P1) · **`ISSUE-27` (`#56`)** (Campanha Disponibilidade) | **Apenas revisa** |
| **Gonçalo** | **`ISSUE-02` (`#31`)** (Elicitação PO & Cenários) · **`ISSUE-26` (`#55`)** (Campanha Elasticidade) | **Apenas revisa** |

*(As **3 issues coletivas** — `ISSUE-12` CDC/Pact, `ISSUE-29` Docs ARQSOFT e `ISSUE-30` Docs ODSOFT — mantêm execução distribuída, porque cada elemento implementa os contratos dos seus microserviços e fecha as suas secções de documentação.)*

---

### 1.1 Issues onde o Daniel EXECUTA (9 Principais + 3 Coletivas = 12 Issues)

**Legenda de prontidão:**
- 🟢 **Podes concluir a 100% JÁ** (zero bloqueios externos)
- 🟡 **Podes adiantar grande parte JÁ**, mas **precisas de algo para fechar 100%**
- 🔴 **Bloqueada para fechar 100%** (espera por entregas concretas tuas ou de colegas)

> **Nota sobre pesos de ARQSOFT (`2.3` e `2.4`):** cada subcritério de Implementação (`2.1`–`2.4`) corresponde a 1/4 dos 50% de Implementação (`12,5%` nominal), mas pela fórmula da Grelha P2 (`MIN(SUMPRODUCT(0.3, ...), 100) * 0.6`) pode contribuir até **`18%` da nota (3,6 valores em 20)** como margem antes do teto — ou seja, `ISSUE-12` e `ISSUE-25` têm ainda mais impacto real em ARQSOFT.

| Ordem | Issue (GitHub) | Cadeira | Papel do Daniel | Critérios / Peso | Dependências | Estado Atual (100% agora?) |
|---:|---|---|---|---|---|---|
| 1 | **`ISSUE-04` (`#33`)** | `[ARQSOFT]` | **Responsável** | `ARQ 1.1, 1.2, 1.3` (`ASR-AVAIL`, `ASR-COMPAT`) | `ISSUE-02` (Gonçalo), `ISSUE-05` (Gonçalo) | 🟢 **~98% feita** — Memos `TM-04..06` no formato das aulas, cenários da Iteração 1 (Traefik/MongoDB/catálogo) e vistas UML N3 + EventFlow concluídos; nomes de eventos verificados no *broker*; só faltam os valores finais da `#31` |
| 2 | **`ISSUE-18` (`#47`)** | `[AMBOS]` | **Lead** *(colegas revisam)* | `C1` Protocolo, `OD 3.4, 3.5, 4.1`, `ARQ 2.4` | `ISSUE-02` (Gonçalo), `ISSUE-14` (Gonçalo) | 🟡 **~85% feita** — Protocolo, desenho experimental e scripts comuns (`campaigns/common/`) feitos e adotados pelo Rafael (`Y=40 req/s`); coletores validados no Staging da `#43`; faltam `#31`, `#45` e a revisão dos colegas |
| 3 | **`ISSUE-08` (`#37`)** | `[ARQSOFT]` | **Responsável** | `ARQ 2.1, 2.2` (`lms-readers` + `lms-authnusers`) | `ISSUE-05` (Gonçalo), `ISSUE-10` (Gonçalo) | ✅ **Feita, pode ser fechada** — `lms-readers` + `lms-authnusers` completos com Outbox, Notificações P1, `TM-06`, CI verde, PITest 85%/92%, RF1 verificado; empréstimo, renovação, devolução, atraso e perda ensaiados com o `lms-lendings` real; nomes RabbitMQ verificados no código e no *broker* |
| 4 | **`ISSUE-12` (`#41`)** | `[AMBOS]` | **Coordenador** *(Coletiva)* | `ARQ 2.3` (12,5%–18%) + `OD 1.4` (**60% de C1!**) | **Fase A:** ✅ concluída · **Fase B:** `#39` (`lms-lendings`) + `#44` (CD) | 🟢 **Concluída** — `2026-12-27`: 9 *pacts* nos 3 serviços, 16 interações verificadas no Broker (`books ↔ query`, `books ↔ readers` RF1, `readers ↔ authnusers` RF2), `can-i-deploy` verde nos 3 serviços (desbloqueando `#44`), 2 falhas *breaking* e [cdc-contracts.md](../ODSOFT/pipelines/cdc-contracts.md); `2026-12-30`: 4 serviços verificados no Jenkins (15 *pacts*, 60 interações com o contrato REST `lms-readers` → `lms-authnusers`) e um *build* bloqueado na etapa `Contracts`; gate CD ligado na `#44` |
| 5 | **`ISSUE-09` (`#38`)** | `[ARQSOFT]` | **Responsável** *(Individual)* | `ARQ 2.1, 2.2` (**RF2 Saga**) | `ISSUE-05` (Gonçalo), `ISSUE-10` (Gonçalo) | ✅ **Feita, pode ser fechada** — Iniciador `lms-readers` (`202`, `PENDING_CLOSURE`, *fan-out/fan-in*, rejeição, compensação, *timeout*, bloqueio `PATCH` em `PENDING_CLOSURE`), 21 testes RF2/domínio, PITest 85.6% (`ReaderClosureSaga` 95.7%), Pact mútuo verde, `VP_N1..N3` + estados e [rf2-encerramento-leitor.md](../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md); ensaiada com os 4 serviços reais pelo *gateway* e repetida no Staging com 2 réplicas |
| 6 | **`ISSUE-17` (`#46`)** | `[ODSOFT]` | **Responsável** | `OD 3.6` (**1,5%** = 5/150 de C3) + base de `3.1` e `4.2` | `ISSUE-13` ✅, `ISSUE-14` (Gonçalo) | 🟡 **~85% feita** — Suites Python *stdlib* multi-réplica (`ci/validation/`), helpers `smokeTest`/`postDeployValidation` endurecidos em `service-pipeline.groovy`, 21/21 auto-testes, validação real local contra `dev-up.sh` e nos ambientes Dev/Staging da `#43`, reutilizada em 2 fluxos (`#48` Blue/Green e `#49` Canary) e [smoke-and-validation.md](../ODSOFT/pipelines/smoke-and-validation.md); já ligada à promoção da `#44` (ensaiada num Jenkins temporário); faltam os *builds* no Jenkins do grupo |
| 7 | **`ISSUE-25` (`#54`)** | `[AMBOS]` | **Lead** *(colegas revisam)* | `OD 3.4` (9%) + `ARQ 2.4` (12,5%–18%) | **Bloco 1 (P1):** scripts ✅; execução após `#31`/`#47` · **Bloco 2 (OD):** `#43` ✅ · **Bloco 3 (ARQ):** `#39` ✅ | 🟡 **Ensaiada com 1 repetição** — `campaigns/load/` pronto (`monolith-bench.yml`, `load-mix.js`, `measure_propagation_lag.py`, `run-load.sh`, `run-campaign.sh`, testes), 3 configurações medidas com 0 erros e [issue-25-resumo.md](resumos/issue-25-resumo.md); execuções oficiais aguardam `#31`, `#45` e `v1.0-frozen` de `#47` |
| 8 | **`ISSUE-19` (`#48`)** | `[ODSOFT]` | **Responsável** *(Individual)* | `OD 3.8` Blue/Green (9%) + apoio `OD 4.1` | `ISSUE-14` ✅, `ISSUE-17` ✅, `ISSUE-18` 🟡 | 🟡 **Ensaiada em Swarm local** — `infra/rollout/blue-green/` (`lms-authnusers`, Traefik `v3.6.2` troca atómica, PostgreSQL único, validação *dark* via `#46`, *warm standby* / *switch-back*, `Jenkinsfile`), `campaigns/rollout-release/blue-green/` (`k6` + `run-blue-green.sh` + `8/8` auto-testes), [blue-green-rollout.md](../ODSOFT/rollout-release/blue-green-rollout.md) e [issue-19-resumo.md](resumos/issue-19-resumo.md); 4 cenários em 6 execuções com 0 erros; falta a campanha oficial após `#31`, `#45` e `#47` |
| 9 | **`ISSUE-23` (`#52`)** | `[ODSOFT]` | **Responsável** *(Individual)* | `OD 4.4` Release Gradual (**13,5%**) + **`OD 4.1` (9%)** | `ISSUE-02` (feature alvo), `ISSUE-14` (Gonçalo), `ISSUE-18` ✅ | 🟡 **Medida em Swarm local e no Staging da `#43`** — *feature flags* com estado partilhado, etapas `0% → 100%` e recuo automático com 0 erros em 9004 pedidos (preliminar); repetir como campanha oficial após `#31`, `#45` e `#47` |
| 10 | **`ISSUE-28` (`#57`)** | `[ODSOFT]` | **Responsável** | `OD 3.5` Scaling (6%) | `ISSUE-14` ✅, `ISSUE-25` 🟡 | 🟡 **Ensaiada com 1 repetição** — `infra/scaling/` (`policy.json`, `evaluate-scaling.py`, `scale-service.sh`, `autoscale-loop.sh`, testes), `campaigns/scaling/` (`C-SCALE`), [scaling-scripts.md](../ODSOFT/measurement/scaling-scripts.md) e [issue-28-resumo.md](resumos/issue-28-resumo.md); calibração final e medições oficiais aguardam `#54`, `#31`, `#45` e `#47` |
| 11 | **`ISSUE-29` (`#58`)** | `[ARQSOFT]` | Co-resp. *(Coletiva; coord. Rafael)* | `ARQ 1.1–2.4` + `C1` | `ISSUE-03` a `12`, `25` a `27` | 🔴 **Fase final** — Índice mestre já criado pelo Rafael; fechar as tuas secções (`#38`, `#41`, `#54`) + revisão cruzada + ensaio defesa |
| 12 | **`ISSUE-30` (`#59`)** | `[ODSOFT]` | Co-resp. *(Coletiva; coord. Gonçalo)* | `OD 1.1–4.4` + `C1` | `ISSUE-12` a `28` | 🔴 **Fase final** — Índice mestre já criado pelo Rafael; preencher evidências das tuas issues + ensaio defesa |

---

### 1.2 As 4 Issues `[AMBOS]` de Colegas (Apenas Revisão do Daniel)

Nestas 4 issues **não implementas** — o Lead faz e tu revisas o PR/entregável garantindo que não fica nada por fechar que bloqueie o teu trabalho ou a defesa:

| Issue (GitHub) | Lead (Faz) | Quando revisas | O que tens de verificar na revisão |
|---|---|---|---|
| **`ISSUE-01` (`#30`)** | **Rafael** | **Onda 1 — já** *(entregue direto na `main` a 21/12, sem PR: verificação pós-merge)* | Testar na tua máquina `./infra/dev-up.sh`, `./mvnw clean verify` dos 2 serviços, `PactDockerCompose.yml` e baseline `Projeto_1/`; comentar na `#30` os pontos ainda em aberto da Secção 0 (`postgres` `replicas: 2` no Swarm, Traefik em Swarm por validar, baseline P1 sem evidência). |
| **`ISSUE-02` (`#31`)** | **Gonçalo** | **Onda 1 (Dias 1–2)** | Verificar cenários mensuráveis de **`ASR-AVAIL`** e **`ASR-COMPAT`**, pressupostos (`Y`, SLAs, duração/escopo de falhas), clarificação das 2 ambiguidades (*Student B = Daniel RF2*; *Serviço A vs. B*), **serviço/feature-alvo para Release Gradual (`ISSUE-23`)**, decisão **Swarm local vs. remoto (`ISSUE-16`)** e sincronização de `4.1` nas issues `#48`/`#52`. |
| **`ISSUE-26` (`#55`)** | **Gonçalo** | **Onda 5–6 (Dias 11–13)** | Verificar aderência ao teu protocolo (`ISSUE-18`), uso correto dos teus scripts de scaling (`ISSUE-28`), série temporal completa (`base → >Y → base`) comprovando scale-up, scale-down e libertação de recursos, e coerência das interpretações ARQSOFT e ODSOFT. |
| **`ISSUE-27` (`#56`)** | **Rafael** | **Onda 5–6 (Dias 11–13)** | Verificar aderência ao teu protocolo (`ISSUE-18`), cobertura dos 4 cenários de falha/continuidade (incluindo comportamento de Outbox/degradação em `lms-readers` e `lms-authnusers`), logs/tempos de recuperação e interpretações ARQSOFT e ODSOFT. |

### 1.3 Pontos de Coordenação Pontual em Código (Issues Individuais dos Colegas)

Mesmo sem ser Lead, há **4 integrações diretas em código** onde os colegas precisam de encaixe nos teus serviços:
- [x] **`ISSUE-07` (`#36`, Rafael — RF1):** handler consumidor + compensação em `lms-readers` implementado e validado ponta-a-ponta com `lms-books` (2026-12-26).
- [x] **`ISSUE-10` (`#39`, Gonçalo — `lms-lendings`):** alinhar contratos dos **3 eventos de notificação do P1** (`LendingCreated`, `LendingReturned`, `LendingOverdue`) + `LendingRenewed` (cópia local CQRS) e o **bloqueio `PENDING_CLOSURE`** de leitor durante a Saga RF2.
- [ ] **`ISSUE-11` (`#40`, Gonçalo — RF3):** consumidor + compensação em `lms-readers` já implementados (suporta múltiplos bloqueios por `sagaId`) e ensaiados com o `lms-lendings` real; a perda fecha também o empréstimo na cópia `reader_lendings`. Os diagramas do Gonçalo (`VP_N1..N3_ReportLostCopy` e estados) já estão no `main`.
- [x] **`ISSUE-13` (`#42`, Rafael — Pipelines Jenkins):** plugins QA/Actuator/SpotBugs/PITest e etapa `Contracts` (`publish`/`verify` + `canIDeploy`/`recordDeployment`) já integrados pelo Rafael nos 3 serviços ✅; assim que adicionares os testes Pact (`*CDCDefinitionTest` / `*FromPactBrokerCDCIT`) a `lms-readers` e `lms-authnusers`, o pipeline passa a publicá-los e verificá-los automaticamente.

---

## 2. Plano Passo a Passo (por Ondas de Execução)

> **Gestão do risco de calendário (20 dez → 3 jan inclui Natal e Ano Novo):** como `ISSUE-01` (Rafael) e `ISSUE-02` (Gonçalo) são executadas pelos respetivos Leads, na **Onda 1** não ficas à espera — arrancas já o trabalho autónomo de `ISSUE-04`, `ISSUE-18` e o novo serviço `lms-readers` (`ISSUE-08`) sem gerar conflitos de merge, e fechas a revisão de `01` e `02` assim que abrirem PR. Convém combinar entregas alvo: **`ISSUE-01` e `ISSUE-02` até ao Dia 2**, e **entrega mínima da `ISSUE-14` (Gonçalo)** até ao **Dia 4–5**.  
> **Atualização `2026-12-21` (Dia 2):** a `ISSUE-01` chegou à `main` no prazo (commits diretos, sem PR). Isto **antecipa para já** a parte da Onda 2 que só dependia dela: `lms-authnusers` no Passo 5, Pact Broker no Passo 7 e smoke tests locais no Passo 8. A baseline P1 (Passo 6) continua à espera do protocolo da `ISSUE-18`. Combinar com o Rafael que as próximas `[AMBOS]` (`ISSUE-27`) passam por PR, para cumprir a regra "o Lead faz, os outros revisam".

### Onda 1 — O que podes fazer **HOJE / JÁ** (sem esperar pelos Leads) + Revisões `01` e `02` (Dias 1–2)

> **Primeira ação de 5 minutos antes de começar:** ~~enviar ao Rafael a lista dos bugs de infra/Dockerfiles~~ *(✅ a `ISSUE-01` já os corrigiu — falta apenas comentar na `#30` os pontos "ainda em aberto" da Secção 0)*, e enviar ao Gonçalo os pontos críticos para incluir na `ISSUE-02` (serviço/feature-alvo para `ISSUE-23`, decisão local vs. remoto `ISSUE-16`, e valores de `ASR-AVAIL`/`ASR-COMPAT`).

#### Passo 1: Avançar `ISSUE-04` (`#33`) — ADD Iteração 2 `[ARQSOFT]` — 🟢 ~98% feita (falta só sincronizar `#31`)
- **Alvo:** Nível 5 (18–20) em `ARQSOFT 1.1, 1.2, 1.3`.
- [x] Analisar propagação de falhas no monólito P1 vs. microserviços e justificar o âmbito de `lms-readers` + `lms-authnusers` (preservando Notificações P1).
- [x] Redigir **technical memos** no formato das aulas (`TM-04`, `TM-05`, `TM-06`) para `ASR-AVAIL` e `ASR-COMPAT`, incluindo os cenários transitados da Iteração 1 (disponibilidade do Traefik e MongoDB + compatibilidade dos eventos de catálogo).
- [x] Em `ASR-COMPAT`, justificar compatibilidade REST P1 (`reader_lendings` CQRS + novos endpoints `202 Accepted` para Sagas).
- [x] Documentar e justificar rigorosamente **Database-per-Service**, **Transactional Outbox** e **Domain Events** ([domain-events-catalog.md](../ARQSOFT/system-to-be/domain-events-catalog.md)).
- [x] Produzir vistas **Nível 3 (`VA_N3`, `VI_N3`, `VA_to_VI_N3`)** de `lms-readers` e `lms-authnusers` e fluxo de eventos (**`VA_N2_EventFlow`** com `Publish API`/`Notify API`) na notação UML das aulas (`drawio/` + PNG).
- **O que falta para 100%:** substituir `[PROVISÓRIO #31]` após `ISSUE-02` e confirmar nomes finais de eventos com Gonçalo (`ISSUE-05`).

#### Passo 2: Redigir Protocolo de Medição na `ISSUE-18` (`#47`) `[AMBOS]` *(Lead: Daniel — colegas revisam)* — 🟡 ~85% feita (aguarda `#31`, `#45` e a revisão dos colegas)
- **Regra obrigatória de C1:** o protocolo tem de ficar **versionado, revisto e datado ANTES de executar qualquer campanha!**
- [x] Redigir [measurement-protocol.md](../ODSOFT/measurement/measurement-protocol.md) (já adotado pela Iteração 1 com `Y = 40 req/s`, pico `60 req/s`, 90% leituras) e [experimental-evaluation-design.md](../ARQSOFT/evaluation/experimental-evaluation-design.md).
- [x] Criar scripts partilhados de recolha e sumarização em `Projeto_2/campaigns/common/` (`collect-meta.sh`, `collect-metrics.sh`, `k6-helpers.js`, `mark-event.sh`, `summarize-run.py`).
- [ ] *(Logo após `ISSUE-02` do Gonçalo)* Confirmar limiares finais e ambiente/hardware (`Swarm local` vs. remoto `#45`) e fechar revisão com Rafael e Gonçalo.
- [x] Validar os coletores contra o stack oficial da `ISSUE-14` (`2026-12-29`, `lms-staging` com 2 réplicas).

#### Passo 3: Arrancar `lms-readers` na `ISSUE-08` (`#37`) `[ARQSOFT]` — ✅ Feito
- **Alvo:** Nível 5 em `ARQSOFT 2.1, 2.2`.
- [x] Criar `Projeto_2/services/lms-readers/` (Java 21, Spring Boot 3.2.5, PostgreSQL `readers_1`, `Dockerfile`, wrapper Maven, `infra/lms-readers/`, `dev-up.sh`, `01-create-databases.sql`).
- [x] Portar notificações configuráveis do P1 (`email`, `sms`, `webhook`) com `LendingNotificationEventConsumer` + replicação local de `email`/`fullName` e projeção CQRS `reader_lendings` (`TM-05`).
- [x] Implementar domínios de suporte a RF1 (já validado ponta-a-ponta com `lms-books`), RF2 (`PENDING_CLOSURE`/`CLOSED`) e RF3 (`lendingBlocks` por `sagaId`), mais criação/alteração de conta (`TM-06`).
- [x] Implementar **Transactional Outbox** (`SKIP LOCKED`), **consumidores idempotentes**, **UUIDs no backend**, **Actuator** e `Jenkinsfile` / SpotBugs / PITest (83%, 97% *test strength*, 0 SpotBugs).

#### Passo 4: Revisões Obrigatórias da Onda 1 (`ISSUE-01` e `ISSUE-02`) — 👀 Revisão do Daniel
- [ ] **Verificar `ISSUE-01` (`#30`, Lead: Rafael) — já na `main` (`f795abf`, `a9c7726`), sem PR, por isso é verificação pós-merge:**
  - [x] Confirmar no código a correção de `build.context`, `lms-books/Dockerfile`, `DockerfileWithPackaging`, `traefik.yml` (incluindo `- mode: host`), imagens sem `:latest`/`openjdk:21-jdk-slim` e volume Postgres coerente *(verificado a 21/12)*.
  - [ ] Na tua máquina (Git Bash + Docker Desktop + `JAVA_HOME` no JDK 21), a partir de `Projeto_2/`: `./infra/dev-up.sh` e confirmar os 3 contentores a responder (`8084`, `8087`, `8088`) + RabbitMQ em `http://localhost:15672`.
  - [ ] `./mvnw clean verify` em `services/lms-books` e `services/lms-authnusers`.
  - [ ] Subir `infra/PactDockerCompose.yml` e abrir o Pact Broker em `http://localhost:9292`.
  - [ ] Arrancar a baseline `Projeto_1/` (está marcada como feita no [planeamento.md](planeamento.md), mas sem commits que o evidenciem).
  - [ ] Comentar na `#30` os pontos ainda em aberto (Secção 0): `postgres` `replicas: 2` no Swarm e Traefik em Swarm por validar — e combinar quem fica com cada um.
- [ ] **Rever `ISSUE-02` (`#31`, Lead: Gonçalo):**
  - [ ] Validar os cenários de qualidade de `ASR-AVAIL` e `ASR-COMPAT` (Estímulo, Fonte, Ambiente, Artefacto, Resposta, Medida de Resposta) e os pressupostos numéricos (`Y`, SLA p95, taxa de erro, falhas controladas).
  - [ ] Confirmar documentação das 2 ambiguidades (*Student B = Daniel RF2*; *Serviço A vs. B*), definição do **serviço/feature-alvo para Release Gradual (`ISSUE-23`)**, definição **Swarm local vs. servidor remoto (`ISSUE-16`)** e atualização de `ODSOFT 4.1` nas issues `#48`/`#52`.
- **Pós-revisão imediata:** fechar os valores finais em `ISSUE-04` e no documento de protocolo da `ISSUE-18` (e enviar `ISSUE-18` para revisão de Rafael e Gonçalo).

---

### Onda 2 — Evolução `lms-authnusers` + Baseline P1 + Fase A de CDC & Smoke (Dias 3–6; `01` ✅ na `main` desde 21/12, `02` pendente)

#### Passo 5: Completar `ISSUE-08` (`#37`) — Evolução de `lms-authnusers` `[ARQSOFT]` — 🟢 Feito
- [x] Evoluir `Projeto_2/services/lms-authnusers/`:
  - [x] `spring-boot-starter-amqp`, `spring-boot-starter-actuator`, `micrometer-registry-prometheus` + plugins QA (JaCoCo, PITest, SpotBugs, `Jenkinsfile`) configurados. *(Dependências Pact entram na `ISSUE-12`.)*
  - [x] Outbox/eventos RabbitMQ, `OwnAccountApi` (`PATCH /api/users/me`), desativação de conta preservando histórico (`disableForSaga`/`reactivateIfDisabledBySaga`) e `UserSagaEventConsumer`.
  - [x] Testes de modelo (`UserModelTest`) + `lombok.config`: **86% PITest, 0 mutantes sobreviventes, 100% *test strength*, 0 SpotBugs**.
  - [x] Actuator ativo e [application-instance2.properties](../../services/lms-authnusers/src/main/resources/application-instance2.properties) migrado para PostgreSQL `users_1` + RabbitMQ.

#### Passo 6: Executar Bloco 1 da `ISSUE-25` (`#54`) — Baseline Monólito P1 `[AMBOS]` *(Lead: Daniel — colegas revisam)*
- **Dependências:** Monólito P1 já contentorizado em [infra/lms-monolith/docker-compose.yml](../../infra/lms-monolith/docker-compose.yml) ✅ + protocolo **congelado** (`v1.0-frozen`: `#31` fechada e revisão do Rafael e do Gonçalo). Até lá, só ensaios dos scripts, que não contam como resultados.
- [x] Versionar os scripts de carga k6 (normal e pico `>Y`) em `Projeto_2/campaigns/load/` com datasets reprodutíveis.
- [ ] *(Após congelar o protocolo)* Executar e arquivar (CSV/JSON brutos + resumos) a **baseline do monólito `Projeto_1/`** segundo o protocolo da `ISSUE-18`, retirando esta carga da reta final.

#### Passo 7: Executar Fase A da `ISSUE-12` (`#41`) — Pact Broker + Contratos Inter-Serviço + Gate CI `[AMBOS]` *(Coordenador: Daniel — ✅ Fase A concluída)*
- **Peso crítico:** **60% do Critério 1 de ODSOFT (`1.4`)** + **12,5%–18% de ARQSOFT (`2.3`)**.
- [x] Integrar `publish`, verificação do fornecedor e `can-i-deploy`/`record-deployment` em [service-pipeline.groovy](../../ci/service-pipeline.groovy) e nos 3 `Jenkinsfile`s (feito pelo Rafael em `d9afa3b`, com [create-environments.sh](../../infra/pact/create-environments.sh)).
- [x] Subir o Pact Broker ([PactDockerCompose.yml](../../infra/PactDockerCompose.yml)) + `./infra/pact/create-environments.sh` e validar publicação/verificação ligada ao Git SHA nos 3 serviços.
- [x] Adicionar Pact a `lms-readers` e `lms-authnusers` e cobrir os contratos **entre serviços distintos já existentes**:
  - [x] `lms-books` ↔ `lms-readers` (RF1 verificado bidirecionalmente no Broker: `GenreConsolidationRequested`/`Cancelled` e `GenreConsolidationReadersUpdated`/`Failed`).
  - [x] `lms-readers` → `lms-authnusers` (`UserUpdated`, verificado no Broker) e `lms-authnusers` → `lms-readers` (`ReaderClosureCancelled`, publicado como `[PENDING]` até `#38`), mais *pacts* consumidor de `lms-readers` e `lms-authnusers` contra `lms-lendings`.
- [x] Executar e documentar **2 cenários de incompatibilidade reais** (alteração *breaking* no payload em `lms-readers` e na `routingKey` em `lms-authnusers`) a bloquear a etapa `Contracts`, + análise crítica em [cdc-contracts.md](../ODSOFT/pipelines/cdc-contracts.md) (e `lms-readers` retirado de `PACT_CAN_I_DEPLOY_IGNORE`).

#### Passo 8: Preparar `ISSUE-17` (`#46`) — Smoke Tests e Suite de Validação Pós-Deploy `[ODSOFT]` — 🟡 ~85% feita (suites executadas em Dev e Staging ✅ / ligadas à `#44` ✅ / *builds* no Jenkins do grupo por correr)
- **Nota C1:** ODSOFT corre já sobre os serviços existentes atrás do gateway (`http://localhost:8000`).
- [x] Escrever **smoke tests** automatizados (`ci/validation/smoke_test.py`: `/actuator/health/readiness` e `/actuator/info` multi-réplica, autenticação JWT e operações essenciais via gateway `:8000` — 16/16 PASS em `2517,0 ms` na 1.ª corrida + 4 falhas controladas locais).
- [x] Escrever **suite de validação pós-deploy/pós-exposição** (`ci/validation/post_deploy_validation.py` + helpers `smokeTest`/`postDeployValidation` endurecidos em `ci/service-pipeline.groovy`, reutilizável pelo Rafael em `ISSUE-15` Serviço A e `ISSUE-20` auto-revoke, e por ti em `ISSUE-19` Blue/Green — 30/30 PASS em `2065,6 ms`).
- [ ] *(Após `ISSUE-14` Gonçalo + `ISSUE-15` Rafael)* Integrar no pipeline Jenkins em **Dev e Staging**, gerar evidência de **sucesso e falha induzida a bloquear progressão**, e fechar reutilização em ≥2 fluxos. *(Documentação, âmbito, falsos positivos/negativos e tempos já redigidos em [smoke-and-validation.md](../ODSOFT/pipelines/smoke-and-validation.md) e [issue-17-resumo.md](resumos/issue-17-resumo.md).)*

---

### Onda 3 — Saga RF2 + Fecho de Contratos CDC (`ARQSOFT` + `ODSOFT`) (Dias 6–9)

#### Passo 9: Implementar `ISSUE-09` (`#38`) — RF2 (Student B*): Saga de Encerramento de Leitor `[ARQSOFT]` — ✅ Feito
- **Exigência individual obrigatória** (`ARQSOFT 2.1, 2.2`).
- [x] *(Adiantar antes de `ISSUE-10`)* Desenhar diagramas **UML (`VP_N1..N3_CloseReader` e `VP_CloseReader_States`, `.puml` + `.png`)** cobrindo:
  1. **Caminho feliz:** `lms-readers` gera `sagaId` (UUID), marca leitor `PENDING_CLOSURE`, responde `202 Accepted` e publica `ReaderClosureRequested` (Outbox) → `lms-lendings` verifica ausência de empréstimos ativos, marca projeção local do leitor como `PENDING_CLOSURE` (bloqueando novos empréstimos durante a Saga!) e publica `ReaderLoansVerified` → **`lms-readers` (fechar filiação) e `lms-authnusers` (desativar conta) executam em paralelo (fan-out/fan-in)** → confirmação final.
  2. **Rejeição:** `lms-lendings` deteta empréstimo ativo e publica `ReaderHasActiveLoans` → `lms-readers` reverte `PENDING_CLOSURE` para `ACTIVE`.
  3. **Falha parcial + compensação:** se `lms-authnusers` falhar após fecho em `lms-readers`, evento de cancelamento compensa `lms-readers` e liberta o bloqueio `PENDING_CLOSURE` em `lms-lendings`.
  4. **Timeout:** scheduler periódico no serviço que espera deteta sagas `PENDING` expiradas e dispara compensação (nunca no RabbitMQ).
- [x] *(Adiantar antes de `ISSUE-10`)* Implementar lados de `lms-readers` e `lms-authnusers` cumprindo rigorosamente as **10 regras obrigatórias das Sagas**:
  1. [x] **Coreografia** via RabbitMQ (sem orquestrador central);
  2. [x] Resposta **`202 Accepted`** com `sagaId` (nunca `201`);
  3. [x] Estado **`PENDING`** até confirmação de todos os participantes;
  4. [x] **Passos em paralelo** (fan-out/fan-in) entre `lms-readers` e `lms-authnusers` após validação de `lms-lendings`;
  5. [x] **Compensação semântica só de quem alterou estado**;
  6. [x] **Timeout tratado pelo serviço que espera** (scheduler periódico — nunca no broker);
  7. [x] **Outbox em todos os passos** (com limite de tentativas e escalonamento);
  8. [x] **Consumidores idempotentes** (entrega *at-least-once*);
  9. [x] **IDs gerados no backend (UUID)**, não pela BD (`sagaId` + IDs de domínio em `lms-readers`);
  10. [x] **Sem compensação de compensações** (reenvio via Outbox até sucesso ou escalonamento).
- [x] Integrar verificação + bloqueio temporário com `lms-lendings`, garantir preservação integral do histórico, e executar testes completos em execução real (**sucesso, rejeição, compensação e timeout**). *(Ensaio real pelo gateway a `2026-12-28`: sucesso, rejeição, `UserAccountDisableFailed` e timeout com compensação. Limite: os empréstimos ativos que ficaram no monólito, `#39`.)*

#### Passo 10: Fechar Fase B da `ISSUE-12` (`#41`) — Contratos CDC Completos `[AMBOS]` *(Coordenador: Daniel)* — ✅ concluída
- [x] Adicionar os teus contratos CDC de `lms-readers` e `lms-authnusers` e coordenar os de `lms-books` (Rafael) e `lms-lendings` (Gonçalo), cobrindo **todas as interações reais de eventos**:
  - [x] `lms-books` ↔ `lms-readers` (RF1: consolidação de género)
  - [x] `lms-books` ↔ `lms-lendings` (RF3: exemplar perdido; replicação de livros) — 4+6 interações verificadas num Broker de ensaio
  - [x] `lms-readers` ↔ `lms-lendings` (RF2: verificação/bloqueio de empréstimos; RF3: bloqueio de leitor; **Notificações P1: `LendingCreated`, `LendingReturned`, `LendingOverdue`**) — 8+7 interações verificadas num Broker de ensaio
  - [x] `lms-readers` ↔ `lms-authnusers` (RF2: desativação de conta e compensação — 3+1 interações verificadas no Broker; `can-i-deploy` verde nos 3 serviços)
- [x] Garantir evidência reproduzível (logs CI + Pact Broker) do **cenário de incompatibilidade a bloquear a CI** (obrigatório para Nível 5 em `ODSOFT 1.4` e `ARQSOFT 2.3`) — `lms-readers-ci` #2 bloqueado na etapa `Contracts` ([registo](../ODSOFT/pipelines/cdc-contracts.md#45-verificação-e-bloqueio-na-ci-jenkins-2026-12-30)).
- [x] Redigir análise crítica sobre abrangência, gestão de versões (`can-i-deploy`), evolução de esquemas e limitações dos CDC.

---

### Onda 4 — Estratégias Individuais de Rollout e Release (`ODSOFT`) (Dias 7–11)

> **Atenção ao peso:** `ISSUE-19` (`9%`) + `ISSUE-23` (`13,5%` + `9%` de `4.1`) valem **31,5% da nota global de ODSOFT** (escala 120%) e têm avaliação **estritamente individual**.  
> **Nota importante:** `ISSUE-19` (Deployment) e `ISSUE-23` (Release) são **independentes entre si** — assim que a `ISSUE-14` do Gonçalo estiver pronta, podem correr em paralelo!  
> **Pré-requisito de código (sem dono anterior no planeamento):** implementar/versionar o mecanismo leve de **feature flags / segmentação em runtime** (sem redeploy) no serviço-alvo de ODSOFT (`lms-books` ou `lms-authnusers`), alinhado com o Gonçalo (`ISSUE-21` Dark Launch / Kill Switch). **Atenção a multi-réplica (≥2 instâncias via Traefik):** o estado da flag **não pode ficar apenas em memória local de uma instância** (senão uma atualização via HTTP só afeta 1 réplica!); usar **estado partilhado** (ex.: tabela na BD do serviço, Redis, config dinâmica do Traefik ou broadcast via RabbitMQ fanout para todas as réplicas).

#### Passo 11: Executar `ISSUE-19` (`#48`) — Blue/Green Deployment `[ODSOFT]` — 🟡 ensaiada em Swarm local / campanha oficial após `#31`, `#45`, `#47`
- **Critérios:** `ODSOFT 3.8` (Individual — 9%) + evidência complementar para `ODSOFT 4.1`.
- [x] Construir implementação limpa do Blue/Green para **`lms-authnusers`** em [`infra/rollout/blue-green/`](../../infra/rollout/blue-green/) (mantendo os scripts starter da raiz como referência histórica em [`infra/rollout/README.md`](../../infra/rollout/README.md)): Traefik `v3.6.2` com troca atómica via `active-slot.yml`, PostgreSQL `16.6` único, 2 réplicas por *slot* (`blue`/`green`), *warm standby* e `Jenkinsfile`.
- [x] Acoplar a suite da `ISSUE-17` (`post_deploy_validation.py` + `blue-green-validation.sh`, estendida com `--expected-release` e `GET /api/users/me` em `lms-authnusers`; `21/21` + `8/8` auto-testes OK) na validação *dark* (`X-LMS-Slot`) e pós-troca.
- [ ] Executar transição **Blue → Green sob tráfego contínuo medido** (`campaigns/rollout-release/blue-green/run-blue-green.sh success`, seguindo `ISSUE-18`), recolhendo pedidos, taxa de erro (`0` erros observados) e disponibilidade antes, durante e depois. *(Ensaiado em Swarm local, 2 execuções sem erros; falta a corrida oficial.)*
- [ ] **Induzir falhas controladas** (`dark-validation-failure`, `not-ready`, `post-switch-rollback`) e demonstrar bloqueio *dark* sem impacto e **switch-back imediato** para a cor anterior quente. *(Os 3 cenários foram ensaiados em Swarm local; falta a corrida oficial.)*
- [x] Documentar autoria individual (Daniel), arquitetura, comparação com Canary/Rolling Update, compromissos de capacidade/custo e limites ([blue-green-rollout.md](../ODSOFT/rollout-release/blue-green-rollout.md), [issue-19-resumo.md](resumos/issue-19-resumo.md)). *(A Secção 5.2 tem as execuções preliminares; falta acrescentar as oficiais.)*

#### Passo 12: Executar `ISSUE-23` (`#52`) — Release Gradual + Evidência Principal de `ODSOFT 4.1` `[ODSOFT]` — 🟡 medida em Swarm local e no Staging / campanha oficial após `#31`, `#45`, `#47`
- **Critérios:** `ODSOFT 4.4` (Individual — **13,5%**) + **`ODSOFT 4.1` (9% — Exposição gradual sem interrupção observável)**.
- **Regra da rubrica:** *Release* controla exposição aos utilizadores **separada do deployment** (o código já está implantado; não confundir com Canary Deployment!), e `4.1` exige **etapas progressivas de tráfego ou audiência** com medição contínua durante a transição.
- [x] Implementar a funcionalidade concreta (`enhanced-account-profile` em `GET /api/users/me` de `lms-authnusers`) atrás de **feature flag / segmentação determinística em runtime com estado partilhado entre réplicas (sem redeploy)** por anéis/percentagem de utilizadores (`0% → 10% → 25% → 50% → 100%`).
- [ ] Validar explicitamente **inclusão** e **exclusão** por segmento/anel em cada etapa. *(Verificado com 2 réplicas, em Swarm local e no Staging da `#43`; falta a corrida oficial.)*
- [ ] **Medir tráfego contínuo ao longo de todas as etapas de progressão** (pedidos, erros HTTP = `0`, latência e disponibilidade antes, durante e depois de cada transição, explicitando condições e limites de medição) — fechando **`ODSOFT 4.1` de forma blindada**. *(Medição preliminar: 0 erros em 9004 pedidos; a oficial aguarda `#31`, `#45` e freeze `v1.0-frozen` de `#47`.)*
- [ ] Recolher métricas por etapa (latência, erros, adoção) e aplicar critérios objetivos de progressão ou recuo. *(Recuo automático provado em 3 execuções preliminares; faltam os resultados oficiais.)*
- [x] Documentar autoria individual (Daniel), comparar alternativas (Beta, A/B), analisar riscos de exposição progressiva e limites/enviesamentos das métricas ([gradual-release.md](../ODSOFT/rollout-release/gradual-release.md), [issue-23-resumo.md](resumos/issue-23-resumo.md)).

---

### Onda 5 — Campanhas de Carga (`ISSUE-25` Blocos 2 e 3), Scaling (`ISSUE-28`) e Revisões (`ISSUE-26`, `27`) (Dias 10–12)

#### Passo 13: Fechar `ISSUE-25` (`#54`) — Campanha de Carga Staging + P1 vs. P2 `[AMBOS]` *(Lead: Daniel — colegas revisam)*
- **Critérios:** `ODSOFT 3.4` (9%) + `ARQSOFT 2.4` (12,5%–18%). *(O Bloco 1 — Baseline P1 tem de estar concluído antes: Passo 6.)*
- [ ] **Bloco 2 — Staging ODSOFT (`3.4`)** *(após `ISSUE-14`)*: executar campanha repetível em **Staging (≥2 réplicas)** (alinhando com o Rafael só o comando/hook caso corra dentro do pipeline de Staging), arquivar resultados brutos (CSV/JSON) + gráficos, validar critérios de aceitação e preparar os números base para comparação entre configurações com `ISSUE-28` (`C2 ASR-PERF`).
- [ ] **Bloco 3 — Comparação P1 vs. P2 ARQSOFT (`2.4`)** *(após `ISSUE-06`, `08`, `10`)*: medir microserviços P2 (**1 instância vs. 2+ instâncias**) em condições comparáveis à baseline P1 do Bloco 1.
- [ ] Produzir **interpretação arquitetural** (`ARQSOFT`: gargalos, trade-offs, impacto de CQRS/mensageria) e **interpretação operacional** (`ODSOFT`: variabilidade, repetibilidade, comparação entre configurações, limites) e **submeter para revisão de Rafael e Gonçalo**. *(Nota C1: regressão ou ganho <25% é totalmente admissível para Nível 5 se rigorosamente medido e explicado.)*

#### Passo 14: Executar `ISSUE-28` (`#57`) — Scripts de Escalabilidade `[ODSOFT]` + Revisões de `ISSUE-26` e `ISSUE-27` — 🟡 ensaiada com 1 repetição / campanha oficial após `#31`, `#45`, `#47`
- **Critérios:** `ODSOFT 3.5` (6%). *(Interface e scripts prontos para `ISSUE-26` do Gonçalo!)*
- [ ] Definir regras/limiares objetivos de scale-up e scale-down diretamente ligados aos números medidos em `ISSUE-25`. *(Política provisória em [`infra/scaling/policy.json`](../../infra/scaling/policy.json); calibração final aguarda `#54`.)*
- [x] Criar scripts versionados em `Projeto_2/infra/scaling/` que ajustam réplicas no Docker Swarm (subida e descida), registam contagem antes/depois e validam estado saudável (`evaluate-scaling.py`, `scale-service.sh`, `autoscale-loop.sh`, testes unitários e `campaigns/scaling/run-scaling-campaign.sh`).
- [ ] **Executar nova medição de carga após o scaling** (ex.: 2 réplicas vs. 4 réplicas) para comprovar quantitativamente o efeito (exigência explícita da rubrica `3.5` e comparação de configurações de `C2 ASR-PERF`). *(Ensaiada no Staging com 1 repetição, `2 → 4` réplicas; falta a oficial.)*
- [ ] Analisar limites, efeitos adversos (ex.: saturação da BD/broker), custos e melhorias. *(Base Nível 5 redigida em [scaling-scripts.md](../ODSOFT/measurement/scaling-scripts.md); já com os resultados do ensaio; refinar com os oficiais.)*
- [ ] **Revisões finais de campanhas dos colegas (👀 Revisão do Daniel):**
  - [ ] **Rever `ISSUE-26` (`#55`, Lead: Gonçalo — Elasticidade):** validar aderência ao protocolo `18`, utilização dos scripts `28`, série temporal completa (scale-up, scale-down e libertação de recursos) e interpretações.
  - [ ] **Rever `ISSUE-27` (`#56`, Lead: Rafael — Disponibilidade/Falhas):** validar aderência ao protocolo `18`, cenários de falha parcial/Outbox/rollback (incluindo `lms-readers`/`authnusers`) e interpretações.

---

### Onda 6 — Consolidação Documental e Defesa Oral (Dias 13–14, antes de `2027-01-03`)

#### Passo 15: Fechar `ISSUE-29` (`#58`, ARQSOFT) e `ISSUE-30` (`#59`, ODSOFT) — 🔴 Fase final coletiva
- [ ] **`ISSUE-29` (`Projeto_2/docs/ARQSOFT/`, coord. Rafael):**
  - [ ] Fechar e assinar as tuas secções (`ISSUE-04`, `08`, `09`, `12`, `25`).
  - [ ] Validar rastreabilidade fim-a-fim (**ASR → PO → ADD/Alternativas → C4/UML → Código/8 Padrões → CDC → Resultados → Revisão Crítica ADD**).
  - [ ] Declarar explicitamente **versões, commits e autoria** de artefactos reutilizados de ODSOFT (regra C1).
- [ ] **`ISSUE-30` (`Projeto_2/docs/ODSOFT/`, coord. Gonçalo):**
  - [ ] Entregar a tua parte da tabela-índice dos 19 subcritérios (`1.1`–`4.4`) com links diretos para commits, tags/digests, logs de Jenkins e dados brutos em `Projeto_2/campaigns/`.
  - [ ] Destacar explicitamente a autoria individual em **`3.8` (Blue/Green)**, **`4.4` (Release Gradual)** e a cobertura progressiva de **`4.1`**.

#### Passo 16: Ensaio de Defesa Oral — Proteção contra a Regra do "Zero Obrigatório"
Em ambas as rubricas, **não demonstrar competência individual nos aspetos essenciais de um subcritério resulta em `0` obrigatório nesse subcritério**, independentemente da qualidade do trabalho do colega. Antes da defesa, garantir domínio autónomo sobre tudo o que não implementaste (incluindo as 4 issues `[AMBOS]` que apenas reviste!):
- [ ] **ARQSOFT (colegas):** `ISSUE-01` (baseline/infra) e `ISSUE-02` (cenários/pressupostos PO); `Strangler Fig`, `CQRS` e `Polyglot Persistence` em `lms-books` + `RF1` (Rafael); `Messaging/RabbitMQ`, políticas P1 em `lms-lendings` + `RF3` (Gonçalo); resultados das campanhas de elasticidade (`ISSUE-26`, Gonçalo) e disponibilidade (`ISSUE-27`, Rafael).
- [ ] **ODSOFT (colegas):** pipelines Jenkins (`1.1`–`1.3`, `1.5`), Registry (`2.2`), promoção automática Serviço A (`3.1`), aprovação manual Serviço B (`3.2`) + `Canary`/`Auto-revoke` (`4.2`) do Rafael; IaC Dev/Staging/Prod (`2.1`), Docker Remoto (`3.3`), health checks + rollback automático (`3.7`) + `Dark Launch`/`Kill Switch` (`4.3`) do Gonçalo.

---

## 3. Grafo de Dependências Críticas do Daniel

```mermaid
flowchart LR
    I01["ISSUE-01 #30 ✅ main 21/12\nInfra Base + P1\n(Lead: Rafael · Daniel verifica)"]
    I02["ISSUE-02 #31\nPO + ASR + Feature Alvo\n(Lead: Gonçalo · Daniel revisa)"]

    I04["ISSUE-04 #33\nADD AVAIL/COMPAT\n(Daniel)"]
    I05["ISSUE-05 #34\nRabbitMQ + Saga\n(Gonçalo)"]
    I06["ISSUE-06 #35\nlms-books\n(Rafael)"]
    I08["ISSUE-08 #37\nlms-readers/users\n(Daniel)"]
    I09["ISSUE-09 #38\nRF2 Saga [Indiv.]\n(Daniel)"]
    I10["ISSUE-10 #39\nlms-lendings\n(Gonçalo)"]

    I12A["ISSUE-12 Fase A #41\nPact Broker + Gate CI\n(Coord: Daniel)"]
    I12B["ISSUE-12 Fase B #41\nCDC Todos Serviços\n(Coord: Daniel)"]

    I13["ISSUE-13 #42\nPipelines Jenkins\n(Rafael)"]
    I14["ISSUE-14 #43\nIaC Dev/Stg/Prod\n(Gonçalo)"]
    I17["ISSUE-17 #46\nSmoke + Validação\n(Daniel)"]
    I18["ISSUE-18 #47\nProtocolo + Métricas\n(Lead: Daniel · colegas revisam)"]
    I19["ISSUE-19 #48\nBlue/Green [Indiv.]\n(Daniel)"]
    I23["ISSUE-23 #52\nRelease Gradual + 4.1 [Indiv.]\n(Daniel)"]
    I25A["ISSUE-25 Bloco 1 #54\nBaseline P1\n(Lead: Daniel)"]
    I25B["ISSUE-25 Blocos 2-3 #54\nCarga Stg + P1 vs P2\n(Lead: Daniel · colegas revisam)"]
    I28["ISSUE-28 #57\nScripts Scaling\n(Daniel)"]
    I26["ISSUE-26 #55\nElasticidade\n(Lead: Gonçalo · Daniel revisa)"]
    I27["ISSUE-27 #56\nDisponibilidade\n(Lead: Rafael · Daniel revisa)"]
    I29["ISSUE-29 #58\nDocs ARQSOFT (coord. Rafael)"]
    I30["ISSUE-30 #59\nDocs ODSOFT (coord. Gonçalo)"]

    I02 --> I04 & I05 & I18 & I23
    I01 --> I08 & I10 & I12A & I13 & I14 & I25A
    I04 --> I08
    I05 -.->|topologia| I08
    I10 -.->|eventos notif. P1| I08
    I05 & I08 & I10 --> I09

    I12A <-->|can-i-deploy / CI| I13
    I12A & I06 & I08 & I10 --> I12B

    I13 & I14 --> I17
    I14 --> I18 & I19 & I23 & I25B & I28
    I17 --> I19
    I18 --> I19 & I23 & I25A & I25B & I26 & I27
    I25A --> I25B
    I06 & I08 & I10 -.->|P1 vs P2| I25B
    I25B --> I28
    I28 --> I26

    I04 & I08 & I09 & I12B & I25B & I26 & I27 --> I29
    I12B & I17 & I18 & I19 & I23 & I25B & I28 & I26 & I27 --> I30
```

---

## 4. Resumo Executivo (`2026-12-29` — 5 dias até `2027-01-03`)

1. **Já concluído pelo Daniel (só aguardam fecho de dependências do Gonçalo):**
   - ✅ **`ISSUE-04` (`#33`):** ADD Iteração 2 no formato das aulas (`TM-04..06`, incluindo Traefik/MongoDB e catálogo), catálogo de eventos, vistas UML N3 (`lms-readers` e `lms-authnusers`) e fluxo de eventos (`VA_N2_EventFlow`).
   - ✅ **`ISSUE-08` (`#37`):** `lms-readers` + `lms-authnusers` completos, RF1 validado ponta-a-ponta, CI/SpotBugs verdes, PITest **85%** (`lms-readers`) e **92%** (`lms-authnusers`); os 3 eventos de notificação P1 ensaiados com o `lms-lendings` real.
   - ✅ **`ISSUE-18` (`#47`):** protocolo de medição (`Y = 40 req/s`, pico `60 req/s`), desenho experimental e scripts comuns em `campaigns/common/`.
   - ✅ **`ISSUE-09` (`#38` — RF2 individual, feita):** iniciador em `lms-readers` (`POST /api/readers/{year}/{seq}/closure-requests` → `202 Accepted`, `PENDING_CLOSURE`, *fan-out/fan-in*, rejeição sem cancelamento, falha parcial com compensação, *timeout scheduler*, confirmações tardias, bloqueio `PATCH` em `PENDING_CLOSURE`), 21 testes RF2/domínio (`ReaderClosureSaga` 95.7% PITest), diagramas `VP_N1..N3_CloseReader` + `VP_CloseReader_States` (`.puml` + `.png`) e [rf2-encerramento-leitor.md](../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md) (incluindo decisão **D5** sobre JWT *stateless*).
   - ✅ **`ISSUE-12` (`#41` — CDC / Pact):** a `2026-12-27`, 9 *pacts* publicados no Broker (16 interações verificadas: `books ↔ query`, `books ↔ readers` RF1, **`readers ↔ authnusers` RF2**), **`can-i-deploy --ignore lms-lendings` verde (`exit 0`) nos 3 serviços**, 2 falhas *breaking* comprovadas e análise crítica em [cdc-contracts.md](../ODSOFT/pipelines/cdc-contracts.md). Com o `lms-lendings` e as estatísticas são 15 *pacts* e 51 interações, a que se juntam as 9 do contrato REST `lms-readers` → `lms-authnusers` (60 no total), verificados no Jenkins a `2026-12-30`, com um *build* bloqueado por contrato incompatível; o gate CD está ligado na `#44`.
   - ✅ **`ISSUE-17` Parte A (`#46` — Smoke + Validação, ~85%):** suites Python *stdlib* multi-réplica (`ci/validation/`), helpers `smokeTest`/`postDeployValidation` endurecidos em `ci/service-pipeline.groovy`, 21/21 auto-testes, execução real local contra `dev-up.sh` (29/29 smoke + 50/50 pós-deploy com os 4 serviços + falhas controladas com `exit 1` e 0 segredos), [smoke-and-validation.md](../ODSOFT/pipelines/smoke-and-validation.md) e [issue-17-resumo.md](resumos/issue-17-resumo.md). Executadas também nos ambientes Dev e Staging da `#43` (`2026-12-29`). Reutilizada em 2 fluxos (`#48` Blue/Green e `#49` Canary); já ligada à promoção da `#44`; faltam os *builds* no Jenkins do grupo.
   - ✅ **`ISSUE-23` (`#52` — Release Gradual + `4.1`):** motor `featureflags` partilhado em `lms-authnusers` (PostgreSQL `T_FEATURE_FLAG` + cache TTL `500 ms` + invalidação RabbitMQ *fanout* + hash SHA-256 determinístico + *kill switch* + métricas Prometheus), `GET /api/users/me` (`v1`/`v2`), campanha `campaigns/rollout-release/` (CLI *stdlib*, `k6` malha aberta, `--test-rollback`), [gradual-release.md](../ODSOFT/rollout-release/gradual-release.md) e [issue-23-resumo.md](resumos/issue-23-resumo.md). Medida em Swarm local com 2 réplicas (preliminar); falta a execução oficial após `#31`, `#43`, `#45` e *freeze* de `#47`.
   - 🟡 **`ISSUE-25` (`#54` — Carga Staging + P1 vs. P2):** `campaigns/load/` completo (`monolith-bench.yml`, `load-mix.js`, `measure_propagation_lag.py`, `extract_operations_summary.py`, `run-load.sh`, `run-campaign.sh`, 10/10 testes OK); 3 blocos ensaiados com 1 repetição (`v0.10-pre-freeze`); falta a campanha oficial `v1.0-frozen`.
   - 🟡 **`ISSUE-19` (`#48` — Blue/Green individual):** `infra/rollout/blue-green/` (`lms-authnusers`, Traefik `v3.6.2` atómico, validação *dark* `#46`, *warm standby*, `Jenkinsfile`), campanha `k6` e 8/8 auto-testes OK; 4 cenários ensaiados em Swarm local (6 execuções, 0 erros); falta a campanha oficial `v1.0-frozen`.
   - 🟡 **`ISSUE-28` (`#57` — Scaling por scripts):** `infra/scaling/` (`policy.json`, `evaluate-scaling.py`, `scale-service.sh`, `autoscale-loop.sh`, 17/17 testes OK) e `campaigns/scaling/` (`C-SCALE`) prontos e ensaiados com 1 repetição; calibração final e medição oficial aguardam `#54`, `#31`, `#45` e `#47`.
2. **Próximo passo imediato (na máquina local):**
   - ✅ Ensaios preliminares em Docker Swarm de `#48`, `#54` e `#57` feitos a `2026-12-29`. Jenkins local configurado e provas da `#41` registadas a `2026-12-30`. Falta congelar `#47` (`v1.0-frozen`) assim que `#31` e `#45` fecharem.
3. **Bloqueio crítico a alinhar com o Gonçalo (urgente):**
   - ✅ **`#43` (`ISSUE-14`, IaC Dev/Staging/Prod com ≥2 réplicas):** no `main` desde `2026-12-28`; bloqueava quase todo o ODSOFT da equipa (`#44`, `#45`, `#46`, `#48`, `#49`, `#50`, `#52`, `#54` Staging e `#57` Scaling).
   - **`#31` (`ISSUE-02`) e `#34` (`ISSUE-05`):** a `#31` é necessária para fechar `#33` e congelar a `#47`; as duas para a comparação P1 vs. P2 em `#54`.
   - **Nota:** na `ISSUE-19` (Blue/Green) usar **`traefik:v3.6.2`** e `hostname: localhost` nos *health checks*.
