# =============================================
# STAGE 1: Build
# =============================================
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
# Baixa dependencias antes de copiar o codigo (cache de layers)
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

# =============================================
# STAGE 2: Runtime
# =============================================
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/desafio-0.0.1-SNAPSHOT.jar desafio.jar

# O Render injeta $PORT dinamicamente - nao fixar a porta aqui
EXPOSE 8090

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-Djava.security.egd=file:/dev/./urandom", "-jar", "desafio.jar"]