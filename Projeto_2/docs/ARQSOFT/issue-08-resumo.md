# Resumo da `ISSUE-08` (`#37`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-08` ([#37](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/37)) — `[ARQSOFT] Novo Microserviço lms-readers (DB-per-Service, Outbox, Notificações P1) e Evolução de lms-authnusers`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Critérios / ASRs:** `ARQSOFT 2.1, 2.2` (`ASR-AVAIL`, `ASR-COMPAT`)  
> **Data de atualização:** `2026-12-26`  
> **Progresso atual:** **~85% concluído** *(100% da Fase A autónoma implementada, revista e validada com Maven, testes unitários/integração, PITest, SpotBugs e um ensaio fim-a-fim em Docker; faltam apenas as sincronizações externas com issues ainda abertas dos colegas para fechar a 100%)*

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

---

## 2. Verificação e Revisão Técnica Executadas

- **`lms-readers` (`mvn -B clean verify -Pmutation` → `BUILD SUCCESS`):**
  - **26 testes unitários** (`ReaderDetailsTest` 7, `ReaderLendingTest` 4, `AuthnUsersAccountClientTest` 6, `OutboxRelayTest` 5, `NotificationConfigAndSenderTest` 4) + **20 testes de integração** (`ReaderResilienceIT` 10: falhas, duplicados e recusas de negócio; `ReaderLendingQueriesIT` 6: os três endpoints com dados de empréstimos; `LMSReadersIntegrationIT` 4: Actuator liveness/readiness, Outbox `FOR UPDATE SKIP LOCKED`, `POST`/`GET`/`PATCH` com `If-Match` `200` e `409 Conflict`, `Location` sem `%2F`, `search`/filtro por nome, JWT RSA + fallback `ApiNinjas`, notificações P1 idempotentes para `LendingCreated`/`LendingReturned`/`LendingOverdue` com *Tolerant Reader*, `UserUpdated`, RF1 e RF3 com compensação) — **46/46 a passar**.
  - **PITest (classes de domínio):** **80% de mutantes mortos (`128/161`)**, **78% de cobertura de linhas**, **95% de *test strength*** (limiar `50%`).
  - **SpotBugs:** **`0` bugs / `0` warnings** (com exclusões alinhadas com `Projeto_1`).
- **`lms-authnusers` (`mvn -B clean verify` → `BUILD SUCCESS`):**
  - Suite existente preservada + `UserDeactivationAndOutboxTest` + `AuthnUsersEvolutionTest` + `AccountLifecycleTest` — **17/17 a passar** (Actuator público, desativação RF2 preservando histórico, bloqueio de login `401`, emissão de `UserUpdated` no Outbox, idempotência, Outbox `FOR UPDATE SKIP LOCKED` e compensação condicional por `sagaId`).
- **Ensaio fim-a-fim em Docker** (2 réplicas de `lms-readers`, 1 de `lms-authnusers`, PostgreSQL 16.6, RabbitMQ 3.13.7, servidor de email e recetor de webhooks de teste), executado manualmente e sem script no repositório — tudo passou:
  - registo → login, alteração de username/password e retoma de um registo interrompido;
  - 24 registos simultâneos em 2 réplicas, com números consecutivos e sem repetições;
  - RabbitMQ parado 48 s: nenhum evento perdido, *readiness* sempre `200`;
  - `lms-authnusers` parado: registo devolve `503` em ~3 s sem deixar leitor órfão, e as leituras continuam;
  - 60 empréstimos com 180 eventos em ordem aleatória, repartidos por 2 réplicas: os três endpoints deram o resultado certo;
  - mensagens malformadas na DLQ e notificações reais por email, SMS e webhook (eventos publicados à mão, porque `lms-lendings` ainda não existe).
- **Infraestrutura e scripts:**
  - `docker compose -f Projeto_2/infra/lms-readers/docker-compose.yml config` validado sem erros.
  - `bash -n Projeto_2/infra/dev-up.sh` validado sem erros e permissões `+x` garantidas em `dev-up.sh` e `services/lms-readers/mvnw`.

---

## 3. Tudo o que falta para concluir a `ISSUE-08` a 100%

A `ISSUE-08` (`#37`) **não pode ser fechada a 100% agora** porque depende de **4 sincronizações/validações com issues ainda abertas dos colegas** (todas sem commits nem PRs no repositório do grupo a `2026-12-23`, data da última consulta):

| # | Marcador no Código | Issue Bloqueante | Responsável | O que falta exatamente | Motivo do bloqueio |
|---:|---|---|---|---|---|
| 1 | `TODO(#34)` | **`ISSUE-05` (`#34`)** — Topologia RabbitMQ & Padrão Saga | **Gonçalo** | Confirmar ou ajustar os nomes definitivos de *exchanges*, *queues*, DLQs, *routing keys* e nomes de eventos nas propriedades `lms.rabbitmq.*` de `lms-readers` e `lms-authnusers`. | A `ISSUE-05` fixa a convenção oficial RabbitMQ de toda a equipa; toda a topologia já está externalizada em propriedades para que o ajuste seja cirúrgico. |
| 2 | `TODO(#39)` | **`ISSUE-10` (`#39`)** — Novo microserviço `lms-lendings` | **Gonçalo** | Validar integração real fim-a-fim dos 3 eventos de notificação P1 (`LendingCreated`, `LendingReturned`, `LendingOverdue`) publicados por `lms-lendings` → `lms-readers` e do consumo de `ReaderRegistered`/`ReaderUpdated` por `lms-lendings`. | Os consumidores já estão validados com eventos simulados, mas falta o produtor real (`lms-lendings`) para confirmar payloads e entrega real via RabbitMQ. |
| 3 | `TODO(#35)` | **`ISSUE-06` (`#35`)** — Evolução de `lms-books` | **Rafael** | Validar integração real de eventos de catálogo/género publicados por `lms-books` → `lms-readers` (e preparação de RF1). | `lms-books` ainda não publica eventos de consolidação/catálogo de género no formato novo. |
| 4 | — | **`ISSUE-13` (`#42`)** — Pipelines Jenkins | **Rafael** | Alinhar plugins QA (`SpotBugs`, `JaCoCo`, `PITest`) e perfis Maven no `pom.xml` de `lms-authnusers` (e confirmar o `pom.xml` de `lms-readers`) quando os pipelines CI/CD forem adicionados. | Evitar conflitos de merge no `pom.xml` de `lms-authnusers` com o trabalho de CI do Rafael. |

> **Nota operacional (ambiente Docker local):** como `readers_1` foi adicionado a `Projeto_2/infra/postgres-init/01-create-databases.sql`, quem já tiver inicializado o volume Postgres local tem de recriar o volume (`./infra/dev-up.sh down` + `docker volume rm lms-base_postgres_volume`) ou executar `CREATE DATABASE readers_1;` manualmente no Postgres. Quem já correu uma versão anterior de `lms-readers` deve recriar `readers_1`: o bloqueio passou da coluna `blocked_by_saga_id` para a tabela `reader_lending_blocks`, e o Hibernate (`ddl-auto=update`) não remove a coluna antiga.

**Limites conhecidos:** depois de mudar o username é preciso novo login (o JWT antigo mantém o nome antigo); `top5`, `top5ByGenre` e `{year}/{seq}/lendings` só têm dados quando `lms-lendings` (`ISSUE-10`) publicar os eventos, com `genre` em `LendingCreated` e o evento novo `LendingRenewed`; falta definir com a `ISSUE-11` o evento que fecha um empréstimo por perda (RF3), que até lá aparece como ativo; um evento sem fila associada conta como publicado e só aparece na métrica `outbox_events_unroutable_total`.

---

## 4. Como fechar os últimos ~15% assim que `#34`, `#35`, `#39` e `#42` avançarem

1. Alinhar as propriedades `lms.rabbitmq.*` em `lms-readers` e `lms-authnusers` com a convenção fechada na `ISSUE-05` (`#34`) e remover os marcadores `TODO(#34)`.
2. Subir os 4 microserviços + Postgres + RabbitMQ em conjunto (`./infra/dev-up.sh`), criar um leitor e um empréstimo real em `lms-lendings` (`#39`) e comprovar o disparo real das notificações P1 (e da sincronização de género com `lms-books`, `#35`), removendo `TODO(#39)` e `TODO(#35)`.
3. Alinhar os plugins QA de `lms-authnusers/pom.xml` com a `ISSUE-13` (`#42`).
4. Marcar este resumo como `✅ Concluído (100%)` e fechar a issue `#37`.
