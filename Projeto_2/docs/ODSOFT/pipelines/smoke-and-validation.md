# Smoke Tests e Validação Pós-Deploy (`ISSUE-17` / `#46`)

> **Issue:** `ISSUE-17` ([#46](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/46))  
> **Responsável:** Daniel Silva (`1231046`)  
> **Critérios ODSOFT:** `3.6` (*Smoke tests em desenvolvimento e staging*) + base reutilizável para `3.1` e `3.2` (*Promoção dos Serviços A e B*, `#44`), `3.8` (*Blue/Green*, `#48`) e `4.2` (*Revogação automática Canary*, `#49`)  
> **Estado atual:** 🟢 **Concluído (`2027-01-02`).** As suites correm no Jenkins do grupo em cada [promoção](promotion.md) (`#44`), em Dev, *Staging* e produção, e já bloquearam duas promoções em *Staging* (secção 6). São usadas também pelo Canary (`#49`) e pelo Blue/Green (`#48`), e os relatórios JSON de validação nos 4 serviços em *Staging* estão arquivados em [`evidence/validation/`](evidence/validation/).

---

## 1. Âmbito e separação face a outras suites de teste

| Camada | Ferramenta / Local | Objetivo | Quando corre | Custo típico |
|---|---|---|---|---|
| **Testes unitários e mutação** (`1.2`, `1.3`) | Surefire / PITest (`pom.xml`) | Lógica de domínio isolada | CI (antes da imagem) | ~15–60 s / serviço |
| **Contratos CDC** (`1.4`, `ARQ 2.3`) | Pact / Pact Broker ([`cdc-contracts.md`](cdc-contracts.md)) | Compatibilidade assíncrona de eventos e `can-i-deploy` | CI + gate pré-deploy | ~10–30 s / serviço |
| **Smoke tests** (`3.6`) | [`ci/validation/smoke_test.py`](../../../ci/validation/smoke_test.py) | Confirmar arranque saudável, commit exato em **cada réplica**, autenticação e caminhos essenciais *read-only* atrás do gateway | Pós-deploy imediato em **Dev** e **Staging** (bloqueia progressão) | **~0,3–1,7 s** por serviço; com os 4, `1,4 s` (`7,0 s` na 1.ª corrida) |
| **Validação pós-deploy / pós-exposição** (`3.1`, `3.2`, `3.8`, `4.2`) | [`ci/validation/post_deploy_validation.py`](../../../ci/validation/post_deploy_validation.py) | Validar contratos HTTP, headers `ETag`, RBAC (`401`/`403`), rotas *command*/*query* e orçamento de latência (repetível entre réplicas) | Produção dos Serviços A e B (`#44`), cor *dark* Blue/Green (`#48`) e passos Canary / *auto-revoke* (`#49`) | **~2–8 s** (`probe-count=2`; 8,1 s logo após o arranque dos 4 serviços) |
| **Campanhas de carga / falha / elasticidade** (`3.4`, `3.5`) | `k6` + coletores ([`measurement-protocol.md`](../measurement/measurement-protocol.md)) | Desempenho sob procura (`>Y`), escalabilidade e recuperação | Staging / campanhas dedicadas | Minutos |

As duas suites são implementadas em **Python 3 (apenas biblioteca padrão — *stdlib*)**, seguindo o padrão de [`campaigns/common/summarize-run.py`](../../../campaigns/common/summarize-run.py), para correrem de forma idêntica em agentes Jenkins **Windows (`bat`)** e **Linux (`sh`)** sem dependências adicionais.

Ambas as suites são ***read-only* por omissão**, para poderem correr repetidamente em Dev, Staging, Dark e Produção sem poluir bases de dados nem emitir eventos RabbitMQ/Outbox espúrios. A única escrita é opcional e só existe na pós-deploy: `--write-probe-isbn` acrescenta uma cópia a um livro reservado para testes. O Canary (`#49`) usa-a para exercitar a base de dados e o Outbox do lado *command* da versão candidata.

---

## 2. Arquitetura e verificações implementadas

### Separação entre URL do Gateway e URLs diretos multi-réplica

No gateway Traefik ([`routes.yml`](../../../infra/gateway/dynamic/routes.yml)), `/actuator/**` cai na regra `PathPrefix('/')` e é encaminhado para o monólito P1. Por isso, ambos os scripts aceitam:

- `--gateway-url` (omissão: `http://localhost:8000`): usado para todas as rotas `/api/...`, exercitando o roteamento real Strangler Fig e CQRS (*command* vs. *query*).
- `--service-url <serviço>=<url>` (repetível; ou URL simples quando `--service != all`): preserva **todas** as URLs por serviço (deduplicando apenas entradas idênticas), permitindo verificar individualmente **cada réplica** (`readiness#1`, `readiness#2`, `actuator_info#1`, `actuator_info#2`). Por omissão local, `lms-books` verifica ambas as réplicas *command* (`http://localhost:8087` e `http://localhost:8088`), `lms-authnusers` verifica `8084`, `lms-readers` verifica `8085` e `lms-lendings` verifica `8089` e `8091`. Também permite validar a cor inativa (*dark*) no Blue/Green (`#48`).
- **`lms-lendings` é verificado pelo *gateway* e diretamente em cada réplica** (`@gateway`, `#1`, `#2`). A sonda `GET /api/lendings/losses/{uuid-zero}` também prova que a rota chega ao serviço certo: o `lms-lendings` responde `404` e o monólito `400`.
- **Fail-closed:** se `--expected-commit` (ou `--inject-failure health-down`) for pedido sem `--service-url` para um serviço-alvo, o check falha explicitamente em vez de ser ignorado silenciosamente.
- Cabeçalho `Host: localhost` automático sempre que o *hostname* contém `_` (evitando HTTP `400` do Tomcat em nomes de contentores Docker).

### Cobertura por serviço

| Serviço | `smoke_test.py` (rápido, *read-only*) | `post_deploy_validation.py` (*read-only* por omissão) |
|---|---|---|
| **Comum / Gateway** | Login JWT `LIBRARIAN` (`POST /api/public/login` → `200`), rejeição sem token (`401` em `/api/books`, `/api/readers` ou `PATCH /api/users/me`) | Login `LIBRARIAN` e `READER`, suporte a `--probe-count` e `--max-latency-ms` |
| **`lms-authnusers`** | `readiness` `UP`, `/actuator/info` (commit), `PATCH /api/users/me` sem token (`401`, quando `--service lms-authnusers`), password inválida (`401`), `/api/admin/users/search` sem token (`401`) | + verificação estrutural do JWT (3 segmentos + `sub`/`roles`), `PATCH /api/users/me` sem token (`401`), `GET /api/users/me` como `READER` (`200`, `username` consistente), `/api/admin/users/search` como `LIBRARIAN` (`403`) e `READER` (`403`), e `--expected-release` (`release_authnusers`) |
| **`lms-books`** | `readiness#1/#2` `UP`, `/actuator/info#1/#2` (commit nas 2 réplicas), `GET /api/books?title=` (`200`, `items` não vazio, *query*/MongoDB), `GET /api/books/{isbn}` (`200`), `GET /api/genres/consolidations/{uuid-zero}` (`404`, confirma rota `books-command`/PostgreSQL sem mutar estado) | + validação de campos (`isbn`, `title`, `genre`), `ETag` no detalhe, `POST /api/books/search` (`200`), `GET /api/authors?name=` (`200`), RBAC em `/api/books/{isbn}/copies` (`200` `LIBRARIAN`, `403` `READER`) e escrita recusada a `READER` no lado *command* (`403`, com um ISBN que não existe) |
| **`lms-readers`** | `readiness` `UP`, `/actuator/info` (commit), `GET /api/readers` como `LIBRARIAN` (`200`, lista JSON não vazia) | + `GET /api/readers` como `READER` (`200`, objeto próprio + `ETag`), `POST /api/readers/search` (`200` `LIBRARIAN`, `403` `READER`), `GET /api/readers/closure-requests/{uuid-zero}` (`404`, confirma rota RF2/BD sem mutar estado) |
| **`lms-lendings`** (pelo *gateway* e em cada réplica) | `readiness#1/#2` `UP`, `/actuator/info#1/#2` (commit), `GET /api/lendings/overdue` sem token (`401`), `POST /api/lendings/search` como `LIBRARIAN` (`200`, a lista pode estar vazia), `GET /api/lendings/losses/{uuid-zero}` (`404`, confirma a tabela da RF3 sem mutar estado) | + `POST /api/lendings/search` e `GET /api/lendings/losses/{uuid-zero}` como `READER` (`403`) |

> **Nota de contrato descoberta na execução real contra Docker:** em `lms-books` (`CatalogQueryService` / `AuthorQueryController`), `GET /api/books` sem filtros devolve `404` e `GET /api/authors` sem `?name=` devolve `400`. Os scripts usam `GET /api/books?title=` e `GET /api/authors?name=` (respeitando fielmente o contrato herdado do monólito P1).

### Higiene de credenciais e relatórios

- Credenciais entram por variáveis de ambiente (`LMS_LIBRARIAN_USER`/`LMS_LIBRARIAN_PASS`, `LMS_READER_USER`/`LMS_READER_PASS`, com *defaults* apenas das contas de *bootstrap* locais). No Jenkins usam `withCredentials` via `LMS_LIBRARIAN_CRED_ID` / `LMS_READER_CRED_ID` — nunca na linha de comando.
- Nenhum token JWT nem password é escrito em `stdout`, JUnit XML ou JSON.
- Em [`service-pipeline.groovy`](../../../ci/service-pipeline.groovy), os helpers validam `injectFailure` contra *allowlist*, sanitizam o nome dos relatórios, removem relatórios antigos antes de cada corrida (evitando falsos resultados residuais) e executam `junit` + `archiveArtifacts` dentro de `finally` (preserva a evidência mesmo quando a falha bloqueia o pipeline).

---

## 3. Contrato de utilização (CLI e Jenkins Groovy)

### Via CLI

```bash
# Smoke tests de todos os serviços contra o stack local (dev-up.sh; verifica 8087 e 8088 em lms-books)
python3 Projeto_2/ci/validation/smoke_test.py \
  --env dev --service all \
  --gateway-url http://localhost:8000 \
  --expected-commit local \
  --junit-xml validation-reports/smoke-dev.xml \
  --json-report validation-reports/smoke-dev.json

# Validação pós-deploy (read-only, segura para Prod/Dark) com múltiplas réplicas
python3 Projeto_2/ci/validation/post_deploy_validation.py \
  --env staging --service lms-books \
  --gateway-url http://localhost:8000 \
  --service-url lms-books=http://localhost:8087 \
  --service-url lms-books=http://localhost:8088 \
  --expected-commit <git-sha> \
  --probe-count 2 --max-latency-ms 2000

# Ambientes Swarm da #43 (Dev :8200, Staging :8300): uma porta por réplica, só em 127.0.0.1
cd Projeto_2/infra/environments
# O "&&" é preciso: sem URLs, a suite verificaria as portas do dev-up.sh
replicas="$(./replica-probe.sh up staging)" &&
  python3 ../../ci/validation/smoke_test.py --env staging --gateway-url http://localhost:8300 \
    --expected-commit <git-sha> $(sed 's/^/--service-url /' <<< "$replicas")
./replica-probe.sh down staging

# Falhas controladas (retornam exit 1 sem alterar código aplicacional)
#   smoke_test.py:             --inject-failure commit-mismatch | health-down | functional-404
#   post_deploy_validation.py: --inject-failure commit-mismatch | latency-breach | functional-mismatch
```

Códigos de saída da pós-deploy: `0` passou, `1` uma verificação falhou, `2` a suite não conseguiu correr (os utilizadores de teste não entraram, ou argumentos inválidos). Se o alvo for o `lms-authnusers`, ou `all`, uma falha de login é uma falha do alvo e devolve `1`.

### Via `canary.sh` (`#49`)

O [`canary.sh`](../../../infra/rollout/canary/canary.sh) chama por omissão [`canary-validation.sh`](../../../ci/validation/canary-validation.sh) em cada etapa e depois de uma revogação ou promoção. Este adaptador traduz as variáveis do `canary.sh` para argumentos da suite:

| Variável do `canary.sh` | Argumento | Efeito |
|---|---|---|
| `TARGET_URL` | `--gateway-url` | *Gateway* do Canary |
| `CANARY_HEADER` | `--header` | O cabeçalho vai em todos os pedidos, por isso é a candidata que responde. A rota da RF1 não é encaminhada por ele e poderia ser respondida pela versão estável, por isso essa verificação não corre |
| `EXPECTED_RELEASE` | `--expected-release` | Confirma em `/actuator/info` que os lados *query* e *command* respondem com a versão candidata |
| `PROBE_ISBN` | `--write-probe-isbn` | Uma cópia acrescentada ao livro de teste (`201`) |

O `canary.sh` só repete a validação com o código `2`. Com `1`, revoga logo. Sem Python 3.8+ na máquina, o adaptador corre o [`validate-release.sh`](../../../infra/rollout/canary/validate-release.sh), que cumpre o mesmo contrato, e diz isso no registo.

### Via `blue-green.sh` (`#48`)

O [`blue-green.sh`](../../../infra/rollout/blue-green/blue-green.sh) reutiliza a mesma suite através do adaptador [`blue-green-validation.sh`](../../../ci/validation/blue-green-validation.sh) em três momentos: validação da cor *dark* (antes da troca de tráfego, com `SLOT_HEADER="X-LMS-Slot: <cand>"`), validação pós-troca pela rota pública e validação pós-*switch-back*.

| Variável do `blue-green.sh` | Flag de `post_deploy_validation.py` | Efeito |
|---|---|---|
| `TARGET_URL` | `--gateway-url` | *Gateway* Traefik do *stack* Blue/Green (`:8130`) |
| `SLOT_HEADER` | `--header` | Encaminha deterministicamente todos os pedidos para a *slot* *dark* (`X-LMS-Slot: green`) sem expor tráfego público |
| `EXPECTED_RELEASE` | `--expected-release` | Confirma em `/actuator/info` que `lms.release` corresponde exatamente à imagem candidata (`release_authnusers`) |
| `PROBE_COUNT` | `--probe-count` | `2` sondas por verificação (cobrindo as `2` réplicas da *slot*), incluindo `GET /api/users/me` (`own_account_get_reader_200`) |

### Via [`service-pipeline.groovy`](../../../ci/service-pipeline.groovy) (promoção `#44`)

Os *helpers* Groovy `smokeTest` e `postDeployValidation` são chamados pela promoção entre ambientes ([`promotion.groovy`](../../../infra/promotion/promotion.groovy), `#44`). O Blue/Green (`#48`) e o Canary (`#49`) invocam o mesmo `post_deploy_validation.py` através dos adaptadores Bash [`blue-green-validation.sh`](../../../ci/validation/blue-green-validation.sh) e [`canary-validation.sh`](../../../ci/validation/canary-validation.sh) (que acrescentam `--header`, `--expected-release` e `--write-probe-isbn`).

```groovy
// Dev / Staging (#44 — Serviço A e Serviço B)
ci.smokeTest(
    environment: 'staging',
    service: env.SERVICE,
    gatewayUrl: env.STAGING_GATEWAY_URL,
    serviceUrl: ["${env.SERVICE}=${env.STAGING_REPLICA1_URL}", "${env.SERVICE}=${env.STAGING_REPLICA2_URL}"],
    expectedCommit: env.DEPLOY_COMMIT,
    hostHeader: 'localhost' // opcional
)

// Pós-deploy em Produção (#44 — Serviço A e Serviço B)
ci.postDeployValidation(
    environment: 'production',
    service: 'lms-books',
    gatewayUrl: env.PROD_GATEWAY_URL,
    serviceUrl: ["lms-books=${env.PROD_BOOKS_R1_URL}", "lms-books=${env.PROD_BOOKS_R2_URL}"],
    expectedCommit: env.DEPLOY_COMMIT,
    probeCount: 4,
    maxLatencyMs: 2000
)
```

---

## 4. Evidências de validação local e em *Staging*

### Auto-testes (*mock* HTTP *stdlib*)

- Comando: `python3 -m py_compile ... && python3 -m unittest discover -s Projeto_2/ci/validation -p 'test_*.py' -v`
- Resultado: **21/21 testes OK** (caminho feliz *smoke* e *post-deploy* com `--probe-count 3`, validação de JUnit XML, ausência de segredos no JSON, *commit mismatch*, `readiness DOWN`, falha `functional-404` por serviço (`all` em `/api/books/...` e `lms-authnusers` em `/api/public/...`), **multi-réplica com deteção de mismatch na réplica #2**, falha explícita quando `--expected-commit` ou `health-down` não recebem `--service-url`, e, no `lms-lendings`, verificação pelo *gateway* e em cada réplica, deteção de uma pesquisa avariada e de uma rota que ainda vá para o monólito; para o Canary, cabeçalho em todos os pedidos, versão errada, escrita avariada, ausência de escritas por omissão e código `2` só quando a suite não correu; para o Blue/Green em `lms-authnusers`, cabeçalho `X-LMS-Slot` em todos os pedidos, `release_authnusers`, `own_account_get_reader_200` e bloqueio `exit 1` em versão errada ou falha de `/api/users/me`).

### Evidências arquivadas em *Staging* com os 4 serviços (`2027-01-02`, *stack* `lms-staging`, 10 réplicas, *commit* `ae135ab`)

Cada réplica dos quatro serviços (`lms-books` 4 réplicas, `lms-authnusers` 2, `lms-readers` 2 e `lms-lendings` 2) é verificada diretamente com o *commit* esperado através do [`replica-probe.sh`](../../../infra/environments/replica-probe.sh), porque o *gateway* não expõe `/actuator` e reparte os pedidos por qualquer réplica. Os relatórios JSON completos (verificados com **0 segredos**) estão arquivados em [`evidence/validation/`](evidence/validation/):

| Cenário executado | Alvo | Resultado | Tempo total | Exit code | Relatório |
|---|---|---|---|---:|---|
| *Staging* — *smoke* completo (4 serviços, 10 réplicas) | `all` | **37/37 PASS** | `6985,0 ms` *(1.ª corrida)* | `0` | [`smoke-staging-all.json`](evidence/validation/smoke-staging-all.json) |
| *Staging* — pós-deploy completo (`probe-count=2`, `max-latency-ms=2000`) | `all` | **59/59 PASS** | `5578,0 ms` | `0` | [`post-deploy-staging-all.json`](evidence/validation/post-deploy-staging-all.json) |
| **Falha controlada — *commit* errado** (`--expected-commit deadbeef`) | `all` | **27/37 (10 FAIL: `actuator_info` nas 10 réplicas)** | `1437,0 ms` | **`1`** | [`smoke-staging-fail-commit-mismatch.json`](evidence/validation/smoke-staging-fail-commit-mismatch.json) |
| **Falha controlada — rota funcional** (`--inject-failure functional-404`) | `lms-authnusers` | **8/9 (1 FAIL: `GET /api/public/__injected_missing_endpoint__`)** | `734,0 ms` | **`1`** | [`smoke-staging-fail-functional-404-authnusers.json`](evidence/validation/smoke-staging-fail-functional-404-authnusers.json) |
| **Falha controlada — violação de latência** (`--inject-failure latency-breach`) | `lms-books` | **10/19 (9 FAIL: `Latency breach`)** | `1515,0 ms` | **`1`** | [`post-deploy-staging-fail-latency-breach.json`](evidence/validation/post-deploy-staging-fail-latency-breach.json) |

**Limite:** estas execuções usaram imagens do *commit* `ae135ab` (`2026-12-29`), anteriores às últimas alterações dos serviços. O `lms-books` e o `lms-authnusers` foram validados em versões posteriores no Jenkins ([secção 6](#6-execução-no-pipeline-jenkins-do-grupo), `lms-books-cd` #8 e `lms-authnusers-cd` #5). Para o `lms-readers` e o `lms-lendings`, estes são os relatórios mais recentes.

### Registos exploratórios locais anteriores (`2026-12-28` / `2026-12-29`)

*(Ensaios manuais durante o desenvolvimento das suites, sem ficheiros brutos arquivados no repositório; as evidências oficiais arquivadas estão na tabela acima, na [secção 6](#6-execução-no-pipeline-jenkins-do-grupo) e nas campanhas oficiais do Canary e do Blue/Green.)*

### Execução real contra as imagens de `./infra/dev-up.sh` (11 contentores *healthy*, Traefik `v3.6.2`)

| Cenário executado | Alvo | Resultado | Tempo total | Exit code |
|---|---|---|---|---|
| Smoke tests (todos os serviços, 2 réplicas `lms-books` `8087`+`8088`) | `all` | **16/16 PASS** | `2517,0 ms` *(1.ª corrida)* | `0` |
| Smoke tests por serviço | `lms-books` | **9/9 PASS** | `699,0 ms` | `0` |
| Smoke tests por serviço | `lms-authnusers` | **6/6 PASS** | `399,8 ms` | `0` |
| Smoke tests por serviço | `lms-readers` | **5/5 PASS** | `251,7 ms` | `0` |
| Validação pós-deploy (`probe-count=2`, `max-latency-ms=2000`) | `all` | **30/30 PASS** | `2065,6 ms` | `0` |
| **Falha 1:** *Commit mismatch* (`--expected-commit deadbeef`) | `lms-books` | **7/9 (2 FAIL: `actuator_info#1`, `actuator_info#2`)** | `340,6 ms` | **`1`** |
| **Falha 2:** Réplica #2 incontactável (`8087` + `19999`, `--retries 2`) | `lms-books` | **7/9 (2 FAIL: `readiness#2`, `actuator_info#2`)** | `1257,1 ms` | **`1`** |
| **Falha 3:** Falha funcional injetada (`--inject-failure functional-404`) | `all` | **16/17 (1 FAIL: `injected_functional_probe`)** | `542,8 ms` | **`1`** |
| **Falha 4:** Violação de latência injetada (`--inject-failure latency-breach`) | `lms-books` | **6/14 (8 FAIL: `Latency breach`)** | `472,8 ms` | **`1`** |

**Repetição com o `lms-lendings` (`2026-12-28`, 13 contentores, antes de a rota mudar no *gateway*):**

| Cenário executado | Alvo | Resultado | Tempo total | Exit code |
|---|---|---|---|---|
| Smoke tests | `all` | **26/26 PASS** | `6204,0 ms` *(após arranque)* | `0` |
| Smoke tests por serviço | `lms-lendings` | **11/11 PASS** | `1750,0 ms` | `0` |
| Validação pós-deploy (`probe-count=2`, `max-latency-ms=2000`) | `all` | **44/44 PASS** | `8125,0 ms` *(após arranque)* | `0` |
| Validação pós-deploy (`probe-count=2`, `max-latency-ms=2000`) | `lms-lendings` | **16/16 PASS** | `1766,0 ms` | `0` |
| **Falha 5:** réplica #2 do `lms-lendings` parada (`--retries 2`) | `lms-lendings` | **6/11 (5 FAIL, todas na réplica #2)** | `27718,0 ms` | **`1`** |

**Com a rota `/api/lendings` já no `lms-lendings` (`2026-12-28`, 13 contentores, verificação pelo *gateway* e por réplica):**

| Cenário executado | Alvo | Resultado | Tempo total | Exit code |
|---|---|---|---|---|
| Smoke tests | `all` | **29/29 PASS** | `2297,0 ms` | `0` |
| Smoke tests por serviço | `lms-lendings` | **14/14 PASS** | `500,0 ms` | `0` |
| Validação pós-deploy (`probe-count=2`, `max-latency-ms=2000`) | `all` | **50/50 PASS** | `3937,0 ms` | `0` |
| Validação pós-deploy (`probe-count=1`) | `lms-lendings` | **21/21 PASS** | `735,0 ms` | `0` |

**Como validação do Canary (`2026-12-28`, stack Swarm local do `canary.sh`, estável e candidata com a mesma imagem, tráfego sintético, etapas de 50 % e 100 %):**

| Cenário executado | Validação da candidata | Resultado do `canary.sh` | Exit code |
|---|---|---|---|
| *Release* sem falha | **13/13 PASS** a 50 % e a 100 % | Promovida, com 2648 pedidos e 0 erros | `0` |
| **Falha 6:** cabeçalhos limitados a 768 B (`CANARY_ENV`) | **5/13 (8 FAIL, HTTP `400`)** a 50 % | Revogada 3 s após a exposição; versão estável validada (12/12) | `1` |
| **Falha 7:** utilizador de teste não entra (*password* errada) | Código `2`, repetida 2 vezes | Revogada à terceira tentativa | `1` |

**Nos ambientes separados da `#43` (`2026-12-29`, *stacks* `lms-dev` e `lms-staging`, imagens dos 4 serviços construídas do *commit* `c9cf746`):**

Cada réplica é verificada diretamente, com o *commit* esperado, através do [`replica-probe.sh`](../../../infra/environments/replica-probe.sh): o *gateway* não expõe o `/actuator` e distribui os pedidos por qualquer réplica.

| Cenário executado | Alvo | Resultado | Tempo total | Exit code |
|---|---|---|---|---|
| **Dev** — smoke | `all`, 5 contentores (1 réplica de cada) | **24/24 PASS** | `1219,0 ms` | `0` |
| **Dev** — pós-deploy (`probe-count=2`, `max-latency-ms=2000`) | `all` | **43/43 PASS** | `4110,0 ms` | `0` |
| **Dev, falha 8:** *commit* errado (`--expected-commit deadbeef`) | `all` | **19/24 (5 FAIL: `actuator_info` em todos)** | `953,0 ms` | **`1`** |
| **Dev, falha 9:** `--inject-failure functional-404` | `all` | **24/25 (1 FAIL)** | `1453,0 ms` | **`1`** |
| **Staging** — smoke | `all`, 10 réplicas | **37/37 PASS** | `1125,0 ms` | `0` |
| **Staging** — pós-deploy (`probe-count=2`, `max-latency-ms=2000`) | `all`, 10 réplicas | **58/58 PASS** | `2781,0 ms` | `0` |
| **Staging, falha 8:** *commit* errado (`--expected-commit deadbeef`) | `lms-books`, 4 réplicas | **9/13 (4 FAIL: `actuator_info` nas 4 réplicas)** | `547,0 ms` | **`1`** |
| **Staging, falha 9:** `--inject-failure functional-404` | `all` | **37/38 (1 FAIL)** | `1125,0 ms` | **`1`** |
| **Staging, falha 10:** `--inject-failure latency-breach` | `lms-books` | **10/19 (9 FAIL)** | `922,0 ms` | **`1`** |

**Problemas encontrados nestes ambientes** (os dois últimos já corrigidos):
- **Suites contra o ambiente errado.** Sem `--service-url`, as suites verificavam as portas do `dev-up.sh` em vez das do ambiente. No Jenkins (`#44`) é obrigatório passar o `gatewayUrl` e os `serviceUrl` de cada ambiente.
- **Rota em falta.** O *gateway* dos ambientes não encaminhava `/api/admin/feature-flags` para o `lms-authnusers` (`404`). Corrigido no [`stack.yml`](../../../infra/environments/stack.yml).
- **2 s a mais por pedido no Windows.** O `localhost` tenta primeiro `::1`, onde as portas por réplica não existem: o mesmo *smoke* demorava 61 s. O script passou a devolver `127.0.0.1`.

Depois destas execuções, o `replica-probe.sh` passou a falhar se alguma réplica pedida não estiver saudável; antes, deixava-a fora da verificação sem avisar. Nas execuções acima estavam todas (10 em 10).

Verificação adicional nos artefactos gerados: pesquisa por passwords e `Bearer eyJ` nos ficheiros XML/JSON → **0 ocorrências** (`NO_SECRETS_IN_REPORTS`).

*(Estas execuções foram lançadas à mão. As do pipeline, em que a falha trava a promoção, estão na secção 6.)*

---

## 5. Análise crítica (cobertura, riscos, alternativas e manutenção)

### Falsos positivos e mitigações

| Risco | Causa típica | Mitigação implementada |
|---|---|---|
| Arranque lento (*cold start* JVM/Spring) | Sondagem antes de o contexto estar pronto | *Polling* de `/actuator/health/readiness` com `--retries 15` e `--retry-interval 2` |
| HTTP `400` inesperado em URLs internas | Contentores Docker com `_` no *hostname* rejeitados pelo Tomcat | Envio automático de `Host: localhost` quando o *hostname* contém `_` (e `--host-header` explícito) |
| Dados de *bootstrap* ausentes | Base de dados limpa sem o perfil `bootstrap` | ISBN configurável via `--bootstrap-isbn` e falha explícita no check afetado |
| Picos transitórios de latência em *runners* partilhados | Garbage collection / contenção de CPU no Jenkins | `--max-latency-ms` é opcional e parametrizável (desligado nos *smoke tests*, ativo só como *gate* de SLA/Canary) |
| Relatórios antigos reutilizados por engano | Workspace Jenkins persistente entre builds | Limpeza explícita dos ficheiros XML/JSON antes de executar o script |

### Falsos negativos e limites de cobertura

- **Validação *read-only* por omissão:** exceto a cópia opcional de `--write-probe-isbn`, não executa escritas nem Sagas completas (RF1/RF2/RF3) para não poluir dados reais nem disparar eventos Outbox — logo regressões exclusivas de escrita/RabbitMQ/Outbox são apanhadas pelos testes de integração e contratos CDC (`#41`).
- **Cópias locais do `lms-lendings`:** a suite não deteta cópias de leitores ou de livros vazias, porque nenhum endpoint de leitura as expõe. Num ambiente limpo, passou com o serviço incapaz de criar empréstimos (`404`, leitor desconhecido). O *snapshot* de leitores do `lms-readers` corrige essa causa, mas a suite continua a não a detetar.
- **Múltiplas réplicas atrás do load balancer (≥2 em Staging/Prod):** a suite já verifica `/actuator/health/readiness` e `/actuator/info` em **todas as URLs de réplica** passadas via `--service-url`. Porém, nos pedidos HTTP via gateway, o load balancer pode encaminhar apenas para 1 réplica saudável — mitigado com `--probe-count > 1` (mas sem garantia determinística de *hit* em todas as réplicas).
- **Latência e concorrência:** poucos probes sequenciais não detetam gargalos sob carga (`>Y`), que ficam cobertos pelas campanhas `k6` (`#54`).
- **Contas de teste:** não existe conta `ADMIN` no *bootstrap*; rotas `/api/admin/users/**` são validadas apenas quanto à rejeição (`401`/`403`).

### Alternativas avaliadas

| Alternativa | Prós | Contras | Decisão |
|---|---|---|---|
| **Bash + `curl` + `jq`** (estilo P1 [`smoke-test.sh`](../../../../Projeto_1/deploy/smoke-test.sh)) | Simples para 2 URLs | Frágil em Jenkins Windows (`bat`), sem JUnit XML nativo, difícil estruturar validações JSON complexas | Rejeitada para P2 |
| **Python 3 (*stdlib*) + JUnit XML/JSON** | Zero dependências, idêntico em Windows/Linux, gera *Test Result* no Jenkins, fácil testar com `unittest` | Exige Python 3 no agente (já necessário para `campaigns/common/summarize-run.py`) | **Adotada** |
| **Postman / Newman** | Coleções visuais | Mais uma dependência Node/npm e ficheiros JSON difíceis de rever em *diff* | Rejeitada |
| **k6 também para smoke** | Reutiliza a ferramenta de carga | Vocacionado para carga/métricas agregadas, menos claro para asserções RBAC/contrato e sem JUnit nativo | Rejeitada (reservado a `#54`/`#55`/`#56`) |

### Custo, manutenção e melhorias fundamentadas

- **Execução:** com os 4 serviços em *Staging*, o *smoke* demorou `1,4 s` (`7,0 s` na 1.ª corrida, com os serviços ainda frios) e a pós-deploy `5,6 s`; no Jenkins, por serviço, `0,9–1,7 s` e `1,8–3,8 s` — impacto negligenciável face aos `20–41 min` do pipeline de promoção.
- **Manutenção:** quando um contrato REST mudar ou um novo serviço for adicionado, basta estender `ALL_SERVICES` em [`common.py`](../../../ci/validation/common.py), os *checks* respetivos e o *mock* em [`test_validation_scripts.py`](../../../ci/validation/test_validation_scripts.py).
- **Melhorias já aplicadas a partir da medição:** uso de `127.0.0.1` em vez de `localhost` no `replica-probe.sh` (reduziu o *smoke* no Windows de `61 s` para `~1 s` ao evitar *timeouts* IPv6 `::1`), *fail-closed* quando falta `--service-url` com `--expected-commit`/`health-down`, e verificação obrigatória de todas as réplicas saudáveis no `replica-probe.sh`.
- **Melhorias futuras identificadas:**
  1. **Verificação multi-réplica em servidor remoto (`#45`):** hoje o `replica-probe.sh` abre portas em `127.0.0.1` no motor Docker local; num servidor remoto, a melhoria natural é correr o container da suite dentro da rede `edge` do *stack* (ou abrir túnel SSH temporário) para validar `/actuator/info` por réplica sem expor portas públicas.
  2. **Deteção de projeções locais vazias no `lms-lendings`:** adicionar um *endpoint* de diagnóstico *read-only* (ou contagem de projeções em `/actuator/health`) permitiria à suite apanhar ambientes onde o *snapshot* inicial de leitores/livros ainda não chegou.
  3. **Paralelismo entre serviços:** com 4 serviços o tempo sequencial (`1,4–7,0 s` em `--service all`) é aceitável, mas com mais microserviços ou `--probe-count` mais alto compensa correr as verificações por serviço em *threads* (`concurrent.futures.ThreadPoolExecutor`, ainda só *stdlib*).

---

## 6. Execução no Pipeline (Jenkins do grupo)

| *Build* | Dev | *Staging* | Produção | Resultado |
|---|---:|---:|---:|---|
| [`lms-books-cd` #1](evidence/jenkins/lms-books-cd-1/) | 9/9 | 13/13 | 19/19 | Promovido |
| [`lms-authnusers-cd` #1](evidence/jenkins/lms-authnusers-cd-1/) | 6/6 | 8/8 | 13/13 | Promovido, com aprovação manual |
| [`lms-books-cd` #2](evidence/jenkins/lms-books-cd-2/) | 9/9 | **13/14** | — | Falha induzida: produção bloqueada *(a reposição de Staging falhou por defeito no `environment.sh`, corrigido e validado no #5)* |
| [`lms-books-cd` #5](evidence/jenkins/lms-books-cd-5/) | 9/9 | **13/14** | — | Falha induzida: produção bloqueada, e *Staging* reposto na versão anterior e validado com 13/13 |
| [`lms-books-cd` #8](evidence/jenkins/lms-books-cd-8/) | 9/9 | 13/13 | 19/19 | Promovido: última versão do `lms-books` em produção |
| [`lms-authnusers-cd` #5](evidence/jenkins/lms-authnusers-cd-5/) | 6/6 | 8/8 | 13/13 | Promovido, com aprovação manual: última versão do `lms-authnusers` em produção |

A validação pós-deploy é usada em três fluxos:

- **Promoção (`#44`):** verifica a produção depois de cada *deploy*.
- **Canary (`#49`):** decidiu 6 das 9 execuções oficiais da [campanha](../rollout-release/canary-rollout.md#3-resultados), com a `v1.0-frozen`: 3 promovidas e 3 com falha induzida, revogadas a 10 %. Nas outras 3, a candidata não ficou pronta e foi abortada antes de a suite correr. Os *builds* #1 a #4 do `lms-books-canary` são anteriores e usaram o `validate-release.sh`.
- **Blue/Green (`#48`):** valida a cor nova antes da troca, na [campanha oficial em Swarm local](../rollout-release/blue-green-rollout.md#53-campanha-oficial-v10-frozen): correu em 9 das 12 execuções e rejeitou a versão com falha nas 3 repetições. Nas outras 3, a candidata não chegou a ficar pronta. Correu também no [Jenkins](../rollout-release/blue-green-rollout.md#54-builds-no-jenkins), onde a validação depois da troca fez reverter a versão no #2.
