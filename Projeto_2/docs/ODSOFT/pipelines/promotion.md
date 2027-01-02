# Promoção entre ambientes (`#44`)

> **Responsável:** Rafael · **Critérios ODSOFT:** 3.1 (serviço A automático em produção) e 3.2 (serviço B com notificação e aprovação) · **Requisitos:** NFR4, FR aprovação

Cada imagem que o CI publica percorre Desenvolvimento, *Staging* e Produção. O **serviço A** (`lms-books`) chega a produção sem intervenção. O **serviço B** (`lms-authnusers`) para em *Staging*, avisa por email quem disparou o pipeline e só avança depois de uma decisão registada. A nomeação A/B segue a grelha ([índice](../odsoft-documentation.md#12-requisitos)).

| Ficheiro | Papel |
|---|---|
| [`lms-books.Jenkinsfile`](../../../infra/promotion/lms-books.Jenkinsfile) | Job `lms-books-cd`: automático até produção |
| [`lms-authnusers.Jenkinsfile`](../../../infra/promotion/lms-authnusers.Jenkinsfile) | Job `lms-authnusers-cd`: notificação e aprovação |
| [`promotion.groovy`](../../../infra/promotion/promotion.groovy) | Os passos comuns: candidata, promoção num ambiente, reposição, decisão e registo |
| [`environment-state.sh`](../../../infra/promotion/environment-state.sh) | Versões que estão a correr num ambiente |
| [`stack.staging.yml`](../../../infra/environments/stack.staging.yml) | Rota do Swagger do `lms-authnusers`, só em *Staging*: a página que o aprovador abre |

Registos de cada ensaio: [promotion-rehearsal](evidence/promotion-rehearsal.md). Usa os ambientes da `#43` ([environments](../provisioning/environments.md)), os contratos da `#41` ([cdc-contracts](cdc-contracts.md)) e as suites da `#46` ([smoke-and-validation](smoke-and-validation.md)).

## 1. Fluxo

![Fluxo de promoção](diagrams/promotion-flow.png)

Em cada ambiente os passos são os mesmos:

1. **Contratos.** O Broker recebe as versões que estão de facto a correr e o `can-i-deploy` compara a candidata com elas. Se recusar, nada muda no ambiente.
2. **Atualização.** `environment.sh deploy`, réplica a réplica. Se uma réplica não ficar saudável, o Swarm repõe a anterior ([remote-and-rollback](../provisioning/remote-and-rollback.md)).
3. **Testes em cada réplica**, incluindo o *commit* que cada uma diz ter. *Smoke tests* em Dev e *Staging*; validação pós-deploy em produção (4 repetições, até 2 s por pedido).
4. **Registo** no Broker (`record-deployment`). Se os testes falharem, volta a imagem anterior, que é testada também.

No fim, cada build arquiva o `promotion.md`: candidata, versão anterior, verificações, decisão e horas.

## 2. Decisões

| Decisão | Alternativas | Porquê |
|---|---|---|
| A imagem é promovida pelo *digest* que o CI publicou | Reconstruir por ambiente; promover por *tag* | O que chega a produção é exatamente o que foi testado. Uma *tag* pode ser sobrescrita entre a aprovação e o *deploy* |
| Um job de promoção por serviço, disparado pelo CI | Mais etapas no pipeline de CI | Repetir uma promoção não obriga a repetir testes e mutação, e uma aprovação pendente não bloqueia o CI |
| A produção é criada à parte (`lms-environments`) e a promoção só a atualiza | Criar o que faltar | Ao criar produção, a promoção teria de escolher uma versão do serviço B que ninguém aprovou |
| Dev e *Staging* criados a pedido, com as versões de produção, e desligados no fim (os dados ficam) | Três ambientes sempre ligados | *Staging* ensaia a mesma atualização que produção vai receber, e os três não cabem na máquina (NFR2) |
| Um *lock* comum aos dois jobs, libertado durante a espera pela aprovação | *Lock* durante todo o build; nenhum | Dois *deploys* ao mesmo tempo no mesmo *stack* confundem-se. Uma aprovação pendente do serviço B não pode parar o A (NFR4) |
| Repor a imagem anterior quando os testes falham | Deixar para correção manual | O *health check* só vê se o serviço está de pé. Uma versão saudável que responde mal só é apanhada pela validação |

## 3. Aprovação do serviço B

- **Destinatário:** o utilizador do Jenkins que disparou o build, ou o CI que o originou. Num *push* não há utilizador: recebe o autor do *commit*. `LMS_NOTIFY_EMAIL` é a alternativa. Os endereços não aparecem nos logs.
- **Sem email não há aprovação:** se o servidor recusar a mensagem, o build falha antes de esperar.
- **Quem decide:** `LMS_APPROVERS`, uma lista de utilizadores do Jenkins. Os administradores podem sempre decidir.
- **A resposta por omissão é `reject`.** Rejeição, botão *Abort* e fim do prazo dão o mesmo resultado: build `ABORTED` e produção intacta. O registo guarda a decisão, quem decidiu, o comentário e o tempo de espera.
- **Prazo:** 24 horas. Depois disso, as versões e os contratos em produção podem já não ser os que foram vistos.
- **A aprovação vale para uma imagem:** a etapa de produção compara o *digest* aprovado com o que vai instalar, e repete o `can-i-deploy`. Os scripts são os do *commit* em que o build começou, mesmo que o *branch* tenha avançado.

## 4. Resultados

### 4.1 No Jenkins do grupo (30/12/2026 a 02/01/2027)

Registos em [`evidence/jenkins/`](evidence/jenkins/README.md), exceto os do `lms-books-cd` #4, #7 e #9 e do `lms-authnusers-cd` #6.

Produção e *Staging* com duas réplicas do `lms-books` e do `lms-authnusers` e a vigilância real de 120 s por réplica; `lms-readers` e `lms-lendings` sem réplicas, por falta de memória. A produção foi criada pelo `lms-environments` #2 com as imagens do *commit* anterior (`784f355`), para a promoção ser uma atualização verdadeira.

| Build | Resultado | Produção |
|---|---|---|
| `lms-books-cd` #1 (serviço A), imagem do `lms-books-ci` #18 | `SUCCESS` em 41 min, sem intervenção manual. *Smoke tests*: 9/9 em Dev e 13/13 em *Staging*; validação pós-deploy: 19/19 | `784f355` → `37c7cdf` |
| `lms-authnusers-cd` #1 (serviço B), imagem do `lms-authnusers-ci` #12 | `SUCCESS` em 20 min. *Smoke tests*: 6/6 em Dev e 8/8 em *Staging*; email com os links; aprovado pelo Rafael 73 s depois; validação pós-deploy: 13/13 | `784f355` → `a5cb82f` |
| `lms-authnusers-cd` #2, rejeitado pelo Rafael no formulário | `ABORTED` ao fim de 4 min, "rejected", com o motivo no registo; *Staging* removido | Intacta |
| `lms-authnusers-cd` #3, prazo de 2 min sem resposta | `ABORTED`, "expired" ao fim de 120 s | Intacta |
| `lms-books-cd` #2, falha induzida em *Staging* com a imagem do `lms-books-ci` #17 | `FAILURE` em 20 min: 13/14 *smoke tests* em *Staging* e etapa de produção saltada. A reposição de *Staging* também falhou (ver abaixo) | Intacta |
| `lms-books-cd` #3, disparado por um push do Gonçalo | `SUCCESS` em 41 min, do push a produção sem ninguém intervir: 9/9, 13/13 e 19/19 | `37c7cdf` → `fe3eee9` |
| `lms-authnusers-cd` #4, disparado pelo mesmo push | `SUCCESS`: 6/6 e 8/8, aprovado pelo Rafael 54 min depois do email, 13/13 em produção | `a5cb82f` → `fe3eee9` |
| `lms-books-cd` #4, com a aprovação anterior ainda pendente | `FAILURE` em segundos: sem memória para criar Dev, porque *Staging* esperava pela decisão | Intacta |
| `lms-books-cd` #5, a falha do #2 repetida com a correção | `FAILURE` em 21 min: 13/14 em *Staging*, versão anterior reposta e validada (13/13) em 133 s, etapa de produção saltada | Intacta |
| `lms-books-cd` #6 (disparado pelo CI) e #7, com um contrato que a versão em produção ainda não tinha verificado | `FAILURE` em Dev, antes de instalar a versão: recusada pelo `can-i-deploy` (ver abaixo) | Intacta |
| `lms-books-cd` #8, a mesma imagem depois de atualizar o `lms-lendings` | `SUCCESS` em 33 min: contratos aceites nos três ambientes; 9/9, 13/13 e 19/19 | `fe3eee9` → `2976eaf` |
| `lms-authnusers-cd` #5, imagem do `lms-authnusers-ci` #16 | `SUCCESS`: 8/8 em *Staging*, aprovado pelo Rafael 46 min depois do email, 13/13 em produção | `fe3eee9` → `651c6b2` |
| `lms-books-cd` #9, imagem do `lms-books-ci` #23 | `SUCCESS` em 34 min: 9/9, 13/13 e 19/19 | `2976eaf` → `5dc57c2` |
| `lms-authnusers-cd` #6, imagem do `lms-authnusers-ci` #18 | `SUCCESS`: 6/6 e 8/8, aprovado pelo Rafael 37 min depois do email, 13/13 em produção | `651c6b2` → `650703e` |

Quase todo o tempo é vigilância: no serviço A, cerca de 14 dos 41 min foram a atualizar e validar 4 réplicas em produção, uma de cada vez; no B, 7 dos 20 min foram para 2 réplicas.

**Defeito encontrado no `lms-books-cd` #2.** O Swarm dá a reposição por concluída enquanto a última réplica antiga ainda encerra, e durante uns 5 s conta 3 réplicas em 2. O script olhava uma só vez, tomava isso por uma falha e parava: o `books-query` ficava na versão má. O ensaio anterior, com uma réplica por serviço, não o mostrou. O `environment.sh` espera agora até 180 s pelo número certo de réplicas, e o registo da promoção diz quando uma reposição não foi confirmada. Confirmado no `lms-books-cd` #5.

**Uma recusa verdadeira dos contratos (`lms-books-cd` #6 e #7).** O `lms-books` `2976eaf` passou a exigir o `occurredAt` do `LendingCreated`. A versão do `lms-lendings` em produção (`37c7cdf`) já o envia, mas nunca tinha verificado esse contrato, e o *gate* só aceita o que está provado. Publicar um `lms-lendings` novo no CI não chegou, porque a comparação é com a versão que está no ambiente. **A ordem certa é o fornecedor primeiro:** atualizar o `lms-lendings` em produção (`lms-environments` #3) e só depois promover o consumidor. Foi o que se fez no `lms-books-cd` #8.

### 4.2 Ensaio com falhas induzidas

Ensaio de 29/12/2026 num Jenkins temporário com os mesmos *plugins* (2.580.3), agente Windows e Docker Desktop. Usou imagens reais do CI num registo local, uma cópia do Pact Broker e um servidor de email de teste (Mailpit). **Diferenças para o uso real:** uma réplica por serviço e 10 s de vigilância por réplica, em vez de duas e 120 s, por falta de memória com o *stack* do *canary* ligado. Dois contratos por verificar entre versões antigas foram marcados como cumpridos nessa cópia do Broker, para chegar aos cenários seguintes.

| Cenário | Resultado | Produção |
|---|---|---|
| **A**, disparado pelo CI | `SUCCESS` em 18 min, 4 dos quais à espera do *lock* do serviço B. 9/9 *smoke tests* em Dev e *Staging*, 15/15 verificações em produção | `fac533a` → `87ab01e` |
| **A**, falha induzida em *Staging* | `FAILURE`; *Staging* de volta a `87ab01e`, testado | Intacta |
| **A**, falha induzida em produção | `FAILURE`; versão anterior reposta e validada em 81 s | `87ab01e`, reposta |
| **A**, imagem sem contratos no Broker | Recusada em Dev antes da atualização | Intacta |
| **A**, build do CI sem imagem | `NOT_BUILT` em 3 s | Intacta |
| **B**, aprovado por `ana`, com comentário | `SUCCESS`; email com os links, 63 s de espera, contratos repetidos e validação em produção | `c95c8b3` → `c0c29b8` |
| **B**, rejeitado no formulário | `ABORTED`, "rejected by ana", com o motivo | Intacta |
| **B**, botão *Abort* | `ABORTED`, tratado como rejeição | Intacta |
| **B**, sem resposta em 1 min | `ABORTED`, "expired" | Intacta |
| **B**, aprovado, com falha induzida em produção | `FAILURE`; versão anterior reposta e validada | `c0c29b8`, reposta |
| **B**, servidor de email parado | `FAILURE` depois de *Staging*, sem pedir decisão | Intacta |

**Tentativas de progressão indevida no serviço B**

| Tentativa | Resposta |
|---|---|
| Utilizador fora de `LMS_APPROVERS` aprova | `400`, "You need to be ana to submit this"; o build continua à espera |
| Pedido anónimo | `403` |
| Cenário `skip-approval`: a etapa de produção corre sem decisão | `FAILURE`, "Production refused: … was not approved in this build" |

**O que o ensaio mostrou**
- **O *gate* de contratos recusou uma versão realmente incompatível.** O `lms-authnusers` `c0c29b8` espera `ReaderClosureCancelled`, que nenhuma versão publicada do `lms-readers` emitia. O CI do `lms-readers` estava verde, porque o contrato ainda estava *pending*: só o `can-i-deploy` o apanhou.
- **Repor com uma atualização normal era lento.** Cada réplica era vigiada enquanto a versão má servia (113 s para o `lms-books`, com vigilância de 10 s; com os 120 s reais seriam vários minutos). A reposição usa agora o *rollback* do Swarm, sem essa espera: 81 s, incluindo a validação.
- **O *branch* avançou durante um build do serviço B** e as etapas seguintes continuaram com os scripts do *commit* inicial.
- **Uma aprovação pendente ocupa memória.** O *lock* é libertado, mas *Staging* fica ligado, e nesta máquina o serviço A não tem então memória para criar Dev: para com o valor em falta, sem tocar em nada.

## 5. Falhas consideradas

| Falha | Comportamento |
|---|---|
| O build do CI não publicou imagem | `NOT_BUILT`, nada é promovido |
| Produção não existe | Falha com a instrução para a criar |
| Memória insuficiente para criar o ambiente | Falha antes de criar, com o valor em falta |
| Contrato incompatível ou por verificar | Falha antes de tocar no ambiente |
| Réplica não fica saudável | *Rollback* do Swarm; build falha |
| Versão saudável que responde mal | Imagem anterior reposta e validada; build falha |
| Build cancelado a meio dos testes | Imagem anterior reposta (por ensaiar) |

## 6. Limites

- **Alterações de esquema não voltam atrás.** Repor a imagem não desfaz uma alteração da base de dados: cada versão tem de aceitar o esquema da seguinte.
- **Quem administra o Jenkins pode contornar a aprovação**, por exemplo com *Replay* de um script alterado. O *Restart from Stage* está desligado. A defesa completa seria a produção só aceitar imagens assinadas depois da aprovação.
- **Autoaprovação:** o enunciado pede que decida quem disparou o pipeline. Numa equipa maior, `LMS_APPROVERS` deve excluir o autor.
- **Só o motor Docker local.** O `replica-probe.sh` abre portas nesta máquina; o servidor remoto (`#45`) precisa de outra forma de chegar a cada réplica.
- **O link do email é `localhost`**, válido só nesta máquina. Com um servidor acessível, define-se `LMS_STAGING_URL`.
- **`lms-readers` e `lms-lendings`** ainda não têm job de promoção. Para os atualizar: `lms-environments` com `TARGET=production`, `ACTION=up`, o *digest* novo em `READERS_IMAGE` ou `LENDINGS_IMAGE` e `IMAGES_FROM_CI` desligado (ligado, instalaria também o `lms-books` e o `lms-authnusers` sem passarem pela promoção). Este job não consulta o `can-i-deploy`: é preciso fazê-lo antes.

## 7. Configuração no Jenkins

1. **Plugin** *Lockable Resources* (Manage Jenkins → Plugins).
2. **Email:** as mensagens vão para o [Mailpit](../../../infra/MailpitDockerCompose.yml), um servidor SMTP local que as mostra em <http://localhost:8025> e não as envia para fora, como o Mailtrap no P1.
   - A partir de `Projeto_2/`: `docker compose -p mailpit -f infra/MailpitDockerCompose.yml up -d --wait`.
   - Manage Jenkins → System → *E-mail Notification* (não a *Extended E-mail Notification*, que o *pipeline* não usa): *SMTP server* `localhost`; em *Advanced*, porta `1025`, sem autenticação, SSL nem TLS.
   - Preencher o *System Admin e-mail address* e, em cada utilizador, *Security/Account → E-mail address*. Com o Mailpit serve qualquer endereço.
   - Para enviar emails reais basta mudar o servidor SMTP nesta página; o pipeline é o mesmo.
3. **Jobs**, *Pipeline script from SCM*, branch `*/main`, sem *trigger* de SCM:

   | Job | Script Path |
   |---|---|
   | `lms-environments` | `Projeto_2/infra/environments/Jenkinsfile` |
   | `lms-books-cd` | `Projeto_2/infra/promotion/lms-books.Jenkinsfile` |
   | `lms-authnusers-cd` | `Projeto_2/infra/promotion/lms-authnusers.Jenkinsfile` |

   O primeiro build de cada um serve para o Jenkins conhecer os parâmetros e o *trigger*. O de `lms-environments` só verifica e falha se ainda não houver ambiente.
4. **Criar produção:** `lms-environments` com `TARGET=production`, `ACTION=up`, `IMAGES_FROM_CI` ligado e, em máquinas com menos de 12 GB para o Docker, `SERVICES=supplied`.
5. **Variáveis globais, opcionais:** `LMS_APPROVERS`, `LMS_NOTIFY_EMAIL`, `LMS_STAGING_URL`.
