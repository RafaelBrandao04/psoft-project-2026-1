# ADD Iteração 2 — Disponibilidade (`ASR-AVAIL`), Compatibilidade (`ASR-COMPAT`) e Padrões de Dados/Eventos

> **Issue:** `ISSUE-04` ([#33](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/33)) · **Cadeira:** ARQSOFT (Projeto 2)  
> **Autor:** Daniel Silva (`1231046`)  
> **Critérios da Grelha P2:** `1.1` Alinhamento de Negócio & Migração · `1.2` ADD, Modelos Visuais & Alternativas · `1.3` Adoção de Padrões de Microserviços (**Database-per-Service**, **Transactional Outbox**, **Domain Events**)  
> **Estado:** 🟢 **Implementada (`#37`, `#38`) e revista com as medições oficiais** ([secção 3.6](#36-o-que-as-medições-da-56-disseram-destas-decisões)) — valores dos cenários fechados na [`#31`](../quality-scenarios.md) como pressupostos do grupo.

---

## 1. Análise de Propagação de Falhas (Monólito P1 vs. Microserviços P2) e Âmbito de Migração (`ARQSOFT 1.1`)

### 1.1 Diagnóstico do Monólito (`Projeto_1/`) e Ponto de Partida (`Projeto_2/`)

A inspeção direta do código-fonte do monólito em `Projeto_1/` e dos dois microserviços fornecidos em `Projeto_2/services/` revela **cinco vetores concretos de propagação de falhas e acoplamento** que comprometem `ASR-AVAIL` e `ASR-COMPAT`:

| # | Problema observado no código atual | Evidência concreta no repositório | Impacto arquitetural (`ASR-AVAIL` / `ASR-COMPAT`) |
|---|---|---|---|
| **P1** | **Base de dados monolítica partilhada com relações JPA entre domínios** | Em `Projeto_1/.../readermanagement/model/ReaderDetails.java`, `ReaderDetails` mantém `@OneToOne private Reader reader` e `@ManyToMany private List<Genre> interestList`. | Qualquer alteração de esquema, *lock* de tabela ou indisponibilidade da BD paralisa simultaneamente catálogo, leitores, empréstimos e autenticação; impede evolução e *deployment* independentes. |
| **P2** | **Acoplamento síncrono multi-domínio nos controladores REST** | Em `Projeto_1/.../readermanagement/api/ReaderController.java`, o controlador injeta diretamente `UserService`, `LendingService` e `ApiNinjasService` (chamada HTTP externa dentro de `GET /api/readers/{year}/{seq}`). | Degradação ou saturação num domínio ou numa API externa propaga latência e esgota *threads* do servidor web de todo o monólito. |
| **P3** | **Eventos *in-process* sem durabilidade nas notificações P1** | Em `Projeto_1/.../readermanagement/infrastructure/notifications/LendingNotificationListener.java`, os eventos `LendingCreatedEvent`, `LendingReturnedEvent` e `LendingOverdueEvent` são escutados com `@TransactionalEventListener(phase = AFTER_COMMIT)` e resolvem `email`/`name` via `r.getReader().getUsername()` (JPA para `User`). | Embora proteja a transação local no monólito, um *crash* da JVM entre o *commit* e o envio perde definitivamente a notificação; além disso, o acoplamento JPA a `User` é inviável com `Database-per-Service`. |
| **P4** | **Problema de *dual-write* e filas não duráveis no `lms-books` fornecido** | Em `Projeto_2/services/lms-books/.../BookEventsRabbitmqPublisherImpl.java`, `template.convertAndSend(...)` é invocado fora de qualquer transação/Outbox e exceções são engolidas (`catch` + `return null`). Em `RabbitmqClientConfig.java`, os consumidores usam `new AnonymousQueue()` (exclusivas e *auto-delete*). Em `BookRabbitmqController.java`, a desserialização usa `new ObjectMapper()` sem tolerância a campos novos nem controlo formal de idempotência. | Se o RabbitMQ estiver indisponível após o *commit* na BD, o evento perde-se silenciosamente (inconsistência permanente entre serviços). Filas *auto-delete* descartam mensagens durante reinícios ou *deploys*. `ObjectMapper` estrito quebra consumidores quando o produtor adiciona campos novos (*violação de `ASR-COMPAT`*). |
| **P5** | **`lms-authnusers` sem mensageria, observabilidade nem *outbox*** | `Projeto_2/services/lms-authnusers/pom.xml` não inclui `spring-boot-starter-amqp`, `spring-boot-starter-actuator` nem Pact; `User.java` usa `@GeneratedValue Long id` e apenas `boolean enabled`. | Impossibilita a participação fiável do serviço na Saga RF2 (desativação de conta com compensação), impede *health checks* automáticos em produção e não permite coordenação assíncrona. |

### 1.2 Delimitação e Justificação do Âmbito sob Responsabilidade (`lms-readers` e `lms-authnusers`)

No contexto da migração progressiva para **4 microserviços colaborantes** (`lms-authnusers`, `lms-books`, `lms-readers`, `lms-lendings`), esta iteração delimita dois *bounded contexts* críticos para a disponibilidade e compatibilidade:

1. **Novo microserviço `lms-readers` (extraído de `Projeto_1`):**
   - **Responsabilidades:** gestão do perfil do leitor (`ReaderDetails`), interesses por género (participação na Saga **RF1**), ciclo de vida de filiação (`ACTIVE` → `PENDING_CLOSURE` → `CLOSED`, iniciador da Saga **RF2**), estado de bloqueio para novos empréstimos (`BLOCKED`, participação na Saga **RF3**) e **preservação integral dos mecanismos configuráveis de notificação do P1** (`NotificationConfig`, `NotificationSender`, `CompositeNotificationSender` com canais `email`, `sms` e `webhook` selecionáveis em *setup time* via `library.properties` / variáveis de ambiente).
   - **Isolamento de dados e falhas externas:** possui base de dados PostgreSQL própria (`readers_1`). Para preservar as notificações P1 sem acoplar BDs nem fazer chamadas HTTP síncronas bloqueantes a `lms-authnusers`, `lms-readers` **replica localmente `email` e `fullName`** em `ReaderDetails` (preenchidos no registo e mantidos coerentes por eventos `UserUpdated`; a conta de acesso é criada em `lms-authnusers`, ver `TM-06`) e armazena os géneros de interesse por identificador de negócio (`genreName`), eliminando `@OneToOne Reader` e `@ManyToMany Genre`. Adicionalmente, chamadas à API externa não-crítica (`ApiNinjasService` em `GET /api/readers/{year}/{seq}`) passam a usar *timeout* curto + *graceful fallback* (devolvendo *quote* vazia em vez de propagar HTTP `500`).
2. **Evolução de `lms-authnusers` (fornecido e estendido):**
   - **Responsabilidades:** emissão de tokens JWT assinados com chave privada RSA (`/api/public/login`, `/api/public/register`), gestão administrativa de contas (`/api/admin/users`) e operação de desativação lógica (`enabled = false`) preservando o registo para integridade histórica (**RF2**).
   - **Vantagem crítica para `ASR-AVAIL`:** a validação dos JWT nos restantes microserviços (`lms-books`, `lms-readers`, `lms-lendings`) é ***stateless*** mediante chave pública RSA (`rsa.public.key`). Assim, uma indisponibilidade temporária de `lms-authnusers` impede novos logins, mas **não interrompe operações de utilizadores já autenticados** nos restantes serviços. A exceção é o registo de leitores e a mudança de *username*, password ou nome, que dependem do dono das contas (`TM-06`).
   - **Limite conhecido:** a desativação de uma conta (RF2) impede logins novos, mas um JWT já emitido continua válido até expirar (10 h) nos serviços que só validam a assinatura. Decisão tomada na `ISSUE-09` ([`rf2-encerramento-leitor.md`](../functional-requirements/rf2-encerramento-leitor.md), decisão **D5**): manter validação *stateless* por `ASR-AVAIL`, aceitando a janela de expiração (melhoria futura: reduzir TTL + *refresh token*).
   - **Evoluções arquiteturais:** adição de RabbitMQ + Transactional Outbox + consumidores idempotentes (para participar na Saga RF2 e publicar eventos `UserUpdated` / `UserAccountDisabled`), Spring Boot Actuator (`/actuator/health`, `/actuator/info`, `/actuator/metrics`) e migração da configuração multi-réplica (`application-instance2.properties` migrado de H2 para PostgreSQL `users_1` na `#37`).

---

## 2. Drivers Arquiteturais e Cenários de Qualidade (`ASR-AVAIL` e `ASR-COMPAT`)

> **Valores (`#31`):** as medidas marcadas `[PRESSUPOSTO #31]` são pressupostos do grupo, sem resposta do PO. A razão de cada um está em [quality-scenarios.md](../quality-scenarios.md#2-pressupostos-de-negócio).

| ID | ASR (C2) | Fonte | Estímulo | Artefacto | Ambiente | Resposta Esperada | Medida de Resposta |
|---|---|---|---|---|---|---|---|
| **QA-AVAIL-01** | `ASR-AVAIL` | Falha de processo / contentor | Uma instância de `lms-readers` ou `lms-authnusers` termina abruptamente sob tráfego ativo | Serviços de leitores e autenticação e ponto de entrada do sistema | Produção / Staging (múltiplas instâncias por serviço) | O sistema deteta a instância indisponível, redireciona o tráfego para instâncias saudáveis e repõe automaticamente a instância em falta | `[PRESSUPOSTO #31]` Taxa de erro HTTP durante a janela de falha ≤ 1%; recuperação automática da instância em ≤ 30 s; sem perda de transações confirmadas |
| **QA-AVAIL-02** | `ASR-AVAIL` | Falha parcial de dependência / mensageria | O canal de mensageria ou um serviço dependente (`lms-lendings` / `lms-authnusers`) fica indisponível temporariamente durante uma escrita local | Fronteira de persistência e comunicação assíncrona entre serviços | Operação normal / falha parcial controlada | As mutações locais são concluídas sem erro e os eventos de domínio ficam retidos com durabilidade; ao regressar a dependência, são entregues sem perda e processados sem efeitos duplicados | `[PRESSUPOSTO #31]` 0 eventos perdidos após retoma da dependência (duração de falha controlada ≤ 60 s); reconciliação eventual em ≤ 15 s após recuperação |
| **QA-AVAIL-03** | `ASR-AVAIL` | Falha de canal externo de notificação | Um canal externo (ex.: SMTP/Email ou Webhook) falha ou excede *timeout* ao notificar um leitor sobre um empréstimo | Subsistema de notificações de `lms-readers` | Operação normal | A falha fica isolada no canal afetado (os restantes canais continuam a enviar) e nunca propaga erro nem latência para as operações de empréstimo em `lms-lendings` | `[PRESSUPOSTO #31]` 0% de impacto na latência/sucesso dos pedidos REST de `lms-lendings`; restantes canais entregam normalmente |
| **QA-AVAIL-04** | `ASR-AVAIL` | Falha da infra herdada da Iteração 1 (*gateway* ou repositório de leitura do catálogo) | O repositório de leitura do catálogo (`TM-01`/`TM-02`) reinicia ou perde dados, ou uma instância do *gateway* (`TM-03`) falha | Ponto de entrada do sistema e lado de leitura do catálogo | Operação normal / produção | Uma falha do repositório de leitura afeta apenas as consultas do catálogo, que respondem `503` com `Retry-After` em vez de `500` (escritas, leitores, contas e empréstimos continuam operacionais) e o modelo de leitura reconstrói-se automaticamente a partir da fonte de verdade sem intervenção manual; uma instância falhada do *gateway* é contornada e reposta automaticamente | `[PRESSUPOSTO #31]` 0 dados perdidos (fonte de verdade preservada); pedido de reconstrução ≤ 10 s depois de o repositório voltar; reconstrução do catálogo de referência (10 livros) concluída em ≤ 15 s após o pedido; com mais livros, registar o tempo e o tamanho |
| **QA-COMPAT-01** | `ASR-COMPAT` | Evolução interna de microserviços / migração progressiva | Funcionalidades de leitores e autenticação são migradas do monólito P1 para microserviços e adicionam-se fluxos distribuídos (RF1–RF3) | APIs REST externas (`/api/readers/**`, `/api/public/**`, `/api/admin/users/**`) | Evolução contínua / coabitação com clientes P1 | Os clientes existentes continuam a operar sem alterações nos contratos REST existentes; os novos fluxos distribuídos são expostos em endpoints dedicados (`202 Accepted`) ou versões explícitas | `[PRESSUPOSTO #31]` 100% dos contratos REST existentes de P1 (coleção Postman/testes de regressão) preservados sem *breaking changes* no ponto de entrada único, incluindo os três endpoints de leitores dependentes de empréstimos |
| **QA-COMPAT-02** | `ASR-COMPAT` | Alteração de esquema num produtor de eventos | Um serviço produtor altera o *payload* JSON ou o encaminhamento de um evento (adição compatível vs. remoção/renomeação *breaking*), incluindo eventos de catálogo (`TM-01`) | Contratos de mensagens entre `lms-books` (*command*/*query*), `lms-readers`, `lms-lendings` e `lms-authnusers` | Pipeline CI/CD (verificação automatizada de contratos) | Alterações aditivas não partem consumidores existentes; alterações *breaking* são detetadas automaticamente antes do *deploy*, impedindo a promoção da versão incompatível | 100% das alterações *breaking* em contratos publicados bloqueiam a promoção na CI/CD |

*(Nota `C2`: os mecanismos concretos que concretizam estes cenários — Traefik replicado, Transactional Outbox, `CompositeNotificationSender`, `ReadModelBootstrap`, cópia local `reader_lendings`, `Tolerant Reader` e Pact Broker / `can-i-deploy` — são escolhas de desenho e implementação documentadas nas Secções 3.3 e 3.4, separadas das expectativas de negócio acima.)*

---

## 3. Processo ADD 3.0 — Iteração 2 (`ARQSOFT 1.2`)

Seguindo a mesma estrutura **ADD 3.0 (Passos 2 a 7)** adotada pela equipa no Projeto 1:

### 3.1 Passo 2 — Objetivo da Iteração e Drivers Selecionados
- **Objetivo:** isolar falhas de dados, de processos, de infraestrutura herdada da Iteração 1 (*gateway* e MongoDB) e de canais externos entre os microserviços, garantindo publicação fiável de eventos e evolução independente de contratos REST e assíncronos sem quebrar clientes existentes do P1.
- **Drivers selecionados:** `ASR-AVAIL` (`QA-AVAIL-01..04`), `ASR-COMPAT` (`QA-COMPAT-01..02`), cenários transitados da [Iteração 1](add-iteracao-1-perf-apiled.md) (disponibilidade do Traefik e do MongoDB; compatibilidade dos eventos de catálogo), capacidade P1 **Notificações Multicanal a Leitores**, requisito distribuído **RF2** e restrições das **10 Regras Obrigatórias das Sagas** (foco nas regras #2, #5, #7, #8, #9 e #10).

### 3.2 Passo 3 — Elementos do Sistema a Refinar
- **Elementos alvo:** fronteira de dados e mensageria de **`lms-readers`** (novo) e **`lms-authnusers`** (evoluído), contratos REST externos `/api/readers/**`, `/api/public/**` e `/api/admin/users/**`, contratos de **Domain Events** trocados entre os 4 serviços via RabbitMQ (incluindo os eventos de catálogo do `TM-01`), e resiliência operacional do Traefik e do MongoDB.

### 3.3 Passo 4 — Táticas Arquiteturais (SEI) e Conceitos de Desenho

| Driver | Categoria SEI | Tática Aplicada | Concretização no Desenho |
|---|---|---|---|
| `ASR-AVAIL` | *Detect Faults* | **Ping/Echo & Health Monitoring** | Spring Boot Actuator (`/actuator/health/readiness` e `liveness`) e `/ping` do Traefik verificados pelo orquestrador. |
| `ASR-AVAIL` | *Recover from Faults* | **Active Redundancy & State Resynchronization** | ≥2 réplicas *stateless* por serviço atrás do Traefik, validação JWT *stateless* (RSA) e reconstrução do MongoDB por *snapshot* (`CatalogSnapshotRequested`, que cada réplica *query* envia sozinha quando encontra o modelo vazio ou depois de uma falha de acesso ao MongoDB; `republish` a pedido para reconstrução manual). |
| `ASR-AVAIL` | *Recover from Faults* | **Retry (Bounded) & Escalation** | `OutboxRelay` com *backoff* exponencial, `maxRetries = 5` e marcação `FAILED` + métrica (sem *retry* infinito). |
| `ASR-AVAIL` | *Prevent / Contain Faults* | **Isolation & Graceful Degradation** | `Database-per-Service`, comunicação assíncrona via filas duráveis/DLQ, isolamento por canal em `CompositeNotificationSender` e *fallback* em `ApiNinjasService`. |
| `ASR-COMPAT` | *Reduce Coupling / Defer Binding* | **Encapsulate & Use an Intermediary** | API Gateway / Strangler Fig preserva rotas P1; política *Expand-and-Contract* + novos endpoints `202 Accepted` para Sagas. |
| `ASR-COMPAT` | *Restrict Dependencies* | **Tolerant Reader & Consumer-Driven Contracts** | `FAIL_ON_UNKNOWN_PROPERTIES = false`, `eventVersion` no envelope e verificação automatizada via Pact Broker (`can-i-deploy`). |

**Táticas vs. drivers** (mesmo formato da aula de ADD e da Iteração 1):

| Driver | Isolation (BD / filas) | Active redundancy & resync | Bounded retry & escalation | Health monitoring | Encapsulate & intermediary | Tolerant Reader & CDC |
|---|:-:|:-:|:-:|:-:|:-:|:-:|
| `ASR-AVAIL` | X | X | X | X | - | - |
| `ASR-COMPAT` | - | - | - | - | X | X |
| `ASR-ELAST` (hardware parcimonioso) | X | X | - | - | - | - |
| **Conceito de desenho** | Database-per-Service + DLQ (`TM-04`) | Réplicas *stateless*, JWT RSA, *snapshot* MongoDB (`TM-04`) | Transactional Outbox (`TM-04`) | Actuator *readiness*/*liveness* (`TM-04`) | REST *non-breaking* + HTTP seletivo (`TM-05`, `TM-06`) | Domain Events versionados + Pact (`TM-05`) |

**Conceitos arquiteturais** (alternativas consideradas por driver e seleção):

| Requisito / Driver | Alternativa 1 | Alternativa 2 | Alternativa 3 | Alternativa 4 | Seleção |
|---|---|---|---|---|---|
| `ASR-AVAIL`: isolamento e publicação fiável | HTTP síncrono + 2PC/XA | *Dual-write* direto | Outbox via CDC (Debezium + Kafka) | DB-per-Service + Outbox (*polling* `SKIP LOCKED`) + idempotência | **4** (`TM-04`) |
| `ASR-COMPAT`: evolução de APIs e contratos | Reescrita *breaking* REST | Apenas testes E2E | Schema Registry sem CDC | REST *non-breaking* + cópia local CQRS + *Tolerant Reader* + Pact CDC | **4** (`TM-05`) |
| `ASR-COMPAT` / `ASR-AVAIL`: contas do leitor | Evento assíncrono c/ password | Cliente/Gateway chama 2 serviços | Chamada HTTP seletiva `lms-readers` → `lms-authnusers` | — | **3** (`TM-06`) |

### 3.4 Alternativas de Desenho e Technical Memos (`TM-04`, `TM-05` e `TM-06`)

#### Decisão `TM-04` — Disponibilidade, Isolamento de Dados, Publicação Fiável e Resiliência da Infra (`ASR-AVAIL`)

| Dimensão | Alternativa | Prós | Contras e Riscos | Custo | Decisão |
|---|---|---|---|---|---|
| **Comunicação e Consistência entre Serviços** | **A4.1 — Chamadas HTTP Síncronas + Transações Distribuídas (2PC/XA)** | • Consistência forte imediata.<br/>• Modelo mental semelhante ao monólito. | • **Viola `ASR-AVAIL`:** acoplamento temporal forte — se 1 serviço cair, toda a operação falha.<br/>• 2PC impõe bloqueios distribuídos, péssima escalabilidade e não é suportado de forma prática entre PostgreSQL, RabbitMQ e serviços heterogéneos. | Muito Alto | **Rejeitada** |
| **Publicação de Eventos** | **A4.2 — *Dual-Write* Direto (BD + `RabbitTemplate.convertAndSend`, como no `lms-books` original)** | • Implementação trivial.<br/>• Sem tabela auxiliar nem *polling*. | • **Viola `ASR-AVAIL` (`QA-AVAIL-02`):** não existe atomicidade entre *commit* na BD e envio ao RabbitMQ — queda da rede/broker ou *crash* da JVM entre os dois passos causa perda silenciosa de eventos ou eventos fantasma. | Baixo | **Rejeitada** |
| **Implementação do Outbox** | **A4.3 — Transactional Outbox com *Log Tailing* / CDC (Debezium + Kafka Connect)** | • Latência muito baixa (milissegundos) e zero *polling* SQL na BD.<br/>• Desacopla completamente o relay da aplicação. | • **Custo operacional desproporcional** para a infraestrutura disponível (exige WAL logical decoding + Debezium + Kafka/Connect extra), agravando `ASR-ELAST`. | Muito Alto | **Rejeitada** |
| **Solução Integrada** | **A4.4 — Database-per-Service + Mensageria Assíncrona (RabbitMQ durável) + Transactional Outbox (*Polling Relay* com *retry* limitado) + Consumidores Idempotentes + Recuperação de Gateway/MongoDB** | • **Cumpre `ASR-AVAIL` e regras 6–10 das Sagas.**<br/>• Atomicidade garantida numa única transação ACID local (domínio + `outbox_events`).<br/>• Isolamento total de falhas entre serviços e proteção contra quedas temporárias do broker.<br/>• Infraestrutura leve (reutiliza PostgreSQL e RabbitMQ já existentes). | • Introduz consistência eventual e ligeira latência de propagação (`500 ms`–`1 s`).<br/>• Entrega *at-least-once* obriga a idempotência explícita em todos os consumidores.<br/>• Requer expurgo periódico de `outbox_events` e monitorização de registos `FAILED`. | Médio | **SELECIONADA** |

![ALT_TM04_Outbox.png](../Alternativas/ALT_TM04_Outbox.png)

**Technical Memo `TM-04`**

| Campo | Conteúdo |
|---|---|
| **Issue** | A BD partilhada do P1, o *dual-write* com filas *auto-delete* do código fornecido (P1–P5) e os novos componentes da Iteração 1 (Traefik e MongoDB) criam pontos de propagação de falhas e perda silenciosa de eventos. |
| **Problem** | Como isolar falhas entre `lms-readers`, `lms-authnusers`, `lms-books` e `lms-lendings`, garantir entrega sem perda de notificações P1 e passos de Saga sob quedas temporárias de réplicas ou do RabbitMQ, e delimitar o impacto de falhas do Traefik e do MongoDB? |
| **Summary of solution** | Adotar as táticas *Isolation*, *Active Redundancy & State Resynchronization*, *Bounded Retry & Escalation* e *Health Monitoring*: Database-per-Service, JWT *stateless*, Transactional Outbox com `FOR UPDATE SKIP LOCKED`, filas duráveis + DLQ com consumidores idempotentes, e recuperação automática do *gateway* e do modelo de leitura MongoDB. |
| **Factors** | • Queda de uma réplica aplicacional não pode exceder 1% de erro nem perder transações confirmadas (`QA-AVAIL-01`).<br/>• Queda temporária do RabbitMQ (≤ 60 s) não pode perder eventos (`QA-AVAIL-02`).<br/>• Falha de canal externo (SMTP/SMS/Webhook) ou de `ApiNinjas` não pode afetar empréstimos nem restantes canais (`QA-AVAIL-03`).<br/>• O Traefik e o MongoDB introduzidos na Iteração 1 não podem transformar-se em pontos de perda de dados (`QA-AVAIL-04`).<br/>• O sistema corre com ≥2 réplicas por serviço em *staging*/produção e uso parcimonioso de *hardware* (`ASR-ELAST`).<br/>• Regras obrigatórias das Sagas #6–#10 (Outbox em todos os passos, sem *retry* infinito, idempotência, IDs no backend). |
| **Solution** | 1. **Database-per-Service:** `lms-readers` com PostgreSQL dedicado (`readers_1`) e replicação local de `email`/`fullName`; `lms-authnusers` com PostgreSQL dedicado (`users_1`), partilhado pelas réplicas do serviço (`application-instance2.properties` migrado de H2 para `users_1`).<br/>2. **JWT *Stateless* e Isolamento Externo:** validação RSA por chave pública local em todos os serviços (uma queda de `lms-authnusers` só afeta novos logins e `TM-06`); isolamento por canal em `CompositeNotificationSender` e *timeout* + *fallback* em `ApiNinjasService`.<br/>3. **Transactional Outbox:** gravar entidade + `outbox_events` na mesma transação `@Transactional`; `OutboxRelay` (`@Scheduled` + `SELECT ... FOR UPDATE SKIP LOCKED` para segurança em múltiplas réplicas) publica com *publisher confirms*, limite de tentativas por NACK (`maxRetries = 5` com *backoff* exponencial) e escalonamento para `FAILED` + métrica Micrometer. Broker inacessível não gasta tentativas (eventos ficam `PENDING` com *backoff* até 10 s).<br/>4. **Consumidores Idempotentes + Filas Duráveis + DLQ:** filas duráveis nomeadas por serviço (substituindo `AnonymousQueue`) e tabela `processed_events` (`event_id` UUID gravado na mesma transação que aplica o efeito).<br/>5. **Disponibilidade do *Gateway* (Traefik) e do MongoDB (transitado da Iteração 1):** o Traefik é totalmente *stateless* (sem sessões em memória): em produção corre com *health check* (`/ping`), `restart_policy` e modo replicado/*global* no Docker Swarm, retirando réplicas aplicacionais do balanceamento via `/actuator/health/readiness` (que permanece `UP` mesmo com RabbitMQ em baixo, permitindo continuar a aceitar escritas locais na Outbox). O MongoDB (`books_query`) guarda apenas um modelo de leitura **descartável**: se cair, degrada exclusivamente as leituras do catálogo (`lms-books-query`), sem afetar escritas (`lms-books-command`), leitores, contas nem empréstimos; a fonte de verdade continua em PostgreSQL. Durante a queda, essas leituras respondem `503` com `Retry-After` ao fim de cerca de 3 s (`serverSelectionTimeoutMS` do *driver*, 30 s por omissão). A reconstrução é automática e por *snapshot*: o `ReadModelBootstrap` de cada réplica *query* verifica o MongoDB no arranque e de 10 em 10 s, e pede o *snapshot* (`CatalogSnapshotRequested`) quando o modelo está vazio ou quando o MongoDB volta depois de uma falha de acesso, recriando também os índices, sem reiniciar nenhuma réplica. O `POST /api/admin/catalog/republish` fica para reconstrução manual. |
| **Motivation** | `FOR UPDATE SKIP LOCKED` resolve a publicação concorrente entre réplicas sem infraestrutura pesada como Debezium/Kafka (`ASR-ELAST`). Tratar o MongoDB como projeção descartável reconstruível por *snapshot* contém falhas sem duplicar custos operacionais no ambiente de laboratório. |
| **Alternatives** | A4.1–A4.3 (tabela acima). Para o MongoDB, um *replica set* de 3 nós foi avaliado e deixado como evolução de produção pelo custo de memória face a `ASR-ELAST`. |
| **Pending issues** | • **Latência de propagação:** atraso de `500 ms–1 s` entre *commit* e publicação (aceitável para notificações e Sagas `202`).<br/>• **Expurgo e monitorização:** `OutboxHousekeeping` limpa diariamente `PUBLISHED` (> 7 dias) e `processed_events` (> 30 dias); registos `FAILED` nunca são apagados e exigem intervenção.<br/>• **Janela de indisponibilidade de leitura do catálogo:** sem *replica set* MongoDB, uma queda do contentor MongoDB interrompe `GET /api/books/**` até ele regressar.<br/>• **Recuperação do MongoDB:** uma réplica *query* que não chega ao MongoDB deixa de consumir e devolve o evento à fila, em vez de o mandar para a DLQ. Fechado no `#35` e no `#56`: o `ReadModelBootstrap` verifica o modelo de 10 em 10 s e pede um *snapshot* quando está vazio ou depois de uma falha de acesso (mesmo que o MongoDB volte com os dados); cada réplica *command* junta os pedidos que recebe em 30 s, por isso uma falha pode dar um *snapshot* por réplica *command* (os repetidos são ignorados pela regra de versões). Medido em [`EXP-AVAIL-03`](../../evaluation/availability-experiments.md): 21,9–30,6 s para cerca de 6 000 livros na campanha preliminar e **36,3 · 28,7 s para 8 863 · 9 040 livros** na campanha oficial (`v1.0-frozen`); o tempo cresce com o catálogo.<br/>• **Revogação de JWT após RF2:** fechado na `ISSUE-09` ([`rf2-encerramento-leitor.md`](../functional-requirements/rf2-encerramento-leitor.md), decisão **D5**): mantém-se validação *stateless* por `ASR-AVAIL`; novos *logins* devolvem `401` e um token já emitido expira naturalmente (melhoria futura: reduzir TTL + *refresh token*). |

---

#### Decisão `TM-05` — Compatibilidade de Consumidores, Evolução Independente e Contratos CDC (`ASR-COMPAT`)

| Dimensão | Alternativa | Prós | Contras e Riscos | Custo | Decisão |
|---|---|---|---|---|---|
| **Evolução de APIs REST** | **A5.1 — Reescrita *Breaking* dos Endpoints REST de P1 (ex.: alterar `POST /api/readers` para `202` ou alterar `ReaderView`)** | • Uniformiza todas as respostas sem manter legado. | • **Viola `ASR-COMPAT` (`QA-COMPAT-01`):** quebra clientes existentes do P1 (coleções Postman, clientes HTTP) sem necessidade extrema. | Baixo | **Rejeitada** |
| **Validação de Contratos Entre Serviços** | **A5.2 — Apenas Testes End-to-End (E2E) com Todos os Serviços Ativos** | • Testa o fluxo completo com infraestrutura real. | • **Lentos, frágeis e acoplados:** obrigam a levantar os 4 microserviços + BDs + broker em cada build, inviabilizando CI independente (`ODSOFT NFR 4`) e falhando `ARQSOFT 2.3` / `ODSOFT 1.4`. | Alto | **Rejeitada** |
| **Validação de Contratos Entre Serviços** | **A5.3 — Schema Registry Centralizado (Avro/Protobuf) sem Testes Orientados pelo Consumidor** | • Valida estrutura sintática das mensagens em *runtime*. | • Não verifica as expectativas reais de cada consumidor individual nem garante compatibilidade por consumidor; adiciona outro componente de infraestrutura. | Alto | **Rejeitada** |
| **Solução Integrada** | **A5.4 — Política REST *Non-Breaking* (Expand-and-Contract + Endpoints `202 Accepted` para Sagas + Cópia Local CQRS) + Domain Events Versionados (*Tolerant Reader*) + CDC com Pact Broker** | • **Cumpre `ASR-COMPAT`, `ARQSOFT 2.3` e `ODSOFT 1.4` (60% de C1).**<br/>• Preserva todos os contratos REST do P1 atrás do Traefik.<br/>• Verifica produtores e consumidores de forma independente na CI sem levantar o sistema inteiro. | • Exige disciplina na publicação de pacts ligados ao Git SHA e execução do `can-i-deploy`.<br/>• CDC valida o contrato das mensagens, mas **não substitui** testes funcionais de domínio nem de integração da Saga. | Médio | **SELECIONADA** |

![ALT_TM05_CDC.png](../Alternativas/ALT_TM05_CDC.png)

**Technical Memo `TM-05`**

| Campo | Conteúdo |
|---|---|
| **Issue** | A migração para microserviços e a evolução independente das equipas/serviços podem quebrar clientes REST do P1 ou consumidores de eventos assíncronos (P4). |
| **Problem** | Como permitir que `lms-books`, `lms-readers`, `lms-lendings` e `lms-authnusers` evoluam e façam *deploy* independentemente sem quebrar clientes REST do P1 nem consumidores de eventos (incluindo os eventos de catálogo da Iteração 1)? |
| **Summary of solution** | Adotar as táticas *Encapsulate*, *Tolerant Reader* e *Consumer-Driven Contracts*: preservar os contratos REST do P1 atrás do Traefik (com cópia local CQRS em `lms-readers` para consultas dependentes de empréstimos), isolar as Sagas em novos endpoints `202 Accepted`, versionar eventos com *Expand-and-Contract* e impor verificação CDC no Pact Broker (`can-i-deploy`). |
| **Factors** | • Os clientes REST do P1 não podem ser afetados (`QA-COMPAT-01`).<br/>• Alterações aditivas em eventos não podem partir consumidores; alterações *breaking* têm de bloquear o pipeline (`QA-COMPAT-02`).<br/>• Endpoints de leitores como `top5`, `top5ByGenre` e `{year}/{seq}/lendings` dependem de empréstimos.<br/>• O `lms-books` passou a publicar eventos de catálogo completos (`BOOK_CREATED`, `BOOK_UPDATED`, `Author*`, `BookCopy*`) com `version` (Iteração 1).<br/>• `ARQSOFT 2.3` e `ODSOFT 1.4` exigem testes CDC com verificação do fornecedor na CI. |
| **Solution** | 1. **Preservação da API REST externa (P1):** manter *paths*, verbos, códigos HTTP e campos JSON existentes de `/api/readers/**`, `/api/public/**` e `/api/admin/users/**`. `GET /api/readers/top5`, `GET /api/readers/top5ByGenre` e `GET /api/readers/{year}/{seq}/lendings` são servidos a partir de uma **cópia local de leitura** (`reader_lendings`, CQRS) alimentada pelos eventos de `lms-lendings`, sem chamadas HTTP síncronas.<br/>2. **Isolamento das Sagas:** expor RF2 num endpoint dedicado (`POST /api/readers/{year}/{seq}/closure-requests` → `202 Accepted` + `Location`), sem alterar contratos síncronos existentes.<br/>3. **Evolução *Non-Breaking* e *Tolerant Reader*:** apenas adições opcionais de campos em `eventVersion = 1`; remoções ou mudanças de tipo exigem nova versão com coexistência. Todos os consumidores usam Jackson com `FAIL_ON_UNKNOWN_PROPERTIES = false`.<br/>4. **Compatibilidade dos eventos de catálogo (transitado da Iteração 1):** os eventos `BOOK_CREATED` e `BOOK_UPDATED` publicados pela Outbox do `lms-books` *command* mantêm um superconjunto compatível do `BookViewAMQP` fornecido (`isbn`, `title`, `description`, `genre`, `authorIds`, `version`), eliminam o `BOOK_DELETED` incorreto (remoção de foto passa a `BOOK_UPDATED`) e acrescentam `Author*` e `BookCopy*` no envelope canónico. O consumidor `lms-books-query` declara apenas os campos de que precisa (*Tolerant Reader*) no contrato Pact [`CatalogEventContract`](../../../../services/lms-books/src/test/java/CDC/consumer/CatalogEventContract.java), permitindo evoluir campos não lidos sem quebrar o consumidor.<br/>5. **Contratos CDC (Pact Broker):** cada consumidor define testes Pact Message/HTTP, publica no Pact Broker com o commit SHA e cada produtor verifica os pacts no seu pipeline independente (`can-i-deploy`, `ISSUE-12`/`ISSUE-13`). |
| **Motivation** | Garante evolução independente com verificação rápida em CI (segundos por serviço) sem sacrificar os contratos dos clientes existentes do P1 nem criar dependência temporal entre serviços de leitura. |
| **Alternatives** | A5.1–A5.3 (tabela acima). Para as 3 consultas de leitores dependentes de empréstimos, rejeitaram-se manter no monólito (BD divergente) e chamar `lms-lendings` por HTTP (acoplamento de disponibilidade). |
| **Pending issues** | • **Contratos entre serviços distintos (`ISSUE-12`):** o contrato inicial de `lms-books` cobria só `command` → `query`; os 15 *pacts* (60 interações, incluindo o contrato REST de `TM-06`) e as falhas *breaking* foram concluídos e verificados na `#41` (ver secção 3.5 e [cdc-contracts](../../../ODSOFT/pipelines/cdc-contracts.md)).<br/>• **Cópia local `reader_lendings`:** consistência eventual (pequeno atraso); `lms-lendings` já publica `LendingCreated` (com `genre` e `startDate`) e `LendingRenewed`, mas os empréstimos de demonstração que ficaram no monólito H2 (só em desenvolvimento local) não existem na cópia.<br/>• **Custos de coexistência:** manter dois campos/versões durante janelas *expand-and-contract* aumenta temporariamente o código de mapeamento. |

---

#### Decisão `TM-06` — Criação e Alteração da Conta de Acesso do Leitor (`ASR-COMPAT`, `ASR-AVAIL`)

No P1, `POST /api/readers` cria o leitor e o utilizador com que ele entra, e `PATCH /api/readers` muda também *username*, password e nome. Com as bases de dados separadas, esses dados passam a pertencer a `lms-authnusers`.

| Alternativa | Prós | Contras | Decisão |
|---|---|---|---|
| **A6.1 — Evento assíncrono com a password (ou o seu *hash*)** | O registo funciona com `lms-authnusers` em baixo. | A credencial fica guardada na Outbox, no broker e na DLQ. O cliente recebe `201` sem saber se consegue entrar, e um *username* já existente só se descobre depois. | Rejeitada |
| **A6.2 — O cliente ou o Gateway chama os dois serviços** | `lms-readers` não conhece `lms-authnusers`. | Muda o contrato do P1 ou põe lógica de negócio no Gateway. Uma falha a meio fica por resolver. | Rejeitada |
| **A6.3 — `lms-readers` chama `lms-authnusers` por HTTP, só nestas duas operações** | Mantém o contrato do P1: resposta imediata, `409` para *username* repetido, `400` para password fraca. A password só passa em memória. | Acoplamento temporal: sem `lms-authnusers` não há registos novos (`503` com `Retry-After`). | **SELECIONADA** |

**Technical Memo `TM-06`**

| Campo | Conteúdo |
|---|---|
| **Issue** | `POST /api/readers` e `PATCH /api/readers` do P1 alteram dados do leitor (`lms-readers`) e credenciais de acesso (`lms-authnusers`), que agora vivem em serviços e BDs separados. |
| **Problem** | Como manter o contrato síncrono do P1 para registo e alteração de conta do leitor sem expor passwords em eventos/Outbox nem violar Database-per-Service? |
| **Summary of solution** | Chamada HTTP síncrona seletiva (`AuthnUsersAccountClient`) de `lms-readers` para `lms-authnusers` exclusivamente no registo e na alteração de conta, mantendo todas as leituras e restantes fluxos desacoplados. |
| **Factors** | • Preservar contrato REST do P1: `201` com conta pronta a autenticar, `409` para *username* duplicado, `400` para password fraca (`QA-COMPAT-01`).<br/>• Nunca persistir passwords em claro em `outbox_events`, filas AMQP ou DLQs.<br/>• O Traefik não pode conter lógica de orquestração (`QA-API-03`).<br/>• As ligações à BD não podem ficar retidas durante chamadas HTTP. |
| **Solution** | 1. **Ordem no registo (`POST /api/readers`):** validar tudo localmente → chamar `POST /api/public/register` em `lms-authnusers` (*timeout* 1 s ligação / 3 s resposta, fora de transação BD) → gravar `ReaderDetails` e evento `ReaderRegistered` na Outbox numa transação local curta.<br/>2. **Recuperação de falha a meio:** se a conta for criada e a gravação local falhar, a repetição do pedido pelo cliente recebe `409` de `lms-authnusers`; `lms-readers` valida que a password abre essa conta e que esta tem papel `READER`, concluindo o registo (com outra password devolve `409`).<br/>3. **Alteração de conta (`PATCH /api/readers`):** encaminha alterações de *username*/password/nome para `PATCH /api/users/me` em `lms-authnusers` com o JWT do próprio utilizador (mudar *username* requer novo login, como no P1).<br/>4. **Porque não é uma Saga:** existe apenas um participante remoto e o passo remoto é idempotente/repetível, não havendo compensação distribuída necessária. |
| **Motivation** | O registo é raro e já dependia do módulo de utilizadores no P1. Esta solução protege credenciais, preserva integralmente o contrato P1 e mantém as leituras e notificações 100% livres de acoplamento síncrono. |
| **Alternatives** | A6.1–A6.2 (tabela acima). |
| **Pending issues** | • **Acoplamento temporal no registo:** se `lms-authnusers` estiver em baixo, `POST /api/readers` e alterações de credenciais devolvem `503 Service Unavailable` com `Retry-After` (as consultas de leitores e notificações continuam operacionais). |

### 3.5 Passos 5, 6 e 7 — Instanciação, Vistas e Plano de Verificação Experimental (C1)
- **Passos 5 e 6 (Instanciação e Vistas):** os padrões, tabelas, interfaces de eventos e diagramas de componentes encontram-se detalhados nas **Secções 4 e 5** e em [domain-events-catalog.md](../domain-events-catalog.md).
- **Passo 7 (Análise do estado atual e rastreabilidade para verificação futura):** cada decisão desta iteração tem verificação planeada e evidência representativa atribuída (cumprindo `C1` — *uma justificação sem evidência de implementação/avaliação é insuficiente*):

| Decisão / Padrão | Concretização em Código | Evidência de Verificação | Estado |
|---|---|---|---|
| `Database-per-Service` + Notificações P1 + `ApiNinjas` fallback (`TM-04`) | `ISSUE-08` (`#37`: `lms-readers` + `lms-authnusers`) | Testes de integração isolados por serviço; envio de notificações P1 via RabbitMQ sem acesso à BD de `lms-authnusers` nem `lms-lendings` | Implementado (`#37`); 160 testes em `lms-readers` (`128` unit./CDC + `32` IT) e 90 em `lms-authnusers` (`88` unit./CDC + `2` IT) + ensaio Docker; ligação real a `lms-lendings` (`#39`) validada com os eventos de empréstimo e as Sagas RF2/RF3 |
| `Transactional Outbox` + `processed_events` + *readiness* (`TM-04`) | `ISSUE-08` (`#37`), `ISSUE-07` (`#36` RF1), `ISSUE-09` (`#38` RF2) e `ISSUE-10`/`11` (`#39`/`#40`) | Testes de entrega duplicada, falha controlada de RabbitMQ + recuperação via relay (`EXP-AVAIL-01..03`, `#56`) e timeout/compensação das Sagas | Implementado nos 4 serviços; RF1 (`#36`), RF2 (`#38`) e RF3 (`#40`) ensaiadas ponta-a-ponta com RabbitMQ real; campanha oficial `#56` (`v1.0-frozen`, 30 execuções) concluída e revista (secção 3.6) |
| `Domain Events` + `Tolerant Reader` + `ASR-COMPAT` + contas (`TM-05`, `TM-06`) | `ISSUE-08` (`#37`: `reader_lendings` CQRS, `AuthnUsersAccountClient`) e `ISSUE-12` (`#41` CDC / Pact) | Contratos Pact no Broker + verificação do fornecedor em CI + **cenários de falha *breaking* bloqueados** na CI e no `can-i-deploy` (`EXP-COMPAT-01`) | `TM-05`/`TM-06` implementados e testados (`#37`); **15 *pacts* e 60 interações** (51 eventos + 9 REST) verificados nos 4 serviços na CI Jenkins e falhas *breaking* bloqueadas ([cdc-contracts](../../../ODSOFT/pipelines/cdc-contracts.md), `#41`); `can-i-deploy` ativo antes de cada *deploy* nos pipelines da `#44` ([promotion](../../../ODSOFT/pipelines/promotion.md)) |

### 3.6 O que as medições da `#56` disseram destas decisões

Resultados do Rafael, com 2 repetições por falha: preliminares (`2026-12-28`) e **oficiais** (`2027-01-01`, `v1.0-frozen`, com os quatro serviços). Interpretação em [availability-experiments](../../evaluation/availability-experiments.md):

| Cenário | Oficial | Conclusão |
|---|---|---|
| `QA-AVAIL-01` | No máximo 1 pedido falhado por execução (0,24 %); réplica reposta em 29,8–36,0 s | Erros cumpridos nas leituras e no total; nas escritas, que não se repetem, um pedido pode falhar. O tempo falha por pouco, por causa do limite de 1 CPU, que se mantém |
| `QA-AVAIL-02` | 0 falhas e 0 eventos perdidos; 3,7 · 11,0 s. Com o `lms-lendings` em baixo, a RF2 e a RF3 terminam coerentes | Confirmado |
| `QA-AVAIL-03` | 0 empréstimos falhados; SMS e *webhook* até 43 s tarde | Falta isolar os canais no tempo |
| `QA-AVAIL-04` | MongoDB contido e sem perdas; queda de 1 dos 2 Traefik: 1 pedido falhado | Confirmado. Ficam os `404` durante a reconstrução |

O que a campanha preliminar mudou nas decisões:

| Cenário | Resultado preliminar | Consequência para o `TM-04` |
|---|---|---|
| `QA-AVAIL-01` (1 réplica em baixo) | Falhou com a configuração inicial do *gateway* (7,0 % · 8,8 % de erros); 0 % depois de a corrigir | A redundância não chega: o *gateway* precisa de um *timeout* de ligação curto e de repetir as leituras |
| `QA-AVAIL-02` (RabbitMQ em baixo cerca de 55 s) | 0 eventos perdidos, 0 escritas falhadas, reconciliação em 0,7 s · 2,0 s | Confirma a Outbox. Mostrou também que um lote por intervalo é lento: corrigido no *relay* (secção 4.2) |
| `QA-AVAIL-03` (canal de notificação), medido a `2026-12-30` | 0 de 460 pedidos de empréstimo falhados por execução, sem perda de latência; SMS e *webhook* entregues todos. Com o servidor de email sem responder, chegam até 52 s tarde | A Outbox isola os empréstimos. O `CompositeNotificationSender` isola as exceções, mas não o tempo: os canais precisam de filas próprias ([proposta](../../evaluation/availability-experiments.md#5-transita)) |
| `QA-AVAIL-04` (MongoDB ou Traefik) | Falha do MongoDB contida e sem perda de dados; o Traefik único pára tudo 8,5–8,8 s | Os ambientes da `#43` têm 2 réplicas do *gateway*, e a queda de uma já não pára o sistema (ver abaixo) |

**Queda de uma das 2 réplicas do *gateway*** (Daniel, `2026-12-29`, Staging da `#43`, 2 repetições, mata-se uma das 2 réplicas com 20 pedidos/s e uma ligação nova por pedido, 900 pedidos por medição; preliminar, [dados](../../../ODSOFT/provisioning/evidence/gateway-replica-kill.txt)):

| Origem dos pedidos | Falhas (r1 · r2) | Duração das falhas |
|---|---|---|
| Rede interna do *stack* | 1 · 1 em 900 (0,11 %) | Só no instante da queda |
| Porta publicada `8300`, no Docker Desktop | 36 · 49 em 900 (4,0 % · 5,4 %) | Até ao fim da medição (30 s após a queda); duração real desconhecida |

As 2 réplicas voltaram a estar saudáveis em 12,4 s · 12,2 s. A redundância elimina a paragem total: de dentro da rede, as falhas ficam abaixo do limite de 1 % que o `QA-AVAIL-01` fixa para a queda de uma réplica. Pela porta publicada, este ensaio não permite concluir:

- **Duração desconhecida:** as últimas falhas são de 30,6 s · 27,4 s depois da queda, e o tráfego acabou por volta dos 30 s.
- **Parte das falhas pode vir do gerador:** quase todas são `ETIMEDOUT`, e a mais longa durou 271 ms. Por omissão, o Node desiste de um endereço ao fim de 250 ms quando o nome tem vários. Um cliente que esperasse mais podia ter sido servido.
- **Origem por separar:** pode ser o encaminhamento de entrada do Swarm ou o reencaminhamento do Docker Desktop.

A repetir no servidor Linux da `#45`, com o gerador registado em [gateway-replica-kill.txt](../../../ODSOFT/provisioning/evidence/gateway-replica-kill.txt) (`AUTO_SELECT_FAMILY=false` e pelo menos 2 minutos de tráfego depois da queda).

**Uma réplica sem a sua BD não tira eventos da fila.** A medição mostrou que a regra era precisa nos quatro serviços. O `lms-books` e o `lms-lendings` ([ensaio](add-iteracao-3-elast-messaging-saga.md#41-messaging-via-rabbitmq)) já a cumpriam; o `lms-readers` e o `lms-authnusers` cumprem-na desde `2026-12-30`. Antes, um evento que falhasse 5 vezes com o PostgreSQL em baixo (cerca de 170 s, medidos no `lms-lendings` com a mesma configuração) ia para a DLQ e tinha de ser reenviado à mão.

Um ensaio por serviço, com uma réplica, 3 eventos na fila e o PostgreSQL parado 201,2 s ([registo](../../../ODSOFT/provisioning/evidence/readers-users-db-down-and-shutdown.txt)):

| | `lms-readers` | `lms-authnusers` |
|---|---|---|
| Eventos de volta à fila e consumo parado | 36,2 s | 36,2 s |
| Eventos na DLQ | 0 | 0 |
| Eventos tratados depois de a BD voltar | 3 em 3, em 5,9 s | 3 em 3, em 5,3 s |

Os 36,2 s são sobretudo a espera de até 30 s por uma ligação no HikariCP; os 5,3–5,9 s de recuperação incluem o ciclo de verificação da BD de 5 em 5 s (`EventConsumption`). No `lms-authnusers`, a invalidação das *feature flags* fica de fora: não usa a BD, e a sua fila é temporária.

**Paragem ordenada nos quatro serviços.** O `lms-readers` e o `lms-authnusers` também passaram a aplicar o `LMS_SHUTDOWN_DRAIN_DELAY` (`5s`) do [`stack.yml`](../../../../infra/environments/stack.yml), que até aí ignoravam. No ensaio registado ([registo](../../../ODSOFT/provisioning/evidence/readers-users-db-down-and-shutdown.txt)), depois do `SIGTERM`, a *readiness* devolveu `503` ao fim de 0,20 s em ambos os serviços, `/actuator/info` continuou a responder `200` até aos 5,78 s (`lms-readers`) e 5,84 s (`lms-authnusers`), e a porta fechou aos 5,95–5,97 s — tempo suficiente para o Traefik (intervalo de 2 s) retirar a réplica de rotação. Falta medir o efeito específico deste *drain* num *rolling update* de `lms-readers`/`lms-authnusers` sob tráfego (no `lms-books`, o `service-update` oficial da `#56` teve `0/5822 · 0/5894` erros; no `lms-authnusers`, o Blue/Green oficial da `#48` teve `0/15848` erros).

---

## 4. Especificação e Análise Crítica dos 3 Padrões Obrigatórios (`ARQSOFT 1.3`)

### 4.1 Padrão 1 — Database-per-Service

- **Definição aplicada ao LMS:** cada microserviço detém exclusivamente a sua base de dados lógica e esquema, sendo proibidos *joins* SQL entre serviços ou acesso direto à BD de outro microserviço.
- **Mapeamento de propriedade de dados:**

| Microserviço | Base de Dados (PostgreSQL) | Agregados / Tabelas sob Propriedade Exclusiva | Dados Replicados Localmente (Eventual Consistency) |
|---|---|---|---|
| `lms-authnusers` | `users_1` *(partilhada por todas as réplicas de `lms-authnusers`; `application-instance2.properties` migrado de H2 para `users_1` na `#37`)* | `t_user`, roles/authorities, `t_feature_flag` (release gradual, `#52`), `outbox_events`, `processed_events` | Nenhum (é a fonte de verdade de credenciais/identidade) |
| `lms-readers` | `readers_1` *(partilhada por todas as réplicas de `lms-readers`)* | `reader_details`, `reader_interests` (por nome de género), `reader_lending_blocks` (um bloqueio por Saga RF3), `reader_lendings` (cópia de leitura), `genre_consolidation_audit` e `reader_lending_genre_audit` (RF1), `reader_closure_sagas` (RF2, `ISSUE-09`), `reader_number_sequences`, `outbox_events`, `processed_events` | `email` e `fullName` do utilizador (para notificações P1 e `ReaderView` sem *join* com `t_user`); empréstimos por leitor, com ISBN, género e datas (para `top5`, `top5ByGenre` e `{year}/{seq}/lendings`); nomes de géneros de interesse mantidos coerentes via Saga RF1 *(o `lms-books` da `#35` publica `BOOK_*`/`Author*`/`BookCopy*`/`GenreConsolidated` sem evento dedicado `GenreCreated`, pelo que a validação de existência de género fica na consolidação RF1)* |
| `lms-books` *(ref. `ISSUE-03`/`06`)* | `books_1` (+ modelo leitura políglota `books_query` em MongoDB) | Livros, autores, géneros, exemplares/cópias, consolidações RF1, *releases* Beta, `outbox_events`, `processed_events` | No lado *query* (`books_query`): `book_views`, `author_views`, `copy_views` (catálogo) e `lending_facts`, `reader_interests` (estatísticas e sugestões do P1, alimentadas por eventos de `lms-lendings` e `lms-readers`) |
| `lms-lendings` *(ref. `ISSUE-05`/`10`)* | `lendings_1` | Empréstimos, multas, políticas, perdas RF3, experiências A/B, `outbox_events`, `processed_events` | Projeção local de `readerNumber` + estado (`ACTIVE`/`PENDING_CLOSURE`/`BLOCKED`/`CLOSED`) e estado de livros/exemplares |

> **Nota técnica sobre réplicas e BD (descoberta na auditoria `ISSUE-01`):** réplicas horizontais do **mesmo** microserviço (ex.: 2 réplicas de `lms-readers` ou de `lms-authnusers` em Staging/Produção) devem partilhar a **mesma BD lógica do seu serviço** (`readers_1`, `users_1`) — não criar 2 instâncias PostgreSQL independentes atrás do mesmo DNS (como acontecia no ficheiro *starter* antigo `infra/lms-books/docker-compose-swarm.yml` com `replicas: 2`), pois isso provoca divergência de estado (*split-brain*). Os ambientes oficiais de Dev, Staging e Produção (`infra/environments/stack.yml`, `#43`) garantem uma única instância PostgreSQL por serviço.

- **Justificação e complementaridade:** viabiliza isolamento de falhas (`ASR-AVAIL`), *deployment* independente (`ODSOFT`) e seleção tecnológica autónoma (abre caminho a Polyglot Persistence em `lms-books` — `ISSUE-03`).
- **Limitações e compromissos assumidos:**
  1. Perde-se integridade referencial por *foreign keys* entre `ReaderDetails`, `User`, `Genre` e `Lending` — substituída por chaves de negócio imutáveis (`readerNumber`, `username`, `isbn`, `genreName`) e validação por Sagas/eventos.
  2. Endpoints agregadores do P1 (como `GET /api/readers/{year}/{seq}/lendings` ou `GET /api/readers/top5ByGenre`) deixam de poder fazer *join* direto em BD. `lms-readers` usa uma projeção CQRS própria (`reader_lendings`, `TM-05`).
  3. Replicação de `email`/`fullName` em `lms-readers` implica manter sincronização via evento `UserUpdated` / atualização coordenada, aceitando uma curta janela de consistência eventual.

---

### 4.2 Padrão 2 — Transactional Outbox

- **Problema resolvido:** elimina o *dual-write* observado em [`BookEventsRabbitmqPublisherImpl`](https://github.com/RafaelBrandao04/psoft-project-2026-1/blob/8bc10ea233cba915b7173599851ba8fc77b114d5/Projeto_2/services/lms-books/src/main/java/pt/psoft/g1/psoftg1/bookmanagement/infrastructure/publishers/impl/BookEventsRabbitmqPublisherImpl.java) (removido na `#35`) e garante a **Regra #7 das Sagas** (*"Outbox em todos os passos: alteração e evento na mesma transação local; o relay reenvia com limite de tentativas e escalonamento, sem retry infinito"*).
- **Esquema canónico da tabela `outbox_events` (em `lms-readers` e `lms-authnusers`):**

```sql
CREATE TABLE outbox_events (
    id              UUID PRIMARY KEY,                 -- Gerado no backend (Regra #9)
    aggregate_type  VARCHAR(64)  NOT NULL,            -- Ex.: 'Reader', 'User', 'ReaderClosureSaga'
    aggregate_id    VARCHAR(128) NOT NULL,            -- Ex.: readerNumber, username ou sagaId
    event_type      VARCHAR(100) NOT NULL,            -- Ex.: 'ReaderClosureRequested'
    event_version   INT          NOT NULL DEFAULT 1,  -- Versionamento do esquema (ASR-COMPAT)
    routing_key     VARCHAR(128) NOT NULL,            -- Topologia: domain-events-catalog.md, secção 2.1
    correlation_id  UUID,                             -- sagaId ou traceId
    payload         TEXT         NOT NULL,            -- JSON serializado do envelope DomainEvent
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING', -- PENDING | PUBLISHED | FAILED
    retry_count     INT          NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at    TIMESTAMP,
    last_error      TEXT
);

CREATE INDEX idx_outbox_pending
    ON outbox_events (status, next_attempt_at, created_at);
```

- **Ciclo de execução do *Outbox Relay*:**
  1. **Escrita atómica:** o serviço aplicacional executa a mutação de domínio (ex.: alterar estado do leitor para `PENDING_CLOSURE`) e faz `outboxRepository.save(outboxEvent)` dentro do **mesmo método `@Transactional`**. Se a BD falhar, nem a entidade nem o evento existem.
  2. **Publicação segura em multi-réplica:** um componente `OutboxRelay` (`@Scheduled(fixedDelayString = "${outbox.relay.interval-ms:500}")`) seleciona lotes de eventos `PENDING` prontos (`next_attempt_at <= NOW()`) usando bloqueio por linha (`FOR UPDATE SKIP LOCKED`) para evitar contenda entre réplicas.
  3. **Confirmação e *retry* limitado:** publica no RabbitMQ com *publisher confirms* ativados. No `lms-books`, no `lms-readers` e no `lms-authnusers`, o relay envia o lote inteiro (100) antes de esperar pelas confirmações e continua enquanto os lotes vierem cheios, até 20 por execução; no `lms-lendings`, o relay mantém lotes de 25 confirmados um a um (compromisso assumido como suficiente para o volume previsto em [add-iteracao-3-elast-messaging-saga.md](add-iteracao-3-elast-messaging-saga.md#41-messaging-via-rabbitmq), primeiro limite a rever se os empréstimos crescerem). No catálogo, com um lote por intervalo, um *snapshot* atrasava os eventos novos até 78 s ([medição](../../evaluation/availability-experiments.md#3-o-que-os-resultados-mudaram-na-arquitetura)).
     - **Sucesso:** atualiza `status = 'PUBLISHED'`, `published_at = NOW()`.
     - **Broker inacessível** (sem ligação ou sem confirmação em 5 s): a culpa não é da mensagem, por isso não conta como tentativa. O lote para, os eventos ficam `PENDING` e o relay volta a tentar após 1, 2, 4, 8 e depois sempre 10 s. O escalonamento faz-se pelas métricas `outbox_backlog_pending` e `outbox_backlog_oldest_pending_seconds` e por um erro no log a partir de 60 s.
     - **Mensagem recusada pelo broker** (NACK): incrementa `retry_count` e espera `2s, 4s, 8s, 16s`.
     - **Limite atingido (`retry_count >= maxRetries`, `5`):** marca `status = 'FAILED'`, regista `last_error` e emite métrica/alerta (`outbox_events_failed_total` via Micrometer/Actuator) para escalonamento operacional — **nunca faz retry infinito nem devolve o retry ao cliente HTTP**.
  4. **Reenvio manual de `FAILED`:** corrigida a causa, o operador devolve os eventos à fila com `UPDATE outbox_events SET status = 'PENDING', retry_count = 0, next_attempt_at = now() WHERE status = 'FAILED';`. Os consumidores idempotentes ignoram os que já tinham chegado.
  5. **Compensações (Regra #10 das Sagas):** eventos de compensação passam igualmente pela tabela `outbox_events`; se falharem, são reenviados pelo relay até sucesso ou escalonamento (nunca existe "compensação da compensação").

- **Limitações e compromissos assumidos:**
  - Garante entrega ***at-least-once*** (não *exactly-once*): se a réplica cair depois de publicar no RabbitMQ e antes de gravar `status = 'PUBLISHED'`, o evento será republicado — o que torna **obrigatório** o par com consumidores idempotentes.
  - Exige expurgo periódico: todos os dias às 03:30 são apagados os `PUBLISHED` com mais de 7 dias e os `processed_events` com mais de 30. Os `FAILED` nunca são apagados.
  - Um evento sem nenhuma fila ligada à sua *routing key* conta como publicado, porque o produtor não conhece os consumidores. Fica visível na métrica `outbox_events_unroutable_total`.
  - Com o RabbitMQ em baixo, `/actuator/health` geral devolve `503`, mas o serviço continua a aceitar escritas. Os *health checks* do orquestrador e do Gateway devem por isso usar `/actuator/health/readiness` e `/actuator/health/liveness`.

---

### 4.3 Padrão 3 — Domain Events (e Idempotência no Consumo)

- **Papel arquitetural:** desacopla os *bounded contexts* (notificações P1, replicação de projeções locais e coreografia das Sagas RF1–RF3) substituindo acoplamento JPA/HTTP por factos imutáveis ocorridos no domínio.
- **Princípios de desenho adotados:**
  1. **Imutabilidade e passado factual:** eventos representam factos já confirmados (ou comandos/intenções explícitas de Saga) e nunca são mutados após emissão.
  2. **IDs gerados no backend (Regra #9):** tanto `eventId` como `correlationId`/`sagaId` são `UUID` gerados na camada de aplicação antes da persistência — nunca dependentes de `@GeneratedValue` da BD (em `lms-authnusers`, onde `User.id` legado é `Long`, a correlação distribuída usa `sagaId` UUID + chave de negócio `username`).
  3. **Idempotência formal no consumo (Regra #8):** cada serviço consumidor mantém a tabela local `processed_events`:
     ```sql
     CREATE TABLE processed_events (
         event_id      UUID         PRIMARY KEY,
         event_type    VARCHAR(100) NOT NULL,
         consumer_name VARCHAR(100) NOT NULL,
         processed_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
     );
     ```
     - Ao receber uma mensagem, o consumidor tenta inserir `event_id` em `processed_events` **na mesma transação local** em que aplica o efeito de domínio (e grava eventuais eventos de saída em `outbox_events`).
     - **Passo de Saga recusado por regra de negócio** (ex.: leitor inexistente): a primeira transação é toda desfeita e uma segunda grava `event_id` e o evento de falha. Não podem partilhar a transação, porque a exceção já a condenou a *rollback*.
     - **Erro técnico:** até 5 tentativas com espera crescente (1 a 8 s) e depois DLQ. Uma mensagem malformada vai logo para a DLQ. **Exceção de BD inacessível** (aplicada nos quatro serviços — MongoDB no lado *query* do `lms-books` e PostgreSQL nos restantes, via `EventConsumption`/`CatalogProjectionListener`): se a BD do consumidor não responde, a culpa não é da mensagem; ela volta à fila e a réplica deixa de consumir até a BD voltar, evitando enviar eventos válidos para a DLQ e deixando uma réplica saudável tratá-los.
     - Se `event_id` já existir, o consumidor reconhece (`ACK`) a mensagem sem reexecutar efeitos colaterais (evitando enviar uma notificação duplicada ou reverter estado duas vezes).
  4. **Compatibilidade evolutiva (`ASR-COMPAT`):** todos os eventos partilham um envelope canónico versionado (`eventVersion`) e todos os consumidores ignoram propriedades desconhecidas (`@JsonIgnoreProperties(ignoreUnknown = true)` / `DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES = false`).
- **Catálogo completo e esquemas JSON:** ver documento dedicado [domain-events-catalog.md](../domain-events-catalog.md), alinhado com os 15 contratos Pact (60 interações) verificados na `ISSUE-12` ([cdc-contracts.md](../../../ODSOFT/pipelines/cdc-contracts.md)).

---

## 5. Modelos Visuais — Vistas Nível 3 (`lms-readers`, `lms-authnusers`) e Fluxo de Eventos (`ARQSOFT 1.2`)

> **Alinhado com a [ADD Iteração 1](add-iteracao-1-perf-apiled.md) (`#32`) e com as [vistas das aulas](../architectural-views.md):** diagramas em notação UML (*Business-Architectural-Implementation Views × Granularity*, Clean Architecture no N3, Manifestação `<<manifest>>` e `Publish API`/`Notify API` no *broker*). Fontes editáveis em `drawio/` (abrem no Visual Paradigm Online / draw.io).  
> **Nomes de *exchanges*, filas e eventos:** os do [catálogo, secção 2.1](../domain-events-catalog.md#21-topologia-rabbitmq-em-uso), confirmados nos 4 serviços.

### 5.1 Nível 3 — `lms-readers` (VA N3, VI N3 e Manifestação)

- **Vista Arquitetural N3 (Clean Architecture):**
  ![VA_N3_Readers.png](../Vista%20Arquitetural/VA_N3_Readers.png)
- **Vista de Implementação N3 (componentes concretos):**
  ![VI_N3_Readers.png](../Vista%20Implementação/VI_N3_Readers.png)
- **Manifestação N3 (`VA_N3` ↔ `VI_N3`):**
  ![VA_to_VI_N3_Readers.png](../Manifestação/VA_to_VI_N3_Readers.png)

| Componente (`lms-readers`) | Classes (`pt.psoft.g1.psoftg1`) |
|---|---|
| Controllers | `ReaderController`, `ReaderClosureController` (RF2), `ReaderViewMapper`, `GlobalExceptionHandler` |
| Event Consumers | `EventConsumption` (só consome com a BD acessível), `ReaderDomainEventsConsumer` (RF1, RF2, RF3, `UserUpdated`), `LendingNotificationEventConsumer` (notificações P1 + projeção `reader_lendings`), `LibrarySnapshotRequestConsumer`, `ReaderClosureTimeoutScheduler` (prazo RF2) |
| Outbox | `shared.outbox`: `OutboxWriter`, `OutboxRelay`, `IdempotentEventProcessor`, `OutboxHousekeeping` |
| Gateways & Senders | `AuthnUsersAccountClient` (`TM-06`), `ApiNinjasService`, `CompositeNotificationSender`, `EmailNotificationSender`, `SmsNotificationSender`, `WebhookNotificationSender`, `NotificationConfig` |
| Repositories | `ReaderRepository`, `ReaderLendingRepository`, `ReaderClosureSagaRepository`, `ReaderNumberAllocator`, `GenreConsolidationAuditRepository`, `ReaderLendingGenreAuditRepository`, `OutboxEventRepository`, `ProcessedEventRepository` |
| File Storage | `FileStorageService` |
| Services | `ReaderServiceImpl`, `ReaderLendingService` (`TM-05`), `ReaderClosureSagaService` (RF2), `ReaderSnapshotService` |
| Domain | `ReaderDetails`, `ReaderLending`, `ReaderClosureSaga`, `ReaderClosureSagaStatus`, `ReaderNumberSequence`, `BirthDate`, `PhoneNumber`, `ReaderNumber`, `ReaderMembershipStatus`, `GenreConsolidationAudit`, `ReaderLendingGenreAudit` |

*(Infraestrutura transversal em `configuration`: `RabbitmqConfig`, `RabbitmqProperties`, `SecurityConfig`, `ShutdownDrain`.)*

### 5.2 Nível 3 — `lms-authnusers` (VA N3, VI N3 e Manifestação)

- **Vista Arquitetural N3 (Clean Architecture):**
  ![VA_N3_Users.png](../Vista%20Arquitetural/VA_N3_Users.png)
- **Vista de Implementação N3 (componentes concretos):**
  ![VI_N3_Users.png](../Vista%20Implementação/VI_N3_Users.png)
- **Manifestação N3 (`VA_N3` ↔ `VI_N3`):**
  ![VA_to_VI_N3_Users.png](../Manifestação/VA_to_VI_N3_Users.png)

| Componente (`lms-authnusers`) | Classes (`pt.psoft.g1.psoftg1`) |
|---|---|
| Controllers | `AuthApi`, `UserAdminApi`, `OwnAccountApi` (`TM-06`), `FeatureFlagAdminApi` (`#52`), `UserViewMapper`, `GlobalExceptionHandler` |
| Event Consumers | `EventConsumption` (só consome com a BD acessível), `UserSagaEventConsumer` (RF2 desativação e compensação), `FeatureFlagInvalidationListener` (`lms.feature-flags.fanout`, `#52`) |
| Outbox | `shared.outbox`: `OutboxWriter`, `OutboxRelay`, `IdempotentEventProcessor`, `OutboxHousekeeping` |
| Repositories | `SpringDataUserRepository`, `SpringDataForbiddenNameRepository`, `SpringDataPhotoRepository`, `FeatureFlagRepository` (`#52`), `OutboxEventRepository`, `ProcessedEventRepository` |
| Services | `UserService`, `ForbiddenNameServiceImpl`, `FeatureFlagService`, `FeatureFlagInitializer` (`#52`) |
| Domain | `User`, `Reader`, `Librarian`, `Role`, `Password`, `Name`, `Photo`, `ForbiddenName`, `FeatureFlag`, `FeatureFlagEvaluation`, `RolloutBucket` (`#52`) |

*(Infraestrutura transversal em `configuration`: `RabbitmqConfig`, `RabbitmqProperties`, `SecurityConfig`, `ShutdownDrain`. As vistas `VI_N3` mostram dois desvios assumidos face à Clean Architecture estrita. Nos quatro serviços, `Services` depende diretamente de `Outbox`, porque o `OutboxWriter` escreve na mesma transação JPA. No `lms-readers`, tal como no `lms-lendings`, `Services` usa também diretamente as interfaces Spring Data de `Repositories`; no `lms-authnusers` isso só acontece com o `FeatureFlagRepository`, porque os restantes serviços usam interfaces próprias, como `UserRepository`, realizadas pelos `SpringData*Repository`.)*

### 5.3 Fluxo Global de Eventos entre Microserviços (`Publish API` / `Notify API`)

Cada microserviço publica eventos de domínio pela sua Outbox consumindo a `Publish API` do *broker* e disponibiliza a sua `Notify API` para consumo idempotente das filas duráveis:

![VA_N2_EventFlow.png](../Vista%20Arquitetural/VA_N2_EventFlow.png)

---

## 6. Checklist de Fecho da `ISSUE-04` (`#33`)

- [x] Análise concreta de propagação de falhas no monólito P1 vs. microserviços P2 (ancorada em classes reais de `Projeto_1/` e `Projeto_2/`).
- [x] Delimitação e justificação do âmbito de `lms-readers` (com Notificações P1 preservadas) e `lms-authnusers`.
- [x] Technical Memos ADD no formato das aulas (`TM-04` para `ASR-AVAIL`, `TM-05` para `ASR-COMPAT` e `TM-06` para as contas de acesso), cobrindo também os cenários transitados da Iteração 1 (disponibilidade do Traefik/MongoDB e compatibilidade dos eventos de catálogo).
- [x] Documentação e análise crítica de **Database-per-Service**, **Transactional Outbox** e **Domain Events**.
- [x] Catálogo completo de eventos e esquemas JSON em [domain-events-catalog.md](../domain-events-catalog.md).
- [x] Vistas N3 (`VA_N3`, `VI_N3`, `VA_to_VI_N3`) de `lms-readers` e `lms-authnusers`, fluxo de eventos (`VA_N2_EventFlow`) e diagramas de alternativas (`ALT_TM04_Outbox`, `ALT_TM05_CDC`) na notação UML das aulas (`drawio/` + PNG).
- [x] **`#31` (`ISSUE-02`, Gonçalo):** cenários `ASR-AVAIL` e `ASR-COMPAT` fechados com os mesmos IDs, como pressupostos justificados ([quality-scenarios.md](../quality-scenarios.md)).
- [x] Nomes de *exchanges*, filas, *routing keys* e eventos das Sagas (RF1–RF3) confirmados nos 4 serviços e num *broker* real (catálogo, secção 2.1).
- [x] `top5`, `top5ByGenre` e `{year}/{seq}/lendings` servidos por `lms-readers` a partir da cópia local (`TM-05`).
- [x] **`ISSUE-10` (Gonçalo):** `LendingCreated` publicado com `genre` e `startDate`, e o evento novo `LendingRenewed` (catálogo, secção 3.2).
- [x] **`ISSUE-03` (`#32`, Rafael):** nomes dos contentores e fronteiras do *gateway* / Strangler Fig alinhados com o C4 Nível 2 da [ADD Iteração 1](add-iteracao-1-perf-apiled.md).
