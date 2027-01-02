# Catálogo de Domain Events — LMS Microserviços (Projeto 2)

> **Issue:** `ISSUE-04` ([#33](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/33)) · **Autor:** Daniel Silva (`1231046`)  
> **Documento pai:** [add-iteracao-2-avail-compat.md](ADD/add-iteracao-2-avail-compat.md)  
> **Alinhamento direto:** `ISSUE-05` (`#34` Topologia RabbitMQ & Sagas — Gonçalo) · `ISSUE-08` (`#37` `lms-readers`/`lms-authnusers`) · `ISSUE-12` (`#41` Contratos CDC / Pact)  
> **Estado:** 🟢 **Em uso nos 4 serviços** — nomes de eventos, *exchanges*, filas e *routing keys* confirmados no código e num *broker* real em `2026-12-29` (secção 2.1). A escolha do Messaging e o padrão comum das Sagas estão justificados na [Iteração 3](ADD/add-iteracao-3-elast-messaging-saga.md) (`#34`).

---

## 1. Envelope Canónico, Semântica de Entrega e Compatibilidade

### 1.1 Envelope JSON Padrão (`DomainEventEnvelope`)

Todos os novos eventos de domínio e de Saga publicados via **Transactional Outbox** seguem um envelope uniforme, desacoplado de chaves primárias geradas por BD (Regra #9 das Sagas):

```json
{
  "eventId": "3f9c4e12-8a7b-4f0c-9d2a-1e6b8c4a0d55",
  "eventType": "ReaderClosureRequested",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T12:30:00Z",
  "producer": "lms-readers",
  "correlationId": "a1b2c3d4-e5f6-4789-9abc-def012345678",
  "payload": { }
}
```

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `eventId` | `UUID` (string) | Sim | Gerado no backend antes do *commit* local; chave primária de idempotência em `processed_events` nos consumidores. |
| `eventType` | `string` | Sim | Nome lógico imutável do evento (PascalCase para novos eventos; mantém `BOOK_CREATED`/`BOOK_UPDATED` do `lms-books` fornecido para compatibilidade). |
| `eventVersion` | `int` | Sim | Versão inteira do esquema (`1`, `2`, ...). Só incrementa em alterações incompatíveis (*breaking*). |
| `occurredAt` | `ISO-8601 UTC` | Sim | Instante de criação do evento no produtor. |
| `producer` | `string` | Sim | Nome lógico do microserviço emissor (`lms-books`, `lms-books-query`, `lms-readers`, `lms-lendings`, `lms-authnusers`). |
| `correlationId` | `UUID` (string) | Sim | Identificador de correlação distribuída (nas Sagas corresponde ao `sagaId` devolvido no `202 Accepted`). |
| `payload` | `object` | Sim | Dados de negócio estritamente necessários aos consumidores, identificados por **chaves de negócio** (`readerNumber`, `username`, `isbn`, `lendingNumber`, `genreName`) e nunca por PKs internas de BD. |

### 1.2 Regras de Entrega, Idempotência e Evolução (`ASR-AVAIL` & `ASR-COMPAT`)

1. **Entrega *at-least-once* via Transactional Outbox:** um evento só sai após *commit* ACID na BD local e pode ser entregue mais do que uma vez em cenários de falha/reenvio.
2. **Consumidores idempotentes obrigatórios:** todo o consumidor valida e grava `eventId` em `processed_events` dentro da mesma transação local que altera o seu estado (ou regista efeitos colaterais idempotentes no caso de notificações). Exceção: o lado *query* do `lms-books` não guarda `eventId`; cada evento do catálogo traz o estado completo e a `version` do agregado, e só é aplicado se for mais recente do que o que o modelo de leitura tem (*upsert* condicional), o que também tolera eventos fora de ordem entre réplicas (§3.1). Para as estatísticas grava um documento por empréstimo e outro por leitor, pela chave de negócio, com o mesmo efeito.
3. **Política de evolução *Non-Breaking* (*Tolerant Reader*):**
   - **Permitido em `eventVersion = 1`:** adicionar novos campos opcionais ao `payload`.
   - **Proibido na mesma versão:** remover campos obrigatórios, renomear campos, alterar tipos ou mudar o significado semântico de um campo.
   - Todos os consumidores configuram Jackson com `FAIL_ON_UNKNOWN_PROPERTIES = false`.
4. **Filas duráveis e Dead-Letter Queues (DLQ):** cada serviço consumidor declara filas duráveis próprias (substituindo `AnonymousQueue` do código fornecido) com encaminhamento para DLQ após 5 tentativas falhadas (ou logo à primeira, se a mensagem for inválida). Com a base de dados do consumidor em baixo o evento não vai para a DLQ: fica na fila até ela voltar. Convenção de nomes na secção 2.1.

---

## 2. Matriz Produtor → Evento → Consumidores

| # | Evento | Versão | Produtor | Consumidores | Tipo / Fluxo | Contrato Pact (`ISSUE-12`) |
|---:|---|---:|---|---|---|---|
| 1 | `BOOK_CREATED` | `1` | `lms-books` (*command*) | `lms-books` (*query*), `lms-lendings` | **CQRS** — projeção do catálogo (`TM-01`) | ✅ `lms-books-query` → `lms-books` e ✅ `lms-lendings` → `lms-books` |
| 2 | `BOOK_UPDATED` | `1` | `lms-books` (*command*) | `lms-books` (*query*), `lms-lendings` | **CQRS** — alteração, foto removida, livros reclassificados pela RF1, *snapshot* | ✅ como em 1 |
| 3 | ~~`BOOK_DELETED`~~ | — | — | — | Removido: o código fornecido enviava-o ao remover a foto; o catálogo não apaga livros | — |
| 3a | `AuthorCreated` / `AuthorUpdated` | `1` | `lms-books` (*command*) | `lms-books` (*query*) | **CQRS** — autores e nomes dos autores nos livros | ✅ idem |
| 3b | `BookCopyAdded` / `BookCopyStatusChanged` | `1` | `lms-books` (*command*) | `lms-books` (*query*), `lms-lendings` | **CQRS** — exemplares e estado (`AVAILABLE`/`LENT`/`LOST`) | ✅ como em 1 |
| 3c | `CatalogSnapshotRequested` | `1` | `lms-books` (*query*) | `lms-books` (*command*) | Reconstrução do modelo de leitura quando está vazio ou depois de uma falha do MongoDB (republica o catálogo) | ✅ `lms-books` → `lms-books-query` (os dois papéis fazem *deploy* separado) |
| 3d | `FeatureReleaseChanged` | `1` | `lms-books` (*command*) | `lms-books` (*query*) | ***Release* Beta** (ODSOFT 4.4, `#51`) — estágio e audiências de uma funcionalidade, aplicados por todas as réplicas *query* sem *redeploy* | ✅ `lms-books-query` → `lms-books` |
| 4 | `LendingCreated` | `1` | `lms-lendings` | `lms-readers`, `lms-books` *(com `copyId`)*, `lms-books` (*query*) | **Notificações P1**; estado do exemplar; estatísticas | ✅ `lms-books` → `lms-lendings` e ✅ `lms-readers` → `lms-lendings` (verificados); ✅ `lms-books-query` → `lms-lendings` (verificado) |
| 5 | `LendingReturned` | `1` | `lms-lendings` | `lms-readers`, `lms-books` *(com `copyId`)*, `lms-books` (*query*) | **Notificações P1**; estado do exemplar; estatísticas | ✅ como em 4 |
| 6 | `LendingOverdue` | `1` | `lms-lendings` | `lms-readers` | **Notificações P1** | ✅ `lms-readers` → `lms-lendings` (verificados) |
| 7 | `ReaderRegistered` | `1` | `lms-readers` | `lms-lendings`, `lms-books` (*query*) | Replicação projeção leitor; interesses para as sugestões | ✅ `lms-lendings` → `lms-readers` (verificado); ✅ `lms-books-query` → `lms-readers` (verificado) |
| 8 | `ReaderUpdated` | `1` | `lms-readers` | `lms-lendings`, `lms-books` (*query*) | Atualização projeção leitor; também sai quando uma Saga RF2 ou RF3 é desfeita, para a cópia não ficar com o estado intermédio, e para todos os leitores quando o `lms-readers` arranca ou recebe `LibrarySnapshotRequested` (*snapshot*) | ✅ como em 7 |
| 9 | `UserUpdated` | `1` | `lms-authnusers` | `lms-readers` | Sincronização `email`/`fullName` | ✅ `lms-readers` → `lms-authnusers` (verificado no Broker) |
| 10 | `GenreConsolidationRequested` | `1` | `lms-books` | `lms-readers` | **Saga RF1** (pedido) | ✅ `lms-readers` → `lms-books` (verificado no Broker) |
| 11 | `GenreConsolidationReadersUpdated` / `GenreConsolidationReadersFailed` | `1` | `lms-readers` | `lms-books` | **Saga RF1** (confirmação / falha) | ✅ `lms-books` → `lms-readers` (verificado no Broker) |
| 12 | `GenreConsolidationCancelled` | `1` | `lms-books` | `lms-readers` *(só se alterou estado)* | **Saga RF1** (compensação / timeout) | ✅ `lms-readers` → `lms-books` (verificado no Broker) |
| 13 | `ReaderClosureRequested` | `1` | `lms-readers` | `lms-lendings` | **Saga RF2** (pedido) | ✅ `lms-lendings` → `lms-readers` (verificado) |
| 14 | `ReaderLoansVerified` | `1` | `lms-lendings` | `lms-readers`, `lms-authnusers` *(fan-out paralelo!)* | **Saga RF2** (sem empréstimos ativos + bloqueio `PENDING_CLOSURE`) | ✅ `lms-readers` → `lms-lendings` e ✅ `lms-authnusers` → `lms-lendings` (verificados) |
| 15 | `ReaderHasActiveLoans` | `1` | `lms-lendings` | `lms-readers` | **Saga RF2** (rejeição de negócio) | ✅ `lms-readers` → `lms-lendings` (verificados) |
| 16 | `UserAccountDisabled` / `UserAccountDisableFailed` | `1` | `lms-authnusers` | `lms-readers` | **Saga RF2** (confirmação / falha) | ✅ `lms-readers` → `lms-authnusers` (verificado no Broker) |
| 17 | `ReaderMembershipClosed` | `1` | `lms-readers` | `lms-lendings` | **Saga RF2** (confirmação final `PENDING_CLOSURE` → `CLOSED`) | ✅ `lms-lendings` → `lms-readers` (verificado) |
| 18 | `ReaderClosureCancelled` | `1` | `lms-readers` | `lms-lendings`, `lms-authnusers` *(só quem alterou estado compensa)* | **Saga RF2** (compensação / timeout) | ✅ `lms-authnusers` → `lms-readers` (verificado no Broker) e ✅ `lms-lendings` → `lms-readers` (verificado) |
| 19 | `BookCopyLossReported` | `1` | `lms-lendings` | `lms-books`, `lms-readers` *(fan-out paralelo!)* | **Saga RF3** (pedido) | ✅ `lms-books` → `lms-lendings` e ✅ `lms-readers` → `lms-lendings` (verificados) |
| 20 | `BookCopyMarkedLost` / `BookCopyMarkLostFailed` | `1` | `lms-books` | `lms-lendings`; `BookCopyMarkedLost` também o lado *query* do `lms-books` | **Saga RF3** (confirmação / falha) — implementado no `lms-books` | ✅ `lms-lendings` → `lms-books` (verificado); `BookCopyMarkedLost` também `lms-books-query` → `lms-books` |
| 21 | `ReaderBlocked` / `ReaderBlockFailed` | `1` | `lms-readers` | `lms-lendings` | **Saga RF3** (confirmação / falha) | ✅ `lms-lendings` → `lms-readers` (verificado) |
| 22 | `BookCopyLossCancelled` | `1` | `lms-lendings` | `lms-books`, `lms-readers` *(só quem alterou estado compensa)* | **Saga RF3** (compensação / timeout) | ✅ `lms-books` → `lms-lendings` e ✅ `lms-readers` → `lms-lendings` (verificados) |
| 23 | `LendingRenewed` | `1` | `lms-lendings` | `lms-readers` | Atualização da cópia local de empréstimos | ✅ `lms-readers` → `lms-lendings` (verificados) |
| 24 | `GenreConsolidated` | `1` | `lms-books` | `lms-books` (*query*), que muda os interesses dos leitores; os livros chegam por `BOOK_UPDATED` | **Saga RF1** (facto final: livros reclassificados) | ✅ `lms-books-query` → `lms-books` (verificado) |
| 25 | `LibrarySnapshotRequested` | `1` | `lms-books` (*query*) | `lms-lendings`, `lms-readers` | Pedido do histórico para as estatísticas e as sugestões | ✅ `lms-lendings` → `lms-books-query` e ✅ `lms-readers` → `lms-books-query` (verificado) |
| 26 | `LendingHistorySnapshot` | `1` | `lms-lendings` | `lms-books` (*query*) | Resposta: histórico de empréstimos, em páginas | ✅ `lms-books-query` → `lms-lendings` (verificado) |

Todos os contratos da tabela foram verificados pela etapa `Contracts` do Jenkins a `2026-12-30` ([cdc-contracts, secção 4.5](../../ODSOFT/pipelines/cdc-contracts.md#45-verificação-e-bloqueio-na-ci-jenkins-2026-12-30)).

### 2.1 Topologia RabbitMQ em uso

Confirmada no código (`RabbitmqProperties` dos 4 serviços) e num *broker* real: primeiro em `2026-12-29` no Staging (`rabbitmqctl list_exchanges`, `list_bindings` e `list_queues`, com 2 réplicas por serviço) e, depois de acrescentadas as 3 filas das estatísticas (marcadas com ¹), em `2027-01-01` na Produção — **15 filas, 35 *routing keys* e 51 ligações, sem diferenças** (ver [add-review.md, secção 3](../evaluation/add-review.md#3-coerência-entre-diagramas-decisões-e-código)).

| *Exchange* | Tipo | Função |
|---|---|---|
| `lms.events` | *topic*, durável | Todos os eventos de domínio da matriz acima |
| `lms.events.dlx` | *direct*, durável | Mensagens rejeitadas. A *routing key* é o nome da DLQ |
| `lms.feature-flags.fanout` | *fanout*, durável | Invalida a cache das *feature flags* em cada réplica do `lms-authnusers`. Não transporta eventos de domínio e usa uma fila temporária por réplica |

**Convenção:** a *routing key* é `<domínio do produtor>.<agregado>.<facto>`, em que o domínio é `books`, `lendings`, `readers` ou `users`. A fila é `lms.<serviço consumidor>.<assunto>.queue` e a sua DLQ acrescenta `.dlq`.

| Fila (durável, com DLQ) | Consumidor | *Routing keys* ligadas a `lms.events` |
|---|---|---|
| `lms.authnusers.sagas.queue` | `lms-authnusers` | `lendings.reader.loans.verified`, `readers.reader.closure.cancelled` |
| `lms.books.command.catalog.queue` | `lms-books` (*command*) | `books.catalog.snapshot.requested` |
| `lms.books.inventory.queue` | `lms-books` (*command*) | `lendings.bookcopy.loss.cancelled`, `lendings.bookcopy.loss.reported`, `lendings.lending.created`, `lendings.lending.returned` |
| `lms.books.query.activity.queue` ¹ | `lms-books` (*query*) | `books.genre.consolidated`, `lendings.history.snapshot`, `lendings.lending.created`, `lendings.lending.returned`, `readers.reader.registered`, `readers.reader.updated` |
| `lms.books.query.catalog.queue` | `lms-books` (*query*) | `books.author.created`, `books.author.updated`, `books.book.created`, `books.book.updated`, `books.bookcopy.added`, `books.bookcopy.marked.lost`, `books.bookcopy.status.changed`, `books.feature.release.changed` |
| `lms.books.sagas.queue` | `lms-books` (*command*) | `readers.genre.consolidation.failed`, `readers.genre.consolidation.updated` |
| `lms.lendings.catalog.queue` | `lms-lendings` | `books.book.created`, `books.book.updated`, `books.bookcopy.added`, `books.bookcopy.status.changed` |
| `lms.lendings.readers.queue` | `lms-lendings` | `readers.reader.registered`, `readers.reader.updated` |
| `lms.lendings.sagas.queue` | `lms-lendings` | `books.bookcopy.mark.lost.failed`, `books.bookcopy.marked.lost`, `readers.reader.block.failed`, `readers.reader.blocked`, `readers.reader.closure.cancelled`, `readers.reader.closure.requested`, `readers.reader.membership.closed` |
| `lms.lendings.snapshots.queue` ¹ | `lms-lendings` | `books.library.snapshot.requested` |
| `lms.readers.genres.queue` | `lms-readers` | `books.genre.consolidation.cancelled`, `books.genre.consolidation.requested` |
| `lms.readers.lendings.queue` | `lms-readers` | `lendings.lending.created`, `lendings.lending.overdue`, `lendings.lending.renewed`, `lendings.lending.returned` |
| `lms.readers.sagas.queue` | `lms-readers` | `lendings.bookcopy.loss.cancelled`, `lendings.bookcopy.loss.reported`, `lendings.reader.has.active.loans`, `lendings.reader.loans.verified`, `users.account.disable.failed`, `users.account.disabled` |
| `lms.readers.snapshots.queue` ¹ | `lms-readers` | `books.library.snapshot.requested` |
| `lms.readers.users.queue` | `lms-readers` | `users.user.updated` |

- **Resultado da comparação:** as 33 *routing keys* de então são iguais em todos os serviços que as usam. No *broker* estavam ligadas 32: a que faltava, `books.genre.consolidated` (evento 24), tem agora consumidor. Os eventos 25 e 26 acrescentam duas, num total de 35.
- **Várias réplicas:** as réplicas de um serviço partilham a fila, por isso cada evento é tratado por uma delas.
- **Mudar um nome:** todos são propriedades `lms.rabbitmq.*`, mas produtor e consumidores têm de mudar juntos. O *broker* não apaga a ligação antiga: tem de ser removida à mão.

---

## 3. Esquemas JSON Detalhados por Domínio

### 3.1 Eventos do Catálogo (`lms-books` *command* → *query*, CQRS `TM-01`)

Publicados pelo Outbox na transação da alteração (`CatalogEventPublisher`). O *payload* leva o **estado completo** depois da alteração e a `version` do agregado no lado *command*: o lado *query* aplica um evento só se for mais recente do que o documento que tem, por isso tolera repetições e chegadas fora de ordem entre as réplicas, sem `processed_events`. O *payload* de livro é um superconjunto do `BookViewAMQP` fornecido (`isbn, title, description, genre, authorIds, version`).

| Evento | *Routing key* | *Payload* |
|---|---|---|
| `BOOK_CREATED` / `BOOK_UPDATED` | `books.book.created` / `books.book.updated` | livro |
| `AuthorCreated` / `AuthorUpdated` | `books.author.created` / `books.author.updated` | autor |
| `BookCopyAdded` / `BookCopyStatusChanged` | `books.bookcopy.added` / `books.bookcopy.status.changed` | exemplar |
| `CatalogSnapshotRequested` | `books.catalog.snapshot.requested` | `{"reason": "EMPTY_READ_MODEL" \| "READ_MODEL_RECOVERED"}` |
| `FeatureReleaseChanged` | `books.feature.release.changed` | `{"feature", "stage": "OFF" \| "INTERNAL" \| "BETA" \| "GENERAL", "internalUsers": [], "betaUsers": [], "changedBy", "changedAt", "reason", "version"}` |

```json
{ "isbn": "9789720706386", "title": "Os Maias", "description": "Romance realista de Eça de Queirós",
  "genre": "Romance", "authorIds": [1], "authors": [{ "authorNumber": 1, "name": "Eça de Queirós" }],
  "photo": null, "version": 3 }
```
```json
{ "authorNumber": 1, "name": "Eça de Queirós", "bio": "Escritor português", "photo": null, "version": 2 }
```
```json
{ "sagaId": null, "isbn": "9789720706386", "copyId": "COPY-9789720706386-01", "status": "LENT",
  "version": 1, "reason": "LENT", "lendingNumber": "2026/15", "markedLost": null, "errorReason": null }
```

- `reason` do exemplar: `LENT`, `RETURNED`, `LOSS_CANCELLED` ou `SNAPSHOT`; `copyId` gerado no *backend* (`COPY-<isbn>-<nn>`).
- Filas: `lms.books.query.catalog.queue` (lado *query*, partilhada pelas réplicas: *competing consumers*) e `lms.books.command.catalog.queue` (pedidos de *snapshot*), cada uma com DLQ.
- Uma réplica *query* só consome a fila enquanto chega ao seu MongoDB: um evento que não consegue escrever volta à fila (não vai para a DLQ) e a réplica deixa de consumir até à próxima verificação bem-sucedida, por isso uma réplica avariada não tira eventos às saudáveis.
- Cada réplica *query* verifica o modelo de leitura no arranque e de 10 em 10 s (`lms.read-model.check-interval`) e envia `CatalogSnapshotRequested` quando o encontra vazio (`EMPTY_READ_MODEL`, no máximo uma vez por minuto) ou na primeira verificação bem-sucedida depois de uma falha de acesso ao MongoDB (`READ_MODEL_RECOVERED`: o MongoDB pode ter voltado sem as últimas escritas). O lado *command* republica o catálogo como `*Updated`/`BookCopyStatusChanged`, e as *releases* como `FeatureReleaseChanged` (também em `POST /api/admin/catalog/republish`) e cada réplica *command* junta os pedidos que lhe chegam até 30 s depois do seu último *snapshot* (`lms.catalog.snapshot.min-interval`), porque várias réplicas *query* pedem ao mesmo tempo depois da mesma falha. A janela é por réplica: com duas réplicas *command*, a mesma falha pode dar dois *snapshots*, e o repetido é ignorado pela regra de versões.

#### Estatísticas e sugestões: `LibrarySnapshotRequested` e `LendingHistorySnapshot`

| Evento | *Routing key* | *Payload* |
|---|---|---|
| `LibrarySnapshotRequested` | `books.library.snapshot.requested` | `{"reason": "EMPTY_READ_MODEL" \| "READ_MODEL_RECOVERED"}` |
| `LendingHistorySnapshot` | `lendings.history.snapshot` | página do histórico |

```json
{ "page": 0, "last": true, "lendings": [
    { "lendingNumber": "2026/15", "isbn": "9789720706386", "startDate": "2026-12-01", "returnedDate": "2026-12-10" },
    { "lendingNumber": "2026/16", "isbn": "9789720706386", "startDate": "2026-12-12", "returnedDate": null } ] }
```

- **Pedido:** sai enquanto o histórico completo não tiver chegado, de 5 em 5 min (`lms.read-model.history-retry`), e depois de uma falha do MongoDB.
- **Resposta do `lms-lendings`:** 100 empréstimos por página (`lms.lending-history.page-size`), uma transação da Outbox por página, sempre pelo menos uma. `returnedDate` fica `null` num empréstimo ativo ou com o exemplar perdido.
- **Resposta do `lms-readers`:** o *snapshot* de leitores do §3.3.
- Cada réplica junta os pedidos que lhe chegam até 30 s depois da sua última resposta e ignora os que foram feitos antes dela (`occurredAt`), que se acumulam quando o serviço está em baixo. Uma página repetida não altera nada, porque há um documento por empréstimo.
- Decisões e limites em [p1-capacidades.md](functional-requirements/p1-capacidades.md#2-estatísticas-e-sugestões).

---

### 3.2 Eventos de Notificação a Leitores (Migrados de `Projeto_1`)

Substituem os eventos *in-process* `LendingCreatedEvent`, `LendingReturnedEvent` e `LendingOverdueEvent` do monólito P1, preservando todos os campos necessários a `LendingNotificationEventConsumer` em `lms-readers` (que substitui `LendingNotificationListener` do P1). Os mesmos eventos alimentam a cópia local que responde a `top5`, `top5ByGenre` e `{year}/{seq}/lendings` (`TM-05`), por qualquer ordem de chegada:

#### `LendingCreated` (`lms-lendings` → `lms-readers`, `lms-books` *command*/*query*)

```json
{
  "eventId": "9a0d7f12-4321-4b5a-8c9d-0123456789ab",
  "eventType": "LendingCreated",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T10:15:00Z",
  "producer": "lms-lendings",
  "correlationId": "9a0d7f12-4321-4b5a-8c9d-0123456789ab",
  "payload": {
    "lendingNumber": "2026/15",
    "readerNumber": "2026/4",
    "bookTitle": "Os Maias",
    "isbn": "9789720706386",
    "genre": "Romance",
    "copyId": "COPY-9789720706386-01",
    "startDate": "2026-12-22",
    "limitDate": "2027-01-06",
    "policyName": "STANDARD"
  }
}
```

Campo `copyId` (`COPY-<isbn>-<nn>`, opcional para *Tolerant Reader*): com ele, o `lms-books` marca o exemplar como `LENT` (e `AVAILABLE` no `LendingReturned`); sem ele, o inventário não muda. O `lms-books` lê também o `occurredAt` do `LendingCreated`, para saber qual de dois empréstimos do mesmo exemplar é o mais recente. O `genre` é exigido pelo *pact* `lms-readers` → `lms-lendings`: sem ele, o empréstimo não conta em `top5ByGenre`. `policyName` identifica a política aplicada pelo `lms-lendings`. Campos opcionais lidos pelo `lms-readers`: sem `startDate`, usa-se a data de `occurredAt`; `finePerDayInCents` (não emitido pelo `lms-lendings`, suportado de forma opcional) faz com que a multa só apareça na cópia local depois do primeiro `LendingOverdue` ou `LendingReturned` com multa.

#### `LendingRenewed` (`lms-lendings` → `lms-readers`)

Atualiza a data limite na cópia local. Não gera notificação, como no P1. *Routing key*: `lendings.lending.renewed`.

```json
{
  "eventId": "6d3a4c45-7654-4e8d-bf20-3456789abcde",
  "eventType": "LendingRenewed",
  "eventVersion": 1,
  "occurredAt": "2026-12-28T10:00:00Z",
  "producer": "lms-lendings",
  "correlationId": "6d3a4c45-7654-4e8d-bf20-3456789abcde",
  "payload": {
    "lendingNumber": "2026/15",
    "readerNumber": "2026/4",
    "isbn": "9789720706386",
    "copyId": "COPY-9789720706386-01",
    "limitDate": "2027-01-20",
    "renewalCount": 1
  }
}
```

#### `LendingReturned` (`lms-lendings` → `lms-readers`, `lms-books` *command*/*query*)

```json
{
  "eventId": "8b1e6e23-5432-4c6b-9d0e-123456789abc",
  "eventType": "LendingReturned",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T11:00:00Z",
  "producer": "lms-lendings",
  "correlationId": "8b1e6e23-5432-4c6b-9d0e-123456789abc",
  "payload": {
    "lendingNumber": "2026/15",
    "readerNumber": "2026/4",
    "bookTitle": "Os Maias",
    "isbn": "9789720706386",
    "copyId": "COPY-9789720706386-01",
    "returnedDate": "2027-01-09",
    "daysDelayed": 3,
    "fineValueInCents": 150
  }
}
```

#### `LendingOverdue` (`lms-lendings` → `lms-readers`)

```json
{
  "eventId": "7c2f5d34-6543-4d7c-ae1f-23456789abcd",
  "eventType": "LendingOverdue",
  "eventVersion": 1,
  "occurredAt": "2027-01-08T08:00:00Z",
  "producer": "lms-lendings",
  "correlationId": "7c2f5d34-6543-4d7c-ae1f-23456789abcd",
  "payload": {
    "lendingNumber": "2026/15",
    "readerNumber": "2026/4",
    "bookTitle": "Os Maias",
    "isbn": "9789720706386",
    "limitDate": "2027-01-06",
    "daysOverdue": 2,
    "fineValueInCents": 100
  }
}
```

---

### 3.3 Eventos de Ciclo de Vida / Replicação Controlada (`lms-readers` e `lms-authnusers`)

#### `ReaderRegistered` / `ReaderUpdated` (`lms-readers` → `lms-lendings`, `lms-books` *query*)

```json
{
  "eventId": "11111111-2222-4333-8444-555555555555",
  "eventType": "ReaderRegistered",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T09:00:00Z",
  "producer": "lms-readers",
  "correlationId": "11111111-2222-4333-8444-555555555555",
  "payload": {
    "readerNumber": "2026/4",
    "username": "reader4@mail.com",
    "fullName": "Ana Silva",
    "membershipStatus": "ACTIVE",
    "blockedForLending": false,
    "interests": ["Romance", "Fantasia"],
    "version": 3
  }
}
```

`interests` e `version` são aditivos (`eventVersion` continua `1`): o `lms-lendings` ignora-os, e o lado *query* do `lms-books` só aplica os interesses de uma versão mais recente.

**Snapshot de leitores:** ao arrancar e quando recebe `LibrarySnapshotRequested`, cada réplica do `lms-readers` publica um `ReaderUpdated` por leitor, com `occurredAt` = `1970-01-01T00:00:00Z`. Como o `lms-lendings` ignora um evento mais antigo do que o último que aplicou, estes só criam os leitores que lhe faltam e nunca alteram os que já tem. `CLOSED` é final na cópia: um `ReaderUpdated` atrasado não reabre um leitor encerrado.

#### `UserUpdated` (`lms-authnusers` → `lms-readers`)

Mantém sincronizados `email`/`fullName` replicados em `lms-readers` para notificações sem acoplamento de BD:

```json
{
  "eventId": "22222222-3333-4444-8555-666666666666",
  "eventType": "UserUpdated",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T09:30:00Z",
  "producer": "lms-authnusers",
  "correlationId": "22222222-3333-4444-8555-666666666666",
  "payload": {
    "username": "reader4@mail.com",
    "previousUsername": "reader4@mail.com",
    "fullName": "Ana Maria Silva",
    "enabled": true
  }
}
```

- `previousUsername` *(campo aditivo, `eventVersion = 1`)*: *username* antes da alteração, igual ao atual se não mudou. É a única forma de o consumidor encontrar a sua réplica quando a chave de negócio muda. Quem não o conhece ignora-o (*Tolerant Reader*).
- `occurredAt` decide a ordem: um evento mais antigo do que o último aplicado é ignorado.
- **Credenciais nunca aparecem em eventos.** A password só passa por HTTP entre `lms-readers` e `lms-authnusers` (`TM-06`).

---

### 3.4 Eventos Coreografados das Sagas (RF1, RF2, RF3)

#### A. Saga RF2 — Encerramento de Filiação de Leitor e Desativação de Conta (Daniel — `ISSUE-09`)

1. **`ReaderClosureRequested`** (`lms-readers` → `lms-lendings`): emitido após `lms-readers` marcar o leitor como `PENDING_CLOSURE` e devolver `202 Accepted` com `sagaId`.
```json
{
  "eventId": "a0000001-0000-4000-8000-000000000001",
  "eventType": "ReaderClosureRequested",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T14:00:00Z",
  "producer": "lms-readers",
  "correlationId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
  "payload": {
    "sagaId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
    "readerNumber": "2026/4",
    "username": "reader4@mail.com"
  }
}
```

2. **`ReaderLoansVerified`** (`lms-lendings` → `lms-readers` + `lms-authnusers`, **fan-out paralelo**): emitido após `lms-lendings` confirmar `0` empréstimos ativos e bloquear novos empréstimos na projeção local (`PENDING_CLOSURE`).
```json
{
  "eventId": "a0000002-0000-4000-8000-000000000002",
  "eventType": "ReaderLoansVerified",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T14:00:01Z",
  "producer": "lms-lendings",
  "correlationId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
  "payload": {
    "sagaId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
    "readerNumber": "2026/4",
    "username": "reader4@mail.com",
    "activeLoansCount": 0
  }
}
```

3. **`ReaderHasActiveLoans`** (`lms-lendings` → `lms-readers`): rejeição de negócio quando o leitor tem empréstimos ativos.
```json
{
  "eventId": "a0000003-0000-4000-8000-000000000003",
  "eventType": "ReaderHasActiveLoans",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T14:00:01Z",
  "producer": "lms-lendings",
  "correlationId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
  "payload": {
    "sagaId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
    "readerNumber": "2026/4",
    "activeLoansCount": 2,
    "reason": "Reader still has active loans"
  }
}
```

4. **`UserAccountDisabled` / `UserAccountDisableFailed`** (`lms-authnusers` → `lms-readers`): resultado da desativação lógica (`enabled = false`) da conta.
```json
{
  "eventId": "a0000004-0000-4000-8000-000000000004",
  "eventType": "UserAccountDisabled",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T14:00:02Z",
  "producer": "lms-authnusers",
  "correlationId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
  "payload": {
    "sagaId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
    "readerNumber": "2026/4",
    "username": "reader4@mail.com",
    "disabled": true,
    "errorReason": null
  }
}
```

5. **`ReaderMembershipClosed`** (`lms-readers` → `lms-lendings`): confirmação final após *fan-in* completo (filiação fechada + conta desativada), permitindo a `lms-lendings` transitar a projeção do leitor de `PENDING_CLOSURE` para `CLOSED` preservando o histórico de empréstimos.
```json
{
  "eventId": "a0000005-0000-4000-8000-000000000005",
  "eventType": "ReaderMembershipClosed",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T14:00:03Z",
  "producer": "lms-readers",
  "correlationId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
  "payload": {
    "sagaId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
    "readerNumber": "2026/4",
    "username": "reader4@mail.com",
    "membershipStatus": "CLOSED"
  }
}
```

6. **`ReaderClosureCancelled`** (`lms-readers` → `lms-lendings` + `lms-authnusers`): evento de compensação (em falha parcial ou *timeout* da Saga). **Regra #5:** apenas participantes que alteraram estado executam compensação (`lms-lendings` liberta `PENDING_CLOSURE`; `lms-authnusers` reativa `enabled = true` apenas se tiver desativado nesta `sagaId`).
```json
{
  "eventId": "a0000006-0000-4000-8000-000000000006",
  "eventType": "ReaderClosureCancelled",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T14:00:32Z",
  "producer": "lms-readers",
  "correlationId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
  "payload": {
    "sagaId": "f9e8d7c6-b5a4-4321-9876-543210fedcba",
    "readerNumber": "2026/4",
    "username": "reader4@mail.com",
    "reason": "SAGA_TIMEOUT_OR_PARTICIPANT_FAILURE"
  }
}
```

#### B. Saga RF1 — Consolidação de Género Redundante (Rafael — `ISSUE-07`, handler em `lms-readers`)

1. **`GenreConsolidationRequested`** (`lms-books` → `lms-readers`):
```json
{
  "eventId": "b0000001-0000-4000-8000-000000000001",
  "eventType": "GenreConsolidationRequested",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T15:00:00Z",
  "producer": "lms-books",
  "correlationId": "1111aaaa-2222-4333-8444-555566667777",
  "payload": {
    "sagaId": "1111aaaa-2222-4333-8444-555566667777",
    "sourceGenre": "Sci-Fi",
    "targetGenre": "Ficção Científica"
  }
}
```

2. **`GenreConsolidationReadersUpdated` / `GenreConsolidationReadersFailed`** (`lms-readers` → `lms-books`):
```json
{
  "eventId": "b0000002-0000-4000-8000-000000000002",
  "eventType": "GenreConsolidationReadersUpdated",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T15:00:01Z",
  "producer": "lms-readers",
  "correlationId": "1111aaaa-2222-4333-8444-555566667777",
  "payload": {
    "sagaId": "1111aaaa-2222-4333-8444-555566667777",
    "sourceGenre": "Sci-Fi",
    "targetGenre": "Ficção Científica",
    "updatedReadersCount": 12,
    "errorReason": null
  }
}
```

3. **`GenreConsolidationCancelled`** (`lms-books` → `lms-readers`): compensação em *timeout* ou falha parcial, revertendo apenas os interesses modificados sob `sagaId`.
```json
{
  "eventId": "b0000003-0000-4000-8000-000000000003",
  "eventType": "GenreConsolidationCancelled",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T15:00:31Z",
  "producer": "lms-books",
  "correlationId": "1111aaaa-2222-4333-8444-555566667777",
  "payload": {
    "sagaId": "1111aaaa-2222-4333-8444-555566667777",
    "sourceGenre": "Sci-Fi",
    "targetGenre": "Ficção Científica",
    "reason": "SAGA_TIMEOUT_OR_PARTICIPANT_FAILURE"
  }
}
```

4. **`GenreConsolidated`** (`lms-books`, *routing key* `books.genre.consolidated`): publicado quando a Saga termina em `COMPLETED`, com `sagaId`, `sourceGenre`, `targetGenre`, `booksReclassified` e `readersUpdated`. Consumido pela projeção de atividades do lado *query* (`lms.books.query.activity.queue`, `TM-01`) para atualizar os interesses dos leitores nas sugestões.

> **Implementação (`ISSUE-07`):** `lms-books` publica `Requested`, `Cancelled` e `GenreConsolidated` pela Outbox e consome `ReadersUpdated`/`ReadersFailed` na fila durável `lms.books.sagas.queue` (DLQ `lms.books.sagas.queue.dlq`). Os motivos de cancelamento usados são `SAGA_TIMEOUT`, `LATE_CONFIRMATION_AFTER_SAGA_TIMEOUT` e `TARGET_GENRE_NOT_FOUND`. Detalhe em [rf1-consolidacao-genero.md](functional-requirements/rf1-consolidacao-genero.md).

#### C. Saga RF3 — Perda de Exemplar em Empréstimo Ativo (Gonçalo — `ISSUE-11`, handler em `lms-readers`)

1. **`BookCopyLossReported`** (`lms-lendings` → `lms-books` + `lms-readers`, **fan-out paralelo**):
```json
{
  "eventId": "c0000001-0000-4000-8000-000000000001",
  "eventType": "BookCopyLossReported",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T16:00:00Z",
  "producer": "lms-lendings",
  "correlationId": "9999cccc-8888-4777-8666-555544443333",
  "payload": {
    "sagaId": "9999cccc-8888-4777-8666-555544443333",
    "lendingNumber": "2026/15",
    "isbn": "9789720706386",
    "copyId": "COPY-9789720706386-01",
    "readerNumber": "2026/4"
  }
}
```

2. **`BookCopyMarkedLost` / `BookCopyMarkLostFailed`** (`lms-books` → `lms-lendings`):
```json
{
  "eventId": "c0000002-0000-4000-8000-000000000002",
  "eventType": "BookCopyMarkedLost",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T16:00:01Z",
  "producer": "lms-books",
  "correlationId": "9999cccc-8888-4777-8666-555544443333",
  "payload": {
    "sagaId": "9999cccc-8888-4777-8666-555544443333",
    "isbn": "9789720706386",
    "copyId": "COPY-9789720706386-01",
    "status": "LOST",
    "version": 2,
    "reason": "LOSS_REPORTED",
    "lendingNumber": "2026/15",
    "markedLost": true,
    "errorReason": null
  }
}
```

No `lms-books` (`BookInventoryEventsConsumer`, fila `lms.books.inventory.queue`): o mesmo `sagaId` repetido volta a responder `BookCopyMarkedLost` sem nova alteração; `BookCopyMarkLostFailed` (`markedLost: false`, sem `status`) leva `errorReason` = `COPY_NOT_FOUND`, `COPY_ALREADY_LOST` (perdido por outra Saga) ou `COPY_LENT_IN_ANOTHER_LENDING`, e nesse caso nada mudou, logo não há o que compensar. `BookCopyLossCancelled` só reverte se o exemplar foi perdido por essa Saga (volta ao estado anterior e publica `BookCopyStatusChanged` com `reason: LOSS_CANCELLED`).

3. **`ReaderBlocked` / `ReaderBlockFailed`** (`lms-readers` → `lms-lendings`):
```json
{
  "eventId": "c0000003-0000-4000-8000-000000000003",
  "eventType": "ReaderBlocked",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T16:00:01Z",
  "producer": "lms-readers",
  "correlationId": "9999cccc-8888-4777-8666-555544443333",
  "payload": {
    "sagaId": "9999cccc-8888-4777-8666-555544443333",
    "readerNumber": "2026/4",
    "blocked": true,
    "errorReason": null
  }
}
```

4. **`BookCopyLossCancelled`** (`lms-lendings` → `lms-books` + `lms-readers`): compensação em *timeout* ou falha parcial (apenas quem alterou estado reverte). No `lms-readers`, `BookCopyLossReported` também fecha o empréstimo na cópia `reader_lendings` (`lostDate`; o atraso e a multa param nesse dia), e este evento volta a abri-lo.
```json
{
  "eventId": "c0000004-0000-4000-8000-000000000004",
  "eventType": "BookCopyLossCancelled",
  "eventVersion": 1,
  "occurredAt": "2026-12-22T16:00:31Z",
  "producer": "lms-lendings",
  "correlationId": "9999cccc-8888-4777-8666-555544443333",
  "payload": {
    "sagaId": "9999cccc-8888-4777-8666-555544443333",
    "lendingNumber": "2026/15",
    "isbn": "9789720706386",
    "copyId": "COPY-9789720706386-01",
    "readerNumber": "2026/4",
    "reason": "SAGA_TIMEOUT_OR_PARTICIPANT_FAILURE"
  }
}
```

> **Implementação (`ISSUE-11`):** `lms-lendings` publica `Reported` e `Cancelled` pela Outbox e consome as quatro respostas na fila durável `lms.lendings.sagas.queue` (DLQ `lms.lendings.sagas.queue.dlq`). Os motivos de cancelamento usados são `PARTICIPANT_FAILURE`, `SAGA_TIMEOUT` e `LATE_CONFIRMATION`. O `occurredAt` de `ReaderBlocked` é obrigatório: ordena o bloqueio em relação aos eventos do leitor. Detalhe em [rf3-perda-exemplar.md](functional-requirements/rf3-perda-exemplar.md).

---

## 4. Alinhamento com os Contratos CDC / Pact (`ISSUE-12`)

Cada evento ativo da Secção 2 origina contratos **Pact Message (Asynchronous CDC)** entre os seus consumidores e o respetivo produtor (e a única interação HTTP entre serviços, `TM-06`, acrescenta 9 interações **Pact HTTP** ao *pact* `lms-readers → lms-authnusers`, perfazendo **15 *pacts* e 60 interações** no total):
1. **Lado Consumidor (ex.: `lms-readers`):** define a interação esperada (campos mínimos consumidos com *matchers* Pact — *Tolerant Reader*), gera o ficheiro `.json` e publica no **Pact Broker** com versão ligada ao Git SHA.
2. **Lado Produtor (ex.: `lms-lendings`, `lms-authnusers`, `lms-books`):** executa a verificação do fornecedor na sua pipeline CI independente sem levantar os restantes microserviços e valida `can-i-deploy`.
3. **Implementado e verificado nos 4 serviços (`ISSUE-12`, `#41`):** matriz completa (15 *pacts*, 60 interações = 51 de eventos + 9 REST), resultados no Pact Broker e na CI Jenkins, `can-i-deploy`, falhas *breaking* e análise crítica em [cdc-contracts.md](../../ODSOFT/pipelines/cdc-contracts.md). Na tabela, "A → B" quer dizer "A consome, B fornece":

   | *Pact* | Interações | Teste do consumidor (gera o *pact*) | Verificação do fornecedor |
   |---|---|---|---|
   | `lms-books-query` → `lms-books` | 7 eventos de catálogo, `FeatureReleaseChanged` e `GenreConsolidated` | `lms-books`: `BooksCDCDefinitionTest`, `LibraryActivityCDCDefinitionTest` / `BooksCDCConsumerIT` | `lms-books`: `BooksProducerCDCIT` e `BooksProducerFromPactBrokerCDCIT` ✅ |
   | `lms-books` → `lms-books-query` | `CatalogSnapshotRequested` | `lms-books`: `SnapshotRequestCDCDefinitionTest` | `lms-books`: `QueryProducerCDCIT` e `QueryProducerFromPactBrokerCDCIT` ✅ |
   | `lms-books` → `lms-readers` | `GenreConsolidationReadersUpdated`, `GenreConsolidationReadersFailed` | `lms-books`: `ReadersRepliesCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` ✅ |
   | `lms-readers` → `lms-books` | `GenreConsolidationRequested`, `GenreConsolidationCancelled` | `lms-readers`: `BooksEventsCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` ✅ |
   | `lms-readers` → `lms-authnusers` | `UserUpdated`, `UserAccountDisabled`, `UserAccountDisableFailed` + **9 interações HTTP REST (`TM-06`)** | `lms-readers`: `UsersEventsCDCDefinitionTest`, `UsersAccountsCDCDefinitionTest` | `lms-authnusers`: `UsersProducerFromPactBrokerCDCIT` ✅ |
   | `lms-authnusers` → `lms-readers` | `ReaderClosureCancelled` | `lms-authnusers`: `ReadersSagaEventsCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` ✅ |
   | `lms-books` → `lms-lendings` | `BookCopyLossReported`, `BookCopyLossCancelled`, `LendingCreated`, `LendingReturned` | `lms-books`: `LendingsEventsCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` ✅ |
   | `lms-readers` → `lms-lendings` | `LendingCreated`, `LendingRenewed`, `LendingReturned`, `LendingOverdue`, `ReaderLoansVerified`, `ReaderHasActiveLoans`, `BookCopyLossReported`, `BookCopyLossCancelled` | `lms-readers`: `LendingsEventsCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` ✅ |
   | `lms-authnusers` → `lms-lendings` | `ReaderLoansVerified` | `lms-authnusers`: `LendingsSagaEventsCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` ✅ |
   | `lms-lendings` → `lms-books` | `BOOK_CREATED`, `BOOK_UPDATED`, `BookCopyAdded`, `BookCopyStatusChanged`, `BookCopyMarkedLost`, `BookCopyMarkLostFailed` | `lms-lendings`: `BooksEventsCDCDefinitionTest` | `lms-books`: `BooksProducerFromPactBrokerCDCIT` ✅ |
   | `lms-lendings` → `lms-readers` | `ReaderRegistered`, `ReaderUpdated`, `ReaderBlocked`, `ReaderBlockFailed`, `ReaderClosureRequested`, `ReaderMembershipClosed`, `ReaderClosureCancelled` | `lms-lendings`: `ReadersEventsCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` ✅ |
   | `lms-books-query` → `lms-lendings` | `LendingCreated`, `LendingReturned`, `LendingHistorySnapshot` | `lms-books`: `LibraryActivityCDCDefinitionTest` | `lms-lendings`: `LendingsProducerFromPactBrokerCDCIT` ✅ |
   | `lms-books-query` → `lms-readers` | `ReaderRegistered`, `ReaderUpdated` (com `interests` e `version`) | `lms-books`: `LibraryActivityCDCDefinitionTest` | `lms-readers`: `ReadersProducerFromPactBrokerCDCIT` ✅ |
   | `lms-lendings` → `lms-books-query` | `LibrarySnapshotRequested` | `lms-lendings`: `LibrarySnapshotCDCDefinitionTest` | `lms-books`: `QueryProducerFromPactBrokerCDCIT` ✅ |
   | `lms-readers` → `lms-books-query` | `LibrarySnapshotRequested` | `lms-readers`: `LibrarySnapshotCDCDefinitionTest` | `lms-books`: `QueryProducerFromPactBrokerCDCIT` ✅ |

   Detalhe das interações das estatísticas e do contrato REST em [cdc-contracts.md, secções 3.1 e 3.2](../../ODSOFT/pipelines/cdc-contracts.md#31-contratos-das-estatísticas-e-sugestões).

   - **Como se verifica cada lado:**
     - Os testes do consumidor passam cada mensagem do *pact* pelo *listener* real, com os serviços simulados, e confirmam o efeito (por exemplo, `markLost(...)`, `consolidateGenreInterests(...)`, `syncUserIdentity(...)`, `disableAccountByUsername(...)`, `onUserAccountDisabled(...)`, `onLoansVerified(...)`); no contrato REST (`TM-06`), o `AuthnUsersAccountClient` real executa os pedidos contra o servidor de *mock* do Pact.
     - As verificações do fornecedor constroem as mensagens com o código que as produz (`CatalogEventPublisher`, `GenreConsolidationService`, `ReadModelBootstrap`, `ReaderDomainEventsConsumer`, `ReaderServiceImpl`, `ReaderClosureSagaService`, `UserService`, `UserSagaEventConsumer`), passando pela Outbox (`OutboxCapture`); no contrato REST, `UsersProducerFromPactBrokerCDCIT` repete os pedidos contra a aplicação `lms-authnusers`.
   - **Convenções** (seguidas pelos 4 serviços):
     - A descrição da interação é exatamente `a <eventType> event`, ou `an …` antes de vogal. O fornecedor procura a mensagem por esse texto.
     - Os metadados levam `contentType` e **`routingKey`**. As filas ligam-se por *routing key*, por isso mudá-la corta a entrega tal como renomear um campo. O fornecedor devolve a *routing key* da linha da Outbox.
     - O consumidor só exige o que lê (*Tolerant Reader*): `eventId`, `eventType` e os campos do *payload* que usa.
   - **Na CI e CD** (etapa *Contracts* de [`ci-pipelines.md`](../../ODSOFT/pipelines/ci-pipelines.md#contratos-pact-broker) e [`promotion.md`](../../ODSOFT/pipelines/promotion.md)):
     - Os *pacts* são publicados com a versão do *commit*.
     - A verificação contra o Broker publica o resultado, e um contrato partido pára o *build* antes da imagem.
     - O `can-i-deploy` e o `record-deployment` correm nos *pipelines* de promoção (`#44`), tendo inclusivamente recusado em uso real os *builds* `lms-books-cd` #6 e #7 até o fornecedor `lms-lendings` ser atualizado ([cdc-contracts.md, secção 4.6](../../ODSOFT/pipelines/cdc-contracts.md#46-recusa-verdadeira-do-can-i-deploy-na-promoção-2026-12-30)).

4. **Casos de incompatibilidade e evolução demonstrados (`ARQSOFT 2.3` e `ODSOFT 1.4`):** além da verificação completa das 60 interações fora de `[PENDING]` e da prova do Cenário A aditivo ([`contracts-local-full-and-can-i-deploy.txt`](../../ODSOFT/pipelines/evidence/contracts-local-full-and-can-i-deploy.txt)), foram demonstradas e arquivadas 3 quebras *breaking* — renomear `updatedReadersCount` em `GenreConsolidationReadersUpdated` no `lms-readers` a bloquear o *pipeline* Jenkins completo (`lms-readers-ci` #2 na *branch* `demo/cdc-breaking`, *commit* `fbcbd72`, [`contracts-ci-breaking.txt`](../../ODSOFT/pipelines/evidence/contracts-ci-breaking.txt)), alterar a `routingKey` de `UserUpdated` (`1/12` falhas) e alterar o cabeçalho REST `Authorization` no `AuthApi` (`3/12` falhas) em `lms-authnusers` ([`contracts-breaking-routingkey-and-rest.txt`](../../ODSOFT/pipelines/evidence/contracts-breaking-routingkey-and-rest.txt)) — e uma recusa verdadeira de `can-i-deploy` na promoção (`lms-books-cd` #6 → #8). Detalhe em [cdc-contracts.md, secções 4.2 a 4.6](../../ODSOFT/pipelines/cdc-contracts.md#44-demonstração-de-incompatibilidades-breaking-a-bloquear-a-ci).
