# fut-shadow-identity

## Context

User identity and authentication lifecycle.

Owns:

- users and roles
- register/login/logout
- `/api/me`
- server-side sessions
- opaque refresh tokens and rotation

Uses `fut-shadow-security` for JWT/token primitives and `fut-shadow-shared` for common web infrastructure.

## Boundary

Authentication answers **who the user is**. It does not decide whether the user owns a valid license.
