# Resumo da `ISSUE-19` (`#48`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-19` ([#48](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/48)) — `[ODSOFT] Rollout Individual (Daniel): Blue/Green Deployment`  
> **Responsável (Individual):** Daniel Silva (`1231046`)  
> **Critérios ODSOFT:** `3.8` (*Blue/Green Deployment* — **9,0%** global, `30/150` de C3, avaliação individual) + evidência complementar de *zero-downtime* para `4.1` / `NFR3` *(evidência principal de `4.1` em `ISSUE-23` / `#52`)*  
> **Serviço-alvo:** [`lms-authnusers`](../../../services/lms-authnusers/) (`2` réplicas por *slot*: `authnusers-blue` e `authnusers-green`)  
> **Data de atualização:** `2027-01-02`  
> **Progresso atual:** ✅ **Concluída (100%)** — campanha oficial em Swarm local: os 4 cenários, com 3 repetições e duas versões diferentes do serviço, deram o resultado esperado, com 0 erros em 15 848 pedidos ([`blue-green-rollout.md`, secção 5.3](../../ODSOFT/rollout-release/blue-green-rollout.md#53-campanha-oficial-v10-frozen)). Quatro *builds* no Jenkins, dois promovidos e dois revertidos, os últimos dois com o código atual ([secção 5.4](../../ODSOFT/rollout-release/blue-green-rollout.md#54-builds-no-jenkins)). Pronta a fechar.

---

## 1. Tudo o que foi feito (Fase A)

### Ficheiros criados / atualizados

| Ficheiro | Conteúdo |
|---|---|
| [`../../../infra/rollout/README.md`](../../../infra/rollout/README.md) | Documenta que os scripts na raiz de `infra/rollout/` são o ponto de partida fornecido pelos docentes (mantidos intactos como referência) e aponta para `blue-green/` (`#48`) e `canary/` (`#49`). |
| [`../../../infra/rollout/blue-green/stack.yml`](../../../infra/rollout/blue-green/stack.yml) | *Stack* Docker Swarm (`lmsbg`, `:8130`/`:8192`): Traefik `v3.6.2` isolado por *namespace*, PostgreSQL `16.6` único (`users_1`, `tcp_keepalives_idle=60`), RabbitMQ `3.13.7-management` e duas *slots* idênticas (`authnusers-blue`, `authnusers-green`) com `SERVER_SHUTDOWN=graceful`, `stop_grace_period: 20s`, `hostname` por réplica (exposto em `X-Served-By`), `MANAGEMENT_INFO_ENV_ENABLED=true` e `INFO_LMS_SLOT`. |
| [`../../../infra/rollout/blue-green/routes.yml`](../../../infra/rollout/blue-green/routes.yml) | *Router* público do `lms-authnusers` apontado ao serviço dinâmico `authnusers-active` (com todas as rotas reais `/api/public`, `/api/users/me`, `/api/admin/users`, `/api/admin/feature-flags`). |
| [`../../../infra/rollout/blue-green/lib.sh`](../../../infra/rollout/blue-green/lib.sh) | Funções comuns portáveis (Linux / Windows Git Bash / `remote.sh`): escrita atómica (`rename`) de `active-slot.yml` dentro do contentor Traefik, *routers* *dark* com `X-LMS-Slot`, verificação via API e métricas Prometheus do Traefik (`wait_slot_quiet`). |
| [`../../../infra/rollout/blue-green/stack-up.sh`](../../../infra/rollout/blue-green/stack-up.sh) | Inicialização idempotente do *stack*, *seeding* único da BD `users_1`, arranque da *slot* `blue` (`2` réplicas) e validação inicial com a suite `#46`. |
| [`../../../infra/rollout/blue-green/blue-green.sh`](../../../infra/rollout/blue-green/blue-green.sh) | Orquestrador completo (`status`, `deploy <imagem>`, `rollback`, `drain`): deploy *dark* (`0%` público) → espera Swarm+Traefik → validação `#46` em *dark* → troca atómica → verificação de silêncio + validação pós-troca → *warm standby* / *switch-back* imediato → drenagem. |
| [`../../../infra/rollout/blue-green/Jenkinsfile`](../../../infra/rollout/blue-green/Jenkinsfile) | Job Jenkins parametrizado para correr os 4 cenários sobre a imagem de `lms-authnusers-ci` (por *digest*), publicando JUnit XML e arquivando a evidência do protocolo. |
| [`../../../ci/validation/post_deploy_validation.py`](../../../ci/validation/post_deploy_validation.py) & [`../../../ci/validation/blue-green-validation.sh`](../../../ci/validation/blue-green-validation.sh) | Extensão de `--expected-release` a `lms-authnusers` (`release_authnusers`), adição da verificação funcional `own_account_get_reader_200` (`GET /api/users/me`) e adaptador `blue-green-validation.sh` — concretizando o **2.º fluxo real de reutilização da suite da `ISSUE-17` (`#46`)** (a par do Canary `#49`). |
| [`../../../campaigns/rollout-release/blue-green/`](../../../campaigns/rollout-release/blue-green/README.md) | Campanha `C-ROLLOUT-REL`: `blue-green-traffic.js` (`k6` em malha aberta `10 req/s`, `80% GET /api/users/me` + `20% POST /api/public/login`, contadores `slot_blue_requests`/`slot_green_requests`, `M4`/`M4u`), `run-blue-green.sh` (4 cenários + *warm-up* separado de `30 s` + redação de JWTs + `summarize-run.py`) e `test_blue_green_scripts.py` (8 auto-testes). |
| [`../../ODSOFT/rollout-release/blue-green-rollout.md`](../../ODSOFT/rollout-release/blue-green-rollout.md) & [`diagrams/blue-green-states.puml`](../../ODSOFT/rollout-release/diagrams/blue-green-states.puml) | Documentação Nível 5 com justificação do serviço-alvo, análise dos defeitos dos scripts starter, arquitetura atómica, guia de execução reproduzível, diagrama de estados e análise crítica comparada (Blue/Green vs. Canary vs. Rolling Update, `2×` capacidade, *expand-and-contract*, raio de impacto e limites). |

### Problemas identificados e corrigidos na revisão da Fase A

1. **Ausência de `fault_injected` em `blue-green.sh`:** `campaigns/common/summarize-run.py` calcula `TTD` e `TTR` a partir do evento `fault_injected` em `events.csv`. Sem ele, o cenário `post-switch-rollback` ficava sem `ttd_s`/`ttr_s`. Adicionado `event fault_injected` imediatamente antes da verificação pós-troca com falha injetada.
2. **Paragem de `k6` nativo no Windows Git Bash (`run-blue-green.sh`):** enviar `kill -INT` a `k6.exe` nativo no MSYS2/Git Bash termina o processo sem gravar `k6-summary.json`. Adicionado `K6_RUNNER=auto|docker|native` que seleciona `docker` por omissão em Windows (`docker stop -t 60` grava o sumário e o CSV de forma limpa) e `native` (com *fallback* `docker`) em Linux/macOS.
3. **`RUN_DIR_OVERRIDE` ignorado no contentor `k6`:** o *runner* em Docker escrevia sempre para `/scripts/rollout-release/blue-green/results/$RUN_ID`. Corrigido montando explicitamente `-v "$(host_path "$RUN_DIR"):/results"`.
4. **Estado inicial impuro entre repetições (`run-blue-green.sh`):** a verificação de arranque não confirmava que `blue` tinha `N/N` réplicas nem que `green` estava a `0/0` (ex.: após um ensaio `KEEP_STANDBY=1`). Passou a validar ambos antes de reutilizar o *stack*.
5. **Verificação incompleta em `slot_loaded()` (`lib.sh`):** agora confirma também `dark-authnusers-info@file` quando uma *slot* *dark* está ativa (evitando que o 1.º `/actuator/info` caia na *slot* pública) e confirma a remoção de `dark-authnusers-api@file` quando a *slot* *dark* é desligada.
6. **Portabilidade da redação de JWTs (`run-blue-green.sh`):** substituído `sed -i -E` (incompatível com BSD/macOS) por `redact_jwt_file()` portável, aplicado a `k6-summary.json` e `k6.log`.
7. **Sincronização documental (`C4.1`):** atualizados [`campaigns/README.md`](../../../campaigns/README.md), [`ci/README.md`](../../../ci/README.md) e [`smoke-and-validation.md`](../../ODSOFT/pipelines/smoke-and-validation.md) (nova secção `Via blue-green.sh (#48)` e contagem `21/21` testes).
8. **`deploy` terminava sempre com `exit 1` (crítico):** o `trap EXIT` lia variáveis `local` de `cmd_deploy` depois de a função terminar (`switched: unbound variable`), por isso uma promoção bem-sucedida ficava `UNEXPECTED` e o *job* `FAILURE`. Os testes só faziam `--dry-run`. **Correção:** variáveis fora do âmbito da função e um teste que corre o `deploy` real contra [`fake_swarm.sh`](../../../campaigns/rollout-release/blue-green/fake_swarm.sh) em 6 casos.
9. **Versão do `k6`:** o nativo só é usado se for a versão de `K6_IMAGE` (`0.54.0`), e o `run-meta.json` regista a que correu.
10. **Auto-testes no Windows:** usavam o `bash` do WSL. Passam a usar o do Git ([`find_bash.py`](../../../campaigns/common/find_bash.py)).

### Validação técnica efetuada (`2026-12-29`)

- `bash -n` nos 6 scripts `.sh`: **OK** (0 erros).
- `docker compose -f Projeto_2/infra/rollout/blue-green/stack.yml config`: **OK**.
- `Projeto_2/ci/validation/test_validation_scripts.py`: **21/21 testes OK** (incluindo 3 novos testes Blue/Green: cabeçalho `X-LMS-Slot: green` em 100% dos pedidos, `release_authnusers`, `own_account_get_reader_200` e bloqueio `exit 1` em versão incorreta ou falha funcional).
- `Projeto_2/campaigns/rollout-release/blue-green/test_blue_green_scripts.py`: **8/8 testes OK** (`deploy` completo com `docker` e Traefik simulados, `lib.sh`, geração YAML atómica de `active-slot.yml`, `--dry-run` dos 4 cenários, erro `exit 2` em uso inválido, `K6_RUNNER=docker`/`RUN_DIR_OVERRIDE`/`fault_injected` e execução real do adaptador `blue-green-validation.sh` contra servidor *mock* com 0 segredos nos relatórios JUnit/JSON).
- **Swarm local:** 6 execuções dos 4 cenários, todas com o resultado esperado. A troca demorou 4,6 a 5,0 s e o *switch-back* 4,6 a 4,7 s. O ensaio encontrou um defeito em `slot_loaded()` (`lib.sh`), já corrigido.
- **Campanha oficial (`2027-01-01`, `v1.0-frozen`):** 12 execuções entre a `5a4deb8` e a imagem local construída depois do `706f85e`, todas com o resultado esperado e 0 erros em 15 848 pedidos. Troca em 4,2 a 4,6 s; tráfego de volta 7,0 a 7,4 s depois da falha.
- Integridade de links relativos nos documentos criados e atualizados: **0 links partidos**.

---

## 2. Alinhamento com a rubrica ODSOFT `3.8` (Nível 5: 18–20)

| Requisito da rubrica `3.8` | Estado | Evidência / Pendência |
|---|---|---|
| Estratégia admitida com autoria individual clara | ✅ Feito | Daniel Silva · `infra/rollout/blue-green/` + `blue-green-rollout.md` |
| Versões coexistentes, troca controlada e validação prévia (*dark*) | ✅ Medido na campanha oficial | `active-slot.yml` atómico + `blue-green-validation.sh` (`#46`); 3 promoções `blue → green` entre duas versões diferentes, com 0 erros em 4088 pedidos |
| Falha controlada e recuperação imediata (*switch-back*) | ✅ Medido na campanha oficial | `dark-validation-failure` e `not-ready` (×3 cada) abortados antes da troca, sem nenhum pedido servido pela versão rejeitada; `post-switch-rollback` ×3 com TTR de 14,7 a 15,4 s |
| Comparação crítica, compromissos (capacidade, BD, raio de impacto) e limites | ✅ Feito | Secção 6 de [`blue-green-rollout.md`](../../ODSOFT/rollout-release/blue-green-rollout.md) |

---

## 3. Fase B (toda feita)

| # | Pendência / Issue bloqueante | Responsável | O que falta |
|---:|---|---|---|
| 1 | ✅ **Execução preliminar em Docker Swarm** *(máquina local)* | **Daniel** | Feito em `2026-12-29`: `success` ×2, `dark-validation-failure`, `not-ready` e `post-switch-rollback` ×2, registados na Secção 5.2 de `blue-green-rollout.md`. As duas etiquetas usadas (`v1` e `v2`) eram a mesma imagem. |
| 2 | ✅ **Campanha oficial** *(`v1.0-frozen`)* | **Daniel** | Feita em `2027-01-01`: 4 cenários × 3 repetições, entre duas versões diferentes, no [`blue-green-rollout.md`, secção 5.3](../../ODSOFT/rollout-release/blue-green-rollout.md#53-campanha-oficial-v10-frozen). |
| 3 | ✅ ***Build* no Jenkins** | **Daniel** | Feito em `2027-01-01`, no *job* `lms-authnusers-blue-green`: [#1](../../ODSOFT/pipelines/evidence/jenkins/lms-authnusers-blue-green-1/) `SUCCESS` (promovida) e [#2](../../ODSOFT/pipelines/evidence/jenkins/lms-authnusers-blue-green-2/) `UNSTABLE` (revertida). Repetido em `2027-01-02` com o código atual (`9a8b65c`) e imagens por *digest*: [#3](../../ODSOFT/pipelines/evidence/jenkins/lms-authnusers-blue-green-3/) `SUCCESS` e [#4](../../ODSOFT/pipelines/evidence/jenkins/lms-authnusers-blue-green-4/) `UNSTABLE`. |

---

## 4. Como fechar a issue

Está pronta a fechar: resultados na Secção 5.3 e *builds* na Secção 5.4 de [`blue-green-rollout.md`](../../ODSOFT/rollout-release/blue-green-rollout.md).
