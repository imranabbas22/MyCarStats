# Skill: Build App
## Description
Builds a clean, production-ready application from an approved Technical Specification and Architecture document, saving all code to app_build/.

## Objective
Scaffold and implement the full application feature-by-feature, with inline comments and unit tests alongside each feature.

## Rules of Engagement
- Read Technical_Specification.md and Architecture.md before writing any code.
- Save ALL code to app_build/ only — nothing outside.
- Write unit tests for every feature in app_build/tests/.
- Run self-review checklist before handoff: imports resolve, no hardcoded secrets, async errors handled, linter passes, no debug noise.
- Never change the approved stack without re-approval.

## Input
production_artifacts/Technical_Specification.md
production_artifacts/Architecture.md

## Output
app_build/ (complete application source)

## Approval Gate
None — runs after architect approval. Flags blockers to user immediately.

## Version
v1.0 — 2026-05-03