# fut-shadow-billing

## Context

Payment lifecycle and external payment-provider integration.

Owns:

- internal `Payment` state
- checkout orchestration
- supported billing products
- Paddle API client/configuration
- Paddle webhook verification/translation
- webhook-event idempotency
- trusted payment completion orchestration

Current provider: **Paddle Billing Sandbox**.

## Boundary

Billing answers **whether a trusted payment completed**. Licensing owns the entitlement rules.

Billing talks to licensing through `licensing.api.LicensingFacade` and licensing API records only. It must not import `License`, `LicenseTemplate`, licensing repositories or internal licensing services.

`Payment` stores `licenseTemplateUid` as an identifier; there is no cross-module JPA relationship to `LicenseTemplate`.

The browser success page is never authoritative payment proof.
