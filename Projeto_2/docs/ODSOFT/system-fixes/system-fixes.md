# Correções aos microserviços fornecidos

Correções feitas ao `lms-books` e ao `lms-authnusers` dos docentes, fora do âmbito dos requisitos do P2, para o ambiente base funcionar ([#30](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/30)).

| # | Problema | Correção |
|---|---|---|
| 1 | O `mvnw` dos serviços é o wrapper antigo, que precisa de `.mvn/wrapper/maven-wrapper.jar`; os repositórios originais não trazem a pasta `.mvn`, por isso `./mvnw` falhava (`MavenWrapperMain` não encontrado). | Wrapper 3.3.4 *only-script* igual ao do P1 (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`, Maven 3.9.9). |
| 2 | Os `Dockerfile` usam `openjdk:21-jdk-slim`, que já não existe no Docker Hub. | `eclipse-temurin:21.0.5_11-jre-alpine` (build: `maven:3.9.9-eclipse-temurin-21-alpine`). |
| 3 | O `Dockerfile` do `lms-books` copia `LMSBooks-0.0.1-SNAPSHOT.jar`, mas o `pom.xml` está na versão `2.0.2`. | `COPY target/LMSBooks-*.jar`; o mesmo padrão no `lms-authnusers`. |
| 4 | O `lmsbooks_1` corre com o perfil `instance1`, que aponta a BD e o RabbitMQ para `0.0.0.0` e a porta para 8088: só funciona fora do Docker. | No compose, `SPRING_DATASOURCE_URL`, `SPRING_RABBITMQ_HOST` e `SERVER_PORT` sobrepõem-se ao perfil. |
| 5 | As BDs `books_1`, `books_2` e `users_1` tinham de ser criadas à mão com `psql`. | [`infra/postgres-init/`](../../../infra/postgres-init/) cria-as na inicialização do Postgres. |
| 6 | Imagens com `:latest` ou tags flutuantes (`postgres`, `rabbitmq:3-management`, `pact-broker`, `lmsbooks`, `lmsusers`). | Versões fixas; as imagens dos serviços seguem a versão do `pom.xml`. |
| 7 | `infra/traefik.yml` com flags repetidas e uma entrada de porta inválida (`- mode: host`). | Removidas. |
| 8 | `build.context: ..` nos compose de `infra/lms-*`, que deixou de apontar para o código depois da reorganização do repositório. | `../../services/<serviço>`. |

## Ocorrências do SpotBugs corrigidas ([#42](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/42))

Apareceram na primeira execução com a análise estática a bloquear o pipeline (ver [ci-pipelines](../pipelines/ci-pipelines.md)).

| Serviço | Ocorrência | Correção |
|---|---|---|
| books, authnusers | `DM_DEFAULT_ENCODING` em `ForbiddenNameServiceImpl` | `InputStreamReader` com `StandardCharsets.UTF_8`. |
| books, authnusers | `SS_SHOULD_BE_STATIC` em `ApiNinjasConfig` (`VERSION`, `HEADER`) | `static final`. |
| books | `URF_UNREAD_FIELD` `count` em `BookEventsRabbitmqPublisherImpl` | Campo removido. |
| books | `DCN_NULLPOINTER` em `BookServiceImpl.removeBookPhoto` | Verificação de `null` em vez de apanhar `NullPointerException`. |
| books | `DLS_DEAD_LOCAL_STORE` em `Bootstrapper.createLendings` | Método removido (nunca era chamado; os empréstimos não são deste serviço). |
| books | `DLS_DEAD_LOCAL_STORE` e `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` em `FileStorageService.getRequestPhoto` | Sem variável morta; sem nome de ficheiro, a extensão vem do *content type*. |
| authnusers | `URF_UNREAD_FIELD`, `SS_SHOULD_BE_STATIC` em `Password` e `DLS_DEAD_LOCAL_STORE` em `User.setPassword` | `Password.validate(...)` estático: valida sem guardar a password em claro. |
| authnusers | `SE_BAD_FIELD` (`User` é `Serializable`, `Name` não) | `Name implements Serializable`. |

## Primeira execução dos pipelines de CI ([#42](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/42))

| Problema | Correção |
|---|---|
| Builds em paralelo partilhavam o login no GHCR: com um `config.json` vazio o Docker guarda as credenciais no `wincred` da conta LocalSystem, e o `logout` de um job apagava as do outro (`pull` *unauthorized* no `lms-books`, *push* `denied` no `lms-authnusers`). | A configuração Docker de cada build já traz `auths` para o registo, por isso o login fica só no `config.json` do workspace, que é apagado no fim. |
| `lms-books/pom.xml` declarava o `spring-boot-maven-plugin` duas vezes (aviso do Maven em cada build). | Uma só declaração, com o `repackage` em ZIP e o `build-info`. |
| A cobertura não encontrava o código dos `*MapperImpl` gerados pelo MapStruct (`[-ERROR-]` no log). | `recordCoverage` também procura em `target/generated-sources/annotations`, com caminho relativo ao `dir()` do serviço (a 1.ª versão juntava `SERVICE_DIR` duas vezes). |
| `Book.getDescription()` lançava `NullPointerException` em livros sem descrição (opcional no construtor), o que dava `500` no `GET`. Encontrado pelos testes escritos a partir dos mutantes sobreviventes. | Devolve `null` quando não há descrição. |

## RF1 no `lms-books` ([#36](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/36))

| Problema | Correção |
|---|---|
| `BookRabbitmqController` era `@Service` e também criado pelo `RabbitmqClientConfig`: em produção havia dois *listeners* iguais; nos testes (perfil `test`) o contexto completo não arrancava, porque as filas a que se refere só existem fora desse perfil. | Deixou de ser `@Service`; só o `RabbitmqClientConfig` o cria. Os testes CDC continuam a registá-lo explicitamente. |
| As duas réplicas locais do `lms-books` usavam BD diferentes (`books_1`, `books_2`): a resposta de uma Saga podia chegar à réplica que não a conhecia. | Ambas usam `books_1`; a segunda arranca sem `bootstrap` e só depois do *health check* da primeira. |
| O script de *init* do PostgreSQL só corre com um volume novo: volumes antigos não tinham `readers_1`. | Script idempotente (cria só as BD em falta), aplicado pelo `dev-up.sh` em cada arranque. |

## CQRS, exemplares e *gateway* no `lms-books` ([#35](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/35))

| Problema | Correção |
|---|---|
| O `pom.xml` do `lms-books` tinha `skipITs=true`: o `failsafe` nunca corria, incluindo os testes CDC `*IT`. | `skipITs=false`; os `*FromPactBrokerCDCIT` ficam de fora do `verify` e correm na etapa `Contracts` do pipeline (`failsafe:integration-test -Dit.test=*FromPactBrokerCDCIT`). |
| Os eventos de livro eram publicados diretamente no RabbitMQ depois do `save` (*dual-write*), sem versão nem estado dos autores, e a remoção da fotografia publicava `BOOK_DELETED`. | Eventos de catálogo pela Outbox, na mesma transação, com o estado completo e a versão do agregado; a remoção da fotografia é um `BOOK_UPDATED`. |
| O `photo` do `AuthorView` era o `toString()` da entidade `Photo`. | O lado *query* devolve o URL da fotografia. |
| Cada réplica guardava as fotografias no seu próprio disco: uma fotografia carregada numa réplica não existia na outra. | Volume `books_uploads` partilhado pelas réplicas *command* (`FILE_UPLOAD_DIR=/uploads`). |
| O Traefik `v3.1.0` não lê o Docker 29 (o *provider* Docker falha com "Error response from daemon"). | `traefik:v3.6.2`. |
| Os nomes dos contentores têm `_`, que o Tomcat recusa no cabeçalho `Host` (`400`): os *health checks* do *file provider* davam os serviços como em baixo. | Os *health checks* enviam `hostname: localhost`; os pedidos encaminhados mantêm o `Host` do cliente. |

## Evidência das campanhas de *rollout* e *release* ([#49](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/49), [#51](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/51))

| Problema | Correção |
|---|---|
| O `--summary-export` do k6 grava o que o `setup()` devolve: os `k6-summary.json` do canary foram para o repositório com os JWT dos utilizadores de teste (validade de 10 h, já expirados). | *Tokens* substituídos por `[redacted]` nos resultados; `run-canary.sh` e `run-beta.sh` fazem-no em cada execução. |
| O Pact Broker local não voltava a subir com o Docker: o `lms-books-ci` #9 falhou na etapa *Contracts* (`ECONNREFUSED` na porta 9292) e não publicou imagem. | `restart: unless-stopped` nos dois serviços do `PactDockerCompose.yml`. |
| Sem imagem nova, os *builds* #1 e #2 do `lms-books-beta` usaram a do `lms-books-ci` #8, anterior à funcionalidade, e pararam sem dizer porquê: o `run-beta.sh` escondia o erro do `beta.sh`. | O erro aparece no *log* e diz que a imagem não tem a funcionalidade. |
| A deteção de alterações comparava só com o *build* anterior, mesmo que tivesse falhado: o `lms-books-ci` #10 saltou a compilação do que o #9 deixou por publicar e ficou `SUCCESS` sem imagem, e o `lms-books-beta` #3 não teve o que copiar. | *Builds* manuais e os que se seguem a uma falha correm sempre; um *build* saltado fica `NOT_BUILT` e deixa de contar como o último com sucesso. |

## Campanha de disponibilidade ([#56](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/56))

| Problema | Correção |
|---|---|
| Uma réplica *query* do `lms-books` sem acesso ao MongoDB continuava a consumir da fila partilhada e mandava os eventos para a DLQ: livros confirmados ficavam fora do catálogo de leitura, sem nenhum pedido falhado. | `CatalogProjectionListener`: a réplica só consome enquanto o MongoDB responde; numa falha de acesso o evento volta à fila. |
| O mesmo no `lms-lendings`: com o PostgreSQL parado cerca de 3 minutos, os eventos iam para a DLQ e tinham de ser reenviados à mão. | `EventConsumption`: sem BD, o evento volta à fila e a réplica deixa de consumir até a BD responder. |
| O *snapshot* do catálogo era escrito numa só transação, com um *flush* por evento (42 s para 2847 livros), e o *relay* publicava um lote de 25 por intervalo: os eventos novos esperavam até 78 s atrás dele. | *Snapshot* página a página (100); o *relay* esvazia a fila enquanto os lotes vêm cheios (100) e envia o lote inteiro antes de esperar pelas confirmações. |
| Em Swarm, o PostgreSQL chegava às 100 ligações ("too many clients already"): o endereço virtual do serviço esquece as ligações sem tráfego ao fim de 15 min, e o PostgreSQL nunca sabe que o cliente as largou. O stack do canary estava no mesmo estado (100 ligações para 18 em uso). | `tcp_keepalives_idle=60` no PostgreSQL dos stacks Swarm. Confirmado no canary (`lms-books-canary` #4): 36 ligações no fim. |
| Um serviço sem nenhuma réplica desaparece do Traefik e, com ele, as rotas: os pedidos recebiam `404` ou, no ambiente local, iam para o monólito, que respondia com dados antigos. | Rota de recurso sem servidores, com prioridade abaixo das rotas dos serviços: `503`. |
| Os ambientes da `#43` tinham o mesmo problema: o `allowemptyservices` só cobre réplicas *unhealthy*, e não um serviço sem nenhuma. Num ensaio com o `lms-lendings` todo em baixo, 70 dos 74 pedidos falhados foram `404`. | A mesma rota de recurso em [`gateway-fallback.yml`](../../../infra/environments/gateway-fallback.yml), só para os caminhos dos serviços; os outros continuam a dar `404`. Repetido com o `lms-authnusers` todo em baixo: nenhum `404` em 71 falhas. |
| Nos ambientes, as leituras do `lms-readers` não eram repetidas quando uma réplica morria (2,5–4,3 % de falhas a 50 pedidos por segundo), e as do `lms-lendings` só uma vez. | Até 4 tentativas nas duas, como no catálogo: 0,08–0,40 % no `lms-readers` ([ensaio](../provisioning/evidence/readers-retry.txt)). |
| A pesquisa `POST /api/books/search` chegava ao lado *command*, que não a tem, quando o lado *query* não tinha réplicas. | Excluída da regra do `books-command`. |
| O Traefik esperava até 30 s por uma réplica morta (*dial timeout* por omissão) e não repetia as leituras. | *Dial timeout* de 500 ms, `retry` só nas leituras e *health checks* de 2 em 2 s. |

## `lms-lendings` atrás do *gateway* ([#35](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/35))

| Problema | Correção |
|---|---|
| O `dev-up.sh` já subia o `lms-lendings`, mas o *gateway* continuava a mandar `/api/lendings` para o monólito. | Rota para as duas réplicas, com `retry` só nas leituras. |
| O `dev-up.sh` arrancava o `lms-lendings` depois dos serviços que publicam os dados iniciais: sem a fila dele, os eventos `ReaderRegistered` perdiam-se. | O `lms-lendings` arranca primeiro. Em volumes já existentes, o *snapshot* que o `lms-readers` publica no arranque cria os leitores que faltam. |

## Capacidades do P1 nos serviços ([#35](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/35), [#39](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/39))

| Problema | Correção |
|---|---|
| No P1 uma política alterada pela API ficava na memória de um processo: com réplicas, cada uma aplicaria regras diferentes. | Alterações guardadas na BD do `lms-lendings` e lidas em cada empréstimo e renovação. |
| Depois de um `PUT` na STANDARD ou na ADAPTIVE não havia forma de voltar aos valores de *setup*. | `DELETE` repõe-nos. |

## Compatibilidade com o P1 ([#58](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/58))

| Problema | Correção |
|---|---|
| O `lms-readers` devolvia a data de nascimento sem zeros à esquerda (`2000-1-1`); no P1 era `2000-01-01`. | Data ISO, com um teste que a verifica. |

## Eventos no `lms-books` ([#58](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/58))

| Problema | Correção |
|---|---|
| Uma devolução que chegasse antes do respetivo empréstimo era ignorada, e o exemplar ficava `LENT` para sempre (8 casos em 8 360). | A devolução fica guardada até o empréstimo chegar; entre dois empréstimos do mesmo exemplar vale o mais recente. |
| Com o PostgreSQL em baixo, o lado *command* gastava as 5 tentativas e mandava os eventos para a DLQ. | O evento volta à fila e a réplica só consome quando a BD responde, como no `lms-lendings`. |

## Eventos e paragem no `lms-readers` e no `lms-authnusers` ([#37](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/37))

| Problema | Correção |
|---|---|
| Com o PostgreSQL em baixo, os eventos gastavam as 5 tentativas e iam para a DLQ. | O evento volta à fila e a réplica só consome quando a BD responde, como nos outros dois serviços ([ensaio](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md#36-o-que-as-medições-da-56-disseram-destas-decisões)). |
| Os dois serviços ignoravam o `LMS_SHUTDOWN_DRAIN_DELAY`: a réplica fechava a porta antes de o *gateway* deixar de a usar. | `ShutdownDrain`, como nos outros dois serviços. |

## Pedidos de histórico acumulados no `lms-lendings` e no `lms-readers` ([#56](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/56))

| Problema | Correção |
|---|---|
| Com o serviço em baixo, os pedidos de histórico do `lms-books` ficam na fila (243 na Produção). Ao voltar, se cada publicação demorasse mais de 30 s, repetia-se uma por pedido. | O consumidor ignora os pedidos anteriores à última publicação que fez. |

## Escala por scripts ([#57](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/57))

| Problema | Correção |
|---|---|
| O `autoscale-loop.sh`, sem `--step`, usava passo 1 e não o 2 da política. | O passo vem do `policy.json`. |
| As amostras avaliadas durante o `cooldown` não contavam, e a descida atrasava-se cerca de 21 s. | Contam, mas a escala só muda depois do `cooldown`. |
| No Windows, o `autoscale-decisions.jsonl` ficava em cp1252. | Sempre UTF-8. |
| Uma falha do `scale-service.sh` terminava o `autoscale-loop.sh`. | O laço regista a falha, espera pelo `cooldown`, continua e no fim sai com erro. |
| Com o coletor parado, o laço continuava a decidir sobre a última janela gravada. | Com a última amostra há mais de 30 s, não muda a escala. |
| A regra da CPU do *host* recusava também as subidas planeadas. | Só trava o laço automático (política `1.1`). |

## Promoção entre ambientes ([#44](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/44))

| Problema | Correção |
|---|---|
| Com duas réplicas, a reposição da versão anterior podia parar a meio (`lms-books-cd` #2): o script contava a réplica antiga ainda a encerrar (3 em 2) como falha. | `environment.sh`: espera até 180 s pelo número certo de réplicas. |
