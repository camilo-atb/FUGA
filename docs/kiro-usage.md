# How Kiro was used

This page lists only what the repository can show. Paths point to the evidence. Numbers were read on 28 Nov 2026.

## Not used

No MCP server of the project, no custom agents, no Kiro powers and no Kiro Crew appear in the repository, so none is claimed.

## Spec-driven development

The feature spec `fuga-mvp` follows the requirements-first workflow (`.kiro/specs/fuga-mvp/.config.kiro` says `requirements-first`, type `feature`).

| File | Content |
|---|---|
| `.kiro/specs/fuga-mvp/product-brief.md` | Problem, thesis, Frankenstein rationale, scope labels (MVP, STRETCH, FUTURE) |
| `.kiro/specs/fuga-mvp/requirements.md` | Numbered requirements with acceptance criteria |
| `.kiro/specs/fuga-mvp/design.md` | Architecture, data model, correctness properties |
| `.kiro/specs/fuga-mvp/tasks.md` | Task list with requirement links and status lines |
| `.kiro/specs/fuga-mvp/decisions.md` | Decision log D1 to D31 and DD1 to DD7 |
| `.kiro/specs/fuga-mvp/poc-plan.md` | Proof-of-concept plan run on the device |

Work followed the task list. Most code commits carry the task or increment in the message (for example "Task 19.4: the Claro and Intention-protagonist Home (P0)", "B3 part 2: local History"), and `tasks.md` records status lines per task. The repository history has 77 commits at HEAD `a083bed` (`git log --oneline`).

## Task execution and sub-agents

Tasks were executed one at a time inside Kiro, with an orchestrating agent handing individual tasks to task-execution sub-agents. The repository does not record which agent wrote which commit. The only traces are the one-task-per-commit pattern and the status lines in `tasks.md`.

## Steering

Files in `.kiro/steering/`:

| File | What it enforces |
|---|---|
| `product.md` | Product definition, vocabulary (Intention, Invitation, Space, Arrival), hard rules (never blocks apps, no AI deciding, no INTERNET, "Not now" always valid, no streaks or points), scope labels |
| `technical-conventions.md` | Stack, `:domain` kept pure Kotlin, strings in resources, no logging of personal text, SHA-256 of NFC tokens, closed permission list, `.kiro` never ignored, testing approach |
| `visual-design.md` | The visual direction "El claro": palette, typography, surfaces, actions, motion, accessibility, phases P0 to P2 |
| `rato-spec.md` | Spec of the Stay ("Rato"): MVP scope (D32), what is FUTURE, History row format (three lines, D32-N7), tests and phases R1 to R3 |
| `submission.md` | Manual-inclusion notes for the Kiroween submission: deadline, deliverables, honesty rules |

## Hooks

Definitions are in `.kiro/hooks/`. Both are `PostFileSave` command hooks.

| Hook | Trigger match | What it does |
|---|---|---|
| `domain-tests.json` | Saving a `.kt` file under `domain/src/` | Runs `.kiro/hooks/scripts/run-domain-tests.ps1`: skips if there is no `gradlew.bat` or `domain` folder, skips if it ran in the last 20 seconds, falls back to the Android Studio JBR when `JAVA_HOME` is unset, then runs `gradlew.bat :domain:test`. |
| `privacy-check.json` | Saving `AndroidManifest.xml`, `.gradle` or `.gradle.kts` files, or `.kt`, `.java`, `.xml`, `.properties` files under `src/main/` | Runs `.kiro/hooks/scripts/check-privacy.ps1`: fails if a main manifest declares `INTERNET` (comments ignored), if main sources contain `http(s)` URLs outside an allowed host list, or if a file matches a secret pattern (API key shapes, private key header, key/password assignments). Paths with `online` in a folder name are excluded. |

## Property-based testing

`:domain` uses Kotest property testing (`kotest-property` 5.9.1 in `gradle/libs.versions.toml`), with generators in `domain/src/test/**/Gens.kt` and property tests such as `ArrivalLinkTest.kt`. The properties are named in `design.md`.

## PoCs on the device

Probe apps in `poc/` (`nfc-probe`, `notif-probe`, `service-probe`, `usage-probe`) and results in `poc/results`. The provisional outcomes are in `.kiro/specs/fuga-mvp/decisions.md` and `poc-plan.md`. They were run on one phone and close no decision.

## Device validation records

`docs/validation/` holds the written records of what was checked on the Motorola Edge 60 Fusion (Android 16), for example `step-b-detection-device.md`, `increment-f-device.md`, `increment-b3-arrival-device.md` and `p0-visual-device.md`. Each record separates verified from not verified. `docs/current-status.md` holds the newest state.

## Decision log practice

Open decisions are not closed without evidence or the owner's approval. D2, D10, D12 and D17 are still OPEN. Owner approvals are dated in `decisions.md` (for example D26 to D31 on 28 Nov 2026). Provisional values are marked `[PENDING: ID]` in the specs and are injected parameters in the code.

## Test counts

From the build results on disk (`domain/build/test-results/test` and `app/build/test-results/testDebugUnitTest`, last written 28 Nov 2026): `:domain` 286 tests and `:app` 801 tests, 0 failures, 0 errors, 0 skipped. These results may be older than HEAD. The newest figures and the lint result are in `docs/current-status.md`.
