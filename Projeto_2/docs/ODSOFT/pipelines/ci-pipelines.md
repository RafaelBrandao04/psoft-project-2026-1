# Pipelines de CI dos microserviços

Issue [#42](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/42). Critérios ODSOFT 1.1, 1.2, 1.3, 1.5 e 2.2.

## Estrutura

| Ficheiro | Papel |
|---|---|
| [`ci/service-pipeline.groovy`](../../ci/service-pipeline.groovy) | Passos partilhados (carregado com `load`, como o `jenkins-deploy.groovy` do P1). Funciona em agentes Windows (`bat`) e Linux (`sh`). |
| `services/<serviço>/Jenkinsfile` | Pipeline de cada serviço: só define `SERVICE` e `SERVICE_DIR` e chama o groovy partilhado. |
| `services/<serviço>/pom.xml` | Toda a configuração de testes, cobertura, mutação e análise estática. |
| `services/<serviço>/spotbugs-exclude.xml` | Regras versionadas do SpotBugs (exclusões justificadas). |
| `services/<serviço>/.dockerignore` | O contexto da imagem leva só o JAR. |

Um job por serviço: `lms-books-ci`, `lms-authnusers-ci` e `lms-readers-ci`. Cada um só corre quando há alterações na pasta do serviço ou em `Projeto_2/ci/`: as *Included Regions* do job filtram o push e a etapa `Prepare` volta a confirmar pelo changelog.

## Etapas

| Etapa | O que faz | Evidência no Jenkins |
|---|---|---|
| Prepare | Carrega o groovy, deteta alterações, regista o commit. | Log com o SHA e os ficheiros alterados. |
| Build, Test & Analyse | Um só `mvnw -B clean verify`: testes unitários + JaCoCo, PIT nas classes de domínio, empacotamento, testes de integração, SpotBugs. | *Test Result* (JUnit), *Coverage* (JaCoCo e PIT), artefactos `target/site/jacoco`, `target/pit-reports`, `target/spotbugs*.xml`. |
| Container Image | `docker build` com tag `<versão do pom>-<commit curto>` e etiquetas OCI (`revision`, `version`, `source`). Confirma que a etiqueta `revision` é o commit e que a imagem arranca o Java e tem o JAR. | Log do build, ID da imagem, descrição do build com a tag. |
| Publish Image (só `main`) | Login no registo, `push`, leitura do digest, remoção da cópia local e `pull` por digest; o ID tem de ser igual ao da imagem construída. | Log do push e do pull, `image/image.properties` (arquivado com *fingerprint*). |

O `image.properties` (serviço, imagem, tag, digest, commit, build) é o que os jobs de deploy da [#44](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/44) vão copiar, tal como o `release.properties` no P1.

## Condições de progressão

O pipeline pára na primeira condição que falhe; nada é publicado.

| Verificação | Condição | Valor atual (26/12) |
|---|---|---|
| Testes unitários e de integração | 0 falhas | books 54, authnusers 17, readers 26 + 20 |
| Mutação (PIT, classes de domínio) | *mutation score* ≥ limiar: books 45 %, authnusers 30 %, readers 50 % | books 49 %, authnusers 34 %, readers 80 % |
| Análise estática (SpotBugs, esforço máximo) | 0 ocorrências de prioridade Medium ou High fora das exclusões | 0 nos três |
| Imagem | etiqueta `revision` = commit do build; Java e JAR presentes | — |
| Registo | digest encontrado e `pull` com o mesmo ID | — |

Os limiares de mutação ficam uns pontos abaixo do valor atual de cada serviço: impedem que a suite piore sem bloquear o trabalho em curso. Sobem à medida que se acrescentam testes de domínio.

**Verificação falhada (real):** na primeira execução com o SpotBugs a bloquear, o `lms-books` falhou com 8 ocorrências e o `lms-authnusers` com 7 (ex.: `DM_DEFAULT_ENCODING`, `DCN_NULLPOINTER`, `DLS_DEAD_LOCAL_STORE`, `SE_BAD_FIELD`). Foram corrigidas no código em vez de excluídas; a lista está em [system-fixes](system-fixes/system-fixes.md).

### Como induzir uma falha (para a demonstração)

| Falha | Como | Resultado esperado |
|---|---|---|
| Teste unitário | trocar uma asserção num teste de `model` | `BUILD FAILURE` no surefire; nenhuma imagem |
| Mutação | apagar testes de `model` até o *score* ficar abaixo do limiar | `Mutation score of X is below threshold of Y` |
| Análise estática | `new InputStreamReader(stream)` sem *charset* | SpotBugs `DM_DEFAULT_ENCODING`, `failed with 1 bugs` |
| Registo | credencial `ghcr-credentials` com token inválido | `docker login` falha, sem push; o segredo aparece mascarado |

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

   Com *GitHub hook trigger for GITScm polling* ativo, como o `lms-dev` do P1.
4. Na primeira publicação o GitHub cria o pacote como privado: em **GitHub → Packages → <serviço> → Package settings** mudar para público, ou fazer `docker login ghcr.io` no destino antes do `pull`.

## Build local

```bash
cd Projeto_2/services/lms-books
./mvnw -B clean verify            # igual ao Jenkins
./mvnw -B clean verify -Punit-only # rápido: sem PIT nem SpotBugs
```
