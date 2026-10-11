# FUT Shadow — Paddle Billing

## Current state

Provider:

```text
Paddle Billing
```

Environment:

```text
Paddle Sandbox
```

Commercial product:

```text
License EA FC 27
~EUR 25
one-time payment
quantity 1
```

The v1 backend-driven purchase flow is functional:

```text
POST /api/billing/checkout
→ local Payment PENDING
→ Paddle transaction
→ checkout URL
→ user pays
→ Paddle transaction.completed webhook
→ signature verification
→ idempotent processing
→ Payment PAID
→ LicenseService.issueLicense(...)
```

The browser success page is **not** payment proof.

## Package direction

Current billing responsibilities are split roughly as:

```text
billing/
├── BillingService.java
├── PaymentService.java
├── CheckoutController.java
├── BillingWebhookController.java
├── Payment.java
├── PaymentRepository.java
├── PaymentStatus.java
├── ProcessedWebhookEvent.java
├── ProcessedWebhookEventRepository.java
├── dto/
└── paddle/
    ├── PaddleClient.java
    ├── PaddleClientImpl.java
    ├── PaddleClientConfiguration.java
    ├── PaddleProperties.java
    ├── PaddleWebhookVerifier.java
    └── dto/
```

There is no generic multi-provider framework.

## Payment model

```text
payments
--------
uid UUID PK
user_uid UUID NOT NULL
provider VARCHAR(32) NOT NULL
external_transaction_id VARCHAR(128) UNIQUE NULL
license_template_uid UUID NOT NULL
status payment_status NOT NULL
created_at TIMESTAMPTZ NOT NULL
paid_at TIMESTAMPTZ NULL
```

```text
payment_status:
PENDING
PAID
FAILED
REFUNDED
```

`external_transaction_id` is nullable because the local row is created before Paddle returns a transaction ID:

```text
create local Payment PENDING
→ obtain Payment.uid
→ create Paddle transaction
→ Paddle returns txn_...
→ persist external_transaction_id
```

## Payment entity behavior

Constructor:

```text
requires userUid/provider/licenseTemplate
status = PENDING
createdAt = now
```

`assignExternalTransactionId(...)`:

```text
non-null
only once
```

`markAsPaid()`:

```text
already PAID → idempotent return
only PENDING may transition to PAID
sets paidAt + status
```

Avoid traversing lazy `LicenseTemplate` in `toString()`.

## Internal product mapping

The extension/client sends an internal product only:

```text
EA_FC_27_LICENSE
```

The backend resolves:

```text
BillingProduct
→ LicenseTemplate code
→ configured Paddle price ID
```

Never accept arbitrary Paddle `price_id` from the extension.

## Checkout use case

Boundary:

```java
createCheckout(UUID userUid, BillingProduct product)
```

`userUid` comes from authenticated `JWT.sub`.

Flow:

```text
resolve LicenseTemplate
→ resolve configured Paddle price ID
→ PaymentService.createPending(...)
→ local Payment committed
→ PaddleClient.createTransaction(paymentUid, priceId)
→ receive txn_... + checkout URL
→ PaymentService.assignExternalTransactionId(...)
→ return paymentUid + checkoutUrl
```

It does **not**:

```text
mark Payment PAID
issue License
trust browser success
process webhook
```

Successful result:

```text
Payment.status = PENDING
Payment.externalTransactionId = txn_...
Payment.paidAt = null
```

## Transaction boundary for checkout

Do not keep one DB transaction open while waiting on Paddle.

```text
TX 1
→ create Payment PENDING
→ commit

remote Paddle HTTP call

TX 2
→ attach txn_...
→ commit
```

This intentionally leaves a local Payment if the remote flow becomes uncertain.

Do not add blind retries to `POST /transactions`.

Failure case:

```text
Paddle creates transaction
→ response is lost
→ blind retry
→ possible duplicate Paddle transaction
```

Reconciliation/retry strategy can be designed later if required.

## PaddleClient

Responsibility:

```text
createTransaction(paymentUid, priceId)
→ POST /transactions
→ deserialize response
→ return transactionId + checkoutUrl
```

It must not know:

```text
PaymentRepository
LicenseService
LicenseTemplateService
user business rules
```

Conceptual request:

```http
POST /transactions
Authorization: Bearer <PADDLE_API_KEY>
Content-Type: application/json
```

Body:

```json
{
  "items": [
    {
      "price_id": "pri_...",
      "quantity": 1
    }
  ],
  "custom_data": {
    "fut_shadow_payment_uid": "internal-payment-uuid"
  }
}
```

Useful response fields:

```text
data.id
→ txn_...

data.checkout.url
→ checkout URL
```

## HTTP client structure

High level:

```text
PaddleClient
→ Spring RestClient
→ Apache HttpClient 5 classic
→ connection pool
```

Reusable transport setup is extracted under `client/`.

Configuration groups are bound from Spring configuration into records using `Duration` and pool-limit values, then converted into Apache types.

Relevant concerns:

```text
connect timeout
connection-request timeout
response timeout
connection TTL
idle timeout
idle eviction
max total connections
max connections per route
```

Current mental model:

```text
RestClient
→ application HTTP API

Apache classic HttpClient
→ blocking transport

PoolingHttpClientConnectionManager
→ network connection pool
→ NOT worker-thread pool
```

## Paddle properties

Current shape includes provider values such as:

```text
clients.paddle.base-url
clients.paddle.api-key
clients.paddle.webhook-secret
clients.paddle.ea-fc-27-price-id
clients.paddle.http-client-configuration...
```

Keep Apache-specific classes out of `PaddleProperties`; bind durations as `java.time.Duration`.

API key is backend-only.

Paddle client-side token is separate and only for Paddle.js/browser use.

## Webhook endpoint

```text
POST /api/billing/paddle/webhook
```

The endpoint is public relative to FUT Shadow JWT auth:

```java
.requestMatchers("/api/billing/paddle/webhook").permitAll()
```

That does **not** mean the event is trusted.

Trust boundary:

```text
raw request body
+
Paddle-Signature
+
PADDLE_WEBHOOK_SECRET
→ PaddleWebhookVerifier
```

Only after successful verification should the body be deserialized.

## PaddleWebhookVerifier

Responsibility:

```text
parse Paddle-Signature
→ obtain timestamp + signature
→ validate timestamp tolerance
→ HMAC-SHA256(timestamp + ":" + rawBody)
→ constant-time compare
→ valid / reject
```

The raw body must not be parsed and reserialized before verification.

## transaction.completed

Current event of interest:

```text
transaction.completed
```

Controller flow:

```text
receive raw body + Paddle-Signature
→ verify signature
→ parse JSON with Jackson
→ non-transaction.completed → 200 / ignore
→ transaction.completed → BillingService.handleTransactionCompleted(...)
```

## Idempotency

Paddle supplies an `event_id`.

That ID is the webhook idempotency key.

Normal redelivery:

```text
event already recorded
→ return without issuing another license
```

Final uniqueness guarantee:

```text
processed event id
→ DB primary key / unique constraint
```

This is important because two copies of the same event may race and both observe an initial `exists=false`.

Current processing should keep:

```text
event reservation / persistence
Payment.markAsPaid()
LicenseService.issueLicense(...)
```

inside the same DB transaction so either all of it commits or all of it rolls back.

Concurrency handling may later be simplified with a PostgreSQL `INSERT ... ON CONFLICT DO NOTHING` reservation if desired.

## Payment ↔ Paddle correlation

Checkout sends:

```text
custom_data.fut_shadow_payment_uid = Payment.uid
```

When the webhook arrives:

```text
custom_data paymentUid
→ resolve local Payment

Paddle event transaction.id
→ must equal Payment.externalTransactionId
```

Do not trust only one of those values.

## License issuance boundary

Verified paid flow:

```text
transaction.completed
→ valid Paddle signature
→ event idempotency
→ resolve and validate Payment
→ Payment.markAsPaid()
→ LicenseService.issueLicense(...)
```

Billing does not embed Paddle transaction IDs into the license domain.

## Local webhook testing

Use Cloudflare Quick Tunnel during sandbox development:

```powershell
cloudflared tunnel --url https://localhost:8443
```

Paddle destination:

```text
https://<temporary>.trycloudflare.com/api/billing/paddle/webhook
```

Current destination configuration:

```text
Webhook
Usage type: Both
Event: transaction.completed
```

Quick Tunnel URLs are temporary.

## Current status

Completed enough for v1:

```text
backend-driven checkout
Paddle transaction creation
checkout URL
webhook endpoint
signature verification
transaction.completed parsing
event-id idempotency
Payment PAID
verified payment → LicenseService.issueLicense(...)
local sandbox tunnel testing
```

Next work is backend cleanup/structure improvements, then extension/bootstrap integration.
