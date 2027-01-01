# Contratos Orientados pelo Consumidor (CDC / Pact) e Verificação na CI

> **Issue:** `ISSUE-12` ([#41](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/41)) · **Coordenação:** Daniel Silva (`1231046`)  
> **Critérios:** `ODSOFT 1.4` *(60% de C1)* + `ARQSOFT 2.3` (`ASR-COMPAT`)  
> **Documentos relacionados:** [domain-events-catalog.md](../../ARQSOFT/system-to-be/domain-events-catalog.md#4-alinhamento-com-os-contratos-cdc--pact-issue-12) · [ci-pipelines.md](ci-pipelines.md#contratos-pact-broker) · [service-pipeline.groovy](../../../ci/service-pipeline.groovy)

---

## 1. Autoria e Âmbito por Microserviço

| Microserviço / Componente | Responsável | Contributo CDC | Estado (`2026-12-30`) |
|---|---|---|---|
| `lms-books` (`lms-books` + `lms-books-query`) | **Rafael Brandão** (`1220879`) | 6 *pacts* consumidor (3 do `lms-books` e 3 do `lms-books-query`) + verificadores de fornecedor (`BooksMessageProviders`, `QueryMessageProviders`, `*FromPactBrokerCDCIT`); etapa `Contracts` e `canIDeploy`/`recordDeployment` em `ci/service-pipeline.groovy` e `infra/pact/create-environments.sh` | ✅ Concluído e verificado no Broker |
| `lms-readers` | **Daniel Silva** (`1231046`) | 4 *pacts* consumidor (`lms-readers → lms-books`, `lms-readers → lms-books-query`, `lms-readers → lms-authnusers`, com eventos e REST, `lms-readers → lms-lendings`) + verificador de fornecedor (`ReadersMessageProviders`, `ReadersProducerFromPactBrokerCDCIT`), incluindo RF2 (`#38`) | ✅ Concluído e verificado no Broker |
| `lms-authnusers` | **Daniel Silva** (`1231046`) | 2 *pacts* consumidor (`lms-authnusers → lms-lendings`, `lms-authnusers → lms-readers`) + verificador de fornecedor (`UsersMessageProviders`, `UsersProducerFromPactBrokerCDCIT`) | ✅ Concluído e verificado no Broker |
| Coordenação Pact Broker, falhas *breaking* e análise crítica | **Daniel Silva** (`1231046`) | Validação cruzada dos 3 serviços no Pact Broker, ensaios de `can-i-deploy`/`record-deployment`, demonstração de 2 falhas *breaking* a bloquear a etapa `Contracts`, uma delas num *build* do Jenkins ([secção 4.5](#45-verificação-e-bloqueio-na-ci-jenkins-2026-12-30)), análise crítica | ✅ Concluído |
| `lms-lendings` | **Gonçalo Neto** (`1260529`) | 3 *pacts* consumidor (`lms-lendings → lms-books`, `lms-lendings → lms-books-query`, `lms-lendings → lms-readers`) + verificador de fornecedor (`LendingsMessageProviders`, `LendingsProducerFromPactBrokerCDCIT`) | ✅ Concluído e verificado no Broker |

---

## 2. Estratégia e Convenções Adotadas

Todos os serviços seguem exatamente a mesma arquitetura de contratos assíncronos (**Pact V4 Asynchronous Messages**, `au.com.dius.pact.*:junit5:4.6.15`) sobre o envelope canónico definido em [domain-events-catalog.md](../../ARQSOFT/system-to-be/domain-events-catalog.md):

1. **Consumidor exercita o *listener* real (*Tolerant Reader*):** cada `*CDCDefinitionTest` constrói apenas os campos que o consumidor efetivamente lê (`eventId`, `eventType`, `occurredAt` quando usado e os campos relevantes de `payload`), gera `target/pacts/<consumidor>-<fornecedor>.json` e passa a mensagem gerada pelo `@RabbitListener` real (com serviços de domínio/repositórios em *mock*), comprovando tanto o *parsing* como o efeito esperado.
2. **Fornecedor verifica código real via `OutboxCapture`:** cada `*MessageProviders` executa o serviço ou consumidor real que escreve na `Outbox` (`OutboxWriter`) e devolve o *payload* JSON serializado pelo `ObjectMapper` da aplicação acompanhado da **`routingKey` real** gravada na linha da `Outbox`. Não existem mensagens JSON escritas à mão nos testes de fornecedor.
3. **Metadados obrigatórios (`contentType` + `routingKey`):** como as filas RabbitMQ se ligam ao *exchange* `lms.events` por *routing key*, uma alteração na *routing key* corta silenciosamente a entrega mesmo com o corpo JSON intacto. Incluir `routingKey` nos metadados Pact faz a verificação falhar imediatamente quando um produtor a altera.
4. **Convenção de descrição (`a(n) <eventType> event`):** todas as interações usam a descrição exata `a <eventType> event` (ou `an …` antes de vogal), permitindo ao fornecedor mapear cada método `@PactVerifyProvider` sem acoplamento a nomes de classes de consumidores.
5. **Separação entre `verify` local e etapa `Contracts` na CI:**
   - Os `*FromPactBrokerCDCIT` são excluídos do `maven-failsafe-plugin` no `mvnw -B clean verify` (que corre sem depender do Broker).
   - Na etapa `Contracts` de [service-pipeline.groovy](../../../ci/service-pipeline.groovy), o pipeline:
     1. Publica `target/pacts/*.json` via `pactfoundation/pact-cli:1.5.0.5` com `--consumer-app-version ${COMMIT_SHA} --branch ${branch}`.
     2. Corre `mvnw -B failsafe:integration-test failsafe:verify -Dit.test=*FromPactBrokerCDCIT -Dpact.verifier.publishResults=true -Dpact.provider.version=${COMMIT_SHA} -Dpact.provider.branch=${branch}`.
   - Seletores configurados nos fornecedores: `mainBranch()` + `deployedOrReleased()`, com `enablePendingPacts=true`.

---

## 3. Matriz Completa de Contratos (Estado em `2026-12-28`)

Na tabela, **A → B** significa *A consome mensagens fornecidas por B*.

| # | *Pact* (Consumidor → Fornecedor) | Interações (`eventType` · `routingKey`) | Teste Consumidor | Verificação Fornecedor | Estado no Broker |
|---:|---|---|---|---|---|
| 1 | `lms-books-query` → `lms-books` | `BOOK_CREATED`, `BOOK_UPDATED`, `AuthorCreated`, `AuthorUpdated`, `BookCopyAdded`, `BookCopyStatusChanged`, `BookCopyMarkedLost` (7 eventos de catálogo) e `FeatureReleaseChanged` (*release* Beta, `#51`) | `lms-books`: `BooksCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` | ✅ **Verificado (8/8 OK)** no `lms-books-ci` #11 |
| 2 | `lms-books` → `lms-books-query` | `CatalogSnapshotRequested` (`books.catalog.snapshot.requested`) | `lms-books`: `SnapshotRequestCDCDefinitionTest` | `lms-books`: `QueryProducerFromPactBrokerCDCIT` | ✅ **Verificado (1/1 OK)** |
| 3 | `lms-books` → `lms-readers` | `GenreConsolidationReadersUpdated` (`readers.genre.consolidation.updated`), `GenreConsolidationReadersFailed` (`readers.genre.consolidation.failed`) | `lms-books`: `ReadersRepliesCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` | ✅ **Verificado (2/2 OK)** |
| 4 | `lms-readers` → `lms-books` | `GenreConsolidationRequested` (`books.genre.consolidation.requested`), `GenreConsolidationCancelled` (`books.genre.consolidation.cancelled`) | `lms-readers`: `BooksEventsCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` | ✅ **Verificado (2/2 OK)** |
| 5 | `lms-readers` → `lms-authnusers` | `UserUpdated` (`users.user.updated`), `UserAccountDisabled` (`users.account.disabled`), `UserAccountDisableFailed` (`users.account.disable.failed`) | `lms-readers`: `UsersEventsCDCDefinitionTest` | `lms-authnusers`: `UsersProducerFromPactBrokerCDCIT` | ✅ **Verificado (3/3 OK)**, mais 9 interações REST ([secção 3.2](#32-contrato-rest-entre-lms-readers-e-lms-authnusers)) |
| 6 | `lms-authnusers` → `lms-readers` | `ReaderClosureCancelled` (`readers.reader.closure.cancelled`) | `lms-authnusers`: `ReadersSagaEventsCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` | ✅ **Verificado (1/1 OK)** |
| 7 | `lms-books` → `lms-lendings` | `BookCopyLossReported`, `BookCopyLossCancelled`, `LendingCreated`, `LendingReturned` | `lms-books`: `LendingsEventsCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` | ✅ **Verificado (4/4 OK)** no `lms-lendings-ci` #1 |
| 8 | `lms-readers` → `lms-lendings` | `LendingCreated`, `LendingRenewed`, `LendingReturned`, `LendingOverdue`, `ReaderLoansVerified`, `ReaderHasActiveLoans`, `BookCopyLossReported`, `BookCopyLossCancelled` | `lms-readers`: `LendingsEventsCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` | ✅ **Verificado (8/8 OK)** no ensaio com os 4 serviços; no `lms-lendings-ci` #1, os 6 anteriores à RF2 |
| 9 | `lms-authnusers` → `lms-lendings` | `ReaderLoansVerified` (`lendings.reader.loans.verified`) | `lms-authnusers`: `LendingsSagaEventsCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` | ✅ **Verificado (1/1 OK)** no `lms-lendings-ci` #1 |
| 10 | `lms-lendings` → `lms-books` | `BOOK_CREATED`, `BOOK_UPDATED`, `BookCopyAdded`, `BookCopyStatusChanged`, `BookCopyMarkedLost`, `BookCopyMarkLostFailed` | `lms-lendings`: `BooksEventsCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` | ✅ **Verificado (6/6 OK)** no ensaio com os 4 serviços |
| 11 | `lms-lendings` → `lms-readers` | `ReaderRegistered`, `ReaderUpdated`, `ReaderBlocked`, `ReaderBlockFailed`, `ReaderClosureRequested`, `ReaderMembershipClosed`, `ReaderClosureCancelled` | `lms-lendings`: `ReadersEventsCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` | ✅ **Verificado (7/7 OK)** no ensaio com os 4 serviços |

**Ensaio com os 4 serviços (`2026-12-28`):** 11 *pacts* e 43 interações verificadas num Pact Broker temporário local, sem falhas (fornecedor `lms-books` 17 com o lado *query*, `lms-lendings` 13, `lms-readers` 10, `lms-authnusers` 3). Inclui os 3 eventos da RF2 que o `lms-lendings` consome e que faltavam no *pact* 11. Repetido pela CI a `2026-12-30` (secção 4.5).

### 3.1 Contratos das estatísticas e sugestões

As estatísticas do P1 passaram para o lado *query* do `lms-books` ([decisão](../../ARQSOFT/system-to-be/functional-requirements/p1-capacidades.md#2-estatísticas-e-sugestões)), o que acrescentou 4 *pacts* e uma interação ao *pact* 1:

| # | *Pact* (Consumidor → Fornecedor) | Interações | Teste Consumidor | Verificação Fornecedor |
|---:|---|---|---|---|
| 1 | `lms-books-query` → `lms-books` | + `GenreConsolidated` | `lms-books`: `LibraryActivityCDCDefinitionTest` | `BooksProducerFromPactBrokerCDCIT` |
| 12 | `lms-books-query` → `lms-lendings` | `LendingCreated`, `LendingReturned`, `LendingHistorySnapshot` | `lms-books`: `LibraryActivityCDCDefinitionTest` | `LendingsProducerFromPactBrokerCDCIT` |
| 13 | `lms-books-query` → `lms-readers` | `ReaderRegistered`, `ReaderUpdated` (com `interests` e `version`) | `lms-books`: `LibraryActivityCDCDefinitionTest` | `ReadersProducerFromPactBrokerCDCIT` |
| 14 | `lms-lendings` → `lms-books-query` | `LibrarySnapshotRequested` | `lms-lendings`: `LibrarySnapshotCDCDefinitionTest` | `lms-books`: `QueryProducerFromPactBrokerCDCIT` |
| 15 | `lms-readers` → `lms-books-query` | `LibrarySnapshotRequested` | `lms-readers`: `LibrarySnapshotCDCDefinitionTest` | `lms-books`: `QueryProducerFromPactBrokerCDCIT` |

**Ensaio de `2026-12-29`:** os 15 *pacts* (51 interações) verificados sem falhas num Pact Broker temporário local, com `enablePending=false` (fornecedor `lms-books` 20 com o lado *query*, `lms-lendings` 16, `lms-readers` 12, `lms-authnusers` 3). Repetido pela etapa `Contracts` do Jenkins a `2026-12-30`, com o mesmo resultado (secção 4.5). Todos os eventos publicados têm agora um consumidor com *pact*.

### 3.2 Contrato REST entre `lms-readers` e `lms-authnusers`

É a única chamada síncrona entre os serviços ([`TM-06`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md)): o `AuthnUsersAccountClient` abre e altera a conta de acesso do leitor. As 9 interações HTTP juntam-se aos 3 eventos do *pact* 5, por isso o *pipeline* e o `can-i-deploy` não mudaram.

| Pedido | Interações (resposta esperada) |
|---|---|
| `POST /api/public/register` | conta nova (2xx), password inválida (`400` com o motivo em `details[0]`), *username* existente (`409`, com a password certa e com outra) |
| `POST /api/public/login` | credenciais certas (2xx com o JWT no cabeçalho `Authorization`), password errada (`401`) |
| `PATCH /api/users/me` | alteração da conta (2xx), *username* ocupado (`409`), *token* inválido (`401`) |

- **Consumidor (`lms-readers`, `UsersAccountsCDCDefinitionTest`):** o cliente real faz os pedidos ao servidor de *mock* do Pact. O contrato só exige o que o cliente lê: estado, *token* e motivo do `400`.
- **Fornecedor (`lms-authnusers`, `UsersProducerFromPactBrokerCDCIT`):** os pedidos são repetidos contra a aplicação a correr, com H2 e sem RabbitMQ. Os *provider states* preparam as contas e devolvem um *token* válido, que substitui o do exemplo.
- **Ensaio local (`2026-12-30`, Broker temporário):** 12/12 interações verificadas. Mudar no `AuthApi` o nome do cabeçalho do *token* fez falhar 3 das 12 com `BUILD FAILURE`: o login (`Expected a header 'Authorization' but was missing`) e os dois pedidos que usam esse *token*.
- **Jenkins do Daniel (`2026-12-30`, *branch* `main`, *commit* `5a4deb8`):** o `lms-readers-ci` #5 publicou o *pact* e o `lms-authnusers-ci` #4 verificou as 12 interações, sem falhas ([log](evidence/contracts-ci-rest.txt)). Com estas 9, os 15 *pacts* passam das 51 interações da secção 4.5 (*commit* `ae135ab`) para 60.

---

## 4. Evidências Reproduzíveis (Execução de `2026-12-27`)

### 4.1 Ambiente e Comandos de Reprodução

A partir de `Projeto_2/`, *branch* `main`. Versões publicadas e verificadas no Broker: `lms-readers` e `lms-authnusers` em `c95c8b360b737dbe626df89a408839d1b76dd145` (commit que contém estes contratos); `lms-books` e `lms-books-query` em `3dd2b435fb20d7df435aad59e9a7eab54ae96142` (sem alterações desde então). Em cada comando, `$SHA` é a versão do respetivo serviço:

```bash
# 1. Subir Pact Broker local e criar ambientes (development, staging, production)
docker compose -p pact-broker -f infra/PactDockerCompose.yml up -d --wait
./infra/pact/create-environments.sh

# 2. Gerar os pacts e correr toda a suite (unitários, PITest, integração, SpotBugs)
(cd services/lms-readers    && ./mvnw -B clean verify)
(cd services/lms-authnusers && ./mvnw -B clean verify)

# 3. Publicar pacts no Broker (mesmo comando usado em ci/service-pipeline.groovy)
docker run --rm --add-host=host.docker.internal:host-gateway \
  -e PACT_BROKER_BASE_URL=http://host.docker.internal:9292 \
  -e PACT_BROKER_USERNAME=admin -e PACT_BROKER_PASSWORD=admin \
  -v "$(pwd)/services/<serviço>/target/pacts:/pacts" \
  pactfoundation/pact-cli:1.5.0.5 \
  pact-broker publish /pacts --consumer-app-version "$SHA" --branch main

# 4. Verificar cada fornecedor contra o Broker (publicando resultados)
./mvnw -B failsafe:integration-test failsafe:verify \
  -Dit.test=<Provider>FromPactBrokerCDCIT \
  -Dpact.verifier.publishResults=true \
  -Dpact.provider.version="$SHA" -Dpact.provider.branch=main
```

### 4.2 Resultados de Verificação (Caminho Feliz + *Pending Pacts*)

- **`lms-books` (`BooksProducerFromPactBrokerCDCIT` + `QueryProducerFromPactBrokerCDCIT`):** `Tests run: 10, Failures: 0, Errors: 0` — verificou `lms-books-query → lms-books` (7), **`lms-readers → lms-books` (2)** e `lms-books → lms-books-query` (1), todos com `has a matching body (OK)` e `has matching metadata (OK)`.
- **`lms-readers` (`ReadersProducerFromPactBrokerCDCIT`):** `Tests run: 3, Failures: 0, Errors: 0` — verificou **`lms-books → lms-readers` (2/2 OK)** e avaliou `lms-authnusers → lms-readers` (`a ReaderClosureCancelled event`) em estado **`[PENDING]`** (publicou `Failed` sem quebrar o build do fornecedor, transferindo o bloqueio para o `can-i-deploy`).
- **`lms-authnusers` (`UsersProducerFromPactBrokerCDCIT`):** `Tests run: 1, Failures: 0, Errors: 0` — verificou **`lms-readers → lms-authnusers` (`a UserUpdated event`, 1/1 OK)** com corpo e metadados (`routingKey = users.user.updated`) conformes.
- **Defeito real detetado no ensaio:** ao invocar diretamente `failsafe:integration-test` fora do ciclo de vida Maven (exatamente como faz a etapa `Contracts` do Jenkins), o `lms-readers` falhou inicialmente com `Error: could not open '{argLine}'` porque o `pom.xml` usava `<argLine>@{argLine}</argLine>` sem definir `<argLine/>` nas propriedades quando o `jacoco:prepare-agent-integration` não corria antes. Corrigido em `services/lms-readers/pom.xml` (`<argLine/>`).

### 4.3 Ensaios de `can-i-deploy` e `record-deployment`

Após `record-deployment` dos 4 *pacticipants* (`lms-books`, `lms-books-query`, `lms-readers`, `lms-authnusers`) no ambiente `development` — **atualizado em `2026-12-28` após implementação da RF2 (`#38`, versão local `1e40a89921789e3a56233e09171b44efc4031d21-rf2`)**:

| Cenário | Comando (`pact-broker can-i-deploy ... --to-environment development`) | Resultado | Interpretação |
|---|---|---|---|
| **1. `lms-books` + `lms-books-query`** | `--pacticipant lms-books --version $SHA --pacticipant lms-books-query --version $SHA --ignore lms-lendings` | **ACEITE** (`exit 0`, `Computer says yes \o/`) | Os 4 contratos mútuos (`books ↔ books-query` e `books ↔ readers`) estão todos verificados e verdes. |
| **2. `lms-readers`** | `--pacticipant lms-readers --version $SHA --ignore lms-lendings` | **ACEITE** (`exit 0`, `Computer says yes \o/`) | Com `ReaderClosureCancelled` verificado na `#38`, todos os 4 contratos mútuos (`books ↔ readers` e **`readers ↔ authnusers`**) estão verdes. |
| **3. `lms-authnusers`** | `--pacticipant lms-authnusers --version $SHA --ignore lms-lendings` | **ACEITE** (`exit 0`, `Computer says yes \o/`) | Ambos os contratos mútuos (`readers ↔ authnusers`, 3+1 interações) estão verificados e verdes — **desbloqueia o *gate* do Serviço B na `#44`**. |

*(Histórico `2026-12-27`, antes da `#38`: os cenários 2 e 3 falhavam com `exit 1` porque `lms-authnusers → lms-readers` (`ReaderClosureCancelled`) ainda estava `[PENDING]`.)*

### 4.4 Demonstração de Incompatibilidades *Breaking* a Bloquear a CI

Como `lms-books → lms-readers` e `lms-readers → lms-authnusers` já têm verificação bem-sucedida publicada na *branch* `main` (e *deployment* registado em `development`), deixam de ser *pending*. Qualquer alteração *breaking* no fornecedor faz falhar a etapa `Contracts` **antes** das etapas `Container Image` e `Publish Image`.

Foram executados e verificados dois cenários controlados distintos (com `-Dpact.verifier.publishResults=false` e revertidos de imediato):

#### Caso A — Alteração *breaking* no *payload* (`lms-readers`)
- **Alteração induzida:** renomeação do campo `updatedReadersCount` para `readersUpdated` em `ReaderDomainEventsConsumer.enqueueGenreResult(...)`.
- **Resultado (`ReadersProducerFromPactBrokerCDCIT`):** **`BUILD FAILURE` (`exit 1`)**:
  ```text
  Notices:
    2) This pact has previously been successfully verified by a version of lms-readers from branch 'main'.
       If this verification fails, it will fail the build.

  Failures:
  1) a GenreConsolidationReadersUpdated event: generates a message which has a matching body
      1.1) body: $.payload Actual map is missing the following keys: updatedReadersCount
  ```
- **Nota relevante:** na mesma execução, `lms-authnusers → lms-readers` continuou reportado como `Pending Failure` (não bloqueante para o fornecedor), enquanto a regressão sobre o contrato já verificado com `lms-books` falhou o *build*.

#### Caso B — Alteração *breaking* na `routingKey` (`lms-authnusers`)
- **Alteração induzida:** alteração de `lms.rabbitmq.routing-keys.user-updated` de `users.user.updated` para `users.user.changed` em `RabbitmqProperties.java`.
- **Resultado (`UsersProducerFromPactBrokerCDCIT`):** **`BUILD FAILURE` (`exit 1`)**:
  ```text
  a UserUpdated event
    generates a message which
      has a matching body (OK)
      includes message metadata
        "routingKey" with value "users.user.changed" (FAILED)

  Failures:
  1) a UserUpdated event: generates a message which
      1.1) metadata: Expected 'users.user.changed' (String) to be equal to 'users.user.updated' (String)
  ```
- **Significado arquitetural:** o corpo JSON estava 100% válido, mas a alteração da *routing key* teria impedido a entrega do evento na fila `lms.readers.users.queue`. A inclusão da `routingKey` nos metadados Pact evitou uma falha silenciosa em produção.

### 4.5 Verificação e Bloqueio na CI (Jenkins, `2026-12-30`)

Os quatro jobs `lms-<serviço>-ci` correram no Jenkins local do Daniel, com um Pact Broker criado de raiz por `infra/PactDockerCompose.yml`. A numeração dos *builds* desta secção é a desse Jenkins; a das restantes secções (ex.: `lms-lendings-ci` #1 da matriz) é a do Jenkins do Rafael.

**Sucesso (*branch* `main`, *commit* `ae135ab`):** os 15 *pacts* e as 51 interações ficaram verificados no Broker, sem falhas ([log](evidence/contracts-ci-passing.txt)).

| *Build* | *Pacts* publicados | Interações verificadas como fornecedor | Resultado |
|---|---:|---:|---|
| `lms-readers-ci` #1 | 4 | 12 | ✅ `SUCCESS` |
| `lms-authnusers-ci` #2 | 2 | 3 | ✅ `SUCCESS` |
| `lms-books-ci` #3 | 6 | 20 (com o lado *query*) | ✅ `SUCCESS` |
| `lms-lendings-ci` #2 | 3 | 16 | ✅ `SUCCESS` |

**Contrato incompatível (*branch* `demo/cdc-breaking`, *commit* `fbcbd72`):** é o Caso A da secção 4.4, agora pelo *pipeline* completo. O `lms-readers-ci` #2 terminou em `FAILURE` ([log](evidence/contracts-ci-breaking.txt)):

| Etapa | Resultado |
|---|---|
| Build, Test & Analyse | ✅ 101 testes unitários e 30 de integração, sem falhas: nenhum teste do próprio serviço deteta a alteração |
| Contracts | ❌ 11 de 12 interações corretas; falha `GenreConsolidationReadersUpdated`, consumida pelo `lms-books` |
| Container Image, Publish Image | ⏭️ Saltadas: não chega a existir imagem para instalar |

```text
a GenreConsolidationReadersUpdated event
  generates a message which
    has a matching body (FAILED)
    has matching metadata (OK)

1.1) body: $.payload Actual map is missing the following keys: updatedReadersCount
```

O bloqueio funciona num *branch* novo porque o *pact* já tinha sido verificado com sucesso na `main` (`lms-readers-ci` #1) antes de o *branch* existir; se não tivesse, ficava *pending* e o *build* passava. O *branch* fica no repositório para repetir a demonstração e nunca é integrado na `main`.

**Ordem num Broker vazio:** o único consumidor do `lms-authnusers` é o `lms-readers`. Enquanto este não publicar, a etapa `Contracts` do `lms-authnusers` falha com `NoPactsFoundException`, como aconteceu na primeira tentativa. A ordem que resulta é `lms-books`, `lms-lendings`, `lms-readers`, `lms-authnusers` e, de novo, `lms-books` e `lms-lendings`, para verificarem os *pacts* publicados depois deles.

### 4.6 Recusa Verdadeira do `can-i-deploy` na Promoção (`2026-12-30`)

As falhas das secções 4.4 e 4.5 foram provocadas. Esta não: aconteceu na promoção automática do `lms-books`, no Jenkins do Rafael ([promotion](promotion.md#4-resultados), *builds* do `lms-books-cd`).

| Passo | O que aconteceu | Registo |
|---|---|---|
| Causa | O `lms-books` `2976eaf` passou a exigir o `occurredAt` do `LendingCreated`. O `lms-lendings` instalado (`37c7cdf`) já o envia, mas nunca tinha verificado esse contrato | — |
| Recusa | O CI passou, e o `lms-books-cd` #6 parou em Dev antes de instalar: `lms-books → lms-lendings` sem resultado, as outras 9 relações verificadas. O #7, igual, deu o mesmo | [#6](evidence/jenkins/lms-books-cd-6/promotion.md) |
| Correção | Atualizar primeiro o fornecedor: `lms-lendings` novo em produção | [`lms-environments` #3](evidence/jenkins/lms-environments-3/console.txt) |
| Repetição | A mesma imagem do `lms-books` foi aceite nos três ambientes (`lms-books-cd` #8) | [#8](evidence/jenkins/lms-books-cd-8/promotion.md) |

```text
Computer says no ¯\_(ツ)_/¯
CONSUMER        | C.VERSION  | PROVIDER        | P.VERSION  | SUCCESS? | RESULT#
lms-books       | 2976eaf... | lms-lendings    | ???        | ???      |
```

- **O *gate* recusa o que não está provado, e não só o que está errado.** As duas versões eram de facto compatíveis. O custo foi uma promoção adiada; o erro contrário teria chegado a produção.
- **Publicar um fornecedor novo no CI não chega:** a comparação é com a versão instalada em cada ambiente.
- **Regra de ordem:** quando um consumidor passa a exigir mais, o fornecedor é instalado primeiro.

---

## 5. Análise Crítica (Abrangência, Evolução, Limitações e Melhorias)

### 5.1 Abrangência e Evolução de Esquemas
- **Estratégia *non-breaking* (*Expand-and-Contract* + *Tolerant Reader*):** os consumidores validam apenas o subconjunto mínimo de campos de que dependem (`FAIL_ON_UNKNOWN_PROPERTIES = false`). Assim, um fornecedor pode adicionar campos opcionais (ex.: `previousUsername` em `UserUpdated`, `copyId` em `LendingCreated`) sem quebrar nenhum contrato existente. Alterações incompatíveis (remover/renomear campos ou mudar *routing keys*) são apanhadas antes de existir imagem Docker; quando necessárias, exigem introdução aditiva prévia ou incremento de `eventVersion` com dupla publicação temporária.
- **Gestão de versões por commit SHA + `can-i-deploy`:** ligar cada *pact* e cada verificação ao `COMMIT_SHA` e ao ambiente (`record-deployment`) garante que um fornecedor verifica não só o `main` dos consumidores, mas também **todas as versões atualmente em execução em `development`, `staging` e `production`** (`deployedOrReleased`). Isto evita que um serviço novo quebre consumidores mais antigos ainda em produção durante *rollouts* assíncronos.
- **Interação HTTP `lms-readers → lms-authnusers` (`TM-06`):** coberta desde `2026-12-30` ([secção 3.2](#32-contrato-rest-entre-lms-readers-e-lms-authnusers)). Fica no mesmo *pacticipant* dos eventos, com o alvo escolhido por interação (`HttpTestTarget` ou `MessageTestTarget`): há um só resultado por versão do `lms-authnusers`, e o `can-i-deploy` bloqueia tanto por um evento como por um pedido REST. O custo é a verificação passar a arrancar a aplicação.

### 5.2 Limitações Reconhecidas dos CDC
1. **Não validam semântica distribuída nem ordenação:** um *pact* confirma formato, tipos e *routing key* de mensagens isoladas, mas não testa *race conditions*, entrega fora de ordem, *timeouts* de Saga nem compensações multi-passo — razão pela qual os CDC complementam, e não substituem, testes de integração de Saga (`GenreConsolidationIT`, `ReaderClosureSagaIT`, `ReaderResilienceIT`) e *smoke tests* pós-deploy (`#46`).
2. **Não testam a topologia RabbitMQ real:** o teste de fornecedor captura a linha da `Outbox` (`OutboxCapture`) e não publica num *broker* RabbitMQ real; um erro de declaração de *exchange*/binding/DLQ no `RabbitmqConfig` só é detetado em testes de integração/ambiente.
3. **Acoplamento ao texto da descrição da interação:** a correspondência por `"a(n) <eventType> event"` exige disciplina entre equipas; um erro tipográfico na descrição faz o consumidor publicar um *pact* que nunca casa com o método `@PactVerifyProvider`.

### 5.3 Melhorias Fundamentadas
1. **Webhooks no Pact Broker:** configurar um *webhook* `contract_requiring_verification_published` para disparar automaticamente o job CI do fornecedor quando um consumidor altera um *pact*, reduzindo o tempo até à atualização da matriz de `can-i-deploy`. Podia ter evitado a recusa da secção 4.6: o evento pede a verificação também às versões instaladas, e não só à `main`.
2. **Ligar `can-i-deploy` e `record-deployment` aos pipelines de CD (`#44`):** feito em [promotion](promotion.md), antes e depois de cada *deploy* em `development → staging → production`. No ensaio, o *gate* recusou o `lms-authnusers` `c0c29b8` porque nenhuma versão publicada do `lms-readers` emitia ainda `ReaderClosureCancelled`; os *builds* de CI com a RF2 (`#38`) resolveram-no. Em uso real já recusou uma versão do `lms-books` ([secção 4.6](#46-recusa-verdadeira-do-can-i-deploy-na-promoção-2026-12-30)).
3. **Contrato para o conteúdo do JWT:** o *pact* REST garante que o login devolve um *token* com a forma de um JWT, mas não que traz o *claim* `roles` que o `lms-readers` lê, porque o conteúdo vai codificado. Hoje só os testes de cada serviço o cobrem.
4. **Esvaziar `PACT_CAN_I_DEPLOY_IGNORE`:** feito. Com os quatro serviços instalados, a promoção corre o `can-i-deploy` sem ignorar nenhum (`lms-books-cd` #6 e #8).
