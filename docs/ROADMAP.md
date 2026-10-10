# FUT Shadow — Current Roadmap

## Done / functional enough

```text
Spring Boot + PostgreSQL + Liquibase
users/register/login
BCrypt
JWT access tokens
role claim + Spring Method Security
sessions
opaque refresh tokens
refresh rotation
logout/session revocation
/api/me
EA persona foundations
LicenseType / LicenseTemplate foundations
manual license issuance foundations
Payment schema/entity foundations
Paddle Sandbox product + one-time EUR price
manual Paddle Sandbox checkout/transaction test
```

---

## Current focus — HTTP client + backend checkout

Current exact checkpoint:

```text
PaddleClientConfiguration draft
→ Apache HttpClient 5 classic
→ connection pool/timeouts
→ Spring RestClient bean
```

Fix/review first:

```text
[ ] rename duplicate bean: paddleRestClient
[ ] remove unused paddleExecutor for classic sync client
[ ] prefer CloseableHttpClient
[ ] add RequestConfig for connection-request/response connectionConfiguration
[ ] choose sane TTL/idle values
[ ] wire PaddleProperties into RestClient base URL/default headers
```

Then:

```text
[ ] PaymentRepository if not already present
[ ] PaddleClient.createTransaction(...)
[ ] BillingService.createCheckout(...)
[ ] POST /api/billing/checkout
[ ] create Payment PENDING
[ ] send Payment.uid in Paddle custom_data
[ ] persist txn_...
[ ] return checkoutUrl
[ ] test backend-driven sandbox checkout end-to-end
```

---

## Next — payment confirmation

```text
[ ] POST /api/billing/paddle/webhook
[ ] permit webhook route from FUT Shadow JWT auth
[ ] verify Paddle-Signature against raw body
[ ] handle transaction.completed only
[ ] add external event idempotency
[ ] resolve Payment
[ ] mark Payment PAID
[ ] LicenseService.issueLicense(...)
```

Browser success redirect is not payment proof.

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
refund handling beyond minimal state
multiple payment providers
complex RBAC
Redis without demonstrated need
Kafka
microservices
Kubernetes
distributed locking
large test pass while implementation is moving quickly
```

---

## Architecture rule

The backend stays out of:

```text
EA search response
→ candidate decision
→ bid/buy call
```
