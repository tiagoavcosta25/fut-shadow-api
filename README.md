# FUT Shadow API

Backend/API for **FUT Shadow**, a browser extension for the EA Sports FC Ultimate Team Web App.

The backend handles authentication, sessions, licensing, billing and bootstrap/config data. It is intentionally kept **out of the EA search → decision → bid/buy hot path**.

## Stack

- Java 21
- Spring Boot 4.x
- Spring Security 7.x
- Spring Data JPA / Hibernate
- PostgreSQL
- Liquibase
- Maven
- Docker / Docker Compose
- Testcontainers
- Paddle Billing
- Spring `RestClient`
- Apache HttpClient 5 classic

## Architecture

FUT Shadow is a **modular monolith** organized by domain.

Main areas:

```text
src/main/java/com/futshadow/api/
├── auth/
├── billing/
│   ├── dto/
│   └── paddle/
├── bootstrap/
├── client/
│   └── dto/
├── common/
├── ea_persona/
├── license/
├── license_template/
├── license_type/
├── security/
├── session/
├── user/
└── user_license_claim/
```

See:

- `docs/ARCHITECTURE.md` — stable architecture and current implementation snapshot
- `docs/BILLING_PADDLE.md` — Paddle checkout/webhook flow
- `docs/LICENSING.md` — licensing rules and bootstrap entitlement lookup
- `docs/ROADMAP.md` — current work and next milestones
- `docs/TESTING.md` — testing structure and priorities

There is intentionally no separate handoff or TODO document. `docs/ROADMAP.md` is the current checkpoint.

## Local requirements

Install:

- Java 21
- Docker
- `mkcert` for trusted local HTTPS certificates
- `cloudflared` for exposing the local Paddle webhook endpoint during sandbox development

## Start PostgreSQL

```bash
docker compose up -d
```

Check containers:

```bash
docker compose ps
```

Stop PostgreSQL:

```bash
docker compose down
```

Stop PostgreSQL and delete the local database volume:

```bash
docker compose down -v
```

> `down -v` deletes local PostgreSQL data.

## Local HTTPS

The Paddle sandbox checkout page uses HTTPS locally.

Create the certificate directory:

### Windows PowerShell

```powershell
New-Item -ItemType Directory -Force src/main/resources/certs
```

Install the local `mkcert` CA:

```bash
mkcert -install
```

Generate localhost certificates:

```powershell
mkcert -cert-file src/main/resources/certs/localhost.pem -key-file src/main/resources/certs/localhost-key.pem localhost 127.0.0.1 ::1
```

Spring Boot:

```yaml
server:
  port: 8443
  ssl:
    enabled: true
    certificate: classpath:certs/localhost.pem
    certificate-private-key: classpath:certs/localhost-key.pem
```

Do not commit local private keys:

```gitignore
src/main/resources/certs/
```

## Environment variables

Current security/billing configuration uses values such as:

```text
JWT_SECRET
PADDLE_API_KEY
PADDLE_WEBHOOK_SECRET
PADDLE_EA_FC_27_PRICE_ID
```

Important:

```text
PADDLE_API_KEY
→ backend-only Paddle API key

Paddle.js client-side token
→ browser-only token
→ not the Paddle API key
```

For the current backend checkout flow, the Paddle API key only needs the permissions required to create transactions.

## Run

### Windows

```powershell
mvnw.cmd spring-boot:run
```

Local base URL:

```text
https://localhost:8443
```

Health:

```text
GET https://localhost:8443/actuator/health
```

## Paddle sandbox payment page

Minimal local payment page:

```text
src/main/resources/static/pay.html
```

Local URL:

```text
https://localhost:8443/pay.html
```

The route should be public:

```java
.requestMatchers("/pay.html").permitAll()
```

## Paddle webhook endpoint

```text
POST /api/billing/paddle/webhook
```

This route does **not** use FUT Shadow user/admin JWT authentication.

```java
.requestMatchers("/api/billing/paddle/webhook").permitAll()
```

It is trusted only after `Paddle-Signature` is verified against the **raw request body** using `PADDLE_WEBHOOK_SECRET`.

## Local Paddle webhooks with Cloudflare Quick Tunnel

Paddle cannot post directly to `localhost`.

On Windows, place `cloudflared.exe` somewhere stable, for example:

```text
C:\Tools\cloudflared\cloudflared.exe
```

Add that directory to the user `PATH`, then verify:

```powershell
cloudflared --version
```

With the API running on HTTPS port `8443`:

```powershell
cloudflared tunnel --url https://localhost:8443
```

If local certificate trust prevents the tunnel from reaching the origin, temporary development fallback:

```powershell
cloudflared tunnel --url https://localhost:8443 --no-tls-verify
```

The command prints a temporary URL such as:

```text
https://random-words.trycloudflare.com
```

Configure the Paddle Sandbox notification destination as:

```text
https://random-words.trycloudflare.com/api/billing/paddle/webhook
```

For the current flow:

```text
notification type: Webhook
usage type: Both
event: transaction.completed
```

Copy the destination secret into:

```text
PADDLE_WEBHOOK_SECRET
```

Quick Tunnel URLs are temporary and stop working when the `cloudflared` process stops.

## Paddle sandbox test card

```text
Card number: 4242 4242 4242 4242
Expiry: any future date
CVV: 100
Name: any name
```

## Database migrations

Liquibase owns the schema.

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.liquibase.enabled=true
```

Applied persistent migrations are immutable. Add a new changelog for schema changes instead of editing an already-applied migration.

## Tests

Normal suite:

```powershell
mvnw.cmd test
```

Integration tests:

```powershell
mvnw.cmd test -Dtest=*IT -Dgroups=integration
```

Integration tests use PostgreSQL through Testcontainers, so Docker must be running.

## Build

```powershell
mvnw.cmd clean install
```
