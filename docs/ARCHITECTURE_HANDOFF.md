# FUT Shadow Backend/API Architecture — Current

## Purpose

Stable architecture reference for FUT Shadow.

For a new AI/dev session, read `NEXT_CHAT_HANDOFF.md` first because it also contains the current conversational state and unfinished code review.

---

## 1. System shape

```text
Browser Extension
    ↓ HTTPS for auth/bootstrap/config/billing setup
Spring Boot modular monolith
    ↓
PostgreSQL
+ Liquibase
```

Critical performance rule:

```text
The backend must never add meaningful latency to:
EA search response → candidate decision → bid/buy call
```

The trading hot path stays local to the extension/client.

---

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

HTTP integration:
Spring RestClient
Apache HttpClient 5 classic/blocking transport
```

Authentication:

```text
Spring Security OAuth2 Resource Server
Nimbus JwtEncoder / JwtDecoder
HS256 currently
```

Do not add a custom JWT filter or JJWT without a concrete need.

---

## 3. Architecture style

Use a modular monolith with package-by-domain.

```text
com.futshadow.api/
├── auth/
├── billing/
├── common/
│   └── web/
├── ea_persona/
├── license/
├── license_type/
├── license_template/
├── security/
│   ├── jwt/
│   ├── refresh_token/
│   ├── session/
│   └── token/
├── session/
├── user/
└── FutShadowApiApplication.java
```

Billing direction:

```text
billing/
├── BillingService.java
├── CheckoutController.java
├── BillingWebhookController.java
├── Payment.java
├── PaymentRepository.java
├── PaymentStatus.java
├── dto/
└── paddle/
    ├── PaddleClient.java
    ├── PaddleClientConfiguration.java
    ├── PaddleProperties.java
    └── PaddleWebhookVerifier.java
```

There may also be a generic `clients/` package for reusable HTTP transport configuration/helpers, but do not move Paddle-specific behavior there.

Do not create Maven submodules or microservices.

---

## 4. API routing

Application controllers use custom `@ApiController` plus MVC path-prefix configuration so app routes receive `/api`.

Example:

```java
@ApiController
@RequestMapping("/auth")
```

is exposed as:

```text
/api/auth/...
```

Actuator remains:

```text
/actuator/health
```

Security matchers must use externally visible `/api/...` paths.

---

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

---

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

Spring Security Resource Server validates signature, issuer, and timestamps before controllers run.

Do not manually check `jwt.getExpiresAt()` in controllers.

---

## 7. Admin authorization

Method security:

```java
@EnableMethodSecurity
```

JWT role mapping:

```text
role=ADMIN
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

---

## 8. Sessions and refresh tokens

Session:

```text
uid UUID PK
user_uid UUID NOT NULL
user_agent VARCHAR(512) NULL
ip_address VARCHAR(45) NULL
created_at TIMESTAMPTZ NOT NULL
expires_at TIMESTAMPTZ NOT NULL
revoked_at TIMESTAMPTZ NULL
```

Target session lifetime:

```text
~30 days
```

Refresh token:

```text
opaque cryptographically random token
raw token → client only
SHA-256 hash → DB only
```

```text
refresh_tokens
--------------
uid UUID PK
session_uid UUID FK NOT NULL
token_hash VARCHAR(64) UNIQUE NOT NULL
created_at TIMESTAMPTZ NOT NULL
expires_at TIMESTAMPTZ NOT NULL
used_at TIMESTAMPTZ NULL
revoked_at TIMESTAMPTZ NULL
replaced_by_uid UUID NULL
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

---

## 9. EA persona

```text
ea_personas
-----------
uid UUID PK
user_uid UUID NOT NULL
ea_persona_id BIGINT UNIQUE NOT NULL
persona_name VARCHAR(50) NULL
created_at TIMESTAMPTZ NOT NULL
```

`personaId` is the stable EA-side identifier currently used.

---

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

`LicenseService` owns license rules.

Billing may call `LicenseService` only after a trusted payment event is verified.

License issuer/source audit redesign is intentionally deferred.

---

## 11. Billing boundary

```text
Paddle
→ external payment provider

billing/
→ payment state, product mapping, provider integration

license/
→ entitlement issuance rules
```

The browser success page is not authoritative proof of payment.

Authoritative paid-license flow:

```text
Paddle transaction.completed
→ verify Paddle-Signature
→ webhook idempotency
→ Payment PAID
→ LicenseService.issueLicense(...)
```

---

## 12. HTTP client architecture

Current learning-oriented choice:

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

Why Apache HttpClient 5 here:

```text
connection pool control
per-route/total limits
connect/socket/response/connection-request timeouts
connection TTL
idle/expired connection eviction
TLS/proxy/retry strategies later
```

`RestClient` is synchronous.

Apache **classic** `HttpClient` is blocking/synchronous.

The caller thread executes the request and waits for the remote response.

The connection pool manages reusable network connections; it is not a worker-thread pool.

Do not create an `ExecutorService` and assume Apache classic requests will use it automatically.

If true async/non-blocking HTTP is desired later, that is a different client stack (`CloseableHttpAsyncClient` / async connection manager, or WebClient/reactive choices).

---

## 13. Database / Liquibase

Liquibase owns schema.

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.liquibase.enabled=true
```

JPA annotations map/validate schema but do not replace Liquibase constraints.

Applied persistent migrations are immutable.

During intentionally disposable local development, rewriting an initial migration is acceptable only if the DB is dropped/recreated.

---

## 14. Current checkpoint

Confirmed functional enough:

```text
auth/register/login
JWT issuance + Resource Server validation
role claim + method security
sessions
refresh token hashing/rotation
logout/revocation
/api/me
EA persona foundations
license type/template foundations
manual licensing foundations
Payment schema/entity foundations
Paddle Sandbox product/price
manual Paddle Sandbox checkout/transaction test
```

Current unfinished area:

```text
PaddleClientConfiguration
→ Apache HttpClient 5 pool/timeouts
→ RestClient bean wiring
→ PaddleClient implementation
```

Next after HTTP client configuration:

```text
PaymentRepository (if not already created)
PaddleClient.createTransaction(...)
BillingService.createCheckout(...)
POST /api/billing/checkout
persist Paddle txn_...
return checkout URL
```

Then:

```text
Paddle webhook endpoint
signature verification
transaction.completed
idempotency
Payment PAID
LicenseService
```

---

## 15. Non-goals now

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
large test pass while feature is moving quickly
```
