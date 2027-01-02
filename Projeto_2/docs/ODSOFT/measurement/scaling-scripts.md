# Escalabilidade por Scripts Fundamentada nos Testes de Carga — `C-SCALE` (`ODSOFT 3.5`)

> **Issue:** `ISSUE-28` ([#57](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/57)) · **Cadeira:** ODSOFT (`3.5` — `20/150` de C3, **6%** global)  
> **Autor / Responsável:** Daniel Silva (`1231046`)  
> **Protocolo:** [`measurement-protocol.md`](measurement-protocol.md) (`v1.0-frozen`, `2026-12-30`)  
> **Ligação direta:** [`load-testing-staging.md`](load-testing-staging.md) (`ISSUE-25` / `#54`) · [`environments.md`](../provisioning/environments.md) (`ISSUE-14` / `#43`) · `ISSUE-26` (`#55` — Elasticidade, Gonçalo)  
> **Artefactos executáveis:** [`Projeto_2/infra/scaling/`](../../../infra/scaling/README.md) · [`Projeto_2/campaigns/scaling/`](../../../campaigns/scaling/README.md)  
> **Estado (`2027-01-02`):** 🟢 **Campanha oficial feita** com 3 repetições e a `v1.0-frozen` (secção 4.2). A 60 req/s, 2 réplicas chegam. A 140 req/s, passar de 2 para 4 baixou o `p95` de 25,3 s para 0,9 s e acabou com os erros. **A política `1.0` acertou no serviço, mas recusou essa subida.** A `1.1` corrige a regra e, sobre os mesmos dados, decide `2 → 4` (secção 4.3).

---

## 1. Objetivo, Âmbito e Ligação à `ISSUE-25` (`#54`)

O critério **`ODSOFT 3.5`** exige uma decisão de escalabilidade **diretamente ligada aos números dos testes de carga em *Staging***, implementada através de scripts versionados, com registo do número de réplicas **antes e depois** e validação quantitativa através de uma **nova medição de carga**.

Para respeitar o orçamento de hardware (`ODSOFT NFR 2`) — um ambiente completo `lms-staging` ocupa cerca de `4,5 GB` (`300–550 MB` por JVM, conforme [`environments.md`](../provisioning/environments.md)) numa máquina que dá cerca de `7,6 GB` ao Docker ([`#55`](elasticity-campaign.md#1-desenho)) — a solução adota **scaling horizontal seletivo**: apenas os serviços *stateless* identificados como gargalo são escalados (nas secções 4.1 e 4.2, o `authnusers`), mantendo os restantes serviços e a camada *stateful* intactos.

---

## 2. Política Declarativa e Justificação dos Parâmetros (`policy.json`)

Os parâmetros residem em [`infra/scaling/policy.json`](../../../infra/scaling/policy.json) (`policy_version: 1.1`; `Y` e limites fechados na [`#31`](evaluation-scenarios.md)):

| Parâmetro | `scale_up` (OR) | `scale_down` (AND) | Justificação Operacional |
|---|---|---|---|
| **Latência `p95` (`M1`)** | `> 300 ms` | `< 180 ms` | Banda morta de `120 ms` (histerese) evita *flapping* perto do SLA nominal. |
| **CPU média do serviço (`M5`)** | `> 70%` | `< 30%` | Saturação acima de `70%` deixa margem reduzida para GC/picos; descida só abaixo de `30%`. |
| **Taxa de erro (`M3`)** | `> 1,0%` | `<= 0,2%` | Qualquer degradação acima do limiar de *Staging* dispara reforço; descida exige estabilidade. |
| **`dropped_iterations` (`k6`)** | `> 0` | `== 0` | Se o *k6* não consegue lançar pedidos, o sistema ou gerador está saturado. |
| **`step`** | `+2` | `-2` | `C-SCALE` compara `2 → 4` réplicas. O `--step` sobrepõe-se à política, por exemplo para a `C-ELAST` (`#55`) ensaiar passos de 1. |
| **`cooldown_s`** | `60 s`, desde que as réplicas ficam prontas | `120 s`, desde a decisão | *Scale-down* mais conservador que *scale-up* para absorver picos curtos consecutivos. O ponto de partida é o `cooldown_from` (secção 3). |
| **`consecutive_breaches`** | `2` amostras | `3` amostras | Usado pelo `autoscale-loop.sh` para filtrar ruído transitório. Contam também durante o `cooldown`, sem agir (secção 3). |
| **CPU média do *host*** | `<= 75%`, só no laço automático (`host_cpu_modes`) | — | Num só nó, réplicas que arrancam a meio do pico tiram CPU às que já lá estão (secção 2.1). Numa decisão planeada só gera um aviso (secção 4.3). |
| **`max_extra_replicas`** | `2` acima do mínimo, somadas por todos os serviços (`1` em `development`) | — | Só cabe um serviço de cada vez no máximo com cerca de 8 GB para o Docker. |
| **`max_sample_age_s`** | `30 s` | `30 s` | No laço, com a última amostra mais antiga do que isto, não decide nada: o coletor pode ter parado. |

### Salvaguardas arquiteturais obrigatórias

- **Serviços *stateful* proibidos:** `postgres-books`, `postgres-users`, `postgres-readers`, `postgres-lendings`, `mongo-books` e `rabbitmq` têm `replicas: 1` fixo em [`stack.yml`](../../../infra/environments/stack.yml). Qualquer tentativa de escala é rejeitada com `exit 2`.
- **`min_replicas = 2` em `staging`/`production`:** garante que o *scale-down* nunca viola o requisito funcional `ODSOFT §1.4.2` (`≥2` instâncias concorrentes).
- **`max_replicas = 4` em `staging`/`production`:** evita OOM num nó único (`~4,5 GB` base + até `2 × 640 MB = 1,28 GB` adicionais para o serviço escalado → `~5,8 GB` no pior caso). O `max_extra_replicas` garante que esse pior caso é um só serviço. O `scale-service.sh` também o aplica, com as réplicas lidas do Swarm, para valer num pedido manual.

### 2.1 De onde vem cada valor

**Os limiares da versão provisória mantêm-se, à luz da carga da `#54`.** Só os valores a 60 req/s são oficiais (`n = 3`). Os de 100, 140 e 180 vêm da [escada exploratória](load-testing-staging.md#4-ligação-direta-à-issue-28-57--escalabilidade-por-scripts-odsoft-35), com uma repetição e patamares de 45 s:

| Regra | O que a `#54` mediu no `authnusers` | Conclusão |
|---|---|---|
| Subir com CPU > 70 % | 62 % a 100 req/s e 92 % a 140, com o `p95` ainda em 148 e 268 ms | Nesta escada avisa **antes** de a latência passar o limite. É a regra que deve mandar |
| Subir com `p95` > 300 ms | 268 ms a 140 req/s, 1057 ms a 180 | É o limite do critério nominal. Chega tarde, serve de segunda linha |
| Descer com CPU < 30 % | 32,5 % a 60 req/s com 2 réplicas; cerca de 16 % com 4 (estimativa) | Com 4 réplicas desce, e de volta a 2 fica longe dos 70 %: não oscila |
| Serviço por omissão | O único com CPU relevante é o `authnusers` | `default_target_service` passou de `books-query` para `authnusers` |

**O avanço da CPU sobre a latência depende da velocidade da máquina.** Nas duas escadas repetidas com o portátil mais lento, os dois limiares foram ultrapassados no mesmo patamar, a 100 req/s. Na campanha oficial da secção 4.2, 140 req/s já deram 25,3 s, e não 268 ms.

Os outros valores são escolhas operacionais, sem medição própria: descer com `p95` < 180 ms, os limites de erros e de pedidos por lançar, os `cooldowns` e o número de amostras.

Aplicadas às três execuções oficiais de pico da `#54`, as políticas `1.0` e `1.1` decidem `hold`: a 60 req/s, duas réplicas chegam.

**As três regras acrescentadas na `1.0` vêm da campanha oficial da [`#55`](elasticity-campaign.md),** que mediu a versão `0.1-provisional`:

- **Folga no *host*.** Cada réplica pode gastar 1 CPU, e o *host* tem 8 lógicas: um passo de 2 réplicas pode pedir mais 25 pontos. Com mais de 75 % ocupados, não cabem.
- **Limite global.** Era a melhoria prevista na secção 5.3. Se o gargalo precisar de reforço e outro serviço tiver réplicas a mais, a política retira primeiro essas; sem isso, o gargalo ficava à espera de um lugar que ninguém libertava.
- **`cooldown` da descida contado desde a decisão.** Contado desde que as réplicas ficam prontas, somava à descida os 66 a 161 s do arranque.

**O que a política decidiria com os dados gravados na `#55`** (cálculo sobre os CSV, não é uma medição). No laço, a `1.0` e a `1.1` dão o mesmo:

| | r1 | r2 | r3 |
|---|---:|---:|---:|
| CPU do *host* na confirmação da subida (média de 30 s) | 63,2 % | 76,4 % | 75,2 % |
| Decisão | sobe | recusa | recusa |
| CPU do *host* na 2.ª metade do pico, depois de ter escalado | 85 % | 99 % | 99 % |
| Descida medida, com a `0.1` | 89 s | 164 s | 131 s |
| Descida com o novo `cooldown`, se tivesse escalado | 47 s | 90 s | 89 s |

Recusaria as duas subidas que levaram o *host* à saturação. A r3 passa o limite por 0,2 pontos, por isso estes três casos não o provam: o valor vem do cálculo acima.

**O risco desta regra** é recusar uma subida útil. A campanha oficial mostrou que isso acontece quando a escala é feita antes da carga, e por isso a `1.1` só a aplica no laço ([secção 4.3](#43-a-regra-da-cpu-do-host-falhou)). Aí, sem registo da CPU do *host*, a política decide sem a regra e deixa um aviso.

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

**Início do `cooldown` (desde a política `1.0`).** Na descida conta desde a decisão; as 3 amostras seguidas mantêm-se e protegem contra a oscilação. Na subida continua a contar desde que as réplicas ficam prontas, para o CPU do arranque não pedir ainda mais réplicas.

**CPU do *host*.** O [`host_cpu.py`](../../../campaigns/elasticity/host_cpu.py) grava `host-cpu.csv` ao lado do `container-metrics.csv`, nas campanhas `C-ELAST` e `C-SCALE`, e o avaliador usa-o sem configuração. Uma subida recusada não conta para as amostras seguidas.

**Falhas do próprio laço (`2027-01-02`).** Se o `scale-service.sh` falhar, o laço já não termina: regista a falha, espera pelo `cooldown`, volta a avaliar e no fim sai com erro. Se o coletor parar, deixa de decidir sobre a última janela gravada. As duas correções têm testes automáticos, mas ainda não correram em Swarm. Nas execuções da `#55` a última amostra tinha no máximo 1,9 s, por isso nenhuma decisão seria outra.

---

## 4. Resultados (`C-SCALE`)

### 4.1 Execuções preliminares (`v0.11-pre-freeze`, `n = 1`, `2026-12-29`)

Staging em Swarm local, no *commit* `4cda0cc`, num portátil com 4 núcleos físicos (8 lógicos) partilhados entre o sistema e o `k6`. Com uma só repetição, estes números validam os scripts e orientam a campanha oficial; não servem de conclusão.

**A decisão depende da carga.** O serviço foi escolhido pela política (`--service auto`), não à mão:

| Carga | Gargalo | CPU méd. | `p95` | Decisão | Evidência |
|---|---|---:|---:|---|---|
| `60 req/s` (pico do protocolo) | `authnusers` | 30,93% | 112,68 ms | `hold` | [decisão](../../../campaigns/scaling/results/20261229-215111_c-scale_staging/scaling-decision.md) |
| `140 req/s` | `authnusers` | 88,67% | 333,18 ms | `scale_up` `2 → 4` | [decisão](../../../campaigns/scaling/results/20261229-220140_c-scale_staging/scaling-decision.md) |

Ao pico provisório de `60 req/s`, duas réplicas chegam e a campanha termina sem escalar. A taxa de `140 req/s` foi escolhida por três ensaios exploratórios de `45 s`, que não foram arquivados, para exercitar o *scale-up*; não substitui o pico de `60 req/s` fixado na `#31`. O gargalo é o `authnusers`, porque o *login* calcula bcrypt, e não o `books-query`, que recebe a maior parte dos pedidos.

**Antes e depois, a `140 req/s`** ([comparação](../../../campaigns/scaling/results/20261229-220140_c-scale_staging/compare-before-after-scaling.md)):

| Configuração | `authnusers` | `T_scale` (s) | Débito (req/s) | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erro `%` | CPU méd. por réplica `%` | RAM méd. por réplica (MiB) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Baseline | `2` | — | 137,42 | 10,89 | 333,18 | 1545,69 | 0,00 | 88,67 | 378,39 |
| Pós-scaling | `2 → 4` | 61 | 139,10 | 25,56 | 449,00 | 1109,58 | 0,00 | 62,29 | 347,30 |
| Retorno | `4 → 2` | 10 | — | — | — | — | — | — | — |

`T_scale` conta desde o comando até às réplicas saudáveis; não inclui a deteção do limiar, que o `M8` do protocolo também conta. As réplicas passaram na `replica-probe.sh` nos dois sentidos e o `verify.sh` final passou (a saída deste não foi arquivada).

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

**Defeito encontrado sob saturação:** as 17 respostas com erro na medição de 2 réplicas foram *logins* com credenciais válidas que receberam `401` ao fim de `30 s`. Os registos do serviço, que não foram arquivados, mostravam o *pool* HikariCP esgotado nesse período, e o [`AuthApi`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/auth/api/AuthApi.java) convertia qualquer `AuthenticationException` em `401`, incluindo falhas internas. A disponibilidade `M4` ficou em 100%, porque só conta `5xx` e falhas de transporte; a `M4u` detetou-o (99,90%). Corrigido depois destas medições: quando as credenciais não chegam a ser verificadas, o *login* responde `503` ([`LoginStatusTest`](../../../services/lms-authnusers/src/test/java/pt/psoft/g1/psoftg1/auth/api/LoginStatusTest.java)). O mesmo foi observado no Staging com a `postgres-users` parada, sem registo arquivado; a prova é o teste. A espera de `30 s` por uma ligação mantém-se.

### 4.2 Execuções oficiais (`v1.0-frozen`, `n = 3`, `2027-01-01`)

Staging em Swarm local, *commit* `e911225`, sem alterações por gravar, com a política `1.0`. As imagens dos serviços são as mesmas da carga oficial da `#54`. O `k6` correu na mesma máquina.

**Decisões:**

| Carga | Gargalo | CPU méd. | `p95` | CPU do *host* | Decisão | Evidência |
|---|---|---:|---:|---:|---|---|
| `60 req/s` (pico; dados oficiais da `#54`) | `authnusers` | 32,5 % | 117 ms | sem registo | `hold`: 2 réplicas chegam | [decisão](../../../campaigns/scaling/results/20270101-182422_c-scale_staging/scaling-decision.md) |
| `140 req/s` | `authnusers` | 99,9 % | 25,3 s | 92,1 % | `hold`: passa os quatro limiares, mas a subida é recusada por falta de folga no *host* | [decisão](../../../campaigns/scaling/results/20270101-182453_c-scale_staging/scaling-decision.md) |

A escala foi feita na mesma, com `--target-replicas 4`, para pôr a recusa à prova. Por isso o [registo da subida](../../../campaigns/scaling/results/20270101-182453_c-scale_staging/scale-up-result.json) diz `manual`.

**Antes e depois, a 140 req/s** ([comparação](../../../campaigns/scaling/results/20270101-182453_c-scale_staging/compare-before-after-scaling.md)):

| Métrica | Baseline (`2` répl., med. mín–máx) | Pós-scaling (`4` répl., med. mín–máx) | Variação | Controlo (`2` répl., no fim, `n = 1`) |
|---|---:|---:|---:|---:|
| Débito (`M2`, req/s) | 110,0 (105,8–110,4) | 138,7 (138,5–138,8) | +26 % | 110,9 |
| Latência `p50` (`M1`, ms) | 67 (29–525) | 65 (63–67) | sobreposto | 29 |
| Latência `p95` (`M1`, ms) | 25 274 (19 856–30 089) | 931 (775–1 128) | −96 % | 17 598 |
| Latência `p99` (`M1`, ms) | 32 457 (31 928–33 813) | 2 916 (2 809–4 272) | −91 % | 31 600 |
| Taxa de erro (`M3`, %) | 1,17 (0,66–2,31) | 0 | −100 % | 0,40 |
| Disponibilidade útil (`M4u`, %) | 98,83 (97,69–99,34) | 100 | +1,2 % | 99,60 |
| Pedidos por lançar | 213 (199–886) | 8 (5–10) | −96 % | 141 |
| `p95` do *login* (s) | 33,1 (32,6–35,2) | 4,0 (3,6–5,4) | −88 % | 32,3 |
| `p95` de `GET /api/books/{isbn}` (ms) | 400 (214–6 105) | 321 (310–366) | sobreposto | 118 |
| CPU por réplica do `authnusers` (%) | 99,9 (95,4–102,1) | 77,4 (74,5–80,8) | −23 % | 100,1 |
| RAM por réplica do `authnusers` (MiB) | 443 (403–463) | 405 (398–407) | −9 % | 485 |
| CPU do *host* (%) | 92,1 (88,5–96,2) | 98,0 (97,8–98,1) | +6 pontos | 91,7 |

**Dispersão (`IQR`, em [`compare-before-after-scaling.json`](../../../campaigns/scaling/results/20270101-182453_c-scale_staging/compare-before-after-scaling.json)):** com 2 réplicas, débito `2,30 req/s`, `p95` `5 116 ms`, `p99` `942 ms` e erros `0,83` pontos; com 4 réplicas, `0,16 req/s`, `177 ms`, `731 ms` e `0`. Com `n = 3`, os extremos da tabela já dão os três valores.

**Tempos:** subida `2 → 4` em 71 s e descida `4 → 2` em 16 s, com as réplicas validadas nos dois sentidos e o `verify.sh` final sem falhas (a saída deste não foi arquivada). Contam desde o comando, sem a deteção, que foi medida na [`#55`](elasticity-campaign.md#31-para-onde-vai-o-tempo-da-subida).

**Quanto custa, e o que acontece a jusante** (medianas das 3 repetições, somando as réplicas de cada serviço):

| | `2` réplicas | `4` réplicas | Variação |
|---|---:|---:|---:|
| CPU do `authnusers`, no total | 200 % | 310 % | +55 % |
| RAM do `authnusers`, no total (MiB) | 886 | 1 620 | +83 % |
| RAM do Staging inteiro (MiB) | 4 629 | 5 401 | +17 % |
| CPU da `postgres-users` | 4,5 % | 5,3 % | sobreposto |
| RAM da `postgres-users` (MiB) | 60 | 102 | +70 % |
| CPU do `rabbitmq` | 23,5 % | 21,4 % | sobreposto |

- **Cada réplica gasta menos, mas o serviço gasta mais:** cerca de 1,1 CPU e 730 MiB a mais enquanto as 4 estiverem ligadas. É o que justifica voltar a 2 depois do pico.
- **A BD e o *broker* não saturaram.** A `postgres-users` ficou perto dos 5 % de CPU nas duas configurações. A memória dela subiu, o que é coerente com as ligações das réplicas novas. Com a BD folgada, a espera por ligações aponta para o *pool* de cada réplica.

**O que se conclui:**

- **Escalar resolveu a saturação.** Os intervalos do débito, do `p95`, do `p99` e dos erros não se tocam. Com 2 réplicas, cada uma estava encostada ao limite de 1 CPU, e todos os erros foram *logins* com `503` ao fim de 30 s à espera de uma ligação à BD.
- **O *login* mudou depois destas medições.** Foram feitas com o `open-in-view` ativo no `lms-authnusers`, em que cada *login* ocupava uma ligação à BD também durante o bcrypt. Desde `2027-01-01` está desligado (`#37`) e a ligação é devolvida antes desse cálculo. O efeito sob carga não foi medido; o custo de CPU do bcrypt é o mesmo.
- **A saturação a 140 req/s não tem um valor estável.** Na escada da `#54`, com as mesmas imagens, o `p95` foi de 268 ms; aqui foi de 25,3 s. A duração não chega para o explicar: nos primeiros 45 s, o tempo de um patamar da escada, já era de 9 a 13 s. A velocidade variável do portátil é a explicação mais provável, mas não foi isolada. Por isso compara-se antes e depois dentro da mesma campanha.
- **Não é efeito da ordem.** As repetições com 2 réplicas correram todas antes, com o sistema acabado de instalar, e foram melhorando. Por isso repetiu-se uma vez com 2 réplicas [no fim](../../../campaigns/scaling/results/20270101-182453_c-scale_staging/control-2r-after/summary.md): voltou a saturar.
- **O aquecimento foi curto para esta carga.** O [comando documentado](../../../campaigns/scaling/README.md#2-medição-antes-e-depois-a-140-reqs) usa o *warm-up* por omissão, de 15 req/s durante 30 s: 11 % da carga, e não os 20 a 30 % que o protocolo sugere. A taxa não fica gravada no `run-meta.json`. Ajuda a explicar a melhoria entre repetições, mas não a saturação: o controlo correu com o sistema já quente.
- **4 réplicas acabam com a falha, mas não cumprem o critério nominal.** O `p95` de 931 ms fica acima dos 300 ms. Esse critério é para 20 req/s, e 140 é mais do que o dobro do pico previsto (60).
- **As leituras pagam uma parte.** No controlo, com 2 réplicas e o sistema quente, `GET /api/books/{isbn}` teve 118 ms; com 4, 321 ms. O *login* deixa de ser travado e disputa a CPU do *host* com o catálogo.

### 4.3 A regra da CPU do *host* falhou

A política `1.0` recusou a subida com o *host* a 92 %. O raciocínio era que, sem 25 pontos livres, as réplicas novas só tirariam CPU às atuais. **A medição desmente-o:** com o *host* a passar de 92 para 98 %, o serviço deixou de falhar. O limite que contava era o de 1 CPU por réplica, e não o da máquina.

**Não contradiz a `#55`; mede outra situação:**

| | `#55` | `#57` |
|---|---|---|
| Quando se escala | A meio do pico, com a fila já formada | Antes da carga |
| Quem paga o arranque das JVM | Os pedidos em curso | Ninguém |
| Tempo de pico com as 4 réplicas prontas | 50 s na r1, 13 s na r3, nenhum na r2 | 120 s, mais o *warm-up* |
| Resultado | Pior do que 2 réplicas | Muito melhor do que 2 réplicas |

A `#55` deixava em aberto se 4 réplicas já quentes serviam melhor do que 2. Servem.

**O que muda na decisão:** a CPU do *host* diz quanto custa arrancar réplicas, e não se vale a pena tê-las. As duas campanhas correspondem aos dois modos do avaliador, e a política `1.1` (`2027-01-02`) trata-os de forma diferente:

| Modo | Quando arrancam as réplicas | CPU do *host* acima de 75 % |
|---|---|---|
| Laço automático (`--metrics-csv`) | A meio do pico, como na `#55` | Recusa, como na `1.0` |
| Decisão planeada (`--run-dir`) | Antes do próximo pico, como aqui | Sobe e deixa um aviso |

**Alternativa rejeitada:** deixar subir sempre que o serviço esteja a falhar ou encostado ao limite de 1 CPU. Na `#55`, a r2 e a r3 estavam nessa situação (99,6 e 100,5 % de CPU), e escalar piorou o pico.

**Reavaliação sobre os dados arquivados** ([140 req/s](../../../campaigns/scaling/results/20270102-163630_policy-1.1-reevaluation/baseline-140rps/scaling-decision.md), [60 req/s](../../../campaigns/scaling/results/20270102-163630_policy-1.1-reevaluation/peak-60rps/scaling-decision.md)):

| Carga, com 2 réplicas | Política `1.0` | Política `1.1` |
|---|---|---|
| 60 req/s (`#54`) | `hold` | `hold` |
| 140 req/s (secção 4.2) | `hold`, recusada pelo *host* | `scale_up` `2 → 4`, também em cada repetição e no controlo |

A decisão da `1.1` é a configuração medida a seguir na secção 4.2, por isso o efeito dela já está quantificado. **O limite desta prova:** a regra mudou depois de se verem os resultados. É uma reavaliação dos mesmos dados, e não uma validação independente. Com uma carga nova, a `1.1` ainda não foi posta à prova.

---

## 5. Análise Crítica, Alternativas e Limites

### 5.1 Comparação de alternativas

| Alternativa | Prós | Contras | Porque foi (ou não) escolhida |
|---|---|---|---|
| **Scripts Swarm + política declarativa (`infra/scaling/`)** | Leve (zero agentes extra), auditável em Git, compatível com `docker stack` (`#43`) e `remote.sh` (`#45`), reproduzível e testável offline. | Não substitui um controlador nativo de cluster (precisa de laço externo para elasticidade contínua). | **Escolhida:** alinhada com `ASR-ELAST` / `NFR 2` e com o stack adotado na `#43`. |
| **Kubernetes HPA + Metrics Server** | Elasticidade nativa declarativa, suporte a *custom metrics* e múltiplos nós. | Overhead elevado de RAM/CPU incompatível com a memória disponível para o Docker (~7,6 GB); fora do âmbito de `#43`. | Rejeitada (justificado em [`environments.md`](../provisioning/environments.md#5-decisões)). |
| **Scaling manual / agendado (*cron*)** | Simplicidade máxima para picos previsíveis (ex.: horário laboral). | Não reage a picos inesperados nem vincula decisões às medições reais de carga. | Rejeitada para `3.5`, que exige ligação às métricas. |
| **Scaling vertical (mais CPU/RAM por réplica)** | Evita overhead de mais JVMs e de conexões HikariCP adicionais. | Exige reinício do contentor (risco de indisponibilidade), tem teto físico rápido e não aumenta tolerância a falhas. | Complementar apenas se o gargalo for memória/heap de uma JVM específica. |

### 5.2 Efeitos adversos e limites conhecidos

1. **Saturação a jusante (BD e broker únicos):** escalar `books-query` (`2 → 4`) multiplica o número de conexões ao **MongoDB** único (`mongo-books`) e de consumidores **RabbitMQ**. De igual modo, escalar `books-command`/`authnusers`/`readers`/`lendings` amplifica *pools* **HikariCP** sobre uma única instância PostgreSQL. Passado um certo ponto, novas réplicas pioram a contenção em vez de melhorar o `p95`. Com 4 réplicas do `authnusers` a 140 req/s, esse ponto ficou longe (secção 4.2); para os outros serviços não foi medido.
2. **Contenção num único nó Swarm:** em *single-node* (Docker Desktop ou VM única `#45`), todas as réplicas e o gerador `k6` competem pelos mesmos núcleos físicos. Um aumento de `2 → 4` réplicas com `1.0 CPU` de limite cada pode atrasar os serviços vizinhos, como se observou nas secções 4.1 e 4.2.
3. **Tempo de arranque da JVM e *readiness*:** novas réplicas Spring Boot demoram dezenas de segundos até passarem `/actuator/health/readiness` (ver [`remote-and-rollback.md`](../provisioning/remote-and-rollback.md)). Picos muito curtos (`< 30 s`) podem terminar antes de as novas réplicas receberem tráfego.
4. **Refresh do Traefik (`5 s`):** após a réplica ficar saudável, `--providers.swarm.refreshseconds=5` adiciona até `5 s` de latência até entrar efetivamente no *load balancer*.
5. **Invariante de memória no *scale-up*:** escalar vários serviços em simultâneo excede rapidamente a RAM disponível e pode provocar OOM nos serviços vizinhos. Por isso a política limita cada serviço (`max_replicas`) e o conjunto (`max_extra_replicas`).
6. **O limite de CPU do *host* depende da máquina:** os 75 % valem para 8 CPU lógicas e um passo de 2 réplicas. Noutro *host*, é preciso refazer o cálculo.
7. **O laço automático só vê CPU e réplicas.** Lê o `container-metrics.csv`, que não tem a latência do `k6` nem os pedidos por lançar. Os limiares de `p95`, erros e `dropped_iterations` só contam nas decisões planeadas. Uma saturação sem CPU alta passaria despercebida ao laço ([`#55`](elasticity-campaign.md#4-limites)).
8. **O laço não distingue um pico curto de um longo.** Com o *host* cheio recusa nos dois casos, e num pico de vários minutos essa recusa pode custar mais do que o arranque.

### 5.3 Melhorias

**Feitas na política `1.0`:** limiares revistos com a `#54`, limite global de réplicas, condição de CPU livre no *host* e `cooldown` da descida contado desde a decisão.

**Feitas na política `1.1`:** a condição de CPU do *host* só trava o laço, e o laço deixa de decidir sobre métricas paradas.

**Propostas:**

- **Pôr a política `1.1` à prova com uma carga nova,** tanto na decisão planeada como no laço, incluindo um pico de vários minutos com o *host* cheio.
- **Escalar antes do pico** quando ele é previsível: é a situação medida na secção 4.2, em que o ganho foi maior.
- **Calcular o limite de CPU do *host*** a partir do número de CPU, do passo e do limite por réplica, em vez de o fixar na política.
- **Métrica por operação como gatilho:** avaliar também o `operations-summary.json` (ex.: `p95` do *login*), porque o `p95` global mistura operações que reagem ao contrário (secção 4.1).
- **Passo de 1 réplica:** metade do CPU gasto em arranques simultâneos, e mais hipóteses de caber num *host* com pouca folga. Já é possível com `--step 1`; falta medir.
- **Pool de conexões consciente de réplicas:** limitar `spring.datasource.hikari.maximum-pool-size` quando `max_replicas` aumenta, evitando exaustão de `max_connections` no PostgreSQL.
