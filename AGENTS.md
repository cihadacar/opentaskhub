# AGENTS.md — TaskHub Repository Conventions

## Planning Preference

**Planlamayı GitHub Issues, Milestones ve Project Board üzerinden yap.**

- Her implementasyon issue'su acceptance criteria, verification, dependencies, ve estimate içermeli
- Issue'lar sadece acceptance criteria ve Definition of Done sağlandığında kapanmalı
- Human review her session checkpoint'te gerekli
- Yerel tasks/plan.md veya tasks/todo.md oluşturma (kullanıcı açıkça değiştirmedikçe)

## Session Milestones

| Milestone | Session | Topic |
|-----------|---------|-------|
| v0.1.0-foundations | 1 | Spring Initializr bootstrap, Maven reactor |
| v0.2.0-persistence | 2 | JPA entities, Flyway, auditing |
| v0.3.0-api | 3 | REST API, DTOs, CRUD |
| v0.4.0-security | 4 | JWT auth, RBAC, CORS |
| v0.5.0-grpc | 5 | Protobuf, gRPC service, outbox |
| v0.6.0-quality | 6 | Test pyramid, JaCoCo, E2E |
| v0.7.0-ci | 7 | Dockerfiles, GitHub Actions, GHCR |
| v0.8.0-observability | 8 | kind, Flux, Prometheus/Grafana |

## Labels

- `priority:critical`, `priority:high`, `priority:medium`
- `session:1` through `session:8`
- `type:feature`, `type:infrastructure`, `type:testing`, `type:docs`

## Definition of Done

- Acceptance criteria satisfied
- Tests passing at the appropriate level
- Coverage meets gate (80% line, 70% branch)
- No high/critical vulnerabilities
- Documentation updated
- Human review completed
