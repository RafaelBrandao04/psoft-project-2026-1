# ARQSOFT — Drivers arquiteturais do Projeto 2

Requisitos do [enunciado](../../enunciado/ARQSOFT%202026-2027%20Project%202%20for%20Students.pdf), ASR do [`C2`](../../enunciado/C2%20Architecturally%20Significant%20Requirements.pdf) e requisitos de desenho da [grelha](../../enunciado/ARQSOFT%202026-2027%20Evaluation%20Criteria.xlsx). Os cenários de qualidade estão especificados nas iterações ADD que os tratam; aqui fica o mapa.

> **Estado da elicitação com o PO (`#31`, Gonçalo):** ainda aberta. Os valores dos cenários são pressupostos do grupo, marcados `[PROVISÓRIO #31]`, alinhados com o [protocolo de medição](../../ODSOFT/measurement/measurement-protocol.md) (`Y = 40 req/s`, ensaio de pico a 60 req/s, 90% de leituras).

## 1. Requisitos funcionais

| RF | Enunciado | Serviços envolvidos | Responsável | Documento | Estado |
|---|---|---|---|---|---|
| RF1 | Consolidar um género redundante noutro, num só pedido, mantendo coerentes o catálogo e os interesses dos leitores | `lms-books`, `lms-readers` | Rafael (`#36`) | [rf1-consolidacao-genero.md](functional-requirements/rf1-consolidacao-genero.md) | ✅ Implementado e verificado |
| RF2 | Fechar a filiação de um leitor e desativar a conta, num só pedido, se não tiver empréstimos ativos | `lms-readers`, `lms-lendings`, `lms-authnusers` | Daniel (`#38`) | [rf2-encerramento-leitor.md](functional-requirements/rf2-encerramento-leitor.md) | 🟢 Implementado nos 3 serviços e ensaiado pelo *gateway*; falta confirmar os nomes (`#34`) |
| RF3 | Registar a perda de um exemplar de um empréstimo ativo: fechar o empréstimo, marcar o exemplar e bloquear o leitor | `lms-lendings`, `lms-books`, `lms-readers` | Gonçalo (`#40`) | [rf3-perda-exemplar.md](functional-requirements/rf3-perda-exemplar.md) | ✅ Implementado e verificado |

Os três atravessam serviços, por isso são Sagas coreografadas que cumprem as regras dadas nas aulas (ver o [planeamento](../../PSOFT/planeamento.md), Fase 1, ponto 5). As capacidades do P1 (fontes bibliográficas, notificações, políticas de empréstimo) mantêm-se, cada uma no serviço que a detém.

## 2. ASR (`C2`)

| ASR | Tipo | Requisito do enunciado | Prioridade (negócio, dificuldade) | Cenários | Iteração ADD |
|---|---|---|---|---|---|
| `ASR-PERF` | Atributo de qualidade | *"increase the performance by 25% when in high demand (>Y requests/period)"* | (H, H) | `QA-PERF-01..03` | [Iteração 1](ADD/add-iteracao-1-perf-apiled.md) (Rafael) |
| `ASR-API-LED` | Restrição | *"adhere to the company's SOA strategy of API-led connectivity"* | (H, M) | `QA-API-01..03` | [Iteração 1](ADD/add-iteracao-1-perf-apiled.md) (Rafael) |
| `ASR-AVAIL` | Atributo de qualidade | *"improve its availability"* | (H, M) | `QA-AVAIL-01..04` | [Iteração 2](ADD/add-iteracao-2-avail-compat.md) (Daniel) |
| `ASR-COMPAT` | Atributo de qualidade | *"clients should not be affected by the changes (if any) in the API, except in extreme cases"* | (H, M) | `QA-COMPAT-01..02` | [Iteração 2](ADD/add-iteracao-2-avail-compat.md) (Daniel) |
| `ASR-ELAST` | Atributo de qualidade | *"use hardware parsimoniously, according to the runtime demand"*; picos raros | (M, H) | por definir | Iteração 3 (`#34`, Gonçalo) |

A prioridade é a proposta do grupo, a confirmar em `#31`. `C2` lembra que nenhum ASR implica um ganho numérico universal: um resultado abaixo dos 25% é admissível se for medido e explicado (`C1`).

## 3. Restrições e requisitos de desenho

| Origem | Restrição |
|---|---|
| Enunciado / `C2` | SOA com API-led connectivity (`ASR-API-LED`). |
| Grelha (*Design requirements*) | Pelo menos 3 microserviços colaborantes; várias instâncias por serviço; padrões Strangler Fig, CQRS, Database-per-Service, Polyglot Persistence, Messaging por broker, Outbox, Domain Events e Saga (mapa em [architectural-patterns.md](architectural-patterns.md)). |
| Grelha (*Assessment notes*) | Justificar as escolhas e a migração progressiva, não replicar todas as funcionalidades. |
| `C1` | Uma justificação sem evidência de implementação é insuficiente; cada decisão avaliada precisa de uma experiência delimitada (baseline vs. solução alterada). |
| Ponto de partida | Os dois serviços fornecidos (Java 21, Spring Boot 3.2, PostgreSQL, RabbitMQ); Docker e Traefik no *deployment*. |
| Aulas | RabbitMQ como broker; IDs gerados no backend; intermediários sem lógica de negócio; Sagas por coreografia com `202`, `PENDING` e compensação por *timeout*. |
