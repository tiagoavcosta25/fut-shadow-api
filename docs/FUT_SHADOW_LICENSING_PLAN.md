# FUT Shadow — Licensing Plan

## Current objective

Implement a provider-independent licensing domain that can support:

```text
manual ADMIN grants now
billing-triggered grants later
optional self-claim/promotional flows
bootstrap licence validation
```

The frontend must never be authoritative about whether a paid license should be activated.

---

## Current model

### `license_types`

Broad license category:

```text
BETA
PREMIUM
```

Current fields:

```text
uid
code
claim_policy
created_by
created_at
```

`claim_policy`:

```text
SINGLE_USE
REUSABLE
```

`created_by` references the authenticated admin who created the type.

---

### `license_templates`

Concrete dated issuance/validity template:

```text
BETA_WAVE_1
PREMIUM_LAUNCH_2026
```

Fields:

```text
uid
code
license_type_uid
created_by
valid_from
expires_at
created_at
```

Invariant:

```text
expires_at > valid_from
```

`created_by` references the authenticated admin who created the template.

---

### `licenses`

Concrete license assigned to a user:

```text
uid
user_uid
license_template_uid
created_at
revoked_at
```

A license is active when:

```text
revoked_at == null
AND now >= template.valid_from
AND now < template.expires_at
```

Do not persist `ACTIVE` or `EXPIRED` in v1; these states are derivable.

### Recommended next audit fields

While the schema is still easy to reset, consider adding:

```text
issue_source
issued_by_user_uid nullable
```

with:

```text
MANUAL_ADMIN
PAYMENT
SELF_CLAIM
SYSTEM
```

Reason:

```text
issue_source
→ how was the license issued?

issued_by_user_uid
→ which human user initiated it, if applicable?
```

Do not store payment-provider-specific IDs in `licenses`.

---

### `user_license_claims`

Used only to enforce `SINGLE_USE`.

Primary key:

```text
(user_uid, license_type_uid)
```

Example:

```text
BETA = SINGLE_USE

BETA_WAVE_1 claimed
→ insert (user, BETA)

BETA_WAVE_2 later
→ same composite PK would already exist
→ reject
```

For `REUSABLE`, do not create a claim row.

The composite PK is also the final DB-level concurrency guarantee if two requests attempt to consume the same single-use type simultaneously.

---

## Admin authorization

Creating license types/templates and manual license grants are ADMIN operations.

Current authorization model:

```text
JWT contains role
→ JwtAuthenticationConverter
→ ROLE_ADMIN
→ @PreAuthorize("hasRole('ADMIN')")
```

For creation audit:

```text
created_by = JWT.sub
```

Never accept `createdBy` from the request body.

Typical endpoints:

```text
POST /api/admin/license-types
POST /api/admin/license-templates
POST /api/admin/licenses
```

---

## Suggested package/domain direction

Current project may split the license subdomains into packages such as:

```text
license/
license_type/
license_template/
```

Keep domain responsibilities clear rather than forcing everything into one package.

Typical classes:

```text
license/
  License
  LicenseRepository
  LicenseService
  AdminLicenseController
  UserLicenseClaim
  UserLicenseClaimId
  UserLicenseClaimRepository

license_type/
  LicenseType
  LicenseTypeRepository
  LicenseTypeService
  dto/

license_template/
  LicenseTemplate
  LicenseTemplateRepository
  LicenseTemplateService
  dto/
```

This separation is fine as long as dependencies stay one-way and understandable.

---

## `LicenseTypeService`

Typical responsibilities:

```text
create license type
find by code
possibly admin-oriented type management later
```

Creation should receive `createdBy` from the authenticated JWT identity.

---

## `LicenseTemplateService`

Typical responsibilities:

```text
find LicenseType by code through LicenseTypeService
create LicenseTemplate
validate constructor/domain date invariant
persist and return response
```

Using `LicenseTypeService` from `LicenseTemplateService` is appropriate when the service owns the lookup/error semantics.

---

## `LicenseService`

Owns actual license issuance/validation.

Core conceptual operation:

```java
License issueLicense(
        UUID userUid,
        String templateCode,
        LicenseIssueSource source,
        UUID issuedByUserUid
)
```

Core transaction:

```text
find target user
→ find template
→ ensure template is currently valid
→ get LicenseType
→ if SINGLE_USE:
     build UserLicenseClaimId(user, type)
     already claimed?
       → yes: reject
       → no: create claim
→ create License
→ persist
```

The claim creation and license creation should occur in the same transaction.

---

## Manual grant

```text
ADMIN JWT
→ POST /api/admin/licenses
→ target userUid + templateCode
→ admin UID from JWT.sub
→ LicenseService
```

Example semantics:

```text
issue_source = MANUAL_ADMIN
issued_by_user_uid = adminUid
```

Use manual grants for:

```text
support
beta access
compensation
development/admin tooling
```

---

## Paid license flow

Paid licenses are not created because the frontend says payment succeeded.

Flow:

```text
user initiates checkout
→ provider handles payment
→ provider sends signed webhook
→ backend verifies signature
→ BillingService verifies payment/product/user
→ idempotency check
→ LicenseService issues PAYMENT license
```

Conceptual audit:

```text
issue_source = PAYMENT
issued_by_user_uid = NULL
```

The payment record holds the provider-specific audit trail.

---

## Idempotency

Payment webhooks may repeat.

Use an external event/payment identifier with a unique constraint.

```text
already processed?
→ yes: no second license
→ no: process and mark as processed
```

Do not rely only on application-side "exists" checks for concurrency-sensitive uniqueness; keep DB uniqueness constraints.

---

## License lookup

The next useful read operation is active license lookup for a user.

Conceptually:

```text
licenses for user
→ join template
→ revoked_at is null
→ valid_from <= now
→ expires_at > now
```

Later `/api/bootstrap` uses this result to decide whether protected functionality may start.

---

## Billing boundary

```text
BillingService:
"was a valid payment made and what internal product did it purchase?"

LicenseService:
"can this license be issued and what is its effective state?"
```

Never let Stripe/Paddle/etc. define core license entities.

---

## Immediate implementation order

```text
1. Finish LicenseType + LicenseTemplate admin creation
2. Finish LicenseService issuance logic
3. Add manual ADMIN grant endpoint
4. Add issue-source audit fields if desired now
5. Add active-license lookup
6. Connect active license to /api/bootstrap
7. Only then start real billing integration
```
