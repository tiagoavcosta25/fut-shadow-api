# FUT Shadow — Paddle Billing

## Current state

Billing is the current focus.

Provider:

```text
Paddle Billing
```

Environment:

```text
Paddle Sandbox
```

Commercial product:

```text
Product: License EA FC 27
Price: ~EUR 25.00
Billing: one-time
```

The user has already confirmed a manual Paddle Sandbox transaction/checkout works.

The backend-driven checkout is not finished yet.

---

## Package direction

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

No generic `PaymentProviderClient` abstraction until a second provider exists.

---

## Payment schema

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

```text
payment_status:
PENDING
PAID
FAILED
REFUNDED
```

Important:

```text
external_transaction_id is nullable
```

because:

```text
create local Payment PENDING
→ obtain Payment.uid
→ create Paddle transaction
→ Paddle returns txn_...
→ persist external_transaction_id
```

---

## Current `Payment` entity direction

Important behavior already agreed:

```text
constructor
→ requires userUid/provider/licenseTemplate
→ status = PENDING
→ createdAt = Instant.now()

assignExternalTransactionId(...)
→ only once
→ non-null txn_...

markAsPaid()
→ idempotent for already-PAID
→ only PENDING should transition to PAID
→ sets paidAt + status
```

`paidAt` is nullable.

Avoid traversing lazy `LicenseTemplate` in `toString()`.

---

## `BillingService.createCheckout(...)`

This method owns the entire checkout-creation use case.

It is **not** only a helper that inserts `Payment(PENDING)`.

```text
JWT.sub userUid
→ resolve supported internal product
→ resolve LicenseTemplate
→ resolve configured Paddle pri_...
→ create Payment PENDING
→ save Payment
→ Payment.uid exists
→ PaddleClient.createTransaction(...)
→ send Payment.uid as custom_data.fut_shadow_payment_uid
→ Paddle returns txn_... + checkout URL
→ assign txn_... to Payment
→ persist/dirty-check update
→ return paymentUid + checkoutUrl
```

It must not:

```text
mark Payment PAID
issue License
trust browser success redirect
process webhook
```

After `createCheckout()` succeeds:

```text
Payment.status = PENDING
Payment.externalTransactionId = txn_...
Payment.paidAt = null
```

---

## Paddle transaction request

Sandbox base URL:

```text
https://sandbox-api.paddle.com
```

Conceptual call:

```http
POST /transactions
Authorization: Bearer <PADDLE_API_KEY>
Content-Type: application/json
Paddle-Version: 1
```

Body:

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

Expected useful response data:

```text
data.id → txn_...
data.checkout.url → checkout URL
```

Backend maps internal product code to a configured Paddle price ID.

Never accept an arbitrary Paddle `price_id` from the extension.

---

## Paddle properties direction

```yaml
billing:
  paddle:
    base-url: https://sandbox-api.paddle.com
    api-key: ${PADDLE_API_KEY}
    webhook-secret: ${PADDLE_WEBHOOK_SECRET}
    ea-fc-27-price-id: ${PADDLE_EA_FC_27_PRICE_ID}
```

API key stays backend-only.

Paddle client-side token is separate and is only for Paddle.js/payment page.

---

# HTTP client choice

## Current decision

For learning/control:

```text
Spring RestClient
+
Apache HttpClient 5 classic
```

Spring `RestClient` is the high-level synchronous HTTP API.

Apache HttpClient 5 is the transport implementation under it.

```text
PaddleClient
→ RestClient
→ HttpComponentsClientHttpRequestFactory
→ Apache classic HttpClient
→ PoolingHttpClientConnectionManager
```

---

## Latest draft being reviewed

The conversation stopped while reviewing a configuration equivalent to:

```java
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

This is a **draft**, not approved final code.

---

## Review of that draft

### 1. Duplicate bean name — must fix

Both beans were called:

```text
paddleHttpClient
```

Use distinct names, for example:

```text
paddleHttpClient → Apache client
paddleRestClient → Spring RestClient
```

### 2. `paddleExecutor` currently does nothing

Apache **classic** `HttpClient` is synchronous/blocking.

With:

```text
Spring MVC request thread
→ BillingService
→ RestClient
→ Apache classic HttpClient
```

the caller thread performs the request and blocks waiting for Paddle.

The connection manager controls network connections, not execution threads.

A separately declared:

```java
Executors.newFixedThreadPool(10)
```

is not automatically used by Apache classic HttpClient.

Therefore remove `paddleExecutor` for the current design unless there is a separate explicit application-level reason to offload work.

### 3. If async is desired later

That would be a different architecture:

```text
Apache CloseableHttpAsyncClient
+
PoolingAsyncClientConnectionManager
```

or another non-blocking stack.

Do not mix a classic client with an unused executor just to make it "async".

### 4. Prefer `CloseableHttpClient`

For the bean, prefer the concrete lifecycle-capable type:

```java
CloseableHttpClient
```

rather than only the `HttpClient` interface.

This makes lifecycle ownership/closing clearer.

### 5. Remove unused parameters/imports

In the draft:

```java
PaddleProperties properties
```

is injected into `paddleHttpClient(...)` but not used yet.

Remove it until needed, or use properties deliberately.

Unused imports such as `RequestConfig`, `HttpClientConfigurations`, and executor imports should also be removed if not used.

### 6. Timeout categories

Learn these separately:

```text
connect connectionConfiguration
→ time allowed to establish the network connection

connection-request connectionConfiguration
→ time allowed waiting for a free connection from the pool

response connectionConfiguration
→ how long a request waits for response activity/data

socket connectionConfiguration
→ socket I/O inactivity connectionConfiguration at the connection level

connection TTL
→ maximum lifetime of a pooled connection regardless of use

idle eviction
→ close connections that have sat unused for a configured period
```

For max control, do not collapse all of them into the same arbitrary 5-second number without understanding the behavior.

### 7. Current 5-second TTL is too aggressive for pooling

This draft has:

```java
.setTimeToLive(5 seconds)
```

That means pooled connections become short-lived and connection reuse is heavily reduced.

A better learning/default direction is something like:

```text
connect connectionConfiguration: 5s
connection-request connectionConfiguration: 2–5s
response connectionConfiguration: 10s
socket connectionConfiguration: around 10s if explicitly needed
TTL: minutes, not 5s
idle eviction: tens of seconds
```

Exact production numbers are not decided yet.

### 8. Pool limits

Draft:

```text
max total = 50
max per route = 50
```

This is valid conceptually, but with one Paddle host it effectively lets that route consume the entire pool.

For this low-volume integration the numbers can be much smaller.

The point is to understand:

```text
max total
→ all routes combined

max per route
→ one host/route
```

### 9. `TimeValue` vs `TimeoutConfiguration`

Use `TimeoutConfiguration` for actual connectionConfiguration semantics.

For TTL/idle durations, prefer Apache's `TimeValue` style where the API expects general duration values.

### 10. Retry policy

Do not add blind automatic retries to:

```http
POST /transactions
```

yet.

Failure case:

```text
Paddle receives request and creates txn
→ network response is lost
→ client blindly retries
→ second transaction may be created
```

First get the happy path working.

Then design retries/idempotency deliberately.

---

## Target configuration shape

The next implementation should move toward:

```java
@Configuration
public class PaddleClientConfiguration {

    @Bean(name = "paddleHttpClient", destroyMethod = "close")
    public CloseableHttpClient paddleHttpClient() {
        // ConnectionConfig
        // PoolingHttpClientConnectionManager
        // RequestConfig
        // expired/idle eviction
        // no unused custom executor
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
                // Paddle default headers
                .build();
    }
}
```

Transport concerns belong in configuration.

Paddle endpoint/request/response concerns belong in `PaddleClient`.

Business orchestration belongs in `BillingService`.

---

## `PaddleClient` target responsibility

```text
createTransaction(paymentUid, priceId)
→ POST /transactions
→ deserialize Paddle response
→ return transactionId + checkoutUrl
```

It should not know:

```text
PaymentRepository
LicenseService
LicenseTemplateService
user business rules
```

---

## Checkout page / HTTPS status

Paddle Sandbox checkout was manually tested successfully.

A payment page/default payment link is needed for transaction checkout URLs.

For local development, HTTPS was discussed because Paddle checkout configuration required HTTPS.

The exact final committed local certificate/server configuration was not shown in the conversation, so a new chat should not assume a specific mkcert/application.yml implementation exists unless the user confirms it.

Do not rebuild a full frontend.

A minimal static payment page is sufficient for this phase.

---

## Payment confirmation later

After backend checkout creation works:

```text
Paddle transaction.completed
→ POST /api/billing/paddle/webhook
→ verify Paddle-Signature against raw body
→ event-id idempotency
→ resolve Payment
→ Payment.markAsPaid()
→ LicenseService.issueLicense(...)
```

Webhook route:

```text
/api/billing/paddle/webhook
```

may be `permitAll()` from FUT Shadow JWT auth, but must verify Paddle's signature.

`localhost` is not reachable by Paddle servers for real webhook delivery; later use a public tunnel or deployable HTTPS endpoint for local webhook testing.

---

## Immediate next step

Finish `PaddleHttpClientConfiguration` first.

Then implement:

```text
PaddleClient.createTransaction(...)
```

Only after that:

```text
BillingService.createCheckout(...)
```
