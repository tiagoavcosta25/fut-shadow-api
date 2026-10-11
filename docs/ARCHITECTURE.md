# FUT Shadow Backend/API Architecture

## Purpose

Stable architecture reference for FUT Shadow.

For the exact current work order, read `ROADMAP.md`.

## 1. System shape

```text
Browser Extension
    ↓ HTTPS for auth/bootstrap/config/billing setup
Spring Boot modular monolith
    ↓
PostgreSQL + Liquibase
```

Critical performance rule:

```text
The backend must never add meaningful latency to:
EA search response → candidate decision → bid/buy call
```

Trading latency-sensitive logic stays local to the extension/client.

## 2. Stack

```text
Java 21
Spring Boot 4.x
Spring Security 7.x
Spring Data JPA / Hibernate
PostgreSQL
Liquibase
Maven
Docker / Docker Compose
Testcontainers
```

Outbound HTTP:

```text
Spring RestClient
→ Apache HttpClient 5 classic
→ PoolingHttpClientConnectionManager
```

Authentication:

```text
Spring Security OAuth2 Resource Server
Nimbus JwtEncoder / JwtDecoder
HS256 currently
```

Do not add a custom JWT filter or JJWT without a concrete need.

## 3. Architecture style

Use a modular monolith with package-by-domain.

Current main shape:

```text
com.futshadow.api/
├── auth/
├── billing/
│   ├── dto/
│   └── paddle/
├── bootstrap/
├── client/
│   └── dto/
├── common/
│   └── web/
├── ea_persona/
├── license/
├── license_type/
├── license_template/
├── security/
├── session/
├── user/
├── user_license_claim/
└── FutShadowApiApplication.java
```

The generic `client/` package may contain reusable transport configuration such as:

```text
ClientConfiguration
HttpClientConfiguration
ConnectionConfiguration / timeout configuration
ConnectionPoolConfiguration
```

Provider-specific behavior stays in `billing/paddle/`.

Do not create Maven submodules or microservices.

## 4. API routing

Application controllers use custom `@ApiController` plus MVC path-prefix configuration so app routes receive `/api`.

Example:

```java
@ApiController
@GetMapping("/bootstrap")
```

is externally:

```text
GET /api/bootstrap
```

Actuator remains:

```text
/actuator/health
```

Security matchers must use externally visible `/api/...` paths.

## 5. Users and roles

```text
users
-----
uid UUID PK
email VARCHAR(320) UNIQUE NOT NULL
password_hash VARCHAR(255) NOT NULL
role user_role NOT NULL
```

```text
user_role = USER | ADMIN
```

Normal registration always creates `USER`.

Never accept role from the registration body.

PostgreSQL native enums use Hibernate `NAMED_ENUM`.

## 6. Authentication

Passwords:

```text
BCrypt
```

Email normalization:

```java
trim().toLowerCase(Locale.ROOT)
```

Unknown email and wrong password should produce equivalent invalid-credentials behavior.

Access JWT target lifetime:

```text
~15 minutes
```

Claims:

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

Spring Security Resource Server validates signature, issuer and timestamps before controllers run.

Do not manually check JWT expiry in controllers.

## 7. Admin authorization

Method security:

```java
@EnableMethodSecurity
```

Role mapping:

```text
JWT role=ADMIN
→ ROLE_ADMIN
→ @PreAuthorize("hasRole('ADMIN')")
```

Expected behavior:

```text
missing/invalid JWT → 401
valid USER on ADMIN method → 403
valid ADMIN → method runs
```

`created_by` comes from authenticated `JWT.sub`, never request input.

Short-lived JWT role staleness is accepted for v1.

## 8. Sessions and refresh tokens

Session lifetime target:

```text
~30 days
```

Refresh token:

```text
opaque cryptographically random token
raw token → client only
SHA-256 hash → DB only
```

Rotation:

```text
raw token
→ hash
→ lookup
→ validate token + session
→ mark old token used
→ create replacement
→ old.replaced_by_uid = new uid
→ issue new access JWT
→ commit
```

Logout:

```text
JWT.sid
→ revoke Session
→ revoke refresh tokens
→ 204
```

Already-issued access JWT stays valid until its short expiry.

## 9. EA persona

Stable EA-side identifier:

```text
personaId
```

Database type:

```text
BIGINT
```

Race hardening remains deferred until there is a concrete need.

## 10. Licensing boundary

```text
Authentication != License
Payment != License
```

Licensing remains provider-independent.

Core model:

```text
license_types
license_templates
licenses
user_license_claims
```

`LicenseService` owns license issuance and active-license rules.

Billing may call `LicenseService` only after a trusted payment event has been verified.

## 11. Billing boundary

```text
Paddle
→ external payment provider

billing/
→ payment state
→ internal product mapping
→ Paddle integration
→ webhook processing

license/
→ entitlement rules
→ license issuance
```

The browser success page is not authoritative proof of payment.

Authoritative paid-license flow:

```text
Paddle transaction.completed
→ verify Paddle-Signature against raw body
→ event idempotency
→ resolve Payment
→ Payment PAID
→ LicenseService.issueLicense(...)
```

## 12. Billing transaction boundaries

Checkout creation deliberately avoids holding one DB transaction open across the remote Paddle call.

```text
TX 1
→ create local Payment PENDING
→ commit

HTTP
→ PaddleClient.createTransaction(...)

TX 2
→ assign external txn_...
→ commit
```

This leaves a local `Payment.uid` available as the correlation key sent in:

```text
custom_data.fut_shadow_payment_uid
```

Webhook handling is different: it is local DB/domain work and should be atomic.

```text
@Transactional
reserve/process event id
→ validate Payment ↔ Paddle transaction
→ mark Payment PAID
→ issue License
→ commit
```

If later domain work fails, the whole webhook-processing transaction rolls back.

## 13. HTTP client architecture

Current structure:

```text
PaddleClient
    ↓
Spring RestClient
    ↓
HttpComponentsClientHttpRequestFactory
    ↓
Apache HttpClient 5 classic
    ↓
PoolingHttpClientConnectionManager
    ↓
network
```

`RestClient` and Apache classic `HttpClient` are synchronous/blocking.

The caller thread performs the remote request and waits for Paddle.

The connection pool manages reusable network connections; it is **not** a worker-thread pool.

Do not add a custom `ExecutorService` assuming Apache classic requests will use it automatically.

Reusable transport configuration lives in `client/`.

Paddle-specific configuration stays in `billing/paddle/`:

```text
base URL
Authorization header
Paddle API version/header
Paddle request/response DTOs
webhook signature verification
```

Do not add blind automatic retries to `POST /transactions` without a deliberate idempotency/reconciliation strategy.

## 14. Bootstrap

Current bootstrap endpoint:

```text
GET /api/bootstrap
```

It derives the user from the access JWT and asks licensing for an active license.

Current contract direction:

```text
authenticated but unlicensed
→ 200 + licensed=false

authenticated + active license
→ 200 + licensed=true + license details
```

A license is active only when:

```text
revoked_at == null
AND now >= template.valid_from
AND now < template.expires_at
```

Do not persist redundant `ACTIVE` / `EXPIRED` state.

The bootstrap will later become the extension startup/config boundary, but the backend still stays outside the EA trading hot path.

## 15. Database / Liquibase

Liquibase owns schema.

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.liquibase.enabled=true
```

JPA annotations map/validate schema but do not replace Liquibase constraints.

Applied persistent migrations are immutable.

Concurrency-sensitive uniqueness must ultimately be backed by DB constraints.

## 16. Current implementation snapshot

Functional enough:

```text
auth/register/login
JWT issuance + Resource Server validation
roles + method security
sessions
refresh token hashing/rotation
logout/revocation
/api/me
EA persona foundations
license type/template foundations
manual license issuance
active-license lookup
GET /api/bootstrap
Payment schema/entity
generic Apache HTTP client configuration
Paddle RestClient/PaddleClient
backend-driven Paddle Sandbox checkout
Payment PENDING → Paddle txn_... mapping
Paddle webhook endpoint
Paddle-Signature verification
transaction.completed processing
event-id idempotency
Payment PAID
LicenseService issuance from verified payment
local Cloudflare Quick Tunnel webhook testing
```

Current focus is **backend cleanup/structure improvements before connecting the extension to bootstrap**.

## 17. Non-goals now

```text
microservices
Kafka
Kubernetes
Redis without demonstrated need
complex RBAC
instant JWT blacklist
multiple payment-provider abstraction
subscriptions
large admin dashboard
distributed locking
license issuer/audit redesign
large frontend
full async HTTP rewrite
blind POST retries
large test pass while implementation is still moving quickly
```
