# Planeamento do Projeto 2 — LMS em Microserviços (ARQSOFT & ODSOFT 2026–2027)

> **Equipa (Grupo de 3):** Daniel Silva (`1231046`), Rafael Brandão (`1220879`), Gonçalo Neto (`1260529`)  
> **Prazo de entrega:** `2027-01-03` (ARQSOFT e ODSOFT)  
> **Modo de avaliação:** Individual, síncrona e presencial (peso 100% em cada cadeira; avaliações independentes)  
> **Documentos base analisados (`Projeto_2/docs/enunciado/`):**
> - `ARQSOFT 2026-2027 Project 2 for Students.pdf` e `ARQSOFT 2026-2027 Evaluation Criteria.xlsx`
> - `ODSOFT 2026-2027 Project 2 for Students.pdf` e `ODSOFT 2026-2027 Evaluation Criteria.xlsx`
> - `C1 Objectives and responsibilities.pdf` e `C2 Architecturally Significant Requirements.pdf`

---

## Notas Críticas dos Enunciados e Critérios de Avaliação

Antes de avançar, há **6 regras/alertas** retirados diretamente dos enunciados e das grelhas que condicionam todo o planeamento:

1. **Autonomia e Reutilização (C1):** As duas cadeiras avaliam objetivos distintos (ARQSOFT: evolução arquitetural via ADD e evidência representativa; ODSOFT: entrega independente, operação, CI/CD e campanhas repetíveis). Alunos inscritos às duas cadeiras **podem reutilizar código, testes e medições compatíveis**, desde que identifiquem explicitamente **versões e autoria**. Nenhum entregável de uma cadeira é pré-requisito da outra.
2. **Fronteiras de Avaliação (C1):** Um resultado inconclusivo ou regressão medida é admissível se rigorosamente reportado e explicado; um ganho fixo de 25% ou resiliência absoluta não são limiares rígidos de nota. Porém, **nunca desculpa** implementação ausente, experiências não executadas, contratos partidos ou capacidades de pipeline em falta.
3. **Regra do "Zero Obrigatório" (Rubricas P2):** Em ambas as cadeiras, se um estudante não apresentar evidência técnica relevante **ou não demonstrar competência individual** nos aspetos essenciais de um subcritério na defesa oral, obtém **0 obrigatório** nesse subcritério (independentemente da qualidade do artefacto de grupo).
4. **Escala e Pesos das Grelhas P2:**
   - **ARQSOFT:** Design (`50%` = 1.1, 1.2, 1.3) + Implementação (`50%` = 2.1, 2.2, 2.3, 2.4). Total ponderado até 120% (com teto de 20 valores). Exige **≥3 microserviços colaborantes**, **múltiplas instâncias** e **8 padrões obrigatórios** (Strangler Fig, CQRS, Database-per-Service, Polyglot Persistence, Messaging via Message Broker, Outbox, Domain Events, Saga).
   - **ODSOFT:** CI (`10%` — onde CDC vale 60% e Build Imagem 35%), Provisioning/Hosting (`20%`), Rollout/Deployment (`45%`), Exposure/Release (`45%`). Total ponderado até 120% (com teto de 20 valores).
5. **Exigências Individuais Explícitas para Grupo de 3:**
   - **ARQSOFT (§1.3.2):** 3 Requisitos Funcionais distribuídos (Sagas) — 1 por elemento. *(Nota: o PDF lista "Student A" duas vezes e "Student C"; o segundo "Student A" corresponde claramente ao **Student B** — confirmar com o docente/PO na primeira sessão.)*
   - **ODSOFT (Grelha 3.8):** Pelo menos **1 estratégia de rollout por estudante** — `Blue/Green`, `Canary` e `Rolling Update` *(explicitamente admitida para grupos de 3)*.
   - **ODSOFT (Grelha 4.4):** Pelo menos **1 estratégia de release por estudante** — `Acesso Interno/Beta`, `Release Gradual` e `A/B Testing`.
6. **Divergência a Clarificar no Enunciado de ODSOFT (Serviço A vs. Serviço B):** O PDF de ODSOFT (§1.4.2) menciona notificação + aprovação manual para o *"service A"*, enquanto a Grelha P2 oficial define `3.1 Automatic deployment of service A to production` e `3.2 Service B deployment after notification and manual approval`. **Estratégia adotada:** implementar ambos os fluxos em serviços distintos (Serviço A = deploy automático em produção; Serviço B = notificação com link para staging + aprovação manual) e confirmar a convenção de nomes com o docente.

---

### Legenda de Tags

- `[ARQSOFT]` — Tarefa/entregável específico de Arquitetura de Software.
- `[ODSOFT]` — Tarefa/entregável específico de Organização e Desenvolvimento de Software.
- `[AMBOS]` — Tarefa/artefacto partilhado ou reutilizável entre as duas cadeiras (com indicação do foco de cada cadeira).

---

# Capítulo 1 — Planeamento Passo a Passo do Projeto Completo

Este capítulo descreve, por ordem lógica de execução, **tudo o que precisa de ser feito** desde o ponto de partida atual do repositório (`Projeto_2/services/lms-authnusers`, `Projeto_2/services/lms-books`, `Projeto_2/infra/` e o monólito de referência em `Projeto_1/`) até à entrega e defesa individual.

---

## Fase 0 — Alinhamento Inicial, Ambiente Base e Elicitação com o PO

1. **Auditoria e estabilização do ponto de partida do repositório** `[AMBOS]`
   - Corrigir os `docker-compose*.yml` em `Projeto_2/infra/lms-authnusers/` e `Projeto_2/infra/lms-books/` (atualmente têm `build.context: ..`, devendo apontar para `../../services/<serviço>` conforme anotado em `Projeto_2/README.md`).
   - Corrigir flags duplicadas em `Projeto_2/infra/traefik.yml` (`--entrypoints.web.address=:80`, `--api.dashboard=true`, `--api.insecure=true` aparecem repetidas) e validar a rede overlay `lms_overlay_attachable_network`.
   - Garantir compilação (`./mvnw clean verify`) e arranque funcional dos dois microserviços fornecidos (`lms-authnusers` e `lms-books`) em Java 21, bem como do `PactDockerCompose.yml` (Pact Broker na porta `9292`) e do RabbitMQ + PostgreSQL.
   - Validar o arranque e um conjunto mínimo de testes de carga no **monólito do Projeto 1** (`Projeto_1/`), necessário como *baseline* para o Strangler Fig e para a comparação de desempenho em ARQSOFT (`2.4`).

2. **Preparação e condução da elicitação com o Product Owner (PO)** `[AMBOS]`
   - **Nota C1/C2:** Os cenários de qualidade não são fornecidos prontos; a equipa tem de questionar o PO e documentar cenários acordados e pressupostos, distinguindo expectativas de negócio, condições experimentais e escolhas de implementação.
   - Questões obrigatórias a colocar ao PO:
     - Definir o limiar de pico `Y pedidos/período`, o perfil de leitura vs. escrita e os SLAs de latência/erro (`ASR-PERF`, `ASR-ELAST`).
     - Definir tolerância a indisponibilidade, janelas de atualização e âmbito/duração aceitáveis para falhas parciais controladas (`ASR-AVAIL`, ODSOFT NFR 7).
     - Clarificar contratos críticos e política de compatibilidade com clientes existentes (`ASR-COMPAT`) e expectativas de API-led connectivity (`ASR-API-LED`).
     - Clarificar os detalhes de negócio dos 3 Requisitos Funcionais (RF1, RF2, RF3), a gralha "Student A" repetido em ARQSOFT e a nomeação "Serviço A vs. Serviço B" em ODSOFT.
   - Produzir **dois registos distintos e coerentes**:
     - `Projeto_2/docs/ARQSOFT/` — ASR priorizados e cenários de qualidade (Estímulo, Fonte, Ambiente, Artefacto, Resposta, Medida de Resposta) `[ARQSOFT]`.
     - `Projeto_2/docs/ODSOFT/` — Cenários de avaliação operacional (carga, falha, continuidade, elasticidade, rollback) para o sistema fornecido/operado `[ODSOFT]`.

3. **Definição do âmbito de migração progressiva e inventário de capacidades P1** `[ARQSOFT]`
   - Analisar o monólito do Projeto 1 para identificar gargalos, propagação de falhas e impedimentos ao deployment independente (`ARQSOFT 1.1`).
   - Delimitar e justificar o âmbito da migração progressiva (**≥3 microserviços colaborantes**):
     - `lms-authnusers` (fornecido e evoluído — autenticação, JWT, contas de utilizador).
     - `lms-books` (fornecido e evoluído — catálogo de livros, autores, géneros, exemplares/cópias, **fontes bibliográficas configuráveis do P1**: Google Books / Open Library).
     - `lms-readers` (novo — gestão de leitores, interesses por género, estado de filiação/bloqueio, **mecanismos configuráveis de notificação do P1**: Email / SMS / Webhook).
     - `lms-lendings` (novo — gestão de empréstimos, devoluções, histórico, **políticas de empréstimo configuráveis do P1** e especificação complementar).
     - Camada de API Gateway / API-led Connectivity (Traefik + Experience/Process API ou roteamento de borda) + coexistência Strangler Fig com o monólito P1.

---

## Fase 1 — Conceção Arquitetural (ADD, Padrões e Vistas)

4. **Aplicação sistemática do método ADD (Attribute-Driven Design)** `[ARQSOFT]`
   - Executar e documentar iterações ADD rastreáveis aos 5 drivers da ficha C2 (`ASR-PERF`, `ASR-AVAIL`, `ASR-ELAST`, `ASR-COMPAT`, `ASR-API-LED`) e aos 3 requisitos funcionais (`ARQSOFT 1.2`).
   - Em cada iteração, apresentar **technical memos / ADRs** com: drivers considerados, alternativas arquiteturais reais, prós/contras, compromisso (trade-offs) e decisão fundamentada.

5. **Seleção, desenho e justificação dos 8 padrões obrigatórios de microserviços** `[ARQSOFT]`
   - Documentar e justificar explicitamente todos os padrões exigidos pela Grelha P2 (`ARQSOFT 1.3`):
     1. **Strangler Fig:** Roteamento progressivo de endpoints do monólito P1 para os microserviços via Traefik/API Gateway sem quebrar clientes externos.
     2. **SOA / API-led Connectivity (`ASR-API-LED`):** Separação entre System APIs (cada microserviço de domínio), Process APIs (orquestração/agregação dos fluxos multi-serviço RF1–RF3) e Experience API / API Gateway (ponto único estável para clientes).
     3. **Database-per-Service:** Base de dados isolada por microserviço, proibindo partilha de schemas ou joins entre serviços.
     4. **Polyglot Persistence:** Uso fundamentado de tecnologias de persistência distintas conforme padrões de acesso (ex.: **PostgreSQL** para modelo transacional/escrita e **MongoDB** ou **Redis** para modelo de leitura/projeções CQRS em `lms-books` ou `lms-lendings`).
     5. **CQRS (Command-Query Responsibility Segregation):** Separação entre comandos (escrita + validação de invariantes) e queries (vistas materializadas/projeções otimizadas para leitura e alta procura).
     6. **Domain Events:** Eventos imutáveis e versionados para propagar mudanças de estado entre bounded contexts (ex.: `BookCreated`, `GenreConsolidated`, `ReaderMembershipClosed`, `BookCopyLost`, `LendingCreated`).
     7. **Messaging via Message Broker (RabbitMQ):** Comunicação assíncrona desacoplada com exchanges (topic/fanout), queues duráveis, dead-letter queues (DLQ) e idempotência no consumo.
     8. **Transactional Outbox:** Persistência atómica da alteração de domínio + registo do evento na tabela/coleção `outbox` na mesma transação local, com relay/publisher garantindo entrega *at-least-once*.
     9. **Saga:** Coordenação de transações distribuídas (com passos de compensação) para garantir consistência eventual nos 3 requisitos funcionais (RF1, RF2, RF3).

   - **Regras obrigatórias das Sagas** (dadas nas aulas de ARQSOFT; o docente avisou que quem não as tiver "vai ficar mal"). Aplicam-se às 3 Sagas (`ISSUE-07`, `09`, `11`) e são fixadas na `ISSUE-05`:
     1. **Coreografia, não orquestração:** cada serviço reage a eventos de domínio no RabbitMQ; não há um orquestrador central. O docente considera a Saga descentralizada a mais madura, porque com um orquestrador cada passo novo obriga a alterá-lo. A orquestração entra no ADD só como alternativa analisada.
     2. **`202 Accepted`, não `201 Created`:** o pedido devolve `202` com o identificador do processo, porque não se sabe quanto tempo a Saga demora. O resultado final é obtido por consulta (polling) ou notificação.
     3. **Estado `PENDING`:** o que é criado ou alterado fica pendente e invisível nas consultas até todos os participantes confirmarem; só então passa ao estado final.
     4. **Passos em paralelo (fan-out/fan-in)** sempre que forem independentes, em vez de uma cadeia sequencial.
     5. **Compensação só de quem fez algo:** em falha é publicado um evento de cancelamento e só os participantes que chegaram a alterar estado compensam (compensação semântica; uma mensagem enviada não se desfaz).
     6. **Timeout tratado pelo serviço que espera:** esse serviço verifica periodicamente os processos pendentes e compensa os que passaram o prazo. O broker não faz isto (é um *dumb pipe*, sem lógica de negócio).
     7. **Outbox em todos os passos:** alteração e evento na mesma transação local; o relay reenvia o que ficou por publicar, com limite de tentativas e escalonamento (sem retry infinito e sem passar o retry ao cliente).
     8. **Consumidores idempotentes:** a entrega é *at-least-once*, por isso receber o mesmo evento duas vezes não pode ter efeito duplicado.
     9. **IDs gerados no backend** (ex.: UUID), não pela base de dados, para o identificador existir antes de o evento ser publicado e não acoplar o domínio à BD.
     10. **Sem compensação de compensações:** uma compensação que falhe é reenviada pelo Outbox até ter sucesso ou ser escalada.

6. **Produção de vistas e modelos visuais (C4 / UML)** `[ARQSOFT]`
   - Criar diagramas coerentes com o código em PlantUML/Mermaid (`Projeto_2/docs/ARQSOFT/`):
     - C4 Nível 1 (Contexto) e Nível 2 (Contentores — microserviços, bases de dados políglotas, RabbitMQ, Traefik/Gateway, monólito P1 em modo Strangler Fig).
     - C4 Nível 3 (Componentes internos mostrando CQRS, Outbox, Publishers/Consumers, Políticas/Notificações/Fontes P1).
     - Vista de Deployment (múltiplas instâncias, redes, volumes, ambientes).
     - Diagramas UML de Sequência/Atividade/Estados para as **3 Sagas (RF1, RF2, RF3)** incluindo fluxos de erro e compensação.
     - Mapa de Eventos e Dependências (quem produz e quem consome cada evento).

---

## Fase 2 — Implementação dos Microserviços, Padrões e Requisitos Funcionais

7. **Evolução de `lms-books` + Camada API-led / Strangler Fig** `[ARQSOFT]`
   - Aplicar CQRS (separação Command/Query) e Polyglot Persistence (ex.: PostgreSQL para escrita + MongoDB/Redis para consultas rápidas de catálogo).
   - Implementar Transactional Outbox + publicação fiável de eventos no RabbitMQ.
   - Integrar/preservar a configurabilidade das **fontes bibliográficas externas do P1** (Google Books / Open Library).
   - Suportar estado de exemplar/cópia de livro (disponível / emprestado / perdido) necessário ao RF3.
   - Configurar roteamento **Strangler Fig** e **API-led** (mantendo contratos externos estáveis para clientes existentes — `ASR-COMPAT`).

8. **Criação do novo microserviço `lms-readers` e evolução de `lms-authnusers`** `[ARQSOFT]`
   - Criar `Projeto_2/services/lms-readers/` com `pom.xml` (Java 21, Spring Boot 3.2.5), `Dockerfile`, base de dados própria (Database-per-Service), Transactional Outbox e consumo/publicação de eventos no RabbitMQ.
   - Preservar os **mecanismos configuráveis de notificação de leitores do P1** (Email, SMS, Webhook — selecionáveis em setup time).
   - Suportar interesses de género dos leitores (atualizáveis por evento para RF1), encerramento de filiação (RF2) e bloqueio de leitor para novos empréstimos (RF3).
   - Evoluir `Projeto_2/services/lms-authnusers/` com Outbox/eventos, desativação de conta preservando histórico e suporte de segurança JWT para todos os serviços.

9. **Criação do novo microserviço `lms-lendings` e topologia RabbitMQ** `[ARQSOFT]`
   - Criar `Projeto_2/services/lms-lendings/` com `pom.xml`, `Dockerfile`, base de dados própria, CQRS/projeções locais de leitores e livros, Transactional Outbox e configuração de exchanges/queues/DLQs.
   - Preservar integralmente as **políticas de empréstimo configuráveis do P1** (parâmetros externos em setup time, seleção em runtime e regras da especificação complementar).
   - Garantir verificação de empréstimos ativos (para RF2), registo de perda com preservação histórica leitor–empréstimo–livro (para RF3) e bloqueio de novos empréstimos a leitores bloqueados ou livros perdidos.

10. **Implementação dos 3 Requisitos Funcionais Distribuídos via Saga** `[ARQSOFT]`
    - **RF1 (Student A):** Pedido único para consolidar género redundante noutro género existente, mantendo consistência entre catálogo (`lms-books`) e interesses dos leitores (`lms-readers`), com compensação se falhar (`ARQSOFT 2.1, 2.2`).
    - **RF2 (Student B*):** Pedido único para verificar ausência de empréstimos ativos (`lms-lendings`), encerrar filiação (`lms-readers`) e desativar conta (`lms-authnusers`), preservando o histórico de empréstimos, com compensação se falhar (`ARQSOFT 2.1, 2.2`).
    - **RF3 (Student C):** Pedido único para reportar perda de exemplar associado a empréstimo ativo: fechar empréstimo com desfecho de perda (`lms-lendings`), marcar exemplar como perdido/indisponível (`lms-books`) e bloquear leitor (`lms-readers`), preservando associação histórica, com compensação se falhar (`ARQSOFT 2.1, 2.2`).

11. **Implementação de endpoints de observabilidade, saúde e feature flags nos serviços** `[AMBOS]`
    - Ativar Spring Boot Actuator (`/actuator/health` com liveness/readiness, `/actuator/info` com versão/commit, `/actuator/metrics`/Prometheus) em todos os microserviços — essencial para health checks em produção (`ODSOFT 3.7`), rollback automático (`ODSOFT NFR 6`) e recolha de métricas (`AMBOS`).
    - Implementar suporte a **feature flags / kill switch** configurável em runtime (sem redeploy) e cabeçalhos/regras para **Dark Launch**, **Acesso Interno/Beta**, **Release Gradual** e **A/B Testing** (`ODSOFT 4.3, 4.4`).

---

## Fase 3 — Testes Automatizados e Contratos Orientados pelo Consumidor (CDC / Pact)

12. **Qualidade de testes unitários, análise estática e testes de mutação em cada microserviço** `[ODSOFT]`
    - Configurar plugins Maven versionados em cada serviço (`Checkstyle`/`SpotBugs`/`PMD`, `JUnit 5`/`Surefire`/`JaCoCo`, `PITest` em classes de domínio).
    - Garantir testes unitários isolados em **pelo menos 2 classes** por serviço (`ODSOFT 1.2`) e testes de mutação focados nas classes de domínio (`ODSOFT 1.3`).
    - Preparar e registar evidências de **sucesso e de falha induzida** (violação estática, falha de asserção unitária, mutantes sobreviventes analisados e corrigidos) comprovando o bloqueio do pipeline (`ODSOFT 1.1, 1.2, 1.3`).

13. **Testes de Contrato Orientados pelo Consumidor (CDC / Pact) e Verificação do Fornecedor** `[AMBOS]`
    - *(Peso crítico: **60% do Critério 1 de ODSOFT** e **Critério 2.3 de ARQSOFT**!)*
    - Estender o setup Pact já existente em `Projeto_2/services/lms-books/src/test/java/CDC/` a todas as interações críticas orientadas a eventos (e contratos HTTP relevantes) entre `lms-books`, `lms-readers`, `lms-authnusers` e `lms-lendings`.
    - Publicar contratos gerados pelo consumidor no **Pact Broker** com versão ligada ao commit SHA/tag do serviço.
    - Integrar a **verificação do fornecedor** (e `can-i-deploy` / gate de compatibilidade) nos pipelines CI/CD de cada serviço (`ODSOFT 1.4`).
    - Demonstrar e documentar um **caso de incompatibilidade de contrato** (ex.: alteração breaking num campo de evento) detetado automaticamente e a bloquear a progressão, acompanhado de análise crítica de abrangência e limitações (`ARQSOFT 2.3`, `ODSOFT 1.4`).

---

## Fase 4 — Aprovisionamento como Código, Container Registry e Pipelines CI/CD Independentes

14. **Aprovisionamento e configuração de ambientes como código (IaC)** `[ODSOFT]`
    - Versionar `Dockerfile` (multi-stage, reprodutível, leve, boas práticas de segurança), ficheiros `docker-compose` / **Docker Swarm stacks** e configurações dinâmicas do **Traefik** em `Projeto_2/infra/` (`ODSOFT 2.1` — 70% do Critério 2).
    - Modelar explicitamente os 3 ambientes exigidos (`ODSOFT NFR 5`): **Development**, **Staging** e **Production**, com redes, volumes, bases de dados isoladas, variáveis parametrizadas e segredos protegidos.
    - Garantir o requisito funcional de **≥2 instâncias concorrentes em Produção** e **≥2 instâncias separadas concorrentes em Staging** para cada serviço aplicacional (`ODSOFT §1.4.2`).
    - Validar a recriação completa e limpa de cada ambiente a partir do repositório (sem passos manuais não documentados).

15. **Container Registry e construção automatizada de imagens versionadas** `[ODSOFT]`
    - Configurar pipeline para construir imagens executáveis taggeadas de forma rastreável ao commit Git (ex.: `<repo>/<serviço>:<versão>-<git-sha>` + digest SHA256) (`ODSOFT 1.5` — 35% do Critério 1).
    - Publicar automaticamente no Container Registry (ex.: Docker Hub, GHCR ou registry privado) usando credenciais protegidas no Jenkins (sem segredos em logs nem no Git) e demonstrar o `pull` e execução da mesma imagem no servidor destino (`ODSOFT 2.2` — 30% do Critério 2).

16. **Pipelines Jenkins independentes por microserviço + Biblioteca partilhada (`Projeto_2/ci/`)** `[ODSOFT]`
    - Criar lógica Groovy reutilizável em `Projeto_2/ci/` e um `Jenkinsfile` autónomo dentro de cada `Projeto_2/services/<serviço>/`, configurando **Included Regions** para que alterações num serviço apenas disparem o seu próprio pipeline (`ODSOFT NFR 4`).
    - Integrar em cada pipeline: build Maven → análise estática → testes unitários → testes de mutação → testes/verificação CDC (Pact) → build & push de imagem → deploy Dev + **smoke tests Dev** → deploy Staging (≥2 réplicas) + **smoke tests Staging** + **testes de carga Staging** → promoção para Produção (≥2 réplicas).
    - Implementar os **dois fluxos de promoção a produção** exigidos:
      - **Serviço A (`lms-books`) — Deployment Automático em Produção:** promoção sem intervenção manual após sucesso de todas as verificações e smoke/load gates, com validação pós-deploy (`ODSOFT 3.1`).
      - **Serviço B (`lms-authnusers`) — Notificação + Aprovação Manual:** envio automático de email (ou webhook/Slack equivalente) ao utilizador que disparou o pipeline contendo o **link para a instância em Staging (não produção)**, seguido de gate `input` bloqueante no Jenkins; demonstrar os 3 cenários — aprovação, rejeição e expiração/timeout — com registo rastreável da decisão (`ODSOFT 3.2`, `ODSOFT §1.4.2`).
      - **`lms-readers` e `lms-lendings`:** pipelines independentes criados a partir do mesmo modelo, acrescentados à medida que os serviços ficam prontos.
    - **Arranque imediato:** o enunciado de ODSOFT (§1.2) pede para resolver os problemas de entrega *"without requiring architectural reengineering of the supplied microservices"*. Por isso os Serviços A e B são os dois fornecidos e o trabalho de ODSOFT começa logo, em paralelo com ARQSOFT, sem esperar pelos serviços novos.

17. **Deployment num Servidor Docker Remoto, Smoke Tests e Health Checks com Rollback Automático** `[ODSOFT]`
    - Configurar e demonstrar o deployment do sistema num **servidor Docker remoto** (VM on-premises ISEP ou cloud) via SSH/Docker Context/TLS com credenciais seguras no Jenkins, validando conectividade, endpoints remotos acessíveis e versão efetivamente implantada (`ODSOFT 3.3`).
    - Implementar suites de **smoke tests** automatizadas em **Dev e Staging**, incluindo demonstração de falha detetada a impedir a progressão (`ODSOFT 3.6`).
    - Configurar **health checks em Produção** (Docker/Swarm `HEALTHCHECK` + Spring Actuator + Traefik healthcheck) e política de **rollback automático para a versão anterior** quando o limite de falhas de health check é atingido (`ODSOFT 3.7`, `ODSOFT NFR 6`), validando estados saudável, não saudável e reposição automática.

---

## Fase 5 — Estratégias de Rollout (Deployment) e de Exposure (Release)

> **Distinção fundamental (ODSOFT Critérios 3 e 4):** *Deployment/Rollout* altera instâncias e versões em execução (`45%`); *Release/Exposure* controla a exposição funcional aos utilizadores de forma separada do deployment (`45%`).

18. **Implementação e validação das 3 Estratégias Individuais de Rollout (1 por estudante)** `[ODSOFT]`
    - Adaptar/estender os scripts Traefik/Swarm em `Projeto_2/infra/rollout/` e integrá-los no fluxo de deployment (`ODSOFT 3.8`):
      - **Blue/Green Deployment:** dois ambientes completos (Blue e Green), validação em dark/inativo, comutação de tráfego, falha controlada e retorno imediato.
      - **Canary Rollout:** coexistência controlada de versões com redistribuição progressiva de pesos no Traefik (ex.: 90/10 → 70/30 → 50/50 → 0/100), validação e recuperação.
      - **Rolling Update (admitida para grupos de 3):** atualização faseada de réplicas em Docker Swarm (`parallelism`, `delay`, `failure_action: rollback`, `monitor`), validação de versões coexistentes e rollback controlado.
    - Para cada estratégia: registar autoria individual, logs reproduzíveis, transição de instâncias/versões, teste de falha controlada, recuperação e análise crítica de compromissos.

19. **Controlos transversais de Exposure / Release (Zero-Downtime, Revogação Automática, Dark Launch & Kill Switch)** `[ODSOFT]`
    - **Exposição progressiva sem interrupção observável (`ODSOFT 4.1`):** executar tráfego contínuo durante os passos de exposição/transição, medindo pedidos, erros HTTP e disponibilidade antes, durante e depois, explicitando condições e limites de medição.
    - **Revogação automática da release perante falhas em testes de validação (`ODSOFT 4.2`):** acoplar testes automatizados de validação pós-exposição ao pipeline/script de release; induzir falha real e comprovar a retirada automática da exposição (via routing/feature flag/rollback) e verificação do estado seguro final.
    - **Dark Launch e Kill Switch (`ODSOFT 4.3`):** demonstrar código/versão em produção sem exposição funcional ao público (*dark launch*, acessível apenas via rota/header interno ou shadow) e demonstrar o acionamento de um *kill switch* que desativa a funcionalidade em runtime **sem novo deployment**, validando estados antes e depois.

20. **Implementação e validação das 3 Estratégias Individuais de Release (1 por estudante)** `[ODSOFT]`
    - Cada estudante implementa, testa e analisa autonomamente uma estratégia distinta (`ODSOFT 4.4`):
      - **Acesso Interno / Beta (Internal/Beta Access):** exposição restrita a utilizadores internos ou grupo beta (via claim JWT/header/lista de utilizadores em feature flag), validando inclusão e exclusão explícitas e critérios de progressão.
      - **Release Gradual (Gradual Release):** exposição faseada por percentagem de audiência/tráfego com métricas por etapa e regras de progressão/paragem.
      - **A/B Testing:** duas variantes funcionais/UX ou políticas (A vs. B), atribuição determinística/consistente de utilizadores, recolha de métricas comparativas por variante e análise crítica de enviesamentos e limites estatísticos.

---

## Fase 6 — Protocolo de Medição, Campanhas Automatizadas e Avaliação Experimental

21. **Definição do Protocolo de Medição Repetível (ANTES das campanhas)** `[AMBOS]`
    - Redigir e versionar o protocolo em `Projeto_2/docs/ODSOFT/` (e resumir o desenho experimental limitado em `Projeto_2/docs/ARQSOFT/`), em conformidade com **C1**:
      - Objetivos de medição, variáveis independentes/dependentes, métricas (latência p50/p95/p99, throughput req/s, taxa de erro %, disponibilidade %, CPU/RAM/n.º réplicas, tempo de reação/recuperação).
      - Ferramentas (ex.: k6 ou JMeter, Docker stats / Prometheus / cAdvisor), datasets reprodutíveis, warm-up, duração, n.º de repetições, critérios de aceitação e ameaças à validade.

22. **Campanha 1 — Carga, Desempenho e Comparação Monólito (P1) vs. Microserviços (P2)** `[AMBOS]`
    - Versionar scripts e perfis de carga em `Projeto_2/campaigns/load/`.
    - **Foco `[ODSOFT]` (`3.4`):** Executar testes de carga em **Staging** (com ≥2 instâncias), validar critérios de aceitação e produzir resultados brutos + resumos comparáveis.
    - **Foco `[ARQSOFT]` (`2.4`, `ASR-PERF`):** Comparar o **monólito P1** com a **arquitetura em microserviços P2** (1 instância vs. múltiplas instâncias) em condições comparáveis, identificando gargalos e interpretando causas arquiteturais (overhead de rede/serialização/mensageria vs. paralelismo/CQRS).

23. **Campanha 2 — Escalabilidade por Scripts e Elasticidade sob Procura Variável** `[AMBOS]`
    - Desenvolver scripts versionados de escalabilidade (scale-up e scale-down em Docker Swarm) com regras fundamentadas nos resultados dos testes de carga (`ODSOFT 3.5`).
    - Automatizar uma campanha com **subida de procura (`>Y`) seguida de descida** (`Projeto_2/campaigns/elasticity/`), medindo tempo de reação, evolução do n.º de réplicas, consumo e **libertação de recursos** (`ODSOFT NFR 2`, `ASR-ELAST`).
    - Efetuar nova medição após o scaling para comprovar o efeito (`ODSOFT 3.5`) e analisar táticas de elasticidade + overhead de infraestrutura (`ARQSOFT 2.4`).

24. **Campanha 3 — Disponibilidade, Continuidade em Updates, Falhas Parciais Controladas e Rollback** `[AMBOS]`
    - Automatizar em `Projeto_2/campaigns/availability/` cenários repetíveis com escopo e duração definidos (`ODSOFT NFR 6–7`, `ASR-AVAIL`):
      - Atualização de serviço sob carga ativa (verificando continuidade de serviço).
      - Falha parcial controlada (ex.: paragem forçada de 1 de 2 réplicas, falha induzida de health check disparando rollback automático, indisponibilidade temporária de serviço dependente/RabbitMQ).
    - Recolher logs, taxas de erro, janelas de degradação e tempos de recuperação; interpretar **propagação de falhas e decisões ADD** (`ARQSOFT 2.4`) e **fiabilidade do pipeline e limites operacionais** (`ODSOFT C1`).

---

## Fase 7 — Documentação Final, Rastreabilidade e Preparação para Defesa Individual

25. **Consolidação da documentação ARQSOFT e revisão crítica de ADD** `[ARQSOFT]`
    - Consolidar em `Projeto_2/docs/ARQSOFT/` a rastreabilidade completa: **ASR & Cenários PO → Alternativas & Decisões ADD → Vistas C4/UML → Implementação & Padrões → Testes CDC → Evidências Experimentais → Revisão Crítica das Decisões ADD**.
    - Explicitar versões, commits e autoria de cada artefacto (incluindo o que foi reutilizado de ODSOFT).

26. **Consolidação da documentação ODSOFT e índice de evidências da Grelha P2** `[ODSOFT]`
    - Consolidar em `Projeto_2/docs/ODSOFT/`: cenários com o PO, protocolo de medição, arquitetura das pipelines por serviço, aprovisionamento como código, evidências de CI/contratos/registry/remoto, estratégias de rollout (`3.8`) e release (`4.4`) com autoria individual clara, resultados brutos + resumos das campanhas e interpretação operacional global.
    - Criar tabela-índice mapeando cada subcritério (`1.1` a `4.4`) às respetivas evidências reproduzíveis (ficheiros, commits, logs, capturas).

27. **Simulação de defesa oral e verificação "Zero Obrigatório"** `[AMBOS]`
    - Validar que os 3 membros conseguem demonstrar e explicar autonomamente:
      - Os seus entregáveis principais e as decisões globais da equipa em ARQSOFT (todos os 8 padrões, Sagas, CDC e resultados experimentais).
      - Os seus entregáveis principais e a sua estratégia individual de rollout (`3.8`) e de release (`4.4`) em ODSOFT, além do funcionamento completo das pipelines CI/CD e campanhas.

---
---

# Capítulo 2 — Distribuição em Issues (Daniel, Rafael e Gonçalo)

> **Revisão da distribuição (2026-12-18):** a divisão foi reorganizada para que cada um continue no P2 o que fez no P1 (ver 2.1). Cada elemento mantém 9 issues (3 `[ARQSOFT]`, 4 `[ODSOFT]`, 2 `[AMBOS]`) e coordena uma das 3 issues coletivas.

## 2.1 Critério de Atribuição e Exigências Individuais

### Continuidade com o P1

| Elemento | Contributos no P1 (issues do GitHub) | Papel principal no P2 |
|---|---|---|
| **Daniel** | Notificações multicanal baseadas em eventos (#24), melhoria da suite de testes (#19), avaliação empírica do CI/CD (#22), padrões e alternativas de desenho (#14, #27–#29) | `lms-readers` + Notificações P1, Outbox e Domain Events, testes (smoke, validação, coordenação CDC), medição, carga e scaling |
| **Rafael** | Fontes bibliográficas (#23), pipeline CI/CD com build e análise estática (#17), cobertura, mutação e quality gates no pipeline (#18), execução do ADD (#12), rastreabilidade (#10) | `lms-books` + Fontes Bibliográficas P1 e Strangler Fig/API-led, pipelines CI/CD de todos os serviços, imagens e registry, promoção dos Serviços A e B |
| **Gonçalo** | Políticas de empréstimo (#25), contentorização e configuração multi-ambiente (#20), deploy automatizado e health monitoring (#21), requisitos/ASR, fatores e táticas (#2, #11, #13) | `lms-lendings` + Políticas de Empréstimo P1, IaC dos 3 ambientes, servidor Docker remoto, health checks + rollback, elicitação com o PO |

### Exigências individuais dos enunciados

Para um grupo de **3 estudantes**, os enunciados impõem **3 conjuntos de entregas explicitamente individuais** (1 por estudante em cada eixo). A atribuição proposta garante zero sobreposição e autoria inequívoca:

| Dimensão com Exigência Individual | Cadeira | Daniel Silva | Rafael Brandão | Gonçalo Neto |
|---|---|---|---|---|
| **Requisito Funcional Distribuído (Saga)** — *ARQSOFT §1.3.2* | `[ARQSOFT]` | **RF2 (Student B\*):** Fechar filiação de leitor e desativar conta sem empréstimos ativos (`lms-readers` ↔ `lms-lendings` ↔ `lms-authnusers`) | **RF1 (Student A):** Consolidar género redundante noutro existente (`lms-books` ↔ `lms-readers`) | **RF3 (Student C):** Reportar perda de exemplar num empréstimo ativo (`lms-lendings` ↔ `lms-books` ↔ `lms-readers`) |
| **Microserviço(s) e Capacidade P1 sob Responsabilidade Principal** — *ARQSOFT 2.1–2.2* | `[ARQSOFT]` | `lms-readers` (Notificações P1) + `lms-authnusers` | `lms-books` (Fontes Bibliográficas P1) + API Gateway / Strangler Fig | `lms-lendings` (Políticas de Empréstimo P1) + Topologia RabbitMQ |
| **Estratégia de Rollout** — *ODSOFT Grelha 3.8* | `[ODSOFT]` | **Blue/Green Deployment** | **Canary Rollout** | **Rolling Update** *(admitido para grupos de 3)* |
| **Estratégia de Release / Exposure** — *ODSOFT Grelha 4.4* | `[ODSOFT]` | **Release Gradual** | **Acesso Interno / Beta** | **A/B Testing** |
| **Área Principal em ODSOFT** | `[ODSOFT]` | **Testes e medição** — smoke tests e validação, protocolo, carga em Staging e scaling | **CI/CD** — pipelines por serviço, imagem + registry, Serviço A (`lms-books`, automático) e Serviço B (`lms-authnusers`, aprovação manual) | **Ambientes e operação** — IaC Dev/Staging/Prod, servidor Docker remoto, health checks + rollback automático |

*Canary + Beta e Blue/Green + Gradual foram combinados para que ninguém defenda duas estratégias baseadas em percentagens: Canary e Release Gradual são fáceis de confundir na defesa.*

*\*Nota: Confirmar com o PO/docente de ARQSOFT que a segunda ocorrência de "Student A" no PDF §1.3.2 corresponde ao Student B.*

---

## 2.2 Matriz de Equilíbrio por Cadeira e por Elemento

Como **ARQSOFT e ODSOFT têm avaliações separadas**, a distribuição foi calibrada para que **Daniel, Rafael e Gonçalo tenham exatamente o mesmo número de issues como responsáveis principais dentro de cada cadeira**. Como as issues não têm todas o mesmo tamanho, o equilíbrio foi verificado também pelo peso da grelha de ODSOFT que cada um lidera e por quem fica no caminho crítico.

### Contagem de Issues por Cadeira

| Elemento | Principal `[ARQSOFT]` | Principal `[ODSOFT]` | Principal `[AMBOS]` | Coletivas (3 membros) | **Total Principal** |
|---|---:|---:|---:|---:|---:|
| **Daniel** | 3 (`ISSUE-04`, `08`, `09`) | 4 (`ISSUE-17`, `19`, `23`, `28`) | 2 (`ISSUE-18`, `25`) | 3 (`ISSUE-12`†, `29`, `30`) | **9** |
| **Rafael** | 3 (`ISSUE-03`, `06`, `07`) | 4 (`ISSUE-13`, `15`, `20`, `22`) | 2 (`ISSUE-01`, `27`) | 3 (`ISSUE-12`, `29`†, `30`) | **9** |
| **Gonçalo** | 3 (`ISSUE-05`, `10`, `11`) | 4 (`ISSUE-14`, `16`, `21`, `24`) | 2 (`ISSUE-02`, `26`) | 3 (`ISSUE-12`, `29`, `30`†) | **9** |

*Total de issues: **30** — distribuídas de forma totalmente simétrica em **9 `[ARQSOFT]`** (3 por elemento), **12 `[ODSOFT]`** (4 por elemento), **6 `[AMBOS]` com lead individual** (2 por elemento) e **3 coletivas** (`ISSUE-12` `[AMBOS]`, `ISSUE-29` `[ARQSOFT]`, `ISSUE-30` `[ODSOFT]`), cada uma coordenada por um elemento (†).*

**Peso da grelha de ODSOFT liderado por cada um** (sem contar `3.8` e `4.4`, que todos fazem): Rafael ≈ 34% (`1.1`–`1.3`, `1.5`, `2.2`, `3.1`, `3.2`, `4.2`), Gonçalo ≈ 32% (`2.1`, `3.3`, `3.7`, `4.3`), Daniel ≈ 31,5% (coordenação de `1.4`, `3.4`, `3.5`, `3.6`, `4.1`). Em ARQSOFT cada um tem uma iteração ADD, um microserviço com a sua capacidade do P1, um RF e uma campanha de avaliação.

### Cobertura Equilibrada de Critérios em ARQSOFT

| Critério ARQSOFT (Peso) | Daniel | Rafael | Gonçalo |
|---|---|---|---|
| **1.1 Alinhamento de Negócio & Migração** (`0.4`) | Âmbito `lms-readers`/`authnusers` + Notificações P1 (`ISSUE-04`) | Âmbito `lms-books` + Strangler Fig (`ISSUE-03`) | Elicitação PO + âmbito `lms-lendings` + capacidades P1 (`ISSUE-02`, `05`) |
| **1.2 ADD, Modelos Visuais & Alternativas** (`0.4`) | ADD `ASR-AVAIL` & `ASR-COMPAT`; C4 Componentes & Fluxo Eventos (`ISSUE-04`); UML da Saga RF2 (`ISSUE-09`) | ADD `ASR-PERF` & `ASR-API-LED`; C4 Contexto/Contentores/Deployment (`ISSUE-03`); UML da Saga RF1 (`ISSUE-07`) | ADD `ASR-ELAST`; Messaging e padrão comum das Sagas (`ISSUE-05`); UML da Saga RF3 (`ISSUE-11`) |
| **1.3 Padrões Microserviços (8 padrões)** (`0.4`) | Database-per-Service, Outbox, Domain Events (`ISSUE-04`) | Strangler Fig, CQRS, Polyglot Persistence (`ISSUE-03`) | Messaging (RabbitMQ), Saga (`ISSUE-05`) |
| **2.1 Implementação Decisões & Padrões** (`0.3`) | `lms-readers` + `lms-authnusers` + DB/Outbox (`ISSUE-08`) | `lms-books` + CQRS/Polyglot/Outbox + Gateway (`ISSUE-06`) | `lms-lendings` + DB/CQRS/Outbox/RabbitMQ (`ISSUE-10`) |
| **2.2 Requisitos Funcionais** (`0.3`) | **RF2 (Saga)** + Notificações P1 (`ISSUE-08`, `09`) | **RF1 (Saga)** + Fontes Bibliográficas P1 (`ISSUE-06`, `07`) | **RF3 (Saga)** + Políticas de Empréstimo P1 (`ISSUE-10`, `11`) |
| **2.3 Validação CDC (Pact)** (`0.3`) | Contratos `lms-readers` & `lms-authnusers` + coordenação do Pact Broker (`ISSUE-12`) | Contratos `lms-books` + verificação no pipeline (`ISSUE-12`, `13`) | Contratos `lms-lendings` (`ISSUE-12`) |
| **2.4 Testes Desempenho / Avaliação** (`0.3`) | Carga + comparação Monólito P1 vs. Microserviços P2 (`ISSUE-25`) | Experiências de Disponibilidade & Falha (`ISSUE-27`) | Experiência de Elasticidade & Overhead (`ISSUE-26`) |

### Cobertura Equilibrada de Critérios em ODSOFT

| Critério ODSOFT (Peso Global) | Daniel | Rafael | Gonçalo |
|---|---|---|---|
| **1. Continuous Integration** (`10%`) | Coordenação de **`1.4` CDC** e do caso de incompatibilidade (`ISSUE-12`) | **`1.1`, `1.2`, `1.3`, `1.5` em todos os serviços** + verificação Pact no pipeline (`ISSUE-13`) | `1.4` contratos `lms-lendings` (`ISSUE-12`) |
| **2. Provisioning & Hosting** (`20%`) | Instrumentação de métricas para as campanhas (`ISSUE-18`) | **`2.2` Registry** (`ISSUE-13`) | **IaC Dev/Staging/Prod (≥2 réplicas) + Traefik + segredos `2.1` (70% de C2)** (`ISSUE-14`) |
| **3. Rollout / Deployment** (`45%`) | **`3.4` Carga em Staging** (`ISSUE-25`), **`3.5` Scripts Scaling** (`ISSUE-28`), `3.6` Smoke (`ISSUE-17`), **`3.8` Blue/Green** (`ISSUE-19`) | `3.1` Auto-deploy Serviço A, **`3.2` Aprovação Manual Serviço B** (`ISSUE-15`), **`3.8` Canary** (`ISSUE-20`) | **`3.3` Docker Remoto**, `3.7` Health + Rollback (`ISSUE-16`), **`3.8` Rolling Update** (`ISSUE-21`) |
| **4. Exposure / Release** (`45%`) | **`4.1` Exposição sem interrupção** (`ISSUE-23`, apoio `ISSUE-19`), **`4.4` Release Gradual** (`ISSUE-23`) | **`4.2` Revogação Automática** (`ISSUE-20`), **`4.4` Acesso Interno/Beta** (`ISSUE-22`) | **`4.3` Dark Launch & Kill Switch** (`ISSUE-21`), **`4.4` A/B Testing** (`ISSUE-24`) |

---

## 2.3 Backlog Completo de Issues

Cada `ISSUE-NN` tem uma issue no GitHub com o número `#(29+NN)` (ex.: `ISSUE-07` = `#36`), no milestone **Projeto 2** e nos boards de ARQSOFT e/ou ODSOFT conforme a tag. Nos commits referencia-se o número do GitHub (ex.: `feat(lms-books): consolidar géneros (#36)`).

### Bloco A — Fundação e Alinhamento Inicial (`ISSUE-01` a `ISSUE-02`)

#### `ISSUE-01` ([#30](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/30)) `[AMBOS]` — Estabilização dos Microserviços Fornecidos, Infraestrutura Local e Baseline P1
- **Responsáveis:** **Rafael** *(Lead)*, Daniel, Gonçalo
- **Critérios / ASRs:** Pré-requisito técnico para `ARQSOFT 2.1, 2.4` e `ODSOFT 2.1`
- **Dependências:** Nenhuma
- **Tarefas:**
  - [x] Corrigir `build.context` em `Projeto_2/infra/lms-authnusers/` e `Projeto_2/infra/lms-books/` para `../../services/<serviço>`.
  - [x] Limpar flags duplicadas em `Projeto_2/infra/traefik.yml` e validar arranque do `PactDockerCompose.yml` + RabbitMQ + PostgreSQL.
  - [x] Validar o arranque do Traefik em Swarm (`docker stack deploy`): validado pelo stack do Canary ([`infra/rollout/canary/stack.yml`](../../infra/rollout/canary/stack.yml), Traefik `v3.6.2` com *providers* Swarm e ficheiro).
  - [x] Validar `./mvnw clean verify` e arranque em Docker de `lms-authnusers` e `lms-books`.
  - [x] Repor a permissão de execução dos `mvnw` dos serviços e dos scripts de `Projeto_2/infra/rollout/`, perdida na reorganização do repositório (`git update-index --chmod=+x`).
  - [x] Fixar as versões das imagens nos compose (há `postgres:latest`, `lmsbooks:latest` e `pact-broker:latest`) e trocar a imagem descontinuada `openjdk:21-jdk-slim` (ex.: `eclipse-temurin:21`).
  - [x] Verificar arranque funcional do monólito em `Projeto_1/` para servir de *baseline* (Strangler Fig e testes de desempenho).
- **Critérios de Aceitação (Nível 5):** Todos os membros conseguem subir o ambiente base local com um comando documentado e compilar os dois serviços fornecidos sem erros; baseline P1 pronta a receber tráfego de teste.

#### `ISSUE-02` ([#31](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/31)) `[AMBOS]` — Elicitação de Requisitos com o PO, Cenários de Qualidade (ARQSOFT) e Avaliação (ODSOFT)
- **Responsáveis:** **Gonçalo** *(Lead)*, Daniel, Rafael
- **Critérios / ASRs:** `C1`, `C2` (`ASR-PERF`, `ASR-AVAIL`, `ASR-ELAST`, `ASR-COMPAT`, `ASR-API-LED`), `ARQSOFT 1.1`
- **Dependências:** Nenhuma
- **Tarefas:**
  - [x] Elaborar guião de questões ao PO (limiar `Y req/período`, SLAs, falhas controladas, detalhes de RF1–RF3, clarificação da gralha "Student A" em ARQSOFT e "Service A vs. B" em ODSOFT).
  - [ ] Registar atas/respostas do PO e distinguir explicitamente expectativas de negócio, condições experimentais e escolhas de implementação.
  - [x] Documentar ASR priorizados e cenários de qualidade completos em `Projeto_2/docs/ARQSOFT/` (Rafael refina `ASR-PERF`/`ASR-API-LED`; Daniel `ASR-AVAIL`/`ASR-COMPAT`; Gonçalo `ASR-ELAST`).
  - [x] Documentar cenários de avaliação operacional em `Projeto_2/docs/ODSOFT/`.
- **Estado:** cenários e perguntas em [quality-scenarios.md](../ARQSOFT/system-to-be/quality-scenarios.md) e [evaluation-scenarios.md](../ODSOFT/measurement/evaluation-scenarios.md). Sem respostas do PO registadas: os valores são pressupostos justificados, e há um [registo](../ARQSOFT/system-to-be/quality-scenarios.md#6-registo-das-respostas) para as receber. Revista pelo Daniel; falta a revisão do Rafael.
- **Critérios de Aceitação (Nível 5):** Cenários mensuráveis, acordados com o PO (ou documentados como pressupostos explícitos e justificados), com rastreabilidade preparada para ADD (ARQSOFT) e para o protocolo de medição (ODSOFT).
- **Nota sobre o papel do PO:** Caso o grupo não coloque questões aos docentes (ou não existam aulas/fórum para o efeito), na prática isso significa que, na `ISSUE-02`, o próprio grupo tem de assumir e documentar esses valores como **pressupostos explícitos e justificados** (ex.: definir um valor concreto para `Y`, o SLA de latência p95, taxa de erro aceitável, duração das falhas controladas e as regras de negócio de RF1–RF3), distinguindo claramente o que são pressupostos de negócio do que são condições experimentais — que é exatamente o que o documento `C2` avalia.

---

### Bloco B — Arquitetura e ADD (`ISSUE-03` a `ISSUE-05`)

#### `ISSUE-03` ([#32](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/32)) `[ARQSOFT]` — ADD Iteração 1: Decomposição, API-led Connectivity, Strangler Fig, CQRS e Polyglot Persistence
- **Responsável:** **Rafael**
- **Critérios / ASRs:** `ARQSOFT 1.1, 1.2, 1.3` (`ASR-PERF`, `ASR-API-LED`)
- **Dependências:** `ISSUE-02`
- **Tarefas:**
  - [x] Analisar gargalos do monólito P1 e justificar o âmbito da migração progressiva para os microserviços.
  - [x] Redigir technical memos ADD para `ASR-PERF` e `ASR-API-LED` com alternativas reais, prós/contras, trade-offs e decisões.
  - [x] Documentar e justificar os padrões **Strangler Fig**, **CQRS** e **Polyglot Persistence** (ex.: PostgreSQL write + MongoDB/Redis read).
  - [x] Criar diagramas C4 (Contexto, Contentores e Vista de Deployment multi-instância) e esquema da estratégia SOA API-led (System / Process / Experience APIs).
- **Critérios de Aceitação (Nível 5):** Rastreabilidade completa de `ASR-PERF`/`ASR-API-LED` até às decisões e diagramas; análise crítica das limitações e compromissos de CQRS, Polyglot Persistence e API-led.

#### `ISSUE-04` ([#33](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/33)) `[ARQSOFT]` — ADD Iteração 2: Disponibilidade, Compatibilidade, Database-per-Service, Outbox e Domain Events
- **Responsável:** **Daniel**
- **Critérios / ASRs:** `ARQSOFT 1.1, 1.2, 1.3` (`ASR-AVAIL`, `ASR-COMPAT`)
- **Dependências:** `ISSUE-02`
- **Tarefas:**
  - [x] Analisar propagação de falhas no monólito P1 vs. microserviços, táticas de redundância, isolamento e recuperação.
  - [x] Redigir technical memos ADD para `ASR-AVAIL` e `ASR-COMPAT` (incluindo evolução independente de APIs, versionamento e política de *non-breaking changes* para clientes).
  - [x] Documentar e justificar os padrões **Database-per-Service**, **Transactional Outbox** e **Domain Events** (catálogo de eventos, esquemas JSON e semântica de entrega/idempotência).
  - [x] Criar diagramas C4 de Componentes e fluxos de dados/eventos entre microserviços.
- **Critérios de Aceitação (Nível 5):** Decisões fundamentadas com alternativas comparadas (ex.: 2PC vs. Outbox; CDC vs. testes E2E); catálogo de eventos claro e alinhado com os contratos Pact.

#### `ISSUE-05` ([#34](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/34)) `[ARQSOFT]` — ADD Iteração 3: Elasticidade, Messaging (RabbitMQ) e Padrão Saga para Processos Distribuídos
- **Responsável:** **Gonçalo**
- **Critérios / ASRs:** `ARQSOFT 1.1, 1.2, 1.3` (`ASR-ELAST`)
- **Dependências:** `ISSUE-02`
- **Tarefas:**
  - [x] Redigir technical memos ADD para `ASR-ELAST` (táticas de ajustamento de capacidade, escalabilidade horizontal stateless, uso parcimonioso de hardware e overhead de infraestrutura).
  - [x] Documentar e justificar **Messaging via Message Broker (RabbitMQ)** (topologia de exchanges, queues, routing keys, DLQ, retries) e **Saga** (comparação fundamentada entre Coreografia e Orquestração + compensações).
  - [x] Fixar o padrão comum das Sagas segundo as **regras obrigatórias** (Fase 1, ponto 5): coreografia, `202 Accepted`, estado `PENDING`, compensação só de quem alterou estado, timeout pelo serviço que espera, Outbox, consumidores idempotentes e IDs gerados no backend. Definir os nomes e esquemas dos eventos de pedido, confirmação e cancelamento. Os diagramas de cada Saga ficam com o responsável do respetivo RF.
- **Critérios de Aceitação (Nível 5):** Topologia RabbitMQ e padrão comum das Sagas completamente especificados, com análise crítica de consistência eventual, idempotência e isolamento.
- **Estado:** feito em `2026-12-30` ([Iteração 3](../ARQSOFT/system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md)). A análise encontrou dois casos em que a ordem dos eventos ainda contava (secção 4.1): o do `lms-lendings` está corrigido; o do `lms-books` fica com o Rafael.

---

### Bloco C — Implementação de Microserviços, Padrões e RF1–RF3 (`ISSUE-06` a `ISSUE-11`)

#### `ISSUE-06` ([#35](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/35)) `[ARQSOFT]` — Evolução de `lms-books` (CQRS, Polyglot Persistence, Outbox, Fontes P1) e Camada API-led / Strangler Fig
- **Responsável:** **Rafael**
- **Critérios / ASRs:** `ARQSOFT 2.1, 2.2` (`ASR-PERF`, `ASR-API-LED`, `ASR-COMPAT`)
- **Dependências:** `ISSUE-01`, `ISSUE-03`, `ISSUE-04`
- **Tarefas:**
  - [x] Implementar separação **CQRS** em `lms-books` (write model em PostgreSQL + read model/projeção em tecnologia distinta — ex.: MongoDB ou Redis — concretizando **Polyglot Persistence**).
  - [x] Implementar **Transactional Outbox** e publicação de eventos de domínio no RabbitMQ (criação/atualização de livro, género, exemplar perdido).
  - [x] Portar/preservar a configurabilidade das **fontes bibliográficas do P1** (Google Books e Open Library configuráveis em setup time).
  - [x] Adicionar gestão do estado de exemplar/cópia de livro (disponível / emprestado / perdido) necessária ao RF3.
  - [x] Configurar roteamento **Strangler Fig** e camada **API-led** (Traefik / Gateway) preservando compatibilidade com clientes existentes.
  - [x] Expor Spring Actuator (`/actuator/health`, `/actuator/info`, métricas).
  - [x] Migrar as **estatísticas e sugestões do P1** para o lado *query*, a partir dos eventos de empréstimo e de leitor ([capacidades do P1](../ARQSOFT/system-to-be/functional-requirements/p1-capacidades.md)).
  - [x] Vistas N3 do `lms-books` (Arquitetural, Implementação, Manifestação) e Vista de Processos do CreateBook com CQRS ao nível dos componentes.
- **Critérios de Aceitação (Nível 5):** Código fiel às decisões ADD; CQRS, Polyglot Persistence, Outbox e Strangler Fig demonstráveis em execução com análise crítica de limitações.

#### `ISSUE-07` ([#36](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/36)) `[ARQSOFT]` — Implementação do RF1 (Student A): Consolidação de Género Redundante via Saga
- **Responsável:** **Rafael** *(com coordenação de Daniel no handler em `lms-readers`)*
- **Critérios / ASRs:** `ARQSOFT 2.1, 2.2`
- **Dependências:** `ISSUE-05`, `ISSUE-06`, `ISSUE-08`
- **Tarefas:**
  - [x] Implementar endpoint único (para bibliotecário) que consolida um género redundante noutro género existente.
  - [x] Coreografar a **Saga** entre `lms-books` (reclassificação de livros e desativação/remoção do género redundante) e `lms-readers` (atualização consistente dos interesses dos leitores).
  - [x] Desenhar os diagramas UML (sequência/estados) da Saga do RF1, com caminho feliz e compensação.
  - [x] Cumprir as regras obrigatórias das Sagas (Fase 1, ponto 5): resposta `202 Accepted`, estado `PENDING` até à confirmação, compensação por timeout e consumidores idempotentes.
  - [x] Implementar passos de compensação (rollback lógico) caso `lms-readers` falhe ou o género alvo seja inválido.
  - [x] Escrever testes automatizados (unitários + integração da Saga, incluindo caminho de falha e compensação).
- **Critérios de Aceitação (Nível 5):** Demonstração fim-a-fim do pedido único com consistência entre catálogo e interesses dos leitores, inclusive sob falha simulada com compensação verificada.

#### `ISSUE-08` ([#37](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/37)) `[ARQSOFT]` — Novo Microserviço `lms-readers` (DB-per-Service, Outbox, Notificações P1) e Evolução de `lms-authnusers`
- **Responsável:** **Daniel**
- **Critérios / ASRs:** `ARQSOFT 2.1, 2.2` (`ASR-AVAIL`, `ASR-COMPAT`)
- **Dependências:** `ISSUE-01`, `ISSUE-04`
- **Tarefas:**
  - [x] Criar projeto Maven independente `Projeto_2/services/lms-readers/` (Java 21, Spring Boot 3.2.5, `Dockerfile`, PostgreSQL dedicado — **Database-per-Service**).
  - [x] Implementar **Transactional Outbox**, consumo de eventos de género/empréstimo e publicação de eventos de leitor no RabbitMQ.
  - [x] Portar/preservar os **mecanismos configuráveis de notificação de leitores do P1** (Email, SMS, Webhook — selecionáveis em setup time), com os testes do P1 adaptados (Rafael).
  - [x] Suportar interesses por género (RF1), encerramento de filiação (RF2) e estado de bloqueio para novos empréstimos (RF3).
  - [x] Evoluir `Projeto_2/services/lms-authnusers/` com Outbox/eventos, operação de desativação de conta preservando histórico (RF2) e Actuator.
- **Critérios de Aceitação (Nível 5):** `lms-readers` e `lms-authnusers` autónomos, sem partilha de BD, com Outbox funcional, notificações P1 preservadas e endpoints de saúde ativos.

#### `ISSUE-09` ([#38](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/38)) `[ARQSOFT]` — Implementação do RF2 (Student B*): Encerramento de Filiação de Leitor e Desativação de Conta via Saga
- **Responsável:** **Daniel** *(com coordenação de Gonçalo na verificação em `lms-lendings`)*
- **Critérios / ASRs:** `ARQSOFT 2.1, 2.2`
- **Dependências:** `ISSUE-05`, `ISSUE-08`, `ISSUE-10`
- **Tarefas:**
  - [x] Implementar endpoint único (para bibliotecário) que inicia o encerramento de filiação de leitor e desativação da respetiva conta (`POST /api/readers/{year}/{seq}/closure-requests` → `202 Accepted` + `GET /api/readers/closure-requests/{sagaId}`).
  - [x] Implementar a **Saga** envolvendo `lms-lendings` (verificar ausência de empréstimos ativos), `lms-readers` (encerrar filiação) e `lms-authnusers` (desativar conta de utilizador). *(Ensaiada com os 4 serviços reais, pelo gateway: sucesso, rejeição, falha na conta e timeout com compensação.)*
  - [x] Desenhar os diagramas UML (`VP_N1..N3_CloseReader` e `VP_CloseReader_States`, `.puml` + `.png`) da Saga do RF2, incluindo o caminho de rejeição e a compensação.
  - [x] Cumprir as regras obrigatórias das Sagas (Fase 1, ponto 5): resposta `202 Accepted`, estado `PENDING` até à confirmação, *fan-out/fan-in*, compensação por timeout e consumidores idempotentes.
  - [x] Garantir preservação integral do histórico de empréstimos e impedir encerramento caso existam empréstimos ativos. *(Recusa com empréstimo ativo confirmada pelo gateway com os 4 serviços, também no Staging com 2 réplicas; histórico depois do encerramento coberto por teste em `LMSLendingsIntegrationIT`. O monólito não faz parte dos ambientes da `#43`.)*
  - [x] Implementar compensação caso a desativação da conta em `lms-authnusers` falhe (ou *timeout*), com testes automatizados de sucesso (ambas as ordens *fan-in*), rejeição e compensação (`ReaderClosureSagaIT`, `ReaderClosureSagaTest`).
- **Critérios de Aceitação (Nível 5):** Fluxo único validado para leitor sem empréstimos ativos, rejeição correta para leitor com empréstimo ativo, histórico preservado e compensação demonstrável.

#### `ISSUE-10` ([#39](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/39)) `[ARQSOFT]` — Novo Microserviço `lms-lendings` (DB-per-Service, CQRS, Outbox, Políticas P1 e Topologia RabbitMQ)
- **Responsável:** **Gonçalo**
- **Critérios / ASRs:** `ARQSOFT 2.1, 2.2` (`ASR-ELAST`)
- **Dependências:** `ISSUE-01`, `ISSUE-05`
- **Tarefas:**
  - [x] Criar projeto Maven independente `Projeto_2/services/lms-lendings/` (Java 21, Spring Boot 3.2.5, `Dockerfile`, BD própria — **Database-per-Service**).
  - [x] Implementar **CQRS** (projeções de consulta para empréstimos/relatórios e estado replicado de livros/leitores), **Transactional Outbox** e topologia RabbitMQ (exchanges, queues, DLQs). *(O estado replicado está no `lms-lendings`. As projeções para relatórios estão no lado query do `lms-books` e no `lms-readers`, alimentadas pelos eventos do `lms-lendings`; dentro do serviço não há um segundo modelo de leitura.)*
  - [x] Portar/preservar as **políticas de empréstimo configuráveis do P1** (parâmetros externos em setup time, seleção em runtime e especificação complementar), incluindo a API de administração e as políticas dinâmicas (Rafael, [detalhe](../ARQSOFT/system-to-be/functional-requirements/p1-capacidades.md#3-políticas-de-empréstimo)).
  - [x] Suportar consulta de empréstimos ativos por leitor (RF2), bloqueio de novos empréstimos a leitores bloqueados ou exemplares perdidos, e Actuator.
- **Critérios de Aceitação (Nível 5):** `lms-lendings` operacional e escalável horizontalmente, políticas de empréstimo P1 configuráveis externamente e mensageria fiável com DLQ.

#### `ISSUE-11` ([#40](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/40)) `[ARQSOFT]` — Implementação do RF3 (Student C): Registo de Perda de Exemplar em Empréstimo Ativo via Saga
- **Responsável:** **Gonçalo** *(com coordenação de Rafael em `lms-books` e Daniel em `lms-readers`)*
- **Critérios / ASRs:** `ARQSOFT 2.1, 2.2`
- **Dependências:** `ISSUE-05`, `ISSUE-06`, `ISSUE-08`, `ISSUE-10`
- **Tarefas:**
  - [x] Implementar endpoint único (para bibliotecário) para reportar perda de exemplar associado a um empréstimo ativo.
  - [x] Implementar a **Saga** across `lms-lendings` (fechar empréstimo com desfecho de perda), `lms-books` (marcar exemplar como perdido/indisponível para empréstimo) e `lms-readers` (bloquear leitor para novos empréstimos).
  - [x] Desenhar os diagramas UML (sequência/estados) da Saga do RF3, com caminho feliz e compensação em falha parcial.
  - [x] Cumprir as regras obrigatórias das Sagas (Fase 1, ponto 5): resposta `202 Accepted`, estado `PENDING` até à confirmação, compensação por timeout e consumidores idempotentes.
  - [x] Garantir que os registos históricos preservam integralmente a associação entre leitor, empréstimo e livro perdido.
  - [x] Implementar compensação em falha parcial (ex.: reverter fecho/estado se algum participante falhar) e testes automatizados completos.
- **Critérios de Aceitação (Nível 5):** Demonstração reproduzível do pedido único, consistência nos 3 serviços, preservação histórica e compensação validada sob falha induzida.

---

### Bloco D — Testes de Contrato CDC / Pact (`ISSUE-12`)

#### `ISSUE-12` ([#41](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/41)) `[AMBOS]` — Testes de Contrato Orientados pelo Consumidor (CDC / Pact) e Verificação do Fornecedor
- **Responsáveis:** **Daniel** (`lms-readers` & `lms-authnusers` + Pact Broker e caso de incompatibilidade), **Rafael** (`lms-books` + verificação no pipeline, `ISSUE-13`), **Gonçalo** (`lms-lendings`) — *Coletiva com autoria explícita por serviço; coordena: Daniel*
- **Critérios / ASRs:** `ARQSOFT 2.3` (`ASR-COMPAT`) + `ODSOFT 1.4` *(60% do Critério 1!)*
- **Dependências:** `ISSUE-06`, `ISSUE-08`, `ISSUE-10`
- **Tarefas:**
  - [x] Estender os testes Pact existentes (`lms-books/src/test/java/CDC/`) para cobrir os contratos de produção/consumo de eventos (e chamadas REST críticas) entre todos os microserviços. *(A única chamada REST entre serviços, `lms-readers` → `lms-authnusers`, tem contrato desde `2026-12-30`: [cdc-contracts, secção 3.2](../ODSOFT/pipelines/cdc-contracts.md#32-contrato-rest-entre-lms-readers-e-lms-authnusers).)*
    - [x] `lms-books` (Rafael): consumidor de `lms-readers` (RF1), `lms-lendings` (RF3 e empréstimos) e do próprio lado *query* (*snapshot*); fornecedor dos eventos de catálogo, RF1 e RF3, verificado contra os *pacts* do *build* e do Broker. *Routing key* nos metadados de todos os contratos.
    - [x] `lms-readers` e `lms-authnusers` (Daniel): 6 *pacts* consumidor (`readers → books` RF1, `readers → books-query` *snapshot* das estatísticas, `readers → authnusers` `UserUpdated` + RF2 + REST, `readers → lendings` notificações/CQRS/RF2/RF3, `authnusers → lendings` RF2, `authnusers → readers` RF2 compensação) + verificadores de fornecedor (`ReadersMessageProviders`/`UsersMessageProviders` + `*FromPactBrokerCDCIT`); todos os 15 *pacts* / 60 interações verificados e `can-i-deploy` verde nos 4 serviços sem `--ignore`.
    - [x] `lms-lendings` (Gonçalo): verificar os *pacts* publicados contra `lms-lendings` e escrever os *pacts* consumidor de `lms-lendings` (`#39`/`#40`). *(Verificador e 3 *pacts* feitos, já com os 3 eventos da RF2 e o *snapshot* das estatísticas, e verificados pela etapa `Contracts` do Jenkins a `2026-12-30`.)*
  - [x] Configurar publicação automática de pacts para o **Pact Broker** com versão ligada ao commit Git e verificação automática do fornecedor sem levantar o sistema inteiro: etapa *Contracts* do [`service-pipeline.groovy`](../../ci/service-pipeline.groovy) (Rafael), usada pelos quatro serviços; ambientes do Broker em `infra/pact/create-environments.sh`.
  - [x] Executar e documentar um **cenário de incompatibilidade real** (alteração *breaking* no payload de `GenreConsolidationReadersUpdated` em `lms-readers`, na `routingKey` de `UserUpdated` em `lms-authnusers` e no cabeçalho REST `Authorization` em `AuthApi`) comprovando a deteção e o bloqueio de progressão na CI (`docs/ODSOFT/pipelines/cdc-contracts.md`). *O primeiro caso travou o `lms-readers-ci` #2 na etapa `Contracts` (`2026-12-30`); os outros dois foram demonstrados e arquivados contra o Broker local (`2027-01-02`), além da recusa real de `can-i-deploy` no `lms-books-cd` #6.*
  - [x] Redigir análise crítica sobre abrangência, gestão de versões (`can-i-deploy`), evolução de esquemas e limitações dos CDC (`docs/ODSOFT/pipelines/cdc-contracts.md`).
- **Critérios de Aceitação (Nível 5):** Contratos versionados no Pact Broker, logs de verificação em CI para sucesso e falha (contrato incompatível bloqueado), e análise crítica documentada para ambas as cadeiras.

---

### Bloco E — CI/CD, Provisioning como Código, Registry e Protocolo (`ISSUE-13` a `ISSUE-18`)

#### `ISSUE-13` ([#42](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/42)) `[ODSOFT]` — CI Partilhada e Pipelines Independentes por Serviço, Imagem Versionada e Registry
- **Responsável:** **Rafael**
- **Critérios / ASRs:** `ODSOFT 1.1, 1.2, 1.3, 1.5, 2.2`, `ODSOFT NFR 4`
- **Dependências:** `ISSUE-01`
- **Tarefas:**
  - [x] Criar o modelo de pipeline comum (lógica Groovy reutilizável em `Projeto_2/ci/`) e um `Jenkinsfile` por serviço em `Projeto_2/services/<serviço>/`, com **Included Regions** para que cada alteração só dispare o pipeline do seu serviço. Começar pelos dois serviços fornecidos e acrescentar `lms-readers` e `lms-lendings` quando existirem.
  - [x] Manter o build num único `./mvnw -B clean verify` por serviço, com análise estática (regras versionadas), testes unitários (≥2 classes) e mutação (PITest em classes de domínio) configurados no `pom.xml`, como no P1; registar **casos de sucesso e de falha induzida** que bloqueiam o pipeline, com análise de falsos positivos e mutantes sobreviventes. *(No Jenkins: `lms-books-ci` #12 passa; #13, #14 e #15 bloqueados pelos testes, pelo PIT e pelo SpotBugs.)*
  - [x] Integrar no pipeline a publicação dos pacts e a verificação do fornecedor (`can-i-deploy`) definidas na `ISSUE-12`. *(Etapa `Contracts` nos quatro Jenkinsfiles; `canIDeploy`/`recordDeployment` prontos para os pipelines de deploy da `ISSUE-15`; ver `ci-pipelines.md`.)*
  - [x] Automatizar o build de imagem Docker versionada (versão + commit SHA, sem `:latest`) e a publicação no Container Registry com credenciais protegidas no Jenkins; demonstrar o `pull` da mesma imagem no destino.
- **Critérios de Aceitação (Nível 5):** Um pipeline por serviço, disparado só por alterações desse serviço; relatórios ligados ao commit; imagem com tag/digest rastreável no registry; casos de falha controlada documentados.

#### `ISSUE-14` ([#43](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/43)) `[ODSOFT]` — Aprovisionamento e Configuração de Ambientes como Código (Dev, Staging, Prod com ≥2 Réplicas + Traefik) e Gestão de Segredos
- **Responsável:** **Gonçalo**
- **Critérios / ASRs:** `ODSOFT 2.1` *(70% do Critério 2!)*, `ODSOFT NFR 5`, `ODSOFT §1.4.2` (≥2 réplicas)
- **Dependências:** `ISSUE-01`
- **Tarefas:**
  - [x] Criar e versionar em `Projeto_2/infra/` os Dockerfiles otimizados (multi-stage) e stacks Docker Swarm / Compose separados para **Development**, **Staging** e **Production**, começando pelos dois serviços fornecidos.
  - [x] Garantir **≥2 instâncias concorrentes em Produção** e **≥2 instâncias separadas concorrentes em Staging** para cada serviço aplicacional.
  - [x] Configurar redes isoladas por ambiente, volumes persistentes por BD, roteamento Traefik dinâmico e ficheiros de configuração parametrizados sem segredos em texto claro.
  - [x] Gerir segredos e parâmetros por ambiente (Jenkins Credentials, Docker secrets/env files fora do Git) para todos os serviços. *(verificado com `infra/environments/secrets-check.sh`; a chave da API Ninjas exposta no P1 saiu dos ficheiros, mas continua no histórico do Git e ainda tem de ser revogada)*
  - [x] Demonstrar a recriação limpa e reprodutível de um ambiente completo a partir do código versionado e justificar alternativas de alojamento e persistência.
- **Critérios de Aceitação (Nível 5):** Ambientes Dev, Staging e Prod recriáveis de forma determinística via código, ≥2 réplicas verificadas em Staging e Prod, zero segredos no repositório ou nos logs, e decisões de alojamento/redes/volumes fundamentadas.

#### `ISSUE-15` ([#44](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/44)) `[ODSOFT]` — Promoção entre Ambientes: Deploy Automático do Serviço A (`lms-books`) e Aprovação Manual do Serviço B (`lms-authnusers`)
- **Responsável:** **Rafael**
- **Critérios / ASRs:** `ODSOFT 3.1` *(10/150)*, `ODSOFT 3.2` *(25/150)*, `ODSOFT §1.4.2`
- **Dependências:** `ISSUE-13`, `ISSUE-14`
- **Tarefas:**
  - [x] Implementar o **deployment automático do Serviço A (`lms-books`) em produção** após sucesso em Dev e Staging, sem passos manuais, com verificações pós-deploy (suite da `ISSUE-17`) e tratamento de falhas (`ODSOFT 3.1`). *(`infra/promotion/lms-books.Jenkinsfile`; `lms-books-cd` #1 e #3 no Jenkins do grupo, do CI a produção em 41 min; falha induzida em *Staging* bloqueada e versão anterior reposta no #5; em produção, ensaiada num Jenkins temporário)*
  - [x] Implementar **notificação automática** (email ou equivalente) ao utilizador que disparou o pipeline do Serviço B (`lms-authnusers`), com o **link para a instância em Staging (não produção)**. *(email com o link para o Swagger de Staging e para a página da decisão; sem email aceite pelo servidor, o build falha; verificado no `lms-authnusers-cd` #1)*
  - [x] Implementar **gate de aprovação manual** (`input` com permissões/timeout) que bloqueia o deployment em produção até decisão explícita; validar e documentar os 3 desfechos (**aprovação, rejeição e expiração**) e uma tentativa de progressão indevida. *(os três desfechos no Jenkins do grupo, `lms-authnusers-cd` #1 a #4; ensaiados num Jenkins temporário o botão Abort, um utilizador fora da lista, um pedido anónimo e uma promoção sem aprovação; ver `promotion.md`)*
  - [x] Bloquear a promoção quando a verificação de contratos (`can-i-deploy`) falha. *(antes de cada ambiente; recusas verificadas)*
- **Critérios de Aceitação (Nível 5):** Serviço A chega a produção sem intervenção manual, com versão da imagem e verificações pós-deploy registadas; Serviço B só avança após decisão registada, com evidência reproduzível dos 3 desfechos.

#### `ISSUE-16` ([#45](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/45)) `[ODSOFT]` — Deployment em Servidor Docker Remoto e Health Checks com Rollback Automático em Produção
- **Responsável:** **Gonçalo**
- **Critérios / ASRs:** `ODSOFT 3.3` *(25/150)*, `3.7` *(5/150)*, `ODSOFT NFR 6`
- **Dependências:** `ISSUE-13`, `ISSUE-14`
- **Tarefas:**
  - [ ] Configurar ligação segura (SSH / Docker Context / TLS com credenciais protegidas no Jenkins) ao **servidor Docker remoto** (VM ISEP ou cloud) e executar o deployment do sistema no host remoto (`ODSOFT 3.3`).
  - [ ] Verificar endpoints remotos acessíveis, versões implantadas, redes e persistência no servidor remoto.
  - [x] Configurar **health checks em Produção** (Actuator + Swarm `HEALTHCHECK` + Traefik) e política de **rollback automático para a versão anterior** quando os health checks falham (`ODSOFT 3.7`, `ODSOFT NFR 6`); validar estados saudável, não saudável, deteção e rollback efetivo (incluindo análise de falsos positivos e tempos).
- **Critérios de Aceitação (Nível 5):** Deployment remoto reproduzível sem segredos expostos e rollback automático em produção comprovado por falha induzida.

#### `ISSUE-17` ([#46](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/46)) `[ODSOFT]` — Smoke Tests (Dev/Staging) e Suite de Testes de Validação Pós-Deploy
- **Responsável:** **Daniel**
- **Critérios / ASRs:** `ODSOFT 3.6` *(5/150)*; base para as verificações pós-deploy de `3.1` e para a revogação automática de `4.2`
- **Dependências:** `ISSUE-13`, `ISSUE-14`
- **Tarefas:**
  - [x] Implementar suites de **smoke tests** automatizadas executadas em **Dev e Staging** no pipeline, demonstrando bloqueio da progressão quando uma verificação essencial falha (`ODSOFT 3.6`). *(Suite `ci/validation/smoke_test.py` e helper `smokeTest` em `ci/service-pipeline.groovy` concluídos e executados nos ambientes Dev e Staging da `#43`, em todas as réplicas e com falhas controladas arquivadas em `docs/ODSOFT/pipelines/evidence/validation/`; ligadas à promoção da `#44`: no Jenkins do grupo, `lms-books-cd` #1 com 9/9 em Dev e 13/13 em *Staging*, `lms-authnusers-cd` #1 com 6/6 e 8/8; no `lms-books-cd` #2 e #5, a falha controlada em *Staging* bloqueou a produção, com reposição validada a 13/13 no #5.)*
  - [x] Criar uma **suite de testes de validação pós-deploy/pós-exposição** (verificações funcionais essenciais por serviço), reutilizada nas verificações de produção do Serviço A (`ISSUE-15`), no Blue/Green (`ISSUE-19`) e na revogação automática do Canary (`ISSUE-20`). *(Suite `ci/validation/post_deploy_validation.py` e helper `postDeployValidation` prontos e validados com `21/21` auto-testes; ligada ao `canary.sh` da `#49` e ao `blue-green.sh` da `#48` e à verificação de produção da `#44`, com 19/19 no `lms-books-cd` #1 e 13/13 no `lms-authnusers-cd` #1.)*
  - [x] Documentar o âmbito de cada suite, falsos positivos/negativos e tempos de execução (`docs/ODSOFT/pipelines/smoke-and-validation.md`).
- **Critérios de Aceitação (Nível 5):** Smoke tests a proteger Dev e Staging com falha demonstrada; suite de validação usada por pelo menos dois fluxos do pipeline.

#### `ISSUE-18` ([#47](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/47)) `[AMBOS]` — Protocolo de Medição Repetível e Instrumentação de Observabilidade para Campanhas
- **Responsável:** **Daniel** *(Lead)*, com revisão de Rafael e Gonçalo
- **Critérios / ASRs:** `C1` (Measurement Protocol), `ODSOFT 3.4, 3.5, 4.1`, `ARQSOFT 2.4`
- **Dependências:** `ISSUE-02`, `ISSUE-14`
- **Tarefas:**
  - [x] Redigir o **Protocolo de Medição Repetível** em `Projeto_2/docs/ODSOFT/` **antes** de executar campanhas: perguntas de avaliação, métricas (latência p50/p95/p99, throughput, erros, disponibilidade, CPU/RAM, n.º réplicas, tempos de scaling/recuperação), ferramentas (k6/JMeter + Docker stats/Prometheus), datasets, warm-up, n.º de repetições, critérios de aceitação e limitações/ameaças à validade.
  - [x] Configurar scripts/stack leve de recolha automatizada de métricas de contentores e pedidos (exportando CSV/JSON brutos para `Projeto_2/campaigns/`).
  - [x] Definir a secção de desenho experimental limitado reutilizada em `Projeto_2/docs/ARQSOFT/` (alinhada com C1).
- **Critérios de Aceitação (Nível 5):** Protocolo completo, versionado e datado antes das campanhas, garantindo que qualquer membro consegue reexecutar as medições com resultados comparáveis.
- **Estado:** congelado em `2026-12-30` como `v1.0-frozen` ([protocolo](../ODSOFT/measurement/measurement-protocol.md)).

---

### Bloco F — Estratégias Individuais de Rollout e Release (`ISSUE-19` a `ISSUE-24`)

#### `ISSUE-19` ([#48](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/48)) `[ODSOFT]` — Rollout Individual (Daniel): Blue/Green Deployment
- **Responsável:** **Daniel**
- **Critérios / ASRs:** `ODSOFT 3.8` *(individual — 30/150)* + evidência complementar para `ODSOFT 4.1`
- **Dependências:** `ISSUE-14`, `ISSUE-17`, `ISSUE-18`
- **Tarefas:**
  - [x] Implementar e versionar o fluxo **Blue/Green** do `lms-authnusers` em [`infra/rollout/blue-green/`](../../infra/rollout/blue-green/) (substituindo os scripts starter de demonstração por Traefik `v3.6.2` com troca atómica via `active-slot.yml`, PostgreSQL `16.6` único, *warm standby* e validação prévia *dark* via [`blue-green-validation.sh`](../../ci/validation/blue-green-validation.sh) / `#46`).
  - [x] Executar transição Blue → Green sob tráfego contínuo medido (antes, durante e depois), recolhendo pedidos, taxa de erro e disponibilidade como evidência de zero-downtime no deployment (apoio complementar a `ODSOFT 4.1`, cuja evidência principal de etapas progressivas está na `ISSUE-23`). *(Campanha oficial de `2027-01-01` em Swarm local: 3 promoções entre duas versões diferentes, com 0 erros em `4088` pedidos.)*
  - [x] Induzir falha controlada na nova versão e demonstrar recuperação imediata (switch-back para a cor anterior). *(Cenários `dark-validation-failure`, `not-ready` e `post-switch-rollback` na campanha oficial, 3 repetições cada, com 0 erros; tráfego de volta à versão anterior em 7,0 a 7,4 s desde a falha.)*
  - [x] Documentar autoria individual, arquitetura, comparação com Canary/Rolling Update, limites da medição e compromissos de capacidade/custo ([`docs/ODSOFT/rollout-release/blue-green-rollout.md`](../ODSOFT/rollout-release/blue-green-rollout.md)).
- **Critérios de Aceitação (Nível 5):** Execução reproduzível de Blue/Green com zero erros observados na transição sob carga definida, recuperação imediata validada e análise crítica completa.

#### `ISSUE-20` ([#49](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/49)) `[ODSOFT]` — Rollout Individual (Rafael): Canary Rollout + Revogação Automática da Release perante Falhas
- **Responsável:** **Rafael**
- **Critérios / ASRs:** `ODSOFT 3.8` *(individual — 30/150)* + `ODSOFT 4.2` *(30% de Release!)*
- **Dependências:** `ISSUE-13`, `ISSUE-14`, `ISSUE-17`
- **Tarefas:**
  - [x] Implementar/adaptar e versionar o fluxo **Canary** via Docker Swarm + Traefik (`infra/rollout/rolloutCanary.sh`, `setWeights.sh`, `dynamic/canaryConfig.yml`) com versões coexistentes e etapas progressivas (ex.: 10% → 30% → 60% → 100%).
  - [x] Acoplar **testes automatizados de validação da release** (suite da `ISSUE-17`) após cada passo canary.
  - [x] Implementar e demonstrar **revogação automática da release** (`ODSOFT 4.2`): induzir falha nos testes de validação e comprovar que o pipeline/script retira automaticamente o tráfego da versão problemática (peso canary → 0% / restauração da versão estável) e verifica o estado final seguro.
  - [x] Documentar autoria individual, tempos de deteção/revogação, análise de falsos alarmes e compromissos face a Blue/Green e Rolling Update.
- **Estado:** feito em [`infra/rollout/canary`](../../infra/rollout/canary/) e documentado em [canary-rollout.md](../ODSOFT/rollout-release/canary-rollout.md), com execuções medidas em `campaigns/rollout-release/canary/results/` e no job Jenkins `lms-books-canary` (#1 e #4 promovidas; #2 e #3 revogadas a 10 %, o #3 com o *build* `UNSTABLE`). Campanha oficial com a `v1.0-frozen` e a suite da `ISSUE-17` feita a 2027-01-01: 9 execuções, todas com o desfecho esperado. As do Jenkins usaram ainda uma suite própria (`validate-release.sh`). Falta correr nos ambientes da `ISSUE-14`/`ISSUE-16`.
- **Critérios de Aceitação (Nível 5):** Canary reproduzível em sucesso e falha induzida, com revogação automática verificável em logs e métricas e explicação crítica do mecanismo.

#### `ISSUE-21` ([#50](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/50)) `[ODSOFT]` — Rollout Individual (Gonçalo): Rolling Update + Dark Launch e Kill Switch
- **Responsável:** **Gonçalo**
- **Critérios / ASRs:** `ODSOFT 3.8` *(individual — admitido para grupos de 3)* + `ODSOFT 4.3` *(20% de Release!)*
- **Dependências:** `ISSUE-14`, `ISSUE-16`
- **Tarefas:**
  - [x] Configurar e demonstrar **Rolling Update** em Docker Swarm (`update_config`: `parallelism`, `delay`, `monitor`, `failure_action: rollback`; `rollback_config`), evidenciando versões coexistentes, atualização progressiva das réplicas, falha controlada e rollback automático (`ODSOFT 3.8`).
  - [x] Implementar e demonstrar **Dark Launch** (nova funcionalidade/versão implantada em produção sem exposição funcional ao público — ex.: rota/header restrito ou execução em sombra) (`ODSOFT 4.3`).
  - [x] Implementar e demonstrar **Kill Switch** (flag/configuração dinâmica versionada que desativa imediatamente a funcionalidade em runtime **sem novo deployment**), validando estados antes e depois (`ODSOFT 4.3`).
  - [x] Analisar riscos de exposição indevida, gestão/retirada de flags, disponibilidade durante Rolling Update e compromissos.
- **Estado:** feito no `lms-lendings` e medido no *staging* local. Rolling Update em [rolling-update.md](../ODSOFT/rollout-release/rolling-update.md): campanha oficial com seis trocas (2 pedidos falhados em 31 210) e três falhas controladas revertidas. Dark Launch e Kill Switch em [dark-launch-kill-switch.md](../ODSOFT/rollout-release/dark-launch-kill-switch.md): três execuções oficiais. Falta correr no servidor real da `ISSUE-16`.
- **Critérios de Aceitação (Nível 5):** Rolling Update com falha controlada + rollback reproduzível; Dark Launch e Kill Switch verificados independentemente com logs de estado antes/depois sem redeploy.

#### `ISSUE-22` ([#51](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/51)) `[ODSOFT]` — Release Individual (Rafael): Acesso Interno / Beta (Internal / Beta Access)
- **Responsável:** **Rafael**
- **Critérios / ASRs:** `ODSOFT 4.4` *(individual — 30% de Release!)*
- **Dependências:** `ISSUE-20`
- **Tarefas:**
  - [x] Implementar mecanismo de segmentação de audiência (ex.: claim JWT/role ou header/lista de utilizadores beta) que expõe uma nova funcionalidade/variante apenas a utilizadores internos/beta.
  - [x] Validar autonomamente **inclusão** (utilizadores beta acedem) e **exclusão** (utilizadores públicos não acedem).
  - [x] Recolher métricas de uso/erro da audiência beta, definir critérios objetivos de progressão para público geral e analisar riscos de exposição e enviesamento de amostra.
- **Estado:** feito com os livros relacionados do `lms-books` (`GET /api/books/{isbn}/related`): listas de utilizadores em vez de *role*, estágios `OFF`/`INTERNAL`/`BETA`/`GENERAL` mudados sem *deploy* e progressão automática em [`infra/release/beta`](../../infra/release/beta/). Documentado em [beta-release.md](../ODSOFT/rollout-release/beta-release.md), com a campanha oficial (`v1.0-frozen`, 9 execuções a 2027-01-01) em `campaigns/rollout-release/beta/results/` e duas execuções no Jenkins (`lms-books-beta` #4 `SUCCESS` e #5 `UNSTABLE`). Falta correr nos ambientes da `ISSUE-14`/`ISSUE-16`.
- **Critérios de Aceitação (Nível 5):** Evidência reproduzível de inclusão/exclusão, métricas recolhidas, comparação com release gradual e A/B testing e análise crítica de limitações.

#### `ISSUE-23` ([#52](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/52)) `[ODSOFT]` — Release Individual (Daniel): Release Gradual (Gradual Release) + Exposição Progressiva Sem Interrupção Observável
- **Responsável:** **Daniel**
- **Critérios / ASRs:** `ODSOFT 4.4` *(individual — 30% de Release!)* + `ODSOFT 4.1` *(20% de Release!)*
- **Dependências:** `ISSUE-14`, `ISSUE-18` *(desacoplada de `ISSUE-19` — controlo de exposição separado do deployment)*
- **Tarefas:**
  - [x] Implementar estratégia de **Release Gradual** por anéis/percentagem de utilizadores ou tráfego controlada por feature flag/segmentação em runtime **com estado partilhado entre réplicas** (sem redeploy, ex.: `0% → 10% → 25% → 50% → 100%`). *(Motor `featureflags` + `enhanced-account-profile` em `lms-authnusers`, PostgreSQL + cache TTL `500 ms` + invalidação RabbitMQ fanout, hash SHA-256 determinístico e kill switch.)*
  - [x] Validar inclusão/exclusão por grupo em cada etapa, monitorizar métricas por fase (latência, erros, adoção) e aplicar condições explícitas de progressão ou recuo. *(Campanha oficial de `2027-01-01` no Staging, com 2 réplicas: 0 desvios em 100 contas por etapa e 3 recuos automáticos.)*
  - [x] Executar tráfego contínuo medido ao longo de todas as etapas de progressão (recolhendo pedidos, erros HTTP = `0`, latência e disponibilidade antes, durante e depois de cada transição, com condições e limites de medição explicitados) para comprovar **exposição progressiva sem interrupção observável** (`ODSOFT 4.1`). *(Campanha oficial: 0 erros em 9004 pedidos, em 3 progressões e 3 recuos.)*
  - [x] Comparar alternativas (Beta, A/B), analisar riscos de exposição progressiva e limites/enviesamentos das métricas recolhidas. *([`docs/ODSOFT/rollout-release/gradual-release.md`](../ODSOFT/rollout-release/gradual-release.md); resultados oficiais na secção 6.4.)*
- **Critérios de Aceitação (Nível 5):** Etapas graduais demonstráveis com zero erros observados sob tráfego contínuo (`4.1`), métricas comparáveis por fase, critérios de progressão justificados e análise crítica dos compromissos.

#### `ISSUE-24` ([#53](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/53)) `[ODSOFT]` — Release Individual (Gonçalo): A/B Testing
- **Responsável:** **Gonçalo**
- **Critérios / ASRs:** `ODSOFT 4.4` *(individual — 30% de Release!)*
- **Dependências:** `ISSUE-21`
- **Tarefas:**
  - [x] Implementar duas variantes mensuráveis (Variante A vs. Variante B — ex.: duas variantes de apresentação/ordenação de catálogo ou política de recomendação/empréstimo) com atribuição determinística/consistente de utilizadores (*stickiness*).
  - [x] Validar inclusão e exclusão de cada segmento e recolher métricas comparativas por variante (taxa de sucesso/conversão, tempo de resposta, utilização).
  - [x] Analisar criticamente enviesamentos (tamanho de amostra, efeitos de novidade, distribuição desigual), limites das conclusões e decisão fundamentada entre A e B.
- **Estado:** feito com os livros recomendados do `lms-lendings` (`GET /api/lendings/recommendations`): atribuição por *hash* do leitor, igual em todas as réplicas, e conversão medida por empréstimos. Documentado em [ab-testing.md](../ODSOFT/rollout-release/ab-testing.md), com a campanha oficial (três A/A e três A/B) em `campaigns/rollout-release/ab-testing/results/`. Leitores sintéticos: prova o mecanismo, não a preferência de leitores reais. Falta correr no servidor real (`ISSUE-16`).
- **Critérios de Aceitação (Nível 5):** Variantes A e B operacionalmente verificadas, atribuição justificada, dados brutos/resumidos das métricas e análise crítica rigorosa de enviesamentos.

---

### Bloco G — Campanhas Automatizadas, Scaling e Avaliação Experimental (`ISSUE-25` a `ISSUE-28`)

#### `ISSUE-25` ([#54](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/54)) `[AMBOS]` — Campanha de Carga em Staging e Avaliação Comparativa Monólito (P1) vs. Microserviços (P2)
- **Responsáveis:** **Daniel** *(Lead)*, com apoio de Rafael (carga como etapa do pipeline de Staging)
- **Critérios / ASRs:** `ODSOFT 3.4` *(30/150)* + `ARQSOFT 2.4` (`ASR-PERF`)
- **Dependências:** `ISSUE-14`, `ISSUE-18` (e `ISSUE-06`, `ISSUE-08`, `ISSUE-10` só para a comparação P1 vs. P2)
- **Tarefas:**
  - [x] Versionar scripts e perfis de carga (normal e pico `>Y`) em `Projeto_2/campaigns/load/` com datasets reprodutíveis. *(Taxas fixadas na `#31`.)*
  - [x] Executar campanha repetível em **Staging** (≥2 réplicas) recolhendo latência (p50/p95/p99), throughput, taxa de erro e recursos (`ODSOFT 3.4`), comparando com critérios de aceitação. *(Feita a `2026-12-31`, com `n = 3` e a `v1.0-frozen`: [critério nominal cumprido](../ODSOFT/measurement/load-testing-staging.md).)*
  - [x] Executar ensaios comparáveis sobre o **monólito P1** e sobre os **microserviços P2** (1 instância vs. 2+ instâncias) (`ARQSOFT 2.4`). *(As 3 configurações medidas com `n = 3`: [comparação](../ARQSOFT/evaluation/performance-experiments.md).)*
  - [x] Arquivar resultados brutos e resumos; produzir **interpretação arquitetural** (gargalos, trade-offs, impacto de CQRS/mensageria — `ARQSOFT`) e **interpretação operacional** (variabilidade, repetibilidade, limites — `ODSOFT`). *(O Rafael reviu as decisões do `TM-01` e do `TM-02`; gráficos gerados dos dados com o [`plot_load.py`](../../campaigns/load/plot_load.py).)*
- **Critérios de Aceitação (Nível 5):** Resultados brutos e gráficos reproduzíveis, comparação justa P1 vs. P2 com múltiplas instâncias, análise rigorosa independentemente do ganho percentual obtido.

#### `ISSUE-26` ([#55](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/55)) `[AMBOS]` — Campanha de Elasticidade (Subida e Descida de Carga) e Avaliação `ASR-ELAST`
- **Responsáveis:** **Gonçalo** *(Lead)*, com apoio de Daniel
- **Critérios / ASRs:** `ODSOFT NFR 2` + `ARQSOFT 2.4` (`ASR-ELAST`)
- **Dependências:** `ISSUE-18`, `ISSUE-25`, `ISSUE-28`
- **Tarefas:**
  - [x] Automatizar em `Projeto_2/campaigns/elasticity/` um perfil de carga variável: base → pico (`>Y`) → regresso à base.
  - [x] Executar a campanha acoplada aos scripts de escalabilidade (`ISSUE-28`), observando tempo de reação, número de réplicas ao longo do tempo, consumo de CPU/RAM e **libertação efetiva de recursos** após a descida de carga.
  - [x] Produzir **interpretação arquitetural** (táticas de elasticidade, overhead de infraestrutura, limites — `ARQSOFT`) e **interpretação operacional** (tempos de resposta do scaling, histerese/oscilação — `ODSOFT`).
- **Estado:** campanha oficial feita em `2026-12-31`, com 3 repetições e o protocolo `v1.0-frozen` ([operação](../ODSOFT/measurement/elasticity-campaign.md), [arquitetura](../ARQSOFT/evaluation/elasticity-experiments.md)). Falta repetir no servidor da `#45`.
- **Critérios de Aceitação (Nível 5):** Série temporal completa (carga, latência, réplicas, CPU/RAM) comprovando scale-up e scale-down reprodutíveis e análise crítica de custos e limites.

#### `ISSUE-27` ([#56](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/56)) `[AMBOS]` — Campanha de Disponibilidade, Continuidade em Updates e Falhas Parciais Controladas
- **Responsáveis:** **Rafael** *(Lead)*, com apoio de Daniel e Gonçalo
- **Critérios / ASRs:** `ODSOFT NFR 6–7` + `ARQSOFT 2.4` (`ASR-AVAIL`)
- **Dependências:** `ISSUE-16`, `ISSUE-18`, `ISSUE-20`
- **Tarefas:**
  - [x] Automatizar em `Projeto_2/campaigns/availability/` cenários repetíveis com escopo e duração definidos:
    - Atualização de serviço durante tráfego ativo.
    - Queda forçada de 1 de 2 réplicas sob carga.
    - Falha induzida de health check em produção disparando rollback automático.
    - Indisponibilidade temporária controlada de um serviço dependente/broker (verificando degradação controlada, Outbox e recuperação após regresso).
  - [x] Recolher taxa de erro, disponibilidade observada, tempo de deteção e tempo de recuperação ([resumo](../../campaigns/availability/results/campaign-summary.md)).
  - [x] Produzir **interpretação arquitetural** (propagação de falhas, isolamento, redundância, revisão ADD — `ARQSOFT`) e **interpretação operacional** (continuidade de serviço, fiabilidade do rollback — `ODSOFT`): [ARQSOFT](../ARQSOFT/evaluation/availability-experiments.md) e [ODSOFT](../ODSOFT/measurement/availability-campaign.md).
  - [x] Repetir depois do congelamento do protocolo (`#47`), no ambiente da `#43` e já com o `lms-lendings`: [30 execuções](../ODSOFT/measurement/availability-campaign.md#35-campanha-oficial-v10-frozen). *(No servidor real repete-se com a `#45`.)*
- **Critérios de Aceitação (Nível 5):** Campanhas automatizadas, resultados brutos/resumidos e análise crítica das falhas detetadas e não detetadas.

#### `ISSUE-28` ([#57](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/57)) `[ODSOFT]` — Scripts de Escalabilidade Fundamentados nos Testes de Carga
- **Responsável:** **Daniel**
- **Critérios / ASRs:** `ODSOFT 3.5` *(20/150)*
- **Dependências:** `ISSUE-14`, `ISSUE-25`
- **Tarefas:**
  - [x] Definir regras/limiares objetivos de scale-up e scale-down (ex.: baseados em latência p95, throughput ou CPU medidos em `ISSUE-25`). *(Política `1.1` em [`infra/scaling/policy.json`](../../infra/scaling/policy.json), [calibrada](../ODSOFT/measurement/scaling-scripts.md#21-de-onde-vem-cada-valor) com a `#54` e a `#55`.)*
  - [x] Criar scripts versionados em `Projeto_2/infra/scaling/` que ajustam automaticamente réplicas em Docker Swarm (subida e descida), registam contagem antes/depois e validam estado saudável das novas réplicas. *(Em [`infra/scaling/`](../../infra/scaling/README.md), com `evaluate-scaling.py`, `scale-service.sh`, `autoscale-loop.sh` e auto-testes; ensaiados no Staging local, `2 → 4 → 2` réplicas, e usados na campanha oficial da `#55`.)*
  - [x] Executar uma **nova medição de carga após o scaling** para validar quantitativamente o efeito da alteração de capacidade. *(Orquestrador em [`campaigns/scaling/run-scaling-campaign.sh`](../../campaigns/scaling/README.md); [campanha oficial](../ODSOFT/measurement/scaling-scripts.md#42-execuções-oficiais-v10-frozen-n--3-2027-01-01) com `n = 3`.)*
  - [x] Analisar limites, efeitos adversos (ex.: saturação de BD/broker), custos e melhorias na política. *([`scaling-scripts.md`](../ODSOFT/measurement/scaling-scripts.md), com os resultados oficiais.)*
- **Critérios de Aceitação (Nível 5):** Decisão de scaling diretamente ligada aos números dos testes de carga, script reproduzível, logs antes/depois e nova medição comparada.

---

### Bloco H — Consolidação Documental e Preparação da Defesa (`ISSUE-29` a `ISSUE-30`)

#### `ISSUE-29` ([#58](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/58)) `[ARQSOFT]` — Consolidação da Documentação ARQSOFT, Matriz de Rastreabilidade e Revisão Crítica de ADD
- **Responsáveis:** **Daniel**, **Rafael**, **Gonçalo** *(Coletiva — cada um fecha e assina as suas secções; coordena: Rafael)*
- **Critérios / ASRs:** `ARQSOFT 1.1–1.3, 2.1–2.4` + `C1`
- **Dependências:** `ISSUE-03` a `ISSUE-12`, `ISSUE-25` a `ISSUE-27`
- **Tarefas:**
  - [x] Consolidar documentação em `Projeto_2/docs/ARQSOFT/` com índice navegável e matriz de rastreabilidade fim-a-fim (ASR → Cenários PO → Alternativas/Decisões ADD → Vistas C4/UML → Código/Padrões → CDC → Evidências Experimentais). *(índice e [matriz](../ARQSOFT/arqsoft-documentation.md#4-matriz-de-rastreabilidade) completos e atualizados com as medições oficiais a `2027-01-01`)*
  - [x] Revisitamento crítico das decisões ADD à luz dos dados reais recolhidos (o que funcionou, regressões/limitações, melhorias propostas). *(as três iterações [revistas](../ARQSOFT/evaluation/add-review.md) com as campanhas oficiais da `#54`, `#55` e `#56`)*
  - [x] Identificar explicitamente autoria e versões dos artefactos reutilizados de ODSOFT. *([registo](../ARQSOFT/evaluation/experimental-evaluation-design.md#4-registo-de-reutilização-odsoft--arqsoft-c1))*
  - [ ] Realizar revisão cruzada entre os 3 membros e ensaio de defesa oral ARQSOFT. *(parte do Daniel revista e confirmada em `2027-01-02`; faltam as confirmações do Rafael e do Gonçalo e o [guião](ensaio-defesa-arqsoft.md) ensaiado com os três)*
- **Critérios de Aceitação (Nível 5):** Documentação coerente 100% alinhada com o código e resultados; zero contradições entre diagramas, ADRs e implementação.

#### `ISSUE-30` ([#59](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/59)) `[ODSOFT]` — Consolidação da Documentação ODSOFT, Índice de Evidências da Grelha P2 e Interpretação Operacional
- **Responsáveis:** **Daniel**, **Rafael**, **Gonçalo** *(Coletiva — cada um fecha e assina as suas secções; coordena: Gonçalo)*
- **Critérios / ASRs:** `ODSOFT 1.1–4.4` + `C1`
- **Dependências:** `ISSUE-12` a `ISSUE-28`
- **Tarefas:**
  - [ ] Consolidar documentação em `Projeto_2/docs/ODSOFT/`: cenários com PO, protocolo de medição, pipelines por serviço, IaC, contratos, rollout (`3.8`), release (`4.4`), resultados das campanhas e interpretação operacional global (repetibilidade, fiabilidade do pipeline, limitações de medição). *(interpretação revista com todas as campanhas oficiais; faltam os resultados no servidor remoto)*
  - [ ] Criar tabela de evidências cobrindo **todos os subcritérios `1.1` a `4.4`** com links diretos para ficheiros, commits, logs de Jenkins/Registry/Remoto e dados brutos em `Projeto_2/campaigns/`. *(criada em [`evidence-and-interpretation.md`](../ODSOFT/evidence-and-interpretation.md); com os logs do Jenkins [copiados](../ODSOFT/pipelines/evidence/jenkins/README.md); falta o servidor remoto)*
  - [x] Destacar explicitamente o contributo individual de Daniel, Rafael e Gonçalo (especialmente em `3.8` e `4.4`). *(Daniel revisto e confirmado em `2027-01-02`; faltam Rafael e Gonçalo reverem a sua coluna)*
  - [ ] Realizar ensaio de defesa oral ODSOFT validando que cada membro demonstra autonomamente os seus fluxos. *([guião](ensaio-defesa-odsoft.md) pronto; falta marcar e fazer)*
- **Critérios de Aceitação (Nível 5):** Todas as evidências reproduzíveis e rastreáveis a commits/tags/digests, com cobertura completa dos 19 subcritérios da Grelha P2.

---

## 2.4 Ordem de Execução e Paralelismo Sugerido

O diagrama abaixo mostra como os 3 membros podem trabalhar em paralelo minimizando bloqueios até à entrega (`2027-01-03`):

```mermaid
flowchart TD
    S0["Fase 0: ISSUE-01 (Rafael*) + ISSUE-02 PO/ASR (Gonçalo*)"]

    subgraph F1 ["Fase 1 — Design ADD em Paralelo"]
        I03["ISSUE-03 Rafael\nADD PERF/API-LED\nStrangler/CQRS/Polyglot"]
        I04["ISSUE-04 Daniel\nADD AVAIL/COMPAT\nDB/Outbox/Events"]
        I05["ISSUE-05 Gonçalo\nADD ELAST\nRabbitMQ/Saga"]
    end

    subgraph F2 ["Fase 2 — Microserviços & Sagas em Paralelo"]
        I06["ISSUE-06 + 07 Rafael\nlms-books + Gateway + RF1"]
        I08["ISSUE-08 + 09 Daniel\nlms-readers/users + RF2"]
        I10["ISSUE-10 + 11 Gonçalo\nlms-lendings + RF3"]
    end

    I12["Fase 3: ISSUE-12 Todos (coord. Daniel)\nCDC / Pact + Broker"]

    subgraph F4 ["Fase 4 — CI/CD, IaC & Testes (arranca já, com os serviços fornecidos)"]
        I13["ISSUE-13 + 15 Rafael\nPipelines + Registry + Serviços A/B"]
        I14["ISSUE-14 + 16 Gonçalo\nIaC + Remoto + Health/Rollback"]
        I17["ISSUE-17 + 18 Daniel\nSmoke/Validação + Protocolo"]
    end

    subgraph F5 ["Fase 5 — Rollout & Release Individuais em Paralelo"]
        I19["ISSUE-19 + 23 Daniel\nBlue/Green + Zero-Downtime + Gradual"]
        I20["ISSUE-20 + 22 Rafael\nCanary + Auto-Revoke + Beta"]
        I21["ISSUE-21 + 24 Gonçalo\nRolling Update + Dark/Kill + A/B"]
    end

    subgraph F6 ["Fase 6 — Campanhas & Avaliação em Paralelo"]
        I25["ISSUE-25 + 28 Daniel\nCarga Staging + P1 vs P2 + Scaling"]
        I26["ISSUE-26 Gonçalo\nElasticidade"]
        I27["ISSUE-27 Rafael\nFalhas Controladas + Continuidade"]
    end

    F7["Fase 7: ISSUE-29 (ARQSOFT, coord. Rafael) + ISSUE-30 (ODSOFT, coord. Gonçalo)\nConsolidação, Rastreabilidade & Ensaio Defesa"]

    S0 --> I03 & I04 & I05
    S0 --> I13 & I14
    I03 --> I06
    I04 --> I08
    I05 --> I10
    I06 & I08 & I10 --> I12
    I12 -.->|gate de contratos| I13
    I13 & I14 --> I17
    I17 --> I19 & I20
    I14 --> I21
    I19 & I20 & I21 --> I25 & I26 & I27
    I25 --> I26
    I25 & I26 & I27 --> F7
```

### Checklist Rápido de Marcos Recomendados

| Marco | Fases / Issues | Objetivo Verificável |
|---|---|---|
| **M1 — Alinhamento & Design** | `ISSUE-01` a `ISSUE-05` | Repositório limpo, cenários acordados com PO, ADRs/ADD e diagramas C4/UML fechados. |
| **M2 — Microserviços & Sagas** | `ISSUE-06` a `ISSUE-12` | 4 microserviços + Gateway funcionais, 8 padrões aplicados, RF1–RF3 a passar, Pact Broker com contratos validados (e falha demonstrada). |
| **M3 — CI/CD & Ambientes** | `ISSUE-13` a `ISSUE-18` *(em paralelo com M1–M2)* | Pipelines independentes por serviço (Serviço A auto, Serviço B aprovação manual), Dev/Staging/Prod (≥2 réplicas), deploy remoto, smoke tests, health checks + rollback automático e protocolo escrito. |
| **M4 — Rollout & Release** | `ISSUE-19` a `ISSUE-24` | 3 estratégias de rollout (Blue/Green, Canary, Rolling Update), 3 estratégias de release (Beta, Gradual, A/B), zero-downtime, revogação automática e dark launch + kill switch demonstrados. |
| **M5 — Campanhas & Entrega** | `ISSUE-25` a `ISSUE-30` | Campanhas executadas e arquivadas (carga/P1 vs P2, scaling/elasticidade, falhas/continuidade), documentação ARQSOFT e ODSOFT consolidada e defesa ensaiada antes de `2027-01-03`. |
