# FUT Shadow — Current Roadmap

## Current checkpoint

The backend is a **Maven multi-module modular monolith** with working auth, licensing, Paddle payment completion and bootstrap foundations.

Functional enough today:

```text
identity/auth/session/refresh
JWT + role authorization
EA persona foundations
license templates + manual issuance
active-license lookup
GET /api/bootstrap
Paddle backend checkout
Payment PENDING → PAID
verified transaction.completed webhook
webhook idempotency
verified payment → license issuance
```

The architecture decision for the current cleanup pass is now frozen:

```text
Repository → JPA entity
Service    → DTO/result/primitive/void
Controller → same-module Service directly
Other module → module Facade/API → Service
```

JPA entities should not cross controller or Maven-module boundaries. Do not add resolver/loader layers for simple repository access. A service may use multiple repositories from its own module to implement a use case.

## Final backend cleanup pass — then stop refactoring

Do these items and then return to extension/product work.

### 1. Finish licensing service contracts

```text
[X] LicenseService already returns IssuedLicense / ActiveLicense
[X] LicenseService stops depending on LicenseTemplateService for JPA entities
[X] LicenseService loads LicenseTemplate through LicenseTemplateRepository when needed
[X] LicenseTemplateService stops returning LicenseTemplate from application-facing methods
[X] template creation returns a result DTO/record instead of LicenseTemplate
[X] LicensingFacade stops reading LicenseTemplate entities and only delegates DTO/results
[x] LicenseController calls LicenseService directly
[x] LicenseTemplateController calls LicenseTemplateService directly
```

Do not add `LicenseTemplateResolver`, `Loader`, generic mapping framework or another service layer.

### 2. Verify module imports

```text
[x] billing imports licensing only through licensing.api.*
[x] bootstrap imports licensing only through licensing.api.*
[x] no billing/bootstrap import of License, LicenseTemplate or licensing repositories/services
[x] Payment stores licenseTemplateUid, not a LicenseTemplate JPA relationship
```

### 3. Transaction sanity check

```text
[x] touched transactional code uses org.springframework.transaction.annotation.Transactional
[x] LicenseService write use cases are not readOnly
[ ] add/confirm service-level transaction on template creation after its refactor
[ ] read-only template lookups/results use readOnly=true where useful
[x] LicenseService maps License → DTO before its transaction returns
[x] PaymentCompletionService remains one atomic transaction for reserve + PAID + license issuance
```

### 4. One exception-handler cleanup

```text
[ ] remove/reconsider blanket DataIntegrityViolationException → 400 mapping
```

Map known domain conflicts explicitly. Unexpected database integrity failures should not automatically masquerade as a client validation error.


### Remaining backend cleanup before the stop-line

The licensing contract refactor is complete. Only these items remain:

```text
1. LicenseTemplateService
   - @Transactional on createLicenseTemplate(...)
   - @Transactional(readOnly = true) on findTemplateRefByCode(...)

2. ApiExceptionHandler
   - remove/rework blanket DataIntegrityViolationException → 400 handling
   - keep known business conflicts mapped through explicit domain exceptions

3. Sanity check
   - compile/package
   - quick manual check of template creation, checkout/webhook and bootstrap
```

After those three items, stop backend architecture cleanup. Do not expand this pass into identity, EA or a project-wide DTO rewrite.

## Explicit stop-line

After the checklist above:

```text
STOP architecture refactors.
```

Specifically, do **not** immediately rewrite identity, EA or every existing service merely because some older methods still return entities internally. The service-result convention is the target for new/touched application-facing code, and older areas can migrate when product work naturally reaches them.

Also do not add:

```text
extra facades inside the same module
resolver/loader wrappers around repositories
generic DTO mapper frameworks
ArchUnit enforcement
new domain-policy abstractions without a real repeated rule
repository abstractions on top of Spring Data repositories
```

A future abstraction is justified only by a concrete duplication, dependency problem or business rule — not by architectural symmetry.

## Next product milestone

Connect the browser extension to the real bootstrap flow:

```text
extension login / refresh
→ access token
→ GET /api/bootstrap
→ licensed=false → LOCKED / purchase path
→ licensed=true  → READY
```

First useful product E2E:

```text
user without active license
→ login
→ bootstrap licensed=false
→ create checkout
→ Paddle payment
→ verified webhook
→ license issued
→ bootstrap licensed=true
→ extension READY
```

This is the next milestone immediately after the finite cleanup checklist. Do not insert another backend architecture pass before it.

## After bootstrap integration

Only product-driven work:

```text
bridge/config signing and delivery
EA persona/session association as needed
release/version compatibility
device hardening only if justified
```

## Before production

Focused coverage is still required around:

```text
auth/security
refresh/session revocation
license-claim uniqueness
active-license/bootstrap boundaries
invalid Paddle signatures
webhook replay/concurrency
Payment ↔ Paddle transaction correlation
verified payment issuing exactly one license
browser success never activating entitlement by itself
```

There is intentionally no separate testing guide while tests are not the current development focus.

## Deferred

```text
subscriptions
refund lifecycle beyond minimal state
multiple payment providers
complex RBAC
Redis without demonstrated need
Kafka
microservices
Kubernetes
distributed locking
large frontend
full async HTTP rewrite
blind POST retries
```

## Permanent architecture rule

The backend stays out of:

```text
EA search response
→ candidate decision
→ bid/buy call
```
