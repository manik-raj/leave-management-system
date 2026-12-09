# syntax=docker/dockerfile:1

# ---- Build stage: compile and package the Spring Boot fat jar ----------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Resolve dependencies first so this layer is cached until pom.xml changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Tests run in CI; the image build only packages.
RUN mvn -B -q package -DskipTests && cp target/*.jar app.jar

# ---- Runtime stage: small JRE image, non-root user ---------------------------
FROM eclipse-temurin:21-jre

RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && groupadd --system lms \
 && useradd --system --gid lms --home-dir /app lms

WORKDIR /app
COPY --from=build /build/app.jar app.jar
# H2 database files live here; mount a volume on it to keep data.
RUN mkdir data && chown lms:lms data

USER lms
EXPOSE 8080

# Size the heap from the container memory limit, not the host's RAM.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"

HEALTHCHECK --interval=15s --timeout=3s --start-period=60s --retries=5 \
  CMD curl -fs http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
