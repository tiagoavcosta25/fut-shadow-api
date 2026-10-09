# FUT Shadow — Current Roadmap

## Done / functional enough

```text
Spring Boot + PostgreSQL + Liquibase
users
register/login
BCrypt
JWT access tokens
JWT role claim
Spring Method Security
sessions
opaque refresh tokens
refresh rotation
logout/session revocation
/api/me
EA persona foundations
LicenseType / LicenseTemplate foundations
manual license issuance foundations
Payment schema/entity foundations
```

---

## Current focus — Paddle checkout

```text
1. PaymentRepository
2. PaddleProperties
3. PaddleClient
4. BillingService.createCheckout(...)
5. POST /api/billing/checkout
6. Payment PENDING
7. create Paddle transaction
8. Payment.uid in Paddle custom_data
9. persist txn_...
10. return checkout URL
11. validate sandbox checkout end-to-end
```

Current product:

```text
License EA FC 27
EUR 25.00
one-time
```

---

## Next — verified payment confirmation

```text
1. POST /api/billing/paddle/webhook
2. permit route from FUT Shadow JWT auth
3. verify Paddle-Signature using raw body
4. handle transaction.completed only
5. add external event idempotency
6. resolve Payment
7. mark Payment PAID
8. LicenseService.issueLicense(...)
```

The browser success page is not payment proof.

---

## After billing milestone

```text
active-license lookup / bootstrap completion
extension connected flow
bridge/config signing/delivery
EA persona/session association as needed
release/version compatibility
device hardening only if justified
```

---

## Deferred

```text
license issuer/audit redesign
subscriptions
subscription cancellation lifecycle
refund handling
multiple payment providers
complex RBAC
Redis without demonstrated need
Kafka
microservices
Kubernetes
distributed locking
```

---

## Testing stance

Feature velocity is currently prioritized.

Before production, return to critical coverage for:

```text
auth/security boundaries
refresh/revocation
LicenseService rules
SINGLE_USE DB guarantee
Paddle signature verification
webhook idempotency
payment → correct LicenseTemplate
browser success redirect never issuing a license
```

---

## Architecture rule

The backend must stay out of the critical EA:

```text
search response
→ candidate decision
→ bid/buy call
```

path.
