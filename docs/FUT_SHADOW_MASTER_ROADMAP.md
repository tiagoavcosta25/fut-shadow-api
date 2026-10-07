# FUT Shadow — Master Roadmap / Current Order of Work

## Purpose

This file is the current implementation-order reference.

Core boundaries remain:

```text
Authentication != License
Payment != License
Backend never enters search → bid hot path
```

---

## Phase 1 — Foundation — DONE

```text
Spring Boot project
PostgreSQL
Liquibase
Spring Data JPA
Spring Security
health endpoint
Docker/Testcontainers foundations
```

Schema remains owned by Liquibase; Hibernate uses `ddl-auto=validate`.

---

## Phase 2 — Users + basic auth — DONE

```text
users
register
login
BCrypt password hashing
/api/me
```

User now includes:

```text
role = USER | ADMIN
```

Registration never accepts role from the client.

---

## Phase 3 — JWT + sessions + refresh + logout — FUNCTIONAL V1

Implemented/current direction:

```text
JWT access tokens
sub = user UID
sid = session UID
role = USER|ADMIN

sessions
opaque refresh tokens
refresh-token hashing
rotation
used/replaced chain
logout
session revocation
refresh-token revocation
```

Target lifetimes:

```text
access JWT ~15 min
session ~30 days
refresh token <= session expiry
```

JWT validation is handled by Spring Security OAuth2 Resource Server/JwtDecoder.

No custom JWT filter is required for the current implementation.

Known hardening that can wait:

```text
concurrent refresh race/reuse hardening
advanced session/device policy
instant revocation of already-issued access JWTs
```

---

## Phase 4 — Licensing — CURRENT

Current model:

```text
license_types
license_templates
licenses
user_license_claims
```

Admin authorization is now implemented through:

```text
JWT role
→ ROLE_ADMIN
→ @PreAuthorize("hasRole('ADMIN')")
```

Current work:

```text
1. create/manage LicenseType
2. create/manage LicenseTemplate
3. implement LicenseService.issueLicense(...)
4. manual ADMIN grant endpoint
5. active-license lookup
```

Rules:

```text
SINGLE_USE
→ insert UserLicenseClaim
→ same (user, license_type) cannot be consumed twice

REUSABLE
→ no UserLicenseClaim row required
```

License activity:

```text
revoked_at is null
AND valid_from <= now
AND expires_at > now
```

Recommended audit addition now, while schema is still easy to reset:

```text
license.issue_source
→ MANUAL_ADMIN | PAYMENT | SELF_CLAIM | SYSTEM

license.issued_by_user_uid nullable
```

This keeps manual/payment provenance visible without coupling licenses to any provider.

---

## Phase 5 — First bootstrap — NEXT

Implement:

```http
GET /api/bootstrap
```

Initial response should contain only what is needed:

```text
user/account state
license state
client/version policy
feature flags
placeholder bridge/bootstrap metadata
```

Bootstrap checks:

```text
JWT valid
user/account valid
session policy as required
license active
client version compatible
```

At the end of this phase, `dev-connected` should authenticate and become READY using the backend.

---

## Phase 6 — Bridge/config signing

After basic bootstrap works:

```text
bridge/bootstrap versions
payload storage
payload hashing
server-side signature
client-side verification
```

Prove transport and verification before adding heavy protection.

---

## Phase 7 — Extension connected integration

```text
extension login
refresh
bootstrap
license rejection handling
bridge/config resolution
```

The extension should call the API from its extension background/service-worker context where appropriate.

No backend call is allowed in the critical search-result → bid/buy execution path.

---

## Phase 8 — EA persona/session association and devices

EA persona foundations already exist.

Later complete:

```text
associate selected EA persona with relevant session/device context
device registration
device limits
optional device fingerprint/keypair hardening
```

Do not block usable v1 licensing/bootstrap on cryptographic device binding.

---

## Phase 9 — Releases / feature flags / compatibility

```text
release metadata
minimum supported extension version
forced update policy
feature flags
bridge compatibility
```

---

## Phase 10 — Billing — AFTER LICENSING

Billing intentionally remains after the licensing domain is stable.

Flow:

```text
user chooses product
→ backend creates checkout
→ provider handles payment
→ signed webhook
→ verify signature
→ idempotent event processing
→ BillingService resolves product/user
→ LicenseService issues PAYMENT license
```

Important:

```text
webhook does not use FUT Shadow ADMIN JWT
browser success URL is not proof of payment
provider-specific IDs stay in billing, not core License
```

Likely billing pieces:

```text
Payment
PaymentStatus
PaymentRepository
CheckoutController
BillingWebhookController
BillingService
provider client/verifier
```

Do not build a provider-agnostic framework for five providers before choosing one.

---

## Testing status

Testing exists and remains part of the architecture, but development is currently prioritizing feature velocity.

When returning to tests, priority should be:

```text
LicenseService rules
ADMIN endpoint authorization
SINGLE_USE concurrency/DB guarantee
manual grant integration
active license lookup
bootstrap
webhook signature failure
webhook idempotency
```

---

## Immediate next tasks

```text
NOW
1. finish LicenseTemplate/admin creation flow
2. implement LicenseService.issueLicense(...)
3. implement manual ADMIN license grant
4. decide/add license issue audit fields
5. implement active license lookup

THEN
6. /api/bootstrap
7. extension connected flow
8. bridge signing/delivery

LATER
9. devices/hardening
10. billing/provider integration
11. release/config hardening
```

---

## Non-goals for current v1

```text
microservices
Kafka
Kubernetes
Redis without demonstrated need
complex RBAC
instant JWT blacklist
large admin dashboard
multiple payment-provider abstraction
distributed locking
```

Build the smallest clean backend that supports the extension correctly.
