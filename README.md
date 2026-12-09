# CVnoAlvo — Showcase

**[🇧🇷 Versão em português](./README.pt-BR.md)**

> This is a curated showcase of [CVnoAlvo](https://cvnoalvo.com.br), a CV tailoring
> platform for the Brazilian job market, built and run in production by me.
> The production codebase and infrastructure repo are private for security
> reasons; this repo exists to share architecture, decisions, and selected
> code with recruiters and hiring teams.

## What CVnoAlvo does

CVnoAlvo tailors a user's CV to a specific job posting using an LLM —
rewriting, reordering, and summarizing real content, never inventing
experience, skills, or metrics the user doesn't have. The product walks the
user through building a reusable base profile, understanding what a job
posting actually requires, seeing an evidence-backed match score before
committing, and reviewing the final draft before export — live in
production, serving real paying users in the Brazilian job market.

## Stack

- **Backend:** Java 21, Spring Boot 4 (OAuth2 Authorization Server + Resource Server, JPA, Flyway)
- **Frontend:** Next.js (App Router), TypeScript
- **Data:** PostgreSQL (managed), Redis (managed)
- **Infra:** containerized, behind a CDN/WAF edge — see [note below](#whats-intentionally-not-here)
- **Observability:** metrics, structured logs, external uptime probes
- **Payments:** Stripe + Pix

See [`ARCHITECTURE.md`](./ARCHITECTURE.md) for the one-page overview with a
flow diagram.

## Architecture decisions

See [`docs/`](./docs) for 11 sanitized ADRs covering anti-hallucination
design, product flow, LLM architecture, quota policy, testing strategy, and
code-quality decisions.

## Code samples

See [`code-samples/`](./code-samples) for selected, self-contained excerpts
illustrating patterns used in the real codebase (not copy-pasted wholesale —
adapted to stand alone without the full project context).

## What's intentionally not here

Infra configs (`docker-compose`, reverse proxy rules, VPS details), secrets,
CI/CD pipeline internals, and anything that would help map the attack surface
of the live production system.
