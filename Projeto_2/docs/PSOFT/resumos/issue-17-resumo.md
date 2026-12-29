# Resumo da `ISSUE-17` (`#46`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-17` ([#46](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/46)) — `[ODSOFT] Smoke Tests (Dev/Staging) e Suite de Testes de Validação Pós-Deploy`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Critérios ODSOFT:** `3.6` (*Smoke tests em desenvolvimento e staging*) + base reutilizável para `3.1` (`#44`), `3.8` (`#48`) e `4.2` (`#49`)  
> **Data de atualização:** `2026-12-29`  
> **Progresso atual:** **~85% concluído** *(suites concluídas, executadas em Dev e Staging e ligadas à promoção da `#44`, ao Blue/Green e ao Canary; faltam os builds no Jenkins do grupo)*

---

## 1. Tudo o que foi feito (Parte A)

### Ficheiros criados / atualizados

| Ficheiro | Conteúdo |
|---|---|
| [`../../../ci/validation/common.py`](../../../ci/validation/common.py) | Biblioteca partilhada em Python 3 (*stdlib*, zero dependências): cliente HTTP tolerante a falhas, `Host: localhost` automático para *hostnames* com `_`, **suporte multi-réplica** (`DEFAULT_SERVICE_URLS` verifica ambas as réplicas `8087` e `8088` de `lms-books`; `parse_service_urls()` devolve `dict[str, list[str]]`), *polling* de `/actuator/health/readiness` (com *fallback* para `/actuator/health`), validação de `/actuator/info` (commit completo ou prefixo curto), sufixos `#1/#2` em nomes JUnit para múltiplas réplicas, credenciais via env vars e escrita de relatórios **JUnit XML** e **JSON** sem nunca gravar tokens ou passwords. |
| [`../../../ci/validation/smoke_test.py`](../../../ci/validation/smoke_test.py) | Suite rápida de *smoke tests* (`ODSOFT 3.6`, executável `chmod +x`): prontidão e commit em **todas as réplicas**, falha explícita se `--expected-commit` ou `health-down` não tiverem `--service-url`, login JWT, rejeição sem token sem duplicações (`PATCH /api/users/me` para `lms-authnusers`, `GET /api/books` ou `/api/readers`), verificações essenciais *read-only* atrás do Traefik e modos `--inject-failure` (`commit-mismatch`, `health-down`, `functional-404`). |
| [`../../../ci/validation/post_deploy_validation.py`](../../../ci/validation/post_deploy_validation.py) | Suite reutilizável de validação pós-deploy/pós-exposição (`#44`, `#48`, `#49`, executável `chmod +x`): ***read-only* por omissão** (a única escrita é a cópia opcional de `--write-probe-isbn`), prontidão/commit multi-réplica, contratos HTTP + `ETag`, verificações RBAC (`LIBRARIAN` vs. `READER` vs. não autenticado), rotas *command*/*query*/RF2 sem mutar estado, `--probe-count`, `--max-latency-ms`, `--header`, `--expected-release` e `--inject-failure` (`commit-mismatch`, `latency-breach`, `functional-mismatch`). |
| [`../../../ci/validation/test_validation_scripts.py`](../../../ci/validation/test_validation_scripts.py) | 21 auto-testes `unittest` com servidor HTTP *mock* local cobrindo caminho feliz, *commit mismatch*, `readiness DOWN`, falhas injetadas, ausência de segredos, **verificação multi-réplica com mismatch na réplica #2** e falha explícita quando falta `--service-url` com `--expected-commit`/`health-down`, e os modos Canary e Blue/Green. |
| [`../../../ci/validation/canary-validation.sh`](../../../ci/validation/canary-validation.sh) | Adaptador que o `canary.sh` (`#49`) chama por omissão: traduz as suas variáveis para argumentos da suite pós-deploy. Sem Python 3.8+ corre o `validate-release.sh`. |
| [`../../../ci/service-pipeline.groovy`](../../../ci/service-pipeline.groovy) | Adicionados os helpers `pythonCmd()`, `withValidationCredentials()`, `_sanitizeReportName()`, `_validateInjectFailure()`, `smokeTest(Map)` e `postDeployValidation(Map)` com `hostHeader`, limpeza de relatórios antigos antes da execução e `junit` + `archiveArtifacts` dentro de `finally` (preserva evidências mesmo quando a falha bloqueia o pipeline). Nenhuma função de CI existente foi alterada. |
| [`../../../ci/README.md`](../../../ci/README.md) | Documentada a pasta `ci/validation/` e os novos helpers Groovy. |
| [`../../ODSOFT/pipelines/smoke-and-validation.md`](../../ODSOFT/pipelines/smoke-and-validation.md) | Documentação técnica completa: âmbito, separação `--gateway-url` vs. `--service-url` multi-réplica, contrato CLI/Groovy, resultados reais locais, **análise crítica** (falsos positivos/negativos, múltiplas réplicas, alternativas avaliadas, custo/manutenção) e pendência `TODO(#44)`. |
| [`../../ODSOFT/odsoft-documentation.md`](../../ODSOFT/odsoft-documentation.md) | Atualizado o mapa de artefactos, a linha `3.6` (`🟡`) e os pendentes imediatos. |

### Problemas identificados e corrigidos na revisão da Parte A

1. **Bug de contrato descoberto no teste real:** `lms-books` (`CatalogQueryService` / `AuthorQueryController`) devolve `404` em `GET /api/books` sem filtros e `400` em `GET /api/authors` sem `?name=`. As suites e o *mock* foram atualizados para `GET /api/books?title=` e `GET /api/authors?name=`, sem alterar código Java.
2. **Bug multi-réplica em `parse_service_urls()`:** antes devolvia `dict[str, str]` e sobrescrevia réplicas repetidas do mesmo serviço. Passou a devolver `dict[str, list[str]]` (deduplicando apenas entradas exatas) com sufixos `#1`/`#2` nos *testcases* JUnit; `DEFAULT_SERVICE_URLS` passou a verificar ambas as réplicas *command* de `lms-books` (`8087` e `8088`).
3. **Parâmetro morto `--mode full`:** `post_deploy_validation.py` declarava `--mode read-only|full` sem ler `args.mode`. Removido do Python e do helper Groovy `postDeployValidation()`, documentando explicitamente que a suite é *read-only* por desenho.
4. **Salto silencioso sem `--service-url`:** com `--no-default-service-urls` sem URLs explícitas, `--expected-commit` e `--inject-failure health-down` eram ignorados e devolviam `exit 0`. Agora falham explicitamente (`exit 1`).
5. **Check duplicado em `lms-authnusers`:** quando `--service lms-authnusers`, `auth_reject_unauthenticated` e `admin_search_requires_auth` chamavam ambos `POST /api/admin/users/search`. `auth_reject_unauthenticated` passou a testar `PATCH /api/users/me` (`401`).
6. **Endurecimento de [`service-pipeline.groovy`](../../../ci/service-pipeline.groovy):** adicionada validação de `injectFailure` por *allowlist*, sanitização de `reportPrefix`, limpeza de relatórios XML/JSON antigos antes da corrida e exposição de `cfg.hostHeader`. Definida também permissão de execução (`chmod +x`) em `smoke_test.py` e `post_deploy_validation.py`.

### Validação técnica efetuada após revisão (`2026-12-28`)

- `python3 -m py_compile` + `unittest`: **18/18 OK**.
- Como validação do `canary.sh`, em Swarm local: *release* sem falha promovida (**13/13** em cada etapa), falha induzida revogada (**8 de 13** verificações falharam) e, sem login, código `2` repetido 2 vezes e revogação.
- Com os 4 serviços e `/api/lendings` já no `lms-lendings` (verificado pelo *gateway* e em cada uma das 2 réplicas): *smoke* **29/29** e pós-deploy **50/50** em `all`; **14/14** e **21/21** só no `lms-lendings`. Antes da mudança da rota, com a réplica #2 parada, `exit 1`. Os resultados seguintes são anteriores à entrada do `lms-lendings`.
- Contra as imagens de `./infra/dev-up.sh` (11 contentores *healthy*, Traefik `v3.6.2`):
  - `smoke_test.py` (`--service all`, 2 réplicas `lms-books` `8087`+`8088`): **16/16 PASS** (`2517,0 ms` na 1.ª corrida, `exit 0`).
  - `smoke_test.py` por serviço: `lms-books` **9/9** (`699,0 ms`), `lms-authnusers` **6/6** (`399,8 ms`), `lms-readers` **5/5** (`251,7 ms`), todos `exit 0`.
  - `post_deploy_validation.py` (`--service all --probe-count 2 --max-latency-ms 2000`): **30/30 PASS** (`2065,6 ms`, `exit 0`).
  - **4 falhas controladas:** *commit mismatch* (`7/9`, 2 falhas em `actuator_info#1/#2`), réplica #2 incontactável em `19999` (`7/9`, 2 falhas em `readiness#2`/`actuator_info#2`), `--inject-failure functional-404` (`16/17`, `542,8 ms`) e `--inject-failure latency-breach` (`6/14`, `472,8 ms`) — todas devolveram **`exit 1`** com relatórios JUnit/JSON válidos e **0 segredos** (`NO_SECRETS_IN_REPORTS`).

### Execução nos ambientes da `#43` (`2026-12-29`)

- **Staging (2 réplicas por serviço):** *smoke* **37/37**, pós-deploy **58/58**, `exit 0`; *commit* errado, falha funcional e latência injetada com `exit 1`.
- **Dev (1 réplica por serviço):** *smoke* **24/24**, pós-deploy **43/43**, `exit 0`; *commit* errado e falha funcional com `exit 1`.
- **Corrigido pelo caminho:** rota `/api/admin/feature-flags` em falta no *gateway* dos ambientes e um [`replica-probe.sh`](../../../infra/environments/replica-probe.sh) novo, que dá uma porta a cada réplica. Resultados completos na secção 4 de [`smoke-and-validation.md`](../../ODSOFT/pipelines/smoke-and-validation.md).

---

## 2. Alinhamento com a rubrica ODSOFT `3.6` (Nível 5: 18–20)

| Requisito da rubrica `3.6` | Estado | Evidência / Bloqueio |
|---|---|---|
| Verificações essenciais automatizadas e reproduzíveis | ✅ Feito | `ci/validation/` + `21/21` auto-testes + execução real local |
| Execução nos dois ambientes separados (**Dev** e **Staging**) | 🟡 Feita à mão ✅ / Jenkins 🔴 | Todas as réplicas dos *stacks* da `#43`, com o *commit* esperado; o pipeline da `#44` já as corre, faltam os builds no Jenkins do grupo |
| Logs/relatórios associados à versão/commit no pipeline | 🟡 Preparado | `actuator_info` valida commit + `junit`/`archiveArtifacts` em `finally`; ligado na `#44` (Rafael), aguarda os builds no Jenkins do grupo |
| Demonstração de falha detetada antes da progressão | 🟡 Local ✅ / CI 🔴 | Falhas controladas em `dev-up.sh`, Dev e Staging (`exit 1`) e no [ensaio da `#44`](../../ODSOFT/pipelines/evidence/promotion-rehearsal.md); falta um build bloqueado no Jenkins do grupo |
| Avaliação de alternativas, limites de cobertura, fiabilidade e custo | ✅ Feito | [`smoke-and-validation.md` Secção 5](../../ODSOFT/pipelines/smoke-and-validation.md#5-análise-crítica-cobertura-riscos-alternativas-e-manutenção) |
| Reutilização da suite pós-deploy em ≥2 fluxos (`3.1`, `3.8`, `4.2`) | ✅ **2 de 2** | Ligada ao Canary (`#49`, `canary-validation.sh`) e ao Blue/Green (`#48`, `blue-green-validation.sh` + `--expected-release` em `lms-authnusers`, `21/21` auto-testes); usada também na promoção da `#44`. Os três fluxos já foram executados: a promoção num Jenkins temporário, o Canary e o Blue/Green em Swarm local |

---

## 3. O que falta para concluir a `ISSUE-17` a 100% (Parte B)

| # | Issue bloqueante | Responsável | O que falta |
|---:|---|---|---|
| 1 | ✅ **`ISSUE-14` (`#43`)** — IaC Dev/Staging/Prod (≥2 réplicas) | **Gonçalo** | Feito em `2026-12-29`: suites executadas em Dev e Staging. |
| 2 | **`ISSUE-15` (`#44`)** — Promoção CD (Serviços A e B) | **Rafael** | ✅ `ci.smokeTest(...)` em Dev e Staging e `ci.postDeployValidation(...)` em produção [ligados](../../ODSOFT/pipelines/promotion.md) e ensaiados num Jenkins temporário. Falta arquivar no Jenkins do grupo builds de **sucesso** e de **falha induzida a bloquear progressão**. |
| 3 | ✅ **`ISSUE-19` (`#48`) / `ISSUE-20` (`#49`)** — Blue/Green / Canary | **Daniel / Rafael** | Reutilização ligada nos 2 fluxos (`canary-validation.sh` e `blue-green-validation.sh`); as corridas do `#48` em Swarm local estão [registadas](../../ODSOFT/rollout-release/blue-green-rollout.md#52-execuções-medidas-em-docker-swarm-preliminares-v010-pre-freeze). Falta repetir o job `lms-books-canary` (`#49`) com esta suite. |

---

## 4. Como fechar os últimos ~15%

1. Assim que os jobs da `#44` correrem no Jenkins do grupo, registar em [`smoke-and-validation.md`](../../ODSOFT/pipelines/smoke-and-validation.md) os números dos builds Jenkins (sucesso Dev+Staging e falha controlada bloqueando a progressão).
2. Registar as corridas oficiais dos fluxos `#48`/`#49`, passar `3.6` para `🟢` em [`odsoft-documentation.md`](../../ODSOFT/odsoft-documentation.md) e marcar este resumo como `✅ Concluído (100%)`.
