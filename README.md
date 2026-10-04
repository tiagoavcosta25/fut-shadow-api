# FUT Shadow API

Backend/API for **FUT Shadow**, a browser extension for the EA Sports FC Ultimate Team Web App.

The API is responsible for authentication, sessions, licensing, bootstrap/config delivery, version policy and future billing integration. It is intentionally kept **out of the search → bid hot path**; after bootstrap, the extension should operate locally.

## Stack

- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA / Hibernate
- PostgreSQL
- Liquibase
- Docker / Docker Compose
- Maven
- JUnit / Mockito
- Testcontainers

## Architecture

The backend starts as a **modular monolith**, organized by domain:

```text
auth/
user/
session/
license/
device/
bridge/
config/
release/
billing/
security/
common/
```

Liquibase owns database schema evolution. Hibernate should validate the schema rather than create or mutate it automatically.

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.liquibase.enabled=true
```

## Local setup

Start PostgreSQL for local application development:

```bash
docker compose up -d
```

Check running containers:

```bash
docker compose ps
```

Run the application:

```bash
./mvnw spring-boot:run
```

Windows:

```powershell
mvnw.cmd spring-boot:run
```

Stop PostgreSQL:

```bash
docker compose down
```

Stop PostgreSQL and remove its local volume:

```bash
docker compose down -v
```

> `down -v` deletes the local PostgreSQL data. Use it only when you intentionally want a clean database.

## Tests

Tests are organized by level:

```text
src/test/java/com/futshadow/api/
├── unit/
├── component/
└── integration/
```

JUnit tags are used for explicit grouping:

```text
@Tag("unit")
@Tag("component")
@Tag("integration")
```

Run the normal test suite (`*Test` classes; currently unit + component):

```bash
./mvnw test
```

Windows:

```powershell
mvnw.cmd test
```

Run only unit tests:

```bash
./mvnw test -Dgroups=unit
```

Run only component tests:

```bash
./mvnw test -Dgroups=component
```

Run integration tests explicitly (`*IT` classes):

```bash
./mvnw test -Dtest=*IT -Dgroups=integration
```

Windows:

```powershell
mvnw.cmd test -Dtest=*IT -Dgroups=integration
```

Test requirements:

```text
Unit tests
→ no PostgreSQL
→ no Docker

Component tests
→ no PostgreSQL
→ no Docker

Integration tests
→ PostgreSQL provided by Testcontainers
→ Docker must be running
→ local PostgreSQL does NOT need to be running
```

Integration tests use a real temporary PostgreSQL container with Liquibase + Hibernate validation.

See `TESTING.md` for the testing conventions and examples.

## Build

Build the project:

```bash
./mvnw clean install
```

> At the moment, `*IT` integration tests are executed explicitly as shown above. If Maven Failsafe is introduced later, the convention can become `mvn test` for unit/component and `mvn verify` for integration.

## Health check

With the API running:

```text
GET /actuator/health
```

Expected result:

```json
{
  "status": "UP"
}
```

## Database migrations

Liquibase changelogs live under:

```text
src/main/resources/db/changelog/
├── db.changelog-master.yaml
└── changes/
    └── 001-initial-schema.yaml
```

The master changelog includes the individual migration files.

Applied migrations should be treated as immutable history. Future schema changes should be added as new migrations, for example:

```text
002-add-sessions.yaml
003-add-refresh-tokens.yaml
```

## Current development order

```text
Foundation ✅
→ Users ✅
→ Register ✅
→ Register tests ✅
→ Login
→ JWT
→ Sessions + Refresh Tokens
→ Licensing
→ /api/bootstrap
→ Bridge delivery/signing
→ Extension integration
→ Devices / Releases / Feature Flags
→ Billing
```

## Current checkpoint

The current backend slice covers:

```text
Spring Boot + PostgreSQL + Liquibase
User entity + repository
POST /auth/register
request validation
BCrypt password hashing
global API exception handling
unit tests
component tests
integration test with Testcontainers
```

The next implementation step is `POST /auth/login`.
