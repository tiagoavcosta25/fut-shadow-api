# FUT Shadow API

Backend/API for **FUT Shadow**, a browser extension for the EA Sports FC Ultimate Team Web App.

The backend owns authentication, sessions, licensing, billing, EA-side persisted state and extension bootstrap data. It stays **out of the EA search → decision → bid/buy hot path**.

## Architecture

FUT Shadow is a **Maven multi-module modular monolith**.

```text
fut-shadow-api/
├── fut-shadow-shared/       # technical cross-cutting primitives
├── fut-shadow-security/     # JWT + token security primitives
├── fut-shadow-identity/     # users, auth, sessions, refresh tokens
├── fut-shadow-licensing/    # templates, claims, licenses
├── fut-shadow-ea/           # EA-related persisted state
├── fut-shadow-billing/      # payments, checkout, Paddle, webhooks
├── fut-shadow-bootstrap/    # extension startup orchestration
└── fut-shadow-app/          # executable Spring Boot composition root
```

Dependency direction is intentional:

```text
shared
security
identity  → shared + security
licensing → shared + identity
ea        → shared
billing   → shared + security + licensing
bootstrap → shared + security + licensing
app       → all modules
```

`fut-shadow-app` is the only executable Spring Boot module. The other modules are library JARs.

Application boundary convention:

```text
Repository → JPA entity
Service    → DTO/result/primitive/void
Controller → same-module Service directly
Other module → module Facade/API → Service
```

Entities stay inside persistence/use-case implementation. A controller may reuse a service result as its HTTP response when the shape and semantics are identical; do not create duplicate DTOs only for layering symmetry.

See:

- `docs/ARCHITECTURE.md` — module boundaries and architecture rules
- `docs/BILLING_PADDLE.md` — current Paddle checkout/webhook flow
- `docs/LICENSING.md` — current entitlement model and bootstrap lookup
- `docs/ROADMAP.md` — current checkpoint and next product work

Each module also has a small local `README.md` describing what it owns.

## Stack

- Java 21
- Spring Boot 4.x
- Spring Security 7.x
- Spring Data JPA / Hibernate
- PostgreSQL 17
- Liquibase
- Maven
- Docker / Docker Compose
- Paddle Billing
- Spring `RestClient`
- Apache HttpClient 5 classic

## Local requirements

Install:

- Java 21
- Docker
- `mkcert` for trusted local HTTPS certificates
- `cloudflared` for local Paddle webhook delivery

## PostgreSQL

From the repository root:

```bash
docker compose up -d
```

Useful commands:

```bash
docker compose ps
docker compose down
docker compose down -v
```

`down -v` deletes the local PostgreSQL volume.

## Local HTTPS

Create certificates under the executable module:

```text
fut-shadow-app/src/main/resources/certs/
```

Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force fut-shadow-app/src/main/resources/certs
mkcert -install
mkcert -cert-file fut-shadow-app/src/main/resources/certs/localhost.pem -key-file fut-shadow-app/src/main/resources/certs/localhost-key.pem localhost 127.0.0.1 ::1
```

The certificate directory is ignored by Git. Never commit `localhost-key.pem`.

The local application runs at:

```text
https://localhost:8443
```

## Environment variables

Required by the current local configuration:

```text
JWT_SECRET
PADDLE_API_KEY
PADDLE_WEBHOOK_SECRET
PADDLE_EA_FC_27_PRICE_ID
```

`PADDLE_API_KEY` is backend-only. A Paddle.js client-side token is a different credential.

## Build and run

Build the reactor without tests:

```powershell
mvnw.cmd clean package -DskipTests
```

Run the built application:

```powershell
java -jar fut-shadow-app/target/fut-shadow-app-0.0.1-SNAPSHOT.jar
```

For development, the IDE can run:

```text
com.futshadow.api.FutShadowApiApplication
```

Health check:

```text
GET https://localhost:8443/actuator/health
```

## API routing

Controllers annotated with the custom `@ApiController` automatically receive the `/api` prefix.

Examples:

```text
POST /api/auth/register
POST /api/auth/login
POST /api/auth/refresh
POST /api/auth/logout
GET  /api/me
POST /api/admin/license-template
POST /api/admin/license
POST /api/billing/checkout
POST /api/billing/paddle/webhook
GET  /api/bootstrap
```

## Paddle sandbox

Minimal local payment page:

```text
fut-shadow-app/src/main/resources/static/pay.html
https://localhost:8443/pay.html
```

The Paddle webhook endpoint is public to FUT Shadow JWT authentication but validates `Paddle-Signature` against the raw request body:

```text
POST /api/billing/paddle/webhook
```

Paddle cannot reach localhost directly. For local testing:

```powershell
cloudflared tunnel --url https://localhost:8443
```

Development-only fallback if the tunnel does not trust the local certificate:

```powershell
cloudflared tunnel --url https://localhost:8443 --no-tls-verify
```

Configure the generated public URL in Paddle Sandbox as:

```text
https://<temporary-host>.trycloudflare.com/api/billing/paddle/webhook
```

Current webhook event:

```text
transaction.completed
```

## Database

Liquibase owns the schema:

```text
fut-shadow-app/src/main/resources/db/changelog/
```

Hibernate validates it:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
```

Applied migrations should be treated as immutable once their data must be preserved.
