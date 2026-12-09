# LLM Protocol Caller

Related decision: [LLM Provider Abstraction](../../docs/llm-provider-abstraction.md).

Three separate client classes used to reimplement the same
OpenAI-compatible chat-completions protocol — retry/backoff, token-limit
detection, error parsing, usage recording — almost line for line. This
class consolidates that protocol into one place; each real adapter becomes
a thin wrapper that only knows how to parse its own response shape.

A bug in retry logic, or a new failure mode from the provider, now gets
fixed once instead of three times.
