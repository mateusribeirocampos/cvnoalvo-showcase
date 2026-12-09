# LLM Generation Architecture

**Context:** the product promises a tailored CV in about a minute. That
requires a cache that's actually safe to reuse, a clean separation between
tailoring *rules* and the LLM *transport* client, and profile import kept
isolated from ordinary profile CRUD.

**Decision 1 — Generation fingerprint:** the cache key for a generation
includes every input that can change its output: user, base profile
version, a hash of the profile content, a hash of the job description,
target platform, prompt version, and model name. Prevents serving a stale
cached result after the user edits their profile, the prompt changes, or
the model is swapped.

**Decision 2 — Tailoring engine separate from the transport adapter:** the
component that decides *which* prompt version, *which* model, and *when* to
fall back to a stronger model is a distinct application-layer module from
the component that just sends HTTP requests and parses responses. The
transport adapter doesn't know or care about prompt strategy — it only
moves bytes and classifies provider errors. This split means a cheaper
model can be used for scoring/assessment while a stronger one is reserved
for the final generation, without entangling that choice with retry/error
handling logic.

**Decision 3 — Profile import isolated from profile CRUD:** parsing an
uploaded PDF/DOCX, extracting structured content, and normalizing it into
the profile schema lives in its own module, separate from the
create/list/update/delete service for profiles. The CRUD service stays
simple; file-format complexity doesn't leak into it.

**Why this separation matters in practice:** each of these three seams was
the point where a future change (new model, new prompt version, new
import source) would otherwise ripple into unrelated code.
