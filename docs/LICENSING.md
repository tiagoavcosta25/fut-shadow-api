# FUT Shadow — Licensing

## Boundary

Licensing remains provider-independent.

```text
Authentication != License
Payment != License
```

`LicenseService` owns license issuance/validation rules.

Billing may trigger a license issuance only after a trusted payment event is confirmed.

---

## Current model

### `license_types`

```text
uid UUID PK
code VARCHAR(55) UNIQUE NOT NULL
claim_policy claim_policy NOT NULL
created_by UUID NOT NULL
created_at TIMESTAMPTZ NOT NULL
```

`claim_policy`:

```text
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

Do not persist duplicate `ACTIVE` / `EXPIRED` state.

### `user_license_claims`

```text
PK (user_uid, license_type_uid)
claimed_at TIMESTAMPTZ NOT NULL
```

Only used for `SINGLE_USE`.

For `REUSABLE`, do not create a permanent claim row.

---

## `LicenseService`

Core domain operation should remain independent from controllers and Paddle:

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
→ ensure current template validity window
→ obtain LicenseType
→ if SINGLE_USE:
     check claim
     create UserLicenseClaim
→ create License
→ persist
```

Claim creation + License creation should commit atomically.

The DB composite PK on `user_license_claims` remains the final uniqueness guarantee for `SINGLE_USE`.

---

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

Authorization is handled by:

```java
@PreAuthorize("hasRole('ADMIN')")
```

The request must never be allowed to choose its own role/authority.

The issuer/audit redesign is intentionally deferred. Do not add `LicenseIssueSource` merely to unblock current billing.

---

## Paid license flow

A paid license is not created because the browser says payment succeeded.

Correct flow:

```text
user starts checkout
→ billing creates Payment PENDING
→ Paddle handles payment
→ Paddle transaction.completed webhook
→ signature verified
→ billing idempotency
→ Payment marked PAID
→ LicenseService.issueLicense(...)
```

Provider-specific IDs stay in `billing/`.

`licenses` must not contain Paddle transaction IDs.

---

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
```

Keep dependencies straightforward rather than forcing every licensing concept into one package.

---

## JPA / PostgreSQL enum mapping

For native PostgreSQL enums:

```java
@Enumerated(EnumType.STRING)
@JdbcTypeCode(SqlTypes.NAMED_ENUM)
@Column(columnDefinition = "claim_policy")
```

Liquibase owns the schema; Hibernate validates it.

---

## Current status

Keep the existing manual licensing flow usable while Paddle billing is implemented.

Deferred:

```text
license issuer/source audit redesign
additional licensing provenance model
subscription-specific entitlement redesign
```

After the first backend-driven one-time Paddle payment flow works, connect verified payment completion to `LicenseService`, then return to remaining active-license/bootstrap integration as needed.
