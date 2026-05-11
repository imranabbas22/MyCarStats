# Skill: Update Workflows
## Description
Creates or updates workflow slash-command files in .agents/workflows/ and announces every change to the user.

## Objective
Keep all workflow files accurate, versioned, and registered as working slash commands in Antigravity.

## Rules of Engagement
- Use the standard workflow template from agents.md.
- Increment version on every update (v1.0 → v1.1) with today's date.
- After saving, post: "📋 Workflow updated: / — "
- Never delete a workflow without explicit user confirmation.

## Input
New or changed workflow requirement.

## Output
.agents/workflows/.md

## Approval Gate
Show the workflow draft to the user and ask for confirmation before saving.

## Version
v1.0 — 2026-05-03