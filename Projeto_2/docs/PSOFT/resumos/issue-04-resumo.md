# Resumo da `ISSUE-04` (`#33`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-04` ([#33](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/33)) — `[ARQSOFT] ADD Iteração 2: Disponibilidade, Compatibilidade, Database-per-Service, Outbox e Domain Events`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Data de atualização:** `2027-01-01`  
> **Progresso atual:** ✅ **Concluído (100%)** — cenários com os valores fechados na `#31` e decisões revistas com os resultados oficiais. A issue `#33` pode ser fechada.

---

## 1. Tudo o que foi feito

### Ficheiros produzidos / atualizados

| Ficheiro | Conteúdo |
|---|---|
| [`add-iteracao-2-avail-compat.md`](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) | Documento principal da Iteração 2 de ADD 3.0 (`ASR-AVAIL`, `ASR-COMPAT`, análise P1 vs. P2, Technical Memos `TM-04`, `TM-05` e `TM-06` no formato das aulas, cobertura dos cenários transitados da Iteração 1 — Traefik, MongoDB e eventos de catálogo — e 3 padrões obrigatórios). |
| [`domain-events-catalog.md`](../../ARQSOFT/system-to-be/domain-events-catalog.md) | Envelope canónico JSON, regras de entrega/idempotência/*Tolerant Reader*, matriz produtor → evento → consumidor e esquemas JSON (atualizado também com os eventos reais de CQRS do `lms-books`). |
| Vistas N3, fluxo de eventos e alternativas (`drawio/` + PNG) | [`VA_N3_Readers`](../../ARQSOFT/system-to-be/Vista%20Arquitetural/VA_N3_Readers.png), [`VI_N3_Readers`](../../ARQSOFT/system-to-be/Vista%20Implementação/VI_N3_Readers.png), [`VA_to_VI_N3_Readers`](../../ARQSOFT/system-to-be/Manifestação/VA_to_VI_N3_Readers.png), [`VA_N3_Users`](../../ARQSOFT/system-to-be/Vista%20Arquitetural/VA_N3_Users.png), [`VI_N3_Users`](../../ARQSOFT/system-to-be/Vista%20Implementação/VI_N3_Users.png), [`VA_to_VI_N3_Users`](../../ARQSOFT/system-to-be/Manifestação/VA_to_VI_N3_Users.png), [`VA_N2_EventFlow`](../../ARQSOFT/system-to-be/Vista%20Arquitetural/VA_N2_EventFlow.png), [`ALT_TM04_Outbox`](../../ARQSOFT/system-to-be/Alternativas/ALT_TM04_Outbox.png) e [`ALT_TM05_CDC`](../../ARQSOFT/system-to-be/Alternativas/ALT_TM05_CDC.png), integrados em [`architectural-views.md`](../../ARQSOFT/system-to-be/architectural-views.md). |
| [`arqsoft-documentation.md`](../../ARQSOFT/arqsoft-documentation.md) | Índice mestre da documentação ARQSOFT (pendente de `#33` resolvido). |

### Detalhe das entregas concluídas (por critério da Grelha P2)

1. **Alinhamento de Negócio e Análise P1 vs. P2 (`ARQSOFT 1.1`):**
   - Diagnóstico dos 5 vetores reais de propagação de falhas e acoplamento encontrados no código de `Projeto_1/` e `Projeto_2/services/` (`ReaderDetails` com `@OneToOne Reader` e `@ManyToMany Genre`; `ReaderController` com `UserService`, `LendingService` e `ApiNinjasService`; `LendingNotificationListener` *in-process* sem durabilidade; *dual-write* e `AnonymousQueue` em `lms-books`; falta de AMQP/Actuator/Outbox em `lms-authnusers`).
   - Delimitação justificada do âmbito de `lms-readers` (preservando Notificações P1 em *setup time* com replicação local de `email`/`fullName` e *timeout* + *graceful fallback* em `ApiNinjasService`) e `lms-authnusers` (JWT *stateless* via RSA `rsa.public.key`).
2. **Processo ADD 3.0 completo (Passos 2 a 7) e Alternativas (`ARQSOFT 1.2`):**
   - Proposta estruturada em formato 6-partes dos cenários de qualidade `QA-AVAIL-01..04` e `QA-COMPAT-01..02`.
   - Mapeamento explícito das **Táticas SEI** para `ASR-AVAIL` e `ASR-COMPAT`.
   - **Technical Memo `TM-04` (`ASR-AVAIL`):** comparação fundamentada de 4 alternativas (`A4.1` HTTP+2PC, `A4.2` *dual-write* direto, `A4.3` Debezium/CDC vs. **`A4.4` selecionada:** `Database-per-Service` + RabbitMQ durável + Transactional Outbox com `FOR UPDATE SKIP LOCKED` e *retry* limitado + consumidores idempotentes), com compromissos e limites.
   - **Technical Memo `TM-05` (`ASR-COMPAT`):** comparação fundamentada de 4 alternativas (`A5.1` reescrita *breaking*, `A5.2` apenas E2E, `A5.3` Schema Registry isolado vs. **`A5.4` selecionada:** API REST P1 preservada + novos endpoints `202 Accepted` para Sagas + *Expand-and-Contract* + *Tolerant Reader* + CDC Pact Broker), com compromissos e limites.
   - **Technical Memo `TM-06` (`ASR-COMPAT` / `ASR-AVAIL`):** como criar e alterar a conta de acesso do leitor. Selecionada a chamada HTTP com *timeout* a `lms-authnusers`; compromisso assumido: sem esse serviço não há novos registos (`503`), mas as leituras continuam.
   - **Passo 7 (Plano de Verificação Experimental — `C1`):** rastreabilidade direta das decisões para implementação e provas em `ISSUE-08`, `ISSUE-09`, `ISSUE-12` e `ISSUE-27`.
3. **Especificação Crítica dos 3 Padrões Obrigatórios (`ARQSOFT 1.3`):**
   - **Database-per-Service:** mapa de propriedade de dados dos 4 serviços, regra de partilha da BD lógica pelas réplicas do mesmo serviço (evitando *split-brain* como acontecia com o `replicas: 2` de Postgres no ficheiro *starter* antigo) e limitações/compromissos.
   - **Transactional Outbox:** esquema SQL DDL de `outbox_events`, algoritmo do relay multi-réplica (`FOR UPDATE SKIP LOCKED`, *publisher confirms*, *backoff* exponencial, `maxRetries = 5` só para recusas do broker, escalonamento em `FAILED`, broker inacessível sem gastar tentativas, expurgo diário) e cumprimento das regras #7 e #10 das Sagas.
   - **Domain Events:** envelope canónico com `UUID` gerado no backend (regra #9), entrega *at-least-once*, esquema SQL DDL de `processed_events` (idempotência — regra #8), política *Tolerant Reader* e catálogo completo com esquemas JSON (incluindo `ReaderMembershipClosed` no fecho da Saga RF2 e compensações das 3 Sagas).
4. **Modelos Visuais (`ARQSOFT 1.2`):**
   - Vistas UML N3 (`VA_N3`, `VI_N3`, `VA_to_VI_N3`) de `lms-readers` e `lms-authnusers`, fluxo de eventos (`VA_N2_EventFlow` com `Publish API`/`Notify API`) e diagramas comparativos de alternativas (`ALT_TM04_Outbox` e `ALT_TM05_CDC`), todos em `drawio/` + PNG na notação das aulas e integrados em [`architectural-views.md`](../../ARQSOFT/system-to-be/architectural-views.md) (rascunhos PlantUML iniciais removidos).
5. **Atualização com as medições, evidências e o código final (`2026-12-28` → `2027-01-01`):**
   - `VA_N2_EventFlow` deixou de mostrar o `lms-lendings` e o início da RF2 como planeados, e ganhou os eventos que faltavam (`FeatureReleaseChanged`; `BookCopy*` consumido pelo `lms-lendings`).
   - `VI_N3_Readers` e `VI_N3_Users` (`.drawio` + `.png`) e as tabelas de classes N3 (`§5.1`, `§5.2`) atualizadas para refletir RF2, *feature flags*, `ShutdownDrain` e a ligação `Services → Repositories` (alinhadas com `VI_N3_Lendings`).
   - Cenários `QA-AVAIL-01..04` e `QA-COMPAT-01..02` revistos para separar expectativas de negócio de escolhas de implementação (`C2`).
   - Esquemas JSON de empréstimos (`§3.2`) e tabela de contratos (`§4`, 15 *pacts* / 60 interações incluindo REST) alinhados com o código real e com `cdc-contracts.md`.
   - Secção 3.6 do ADD atualizada com a campanha oficial (`#56`, `v1.0-frozen`) e com o registo do ensaio de `EventConsumption` (BD parada 201,2 s) e `ShutdownDrain` em [`readers-users-db-down-and-shutdown.txt`](../../ODSOFT/provisioning/evidence/readers-users-db-down-and-shutdown.txt).
6. **Validação técnica efetuada:**
   - Todos os blocos JSON validados sintaticamente (`json.loads`).
   - Todos os links relativos entre documentação e código verificados (`0` links partidos).
   - Consistência cruzada validada entre matriz de eventos, esquemas JSON, `VA_N2_EventFlow`, vistas N3 e código real.

---

## 2. Dependências resolvidas

| Issue | Responsável | O que faltava | Como ficou |
|---|---|---|---|
| **`ISSUE-02` (`#31`)** — PO e cenários | Gonçalo | Trocar os valores provisórios de `QA-AVAIL-01..04` e `QA-COMPAT-01..02` pelos da equipa | Feito: a Iteração 2 já não tem `TODO(#31)` nem `[PROVISÓRIO]`. Os valores são pressupostos do grupo, porque não há respostas do PO registadas |
| **`ISSUE-05` (`#34`)** — RabbitMQ e Saga | Gonçalo | Confirmar nomes de eventos e filas | Feito: as 35 *routing keys* iguais nos 4 serviços e no *broker* da Produção ([catálogo, secção 2.1](../../ARQSOFT/system-to-be/domain-events-catalog.md#21-topologia-rabbitmq-em-uso)). Se algum nome mudar, o catálogo tem de acompanhar |
| **`ISSUE-03` (`#32`)** — ADD Iteração 1 | Rafael | Alinhar contentores, rotas, formato dos *technical memos* e vistas | Feito em `2026-12-27` |
| **`ISSUE-27` (`#56`)** — campanha de disponibilidade | Rafael | Confrontar o `TM-04` com medições | Feito: a [secção 3.6 da Iteração 2](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) usa a campanha oficial (`v1.0-frozen`) |
