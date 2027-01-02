# Protocolo de Medição Repetível e Instrumentação de Observabilidade — Projeto 2 (ODSOFT)

> **Issue:** `ISSUE-18` ([#47](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/47)) · **Cadeira:** ODSOFT *(reutilizado parcialmente em ARQSOFT via [`experimental-evaluation-design.md`](../../ARQSOFT/evaluation/experimental-evaluation-design.md))*  
> **Autor / Lead:** Daniel Silva (`1231046`) · **Revisão obrigatória:** Rafael Brandão (`1220879`) e Gonçalo Neto (`1260529`)  
> **Critérios / Documentos base:** [`C1 Objectives and responsibilities.pdf`](../../enunciado/C1%20Objectives%20and%20responsibilities.pdf) (*Measurement Protocol*), [`C2 Architecturally Significant Requirements.pdf`](../../enunciado/C2%20Architecturally%20Significant%20Requirements.pdf) (`ASR-PERF`, `ASR-AVAIL`, `ASR-ELAST`), Grelha P2 ODSOFT (`3.4`, `3.5`, `3.7`, `4.1`, `4.4`) e NFRs `1`, `2`, `3`, `6`, `7`  
> **Versão do protocolo:** `v1.0-frozen` (`2026-12-30`); histórico na secção 1.3 e desvios das campanhas oficiais na secção 1.4  
> **Estado:** 🟢 **Congelado.** As campanhas oficiais usam esta versão. As execuções com `v0.x` são preliminares (secção 1.3). Alterações só com uma versão nova, segundo as regras da mesma secção.

---

## 1. Propósito, Regra de Congelamento (`C1`) e Mapa de Campanhas

Em conformidade com [`C1`](../../enunciado/C1%20Objectives%20and%20responsibilities.pdf), ODSOFT exige que um **protocolo de medição completo e repetível seja definido, justificado e versionado antes da execução das campanhas**. Este documento estabelece as regras comuns para que qualquer membro do grupo consiga reexecutar os ensaios de forma determinística e obter resultados comparáveis entre versões de código, configurações de *deployment* (ex.: 2 vs. 4 réplicas) e arquiteturas (monólito `Projeto_1` vs. microserviços `Projeto_2`).

### 1.1 Distinção obrigatória (`C2`)

Para evitar ambiguidades na avaliação, todos os parâmetros deste protocolo estão classificados numa de três categorias:

1. **Expectativas de negócio / PO (`[NEGÓCIO]`):** pressupostos do grupo fechados na `ISSUE-02` (`#31`), por não haver respostas do PO — ex.: pico `Y req/período`, SLA p95, janela aceitável de degradação.
2. **Condições experimentais (`[EXPERIMENTAL]`):** contexto de execução controlado — ex.: ambiente, especificações de hardware, duração, *warm-up*, n.º de repetições, gerador de carga e *dataset* fixo.
3. **Escolhas de implementação / operação (`[OPERACIONAL]`):** configuração do sistema sob teste — ex.: n.º de réplicas, limites de recursos, política de *health check*, intervalos de *polling* de métricas e estratégia de *rollout*/*release*.

### 1.2 Mapa de campanhas governadas por este protocolo

| ID | Campanha / Fluxo | Issue (Lead) | Critérios ODSOFT / ARQSOFT | Perguntas de Avaliação Principais |
|---|---|---|---|---|
| **C-LOAD-P1** | Baseline do Monólito (`Projeto_1`) | `ISSUE-25` Bloco 1 (Daniel) | `ARQSOFT 2.4` (`ASR-PERF`) | Qual o débito, latência (`p50/p95/p99`), taxa de erro e consumo de CPU/RAM do monólito sob carga normal e de pico (`>Y`)? |
| **C-LOAD-STG** | Carga em Staging (`≥2` réplicas) + Comparação P1 vs. P2 | `ISSUE-25` Blocos 2–3 (Daniel) | `ODSOFT 3.4` + `ARQSOFT 2.4` | O sistema em Staging cumpre os critérios de aceitação? Como variam latência, débito e erros entre 1 instância, 2+ instâncias e o monólito P1? |
| **C-CATALOG** *(complementar)* | Pesquisa num catálogo grande: MongoDB vs. PostgreSQL | `ISSUE-25` (Daniel) | `ARQSOFT 2.4` (`TM-02`) | Com milhares de livros, o MongoDB responde às pesquisas do catálogo mais depressa do que o PostgreSQL? (secção 4.4) |
| **C-SCALE** | Escalabilidade por Scripts (Antes vs. Depois) | `ISSUE-28` (Daniel) | `ODSOFT 3.5` (`ASR-PERF`) | Aumentar réplicas com base nos limiares medidos em `C-LOAD-STG` melhora efetivamente p95/throughput sob a mesma carga? Qual o custo/saturação de BD e broker? |
| **C-ELAST** | Elasticidade sob Procura Variável (`base → >Y → base`) | `ISSUE-26` (Gonçalo) | `ODSOFT NFR 2` + `ARQSOFT 2.4` (`ASR-ELAST`) | Quanto tempo demora o *scale-up* perante pico `>Y`, quanto tempo demora o *scale-down* após regresso à base e há libertação efetiva de CPU/RAM? |
| **C-AVAIL** | Disponibilidade, Updates, Falhas Parciais e Rollback | `ISSUE-27` (Rafael) | `ODSOFT NFR 6–7`, `3.7` + `ARQSOFT 2.4` (`ASR-AVAIL`) | Qual a taxa de erro, disponibilidade, tempo de deteção (`TTD`) e recuperação (`TTR`) durante updates, queda de 1/2 réplicas, falha de *health check* (rollback automático) e queda temporária do RabbitMQ/serviço dependente? |
| **C-ROLLOUT-REL** | Transição Zero-Downtime (Blue/Green e Release Gradual) | `ISSUE-19` & `ISSUE-23` (Daniel) | `ODSOFT 3.8`, `4.1`, `4.4` | Durante a comutação Blue→Green e durante as etapas progressivas da Release Gradual (`0% → 10% → 25% → 50% → 100%`), ocorrem erros HTTP ou quebras de disponibilidade sob tráfego contínuo? |
| **C-REL-TEAM** | Rollout/Release dos Colegas (Canary+Auto-Revoke, Rolling+Dark/Kill, Beta e A/B) | `ISSUE-20`, `22` (Rafael) · `ISSUE-21`, `24` (Gonçalo) | `ODSOFT 3.8`, `4.2`, `4.3`, `4.4` | Qual o tempo de deteção/revogação automática no Canary (`4.2`), a continuidade no Rolling Update (`3.8`), a inclusão/exclusão em Beta e as métricas comparativas sem enviesamento em A/B Testing (`4.4`)? |

### 1.3 Versões e execuções anteriores ao congelamento

| Versão | Data | O que mudou |
|---|---|---|
| `v0.9-pre-freeze` | `2026-12-26` | Primeira versão completa, usada nas campanhas Canary (`#49`), Beta (`#51`) e de disponibilidade (`#56`) |
| `v0.10-pre-freeze` | `2026-12-28` | Acrescenta a disponibilidade útil (`M4u`), porque a `M4` não vê os `404`/`405` do *gateway* sem réplicas, e as regras desta secção. As fórmulas das outras métricas não mudaram: recalcular os resultados já publicados dá os mesmos valores |
| `v0.11-pre-freeze` | `2026-12-29` | O mix das campanhas de carga passa a intercalar as operações (secção 4.2). O `load-mix.js` fazia os 8 *logins* de cada ciclo de 98 pedidos seguidos; como o *login* é pesado em CPU (bcrypt), formavam fila e media-se a rajada em vez da carga pedida. As proporções, as taxas, as fórmulas e os limiares não mudaram. Só afeta as execuções da `#54` de `2026-12-29`, feitas com a `v0.10`: não se comparam com as seguintes |
| `v1.0-frozen` | `2026-12-30` | **Congelamento.** Valores da `#31` como pressupostos do grupo; ambiente fixado no Staging local (secção 4.1); critérios `QA-PERF-01..03` e `QA-AVAIL-03`, que os cenários já tinham, passados para a secção 5; carga da `C-SCALE` definida para o caso de o pico não chegar a saturar; cenário complementar `C-CATALOG` (secção 4.4); descrição do mix e do gerador igual ao que os scripts fazem. O `load-mix.js` ganhou patamares para a `C-ELAST` (`6262f2e`), sem efeito nas campanhas de taxa constante. Nenhum limite numérico nem fórmula mudou |

O [`C1`](../../enunciado/C1%20Objectives%20and%20responsibilities.pdf) pede o protocolo **antes** das campanhas. Já há execuções feitas antes do congelamento, e o desvio fica assumido em vez de escondido:

1. **As execuções com versão `v0.x` são preliminares.** Servem para validar os scripts, encontrar defeitos e comparar antes e depois da correção no mesmo ambiente. O relatório indica sempre a versão (`protocol_version` em `run-meta.json`).
2. **Os resultados oficiais são os repetidos com a `v1.0-frozen`**, no ambiente da secção 4.1, com as repetições da secção 4.3 e o código submetido (`git.dirty = false` em `run-meta.json`; se não for possível, o relatório diz porquê). Se não houver tempo para repetir alguma campanha, o relatório cita a execução preliminar com essa ressalva.
3. **Os limiares não se ajustam aos resultados preliminares.** Vêm da `#31`. Se mudar um limiar ou uma fórmula, a razão fica escrita na tabela acima.
4. **Não se juntam versões diferentes** na mesma mediana nem na mesma comparação antes/depois. O mesmo vale para configurações diferentes do ambiente: o [`stack.yml`](../../../infra/environments/stack.yml) mudou em `2026-12-30` (*timeouts*, *health checks* e repetição de leituras no *gateway*, `b069ab4`), por isso os ensaios anteriores no Staging não se comparam com os seguintes.
5. **Ensaios exploratórios** (ex.: procurar a taxa que satura o sistema) são identificados como tal no relatório e não entram nas medianas.
6. **Depois do congelamento**, mudar métricas, fórmulas, limites, cargas, durações, repetições ou scripts de forma que altere o que se mede exige uma versão nova (`v1.1`), com a razão na tabela acima, e a repetição das execuções que se queiram comparar. Corrigir texto, ou calibrar a política de escala (`[OPERACIONAL]`), não exige.

### 1.4 Desvios das campanhas oficiais

Diferenças entre este protocolo e o que correu, encontradas ao conferir os dados arquivados em `2027-01-02`. As regras não mudaram e nenhuma campanha foi repetida por causa delas.

| Desvio | Campanhas | Consequência |
|---|---|---|
| **Versão do k6.** Correu a `1.8.1` instalada no *host*, e não a `0.54.0` | Release gradual (`#52`), as 6 execuções | As 6 usaram a mesma versão e comparam-se entre si. As latências não se comparam com as das outras campanhas. O `run-meta.json` da `C-CATALOG` também indica a `1.8.1`, mas esse ensaio não usa o k6 |
| **Versão do k6 por registar** (`k6_version` a `null`). Os scripts usam por omissão a imagem `grafana/k6:0.54.0` | Canary (`#49`) e Beta (`#51`), as 18 execuções; falha de um canal de notificação (`#56`), as 2 | A versão só se confirma pelos scripts, e não pelos dados |
| **Sem CPU e memória** (`container-metrics.csv`) | A/B (`#53`), *dark launch* (`#50`) e falha de um canal de notificação (`#56`) | Destas execuções não se tiram conclusões sobre recursos |
| **Sem `k6-timeseries.csv` nem `summary.md`** | A/B (`#53`) | Não há disponibilidade por segundo. A análise usa os ficheiros próprios do ensaio (`results.json`, `statistics.json`, `segments.csv`) |
| **Sem `events.csv`** | Falha de um canal de notificação (`#56`) | Os instantes estão em `phases.json` |
| **Alterações por submeter** (`dirty = true`) | `C-CATALOG` e a última repetição das escadas exploratórias (`#54`) | O relatório da `C-CATALOG` explica porquê. As escadas não entram nas medianas |
| **Erros por patamar mal contados.** O `summarize_stages.py` usava o `http_req_failed`, que o `run-load.sh` não guarda na série, e dava sempre 0 | As 6 escadas exploratórias (`#54`) | Corrigido, com os `stages-summary.md` gerados de novo a partir dos mesmos dados. Só mudou a contagem dos erros. As execuções oficiais não usam este resumo |
| ***Warm-up* mais leve do que o sugerido.** O comando documentado usa 15 req/s para uma carga de 140 (11 %), e não 20 a 30 % | `C-SCALE` (`#57`) | Ajuda a explicar a melhoria entre as repetições com 2 réplicas. O controlo final, com o sistema já quente, também saturou |
| **Saídas de consola por arquivar:** a do `verify.sh` final, os ensaios exploratórios de 45 s e os registos do serviço citados no ensaio preliminar | `C-SCALE` (`#57`) | O relatório assinala-as. Nenhum valor das tabelas depende delas |
| **A política de escala mudou depois da medição,** da `1.0` para a `1.1` | `C-SCALE` (`#57`) | É uma calibração, que a secção 1.3 permite. A decisão da `1.1` foi [recalculada sobre os mesmos dados](scaling-scripts.md#43-a-regra-da-cpu-do-host-falhou); não é uma validação independente |
| **O código submetido é posterior às medições.** O `c12d535` (`#37`, `2027-01-01`) desligou o `open-in-view` no `lms-authnusers`: o *login* deixou de ocupar uma ligação à BD durante o bcrypt | Todas | O efeito sob carga não foi medido. Conta sobretudo perto da saturação, nas campanhas com *logins*: carga, escala e elasticidade |
| **O *gateway* do Staging mudou entre campanhas:** `503` quando um serviço fica sem réplicas (`1cbfb60`) e repetição das leituras de leitores e empréstimos (`02a1eda`) | O primeiro é posterior à carga, à elasticidade e às da `#50` e da `#53`; o segundo é também posterior à disponibilidade | Cada campanha oficial usou um só *commit*, por isso as comparações dentro dela mantêm-se |

---

## 2. Variáveis Experimentais e Catálogo Formal de Métricas

### 2.1 Variáveis independentes (fatores controlados)

| Variável | Valores / Níveis previstos | Aplicável a |
|---|---|---|
| **Sistema / Arquitetura** | Monólito `Projeto_1` vs. Microserviços `Projeto_2` (2 serviços base em ODSOFT; 4 serviços em ARQSOFT) | `C-LOAD-*`, `C-AVAIL` |
| **Configuração de Deployment (Réplicas)** | `1` instância (referência ARQSOFT), `2` réplicas (mínimo Staging/Prod ODSOFT), `4` réplicas (pós-scaling) | `C-LOAD-STG`, `C-SCALE`, `C-ELAST` |
| **Perfil de Carga** | Constante baixa (tráfego contínuo de continuidade), Nominal (`≤ Y`), Pico (`> Y`), Variável em degraus (`base → >Y → base`) | Todas |
| **Evento Operacional Injetado** | Nenhum (estado estável), Update Blue/Green, Etapas de Release Gradual, `docker kill` de 1 réplica, Falha induzida de `/actuator/health`, Paragem controlada do RabbitMQ (`≤ 60 s`), Paragem/recriação do MongoDB do catálogo | `C-AVAIL`, `C-ROLLOUT-REL` |

### 2.2 Variáveis dependentes (métricas obrigatórias)

Todas as campanhas devem reportar um subconjunto definido e consistente das métricas abaixo:

| Código | Métrica | Unidade | Definição / Fórmula | Fonte Primária |
|---|---|---|---|---|
| **M1** | **Latência (`p50`, `p95`, `p99`, média, máx)** | `ms` | Percentis da duração total de pedido HTTP (`http_req_duration`) na janela de medição (excluindo *warm-up*). | k6 (`k6-summary.json`) |
| **M2** | **Débito (*Throughput*)** | `req/s` | Total de pedidos HTTP concluídos dividido pela duração efetiva da janela de medição. | k6 (`http_reqs.rate`) |
| **M3** | **Taxa de Erro HTTP** | `%` | `(pedidos com status ≥ 400 ou timeout/erro de rede) / total de pedidos × 100`, discriminando `4xx`, `5xx` e falhas de transporte (`status = 0`). | k6 (`http_req_failed` + contadores por classe) |
| **M4** | **Disponibilidade Observada** | `%` | `(1 − taxa_erro_5xx_ou_transporte) × 100` durante a janela de medição ativa; complementarmente, fração de intervalos de `1 s` com ≥1 resposta `2xx` e 0 erros `5xx` ou de transporte, calculada pelo `summarize-run.py`. | k6 (`k6-timeseries.csv`) + probes |
| **M4u** | **Disponibilidade Útil** | `%` | `(1 − (5xx + transporte + 4xx inesperados) / total) × 100`. O tráfego das campanhas só pede recursos que existem, com credenciais válidas: um `4xx` é uma resposta errada, exceto os códigos que o cenário declara como esperados. **Reporta-se sempre ao lado da `M4`**, e os critérios de aceitação de continuidade aplicam-se à menor das duas. | k6 (`http_status_unexpected_4xx`) |
| **M5** | **Consumo de CPU e Memória** | `% CPU`, `MiB` | Série temporal de CPU% e RSS/Working Set (`MemUsage`) por contentor aplicacional e de infraestrutura (Traefik, PostgreSQL, RabbitMQ). | `collect-metrics.sh` (`docker stats`) |
| **M6** | **Contagem de Réplicas (Desejadas vs. Ativas/Saudáveis)** | `unidades` | Número de réplicas configuradas vs. em estado `running`/`healthy` ao longo do tempo. | `collect-metrics.sh` (`docker service ls` / `docker ps`) |
| **M7** | **Tempo de Deteção (`TTD`) e Recuperação (`TTR`)** | `s` | `TTD = t_deteção − t_injeção_falha`; `TTR = t_serviço_saudável_e_erros_zero − t_injeção_falha`. | `events.csv` (`mark-event.sh`) + `container-metrics.csv` + `k6-timeseries.csv`. A origem de cada instante (marcado ou deduzido) fica no `summary.md` |
| **M8** | **Tempo de Reação de Scaling e Libertação de Recursos** | `s`, `%` / `MiB` | `T_scale_up = t_novas_réplicas_saudáveis − t_ultrapassagem_limiar`; `T_scale_down = t_réplicas_reduzidas − t_descida_carga`; variação de CPU/RAM antes, no pico e após *cool-down*. | `collect-metrics.sh` + logs do script de scaling (`ISSUE-28`) |
| **M9** | **Métricas Internas JVM / HTTP / Outbox *(opcional/complementar)*** | vários | `http_server_requests_seconds`, `jvm_memory_used_bytes`, eventos da Outbox: `outbox_backlog_pending`, `outbox_backlog_failed`, `outbox_backlog_oldest_pending_seconds`, `outbox_events_published_total`, `outbox_events_failed_total`. As réplicas partilham a BD e mostram o mesmo *backlog*: agregar com máximo, não com soma. | `collect-metrics.sh --prometheus` → `app-metrics.csv` |

---

## 3. Ferramentas, Arquitetura de Telemetria e Overhead

### 3.1 Seleção e justificação de ferramentas (`[OPERACIONAL]`)

| Função | Ferramenta Escolhida | Alternativa Ponderada | Justificação da Escolha |
|---|---|---|---|
| **Gerador de Carga e Tráfego Contínuo** | **k6** (scripts JavaScript versionados) | Apache JMeter (`.jmx`) | Scripts JS legíveis em Git (*code review* simples em PRs), baixo consumo de CPU/RAM no gerador, *thresholds* programáticos, exportação nativa de sumários JSON e séries temporais CSV, e execução trivial em CLI/Docker/Jenkins. *(Nota: a versão é a `0.54.0`, pela imagem oficial `grafana/k6:0.54.0`; `run-load.sh` e `run-blue-green.sh` só usam um `k6` nativo se for essa versão, e o `run-meta.json` regista a que correu. As exceções estão na secção 1.4.)* |
| **Telemetria de Contentores e Réplicas** | **Scripts shell leves (`collect-metrics.sh`, `collect-meta.sh`)** sobre Docker CLI (`docker stats`, `docker ps`/`docker service ls`) + `curl` para `/actuator/health` | Stack completa Prometheus + cAdvisor + Grafana + Alertmanager | **Alinhado com `ASR-ELAST` (hardware parcimonioso):** evita correr 3–4 contentores extra permanentes a competir por CPU/RAM no mesmo host durante as campanhas, produzindo diretamente CSVs brutos versionáveis em `Projeto_2/campaigns/`. |
| **Agregação e Relatórios** | **`summarize-run.py` (Python 3 stdlib)** | Folhas de cálculo manuais | Zero dependências externas (`json`, `csv`, `statistics`), elimina erros de transcrição manual e gera automaticamente tabelas Markdown e JSON comparáveis entre repetições. |

### 3.2 Estado atual da observabilidade nos serviços (diagnóstico do código)

A inspeção direta do repositório em `2026-12-22` (atualizada em `2026-12-25` após `ISSUE-08` e em `2026-12-29` com os 4 microserviços) identificou o estado atual da recolha de métricas:

| Serviço / Sistema | Actuator no `pom.xml` | Micrometer Prometheus | `/actuator/health` aberto em `SecurityConfig` | Nota operacional |
|---|---|---|---|---|
| **`lms-books`** (`Projeto_2/services/lms-books`) | ✅ Presente | ✅ Presente | ✅ `/actuator/health/**` e `/actuator/info` (`SecurityConfig.java:96`) | [`application.properties`](../../../services/lms-books/src/main/resources/application.properties) (linhas 55–60) já declara `management.endpoints.web.exposure.include=health,info,metrics,prometheus`, `management.endpoint.health.probes.enabled=true`, `management.info.env.enabled=true` e *liveness*/*readiness*; `/actuator/prometheus` continua protegido fora das rotas abertas em `SecurityConfig.java:96`. |
| **`lms-authnusers`** (`Projeto_2/services/lms-authnusers`) | ✅ Presente | ✅ Presente | ✅ `/actuator/health/**`, `/actuator/info` e `/actuator/prometheus` (`SecurityConfig.java:115`) | Adicionado na `ISSUE-08` (`#37`, Daniel), com *liveness*/*readiness* ativos em [`application.properties`](../../../services/lms-authnusers/src/main/resources/application.properties). O *health probe* usa `/actuator/health/readiness`; a telemetria de recursos continua a usar `docker stats`. |
| **`lms-readers`** (`Projeto_2/services/lms-readers`) | ✅ Presente | ✅ Presente | ✅ `/actuator/health/**`, `/actuator/info` e `/actuator/prometheus` | Criado na `ISSUE-08` (`#37`, Daniel), com *liveness*/*readiness* e métricas da Outbox. |
| **`lms-lendings`** (`Projeto_2/services/lms-lendings`) | ✅ Presente | ✅ Presente | ✅ `/actuator/health/**`, `/actuator/info` e `/actuator/prometheus` (`SecurityConfig.java:55`) | Criado na `ISSUE-10` (`#39`, Gonçalo), com probes *liveness*/*readiness* ativos em [`application.properties`](../../../services/lms-lendings/src/main/resources/application.properties). |
| **Monólito P1** (`Projeto_1`) | ✅ Presente | ❌ Ausente | ✅ `/actuator/health`, usado pelo `run-load.sh` antes de cada execução | Telemetria de recursos recolhida via `docker stats` (ou `ps`/processo local) e latência/débito via k6 para comparação justa com P2. |

> **Probe a usar:** `/actuator/health/readiness` em `lms-readers` e `lms-authnusers`. O `/actuator/health` geral passa a `503` quando o RabbitMQ cai, embora o serviço continue a responder (medido em `2026-12-26`), o que daria uma indisponibilidade falsa em `C-AVAIL`.

> **Regra de portabilidade dos coletores:** `collect-metrics.sh` funciona **sempre** ao nível de contentores/Swarm (`docker stats` + `docker ps`/`docker service ls`), sendo a recolha de `/actuator/health` e `/actuator/prometheus` **opcional e parametrizável** por URL. Assim, o mesmo coletor funciona hoje em `ISSUE-01` (Compose local), na Baseline P1 (`Projeto_1`) e nos stacks Swarm de `ISSUE-14` (`#43`, validado no Staging), e futuramente no servidor remoto de `ISSUE-16` (`#45`).

---

## 4. Ambiente, Datasets Reprodutíveis e Controlo de Execução

### 4.1 Ambiente e hardware sob teste (`[EXPERIMENTAL]`)

> **Ambiente (`#31`, `#45`):** as campanhas correm no *Staging* em Swarm local, numa só máquina, sempre a mesma para tudo o que se compara ([cenários de avaliação](evaluation-scenarios.md#3-condições-fixadas)). O servidor remoto da `#45` não é condição para as campanhas oficiais: se ficar disponível, repetem-se nele as campanhas completas, sem misturar resultados. As campanhas do Daniel (`C-LOAD-*`, `C-SCALE`, `C-ROLLOUT-REL`) correm todas na mesma máquina: Windows 11 com Docker Desktop, 8 CPU lógicos e 20 GB de RAM. As especificações do host ficam no `run-meta.json` de cada execução. Os nomes dos *stacks* e serviços estão definidos em [environments](../provisioning/environments.md).

| Parâmetro de Ambiente | Ambiente Local Atual (`ISSUE-01`, para *dry-run* e Baseline) | Ambiente Oficial de Campanhas (`Staging` / `Prod`) |
|---|---|---|
| **Orquestrador** | Docker Compose (`./infra/dev-up.sh`) | Docker Swarm, *stacks* `lms-staging` e `lms-production` ([environments](../provisioning/environments.md)) |
| **Host / Localização** | Máquina local do executante | Swarm local, numa só máquina por campanha |
| **Ponto de Entrada HTTP** | *Gateway*: `http://localhost:8000`. Portas diretas: `lms-books` `:8087` e `:8088`; `lms-authnusers` `:8084`; `lms-readers` `:8085`; `lms-lendings` `:8089` e `:8091`; `Projeto_1` `:8080` (`monolith-bench.yml`) | Traefik: `http://<host>:8300` (Staging) e `http://<host>:8400` (Production) |
| **Réplicas Base** | `lms-books`: 2 *command* e 2 *query*; `lms-lendings`: 2; `lms-authnusers` e `lms-readers`: 1 | `≥ 2` réplicas concorrentes por serviço em Staging e `≥ 2` separadas em Production (`ODSOFT §1.4.2`) |
| **Posição do Gerador k6** | Mesmo host (com limitação declarada na Secção 7) | Mesmo host, em contentor (`grafana/k6:0.54.0`; exceção na secção 1.4) e sem limite de CPU, para não ser o gerador a travar a carga. O `summary.md` avisa se ficaram pedidos por lançar; a contenção é uma limitação declarada (secção 7) |

### 4.2 Dataset e operações representativas (`[EXPERIMENTAL]`)

Tanto o monólito [`Projeto_1`](../../../../Projeto_1/src/main/java/pt/psoft/g1/psoftg1/bootstrapping/Bootstrapper.java) como [`lms-books`](../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/bootstrapping/Bootstrapper.java) inicializam com o perfil `bootstrap` exatamente o **mesmo conjunto base de 10 livros (ISBNs fixos)** e os mesmos utilizadores de teste (`maria@gmail.com` como `LIBRARIAN` e `manuel@gmail.com` como `READER` em `lms-authnusers` / `Projeto_1`), o que garante **equivalência justa de dados entre P1 e P2**.

**Mix de operações padrão para campanhas de carga (`C-LOAD-*`, `C-SCALE`, `C-ELAST`)**:

| Peso `[PRESSUPOSTO #31]` | Operação | Endpoint (comum a P1 e P2) | Perfil / Papel |
|---:|---|---|---|
| **50%** | Consulta de livro por ISBN | `GET /api/books/{isbn}` *(rotação determinística sobre os 10 ISBNs de bootstrap)* | `LIBRARIAN` (JWT obtido 1× no `setup()` do k6) |
| **25%** | Pesquisa paginada no catálogo | `POST /api/books/search` *(6 filtros fixos por género, título e autor; 10 resultados por página)* | `LIBRARIAN` |
| **15%** | Consulta de autores por nome | `GET /api/authors?name={prefixo}` *(9 prefixos fixos)* | `LIBRARIAN` |
| **8%** | Autenticação | `POST /api/public/login` (`lms-authnusers` / P1) | Público |
| **2%** | Escrita controlada | `PATCH /api/books/9789720000019`, com `If-Match` e um só VU: é um livro dedicado ao teste, criado no `setup()`, para não alterar o *dataset* base nem provocar conflitos `409` | `LIBRARIAN` |

- **Operações intercaladas:** cada operação distribui-se por todo o ciclo, sem blocos seguidos da mesma. No `load-mix.js`, o passo `MIX_STEP` deixa pelo menos 9 pedidos entre dois *logins* (verificado em `test_load_scripts.py`).
- **Regra de integridade de estado:** qualquer campanha que crie/altere registos deve usar prefixos de teste dedicados ou repor o estado inicial (base de dados limpa + perfil `bootstrap`) entre configurações comparadas, e o relatório diz qual das duas coisas foi feita.

### 4.3 Fases obrigatórias de cada ensaio e repetições

Para garantir estabilidade térmica/JIT da JVM (Spring Boot / HotSpot) e permitir quantificar a variabilidade entre repetições (`ODSOFT 3.4`):

1. **Pré-condição e higiene de segredos:** confirmar que todos os serviços alvo respondem saudáveis e gravar metadados (`collect-meta.sh`). **Regra de segurança (`ODSOFT 2.1`):** os coletores (`collect-meta.sh`, `collect-metrics.sh`) **nunca** gravam variáveis de ambiente, credenciais nem tokens JWT em `run-meta.json` ou `container-metrics.csv`.
2. **Fase de *Warm-up* (estritamente excluída de `k6-summary.json`):** mínimo **`30 s`** a carga moderada (ex.: 20–30% da carga alvo) para aquecer JIT, *connection pools* HikariCP e caches. **Regra técnica de exclusão no `k6`:** executar o *warm-up* como **pré-comando `k6 run` separado** (sem `--summary-export`), imediatamente antes do `k6 run` de medição — evitando que os pedidos de *warm-up* contaminem os percentis de `http_req_duration` em `k6-summary.json`.
3. **Configuração obrigatória do `k6` (`k6-helpers.js`):** todos os scripts `k6` devem importar [`campaigns/common/k6-helpers.js`](../../../campaigns/common/k6-helpers.js), ativando:
   - `summaryTrendStats: SUMMARY_TREND_STATS` (ou `--summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)"`), pois por omissão o `k6` **não exporta `p(99)`**;
   - `measurementOptions(cenários, thresholds)`, que marca os pedidos dos cenários com `phase:measure`. O `summarize-run.py` usa só esses pedidos: sem isto, o login do `setup()` entrava na contagem e na latência máxima;
   - `--out csv=<pasta>/k6-timeseries.csv` em `C-AVAIL`, `C-ELAST`, `C-ROLLOUT-REL` e `C-REL-TEAM`, para a disponibilidade por segundo, o `TTD` e o `TTR`;
   - `recordStatusClass(res)` para emitir os contadores discriminados `http_status_2xx`, `http_status_4xx`, `http_status_5xx` e `http_status_transport`, permitindo ao `summarize-run.py` calcular a disponibilidade (`M4`) sobre falhas de servidor/transporte (`5xx + status=0`). Emite também `http_status_unexpected_4xx`, para a `M4u`; se um `4xx` for a resposta certa, declara-se: `recordStatusClass(res, [404])`.
4. **Janela de Medição Estável:**
   - Campanhas de carga (`C-LOAD-P1`, `C-LOAD-STG`, `C-SCALE`): mínimo **`120 s`** por nível de carga (nominal e pico `>Y`).
   - Campanha de elasticidade (`C-ELAST`): **`60 s` base → `180 s` pico (`>Y`) → `180 s` regresso à base** (garantindo tempo suficiente para observar *scale-up*, estabilização, *scale-down* e libertação de memória/CPU).
   - Campanhas de continuidade/falha (`C-AVAIL`, `C-ROLLOUT-REL`, `C-REL-TEAM`): mínimo **`30 s` antes** do evento + **toda a duração da transição/falha** + **`30 s` após** estabilização.
5. **Fase de *Cool-down*:** mínimo **`30 s`** sem tráfego entre repetições consecutivas para drenar filas, conexões e GC.
6. **Número de repetições (`n`):**
   - `C-LOAD-P1`, `C-LOAD-STG`, `C-SCALE`: **`n = 3` execuções independentes** por configuração; reportar **mediana** (estatística robusta), **mínimo/máximo** e **desvio padrão ou IQR** entre repetições.
   - `C-ELAST`, `C-AVAIL`, `C-ROLLOUT-REL`, `C-REL-TEAM`: mínimo **`n = 2`** (idealmente `n = 3` quando o tempo permitir) para demonstrar reprodutibilidade, arquivando todas as séries temporais brutas.
   - **Eventos operacionais:** registar cada falha provocada com `mark-event.sh <pasta> fault_injected` imediatamente antes de a provocar e, quando o sistema os revelar, `fault_detected` e `recovered`. Se faltarem, os instantes são deduzidos da primeira falha observada e da primeira amostra boa depois da última falha.
   - **Antes/depois:** `summarize-run.py --baseline <r1 r2 r3> --candidate <r1 r2 r3>` calcula a variação entre medianas e assinala quando os intervalos dos dois grupos se sobrepõem. Os avisos sobre cenários, *commits* ou `n` diferentes têm de ser resolvidos ou justificados no relatório.
7. **Intervalo de amostragem de telemetria:** `2 s` por omissão (`1 s` nas campanhas curtas de continuidade `C-AVAIL` e `C-ROLLOUT-REL`). Os *probes* HTTP cumprem este intervalo; o `docker stats` demora cerca de 2 s por amostra, por isso CPU e RAM ficam com essa resolução mínima.

### 4.4 Cenário complementar `C-CATALOG`: pesquisa num catálogo grande (`[EXPERIMENTAL]`)

A [Iteração 1](../../ARQSOFT/system-to-be/ADD/add-iteracao-1-perf-apiled.md#37-o-que-as-medições-disseram-destas-decisões) deixou em aberto se o MongoDB (`TM-02`) compensa num catálogo grande, face ao PostgreSQL (alternativa A2.1). Com 10 livros não se vê. **Os 10 livros continuam a ser a referência de todas as outras campanhas**; este cenário corre à parte e não aprova nem reprova o Staging.

| Condição | Valor |
|---|---|
| O que se compara | A mesma pesquisa sobre os mesmos livros no `books_query` (MongoDB) e no `books_1` (PostgreSQL) do Staging. **Não se usa o P1:** tem H2 em memória, e a diferença não seria a do MongoDB para o PostgreSQL |
| *Dataset* | 5 000 livros gerados com semente fixa, com os géneros e autores do *bootstrap*, criados pela API do `lms-books`. Antes de medir, confirma-se que as duas bases têm o mesmo número de livros |
| Consultas | Os 6 filtros de pesquisa do `load-mix.js`: prefixo, ordenação por título, 10 resultados. O resultado das duas tem de ter os mesmos ISBNs, a menos da ordem entre títulos iguais |
| Índices | PostgreSQL medido com os que o serviço cria e, em separado, com índices de prefixo equivalentes aos do MongoDB: sem isso media-se a falta de um índice, e não a base de dados |
| Medição | Latência vista por um cliente na rede da base de dados, uma ligação, sem outra carga: 50 pedidos de aquecimento e 200 medidos por filtro; `n = 3`, alternando a ordem das bases |
| Regra de decisão | O MongoDB ganha se a mediana do `p95` for menor do que a do PostgreSQL com índices equivalentes e os intervalos (mínimo–máximo) das repetições não se sobrepuserem. Um empate conta como não ganhar |
| Ordem | Depois das campanhas de carga. No fim, o Staging é recriado, para voltar aos 10 livros |

Fica de fora o mapeamento objeto-relacional e a rede entre serviços: o resultado diz qual das bases responde melhor a estas pesquisas, e não quanto o sistema inteiro ganharia.

---

## 5. Critérios de Aceitação por Campanha

> **Valores (`#31`):** os limites marcados `[PRESSUPOSTO #31]` são pressupostos do grupo, sem resposta do PO, e valem para o congelamento (`v1.0-frozen`). Os cenários e as razões estão em [evaluation-scenarios.md](evaluation-scenarios.md) e [quality-scenarios.md](../../ARQSOFT/system-to-be/quality-scenarios.md).  
> **Nota `C1` (Fronteiras de Avaliação):** um resultado abaixo do objetivo (ex.: ganho de desempenho `< 25%` ou regressão medida entre P1 e P2) **não invalida a avaliação** se o protocolo for seguido rigorosamente e a causa for analisada com base nos dados recolhidos.

| Campanha | Cenário / ASR | Critérios de Aceitação (`[NEGÓCIO — PRESSUPOSTO #31]`) | Regra de Classificação |
|---|---|---|---|
| **C-LOAD-STG (Nominal)** | `ASR-PERF`, `ODSOFT 3.4` | Carga nominal `[PRESSUPOSTO #31: 20 req/s]`; `p95 ≤ 300 ms`; `p99 ≤ 600 ms`; taxa de erro HTTP `< 1%`. Propagação até às consultas: `p95 ≤ 1 s` (`QA-PERF-03`). | Gate de aprovação em Staging |
| **C-LOAD-STG (Pico `>Y`)** | `ASR-PERF`, `ODSOFT NFR 1` | Pico `>Y` `[PRESSUPOSTO #31: Y = 40 req/s, ensaio a 60 req/s]`; medir débito efetivo, p95/p99 e ponto de saturação; comparar P2 (≥2 réplicas) vs. P1 (baseline). Referências: débito `≥ 1,25×` **ou** `p95 ≤ 0,75×` o do P1, com erros `< 1%` (`QA-PERF-01`); `p95` das escritas `≤ 300 ms` (`QA-PERF-02`); propagação `p95 ≤ 5 s` (`QA-PERF-03`). | Comparativo (sem limiar rígido de nota; requer análise causal) |
| **C-CATALOG** | `TM-02` | Regra de decisão da secção 4.4. | Comparativo; não condiciona as outras campanhas |
| **C-SCALE** | `ODSOFT 3.5` | Regra de *scale-up* / *scale-down* explicitamente derivada dos números de `C-LOAD-STG`. Avalia-se primeiro a 60 req/s; se a política decidir não escalar, regista-se a decisão e mede-se com a menor taxa que ultrapassa um limiar, encontrada antes em ensaio exploratório. Depois do script de scaling, nova medição sob a mesma carga, com a variação de p95/throughput/CPU e a contagem de réplicas saudáveis. | Obrigatória nova medição pós-scaling. Se o resultado não melhorar, explica-se a causa |
| **C-ELAST** | `ASR-ELAST` (`QA-ELAST-01..03`), `ODSOFT NFR 2` | Sob perfil `base → >Y → base`, com um pico que ultrapasse um limiar da política (a 60 req/s, 2 réplicas chegam e o sistema não deve escalar): *scale-up* acionado e saudável em `[PRESSUPOSTO #31: ≤ 60 s]`; após descida de carga, *scale-down* concluído em `[PRESSUPOSTO #31: ≤ 120 s]` com redução observável de CPU/RAM alocada. | Série temporal completa obrigatória |
| **C-AVAIL** | `ASR-AVAIL` (`QA-AVAIL-01..04` de `#33`), `ODSOFT NFR 6–7` | Queda de 1/2 réplicas: erro HTTP `[PRESSUPOSTO #31: ≤ 1%]`, recuperação `≤ 30 s`. Falha induzida de *health check* em Prod: rollback automático confirmado para versão anterior dentro da política configurada (`ODSOFT 3.7`). Queda controlada do RabbitMQ (`≤ 60 s`): `0` eventos perdidos (Outbox) e reconciliação em `≤ 15 s`. Canal de notificação em baixo (`QA-AVAIL-03`): `0` pedidos de empréstimo falhados por essa causa e os outros canais entregam tudo; o atraso é reportado. Reinício/perda do MongoDB (`books_query`): leituras do catálogo com `503` + `Retry-After` durante a queda (nunca `500`), `0` erros nos restantes serviços, `0` dados perdidos na fonte de verdade e reconstrução em `[PRESSUPOSTO #31: ≤ 15 s]` após o pedido de *snapshot*, com o catálogo de referência (10 livros), que a verificação periódica das réplicas *query* faz sozinha (≤ 10 s depois de o MongoDB voltar, com ou sem os dados); `0` intervenções manuais. | Evidência de deteção + reação automática + logs |
| **C-ROLLOUT-REL** | `ODSOFT 3.8`, `4.1`, `4.4` | Sob tráfego contínuo `[PRESSUPOSTO #31: 10 req/s]` durante Blue→Green (`ISSUE-19`) e durante todas as etapas da Release Gradual `0%→10%→25%→50%→100%` (`ISSUE-23`): **`0` erros `5xx`/transporte observados** (`disponibilidade observada = 100%` nas condições testadas), inclusão/exclusão verificada e switch-back/recuo validado. | Obrigatório reportar condições e limites da medição |
| **C-REL-TEAM** | `ODSOFT 3.8`, `4.2`, `4.3`, `4.4` | Canary (`ISSUE-20`): revogação automática verificável com tempos de deteção/retirada registados. Rolling/Dark/Kill (`ISSUE-21`): rollback automático e desativação sem redeploy. Beta (`ISSUE-22`) e A/B (`ISSUE-24`): inclusão/exclusão determinística, métricas por segmento/variante e análise de enviesamentos. | Autoria individual e dados brutos arquivados |

---

## 6. Estrutura Canónica de Artefactos em `Projeto_2/campaigns/`

Todas as campanhas devem guardar scripts, configuração e resultados brutos na seguinte estrutura versionada:

```text
Projeto_2/campaigns/
├── README.md                         # Índice de campanhas e guia rápido de execução
├── common/                           # Scripts partilhados criados na ISSUE-18
│   ├── collect-meta.sh               # Recolhe run-meta.json (commit, imagens/digests, host, réplicas)
│   ├── collect-metrics.sh            # Recolhe container-metrics.csv (docker stats + réplicas + probes) e app-metrics.csv
│   ├── mark-event.sh                 # Regista em events.csv os instantes de falha, deteção e recuperação
│   ├── k6-helpers.js                 # Módulo k6: p(99), 10 ISBNs bootstrap, login JWT, contadores 2xx/4xx/5xx/0, fase de medição
│   └── summarize-run.py              # Agrega k6 + CSV + meta → summary.md e summary.json
├── load/                             # ISSUE-25 (scripts k6 + resultados P1, Staging, P2)
│   └── results/<YYYYMMDD-HHMMSS>_<cenario>_r<N>/
│       ├── run-meta.json
│       ├── k6-summary.json
│       ├── container-metrics.csv
│       ├── k6-timeseries.csv         # campanhas de continuidade e elasticidade
│       ├── events.csv                # campanhas com falhas ou transições
│       ├── app-metrics.csv           # opcional: métricas da Outbox
│       └── summary.md
├── scaling/                          # ISSUE-28 (política, scripts Swarm e campanha C-SCALE)
├── elasticity/                       # ISSUE-26 (perfil variável + scaling + resultados)
├── availability/                     # ISSUE-27 (updates, falhas parciais, rollback + resultados)
└── rollout-release/                  # ISSUE-19 (Blue/Green), ISSUE-23 (Release Gradual / 4.1) e estratégias 4.2–4.4
```

### 6.1 Esquema mínimo dos ficheiros gerados por cada execução

1. **`run-meta.json`** *(gerado por [`collect-meta.sh`](../../../campaigns/common/collect-meta.sh))*:
   - `run_id`, `campaign`, `scenario`, `environment`, `repetition`, `timestamp_utc`, `git` (`commit`, `branch`, `dirty`), `orchestrator` (`compose` | `swarm` | `host`), `host` (`os`, `cpu_cores`, `ram_mb`), `tools` (`k6_version`, `python_version`), `targets` (serviços, tags, `image_id`, `repo_digests` SHA256 e réplicas), `protocol_version`, `author`.
2. **`container-metrics.csv`** *(gerado por [`collect-metrics.sh`](../../../campaigns/common/collect-metrics.sh))*:
   - Colunas fixas: `timestamp_utc,elapsed_s,source,service_or_container,replicas_running,replicas_desired,cpu_pct,mem_used_mib,mem_limit_mib,mem_pct,net_rx_mb,net_tx_mb,probe_url,probe_http_code,probe_latency_ms`.
3. **`k6-summary.json`** *(exportado via `k6 run --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" --summary-export=...`)*:
   - Contém `http_reqs`, `http_req_duration` (`med`, `p(90)`, `p(95)`, `p(99)`, `avg`, `max`), `http_req_failed`, `checks`, `vus_max` e os contadores discriminados `http_status_2xx`, `http_status_4xx`, `http_status_5xx` e `http_status_transport` emitidos por [`k6-helpers.js`](../../../campaigns/common/k6-helpers.js).
4. **`k6-timeseries.csv`** *(`k6 run --out csv=...`)*, **`events.csv`** *(`timestamp_utc,event,detail`)* e **`app-metrics.csv`** *(`timestamp_utc,elapsed_s,service,metric,value`)*.
5. **`summary.md` e `summary.json`** *(gerados por [`summarize-run.py`](../../../campaigns/common/summarize-run.py))*:
   - Tabela consolidada ligando metadados do commit/imagem às métricas de carga, disponibilidade (base `5xx+transport`), discriminação de códigos HTTP, `TTD`/`TTR`, pedidos que o k6 não conseguiu lançar e consumo de recursos (pronta para citar na documentação ODSOFT e ARQSOFT).

---

## 7. Limitações e Ameaças à Validade

Cada relatório de campanha deve revisitar explicitamente estas ameaças (`ODSOFT 3.4` e `4.1`, `ARQSOFT 2.4`):

| Categoria | Ameaça à Validade | Impacto Possível | Mitigação Aplicada no Protocolo |
|---|---|---|---|
| **Validade Interna (Hardware Partilhado)** | Gerador de carga (`k6`), microserviços, PostgreSQL, RabbitMQ e Traefik a correr na mesma máquina (ou VM com recursos limitados). | Contenção de CPU/I/O distorce latências p95/p99 e mascara ganhos reais de escalabilidade horizontal. | Registar CPU/RAM do host em `run-meta.json`, comparar só configurações medidas na mesma máquina e nas mesmas condições, registar a CPU dos contentores durante o ensaio e declarar a contenção no relatório. |
| **Validade de Medição (Granularidade de Amostragem)** | `docker stats` e *probes* de saúde amostrados a cada `1–2 s` podem não capturar picos sub-segundo de CPU ou micro-cortes `< 1 s`. | Disponibilidade aparente de `100%` nos *probes* mesmo com pequenas falhas transitórias. | A disponibilidade (`M4`) é medida primariamente pelo fluxo contínuo de pedidos do `k6` (todos os pedidos contam, via `http_status_5xx` + `http_status_transport`), usando `collect-metrics.sh` apenas para recursos e estado de réplicas. |
| **Validade de Medição (Respostas Erradas sem `5xx`)** | Sem réplicas, o *gateway* pode responder `404`/`405`, que a `M4` não conta como falha. Medido na `#56`: com a única réplica em baixo falharam 48 % e 50 % dos pedidos, mas a `M4` só contou 6 % e 16 %. | Disponibilidade sobrestimada precisamente quando o serviço desaparece. | Reportar a `M4u` ao lado da `M4`. As execuções `v0.9` não têm este contador: a da `#56` corrige-o com a contagem própria de `404`, e nas outras o `summary.md` avisa se houve `4xx`. |
| **Validade de Medição (Âmbito por Nó em Swarm)** | Em Docker Swarm, `docker stats --no-stream` reporta apenas os contentores em execução no nó Docker alvo (enquanto `docker service ls` vê a contagem global de réplicas). | Num cluster Swarm multi-nó, o consumo de CPU/RAM de réplicas noutros nós não apareceria num único `docker stats`. | Em Swarm single-node (Docker Desktop ou VM única ISEP) todas as réplicas correm no mesmo nó; se houver vários nós na `ISSUE-16`, recolher por nó ou documentar explicitamente a limitação. |
| **Validade de Medição (*Coordinated Omission*)** | Em carga em malha fechada (VUs bloqueados à espera de resposta), um abrandamento do servidor reduz artificialmente a taxa de chegada de novos pedidos. | Latências de cauda (`p99`) ficam subestimadas durante falhas ou saturação. | Nas campanhas de taxa fixa (`C-LOAD-*`, `C-ELAST`, `C-AVAIL`, `C-ROLLOUT-REL`), usar executores de **taxa de chegada aberta** no k6 (`constant-arrival-rate` / `ramping-arrival-rate`), com `maxVUs` suficiente: o `summary.md` avisa se o k6 deixou pedidos por lançar. |
| **Validade Interna (Estado da BD e Cache / JIT)** | Primeira execução com JVM fria ou crescimento acumulado da BD entre ensaios altera tempos de resposta. | Resultados não comparáveis entre a repetição 1 e a repetição 3. | *Warm-up* obrigatório de `30 s` corrido como pré-comando separado (excluído de `k6-summary.json`), `n = 3` repetições com mediana + IQR, e *dataset*/*bootstrap* controlado entre configurações. |
| **Validade Externa (Representatividade)** | *Dataset* de 10 livros e carga sintética de laboratório não reproduzem tráfego de produção real com milhares de registos e padrões sazonais complexos. | Resultados provam tendências comparativas relativas (P1 vs. P2, 2 vs. 4 réplicas), não capacidade absoluta de produção. | Declarar explicitamente o escopo da carga e interpretar os resultados como **comparação controlada sob condições documentadas**. |
| **Validade Operacional (`ISSUE-01` Swarm `postgres`)** | O Swarm antigo, [`infra/lms-books/docker-compose-swarm.yml`](../../../infra/lms-books/docker-compose-swarm.yml) tem `postgres` com `replicas: 2` (2 BDs independentes atrás do mesmo nome). | Leituras inconsistentes/erros intermitentes nas medições feitas sobre esse ficheiro. | Pré-requisito de execução em Swarm: só executar campanhas oficiais sobre os *stacks* da `#43`, em que cada serviço tem uma só instância de BD. |

---

## 8. Checklist de Congelamento do Protocolo (`v1.0-frozen`, `2026-12-30`)

- [x] `#31` — Limites, proporção de operações, falhas e IDs dos cenários fechados como pressupostos do grupo, sem alterar nenhum valor numérico; o `QA-AVAIL-04` passou a indicar a dimensão do catálogo ([evaluation-scenarios.md](evaluation-scenarios.md)).
- [x] Nomes definitivos dos stacks e pontos de entrada de Staging e Production na Secção 4.1 (`#43`, Gonçalo).
- [x] `collect-meta.sh` e `collect-metrics.sh` validados contra o stack `lms-staging` da `#43` (`2026-12-29`), com `--filter '^lms-staging_'`: os 18 contentores e as réplicas ativas e pedidas de cada serviço, e os 10 *probes* por réplica, todos com `200`. As portas por réplica vêm do [`replica-probe.sh`](../../../infra/environments/replica-probe.sh).
- [x] `#45` — Ambiente das campanhas oficiais fixado: Staging em Swarm local (secção 4.1). O servidor remoto deixa de ser condição.
- [x] Protocolo comparado com o que os scripts fazem (mix, taxas, durações, gerador e metadados); a versão por omissão dos scripts passou a `v1.0-frozen`.
- [x] Revisão por **Rafael Brandão** e **Gonçalo Neto**, por acompanhamento dos *commits* em `main` e não num PR. Antes do congelamento, o Rafael alterou o critério da `C-AVAIL` (`02e0d37`), e o Gonçalo o ambiente e os valores da `#31` (`c9cf746`, `a4697dc`). Depois, os dois aplicaram a `v1.0-frozen` nas suas campanhas (`#49`, `#51` e `#56`; `#50`, `#53` e `#55`).

O congelamento conta a partir do *commit* que acrescentou a linha `v1.0-frozen` à tabela da secção 1.3. As execuções oficiais são posteriores a ele; as pastas `results/` mais antigas ficam como preliminares.
