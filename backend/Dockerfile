# syntax=docker/dockerfile:1

# ---- Stage 1: build the jar with the Maven Wrapper ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# Dependencies first: this layer is reused as long as pom.xml does not change.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline

COPY src/ src/
# Tests run in CI and locally (they need Docker for Testcontainers, which is not available inside a build).
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests

# ---- Stage 2: run with only the Java runtime ----
FROM eclipse-temurin:25-jre
RUN groupadd --system fitsync && useradd --system --gid fitsync fitsync
WORKDIR /app
COPY --from=build /app/target/fitsync-*.jar app.jar
USER fitsync
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
