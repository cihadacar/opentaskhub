# TaskHub

Teaching-oriented, production-shaped team task-management system.

## Tech Stack

- Java 21
- Spring Boot 4.1.0
- PostgreSQL 18
- Spring gRPC 1.0.3
- Docker & Kubernetes
- Flux CD (GitOps)

## Prerequisites

- Java 21+
- Docker & Docker Compose
- Maven (or use `./mvnw`)

## Quick Start

```bash
# Start PostgreSQL
docker compose up -d postgres

# Build all modules
./mvnw -ntp clean verify

# Run task-api
./mvnw -ntp -pl task-api spring-boot:run

# Run notification-service
./mvnw -ntp -pl notification-service spring-boot:run
```

## Project Structure

```
taskhub/
├── pom.xml                    # Parent POM
├── task-api/                  # REST API service
├── notification-contract/     # Protobuf contracts
├── notification-service/      # gRPC notification service
├── e2e/                       # End-to-end tests
└── docs/                      # Documentation
```

## API Documentation

- Swagger UI: http://localhost:8080/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health: http://localhost:8080/actuator/health

## License

MIT
