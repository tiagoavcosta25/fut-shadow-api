# fut-shadow-licensing

## Context

Provider-independent entitlement domain.

Owns:

- license templates and validity windows
- user/template claim uniqueness
- issued licenses and revocation
- active-license lookup
- manual ADMIN template/license endpoints

Current issuance is limited to one claim per `(user, license template)` by the database key.

## Boundary

`licensing` does not know Paddle or payment-provider IDs.

Billing may request license issuance only after trusted payment completion.

Cross-module consumers use `com.futshadow.api.licensing.api.LicensingFacade` and the records under `licensing.api`; they do not import licensing JPA entities, repositories or internal services.

Licensing controllers call licensing services directly. The facade is an inter-module boundary, not an extra controller layer.

## Service/persistence convention

```text
Repository → JPA entity
Service    → DTO/result
Controller → Service
Other module → LicensingFacade → Service
```

A service may use multiple repositories inside this Maven module when a use case needs multiple entities. Do not add resolver/loader wrappers for simple lookups.

Use-case transactions live on services, and entity-to-result mapping happens before the service returns.
