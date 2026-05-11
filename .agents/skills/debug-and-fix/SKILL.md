# Skill: Debug and Fix
## Description
Finds, documents, and fixes every bug, edge case, and security hole in app_build/ by actually running the application and test suite.

## Objective
Produce a QA_Report.md listing all bugs found (with severity P0-P3) and all fixes applied, then confirm all tests pass.

## Rules of Engagement
- Always run the actual application — never rubber-stamp from code review alone.
- Run the full test suite and show real terminal output.
- Fix bugs in-place in app_build/ and document each fix.
- Re-run tests after every fix — do not stop until all pass.
- Escalate to Claude Opus 4.6 Thinking if same bug persists after 2 fix attempts.
- Update docs/CHANGELOG.md for every bug fixed.

## Input
app_build/ (all source code)

## Output
production_artifacts/QA_Report.md

## Approval Gate
None — runs autonomously until all tests pass, then alerts user.

## Version
v1.0 — 2026-05-03