# LGPD-Compliant Soft Delete

Related decision: [Structural Clone Policy](../../docs/structural-clone-policy.md).

**Table and column names below are placeholders for this showcase — not the
real schema.** The pattern is real: when a user deletes their account, each
table gets its own minimization statement, because *which columns count as
personal data* is different per table and that's the one thing that must
stay explicit and auditable in a data-deletion path.

A structural-clone detector in CI flags these methods as "the same shape" —
same `UPDATE ... SET deleted_at = COALESCE(...) WHERE user_id = ? AND
deleted_at IS NULL` wrapper repeated five times. They were deliberately
**not** merged into one generic method. Building the `SET` clause
dynamically from a column list would:

- turn literal, greppable SQL into string-built SQL on a data-deletion path
  — exactly where "what does this delete?" needs to be answerable by
  reading the code, not by tracing a parameter;
- open an injection surface that doesn't exist today (every column list is
  a compile-time constant);
- still not unify cleanly — one table doesn't have an `updated_at` column,
  another has a different key.

Saving a few lines wasn't worth losing that auditability.
