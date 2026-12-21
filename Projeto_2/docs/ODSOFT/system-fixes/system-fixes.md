# Correções aos microserviços fornecidos

Correções feitas ao `lms-books` e ao `lms-authnusers` dos docentes, fora do âmbito dos requisitos do P2, para o ambiente base funcionar ([#30](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/30)).

| # | Problema | Correção |
|---|---|---|
| 1 | O `mvnw` dos serviços é o wrapper antigo, que precisa de `.mvn/wrapper/maven-wrapper.jar`; os repositórios originais não trazem a pasta `.mvn`, por isso `./mvnw` falhava (`MavenWrapperMain` não encontrado). | Wrapper 3.3.4 *only-script* igual ao do P1 (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`, Maven 3.9.9). |
| 2 | Os `Dockerfile` usam `openjdk:21-jdk-slim`, que já não existe no Docker Hub. | `eclipse-temurin:21.0.5_11-jre-alpine` (build: `maven:3.9.9-eclipse-temurin-21-alpine`). |
| 3 | O `Dockerfile` do `lms-books` copia `LMSBooks-0.0.1-SNAPSHOT.jar`, mas o `pom.xml` está na versão `2.0.2`. | `COPY target/LMSBooks-*.jar`; o mesmo padrão no `lms-authnusers`. |
| 4 | O `lmsbooks_1` corre com o perfil `instance1`, que aponta a BD e o RabbitMQ para `0.0.0.0` e a porta para 8088: só funciona fora do Docker. | No compose, `SPRING_DATASOURCE_URL`, `SPRING_RABBITMQ_HOST` e `SERVER_PORT` sobrepõem-se ao perfil. |
| 5 | As BDs `books_1`, `books_2` e `users_1` tinham de ser criadas à mão com `psql`. | [`infra/postgres-init/`](../../infra/postgres-init/) cria-as na inicialização do Postgres. |
| 6 | Imagens com `:latest` ou tags flutuantes (`postgres`, `rabbitmq:3-management`, `pact-broker`, `lmsbooks`, `lmsusers`). | Versões fixas; as imagens dos serviços seguem a versão do `pom.xml`. |
| 7 | `infra/traefik.yml` com flags repetidas e uma entrada de porta inválida (`- mode: host`). | Removidas. |
| 8 | `build.context: ..` nos compose de `infra/lms-*`, que deixou de apontar para o código depois da reorganização do repositório. | `../../services/<serviço>`. |
