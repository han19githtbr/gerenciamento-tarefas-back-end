FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY ms-common/pom.xml ms-common/pom.xml
COPY ms-gateway/pom.xml ms-gateway/pom.xml
COPY ms-departamento/pom.xml ms-departamento/pom.xml
COPY ms-usuario/pom.xml ms-usuario/pom.xml
COPY ms-tarefas/pom.xml ms-tarefas/pom.xml
COPY ms-notificacao/pom.xml ms-notificacao/pom.xml
COPY ms-common/src ms-common/src
COPY ms-departamento/src ms-departamento/src
RUN mvn -pl ms-departamento -am clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/ms-departamento/target/ms-departamento-*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=60.0", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-Xss512k", "-XX:MaxMetaspaceSize=160m", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
