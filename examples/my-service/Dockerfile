FROM eclipse-temurin:21-jdk AS builder
WORKDIR /build
COPY target/*.jar app.jar

FROM eclipse-temurin:21-jre
RUN apt-get update     && apt-get install -y --no-install-recommends curl     && rm -rf /var/lib/apt/lists/*     && groupadd --system app     && useradd --system --gid app --home-dir /app app
WORKDIR /app
COPY --from=builder /build/app.jar app.jar
USER app
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3     CMD curl -fsS http://localhost:8080/actuator/health >/dev/null || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
