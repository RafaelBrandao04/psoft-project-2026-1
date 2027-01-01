# RF2 — Encerramento de Filiação de Leitor e Desativação de Conta (Saga coreografada)

> **Issue:** `ISSUE-09` ([#38](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/38)) · **Cadeira:** ARQSOFT (Projeto 2)  
> **Autor:** Daniel Silva (`1231046`) · *Student B\** (o enunciado repete "Student A": [`#31`, Q9](../quality-scenarios.md#1-perguntas-ao-po))  
> **Critérios da Grelha P2:** `2.1` Implementação das decisões e padrões · `2.2` Requisitos funcionais · `2.3` CDC (Pact)  
> **Estado:** 🟢 **Implementado nos 3 serviços e ensaiado com serviços reais pelo *gateway*** (sucesso, rejeição, falha em `lms-authnusers` e *timeout* com compensação, secção 7).

*"As a librarian, I want to close a reader's membership and disable their user account through a single request, only if the reader has no active lendings, while preserving historical lending records."*

---

## 1. Process API (`TM-03`)

| Pedido | Resposta |
|---|---|
| `POST /api/readers/{year}/{seq}/closure-requests` (papel `LIBRARIAN` ou `ADMIN`) | **`202 Accepted`**, `Location: /api/readers/closure-requests/{sagaId}`, `Retry-After: 2` e estado `PENDING` no corpo (`loansVerified: false`, `accountDisabled: false`) |
| `GET /api/readers/closure-requests/{sagaId}` (papel `LIBRARIAN` ou `ADMIN`) | `200 OK` com `status` (`PENDING`, `COMPLETED`, `REJECTED`, `FAILED`, `CANCELLED`), `loansVerified`, `accountDisabled`, datas e `failureReason` |

Recusas síncronas, antes de qualquer Saga começar: `404` (leitor ou Saga inexistente), `409` (leitor já `CLOSED`, já `PENDING_CLOSURE` ou com Saga `PENDING`), `401`/`403` (sem token / papel `READER`). Durante `PENDING_CLOSURE`, `PATCH /api/readers` devolve `409 Conflict` para impedir divergência de `username` a meio da Saga.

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

`ReaderUpdated` acompanha todas as reversões porque uma alteração do leitor a meio da Saga (por exemplo, o nome) já publicou `membershipStatus: PENDING_CLOSURE`. Sem um evento mais recente, a cópia do `lms-lendings` ficava nesse estado e recusava empréstimos a um leitor ativo.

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
| D3 | Recusar `PATCH /api/readers` (`409 Conflict`) enquanto `PENDING_CLOSURE` | Permitir edição do perfil durante a Saga | Impede que `username` (chave de negócio enviada a `lms-authnusers`) mude a meio da Saga. |
| D4 | Confirmações tardias em `CANCELLED`/`FAILED` reenviam `ReaderClosureCancelled` | Ignorar mensagens tardias | Em execução multi-réplica ou atraso de rede, um participante pode aplicar o passo depois de o *timeout* disparar. Reenviar o cancelamento (idempotente) repõe consistência eventual sem compensar compensações. |
| D5 | **JWT já emitido após RF2:** manter validação *stateless* com chave pública RSA (sem *blacklist* síncrona) | Consultar `lms-authnusers` ou Redis partilhado em cada pedido HTTP | Fecha a questão em aberto da [ADD Iteração 2](../ADD/add-iteracao-2-avail-compat.md) (secção 3.4, `TM-04`): preserva `ASR-AVAIL` (sem acoplamento síncrono nem ponto único de falha na validação de tokens). Novos *logins* passam imediatamente a devolver `401 Unauthorized`; o compromisso é que um JWT já emitido permanece válido até expirar (10 h). Melhoria futura recomendada: reduzir TTL do JWT (ex.: 15 min) com *refresh token*. |

---

## 6. Limites conhecidos

- **Janela de validade de JWT pré-existente:** ver decisão D5 (novos *logins* são bloqueados de imediato; tokens antigos expiram naturalmente).
- **Granularidade do *timeout*:** o cancelamento ocorre até 5 s após `deadline` (intervalo do *scheduler*).
- **Empréstimos do monólito:** só no ambiente local (`dev-up.sh`), os empréstimos de demonstração do P1 existem no monólito e o `lms-lendings` não os conhece, por isso um leitor que só tenha um desses é encerrado. Não há dados para migrar: o monólito usa uma base de dados em memória, que recomeça a cada arranque, e deixou de receber `/api/lendings`. Os ambientes de desenvolvimento, *staging* e produção ([environments](../../../ODSOFT/provisioning/environments.md)) não têm monólito.
- **Cópia de leitores no `lms-lendings`:** ao arrancar, o `lms-readers` volta a publicar todos os leitores ([`ReaderSnapshotService`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/services/ReaderSnapshotService.java)), com a data mais antiga possível, para só preencher os que faltam. Se o `lms-lendings` for instalado com o `lms-readers` já a correr, é preciso reiniciar o `lms-readers`; até lá, os empréstimos a esses leitores são recusados com `404`.

---

## 7. Evidência

**Testes automáticos (`./mvnw -B clean verify` em `lms-readers` e `lms-authnusers`, `2026-12-28`):**

| Teste | Tipo | O que prova |
|---|---|---|
| [`ReaderClosureSagaTest`](../../../../services/lms-readers/src/test/java/pt/psoft/g1/psoftg1/readermanagement/model/ReaderClosureSagaTest.java) (5) | Unitário de domínio; alvo PITest | Construção, validações, `deadline`, *fan-in* nas duas ordens, `reject`/`fail`/`cancel` com valores por omissão e truncagem, guardas de estado terminal. |
| [`ReaderDetailsTest`](../../../../services/lms-readers/src/test/java/pt/psoft/g1/psoftg1/readermanagement/model/ReaderDetailsTest.java) (9) | Unitário de domínio; alvo PITest | Ciclo `ACTIVE → PENDING_CLOSURE → CLOSED/ACTIVE` e bloqueio de `applyPatch` em `PENDING_CLOSURE` e `CLOSED`. |
| [`ReaderClosureSagaIT`](../../../../services/lms-readers/src/test/java/pt/psoft/g1/psoftg1/ReaderClosureSagaIT.java) (8) | Integração (REST + BD H2 + Outbox + consumidor) | Caminho feliz nas duas ordens do *fan-in*; rejeição por empréstimos ativos (sem cancelamento); falha em `lms-authnusers` com compensação; *timeout* com confirmações tardias; leitor publicado como `ACTIVE` em cada reversão, incluindo depois de uma mudança de nome a meio da Saga; idempotência; recusas `401`/`403`/`404`/`409` e bloqueio de `PATCH` em `PENDING_CLOSURE`. |
| `lms-readers` (`UsersEventsCDCDefinitionTest`, `LendingsEventsCDCDefinitionTest`, `ReadersMessageProviders`) | Contratos Pact assíncronos | Consumidor de `UserAccountDisabled`, `UserAccountDisableFailed`, `ReaderLoansVerified`, `ReaderHasActiveLoans`; fornecedor de `ReaderClosureRequested`, `ReaderMembershipClosed`, `ReaderClosureCancelled`. |

- **`lms-readers`:** **50/50** unitários + CDC consumidor, **30/30** integração (`BUILD SUCCESS`), **PITest 182/213 (85% mortos, 97% *test strength*)** — `ReaderClosureSaga` **95.7%** (45/47) e `ReaderDetails` **90.8%** (89/98); **SpotBugs: 0 bugs / 0 warnings**.
- **`lms-authnusers`:** `BUILD SUCCESS`, **58/58** testes, **PITest 73/79 (92%)**, **SpotBugs: 0 bugs / 0 warnings**.

**Verificação no Pact Broker (`2026-12-28`, versão de ensaio local pré-commit `1e40a89921789e3a56233e09171b44efc4031d21-rf2`):**

- `lms-authnusers → lms-readers` (`ReaderClosureCancelled`): **verificado OK** (saiu de `[PENDING]`).
- `lms-readers → lms-authnusers` (`UserUpdated`, `UserAccountDisabled`, `UserAccountDisableFailed`): **3/3 verificados OK**.
- `lms-books ↔ lms-readers` e `lms-books ↔ lms-books-query`: **verificados OK**.
- `can-i-deploy --to-environment development --ignore lms-lendings`: **`exit 0` (`Computer says yes \o/`)** para `lms-books` (+ `query`), `lms-readers` e `lms-authnusers`.

**Ensaio com os 4 serviços reais (`2026-12-28`, contentores dos *compose* de `./infra/dev-up.sh`; todos os pedidos pelo *gateway*, incluindo `/api/lendings`):**

| Cenário | Resultado |
|---|---|
| Leitor sem empréstimos | `COMPLETED` em 0,9 s; conta desativada; cópia no `lms-lendings` em `CLOSED`; novo empréstimo recusado (`403`) |
| Leitor com 3 empréstimos ativos | `REJECTED` em 0,5 s, com o número de empréstimos no motivo; leitor `ACTIVE` e conta ativa |
| Conta do leitor em falta no `lms-authnusers` | `UserAccountDisableFailed` → `FAILED` em 0,8 s; leitor `ACTIVE` no `lms-readers` e no `lms-lendings` |
| As 2 réplicas do `lms-lendings` paradas | `CANCELLED` (`SAGA_TIMEOUT`) aos 61,6 s; leitor `ACTIVE`. Quando voltaram, trataram o pedido antigo: as confirmações tardias reenviaram o cancelamento e a conta ficou ativa. Novo pedido `COMPLETED` em 0,6 s |
| `lms-lendings` instalado depois do `lms-readers` | Cópia com 0 leitores; reiniciado o `lms-readers`, passou a ter os 3 e aceitou empréstimos (`201`) |
| `lms-readers` reiniciado depois dos encerramentos | Os leitores encerrados continuaram `CLOSED` no `lms-lendings` |

No fim, nenhuma fila nem DLQ tinha mensagens. Num ensaio anterior do mesmo dia, mudar o nome do leitor a meio de uma Saga cancelada não deixou a cópia do `lms-lendings` presa em `PENDING_CLOSURE`.

Um `ReaderUpdated` atrasado, entregue depois do fecho, já não reabre a cópia do `lms-lendings` (`CLOSED` é final, com teste em `LMSLendingsIntegrationIT`). O *pact* do `lms-lendings` inclui agora os 3 eventos da RF2 que consome. Num Broker de ensaio local, foram verificados os 11 *pacts* (43 interações) que os 4 serviços tinham nessa data; com os das estatísticas são 15 *pacts* e 51 interações, também verificados ([cdc-contracts](../../../ODSOFT/pipelines/cdc-contracts.md)).

**Repetição no Staging da `#43` (`2026-12-29`, Swarm com 2 réplicas de cada serviço e do *gateway*, BD e *broker* criados de raiz):**

| Cenário | Resultado |
|---|---|
| Leitor sem empréstimos | `COMPLETED` em 0,9 s; *login* recusado (`401`) e novo empréstimo recusado (`403`) |
| Leitor com 1 empréstimo ativo | `REJECTED` em 1,0 s, com o número de empréstimos no motivo |

No fim, nenhuma fila nem DLQ tinha mensagens. A falha na conta e o *timeout* não foram repetidos aqui.

**Com o `lms-lendings` todo em baixo (campanha oficial de disponibilidade, cenário `lendings-down`, 2 execuções):** a RF2 foi pedida já sem ele, esperou na fila e terminou 0,3 a 0,8 s depois de ele voltar, aplicada em todos os serviços ([análise](../../evaluation/availability-experiments.md)). A falta durou 40 s, menos do que os 60 s do *timeout*.

**Para repetir ao vivo:** `python infra/environments/saga-demo.py staging rf2` mostra o estado em cada serviço, do pedido ao fim; `--refuse` mostra a recusa por empréstimo ativo e `--timeout` o cancelamento com um participante parado.
