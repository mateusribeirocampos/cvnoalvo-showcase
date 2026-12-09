# Testing & Coverage Strategy

**Context:** a real automated test suite already existed on both backend
and frontend, but there was no formal coverage reporting, and a chunk of
the backend suite depends on containers that aren't always available
locally.

**Decision:** adopt coverage in two phases instead of jumping straight to
an enforced global threshold.

1. **Now:** generate coverage reports for both backend and frontend,
   visible in CI, but non-blocking.
2. **Later (post-beta):** add *selective* gates for specific high-risk
   areas instead of one global percentage — auth/session/CSRF, payments
   and webhook idempotency, quota/credits, generation and anti-hallucination
   logic, file upload/parsing, and privacy-related data deletion.

**Why not a global threshold from day one:** an early blanket percentage
tends to create noise or a false sense of safety — teams chase the number
instead of the risk. Coverage needs a baseline from real usage before a
threshold means anything.

**Criteria for turning a gate on:** only after the app has real beta usage,
there's a per-module coverage baseline, critical flows already have
representative tests, and the threshold is scoped to a risk area — never a
repository-wide percentage.

**Why this is worth showing:** it's a case of choosing a pragmatic,
staged rollout over a textbook "100% coverage or nothing" rule, with the
reasoning written down so it doesn't get re-argued later.
