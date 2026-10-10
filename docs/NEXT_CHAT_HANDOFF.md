# FUT Shadow — SUPER HANDOFF FOR NEXT CHAT

## Read this first

This document is intentionally detailed.

The user wants to be able to open a new ChatGPT/developer session, attach this file, and continue the FUT Shadow backend discussion as if the previous chat had not ended.

The most important instruction for the next assistant is:

```text
Continue from the exact current implementation point.
Do not restart architecture design.
Do not propose large rewrites unless a concrete problem requires one.
```

---

# 1. How to work with this user

The user speaks Portuguese (Portugal), casually, with English technical terms.

Preferred interaction style:

```text
user implements first
→ assistant reviews
→ explain what is correct/wrong and why
→ give the next necessary pointers
```

Do not automatically dump giant complete implementations unless the user asks.

The project is partly for learning. The user often deliberately chooses a lower-level/configurable approach to understand how things work.

Current example:

```text
Paddle only needs a simple HTTP client
but user chose Apache HttpClient 5
because they want to learn:
pooling
timeouts
connection lifecycle
transport configuration
```

They prefer:

```text
concise/direct explanations
code snippets
mental models
"what owns what?"
"what is the next step?"
```

They frequently ask:

```text
"assim?"
"ok?"
"próximo passo?"
```

Testing is intentionally deprioritized for now.

Do not keep pushing tests after every feature.

Do not overengineer:

```text
no microservices
no generic provider framework
no Kafka
no Redis without a real requirement
no distributed locking
no complex RBAC
```

---

# 2. Product / project

Project:

```text
FUT Shadow
```

It has:

```text
browser extension/client
+
Java backend/API
```

The backend provides:

```text
authentication
sessions
refresh
licensing
billing
later bootstrap/config/release/device functionality
```

Critical performance constraint:

```text
backend must NOT be in the EA:
search response
→ candidate decision
→ bid/buy
hot path
```

Trading latency-sensitive logic stays local.

---

# 3. Backend stack

Current direction:

```text
Java 21
Spring Boot 4.x
Spring Security 7.x
Spring Data JPA / Hibernate
PostgreSQL
Liquibase
Maven
Docker / Docker Compose
Testcontainers
```

HTTP outbound integration currently being studied/implemented with:

```text
Spring RestClient
Apache HttpClient 5 classic
```

Architecture style:

```text
modular monolith
package-by-domain
one Maven application
```

---

# 4. Package direction

Main packages:

```text
com.futshadow.api/
├── auth/
├── billing/
├── common/
│   └── web/
├── ea_persona/
├── license/
├── license_type/
├── license_template/
├── security/
│   ├── jwt/
│   ├── refresh_token/
│   ├── session/
│   └── token/
├── session/
├── user/
└── FutShadowApiApplication.java
```

Billing:

```text
billing/
├── BillingService.java
├── CheckoutController.java
├── BillingWebhookController.java
├── Payment.java
├── PaymentRepository.java
├── PaymentStatus.java
├── dto/
│   ├── CreateCheckoutRequest.java
│   └── CreateCheckoutResponse.java
└── paddle/
    ├── PaddleClient.java
    ├── PaddleClientConfiguration.java
    ├── PaddleProperties.java
    └── PaddleWebhookVerifier.java
```

The user's latest `PaddleHttpClientConfiguration` imports something from:

```text
com.futshadow.api.client.dto.HttpClientConfiguration
```

but that import was unused in the shown draft.

Do not assume a generic `clients/` abstraction is complete.

---

# 5. API routing

There is a custom `@ApiController` + MVC path-prefix setup.

Controllers define relative paths, while application endpoints get `/api`.

Example:

```java
@ApiController
@RequestMapping("/auth")
```

becomes:

```text
/api/auth/...
```

Actuator:

```text
/actuator/health
```

Spring Security matchers use actual external `/api/...` paths.

---

# 6. Auth status

Register/login works.

Email normalization:

```java
trim().toLowerCase(Locale.ROOT)
```

Passwords:

```text
BCrypt
```

Unknown email and wrong password use the same invalid-credentials behavior.

---

# 7. JWT

Spring Security OAuth2 Resource Server handles Bearer JWT validation.

Do NOT add a custom JWT filter.

Current access-token target:

```text
~15 minutes
```

The user temporarily used very short expiry during testing previously.

Claims:

```json
{
  "iss": "https://api.futshadow.com",
  "sub": "userUid",
  "sid": "sessionUid",
  "role": "USER|ADMIN",
  "iat": "...",
  "exp": "..."
}
```

JWT is signed, not encrypted.

Spring decoder validates:

```text
signature
issuer
timestamps/expiry
```

Role mapping:

```text
JWT role=ADMIN
→ ROLE_ADMIN
```

Method security:

```java
@EnableMethodSecurity
```

Admin methods:

```java
@PreAuthorize("hasRole('ADMIN')")
```

Expected:

```text
no/invalid JWT → 401
USER on ADMIN method → 403
ADMIN → method executes
```

Role changes can remain stale until access JWT expiry. Accepted for v1.

---

# 8. Sessions / refresh

Login creates a new Session.

Session fields:

```text
uid UUID
userUid UUID
userAgent nullable
ipAddress nullable
createdAt
expiresAt
revokedAt nullable
```

Target lifetime:

```text
~30 days
```

Refresh token is opaque random data.

Client gets:

```text
raw refresh token
```

DB gets:

```text
SHA-256 hash only
```

Rotation:

```text
old.usedAt
→ create replacement
→ old.replacedByUid = new UID
→ return new raw token
```

Refresh never outlives Session.

Logout:

```text
JWT.sid
→ revoke Session
→ revoke refresh tokens
```

Existing access JWT remains valid until its short expiry.

---

# 9. EA persona

Stable EA identifier chosen:

```text
personaId
```

DB type:

```text
BIGINT
```

Entity direction:

```text
uid
userUid
eaPersonaId
personaName
createdAt
```

Race hardening is deferred.

---

# 10. Licensing domain

Important boundary:

```text
Authentication != License
Payment != License
```

Licensing must remain provider-independent.

Tables:

```text
license_types
license_templates
licenses
user_license_claims
```

Claim policy:

```text
SINGLE_USE
REUSABLE
```

LicenseTemplate has absolute:

```text
validFrom
expiresAt
```

License active when:

```text
revokedAt == null
AND now >= template.validFrom
AND now < template.expiresAt
```

Do not persist redundant ACTIVE/EXPIRED state.

`user_license_claims` enforces historical SINGLE_USE consumption with composite key:

```text
(user_uid, license_type_uid)
```

For REUSABLE, do not create permanent claim row.

`LicenseService` owns issuance rules.

Manual and paid flows should reuse the same core issuance operation.

License issuer/source audit was discussed, then explicitly deferred.

Do not revive `LicenseIssueSource` unless the user asks to revisit audit design.

---

# 11. Billing provider decision

Provider selected:

```text
Paddle
```

Do not build generic multiple-provider interfaces yet.

Current product:

```text
License EA FC 27
~EUR 25
one-time payment
quantity 1
```

No subscriptions yet.

Paddle Sandbox is being used.

The user confirmed that a manual Sandbox checkout/transaction works.

---

# 12. Payment schema

Current DB model:

```text
payments
--------
uid UUID PK
user_uid UUID NOT NULL
provider VARCHAR(32) NOT NULL
external_transaction_id VARCHAR(128) UNIQUE NULL
license_template_uid UUID NOT NULL
status payment_status NOT NULL
created_at TIMESTAMPTZ NOT NULL
paid_at TIMESTAMPTZ NULL
```

Enum:

```text
PENDING
PAID
FAILED
REFUNDED
```

Important design correction made earlier:

```text
external_transaction_id MUST be nullable initially
```

because:

```text
create local Payment PENDING
→ obtain internal Payment.uid
→ call Paddle
→ Paddle returns txn_...
→ persist txn_...
```

PostgreSQL UNIQUE permits multiple NULL values, so several initial PENDING rows are okay.

---

# 13. Payment entity — latest agreed direction

The user implemented approximately:

```java
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID uid;

    @Column(name = "user_uid", nullable = false)
    private UUID userUid;

    @Column(name = "provider", length = 32, nullable = false)
    private String provider;

    @Column(
        name = "external_transaction_id",
        length = 128,
        unique = true
    )
    private String externalTransactionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "license_template_uid", nullable = false)
    private LicenseTemplate licenseTemplate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(
        name = "status",
        nullable = false,
        columnDefinition = "payment_status"
    )
    private PaymentStatus paymentStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    protected Payment() {}

    public Payment(
        UUID userUid,
        String provider,
        LicenseTemplate licenseTemplate
    ) {
        this.userUid = requireNonNull(userUid);
        this.provider = requireNonNull(provider);
        this.licenseTemplate = requireNonNull(licenseTemplate);
        this.paymentStatus = PaymentStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public void assignExternalTransactionId(String id) {
        if (this.externalTransactionId != null) {
            throw new IllegalStateException(
                "External transaction ID already assigned"
            );
        }

        this.externalTransactionId = requireNonNull(id);
    }

    public void markAsPaid() {
        if (paymentStatus == PaymentStatus.PAID) {
            return;
        }

        if (paymentStatus != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                "Only pending payments can be marked as paid"
            );
        }

        paymentStatus = PaymentStatus.PAID;
        paidAt = Instant.now();
    }
}
```

The user's shown version at one point omitted `requireNonNull` in `assignExternalTransactionId`; assistant recommended restoring it.

Avoid putting lazy `licenseTemplate` directly in `toString()`.

---

# 14. Checkout orchestration

This was clarified strongly because the user asked whether `createCheckout()` only creates the PENDING row.

Answer:

```text
NO
```

`BillingService.createCheckout(...)` is the whole server-side checkout setup use case:

```text
1. userUid from authenticated JWT.sub

2. receive supported internal product
   example EA_FC_27_LICENSE

3. resolve:
   internal LicenseTemplate
   configured Paddle pri_...

4. create local Payment(PENDING)

5. save Payment
   → now Payment.uid exists

6. PaddleClient.createTransaction(
       paymentUid,
       priceId
   )

7. send:
   custom_data.fut_shadow_payment_uid = Payment.uid

8. Paddle returns:
   txn_...
   checkout URL

9. payment.assignExternalTransactionId(txn_...)

10. persist/dirty-check

11. return:
    paymentUid
    checkoutUrl
```

It does NOT:

```text
mark Payment PAID
issue License
trust browser success redirect
process webhook
```

After successful createCheckout:

```text
status = PENDING
externalTransactionId = txn_...
paidAt = null
```

---

# 15. Paddle API interaction

Sandbox base:

```text
https://sandbox-api.paddle.com
```

Create transaction:

```http
POST /transactions
Authorization: Bearer <PADDLE_API_KEY>
Content-Type: application/json
Paddle-Version: 1
```

Conceptual body:

```json
{
  "items": [
    {
      "price_id": "pri_...",
      "quantity": 1
    }
  ],
  "custom_data": {
    "fut_shadow_payment_uid": "internal-payment-uuid"
  }
}
```

Useful response:

```text
data.id
→ txn_...

data.checkout.url
→ checkout URL
```

The extension/client sends an internal product code.

It must NOT choose arbitrary Paddle `pri_...`.

---

# 16. Paddle config

Direction:

```yaml
billing:
  paddle:
    base-url: https://sandbox-api.paddle.com
    api-key: ${PADDLE_API_KEY}
    webhook-secret: ${PADDLE_WEBHOOK_SECRET}
    ea-fc-27-price-id: ${PADDLE_EA_FC_27_PRICE_ID}
```

API key:

```text
backend only
secret
```

Paddle client-side token:

```text
Paddle.js only
safe for client-side use
```

Do not confuse them.

---

# 17. Frontend/payment page status

The user asked if a frontend was needed.

Decision:

```text
No full FE needed now.
```

A minimal static payment page is enough.

Earlier direction:

```text
src/main/resources/static/pay.html
```

with Paddle.js.

Paddle required HTTPS for the configured payment link in the user's setup.

Local HTTPS/mkcert was discussed.

The user later confirmed the Sandbox transaction works.

However, the exact final local certificate/application.yml implementation was not pasted back into chat.

Therefore:

```text
manual Paddle checkout works ✅
exact committed HTTPS implementation → ask/check project if relevant
```

Do not make them build React/Next/Vue just for Paddle.

---

# 18. Current HTTP client learning decision

Originally JDK `java.net.http.HttpClient` was discussed.

Then user said their work project uses Apache HttpClient and they want maximum control for learning.

Current decision:

```text
Spring RestClient
+
Apache HttpClient 5 classic
```

The point is to learn/control:

```text
connection pooling
per-route limits
total limits
timeouts
TTL
idle eviction
TLS/proxy later
retry semantics later
```

Spring `RestClient` remains the high-level API.

Apache is the underlying transport.

---

# 19. VERY IMPORTANT: current exact unfinished code

The user's latest code was:

```java
package com.futshadow.api.billing.paddle;

import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.util.Timeout;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class PaddleClientConfiguration {

    @Bean(name = "paddleExecutor", destroyMethod = "shutdown")
    public ExecutorService paddleExecutor() {
        return Executors.newFixedThreadPool(10);
    }

    @Bean(name = "paddleHttpClient")
    public HttpClient paddleHttpClient(
            final PaddleProperties properties
    ) {

        final ConnectionConfig connection =
                ConnectionConfig.custom()
                        .setConnectTimeout(Timeout.ofSeconds(5))
                        .setSocketTimeout(Timeout.ofSeconds(5))
                        .setTimeToLive(Timeout.ofSeconds(5))
                        .setIdleTimeout(Timeout.ofSeconds(5))
                        .build();

        final PoolingHttpClientConnectionManager connectionManager =
                PoolingHttpClientConnectionManagerBuilder.create()
                        .setDefaultConnectionConfig(connection)
                        .setMaxConnTotal(50)
                        .setMaxConnPerRoute(50)
                        .build();

        return HttpClientBuilder.create()
                .setConnectionManager(connectionManager)
                .evictExpiredConnections()
                .evictIdleConnections(Timeout.ofSeconds(30))
                .build();
    }

    @Bean(name = "paddleHttpClient")
    public RestClient paddleRestClient(
            @Qualifier("paddleHttpClient") final HttpClient httpClient
    ) {
        return RestClient.builder()
                .requestFactory(
                        new HttpComponentsClientHttpRequestFactory(httpClient)
                )
                .build();
    }
}
```

The user said:

```text
"Ainda vou melhorar codigo e ligar às properties, mas está bem assim?
Consigo ligar um custom executor na mesma ou como funciona?"
```

The previous assistant answer was cut off because the chat reached length limits.

The next chat should continue THIS exact review.

---

# 20. Review that must be continued

## A. Duplicate bean name

Current bug:

```java
@Bean(name = "paddleHttpClient")
HttpClient ...

@Bean(name = "paddleHttpClient")
RestClient ...
```

Second should be something like:

```text
paddleRestClient
```

Otherwise there is a bean-name collision.

---

## B. Custom executor

The `paddleExecutor` bean is currently unused.

More importantly, Apache **classic** HttpClient is synchronous/blocking.

Mental model:

```text
Tomcat/Spring request thread
        ↓
CheckoutController
        ↓
BillingService
        ↓
RestClient
        ↓
Apache classic HttpClient
        ↓
caller thread blocks waiting for Paddle
```

The connection pool is:

```text
a pool of reusable network connections
```

NOT:

```text
a pool of worker threads
```

You do not simply inject an arbitrary `ExecutorService` into classic HttpClient to make its requests use that executor.

For current Spring MVC + RestClient architecture:

```text
remove paddleExecutor
```

unless the user explicitly wants app-level offloading for a separate reason.

If they want true async HTTP later, discuss:

```text
CloseableHttpAsyncClient
PoolingAsyncClientConnectionManager
```

or a reactive/non-blocking client.

Do not accidentally tell them that classic HttpClient's pool is a thread pool.

---

## C. Return type

Recommend:

```java
CloseableHttpClient
```

rather than only:

```java
HttpClient
```

for the bean.

Lifecycle ownership is clearer.

A possible bean shape:

```java
@Bean(name = "paddleHttpClient", destroyMethod = "close")
CloseableHttpClient paddleHttpClient(...)
```

---

## D. Unused things

In shown code:

```text
PaddleProperties properties
RequestConfig import
HttpClientConfigurations import
ExecutorService imports
```

were unused.

Clean them unless the next implementation actually needs them.

---

## E. Timeouts

Current draft puts:

```text
connect connectionConfiguration = 5s
socket connectionConfiguration = 5s
TTL = 5s
idle connectionConfiguration = 5s
evict idle = 30s
```

Do not approve all those values blindly.

Teach these separately:

```text
connect connectionConfiguration
→ establish connection

connection-request connectionConfiguration
→ wait for free connection from pool

response connectionConfiguration
→ wait for response activity

socket connectionConfiguration
→ low-level socket inactivity

connection TTL
→ absolute maximum lifetime of pooled connection

idle eviction
→ close unused connection after inactivity
```

Use `RequestConfig` for request-level controls such as connection-request connectionConfiguration and response connectionConfiguration.

Use `ConnConfig` for connection-level controls such as connect/socket connectionConfiguration and TTL.

A 5-second TTL undermines pooling/reuse and is probably too short.

For learning/default values, something like:

```text
connect: 5s
connection-request: 2–5s
response: 10s
socket: around 10s if explicitly configured
TTL: several minutes
idle eviction: around 30s
```

is a more sensible discussion starting point.

Do not pretend these are final production SLOs.

---

## F. Pool limits

Current:

```text
max total = 50
max per route = 50
```

Not inherently invalid.

But with essentially one Paddle route, that route can consume all 50.

Given expected low volume, smaller limits are enough.

The educational point is:

```text
max total
→ all routes

max per route
→ one route/host
```

---

## G. TTL duration type

Apache examples use `TimeValue` for general duration concepts such as TTL and idle eviction.

Use `TimeoutConfiguration` for actual connectionConfiguration semantics.

Do not obsess over this if the exact current API accepts a subtype, but use semantically clear types.

---

## H. Retry strategy

Do NOT add automatic blind retries to Paddle `POST /transactions` yet.

Potential failure:

```text
request reaches Paddle
→ transaction created
→ response gets lost
→ automatic retry
→ duplicate Paddle transaction
```

Happy path first.

Then explicitly design retry/idempotency behavior.

---

# 21. Target transport structure

Recommended shape:

```java
@Configuration
public class PaddleClientConfiguration {

    @Bean(name = "paddleHttpClient", destroyMethod = "close")
    public CloseableHttpClient paddleHttpClient() {
        // connection manager
        // ConnectionConfig
        // RequestConfig
        // pool limits
        // idle/expired eviction
    }

    @Bean(name = "paddleRestClient")
    public RestClient paddleRestClient(
            @Qualifier("paddleHttpClient")
            final CloseableHttpClient httpClient,
            final PaddleProperties properties
    ) {
        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(
                    new HttpComponentsClientHttpRequestFactory(httpClient)
                )
                // default Paddle headers
                .build();
    }
}
```

Do not give the user a giant finished config unless they ask.

They prefer to implement it and have it reviewed.

---

# 22. Next class after configuration

After `PaddleHttpClientConfiguration` is clean:

```text
PaddleClient
```

Responsibility:

```text
createTransaction(paymentUid, priceId)
→ POST /transactions
→ return txn_... + checkout URL
```

Suggested return value:

```java
public record CreatedTransaction(
    String transactionId,
    String checkoutUrl
) {}
```

PaddleClient must NOT depend on:

```text
PaymentRepository
LicenseService
LicenseTemplateService
UserService
```

Those are orchestration/domain concerns.

---

# 23. Next after PaddleClient

Implement:

```text
BillingService.createCheckout(...)
```

Then:

```text
CheckoutController
```

Expected controller boundary:

```text
JWT.sub
→ userUid

request
→ internal product only

BillingService
→ creates checkout
```

Never accept user UID from request for self-purchase.

---

# 24. Webhook later

Do not jump to webhook until backend checkout creation works.

Then:

```text
POST /api/billing/paddle/webhook
```

Spring Security:

```java
.requestMatchers("/api/billing/paddle/webhook").permitAll()
```

But verify:

```text
Paddle-Signature
```

against raw request body before trusting/deserializing event.

First event only:

```text
transaction.completed
```

Need event idempotency because Paddle can redeliver.

Later table direction:

```text
billing_webhook_events
----------------------
external_event_id PK
provider
event_type
received_at
processed_at nullable
```

Then:

```text
verified transaction.completed
→ find Payment
→ mark PAID
→ LicenseService.issueLicense(...)
```

---

# 25. Transaction boundary nuance

Current simple planned flow:

```text
save Payment
→ remote Paddle HTTP call
→ update Payment txn_...
```

Earlier assistant noted that holding a DB transaction open across a remote HTTP call is not ideal.

For now, feature velocity wins.

Do not derail implementation with distributed transaction/outbox architecture.

Get sandbox backend checkout working first.

Revisit transaction boundaries only after the concrete flow exists.

---

# 26. Testing stance

Tests exist but are deprioritized.

Do not keep asking the user to write tests at every step.

Before production, important areas include:

```text
auth/security
refresh/session revocation
LicenseService rules
SINGLE_USE DB guarantee
Paddle invalid signature
webhook idempotency
payment → correct LicenseTemplate
browser redirect never issues license
```

---

# 27. Current TODO in exact order

```text
NOW

1. finish PaddleClientConfiguration
   - duplicate bean names
   - remove unused executor
   - CloseableHttpClient
   - proper connectionConfiguration categories
   - sensible TTL/idle values
   - properties/base URL/default headers

2. implement PaddleClient.createTransaction(...)

3. ensure PaymentRepository exists

4. implement BillingService.createCheckout(...)

5. implement POST /api/billing/checkout

6. test:
   local Payment PENDING
   → Paddle txn created
   → txn stored
   → checkout URL returned
   → browser can pay

THEN

7. webhook endpoint

8. Paddle signature verification

9. transaction.completed

10. event idempotency

11. Payment PAID

12. LicenseService
```

---

# 28. Things NOT to re-open without user request

```text
generic multi-payment-provider architecture
license issue-source/audit redesign
subscriptions
large frontend
complex device hardening
microservices
Kafka
Redis
complex RBAC
custom JWT filter
blind automatic retries
full async HTTP rewrite
```

---

# 29. Useful mental models to preserve

## Spring vs Apache

```text
RestClient
→ how application code expresses HTTP calls

Apache HttpClient
→ how transport/connections behave
```

## Pooling

```text
connection pool
!=
thread pool
```

## Checkout

```text
createCheckout
!=
markPaid
```

## Payment proof

```text
browser success redirect
!=
payment proof

verified Paddle webhook
=
payment proof
```

## Domains

```text
BillingService
→ was/what payment?

LicenseService
→ can/what entitlement?
```

---

# 30. The next assistant's first response

If the user resumes by showing the same `PaddleHttpClientConfiguration`, continue reviewing that code.

The most useful immediate answer should explain:

```text
- fix duplicate bean name
- remove custom executor for classic client
- explain caller-thread blocking vs connection pool
- recommend CloseableHttpClient
- split ConnectionConfig vs RequestConfig responsibilities
- point out 5s TTL is too aggressive
- then let the user revise it
```

Do not restart by explaining Paddle products or Payment schema unless asked.

That context is already settled.
