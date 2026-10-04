# FUT Shadow Backend/API Architecture — Agent Handoff

## Purpose

This document is the backend/API architecture handoff for FUT Shadow.

It is intended for another AI agent, Codex session, or developer who needs enough context to continue implementation without re-deriving the system design.

The current architectural direction is:

```text
Chrome/Opera Extension
        │
        │ HTTPS during auth/bootstrap/config
        ▼
Spring Boot API
        │
        ▼
PostgreSQL
+ Liquibase
```

A future billing/payment provider such as Stripe may be integrated through webhooks.

The backend should initially be built as a **modular monolith**, not microservices.

---

# 1. Project context

FUT Shadow is a browser extension for the EA Sports FC Ultimate Team Web App.

The extension contains:

- UI;
- local sniping engine;
- reverse-engineered EA integration;
- Transfer Market searching;
- buy/bid logic;
- listing/move/navigation logic;
- rating/filtering logic;
- runtime configuration.

A separate protection architecture exists for hiding as much EA-specific integration as reasonably possible without adding latency to the search → bid path.

The API discussed here supports that architecture.

The backend is primarily responsible for:

- authentication;
- sessions/tokens;
- licensing;
- devices;
- remote bridge/config delivery;
- feature flags;
- extension version policy;
- release metadata;
- future billing/payment integration.

The backend must **not** sit in the hot search → bid path.

---

# 2. Main goals

The API should provide:

```text
Auth
Licensing
Device/session management
Bridge/config bootstrap
Feature flags
Version enforcement
Release metadata
Future billing/webhooks
```

The extension should ideally perform one bootstrap call after authentication and then operate locally.

Example:

```text
Extension starts
    ↓
Login / refresh session
    ↓
GET /api/bootstrap
    ↓
API validates:
    user
    licence
    device/session
    extension version
    ↓
API returns:
    licence state
    bridge package
    feature flags
    client policy
    user metadata
    ↓
Extension becomes READY
```

No API call is required between EA search results and `bid()`.

---

# 3. Technology stack

Preferred stack:

```text
Java
Spring Boot
Spring Security
Spring Data JPA / Hibernate
PostgreSQL
Liquibase
Docker
```

Optional later additions:

```text
Object storage for bridge/release blobs
Redis only if there is a demonstrated need
Payment provider such as Stripe
```

Avoid adding unnecessary infrastructure early:

```text
No microservices
No Kafka
No Kubernetes
No API Gateway
No dedicated OAuth server
No Redis unless needed
```

---

# 4. Architectural style

Use a **modular monolith**.

Prefer package-by-domain rather than one global controller/service/repository layer.

Recommended package layout:

```text
com.futshadow.api

auth/
    AuthController
    AuthService
    JwtService
    RefreshTokenService

user/
    User
    UserRepository
    UserService

license/
    License
    LicenseController
    LicenseService

device/
    Device
    DeviceController
    DeviceService

session/
    Session
    SessionRepository
    SessionService

bridge/
    BridgeController
    BridgeService
    BridgeVersion
    BridgeSigner
    BridgeEncryptor

config/
    BootstrapController
    ConfigService
    FeatureFlag
    FeatureFlagService

release/
    Release
    ReleaseController
    ReleaseService

billing/
    BillingService
    CheckoutController
    WebhookController
    SubscriptionService
    PaymentEvent

security/
    SecurityConfig
    JwtAuthenticationFilter
    CurrentUser

common/
    ApiExceptionHandler
    ClockProvider
    CryptoUtils
```

The package structure can evolve, but domain boundaries should remain clear.

---

# 5. Authentication model

Recommended model:

```text
Short-lived access token
+
Long-lived opaque refresh token
```

## Access token

Use JWT.

Suggested lifetime:

```text
10–15 minutes
```

JWT contains only necessary claims, for example:

```json
{
  "sub": "user-uuid",
  "sessionId": "session-uuid",
  "iat": 0,
  "exp": 0
}
```

Do not put sensitive licence/config data directly in the JWT.

## Refresh token

Use a random opaque token, not another JWT.

Example lifecycle:

```text
Client receives random refresh token
        ↓
Client stores it securely enough for the browser-extension context
        ↓
Server stores only a hash/fingerprint
        ↓
Refresh rotates token
        ↓
Old token becomes invalid
```

Potential DB representation:

```text
refresh_tokens
--------------
id
session_id
token_hash
created_at
expires_at
revoked_at
replaced_by
```

Refresh token rotation should be used.

---

# 6. Password storage

Use one-way password hashing.

Recommended:

```text
Argon2
or
BCrypt
```

Never store plaintext passwords.

Never use reversible encryption for passwords.

---

# 7. Core auth endpoints

Initial endpoint set:

```http
POST /auth/register
POST /auth/login
POST /auth/refresh
POST /auth/logout
```

Authenticated endpoints:

```http
GET /api/me
GET /api/license
GET /api/bootstrap
```

Later:

```http
GET  /api/devices
POST /api/devices/register
POST /api/devices/{id}/revoke
```

---

# 8. Spring Security model

Use stateless HTTP security for normal API requests.

Current v1 security configuration should stay deliberately small:

```text
PasswordEncoder bean
→ BCrypt for password hashing

SecurityFilterChain
→ CSRF disabled
→ HTTP session policy STATELESS
→ /auth/** permitted
→ /actuator/health permitted
→ everything else authenticated
```

Conceptual configuration:

```java
http
    .csrf(csrf -> csrf.disable())
    .sessionManagement(session ->
        session.sessionCreationPolicy(
            SessionCreationPolicy.STATELESS
        )
    )
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/auth/**").permitAll()
        .requestMatchers("/actuator/health").permitAll()
        .anyRequest().authenticated()
    );
```

Why CSRF is disabled in this design:

```text
The API does not use cookie-based authenticated HTTP sessions.
Authenticated requests will use:

Authorization: Bearer <JWT>

The browser does not automatically attach that bearer token to arbitrary
cross-site requests, so the classic CSRF threat model does not apply to the
normal API authentication flow.
```

If authentication is later moved into automatically-sent cookies, this decision must be revisited.

## CORS and extension requests

CORS is a browser-enforced cross-origin policy; it is not an authentication mechanism and does not protect the API from `curl`, Postman, another backend, or any non-browser client.

Preferred extension architecture:

```text
EA page / injected UI
        ↓ message
extension background/service worker
        ↓ HTTPS
FUT Shadow API
```

The extension background/service worker should call the FUT Shadow API using the extension's own permissions/`host_permissions`. Do not assume the EA website origin is the API's trusted origin merely because the extension runs on the EA page.

Do not add broad CORS rules pre-emptively. Configure CORS only when a concrete browser integration requires it, and then allow only the required origins, methods and headers.

A JWT filter will later validate access tokens and create the Spring Security authentication context.

Payment-provider webhook routes may later be unauthenticated from Spring Security's user perspective, but must be validated using the provider's webhook signature.

---

# 9. PostgreSQL + Liquibase

PostgreSQL is the relational database.

Liquibase owns schema evolution.

Hibernate should not mutate production schema automatically.

Recommended settings:

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.liquibase.enabled=true
```

Current changelog structure:

```text
src/main/resources/db/changelog/
    db.changelog-master.yaml

    changes/
        001-initial-schema.yaml
```

The master changelog includes migration files explicitly:

```yaml
databaseChangeLog:
  - include:
      file: changes/001-initial-schema.yaml
      relativeToChangelogFile: true
```

`001-initial-schema.yaml` may contain several small, coherent changeSets, for example one table or logical schema change per changeSet.

Applied migrations are immutable history. Once a migration has been applied to a database that must be preserved, do not rewrite it to make future changes. Add a new migration instead:

```text
002-add-sessions.yaml
003-add-refresh-tokens.yaml
004-add-devices.yaml
...
```

Liquibase is the schema source of truth. JPA annotations describe the Java ↔ SQL mapping and allow Hibernate validation, but they must not be relied on to create production constraints.

---

# 10. Initial data model

The current v1 schema deliberately separates account identity, licence category, dated licence templates, concrete user licences, and single-use claims.

## users

```text
users
-----
uid UUID PK
email VARCHAR(320) NOT NULL UNIQUE
password_hash VARCHAR(255) NOT NULL
```

`uid` is generated by the application/Hibernate in the current JPA direction.

Password rules such as minimum input length belong in request validation before hashing. The database stores only `password_hash`.

## user_metadata

```text
user_metadata
-------------
user_uid UUID PK/FK -> users.uid
created_at TIMESTAMPTZ NOT NULL
last_login_at TIMESTAMPTZ NULL
```

This is a deliberate 1:1 extension table for user metadata that may grow independently later.

Delete policy:

```text
users -> user_metadata
ON DELETE CASCADE
```

Metadata has no meaning without its user.

## claim_policy

PostgreSQL enum:

```text
SINGLE_USE
REUSABLE
```

## license_types

```text
license_types
-------------
uid UUID PK
code VARCHAR NOT NULL UNIQUE
claim_policy claim_policy NOT NULL
created_at TIMESTAMPTZ NOT NULL
```

Examples:

```text
BETA
PREMIUM
```

The type expresses the broad licence category and its claim policy.

## license_templates

```text
license_templates
-----------------
uid UUID PK
code VARCHAR NOT NULL UNIQUE
license_type_uid UUID NOT NULL FK -> license_types.uid
valid_from TIMESTAMPTZ NOT NULL
expires_at TIMESTAMPTZ NOT NULL
created_at TIMESTAMPTZ NOT NULL
```

Examples:

```text
BETA_MARCH
BETA_APRIL
```

A template is a dated concrete issuance window, not a reusable monthly subscription plan.

Database invariant:

```text
CHECK (expires_at > valid_from)
```

Delete policy:

```text
license_types -> license_templates
ON DELETE RESTRICT
```

## licenses

```text
licenses
--------
uid UUID PK
license_template_uid UUID NOT NULL FK -> license_templates.uid
user_uid UUID NOT NULL FK -> users.uid
created_at TIMESTAMPTZ NOT NULL
revoked_at TIMESTAMPTZ NULL
```

Database invariant:

```text
CHECK (revoked_at IS NULL OR revoked_at >= created_at)
```

Delete policies:

```text
users -> licenses
ON DELETE RESTRICT

license_templates -> licenses
ON DELETE RESTRICT
```

The effective licence state is intentionally derived rather than redundantly persisted:

```text
revoked_at != NULL
→ REVOKED/CANCELLED

now < template.valid_from
→ NOT_STARTED

template.valid_from <= now < template.expires_at
and revoked_at IS NULL
→ ACTIVE

now >= template.expires_at
→ EXPIRED
```

Do not persist `ACTIVE`/`EXPIRED` merely as duplicated state. Add a persisted status later only if the domain needs non-derivable states such as `SUSPENDED` or `PENDING_REVIEW`.

## user_license_claims

```text
user_license_claims
-------------------
user_uid UUID NOT NULL FK -> users.uid
license_type_uid UUID NOT NULL FK -> license_types.uid
claimed_at TIMESTAMPTZ NOT NULL

PRIMARY KEY (user_uid, license_type_uid)
```

This table is not a general licence history table. It records consumption of licence types whose `claim_policy` is `SINGLE_USE`.

Example:

```text
BETA.claim_policy = SINGLE_USE

User A claims BETA_MARCH
→ insert (User A, BETA) in user_license_claims

Later BETA_APRIL is offered
→ the same composite PK already exists
→ the user cannot consume BETA again
```

For `REUSABLE` licence types, the application does not create a claim row.

The business layer decides whether a type uses claim enforcement; the composite primary key gives the database concurrency-safe guarantee that the same `(user, license_type)` claim cannot be inserted twice.

Delete policies:

```text
users -> user_license_claims
ON DELETE RESTRICT

license_types -> user_license_claims
ON DELETE RESTRICT
```

## Account status

Account states such as:

```text
ACTIVE
DISABLED
BANNED
```

remain a likely future requirement, but are intentionally not in the current initial schema yet. Account state must remain independent from licence state when added.

---

## sessions

```text
sessions
--------
id UUID PK
user_id FK
device_id FK nullable initially
created_at
last_seen_at
expires_at
revoked_at
ip_hash optional
user_agent optional
```

A login creates a session.

Refresh tokens belong to a session.

Revoking a session invalidates its refresh chain.

---

## refresh_tokens

```text
refresh_tokens
--------------
id UUID PK
session_id FK
token_hash
created_at
expires_at
used_at
revoked_at
replaced_by_token_id nullable
```

Never store the raw refresh token.

---

## devices

```text
devices
-------
id UUID PK
user_id FK
device_name
public_key nullable initially
fingerprint nullable
first_seen_at
last_seen_at
revoked_at
created_at
```

Device binding is a later hardening feature.

Do not block v1 implementation on cryptographic device registration.

---

# 11. Device binding — later phase

Future flow:

```text
First trusted install
    ↓
Client generates keypair
    ↓
POST /api/devices/register
    publicKey
    device metadata
    ↓
API stores public key
```

Later authentication can include a challenge:

```text
API → challenge
Client → signs challenge
API → verifies using stored public key
```

This helps against simple token copying and device sharing.

It does not stop a fully compromised local machine.

---

# 12. Bootstrap endpoint

The recommended main runtime endpoint is:

```http
GET /api/bootstrap
Authorization: Bearer <access-token>
```

Purpose:

> Give the extension everything it needs before starting the bot.

Conceptual response:

```json
{
  "user": {
    "id": "uuid",
    "plan": "beta"
  },

  "license": {
    "active": true,
    "expiresAt": "2027-01-01T00:00:00Z",
    "maxDevices": 2
  },

  "client": {
    "minimumVersion": "41.12.0",
    "latestVersion": "41.12.4",
    "updateRequired": false
  },

  "bridge": {
    "version": 17,
    "eaVersion": "fc27",
    "payload": "...",
    "signature": "..."
  },

  "features": {
    "ratingFilter": true,
    "futggSelling": false,
    "autoBuy": true
  }
}
```

The bootstrap endpoint should validate:

```text
authenticated user
account status
licence state
device/session state
client version
bridge compatibility
```

The extension then works locally.

---

# 13. Bridge/config subsystem

The bridge contains declarative metadata needed to resolve EA-specific functionality in the extension.

The backend needs to version and deliver it.

Possible table:

```text
bridge_versions
---------------
id UUID PK
version INTEGER UNIQUE
ea_version
minimum_client_version
payload
payload_hash
signature
enabled
created_at
```

For early development, storing payload in PostgreSQL is acceptable.

Later:

```text
PostgreSQL
→ bridge metadata

Object storage
→ bridge blob
```

may be preferable.

---

# 14. Bridge signing

The backend should sign bridge payloads.

Conceptually:

```text
Backend holds private signing key
Extension embeds public verification key
```

Server:

```text
payload
→ hash
→ sign(privateKey)
```

Client:

```text
payload + signature
→ verify(publicKey)
```

Purpose:

- integrity;
- authenticity;
- prevent modified bridge payloads being silently accepted.

The private key must never ship with the extension.

---

# 15. Bridge encryption

Encryption may be added on top of signing.

Purpose:

- reduce passive inspection;
- avoid obvious plaintext mappings in API traffic/storage/cache.

Do not confuse encryption with absolute local secrecy.

After authentication, a capable reverser may still observe decrypted runtime data.

Signing is more important for correctness/integrity than encryption.

---

# 16. Feature flags/config

Feature flags should be centrally controllable.

Possible table:

```text
feature_flags
-------------
id
key
enabled
minimum_plan nullable
minimum_client_version nullable
created_at
updated_at
```

Example config:

```json
{
  "ratingFilter": true,
  "sellUsingFutgg": false,
  "autoBuy": true
}
```

Initially, flags can simply be included in `/api/bootstrap`.

Avoid building an over-engineered feature-flag platform.

---

# 17. Client version policy

The API should be able to express:

```text
minimum supported extension version
latest available extension version
forced update yes/no
```

Possible table:

```text
releases
--------
id
version
channel
sha256
storage_key nullable
enabled
required
created_at
```

Bootstrap may return:

```json
{
  "minimumVersion": "41.12.0",
  "latestVersion": "41.12.4",
  "updateRequired": true
}
```

---

# 18. Release storage

Do not necessarily store large extension ZIPs/binaries inside PostgreSQL.

Preferred later model:

```text
PostgreSQL
→ version metadata
→ hash
→ storage key
→ release policy

Object storage
→ actual artifact
```

For an initial prototype, local/static storage may be enough.

---

# 19. Billing module — future requirement

Billing is expected eventually.

Likely providers:

```text
Stripe
or another checkout/subscription provider
```

The domain should be designed so licensing is not coupled directly to Stripe.

Recommended module:

```text
billing/
    BillingService
    CheckoutController
    StripeWebhookController
    SubscriptionService
    PaymentEventService
```

Potential tables:

```text
billing_customers
subscriptions
payment_events
```

---

# 20. Billing flow

Typical future flow:

```text
User chooses a plan
    ↓
Client/backend creates checkout session
    ↓
User pays on provider-hosted checkout
    ↓
Provider processes payment
    ↓
Provider sends webhook to FUT Shadow API
    ↓
API verifies webhook signature
    ↓
API processes event idempotently
    ↓
API creates/updates subscription
    ↓
LicenseService activates/updates licence
    ↓
Extension sees active licence on next bootstrap/refresh
```

Important:

> Never activate a licence merely because the browser visits a `success_url`.

The payment provider webhook is the authoritative payment event.

---

# 21. Billing webhook handling

Webhook endpoint example:

```http
POST /billing/webhook/stripe
```

Requirements:

```text
verify provider signature
preserve original request body if required by provider
deduplicate events
process idempotently
record event result
return successful acknowledgement when processed
```

Possible `payment_events` table:

```text
payment_events
--------------
id UUID PK
provider
provider_event_id UNIQUE
event_type
payload_hash
received_at
processed_at
processing_status
error_message nullable
```

The unique `provider_event_id` prevents duplicate processing.

---

# 22. Billing should call the licence domain

Do not scatter payment logic across `LicenseService`.

Instead:

```text
Stripe webhook
    ↓
BillingService
    ↓
SubscriptionService
    ↓
LicenseService
```

Example:

```text
subscription ACTIVE
→ ensure licence ACTIVE

subscription CANCELED at period end
→ keep licence active until paidThrough date

payment failed
→ apply chosen grace/suspension policy

refund/revocation
→ update licence according to policy
```

The licence module remains provider-independent.

---

# 23. Plan/subscription model

Likely future model:

```text
plans
-----
id
code
name
billing_period
price_reference
max_devices
enabled
```

And:

```text
subscriptions
-------------
id
user_id
provider
provider_customer_id
provider_subscription_id
plan_code
status
current_period_start
current_period_end
cancel_at_period_end
created_at
updated_at
```

Exact schema should wait until the billing provider/business rules are chosen.

Do not over-design billing yet.

---

# 24. API boundaries

Recommended controller boundaries:

```text
/auth/**
    public login/register/refresh/logout

/api/bootstrap
    authenticated extension bootstrap

/api/me
    account info

/api/license
    licence state

/api/devices/**
    device management

/api/releases/**
    release/version metadata

/billing/**
    checkout endpoints for authenticated users

/billing/webhook/**
    provider-signed webhook endpoints
```

Admin endpoints, if needed later, should be separately authorized.

---

# 25. Error model

Use one consistent API error structure.

Example:

```json
{
  "code": "LICENSE_EXPIRED",
  "message": "License is not active.",
  "requestId": "..."
}
```

Potential codes:

```text
AUTH_INVALID_CREDENTIALS
AUTH_TOKEN_EXPIRED
AUTH_SESSION_REVOKED
LICENSE_REQUIRED
LICENSE_EXPIRED
DEVICE_LIMIT_REACHED
DEVICE_REVOKED
CLIENT_UPDATE_REQUIRED
BRIDGE_UNAVAILABLE
BRIDGE_INCOMPATIBLE
BILLING_CHECKOUT_FAILED
```

The extension should react to machine-readable `code`, not fragile message strings.

---

# 26. Observability

At minimum:

```text
structured logs
request IDs
health endpoint
basic metrics later
```

Spring Boot Actuator can provide:

```text
/actuator/health
```

Do not log:

- passwords;
- raw refresh tokens;
- access tokens;
- private keys;
- payment secrets.

Avoid logging full sensitive bridge payloads in production.

---

# 27. Secrets/configuration

Secrets belong in environment variables or a proper secrets mechanism.

Examples:

```text
DATABASE_URL
JWT_SIGNING_KEY / signing material
BRIDGE_PRIVATE_KEY
STRIPE_SECRET_KEY
STRIPE_WEBHOOK_SECRET
```

Never commit production secrets.

Prefer separate configuration for:

```text
local
test
production
```

---

# 28. Local development

Recommended local stack:

```text
Spring Boot app
PostgreSQL in Docker Compose
Liquibase on startup
```

Example workflow:

```text
docker compose up postgres
./mvnw spring-boot:run
```

Integration tests use:

```text
Testcontainers
→ temporary PostgreSQL container
→ Liquibase migrations
→ Hibernate schema validation
```

Docker must be available for integration tests, but the developer's normal local PostgreSQL container does not need to be running.

---

# 28.1 Current backend implementation checkpoint

Current practical state:

```text
Foundation
✓ Spring Boot application boots
✓ PostgreSQL local development setup
✓ Docker Compose
✓ Liquibase enabled
✓ initial schema designed/applied
✓ Hibernate configured with ddl-auto=validate

Users/auth
✓ User JPA entity
✓ UserRepository extends JpaRepository<User, UUID>
✓ RegisterRequest validation DTO
✓ RegisterResponse DTO
✓ AuthService register flow
✓ email normalization
✓ duplicate-email domain exception
✓ BCrypt PasswordEncoder bean
✓ minimal SecurityConfig
✓ POST /auth/register
✓ global API exception handling

Testing
✓ unit test layer
✓ component test layer
✓ integration test layer
✓ JUnit tags: unit / component / integration
✓ MockMvc component tests
✓ Testcontainers PostgreSQL integration test
```

Package-by-domain remains the rule. `user`, `auth`, `security`, `license`, etc. are logical modules implemented as Java packages inside the same Maven/Spring Boot application, not separate Maven modules.

Current application package shape:

```text
com.futshadow.api
├── user/
│   ├── User.java
│   └── UserRepository.java
├── auth/
│   ├── AuthController.java
│   ├── AuthService.java
│   ├── dto/
│   │   ├── RegisterRequest.java
│   │   └── RegisterResponse.java
│   └── exception/
│       └── EmailAlreadyExistsException.java
├── security/
│   └── SecurityConfig.java
└── common/
    └── ApiExceptionHandler.java
```

Current test package shape:

```text
src/test/java/com/futshadow/api/
├── unit/
│   └── auth/
├── component/
│   └── auth/
└── integration/
    └── auth/
        └── RegisterIT.java
```

Avoid adding nested `controller/`, `service/`, `repository/` packages inside each production domain until the domain actually becomes large enough to benefit from them.

Immediate next implementation step:

```text
POST /auth/login
→ login unit tests
→ login component tests
→ LoginIT
→ JWT
```

---


# 29. Testing strategy

Keep the three main automated test levels explicitly separated.

## Unit tests

Location:

```text
src/test/java/com/futshadow/api/unit/
```

Convention:

```java
@Tag("unit")
```

Purpose:

```text
one class / rule in isolation
dependencies mocked
no Spring application context
no PostgreSQL
no Docker
```

Primary targets:

```text
AuthService
LicenseService
SessionService
RefreshTokenService
JwtService
claim policy
version policy
```

## Component tests

Location:

```text
src/test/java/com/futshadow/api/component/
```

Convention:

```java
@Tag("component")
@WebMvcTest(...)
```

Use:

```text
MockMvc
real Spring MVC routing
real JSON binding
real Bean Validation
real controller
real ApiExceptionHandler
real relevant SecurityFilterChain
mocked service dependency
```

Component tests must not require PostgreSQL.

Typical auth assertions:

```text
valid register → 201
short password → 400
invalid email → 400
duplicate email → 409
/auth/** remains publicly accessible
```

## Integration tests

Location:

```text
src/test/java/com/futshadow/api/integration/
```

Naming:

```text
*IT.java
```

Convention:

```java
@Tag("integration")
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
```

PostgreSQL is provided by Testcontainers:

```java
@Container
@ServiceConnection
static final PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");
```

Integration tests exercise real application layers:

```text
MockMvc
→ Spring Security
→ Controller
→ Service
→ PasswordEncoder / domain dependencies
→ Repository
→ Hibernate
→ Liquibase
→ PostgreSQL
```

They require Docker, but must not depend on the developer's local PostgreSQL instance.

Priority integration flows:

```text
register
login
JWT authentication
refresh-token rotation
logout/revocation
licence claiming
bootstrap
Liquibase migrations
JPA repositories
webhook idempotency
```

## Test execution

Current convention:

```text
./mvnw test
→ normal *Test suite (unit + component)

./mvnw test -Dgroups=unit
→ unit only

./mvnw test -Dgroups=component
→ component only

./mvnw test -Dtest=*IT -Dgroups=integration
→ integration tests
```

Use `mvnw.cmd` on Windows.

Maven Failsafe may be introduced later so that:

```text
mvn test
→ unit + component

mvn verify
→ unit + component + integration
```

## Security tests

Security behavior should be tested at component or integration level rather than as a disconnected category.

Verify progressively:

```text
public auth routes remain public
protected routes require JWT
invalid/expired JWT fails
revoked sessions fail
refresh-token reuse fails
wrong role/permission fails when roles are introduced
webhook signature failure is rejected
device limit/revocation policy works
```

---


# 30. Initial implementation phases

Recommended order:

## Phase 1 — foundation

```text
Spring Boot project
PostgreSQL
Liquibase
Docker Compose
health endpoint
```

## Phase 2 — users/auth

```text
users
register
login
password hashing
JWT access tokens
```

## Phase 3 — sessions

```text
sessions
opaque refresh tokens
refresh rotation
logout/revocation
```

## Phase 4 — licensing

```text
licenses
licence validation
/api/license
```

Initially, licences may be manually created in DB/admin tooling.

## Phase 5 — bootstrap

```text
/api/bootstrap
version checks
feature flags
```

## Phase 6 — bridge

```text
bridge_versions
signed payload
bridge selection
bootstrap integration
```

## Phase 7 — extension integration

```text
extension login
token refresh
bootstrap
bridge resolution
```

## Phase 8 — devices

```text
device registration
device limits
optional keypair binding
```

## Phase 9 — releases/config

```text
release metadata
minimum version policy
feature flags
```

## Phase 10 — billing

Once product/payment decisions are clearer:

```text
checkout session
billing customer
subscription
provider webhook
idempotency
LicenseService integration
```

---

# 31. Important design decisions

Unless deliberately changed later:

```text
Backend style:
modular monolith

Language:
Java

Framework:
Spring Boot

Security:
Spring Security

Database:
PostgreSQL

Migrations:
Liquibase

Persistence:
Spring Data JPA / Hibernate

Authentication:
short JWT access token
+
opaque rotating refresh token

Licensing:
own domain, independent of payment provider

Billing:
future module, provider webhooks update licence state

Bridge:
authenticated + versioned + signed
optionally encrypted

Runtime:
API only used before/around bootstrap
never in search → bid hot path
```

---

# 32. Non-goals for v1

Do not spend time yet on:

```text
microservices
Kafka
Kubernetes
Redis
complex RBAC
multi-region deployment
high-scale distributed locking
payment abstraction for five providers
full admin dashboard
perfect anti-reverse-engineering
```

Build the smallest clean backend that supports the extension correctly.

---

# 33. Hosting direction

The application should be container-friendly.

Conceptual deployment:

```text
Dockerized Spring Boot API
        │
        ├── PostgreSQL
        └── optional object storage
```

For early development/beta, low-cost hosting is sufficient.

The exact hosting provider is not a core architectural dependency.

---

# 34. Relationship to the protection architecture

A separate protection handoff describes the extension bridge approach.

The relevant backend responsibilities are:

```text
authenticate user
validate licence
validate version/device
select compatible bridge
sign/encrypt bridge
return bootstrap payload
```

Once bootstrap completes:

> The backend leaves the critical execution path.

This must remain true.

---

# 35. Guiding principles

When adding a feature, ask:

```text
Does this belong to:
identity?
licensing?
device/session?
bridge/config?
release policy?
billing?
```

Keep these domains distinct.

Especially:

```text
Payment != License
```

A payment event may cause a licence change, but payment-provider concepts must not become the licence model itself.

Similarly:

```text
Authentication != License
```

A valid account/session may exist while the licence is expired.

---

# 36. Current recommendation

Build this first:

```text
Spring Boot modular monolith

Modules:
auth
user
session
license
device
bridge
config
release
billing (skeleton/future)

PostgreSQL
Liquibase
Spring Security
JWT access tokens
opaque rotating refresh tokens
```

Billing should be anticipated in the domain model now, but implemented later when the purchase/subscription flow is chosen.

This is the current backend architecture another AI/agent should preserve unless new requirements justify a change.
