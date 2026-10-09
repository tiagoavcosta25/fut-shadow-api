# TODO — Current Billing Work

## Structure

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

## `createCheckout(...)`

Owns the whole checkout setup:

```text
JWT.sub userUid
→ resolve internal product
→ resolve LicenseTemplate
→ resolve Paddle pri_...
→ create + save Payment(PENDING)
→ PaddleClient.createTransaction(...)
→ Payment.uid in custom_data
→ receive txn_... + checkout URL
→ assign txn_...
→ persist update
→ return paymentUid + checkoutUrl
```

It does **not** mark `PAID`, issue a License, or trust a browser success page.

## Now

```text
[ ] PaymentRepository
[ ] PaddleProperties
[ ] PaddleClient
[ ] BillingService.createCheckout(...)
[ ] POST /api/billing/checkout
[ ] save Paddle txn_...
[ ] return checkoutUrl
[ ] sandbox checkout works end-to-end
```

## Then

```text
[ ] POST /api/billing/paddle/webhook
[ ] verify Paddle-Signature against raw body
[ ] handle transaction.completed
[ ] webhook event idempotency
[ ] Payment.markAsPaid()
[ ] LicenseService.issueLicense(...)
```

## Do not do yet

```text
generic PaymentProvider interfaces
subscriptions
trials
yearly plans
country price overrides
license issuer/audit redesign
large test pass
```
