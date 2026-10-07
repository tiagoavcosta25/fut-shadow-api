# FUT Shadow API — Current Architecture Summary

## Stack

```text
Java 21
Spring Boot
Spring Security
Spring Data JPA / Hibernate
PostgreSQL
Liquibase
Docker / Testcontainers
Maven
```

Architecture:

```text
modular monolith
package-by-domain
single Spring Boot application
```

The backend stays out of the EA search → bid hot path.

---

## Current domains

```text
auth/
user/
session/
ea_persona/
security/
license/
license_type/
license_template/
common/
```

Later:

```text
billing/
bootstrap/config/
bridge/
device/
release/
```

---

## Authentication

```text
Access token
→ signed JWT
→ short-lived (~15 min target)

Refresh token
→ opaque random token
→ raw token returned only to client
→ SHA-256 hash stored in DB
→ rotation on refresh

Session
→ server-side authentication lifecycle
→ ~30 days target
→ refresh-token lifetime never exceeds session lifetime
```

Login:

```text
credentials valid
→ create Session
→ create refresh token
→ create JWT containing sub + sid + role
→ return JWT + raw refresh token
```

Refresh:

```text
raw refresh token
→ hash
→ find DB token
→ validate token + session
→ mark old token used
→ create replacement token
→ link replaced_by_uid
→ issue new JWT
→ transaction commits atomically
```

Logout:

```text
JWT.sid
→ revoke Session
→ revoke refresh tokens for Session
→ 204
```

Already-issued access JWT remains cryptographically valid until its short expiry.

---

## JWT / authorization

JWT claims currently include:

```text
iss
sub = user UID
sid = session UID
role = USER | ADMIN
iat
exp
```

Spring Security Resource Server validates signature/timestamps/issuer before controllers execute.

Role mapping:

```text
JWT role=ADMIN
→ ROLE_ADMIN
→ @PreAuthorize("hasRole('ADMIN')")
```

Method security is enabled with `@EnableMethodSecurity`.

Admin endpoints use `@PreAuthorize`; invalid/missing JWT normally produces 401, authenticated USER on an ADMIN method produces 403.

---

## Current DB model

```text
users
user_metadata
ea_personas
sessions
refresh_tokens
license_types
license_templates
licenses
user_license_claims
```

### users

```text
uid UUID PK
email VARCHAR(320) UNIQUE NOT NULL
password_hash VARCHAR(255) NOT NULL
role user_role NOT NULL
```

`user_role`:

```text
USER
ADMIN
```

Normal registration always creates `USER`.

### sessions

```text
uid
user_uid
user_agent nullable
ip_address nullable
created_at
expires_at
revoked_at nullable
```

### refresh_tokens

```text
uid
session_uid
token_hash VARCHAR(64) UNIQUE
created_at
expires_at
used_at
revoked_at
replaced_by_uid
```

Never store raw refresh tokens.

### ea_personas

```text
uid
user_uid
ea_persona_id BIGINT UNIQUE
persona_name
created_at
```

EA persona ID is the stable EA-side identifier currently intended for account/persona association.

---

## Licensing model

### license_types

```text
uid
code VARCHAR(55) UNIQUE
claim_policy SINGLE_USE | REUSABLE
created_by UUID
created_at
```

### license_templates

```text
uid
code VARCHAR(55) UNIQUE
license_type_uid
created_by UUID
valid_from
expires_at
created_at
```

Invariant:

```text
expires_at > valid_from
```

### licenses

Current core:

```text
uid
user_uid
license_template_uid
created_at
revoked_at
```

Recommended next audit addition while schema is easy to reset:

```text
issue_source = MANUAL_ADMIN | PAYMENT | SELF_CLAIM | SYSTEM
issued_by_user_uid nullable
```

### user_license_claims

```text
PK (user_uid, license_type_uid)
claimed_at
```

Only created for `SINGLE_USE`.

License activity is derived:

```text
revoked_at IS NULL
AND template.valid_from <= now
AND template.expires_at > now
```

Do not persist duplicate `ACTIVE`/`EXPIRED` state.

---

## Admin management

Admin-only operations:

```text
create LicenseType
create LicenseTemplate
manual license grant
```

Use:

```java
@PreAuthorize("hasRole('ADMIN')")
```

`created_by` and manual-grant actor identity come from `JWT.sub`, never request-controlled actor fields.

---

## Billing direction

Keep:

```text
Payment != License
```

Future flow:

```text
USER starts checkout
→ backend/provider
→ payment
→ signed provider webhook
→ BillingService verifies + applies idempotency
→ LicenseService issues license
```

Webhook routes do not receive FUT Shadow ADMIN JWTs. They are authenticated by the provider's webhook signature.

Never activate a license because a browser reaches a payment success URL.

---

## Liquibase

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.liquibase.enabled=true
```

Liquibase owns schema. Hibernate maps and validates it.

Applied migrations are immutable once the DB matters. During the current early local-only reset phase, rewriting the initial migration is acceptable only because the local DB is intentionally being dropped/recreated.

---

## Current implementation checkpoint

Completed/mostly completed:

```text
foundation
users/register/login
JWT issuance + validation
role claim + admin method security
sessions
opaque refresh token creation/rotation
logout/revocation
/api/me
EA persona entity/service foundations
license type/template domain foundations
```

Current focus:

```text
licensing
→ admin creation flows
→ LicenseService issuance
→ manual ADMIN grant
→ active-license lookup
```

Next major milestone:

```text
/api/bootstrap
```

Billing remains later, after licensing works independently.
