# fut-shadow-app

## Context

Executable **composition root** for FUT Shadow.

Owns:

- `FutShadowApiApplication`
- global `SecurityFilterChain` / route authorization policy
- application configuration and environment wiring
- Liquibase changelogs
- PostgreSQL runtime driver
- Actuator
- static Paddle payment page
- local HTTPS resources/configuration

Depends on all feature modules and assembles them into one Spring Boot application.

## Rule

Business/domain logic should live in the owning feature module, not here.
