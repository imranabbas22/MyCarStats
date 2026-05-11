---
description: Run targeted QA and bug-fixing on a specific issue in app_build/.
---

When the user types `/debug `, run the following:

## Execution Sequence

1. **@qa** [Claude Sonnet 4.6 Thinking] — Run `debug-and-fix` skill focused on ``.
   - Reproduce the bug first.
   - Fix it.
   - Re-run full test suite to confirm no regressions.
   - If bug persists after 2 attempts, escalate: switch to **Claude Opus 4.6 Thinking**.

2. **@knowledge** [Gemini 3 Flash] — Update docs/CHANGELOG.md with bug and fix summary.

## Outputs
- production_artifacts/QA_Report.md (updated)
- docs/CHANGELOG.md (updated)

## Version
v1.0 — 2026-05-03