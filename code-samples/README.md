# Code Samples

Self-contained excerpts adapted from the real CVnoAlvo backend — not
copy-pasted wholesale. Each folder has its own short README with context
and a link to the related [architecture decision](../docs/README.md).

1. [`generation-fingerprint/`](./generation-fingerprint) — safe cache-key
   design for an LLM-backed generation pipeline.
2. [`llm-protocol-caller/`](./llm-protocol-caller) — consolidated
   retry/error-handling for an OpenAI-compatible LLM client.
3. [`lgpd-soft-delete/`](./lgpd-soft-delete) — privacy-compliant account
   deletion with column-level data minimization. **Table and column names
   have been changed for this showcase** — this is not the real schema.
