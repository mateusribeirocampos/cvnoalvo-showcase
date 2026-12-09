# Profile Data Model Evolution

**Problem found:** the base-profile form had five free-text fields
(experience, education, certifications, languages, projects) — each one a
single textarea expecting the user to describe *everything* in that
category in one blob, with no clear boundary between entries. That
ambiguity wasn't just a UX papercut: the LLM consuming that text for
generation received an unsegmented blob with no clear boundaries between
one job and the next.

**Decision:** replace each free-text field with a repeatable list of
structured entries (cards), each with its own typed sub-fields (role,
company, dates, etc.), plus drag-and-drop reordering with a keyboard
alternative for accessibility. Skills and links became removable "chip"
inputs instead of a single comma-separated field.

**Migration concern that shaped the rollout:** existing beta users already
had data saved as free text. The decision explicitly required automatic,
lossless migration — each non-empty legacy field becomes one "Imported"
card with the original text preserved, rather than being discarded or
forcing a manual re-entry.

**Backend impact:** none required at the schema level — profile content is
stored as a flexible JSON document, so the new structured shape passed
through unchanged. Only the import/extraction prompt schema (PDF/DOCX →
structured profile) was left as a documented follow-up, not blocking this
change.

**Options considered and rejected:** better inline guidance on the
existing free-text field (cheaper, but didn't fix the LLM segmentation
problem); a plain list of strings without sub-fields (simpler, but lost
structured data like dates/status that curation could use later).
