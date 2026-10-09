# FUT Shadow — Curated Docs

This folder is intentionally small.

## Source-of-truth order

1. `ARCHITECTURE_HANDOFF.md`
   - overall backend architecture and current state
   - best file to give to a new AI/dev session

2. `BILLING_PADDLE.md`
   - current implementation focus
   - Paddle sandbox, checkout, Payment, webhook direction

3. `LICENSING.md`
   - licensing rules and boundary from billing

4. `ROADMAP.md`
   - current order of work

5. `TODO.md`
   - short day-to-day checklist

6. `TESTING.md`
   - kept for later; testing is currently deprioritized, not abandoned

## Intentionally not included

The following were considered redundant or stale and should not be kept as active docs:

```text
FUT_SHADOW_API_ARCHITECTURE_SUMMARY*
FUT_SHADOW_ADMIN_AUTHORIZATION*
FUT_SHADOW_BILLING_AND_LICENSE_GRANTS*
  except the curated BILLING_PADDLE.md
old *_UPDATED / *_CURRENT / *_FINAL duplicates
old NEXT_CHAT_HANDOFF files
old generic provider abstraction docs
old protection-architecture handoffs for the current billing milestone
old testing strategy/guide duplicates
```

Why:

```text
Architecture Summary
→ duplicates ARCHITECTURE_HANDOFF

Admin Authorization
→ already covered by ARCHITECTURE_HANDOFF

old billing docs
→ pre-Paddle or generic-provider direction is stale

multiple CURRENT/FINAL/UPDATED copies
→ version history belongs in Git, not parallel docs

protection docs
→ future/hardening work, not useful for the current Paddle milestone

extra testing docs
→ TESTING.md is enough for now
```

If an old document contains useful history, Git should preserve it. It should not remain an active source of truth beside these files.
