# Pipelines de CI dos microserviços

Issue [#42](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/42) (e a parte de CI da [#41](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/41)). Critérios ODSOFT 1.1, 1.2, 1.3, 1.4, 1.5 e 2.2.

## Estrutura

| Ficheiro | Papel |
|---|---|
| [`ci/service-pipeline.groovy`](../../../ci/service-pipeline.groovy) | Passos partilhados (carregado com `load`, como o `jenkins-deploy.groovy` do P1). Funciona em agentes Windows (`bat`) e Linux (`sh`). |
| `services/<serviço>/Jenkinsfile` | Pipeline de cada serviço: só define `SERVICE` e `SERVICE_DIR` e chama o groovy partilhado. |
| `services/<serviço>/pom.xml` | Toda a configuração de testes, cobertura, mutação e análise estática. |
| `services/<serviço>/spotbugs-exclude.xml` | Regras versionadas do SpotBugs (exclusões justificadas). |
| `services/<serviço>/.dockerignore` | O contexto da imagem leva só o JAR. |

Um job por serviço: `lms-books-ci`, `lms-authnusers-ci`, `lms-readers-ci` e `lms-lendings-ci`. Cada um só corre quando há alterações na pasta do serviço ou em `Projeto_2/ci/`: as *Included Regions* do job filtram o push e a etapa `Prepare` volta a confirmar pelo changelog. Um *build* manual, ou o que se segue a um que falhou, corre sempre. Um *build* saltado fica `NOT_BUILT`, para que o último `SUCCESS` do job tenha sempre uma imagem publicada.

## Etapas

| Etapa | O que faz | Evidência no Jenkins |
|---|---|---|
| Prepare | Carrega o groovy, deteta alterações, regista o commit. | Log com o SHA e os ficheiros alterados. |
| Build, Test & Analyse | Um só `mvnw -B clean verify`: testes unitários + JaCoCo, PIT nas classes de domínio, empacotamento, testes de integração, SpotBugs. | *Test Result* (JUnit), *Coverage* (JaCoCo e PIT), artefactos `target/site/jacoco`, `target/pit-reports`, `target/spotbugs*.xml`. |
| Contracts | Publica no Pact Broker os *pacts* que o serviço escreveu como consumidor e verifica-o como fornecedor contra os *pacts* dos seus consumidores, publicando o resultado. Ver [Contratos](#contratos-pact-broker). | Log do `pact-broker publish` e da verificação (`Verifying a pact between …`), resultados no Broker. |
| Container Image | `docker build` com tag `<versão do pom>-<commit curto>` e etiquetas OCI (`revision`, `version`, `source`). Confirma que a etiqueta `revision` é o commit e que a imagem arranca o Java e tem o JAR. | Log do build, ID da imagem, descrição do build com a tag. |
| Publish Image (só `main`) | Login no registo, `push`, leitura do digest, remoção da cópia local e `pull` por digest; o ID tem de ser igual ao da imagem construída. | Log do push e do pull, `image/image.properties` (arquivado com *fingerprint*). |

O `image.properties` (serviço, imagem, tag, digest, commit, build) é o que os jobs de [promoção](promotion.md) ([#44](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/44)) copiam, tal como o `release.properties` no P1.

## Condições de progressão

O pipeline pára na primeira condição que falhe; nada é publicado.

| Verificação | Condição | Valor atual (28/12) |
|---|---|---|
| Testes unitários e de integração | 0 falhas | books 197 + 26 (+1 desativado, o caso de falha controlada), authnusers 58, readers 50 + 30, lendings 106 + 38 |
| Mutação (PIT, classes de domínio) | *mutation score* ≥ `pit.mutation.threshold`: books 60 %, authnusers 75 %, readers 70 %, lendings 70 % | books 77 %, authnusers 92 %, readers 85 %, lendings 98 % |
| Análise estática (SpotBugs, esforço máximo) | 0 ocorrências com prioridade ≥ `spotbugs.threshold` (Medium) fora das exclusões | 0 nos quatro |
| Contratos (Broker) | verificação de todos os *pacts* já verificados antes (`main` e versões em ambientes) sem falhas | 15 *pacts*, 60 interações verificadas no Jenkins (30/12), 9 delas [REST](cdc-contracts.md#32-contrato-rest-entre-lms-readers-e-lms-authnusers), e um *build* bloqueado por um contrato incompatível ([registo](cdc-contracts.md#45-verificação-e-bloqueio-na-ci-jenkins-2026-12-30)) |
| Imagem | etiqueta `revision` = commit do build; Java e JAR presentes | — |
| Registo | digest encontrado e `pull` com o mesmo ID | — |

Os limiares de mutação ficam abaixo do valor atual de cada serviço: impedem que a suite piore sem bloquear o trabalho em curso, e sobem quando a suite melhora (`lms-books` passou de 45 % para 60 %, `lms-authnusers` de 30 % para 75 % e `lms-readers` de 50 % para 70 % depois da análise abaixo).

**Verificação falhada (real):** na primeira execução com o SpotBugs a bloquear, o `lms-books` falhou com 8 ocorrências e o `lms-authnusers` com 7 (ex.: `DM_DEFAULT_ENCODING`, `DCN_NULLPOINTER`, `DLS_DEAD_LOCAL_STORE`, `SE_BAD_FIELD`). Foram corrigidas no código em vez de excluídas; a lista está em [system-fixes](../system-fixes/system-fixes.md).

### Casos de falha controlada

Cada job tem o parâmetro `MAVEN_ARGS` (**Build with Parameters**), que só aceita *flags* `-Dchave=valor` e é acrescentado ao `mvnw -B clean verify`. Os limiares estão no `pom.xml` como propriedades, por isso um `-D` torna um *gate* mais exigente sem alterar código. Um build com `MAVEN_ARGS` nunca publica a imagem. Os registos dos *builds* estão em [`evidence/jenkins/`](evidence/jenkins/README.md).

| Gate | `MAVEN_ARGS` | *Build* | Resultado (Jenkins, 28/12, `lms-books`) |
|---|---|---|---|
| Testes unitários (1.2) | `-Dci.controlled-failure=unit-test` | `lms-books-ci` #13 | `Tests run: 198, Failures: 1` em [`CiControlledFailureTest`](../../../services/lms-books/src/test/java/pt/psoft/g1/psoftg1/CiControlledFailureTest.java), que afirma o contrário de uma regra do domínio (ISBN com dígito de controlo errado); `BUILD FAILURE` no surefire |
| Mutação (1.3) | `-Dpit.mutation.threshold=90` | `lms-books-ci` #14 | `Mutation score of 76 is below threshold of 90`; `BUILD FAILURE` |
| Análise estática (1.1) | `-Dspotbugs.threshold=Low` | `lms-books-ci` #15 | `failed with 10 bugs`; `BUILD FAILURE` |
| Registo (2.2) | — (credencial `ghcr-credentials` com token inválido) | local, 26/12 | `docker login` falha, sem push; o token aparece mascarado |

Nos *builds* #13 a #15 as etapas *Contracts*, *Container Image* e *Publish Image* foram saltadas, e o último *build* com sucesso continua a ser o #12: um *deploy* nunca apanha uma versão que falhou. O #12, com o mesmo código do serviço e sem `MAVEN_ARGS`, passa em todas.

### Análise: SpotBugs abaixo de Medium

As 10 ocorrências do `lms-books-ci` #15 (`-Dspotbugs.threshold=Low`):

| Ocorrência | Local | Classificação |
|---|---|---|
| `URF_UNREAD_FIELD`, `UPM_UNCALLED_PRIVATE_METHOD` (4) | `Bootstrapper`, `GenreRepoCustomImpl`, `FileStorageService` | Real: código morto do serviço fornecido, das estatísticas comentadas. Sem efeito em execução. |
| *Redundant nullcheck* (3) | `CatalogProjectionListener.pause/resume`, `OutboxRelay.awaitBrokerConfirm` | Falso positivo: os pacotes do Spring AMQP estão marcados `@NonNullApi`, mas `getListenerContainer` devolve o resultado de um `Map.get` e o motivo de um *confirm* pode vir a `null`. Sem o teste havia `NullPointerException`. |
| *Load of known null value* (1) | `CrossRefAdapter.mapFromJson` | Intencional: a CrossRef não tem capas, por isso passa `null` com nome (`thumbnailUrl`). |
| `PZLA_PREFER_ZERO_LENGTH_ARRAYS` (1) | `FileStorageService.getFile` | Escolha de desenho: os chamadores testam `null`. |
| `SE_NO_SERIALVERSIONID` (1) | `Isbn` | Falso positivo na prática: é um `@Embeddable` JPA, nunca serializado com Java *serialization*. |

Na primeira análise (26/12) eram 11. Cinco desapareceram com a sincronização antiga entre réplicas, que a Outbox e o CQRS substituíram (`#35`): três `catch (Exception)` que engoliam erros e dois `null` explícitos.

O *gate* fica em Medium porque é aí que estão os defeitos que justificam parar o pipeline; os de prioridade Low ficam no relatório arquivado. As exclusões do [`spotbugs-exclude.xml`](../../../services/lms-books/spotbugs-exclude.xml) são três padrões de falso positivo comuns aos serviços: `EI_EXPOSE_REP*` (entidades JPA e injeção de dependências), `CT_CONSTRUCTOR_THROW` (objetos de valor que validam no construtor) e o código gerado (`*MapperImpl`, *builders*).

### Análise: mutantes sobreviventes

| Serviço | Mutantes | Mortos | Sobreviventes | Sem cobertura | *Score* |
|---|---:|---:|---:|---:|---:|
| `lms-books` (antes) | 183 | 104 | 14 | 65 | 57 % |
| `lms-books` (depois) | 184 | 125 | 1 | 58 | 68 % |
| `lms-books` (com o CQRS da `#35`, 27/12) | 221 | 161 | 1 | 59 | 73 % |
| `lms-books` (com o Beta da `#51`, `lms-books-ci` #14) | 277 | 211 | 4 | 62 | 76 % |
| `lms-books` (depois, 28/12) | 277 | 213 | 2 | 62 | 77 % |
| `lms-authnusers` (antes) | 74 | 25 | 9 | 40 | 34 % |
| `lms-authnusers` (só com `lombok.config`) | 44 | 20 | 4 | 20 | 45 % |
| `lms-authnusers` (depois, 27/12) | 44 | 38 | 0 | 6 | 86 % |
| `lms-readers` (antes) | 161 | 128 | 7 | 26 | 80 % |
| `lms-readers` (depois, 27/12) | 161 | 133 | 4 | 24 | 83 % |
| `lms-lendings` (`lms-lendings-ci` #1) | 220 | 215 | 3 | 2 | 98 % |

**`lms-books`.** Os 14 sobreviventes vinham de casos que os testes não exercitavam:
- o único ISBN-10 válido terminava em 0, o que escondia os mutantes aritméticos e de ciclo;
- nenhum teste usava um comprimento exatamente no limite (título, descrição, biografia, género);
- ninguém verificava o estado de um `Book` depois de construído.

[`CatalogueValueBoundariesTest`](../../../services/lms-books/src/test/java/pt/psoft/g1/psoftg1/bookmanagement/model/CatalogueValueBoundariesTest.java) cobre esses casos e matou 13 deles. Pelo caminho encontrou um defeito real: `Book.getDescription()` lançava `NullPointerException` para livros sem descrição, o que dava `500` no `GET`. Está corrigido e registado em [system-fixes](../system-fixes/system-fixes.md).

O que sobra é um **mutante equivalente**: em `GenreConsolidation.truncate`, trocar `length() <= 500` por `< 500` só muda o caso de exatamente 500 caracteres, em que `substring(0, 500)` devolve o mesmo texto. Nenhum teste o pode matar.

A release Beta trouxe mais três. Dois eram falhas dos testes, já cobertas em [`ReleaseAudienceTest`](../../../services/lms-books/src/test/java/pt/psoft/g1/psoftg1/shared/release/ReleaseAudienceTest.java): um utilizador em branco tem de dar `null` e não texto vazio (`Cohort.normalise`), e um *subject* do JWT começado por vírgula (`Features.userOf`). O terceiro é equivalente: em `FeatureRelease.audience`, um conjunto vazio trocado por outro conjunto vazio.

**`lms-authnusers` e `lms-readers`** (serviços do Daniel — atualizados em 27/12 na `#37`):
- `lms-authnusers`: adicionado [`UserModelTest`](../../../services/lms-authnusers/src/test/java/pt/psoft/g1/psoftg1/usermanagement/model/UserModelTest.java) (estado de `User`/`Reader`/`Librarian`, `Password.validate` e `Role`) e [`lombok.config`](../../../services/lms-authnusers/lombok.config) (`lombok.addLombokGeneratedAnnotation = true`), eliminando todos os 9 mutantes sobreviventes (**0 sobreviventes**, 86 % de *mutation score*, 100 % *test strength*). Os 34 % e os 86 % não têm a mesma base: o `lombok.config` retira 30 mutantes de código gerado (74 → 44) e, sozinho, leva o *score* a 45 %; a subida de 45 % para 86 % vem dos testes.
- `lms-readers`: adicionados testes em [`ReaderDetailsTest`](../../../services/lms-readers/src/test/java/pt/psoft/g1/psoftg1/readermanagement/model/ReaderDetailsTest.java) para `consolidateInterestGenre` devolver `false` quando o leitor não tem o género de origem para o limite exato de 12 anos em `BirthDate` e para a compensação da RF1 (`revertInterestGenre` mantém os outros interesses e não duplica o género de origem) (83 %, 97 % *test strength*).

## Contratos (Pact Broker)

Os contratos de cada serviço e as convenções estão no [catálogo de eventos, secção 4](../../ARQSOFT/system-to-be/domain-events-catalog.md#4-alinhamento-com-os-contratos-cdc--pact-issue-12). Aqui fica o que o *pipeline* faz com eles.

| Passo | Como | Porquê |
|---|---|---|
| *Pacts* do próprio *build* | No `verify`: os testes `*CDCDefinitionTest` escrevem `target/pacts` e os `*CDCIT` verificam-nos contra o código real. | Um contrato partido entre os dois papéis do `lms-books` (*command*/*query*) falha logo aqui, sem Broker. |
| Publicação | `pact-broker publish` (imagem `pactfoundation/pact-cli:1.5.0.5`), versão = SHA do *commit*, *branch* do *build*, link para o *build*. | Os fornecedores verificam a versão exata que vai ser instalada. |
| Verificação do fornecedor | `mvnw failsafe:integration-test` só dos `*FromPactBrokerCDCIT`, com `pact.provider.version` = SHA e `pact.verifier.publishResults=true`. Seletores: `mainBranch` + `deployedOrReleased`. *Pending pacts* ativos. | Uma alteração que parte um contrato já verificado pára o *build* antes da imagem. Uma expectativa nova de um consumidor não pára o fornecedor: fica pendente e é o `can-i-deploy` do consumidor que o bloqueia. |
| `can-i-deploy` / `record-deployment` | `ci.canIDeploy(env)` e `ci.recordDeployment(env)`, para todos os `PACTICIPANTS` do serviço (no `lms-books`: `lms-books` e `lms-books-query`). | Antes e depois de cada *deploy* nos *pipelines* da [#44](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/44). |

As credenciais do Broker entram só por `withCredentials` (`PACT_BROKER_USERNAME`/`PACT_BROKER_PASSWORD`). O contentor do CLI e o verificador do Pact leem-nas do ambiente, por isso nunca aparecem numa linha de comando. Um serviço sem *pacts* e sem `*FromPactBrokerCDCIT` salta a etapa sem precisar do Broker.

**Ensaio completo com os 3 serviços (27/12), no Broker de `infra/PactDockerCompose.yml`** (detalhe em [cdc-contracts.md](cdc-contracts.md)):
1. Publicação dos 9 *pacts* (`lms-books` 4, `lms-readers` 3, `lms-authnusers` 2) com versão ligada ao SHA do *commit*.
2. Verificação dos 4 fornecedores ativos (`lms-books`, `lms-books-query`, `lms-readers`, `lms-authnusers`), com resultados publicados no Broker (13 interações verificadas com sucesso; `lms-authnusers → lms-readers` RF2 tratado como `[PENDING]` até `#38`).
3. Após `record-deployment` em `development`:
   - `can-i-deploy` de `lms-books` + `lms-books-query` para `development` **aceite ignorando apenas `lms-lendings`** (`lms-readers` já não entra em `PACT_CAN_I_DEPLOY_IGNORE`!);
   - `can-i-deploy` de `lms-readers` e de `lms-authnusers` **recusado** enquanto a expectativa `lms-authnusers → lms-readers` (`ReaderClosureCancelled`, `#38`) estiver falhada.
4. **Duas falhas *breaking* contra contratos já verificados na `main`:** renomear `updatedReadersCount` em `GenreConsolidationReadersUpdated` (`lms-readers`) e alterar a `routingKey` de `UserUpdated` (`lms-authnusers`) fizeram falhar a etapa `Contracts` (`BUILD FAILURE`), antes da construção de imagem.

**O `lms-lendings` já verificou no Broker os *pacts* dos outros três (`lms-lendings-ci` #1).** Só é preciso `PACT_CAN_I_DEPLOY_IGNORE=lms-lendings` enquanto não estiver instalado no ambiente de destino; depois a lista fica vazia. Para o `lms-readers` e o `lms-authnusers` é também preciso que o Broker tenha a verificação de `ReaderClosureCancelled`, implementado na `#38` e verificado pela etapa `Contracts` a `2026-12-30` ([registo](cdc-contracts.md#45-verificação-e-bloqueio-na-ci-jenkins-2026-12-30)); num Broker sem essa verificação, os dois são recusados. Acrescentar `lms-readers` à lista não é solução, porque esconderia também os contratos já verificados com o `lms-books`.

## Registo de contentores

GitHub Container Registry: `ghcr.io/rafaelbrandao04/<serviço>`. Escolhido por estar junto do repositório (a etiqueta `source` liga o pacote ao repo) e por ser acessível a partir do servidor Docker remoto, o que um registo local não seria.

- As credenciais estão no Jenkins (`ghcr-credentials`, *Username with password*, store System) e entram só via `withCredentials`, com o token mascarado no log.
- O login usa `--password-stdin` e uma configuração Docker temporária dentro do workspace (`DOCKER_CONFIG`), apagada no fim de cada build: o token não fica guardado no perfil do serviço Jenkins. Essa configuração já traz uma entrada `auths` para o registo; sem ela o Docker no Windows guarda o login no Gestor de Credenciais (`wincred`), que é um só para todos os jobs do serviço, e o `logout` de um build apagava o login de outro a correr em paralelo (foi o que falhou na 1.ª execução: `pull` *unauthorized* no `lms-books` e *push* `denied` no `lms-authnusers`).
- Nenhuma imagem usa `:latest`; a mesma tag aponta sempre para o mesmo commit.

## Configuração no Jenkins

1. **Manage Jenkins → System → Global properties → Environment variables** (além do `JAVA_HOME` já existente):

   | Nome | Valor |
   |---|---|
   | `PATH+DOCKER` | `C:\Users\lenovo\AppData\Local\Programs\DockerDesktop\resources\bin` |
   | `DOCKER_CLI_PLUGINS_DIR` | `C:\Users\lenovo\AppData\Local\Programs\DockerDesktop\resources\cli-plugins` |

   O Docker Desktop está instalado por utilizador; o serviço Jenkins (LocalSystem) tem acesso ao *pipe* `docker_engine`, só precisa de encontrar o `docker.exe` e o `buildx`.
2. **Credentials → System → Global → Add**: *Username with password*, ID `ghcr-credentials`, utilizador do GitHub e um *token (classic)* com `write:packages`.
3. **Um job Pipeline por serviço** (*Pipeline script from SCM*, Git, repo do grupo, branch `*/main`):

   | Job | Script Path | Included Regions |
   |---|---|---|
   | `lms-books-ci` | `Projeto_2/services/lms-books/Jenkinsfile` | `Projeto_2/services/lms-books/.*` e `Projeto_2/ci/.*` |
   | `lms-authnusers-ci` | `Projeto_2/services/lms-authnusers/Jenkinsfile` | `Projeto_2/services/lms-authnusers/.*` e `Projeto_2/ci/.*` |
   | `lms-readers-ci` | `Projeto_2/services/lms-readers/Jenkinsfile` | `Projeto_2/services/lms-readers/.*` e `Projeto_2/ci/.*` |
   | `lms-lendings-ci` | `Projeto_2/services/lms-lendings/Jenkinsfile` | `Projeto_2/services/lms-lendings/.*` e `Projeto_2/ci/.*` |

   Com *GitHub hook trigger for GITScm polling* ativo, como o `lms-dev` do P1.
4. **Pact Broker:** sobe com `docker compose -p pact-broker -f infra/PactDockerCompose.yml up -d --wait` (a partir de `Projeto_2/`) e os ambientes criam-se com `./infra/pact/create-environments.sh`, que pode correr várias vezes. Volta a subir com o Docker; se estiver parado, a etapa *Contracts* falha e a imagem não é publicada. Num Broker vazio, o `lms-readers-ci` tem de correr antes do `lms-authnusers-ci` ([ordem](cdc-contracts.md#45-verificação-e-bloqueio-na-ci-jenkins-2026-12-30)). Depois, em **Credentials → System → Global → Add**: *Username with password*, ID `pact-broker-credentials`, com o utilizador e a *password* do Broker. Se o Broker não estiver em `http://localhost:9292`, define-se `PACT_BROKER_URL` nas variáveis globais.
5. Na primeira publicação o GitHub cria o pacote como privado: em **GitHub → Packages → <serviço> → Package settings** mudar para público, ou fazer `docker login ghcr.io` no destino antes do `pull`.

## Build local

```bash
cd Projeto_2/services/lms-books
./mvnw -B clean verify            # igual ao Jenkins
./mvnw -B clean verify -Punit-only # rápido: sem PIT nem SpotBugs
```
