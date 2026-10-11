# fut-shadow-shared

## Context

Small set of **technical cross-cutting primitives** shared by feature modules.

Owns:

- custom `@ApiController` and `/api` MVC prefix
- common API exception handling/base exceptions
- reusable Apache HttpClient factory/config records

## Rule

`shared` must not depend on business modules and must not become a generic `UtilsDumpingGround`.

Domain-specific helpers belong in their domain.
