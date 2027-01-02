# Desenho Experimental Delimitado para Avaliação Arquitetural — Projeto 2 (ARQSOFT)

> **Issue:** `ISSUE-18` ([#47](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/47)) · **Cadeira:** ARQSOFT (Projeto 2)  
> **Autor / Lead:** Daniel Silva (`1231046`) · **Revisão obrigatória:** Rafael Brandão (`1220879`) e Gonçalo Neto (`1260529`)  
> **Critérios / Documentos base:** [`C1 Objectives and responsibilities.pdf`](../../enunciado/C1%20Objectives%20and%20responsibilities.pdf), [`C2 Architecturally Significant Requirements.pdf`](../../enunciado/C2%20Architecturally%20Significant%20Requirements.pdf), Grelha P2 ARQSOFT (`2.4` — *Performance/load testing & avaliação experimental*), e Passo 7 da [`ADD Iteração 2`](../system-to-be/ADD/add-iteracao-2-avail-compat.md) (`ISSUE-04`)  
> **Versão:** `v1.0-frozen` (`2026-12-30`)  
> **Estado:** 🟢 **Congelado** com o protocolo ODSOFT [`measurement-protocol.md`](../../ODSOFT/measurement/measurement-protocol.md) (`v1.0-frozen`). Os valores da `#31` são pressupostos do grupo. As execuções com `v0.x` são preliminares.

---

## 1. Âmbito e Fronteira de Avaliação em ARQSOFT (`C1`)

De acordo com [`C1`](../../enunciado/C1%20Objectives%20and%20responsibilities.pdf), enquanto **ODSOFT** avalia operação contínua e campanhas sistemáticas repetíveis, **ARQSOFT** exige **experiências delimitadas e representativas** suficientes para sustentar (ou rever criticamente) cada alegação arquitetural produzida nas iterações ADD (`ISSUE-03`, `ISSUE-04`, `ISSUE-05`):

- **Foco arquitetural:** comparar **baseline (monólito `Projeto_1`) vs. solução evoluída (microserviços `Projeto_2`, 1 instância vs. múltiplas instâncias)** e relacionar os resultados medidos com decisões concretas (CQRS, Polyglot Persistence, Database-per-Service, Transactional Outbox, Messaging, API-led/Strangler Fig e escalabilidade horizontal).
- **Fronteira de avaliação (`C1`):** uma regressão medida ou um ganho inferior a 25% é **totalmente admissível** desde que o desenho experimental seja justo, os dados sejam rastreáveis e as causas arquiteturais (ex.: *overhead* de rede, serialização, *polling* de Outbox, contenção na BD ou *gateway*) sejam rigorosamente explicadas e usadas para revisitar as decisões ADD em `ISSUE-29`.
- **Reutilização controlada entre cadeiras (`C1`):** o grupo reutiliza o protocolo metodológico, os coletores leves em [`Projeto_2/campaigns/common/`](../../../campaigns/common/) e os dados brutos compatíveis de ODSOFT, identificando explicitamente **versões, commits e autoria** (Secção 4).

---

## 2. Matriz de Experiências Delimitadas (Alegação ADD → Prova Experimental)

| ID Exp. | ASR (`C2`) | Decisão ADD / Padrão Avaliado | Baseline vs. Solução Alterada | Métricas Mínimas | Issue de Execução (Lead) | Questão Arquitetural a Responder |
|---|---|---|---|---|---|---|
| **EXP-PERF-01** | `ASR-PERF` | Decomposição em microserviços + **CQRS** + **Polyglot Persistence** + **API-led / Strangler Fig** (`ISSUE-03`, `06`, `08`, `10`) | **Baseline:** Monólito `Projeto_1` (1 instância)<br/>**Alterado A:** Microserviços `Projeto_2` (1 instância por serviço)<br/>**Alterado B:** Microserviços `Projeto_2` (≥2 instâncias concorrentes) | Latência `p50/p95/p99`, Throughput (`req/s`), Taxa de erro `%`, CPU/RAM | `ISSUE-25` (Daniel) | O paralelismo multi-instância e o CQRS compensam o *overhead* de rede/gateway/serialização face ao monólito? Onde surgem os novos gargalos? |
| **EXP-PERF-02** *(complementar)* | `ASR-PERF` | **Polyglot Persistence**: MongoDB no lado *query* (`TM-02`) vs. PostgreSQL (alternativa A2.1) | **Baseline:** pesquisa no `books_1` (PostgreSQL)<br/>**Alterado:** a mesma pesquisa no `books_query` (MongoDB), com os mesmos 5 000 livros e índices equivalentes | Latência `p50/p95` por filtro, `n = 3` | `ISSUE-25` (Daniel), campanha [`C-CATALOG`](../../ODSOFT/measurement/measurement-protocol.md#44-cenário-complementar-c-catalog-pesquisa-num-catálogo-grande-experimental) | Num catálogo grande, o MongoDB responde melhor às pesquisas, ou a A2.1 bastava? |
| **EXP-AVAIL-01** | `ASR-AVAIL` (`QA-AVAIL-01`) | **Active Redundancy** (≥2 réplicas atrás do Traefik) + **JWT *Stateless*** (`TM-04` em `ISSUE-04`) | **Baseline:** 1 réplica (queda = 100% indisponibilidade)<br/>**Alterado:** ≥2 réplicas + paragem abrupta (`docker kill`) de 1 réplica sob tráfego | Taxa de erro `%`, Disponibilidade `%`, `TTD`, `TTR` | `ISSUE-27` (Rafael) | A redundância ativa contém a falha de uma instância dentro da janela acordada? A validação JWT *stateless* impede propagação de falhas de `lms-authnusers`? |
| **EXP-AVAIL-02** | `ASR-AVAIL` (`QA-AVAIL-02`) | **Database-per-Service** + **Transactional Outbox** + **Filas Duráveis** + **Idempotência** (`TM-04` em `ISSUE-04`) | **Baseline:** *Dual-write* direto com `AnonymousQueue` (perda silenciosa de eventos)<br/>**Alterado:** Outbox + filas duráveis sob paragem controlada do RabbitMQ (`≤ 60 s`) | Eventos perdidos (`0`), eventos duplicados sem efeito duplo, tempo de reconciliação pós-retoma | `ISSUE-27` (Rafael) + validação `ISSUE-08`/`09` (Daniel) | O Outbox garante 0 eventos perdidos quando o broker falha? O *polling* `FOR UPDATE SKIP LOCKED` evita publicações duplicadas em ≥2 réplicas? |
| **EXP-AVAIL-03** | `ASR-AVAIL` (`QA-AVAIL-04`) | Modelo de leitura descartável + ***snapshot*** (`TM-01`, `TM-04`) | **Cenário A:** paragem e regresso do MongoDB com os dados, com escritas no catálogo durante a queda<br/>**Cenário B:** MongoDB recriado vazio | Erros e respetivo código HTTP (`503` esperado) nas leituras do catálogo, erros nos restantes serviços, eventos na DLQ, tempo de reconstrução após o pedido de *snapshot*, intervenção manual (sim/não) | `ISSUE-27` (Rafael) | A falha fica contida nas leituras do catálogo? Quanto demora a reconstrução automática (deteção + *snapshot*) e fica algum livro desatualizado? |
| **EXP-ELAST-01** | `ASR-ELAST` (`QA-ELAST-01..03`) | Serviços *stateless* + ajuste horizontal de réplicas sob procura variável (`ISSUE-05`, `10`, `28`) | **Configuração fixa:** 2 réplicas sob pico `>Y`<br/>**Configuração elástica:** 2 → 4 → 2 réplicas com perfil `base → >Y → base` | Série temporal (carga, latência p95, n.º réplicas, CPU/RAM), `T_scale_up`, `T_scale_down`, *overhead* de infra | `ISSUE-26` (Gonçalo) + `ISSUE-28` (Daniel) | Qual o ganho marginal e o *overhead* de infraestrutura (Traefik, RabbitMQ, múltiplas BDs) ao escalar e libertar réplicas? |
| **EXP-COMPAT-01** | `ASR-COMPAT` (`QA-COMPAT-01..02`) | **Tolerant Reader** + **Expand-and-Contract** + **CDC (Pact Broker)** (`TM-05` em `ISSUE-04`) | **Cenário A:** alteração aditiva (compatível)<br/>**Cenário B:** alterações *breaking* (*payload*, `routingKey` e cabeçalho REST) | Resultado de verificação Pact (`PASS`/`FAIL`) e gate `can-i-deploy` | `ISSUE-12` (coord. Daniel) | Os contratos CDC detetam automaticamente 100% das quebras de interface antes do *deploy*, preservando a evolução independente? |

> **Valores (`#31`):** `Y`, limites e janelas de falha estão em [quality-scenarios.md](../system-to-be/quality-scenarios.md), como pressupostos do grupo. `EXP-ELAST-01` avalia `QA-ELAST-01..03`.

---

## 3. Regras de Comparação Justa (Monólito P1 vs. Microserviços P2)

Para que a comparação em **`ARQSOFT 2.4`** seja defensável na avaliação individual, todas as execuções de `EXP-PERF-01` cumprem obrigatoriamente:

1. **Equivalência funcional de endpoints e *dataset*:** utilizar o mesmo conjunto base de **10 livros de *bootstrap*** (`9789720706386` … `9789896375225`), os mesmos perfis autenticados (`maria@gmail.com` / `manuel@gmail.com`) e o mesmo *mix* de operações definido em [`measurement-protocol.md` §4.2](../../ODSOFT/measurement/measurement-protocol.md#42-dataset-e-operações-representativas-experimental).
2. **Equivalência de base de dados (ou declaração explícita de diferença):** o monólito `Projeto_1` usa H2 por defeito em dev; se correr em H2 *in-memory* vs. PostgreSQL em `Projeto_2`, essa diferença de I/O tem de ser **declarada explicitamente como ameaça à validade e fator explicativo** na interpretação arquitetural (ou mitigada configurando ambos com persistência equivalente quando viável).
3. **Mesmo hardware, *warm-up* (`30 s`), janela (`120 s`) e repetições (`n = 3`):** registados automaticamente em `run-meta.json` via [`collect-meta.sh`](../../../campaigns/common/collect-meta.sh) e agregados via [`summarize-run.py`](../../../campaigns/common/summarize-run.py), que compara as medianas do *baseline* e da solução alterada (`--baseline` / `--candidate`).
4. **Separação explícita entre 1 instância e múltiplas instâncias em P2:** medir primeiro `P2 (1 instância)` para isolar o *overhead* puro de distribuição/microserviços face a `P1`, e depois `P2 (≥2 instâncias)` para isolar o efeito da escalabilidade horizontal.

---

## 4. Registo de Reutilização ODSOFT → ARQSOFT (`C1`)

Em cumprimento explícito de [`C1`](../../enunciado/C1%20Objectives%20and%20responsibilities.pdf) (*"identifying versions and authorship"*), qualquer artefacto partilhado entre ODSOFT e ARQSOFT é rastreado na tabela abaixo (estado em `2027-01-02`):

| Artefacto Reutilizado | Origem | Autor / Lead | Versão / Commit | Utilização em ARQSOFT |
|---|---|---|---|---|
| [`Projeto_2/docs/ODSOFT/measurement/measurement-protocol.md`](../../ODSOFT/measurement/measurement-protocol.md) | `ISSUE-18` (`#47`) `[AMBOS]` | Daniel Silva (`1231046`) | `v1.0-frozen` (`2026-12-30`, *commit* `49d9f0b`; secção 1.4 de desvios criada em `03208f9` e atualizada em `5dc57c2` e `1b7f2b7`) | Base metodológica de métricas, *warm-up*, repetições e ameaças à validade |
| [`Projeto_2/campaigns/common/`](../../../campaigns/common/) (`collect-meta.sh`, `collect-metrics.sh`, `mark-event.sh`, `k6-helpers.js`, `summarize-run.py`) | `ISSUE-18` (`#47`) `[AMBOS]` | Daniel Silva (`1231046`) | `v1.0-frozen` (`2026-12-30`, *commit* `49d9f0b`); cada execução regista o seu em `run-meta.json` | Recolha uniforme de metadados, métricas `k6`, CPU/RAM/réplicas e sumarização |
| [`Projeto_2/infra/environments/`](../../../infra/environments/) | `ISSUE-14` (`#43`) `[ODSOFT]` | Gonçalo Neto (`1260529`) | A do *commit* de cada campanha: `55bc040` (`EXP-PERF-01`), `f503465` (`EXP-ELAST-01`) e `651c6b2` (`EXP-AVAIL-01`). O que mudou entre elas está nos [desvios do protocolo](../../ODSOFT/measurement/measurement-protocol.md#14-desvios-das-campanhas-oficiais) | Ambiente alvo comum (`≥2` réplicas, BD por serviço) para `EXP-PERF-01`, `EXP-ELAST-01` e `EXP-AVAIL-01` |
| [`Projeto_2/campaigns/load/`](../../../campaigns/load/README.md) e `results/` | `ISSUE-25` (`#54`) `[AMBOS]` | Daniel Silva (`1231046`) | Resultados oficiais (`2026-12-31`, `v1.0-frozen`, `n = 3`, *commit* `55bc040`, limpo, arquivados em `78d613f`) e `C-CATALOG`; gráficos (`48512f4`) e correção da contagem de erros das escadas (`b05bd2f`, `5dc57c2`); ensaio preliminar de `2026-12-29` à parte | Evidência de `EXP-PERF-01` (`ARQSOFT 2.4`) |
| [`Projeto_2/infra/scaling/`](../../../infra/scaling/README.md) e [`Projeto_2/campaigns/scaling/`](../../../campaigns/scaling/README.md) | `ISSUE-28` (`#57`) `[ODSOFT]` | Daniel Silva (`1231046`) | Resultados oficiais da `C-SCALE` (`2027-01-01`, `v1.0-frozen`, `n = 3`, *commit* `e911225`, limpo, arquivados em `9cf5712`), com a política `1.0`, calibrada com a `#54`; política `1.1` corrigida e decisões recalculadas sobre os mesmos dados (`2027-01-02`, `1b7f2b7`); ensaio preliminar de `2026-12-29` à parte | Scripts e política de escala usados na `EXP-ELAST-01` (`ARQSOFT 2.4`), que mediu a versão anterior da política, `0.1-provisional` (*commit* `f503465`) |
| Resultados brutos [`Projeto_2/campaigns/elasticity/results/`](../../../campaigns/elasticity/results/20261231-103713_c-elast/campaign-summary.md) | `ISSUE-26` (`#55`) `[AMBOS]` | Gonçalo Neto (`1260529`) | Resultados oficiais (`2026-12-31`, `v1.0-frozen`, `n = 3`, *commit* `f503465`, limpo); execuções preliminares de `2026-12-30` à parte | Evidência de `EXP-ELAST-01` (`ARQSOFT 2.4`), interpretada em [elasticity-experiments](elasticity-experiments.md) |
| Resultados brutos [`Projeto_2/campaigns/availability/results/`](../../../campaigns/availability/results/campaign-summary.md) | `ISSUE-27` (`#56`) `[AMBOS]` | Rafael Brandão (`1220879`) | Resultados oficiais (`2027-01-01`, `v1.0-frozen`, 15 cenários com `n = 2`, *commit* `651c6b2`, limpo); execuções preliminares de `2026-12-28` à parte | Evidência de `EXP-AVAIL-01..03` (`ARQSOFT 2.4`), interpretada em [availability-experiments](availability-experiments.md) |
| Contratos Pact e evidência de falha `ISSUE-12` | `ISSUE-12` (`#41`) `[AMBOS]` | Daniel (coord.), Rafael, Gonçalo | [`cdc-contracts.md`](../../ODSOFT/pipelines/cdc-contracts.md) (CI Jenkins `2026-12-30`: `ae135ab` 51 interações + `5a4deb8` REST → 60 interações; `lms-readers-ci` #2 bloqueado em `fbcbd72`; recusa real `can-i-deploy` em `lms-books-cd` #6, aceite no #8; Broker local `2027-01-02`, `122399b`: 60/60 fora de `[PENDING]`, `can-i-deploy` sem `--ignore` nos 4 serviços e falhas *breaking* de `routingKey` e REST arquivadas) | Evidência de `EXP-COMPAT-01` (`ARQSOFT 2.3`) |

---

## 5. Ligação à Revisão Crítica de ADD (`ISSUE-29`)

Após a execução de cada experiência (`EXP-PERF-01`, `EXP-AVAIL-01..03`, `EXP-ELAST-01`, `EXP-COMPAT-01`), os dados consolidados em `summary.md` alimentam obrigatoriamente a **revisão crítica das decisões ADD** (`ISSUE-29`):
1. Confirmar ou refutar as hipóteses iniciais dos *Technical Memos* (`TM-01..TM-05+`).
2. Explicar divergências observadas com base na arquitetura (não apenas em valores numéricos).
3. Propor ajustes concretos de desenho ou de configuração (ex.: afinação de *connection pools*, intervalo de *polling* do Outbox, políticas de *caching* CQRS ou limiares de *scaling*).
