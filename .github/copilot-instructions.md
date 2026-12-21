# GitHub Copilot Instructions

These rules apply to all future work in this repository. Implement only the task requested, preserve existing behavior, and do not introduce application code or dependencies unless the task calls for them.

## Language and technology

- Use Java 17, Spring Boot 4, and Gradle in a multi-project monorepo.
- Use PostgreSQL for persistence and Apache Kafka in KRaft mode for messaging.
- All code, package names, class and method names, DTOs, comments, log messages, and developer documentation must be in English.
- Spanish is permitted only for mandatory external contract elements: the REST paths `/clientes`, `/cuentas`, `/movimientos`, and `/reportes`; the exact error message `"Saldo no disponible"`; and seed-data names in `BaseDatos.sql`. Do not translate or otherwise change these contract elements.

## Architecture and domain

- Use Hexagonal Architecture (Ports & Adapters) and Domain-Driven Design.
- Keep domain logic independent of frameworks and infrastructure. Code under `domain/` must have zero imports from Spring, JPA, or Kafka.
- Model `Customer` and `Account` as rich aggregates that enforce their own invariants.
- Model `Money`, `AccountNumber`, and `DateRange` as immutable Value Objects. Use `BigDecimal` through `Money` for every monetary amount; never use floating-point types for money.
- Keep adapters, application services/use cases, and domain code strictly separated. Depend on ports at architectural boundaries rather than allowing domain code to call infrastructure.

## Test-first workflow

- Always use Red -> Green -> Refactor: add a failing test, implement the smallest behavior that makes it pass, then improve the design while keeping tests green.
- Write pure JUnit 5 domain tests without a Spring application context before implementing adapters.
- Keep domain tests deterministic and fast. Inject `java.time.Clock` wherever application behavior depends on time so time-sensitive behavior can be tested deterministically.
- Add adapter/integration tests for persistence and messaging behavior; use Testcontainers where infrastructure integration needs verification. Do not use Karate DSL; use Postman for API collections and Testcontainers for integration tests.

## Data integrity and concurrency

- Register account movements within `@Transactional` boundaries and acquire pessimistic write locks (`SELECT ... FOR UPDATE` / `PESSIMISTIC_WRITE`) before reading and changing the account balance.
- Support an optional `Idempotency-Key` header on `POST /movimientos`; retries must not apply the same movement more than once.
- Permit editing only the latest movement. Preserve historical running balances; never modify an older movement in a way that corrupts the balance history.
- Validate monetary and account invariants in the domain, not only in controllers or persistence adapters.

## Events and projections

- Use Event-Carried State Transfer for customer data needed by `account-service`; maintain a local ACL projection named `CustomerRef` rather than synchronously coupling account operations to customer-service.
- Publish domain/integration events only after the database transaction commits.
- Make consumers idempotent and safe under out-of-order delivery. Track and check event version and/or `lastEventId` so stale or duplicate events cannot overwrite newer projection state.

## API standards

- Use Java `record` types for request and response DTOs, with Jakarta Bean Validation on incoming data.
- Never expose JPA entities or customer passwords in API responses.
- Return RFC 7807 `ProblemDetail` errors through `@RestControllerAdvice`. An insufficient-balance response must be `422 Unprocessable Entity` and contain the exact message `"Saldo no disponible"`.
- Use only the required Spanish REST paths: `/clientes`, `/cuentas`, `/movimientos`, and `/reportes`; keep all other API identifiers, fields, and documentation in English.
- `/reportes` accepts `fecha=start,end&cliente={id}` with ISO-8601 calendar dates (`YYYY-MM-DD`).
- Bound pagination on list endpoints. Return `201 Created` and a `Location` header when a resource is created.
- Do not add `DELETE` endpoints for `/cuentas` or `/movimientos`. Customer deletion, if supported, must be soft deletion at `/clientes`.

## Observability and runtime security

- Document APIs with Springdoc OpenAPI/Swagger.
- Use SLF4J/Logback structured logging and propagate a `correlationId` through MDC. Do not log passwords, secrets, or sensitive customer data.
- Run Docker images as non-root users and provide application health checks.
- Keep secrets out of source, logs, images, and committed configuration.

## Database and seed data

- `BaseDatos.sql` is the database bootstrap/seed script. Use database `CHECK` constraints, indexes, and defaults for `gender`, `age`, and `identification` on seed data as appropriate to the schema.
- Preserve Spanish seed-data names in `BaseDatos.sql`; all other identifiers and comments remain English.
- Do not add Flyway or Liquibase. Do not add Karate DSL.
- Keep schema constraints aligned with domain invariants, while retaining domain validation as the authoritative business-rule boundary.

## Change discipline

- Follow existing repository conventions and keep changes scoped to the requested task.
- Do not add Java application code until explicitly requested.
- Update relevant documentation when behavior or architecture changes. Verify changes with the narrowest applicable tests and build checks; report checks that could not be run.
