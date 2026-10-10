# FUT Shadow — Testing Guide

## Current development note

Testing is still part of the intended architecture, but current development is temporarily prioritizing feature velocity.

Do not delete the testing structure. Resume coverage around the critical licensing/bootstrap/security flows before production.

---

## Test levels

### Unit

Isolated class/business-rule tests.

Best targets:

```text
AuthService
JwtService
SessionService
RefreshTokenService
LicenseService
license claim policy
```

No Spring context, PostgreSQL or Docker required.

Examples:

```text
invalid credentials rejected
refresh token state rules
expired license inactive
SINGLE_USE second claim rejected
REUSABLE does not create permanent claim
```

### Component

Spring slice/controller tests, normally with `@WebMvcTest`.

Best targets:

```text
routing
request validation
JSON
status codes
Spring Security authorization
```

Examples:

```text
/admin/license-types with USER → 403
/admin/license-types with ADMIN → allowed
invalid request → 400
```

### Integration

Real Spring + Hibernate + Liquibase + PostgreSQL Testcontainers.

Best targets:

```text
register/login
JWT authentication
refresh rotation
logout
JPA native enum mappings
license claim persistence
manual ADMIN grant
active-license query
bootstrap
webhook idempotency later
```

Integration tests should never depend on the developer's manually installed/local PostgreSQL.

---

## Current structure

```text
src/test/java/com/futshadow/api/
├── unit/
├── component/
└── integration/
```

Tags:

```java
@Tag("unit")
@Tag("component")
@Tag("integration")
```

Naming:

```text
*Test.java
→ unit/component

*IT.java
→ integration
```

---

## Commands

Windows:

```text
mvnw.cmd test
mvnw.cmd test -Dgroups=unit
mvnw.cmd test -Dgroups=component
mvnw.cmd test -Dtest=*IT -Dgroups=integration
```

Possible later convention with Maven Failsafe:

```text
mvn test
→ unit + component

mvn verify
→ unit + component + integration
```

---

## Testcontainers pattern

```java
@Tag("integration")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class SomeIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17");
}
```

This verifies the real integration between:

```text
Spring Security
Controller
Service
Repository
Hibernate
Liquibase
PostgreSQL
```

---

## Security test priorities

Before production, verify:

```text
public auth routes stay public
missing/invalid/expired JWT → 401
USER on ADMIN endpoint → 403
ADMIN on ADMIN endpoint → allowed
refresh token reuse rejected
revoked session cannot refresh
logout revokes refresh capability
```

Remember: existing access JWTs remain valid until their short expiry after logout unless a future stateful revocation mechanism is added.

---

## Licensing test priorities

Unit:

```text
template outside validity window rejected
SINGLE_USE first issuance succeeds
SINGLE_USE second issuance rejected
REUSABLE issuance behavior correct
revoked license inactive
active state derived from template + revoked_at
```

Integration:

```text
composite claim PK enforces uniqueness
native PostgreSQL enums map correctly
manual ADMIN grant persists license
created_by points to authenticated admin
license issuance persistence remains correct
```

Concurrency-sensitive uniqueness should ultimately be backed by DB constraints, not only `exists(...)` checks.

---

## Billing test priorities — when billing tests resume

When billing exists:

```text
invalid webhook signature rejected
same Paddle event twice issues one license only
payment maps to correct internal template
browser success redirect alone never activates license
verified payment issues the expected license
```

Webhook idempotency is a high-priority integration test because providers may redeliver events.

---

## Smoke tests

Useful manual checks during fast development:

```text
/actuator/health
register
login
refresh
logout
/api/me
ADMIN creates license type
ADMIN creates license template
ADMIN manually issues license
active-license lookup
```

Smoke tests can be manual while the feature is moving quickly; automate critical behavior later.

---

## E2E later

Once the extension is connected:

```text
extension login
→ tokens
→ bootstrap
→ active license accepted
→ extension READY
```

and:

```text
JWT expires
→ refresh
→ retry
→ bootstrap continues working
```

Keep E2E coverage small and focused on the most valuable user flows.


---

## Apache HTTP client tests — later, only if useful

Do not block current implementation on these.

Possible focused tests:

```text
Paddle 4xx/5xx maps to expected application failure
connection/request connectionConfiguration produces controlled failure
Paddle response without transaction id is rejected
Paddle response without checkout URL is rejected
```

Do not write tests merely to assert Apache's own connection-pool implementation.
