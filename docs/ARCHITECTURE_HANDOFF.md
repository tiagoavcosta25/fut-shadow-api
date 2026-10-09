# FUT Shadow Backend/API Architecture — Current Agent Handoff

## Purpose

This is the current backend/API continuation document for FUT Shadow.

Use it when starting a new developer/Codex/AI session so the backend design does not need to be re-derived.

Current architecture:

```text
Browser Extension
    ↓ HTTPS for auth/bootstrap/config
Spring Boot modular monolith
    ↓
PostgreSQL
+ Liquibase
```

Critical rule:

```text
The backend must never add meaningful latency to:
EA search response → candidate decision → bid/buy call
```

Backend interaction happens before/around authentication/bootstrap, not inside the hot trading loop.

---

# 1. Stack

```text
Java 21
Spring Boot
Spring Security
Spring Data JPA / Hibernate
PostgreSQL
Liquibase
Maven
Docker / Docker Compose
Testcontainers
```

Authentication JWT implementation:

```text
Spring Security OAuth2 Resource Server
Nimbus JwtEncoder / JwtDecoder
HS256 currently
```

Do not add JJWT/custom JWT crypto without a concrete reason.

---

# 2. Architecture style

Use a **modular monolith** with package-by-domain.

Current/likely packages:

```text
com.futshadow.api/
├── auth/
├── user/
├── session/
├── ea_persona/
├── license/
├── license_type/
├── license_template/
├── security/
│   ├── jwt/
│   ├── refresh_token/
│   ├── session/
│   └── token/
├── common/
│   └── web/
└── ...
```

Current/new domain:

```text
billing/
```

Later:

```text
bootstrap/config/
bridge/
device/
release/
```

Do not create Maven submodules/microservices for these domains.

---

# 3. API routing

Application controllers use a custom `@ApiController` plus MVC path-prefix configuration so application endpoints receive `/api` without hardcoding it everywhere.

Conceptually:

```java
@ApiController
@RequestMapping("/auth")
```

becomes:

```text
/api/auth/...
```

Actuator remains:

```text
/actuator/health
```

Security matchers must use the externally visible `/api/...` paths.

---

# 4. Users

Current user model:

```text
users
-----
uid UUID PK
email VARCHAR(320) UNIQUE NOT NULL
password_hash VARCHAR(255) NOT NULL
role user_role NOT NULL
```

Native PostgreSQL enum:

```text
USER
ADMIN
```

Normal registration sets:

```text
role = USER
```

The register request must never accept a caller-controlled role.

Java native enum mapping uses:

```java
@Enumerated(EnumType.STRING)
@JdbcTypeCode(SqlTypes.NAMED_ENUM)
```

---

# 5. Authentication

## Passwords

Use BCrypt.

Never store raw passwords.

Email is normalized using trim + lowercase with `Locale.ROOT`.

Login returns the same invalid-credentials behavior for unknown email and wrong password to avoid account enumeration.

---

## Access JWT

Target lifetime:

```text
~15 minutes
```

Current claims:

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

Meaning:

```text
sub
→ user identity

sid
→ session identity

role
→ authorization role
```

JWT payload is signed, not encrypted. Do not place secrets in claims.

---

## JWT validation

Spring Security OAuth2 Resource Server validates incoming Bearer JWTs before controllers execute.

JwtDecoder validates:

```text
signature
issuer
timestamps / exp
```

Do not manually check `jwt.getExpiresAt()` in every controller.

Spring's timestamp validation may include clock-skew tolerance; do not work around this in controllers.

---

# 6. Admin authorization

Method security is enabled:

```java
@EnableMethodSecurity
```

`JwtGrantedAuthoritiesConverter` maps:

```text
JWT role=ADMIN
→ ROLE_ADMIN
```

Admin operations use:

```java
@PreAuthorize("hasRole('ADMIN')")
```

Behavior:

```text
no/invalid JWT → 401
USER JWT → 403
ADMIN JWT → method runs
```

Because role is embedded in the short-lived JWT, DB role changes can remain stale until token expiry. This is accepted for v1.

---

# 7. Sessions

Current DB direction:

```text
sessions
--------
uid UUID PK
user_uid UUID NOT NULL
user_agent VARCHAR(512) NULL
ip_address VARCHAR(45) NULL
created_at TIMESTAMPTZ NOT NULL
expires_at TIMESTAMPTZ NOT NULL
revoked_at TIMESTAMPTZ NULL
```

Invariants:

```text
expires_at > created_at
revoked_at IS NULL OR revoked_at >= created_at
```

Current target session lifetime:

```text
~30 days
```

A login creates a new Session. Multiple sessions per user are allowed for now.

User agent/IP are metadata, not authentication proof.

---

# 8. Refresh tokens

Use an opaque cryptographically random token, not another JWT.

Client receives:

```text
raw refresh token
```

DB stores only:

```text
SHA-256 hash
```

Current hash representation is a fixed 64-character hex string.

Schema:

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

Refresh token expiry is:

```text
min(now + configured refresh lifetime, session.expires_at)
```

So a refresh token can never outlive its Session.

---

## Refresh rotation

Current flow:

```text
raw token
→ hash
→ DB lookup
→ validate session/token expiry/revocation/used state
→ mark old token used
→ create new raw token + DB hash
→ old.replaced_by_uid = new token UID
→ issue new access JWT
→ commit transaction
```

The entire refresh operation should be transactional.

Known hardening to add later:

```text
concurrent refresh race handling
reuse detection / session revocation on replay
```

Do not block current progress on distributed locking.

---

# 9. Logout

Access JWT contains `sid`.

Logout:

```text
POST /api/auth/logout
→ read sid from authenticated JWT
→ revoke Session
→ revoke refresh tokens belonging to Session
→ 204 No Content
```

The already-issued access JWT remains cryptographically valid until `exp`.

This is accepted for v1 because the access token is short-lived and no further refresh is possible after session revocation.

---

# 10. EA personas

Current table:

```text
ea_personas
-----------
uid UUID PK
user_uid UUID NOT NULL FK
ea_persona_id BIGINT UNIQUE NOT NULL
persona_name VARCHAR(50) NULL
created_at TIMESTAMPTZ NOT NULL
```

`ea_persona_id` is the useful stable EA persona identifier from the EA account-info response.

A user may own multiple personas.

Current service direction includes a get-or-create flow with owner validation.

The DB unique constraint on `ea_persona_id` is the final protection against concurrent duplicate creation; application code may catch `DataIntegrityViolationException` after `saveAndFlush()` and re-read the existing row.

Session ↔ EA persona binding can be added when the extension flow needs it; it does not need to block licensing.

---

# 11. Licensing

Licensing is its own domain and is independent from authentication and billing.

```text
Authentication != License
Payment != License
```

## `claim_policy`

Native PostgreSQL enum:

```text
SINGLE_USE
REUSABLE
```

## `license_types`

```text
uid UUID PK
code VARCHAR(55) UNIQUE NOT NULL
claim_policy claim_policy NOT NULL
created_by UUID NOT NULL FK -> users.uid
created_at TIMESTAMPTZ NOT NULL
```

Creation is ADMIN-only.

`created_by` comes from the authenticated admin's `JWT.sub`.

## `license_templates`

```text
uid UUID PK
code VARCHAR(55) UNIQUE NOT NULL
license_type_uid UUID NOT NULL FK -> license_types.uid
created_by UUID NOT NULL FK -> users.uid
valid_from TIMESTAMPTZ NOT NULL
expires_at TIMESTAMPTZ NOT NULL
created_at TIMESTAMPTZ NOT NULL
```

Invariant:

```text
expires_at > valid_from
```

## `licenses`

Current core:

```text
uid UUID PK
user_uid UUID NOT NULL
license_template_uid UUID NOT NULL
created_at TIMESTAMPTZ NOT NULL
revoked_at TIMESTAMPTZ NULL
```

Invariant:

```text
revoked_at IS NULL OR revoked_at >= created_at
```

Effective state:

```text
revoked_at != null
→ revoked

now < valid_from
→ not started

valid_from <= now < expires_at && revoked_at == null
→ active

now >= expires_at
→ expired
```

Do not store duplicated `ACTIVE`/`EXPIRED`.

### License issuance audit — deferred

The license issuer/audit redesign is intentionally deferred.

Current `licenses` remains:

```text
uid
user_uid
license_template_uid
created_at
revoked_at
```

Do not add `issue_source` / issuer fields just to unblock billing. Provider-specific payment identifiers stay in `billing/`.


---

# 12. Licensing services/controllers

Current project can keep separate services for type/template management:

```text
LicenseTypeService
LicenseTemplateService
LicenseService
```

This is reasonable because admin resource management and actual license issuance are distinct operations.

`LicenseTemplateService` may depend on `LicenseTypeService` to reuse its lookup/error behavior.

Admin endpoints:

```text
POST /api/admin/license-types
POST /api/admin/license-templates
POST /api/admin/licenses
```

All should use:

```java
@PreAuthorize("hasRole('ADMIN')")
```

Manual grant target user may come from the request body, but admin actor identity always comes from `JWT.sub`.

---

# 13. License issuance

The central operation should be independent of HTTP:

```text
LicenseService.issueLicense(...)
```

Transactional flow:

```text
find user
→ find template
→ validate current template window
→ obtain type
→ if SINGLE_USE:
     ensure claim does not already exist
     create claim
→ create license
→ persist
```

Manual and billing flows must reuse the same domain operation.

---

# 14. Billing — current focus

Paddle is the selected v1 provider. Keep billing separate from licensing:

```text
billing/
→ checkout/payment/Paddle integration

license/
→ license rules/state
```

Current package direction:

```text
billing/
├── BillingService.java
├── CheckoutController.java
├── BillingWebhookController.java
├── Payment.java
├── PaymentRepository.java
├── PaymentStatus.java
├── dto/
│   ├── CreateCheckoutRequest.java
│   └── CreateCheckoutResponse.java
└── paddle/
    ├── PaddleClient.java
    ├── PaddleProperties.java
    └── PaddleWebhookVerifier.java
```

Do not keep generic `PaymentProviderClient` / `PaymentProviderWebhookVerifier` abstractions for v1. Introduce an interface only if a second provider creates a real need.

Checkout use case:

```text
POST /api/billing/checkout
→ userUid from JWT.sub
→ resolve internal product
→ resolve LicenseTemplate + configured Paddle pri_...
→ create Payment PENDING
→ create Paddle transaction with Payment.uid in custom_data
→ receive Paddle txn_... + checkout URL
→ persist external_transaction_id
→ return paymentUid + checkoutUrl
```

`BillingService.createCheckout(...)` owns that full orchestration. It does not merely create the PENDING row.

It must not mark the payment paid or issue a license. Payment confirmation remains webhook-driven:

```text
Paddle transaction.completed
→ verify Paddle-Signature against raw body
→ idempotency check
→ resolve Payment via correlation data / txn_...
→ mark Payment PAID
→ LicenseService issues license
```

Webhook endpoint does not receive FUT Shadow ADMIN credentials.

Spring Security may `permitAll()` `/api/billing/paddle/webhook` from user JWT auth, but Paddle signature verification is mandatory.

Never activate a license because a browser reaches a checkout success URL.

Use a DB unique Paddle event ID for webhook idempotency, with `external_transaction_id` also unique on Payment.

---

# 15. Bootstrap

Next major runtime endpoint:

```http
GET /api/bootstrap
Authorization: Bearer <access JWT>
```

Purpose:

```text
give the extension everything needed before Start
```

Initial checks:

```text
authenticated user
license state
client version
later device/session policy
bridge compatibility
```

Initial response can carry:

```text
user/account state
license state
feature flags
client version policy
bridge/bootstrap metadata
```

After bootstrap, the bot's trading loop stays local.

---

# 16. Database / Liquibase

Liquibase owns schema:

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.liquibase.enabled=true
```

JPA annotations describe mapping but do not replace Liquibase constraints.

Applied migrations are immutable once a DB must be preserved.

Current local development can still rewrite the initial migration only when the developer intentionally drops/recreates the local DB.

Native PostgreSQL enums are mapped using Hibernate `NAMED_ENUM`.

---

# 17. Error/status conventions

Typical:

```text
register success → 201
login success → 200
refresh success → 200
logout success → 204

missing/invalid JWT → 401
authenticated but forbidden role → 403
invalid refresh token/session → 401
duplicate resource/business conflict → 409 where appropriate
validation failure → 400
```

Prefer stable machine-readable API error codes for extension logic.

---

# 18. Testing

Test levels:

```text
unit
component
integration
```

Integration uses PostgreSQL Testcontainers and must not depend on local Postgres.

Testing is temporarily de-prioritized for development speed, but before production prioritize:

```text
admin authorization
LicenseService rules
SINGLE_USE uniqueness
manual grant
active license lookup
bootstrap
refresh replay/races
billing webhook verification/idempotency
```

---

# 19. Current implementation checkpoint

Completed/functional enough:

```text
Spring Boot/Postgres/Liquibase foundation
register/login
BCrypt
JWT issue/validation
/api/me
role claim + @PreAuthorize
sessions
refresh-token creation/hash/rotation
logout/session refresh revocation
EA persona foundations
LicenseType entity/repository/service direction
LicenseTemplate entity/repository/service direction
licensing schema foundations
```

Current work:

```text
billing / Paddle sandbox integration
Payment + PaymentStatus + PaymentRepository
BillingService.createCheckout(...)
PaddleClient
POST /api/billing/checkout
signed Paddle webhook after checkout creation works
```

Licensing/manual-grant work remains usable, but license-issuer audit redesign is intentionally deferred.

Next billing milestone:

```text
local Payment PENDING
→ Paddle transaction creation
→ persist txn_...
→ return checkout URL
```

Then:

```text
Paddle-Signature verification
transaction.completed
webhook idempotency
Payment PAID
webhook → LicenseService
```

---

# 20. Non-goals for v1

Do not spend time now on:

```text
microservices
Kafka
Kubernetes
Redis without demonstrated need
dedicated OAuth server
complex RBAC
instant JWT blacklist
multi-provider billing abstraction
full admin dashboard
distributed locking
```

Build the smallest clean system that enforces auth/licensing correctly and keeps the EA hot path local.
