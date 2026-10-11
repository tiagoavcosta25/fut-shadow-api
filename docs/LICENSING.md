# FUT Shadow — Licensing

## Boundary

Licensing is provider-independent.

```text
Authentication != License
Payment != License
```

`LicenseService` owns entitlement issuance/lookup rules. Billing calls it only after trusted payment completion.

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

## Issuance

Core operation:

```java
License issueLicense(
    UUID userUid,
    String licenseTemplateCode
)
```

Current flow:

```text
ensure user exists
→ find LicenseTemplate by code
→ claim (user, template)
→ create License
→ persist
```

Claim creation and license creation participate in the same transaction.

Current issuance does not independently reject a template merely because the current clock is outside its validity window; the validity window is applied by active-license lookup.

## Active-license lookup

`LicenseRepository.findActiveLicense(userUid, now)` derives state from the template window and `revoked_at`.

The query uses:

```text
JOIN FETCH licenseTemplate
```

because callers such as bootstrap immediately need template code/window data.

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

The template `created_by` value comes from the authenticated admin JWT subject.

## Paid license flow

```text
checkout
→ Payment PENDING
→ Paddle transaction.completed
→ signature verified
→ payment completion idempotency
→ Payment PAID
→ LicenseService.issueLicense(...)
```

Provider-specific IDs remain in billing. `licenses` do not contain Paddle transaction IDs.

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
    "uid": "license-uuid",
    "code": "EA_FC_27_LICENSE",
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

## Current package shape

```text
licensing/
├── template/
├── claim/
└── license/
```

Keep Paddle/provider concerns out of this module.
