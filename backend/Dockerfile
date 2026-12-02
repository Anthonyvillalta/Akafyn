# =====================================================================
# Stage 1: Compilación Gradle Kotlin DSL + Spring Boot Executable JAR
# =====================================================================
FROM eclipse-temurin:17-jdk-jammy AS builder
WORKDIR /workspace

COPY gradle ./gradle
COPY gradlew build.gradle.kts settings.gradle.kts gradle.properties ./

RUN sed -i 's/\r$//' gradlew && chmod +x gradlew \
    && ./gradlew dependencies --no-daemon

COPY src ./src
RUN ./gradlew bootJar --no-daemon -x test \
    && cp build/libs/finanza-backend-*.jar /workspace/app.jar

# =====================================================================
# Stage 2: Runtime mínimo sin privilegios para Producción (Render / VPS)
# =====================================================================
FROM eclipse-temurin:17-jre-jammy AS runtime
WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system finanza \
    && useradd --system --gid finanza --create-home finanza \
    && mkdir -p /app/storage/receipts \
    && chown -R finanza:finanza /app

COPY --from=builder --chown=finanza:finanza /workspace/app.jar /app/app.jar

USER finanza:finanza

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod \
    SERVER_PORT=8080 \
    FINANZA_RECEIPTS_DIR=/app/storage/receipts \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=60.0 -XX:InitialRAMPercentage=25.0 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Djava.security.egd=file:/dev/./urandom"

HEALTHCHECK --interval=20s --timeout=5s --start-period=60s --retries=5 \
    CMD sh -c 'curl -fsS "http://127.0.0.1:${PORT:-${SERVER_PORT:-8080}}/api/v1/health" || exit 1'

ENTRYPOINT ["sh", "-c", "exec java ${JAVA_OPTS} -jar /app/app.jar"]
