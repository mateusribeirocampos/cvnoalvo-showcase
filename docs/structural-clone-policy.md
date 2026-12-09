# Structural Clone Policy

**Tooling:** a structural-clone detector runs in CI/pre-push, comparing
compiled bytecode shape — it catches duplicated *logic*, independent of
variable names or literals. That's the kind of duplication an AI coding
assistant tends to produce when it loses context: the same logic,
rewritten under a different name.

**What it found:** ~20+ groups of structural clones. Most were real
duplication and got merged into shared helpers. Two were **not** — same
shape, different substance — and this ADR documents why, so future
reviews (human or AI) don't re-propose the same refactor.

**Example of a rejected "fix":** three data-access adapters that look
identical in structure (`save`/`toDomain`) but operate on three unrelated
domain types with genuinely different field semantics. Unifying them would
require generics and an abstract base class — paying a readability cost in
exchange for saving a handful of lines, while the actual logic (the part
that matters) stays type-specific either way.

**Decision rule going forward — two tests before deduplicating:**
1. **Deletion test:** imagine deleting the shared abstraction. If the
   complexity reappears, duplicated, at every call site, the abstraction
   earned its place. If what reappears is just boilerplate and the real
   logic was always type-specific, the abstraction had no substance.
2. **Readability cost:** the unified version must be easier to read and
   change than the duplicates. In sensitive code paths (security, data
   deletion for privacy compliance), explicit literal code often beats a
   clever generic — being able to answer "what does this delete?" by
   reading the function matters more than line count.

**Why this is worth tracking at all:** a couple of clone groups documented
here were later re-evaluated against the same two tests, found to be real
duplication after all (not just shape), and merged — the criteria cut both
ways, it's not a blanket "never touch this."
