# Resumo da `ISSUE-04` (`#33`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-04` ([#33](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/33)) — `[ARQSOFT] ADD Iteração 2: Disponibilidade, Compatibilidade, Database-per-Service, Outbox e Domain Events`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Data de atualização:** `2026-12-28`  
> **Progresso atual:** **~95% concluído** *(100% da parte autónoma e alinhamento com `#32` concluídos — memos no formato das aulas, cenários transitados da Iteração 1 e vistas UML N3 + EventFlow em `drawio/` + PNG; faltam apenas as 2 sincronizações com `#31` e `#34` do Gonçalo)*

---

## 1. Tudo o que foi feito

### Ficheiros produzidos / atualizados

| Ficheiro | Conteúdo |
|---|---|
| [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) | Documento principal da Iteração 2 de ADD 3.0 (`ASR-AVAIL`, `ASR-COMPAT`, análise P1 vs. P2, Technical Memos `TM-04`, `TM-05` e `TM-06` no formato das aulas, cobertura dos cenários transitados da Iteração 1 — Traefik, MongoDB e eventos de catálogo — e 3 padrões obrigatórios). |
| [`domain-events-catalog.md`](../../ARQSOFT/system-to-be/domain-events-catalog.md) | Envelope canónico JSON, regras de entrega/idempotência/*Tolerant Reader*, matriz produtor → evento → consumidor e esquemas JSON (atualizado também com os eventos reais de CQRS do `lms-books`). |
| Vistas N3, fluxo de eventos e alternativas (`drawio/` + PNG) | [`VA_N3_Readers`](../../ARQSOFT/system-to-be/Vista%20Arquitetural/VA_N3_Readers.png), [`VI_N3_Readers`](../../ARQSOFT/system-to-be/Vista%20Implementação/VI_N3_Readers.png), [`VA_to_VI_N3_Readers`](../../ARQSOFT/system-to-be/Manifestação/VA_to_VI_N3_Readers.png), [`VA_N3_Users`](../../ARQSOFT/system-to-be/Vista%20Arquitetural/VA_N3_Users.png), [`VI_N3_Users`](../../ARQSOFT/system-to-be/Vista%20Implementação/VI_N3_Users.png), [`VA_to_VI_N3_Users`](../../ARQSOFT/system-to-be/Manifestação/VA_to_VI_N3_Users.png), [`VA_N2_EventFlow`](../../ARQSOFT/system-to-be/Vista%20Arquitetural/VA_N2_EventFlow.png) e [`ALT_TM04_Outbox`](../../ARQSOFT/system-to-be/Alternativas/ALT_TM04_Outbox.png), integrados em [`architectural-views.md`](../../ARQSOFT/system-to-be/architectural-views.md). |
| [`arqsoft-documentation.md`](../../ARQSOFT/arqsoft-documentation.md) | Índice mestre da documentação ARQSOFT (pendente de `#33` resolvido). |

### Detalhe das entregas concluídas (por critério da Grelha P2)

1. **Alinhamento de Negócio e Análise P1 vs. P2 (`ARQSOFT 1.1`):**
   - Diagnóstico dos 5 vetores reais de propagação de falhas e acoplamento encontrados no código de `Projeto_1/` e `Projeto_2/services/` (`ReaderDetails` com `@OneToOne Reader` e `@ManyToMany Genre`; `ReaderController` com `UserService`, `LendingService` e `ApiNinjasService`; `LendingNotificationListener` *in-process* sem durabilidade; *dual-write* e `AnonymousQueue` em `lms-books`; falta de AMQP/Actuator/Outbox em `lms-authnusers`).
   - Delimitação justificada do âmbito de `lms-readers` (preservando Notificações P1 em *setup time* com replicação local de `email`/`fullName` e *timeout* + *graceful fallback* em `ApiNinjasService`) e `lms-authnusers` (JWT *stateless* via RSA `rsa.public.key`).
2. **Processo ADD 3.0 completo (Passos 2 a 7) e Alternativas (`ARQSOFT 1.2`):**
   - Proposta estruturada em formato 6-partes dos cenários de qualidade provisórios `QA-AVAIL-01..04` e `QA-COMPAT-01..02`.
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
   - Vistas UML N3 (`VA_N3`, `VI_N3`, `VA_to_VI_N3`) de `lms-readers` e `lms-authnusers`, fluxo de eventos (`VA_N2_EventFlow` com `Publish API`/`Notify API`) e diagrama comparativo de alternativas (`ALT_TM04_Outbox`), todos em `drawio/` + PNG na notação das aulas e integrados em [`architectural-views.md`](../../ARQSOFT/system-to-be/architectural-views.md) (rascunhos PlantUML iniciais removidos).
5. **Atualização com as medições e o código atual (`2026-12-28`):**
   - `VA_N2_EventFlow` deixou de mostrar o `lms-lendings` e o início da RF2 como planeados, e ganhou os eventos que faltavam (`FeatureReleaseChanged`; `BookCopy*` consumido pelo `lms-lendings`).
   - Secção 3.6 do ADD: o que as medições da `#56` confirmaram, refutaram e mudaram no `TM-04`.
6. **Validação técnica efetuada:**
   - Todos os blocos JSON validados sintaticamente (`json.loads`).
   - Todos os links relativos entre documentação e código verificados (`0` links partidos).
   - Consistência cruzada validada entre matriz de eventos, esquemas JSON, `VA_N2_EventFlow`, vistas N3 e código real.

---

## 2. Tudo o que falta para concluir a `ISSUE-04` a 100%

A `ISSUE-04` (`#33`) **não pode ser fechada a 100% agora** porque depende de **2 sincronizações com issues ainda abertas do Gonçalo** (sem commits no repositório a `2026-12-28`):

| # | Marcador nos Docs | Issue Bloqueante | Responsável | O que falta exatamente | Motivo do bloqueio |
|---:|---|---|---|---|---|
| 1 | `TODO(#31)` | **`ISSUE-02` (`#31`)** — PO & Cenários *(dependência formal)* | **Gonçalo** *(Lead)* | Substituir os valores `[PROVISÓRIO]` dos cenários `QA-AVAIL-01..04` e `QA-COMPAT-01..02` na Secção 2 de `add-iteracao-2-avail-compat.md` pelos IDs e métricas oficiais acordados com o PO / equipa. | `C2` e o critério `1.2` de ARQSOFT exigem rastreabilidade das decisões ADD aos cenários de qualidade oficiais fechados na `ISSUE-02`. |
| 2 | `TODO(#34)` | **`ISSUE-05` (`#34`)** — RabbitMQ & Padrão Saga | **Gonçalo** | Confirmar/alinhar os nomes finais de *exchanges*, *routing keys*, filas duráveis, DLQs e convenção de nomes dos eventos de pedido, confirmação e cancelamento das Sagas (RF1–RF3) em `domain-events-catalog.md`, `add-iteracao-2-avail-compat.md` e `VA_N2_EventFlow`. | A `ISSUE-05` fixa a topologia RabbitMQ e o padrão comum das Sagas; fechar a `ISSUE-04` sem este alinhamento arrisca contradições entre documentação ADD e os contratos Pact (`ISSUE-12`). |
| 3 | ~~`TODO(#32)`~~ ✅ | **`ISSUE-03` (`#32`)** — ADD Iteração 1 / Vistas | **Rafael** | **Concluído (2026-12-27):** nomes de contentores, rotas do *gateway*, cenários transitados (Traefik/MongoDB/catálogo), formato dos *technical memos* e vistas UML N3 + `VA_N2_EventFlow` + `ALT_TM04_Outbox` alinhados com a Iteração 1. | — |

---

## 3. Como fechar os últimos ~5% assim que `#31` e `#34` avançarem

1. Atualizar a tabela da Secção 2 em [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) com os cenários definitivos da `ISSUE-02` e remover os marcadores `TODO(#31)`.
2. Alinhar *exchanges*, *routing keys* e nomes finais de eventos com a `ISSUE-05` em [`domain-events-catalog.md`](../../ARQSOFT/system-to-be/domain-events-catalog.md), [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) e [`VA_N2_EventFlow`](../../ARQSOFT/system-to-be/Vista%20Arquitetural/VA_N2_EventFlow.png), removendo `TODO(#34)`.
3. Marcar o estado dos documentos como `✅ Concluído (100%)` e fechar a issue `#33`.
