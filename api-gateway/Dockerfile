FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd -r -g 1001 appuser && useradd -r -u 1001 -g 1001 appuser && mkdir -p /logs && chown 1001:1001 /logs
COPY --from=build /app/target/*.jar app.jar
USER 1001:1001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
