# Revisão crítica das decisões ADD e coerência com o código

> **Issue:** [`#58`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/58) (`ISSUE-29`) · **Critérios:** ARQSOFT `1.2`, `2.1`, `2.4`
> **Secções 2 a 4:** Gonçalo Neto (`1260529`), em `2026-12-30` · **Secção 1:** aponta para as revisões de cada autor

O ADD só fecha quando as medições voltam às decisões. Este documento diz o que se mantém, o que muda e porquê, e confirma que os diagramas mostram o que está implementado.

**Conclusões**

- **As três decisões da Iteração 3 mantêm-se.** Nenhuma alternativa rejeitada passou a ser melhor com os dados.
- **O `TM-07` muda de âmbito:** serve para subidas de procura de vários minutos, em máquinas com CPU livre. Não absorve picos curtos.
- **A maior fragilidade não é o desempenho:** uma mensagem de compensação na DLQ deixa dados incoerentes, sem erro visível. Já há um script que o deteta; falta pô-lo a correr no servidor.
- **A vista física não correspondia ao *deployment*** em seis pontos, já corrigidos.

Os números da carga (`#54`) e da elasticidade (`#55`) vêm de medições oficiais com 3 repetições; os da disponibilidade (`#56`), de 30 execuções oficiais, duas por cenário. Todas seguiram o protocolo `v1.0-frozen`. Os contratos, a coleção do P1 e os ensaios das Sagas não são medições de desempenho: passam ou falham. Todas foram feitas em computadores do grupo, e não num servidor (`#45`).

## 1. Estado da revisão por decisão

| Decisão | Autor | Hipótese | O que se mediu | Decisão revista | Onde |
|---|---|---|---|---|---|
| `TM-01` CQRS, `TM-02` MongoDB | Rafael | Mais 25 % de débito ou menos 25 % no `p95` do que o P1 (`QA-PERF-01`) | **Refutada** com 3 repetições: débito igual e `p95` no pico 37 % maior do que no P1. Escritas isoladas do pico. Com 5 000 livros, o MongoDB empata com o PostgreSQL com os mesmos índices | **Mantidas** pelo isolamento e pela disponibilidade, e não pela rapidez; num projeto novo, começava-se pelo PostgreSQL | [performance-experiments, secção 4](performance-experiments.md#4-revisão-crítica-das-decisões-add-tm-01tm-03) |
| `TM-01`, `TM-03`, `TM-04` em falha | Rafael (`TM-01`, `TM-03`, `#56`) e Daniel (`TM-04`, Iteração 2) | `QA-AVAIL-01..04` | Campanha oficial: 0 escritas confirmadas perdidas nas 28 execuções (de 30) que comparam as bases de dados; cada falha contida no seu serviço. Réplica reposta em 29,8–36,0 s, para um limite de 30 s; canais de notificação entregues, mas atrasados até 43 s | **Mantidas**, com alterações: consumo sem BD nos 4 serviços, *snapshot*, *gateway* replicado e paragem ordenada; fica proposta uma fila por canal de notificação | [availability-experiments](availability-experiments.md#3-o-que-os-resultados-mudaram-na-arquitetura), [Iteração 2, secção 3.6](../system-to-be/ADD/add-iteracao-2-avail-compat.md#36-o-que-as-medições-da-56-disseram-destas-decisões) |
| `TM-03` API-led e Strangler Fig | Rafael | `QA-API-01..03` | Coleção do P1 (47 pedidos): 0 testes falhados no P2; uma regressão de formato encontrada e corrigida | **Mantida** | [Iteração 1, secção 3.7](../system-to-be/ADD/add-iteracao-1-perf-apiled.md#37-o-que-as-medições-disseram-destas-decisões) |
| `TM-05` compatibilidade, `TM-06` contas | Daniel | `QA-COMPAT-01..02` | Coleção do P1 sem testes falhados (`QA-COMPAT-01`) e cópia `reader_lendings` funcional; 60 interações Pact verificadas fora de `[PENDING]` (51 eventos + 9 REST de `TM-06`), Cenário A aditivo provado, 3 alterações *breaking* arquivadas (1 a bloquear a CI) e 1 recusa real no `can-i-deploy` (`QA-COMPAT-02`) | **Mantidas**, assumindo o acoplamento temporal do `TM-06` (`503 Retry-After` no registo/alteração de conta com `lms-authnusers` em baixo) e a janela de expiração do JWT após RF2 (`D5`) | [Iteração 2](../system-to-be/ADD/add-iteracao-2-avail-compat.md#34-alternativas-de-desenho-e-technical-memos-tm-04-tm-05-e-tm-06), [cdc-contracts](../../ODSOFT/pipelines/cdc-contracts.md) |
| `TM-07` elasticidade | Gonçalo | `QA-ELAST-01..03` | 1 confirmada, 2 refutadas no tempo | **Mantida, com âmbito menor** | Secção 2.1 |
| `TM-08` *messaging* | Gonçalo | Nenhum evento perdido; a ordem não importa | 0 perdidos; a ordem importava em 2 sítios, já corrigidos | **Mantida, com uma regra mais exigente** | Secção 2.2 |
| `TM-09` Sagas | Gonçalo | Estado final coerente nas três RF | Sucesso, recusa, prazo e confirmação tardia testados | **Mantida, com um risco por tratar** | Secção 2.3 |

## 2. Iteração 3 à luz dos resultados

### 2.1 `TM-07` — Escala horizontal por serviço

| Cenário | Pedido | Medido (r1 · r2 · r3) | Porque falhou |
|---|---|---|---|
| `QA-ELAST-01` | Réplicas saudáveis em ≤ 60 s | 109 · 200 · 165 s | Só o arranque são 66 a 161 s, conforme a CPU livre |
| `QA-ELAST-02` | De volta a 2 em ≤ 120 s | 89 · 164 · 131 s | O *cooldown* conta desde que as réplicas ficam prontas: se elas se atrasam, a descida também |
| `QA-ELAST-03` | Não escalar a 60 pedidos/s | 0 · 0 · 0 mudanças | Não falhou |

**As alternativas rejeitadas, revistas com os dados:**

| Alternativa | Resolvia o problema medido? |
|---|---|
| A7.1 Escala vertical | Não neste *host*: não havia CPU livre para dar. Num servidor com folga também não evitava o arranque: mudar os limites reinicia o contentor |
| A7.2 Capacidade fixa | **Em parte.** Serviu melhor o pico de 3 minutos, porque não gastou CPU a arrancar. Com 2 réplicas chegou aos 160 pedidos/s, quatro vezes o `Y` assumido, mas a 180 saturou em 2 das 3 repetições. Mantê-la em 4 réplicas de tudo não cabe na memória |
| A7.3 Kubernetes com HPA | Não: o tempo perdido é o da JVM, e esse seria igual |

**Decisão:** 2 réplicas fixas servem a procura prevista, e a escala automática fica para subidas longas. Os picos assumidos duram 15 minutos: demorar 165 s a reagir (mediana) gasta 18 % do pico, contra 92 % no teste de 3 minutos.

**Melhorias avaliadas:**

| Melhoria | Efeito esperado | Custo | Decisão |
|---|---|---|---|
| Contar as amostras de CPU baixa durante o *cooldown* | Tira a espera no fim do *cooldown*, cerca de 21 s | Uma alteração ao laço de escala | **Feita** (`#57`) e confirmada na campanha oficial; não chega para os 120 s |
| Contar o *cooldown* da descida a partir da decisão de subir | Pelos registos, descida em cerca de 47 · 90 · 89 s, dentro dos 120 | Menos proteção contra a oscilação; mantêm-se as 3 amostras seguidas | **Feita** na política `1.0` (`#57`), por medir |
| Não escalar sem CPU livre no *host* | Evita o caso em que escalar piorou o serviço | Ler a CPU do nó antes de decidir | **Feita** na política `1.0` (`#57`) e **corrigida na `1.1`:** na `C-SCALE` oficial recusou uma subida, feita antes da carga, que baixou o `p95` de 25,3 s para 0,9 s. Agora só trava a escala a meio do pico ([análise](../../ODSOFT/measurement/scaling-scripts.md#43-a-regra-da-cpu-do-host-falhou)) |
| Limite global de réplicas | Impede dois serviços no máximo ao mesmo tempo num *host* de 8 GB | Uma regra na política | **Feita**, com a anterior: 2 réplicas acima do mínimo no total |
| Terceira réplica permanente do `lms-authnusers` | Adia a saturação; não acelera a escala | Cerca de 420 MiB sempre ocupados | **Não fazer:** paga todos os dias um pico raro, contra o `ASR-ELAST` |
| Arranque mais curto (CDS ou imagem nativa) | Único caminho para os 60 s, mas ainda exige decidir mais depressa: a deteção gasta cerca de 40 s | Muda o *build* dos 4 serviços | **Adiar:** medir primeiro num servidor com folga (`#45`) |
| Limitar *logins* simultâneos e a espera pela BD | Recusa rápida em vez de uma fila de 30 s, que numa repetição esgotou a memória e derrubou uma réplica | Alguns pedidos recusados no pico | **Propor** ao `lms-authnusers`, como primeira melhoria |
| Profundidade das filas como gatilho | Vê a saturação que o `p95` esconde | Ler as métricas do *broker* | **Adiar:** nenhuma medição mostrou filas a crescer por falta de réplicas |

**O cenário também deve ser revisto.** Os 60 s são um pressuposto do grupo, definido antes de conhecer o arranque. Propomos ao PO (`#31`) 180 s para picos de 15 minutos: 2 das 3 repetições oficiais cumpriam-nos, e a terceira (200 s) mostra que também não estão garantidos sem CPU livre. O resultado medido continua registado como falha até haver resposta: não se muda a meta para passar.

### 2.2 `TM-08` — *Messaging* via RabbitMQ

- **O que se confirmou:** 0 eventos perdidos com o *broker* em baixo até 60 s (`QA-AVAIL-02`), e 16 720 eventos de empréstimo publicados sem repetições, com `p95` de 0,49 s na Outbox.
- **O que estava errado:** a regra "o consumidor não depende da ordem" estava escrita, mas não era cumprida em 2 consumidores. Testes com uma réplica nunca o mostrariam; só apareceu ao verificar os dados depois de uma campanha com 2.

  **A regra passa a ser:** comparar a versão *com a linha bloqueada*, e guardar o que chega antes do tempo em vez de o ignorar. O `lms-lendings` e o `lms-books` já a cumprem ([casos e correções](../system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md#41-messaging-via-rabbitmq)).
- **O que a `#56` ensinou:** "só consome quem consegue tratar". Com o PostgreSQL parado 230 s, o `lms-lendings` mandava eventos para a DLQ. Corrigido: ficam na fila e são tratados quando a BD volta ([ensaio](../system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md#41-messaging-via-rabbitmq)). Os quatro serviços fazem agora o mesmo.
- **Alternativas:** o Kafka (A8.2) daria ordem por partição e evitaria o primeiro problema. Não justifica a troca: a correção é local e o volume é baixo.

### 2.3 `TM-09` — Sagas por coreografia

- **O que se confirmou:** as três RF acabam num estado coerente em sucesso, recusa, prazo esgotado e confirmação tardia, e foram executadas pelo *gateway*.
- **O que falta:** se um cancelamento chegar à DLQ, a compensação não acontece. Os serviços tinham métricas da Outbox, mas nada as lia, e as DLQ só se viam na consola do RabbitMQ.
- **Decisão:** foi a primeira melhoria a fazer, porque protege dados, enquanto as outras só melhoram tempos. O [`messaging-check.sh`](../../../infra/environments/messaging-check.sh) avisa de mensagens nas DLQ e de eventos presos, e foi [ensaiado com falhas provocadas](../../ODSOFT/provisioning/environments.md#6-resultados). Falta tê-lo a correr em permanência (`#45`), e a compensação em si continua a precisar de reenvio manual.
- **Orquestração (A9.2):** daria um sítio único para ver Sagas presas, mas um alerta resolve o mesmo com menos. Mantém-se o critério de mudança do *memo*: mais de quatro serviços ou passos condicionais.

### 2.4 Melhorias por prioridade

| # | Melhoria | Protege | Responsável proposto |
|---:|---|---|---|
| 1 | Alertas para as DLQ e para a Outbox `FAILED` | Coerência dos dados | Gonçalo: script feito e ensaiado; falta a execução contínua no servidor (`#45`) |
| 2 | Devolução que chega antes do empréstimo, no `lms-books` | Coerência do inventário | Rafael: feito em `2026-12-30`, com testes de todas as ordens possíveis |
| 3 | "Só consome quem consegue tratar" nos serviços com PostgreSQL | Eventos fora da DLQ | Feito nos quatro serviços em `2026-12-30`: `lms-lendings` (Gonçalo), `lms-books` (Rafael), `lms-readers` e `lms-authnusers` (Daniel) |
| 4 | Condição de CPU livre, limite global e amostras no *cooldown* | Serviço no pico; `QA-ELAST-02` | Daniel (`#57`): amostras no *cooldown* feitas e medidas; limite global e *cooldown* desde a decisão feitos, por medir; condição de CPU corrigida na política `1.1` e reavaliada sobre os dados arquivados, sem carga nova |
| 5 | Repetir a elasticidade num servidor com folga | Conclusões da secção 2.1 | Gonçalo (`#45`, `#55`) |
| 6 | Limitar os *logins* em espera pela BD | O `lms-authnusers` em sobrecarga: evita a fila de 30 s e a falta de memória | Daniel: o *login* já não ocupa a ligação à BD durante o bcrypt (`#37`, `2027-01-01`), por medir; o limite de *logins* continua como proposta |
| 7 | Uma fila por canal de notificação no `lms-readers` | `QA-AVAIL-03`: um canal lento não atrasa os outros | Daniel; o [ensaio](../../ODSOFT/measurement/availability-campaign.md#34-um-canal-de-notificação-em-baixo) está pronto a repetir |

## 3. Coerência entre diagramas, decisões e código

Comparação feita em `2026-12-30`, sobre o *commit* `fe3eee9`.

| O que se comparou | Resultado |
|---|---|
| Filas e *routing keys*: `RabbitmqProperties` dos 4 serviços e o [catálogo, secção 2.1](../system-to-be/domain-events-catalog.md#21-topologia-rabbitmq-em-uso) | 15 filas e 35 *routing keys*, sem diferenças |
| Topologia do *broker* em execução e o catálogo | A `2026-12-30`, o Staging tinha 13 das 15 filas, porque as imagens eram anteriores às estatísticas. Repetido a `2027-01-01` na Produção: 15 filas e 51 ligações, **sem diferenças**, e DLQ vazias |
| [`policy.json`](../../../infra/scaling/policy.json) e o `TM-07` | Limiares, amostras, *cooldowns* e 2 a 4 réplicas iguais. O `autoscale-loop.sh`, sem `--step`, usava passo 1 e não o 2 da política (corrigido depois); as campanhas da `#55` usaram 2. A política evoluiu para `1.0` (`2027-01-01`, `5d1feaf`): mantém os limiares e acrescenta `max_extra_replicas`, `host_cpu_avg_pct_max` e `cooldown_from: decision` na descida. A `1.1` (`2027-01-02`, `1b7f2b7`) acrescenta `max_sample_age_s` e limita a regra da CPU do *host* ao laço automático (`host_cpu_modes`) |
| Classes citadas na documentação | Existem no código, salvo as referências ao P1 e ao código fornecido, identificadas como tal |
| Diagramas N3 e [tabelas de componentes](../system-to-be/ADD/add-iteracao-2-avail-compat.md#52-nível-3--lms-authnusers-va-n3-vi-n3-e-manifestação) da Iteração 2 (`lms-readers`, `lms-authnusers`), `VA_N2_EventFlow` e RF2 (`VP_*_CloseReader`) (`2027-01-02`, `650703e`) | Sem diferenças face às classes em `src/main/java` (incluindo `EventConsumption`, `ShutdownDrain`, `LibrarySnapshotRequestConsumer`, `AuthnUsersAccountClient` e `featureflags`) |
| Diagramas N2 e N3 da Iteração 3 e o `lms-lendings` | Sem diferenças |
| `VA_N2` e `VI_N2` e o lado *query* do `lms-books` (`2027-01-01`) | **Uma diferença, corrigida:** faltava a `Publish API` que ele usa para pedir os *snapshots*. Os N3 e o `VA_N2_EventFlow` já a tinham |
| [`VF_N2`](../system-to-be/architectural-views.md#5-vista-física-vf) e o [`stack.yml`](../../../infra/environments/stack.yml) | **Seis diferenças, corrigidas** (abaixo) |

| A `VF_N2` mostrava | O *deployment* tem |
|---|---|
| Um Traefik em HTTPS, nas portas 80/443 | 2 réplicas, em HTTP, numa porta por ambiente (8300 e 8400) |
| Só o `lms-books-query` a variar | Qualquer serviço sem estado, de 2 a 4. Nas medições foi o `lms-authnusers` que escalou |
| O monólito e a sua H2 | Não faz parte do Staging nem da Produção: só corre em desenvolvimento, com o [`dev-up.sh`](../../../infra/dev-up.sh) |
| Uma única rede interna | A rede `edge`, a do *broker* e uma por BD |
| O volume das fotografias ligado ao lado *query* | Só o *command* o monta; o `lms-readers` tem outro |
| Nenhuma ligação entre `lms-readers` e `lms-authnusers` | A chamada HTTP do registo de contas (`TM-06`) |

**Falta HTTPS.** O *login* e os JWT passam em claro até ao *gateway*. É aceitável num computador local e não o é num servidor: deve ser resolvido com a `#45`.

## 4. Rastreabilidade: do requisito à evidência

A matriz completa está no [índice, secção 4](../arqsoft-documentation.md#4-matriz-de-rastreabilidade). Um exemplo de cada tipo, seguido de ponta a ponta:

| Passo | `ASR-ELAST` | RF3 — Perda de exemplar |
|---|---|---|
| Requisito | *"use hardware parsimoniously, according to the runtime demand"* | [Registar a perda](../system-to-be/architectural-drivers.md) de um exemplar emprestado |
| Cenário | [`QA-ELAST-01..03`](../system-to-be/quality-scenarios.md#4-cenários-de-elasticidade-asr-elast) | [Regras e casos da RF3](../system-to-be/functional-requirements/rf3-perda-exemplar.md) |
| Alternativas e decisão | A7.1 a A7.4 → [`TM-07`](../system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md#34-alternativas-e-technical-memos) | A9.1 a A9.4 → [`TM-09`](../system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md#34-alternativas-e-technical-memos) |
| Vistas | `ALT_TM07`, `VF_N2` | `ALT_TM09`, `VP_N1`–`N3` e estados |
| Código | [`policy.json`](../../../infra/scaling/policy.json), [`autoscale-loop.sh`](../../../infra/scaling/autoscale-loop.sh), [`stack.yml`](../../../infra/environments/stack.yml) | `BookCopyLossService`, `LendingSagaEventsConsumer`, `BookCopyLossTimeoutScheduler` |
| Contratos | Não altera nenhum | *Pacts* 7, 8, 10 e 11 da [matriz](../../ODSOFT/pipelines/cdc-contracts.md) |
| Evidência | [Campanha `C-ELAST`](../../../campaigns/elasticity/results/20261231-103713_c-elast/campaign-summary.md) | [Testes e execução real](../system-to-be/functional-requirements/rf3-perda-exemplar.md) |
| Conclusão | Mantida, com âmbito menor (secção 2.1) | Cumprida; o alerta das DLQ existe, mas o reenvio é manual (secção 2.3) |

## 5. Por fechar

- [x] `TM-01` e `TM-02` com a medição oficial de carga (`#54`, Daniel).
- [x] Confirmação do Rafael, autor das duas decisões ([Iteração 1, secção 3.7](../system-to-be/ADD/add-iteracao-1-perf-apiled.md#37-o-que-as-medições-disseram-destas-decisões)).
- [x] `QA-AVAIL-03`: [medido](availability-experiments.md#4-revisão-das-hipóteses-do-add) a `2026-12-30` e repetido na campanha oficial (Rafael). Cumprido, exceto no atraso dos outros canais (melhoria 7 da secção 2.4).
- [ ] Resposta do PO à proposta para o `QA-ELAST-01` (`#31`).
- [x] Revisão cruzada (Daniel, `2027-01-02`): confirmadas as linhas de `TM-04`, `TM-05`, `TM-06`, `EXP-PERF-01` (`#54`) e a coerência dos diagramas da Iteração 2 e da RF2 com o código (`650703e`).
- [ ] Revisão cruzada (Rafael e Gonçalo) e [ensaio da defesa](../../PSOFT/ensaio-defesa-arqsoft.md) com os três.
