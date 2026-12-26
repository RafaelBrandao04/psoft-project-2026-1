# RF1 — Consolidação de Género Redundante (Saga coreografada)

> **Issue:** `ISSUE-07` ([#36](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/36)) · **Cadeira:** ARQSOFT (Projeto 2)  
> **Autor:** Rafael Brandão (`1220879`) · lado `lms-readers` da Saga: Daniel Silva (`#37`)  
> **Critérios da Grelha P2:** `2.1` Implementação das decisões e padrões · `2.2` Requisitos funcionais · `3.x` Testes  
> **Estado:** ✅ Implementado em `lms-books` e verificado com testes automáticos e com uma execução real contra RabbitMQ e `lms-readers` (Secção 7).

*"As a librarian, I want to consolidate a redundant genre into another existing genre through a single request, so that catalogue classifications and readers' interests remain consistent."*

---

## 1. Process API (`TM-03`)

| Pedido | Resposta |
|---|---|
| `POST /api/genres/consolidations` com `{"sourceGenre": "Sci-Fi", "targetGenre": "Ficção Científica"}` (papel `LIBRARIAN`) | **`202 Accepted`**, `Location: /api/genres/consolidations/{sagaId}`, `Retry-After: 2` e o estado `PENDING` no corpo |
| `GET /api/genres/consolidations/{sagaId}` (papel `LIBRARIAN`) | `200` com `status` (`PENDING`, `COMPLETED`, `FAILED`, `CANCELLED`), contagens de livros e leitores, motivo da falha |

Recusas síncronas, antes de qualquer Saga começar: `400` (géneros em branco ou iguais), `404` (um dos géneros não existe), `409` (já há uma consolidação `PENDING` que usa um dos dois géneros), `401`/`403` (sem token / sem papel `LIBRARIAN`).

## 2. Passos

| # | Serviço | Transação local | Evento publicado (Outbox) |
|---|---|---|---|
| 1 | `lms-books` | Bloqueia os dois géneros (`SELECT … FOR UPDATE`, por ordem alfabética), verifica que nenhum está numa Saga pendente, grava `GenreConsolidation` em `PENDING` com prazo | `GenreConsolidationRequested` |
| 2 | `lms-readers` | Move os interesses dos leitores de `source` para `target` e regista a auditoria por `sagaId` | `GenreConsolidationReadersUpdated` ou `…ReadersFailed` |
| 3a | `lms-books` | Recebe a confirmação: reclassifica os livros (`UPDATE` com incremento de versão), apaga o género redundante, Saga `COMPLETED` | `GenreConsolidated` |
| 3b | `lms-books` | Recebe a falha: Saga `FAILED` (o catálogo nunca mudou; `lms-readers` já desfez o seu passo) | — |
| T | `lms-books` | Sem resposta até ao prazo (60 s, configurável): Saga `CANCELLED` | `GenreConsolidationCancelled` |
| T' | `lms-readers` | Reverte só os leitores que alterou nessa Saga (auditoria); sem alterações, não faz nada | — |

Código: [`GenreConsolidationController`](../../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/genremanagement/api/GenreConsolidationController.java), [`GenreConsolidationService`](../../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/genremanagement/services/GenreConsolidationService.java), [`GenreConsolidation`](../../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/genremanagement/model/GenreConsolidation.java), [`GenreConsolidationEventsConsumer`](../../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/genremanagement/infrastructure/messaging/GenreConsolidationEventsConsumer.java), [`GenreConsolidationTimeoutScheduler`](../../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/genremanagement/infrastructure/messaging/GenreConsolidationTimeoutScheduler.java). Eventos e *routing keys*: [catálogo de eventos](../domain-events-catalog.md), secção 3.4 B.

## 3. Regras obrigatórias das Sagas

| Regra | Como é cumprida no RF1 |
|---|---|
| 1. Coreografia | Não há orquestrador: `lms-books` e `lms-readers` reagem a eventos no exchange `lms.events`. |
| 2. `202 Accepted` | O `POST` devolve `202` com `Location` para o recurso de estado e `Retry-After`. |
| 3. Estado `PENDING` | O catálogo só muda no passo 3a. Enquanto a Saga está `PENDING`, as consultas de livros e géneros mostram o catálogo antigo. |
| 4. *Fan-out/fan-in* | Não se aplica: só há um outro participante. Paralelizar o passo do catálogo com o dos leitores violaria a regra 3 (ver decisão D1). |
| 5. Compensação só de quem alterou | Em `FAILED`, ninguém compensa (`lms-readers` desfez a sua transação e o catálogo não mudou). Em `CANCELLED`, só `lms-readers` reverte, e só os leitores que a auditoria dessa Saga regista. |
| 6. *Timeout* pelo serviço que espera | `lms-books` verifica a cada 5 s as Sagas `PENDING` fora de prazo (`SELECT … FOR UPDATE SKIP LOCKED`, para que só uma réplica cancele cada uma). |
| 7. Outbox | Todos os eventos (pedido, conclusão, cancelamento) são gravados na mesma transação que a mudança de estado e publicados pelo `OutboxRelay` com *publisher confirms* e tentativas limitadas. |
| 8. Consumidores idempotentes | O consumidor reclama o `eventId` em `processed_events` na mesma transação que aplica o efeito; uma reentrega é reconhecida sem segundo efeito. |
| 9. IDs no backend | `sagaId` é um UUID gerado antes de gravar e viaja como `correlationId` em todos os eventos. |
| 10. Sem compensação de compensações | O cancelamento passa pelo Outbox até ser publicado. Se chegar uma confirmação depois do cancelamento, `lms-books` volta a enviar o cancelamento (a reversão em `lms-readers` é idempotente). |

## 4. Diagramas

PlantUML versionado: [`diagramas/rf1-saga-sequence.puml`](../diagramas/rf1-saga-sequence.puml) e [`diagramas/rf1-saga-states.puml`](../diagramas/rf1-saga-states.puml).

### 4.1 Sequência (caminho feliz, falha e *timeout*)

```mermaid
sequenceDiagram
    autonumber
    actor L as Bibliotecário
    participant B as lms-books (command)
    participant MQ as RabbitMQ (lms.events)
    participant R as lms-readers

    L->>B: POST /api/genres/consolidations {source, target}
    B->>B: TX: lock dos géneros, Saga PENDING, outbox Requested
    B-->>L: 202 Accepted + Location
    B->>MQ: GenreConsolidationRequested (relay)
    MQ->>R: GenreConsolidationRequested
    alt interesses atualizados
        R->>R: TX: move interesses, auditoria, outbox Updated
        R->>MQ: GenreConsolidationReadersUpdated
        MQ->>B: ReadersUpdated
        B->>B: TX: reclassifica livros, apaga género, COMPLETED, outbox Consolidated
    else passo recusado
        R->>R: TX desfeita; TX nova: outbox Failed
        R->>MQ: GenreConsolidationReadersFailed
        MQ->>B: ReadersFailed
        B->>B: TX: FAILED (nada a compensar)
    else sem resposta até ao prazo
        B->>B: scheduler: CANCELLED, outbox Cancelled
        B->>MQ: GenreConsolidationCancelled
        MQ->>R: Cancelled
        R->>R: reverte só o que a auditoria da Saga regista
        opt confirmação tardia
            MQ->>B: ReadersUpdated (Saga já CANCELLED)
            B->>MQ: GenreConsolidationCancelled (de novo)
        end
    end
    L->>B: GET /api/genres/consolidations/{sagaId}
    B-->>L: estado final
```

### 4.2 Estados da Saga em `lms-books`

```mermaid
stateDiagram-v2
    [*] --> PENDING: POST aceite (202)
    PENDING --> COMPLETED: ReadersUpdated
    PENDING --> FAILED: ReadersFailed
    PENDING --> CANCELLED: prazo excedido
    CANCELLED --> CANCELLED: ReadersUpdated tardio / reenvia Cancelled
    COMPLETED --> [*]
    FAILED --> [*]
    CANCELLED --> [*]
```

## 5. Decisões

| # | Decisão | Alternativa rejeitada | Porquê |
|---|---|---|---|
| D1 | `lms-books` só altera o catálogo depois da confirmação de `lms-readers` | Reclassificar logo no passo 1 (em paralelo com `lms-readers`) e compensar em caso de falha | Cumpre a regra 3 (nada visível em `PENDING`) e elimina a compensação no catálogo: falha e *timeout* não têm nada a desfazer em `lms-books`. O passo 3a não falha por regras de negócio, porque os géneros estão protegidos pela verificação de Saga pendente. Custo: a Saga é sequencial (mais um salto de latência). |
| D2 | Apagar o género redundante e guardar o histórico em `genre_consolidations` | Manter o género marcado como inativo | Um género inativo continuaria a aparecer em pesquisas e validações. O histórico (origem, destino, data, contagens) fica no registo da Saga, e os empréstimos em `lms-lendings` guardam o nome do género como cópia. |
| D3 | Bloqueio pessimista dos dois géneros por ordem fixa, mais verificação de Saga pendente | Só a verificação | Dois pedidos simultâneos sobre os mesmos géneros passariam ambos a verificação. O bloqueio serializa-os; a ordem fixa evita *deadlocks*. |
| D4 | Reclassificação por `UPDATE` em massa com igualdade exata e incremento de `version` | Reutilizar `findByGenre` | `findByGenre` usa `LIKE %x%` e apanharia outros géneros ("Fic" em "Ficção"). Incrementar a versão mantém o controlo otimista dos clientes que usam `If-Match`. |
| D5 | Uma confirmação tardia leva a reenviar o cancelamento | Ignorá-la | Com várias réplicas de `lms-readers`, o cancelamento pode ser processado antes do pedido; nesse caso `lms-readers` aplica o pedido depois e confirma. Reenviar o cancelamento repõe a consistência sem compensar compensações. |

## 6. Limites conhecidos

- **Janela visível em `lms-readers`:** os interesses mudam no passo 2, antes de a Saga terminar. Se a Saga for cancelada, ficam mudados até à compensação (segundos). Torná-los também `PENDING` exigiria alterar o modelo de leitores do `#37`.
- **Granularidade do *timeout*:** o cancelamento acontece até 5 s depois do prazo (intervalo do *scheduler*).
- **Catálogo do lado *query* (`TM-01`):** o evento `GenreConsolidated` já é publicado para a futura projeção (`#35`); até ela existir, as leituras vêm do lado *command*.
- **Réplicas com BD própria:** o `lms-books` fornecido usava uma BD por instância (B6 da [ADD Iteração 1](../ADD/add-iteracao-1-perf-apiled.md)). Com BD separadas, a resposta de `lms-readers` podia chegar a uma réplica que não conhecia a Saga. O ambiente local passou a usar a mesma BD nas duas réplicas.

## 7. Evidência

**Testes automáticos** (correm no `mvnw -B clean verify` do pipeline `lms-books-ci`):

| Teste | Tipo (grelha) | O que prova |
|---|---|---|
| [`GenreConsolidationTest`](../../../../services/lms-books/src/test/java/pt/psoft/g1/psoftg1/genremanagement/model/GenreConsolidationTest.java) (10) | Caixa transparente, classe de domínio; alvo do PIT | Transições válidas e inválidas, prazo, motivos, valores limite. |
| [`GenreConsolidationSagaIntegrationTest`](../../../../services/lms-books/src/test/java/pt/psoft/g1/psoftg1/genremanagement/GenreConsolidationSagaIntegrationTest.java) (7) | Caixa opaca, conjunto de componentes (REST + serviço + repositórios + Outbox + consumidor, H2, sem broker) | `202` + `Location` + evento no Outbox com o catálogo inalterado; conclusão; falha sem compensação; *timeout* com compensação e confirmação tardia; reentrega sem segundo efeito; recusas `400`/`404`/`409`; `401`/`403`. |

O PIT do `lms-books` passou de 49% para 57% de mutantes mortos com a nova classe de domínio.

**Execução real** (2026-12-26, `./infra/dev-up.sh`: 2 réplicas `lms-books` na mesma BD, `lms-readers`, RabbitMQ, PostgreSQL):

| Cenário | Resultado |
|---|---|
| `Infantil` → `Fantasia`, pedido na réplica 1 e estado lido na réplica 2 | `202` → `COMPLETED` em ~0,6 s; 3 livros reclassificados; o leitor `2026/1` passou de `[Fantasia, Infantil]` a `[Fantasia]`; pesquisa por `Infantil` devolve `404`. |
| `Informação` → `Romance` com `lms-readers` parado | `CANCELLED` (`SAGA_TIMEOUT`) 2 s depois do prazo. Ao voltar, `lms-readers` aplicou o pedido e o cancelamento que estavam na fila durável (1 leitor revertido) e confirmou; `lms-books` reenviou o cancelamento (0 revertidos). O leitor `2026/3` ficou como estava e o catálogo não mudou. |
