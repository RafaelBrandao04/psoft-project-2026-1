# Resumo da `ISSUE-09` (`#38`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-09` ([#38](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/38)) — `[ARQSOFT] Implementação do RF2 (Student B*): Encerramento de Filiação de Leitor e Desativação de Conta via Saga`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Critérios / ASRs:** `ARQSOFT 2.1, 2.2` (+ fecho dos contratos RF2 de `ISSUE-12` / `#41`, `ASR-AVAIL`, `ASR-COMPAT`)  
> **Data de atualização:** `2027-01-02`  
> **Progresso atual:** ✅ **Concluído: implementado nos 3 serviços, validado na CI e ensaiado em Staging (2 réplicas por serviço)** *(iniciador em `lms-readers`, participantes em `lms-authnusers` e `lms-lendings`, testes unitários/PITest/integração, 15 pacts / 60 interações verificados na etapa `Contracts` do Jenkins, diagramas UML `.puml` + `.png` alinhados com o código, especificação [`rf2-encerramento-leitor.md`](../../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md), decisão JWT **D5** e registo dos 4 cenários reais arquivado em [`evidence/rf2-staging-run.txt`](../../ARQSOFT/system-to-be/functional-requirements/evidence/rf2-staging-run.txt))*

---

## 1. Tudo o que foi feito

### 1.1 Implementação do Iniciador da Saga RF2 em `lms-readers` (e integração com `lms-authnusers`)

| Área | Ficheiros principais | O que garante (`ARQSOFT 2.1 / 2.2` + 10 regras das Sagas) |
|---|---|---|
| **Domínio & Persistência (`lms-readers`)** | `ReaderClosureSagaStatus.java`, `ReaderClosureSaga.java`, `ReaderClosureSagaRepository.java`, `ReaderDetails.java`, `ReaderRepository.java` | Tabela `reader_closure_sagas` com `sagaId` **UUID gerado no backend** (Regra #9), rastreio *fan-in* (`loansVerified`, `accountDisabled`), bloqueio pessimista no arranque (`findByReaderNumberForUpdate`) e nas respostas (`findBySagaIdForUpdate`, evitando corridas e *deadlocks*), `FOR UPDATE SKIP LOCKED` com fronteira estrita `deadline < :now` para *timeouts* multi-réplica, e guarda `PENDING_CLOSURE` em `ReaderDetails.applyPatch` (impede que a edição do perfil mude o `username` a meio da Saga). |
| **Serviço, Consumidor, Scheduler & Topologia RabbitMQ** | `ReaderClosureSagaService.java`, `ReaderClosureTimeoutScheduler.java`, `ReaderDomainEventsConsumer.java`, `RabbitmqProperties.java`, `RabbitmqConfig.java`, `application.properties`, `test/resources/application.properties` | **Coreografia *fan-out/fan-in* sem orquestrador** (Regras #1 e #4): `ReaderClosureRequested`, `ReaderMembershipClosed` e `ReaderClosureCancelled` publicados via **Transactional Outbox** (Regra #7); 4 *bindings* RF2 (`ReaderLoansVerified`, `ReaderHasActiveLoans`, `UserAccountDisabled`, `UserAccountDisableFailed`) na fila durável `lms.readers.sagas.queue` com DLQ e **consumidores idempotentes** (Regra #8); rejeição `REJECTED` sem evento de cancelamento (Regra #5); falha parcial `FAILED` com cancelamento; *timeout* `CANCELLED` (`SAGA_TIMEOUT`) tratado pelo serviço que espera (Regra #6); confirmações tardias reenviam `ReaderClosureCancelled` idempotentemente (Regra #10). |
| **Process API (`202 Accepted`) & Segurança** | `ReaderClosureController.java`, `ReaderClosureView.java`, `SecurityConfig.java` | `POST /api/readers/{year}/{seq}/closure-requests` devolve **`202 Accepted`**, `Location: /api/readers/closure-requests/{sagaId}` e `Retry-After: 2` (Regra #2); `GET /api/readers/closure-requests/{sagaId}` devolve `200 OK` com estado atual. Regras de segurança posicionadas acima do wildcard `GET /api/readers/{year}/{seq}`, restringindo ambos os endpoints a `LIBRARIAN`/`ADMIN` (`401`/`403`). |
| **Participante `lms-authnusers` (pronto desde `#37`)** | `User.java`, `UserService.java`, `UserSagaEventConsumer.java` | Desativação lógica (`enabled = false`, `disabledBySagaId = sagaId`) preservando registo histórico em `T_USER`, publicação de `UserAccountDisabled`/`UserAccountDisableFailed` e compensação condicional (`reactivateAccountIfDisabledBySaga` — Regra #5). |
| **Decisão Arquitetural sobre JWT pós-RF2 (`D5`)** | [`rf2-encerramento-leitor.md`](../../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md) (§5), [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) | Fecha a pendência da Iteração 2: mantém validação *stateless* com chave pública RSA (sem *blacklist* síncrona, preservando `ASR-AVAIL`). Novos *logins* devolvem imediatamente `401 Unauthorized`; um JWT já emitido expira naturalmente (melhoria futura: reduzir TTL + *refresh token*). |

### 1.2 Contratos CDC / Pact (`ISSUE-12` / `#41` — lado RF2)

| Contrato | Direção (Consumidor → Fornecedor) | Eventos cobertos / alterados | Estado no Pact Broker |
|---|---|---|---|
| `UsersEventsCDCDefinitionTest.java` | `lms-readers` → `lms-authnusers` | `UserAccountDisabled` (`users.account.disabled`) e `UserAccountDisableFailed` (`users.account.disable.failed`) além de `UserUpdated` (+ 9 interações REST de `TM-06`) | ✅ **Verificado no Jenkins (`#41`)** |
| `ReadersMessageProviders.java` | `lms-authnusers` → `lms-readers` e `lms-lendings` → `lms-readers` | `ReaderClosureRequested`, `ReaderMembershipClosed` e `ReaderClosureCancelled` (verificando código real via `OutboxCapture` e `findBySagaIdForUpdate`) | ✅ **Verificado no Jenkins (`#41`)** |
| `LendingsEventsCDCDefinitionTest.java` | `lms-readers` → `lms-lendings` | `ReaderLoansVerified` (`lendings.reader.loans.verified`) e `ReaderHasActiveLoans` (`lendings.reader.has.active.loans`) | ✅ **Verificado no Jenkins (`#41`)** |

**Impacto no pipeline da equipa:** todos os **15 *pacts* e 60 interações** (51 de eventos + 9 REST) entre os 4 serviços foram verificados na etapa `Contracts` do Jenkins (`2026-12-30`, [`contracts-ci-passing.txt`](../../ODSOFT/pipelines/evidence/contracts-ci-passing.txt) e [`contracts-ci-rest.txt`](../../ODSOFT/pipelines/evidence/contracts-ci-rest.txt)), com `can-i-deploy` ativo sem `--ignore` nos pipelines de promoção (`#44`).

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

### 2.2 Resultados das suites e ensaios reais (`2027-01-01` / `2027-01-02`)
- **`lms-readers` (`./mvnw -B clean verify` → `BUILD SUCCESS`, `2027-01-01`; unitários/CDC, PITest e SpotBugs repetidos em `2027-01-02` após `a4be379`):**
  - **160 testes** (`128` unitários/CDC + `32` de integração, incluindo `ReaderClosureSagaTest` 5, `ReaderDetailsTest` 9 e `ReaderClosureSagaIT` 8 — 22 testes RF2/domínio).
  - **PITest (classes de domínio):** **182/213 (85,4% mortos, 97% *test strength*)** — `ReaderClosureSaga` **95,7%** (45/47) e `ReaderDetails` **90,8%** (89/98).
  - **SpotBugs:** **`0` bugs / `0` warnings** (`failOnError=true`).
- **`lms-authnusers` (`./mvnw -B clean verify` → `BUILD SUCCESS`, `2027-01-01`):**
  - **88 testes** (`86` unitários/CDC + `2` de integração, incluindo `UserDeactivationAndOutboxTest` e contratos Pact RF2); **PITest:** **73/79 (92,4%, 0 sobreviventes)**; **SpotBugs:** **`0` bugs / `0` warnings**.
- **`lms-lendings` (`./mvnw -B clean verify` → `BUILD SUCCESS`, `2027-01-02`; unitários/CDC e PITest repetidos após `a4be379`):** **265 testes** (`189` unitários/CDC + `76` de integração); inclui `LMSLendingsIntegrationIT.CloseMembershipSaga` (8 testes RF2, um deles sobre o histórico preservado depois do encerramento) e contratos Pact `ReadersEventsCDCDefinitionTest` / `LendingsMessageProviders`; **PITest:** **373/392 (95%, 99% *test strength*)**; **SpotBugs:** **`0` bugs / `0` warnings**.
- **Contratos Pact na CI Jenkins (`2026-12-30`):** **15 *pacts* e 60 interações** verificadas sem falhas (`ae135ab` e `5a4deb8`, registos em [`contracts-ci-passing.txt`](../../ODSOFT/pipelines/evidence/contracts-ci-passing.txt) e [`contracts-ci-rest.txt`](../../ODSOFT/pipelines/evidence/contracts-ci-rest.txt)).
- **Execução real em Staging (`2027-01-02`, Docker Swarm com 2 réplicas por serviço e 2 *gateways*, `lms-readers` e `lms-authnusers` no *commit* `9a8b65c` — registo arquivado em [`evidence/rf2-staging-run.txt`](../../ARQSOFT/system-to-be/functional-requirements/evidence/rf2-staging-run.txt)):**
  - Caminho feliz (`2027/4`): `COMPLETED` em `0,60 s`, *login* recusado (`401`) e novo empréstimo recusado (`403`).
  - Empréstimo ativo (`2027/5`, empréstimo `2027/2`): `REJECTED` em `0,41 s`, leitor e conta preservados em `ACTIVE`.
  - Falha induzida em `lms-authnusers` (`2027/6`): `UserAccountDisableFailed` → `FAILED` em `0,38 s`, compensação em `lms-readers` e `lms-lendings` (`closure_saga_id = NULL`, `ACTIVE`).
  - *Timeout* com as 2 réplicas de `lms-lendings` paradas (`2027/7`): `CANCELLED` (`SAGA_TIMEOUT`) aos `61,38 s`; ao voltar, as confirmações tardias foram compensadas e todas as filas/DLQs terminaram com `0` mensagens.
- **Disponibilidade sob queda total de `lms-lendings` (`#56`, `v1.0-frozen`, `2027-01-01`):** RF2 terminou `COMPLETED` em `0,7 s` (`r1`) e `0,8 s` (`r2`) após o serviço voltar (`55,4–55,9 s` de duração total, consistente nos 3 serviços).

### 2.3 Limites resolvidos no `lms-lendings` e no `lms-readers` (`2026-12-28` / `2027-01-02`)
1. **Leitor encerrado que reabria:** `CLOSED` passou a ser final em `ReaderReplica`; um `ReaderUpdated` atrasado já não volta a permitir empréstimos.
2. **Leitores desconhecidos:** o `lms-readers` publica todos os leitores ao arrancar (`ReaderSnapshotService`).
3. **Contratos completos:** os 7 eventos da RF2 estão cobertos nos *pacts* dos 3 serviços (15 *pacts* e 60 interações verificados na CI, [`cdc-contracts.md`](../../ODSOFT/pipelines/cdc-contracts.md)).
4. **Diagramas alinhados com o código (`2027-01-02`):** `VP_N2_CloseReader`, `VP_N3_CloseReader` e `VP_CloseReader_States` (`.puml` + `.png`) atualizados com `ReaderUpdated` nas 3 reversões e `findBySagaIdForUpdate` nos 4 *handlers* de `ReaderClosureSagaService`.

---

## 3. Dependências da `ISSUE-09`

Todas resolvidas; nenhuma impede o fecho da issue `#38`:

| # | Dependência / Issue | Responsável | Estado final | Motivo do bloqueio |
|---:|---|---|---|---|
| 1 | ✅ **`ISSUE-10` (`#39`)** — Novo microserviço `lms-lendings` | **Gonçalo** | Concluído: participa na Saga RF2, verifica empréstimos ativos e preserva histórico. Os ambientes da `#43` não incluem o monólito. | — |
| 2 | ✅ **`ISSUE-05` (`#34`)** — Topologia RabbitMQ & Padrão Saga | **Gonçalo** | Concluído: Messaging (`TM-08`) e padrão comum das Sagas (`TM-09`) justificados na [Iteração 3](../../ARQSOFT/system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md); nomes confirmados no código e no *broker* ([catálogo, secção 2.1](../../ARQSOFT/system-to-be/domain-events-catalog.md#21-topologia-rabbitmq-em-uso)). | — |
| 3 | ✅ **`ISSUE-02` (`#31`)** — PO / Gralha do enunciado | **Gonçalo** | Registado formalmente como **Q9 / P9** (e **Q12 / P12**) em [`quality-scenarios.md`](../../ARQSOFT/system-to-be/quality-scenarios.md#1-perguntas-ao-po) — vale como pressuposto do grupo enquanto não houver resposta do PO. | — |

---

## 4. Como fechar

1. Marcar as tarefas e fechar a issue `#38` no GitHub. As tarefas em [`planeamento.md`](../planeamento.md) estão todas feitas e a evidência real dos 4 cenários está arquivada em [`evidence/rf2-staging-run.txt`](../../ARQSOFT/system-to-be/functional-requirements/evidence/rf2-staging-run.txt).
2. A verificação dos contratos pela etapa `Contracts` do Jenkins foi fechada na `#41`, a `2026-12-30` ([registo](../../ODSOFT/pipelines/cdc-contracts.md#45-verificação-e-bloqueio-na-ci-jenkins-2026-12-30)).
