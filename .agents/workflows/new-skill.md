---
description: Create a new reusable skill file in .agents/skills/.
---

When the user types `/new-skill `, run the following:

## Execution Sequence

1. **@knowledge** [Gemini 3 Flash] — Run `create-skill` skill for ``.
   - Draft the SKILL.md using the standard template from agents.md.
   - Show the draft to the user and ask for confirmation.
   - On approval: save to .agents/skills//SKILL.md
   - Post: "📋 New skill created:  — "

## Outputs
- .agents/skills//SKILL.md

## Version
v1.0 — 2026-05-03