# FUT Shadow — Paddle Billing

## Current decision

Billing is the current implementation focus.

Provider for v1:

```text
Paddle Billing
```

Use **Paddle Sandbox** during development.

Current commercial shape:

```text
Product: License EA FC 27
Price: EUR 25.00
Billing: one-time payment
```

Do not add subscriptions, annual plans, trials, country overrides, or multi-provider abstractions yet.

Core boundary:

```text
Paddle
→ external payment provider

billing/
→ payment state + Paddle integration + product mapping

license/
→ FUT Shadow license issuance rules
```

`Payment != License`.

---

## Package structure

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

Do not keep:

```text
PaymentProviderClient
PaymentProviderWebhookVerifier
```

for v1. Introduce generic interfaces only if a second provider creates a real need.

---

## Responsibilities

### `BillingService`

Application/use-case orchestrator.

It coordinates:

```text
authenticated user
internal product mapping
LicenseTemplate
Payment persistence
PaddleClient
later: verified payment → LicenseService
```

It should not contain low-level HTTP code for Paddle.

### `CheckoutController`

HTTP entry point:

```text
POST /api/billing/checkout
Authorization: Bearer <USER JWT>
```

Responsibilities:

```text
JWT.sub → userUid
request.product → supported internal product
BillingService.createCheckout(...)
return paymentUid + checkoutUrl
```

Never accept a caller-controlled `userUid` for a normal self-purchase.

### `PaddleClient`

Only talks to Paddle HTTP APIs.

It may:

```text
create Paddle transaction
send Paddle price ID
send Payment.uid in custom_data
read txn_...
read checkout URL
```

It must not:

```text
persist Payment
mark Payment PAID
issue License
know LicenseService rules
```

### `PaddleProperties`

Configuration holder.

Suggested config:

```yaml
billing:
  paddle:
    base-url: https://sandbox-api.paddle.com
    api-key: ${PADDLE_API_KEY}
    webhook-secret: ${PADDLE_WEBHOOK_SECRET}
    ea-fc-27-price-id: ${PADDLE_EA_FC_27_PRICE_ID}
```

Do not expose the Paddle API key to the extension/browser.

### `PaddleWebhookVerifier`

Verifies:

```text
Paddle-Signature
+
raw webhook request body
```

Verification must happen before trusting webhook data.

### `BillingWebhookController`

Receives:

```text
POST /api/billing/paddle/webhook
```

No FUT Shadow USER/ADMIN JWT is expected.

Spring Security may permit the route:

```java
.requestMatchers("/api/billing/paddle/webhook").permitAll()
```

Security comes from successful Paddle signature verification.

---

## Payment model

Current table shape:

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

`external_transaction_id` is nullable because the local payment is created before Paddle returns `txn_...`.

Normal creation:

```text
create Payment PENDING
→ save
→ obtain Payment.uid
→ call Paddle
→ receive txn_...
→ assign external_transaction_id
```

For Paddle:

```text
external_transaction_id = txn_...
provider = PADDLE
```

---

## `BillingService.createCheckout(...)`

`createCheckout(...)` owns the **complete checkout setup**.

It is not merely:

```text
insert Payment PENDING
```

Full flow:

```text
1. receive authenticated userUid

2. receive supported internal product
   example: EA_FC_27_LICENSE

3. map internal product
   → Paddle price ID (pri_...)
   → LicenseTemplate

4. create local Payment
   status = PENDING
   externalTransactionId = null

5. persist Payment
   → Payment.uid now exists

6. call PaddleClient.createTransaction(...)
   item.price_id = configured pri_...
   quantity = 1

7. send correlation data:
   custom_data.fut_shadow_payment_uid = Payment.uid

8. Paddle returns:
   txn_...
   checkout URL

9. call:
   payment.assignExternalTransactionId(txn_...)

10. persist/dirty-check Payment update

11. return:
   paymentUid
   checkoutUrl
```

Conceptual method:

```java
CreateCheckoutResponse createCheckout(
        UUID userUid,
        CreateCheckoutRequest request
)
```

Possible request:

```json
{
  "product": "EA_FC_27_LICENSE"
}
```

Possible response:

```json
{
  "paymentUid": "internal-uuid",
  "checkoutUrl": "https://..."
}
```

### What `createCheckout(...)` must NOT do

```text
do not mark Payment PAID
do not issue License
do not trust the browser success page
do not process Paddle webhook events
```

After it succeeds, the expected local state is still:

```text
status = PENDING
externalTransactionId = txn_...
paidAt = null
```

The user may not have paid yet.

---

## Paddle transaction creation

Sandbox API base:

```text
https://sandbox-api.paddle.com
```

Create transaction:

```text
POST /transactions
```

Conceptual request:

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

Use the FUT Shadow `Payment.uid` as the main correlation value.

The Paddle product/price should be created in the Dashboard first:

```text
Product:
License EA FC 27

Price:
EUR 25.00
one-time
```

The backend maps an internal product code to the configured Paddle `pri_...`; the client should not be allowed to submit an arbitrary Paddle price ID.

---

## Checkout page / default payment link

Paddle transaction checkout URLs depend on checkout configuration/default payment link.

Current direction:

```text
extension
→ POST /api/billing/checkout
→ backend returns checkoutUrl
→ browser opens FUT Shadow payment page / Paddle checkout
```

Use sandbox/test configuration first. Do not build production domain approval work before the sandbox flow succeeds.

---

## Payment confirmation

Payment success is **webhook-driven**.

The browser reaching a success page is only UX.

Authoritative flow:

```text
Paddle transaction.completed
→ POST /api/billing/paddle/webhook
→ verify Paddle-Signature using raw body
→ idempotency check
→ resolve Payment
→ Payment.markAsPaid()
→ LicenseService.issueLicense(...)
```

First supported event:

```text
transaction.completed
```

Do not implement the full Paddle event catalog yet.

---

## Webhook idempotency

Paddle may redeliver events.

Later add a small table such as:

```text
billing_webhook_events
----------------------
external_event_id VARCHAR(...) PK
provider VARCHAR(...) NOT NULL
event_type VARCHAR(...) NOT NULL
received_at TIMESTAMPTZ NOT NULL
processed_at TIMESTAMPTZ NULL
```

Goal:

```text
same evt_...
→ processed once
→ no duplicate License
```

`payments.external_transaction_id` remains unique as an additional invariant.

---

## Transaction boundary note

A simple first implementation may orchestrate:

```text
DB save
→ Paddle HTTP call
→ DB update
```

inside one service flow.

Later, avoid holding a database transaction open unnecessarily while waiting for remote HTTP if it becomes relevant.

Do not overengineer this before the sandbox flow works.

---

## Immediate implementation order

```text
1. Payment + PaymentStatus
2. PaymentRepository
3. PaddleProperties
4. PaddleClient
5. BillingService.createCheckout(...)
6. POST /api/billing/checkout
7. create Paddle transaction with Payment.uid in custom_data
8. persist txn_...
9. return checkoutUrl
10. validate sandbox checkout end-to-end

THEN

11. POST /api/billing/paddle/webhook
12. Paddle-Signature verification using raw body
13. handle transaction.completed only
14. webhook idempotency
15. mark Payment PAID
16. call LicenseService
```

---

## Official Paddle references

```text
https://developer.paddle.com/
https://developer.paddle.com/sdks/sandbox/
https://developer.paddle.com/api-reference/about/
https://developer.paddle.com/api-reference/transactions/create-transaction/
https://developer.paddle.com/build/transactions/custom-data/
https://developer.paddle.com/build/transactions/default-payment-link/
https://developer.paddle.com/webhooks/
https://developer.paddle.com/webhooks/about/signature-verification/
https://developer.paddle.com/webhooks/transactions/transaction-completed/
```
