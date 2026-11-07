# LinkLab Dockerfile
#
# Used in two ways:
#   1. Local development: docker compose build link-service
#      In this case there is no pre-built JAR — we build from source.
#
#   2. CI/CD pipeline (Forgejo Actions): the pipeline builds the JAR in a
#      separate job and passes it as an artifact. The Docker job then runs
#      this Dockerfile with the JAR already present in build/libs/.
#
# This is a multi-stage build that handles both cases:
#   - Stage 1 (builder): builds the JAR using Gradle (used for local docker build)
#   - Stage 2 (runtime): copies the JAR into a lean JRE image

# Stage 1 — build (skipped in CI since JAR already exists in build/libs/)
FROM gradle:8.12-jdk21 AS builder
WORKDIR /app
COPY build.gradle.kts settings.gradle.kts ./
RUN gradle dependencies --no-daemon
COPY src src
RUN gradle bootJar --no-daemon -x test

# Stage 2 — runtime (lean image with only the JRE and the JAR)
# Used for local development via: docker compose build
# The CI pipeline uses Dockerfile.ci instead (which skips the build stage).
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
COPY --from=builder /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
