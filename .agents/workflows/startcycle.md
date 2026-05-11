---
description: Start the full autonomous development pipeline from idea to deployed app.
---

When the user types `/startcycle `, run the full pipeline using `.agents/agents.md` and `.agents/skills/`.

## Execution Sequence

1. **@pm** [Gemini 3.1 Pro High] — Run `write-specs` skill with ``.
   *(Pause. Wait for explicit "✅ Approved" from user before continuing.)*

2. **@architect** [Claude Opus 4.6 Thinking] — Review spec. Produce Architecture.md.
   *(Pause. Wait for explicit "🏛️ Architecture Approved" before continuing.)*

3. **@engineer** [Gemini 3.1 Pro Low] — Run `build-app` skill from approved spec + architecture.

4. **@tester** [Claude Sonnet 4.6 Thinking] — Run `test-and-verify` skill on app_build/.

5. **@qa** [Claude Sonnet 4.6 Thinking] — Run `debug-and-fix` skill. Fix all failing tests.

6. **@devops** [Gemini 3 Flash] — Install dependencies, start server, give user the local URL.

7. **@knowledge** [Gemini 3 Flash] — Update CHANGELOG.md, README.md, and all docs/.

## Outputs
- production_artifacts/Technical_Specification.md
- production_artifacts/Architecture.md
- production_artifacts/QA_Report.md
- production_artifacts/Test_Coverage_Report.md
- app_build/ (complete running application)
- docs/CHANGELOG.md (updated)

## Version
v1.0 — 2026-05-03