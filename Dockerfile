# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradle gradle
COPY gradlew build.gradle settings.gradle ./
COPY src/main src/main
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/build/libs/service-hoteis.jar app.jar
USER 10001:10001
EXPOSE 9090
HEALTHCHECK --interval=5s --timeout=4s --start-period=30s --retries=18 \
    CMD curl -fsS "http://127.0.0.1:${SERVER_PORT:-9090}/actuator/health/readiness" || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
