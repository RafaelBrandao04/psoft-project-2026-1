# Resumo da `ISSUE-08` (`#37`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-08` ([#37](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/37)) — `[ARQSOFT] Novo Microserviço lms-readers (DB-per-Service, Outbox, Notificações P1) e Evolução de lms-authnusers`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Critérios / ASRs:** `ARQSOFT 2.1, 2.2` (`ASR-AVAIL`, `ASR-COMPAT`)  
> **Data de atualização:** `2027-01-02`  
> **Progresso atual:** ✅ **Concluído** *(implementação, integração real com `lms-books` e `lms-lendings`, consumo pausado com BD em baixo, paragem ordenada, pipelines CI/SpotBugs/PITest e nomes RabbitMQ confirmados no código e no *broker*)*

---

## 1. Tudo o que foi feito

### 1.1 Novo Microserviço `Projeto_2/services/lms-readers/`

| Componente | Ficheiros principais | O que garante (`ARQSOFT 2.1 / 2.2`) |
|---|---|---|
| **Projeto Maven, Docker & Infra Local (padrão `ISSUE-01`)** | `services/lms-readers/pom.xml`, `Dockerfile`, `DockerfileWithPackaging`, `mvnw` (`+x`), `spotbugs-exclude.xml`, `.gitignore`, `infra/lms-readers/docker-compose.yml`, `infra/lms-readers/.env.example`, `infra/postgres-init/01-create-databases.sql`, `infra/dev-up.sh` (`+x`), `Projeto_2/README.md` | Java 21, Spring Boot `3.2.5`, imagens fixas (`eclipse-temurin:21.0.5_11-jre-alpine`, `maven:3.9.9-eclipse-temurin-21-alpine`, utilizador sem privilégios `lms`), BD dedicada `readers_1`, porta local `8085`, `build-info`, JaCoCo, SpotBugs e PITest configurados. |
| **Database-per-Service & Domínio Desacoplado** | `ReaderDetails`, `ReaderMembershipStatus`, `ReaderNumber`, `BirthDate`, `PhoneNumber`, `GenreConsolidationAudit`, `ReaderNumberAllocator`, `ReaderRepository` | Elimina `@OneToOne Reader` e `@ManyToMany Genre` do P1; usa **UUID gerado no backend** (Regra #9 das Sagas); replica localmente `username` (email) e `fullName`; suporta interesses por género (RF1 + auditoria para compensação exata), `membershipStatus` (`ACTIVE` / `PENDING_CLOSURE` / `CLOSED` — RF2) e bloqueio de empréstimos **por Saga** (tabela `reader_lending_blocks`): duas Sagas RF3 simultâneas não se desbloqueiam uma à outra. Os números de leitor vêm de uma sequência na BD (`ReaderNumberAllocator`), sem repetições entre réplicas. `BirthDate` atualizado corretamente em `PATCH` e devolvido em formato ISO (`yyyy-MM-dd`), como no P1. |
| **API REST P1-Compatível + JWT *Stateless* + Fallback** | `ReaderController`, `ReaderView`, `ReaderQuoteView`, `ReaderViewMapper`, `SecurityConfig`, `ApiNinjasService`, `ShutdownDrain` | Preserva contratos `/api/readers/**` (incluindo `Location` sem `%2F`, `ETag`/`If-Match` `409 Conflict`, pesquisa local por nome/email/telefone). As leituras não chamam outros serviços; o **registo e a alteração de credenciais** chamam `lms-authnusers` por HTTP (`AuthnUsersAccountClient`, 1 s + 3 s, `spring.jpa.open-in-view=false`) e devolvem `503` com `Retry-After` se ele estiver em baixo (`TM-06`). `GET /{year}/{seq}` só para `LIBRARIAN`/`ADMIN`. Valida JWT localmente com chave pública RSA (`rsa.public.key`); aplica *timeout* curto (`1500 ms`) + *graceful fallback* no `ApiNinjasService` (`ASR-AVAIL`); expõe `/actuator/health` (liveness/readiness), `/actuator/info` e `/actuator/prometheus`; suporta paragem ordenada com `LMS_SHUTDOWN_DRAIN_DELAY` (`ShutdownDrain`). |
| **Notificações Multicanal P1 (Setup-Time + Assíncronas)** | `NotificationConfig`, `CompositeNotificationSender`, `EmailNotificationSender`, `SmsNotificationSender`, `WebhookNotificationSender`, `LendingNotificationEventConsumer` | Preserva seleção de canais em *setup time* (`email`, `sms`, `webhook` via `config/library.properties` / `NOTIFICATION_CHANNELS`), isolamento de exceção por canal (`QA-AVAIL-03`, com `management.health.mail.enabled=false` para não derrubar sondas) e consumo RabbitMQ idempotente de `LendingCreated`, `LendingReturned` e `LendingOverdue` usando dados locais de `readers_1`. |
| **Transactional Outbox, Idempotência e Consumidores** | `OutboxEvent`, `OutboxEventRepository`, `OutboxWriter`, `OutboxRelay`, `OutboxHousekeeping`, `ProcessedEvent`, `IdempotencyService`, `IdempotentEventProcessor`, `DomainEventEnvelope`, `RabbitmqProperties`, `RabbitmqConfig`, `EventConsumption`, `ReaderDomainEventsConsumer`, `ReaderSnapshotService`, `LibrarySnapshotRequestConsumer` | Escrita atómica domínio + `outbox_events` na mesma `@Transactional`; relay multi-réplica com `SELECT ... FOR UPDATE SKIP LOCKED`, envio de lotes de 100 antes de aguardar *publisher confirms* (até 20 lotes por ciclo), *backoff* exponencial e, após 5 recusas do broker, `FAILED` + métrica `outbox_events_failed_total`; com o broker **inacessível** não gasta tentativas e retoma sozinho; `OutboxHousekeeping` expõe o *backlog* e expurga eventos antigos; `IdempotentEventProcessor` grava negócio e evento de resultado na mesma transação e, se o negócio recusar, publica o evento de falha; `EventConsumption` pausa o consumo quando a BD está inacessível, devolvendo os eventos à fila sem os enviar para a DLQ; `processed_events` (Regra #8); *Tolerant Reader* (`FAIL_ON_UNKNOWN_PROPERTIES = false`); filas duráveis + DLQs externalizadas em `lms.rabbitmq.*`; mensagens malformadas vão logo para a DLQ; *snapshot* de leitores no arranque e a pedido de `LibrarySnapshotRequested`. |
| **Consultas de Leitores com Dados de Empréstimos (CQRS)** | `ReaderLending`, `ReaderLendingService`, `ReaderLendingRepository`, `ReaderLendingView`, `ReaderCountView` | `GET /api/readers/top5`, `top5ByGenre` e `{year}/{seq}/lendings` com o JSON do P1, respondidos a partir de uma cópia local (`reader_lendings`) alimentada pelos eventos de empréstimo, por qualquer ordem de chegada. A consolidação de géneros (RF1), a sua compensação e a perda de exemplar (RF3) também se aplicam à cópia (`TM-05`). |

### 1.2 Evolução de `Projeto_2/services/lms-authnusers/`

| Evolução | Ficheiros alterados / criados | O que garante |
|---|---|---|
| **AMQP, Actuator, Multi-réplica & Shutdown** | `pom.xml`, `Dockerfile`, `DockerfileWithPackaging`, `LMSUsers.java`, `SecurityConfig.java`, `ShutdownDrain.java`, `application.properties`, `application-instance1.properties`, `application-instance2.properties` | Adiciona `spring-boot-starter-amqp`, `spring-boot-starter-actuator`, `micrometer-registry-prometheus` e `build-info`; expõe `/actuator/health/**`, `/actuator/info` e `/actuator/prometheus` sem exigir `ROLE_ADMIN`; corrige `application-instance2.properties` de H2 local para PostgreSQL `users_1` + RabbitMQ; aplica `spring.jpa.open-in-view=false` (com `User.authorities` carregado *eager*), `springdoc.*` com valores por omissão, CORS compatível com Spring Boot 3, logs operacionais ativos em `instance1` e paragem ordenada (`ShutdownDrain`). |
| **Transactional Outbox, Idempotência & Consumo sem BD** | `shared/outbox/*`, `configuration/RabbitmqProperties.java`, `configuration/RabbitmqConfig.java`, `configuration/EventConsumption.java` | Mesma arquitetura Outbox (`FOR UPDATE SKIP LOCKED`, lotes de 100 com *publisher confirms*, retry limitado, `FAILED` + métrica), `processed_events`, `EventConsumption` (sem envio para DLQ quando o PostgreSQL está inacessível) e filas duráveis + DLQ externalizadas (`lms.rabbitmq.*`). |
| **Desativação RF2 Preservando Histórico** | `User.java`, `UserService.java`, `AuthApi.java`, `UserSagaEventConsumer.java` | Desativação lógica por chave de negócio (`username`) mantendo o registo histórico em `T_USER` (`enabled = false`, login devolve `401 Unauthorized`; BD indisponível devolve `503`), publicação atómica de `UserUpdated` e `UserAccountDisabled`/`UserAccountDisableFailed` via Outbox, e compensação condicional (`reactivateIfDisabledBySaga` — Regra #5 das Sagas). |
| **Gestão da Própria Conta** | `OwnAccountApi.java`, `UpdateOwnAccountRequest.java`, `UserService.java` | Novo `PATCH /api/users/me`, usado por `lms-readers` com o token do leitor. `UserUpdated` inclui `previousUsername`, para o leitor continuar a ser encontrado depois de mudar de email. Corrigida a password que era cifrada mais do que uma vez no registo (o login deixava de funcionar). |
| **Papéis no Registo** | `AuthApi.java`, `UserService.java`, `AccountRolesTest.java` | O registo público só aceita `READER` (`400` nos outros casos); no código fornecido, qualquer pessoa se registava como `LIBRARIAN`. |

---

## 2. Verificação e Evidências Arquivadas

- **Verificação Maven (`./mvnw -B clean verify` com JDK 21 → `BUILD SUCCESS`, `2027-01-01`; unitários/CDC, PITest e SpotBugs de `lms-readers` repetidos em `2027-01-02` após `a4be379`):**
  - **`lms-readers`:** **160 testes** (`128` unitários/CDC + `32` de integração, incluindo `LMSReadersIntegrationIT`, `ReaderLendingQueriesIT`, `ReaderResilienceIT`, `ReaderClosureSagaIT` e `EventConsumptionIT` com Testcontainers/RabbitMQ) — **0 falhas**. **PITest (domínio):** **85,4% (`182/213`)**, limiar `70%`. **SpotBugs:** **`0` bugs / `0` warnings** (`failOnError=true`).
  - **`lms-authnusers`:** **88 testes** (`86` unitários/CDC + `2` de integração em `EventConsumptionIT` com Testcontainers/RabbitMQ, com `lombok.config` e `spring.jpa.open-in-view=false`) — **0 falhas**. **PITest (domínio):** **92,4% (`73/79`)**, **0 mutantes sobreviventes**, limiar `75%`. **SpotBugs:** **`0` bugs / `0` warnings** (`failOnError=true`).
- **Consumo com BD em baixo e paragem ordenada (evidência arquivada em [`readers-users-db-down-and-shutdown.txt`](../../ODSOFT/provisioning/evidence/readers-users-db-down-and-shutdown.txt)):**
  - PostgreSQL parado `201,2 s`: ambos os serviços pausaram o consumo aos `36,2 s`, mantiveram **0 eventos na DLQ** e processaram `3/3` eventos em `5,3–5,9 s` após a BD voltar.
  - `SIGTERM` com `LMS_SHUTDOWN_DRAIN_DELAY=5s`: *readiness* passou a `503` em `0,20 s`, `/actuator/info` continuou `200` até `5,78–5,84 s` e a porta fechou aos `5,95–5,97 s`.
- **Contratos CDC e integração entre serviços (evidência arquivada em [`cdc-contracts.md`](../../ODSOFT/pipelines/cdc-contracts.md) e [`contracts-ci-passing.txt`](../../ODSOFT/pipelines/evidence/contracts-ci-passing.txt), para os eventos, e [`contracts-ci-rest.txt`](../../ODSOFT/pipelines/evidence/contracts-ci-rest.txt), para o REST):**
  - Todos os contratos de eventos e o contrato HTTP REST (`TM-06`, 9 interações) verificados na CI Jenkins (`#41`); RF1, RF2 e RF3 validados ponta-a-ponta com os 4 serviços reais ([RF1](../../ARQSOFT/system-to-be/functional-requirements/rf1-consolidacao-genero.md), [RF2](../../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md), [RF3](../../ARQSOFT/system-to-be/functional-requirements/rf3-perda-exemplar.md)).
- **Disponibilidade, Outbox sob queda do RabbitMQ e isolamento de notificações P1:**
  - Medidos de forma repetível na campanha oficial `v1.0-frozen` da `#56` ([`availability-experiments.md`](../../ARQSOFT/evaluation/availability-experiments.md)): 0 eventos perdidos com RabbitMQ parado, 0 empréstimos falhados com canal de email indisponível, e melhoria do *relay* (lotes de 100 com *pipelining* de *confirms*) aplicada em `lms-readers` e `lms-authnusers` (o `lms-lendings` mantém lotes de 25 confirmados um a um, compromisso registado em [add-iteracao-3-elast-messaging-saga.md](../../ARQSOFT/system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md#41-messaging-via-rabbitmq)).
- **Infraestrutura e scripts:**
  - `docker compose -f Projeto_2/infra/lms-readers/docker-compose.yml config` validado sem erros; `bash -n Projeto_2/infra/dev-up.sh` validado sem erros e permissões `+x` em `dev-up.sh` e `services/lms-readers/mvnw`.
- **Nota de rastreabilidade (`C1`):** as correções finais de `2027-01-01` (`BirthDate` persistido em `PATCH`, `spring.jpa.open-in-view=false` + `User.authorities` *eager*, limpeza de `logging.level.pt`, defaults `springdoc.*`, CORS e `USER lms` em `DockerfileWithPackaging`) e a correção de `2027-01-02` (`a4be379`, `#56`: `LibrarySnapshotRequestConsumer` ignora pedidos `LibrarySnapshotRequested` com `occurredAt` anterior ou igual à última publicação) entraram após as campanhas oficiais `v1.0-frozen` (`#48`, `#52`, `#54`, `#55`, `#56`, `#57`) e os registos de CI de `2026-12-30` (`ae135ab` e `5a4deb8`), sem alterar contratos nem esquemas de eventos. O `open-in-view=false` muda o *login* medido na `#55` e na `#57`: a ligação à BD deixa de ficar ocupada durante o bcrypt. O efeito sob carga não foi medido, e os relatórios dessas campanhas indicam-no.

---

## 3. Dependências da `ISSUE-08`

Todas resolvidas. A `ISSUE-08` (`#37`) pode ser fechada:

| # | Marcador no Código | Issue Bloqueante | Responsável | Estado final |
|---:|---|---|---|---|
| 1 | ~~`TODO(#34)`~~ ✅ | **`ISSUE-05` (`#34`)** — Topologia RabbitMQ & Padrão Saga | **Gonçalo** | **Concluído (`2026-12-30` / `2027-01-01`):** escolha de Messaging e padrão das Sagas justificados na [Iteração 3](../../ARQSOFT/system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md); 15 filas, 35 *routing keys* e 51 ligações confirmadas no código e no *broker* sem diferenças ([catálogo, secção 2.1](../../ARQSOFT/system-to-be/domain-events-catalog.md#21-topologia-rabbitmq-em-uso)). |
| 2 | ~~`TODO(#39)`~~ ✅ | **`ISSUE-10` (`#39`)** — Novo microserviço `lms-lendings` | **Gonçalo** | **Concluído (`2026-12-28`):** os 3 eventos de notificação P1 e `LendingRenewed` do `lms-lendings` real são tratados por `lms-readers`; `ReaderRegistered`/`ReaderUpdated` são consumidos por `lms-lendings`. |
| 3 | ~~`TODO(#35)`~~ ✅ | **`ISSUE-06` (`#35`) / `#36`** — `lms-books` + RF1 | **Rafael** | **Concluído (`2026-12-26`):** RF1 validado ponta-a-ponta contra `lms-readers` com RabbitMQ real (caminho feliz e *timeout*/compensação). |
| 4 | ✅ | **`ISSUE-13` (`#42`)** — Pipelines Jenkins | **Rafael** | **Concluído (`2026-12-26/30`):** `Jenkinsfile`, SpotBugs, JaCoCo, PITest e etapa `Contracts` alinhados nos dois serviços; limiares em `70%` (`lms-readers`) e `75%` (`lms-authnusers`). |

> **Nota operacional (ambiente Docker local):** `Projeto_2/infra/postgres-init/01-create-databases.sql` é idempotente e aplicado em cada `./infra/dev-up.sh` (criando `readers_1` se faltar). Apenas quem tiver um volume anterior à mudança do bloqueio RF3 (`blocked_by_saga_id` → tabela `reader_lending_blocks`) deve recriar `readers_1`.

**Limites conhecidos:**
- Depois de mudar o *username* é preciso novo login (o JWT antigo mantém o nome antigo); do mesmo modo, após desativação RF2, um JWT já emitido expira naturalmente (decisão D5 em [rf2-encerramento-leitor.md](../../ARQSOFT/system-to-be/functional-requirements/rf2-encerramento-leitor.md)).
- `top5`, `top5ByGenre` e `{year}/{seq}/lendings` só têm os empréstimos criados no `lms-lendings`, não os que ficaram no monólito H2 de desenvolvimento local.
- Se o `lms-lendings` for instalado com o `lms-readers` já a correr, é preciso reiniciar o `lms-readers` para ele receber o *snapshot* de leitores existentes (para `lms-books` *query*, o pedido já é automático via `LibrarySnapshotRequested`).
- Um evento sem fila associada conta como publicado e fica visível na métrica `outbox_events_unroutable_total`.
- Em `QA-AVAIL-03`, `CompositeNotificationSender` isola exceções entre canais, mas um canal bloqueado em *timeout* ainda atrasa os canais seguintes da mesma chamada (melhoria #7 proposta em [add-review.md](../../ARQSOFT/evaluation/add-review.md#24-melhorias-por-prioridade): uma fila por canal).

---

## 4. Como fechar

Fechar a issue `#37` no GitHub. Não há tarefas por fazer em [`planeamento.md`](../planeamento.md).
