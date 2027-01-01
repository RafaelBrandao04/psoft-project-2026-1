# ODSOFT — Documentação de Entrega e Operação do Projeto 2

## 1. Enquadramento

### 1.1 Contexto, problema e objetivo ([enunciado](../enunciado/ODSOFT%202026-2027%20Project%202%20for%20Students.pdf))
O LMS passa a ser distribuído, a partir de dois microserviços fornecidos (`lms-books`, `lms-authnusers`). Cada serviço evolui sozinho, no código e no *deployment*, o que traz riscos de interfaces incompatíveis e de *releases* acopladas. A entrega tem de ser verificada em desenvolvimento, *staging* e produção, incluindo atualizações e recuperação de falhas de *health check*. É preciso também evidência de como as mudanças afetam desempenho, disponibilidade e uso de recursos. Não é pedida reengenharia arquitetural.

**Objetivo:** *suportar o deployment e a release independentes de cada aplicação.*

### 1.2 Requisitos
| # | Requisito não funcional |
|---|---|
| NFR1 | +25% de desempenho com procura alta (> `Y` pedidos/período) |
| NFR2 | Uso parcimonioso de *hardware*; os picos são raros |
| NFR3 | Cada aplicação mantém ou melhora a capacidade de *deploy* e *release*, sem *downtime* |
| NFR4 | *Deployment* independente de cada aplicação |
| NFR5 | Ambientes de desenvolvimento, *staging* e produção |
| NFR6 | *Rollback* automático em produção quando a política de *health check* falha |
| NFR7 | Avaliar a continuidade do serviço durante uma atualização e durante falhas parciais controladas |

**Funcionais:**
- Cada serviço corre pelo menos com duas instâncias em produção e duas em *staging*.
- Um dos serviços exige notificação e aprovação manual antes da promoção.

O enunciado chama "A" ao serviço com aprovação; a grelha chama "A" ao automático (3.1) e "B" ao aprovado (3.2). O grupo segue a grelha: `lms-books` é o A (automático) e `lms-authnusers` o B (email + aprovação).

### 1.3 Evidências que ODSOFT entrega ([`C1`](../enunciado/C1%20Objectives%20and%20responsibilities.pdf))
- Pipelines e configuração de infraestrutura versionados.
- Verificação de contratos do consumidor e do fornecedor, integrada na CI/CD.
- O protocolo de medição, definido e justificado **antes** das campanhas.
- As definições das campanhas automatizadas, os resultados brutos, os resumos e a interpretação operacional.

## 2. Mapa da documentação e dos artefactos

```text
Projeto_2/
├── ci/service-pipeline.groovy          Passos partilhados dos pipelines (carregado por cada Jenkinsfile)
├── ci/validation/                      Smoke tests e suite de validação pós-deploy (Python 3 stdlib, #46)
├── services/<serviço>/Jenkinsfile      Pipeline de CI por serviço (lms-books, lms-authnusers, lms-readers, lms-lendings)
├── services/<serviço>/pom.xml          Testes, cobertura, mutação e análise estática (limiares como propriedades)
├── infra/                              Compose/Swarm, Traefik, scripts de rollout, init das BD, dev-up.sh
├── infra/promotion/                    Promoção entre ambientes: lms-books automático, lms-authnusers com aprovação
├── infra/rollout/blue-green/           Blue/Green do lms-authnusers: stack Swarm, blue-green.sh, validação #46, job Jenkins
├── infra/rollout/canary/               Canary do lms-books: stack Swarm, canary.sh, validação, job Jenkins
├── infra/release/beta/                 Release beta do lms-books: audiências, critérios, beta.sh, job Jenkins
├── infra/release/dark-launch/          Kill switch do lms-lendings: estado, corte imediato e histórico (#50)
├── infra/release/ab-testing/           A/B do lms-lendings: iniciar, decidir, parar e estatística (#53)
├── infra/scaling/                      Escalabilidade em Swarm: policy.json, evaluate-scaling.py, scale-service.sh, autoscale-loop.sh (#57)
├── campaigns/                          Scripts comuns de recolha e sumarização; tráfego e resultados das campanhas
└── docs/ODSOFT/
    ├── odsoft-documentation.md         ÍNDICE MESTRE (este documento)
    ├── evidence-and-interpretation.md  Evidências por critério (1.1 a 4.4), interpretação operacional global e contributo individual (#59)
    ├── system-fixes/system-fixes.md    Correções aos serviços fornecidos e ao ambiente para a base funcionar
    ├── pipelines/ci-pipelines.md       Critério 1 (1.1, 1.2, 1.3, 1.5) e 2.2: CI, gates, falhas controladas, registo
    ├── pipelines/cdc-contracts.md      Critério 1.4 (e ARQSOFT 2.3): CDC / Pact Broker, falhas breaking, can-i-deploy e análise crítica
    ├── rollout-release/blue-green-rollout.md  3.8 (blue/green, Daniel) e apoio 4.1: troca atómica, validação dark #46, switch-back
    ├── rollout-release/canary-rollout.md   3.8 (canary, Rafael) e 4.2: rollout, revogação automática, resultados
    ├── rollout-release/rolling-update.md   3.8 (rolling, Gonçalo): atualização faseada, drain e rollback
    ├── rollout-release/dark-launch-kill-switch.md  4.3 (Gonçalo): elegibilidade em sombra, preview restrita e kill switch
    ├── rollout-release/beta-release.md     4.4 (beta, Rafael): audiências, inclusão/exclusão, critérios de progressão
    ├── rollout-release/ab-testing.md       4.4 (A/B, Gonçalo): variantes, atribuição, regras de decisão e enviesamentos
    ├── rollout-release/gradual-release.md  4.1 e 4.4 (gradual, Daniel): release gradual por feature flags partilhadas
    ├── pipelines/promotion.md          3.1 e 3.2 (Rafael): promoção Dev → Staging → Produção, notificação e aprovação
    ├── pipelines/smoke-and-validation.md  Critério 3.6 (base de 3.1, 3.8 e 4.2): smoke tests e validação pós-deploy
    ├── provisioning/environments.md      Critério 2.1 (Gonçalo): Dev, Staging e Produção em Swarm, segredos (#43)
    ├── provisioning/remote-and-rollback.md  Critérios 3.3 e 3.7 (Gonçalo): servidor remoto, health checks e rollback (#45)
    ├── measurement/measurement-protocol.md   Protocolo de medição repetível (C1)
    ├── measurement/evaluation-scenarios.md   Cenários de avaliação operacional e pressupostos (#31, Gonçalo)
    ├── measurement/load-testing-staging.md   Critério 3.4 (Daniel): testes de carga em Staging (3 repetições oficiais, critério nominal cumprido)
    ├── measurement/scaling-scripts.md        Critério 3.5 (Daniel): política declarativa, scripts Swarm e campanha C-SCALE (ensaiada com 1 repetição)
    ├── measurement/elasticity-campaign.md    NFR2 (Gonçalo): procura variável, tempos de reação, histerese e recursos libertados (#55)
    └── measurement/availability-campaign.md  NFR6 e NFR7 (Rafael): atualização, falhas parciais, rollback, resultados e análise
```

As estratégias de rollout e *release* (critérios 3.8 e 4) ficam em `rollout-release/`.

## 3. Síntese por critério da grelha

Os ficheiros, *commits*, *builds* e dados brutos de cada critério estão na [tabela de evidências](evidence-and-interpretation.md#1-tabela-de-evidências).

| Critério (peso global) | Subcritério | Responsável (issue) | Documento | Estado |
|---|---|---|---|---|
| **1. Integração contínua** (10%) | 1.1 Análise estática | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 Falha controlada: `lms-books-ci` #15 |
| | 1.2 Testes unitários | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 Falha controlada: `lms-books-ci` #13 |
| | 1.3 Testes de mutação | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 Falha controlada: `lms-books-ci` #14 |
| | 1.4 CDC e verificação do fornecedor | Todos (`#41`, coord. Daniel); integração no pipeline: Rafael | [cdc-contracts](pipelines/cdc-contracts.md), [ci-pipelines](pipelines/ci-pipelines.md#contratos-pact-broker) | 🟢 15 *pacts* (60 interações, 9 delas [REST](pipelines/cdc-contracts.md#32-contrato-rest-entre-lms-readers-e-lms-authnusers)) entre os 4 serviços verificados no Jenkins + 2 falhas *breaking*, uma a bloquear um *build* na etapa `Contracts` + análise crítica; o *gate* `can-i-deploy` segue na `#44` |
| | 1.5 Imagem versionada | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 |
| **2. Aprovisionamento** (20%) | 2.1 Ambiente como código | Gonçalo (`#43`) | [environments](provisioning/environments.md) | 🟢 Três ambientes em Swarm, criados à mão e pelo Jenkins (`lms-environments` #2), com os segredos [verificados](provisioning/environments.md#3-segredos); falta o servidor remoto (`#45`) |
| | 2.2 Registo de contentores | Rafael (`#42`) | [ci-pipelines](pipelines/ci-pipelines.md) | 🟢 |
| **3. Rollout / deployment** (45%) | 3.1 Serviço A automático em produção | Rafael (`#44`) | [promotion](pipelines/promotion.md) | 🟢 `lms-books-cd` #1 e #3 (este disparado por um push do Gonçalo): do CI a produção sem intervenção manual, com 19/19 verificações; falha induzida em *Staging* bloqueada e versão anterior reposta no #5; falha em produção ensaiada num Jenkins temporário |
| | 3.2 Serviço B com notificação e aprovação | Rafael (`#44`) | [promotion](pipelines/promotion.md#3-aprovação-do-serviço-b) | 🟢 `lms-authnusers-cd` #1 e #4: email com o link de *Staging*, aprovação manual e 13/13 verificações em produção; rejeição no #2 e expiração no #3; tentativas indevidas ensaiadas num Jenkins temporário |
| | 3.3 Servidor Docker remoto | Gonçalo (`#45`) | [remote-and-rollback](provisioning/remote-and-rollback.md) | 🟡 Scripts prontos e ensaiados num servidor simulado; falta o servidor real |
| | 3.4 Carga em *staging* | Daniel (`#54`) | [load-testing-staging](measurement/load-testing-staging.md), [measurement-protocol](measurement/measurement-protocol.md) | 🟢 3 repetições no Staging com a `v1.0-frozen`: `p95` de 108 ms a 20 pedidos/s (limite: 300 ms) e de 117 ms a 60, com 0 erros; satura entre 140 e 180 pedidos/s, por causa do *login* |
| | 3.5 Escala por scripts | Daniel (`#57`) | [scaling-scripts](measurement/scaling-scripts.md) | 🟡 Scripts prontos (`infra/scaling/` e `campaigns/scaling/`) e `C-SCALE` ensaiada no Staging com 1 repetição; os [números para a calibração](measurement/load-testing-staging.md#4-ligação-direta-à-issue-28-57--escalabilidade-por-scripts-odsoft-35) já existem; campanha oficial por correr |
| | 3.6 *Smoke tests* em dev e *staging* | Daniel (`#46`) | [smoke-and-validation](pipelines/smoke-and-validation.md) | 🟡 Suites e *helpers* Groovy prontos, executados nos ambientes Dev e Staging da `#43`, em todas as réplicas, com falhas controladas a bloquear, reutilizados em `#48` (Blue/Green) e `#49` (Canary) e ligados à [promoção](pipelines/promotion.md) da `#44` (`lms-books-cd` #1: 9/9 e 13/13; `lms-authnusers-cd` #1: 6/6 e 8/8); no `lms-books-cd` #2, um teste falhado em *Staging* bloqueou a produção |
| | 3.7 *Health checks* e *rollback* em produção | Gonçalo (`#45`) | [remote-and-rollback](provisioning/remote-and-rollback.md) | 🟢 Política medida com falhas induzidas |
| | 3.8 Rollout por estudante | Daniel *blue/green* (`#48`), Rafael *canary* (`#49`), Gonçalo *rolling* (`#50`) | [blue-green-rollout](rollout-release/blue-green-rollout.md) (Daniel), [canary-rollout](rollout-release/canary-rollout.md) (Rafael), [rolling-update](rollout-release/rolling-update.md) (Gonçalo) | 🟡 Canary com campanha oficial em Swarm local (9 execuções: 3 promovidas sem falhas, 3 revogadas a 10 % e 3 abortadas sem exposição); *blue/green* ensaiado em Swarm local nos 4 cenários (6 execuções, 0 erros em 8320 pedidos), falta repetir com `v1.0-frozen`; *rolling* com campanha oficial no *staging* local (6 trocas com 2 erros em 31 210 pedidos e 3 falhas controladas revertidas), falta no servidor real (`#45`) |
| **4. Exposição / release** (45%) | 4.1 Exposição gradual sem interrupção | Daniel (`#52`) | [gradual-release](rollout-release/gradual-release.md) | 🟡 Medida com 2 réplicas, em Swarm local e no Staging: 0 erros em 9004 pedidos, de `0%` a `100%` e no recuo; medições preliminares, campanha oficial por correr |
| | 4.2 Revogação automática | Rafael (`#49`) | [canary-rollout](rollout-release/canary-rollout.md) | 🟢 Falha induzida revogada automaticamente nas 3 execuções oficiais (detetada em 1 s, recuperada em 9,4 a 11,2 s) e no Jenkins (`lms-books-canary` #3, `UNSTABLE`); falta nos ambientes da `#43` |
| | 4.3 *Dark launch* e *kill switch* | Gonçalo (`#50`) | [dark-launch-kill-switch](rollout-release/dark-launch-kill-switch.md) | 🟢 Campanha oficial no *staging* local: 3 execuções, corte confirmado em menos de 0,4 s, sem *deployment*; falta no servidor real (`#45`) |
| | 4.4 *Release* por estudante | Daniel gradual (`#52`), Rafael beta (`#51`), Gonçalo A/B (`#53`) | [gradual-release](rollout-release/gradual-release.md) (Daniel), [beta-release](rollout-release/beta-release.md) (Rafael), [ab-testing](rollout-release/ab-testing.md) (Gonçalo) | 🟡 Beta com campanha oficial em Swarm local (9 execuções, 0 desvios de audiência) e no Jenkins (`lms-books-beta` #4 e #5), com inclusão e exclusão verificadas e progressão, retenção e redução automáticas. Gradual medida em Swarm local e no Staging, com inclusão, exclusão e recuo automático verificados; faltam as medições oficiais. A/B com campanha oficial no *staging* local: três A/A e três A/B com leitores sintéticos, atribuição verificada; falta no servidor real (`#45`) |

Transversais: [cenários de avaliação](measurement/evaluation-scenarios.md) (`#31`, 🟡 pressupostos do grupo, sem resposta do PO), protocolo de medição (`#47`, 🟢 `v1.0-frozen`) e estabilização da base (`#30`, 🟢, [system-fixes](system-fixes/system-fixes.md)).

**Continuidade do P1:** os pipelines partem da [estratégia de testes](../../../Projeto_1/docs/ODSOFT/testing-strategy/testing-strategy.md) e dos [*quality gates*](../../../Projeto_1/docs/ODSOFT/pipeline/ci-testing-coverage-and-quality-gates.md) do P1, e respondem às melhorias propostas na [avaliação do processo](../../../Projeto_1/docs/ODSOFT/process-evaluation/process-evaluation-and-improvement.md).

## 4. Rastreabilidade dos requisitos

| Requisito | Mecanismo | Evidência | Estado |
|---|---|---|---|
| NFR4 deployment independente | Um pipeline por serviço, filtrado pela pasta, com imagem própria no GHCR; `can-i-deploy` como *gate* | [ci-pipelines](pipelines/ci-pipelines.md); contratos (`#41`) | 🟡 |
| NFR5 dev / *staging* / prod | Um *stack* Swarm por ambiente, da mesma definição | [environments](provisioning/environments.md) | 🟢 |
| NFR6 *rollback* automático | *Health checks* + política de *rollback* do Swarm | [remote-and-rollback](provisioning/remote-and-rollback.md), [availability-campaign](measurement/availability-campaign.md#32-atualização-e-rollback) | 🟢 Medido em Swarm local com falhas induzidas: na campanha oficial, no pior *rollback* falharam 27 pedidos em 2022 ([rolling-update](rollout-release/rolling-update.md#2-resultados)). As falhas que o *health check* não vê ficam para a validação pós-deploy (`#46`); falta no servidor real (`#45`) |
| NFR3 sem *downtime* | Estratégias de rollout (3.8) e exposição gradual (4.1) | `#48`–`#52`; [canary-rollout](rollout-release/canary-rollout.md#3-resultados), [blue-green-rollout](rollout-release/blue-green-rollout.md), [gradual-release](rollout-release/gradual-release.md) | 🟡 Canary: 0 erros em 7440 pedidos nas 3 promoções oficiais; Release Gradual: 0 erros em 9004 pedidos; Blue/Green: 0 erros em 8320 pedidos nas 6 execuções; [Rolling](rollout-release/rolling-update.md#2-resultados): 2 erros em 31 210 pedidos, em 6 trocas oficiais |
| NFR1 desempenho | Campanhas de carga em *staging* + escala por scripts | [load-testing-staging](measurement/load-testing-staging.md) (`#54`), `#57`, [protocolo](measurement/measurement-protocol.md) | 🟡 Carga medida e critério nominal cumprido; falta a escala oficial (`#57`) |
| NFR2 *hardware* | Campanha de elasticidade (subida e descida da procura) | [elasticity-campaign](measurement/elasticity-campaign.md) (`#55`) | 🟡 Campanha oficial com 3 repetições: ciclo automático sem oscilação e memória libertada; tempos acima dos objetivos. A repetir no servidor da `#45` |
| NFR7 continuidade | Campanha de falha, atualização e recuperação | [availability-campaign](measurement/availability-campaign.md) (`#56`), [protocolo](measurement/measurement-protocol.md) | 🟢 Campanha oficial: 15 cenários com 2 repetições em Swarm local, sem nenhuma escrita confirmada perdida; 0 falhas em 11 716 pedidos durante duas atualizações. Falta o servidor da `#45` |
| FR ≥2 instâncias | 2 réplicas de cada serviço em *staging* e produção | [environments](provisioning/environments.md#6-resultados) | 🟢 |
| FR aprovação | Email a quem disparou o pipeline, com link para *staging*, e `input` com prazo; a produção só aceita o *digest* aprovado | [promotion](pipelines/promotion.md) | 🟢 |

## 5. Pendentes imediatos

- **2.1:** ligar os ambientes ao servidor remoto (`#45`) e às campanhas.
- **3.8 (Blue/Green — `#48`):** *stack*, `blue-green.sh`, adaptador `#46`, campanha `k6` e `Jenkinsfile` prontos e 4 cenários ensaiados em Swarm local; repetir como campanha oficial (`v1.0-frozen`), com duas versões diferentes do serviço, e registar um *build* no Jenkins.
- **3.5 (Escalabilidade por scripts — `#57`):** `infra/scaling/` (`policy.json`, `evaluate-scaling.py`, `scale-service.sh`, `autoscale-loop.sh`) e `campaigns/scaling/run-scaling-campaign.sh` prontos e ensaiados com 1 repetição; calibrar os limiares com os números oficiais da `#54`, já disponíveis, e correr `C-SCALE` (`n = 3`, `v1.0-frozen`).
- **4.1 / 4.4 (Release Gradual — `#52`):** motor `featureflags` partilhado em `lms-authnusers` pronto e campanha `campaigns/rollout-release/gradual/` já medida em Swarm local e no Staging; repetir como campanha oficial `n ≥ 2` (incluindo `--test-rollback`), com a `v1.0-frozen`.
