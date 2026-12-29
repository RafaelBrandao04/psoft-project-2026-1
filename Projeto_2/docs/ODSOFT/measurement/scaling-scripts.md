# Escalabilidade por Scripts Fundamentada nos Testes de Carga — `C-SCALE` (`ODSOFT 3.5`)

> **Issue:** `ISSUE-28` ([#57](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/57)) · **Cadeira:** ODSOFT (`3.5` — `20/150` de C3, **6%** global)  
> **Autor / Responsável:** Daniel Silva (`1231046`)  
> **Protocolo:** [`measurement-protocol.md`](measurement-protocol.md) (`v0.10-pre-freeze` → aguarda `v1.0-frozen`)  
> **Ligação direta:** [`load-testing-staging.md`](load-testing-staging.md) (`ISSUE-25` / `#54`) · [`environments.md`](../provisioning/environments.md) (`ISSUE-14` / `#43`) · `ISSUE-26` (`#55` — Elasticidade, Gonçalo)  
> **Artefactos executáveis:** [`Projeto_2/infra/scaling/`](../../../infra/scaling/README.md) · [`Projeto_2/campaigns/scaling/`](../../../campaigns/scaling/README.md)  
> **Estado (`2026-12-29`):** 🟡 **Fase A concluída (~60%–65%)** — política declarativa, avaliador, executor Swarm, laço de *autoscaling*, orquestrador `C-SCALE` e auto-testes prontos; calibração final e medições reais aguardam os dados da `#54` e o fecho de `#31`, `#45` e `#47`.

---

## 1. Objetivo, Âmbito e Ligação à `ISSUE-25` (`#54`)

A rubrica **`ODSOFT 3.5`** exige uma decisão de escalabilidade **diretamente ligada aos números dos testes de carga em *Staging***, implementada através de scripts versionados, com registo do número de réplicas **antes e depois** e validação quantitativa através de uma **nova medição de carga**.

Para respeitar o orçamento de hardware (`ODSOFT NFR 2`) — um ambiente completo `lms-staging` ocupa cerca de `4,5 GB` (`300–550 MB` por JVM, conforme [`environments.md`](../provisioning/environments.md)) num *host* de `7,6–8 GB` — a solução adota **scaling horizontal seletivo**: apenas os serviços *stateless* identificados como gargalo são escalados (tipicamente `books-query`, destino de ~90% do tráfego do [`load-mix.js`](../../../campaigns/load/load-mix.js)), mantendo os restantes serviços e a camada *stateful* intactos.

---

## 2. Política Declarativa e Justificação dos Parâmetros (`policy.json`)

Os parâmetros residem em [`infra/scaling/policy.json`](../../../infra/scaling/policy.json) (`policy_version: 0.1-provisional`, `[PROVISÓRIO #31/#54]` até à calibração pós-`#54`):

| Parâmetro | `scale_up` (OR) | `scale_down` (AND) | Justificação Operacional |
|---|---|---|---|
| **Latência `p95` (`M1`)** | `> 300 ms` | `< 180 ms` | Banda morta de `120 ms` (histerese) evita *flapping* perto do SLA nominal. |
| **CPU média do serviço (`M5`)** | `> 70%` | `< 30%` | Saturação acima de `70%` deixa margem reduzida para GC/picos; descida só abaixo de `30%`. |
| **Taxa de erro (`M3`)** | `> 1,0%` | `<= 0,2%` | Qualquer degradação acima do limiar de *Staging* dispara reforço; descida exige estabilidade. |
| **`dropped_iterations` (`k6`)** | `> 0` | `== 0` | Se o *k6* não consegue lançar pedidos, o sistema ou gerador está saturado. |
| **`step`** | `+2` (ou `1` via `--step`) | `-2` (ou `1` via `--step`) | `C-SCALE` compara `2 → 4` réplicas; `C-ELAST` (`#55`) pode usar passos unitários (`--step 1`). |
| **`cooldown_s`** | `60 s` | `120 s` | *Scale-down* mais conservador que *scale-up* para absorver picos curtos consecutivos. |
| **`consecutive_breaches`** | `2` amostras | `3` amostras | Usado pelo `autoscale-loop.sh` para filtrar ruído transitório. |

### Salvaguardas arquiteturais obrigatórias

- **Serviços *stateful* proibidos:** `postgres-books`, `postgres-users`, `postgres-readers`, `postgres-lendings`, `mongo-books` e `rabbitmq` têm `replicas: 1` fixo em [`stack.yml`](../../../infra/environments/stack.yml). Qualquer tentativa de escala é rejeitada com `exit 2`.
- **`min_replicas = 2` em `staging`/`production`:** garante que o *scale-down* nunca viola o requisito funcional `ODSOFT §1.4.2` (`≥2` instâncias concorrentes).
- **`max_replicas = 4` em `staging`/`production`:** evita OOM num nó único (`~4,5 GB` base + até `2 × 640 MB = 1,28 GB` adicionais para `books-query` → `~5,8 GB` no pior caso).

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

---

## 4. Resultados (`C-SCALE`) — *a preencher após `#54`*

### 4.1 Execuções preliminares (`v0.10-pre-freeze`) — *por executar*

| Configuração | Serviço / Réplicas | `n` | `T_scale` (`M8`, s) | Débito (req/s) | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erro `%` | CPU méd. `%` | RAM méd. (MiB) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Baseline (`2` répl.) | `books-query` `2` | 0/3 | — | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |
| Pós-scaling (`4` répl.) | `books-query` `2 → 4` | 0/3 | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |
| Retorno (`scale_down`) | `books-query` `4 → 2` | — | *pendente* | — | — | — | — | — | *pendente* | *pendente* |

### 4.2 Execuções oficiais (`v1.0-frozen`) — *aguarda `#31`, `#45`, `#47` e `#54`*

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
2. **Contenção num único nó Swarm:** em *single-node* (Docker Desktop ou VM única `#45`), todas as réplicas e o gerador `k6` competem pelos mesmos núcleos físicos. Um aumento de `2 → 4` réplicas com `1.0 CPU` de limite cada pode aumentar *throttling* de CPU e latência de cauda (`p99`).
3. **Tempo de arranque da JVM e *readiness*:** novas réplicas Spring Boot demoram dezenas de segundos até passarem `/actuator/health/readiness` (ver [`remote-and-rollback.md`](../provisioning/remote-and-rollback.md)). Picos muito curtos (`< 30 s`) podem terminar antes de as novas réplicas receberem tráfego.
4. **Refresh do Traefik (`5 s`):** após a réplica ficar saudável, `--providers.swarm.refreshseconds=5` adiciona até `5 s` de latência até entrar efetivamente no *load balancer*.
5. **Invariante de memória no *scale-up*:** sem `max_replicas` estrito, escalar múltiplos serviços em simultâneo excede rapidamente a RAM disponível e pode provocar OOM nos serviços vizinhos.

### 5.3 Melhorias previstas para a política e os scripts *(a rever após os dados reais)*

- **Calibração empírica de `policy.json`:** substituir os limiares provisórios pelos valores efetivamente observados na curva `taxa vs. p95/CPU` da `ISSUE-25` (`#54`).
- **Métrica por operação como gatilho:** evoluir `evaluate-scaling.py` para avaliar também `operations-summary.json` (ex.: `op_get_book_ms` p95 isolado) além do `p95` global do `k6`.
- **Scaling *multi-service* coordenado com orçamento global de memória:** introduzir um teto global de `total_replicas` na política para impedir que dois serviços atinjam `max_replicas` ao mesmo tempo em *hosts* de `8 GB`.
- **Pool de conexões consciente de réplicas:** limitar `spring.datasource.hikari.maximum-pool-size` quando `max_replicas` aumenta, evitando exaustão de `max_connections` no PostgreSQL.
