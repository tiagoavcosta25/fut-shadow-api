# FUT Shadow — Current Roadmap

## Current checkpoint

The backend is now a **Maven multi-module modular monolith** with explicit feature boundaries.

Functional enough today:

```text
identity/auth/session/refresh
JWT + role authorization
EA persona foundations
license templates + manual issuance
active-license lookup
GET /api/bootstrap
Paddle backend checkout
Payment PENDING → PAID
verified transaction.completed webhook
webhook idempotency
verified payment → license issuance
```

The current backend-structure cleanup pass is nearly complete.

## Before extension integration

Only make cleanup changes that solve a concrete issue. Useful remaining candidates:

```text
[ ] review generic DataIntegrityViolationException → 400 mapping
[ ] decide whether license issuance itself should enforce template validity window
[ ] add startup validation for required external configuration if useful
[ ] small naming/config cleanup only where it improves ownership clarity
```

Do not reopen the module architecture unless a real dependency problem appears.

## Next product milestone

Connect the browser extension to the real bootstrap flow:

```text
extension login / refresh
→ access token
→ GET /api/bootstrap
→ licensed=false → LOCKED / purchase path
→ licensed=true  → READY
```

First useful product E2E:

```text
user without active license
→ login
→ bootstrap licensed=false
→ create checkout
→ Paddle payment
→ verified webhook
→ license issued
→ bootstrap licensed=true
→ extension READY
```

## After bootstrap integration

```text
bridge/config signing and delivery
EA persona/session association as needed
release/version compatibility
device hardening only if justified
```

## Before production

Focused coverage is still required around:

```text
auth/security
refresh/session revocation
license-claim uniqueness
active-license/bootstrap boundaries
invalid Paddle signatures
webhook replay/concurrency
Payment ↔ Paddle transaction correlation
verified payment issuing exactly one license
browser success never activating entitlement by itself
```

There is intentionally no separate testing guide while tests are not the current development focus.

## Deferred

```text
subscriptions
refund lifecycle beyond minimal state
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
```

## Permanent architecture rule

The backend stays out of:

```text
EA search response
→ candidate decision
→ bid/buy call
```
