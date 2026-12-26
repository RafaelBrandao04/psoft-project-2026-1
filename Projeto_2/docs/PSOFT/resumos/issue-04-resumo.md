# Resumo da `ISSUE-04` (`#33`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-04` ([#33](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/33)) — `[ARQSOFT] ADD Iteração 2: Disponibilidade, Compatibilidade, Database-per-Service, Outbox e Domain Events`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Data de atualização:** `2026-12-26`  
> **Progresso atual:** **~80% concluído** *(100% da parte autónoma concluída e validada; faltam apenas 3 sincronizações externas com issues dos colegas para fechar a 100%)*

---

## 1. Tudo o que foi feito

### Ficheiros produzidos / atualizados

| Ficheiro | Conteúdo |
|---|---|
| [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) | Documento principal da Iteração 2 de ADD 3.0 (`ASR-AVAIL`, `ASR-COMPAT`, análise P1 vs. P2, Technical Memos `TM-04`, `TM-05` e `TM-06`, 3 padrões obrigatórios e diagramas Mermaid). |
| [`domain-events-catalog.md`](../../ARQSOFT/system-to-be/domain-events-catalog.md) | Envelope canónico JSON, regras de entrega/idempotência/*Tolerant Reader*, matriz produtor → evento → consumidor (23 eventos) e **21 esquemas JSON validados** (legado `lms-books`, Notificações P1, replicação e Sagas RF1–RF3) + mapeamento CDC/Pact (`ISSUE-12`). |
| [`diagramas/c4-l3-lms-readers.puml`](../../ARQSOFT/system-to-be/diagramas/c4-l3-lms-readers.puml) | Diagrama PlantUML C4 Nível 3 (Componentes) do novo microserviço `lms-readers`. |
| [`diagramas/c4-l3-lms-authnusers.puml`](../../ARQSOFT/system-to-be/diagramas/c4-l3-lms-authnusers.puml) | Diagrama PlantUML C4 Nível 3 (Componentes) do microserviço evoluído `lms-authnusers`. |
| [`diagramas/event-data-flow.puml`](../../ARQSOFT/system-to-be/diagramas/event-data-flow.puml) | Diagrama PlantUML do fluxo global de dados e eventos entre os 4 microserviços via RabbitMQ. |
| [`README.md`](../../ARQSOFT/arqsoft-documentation.md) | Índice navegável inicial da documentação em `Projeto_2/docs/ARQSOFT/`. |

### Detalhe das entregas concluídas (por critério da Grelha P2)

1. **Alinhamento de Negócio e Análise P1 vs. P2 (`ARQSOFT 1.1`):**
   - Diagnóstico dos 5 vetores reais de propagação de falhas e acoplamento encontrados no código de `Projeto_1/` e `Projeto_2/services/` (`ReaderDetails` com `@OneToOne Reader` e `@ManyToMany Genre`; `ReaderController` com `UserService`, `LendingService` e `ApiNinjasService`; `LendingNotificationListener` *in-process* sem durabilidade; *dual-write* e `AnonymousQueue` em `lms-books`; falta de AMQP/Actuator/Outbox em `lms-authnusers`).
   - Delimitação justificada do âmbito de `lms-readers` (preservando Notificações P1 em *setup time* com replicação local de `email`/`fullName` e *timeout* + *graceful fallback* em `ApiNinjasService`) e `lms-authnusers` (JWT *stateless* via RSA `rsa.public.key`).
2. **Processo ADD 3.0 completo (Passos 2 a 7) e Alternativas (`ARQSOFT 1.2`):**
   - Proposta estruturada em formato 6-partes dos cenários de qualidade provisórios `QA-AVAIL-01..03` e `QA-COMPAT-01..02`.
   - Mapeamento explícito das **Táticas SEI** para `ASR-AVAIL` e `ASR-COMPAT`.
   - **Technical Memo `TM-04` (`ASR-AVAIL`):** comparação fundamentada de 4 alternativas (`A4.1` HTTP+2PC, `A4.2` *dual-write* direto, `A4.3` Debezium/CDC vs. **`A4.4` selecionada:** `Database-per-Service` + RabbitMQ durável + Transactional Outbox com `FOR UPDATE SKIP LOCKED` e *retry* limitado + consumidores idempotentes), com compromissos e limites.
   - **Technical Memo `TM-05` (`ASR-COMPAT`):** comparação fundamentada de 4 alternativas (`A5.1` reescrita *breaking*, `A5.2` apenas E2E, `A5.3` Schema Registry isolado vs. **`A5.4` selecionada:** API REST P1 preservada + novos endpoints `202 Accepted` para Sagas + *Expand-and-Contract* + *Tolerant Reader* + CDC Pact Broker), com compromissos e limites.
   - **Technical Memo `TM-06` (`ASR-COMPAT` / `ASR-AVAIL`):** como criar e alterar a conta de acesso do leitor. Selecionada a chamada HTTP com *timeout* a `lms-authnusers`; compromisso assumido: sem esse serviço não há novos registos (`503`), mas as leituras continuam.
   - **Passo 7 (Plano de Verificação Experimental — `C1`):** rastreabilidade direta das decisões para implementação e provas em `ISSUE-08`, `ISSUE-09`, `ISSUE-12` e `ISSUE-27`.
3. **Especificação Crítica dos 3 Padrões Obrigatórios (`ARQSOFT 1.3`):**
   - **Database-per-Service:** mapa de propriedade de dados dos 4 serviços, regra de partilha da BD lógica pelas réplicas do mesmo serviço (evitando *split-brain* como o `replicas: 2` de Postgres no Swarm atual) e limitações/compromissos.
   - **Transactional Outbox:** esquema SQL DDL de `outbox_events`, algoritmo do relay multi-réplica (`FOR UPDATE SKIP LOCKED`, *publisher confirms*, *backoff* exponencial, `maxRetries = 5` só para recusas do broker, escalonamento em `FAILED`, broker inacessível sem gastar tentativas, expurgo diário) e cumprimento das regras #7 e #10 das Sagas.
   - **Domain Events:** envelope canónico com `UUID` gerado no backend (regra #9), entrega *at-least-once*, esquema SQL DDL de `processed_events` (idempotência — regra #8), política *Tolerant Reader* e catálogo completo com esquemas JSON (incluindo `ReaderMembershipClosed` no fecho da Saga RF2 e compensações das 3 Sagas).
4. **Modelos Visuais (`ARQSOFT 1.2`):**
   - Diagramas C4 Nível 3 (`lms-readers`, `lms-authnusers`) e Fluxo Global de Dados e Eventos consistentes entre si, disponíveis em **Mermaid** (renderização direta no GitHub) e **PlantUML** (`.puml` versionados sem dependências externas).
5. **Validação técnica efetuada:**
   - Todos os **21 blocos JSON** validados sintaticamente (`json.loads`).
   - Todos os links relativos entre documentação e código verificados (`0` links partidos).
   - Consistência cruzada validada entre matriz de eventos, esquemas JSON, diagrama Mermaid e diagramas PlantUML.

---

## 2. Tudo o que falta para concluir a `ISSUE-04` a 100%

A `ISSUE-04` (`#33`) **não pode ser fechada a 100% agora** porque depende de **3 sincronizações com issues ainda abertas dos colegas** (sem PR/commits no repositório a `2026-12-22`, data da última consulta):

| # | Marcador nos Docs | Issue Bloqueante | Responsável | O que falta exatamente | Motivo do bloqueio |
|---:|---|---|---|---|---|
| 1 | `TODO(#31)` | **`ISSUE-02` (`#31`)** — PO & Cenários *(dependência formal)* | **Gonçalo** *(Lead)* | Substituir os valores `[PROVISÓRIO]` dos cenários `QA-AVAIL-01..03` e `QA-COMPAT-01..02` na Secção 2 de `add-iteracao-2-avail-compat.md` pelos IDs e métricas oficiais acordados com o PO / equipa. | `C2` e o critério `1.2` de ARQSOFT exigem rastreabilidade das decisões ADD aos cenários de qualidade oficiais fechados na `ISSUE-02`. |
| 2 | `TODO(#34)` | **`ISSUE-05` (`#34`)** — RabbitMQ & Padrão Saga | **Gonçalo** | Confirmar/alinhar os nomes finais de *exchanges*, *routing keys*, filas duráveis, DLQs e convenção de nomes dos eventos de pedido, confirmação e cancelamento das Sagas (RF1–RF3) em `domain-events-catalog.md`, `add-iteracao-2-avail-compat.md` e `diagramas/event-data-flow.puml`. | A `ISSUE-05` fixa a topologia RabbitMQ e o padrão comum das Sagas; fechar a `ISSUE-04` sem este alinhamento arrisca contradições entre documentação ADD e os contratos Pact (`ISSUE-12`). |
| 3 | `TODO(#32)` | **`ISSUE-03` (`#32`)** — ADD Iteração 1 / C4 N2 | **Rafael** | Confirmar que os nomes de contentores, camada API-led e rotas externas (`API Gateway / Traefik (Strangler Fig)`) nos diagramas C4 Nível 3 coincidem exatamente com o C4 Nível 2 da `ISSUE-03`. | Garantir coerência visual e terminológica total entre as vistas C4 Nível 2 e Nível 3 para a consolidação em `ISSUE-29`. |

---

## 3. Como fechar os últimos ~20% assim que `#31`, `#32` e `#34` avançarem

1. Atualizar a tabela da Secção 2 em [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) com os cenários definitivos da `ISSUE-02` e remover os marcadores `TODO(#31)`.
2. Alinhar *exchanges*, *routing keys* e nomes finais de eventos com a `ISSUE-05` em [`domain-events-catalog.md`](../../ARQSOFT/system-to-be/domain-events-catalog.md), [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) e [`diagramas/event-data-flow.puml`](../../ARQSOFT/system-to-be/diagramas/event-data-flow.puml), removendo `TODO(#34)`.
3. Confirmar os nomes de contentores/gateway com a `ISSUE-03`, removendo `TODO(#32)`.
4. Marcar o estado dos documentos como `✅ Concluído (100%)` e fechar a issue `#33`.
