# fut-shadow-bootstrap

## Context

Authenticated startup orchestration for the browser extension.

Current response answers:

```text
Does this user have an active license?
```

Current flow:

```text
GET /api/bootstrap
→ resolve JWT user
→ LicensingFacade.findActiveLicense(...)
→ licensed=true|false
```

## Boundary

`bootstrap` composes stable APIs from other modules; it should not reimplement their domain rules or import their JPA entities/internal services.

For licensing it depends on `licensing.api.*` only.

Later it may compose EA/config/release-compatibility data as those features are added.
