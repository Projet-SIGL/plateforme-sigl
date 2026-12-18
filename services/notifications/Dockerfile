# Multi-stage build of the Notifications service (Part 5 of the specification).
# Build context: services/notifications

# Stage 1: build the executable jar. The dependency layer is cached as long as pom.xml does not change.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn --batch-mode --no-transfer-progress dependency:go-offline
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress package -DskipTests

# Stage 2: runtime image with the JRE only, run as a non-root user.
FROM eclipse-temurin:21-jre
RUN groupadd --system sigl && useradd --system --gid sigl --no-create-home sigl
WORKDIR /app
COPY --from=build /workspace/target/notifications-*.jar app.jar
USER sigl
EXPOSE 8086
# MONGODB_URI, RABBITMQ_URL and KEYCLOAK_ISSUER_URI are provided at run time, never baked into the image.
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
