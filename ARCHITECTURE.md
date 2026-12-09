# Architecture — Executive Summary

One-page overview. For the reasoning behind each decision, see
[`docs/`](./docs/README.md).

## What it is

CVnoAlvo tailors a user's CV to a specific job posting using an LLM,
constrained by backend validation that prevents the model from inventing
experience, skills, or metrics. Solo-built, live in production, real paying
users.

## Stack

| Layer | Choice |
|---|---|
| Backend | Java 21, Spring Boot 4 — REST API |
| Frontend | Next.js (App Router), TypeScript |
| Database | PostgreSQL (managed) |
| Cache | Redis (managed) |
| Object storage | S3-compatible |
| LLM | OpenAI-compatible chat completions API |
| Auth | OAuth2 Authorization Server + Resource Server, HttpOnly cookies |
| Payments | Stripe + Pix |

## High-level flow

```
Browser
  └── CDN / edge (WAF, DDoS protection)
        ├── Frontend (Next.js) — renders UI, calls the API, zero business logic
        └── Backend API (Spring Boot)
              ├── PostgreSQL — persistence
              ├── Redis — cache + rate-limit counters
              ├── S3-compatible storage — generated artifacts
              └── LLM provider — tailoring, scoring, extraction
```

**Hard boundary:** the frontend never touches the database, never holds a
secret key, and never makes the "is this safe to claim?" decision — that
logic lives entirely in the backend. See
[Anti-Hallucination Quality Gates](./docs/anti-hallucination-quality-gates.md).

## Why these decisions stand out

- **Anti-hallucination is architectural, not a prompt.** The guarantee that
  the model can't invent a job, skill, or metric is enforced in backend
  validation code — see [docs](./docs/anti-hallucination-quality-gates.md).
- **LLM provider is swappable by config, not code** — three thin adapters
  sit behind application ports; the transport protocol is consolidated in
  one module. See
  [LLM Provider Abstraction](./docs/llm-provider-abstraction.md).
- **Quality gates evolved with evidence, not guesses** — coverage rollout,
  quota policy, and structural-clone decisions were all revisited and
  changed once real usage data existed. See [`docs/`](./docs/README.md).

## What's deliberately not here

Infrastructure topology, hosting provider, exact deployment pipeline, and
any config that would help map the production system's attack surface.
See the main [README](./README.md#whats-intentionally-not-here).
