# FUT Shadow — Paddle Billing

## Current state

Current provider/environment:

```text
Paddle Billing
Paddle Sandbox
```

Current product:

```text
EA_FC_27_LICENSE
one-time payment
quantity 1
```

The backend-driven flow is functional end to end:

```text
checkout
→ Payment PENDING
→ Paddle transaction
→ checkout URL
→ transaction.completed webhook
→ verified signature
→ Payment PAID
→ LicensingFacade.issueLicense(...)
```

## Boundary

```text
billing
→ payment state + provider integration

licensing
→ entitlement rules + issuance

cross-module call
→ billing uses licensing.api.LicensingFacade + licensing API records
→ billing does not import licensing JPA entities/internal services
```

The browser/payment-page success state is **not** authoritative proof of payment.

Only a trusted Paddle webhook may complete the paid-license flow.

## Package shape

```text
billing/
├── checkout/
├── payment/
├── webhook/
└── paddle/
    ├── client/
    │   └── dto/
    ├── config/
    └── webhook/
        ├── dto/
        └── exception/
```

Outbound Paddle API details stay under `paddle/client`; inbound Paddle webhook protocol details stay under `paddle/webhook`.

Internal payment-completion logic lives under `billing/webhook` and consumes an internal `PaymentCompletionCommand` rather than Paddle DTOs.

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

Statuses:

```text
PENDING
PAID
FAILED
REFUNDED
```

Current implemented state transition:

```text
PENDING → PAID
```

`external_transaction_id` is nullable because the local payment is created before the remote Paddle transaction exists.

## Checkout flow

Endpoint:

```text
POST /api/billing/checkout
```

The authenticated user is taken from JWT `sub`. The client sends an internal `BillingProduct`, not a Paddle price ID.

Current orchestration:

```text
BillingProduct
→ LicensingFacade.findTemplate(...) → LicenseTemplateRef
→ resolve configured Paddle price ID
→ PaymentService.createPending(...)
→ local Payment.uid exists
→ PaddleClient.createTransaction(paymentUid, priceId)
→ custom_data.fut_shadow_payment_uid = Payment.uid
→ Paddle returns txn_... + checkout URL
→ PaymentService.assignExternalTransactionId(...)
→ return paymentUid + checkout URL
```

`CheckoutService` does not hold one database transaction open across the Paddle HTTP request. Local persistence is committed through the transactional `PaymentService` calls before/after the remote call.

Do not add blind automatic retries to `POST /transactions`: a lost response after Paddle creates a transaction can otherwise create duplicates.

## Paddle HTTP client

Configuration prefix:

```text
clients.paddle
```

Current local Sandbox config includes:

```text
base URL: https://sandbox-api.paddle.com
Paddle-Version: 1
connect timeout: 5s
connection-request timeout: 5s
response timeout: 10s
connection TTL: 5m
idle timeout: 30s
idle eviction: 30s
pool max total: 20
pool max per route: 20
```

Transport stack:

```text
PaddleClient
→ Spring RestClient
→ Apache HttpClient 5 classic
```

The API key is sent as backend-only bearer authentication.

## Webhook flow

Endpoint:

```text
POST /api/billing/paddle/webhook
```

It is `permitAll()` only with respect to FUT Shadow JWT authentication. Authenticity comes from Paddle signature verification.

Current flow:

```text
raw body + Paddle-Signature
→ PaddleWebhookVerifier
→ deserialize PaddleWebhookEvent
→ ignore event types other than transaction.completed
→ PaddleWebhookAdapter
→ PaymentCompletionCommand
→ PaymentCompletionService.complete(...)
```

The verifier signs/verifies the **raw request body** and currently enforces a five-second timestamp tolerance.

## Payment completion and idempotency

`PaymentCompletionService.complete(...)` runs in one database transaction:

```text
reserve external event_id
→ load Payment by custom_data payment UID
→ verify Paddle transaction ID == Payment.externalTransactionId
→ Payment.markAsPaid()
→ LicensingFacade.issueLicense(...)
→ LicenseService participates through Spring REQUIRED propagation
→ commit
```

Webhook reservation uses PostgreSQL:

```sql
INSERT INTO processed_webhook_events (...)
ON CONFLICT (event_id) DO NOTHING
```

Therefore:

```text
inserted = 1 → this transaction owns the event
inserted = 0 → event was already reserved/processed; return
```

The reservation, payment update and license issuance share the same transaction. If completion fails, the reservation rolls back as well, allowing a later retry.

`processed_webhook_events.event_id` is the final database uniqueness guarantee.

## Local webhook testing

Paddle cannot call localhost directly. Use a Cloudflare Quick Tunnel:

```powershell
cloudflared tunnel --url https://localhost:8443
```

Configure the generated Paddle Sandbox destination as:

```text
https://<temporary-host>.trycloudflare.com/api/billing/paddle/webhook
```

Current notification subscription:

```text
transaction.completed
```

## Deferred

```text
subscriptions
refund lifecycle beyond existing state enum
multi-provider abstraction
blind POST retries
async HTTP rewrite
provider reconciliation jobs
```
