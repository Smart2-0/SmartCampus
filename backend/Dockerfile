# ============================================================
# Stage 1 : Build Spring Boot (Maven + JDK 17)
# ============================================================
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

# Mise en cache des dépendances Maven
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Compilation et packaging (tests exécutés par la CI / mvn verify)
COPY src ./src
RUN mvn clean package -DskipTests -B

# ============================================================
# Stage 2 : Runtime léger (JRE 17)
# ============================================================
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Client requis par le healthcheck Docker Compose.
RUN apk add --no-cache curl

# Utilisateur non-root pour la sécurité
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
