# Ensaio da defesa ODSOFT

**Para:** Daniel, Rafael e Gonçalo · **Issue:** [`#59`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/59) (`ISSUE-30`) · **Duração:** cerca de 1 h 15 min · **Ver também:** [ensaio de ARQSOFT](ensaio-defesa-arqsoft.md)

A grelha avalia cada um pelo que demonstra, e um bom artefacto não compensa uma explicação que falte. O ensaio serve para confirmar que cada um mostra e explica os seus fluxos **sem ajuda dos outros**.

## 1. Preparar a máquina (30 min antes)

Os comandos deste guião correm em Git Bash, a partir de `Projeto_2/`.

| Passo | Comando | Esperado |
|---|---|---|
| Fechar IDE, emuladores e jogos | — | Com um emulador aberto, o RabbitMQ foi reiniciado a meio de uma campanha |
| Ligar o Docker e o *staging* | `infra/environments/environment.sh up staging` | Todos os serviços com as réplicas completas |
| Verificar o ambiente | `infra/environments/verify.sh staging` | `0 checks failed`, cerca de 30 s. Exige 2 réplicas de cada serviço: com `READERS_REPLICAS=1`, falha uma verificação |
| Procurar eventos presos | `infra/environments/messaging-check.sh staging` | `OK nothing stuck` |
| Abrir os separadores | [Tabela de evidências](../ODSOFT/evidence-and-interpretation.md#1-tabela-de-evidências), Jenkins, GHCR | Já com a sessão iniciada |

Os *scripts* `run-*.sh` guardam uma pasta nova em `results/`. Os ensaios **não são resultados oficiais**: não fazer *commit* dessas pastas.

## 2. Demonstrações

15 min por pessoa: 10 a mostrar, 5 a responder. As demonstrações longas correm antes; na defesa mostram-se os resultados.

### Gonçalo

| Critério | Mostrar | Duração | O que se deve ver |
|---|---|---|---|
| 4.3 | `infra/release/dark-launch/feature.sh staging kill "defesa"`, depois `on "fim"` e `history` | Segundos | O estado muda sem *deployment* e fica registado quem, quando e porquê |
| 4.4 | `infra/release/ab-testing/experiment.sh staging results`, nas execuções da máquina da campanha | Segundos | Contagens, intervalo de confiança e recomendação |
| 3.8 | [Campanha do *rolling update*](../ODSOFT/rollout-release/rolling-update.md#21-campanha-oficial). Ao vivo demora 8 min | 3 min | Coexistência de versões, reversão automática e os 2 pedidos perdidos |
| 2.1 | `infra/environments/environment.sh status staging` e `secrets-check.sh staging` | 1 min | O ambiente vem do código e não há segredos à vista |
| 3.3, 3.7 | [Servidor remoto e *rollback*](../ODSOFT/provisioning/remote-and-rollback.md#4-resultados) | 2 min | Dizer logo que o servidor remoto foi simulado, se a `#45` não fechar |

### Daniel

| Critério | Mostrar | Duração | O que se deve ver |
|---|---|---|---|
| 3.8 | `STABLE_IMAGE=<estável> campaigns/rollout-release/blue-green/run-blue-green.sh post-switch-rollback <candidata> 1` ([comandos](../ODSOFT/rollout-release/blue-green-rollout.md#4-execução-reproduzível); sobe *stack* próprio na `:8130`, parar o *staging* se faltar RAM) | Cerca de 3 min, mais a criação do *stack* | Troca, falha e regresso à versão anterior cerca de 7 s depois da falha, com 0 erros |
| 4.1, 4.4 | [*Release* gradual](../ODSOFT/rollout-release/gradual-release.md): `campaigns/rollout-release/gradual/run-gradual-release.sh --env staging --gateway-url http://localhost:8300 ... --test-rollback`, com `LMS_ADMIN_USERNAME`/`LMS_ADMIN_PASSWORD` e os URLs do `replica-probe.sh up staging lms-authnusers` ([comandos](../../campaigns/rollout-release/gradual/README.md#execução-no-staging-43-2-réplicas)) | Cerca de 3 min | Quem está fora da percentagem não vê; recuo aos 25 % |
| 3.4, 3.5 | [Carga](../ODSOFT/measurement/load-testing-staging.md) e [escala](../ODSOFT/measurement/scaling-scripts.md) | 2 min | Como os números da carga levaram à regra de escala |
| 1.4 | [Falhas de contrato](../ODSOFT/pipelines/cdc-contracts.md) e o [*build* bloqueado](../ODSOFT/pipelines/evidence/contracts-ci-breaking.txt) | 2 min | Quem consome, quem fornece e o que partiu |
| 3.6 | `smoke_test.py` contra *staging* com `--expected-commit deadbeef` ou `--inject-failure functional-404` ([comandos](../ODSOFT/pipelines/smoke-and-validation.md#via-cli)), com os URLs do `replica-probe.sh up staging` | Segundos, com o *staging* já ligado | Consulta real das réplicas/gateway e termina com `exit 1`, o que no *pipeline* bloqueia a promoção |

### Rafael

| Critério | Mostrar | Duração | O que se deve ver |
|---|---|---|---|
| 1.1 a 1.3, 1.5 | `lms-books-ci`: um *build* que passa e os que falham de propósito (#13, #14, #15) | 3 min | Cada falha trava a publicação da imagem |
| 2.2 | A imagem no GHCR | 1 min | O *digest* é o do *build* e o que corre no ambiente |
| 3.1, 3.2 | `lms-books-cd` #3 e `lms-authnusers-cd` #2 e #4 | 3 min | Um segue sozinho; o outro espera, pode ser rejeitado e regista quem decidiu |
| 3.8, 4.2 | `run-canary.sh induced-failure` ([comandos](../ODSOFT/rollout-release/canary-rollout.md#2-execução-reproduzível)) | Cerca de 3 min, mais a criação do *stack* | A 10 % do tráfego, a falha é detetada e a versão retirada |
| 4.4 | [Beta](../ODSOFT/rollout-release/beta-release.md#2-execução-reproduzível): `beta.sh set OFF "defesa"` | Segundos | Quem está em cada audiência e o que faz avançar, reter ou reduzir |

As durações do Daniel e do Rafael vêm das campanhas deles; cada um confirma as suas no ensaio. Os comandos rápidos do Gonçalo foram testados a 31/12/2026.

## 3. Perguntas prováveis

Responder em menos de 1 min, com um número e uma limitação.

**Gonçalo**

| Pergunta | Ideia da resposta |
|---|---|
| Se o *rolling update* não tem *downtime*, porque se perderam 2 pedidos? | Saiu a última réplica de uma versão que ainda não tinha paragem ordenada. Com ela, 0 em 15 584. Poucas falhas para medir o efeito |
| O Swarm diz que reverteu. Está tudo bem? | Ainda não: em duas de três vezes a segunda réplica estava a arrancar. Só aos 203 a 214 s houve duas réplicas boas |
| Porquê 120 s de vigilância? | Com 90 s, a falha só era conhecida quando a vigilância acabava: 1097 pedidos falhados em vez de 24 a 27 |
| Qual a diferença entre *dark launch*, *kill switch* e A/B? | O primeiro testa sem mostrar, o segundo corta, o terceiro compara. Nenhum precisa de *deployment* |
| B ganhou os três A/B. Porque não vai para produção? | Os leitores são simulados e a campanha definiu o que preferem. Prova o mecanismo, não a preferência |
| Os três A/A deram B abaixo de A. Há enviesamento? | Juntos ficam em p = 0,05. As listas eram iguais e o ensaio deu o contrário: lemos como acaso, e seria sempre contra B |
| Escalar resolveu os picos? | A meio do pico, não nesta máquina: 109 a 200 s até a réplica estar pronta, para um objetivo de 60 s. Com as 4 réplicas prontas antes, sim: `p95` de 25,3 s para 0,9 s a 140 pedidos/s |

**Daniel**

| Pergunta | Ideia da resposta |
|---|---|
| Porquê *blue/green* e não *rolling* no `lms-authnusers`? | Regresso cerca de 7 s depois da falha, contra minutos; custa o dobro das réplicas |
| O que falha se a base de dados mudar entre as duas cores? | Só mudanças aditivas: o regresso repõe a imagem, não os dados |
| Onde satura o sistema e porquê? | Entre 140 e 180 pedidos por segundo, por causa do *login* |
| A política recusou uma subida que resolvia o problema. Porquê? | A regra dos 75 % de CPU do *host* quis evitar o caso da elasticidade, em que o arranque das réplicas piorou o pico. A medição mostrou que é rígida demais quando a escala é feita antes do pico. A versão `1.1` só a aplica ao laço automático e, sobre os mesmos dados, decide subir. Mudou depois de vermos os resultados: falta prová-la com uma carga nova |
| Os 0 erros provam que nunca há interrupção? | Não: em 9004 pedidos, são compatíveis com uma taxa até cerca de 0,03 % |

**Rafael**

| Pergunta | Ideia da resposta |
|---|---|
| Porque falha o *build* com 76 % de mutação? | O limiar do ensaio foi 90 %, para provar que a etapa trava |
| O que impede aprovar uma imagem e publicar outra? | A produção só aceita o *digest* aprovado |
| Como sabe o *canary* que a versão é má? | Validação funcional e limites sobre tráfego real. O *health check* não a via |
| A beta diz se a funcionalidade é melhor? | Não: os grupos não são sorteados. Para isso serve o A/B |

**Qualquer um dos três**

| Pergunta | Ideia da resposta |
|---|---|
| Que resultados são oficiais? | Os da `v1.0-frozen`, listados na [página de evidências](../ODSOFT/evidence-and-interpretation.md#24-limitações-da-medição). Os outros são preliminares e estão identificados |
| Que falhas nenhum mecanismo apanha? | Uma resposta errada, mas rápida e com `200`, fora do que a validação testa |
| O que mudavam primeiro? | Servidor próprio para o gerador de carga e para o Jenkins: hoje está tudo num portátil |
| Usaram IA? | Dizer onde e como se validou. A grelha permite, mas cada um responde pelo que apresenta |

## 4. Registo do ensaio

Quem ouve marca; quem apresenta corrige antes da defesa.

| | Mostrou sozinho | Dentro do tempo | Disse uma limitação por critério | A corrigir |
|---|---|---|---|---|
| Daniel | ☐ | ☐ | ☐ | |
| Rafael | ☐ | ☐ | ☐ | |
| Gonçalo | ☐ | ☐ | ☐ | |

**Data do ensaio:** por marcar.
