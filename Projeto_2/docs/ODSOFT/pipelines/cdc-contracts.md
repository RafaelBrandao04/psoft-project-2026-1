# Contratos Orientados pelo Consumidor (CDC / Pact) e Verificação na CI

> **Issue:** `ISSUE-12` ([#41](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/41)) · **Coordenação:** Daniel Silva (`1231046`)  
> **Critérios:** `ODSOFT 1.4` *(60% de C1)* + `ARQSOFT 2.3` (`ASR-COMPAT`)  
> **Documentos relacionados:** [domain-events-catalog.md](../../ARQSOFT/system-to-be/domain-events-catalog.md#4-alinhamento-com-os-contratos-cdc--pact-issue-12) · [ci-pipelines.md](ci-pipelines.md#contratos-pact-broker) · [service-pipeline.groovy](../../../ci/service-pipeline.groovy)

---

## 1. Autoria e Âmbito por Microserviço

| Microserviço / Componente | Responsável | Contributo CDC | Estado (`2026-12-27`) |
|---|---|---|---|
| `lms-books` (`lms-books` + `lms-books-query`) | **Rafael Brandão** (`1220879`) | 4 *pacts* consumidor + verificadores de fornecedor (`BooksMessageProviders`, `QueryMessageProviders`, `*FromPactBrokerCDCIT`); etapa `Contracts` e `canIDeploy`/`recordDeployment` em `ci/service-pipeline.groovy` e `infra/pact/create-environments.sh` | ✅ Concluído e verificado no Broker |
| `lms-readers` | **Daniel Silva** (`1231046`) | 3 *pacts* consumidor (`lms-readers → lms-books`, `lms-readers → lms-authnusers`, `lms-readers → lms-lendings`) + verificador de fornecedor (`ReadersMessageProviders`, `ReadersProducerFromPactBrokerCDCIT`) | 🟡 Eventos atuais verificados; falta apenas RF2 (`#38`) |
| `lms-authnusers` | **Daniel Silva** (`1231046`) | 2 *pacts* consumidor (`lms-authnusers → lms-lendings`, `lms-authnusers → lms-readers`) + verificador de fornecedor (`UsersMessageProviders`, `UsersProducerFromPactBrokerCDCIT`) | ✅ Concluído e verificado no Broker |
| Coordenação Pact Broker, falhas *breaking* e análise crítica | **Daniel Silva** (`1231046`) | Validação cruzada dos 3 serviços no Pact Broker, ensaios de `can-i-deploy`/`record-deployment`, demonstração de 2 falhas *breaking* a bloquear a etapa `Contracts`, análise crítica | ✅ Concluído |
| `lms-lendings` | **Gonçalo Neto** (`1260529`) | Verificação dos *pacts* já publicados contra `lms-lendings` + *pacts* consumidor de `lms-lendings` (`#39`/`#40`) | 🔴 Aguarda criação de `lms-lendings` |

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

## 3. Matriz Completa de Contratos (Estado em `2026-12-27`)

Na tabela, **A → B** significa *A consome mensagens fornecidas por B*.

| # | *Pact* (Consumidor → Fornecedor) | Interações (`eventType` · `routingKey`) | Teste Consumidor | Verificação Fornecedor | Estado no Broker |
|---:|---|---|---|---|---|
| 1 | `lms-books-query` → `lms-books` | `BOOK_CREATED`, `BOOK_UPDATED`, `AuthorCreated`, `AuthorUpdated`, `BookCopyAdded`, `BookCopyStatusChanged`, `BookCopyMarkedLost` (7 eventos de catálogo) e `FeatureReleaseChanged` (*release* Beta, `#51`) | `lms-books`: `BooksCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` | ✅ **Verificado (7/7 OK)**; o 8.º evento está verificado no `verify` local e chega ao Broker no próximo `lms-books-ci` |
| 2 | `lms-books` → `lms-books-query` | `CatalogSnapshotRequested` (`books.catalog.snapshot.requested`) | `lms-books`: `SnapshotRequestCDCDefinitionTest` | `lms-books`: `QueryProducerFromPactBrokerCDCIT` | ✅ **Verificado (1/1 OK)** |
| 3 | `lms-books` → `lms-readers` | `GenreConsolidationReadersUpdated` (`readers.genre.consolidation.updated`), `GenreConsolidationReadersFailed` (`readers.genre.consolidation.failed`) | `lms-books`: `ReadersRepliesCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` | ✅ **Verificado (2/2 OK)** |
| 4 | `lms-readers` → `lms-books` | `GenreConsolidationRequested` (`books.genre.consolidation.requested`), `GenreConsolidationCancelled` (`books.genre.consolidation.cancelled`) | `lms-readers`: `BooksEventsCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` | ✅ **Verificado (2/2 OK)** |
| 5 | `lms-readers` → `lms-authnusers` | `UserUpdated` (`users.user.updated`) | `lms-readers`: `UsersEventsCDCDefinitionTest` | `lms-authnusers`: `UsersProducerFromPactBrokerCDCIT` | ✅ **Verificado (1/1 OK)** |
| 6 | `lms-authnusers` → `lms-readers` | `ReaderClosureCancelled` (`readers.reader.closure.cancelled`) | `lms-authnusers`: `ReadersSagaEventsCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` | 🟡 **Publicado (`[PENDING]`)** — aguarda iniciador RF2 em `lms-readers` (`#38`) |
| 7 | `lms-books` → `lms-lendings` | `BookCopyLossReported`, `BookCopyLossCancelled`, `LendingCreated`, `LendingReturned` | `lms-books`: `LendingsEventsCDCDefinitionTest` | `lms-lendings` (`#39`) | 🟡 **Publicado** — aguarda criação de `lms-lendings` |
| 8 | `lms-readers` → `lms-lendings` | `LendingCreated`, `LendingRenewed`, `LendingReturned`, `LendingOverdue`, `BookCopyLossReported`, `BookCopyLossCancelled` | `lms-readers`: `LendingsEventsCDCDefinitionTest` | `lms-lendings` (`#39`) | 🟡 **Publicado** — aguarda criação de `lms-lendings` |
| 9 | `lms-authnusers` → `lms-lendings` | `ReaderLoansVerified` (`lendings.reader.loans.verified`) | `lms-authnusers`: `LendingsSagaEventsCDCDefinitionTest` | `lms-lendings` (`#39`) | 🟡 **Publicado** — aguarda criação de `lms-lendings` |

Além dos 5 contratos já verificados no Broker (total de **13 interações verificadas com sucesso entre 4 *pacticipants***), os fornecedores já expõem prontos para futuros consumidores:
- `lms-books` (`BooksMessageProviders`): `BookCopyMarkLostFailed`, `GenreConsolidated`.
- `lms-readers` (`ReadersMessageProviders`): `ReaderRegistered`, `ReaderUpdated`, `ReaderBlocked`, `ReaderBlockFailed`.
- `lms-authnusers` (`UsersMessageProviders`): `UserAccountDisabled`, `UserAccountDisableFailed`.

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

Após `record-deployment` dos 4 *pacticipants* (`lms-books`, `lms-books-query`, `lms-readers`, `lms-authnusers`) no ambiente `development`:

| Cenário | Comando (`pact-broker can-i-deploy ... --to-environment development`) | Resultado | Interpretação |
|---|---|---|---|
| **1. `lms-books` + `lms-books-query` (sem ignorar `lms-readers`)** | `--pacticipant lms-books --version $SHA --pacticipant lms-books-query --version $SHA --ignore lms-lendings` | **ACEITE** (`exit 0`, `Computer says yes \o/`) | Os 4 contratos mútuos (`books ↔ books-query` e **`books ↔ readers`**) estão todos verificados e verdes. **`lms-readers` já não precisa de figurar em `PACT_CAN_I_DEPLOY_IGNORE`**. |
| **2. `lms-readers` (ignorando apenas `lms-lendings`)** | `--pacticipant lms-readers --version $SHA --ignore lms-lendings` | **RECUSADO** (`exit 1`, `Computer says no`) | Embora `books ↔ readers` e `readers → authnusers` estejam `true`, o contrato `lms-authnusers → lms-readers` (`ReaderClosureCancelled`, `#38`) está `false` — o *gate* impede promover um fornecedor que ainda não satisfaz um consumidor implantado. |
| **3. `lms-authnusers` (ignorando apenas `lms-lendings`)** | `--pacticipant lms-authnusers --version $SHA --ignore lms-lendings` | **RECUSADO** (`exit 1`) | Antes de o `lms-readers` estar em `development`, por não haver nenhuma versão implantada dele. Depois do `record-deployment`, continua recusado pelo mesmo contrato do cenário 2 (`ReaderClosureCancelled`), agora visto do lado do consumidor. Só fica verde com a `#38`, de que depende o *gate* do Serviço B na `#44`. |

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

---

## 5. Análise Crítica (Abrangência, Evolução, Limitações e Melhorias)

### 5.1 Abrangência e Evolução de Esquemas
- **Estratégia *non-breaking* (*Expand-and-Contract* + *Tolerant Reader*):** os consumidores validam apenas o subconjunto mínimo de campos de que dependem (`FAIL_ON_UNKNOWN_PROPERTIES = false`). Assim, um fornecedor pode adicionar campos opcionais (ex.: `previousUsername` em `UserUpdated`, `copyId` em `LendingCreated`) sem quebrar nenhum contrato existente. Alterações incompatíveis (remover/renomear campos ou mudar *routing keys*) são apanhadas antes de existir imagem Docker; quando necessárias, exigem introdução aditiva prévia ou incremento de `eventVersion` com dupla publicação temporária.
- **Gestão de versões por commit SHA + `can-i-deploy`:** ligar cada *pact* e cada verificação ao `COMMIT_SHA` e ao ambiente (`record-deployment`) garante que um fornecedor verifica não só o `main` dos consumidores, mas também **todas as versões atualmente em execução em `development`, `staging` e `production`** (`deployedOrReleased`). Isto evita que um serviço novo quebre consumidores mais antigos ainda em produção durante *rollouts* assíncronos.
- **Interação HTTP `lms-readers → lms-authnusers` (`TM-06`):** a criação/atualização de conta (`AuthnUsersAccountClient` → `POST /api/public/register`, `POST /api/public/login`, `PATCH /api/users/me`) é hoje validada por testes de cliente (`AuthnUsersAccountClientTest`) e testes de ciclo de vida em `lms-authnusers` (`AccountLifecycleTest`), não por Pact HTTP. A decisão de manter o `provider` `lms-authnusers` focado em contratos assíncronos evita misturar `MessageTestTarget` e `HttpTestTarget` no mesmo *pacticipant*, ficando registada como melhoria futura (ex.: *pacticipant* `lms-authnusers-http` ou seleção dinâmica de alvo no verificador).

### 5.2 Limitações Reconhecidas dos CDC
1. **Não validam semântica distribuída nem ordenação:** um *pact* confirma formato, tipos e *routing key* de mensagens isoladas, mas não testa *race conditions*, entrega fora de ordem, *timeouts* de Saga nem compensações multi-passo — razão pela qual os CDC complementam, e não substituem, testes de integração de Saga (`GenreConsolidationIT`, `ReaderResilienceIT`) e *smoke tests* pós-deploy (`#46`).
2. **Não testam a topologia RabbitMQ real:** o teste de fornecedor captura a linha da `Outbox` (`OutboxCapture`) e não publica num *broker* RabbitMQ real; um erro de declaração de *exchange*/binding/DLQ no `RabbitmqConfig` só é detetado em testes de integração/ambiente.
3. **Acoplamento ao texto da descrição da interação:** a correspondência por `"a(n) <eventType> event"` exige disciplina entre equipas; um erro tipográfico na descrição faz o consumidor publicar um *pact* que nunca casa com o método `@PactVerifyProvider`.
4. **Cobertura ainda parcial até `lms-lendings` e RF2:** os 3 *pacts* cujo fornecedor é `lms-lendings` (`books`, `readers`, `authnusers`) e o contrato RF2 `authnusers → readers` estão publicados no Broker mas só atingem verificação completa após `#38` (RF2) e `#39`/`#40` (`lms-lendings`).

### 5.3 Melhorias Fundamentadas
1. **Webhooks no Pact Broker:** configurar um *webhook* `contract_requiring_verification_published` para disparar automaticamente o job CI do fornecedor quando um consumidor altera um *pact*, reduzindo o tempo até à atualização da matriz de `can-i-deploy`.
2. **Ligar `can-i-deploy` e `record-deployment` aos pipelines de CD (`#44`):** o código Groovy já está implementado em `ci/service-pipeline.groovy`, faltando invocá-lo nas promoções `development → staging → production` assim que os ambientes da `#43` existirem.
3. **Alargar CDC ao contrato HTTP `lms-readers → lms-authnusers`** e adicionar os contratos de `lms-lendings` assim que `#39` entrar, eliminando completamente a variável `PACT_CAN_I_DEPLOY_IGNORE`.
