# ADD Iteração 1 — Desempenho (`ASR-PERF`), API-led Connectivity (`ASR-API-LED`) e Decomposição (Strangler Fig, CQRS, Polyglot Persistence)

> **Issue:** `ISSUE-03` ([#32](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/32)) · **Cadeira:** ARQSOFT (Projeto 2)  
> **Autor:** Rafael Brandão (`1220879`)  
> **Critérios da Grelha P2:** `1.1` Alinhamento de Negócio & Migração · `1.2` ADD, Modelos Visuais & Alternativas · `1.3` Adoção de Padrões de Microserviços (**Strangler Fig**, **CQRS**, **Polyglot Persistence**)  
> **Estado:** 🟡 Implementada (`#35`, `#36`) e revista com as medições preliminares ([secção 3.7](#37-o-que-as-medições-disseram-destas-decisões)). Falta a medição oficial de carga (`#54`). Os valores dos cenários são pressupostos do grupo, justificados na [`#31`](../quality-scenarios.md).

Esta iteração é a primeira das três do P2: decompõe o sistema e fixa a fronteira externa. A [Iteração 2](add-iteracao-2-avail-compat.md) (Daniel) trata disponibilidade e compatibilidade; a Iteração 3 (`ISSUE-05`, Gonçalo) trata elasticidade, messaging e o padrão comum das Sagas.

---

## 1. Diagnóstico do Monólito e Âmbito da Migração (`ARQSOFT 1.1`)

### 1.1 Gargalos de desempenho e escalabilidade observados

| # | Problema | Evidência no repositório | Impacto em `ASR-PERF` / `ASR-ELAST` |
|---|---|---|---|
| **B1** | Um só processo e uma só BD para todos os domínios | [`Projeto_1/.../application.properties`](../../../../../Projeto_1/src/main/resources/application.properties) define um único `spring.datasource.url`; livros, leitores, empréstimos e utilizadores partilham o mesmo *pool* de ligações e o mesmo *pool* de *threads* HTTP. | Um pico de consultas ao catálogo disputa ligações e CPU com as escritas de empréstimos. Para aguentar o catálogo é preciso replicar a aplicação inteira, incluindo partes que não estão sob carga. |
| **B2** | Estatísticas calculadas a cada pedido sobre tabelas transacionais | [`BookController.java:228`](../../../../../Projeto_1/src/main/java/pt/psoft/g1/psoftg1/bookmanagement/api/BookController.java) (`GET /api/books/top5`) e [`GenreController.java:28-51`](../../../../../Projeto_1/src/main/java/pt/psoft/g1/psoftg1/genremanagement/api/GenreController.java) (`top5`, `avgLendingsPerGenre`, `lendingsPerMonthLastTwelveMonths`) agregam empréstimos com *joins* no momento do pedido. | O custo cresce com o histórico de empréstimos e repete-se em cada pedido, mesmo que o resultado só mude quando há novos empréstimos. |
| **B3** | Pesquisa por `LIKE` com *wildcard* inicial | [`SpringDataBookRepository.java:46-59`](../../../../../Projeto_1/src/main/java/pt/psoft/g1/psoftg1/bookmanagement/infrastructure/repositories/impl/SpringDataBookRepository.java): `LIKE %:genre%`, `LIKE %:title%` e uma *native query* por nome de autor com *join* a `BOOK_AUTHORS`. | Um índice B-tree não serve `LIKE '%x%'`: cada pesquisa percorre a tabela e faz *joins* livro–autor–género. É a operação que mais pesa no *mix* de carga (25% `POST /api/books/search`). |
| **B4** | Chamadas externas síncronas no caminho de escrita | [`BookServiceImpl.java:51`](../../../../../Projeto_1/src/main/java/pt/psoft/g1/psoftg1/bookmanagement/services/BookServiceImpl.java) enriquece o livro nas fontes bibliográficas configuradas (Google Books, Open Library, CrossRef) com `bibliographic.timeout-ms=3000` por fonte. | No pior caso, um `POST` prende uma *thread* durante 3 s × número de fontes. Como as leituras correm na mesma JVM, um pico de escritas lentas reduz as *threads* disponíveis para leituras. |
| **B5** | Estado local na instância (fotografias em disco) | [`FileStorageService.java:61`](../../../../../Projeto_1/src/main/java/pt/psoft/g1/psoftg1/shared/services/FileStorageService.java) grava em `file.upload-dir`, uma pasta local. | As instâncias não são intercambiáveis: uma fotografia carregada numa réplica não existe nas outras. Impede a escalabilidade horizontal sem armazenamento partilhado. |
| **B6** | `lms-books` fornecido: uma BD por instância, sincronizadas por filas temporárias | [`application-instance1.properties`](../../../../services/lms-books/src/main/resources/application-instance1.properties) (`books_1`) e `instance2` (`books_2`); [`RabbitmqClientConfig.java`](https://github.com/RafaelBrandao04/psoft-project-2026-1/blob/8bc10ea233cba915b7173599851ba8fc77b114d5/Projeto_2/services/lms-books/src/main/java/pt/psoft/g1/psoftg1/configuration/RabbitmqClientConfig.java) usa `AnonymousQueue` (removido na `#35`). | Cada réplica tem a sua cópia completa e aplica as escritas das outras por eventos que se perdem se a réplica estiver em baixo (filas *auto-delete*). As cópias divergem e não há uma fonte de verdade; acrescentar uma réplica obriga a uma BD nova vazia. |

**Perfil de carga:** o *mix* do [protocolo de medição](../../../ODSOFT/measurement/measurement-protocol.md) (`ISSUE-18`) tem **90% de leituras sobre o catálogo** (50% `GET /api/books/{isbn}`, 25% pesquisa, 15% autores) e 10% de autenticação ou escrita. O gargalo dominante em pico é portanto a leitura do catálogo (B1, B2, B3), não a escrita.

### 1.2 Capacidades de negócio e microserviços

| Capacidade de negócio | Origem no P1 | Microserviço no P2 | Responsável | Funcionalidade P1 preservada |
|---|---|---|---|---|
| Catálogo (livros, autores, géneros) e inventário de exemplares | `bookmanagement`, `authormanagement`, `genremanagement` | `lms-books` (lados *command* e *query*, `TM-01`) | Rafael (`#35`) | Fontes bibliográficas configuráveis em *setup time* |
| Leitores, interesses e notificações | `readermanagement` | `lms-readers` | Daniel (`#37`) | Notificações email/SMS/webhook configuráveis |
| Contas e autenticação | `usermanagement`, `auth` | `lms-authnusers` | Daniel (`#37`) | — |
| Empréstimos, políticas e multas | `lendingmanagement` | `lms-lendings` | Gonçalo (`#39`) | Políticas de empréstimo configuráveis |

Os três RF do P2 atravessam estas fronteiras: RF1 (catálogo + interesses), RF2 (leitores + empréstimos + contas) e RF3 (empréstimos + inventário + leitores). Ficam todos como processos coreografados (Sagas), com o pedido único a entrar pelo serviço dono do agregado que inicia o processo (`TM-03`).

### 1.3 Âmbito e ordem da migração progressiva

A migração é feita por contexto delimitado, desviando rotas no *gateway* (Strangler Fig, `TM-03`). A ordem segue o impacto em `ASR-PERF` e o acoplamento de cada contexto:

1. **Catálogo (`lms-books`)** — é onde está a carga (90% do *mix*) e já existe um serviço base fornecido. É o primeiro a ganhar CQRS.
2. **Leitores e contas (`lms-readers`, `lms-authnusers`)** — dependências diretas dos RF1 e RF2; a autenticação JWT *stateless* deixa os outros serviços validar tokens sem chamar `lms-authnusers`.
3. **Empréstimos (`lms-lendings`)** — o contexto mais acoplado (lê catálogo, leitores e políticas). Migra por último porque precisa dos eventos dos outros três já estáveis.

**Fora do âmbito:** não se replicam os *endpoints* do P1 em todos os serviços: cada um migra para o serviço dono dos dados. Durante a migração, o que faltava foi servido pelo monólito através da rota por omissão do *gateway* (Secção 5.3), como a grelha pede: *"progressive migration approach, not full feature replication"*. As últimas rotas a migrar foram as estatísticas e as políticas de empréstimo ([capacidades do P1](../functional-requirements/p1-capacidades.md)).

---

## 2. Drivers e Cenários de Qualidade (`ASR-PERF` e `ASR-API-LED`)

> **Valores (`#31`):** os marcados `[PRESSUPOSTO #31]` são pressupostos do grupo, sem resposta do PO. A razão de cada um está em [quality-scenarios.md](../quality-scenarios.md#2-pressupostos-de-negócio).

| ID | ASR (`C2`) | Fonte | Estímulo | Artefacto | Ambiente | Resposta | Medida |
|---|---|---|---|---|---|---|---|
| **QA-PERF-01** | `ASR-PERF` | Leitores e bibliotecários | Pico de pedidos acima de `Y` com o *mix* padrão (90% leituras) | Catálogo (`lms-books`) | Produção, ≥2 réplicas, mesmo *hardware* que o *baseline* | Os pedidos são servidos sem erros | `[PRESSUPOSTO #31]` Débito ≥ 1,25× o do P1 **ou** p95 ≤ 0,75× o do P1, no mesmo *hardware*; erros < 1% |
| **QA-PERF-02** | `ASR-PERF` | Bibliotecário | Escritas no catálogo (`POST`/`PATCH /api/books`) durante um pico de leitura | `lms-books` *command* | Pico de leitura em curso | As escritas não são atrasadas pelas leituras | `[PRESSUPOSTO #31]` p95 das escritas ≤ 300 ms com o pico de leitura ativo |
| **QA-PERF-03** | `ASR-PERF` | Bibliotecário | Alteração confirmada no catálogo | Modelo de leitura (`TM-01`) | Carga nominal / pico | A alteração fica visível nas consultas | `[PRESSUPOSTO #31]` Atraso de propagação p95 ≤ 1 s (nominal) e ≤ 5 s (pico) |
| **QA-API-01** | `ASR-API-LED` | Equipa de desenvolvimento | Uma capacidade muda de serviço (ex.: empréstimos saem do monólito para `lms-lendings`) | *Gateway* (camada *Experience*) | Evolução / coexistência | Os clientes continuam a usar os mesmos *paths* | 0 alterações nos clientes; só muda a configuração de rotas |
| **QA-API-02** | `ASR-API-LED` | Bibliotecário | Processo de negócio que envolve vários serviços (RF1–RF3) | Camada *Process* | Operação normal | O processo inicia-se com um único pedido | 1 pedido por processo, com `202 Accepted` e `Location` para o estado |
| **QA-API-03** | `ASR-API-LED` | Equipa de desenvolvimento | Alteração de uma regra de negócio | *Gateway* | Evolução | O *gateway* não é alterado nem reimplantado | 0 regras de negócio na configuração do *gateway* (verificável por inspeção) |

---

## 3. Processo ADD 3.0 — Iteração 1 (`ARQSOFT 1.2`)

### 3.1 Passo 2 — Objetivo e drivers
- **Objetivo:** decompor o monólito em serviços que escalem de forma independente onde está a carga (catálogo), fixar o ponto de entrada único dos clientes e a forma de migrar progressivamente sem os afetar.
- **Drivers:** `ASR-PERF` (`QA-PERF-01..03`), `ASR-API-LED` (`QA-API-01..03`), `ASR-COMPAT` (clientes P1 não afetados; detalhado na Iteração 2), `ASR-ELAST` (escalar só o necessário; detalhado na Iteração 3) e as capacidades P1 a preservar (Secção 1.2).

### 3.2 Passo 3 — Elementos a refinar
O sistema inteiro (monólito P1 + serviços fornecidos), a fronteira externa (`/api/**`) e, em detalhe, o serviço de catálogo `lms-books`.

### 3.3 Passo 4 — Táticas e conceitos de desenho

| Driver | Categoria SEI | Tática | Concretização |
|---|---|---|---|
| `ASR-PERF` | *Manage Resources* | **Maintain Multiple Copies of Data** | Modelo de leitura desnormalizado (CQRS, `TM-01`) numa BD própria (`TM-02`). |
| `ASR-PERF` | *Manage Resources* | **Maintain Multiple Copies of Computations** / **Introduce Concurrency** | Réplicas *stateless* de cada lado do `lms-books` atrás do Traefik; o lado *query* escala sem o *command*. |
| `ASR-PERF` | *Control Resource Demand* | **Increase Resource Efficiency** | Um documento por livro com autores e género embutidos: uma consulta por chave, sem *joins* (B3). Estatísticas sobre cópias mantidas por eventos no lado *query*, em vez de *joins* na BD transacional (B2). |
| `ASR-PERF` | *Control Resource Demand* | **Bound Execution Times** | *Timeout* por fonte bibliográfica (mantido do P1) e chamadas externas só no lado *command* (B4 deixa de afetar leituras). |
| `ASR-PERF` / `ASR-ELAST` | *Manage Resources* | **Schedule Resources** | Escalar *command* e *query* separadamente, de acordo com a procura de cada um. |
| `ASR-API-LED` | *Reduce Coupling* | **Use an Intermediary** | Traefik como camada *Experience*: único ponto de entrada, encaminhamento por *path* e método. |
| `ASR-API-LED` | *Reduce Coupling* | **Encapsulate** / **Restrict Dependencies** | Cada serviço expõe a sua API de sistema e esconde a BD; os clientes só conhecem o *gateway*. |
| `ASR-API-LED` / `ASR-COMPAT` | *Defer Binding* | **Runtime Registration** | Rotas declaradas por *labels* e configuração dinâmica do Traefik: mudar o destino de um *path* não exige *rebuild* de nenhum serviço (Strangler Fig). |

**Táticas vs. drivers** (mesmo formato da aula de ADD, slide 83): um `X` indica que a tática contribui para o driver; a última linha dá o conceito de desenho que a concretiza.

| Driver | Split module by domain | Multiple copies of data | Multiple copies of computations | Schedule resources | Use an intermediary | Runtime registration |
|---|:-:|:-:|:-:|:-:|:-:|:-:|
| `ASR-PERF` | - | X | X | X | - | - |
| `ASR-ELAST` (uso parcimonioso de *hardware*) | X | X | X | X | - | - |
| `ASR-API-LED` | X | - | - | - | X | X |
| `ASR-COMPAT` | - | - | - | - | X | X |
| **Conceito de desenho** | DDD (contextos delimitados, Secção 1.2) | CQRS + Polyglot (`TM-01`, `TM-02`) | Réplicas *stateless* | *Deployment patterns* (Iteração 3) | API Gateway (`TM-03`) | Strangler Fig (`TM-03`) |

**Conceitos arquiteturais** (slide 84): as alternativas consideradas por driver e a seleção; a avaliação de cada uma está na Secção 3.4.

| Requisito / Driver | Alternativa 1 | Alternativa 2 | Alternativa 3 | Alternativa 4 | Alternativa 5 | Seleção |
|---|---|---|---|---|---|---|
| `ASR-PERF`: leituras do catálogo | Replicar o monólito | N réplicas sobre uma BD | *Cache* à frente do serviço | Réplicas de leitura PostgreSQL | CQRS | **5** (com 2 no lado *command*) |
| `ASR-PERF` / `ASR-ELAST`: modelo de leitura | PostgreSQL desnormalizado | Redis | Elasticsearch | MongoDB | — | **4** |
| `ASR-API-LED` / `ASR-COMPAT`: entrada e migração | Reescrita total | Três camadas físicas | *Gateway* com lógica | Camadas lógicas, Traefik só encaminha, Strangler Fig | — | **4** |

### 3.4 Alternativas e Technical Memos

#### Decisão `TM-01` — Separação de leituras e escritas no catálogo (`ASR-PERF`)

| Alternativa | Prós | Contras e riscos | Custo | Decisão |
|---|---|---|---|---|
| **A1.1 — Replicar o monólito atrás de um *load balancer*** | Nenhuma alteração de código. | Mantém B1 (a BD partilhada passa a ser o gargalo), B5 impede réplicas intercambiáveis e escala-se tudo para aliviar só o catálogo (contra `ASR-ELAST`). | Baixo | Rejeitada |
| **A1.2 — `lms-books` com N réplicas sobre uma única BD PostgreSQL** | Simples; consistência forte. | Leituras e escritas continuam na mesma BD com *joins* livro–autor–género. Mais réplicas da aplicação não escalam a BD. | Baixo | Parcial: é o lado *command* |
| **A1.3 — *Cache* (*cache-aside*) à frente do `lms-books`** | Muito rápido para consultas repetidas por ISBN. | Invalidação entre réplicas; *cache* vazia no início de cada pico; a pesquisa paginada com filtros (25% do *mix*) quase não beneficia. | Médio | Rejeitada (melhoria futura possível sobre o lado *query*) |
| **A1.4 — Réplicas de leitura PostgreSQL (*streaming replication*)** | Mesmo modelo; pouca alteração de código. | O modelo continua normalizado (os *joins* ficam); exige configurar replicação; o atraso de replicação existe na mesma, sem o ganho da desnormalização. | Médio | Rejeitada |
| **A1.5 — CQRS: lados *command* e *query* separados, com modelo de leitura desnormalizado alimentado por eventos** | Escala leituras e escritas de forma independente; o modelo de leitura tem a forma das respostas (sem *joins*); as estatísticas passam a ser mantidas por eventos. | Consistência eventual; dois modelos para manter; projeção a reconstruir se mudar de forma; mais infraestrutura. | Médio-Alto | **SELECIONADA** |

![ALT_TM01_CQRS.png](../Alternativas/ALT_TM01_CQRS.png)

**Technical Memo `TM-01`**

| Campo | Conteúdo |
|---|---|
| **Issue** | Os picos de leitura do catálogo degradam as escritas e obrigam a escalar o sistema inteiro (B1–B4, B6). |
| **Problem** | Como servir picos de leitura do catálogo acima de `Y` sem degradar as escritas nem escalar o sistema inteiro? |
| **Summary of solution** | Adotar as táticas *Maintain Multiple Copies of Data* e *of Computations*: separar o `lms-books` em lados *command* e *query* (CQRS), com réplicas de cada lado escaladas de forma independente. |
| **Factors** | • 90% do *mix* de pedidos é leitura do catálogo (`QA-PERF-01`).<br/>• As escritas não podem degradar durante um pico de leitura (`QA-PERF-02`).<br/>• A propagação de uma alteração às leituras tem um limite (`QA-PERF-03`).<br/>• O *hardware* deve ser usado com parcimónia (`ASR-ELAST`).<br/>• As consultas atuais fazem *joins* livro–autor–género e estatísticas agregadas a cada pedido (B2, B3). |
| **Solution** | 1. **Um código, dois papéis de *deployment*:** o mesmo artefacto `lms-books` arranca no papel *command* (por omissão) ou *query* (perfil Spring `query`). Um filtro do *component scan* ([`CatalogRoleFilter`](../../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/configuration/CatalogRoleFilter.java)) carrega só os componentes do papel, e cada papel exclui a autoconfiguração da BD do outro. Uma imagem, um pipeline (`ISSUE-13`), dois serviços no *deployment* (`lms-books-command`, `lms-books-query`).<br/>2. **Lado *command*:** `POST`/`PUT`/`PATCH`/`DELETE` de livros, autores e exemplares, o enriquecimento nas fontes bibliográficas (B4 fica só aqui), as fotografias e o início do RF1 (`POST /api/genres/consolidations`). Modelo normalizado em PostgreSQL (`books_1`), partilhado por todas as réplicas *command* (resolve B6). Cada alteração publica, na mesma transação, um evento de catálogo com o estado completo e a versão do agregado pela Transactional Outbox (Iteração 2, `TM-04`).<br/>3. **Lado *query*:** os `GET` de livros, autores e exemplares e a pesquisa `POST /api/books/search`. Modelo desnormalizado em MongoDB (`TM-02`), atualizado por um consumidor numa fila durável partilhada pelas réplicas *query* (`lms.books.query.catalog.queue`, *competing consumers*: cada evento é aplicado uma vez).<br/>4. **Idempotência e ordem:** cada documento guarda a versão do agregado; um evento só é aplicado se a versão for superior à guardada (*upsert* condicional). Cobre entregas repetidas e fora de ordem sem tabela de eventos processados.<br/>5. **Ler o que se escreveu:** a resposta `201` do lado *command* devolve a vista completa e o `ETag`, e o `ETag` do lado *query* é a mesma versão, por isso um `PATCH` com `If-Match` funciona com o valor lido em qualquer dos lados.<br/>6. **Reconstrução do modelo de leitura:** o relay da Outbox não guarda eventos que não tenham fila, e um MongoDB que volta depois de uma falha pode voltar vazio ou sem as últimas escritas. Por isso cada réplica *query* verifica o MongoDB no arranque e de 10 em 10 s, e publica `CatalogSnapshotRequested` quando o modelo está vazio ou depois de uma falha de acesso. O lado *command* republica o estado atual de todos os agregados (eventos `*Updated` com motivo `SNAPSHOT`), que a projeção aplica pela mesma regra de versões, e cada réplica *command* junta os pedidos simultâneos que recebe (no máximo um *snapshot* por réplica *command* em cada 30 s).<br/>7. **Estatísticas:** `top5`, médias por género e sugestões dependem de empréstimos e de leitores. Ficaram no monólito até o `lms-lendings` publicar `LendingCreated`/`LendingReturned`; agora o lado *query* guarda um documento por empréstimo e os interesses de cada leitor, numa fila própria, e agrupa-os no MongoDB sem *joins* (B2). Os contadores previstos foram rejeitados, porque não distinguem um evento repetido de um empréstimo novo. O histórico anterior é pedido com `LibrarySnapshotRequested` ([detalhe](../functional-requirements/p1-capacidades.md#2-estatísticas-e-sugestões)). |
| **Motivation** | 90% do *mix* é leitura do catálogo. Separar os lados permite pôr réplicas onde está a procura e libertá-las depois, e tira as leituras da BD transacional. |
| **Alternatives** | A1.1–A1.4 (tabela acima). A A1.2 não é abandonada: é o lado *command*. |
| **Pending issues** | • **Consistência eventual:** entre o *commit* e a projeção há um atraso (outbox ≤ 1 s + consumo), medido em `QA-PERF-03`. Um `GET` logo após um `POST` pode ainda não ver a alteração (no ensaio local, ~200 ms).<br/>• **Dois modelos:** cada alteração de forma de uma vista exige alterar a projeção e reconstruí-la. A reconstrução é o mesmo *snapshot* do ponto 6: basta apagar o modelo de leitura, sem reiniciar réplicas.<br/>• **Custo do *snapshot*:** republica todos os agregados; é a operação mais cara da recuperação e cresce com o catálogo. Medido em [`EXP-AVAIL-03`](../../evaluation/availability-experiments.md): 21,9–30,6 s para cerca de 6 000 livros, com cada réplica *command* a republicar tudo.<br/>• **Versões e recriação da BD *command*:** se a BD `books_1` for recriada (só acontece em desenvolvimento, com o perfil `bootstrap`), as versões recomeçam e o modelo de leitura ignora os eventos até ser apagado. Em produção a BD não é recriada.<br/>• **Custo das estatísticas:** cada pedido agrupa os empréstimos do período; o `top5` de autores percorre todos. Deixou de competir com as escritas, mas cresce com o histórico e ainda não foi medido.<br/>• **Mais infraestrutura:** um MongoDB e mais um serviço no *deployment*; a `EXP-PERF-01` mostrou isolamento, e não rapidez (secção 3.7). |

#### Decisão `TM-02` — Tecnologia do modelo de leitura (Polyglot Persistence)

| Alternativa | Prós | Contras e riscos | Custo | Decisão |
|---|---|---|---|---|
| **A2.1 — PostgreSQL (BD ou esquema separado, tabelas desnormalizadas / JSONB)** | Uma só tecnologia para operar; JSONB permite documentos. | Pesquisa por texto e evolução da forma dos documentos menos naturais; não acrescenta nada que justifique um segundo PostgreSQL em vez do A1.4. | Baixo | Rejeitada |
| **A2.2 — Redis** | Leitura em memória, a mais rápida por chave. | Pesquisas por título, género e autor exigem índices secundários mantidos à mão (ou módulos extra); o catálogo inteiro em memória custa RAM (`ASR-ELAST`); persistência mais frágil. | Médio | Rejeitada como modelo principal (possível *cache*) |
| **A2.3 — Elasticsearch / OpenSearch** | A melhor pesquisa de texto. | JVM pesada (≥1–2 GB de RAM só para o motor), contra o uso parcimonioso de *hardware*; operação complexa. | Alto | Rejeitada |
| **A2.4 — MongoDB** | O documento tem a forma da resposta (livro com autores e género embutidos); consulta por chave sem *joins*; índices compostos e de texto para a pesquisa; acrescentar campos a uma vista não exige migração de esquema. | Mais uma tecnologia para operar (cópias de segurança, monitorização); sem transações com a BD do lado *command*; o esquema passa a viver no código. | Médio | **SELECIONADA** |

**Technical Memo `TM-02`**

| Campo | Conteúdo |
|---|---|
| **Issue** | O modelo de leitura do `TM-01` precisa de uma BD própria. |
| **Problem** | Que tecnologia guarda o modelo de leitura do catálogo, sabendo que as consultas dominantes são por chave (ISBN, número de autor) e por filtros de texto (título, género, nome de autor)? |
| **Summary of solution** | Polyglot Persistence: MongoDB no lado *query*, PostgreSQL no lado *command*. |
| **Factors** | • Cada resposta junta livro, autores e género.<br/>• A pesquisa é por campos com texto (título, nome de autor).<br/>• A forma das vistas vai mudar com as funcionalidades migradas.<br/>• A memória disponível é limitada (`ASR-ELAST`). |
| **Solution** | MongoDB 7.0.14 (versão fixa, sem `:latest`), uma BD `books_query` com as coleções `book_views` (`_id` = ISBN, título, descrição, género, autores `{número, nome}` embutidos, fotografia, versão), `author_views` (`_id` = número, nome, biografia, fotografia, versão) e `copy_views` (`_id` = identificador do exemplar, ISBN, estado, empréstimo, versão). Índices em `title`, `genre`, `authors.authorNumber`, `authors.name`, no nome do autor e no ISBN do exemplar, criados no arranque e recriados antes de cada *snapshot*. O modelo é descartável: mesmo que se perca o volume, reconstrói-se com o *snapshot* do `TM-01`. |
| **Motivation** | É a única alternativa que dá, ao mesmo tempo, consultas sem *joins* com a forma das respostas, pesquisa por campos com índices e evolução de esquema sem migrações, com um consumo de memória compatível com `ASR-ELAST`. |
| **Alternatives** | A2.1–A2.3 (tabela acima). |
| **Pending issues** | • A equipa passa a operar duas tecnologias de BD, sem ganho de rapidez que o compense: com índices equivalentes, a A2.1 empata (secção 3.7).<br/>• Não há integridade referencial no modelo de leitura: um autor renomeado exige atualizar todos os documentos de livros onde aparece (feito pelo consumidor do evento de autor).<br/>• Em *deployment* local corre uma instância; a alta disponibilidade (*replica set*) fica como evolução e é discutida na Iteração 2. |

#### Decisão `TM-03` — API-led Connectivity e migração por Strangler Fig (`ASR-API-LED`, `ASR-COMPAT`)

| Alternativa | Prós | Contras e riscos | Custo | Decisão |
|---|---|---|---|---|
| **A3.1 — Reescrita total (*big bang*)** | Sem período de coexistência. | Risco máximo: tudo muda de uma vez; nenhum valor entregue até ao fim; regressões difíceis de isolar. | Muito alto | Rejeitada |
| **A3.2 — API-led com três camadas físicas (serviço *Experience*/BFF, serviços *Process* orquestradores, APIs de sistema)** | Forma canónica do API-led; reutilização explícita dos processos. | Mais dois saltos de rede por pedido (latência, contra `ASR-PERF`); os orquestradores centralizam a lógica das Sagas (o critério do docente favorece coreografia); mais serviços a correr (`ASR-ELAST`). | Alto | Rejeitada |
| **A3.3 — *Gateway* com lógica (composição de respostas, regras de negócio em filtros)** | Um só sítio para compor dados de vários serviços. | Intermediário com lógica de negócio (*smart pipe*): cada mudança de regra obriga a reimplantar o *gateway*, que passa a ser um ponto de acoplamento (viola `QA-API-03`). | Médio | Rejeitada |
| **A3.4 — Camadas API-led lógicas: Traefik como *Experience* (só encaminhamento), *Process* nos serviços donos do processo (Sagas coreografadas), APIs de sistema por serviço; Strangler Fig por rotas no Traefik com o monólito como destino por omissão** | Um só salto extra (o *gateway*); clientes P1 inalterados; migração rota a rota; o *gateway* não tem lógica. | A lógica de cada processo fica repartida pelos serviços que participam (mais difícil de ver de ponta a ponta); sem composição no *gateway*, quem precisa de dados de vários serviços faz vários pedidos. | Médio | **SELECIONADA** |

![ALT_TM03_APILED.png](../Alternativas/ALT_TM03_APILED.png)

**Technical Memo `TM-03`**

| Campo | Conteúdo |
|---|---|
| **Issue** | A estratégia SOA impõe API-led connectivity e a migração não pode afetar os clientes do P1. |
| **Problem** | Como cumprir a estratégia SOA de API-led connectivity e migrar progressivamente sem afetar os clientes e sem acrescentar saltos que penalizem `ASR-PERF`? |
| **Summary of solution** | Adotar as táticas *Use an Intermediary* e *Runtime Registration*: camadas API-led lógicas, com o Traefik como única entrada (só encaminha) e Strangler Fig por rotas, com o monólito como destino por omissão. |
| **Factors** | • Os clientes do P1 não podem mudar (`QA-COMPAT-01`).<br/>• Cada capacidade tem de poder mudar de serviço sem afetar os outros (`QA-API-01`).<br/>• Os processos RF1–RF3 atravessam vários serviços (`QA-API-02`).<br/>• Uma mudança de regra de negócio não pode tocar no *gateway* (`QA-API-03`).<br/>• Cada salto de rede extra pesa na latência (`ASR-PERF`). |
| **Solution** | 1. **Experience API:** o Traefik é o único ponto de entrada (`/api/**`). Encaminha por *path* e método, faz balanceamento e *health checks*, e mais nada. Os *paths* e contratos do P1 mantêm-se.<br/>2. **Process APIs:** cada processo que atravessa serviços tem um *endpoint* próprio no serviço dono do agregado que o inicia: RF1 `POST /api/genres/consolidations` (`lms-books-command`), RF2 `POST /api/readers/{year}/{seq}/closure-requests` (`lms-readers`), RF3 no `lms-lendings`. Respondem `202 Accepted` com `Location` para o recurso de estado e seguem por coreografia (eventos), sem orquestrador central.<br/>3. **System APIs:** os recursos de cada serviço sobre os seus próprios dados (`/api/books`, `/api/authors`, `/api/genres`, `/api/readers`, `/api/users`, `/api/lendings`) e os eventos de domínio que publica.<br/>4. **Strangler Fig:** cada contexto migrado ganha regras de rota com prioridade alta; o monólito P1 fica como destino da regra por omissão (prioridade mínima) até à última migração. Migrar é mudar rotas, não clientes (Secção 5.3). |
| **Motivation** | Mantém a separação de responsabilidades do API-led (experiência / processo / sistema) sem pagar os saltos e o acoplamento de camadas físicas. O mesmo *gateway* serve de fachada do Strangler Fig, por isso a migração e o API-led partilham o mesmo mecanismo. |
| **Alternatives** | A3.1–A3.3 (tabela acima). |
| **Pending issues** | • **Duas fontes de verdade durante a coexistência:** quando um contexto migra, o monólito guarda uma cópia que deixa de ser atualizada. As funcionalidades que ficam no monólito e leem esse contexto veem dados antigos: aconteceu com as estatísticas entre a migração de `/api/lendings` e a delas. Mitiga-se desviando juntas as rotas que leem e escrevem o mesmo contexto.<br/>• **Granularidade das rotas:** um *prefix* nem sempre coincide com um contexto (`/api/books/top5` depende de empréstimos). Resolveu-se com a projeção do lado *query* (`TM-01`).<br/>• **Fim da coexistência:** já nenhuma rota de negócio depende do monólito. Continua no ambiente local como destino por omissão e *baseline* das comparações; não faz parte dos ambientes Dev, Staging e Produção.<br/>• **Ponto único de entrada:** o Traefik passa a ser crítico; corre replicado em produção (Iteração 2). |

### 3.5 Passos 5 e 6 — Instanciação e vistas

Cada decisão fica instanciada numa vista (Secção 5) e rastreada até ao driver, no formato do *ADD Case Study LMS*. O conjunto completo das vistas, e porque é que cada uma existe, está em [architectural-views.md](../architectural-views.md).

| Decisão | Vista resultante | Rastreabilidade |
|---|---|---|
| `TM-01` CQRS | VA_N2 (`Books Command` / `Books Query`, Secção 5.2); VP_N2 CreateBook (Secção 5.6) | `QA-PERF-01..03` → *Maintain Multiple Copies of Data/Computations* → `lms-books` *command* + *query* com réplicas → leituras escalam sem as escritas, com Δt de inconsistência medido |
| `TM-02` MongoDB | VI_N2 e Manifestação N2 (Secção 5.2) | `QA-PERF-01`, `ASR-ELAST` → *Increase Resource Efficiency* → `book_views` em MongoDB → consulta por chave sem *joins* |
| `TM-03` API-led + Strangler Fig | VA_N2 (`API Gateway`, `Legacy Monolith` tracejado); rotas (Secção 5.3); camadas (Secção 5.4) | `QA-API-01..03`, `QA-COMPAT-01` → *Use an Intermediary* + *Runtime Registration* → Traefik com rotas por prioridade → migrar é mudar rotas, não clientes |

### 3.6 Passo 7 — Estado das decisões e verificação

| Decisão | Concretização em código | Verificação planeada | Estado |
|---|---|---|---|
| CQRS no catálogo (`TM-01`) | `ISSUE-06` (`#35`): papéis *command*/*query*, projeção por eventos com versões, *snapshot* automático | `EXP-PERF-01` (`#54`): P1 vs. P2 com 1 e ≥2 réplicas *query*; atraso de propagação (`QA-PERF-03`) | Implementado; testes de integração do lado *query* com MongoDB real (Testcontainers) e contrato dos eventos (Pact). Medição oficial feita (secção 3.7): cumpre o isolamento e a propagação, não cumpre o `QA-PERF-01` |
| MongoDB no lado *query* (`TM-02`) | `ISSUE-06` (`#35`) | Idem; consultas por ISBN e pesquisa medidas separadamente | Implementado; idem |
| *Process API* com `202` (`TM-03`) | RF1 `ISSUE-07` (`#36`), RF2 `#38`, RF3 `#40` | Testes de integração das Sagas (caminho feliz, falha, *timeout*) | RF1 implementado e verificado ([rf1-consolidacao-genero.md](../functional-requirements/rf1-consolidacao-genero.md)), tal como o RF2 ([rf2-encerramento-leitor.md](../functional-requirements/rf2-encerramento-leitor.md)) e o RF3 ([rf3-perda-exemplar.md](../functional-requirements/rf3-perda-exemplar.md)) |
| Strangler Fig no Traefik (`TM-03`) | `ISSUE-06` (`#35`): [`infra/gateway`](../../../../infra/gateway/) e etiquetas no compose do `lms-books`; ambientes da `ISSUE-14` (`#43`) | Coleção P1 executada contra o *gateway* sem alterações (`QA-API-01`, `QA-COMPAT-01`) | Implementado em local (`dev-up.sh`); ensaio ponta a ponta pelo *gateway* com escrita, leitura no lado *query*, exemplares, estatísticas e políticas. Coleção P1 executada nos dois sistemas (secção 3.7) |
| Fotografias fora da instância (B5) | `ISSUE-06` (`#35`): volume `books_uploads` partilhado pelas réplicas *command* | Carregar numa réplica e ler noutra | Implementado; ver limite abaixo |

**Limite assumido para B5:** um volume Docker partilhado resolve o caso de um só *host*. Com vários *hosts* (Swarm multi-nó) é preciso armazenamento de objetos (ex.: MinIO/S3), que fica como evolução documentada.

### 3.7 O que as medições disseram destas decisões

**Desempenho.** Medição oficial do Daniel (`#54`, protocolo `v1.0-frozen`, `n = 3`, medianas, 0 erros), com 10 livros e 60 pedidos/s no pico ([dados](../../evaluation/performance-experiments.md#21-resultados-v10-frozen-n--3-noite-de-2026-12-30-para-31)). Substitui o ensaio de `2026-12-29`, que dava vantagem ao P2 na consulta por ISBN: não se confirmou.

| Cenário (`p95`) | P1 | P2, 1 réplica | P2, 2 réplicas | Leitura |
|---|---:|---:|---:|---|
| `QA-PERF-01`: total no pico ≤ 0,75× o do P1 | 86 ms | 95 ms (1,10×) | 117 ms (1,37×) | **Não cumprido.** O débito é igual, porque nenhuma configuração satura |
| — livro por ISBN, no pico | 9,4 ms | 11,4 ms | 18,8 ms | Mais lento no P2 |
| — pesquisa, no pico | 12,6 ms | 12,8 ms | 19,0 ms | Igual com 1 réplica, mais lenta com 2 |
| `QA-PERF-02`: escritas no pico ≤ 300 ms | 24 ms | 37 ms | 62 ms | **Cumprido** |
| — quanto a escrita abranda no pico | 2,3× | 1,4× | 1,1× | O isolamento que o `TM-01` procurava |
| `QA-PERF-03`: propagação no pico ≤ 5 s | Não se aplica | 0,36 s | 0,36 s | **Cumprido** com folga; não cresce com a carga |

Com 5 012 livros ([`C-CATALOG`](../../evaluation/performance-experiments.md#24-pesquisa-num-catálogo-grande-c-catalog)), a pesquisa tem `p95` de 1,87 ms no MongoDB e de 1,72 ms no PostgreSQL com índices equivalentes: um **empate**. Sem esses índices, o PostgreSQL sobe para 11,13 ms.

**O que muda nas decisões:**

- **`TM-01` mantém-se, mas a hipótese da rapidez foi refutada.** O que o CQRS deu foi isolamento:
  - **de carga:** a escrita quase não abranda no pico, embora em valor absoluto o P1 continue a ser mais rápido;
  - **de falhas:** com o MongoDB em baixo, criar livros, consultar leitores e fazer *login* continuam sem um único erro ([medição](../../evaluation/availability-experiments.md)).

  O preço é real: mais um modelo, 0,36 s de atraso e parte das 6 a 10 vezes mais memória do P2. **Reabre-se a decisão** se o isolamento deixar de ser pedido: sem picos de leitura e sem exigência de disponibilidade nas escritas, a A1.2 chega.
- **`TM-02` mantém-se, sem o argumento da rapidez.** O que acelera a pesquisa é o índice, e não a base de dados.
  - **Trocar para a A2.1 (PostgreSQL) não tinha ganho medido.** Tirava uma tecnologia da operação, mas obrigava a refazer a projeção, os índices e a reconstrução do modelo, e a repetir as campanhas de falha que os validaram.
  - **O que o MongoDB deu de facto:** as estatísticas e as sugestões do P1 juntaram-se ao modelo de leitura sem migrações de esquema.
  - **Num projeto novo começava-se pela A2.1**, com os índices de pesquisa, e só se mudava com uma necessidade medida.
- **A A1.3 (*cache*) continua rejeitada:** só melhorava a consulta por ISBN, que já demora menos de 20 ms.
- **O que pesa no `p95` é o *login*** (181 a 240 ms no P2), que nem o CQRS nem o MongoDB tocam. O ganho seguinte está no `lms-authnusers` (`TM-07`), e não em mais réplicas do catálogo.
- **A segunda réplica paga-se pela disponibilidade, e não pela latência:** acrescenta 22 ms ao `p95`, mas sem ela a queda de uma réplica para as leituras.

**Limites:** uma só máquina, com o gerador de carga ao lado; o P1 usa H2 em memória e o P2 bases de dados em disco; nenhuma carga saturou os sistemas, por isso a capacidade máxima dos dois não foi comparada.

**Disponibilidade.** A campanha da `#56` já tinha alterado três pontos destas decisões: o consumo sem MongoDB, o *snapshot* e a configuração do *gateway* ([detalhe](../../evaluation/availability-experiments.md#3-o-que-os-resultados-mudaram-na-arquitetura)).

**API-led e Strangler Fig (`TM-03`).** Os 47 pedidos da coleção Postman do P1 foram executados em `2026-12-30` no monólito e nos microserviços, pelo *gateway*, e comparados um a um: código HTTP, testes da coleção e estrutura da resposta ([script](../../../../campaigns/compatibility/p1_collection.py), [resultado](../../../../campaigns/compatibility/results/20261230-192520_p1-collection/summary.md)).

| Cenário | Resultado |
|---|---|
| `QA-API-01`: 0 alterações nos clientes | **Cumprido:** os mesmos *paths*, métodos e corpos, e nenhum teste da coleção falha no P2. Só se trocaram os parâmetros que apontam para dados iniciais do P1 (empréstimos de 2024, por exemplo) |
| `QA-API-02`: 1 pedido por processo, com `202` e `Location` | **Cumprido** nas três RF ([padrão comum](add-iteracao-3-elast-messaging-saga.md#42-saga-padrão-comum-das-rf1-rf2-e-rf3)) |
| `QA-API-03`: 0 regras de negócio no *gateway* | **Cumprido**, por inspeção: só há rotas, *health checks*, *timeouts* e repetição de leituras |

- **44 das 47 respostas são equivalentes.** As outras três resultam de defeitos do P1 que o P2 não repete: o leitor de arranque ficava sem interesses, e por isso sem sugestões (`404`), e os dois `top5` de leitores devolviam a data sem zeros à esquerda (`2002-3-20`).
- **A comparação encontrou uma regressão nossa, já corrigida:** o `lms-readers` devolvia a data de nascimento como `2000-1-1`, e no P1 era `2000-01-01`. Os contratos não a viam, porque nenhum consumidor usa esse campo.
- **A consistência eventual é visível para um cliente do P1.** Com 1 s entre pedidos não se nota; [sem pausa](../../../../campaigns/compatibility/results/20261230-192607_p1-collection/summary.md), ler um livro logo depois de o criar deu `404`. É o preço do `TM-01`: quem precisa do livro de imediato deve usar a resposta `201`, que já o traz completo.
- **Limite:** a coleção não cobre todos os *endpoints*. Os que faltam são verificados pelos testes de cada serviço e pelas suites de [*smoke*](../../../ODSOFT/pipelines/smoke-and-validation.md).

**Cenários que passam para as iterações seguintes:** disponibilidade do *gateway* e do MongoDB, e compatibilidade de eventos de catálogo (Iteração 2); regras de *scaling* do lado *query* a partir dos resultados de `EXP-PERF-01` (Iteração 3).

---

## 4. Análise Crítica dos Padrões (`ARQSOFT 1.3`)

### 4.1 Strangler Fig
- **Aplicação:** o Traefik intercepta todos os pedidos; as rotas de contextos migrados apontam para os microserviços e a regra por omissão aponta para o monólito. Retirar o monólito é apagar a última regra.
- **Complementaridade:** é o mesmo componente que a camada *Experience* do API-led, e o que garante `QA-COMPAT-01` (os *paths* não mudam quando o destino muda).
- **Limites:** dados duplicados entre monólito e serviços durante a coexistência; custo de manter o monólito a correr; rotas que não coincidem com fronteiras de contexto (ver `TM-03`).

### 4.2 CQRS
- **Aplicação:** só no catálogo, onde a assimetria leitura/escrita o justifica (90/10). Nos restantes serviços o custo de dois modelos não compensa (exceção: a cópia local de empréstimos em `lms-readers`, decidida em `TM-05`).
- **Complementaridade:** a projeção é alimentada pela Transactional Outbox e por Domain Events (Iteração 2), por isso não há *dual-write* entre os dois lados. Combina com Polyglot Persistence, porque cada lado usa a BD que melhor serve o seu padrão de acesso.
- **Limites:** consistência eventual visível ao cliente; mais código e mais um serviço no *deployment*; reconstrução da projeção quando a vista muda; o ganho em rapidez depende de o lado *query* ser de facto o gargalo, e às cargas medidas não era: o que pesa é o *login* (secção 3.7). O que ficou provado foi o isolamento.

### 4.3 Polyglot Persistence
- **Aplicação:** PostgreSQL para escritas transacionais (todos os serviços) e MongoDB para o modelo de leitura do catálogo (`TM-02`).
- **Complementaridade:** só é possível porque cada serviço tem a sua BD (Database-per-Service, Iteração 2) e porque o CQRS separa o modelo de leitura do de escrita.
- **Limites:** o ganho de desempenho esperado não apareceu: com índices equivalentes, o PostgreSQL empata (secção 3.7). Mais tecnologias para operar e monitorizar; sem transações entre as duas BD (a consistência vem dos eventos); competências da equipa repartidas.

---

## 5. Vistas Arquiteturais (`ARQSOFT 1.2`)

### 5.1 Nível 1 — Sistema Global

O contrato com o exterior não muda: a mesma `REST API` e as mesmas interfaces externas do P1.

![VA_N1.png](../Vista%20Arquitetural/VA_N1.png)

### 5.2 Nível 2 — Contentores (Vista Arquitetural e de Implementação)

![VA_N2.png](../Vista%20Arquitetural/VA_N2.png)

![VI_N2.png](../Vista%20Implementação/VI_N2.png)

### 5.3 Rotas do *gateway* (Experience API e Strangler Fig)

A prioridade decide quando duas regras apanham o mesmo pedido: ganha a mais específica, e o monólito só recebe o que nenhum serviço apanhou. As regras do `lms-books` estão nas etiquetas do seu compose, para o Traefik descobrir cada réplica que arranca ([`infra/lms-books/docker-compose.yml`](../../../../infra/lms-books/docker-compose.yml)); as dos outros serviços e do monólito estão no *file provider* ([`infra/gateway/dynamic/routes.yml`](../../../../infra/gateway/dynamic/routes.yml)).

| Prioridade | Regra (P1 inalterado) | Destino | Camada API-led | Estado |
|---|---|---|---|---|
| 300 | `POST /api/books/search`, `POST /api/genres/avgLendingsPerGenre` | `lms-books-query` | System | Implementado (`#35`): leituras com corpo |
| 300 | `/api/genres/consolidations/**` | `lms-books-command` | Process (RF1) | Implementado (`#36`) |
| 300 | `/api/books/external/**`, `/api/books/{isbn}/photo`, `/api/authors/{n}/photo` | `lms-books-command` | System | Implementado (`#35`): ficheiros e fontes externas só existem no lado *command* |
| 100 | `GET`/`HEAD` em `/api/books/**`, `/api/authors/**`, `/api/genres/**` | `lms-books-query` | System | Implementado (`#35`), incluindo as estatísticas e as sugestões (`TM-01`, ponto 7) |
| 100 | Outros métodos em `/api/books/**`, `/api/authors/**`, `/api/admin/catalog/**` | `lms-books-command` | System | Implementado (`#35`) |
| 100 | `/api/readers/**` | `lms-readers` | System + Process (RF2) | Implementado (`#37`) |
| 100 | `/api/public/**`, `/api/admin/users/**`, `/api/users/me` | `lms-authnusers` | System | Implementado (`#37`) |
| 100 | `/api/lendings/**` (`GET` com prioridade 200, para repetir as leituras na outra réplica) | `lms-lendings` | System + Process (RF3) | Implementado (`#35`, `#39`): mesmos *paths* do P1 e zero alterações nos clientes (`QA-API-01`) |
| 100 | `/api/admin/lending-policies/**` | `lms-lendings` | System | Implementado (`#39`): [políticas do P1](../functional-requirements/p1-capacidades.md#3-políticas-de-empréstimo) |
| 1 | `/` | `lms-monolith` | — | Só no ambiente local; nenhuma rota de negócio do P1 depende dela |

Os *health checks* do Traefik tiram do balanceamento uma réplica que deixe de responder (`/actuator/health/readiness` no `lms-books`).

### 5.4 Camadas API-led

```mermaid
flowchart TB
    subgraph EXP ["Experience — Traefik (sem lógica de negócio)"]
        R1["Rotas P1 inalteradas"]
    end
    subgraph PRC ["Process — um pedido por processo, 202 + Location"]
        P1["RF1 Consolidar género<br/>(lms-books-command)"]
        P2["RF2 Fechar filiação<br/>(lms-readers)"]
        P3["RF3 Perda de exemplar<br/>(lms-lendings)"]
    end
    subgraph SYSA ["System — recursos de cada serviço sobre os seus dados"]
        S1["/api/books · /authors · /genres"]
        S2["/api/readers"]
        S3["/api/lendings"]
        S4["/api/users · /public"]
    end
    R1 --> P1 & P2 & P3
    R1 --> S1 & S2 & S3 & S4
    P1 -.->|"eventos (coreografia)"| S2
    P2 -.->|eventos| S3 & S4
    P3 -.->|eventos| S1 & S2
```

### 5.5 Vista Física (Produção)

![VF_N2.png](../Vista%20Fisica/VF_N2.png)

As réplicas de um mesmo serviço partilham a BD desse serviço (resolve B6); nenhuma BD é exposta fora da rede interna. O número de réplicas de cada serviço pode variar com a procura (Iteração 3).

### 5.6 Vista de Processos — escrita no catálogo com CQRS

Mostra o custo do `TM-01`: a escrita responde logo a partir do lado *command*, e as réplicas *query* só a veem depois de o Outbox publicar o evento (Δt de inconsistência, `QA-PERF-03`).

![VP_N2_CreateBook_CQRS.png](../Vista%20Processos/png/VP_N2_CreateBook_CQRS.png)

A estrutura interna de cada lado (N3) e a mesma escrita ao nível dos componentes estão nas [vistas](../architectural-views.md), secções 2.3, 3.3 e 6.1.

---

## 6. Checklist de fecho da `ISSUE-03` (`#32`)

- [x] Gargalos do monólito e do `lms-books` fornecido, com evidência no código (Secção 1.1).
- [x] Capacidades de negócio por serviço e âmbito/ordem da migração progressiva (Secções 1.2 e 1.3).
- [x] Cenários `ASR-PERF` e `ASR-API-LED` (provisórios) e táticas (Secções 2 e 3.3).
- [x] Technical memos `TM-01`, `TM-02` e `TM-03` com alternativas, decisão e compromissos.
- [x] Análise crítica de Strangler Fig, CQRS e Polyglot Persistence (Secção 4).
- [x] Vistas N1 e N2 (Lógica, Arquitetural, Implementação, Física, Manifestação), rotas do *gateway* e camadas API-led (Secção 5 e [architectural-views.md](../architectural-views.md)).
- [x] `#31`: valores dos cenários fechados como pressupostos justificados; reabrir se o PO responder ([quality-scenarios.md](../quality-scenarios.md#1-perguntas-ao-po)).
- [x] Coluna "Estado" da Secção 3.6 atualizada com a `ISSUE-06`.
- [x] Secção 3.7 revista com os resultados oficiais da `EXP-PERF-01` (`#54`).
