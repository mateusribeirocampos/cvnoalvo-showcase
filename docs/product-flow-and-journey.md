# Product Flow & User Journey

**Decision:** treat "generate a tailored CV" as a multi-step journey, not
one opaque button. Each step is designed to reduce hallucination risk and
build user trust before the final output is produced.

```
1. Build a reusable base profile (upload PDF/DOCX or fill manually)
2. Diagnose the current CV (completeness, ATS readability, formatting issues)
3. Structure and review the target job posting (required vs. nice-to-have
   vs. corporate filler vs. noise)
4. Gap analysis — show explicitly what matches and what's missing
5. Match assessment — a persisted, evidence-backed score the user sees
   *before* approving generation (not a black-box number)
6. Explicit approval step — the user chooses to generate with that specific
   assessment
7. Final user review of the tailored draft
8. Export to an ATS-safe template
```

**Why gap analysis is a safety mechanism, not just a feature:** a missing
requirement goes into a visible "gap" list — it never silently becomes a
claim in the generated CV. This is the same anti-hallucination principle
from the [quality gates](./anti-hallucination-quality-gates.md) decision,
applied at the UX layer instead of only the backend.

**Why the base profile is treated as the core asset:** the product's value
compounds when a user doesn't start from zero for every job application —
one well-built profile powers every future tailored generation.

**Explicit trade-off:** this flow is longer than a single-button
competitor. Accepted cost: more UX states and backend complexity, in
exchange for lower factual-error risk and higher long-term trust.
