# Concurrent Worker Tuning

**Problem:** CV generation is async (submit → `202 Accepted` → background
worker processes it) and the worker started single-threaded. With several
users submitting at once, the last one in the queue waited an unacceptable
amount of time.

**Decision:** move to a small, fixed-size thread pool for the generation
worker, sized against two constraints simultaneously:

1. **Upstream API rate limits** — the LLM provider's request-per-minute
   cap for the account tier in use.
2. **User-perceived wait time** — worst case, how long the last person in a
   simultaneous burst waits for their generation to start.

The chosen pool size kept usage at a small single-digit percentage of the
provider's rate limit headroom — far from needing a higher paid tier — while
cutting worst-case wait time by roughly 4x.

**Why this is tunable without a redeploy:** thread count lives in
configuration, not code — capacity can be adjusted as load grows without
touching the generation logic itself.

**What didn't change:** the business rules around how many generations a
plan includes (see [quota policy](./quota-policy-evolution.md)) — this
decision is purely about *throughput*, not about *entitlement*.
