# Denoise — Agent Rules, Skills & Architecture Kit

Drop the contents of this archive into the root of your `denoise` repository (`D:\denoise\`).

## What's Inside
- `AGENT_RULES.md` — Core guardrails, privacy boundaries, architecture constraints, and milestone workflow.
- `DESIGN_SYSTEM_FLEX.md` — Flexible UI/UX & theming guidelines (decoupled tokens so you can restyle the app anytime without rewriting screens).
- `skills/database-analytics.md` — Playbook for Room DB schema, migrations, and SQL `GROUP BY` analytics queries.
- `skills/classifier-engine.md` — Playbook for deterministic offline notification classification & Protected/Excluded rules.
- `skills/android-service-channels.md` — Playbook for `NotificationListenerService`, `was_opened` tracking, screen wake-up detection, and Settings deep-links.
- `skills/anonymized-export.md` — Playbook for opt-in, privacy-safe JSON metadata export.
- `templates/excluded_packages.json` — Pre-seeded default messaging/social exclusion list.
- `templates/manifest_checklist.md` — Security & permission verification checklist before every release.

## How to Use with Coding Agents
Point your IDE agent (Antigravity IDE, Kilo Code, Gemini CLI, OpenCode CLI, etc.) to `AGENT_RULES.md` as the primary system instruction, and reference the relevant file under `skills/` whenever implementing that layer.
