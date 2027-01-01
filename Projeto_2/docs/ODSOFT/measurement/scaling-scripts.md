# Escalabilidade por Scripts Fundamentada nos Testes de Carga — `C-SCALE` (`ODSOFT 3.5`)

> **Issue:** `ISSUE-28` ([#57](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/57)) · **Cadeira:** ODSOFT (`3.5` — `20/150` de C3, **6%** global)  
> **Autor / Responsável:** Daniel Silva (`1231046`)  
> **Protocolo:** [`measurement-protocol.md`](measurement-protocol.md) (`v1.0-frozen`, `2026-12-30`)  
> **Ligação direta:** [`load-testing-staging.md`](load-testing-staging.md) (`ISSUE-25` / `#54`) · [`environments.md`](../provisioning/environments.md) (`ISSUE-14` / `#43`) · `ISSUE-26` (`#55` — Elasticidade, Gonçalo)  
> **Artefactos executáveis:** [`Projeto_2/infra/scaling/`](../../../infra/scaling/README.md) · [`Projeto_2/campaigns/scaling/`](../../../campaigns/scaling/README.md)  
> **Estado (`2027-01-01`):** 🟡 **Política calibrada (`1.0`), campanha oficial por correr.** Os limiares foram confirmados com os [números oficiais da `#54`](load-testing-staging.md#4-ligação-direta-à-issue-28-57--escalabilidade-por-scripts-odsoft-35), e a campanha de elasticidade da `#55` acrescentou três regras (secção 2.1). As 6 fases da `C-SCALE` já correram no Staging local com uma repetição (secção 4.1).

---

## 1. Objetivo, Âmbito e Ligação à `ISSUE-25` (`#54`)

A rubrica **`ODSOFT 3.5`** exige uma decisão de escalabilidade **diretamente ligada aos números dos testes de carga em *Staging***, implementada através de scripts versionados, com registo do número de réplicas **antes e depois** e validação quantitativa através de uma **nova medição de carga**.

Para respeitar o orçamento de hardware (`ODSOFT NFR 2`) — um ambiente completo `lms-staging` ocupa cerca de `4,5 GB` (`300–550 MB` por JVM, conforme [`environments.md`](../provisioning/environments.md)) num *host* de `7,6–8 GB` — a solução adota **scaling horizontal seletivo**: apenas os serviços *stateless* identificados como gargalo são escalados (no ensaio da secção 4.1, o `authnusers`), mantendo os restantes serviços e a camada *stateful* intactos.

---

## 2. Política Declarativa e Justificação dos Parâmetros (`policy.json`)

Os parâmetros residem em [`infra/scaling/policy.json`](../../../infra/scaling/policy.json) (`policy_version: 1.0`; `Y` e limites fechados na [`#31`](evaluation-scenarios.md)):

| Parâmetro | `scale_up` (OR) | `scale_down` (AND) | Justificação Operacional |
|---|---|---|---|
| **Latência `p95` (`M1`)** | `> 300 ms` | `< 180 ms` | Banda morta de `120 ms` (histerese) evita *flapping* perto do SLA nominal. |
| **CPU média do serviço (`M5`)** | `> 70%` | `< 30%` | Saturação acima de `70%` deixa margem reduzida para GC/picos; descida só abaixo de `30%`. |
| **Taxa de erro (`M3`)** | `> 1,0%` | `<= 0,2%` | Qualquer degradação acima do limiar de *Staging* dispara reforço; descida exige estabilidade. |
| **`dropped_iterations` (`k6`)** | `> 0` | `== 0` | Se o *k6* não consegue lançar pedidos, o sistema ou gerador está saturado. |
| **`step`** | `+2` | `-2` | `C-SCALE` compara `2 → 4` réplicas. O `--step` sobrepõe-se à política, por exemplo para a `C-ELAST` (`#55`) ensaiar passos de 1. |
| **`cooldown_s`** | `60 s`, desde que as réplicas ficam prontas | `120 s`, desde a decisão | *Scale-down* mais conservador que *scale-up* para absorver picos curtos consecutivos. O ponto de partida é o `cooldown_from` (secção 3). |
| **`consecutive_breaches`** | `2` amostras | `3` amostras | Usado pelo `autoscale-loop.sh` para filtrar ruído transitório. Contam também durante o `cooldown`, sem agir (secção 3). |
| **CPU média do *host*** | só sobe com `<= 75%` | — | Num só nó, réplicas novas num *host* cheio tiram CPU às que já lá estão (secção 2.1). |
| **`max_extra_replicas`** | `2` acima do mínimo, somadas por todos os serviços (`1` em `development`) | — | Só cabe um serviço de cada vez no máximo num *host* de 8 GB. |

### Salvaguardas arquiteturais obrigatórias

- **Serviços *stateful* proibidos:** `postgres-books`, `postgres-users`, `postgres-readers`, `postgres-lendings`, `mongo-books` e `rabbitmq` têm `replicas: 1` fixo em [`stack.yml`](../../../infra/environments/stack.yml). Qualquer tentativa de escala é rejeitada com `exit 2`.
- **`min_replicas = 2` em `staging`/`production`:** garante que o *scale-down* nunca viola o requisito funcional `ODSOFT §1.4.2` (`≥2` instâncias concorrentes).
- **`max_replicas = 4` em `staging`/`production`:** evita OOM num nó único (`~4,5 GB` base + até `2 × 640 MB = 1,28 GB` adicionais para o serviço escalado → `~5,8 GB` no pior caso). O `max_extra_replicas` garante que esse pior caso é um só serviço. O `scale-service.sh` também o aplica, com as réplicas lidas do Swarm, para valer num pedido manual.

### 2.1 De onde vem cada valor

**Os limiares da versão provisória foram confirmados pela carga oficial da `#54`, sem alterações:**

| Regra | O que a `#54` mediu no `authnusers` | Conclusão |
|---|---|---|
| Subir com CPU > 70 % | 62 % a 100 req/s e 92 % a 140, com o `p95` ainda em 148 e 268 ms | Avisa **antes** de a latência passar o limite. É a regra que deve mandar |
| Subir com `p95` > 300 ms | 268 ms a 140 req/s, 1057 ms a 180 | É o limite do critério nominal. Chega tarde, serve de segunda linha |
| Descer com CPU < 30 % | 32,5 % a 60 req/s com 2 réplicas; cerca de 16 % com 4 (estimativa) | Com 4 réplicas desce, e de volta a 2 fica longe dos 70 %: não oscila |
| Serviço por omissão | O único com CPU relevante é o `authnusers` | `default_target_service` passou de `books-query` para `authnusers` |

Aplicada às três execuções oficiais de pico da `#54`, a política `1.0` decide `hold`: a 60 req/s, duas réplicas chegam.

**As três regras novas vêm da campanha oficial da [`#55`](elasticity-campaign.md),** que mediu a versão `0.1-provisional`:

- **Folga no *host*.** Cada réplica pode gastar 1 CPU, e o *host* tem 8 lógicas: um passo de 2 réplicas pode pedir mais 25 pontos. Com mais de 75 % ocupados, não cabem.
- **Limite global.** Era a melhoria prevista na secção 5.3. Se o gargalo precisar de reforço e outro serviço tiver réplicas a mais, a política retira primeiro essas; sem isso, o gargalo ficava à espera de um lugar que ninguém libertava.
- **`cooldown` da descida contado desde a decisão.** Contado desde que as réplicas ficam prontas, somava à descida os 66 a 161 s do arranque.

**O que a política `1.0` decidiria com os dados gravados na `#55`** (cálculo sobre os CSV, não é uma medição):

| | r1 | r2 | r3 |
|---|---:|---:|---:|
| CPU do *host* na confirmação da subida (média de 30 s) | 63,2 % | 76,4 % | 75,2 % |
| Decisão da `1.0` | sobe | recusa | recusa |
| CPU do *host* na 2.ª metade do pico, depois de ter escalado | 85 % | 99 % | 99 % |
| Descida medida, com a `0.1` | 89 s | 164 s | 131 s |
| Descida com a `1.0`, se tivesse escalado | 45 s | 87 s | 86 s |

Recusaria as duas subidas que levaram o *host* à saturação. A r3 passa o limite por 0,2 pontos, por isso estes três casos não o provam: o valor vem do cálculo acima.

**Consequência a aceitar:** neste portátil, com o `k6` na mesma máquina, a política vai recusar muitas subidas. A `140 req/s`, a única medição feita com 2 réplicas tinha o *host* a 82 % (secção 4.1). É a resposta certa num nó sem folga: a solução é mais uma máquina, e não mais réplicas. Sem registo da CPU do *host*, a política decide como antes e deixa um aviso na decisão.

---

## 3. Arquitetura dos Scripts e Fluxo `C-SCALE`

```mermaid
flowchart TD
    L["ISSUE-25 (#54)\nsummary.json + operations-summary.json"] --> E["evaluate-scaling.py\n(policy.json: OR up / AND down / cooldown)"]
    M["collect-metrics.sh\ncontainer-metrics.csv (janela 30s)"] --> E
    E -->|"scaling-decision.json"| S["scale-service.sh\n(valida allow-list & min/max)"]
    S -->|"docker service scale + wait_ready"| SW["Docker Swarm\n(lms-staging / lms-production)"]
    SW --> P["replica-probe.sh\n(valida cada réplica nova)"]
    P --> R["run-load.sh (#54)\nNova medição sob a mesma carga"]
    R --> C["summarize-run.py\n(--baseline vs --candidate)"]
    C --> D["scale-down (4 -> 2) +\nverify.sh"]
```

| Script | Responsabilidade | Ponte de Reutilização |
|---|---|---|
| [`evaluate-scaling.py`](../../../infra/scaling/evaluate-scaling.py) | Avalia métricas agregadas (`n = 3`, mediana) ou janela deslizante CSV, seleciona o serviço (`--service auto`: o gargalo ou, sem nada a reforçar, um serviço com réplicas a mais) e produz JSON/Markdown auditáveis. | `ISSUE-25` e `ISSUE-26` |
| [`scale-service.sh`](../../../infra/scaling/scale-service.sh) | Aplica o *scaling* em Swarm reutilizando [`lib.sh`](../../../infra/environments/lib.sh), mede `T_scale_up`/`T_scale_down` (`M8`) e regista eventos via [`mark-event.sh`](../../../campaigns/common/mark-event.sh). | Local e [`remote.sh`](../../../infra/environments/remote.sh) (`#45`) |
| [`autoscale-loop.sh`](../../../infra/scaling/autoscale-loop.sh) | Avalia periodicamente `container-metrics.csv`, exige `consecutive_breaches` e respeita `cooldown_s` antes de invocar `scale-service.sh`. | `ISSUE-26` (`#55` — Gonçalo) |
| [`run-scaling-campaign.sh`](../../../campaigns/scaling/run-scaling-campaign.sh) | Orquestra as 6 fases completas de `C-SCALE` (baseline → decisão → scale-up → medição pós-scaling → comparação → scale-down + `verify.sh`). | `ODSOFT 3.5` |

**Amostras durante o `cooldown`.** Até `2026-12-30` o laço recomeçava a contagem em cada avaliação feita em `cooldown`, e a descida esperava os 120 s mais três amostras. Agora essas amostras contam, mas a escala só muda depois do `cooldown`. Uma amostra dentro da banda morta continua a pôr a contagem a zero. Aplicada às decisões gravadas na [campanha da `#55`](elasticity-campaign.md), a regra nova desce 21 s e 22 s mais cedo, sobe no mesmo instante e não muda nada nas execuções `hold`. **Confirmado na campanha oficial de `2026-12-31`:** a ordem de descer saiu na primeira avaliação depois do `cooldown` nas três repetições. A descida demorou 89, 164 e 131 s, porque o `cooldown` só começava quando as réplicas novas ficavam prontas ([proposta](elasticity-campaign.md#32-a-descida-depende-da-subida)).

**Início do `cooldown` (política `1.0`).** Na descida conta desde a decisão; as 3 amostras seguidas mantêm-se e protegem contra a oscilação. Na subida continua a contar desde que as réplicas ficam prontas, para o CPU do arranque não pedir ainda mais réplicas.

**CPU do *host*.** O [`host_cpu.py`](../../../campaigns/elasticity/host_cpu.py) grava `host-cpu.csv` ao lado do `container-metrics.csv`, nas campanhas `C-ELAST` e `C-SCALE`, e o avaliador usa-o sem configuração. Uma subida recusada não conta para as amostras seguidas.

---

## 4. Resultados (`C-SCALE`)

### 4.1 Execuções preliminares (`v0.11-pre-freeze`, `n = 1`, `2026-12-29`)

Staging em Swarm local, no *commit* `4cda0cc`, num portátil com 4 núcleos físicos (8 lógicos) partilhados entre o sistema e o `k6`. Com uma só repetição, estes números validam os scripts e orientam a campanha oficial; não servem de conclusão.

**A decisão depende da carga.** O serviço foi escolhido pela política (`--service auto`), não à mão:

| Carga | Gargalo | CPU méd. | `p95` | Decisão | Evidência |
|---|---|---:|---:|---|---|
| `60 req/s` (pico do protocolo) | `authnusers` | 30,93% | 112,68 ms | `hold` | [decisão](../../../campaigns/scaling/results/20261229-215111_c-scale_staging/scaling-decision.md) |
| `140 req/s` | `authnusers` | 88,67% | 333,18 ms | `scale_up` `2 → 4` | [decisão](../../../campaigns/scaling/results/20261229-220140_c-scale_staging/scaling-decision.md) |

Ao pico provisório de `60 req/s`, duas réplicas chegam e a campanha termina sem escalar. A taxa de `140 req/s` foi escolhida por três ensaios exploratórios de `45 s`, para exercitar o *scale-up*; não substitui o pico de `60 req/s` fixado na `#31`. O gargalo é o `authnusers`, porque o *login* calcula bcrypt, e não o `books-query`, que recebe a maior parte dos pedidos.

**Antes e depois, a `140 req/s`** ([comparação](../../../campaigns/scaling/results/20261229-220140_c-scale_staging/compare-before-after-scaling.md)):

| Configuração | `authnusers` | `T_scale` (s) | Débito (req/s) | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erro `%` | CPU méd. por réplica `%` | RAM méd. por réplica (MiB) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Baseline | `2` | — | 137,42 | 10,89 | 333,18 | 1545,69 | 0,00 | 88,67 | 378,39 |
| Pós-scaling | `2 → 4` | 61 | 139,10 | 25,56 | 449,00 | 1109,58 | 0,00 | 62,29 | 347,30 |
| Retorno | `4 → 2` | 10 | — | — | — | — | — | — | — |

`T_scale` conta desde o comando até às réplicas saudáveis; não inclui a deteção do limiar, que o `M8` do protocolo também conta. As réplicas passaram na `replica-probe.sh` nos dois sentidos e o `verify.sh` final passou.

**Escalar aliviou o gargalo, mas não melhorou o `p95` global.** O `p95` do *login* desceu de 2236 para 1545 ms, enquanto o de `GET /api/books/{isbn}` subiu de 47 para 157 ms sem que o `books-query` tivesse mudado.

Para testar se a causa era a falta de CPU no *host*, repetiu-se a medição com a ordem invertida, `90 s` de *warm-up* a `100 req/s` nas duas configurações e registo da CPU do Windows ([evidência](../../../campaigns/scaling/results/20261229-221145_c-scale_staging_inverted-order-check/), sem as séries temporais do `k6`). O *warm-up* é diferente, por isso não se junta à tabela anterior:

| Ordem invertida, `140 req/s` | `4` réplicas (1.ª) | `2` réplicas (2.ª) |
|---|---:|---:|
| Débito (req/s) | 138,93 | 120,42 |
| `p95` global (ms) | 1094,81 | 8343,21 |
| `p95` do *login* (ms) | 4951 | 20790 |
| `p95` de `GET /api/books/{isbn}` (ms) | 534 | 75 |
| Erros (%) | 0,00 | 0,10 |
| CPU média do *host* (%) | 94 | 82 |

O que se repetiu nas duas ordens:

- **O *login* melhora com 4 réplicas** e a CPU por réplica desce.
- **As leituras pioram com 4 réplicas.** Com o *host* a 94% de CPU, é coerente com contenção: as réplicas novas tiram CPU aos vizinhos.

O que **não** se repetiu foi o `p95` global: 4 réplicas perderam numa ordem e ganharam na outra. A mesma configuração de 2 réplicas deu 333 ms e 8343 ms. A `140 req/s` o serviço está no limite da saturação, e a velocidade do processador desceu ao longo do ensaio, de cerca de 100% da frequência base no início para cerca de 85% no fim. Este *host* não permite, por isso, quantificar o ganho.

**Consequências para a campanha oficial:** correr num *host* com folga de CPU e, se possível, com o `k6` noutra máquina (`#45`); alternar a ordem das configurações entre repetições; começar a `60 req/s` e, se a política não escalar, usar a menor taxa que ultrapassa um limiar, como o protocolo fixa.

**Defeito encontrado sob saturação:** as 17 respostas com erro na medição de 2 réplicas foram *logins* com credenciais válidas que receberam `401` ao fim de `30 s`. Os registos do serviço mostram o *pool* HikariCP esgotado nesse período, e o [`AuthApi`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/auth/api/AuthApi.java) convertia qualquer `AuthenticationException` em `401`, incluindo falhas internas. A disponibilidade `M4` ficou em 100%, porque só conta `5xx` e falhas de transporte; a `M4u` detetou-o (99,90%). Corrigido depois destas medições: quando as credenciais não chegam a ser verificadas, o *login* responde `503` ([`LoginStatusTest`](../../../services/lms-authnusers/src/test/java/pt/psoft/g1/psoftg1/auth/api/LoginStatusTest.java)), confirmado no Staging com a `postgres-users` parada. A espera de `30 s` por uma ligação mantém-se.

### 4.2 Execuções oficiais (`v1.0-frozen`) — *por correr*

1. **60 req/s:** registar a decisão, que se espera `hold`.
2. **140 req/s,** a menor taxa da escada da `#54` que passa um limiar: 3 repetições com 2 réplicas, decisão, escala e 3 repetições com 4.
3. Se a política recusar a subida por falta de folga no *host*, a recusa fica em `scaling-decision.json` e a nova medição faz-se com `--target-replicas 4`. Mede-se assim o efeito de escalar contra a recomendação, que é a forma de a pôr à prova.

| Métrica | Baseline (`2` répl., med. mín–máx) | Pós-scaling (`4` répl., med. mín–máx) | Variação `%` | Leitura (`summarize-run.py`) |
|---|---:|---:|---:|---|
| Débito (`M2`, req/s) | *pendente* | *pendente* | *pendente* | *pendente* |
| Latência `p50` (`M1`, ms) | *pendente* | *pendente* | *pendente* | *pendente* |
| Latência `p95` (`M1`, ms) | *pendente* | *pendente* | *pendente* | *pendente* |
| Latência `p99` (`M1`, ms) | *pendente* | *pendente* | *pendente* | *pendente* |
| Taxa de erro (`M3`, %) | *pendente* | *pendente* | *pendente* | *pendente* |
| Disponibilidade útil (`M4u`, %) | *pendente* | *pendente* | *pendente* | *pendente* |

---

## 5. Análise Crítica, Alternativas e Limites (Nível 5)

### 5.1 Comparação de alternativas

| Alternativa | Prós | Contras | Porque foi (ou não) escolhida |
|---|---|---|---|
| **Scripts Swarm + política declarativa (`infra/scaling/`)** | Leve (zero agentes extra), auditável em Git, compatível com `docker stack` (`#43`) e `remote.sh` (`#45`), reproduzível e testável offline. | Não substitui um controlador nativo de cluster (precisa de laço externo para elasticidade contínua). | **Escolhida:** alinhada com `ASR-ELAST` / `NFR 2` e com o stack adotado na `#43`. |
| **Kubernetes HPA + Metrics Server** | Elasticidade nativa declarativa, suporte a *custom metrics* e múltiplos nós. | Overhead elevado de RAM/CPU incompatível com a máquina do grupo (~7,6 GB); fora do âmbito de `#43`. | Rejeitada (justificado em [`environments.md`](../provisioning/environments.md#5-decisões)). |
| **Scaling manual / agendado (*cron*)** | Simplicidade máxima para picos previsíveis (ex.: horário laboral). | Não reage a picos inesperados nem vincula decisões às medições reais de carga. | Rejeitada para `3.5`, que exige ligação às métricas. |
| **Scaling vertical (mais CPU/RAM por réplica)** | Evita overhead de mais JVMs e de conexões HikariCP adicionais. | Exige reinício do contentor (risco de indisponibilidade), tem teto físico rápido e não aumenta tolerância a falhas. | Complementar apenas se o gargalo for memória/heap de uma JVM específica. |

### 5.2 Efeitos adversos e limites conhecidos

1. **Saturação a jusante (BD e broker únicos):** escalar `books-query` (`2 → 4`) multiplica o número de conexões ao **MongoDB** único (`mongo-books`) e de consumidores **RabbitMQ**. De igual modo, escalar `books-command`/`authnusers`/`readers`/`lendings` amplifica *pools* **HikariCP** sobre uma única instância PostgreSQL. Passado um certo ponto, novas réplicas pioram a contenção em vez de melhorar o `p95`.
2. **Contenção num único nó Swarm:** em *single-node* (Docker Desktop ou VM única `#45`), todas as réplicas e o gerador `k6` competem pelos mesmos núcleos físicos. Um aumento de `2 → 4` réplicas com `1.0 CPU` de limite cada pode atrasar os serviços vizinhos, como se observou na secção 4.1.
3. **Tempo de arranque da JVM e *readiness*:** novas réplicas Spring Boot demoram dezenas de segundos até passarem `/actuator/health/readiness` (ver [`remote-and-rollback.md`](../provisioning/remote-and-rollback.md)). Picos muito curtos (`< 30 s`) podem terminar antes de as novas réplicas receberem tráfego.
4. **Refresh do Traefik (`5 s`):** após a réplica ficar saudável, `--providers.swarm.refreshseconds=5` adiciona até `5 s` de latência até entrar efetivamente no *load balancer*.
5. **Invariante de memória no *scale-up*:** escalar vários serviços em simultâneo excede rapidamente a RAM disponível e pode provocar OOM nos serviços vizinhos. Por isso a política limita cada serviço (`max_replicas`) e o conjunto (`max_extra_replicas`).
6. **O limite de CPU do *host* depende da máquina:** os 75 % valem para 8 CPU lógicas e um passo de 2 réplicas. Noutro *host*, é preciso refazer o cálculo.

### 5.3 Melhorias

**Feitas na política `1.0`:** limiares confirmados com a `#54`, limite global de réplicas, condição de CPU livre no *host* e `cooldown` da descida contado desde a decisão.

**Propostas:**

- **Calcular o limite de CPU do *host*** a partir do número de CPU, do passo e do limite por réplica, em vez de o fixar na política.
- **Métrica por operação como gatilho:** avaliar também o `operations-summary.json` (ex.: `p95` do *login*), porque o `p95` global mistura operações que reagem ao contrário (secção 4.1).
- **Passo de 1 réplica:** metade do CPU gasto em arranques simultâneos, e mais hipóteses de caber num *host* com pouca folga. Já é possível com `--step 1`; falta medir.
- **Pool de conexões consciente de réplicas:** limitar `spring.datasource.hikari.maximum-pool-size` quando `max_replicas` aumenta, evitando exaustão de `max_connections` no PostgreSQL.
