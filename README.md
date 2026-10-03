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

Start PostgreSQL:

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

Run tests:

```bash
./mvnw test
```

Build the project:

```bash
./mvnw clean install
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
Foundation
→ Users
→ Register / Login
→ JWT
→ Sessions + Refresh Tokens
→ Licensing
→ /api/bootstrap
→ Bridge delivery/signing
→ Extension integration
→ Devices / Releases / Feature Flags
→ Billing
```

## First target

The first backend milestone is:

```text
Spring Boot starts
+ PostgreSQL connects
+ Liquibase migrations run
+ Hibernate validates the schema
+ /actuator/health returns UP
```

After that, implementation moves to the `User` domain and authentication flow.
