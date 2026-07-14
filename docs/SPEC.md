# Spec: TaskHub

- Status: Draft for human review
- Spec phase: 1 — Specify
- Date: 2026-07-14
- Scope horizon: Full product across eight course sessions

## 1. Objective

TaskHub is a teaching-oriented, production-shaped team task-management system. It demonstrates how a Spring application evolves from a generated skeleton into two observable services delivered through a tested CI/CD and GitOps workflow.

The product serves three actors:

- Anonymous visitor: registers and authenticates.
- `USER`: manages projects they own, manages tasks in those projects, and reads tasks assigned to them.
- `ADMIN`: manages all projects and tasks and can inspect users and change user roles.

The system consists of:

1. `task-api`: the authoritative REST API for authentication, users, projects, tasks, and tags.
2. `notification-service`: a separately deployable gRPC service that accepts task events with a unary RPC and publishes live events with a server-streaming RPC.
3. PostgreSQL: the authoritative data store for TaskHub domain data and the task event outbox.
4. A GitOps deployment and observability stack running locally on kind with dev and simulated-prod environments.

### 1.1 Product success

The full course is successful when a new developer can clone the repository and, using documented commands:

- Build and test all modules with one Maven command.
- Start PostgreSQL and both services locally.
- Register, log in, and exercise authorized Project and Task CRUD through documented REST endpoints.
- Observe a task change through the authenticated gRPC event stream.
- Verify schema creation and evolution solely through Flyway.
- Build non-root container images and publish immutable images through CI.
- Reconcile dev and prod overlays into kind through Flux and demonstrate a Git-based rollback.
- View service health, JSON logs, RED metrics, dashboards, traces, and firing test alerts.

### 1.2 In scope

- Versioned REST API with DTOs, Jakarta Bean Validation, consistent error responses, pagination, sorting, filters, and OpenAPI/Swagger UI.
- JWT access-token authentication and role-based authorization for `USER` and `ADMIN`.
- Property-driven CORS configuration.
- Project and Task CRUD; project-scoped tag management; self-profile and minimal admin user management.
- PostgreSQL persistence, explicit Flyway migrations, optimistic locking, auditing timestamps, and a transactional task-event outbox.
- A separate gRPC notification service with unary publish, server-streaming subscribe, protobuf contracts, interceptors, health, reflection in non-production, and bounded subscriber buffers.
- Unit, slice, integration, contract, and end-to-end tests with a coverage gate.
- Multi-stage Docker builds, Docker Compose local runtime, GitHub Actions, Sonar analysis, and GHCR publishing.
- Kubernetes manifests, Kustomize dev/prod overlays, kind, Flux CD reconciliation, health checks, resource limits, and rollback.
- Structured JSON logging, Prometheus metrics, Grafana dashboards, Loki logs, Tempo traces, Grafana Alloy collection, and Prometheus/Alertmanager alerting.

### 1.3 Explicitly out of scope

- Browser or mobile UI.
- Email, SMS, or push-provider integrations; “notification” means an event delivered on a gRPC stream.
- Comments, attachments, subtasks, recurring tasks, project membership teams, invitations, or organization tenancy.
- Password reset, email verification, MFA, social login, refresh tokens, token revocation, or an external identity provider.
- Guaranteed event replay for disconnected stream clients.
- Kafka/RabbitMQ or another message broker.
- Multi-region operation, service mesh, autoscaling, disaster recovery, or a real cloud production cluster.
- Public user-directory CRUD. User creation occurs through registration; admins receive only list and role-change operations.

## 2. Architectural baseline

### 2.1 Context and data flow

```text
REST client
    |
    | HTTPS + JWT
    v
task-api ----------------------> PostgreSQL
    |                              | domain tables
    | outbox dispatcher            | task_event_outbox
    | gRPC + service JWT
    v
notification-service
    |
    | authenticated server stream
    v
event subscribers

Both services -> OTLP / Prometheus / stdout JSON -> Tempo / Prometheus / Loki -> Grafana
```

`task-api` owns all domain writes. Each successful task create, update, or delete writes a domain change and an outbox record in the same database transaction. A background dispatcher sends unpublished outbox records to `notification-service.PublishTaskEvent`. Successful acknowledgements mark records published. Delivery from the dispatcher is at-least-once; duplicate event IDs are legal and consumers must deduplicate if that matters to them.

`notification-service` is stateless. It fans accepted events out to active, authorized subscribers. It does not replay events missed while a subscriber is disconnected. Each subscriber has a bounded buffer; a slow consumer is terminated with `RESOURCE_EXHAUSTED` and may reconnect.

### 2.2 Ownership boundaries

| Concern | Owner | Rule |
|---|---|---|
| Users, projects, tasks, tags | `task-api` | Only this service reads/writes domain tables. |
| Event outbox | `task-api` | Written transactionally with task changes. |
| Protobuf schema | `notification-contract` | Backward-compatible contract shared by producer, server, and tests. |
| Live subscription state | `notification-service` | Memory-only and bounded. |
| Authentication keys | Deployment secret | Never stored in Git or container images. |
| Desired cluster state | Git under `deploy/` | Flux is the only normal deployment path. |

### 2.3 Quality attributes

- Security: deny by default; least-privilege endpoint and RPC rules; no secrets or tokens in logs.
- Reliability: transactional outbox, idempotent event identity, timeouts, bounded retries, health probes, and graceful shutdown.
- Maintainability: package-by-feature, DTO/entity separation, versioned public contracts, append-only migrations, and recorded decisions.
- Operability: correlated logs, metrics, and traces; actionable alerts; immutable image references.
- Accessibility is not applicable because no graphical UI is in scope; Swagger UI is a developer tool, not the product UI.

## 3. Technology stack

The compatibility baseline was checked against official project metadata on 2026-07-14.

| Area | Choice | Baseline |
|---|---|---|
| Language | Java | 25 LTS |
| Build | Maven Wrapper, multi-module | Wrapper generated by Spring Initializr; Maven 3.9-compatible |
| Application | Spring Boot | 4.0.7 |
| REST | Spring MVC + Jackson | Managed by Spring Boot |
| Security | Spring Security, OAuth2 Resource Server, Nimbus JOSE/JWT | Managed by Spring Boot |
| Persistence | Spring Data JPA + Hibernate | Managed by Spring Boot |
| Migrations | Flyway | Managed by Spring Boot; PostgreSQL database module included if required by the managed Flyway line |
| Database | PostgreSQL | 18 for local, CI, and kind |
| gRPC | Spring gRPC | 1.0.3, compatible with Spring Boot 4.0.x |
| API docs | springdoc-openapi starter webmvc UI | 3.0.3 |
| Testing | JUnit 5, Mockito, Spring Test, Testcontainers, REST Assured, grpc-testing | Boot/BOM-managed where available |
| Coverage | JaCoCo | Version pinned in the parent POM |
| Observability | Actuator, Micrometer, OpenTelemetry/OTLP | Boot/BOM-managed where available |
| Containers | Docker/BuildKit, Eclipse Temurin | Java 25 builder and JRE runtime |
| Kubernetes | kind, Kubernetes, Kustomize | CLI/node image versions pinned in `.tool-versions` and CI |
| GitOps | Flux CD | 2.9.x baseline; manifests use stable v1 APIs |
| Telemetry backend | Prometheus, Grafana, Loki, Tempo, Alloy, Alertmanager | Helm chart versions pinned in Git during Session 8 |
| CI and registry | GitHub Actions, SonarQube Cloud, GHCR | Actions pinned to immutable commit SHAs |

Why Boot 4.0.7 rather than 4.1.0: Spring gRPC 1.0.3 documents compatibility with Spring Boot 4.0.x, and springdoc 3.0.x documents the same Boot line. Framework upgrades require a separate reviewed change.

## 4. Commands

Commands run from the repository root unless noted. Placeholders in angle brackets must be replaced; secrets are supplied through environment variables, never command history or committed files.

### 4.1 Reproducible Spring Initializr bootstrap

Run these only in Session 1 after this spec is approved and from an empty repository root:

```bash
curl -fsSL https://start.spring.io/starter.zip \
  --data-urlencode type=maven-project \
  --data-urlencode language=java \
  --data-urlencode bootVersion=4.0.7 \
  --data-urlencode baseDir=task-api \
  --data-urlencode groupId=com.taskhub \
  --data-urlencode artifactId=task-api \
  --data-urlencode name=task-api \
  --data-urlencode packageName=com.taskhub.api \
  --data-urlencode packaging=jar \
  --data-urlencode javaVersion=25 \
  --data-urlencode dependencies=web,data-jpa,validation,security,oauth2-resource-server,postgresql,flyway,spring-grpc-client,actuator,prometheus,testcontainers \
  --output /tmp/task-api.zip
unzip -q /tmp/task-api.zip -d .

curl -fsSL https://start.spring.io/starter.zip \
  --data-urlencode type=maven-project \
  --data-urlencode language=java \
  --data-urlencode bootVersion=4.0.7 \
  --data-urlencode baseDir=notification-service \
  --data-urlencode groupId=com.taskhub \
  --data-urlencode artifactId=notification-service \
  --data-urlencode name=notification-service \
  --data-urlencode packageName=com.taskhub.notification \
  --data-urlencode packaging=jar \
  --data-urlencode javaVersion=25 \
  --data-urlencode dependencies=spring-grpc-server,security,oauth2-resource-server,actuator,prometheus,testcontainers \
  --output /tmp/notification-service.zip
unzip -q /tmp/notification-service.zip -d .
rm -f /tmp/task-api.zip /tmp/notification-service.zip
```

The generated projects are then composed under a root parent POM. The root Maven Wrapper is retained; duplicate nested wrappers are removed only after the root build passes. `notification-contract` is created as a plain Maven module because Initializr does not generate a contract-only module.

### 4.2 Build and test

```bash
./mvnw -ntp clean verify
./mvnw -ntp -Punit test
./mvnw -ntp -Pslice test
./mvnw -ntp -Pintegration verify
./mvnw -ntp -Pe2e verify
./mvnw -ntp jacoco:report-aggregate jacoco:check
./mvnw -ntp spotless:check
```

Profiles and formatting plugins are introduced by Session 6. The default `verify` must run unit, slice, and integration tests; E2E may remain a separate CI job because it starts the complete system.

### 4.3 Local development

```bash
docker compose up -d postgres
./mvnw -ntp -pl notification-service -am spring-boot:run
./mvnw -ntp -pl task-api -am spring-boot:run
docker compose up --build --wait
docker compose down --remove-orphans
```

### 4.4 API and gRPC checks

```bash
curl -fsS http://localhost:8080/actuator/health/readiness
curl -fsS http://localhost:8080/v3/api-docs
grpcurl -plaintext localhost:9090 list
./mvnw -ntp -Pe2e verify
```

Authenticated examples belong in `docs/runbook.md`; access tokens must be captured into ephemeral shell variables and never printed by CI.

### 4.5 Containers and CI-equivalent checks

```bash
docker build --file task-api/Dockerfile --tag taskhub/task-api:local .
docker build --file notification-service/Dockerfile --tag taskhub/notification-service:local .
docker run --rm taskhub/task-api:local java -version
docker run --rm taskhub/notification-service:local java -version
```

### 4.6 kind and Flux

```bash
kind create cluster --name taskhub --config deploy/kind/cluster.yaml
kubectl cluster-info --context kind-taskhub
flux check --pre
flux bootstrap github --owner=<github-owner> --repository=<gitops-repository> --branch=main --path=deploy/flux/clusters/dev --personal
flux reconcile kustomization taskhub-dev --with-source
kubectl -n taskhub-dev rollout status deployment/task-api --timeout=180s
kubectl -n taskhub-dev rollout status deployment/notification-service --timeout=180s
```

`flux bootstrap github` writes to GitHub and the cluster, so an agent must ask first. In course-only mode, dev and prod are separate namespaces/overlays on one kind cluster; they are not claims of real production isolation.

### 4.7 GitOps rollback

```bash
git revert <promotion-commit-sha>
git push origin main
flux reconcile kustomization taskhub-prod --with-source
kubectl -n taskhub-prod rollout status deployment/task-api --timeout=180s
kubectl -n taskhub-prod rollout status deployment/notification-service --timeout=180s
```

Rollback is a Git revert of the desired-state change. Direct `kubectl set image` is not a rollback because Flux will restore Git state.

## 5. Project structure

```text
taskhub/
├── pom.xml                              # Parent, dependency and plugin management
├── mvnw, mvnw.cmd, .mvn/               # Single repository Maven Wrapper
├── task-api/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/taskhub/api/  # Package-by-feature application code
│       ├── main/resources/
│       │   ├── application.yml
│       │   └── db/migration/           # Append-only Flyway SQL
│       └── test/java/                   # Unit, MVC/JPA slice, integration tests
├── notification-contract/
│   ├── pom.xml
│   └── src/main/proto/                 # Versioned protobuf source of truth
├── notification-service/
│   ├── pom.xml
│   └── src/{main,test}/                 # gRPC implementation and tests
├── e2e/
│   ├── pom.xml
│   └── src/test/java/                   # Black-box REST + gRPC journeys
├── deploy/
│   ├── compose.yaml                     # Complete local stack
│   ├── kind/cluster.yaml
│   ├── k8s/
│   │   ├── base/                        # Shared app resources
│   │   └── overlays/{dev,prod}/         # Environment patches and image digests
│   ├── flux/clusters/{dev,prod}/        # Flux sources and Kustomizations
│   └── observability/                   # Helm releases, rules, dashboards
├── observability/
│   ├── dashboards/                      # Versioned Grafana JSON
│   ├── alerts/                          # Prometheus rules
│   └── provisioning/                    # Local-stack provisioning
├── .github/workflows/                   # CI, image publish, manifest validation
├── docs/
│   ├── spec.md                          # This source of truth
│   ├── api.md                           # API conventions and examples
│   ├── runbook.md                       # Operate, troubleshoot, rollback
│   └── adr/                             # Significant decisions
└── tasks/                               # Created only after spec approval
    ├── plan.md
    └── todo.md
```

Within each service, code is package-by-feature, for example:

```text
project/{ProjectController,ProjectService,ProjectRepository,dto,mapper}
task/{TaskController,TaskService,TaskRepository,dto,mapper,event}
tag/{TagController,TagService,TagRepository,dto,mapper}
auth/{AuthController,JwtService,SecurityConfig,dto}
user/{User,UserRepository,UserService,dto}
common/{error,config,observability}
```

## 6. Domain and persistence contract

### 6.1 Shared rules

- All primary keys are application-generated UUIDs.
- All timestamps are UTC `Instant` values and database `timestamptz` columns.
- Mutable aggregate roots use optimistic locking with a numeric `version` column.
- JPA schema generation is validation-only (`ddl-auto=validate`); Flyway owns all DDL.
- API DTOs never expose password hashes, internal outbox state, or JPA entities.
- Database names use `snake_case`; Java types use `UpperCamelCase`; fields use `lowerCamelCase`.
- Deletes are hard deletes for this course. Project deletion cascades to its tasks, project tags, task-tag joins, and pending outbox rows in an explicitly tested migration design.

### 6.2 Entities

#### User (`app_user`)

| Field | Rule |
|---|---|
| `id` | UUID primary key |
| `email` | Required, normalized lowercase, unique, max 254 |
| `passwordHash` | Required BCrypt hash; never serialized or logged |
| `displayName` | Required, trimmed, 2–100 characters |
| `role` | `USER` or `ADMIN`; registration always creates `USER` |
| `enabled` | Defaults true |
| `createdAt`, `updatedAt`, `version` | Auditing and optimistic locking |

#### Project (`project`)

| Field | Rule |
|---|---|
| `id` | UUID primary key |
| `ownerId` | Required FK to `app_user` |
| `name` | Required, trimmed, 1–120 characters; unique per owner ignoring case |
| `description` | Optional, max 2,000 characters |
| `status` | `ACTIVE` or `ARCHIVED` |
| `createdAt`, `updatedAt`, `version` | Auditing and optimistic locking |

#### Task (`task`)

| Field | Rule |
|---|---|
| `id` | UUID primary key |
| `projectId` | Required FK to `project` |
| `title` | Required, trimmed, 1–200 characters |
| `description` | Optional, max 10,000 characters |
| `status` | `TODO`, `IN_PROGRESS`, `BLOCKED`, `DONE` |
| `priority` | `LOW`, `MEDIUM`, `HIGH`, `CRITICAL` |
| `dueAt` | Optional UTC instant |
| `assigneeId` | Optional FK to `app_user` |
| `createdById` | Required FK to `app_user` |
| `createdAt`, `updatedAt`, `version` | Auditing and optimistic locking |

#### Tag (`tag`)

| Field | Rule |
|---|---|
| `id` | UUID primary key |
| `projectId` | Required FK to `project` |
| `name` | Required, trimmed, 1–50 characters |
| `normalizedName` | Lowercase normalization; unique within project |
| `color` | Optional `#RRGGBB` value |
| `createdAt`, `updatedAt`, `version` | Auditing and optimistic locking |

Tasks and tags have a many-to-many relationship through `task_tag(task_id, tag_id)`. Both records must belong to the same project; the service layer enforces this invariant and tests it.

#### Task event outbox (`task_event_outbox`)

This is an infrastructure record, not a public domain entity. It contains `event_id`, aggregate/task/project/user routing fields, event type, schema version, JSON payload, `occurred_at`, attempt count, next-attempt time, published time, and last error summary. Payloads never contain password data or unrestricted user profiles.

### 6.3 Required indexes

- Unique normalized user email.
- Unique `(owner_id, lower(name))` project name.
- Project owner/status and project updated-time indexes.
- Task project/status, assignee/status, due-time, and updated-time indexes.
- Unique `(project_id, normalized_name)` tag name.
- Outbox partial/covering index for unpublished records ordered by next attempt and occurrence time.

## 7. REST API contract

- Base path: `/api/v1`
- Media type: `application/json`
- Pagination: zero-based `page`, default `0`; `size`, default `20`, maximum `100`; allow-listed `sort` fields only.
- Time: ISO-8601 UTC.
- Concurrency: update requests carry the last observed `version`; stale writes return `409 Conflict`.

### 7.1 Endpoints

| Method and path | Access | Behavior |
|---|---|---|
| `POST /auth/register` | Public | Create an enabled `USER`; return `201`. |
| `POST /auth/login` | Public | Verify credentials and return a signed access token. |
| `GET /users/me` | Authenticated | Return the caller’s safe profile. |
| `GET /admin/users` | `ADMIN` | Paginated user listing with safe fields. |
| `PATCH /admin/users/{id}/role` | `ADMIN` | Change `USER`/`ADMIN`; prevent removal of the last enabled admin. |
| `POST /projects` | `USER`, `ADMIN` | Create a project owned by the caller unless admin supplies an owner. |
| `GET /projects` | Authenticated | Paginate visible projects; filter by status/name. |
| `GET /projects/{id}` | Authorized | Read owned project; admin may read any. |
| `PUT /projects/{id}` | Owner or `ADMIN` | Full mutable-field replacement with version check. |
| `DELETE /projects/{id}` | Owner or `ADMIN` | Delete aggregate and return `204`. |
| `POST /projects/{projectId}/tasks` | Owner or `ADMIN` | Create task and outbox event; return `201`. |
| `GET /projects/{projectId}/tasks` | Authorized | Paginate/filter/sort project tasks. |
| `GET /tasks/{id}` | Owner, assignee, or `ADMIN` | Read a task. |
| `PUT /tasks/{id}` | Project owner or `ADMIN` | Replace mutable fields and write outbox event. |
| `DELETE /tasks/{id}` | Project owner or `ADMIN` | Delete and write tombstone event; return `204`. |
| `POST /projects/{projectId}/tags` | Owner or `ADMIN` | Create a project-scoped tag. |
| `GET /projects/{projectId}/tags` | Project viewer or `ADMIN` | List project tags; bounded, not paginated. |
| `PUT /tasks/{taskId}/tags` | Project owner or `ADMIN` | Replace task’s tag IDs atomically. |
| `DELETE /projects/{projectId}/tags/{tagId}` | Owner or `ADMIN` | Remove tag and joins; return `204`. |

Assigned users may read a task and its containing project summary but cannot list unrelated tasks or mutate the project. A normal user may assign a task only to themselves; an admin may assign any enabled user. This avoids introducing project membership into this course scope.

### 7.2 DTO and validation rules

- Requests and responses are immutable Java records.
- `@NotBlank`, `@Size`, `@Email`, `@Pattern`, positive/range constraints, and custom cross-field validation execute at the API boundary.
- Unknown enum values, malformed UUIDs, unsupported sorts, invalid filters, and malformed JSON return `400`.
- Database constraints remain the final integrity boundary and are mapped to stable error codes.
- List endpoints return `{content, page, size, totalElements, totalPages, sort}`.
- No request accepts owner/audit fields unless the endpoint explicitly grants that capability to admins.

### 7.3 Error contract

Errors use RFC 9457 Problem Details with extensions:

```json
{
  "type": "https://taskhub.example/problems/validation",
  "title": "Request validation failed",
  "status": 400,
  "detail": "One or more fields are invalid",
  "instance": "/api/v1/projects",
  "code": "VALIDATION_FAILED",
  "traceId": "01J...",
  "violations": [{"field": "name", "message": "must not be blank"}]
}
```

Stable mappings include `400`, `401`, `403`, `404`, `409`, `422` where a syntactically valid state transition is invalid, and `500`. Internal exception messages and stack traces never enter API responses.

### 7.4 OpenAPI and Swagger

- OpenAPI JSON is served at `/v3/api-docs`; Swagger UI is served at `/swagger-ui/index.html` in local/dev.
- The document defines JWT bearer auth, DTO schemas, pagination, validation constraints, error responses, examples, and endpoint authorization.
- Production disables Swagger UI by property; the generated OpenAPI artifact remains available to CI for contract checks.
- CI fails when generated/validated OpenAPI is invalid or an endpoint lacks documented success and error responses.

## 8. Security contract

### 8.1 Authentication

- Passwords are hashed with BCrypt using a configurable work factor; plaintext exists only for request processing.
- `POST /auth/login` returns an RS256 access token with `iss=taskhub`, an API audience, subject user UUID, role, issued/expiry times, and unique token ID.
- User access tokens expire after 15 minutes. There is no refresh or revocation flow in scope.
- The private signing key is available only to the token issuer; both services receive the public verification key.
- Service-to-service publish calls use a short-lived RS256 service JWT with subject `task-api` and scope `notifications.publish`.
- Clock skew tolerance is at most 60 seconds and issuer/audience/expiry/signature are always validated.

### 8.2 Authorization

- HTTP and RPC access is deny-by-default.
- Method-level authorization protects ownership/assignee rules in addition to route rules.
- `USER` never gains an admin capability by supplying IDs or DTO fields.
- Admin role changes are audited. The last enabled admin cannot be demoted.
- `PublishTaskEvent` requires service scope `notifications.publish`.
- `SubscribeTaskEvents` requires a user JWT. A `USER` receives only events where they are project owner or assignee; `ADMIN` may subscribe globally.

### 8.3 CORS and browser-related controls

- Allowed origins come from `TASKHUB_CORS_ALLOWED_ORIGINS`; local default is `http://localhost:3000`.
- Allowed methods are `GET,POST,PUT,PATCH,DELETE,OPTIONS`; allowed headers are `Authorization,Content-Type,If-Match,X-Correlation-ID`.
- Bearer tokens are sent in the `Authorization` header; credentialed cross-origin cookies are disabled.
- Wildcard origins are forbidden outside tests.
- CSRF is disabled for the stateless bearer-token REST API and for gRPC endpoints.

## 9. gRPC notification contract

- Package: `taskhub.notification.v1`
- Service: `TaskNotificationService`
- Default port: `9090`

```proto
service TaskNotificationService {
  rpc PublishTaskEvent(PublishTaskEventRequest) returns (PublishTaskEventResponse);
  rpc SubscribeTaskEvents(SubscribeTaskEventsRequest) returns (stream TaskEvent);
}
```

### 9.1 Unary publish

`PublishTaskEventRequest` contains one versioned `TaskEvent`. The event includes event UUID, schema version, type (`TASK_CREATED`, `TASK_UPDATED`, `TASK_DELETED`), task UUID, project UUID, project owner UUID, optional assignee UUID, actor UUID, occurrence time, task version, and a sanitized snapshot/tombstone.

The response echoes the event UUID, acceptance time, and acceptance status. Repeated event UUIDs may be acknowledged as duplicates but must never crash the service. The RPC deadline from the dispatcher is two seconds. Retry uses capped exponential backoff with jitter; permanent validation failures are recorded and alerted instead of retried forever.

### 9.2 Server-streaming subscribe

The subscription accepts optional project IDs and event types. For `USER`, filters are intersected with events the token subject may see. For `ADMIN`, an empty filter means all events. Heartbeat events are emitted during idle periods so dead connections are detectable.

There is no durable replay. Per-subscriber buffers are bounded. Cancellation and shutdown release subscriber state. Backpressure overflow closes the stream with a documented retryable status.

### 9.3 Interceptors

Server and client interceptors provide:

- JWT extraction, validation, and authorization.
- Correlation ID propagation or generation.
- Trace context propagation.
- Structured access logging with method, status, duration, and safe identity fields.
- Micrometer metrics for request count, status, latency, active streams, and rejected/overflowed events.
- Exception mapping to stable gRPC status codes without leaking internals.
- Client deadlines and retry classification; application retries only idempotent publish requests.

Reflection is enabled only in local/dev. Standard gRPC health is enabled in all environments.

## 10. Code style

- Java uses four spaces, braces on the same line, explicit imports, no wildcard imports, and a repository-enforced formatter.
- Classes and records use nouns; services use verbs for methods; booleans read as predicates.
- Constructor injection is mandatory; field injection is prohibited.
- Controllers translate protocols, services own use cases/transactions, repositories own persistence, and mappers own DTO conversion.
- Keep transactions at service boundaries; do not make network calls inside an open database transaction.
- Prefer immutable records for DTOs and value types. Avoid Lombok in the baseline so generated behavior stays visible to students.
- Public API, migration, and protobuf changes require documentation and compatibility review.

Representative style:

```java
public record CreateTaskRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 10_000) String description,
        @NotNull TaskPriority priority,
        Instant dueAt,
        UUID assigneeId) {}

@Service
final class TaskService {
    private final TaskRepository tasks;
    private final TaskEventOutbox outbox;

    TaskService(TaskRepository tasks, TaskEventOutbox outbox) {
        this.tasks = tasks;
        this.outbox = outbox;
    }

    @Transactional
    TaskResponse create(UUID projectId, CreateTaskRequest request, Actor actor) {
        Task task = Task.create(projectId, request, actor.userId());
        Task saved = tasks.save(task);
        outbox.append(TaskEvent.created(saved, actor.userId()));
        return TaskResponse.from(saved);
    }
}
```

## 11. Testing strategy

### 11.1 Test levels

| Level | Tools and location | Purpose |
|---|---|---|
| Unit | JUnit 5 + Mockito in each module | Domain rules, services, mappers, validators, retry/backoff, interceptor logic. No Spring context. |
| REST slice | `@WebMvcTest` | Routing, DTO validation, JSON, Problem Details, authentication/authorization outcomes. |
| JPA slice | `@DataJpaTest` + PostgreSQL Testcontainer | Mappings, constraints, queries, pagination, indexes where behavior matters. H2 is not used. |
| gRPC slice/contract | In-process server/channel + generated stubs | RPC schema, status mapping, interceptors, streaming cancellation/backpressure. |
| Integration | `@SpringBootTest` + Testcontainers PostgreSQL | Flyway, security chain, transaction/outbox, repository/service behavior, service startup. |
| E2E | REST Assured + generated gRPC client against Docker Compose/kind | Register/login, RBAC, CRUD, event stream, telemetry smoke checks, rollback smoke test. |

### 11.2 Naming and execution

- Unit: `*Test`.
- Slice: `*SliceTest`.
- Integration: `*IT`, run by Maven Failsafe.
- End-to-end: `*E2E`, isolated in the `e2e` module.
- Tests are deterministic, parallel-safe where enabled, and independent of execution order.
- Testcontainers uses PostgreSQL 18, never an in-memory substitute.
- Every production bug fix begins with a failing regression test at the lowest effective level.

### 11.3 Coverage and quality gate

- Aggregate JaCoCo minimum: 80% line coverage and 70% branch coverage.
- Security rules, domain invariants, event/outbox behavior, controllers, and interceptors require direct tests regardless of aggregate percentage.
- Generated protobuf code, Spring Boot main classes, and declarative configuration records may be excluded with a documented reason.
- CI fails on test failure, coverage regression below the gate, formatter failure, invalid migrations, vulnerable high/critical dependencies without an approved exception, or failed Sonar quality gate on protected branches.
- Coverage is evidence of exercised code, not a substitute for behavior assertions.

### 11.4 Required E2E journeys

1. Register two users, log in, and reject invalid credentials.
2. User creates/reads/updates/deletes a project and task.
3. Another user receives `403` for unauthorized mutation and can read only a task assigned to them.
4. Admin can access all projects and change a role without demoting the final admin.
5. Validation and stale versions return stable `400`/`409` Problem Details.
6. Authenticated gRPC subscriber receives create/update/delete events with matching event and trace IDs.
7. Duplicate unary publish is safe; a slow stream is bounded and terminated predictably.
8. Flyway initializes an empty PostgreSQL instance and upgrades from the prior migration set.
9. Both services expose healthy readiness, metrics, JSON logs, and trace export.

## 12. Delivery, deployment, and operations

### 12.1 Container images

- Each service has a multi-stage Dockerfile: Maven/Temurin JDK 25 builder and minimal Temurin JRE 25 runtime.
- The final image contains only the application artifact and required runtime files.
- The process runs as a fixed non-root UID/GID, uses a read-only root filesystem where Kubernetes permits, writes only to `/tmp`, and handles SIGTERM gracefully.
- Images receive OCI labels, SBOM/provenance attestations in CI, and immutable `sha-<commit>` tags/digests. `latest` is never deployed.
- Kubernetes, not Dockerfile `HEALTHCHECK`, performs liveness, readiness, and startup probes.

### 12.2 GitHub Actions

Pull requests run:

1. Checkout with minimal permissions.
2. Set up Java 25 and restore dependency caches.
3. Compile, format check, unit/slice/integration tests, aggregate coverage.
4. Validate Flyway migrations and protobuf/OpenAPI compatibility.
5. Run Sonar analysis when trusted credentials are available.
6. Build both container images without pushing.
7. Validate Kustomize overlays and Kubernetes schemas.

Pushes to `main` and version tags additionally:

- Authenticate to GHCR using the scoped `GITHUB_TOKEN`.
- Build and publish both images by commit SHA; tags may add SemVer aliases.
- Generate SBOM and provenance.
- Update the dev overlay to immutable image digests through a reviewed automation commit or pull request.
- Never change prod automatically; prod promotion is a reviewed Git change from a verified dev digest.

Actions are pinned to immutable SHAs, permissions are declared per job, forked PRs cannot access publish secrets, and concurrent publish/deploy jobs are serialized by environment.

### 12.3 Kubernetes and Flux

Base manifests define Namespace-independent Deployments, Services, ConfigMaps, ServiceAccounts, Secrets references, NetworkPolicies, PodDisruptionBudgets where replica counts permit, and resource requests/limits. PostgreSQL is acceptable in-cluster for the course environment with a PVC; a real production design would use a managed database.

Kustomize overlays define:

- `dev`: one replica per app, shorter log retention, Swagger/reflection enabled, lower resources, automatic digest promotion.
- `prod`: at least two app replicas where kind resources permit, Swagger/reflection disabled, stricter resources and availability settings, manual promotion.

Flux watches Git, applies infrastructure before applications, prunes removed objects, waits for health, and corrects drift. Secrets are represented only by references/placeholders; the concrete secret-management mechanism requires approval before implementation.

Rollback is a revert of the image/config promotion commit followed by Flux reconciliation and rollout/health/E2E verification. Database migrations must be expand/contract compatible because application rollback does not roll back Flyway migrations.

### 12.4 Observability

#### Logging

- Console logs are single-line JSON with timestamp, severity, service, environment, logger, message, trace ID, span ID, correlation ID, safe principal ID, protocol method/path, status, and duration where applicable.
- Passwords, JWTs, authorization headers, private keys, raw request bodies, and sensitive user data are never logged.
- Grafana Alloy tails workload logs and sends them to Loki. Labels remain low-cardinality (`service`, `environment`, `level`, `namespace`).

#### Metrics

- Actuator exposes health and Prometheus metrics on a management port reachable only inside the cluster.
- Dashboards cover HTTP/gRPC rate, errors, duration; JVM memory/GC/threads; database pool; outbox age/backlog/retries; active streams/overflow; pod restarts; CPU/memory; and Flux reconciliation health.
- Business metrics use bounded labels; user, project, task, event, and trace IDs are forbidden as metric labels.

#### Tracing

- W3C trace context propagates through REST, the outbox envelope, gRPC metadata, and notification processing.
- Both services export OTLP traces to Tempo through Alloy/collector infrastructure.
- Sampling is 100% in local/dev and configurable/lower in prod. Error traces are retained preferentially where supported.

#### Alerting

Versioned Prometheus rules cover:

- Service unavailable/readiness failing for five minutes.
- HTTP 5xx or gRPC error ratio above 5% for ten minutes with minimum traffic.
- p95 REST/gRPC latency above the agreed service objective for ten minutes.
- Oldest unpublished outbox event above two minutes or sustained retry growth.
- PostgreSQL connection pool above 90%, persistent pod crash loops, disk/PVC pressure, and Flux reconciliation failure.
- Notification stream overflow above a defined threshold.

Each alert has severity, summary, impact, dashboard/runbook link, and a test path. Alertmanager routes to a local webhook sink in kind; a real prod receiver is an open decision and its credentials stay outside Git.

## 13. Eight-session course map

Each session is a releasable, demonstrable increment. Later sessions may add tests for earlier behavior but may not silently change earlier contracts.

### Session 1 — Foundations and Spring Initializr bootstrap

Deliverables:

- Generate `task-api` and `notification-service` with the commands in §4.1.
- Create the root Maven reactor and `notification-contract`/`e2e` modules.
- Establish package layout, profiles, configuration conventions, README, and initial ADRs.
- Add local PostgreSQL Compose service and health-only application startup.
- Pin tool/framework versions and prove a clean root build.

Acceptance:

- `./mvnw -ntp clean verify` passes from a fresh clone.
- Both generated applications start with the documented local profile.
- `docker compose up -d postgres` reports healthy PostgreSQL.
- Repository history shows Initializr provenance and no hand-built substitute skeleton.

### Session 2 — PostgreSQL domain persistence and Flyway

Deliverables:

- Implement User, Project, Task, Tag, task-tag, and outbox schema through versioned SQL migrations.
- Implement JPA entities/repositories, enums, auditing, optimistic locking, constraints, and indexes.
- Seed an admin only in an explicit local/dev migration or startup path with externally supplied password; never use a production default.
- Add repository and migration integration tests with PostgreSQL Testcontainers.

Acceptance:

- Flyway initializes an empty database and validates successfully on restart.
- Hibernate `validate` matches the migrated schema.
- Constraints, relationships, queries, pagination, optimistic conflicts, and cascade behavior have PostgreSQL-backed tests.
- No application runtime uses `ddl-auto=create` or H2.

### Session 3 — Project and Task REST API

Deliverables:

- Implement DTOs, mappers, service transactions, Project/Task CRUD, tag operations, pagination/filtering/sorting, and Problem Details.
- Implement the outbox write in task mutations without yet requiring the gRPC dispatcher.
- Add OpenAPI annotations/configuration and Swagger UI.
- Add unit and MVC/JPA slice tests for API behavior.

Acceptance:

- All endpoints in §7 exist with documented success/error schemas.
- Invalid inputs never reach the service layer and receive stable error codes.
- Pagination is bounded and sorting is allow-listed.
- Task mutation and its event record commit or roll back together.
- OpenAPI validation passes and Swagger can execute local unauthenticated endpoints.

### Session 4 — JWT authentication, authorization, and CORS

Deliverables:

- Implement registration/login, BCrypt, RSA JWT issue/validation, self-profile, admin user operations, and service-token support.
- Implement endpoint, ownership, assignee, role, and method authorization rules.
- Implement property-driven CORS and security-specific error handling.
- Add security unit, MVC slice, and integration tests.

Acceptance:

- Public, `USER`, owner/assignee, service, and `ADMIN` permissions match §7–8.
- Expired, malformed, wrong-issuer, wrong-audience, and insufficient-role tokens are rejected.
- ID tampering and mass-assignment tests fail safely.
- No wildcard production CORS origin or logged credential/token exists.

### Session 5 — gRPC notification service and task events

Deliverables:

- Define versioned protobuf contracts and compatibility checks.
- Implement unary publish, server-streaming subscribe, subscriber filtering/buffers/heartbeats, and graceful cancellation.
- Implement authentication, authorization, correlation, observability, and exception interceptors.
- Implement the task-api outbox dispatcher with deadlines, retry/backoff, claim/locking, and acknowledgement handling.
- Add in-process gRPC tests and cross-service integration tests.

Acceptance:

- An authenticated subscriber receives matching task create/update/delete events.
- Only the service identity can publish; user/admin subscriptions are filtered correctly.
- Duplicate publish, slow consumer, cancellation, service restart, timeout, and retry behavior are deterministic and documented.
- Database transactions do not remain open during gRPC calls.

### Session 6 — Test pyramid and quality gates

Deliverables:

- Complete unit, slice, integration, contract, and E2E suites and Maven profiles.
- Add JaCoCo aggregation/checks, formatter checks, static analysis, and test reports.
- Add deterministic Docker Compose E2E setup and required journeys from §11.4.
- Document test selection, failure diagnosis, and local/CI parity.

Acceptance:

- Default `verify` and each documented profile pass from a clean clone.
- Aggregate line/branch coverage meets 80%/70% without unjustified exclusions.
- E2E proves REST auth/RBAC/CRUD and gRPC event flow against real PostgreSQL and both services.
- Intentionally breaking a gate makes the build fail.

### Session 7 — Containers and GitHub Actions CI

Deliverables:

- Add multi-stage, non-root Dockerfiles and complete Docker Compose topology.
- Add PR and main/tag workflows for build, tests, coverage, Sonar, image validation/publish, SBOM/provenance, and manifest validation.
- Publish immutable task-api and notification-service images to GHCR.
- Add dependency/image scanning and document exception handling.

Acceptance:

- Images run as non-root, receive termination gracefully, and expose healthy probes.
- PR workflow cannot publish and has least-privilege token permissions.
- Main/tag workflow publishes both images only after quality gates pass.
- A commit SHA maps unambiguously to image tags/digests and build attestations.

### Session 8 — kind, Flux GitOps, rollback, and observability

Deliverables:

- Add kind config, Kubernetes bases, dev/prod overlays, Flux sources/Kustomizations, and promotion workflow.
- Deploy PostgreSQL and both services with config/secrets references, probes, resources, policies, and immutable image digests.
- Deploy Prometheus, Grafana, Loki, Tempo, Alloy, and Alertmanager through pinned, Git-managed configuration.
- Add dashboards, log/trace correlation, alert rules, runbooks, and rollback exercise.

Acceptance:

- Flux reconciles dev and simulated prod namespaces on kind and corrects manual drift.
- A Git image promotion becomes healthy; reverting it restores the prior version without imperative mutation.
- Grafana links a request from dashboard metric to matching Loki logs and Tempo trace.
- A synthetic failure triggers a routed alert with a working runbook link.
- App rollback remains compatible with the latest applied expand/contract database migration.

## 14. Agent boundaries

These rules apply to any coding agent working in this repository.

### 14.1 Always do

- Read this spec and the current session acceptance criteria before changing files.
- Surface assumptions and contradictions before non-trivial work; update the spec first when an approved decision changes.
- Work in a small, dependency-ordered task and touch only in-scope files.
- Write or update the lowest effective test before behavior changes, then run targeted tests and the relevant quality gate.
- Use Spring Initializr commands in §4.1 for the initial service skeletons.
- Use DTOs at protocol boundaries, validate untrusted input, and enforce authorization in tests.
- Use Flyway for every schema change and make deployed migrations append-only.
- Preserve backward compatibility for REST/OpenAPI, protobuf, database, and image/config rollbacks unless a breaking change is approved.
- Keep logs structured and safe; propagate correlation/trace context; keep metric labels bounded.
- Pin dependencies, actions, charts, and deployed images; document source and rationale for non-obvious additions.
- Report commands run, verification evidence, remaining risks, and any user-owned changes left untouched.

### 14.2 Ask first

- Advancing from this specification to planning, tasks, or implementation.
- Changing approved scope, success criteria, API/protobuf contracts, authorization semantics, data model, or event delivery guarantees.
- Adding/replacing a dependency, build plugin, infrastructure controller, external service, or secret-management mechanism.
- Editing CI, Flux, Kubernetes prod overlays, alert receivers, or production promotion/rollback configuration.
- Running any command that writes externally: Git push, PR creation, image publish, Flux bootstrap, deployment, notification, or Sonar project creation.
- Running destructive or costly operations: deleting data/clusters/resources, rewriting migrations/history, rotating keys, or force reconciliation with deletion.
- Lowering test/coverage/security/quality gates, excluding code from analysis, suppressing vulnerabilities, or skipping a required verification.
- Committing generated API/protobuf artifacts if the repository policy has not yet selected whether they belong in source control.

### 14.3 Never do

- Implement application code before this spec is reviewed and approved.
- Commit or print passwords, tokens, private keys, kubeconfigs, `.env` secrets, authorization headers, or sensitive user data.
- Modify or delete an already applied Flyway migration; use a new forward migration.
- Return JPA entities directly, trust client-supplied ownership/audit fields, or bypass validation/authorization.
- Disable tests/security/alerts to make a build green, delete a failing test without approval, or hide a failure.
- Use H2 to claim PostgreSQL compatibility, floating dependency/action/chart versions, or `latest` for deployed images.
- Edit generated protobuf sources, vendored dependencies, Maven caches, build outputs, or third-party code directly.
- Directly mutate Flux-managed prod resources as a normal deployment or rollback path.
- Force-push, destructively reset user work, delete unrelated files, or broaden refactors beyond the current task.
- Log high-cardinality IDs as metric labels or place secrets/PII in logs, spans, metrics, or event payloads.

## 15. Success criteria and definition of done

The product is complete only when all of the following are true:

- Every session acceptance list passes and is linked to reproducible evidence in CI or the runbook.
- Project and Task CRUD, DTO validation, pagination, filters, errors, and Swagger match §7.
- JWT, RBAC, ownership/assignee rules, service identity, and CORS match §8 and have positive and negative tests.
- PostgreSQL schema contains the specified entities/relations/indexes and can be built from zero through Flyway only.
- Task mutations create transactional outbox records and produce authorized gRPC stream events with documented at-least-once/live-only semantics.
- The test pyramid and 80% line/70% branch coverage gate pass on CI.
- Both multi-stage images run non-root and are published immutably only after CI gates.
- Flux deploys dev/prod overlays to kind, detects drift, and a Git revert demonstrably rolls back the applications.
- Metrics, logs, traces, dashboards, and alerts are correlated, useful, bounded, and documented.
- No known high/critical vulnerability, committed secret, undocumented breaking change, or failing required test remains.
- `docs/api.md`, `docs/runbook.md`, ADRs, and this living spec reflect the delivered behavior.

## 16. Open questions for approval

The draft uses explicit defaults so review can focus on decisions rather than missing prose:

1. Repository identity: what GitHub owner/repository and GHCR namespace should replace placeholders?
2. Course production: approve `prod` as a simulated namespace/overlay on kind, or must the final session target a separate cluster?
3. Notifications: approve at-least-once publish plus live-only streaming with no replay, or is durable replay required? Durable replay materially expands scope.
4. Identity: approve 15-minute access tokens without refresh/revocation, or add a refresh-token lifecycle/external IdP?
5. Collaboration: approve owner/assignee access without project membership, or add membership/invitations as a new entity and API?
6. Secrets: choose the GitOps secret approach before Session 8 (for example SOPS with age); plaintext Kubernetes Secret values are forbidden.
7. Alert routing: choose the non-local production receiver and ownership/escalation policy.
8. Service objectives: approve initial p95 alert thresholds of 500 ms for REST and 250 ms for unary gRPC under the course load profile, or provide alternatives.

Approval of this spec authorizes Phase 2 planning only. It does not itself authorize external writes, deployments, image publication, or production changes covered by the ask-first boundaries.

## 17. Reference baseline

- Spring Boot project and supported release line: <https://spring.io/projects/spring-boot/>
- Spring Initializr metadata and generator: <https://start.spring.io/>
- Spring gRPC 1.0.3 reference and compatibility: <https://docs.spring.io/spring-grpc/reference/>
- springdoc Boot 4 compatibility: <https://springdoc.org/v4/index.html>
- Flux Kustomization and GitOps repository structure: <https://fluxcd.io/flux/components/kustomize/kustomizations/> and <https://fluxcd.io/flux/guides/repository-structure/>
- GitHub container publishing guidance: <https://docs.github.com/en/actions/tutorials/publish-packages/publish-docker-images>