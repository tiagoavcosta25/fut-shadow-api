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
