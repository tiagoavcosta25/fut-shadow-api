# fut-shadow-ea

## Context

EA-specific persisted state that belongs to the backend but is separate from FUT Shadow identity.

Currently owns:

- EA persona persistence
- `personaId` association with a FUT Shadow user
- persona get-or-create/linking rules

## Boundary

Latency-sensitive EA trading logic stays in the extension/client, not in this module.
