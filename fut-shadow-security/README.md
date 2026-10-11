# fut-shadow-security

## Context

Security primitives that are independent from application domains.

Owns:

- JWT encoding/decoding configuration
- access-token generation
- JWT claim helpers
- secure opaque-token generation
- token hashing

Does **not** own users, sessions, login/refresh workflows or application route policy.

## Rule

`security` must not depend on `identity`, `billing`, `licensing` or other business modules.
