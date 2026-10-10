# TODO — Current Work

## Right now: finish `PaddleHttpClientConfiguration`

```text
[ ] `paddleHttpClient` bean = Apache `CloseableHttpClient`
[ ] `paddleRestClient` bean = Spring `RestClient`
[ ] remove duplicate bean name
[ ] remove unused `paddleExecutor`
[ ] remove unused imports/parameters
[ ] configure connection pool
[ ] configure connect connectionConfiguration
[ ] configure connection-request connectionConfiguration
[ ] configure response connectionConfiguration
[ ] decide socket connectionConfiguration
[ ] use a sensible connection TTL (minutes, not 5s)
[ ] idle/expired connection eviction
[ ] wire `PaddleProperties.baseUrl`
[ ] wire backend Paddle Authorization header
[ ] wire `Paddle-Version: 1`
```

Mental model:

```text
RestClient
→ synchronous API

Apache classic HttpClient
→ synchronous/blocking transport

PoolingHttpClientConnectionManager
→ network connection pool
→ NOT a worker-thread pool

custom ExecutorService
→ not automatically used by classic HttpClient
```

## Next: `PaddleClient`

```text
[ ] create request DTO/record
[ ] items[0].price_id
[ ] quantity = 1
[ ] custom_data.fut_shadow_payment_uid
[ ] POST /transactions
[ ] deserialize data.id
[ ] deserialize data.checkout.url
[ ] return small CreatedTransaction record
[ ] happy-path error handling for empty/invalid response
```

## Then: `BillingService.createCheckout(...)`

```text
[ ] authenticated userUid from JWT.sub
[ ] resolve internal product
[ ] resolve LicenseTemplate
[ ] resolve configured Paddle price ID
[ ] create Payment(PENDING)
[ ] save Payment
[ ] call PaddleClient
[ ] assign txn_...
[ ] persist update
[ ] return paymentUid + checkoutUrl
```

It does NOT:

```text
mark PAID
issue License
trust browser success
process webhook
```

## Then: webhook

```text
[ ] /api/billing/paddle/webhook
[ ] Paddle-Signature verification against raw body
[ ] transaction.completed only
[ ] event idempotency
[ ] Payment.markAsPaid()
[ ] LicenseService.issueLicense(...)
```

## Confirmed already

```text
[x] Paddle Sandbox account
[x] Product/price direction: License EA FC 27, one-time, ~EUR 25
[x] manual Sandbox checkout/transaction works
[x] Payment schema/entity direction
[x] Paddle selected as v1 provider
```

## Do not do yet

```text
generic multi-provider abstractions
blind POST retries
async HTTP just for complexity
subscriptions
large FE
license issuer/audit redesign
large testing pass
```
