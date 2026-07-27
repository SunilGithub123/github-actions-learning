# my-service

`my-service` is a minimal Java 21 Spring Boot service used as the consumer repository in this GitHub Actions learning resource. It exposes one HTTP endpoint and a Spring Boot Actuator health endpoint so CI, Docker, Compose, and Helm examples can run against a real application.

## Run locally

```bash
mvn spring-boot:run
curl http://localhost:8080/hello
curl http://localhost:8080/actuator/health
```

Or build and run the jar:

```bash
mvn -B clean package
java -jar target/my-service-0.1.0.jar
```

## Run with Docker Compose

```bash
mvn -B clean package
docker compose up --build --wait
```

The Compose file starts the service and a PostgreSQL container to show the integration-test dependency pattern.

## CI/CD

The workflow files in `.github/workflows/` are intentionally thin. They call reusable workflows from `my-org/shared-actions` and pass only service-specific inputs such as Java version, image name, Dockerfile path, and build command.

See [Consumer repo](../../docs/07-consumer-repo.md) for the full explanation.

## Required repository secrets

Configure these in the repository settings before running the full pipeline:

- `REGISTRY_USERNAME` — username or robot account for `<registry>`.
- `REGISTRY_PASSWORD` — password or token for `<registry>`.
- `SONAR_TOKEN` — token used by the quality scan workflow.

`GITHUB_TOKEN` is provided automatically by GitHub Actions.
