# Product Brief: FUGA

> Status: spec phase, 7 November 2026. Decisions D9, D18 (with limit ranges), D20, D23, D24, D25 (base palette and derived variants), the DD3 Arrival link window and A6 are closed. D2 holds initial targets to be validated by PoC-1 and PoC-2. D10, D12 and D7 are proposed and D17 is an initial hypothesis; DD1 to DD7 are provisionally approved. The official Kiroween 2026 rules have been read and verified (https://kiroween.devpost.com/rules, summary in `docs/verified-rules.md`). Deadline: 4 December 2026, 2:00 PM PT. No proof of concept (PoC-1 to PoC-11) has been executed: all are "Pending: not executed". There is no application code yet.

## 1. Definition

**FUGA.** *Return to what matters.*

> **FUGA detects when you are caught in an app and offers you a way back, without punishing you, to something you decided matters.**

FUGA is a local, private Android app. It detects a prolonged session in an app the person chose to observe and offers a discreet, voluntary invitation to return to a personal intention.

**Central chain:** digital usage signal → local rules engine → voluntary invitation → personal intention → optional physical transition through NFC → neutral local record.

FUGA is NOT a blocker, a task manager, a mission system, a mandatory productivity tool, an app that judges screen time, or an app that sends history to the cloud.

Short version: *FUGA does not compete for your attention. It helps you decide where to put it.*

## 2. Problem

A person notices they have been in an app for a while and does not know what to do with that moment. Nothing connects that time with what they said they wanted to do with their day. Existing tools measure time, block apps, or remind about tasks by calendar. None acts at the moment of automatic use, using the person's own reasons.

## 3. Audience

Android users who feel they use certain apps automatically and want to recover time or attention, without a tool controlling or judging them. For the demo: a person with an NFC phone (Motorola Edge 60 Fusion, Android 16, D8) and, optionally, an NFC tag in a physical place.

## 4. Value proposition

A discreet notice, at the right moment, that offers a way back to something the person chose. The person decides; "Not now" is a valid answer with no consequences.

## 5. Thesis

Automatic use is interrupted better by a reason the person chose, offered with respect, than by a block or a statistic. An optional physical anchor (NFC) turns an abstract intention into a concrete place.

The thesis is a product hypothesis. The MVP tests it; it does not prove it.

## 6. Main flow

1. **Observation.** The Monitor service reads `UsageEvents` and reconstructs the Session of an observed app, in memory only. Events from other apps are discarded.
2. **Opportunity.** The InsightEngine detects that the Session reaches the Threshold of that app. Initial targets (D2, to be validated by PoC-1 and PoC-2, not measured facts): a Session is continuous use of the same observed app; the default Threshold is 15 minutes, configurable from 5 to 120 minutes; leaving the app and returning within 30 seconds does not end the Session; turning the screen off ends the Session; Demo mode uses a separate 15-second Threshold that is valid only in Demo mode.
3. **Limits filter** (before anything is shown). The flow continues only if all hold:
   - FUGA is not paused and it is not quiet hours (default 22:00 to 08:00; duration configurable from 1 to 12 hours).
   - The daily cap has not been reached (default 3; configurable from 1 to 6).
   - No invitation was already made in this Session.
   - Spacing after consecutive Rejections is not active (three consecutive Rejections block new invitations until the next local day).
   - **There is at least one active Intention (D16).** If there is no active Intention, FUGA generates no invitation. The home screen explains that an Intention must be created to enable the personal experience. FUGA imposes no generic catalog and does not interrupt a person without a reason they chose.
4. **Selection.** The InsightEngine picks an Intention: the one associated with the app (D22) or, if there is none, it rotates across the active ones without repeating the last one offered. There are no associations to archived Intentions.
5. **Invitation.** One notification, with text from a local template. Examples: "You have been in Instagram for 45 minutes. Would you like to go back to 'Move my project forward'?"; "Your intention for this moment is 'read'. Would you like to pick it up again?". The channel is discreet (D17): no sound, no vibration, no reliance on heads-up; it stays in the shade.
6. **Decision.** The person responds: choose an Intention (options screen with up to three alternatives), "Later" (a fixed 60-minute pause; Pauses the Person chooses range from 15 to 240 minutes or until the end of the day), "Not now", or does not respond. "Not now" and an ignored invitation count as Rejections; "Later" and "Not delivered" do not.
7. **Optional transition.** If the chosen Intention has a Space: "When you arrive, bring the phone close to the tag." The Arrival is recorded when the tag is read. An Arrival within 60 minutes after the Person accepted an Invitation (counted from the acceptance response) is linked to that Invitation, the most recent accepted one if there are several. A later Arrival is an independent record. An Arrival is never presented as proof of activity.
8. **Neutral record.** A local record is saved with no judgment of success or failure. FUGA does not insist again on that Session.

## 7. Differentiation

| Category | What it does | How FUGA differs |
|---|---|---|
| Screen-time meters | Show how much was used | FUGA acts during the session and connects it with an intention |
| Blockers and timers | Prevent or limit access | FUGA blocks nothing (D3); it offers, it does not impose |
| Task managers | Remind by date | An Intention is a phrase, with no date, subtasks or checkbox |
| Habit apps | Streaks, points, goals | FUGA has no streaks or scores; it does not evaluate fulfilment |
| Moto Unplugged (manufacturer feature, V8) | Hides apps and notifications during a chosen session | Acts *before* opening apps and is exclusive to Motorola; FUGA acts *during* the session on any compatible Android |

## 8. Role of NFC

- **What it records:** that the phone was close to a tag associated with a Space (Arrival).
- **What it does not do:** it does not prove the person performed an activity or left the screen. It does not evaluate fulfilment.
- **Security:** tag content can be cloned; NFC is not a security mechanism.
- **Data:** a Space is a name plus the SHA-256 of the token written on the tag (D15), optionally linked to an Intention.
- **Optional:** without NFC or tags, FUGA works the same. It works offline.
- **Pending PoC-8 (critical):** NDEF write and read, read with the app closed (H12), several tags.

## 9. Role of the InsightEngine

A local, deterministic MVP component. It detects prolonged sessions, computes duration and Threshold, relates an observed app to an Intention, produces verifiable facts, and generates invitations from local templates. It uses no network and no AI. With the same inputs it produces the same output, and it is tested in isolation. It applies all limits before any selection or wording. It is the only component that decides when to invite (RN8).

It is exposed through the `InsightProvider` interface. The only active implementation is `RuleBasedInsightProvider`.

## 10. Frankenstein

**Category:** Frankenstein (D5, closed). The official rules describe it as a chimera of technologies in a single app, with seemingly incompatible elements. Stage One is pass/fail on whether the project reasonably fits the theme and uses Kiro. This brief claims no judging criterion beyond the verified rules.

**Thesis.** FUGA stitches together a potentially invasive digital signal, a human intention, a physical object and a private local architecture.

**Central tension.** Measure behavior without creating centralized surveillance; intervene without blocking; connect a digital moment with a physical transition; offer personalization without a backend; use future intelligence without letting a model decide about the person.

**Elements and roles.**

| # | Element | Role in FUGA |
|---|---|---|
| 1 | Android `UsageEvents` | The digital signal of the automatic moment |
| 2 | Local InsightEngine | Deterministic. Decides when an invitation may exist. Applies all limits. Uses no AI |
| 3 | Intentions | Give personal meaning. Defined by the person. No subtasks, dates or completion checkboxes |
| 4 | NFC | Connects the digital space with the physical world. Registers proximity. Does not prove activity or fulfilment |
| 5 | Privacy | No backend; no accounts; no `INTERNET` permission in the main build; no raw usage events persisted; SHA-256 of NFC tokens; backup exclusion; selective encryption of Intentions and Space names (STRETCH, priority) |

**Why the combination.** `UsageEvents` alone is a surveillance and statistics signal. NFC alone is a trigger without meaning. Intentions alone are a to-do list. A rules engine alone has no reason to act. Together they make a private, bounded, person-chosen nudge with a physical anchor. The architecture itself (no network, deterministic engine, limits first) is part of the product promise.

## 11. Future AI vision (FUTURE, D21 closed)

No AI is implemented in the MVP. Documented providers:

| Provider | Status |
|---|---|
| `RuleBasedInsightProvider` | MVP, implemented |
| `LocalAiInsightProvider` | FUTURE, if the device is compatible |
| `RemoteAiInsightProvider` | FUTURE, separate online opt-in build variant with `INTERNET` |

**AI could:** convert a vague Intention into a first action; summarize patterns; suggest better moments; adapt tone; generate reflections.

**AI must never decide:** when to intervene; which app to block; which Intention matters; whether the person wasted time; whether an action was fulfilled.

**Data restrictions.**
- It would receive only minimal context: the app, the duration, the selected Intention, the time band and the strictly necessary aggregates.
- It would not receive the full history automatically.
- It would act only after an explicit user action.

**Conditions:** optional and off by default; separated by the interface; no impact on offline operation; compatible with a local variant or with an online build (the latter with the `INTERNET` permission, distinct from the main build); subject to privacy, compatibility and quality tests. PoC-11 is research only on local-AI compatibility (V11, H13).

## 12. Scope: MVP, STRETCH, FUTURE

MVP = mandatory for the deliverable product. STRETCH = valuable, implemented only if the core is stable. FUTURE = documented, outside this delivery. Demo infrastructure = supporting material for the PoCs and the demo video; not a product feature.

| Label | Content |
|---|---|
| **MVP** | Observed apps with per-app Threshold; onboarding and permissions; Intentions (free text, maximum 80 characters, maximum 5 active, D19); foreground service session reconstruction; local InsightEngine and RuleBasedInsightProvider; invitation by notification and options screen (maximum 3 options); intervention limits (D18); Spaces and Arrival via NFC; neutral History with 90-day retention; Demo mode; offline operation; privacy baseline (private storage, backup exclusion, SHA-256 tokens, no sensitive logs); localization (English main, Spanish second, fallback to English) with externalized strings and a Settings language option; theme System (default), Light and Dark with the brand palette (D25) and accessible contrast; InsightProvider abstraction (RuleBased only); open-source license Apache-2.0 (D23) |
| **STRETCH** | Selective encryption of Intention text and Space names with Android Keystore (priority STRETCH); 7-day descriptive view (D20); "open associated app" button after accepting an Intention |
| **Demo infrastructure** | The own minimal neutral `:demo-feed` app (separate APK module, one screen with scrollable content), used as the observed app in the PoCs and the demo video (D24). It is not a product feature, it never affects the main app manifest, and it is built early with the PoC base project. |
| **FUTURE** | LocalAiInsightProvider; RemoteAiInsightProvider; smart pattern summaries; first-action suggestions; tone adaptation; learning of explicit preferences; discreet widget; focus mode; social or group experiences; wearables integration; Portuguese and French |
| Out of scope (not planned) | Backend, accounts, sync, launcher, app blocking, grayscale mode, step counting, QR, gamification, streaks, advanced statistics, machine learning, complex automatic recommendations, accessibility services, overlays, `fullScreenIntent`, SQLCipher for the whole database |

## 13. Success criteria (observable, no gamification)

Success is **not** that the person completes a physical action. It is measured with local counters that a test can check. They are not shown as a score or a goal.

| Measure | What is counted locally | How it is checked |
|---|---|---|
| Reliable delivery | Invitations published / invitations decided by the engine; "Not delivered" only if notifications are blocked | Instrumented test: after the decision, the notification appears in the shade within 2 s (target; PoC-7) |
| Explicit decision | Explicit responses (choose, "Later", "Not now") versus "ignored" | History records with the response field |
| Choice of an Intention | Invitations in which an Intention was chosen | Records with chosen Intention |
| Optional transition | Arrivals recorded over invitations that had a Space | Records with arrival |
| No invasive behavior | 0 invitations above the daily cap; 0 inside quiet hours or a pause; 0 second invitations in a Session; 0 consecutive repetitions of the same Intention; 0 invitations when there is no active Intention | Unit tests of the InsightEngine with generated inputs and review of the History |

"Not now" counts as an explicit decision and is as valid as choosing.

## 14. Localization and appearance (D9, D25)

- **Language.** Main app language: English. Second language: Spanish. Portuguese and French are outside the MVP (FUTURE).
- **Strings.** All strings are externalized from the start.
- **Fallback.** A system set to another language falls back to English.
- **Settings.** A language option with three choices: "Use system language" (default), English and Español. The localization task verifies technically how the locale is applied.
- **Brand palette (D25).** Taken from the owner's portfolio as the visual base: primary blue `#1773CF`; secondary purple `#9333EA`; success green `#10B981`; dark background `#0F172A`; light background `#F8FAFC`; dark text/slate `#1E293B`; deep accent `#312E81`. There is no free color picker in the MVP.
- **Contrast rule.** Normal text meets 4.5:1 and large text and graphics meet 3:1, in light and dark modes. Computed on 7 November 2026 (to be re-verified by the contrast unit test, which is authoritative): green `#10B981` on the light background is 2.42 and fails, so it is a status/accent or a fill with slate text (5.77), not normal text on light; on the dark background primary (3.73) and purple (3.32) fail as text, and deep accent `#312E81` is 1.56, so it is only a fill behind white text (11.42).
- **Derived variants (approved).** `#047857` (green text on light, 5.24), `#60A5FA` (blue text on dark, 7.02) and `#C084FC` (purple text on dark, 6.76). They are used only where needed for contrast. The WCAG contrast unit test is the final authority.
- **Theme.** System (default), Light and Dark. There is no free color picker.
- **Accessibility.** Contrast and accessibility respected (R14).
- **Documentation.** Main spec documents, steering and Kiro usage documentation are in English.

## 15. Privacy summary (D13)

- **MVP.** Android private storage; backup exclusion; SHA-256 of NFC tokens (D15); no Intentions or Space names in logs; no raw usage events persisted; no `INTERNET` permission in the main build; no accounts or backend.
- **STRETCH (priority).** Selective encryption of Intention text and Space names with Android Keystore.
- **Outside the MVP.** SQLCipher for the whole database.
- **Honest limits.** Room/SQLite does not encrypt by itself. Intentions are potentially sensitive data stored only on the device. Uninstalling or changing device loses Intentions, Spaces, History and settings. NFC tags can be cloned.

## 16. Documented extensions (none in this delivery)

| # | Extension | Label |
|---|---|---|
| 1 | Local AI compatible with the device | FUTURE |
| 2 | Online opt-in variant with the `INTERNET` permission | FUTURE |
| 3 | Smart pattern summaries | FUTURE |
| 4 | First-action suggestions | FUTURE |
| 5 | Tone adaptation of invitations | FUTURE |
| 6 | Learning of explicit preferences | FUTURE |
| 7 | Discreet widget | FUTURE |
| 8 | Focus mode | FUTURE |
| 9 | Social or group experiences | FUTURE |
| 10 | Wearables integration | FUTURE |

Launcher, grayscale and app blocking were evaluated and are outside the plan: they act before an app is opened, need special permissions or consents, and overlap with manufacturer features (V8, V9, V10).

## 17. Vocabulary

| Term | Meaning |
|---|---|
| Intention | Something the person wants to get back to or prioritize |
| Invitation | A FUGA proposal, always voluntary |
| Space | A physical place with an NFC tag, optionally associated with an Intention |
| Arrival | An NFC read that records proximity to a Space |

Retired as central concepts: mission, fulfilment or compliance, success or failure, obligation, penalty. They appear only in "Out of scope" notes and in the glossary of retired terms.

## 18. Main risks

| Risk | Mitigation / status |
|---|---|
| The foreground service may be terminated by the system or the manufacturer | "Detection stopped" state; no automatic restart promised (H5); PoC-4 (critical), PoC-5 |
| Detection latency and battery cost are unknown | PoC-2 (critical), PoC-3 (measured during the monitor increment) |
| `queryEvents` may not reconstruct Sessions reliably | PoC-1 (critical); coarse-detection fallback; blocking product risk |
| The discreet notification may not appear as heads-up | Not depended on (H10); D17 and PoC-7 (critical) |
| Invitation fatigue | Limits of D18; spacing after Rejections; no invitation without an Intention (D16) |
| Free-text Intentions are more sensitive than package names | D13: private storage, backup exclusion, no sensitive logs; encryption as STRETCH |
| NFC read with the app closed is not guaranteed | H12; PoC-8 (critical); Arrivals are optional |
| One test device (Android 16, API 36); minSdk 29 is the target but physically validated only on API 36 | Accepted and documented risk (D7, D8). Raise to API 33 only on real incompatibilities. FUGA does not claim API 29 compatibility without a specific test |
| A 15-second Demo Threshold needs a polling interval well below 15 seconds | PoC-2 decides; fallback: raise the Demo Threshold (D2) |
| Residual: third-party branding slipping into the demo video (D24 closed: own `:demo-feed` app) | Review notification text, app list and icons on screen before recording; see the demo recording checklist in `poc-plan.md` |
| Residual: GitHub not yet detecting the Apache-2.0 license (D23 closed; `LICENSE` exists) | Check the About section after the push and before submission |
| Repository is private and the remote is not yet connected or pushed | Steps 0.11 and 0.12 in `decisions.md`, subsection 1.2; make the repository public before delivery |
| Tight schedule for a solo participant | Trimmed baseline; STRETCH only if the core is stable; FUTURE documented, not built |

## 19. Status note

- Official rules verified (https://kiroween.devpost.com/rules). Colombia is not an excluded region. No prior work before 30 October 2026. Solo participant, registered, Kiro credits requested.
- **Deadline: 4 December 2026, 2:00 PM PT** (PST in December). Submission Period began 30 October 2026, 9:00 AM PT. There are no extensions.
- Pursued: Bonus Blog, Social Blitz, Best Demo, strong Kiro usage evidence, downloadable APK, public documented repository. Not pursued: Student Project, Startup Project, Ghost of Kiroween Past, Best Kiro Crew App.
- **All PoCs are pending: not executed.** Critical PoCs: PoC-1, PoC-2, PoC-4, PoC-7, PoC-8. Non-blocking, verified during implementation with documented fallbacks: PoC-3, PoC-5, PoC-6, PoC-9, PoC-10, PoC-11.
- Every numeric value that depends on a PoC or an open decision is marked `[PENDING: ID]` in `requirements.md`.
- License: Apache-2.0 (D23, closed). The unmodified `LICENSE` is at the repository root. The first commit was made on 7 November 2026 with the real date. The remote is connected and pushed in the following steps (0.11 and 0.12, pending until verified).
- Items still pending are listed at the end of `decisions.md` (section 9): D2 (validate the initial targets with PoC-1 and PoC-2), D10 (close after PoC-4), D12 (confirm with PoC-4 data), D17 final value (after PoC-7), D7 (physical validation only on API 36), reconfirmation of DD1 to DD7 after the critical PoCs, and D20 only if built.
- Owner actions: enable USB debugging on the Motorola and authorize the computer; inventory the NFC tags.

## 20. Repository

- **Remote:** https://github.com/camilo-atb/FUGA.git. The repository is private until delivery; the owner makes it public before submission.
- **Display name:** FUGA.
- **Tagline:** "Return to what matters."
- **Description:** "FUGA is a privacy-first Android app that detects prolonged use of selected apps and offers a voluntary transition back to a personal intention—entirely on-device, with optional NFC spaces and no backend."
- **Name:** `fuga-android` was requested, but the repository that exists is named `FUGA`. Renaming to `fuga-android` is optional (GitHub Settings > rename, then `git remote set-url origin <new-url>`).
- **To do:** set the GitHub About description and tagline, and put the tagline at the top of the README.
- **License:** Apache-2.0; GitHub must detect it.
