# Resumo da `ISSUE-17` (`#46`) — Estado, Entregas Feitas e Pendências

> **Issue:** `ISSUE-17` ([#46](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/46)) — `[ODSOFT] Smoke Tests (Dev/Staging) e Suite de Testes de Validação Pós-Deploy`  
> **Responsável:** Daniel Silva (`1231046`)  
> **Critérios ODSOFT:** `3.6` (*Smoke tests em desenvolvimento e staging*) + base reutilizável para `3.1` e `3.2` (`#44`), `3.8` (`#48`) e `4.2` (`#49`)  
> **Data de atualização:** `2027-01-02`  
> **Progresso atual:** ✅ **Concluído (100%)** — suites executadas em Dev, *Staging* e produção pelo Jenkins do grupo (com duas falhas a bloquear a promoção), evidências JSON dos 4 serviços e falhas controladas arquivadas em *Staging*, e reutilização comprovada nos três fluxos (`#44`, `#48` e `#49`).

---

## 1. Entregas efetuadas

### Ficheiros criados / atualizados

| Ficheiro | Conteúdo |
|---|---|
| [`../../../ci/validation/common.py`](../../../ci/validation/common.py) | Biblioteca partilhada em Python 3 (*stdlib*, zero dependências): cliente HTTP tolerante a falhas, `Host: localhost` automático para *hostnames* com `_`, **suporte multi-réplica** (`DEFAULT_SERVICE_URLS` verifica as duas réplicas *command* de `lms-books` `8087`/`8088`, as duas de `lms-lendings` `8089`/`8091`, `lms-authnusers` `8084` e `lms-readers` `8085`; `parse_service_urls()` devolve `dict[str, list[str]]`), *polling* de `/actuator/health/readiness` (com *fallback* para `/actuator/health`), validação de `/actuator/info` (commit completo ou prefixo curto), sufixos `#1/#2` em nomes JUnit para múltiplas réplicas, credenciais via env vars e escrita de relatórios **JUnit XML** e **JSON** sem nunca gravar tokens ou passwords. |
| [`../../../ci/validation/smoke_test.py`](../../../ci/validation/smoke_test.py) | Suite rápida de *smoke tests* (`ODSOFT 3.6`, executável `chmod +x`): prontidão e commit em **todas as réplicas**, falha explícita se `--expected-commit` ou `health-down` não tiverem `--service-url`, login JWT, rejeição sem token sem duplicações (`PATCH /api/users/me` para `lms-authnusers`, `GET /api/books` ou `/api/readers`), verificações essenciais *read-only* atrás do Traefik e modos `--inject-failure` (`commit-mismatch`, `health-down`, `functional-404` com rota específica por serviço). |
| [`../../../ci/validation/post_deploy_validation.py`](../../../ci/validation/post_deploy_validation.py) | Suite reutilizável de validação pós-deploy/pós-exposição (`#44`, `#48`, `#49`, executável `chmod +x`): ***read-only* por omissão** (a única escrita é a cópia opcional de `--write-probe-isbn`), prontidão/commit multi-réplica, contratos HTTP + `ETag`, verificações RBAC (`LIBRARIAN` vs. `READER` vs. não autenticado), `GET /api/users/me` (`own_account_get_reader_200`), rotas *command*/*query*/RF2/RF3 sem mutar estado, `--probe-count`, `--max-latency-ms`, `--header`, `--expected-release` e `--inject-failure` (`commit-mismatch`, `latency-breach`, `functional-mismatch`). |
| [`../../../ci/validation/test_validation_scripts.py`](../../../ci/validation/test_validation_scripts.py) | 21 auto-testes `unittest` com servidor HTTP *mock* local cobrindo caminho feliz, *commit mismatch*, `readiness DOWN`, falhas injetadas (`functional-404` por serviço), ausência de segredos, **verificação multi-réplica com mismatch na réplica #2**, falha explícita quando falta `--service-url` com `--expected-commit`/`health-down`, e os modos Canary e Blue/Green. |
| [`../../../ci/validation/canary-validation.sh`](../../../ci/validation/canary-validation.sh) | Adaptador que o `canary.sh` (`#49`) chama por omissão: traduz as suas variáveis para argumentos da suite pós-deploy. Sem Python 3.8+ corre o `validate-release.sh`. |
| [`../../../ci/validation/blue-green-validation.sh`](../../../ci/validation/blue-green-validation.sh) | Adaptador que o `blue-green.sh` e o `stack-up.sh` (`#48`) chamam por omissão nas validações *dark*, pós-troca e pós-*switch-back* do `lms-authnusers`. |
| [`../../../ci/service-pipeline.groovy`](../../../ci/service-pipeline.groovy) | Adicionados os helpers `pythonCmd()`, `withValidationCredentials()`, `_sanitizeReportName()`, `_validateInjectFailure()`, `smokeTest(Map)` e `postDeployValidation(Map)` com `hostHeader`, limpeza de relatórios antigos antes da execução e `junit` + `archiveArtifacts` dentro de `finally` (preserva evidências mesmo quando a falha bloqueia o pipeline). Nenhuma função de CI existente foi alterada. |
| [`../../../ci/README.md`](../../../ci/README.md) | Documentada a pasta `ci/validation/` e os novos helpers Groovy. |
| [`../../ODSOFT/pipelines/smoke-and-validation.md`](../../ODSOFT/pipelines/smoke-and-validation.md) | Documentação técnica completa: âmbito, separação `--gateway-url` vs. `--service-url` multi-réplica, contrato CLI/Groovy/adaptadores, evidências arquivadas em *Staging* e no Jenkins, **análise crítica** (falsos positivos/negativos, múltiplas réplicas, alternativas avaliadas, custo, manutenção e melhorias fundamentadas). |
| [`../../ODSOFT/pipelines/evidence/validation/`](../../ODSOFT/pipelines/evidence/validation/) | Relatórios JSON completos em *Staging* com os 4 serviços (`10` réplicas, *commit* `ae135ab`): *smoke* (`37/37`), pós-deploy (`59/59`), *commit mismatch* (`27/37`), `functional-404` em `lms-authnusers` (`8/9`) e `latency-breach` em `lms-books` (`10/19`), com 0 segredos. |
| [`../../ODSOFT/odsoft-documentation.md`](../../ODSOFT/odsoft-documentation.md) | Atualizado o mapa de artefactos e a linha `3.6` (`🟢`). |

### Problemas identificados e corrigidos na revisão técnica

1. **Bug de contrato descoberto no teste real:** `lms-books` (`CatalogQueryService` / `AuthorQueryController`) devolve `404` em `GET /api/books` sem filtros e `400` em `GET /api/authors` sem `?name=`. As suites e o *mock* foram atualizados para `GET /api/books?title=` e `GET /api/authors?name=`, sem alterar código Java.
2. **Bug multi-réplica em `parse_service_urls()`:** antes devolvia `dict[str, str]` e sobrescrevia réplicas repetidas do mesmo serviço. Passou a devolver `dict[str, list[str]]` (deduplicando apenas entradas exatas) com sufixos `#1`/`#2` nos *testcases* JUnit; `DEFAULT_SERVICE_URLS` passou a verificar ambas as réplicas *command* de `lms-books` (`8087` e `8088`).
3. **Parâmetro morto `--mode full`:** `post_deploy_validation.py` declarava `--mode read-only|full` sem ler `args.mode`. Removido do Python e do helper Groovy `postDeployValidation()`, documentando explicitamente que a suite é *read-only* por desenho.
4. **Salto silencioso sem `--service-url`:** com `--no-default-service-urls` sem URLs explícitas, `--expected-commit` e `--inject-failure health-down` eram ignorados e devolviam `exit 0`. Agora falham explicitamente (`exit 1`).
5. **Check duplicado em `lms-authnusers`:** quando `--service lms-authnusers`, `auth_reject_unauthenticated` e `admin_search_requires_auth` chamavam ambos `POST /api/admin/users/search`. `auth_reject_unauthenticated` passou a testar `PATCH /api/users/me` (`401`).
6. **Endurecimento de [`service-pipeline.groovy`](../../../ci/service-pipeline.groovy):** adicionada validação de `injectFailure` por *allowlist*, sanitização de `reportPrefix`, limpeza de relatórios XML/JSON antigos antes da corrida e exposição de `cfg.hostHeader`. Definida também permissão de execução (`chmod +x`) em `smoke_test.py` e `post_deploy_validation.py`.

### Validação técnica efetuada (`2026-12-28` a `2027-01-02`)

- `python -m py_compile` + `unittest`: **`21/21` OK** em `ci/validation/` e **`8/8` OK** em `campaigns/rollout-release/blue-green/`.
- **Evidências arquivadas em *Staging* (`2027-01-02`, 4 serviços, 10 réplicas, *commit* `ae135ab`):** *smoke* **`37/37` PASS**, pós-deploy **`59/59` PASS**, *commit mismatch* **`27/37` (`10 FAIL`, `exit 1`)**, `functional-404` em `lms-authnusers` **`8/9` (`1 FAIL`, `exit 1`)** e `latency-breach` em `lms-books` **`10/19` (`9 FAIL`, `exit 1`)** — todos os JSON arquivados em [`evidence/validation/`](../../ODSOFT/pipelines/evidence/validation/) com **0 segredos**. As imagens são anteriores às últimas alterações dos serviços (ver o limite na secção 4 do mesmo documento).
- **Ensaios exploratórios anteriores (`2026-12-28` / `2026-12-29`):** validação em `./infra/dev-up.sh` e nos ambientes Dev/Staging da `#43` (corrigida pelo caminho a rota `/api/admin/feature-flags` no `stack.yml` e criado o [`replica-probe.sh`](../../../infra/environments/replica-probe.sh) com `127.0.0.1` para evitar o atraso de `2 s` por pedido em IPv6 no Windows). Detalhe completo na secção 4 de [`smoke-and-validation.md`](../../ODSOFT/pipelines/smoke-and-validation.md#4-evidências-de-validação-local-e-em-staging).

---

## 2. Alinhamento com a rubrica ODSOFT `3.6` (Nível 5: 18–20)

| Requisito da rubrica `3.6` | Estado | Evidência |
|---|---|---|
| Verificações essenciais automatizadas e reproduzíveis | ✅ Feito | `ci/validation/` + `21/21` auto-testes + relatórios JSON em *Staging* ([`evidence/validation/`](../../ODSOFT/pipelines/evidence/validation/)) |
| Execução nos dois ambientes separados (**Dev** e **Staging**) | ✅ Feito | No Jenkins do grupo, em cada promoção: `lms-books-cd` #1 com 9/9 e 13/13, `lms-authnusers-cd` #1 com 6/6 e 8/8 |
| Logs/relatórios associados à versão/commit no pipeline | ✅ Feito | `actuator_info` valida o *commit* em cada réplica; relatórios de cada *build* em [`evidence/jenkins/`](../../ODSOFT/pipelines/evidence/jenkins/README.md) |
| Demonstração de falha detetada antes da progressão | ✅ Feito | `lms-books-cd` #2 e #5: 13/14 em *Staging*, produção intacta; no #5, *Staging* voltou à versão anterior com 13/13. A suite pós-deploy detetou também falhas de configuração induzidas, com HTTP `400`: 8 de 13 verificações falhadas no Canary e 3 de 10 no Blue/Green |
| Avaliação de alternativas, limites de cobertura, fiabilidade, custo e melhorias | ✅ Feito | [`smoke-and-validation.md` Secção 5](../../ODSOFT/pipelines/smoke-and-validation.md#5-análise-crítica-cobertura-riscos-alternativas-e-manutenção) |
| Reutilização da suite pós-deploy em ≥2 fluxos (`3.1`, `3.2`, `3.8`, `4.2`) | ✅ **3 fluxos** | Usada na promoção em produção (`#44`, Jenkins), em 6 das 9 execuções oficiais do Canary (`#49`, `canary-validation.sh`) e em 9 das 12 do Blue/Green, mais 2 *builds* Jenkins (`#48`, `blue-green-validation.sh`). Nas restantes, a candidata não ficou pronta e foi abortada antes da validação |

---

## 3. Dependências resolvidas

| Issue | Responsável | Como ficou |
|---|---|---|
| **`ISSUE-14` (`#43`)** — ambientes | Gonçalo | Suites executadas em Dev e *Staging*, em todas as réplicas (`2026-12-29` e JSON arquivados em `2027-01-02`) |
| **`ISSUE-15` (`#44`)** — promoção | Rafael | *Builds* de sucesso e de falha no Jenkins do grupo, com os relatórios no repositório ([smoke-and-validation, secção 6](../../ODSOFT/pipelines/smoke-and-validation.md#6-execução-no-pipeline-jenkins-do-grupo)) |
| **`ISSUE-20` (`#49`)** — Canary | Rafael | Usada em 6 das 9 execuções oficiais (`v1.0-frozen`); nas 3 `not-ready`, a candidata foi abortada antes da validação |
| **`ISSUE-19` (`#48`)** — Blue/Green | Daniel | Usada em 9 das 12 execuções oficiais (`v1.0-frozen`) e nos 2 *builds* no Jenkins (`lms-authnusers-blue-green` #1 e #2); nas 3 `not-ready`, a candidata foi abortada antes da validação |
