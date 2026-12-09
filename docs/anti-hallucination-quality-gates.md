# Anti-Hallucination Quality Gates

**Problem:** the biggest product risk isn't cost or scale — it's generating
a CV that invents a job, a date, or a skill the user never had. That breaks
trust instantly and can hurt the user in a real interview.

**Decision:** never trust the model alone. Generation goes through layered
validation instead of "ask the LLM once and ship the output":

```
base CV / user data
  → normalize to canonical JSON
  → model generates a tailored draft (constrained)
  → structural + semantic validation
  → diff of relevant changes
  → final user review
  → approval
  → PDF generation
```

**What the model is allowed to do:** reorder skills, rewrite bullets,
summarize, omit irrelevant content, mirror the job posting's language.

**What the model is never allowed to do:** invent a company, title, date,
certification, metric, or proficiency level that isn't backed by the user's
base profile.

**Automatic backend checks:** companies, titles, dates, and certifications
in the output must all trace back to the input; new skills without
supporting evidence get flagged; anything that reads like inflated
responsibility or an unsupported metric gets marked for review.

**A deliberate trade-off, made and documented:** letting a user manually
"attest" to having a skill does **not** override this validation. If a
self-declared skill has no evidence anywhere in the profile (no related
experience, project, or certification), it's excluded from the generated
CV — even though the user asked for it. The product's core promise (a CV
you can actually defend in an interview or ATS screen) was judged more
valuable than filling every gap the user wants filled. This was considered
and explicitly rejected once already.

**Why this is a genuine architecture decision, not just a prompt:** the
guarantee lives in backend validation code, not in prompt wording — a
prompt can be bypassed by model drift or a different provider; a backend
invariant can't.
