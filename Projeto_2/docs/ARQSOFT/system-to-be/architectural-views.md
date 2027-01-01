# ARQSOFT — Vistas Arquiteturais do System-to-be

As vistas seguem o modelo das aulas: as vistas 4+1 cruzadas com os níveis C4 (*Business-Architectural-Implementation Views × Granularity*), em UML e só onde o diagrama responde a um requisito (*"there are no mandatory diagrams, but only relevant or irrelevant"*, em *Something about Software Architecture Visual Modeling*). As decisões que as vistas instanciam estão nas iterações ADD ([Iteração 1](ADD/add-iteracao-1-perf-apiled.md), [Iteração 2](ADD/add-iteracao-2-avail-compat.md), [Iteração 3](ADD/add-iteracao-3-elast-messaging-saga.md)).

## 0. Que diagramas e porquê

O critério 1.2 pede diagramas C4/UML da decomposição em serviços, dos eventos, dos fluxos de dados, das dependências e das alternativas de desenho; o 1.3 pede a adoção de Strangler Fig, eventos, *broker*, CQRS, BD por serviço, Polyglot, Outbox e Saga; o 2.4, várias instâncias. Cada diagrama responde a uma destas perguntas e segue o exemplo das aulas indicado.

| Diagrama | Pergunta a que responde | Requisito | Exemplo das aulas seguido |
|---|---|---|---|
| VL-N1, VL-N2 | Que subsistemas de negócio existem e como colaboram | 1.2 decomposição | *Views × Granularity* (coluna *Business Logic View*) |
| VA_N1, VA_N2 | Que serviços, BD e interfaces; quem publica e quem consome eventos | 1.2 serviços, eventos, dependências; 1.3 *broker*, CQRS, BD por serviço, Strangler Fig | *Views × Granularity* (coluna *Architecture Logic View*); *static view* de *Something about Microservices* (p. 100: `Publish API`/`Notify API` no *broker*, Q/C separados) |
| VI_N1, VI_N2 e Manifestação N2 | Que artefactos e tecnologias concretizam cada elemento | 1.3 Polyglot; ODSOFT 1.5 | *Views × Granularity* (coluna *Implementation View* e setas `<<manifest>>`) |
| VF_N2 | Onde corre cada contentor, quantas réplicas, que rede | 2.4 instâncias; `ASR-ELAST`, `ASR-AVAIL` | Diagrama de instalação UML (vista física só a N2, onde há nós) |
| VA_N3, VI_N3 e Manifestação N3 de `lms-books` (*command*/*query*), `lms-readers`, `lms-authnusers` e `lms-lendings` | Como cada serviço está organizado por dentro e que componente concretiza cada camada | 2.1 implementação fiel às decisões; 1.3 CQRS, Outbox, DB-per-Service | *Views × Granularity* (linha *C4 Level 3*: camadas da Clean Architecture na *Architecture Logic View*, componentes concretos na *Implementation View*, setas `<<manifest>>`) |
| VA_N2_EventFlow | Que eventos cada serviço publica e consome através do *broker* | 1.2 eventos e dependências; 1.3 Domain Events, Outbox, Messaging | *Static view* de *Something about Microservices* (p. 100: `Publish API`/`Notify API` no *broker*) |
| VP_N2 CreateBook (CQRS) | Como uma escrita chega às réplicas de leitura e quanto dura a inconsistência | 1.2 fluxos de dados; 1.3 CQRS, Outbox; 2.4 | *dynamic view* de *Something about Microservices* (p. 101: réplicas `[w]`, numeração 1.1.1, Δt de inconsistência) |
| VP_N3 CreateBook (CQRS) | Que componentes participam na escrita, na publicação e na projeção, e onde estão a transação e a regra de versões | 1.3 CQRS, Outbox; 2.1 | Mesmo diagrama de sequência das Sagas das aulas, ao nível dos componentes (como o VP_N3 da RF1) |
| VP_N1–N3 RF1 e estados | Como decorre a Saga, o que acontece em falha e em *timeout* | 1.3 Saga, Outbox; RF1 | Sagas coreografadas de *Something about Microservices* (p. 110–123: `202 Accepted`, `PENDING → CONFIRMED`, compensação a laranja); Outbox p. 89 |
| VP_N2_SagaPattern | O que as três Sagas têm em comum: papéis, prazo, compensação e confirmação tardia | 1.3 Saga | As mesmas Sagas coreografadas, com papéis genéricos |
| VP_EventDelivery_States | O que acontece a um evento quando algo falha, da Outbox à DLQ | 1.3 Messaging, Outbox | Diagrama de estados UML |
| ALT_TM01, ALT_TM03, ALT_TM04, ALT_TM05, ALT_TM07, ALT_TM09 | O que se comparou antes de decidir, com prós e contras | 1.2 alternativas | Passo 4 do *ADD Case Study LMS* (alternativas e avaliação) |

Não há vista física a N1 (um só nó lógico não diz nada) nem diagramas de casos de uso: os três RF já estão descritos no enunciado e o N1 da Vista de Processos mostra a interação com o sistema. As vistas N3 cobrem os quatro serviços. Não há N4 (código): o exemplo das aulas para na N3 e as classes de cada componente estão nas tabelas da secção 3.3 e da [ADD Iteração 2](ADD/add-iteracao-2-avail-compat.md#5-modelos-visuais--vistas-nível-3-lms-readers-lms-authnusers-e-fluxo-de-eventos-arqsoft-12).

Os diagramas de componentes e de instalação têm o ficheiro editável em `drawio/` (abre no Visual Paradigm Online com *Open From Device*). Os de sequência e de estados estão em PlantUML (`Vista Processos/puml/`).

---

## 1. Vista Lógica (VL)

### 1.1 Nível 1 — Sistema Global (VL-N1)

O `LMS` disponibiliza a `API` da biblioteca e continua a requerer as interfaces externas do P1: as fontes bibliográficas (`Google Books`, `Open Library`, `CrossRef`), a `Ninja API` e os canais de notificação (`Email`, `SMS`, `Webhook`). A reengenharia não muda o contrato com o exterior (`ASR-COMPAT`).

![VL-N1.png](Vista%20Lógica/VL-N1.png)

### 1.2 Nível 2 — Subsistemas Lógicos (VL-N2)

- **Subsistemas:** `Catalogue` (livros, autores, géneros), `Lending`, `User` e `Reader`, um por contexto delimitado. Cada um é dono dos seus dados (`Data API`).
- **`Experience API`:** ponto de entrada único, que encaminha cada pedido para o subsistema dono do recurso (camada Experience do API-led, `TM-03`).
- **`Event Channel`:** os subsistemas colaboram por eventos de domínio (`Events API`), sem acesso aos dados uns dos outros.
- **`User API`:** a única dependência síncrona entre subsistemas, de `Reader` para `User`, no registo e na alteração da conta (`TM-06`).

![VL-N2.png](Vista%20Lógica/VL-N2.png)

---

## 2. Vista Arquitetural (VA)

### 2.1 Nível 1 — Sistema Global

![VA_N1.png](Vista%20Arquitetural/VA_N1.png)

### 2.2 Nível 2 — Contentores

![VA_N2.png](Vista%20Arquitetural/VA_N2.png)

| Elemento | Responsabilidade | Decisão |
|---|---|---|
| `API Gateway` | Experience API: encaminha por *path* e método, sem lógica de negócio | `TM-03` |
| `Legacy Monolith` (tracejado) | Destino da regra de prioridade mínima durante a migração. Todas as rotas de negócio já migraram: fica no ambiente local como *baseline* do P1. As integrações externas do monólito não estão representadas | Strangler Fig (`TM-03`) |
| `Books Command Service` / `Books Query Service` | Escritas e leituras do catálogo, com modelos e réplicas separados | CQRS (`TM-01`) |
| `Books Read DB` | Modelo de leitura em documentos, alimentado pelos eventos do catálogo | Polyglot Persistence (`TM-02`) |
| `Lendings`, `Users`, `Readers Service` | Um serviço por contexto delimitado | Decomposição (Iteração 1, secção 1.2) |
| `... DB` | Uma base de dados por serviço, partilhada só pelas réplicas desse serviço | Database-per-Service (`TM-04`) |
| `Message Broker` | Fornece a `Publish API` a quem publica eventos (pelo Outbox) e usa a `Notify API` de quem os consome. O `Books Query` consome eventos de domínio e não publica nenhum: a `Publish API` dele serve só para os pedidos de *snapshot* `CatalogSnapshotRequested` e `LibrarySnapshotRequested`, quando lhe faltam dados ou depois de uma falha do MongoDB (detalhado em `VA_N2_EventFlow`); o monólito não participa | `TM-04`, `TM-05` |
| `Users API` entre `Readers` e `Users` | Chamada síncrona no registo e na alteração da conta | `TM-06` |

### 2.3 Nível 3 — `lms-books` (Clean Architecture por lado do CQRS)

O lado *command* tem as quatro camadas da Clean Architecture. O lado *query* não tem *Enterprise Business Rules*: o modelo de leitura já tem a forma das respostas, por isso não há regras de domínio a proteger, só a regra de versões da projeção (`TM-01`, `TM-02`). As interfaces externas são as da VA_N2, todas na camada exterior.

![VA_N3_BooksCommand.png](Vista%20Arquitetural/VA_N3_BooksCommand.png)

![VA_N3_BooksQuery.png](Vista%20Arquitetural/VA_N3_BooksQuery.png)

### 2.4 Nível 3 — `lms-readers`, `lms-authnusers` e `lms-lendings`, e Fluxo de Eventos

Os três serviços seguem a mesma estrutura em 4 camadas da Clean Architecture (`TM-04`..`TM-06`, `TM-08`, `TM-09`). O `lms-lendings` não chama outros serviços: só tem as interfaces do *gateway*, do *broker* e da sua BD. O fluxo de eventos mostra a comunicação assíncrona entre todos os serviços através das interfaces `Publish API` e `Notify API` do *broker*. Os quatro serviços e as três Sagas já estão implementados:

![VA_N3_Readers.png](Vista%20Arquitetural/VA_N3_Readers.png)

![VA_N3_Users.png](Vista%20Arquitetural/VA_N3_Users.png)

![VA_N3_Lendings.png](Vista%20Arquitetural/VA_N3_Lendings.png)

![VA_N2_EventFlow.png](Vista%20Arquitetural/VA_N2_EventFlow.png)

---

## 3. Vista de Implementação (VI)

### 3.1 Nível 1 — Sistema Global

![VI_N1.png](Vista%20Implementação/VI_N1.png)

### 3.2 Nível 2 — Artefactos e Tecnologias

Os serviços são Spring Boot 3.2.5 em Java 21, cada um com o seu projeto Maven, pipeline e imagem Docker. O `lms-books` é um único artefacto executado com o perfil `command` ou `query`. As interfaces da VA passam a ter o protocolo concreto: `HTTP/REST`, `JDBC`, *driver* MongoDB e `AMQP 0-9-1`.

![VI_N2.png](Vista%20Implementação/VI_N2.png)

### 3.3 Nível 3 — Componentes do `lms-books`

![VI_N3_BooksCommand.png](Vista%20Implementação/VI_N3_BooksCommand.png)

![VI_N3_BooksQuery.png](Vista%20Implementação/VI_N3_BooksQuery.png)

| Componente | Lado | Classes (`pt.psoft.g1.psoftg1`) |
|---|---|---|
| Controllers | *command* | `BookController`, `AuthorController`, `BookCopyController`, `GenreConsolidationController`, `CatalogSnapshotController` |
| Event Consumers | *command* | `GenreConsolidationEventsConsumer` (RF1), `BookInventoryEventsConsumer` (RF3 e empréstimos), `CatalogSnapshotRequestConsumer` |
| Outbox | *command* | `shared.outbox`: `OutboxWriter`, `OutboxRelay`, `IdempotentEventProcessor`, `OutboxHousekeeping` |
| Gateways | *command* | `CompositeBookInfoProvider`, `GoogleBooksAdapter`, `OpenLibraryAdapter`, `CrossRefAdapter` (realizam `BookInfoProvider`) |
| Repositories | *command* | `SpringData*Repository` de livros, autores, géneros, exemplares, consolidações e Outbox (realizam as interfaces de `*.repositories`) |
| File Storage | *command* | `FileStorageService` (volume partilhado `/uploads`) |
| Services | *command* | `BookServiceImpl`, `AuthorServiceImpl`, `BookCopyService`, `GenreConsolidationService`, `CatalogEventPublisher`, `CatalogSnapshotService` |
| Domain | *command* | `Book`, `Author`, `Genre`, `BookCopy`, `GenreConsolidation` |
| Query Controllers | *query* | `BookQueryController`, `AuthorQueryController`, `StatisticsController`, `CatalogViewMapper` |
| Projection Consumer | *query* | `CatalogProjectionConsumer`, `LibraryActivityConsumer` (empréstimos e leitores) |
| Read Model Bootstrap | *query* | `ReadModelBootstrap` (verificação periódica: pede o *snapshot* quando o modelo está vazio ou depois de uma falha do MongoDB, e recria os índices) e `CatalogProjectionListener` (só consome eventos enquanto o MongoDB responde) |
| Read Model | *query* | `BookDocument`, `AuthorDocument`, `CopyDocument`, `LendingFactDocument`, `ReaderInterestsDocument`, `ReadModelMarker`, `ReadModelIndexes` |
| Query Services | *query* | `CatalogQueryService`, `LendingStatisticsService`, `SuggestionsService` |
| Projection Rules | *query* | `CatalogProjection` (*upsert* só se a versão do evento for superior), `LibraryActivityProjection` (um documento por empréstimo e por leitor) |

Duas notas sobre as dependências:
- **Serviços e Outbox:** os serviços usam o `OutboxWriter` diretamente, sem interface, porque tem de escrever na mesma transação JPA que o agregado. É o único sítio onde a camada de aplicação depende de um adaptador; trocar a tecnologia do Outbox obrigaria a mexer nos serviços.
- **Lado *query*:** os serviços acedem ao modelo de leitura pelo `MongoTemplate`, sem repositório intermédio. O modelo só existe para servir estas consultas, por isso uma abstração a mais não traria nada.

O papel (*command* ou *query*) é escolhido no arranque pelo [`CatalogRoleFilter`](../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/configuration/CatalogRoleFilter.java): cada réplica só carrega os componentes da sua vista.

### 3.4 Nível 3 — Componentes de `lms-readers`, `lms-authnusers` e `lms-lendings`

Mapeamento de classes do `lms-lendings` na [ADD Iteração 3](ADD/add-iteracao-3-elast-messaging-saga.md#52-lms-lendings--nível-3); dos outros dois em [ADD Iteração 2](ADD/add-iteracao-2-avail-compat.md#5-modelos-visuais--vistas-nível-3-lms-readers-lms-authnusers-e-fluxo-de-eventos-arqsoft-12).

![VI_N3_Readers.png](Vista%20Implementação/VI_N3_Readers.png)

![VI_N3_Users.png](Vista%20Implementação/VI_N3_Users.png)

![VI_N3_Lendings.png](Vista%20Implementação/VI_N3_Lendings.png)

---

## 4. Mapeamento entre Vistas (*Manifestation*)

### 4.1 Nível 2 (VA N2 ↔ VI N2)

![VA_to_VI_N2.png](Manifestação/VA_to_VI_N2.png)

- A imagem `lms-books` manifesta os dois serviços do catálogo: o CQRS separa modelos e réplicas sem duplicar código, e o perfil escolhe o lado.
- O PostgreSQL 16 manifesta quatro bases de dados distintas, uma por serviço: a mesma tecnologia não implica dados partilhados.
- O monólito e a sua BD H2 embutida são um único artefacto, o do P1.

### 4.2 Nível 3 (VA N3 ↔ VI N3)

![VA_to_VI_N3_BooksCommand.png](Manifestação/VA_to_VI_N3_BooksCommand.png)

![VA_to_VI_N3_BooksQuery.png](Manifestação/VA_to_VI_N3_BooksQuery.png)

![VA_to_VI_N3_Readers.png](Manifestação/VA_to_VI_N3_Readers.png)

![VA_to_VI_N3_Users.png](Manifestação/VA_to_VI_N3_Users.png)

![VA_to_VI_N3_Lendings.png](Manifestação/VA_to_VI_N3_Lendings.png)

---

## 5. Vista Física (VF)

### 5.1 Nível 2

- **Docker Swarm**, com a mesma topologia em Staging e Produção ([`stack.yml`](../../../infra/environments/stack.yml)). Só o Traefik publica uma porta: 8300 em Staging e 8400 em Produção, ainda em HTTP. O servidor remoto está por instalar (`#45`), e o HTTPS deve entrar com ele.
- **Redes:** o *gateway* e os serviços partilham a `edge`; o *broker* tem uma rede interna e cada BD tem a sua. Um serviço não chega à BD de outro.
- **Réplicas:** duas de cada serviço sem estado e do *gateway*. A política pode levar o que estiver saturado até quatro (`ASR-ELAST`); nas medições foi o `lms-authnusers`.
- **Estado:** um PostgreSQL por serviço, o MongoDB do modelo de leitura e o RabbitMQ, todos com volume persistente. As fotografias ficam em volumes partilhados pelas réplicas do `lms-books-command` e do `lms-readers` (B5).
- **Exterior:** fontes bibliográficas a partir do `lms-books-command`; Ninja e notificações a partir do `lms-readers`.
- **Entre serviços:** a única chamada HTTP é a do `lms-readers` ao `lms-authnusers`, no registo de contas (`TM-06`).
- **Monólito:** não aparece porque não faz parte destes ambientes. Só corre em desenvolvimento, com o [`dev-up.sh`](../../../infra/dev-up.sh).

![VF_N2.png](Vista%20Fisica/VF_N2.png)

---

## 6. Vista de Processos (VP)

### 6.1 CreateBook com CQRS e réplicas (Nível 2)

Uma escrita é atendida por uma réplica qualquer do `BooksCmd` (1.1), que grava o livro e o evento no Outbox na mesma transação (1.1.1) e responde `201`. O *relay* de qualquer réplica publica o evento (2); cada fila durável tem consumidores concorrentes, por isso só uma réplica do `BooksQuery` o trata (2.1.1). Até lá, uma leitura pode não ver o livro: é o Δt de inconsistência medido pelo `QA-PERF-03`.

![VP_N2_CreateBook_CQRS.png](Vista%20Processos/png/VP_N2_CreateBook_CQRS.png)

**Nível 3:** os mesmos passos dentro do `lms-books`. O livro e o evento ficam na mesma transação (passos 10–12); o enriquecimento nas fontes bibliográficas só corre quando faltam campos; a projeção aplica o evento só se a versão for superior à guardada, o que torna inofensivas as entregas repetidas e fora de ordem do *broker*.

![VP_N3_CreateBook_CQRS.png](Vista%20Processos/png/VP_N3_CreateBook_CQRS.png)

### 6.2 RF1 — Consolidar Género

Saga coreografada entre `lms-books` e `lms-readers`; regras e decisões em [RF1](functional-requirements/rf1-consolidacao-genero.md).

- **Nível 1:**
  ![VP_N1_ConsolidateGenre.png](Vista%20Processos/png/VP_N1_ConsolidateGenre.png)
- **Nível 2:**
  ![VP_N2_ConsolidateGenre.png](Vista%20Processos/png/VP_N2_ConsolidateGenre.png)
- **Nível 3:**
  ![VP_N3_ConsolidateGenre.png](Vista%20Processos/png/VP_N3_ConsolidateGenre.png)
- **Estados da Saga:**
  ![VP_ConsolidateGenre_States.png](Vista%20Processos/png/VP_ConsolidateGenre_States.png)

### 6.3 RF2 — Encerrar Filiação de Leitor

Saga coreografada *fan-out/fan-in* entre `lms-readers`, `lms-lendings` e `lms-authnusers`; regras e decisões em [RF2](functional-requirements/rf2-encerramento-leitor.md).

- **Nível 1:**
  ![VP_N1_CloseReader.png](Vista%20Processos/png/VP_N1_CloseReader.png)
- **Nível 2:**
  ![VP_N2_CloseReader.png](Vista%20Processos/png/VP_N2_CloseReader.png)
- **Nível 3:**
  ![VP_N3_CloseReader.png](Vista%20Processos/png/VP_N3_CloseReader.png)
- **Estados da Saga:**
  ![VP_CloseReader_States.png](Vista%20Processos/png/VP_CloseReader_States.png)

### 6.4 RF3 — Registar Perda de Exemplar

Saga coreografada entre `lms-lendings`, `lms-books` e `lms-readers`, com os dois participantes em paralelo; regras e decisões em [RF3](functional-requirements/rf3-perda-exemplar.md).

- **Nível 1:**
  ![VP_N1_ReportLostCopy.png](Vista%20Processos/png/VP_N1_ReportLostCopy.png)
- **Nível 2:**
  ![VP_N2_ReportLostCopy.png](Vista%20Processos/png/VP_N2_ReportLostCopy.png)
- **Nível 3:**
  ![VP_N3_ReportLostCopy.png](Vista%20Processos/png/VP_N3_ReportLostCopy.png)
- **Estados da Saga:**
  ![VP_ReportLostCopy_States.png](Vista%20Processos/png/VP_ReportLostCopy_States.png)

### 6.5 Padrão comum das Sagas e ciclo de vida de um evento

O que as três Sagas partilham (`TM-09`) e o que acontece a um evento entre a Outbox e o consumidor (`TM-08`), explicados na [Iteração 3](ADD/add-iteracao-3-elast-messaging-saga.md#4-especificação-e-análise-crítica-arqsoft-13).

![VP_N2_SagaPattern.png](Vista%20Processos/png/VP_N2_SagaPattern.png)

![VP_EventDelivery_States.png](Vista%20Processos/png/VP_EventDelivery_States.png)

---

## 7. Alternativas de desenho

Os diagramas comparam, para os *technical memos* com maior impacto na estrutura, a alternativa rejeitada mais forte com a selecionada. A avaliação completa de cada alternativa está nos *memos* da [Iteração 1](ADD/add-iteracao-1-perf-apiled.md#34-alternativas-e-technical-memos), da [Iteração 2](ADD/add-iteracao-2-avail-compat.md#34-alternativas-de-desenho-e-technical-memos-tm-04-tm-05-e-tm-06) e da [Iteração 3](ADD/add-iteracao-3-elast-messaging-saga.md#34-alternativas-e-technical-memos).

### 7.1 `TM-01` — Escalar as leituras do catálogo

![ALT_TM01_CQRS.png](Alternativas/ALT_TM01_CQRS.png)

### 7.2 `TM-03` — Restrição API-led

![ALT_TM03_APILED.png](Alternativas/ALT_TM03_APILED.png)

### 7.3 `TM-04` — Isolamento de dados e publicação fiável de eventos (Iteração 2)

![ALT_TM04_Outbox.png](Alternativas/ALT_TM04_Outbox.png)

### 7.4 `TM-05` — Compatibilidade de contratos e evolução independente (Iteração 2)

![ALT_TM05_CDC.png](Alternativas/ALT_TM05_CDC.png)

### 7.5 `TM-07` — Ajustar a capacidade à procura (Iteração 3)

![ALT_TM07_Elasticity.png](Alternativas/ALT_TM07_Elasticity.png)

### 7.6 `TM-09` — Operações que atravessam serviços (Iteração 3)

![ALT_TM09_Saga.png](Alternativas/ALT_TM09_Saga.png)
