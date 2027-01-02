# Release Gradual e Exposição Progressiva Sem Interrupção (`ODSOFT 4.4` & `4.1`)

> **Issue:** `ISSUE-23` ([#52](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/52)) · **Cadeira:** ODSOFT  
> **Autor / Responsável (Individual):** Daniel Silva (`1231046`)  
> **Critérios ODSOFT:** `4.4` — *Release Gradual* (**13,5%** global, avaliação estritamente individual) e `4.1` — *Exposição progressiva sem interrupção observável* (**9,0%** global, evidência principal)  
> **Serviço-alvo:** [`lms-authnusers`](../../../services/lms-authnusers/) (`enhanced-account-profile` em `GET /api/users/me`)  
> **Data de atualização:** `2027-01-02`  
> **Estado atual:** 🟢 **Implementada e medida na campanha oficial** (`v1.0-frozen`), no Staging da `#43`, com 2 réplicas: 3 progressões `0% → 100%` e 3 recuos automáticos, com 0 erros em 9004 pedidos e 0 desvios de audiência ([secção 6.4](#64-campanha-oficial-v10-frozen)).

---

## 1. Enquadramento e Separação *Deployment* vs. *Release*

Na Grelha P2 de ODSOFT, **Deployment/Rollout** (Critério 3 — `45%`) e **Release/Exposure** (Critério 4 — `45%`) são capacidades distintas e independentes:

| Dimensão | Deployment / Rollout (ex.: Blue/Green `#48`, Canary `#49`) | Release / Exposure (Release Gradual `#52`) |
|---|---|---|
| **O que muda** | Contentores, instâncias e versões da imagem em execução | Audiência/segmento de utilizadores exposto a uma funcionalidade já implantada |
| **Mecanismo** | Docker Swarm + Traefik (troca de serviços/pesos) | *Feature flag* dinâmica com estado partilhado na BD (**zero redeploy**) |
| **Reversão** | *Switch-back* de cor ou peso Canary → `0%` | `PUT /api/admin/feature-flags/{key}` (`enabled=false` ou `rolloutPercentage=0`) |
| **Granularidade** | Por pedido / instância | Por identidade estável de utilizador (`subject` do JWT → *bucket* SHA-256) |

Esta separação permite implantar código novo em estado **dormente (`0%`)** (ligado ao conceito de *dark launch* do colega em `ISSUE-21`) e libertá-lo progressivamente por anéis de audiência (`0% → 10% → 25% → 50% → 100%`) sem tocar no orquestrador nem reiniciar contentores.

---

## 2. Escolha do Serviço-Alvo e da Funcionalidade

- **Serviço escolhido:** **`lms-authnusers`** (um dos dois microserviços fornecidos pelo enunciado de ODSOFT).
  - **Independência de equipa:** desenvolvido e mantido por Daniel Silva (`ISSUE-08`), eliminando conflitos de *merge* com `lms-books` (`ISSUE-15`/`20`/`22`, Rafael) e sem dependência em runtime de `lms-lendings` (`#39`, Gonçalo).
  - **Observabilidade e QA nativos:** já dispõe de PostgreSQL (`users_1`), RabbitMQ, Spring Boot Actuator (`/actuator/health/readiness`, `/actuator/prometheus`), SpotBugs (`effort=Max`) e PITest.
- **Funcionalidade controlada pela flag `enhanced-account-profile`:** novo endpoint de leitura **`GET /api/users/me`** em [`OwnAccountApi.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/usermanagement/api/OwnAccountApi.java) (alinhado ao `PATCH /api/users/me` já existente).
  - **Quando inativa (`v1`):** devolve `id`, `username`, `fullName` e `profileVersion: "v1"` (omitindo `accountSummary` via `@JsonInclude(NON_NULL)`).
  - **Quando ativa (`v2`):** acrescenta de forma estritamente aditiva `profileVersion: "v2"` e `accountSummary` (`enabled`, `roles` ordenados, `createdAt`, `modifiedAt`).
  - **Compatibilidade (`ASR-COMPAT` / CDC Pact):** nenhum contrato REST existente nem evento RabbitMQ é alterado; a flag parte desligada em termos de exposição (`enabled=true`, `rolloutPercentage=0`).
  - **Cabeçalhos de diagnóstico e rastreabilidade:** `X-Feature-Flag`, `X-Feature-Enabled`, `X-Feature-Rollout-Percentage`, `X-Feature-Bucket` e `X-Served-By` (ID da réplica que respondeu).

---

## 3. Arquitetura de *Feature Flags* Multi-Réplica (Sem Redeploy)

Com ≥2 réplicas de `lms-authnusers` atrás do Traefik (`ODSOFT §1.4.2`), guardar flags apenas em memória local faria com que um `PUT` atualizasse apenas uma réplica. A arquitetura adotada resolve isso em **três camadas**:

```mermaid
flowchart LR
    ADMIN["Admin / Librarian\nPUT /api/admin/feature-flags/{key}"] --> GW["Traefik Gateway"]
    GW --> R1["lms-authnusers réplica #1\n(Cache TTL 500ms)"]
    GW --> R2["lms-authnusers réplica #2\n(Cache TTL 500ms)"]
    R1 -->|1. Save & Flush| PG[("PostgreSQL\nusers_1.T_FEATURE_FLAG")]
    R1 -->|2. Publish fanout| RMQ["RabbitMQ\nlms.feature-flags.fanout"]
    RMQ -.->|3. AnonymousQueue| R1
    RMQ -.->|3. AnonymousQueue| R2
    R2 -->|4. Evict & reload| PG
```

1. **Fonte de verdade partilhada (PostgreSQL `T_FEATURE_FLAG`):** [`FeatureFlag.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/featureflags/model/FeatureFlag.java) persiste `flag_key`, `version` (*optimistic locking*), `enabled` (*kill switch*), `rollout_percentage` (`0..100`), `updated_at`, `updated_by` e `last_change_reason`.
2. **Cache local curta (`500 ms`) + invalidação instantânea pós-commit via RabbitMQ *fanout*:** [`FeatureFlagService.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/featureflags/services/FeatureFlagService.java) agenda a atualização da cache local, do *gauge* Prometheus e a publicação no exchange `lms.feature-flags.fanout` em **`TransactionSynchronization.afterCommit()`** (impedindo que outras réplicas leiam linhas pré-commit ou recebam invalidações fantasma em *rollback*). O exchange é consumido por uma `AnonymousQueue` exclusiva de cada réplica ([`RabbitmqConfig.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/configuration/RabbitmqConfig.java)). Se o RabbitMQ estiver temporariamente indisponível, o erro é apenas registado em *log* e todas as réplicas convergem automaticamente em **≤ `500 ms`** via expiração da TTL (degradação graciosa).
3. **Atribuição determinística e monotónica (`RolloutBucket`):**
   - Algoritmo *cross-language* (idêntico em Java e Python):
     `u32 = big_endian_uint32(SHA-256(flagKey + ":" + userId)[0..3])` → `bucket = u32 % 100`.
   - Ativo quando `enabled && bucket < rolloutPercentage`.
   - **Consistência entre réplicas:** todas as réplicas devolvem a mesma variante para o mesmo utilizador (zero *flickering*).
   - **Monotonicidade entre anéis:** `0% ⊂ 10% ⊂ 25% ⊂ 50% ⊂ 100%` — um utilizador que recebe `v2` aos `10%` nunca regressa a `v1` ao subir para `25%`.
   - **Reversibilidade instantânea:** reduzir `rolloutPercentage` ou definir `enabled=false` (*kill switch*) desativa imediatamente a exposição em runtime.
4. **Segurança e auditoria:**
   - `/api/admin/feature-flags/**` exige `ROLE_ADMIN` ou `ROLE_LIBRARIAN` ([`SecurityConfig.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/configuration/SecurityConfig.java)); pedidos anónimos recebem `401` e `ROLE_READER` recebe `403`.
   - Rota adicionada ao gateway em [`infra/gateway/dynamic/routes.yml`](../../../infra/gateway/dynamic/routes.yml).
   - Zero tokens ou passwords em *logs* ou relatórios; alterações registam `actor`, `prevEnabled/prevPct`, `newEnabled/newPct`, `reason` e `servedBy`.
5. **Observabilidade Prometheus:**
   - `feature_flag_evaluations_total{flag,outcome="on|off"}` (contador incrementado apenas nas avaliações reais em `GET /api/users/me`; o endpoint diagnóstico `GET /api/admin/feature-flags/{key}/evaluate` usa `previewEvaluation` estritamente *read-only* e devolve `404` para chaves inexistentes).
   - `feature_flag_rollout_percentage{flag}` (gauge efetivo; `0` quando o *kill switch* desativa a flag).
   - `run-gradual-release.sh` passa `--prometheus-filter '^(feature_flag_|outbox_)'` ao [`collect-metrics.sh`](../../../campaigns/common/collect-metrics.sh) para gravar estas métricas em `app-metrics.csv`.
6. **Mecanismos dos colegas:** o *kill switch* da `ISSUE-21`, o Beta da `ISSUE-22` e o A/B da `ISSUE-24` têm implementação própria, cada um no seu serviço. Não há dependência entre eles e esta *flag*.

---

## 4. Etapas, Coorte Determinística e Critérios de Progressão / Recuo

- **Porque os 4 utilizadores de *bootstrap* não chegam:** [`UserBootstrapper.java`](../../../services/lms-authnusers/src/main/java/pt/psoft/g1/psoftg1/bootstrapping/UserBootstrapper.java) semeia apenas 4 contas (`manuel`, `joao`, `pedro`, `maria`). Com 4 utilizadores é estatisticamente impossível validar `10%` ou demonstrar inclusão/exclusão credível.
- **Solução (`campaigns/rollout-release/gradual/gradual_release_cohort.py`):** regista uma coorte determinística dedicada de **100 leitores** (`gradual-user-001@lms.test` … `gradual-user-100@lms.test`, idempotente perante `409`), verifica `100%` dos utilizadores em cada anel e mantém os JWTs exclusivamente num ficheiro temporário (`chmod 0600`, apagado por `trap EXIT`). O `k6` exporta também o que o `setup()` devolve, que inclui os JWTs; o orquestrador apaga-os do `k6-summary.json` no fim.

### Critérios objetivos de progressão e recuo (`gates`)

| Etapa | Condição de Progressão (para a etapa seguinte) | Condição de Recuo Imediato (`enabled=false, pct=0`) |
|---|---|---|
| `0%` (base / *dark*) | `0` pedidos falhados (`4xx`, `5xx` ou transporte), `p95 ≤ SLA` (`300 ms`, pressuposto da `#31`), `0` *mismatches* nas 100 contas | Um pedido falhado, um *mismatch* ou `p95` da etapa `> SLA` |
| `10%` → `25%` → `50%` → `100%` | O mesmo. Não há *mismatch* quando `bucket < pct`, `X-Feature-Enabled`, `profileVersion` e `accountSummary` concordam em todas as contas | O mesmo |

**Quem decide é o orquestrador, durante a campanha**, a partir do que o `k6` vai escrevendo (`gradual_release_cohort.py check-stage`):

- um pedido falhado (`4xx`, `5xx` ou transporte) pára a etapa em cerca de 3 s. Um `4xx` também conta, porque todas as contas da coorte são válidas;
- a audiência e o conteúdo da resposta verificam-se uma vez por etapa, cerca de 1 s depois da mudança, nas 100 contas. O `k6` compara depois cada resposta com o contrato, mas só regista o resultado: não faz recuar ([secção 7.3](#73-limites-e-enviesamentos-das-medições));
- o `p95` e a existência de tráfego avaliam-se no fim da etapa, com todos os pedidos dela: poucos segundos não chegam para julgar um percentil;
- quando o *gate* falha, a flag passa a `enabled=false` / `0%`, a coorte inteira confirma que ninguém a vê e a campanha termina com erro (`exit 1`).

O modo `--test-rollback` prova esse caminho: na etapa `25%` o limite do `p95` passa a `0 ms`, impossível de cumprir, e o recuo é feito pela mesma decisão automática, **sem redeploy**.

---

## 5. Validação Automática e Reproduzível

| Verificação | Comando | Resultado |
|---|---|---|
| **Java (`lms-authnusers`)**: unitários, integração, Pact, JaCoCo, PITest, SpotBugs | `mvn -B clean verify`, no [`lms-authnusers-ci` #5](../pipelines/evidence/jenkins/lms-authnusers-ci-5/) do Jenkins do Daniel (`2027-01-01`, *commit* `9a8b65c`) | **`SUCCESS`** — **88 testes** sem falhas (86 + 2 de integração), dos quais `FeatureFlagModelTest` 24 e `GradualReleaseFeatureFlagTest` 5 (incl. Prometheus, `/evaluate` *read-only* e duas réplicas a criar a flag ao mesmo tempo); 12 interações Pact verificadas; **PITest 92% (73/79 mortos, 0 sobreviventes, 6 sem cobertura)**, com **`FeatureFlag` 18/18** e **`RolloutBucket` 17/17**; **SpotBugs `effort=Max`: 0 bugs** |
| **Python (`campaigns/rollout-release/gradual/`)**: vetores SHA-256 cruzados com Java, `prepare`/`set-stage`/`verify-stage`/`analyze-stages`, ordenação numérica, janela vazia, *gate* da etapa em curso e zero segredos | `python3 -m unittest discover -s Projeto_2/campaigns/rollout-release/gradual -p "test_*.py" -v` | **5/5 OK** (`2027-01-02`), incluindo falha detetada (`exit 1`) e `no_requests_in_window` |
| **Regressão `ci/validation/`** | `python3 -m unittest discover -s Projeto_2/ci/validation -p "test_*.py" -v` | **21/21 OK** (`2027-01-02`) |
| **Orquestrador shell (`--dry-run --repetition 2 --test-rollback`)** | `bash -n ... && ./run-gradual-release.sh --dry-run --repetition 2 --test-rollback` | **OK** (`exit 0`, `_r2`, `total_duration=135s`, permissões `-rwxr-xr-x`) |

---

## 6. Resultados da Campanha `C-ROLLOUT-REL` (`ODSOFT 4.1` & `4.4`)

> **O resultado a citar é o da [campanha oficial](#64-campanha-oficial-v10-frozen)**, com a `v1.0-frozen`. As secções 6.1 a 6.3 são medições preliminares (`v0.10-pre-freeze`) e não se misturam com ela.

**Condições:** Swarm local com **2 réplicas** de `lms-authnusers` atrás do Traefik, PostgreSQL e RabbitMQ; 10 pedidos/s contínuos a `GET /api/users/me`; coorte de 100 contas, das quais o `k6` usa as primeiras 20 (ver [6.4](#64-campanha-oficial-v10-frozen)); etapas de 30 s; portátil com Windows 11, 8 CPUs e 20 GB, com o `k6` na mesma máquina. Código sobre o commit `fac533a`, com alterações ainda por commitar.

### 6.1 Progressão `0% → 100%` (2 repetições)

Em todas as etapas: **0 erros** (`4xx`, `5xx` e transporte), disponibilidade e disponibilidade útil de **100 %**, 0 desvios de audiência nas 100 contas e veredicto **PASS**.

| Etapa | Pedidos (r1 / r2) | `p50` ms (r1 / r2) | `p95` ms (r1 / r2) | `p99` ms (r1 / r2) | Contas incluídas (de 100) | Contas por réplica (r1 / r2) |
|---|---:|---:|---:|---:|---:|---:|
| `0%` | 310 / 320 | 12,1 / 10,2 | 25,3 / 20,8 | 39,9 / 32,4 | 0 | 51+49 / 53+47 |
| `10%` | 320 / 320 | 11,1 / 10,2 | 24,8 / 20,0 | 32,8 / 26,9 | 8 | 48+52 / 49+51 |
| `25%` | 310 / 320 | 11,2 / 9,6 | 25,8 / 21,7 | 34,9 / 32,4 | 26 | 48+52 / 47+53 |
| `50%` | 310 / 320 | 10,0 / 10,1 | 21,3 / 21,2 | 31,9 / 30,0 | 54 | 48+52 / 49+51 |
| `100%` | 401 / 362 | 10,0 / 9,7 | 22,1 / 19,6 | 32,6 / 28,8 | 100 | 49+51 / 48+52 |
| **Total** | **1651 / 1650** | | **24,2 / 20,9** | **35,3 / 30,4** | | |

- O total da r2 inclui 8 pedidos do segundo em que a etapa `0%` começou: a série do `k6` tem resolução de 1 s e não permite atribuí-los à etapa.
- **Sem interrupção observada:** todos os segundos medidos tiveram respostas com sucesso, também durante as mudanças de etapa, e as 2 réplicas estiveram sempre ativas.
- **Audiência exata:** as contas incluídas são as previstas pelo *bucket* e as mesmas nas duas repetições. São 8 na etapa `10%` e 54 na `50%` porque o *hash* não reparte 100 contas em partes exatas.
- **Custo da funcionalidade:** sem aumento visível de latência. `p50`/`p95` com a funcionalidade ligada e desligada: 10,3/22,3 e 11,2/25,6 ms na r1; 9,8/20,7 e 10,1/21,1 ms na r2.
- **Pico isolado:** o pedido mais lento da r1 demorou 280 ms (55 ms na r2). Não afetou o `p95`, que é o que o *gate* avalia, e a causa não foi investigada.

### 6.2 Recuo automático aos `25%` (2 repetições)

Na etapa `25%`, o limite do `p95` é baixado de propósito para `0 ms`. O *gate* falha e o orquestrador desliga a funcionalidade, sem redeploy.

| Medida | r1 | r2 |
|---|---:|---:|
| Pedidos na execução inteira | 1351 | 1350 |
| Erros (`4xx`, `5xx`, transporte) | 0 | 0 |
| Da decisão até a flag estar desligada | 1,3 s | 0,5 s |
| Da decisão até a coorte inteira estar verificada (0 de 100 incluídas) | 4,6 s | 3,3 s |
| Pedidos com a funcionalidade ligada depois da decisão | até cerca de 0,5 s | nenhum |
| `p95` antes (`25%`) / depois do recuo | 14,0 / 14,1 ms | 13,4 / 13,0 ms |

A decisão é a do *gate* real, mas a causa é artificial: a funcionalidade não tinha nenhum defeito. Os tempos da série do `k6` têm resolução de 1 s.

### 6.3 Ensaio no Staging da `#43` (1 repetição)

Mesma carga, coorte e etapas, agora no *stack* `lms-staging` completo (`2026-12-29`): 4 microserviços e *gateway* com 2 réplicas cada, imagens do *commit* `c9cf746`, com alterações ainda por commitar, na mesma máquina. Réplicas verificadas uma a uma através do [`replica-probe.sh`](../../../infra/environments/replica-probe.sh).

| Etapa | Pedidos | `p50` ms | `p95` ms | `p99` ms | Contas incluídas (de 100) | Veredicto |
|---|---:|---:|---:|---:|---:|---|
| `0%` | 320 | 15,8 | 61,4 | 87,6 | 0 | PASS |
| `10%` | 310 | 12,0 | 23,4 | 32,2 | 8 | PASS |
| `25%` | 310 | 10,9 | 19,0 | 29,1 | 26 | PASS |
| `50%` | 310 | 10,6 | 19,3 | 31,2 | 54 | PASS |
| `100%` | 359 | 10,0 | 16,5 | 25,6 | 100 | PASS |
| **Total da execução** | **1651** | **11,4** | **32,4** | **61,5** | | **0 erros** |

- **Recuo automático aos `25%`:** 1351 pedidos, 0 erros; funcionalidade desligada 1,2 s depois da decisão e coorte inteira verificada (0 de 100) aos 5,3 s.
- **Audiência:** em cada etapa entram tantas contas como no Swarm local, com 0 desvios.
- **A etapa `0%` foi a mais lenta** e a funcionalidade ainda estava desligada, por isso não é um custo dela. O ambiente tinha arrancado há poucos minutos; a causa não foi investigada.
- O total inclui pedidos que não pertencem a nenhuma etapa, como em 6.1.

### 6.4 Campanha oficial (`v1.0-frozen`)

**Condições:** `2027-01-01`, no *stack* `lms-staging` completo (4 microserviços e *gateway* com 2 réplicas cada), *commit* `e947b3f` sem alterações por gravar. A carga, a coorte e as etapas são as das medições preliminares. O `k6` foi a versão `1.8.1` instalada na máquina, e não a `0.54.0` do protocolo ([desvios](../measurement/measurement-protocol.md#14-desvios-das-campanhas-oficiais)): as 6 execuções comparam-se entre si, mas não com as latências das outras campanhas. Foram 3 progressões e 3 recuos, alternados.

**Resultado:** **0 erros em 9004 pedidos**, todos os segundos medidos com respostas válidas, 0 desvios de audiência e as 2 réplicas sempre ativas. O total é igual ao das preliminares porque o ritmo e a duração são os mesmos.

**Progressão `0% → 100%`** (veredicto PASS em todas as etapas; valores de r1 / r2 / r3):

| Etapa | Pedidos | `p50` ms | `p95` ms | `p99` ms | Contas incluídas (de 100) |
|---|---:|---:|---:|---:|---:|
| `0%` | 310 / 310 / 310 | 10,4 / 7,2 / 6,2 | 22,2 / 15,8 / 10,4 | 32,2 / 22,1 / 16,7 | 0 |
| `10%` | 310 / 310 / 311 | 9,4 / 6,6 / 6,4 | 23,3 / 12,0 / 12,3 | 30,3 / 15,7 / 17,8 | 8 |
| `25%` | 310 / 310 / 320 | 9,2 / 7,0 / 6,2 | 25,8 / 12,2 / 11,4 | 49,2 / 19,9 / 16,7 | 26 |
| `50%` | 310 / 310 / 319 | 9,0 / 6,4 / 6,2 | 30,0 / 12,3 / 11,1 | 95,4 / 19,3 / 14,7 | 54 |
| `100%` | 366 / 361 / 349 | 8,1 / 6,7 / 6,0 | 19,6 / 10,7 / 10,1 | 29,4 / 14,7 / 15,3 | 100 |
| **Total da execução** | **1650 / 1651 / 1651** | 9,3 / 6,8 / 6,2 | **25,2 / 12,7 / 11,4** | 49,4 / 19,7 / 17,1 | |

**Tráfego exposto em cada etapa.** A percentagem da *flag* aplica-se a contas, e não a pedidos. A audiência é verificada nas 100 contas, mas o tráfego contínuo vem só das primeiras 20, e nessas há mais contas com *bucket* baixo. Por isso, os pedidos com a funcionalidade ligada passam a percentagem da etapa:

| Etapa | Contas incluídas (de 100) | Contas do `k6` incluídas (de 20) | Pedidos com a funcionalidade ligada (r1 / r2 / r3) |
|---|---:|---:|---:|
| `0%` | 0 | 0 | 0,6 / 0 / 0 % |
| `10%` | 8 | 3 | 15,2 / 15,5 / 15,8 % |
| `25%` | 26 | 8 | 40,3 / 40,0 / 42,2 % |
| `50%` | 54 | 15 | 75,5 / 75,8 / 75,5 % |
| `100%` | 100 | 20 | 100 / 100 / 100 % |

Os 0,6 % são 2 pedidos dos últimos 0,6 s da etapa `0%`, quando a mudança para `10%` já estava a ser aplicada. A conclusão sobre a continuidade não muda, porque conta todos os pedidos. Muda a leitura de cada etapa: o tráfego exposto foi 15, 40 e 75 %, e não 10, 25 e 50 %.

**Recuo automático aos `25%`** (provocado como em 6.2):

| Medida | r1 | r2 | r3 |
|---|---:|---:|---:|
| Pedidos na execução inteira | 1351 | 1351 | 1350 |
| Erros (`4xx`, `5xx`, transporte) | 0 | 0 | 0 |
| Da decisão até a flag estar desligada | 0,6 s | 0,8 s | 0,7 s |
| Da decisão até a coorte inteira estar verificada (0 de 100 incluídas) | 3,6 s | 3,8 s | 3,7 s |
| Pedidos com a funcionalidade ligada depois da decisão | 0 | 1 | 0 |
| `p95` antes (`25%`) / depois do recuo | 16,9 / 15,2 ms | 13,5 / 11,3 ms | 9,9 / 9,0 ms |

- **Audiência repetível:** em todas as execuções entram 8, 26, 54 e 100 contas, as previstas pelo *bucket*, servidas pelas duas réplicas.
- **Sem custo visível da funcionalidade:** `p95` com ela ligada e desligada de 23,6 e 26,4 ms (r1), 12,1 e 13,2 ms (r2) e 10,9 e 11,8 ms (r3).
- **A latência desceu de execução para execução,** e não de etapa para etapa; os recuos, feitos pelo meio, seguem a mesma descida. A r1 começou cerca de 4 min depois de o ambiente ficar pronto, o que aponta para aquecimento do serviço, e não para a percentagem exposta. A causa não foi investigada. Mesmo o pior `p95` (30,0 ms) está muito abaixo do limite de 300 ms.
- **Pedidos fora das etapas:** os totais incluem 37 a 50 pedidos por execução, registados antes do início da etapa `0%`.

**Dados:** progressão [r1](../../../campaigns/rollout-release/gradual/results/20270101-195250_staging_gradual-release_r1/), [r2](../../../campaigns/rollout-release/gradual/results/20270101-200105_staging_gradual-release_r2/), [r3](../../../campaigns/rollout-release/gradual/results/20270101-200902_staging_gradual-release_r3/); recuo [r1](../../../campaigns/rollout-release/gradual/results/20270101-195721_staging_gradual-release-rollback_r1/), [r2](../../../campaigns/rollout-release/gradual/results/20270101-200519_staging_gradual-release-rollback_r2/), [r3](../../../campaigns/rollout-release/gradual/results/20270101-201315_staging_gradual-release-rollback_r3/).

### 6.5 O que estes resultados não provam

- As 3 repetições oficiais correram no Staging local, na máquina que também gerava a carga: não se extrapolam para o servidor remoto (`#45`).
- No recuo, a decisão é a do *gate* real, mas a causa é artificial: a funcionalidade não tinha nenhum defeito. Só se provocou o recuo por `p95`; o recuo por pedidos falhados está coberto pelos testes do *script*, e não por uma campanha.
- O `lms-authnusers` mudou depois da campanha (`c12d535`, `#37`): deixou de ocupar uma ligação à BD durante o *login* e passou a carregar os papéis da conta junto com ela, o que também abrange o `GET /api/users/me`. Com esse código, os testes da *flag* passam ([secção 5](#5-validação-automática-e-reproduzível)) e os *builds* #3 e #4 do [Blue/Green](blue-green-rollout.md#54-builds-no-jenkins) serviram esse pedido com 0 erros, mas sem mudar a percentagem. As latências não foram medidas de novo.
- Com 0 erros em 9004 pedidos, a taxa real pode ainda ir até cerca de 0,03 % (95 % de confiança).
- 10 pedidos/s ficam longe da carga alvo do protocolo (40 pedidos/s). Provam continuidade, não capacidade.
- O limite de 300 ms é um pressuposto do grupo (`#31`), sem resposta do PO.

**Dados das medições preliminares:** [progressão r1](../../../campaigns/rollout-release/gradual/results/20261228-215134_swarm-local_gradual-release_r1/), [progressão r2](../../../campaigns/rollout-release/gradual/results/20261228-215635_swarm-local_gradual-release_r2/), [recuo r1](../../../campaigns/rollout-release/gradual/results/20261228-220113_swarm-local_gradual-release-rollback_r1/) e [recuo r2](../../../campaigns/rollout-release/gradual/results/20261228-220534_swarm-local_gradual-release-rollback_r2/); Staging: [progressão](../../../campaigns/rollout-release/gradual/results/20261229-003033_staging_gradual-release_r1/) e [recuo](../../../campaigns/rollout-release/gradual/results/20261229-003453_staging_gradual-release-rollback_r1/).

---

## 7. Análise Crítica, Comparação de Alternativas e Limites

### 7.1 Comparação entre estratégias de Release (`ODSOFT 4.4`)

| Dimensão | **Release Gradual** (`#52`, Daniel) | Acesso Interno / Beta (`#51`, Rafael) | A/B Testing (`#53`, Gonçalo) |
|---|---|---|---|
| **Objetivo principal** | Reduzir *blast radius* e validar estabilidade operacional em escala crescente | Recolher *feedback* qualitativo de utilizadores de confiança antes do público geral | Comparar estatisticamente duas variantes (`A` vs. `B`) para decisão de produto |
| **Critério de inclusão** | *Hash* determinístico (`bucket < pct`) | *Role*, *claim* JWT ou lista explícita (`allowlist`) | *Hash* determinístico com grupos mutuamente exclusivos (`50/50`) |
| **Principal vantagem** | Escalável (`0% → 100%`), monotónica e reversível em segundos sem redeploy | Baixo risco com utilizadores experientes que reportam bugs cedo | Suporta decisões orientadas a dados com métricas comparativas |
| **Principal risco / limitação** | Sem *allowlist*, problemas só surgem a percentagens maiores; exige telemetria fiável | Enviesamento forte da amostra (equipa interna não representa utilizadores reais) | Exige tamanho de amostra e poder estatístico para evitar conclusões espúrias |

### 7.2 Riscos da exposição progressiva e mitigações

- **Janela de *skew* entre réplicas:** durante a propagação da invalidação RabbitMQ, uma réplica pode servir `v1` e outra `v2` por alguns milissegundos (ou até `500 ms` se o broker estiver em baixo). **Mitigação:** `RolloutBucket` é idêntico em todas as réplicas e `accountSummary` é aditivo (`v1` e `v2` são ambos válidos para o cliente).
- **Incompatibilidade de dados no recuo:** um recuo instantâneo só é seguro quando a funcionalidade é *stateless* ou *backward-compatible* em esquema/dados. Em funcionalidades que gravam novos estados na BD, seria obrigatório adotar *expand-and-contract*.
- **Falha do próprio recuo:** se o `PUT` que muda a percentagem falhar (por exemplo, com o *gateway* ou a BD em baixo) ou se o orquestrador for interrompido, o *script* termina sem recuar e a *flag* fica na última percentagem gravada. Hoje é preciso repetir o `PUT` à mão com `enabled=false`. **Melhoria proposta:** tentar o recuo à saída do *script*, com repetições, e alertar se não for confirmado.
- **Dívida técnica de flags (*feature flag debt*):** flags permanentes acumulam ramificações mortas e aumentam a complexidade de teste. **Melhoria proposta:** definir uma data de expiração por flag e remover o ramo `v1` (e o registo da flag) após estabilização em `100%`.
- **Resiliência da gestão de flags:** se o endpoint administrativo (`/api/admin/feature-flags`) ficar exposto indevidamente, qualquer utilizador poderia ativar funcionalidades em *dark launch*. **Mitigação:** RBAC estrito (`ROLE_ADMIN`/`ROLE_LIBRARIAN`), validação `@Min(0) @Max(100)` e auditoria estruturada de quem alterou e porquê.

### 7.3 Limites e enviesamentos das medições

- **Coorte sintética vs. tráfego real:** 100 utilizadores criados sinteticamente validam o mecanismo de *bucketing* e consistência multi-réplica, mas não refletem distribuição real de papéis, horários ou padrões de acesso. Além disso, em `N = 100` é normal haver pequenos desvios de amostragem (ex.: `20%` ou `28%` incluídos na etapa alvo de `25%`), razão pela qual o *gate* verifica o **conjunto esperado exato** (`bucket < pct`) e reporta ambos os valores.
- **Poucas contas no tráfego contínuo:** o `k6` usa 20 das 100 contas, e a exposição real ficou acima da nominal (15, 40 e 75 %, [secção 6.4](#64-campanha-oficial-v10-frozen)). Quem decidisse pela percentagem da etapa estaria a subestimar os pedidos afetados por um defeito. **Melhoria proposta:** usar a coorte inteira no `k6`, o que muda o que se mede e exige uma versão nova do protocolo e a repetição da campanha.
- **Contrato verificado, mas sem decidir:** depois da verificação inicial de cada etapa, um erro de conteúdo com resposta `200` ficaria registado em `feature_contract_errors` sem provocar recuo. Foram 0 nas 6 execuções oficiais. **Melhoria proposta:** incluir esse contador no *gate*.
- **Hardware partilhado:** correr `k6`, Traefik, réplicas, PostgreSQL e RabbitMQ no mesmo host introduz contenção de CPU/I/O que afeta `p95`/`p99` (mitigado por *warm-up* separado de `30 s`, malha aberta `constant-arrival-rate` e registo de hardware em `run-meta.json`).
- **Granularidade de telemetria (`1 s`):** `docker stats` e *probes* HTTP podem não capturar micro-picos sub-segundo; a disponibilidade `M4` baseia-se primariamente em **todos** os pedidos emitidos pelo `k6` (`k6-timeseries.csv`).
- **Latência extra do `GET /api/users/me`:** a chamada `v2` serializa poucos bytes extra (`accountSummary`) e consulta `T_FEATURE_FLAG` em cache local (`500 ms`), e nas medições não se viu custo (secções 6.1 e 6.4). Falta confirmar com a carga alvo.
- **Melhorias futuras propostas:** adicionar *cache* distribuída ou *version stamp* no JWT se o n.º de flags crescer; suportar *allowlists* por utilizador para combinar Beta + Release Gradual na mesma tabela `T_FEATURE_FLAG`; e adicionar *circuit breaker* automático acoplado às métricas Prometheus `feature_flag_evaluations_total` / `http_server_requests_seconds`.
