# Generation Fingerprint

Related decision: [LLM Generation Architecture](../../docs/llm-generation-architecture.md).

The cache key for an async, LLM-backed generation must include every input
that can change the output — not just the obvious ones. Missing one (a
prompt version bump, a model swap, an approved assessment) means serving a
stale result to the user with no error and no warning.

`value()` composes a single deterministic string from all of them, hashing
the large/variable inputs (profile content, job description, approved
assessment) so the key stays a fixed, cache-friendly size regardless of
input length.
