# Blue/Green Deployment do `lms-authnusers` (`ODSOFT 3.8` & apoio `4.1`)

> **Autor / Responsável (Individual):** Daniel Silva (`1231046`)  
> **Issue:** `ISSUE-19` ([#48](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/48)) · **Cadeira:** ODSOFT  
> **Critérios ODSOFT:** `3.8` — *Estratégia de rollout individual: Blue/Green Deployment* (**9,0%** global, `30/150` de C3, avaliação estritamente individual) + evidência complementar de continuidade *zero-downtime* para `4.1` / `NFR3` *(a evidência principal de exposição progressiva de `4.1` encontra-se em [`gradual-release.md`](gradual-release.md), `ISSUE-23` / `#52`)*  
> **Serviço-alvo:** [`lms-authnusers`](../../../services/lms-authnusers/) (`2` réplicas por cor — Blue e Green)  
> **Campanha associada:** `C-ROLLOUT-REL` de [`measurement-protocol.md`](../measurement/measurement-protocol.md)  
> **Data de atualização:** `2027-01-02`  
> **Estado atual:** 🟢 **Campanha oficial feita em Swarm local:** os 4 cenários, com 3 repetições cada e duas versões diferentes do serviço, deram o resultado esperado, com 0 erros em 15 848 pedidos ([secção 5.3](#53-campanha-oficial-v10-frozen)). O *job* do Jenkins promoveu e reverteu versões em 4 *builds*, dois deles com o código atual ([secção 5.4](#54-builds-no-jenkins)).

---

## 1. Mapa de Artefactos

| Artefacto | Função |
|---|---|
| [`infra/rollout/blue-green/stack.yml`](../../../infra/rollout/blue-green/stack.yml) | *Stack* Docker Swarm: Traefik `v3.6.2`, PostgreSQL `16.6` único (`users_1`), RabbitMQ `3.13.7-management` e duas *slots* idênticas (`authnusers-blue` e `authnusers-green`) com `SERVER_SHUTDOWN=graceful`, `INFO_LMS_SLOT` e `hostname` por réplica |
| [`infra/rollout/blue-green/routes.yml`](../../../infra/rollout/blue-green/routes.yml) | *Router* público do `lms-authnusers` (`/api/public`, `/api/users/me`, `/api/admin/users`, `/api/admin/feature-flags`) apontado ao ponteiro dinâmico `authnusers-active` |
| [`infra/rollout/blue-green/lib.sh`](../../../infra/rollout/blue-green/lib.sh) | Biblioteca partilhada: troca atómica de `active-slot.yml` dentro do contentor Traefik, gestão de *slots*/*labels*, leitura da API Traefik e verificação de silêncio por métricas Prometheus |
| [`infra/rollout/blue-green/stack-up.sh`](../../../infra/rollout/blue-green/stack-up.sh) | Inicialização idempotente do *stack*, *seeding* único da BD `users_1`, arranque da *slot* `blue` (2 réplicas) e validação inicial via `#46` |
| [`infra/rollout/blue-green/blue-green.sh`](../../../infra/rollout/blue-green/blue-green.sh) | Orquestrador Blue/Green (`status`, `deploy <imagem>`, `rollback`, `drain`): deploy *dark*, validação `#46`, troca atómica, *warm standby*, *switch-back* imediato e drenagem |
| [`infra/rollout/blue-green/Jenkinsfile`](../../../infra/rollout/blue-green/Jenkinsfile) | Job parametrizado de execução medida sobre imagens de `lms-authnusers-ci` (por *digest*), arquivando JUnit XML e resultados do protocolo |
| [`ci/validation/blue-green-validation.sh`](../../../ci/validation/blue-green-validation.sh) | Adaptador que reutiliza [`post_deploy_validation.py`](../../../ci/validation/post_deploy_validation.py) (`ISSUE-17` / `#46`) nas validações *dark*, pós-troca e pós-rollback |
| [`campaigns/rollout-release/blue-green/`](../../../campaigns/rollout-release/blue-green/README.md) | Script `k6` em malha aberta (`blue-green-traffic.js`), orquestrador de campanha (`run-blue-green.sh`) e suite de auto-testes (`test_blue_green_scripts.py`) |
| [`diagrams/blue-green-states.puml`](diagrams/blue-green-states.puml) | Diagrama de estados e transições das *slots* Blue/Green |

---

## 2. Escolha do Serviço-Alvo e Substituição dos Scripts Starter

### 2.1 Porquê `lms-authnusers`?

- **Serviço base de ODSOFT:** é um dos dois microserviços fornecidos no enunciado (`Serviço B`), não dependendo de reengenharia arquitetural nem de outros serviços para validar o ciclo completo de *rollout*.
- **Independência de equipa e autoria inequívoca:** é mantido por Daniel Silva (`ISSUE-08` / `#37`), eliminando conflitos de *merge* com o trabalho do Rafael em `lms-books` (`#44`, `#49`, `#51`).
- **Eficiência de recursos na coexistência Blue + Green:** o Blue/Green exige `2×` réplicas durante a transição. Em `lms-authnusers` são **4 JVMs** (`2` Blue + `2` Green, cerca de 1,2 GB no total: no máximo 285 MiB por réplica na campanha oficial), que cabem com folga na máquina de ensaio (20 GB), ao contrário de `lms-books` que exigiria **8 JVMs** (`2 command + 2 query` por cor).
- **Rastreabilidade nativa de *slot* e réplica sem alterações ao código Java:**
  - `GET /api/users/me` devolve `X-Served-By` com o `hostname` da réplica (`authnusers-blue-1`, `authnusers-green-2`, etc.), permitindo ao `k6` contar exatamente que *slot* respondeu a cada pedido;
  - `/actuator/info` (com `MANAGEMENT_INFO_ENV_ENABLED=true`) expõe `lms.slot` e `lms.release`, validados antes e depois da comutação pela suite da `#46`.

### 2.2 Porque é que os scripts fornecidos na raiz de `infra/rollout/` não foram usados

Os scripts iniciais em [`infra/rollout/`](../../../infra/rollout/README.md) (`runBlueDarkDeployment.sh`, `runGreenDarkDeployment.sh`, `switchBlueGreen.sh`, `activateService.sh`, `100requests.sh`) foram fornecidos como demonstração didática de aula, mas têm defeitos estruturais incompatíveis com um *rollout* real de produção (`ODSOFT 3.8` / `4.1`):

| Defeito nos scripts starter | Impacto operacional | Solução em `infra/rollout/blue-green/` |
|---|---|---|
| `runBlue/GreenDarkDeployment.sh` lançavam **1 contentor PostgreSQL por réplica** (`postgres` sem tag) e imagens *hardcoded* (`lmsbooks:1.3.0`/`2.0.2`) | Cada réplica via uma BD diferente; estado incompatível após a troca | **PostgreSQL `16.6` único** partilhado pelas duas *slots* (com `tcp_keepalives_idle=60`) e imagens totalmente parametrizadas (tag ou `@sha256:...`) |
| `switchBlueGreen.sh` executava **dois `docker service update` sequenciais** nas labels `traefik.enable` | Durante o intervalo de *polling* do Swarm provider, criava colisão de routers ou janela sem serviço ativo (quebrando *zero-downtime*) | **Ponteiro único `active-slot.yml`** no *file provider* do Traefik `v3.6.2`, substituído via **`rename` atómico** dentro do contentor (compatível com `DOCKER_HOST` remoto) |
| `activateService.sh` só encaminhava `PathPrefix('/actuator')` | Nenhuma rota funcional `/api/...` era servida nem validada | Rotas reais de produção (`/api/public`, `/api/users/me`, `/api/admin/users`, `/api/admin/feature-flags`) |
| Ausência de validação da cor *dark* antes da troca e *typo* em `100requests.sh` (`Authorization Bearer` sem `:`) | Versões defeituosas eram expostas diretamente a `100%` dos utilizadores | Validação obrigatória em *dark* via **`post_deploy_validation.py` (`#46`)** com cabeçalho `X-LMS-Slot` e confirmação de `lms.release` antes de comutar um único pedido público |

---

## 3. Arquitetura e Mecanismo Blue/Green

![Estados de uma slot Blue/Green](diagrams/blue-green-states.png)

Estados de cada *slot*. Fonte: [`diagrams/blue-green-states.puml`](diagrams/blue-green-states.puml).

### Fluxo detalhado do `blue-green.sh deploy <imagem>`

1. **Deploy *dark* isolado (`0%` tráfego público):** atualiza o serviço da *slot* inativa (`authnusers-green` quando `blue` está ativa) para `<imagem>` com `BG_REPLICAS=2`, `INFO_LMS_RELEASE=<release>` e `lms.slot.state=dark`.
2. **Prontidão dupla (Swarm + Traefik):** aguarda que o Swarm reporte `2/2` tarefas `running` **e** que o *health check* do Traefik (`/actuator/health/readiness` a cada `2 s`) veja `2` servidores `UP`. Se exceder `READY_TIMEOUT`, aborta, escala a *slot* inativa para `0` e sai com `exit 1` (**0 utilizadores afetados**).
3. **Validação funcional *dark* (reutilização da `ISSUE-17` / `#46`):** publica o *router* prioritário `dark-authnusers-api` (`priority: 1100`, `Header('X-LMS-Slot', '<cand>')`) e `dark-authnusers-info` (`priority: 1200`) sem alterar `authnusers-active` (tráfego público mantém-se `100%` na cor viva). Corre [`blue-green-validation.sh`](../../../ci/validation/blue-green-validation.sh) → [`post_deploy_validation.py`](../../../ci/validation/post_deploy_validation.py) verificando:
   - `release_authnusers` (`GET /actuator/info` confirma que `lms.release` corresponde exatamente à imagem candidata);
   - autenticação `LIBRARIAN` e `READER` (`POST /api/public/login` → `200` + JWT) e estrutura de *claims* (`sub`, `roles`);
   - rejeição de password inválida (`401`) e proteção RBAC (`/api/admin/users/search` → `401` anónimo, `403` `LIBRARIAN`/`READER`; `PATCH /api/users/me` → `401`);
   - leitura funcional do perfil próprio (`GET /api/users/me` → `200`, `username` consistente, exercitando PostgreSQL + JWT + *feature flags*) com `2` sondas por verificação (cobrindo ambas as réplicas).
   Se qualquer verificação falhar, remove os *routers* *dark*, escala a candidata para `0` e termina com `exit 1` (**0 pedidos públicos afetados**).
4. **Comutação atómica (`Blue → Green`):** reescreve `/etc/traefik/dynamic/active-slot.yml` via ficheiro temporário oculto + `mv` atómico dentro do contentor Traefik, trocando `authnusers-active` para `authnusers-<cand>@swarm` (`weight: 1`) e marcando a cor antiga como `lms.slot.state=standby` (mantendo as suas 2 réplicas **quentes**!).
5. **Verificação da comutação + validação pós-troca:**
   - consulta `/metrics` do Traefik (`wait_slot_quiet`) até a cor antiga ficar `5 s` consecutivos sem novos pedidos enquanto a nova cor serve tráfego;
   - executa [`blue-green-validation.sh`](../../../ci/validation/blue-green-validation.sh) pela **rota pública** (sem cabeçalho `X-LMS-Slot`), confirmando que os utilizadores reais chegam à nova versão sem erros.
6. **Recuperação imediata (*switch-back*) em falha controlada pós-troca:** se a validação pós-troca falhar (ou for invocada manualmente via `blue-green.sh rollback`), `perform_switchback()` aponta `active-slot.yml` de volta para a cor `standby` (que já está quente e `UP` no Traefik — **sem tempo de arranque de JVM!**), verifica o silêncio da cor defeituosa e a saúde pública da cor reposta, e só depois drena (`DRAIN_SECONDS`) e escala a cor defeituosa para `0`.
7. **Drenagem controlada em promoção bem-sucedida:** mantém a cor antiga em *warm standby* durante `STANDBY_SECONDS` (ou indefinidamente com `KEEP_STANDBY=1`), remove o *router* auxiliar, aguarda `DRAIN_SECONDS` (dando margem ao `SERVER_SHUTDOWN=graceful` de `15 s` dentro de `stop_grace_period: 20 s`) e escala a cor antiga para `0`.

---

## 4. Execução Reproduzível

A partir de `Projeto_2/` (Docker + Bash + Python 3.8+; `k6` `0.54.0`, nativo ou pela imagem `grafana/k6:0.54.0`):

```bash
# 0. Duas versões diferentes: a estável, publicada no GHCR, e a candidata, do código atual
export STABLE_IMAGE=ghcr.io/daniel41silva05/lms-authnusers:0.0.1-SNAPSHOT-5a4deb8
CANDIDATE=lms-authnusers:local
docker pull "$STABLE_IMAGE"
(cd services/lms-authnusers && ./mvnw -B -q package -DskipTests && docker build -t "$CANDIDATE" .)
RUN=./campaigns/rollout-release/blue-green/run-blue-green.sh

# 1. Promoção Blue -> Green sem interrupção observável
"$RUN" success "$CANDIDATE" 1

# 2. Falha funcional induzida rejeitada em dark (SERVER_MAXHTTPREQUESTHEADERSIZE=768B -> 0 pedidos afetados)
"$RUN" dark-validation-failure "$CANDIDATE" 1

# 3. Candidata que não arranca (SPRING_DATASOURCE_DRIVER_CLASS_NAME=invalid.Driver -> abortada antes da troca)
"$RUN" not-ready "$CANDIDATE" 1

# 4. Falha controlada pós-troca -> switch-back imediato para a cor anterior quente
"$RUN" post-switch-rollback "$CANDIDATE" 1

# 5. Repetir 1 a 4 com as repetições 2 e 3 (cerca de 4 min cada) e remover o stack no fim
./infra/rollout/blue-green/stack-up.sh down
```

Cada corrida executa um *warm-up* separado de `30 s` (excluído de `k6-summary.json`, protocolo §4.3), sustenta `10 req/s` em malha aberta (`80% GET /api/users/me` + `20% POST /api/public/login`) desde `30 s` antes até `30 s` depois da transição, recolhe `container-metrics.csv` (`1 s`), `events.csv`, `k6-timeseries.csv`, relatórios JUnit/JSON da validação `#46`, redige JWTs antes de guardar e gera `summary.md` via [`summarize-run.py`](../../../campaigns/common/summarize-run.py).

---

## 5. Validação Efetuada e Estado das Medições

### 5.1 Validação automatizada concluída (sem Docker Hub)

Executada em `2026-12-29`:
- **Sintaxe e esquema:** `bash -n` sem erros nos 5 scripts (`lib.sh`, `stack-up.sh`, `blue-green.sh`, `run-blue-green.sh`, `blue-green-validation.sh`); `docker compose -f Projeto_2/infra/rollout/blue-green/stack.yml config` válido.
- **Suite da `ISSUE-17` (`Projeto_2/ci/validation/test_validation_scripts.py`):** **21/21 testes `OK`** (18 originais + 3 novos testes Blue/Green confirmando envio de `X-LMS-Slot: green` em 100% dos pedidos, validação de `release_authnusers`, validação de `GET /api/users/me` e bloqueio `exit 1` em versão errada ou falha funcional).
- **Suite Blue/Green (`Projeto_2/campaigns/rollout-release/blue-green/test_blue_green_scripts.py`):** **8/8 testes `OK`** (cobrindo o `deploy` completo com `docker` e Traefik simulados por `fake_swarm.sh`, com o código de saída e o estado final de cada cenário, `release_of`, `other_slot`, geração YAML atómica de `active-slot.yml` antes/durante/após troca, `--dry-run` dos 4 cenários, validação de argumentos inválidos, `K6_RUNNER=docker`/`RUN_DIR_OVERRIDE`/`fault_injected` e execução fim-a-fim de `blue-green-validation.sh` contra servidor HTTP *mock* com 0 segredos nos relatórios JUnit/JSON).

### 5.2 Execuções medidas em Docker Swarm (preliminares, `v0.10-pre-freeze`)

Ensaio de `2026-12-29` em Swarm local de um nó (Docker Desktop 29.1.2, Windows 11, 8 CPUs, 20 GB), a 10 pedidos/s com o `k6` na mesma máquina. Os seis resultados foram os esperados: **8320 pedidos, 0 erros**.

| Cenário | Rep. | Resultado | Pedidos `k6` | `4xx` / `5xx` / transp. | `M4` / `M4u` | `p95` / `p99` (ms) | Tempos | Evidência |
|---|---|---|---:|---:|---:|---:|---|---|
| `success` | `r1` | Promovida, `blue → green` | 1534 | 0 / 0 / 0 | 100 % / 100 % | 394,6 / 624,6 | troca em 5,0 s | [`summary`](../../../campaigns/rollout-release/blue-green/results/20261229-203733_blue-green-success_r1/summary.md) |
| `success` | `r2` | Promovida, `blue → green` | 1375 | 0 / 0 / 0 | 100 % / 100 % | 253,5 / 371,8 | troca em 4,6 s | [`summary`](../../../campaigns/rollout-release/blue-green/results/20261229-205433_blue-green-success_r2/summary.md) |
| `dark-validation-failure` | `r1` | Abortada em *dark*: 3 das 10 verificações deram `400` | 1093 | 0 / 0 / 0 | 100 % / 100 % | 375,2 / 589,8 | n/a (sem troca) | [`summary`](../../../campaigns/rollout-release/blue-green/results/20261229-204109_blue-green-dark-validation-failure_r1/summary.md) |
| `not-ready` | `r1` | Abortada antes da troca, ao fim de 90 s | 1560 | 0 / 0 / 0 | 100 % / 100 % | 464,9 / 627,9 | n/a (sem troca) | [`summary`](../../../campaigns/rollout-release/blue-green/results/20261229-204508_blue-green-not-ready_r1/summary.md) |
| `post-switch-rollback` | `r1` | *Switch-back* para `blue` | 1374 | 0 / 0 / 0 | 100 % / 100 % | 270,0 / 407,4 | *switch-back* em 4,6 s; TTD 2,9 s; TTR 15,6 s | [`summary`](../../../campaigns/rollout-release/blue-green/results/20261229-204830_blue-green-post-switch-rollback_r1/summary.md) |
| `post-switch-rollback` | `r2` | *Switch-back* para `blue` | 1384 | 0 / 0 / 0 | 100 % / 100 % | 275,6 / 387,9 | *switch-back* em 4,7 s; TTD 2,7 s; TTR 16,1 s | [`summary`](../../../campaigns/rollout-release/blue-green/results/20261229-205132_blue-green-post-switch-rollback_r2/summary.md) |

O TTR conta desde a falha injetada até a cor reposta estar validada; o tráfego já tinha voltado ao `blue` cerca de 7,5 s depois da injeção.

**Defeito encontrado no ensaio e corrigido.** O `slot_loaded()` de `lib.sh` procurava `authnusers-` na resposta do Traefik para saber se a rota *dark* ainda existia. O `404` do Traefik repete o nome da rota, por isso a verificação falhava sempre e o `stack-up.sh` parava ao fim de 30 s. Passou a ler o campo `service`. Os auto-testes não o apanharam porque o `fake_swarm.sh` devolvia uma resposta vazia; agora devolve a mesma mensagem que o Traefik.

**Limites destas execuções** (o primeiro e o último já não se aplicam à campanha oficial):
- `v1` e `v2` são a mesma imagem com etiquetas diferentes: fica provado o mecanismo de troca, não a passagem entre duas versões do código.
- No `post-switch-rollback`, a falha é a validação forçada a falhar; a candidata estava saudável. Os 0 erros mostram que voltar atrás não interrompe o serviço, não que os utilizadores fiquem protegidos de uma versão avariada.
- Foram feitas antes do *commit* da correção (`dirty` em `run-meta.json`).

### 5.3 Campanha oficial (`v1.0-frozen`)

**Condições:** `2027-01-01`, Swarm local de um nó (Windows 11, 8 CPUs, 20 GB), 10 pedidos/s com o `k6` na mesma máquina, 2 réplicas por cor e *commit* `e947b3f` sem alterações por gravar. Cada cenário correu 3 vezes, com os quatro intercalados em cada repetição.

**Duas versões diferentes:** a estável é a imagem publicada `0.0.1-SNAPSHOT-5a4deb8`; a candidata é `lms-authnusers:local`, construída depois do *commit* `706f85e`. A candidata acrescenta a paragem ordenada e só consome eventos com a base de dados acessível. Não está no GHCR. Os dados da campanha só a identificam pela etiqueta `local`; o ID, lido depois no Docker da mesma máquina, é `sha256:de6b2ac5d74e…` (criada em `2026-12-30T23:11Z`). Desde o *commit* `11fbb34`, o ID da candidata fica nas `notes` do `run-meta.json`.

**Resultado:** as 12 execuções terminaram como previsto, com **0 erros em 15 848 pedidos** e todos os segundos medidos com respostas válidas.

| Cenário | Resultado (3 em 3) | Pedidos | `p95` ms | Tempos (r1 / r2 / r3) | Dados |
|---|---|---:|---:|---|---|
| `success` | Promovida, `blue → green` | 4088 | 321 / 320 / 303 | Troca: 4,4 / 4,5 / 4,3 s | [r1](../../../campaigns/rollout-release/blue-green/results/20270101-190138_blue-green-success_r1/summary.md), [r2](../../../campaigns/rollout-release/blue-green/results/20270101-191738_blue-green-success_r2/summary.md), [r3](../../../campaigns/rollout-release/blue-green/results/20270101-193219_blue-green-success_r3/summary.md) |
| `dark-validation-failure` | Rejeitada antes da troca: 3 das 10 verificações deram `400` | 3032 | 302 / 319 / 331 | Rejeição, depois de pronta: 7,5 / 7,2 / 6,7 s | [r1](../../../campaigns/rollout-release/blue-green/results/20270101-190611_blue-green-dark-validation-failure_r1/summary.md), [r2](../../../campaigns/rollout-release/blue-green/results/20270101-192107_blue-green-dark-validation-failure_r2/summary.md), [r3](../../../campaigns/rollout-release/blue-green/results/20270101-193544_blue-green-dark-validation-failure_r3/summary.md) |
| `not-ready` | Abortada antes da troca | 4647 | 496 / 362 / 365 | Desistência: 91,2 / 91,9 / 91,4 s (limite de 90 s) | [r1](../../../campaigns/rollout-release/blue-green/results/20270101-191017_blue-green-not-ready_r1/summary.md), [r2](../../../campaigns/rollout-release/blue-green/results/20270101-192503_blue-green-not-ready_r2/summary.md), [r3](../../../campaigns/rollout-release/blue-green/results/20270101-193945_blue-green-not-ready_r3/summary.md) |
| `post-switch-rollback` | Regresso ao `blue` | 4081 | 294 / 318 / 310 | Ver abaixo | [r1](../../../campaigns/rollout-release/blue-green/results/20270101-191410_blue-green-post-switch-rollback_r1/summary.md), [r2](../../../campaigns/rollout-release/blue-green/results/20270101-192850_blue-green-post-switch-rollback_r2/summary.md), [r3](../../../campaigns/rollout-release/blue-green/results/20270101-194333_blue-green-post-switch-rollback_r3/summary.md) |

| Recuo depois da troca | r1 | r2 | r3 |
|---|---:|---:|---:|
| Da falha até ser detetada (TTD) | 2,7 s | 2,5 s | 2,8 s |
| Da falha até o tráfego estar de volta ao `blue` | 7,2 s | 7,0 s | 7,4 s |
| Da falha até o `blue` estar validado (TTR) | 14,7 s | 14,7 s | 15,4 s |

- **A versão rejeitada nunca chegou aos utilizadores:** em `dark-validation-failure` e `not-ready`, todos os pedidos a `GET /api/users/me` foram servidos pelo `blue`.
- **Os tempos repetem-se:** a troca varia 0,4 s entre as seis execuções que a fazem (4,2 a 4,6 s), porque depende de prazos fixos e não da carga.
- **O `p95` reflete os *logins*,** que são 20 % dos pedidos e os mais lentos; a mediana ficou entre 12 e 17 ms. O valor mais alto é o da r1 de `not-ready`, em que a candidata gasta CPU a tentar arrancar. Nas outras duas repetições foi menor, e a causa não foi investigada.

**O que estes resultados não provam:**
- No `post-switch-rollback`, a falha é a validação forçada a falhar; a candidata estava saudável. Os 0 erros mostram que voltar atrás não interrompe o serviço, não que os utilizadores fiquem protegidos de uma versão avariada.
- Com 0 erros em 15 848 pedidos, a taxa real pode ainda ir até cerca de 0,02 % (95 % de confiança).
- 10 pedidos/s provam continuidade, não capacidade. Uma só máquina não tem falhas de rede nem de nó.
- As duas imagens são anteriores à alteração do *login* de `2027-01-01` (`c12d535`, `#37`). Com essa alteração só há dois *builds* no Jenkins, um por cenário ([secção 5.4](#54-builds-no-jenkins)): mostram que a troca e o recuo funcionam, mas não chegam para comparar o `p95`.

### 5.4 *Builds* no Jenkins

O *job* `lms-authnusers-blue-green`, no Jenkins do Daniel, corre o [`Jenkinsfile`](../../../infra/rollout/blue-green/Jenkinsfile) a partir do GitHub. Os *builds* não entram nos totais da secção 5.3.

- **#1 e #2** (`2027-01-01`, *commit* `61286c7`): as mesmas duas imagens da campanha.
- **#3 e #4** (`2027-01-02`, *commit* `11fbb34`): a mesma estável e, como candidata, a `0.0.1-SNAPSHOT-9a8b65c`, publicada pelo `lms-authnusers-ci` e já com a alteração do *login* (`c12d535`). As duas imagens estão fixadas por *digest*, gravado no `run-meta.json`.

| *Build* | Cenário | Resultado no Jenkins | O que aconteceu | Pedidos / erros | `p95` ms | Tempos |
|---|---|---|---|---:|---:|---|
| [#1](../pipelines/evidence/jenkins/lms-authnusers-blue-green-1/) | `success` | `SUCCESS` | Promovida, `blue → green` | 1405 / 0 | 299 | Troca em 4,8 s |
| [#2](../pipelines/evidence/jenkins/lms-authnusers-blue-green-2/) | `post-switch-rollback` | `UNSTABLE` | Revertida para o `blue` | 1368 / 0 | 294 | TTD 2,9 s; tráfego de volta em 7,9 s; TTR 14,6 s |
| [#3](../pipelines/evidence/jenkins/lms-authnusers-blue-green-3/) | `success` | `SUCCESS` | Promovida, `blue → green` | 1529 / 0 | 458 | Troca em 3,7 s |
| [#4](../pipelines/evidence/jenkins/lms-authnusers-blue-green-4/) | `post-switch-rollback` | `UNSTABLE` | Revertida para o `blue` | 1383 / 0 | 275 | TTD 3,1 s; tráfego de volta em 8,1 s; TTR 16,2 s |

- **`UNSTABLE` é o resultado certo no #2 e no #4:** o processo funcionou, mas a versão não foi promovida. Um `FAILURE` quer dizer que o cenário não terminou como previsto.
- **O `p95` do #3 é mais alto, e os dados não apontam para a versão nova:** o Traefik já gastava 23 a 35 % de CPU antes de a candidata arrancar, contra cerca de 4 % no #4 ([#3](../pipelines/evidence/jenkins/lms-authnusers-blue-green-3/container-metrics.csv), [#4](../pipelines/evidence/jenkins/lms-authnusers-blue-green-4/container-metrics.csv)). A causa não foi investigada.
- **Repetir:** *Build with Parameters*, com `SCENARIO`, `CANDIDATE_IMAGE` e, em `STABLE_IMAGE`, uma versão diferente da candidata. O serviço Jenkins tem de encontrar o Python 3: neste, foi preciso a variável global `PATH+PYTHON`, porque o Python está instalado só para o utilizador.
- **`dirty=True` no `run-meta.json` do #1 e do #2:** vem das pastas temporárias do *job* (`Projeto_2@tmp/`, do Jenkins, e, no #2, também `.blue-green/`). O código é o do *commit*. Foram acrescentadas ao `.gitignore`, e o #3 e o #4 já têm `dirty=False`.

---

## 6. Análise Crítica, Compromissos e Comparação (`ODSOFT 3.8`)

### 6.1 Comparação entre as 3 estratégias de *rollout* do grupo

| Dimensão | **Blue/Green (Daniel — `#48`)** | Canary (Rafael — `#49`) | Rolling Update (Gonçalo — `#50` / `#45`) |
|---|---|---|---|
| **Coexistência de versões** | Duas *slots* completas (`blue` e `green`); apenas **1** recebe tráfego público de cada vez | Duas *slots* completas com tráfego repartido (`10% → 25% → 50% → 100%`) | Réplicas antigas e novas servem em simultâneo durante a substituição gradual |
| **Capacidade extra exigida** | **`2×` capacidade** durante deploy *dark*, validação e janela de *warm standby* (`4` JVMs em `lms-authnusers`) | **`2×` capacidade** durante todo o *rollout* (`~3 min`) | **`+1` réplica** (`parallelism: 1`, `order: start-first`) |
| **Validação antes de exposição a utilizadores** | **Sim** (suite funcional `#46` em *dark* via `X-LMS-Slot`) | Sim (*readiness* antes de `10%`, validação funcional + *guardrails* sob tráfego real) | Apenas *health checks* de prontidão (`/actuator/health/readiness`) |
| **Raio de impacto de defeito que escape aos testes *dark*** | **`100%`** do tráfego público até ao *switch-back* | Limitado à percentagem da etapa (ex.: `10%`) durante `TTD` | Proporcional às réplicas já substituídas (`50%` com 2 réplicas) |
| **Velocidade de recuperação (*rollback*)** | **`7,0–7,4 s`** da falha até o tráfego voltar ao `blue` e `14,7–15,4 s` até estar validado ([secção 5.3](#53-campanha-oficial-v10-frozen)), enquanto a cor anterior estiver em *warm standby* (sem arranque de JVM) | Muito rápida (`9,4–11,2 s` da exposição ao estado seguro, [campanha oficial da `#49`](canary-rollout.md#3-resultados), retirando pesos a `0%`) | Mais lenta (`203–214 s` até voltar a haver duas réplicas boas, [campanha oficial da `#50`](rolling-update.md#2-resultados), limitada por `healthcheck` + `monitor`) |
| **Quando escolher** | Correções rápidas, lançamentos onde não é aceitável misturar versões para o mesmo utilizador e quando há folga de `2×` RAM/CPU | Alterações arriscadas que só o tráfego real exercita e exigem limitar o raio de impacto | Ambientes com restrição estrita de memória/custo onde não cabe `2×` capacidade |

### 6.2 Compromissos e riscos residuais

1. **Custo de capacidade (`2×` recursos):** manter Blue e Green em simultâneo duplica temporariamente CPU, memória JVM e ligações à base de dados (HikariCP). Com o *pool* por réplica, 4 réplicas em paralelo consomem o dobro das ligações ao PostgreSQL — motivo pelo qual `tcp_keepalives_idle=60` e limites explícitos (`512M` / `-Xmx256m`) são essenciais no `stack.yml`.
2. **Base de dados partilhada e compatibilidade de esquema (*expand-and-contract*):** Blue e Green partilham `users_1` para preservar contas, *feature flags* e dados criados durante a janela de transição. Consequentemente, **o *switch-back* repõe a imagem, mas não desfaz escritas nem migrações destrutivas**; qualquer evolução de esquema tem de ser retrocompatível com a versão anterior (padrão *expand-and-contract*).
3. **Consumo de mensagens RabbitMQ em paralelo:** enquanto a cor *dark* ou *standby* está ligada com `replicas > 0`, as suas instâncias ligam-se à fila partilhada `lms.authnusers.sagas.queue` e ao *fanout* `lms.feature-flags.fanout`. Por isso os contratos de eventos (`ISSUE-12` / `#41`, Pact) têm de manter compatibilidade bidirecional (*Tolerant Reader*) entre `V1` e `V2`, e a cor antiga não deve permanecer ativa indefinidamente após a validação.
4. **Raio de impacto de `100%` após o corte:** se existir um defeito que só se manifeste em operações não cobertas pela suite *dark* (`#46`), todos os utilizadores passam a vê-lo no instante da troca. A mitigação em camadas combina: (a) validação funcional *dark* obrigatória (`#46`), (b) verificação pós-troca imediata, (c) *warm standby* para *switch-back* em segundos e (d) separação de exposição funcional por *feature flags* (`ISSUE-23` / `#52`, começando a `0%`).
5. **Atraso de 1 a 3 s entre a API do Traefik e o encaminhamento real:** tal como observado em [`canary-rollout.md`](canary-rollout.md#4-análise), a API do Traefik pode refletir a nova configuração 1 a 3 s antes de todas as ligações *keep-alive* drenarem. Por isso `blue-green.sh` só considera a troca concluída após `5 s` consecutivos sem novos pedidos na cor anterior (`wait_slot_quiet`) e aguarda `DRAIN_SECONDS` (`10 s`, somando ao `SERVER_SHUTDOWN=graceful` de `15 s`) antes de escalar a cor antiga para `0`.
6. **Limites da medição:** Swarm de um único nó (Traefik como ponto único no *stack* de ensaio, enquanto nos ambientes `#43` tem `2` réplicas), carga sintética constante de `10 req/s` (`80%` leitura `/api/users/me` + `20%` login), amostragem de contentores a `1–2 s` e 3 repetições por cenário, que mostram que o mecanismo funciona mas não permitem estimar probabilidades. Os tempos do *canary* vêm de outra máquina (16 CPU) e não se comparam diretamente.
