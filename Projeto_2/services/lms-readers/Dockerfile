# O JAR já vem construído e testado pelo pipeline; aqui só é separado em camadas: as dependências, que quase nunca
# mudam, ficam em cache e cada versão só publica as classes do serviço.
FROM eclipse-temurin:21.0.5_11-jre-alpine AS layers
WORKDIR /build
# O nome do JAR segue a versão do pom.xml
COPY target/LMSReaders-*.jar app.jar
RUN java -Djarmode=layertools -jar app.jar extract

# Imagem base com versão fixa (a openjdk:21-jdk-slim deixou de existir no Docker Hub)
FROM eclipse-temurin:21.0.5_11-jre-alpine
# Utilizador sem privilégios; as pastas das fotografias (Swarm e Compose) são dele para os volumes novos herdarem o dono
RUN addgroup -S lms && adduser -S -G lms lms \
    && mkdir /uploads /tmp/uploads-lms-readers && chown lms:lms /uploads /tmp/uploads-lms-readers
WORKDIR /app
COPY --from=layers /build/dependencies/ ./
COPY --from=layers /build/spring-boot-loader/ ./
COPY --from=layers /build/snapshot-dependencies/ ./
COPY --from=layers /build/application/ ./
USER lms
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
