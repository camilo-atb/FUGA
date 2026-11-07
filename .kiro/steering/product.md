# FUGA product steering

FUGA is a local, private Android app (Kotlin, Jetpack Compose) built for Kiroween 2026, category Frankenstein.

## Definition
FUGA detects when you are caught in an app and offers you a way back, without punishing you, to something you decided matters.

Chain: digital usage signal -> local rules engine -> voluntary invitation -> personal intention -> optional physical transition through NFC -> neutral local record.

## Vocabulary (use these words in code, strings and docs)
- **Intention**: something the person wants to get back to. A short free-text phrase (max 80 characters, max 5 active). No subtasks, dates or completion checkboxes.
- **Invitation**: a voluntary FUGA proposal shown as a notification. Never an obligation.
- **Space**: a physical place with an NFC tag, optionally linked to an Intention.
- **Arrival**: an NFC read that records proximity to a Space. It does not prove any activity.
- Retired as central concepts: mission, fulfilment/compliance, success/failure, obligation, penalty. Never use them in UI text, templates or the History.

## Hard rules
- FUGA is not a blocker, a task manager, a mission system or a judge of screen time. It never blocks apps.
- The InsightEngine is local and deterministic. It alone decides when an Invitation may exist, and it applies the limits first. AI never decides (RN8, RN9).
- No active Intention means no Invitation (D16).
- "Not now" is always available and valid. No streaks, points or badges.
- The main build has no INTERNET permission, no backend, no accounts. No raw usage events are persisted.
- Wording is neutral and positive in every shipped language (English main, Spanish second).

## Scope labels
MVP (mandatory), STRETCH (only if the core is stable), FUTURE (documented, not built). The authoritative list is in `.kiro/specs/fuga-mvp/product-brief.md` and `decisions.md`. Do not build FUTURE items or add AI.

## Source of truth
Specs live in `.kiro/specs/fuga-mvp/`: `requirements.md`, `design.md`, `tasks.md`, `decisions.md`, `poc-plan.md`, `product-brief.md`. Keep requirement IDs, decision IDs and component names stable. Open decisions are never closed without evidence or the owner's approval.
