---
description: Run the full test suite and produce a coverage report.
---

When the user types `/test`, run the following:

## Execution Sequence

1. **@tester** [Claude Sonnet 4.6 Thinking] — Run `test-and-verify` skill on entire app_build/.
   - Run full test suite (show real terminal output).
   - Produce Test_Coverage_Report.md.
   - Alert user if coverage is below 80%.

2. If tests fail:
   - **@qa** [Claude Sonnet 4.6 Thinking] — Run `debug-and-fix` on failing tests.
   - Re-run until green.

## Outputs
- production_artifacts/Test_Coverage_Report.md
- production_artifacts/QA_Report.md (if bugs fixed)

## Version
v1.0 — 2026-05-03