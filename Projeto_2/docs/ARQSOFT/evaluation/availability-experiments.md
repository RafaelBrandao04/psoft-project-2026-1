# Experiências de disponibilidade (`EXP-AVAIL-01..03`): interpretação arquitetural

> **Issue:** [`#56`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/56) (`ISSUE-27`) · **Autor:** Rafael Brandão (`1220879`) · **Critério:** ARQSOFT `2.4` (`ASR-AVAIL`)
> **Desenho:** [experimental-evaluation-design](experimental-evaluation-design.md) · **Decisões avaliadas:** `TM-04` ([Iteração 2](../system-to-be/ADD/add-iteracao-2-avail-compat.md)), `TM-01`, `TM-02` e `TM-03` ([Iteração 1](../system-to-be/ADD/add-iteracao-1-perf-apiled.md))

Os dados são os da campanha `C-AVAIL` de ODSOFT, com a mesma autoria. O método, os números por repetição e os limites estão em [availability-campaign](../../ODSOFT/measurement/availability-campaign.md), e os dados brutos em [`campaigns/availability/results/`](../../../campaigns/availability/results/campaign-summary.md). Este documento responde às perguntas do desenho experimental: o que os resultados dizem das decisões.

## 1. Até onde se propaga cada falha

Campanha oficial (`2027-01-01`, `v1.0-frozen`), com os quatro serviços, 2 réplicas de cada um e 2 do *gateway*. Pedidos falhados por operação desde a falha até à recuperação (r1 · r2); "—" quer dizer nenhum em ambas:

| Falha | Leituras do catálogo | Criação de livros | Leitores | *Login* | Empréstimos | Decisão que contém a falha |
|---|---:|---:|---:|---:|---:|---|
| 1 de 2 réplicas do `lms-books` *query* | — | — | — | — | — | Redundância ativa (`TM-04`) |
| 1 de 2 réplicas do `lms-books` *command* | — | 1 · 0 | — | — | — | Redundância ativa (`TM-04`) |
| 1 de 2 réplicas do `lms-readers` | — | — | 1 · 0 | — | — | Redundância ativa (`TM-04`) |
| 1 de 2 réplicas do `lms-lendings` | — | — | — | — | 1 · 1 | Redundância ativa (`TM-04`) |
| 1 de 2 réplicas do Traefik | 1 · 1 | — | — | — | — | *Gateway* replicado (`TM-03`, Iteração 3) |
| RabbitMQ | — | — | — | — | — | Outbox e filas duráveis (`TM-04`) |
| `lms-authnusers` (todas as réplicas) | — | — | — | 99 · 97 % | — | JWT *stateless* (`TM-04`) |
| `lms-lendings` (todas as réplicas) | — | — | — | — | 92 · 92 % | BD por serviço e Sagas coreografadas (`TM-04`) |
| PostgreSQL do `lms-books` | — | 100 · 75 % | — | — | — | CQRS e BD por serviço (`TM-01`, `TM-04`) |
| MongoDB | 96 · 96 % | — | — | — | — | CQRS e BD por serviço (`TM-01`, `TM-02`, `TM-04`) |

Cada falha fica no serviço ou no papel a que pertence, e em nenhuma se perderam dados confirmados. **As duas últimas linhas são a melhor medida do que o CQRS dá:** cada lado do `lms-books` continua a funcionar sem a base de dados do outro. Na campanha preliminar, com um só Traefik, a queda do *gateway* parava tudo durante 8,5–8,8 s. No P1, um só processo e uma só BD, a coluna afetada seria sempre todas (análise estrutural da [Iteração 2](../system-to-be/ADD/add-iteracao-2-avail-compat.md), secção 1; o P1 não foi medido nesta campanha).

## 2. Respostas às perguntas do desenho experimental

### `EXP-AVAIL-01`: a redundância ativa contém a falha de uma réplica? O JWT *stateless* contém a do `lms-authnusers`?

| | Leituras do catálogo falhadas |
|---|---:|
| 1 réplica | 73,0 % · 76,4 % |
| 2 réplicas, *gateway* com a configuração inicial | 7,0 % · 8,8 % |
| 2 réplicas, *dial timeout* curto e repetição das leituras | 0 % · 0 % |

- **A redundância é necessária, mas não chega.** Reduz o impacto cerca de dez vezes e mesmo assim falha o limite de 1 % do `QA-AVAIL-01`. O que faltava era uma decisão no conector entre o *gateway* e as réplicas: quanto tempo esperar por uma réplica que não responde e se o pedido pode ser repetido.
- **O CQRS ajuda aqui de uma forma que o `TM-01` não previa:** como as leituras têm rotas próprias, a repetição aplica-se só a elas. Repetir uma escrita podia duplicá-la.
- **Na campanha oficial confirma-se:** no máximo um pedido falhado por execução. É o que chega antes de o Traefik reparar na falha, e só se nota onde não há repetição: nas escritas e, até essa altura, nas leituras do `lms-readers`. Com 50 leituras por segundo, estas falhavam 2,5–4,3 %; com até 4 tentativas, 0,08–0,40 % ([ensaio](../../ODSOFT/provisioning/evidence/readers-retry.txt)).
- **Repor a réplica demora 29,8 a 36,0 s, e não os 30 s do `QA-AVAIL-01`.** O limite de 1 CPU por réplica, que protege os outros serviços, duplica o arranque da JVM. É um conflito entre `ASR-AVAIL` e `ASR-ELAST`. O tempo só conta se a segunda réplica falhar também nesse intervalo, por isso **mantemos o limite de CPU** e aceitamos falhar a medida por segundos.
- **O JWT *stateless* cumpre o que o `TM-04` promete:** com o `lms-authnusers` todo em baixo, 0 falhas no catálogo, nas escritas e nos leitores. O custo é o conhecido: um *token* não pode ser revogado antes de expirar.

### `EXP-AVAIL-02`: a Outbox garante 0 eventos perdidos quando o broker falha?

| RabbitMQ em baixo cerca de 55 s | `lms-books` fornecido (*dual write*) | Com Outbox |
|---|---:|---:|
| Escritas confirmadas enquanto o broker está em baixo | 1 de 52 · 1 de 52 | todas (0 falhas) |
| Escritas falhadas | 30 · 31 | 0 · 0 |
| Falhadas para o cliente, mas gravadas | 10 · 10 | 0 · 0 |
| Eventos perdidos | 0 · 0 | 0 · 0 |
| Reconciliação depois de o broker voltar | — | 0,7 s · 2,0 s (limite 15 s) |

- **Sim, e o ganho é diferente do que esperávamos.** A hipótese era que o *dual write* perdesse eventos em silêncio. O que se mediu foi pior para o utilizador: a publicação bloqueia à espera do broker, cada pedido segura uma ligação à BD e, esgotadas as 10 do *pool*, o serviço pára. **O broker era uma dependência síncrona escondida.** A Outbox retira-o do caminho do pedido.
- A perda silenciosa continua a ser possível no *dual write* se o processo morrer entre o *commit* e a publicação. Este ensaio não a provocou.
- **Publicações duplicadas:** as duas réplicas *command* partilham a tabela com `FOR UPDATE SKIP LOCKED`. Não houve escritas perdidas nem livros desatualizados, mas não contámos entregas repetidas no broker. Se existirem, a regra de versões e a tabela `processed_events` anulam-nas.
- **Campanha oficial:** 0 pedidos falhados em 1 551 e reconciliação em 3,7 · 11,0 s. Mais lenta do que na preliminar, mas dentro dos 15 s.
- **A Saga RF1 aguentou a falha:** o pedido foi aceite com `202` sem broker e terminou `COMPLETED`. O limite está próximo: o *timeout* da Saga é de 60 s, por isso uma queda mais longa acaba em compensação e não em perda.

- **Uma Saga também aguenta a falta de um participante.** Com o `lms-lendings` todo em baixo, a RF2 (pedida já sem ele) e a RF3 (aceite por ele instantes antes) esperaram nas filas e terminaram 0,3 a 0,8 s depois de ele voltar, aplicadas em todos os serviços. É a vantagem da coreografia com filas duráveis: ninguém coordena a retoma.

### `EXP-AVAIL-03`: a falha do MongoDB fica contida? Quanto demora a reconstrução?

| Campanha oficial | Volta com os dados | Volta vazio |
|---|---:|---:|
| Falhas fora das leituras do catálogo | 0 · 0 | 0 · 0 |
| Modelo completo, depois do MongoDB | 9,6 s · 10,7 s | 36,3 s · 28,7 s |
| Livros no catálogo | 8 561 · 8 712 | 8 863 · 9 040 |
| Livros perdidos ou desatualizados no fim | 0 · 0 | 0 · 0 |
| Intervenção manual | não | não |

- **A falha fica contida e a recuperação é automática.** Confirma a decisão de tratar o modelo de leitura como descartável.
- **O tempo de reconstrução cresce com o catálogo**, porque o *snapshot* republica tudo. Anda a 240–320 livros por segundo: 21,9 · 30,6 s com cerca de 6 000 livros (preliminar) e 36,3 · 28,7 s com cerca de 9 000. Por isso o `QA-AVAIL-04` passou a [fixar o tempo só para um catálogo de 10 livros](../system-to-be/quality-scenarios.md#5-todos-os-cenários).
- **Durante a reconstrução o modelo está incompleto e responde `404`** (16 · 49 leituras na preliminar, 52 · 18 na oficial). É a consistência eventual do CQRS numa forma que o utilizador interpreta mal: "o livro não existe" em vez de "volte daqui a pouco".

## 3. O que os resultados mudaram na arquitetura

| Decisão | O que se mediu | Alteração |
|---|---|---|
| `TM-01`/`TM-04`: réplicas *query* como consumidores concorrentes de uma fila | Uma réplica sem MongoDB tirava eventos à réplica saudável e mandava-os para a DLQ: 3 · 7 livros confirmados fora do catálogo, com 0 pedidos falhados | A réplica só consome enquanto chega ao seu MongoDB; numa falha técnica de acesso o evento volta à fila e não vai para a DLQ |
| `TM-01`: *snapshot* pela mesma Outbox que os eventos normais | Um evento novo chegou a esperar 78 s atrás do *snapshot*, mais do que os 60 s do *timeout* da Saga RF1 | *Snapshot* por páginas e *relay* contínuo com confirmação por lote: espera máxima de 1,1 s |
| `TM-03`: *gateway* com rotas descobertas a partir das réplicas | Sem réplicas a rota desaparece: `404`, ou o monólito a responder com dados antigos | Rota de recurso que responde `503`: o Strangler Fig não pode ter o monólito como alternativa para um serviço já migrado |
| `TM-03`: valores por omissão do *gateway* | 7,0 % · 8,8 % de erros com 2 réplicas | *Dial timeout* de 500 ms e repetição só das leituras |

A primeira é a mais importante para o desenho: **competing consumers supõe que todos os consumidores são equivalentes.** Quando um deles perde a sua BD, deixa de o ser, e uma falha local torna-se perda de dados para todos. O mesmo pode acontecer a qualquer serviço que consuma de uma fila partilhada, incluindo o `lms-lendings`. Por isso a regra foi aplicada aos quatro. Na campanha oficial, a queda do PostgreSQL do `lms-books` não mandou nenhum evento para a DLQ.

## 4. Revisão das hipóteses do ADD

| Hipótese | Resultado |
|---|---|
| `QA-AVAIL-01`: ≤ 1 % de erros e réplica reposta em ≤ 30 s | **Refutada** com a configuração inicial; depois das alterações, **confirmada nas leituras e no total** (0 a 0,24 % em 8 execuções oficiais), **não garantida nas escritas**, que não se repetem (1 falha em 36 a 59 pedidos), e **não cumprida por pouco** no tempo de reposição (29,8–36,0 s) |
| `QA-AVAIL-02`: 0 eventos perdidos com o broker em baixo ≤ 60 s, reconciliação ≤ 15 s | **Confirmada**, também com o `lms-lendings` em baixo |
| `QA-AVAIL-03`: isolamento dos canais de notificação | **Confirmada** nos empréstimos (0 falhas, mesma latência) e na entrega dos outros canais; **refutada no tempo**: com o servidor de email sem responder, SMS e *webhook* atrasam-se até 43 s na campanha oficial e 52 s na preliminar ([medição](../../ODSOFT/measurement/availability-campaign.md#34-um-canal-de-notificação-em-baixo)) |
| `QA-AVAIL-04`: falha do MongoDB contida, 0 dados perdidos | **Confirmada** na contenção e nos dados; **parcial** no tempo de reconstrução, que depende do tamanho do catálogo |
| `QA-AVAIL-04`: Traefik *stateless* reposto pelo orquestrador | **Insuficiente com uma instância** (8,5–8,8 s de paragem total); **confirmada com duas**: 1 pedido falhado, réplica reposta em 11,2 s |

**Compromissos que ficam assumidos:**
- **Mais componentes, mais formas de falhar.** O P2 tem *gateway*, broker e MongoDB que o P1 não tinha. Só compensa porque a falha de cada um fica contida; no *gateway*, isso exigiu uma segunda instância.
- **Recuperar depressa ou recuperar barato.** Um *replica set* do MongoDB evitaria a paragem das leituras, mas custa memória permanente (`ASR-ELAST`) para uma falha rara. Com a reconstrução automática medida, mantém-se a decisão do `TM-04`.
- **Disponibilidade ou consistência:** a escrita continua a ser aceite com o broker ou o MongoDB em baixo, e o catálogo de leitura fica atrasado até recuperar.

## 5. Transita

- Traefik com ≥ 2 instâncias: feito e medido na campanha oficial. Falta medir pela porta publicada, no servidor da `#45`.
- **Escritas durante a queda de uma réplica.** Para o *gateway* as poder repetir, os `POST` precisavam de uma chave de idempotência enviada pelo cliente, como os consumidores de eventos já têm.
- **Falhar depressa com o PostgreSQL em baixo.** A criação de livros fica 10 s sem resposta; com o MongoDB em baixo, a leitura recebe logo um `503`. Falta um limite curto para obter a ligação à BD.
- ~~**Pedidos de *snapshot* acumulados.**~~ Corrigido em `2027-01-02`. Enquanto um fornecedor está sem réplicas, cada réplica *query* volta a pedir o histórico de 5 em 5 min, e os pedidos ficam na fila dele (243 em cada fila, na Produção, em `2027-01-01`). O consumidor já juntava os que tratava em menos de 30 s, mas uma publicação mais demorada do que isso repetia-se. Agora ignora também os pedidos anteriores à última publicação que fez, por isso a fila custa uma publicação por réplica. Testado com testes unitários; falta vê-lo na Produção. Dar um prazo à mensagem não servia: enviava-a para a DLQ e disparava o alerta.
- Um só *snapshot* por pedido, combinado entre as réplicas *command*, e `503` enquanto o modelo está incompleto.
- ~~Aplicar a regra "só consome quem consegue tratar" ao `lms-readers` e ao `lms-authnusers`.~~ Feito em `2026-12-30`: está nos quatro serviços ([ensaio](../system-to-be/ADD/add-iteracao-2-avail-compat.md#36-o-que-as-medições-da-56-disseram-destas-decisões)).
- **Isolar os canais de notificação também no tempo** (`lms-readers`). Hoje partilham o mesmo consumidor, e isolar as exceções não chega. Duas opções:
  - *circuit breaker* por canal: ao fim de algumas falhas seguidas, o canal é saltado durante um período. É a alteração mais pequena, mas os emails desse período perdem-se;
  - uma fila por canal: cada um tem o seu ritmo e pode repetir. Resolve também os emails perdidos, com mais filas para operar. **É a proposta**, porque a perda também foi medida.
- Limites da medição (um nó, 12 a 14 pedidos por segundo, *n* = 2): ver [secção 5 da campanha](../../ODSOFT/measurement/availability-campaign.md#5-análise).
