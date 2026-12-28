# RF3 — Perda de Exemplar em Empréstimo Ativo (Saga coreografada)

> **Issue:** `ISSUE-11` ([#40](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/40)) · **Cadeira:** ARQSOFT (Projeto 2)  
> **Autor:** Gonçalo Neto (`1260529`) · participantes da Saga: Rafael Brandão em `lms-books` (`#35`) e Daniel Silva em `lms-readers` (`#37`)  
> **Critérios da Grelha P2:** `2.1` Implementação das decisões e padrões · `2.2` Requisitos funcionais · `2.3` Contratos CDC  
> **Estado:** ✅ Implementado em `lms-lendings` e verificado com testes automáticos e com uma execução real contra RabbitMQ, PostgreSQL, `lms-books` e `lms-readers` (Secção 7).

Com um só pedido, o bibliotecário regista a perda do exemplar de um empréstimo ativo: o empréstimo fecha com desfecho de perda, o exemplar deixa de poder ser emprestado e o leitor fica bloqueado para novos empréstimos. A associação entre leitor, empréstimo e livro mantém-se no histórico.

---

## 1. Process API (`TM-03`)

| Pedido | Resposta |
|---|---|
| `POST /api/lendings/{year}/{seq}/loss`, sem corpo (papel `LIBRARIAN`) | **`202 Accepted`**, `Location: /api/lendings/losses/{sagaId}`, `Retry-After: 2` e o estado `PENDING` no corpo |
| `GET /api/lendings/losses/{sagaId}` (papel `LIBRARIAN`) | `200` com `status` (`PENDING`, `COMPLETED`, `FAILED`, `CANCELLED`), empréstimo, leitor, livro, exemplar, confirmações recebidas (`copyMarkedLost`, `readerBlocked`) e motivo da falha |

Recusas síncronas, antes de qualquer Saga começar: `404` (empréstimo não existe), `409` (empréstimo já terminou ou já tem uma perda em curso), `401`/`403` (sem token / sem papel `LIBRARIAN`).

Depois de fechado por perda, `GET /api/lendings/{year}/{seq}` passa a incluir `lostDate`. O campo só aparece nesses empréstimos; os outros mantêm a representação do P1 (`ASR-COMPAT`).

## 2. Passos

| # | Serviço | Transação local | Evento publicado (Outbox) |
|---|---|---|---|
| 1 | `lms-lendings` | Bloqueia o empréstimo (`SELECT … FOR UPDATE`), verifica que está ativo e sem perda em curso, associa-lhe a Saga e grava `BookCopyLoss` em `PENDING` com prazo | `BookCopyLossReported` |
| 2a | `lms-books` *(em paralelo com 2b)* | Marca o exemplar como `LOST` | `BookCopyMarkedLost` ou `BookCopyMarkLostFailed` |
| 2b | `lms-readers` *(em paralelo com 2a)* | Bloqueia o leitor e regista o bloqueio por `sagaId` | `ReaderBlocked` ou `ReaderBlockFailed` |
| 3a | `lms-lendings` | Recebidas as duas confirmações, por qualquer ordem: fecha o empréstimo como `LOST`, bloqueia o leitor na réplica local, Saga `COMPLETED` | — |
| 3b | `lms-lendings` | Recebida uma falha: o empréstimo continua como antes, Saga `FAILED` | `BookCopyLossCancelled` |
| T | `lms-lendings` | Falta uma resposta no fim do prazo (60 s, configurável): o empréstimo continua como antes, Saga `CANCELLED` | `BookCopyLossCancelled` |
| C | `lms-books`, `lms-readers` | Cada um desfaz o seu passo só se foi esta Saga que o fez | `BookCopyStatusChanged` (`lms-books`) |

Código: [`BookCopyLossController`](../../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/api/BookCopyLossController.java), [`BookCopyLossService`](../../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/services/BookCopyLossService.java), [`BookCopyLoss`](../../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/model/BookCopyLoss.java), [`Lending`](../../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/model/Lending.java), [`LendingSagaEventsConsumer`](../../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/messaging/LendingSagaEventsConsumer.java), [`BookCopyLossTimeoutScheduler`](../../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/services/BookCopyLossTimeoutScheduler.java). Participantes: [`BookInventoryEventsConsumer`](../../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/inventorymanagement/infrastructure/messaging/BookInventoryEventsConsumer.java) e [`ReaderDomainEventsConsumer`](../../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/infrastructure/messaging/ReaderDomainEventsConsumer.java). Eventos e *routing keys*: [catálogo de eventos](../domain-events-catalog.md), secção 3.4 C.

## 3. Regras obrigatórias das Sagas

| Regra | Como é cumprida no RF3 |
|---|---|
| 1. Coreografia | Não há orquestrador: os três serviços reagem a eventos no exchange `lms.events` e cada um decide sobre as suas entidades. |
| 2. `202 Accepted` | O `POST` devolve `202` com `Location` para o recurso de estado e `Retry-After`. |
| 3. Estado `PENDING` | Em `lms-lendings`, o empréstimo só fecha no passo 3a. Até lá continua ativo, mas não pode ser devolvido, renovado nem reportado outra vez (`409`), e o leitor não pode iniciar outro (`403`). Nos participantes há uma janela visível (ver secção 6). |
| 4. *Fan-out/fan-in* | `BookCopyLossReported` chega aos dois participantes em paralelo. As respostas juntam-se em `BookCopyLoss`, com a linha bloqueada, porque podem chegar ao mesmo tempo a réplicas diferentes. |
| 5. Compensação só de quem alterou | `BookCopyLossCancelled` vai para os dois, mas cada um compara o `sagaId`: quem não alterou nada não faz nada. |
| 6. *Timeout* pelo serviço que espera | `lms-lendings` verifica a cada 5 s as Sagas `PENDING` fora de prazo (`SELECT … FOR UPDATE SKIP LOCKED`, para que só uma réplica cancele cada uma). |
| 7. Outbox | Pedido e cancelamento são gravados na mesma transação que a mudança de estado e publicados pelo `OutboxRelay`. |
| 8. Consumidores idempotentes | O consumidor reclama o `eventId` em `processed_events` na mesma transação que aplica o efeito; uma reentrega não tem segundo efeito. |
| 9. IDs no backend | `sagaId` é um UUID gerado antes de gravar e viaja como `correlationId`. Os eventos só levam chaves de negócio. |
| 10. Sem compensação de compensações | O cancelamento passa pelo Outbox até ser publicado. Uma confirmação que chegue depois leva a reenviá-lo (motivo `LATE_CONFIRMATION`); desfazer duas vezes não tem efeito. |

## 4. Vista de Processos

Mesmo estilo da [RF1](rf1-consolidacao-genero.md). Fontes PlantUML em [`Vista Processos/puml/`](../Vista%20Processos/puml/).

- **Nível 1** (sistema): o pedido devolve `202` e a Saga continua em segundo plano.
  ![VP_N1_ReportLostCopy.png](../Vista%20Processos/png/VP_N1_ReportLostCopy.png)
- **Nível 2** (contentores): *fan-out* para os dois participantes, *fan-in*, passo recusado, *timeout*, compensação e confirmação tardia.
  ![VP_N2_ReportLostCopy.png](../Vista%20Processos/png/VP_N2_ReportLostCopy.png)
- **Nível 3** (classes de `lms-lendings`):
  ![VP_N3_ReportLostCopy.png](../Vista%20Processos/png/VP_N3_ReportLostCopy.png)
- **Estados da Saga** em `lms-lendings`:
  ![VP_ReportLostCopy_States.png](../Vista%20Processos/png/VP_ReportLostCopy_States.png)

## 5. Decisões

| # | Decisão | Alternativa rejeitada | Porquê |
|---|---|---|---|
| D1 | Os dois participantes trabalham em paralelo | Encadear `lms-books` e depois `lms-readers` | Os passos não dependem um do outro, e a regra 4 pede *fan-out* nesse caso. Custo: quando um falha, o outro pode já ter alterado estado, por isso qualquer falha obriga a publicar a compensação. |
| D2 | O empréstimo só fecha depois das duas confirmações | Fechar no pedido e reabrir em caso de falha | Um empréstimo reaberto teria passado por um desfecho falso. Assim, falha e *timeout* só retiram a marca de perda em curso. |
| D3 | A Saga tem registo próprio (`book_copy_losses`), além da marca no empréstimo | Guardar o estado só no empréstimo | O mesmo empréstimo pode ter uma perda cancelada e outra concluída. Cada tentativa fica registada com leitor, livro, exemplar, datas e motivo. |
| D4 | Bloqueio pessimista do registo da Saga ao receber uma resposta | Só `@Version` | As duas respostas chegam quase juntas. Com bloqueio, a segunda espera e vê a primeira; só com versão, uma delas falharia e dependeria de nova tentativa. |
| D5 | A multa conta até ao dia em que a perda foi reportada | Até ao dia em que a Saga termina | O tempo que os serviços demoram a responder não deve ser cobrado ao leitor. |
| D6 | `lms-lendings` bloqueia o leitor na sua réplica com base em `ReaderBlocked` | Esperar por um `ReaderUpdated` | `lms-readers` não publica `ReaderUpdated` neste passo, e sem isto o leitor continuaria a poder requisitar. O `occurredAt` impede que um evento de leitor mais antigo desfaça o bloqueio. |

## 6. Limites conhecidos

- **Janela visível nos participantes:** o exemplar fica `LOST` e o leitor bloqueado antes de a Saga terminar. Se for cancelada, ficam assim até à compensação: menos de 1 s numa recusa, até cerca de 65 s num *timeout* (prazo de 60 s mais o intervalo de 5 s do *scheduler*).
- **Desbloqueio na réplica:** `lms-readers` também não publica `ReaderUpdated` quando desfaz o bloqueio. Se outro evento do leitor for publicado durante a janela, com o bloqueio ativo, a réplica em `lms-lendings` pode ficar bloqueada depois da compensação. Resolve-se em `lms-readers`, publicando `ReaderUpdated` no desbloqueio.
- **Cópia de empréstimos em `lms-readers`:** não há um evento para o desfecho de perda, por isso `reader_lendings` não regista que o empréstimo terminou.
- **Regularização:** não existe operação para desbloquear o leitor depois de resolvida a perda, nem o valor do exemplar é cobrado. O enunciado não o pede; a confirmar com o PO (`#31`).
- **Gateway:** `/api/lendings` ainda é encaminhado para o monólito. Até a rota mudar, a Process API do RF3 usa-se diretamente no `lms-lendings`.

## 7. Evidência

**Testes automáticos** (correm no `mvnw -B clean verify` do `lms-lendings`):

| Teste | Tipo (grelha) | O que prova |
|---|---|---|
| [`BookCopyLossTest`](../../../../services/lms-lendings/src/test/java/pt/psoft/g1/psoftg1/lendingmanagement/model/BookCopyLossTest.java) (8) | Caixa transparente, classe de domínio; alvo do PIT | Transições válidas e inválidas, conclusão só com as duas confirmações e por qualquer ordem, prazo, motivos, valores limite. |
| [`LendingLossTest`](../../../../services/lms-lendings/src/test/java/pt/psoft/g1/psoftg1/lendingmanagement/model/LendingLossTest.java) (6) | Caixa transparente, classe de domínio; alvo do PIT | Empréstimo com perda em curso, fecho com histórico preservado, multa parada no dia do reporte, só a própria Saga fecha ou liberta. |
| [`LMSLendingsIntegrationIT.LostCopySaga`](../../../../services/lms-lendings/src/test/java/pt/psoft/g1/psoftg1/LMSLendingsIntegrationIT.java) (12) | Caixa opaca, conjunto de componentes (REST + serviço + repositórios + Outbox + consumidor, H2, sem broker) | `202` + `Location` + evento no Outbox; conclusão; falha depois de uma confirmação; confirmação tardia; *timeout* só depois do prazo; reentrega; respostas desconhecidas; `401`/`403`/`404`/`409`. |

O serviço completo passa com 103 testes unitários e 36 de integração, 215 de 220 mutantes mortos (98%) no PIT e zero avisos do SpotBugs.

**Contratos CDC** (2026-12-28): os *pacts* que `lms-books` e `lms-readers` têm com `lms-lendings` (incluindo `BookCopyLossReported` e `BookCopyLossCancelled`) e os que `lms-lendings` tem com eles (`BookCopyMarkedLost`, `BookCopyMarkLostFailed`, `ReaderBlocked`, `ReaderBlockFailed`) foram verificados nos dois sentidos a partir dos ficheiros gerados pelos testes. Falta a verificação pelo Pact Broker na etapa `Contracts` do Jenkins.

**Execução real** (2026-12-28: 2 réplicas `lms-lendings` na mesma BD, `lms-books`, `lms-readers`, `lms-authnusers`, RabbitMQ, PostgreSQL; sem *gateway*, monólito nem lado *query*):

| Cenário | Resultado |
|---|---|
| Caminho feliz: empréstimo `2026/1`, pedido na réplica 1 e estado lido na réplica 2 | `202` → `COMPLETED` em 0,85 s. Empréstimo `LOST` com `lostDate`, exemplar `LOST` em `lms-books`, leitor `2026/1` bloqueado em `lms-readers`. Novo empréstimo ao leitor: `403`. Repetir o pedido: `409`. |
| Caminho feliz repetido: empréstimo `2026/2` | `COMPLETED` em 0,72 s. |
| Falha induzida em `lms-books`: exemplar do empréstimo `2026/3` apagado do inventário antes do pedido | `FAILED` (`lms-books: COPY_NOT_FOUND`) em 0,84 s. `lms-readers` já tinha confirmado o bloqueio e desfê-lo: leitor `2026/3` desbloqueado e empréstimo ativo. |
| `lms-readers` parado: empréstimo `2026/4` | O exemplar ficou `LOST` durante a espera. `CANCELLED` (`SAGA_TIMEOUT`) 0,64 s depois do prazo e exemplar de volta a `LENT`. Ao voltar, `lms-readers` aplicou o pedido que estava na fila durável, confirmou e desfez o bloqueio; `lms-lendings` reenviou o cancelamento (`LATE_CONFIRMATION`), já sem nada para desfazer. O empréstimo continuou ativo e foi renovado. |

No fim, todas as DLQ e as filas das Sagas estavam vazias. Registos em `book_copy_losses`:

| `saga_id` | Estado | Empréstimo | Pedido (UTC) | Fim (UTC) | Motivo |
|---|---|---|---|---|---|
| `0481aea4-…` | `COMPLETED` | `2026/1` | 19:35:26.450 | 19:35:27.304 | — |
| `2f0adcec-…` | `COMPLETED` | `2026/2` | 19:35:33.137 | 19:35:33.859 | — |
| `2d3d9464-…` | `FAILED` | `2026/3` | 19:36:19.892 | 19:36:20.728 | `lms-books: COPY_NOT_FOUND` |
| `bf95d1e2-…` | `CANCELLED` | `2026/4` | 19:36:32.818 | 19:37:33.454 | `SAGA_TIMEOUT` |

O ensaio mostrou também um problema de arranque: com o `lms-lendings` a arrancar em último, os livros e leitores iniciais eram publicados antes de as filas dele existirem e perdiam-se. O [`dev-up.sh`](../../../../infra/dev-up.sh) passou a arrancá-lo primeiro.

## 8. Reproduzir

Com o ambiente local em execução (`./infra/dev-up.sh`), a partir de volumes novos:

```bash
TOKEN=$(curl -s -D - -o /dev/null -H 'Content-Type: application/json' \
  -d '{"username":"maria@gmail.com","password":"Mariaroberta!123"}' \
  http://localhost:8084/api/public/login | tr -d '\r' | awk 'tolower($1)=="authorization:"{print $2}')
AUTH="Authorization: Bearer $TOKEN"; JSON='Content-Type: application/json'; ISBN=9782722203402

# Um exemplar e um empréstimo (a resposta traz o lendingNumber, aqui 2026/1)
curl -s -X POST -H "$AUTH" http://localhost:8087/api/books/$ISBN/copies
sleep 2
curl -s -X POST -H "$AUTH" -H "$JSON" -d "{\"isbn\":\"$ISBN\",\"readerNumber\":\"2026/1\"}" http://localhost:8089/api/lendings

# Reportar a perda e seguir o estado com o sagaId devolvido
curl -si -X POST -H "$AUTH" http://localhost:8089/api/lendings/2026/1/loss
curl -s -H "$AUTH" http://localhost:8091/api/lendings/losses/<sagaId>
```

Para o *timeout*, correr `docker stop readers_in_lms_network` antes de reportar a perda de outro empréstimo ativo, esperar pelo estado `CANCELLED` e voltar a ligar com `docker start readers_in_lms_network`.
