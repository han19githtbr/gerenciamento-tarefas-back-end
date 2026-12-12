# =============================================
# Dockerfile raiz para PaaS (ex.: Render)
# Padrao: constroi e executa o ms-gateway.
# Para outro servico: --build-arg SERVICE=ms-tarefas
# =============================================
FROM maven:3.9-eclipse-temurin-17 AS build
ARG SERVICE=ms-gateway
WORKDIR /app

COPY pom.xml .
COPY ms-common ./ms-common
COPY ms-gateway ./ms-gateway
COPY ms-departamento ./ms-departamento
COPY ms-usuario ./ms-usuario
COPY ms-tarefas ./ms-tarefas
COPY ms-notificacao ./ms-notificacao

RUN mvn -pl ${SERVICE} -am clean package -DskipTests -B && \
    cp ${SERVICE}/target/${SERVICE}-*.jar /app/app.jar

# =============================================
# STAGE 2: Runtime
# =============================================
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
