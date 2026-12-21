# Banking Microservices

## Overview

`banking-microservices` is a Gradle multi-project monorepo for two independently deployable services:

- **customer-service** manages customer information and publishes customer events.
- **account-service** manages accounts, movements, balances, and account reports. It maintains a local `CustomerRef` projection populated from customer events.

The target stack is Java 17, Spring Boot 4, PostgreSQL, and Apache Kafka in KRaft mode. The architecture follows Hexagonal Architecture (Ports & Adapters) and Domain-Driven Design. This repository is at its initial setup stage; the decisions below describe the intended baseline, not already implemented features.

## Architecture Decision Records

| ADR | Decision | Why |
|---|---|---|
| ADR-01 | Use Java 17. | A fixed LTS baseline gives the services a consistent language and runtime target. |
| ADR-02 | Use Spring Boot 4 for service applications. | It provides a consistent foundation for HTTP APIs, dependency injection, configuration, and health endpoints. |
| ADR-03 | Use Gradle as a multi-project build. | Shared build conventions and coordinated development are possible without merging service deployment boundaries. |
| ADR-04 | Keep `customer-service` and `account-service` as separate services. | Customer and account responsibilities can evolve independently, with account workflows owning account and movement behavior. |
| ADR-05 | Use PostgreSQL as the relational persistence store. | Relational constraints and transactions support durable customer, account, and movement data. |
| ADR-06 | Use Apache Kafka in KRaft mode for asynchronous integration. | Kafka provides durable event distribution without requiring ZooKeeper in the target deployment. |
| ADR-07 | Apply Hexagonal Architecture and DDD. | Isolating domain rules from adapters keeps business behavior testable and infrastructure replaceable. |
| ADR-08 | Use rich `Customer` and `Account` aggregates to enforce business invariants. | State changes should be governed by the domain model rather than scattered across controllers and persistence code. |
| ADR-09 | Represent `Money`, `AccountNumber`, and `DateRange` as immutable Value Objects. | Typed immutable values make invalid states harder to express and centralize validation and equality semantics. |
| ADR-10 | Keep domain code framework-independent; `domain/` must not import Spring, JPA, or Kafka. | Infrastructure dependencies in the domain make business rules harder to test and architectural boundaries easier to violate. |
| ADR-11 | Use Red -> Green -> Refactor, beginning with pure JUnit 5 domain tests. | Test-first development validates business rules independently of Spring context startup and adapter behavior. |
| ADR-12 | Use `BigDecimal` through `Money` for all monetary values. | Decimal arithmetic avoids floating-point rounding errors in balances and movements. |
| ADR-13 | Register movements transactionally with pessimistic account locking. | `@Transactional` plus `SELECT ... FOR UPDATE` / `PESSIMISTIC_WRITE` serializes competing balance updates and protects integrity. |
| ADR-14 | Support an optional `Idempotency-Key` on `POST /movimientos`. | A client retry after a timeout must not create a duplicate movement. |
| ADR-15 | Allow editing only the latest movement. | Changing a historical movement can invalidate subsequent running balances; restricting edits preserves ledger consistency. |
| ADR-16 | Use Event-Carried State Transfer and a local `CustomerRef` ACL projection in `account-service`. | Account workflows can use required customer reference data locally without synchronous service coupling. |
| ADR-17 | Publish events after transaction commit; make consumers idempotent and version-aware. | Consumers must not observe rolled-back writes, reapply duplicates, or let out-of-order events replace newer state. |
| ADR-18 | Use Java `record` DTOs, Jakarta Bean Validation, and RFC 7807 `ProblemDetail` via `@RestControllerAdvice`. | Consistent validation and error shapes form a clear API boundary without leaking persistence models. |
| ADR-19 | Keep the external REST paths `/clientes`, `/cuentas`, `/movimientos`, and `/reportes`, and preserve `"Saldo no disponible"` for insufficient funds. | These are mandated Spanish contract elements; all other code and API terminology remains English. |
| ADR-20 | Use `YYYY-MM-DD` report dates, bounded list pagination, and `201 Created` with `Location`; prohibit `DELETE` on accounts and movements and soft-delete customers only. | Predictable API semantics protect resource history, bound query costs, and communicate resource creation clearly. |
| ADR-21 | Use Springdoc OpenAPI, structured SLF4J/Logback logs with MDC `correlationId`, injectable `Clock`, non-root Docker containers, health checks, and `BaseDatos.sql` bootstrap constraints/defaults; do not add Flyway, Liquibase, or Karate DSL. | These choices provide discoverability, traceability, deterministic time tests, safer runtime defaults, database integrity, and a deliberately small initial tooling set. |

## Execution checklist

Work through the blocks in order. Keep the domain and its tests ahead of infrastructure and API adapters.

### Block 0 — Repository foundation

- [ ] Establish the Gradle multi-project layout for `customer-service` and `account-service`.
- [ ] Set Java 17 and Spring Boot 4 conventions and document local prerequisites.
- [ ] Add baseline formatting, build, and test conventions without introducing application behavior.
- [ ] Provide local PostgreSQL and Kafka KRaft development configuration and verify service health checks.

### Block 1 — Shared engineering foundation

- [ ] Define package/module boundaries for domain, application, and inbound/outbound adapters.
- [ ] Agree on error handling, API conventions, event metadata/versioning, and configuration practices.
- [ ] Add a `BaseDatos.sql` bootstrap with appropriate constraints, indexes, and required seed-data defaults.

### Phase 1 — Customer domain and service

- [ ] Implement and test the `Customer` aggregate and its value types using pure JUnit 5 tests.
- [ ] Implement customer use cases and persistence/API ports, then their adapters.
- [ ] Expose validated customer endpoints at `/clientes`; never return credentials or passwords.
- [ ] Publish customer events after successful transaction commit.

### Phase 2 — Account domain and service

- [ ] Implement and test the `Account` aggregate, `Money`, `AccountNumber`, and movement rules using pure JUnit 5 tests.
- [ ] Implement account use cases and persistence/API ports, then their adapters.
- [ ] Build the local `CustomerRef` projection and idempotent, version-aware event consumer.
- [ ] Expose validated account and movement endpoints at `/cuentas` and `/movimientos`.
- [ ] Enforce transactional pessimistic locking, optional movement idempotency, and latest-movement-only editing.

### Phase 3 — Reports and API contracts

- [ ] Implement `/reportes` with `fecha=start,end&cliente={id}` using ISO-8601 dates.
- [ ] Add bounded pagination to list endpoints and `201 Created`/`Location` behavior to create endpoints.
- [ ] Standardize validation and failures as RFC 7807 `ProblemDetail`; verify the insufficient-balance response is HTTP 422 with `"Saldo no disponible"`.
- [ ] Publish and verify the Springdoc OpenAPI contract; prepare Postman collections.

### Phase 4 — Integration and operational readiness

- [ ] Add Testcontainers coverage for PostgreSQL and Kafka integration paths.
- [ ] Verify duplicate, delayed, and out-of-order event handling and concurrent movement registration.
- [ ] Add structured logs with `correlationId`, deterministic time tests with injected `Clock`, and service health checks.
- [ ] Build and run Docker images as non-root users; verify local end-to-end startup and API flows.

### Phase 5 — Release readiness

- [ ] Run the complete Gradle build and test suites, including domain, adapter, and integration tests.
- [ ] Review API compatibility, database integrity, secrets handling, and deployment configuration.
- [ ] Document service startup, configuration, health endpoints, and operational procedures.
- [ ] Confirm each service can be built and deployed independently from the monorepo.

## Points to Improve / Expand for an Enterprise-Grade Solution

- **Transactional Outbox + Relay Worker:** Persist event records with business changes and relay them reliably to Kafka, avoiding the dual-write gap.
- **Flyway/Liquibase:** Add versioned schema migrations when the project adopts an explicit migration-management strategy.
- **OAuth2/JWT:** Add centralized authentication, token validation, and role/scope-based authorization.
- **OpenTelemetry + Prometheus/Grafana:** Add distributed traces, metrics, dashboards, and alerting.
- **Resilience4j:** Introduce carefully bounded retry, timeout, circuit-breaker, and bulkhead policies for remote dependencies.
- **CI/CD + JaCoCo/SonarQube:** Automate build, test, coverage, quality gates, image publication, and controlled deployment.
- **Schema Registry + Contract Testing:** Version and validate event schemas and verify producer/consumer compatibility.
- **Streaming CSV/PDF reports:** Stream large report exports rather than loading complete result sets into memory.
