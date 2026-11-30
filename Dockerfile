FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY protos/ ./protos/
COPY src/ ./src/
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre-jammy AS runtime
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 shieldman \
    && useradd --uid 10001 --gid 10001 --no-create-home shieldman
WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/target/quarkus-app/ ./
COPY --chown=10001:10001 scripts/container-entrypoint.sh ./container-entrypoint.sh
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60.0"
USER 10001:10001
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl --fail --silent "http://127.0.0.1:${PORT:-8080}/q/health/ready" || exit 1
ENTRYPOINT ["/bin/sh", "/app/container-entrypoint.sh"]
