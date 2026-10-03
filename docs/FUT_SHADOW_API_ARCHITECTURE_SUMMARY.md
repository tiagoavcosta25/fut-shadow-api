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

## Auth

```text
Access Token:
JWT, ~10–15 min

Refresh Token:
string aleatória/opaque
longa duração
guardada hashed no DB
rotation a cada refresh
```

Spring Security protege `/api/**`.

---

## DB inicial

```text
users
licenses
sessions
refresh_tokens
devices
bridge_versions
feature_flags
releases
```

Mais tarde:

```text
billing_customers
subscriptions
payment_events
```

Liquibase é responsável pelas migrations.

Hibernate:

```properties
spring.jpa.hibernate.ddl-auto=validate
```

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
