# Plano Passo a Passo — Daniel Silva (`1231046`) | Projeto 2 (ARQSOFT & ODSOFT)

> **Autor / Destinatário:** Daniel Silva (`1231046` · `daniel41silva05`)  
> **Equipa:** Daniel Silva, Rafael Brandão (`1220879`), Gonçalo Neto (`1260529`)  
> **Prazo de entrega:** `2027-01-03` (ARQSOFT e ODSOFT — avaliações individuais e independentes)  
> **Data da análise:** `2026-12-20` *(14 dias até à entrega — **atenção: atravessa Natal e Ano Novo**)*  
> **Regra de trabalho nas 6 issues `[AMBOS]` partilhadas:** cada uma tem um **Lead** designado — **o Lead executa e os outros dois revisam**.  
> **Documentos base analisados:**
> - [planeamento.md](planeamento.md)
> - [ARQSOFT 2026-2027 Project 2 for Students.pdf](../enunciado/ARQSOFT%202026-2027%20Project%202%20for%20Students.pdf) e [ARQSOFT 2026-2027 Evaluation Criteria.xlsx](../enunciado/ARQSOFT%202026-2027%20Evaluation%20Criteria.xlsx)
> - [ODSOFT 2026-2027 Project 2 for Students.pdf](../enunciado/ODSOFT%202026-2027%20Project%202%20for%20Students.pdf) e [ODSOFT 2026-2027 Evaluation Criteria.xlsx](../enunciado/ODSOFT%202026-2027%20Evaluation%20Criteria.xlsx)
> - [C1 Objectives and responsibilities.pdf](../enunciado/C1%20Objectives%20and%20responsibilities.pdf) e [C2 Architecturally Significant Requirements.pdf](../enunciado/C2%20Architecturally%20Significant%20Requirements.pdf)

---

## 0. Ponto de Situação Atual do Repositório (`2026-12-20`)

- **Issues GitHub (`#30`–`#59`):** todas as 30 issues estão `open`, sem PRs nem branches adicionais além de `main`.
- **Serviços existentes em `Projeto_2/services/`:** apenas os 2 microserviços fornecidos (`lms-books` e `lms-authnusers`). Ainda não existem `lms-readers` nem `lms-lendings`.
- **Documentação / CI / Campanhas:** `Projeto_2/docs/ARQSOFT/`, `Projeto_2/docs/ODSOFT/`, `Projeto_2/ci/` e `Projeto_2/campaigns/` têm apenas os `README.md` iniciais.
- **Armadilhas reais detetadas no código/infra atuais:**
  - **Para sinalizar ao Rafael e verificar na revisão da `ISSUE-01` (`#30`, Lead: Rafael):**
    - `Projeto_2/infra/`: apenas as permissões `chmod +x` dos `mvnw` e scripts de rollout foram repostas (`d26fde2`). Ainda existem: `build.context: ..` nos compose; flags duplicadas **e `- mode: host` solto (YAML inválido)** em [traefik.yml](../../infra/traefik.yml); tags `:latest` e `openjdk:21-jdk-slim`; `postgres` com `replicas: 2` em [docker-compose-swarm.yml](../../infra/lms-books/docker-compose-swarm.yml) e volume `/var/lib/postgresql` em [lms-books/docker-compose-rabbitmq+postgres.yml](../../infra/lms-books/docker-compose-rabbitmq+postgres.yml) (ao fixar `postgres:16-alpine`/`17-alpine`, deve ser `/var/lib/postgresql/data`; em Postgres 18+ o caminho padrão mudou para `/var/lib/postgresql`).
    - **Dockerfiles fornecidos:** [lms-books/Dockerfile](../../services/lms-books/Dockerfile) copia `LMSBooks-0.0.1-SNAPSHOT.jar`, mas [lms-books/pom.xml](../../services/lms-books/pom.xml) tem versão `2.0.2` (o `docker build` falha); `DockerfileWithPackaging` em ambos os serviços usa `COPY ../pom.xml .` (sintaxe Docker inválida).
    - **`lms-authnusers` config:** [lms-authnusers/application-instance2.properties](../../services/lms-authnusers/src/main/resources/application-instance2.properties) ainda aponta para H2 local em vez de Postgres.
  - **Para o Daniel resolver diretamente nas suas issues (`ISSUE-08`, `12`, `19`):**
    - **`lms-authnusers` (`ISSUE-08`):** [lms-authnusers/pom.xml](../../services/lms-authnusers/pom.xml) **não tem** `spring-boot-starter-amqp` (RabbitMQ), `spring-boot-starter-actuator`, `micrometer-registry-prometheus`, dependências Pact nem plugins QA; `User.java` usa `@GeneratedValue Long id` e apenas `boolean enabled`.
    - **Pact em `lms-books` (`ISSUE-12`):** em [BooksCDCDefinitionTest.java](../../services/lms-books/src/test/java/CDC/consumer/BooksCDCDefinitionTest.java) o corpo dos `@Test` está comentado propositadamente porque as asserções foram separadas para [BooksCDCConsumerIT.java](../../services/lms-books/src/test/java/CDC/consumer/BooksCDCConsumerIT.java). Os **problemas reais** são: `BooksCDCConsumerIT.java` só valida `book_created` (falta `book_updated`), o profile `pact-consumer-tests` em [lms-books/pom.xml](../../services/lms-books/pom.xml) tem o `curl` comentado **e chama `<executable>bash</executable>`** (cuidado em Windows), e os testes existentes são **auto-contratos** (`lms-books ↔ lms-books`), já que `lms-books` e `lms-authnusers` não trocam eventos RabbitMQ (JWT validado *stateless* via chave pública RSA).
    - **Scripts de rollout (`ISSUE-19`):** em `Projeto_2/infra/rollout/`, [runBlueDarkDeployment.sh](../../infra/rollout/runBlueDarkDeployment.sh) / `runGreenDarkDeployment.sh` lançam 1 Postgres separado por réplica com `lmsbooks:2.0.2` hardcoded; [activateService.sh](../../infra/rollout/activateService.sh) só expõe `PathPrefix('/actuator')` (não `/api`); [100requests.sh](../../infra/rollout/100requests.sh) tem erro no header (`Authorization Bearer` sem `:`).

---

## 1. Mapa Resumo das Issues do Daniel (Execução vs. Revisão)

### Divisão das 6 Issues `[AMBOS]` com Lead *(o Lead faz, os outros revisam)*

| Lead (Executa) | Issues `[AMBOS]` | Papel do Daniel |
|---|---|---|
| **Daniel** | **`ISSUE-18` (`#47`)** (Protocolo & Métricas) · **`ISSUE-25` (`#54`)** (Carga Staging + P1 vs. P2) | **Executa** (Rafael e Gonçalo revisam) |
| **Rafael** | **`ISSUE-01` (`#30`)** (Infra Base & Baseline P1) · **`ISSUE-27` (`#56`)** (Campanha Disponibilidade) | **Apenas revisa** |
| **Gonçalo** | **`ISSUE-02` (`#31`)** (Elicitação PO & Cenários) · **`ISSUE-26` (`#55`)** (Campanha Elasticidade) | **Apenas revisa** |

*(As **3 issues coletivas** — `ISSUE-12` CDC/Pact, `ISSUE-29` Docs ARQSOFT e `ISSUE-30` Docs ODSOFT — mantêm execução distribuída, porque cada elemento implementa os contratos dos seus microserviços e fecha as suas secções de documentação.)*

---

### 1.1 Issues onde o Daniel EXECUTA (9 Principais + 3 Coletivas = 12 Issues)

**Legenda de prontidão:**
- 🟢 **Podes concluir a 100% JÁ** (zero bloqueios externos)
- 🟡 **Podes adiantar grande parte JÁ**, mas **precisas de algo para fechar 100%**
- 🔴 **Bloqueada para fechar 100%** (espera por entregas concretas tuas ou de colegas)

> **Nota sobre pesos de ARQSOFT (`2.3` e `2.4`):** cada subcritério de Implementação (`2.1`–`2.4`) corresponde a 1/4 dos 50% de Implementação (`12,5%` nominal), mas pela fórmula da Grelha P2 (`MIN(SUMPRODUCT(0.3, ...), 100) * 0.6`) pode contribuir até **`18%` da nota (3,6 valores em 20)** como margem antes do teto — ou seja, `ISSUE-12` e `ISSUE-25` têm ainda mais impacto real em ARQSOFT.

| Ordem | Issue (GitHub) | Cadeira | Papel do Daniel | Critérios / Peso | Dependências | Estado Atual (100% agora?) |
|---:|---|---|---|---|---|---|
| 1 | **`ISSUE-04` (`#33`)** | `[ARQSOFT]` | **Responsável** | `ARQ 1.1, 1.2, 1.3` (`ASR-AVAIL`, `ASR-COMPAT`) | `ISSUE-02` (Gonçalo) *(+ alinhar eventos c/ `03`, `05`)* | 🟡 **~75–80% já** — ADRs, 3 padrões e C4 já; fecha 100% após rever `ISSUE-02` (Gonçalo) e alinhar nomes de eventos com `05` |
| 2 | **`ISSUE-18` (`#47`)** | `[AMBOS]` | **Lead** *(colegas revisam)* | `C1` Protocolo, `OD 3.4, 3.5, 4.1`, `ARQ 2.4` | `ISSUE-02` (Gonçalo), `ISSUE-14` (Gonçalo) | 🟡 **~70–75% já** — redigir estrutura do protocolo já; fechar limiares após `ISSUE-02`; scripts de métricas fecham após `ISSUE-14` |
| 3 | **`ISSUE-08` (`#37`)** | `[ARQSOFT]` | **Responsável** | `ARQ 2.1, 2.2` (`lms-readers` + `lms-authnusers`) | `ISSUE-01` (Rafael), `04` (tu), `05` (Gonçalo) *(+ `10` p/ notif. P1)* | 🟡 **~55–60% já** — criar `lms-readers` + Notificações P1 + Outbox já (zero conflito); mexer em `lms-authnusers` após merge da `01`; 100% após `05` e `10` |
| 4 | **`ISSUE-25` (`#54`)** | `[AMBOS]` | **Lead** *(colegas revisam)* | `OD 3.4` (9%) + `ARQ 2.4` (12,5%–18%) | **Bloco 1 (P1):** `01` (Rafael), `18` · **Bloco 2 (OD):** `14`, `18` · **Bloco 3 (ARQ):** `+ 06, 08, 10` | 🔴 **Bloco 1 na Onda 2** — preparar scripts k6/JMeter já; baseline P1 corre logo após `01` (Rafael) + protocolo `18`; Staging após `14`; P2 após `06`+`08`+`10` |
| 5 | **`ISSUE-12` (`#41`)** | `[AMBOS]` | **Coordenador** *(Coletiva)* | `ARQ 2.3` (12,5%–18%) + `OD 1.4` (**60% de C1!**) | **Fase A:** `01` (Rafael), `13` (Rafael) · **Fase B:** `06`, `08`, `10` | 🔴 **Fase A na Onda 2** — subir Pact Broker + reparar fluxo `lms-books` + 1.º contrato entre serviços distintos + `can-i-deploy` assim que `01` fechar; Fase B após `06`, `08`, `10` |
| 6 | **`ISSUE-17` (`#46`)** | `[ODSOFT]` | **Responsável** | `OD 3.6` (**1,5%** = 5/150 de C3) + base de `3.1` e `4.2` | `ISSUE-01` (local), `ISSUE-13` (Rafael), `ISSUE-14` (Gonçalo) | 🔴 **Esperar** — escrever scripts locais na Onda 2 (após `01`); fecha após pipelines (`13`) + Dev/Staging (`14`) |
| 7 | **`ISSUE-09` (`#38`)** | `[ARQSOFT]` | **Responsável** *(Individual)* | `ARQ 2.1, 2.2` (**RF2 Saga**) | `ISSUE-05` (Gonçalo), `ISSUE-08` (tu), `ISSUE-10` (Gonçalo) | 🔴 **Esperar** — adiantar UML + lado `readers`/`authnusers` (validável com stub RabbitMQ); 100% depende de `lms-lendings` (`ISSUE-10`) |
| 8 | **`ISSUE-19` (`#48`)** | `[ODSOFT]` | **Responsável** *(Individual)* | `OD 3.8` Blue/Green (9%) + apoio `OD 4.1` | `ISSUE-14` (Gonçalo), `ISSUE-17` (tu), `ISSUE-18` (tu) *(+ confirmar local vs. remoto `16`)* | 🔴 **Esperar** — corrigir scripts de `infra/rollout/` na Onda 2/3; 100% sobre stack oficial da `ISSUE-14` + `17` |
| 9 | **`ISSUE-23` (`#52`)** | `[ODSOFT]` | **Responsável** *(Individual)* | `OD 4.4` Release Gradual (**13,5%**) + **`OD 4.1` (9%)** | `ISSUE-02` (feature alvo), `ISSUE-14` (Gonçalo), `ISSUE-18` (tu) + **feature flag partilhada** *(desacoplada da `19`!)* | 🔴 **Esperar** — preparar mecanismo de feature flags com estado partilhado entre réplicas após `01`+`02`; corre em paralelo com `19` após `14` |
| 10 | **`ISSUE-28` (`#57`)** | `[ODSOFT]` | **Responsável** | `OD 3.5` Scaling (6%) | `ISSUE-14` (Gonçalo), `ISSUE-25` (tu) | 🔴 **Esperar** — limiares têm de sair dos números reais da `ISSUE-25` *(bloqueia `ISSUE-26` do Gonçalo!)* |
| 11 | **`ISSUE-29` (`#58`)** | `[ARQSOFT]` | Co-resp. *(Coletiva; coord. Rafael)* | `ARQ 1.1–2.4` + `C1` | `ISSUE-03` a `12`, `25` a `27` | 🔴 **Esperar** — fechar as tuas secções + revisão cruzada + ensaio defesa ARQSOFT |
| 12 | **`ISSUE-30` (`#59`)** | `[ODSOFT]` | Co-resp. *(Coletiva; coord. Gonçalo)* | `OD 1.1–4.4` + `C1` | `ISSUE-12` a `28` | 🔴 **Esperar** — fechar as tuas secções + índice grelha + ensaio defesa ODSOFT |

---

### 1.2 As 4 Issues `[AMBOS]` de Colegas (Apenas Revisão do Daniel)

Nestas 4 issues **não implementas** — o Lead faz e tu revisas o PR/entregável garantindo que não fica nada por fechar que bloqueie o teu trabalho ou a defesa:

| Issue (GitHub) | Lead (Faz) | Quando revisas | O que tens de verificar na revisão |
|---|---|---|---|
| **`ISSUE-01` (`#30`)** | **Rafael** | **Onda 1 (Dias 1–2)** | Verificar correção de todos os bugs da Secção 0 (`build.context`, `lms-books/Dockerfile`, `DockerfileWithPackaging`, `traefik.yml` `- mode: host`, `:latest`/`openjdk`, `postgres` `replicas: 2`/volume, `application-instance2.properties`) + testar arranque local de `lms-books`, `lms-authnusers`, `PactDockerCompose.yml` e baseline `Projeto_1/`. |
| **`ISSUE-02` (`#31`)** | **Gonçalo** | **Onda 1 (Dias 1–2)** | Verificar cenários mensuráveis de **`ASR-AVAIL`** e **`ASR-COMPAT`**, pressupostos (`Y`, SLAs, duração/escopo de falhas), clarificação das 2 ambiguidades (*Student B = Daniel RF2*; *Serviço A vs. B*), **serviço/feature-alvo para Release Gradual (`ISSUE-23`)**, decisão **Swarm local vs. remoto (`ISSUE-16`)** e sincronização de `4.1` nas issues `#48`/`#52`. |
| **`ISSUE-26` (`#55`)** | **Gonçalo** | **Onda 5–6 (Dias 11–13)** | Verificar aderência ao teu protocolo (`ISSUE-18`), uso correto dos teus scripts de scaling (`ISSUE-28`), série temporal completa (`base → >Y → base`) comprovando scale-up, scale-down e libertação de recursos, e coerência das interpretações ARQSOFT e ODSOFT. |
| **`ISSUE-27` (`#56`)** | **Rafael** | **Onda 5–6 (Dias 11–13)** | Verificar aderência ao teu protocolo (`ISSUE-18`), cobertura dos 4 cenários de falha/continuidade (incluindo comportamento de Outbox/degradação em `lms-readers` e `lms-authnusers`), logs/tempos de recuperação e interpretações ARQSOFT e ODSOFT. |

### 1.3 Pontos de Coordenação Pontual em Código (Issues Individuais dos Colegas)

Mesmo sem ser Lead, há **4 integrações diretas em código** onde os colegas precisam de encaixe nos teus serviços:
- [ ] **`ISSUE-07` (`#36`, Rafael — RF1):** implementar handler consumidor + compensação em `lms-readers` para atualizar interesses de género dos leitores.
- [ ] **`ISSUE-10` (`#39`, Gonçalo — `lms-lendings`):** alinhar contratos dos **3 eventos de notificação do P1** (`LendingCreated`, `LendingReturned`, `LendingOverdue`) que passam de Spring in-process para RabbitMQ, e o **bloqueio `PENDING_CLOSURE`** de leitor durante a Saga RF2.
- [ ] **`ISSUE-11` (`#40`, Gonçalo — RF3):** implementar handler consumidor + compensação em `lms-readers` para bloquear leitor quando um livro é reportado perdido.
- [ ] **`ISSUE-13` (`#42`, Rafael — Pipelines Jenkins):** alinhar quem adiciona os plugins QA/Actuator/Pact ao `pom.xml` de `lms-authnusers` (evitar conflitos de merge) e entregar a Fase A da `ISSUE-12` (`publish`/`verify`/`can-i-deploy`) para desbloquear `ISSUE-13` e `ISSUE-15`.

---

## 2. Plano Passo a Passo (por Ondas de Execução)

> **Gestão do risco de calendário (20 dez → 3 jan inclui Natal e Ano Novo):** como `ISSUE-01` (Rafael) e `ISSUE-02` (Gonçalo) são executadas pelos respetivos Leads, na **Onda 1** não ficas à espera — arrancas já o trabalho autónomo de `ISSUE-04`, `ISSUE-18` e o novo serviço `lms-readers` (`ISSUE-08`) sem gerar conflitos de merge, e fechas a revisão de `01` e `02` assim que abrirem PR. Convém combinar entregas alvo: **`ISSUE-01` e `ISSUE-02` até ao Dia 2**, e **entrega mínima da `ISSUE-14` (Gonçalo)** até ao **Dia 4–5**.

### Onda 1 — O que podes fazer **HOJE / JÁ** (sem esperar pelos Leads) + Revisões `01` e `02` (Dias 1–2)

> **Primeira ação de 5 minutos antes de começar:** enviar ao Rafael a lista dos bugs de infra/Dockerfiles (Secção 0) para a `ISSUE-01`, e enviar ao Gonçalo os pontos críticos para incluir na `ISSUE-02` (serviço/feature-alvo para `ISSUE-23`, decisão local vs. remoto `ISSUE-16`, e valores de `ASR-AVAIL`/`ASR-COMPAT`).

#### Passo 1: Avançar `ISSUE-04` (`#33`) — ADD Iteração 2 `[ARQSOFT]` — 🟡 ~75–80% já / 100% após revisão de `02` + alinhamento `05`
- **Alvo:** Nível 5 (18–20) em `ARQSOFT 1.1, 1.2, 1.3`.
- [ ] Analisar propagação de falhas no monólito P1 vs. microserviços e justificar o âmbito de `lms-readers` + `lms-authnusers` (preservando Notificações P1).
- [ ] Redigir **technical memos / ADRs** para `ASR-AVAIL` e `ASR-COMPAT` com **alternativas reais, prós/contras, trade-offs e decisão fundamentada** (ex.: 2PC vs. Transactional Outbox; CDC Pact vs. E2E; versionamento de API/eventos e política de *non-breaking changes*).
- [ ] Em `ASR-COMPAT`, justificar explicitamente a **compatibilidade das APIs REST externas com os clientes do P1** (contratos existentes preservados e demonstração de que o `202 Accepted` das Sagas RF1–RF3 se aplica a novos endpoints, sem quebrar clientes atuais).
- [ ] Documentar e justificar rigorosamente 3 dos 8 padrões obrigatórios:
  - [ ] **Database-per-Service**
  - [ ] **Transactional Outbox**
  - [ ] **Domain Events** (rascunho do catálogo de eventos com esquemas JSON, incluindo eventos de RF1–RF3 e eventos de notificação P1, semântica *at-least-once* e idempotência)
- [ ] Produzir diagramas **C4 Nível 3 (Componentes)** e **fluxos de dados/eventos** coerentes com o código.
- **O que falta para 100%:** encaixar os cenários/valores definitivos após a `ISSUE-02` (Gonçalo) e alinhar nomes finais de eventos com Gonçalo (`ISSUE-05`) e fronteiras com Rafael (`ISSUE-03`).

#### Passo 2: Redigir Protocolo de Medição na `ISSUE-18` (`#47`) `[AMBOS]` *(Lead: Daniel — colegas revisam)* — 🟡 ~70–75% já / 100% após `02` e `14`
- **Regra obrigatória de C1:** o protocolo tem de ficar **versionado, revisto e datado ANTES de executar qualquer campanha!**
- [ ] Redigir já em `Projeto_2/docs/ODSOFT/` a estrutura completa do **Protocolo de Medição Repetível**:
  - [ ] Perguntas de avaliação e variáveis independentes/dependentes.
  - [ ] Métricas: latência (`p50/p95/p99`), throughput (`req/s`), taxa de erro (`%`), disponibilidade (`%`), CPU/RAM, n.º réplicas, tempo de reação/recuperação.
  - [ ] Ferramentas (k6 ou JMeter + `docker stats`/Prometheus), datasets reprodutíveis, warm-up, duração, n.º de repetições, **comparação entre configurações de deployment** (ex.: Staging base 2 réplicas vs. pós-scaling `ISSUE-28`, conforme C2 `ASR-PERF`) e ameaças à validade.
- [ ] Redigir a secção resumida de desenho experimental limitado para `Projeto_2/docs/ARQSOFT/` (alinhada com C1).
- [ ] *(Logo após a `ISSUE-02` do Gonçalo)* Preencher limiares concretos (`Y`, SLA p95, duração das falhas), explicitar o **ambiente/hardware das medições (Swarm local vs. servidor Docker remoto da `ISSUE-16`)** e **submeter para revisão de Rafael e Gonçalo**.
- [ ] *(Após `ISSUE-14` do Gonçalo)* Criar e validar os scripts automatizados de recolha de métricas contra o stack real, exportando CSV/JSON brutos para `Projeto_2/campaigns/`.

#### Passo 3: Arrancar `lms-readers` na `ISSUE-08` (`#37`) `[ARQSOFT]` — 🟡 ~55–60% já (zero conflitos com `ISSUE-01`!)
- **Alvo:** Nível 5 em `ARQSOFT 2.1, 2.2`.
- **Nota de coordenação Git:** na Onda 1 trabalha apenas no **novo diretório `Projeto_2/services/lms-readers/`** (evita tocar em `lms-authnusers/` enquanto o Rafael fecha a `ISSUE-01`, para zero conflitos de merge).
- [ ] Criar projeto Maven autónomo `Projeto_2/services/lms-readers/` (Java 21, Spring Boot 3.2.5, `pom.xml`, `Dockerfile` multi-stage com `eclipse-temurin:21`, PostgreSQL dedicado — **Database-per-Service**).
- [ ] Portar/preservar os **mecanismos configuráveis de notificação do P1** (`NotificationConfig` via `library.properties` / variáveis de ambiente com `email`, `sms`, `webhook` individualmente ou em combinação, selecionáveis em setup time) e preparar o **`LendingNotificationListener` como consumidor RabbitMQ** dos eventos `LendingCreated`, `LendingReturned` e `LendingOverdue` (que substituem o `@TransactionalEventListener` in-process do P1).
  - [ ] **Atenção `Database-per-Service`:** no monólito P1, `LendingNotificationListener` lê `reader.getReader().getUsername()` (email) e `getName()` por relação JPA direta com `User`. Em microserviços, `lms-readers` tem de **armazenar/replicar localmente `email` e `name` em `ReaderDetails`** (preenchidos no registo do leitor e/ou sincronizados via eventos de `lms-authnusers`) para disparar notificações sem acoplar BDs nem fazer chamadas HTTP síncronas bloqueantes.
- [ ] Implementar capacidades de domínio em `lms-readers`:
  - [ ] Interesses por género (preparado para RF1 do Rafael).
  - [ ] Encerramento de filiação com estado `PENDING_CLOSURE` / `CLOSED` (RF2).
  - [ ] Estado de bloqueio para novos empréstimos (RF3 do Gonçalo).
- [ ] Implementar **Transactional Outbox** (tabela `outbox` na mesma transação local + relay com limite de tentativas, sem retry infinito), **consumidores idempotentes**, **IDs gerados no backend (UUID)** e **Spring Actuator** (`/actuator/health` liveness/readiness, `/actuator/info`, `/actuator/metrics`).
- [ ] Configurar no `pom.xml` de `lms-readers` análise estática, testes unitários (≥2 classes) e PITest em domínio (pronto para a `ISSUE-13` do Rafael).

#### Passo 4: Revisões Obrigatórias da Onda 1 (`ISSUE-01` e `ISSUE-02`) — 👀 Revisão do Daniel
- [ ] **Rever `ISSUE-01` (`#30`, Lead: Rafael):**
  - [ ] Confirmar correção de `build.context`, `lms-books/Dockerfile`, `DockerfileWithPackaging`, `traefik.yml` (incluindo `- mode: host`), imagens sem `:latest`/`openjdk:21-jdk-slim`, `postgres` (1 réplica + volume coerente) e `lms-authnusers/application-instance2.properties`.
  - [ ] Testar na tua máquina o comando único documentado de arranque + `./mvnw clean verify` de `lms-books`/`lms-authnusers` + `PactDockerCompose.yml` + baseline `Projeto_1/`.
- [ ] **Rever `ISSUE-02` (`#31`, Lead: Gonçalo):**
  - [ ] Validar os cenários de qualidade de `ASR-AVAIL` e `ASR-COMPAT` (Estímulo, Fonte, Ambiente, Artefacto, Resposta, Medida de Resposta) e os pressupostos numéricos (`Y`, SLA p95, taxa de erro, falhas controladas).
  - [ ] Confirmar documentação das 2 ambiguidades (*Student B = Daniel RF2*; *Serviço A vs. B*), definição do **serviço/feature-alvo para Release Gradual (`ISSUE-23`)**, definição **Swarm local vs. servidor remoto (`ISSUE-16`)** e atualização de `ODSOFT 4.1` nas issues `#48`/`#52`.
- **Pós-revisão imediata:** fechar os valores finais em `ISSUE-04` e no documento de protocolo da `ISSUE-18` (e enviar `ISSUE-18` para revisão de Rafael e Gonçalo).

---

### Onda 2 — Evolução `lms-authnusers` + Baseline P1 + Fase A de CDC & Smoke (Dias 3–6, após merge de `01` e `02`)

#### Passo 5: Completar `ISSUE-08` (`#37`) — Evolução de `lms-authnusers` `[ARQSOFT]` — 🟡 100% após `01`, `04`, `05`, `10`
- [ ] *(Logo após merge da `ISSUE-01` do Rafael)* Evoluir `Projeto_2/services/lms-authnusers/`:
  - [ ] Adicionar ao [lms-authnusers/pom.xml](../../services/lms-authnusers/pom.xml) as dependências em falta: `spring-boot-starter-amqp`, `spring-boot-starter-actuator`, `micrometer-registry-prometheus` e dependências **Pact** (coordenando plugins QA/Checkstyle/SpotBugs/PITest com o Rafael em `ISSUE-13` para evitar conflitos).
  - [ ] Implementar Outbox/eventos RabbitMQ e operação de desativação de conta preservando histórico (atenção: `User.java` usa `@GeneratedValue Long id` — correlacionar na Saga via `sagaId` UUID gerado no backend + `username`/identificador de negócio).
  - [ ] Expor Actuator (`/actuator/health` liveness/readiness, `/actuator/info`, `/actuator/metrics`).
- **O que falta para 100%:** convenção final RabbitMQ (`ISSUE-05`, Gonçalo) e contratos dos 3 eventos de notificação com `lms-lendings` (`ISSUE-10`, Gonçalo).

#### Passo 6: Executar Bloco 1 da `ISSUE-25` (`#54`) — Baseline Monólito P1 `[AMBOS]` *(Lead: Daniel — colegas revisam)*
- **Dependências:** `ISSUE-01` (Rafael) + Protocolo da `ISSUE-18` (fechado e revisto).
- [ ] Versionar os scripts de carga (normal e pico `>Y`) em `Projeto_2/campaigns/load/` com datasets reprodutíveis.
- [ ] Executar e arquivar (CSV/JSON brutos + resumos) a **baseline do monólito `Projeto_1/`** segundo o protocolo da `ISSUE-18`, retirando esta carga da Onda 5.

#### Passo 7: Executar Fase A da `ISSUE-12` (`#41`) — Pact Broker + Gate CI `[AMBOS]` *(Coordenador: Daniel)*
- **Peso crítico:** **60% do Critério 1 de ODSOFT (`1.4`)** + **12,5%–18% de ARQSOFT (`2.3`)**.
- **Dependências:** `ISSUE-01` (Rafael) — desbloqueia `ISSUE-13` e `ISSUE-15` do Rafael!
- [ ] Subir o Pact Broker ([PactDockerCompose.yml](../../infra/PactDockerCompose.yml)) e validar autenticação/publicação ligada ao Git SHA.
- [ ] Reparar e estender os testes Pact já existentes em `lms-books`:
  - [ ] Manter a separação definição vs. execução entre [BooksCDCDefinitionTest.java](../../services/lms-books/src/test/java/CDC/consumer/BooksCDCDefinitionTest.java) e [BooksCDCConsumerIT.java](../../services/lms-books/src/test/java/CDC/consumer/BooksCDCConsumerIT.java), **adicionando a validação de `book_updated`** em `BooksCDCConsumerIT.java` (atualmente só testa `book_created`).
  - [ ] Reativar o download de pacts no profile `pact-consumer-tests` de [lms-books/pom.xml](../../services/lms-books/pom.xml) (garantindo portabilidade Windows vs. Jenkins Linux, pois o `exec-maven-plugin` atual invoca `bash`).
  - [ ] Como os testes fornecidos em `lms-books` são **auto-contratos** (`lms-books ↔ lms-books`), definir explicitamente **pelo menos um contrato entre dois serviços distintos** já na Fase A (ex.: contrato HTTP entre `lms-books` e `lms-authnusers` para ODSOFT, ou primeiro contrato assíncrono real assim que `lms-readers` arranque), evitando depender apenas de um auto-contrato na demonstração de `ODSOFT 1.4`.
- [ ] Definir com o Rafael a convenção de `publish`, verificação do fornecedor e `can-i-deploy` para integrar já nos pipelines (`ISSUE-13`) e no bloqueio de promoção (`ISSUE-15`).
- [ ] Testar e guardar evidência inicial de um **cenário de incompatibilidade** (alteração *breaking*) a bloquear a progressão na CI.

#### Passo 8: Preparar `ISSUE-17` (`#46`) — Smoke Tests e Suite de Validação Pós-Deploy `[ODSOFT]` — 🔴 Esperar `13` e `14` para 100%
- **Nota C1:** ODSOFT corre já sobre **`lms-books` e `lms-authnusers`**, sem esperar por `lms-readers`/`lms-lendings`.
- [ ] *(Adiantar localmente após `ISSUE-01`)* Escrever **smoke tests** automatizados (verificar `/actuator/health`, autenticação JWT e operações essenciais de `lms-books` e `lms-authnusers`).
- [ ] *(Adiantar localmente)* Escrever **suite de validação pós-deploy/pós-exposição** (reutilizada pelo Rafael em `ISSUE-15` Serviço A e `ISSUE-20` auto-revoke, e por ti em `ISSUE-19` Blue/Green).
- [ ] *(Após `ISSUE-13` Rafael + `ISSUE-14` Gonçalo)* Integrar no pipeline Jenkins em **Dev e Staging**, gerar evidência de **sucesso e falha induzida a bloquear progressão**, e documentar âmbito, falsos positivos/negativos e tempos de execução (Nível 5 em `ODSOFT 3.6`).

---

### Onda 3 — Saga RF2 + Fecho de Contratos CDC (`ARQSOFT` + `ODSOFT`) (Dias 6–9)

#### Passo 9: Implementar `ISSUE-09` (`#38`) — RF2 (Student B*): Saga de Encerramento de Leitor `[ARQSOFT]` — 🔴 Esperar `05` e `10` (Gonçalo)
- **Exigência individual obrigatória** (`ARQSOFT 2.1, 2.2`).
- [ ] *(Adiantar antes de `ISSUE-10`)* Desenhar diagramas **UML (sequência e estados)** cobrindo:
  1. **Caminho feliz:** `lms-readers` gera `sagaId` (UUID), marca leitor `PENDING_CLOSURE`, responde `202 Accepted` e publica `ReaderClosureRequested` (Outbox) → `lms-lendings` verifica ausência de empréstimos ativos, marca projeção local do leitor como `PENDING_CLOSURE` (bloqueando novos empréstimos durante a Saga!) e publica `ReaderLoansVerified` → **`lms-readers` (fechar filiação) e `lms-authnusers` (desativar conta) executam em paralelo (fan-out/fan-in)** → confirmação final.
  2. **Rejeição:** `lms-lendings` deteta empréstimo ativo e publica `ReaderHasActiveLoans` → `lms-readers` reverte `PENDING_CLOSURE` para `ACTIVE`.
  3. **Falha parcial + compensação:** se `lms-authnusers` falhar após fecho em `lms-readers`, evento de cancelamento compensa `lms-readers` e liberta o bloqueio `PENDING_CLOSURE` em `lms-lendings`.
  4. **Timeout:** scheduler periódico no serviço que espera deteta sagas `PENDING` expiradas e dispara compensação (nunca no RabbitMQ).
- [ ] *(Adiantar antes de `ISSUE-10`)* Implementar lados de `lms-readers` e `lms-authnusers` cumprindo rigorosamente as **10 regras obrigatórias das Sagas**:
  1. [ ] **Coreografia** via RabbitMQ (sem orquestrador central);
  2. [ ] Resposta **`202 Accepted`** com `sagaId` (nunca `201`);
  3. [ ] Estado **`PENDING`** até confirmação de todos os participantes;
  4. [ ] **Passos em paralelo** (fan-out/fan-in) entre `lms-readers` e `lms-authnusers` após validação de `lms-lendings`;
  5. [ ] **Compensação semântica só de quem alterou estado**;
  6. [ ] **Timeout tratado pelo serviço que espera** (scheduler periódico — nunca no broker);
  7. [ ] **Outbox em todos os passos** (com limite de tentativas e escalonamento);
  8. [ ] **Consumidores idempotentes** (entrega *at-least-once*);
  9. [ ] **IDs gerados no backend (UUID)**, não pela BD (`sagaId` + IDs de domínio em `lms-readers`);
  10. [ ] **Sem compensação de compensações** (reenvio via Outbox até sucesso ou escalonamento).
- [ ] *(Após `ISSUE-05` e `ISSUE-10` do Gonçalo)* Integrar verificação + bloqueio temporário com `lms-lendings`, garantir preservação integral do histórico, e executar testes automatizados completos (**sucesso, rejeição, compensação e timeout**).

#### Passo 10: Fechar Fase B da `ISSUE-12` (`#41`) — Contratos CDC Completos `[AMBOS]` *(Coordenador: Daniel)* — 🔴 Esperar `06`, `08`, `10`
- [ ] Adicionar os teus contratos CDC de `lms-readers` e `lms-authnusers` e coordenar os de `lms-books` (Rafael) e `lms-lendings` (Gonçalo), cobrindo **todas as interações reais de eventos**:
  - [ ] `lms-books` ↔ `lms-readers` (RF1: consolidação de género; eventos de livro/género)
  - [ ] `lms-books` ↔ `lms-lendings` (RF3: exemplar perdido; replicação de livros)
  - [ ] `lms-readers` ↔ `lms-lendings` (RF2: verificação/bloqueio de empréstimos; RF3: bloqueio de leitor; **Notificações P1: `LendingCreated`, `LendingReturned`, `LendingOverdue`**)
  - [ ] `lms-readers` ↔ `lms-authnusers` (RF2: desativação de conta e compensação)
- [ ] Garantir evidência reproduzível (logs CI + Pact Broker) do **cenário de incompatibilidade a bloquear a CI** (obrigatório para Nível 5 em `ODSOFT 1.4` e `ARQSOFT 2.3`).
- [ ] Redigir análise crítica sobre abrangência, gestão de versões (`can-i-deploy`), evolução de esquemas e limitações dos CDC.

---

### Onda 4 — Estratégias Individuais de Rollout e Release (`ODSOFT`) (Dias 7–11)

> **Atenção ao peso:** `ISSUE-19` (`9%`) + `ISSUE-23` (`13,5%` + `9%` de `4.1`) valem **31,5% da nota global de ODSOFT** (escala 120%) e têm avaliação **estritamente individual**.  
> **Nota importante:** `ISSUE-19` (Deployment) e `ISSUE-23` (Release) são **independentes entre si** — assim que a `ISSUE-14` do Gonçalo estiver pronta, podem correr em paralelo!  
> **Pré-requisito de código (sem dono anterior no planeamento):** implementar/versionar o mecanismo leve de **feature flags / segmentação em runtime** (sem redeploy) no serviço-alvo de ODSOFT (`lms-books` ou `lms-authnusers`), alinhado com o Gonçalo (`ISSUE-21` Dark Launch / Kill Switch). **Atenção a multi-réplica (≥2 instâncias via Traefik):** o estado da flag **não pode ficar apenas em memória local de uma instância** (senão uma atualização via HTTP só afeta 1 réplica!); usar **estado partilhado** (ex.: tabela na BD do serviço, Redis, config dinâmica do Traefik ou broadcast via RabbitMQ fanout para todas as réplicas).

#### Passo 11: Executar `ISSUE-19` (`#48`) — Blue/Green Deployment `[ODSOFT]` — 🔴 Esperar `14` (Gonçalo) e `17` (tu)
- **Critérios:** `ODSOFT 3.8` (Individual — 9%) + evidência complementar para `ODSOFT 4.1`.
- [ ] *(Adiantar após `ISSUE-01`)* Adaptar e corrigir os scripts de `Projeto_2/infra/rollout/`:
  - [ ] Remover a criação de 1 container Postgres por réplica e a imagem hardcoded `lmsbooks:2.0.2` em [runBlueDarkDeployment.sh](../../infra/rollout/runBlueDarkDeployment.sh) / `runGreenDarkDeployment.sh` (alinhar com a BD/imagem versionada da `ISSUE-14`).
  - [ ] Corrigir [activateService.sh](../../infra/rollout/activateService.sh) para encaminhar as rotas reais (`/api/...` além de `/actuator`).
  - [ ] Corrigir o typo `-H "Authorization: Bearer $TOKEN"` em [100requests.sh](../../infra/rollout/100requests.sh).
- [ ] *(Após `ISSUE-14` e `ISSUE-17`)* Implantar cor inativa (dark) sobre o stack oficial e validar com a suite da `ISSUE-17` antes de trocar tráfego.
- [ ] Executar transição **Blue → Green sob tráfego contínuo medido** (seguindo `ISSUE-18`), recolhendo pedidos, taxa de erro (`0` erros observados) e disponibilidade antes, durante e depois.
- [ ] **Induzir falha controlada** na nova versão e demonstrar **switch-back imediato** para a cor estável.
- [ ] Documentar autoria individual (Daniel), logs reproduzíveis, comparação com Canary/Rolling Update e compromissos de capacidade/custo.

#### Passo 12: Executar `ISSUE-23` (`#52`) — Release Gradual + Evidência Principal de `ODSOFT 4.1` `[ODSOFT]` — 🔴 Esperar `14` (Gonçalo) e `18` (tu)
- **Critérios:** `ODSOFT 4.4` (Individual — **13,5%**) + **`ODSOFT 4.1` (9% — Exposição gradual sem interrupção observável)**.
- **Regra da rubrica:** *Release* controla exposição aos utilizadores **separada do deployment** (o código já está implantado; não confundir com Canary Deployment!), e `4.1` exige **etapas progressivas de tráfego ou audiência** com medição contínua durante a transição.
- [ ] Implementar a funcionalidade concreta definida na `ISSUE-02` atrás de **feature flag / segmentação determinística em runtime com estado partilhado entre réplicas (sem redeploy)** por anéis/percentagem de utilizadores ou tráfego (`0% → 10% → 25% → 50% → 100%`).
- [ ] Validar explicitamente **inclusão** e **exclusão** por segmento/anel em cada etapa.
- [ ] **Medir tráfego contínuo ao longo de todas as etapas de progressão** (pedidos, erros HTTP = `0`, latência e disponibilidade antes, durante e depois de cada transição, explicitando condições e limites de medição) — fechando **`ODSOFT 4.1` de forma blindada**.
- [ ] Recolher métricas por etapa (latência, erros, adoção) e aplicar critérios objetivos de progressão ou recuo.
- [ ] Documentar autoria individual (Daniel), comparar alternativas (Beta, A/B), analisar riscos de exposição progressiva e limites/enviesamentos das métricas.

---

### Onda 5 — Campanhas de Carga (`ISSUE-25` Blocos 2 e 3), Scaling (`ISSUE-28`) e Revisões (`ISSUE-26`, `27`) (Dias 10–12)

#### Passo 13: Fechar `ISSUE-25` (`#54`) — Campanha de Carga Staging + P1 vs. P2 `[AMBOS]` *(Lead: Daniel — colegas revisam)*
- **Critérios:** `ODSOFT 3.4` (9%) + `ARQSOFT 2.4` (12,5%–18%). *(Bloco 1 — Baseline P1 já concluído na Onda 2!)*
- [ ] **Bloco 2 — Staging ODSOFT (`3.4`)** *(após `ISSUE-14`)*: executar campanha repetível em **Staging (≥2 réplicas)** (alinhando com o Rafael só o comando/hook caso corra dentro do pipeline de Staging), arquivar resultados brutos (CSV/JSON) + gráficos, validar critérios de aceitação e preparar os números base para comparação entre configurações com `ISSUE-28` (`C2 ASR-PERF`).
- [ ] **Bloco 3 — Comparação P1 vs. P2 ARQSOFT (`2.4`)** *(após `ISSUE-06`, `08`, `10`)*: medir microserviços P2 (**1 instância vs. 2+ instâncias**) em condições comparáveis à baseline P1 do Bloco 1.
- [ ] Produzir **interpretação arquitetural** (`ARQSOFT`: gargalos, trade-offs, impacto de CQRS/mensageria) e **interpretação operacional** (`ODSOFT`: variabilidade, repetibilidade, comparação entre configurações, limites) e **submeter para revisão de Rafael e Gonçalo**. *(Nota C1: regressão ou ganho <25% é totalmente admissível para Nível 5 se rigorosamente medido e explicado.)*

#### Passo 14: Executar `ISSUE-28` (`#57`) — Scripts de Escalabilidade `[ODSOFT]` + Revisões de `ISSUE-26` e `ISSUE-27`
- **Critérios:** `ODSOFT 3.5` (6%). *(Desbloqueia `ISSUE-26` do Gonçalo!)*
- [ ] Definir regras/limiares objetivos de scale-up e scale-down diretamente ligados aos números medidos em `ISSUE-25`.
- [ ] Criar scripts versionados em `Projeto_2/infra/scaling/` que ajustam réplicas no Docker Swarm (subida e descida), registam contagem antes/depois e validam estado saudável.
- [ ] **Executar nova medição de carga após o scaling** (ex.: 2 réplicas vs. 4 réplicas) para comprovar quantitativamente o efeito (exigência explícita da rubrica `3.5` e comparação de configurações de `C2 ASR-PERF`).
- [ ] Analisar limites, efeitos adversos (ex.: saturação da BD/broker), custos e melhorias.
- [ ] **Revisões finais de campanhas dos colegas (👀 Revisão do Daniel):**
  - [ ] **Rever `ISSUE-26` (`#55`, Lead: Gonçalo — Elasticidade):** validar aderência ao protocolo `18`, utilização dos scripts `28`, série temporal completa (scale-up, scale-down e libertação de recursos) e interpretações.
  - [ ] **Rever `ISSUE-27` (`#56`, Lead: Rafael — Disponibilidade/Falhas):** validar aderência ao protocolo `18`, cenários de falha parcial/Outbox/rollback (incluindo `lms-readers`/`authnusers`) e interpretações.

---

### Onda 6 — Consolidação Documental e Defesa Oral (Dias 13–14, antes de `2027-01-03`)

#### Passo 15: Fechar `ISSUE-29` (`#58`, ARQSOFT) e `ISSUE-30` (`#59`, ODSOFT) — 🔴 Fase final coletiva
- [ ] **`ISSUE-29` (`Projeto_2/docs/ARQSOFT/`, coord. Rafael):**
  - [ ] Fechar e assinar as tuas secções (`ISSUE-04`, `08`, `09`, `12`, `25`).
  - [ ] Validar rastreabilidade fim-a-fim (**ASR → PO → ADD/Alternativas → C4/UML → Código/8 Padrões → CDC → Resultados → Revisão Crítica ADD**).
  - [ ] Declarar explicitamente **versões, commits e autoria** de artefactos reutilizados de ODSOFT (regra C1).
- [ ] **`ISSUE-30` (`Projeto_2/docs/ODSOFT/`, coord. Gonçalo):**
  - [ ] Entregar a tua parte da tabela-índice dos 19 subcritérios (`1.1`–`4.4`) com links diretos para commits, tags/digests, logs de Jenkins e dados brutos em `Projeto_2/campaigns/`.
  - [ ] Destacar explicitamente a autoria individual em **`3.8` (Blue/Green)**, **`4.4` (Release Gradual)** e a cobertura progressiva de **`4.1`**.

#### Passo 16: Ensaio de Defesa Oral — Proteção contra a Regra do "Zero Obrigatório"
Em ambas as rubricas, **não demonstrar competência individual nos aspetos essenciais de um subcritério resulta em `0` obrigatório nesse subcritério**, independentemente da qualidade do trabalho do colega. Antes da defesa, garantir domínio autónomo sobre tudo o que não implementaste (incluindo as 4 issues `[AMBOS]` que apenas reviste!):
- [ ] **ARQSOFT (colegas):** `ISSUE-01` (baseline/infra) e `ISSUE-02` (cenários/pressupostos PO); `Strangler Fig`, `CQRS` e `Polyglot Persistence` em `lms-books` + `RF1` (Rafael); `Messaging/RabbitMQ`, políticas P1 em `lms-lendings` + `RF3` (Gonçalo); resultados das campanhas de elasticidade (`ISSUE-26`, Gonçalo) e disponibilidade (`ISSUE-27`, Rafael).
- [ ] **ODSOFT (colegas):** pipelines Jenkins (`1.1`–`1.3`, `1.5`), Registry (`2.2`), promoção automática Serviço A (`3.1`), aprovação manual Serviço B (`3.2`) + `Canary`/`Auto-revoke` (`4.2`) do Rafael; IaC Dev/Staging/Prod (`2.1`), Docker Remoto (`3.3`), health checks + rollback automático (`3.7`) + `Dark Launch`/`Kill Switch` (`4.3`) do Gonçalo.

---

## 3. Grafo de Dependências Críticas do Daniel

```mermaid
flowchart LR
    I01["ISSUE-01 #30\nInfra Base + P1\n(Lead: Rafael · Daniel revisa)"]
    I02["ISSUE-02 #31\nPO + ASR + Feature Alvo\n(Lead: Gonçalo · Daniel revisa)"]

    I04["ISSUE-04 #33\nADD AVAIL/COMPAT\n(Daniel)"]
    I05["ISSUE-05 #34\nRabbitMQ + Saga\n(Gonçalo)"]
    I06["ISSUE-06 #35\nlms-books\n(Rafael)"]
    I08["ISSUE-08 #37\nlms-readers/users\n(Daniel)"]
    I09["ISSUE-09 #38\nRF2 Saga [Indiv.]\n(Daniel)"]
    I10["ISSUE-10 #39\nlms-lendings\n(Gonçalo)"]

    I12A["ISSUE-12 Fase A #41\nPact Broker + Gate CI\n(Coord: Daniel)"]
    I12B["ISSUE-12 Fase B #41\nCDC Todos Serviços\n(Coord: Daniel)"]

    I13["ISSUE-13 #42\nPipelines Jenkins\n(Rafael)"]
    I14["ISSUE-14 #43\nIaC Dev/Stg/Prod\n(Gonçalo)"]
    I17["ISSUE-17 #46\nSmoke + Validação\n(Daniel)"]
    I18["ISSUE-18 #47\nProtocolo + Métricas\n(Lead: Daniel · colegas revisam)"]
    I19["ISSUE-19 #48\nBlue/Green [Indiv.]\n(Daniel)"]
    I23["ISSUE-23 #52\nRelease Gradual + 4.1 [Indiv.]\n(Daniel)"]
    I25A["ISSUE-25 Bloco 1 #54\nBaseline P1\n(Lead: Daniel)"]
    I25B["ISSUE-25 Blocos 2-3 #54\nCarga Stg + P1 vs P2\n(Lead: Daniel · colegas revisam)"]
    I28["ISSUE-28 #57\nScripts Scaling\n(Daniel)"]
    I26["ISSUE-26 #55\nElasticidade\n(Lead: Gonçalo · Daniel revisa)"]
    I27["ISSUE-27 #56\nDisponibilidade\n(Lead: Rafael · Daniel revisa)"]
    I29["ISSUE-29 #58\nDocs ARQSOFT (coord. Rafael)"]
    I30["ISSUE-30 #59\nDocs ODSOFT (coord. Gonçalo)"]

    I02 --> I04 & I05 & I18 & I23
    I01 --> I08 & I10 & I12A & I13 & I14 & I25A
    I04 --> I08
    I05 -.->|topologia| I08
    I10 -.->|eventos notif. P1| I08
    I05 & I08 & I10 --> I09

    I12A <-->|can-i-deploy / CI| I13
    I12A & I06 & I08 & I10 --> I12B

    I13 & I14 --> I17
    I14 --> I18 & I19 & I23 & I25B & I28
    I17 --> I19
    I18 --> I19 & I23 & I25A & I25B & I26 & I27
    I25A --> I25B
    I06 & I08 & I10 -.->|P1 vs P2| I25B
    I25B --> I28
    I28 --> I26

    I04 & I08 & I09 & I12B & I25B & I26 & I27 --> I29
    I12B & I17 & I18 & I19 & I23 & I25B & I28 & I26 & I27 --> I30
```

---

## 4. Resumo Executivo: Ações Imediatas vs. Bloqueios a Cobrar

1. **Começar JÁ hoje (sem pisar o trabalho dos outros Leads):**
   - Passar ao **Rafael** a lista dos bugs de infra/Dockerfiles (Secção 0) para a **`ISSUE-01` (`#30`)** e ao **Gonçalo** os pontos-chave para a **`ISSUE-02` (`#31`)** (cenários `ASR-AVAIL`/`COMPAT`, feature-alvo da `ISSUE-23`, decisão local vs. remoto `ISSUE-16`), ficando pronto para **rever os dois PRs**.
   - Avançar já **`ISSUE-04` (`#33`)** (~75–80%: ADRs, compatibilidade REST P1, DB-per-Service / Outbox / Domain Events, diagramas C4).
   - Redigir já a estrutura do Protocolo de Medição da **`ISSUE-18` (`#47`, Lead: Daniel)** (~70–75%), para fechar e enviar a revisão logo que `ISSUE-02` saia.
   - Iniciar já o projeto novo **`lms-readers`** na **`ISSUE-08` (`#37`)** (~55–60%: Notificações P1, `ReaderDetails` com `email`/`name` replicados, Outbox, UUIDs, Actuator, testes), deixando alterações em `lms-authnusers/` para depois do merge da `ISSUE-01`.
2. **Bloqueios externos a acompanhar de perto (atenção ao Natal / Ano Novo):**
   - **Imediatos (Alvo: Dia 1–2):**
     - **Rafael — `ISSUE-01` (`#30`, Lead):** desbloqueia `lms-authnusers` (`ISSUE-08`), Pact Broker (`ISSUE-12` Fase A), smoke local (`ISSUE-17`) e Baseline P1 (`ISSUE-25` Bloco 1).
     - **Gonçalo — `ISSUE-02` (`#31`, Lead):** desbloqueia o fecho de `ISSUE-04`, o fecho do protocolo `ISSUE-18` (obrigatório antes de qualquer campanha!) e a definição da feature-alvo de `ISSUE-23`.
   - **Estruturais (Alvo: Dias 4–7):**
     - **Gonçalo — `ISSUE-14` (`#43`, IaC Dev/Staging/Prod + Traefik):** maior gargalo de ODSOFT — bloqueia `ISSUE-17`, `18` (scripts), `19`, `23`, `25` (Staging) e `28`. **Alvo recomendado:** entrega mínima funcional para `lms-books` e `lms-authnusers` até ao **Dia 4–5**.
     - **Rafael — `ISSUE-13` (`#42`, Pipelines Jenkins + Registry):** alinhar `lms-authnusers/pom.xml`, `ISSUE-12` Fase A (`can-i-deploy`) e integração da `ISSUE-17` (Smoke Tests).
     - **Gonçalo — `ISSUE-05` (`#34`) e `ISSUE-10` (`#39`, `lms-lendings`):** bloqueiam o fecho a 100% de `ISSUE-08` (eventos de notificação P1), da Saga individual **`ISSUE-09` (`#38`, RF2)**, da `ISSUE-12` Fase B e da comparação P1 vs. P2 da `ISSUE-25`.
3. **Plano B / Contingência para Calendário Real (~9–10 dias úteis entre 20 dez e 3 jan com Natal e Ano Novo):**
   - **Se `ISSUE-10` (`lms-lendings`) atrasar:** não ficar parado — implementar e testar a 100% `lms-readers` + `lms-authnusers` (`ISSUE-08`) e o fluxo completo da **Saga RF2 (`ISSUE-09`)** (sucesso, rejeição, compensação e timeout) usando um **stub/simulador de eventos RabbitMQ** (reaproveitável nos contratos Pact!), ligando o `lms-lendings` real assim que ficar pronto.
   - **Blindagem de ODSOFT (Regra C1):** todas as tuas entregas de maior peso em ODSOFT (`ISSUE-19` `9%`, `ISSUE-23` `13,5%` + `4.1` `9%`, `ISSUE-25` Staging `9%`, `ISSUE-28` `6%`, `ISSUE-12` Fase A `6%`, `ISSUE-17` `1,5%` → **`54%` dos `120%`**) funcionam **exclusivamente sobre `lms-books` e `lms-authnusers`**, sem esperar um único dia por `lms-readers` ou `lms-lendings`.
   - **Ambiente de execução (`ISSUE-14` vs. `ISSUE-16`):** confirmar logo na revisão da `ISSUE-02` com o Gonçalo se as campanhas/rollouts (`ISSUE-19`, `23`, `25`, `28`) correm no Docker Swarm local ou no servidor Docker remoto da `ISSUE-16`, e documentar explicitamente esse ambiente no protocolo (`ISSUE-18`).
