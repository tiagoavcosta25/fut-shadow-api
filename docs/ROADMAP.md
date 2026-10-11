# FUT Shadow — Current Roadmap

## Current checkpoint

The backend billing/bootstrap milestone is functional.

Before connecting the browser extension to the real bootstrap flow, the current focus is:

```text
backend cleanup
→ package / responsibility review
→ naming / structure improvements
→ error handling / transaction-boundary cleanup where justified
→ config cleanup
→ then return to extension integration
```

Do not restart architecture design or introduce large rewrites without a concrete problem.

## Done / functional enough

```text
Spring Boot + PostgreSQL + Liquibase

Auth/security
- register/login
- BCrypt
- JWT access tokens
- role claim + method security
- sessions
- opaque refresh tokens
- refresh rotation
- logout/session revocation
- /api/me

EA/persona
- EA persona foundations

Licensing
- LicenseType / LicenseTemplate foundations
- manual license issuance
- SINGLE_USE / REUSABLE foundations
- active-license lookup
- GET /api/bootstrap

Billing
- Payment schema/entity
- reusable Apache HttpClient 5 transport configuration
- Spring RestClient Paddle client
- Paddle Sandbox product + one-time EUR price
- backend-driven checkout
- Payment PENDING
- Paddle txn_... persistence
- checkout URL
- Paddle API key auth
- Paddle transaction.completed webhook
- Paddle-Signature verification
- event-id idempotency
- Payment PAID
- verified payment → LicenseService.issueLicense(...)
- local Cloudflare Quick Tunnel testing
```

## Current cleanup topics

Work through these only when they are useful:

```text
[ ] review package structure after recent billing/bootstrap additions
[ ] remove stale classes/config left from earlier drafts
[ ] normalize naming of generic client configuration records/classes
[ ] validate required configuration at startup where useful
[ ] keep provider-specific DTOs under billing/paddle
[ ] keep controller → orchestration service → domain/service boundaries clear
[ ] review exception mapping so generic DB integrity errors are not hidden
[ ] review webhook race handling / duplicate-event response behavior
[ ] keep transactions short around remote HTTP
[ ] avoid broad EAGER relationships; use query-specific fetches where needed
```

This is a cleanup pass, not an architecture rewrite.

## Next product milestone — connect extension to bootstrap

Once backend cleanup is done:

```text
extension login / refresh
→ access token
→ GET /api/bootstrap
→ licensed=false → LOCKED / purchase path
→ licensed=true → READY
```

First useful E2E product flow:

```text
user without license
→ login
→ bootstrap licensed=false
→ buy license
→ Paddle checkout
→ webhook
→ license issued
→ bootstrap licensed=true
→ extension READY
```

## After extension bootstrap integration

```text
bridge/config signing/delivery
EA persona/session association as needed
release/version compatibility
device hardening only if justified
```

## Testing before production

Testing remains intentionally deprioritized while features/structure are moving, but the following are high priority before production:

```text
auth/security
refresh/session revocation
LicenseService rules
SINGLE_USE DB uniqueness
active-license/bootstrap
invalid Paddle signature
duplicate Paddle event
concurrent duplicate-event race
Payment ↔ Paddle transaction correlation
verified payment issues exactly one license
browser success redirect alone never activates a license
```

See `TESTING.md`.

## Deferred

```text
license issuer/audit redesign
subscriptions
subscription cancellation lifecycle
refund handling beyond minimal state
multiple payment providers
complex RBAC
Redis without demonstrated need
Kafka
microservices
Kubernetes
distributed locking
large frontend
full async HTTP rewrite
blind POST retries
large test pass while implementation is still moving quickly
```

## Architecture rule

The backend stays out of:

```text
EA search response
→ candidate decision
→ bid/buy call
```
