# FUT Shadow API — Resumo

## Stack

```text
Java
Spring Boot
Spring Security
Spring Data JPA / Hibernate
PostgreSQL
Liquibase
Docker
```

Começar como **modular monolith**, não microservices.

---

## Módulos

```text
auth/
user/
session/
license/
device/
bridge/
config/
release/
billing/
```

`billing/` pode começar praticamente vazio, mas devemos contar com ele desde já.

---

## Fluxo principal

```text
Extensão abre
→ login / refresh
→ GET /api/bootstrap
→ API valida user + license + device + version
→ devolve bridge + feature flags + policy
→ extensão fica READY
→ bot funciona localmente
```

A API **nunca entra no caminho search → bid**.

---

## Auth / Security

```text
Access Token:
JWT, ~10–15 min

Refresh Token:
string aleatória/opaque
longa duração
guardada hashed no DB
rotation a cada refresh
```

Spring Security v1:

```text
PasswordEncoder → BCrypt
HTTP session → STATELESS
CSRF → disabled for bearer-token auth
/auth/** → public
/actuator/health → public
resto → authenticated
```

CORS is not authentication. For the extension, prefer API calls from the extension background/service worker with the API host declared in extension permissions; do not treat the EA page origin as the default trusted API origin.

Spring Security protects `/api/**`.

---

## DB inicial

Current v1 schema:

```text
users
user_metadata
license_types
license_templates
licenses
user_license_claims
```

Important licence model:

```text
license_type
→ broad category, e.g. BETA
→ claim_policy = SINGLE_USE | REUSABLE

license_template
→ dated concrete template, e.g. BETA_MARCH
→ valid_from / expires_at

license
→ concrete assignment of a template to a user
→ revoked_at optional

user_license_claim
→ only for SINGLE_USE types
→ PK (user_uid, license_type_uid)
→ prevents the same user consuming the same type twice
```

Effective licence activity is derived from template dates + `revoked_at`; `ACTIVE`/`EXPIRED` are not persisted in v1.

Liquibase is responsible for migrations.

Hibernate:

```properties
spring.jpa.hibernate.ddl-auto=validate
```

Current changelog shape:

```text
db/changelog/
├── db.changelog-master.yaml
└── changes/
    └── 001-initial-schema.yaml
```

Applied migrations are treated as immutable history.

---

## Bootstrap

Endpoint central:

```http
GET /api/bootstrap
```

Resposta aproximada:

```json
{
  "license": {
    "active": true
  },
  "client": {
    "minimumVersion": "41.12.0"
  },
  "bridge": {
    "version": 17,
    "payload": "...",
    "signature": "..."
  },
  "features": {
    "ratingFilter": true
  }
}
```

---

## Bridge

API guarda/versiona a config da integração EA.

```text
user autenticado
+ licença ativa
+ versão compatível
→ recebe bridge
```

Bridge deve ser:

```text
versionada
assinada
opcionalmente cifrada
```

A extensão verifica a assinatura e faz pre-binding antes do Start.

---

## Billing — futuro

Provavelmente Stripe ou semelhante.

Fluxo:

```text
User → checkout
→ payment provider
→ webhook para a nossa API
→ API valida assinatura
→ processa event idempotentemente
→ atualiza subscription
→ LicenseService ativa/renova licença
```

Nunca confiar numa `success_url` para marcar alguém como pago.

Importante:

```text
Billing != License
```

O módulo de billing informa o `LicenseService`, mas Stripe não deve dominar o nosso modelo de licenças.

---

## Ordem recomendada

Current checkpoint: foundation/schema are in place; implementation is moving through `User` + register/auth.

```text
1. Spring Boot + Postgres + Liquibase
2. User
3. Register/Login
4. JWT
5. Sessions + Refresh Tokens
6. Licenses
7. /api/bootstrap
8. Bridge signing/delivery
9. Extension integration
10. Devices
11. Releases/feature flags
12. Billing/Stripe
```

Essa é a arquitetura base que eu usaria.
