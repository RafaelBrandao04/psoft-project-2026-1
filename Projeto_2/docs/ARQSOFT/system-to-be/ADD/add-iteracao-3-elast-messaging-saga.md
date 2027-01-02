# ADD Iteração 3 — Elasticidade (`ASR-ELAST`), Messaging e Saga

> **Issue:** `ISSUE-05` ([#34](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/34)) · **Cadeira:** ARQSOFT (Projeto 2)  
> **Autor:** Gonçalo Neto (`1260529`)  
> **Critérios da Grelha P2:** `1.1` Alinhamento de Negócio & Migração · `1.2` ADD, Modelos Visuais & Alternativas · `1.3` Adoção de Padrões de Microserviços (**Messaging**, **Saga**)  
> **Estado:** 🟢 **Desenho fechado e implementado.** 🟡 A elasticidade, medida na [`#55`](../../evaluation/elasticity-experiments.md), falha os tempos definidos (secção 4.4).

Esta é a última das três iterações do P2. A [Iteração 1](add-iteracao-1-perf-apiled.md) (Rafael) decompôs o sistema e a [Iteração 2](add-iteracao-2-avail-compat.md) (Daniel) isolou as falhas e tornou fiável a publicação de eventos. Esta decide **como a capacidade acompanha a procura** (`TM-07`), **como os serviços comunicam** (`TM-08`) e **como uma operação que atravessa serviços fica consistente** (`TM-09`).

---

## 1. Análise do Monólito e Âmbito de Migração (`ARQSOFT 1.1`)

### 1.1 O que no P1 impede a elasticidade

| # | Observado no código do P1 | Impacto |
|---|---|---|
| **E1** | O P1 é um único artefacto. O *login*, que calcula bcrypt, e a leitura de um livro correm no mesmo processo. | Para dar CPU ao *login* é preciso replicar tudo. No ensaio da [`#57`](../../../ODSOFT/measurement/scaling-scripts.md#4-resultados-c-scale) o gargalo foi exatamente o *login*, com o catálogo folgado. |
| **E2** | `Lending` tem `@ManyToOne(fetch = EAGER)` para `Book` e para `ReaderDetails`, e `LendingServiceImpl` usa os repositórios de três domínios. | Empréstimos, livros e leitores partilham a BD e as transações. Não se pode dar mais capacidade aos empréstimos sem carregar os outros. |
| **E3** | A BD por omissão é H2 em memória (`jdbc:h2:mem:testdb`). | Cada instância teria os seus próprios dados: duas instâncias não são duas réplicas. |
| **E4** | `LendingCreatedEvent` e `LendingReturnedEvent` são publicados com `ApplicationEventPublisher`, dentro do processo. | Não há fila que absorva um pico: o trabalho a mais é feito pela instância que recebeu o pedido. |

### 1.2 Âmbito do `lms-lendings`

O `lms-lendings` é o último contexto a sair do monólito. A ordem foi deliberada: depende de livros e de leitores, por isso só podia sair quando os donos desses dados já publicassem eventos.

- **É dono de:** empréstimos (`Lending`), as políticas de empréstimo configuráveis do P1, multas e o registo de perda de exemplar (`BookCopyLoss`, **RF3**).
- **Guarda só cópias de:** livros, exemplares e leitores (`BookReplica`, `BookCopyReplica`, `ReaderReplica`), com os campos de que precisa para decidir um empréstimo. São atualizadas por eventos e nunca escritas por um pedido HTTP.
- **Papel nas Sagas:** inicia a RF3 e participa na RF2 (confirma que o leitor não tem empréstimos ativos).
- **Ganho para o negócio:** emprestar e devolver continua a funcionar com o catálogo ou o serviço de leitores em baixo. O preço é decidir com uma cópia que pode estar atrasada (secção 4.3).
- **Fora do âmbito:** cobrar o valor do exemplar perdido e regularizar o leitor bloqueado, que o enunciado não pede ([RF3, secção 6](../functional-requirements/rf3-perda-exemplar.md#6-limites-conhecidos)).

---

## 2. Drivers e Cenários

Os cenários completos (seis partes) estão em [quality-scenarios.md](../quality-scenarios.md#4-cenários-de-elasticidade-asr-elast). São pressupostos do grupo: não há resposta do PO à `#31`.

| Driver | O que exige | Medida |
|---|---|---|
| `QA-ELAST-01` | Acrescentar réplicas ao serviço que é o gargalo | Réplicas saudáveis ≤ 60 s depois do limiar; erros < 1 % |
| `QA-ELAST-02` | Retirar as réplicas a mais quando a procura desce | De volta a 2 réplicas ≤ 120 s; 0 erros causados pela retirada |
| `QA-ELAST-03` | Não acrescentar réplicas sem necessidade | 0 mudanças enquanto as réplicas chegam; no ciclo completo, no máximo uma subida e uma descida por serviço |
| **RF1, RF2, RF3** | Operações que alteram dados de dois ou três serviços | Um resultado final coerente em todos, ou nenhum efeito |
| Restrições | RabbitMQ como *broker*; Sagas por coreografia com `202` e `PENDING`; IDs gerados no *backend* | [Drivers, secção 3](../architectural-drivers.md#3-restrições-e-requisitos-de-desenho) |
| Transitado da Iteração 1 | Regras de escala do lado *query* do catálogo | `TM-07` |
| Transitado da Iteração 2 | Escala e elasticidade com as réplicas do *gateway* | `TM-07` |

---

## 3. Processo ADD 3.0 — Iteração 3 (`ARQSOFT 1.2`)

### 3.1 Passo 2 — Objetivo

Fazer a capacidade de cada serviço seguir a procura sem a sobredimensionar, e dar aos serviços uma forma de colaborar que não anule essa independência.

Os três temas estão ligados. Se os serviços se chamassem por HTTP, escalar um obrigava a escalar os que ele chama. Com uma fila no meio, um pico num produtor transforma-se em mensagens à espera, e o consumidor pode ficar com a capacidade que tem. E como já não há uma transação comum, é a Saga que garante o resultado final.

### 3.2 Passo 3 — Elementos a refinar

- **Os quatro serviços e o *gateway*:** número de réplicas e condições para o mudar.
- **O `Message Broker`** da VA_N2: *exchanges*, filas, *routing keys*, repetições e DLQ.
- **O `Lendings Service`:** vistas de Nível 3, em falta desde as iterações anteriores.
- **A interação entre serviços** na RF1, na RF2 e na RF3: um padrão único.

### 3.3 Passo 4 — Táticas

| Tática (SEI) | Driver | Onde é aplicada |
|---|---|---|
| *Introduce concurrency* / *Maintain multiple copies of computations* | `QA-ELAST-01` | Réplicas atrás do Traefik para HTTP; consumidores concorrentes na mesma fila para eventos |
| *Increase resources* (ajustar a capacidade à procura) | `QA-ELAST-01`, `-02` | `scale-service.sh` entre 2 e 4 réplicas por serviço |
| *Schedule resources* | `QA-ELAST-03` | Política de escala: limiares, amostras seguidas e *cooldown* |
| *Bound queue sizes* / *Limit event response* | `QA-ELAST-01` | *Prefetch* limitado (20) e concorrência 1–4 na projeção do catálogo; lotes na Outbox |
| *Use an intermediary* | `ASR-ELAST`, RF1–RF3 | RabbitMQ: o produtor não conhece os consumidores |
| *Rollback* (por compensação) e *Transactions* (só locais) | RF1–RF3 | Padrão comum das Sagas (secção 4.2) |
| *Retry*, *Exception handling* | RF1–RF3 | Repetições com espera crescente e DLQ (secção 4.1) |

### 3.4 Alternativas e *Technical Memos*

#### Comparação

| Dimensão | Alternativa | Prós | Contras e riscos | Custo | Decisão |
|---|---|---|---|---|---|
| **Elasticidade** | **A7.1** Escala vertical (mais CPU e memória por réplica) | Sem mudanças no código; sem mais JVM nem ligações à BD | Mudar os limites reinicia o contentor; teto físico baixo; não melhora a disponibilidade | Baixo | Rejeitada |
| | **A7.2** Capacidade fixa para o pico (4 réplicas de tudo) | Sem atraso de arranque; nada para decidir em execução | Contraria *"use hardware parsimoniously"*: os picos são raros; um pico maior que o previsto fica sem resposta | Alto e permanente | Rejeitada |
| | **A7.3** Kubernetes com HPA | Controlador contínuo e nativo; vários nós | O plano de controlo ocupa memória que o servidor do grupo não tem; mudaria todo o *deployment* | Alto | Rejeitada |
| | **A7.4** Escala horizontal por serviço no Docker Swarm, com política declarativa | Só cresce o gargalo; a política está no Git e testa-se *offline*; zero agentes | Reage em dezenas de segundos; precisa de um processo externo a correr; exige serviços sem estado | Baixo | **Selecionada** |
| **Comunicação** | **A8.1** REST síncrono entre serviços | Simples; resposta imediata; fácil de depurar | A disponibilidade multiplica-se (três serviços a 99 % dão 97 %); escalar um obriga a escalar os outros | Baixo | Só para o registo de contas (`TM-06`) |
| | **A8.2** Kafka | Ordem por partição; permite reler o histórico; débito muito alto | Mais pesado do que o LMS precisa (picos de 40 pedidos/s); o paralelismo fica preso ao número de partições; o código fornecido usa RabbitMQ | Alto | Rejeitada |
| | **A8.3** RabbitMQ com filas anónimas (código fornecido) | Já existia; cada instância recebe tudo | A fila desaparece com a instância e perdem-se eventos; todas as réplicas tratam o mesmo evento, por isso escalar não divide o trabalho | Nenhum | Rejeitada |
| | **A8.4** RabbitMQ com *topic exchange* e filas duráveis por serviço e assunto | As réplicas dividem o trabalho; novos consumidores sem mexer no produtor; falhas isoladas por assunto | Sem ordem garantida entre réplicas; o *broker* é um componente crítico | Médio | **Selecionada** |
| **Consistência** | **A9.1** Transação distribuída (2PC/XA) | Isolamento e atomicidade | Bloqueia recursos em todos os serviços; se o coordenador parar, ficam bloqueados; o RabbitMQ e o MongoDB não participam em XA | Alto | Rejeitada |
| | **A9.2** Saga por orquestração | O fluxo lê-se num só sítio; melhor com muitos passos | Mais um serviço a manter disponível; as regras saem do dono dos dados; contraria a regra 1 da cadeira | Médio | Rejeitada |
| | **A9.3** Saga por coreografia em cadeia | Sem coordenador; um só passo de cada vez | O tempo é a soma dos passos; uma falha no fim obriga a desfazer todos os anteriores | Baixo | Rejeitada |
| | **A9.4** Saga por coreografia com passos em paralelo (*fan-out/fan-in*) | Sem coordenador; o tempo é o do passo mais lento | As respostas chegam por qualquer ordem e a réplicas diferentes; o fluxo fica repartido por serviços | Médio | **Selecionada** |

Diagramas: [`ALT_TM07_Elasticity`](../Alternativas/ALT_TM07_Elasticity.png) e [`ALT_TM09_Saga`](../Alternativas/ALT_TM09_Saga.png), na secção 5.

---

#### `TM-07` — Ajustar a capacidade à procura

- **Issue:** Como servir picos raros sem manter hardware parado o resto do tempo?
- **Problem:** O P1 só escala como um todo (E1–E3). Os picos previstos têm 15 minutos ou mais e são raros, por isso dimensionar para eles desperdiça memória quase sempre. Mas uma réplica Java não arranca a tempo de um pico curto.
- **Summary of solution:** Serviços sem estado com 2 réplicas de base. Uma política declarativa ([`policy.json`](../../../../infra/scaling/policy.json)) escolhe **um** serviço, o mais saturado, e leva-o até 4 réplicas. Quando a procura desce, volta a 2.
- **Factors:**
  - `ASR-ELAST`: *"use hardware parsimoniously, according to the runtime demand"*.
  - Uma réplica ocupa 300–550 MB. O ambiente completo ocupa cerca de 4,5 GB num *host* de cerca de 8 GB: não cabem 4 réplicas de tudo.
  - 2 réplicas é o mínimo para a disponibilidade (`QA-AVAIL-01`). A elasticidade só atua acima disso.
- **Solution:**
  - **Sem estado:** qualquer réplica serve qualquer pedido. O JWT é validado localmente com a chave pública, e o estado está na BD do serviço ou na fila.
  - **Tarefas periódicas seguras com várias réplicas:** a Outbox e os prazos das Sagas usam `FOR UPDATE SKIP LOCKED`, por isso cada linha é tratada por uma réplica. Mais réplicas publicam mais depressa, sem repetir trabalho.
  - **Subir** se *qualquer* condição se verificar em 2 amostras seguidas: `p95` > 300 ms, CPU > 70 %, erros > 1 % ou pedidos por servir. **Descer** só se *todas* se verificarem em 3 amostras: `p95` < 180 ms, CPU < 30 %, erros ≤ 0,2 %. A diferença entre os limiares e os *cooldowns* (60 s e 120 s) evita que o número de réplicas oscile.
  - **Saída sem erros:** ao retirar uma réplica, ela deixa de estar pronta, espera que o *gateway* a retire e acaba os pedidos em curso antes de fechar. Um evento por confirmar volta à fila.
  - **Nunca escalar componentes com estado:** a política proíbe-o para os quatro PostgreSQL, o MongoDB e o RabbitMQ.
- **Motivation:** O gargalo não é o serviço com mais pedidos. No ensaio era o `lms-authnusers`, pelo bcrypt, e não o catálogo. Escalar por serviço e pela saturação, em vez de pelo número de pedidos, é o que torna a solução parcimoniosa.
- **Alternatives:** A7.1, A7.2, A7.3 (tabela acima).
- **Pending issues:**
  - **O arranque não cabe no cenário.** O `QA-ELAST-01` pede réplicas saudáveis em 60 s; na [campanha da `#55`](../../evaluation/elasticity-experiments.md) foram 109 a 200 s, dos quais 66 a 161 s só de arranque (secção 4.4).
  - **Os limiares são provisórios** e serão calibrados com a `#54`.
  - **O laço de escala é um processo externo.** Se parar, o sistema fica com as réplicas que tiver: continua a servir, mas deixa de ser elástico.
  - **Um só nó.** Libertar réplicas dá recursos aos vizinhos, mas não desliga máquinas. A poupança em custo só aparece com vários nós.

#### `TM-08` — Comunicação entre serviços por *message broker*

- **Issue:** Como colaboram serviços que não partilham dados nem devem depender uns dos outros para responder?
- **Problem:** Com chamadas síncronas, a falha ou a lentidão de um serviço propaga-se aos que o chamam (E4 e *vetores* P2 a P4 da Iteração 2). O código fornecido já usava RabbitMQ, mas com filas anónimas, que se perdem com a instância.
- **Summary of solution:** Um *topic exchange* durável para todos os eventos e, por consumidor, filas duráveis por assunto, partilhadas pelas suas réplicas. As falhas são repetidas com espera crescente e, por fim, isoladas numa DLQ.
- **Factors:**
  - Volume baixo: 40 pedidos/s no pico previsto.
  - O mesmo facto interessa a vários serviços: `LendingCreated` tem três consumidores.
  - O número de réplicas varia (`TM-07`), logo a topologia não pode depender dele.
  - A Outbox garante entrega *at-least-once* (`TM-04`), o que implica repetições.
- **Solution:** especificada na secção 4.1. A tabela de filas e *routing keys* está no [catálogo de eventos, secção 2.1](../domain-events-catalog.md#21-topologia-rabbitmq-em-uso).
- **Motivation:** O produtor publica um facto e não sabe quem o consome. O lado *query* do catálogo passou a receber empréstimos e leitores para as estatísticas criando a sua fila, sem mudar como os outros consumiam. E a mesma fila que desacopla também serve de amortecedor num pico.
- **Alternatives:** A8.1, A8.2, A8.3.
- **Pending issues:**
  - **O *broker* tem uma só instância.** Com ele parado nada se perde, porque os eventos esperam na Outbox ([`QA-AVAIL-02`](../../evaluation/availability-experiments.md)), mas as Sagas não avançam e as cópias atrasam-se. Um *cluster* com *quorum queues* precisa de três nós.
  - **A ordem dos eventos** falhava em dois consumidores, já corrigidos (secção 4.1). Um consumidor novo tem de cumprir a mesma regra.
  - **As DLQ são esvaziadas à mão.** O [`messaging-check.sh`](../../../ODSOFT/provisioning/environments.md#41-alertas-de-eventos-presos) avisa quando uma mensagem lá chega, mas só enquanto estiver a correr.
  - **Um evento difícil atrasa os seguintes:** as repetições são feitas em memória pelo próprio consumidor, que fica até 15 s parado nesse evento. Com 2 réplicas, metade da fila continua a andar.

#### `TM-09` — Operações que atravessam serviços

- **Issue:** Como garantir um resultado coerente quando uma operação altera as BD de vários serviços?
- **Problem:** Com uma BD por serviço (`TM-04`) já não há uma transação comum. Se o exemplar ficar perdido e o leitor não for bloqueado, a biblioteca fica num estado que nenhuma regra prevê.
- **Summary of solution:** As três RF são Sagas por coreografia com o mesmo padrão. Quem recebe o pedido responde `202`, guarda o estado em `PENDING`, espera pelas respostas até um prazo e, se algo falhar, publica um cancelamento.
- **Factors:**
  - RF1 tem 2 serviços e RF2 e RF3 têm 3: poucos passos, o caso em que a coreografia ainda se lê bem.
  - Os passos da RF3 não dependem um do outro; na RF2, a conta só deve ser desativada depois de confirmado que não há empréstimos.
  - As [10 regras da cadeira](../../../PSOFT/planeamento.md) são obrigatórias.
- **Solution:** padrão, papéis, nomes e esquemas na secção 4.2.
- **Motivation:** Cada decisão fica no dono dos dados: só o `lms-books` sabe se um exemplar já estava perdido. Não há um componente que, parado, bloqueie as três operações.
- **Alternatives:** A9.1, A9.2, A9.3. **Mudaríamos para orquestração** se uma Saga passasse a ter mais de quatro serviços ou passos condicionais entre participantes: nessa altura, seguir o fluxo por eventos custaria mais do que manter um orquestrador.
- **Pending issues:** o isolamento é só parcial. A secção 4.3 diz o que se vê a meio de cada Saga.

### 3.5 Passos 5 a 7 — Instanciação e verificação

| Decisão | Concretização | Evidência | Estado |
|---|---|---|---|
| `TM-07` | [`infra/scaling`](../../../../infra/scaling/), réplicas em [`stack.yml`](../../../../infra/environments/stack.yml) (`#57`, `#43`) | Campanha da [`#55`](../../evaluation/elasticity-experiments.md), 3 repetições oficiais: a 60 pedidos/s não escala; a 180 escala só o gargalo, de 2 para 4, e volta, sem oscilar | 🟡 Funciona, mas falha os tempos do `QA-ELAST-01` e do `QA-ELAST-02`; medido num só *host* |
| `TM-08` | `RabbitmqConfig` e `shared/outbox` nos quatro serviços | Topologia lida de um *broker* real; 15 contratos verificados na CI (`#41`); falha do *broker* medida (`#56`) | 🟢 Em uso; casos de ordem corrigidos (secção 4.1) |
| `TM-09` | `GenreConsolidationService` (RF1), `ReaderClosureSagaService` (RF2), `BookCopyLossService` (RF3) | Testes de sucesso, recusa, prazo e confirmação tardia, e execução real de cada RF (secção 7 de cada documento) | 🟢 |

---

## 4. Especificação e Análise Crítica (`ARQSOFT 1.3`)

### 4.1 Messaging via RabbitMQ

**Topologia**

| Elemento | Regra | Porquê |
|---|---|---|
| *Exchange* `lms.events` | *Topic*, durável, único para todos os eventos | O consumidor escolhe o que recebe; um *exchange* por serviço obrigaria a conhecer quem publica |
| *Routing key* | `<domínio do produtor>.<agregado>.<facto>`, por exemplo `lendings.bookcopy.loss.reported` | Diz de quem é o facto, e não a quem se destina |
| Fila | `lms.<serviço>.<assunto>.queue`, durável, uma por serviço e assunto | As réplicas do serviço dividem o trabalho; um atraso nas Sagas não atrasa o catálogo |
| *Exchange* `lms.events.dlx` e filas `….queue.dlq` | *Direct*, durável; uma DLQ por fila | Vê-se logo que consumidor falhou, e só essa fila é reenviada |
| *Exchange* `lms.feature-flags.fanout` | *Fanout* com uma fila temporária por réplica | É a exceção: aqui **todas** as réplicas têm de receber, para limparem a sua *cache*. Não leva eventos de domínio |

As ligações são exatas, sem `*` nem `#`. Um evento novo não chega por acidente a quem não o conhece, e o conjunto de ligações é a lista de dependências que os contratos verificam.

**Ciclo de vida de um evento**

![VP_EventDelivery_States.png](../Vista%20Processos/png/VP_EventDelivery_States.png)

| Situação | O que acontece | Quem resolve |
|---|---|---|
| *Broker* inacessível | O evento espera na Outbox; novas tentativas com intervalos até 10 s, sem limite | Sozinho |
| *Broker* recusa (NACK) | 5 tentativas, com esperas de 2, 4, 8 e 16 s; depois `FAILED` | Operador |
| Erro no consumidor | 5 tentativas, com esperas de 1, 2, 4 e 8 s; depois DLQ | Operador |
| Mensagem malformada | DLQ à primeira: repetir não a corrige | Quem produziu |
| Réplica cai a meio | Sem confirmação, o evento volta à fila e outra réplica trata-o | Sozinho |
| BD do consumidor em baixo (PostgreSQL ou, no lado *query* do `lms-books`, MongoDB) | O evento volta à fila e a réplica deixa de consumir até a BD responder | Sozinho |
| Ninguém ligado à *routing key* | Conta como publicado; visível em `outbox_events_unroutable_total` | Quem desenvolve |

**Atraso medido:** no Staging, os 16 720 eventos de empréstimos gerados na campanha de A/B Testing (`2026-12-30`, 2 réplicas) esperaram em média 0,28 s na Outbox, com percentil 95 de 0,49 s e nenhuma repetição. É o que se espera de um *relay* que corre de 500 em 500 ms. Só mede até à publicação, e não até ao efeito no consumidor.

**BD em baixo: a réplica só consome se conseguir tratar.** O `lms-lendings` mandava eventos para a DLQ por uma falha que não era deles. O `EventConsumption` pára agora o consumo e verifica a BD de 5 em 5 s. Ensaio no Staging em `2026-12-30`, com 2 réplicas, 3 eventos e o PostgreSQL parado 230 s:

| | Antes | Depois |
|---|---|---|
| Durante a paragem | Ao fim de cerca de 170 s, 2 dos 3 eventos na DLQ e o terceiro ainda em tentativas | Os 3 de volta à fila ao fim de cerca de 30 s |
| Depois de a BD voltar | Os 2 da DLQ precisam de reenvio manual | Os 3 tratados em cerca de 20 s, sem intervenção |

São cerca de 170 s, e não os 15 s das esperas, porque cada tentativa aguarda até 30 s por uma ligação. Uma paragem mais curta já se resolvia sozinha.

**Análise crítica**

- **A ordem não é garantida, e perde-se logo na publicação:** duas réplicas do *relay* podem publicar por ordem trocada dois eventos seguidos do mesmo empréstimo. Um só *relay* e um só consumidor garantiam-na, mas anulavam a escala. A regra é, por isso, que **o consumidor não pode depender da ordem**: compara a `version` do agregado ou o `occurredAt` e ignora o que for mais antigo.
- **A regra falhava em dois sítios, já corrigidos.** Ao verificar os dados da campanha de `2026-12-30` no Staging, encontrámos exemplares `LENT` sem nenhum empréstimo ativo:

  | Onde | O que acontecia | Casos | Consequência | Estado |
  |---|---|---|---|---|
  | Inventário do `lms-books` (`BookCopyService.giveBack`) | `LendingReturned` chega antes de `LendingCreated`: a devolução é ignorada por não haver empréstimo, e o empréstimo é aplicado a seguir | 8 em 8 360 empréstimos; nos 8, os registos mostram a devolução tratada primeiro | O exemplar fica `LENT` sem prazo no catálogo, e uma perda reportada noutro empréstimo desse exemplar é recusada (`COPY_LENT_IN_ANOTHER_LENDING`) | Corrigido em `2026-12-30` |
  | Cópias do `lms-lendings` (`ReplicaService`) | Duas réplicas leem a mesma linha e aplicam versões seguidas ao mesmo tempo: a versão 1809 ficou por cima da 1810 | 1 exemplar em 80 | Nenhuma neste caso, porque o serviço só usa o estado `LOST` desta cópia. Com `LOST`, um exemplar perdido voltava a poder ser emprestado | Corrigido em `2026-12-30` |

  O primeiro caso só aparece quando a devolução é feita milissegundos depois do empréstimo, como nos testes de carga: em uso normal passam dias. O `lms-books` guarda agora a devolução que chega primeiro e ignora o empréstimo correspondente quando ele aparece.

  A correção mostrou um caso vizinho: se o empréstimo seguinte chegasse antes da devolução do anterior, era recusado, e o exemplar ficava `AVAILABLE` estando emprestado. Como o `lms-lendings` só volta a emprestar um exemplar já devolvido, o empréstimo com `occurredAt` mais recente é o que vale. Um teste aplica os eventos de dois empréstimos seguidos nas 24 ordens possíveis e chega sempre ao mesmo estado.

  O segundo podia acontecer com dois eventos seguidos do mesmo livro ou exemplar. Agora a linha é lida com bloqueio (`findForUpdate`), por isso a segunda réplica só compara a versão depois de a primeira terminar. Dois testes reproduzem a corrida: falham sem o bloqueio e passam com ele, também em PostgreSQL. As cópias de leitores já estavam protegidas por `@Version`: a segunda escrita falha e o evento é repetido.
- **A fila esconde a saturação.** Um consumidor lento não aumenta o `p95` dos pedidos, por isso a política de escala não o vê. Hoje a profundidade das filas não é um gatilho; deveria sê-lo (secção 4.4).
- **O *relay* do `lms-lendings` é mais lento** do que o dos outros serviços: lotes de 25, confirmados um a um, contra lotes de 100 confirmados em conjunto. Chega para o volume previsto, mas é o primeiro limite a rever se os empréstimos crescerem.
- **O nome é um contrato.** Mudar uma *routing key* exige mudar produtor e consumidores juntos, e o *broker* guarda a ligação antiga até ser removida à mão.

### 4.2 Saga: padrão comum das RF1, RF2 e RF3

![VP_N2_SagaPattern.png](../Vista%20Processos/png/VP_N2_SagaPattern.png)

**Papéis**

| | RF1 — Consolidar género | RF2 — Encerrar filiação | RF3 — Perda de exemplar |
|---|---|---|---|
| **Iniciador** (guarda a Saga e o prazo) | `lms-books` | `lms-readers` | `lms-lendings` |
| **Participantes** | `lms-readers` | `lms-lendings` e, depois, `lms-authnusers` | `lms-books` e `lms-readers`, em paralelo |
| **Pedido** | `POST /api/genres/consolidations` | `POST /api/readers/{year}/{seq}/closure-requests` | `POST /api/lendings/{year}/{seq}/loss` |
| **Consultar o estado** (`GET`) | `/api/genres/consolidations/{sagaId}` | `/api/readers/closure-requests/{sagaId}` | `/api/lendings/losses/{sagaId}` |
| **Só muda no fim** | Livros e género | Filiação (`CLOSED`) | Empréstimo (`LOST`) |
| **Detalhe e diagramas** | [RF1](../functional-requirements/rf1-consolidacao-genero.md) | [RF2](../functional-requirements/rf2-encerramento-leitor.md) | [RF3](../functional-requirements/rf3-perda-exemplar.md) |

Na RF2, `ReaderLoansVerified` chega ao mesmo tempo ao iniciador e ao `lms-authnusers`: o *fan-out* começa no segundo passo, porque o primeiro pode recusar.

**Como o padrão cumpre as 10 regras**

| Regra | Concretização comum |
|---|---|
| 1. Coreografia | Cada serviço reage a eventos de `lms.events`; nenhum dá ordens a outro |
| 2. `202 Accepted` | Com `sagaId`, `Location` para o estado e `Retry-After: 2` |
| 3. `PENDING` | A Saga e o pedido são gravados na mesma transação; o iniciador recusa uma segunda operação sobre os mesmos dados enquanto durar |
| 4. *Fan-out/fan-in* | As respostas podem chegar por qualquer ordem e a réplicas diferentes: a linha da Saga é bloqueada para as juntar |
| 5. Compensa só quem alterou | O participante guarda o `sagaId` com a alteração e só desfaz se coincidir |
| 6. *Timeout* de quem espera | Prazo de 60 s, verificado de 5 em 5 s pelo iniciador (`SKIP LOCKED`, até 20 Sagas de cada vez) |
| 7. Outbox | Pedido, respostas, cancelamento e facto final |
| 8. Idempotência | `eventId` reclamado em `processed_events`, na transação que aplica o efeito |
| 9. IDs no *backend* | `sagaId` é um UUID gerado antes de gravar e segue em `correlationId`; o resto são chaves de negócio |
| 10. Sem compensar compensações | O cancelamento é repetido até ser publicado; aplicá-lo duas vezes não tem efeito |

**Estados:** `PENDING` → `COMPLETED` (todos confirmaram), `FAILED` (um participante recusou) ou `CANCELLED` (prazo esgotado ou cancelamento pelo iniciador). A RF2 acrescenta `REJECTED`, para a recusa por regra de negócio em que nenhum participante mudou nada. Todos, menos `PENDING`, são finais.

**Nomes e conteúdo dos eventos**

| Papel | Nome | RF1 | RF2 | RF3 |
|---|---|---|---|---|
| Pedido | `<Processo>Requested`, ou o facto que o inicia | `GenreConsolidationRequested` | `ReaderClosureRequested` | `BookCopyLossReported` |
| Confirmação | Facto no passado, do ponto de vista do participante | `GenreConsolidationReadersUpdated` | `ReaderLoansVerified`, `UserAccountDisabled` | `BookCopyMarkedLost`, `ReaderBlocked` |
| Recusa | `<Passo>Failed`, ou a regra que a impede | `GenreConsolidationReadersFailed` | `ReaderHasActiveLoans`, `UserAccountDisableFailed` | `BookCopyMarkLostFailed`, `ReaderBlockFailed` |
| Cancelamento | `<Processo>Cancelled` | `GenreConsolidationCancelled` | `ReaderClosureCancelled` | `BookCopyLossCancelled` |
| Facto final, se alguém precisar dele | Facto no passado | `GenreConsolidated` | `ReaderMembershipClosed` | — |

Todos usam o [envelope canónico](../domain-events-catalog.md#11-envelope-json-padrão-domaineventenvelope), com `correlationId` igual ao `sagaId`. O *payload* mínimo de cada papel é:

| Papel | Obrigatório | Além disso |
|---|---|---|
| Pedido | `sagaId` e as chaves de negócio de que os participantes precisam | — |
| Confirmação | `sagaId` e a chave da entidade alterada | O novo estado e a `version`, se alguém mantiver uma cópia |
| Recusa | `sagaId`, a chave e o motivo (`errorReason`; `reason` em `ReaderHasActiveLoans`) | — |
| Cancelamento | `sagaId`, as mesmas chaves do pedido e `reason` | — |

Exemplo do pedido e do cancelamento da RF3 (todos os esquemas no [catálogo, secção 3.4](../domain-events-catalog.md#34-eventos-coreografados-das-sagas-rf1-rf2-rf3)):

```json
{ "eventId": "c0000001-0000-4000-8000-000000000001", "eventType": "BookCopyLossReported", "eventVersion": 1,
  "occurredAt": "2026-12-22T16:00:00Z", "producer": "lms-lendings",
  "correlationId": "9999cccc-8888-4777-8666-555544443333",
  "payload": { "sagaId": "9999cccc-8888-4777-8666-555544443333", "lendingNumber": "2026/15",
               "isbn": "9789720706386", "copyId": "COPY-9789720706386-01", "readerNumber": "2026/4" } }
```
```json
{ "eventId": "c0000004-0000-4000-8000-000000000004", "eventType": "BookCopyLossCancelled", "eventVersion": 1,
  "occurredAt": "2026-12-22T16:01:05Z", "producer": "lms-lendings",
  "correlationId": "9999cccc-8888-4777-8666-555544443333",
  "payload": { "sagaId": "9999cccc-8888-4777-8666-555544443333", "lendingNumber": "2026/15",
               "isbn": "9789720706386", "copyId": "COPY-9789720706386-01", "readerNumber": "2026/4",
               "reason": "SAGA_TIMEOUT" } }
```

O `reason` serve para diagnóstico: um participante compensa pelo `sagaId` e nunca pelo motivo. Os motivos comuns são `SAGA_TIMEOUT` e os que começam por `LATE_CONFIRMATION`.

**Porquê 60 s:** um passo que falhe quatro vezes e resulte à quinta espera 15 s no consumidor. Com pedido e resposta nessa situação são cerca de 31 s, contando a Outbox. O prazo cobre esse caso com folga, sem deixar o cliente mais de 65 s à espera do resultado. Na RF2, que tem um passo a mais, seriam cerca de 47 s.

### 4.3 Consistência eventual, idempotência e isolamento

Uma Saga garante atomicidade (por compensação), consistência no fim e durabilidade. **Não garante isolamento:** outros pedidos podem ver o que ainda não acabou.

**Consistência eventual — onde se vê e quanto dura**

| Onde | O que se pode ver | Duração | Consequência |
|---|---|---|---|
| Cópias no `lms-lendings` | Um exemplar que outra Saga já marcou como perdido | O atraso normal de um evento | Pode ser aceite um empréstimo que o dono recusaria. É o preço de emprestar com o catálogo em baixo |
| RF1, no `lms-readers` | Interesses com o género novo antes de os livros mudarem | Até à compensação, se for cancelada | Uma sugestão temporariamente diferente |
| RF2, no `lms-authnusers` | Conta desativada antes de a filiação fechar | Se for cancelada, até cerca de 65 s | O leitor não entra durante esse tempo |
| RF3, nos participantes | Exemplar `LOST` e leitor bloqueado antes do fim | Menos de 1 s numa recusa; até cerca de 65 s num *timeout* | O leitor não pode pedir outro livro, o que aqui é o lado seguro |

**Idempotência — três defesas, cada uma para um problema**

| Defesa | Protege de | Não protege de |
|---|---|---|
| `processed_events`, com o `eventId` | O mesmo evento entregue duas vezes | Dois eventos diferentes com o mesmo significado |
| `sagaId` guardado com a alteração | Um pedido ou um cancelamento repetidos com outro `eventId` | — |
| `version` ou `occurredAt` | Um evento antigo que chega depois de um recente | Relógios diferentes entre serviços; duas réplicas a comparar ao mesmo tempo, o que exige bloquear a linha ou usar `@Version` (secção 4.1) |

Um efeito fora da BD não pode ser desfeito nem deduplicado pela transação: se uma réplica do `lms-readers` cair depois de enviar um *email* e antes do *commit*, o *email* sai duas vezes. É aceitável numa notificação e não o seria num pagamento.

**Isolamento — anomalias e contramedidas**

| Anomalia | Exemplo | Contramedida |
|---|---|---|
| *Lost update* | Devolver um livro enquanto a perda está a ser tratada | **Bloqueio semântico:** com a Saga `PENDING`, o empréstimo não pode ser devolvido nem renovado (`409`) |
| *Lost update* entre Sagas | Duas consolidações sobre o mesmo género | Bloqueio pessimista e verificação de Saga pendente antes de começar |
| *Dirty read* | Ver o leitor bloqueado por uma Saga que vai falhar | **Vista pessimista** (RF2 e RF3): o que se expõe a meio é o estado mais restritivo; não se promete algo que a compensação retire |
| *Fuzzy read* | O exemplar mudou entre o pedido e o passo | **Reler o valor:** o dono volta a verificar as suas regras quando trata o evento, e recusa (`COPY_ALREADY_LOST`) |
| Cancelamento que chega antes do pedido | Duas réplicas tratam os dois eventos fora de ordem | O participante aplica o pedido e confirma; a confirmação tardia faz o iniciador repetir o cancelamento |

O último caso é o menos óbvio e resulta diretamente de ter várias réplicas: **a escala do `TM-07` é a causa e o reenvio do `TM-09` é a resposta.** A confirmação tardia está coberta por testes nas três RF.

**O que o padrão não resolve:** se um cancelamento for parar à DLQ, a compensação não acontece. O [`messaging-check.sh`](../../../ODSOFT/provisioning/environments.md#41-alertas-de-eventos-presos) avisa, mas não a repete. Os dados ficam incoerentes até alguém reenviar a mensagem. É improvável, porque só acontece ao fim de cinco erros seguidos, mas é a maior fragilidade desta solução.

### 4.4 Elasticidade: o que as medições mostraram e quanto custa

**Campanha oficial da `#55`** (`2026-12-31`, 3 repetições, pico de 180 pedidos/s; [interpretação](../../evaluation/elasticity-experiments.md)):

| Cenário | Medido (r1 · r2 · r3) | Hipótese |
|---|---|---|
| `QA-ELAST-01` (subir em ≤ 60 s) | 109 · 200 · 165 s; erros 0 · 2,64 · 1,96 % | Refutada |
| `QA-ELAST-02` (descer em ≤ 120 s) | 89 · 164 · 131 s; memória libertada, 0 erros da retirada | Refutada no tempo: só uma cumpre |
| `QA-ELAST-03` (não escalar a 60 pedidos/s) | 0 · 0 · 0 mudanças | Confirmada |

**O `TM-07` mantém-se, com uma condição:** só há elasticidade útil se houver CPU livre onde arrancar as réplicas. Sem ela, a configuração elástica serviu pior do que a fixa nas três repetições. Numa delas, a sobrecarga também esgotou a memória de uma réplica da configuração fixa: além de escalar, é preciso limitar os pedidos em espera.

Ensaio anterior do Daniel (`#57`, `2026-12-29`, 1 repetição, Staging num portátil; [dados e método](../../../ODSOFT/measurement/scaling-scripts.md#4-resultados-c-scale)):

| Cenário | Resultado | Leitura |
|---|---|---|
| `QA-ELAST-03` | A 60 pedidos/s, 2 réplicas chegaram (`p95` 113 ms, CPU 31 %) e a política não escalou | Comportamento pretendido |
| `QA-ELAST-01` | A 140 pedidos/s escalou o `lms-authnusers`, de 2 para 4. Réplicas saudáveis 61 s depois do comando, 0 % de erros | O gargalo foi bem escolhido; **o tempo não cumpre os 60 s** |
| `QA-ELAST-02` | De volta a 2 réplicas em 10 s | Sem contar a deteção, medida depois na `#55` |
| Efeito no desempenho | O `p95` do *login* desceu de 2236 para 1545 ms, mas o de ler um livro subiu de 47 para 157 ms. O `p95` global subiu de 333 para 449 ms | **Escalar deslocou o problema:** num só *host*, as réplicas novas tiram CPU aos vizinhos |

A última linha é a conclusão mais importante. Acrescentar réplicas só aumenta a capacidade se houver CPU livre; num *host* saturado, só a redistribui. Repetido com a ordem invertida, o efeito no *login* e nas leituras manteve-se, mas o global não, por isso o ganho continua por quantificar.

**Custo das réplicas adicionais**

| Custo | Por réplica | Limite |
|---|---|---|
| Memória | 300–550 MB, mesmo sem pedidos | O *host* de 8 GB não suporta dois serviços no máximo ao mesmo tempo com segurança |
| Ligações ao PostgreSQL | Até 10 (valor por omissão do HikariCP) | 100 por servidor: 4 réplicas usam 40, e uma *release* em paralelo pode somar outras tantas |
| Arranque | 1 a 3 minutos de CPU intensa | Agrava a falta de CPU precisamente durante o pico |
| Operação | Um processo externo a decidir | Tem de estar vigiado |

**Estimativa da poupança:** com um pico de 15 minutos por dia, manter um serviço em 4 réplicas são 96 horas de réplica por dia. Com elasticidade são cerca de 48,5 (2 réplicas o dia todo, mais 2 durante o pico), metade. É um cálculo e não uma medição, e supõe que o pico é diário; se for mais raro, a poupança só se aproxima um pouco mais dos 50 %.

**Limites ao que se pode escalar**

- **O que está a jusante não escala.** A BD de cada serviço e o *broker* são únicos. A partir de certo ponto, mais réplicas só aumentam a contenção na BD.
- **Fotografias.** Estão num volume local partilhado pelas réplicas do mesmo nó. Com vários nós, seria preciso armazenamento partilhado.
- **Pequenas *caches* por réplica:** as *feature flags* do `lms-authnusers` (500 ms) e as *releases* do `lms-books` *query* (2 s). Durante esse tempo, duas réplicas podem responder de forma diferente.

**Melhorias identificadas** (avaliadas, com a decisão sobre cada uma, na [revisão da `#58`](../../evaluation/add-review.md#2-iteração-3-à-luz-dos-resultados))

1. **Cumprir os 60 s:** manter uma terceira réplica preparada nas horas de maior procura, ou reduzir o arranque (imagem nativa, *CDS*). A primeira gasta memória; a segunda muda o processo de *build*. A `#55` mostrou que afinar os limiares não chega.
   - **Cumprir os 120 s:** contar as amostras de CPU baixa durante o *cooldown*. Feito em `2026-12-30` e confirmado na campanha oficial, mas não chega: era preciso contar o *cooldown* a partir da decisão, e não de as réplicas ficarem prontas. Feito na política `1.0` (`#57`), por medir.
   - **Limitar os *logins* em espera**, para a sobrecarga acabar em recusas rápidas e não em falta de memória.
   - **Não escalar sem CPU livre** no *host*. Feito na política `1.0` (`#57`) e [limitado ao laço automático na `1.1`](../../../ODSOFT/measurement/scaling-scripts.md#43-a-regra-da-cpu-do-host-falhou): numa escala feita antes do pico, recusou uma subida útil.
2. **Usar a profundidade das filas como gatilho** para os serviços cujo trabalho chega por eventos.
3. **Um limite global de réplicas** no *host*, em vez de um por serviço. Feito na política `1.0` (`#57`).
4. **Alertas para as DLQ e para a Outbox `FAILED`**, que são o risco indicado na secção 4.3. Feito em `2026-12-30`; falta a execução contínua no servidor (`#45`).

---

## 5. Modelos Visuais

### 5.1 Alternativas

![ALT_TM07_Elasticity.png](../Alternativas/ALT_TM07_Elasticity.png)

![ALT_TM09_Saga.png](../Alternativas/ALT_TM09_Saga.png)

### 5.2 `lms-lendings` — Nível 3

O serviço segue as mesmas quatro camadas da Clean Architecture. Não chama nenhum serviço por HTTP: tudo o que sabe de livros e leitores chega pela `Notify API`.

![VA_N3_Lendings.png](../Vista%20Arquitetural/VA_N3_Lendings.png)

![VI_N3_Lendings.png](../Vista%20Implementação/VI_N3_Lendings.png)

![VA_to_VI_N3_Lendings.png](../Manifestação/VA_to_VI_N3_Lendings.png)

| Componente | Classes (`pt.psoft.g1.psoftg1`) |
|---|---|
| Controllers | `LendingController`, `BookCopyLossController`, `LendingPolicyController`, `LendingEligibilityController`, `RecommendationController`, `FeatureController`, `ExperimentController` |
| Event Consumers | `EventConsumption` (só consome com a BD acessível), `ReplicaEventsConsumer` (cópias de livros, exemplares e leitores), `LendingSagaEventsConsumer` (RF2 e RF3), `LibrarySnapshotRequestConsumer` |
| Outbox | `OutboxWriter`, `OutboxRelay`, `OutboxHousekeeping`, `IdempotentEventProcessor` |
| Repositories | Interfaces Spring Data de empréstimos, perdas, políticas, cópias, funcionalidades, experiências e Outbox |
| Services | `LendingService`, `LendingEligibilityService`, `LendingPolicyService`, `LendingNumberAllocator`, `LendingEventPublisher`, `LendingHistoryService`, `LendingOverdueNotifier`, `BookCopyLossService`, `BookCopyLossTimeoutScheduler`, `ReaderClosureService`, `ReplicaService`, `RecommendationService`, `ExperimentService`, `FeatureSwitchService` |
| Domain | `Lending`, `LendingNumber`, `BookCopyLoss`, `LendingPolicySetting`, `StandardLendingPolicy`, `AdaptiveLendingPolicy`, `DynamicLendingPolicy`, `LendingPolicyResolver`, `BookReplica`, `BookCopyReplica`, `ReaderReplica`, `ExperimentRun`, `Bucket`, `FeatureSwitch` |

**Desvio à Clean Architecture:** os serviços usam diretamente as interfaces do Spring Data e o `OutboxWriter`, sem uma abstração própria. A dependência aponta para fora, e a VI mostra-o. Aceitámo-lo porque as duas escritas têm de estar na mesma transação JPA; trocar a tecnologia de persistência obrigaria a mexer nos serviços.

### 5.3 Outras vistas que respondem a esta iteração

- **VF_N2** (réplicas e nós) e **VA_N2_EventFlow** (quem publica e quem consome): [vistas arquiteturais](../architectural-views.md).
- **Vistas de Processos** de cada Saga, em três níveis, com os estados: [secções 6.2 a 6.4](../architectural-views.md#6-vista-de-processos-vp).

---

## 6. Checklist de Fecho da `ISSUE-05` (`#34`)

- [x] *Technical memo* de `ASR-ELAST` (`TM-07`): ajuste da capacidade, escala horizontal sem estado, uso parcimonioso do hardware e custo das réplicas.
- [x] Messaging via RabbitMQ (`TM-08`): *exchanges*, filas, *routing keys*, DLQ e repetições, com alternativas.
- [x] Saga (`TM-09`): coreografia e orquestração comparadas, com compensações.
- [x] Padrão comum das Sagas segundo as 10 regras, com nomes e esquemas dos eventos de pedido, confirmação, recusa e cancelamento.
- [x] Análise crítica de consistência eventual, idempotência e isolamento.
- [x] Vistas N3 do `lms-lendings` e diagramas de alternativas (`drawio/` + PNG).
- [x] Corrigir o caso de ordem dos eventos encontrado no `lms-lendings` (secção 4.1).
- [x] Corrigir o caso de ordem dos eventos encontrado no `lms-books` (secção 4.1, Rafael).
- [x] Medir os cenários `QA-ELAST-01..03` (`#55`): dois falham no tempo, um confirma-se.
- [x] Rever `TM-07`, `TM-08` e `TM-09` com esses resultados ([`#58`](../../evaluation/add-review.md)).
- [x] Repetir a medição com o protocolo congelado (`#55`, 3 repetições): mesmas conclusões.
- [ ] Repetir num *host* com folga (`#45`).
