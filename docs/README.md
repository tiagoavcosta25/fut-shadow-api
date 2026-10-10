# FUT Shadow — Current Documentation

This folder is the current source-of-truth set.

## Read order

1. `NEXT_CHAT_HANDOFF.md`
   - Give this file to a new ChatGPT/Codex/developer session.
   - It contains the project context, current code state, decisions, open questions, working style, and exact next step.

2. `ARCHITECTURE_HANDOFF.md`
   - Backend architecture and stable technical decisions.

3. `BILLING_PADDLE.md`
   - Current implementation focus: Paddle, Payment, checkout, Apache HttpClient 5, and later webhooks.

4. `LICENSING.md`
   - Licensing domain rules and the billing/licensing boundary.

5. `ROADMAP.md`
   - Current order of work.

6. `TODO.md`
   - Short working checklist.

7. `TESTING.md`
   - Testing reference for later. Tests are currently deprioritized for feature velocity.

## Important documentation rule

Do not keep several `*_UPDATED`, `*_CURRENT`, `*_FINAL`, or old handoff copies beside these files.

Use Git for history. These files should describe the current state only.

## Current implementation focus

```text
Paddle Sandbox checkout
→ Apache HttpClient 5 transport configuration
→ Spring RestClient
→ PaddleClient
→ BillingService.createCheckout(...)
→ local Payment PENDING
→ Paddle txn_...
→ checkout URL
```

The user has already confirmed that a manual Paddle Sandbox transaction/checkout works.

The current coding conversation stopped while reviewing `PaddleHttpClientConfiguration`.
