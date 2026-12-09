# Architecture Overview

**Decision:** Monorepo (backend + frontend in one repository), layered
architecture, strict separation between presentation and business logic.

**Context:** MVP had to ship fast with a single developer, while staying
extensible enough to survive beyond the MVP.

**Stack:**
- Backend: Java 21, Spring Boot 4 (REST API)
- Frontend: Next.js (App Router), TypeScript
- Database: PostgreSQL (managed)
- Cache: Redis (managed)
- Object storage: S3-compatible
- LLM: OpenAI-compatible chat completions API

**Core rule:** the frontend only renders UI and calls the REST API. No
business logic, no direct database access, and no secret key ever reaches
the frontend.

**Why a monorepo:** unified product view, less friction between API and
frontend evolution, simpler CI/CD coordination at this stage. Trade-off:
deferred the decision to split repos until there's an actual reason to
(team growth, independent deploy cadence) rather than guessing upfront.

**What's intentionally omitted here:** exact hosting providers, VPS specs,
DNS/CDN topology, and deployment credentials — covered in the main
[README](../README.md#whats-intentionally-not-here).
