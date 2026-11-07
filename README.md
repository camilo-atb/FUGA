# FUGA

**Return to what matters.**


> FUGA detects when you are caught in an app and offers you a way back, without punishing you, to something you decided matters.

FUGA is a local, private Android app (Kotlin, Jetpack Compose). It notices a prolonged session in an app you chose to observe and offers a discreet, voluntary invitation to return to a personal intention. It is built with [Kiro](https://kiro.dev) for Kiroween 2026, category **Frankenstein**.

## Status

Specification phase (7 November 2026). The specs are written; the proof-of-concept phase has not started and there is no application code yet. Nothing described below is implemented until the tasks in `.kiro/specs/fuga-mvp/tasks.md` say so.

## How it is meant to work

digital usage signal -> local rules engine -> voluntary invitation -> personal intention -> optional physical transition through NFC -> neutral local record

- **Intention**: something you want to get back to (a short phrase you write).
- **Invitation**: a discreet notification that offers to return to one of your intentions. "Not now" is always a valid answer.
- **Space / Arrival**: an NFC tag in a physical place you link to an intention; reading it records that the phone was close. It does not prove any activity.
- A deterministic local engine decides when an invitation may exist and applies limits first (daily cap, quiet hours, pauses, spacing after rejections). No AI decides anything.

## What FUGA is not

Not a blocker, not a task manager, not a mission or points system, not a judge of your screen time, and it never sends your history anywhere. The main build has no INTERNET permission, no backend and no accounts.

## Project documents

All specification documents are in English under `.kiro/specs/fuga-mvp/`:

| File | Purpose |
|---|---|
| `product-brief.md` | Problem, thesis, Frankenstein rationale, scope |
| `requirements.md` | Requirements 1 to 17 with acceptance criteria |
| `design.md` | Architecture, data model, correctness properties |
| `tasks.md` | Implementation plan, repository and submission tasks |
| `decisions.md` | Decision log |
| `poc-plan.md` | Proof-of-concept plan |

Steering files are in `.kiro/steering/` and Kiro hooks in `.kiro/hooks/`. A summary of the official hackathon rules is in `docs/verified-rules.md`.

## Install

Not available yet. Build and install instructions will be added when the app exists.

## License

Apache License 2.0. See [LICENSE](LICENSE).
