# FUT Shadow — Manual License Grants + Billing Integration

## Goal

Keep licensing and billing as separate domains:

```text
license/
→ decides whether/how a license can be issued, validated or revoked

billing/
→ determines whether a valid payment occurred and what it purchased
```

`LicenseService` must be reusable by:

```text
manual ADMIN grants
payment webhooks
possible self-claim flows
system/promotional grants
```

A payment provider must not become the licensing model.

---

## Manual ADMIN grant

Suggested endpoint:

```text
POST /api/admin/licenses
Authorization: Bearer <ADMIN JWT>
```

Controller:

```java
@ApiController
@RequestMapping("/admin/licenses")
public class AdminLicenseController {

    private final LicenseService licenseService;

    public AdminLicenseController(final LicenseService licenseService) {
        this.licenseService = licenseService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<IssueLicenseResponse> issueLicense(
            @AuthenticationPrincipal final Jwt jwt,
            @Valid @RequestBody final IssueLicenseRequest request
    ) {
        final UUID adminUid = UUID.fromString(jwt.getSubject());

        final IssueLicenseResponse response =
                licenseService.issueManualLicense(
                        request.userUid(),
                        request.templateCode(),
                        adminUid
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
```

For a manual grant, the target `userUid` may come from the body because the authenticated admin is intentionally selecting the recipient.

The actor/admin UID must come from `JWT.sub`, never from the body.

---

## License issuance core

The domain operation should remain independent from HTTP and payment-provider code.

A simple initial shape can be:

```java
License issueLicense(
        UUID userUid,
        String templateCode,
        LicenseIssueSource source,
        UUID issuedByUserUid
)
```

Possible future refinement:

```java
License issueLicense(
        UUID userUid,
        String templateCode,
        LicenseIssueContext context
)
```

Do not add `LicenseIssueContext` until the parameters actually become awkward.

Core issuance flow:

```text
find template by code
→ template exists?
→ valid_from <= now < expires_at?
→ obtain LicenseType
→ SINGLE_USE?
    → claim already exists?
        → yes: reject
        → no: create UserLicenseClaim
→ create License
→ persist
```

For `REUSABLE`, do not create a permanent `user_license_claims` row.

Keep the whole issuance operation transactional so claim + license creation either both commit or both roll back.

---

## License issuance audit

It is useful to distinguish **how** a license was issued from **who** initiated it.

Recommended future/current-next schema addition:

```dbml
enum license_issue_source {
  MANUAL_ADMIN
  PAYMENT
  SELF_CLAIM
  SYSTEM
}

Table licenses {
  uid UUID [primary key]
  user_uid UUID [not null]
  license_template_uid UUID [not null]

  issue_source license_issue_source [not null]
  issued_by_user_uid UUID

  created_at timestamptz [not null]
  revoked_at timestamptz
}

Ref license_issuer_user:
  licenses.issued_by_user_uid >? users.uid [delete: restrict]
```

Semantics:

```text
MANUAL_ADMIN
→ issue_source = MANUAL_ADMIN
→ issued_by_user_uid = admin UID

SELF_CLAIM
→ issue_source = SELF_CLAIM
→ issued_by_user_uid = user UID

PAYMENT
→ issue_source = PAYMENT
→ issued_by_user_uid = NULL
→ Payment record provides the billing audit trail

SYSTEM
→ issue_source = SYSTEM
→ issued_by_user_uid = NULL
```

This is deliberately generic. Do not add provider-specific fields such as `stripe_payment_id` to `licenses`.

Provider/payment references belong in `billing/`.

---

## Billing module direction

Suggested later structure:

```text
billing/
├── BillingService.java
├── CheckoutController.java
├── BillingWebhookController.java
├── Payment.java
├── PaymentRepository.java
├── PaymentStatus.java
└── provider/
    ├── PaymentProviderClient.java
    └── PaymentProviderWebhookVerifier.java
```

Do not create every abstraction before a provider is selected.

---

## Checkout flow

A normal user initiates checkout using their own JWT:

```text
POST /api/billing/checkout
Authorization: Bearer <USER JWT>
```

Flow:

```text
JWT.sub
→ authenticated userUid

selected product
→ backend resolves internal offer/template
→ create Payment PENDING
→ create checkout at provider
→ persist provider/external payment reference
→ return checkout URL
→ frontend redirects user
```

Never trust a client-provided `userUid` when the authenticated user is buying for themselves. Use `JWT.sub`.

---

## Payment confirmation flow

```text
User
→ checkout provider
→ payment
→ provider webhook
→ FUT Shadow verifies webhook signature
→ BillingService resolves payment/user/product
→ idempotency check
→ LicenseService issues license
```

The browser redirect `/success` is only UX. It is not authoritative proof of payment.

---

## Webhook authentication

The payment provider must **not** receive a FUT Shadow ADMIN JWT.

The webhook endpoint can be public from Spring Security's user-auth perspective:

```java
.requestMatchers("/api/billing/webhook").permitAll()
```

But the controller/service must verify the provider's own cryptographic signature.

Conceptual controller:

```java
@PostMapping("/webhook")
public ResponseEntity<Void> webhook(
        @RequestBody final String payload,
        @RequestHeader("Provider-Signature") final String signature
) {
    billingService.handleWebhook(payload, signature);
    return ResponseEntity.ok().build();
}
```

The real header/verifier depend on the selected provider.

---

## Webhook idempotency

Providers may deliver the same event multiple times.

Without protection:

```text
payment ABC webhook
→ License #1

same payment ABC webhook again
→ accidental License #2
```

Store a provider identifier with a DB uniqueness guarantee:

```text
external_event_id UNIQUE
```

and/or:

```text
external_transaction_id UNIQUE
```

Processing:

```text
event already processed?
→ yes: return success without issuing again
→ no: process transactionally and persist processed state
```

---

## Possible `payments` table

Provider selection may change the exact fields, but a minimal model can look like:

```text
payments
--------
uid UUID PK
user_uid UUID NOT NULL
provider VARCHAR(...) NOT NULL
external_transaction_id VARCHAR(...) UNIQUE NULL
license_template_uid UUID NOT NULL
status payment_status NOT NULL
created_at TIMESTAMPTZ NOT NULL
paid_at TIMESTAMPTZ NULL
```

`external_transaction_id` is nullable while the payment is first created locally as `PENDING`.

```text
create local Payment PENDING
→ obtain internal Payment.uid
→ create provider transaction
→ provider returns external transaction ID
→ persist external_transaction_id
```

For Paddle, this external ID is the transaction ID (`txn_...`).

Possible statuses:

```text
PENDING
PAID
FAILED
REFUNDED
```

Prefer an internal `license_template_uid`/mapping over trusting an arbitrary `templateCode` supplied by an external payload.

---

## Product mapping

External payment identifiers map to internal FUT Shadow products/templates:

```text
provider price/product id
→ internal mapping
→ LicenseTemplate
```

Example:

```text
price_abc123
→ PREMIUM_2026
```

The provider confirms payment for its own product/price. FUT Shadow decides what license that means.

---

## Boundary rules

```text
JWT.sub
→ authenticated user identity

JWT.role + Spring Security
→ admin authorization

payment provider signature
→ payment event authenticity

BillingService
→ payment state + product mapping

LicenseService
→ license domain rules
```

Never trust client payloads such as:

```json
{"paid": true}
```

or:

```json
{"role": "ADMIN"}
```

or:

```json
{"issuedBy": "some-admin-uuid"}
```

---

## Recommended implementation order

```text
1. Finish LicenseService.issueLicense(...)
2. Finish manual ADMIN grant endpoint
3. Add/decide license issue audit fields while schema is still easy to reset
4. Implement active-license lookup
5. Integrate licensing into /api/bootstrap
6. Choose payment provider
7. Add billing/payment schema
8. Implement checkout
9. Implement verified webhook
10. Add idempotent processing
11. Webhook → LicenseService.issueLicense(..., PAYMENT, null)
```

Billing does not need to block the current licensing milestone.
