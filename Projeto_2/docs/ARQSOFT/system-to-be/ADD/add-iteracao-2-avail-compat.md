# ADD Iteração 2 — Disponibilidade (`ASR-AVAIL`), Compatibilidade (`ASR-COMPAT`) e Padrões de Dados/Eventos

> **Issue:** `ISSUE-04` ([#33](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/33)) · **Cadeira:** ARQSOFT (Projeto 2)  
> **Autor:** Daniel Silva (`1231046`)  
> **Critérios da Grelha P2:** `1.1` Alinhamento de Negócio & Migração · `1.2` ADD, Modelos Visuais & Alternativas · `1.3` Adoção de Padrões de Microserviços (**Database-per-Service**, **Transactional Outbox**, **Domain Events**)  
> **Estado:** 🟡 **Parte A concluída (~80%)** — aguardam-se apenas os pontos de sincronização assinalados com `TODO(#31)` (`ISSUE-02`), e `TODO(#34)` (`ISSUE-05`) para fecho a 100%.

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
   - **Limite conhecido:** a desativação de uma conta (RF2) impede logins novos, mas um JWT já emitido continua válido até expirar (10 h) nos serviços que só validam a assinatura. Reduzir a validade do token ou consultar uma lista de revogação são as alternativas, a decidir com a `ISSUE-09`.
   - **Evoluções arquiteturais:** adição de RabbitMQ + Transactional Outbox + consumidores idempotentes (para participar na Saga RF2 e publicar eventos `UserUpdated` / `UserAccountDisabled`), Spring Boot Actuator (`/actuator/health`, `/actuator/info`, `/actuator/metrics`) e correção da configuração multi-réplica (`application-instance2.properties` atualmente em H2 → PostgreSQL `users_1` via variáveis `SPRING_*`).

---

## 2. Drivers Arquiteturais e Cenários de Qualidade (`ASR-AVAIL` e `ASR-COMPAT`)

> **[TODO(#31) — Dependência `ISSUE-02` (Gonçalo):]** Os valores concretos de SLA, janelas de indisponibilidade, âmbito/duração de falhas controladas e política formal de compatibilidade com clientes estão abaixo como **proposta provisória** baseada em `C2`. Assim que a `ISSUE-02` fechar com o PO (ou pressupostos oficiais do grupo), substituir os valores marcados por `[PROVISÓRIO]` e referenciar os IDs finais dos cenários da `ISSUE-02`.

| ID Provisório | ASR (C2) | Fonte | Estímulo | Artefacto | Ambiente | Resposta Esperada | Medida de Resposta *(a confirmar em `#31`)* |
|---|---|---|---|---|---|---|---|
| **QA-AVAIL-01** | `ASR-AVAIL` | Falha de processo / contentor | Uma réplica de `lms-readers` ou `lms-authnusers` termina abruptamente sob tráfego ativo | Instâncias aplicacionais atrás do Traefik | Produção / Staging (≥2 réplicas) | O *load balancer* deteta a falha via *health check* e redireciona tráfego para as réplicas saudáveis; o orquestrador reinicia a réplica | `[PROVISÓRIO #31]` Taxa de erro HTTP durante a janela de falha ≤ 1%; recuperação automática da réplica em ≤ 30 s; sem perda de transações confirmadas |
| **QA-AVAIL-02** | `ASR-AVAIL` | Falha parcial de dependência / broker | RabbitMQ ou um serviço dependente (`lms-lendings` / `lms-authnusers`) fica indisponível temporariamente durante uma escrita local | Transactional Outbox + Relay + Filas duráveis | Operação normal / falha parcial controlada | As mutações locais são concluídas e os eventos ficam persistidos na tabela `outbox`; ao regressar o broker/serviço, o relay reenvia sem perda e os consumidores processam de forma idempotente | `[PROVISÓRIO #31]` 0 eventos perdidos após retoma da dependência (duração de falha controlada ≤ 60 s); reconciliação eventual em ≤ 15 s após recuperação |
| **QA-AVAIL-03** | `ASR-AVAIL` | Falha de canal externo de notificação | Um canal externo (ex.: SMTP/Email ou Webhook) falha ou excede *timeout* ao processar um evento de empréstimo | `lms-readers` (`CompositeNotificationSender` + consumidor RabbitMQ) | Operação normal | A falha fica isolada no canal afetado (os restantes canais continuam a enviar) e nunca propaga erro para `lms-lendings` nem bloqueia a criação/devolução do empréstimo | `[PROVISÓRIO #31]` 0% de impacto na latência/sucesso dos pedidos REST de `lms-lendings`; restantes canais entregam normalmente |
| **QA-COMPAT-01** | `ASR-COMPAT` | Evolução interna de microserviços / migração Strangler Fig | Endpoints de leitores e autenticação são migrados do monólito P1 para microserviços e adicionam-se fluxos distribuídos (RF1–RF3) | APIs REST externas (`/api/readers/**`, `/api/public/**`, `/api/admin/users/**`) | Evolução contínua / coabitação com clientes P1 | Os clientes existentes continuam a operar sem alterações nos contratos existentes; os fluxos assíncronos de Saga são expostos em endpoints dedicados (`202 Accepted`) ou versões explícitas | `[PROVISÓRIO #31]` 100% dos contratos REST existentes de P1 (coleção Postman/testes de regressão) preservados sem *breaking changes*, no ponto de entrada único (Gateway), incluindo os três endpoints de leitores dependentes de empréstimos via cópia local CQRS em `lms-readers` (ver `TM-05`) |
| **QA-COMPAT-02** | `ASR-COMPAT` | Alteração de esquema num produtor de eventos | Um serviço produtor altera o *payload* JSON de um evento (adição compatível vs. remoção/renomeação *breaking*) | Contratos AMQP entre `lms-books`, `lms-readers`, `lms-lendings` e `lms-authnusers` | Pipeline CI/CD (Pact Broker + `can-i-deploy`) | Alterações aditivas são ignoradas em segurança (*Tolerant Reader*); alterações *breaking* são detetadas automaticamente pela verificação CDC antes do *deploy* | 100% das alterações *breaking* em contratos publicados bloqueiam a promoção na CI (`can-i-deploy` falha) |

---

## 3. Processo ADD 3.0 — Iteração 2 (`ARQSOFT 1.2`)

Seguindo a mesma estrutura **ADD 3.0 (Passos 2 a 7)** adotada pela equipa no Projeto 1:

### 3.1 Passo 2 — Objetivo da Iteração e Drivers Selecionados
- **Objetivo:** isolar falhas de dados, de processos e de canais externos entre os microserviços de leitores, autenticação, catálogo e empréstimos, garantindo publicação fiável de eventos e evolução independente de contratos REST e assíncronos sem quebrar clientes existentes do P1.
- **Drivers selecionados:** `ASR-AVAIL` (`QA-AVAIL-01`, `QA-AVAIL-02`, `QA-AVAIL-03`), `ASR-COMPAT` (`QA-COMPAT-01`, `QA-COMPAT-02`), capacidade P1 **Notificações Multicanal a Leitores**, requisito distribuído **RF2** e restrições das **10 Regras Obrigatórias das Sagas** (foco nas regras #2, #5, #7, #8, #9 e #10).

### 3.2 Passo 3 — Elementos do Sistema a Refinar
- **Elementos alvo:** fronteira de dados e mensageria de **`lms-readers`** (novo) e **`lms-authnusers`** (evoluído), contratos REST externos `/api/readers/**`, `/api/public/**` e `/api/admin/users/**`, e contratos de **Domain Events** trocados com `lms-books` e `lms-lendings` via RabbitMQ.

### 3.3 Passo 4 — Táticas Arquiteturais (SEI) e Conceitos de Desenho

| Driver | Categoria SEI | Tática Aplicada | Concretização no Desenho |
|---|---|---|---|
| `ASR-AVAIL` | *Detect Faults* | **Ping/Echo & Health Monitoring** | Spring Boot Actuator (`/actuator/health` liveness/readiness) verificado por Traefik e Docker Swarm. |
| `ASR-AVAIL` | *Recover from Faults* | **Active Redundancy** | ≥2 réplicas *stateless* por serviço atrás do Traefik + validação JWT *stateless* por chave pública RSA. |
| `ASR-AVAIL` | *Recover from Faults* | **Retry (Bounded) & Escalation** | `OutboxRelay` com *backoff* exponencial, `maxRetries = 5` e marcação `FAILED` + métrica (sem *retry* infinito). |
| `ASR-AVAIL` | *Prevent / Contain Faults* | **Isolation & Graceful Degradation** | `Database-per-Service`, comunicação assíncrona via filas duráveis/DLQ, isolamento por canal em `CompositeNotificationSender` e *fallback* em `ApiNinjasService`. |
| `ASR-COMPAT` | *Reduce Coupling / Defer Binding* | **Encapsulate & Use an Intermediary** | API Gateway / Strangler Fig preserva rotas P1; política *Expand-and-Contract* + novos endpoints `202 Accepted` para Sagas. |
| `ASR-COMPAT` | *Restrict Dependencies* | **Tolerant Reader & Consumer-Driven Contracts** | `FAIL_ON_UNKNOWN_PROPERTIES = false`, `eventVersion` no envelope e verificação automatizada via Pact Broker (`can-i-deploy`). |

### 3.4 Alternativas de Desenho e Technical Memos (`TM-04` e `TM-05`)

#### Decisão `TM-04` — Disponibilidade, Isolamento de Dados e Publicação Fiável de Eventos (`ASR-AVAIL`)

##### A. Comparação de Alternativas de Desenho

| Dimensão | Alternativa | Prós | Contras e Riscos | Custo | Decisão |
|---|---|---|---|---|---|
| **Comunicação e Consistência entre Serviços** | **A4.1 — Chamadas HTTP Síncronas + Transações Distribuídas (2PC/XA)** | • Consistência forte imediata.<br/>• Modelo mental semelhante ao monólito. | • **Viola `ASR-AVAIL`:** acoplamento temporal forte — se 1 serviço cair, toda a operação falha.<br/>• 2PC impõe bloqueios distribuídos, péssima escalabilidade e não é suportado de forma prática entre PostgreSQL, RabbitMQ e serviços heterogéneos. | Muito Alto | **Rejeitada** |
| **Publicação de Eventos** | **A4.2 — *Dual-Write* Direto (BD + `RabbitTemplate.convertAndSend`, como no `lms-books` atual)** | • Implementação trivial.<br/>• Sem tabela auxiliar nem *polling*. | • **Viola `ASR-AVAIL` (QA-AVAIL-02):** não existe atomicidade entre *commit* na BD e envio ao RabbitMQ — queda da rede/broker ou *crash* da JVM entre os dois passos causa perda silenciosa de eventos ou eventos fantasma.<br/>• *Catch* silencioso mascara inconsistências. | Baixo | **Rejeitada** |
| **Implementação do Outbox** | **A4.3 — Transactional Outbox com *Log Tailing* / CDC (Debezium + Kafka Connect)** | • Latência muito baixa (milissegundos) e zero *polling* SQL na BD.<br/>• Desacopla completamente o relay da aplicação. | • **Custo operacional desproporcional** para a infraestrutura disponível (exige WAL logical decoding + Debezium + Kafka/Connect extra), agravando `ASR-ELAST` (uso parcimonioso de hardware). | Muito Alto | **Rejeitada** |
| **Solução Integrada** | **A4.4 — Database-per-Service + Mensageria Assíncrona (RabbitMQ durável) + Transactional Outbox (*Polling Relay* com *retry* limitado) + Consumidores Idempotentes** | • **Cumpre `ASR-AVAIL` e regras 6–10 das Sagas.**<br/>• Atomicidade garantida numa única transação ACID local (domínio + `outbox_events`).<br/>• Isolamento total de falhas entre serviços e proteção contra quedas temporárias do broker.<br/>• Infraestrutura leve (reutiliza PostgreSQL e RabbitMQ já existentes). | • Introduz consistência eventual e ligeira latência de propagação (intervalo do *polling*, ex.: `500 ms`–`1 s`).<br/>• Entrega *at-least-once* obriga a idempotência explícita em todos os consumidores.<br/>• Requer gestão de crescimento/limpeza da tabela `outbox` e monitorização de registos `FAILED`. | Médio | **SELECIONADA** |

##### B. Technical Memo `TM-04`

| Campo | Especificação Técnica e Racional |
|---|---|
| **ID / Problema** | **TM-04:** Como isolar falhas entre `lms-readers`, `lms-authnusers`, `lms-books` e `lms-lendings` e garantir que nenhuma mudança de domínio (notificações P1 ou passos de Saga) se perde em caso de queda de réplica ou indisponibilidade temporária do RabbitMQ? |
| **Drivers** | `ASR-AVAIL` (`QA-AVAIL-01`, `QA-AVAIL-02`, `QA-AVAIL-03`), `ASR-ELAST` (hardware parcimonioso), Regras Obrigatórias das Sagas #6, #7, #8, #9, #10. |
| **Solução Selecionada (`A4.4`)** | 1. **Database-per-Service:** `lms-readers` com PostgreSQL dedicado (`readers_1`) e replicação local de `email`/`fullName`; `lms-authnusers` com PostgreSQL dedicado (`users_1`), corrigindo `application-instance2.properties` para suportar ≥2 réplicas.<br/>2. **JWT *Stateless*:** manter validação RSA com chave pública local em todos os serviços para que quedas de `lms-authnusers` não derrubem pedidos já autenticados.<br/>3. **Transactional Outbox:** gravar entidade de domínio + registo `outbox_events` na mesma transação `@Transactional`; um *relay* agendado (`@Scheduled` com `SELECT ... FOR UPDATE SKIP LOCKED` para segurança em múltiplas réplicas!) publica no RabbitMQ com *publisher confirms*, limite de tentativas por mensagem recusada (`maxRetries = 5` com *backoff*) e marcação `FAILED` para escalonamento. Broker inacessível não gasta tentativas: os eventos esperam em `PENDING` (Secção 4.2).<br/>4. **Consumidores Idempotentes + Filas Duráveis + DLQ:** substituir `AnonymousQueue` por filas duráveis nomeadas por serviço e registar `eventId` na tabela `processed_events` dentro da mesma transação de consumo. |
| **Racional e Motivação** | O uso de `FOR UPDATE SKIP LOCKED` no *polling* da tabela `outbox_events` é essencial porque o sistema corre com **≥2 réplicas concorrentes** (requisito de ARQSOFT e ODSOFT): sem bloqueio otimista/pessimista por linha, duas réplicas do mesmo serviço publicariam constantemente o mesmo evento em duplicado. |
| **Compromissos e Limites** | • *Latência de propagação:* atraso de até `500 ms–1 s` entre o *commit* e a publicação (aceitável para notificações e Sagas `202 Accepted`, mas inadequado para leituras que exijam consistência imediata).<br/>• *Carga adicional na BD:* o *polling* periódico gera queries leves na BD local; mitiga-se com índice sobre `status, next_attempt_at, created_at` e expurgo diário das linhas `PUBLISHED` com mais de 7 dias.<br/>• *Ordem estrita não garantida entre agregados diferentes:* em caso de reenvio, eventos podem chegar fora de ordem — consumidores devem validar versão/estado da máquina de estados do agregado (ex.: `lms-readers` ignora um `UserUpdated` com `occurredAt` anterior ao último aplicado). |

---

#### Decisão `TM-05` — Compatibilidade de Consumidores, Evolução Independente e Verificação de Contratos (`ASR-COMPAT`)

##### A. Comparação de Alternativas de Desenho

| Dimensão | Alternativa | Prós | Contras e Riscos | Custo | Decisão |
|---|---|---|---|---|---|
| **Evolução de APIs REST** | **A5.1 — Reescrita *Breaking* dos Endpoints REST de P1 (ex.: alterar `POST /api/readers` para `202` ou alterar estrutura de `ReaderView`)** | • Permite uniformizar todas as respostas sem manter legado. | • **Viola `ASR-COMPAT` (`QA-COMPAT-01`):** quebra clientes existentes do P1 (coleções Postman, clientes HTTP) sem necessidade extrema. | Baixo | **Rejeitada** |
| **Validação de Contratos Entre Serviços** | **A5.2 — Apenas Testes End-to-End (E2E) com Todos os Serviços Ativos** | • Testa o fluxo completo com infraestrutura real. | • **Lentos, frágeis e acoplados:** obrigam a levantar os 4 microserviços + BDs + broker em cada build, inviabilizando CI independente (`ODSOFT NFR 4`) e não cumprindo `ARQSOFT 2.3` / `ODSOFT 1.4`. | Alto | **Rejeitada** |
| **Validação de Contratos Entre Serviços** | **A5.3 — Schema Registry Centralizado (Avro/Protobuf) sem Testes Orientados pelo Consumidor** | • Valida estrutura sintática das mensagens em *runtime*. | • Não verifica as expectativas reais de cada consumidor individual nem garante compatibilidade semântica de negócio por consumidor; adiciona mais um componente de infraestrutura. | Alto | **Rejeitada** |
| **Solução Integrada** | **A5.4 — Política REST *Non-Breaking* (Expand-and-Contract + Novos Endpoints `202 Accepted` para Sagas) + Domain Events Versionados (*Tolerant Reader*) + CDC com Pact Broker** | • **Cumpre `ASR-COMPAT`, `ARQSOFT 2.3` e `ODSOFT 1.4` (60% de C1).**<br/>• Preserva os contratos REST P1 atrás do API Gateway/Traefik, incluindo os três endpoints de leitores que dependem de empréstimos (cópia local em `lms-readers`).<br/>• Permite verificar produtores e consumidores de forma independente na CI sem levantar o sistema inteiro.<br/>• Aproveita e corrige o setup Pact já presente em `lms-books`. | • Exige disciplina de equipa na publicação de pacts ligados ao Git SHA e execução do `can-i-deploy`.<br/>• CDC valida formato/contrato das mensagens, mas **não substitui** testes funcionais de lógica de domínio nem testes de integração do fluxo completo da Saga. | Médio | **SELECIONADA** |

##### B. Technical Memo `TM-05`

| Campo | Especificação Técnica e Racional |
|---|---|
| **ID / Problema** | **TM-05:** Como permitir que `lms-books`, `lms-readers`, `lms-lendings` e `lms-authnusers` evoluam e façam *deploy* de forma independente sem quebrar clientes REST existentes do P1 nem consumidores assíncronos de eventos? |
| **Drivers** | `ASR-COMPAT` (`QA-COMPAT-01`, `QA-COMPAT-02`), `ARQSOFT 2.3`, `ODSOFT 1.4`, Regra #2 das Sagas (`202 Accepted`). |
| **Solução Selecionada (`A5.4`)** | 1. **Preservação da API REST externa (P1):** manter inalterados os *paths*, verbos, códigos HTTP e campos JSON existentes de `/api/readers/**`, `/api/public/**` e `/api/admin/users/**`. `GET /api/readers/top5`, `GET /api/readers/top5ByGenre` e `GET /api/readers/{year}/{seq}/lendings` precisam de dados de empréstimos: `lms-readers` responde a partir de uma **cópia local de leitura** (`reader_lendings`, CQRS), alimentada pelos eventos de `lms-lendings`, sem o chamar. Alternativas rejeitadas: **manter no P1** (tem outra BD e não veria os empréstimos novos) e **chamar `lms-lendings` por HTTP** (as leituras falhariam com ele em baixo).<br/>2. **Isolamento dos novos fluxos assíncronos (Sagas):** expor RF2 num endpoint dedicado (ex.: `POST /api/readers/{year}/{seq}/closure-requests` devolvendo `202 Accepted` + `Location: /api/readers/closure-requests/{sagaId}`), evitando alterar o contrato síncrono de endpoints existentes.<br/>3. **Política de evolução *Non-Breaking* (Expand-and-Contract):** apenas adições opcionais de campos em respostas REST e *payloads* de eventos; remoções ou alterações de tipo exigem nova `eventVersion` (ou novo *path* `/api/v2/...`) com período de coexistência.<br/>4. **Padrão *Tolerant Reader*:** configurar Jackson em todos os serviços com `FAIL_ON_UNKNOWN_PROPERTIES = false` (corrigindo o risco presente em `BookRabbitmqController.java`).<br/>5. **Contratos CDC (Pact):** cada consumidor define testes Pact Message (eventos AMQP) e/ou HTTP, publica no **Pact Broker** com versão associada ao commit Git, e cada produtor verifica os pacts na sua pipeline independente usando `can-i-deploy` como *gate* de promoção (`ISSUE-12` / `ISSUE-13`). |
| **Racional e Motivação** | Responde diretamente à cláusula do enunciado de ARQSOFT (*"The software clients should not be affected by the changes (if any) in the API, except in extreme cases"*) e permite que a equipa valide compatibilidade inter-serviço em segundos dentro de cada pipeline Maven/Jenkins independente. |
| **Compromissos e Limites** | • *Falsa sensação de segurança se contratos forem pobres:* auto-contratos (`lms-books ↔ lms-books`, como nos ficheiros iniciais fornecidos) não provam interoperabilidade real — na `ISSUE-12` todos os contratos críticos têm de ligar **dois serviços distintos**.<br/>• *Custos de coexistência:* manter duas versões de um evento ou campo durante uma janela *expand-and-contract* aumenta temporariamente o código de mapeamento.<br/>• *Cópia local de empréstimos:* as três consultas podem mostrar dados com um pequeno atraso. Só conhecem empréstimos publicados em eventos, por isso `lms-lendings` tem de publicar `LendingCreated` também para os dados iniciais. |

#### Decisão `TM-06` — Criação e Alteração da Conta de Acesso do Leitor (`ASR-COMPAT` / `ASR-AVAIL`)

No P1, `POST /api/readers` cria o leitor e o utilizador com que ele entra, e `PATCH /api/readers` muda também *username*, password e nome. Com as bases de dados separadas, esses dados passam a pertencer a `lms-authnusers`.

| Alternativa | Prós | Contras | Decisão |
|---|---|---|---|
| **A6.1 — Evento assíncrono com a password (ou o seu *hash*)** | O registo funciona com `lms-authnusers` em baixo. | A credencial fica guardada na Outbox, no broker e na DLQ. O cliente recebe `201` sem saber se consegue entrar, e um *username* já existente só se descobre depois. | Rejeitada |
| **A6.2 — O cliente ou o Gateway chama os dois serviços** | `lms-readers` não conhece `lms-authnusers`. | Muda o contrato do P1 ou põe lógica de negócio no Gateway. Uma falha a meio fica por resolver. | Rejeitada |
| **A6.3 — `lms-readers` chama `lms-authnusers` por HTTP, só nestas duas operações** | Mantém o contrato do P1: resposta imediata, `409` para *username* repetido, `400` para password fraca. A password só passa em memória. | Acoplamento temporal: sem `lms-authnusers` não há registos novos (`503` com `Retry-After`). | **SELECIONADA** |

- **Ordem das operações:** validar tudo localmente → criar a conta → gravar o leitor e o evento `ReaderRegistered` numa transação local curta. Nenhuma ligação à BD fica aberta durante a chamada HTTP (*timeout* de 1 s a ligar e 3 s a responder).
- **Falha a meio:** se a conta for criada e o leitor não, o cliente repete o pedido. `lms-readers` recebe `409`, confirma que a password abre essa conta e que ela é de um leitor, e conclui o registo. Com outra password, devolve `409`.
- **Alteração:** `PATCH /api/users/me` em `lms-authnusers`, com o JWT do próprio utilizador. Depois de mudar o *username*, é preciso novo login, como no P1.
- **Compromisso:** o registo é raro e já dependia do módulo de utilizadores no P1. As leituras e os restantes pedidos continuam a não chamar outros serviços.
- **Porque não é uma Saga:** só há um participante remoto e o passo remoto é repetível, por isso não há nada a compensar.

### 3.5 Passos 5, 6 e 7 — Instanciação, Vistas e Plano de Verificação Experimental (C1)
- **Passos 5 e 6 (Instanciação e Vistas):** os padrões, tabelas, interfaces de eventos e diagramas de componentes encontram-se detalhados nas **Secções 4 e 5** e em [domain-events-catalog.md](../domain-events-catalog.md).
- **Passo 7 (Análise do estado atual e rastreabilidade para verificação futura):** cada decisão desta iteração tem verificação planeada e evidência representativa atribuída (cumprindo `C1` — *uma justificação sem evidência de implementação/avaliação é insuficiente*):

| Decisão / Padrão | Concretização em Código | Evidência de Verificação Planeada |
|---|---|---|
| `Database-per-Service` + Notificações P1 + `ApiNinjas` fallback | `ISSUE-08` (`#37`: `lms-readers` + `lms-authnusers`) | Testes de integração isolados por serviço; demonstração de envio de notificações P1 via RabbitMQ sem acesso à BD de `lms-authnusers` nem `lms-lendings`. |
| `Transactional Outbox` + `processed_events` (idempotência) | `ISSUE-08` (`#37`) e `ISSUE-09` (`#38` — Saga RF2) | Testes automatizados de entrega duplicada (idempotência), falha controlada de RabbitMQ + recuperação via relay (`ISSUE-27` `#56`) e timeout/compensação da Saga RF2. |
| `Domain Events` + `Tolerant Reader` + `ASR-COMPAT` | `ISSUE-12` (`#41` — CDC / Pact) | Contratos Pact publicados no Broker + verificação do fornecedor em CI + **cenário de falha *breaking* detetado e bloqueado** por `can-i-deploy`. |

---

## 4. Especificação e Análise Crítica dos 3 Padrões Obrigatórios (`ARQSOFT 1.3`)

### 4.1 Padrão 1 — Database-per-Service

- **Definição aplicada ao LMS:** cada microserviço detém exclusivamente a sua base de dados lógica e esquema, sendo proibidos *joins* SQL entre serviços ou acesso direto à BD de outro microserviço.
- **Mapeamento de propriedade de dados:**

| Microserviço | Base de Dados (PostgreSQL) | Agregados / Tabelas sob Propriedade Exclusiva | Dados Replicados Localmente (Eventual Consistency) |
|---|---|---|---|
| `lms-authnusers` | `users_1` *(partilhada por todas as réplicas de `lms-authnusers`; corrigir `application-instance2.properties` de H2 para `users_1`)* | `t_user`, roles/authorities, `outbox_events`, `processed_events` | Nenhum (é a fonte de verdade de credenciais/identidade) |
| `lms-readers` | `readers_1` *(partilhada por todas as réplicas de `lms-readers`)* | `reader_details`, `reader_interests` (por nome de género), `reader_lending_blocks` (um bloqueio por Saga RF3), `reader_lendings` (cópia de leitura), `genre_consolidation_audit` e `reader_lending_genre_audit` (RF1), `reader_number_sequences`, `outbox_events`, `processed_events`; `reader_closure_sagas` *(planeada, `ISSUE-09`)* | `email` e `fullName` do utilizador (para notificações P1 e `ReaderView` sem *join* com `t_user`); empréstimos por leitor, com ISBN, género e datas (para `top5`, `top5ByGenre` e `{year}/{seq}/lendings`); lista de géneros válidos sincronizada via eventos de `lms-books` *(por implementar, depende da `ISSUE-06` `#35`: hoje os interesses não são validados contra o catálogo)* |
| `lms-books` *(ref. `ISSUE-03`/`06`)* | `books_1` (+ modelo leitura políglota) | Livros, autores, géneros, exemplares/cópias, `outbox_events`, `processed_events` | *(Definido em `ISSUE-03`)* |
| `lms-lendings` *(ref. `ISSUE-05`/`10`)* | `lendings_1` | Empréstimos, multas, políticas, `outbox_events`, `processed_events` | Projeção local de `readerNumber` + estado (`ACTIVE`/`PENDING_CLOSURE`/`BLOCKED`/`CLOSED`) e estado de exemplares |

> **Nota técnica sobre réplicas e BD (descoberta na auditoria `ISSUE-01`):** réplicas horizontais do **mesmo** microserviço (ex.: 2 réplicas de `lms-readers` ou de `lms-authnusers` em Staging/Produção) devem partilhar a **mesma BD lógica do seu serviço** (`readers_1`, `users_1`) — não criar 2 instâncias PostgreSQL independentes atrás do mesmo DNS (`replicas: 2` no `docker-compose-swarm.yml` atual de `lms-books`), pois isso provoca divergência de estado (*split-brain*).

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
    routing_key     VARCHAR(128) NOT NULL,            -- Alinhado com topologia RabbitMQ [TODO(#34)]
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
  3. **Confirmação e *retry* limitado:** publica no RabbitMQ com *publisher confirms* ativados:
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
     - **Erro técnico:** até 5 tentativas com espera crescente (1 a 8 s) e depois DLQ. Uma mensagem malformada vai logo para a DLQ.
     - Se `event_id` já existir, o consumidor reconhece (`ACK`) a mensagem sem reexecutar efeitos colaterais (evitando enviar uma notificação duplicada ou reverter estado duas vezes).
  4. **Compatibilidade evolutiva (`ASR-COMPAT`):** todos os eventos partilham um envelope canónico versionado (`eventVersion`) e todos os consumidores ignoram propriedades desconhecidas (`@JsonIgnoreProperties(ignoreUnknown = true)` / `DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES = false`).
- **Catálogo completo e esquemas JSON:** ver documento dedicado [domain-events-catalog.md](../domain-events-catalog.md), alinhado diretamente com os futuros testes CDC/Pact da `ISSUE-12`.

---

## 5. Modelos Visuais — C4 Nível 3 (Componentes) e Fluxo de Eventos (`ARQSOFT 1.2`)

> **Alinhado com a [ADD Iteração 1](add-iteracao-1-perf-apiled.md) (`#32`):** nomes dos contentores (C4 Nível 2) e rotas do *gateway* / Strangler Fig nas Secções 5.2 e 5.3 dessa iteração.  
> **[TODO(#34) — Alinhamento com `ISSUE-05` (Gonçalo):]** Confirmar nomes finais de *exchanges*, *queues* e eventos das Sagas no diagrama de fluxo.

Os ficheiros PlantUML versionados estão em [`diagramas/`](../diagramas/):
- [`diagramas/c4-l3-lms-readers.puml`](../diagramas/c4-l3-lms-readers.puml)
- [`diagramas/c4-l3-lms-authnusers.puml`](../diagramas/c4-l3-lms-authnusers.puml)
- [`diagramas/event-data-flow.puml`](../diagramas/event-data-flow.puml)

### 5.1 C4 Nível 3 — Componentes de `lms-readers`

```mermaid
flowchart TB
    GW["Traefik\n(Experience API · Strangler Fig)"]
    MQ["RabbitMQ Message Broker\n(Filas duráveis + DLQ · TODO #34)"]
    EXT["Canais Externos\n(SMTP / SMS / Webhook)"]

    subgraph READERS ["Microserviço: lms-readers (Java 21 · Spring Boot 3.2.5)"]
        direction TB
        JWT["JwtResourceServerFilter\n(Validação stateless RSA pubkey)"]
        API["ReaderController\n(REST P1 compatível)"]
        SAGA["ClosureSagaController, ReaderClosureSagaService\ne SagaTimeoutScheduler\n(PLANEADO · ISSUE-09 · RF2, 202 Accepted, Regra #6)"]:::planned
        ACT["Spring Boot Actuator\n(/actuator/health, /info, /metrics)"]
        SVC["ReaderService\n(Regras de domínio + UUIDs no backend)"]
        LSVC["ReaderLendingService\n(cópia de leitura dos empréstimos:\ntop5, top5ByGenre, lendings · TM-05)"]
        ACC["AuthnUsersAccountClient\n(HTTP, timeout 1 s + 3 s · TM-06)"]
        OUT_W["OutboxWriter\n(Mesma @Transactional)"]
        OUT_R["OutboxRelay\n(@Scheduled + FOR UPDATE SKIP LOCKED\n+ retry limitado / escalonamento)"]
        HOUSE["OutboxHousekeeping\n(métricas de backlog + expurgo)"]
        CONS["RabbitMQ Event Consumers\n(Idempotentes via processed_events:\nLending*, UserUpdated, RF1 Genre, RF3 Loss)"]
        NOTIF["NotificationConfig + CompositeNotificationSender\n(P1 setup-time: Email, SMS, Webhook)"]
        DB[("PostgreSQL: readers_1\n• reader_details (c/ email & fullName)\n• reader_interests\n• reader_lending_blocks\n• reader_number_sequences\n• reader_lendings\n• genre_consolidation_audit\n• reader_lending_genre_audit\n• outbox_events\n• processed_events")]
    end

    GW -->|HTTPS / JWT| JWT --> API
    GW -.->|Health / Metrics| ACT
    API --> SVC
    API --> LSVC --> DB
    CONS -->|Lending*| LSVC
    SVC -->|RF1| LSVC
    SVC --> DB
    SVC --> OUT_W --> DB
    SVC -->|Registo e PATCH de conta| ACC -->|"/api/public/register\nPATCH /api/users/me"| USERS["lms-authnusers"]
    JWT -.-> SAGA
    SAGA -.-> SVC
    HOUSE --> DB
    OUT_R -->|Poll PENDING| DB
    OUT_R -->|Publish at-least-once| MQ
    MQ -->|Consume durable queues| CONS
    CONS -->|Check/Insert eventId + update| DB
    CONS --> SVC
    CONS -->|LendingCreated/Returned/Overdue| NOTIF --> EXT
    classDef planned stroke-dasharray: 5 5
```

### 5.2 C4 Nível 3 — Componentes de `lms-authnusers`

```mermaid
flowchart TB
    GW["Traefik\n(Experience API)"]
    MQ["RabbitMQ Message Broker\n(Filas duráveis + DLQ · TODO #34)"]

    subgraph USERS ["Microserviço: lms-authnusers (Java 21 · Spring Boot 3.2.5)"]
        direction TB
        AUTH["AuthApi\n(/api/public/login, /register · JWT RSA)"]
        ADMIN["UserAdminApi\n(/api/admin/users/**)"]
        OWN["OwnAccountApi\n(PATCH /api/users/me · TM-06)"]
        ACT["Spring Boot Actuator\n(/actuator/health, /info, /metrics)"]
        USVC["UserService\n(Gestão de contas + disableUser RF2\npreservando registo histórico)"]
        OUT_W["OutboxWriter\n(Mesma @Transactional)"]
        OUT_R["OutboxRelay\n(@Scheduled + SKIP LOCKED)"]
        HOUSE["OutboxHousekeeping\n(métricas de backlog + expurgo)"]
        UCONS["UserSagaEventConsumer\n(Idempotente via processed_events:\nRF2 disable & compensation)"]
        DB[("PostgreSQL: users_1\n• t_user (enabled=true/false)\n• outbox_events\n• processed_events")]
    end

    GW -->|HTTPS| AUTH --> USVC
    GW -->|HTTPS / ADMIN JWT| ADMIN --> USVC
    RD["lms-readers"] -->|HTTP / JWT do utilizador| OWN --> USVC
    RD -->|HTTP / registo| AUTH
    GW -.->|Health / Metrics| ACT
    USVC --> DB
    USVC --> OUT_W --> DB
    HOUSE --> DB
    OUT_R -->|Poll PENDING| DB
    OUT_R -->|Publish at-least-once| MQ
    MQ -->|Consume durable queue| UCONS
    UCONS -->|Check/Insert eventId| DB
    UCONS --> USVC
```

### 5.3 Fluxo Global de Dados e Eventos entre os 4 Microserviços

```mermaid
flowchart LR
    BOOKS["lms-books\n(Catálogo, Géneros, Cópias)"]
    READERS["lms-readers\n(Leitores, Interesses,\nNotificações P1, RF2)"]
    LENDINGS["lms-lendings\n(Empréstimos, Políticas P1,\nRF3)"]
    USERS["lms-authnusers\n(Auth JWT, Contas)"]
    MQ(("RabbitMQ\nExchanges +\nFilas Duráveis +\nDLQ"))

    BOOKS -->|"BOOK_CREATED / UPDATED / DELETED\nGenreConsolidationRequested / Cancelled (RF1)\nBookCopyMarkedLost / MarkLostFailed (RF3)"| MQ
    MQ -->|"LendingCreated / Renewed / Returned / Overdue (P1)\nUserUpdated\nGenreConsolidationRequested / Cancelled (RF1)\nReaderLoansVerified / HasActiveLoans (RF2)\nUserAccountDisabled / DisableFailed (RF2)\nBookCopyLossReported / Cancelled (RF3)"| READERS

    READERS -->|"ReaderRegistered / Updated\nGenreConsolidationReadersUpdated / Failed (RF1)\nReaderClosureRequested / Cancelled / MembershipClosed (RF2)\nReaderBlocked / BlockFailed (RF3)"| MQ
    MQ -->|"BOOK_CREATED / UPDATED\nReaderRegistered / Updated\nReaderClosureRequested / Cancelled / MembershipClosed (RF2)\nBookCopyMarkedLost / MarkLostFailed (RF3)\nReaderBlocked / BlockFailed (RF3)"| LENDINGS

    LENDINGS -->|"LendingCreated / Renewed / Returned / Overdue (P1)\nReaderLoansVerified / HasActiveLoans (RF2)\nBookCopyLossReported / Cancelled (RF3)"| MQ
    MQ -->|"ReaderLoansVerified (RF2 · fan-out)\nReaderClosureCancelled (RF2)"| USERS

    USERS -->|"UserUpdated\nUserAccountDisabled / DisableFailed (RF2)"| MQ
    MQ -->|"GenreConsolidationReadersUpdated / Failed (RF1)\nBookCopyLossReported / Cancelled (RF3)"| BOOKS
```

---

## 6. Checklist de Fecho da `ISSUE-04` (`#33`)

- [x] Análise concreta de propagação de falhas no monólito P1 vs. microserviços P2 (ancorada em classes reais de `Projeto_1/` e `Projeto_2/`).
- [x] Delimitação e justificação do âmbito de `lms-readers` (com Notificações P1 preservadas) e `lms-authnusers`.
- [x] Technical Memos ADD (`TM-04` para `ASR-AVAIL`, `TM-05` para `ASR-COMPAT` e `TM-06` para as contas de acesso) com alternativas reais comparadas, compromissos e limites.
- [x] Documentação e análise crítica de **Database-per-Service**, **Transactional Outbox** e **Domain Events**.
- [x] Catálogo completo de eventos e esquemas JSON em [domain-events-catalog.md](../domain-events-catalog.md).
- [x] Diagramas C4 Nível 3 (`lms-readers` e `lms-authnusers`) e Fluxo de Dados/Eventos em Mermaid e PlantUML ([`diagramas/`](../diagramas/)).
- [ ] **`TODO(#31)` (`ISSUE-02`, Gonçalo):** atualizar a Secção 2 com os IDs e valores numéricos finais dos cenários `ASR-AVAIL` e `ASR-COMPAT` acordados com o PO.
- [ ] **`TODO(#34)` (`ISSUE-05`, Gonçalo):** validar/alinhar nomes finais de *exchanges*, *routing keys* e eventos das Sagas (RF1–RF3) no catálogo e nos diagramas.
- [x] `top5`, `top5ByGenre` e `{year}/{seq}/lendings` servidos por `lms-readers` a partir da cópia local (`TM-05`).
- [ ] **`ISSUE-10` (Gonçalo):** publicar `LendingCreated` com `genre` e `startDate`, e o evento novo `LendingRenewed` (catálogo, secção 3.2).
- [x] **`ISSUE-03` (`#32`, Rafael):** nomes dos contentores e fronteiras do *gateway* / Strangler Fig alinhados com o C4 Nível 2 da [ADD Iteração 1](add-iteracao-1-perf-apiled.md).
