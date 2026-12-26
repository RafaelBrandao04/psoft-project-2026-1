# ARQSOFT — Padrões de microserviços: decisão e implementação

Os oito padrões da grelha (critério 1.3), onde cada um é justificado e onde está no código (critério 2.1).

| Padrão | Decisão e justificação | Implementação | Estado |
|---|---|---|---|
| **Strangler Fig** | `TM-03`, [Iteração 1](ADD/add-iteracao-1-perf-apiled.md) (secções 3.4, 4.1 e rotas na 5.3) | Rotas no Traefik com o monólito como destino por omissão (`#35` e ambientes da `#43`) | 🔴 Decidido, por implementar |
| **CQRS** | `TM-01`, [Iteração 1](ADD/add-iteracao-1-perf-apiled.md) (catálogo); `TM-05`, [Iteração 2](ADD/add-iteracao-2-avail-compat.md) (cópia de empréstimos em `lms-readers`) | `lms-readers`: [`ReaderLendingService`](../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/services/ReaderLendingService.java) (`reader_lendings`). `lms-books`: lados *command*/*query* (`#35`) | 🟡 Parcial |
| **Database-per-Service** | [Iteração 2](ADD/add-iteracao-2-avail-compat.md), secção 4.1 | BD `books_1`, `users_1`, `readers_1` ([`infra/postgres-init`](../../../infra/postgres-init/)); as réplicas de um serviço partilham a BD dele | 🟢 (falta `lendings_1` com o `#39`) |
| **Polyglot Persistence** | `TM-02`, [Iteração 1](ADD/add-iteracao-1-perf-apiled.md) | MongoDB no lado *query* do catálogo (`#35`) | 🔴 Decidido, por implementar |
| **Messaging (RabbitMQ)** | Iteração 3 (`#34`, Gonçalo, por escrever); a topologia em uso está no [catálogo de eventos](domain-events-catalog.md) | Exchange de tópicos `lms.events`, filas duráveis por serviço e DLQ: [`lms-books`](../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/configuration/RabbitmqConfig.java), [`lms-readers`](../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/configuration/RabbitmqConfig.java), [`lms-authnusers`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/configuration/RabbitmqConfig.java) | 🟢 Implementado; 🟡 justificação |
| **Transactional Outbox** | `TM-04`, [Iteração 2](ADD/add-iteracao-2-avail-compat.md), secção 4.2 | `shared/outbox` nos três serviços ([`OutboxRelay`](../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/shared/outbox/OutboxRelay.java) com `SKIP LOCKED`, *publisher confirms* e tentativas limitadas) | 🟢 |
| **Domain Events** | [Iteração 2](ADD/add-iteracao-2-avail-compat.md), secção 4.3, e [catálogo de eventos](domain-events-catalog.md) | Envelope versionado, *Tolerant Reader* e consumidores idempotentes (`processed_events`) nos três serviços | 🟢 |
| **Saga** | Padrão comum na Iteração 3 (`#34`); por RF: [RF1](functional-requirements/rf1-consolidacao-genero.md) | RF1: [`GenreConsolidationService`](../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/genremanagement/services/GenreConsolidationService.java) + [`ReaderDomainEventsConsumer`](../../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/readermanagement/infrastructure/messaging/ReaderDomainEventsConsumer.java). RF2: participante [`UserSagaEventConsumer`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/usermanagement/infrastructure/messaging/UserSagaEventConsumer.java), falta quem inicia (`#38`). RF3: falta o `lms-lendings` (`#40`) | 🟢 RF1 · 🟡 RF2 · 🔴 RF3 |

## Como se complementam

- **Database-per-Service** é o que permite **Polyglot Persistence**: cada serviço escolhe a BD que serve o seu padrão de acesso.
- **Outbox** e **Domain Events** alimentam as projeções **CQRS** e os passos das **Sagas** sem *dual-write*; o **Messaging** por broker leva-os com entrega *at-least-once*, compensada pela idempotência dos consumidores.
- **Strangler Fig** e a camada *Experience* do API-led são o mesmo componente (Traefik): migrar um contexto é mudar rotas, não clientes.
- O preço comum é a consistência eventual: cada documento de decisão regista onde ela é visível e como é medida.
