# Evidências, interpretação operacional e contributos

**Coordenação:** Gonçalo Neto · **Issue:** [`#59`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/59) (`ISSUE-30`) · **Critérios:** ODSOFT `1.1` a `4.4` e [`C1`](../enunciado/C1%20Objectives%20and%20responsibilities.pdf) · **Situação em:** 31/12/2026

**Em resumo:** todos os 19 subcritérios têm código e execuções. As decisões automáticas e os tempos de recuperação repetem-se; as latências só se repetem longe da saturação. As campanhas de carga, elasticidade, *rolling update*, *dark launch* e A/B são oficiais; as outras ainda são preliminares. Faltam também o servidor remoto real e os logs do Jenkins do grupo.

## 1. Tabela de evidências

O estado de cada critério está no [índice](odsoft-documentation.md#3-síntese-por-critério-da-grelha). Aqui está onde o confirmar.

| | Critério e documento | Código | Execuções e dados | *Commits* principais | Falta juntar |
|---|---|---|---|---|---|
| 1.1 | [Análise estática](pipelines/ci-pipelines.md) | [`pom.xml`](../../services/lms-books/pom.xml), [exclusões](../../services/lms-books/spotbugs-exclude.xml) | `lms-books-ci` #12 passa; #15 falha com 10 ocorrências. [Análise](pipelines/ci-pipelines.md#análise-spotbugs-abaixo-de-medium) | [`e78eb11`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/e78eb11) [`7db1d6c`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/7db1d6c) [`823707e`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/823707e) | Log e relatório |
| 1.2 | [Testes unitários](pipelines/ci-pipelines.md) | [`CiControlledFailureTest`](../../services/lms-books/src/test/java/pt/psoft/g1/psoftg1/CiControlledFailureTest.java) | `lms-books-ci` #12 passa; #13 falha com 1 de 198. [Casos](pipelines/ci-pipelines.md#casos-de-falha-controlada) | [`7db1d6c`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/7db1d6c) [`823707e`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/823707e) [`a140d1a`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/a140d1a) [`ef34ced`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/ef34ced) | Log e relatório |
| 1.3 | [Testes de mutação](pipelines/ci-pipelines.md) | PIT no [`pom.xml`](../../services/lms-books/pom.xml) | `lms-books-ci` #14 falha: 76 % para um limiar de 90 %. [Sobreviventes](pipelines/ci-pipelines.md#análise-mutantes-sobreviventes) | [`7db1d6c`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/7db1d6c) [`ef34ced`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/ef34ced) [`eb33ee4`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/eb33ee4) | Log e relatório |
| 1.4 | [Contratos (CDC)](pipelines/cdc-contracts.md) | Etapa `Contracts` do [`service-pipeline.groovy`](../../ci/service-pipeline.groovy) | Logs: [passa](pipelines/evidence/contracts-ci-passing.txt), [REST](pipelines/evidence/contracts-ci-rest.txt), [bloqueia](pipelines/evidence/contracts-ci-breaking.txt) | [`9dad2b3`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/9dad2b3) [`c95c8b3`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/c95c8b3) [`d11c1d9`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/d11c1d9) [`5a4deb8`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/5a4deb8) | — |
| 1.5 | [Imagem versionada](pipelines/ci-pipelines.md) | [`Dockerfile`](../../services/lms-books/Dockerfile), [`service-pipeline.groovy`](../../ci/service-pipeline.groovy) | `lms-books-ci` #12: `sha256:93788c34ee9c…`; a imagem leva o *commit* na etiqueta | [`687d44e`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/687d44e) [`6c76518`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/6c76518) [`21953b7`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/21953b7) | `image.properties` do *build* |
| 2.1 | [Ambiente como código](provisioning/environments.md) | [`stack.yml`](../../infra/environments/stack.yml), [`environment.sh`](../../infra/environments/environment.sh) | [*Staging*](provisioning/evidence/staging-complete.txt), [produção](provisioning/evidence/production-complete.txt), [segredos](provisioning/evidence/secrets-staging.txt); `lms-environments` #2 | [`21953b7`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/21953b7) [`c9cf746`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/c9cf746) [`b069ab4`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/b069ab4) [`f2bbe1e`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/f2bbe1e) | Log do `lms-environments` #2 |
| 2.2 | [Registo de imagens](pipelines/ci-pipelines.md) | Etapa `Publish Image` do [`service-pipeline.groovy`](../../ci/service-pipeline.groovy) | GHCR: `lms-books-ci` #8, #11, #12 e #18, `lms-authnusers-ci` #12. [Falha de credenciais](pipelines/ci-pipelines.md#casos-de-falha-controlada) | [`687d44e`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/687d44e) [`16fae28`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/16fae28) | Log do *push* e do *pull* |
| 3.1 | [Serviço A automático](pipelines/promotion.md) | [`lms-books.Jenkinsfile`](../../infra/promotion/lms-books.Jenkinsfile) | `lms-books-cd` #1: `784f355` → `37c7cdf`, 19/19; #3, disparado por um push: `37c7cdf` → `fe3eee9`, 19/19; #5: falha em *staging* bloqueada e reposta. [Outras falhas ensaiadas](pipelines/evidence/promotion-rehearsal.md) | [`c8e3fb0`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/c8e3fb0) [`f2bbe1e`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/f2bbe1e) | `promotion.md` do `lms-books-cd` #1 |
| 3.2 | [Serviço B com aprovação](pipelines/promotion.md) | [`lms-authnusers.Jenkinsfile`](../../infra/promotion/lms-authnusers.Jenkinsfile) | `lms-authnusers-cd` #1: `784f355` → `a5cb82f`, 13/13; #2 rejeitado; #3 expirado; #4 aprovado: `a5cb82f` → `fe3eee9`, 13/13. [Tentativas indevidas](pipelines/evidence/promotion-rehearsal.md) | [`c8e3fb0`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/c8e3fb0) [`f2bbe1e`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/f2bbe1e) | `promotion.md` do `lms-authnusers-cd` #1 e o email |
| 3.3 | [Servidor remoto](provisioning/remote-and-rollback.md) | [`remote.sh`](../../infra/environments/remote.sh), [`server-setup.sh`](../../infra/environments/server-setup.sh) | [Produção num servidor simulado](provisioning/evidence/remote-production.txt) | [`9726de6`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/9726de6) [`c9cf746`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/c9cf746) | **Servidor real** (`#45`) |
| 3.4 | [Carga em *staging*](measurement/load-testing-staging.md) | [`run-load.sh`](../../campaigns/load/run-load.sh), [`load-mix.js`](../../campaigns/load/load-mix.js) | [Nominal](../../campaigns/load/results/staging-nominal-summary.md) e [pico](../../campaigns/load/results/staging-peak-summary.md), 3 repetições oficiais; [saturação](../../campaigns/load/results/20261231-003400_staging-staircase_r1/stages-summary.md) | [`58345a3`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/58345a3) [`dfad267`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/dfad267) [`4cda0cc`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/4cda0cc) | — |
| 3.5 | [Escala por scripts](measurement/scaling-scripts.md) | [`policy.json`](../../infra/scaling/policy.json), [`scale-service.sh`](../../infra/scaling/scale-service.sh) | [Decisão](../../campaigns/scaling/results/20261229-220140_c-scale_staging/scaling-decision.md), [antes e depois](../../campaigns/scaling/results/20261229-220140_c-scale_staging/compare-before-after-scaling.md); [ciclo completo](../../campaigns/elasticity/results/20261231-103713_c-elast/campaign-summary.md) | [`013bab2`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/013bab2) [`e862b35`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/e862b35) [`dc8654c`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/dc8654c) | **Campanha oficial** (3 repetições) |
| 3.6 | [*Smoke tests*](pipelines/smoke-and-validation.md) | [`smoke_test.py`](../../ci/validation/smoke_test.py) | Dev e *staging*: 9/9 e 13/13 (`lms-books-cd` #1), 6/6 e 8/8 (`lms-authnusers-cd` #1). [Falhas](pipelines/smoke-and-validation.md#4-evidências-de-validação-local-após-revisão-2026-12-28--2026-12-29) | [`5e455ce`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/5e455ce) [`87c3f6d`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/87c3f6d) | *Build* do grupo com falha controlada |
| 3.7 | [*Health checks*](provisioning/remote-and-rollback.md) | [`stack.yml`](../../infra/environments/stack.yml), [`rollback-test.sh`](../../infra/environments/rollback-test.sh) | [Cinco cenários](provisioning/evidence/rollback-scenarios.csv); [campanha de falhas](../../campaigns/availability/results/campaign-summary.md) | [`9726de6`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/9726de6) [`b069ab4`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/b069ab4) [`4fd4d51`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/4fd4d51) | Repetir no servidor real |
| 3.8 | [*Blue/Green*](rollout-release/blue-green-rollout.md) | [`blue-green.sh`](../../infra/rollout/blue-green/blue-green.sh) | [6 execuções](../../campaigns/rollout-release/blue-green/results/) | [`b133b1b`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/b133b1b) [`c58a0b7`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/c58a0b7) [`5ccbfc6`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/5ccbfc6) | Duas versões diferentes; *build* no Jenkins |
| 3.8 | [*Canary*](rollout-release/canary-rollout.md) | [`canary.sh`](../../infra/rollout/canary/canary.sh) | [9 execuções oficiais](rollout-release/canary-rollout.md#31-campanha-oficial-v10-frozen), 3 por cenário; [dados](../../campaigns/rollout-release/canary/results/); `lms-books-canary` #1 a #4 | [`c4e3272`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/c4e3272) [`2b7b490`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/2b7b490) [`37f39c6`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/37f39c6) [`f76d771`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/f76d771) | Arquivo dos *builds* |
| 3.8 | [*Rolling Update*](rollout-release/rolling-update.md) | [`stack.yml`](../../infra/environments/stack.yml), [`run-rolling.sh`](../../campaigns/rollout-release/rolling/run-rolling.sh) | [9 execuções oficiais](rollout-release/rolling-update.md#21-campanha-oficial), 3 por caso; [dados](../../campaigns/rollout-release/rolling/results/) | [`b069ab4`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/b069ab4) [`ae8a6c0`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/ae8a6c0) [`8aa97e1`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/8aa97e1) | Repetir no servidor real |
| 4.1 | [Exposição sem interrupção](rollout-release/gradual-release.md) | [Campanha](../../campaigns/rollout-release/gradual/) | [6 execuções](../../campaigns/rollout-release/gradual/results/): 0 erros em 9004 pedidos | [`947b590`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/947b590) [`e024650`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/e024650) [`87c3f6d`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/87c3f6d) | Campanha oficial |
| 4.2 | [Revogação automática](rollout-release/canary-rollout.md) | [`canary.sh`](../../infra/rollout/canary/canary.sh) | Revogada nas [3 execuções oficiais](rollout-release/canary-rollout.md#31-campanha-oficial-v10-frozen); `lms-books-canary` #2 e #3 | [`c4e3272`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/c4e3272) [`37f39c6`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/37f39c6) [`8f1c414`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/8f1c414) [`f76d771`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/f76d771) | Arquivo do *build* #3 |
| 4.3 | [*Dark launch* e *kill switch*](rollout-release/dark-launch-kill-switch.md) | [`feature.sh`](../../infra/release/dark-launch/feature.sh) | [3 execuções oficiais](rollout-release/dark-launch-kill-switch.md#31-campanha-oficial), 159 verificações cada; [dados](../../campaigns/rollout-release/dark-launch/results/) | [`ae8a6c0`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/ae8a6c0) [`8aa97e1`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/8aa97e1) [`24cabd7`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/24cabd7) [`8e2caf8`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/8e2caf8) | Repetir no servidor real |
| 4.4 | [*Release* gradual](rollout-release/gradual-release.md) | [Campanha](../../campaigns/rollout-release/gradual/) | [6 execuções](../../campaigns/rollout-release/gradual/results/), duas no *staging* | [`947b590`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/947b590) [`e024650`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/e024650) [`87c3f6d`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/87c3f6d) | Campanha oficial |
| 4.4 | [Beta](rollout-release/beta-release.md) | [`beta.sh`](../../infra/release/beta/beta.sh), [critérios](../../infra/release/beta/criteria.env) | [9 execuções oficiais](rollout-release/beta-release.md#31-campanha-oficial-v10-frozen), 3 por cenário; [dados](../../campaigns/rollout-release/beta/results/); `lms-books-beta` #4 e #5 | [`f516857`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/f516857) [`36010f8`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/36010f8) [`5440372`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/5440372) [`f76d771`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/f76d771) | Arquivo dos *builds* |
| 4.4 | [A/B *Testing*](rollout-release/ab-testing.md) | [`experiment.sh`](../../infra/release/ab-testing/experiment.sh), [`ab_stats.py`](../../infra/release/ab-testing/ab_stats.py) | [6 execuções oficiais](rollout-release/ab-testing.md#31-campanha-oficial): três A/A e três A/B; [dados](../../campaigns/rollout-release/ab-testing/results/) | [`46f1fba`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/46f1fba) [`e42c413`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/e42c413) [`e3695b2`](https://github.com/RafaelBrandao04/psoft-project-2026-1/commit/e3695b2) | Repetir no servidor real |

**Como ler**
- **Builds:** os números são do Jenkins do grupo, na máquina do Rafael. A exceção são os logs do critério 1.4, do Jenkins do Daniel, que tem numeração própria.
- **"Log" e "arquivo" em falta:** o *build* existe e o resultado está descrito, mas o ficheiro só está no Jenkins. Se essa máquina não estiver disponível na avaliação, não há como o confirmar.
- **Dados brutos:** cada pasta de `results/` tem o `run-meta.json` (*commit*, imagens com *digest*, máquina e versão do protocolo), as séries e o resumo.

**Limite da rastreabilidade.** O `run-meta.json` diz também se havia alterações por gravar no Git (`dirty`):

| Campanhas | *Commit* registado | Código igual ao *commit*? |
|---|---|---|
| Carga; escala; elasticidade, *rolling update*, *dark launch* e A/B; disponibilidade | `5ccbfc6`; `4cda0cc`; `f503465`; `651c6b2` | Sim |
| Disponibilidade preliminar e as outras quatro de *rollout* e *release* | Um por campanha, ou dois | **Não garantido**: havia alterações por gravar |

Nas segundas, os dados identificam a imagem usada, mas o *commit* só aproxima o código. As execuções oficiais devem partir de um repositório sem alterações.

## 2. Interpretação operacional

### 2.1 O que os resultados dizem sobre a operação

| Pergunta | Resposta | Evidência |
|---|---|---|
| Atualizar interrompe o serviço? | Quase nada, quando a versão é boa: 2 erros em 31 210 pedidos no *Rolling Update*, ambos à saída de uma versão sem paragem ordenada; 0 em 7 440 nas promoções do *canary*, 8 320 no *Blue/Green* (todos os cenários) e 9 004 na *release* gradual | [rolling](rollout-release/rolling-update.md#2-resultados), [blue/green](rollout-release/blue-green-rollout.md), [gradual](rollout-release/gradual-release.md) |
| E se a versão for má? | Depende do que a deteta. Se bloqueia, o Swarm reverte com cerca de 1 % de pedidos falhados. Se responde mal mas está saudável, o Swarm não vê: cerca de 40 % falharam até ao *rollback* manual | [rolling](rollout-release/rolling-update.md#2-resultados), [disponibilidade](measurement/availability-campaign.md#5-análise) |
| Então, o que protege de erros funcionais? | A validação da versão. O *canary* detetou-a em 1 s e voltou ao estado seguro em 9 a 11 s, com 3 ou 4 pedidos falhados | [canary](rollout-release/canary-rollout.md#3-resultados) |
| E uma funcionalidade que corre mal? | Desliga-se sem *deployment*, em menos de 0,4 s | [kill switch](rollout-release/dark-launch-kill-switch.md#3-resultados) |
| Duas réplicas chegam para aguentar a queda de uma? | Só depois de afinar o *gateway*: de 7 a 9 % de leituras falhadas para no máximo 1 pedido por queda. A réplica volta em 30 a 36 s | [antes e depois](measurement/availability-campaign.md#31-queda-de-uma-réplica), [oficial](measurement/availability-campaign.md#35-campanha-oficial-v10-frozen) |
| E se cair um serviço inteiro ou uma base de dados? | Só falha o que depende deles, sem perder dados confirmados, e recupera sem intervenção | [disponibilidade](measurement/availability-campaign.md#35-campanha-oficial-v10-frozen) |
| Escalar ajuda num pico? | Nesta máquina, não. As réplicas novas só ficam prontas 109 a 200 s depois de passado o limiar, e o seu arranque gasta o CPU que faltava | [elasticidade](measurement/elasticity-campaign.md#3-interpretação-operacional) |

**Conclusão prática.** Nenhum mecanismo chega sozinho, porque cada um vê uma falha diferente: o *health check* vê réplicas que não respondem, a validação vê respostas erradas e o *kill switch* resolve o que só se descobre com a funcionalidade em uso. Para os picos, é mais seguro ter capacidade pronta do que reagir, e recusar cedo o que não se consegue servir: numa execução, a fila de *logins* esgotou a memória de uma réplica e derrubou-a.

### 2.2 Repetibilidade

| O que se mediu | Repetições | Repete-se? |
|---|---:|---|
| Troca do *Blue/Green* | 2 | Sim: 5,0 e 4,6 s |
| Recuperação do *canary* | 3 | Sim: 11,2, 9,4 e 9,7 s. Nas preliminares, com uma suite mais lenta, 15 a 19 s |
| Pedidos falhados quando a versão nova bloqueia | 3 | Sim: 24, 25 e 27 |
| Duas réplicas boas depois dessa falha | 3 | Sim: 205, 203 e 214 s. O fim anunciado pelo Swarm não: 211, 134 e 138 s |
| Número de réplicas pedido pela política | 3 | Sim: 2 → 4 → 2 a 180 pedidos/s; nenhuma mudança a 60 |
| Tempo de subida e de descida de réplicas | 3 | **Não**: 109, 200 e 165 s; 89, 164 e 131 s, conforme a CPU livre |
| Corte pelo *kill switch* | 3, com 2 cortes cada | Sim, sempre abaixo de 0,4 s: 8 a 15 ms em cinco cortes e 336 ms no primeiro |
| Decisões do beta | 3 por cenário | Sim, com 0 desvios de audiência |
| Decisão do A/B | 3 | Sim, sempre B, com ganhos diferentes: +12,9, +22,0 e +12,6 pontos |
| Reconstrução do catálogo | 2 | Pouco: 21,9 e 30,6 s |
| `p95` a 20 e 60 pedidos/s, longe da saturação | 3 | Sim: 107 a 109 ms e 111 a 124 ms ([carga](measurement/load-testing-staging.md)) |
| `p95` perto da saturação, com a mesma configuração | 3 na elasticidade, 2 na escala | **Não**: 96, 3 482 e 3 611 ms na elasticidade; 333 e 8 343 ms na escala, esta com aquecimento e ordem diferentes |

**Porquê.** As decisões e as trocas dependem de regras e prazos fixos. As latências dependem do CPU livre, e o gerador de carga corre na mesma máquina que o sistema. Longe da saturação há CPU de sobra e o `p95` repete-se; perto dela, não. O arranque de réplicas durante um pico sofre do mesmo. Por isso, usamos como resultado as decisões, os tempos das trocas e os `p95` da campanha de carga; perto da saturação, damos o intervalo e não um valor único.

### 2.3 Fiabilidade do pipeline

- **Pára quando deve.** Fizemos falhar de propósito os testes, a mutação, a análise estática e os contratos, e nenhum desses *builds* publicou imagem. Na promoção, as falhas em *staging* e em produção repuseram a versão anterior.
- **Apanhou problemas verdadeiros:** 15 ocorrências de análise estática, um erro em `Book.getDescription()` revelado pelos mutantes, e uma versão do `lms-authnusers` incompatível com o `lms-readers`, recusada pelo `can-i-deploy` com o CI verde.
- **Também falhou por culpa própria.** Dois *builds* em paralelo apagavam o *login* um do outro no registo, e o Pact Broker não voltava a subir com o Docker. Ambos estão [corrigidos](system-fixes/system-fixes.md).
- **É lento:** 41 min até produção no `lms-books` e 20 min no `lms-authnusers`. A maior parte é vigilância de 120 s por réplica; com 90 s, uma versão que bloqueava só foi revertida tarde, com 1 097 pedidos falhados.
- **O que não sabemos.** Cada serviço tem só duas promoções completas no Jenkins do grupo. Prova que funciona, não com que frequência falha.
- **Depende de uma máquina.** Jenkins, Pact Broker e ambientes estão no mesmo portátil.

### 2.4 Limitações da medição

| Limitação | Efeito nas conclusões |
|---|---|
| Uma máquina, com o gerador de carga incluído | As latências sob carga são pessimistas. Não há falhas de rede nem de nó |
| Execuções anteriores ao congelamento do protocolo (`v0.9` a `v0.11`) | São preliminares e só se comparam dentro da mesma versão. As oficiais usam a `v1.0-frozen`: carga, elasticidade, disponibilidade, *rolling update*, *canary*, *dark launch*, beta e A/B já o são |
| Uma a três repetições por caso | Mostram que o mecanismo funciona; não permitem estimar probabilidades. Zero erros em 9 004 pedidos é compatível com uma taxa até cerca de 0,03 % |
| Máquinas diferentes: 8 CPU nas campanhas do Daniel e do Gonçalo, 16 nas do Rafael | Os tempos de estratégias diferentes não se comparam diretamente |
| Tráfego sintético e 10 livros | Vale para comparar versões, não para prever a capacidade em produção. No A/B, a vantagem de B resulta em parte da simulação |
| Resolução de 1 a 2 s nas séries e nas métricas dos contentores | Um corte mais curto pode não aparecer |
| Códigos HTTP não chegam | Houve livros perdidos no catálogo com 100 % de disponibilidade; só a comparação das bases de dados o mostrou |

## 3. Contributo individual

Cada um responde pelas suas linhas; a [divisão completa](../PSOFT/planeamento.md) está no planeamento.

| | Daniel Silva (`1231046`) | Rafael Brandão (`1220879`) | Gonçalo Neto (`1260529`) |
|---|---|---|---|
| **`3.8` *Rollout*** | [*Blue/Green*](rollout-release/blue-green-rollout.md) do `lms-authnusers` | [*Canary*](rollout-release/canary-rollout.md) do `lms-books` | [*Rolling Update*](rollout-release/rolling-update.md) do `lms-lendings` |
| Resultado próprio | Troca em 4,6 a 5,0 s; regresso em 4,6 e 4,7 s | Revogação automática a 10 % do tráfego: detetada em 1 s, com 3 ou 4 pedidos falhados | Vigilância de 90 para 120 s: de 1 097 pedidos falhados para 24 a 27 |
| **`4.4` *Release*** | [Gradual](rollout-release/gradual-release.md), por percentagem de contas | [Beta](rollout-release/beta-release.md), por lista de convidados | [A/B](rollout-release/ab-testing.md), por sorteio |
| Resultado próprio | 0 desvios de audiência em cada etapa; recuo automático aos 25 % | Avança, retém ou reduz conforme o uso e os limites | Atribuição certa em 2 554 leitores; nenhum dos três A/A deu diferença |
| **Outros critérios** | `1.4` (coordenação), `3.4`, `3.5`, `3.6`, `4.1` | `1.1`, `1.2`, `1.3`, `1.5`, `2.2`, `3.1`, `3.2`, `4.2` | `2.1`, `3.3`, `3.7`, `4.3` |
| **Campanhas** | [Protocolo](measurement/measurement-protocol.md), [carga](measurement/load-testing-staging.md), [escala](measurement/scaling-scripts.md) | [Disponibilidade](measurement/availability-campaign.md) | [Cenários](measurement/evaluation-scenarios.md), [elasticidade](measurement/elasticity-campaign.md) |
| **Contratos (`1.4`)** | `lms-readers`, `lms-authnusers` | `lms-books` e etapa no pipeline | `lms-lendings` |

A autoria de cada alteração confirma-se com `git log --author=<nome> -- Projeto_2`.

## 4. O que falta para fechar

| Falta | Critérios | Quem |
|---|---|---|
| Servidor remoto real: *deployment*, *health checks* e repetição dos ensaios | `3.3`, `3.7`, `3.8`, `4.3`, `4.4` | Gonçalo (`#45`) |
| Repetir com a `v1.0-frozen` a escala, o *blue/green* e a *release* gradual | `3.5`, `3.8`, `4.1`, `4.4` | Daniel (`#57`, `#48`, `#52`) |
| Exportar para `docs/ODSOFT/` os logs dos *builds* citados na secção 1, sem segredos | `1.1` a `1.3`, `1.5` a `3.2`, `3.8`, `4.2`, `4.4` | Rafael |
| *Build* do grupo com um *smoke test* a falhar | `3.6` | Daniel e Rafael |
| Rever e assinar as linhas próprias desta página | Todos | Cada um |
| Ensaio da defesa oral, com o [guião](../PSOFT/ensaio-defesa-odsoft.md) | Todos | Os três |

Se não houver tempo para repetir uma campanha, o [protocolo](measurement/measurement-protocol.md#13-versões-e-execuções-anteriores-ao-congelamento) permite citar a preliminar, com essa ressalva.
