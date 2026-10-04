# FUT Shadow — Master Roadmap / Order of Work

## Purpose

This document connects the existing FUT Shadow architecture documents and defines the **recommended implementation order**.

It is intentionally smaller than the architecture handoffs.

Use it as the first document when starting a new Codex/AI/development session.

It answers:

```text
What are we building?
Which architecture document owns each area?
What comes first?
What should explicitly wait?
What must stay compatible across extension and API?
```

---

# 1. Source documents

## Backend/API architecture

Primary reference:

```text
FUT_SHADOW_API_ARCHITECTURE_AGENT_HANDOFF.md
```

Owns:

```text
Spring Boot architecture
PostgreSQL
Liquibase
Spring Security
JWT / refresh tokens
sessions
licensing
devices
bootstrap endpoint
bridge storage/delivery
feature flags
releases
billing/webhooks
```

Short human-readable reference:

```text
FUT_SHADOW_API_ARCHITECTURE_SUMMARY.md
```

---

## Extension protection architecture

Primary reference:

```text
FUT_SHADOW_PROTECTION_ARCHITECTURE_AGENT_HANDOFF_V3.md
```

Owns:

```text
dev-local / dev-connected / prod
sideload distribution
mini-VM/bootstrap interpreter
remote signed/encrypted bootstrap payload
EA pre-binding
per-build/per-user opcodes
obfuscation
watermarking
search → bid latency constraints
```

---

# 2. Document precedence

If documents overlap:

```text
MASTER ROADMAP
→ controls implementation order and cross-project milestones

API ARCHITECTURE
→ controls backend/domain design

PROTECTION ARCHITECTURE
→ controls extension build modes and protection design
```

Do not duplicate large architectural sections into this roadmap.

Update the domain-specific document when an architectural decision changes.

Update this roadmap when **order, dependencies, or milestones** change.

---

# 3. Non-negotiable system rules

## Critical runtime rule

Nothing may add meaningful latency between:

```text
EA search response
→ candidate decision
→ EA bid/buy call
```

Therefore, after `Start`:

```text
no API request
no licence request
no config download
no decrypt
no mini-VM execution
no dynamic EA discovery
```

All protection/bootstrap work happens beforehand.

---

## Development rule

The canonical source remains readable.

Production protection is generated.

Maintain three first-class builds from the same source tree:

```text
dev-local
dev-connected
prod
```

### dev-local

```text
readable
no API dependency
no auth
no VM/bootstrap payload
direct/local EA bridge
best build for extension development and EA reverse engineering
```

### dev-connected

```text
readable
staging API
auth/licensing enabled
bootstrap/VM enabled
no production obfuscation
```

### prod

```text
sideload/private
production API
auth/licence required
signed/encrypted bootstrap payload
mini-VM
pre-binding
opcode mutation
watermarking
obfuscation/minification
no public source maps
```

There must not be three independent sniping implementations.

---

# 4. First technical task: define contracts

Before substantial implementation, define the interfaces shared by the extension and API.

These are the first artifacts that should stabilize.

## 4.1 Runtime EA operation contract

The sniping engine should consume one stable interface regardless of build mode.

Conceptually:

```js
runtime.search(criteria)
runtime.bid(item, price)
runtime.list(item, price)
runtime.move(item, destination)
```

`dev-local` provides these directly.

`dev-connected` / `prod` obtain equivalent operations through bootstrap/pre-binding.

The sniping engine should not know where the implementation came from.

---

## 4.2 Auth contract

Define request/response DTOs for:

```http
POST /auth/register
POST /auth/login
POST /auth/refresh
POST /auth/logout
```

Define:

```text
access token format
refresh token behavior
expiry semantics
error codes
session revocation behavior
```

---

## 4.3 Bootstrap contract

Define the first stable `/api/bootstrap` schema.

It should be capable of carrying:

```text
user/account state
licence state
client/version policy
feature flags
bootstrap/bridge metadata
signed payload
```

The schema should be versioned.

Do not tightly couple the extension to arbitrary JSON fields.

---

## 4.4 Bootstrap payload envelope

Define an envelope before implementing the VM.

Conceptually:

```json
{
  "schemaVersion": 1,
  "payloadVersion": 1,
  "clientVersion": "...",
  "eaVersion": "...",
  "expiresAt": "...",
  "payload": "...",
  "signature": "..."
}
```

Exact crypto/encoding can evolve, but versioning and verification semantics should be explicit.

---

## 4.5 API error contract

Use stable machine-readable codes.

Examples:

```text
AUTH_INVALID_CREDENTIALS
AUTH_TOKEN_EXPIRED
AUTH_SESSION_REVOKED
LICENSE_REQUIRED
LICENSE_EXPIRED
DEVICE_LIMIT_REACHED
CLIENT_UPDATE_REQUIRED
BOOTSTRAP_UNAVAILABLE
BOOTSTRAP_INCOMPATIBLE
```

The extension reacts to `code`, not human text.

---

# 5. Recommended order of work

## Phase 0 — freeze the boundaries

Goal:

```text
prevent extension/backend implementations from drifting apart
```

Deliverables:

```text
runtime EA operation interface
auth DTOs
bootstrap DTO/schema
bootstrap payload envelope
API error model
build mode definitions
environment definitions
```

No protection complexity yet.

---

## Phase 1 — formalize extension build modes

Keep the current readable extension as the canonical implementation.

Add explicit build configuration for:

```text
dev-local
dev-connected
prod
```

At this stage:

```text
dev-local must continue working exactly as before
```

Introduce the runtime/bridge provider abstraction without changing sniping behavior.

Example:

```text
LocalBridgeProvider
RemoteBootstrapBridgeProvider
```

Only `LocalBridgeProvider` needs to work initially.

Acceptance criteria:

```text
existing search behavior unchanged
existing buy behavior unchanged
no measurable search → bid regression
```

---

## Phase 2 — backend foundation

Create the Spring Boot project.

Implement:

```text
Spring Boot
PostgreSQL
Docker Compose
Liquibase
Spring Data JPA
Spring Security skeleton
health endpoint
environment profiles
```

No need for billing, VM, device crypto, or production hardening yet.

---

## Phase 3 — users + authentication

Implement:

```text
users
password hashing
register
login
JWT access tokens
sessions
opaque refresh tokens
refresh-token rotation
logout/revocation
```

Recommended model:

```text
short-lived JWT access token
+
long-lived opaque refresh token
```

At the end of this phase, `dev-connected` should be able to authenticate against staging.

---

## Phase 4 — licensing

Implement the current licence model:

```text
license_types
→ code
→ claim_policy SINGLE_USE | REUSABLE

license_templates
→ dated concrete templates
→ valid_from / expires_at

licenses
→ user assignment
→ revoked_at

user_license_claims
→ composite PK (user_uid, license_type_uid)
→ used only for SINGLE_USE types
```

Effective activity is derived from:

```text
template validity window
+
revoked_at
```

Do not persist `ACTIVE`/`EXPIRED` merely as duplicated state.

Licences can initially be created manually.

Do not implement Stripe yet.

Important:

```text
Authentication != License
Payment != License
```

---

## Phase 5 — first bootstrap

Implement:

```http
GET /api/bootstrap
```

Initially keep it simple.

Return:

```text
user/account state
licence state
client version policy
feature flags
placeholder/bootstrap metadata
```

Connect `dev-connected` to it.

Acceptance criteria:

```text
login works
refresh works
licence rejection works
bootstrap works
dev-local still works with zero backend
```

---

## Phase 6 — signed bootstrap payload

Add:

```text
bridge/bootstrap versions
payload storage
payload hashing
server-side signing
client-side signature verification
```

Initially, the payload can remain developer-readable.

Do not add obfuscation and opcode mutation yet.

Goal:

```text
prove the complete transport + verification lifecycle first
```

---

## Phase 7 — mini-VM / remote resolver

Implement the smallest bootstrap interpreter possible.

Initial instruction set should only contain what is necessary, for example:

```text
LOAD_ROOT
GET_PROP
BIND
STORE_OP
VALIDATE
```

Move one harmless EA operation first.

Then progressively migrate:

```text
search
bid
list
move
navigation
other EA mappings
```

All resolution occurs before `Start`.

---

## Phase 8 — verify parity and latency

Before doing security hardening, compare:

```text
dev-local
dev-connected
prod-like un-obfuscated build
```

Measure:

```text
search request shape
search result handling
candidate selection
bid arguments
post-buy behavior
error handling
searchResponseToBidMs
```

Do not continue if the protected/bootstrap path changes bot behavior.

---

## Phase 9 — production protection

Only after functionality is stable, add:

```text
payload encryption
production minification
obfuscation
string transformation
per-build opcode permutation
per-user/per-build operation IDs
watermarking/fingerprinting
source-map removal
```

These are build-time transformations.

Never make the obfuscated artifact the canonical source.

---

## Phase 10 — devices, releases, config hardening

Then add as needed:

```text
device registration
device limits
optional device keypair/challenge
release metadata
minimum supported client version
forced-update policy
feature flags
bridge compatibility policy
```

Device crypto should not block the initial usable system.

---

## Phase 11 — billing

Billing intentionally comes later.

Likely flow:

```text
user chooses plan
→ checkout provider
→ payment
→ provider webhook
→ verify signature
→ idempotent event processing
→ subscription updated
→ LicenseService updated
```

Likely module:

```text
billing/
```

Possible provider:

```text
Stripe
```

But licensing must remain provider-independent.

Never activate a licence just because a browser reaches a payment `success_url`.

---

# 6. Backend environments

Use:

```text
local
staging
production
```

Mapping:

```text
dev-local
→ no backend

dev-connected
→ staging

prod
→ production
```

A normal development build should never target production by default.

---

# 7. Build pipeline

Canonical model:

```text
readable source
    ↓
tests
    ↓
bundle
    ↓
prod transforms
    ↓
minify / obfuscate
    ↓
opcode/constants mutation
    ↓
watermark
    ↓
package sideload artifact
```

Generated production output is disposable.

Do not manually maintain generated protected code.

---

# 8. What should wait

Do not spend time on these until the core flow works:

```text
Stripe/payment integration
complex device cryptography
Redis
Kafka
microservices
Kubernetes
admin dashboard
advanced anti-debug tricks
WASM
native .exe / Native Messaging
multi-region deployment
perfect anti-reverse-engineering
```

They can be revisited when a concrete requirement appears.

---

# 9. Suggested repository layout

The exact repository strategy can change, but conceptually:

```text
fut-shadow/
│
├── extension/
│   ├── src/
│   ├── build/
│   └── tests/
│
├── api/
│   ├── src/
│   ├── db/changelog/
│   └── tests/
│
├── contracts/
│   ├── auth/
│   ├── bootstrap/
│   ├── errors/
│   └── runtime/
│
└── docs/
    ├── MASTER_ROADMAP.md
    ├── API_ARCHITECTURE.md
    ├── API_SUMMARY.md
    └── PROTECTION_ARCHITECTURE.md
```

A monorepo is convenient for keeping contracts synchronized, but it is not mandatory.

---

# 10. Definition of the first usable milestone

The first meaningful integrated milestone is **not** production protection.

It is:

```text
dev-local still fully works
+
Spring API runs
+
user can login
+
refresh tokens work
+
licence is validated
+
dev-connected calls /api/bootstrap
+
extension becomes READY
+
same sniping engine behaves like dev-local
```

Once this is stable, implement the mini-VM/protected payload.

---

# 11. Definition of first production-capable milestone

A first production-capable private build should have:

```text
prod build
auth required
active licence required
signed bootstrap payload
mini-VM resolves EA operations
one-time pre-binding
no API in search → bid path
client version validation
basic session/device controls
obfuscated/minified output
no public source maps
```

Advanced per-user mutation and billing may still come afterward if necessary.

---

# 12. Immediate next actions

Current backend checkpoint:

```text
Foundation ✅
User entity + repository ✅
Register request/response DTOs ✅
POST /auth/register ✅
BCrypt password hashing ✅
minimal Spring Security ✅
global validation/error handling ✅
unit tests for register ✅
component tests for register ✅
RegisterIT with Testcontainers/PostgreSQL ✅
```

Continue from here:

```text
1. Implement POST /auth/login.
2. Add unit tests for AuthService login rules.
3. Add component tests for login HTTP/validation/error responses.
4. Add LoginIT using the existing Testcontainers pattern.
5. Implement JWT access tokens.
6. Protect authenticated routes with JWT validation.
7. Add sessions.
8. Add opaque refresh tokens.
9. Add refresh-token rotation.
10. Add logout/session revocation.
```

Testing convention now in use:

```text
unit/
→ isolated classes + Mockito

component/
→ Spring MVC slice + MockMvc + mocked service dependencies

integration/
→ @SpringBootTest + MockMvc + Testcontainers PostgreSQL
```

Unit and component tests must not depend on a running PostgreSQL instance.

Integration tests must use Testcontainers; Docker must be available, but the developer's local PostgreSQL container does not need to be running.

Do not add CORS rules pre-emptively. When extension integration starts, prefer API requests from the extension background/service worker and configure only the permissions/CORS actually required.

After auth/session flow is stable, continue with licensing and `/api/bootstrap` rather than adding more architectural layers.

---

# 13. Guiding principle

The project should optimize for this progression:

```text
correct
→ integrated
→ measurable
→ protected
→ monetized
```

Not:

```text
heavily protected
→ difficult to debug
→ then try to make it work
```

The readable extension remains the development truth.

The API and production protection are layered onto that known-working behavior.
