# PET-17: builds a runnable image of the application. Tests are not run here: CI runs them
# (./mvnw verify) before an image is built.
#   docker build -t pet-adoption .

# --- Build stage: JDK and the Maven wrapper ---
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Dependencies first, so this layer is cached until pom.xml changes.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q package -DskipTests

# --- Run stage: JRE only, non-root user ---
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /workspace/target/*.jar app.jar
USER app

# Configuration comes from environment variables (see compose.yaml and the README):
# DB_URL, DB_USERNAME, DB_PASSWORD, and JAVA_TOOL_OPTIONS for JVM flags such as -Xmx.
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
