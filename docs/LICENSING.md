# FUT Shadow — Licensing

## Boundary

Licensing remains provider-independent.

```text
Authentication != License
Payment != License
```

`LicenseService` owns license issuance and active-license rules.

Billing may trigger license issuance only after a trusted payment event is confirmed.

## Current model

### `license_types`

```text
uid UUID PK
code VARCHAR(55) UNIQUE NOT NULL
claim_policy claim_policy NOT NULL
created_by UUID NOT NULL
created_at TIMESTAMPTZ NOT NULL
```

```text
claim_policy:
SINGLE_USE
REUSABLE
```

### `license_templates`

```text
uid UUID PK
code VARCHAR(55) UNIQUE NOT NULL
license_type_uid UUID NOT NULL
created_by UUID NOT NULL
valid_from TIMESTAMPTZ NOT NULL
expires_at TIMESTAMPTZ NOT NULL
created_at TIMESTAMPTZ NOT NULL
```

Invariant:

```text
expires_at > valid_from
```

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
revoked_at == null
AND now >= template.valid_from
AND now < template.expires_at
```

Do not persist redundant `ACTIVE` / `EXPIRED` state.

### `user_license_claims`

```text
PK (user_uid, license_type_uid)
claimed_at TIMESTAMPTZ NOT NULL
```

Only used for `SINGLE_USE`.

For `REUSABLE`, do not create a permanent claim row.

## LicenseService

Core provider-independent operation:

```java
License issueLicense(
    UUID userUid,
    String templateCode
)
```

Core transaction:

```text
find target user
→ find LicenseTemplate
→ validate current template window
→ obtain LicenseType
→ if SINGLE_USE:
     check claim
     create UserLicenseClaim
→ create License
→ persist
```

Claim creation + License creation must commit atomically.

The DB composite PK on `user_license_claims` is the final uniqueness guarantee for `SINGLE_USE`.

## Active-license lookup

Current bootstrap path uses:

```text
LicenseService.findActiveLicense(userUid)
```

The lookup must apply the active-license rule:

```text
revoked_at IS NULL
AND now >= license_template.valid_from
AND now < license_template.expires_at
```

The bootstrap needs fields from `LicenseTemplate`, so the lookup should ensure the template is available while mapping the response.

A query-specific `JOIN FETCH` is a good fit when the relationship is otherwise `LAZY`:

```text
License relationship default
→ LAZY

active-license bootstrap query
→ fetch License + LicenseTemplate together
```

Do not switch the association globally to `EAGER` just to serve bootstrap.

## Bootstrap

Current endpoint:

```text
GET /api/bootstrap
Authorization: Bearer <access JWT>
```

The controller derives:

```text
JWT.sub
→ userUid
```

and delegates to `BootstrapService`.

Current response direction:

```json
{
  "licensed": true,
  "license": {
    "uid": "...",
    "templateCode": "EA_FC_27_LICENSE",
    "validFrom": "...",
    "expiresAt": "..."
  }
}
```

No active license:

```json
{
  "licensed": false,
  "license": null
}
```

No-license is not an authentication failure.

```text
invalid/missing JWT
→ 401

valid JWT + no active entitlement
→ 200 + licensed=false

valid JWT + active entitlement
→ 200 + licensed=true
```

The bootstrap will later become the extension startup gate.

## Manual ADMIN grant

Endpoint direction:

```text
POST /api/admin/licenses
Authorization: Bearer <ADMIN JWT>
```

The ADMIN selects:

```text
target userUid
licenseTemplateCode
```

Authorization:

```java
@PreAuthorize("hasRole('ADMIN')")
```

Issuer/audit redesign remains deferred.

## Paid license flow

A paid license is **not** created because the browser says payment succeeded.

Correct flow:

```text
user starts checkout
→ billing creates Payment PENDING
→ Paddle handles payment
→ Paddle transaction.completed webhook
→ signature verified
→ billing event idempotency
→ Payment marked PAID
→ LicenseService.issueLicense(...)
```

Provider-specific IDs stay in `billing/`.

`licenses` must not contain Paddle transaction IDs.

## Package direction

```text
license/
├── License.java
├── LicenseRepository.java
├── LicenseService.java
└── AdminLicenseController.java

license_type/
├── LicenseType.java
├── LicenseTypeRepository.java
├── LicenseTypeService.java
└── dto/

license_template/
├── LicenseTemplate.java
├── LicenseTemplateRepository.java
├── LicenseTemplateService.java
└── dto/

user_license_claim/
├── UserLicenseClaim.java
├── UserLicenseClaimId.java
└── UserLicenseClaimRepository.java

bootstrap/
├── BootstrapController.java
├── BootstrapService.java
└── dto/
```

Keep dependencies straightforward rather than forcing every licensing concept into one package.

## JPA / PostgreSQL enum mapping

For native PostgreSQL enums:

```java
@Enumerated(EnumType.STRING)
@JdbcTypeCode(SqlTypes.NAMED_ENUM)
@Column(columnDefinition = "claim_policy")
```

Liquibase owns the schema; Hibernate validates it.

## Current status

Functional enough:

```text
license types/templates
manual ADMIN issuance
SINGLE_USE / REUSABLE rules
paid license issuance from verified Paddle webhook
active-license lookup
GET /api/bootstrap
```

Deferred:

```text
license issuer/source audit redesign
additional provenance model
subscription-specific entitlement redesign
```
