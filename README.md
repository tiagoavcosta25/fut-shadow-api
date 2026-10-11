# FUT Shadow API

Backend/API for **FUT Shadow**, a browser extension for the EA Sports FC Ultimate Team Web App.

The backend handles authentication, sessions, licensing, billing and application/bootstrap data. It is intentionally kept **out of the EA search → decision → bid/buy hot path**.

## Stack

- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA / Hibernate
- PostgreSQL
- Liquibase
- Maven
- Docker / Docker Compose
- JUnit / Mockito
- Testcontainers
- Paddle Billing

## Architecture

FUT Shadow uses a **modular monolith** organized by domain.

```text
src/main/java/com/futshadow/api/
├── auth/
├── billing/
│   ├── dto/
│   └── paddle/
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

Liquibase owns the database schema.

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.liquibase.enabled=true
```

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

## Local HTTPS certificates

The Paddle sandbox checkout page uses HTTPS locally.

Create the certificate directory.

### macOS / Linux

```bash
mkdir -p src/main/resources/certs
```

### Windows PowerShell

```powershell
New-Item -ItemType Directory -Force src/main/resources/certs
```

Install the local `mkcert` CA:

```bash
mkcert -install
```

Generate certificates for localhost.

### macOS / Linux

```bash
mkcert \
  -cert-file src/main/resources/certs/localhost.pem \
  -key-file src/main/resources/certs/localhost-key.pem \
  localhost 127.0.0.1 ::1
```

### Windows PowerShell

```powershell
mkcert -cert-file src/main/resources/certs/localhost.pem -key-file src/main/resources/certs/localhost-key.pem localhost 127.0.0.1 ::1
```

Configure Spring Boot:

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

Current security/billing configuration uses environment variables such as:

```text
JWT_SECRET
PADDLE_API_KEY
PADDLE_WEBHOOK_SECRET
PADDLE_EA_FC_27_PRICE_ID
```

`PADDLE_API_KEY` is backend-only.

The Paddle.js client-side token (`test_...` in sandbox) may be used by the browser payment page and is **not** the Paddle API key.

## Run the application

### macOS / Linux

```bash
./mvnw spring-boot:run
```

### Windows

```powershell
mvnw.cmd spring-boot:run
```

With local HTTPS enabled:

```text
https://localhost:8443
```

Health check:

```text
GET https://localhost:8443/actuator/health
```

Expected response:

```json
{
  "status": "UP"
}
```

## Paddle sandbox payment page

The minimal local Paddle.js page lives under:

```text
src/main/resources/static/pay.html
```

Local URL:

```text
https://localhost:8443/pay.html
```

Use this as the Paddle Sandbox default payment link:

```text
https://localhost:8443/pay.html
```

The route should be public in Spring Security:

```java
.requestMatchers("/pay.html").permitAll()
```

Paddle webhook endpoint:

```text
POST /api/billing/paddle/webhook
```

This route does not use FUT Shadow user/admin JWT authentication. Paddle webhook signature verification is required.

## Local Paddle webhooks with Cloudflare Tunnel

Paddle cannot send webhooks directly to `localhost`. During local development, use a temporary Cloudflare Quick Tunnel to expose the local HTTPS server through a public `trycloudflare.com` URL. Quick Tunnels are for development/testing only and the generated URL stops working when the `cloudflared` process is stopped.

### Install `cloudflared` on Windows

Download `cloudflared.exe` from the official Cloudflare downloads page and place it in a fixed directory, for example:

```text
C:\Tools\cloudflared\cloudflared.exe
```

Add that directory to the current user's `PATH` from PowerShell:

```bash
[Environment]::SetEnvironmentVariable(
    "Path",
    [Environment]::GetEnvironmentVariable("Path", "User") + ";C:\Tools\cloudflared",
    "User"
)
```

Open a new terminal and verify the installation:

```bash
cloudflared --version
```

Official downloads:

```text
https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/downloads/
```

### Start a temporary webhook tunnel

With FUT Shadow running locally on HTTPS port `8443`:

```bash
cloudflared tunnel --url https://localhost:8443
```

`cloudflared` prints a temporary public URL similar to:

```text
https://random-words.trycloudflare.com
```

Configure the Paddle Sandbox notification destination with:

```text
https://random-words.trycloudflare.com/api/billing/paddle/webhook
```

The request path is forwarded as-is:

```text
Paddle
  -> https://random-words.trycloudflare.com/api/billing/paddle/webhook
  -> Cloudflare Tunnel
  -> https://localhost:8443/api/billing/paddle/webhook
  -> BillingWebhookController
```

If `cloudflared` cannot trust the local HTTPS certificate, fix the local CA trust first. As a temporary development-only fallback:

```bash
cloudflared tunnel --url https://localhost:8443 --no-tls-verify
```

Do not use `--no-tls-verify` for production tunnels.

When creating the Paddle notification destination, copy its webhook secret into:

```text
PADDLE_WEBHOOK_SECRET
```

The webhook route should be public to FUT Shadow JWT authentication:

```java
.requestMatchers("/api/billing/paddle/webhook").permitAll()
```

The request must still be authenticated by verifying Paddle's `Paddle-Signature` against the raw request body before processing the event.

Because Quick Tunnel URLs are temporary, update the Paddle Sandbox destination whenever a new `trycloudflare.com` URL is generated.

## Paddle sandbox test card

For a basic sandbox checkout:

```text
Card number: 4242 4242 4242 4242
Expiry: any future date
CVV: 100
Name: any name
```

After payment, confirm the transaction appears in the Paddle Sandbox dashboard.

## Database migrations

Liquibase changelogs live under:

```text
src/main/resources/db/changelog/
├── db.changelog-master.yaml
└── changes/
```

Applied migrations should be treated as immutable once the database must be preserved.

For new schema changes, add a new changelog file instead of editing an already-applied migration.

## Tests

Run the normal test suite:

### macOS / Linux

```bash
./mvnw test
```

### Windows

```powershell
mvnw.cmd test
```

Run unit tests:

```bash
./mvnw test -Dgroups=unit
```

Run component tests:

```bash
./mvnw test -Dgroups=component
```

Run integration tests:

```bash
./mvnw test -Dtest=*IT -Dgroups=integration
```

Windows:

```powershell
mvnw.cmd test -Dtest=*IT -Dgroups=integration
```

Integration tests use PostgreSQL through Testcontainers, so Docker must be running.

## Build

### macOS / Linux

```bash
./mvnw clean install
```

### Windows

```powershell
mvnw.cmd clean install
```
