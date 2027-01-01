# *Release* Beta (acesso interno / beta) do `lms-books`

**Autor:** Rafael Brandão · **Issue:** [`#51`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/51) (`ISSUE-22`) · **Critério:** ODSOFT `4.4` (estratégia de *release* individual) · **Campanha:** `C-REL-TEAM` do [protocolo de medição](../measurement/measurement-protocol.md)

A funcionalidade nova são os **livros relacionados** (`GET /api/books/{isbn}/related`): livros do mesmo autor e do mesmo género, ordenados por afinidade. Primeiro só a equipa a vê, depois os leitores convidados e, por fim, todos. Cada passo só acontece quando há evidência suficiente e nenhum limite de segurança foi ultrapassado. A *release* é independente do *deploy*: a funcionalidade já está na imagem, e quem a vê muda em tempo de execução, sem novo *deploy*.

| Artefacto | Função |
|---|---|
| [`featurerelease/`](../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/featurerelease/) (lado *command*) | Estado da *release* em PostgreSQL (`FeatureRelease`: estágio, audiências, quem mudou, quando e porquê, versão), API `PUT /api/admin/features/{feature}` (`202`), evento `FeatureReleaseChanged` pela Outbox e canal de *feedback* |
| [`catalogquery/release/`](../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/catalogquery/release/) e [`RelatedBooksController`](../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/catalogquery/api/RelatedBooksController.java) (lado *query*) | Projeção da *release* no MongoDB, decisão de exposição por utilizador e métricas por *cohort* |
| [`shared/release/`](../../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/shared/release/) | Regras partilhadas: estágios (`ReleaseStage`), *cohorts* (`Cohort`) e utilizador do JWT (`Features`) |
| [`infra/release/beta/audience.env`](../../../infra/release/beta/audience.env), [`criteria.env`](../../../infra/release/beta/criteria.env) | Audiências e critérios de progressão, versionados com o código |
| [`beta.sh`](../../../infra/release/beta/beta.sh) | Controlador da progressão: muda o estágio, espera que todas as réplicas o apliquem, valida inclusão e exclusão, observa e decide |
| [`campaigns/rollout-release/beta/`](../../../campaigns/rollout-release/beta/) | Tráfego k6 por *cohort* e `run-beta.sh` (uma execução medida); resultados em `results/` |
| [`Jenkinsfile`](../../../infra/release/beta/Jenkinsfile) | Job `lms-books-beta`: a execução medida, com a evidência arquivada no *build* |

## 1. Mecanismo

![Estágios da release](diagrams/beta-stages.png)

*Fonte: [`diagrams/beta-stages.puml`](diagrams/beta-stages.puml).*

- **Estágios** (`ReleaseStage`): `OFF` (ninguém), `INTERNAL` (só a equipa), `BETA` (equipa e leitores convidados) e `GENERAL` (todos). `OFF` é também o *kill switch*.
- **Audiência por listas explícitas de utilizadores**, não por *role*. Quando a *release* foi desenhada, o registo público do `lms-authnusers` aceitava qualquer *role*, por isso um *role* não era uma audiência fiável (já corrigido, secção 4, riscos). As listas estão em `audience.env` e são enviadas em cada mudança: quem vê a funcionalidade é sempre o que está no Git.
  - `INTERNAL_USERS`: a bibliotecária que gere a *release* e dois utilizadores da equipa (*dogfooding*).
  - `BETA_USERS`: cinco leitores convidados (*opt-in*), que também respondem no canal de *feedback*.
  - `PUBLIC_USERS`: cinco leitores fora das listas, o grupo de controlo da exclusão.
- **O utilizador vem do JWT.** O `lms-authnusers` põe `"<id>,<username>"` no `subject`; a decisão usa o `username` normalizado (minúsculas, sem espaços). Um utilizador nas duas listas conta como interno.
- **Uma mudança percorre o mesmo caminho que o resto do catálogo (CQRS, `TM-01`):**
  1. `PUT /api/admin/features/related-books` no lado *command* (só `LIBRARIAN`) grava o estágio e as listas, com versão otimista, e escreve `FeatureReleaseChanged` na Outbox na mesma transação. Responde `202 Accepted`: a mudança fica aplicada quando as réplicas *query* a projetarem.
  2. Cada réplica *query* projeta o evento no MongoDB partilhado, só se a versão for mais recente (eventos repetidos ou atrasados não desfazem uma mudança).
  3. A decisão por pedido lê a *release* com uma *cache* de 2 s por réplica (`lms.features.cache-ttl`). Com o MongoDB em baixo, usa a última *release* lida; sem nenhuma, responde `503`. Uma falha nunca expõe a funcionalidade a mais pessoas.
  4. O *snapshot* de reconstrução do modelo de leitura também republica as *releases*, por isso um MongoDB recriado volta ao estágio certo.
- **Quem não está na audiência recebe `404`**, como se o caminho não existisse. A resposta leva `Cache-Control: no-store, private` e `Vary: Authorization`, porque depende de quem pergunta e não pode ficar numa *cache* partilhada.
- **Canal de *feedback*:** `POST /api/books/{isbn}/related/feedback` com `{"useful": true|false}`. Só aceita utilizadores que veem a funcionalidade (no lado *command*, com o estado da *release* em PostgreSQL).

### 1.1 Métricas (todas as réplicas, `/actuator/prometheus`)

| Métrica | Etiquetas | Para quê |
|---|---|---|
| `lms_feature_decisions_total` | `cohort`, `decision` (`exposed`/`hidden`) | Exclusão e inclusão no servidor: nenhum `exposed` fora da audiência do estágio, nenhum `hidden` dentro dela |
| `lms_feature_requests_seconds` (*histogram*) | `cohort`, `outcome` (`ok`/`client_error`/`error`) | Uso por *cohort*, taxa de erro e latência. *Buckets* fixos com 300 ms incluído, por isso a percentagem de pedidos dentro do limite é exata |
| `lms_feature_feedback_total` | `cohort`, `useful` | Utilidade percebida por *cohort* |

Do lado do cliente, o k6 regista por *cohort* a taxa de pedidos em que a funcionalidade apareceu (`related_exposed`), a latência e os códigos HTTP.

### 1.2 Critérios de progressão (`criteria.env`)

Avaliados sobre a janela de observação de cada estágio (60 s em `INTERNAL`, 90 s em `BETA`, 45 s em `GENERAL`), com a diferença das métricas de todas as réplicas entre o início e o fim da janela.

| Critério | Limite | Tipo | Se falhar |
|---|---|---|---|
| Decisões `exposed` fora da audiência (fugas) | 0 | *guardrail* | volta ao estágio anterior |
| Decisões `hidden` dentro da audiência | 0 | *guardrail* | volta ao estágio anterior |
| Taxa de erro (`5xx`) da funcionalidade | ≤ 1 % | *guardrail* | volta ao estágio anterior |
| p95 da funcionalidade (limite superior do *bucket*) | ≤ 300 ms | *guardrail* | volta ao estágio anterior |
| Pedidos do *cohort* que entrou neste estágio | ≥ 40 | amostra | fica no estágio (*hold*) |
| Respostas de *feedback* desse *cohort* | ≥ 8 | amostra | fica no estágio |
| Proporção de respostas "útil" desse *cohort* | ≥ 0,6 | utilidade | fica no estágio |

- ***Hold* e *reduce* são decisões diferentes.** Pouca evidência não é um problema da funcionalidade: quem já a vê continua a vê-la, só não se alarga. Um *guardrail* partido ou uma fuga de audiência são problemas: volta-se ao estágio anterior. É a regra das aulas: alargar só quando os critérios se cumprem, caso contrário manter ou reduzir.
- **Antes da janela**, cada mudança é verificada de forma ativa: todos os utilizadores das três listas pedem a funcionalidade duas vezes (passando pelas duas réplicas *query*) e cada resposta tem de ser `200` ou `404` conforme o estágio (`audience-check.csv`). Uma resposta errada é uma fuga e reduz.
- **Em `GENERAL`**, a janela só avalia os *guardrails*: já não há quem acrescentar.

## 2. Execução reproduzível

A partir de `Projeto_2/`, com o stack Swarm do canary ([`stack-up.sh`](../../../infra/rollout/canary/stack-up.sh)), Git Bash no Windows e Python para os resumos do protocolo:

```bash
./infra/rollout/canary/stack-up.sh <imagem com a funcionalidade>        # stack com 2 réplicas por papel
./infra/release/beta/beta.sh users                                         # regista os utilizadores das listas
./infra/release/beta/beta.sh run                                           # só a progressão
./infra/release/beta/beta.sh set OFF "kill switch"                         # uma mudança, aplicada e verificada
./campaigns/rollout-release/beta/run-beta.sh success          <imagem> <rep>   # medido: espera GENERAL
./campaigns/rollout-release/beta/run-beta.sh low-usage        <imagem> <rep>   # espera hold em BETA
./campaigns/rollout-release/beta/run-beta.sh guardrail-breach <imagem> <rep>   # espera reduce para INTERNAL
./campaigns/rollout-release/run-official.sh <estável> <imagem> beta                # campanha oficial, 3 repetições
```

Cada execução medida põe a *release* em `OFF`, gera tráfego das três audiências desde 30 s antes da progressão até 30 s depois (2 pedidos/s da equipa, 3 dos leitores beta e 3 do público; 30 % das visitas com resposta de *feedback*, 80 % "útil") e guarda em `results/<data>_beta-<cenário>_r<n>/` os ficheiros do protocolo e ainda:
- `events.csv`: cada mudança, quando foi aplicada por todas as réplicas e cada decisão;
- `stages.csv`: por estágio, versão, tempo de propagação, pedidos por *cohort*, erros, p95, *feedback*, fugas e decisão;
- `criteria.csv`: cada critério com o valor, o limite e se foi cumprido;
- `audience-check.csv`: cada resposta da verificação de inclusão e exclusão;
- `metrics/`: as métricas `lms_feature_*` de todas as réplicas no início e no fim de cada janela.

**Cenários.**
- `low-usage`: os leitores beta enviam só 6 pedidos por minuto, por isso em 90 s não chegam aos 40 pedidos. Esperado: *hold* em `BETA`.
- `guardrail-breach`: o limite de latência do estágio `BETA` é forçado a 1 ms (`MAX_P95_MS_BETA`). O produto e a infraestrutura não mudam; o que se testa é o caminho de redução do controlador. Esperado: volta a `INTERNAL`.

**No Jenkins** (`lms-books-beta`, parâmetros `SCENARIO` e `IMAGE`), o resultado do *build* diz o que aconteceu à funcionalidade:
- `SUCCESS`: chegou a todos;
- `UNSTABLE`: ficou retida ou foi reduzida, com o motivo na etapa e na descrição do *build*;
- `FAILURE`: resultado diferente do esperado para o cenário, ou a execução partiu-se.

## 3. Resultados

### 3.1 Campanha oficial (`v1.0-frozen`)

Nove execuções em 2027-01-01, três por cenário, com o repositório limpo (*commit* `f76d771`) e todas com o desfecho esperado. Imagem `2.0.2-2976eaf`, publicada pelo CI e a mesma de produção, com 2 réplicas por papel e 30 s de aquecimento à parte.

| Cenário | Desfecho | Pedidos k6 (r1 · r2 · r3) | Falhados | p95 (ms) | Verificação ativa da audiência | Da 1.ª exposição à decisão final |
|---|---|---:|---:|---:|---:|---:|
| `success` ([r1](../../../campaigns/rollout-release/beta/results/20270101-144022_beta-success_r1/summary.md), [r2](../../../campaigns/rollout-release/beta/results/20270101-151126_beta-success_r2/summary.md), [r3](../../../campaigns/rollout-release/beta/results/20270101-154213_beta-success_r3/summary.md)) | `GENERAL` | 2791 · 2768 · 2767 | 0 | 9,8 · 9,2 · 9,3 | 104 / 104 em cada | 231 · 228 · 227 s |
| `low-usage` ([r1](../../../campaigns/rollout-release/beta/results/20270101-142928_beta-low-usage_r1/summary.md), [r2](../../../campaigns/rollout-release/beta/results/20270101-150031_beta-low-usage_r2/summary.md), [r3](../../../campaigns/rollout-release/beta/results/20270101-153122_beta-low-usage_r3/summary.md)) | retida em `BETA` | 1359 · 1365 · 1366 | 0 | 11,6 · 11,0 · 11,0 | 78 / 78 em cada | 174 · 173 · 173 s |
| `guardrail-breach` ([r1](../../../campaigns/rollout-release/beta/results/20270101-143450_beta-guardrail-breach_r1/summary.md), [r2](../../../campaigns/rollout-release/beta/results/20270101-150556_beta-guardrail-breach_r2/summary.md), [r3](../../../campaigns/rollout-release/beta/results/20270101-153646_beta-guardrail-breach_r3/summary.md)) | reduzida a `INTERNAL` | 2224 · 2197 · 2202 | 0 | 10,3 · 10,0 · 10,0 | 104 / 104 em cada | 181 · 178 · 180 s |

Os `4xx` do `summary.md` são os `404` esperados de quem não está na audiência.

**Inclusão e exclusão.** As 858 respostas da verificação ativa foram as esperadas. No tráfego contínuo, os 15 490 pedidos da funcionalidade feitos fora das janelas de propagação (`related_exposed` em `k6-timeseries.csv`, com 1 s de margem) também: ninguém de fora da audiência a viu e ninguém de dentro ficou sem ela. As métricas do servidor dão 0 fugas e 0 exclusões erradas em todas as janelas.

**Decisão por estágio** (`stages.csv`; pedidos, *feedback* e utilidade do *cohort* que entrou no estágio, r1 · r2 · r3; o p95 medido pelo serviço ficou sempre no *bucket* de 5 ms):

| Cenário | `INTERNAL` | `BETA` | `GENERAL` |
|---|---|---|---|
| `success` | 124 · 124 · 123 ped.; 36 · 37 · 36 resp.; 0,78 · 0,81 · 0,78 útil → avança | 276 · 276 · 277; 83 · 83 · 82; 0,80 · 0,81 · 0,80 → avança | 142 · 141 · 141; 42 · 43 · 43; 0,83 · 0,84 · 0,84 → fica para todos |
| `low-usage` | 124; 36; 0,78 nas três → avança | **10** (< 40); **3** (< 8); **0,33** (< 0,6) nas três → **retém** | — |
| `guardrail-breach` | 125 · 123 · 125; 36; 0,78 → avança | 276; 82 · 83 · 84; 0,79 · 0,80 · 0,80; **5 ms (> 1 ms)** → **reduz** | — |

**Tempo de uma mudança.**

- Propagação (do `202` até as duas réplicas *query* responderem com a versão nova): entre 1,8 e 4,1 s em todas as mudanças de estágio.
- Redução, da ordem até à exclusão verificada: 7,3 · 7,0 · 7,1 s.
- Entre a ordem de redução e a propagação, 5, 5 e 2 de 15 pedidos dos leitores beta ainda viram a funcionalidade, todos no primeiro segundo.

Em cada repetição os três cenários correram no mesmo *stack*, com a *release* reposta em `OFF` antes de cada um.

### 3.2 Execuções preliminares e no Jenkins

Correram com o protocolo `v0.9-pre-freeze` e sem aquecimento à parte. Imagem local `lms-books-local:2.0.2-beta`, construída com o código deste *commit*, no stack Swarm de um nó em Docker Desktop (2 réplicas por papel). Seis execuções medidas em 2026-12-28, todas com o resultado esperado. Cada linha liga à pasta com os dados brutos.

| Execução | Resultado | Pedidos k6 | `5xx` | p95 / p99 (ms) | Verificação ativa da audiência | Da 1.ª exposição à decisão final |
|---|---|---:|---:|---:|---:|---:|
| [`success_r1`](../../../campaigns/rollout-release/beta/results/20261228-151922_beta-success_r1/summary.md) | `GENERAL` | 2815 | 0 | 9,3 / 14,2 | 104 / 104 | 3 min 52 s |
| [`success_r2`](../../../campaigns/rollout-release/beta/results/20261228-145358_beta-success_r2/summary.md) | `GENERAL` | 2835 | 0 | 16,4 / 24,4 | 104 / 104 | 3 min 54 s |
| [`low-usage_r1`](../../../campaigns/rollout-release/beta/results/20261228-145926_beta-low-usage_r1/summary.md) | retida em `BETA` | 1398 | 0 | 13,4 / 32,4 | 78 / 78 | 2 min 59 s |
| [`low-usage_r2`](../../../campaigns/rollout-release/beta/results/20261228-150401_beta-low-usage_r2/summary.md) | retida em `BETA` | 1371 | 0 | 10,8 / 15,8 | 78 / 78 | 2 min 54 s |
| [`guardrail-breach_r1`](../../../campaigns/rollout-release/beta/results/20261228-150831_beta-guardrail-breach_r1/summary.md) | reduzida a `INTERNAL` | 2244 | 0 | 11,1 / 16,9 | 104 / 104 | 3 min 2 s |
| [`guardrail-breach_r2`](../../../campaigns/rollout-release/beta/results/20261228-151306_beta-guardrail-breach_r2/summary.md) | reduzida a `INTERNAL` | 2477 | 0 | 49,2 / 953,2 | 104 / 104 | 3 min 14 s |

As 572 respostas da verificação ativa e os 9283 pedidos do tráfego contínuo fora das janelas de propagação foram os esperados, e as decisões foram as mesmas da campanha oficial. As mudanças propagaram-se em 2,0 a 5,8 s e as reduções ficaram verificadas em 7,1 e 8,2 s.

**No Jenkins** (`lms-books-beta`), sobre a imagem que o `lms-books-ci` #11 publicou (`2.0.2-c0c29b8`, por *digest*), com a evidência arquivada em cada *build*:

| *Build* | Cenário | Resultado do *build* | Pedidos k6 | `5xx` | p95 / p99 (ms) | Verificação ativa | Decisões |
|---|---|---|---:|---:|---:|---:|---|
| #4 | `success` | `SUCCESS` (`GENERAL`) | 2753 | 0 | 16,5 / 22,3 | 104 / 104 | avança em `INTERNAL` (123 ped., 36 resp., 0,83 útil) e em `BETA` (277, 82, 0,82) |
| #5 | `low-usage` | `UNSTABLE` (retida em `BETA`) | 1355 | 0 | 10,9 / 13,6 | 78 / 78 | avança em `INTERNAL` (123, 37, 0,78); retém em `BETA` (**9**, **3**, **0,33**) |

As decisões são as mesmas das execuções locais, agora com a imagem do *pipeline*. Os *builds* #1 a #3 falharam antes de haver medição, porque ainda não havia imagem publicada com a funcionalidade ([system-fixes](../system-fixes/system-fixes.md)).

Uma primeira execução da `success` foi repetida e retirada: o gerador de tráfego dava sempre "útil" (utilidade 1,00) por um erro no sorteio, já corrigido. O resultado também tinha sido `GENERAL`.

## 4. Análise

- **Porque começar pela equipa e pelos convidados.** A equipa encontra os erros óbvios com impacto nulo em clientes, e os convidados aceitaram ver uma funcionalidade por acabar e respondem ao *feedback*. Uma falha em `BETA` atinge no máximo 5 leitores conhecidos, em vez de todos. O custo é o tempo: a progressão só avança com amostra, e aqui as janelas são de segundos porque o tráfego é sintético; com utilizadores reais seriam dias.
- **O que os critérios provam e o que não provam.**
  - **Exclusão:** é determinística (lista explícita), por isso a verificação ativa de todos os utilizadores chega para a provar nas duas réplicas. O tráfego contínuo confirma-a: fora das janelas de propagação, nenhum pedido teve uma resposta diferente da esperada.
  - **Taxa de erro:** 0 erros em cerca de 280 pedidos só permite dizer, com 95 % de confiança, que a taxa real é inferior a ~1,1 % (regra de três). Em `INTERNAL`, com 124 pedidos, o limite é ~2,4 %. O *guardrail* de 1 % apanha falhas grosseiras, não uma regressão pequena.
  - **Utilidade:** com o mínimo de 8 respostas, uma funcionalidade que só agradasse a metade dos leitores passaria o limite de 0,6 em 36 % das vezes (5 ou mais em 8). Com as ~83 respostas das execuções completas, passaria em cerca de 4 %. As 3 respostas da `low-usage` (0,33, quando o valor simulado é 0,8) são ruído, e é o critério de amostra que impede uma decisão com base nelas. **Melhoria:** subir o mínimo de respostas ou exigir que o limite inferior do intervalo de confiança passe 0,6.
- **Enviesamentos.**
  - *Audiência:* a equipa conhece o produto e os convidados escolheram participar. Tendem a usar mais e a ser mais tolerantes, por isso a utilidade medida em `BETA` é provavelmente otimista para o público.
  - *Resposta:* só parte das visitas responde (30 % aqui), e quem responde não é uma amostra ao acaso.
  - *Dados sintéticos:* o k6 responde "útil" em 80 % dos casos. Os valores de utilidade mostram que o circuito mede e decide bem, e nada dizem sobre a qualidade dos livros relacionados.
  - *Sem causa:* os *cohorts* são pessoas diferentes, não grupos sorteados. Comparar `BETA` com o público não diz se a funcionalidade melhora alguma coisa; para isso é preciso A/B (`#53`).
- **O que os *guardrails* não veem.** A latência é medida dentro do serviço e só nos pedidos em que a funcionalidade aparece. Na `guardrail-breach` r2 preliminar o k6 registou um p99 de 953 ms e um máximo de 4,1 s, mas nenhum pedido medido pelo serviço nessa execução, até à decisão de reduzir, passou de 50 ms. Os pedidos lentos foram respostas `404` ou esperaram antes do código medido, que só começa depois da decisão de exposição; a evidência guardada não permite dizer qual, nem a causa. Nas nove execuções oficiais, já com aquecimento, não se repetiu (p99 até 16,5 ms). O controlador não reagiria a uma degradação destas. **Melhoria:** acrescentar um *guardrail* medido no Traefik.
- **A `guardrail-breach` testa o controlador, não uma avaria.** O limite foi forçado a 1 ms; prova que um *guardrail* partido leva à redução e que a exclusão volta a ser verificada. A deteção só acontece no fim da janela (90 s em `BETA`): uma avaria logo no início ficaria exposta esse tempo. **Melhoria:** avaliar os *guardrails* a meio da janela e deixar a amostra para o fim.
- **Riscos de exposição.**
  - *Janela de propagação:* uma mudança chega às réplicas em segundos, não de imediato (Outbox, RabbitMQ, projeção e *cache* de 2 s). Ao alargar é inofensivo. Ao reduzir, alguns pedidos ainda veem a funcionalidade (secção 3). Para uma funcionalidade com risco de segurança seria pouco, e a decisão teria de ler a *release* sem *cache*.
  - *Registo com role* (herdado do `lms-authnusers` fornecido): `POST /api/public/register` aceitava `LIBRARIAN`, e quem se registasse assim podia alargar a audiência pela API de administração da *release*. **Corrigido no `lms-authnusers` (`#37`):** o registo público só aceita `READER` (`400` nos outros casos) e só um `ADMIN` cria bibliotecários (`POST /api/admin/users`). As contas criadas antes da correção mantêm o *role*.
  - *Conta em vez de pessoa:* a lista é de *usernames*. Uma conta partilhada partilha o acesso.
  - *Falha do MongoDB:* usa-se a última *release* lida. Uma redução feita durante a falha só tem efeito nessa réplica quando ele voltar.
- **Comparação com as alternativas.**

  | | Beta (este) | *Release* gradual (`#52`) | A/B (`#53`) | Canary (`#49`) |
  |---|---|---|---|---|
  | Quem vê | pessoas escolhidas | percentagem de utilizadores | grupos sorteados | percentagem de pedidos |
  | Pergunta a que responde | "funciona e é útil para quem a conhece?" | "aguenta mais utilizadores sem degradar?" | "é melhor do que a anterior?" | "a versão nova está saudável?" |
  | Representatividade | baixa (escolhidos) | boa, se a atribuição for aleatória | boa e com controlo | boa para erros técnicos |
  | *Feedback* qualitativo | sim, com contacto direto | fraco | fraco | nenhum |
  | Impacto de uma falha | os convidados | a percentagem atual | o grupo da variante | a percentagem da etapa |
  | Unidade que muda | exposição (sem *deploy*) | exposição (sem *deploy*) | exposição (sem *deploy*) | versão (*deploy*) |

  São complementares: canary para pôr a versão em produção com a funcionalidade em `OFF`, beta para a validar com pessoas conhecidas, *release* gradual para a alargar. O salto de `BETA` para `GENERAL` aqui é de 5 convidados para todos, e é a maior fragilidade desta estratégia sozinha. O mecanismo (evento com versão, decisão por utilizador, métricas por *cohort*) aceita um estágio por percentagem entre os dois.
- **Limites desta medição.** Um nó, 13 utilizadores sintéticos, três repetições por cenário e janelas de 45–90 s. A propagação depende do intervalo da Outbox e da *cache*, e a contagem de pedidos durante a redução tem resolução de 1 s.

## 5. Pendentes

- Correr a progressão nos ambientes da `#43` (servidor remoto da `#45`).
