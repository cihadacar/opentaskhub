# ADR-001: Spring Boot 4.1.0 with Java 21

## Status

Accepted

## Context

TaskHub needs a stable, production-ready framework for a teaching-oriented course. The spec originally targeted Spring Boot 4.0.7 and Java 25, but Spring Initializr currently provides Spring Boot 4.1.0 with Java 21.

## Decision

Use Spring Boot 4.1.0 with Java 21 as the baseline for all modules.

## Consequences

- Java 21 is the current LTS release and widely supported
- Spring Boot 4.1.0 is the latest stable release
- All course materials and examples will use these versions
- Future upgrades require a separate reviewed change
