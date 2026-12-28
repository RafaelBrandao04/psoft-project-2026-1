# Resumo da `ISSUE-08` (`#37`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-08` ([#37](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/37)) — `[ARQSOFT] Novo Microserviço lms-readers (DB-per-Service, Outbox, Notificações P1) e Evolução de lms-authnusers`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Critérios / ASRs:** `ARQSOFT 2.1, 2.2` (`ASR-AVAIL`, `ASR-COMPAT`)  
> **Data de atualização:** `2026-12-28`  
> **Progresso atual:** **~95% concluído** *(implementação, integração real com `lms-books` e `lms-lendings`, pipelines CI/SpotBugs/PITest e testes de mutação concluídos; falta apenas a sincronização de nomes com a `#34` do Gonçalo)*

---

## 1. Tudo o que foi feito

### 1.1 Novo Microserviço `Projeto_2/services/lms-readers/`

| Componente | Ficheiros principais | O que garante (`ARQSOFT 2.1 / 2.2`) |
|---|---|---|
| **Projeto Maven, Docker & Infra Local (padrão `ISSUE-01`)** | `services/lms-readers/pom.xml`, `Dockerfile`, `DockerfileWithPackaging`, `mvnw` (`+x`), `spotbugs-exclude.xml`, `.gitignore`, `infra/lms-readers/docker-compose.yml`, `infra/postgres-init/01-create-databases.sql`, `infra/dev-up.sh` (`+x`), `Projeto_2/README.md` | Java 21, Spring Boot `3.2.5`, imagens fixas (`eclipse-temurin:21.0.5_11-jre-alpine`, `maven:3.9.9-eclipse-temurin-21-alpine`), BD dedicada `readers_1`, porta local `8085`, `build-info`, JaCoCo, SpotBugs e PITest configurados. |
| **Database-per-Service & Domínio Desacoplado** | `ReaderDetails`, `ReaderMembershipStatus`, `ReaderNumber`, `BirthDate`, `PhoneNumber`, `GenreConsolidationAudit`, `ReaderRepository` | Elimina `@OneToOne Reader` e `@ManyToMany Genre` do P1; usa **UUID gerado no backend** (Regra #9 das Sagas); replica localmente `username` (email) e `fullName`; suporta interesses por género (RF1 + auditoria para compensação exata), `membershipStatus` (`ACTIVE` / `PENDING_CLOSURE` / `CLOSED` — RF2) e bloqueio de empréstimos **por Saga** (tabela `reader_lending_blocks`): duas Sagas RF3 simultâneas não se desbloqueiam uma à outra. Os números de leitor vêm de uma sequência na BD (`ReaderNumberAllocator`), sem repetições entre réplicas. |
| **API REST P1-Compatível + JWT *Stateless* + Fallback** | `ReaderController`, `ReaderView`, `ReaderQuoteView`, `ReaderViewMapper`, `SecurityConfig`, `ApiNinjasService` | Preserva contratos `/api/readers/**` (incluindo `Location` sem `%2F`, `ETag`/`If-Match` `409 Conflict`, pesquisa local por nome/email/telefone). As leituras não chamam outros serviços; o **registo e a alteração de credenciais** chamam `lms-authnusers` por HTTP (`AuthnUsersAccountClient`, 1 s + 3 s) e devolvem `503` com `Retry-After` se ele estiver em baixo (`TM-06`). `GET /{year}/{seq}` só para `LIBRARIAN`/`ADMIN`. Valida JWT localmente com chave pública RSA (`rsa.public.key`); aplica *timeout* curto (`1500 ms`) + *graceful fallback* no `ApiNinjasService` (`ASR-AVAIL`); expõe `/actuator/health` (liveness/readiness), `/actuator/info` e `/actuator/prometheus`. |
| **Notificações Multicanal P1 (Setup-Time + Assíncronas)** | `NotificationConfig`, `CompositeNotificationSender`, `EmailNotificationSender`, `SmsNotificationSender`, `WebhookNotificationSender`, `LendingNotificationEventConsumer` | Preserva seleção de canais em *setup time* (`email`, `sms`, `webhook` via `config/library.properties` / `NOTIFICATION_CHANNELS`), isolamento de falha por canal (`QA-AVAIL-03`, com `management.health.mail.enabled=false` para não derrubar sondas) e consumo RabbitMQ idempotente de `LendingCreated`, `LendingReturned` e `LendingOverdue` usando dados locais de `readers_1`. |
| **Transactional Outbox, Idempotência e Consumidores** | `OutboxEvent`, `OutboxEventRepository`, `OutboxWriter`, `OutboxRelay`, `ProcessedEvent`, `IdempotencyService`, `DomainEventEnvelope`, `RabbitmqProperties`, `RabbitmqConfig`, `ReaderDomainEventsConsumer` | Escrita atómica domínio + `outbox_events` na mesma `@Transactional`; relay multi-réplica com `SELECT ... FOR UPDATE SKIP LOCKED`, verificação real de *publisher confirms* (ACK/NACK com timeout configurável), *backoff* exponencial e, após 5 recusas do broker, `FAILED` + métrica `outbox_events_failed_total`; com o broker **inacessível** não gasta tentativas e retoma sozinho; `OutboxHousekeeping` expõe o *backlog* e expurga eventos antigos; `IdempotentEventProcessor` grava negócio e evento de resultado na mesma transação e, se o negócio recusar, publica o evento de falha; `processed_events` (Regra #8); *Tolerant Reader* (`FAIL_ON_UNKNOWN_PROPERTIES = false`); filas duráveis + DLQs externalizadas em `lms.rabbitmq.*`; mensagens malformadas vão logo para a DLQ; consumidores prontos para `UserUpdated`, RF1 e RF3 com compensação. |
| **Consultas de Leitores com Dados de Empréstimos (CQRS)** | `ReaderLending`, `ReaderLendingService`, `ReaderLendingRepository`, `ReaderLendingView`, `ReaderCountView` | `GET /api/readers/top5`, `top5ByGenre` e `{year}/{seq}/lendings` com o JSON do P1, respondidos a partir de uma cópia local (`reader_lendings`) alimentada pelos eventos de empréstimo, por qualquer ordem de chegada. A consolidação de géneros (RF1) e a sua compensação também se aplicam à cópia (`TM-05`). |

### 1.2 Evolução de `Projeto_2/services/lms-authnusers/`

| Evolução | Ficheiros alterados / criados | O que garante |
|---|---|---|
| **AMQP, Actuator & Multi-réplica** | `pom.xml`, `LMSUsers.java`, `SecurityConfig.java`, `application.properties`, `application-instance2.properties` | Adiciona `spring-boot-starter-amqp`, `spring-boot-starter-actuator`, `micrometer-registry-prometheus` e `build-info`; expõe `/actuator/health/**`, `/actuator/info` e `/actuator/prometheus` sem exigir `ROLE_ADMIN`; corrige `application-instance2.properties` de H2 local para PostgreSQL `users_1` + RabbitMQ. |
| **Transactional Outbox & Idempotência** | `shared/outbox/*`, `configuration/RabbitmqProperties.java`, `configuration/RabbitmqConfig.java` | Mesma arquitetura Outbox (`FOR UPDATE SKIP LOCKED`, *publisher confirms* ACK/NACK, retry limitado, `FAILED` + métrica) e `processed_events` com filas duráveis + DLQ externalizadas (`lms.rabbitmq.*`). |
| **Desativação RF2 Preservando Histórico** | `User.java`, `UserService.java`, `AuthApi.java`, `UserSagaEventConsumer.java` | Desativação lógica por chave de negócio (`username`) mantendo o registo histórico em `T_USER` (`enabled = false`, login devolve `401 Unauthorized`), publicação atómica de `UserUpdated` e `UserAccountDisabled`/`UserAccountDisableFailed` via Outbox, e compensação condicional (`reactivateIfDisabledBySaga` — Regra #5 das Sagas). |
| **Gestão da Própria Conta** | `OwnAccountApi.java`, `UpdateOwnAccountRequest.java`, `UserService.java` | Novo `PATCH /api/users/me`, usado por `lms-readers` com o token do leitor. `UserUpdated` inclui `previousUsername`, para o leitor continuar a ser encontrado depois de mudar de email. Corrigida a password que era cifrada mais do que uma vez no registo (o login deixava de funcionar). |
| **Papéis no Registo** | `AuthApi.java`, `UserService.java`, `AccountRolesTest.java` | O registo público só aceita `READER` (`400` nos outros casos); no código fornecido, qualquer pessoa se registava como `LIBRARIAN`. |

---

## 2. Verificação e Revisão Técnica Executadas

- **`lms-readers` (`./mvnw -B clean verify` → `BUILD SUCCESS`, 2026-12-27):**
  - **28 testes unitários** (`ReaderDetailsTest` 9 — incluindo teste de `consolidateInterestGenre` devolvendo `false` sem género de origem e limite exato de 12 anos em `BirthDate` — `ReaderLendingTest` 4, `AuthnUsersAccountClientTest` 6, `OutboxRelayTest` 5, `NotificationConfigAndSenderTest` 4) + **20 testes de integração** — **48/48 a passar**.
  - **PITest (classes de domínio):** **83% de mutantes mortos (`133/161`)**, **97% de *test strength*** (limiar subido de `50%` para `70%`).
  - **SpotBugs:** **`0` bugs / `0` warnings** (`failOnError=true`).
- **`lms-authnusers` (`./mvnw -B clean verify` → `BUILD SUCCESS`, 2026-12-27):**
  - Suite existente + `UserDeactivationAndOutboxTest` + `UserModelTest` (estado de `User`/`Reader`/`Librarian`, `Password.validate`, `Role`) + `AuthnUsersEvolutionTest` + `AccountLifecycleTest` — **21/21 a passar**, com [`lombok.config`](../../../services/lms-authnusers/lombok.config).
  - **PITest (classes de domínio):** **86% de mutantes mortos (`38/44`)**, **0 mutantes sobreviventes**, **100% de *test strength*** (subiu de 34% para 86%, dos quais 34% → 45% se devem ao `lombok.config`, que exclui código gerado; limiar subido de `30%` para `75%`).
  - **SpotBugs:** **`0` bugs / `0` warnings** (`failOnError=true`).
- **Relay mais rápido (`2026-12-28`):** a campanha de disponibilidade (`#56`) mostrou que o *relay* do `lms-books`, igual a este, atrasava eventos quando havia muitos por enviar. A correção do Rafael foi aplicada nos dois serviços: envia o lote inteiro (100) antes de esperar pelas confirmações, continua enquanto os lotes vierem cheios (até 20) e uma ligação perdida a meio não gasta tentativas. Suites atuais: `lms-readers` **50 unitários + 30 de integração**, PITest 182/213 (85%); `lms-authnusers` **58/58**, PITest 73/79 (92%); SpotBugs sem erros. O `lms-lendings` tem ainda a versão antiga (`#39`).
- **Ensaio com o `lms-lendings` real, pelo *gateway* (`2026-12-28`):**
  - `LendingCreated`, `LendingRenewed`, `LendingReturned` e `LendingOverdue` chegaram à cópia local; os três eventos do P1 notificaram o leitor uma vez cada pelos 3 canais (em modo de simulação, sem servidor de email nem *webhook*). Para o atraso, a data limite foi mudada à mão na BD.
  - *Snapshot* de leitores (`ReaderSnapshotService`): o `lms-lendings`, instalado depois, tinha 0 leitores; reiniciado o `lms-readers`, passou a ter os 3 e a aceitar empréstimos.
  - Perda de exemplar (RF3): o empréstimo passa a ter `lostDate` na cópia e deixa de contar atraso e multa.
- **Ensaio fim-a-fim em Docker** (2 réplicas de `lms-readers`, 1 de `lms-authnusers`, PostgreSQL 16.6, RabbitMQ 3.13.7, servidor de email e recetor de webhooks de teste), executado manualmente e sem script no repositório — tudo passou:
  - registo → login, alteração de username/password e retoma de um registo interrompido;
  - 24 registos simultâneos em 2 réplicas, com números consecutivos e sem repetições;
  - RabbitMQ parado 48 s: nenhum evento perdido, *readiness* sempre `200`;
  - `lms-authnusers` parado: registo devolve `503` em ~3 s sem deixar leitor órfão, e as leituras continuam;
  - 60 empréstimos com 180 eventos em ordem aleatória, repartidos por 2 réplicas: os três endpoints deram o resultado certo;
  - mensagens malformadas na DLQ e notificações reais por email, SMS e webhook (eventos publicados à mão, porque `lms-lendings` ainda não existia).
- **Infraestrutura e scripts:**
  - `docker compose -f Projeto_2/infra/lms-readers/docker-compose.yml config` validado sem erros.
  - `bash -n Projeto_2/infra/dev-up.sh` validado sem erros e permissões `+x` garantidas em `dev-up.sh` e `services/lms-readers/mvnw`.

---

## 3. Tudo o que falta para concluir a `ISSUE-08` a 100%

A `ISSUE-08` (`#37`) **não pode ser fechada a 100% agora** porque depende da `#34` do Gonçalo, sem *commits* a `2026-12-28`:

| # | Marcador no Código | Issue Bloqueante | Responsável | O que falta exatamente | Motivo do bloqueio |
|---:|---|---|---|---|---|
| 1 | `TODO(#34)` | **`ISSUE-05` (`#34`)** — Topologia RabbitMQ & Padrão Saga | **Gonçalo** | Confirmar ou ajustar os nomes definitivos de *exchanges*, *queues*, DLQs, *routing keys* e nomes de eventos nas propriedades `lms.rabbitmq.*` de `lms-readers` e `lms-authnusers`. | A `ISSUE-05` fixa a convenção oficial RabbitMQ de toda a equipa; toda a topologia já está externalizada em propriedades para que o ajuste seja cirúrgico. |
| 2 | ~~`TODO(#39)`~~ ✅ | **`ISSUE-10` (`#39`)** — Novo microserviço `lms-lendings` | **Gonçalo** | **Concluído (`2026-12-28`):** os 3 eventos de notificação P1 e `LendingRenewed`, publicados pelo `lms-lendings` real, foram tratados pelo `lms-readers`, e `ReaderRegistered`/`ReaderUpdated` foram consumidos pelo `lms-lendings`. | — |
| 3 | ~~`TODO(#35)`~~ ✅ | **`ISSUE-06` (`#35`) / `#36`** — `lms-books` + RF1 | **Rafael** | **Concluído (2026-12-26):** RF1 testado ponta-a-ponta contra `lms-readers` com RabbitMQ real (caminho feliz e *timeout*/compensação). | — |
| 4 | ✅ | **`ISSUE-13` (`#42`)** — Pipelines Jenkins | **Rafael** | **Concluído (2026-12-26/27):** `Jenkinsfile`, SpotBugs, JaCoCo e PITest alinhados nos dois serviços; mutantes sobreviventes corrigidos e limiares atualizados (`75%` / `70%`). | — |

> **Nota operacional (ambiente Docker local):** `Projeto_2/infra/postgres-init/01-create-databases.sql` é agora idempotente e aplicado automaticamente em cada `./infra/dev-up.sh` (criando `readers_1` se faltar). Apenas quem tiver corrido uma versão anterior de `lms-readers` deve recriar `readers_1`: o bloqueio passou da coluna `blocked_by_saga_id` para a tabela `reader_lending_blocks`, e o Hibernate (`ddl-auto=update`) não remove a coluna antiga.

**Limites conhecidos:** depois de mudar o username é preciso novo login (o JWT antigo mantém o nome antigo); `top5`, `top5ByGenre` e `{year}/{seq}/lendings` só têm os empréstimos criados no `lms-lendings`, não os que ficaram no monólito; se o `lms-lendings` for instalado com o `lms-readers` já a correr, é preciso reiniciar o `lms-readers` para ele receber os leitores existentes; um evento sem fila associada conta como publicado e só aparece na métrica `outbox_events_unroutable_total`; com o PostgreSQL em baixo mais de cerca de 15 s, os eventos recebidos vão para a DLQ e têm de ser reenviados à mão (ver [ADD, secção 3.6](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md#36-o-que-as-medições-da-56-disseram-destas-decisões)).

---

## 4. Como fechar assim que a `#34` avançar

1. Alinhar as propriedades `lms.rabbitmq.*` em `lms-readers` e `lms-authnusers` com a convenção fechada na `ISSUE-05` (`#34`) e remover os marcadores `TODO(#34)`.
2. Marcar este resumo como `✅ Concluído (100%)` e fechar a issue `#37`.
