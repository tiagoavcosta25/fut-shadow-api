# FUT Shadow — Architecture

## Purpose

Stable architecture reference for the backend.

For the current work order and the explicit refactor stop-line, see `ROADMAP.md`.

## System shape

```text
Browser Extension
    ↓ HTTPS for auth/bootstrap/billing/config
Spring Boot modular monolith
    ↓
PostgreSQL + Liquibase
```

Critical rule:

```text
The backend must not enter the latency-sensitive EA path:
search response → candidate decision → bid/buy
```

Trading decisions remain local to the extension/client.

## Maven modules

```text
fut-shadow-api/
├── fut-shadow-shared/
├── fut-shadow-security/
├── fut-shadow-identity/
├── fut-shadow-licensing/
├── fut-shadow-ea/
├── fut-shadow-billing/
├── fut-shadow-bootstrap/
└── fut-shadow-app/
```

`fut-shadow-app` is the only executable Spring Boot module. All others are library modules.

### Dependency direction

```text
shared
security
identity  → shared + security
licensing → shared + identity
ea        → shared
billing   → shared + security + licensing
bootstrap → shared + security + licensing
app       → all modules
```

Maven boundaries are intentional. A module should declare only the feature modules it is allowed to use.

Important forbidden directions:

```text
shared    → any business module
security  → identity/billing/licensing
licensing → billing
identity  → billing
feature   → app
```

## Module responsibilities

### `fut-shadow-shared`

Technical cross-cutting infrastructure only:

```text
shared.web
shared.exception
shared.http
```

It contains the custom `@ApiController`, API prefix configuration, common exception infrastructure and reusable Apache HTTP-client construction.

### `fut-shadow-security`

Domain-independent security primitives:

```text
security.jwt
security.token
```

It owns JWT/token mechanics, not users/sessions/auth workflows.

### `fut-shadow-identity`

```text
identity.auth
identity.user
identity.session
identity.refresh
```

Owns register/login/logout, users, server-side sessions and refresh-token rotation.

### `fut-shadow-licensing`

```text
licensing.api
licensing.template
licensing.claim
licensing.license
```

Owns entitlement templates, one-claim-per-user/template enforcement, license issuance/revocation and active-license lookup.

`licensing.api` is the supported boundary for other Maven modules. Licensing's own controllers do not need to route through the facade; they call the appropriate licensing service directly.

### `fut-shadow-ea`

```text
ea.persona
```

Owns EA-specific persisted identity/state. It does not move trading latency-sensitive logic into the backend.

### `fut-shadow-billing`

```text
billing.checkout
billing.payment
billing.webhook
billing.paddle.client
billing.paddle.config
billing.paddle.webhook
```

Owns payment lifecycle, checkout orchestration, Paddle integration and trusted payment completion.

### `fut-shadow-bootstrap`

Application orchestration for extension startup. It composes stable APIs from other modules rather than reaching into their persistence models.

### `fut-shadow-app`

Composition/runtime module:

```text
FutShadowApiApplication
app.SecurityConfiguration
application.yml
Liquibase
static resources
```

Global route security belongs here because it knows the complete application surface.

## Application service, DTO and persistence boundaries

The target convention is intentionally simple:

```text
Controller
    ↓
Service                  → DTO / result / primitive / void
    ↓
Repository               → JPA entity
    ↓
Database
```

For cross-module calls:

```text
Other Maven module
    ↓
Module facade / module API
    ↓
Service                  → DTO / result / primitive / void
    ↓
Repository               → JPA entity
```

### JPA entities

JPA entities are persistence/domain implementation details. They may be loaded, mutated and passed around while a use case is executing, but they should not be returned from application-facing service methods, serialized by controllers, or exposed to another Maven module.

Repositories return entities. A service may inject multiple repositories from its own Maven module when it needs several entities to implement one use case. Do not add `Resolver`/`Loader` layers merely to hide a repository call.

Example:

```text
LicenseService
→ LicenseRepository
→ LicenseTemplateRepository
```

is acceptable because both repositories belong to `fut-shadow-licensing` and the service is implementing a licensing use case.

### Services

Application-facing service methods return stable values such as records/DTOs/results rather than JPA entities.

Examples:

```text
issueLicense(...)      → IssuedLicense
findActiveLicense(...) → Optional<ActiveLicense>
createTemplate(...)    → LicenseTemplateDetails
```

The entity-to-result mapping happens before the service method returns, while the transaction/persistence context is still available.

This is a target convention for new and currently-touched code. Existing unrelated services are not to be mass-refactored only for stylistic consistency; migrate them when that area next changes for product work.

### Controllers

A controller inside a module calls that module's service directly:

```text
LicenseController
→ LicenseService
```

Do not force:

```text
LicenseController
→ LicensingFacade
→ LicenseService
```

The facade is not an extra web layer.

A controller may return the service result directly when it is exactly the desired HTTP contract. Do not create a second `FooResponse` record with identical fields solely to preserve a theoretical layering rule.

Create a separate HTTP response DTO only when HTTP representation and application result genuinely need to evolve independently.

### Inter-module facade

A facade exists to protect Maven/module boundaries:

```text
Billing / Bootstrap
→ LicensingFacade
→ licensing services
```

Other modules should depend on `com.futshadow.api.licensing.api.*`, not on `licensing.license.*`, `licensing.template.*`, repositories or JPA entities.

A facade can be thin/pass-through. Its value is the stable module boundary, not additional business logic.

### Business rules and repository access

Keep logic where it naturally belongs:

```text
Repository
→ persistence/query concerns

Entity
→ invariants/rules intrinsic to that entity

Service
→ use-case orchestration across repositories/entities

Policy/domain component
→ only when a concrete, reusable rule becomes too complex to belong to one entity/service
```

Do not introduce a policy/resolver abstraction in anticipation of future complexity. Extract one only after a real repeated/complex rule appears.

### Transactions

Use Spring's annotation consistently:

```java
org.springframework.transaction.annotation.Transactional
```

Use-case service methods own their transaction boundaries. Read-only use cases use `@Transactional(readOnly = true)`; write use cases use normal `@Transactional`.

The service maps entities to DTO/results before returning. Facades are normally non-transactional delegators. If a caller already owns a transaction, Spring's default `REQUIRED` propagation lets the called service participate in that transaction.

Example: billing's payment-completion transaction can include licensing issuance atomically.

## API routing

Controllers annotated with custom `@ApiController` receive the `/api` prefix through `WebConfiguration`.

Example:

```java
@ApiController
@GetMapping("/bootstrap")
```

is exposed as:

```text
GET /api/bootstrap
```

Actuator is outside that prefix:

```text
/actuator/health
```

## Security model

Spring Security OAuth2 Resource Server validates bearer JWTs.

Current JWT claims:

```json
{
  "iss": "https://api.futshadow.com",
  "sub": "user-uid",
  "sid": "session-uid",
  "role": "USER|ADMIN",
  "iat": 0,
  "exp": 0
}
```

Current access-token target lifetime:

```text
15 minutes
```

Session/refresh-token target lifetime:

```text
30 days
```

Refresh tokens are opaque random values; only their SHA-256 hashes are persisted.

Global application route policy lives in `fut-shadow-app`:

```text
/api/auth/**                  public
/api/billing/paddle/webhook   public to FUT Shadow JWT, Paddle signature required
/actuator/health              public
/pay.html                     public
all other routes              authenticated
```

ADMIN authorization uses method security such as:

```java
@PreAuthorize("hasRole('ADMIN')")
```

## Persistence

Liquibase owns schema changes. Hibernate validates the schema.

```text
fut-shadow-app/src/main/resources/db/changelog/
```

Current major persisted areas:

```text
users / sessions / refresh_tokens
ea_personas
license_templates / user_license_claims / licenses
payments
processed_webhook_events
```

Keep JPA relationships lazy by default when practical; load the graph required by the current use case explicitly.

The active-license query uses `JOIN FETCH` for its template so `LicenseService` can build `ActiveLicense` inside its read transaction without leaking a lazy JPA relationship to callers.

## Outbound HTTP

Current stack:

```text
Spring RestClient
→ HttpComponentsClientHttpRequestFactory
→ Apache HttpClient 5 classic
→ PoolingHttpClientConnectionManager
```

The Apache client is synchronous/blocking. Its connection pool is a network-connection pool, not a worker-thread pool.

Reusable transport construction lives in `fut-shadow-shared`; Paddle-specific configuration and behavior stay in `fut-shadow-billing`.


## Non-goals now

```text
microservices
Kafka
Redis without a demonstrated need
Kubernetes
generic multi-payment-provider framework
subscriptions
complex RBAC
distributed locking
full async HTTP rewrite
large frontend
```
