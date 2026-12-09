# Quota Policy Evolution

**Original design:** generation limits enforced at three layers — monthly,
daily, and hourly — to guard against abuse.

**What happened in practice:** daily/hourly throttles started blocking
legitimate paying users mid-session — someone tailoring several
applications in one sitting would hit an hourly cap and have to wait,
despite having plenty of monthly allowance left.

**Decision:** remove the daily/hourly throttle from the domain policy.
The only real gate is credit/allowance availability — a user can generate
as many times in a day as their plan or credit balance allows.

**Why this was safe to simplify:** per-generation cost is low enough that
even a user maxing out their entire monthly allowance in one day doesn't
create a meaningful abuse surface at this product's scale. If real abuse
ever shows up (e.g., a compromised account looping requests), the correct
fix is rate limiting at the edge (reverse proxy / CDN layer), not adding
business-logic throttles back in — those are different problems and
belong in different layers.

**Lesson documented for future reviewers:** don't re-introduce
daily/hourly throttles in domain logic just because "more limits feels
safer." The ADR exists specifically so this isn't re-litigated from
scratch every time someone proposes tightening quotas.
