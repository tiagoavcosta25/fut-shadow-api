# FUT Shadow — Testing Guide

## Current development stance

Testing is part of the intended architecture, but feature/structure velocity is still prioritized.

Do not delete the test structure. Resume focused coverage around critical security, licensing, billing and bootstrap flows before production.

## Test levels

### Unit

Isolated business-rule tests.

Best targets:

```text
AuthService
JwtService
SessionService
RefreshTokenService
LicenseService
Payment entity state transitions
PaddleWebhookVerifier
```

Examples:

```text
invalid credentials rejected
refresh token state rules
expired license inactive
SINGLE_USE second claim rejected
REUSABLE does not create permanent claim
Payment PENDING → PAID rules
invalid webhook signature rejected
```

### Component

Spring controller/slice tests, normally with `@WebMvcTest`.

Best targets:

```text
routing
request validation
JSON mapping
status codes
Spring Security authorization
```

Examples:

```text
USER on ADMIN endpoint → 403
ADMIN on ADMIN endpoint → allowed
invalid request → 400
/api/bootstrap without JWT → 401
webhook route does not require FUT Shadow JWT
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
payment persistence
webhook idempotency
verified payment → license issuance
```

Integration tests should never depend on the developer's manually installed PostgreSQL.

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

## Commands

Windows:

```powershell
mvnw.cmd test
mvnw.cmd test -Dgroups=unit
mvnw.cmd test -Dgroups=component
mvnw.cmd test -Dtest=*IT -Dgroups=integration
```

Possible later convention:

```text
mvn test
→ unit + component

mvn verify
→ unit + component + integration
```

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

## Security priorities

Before production:

```text
public auth routes stay public
missing/invalid/expired JWT → 401
USER on ADMIN endpoint → 403
ADMIN on ADMIN endpoint → allowed
refresh token reuse rejected
revoked session cannot refresh
logout revokes refresh capability
```

Existing access JWTs remain valid until their short expiry after logout unless a future stateful revocation mechanism is added.

## Licensing priorities

Unit:

```text
template outside validity window rejected
SINGLE_USE first issuance succeeds
SINGLE_USE second issuance rejected
REUSABLE behavior correct
revoked license inactive
active state derived from template + revoked_at
```

Integration:

```text
composite claim PK enforces uniqueness
native PostgreSQL enums map correctly
manual ADMIN grant persists license
paid flow persists exactly one license
active-license query returns correct template/window
```

Concurrency-sensitive uniqueness must be backed by DB constraints, not only `exists(...)` checks.

## Billing/webhook priorities

High priority:

```text
invalid Paddle signature rejected
malformed Paddle-Signature rejected
non-transaction.completed event ignored safely
same Paddle event delivered twice issues one license only
two concurrent copies of the same event do not issue two licenses
Paddle transaction ID must match Payment.externalTransactionId
payment maps to correct internal LicenseTemplate
browser success redirect alone never activates license
verified transaction.completed marks Payment PAID
verified transaction.completed issues expected license
```

Webhook idempotency is especially important because providers may redeliver events.

## Bootstrap priorities

```text
missing/invalid JWT → 401
valid user without active license → 200 + licensed=false
valid user with active license → 200 + licensed=true
expired template → licensed=false
revoked license → licensed=false
template validFrom/expiresAt boundaries behave correctly
```

## Smoke tests during fast development

Useful manual checks:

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
POST /api/billing/checkout
Paddle checkout opens
Paddle webhook reaches local tunnel
Payment becomes PAID
license is issued
GET /api/bootstrap returns licensed=true
```

## E2E once extension is connected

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

Also cover the purchase transition:

```text
bootstrap licensed=false
→ checkout
→ Paddle payment
→ webhook
→ bootstrap licensed=true
```

Keep E2E coverage small and focused on the most valuable user flows.

## Apache HTTP client tests — only if useful

Do not test Apache's own pooling implementation.

Potential focused tests:

```text
Paddle 4xx/5xx maps to controlled application failure
connection/request timeout produces controlled failure
Paddle response without transaction id is rejected
Paddle response without checkout URL is rejected
```
