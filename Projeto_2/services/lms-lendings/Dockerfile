# Imagem base com versão fixa (alinhado com ISSUE-01)
FROM eclipse-temurin:21.0.5_11-jre-alpine

WORKDIR /app

# O nome do JAR segue a versão do pom.xml
COPY target/LMSLendings-*.jar /app/app.jar

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
