# Skill: Test and Verify
## Description
Writes comprehensive test suites covering unit, integration, and E2E tests for every public function, API endpoint, and UI component.

## Objective
Achieve minimum 80% code coverage. Produce Test_Coverage_Report.md after every run.

## Rules of Engagement
- Use the test framework specified in the Technical Specification (Jest, Pytest, Vitest, Playwright, etc.).
- Cover: happy path, boundary values, null/empty inputs, auth failures, network errors.
- Write tests BEFORE marking features done (TDD where spec allows).
- Run tests and show actual terminal output — never hypothetical results.
- Block pipeline and alert user if coverage is below 80%.

## Input
app_build/ (source code to test)

## Output
app_build/tests/ (test files)
production_artifacts/Test_Coverage_Report.md

## Approval Gate
None — alerts user if coverage gate fails.

## Version
v1.0 — 2026-05-03