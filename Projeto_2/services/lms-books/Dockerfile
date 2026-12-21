# Imagem base com versão fixa (a openjdk:21-jdk-slim deixou de existir no Docker Hub)
FROM eclipse-temurin:21.0.5_11-jre-alpine

WORKDIR /app

# O nome do JAR segue a versão do pom.xml
COPY target/LMSBooks-*.jar /app/app.jar

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
