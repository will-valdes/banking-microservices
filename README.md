# Banking Microservices

A Java 17 / Spring Boot 4 Gradle monorepo containing two independently runnable services:

- **customer-service** owns customer profiles, password storage, soft deactivation, and customer integration events.
- **account-service** owns accounts, movements, balance integrity, account statements, and its local `CustomerRef` projection.

The services use PostgreSQL schemas in a shared database and exchange customer integration events through Apache Kafka in KRaft mode. The code is organized around Hexagonal Architecture (Ports & Adapters) and Domain-Driven Design.

## Repository layout

```text
.
├── account-service/       # Account and movement domain, application, adapters, and tests
├── customer-service/      # Customer domain, application, adapters, and tests
├── gradle/                 # Gradle wrapper configuration
├── postman/                # API collection
├── scripts/                # End-to-end smoke checks
├── BaseDatos.sql           # PostgreSQL schemas, constraints, indexes, and seed rows
├── customer-service/Dockerfile # Independent customer-service image build
├── account-service/Dockerfile  # Independent account-service image build
└── docker-compose.yml      # PostgreSQL, Kafka, and both services
```

Each service separates `domain/`, `application/`, and `infrastructure/`. Domain and application rules remain independent of Spring, JPA, and Kafka.

## Architecture and decisions

| ADR | Decision in this repository |
|---|---|
| ADR-01 | A unified monorepo contains both services and root Compose configuration while keeping Gradle modules independently buildable. |
| ADR-02 | Hexagonal Architecture separates framework-free `domain/` and `application/` code from infrastructure adapters. |
| ADR-03 | Kafka runs natively in KRaft mode without ZooKeeper for asynchronous service integration. |
| ADR-04 | Event-Carried State Transfer populates account-service's `CustomerRef`; event IDs and versions support idempotent, stale-event-safe synchronization after publisher transaction commit. The consumer uses manual acknowledgment. |
| ADR-05 | Pessimistic account locking (`SELECT ... FOR UPDATE` / `PESSIMISTIC_WRITE`) serializes concurrent movements and protects balances. |
| ADR-06 | Optional `Idempotency-Key` persistence makes retried `POST /movimientos` calls safe; stored account-number and amount fingerprints reject reuse for a different request payload. |
| ADR-07 | `BaseDatos.sql` initializes PostgreSQL schemas and integrity constraints; Hibernate validates rather than mutates the schema. |
| ADR-08 | Java 17, Spring Boot 4, and Gradle provide the application and build baseline. |
| ADR-09 | Springdoc publishes the API documentation; `X-Correlation-Id` is added to MDC for request log correlation. |
| ADR-10 | Money uses `BigDecimal` via `Money`; customers are soft-deactivated by setting status false to preserve history. |
| ADR-11 | `Person` retains required `gender`, `age`, and `identification` values aligned with SQL schema and seed rows. |
| ADR-12 | Report dates use ISO-8601 `YYYY-MM-DD` in `/reportes?fecha=start,end&cliente={id}`. |
| ADR-13 | Accounts and movements are not deleted; their routes intentionally omit `DELETE`. Customer deactivation remains soft-delete. |
| ADR-14 | DDD rich aggregates and immutable `Money`, `AccountNumber`, and `DateRange` value objects enforce domain invariants. |
| ADR-15 | TDD follows Red → Green → Refactor, with pure domain tests preceding adapters. |
| ADR-16 | Only the latest movement in an account's timeline can be edited, preserving historical running balances. |
| ADR-17 | Injectable `java.time.Clock` supports deterministic time-dependent behavior and tests. |
| ADR-18 | List APIs use bounded pagination and create endpoints return `201 Created` with `Location`. |
| ADR-19 | Each service uses an independent multi-stage Java 17 Dockerfile, a non-root application user, and health checks. |
| ADR-20 | The Postman collection exercises API behavior including validation, password omission, RFC 7807 responses, idempotency, and reports. |
| ADR-21 | Internal code and technical messages are English; Spanish is retained only for required routes, `"Saldo no disponible"`, and SQL seed names. |

## Future reliability upgrades

The current Kafka publisher sends events after database commit. This is suitable for the technical exercise and avoids publishing rolled-back events, but it does not guarantee delivery if Kafka is unavailable during the publication attempt.

The reliability upgrade for a production environment is a Transactional Outbox:

1. Persist integration events in PostgreSQL inside the business transaction.
2. Publish pending outbox records through a relay worker.
3. Retry failed deliveries with bounded exponential backoff.
4. Use dead-letter handling after the configured retry limit.
5. Keep event IDs and consumer version checks as duplicate/stale-event protection.

Other production upgrades documented for a later phase are:

- Liquibase migrations for transactional schema evolution.
- Distributed tracing with OpenTelemetry and propagated trace context.
- Micrometer business metrics exported to Datadog or Splunk.
- Datadog dashboards and alerts, or Splunk dashboards and alerts.
- Structured application logs sent to Datadog or Splunk for indexing and analysis.
- Kafka dead-letter topics for repeated consumer failures.

### API overview

| Service | Routes | Local URL |
|---|---|---|
| Customer | `/clientes` (create, read, list, update, patch, soft-deactivate) | `http://localhost:8081` |
| Account | `/cuentas` (create, read, list, update, patch) | `http://localhost:8082` |
| Account | `/movimientos` (register, read, list, correct latest movement) | `http://localhost:8082` |
| Account | `/reportes?fecha=YYYY-MM-DD,YYYY-MM-DD&cliente={id}` | `http://localhost:8082` |

There is deliberately no `DELETE /cuentas` or `DELETE /movimientos` endpoint. Customer responses omit passwords.

OpenAPI UI: [Customer Swagger UI](http://localhost:8081/swagger-ui.html) and [Account Swagger UI](http://localhost:8082/swagger-ui.html).

## Prerequisites

- Java 17 for local Gradle execution.
- Docker Engine/Desktop with Docker Compose v2 for the full stack and Testcontainers tests.
- `curl` and `jq` to run `scripts/smoke-e2e.sh`.

The Gradle wrapper downloads the configured Gradle version; no separately installed Gradle is required.

## Run locally with Docker Compose

From the repository root:

```bash
docker compose config
docker compose up -d --build
docker compose ps
```

Compose starts PostgreSQL 16, Kafka 3.9 in KRaft mode, and both services. PostgreSQL runs `BaseDatos.sql` on initial database-volume creation. Kafka advertises `kafka:9092` to clients on the Compose network; the services use that endpoint. The services wait for PostgreSQL and Kafka health checks before starting.

Health endpoints:

```bash
curl -fsS http://localhost:8081/actuator/health
curl -fsS http://localhost:8082/actuator/health
```

Run the end-to-end HTTP smoke checks after the services become healthy:

```bash
./scripts/smoke-e2e.sh
```

Stop the containers while retaining PostgreSQL data:

```bash
docker compose down
```

### Kafka KRaft configuration and reset

Compose binds Kafka's broker and controller listeners to `0.0.0.0` inside the container so they accept connections. The broker advertises `PLAINTEXT://kafka:9092`; the combined KRaft broker/controller also advertises its controller endpoint as `CONTROLLER://kafka:9093` so Kafka 3.9 does not fall back to the wildcard bind address during storage initialization. The controller quorum voter `1@kafka:9093` matches that listener. Host-side Kafka clients need a separately configured host-resolvable advertised listener.

To recreate Kafka and reset its container-local log data:

```bash
docker compose up -d --force-recreate kafka
docker compose logs --tail=100 kafka
docker compose ps
```

Kafka has no named data volume in this configuration. To reinitialize the PostgreSQL schemas and seed data as well, remove the database volume (**this permanently deletes local database data**):

```bash
docker compose down -v
docker compose up -d --build
```

## Run a service from Gradle

The Gradle wrapper can build or launch either module:

```bash
./gradlew :customer-service:bootRun
./gradlew :account-service:bootRun
```

By default, the applications expect PostgreSQL on `localhost:5432` and Kafka on `localhost:9092`. The Compose Kafka broker advertises `kafka:9092`, which resolves only inside the Compose network; a host-run application needs Kafka configured with an advertised address resolvable from the host. To avoid a bootstrap/metadata address mismatch, use `docker compose up -d --build` for the supported full local stack.

## Database

`BaseDatos.sql` creates `customer_schema` and `account_schema`, their tables, constraints, indexes, and seed data. It includes the seed customers **Jose Lema**, **Marianela Montalvo**, and **Juan Osorio**, plus matching account-side customer references and accounts. Hibernate is configured to validate the schema rather than create or update it. The SQL script is mounted read-only into PostgreSQL's initialization directory.

PostgreSQL only runs initialization scripts when its data directory is empty. Updating `BaseDatos.sql` does not automatically alter an existing database. Liquibase is the planned migration strategy for schema evolution; until it is introduced, use the explicit destructive volume-reset steps above only for disposable local environments.

## Build and tests

Build both executable jars:

```bash
./gradlew :customer-service:bootJar :account-service:bootJar -x test
```

Run both modules' unit, web, and integration tests:

```bash
./gradlew :customer-service:test :account-service:test
```

Integration tests use Testcontainers and require a working Docker daemon. They apply the root `BaseDatos.sql` to PostgreSQL containers; the account event integration test also starts a Kafka KRaft container.

Run the account concurrency integration suite:

```bash
./gradlew :account-service:test --tests "*ConcurrencyIntegrationTest"
```

The suite coordinates concurrent HTTP withdrawals and idempotent retries, then verifies persisted movements and balances against real PostgreSQL.

## Postman

Import [`postman/banking-microservices.postman_collection.json`](postman/banking-microservices.postman_collection.json). The collection has `customerBaseUrl`, `accountBaseUrl`, and request-state variables; run service setup requests in order where a created customer or account ID is needed. The collection includes create/read/list/update routes, movement deposit/withdrawal/idempotency/error flows, reports, and both health endpoints.

## Troubleshooting

- **Kafka reports `advertised.listeners` contains `0.0.0.0`:** inspect `docker compose config` and the Kafka container environment. `0.0.0.0` belongs only in `KAFKA_LISTENERS`; the advertised values must use routable hostnames (`PLAINTEXT://kafka:9092,CONTROLLER://kafka:9093`). Recreate Kafka and inspect its logs.
- **A service cannot connect to Kafka:** Compose services use `kafka:9092`. The broker advertises this hostname, so host-run clients need a separately configured host-resolvable advertised listener. Check Kafka health and `docker compose logs kafka`.
- **Database tables or seed rows are missing:** the init script only runs against an empty PostgreSQL volume. Inspect `docker compose logs postgres`; reset the volume only if deleting local DB data is acceptable.
- **A service exits during startup:** check `docker compose logs customer-service account-service`, database credentials, port availability, and whether PostgreSQL schema validation passes.
- **Testcontainers cannot start:** start Docker Desktop/Engine and confirm the current user can access its daemon.
- **Smoke script reports missing tools:** install `curl` and `jq`, then rerun the script after both health endpoints return healthy.
