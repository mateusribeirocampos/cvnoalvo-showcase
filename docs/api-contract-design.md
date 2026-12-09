# API Contract Design

**Decision:** REST API with RFC 9457 ("Problem Details") error responses,
cookie-based auth for the browser client, JWT for protected endpoints.

**Shape of the auth flow (generalized):**
- Short-lived access token + longer-lived refresh token, both delivered as
  `HttpOnly` cookies — never readable from JavaScript.
- Mutable requests require a CSRF token echoed back in a header (standard
  double-submit pattern), since cookie auth alone doesn't protect against
  CSRF.
- Email verification uses a single-use, time-limited token; the backend only
  ever stores its hash, never the raw value.

**Error format — RFC 9457:**
```json
{
  "type": "https://example.com/errors/validation",
  "title": "Validation error",
  "status": 400,
  "detail": "Field 'jobDescription' must be at least 50 characters.",
  "instance": "/cv-generations"
}
```
Structured, machine-parsable errors instead of ad-hoc shapes per endpoint —
one error-handling path on the frontend instead of one per feature.

**Layering:**
```
Controller → Service → Repository
                ↓
         LLM Service / Storage Service / PDF Service
```

**Why this matters for a solo-built product:** consistent contracts let the
frontend and backend evolve independently without a shared "tribal
knowledge" of each endpoint's quirks — important when there's no team to
ask.
