# ARQSOFT — Documentação Arquitetural do Projeto 2 (*Software Architecture Document*)

## 1. Enquadramento

### 1.1 Contexto e objetivo
No P1 o LMS ganhou fontes bibliográficas, notificações e políticas de empréstimo configuráveis, que continuam a valer. A organização prevê agora picos de procura ocasionais e quer que algumas capacidades escalem e evoluam de forma independente. Objetivo do P2 ([enunciado](../enunciado/ARQSOFT%202026-2027%20Project%202%20for%20Students.pdf)): *reengenharia do LMS para melhorar disponibilidade, desempenho, escalabilidade e elasticidade, preservando a funcionalidade e a configurabilidade existentes.*

### 1.2 Requisitos
- **Não funcionais**, ligados aos ASR do [`C2`](../enunciado/C2%20Architecturally%20Significant%20Requirements.pdf):
  - melhorar a disponibilidade (`ASR-AVAIL`);
  - +25% de desempenho acima de `Y` pedidos/período (`ASR-PERF`);
  - uso parcimonioso de *hardware*, com picos raros (`ASR-ELAST`);
  - clientes não afetados por mudanças na API (`ASR-COMPAT`);
  - estratégia SOA de API-led connectivity (`ASR-API-LED`).
- **Funcionais:**
  - RF1, consolidar um género;
  - RF2, fechar a filiação de um leitor;
  - RF3, perda de um exemplar.
- Detalhe e prioridades: [architectural-drivers.md](system-to-be/architectural-drivers.md).

### 1.3 Responsabilidades de ARQSOFT ([`C1`](../enunciado/C1%20Objectives%20and%20responsibilities.pdf))
- Identificar e priorizar os drivers e elicitar os cenários de qualidade com o PO.
- Desenhar, justificar, implementar e avaliar as decisões com ADD, incluindo o *deployment*.
- Testes de contrato orientados pelo consumidor e verificação dos fornecedores.
- Uma experiência delimitada por cada decisão avaliada, com baseline e solução alterada, e a interpretação arquitetural dos resultados (revendo o ADD).
- *"A rationale without implementation evidence is insufficient."*
- **Reutilização ODSOFT → ARQSOFT (`C1`):** versões, *commits* e autoria registados em [experimental-evaluation-design.md §4](evaluation/experimental-evaluation-design.md#4-registo-de-reutilização-odsoft--arqsoft-c1).

## 2. Mapa da documentação

```text
Projeto_2/docs/
├── enunciado/                          Enunciados, C1, C2 e grelhas (ARQSOFT e ODSOFT)
├── ARQSOFT/
│   ├── arqsoft-documentation.md        ÍNDICE MESTRE (este documento)
│   ├── system-as-is/
│   │   ├── system-as-is.md             Avaliação da arquitetura atual: gargalos, propagação de falhas, deployment
│   │   └── Vista Arquitetural/         VA N2 do ponto de partida (PNG + drawio/)
│   ├── system-to-be/
│   │   ├── architectural-drivers.md    RF1–RF3, ASR, cenários, restrições, prioridades
│   │   ├── quality-scenarios.md        Perguntas ao PO, pressupostos, prioridades e cenários de elasticidade (#31)
│   │   ├── architectural-patterns.md   Os 8 padrões: onde são decididos e onde estão no código
│   │   ├── architectural-views.md      Vistas 4+1 × níveis C4: que diagramas e porquê (modelo das aulas)
│   │   ├── Vista Lógica/ · Vista Arquitetural/ · Vista Implementação/ · Vista Fisica/ · Manifestação/ · Alternativas/
│   │   │                               PNG; fonte editável em drawio/ (abre no VP Online ou no draw.io)
│   │   ├── Vista Processos/            png/ + puml/ (Sagas por nível e estados; escrita com CQRS e réplicas)
│   │   ├── ADD/
│   │   │   ├── add-iteracao-1-perf-apiled.md    Iteração 1: ASR-PERF, ASR-API-LED; Strangler Fig, CQRS, Polyglot (Rafael)
│   │   │   ├── add-iteracao-2-avail-compat.md   Iteração 2: ASR-AVAIL, ASR-COMPAT; DB-per-Service, Outbox, Events (Daniel)
│   │   │   └── add-iteracao-3-elast-messaging-saga.md   Iteração 3: ASR-ELAST; Messaging, Saga (Gonçalo)
│   │   ├── domain-events-catalog.md    Eventos, esquemas JSON, routing keys
│   │   ├── functional-requirements/
│   │   │   ├── p1-capacidades.md                Capacidades do P1 preservadas: onde estão e o que mudou
│   │   │   ├── rf1-consolidacao-genero.md       RF1: Saga, decisões, testes e execução real (Rafael)
│   │   │   ├── rf2-encerramento-leitor.md       RF2: Saga fan-out/fan-in, decisões, testes e Pact (Daniel)
│   │   │   └── rf3-perda-exemplar.md            RF3: Saga em paralelo, decisões, testes e execução real (Gonçalo)
│   └── evaluation/
│       ├── experimental-evaluation-design.md   Experiências delimitadas por decisão (baseline vs. alterada)
│       ├── performance-experiments.md          EXP-PERF-01: P1 vs. P2 (1 inst. vs. >=2 réplicas) e QA-PERF-01..03 (Daniel, #54)
│       ├── availability-experiments.md         EXP-AVAIL-01..03: resultados e revisão das decisões (Rafael)
│       ├── elasticity-experiments.md           EXP-ELAST-01: resultados e revisão do TM-07 (Gonçalo, #55)
│       └── add-review.md                       Revisão das decisões com os resultados; diagramas vs. código (#58)
├── ODSOFT/                             Ver odsoft-documentation.md
└── PSOFT/                              Planeamento e guião da defesa (ensaio-defesa-arqsoft.md)
```

## 3. Síntese por critério da grelha

| Critério (peso) | Documentos | Responsáveis | Estado |
|---|---|---|---|
| **1.1** Alinhamento com o negócio e migração progressiva (0.4) | [system-as-is](system-as-is/system-as-is.md); Iteração 1, secção 1; Iteração 2, secção 1; Iteração 3, secção 1; [quality-scenarios](system-to-be/quality-scenarios.md) | Rafael (`#32`), Daniel (`#33`), Gonçalo (`#31`, `#34`) | 🟢 |
| **1.2** ADD, modelos visuais e alternativas (0.4) | [Iteração 1](system-to-be/ADD/add-iteracao-1-perf-apiled.md), [Iteração 2](system-to-be/ADD/add-iteracao-2-avail-compat.md), [Iteração 3](system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md), [vistas](system-to-be/architectural-views.md) | Rafael, Daniel, Gonçalo (Iteração 3, `#34`) | 🟢 |
| **1.3** Padrões de microserviços (0.4) | [architectural-patterns](system-to-be/architectural-patterns.md) | Rafael (Strangler, CQRS, Polyglot), Daniel (DB-per-Service, Outbox, Events), Gonçalo (Messaging, Saga) | 🟢 Oito padrões justificados |
| **2.1** Implementação fiel às decisões (0.3) | [architectural-patterns](system-to-be/architectural-patterns.md) | Rafael (`#35`), Daniel (`#37`), Gonçalo (`#39`) | 🟢 CQRS, Polyglot e Strangler implementados (`#35`); `lms-readers` e `lms-authnusers` (`#37`); `lms-lendings` completo, com as políticas do P1 (`#39`); [diagramas comparados com o código](evaluation/add-review.md#3-coerência-entre-diagramas-decisões-e-código); [capacidades do P1](system-to-be/functional-requirements/p1-capacidades.md) todas nos serviços |
| **2.2** Requisitos funcionais (0.3) | [RF1](system-to-be/functional-requirements/rf1-consolidacao-genero.md), [RF2](system-to-be/functional-requirements/rf2-encerramento-leitor.md), [RF3](system-to-be/functional-requirements/rf3-perda-exemplar.md) | Rafael (`#36`), Daniel (`#38`), Gonçalo (`#40`) | 🟢 RF1 · 🟢 RF2 ensaiada com os 4 serviços pelo *gateway*; [limites](system-to-be/functional-requirements/rf2-encerramento-leitor.md#6-limites-conhecidos) · 🟢 RF3 |
| **2.3** Validação por CDC (0.3) | [catálogo de eventos](system-to-be/domain-events-catalog.md) (§4), [cdc-contracts](../ODSOFT/pipelines/cdc-contracts.md) | Todos (`#41`, coord. Daniel) | 🟢 15 *pacts* (60 interações, 9 delas [REST](../ODSOFT/pipelines/cdc-contracts.md#32-contrato-rest-entre-lms-readers-e-lms-authnusers)) verificados na CI Jenkins e fora de `[PENDING]`, Cenário A aditivo provado, 3 falhas *breaking* arquivadas (1 a bloquear o *build* na etapa `Contracts`), recusa real no `can-i-deploy` e análise crítica |
| **2.4** Desempenho / carga vs. monólito (0.3) | [experimental-evaluation-design](evaluation/experimental-evaluation-design.md), [performance-experiments](evaluation/performance-experiments.md), [availability-experiments](evaluation/availability-experiments.md), [elasticity-experiments](evaluation/elasticity-experiments.md) | Daniel (`#54`), Gonçalo (`#55`), Rafael (`#56`) | 🟢 Tudo medido com o protocolo `v1.0-frozen`: carga e comparação com o P1 (`#54`) e elasticidade (`#55`) com 3 repetições, disponibilidade (`#56`) com 2 por cenário. Hipóteses refutadas, com a causa explicada: o ganho de 25 %, os tempos de escala e a réplica reposta em 30 s. Tudo num só computador, sem o servidor da `#45` |

## 4. Matriz de rastreabilidade

Os números dos *pacts* são os da [matriz de contratos](../ODSOFT/pipelines/cdc-contracts.md). Dois exemplos seguidos de ponta a ponta estão na [revisão, secção 4](evaluation/add-review.md#4-rastreabilidade-do-requisito-à-evidência).

| Driver e cenários | Decisão (ADD) | Padrões | Vistas | Implementação | *Pacts* | Evidência | Estado |
|---|---|---|---|---|---|---|---|
| `ASR-PERF` (`QA-PERF-01..03`) | [`TM-01`](system-to-be/ADD/add-iteracao-1-perf-apiled.md) CQRS no catálogo, `TM-02` MongoDB (Iteração 1) | CQRS, Polyglot Persistence | VA/VI N2, VF N2, VA/VI N3 `lms-books`, VP N2/N3 CreateBook, ALT_TM01 | [`catalogquery`](../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/catalogquery/) no `lms-books`, com os papéis *command* e *query* em réplicas separadas (`#35`) | 1, 2 | Testes de integração com MongoDB real e Pact; [`EXP-PERF-01`](evaluation/performance-experiments.md) (`#54`) com 3 repetições oficiais | 🟢 Implementado e medido: `QA-PERF-02` e `QA-PERF-03` cumpridos; `QA-PERF-01` **não**, porque o P1 responde mais depressa a 60 pedidos/s ([causas](evaluation/performance-experiments.md#4-revisão-crítica-das-decisões-add-tm-01tm-03)) |
| `ASR-API-LED` (`QA-API-01..03`) | [`TM-03`](system-to-be/ADD/add-iteracao-1-perf-apiled.md) camadas API-led e Strangler Fig (Iteração 1) | Strangler Fig | VL/VA N2, rotas do *gateway*, camadas API-led, ALT_TM03 | Traefik com rotas por prioridade ([`infra/gateway`](../../infra/gateway/), `#35`) e nos [ambientes](../../infra/environments/stack.yml) (`#43`); Process APIs com `202` | — | [Coleção Postman do P1](system-to-be/ADD/add-iteracao-1-perf-apiled.md#37-o-que-as-medições-disseram-destas-decisões) nos dois sistemas: 47 pedidos, 0 testes falhados no P2, 44 respostas equivalentes e 3 defeitos do P1 corrigidos | 🟢 Medido |
| `ASR-AVAIL` (`QA-AVAIL-01..04`) | [`TM-04`](system-to-be/ADD/add-iteracao-2-avail-compat.md) DB-per-Service + Outbox + idempotência + Traefik/MongoDB (Iteração 2) | DB-per-Service, Outbox, Domain Events | VA/VI/Manifestação N3 `lms-readers` e `lms-authnusers`, VA_N2_EventFlow, ALT_TM04 | `shared/outbox` e consumidores nos 4 serviços | 10, 11 (cópias locais) | [`EXP-AVAIL-01..03`](evaluation/availability-experiments.md) (`#56`); testes de Outbox e das Sagas RF1/RF2 | 🟢 Medido com o protocolo congelado, 30 execuções: cada falha fica no seu serviço e não se perdeu nenhuma escrita confirmada. Não cumpridos: réplica reposta em ≤ 30 s (29,8–36,0 s) e outros canais de notificação sem atraso (até 43 s). Falta o servidor da `#45` |
| `ASR-COMPAT` (`QA-COMPAT-01..02`) | [`TM-05`](system-to-be/ADD/add-iteracao-2-avail-compat.md) REST *non-breaking* + Tolerant Reader + CDC, `TM-06` contas (Iteração 2) | Domain Events | VA_N2_EventFlow, ALT_TM05 | Envelope versionado e *Tolerant Reader* nos 4 serviços; contratos na etapa `Contracts` e `can-i-deploy` antes de cada promoção (`#41`, `#44`) | Todos, incluindo o REST | `EXP-COMPAT-01`: [15 *pacts* e 60 interações verificados](../ODSOFT/pipelines/cdc-contracts.md) (Cenário A aditivo + 3 falhas *breaking* arquivadas: *payload* na CI, `routingKey` e REST); [recusa real](../ODSOFT/pipelines/promotion.md) do `lms-books-cd` #6, aceite no #8 depois de atualizado o fornecedor; coleção Postman do P1 sem testes falhados | 🟢 Medido |
| `ASR-ELAST` (`QA-ELAST-01..03`) | [`TM-07`](system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md) escala horizontal por serviço, `TM-08` Messaging (Iteração 3) | Messaging | VF N2, VA/VI/Manifestação N3 `lms-lendings`, ALT_TM07 | Serviços *stateless*, [`infra/scaling`](../../infra/scaling/) (`#57`) | — | [`EXP-ELAST-01`](evaluation/elasticity-experiments.md) (`#55`), 3 repetições oficiais | 🟡 Escala e liberta só o gargalo, sem oscilar; a subida (109 a 200 s) e a descida (89 a 164 s) falham os objetivos; [decisão revista](evaluation/add-review.md#21-tm-07--escala-horizontal-por-serviço) |
| RF1 | [`TM-09`](system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md#42-saga-padrão-comum-das-rf1-rf2-e-rf3): Saga coreografada, catálogo só muda na confirmação | Saga, Outbox, Domain Events | VP N1–N3 e estados RF1 | `GenreConsolidationService`, consumidores em `lms-books` e `lms-readers` | 1, 3, 4 | 17 testes + execução real ([RF1](system-to-be/functional-requirements/rf1-consolidacao-genero.md), secção 7) | 🟢 |
| RF2 | `TM-09`: Saga coreografada *fan-out/fan-in* (`#38`), JWT *stateless* (`D5`) | Saga, Outbox, Domain Events | VP N1–N3 e estados RF2 | `ReaderClosureSagaService` em `lms-readers` + `ReaderClosureService` em `lms-lendings` + `UserSagaEventConsumer` em `lms-authnusers` | 5, 6, 8, 9, 11 | 32 testes RF2/domínio nos 3 serviços (`22` em `lms-readers`, `2` em `lms-authnusers`, `8` em `lms-lendings`), contratos e ensaio com os 4 serviços pelo *gateway* ([RF2](system-to-be/functional-requirements/rf2-encerramento-leitor.md), secção 7) | 🟢 |
| RF3 | `TM-09`: Saga coreografada em paralelo (`#40`), empréstimo só fecha com as duas confirmações | Saga, Outbox, Domain Events | VP N1–N3 e estados RF3 | `BookCopyLossService` no `lms-lendings`; participantes em `lms-books` e `lms-readers` | 7, 8, 10, 11 | 26+ testes do serviço e execução real pelo *gateway* ([RF3](system-to-be/functional-requirements/rf3-perda-exemplar.md), secção 7) | 🟢 |
| Funcionalidade e configurabilidade do P1 (*"preserving existing functionality and configurability"*) | Cada capacidade no serviço dono dos dados (Iterações 1 a 3) | Strangler Fig, CQRS, Domain Events | VL/VA N2 | Fontes bibliográficas e estatísticas em `lms-books`, notificações em `lms-readers`, políticas em `lms-lendings` ([tabela](system-to-be/functional-requirements/p1-capacidades.md)) | 12 a 15 | Testes de cada serviço e coleção Postman do P1 | 🟢 |

As três Sagas mostram-se ao vivo com o [`saga-demo.py`](../../infra/environments/saga-demo.py), que lê o estado em cada serviço: conclusão, recusa (RF2) e cancelamento por falta de resposta.

## 5. Síntese entre iterações

Mesmo formato da secção 4 do *ADD Case Study LMS*: o que cada iteração decidiu e o que passa para a seguinte.

| Iteração | Decisão | Avaliação / transita |
|---|---|---|
| 1 — `ASR-PERF`, `ASR-API-LED` | `TM-01` CQRS no `lms-books`; `TM-02` MongoDB no lado *query*; `TM-03` camadas API-led lógicas com Strangler Fig no Traefik | Implementadas (`#35`) e [revistas](system-to-be/ADD/add-iteracao-1-perf-apiled.md#37-o-que-as-medições-disseram-destas-decisões) com o ensaio de carga e depois com a [medição oficial](evaluation/performance-experiments.md#4-revisão-crítica-das-decisões-add-tm-01tm-03): mantêm-se, mas o MongoDB não é mais rápido do que o PostgreSQL com os mesmos índices. Transitam: disponibilidade do *gateway* e do MongoDB e compatibilidade dos eventos de catálogo (Iteração 2); regras de escala do lado *query* (Iteração 3) |
| 2 — `ASR-AVAIL`, `ASR-COMPAT` | `TM-04` BD por serviço, Outbox e idempotência; `TM-05` REST *non-breaking*, Tolerant Reader e CDC; `TM-06` contas do leitor | Outbox e idempotência implementados e testados na RF1/RF2/RF3; CDC feito entre os 4 serviços, com Cenário A aditivo provado, 3 falhas *breaking* arquivadas e recusa real no `can-i-deploy`. Disponibilidade medida na campanha oficial (`#56`): nenhuma escrita confirmada perdida; o *gateway* e o consumo das filas foram revistos. Transitam: *gateway* replicado, escala e elasticidade (Iteração 3) |
| 3 — `ASR-ELAST` | `TM-07` escala horizontal por serviço com política declarativa; `TM-08` RabbitMQ com filas duráveis por serviço e assunto; `TM-09` padrão comum das Sagas, por coreografia | Implementadas. Medida a elasticidade (`#55`): num só *host* sem CPU livre, escalar piorou o serviço. [Revistas](evaluation/add-review.md#2-iteração-3-à-luz-dos-resultados) (`#58`): mantêm-se as três, com âmbito menor no `TM-07`. Alertas das DLQ feitos; casos de ordem dos eventos corrigidos; condição de CPU livre e limite global na política `1.1` (`#57`, por medir com carga nova); `open-in-view` desligado no `lms-authnusers` (`#37`, por medir). Por fazer: limite aos *logins* em espera e uma fila por canal de notificação |

## 6. Pendentes

- `#31`: respostas do PO. Até lá, os valores são [pressupostos do grupo](system-to-be/quality-scenarios.md).
- `#55`: repetir a elasticidade num *host* com folga de CPU (`#45`).
- `#58`: as três iterações estão [revistas](evaluation/add-review.md) com as medições oficiais e a parte do Daniel confirmada; faltam a confirmação do Rafael e do Gonçalo e o [ensaio da defesa](../PSOFT/ensaio-defesa-arqsoft.md).
