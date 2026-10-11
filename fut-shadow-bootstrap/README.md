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
→ active license lookup
→ licensed=true|false
```

## Boundary

`bootstrap` composes state from other modules; it should not reimplement their domain rules.

Later it may compose EA/config/release-compatibility data as those features are added.
