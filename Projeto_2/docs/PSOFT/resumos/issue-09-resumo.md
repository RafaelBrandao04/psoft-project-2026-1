# Resumo da `ISSUE-09` (`#38`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-09` ([#38](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/38)) — `[ARQSOFT] Implementação do RF2 (Student B*): Encerramento de Filiação de Leitor e Desativação de Conta via Saga`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Critérios / ASRs:** `ARQSOFT 2.1, 2.2` (+ fecho dos contratos RF2 de `ISSUE-12` / `#41`, `ASR-AVAIL`, `ASR-COMPAT`)  
> **Data de atualização:** `2026-12-28`  
> **Progresso atual:** **implementado nos 3 serviços e ensaiado com serviços reais** *(toda a parte autónoma em `lms-readers` e `lms-authnusers`, revisão técnica com correções de concorrência/fronteira/segurança, testes unitários/PITest/integração, contratos Pact mútuos `lms-readers ↔ lms-authnusers` com `can-i-deploy` verde, diagramas UML `.puml` + `.png`, especificação `rf2-encerramento-leitor.md` e decisão JWT **D5** concluídos; faltam a confirmação final de nomes em `#34`, a migração dos empréstimos ativos do monólito em `#39` e o registo formal da gralha *Student B* em `#31`)*

---

## 1. Tudo o que foi feito

### 1.1 Implementação do Iniciador da Saga RF2 em `lms-readers` (e integração com `lms-authnusers`)

| Área | Ficheiros principais | O que garante (`ARQSOFT 2.1 / 2.2` + 10 regras das Sagas) |
|---|---|---|
| **Domínio & Persistência (`lms-readers`)** | `ReaderClosureSagaStatus.java`, `ReaderClosureSaga.java`, `ReaderClosureSagaRepository.java`, `ReaderDetails.java`, `ReaderRepository.java` | Tabela `reader_closure_sagas` com `sagaId` **UUID gerado no backend** (Regra #9), rastreio *fan-in* (`loansVerified`, `accountDisabled`), bloqueio pessimista no arranque (`findByReaderNumberForUpdate`) e nas respostas (`findBySagaIdForUpdate`, evitando corridas e *deadlocks*), `FOR UPDATE SKIP LOCKED` com fronteira estrita `deadline < :now` para *timeouts* multi-réplica, e guarda `PENDING_CLOSURE` em `ReaderDetails.applyPatch` (impede alteração de `username` a meio da Saga). |
| **Serviço, Consumidor, Scheduler & Topologia RabbitMQ** | `ReaderClosureSagaService.java`, `ReaderClosureTimeoutScheduler.java`, `ReaderDomainEventsConsumer.java`, `RabbitmqProperties.java`, `RabbitmqConfig.java`, `application.properties`, `test/resources/application.properties` | **Coreografia *fan-out/fan-in* sem orquestrador** (Regras #1 e #4): `ReaderClosureRequested`, `ReaderMembershipClosed` e `ReaderClosureCancelled` publicados via **Transactional Outbox** (Regra #7); 4 *bindings* RF2 (`ReaderLoansVerified`, `ReaderHasActiveLoans`, `UserAccountDisabled`, `UserAccountDisableFailed`) na fila durável `lms.readers.sagas.queue` com DLQ e **consumidores idempotentes** (Regra #8); rejeição `REJECTED` sem evento de cancelamento (Regra #5); falha parcial `FAILED` com cancelamento; *timeout* `CANCELLED` (`SAGA_TIMEOUT`) tratado pelo serviço que espera (Regra #6); confirmações tardias reenviam `ReaderClosureCancelled` idempotentemente (Regra #10). |
| **Process API (`202 Accepted`) & Segurança** | `ReaderClosureController.java`, `ReaderClosureView.java`, `SecurityConfig.java` | `POST /api/readers/{year}/{seq}/closure-requests` devolve **`202 Accepted`**, `Location: /api/readers/closure-requests/{sagaId}` e `Retry-After: 2` (Regra #2); `GET /api/readers/closure-requests/{sagaId}` devolve `200 OK` com estado atual. Regras de segurança posicionadas acima do wildcard `GET /api/readers/{year}/{seq}`, restringindo ambos os endpoints a `LIBRARIAN`/`ADMIN` (`401`/`403`). |
| **Participante `lms-authnusers` (pronto desde `#37`)** | `User.java`, `UserService.java`, `UserSagaEventConsumer.java` | Desativação lógica (`enabled = false`, `disabledBySagaId = sagaId`) preservando registo histórico em `T_USER`, publicação de `UserAccountDisabled`/`UserAccountDisableFailed` e compensação condicional (`reactivateAccountIfDisabledBySaga` — Regra #5). |
| **Decisão Arquitetural sobre JWT pós-RF2 (`D5`)** | [`rf2-encerramento-leitor.md`](../../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md) (§5), [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) | Fecha a pendência da Iteração 2: mantém validação *stateless* com chave pública RSA (sem *blacklist* síncrona, preservando `ASR-AVAIL`). Novos *logins* devolvem imediatamente `401 Unauthorized`; um JWT já emitido expira naturalmente (melhoria futura: reduzir TTL + *refresh token*). |

### 1.2 Contratos CDC / Pact (`ISSUE-12` / `#41` — lado RF2)

| Contrato | Direção (Consumidor → Fornecedor) | Eventos cobertos / alterados | Estado no Pact Broker |
|---|---|---|---|
| `UsersEventsCDCDefinitionTest.java` | `lms-readers` → `lms-authnusers` | Adicionados `UserAccountDisabled` (`users.account.disabled`) e `UserAccountDisableFailed` (`users.account.disable.failed`) além de `UserUpdated` | ✅ **3/3 OK** |
| `ReadersMessageProviders.java` | `lms-authnusers` → `lms-readers` | Adicionados `ReaderClosureRequested`, `ReaderMembershipClosed` e `ReaderClosureCancelled` (verificando código real via `OutboxCapture` e `findBySagaIdForUpdate`) | ✅ **`ReaderClosureCancelled` OK** (saiu de `[PENDING]`) |
| `LendingsEventsCDCDefinitionTest.java` | `lms-readers` → `lms-lendings` | Adicionados `ReaderLoansVerified` (`lendings.reader.loans.verified`) e `ReaderHasActiveLoans` (`lendings.reader.has.active.loans`) | ✅ Verificado com o `lms-lendings` num Broker de ensaio local |

**Impacto imediato no pipeline da equipa:** o `can-i-deploy --to-environment development --ignore lms-lendings` passou a **`exit 0` (`Computer says yes \o/`)** para `lms-books` (+ `lms-books-query`), `lms-readers` e `lms-authnusers`, **desbloqueando o *gate* do Serviço B na `ISSUE-15` (`#44`, Rafael)**.

### 1.3 Documentação e Diagramas UML

- **Criados:** [`rf2-encerramento-leitor.md`](../../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md) (no formato do RF1), [`VP_N1_CloseReader`](../../ARQSOFT/system-to-be/Vista%20Processos/puml/VP_N1_CloseReader.puml), [`VP_N2_CloseReader`](../../ARQSOFT/system-to-be/Vista%20Processos/puml/VP_N2_CloseReader.puml), [`VP_N3_CloseReader`](../../ARQSOFT/system-to-be/Vista%20Processos/puml/VP_N3_CloseReader.puml) e [`VP_CloseReader_States`](../../ARQSOFT/system-to-be/Vista%20Processos/puml/VP_CloseReader_States.puml) (`.puml` + `.png` renderizados via `plantuml/plantuml:latest -pipe -tpng`).
- **Atualizados (sem referências obsoletas a `#38`):** [`arqsoft-documentation.md`](../../ARQSOFT/arqsoft-documentation.md), [`architectural-drivers.md`](../../ARQSOFT/system-to-be/architectural-drivers.md), [`architectural-patterns.md`](../../ARQSOFT/system-to-be/architectural-patterns.md), [`architectural-views.md`](../../ARQSOFT/system-to-be/architectural-views.md), [`domain-events-catalog.md`](../../ARQSOFT/system-to-be/domain-events-catalog.md), [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md), [`cdc-contracts.md`](../../ODSOFT/pipelines/cdc-contracts.md), [`odsoft-documentation.md`](../../ODSOFT/odsoft-documentation.md), [`planeamento.md`](../planeamento.md) e [`plano-daniel-silva.md`](../plano-daniel-silva.md).

---

## 2. Verificação e Revisão Técnica Executadas

### 2.1 Melhorias aplicadas durante a revisão final
1. **Concorrência no *fan-in* e ordem consistente de *locks*:** adicionado `ReaderClosureSagaRepository.findBySagaIdForUpdate(sagaId)` (`PESSIMISTIC_WRITE`) e adotado nos 4 *handlers* de resposta de `ReaderClosureSagaService` (evita *retries* de *optimistic lock* quando `ReaderLoansVerified` e `UserAccountDisabled` chegam em paralelo e mantém a ordem de *lock* `saga → reader` idêntica à de `cancelOverdue`). Atualizados `ReadersMessageProviders.java` e o diagrama `VP_N3_CloseReader`.
2. **Alinhamento da fronteira de *timeout*:** corrigido `deadline <= :now` para `deadline < :now` em `findOverdueLocked`, ficando consistente com `ReaderClosureSaga.isOverdue(Instant now)` (`now.isAfter(deadline)`).
3. **Ordem de regras em `SecurityConfig`:** movidas as rotas `POST /api/readers/{year}/{seq}/closure-requests` e `GET /api/readers/closure-requests/{sagaId}` para **antes** de `GET /api/readers/{year}/{seq}`, evitando sombreamento por padrão de 2 segmentos.
4. **Cobertura de asserções em `ReaderClosureSagaIT`:** validação explícita dos campos JSON gravados na Outbox (`ReaderClosureRequested`, `ReaderMembershipClosed`, `ReaderClosureCancelled`), sequência realista `ReaderLoansVerified → UserAccountDisableFailed → ReaderLoansVerified tardio`, fronteira exata `deadline` vs. `deadline + 1 ms`, e verificação `401`/`403` também no `GET`.
5. **Consistência documental:** corrigida âncora partida em `rf2-encerramento-leitor.md` (decisão D5), identificada a execução Pact como pré-commit e atualizadas as referências antigas a `#38` em `odsoft-documentation.md`, `add-iteracao-2-avail-compat.md` e `planeamento.md`.

6. **`ReaderUpdated` nas reversões (depois da entrada do `lms-lendings`):** se o leitor mudasse a meio da Saga (por exemplo, o nome), o `lms-lendings` guardava `PENDING_CLOSURE` e, cancelada a Saga, continuava a recusar empréstimos. O mesmo acontecia ao cancelar a RF3, com o bloqueio. `ReaderClosureSagaService.revertReaderToActive` e `ReaderServiceImpl.unblockReaderForLossCompensation` passaram a publicar o estado final. Reproduzido antes e confirmado depois com os serviços reais.

### 2.2 Resultados das suites (`2026-12-28`)
- **`lms-readers` (`./mvnw -B clean verify` → `BUILD SUCCESS`):**
  - **50/50 testes unitários + CDC consumidor** (`ReaderClosureSagaTest` 5, `ReaderDetailsTest` 9, `ReaderLendingTest` 5, `OutboxRelayTest` 8, `NotificationConfigAndSenderTest` 4, `AuthnUsersAccountClientTest` 6, `BooksEventsCDCDefinitionTest` 2, `LendingsEventsCDCDefinitionTest` 8, `UsersEventsCDCDefinitionTest` 3).
  - **30/30 testes de integração** (`ReaderClosureSagaIT` 8, `LMSReadersIntegrationIT` 4, `ReaderResilienceIT` 11, `ReaderLendingQueriesIT` 7).
  - **PITest (classes de domínio):** **182/213 (85% mortos, 97% *test strength*)** — `ReaderClosureSaga` **95.7%** (45/47) e `ReaderDetails` **90.8%** (89/98).
  - **SpotBugs:** **`0` bugs / `0` warnings** (`failOnError=true`).
- **`lms-authnusers` (`bash ./mvnw -B clean verify` → `BUILD SUCCESS`):**
  - **58/58 testes**; **PITest:** **73/79 (92%)**; **SpotBugs:** **`0` bugs / `0` warnings**.
- **Pact Broker (verificado em ensaio local pré-commit `1e40a89921789e3a56233e09171b44efc4031d21-rf2`):**
  - `ReadersProducerFromPactBrokerCDCIT` e `UsersProducerFromPactBrokerCDCIT` verdes após a revisão (`findBySagaIdForUpdate`).
  - Matriz dos 3 serviços então existentes (**6 *pacts* / 16 interações verificadas**), `can-i-deploy --to-environment development --ignore lms-lendings` → **`exit 0`** para `lms-books` (+ `query`), `lms-readers` e `lms-authnusers`.
- **`lms-lendings` (`./mvnw -B clean verify` → `BUILD SUCCESS`):** **106 unitários/CDC + 38 de integração**; **PITest:** **215/220 (98%)**; **SpotBugs:** **`0`**.
- **Ensaio com os 4 serviços reais, pelo *gateway*:** sucesso (`COMPLETED` em 0,9 s), rejeição por empréstimos ativos, falha em `lms-authnusers` (`FAILED` em 0,8 s, leitor de volta a `ACTIVE`) e *timeout* com o `lms-lendings` parado, com as confirmações tardias compensadas. Detalhe na secção 7 de [`rf2-encerramento-leitor.md`](../../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md).

### 2.3 Limites resolvidos no `lms-lendings` e no `lms-readers` (`2026-12-28`)
1. **Leitor encerrado que reabria:** `CLOSED` passou a ser final em `ReaderReplica`; um `ReaderUpdated` atrasado já não volta a permitir empréstimos.
2. **Leitores desconhecidos:** o `lms-readers` publica todos os leitores ao arrancar (`ReaderSnapshotService`).
3. **Contrato em falta:** `ReaderClosureRequested`, `ReaderMembershipClosed` e `ReaderClosureCancelled` estão no *pact* do `lms-lendings` (11 *pacts*, 43 interações verificadas).

---

## 3. Tudo o que falta para concluir a `ISSUE-09` a 100%

O `lms-lendings` entrou a `2026-12-28` e já participa na Saga. Falta:

| # | Dependência / Issue | Responsável | O que falta exatamente | Motivo do bloqueio |
|---:|---|---|---|---|
| 1 | **`ISSUE-10` (`#39`)** — Novo microserviço `lms-lendings` | **Gonçalo** | Migrar para o `lms-lendings` os empréstimos ativos que ficaram no monólito (a rota `/api/lendings` já mudou). | Um leitor que só tenha empréstimos ativos no monólito é encerrado. |
| 2 | **`ISSUE-05` (`#34`)** — Topologia RabbitMQ & Padrão Saga | **Gonçalo** | Confirmar ou ajustar os nomes definitivos de *exchanges*, *queues*, DLQs, *routing keys* e nomes de eventos em `lms.rabbitmq.*` de `lms-readers` e `lms-authnusers`, removendo os marcadores `TODO(#34)`. | A `ISSUE-05` fixa formalmente a convenção comum da equipa (toda a topologia já está externalizada em propriedades). |
| 3 | **`ISSUE-02` (`#31`)** — PO / Gralha do enunciado | **Gonçalo** | Confirmar formalmente na ata de elicitação que o segundo *"Student A"* do enunciado ARQSOFT §1.3.2 corresponde a **Student B (Daniel / RF2)**. | Não bloqueia código, apenas rastreabilidade documental da atribuição individual. |

---

## 4. Como fechar o que falta

1. Alinhar as propriedades `lms.rabbitmq.*` em `lms-readers` e `lms-authnusers` com a convenção fechada na `ISSUE-05` (`#34`) e remover os marcadores `TODO(#34)`.
2. Decidir com o Gonçalo a migração dos empréstimos ativos do monólito (`#39`).
3. Repetir a verificação dos contratos no Pact Broker do projeto, pela etapa `Contracts` do Jenkins.
4. Atualizar a Secção 7 de [`rf2-encerramento-leitor.md`](../../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md), as tarefas finais de `ISSUE-09` em [`planeamento.md`](../planeamento.md) e marcar este resumo como `✅ Concluído (100%)` antes de fechar a issue `#38`.
