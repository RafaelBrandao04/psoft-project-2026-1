# Contratos Orientados pelo Consumidor (CDC / Pact) e Verificação na CI

> **Issue:** `ISSUE-12` ([#41](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/41)) · **Coordenação:** Daniel Silva (`1231046`)  
> **Critérios:** `ODSOFT 1.4` *(60% de C1)* + `ARQSOFT 2.3` (`ASR-COMPAT`)  
> **Documentos relacionados:** [domain-events-catalog.md](../../ARQSOFT/system-to-be/domain-events-catalog.md#4-alinhamento-com-os-contratos-cdc--pact-issue-12) · [ci-pipelines.md](ci-pipelines.md#contratos-pact-broker) · [service-pipeline.groovy](../../../ci/service-pipeline.groovy)

---

## 1. Autoria e Âmbito por Microserviço

| Microserviço / Componente | Responsável | Contributo CDC | Estado (`2027-01-02`) |
|---|---|---|---|
| `lms-books` (`lms-books` + `lms-books-query`) | **Rafael Brandão** (`1220879`) | 6 *pacts* consumidor (3 de `lms-books` e 3 de `lms-books-query`) + verificadores de fornecedor (`BooksMessageProviders`, `QueryMessageProviders`, `*FromPactBrokerCDCIT`); etapa `Contracts` e `canIDeploy`/`recordDeployment` em `ci/service-pipeline.groovy` e `infra/pact/create-environments.sh` | Concluído e verificado |
| `lms-readers` | **Daniel Silva** (`1231046`) | 4 *pacts* consumidor (`lms-readers → lms-books`, `lms-readers → lms-books-query`, `lms-readers → lms-authnusers` com eventos e REST, `lms-readers → lms-lendings`) + verificador de fornecedor (`ReadersMessageProviders`, `ReadersProducerFromPactBrokerCDCIT`), incluindo RF2 | Concluído e verificado |
| `lms-authnusers` | **Daniel Silva** (`1231046`) | 2 *pacts* consumidor (`lms-authnusers → lms-lendings`, `lms-authnusers → lms-readers`) + verificador de fornecedor (`UsersMessageProviders`, `UsersProducerFromPactBrokerCDCIT`, eventos e HTTP REST) | Concluído e verificado |
| Coordenação Pact Broker, falhas *breaking* e análise crítica | **Daniel Silva** (`1231046`) | Validação cruzada dos 4 serviços (5 *pacticipants*) no Pact Broker, ensaios de `can-i-deploy`/`record-deployment` sem `--ignore`, 3 cenários de falha *breaking* (1 a bloquear o *pipeline* Jenkins + 2 complementares arquivados) e análise crítica | Concluído |
| `lms-lendings` | **Gonçalo Neto** (`1260529`) | 3 *pacts* consumidor (`lms-lendings → lms-books`, `lms-lendings → lms-books-query`, `lms-lendings → lms-readers`) + verificador de fornecedor (`LendingsMessageProviders`, `LendingsProducerFromPactBrokerCDCIT`) | Concluído e verificado |

---

## 2. Estratégia e Convenções Adotadas

Os quatro microserviços usam **Pact V4** (`au.com.dius.pact.*:junit5:4.6.15`) sobre o envelope canónico definido em [domain-events-catalog.md](../../ARQSOFT/system-to-be/domain-events-catalog.md) para mensagens assíncronas e sobre HTTP para a única chamada síncrona entre serviços (`TM-06`):

1. **Consumidor exercita código real (*Tolerant Reader*):** cada `*CDCDefinitionTest` exige apenas os campos que o consumidor lê (`eventId`, `eventType`, `occurredAt` quando usado e os campos relevantes do `payload`), escreve `target/pacts/<consumidor>-<fornecedor>.json` e passa a mensagem gerada pelo `@RabbitListener` real (com serviços/repositórios em *mock*). No contrato REST, o `AuthnUsersAccountClient` real executa os pedidos contra o servidor de *mock* do Pact.
2. **Fornecedor verifica código real via `OutboxCapture` / aplicação:** cada `*MessageProviders` executa o serviço ou consumidor real que escreve na `Outbox` (`OutboxWriter`) e devolve o *payload* JSON serializado pelo `ObjectMapper` da aplicação com a **`routingKey` real** gravada na linha da `Outbox` (ou o `ReadModelBootstrap` no lado *query*). Não há JSON escrito à mão nos verificadores de fornecedor. No contrato REST, `UsersProducerFromPactBrokerCDCIT` repete os pedidos contra o `lms-authnusers` a correr com `@SpringBootTest`.
3. **Metadados obrigatórios (`contentType` + `routingKey`):** as filas RabbitMQ ligam-se ao *exchange* `lms.events` por *routing key*; alterar a *routing key* corta silenciosamente a entrega mesmo com o corpo JSON intacto. Incluir `routingKey` nos metadados faz a verificação falhar de imediato quando o produtor a altera.
4. **Convenção de descrição (`a(n) <eventType> event`):** todas as interações assíncronas usam `a <eventType> event` (ou `an …` antes de vogal), permitindo mapear `@PactVerifyProvider` sem acoplamento a nomes de classes de consumidores.
5. **Separação entre `verify` local e etapa `Contracts` na CI:**
   - Os `*FromPactBrokerCDCIT` são excluídos do `maven-failsafe-plugin` no `mvnw -B clean verify` (que corre sem depender do Broker).
   - Na etapa `Contracts` de [service-pipeline.groovy](../../../ci/service-pipeline.groovy), o pipeline:
     1. Publica `target/pacts/*.json` via `pactfoundation/pact-cli:1.5.0.5` com `--consumer-app-version ${COMMIT_SHA} --branch ${branch}`.
     2. Corre `mvnw -B failsafe:integration-test failsafe:verify -Dit.test=*FromPactBrokerCDCIT -Dpact.verifier.publishResults=true -Dpact.provider.version=${COMMIT_SHA} -Dpact.provider.branch=${branch}`.
   - Seletores nos fornecedores: `mainBranch()` + `deployedOrReleased()`, com `enablePendingPacts=true` por omissão (configurável por `-Dpactbroker.enablePending`).

---

## 3. Matriz Completa de Contratos (15 *Pacts*, 60 Interações)

Na tabela, **A → B** significa *A consome mensagens ou pedidos fornecidos por B*. Os 15 *pacts* somam **51 interações assíncronas** (cobrindo todas as 35 *routing keys* de domínio de `lms.events`) e **9 interações HTTP REST** (`TM-06`), num total de **60 interações**.

| # | *Pact* (Consumidor → Fornecedor) | Interações | Teste Consumidor | Verificação Fornecedor | Evidência arquivada |
|---:|---|---|---|---|:---:|
| 1 | `lms-books-query` → `lms-books` | 9 eventos: `BOOK_CREATED`, `BOOK_UPDATED`, `AuthorCreated`, `AuthorUpdated`, `BookCopyAdded`, `BookCopyStatusChanged`, `BookCopyMarkedLost`, `FeatureReleaseChanged`, `GenreConsolidated` | `lms-books`: `BooksCDCDefinitionTest`, `LibraryActivityCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` | 9/9 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 2 | `lms-books` → `lms-books-query` | 1 evento: `CatalogSnapshotRequested` | `lms-books`: `SnapshotRequestCDCDefinitionTest` | `lms-books`: `QueryProducerFromPactBrokerCDCIT` | 1/1 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 3 | `lms-books` → `lms-readers` | 2 eventos: `GenreConsolidationReadersUpdated`, `GenreConsolidationReadersFailed` | `lms-books`: `ReadersRepliesCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` | 2/2 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 4 | `lms-readers` → `lms-books` | 2 eventos: `GenreConsolidationRequested`, `GenreConsolidationCancelled` | `lms-readers`: `BooksEventsCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` | 2/2 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 5 | `lms-readers` → `lms-authnusers` | 3 eventos (`UserUpdated`, `UserAccountDisabled`, `UserAccountDisableFailed`) + **9 interações REST** ([secção 3.2](#32-contrato-rest-entre-lms-readers-e-lms-authnusers)) | `lms-readers`: `UsersEventsCDCDefinitionTest`, `UsersAccountsCDCDefinitionTest` | `lms-authnusers`: `UsersProducerFromPactBrokerCDCIT` | 12/12 OK ([CI REST](evidence/contracts-ci-rest.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 6 | `lms-authnusers` → `lms-readers` | 1 evento: `ReaderClosureCancelled` | `lms-authnusers`: `ReadersSagaEventsCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` | 1/1 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 7 | `lms-books` → `lms-lendings` | 4 eventos: `BookCopyLossReported`, `BookCopyLossCancelled`, `LendingCreated`, `LendingReturned` | `lms-books`: `LendingsEventsCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` | 4/4 OK ([CI](evidence/contracts-ci-passing.txt), [CD #8](evidence/jenkins/lms-books-cd-8/console.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 8 | `lms-readers` → `lms-lendings` | 8 eventos: `LendingCreated`, `LendingRenewed`, `LendingReturned`, `LendingOverdue`, `ReaderLoansVerified`, `ReaderHasActiveLoans`, `BookCopyLossReported`, `BookCopyLossCancelled` | `lms-readers`: `LendingsEventsCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` | 8/8 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 9 | `lms-authnusers` → `lms-lendings` | 1 evento: `ReaderLoansVerified` | `lms-authnusers`: `LendingsSagaEventsCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` | 1/1 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 10 | `lms-lendings` → `lms-books` | 6 eventos: `BOOK_CREATED`, `BOOK_UPDATED`, `BookCopyAdded`, `BookCopyStatusChanged`, `BookCopyMarkedLost`, `BookCopyMarkLostFailed` | `lms-lendings`: `BooksEventsCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` | 6/6 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 11 | `lms-lendings` → `lms-readers` | 7 eventos: `ReaderRegistered`, `ReaderUpdated`, `ReaderBlocked`, `ReaderBlockFailed`, `ReaderClosureRequested`, `ReaderMembershipClosed`, `ReaderClosureCancelled` | `lms-lendings`: `ReadersEventsCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` | 7/7 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 12 | `lms-books-query` → `lms-lendings` | 3 eventos: `LendingCreated`, `LendingReturned`, `LendingHistorySnapshot` | `lms-books`: `LibraryActivityCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` | 3/3 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 13 | `lms-books-query` → `lms-readers` | 2 eventos: `ReaderRegistered`, `ReaderUpdated` (com `interests` e `version`) | `lms-books`: `LibraryActivityCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` | 2/2 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 14 | `lms-lendings` → `lms-books-query` | 1 evento: `LibrarySnapshotRequested` | `lms-lendings`: `LibrarySnapshotCDCDefinitionTest` | `lms-books`: `QueryProducerFromPactBrokerCDCIT` | 1/1 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |
| 15 | `lms-readers` → `lms-books-query` | 1 evento: `LibrarySnapshotRequested` | `lms-readers`: `LibrarySnapshotCDCDefinitionTest` | `lms-books`: `QueryProducerFromPactBrokerCDCIT` | 1/1 OK ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)) |

**Totais por fornecedor:** `lms-books` 17 + `lms-books-query` 3 (= 20 no repositório `lms-books`), `lms-lendings` 16, `lms-readers` 12, `lms-authnusers` 12 (3 eventos + 9 REST) = **60 interações**.

### 3.1 Contratos das estatísticas e sugestões

Quando as estatísticas e sugestões do P1 passaram para o lado *query* do `lms-books` ([decisão](../../ARQSOFT/system-to-be/functional-requirements/p1-capacidades.md#2-estatísticas-e-sugestões)), foram acrescentados os *pacts* 12 a 15 e a interação `GenreConsolidated` no *pact* 1 (mais 8 interações assíncronas). Todos os eventos publicados em `lms.events` passaram a ter pelo menos um consumidor com contrato Pact.

### 3.2 Contrato REST entre `lms-readers` e `lms-authnusers`

É a única chamada síncrona entre os serviços ([`TM-06`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md)): o `AuthnUsersAccountClient` abre e altera a conta de acesso do leitor. As 9 interações HTTP juntam-se aos 3 eventos do *pact* 5, mantendo o mesmo *pacticipant* e o mesmo `can-i-deploy`.

| Pedido | Interações (resposta esperada) |
|---|---|
| `POST /api/public/register` | conta nova (2xx), password inválida (`400` com o motivo em `details[0]`), *username* existente (`409`, com a password certa e com outra) |
| `POST /api/public/login` | credenciais certas (2xx com o JWT no cabeçalho `Authorization`), password errada (`401`) |
| `PATCH /api/users/me` | alteração da conta (2xx), *username* ocupado (`409`), *token* inválido (`401`) |

- **Consumidor (`lms-readers`, `UsersAccountsCDCDefinitionTest`):** o cliente real faz os pedidos ao servidor de *mock* do Pact. O contrato só exige o que o cliente lê: estado, *token* e motivo do `400`.
- **Fornecedor (`lms-authnusers`, `UsersProducerFromPactBrokerCDCIT`):** os pedidos são repetidos contra a aplicação a correr, com H2 e sem RabbitMQ. Os *provider states* preparam as contas e devolvem um *token* válido, que substitui o do exemplo.
- **Verificação na CI Jenkins (`2026-12-30`, *branch* `main`, *commit* `5a4deb8`):** o `lms-readers-ci` #5 publicou o *pact* e o `lms-authnusers-ci` #4 verificou as 12 interações sem falhas ([log](evidence/contracts-ci-rest.txt)).
- **Verificação fora de `[PENDING]` e falha *breaking* (`2027-01-02`, *commit* `122399b`):** 12/12 OK com `enablePending=false` ([log](evidence/contracts-local-full-and-can-i-deploy.txt)); alterar o cabeçalho `Authorization` no `AuthApi` faz falhar 3 das 12 interações com `BUILD FAILURE` (secção 4.4, Caso C).

---

## 4. Evidências Reproduzíveis

### 4.1 Ambiente e Comandos de Reprodução

A partir de `Projeto_2/`, *branch* `main` (com `SHA=$(git rev-parse HEAD)`):

```bash
# 1. Subir Pact Broker local e criar ambientes (development, staging, production)
docker compose -p pact-broker -f infra/PactDockerCompose.yml up -d --wait
./infra/pact/create-environments.sh

# 2. Gerar os 15 pacts nos 4 serviços (unitários, PITest, integração, SpotBugs)
for svc in lms-books lms-readers lms-authnusers lms-lendings; do
  (cd "services/$svc" && ./mvnw -B clean verify)
done

# 3. Publicar os 15 pacts no Broker (mesmo comando usado em ci/service-pipeline.groovy)
for svc in lms-books lms-readers lms-authnusers lms-lendings; do
  docker run --rm --add-host=host.docker.internal:host-gateway \
    -e PACT_BROKER_BASE_URL=http://host.docker.internal:9292 \
    -e PACT_BROKER_USERNAME=admin -e PACT_BROKER_PASSWORD=admin \
    -v "$(pwd)/services/$svc/target/pacts:/pacts" \
    pactfoundation/pact-cli:1.5.0.5 \
    pact-broker publish /pacts --consumer-app-version "$SHA" --branch main
done

# 4. Verificar cada fornecedor contra o Broker (publicando resultados; enablePending=false: qualquer falha para o build)
for svc in lms-books lms-readers lms-authnusers lms-lendings; do
  (cd "services/$svc" && ./mvnw -B failsafe:integration-test failsafe:verify \
    "-Dit.test=*FromPactBrokerCDCIT" \
    -Dpactbroker.enablePending=false \
    -Dpact.verifier.publishResults=true \
    -Dpact.provider.version="$SHA" -Dpact.provider.branch=main)
done
```

### 4.2 Verificação Completa (60/60) e Cenário A — Alteração Aditiva Compatível (`EXP-COMPAT-01`)

**Execução completa nos 4 serviços (`2027-01-02`, *commit* `122399b`, `enablePending=false`, 0 `[PENDING]`):** todos os 15 *pacts* e as 60 interações passaram sem falhas ([log](evidence/contracts-local-full-and-can-i-deploy.txt)):

| Serviço fornecedor | Classe de verificação | Interações verificadas | Resultado |
|---|---|---:|---|
| `lms-books` + `lms-books-query` | `BooksProducerFromPactBrokerCDCIT`, `QueryProducerFromPactBrokerCDCIT` | 17 + 3 = 20 | `BUILD SUCCESS` (0 falhas) |
| `lms-readers` | `ReadersProducerFromPactBrokerCDCIT` | 12 | `BUILD SUCCESS` (0 falhas) |
| `lms-authnusers` | `UsersProducerFromPactBrokerCDCIT` | 12 (3 eventos + 9 REST) | `BUILD SUCCESS` (0 falhas) |
| `lms-lendings` | `LendingsProducerFromPactBrokerCDCIT` | 16 | `BUILD SUCCESS` (0 falhas) |

**Cenário A de `EXP-COMPAT-01` / `QA-COMPAT-02` (alteração aditiva compatível):** o padrão *Tolerant Reader* permite evoluir produtores com campos adicionais sem quebrar consumidores existentes. Caso real, verificado nos registos arquivados ([CI](evidence/contracts-ci-passing.txt), [local](evidence/contracts-local-full-and-can-i-deploy.txt)):

| Produtor e eventos | Campos adicionados ao *payload* (mesma `eventVersion = 1`) | Consumidor que não lê esses campos | Resultado da verificação |
|---|---|---|---|
| `lms-readers`: `ReaderRegistered`, `ReaderUpdated` | `interests` e `version` (`2026-12-29`, *commit* `75c68d7`, para as estatísticas e sugestões do `lms-books-query`) | `lms-lendings` (`ReadersEventsCDCDefinitionTest`, contrato anterior à alteração e que não mudou com ela) | **OK** (`has a matching body`): ignora os campos novos |

O mesmo padrão permite que cada consumidor exija só a sua parte de um evento. Os três contratos sobre o `LendingCreated` do `lms-lendings` pedem subconjuntos diferentes do *payload* (`lms-books`: `lendingNumber` e `copyId`; `lms-books-query`: `lendingNumber`, `isbn` e `startDate`; `lms-readers`: `lendingNumber`, `readerNumber`, `bookTitle`, `isbn`, `genre` e `limitDate`) e nenhum pede `policyName`, que pode mudar sem os afetar.

**Defeito real detetado nos ensaios iniciais (`2026-12-27`):** ao invocar `failsafe:integration-test` diretamente (como faz a etapa `Contracts` do Jenkins), o `lms-readers` falhou inicialmente com `Error: could not open '{argLine}'` porque o `pom.xml` usava `<argLine>@{argLine}</argLine>` sem definir `<argLine/>` quando o `jacoco:prepare-agent-integration` não corria antes. Corrigido em `services/lms-readers/pom.xml` (`<argLine/>`).

### 4.3 Ensaios de `can-i-deploy` e `record-deployment`

Após publicar os 15 *pacts*, verificar os 4 fornecedores e executar `record-deployment` dos 5 *pacticipants* (`lms-books`, `lms-books-query`, `lms-readers`, `lms-authnusers`, `lms-lendings`) no ambiente `development` no *commit* `122399b` (`2027-01-02`, **sem `--ignore`** — [log](evidence/contracts-local-full-and-can-i-deploy.txt)):

| Serviço | Comando (`pact-broker can-i-deploy ... --to-environment development`) | Relações verificadas | Resultado |
|---|---|---:|---|
| **`lms-books` + `lms-books-query`** | `--pacticipant lms-books --version $SHA --pacticipant lms-books-query --version $SHA` | 10/10 | **ACEITE** (`exit 0`, `Computer says yes \o/`) |
| **`lms-readers`** | `--pacticipant lms-readers --version $SHA` | 8/8 | **ACEITE** (`exit 0`, `Computer says yes \o/`) |
| **`lms-authnusers`** | `--pacticipant lms-authnusers --version $SHA` | 3/3 (incl. 9 interações REST) | **ACEITE** (`exit 0`, `Computer says yes \o/`) |
| **`lms-lendings`** | `--pacticipant lms-lendings --version $SHA` | 7/7 | **ACEITE** (`exit 0`, `Computer says yes \o/`) |

*(Histórico: antes da implementação da RF2, `can-i-deploy` recusava `lms-readers` e `lms-authnusers` com `exit 1` porque `lms-authnusers → lms-readers` (`ReaderClosureCancelled`) permanecia `[PENDING]`.)*

### 4.4 Demonstração de Incompatibilidades *Breaking* a Bloquear a CI

Quando um contrato já foi verificado com sucesso na `main`, deixa de ser *pending*: qualquer alteração incompatível no fornecedor falha a verificação (`BUILD FAILURE`, `exit 1`) e trava a etapa `Contracts` **antes** das etapas `Container Image` e `Publish Image`. Foram comprovados três tipos distintos de quebra:

#### Caso A — Alteração *breaking* no *payload* (`lms-readers`, bloqueio na CI Jenkins)
- **Alteração induzida:** renomeação de `updatedReadersCount` para `readersUpdated` em `ReaderDomainEventsConsumer.enqueueGenreResult(...)` (*branch* `demo/cdc-breaking`, *commit* `fbcbd72`).
- **Resultado (`lms-readers-ci` #2):** **`BUILD FAILURE` (`exit 1`)**, etapas de imagem saltadas ([secção 4.5](#45-verificação-e-bloqueio-na-ci-jenkins-2026-12-30), [log](evidence/contracts-ci-breaking.txt)).

#### Caso B — Alteração *breaking* na `routingKey` (`lms-authnusers`, ensaio local arquivado)
- **Alteração induzida:** mudança de `lms.rabbitmq.routing-keys.user-updated` de `users.user.updated` para `users.user.changed` em `RabbitmqProperties.java` (`-Dpact.verifier.publishResults=false`, revertida de imediato).
- **Resultado (`UsersProducerFromPactBrokerCDCIT`, `2027-01-02`, *commit* `122399b`):** **`BUILD FAILURE` (`exit 1`)**, `Tests run: 12, Failures: 1` ([log](evidence/contracts-breaking-routingkey-and-rest.txt)):
  ```text
  a UserUpdated event
    generates a message which
      has a matching body (OK)
      includes message metadata
        "routingKey" with value "users.user.changed" (FAILED)

  1.1) metadata: Expected 'users.user.changed' (String) to be equal to 'users.user.updated' (String)
  ```
- **Significado arquitetural:** o corpo JSON estava válido, mas mudar a *routing key* cortaria silenciosamente a entrega na fila `lms.readers.users.queue`. Verificar `routingKey` nos metadados Pact apanha esta quebra antes da imagem.

#### Caso C — Alteração *breaking* no contrato HTTP REST (`lms-authnusers`, ensaio local arquivado)
- **Alteração induzida:** mudança do cabeçalho devolvido no login em `AuthApi.java` de `Authorization` para `X-Auth-Token` (`-Dpact.verifier.publishResults=false`, revertida de imediato).
- **Resultado (`UsersProducerFromPactBrokerCDCIT`, `2027-01-02`, *commit* `122399b`):** **`BUILD FAILURE` (`exit 1`)**, `Tests run: 12, Failures: 3` ([log](evidence/contracts-breaking-routingkey-and-rest.txt)) — falha o login (`Expected a header 'Authorization' but was missing`) e os dois pedidos `PATCH /api/users/me` que dependem do *token* (`expected 200-299/409 but was 401`).

### 4.5 Verificação e Bloqueio na CI (Jenkins, `2026-12-30`)

Os quatro jobs `lms-<serviço>-ci` correram no Jenkins local do Daniel, com um Pact Broker criado de raiz por `infra/PactDockerCompose.yml`. A numeração dos *builds* desta secção é a desse Jenkins; a da secção 4.6 é a do Jenkins do grupo.

**Sucesso (*branch* `main`, *commit* `ae135ab`):** os 15 *pacts* e as 51 interações assíncronas ficaram verificados no Broker sem falhas ([log](evidence/contracts-ci-passing.txt)); com o contrato REST (*commit* `5a4deb8`, `lms-readers-ci` #5 e `lms-authnusers-ci` #4), o total passou para **60 interações** ([log](evidence/contracts-ci-rest.txt)). Como o Broker tinha acabado de ser criado (e em `5a4deb8` o *pact* REST era novo), a primeira verificação de cada relação aparece com a etiqueta `[PENDING]` até ficar gravada na `main`; a verificação completa pós-`d757a28`/`5a4deb8` já fora de `[PENDING]` (`enablePending=false`) está na secção 4.2.

| *Build* | *Commit* | *Pacts* publicados | Interações verificadas como fornecedor | Resultado |
|---|---|---:|---:|---|
| `lms-readers-ci` #1 | `ae135ab` | 4 | 12 | `SUCCESS` |
| `lms-authnusers-ci` #2 | `ae135ab` | 2 | 3 (eventos) | `SUCCESS` |
| `lms-books-ci` #3 | `ae135ab` | 6 | 20 (com o lado *query*) | `SUCCESS` |
| `lms-lendings-ci` #2 | `ae135ab` | 3 | 16 | `SUCCESS` |
| `lms-readers-ci` #5 + `lms-authnusers-ci` #4 | `5a4deb8` | 4 + 2 | 12 + 12 (3 eventos + 9 REST) | `SUCCESS` |

**Contrato incompatível (*branch* `demo/cdc-breaking`, *commit* `fbcbd72`):** é o Caso A da secção 4.4, pelo *pipeline* completo. O `lms-readers-ci` #2 terminou em `FAILURE` ([log](evidence/contracts-ci-breaking.txt)):

| Etapa | Resultado |
|---|---|
| Build, Test & Analyse | 101 testes unitários e 30 de integração sem falhas: nenhum teste do próprio serviço deteta a alteração |
| Contracts | 11 de 12 interações corretas; falha `GenreConsolidationReadersUpdated`, consumida pelo `lms-books` |
| Container Image, Publish Image | Saltadas: não chega a existir imagem para instalar |

```text
a GenreConsolidationReadersUpdated event
  generates a message which
    has a matching body (FAILED)
    has matching metadata (OK)

1.1) body: $.payload Actual map is missing the following keys: updatedReadersCount
```

O bloqueio funciona num *branch* novo porque o *pact* já tinha sido verificado com sucesso na `main` (`lms-readers-ci` #1) antes de o *branch* existir; se não tivesse, ficava *pending* e o *build* passava. O *branch* `demo/cdc-breaking` permanece no repositório para repetir a demonstração e nunca é integrado na `main`.

**Ordem num Broker vazio:** o único consumidor do `lms-authnusers` é o `lms-readers`. Enquanto este não publicar, a etapa `Contracts` do `lms-authnusers` falha com `NoPactsFoundException`, como aconteceu na primeira tentativa. A ordem que resulta é `lms-books`, `lms-lendings`, `lms-readers`, `lms-authnusers` e, de novo, `lms-books` e `lms-lendings`, para verificarem os *pacts* publicados depois deles.

### 4.6 Recusa Verdadeira do `can-i-deploy` na Promoção (`2026-12-30`)

As falhas das secções 4.4 e 4.5 foram provocadas. Esta aconteceu em operação real na promoção automática do `lms-books`, no Jenkins do grupo ([promotion](promotion.md#4-resultados), *builds* do `lms-books-cd`).

| Passo | O que aconteceu | Registo |
|---|---|---|
| Causa | O `lms-books` `2976eaf` (com a alteração de `d757a28`) passou a exigir o `occurredAt` do `LendingCreated`. O `lms-lendings` instalado (`37c7cdf`) já o envia, mas nunca tinha verificado esse contrato | — |
| Recusa | O CI passou, mas o `lms-books-cd` #6 parou em Dev antes de instalar: `lms-books → lms-lendings` sem resultado, as outras 9 relações verificadas | [#6](evidence/jenkins/lms-books-cd-6/promotion.md), [consola](evidence/jenkins/lms-books-cd-6/console.txt) |
| Correção | Atualizar primeiro o fornecedor: `lms-lendings` novo em produção | [`lms-environments` #3](evidence/jenkins/lms-environments-3/console.txt) |
| Repetição | A mesma imagem do `lms-books` foi aceite nos três ambientes (`lms-books-cd` #8) | [#8](evidence/jenkins/lms-books-cd-8/promotion.md), [consola](evidence/jenkins/lms-books-cd-8/console.txt) |

```text
Computer says no ¯\_(ツ)_/¯
CONSUMER        | C.VERSION  | PROVIDER        | P.VERSION  | SUCCESS? | RESULT#
lms-books       | 2976eaf... | lms-lendings    | ???        | ???      |
```

- **O *gate* recusa o que não está provado, e não só o que está errado.** As duas versões eram compatíveis; o custo foi uma promoção adiada. O erro contrário, aceitar uma versão incompatível, teria chegado a produção.
- **Publicar um fornecedor novo no CI não chega:** a comparação é feita contra a versão instalada em cada ambiente.
- **Regra de ordem:** quando um consumidor passa a exigir mais, o fornecedor é instalado primeiro.

---

## 5. Análise Crítica (Abrangência, Evolução, Limitações e Melhorias)

### 5.1 Abrangência e Evolução de Esquemas
- **Estratégia *non-breaking* (*Expand-and-Contract* + *Tolerant Reader*):** os consumidores validam apenas o subconjunto mínimo de campos de que dependem (`FAIL_ON_UNKNOWN_PROPERTIES = false`), provado na secção 4.2. Alterações incompatíveis (remover/renomear campos, mudar *routing keys* ou alterar cabeçalhos HTTP) são apanhadas antes de existir imagem Docker; quando inevitáveis, exigem introdução aditiva prévia ou incremento de `eventVersion` com dupla publicação temporária.
- **Gestão de versões por commit SHA + `can-i-deploy`:** ligar cada *pact* e cada verificação ao `COMMIT_SHA` e ao ambiente (`record-deployment`) garante que um fornecedor verifica tanto a `main` dos consumidores como **todas as versões atualmente em execução em `development`, `staging` e `production`** (`deployedOrReleased`). Isto impede que um serviço novo parta consumidores mais antigos durante *rollouts* assíncronos.
- **Interação HTTP `lms-readers → lms-authnusers` (`TM-06`):** fica no mesmo *pacticipant* dos eventos, com o alvo escolhido por interação (`HttpTestTarget` ou `MessageTestTarget`). Há um só resultado por versão do `lms-authnusers` e o `can-i-deploy` bloqueia tanto por um evento como por um pedido REST. O custo é o verificador arrancar a aplicação (`~22 s`).

### 5.2 Limitações Reconhecidas dos CDC
1. **Não validam semântica distribuída nem ordenação:** um *pact* confirma formato, tipos e *routing key* de mensagens isoladas, mas não testa *race conditions*, entrega fora de ordem, *timeouts* de Saga nem compensações multi-passo — complementam, e não substituem, testes de integração de Saga (`GenreConsolidationIT`, `ReaderClosureSagaIT`, `ReaderResilienceIT`) e *smoke tests* pós-deploy (`#46`).
2. **Não testam a topologia RabbitMQ real:** o verificador captura a linha da `Outbox` (`OutboxCapture`) e não publica num *broker* RabbitMQ real; um erro de declaração de *exchange*/binding/DLQ no `RabbitmqConfig` só é detetado em testes de integração ou na verificação da topologia no ambiente.
3. **Acoplamento ao texto da descrição da interação:** a correspondência por `"a(n) <eventType> event"` exige disciplina entre equipas; uma gralha na descrição impede o casamento com o método `@PactVerifyProvider`.
4. **Âmbito operacional atual:** o `can-i-deploy` corre automaticamente nas promoções do `lms-books` e do `lms-authnusers` (`#44`), mas `lms-readers` e `lms-lendings` ainda não têm *jobs* de promoção próprios ([promotion.md §6](promotion.md#6-limites)); e o Pact Broker local ([PactDockerCompose.yml](../../../infra/PactDockerCompose.yml)) usa credenciais de laboratório (`admin`/`admin`), adequadas apenas a ambiente local (no Jenkins as credenciais entram via *credentials store* `pact-broker-credentials`).

### 5.3 Melhorias Fundamentadas
1. **Webhooks no Pact Broker:** configurar um *webhook* `contract_requiring_verification_published` para disparar automaticamente o job CI do fornecedor quando um consumidor altera um *pact*, reduzindo o atraso na matriz de `can-i-deploy` (poderia ter evitado a recusa da secção 4.6 ao verificar também versões já instaladas).
2. **Ligar `can-i-deploy` e `record-deployment` aos pipelines de CD (`#44`):** concluído em [promotion.md](promotion.md) para os Serviços A e B, antes e depois de cada *deploy* em `development → staging → production`, com recusa real comprovada na secção 4.6. Próximo passo: estender os mesmos *jobs* de promoção a `lms-readers` e `lms-lendings`.
3. **Contrato para o conteúdo do JWT:** o *pact* REST garante que o login devolve um *token* com o formato de um JWT, mas não valida o *claim* `roles` que o `lms-readers` lê (vai codificado); hoje só os testes unitários/integração de cada serviço o cobrem.
4. **Esvaziar `PACT_CAN_I_DEPLOY_IGNORE`:** concluído. Com os quatro serviços instalados, `can-i-deploy` corre sem ignorar nenhum fornecedor (secções 4.3 e 4.6).
