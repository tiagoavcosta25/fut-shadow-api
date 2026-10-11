# FUT Shadow — Architecture

## Purpose

Stable architecture reference for the backend.

For the current work order, see `ROADMAP.md`.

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
licensing.template
licensing.claim
licensing.license
```

Owns entitlement templates, one-claim-per-user/template enforcement, license issuance/revocation and active-license lookup.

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

Application orchestration for extension startup. It currently composes licensing state and is expected to compose more startup data later.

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
  "sub": "user-uuid",
  "sid": "session-uuid",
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

Keep JPA relationships lazy by default when practical; load required graphs explicitly for use cases that need them.

The active-license query currently uses `JOIN FETCH` for its template because bootstrap needs template data immediately.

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
