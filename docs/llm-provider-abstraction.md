# LLM Provider Abstraction

**Context:** architecture review against the requirement "the LLM must be
swappable without hardcoding a provider."

**What was already right:** application-level decoupling existed — three
ports (interfaces) for generation, match assessment, and profile
extraction, with the business logic depending only on those interfaces,
never on a concrete provider client.

**The actual problem:** depth, not the seam itself. Three separate adapter
classes each reimplemented, almost line-for-line, the same OpenAI-compatible
chat-completions protocol — retry with backoff, token-limit detection,
upstream error parsing, request/response envelope handling, usage tracking.
A bug in retry logic meant three fixes, not one.

**Decision:** consolidate the protocol into a single module. The three
adapters became thin wrappers (~40-60 lines each) that only deserialize
their specific response type and tag the operation for usage tracking —
all retry/error/parsing logic lives in one place now.

**Deliberately rejected:** adding a provider-selection interface/factory
*now*, with only one real provider in use. Principle applied: one concrete
adapter is a hypothetical seam; you need two real ones before an
abstraction is worth its cost. The existing ports already are that seam —
proven by the fact that test doubles already implement them.

**Practical result:** switching to any other OpenAI-compatible endpoint is
now a configuration change (base URL, model name, API key) — zero code.
Switching to a genuinely different protocol would mean writing one new
protocol module, not three.
