# RF2 — Encerramento de Filiação de Leitor e Desativação de Conta (Saga coreografada)

> **Issue:** `ISSUE-09` ([#38](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/38)) · **Cadeira:** ARQSOFT (Projeto 2)  
> **Autor:** Daniel Silva (`1231046`) · *Student B\** (o enunciado repete "Student A": [`#31`, Q9](../quality-scenarios.md#1-perguntas-ao-po))  
> **Critérios da Grelha P2:** `2.1` Implementação das decisões e padrões · `2.2` Requisitos funcionais · `2.3` CDC (Pact)  
> **Estado:** 🟢 **Implementado nos 3 serviços, validado por contratos Pact na CI e ensaiado em Staging (2 réplicas por serviço, pelo *gateway*)** — sucesso, rejeição, falha em `lms-authnusers` e *timeout* com compensação arquivados em [`evidence/rf2-staging-run.txt`](evidence/rf2-staging-run.txt) (secção 7).

*"As a librarian, I want to close a reader’s membership and disable their corresponding user account through a single request. The process must verify that the reader has no active loans, close the membership, and disable the account while preserving the loan history."*

---

## 1. Process API (`TM-03`)

| Pedido | Resposta |
|---|---|
| `POST /api/readers/{year}/{seq}/closure-requests` (papel `LIBRARIAN` ou `ADMIN`) | **`202 Accepted`**, `Location: /api/readers/closure-requests/{sagaId}`, `Retry-After: 2` e estado `PENDING` no corpo (`loansVerified: false`, `accountDisabled: false`) |
| `GET /api/readers/closure-requests/{sagaId}` (papel `LIBRARIAN` ou `ADMIN`) | `200 OK` com `status` (`PENDING`, `COMPLETED`, `REJECTED`, `FAILED`, `CANCELLED`), `loansVerified`, `accountDisabled`, datas e `failureReason` |

Recusas síncronas, antes de qualquer Saga começar: `404` (leitor ou Saga inexistente), `409` (leitor já `CLOSED`, já `PENDING_CLOSURE` ou com Saga `PENDING`), `401`/`403` (sem token / papel `READER`). Durante `PENDING_CLOSURE`, `PATCH /api/readers` devolve `409 Conflict`, para que o perfil (e o `username`) não seja alterado por esta rota a meio da Saga (decisão D3).

---

## 2. Passos (Fan-out / Fan-in)

| # | Serviço | Transação local | Evento publicado (Outbox) |
|---|---|---|---|
| 1 | `lms-readers` | Bloqueia o leitor (`SELECT … FOR UPDATE`), verifica que não há Saga `PENDING`, muda `membershipStatus` para `PENDING_CLOSURE`, grava `ReaderClosureSaga` em `PENDING` com prazo | `ReaderClosureRequested` |
| 2a | `lms-lendings` | Sem empréstimos ativos: guarda a `sagaId` na cópia local do leitor (`closure_saga_id`), o que impede novos empréstimos durante a Saga | `ReaderLoansVerified` *(fan-out paralelo)* |
| 2b | `lms-lendings` | Com empréstimos ativos: não altera estado | `ReaderHasActiveLoans` |
| 3a | `lms-readers` | Recebe `ReaderLoansVerified`: marca `loansVerified = true`; se `accountDisabled` já for `true`, fecha o leitor (`CLOSED`) e a Saga (`COMPLETED`) | `ReaderMembershipClosed` *(quando ambos confirmam)* |
| 3b | `lms-authnusers` | Recebe `ReaderLoansVerified` em paralelo: desativa conta logicamente (`enabled = false`, `disabledBySagaId = sagaId`, preservando o registo em `T_USER`) | `UserAccountDisabled` ou `UserAccountDisableFailed` |
| 4a | `lms-readers` | Recebe `UserAccountDisabled`: marca `accountDisabled = true`; se `loansVerified` já for `true`, fecha o leitor (`CLOSED`) e a Saga (`COMPLETED`) | `ReaderMembershipClosed` *(quando ambos confirmam)* |
| 4b | `lms-readers` | Recebe `ReaderHasActiveLoans`: reverte leitor para `ACTIVE`, Saga `REJECTED` (ninguém alterou estado) | `ReaderUpdated` |
| 4c | `lms-readers` | Recebe `UserAccountDisableFailed`: reverte leitor para `ACTIVE`, Saga `FAILED` | `ReaderClosureCancelled`, `ReaderUpdated` |
| T | `lms-readers` | Sem confirmação completa até ao prazo (60 s, configurável): reverte leitor para `ACTIVE`, Saga `CANCELLED` (`SAGA_TIMEOUT`) | `ReaderClosureCancelled`, `ReaderUpdated` |
| T' | `lms-lendings` / `lms-authnusers` | Compensam **apenas** se alteraram estado para essa `sagaId` (`lms-lendings` liberta `closure_saga_id`; `lms-authnusers` reativa `enabled = true`) | — |

`ReaderUpdated` acompanha todas as reversões porque, embora `PATCH /api/readers` seja recusado com `409 Conflict` durante `PENDING_CLOSURE` (decisão D3), uma alteração de identidade originada em `lms-authnusers` (`UserUpdated`, aplicada por `ReaderServiceImpl.syncUserIdentity` — por exemplo, mudança de nome) publica `ReaderUpdated` com `membershipStatus: PENDING_CLOSURE`. Sem um evento mais recente a repor `ACTIVE`, a cópia do `lms-lendings` ficava nesse estado e continuava a recusar empréstimos a um leitor ativo.

**Código:**
- `lms-readers`: [`ReaderClosureController`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/api/ReaderClosureController.java), [`ReaderClosureView`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/api/ReaderClosureView.java), [`ReaderClosureSagaService`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/services/ReaderClosureSagaService.java), [`ReaderClosureSaga`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/model/ReaderClosureSaga.java), [`ReaderClosureSagaStatus`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/model/ReaderClosureSagaStatus.java), [`ReaderClosureSagaRepository`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/repositories/ReaderClosureSagaRepository.java), [`ReaderClosureTimeoutScheduler`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/infrastructure/messaging/ReaderClosureTimeoutScheduler.java), [`ReaderDomainEventsConsumer`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/infrastructure/messaging/ReaderDomainEventsConsumer.java).
- `lms-authnusers`: [`UserSagaEventConsumer`](../../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/usermanagement/infrastructure/messaging/UserSagaEventConsumer.java), [`UserService`](../../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/usermanagement/services/UserService.java), [`User`](../../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/usermanagement/model/User.java).
- `lms-lendings`: [`ReaderClosureService`](../../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/services/ReaderClosureService.java), [`ReaderReplica`](../../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/replicas/model/ReaderReplica.java).
- Eventos e *routing keys*: [catálogo de eventos](../domain-events-catalog.md), secção 3.4 A.

---

## 3. Regras obrigatórias das Sagas

| Regra | Como é cumprida no RF2 |
|---|---|
| 1. Coreografia | Não há orquestrador: `lms-readers`, `lms-lendings` e `lms-authnusers` reagem a eventos no *exchange* `lms.events`. |
| 2. `202 Accepted` | O `POST` devolve `202` com `Location` para `/api/readers/closure-requests/{sagaId}` e `Retry-After: 2`. |
| 3. Estado `PENDING` | O leitor fica em `PENDING_CLOSURE` e a Saga em `PENDING` até `lms-lendings` e `lms-authnusers` confirmarem; só então passa a `CLOSED` / `COMPLETED`. |
| 4. *Fan-out/fan-in* | `ReaderLoansVerified` dispara em paralelo para `lms-readers` e `lms-authnusers`. A entidade `ReaderClosureSaga` aceita as duas confirmações em qualquer ordem (`loansVerified` + `accountDisabled`). |
| 5. Compensação só de quem alterou | Em `REJECTED` (`ReaderHasActiveLoans`), nenhum evento de cancelamento é publicado. Em `FAILED`/`CANCELLED`, `lms-authnusers` só reativa se `disabledBySagaId == sagaId`. |
| 6. *Timeout* pelo serviço que espera | `ReaderClosureTimeoutScheduler` em `lms-readers` verifica a cada 5 s as Sagas `PENDING` fora de prazo (`SELECT … FOR UPDATE SKIP LOCKED`). |
| 7. Outbox | `ReaderClosureRequested`, `ReaderMembershipClosed` e `ReaderClosureCancelled` são gravados na mesma transação que a mudança de estado e publicados pelo `OutboxRelay` com *publisher confirms* e tentativas limitadas. |
| 8. Consumidores idempotentes | `IdempotentEventProcessor` reclama o `eventId` em `processed_events` na mesma transação que aplica a alteração. |
| 9. IDs no backend | `sagaId` é um UUID gerado em `ReaderClosureSagaService.start(...)` antes de gravar e viaja como `correlationId` em todos os eventos. |
| 10. Sem compensação de compensações | `ReaderClosureCancelled` sai via Outbox. Uma confirmação tardia (`ReaderLoansVerified` ou `UserAccountDisabled`) recebida em `CANCELLED`/`FAILED` provoca o reenvio idempotente do cancelamento. |

---

## 4. Vista de Processos

Fontes PlantUML em [`Vista Processos/puml/`](../Vista%20Processos/puml/).

- **Nível 1** (sistema):
  ![VP_N1_CloseReader.png](../Vista%20Processos/png/VP_N1_CloseReader.png)
- **Nível 2** (contentores — fan-out/fan-in, rejeição, falha parcial e *timeout*):
  ![VP_N2_CloseReader.png](../Vista%20Processos/png/VP_N2_CloseReader.png)
- **Nível 3** (componentes internos de `lms-readers` com Outbox):
  ![VP_N3_CloseReader.png](../Vista%20Processos/png/VP_N3_CloseReader.png)
- **Estados da Saga** em `lms-readers`:
  ![VP_CloseReader_States.png](../Vista%20Processos/png/VP_CloseReader_States.png)

---

## 5. Decisões

| # | Decisão | Alternativa rejeitada | Porquê |
|---|---|---|---|
| D1 | *Fan-out/fan-in* após verificação de empréstimos (`lms-readers` e `lms-authnusers` reagem em paralelo a `ReaderLoansVerified`) | Encadeamento sequencial `lms-readers → lms-lendings → lms-authnusers → lms-readers` | Cumpre a Regra #4 das Sagas, reduzindo latência total. Como as duas confirmações podem chegar em qualquer ordem, `ReaderClosureSaga` regista ambos os marcos (`loansVerified` e `accountDisabled`) antes de concluir. |
| D2 | Bloqueio pessimista do leitor (`findByReaderNumberForUpdate`) no arranque, fecho e reversão | Só verificação `existsByReaderNumberAndStatus` | Serializa pedidos simultâneos de encerramento para o mesmo leitor e evita corridas entre duas respostas paralelas. |
| D3 | Recusar `PATCH /api/readers` (`409 Conflict`) enquanto `PENDING_CLOSURE` | Permitir edição do perfil durante a Saga | Evita que a edição do perfil mude o `username` (chave de negócio enviada a `lms-authnusers`) a meio da Saga. Não cobre as rotas do próprio `lms-authnusers`, que não conhece a Saga (secção 6). |
| D4 | Confirmações tardias em `CANCELLED`/`FAILED` reenviam `ReaderClosureCancelled` | Ignorar mensagens tardias | Em execução multi-réplica ou atraso de rede, um participante pode aplicar o passo depois de o *timeout* disparar. Reenviar o cancelamento (idempotente) repõe consistência eventual sem compensar compensações. |
| D5 | **JWT já emitido após RF2:** manter validação *stateless* com chave pública RSA (sem *blacklist* síncrona) | Consultar `lms-authnusers` ou Redis partilhado em cada pedido HTTP | Fecha a questão em aberto da [ADD Iteração 2](../ADD/add-iteracao-2-avail-compat.md) (secção 3.4, `TM-04`): preserva `ASR-AVAIL` (sem acoplamento síncrono nem ponto único de falha na validação de tokens). Novos *logins* passam imediatamente a devolver `401 Unauthorized`; o compromisso é que um JWT já emitido permanece válido até expirar (10 h). Melhoria futura recomendada: reduzir TTL do JWT (ex.: 15 min) com *refresh token*. |

---

## 6. Limites conhecidos

- **Janela visível nos participantes (isolamento parcial):** durante a Saga, o leitor fica visível como `PENDING_CLOSURE` em `lms-readers` (e `closure_saga_id` impede novos empréstimos em `lms-lendings`), e em `lms-authnusers` a conta pode ficar desativada (`enabled = false`) antes de a filiação fechar. Em caso de cancelamento ou *timeout*, esse estado intermédio mantém-se até à compensação (< 1 s numa falha de participante; até ~65 s num *timeout*, conforme [ADD Iteração 3, secção 4.3](../ADD/add-iteracao-3-elast-messaging-saga.md#43-consistência-eventual-idempotência-e-isolamento)).
- **Compensação em DLQ:** se `ReaderClosureCancelled` esgotar as 5 tentativas num consumidor e for encaminhado para a DLQ, a compensação não ocorre automaticamente e exige reenvio manual. O script [`messaging-check.sh`](../../../../infra/environments/messaging-check.sh) deteta mensagens em DLQ e eventos `FAILED` na Outbox, faltando a execução contínua no servidor ([revisão ADD, secção 2.3](../../evaluation/add-review.md#23-tm-09--sagas-por-coreografia)).
- **`username` alterado no `lms-authnusers` a meio da Saga:** `PATCH /api/users/me` e `PUT /api/admin/users/{id}` não verificam se há um encerramento a decorrer. Se o `username` mudar antes de a conta ser desativada, o `lms-authnusers` não a encontra, responde `UserAccountDisableFailed` e a Saga termina em `FAILED`, com compensação; basta repetir o pedido. Depois de desativada, só um administrador o pode mudar; se a Saga ainda for cancelada, a reativação procura pelo nome antigo e a conta fica desativada, a reativar manualmente. Melhoria proposta: procurar a conta a reativar por `disabledBySagaId`, em vez de por `username`.
- **Janela de validade de JWT pré-existente:** ver decisão D5 (novos *logins* são bloqueados de imediato; tokens antigos expiram naturalmente).
- **Granularidade do *timeout*:** o cancelamento ocorre até 5 s após `deadline` (intervalo do *scheduler*).
- **Empréstimos do monólito:** só no ambiente local (`dev-up.sh`), os empréstimos de demonstração do P1 existem no monólito e o `lms-lendings` não os conhece, por isso um leitor que só tenha um desses é encerrado. Não há dados para migrar: o monólito usa uma base de dados em memória, que recomeça a cada arranque, e deixou de receber `/api/lendings`. Os ambientes de desenvolvimento, *staging* e produção ([environments](../../../ODSOFT/provisioning/environments.md)) não têm monólito.
- **Cópia de leitores no `lms-lendings`:** ao arrancar, o `lms-readers` volta a publicar todos os leitores ([`ReaderSnapshotService`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/services/ReaderSnapshotService.java)), com a data mais antiga possível, para só preencher os que faltam. Se o `lms-lendings` for instalado com o `lms-readers` já a correr, é preciso reiniciar o `lms-readers`; até lá, os empréstimos a esses leitores são recusados com `404`.

---

## 7. Evidência

**Testes automáticos (`./mvnw -B clean verify` com JDK 21):**

| Teste | Tipo | O que prova |
|---|---|---|
| [`ReaderClosureSagaTest`](../../../../services/lms-readers/src/test/java/pt/psoft/g1/psoftg1/readermanagement/model/ReaderClosureSagaTest.java) (5) | Unitário de domínio (`lms-readers`); alvo PITest | Construção, validações, `deadline`, *fan-in* nas duas ordens, `reject`/`fail`/`cancel` com valores por omissão e truncagem, guardas de estado terminal. |
| [`ReaderDetailsTest`](../../../../services/lms-readers/src/test/java/pt/psoft/g1/psoftg1/readermanagement/model/ReaderDetailsTest.java) (9) | Unitário de domínio (`lms-readers`); alvo PITest | Ciclo `ACTIVE → PENDING_CLOSURE → CLOSED/ACTIVE` e bloqueio de `applyPatch` em `PENDING_CLOSURE` e `CLOSED`. |
| [`ReaderClosureSagaIT`](../../../../services/lms-readers/src/test/java/pt/psoft/g1/psoftg1/ReaderClosureSagaIT.java) (8) | Integração (`lms-readers`: REST + BD H2 + Outbox + consumidor) | Caminho feliz nas duas ordens do *fan-in*; rejeição por empréstimos ativos (sem cancelamento); falha em `lms-authnusers` com compensação; *timeout* com confirmações tardias; leitor publicado como `ACTIVE` em cada reversão, incluindo depois de `UserUpdated` a meio da Saga; idempotência; recusas `401`/`403`/`404`/`409` e bloqueio de `PATCH` em `PENDING_CLOSURE`. |
| [`UserDeactivationAndOutboxTest`](../../../../services/lms-authnusers/src/test/java/pt/psoft/g1/psoftg1/usermanagement/model/UserDeactivationAndOutboxTest.java) (2) | Unitário de domínio (`lms-authnusers`); alvo PITest | Desativação lógica preservando `username` e reativação condicional apenas pela `sagaId` proprietária (Regra #5). |
| [`LMSLendingsIntegrationIT.CloseMembershipSaga`](../../../../services/lms-lendings/src/test/java/pt/psoft/g1/psoftg1/LMSLendingsIntegrationIT.java) (8) | Integração (`lms-lendings`: REST + BD H2 + Outbox + consumidor) | Rejeição com empréstimos ativos; bloqueio temporário até cancelamento; fecho definitivo `CLOSED` que não reabre com `ReaderUpdated` atrasado; **histórico preservado:** um empréstimo já devolvido continua consultável, e ligado ao leitor, depois do encerramento (`theLendingHistoryIsKeptAfterTheMembershipIsClosed`); recusa de segunda Saga concorrente; leitor ainda não replicado e pedido inválido. |
| Contratos Pact RF2 nos 3 serviços (`UsersEventsCDCDefinitionTest`, `LendingsEventsCDCDefinitionTest`, `ReadersMessageProviders`, `ReadersSagaEventsCDCDefinitionTest`, `LendingsSagaEventsCDCDefinitionTest`, `UsersMessageProviders`, `ReadersEventsCDCDefinitionTest`, `LendingsMessageProviders`) | Contratos Pact V4 assíncronos | Produtor e consumidor de `ReaderClosureRequested`, `ReaderLoansVerified`, `ReaderHasActiveLoans`, `UserAccountDisabled`, `UserAccountDisableFailed`, `ReaderMembershipClosed` e `ReaderClosureCancelled`. |

- **`lms-readers` (`2027-01-01`, unitários/CDC, PITest e SpotBugs repetidos em `2027-01-02` após `a4be379`):** `BUILD SUCCESS`, **160 testes** (`128` unitários/CDC + `32` integração), **PITest 85,4% (182/213 mortos, 97% *test strength*)** — `ReaderClosureSaga` **95,7%** (45/47) e `ReaderDetails` **90,8%** (89/98); **SpotBugs: 0 bugs / 0 warnings**.
- **`lms-authnusers` (`2027-01-01`):** `BUILD SUCCESS`, **88 testes** (`86` unitários/CDC + `2` integração), **PITest 92,4% (73/79 mortos, 0 sobreviventes)**, **SpotBugs: 0 bugs / 0 warnings**.
- **`lms-lendings` (`2027-01-02`, unitários/CDC e PITest repetidos após `a4be379`):** `BUILD SUCCESS`, **265 testes** (`189` unitários/CDC + `76` integração), **PITest 95% (373/392 mortos, 99% *test strength*)**, **SpotBugs: 0 bugs / 0 warnings**.

**Verificação de contratos CDC na CI Jenkins (`2026-12-30`):**

- Todos os **15 *pacts* e 60 interações** (51 eventos assíncronos + 9 interações HTTP REST de `TM-06`) entre os 4 serviços foram verificados na etapa `Contracts` do Jenkins sem falhas, incluindo todos os 7 tipos de evento da RF2 nos três serviços participantes ([`contracts-ci-passing.txt`](../../../ODSOFT/pipelines/evidence/contracts-ci-passing.txt), *commit* `ae135ab`; [`contracts-ci-rest.txt`](../../../ODSOFT/pipelines/evidence/contracts-ci-rest.txt), *commit* `5a4deb8`; matriz completa e `can-i-deploy` em [`cdc-contracts.md`](../../../ODSOFT/pipelines/cdc-contracts.md)).

**Execução real em Staging (`2027-01-02`, Docker Swarm com 2 réplicas de cada serviço e 2 *gateways* Traefik em `http://localhost:8300`, `lms-readers` e `lms-authnusers` no *commit* `9a8b65c`, `lms-lendings` e `lms-books` com as imagens locais de `2026-12-30`; registo integral arquivado em [`evidence/rf2-staging-run.txt`](evidence/rf2-staging-run.txt)):**

| Cenário | Resultado observado |
|---|---|
| Leitor sem empréstimos (`2027/4`, `saga-demo.py staging rf2`) | `202` → `COMPLETED` em `0,60 s`; conta desativada (`enabled = false`); cópia no `lms-lendings` em `CLOSED`; *login* recusado (`HTTP 401`) e novo empréstimo recusado (`HTTP 403`) |
| Leitor com 1 empréstimo ativo (`2027/5`, empréstimo `2027/2`, `--refuse`) | `202` → `REJECTED` em `0,41 s` (`Reader 2027/5 has 1 active lending(s)`); leitor `ACTIVE`, conta ativa e empréstimo ainda ativo |
| Conta em falta no `lms-authnusers` (`2027/6`, falha induzida em `users_1`) | `lms-lendings` confirmou (`loans_verified = t`) e `lms-authnusers` respondeu `UserAccountDisableFailed` → `FAILED` em `0,38 s`; compensação repôs `ACTIVE` em `lms-readers` e `lms-lendings` (`closure_saga_id = NULL`) |
| As 2 réplicas do `lms-lendings` paradas (`2027/7`, `--timeout`) | `CANCELLED` (`SAGA_TIMEOUT`) aos `61,38 s`; leitor reposto para `ACTIVE`. Ao voltar, o `lms-lendings` tratou o pedido atrasado da fila durável, o `lms-readers` reenviou `ReaderClosureCancelled` e os 3 serviços convergiram para `ACTIVE` / conta ativa |

Registos em `readers_1.reader_closure_sagas` (UTC) e estado do *broker* no fim dos 4 cenários (**0 mensagens** em todas as filas e DLQs):

| `saga_id` | Leitor | Estado | `loans_verified` | `account_disabled` | Pedido (UTC) | Fim (UTC) | Duração | Motivo |
|---|---|---|---:|---:|---|---|---:|---|
| `17acbb2b-…` | `2027/4` | `COMPLETED` | `t` | `t` | `00:11:51.226` | `00:11:51.828` | `0,60 s` | — |
| `e9768a1b-…` | `2027/5` | `REJECTED` | `f` | `f` | `00:11:59.444` | `00:11:59.857` | `0,41 s` | `Reader 2027/5 has 1 active lending(s)` |
| `a487bc45-…` | `2027/6` | `FAILED` | `t` | `f` | `00:12:03.615` | `00:12:03.992` | `0,38 s` | `Entity User with id … not found` |
| `59144334-…` | `2027/7` | `CANCELLED` | `f` | `f` | `00:12:18.882` | `00:13:20.257` | `61,38 s` | `SAGA_TIMEOUT` |

**Com o `lms-lendings` todo em baixo (campanha oficial de disponibilidade `v1.0-frozen`, cenário `lendings-down`, 2 repetições — [`r1`](../../../../campaigns/availability/results/20270101-015558_staging-lendings-down_r1/result.json) e [`r2`](../../../../campaigns/availability/results/20270101-015951_staging-lendings-down_r2/result.json)):** a RF2 foi pedida já sem `lms-lendings`, esperou na fila durável e terminou **`0,7 s` (`r1`) e `0,8 s` (`r2`)** depois de o serviço voltar (`dependency_back`), com duração total de `55,4–55,9 s` (abaixo dos `60 s` do *timeout*) e estado consistente nos 3 serviços ([análise](../../evaluation/availability-experiments.md)).

**Para repetir ao vivo:** `python infra/environments/saga-demo.py staging rf2` mostra o estado em cada serviço, do pedido ao fim; `--refuse` mostra a recusa por empréstimo ativo e `--timeout` o cancelamento com um participante parado. A falha na conta (`2027/6`) não tem opção no script: cria-se um leitor, apaga-se a conta dele na base de dados `users_1` (`t_user` e linhas dependentes) e só depois se faz o `POST`; o `lms-authnusers` não a encontra e responde `UserAccountDisableFailed`.
