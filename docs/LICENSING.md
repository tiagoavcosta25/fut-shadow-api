# FUT Shadow — Licensing

## Boundary

Licensing is provider-independent.

```text
Authentication != License
Payment != License
```

Licensing owns entitlement issuance and lookup rules. Billing can request issuance only after trusted payment completion.

Other Maven modules enter licensing through:

```text
com.futshadow.api.licensing.api.LicensingFacade
```

Licensing's own controllers call the relevant licensing service directly; the facade is an inter-module boundary, not an extra controller layer.

## Internal shape

```text
licensing/
├── api/
│   ├── LicensingFacade
│   ├── ActiveLicense
│   ├── IssuedLicense
│   └── LicenseTemplateRef
├── license/
├── template/
└── claim/
```

Target data flow:

```text
LicenseController
→ LicenseService
→ repositories/entities
→ IssuedLicense / ActiveLicense
```

and across modules:

```text
Billing / Bootstrap
→ LicensingFacade
→ LicenseService / LicenseTemplateService
→ repositories/entities
→ licensing.api contracts
```

JPA entities stay inside the licensing implementation. Application-facing service methods return DTO/results. Repositories return entities.

A licensing service may use another licensing repository directly when it needs that entity for a use case. For example, `LicenseService` may load a `LicenseTemplate` through `LicenseTemplateRepository`; do not add a `Resolver` layer solely to wrap that lookup.

If a repeated business rule later becomes genuinely complex, extract a policy/domain component then rather than pre-building one now.

## Current model

### `license_templates`

```text
uid UUID PK
code VARCHAR(55) UNIQUE NOT NULL
created_by UUID NOT NULL
valid_from TIMESTAMPTZ NOT NULL
expires_at TIMESTAMPTZ NOT NULL
created_at TIMESTAMPTZ NOT NULL
```

Invariant:

```text
expires_at > valid_from
```

### `user_license_claims`

```text
PK (user_uid, license_template_uid)
claimed_at TIMESTAMPTZ NOT NULL
```

Current semantics are simple: a user may claim a given template once.

The service performs an `existsById(...)` check for a friendly domain error, while the composite database primary key remains the final uniqueness guarantee.

There is currently no separate license-type/claim-policy layer.

### `licenses`

```text
uid UUID PK
user_uid UUID NOT NULL
license_template_uid UUID NOT NULL
created_at TIMESTAMPTZ NOT NULL
revoked_at TIMESTAMPTZ NULL
```

A license is active when:

```text
revoked_at IS NULL
AND now >= template.valid_from
AND now < template.expires_at
```

Do not persist redundant `ACTIVE` / `EXPIRED` state.

## Service contracts

The target service boundary is:

```text
Repository → JPA entity
Service    → result/DTO
Controller → service result (or HTTP DTO if representation differs)
Facade     → service result for other Maven modules
```

Expected licensing results include:

```text
IssuedLicense
ActiveLicense
LicenseTemplateRef
LicenseTemplateDetails
```

If a service result exactly matches the required HTTP JSON, the controller may return it directly. Do not duplicate it as an identical `*Response` record.

For the current ADMIN template-creation endpoint, `LicenseTemplateService.createLicenseTemplate(...)` returns `LicenseTemplateDetails`, and `LicenseTemplateController` returns that record directly. There is no separate `CreateLicenseTemplateResponse` while the HTTP shape is intentionally identical.

## Issuance

Target public operations:

```java
IssuedLicense issueLicense(
    UUID userUid,
    String licenseTemplateCode
)
```

and:

```java
IssuedLicense issueLicense(
    UUID userUid,
    UUID licenseTemplateUid
)
```

Internal flow:

```text
load LicenseTemplate entity
→ ensure user exists
→ claim (user, template)
→ create License entity
→ persist
→ map to IssuedLicense
→ return DTO/result
```

Claim creation and license creation participate in the same transaction.

Current issuance does not independently reject a template merely because the current clock is outside its validity window; the validity window is applied by active-license lookup. Do not change this as part of the architecture cleanup unless product behavior explicitly requires it.

## Active-license lookup

`LicenseRepository.findActiveLicense(userUid, now)` derives state from the template window and `revoked_at`.

The query uses:

```text
JOIN FETCH licenseTemplate
```

so the service can build `ActiveLicense` while still inside its read transaction. Callers receive the result record, not the `License` JPA entity.

## Facade

`LicensingFacade` is intentionally thin and exists for Maven/module isolation.

Examples:

```text
CheckoutService
→ LicensingFacade.findTemplate(...)

PaymentCompletionService
→ LicensingFacade.issueLicense(...)

BootstrapService
→ LicensingFacade.findActiveLicense(...)
```

Billing/bootstrap should not import:

```text
licensing.license.*
licensing.template.*
licensing.claim.*
```

They may import contracts/facade from:

```text
licensing.api.*
```

## ADMIN endpoints

Create a license template:

```text
POST /api/admin/license-template
ADMIN only
```

Manually issue a license:

```text
POST /api/admin/license
ADMIN only
```

Controllers remain in licensing and call licensing services directly.

The template `created_by` value comes from the authenticated admin JWT subject.

## Paid license flow

```text
checkout
→ Payment PENDING
→ Paddle transaction.completed
→ signature verified
→ payment completion idempotency
→ Payment PAID
→ LicensingFacade.issueLicense(...)
→ LicenseService
```

Provider-specific IDs remain in billing. `licenses` do not contain Paddle transaction IDs.

The payment-completion transaction is allowed to encompass licensing issuance through Spring's default transaction propagation.

## Bootstrap

Authenticated endpoint:

```text
GET /api/bootstrap
```

Current response shape:

```json
{
  "licensed": true,
  "license": {
    "uid": "license-uid",
    "templateCode": "EA_FC_27_LICENSE",
    "validFrom": "...",
    "expiresAt": "..."
  }
}
```

Without an active license:

```json
{
  "licensed": false,
  "license": null
}
```

No active entitlement is a normal authenticated application state, so bootstrap returns `200` rather than using `403` for that case.

## Transaction convention

Use:

```java
org.springframework.transaction.annotation.Transactional
```

Write use cases use `@Transactional`; read use cases use `@Transactional(readOnly = true)`.

Mapping from `License` / `LicenseTemplate` entities to API/application results happens before the transaction returns.

Keep Paddle/provider concerns out of this module.
