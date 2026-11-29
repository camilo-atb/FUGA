# Requirements Document

## Introduction

**Definition:** FUGA detects when you are caught in an app and offers you a way back, without punishing you, to something you decided matters.

FUGA is a local, private Android app. It detects a prolonged Session in an Observed_App and offers, in a voluntary and discreet way, a return to an Intention the Person chose earlier. An optional physical anchor (NFC) records the Arrival at a Space linked to that Intention.

**Central chain:** digital usage signal → local rules engine → voluntary Invitation → personal Intention → optional physical transition through NFC → neutral local record.

**Status of this document (7 November 2026).** The official Kiroween 2026 rules have been read and verified (https://kiroween.devpost.com/rules, summary in `docs/verified-rules.md`). Eligibility and prior work are verified facts, not open items (see "Assumptions and verified facts"). PoC-1 and PoC-2 were run on 7 November 2026 on the reference device and their results are **provisional** (source: `poc/results/poc-1-usage-events.md` and `poc/results/poc-2-latency.md`; Motorola Edge 60 Fusion, Android 16 / API 36, single device, single OS build). The values they cover are marked `[PROVISIONAL: PoC-1/PoC-2]`. A provisional value is a measured or derived proposal, not an approved decision: D2 stays open, and every provisional value that depends on the battery cost of polling (PoC-3) or on foreground service survival, Doze and App Standby (PoC-4) is also marked as such. PoC-4 and PoC-7 also have provisional results (8 November 2026; sources `poc/results/poc-4-service-survival.md` and `poc/results/poc-7-notifications.md`; same device), marked `[PROVISIONAL: PoC-4]` and `[PROVISIONAL: PoC-7]`; they do not close D10, D12 or D17. PoC-6 was executed in part on 9 November 2026 with the real app and no service (provisional, `poc/results/poc-6-permissions.md`). PoC-8 was executed on 14 November 2026 with a disposable probe, not with FUGA (provisional, single device, phone case on; `poc/results/poc-8-nfc.md`); the values it covers are marked `[PROVISIONAL: PoC-8]` and it closes no decision. The other PoCs (PoC-3, PoC-5, PoC-9 to PoC-11) are "Pending: not executed"; every value that depends on them or on another open decision is marked `[PENDING: ID]`.

**Hackathon.** Kiroween 2026, category **Frankenstein** (D5, closed). Deadline: **4 December 2026, 2:00 PM PT** (PST in December). The Submission Period started on 30 October 2026, 9:00 AM PT, and all documented work was produced after it began.

**Frankenstein thesis (short).** FUGA stitches together a potentially invasive digital signal (Android `UsageEvents`), a human intention, a physical object (an NFC tag) and a private local architecture (no backend, no accounts, no `INTERNET` permission in the main build, deterministic engine). The signal alone is surveillance, NFC alone is a trigger without meaning, Intentions alone are a to-do list, and a rules engine alone has no reason to act. Together they form a private, bounded, person-chosen nudge with a physical anchor. The architecture is part of the product promise. This document claims no judging criterion beyond the verified rules; Stage One is pass/fail on whether the project reasonably fits the theme and uses Kiro.

### Hackathon constraints

| Constraint | Source / handling |
|---|---|
| Public GitHub repository with a detectable OSI-approved open-source license | D23 (Closed: Apache-2.0; `LICENSE` at the repository root). Repository: `https://github.com/camilo-atb/FUGA.git` (name FUGA; private until delivery, made public before delivery; renaming to `fuga-android` is optional). Display name: FUGA. Tagline: "Return to what matters." |
| `/.kiro` directory at the repository root, tracked and not in `.gitignore` | Repository tasks |
| Functional app, installable from a downloadable APK | D6 (GitHub Release) |
| Public YouTube demo video under 3 minutes, shown on the device, with no third-party trademarks and no copyrighted music | D24 (Closed: own, minimal, neutral demo app shown as the observed app; Demo infrastructure, not a product feature and not a requirement of FUGA; separate `:demo-feed` APK module that never affects the main app manifest) |
| All materials in English or with an English translation | D9 (Closed: main spec documents, steering, Kiro usage documentation and delivery documentation in English) |
| Write-up of how Kiro was used (only what is actually used) | `docs/kiro-usage.md` task |
| Maximum 3 people per team | Solo participant (team of 1) |

These are delivery constraints. They are tracked in `tasks.md` and are not acceptance criteria of the product.

### Product principles

- **Person in control:** every Invitation is voluntary. "Not now" is a valid response that never blocks anything and carries no judgment; it only counts toward Invitation spacing (RN11).
- **Low intrusion:** FUGA does not compete for attention. Intervention limits take priority over any other logic.
- **Privacy first:** usage data and Intentions never leave the device.
- **Offline, no accounts, no backend.**
- **No judgment:** no text or record of FUGA speaks of success, failure, fulfilment, guilt or penalty.
- **Local, deterministic rules engine (InsightEngine)** as the only component that decides when to invite.
- **No Invitation without a reason the person chose:** without an active Intention, FUGA generates no Invitation (D16, RN12).
- **Accessibility and diverse physical abilities.**

### Success measures

These are observable measures, not goals or scores. They are defined in Requirement 10 and in `product-brief.md`. Success is not completing a physical action.

| Measure | What is checked |
|---|---|
| Reliable delivery | Invitations published over Invitations decided by the engine |
| Explicit decision | Explicit responses versus "ignored" |
| Choice of an Intention | Invitations in which an Intention was chosen |
| Optional transition | Arrivals recorded over Invitations that had a Space |
| No invasive behavior | 0 Invitations above the daily cap; 0 inside quiet hours or a pause; 0 second Invitations in a Session; 0 consecutive repetitions of the same Intention; **0 Invitations when there is no active Intention** |

**Stack:** native Kotlin, Jetpack Compose, Room/SQLite, DataStore where sufficient, `UsageEvents`, foreground service, NotificationManager, NFC/NDEF (D1, closed).

### Scope

MVP = mandatory for the deliverable product. STRETCH = valuable, implemented only if the core is stable. FUTURE = documented, outside this delivery. Valuable ideas are not deleted because they are not MVP.

**MVP**

| Item | Requirements |
|---|---|
| Observed apps with a per-app Threshold | 1 |
| Onboarding and permissions | 2, 3 |
| Intentions (free text, maximum 80 visible characters, maximum 5 active) | 5 |
| Foreground service with Session reconstruction | 4 |
| Local InsightEngine and RuleBasedInsightProvider | 6, 16 |
| Invitation by notification and options screen (maximum 3 options) | 7 |
| Intervention limits | 8 |
| Spaces and Arrival via NFC | 9 |
| Neutral History with 90-day retention | 10 |
| Rato MVP: Arrival, start a Rato, active Rato, end the Rato, History (D32; v2 items FUTURE) | 18 |
| Demo mode | 11 |
| Offline operation | 12 |
| Privacy baseline (private storage, backup exclusion, SHA-256 tokens, no sensitive logs) | 13 |
| Accessibility | 14 |
| Platform compatibility | 15 |
| Localization (English main, Spanish second, English fallback for other system languages) with externalized strings and a Settings language option | 17 |
| Theme light, dark and system with the brand palette and accessible contrast | 17, 14.3 |
| InsightProvider abstraction (RuleBased only) | 16 |

**STRETCH**

| Item | Requirements |
|---|---|
| Selective encryption of Intention text and Space names with Android Keystore (priority STRETCH, D13) | 13.13 to 13.15 |
| 7-day descriptive view (D20; not built before the core is complete and stable) | 10.18 to 10.20 |
| Weekly reflection (D29; STRETCH, phase P2, off by default; not built now) | 10.21, 10.22 |
| "Open associated app" button after accepting an Intention | 7.8, 7.16 |

**Demo infrastructure** (not a product feature, not MVP and not STRETCH; not a requirement of FUGA)

| Item | Note |
|---|---|
| Own, minimal, neutral demo app (`:demo-feed`, one simple screen with scrollable content) used as the observed app for the PoCs and the video (D24, closed) | Separate APK module; tracked in `tasks.md` |

**FUTURE**

| Item | Note |
|---|---|
| LocalAiInsightProvider | If the device is compatible (PoC-11 is research only) |
| RemoteAiInsightProvider | Separate online opt-in build variant with `INTERNET` |
| Smart pattern summaries | |
| First-action suggestions | |
| Tone adaptation | |
| Learning of explicit preferences | |
| Discreet widget | |
| Focus mode | |
| Social or group experiences | |
| Wearables integration | |
| Portuguese and French | Strings are externalized from the start (17.1), so adding a language needs no structural change |

**Out of scope (not planned):** backend, accounts, sync, launcher, app blocking, grayscale mode, step counting, QR, gamification, streaks, advanced statistics, machine learning, complex automatic recommendations, accessibility services, overlays (`SYSTEM_ALERT_WINDOW`), `fullScreenIntent`, SQLCipher for the whole database, `INTERNET` in the main build, automatic cloud backups, transfer between devices, data export or import.

**Retired compared with the earlier versions (note only):** mandatory mission, NFC mission, alternative mission, fulfilment, activity verification, steps and QR (D4 closed as removed), `ACTIVITY_RECOGNITION` and `CAMERA` permissions, AI as a dependency, and the "neutral threshold notice" Invitation without an Intention (D16).

### Known facts and technical limits

The full classification (Verified / Hypothesis / Requires PoC) is in "Classification of technical claims". The limits that shape the requirements:

- `queryUsageStats` is aggregated and does not detect a Session in progress; `queryEvents` is used. There is no "app opened" callback, so polling is required. WorkManager (15-minute minimum) is too coarse (V6).
- Android 14+ requires declaring the foreground service type (V1, V2).
- Background activity launch restrictions prevent placing a screen over arbitrary apps (V6).
- NFC records proximity to an object; it does not prove the person did an activity. Tag content can be cloned.
- Session reconstruction from `UsageEvents` and detection latency have provisional results from PoC-1 and PoC-2 (single device; limitations in "Provisional measurement limitations"). Service survival (PoC-4) and notification behavior (PoC-7) have provisional results (see "Provisional measurement limitations"); battery cost and reboot resume are targets or hypotheses that PoC-3 and PoC-5 validate; those PoCs have not been executed. NFC writing and reading, including reads with the app closed, have provisional results from PoC-8 (14 November 2026, disposable probe, single device, phone case on, not FUGA's own flow; see 9.4 and 9.13).
- `queryEvents` retention is device-specific: about 9.6 days was observed on the reference device (PoC-1). FUGA promises no history depth beyond its own record (10.8).
- iOS (Family Controls) is not portable for detection.

## Glossary

- **FUGA**: the Android application described in this document.
- **Person**: whoever installs and uses FUGA.
- **Observed_App**: a third-party application the Person selected for observation.
- **Session**: a period of continuous use of the same Observed_App, reconstructed from `UsageEvents`. Provisional definition `[PROVISIONAL: PoC-1/PoC-2]` (D2 open): continuous foreground use of the same Observed_App. A leave whose gap is at most 30 000 ms continues the Session; a longer leave ends it at the leave timestamp; screen off ends it at the screen-off timestamp (4.13, 4.14).
- **Leave_Gap**: the timestamp of the return `ACTIVITY_RESUMED` of the Observed_App minus the timestamp of the leave event (`ACTIVITY_PAUSED` or `ACTIVITY_STOPPED` of the Observed_App, or `ACTIVITY_RESUMED` of another package, whichever came first).
- **Threshold**: duration of a Session from which the InsightEngine considers the Session prolonged. Defined per Observed_App. Provisional `[PROVISIONAL: PoC-1/PoC-2]` (D2 open): default 15 minutes, configurable from 5 to 120 minutes. The Demo_Mode Threshold is a separate value (11.1).
- **Event_Cursor**: the persisted timestamp of the last event processed from `queryEvents`.
- **Intention**: something the Person wants to get back to or prioritize; a free-text phrase of at most 80 visible characters (Unicode extended grapheme clusters, D19-N1), with no date, subtasks or checkbox. States: active or archived.
- **Invitation**: a voluntary FUGA proposal, shown by notification, to go back to an Intention. An Invitation exists only when at least one active Intention exists (D16).
- **Space**: a physical place linked to an NFC_Tag, with a name of 1 to 50 visible characters (Unicode extended grapheme clusters, D19-N2), optionally linked to one Intention. The Person creates, names and associates Spaces in FUGA. At most 5 Spaces exist at once (owner decision, 15 Nov 2026).
- **Arrival**: a read of the NFC_Tag of a Space that records proximity to that Space. It does not prove any activity was done. It is stored as its own record, optionally linked to an Invitation (DD3, 10.16).
- **Rato** (D32, owner-approved 28 Nov 2026; Spanish word kept as the domain name; the English interface label is "Stay", D32-N1 approved 28 Nov 2026): a period of time that the Person chooses to spend at a Space or with an Intention. It starts with an Arrival (when the Person chooses to start it) or by hand from Home, and ends with a button or with the same NFC_Tag. It records time only: it does not prove any activity, has no goal and is not a Session. A Rato that was not closed by the Person within 12 hours is closed by FUGA as "unclosed" (18.24). A Rato is NOT a **Session** (the usage period of an Observed_App defined above); the two never share a table, a type or a label. Requirement 18.
- **NFC_Tag**: an NDEF tag holding a random token. FUGA stores only its SHA-256 (D15, closed).
- **InsightEngine**: local, deterministic, network-free component that detects prolonged Sessions, computes duration and Threshold, relates an Observed_App to an Intention, produces Verifiable_Facts, applies the Intervention_Limits and generates Invitations from Templates. It uses no AI.
- **InsightProvider**: the interface through which the main flow obtains the content of an Invitation. **RuleBasedInsightProvider**: the MVP implementation, based on the InsightEngine. **LocalAiInsightProvider** and **RemoteAiInsightProvider**: future implementations, outside the MVP (D21, FUTURE).
- **Skip**: the InsightEngine result that means "no Invitation is generated". It carries a reason (for example `NO_ACTIVE_INTENTION`, or the limit that blocked) and the Verifiable_Facts of the evaluation. A Skip is returned in the result and is not persisted.
- **Template**: local text with placeholders (`<app>`, `<n>`, `<intention>`) that the InsightEngine fills in to write an Invitation. Templates and notification texts exist in each shipped language.
- **Text_Resource**: a per-language resource that holds user-visible text. There are two sets: the Android string resources of the `:app` module, and the Template files of the pure JVM `:domain` module, which are loaded from the module classpath through a template source interface defined by the domain. Both sets are Text_Resources; no user-visible text is hard-coded elsewhere.
- **Verifiable_Fact**: a datum derived from local events and configured rules that a test can check (for example, the Session duration or whether it reaches the Threshold).
- **Monitor_Service**: foreground service that polls `queryEvents` and delivers events to the InsightEngine.
- **Intervention_Limits**: the blocking filters that precede every Invitation, in evaluation order: pause, quiet hours, daily cap, Rejection spacing and one Invitation per Session (8.1). "No repetition of the last Intention" (8.9) and the D22 selection are selection rules, not blocks.
- **Rejection**: the response "not now" or an ignored Invitation. "Later", "not delivered" and "closed_no_intention" are not Rejections (D18, RN11).
- **Pause**: a period in which no Invitation is generated, stored as a single `pausedUntil` instant. It is activated by a Person-chosen pause (15 to 240 minutes or until the end of the day) or by the response "Later" (fixed at 60 minutes) (8.5). A longer Pause is never shortened.
- **Local_Day**: the interval from 00:00:00 (included) to 00:00:00 of the next day (excluded), in the device's current local time.
- **History**: local record, in a local database (Room over SQLite), of Invitations and their responses, plus Arrivals.
- **Demo_Mode**: mode with reduced Thresholds and, optionally, a separate, always visible and clearly marked limits profile (11.7).
- **Usage_Permission**: `PACKAGE_USAGE_STATS`. **Notification_Permission**: `POST_NOTIFICATIONS`. **Battery_Exemption**: voluntary exclusion from battery optimization.
- **Language_Setting**: the Settings option that selects the app language: English, Español or "Use system language".
- **Theme_Mode**: the Settings option that selects light, dark or system appearance.
- **Brand_Palette**: the four fixed Landscape token sets (17.8), each with 15 explicit color roles in light and dark modes. The token tables and the `ContrastTest` of the design are authoritative (note after Requirement 17). The earlier portfolio palette (D25) is superseded by D26 and kept only as history in `decisions.md`.
- **Landscape_Setting**: the Settings option that selects one of the four Landscapes (Bosque, the default, Mar, Páramo or Atardecer). It is independent of Theme_Mode and changes colors only (17.15, D28).
- **PoC**: proof of concept that conditions requirements. PoC-1 and PoC-2 have provisional results; the others have not been executed.
- **Provisional (`[PROVISIONAL: PoC-1/PoC-2]`)**: a value taken from the PoC-1 and PoC-2 results on the Motorola Edge 60 Fusion (API 36, single device). It is not an approved decision and does not close D2.
- **Retired terms:** mission, fulfilment, success/failure, obligation, penalty, "neutral threshold notice". They are not FUGA concepts and do not appear in the interface or the History.

## Actors

| Actor | Description |
|---|---|
| Person | Configures FUGA, defines Intentions, receives Invitations and responds to them. |
| Android system | Provides `UsageEvents`, notifications, NFC, permission management and battery management. |
| NFC_Tag | Passive physical object that marks a Space. |

## Use cases

| ID | Use case |
|---|---|
| CU1 | Choose Observed_Apps and set their Threshold |
| CU2 | Complete onboarding and grant permissions |
| CU3 | Manage Intentions |
| CU4 | Detect a prolonged Session and receive an Invitation |
| CU5 | Respond to an Invitation |
| CU6 | Register a Space |
| CU7 | Record an Arrival |
| CU8 | Configure intervention limits and pause FUGA |
| CU9 | Review the History |
| CU10 | Use the Demo_Mode |
| CU11 | Choose language and appearance |

## Requirements

### Requirement 1: Observed apps and per-app Threshold (CU1)

**Scope:** MVP

**User Story:** As a Person, I want to choose which apps are observed and how long in a row is "a lot" for each, so that I control what is watched and when.

#### Acceptance Criteria

1. WHEN the Person opens the app selection screen, THE FUGA SHALL list the installed apps with a launcher, obtained through a `<queries>` declaration (D11; if PoC-9 shows missing apps, D11 escalates), showing the name and icon of each, sorted alphabetically by name, with its selected or not selected state.
2. WHEN the Person selects or deselects an app, THE FUGA SHALL save the selection locally in less than 1 s and reflect the new state in the list. Deselecting an app SHALL stop observing it and SHALL keep its Threshold, preferred Intention, name and package; selecting it again SHALL restore them. A deselected app is not an Observed_App for any purpose (monitoring, Sessions, counts, Home).
   - *Implementation note (B2 decisions, 20-21 Nov 2026; closes B2-H2):* the row stays with `observed_app.observed = 0` (Room migration 5 to 6; existing rows are observed). A Threshold or preferred Intention can only be changed on an observed app. Nothing is deleted silently. Implemented and covered by JVM tests; NOT verified on the device.
3. IF saving the selection fails, THEN THE FUGA SHALL keep the last correctly saved selection, restore the previous state of the app in the list and show an error message that says the selection could not be saved.
4. WHEN the app or the device restarts, THE FUGA SHALL restore exactly the last saved selection, without adding or losing any Observed_App.
5. WHILE no Observed_App is selected, THE Monitor_Service SHALL remain without evaluating Sessions. A deselected app that keeps its configuration (criterion 2) does not count as selected.
6. WHEN an Observed_App is selected, THE FUGA SHALL assign it a default Threshold of 15 minutes and let the Person change it within a range of 5 to 120 minutes `[PROVISIONAL: PoC-1/PoC-2]` (D2 open; the 15-minute default also depends on PoC-3 and PoC-4 for the polling it implies).
7. IF the Person enters a Threshold outside the allowed range, THEN THE FUGA SHALL keep the previous Threshold and show a message that states the allowed range (5 to 120 minutes).
8. WHERE at least one active Intention exists, THE FUGA SHALL let the Person associate one optional preferred active Intention with each Observed_App (D22), and SHALL let the Person remove that association at any time. THE FUGA SHALL not allow an association with an archived Intention.
9. WHEN an Observed_App is uninstalled, THE FUGA SHALL remove it from the saved selection and from the list within a time [PENDING: PoC-9], keeping the rest of the selection unchanged. An uninstalled app is removed with its row, because there is nothing left to restore (the removal itself is not built yet).
10. WHEN an Intention associated with an Observed_App is archived or deleted, THE FUGA SHALL remove that association and keep the Threshold of the Observed_App. This also applies to a deselected app that keeps its configuration.
11. IF no installed app has a launcher, THEN THE FUGA SHALL show the empty list with a message that says there are no apps available to select.

### Requirement 2: Onboarding and permissions (CU2)

**Scope:** MVP

**User Story:** As a Person, I want to understand what each permission is for before granting it and to leave steps for later, so that I decide with information and without pressure.

#### Acceptance Criteria

1. WHEN the Person opens FUGA for the first time, THE FUGA SHALL show an onboarding that explains the purpose of FUGA and, on a separate screen per permission, the reason for the Usage_Permission, the Notification_Permission and the Battery_Exemption before requesting each one.
2. THE FUGA SHALL request the Usage_Permission, the Notification_Permission and the Battery_Exemption one at a time, one request at once, after its explanation has been shown on screen.
3. WHEN the Person grants or denies a permission, THE FUGA SHALL show within 1 s the updated state of that permission with one of the values "granted" or "not granted".
4. THE FUGA SHALL let the Person review the state and retry the grant of each permission from Settings at any time, with no retry limit imposed by FUGA.
5. WHEN the onboarding reaches the step "What would you like to get back?", THE FUGA SHALL offer to create an Intention and a visible action to skip the step.
6. WHEN the Person skips the step "What would you like to get back?", THE FUGA SHALL continue the onboarding without creating any Intention and without showing reproachful messages.
7. WHEN the Person leaves the onboarding without granting a permission, THE FUGA SHALL allow continuing with the functions that do not depend on that permission and indicate on each blocked function which permission is missing.
8. IF the Person closes or interrupts the onboarding before completing it, THEN THE FUGA SHALL keep the permission states already resolved and the Intentions already created, allow using the functions that do not depend on the pending steps, and offer to continue from the first unresolved step both when FUGA is opened again and from Settings, without blocking the rest of the app.
   - *Implementation note (28 Nov 2026, owner approval F1; criterion unchanged):* closing the app in the middle of the onboarding still resumes it at the first unresolved step. Choosing "Configure later" is stored locally (DataStore `onboarding_deferred`, default false): later launches go to Home without the onboarding, the stored results stay as they are, and Home (the "Continue setup" row with "N of M") and Settings (a "Continue setup" entry, shown only while steps are pending) reopen the onboarding at the first unresolved step. Implemented and covered by PC tests; NOT verified on the device.
9. IF the system cannot show the request dialog of a permission, THEN THE FUGA SHALL keep the permission as "not granted", show a notice that says the request could not be completed and offer to retry it from Settings. The wait time for the operating system response is [PENDING: PoC-6].
10. THE FUGA SHALL direct the Person to the system settings screen "Usage access" to grant the Usage_Permission (there is no runtime request dialog, H1) and check the permission state when the Person returns to the app.
11. WHEN the Person declines the Battery_Exemption, THE FUGA SHALL continue to work with detection active and all other functions available (D12). THE FUGA SHALL explain on screen what the Battery_Exemption is for before requesting it (2.1), and SHALL present it as voluntary and non-blocking: no function of FUGA depends on it. The exemption was not needed in the measured scenarios `[PROVISIONAL: PoC-4]` (D12 open).

### Requirement 3: States without permission (CU2)

**Scope:** MVP

**User Story:** As a Person, I want the app to tell me clearly what does not work if I do not grant a permission, so that I can fix it or continue without it.

#### Acceptance Criteria

1. IF the Usage_Permission is not granted, THEN THE FUGA SHALL not start detection, show on the home screen a text that says detection is inactive, and show an action that opens the system settings screen where the Usage_Permission is granted.
2. IF the Notification_Permission is not granted, THEN THE FUGA SHALL show on the home screen a notice, visible while the permission is not granted, with text that says Invitations cannot be delivered, and an action that opens the system settings screen where that permission is granted.
3. IF the Battery_Exemption is not granted, THEN THE FUGA SHALL keep detection active, show on the home screen a warning with text that says the system may stop detection, and show an action that opens the system exemption request (D12) or, if unavailable, the battery optimization list in Settings. The exemption is voluntary: it improves reliability, is not mandatory, is explained before it is requested (2.1) and, if the Person declines it, FUGA keeps working (2.11). D12 stays open; the PoC-4 data are provisional (single device, USB connected) and do not close it. The warning of this criterion SHALL NOT block or hide any other function.
4. IF a granted permission is revoked while the Monitor_Service is active, THEN THE FUGA SHALL detect the revocation within 60 s and show the state of criterion 1, 2 or 3 that applies within 5 s after detecting it. The values of 60 s and 5 s are targets [PENDING: PoC-6] for the case with the Monitor_Service, not guarantees. On the reference device, revoking the Notification_Permission terminated the process (in the foreground and in the background), while revoking the Usage_Permission did not `[PROVISIONAL: PoC-6]` (H6). When the process is terminated, the state is shown at the next app start. Without the Monitor_Service, the state is read when FUGA resumes (measured upper bound about 3.2 s including a cold start `[PROVISIONAL: PoC-6]`).
5. WHEN the Person grants again a revoked or not granted permission, THE FUGA SHALL remove the state or notice associated with that permission within 60 s (target [PENDING: PoC-6]).
6. IF the device has no NFC or NFC is turned off, THEN THE FUGA SHALL keep all functions that do not depend on Spaces and show on the Spaces screen a text that explains how to turn NFC on if the device has the hardware, or that the device does not support NFC if it does not.
7. WHILE no active Intention exists, THE FUGA SHALL show on the home screen a neutral text that explains that creating an Intention enables the personal experience, with an action to create one (D16).
8. THE FUGA SHALL distinguish battery optimization (the default state, compatible with detection in the measured runs) from the explicit "Restricted" background setting (stops detection, see 4.33) `[PROVISIONAL: PoC-4]`. WHERE the "Restricted" setting is detected, THE FUGA SHALL show a neutral explanation that this setting stops detection and an action that opens the app settings in Android Settings; the explanation SHALL NOT present the Battery_Exemption as the fix, and Invitations and other functions SHALL stay available as far as the system allows. The detection API is inferred and untested [PENDING: PoC-4] (D12 open).

### Requirement 4: Monitoring and Session detection (CU4)

**Scope:** MVP

**User Story:** As a Person, I want FUGA to detect when I have been in an observed app for a long time in a row, so that I receive an Invitation in time.

#### Acceptance Criteria

1. WHILE the Usage_Permission is granted and at least one Observed_App exists, THE Monitor_Service SHALL run as a foreground service with the service type declared as required by Android 14+ (`specialUse` `[PROVISIONAL: PoC-4]`, D10 open). THE service notification SHALL use minimum importance, accepted by the platform for `specialUse` in the measured runs, and neutral text (D17 open; `[PROVISIONAL: PoC-7]`). No `specialUse` time limit was observed in 35 minutes of continuous run; the official documentation lists time limits only for `dataSync`, `mediaProcessing` and `shortService` (inferred, not tested for `specialUse`), so THE Monitor_Service SHALL implement a defensive `onTimeout` handler `[PROVISIONAL: PoC-4]`.
2. THE Monitor_Service SHALL reconstruct Sessions exclusively from `queryEvents` events; `queryUsageStats` is excluded from detecting Sessions in progress (V6).
3. WHILE the Monitor_Service is running, THE Monitor_Service SHALL poll events at an interval of 10 s in normal mode and 1 s in Demo_Mode `[PROVISIONAL: PoC-1/PoC-2]` (D2 open; the intervals still depend on PoC-3 for battery cost and on PoC-4 for service survival, and the minimum and maximum are [PENDING: PoC-3]). Intervals of 30 s and 60 s are incompatible with the 15 s Demo_Mode Threshold (PoC-2).
4. WHEN the continuous duration of a Session of an Observed_App reaches or exceeds the Threshold of that app, THE Monitor_Service SHALL notify the InsightEngine so that it evaluates an Invitation.
   - *Implementation note (20 Nov 2026, B2 device check):* observed on the reference device in Demo_Mode: Sessions of the observed app reached the evaluation and produced Invitations (three records). Finding B2-H1: the loop resumed from the persisted cursor, so a Session that began before detection was started (here, 209 s long at the first tick) was evaluated at start and received an Invitation.
   - *Owner decision (20-21 Nov 2026, closes B2-H1; no retroactive Invitations):* THE Monitor_Service SHALL NOT evaluate a Session that began before the Person started detection. When the Person starts or re-enables detection, the cursor starts at the current time (injected `Clock`) and the saved checkpoint is discarded; a Session that begins at or after that instant (the instant included) is processed normally; a Session that began before it and continues after it is never evaluated, and a later return to the app opens a new Session. When Android restarts the service by itself (criterion 7), the persisted checkpoint resumes, which holds only what came after the Person's last start. Implemented and covered by JVM tests; NOT verified on the device. Details and one note for the owner: decisions.md, section 9.4.
5. WHEN the InsightEngine evaluates a Session that already received an Invitation, THE InsightEngine SHALL not generate another Invitation for that same Session.
   - *Implementation note (20 Nov 2026, B2 device check; criterion unchanged):* verified on the device for one Session: the owner stayed in the demo feed 198 s after the Threshold and only one Invitation appeared. Two different Sessions gave two records, one each (unique `session_key`). The Session that continues after a return within the tolerance was not tested with an Invitation in B2.
6. WHEN the Person changes the Threshold of an Observed_App, THE FUGA SHALL apply the new Threshold to every later evaluation and keep the History unchanged.
7. WHEN the Monitor_Service is started again (by opening the app, by a Person action on a FUGA notification or by BOOT_COMPLETED, V3; criteria 28 to 32 define the allowed paths), THE Monitor_Service SHALL resume evaluation from the last persisted operating state (13.6), applying the interruption tolerance of D2 with the persisted timestamps, without duplicating Invitations for a Session already handled. Exception (B2-H1, criterion 4): a start requested by the Person from a visible screen begins at the current time and does not resume the old state.
8. THE Monitor_Service SHALL detect Sessions and notify the InsightEngine without a network connection and without issuing network requests.
9. THE FUGA SHALL notify the InsightEngine within a maximum latency, measured from the instant the Threshold is reached, that does not exceed the polling interval plus 100 ms `[PROVISIONAL: PoC-1/PoC-2]`. Observed on the reference device: Demo_Mode polling of 1 s gave a maximum latency of 977 ms (n=10), 2 s gave 1 793 ms and 5 s gave 4 679 ms; normal-mode polling of 10 s gave a maximum of 9 747 ms at a 15 s Threshold (n=10) and 5 292 ms at a 60 s surrogate Threshold (n=5); one real 15-minute run (n=1, 5 s interval) detected the Threshold 4 091 ms late. These values do not close D2 and depend on PoC-3 and PoC-4 for the conditions they did not cover (battery, Doze, service survival).
10. WHEN the Monitor_Service receives an event from an app that is not an Observed_App, THE Monitor_Service SHALL discard it in memory without persisting or logging it. THE Monitor_Service MAY retain only an anonymous signal that another app came to the foreground (a timestamp, with no package name or any app identifier), used solely to close or interrupt the Session in progress.
11. IF the Usage_Permission is revoked while the Monitor_Service is running, THEN THE Monitor_Service SHALL stop evaluating Sessions, remove its notification and generate no Invitations until the Usage_Permission is granted again.
12. IF the Monitor_Service is not active (terminated by the system, by a crash, by the "Restricted" background setting or by force-stop), THEN THE FUGA SHALL, when the app is opened, detect that the service is not active by the heartbeat rule of criteria 26 and 27, show the state "Detection stopped" (or "Restricted", criterion 33) and offer to restart it from the visible app (criterion 29). FUGA does not promise automatic restart, a recovery time or survival of the service (H5; PoC-4, PoC-5 `[PROVISIONAL: PoC-4]`); the state "Detection stopped" is the fallback.
13. WHEN the Leave_Gap of an Observed_App is less than or equal to 30 000 ms, THE Monitor_Service SHALL treat the use as the same Session; WHEN the Leave_Gap is greater than 30 000 ms, THE Monitor_Service SHALL end the Session at the timestamp of the leave event `[PROVISIONAL: PoC-1/PoC-2]` (D2 open). The Leave_Gap is the timestamp of the return `ACTIVITY_RESUMED` of the Observed_App minus the timestamp of the leave event (`ACTIVITY_PAUSED`, `ACTIVITY_STOPPED` or the `ACTIVITY_RESUMED` of another package that marked the leave). A gap of exactly 30 000 ms continues the Session. Exactly 30 000 ms was not measured on the device (observed gaps of 28.3 s continued the Session and gaps of 30.2 s split it, 3 of 3 each); the rule is a deterministic definition verified by JVM unit tests with injected timestamps.
14. WHEN a `SCREEN_NON_INTERACTIVE` event is received during a Session, THE Monitor_Service SHALL end the Session at the timestamp of that event, without applying any interruption tolerance `[PROVISIONAL: PoC-1/PoC-2]` (D2 open). WHEN a `SCREEN_INTERACTIVE` event is received, THE Monitor_Service SHALL open no Session from that event alone; the next `ACTIVITY_RESUMED` of an Observed_App SHALL open a new Session.
15. WHEN the Person switches from one Observed_App to another, THE Monitor_Service SHALL evaluate each Observed_App in its own Session, applying the tolerance of criterion 13 to each (CL1).
16. IF the polling interval is not well below the Demo_Mode Threshold, THEN THE FUGA SHALL be configured with a higher Demo_Mode Threshold, decided with the PoC-2 data. The Demo_Mode pair of a 15 s Threshold and a 1 s polling interval is provisional `[PROVISIONAL: PoC-1/PoC-2]` (D2 open; the maximum latency observed was 977 ms, n=10).
17. THE Monitor_Service SHALL compute the Session duration from event timestamps only (event to event), never from the instant of the poll, so that the polling interval does not change the duration `[PROVISIONAL: PoC-1/PoC-2]`.
18. THE Monitor_Service SHALL reconstruct Sessions using these events: `ACTIVITY_RESUMED` and `ACTIVITY_PAUSED` of the Observed_App (start, leave and return), `ACTIVITY_STOPPED` of the Observed_App and `ACTIVITY_RESUMED` of any other package (leave), `SCREEN_NON_INTERACTIVE` (end) and `SCREEN_INTERACTIVE` (criterion 14). THE Monitor_Service SHALL ignore `STANDBY_BUCKET_CHANGED`, `NOTIFICATION_*`, `FOREGROUND_SERVICE_*`, `USER_INTERACTION` and `KEYGUARD_*` events `[PROVISIONAL: PoC-1/PoC-2]`. `KEYGUARD_*` events were not delivered and not measured because the test device had no screen lock.
19. WHEN `ACTIVITY_STOPPED` of the Observed_App is received, or `ACTIVITY_RESUMED` of a different package is received, THE Monitor_Service SHALL register a leave of the Observed_App even if no `ACTIVITY_PAUSED` of that app was delivered. Reason: force-stopping the Observed_App produced `ACTIVITY_STOPPED` but no `ACTIVITY_PAUSED` in 5 of 5 runs, and without this rule the Session stayed open for about 40 s until the screen turned off.
20. WHEN the notification shade or the quick settings are opened over an Observed_App, THE Monitor_Service SHALL keep the Session unchanged, because these actions produced no leave event (5 of 5 runs each).
21. THE Monitor_Service SHALL decide that an event belongs to an Observed_App only from the package named in the event, and SHALL NOT assume that the package launched by the Person equals the package named in the event (a system Settings launch produced events from a different system package).
22. THE Monitor_Service SHALL persist the Event_Cursor on every poll tick, so that the cursor survives a process kill (it survived `am force-stop` in 5 of 5 runs).
23. WHEN the Monitor_Service polls `queryEvents` from the Event_Cursor, THE Monitor_Service SHALL remove the duplicates introduced by the cursor overlap and no other event: `queryEvents(from, to)` includes the event at `from`, so the event at the cursor timestamp is returned again after every resume (exactly 1 boundary duplicate per resume in 10 of 10 restarts). The Monitor_Service SHALL keep a set of event keys (timestamp, event type, package name, class name) only for events whose timestamp equals the Event_Cursor timestamp, SHALL clear that set when the Event_Cursor advances, and SHALL keep two events with the same timestamp that differ in type, package or class. PoC-1 used the shorter key (timestamp, type, package) and found no collisions, but collisions were not specifically tested; the class name adds safety and is validated by unit tests. Residual risk: two truly identical events (same key) at the same millisecond are merged, which is harmless for Session decisions and is covered by a property test.
24. WHEN a poll returns several events, THE Monitor_Service SHALL process all events of the batch before it checks the Threshold in the same tick (0 false detections in 15 race repetitions with a screen-off about 1 s before the Threshold).
25. THE Monitor_Service SHALL schedule poll ticks with the monotonic clock (`SystemClock.elapsedRealtime`) and SHALL NOT schedule them with the wall clock.
26. WHILE the Monitor_Service is running, THE Monitor_Service SHALL write a heartbeat (one timestamp, stored locally, containing no usage data, package names or Intention text) at most once per polling tick `[PROVISIONAL: PoC-4]`.
27. THE FUGA SHALL consider the Monitor_Service inactive WHEN the heartbeat is older than the staleness limit or no foreground service of FUGA is running. The staleness limit is [PENDING: implementation], with a provisional proposal of 3 times the polling interval and at least 30 s in normal mode `[PROVISIONAL: PoC-4]`. THE FUGA SHALL NOT use the result of `startForeground()` to decide whether detection is active, because under the "Restricted" background setting the system refused `startForeground()` without any exception in the app (silent failure) `[PROVISIONAL: PoC-4]`.
28. THE FUGA SHALL start the Monitor_Service only from a visible app (an open FUGA screen) or from a valid action on a FUGA notification; background starts were refused with `ForegroundServiceStartNotAllowedException` on the reference device `[PROVISIONAL: PoC-4]` (D10 open).
29. IF the Monitor_Service is inactive, THEN THE FUGA SHALL offer to restart it from the visible app or from a valid FUGA notification action. IF a start is refused (including `ForegroundServiceStartNotAllowedException`), THEN THE FUGA SHALL catch the refusal without closing, keep the state "Detection stopped" and keep the offer to restart from the visible app.
30. THE Monitor_Service SHALL return `START_STICKY`, and THE FUGA SHALL promise no restart time. On the reference device, restarts after `kill -9` took 1.4, 4.5 and 16.5 s and about 65 s after a crash (n=3, growing backoff) `[PROVISIONAL: PoC-4]`; these values guarantee nothing.
31. IF the Person force-stops FUGA, THEN THE FUGA SHALL NOT expect automatic recovery; detection SHALL resume only when the Person opens FUGA and starts it (criterion 29) `[PROVISIONAL: PoC-4]`.
32. WHEN the boot receiver receives BOOT_COMPLETED, THE FUGA SHALL handle it idempotently (repeated deliveries cause no duplicate service, no duplicate Invitation and no state change beyond a start attempt), SHALL attempt a start only if permissions and an Observed_App selection exist, and SHALL treat a refused start as "Detection stopped" (criterion 29). BOOT_COMPLETED was delivered once without a reboot after a force-stop (cause not verified), and device reboot resume was not executed (PoC-5, not promised) `[PROVISIONAL: PoC-4]`.
33. WHERE the "Restricted" background setting (`RUN_ANY_IN_BACKGROUND` not allowed) is active for FUGA, THE FUGA SHALL detect it, show the state "Restricted" on the home screen and explain in neutral words that the setting stops detection, with an action that opens the app settings in Android Settings. On the reference device that setting stopped the running service about 1 minute after it was applied and refused restarts from the background `[PROVISIONAL: PoC-4]`. The detection API (`ActivityManager.isBackgroundRestricted()`) is inferred from documentation and not yet tested [PENDING: PoC-4]. This setting is distinct from battery optimization (3.8).
34. WHERE the system provides the last process exit reason (`ApplicationExitInfo`), THE FUGA SHALL read it when the app is opened and use it only to explain in neutral words why detection stopped, without storing package names or usage data (inferred API, not yet tested) [PENDING: PoC-4].
35. THE FUGA SHALL show on the home screen one detection state at a time: "Active", "Detection stopped", "Restricted" or "Permission missing" `[PROVISIONAL: PoC-4]`.

### Requirement 5: Intentions (CU3)

**Scope:** MVP

**User Story:** As a Person, I want to define in my own words what I want to get back to, so that Invitations have a personal reason.

#### Acceptance Criteria

1. WHEN the Person creates an Intention with a text of 1 to 80 visible characters (Unicode extended grapheme clusters, D19-N1) (D19), counted after removing leading and trailing spaces, THE FUGA SHALL save it as active in local storage in less than 1 s and show it in the Intentions list. A thumbs-up emoji, a flag, a ZWJ family sequence and a letter with a combining accent each count as 1 (decided by the owner on 10 November 2026; the value 80 does not change).
2. IF the Intention text is empty or contains only spaces, THEN THE FUGA SHALL not create the Intention, keep the previous state and show a message that says the text is required.
3. IF the text, counted after removing leading and trailing spaces, exceeds 80 visible characters (Unicode extended grapheme clusters, D19-N1) (D19), THEN THE FUGA SHALL not create the Intention, keep the text the Person typed in the input field and show a message that states the maximum length. The counting unit is the same as in 5.1, and the on-screen counter uses the same count as this validation.
4. IF 5 active Intentions already exist (D19), THEN THE FUGA SHALL not create another and show a message that says an existing one can be archived or deleted.
5. WHEN the Person edits the text of an Intention, THE FUGA SHALL apply the same length (same counting unit as 5.1, D19-N1) and non-empty validations of criteria 2 and 3, save the change locally in less than 1 s and show the updated text in the list. IF validation fails, THEN THE FUGA SHALL keep the previous text of the Intention.
6. WHEN the Person archives an Intention, THE FUGA SHALL exclude it from every later InsightEngine selection, remove its associations with Observed_Apps and Spaces (D22: no association to an archived Intention) and keep it in the list of archived Intentions.
7. WHEN the Person deletes an Intention, THE FUGA SHALL ask for confirmation before changing data. WHEN the Person confirms, THE FUGA SHALL erase the text from local storage and remove its associations with Observed_Apps and Spaces. WHEN the Person cancels the confirmation, THE FUGA SHALL keep the Intention and its associations unchanged.
8. THE FUGA SHALL store the text of Intentions only in the private storage of the application and SHALL not transmit it off the device. The MVP baseline protection is defined in 13.11 (D13, closed); selective encryption is STRETCH (13.13 to 13.15).
9. IF saving, editing, archiving, reactivating or deleting an Intention fails, THEN THE FUGA SHALL keep the previous state and show an error message that says the operation was not completed.
10. WHILE no active Intention exists, THE FUGA SHALL show on the Intentions screen an empty state with an action to create the first one and a neutral text that explains that an Intention enables the personal experience (no Invitations are shown without one, D16), without text that points to a lack or fault of the Person.
11. THE FUGA SHALL treat an Intention as a phrase without date, subtasks, completion checkbox or scheduled reminders.
12. WHEN the Person reactivates an archived Intention and fewer than 5 active Intentions exist (D19), THE FUGA SHALL mark it as active, remove it from the archived list and include it again in the InsightEngine selection. THE FUGA SHALL not restore the associations removed when it was archived.
13. IF the Person reactivates an archived Intention and 5 active Intentions already exist (D19), THEN THE FUGA SHALL keep it archived and show a message that says another active Intention must be archived or deleted first.

### Requirement 6: Local InsightEngine (CU4)

**Scope:** MVP

**User Story:** As a Person, I want the behavior of FUGA to be predictable and explainable, so that I can trust when and why it invites me.

#### Acceptance Criteria

1. WHEN the Monitor_Service delivers to the InsightEngine the duration of a Session and the Threshold of its Observed_App, both in minutes, THE InsightEngine SHALL classify the Session as prolonged if and only if the duration is greater than or equal to the Threshold.
2. WHEN the InsightEngine completes an evaluation, THE InsightEngine SHALL produce at least these Verifiable_Facts: Observed_App, Session duration in minutes, applied Threshold in minutes, and a true or false value that says whether the duration reaches or exceeds the Threshold.
3. WHEN the evaluation classifies the Session as prolonged, THE InsightEngine SHALL apply the Intervention_Limits of Requirement 8 before generating any Invitation.
4. IF the Observed_App has an active preferred Intention (D22), THEN THE InsightEngine SHALL select that Intention as the first candidate, unless it equals the Intention offered in the previous Invitation and at least one other active Intention exists; in that case 8.9 prevails and THE InsightEngine SHALL select another active Intention following criterion 5.
5. IF the Observed_App has no active preferred Intention and active Intentions exist, THEN THE InsightEngine SHALL select an active Intention different from the one offered in the previous Invitation when at least one other active Intention exists, and SHALL select the only active Intention when just one exists.
6. WHEN the InsightEngine generates an Invitation, THE InsightEngine SHALL write its text with a local Template whose only variable data are the app name, the duration in minutes and the Intention.
7. IF no active Intention exists, THEN THE InsightEngine SHALL return a Skip with the reason `NO_ACTIVE_INTENTION` and SHALL generate no Invitation (D16, RN12).
8. FOR ALL pairs of identical inputs (Session, Threshold, Intentions, Intention associations with Observed_Apps, Intention offered in the previous Invitation, Intervention_Limits state including `pausedUntil` and the Rejection counter, and local time), THE InsightEngine SHALL produce the same decision, the same Verifiable_Facts and the same text byte for byte across repeated runs (determinism).
9. THE InsightEngine SHALL produce its decision and text as an exclusive function of its inputs, without access to the network, the user interface or Android system APIs in its decision logic, so that FOR ALL valid inputs a JVM unit test, without a device or emulator and without a network connection, obtains the same result as on the device.
10. THE InsightEngine SHALL write its texts without reproaches, negative comparisons, negative consequences or imperative blocking orders, and without the terms success, failure, fulfilment or penalty.
11. THE InsightEngine SHALL decide on its own when to invite, and FOR ALL evaluations THE InsightEngine SHALL take the decisions of when to intervene, which app to block, which Intention matters most, whether time was wasted, whether an action was fulfilled and what behavior to impose without invoking any AI component.
12. IF the Intervention_Limits of Requirement 8 do not allow an Invitation for a prolonged Session, THEN THE InsightEngine SHALL generate no Invitation, SHALL include the Verifiable_Facts of the evaluation in its result and SHALL indicate in its result that the Invitation was skipped by the limits, identifying the limit. THE FUGA SHALL not persist these Skip facts (10.17).

### Requirement 7: Invitations (CU4, CU5)

**Scope:** MVP (criteria 7.8 and 7.16 are STRETCH)

**User Story:** As a Person, I want to receive a discreet notice and respond without pressure, so that I decide whether to go back to something that matters to me.

**Template examples (English):**
The Intention comes first, then a short invitation, then the time and context (B2 decision, 21 Nov 2026):
- "Back to: `<intention>` - Would you like to pick it up? You have been in `<app>` for 45 minutes."
- "Back to: `<intention>` - Would you like to pick it up again? It is your intention for this moment."

#### Acceptance Criteria

1. WHEN the InsightEngine decides to invite, THE FUGA SHALL publish a single Invitation notification within 2 s of the decision (target `[PROVISIONAL: PoC-7]`; measured well below 2 s with a warm process, cold start not measured), with the text generated by the Template and the actions "View options", "Later" and "Not now".
   - *Implementation note (20 Nov 2026, B2 device check; criterion unchanged):* in Demo_Mode (15 s Threshold, 1 s polling) the notification was published 635 ms and 351 ms after the Threshold instant (two samples, one device; `published_at_ms` minus session start plus 15 s). The owner read the title "An invitation from FUGA", the actions "View options", "Later", "Not now" and the body "You have spent N minutes in the demo feed. Would you like to get back to <Intention>?". The first Invitation was a catch-up case (B2-H1), not a latency. Cold start, lock screen and the position of the Intention in the collapsed view were not measured. Owner decision (20-21 Nov 2026): the action stays "View options" (Spanish "Ver opciones"); "Ahora" is never an action label, since it would sit next to "Ahora no". The Template wording of the body changed after this check (criterion 3), and is not verified on the device.
2. THE FUGA SHALL create the Invitation notification channel (id `invitations_v2`) at HIGH importance with `setSound(null)`, `enableVibration(false)` and no lights, so the Invitation can peek in silently (D17 option B, approved by the owner on 29 Nov 2026 and implemented; D17 stays OPEN until it is seen on the phone). FUGA SHALL NOT rely on heads-up: it is suppressed by Do Not Disturb and by screen off, and the Invitation stays in the shade either way. THE FUGA SHALL let the Person change the channel in the Android system settings, without forcing the channel, without `setBypassDnd` and without retrying to obtain heads-up. Because Android never raises the importance of an existing channel, the channel of earlier builds (`invitations`, DEFAULT) is migrated once: if it was blocked, the new one is created blocked; if the Person had changed its importance, sound or vibration, the new one copies those settings; only if it was untouched, or did not exist, is the new one HIGH. FUGA SHALL NOT delete the old channel (it only refreshes its label to "(old)"). Note: if the Person chooses a sound in the system channel settings, FUGA SHALL respect that choice.
3. WHEN the notification body would exceed 160 characters, THE FUGA SHALL truncate the Intention text itself and add "…", so that the body has at most 160 characters including "…" (D19). The platform never truncates the body, so FUGA SHALL NOT rely on the platform for this. THE FUGA SHALL use `BigTextStyle` and SHALL place the Intention early in the body, because the collapsed view shows about 40 characters `[PROVISIONAL: PoC-7]`.
   - *Implementation note (B2 decision, 21 Nov 2026; closes the Template position finding):* both Templates, in English and Spanish, start with the Intention ("Back to: ..." / "Volver a: ..."), at character 9 or 10, followed by a short invitation and then the time and context. A JVM test checks that the Intention starts at index 12 or less and that an Intention of normal length is fully visible within 40 characters; the 160-character limit and the truncation of the Intention at a grapheme boundary are unchanged. Not verified on the device: how the collapsed view looks.
4. THE FUGA SHALL write the text of Invitations without expressions that reproach device use, without negative comparisons and without announcing negative consequences, with a neutral and positive tone.
5. WHEN the Person taps the notification or the action "View options", THE FUGA SHALL open the options screen within 2 s (target `[PROVISIONAL: PoC-7]`; measured well below 2 s with a warm process; real finger taps on the actions still need a manual check) and remove the notification.
   - *Implementation note (20 Nov 2026, B2 device check; criterion unchanged):* a finger tap opened the options screen "Your Invitation" at once (owner: "immediately"; the 2 s target is met by observation, not measured), and the notification was removed. The owner is not sure whether he tapped the action or the notification body; both open the same screen. The tap did not finalize the record as "ignored" (the record stayed accepted after the Intention was chosen).
6. WHEN the options screen is shown, THE FUGA SHALL present at most 3 active Intentions at once as alternatives (D19), the one selected by the InsightEngine first, an action "Other options" that lists all active Intentions, an action "Later" and an action "Not now".
7. WHEN the Person chooses an Intention, THE FUGA SHALL record the response as "accepted" with the chosen Intention, reset the Rejection counter (8.8) and, if the Intention has a Space, show the instruction "When you arrive, bring the phone close to the tag".
8. WHERE the chosen Intention has an associated app that can be opened, THE FUGA SHALL offer a button to open it through a standard `Intent` **[STRETCH]**.
9. WHEN the Person taps "Later", THE FUGA SHALL remove the notification, record the response "later", activate a 60-minute Pause (D18) and generate no other Invitation in the same Session. THE FUGA SHALL not count "Later" as a Rejection.
   - *Implementation note (20 Nov 2026, B2 device check; criterion unchanged):* verified on the device: "Later" removed the notification, recorded `later`, set the Pause until 22:11:15 (exactly 60 min after the tap at 21:11:15) and left the consecutive Rejections at 0. While paused (and at the daily cap of 3) a Session in the feed produced no notification and no record.
10. WHEN the Person taps "Not now", THE FUGA SHALL remove the notification, record the response "not now", count it as a Rejection (8.7), generate no other Invitation in the same Session, block no app or device function and show no messages that attribute failure or guilt.
   - *Implementation note (20 Nov 2026, B2 device check; criterion unchanged):* verified on the device: "Not now" removed the notification and recorded `not_now` (record #1, 21:03:17). The Rejection counter right after this tap was not read on its own; it read 0 after the next Invitation was accepted (accepted resets it, 7.7).
11. THE FUGA SHALL publish each Invitation with `setTimeoutAfter` and a delete intent. IF the notification was published and the Person dismisses it without acting (swipe fires the delete intent), or the expiry time elapses without interaction, including the cases in which Do Not Disturb silenced it or it was not shown as heads-up, THEN THE FUGA SHALL record the response as "ignored", count it as a Rejection (8.7), show no additional notices and not retry that Invitation. The expiry time is [PENDING: PoC-7]; the delete intent fired within 0.1 s for expiry times from 15 s to 30 min, also with the process killed and under Do Not Disturb `[PROVISIONAL: PoC-7]`. Swipe and expiry both count as "ignored".
12. IF notifications are blocked for FUGA (permission denied, app notifications turned off or channel without importance), THEN THE FUGA SHALL record the Invitation as "not delivered", not count it as a Rejection, use no substitute alert mechanism and not use the response "not delivered" in any other case. THE FUGA SHALL detect this before posting, using `areNotificationsEnabled()` and the channel importance, because `notify()` drops the notification silently; on API 36 turning off the app notification toggle also revokes `POST_NOTIFICATIONS` `[PROVISIONAL: PoC-7]`.
   - *Implementation note (20 Nov 2026, B2 device check; criterion unchanged):* partly verified on the device. After the owner turned notifications off for FUGA in the system settings, Home showed "Notifications are off" with the action "Allow notifications"; pressing it showed the system permission dialog and, once granted, `POST_NOTIFICATIONS` was granted again. The `not_delivered` record itself (no Rejection, daily count advanced, nothing posted) was NOT tested on the device because the daily cap and the Pause blocked earlier. Pending.
13. THE FUGA SHALL keep the notification in the shade until the Person acts or dismisses it, without requiring heads-up presentation (H10).
14. THE FUGA SHALL not use accessibility services, `fullScreenIntent` or overlays (`SYSTEM_ALERT_WINDOW`) (D3, closed).
15. WHEN the Intention offered by a pending Invitation is deleted or archived, THE FUGA SHALL exclude it from the options screen. IF no alternative active Intention remains, THEN THE FUGA SHALL show a neutral message, close the Invitation without recording a Rejection and show no further notification. THE FUGA SHALL record the response of an Invitation closed this way as "closed_no_intention", and SHALL NOT count it as a Rejection.
16. IF the `Intent` to open the associated app cannot be resolved or the app does not open, THEN THE FUGA SHALL show a message that says the app is not available, keep the options screen and keep the response "accepted" already recorded **[STRETCH]**.
17. WHEN the Monitor_Service starts, THE FUGA SHALL reconcile pending Invitations with `getActiveNotifications()`: an Invitation recorded as pending whose notification is no longer active SHALL be recorded as "ignored" and counted as a Rejection (8.7). Force-stop removes notifications without any callback, so this reconciliation is the only way to close them `[PROVISIONAL: PoC-7]`.
18. THE FUGA SHALL act only on notification ids that FUGA posted and SHALL ignore any other id in `getActiveNotifications()` and in callbacks (an automatic group summary with id 0 appeared with 3 or more active notifications) `[PROVISIONAL: PoC-7]`.
19. THE FUGA SHALL NOT depend on heads-up presentation for any function, including the 2 s publication target of criterion 1 (H10); lock screen, audible check, shade under Do Not Disturb, cold start and reboot were not measured [PENDING: PoC-7].

### Requirement 8: Intervention limits and control (CU8)

**Scope:** MVP

**User Story:** As a Person, I want FUGA to limit how much it invites me and let me pause it, so that it does not become another source of interruptions.

#### Acceptance Criteria

1. WHEN the InsightEngine evaluates whether to generate an Invitation, THE InsightEngine SHALL apply the blocking limits before any selection or wording logic, in this evaluation order: (1) Pause in effect (criteria 5 and 6), (2) quiet hours (criterion 4), (3) daily cap (criterion 3), (4) Rejection spacing (criteria 7 and 8), (5) one Invitation per Session (criterion 2). THE InsightEngine SHALL generate no Invitation if at least one of these limits blocks it, regardless of any other rule. "No repetition of the last Intention" (criterion 9) and the D22 selection are selection rules, not blocks. The precondition of an active Intention (6.7, RN12) is evaluated after these limits and is not an Intervention_Limit.
2. THE InsightEngine SHALL generate at most one Invitation per Session.
3. THE FUGA SHALL apply a daily cap of Invitations, with a default of 3 and a configurable range of 1 to 6 (D18). Each Invitation is counted in the Local_Day in which it was generated. IF the number of Invitations generated in the current Local_Day is greater than or equal to the daily cap, THEN THE InsightEngine SHALL generate no more Invitations until 00:00:00 local time of the next day.
4. THE FUGA SHALL apply quiet hours, with a default of 22:00 to 08:00 local time (D18) and a configurable duration of 1 to 12 hours. The start is included in the interval, the end is excluded, and the interval may cross midnight. WHILE the local time is within the quiet hours, THE InsightEngine SHALL generate no Invitations.
5. WHEN the Person activates a Pause of a chosen length from 15 to 240 minutes or until the end of the day (D18), or taps "Later" on an Invitation (7.9), THE FUGA SHALL store the end of the Pause in a single `pausedUntil` instant: the chosen number of minutes after activation for a Person-chosen Pause, exactly 60 minutes after activation for "Later" (fixed, not configurable), and 00:00:00 local time of the next day for the Pause until the end of the day. IF a Pause is already in effect, THEN THE FUGA SHALL set `pausedUntil` to the later of the existing and the new instant, so that a longer Pause is never shortened. WHILE the Pause is in effect, THE InsightEngine SHALL generate no Invitations, and THE FUGA SHALL show on the home screen that a Pause is in effect and when it ends.
6. WHEN the Person cancels a Pause in effect, THE FUGA SHALL stop blocking by Pause from the first evaluation after the cancellation, and SHALL keep applying the other Intervention_Limits in that evaluation.
7. WHEN 3 consecutive Rejections are recorded (D18), THE InsightEngine SHALL generate no Invitations until 00:00:00 local time of the next day, and THE FUGA SHALL show a neutral text that says Invitations are spaced. A Rejection is a response "not now" or an ignored Invitation (D18). The responses "later" and "not delivered" are not Rejections: they do not add to the counter and do not reset it. Two Rejections are consecutive when no Intention choice (criterion 8) lies between them. THE FUGA SHALL reset the Rejection counter to zero at the start of the next Local_Day, so the counter is zero when the block ends.
8. WHEN the Person chooses an Intention in an Invitation, THE FUGA SHALL reset the consecutive Rejection counter to zero.
9. IF more than one active Intention exists, THEN THE InsightEngine SHALL not offer in an Invitation (in its text and as its first option) the same Intention offered in the Invitation generated immediately before. The options screen may list that Intention among the other alternatives chosen by the Person.
10. THE FUGA SHALL let the Person configure the daily cap, the quiet hours and the Pause durations within these ranges (D18): daily cap 1 to 6 (default 3); quiet hours duration 1 to 12 hours (default 22:00 to 08:00); Person-chosen Pause 15 to 240 minutes, plus "until the end of the day". "Later" is fixed at 60 minutes and is not configurable. THE FUGA SHALL not allow the Intervention_Limits to be turned off completely: no allowed value can leave the daily cap, the quiet hours, the Pause or the Rejection spacing without effect.
   - *Implementation note (21 Nov 2026, Demo limits profile; criterion unchanged; built and tested on the PC, NOT verified on the device):* the owner approved a profile that applies only while Demo_Mode is on (11.7): daily cap 6 and quiet hours 04:00 to 05:00 (one hour, within the ranges above). "Later" (60 minutes) and the 3 consecutive Rejections are the same as in normal mode. Normal values (cap 3, quiet hours 22:00 to 08:00) are unchanged and used when Demo_Mode is off. The profile is validated by the same rules as this criterion and 8.11 and is refused outside the ranges. The Person-facing settings screen for the normal limits was built on the PC on 28 Nov 2026 (task 8.7, NOT verified on the device). Details: decisions.md 9.7.
   - *Implementation note (28 Nov 2026, owner approval of the 8.7 scope; criteria 8.5, 8.6, 8.10 and 8.11 unchanged, no D18 value or range changed; NOT built yet):* (1) Settings gets a "Limits" screen for the NORMAL profile: daily cap editable within 1 to 6 (default 3); quiet hours start and end editable (local time, start included, end excluded, may cross midnight, duration 1 to 12 hours, start different from end). Validation never clamps silently and explains each refusal next to the field (EN/ES). Values are persisted locally in DataStore and applied by the planner as the normal `LimitsSettings`. Demo_Mode keeps its separate profile (11.7, decisions.md 9.7); the normal settings never read or change the Demo profile. (2) Shown as FIXED information, not editable: "Later" = 60 minutes; three consecutive Rejections pause Invitations until the next local day (8.7). (3) A Person-chosen Pause is part of 8.7: start a Pause of 15 to 240 minutes (selector within the range) or "until the end of the day" (8.5); cancel an active Pause (8.6); the active Pause ("until HH:mm" or "until tomorrow") is shown on Home as a quiet line with a cancel action. It writes the normal `limit_state` Pause only, never the Demo state. "Later" and a Person-chosen Pause already share the single `pausedUntil` field (8.5; column `paused_until_ms`): no model change. (4) The normal Threshold stays per app on the Apps screen (5 to 120 minutes, default 15, D2 open, 1.6); Settings shows a row "Thresholds per app" that navigates to Apps. No global default Threshold is added. (5) "Restore defaults": see 8.14. New criteria 8.13 to 8.15 below.
11. IF saving a setting of the Intervention_Limits fails or the proposed value is outside the documented range, THEN THE FUGA SHALL keep the previous values, not apply the change and show an error message that says the change was not completed.
12. WHEN the device time or time zone changes, THE FUGA SHALL evaluate the Local_Day and the quiet hours with the local time in effect at the moment of each evaluation, and SHALL keep unchanged the Local_Day assigned to Invitations already generated (CL8).
13. WHILE a Pause is in effect in the normal limit state, THE FUGA SHALL show on the home screen a quiet line with the end of the Pause ("until HH:mm" in the device format, or "until tomorrow" when it ends at the next local midnight) and an action to cancel it (8.6). Canceling and starting a Pause from Home or Settings SHALL write only the normal `limit_state` and SHALL never read or change the Demo limit state. The line SHALL not use alarm colors and SHALL not depend on color alone.
14. WHEN the Person chooses "Restore defaults" in the Limits settings and confirms in a dialog with two options (confirm and cancel), THE FUGA SHALL set the editable normal settings to a daily cap of 3 and quiet hours from 22:00 to 08:00. THE FUGA SHALL NOT reset the counters of the current Local_Day (daily count, consecutive Rejections), SHALL NOT cancel a Pause in effect, SHALL NOT read or change the Demo profile or the Demo counters, and SHALL NOT delete History. Cancelling the dialog changes nothing. Deleting the History never resets limits (10.7, 9.6).
15. THE FUGA SHALL show in the Limits settings, as information that cannot be edited, that "Later" pauses Invitations for 60 minutes and that three consecutive Rejections pause Invitations until the next local day, and SHALL show a row "Thresholds per app" that opens the Apps screen (1.6). No control in the Limits settings SHALL turn a limit off (8.10).

### Requirement 9: Spaces and Arrival (CU6, CU7)

**Scope:** MVP

**User Story:** As a Person, I want to associate a physical place with an Intention and record when I arrive, so that going back to what matters has a concrete starting point.

#### Acceptance Criteria

1. WHEN the Person starts registering a Space, enters a valid name and brings a compatible NFC_Tag close, THE FUGA SHALL write a random token in NDEF format, save the Space name and the SHA-256 of the token (D15), not the token in clear, and show a confirmation that the Space was registered.
2. THE FUGA SHALL generate each token with a cryptographically secure generator and a length of at least 128 bits.
3. WHERE the Person chooses an Intention when registering or editing a Space, THE FUGA SHALL link the Space to that Intention; an Intention SHALL have at most one linked Space (D22). THE FUGA SHALL not allow linking a Space to an archived Intention.
4. WHEN the Person brings the phone close to an NFC_Tag whose SHA-256 matches that of a registered Space, THE FUGA SHALL record an Arrival at that Space with date and time, and show within 2 seconds a neutral message that contains the Space name and includes no evaluations, scores or statements about whether the Person did an activity (target `[PROVISIONAL: PoC-8]`: in the probe, from the intent receipt to the message drawn, median 75 ms, maximum 1 101 ms, cold start 378 ms, n=42; the tap-to-intent part and FUGA's own flow are not measured).
5. IF a tag is read whose token matches no Space or whose format is not valid, THEN THE FUGA SHALL record no Arrival and show a message that says whether the reason is an unregistered token or an invalid format.
6. IF writing the tag fails or the tag is not compatible, THEN THE FUGA SHALL save no Space or reference, show a message that says whether the reason is a write failure or an incompatible tag, and offer to retry or choose another tag.
7. THE FUGA SHALL allow registering more than one Space, up to a maximum number of simultaneous Spaces of 5 (owner decision, 15 Nov 2026; history: PoC-8 registered 4 Spaces in the probe without trouble and tested no limit), with at most one Space per active Intention, no Space for an archived Intention, archiving or deleting an Intention unlinking its Space, and deleted Spaces never restored automatically (decisions.md, D15-N2), and allow editing the name, changing the linked Intention and deleting each Space individually.
8. WHEN the Person deletes a Space, THE FUGA SHALL erase its name and its SHA-256, stop accepting its token in later reads, keep the Intentions and keep the Arrivals already recorded, showing for each of them its time and the label "Space removed" instead of the Space name (A6, closed). THE FUGA SHALL not retroactively modify any other part of the History.
9. IF the device has no NFC or NFC is turned off when a registration or a read starts, THEN THE FUGA SHALL keep the state unchanged, show a message that says NFC is not available or is turned off, offer an action that opens the system NFC settings when NFC is turned off, change no Space, record no Arrival, and keep offering all functions that do not depend on Spaces.
10. IF the Person brings no tag close within the registration wait time, an injected parameter with the initial value of 30 seconds `[PROVISIONAL: owner 14 Nov 2026]` (not measured), THEN THE FUGA SHALL cancel the operation, save and record nothing, show a message that says the wait time ran out and allow the Person to retry. (PoC-8: the probe had no timeout; an armed write stayed pending about 4.9 minutes and still wrote.) Reads need no wait time: reader mode runs only while an NFC screen is visible (9.21).
11. THE FUGA SHALL show in the interface and include in the documentation a statement that NFC only records proximity to an object, does not verify that the Person did an activity, that tag content can be copied and that NFC is not a security mechanism.
12. WHILE the device has no network connection, THE FUGA SHALL register Spaces and Arrivals with the same result as with a connection.
13. WHERE an NFC_Tag is read while FUGA is closed or in the background, THE FUGA SHALL be opened by the system through the manifest `NDEF_DISCOVERED` filter for its own MIME type, SHALL handle the launch intent in its Activity and SHALL enable the NFC reader once it is resumed and available, processing the read as in criteria 4 and 5 `[PROVISIONAL: PoC-8, H12]`. Evidence: on the reference device the system opened the probe with no chooser, token intact, with the app closed from Recents, in the background and with another app in the foreground, once no stale foreground-dispatch override existed (D15-N1, approved 14 Nov 2026); with the screen off nothing is read, and the Person must turn on or unlock the screen to record an Arrival (documented as not available with the screen off); the lock screen is not tested; FUGA's own flow is not yet built. FUGA's own flow is verified on the device in Increment F; until then "open FUGA before bringing the tag close" stays the documented fallback.
    - Implementation note (15 Nov 2026, F3; the criterion is unchanged): FUGA's own `NDEF_DISCOVERED` flow was verified on the reference device (Motorola Edge 60 Fusion, Android 16) with FUGA open, in the background (also with another app in front) and closed. When FUGA is closed and onboarding is not finished, it opens on the welcome screen and, once the person leaves it, shows the result on Spaces (the result is kept in memory only). With the screen off nothing is read. The lock screen with the screen on was not tested. `MainActivity` uses `launchMode` singleTask and the filter declares only the MIME type `application/vnd.fuga.space`. This flow classifies the read only; no Arrival is recorded yet.
14. IF saving or deleting a Space fails, THEN THE FUGA SHALL keep the previous data and show an error message that says the operation was not completed.
15. IF the name entered for a Space is empty, contains only blank space or exceeds 50 visible characters (Unicode extended grapheme clusters after trimming, D19-N2: an emoji, a flag, a ZWJ sequence or a letter with a combining accent counts as one), THEN THE FUGA SHALL not write to the tag, not save the Space and show a message that says the name must have between 1 and 50 characters. The validation and the on-screen counter SHALL use the same function.
16. IF the Person tries to register a Space when the maximum number of simultaneous Spaces (5, owner decision, 15 Nov 2026) has been reached, THEN THE FUGA SHALL not write to the tag, not save the Space and show a message that says the maximum number of Spaces was reached. Approved texts (localized string resources): English "You already have 5 Spaces, the maximum. Delete one to register another."; Spanish "Ya tienes 5 Espacios, el máximo. Elimina uno para registrar otro."
17. WHEN an Arrival is recorded, THE FUGA SHALL apply the link rule of 10.16 (DD3) and SHALL present the Arrival as proximity to the Space only, never as proof that the Person did an activity.
   Implementation note (9.4, 9.8, 9.17, 9.23 and 10.16, B3 part 1; built and tested on the PC, NOT verified on the device): a read of a registered tag (the outcome `Recognized` of 9.5) records one Arrival (table `arrival`, Room 7) with the Space reference, the wall time of the injected Clock, the Demo_Mode flag and, when the rule of 10.16 applies, the Invitation record. Neither the token, its hash nor the Space name is stored in the Arrival. The Person sees a short message (injected time, 2 s), a polite live region, not a notification and not blocking: "Arrival noted: <Space>. Only that you were near is recorded." / "Llegada anotada: <Space>. Solo se anota que estuviste cerca." Every other outcome (9.5, 9.18) records nothing and keeps the F3 result card. Two reads of the same Space less than 5 s apart (monotonic time; `[PROVISIONAL]`, agent choice, not approved by the owner) are one touch, so a repeated delivery of the same intent, onCreate plus onNewIntent or a screen rotation records one Arrival; an intent re-delivered because the task came back from the recents list is ignored. While the onboarding is on screen a Recognized tag records no Arrival and the Person is told to touch it again after setup (the spec is silent; decided conservatively, for the owner's review). A tag read during a registration wait is never an Arrival. The delete confirmation (9.8) states that the Arrivals already noted are kept. A deleted Space leaves `arrival.space_id` null, which the History (next part) shows as "Space removed".
   Implementation note (9.4 and 9.17, owner decision of 22 Nov 2026; the criteria are unchanged; built and tested on the PC, NOT verified on the device): when an Arrival is saved (`ArrivalResult.Recorded`) and the "arrival noted" state is set, FUGA gives ONE short standard haptic confirmation through `View.performHapticFeedback` (`CONFIRM` from API 30, `CONTEXT_CLICK` on API 29), with no flags, so the Person's touch-feedback setting is respected. No custom vibration effect, no `Vibrator`, no sound, no extra notification, and NO `VIBRATE` permission: the closed list of 13.3 is unchanged. The card stays about 2 s and the polite live region is the only announcement. There is no haptic for an unregistered, invalid-format, incomplete or weak read, a repeated touch (debounce), a Space missing at the write, a failed write, a read while the onboarding is on screen, a read during a registration wait, or any error. The signal is a one-shot: it is consumed when delivered, so rotation, recomposition or a duplicate delivery do not repeat it; if FUGA is launched from a closed app by the tag, it waits for the Spaces screen and is dropped after the card time. Silent mode, Do Not Disturb or touch vibration off are decided by the system and are not detected or overridden. This supersedes the earlier "no vibration" answer for the Arrival only (see `decisions.md` 9.7).
   Implementation note (9.4 and 9.17, F10, owner decision of 28 Nov 2026, after the P0 device review; the criteria are unchanged; PC only, NOT verified on the device): the confirmation card stays on screen about 3 s (owner-approved 28 Nov 2026: about 3 s; it was about 2 s), because 2 s was too short to read. The "within 2 seconds" of criterion 4 is the latency until the message is drawn and is unchanged. The card is drawn as an overlay at the bottom of the Spaces screen, so the list does not move. It still has no close action and no sound, and it does not show the Intention.
18. IF a tag read returns an empty or incomplete message, in particular after a read slower than a weak-read time [PENDING: PoC-8 follow-up], THEN THE FUGA SHALL record no Arrival, NOT show the invalid-format message right away, and show a message that says the tag could not be read and asks the Person to hold the phone still with the tag close. THE FUGA SHALL distinguish four outcomes with different messages: wait time ran out (9.10), incomplete read, invalid format (content that is not a FUGA token, read completely) and unregistered token (9.5) `[PROVISIONAL: PoC-8]` (observed in the probe: genuine empty or blank tags read in 2 to 16 ms; weak or partial reads at the edge of range took 647 to 966 ms and returned an empty message; the boundary is not chosen).
19. WHILE FUGA waits for a tag during the registration of a Space, THE FUGA SHALL show a "Waiting for NFC tag" state that includes the Space name and an action to cancel, apply the wait time of 9.10, allow retry after a timeout or a failure and, WHEN the Person cancels or the time runs out, write nothing to any tag brought close afterwards. WHEN a tag is brought close, THE FUGA SHALL write the token, read it back and compare it (9.20) and SHALL save the Space with only the SHA-256 of the token if the comparison passes. IF the registration fails, THEN THE FUGA SHALL show that the Space was not saved. (PoC-8: the probe's "mode set" text was read by the owner as "already registered", and an armed write with no timeout overwrote a tag tapped about 4.9 minutes later.)
20. WHEN FUGA writes a token to a tag during registration, THE FUGA SHALL verify the written token by reading it back in the same connection and comparing it. IF the write or the verification read fails after one automatic retry, THEN THE FUGA SHALL NOT register the Space, SHALL show that the tag could not be registered and SHALL offer to try another tag `[PROVISIONAL: PoC-8]` (2 of the 10 coins refused every write while reading fine; the read-back right after a write returned cached data in one probe build; one automatic retry was used in 5 cases).
21. THE FUGA SHALL read tags in the foreground only with NFC reader mode, enabled while an NFC screen is visible (resumed) and disabled when it is not, and SHALL NOT register a foreground-dispatch override (D15-N1, approved 14 Nov 2026). THE FUGA SHALL NOT present NFC reading as a security feature (9.11).
22. THE FUGA SHALL write on a tag only an opaque random identifier (9.2), never the Space name, the Intention text, History or personal data, and SHALL state in the interface and the documentation that a tag can be cloned (9.11).

   Implementation note (9.11 and 9.22), approved NFC notice (owner, 15 Nov 2026). Both texts are localized string resources, key `spaces_note_copy`. English: "A tag can be copied. NFC here is a proximity check, not a security feature." Spanish: "Una etiqueta se puede copiar. Aquí NFC es una comprobación de cercanía, no una función de seguridad."
23. THE FUGA SHALL treat Spaces as dynamic data: the labels "Space A" and numbered tags belong only to the PoC; the Person creates, names and associates Spaces in FUGA; renaming a Space or changing its Intention SHALL never require rewriting the tag; WHEN a Space is deleted (9.8), THE FUGA SHALL remove its hash locally so that its tag then reads as unregistered (9.5); and the Person SHALL be able to register a new tag from the UI.

### Requirement 10: Neutral History and observable measures (CU9)

**Scope:** MVP (criteria 10.18 to 10.22 are STRETCH)

**User Story:** As a Person, I want to see my past Invitations in neutral language, so that I understand how I use FUGA without my data leaving the phone.

#### Acceptance Criteria

1. WHEN an Invitation ends, THE FUGA SHALL save in the local database an Invitation record with exactly these fields: date and time, Observed_App, Session duration in seconds, reference to the offered Intention, reference to the chosen Intention (if any), response (one of: accepted, not now, later, ignored, not delivered, closed_no_intention) and Demo_Mode flag, and SHALL complete the write within 500 ms (target not measured: the Room History write was not built or measured in PoC-2; [PENDING: PoC-2]; the definitive check is a unit or instrumented test in the implementation tasks). The Arrival is not a field of this record; it is stored as its own record (criterion 16).
2. THE FUGA SHALL store the Intentions of the record as references and not as a copy of the text (D13).
3. WHEN the Person opens the History, THE FUGA SHALL show the records in reverse chronological order by date and time and, if there are no records, an empty state with a text that says there are no records.
4. WHEN the Person opens the History, THE FUGA SHALL show the text label "Demo" on each record created in Demo_Mode and not show it on the others.
5. THE FUGA SHALL write the History and the rest of the interface with neutral terms and SHALL not use the terms success, failure, fulfilment, mission completed, streak or penalty (in every shipped language, 17.6).
6. WHEN the Person asks to delete the History, THE FUGA SHALL show a confirmation dialog with exactly two options: confirm and cancel.
7. WHEN the Person confirms the deletion, THE FUGA SHALL delete all records and show the History in the empty state.
8. WHEN a record is older than 90 days, THE FUGA SHALL delete it automatically; the check is done at least once when the app is opened (D14; additional frequency to be set in the design). The 90 days apply only to FUGA's own record; they do not depend on the retention of system usage events (see 10.20).
9. IF writing a record fails, THEN THE FUGA SHALL keep operating, show a notice that says the record was not saved and not save a partial record.
10. IF manual deletion or automatic removal fails, THEN THE FUGA SHALL keep all existing records without interrupting other functions, show a notice that says the deletion was not completed in the case of manual deletion, and retry the removal at the next check in the case of automatic removal.
11. THE FUGA SHALL keep these counts computable locally from the records, without showing them as a score or a goal, to check the observable measures: Invitations decided by the engine (all Invitation records), Invitations published (records whose response is not "not delivered"), responses by type, Invitations with a chosen Intention, and Arrivals linked to Invitations whose Intention has a Space.
12. THE FUGA SHALL allow an automated test, run on generated sequences of Sessions, configurations (daily cap, quiet hours, Pauses, active Intentions) and a simulated clock, to verify from the History records that, for all generated inputs, these properties of the engine decision hold: (a) no local date holds more Invitations than the daily cap configured in the input; (b) no Invitation has a generation time within the quiet hours or a Pause configured in the input; (c) no Session has more than one Invitation; (d) no Invitation offers as its first option the same Intention as the previous Invitation when the input had another active Intention; (e) no Invitation exists for an input with no active Intention. These properties are evaluated on engine decisions and do not depend on operating system behavior.
13. THE FUGA SHALL limit the History to the fields of criteria 1 and 16 and SHALL exclude advanced statistics (aggregates, charts, trends) from the MVP. The 7-day descriptive view is STRETCH (criteria 18 to 20, D20).
14. WHEN an Intention referenced by a record is deleted, THE FUGA SHALL show in that record the text "Intention deleted" instead of the Intention.
15. IF the Person cancels the deletion confirmation dialog, THEN THE FUGA SHALL keep all records and leave the History unchanged.
16. WHEN an Arrival is recorded (9.4), THE FUGA SHALL save it as its own Arrival record with the Space reference and the time, linked to the Invitation record when applicable (design DD3) and able to exist without an Invitation. THE FUGA SHALL link an Arrival to an Invitation only if the Invitation's response is "accepted", its chosen Intention has that Space and the Arrival happens within 60 minutes after the acceptance response (counted from the instant of the acceptance). IF more than one accepted Invitation qualifies, THEN THE FUGA SHALL link the Arrival to the most recent accepted one. WHEN an Arrival happens later than 60 minutes after the acceptance, THE FUGA SHALL keep it as an independent record. WHEN a Space is deleted, THE FUGA SHALL keep its Arrivals with their time and the label "Space removed" (9.8). THE FUGA SHALL never present an Arrival as proof of activity.
   Implementation note (10.16, B3 part 1; built and tested on the PC, NOT verified on the device): the instant of the acceptance is `invitation_record.responded_at_ms` of a record whose `response` is `accepted` (the same Clock wall time the responder stores). The window is counted from that instant to the Arrival time, both ends inclusive: exactly 60 minutes links, 60 minutes plus 1 ms does not. The window (`ArrivalLinker.windowMinutes`, default 60) is injected from `AppContainer`. A candidate must have a chosen Intention equal to the Intention linked to the Space; a Space with no Intention never links. The most recent acceptance wins (ties: higher record id). An Invitation links to at most one Arrival (unique `arrival.invitation_id`): a second Arrival for it is independent, and the rule then falls back to an older still-qualifying accepted Invitation, if any. The spec is silent on the Demo flag: an Invitation links only when its `demo` flag equals the Arrival flag. An acceptance stamped after the Arrival (the wall clock went backwards) never links. An Arrival does not change `limit_state` or any Invitation record. Deleting a Space or an Invitation record keeps the Arrival (both references are `ON DELETE SET NULL`; no foreign key to `intention`, 10.14).
17. THE FUGA SHALL not persist the Skip results of the InsightEngine (6.7, 6.12); the facts of a Skip are returned in the evaluation result only. Only Invitations that were decided are written to the History.
   Implementation note (10.1 to 10.17, B3 part 2; built and tested on the PC, NOT verified on the device): the History is ONE list of ended Invitation records and Arrivals, newest first (`HistoryRepository`, domain `HistoryMerger`). Order: stored time descending, then an Arrival before an Invitation at the same instant, then the higher id. The time of an Invitation is its decision time (`decided_at_ms`); it is shown in the zone and language in effect when the screen is drawn, so a zone change never rewrites a record. A record still pending (no response) is a live Invitation, not an entry: it is not listed and no deletion removes it. Labels are neutral: accepted, later, not now, "not answered" (ignored), "not shown" (not delivered), "closed without an Intention". An Arrival is called an "arrival" ("Llegada" in Spanish; F12, 28 Nov 2026); when linked it says "After an Invitation". The chosen Intention text is read by id: "Intention deleted" when the Intention no longer exists, the text when it is archived. The app is shown by the label of the Person's own Observed_App row, or "an observed app"; a package name is never shown. "Space removed" when `space_id` is NULL (A6). Delete-all (10.6, 10.7, 10.15) deletes every ended record and every Arrival in one transaction; it never touches `limit_state`, Intentions, Spaces, observed apps, settings or tags, and the confirmation says so. Retention (10.8, 10.10) is 90 days of elapsed time, strictly older than the limit, applied on every app open and on the first committed monitor cycle of each local day; a record whose Session is still open in the monitor checkpoint is kept so its unique Session key still blocks a second Invitation. Counts (10.11) are computed on demand by `HistoryRepository.counts()` and shown nowhere. The list is capped at 1 000 entries (PROVISIONAL). See `decisions.md` 9.6.
18. WHERE the 7-day view is built, THE FUGA SHALL show a descriptive view of the last 7 days limited to Observed_Apps and to aggregated data **[STRETCH]**.
19. WHERE the 7-day view is built, THE FUGA SHALL use descriptive language only, make no psychological claim about the Person and make no claim that FUGA improved attention **[STRETCH]**.
20. WHERE the 7-day view is built, THE FUGA SHALL compute it from system data without persisting raw events and without adding persisted aggregates (D20). The depth of system data is device-specific: `queryEvents` returned events up to about 9.6 days old on the reference device (PoC-1, single device and single moment, not a guarantee; other devices and Android versions not measured). FUGA SHALL promise no history depth beyond its own record and SHALL NOT show the 7-day view as complete when the system returns fewer than 7 days of events **[STRETCH]**.
21. WHERE the weekly reflection is built **[STRETCH; phase P2; D29; NOT built now]**, THE FUGA SHALL show at most one descriptive sentence, computed on demand from the Arrivals of the last 7 days (for example a count of Arrivals to a Space), only while a Settings switch that is OFF by default is on; SHALL show nothing when there are no Arrivals in those 7 days; SHALL NOT count Demo records together with real ones; SHALL use no scores, streaks, percentages, goals, comparisons or judgments; SHALL NOT claim that FUGA improved attention or say anything psychological; and SHALL NOT persist aggregates (10.20). Note: 10.13 excludes aggregates from the MVP; this reflection is a count computed from local records and was classified STRETCH by the owner on 28 Nov 2026.
22. WHERE the weekly reflection is built **[STRETCH; P2; D29]**, THE FUGA SHALL provide its text in each shipped language as a Text_Resource with placeholders and without concatenation, and the neutrality check of 17.6 SHALL apply to it.

### Requirement 11: Demo mode (CU10)

**Scope:** MVP

**User Story:** As an evaluator or presenter, I want to turn on a mode with reduced Thresholds, so that I can see the complete flow in a few minutes.

#### Acceptance Criteria

1. WHEN the Person turns on the Demo_Mode, THE FUGA SHALL apply a Demo_Mode Threshold of 15 seconds `[PROVISIONAL: PoC-1/PoC-2]` (D2 open) with Demo_Mode polling of 1 s (4.3) from the next evaluation, without restarting the Monitor_Service or losing Sessions in progress.
   - *Implementation note (20 Nov 2026, B2 device check; criterion unchanged):* verified on the device with Demo_Mode ON: Invitations were published 351 to 635 ms after the 15 s Threshold (two samples, 1 s polling), and the records carry the demo flag. The normal Threshold (the app's minutes) was not waited for and is NOT verified. The normal limits (quiet hours 22:00 to 08:00, daily cap 3, 3 consecutive Rejections, Pause) also applied in Demo_Mode: at the daily cap of 3 and while paused, no further Invitation appeared. D2 stays OPEN.
2. WHILE the Demo_Mode is active, THE FUGA SHALL show a Demo_Mode indicator on every screen and in the Monitor_Service notification, without the Person being able to hide it, and SHALL keep it after restarting the app or the device.
   - *Implementation note (21 Nov 2026; criterion unchanged; built and tested on the PC, NOT verified on the device):* the indicator is the banner "Demo mode: does not represent real usage. Its limits are separate." (English and Spanish) at the top of every main screen, the options screen and the onboarding, plus the service notification text "Demo mode: does not represent real usage. ..." that changes with the mode without restarting detection. History entries made in Demo_Mode carry the "Demo" label (10.4). The Settings explanation says that the Demo profile has its own limits and counters and that they only affect the demonstration (11.5).
3. WHEN the Person turns off the Demo_Mode, THE FUGA SHALL restore the Thresholds configured by the Person, remove the indicator and apply the restored Thresholds from the next evaluation.
4. THE FUGA SHALL store the Demo_Mode Thresholds and the Demo_Mode limits profile (criterion 7) separately from those configured by the Person (RN4).
5. THE FUGA SHALL label the Demo_Mode as a demonstration mode with text that says it does not represent real usage behavior.
6. IF applying or restoring the Thresholds fails, THEN THE FUGA SHALL keep the Thresholds in effect, keep the previous Demo_Mode state and show an error message that says the mode change was not completed.
7. WHILE the Demo_Mode is active, THE FUGA SHALL keep applying the Intervention_Limits of Requirement 8, and MAY apply a separate limits profile that is always visible, clearly marked as Demo_Mode and validated by the same rules as 8.10 and 8.11; THE FUGA SHALL never disable the limits in Demo_Mode. The values of the profile are set in the design and stay within the ranges of 8.10.
   - *Implementation note (21 Nov 2026, owner approval; built and tested on the PC, NOT verified on the device):* the separate profile is built: cap 6, quiet hours 04:00 to 05:00 (start included, end excluded), "Later" 60 minutes, 3 consecutive Rejections. It has its own LimitState (table `demo_limit_state`, Room 8), stored apart from the normal `limit_state` (11.4). Invitations decided in Demo_Mode read and write only the Demo state; others only the normal state; switching the mode never copies, resets or merges counters. A visible action "Reset demo limits" in Settings, available only while Demo_Mode is on and after a confirmation, clears only the Demo state (never History, Arrivals, Intentions, Spaces, observed apps, tags or the normal state); a failure keeps the state (11.6). Limits are never disabled. Details: decisions.md 9.7, design.md "Demo profile as built".
9. THE FUGA SHALL accept the Demo_Mode Threshold of 15 seconds only while the Demo_Mode is active. This value is outside the normal Threshold range of 5 to 120 minutes (1.6) on purpose, SHALL be stored separately from the normal values (11.4), and SHALL never be applied or accepted in normal mode.
8. WHEN the Demo_Mode is active and a Session reaches a reduced Threshold, THE FUGA SHALL mark the Invitation and its record as generated in Demo_Mode.

### Requirement 12: Offline operation

**Scope:** MVP

**User Story:** As a Person, I want FUGA to work without internet, so that I do not depend on external services.

#### Acceptance Criteria

1. THE FUGA SHALL allow completing the main flow of each MVP function without a network connection, with no errors or waits caused by the absence of a network.
2. THE FUGA SHALL not declare the `INTERNET` permission in the manifest of the main build, verifiable by inspecting the resulting manifest.
3. THE FUGA SHALL not require user accounts, own backend or AI services for any MVP function.
4. THE FUGA SHALL not start any outgoing network connection, verifiable by traffic capture during a test session that covers all MVP functions, with a result of 0 packets originated by FUGA.
5. IF a function would require an external resource to operate, THEN THE FUGA SHALL exclude that function from the MVP.

### Requirement 13: Privacy and security

**Scope:** MVP (criteria 13.13 to 13.15 are STRETCH)

**User Story:** As a Person, I want my usage data and my Intentions to stay on my device, so that my privacy is protected.

#### Acceptance Criteria

1. THE FUGA SHALL store the configuration, the Observed_App selection, the Thresholds, the Intentions, the Spaces (name and SHA-256, D15), the Intervention_Limits, the operating state and the History exclusively in the private internal storage of the application, without writing them to shared or external storage.
2. THE FUGA SHALL not include code or dependencies that transmit usage data, Intentions or identifiers off the device; verifiable through 12.2 and 12.4.
3. THE FUGA SHALL declare in its manifest only these permissions: `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `NFC`, `RECEIVE_BOOT_COMPLETED` and `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`; plus `QUERY_ALL_PACKAGES` only if D11 escalates. FUGA does not declare `INTERNET`, `ACTIVITY_RECOGNITION`, `CAMERA` or `SYSTEM_ALERT_WINDOW`.
4. THE FUGA SHALL configure the manifest to exclude its data from automatic cloud backups and device-to-device transfer (`allowBackup` disabled and data extraction rules that exclude both), verifiable by inspecting the manifest and the rules (H7).
5. THE Monitor_Service SHALL process usage events only in memory and SHALL immediately discard events from apps that are not an Observed_App, without persisting or logging them, except for the anonymous "another app in the foreground" signal allowed by 4.10, which carries no app identifier.
6. THE FUGA SHALL not persist raw usage events. Persisted usage-related data: (a) the fields of 10.1 and 10.16; (b) the minimum operating state: timestamp of the last processed event; per Observed_App, the start of the Session in progress, whether it already received an Invitation, and the timestamps needed to apply the interruption tolerance after a process restart (the instant the Observed_App last left the foreground and the instant of the last anonymous "another app in the foreground" signal); the number of Invitations of the Local_Day and the Local_Day it refers to; the consecutive Rejection counter and the Local_Day it refers to; `pausedUntil`; and the Intention offered in the last Invitation. The Session-related part of the operating state is deleted when the Session ends. The specific events to process depend on D2 and PoC-1.
7. THE FUGA SHALL not write to the system logs (logcat) package names, Intention texts, Space names or usage data in the demonstration build.
8. IF a local storage operation fails, THEN THE FUGA SHALL keep the previous data, inform the Person that the operation was not completed and not fall back to any destination off the device.
9. THE FUGA SHALL inform the Person, in Settings or Privacy, that because there are no backups or sync, uninstalling the app or changing device means losing Intentions, Spaces, History and settings (physical tags keep their content, but Spaces must be registered again).
10. THE FUGA SHALL include in the public documentation a statement that NFC validation is a proximity check and not a security mechanism.
11. THE FUGA SHALL apply this MVP baseline protection to Intentions and Space names (D13, closed): private storage (13.1), backup exclusion (13.4), SHA-256 tokens (9.1) and no Intention texts or Space names in logs (13.7). SQLCipher for the whole database is outside the MVP. THE public documentation SHALL state which protection is applied in the shipped build and that Room/SQLite does not encrypt by itself.
12. THE FUGA SHALL declare in the public documentation that Intentions are potentially sensitive data and that they are stored only on the device.
13. WHERE selective encryption is built, THE FUGA SHALL encrypt the Intention text and the Space names at rest with a key held in the Android Keystore, and FOR ALL valid Intention texts and Space names, decrypting the stored value SHALL return the original value (round trip) **[STRETCH, priority]**.
14. WHERE selective encryption is built, IF a stored value cannot be decrypted, THEN THE FUGA SHALL keep the stored data unchanged, show a neutral error message that says the item could not be read, and write no plaintext fallback and no value to the logs **[STRETCH]**.
15. WHERE selective encryption is built, THE FUGA SHALL migrate existing plaintext Intentions and Space names without data loss and SHALL update the public documentation of 13.11 to state that these two fields are encrypted **[STRETCH]**.

### Requirement 14: Accessibility and diverse physical abilities

**Scope:** MVP

**User Story:** As a Person with diverse abilities, I want to use FUGA and respond to its Invitations with my own means, so that I am not excluded.

#### Acceptance Criteria

1. THE FUGA SHALL provide, on all interactive controls of the MVP screens, a non-empty content label that TalkBack announces together with the control role, and a focus order that follows the visual reading order, verifiable by manual review with TalkBack and the accessibility scanner.
2. THE FUGA SHALL use touch targets of at least 48 dp × 48 dp on all interactive controls, with a minimum separation of 8 dp between adjacent targets.
3. THE FUGA SHALL keep a contrast ratio of at least 4.5:1 for normal text and at least 3:1 for large text and graphical components, in light and dark modes, including the Brand_Palette (17.10).
4. WHILE the system font size is set to any value between 100 % and 200 %, THE FUGA SHALL show the text of all main actions in full, without truncating it and with the action reachable (by scrolling if needed), without overlapping other controls or text.
5. THE FUGA SHALL ensure that the Invitation notification, its actions and the options screen can be operated with TalkBack, announcing the Invitation text and each action.
6. WHEN an Invitation is presented, THE FUGA SHALL offer "Later" and "Not now" executable with a single tap and without intermediate confirmation screens, in the notification and on the options screen, without requiring any prior physical action.
7. THE FUGA SHALL not convey any state, error or alert by color alone, and SHALL not depend exclusively on sound or vibration for critical information.
8. THE FUGA SHALL let the Person place the NFC_Tag at any location the Person chooses, without requiring a minimum movement or a specific distance, and SHALL work completely with no registered Space.

### Requirement 15: Platform compatibility

**Scope:** MVP

**User Story:** As a developer, I want a defined minimum platform, so that tests and APIs are bounded.

#### Acceptance Criteria

1. THE FUGA SHALL install and run its functions on Android devices from the target minimum version set in D7 (minSdk 29, API 29+). FUGA is physically validated only on API 36 (Motorola Edge 60 Fusion, D8). THE FUGA SHALL make no claim of API 29 compatibility without a specific test on that API level. IF real incompatibilities appear, THEN raising the minimum to API 33 SHALL be evaluated (D7).
2. IF the device runs an Android version lower than the minimum set in D7, THEN THE FUGA SHALL prevent installation on that device.
3. WHERE the device runs Android 14 (API 34) or higher, THE FUGA SHALL declare in its manifest the foreground service type required for each foreground service (`specialUse` `[PROVISIONAL: PoC-4]`, D10 open). THE FUGA SHALL start that service only from the visible app or from a notification action (4.28) and SHALL declare no other start path as reliable.
4. WHERE the device runs Android 13 (API 33) or higher, WHEN FUGA needs to show notifications and `POST_NOTIFICATIONS` is not granted, THE FUGA SHALL request that permission at runtime through the system dialog.
5. IF the Person denies `POST_NOTIFICATIONS`, THEN THE FUGA SHALL keep running without closing, keep the state and the data, record each Invitation as "not delivered" (7.12) and show the notice of 3.2.
6. THE FUGA SHALL treat the Motorola Edge 60 Fusion with Android 16 (API 36) as the reference device for the PoCs and the demonstration (D8, closed); its specific behavior is checked within the other PoCs (PoC-10 is the manufacturer-settings checklist for that device).

### Requirement 16: InsightProvider extensibility and AI outside the MVP

**Scope:** MVP (criteria 16.7 to 16.10 describe FUTURE behavior)

**User Story:** As a developer, I want the content of Invitations to be obtained through an interface, so that other providers can be added in the future without changing the main flow or offline operation.

#### Acceptance Criteria

1. WHEN FUGA needs the content of an Invitation, THE FUGA SHALL obtain it exclusively through the `InsightProvider` interface, without generating Invitation content by any other path.
2. THE FUGA SHALL include `RuleBasedInsightProvider` as the only active implementation of `InsightProvider` in the MVP.
3. THE FUGA SHALL not include in the main build any AI dependency or the `LocalAiInsightProvider` and `RemoteAiInsightProvider` implementations (D21, closed).
4. IF no implementation of `InsightProvider` other than `RuleBasedInsightProvider` is present, THEN THE FUGA SHALL offer the same Invitations, with the same content and the same flow, without a network connection.
5. THE FUGA SHALL not declare the `INTERNET` permission in the main build (12.2).
6. THE FUGA SHALL apply a time-out of 500 ms (target not measured: the provider call was not built or measured in PoC-2; [PENDING: PoC-2]; also covered by a JVM unit test for 16.6) to the `RuleBasedInsightProvider` call. IF the call returns an error or times out, THEN THE FUGA SHALL continue the main flow without showing the Invitation, without closing the application, without losing the History already recorded, without writing any record and without changing any counter (daily cap, Rejection counter, `pausedUntil` or last offered Intention).
7. WHERE an AI provider is added in the future, THE FUGA SHALL keep it off by default, activate it only through voluntary opt-in by the Person, allow turning it off at any time and invoke it only after an explicit action by the Person on each invocation **[FUTURE]**.
8. WHERE an AI provider is added in the future, THE FUGA SHALL send it only the app, the duration, the selected Intention, the time band and aggregated statistics (no individual History records), and not send the full History nor send it automatically **[FUTURE]**.
9. WHERE an AI provider is added in the future, THE FUGA SHALL keep out of its reach the decisions of when to invite, which Intention to prioritize and what is blocked, so that these decisions stay determined by rules RN8 and RN9 regardless of the provider response **[FUTURE]**.
10. WHERE an online variant is added in the future, THE FUGA SHALL distribute it as a build separate from the main one, with the `INTERNET` permission declared only in it and subject to privacy, compatibility and quality tests before release **[FUTURE]**.

### Requirement 17: Localization and appearance (CU11)

**Scope:** MVP (Portuguese and French are FUTURE)

**User Story:** As a Person, I want to use FUGA in my language and with a light or dark appearance, so that the app is comfortable and readable for me.

#### Acceptance Criteria

1. THE FUGA SHALL keep all user-visible text (screens, notifications, Templates, error messages and accessibility labels) in the Text_Resources of each shipped language from the start, such that a review of the source code finds 0 hard-coded user-visible text literals in the UI, notification or Template code. Templates held in the pure JVM `:domain` module count as Text_Resources: they are per-language resource files loaded from the module classpath through the template source interface of the domain, and the `:domain` module SHALL remain pure JVM with no Android API.
2. THE FUGA SHALL use English as the main app language, meaning that English is the language shown when the system language is not a shipped language (fallback to English), and SHALL use Spanish as the second language (D9).
3. THE FUGA SHALL offer in Settings a Language_Setting option with the values "Use system language" (default), "English" and "Español" (D9). Each value SHALL be labeled in its own language, regardless of the current app language. IF "Use system language" is selected, and the system language is neither English nor Spanish, THEN THE FUGA SHALL show English.
4. WHEN the Person changes the Language_Setting, THE FUGA SHALL persist the choice, apply it to the visible screen within 2 seconds, and keep 100 % of the Intentions, Spaces, History, settings and Sessions in progress unchanged. The text of Intentions and Space names, written by the Person, is not translated. IF persisting the choice fails, THEN THE FUGA SHALL keep the previous language, show an error message indicating that the language could not be changed, and keep all data unchanged.
5. THE FUGA SHALL provide the Invitation Templates and the notification texts (Invitation, service notification and permission notices) in each shipped language as Text_Resources (the Templates in the `:domain` Template files, the other texts in the `:app` Android string resources), with no string falling back to another language in any shipped language.
6. THE FUGA SHALL apply the neutrality rules (6.10, 7.4, 10.5) to the texts of every shipped language, including the Spanish equivalents of the forbidden terms (for example "éxito", "fracaso", "cumplimiento", "racha", "penalización"). Verification: an automated check of both sets of Text_Resources (the Android string resources and the Template files) of each shipped language finds 0 occurrences of the forbidden terms of that language.
7. THE FUGA SHALL offer in Settings a Theme_Mode option with the values light, dark and system. WHEN the Person changes the Theme_Mode, THE FUGA SHALL persist the choice and apply it to the visible screen within 2 seconds, without restarting the Monitor_Service. WHILE the Theme_Mode is system, THE FUGA SHALL follow the device's light or dark setting, including when it changes while the app is open. Default Theme_Mode on first launch: system.
8. THE FUGA SHALL use as the Brand_Palette the four fixed Landscape token sets Bosque (default), Mar, Páramo and Atardecer, each with the 15 color roles of the design defined explicitly in the light and dark Theme_Modes (design, "Color tokens"), and no other palette; D26 supersedes D25. Usage rules: (a) `primario` (the green or landscape accent) is the color of actions and of the active state; (b) `intencion` (violet) is used only for content that belongs to the Person's Intention; (c) `error` is used only in destructive confirmations and real errors; (d) no color is the only carrier of a meaning (text or icon always accompanies it); (e) there are no decorative gradients, except the sky of the Claro.
9. THE FUGA SHALL offer in Settings exactly these appearance and language options: Theme_Mode (system, light, dark), Landscape_Setting (Bosque, Mar, Páramo, Atardecer) and Language_Setting. THE FUGA SHALL not offer a free color picker and SHALL not use dynamic color (Material You).
10. THE FUGA SHALL keep every color role explicit for each Landscape and Theme_Mode and SHALL meet 14.3 in all 8 combinations (4 Landscapes x 2 Theme_Modes) for the closed list of color pairs named in the design ("Contrast matrix"): text at least 4.5:1; graphics, field borders and focus borders at least 3:1. The `ContrastTest` over that list is authoritative over any value written in a document. The 1 dp border of text fields SHALL use `contornoCampo` (at least 3:1 against `fondo`, `superficie` and `superficieElevada`); `contorno` is only for dividers and the History line. The navigation indicator pill is decorative and is excluded from the 3:1 test; the selected destination SHALL be carried by the filled icon, the icon in `primario` (at least 4.5:1 on `primarioSuave`, because it accompanies a label) and the label (at least 4.5:1), and a test of icon and label replaces the former 3:1 test of the indicator. IF a token fails 14.3 in a Landscape and mode, THEN THE FUGA SHALL adjust that token and SHALL NOT relax the rule. Dividers, the History line, the ridges and the light disc of the Claro are decorative and carry no information.
11. WHERE a language other than English and Spanish is requested, THE FUGA SHALL treat Portuguese and French as outside the MVP and SHALL not offer them in the Language_Setting [FUTURE].
12. WHEN the Person changes the Language_Setting while an Invitation is pending, THE FUGA SHALL keep the already published notification text unchanged, show the options screen and later texts in the new language, and keep the Invitation record unaffected (same state, same Session, same timestamps).
13. WHEN the app starts, THE FUGA SHALL apply the persisted Language_Setting and Theme_Mode before showing the first screen, so that no screen is shown in a different language or mode. IF a persisted value is missing or not one of the valid values, THEN THE FUGA SHALL use the default (Use system language, with English if the system language is not shipped; Theme_Mode system) without showing an error.
14. THE FUGA SHALL pass an automated parity check between English and Spanish for each of the two sets of Text_Resources (the Android string resources of `:app` and the Template files of `:domain`), verifying that both languages have the same keys, the same placeholders (`<app>`, `<n>`, `<intention>`) for each key, and no empty values.
15. WHEN the Person changes the Landscape_Setting, THE FUGA SHALL persist the choice (DataStore key `landscape`, default Bosque), apply it to the visible screen within 2 seconds without relaunching the activity and without restarting the Monitor_Service, and keep Theme_Mode independent of it (any Landscape with any Theme_Mode). The Landscape_Setting SHALL NOT change detection, NFC, Invitations, Arrivals, the History or any stored data. WHEN the app starts, THE FUGA SHALL apply the persisted Landscape_Setting before showing the first screen; IF the persisted value is missing or invalid, THEN THE FUGA SHALL use Bosque without showing an error; IF persisting fails, THEN THE FUGA SHALL keep the previous Landscape and show a neutral message. Phase P1 for Mar, Páramo, Atardecer and the selector (D28, D31).
16. THE FUGA SHALL package its fonts locally in the app resources under the SIL Open Font License 1.1 with the license notices shipped, SHALL NOT use downloadable fonts and SHALL NOT add a dependency for them. Figtree SHALL be used for the text of the app and a static instance of Fraunces (weight 400, SOFT 100, WONK 0, one optical size, Latin subset including the Spanish glyphs) SHALL be used only for the text of Intentions and for the names of Spaces that the Person wrote (D27). Verification: a resource check that the font files and the license notices exist, and a manual glyph check of the Spanish characters.
17. THE FUGA SHALL treat the Claro illustration on Home as decorative: it SHALL be hidden from accessibility services (`clearAndSetSemantics`), SHALL carry no information, and the detection state SHALL be communicated by text (the state chip) and by a polite live region when it changes. The position of its light SHALL be computed from the injected Clock when the screen is shown and at most once every 15 minutes while visible, with no continuous animation; the light level SHALL change over 400 ms between active and stopped.
18. WHEN the system animation duration scale is 0, THE FUGA SHALL reduce all its animations to 0 ms and SHALL communicate the same state (the light of the Claro changes without a transition and the Arrival ring appears already settled). The only animations FUGA uses are those of the visual direction (light of the Claro 400 ms, Arrival ring 900 ms once, tab change 240 ms, dialogs 240 ms, standard fade of the Invitation and standard ripple); none uses bounce or springs.

**Informative note: color tokens and contrast (calculation of 28 Nov 2026; the `ContrastTest` is authoritative).** The complete token tables (15 roles x 4 Landscapes x 2 modes) and the contrast matrix (26 pairs x 8 combinations; every pair passes; minimum 3.13:1 for field borders, 4.93:1 for the primary icon on the soft primary and 5.14:1 for the error color) are in `design.md`, sections "Color tokens" and "Contrast matrix". The thresholds are 4.5:1 for normal text and 3:1 for graphics and borders (14.3). The earlier D25 portfolio palette and its derived variants are SUPERSEDED (D26, 28 Nov 2026) and are not used by any criterion; they remain only as history in `decisions.md`, section 4.11.

### Requirement 18: Rato (time at a Space or with an Intention)

**Scope:** MVP (decision D32, approved by the owner on 28 Nov 2026). Criteria marked `[FUTURE]` are out of the MVP. The 17 points D32-N1 to D32-N17 were APPROVED by the owner on 28 Nov 2026 (`decisions.md` 4.15, `docs/rato-reconciliation.md`); N8 and N9 changed from the recommendation. The tags `[APPROVED: D32-Nx]` below record that approval.

**User Story:** As a Person, I want to note how long I stay at a Space or with an Intention that I chose, so that the moment after an Arrival has a calm continuation, without goals, scores or judgments.

#### Acceptance Criteria

1. WHEN an Arrival is recorded (9.4) and the Person has at least one active Intention, THE FUGA SHALL offer two actions next to the Arrival confirmation: "Start a Rato" and "Just log the arrival" (Spanish "Empezar un rato" and "Solo registrar la llegada"), keeping the ring, the haptic confirmation, the polite live region and the discreet style of 9.17. Neither action is mandatory. The offer is non-modal, does not block the rest of the screen and is not a notification. WHILE the offer is shown, THE FUGA SHALL NOT close it after a time limit; it closes when the Person chooses an action or leaves the screen `[APPROVED: D32-N2]`. WHEN no Rato can be started (a Rato is already active, or no active Intention exists), THE FUGA SHALL show only the existing confirmation of about 3 s (9.17, F10) without actions.
2. WHEN the Person chooses "Just log the arrival" or leaves the screen without choosing, THE FUGA SHALL create no Rato and leave the Arrival exactly as recorded by 9.4.
3. THE FUGA SHALL keep at most one active Rato (a Rato with no end) at any time. THE FUGA SHALL check and write inside one Room transaction. IF a Rato is already active when another start is requested, THEN THE FUGA SHALL change nothing and show that a Rato is in progress.
4. WHEN the Person chooses "Start a Rato" on the Arrival offer, THE FUGA SHALL create the Rato with the Space of the Arrival, the Arrival id, `started_by = NFC`, and the Intention linked to the Space; IF the Space has no linked Intention, THE FUGA SHALL use the most recently created active Intention `[APPROVED: D32-N12]`; IF there is none, THE FUGA SHALL NOT offer the Rato.
5. WHERE Home shows an active Intention and no Rato is active, THE FUGA SHALL offer a visible SECONDARY tonal action "Start a Rato" (`primarioSuave`, not a text action and never the primary action) `[APPROVED: D32-N8, changed from the recommendation]`; WHEN the Person chooses it, THE FUGA SHALL create a Rato with no Space and `started_by = MANUAL`, using the single active Intention, or asking the Person to choose one from a bottom sheet when there are several `[APPROVED: D32-N12]`.
6. WHILE a Rato is active, THE FUGA SHALL show on Home the protagonist Intention, one line with the Space name (if any), the start time and the elapsed minutes, and SHALL make "End the Rato" the only PRIMARY (filled `primario`) action and SHALL NOT show "Start a Rato"; the state of the detection SHALL be a quiet chip and "Stop detection" SHALL keep its outlined style `[APPROVED: D32-N8]`. THE FUGA SHALL provide an active-Rato screen reached from Home that is a route and NOT a sixth bottom-bar destination (D30) `[APPROVED: D32-N17]`; leaving it SHALL NOT end the Rato.
7. THE FUGA SHALL keep the start instant in Room as the single source of truth for an active Rato. THE FUGA SHALL keep the Rato active after the app is closed. THE FUGA SHALL NOT use a foreground service, a notification, a chronometer or a new permission for the Rato (13.3 is unchanged).
8. THE FUGA SHALL show the Rato time in whole minutes only ("42 min", "1 h 05 min", and "Less than 1 min" below one minute), never in seconds, SHALL refresh it at most once a minute, SHALL NOT use animated counters, and SHALL NOT expose it as a live region; the accessibility description of the time SHALL be updated for when the Person focuses it.
9. WHEN the Person chooses "End the Rato", THE FUGA SHALL close the Rato with `ended_by = MANUAL`, `ended_at` from the injected Clock and `duration_seconds = max(0, end - start)`, available at any time even when NFC is off, and show a brief non-blocking confirmation with a polite live region that names the minutes and the Space or Intention ("Rato ended: 42 min at <Space>") without praise or comparison, with no "Done" button and no extra sound, closing by itself after about 3 s `[APPROVED: D32-N16]`.
10. WHEN a registered tag of the Space where the active Rato started is read, THE FUGA SHALL end that Rato with `ended_by = NFC` and SHALL NOT record a new Arrival for that read (an exception to 9.4) `[APPROVED: D32-N13]`.
11. THE FUGA SHALL apply the Arrival debounce of 9.17 (same Space, less than 5 s, monotonic time, `[PROVISIONAL]`) to Rato starts and ends, so a repeated delivery of one touch neither starts a Rato nor ends the one just started.
12. WHILE a Rato is active, THE FUGA SHALL generate no Invitation: THE InsightEngine planner SHALL return a Skip with the reason `RATO_ACTIVE`, evaluated after `NO_ACTIVE_INTENTION` and `NOT_PROLONGED` and before the Intervention_Limits, SHALL change no counter or Pause, and SHALL persist nothing (10.17); the suppressed evaluation is NOT recorded as rejected or ignored. The rule SHALL apply to the normal profile and to Demo_Mode `[APPROVED: D32-N4]`.
13. WHEN a Rato is created and closed, THE FUGA SHALL store: start and end instants (epoch milliseconds UTC), duration in seconds, `started_by` (NFC or MANUAL), `ended_by` (NFC, MANUAL or AUTO_CAP), the `unclosed` flag, the Intention id and the Space id (both nullable), the Arrival id (nullable) and a copy of the Intention text and of the Space name `[APPROVED: D32-N14]`; the copies are erased by "Delete history" (10.6, 10.7) or by the 90-day retention. THE History row of a closed Rato SHALL NOT change when the Intention is edited, archived or deleted or when the Space is renamed or deleted. THE FUGA SHALL NOT write the copies to any log.
14. THE FUGA SHALL show a closed Rato that has no Arrival as one History entry in THREE lines (row format approved provisionally by the owner for delivery, 29 Nov 2026, D32-N7): (1) the kind "Rato" (English "Stay") with the time of day at the end of the line; (2) the Intention text copy, in Fraunces and never truncated (a Rato that has a Space copy, whose Arrival was removed by retention, shows the Space name copy in this line); (3) "Tiempo: 42 min" (English "Time: 42 min"), "Tiempo: Menos de 1 min" (English "Time: Less than 1 min") or, for an `unclosed` Rato, "Rato sin cerrar" (English "Unfinished stay") without the 12 hours. The spoken sentence of the row is one sentence: the full date and time, "Rato", "Intención: <text>" (or "Espacio: <name>") and "Tiempo: 42 min". It is in the order of 10.17, with the label "Demo" when it was started in Demo_Mode (10.4). An active Rato SHALL NOT be listed.
15. WHEN a closed Rato has an Arrival, THE FUGA SHALL show ONE History entry for that Arrival that adds the duration as one more line of the Arrival row (the Space name, then "After an Invitation" when linked, then "Time: 42 min" / "Tiempo: 42 min"), SHALL keep "After an Invitation" when the Arrival is linked (10.16), and SHALL NOT show a second entry for the same Rato. The Arrival stays an entry (10.16) and the link rule of DD3 does not change `[APPROVED: D32-N7]`. A manual Rato has its own entry. The behavior of 18.14 and 18.15 (three lines for a manual Rato, Space and duration on the Arrival row for a Rato started from NFC, Space name copy on line 2 when the Arrival was purged) is approved provisionally by the owner for delivery (29 Nov 2026).
16. WHEN a Rato lasts less than 60 seconds, THE FUGA SHALL save it and show "Less than 1 min"; there is no discard, no Undo, no achievement and no statistic `[APPROVED: D32-N5]`.
17. WHEN a tag of another Space is read while a Rato is active, THE FUGA SHALL record the Arrival as in 9.4, keep the active Rato unchanged and show no prompt, only the neutral Arrival confirmation. The same applies to any tag while a Rato with no Space is active `[APPROVED: D32-N6]`.
18. THE FUGA SHALL set the Demo flag of a Rato from the Arrival that started it (for a manual start, from the Demo_Mode in effect), and Demo and real Rato rows SHALL never be mixed in a count `[APPROVED: D32-N15]`.
19. WHEN the Person deletes the History (10.6, 10.7), THE FUGA SHALL also delete every closed Rato in the same transaction. WHEN a closed Rato starts more than 90 days before the check, THE FUGA SHALL delete it (10.8). Neither operation SHALL delete or end the active Rato.
20. THE FUGA SHALL word every Rato text as time at a Space or with an Intention and SHALL NOT state or imply that an activity was done (no "you read", no "you trained"), SHALL contain no praise, comparison, goal, streak, score or percentage, and SHALL pass the neutrality check of 17.6 in English and Spanish. The forbidden wording includes "leíste", "you read", "lo lograste", "buen trabajo", "completaste" and equivalents `[APPROVED: D32-N10]`. The English interface label is "Stay" and the Spanish label is "Rato"; "Session" is never the product name of a Rato `[APPROVED: D32-N1]`.
21. THE FUGA SHALL meet 14.1 to 14.6 for every Rato control and screen: targets of at least 48 dp (56 dp for the primary action), font scale 2.0 without clipping, heading semantics, one primary action per screen and state, no state carried by color alone, reduced motion, and TalkBack announcing "Rato started" and "Rato ended, <n> minutes" once. THE FUGA SHALL add no animation beyond those of 17.18.
22. THE FUGA SHALL NOT build in this scope `[FUTURE: Rato v2]`: the 3-hour reminder, notes, hiding the time, the chronometer notification, the weekly phrase (see 10.21 and D29), statistics, pause, change of Space during a Rato, advanced recovery after a device restart, categories, goals, streaks and any gamification.
23. THE FUGA SHALL keep the Rato entirely local: no INTERNET, no backend, no AI, no export, and no new entry in the manifest permission list (13.3). The backup exclusions of 13.x apply to the new table.
24. WHEN the app evaluates the active Rato (on opening, on the minute refresh and on any read or write of the Rato) AND the Rato has been active for 12 hours or more by the injected Clock, THE FUGA SHALL close it with `ended_by = AUTO_CAP`, `unclosed = true`, `ended_at = started_at + 12 hours` and `duration_seconds = 43200`, in one Room transaction, and SHALL show it as "Unfinished stay" (Spanish "Rato sin cerrar") in the History; it is excluded from any weekly phrase (D29). This needs no service, no alarm and no notification. A Rato active for 12 h minus 1 ms stays active. `[APPROVED: D32-N9, changed from the recommendation]`.

## Business rules

| ID | Rule |
|---|---|
| RN1 | Every Invitation is voluntary. "Not now" is a valid response; it blocks nothing and carries no judgment. Its only effect is to count as a Rejection (RN11). |
| RN2 | At most one Invitation per Session. |
| RN3 | The intervention is limited to a notification; never accessibility services, `fullScreenIntent` or overlay. |
| RN4 | Demo_Mode Thresholds and its limits profile are never mixed with those of normal mode. |
| RN5 | No usage data or Intention text leaves the device. |
| RN6 | No backup, export or sync of data in the MVP. |
| RN7 | NFC records proximity, not activity. |
| RN8 | The rules engine is deterministic and is the only component that decides when to invite. |
| RN9 | AI, when it exists, does not decide. |
| RN10 | The Intervention_Limits take priority over any other logic and cannot be turned off completely. |
| RN11 | Rejection and "Later" semantics (D18): "not now" and an ignored Invitation are Rejections; "not delivered" and "later" are not. "Later" activates a 60-minute Pause. Three consecutive Rejections block Invitations until 00:00:00 of the next Local_Day. The Rejection counter resets at the start of the next Local_Day and when an Intention is chosen. A Pause is stored in a single `pausedUntil` and a longer Pause is never shortened. |
| RN12 | No Invitation without an active Intention (D16). The InsightEngine returns a Skip with the reason `NO_ACTIVE_INTENTION`. |

## Edge cases

| ID | Case | Expected behavior |
|---|---|---|
| CL1 | Switch between two Observed_Apps | Each app is evaluated in its own Session (4.15); the 30-second tolerance applies to each. The limit of one Invitation per Session applies to each Session. Initial target (D2), to be validated by PoC-1 and PoC-2. |
| CL2 | Screen off during the Session | Screen off ends the Session, with no tolerance (4.14). Initial target (D2), to be validated by PoC-1 and PoC-2. |
| CL3 | Brief interruption (for example, a call) | Leaving the Observed_App and returning within 30 seconds does not end the Session (4.13). Initial target (D2), to be validated by PoC-1 and PoC-2. |
| CL4 | Device restart | An idempotent BOOT_COMPLETED receiver attempts a start if permissions and selection exist; the start may be refused and reboot resume is not promised (PoC-5 not executed); the state "Detection stopped" is the fallback (4.32). |
| CL5 | Cloned tag | Accepted; documented as a limitation (9.11, 13.10). |
| CL6 | Do Not Disturb, heads-up not shown, notifications turned off, or foreign notification ids | FUGA never relies on heads-up (7.19). If notifications are off, the Invitation is "not delivered", detected before posting (7.12). If published, expiry (`setTimeoutAfter`) or swipe fires the delete intent and "ignored" is recorded, which counts as a Rejection; it is not retried (7.11). After a force-stop, pending Invitations are reconciled at service start (7.17). Ids FUGA did not post are ignored (7.18). `[PROVISIONAL: PoC-7]` |
| CL7 | Service terminated by the system, a crash, force-stop or the "Restricted" background setting | The heartbeat becomes stale and the home screen shows "Detection stopped" or "Restricted" (4.26, 4.27, 4.33, 4.35); restart is offered from the visible app or a valid notification action (4.29); `START_STICKY` gives no recovery time (4.30); force-stop is never recovered automatically (4.31). `[PROVISIONAL: PoC-4]` |
| CL8 | Time zone or clock change | Durations use monotonic time when possible; Local_Day and quiet hours use the local time in effect (8.12). |
| CL9 | Intention deleted or archived while an Invitation is pending | It is excluded from the options (7.15); if no alternatives remain, a neutral message is shown and the Invitation is closed without a Rejection; the record shows "Intention deleted" for a deleted Intention (10.14). |
| CL10 | Zero active Intentions | The InsightEngine returns a Skip with the reason `NO_ACTIVE_INTENTION` and no Invitation is generated (6.7); the home screen explains how to enable the personal experience (3.7). |
| CL11 | Tag read with FUGA closed | The system opens FUGA through the `NDEF_DISCOVERED` filter (9.13, H12; `[PROVISIONAL: PoC-8]`, reference device, probe). No foreground-dispatch override may be left registered (D15-N1, approved 14 Nov 2026). Fallback: open FUGA first. |
| CL12 | Language change while an Invitation is pending | The published notification keeps its text; later screens use the new language; no data is lost (17.12). |
| CL13 | "Later" while a longer Pause is in effect | `pausedUntil` keeps the later instant; the Pause is not shortened (8.5). |
| CL14 | Provider time-out or error | No Invitation, no record and no counter change (16.6). |
| CL15 | Process restart in the middle of a Session | The persisted timestamps allow applying the interruption tolerance (4.7, 13.6). |

## Traceability matrix

| Scope item | Label | Use cases | Requirements |
|---|---|---|---|
| 1. Observed apps and Threshold | MVP | CU1 | 1 |
| 2. Onboarding and permissions | MVP | CU2 | 2, 3 |
| 3. Intentions | MVP | CU3 | 5 |
| 4. Service and Sessions | MVP | CU4 | 4 |
| 5. InsightEngine and InsightProvider | MVP | CU4 | 6, 16 |
| 6. Invitation | MVP | CU4, CU5 | 7 |
| 7. Intervention limits | MVP | CU8 | 8 |
| 8. Spaces and Arrival | MVP | CU6, CU7 | 9 |
| 9. History | MVP | CU9 | 10 |
| 10. Demo mode | MVP | CU10 | 11 |
| 11. Offline operation | MVP | all | 12 |
| 12. Localization and appearance | MVP | CU11 | 17 |
| 12b. Rato (time at a Space or with an Intention; D32; v2 items are FUTURE) | MVP | CU6, CU7, CU9 | 18 |
| 13. Open associated app | STRETCH | CU5 | 7.8, 7.16 |
| 14. 7-day descriptive view | STRETCH | CU9 | 10.18 to 10.20 |
| 15. Selective encryption | STRETCH | CU3, CU6 | 13.13 to 13.15 |
| 16. Own neutral demo app (`:demo-feed`, D24) | Demo infrastructure | none | None (not a requirement of FUGA) |
| Cross-cutting | MVP | none | 13, 14, 15, 16, 17 |

## Proofs of concept that condition requirements

All run on the Motorola Edge 60 Fusion (Android 16, D8). **Status:** PoC-1, PoC-2, PoC-4 and PoC-7 have provisional results (sources: `poc/results/poc-4-service-survival.md` and `poc/results/poc-7-notifications.md`; single device, API 36); the others are Pending: not executed. Provisional results are not approved decisions and close nothing: D2, D10, D12 and D17 stay open. Critical PoCs block the design and implementation gates; non-critical PoCs are verified during implementation with the stated fallback. Only tasks that truly depend on a critical PoC may say "Blocked by PoC-n". PoC-10 is only a checklist of Motorola manufacturer settings; its former measurements moved to PoC-7 (7.5) and PoC-2 (10.1, 16.6).

| PoC | Question | Affected requirements | Critical | Fallback | Status |
|---|---|---|---|---|---|
| PoC-1 | Which `UsageEvents` events are needed to reconstruct Sessions and which polling interval is viable? | 4.3, 13.6, D2 | yes | Coarse detection by foreground time per window; reframe the demo | Pending: not executed |
| PoC-2 | What is the real detection latency from the moment the Threshold is reached? | 4.9, 10.1, 11.1, 16.6 | yes | Raise the default Threshold; explain latency in the demo | Pending: not executed |
| PoC-3 | What is the battery cost of polling and of the service? | 4.3, A3 | no | Longer interval or polling only with the screen on | Pending: not executed |
| PoC-4 | Does the `specialUse` service survive with and without the Battery_Exemption and with the screen off? | 4.1, 4.7, 4.12, 4.26 to 4.35, 3.3, 3.8, 15.3, CL4, CL7 | yes | "Detection stopped" state; demo with exemption and charged device | Provisional result (8 Nov 2026), D10 and D12 open; see limitations below |
| PoC-5 | Does the service resume after a device restart through BOOT_COMPLETED? | 4.7, CL4 | no | "Detection stopped" with manual restart (4.12) | Pending: not executed |
| PoC-6 | How do the grant of the Usage_Permission, notifications and battery exemption work, and what happens when they are revoked with the service active? | 2.9, 2.10, 3.3, 3.4, 3.5 | no | State detected when the app opens | Executed in part on 9 Nov 2026 with the real app and no service, provisional (`poc/results/poc-6-permissions.md`); the service case (60 s and 5 s targets) is still pending |
| PoC-7 | How does the notification behave (discretion, heads-up, Do Not Disturb, importance levels, notifications turned off, truncation) and what is its expiry time? | 4.1, 7.1, 7.2, 7.3, 7.5, 7.11, 7.12, 7.17 to 7.19, CL6, D17 | yes | The Invitation lives in the shade; the demo does not depend on heads-up | Provisional result (8 Nov 2026), D17 open; see limitations below |
| PoC-8 | Is NDEF written and read reliably, with the app closed and with several tags? What wait time and maximum number of Spaces? | 9.1, 9.4, 9.7, 9.10, 9.13, 9.16, 9.18 to 9.20, H12 | yes | Arrival only with FUGA open (reader mode while visible); demo adapted | Executed 14 Nov 2026 with the probe, provisional (`poc/results/poc-8-nfc.md`): 45-byte message fits 492 bytes; 2 of 10 coins refuse writes; closed and background reads work through `NDEF_DISCOVERED` after a stale override was cleared; Arrival message median 75 ms; wait time still provisional (30 s, owner); maximum Spaces closed by the owner on 15 Nov 2026 (5, D15-N2); lock screen not tested |
| PoC-9 | Does `<queries>` list the relevant apps with a launcher without `QUERY_ALL_PACKAGES`, and with what delay does it reflect uninstalls? | 1.1, 1.9, D11 | no | Escalate to `QUERY_ALL_PACKAGES` | Pending: not executed |
| PoC-10 | Which manufacturer settings of the Motorola Edge 60 Fusion with Android 16 affect the other PoCs? (checklist only; its measurements moved to PoC-7 and PoC-2) | 15.6 | no | Document the device setup guide; revise deadlines | Pending: not executed |
| PoC-11 | Local-AI compatibility research (ML Kit GenAI Prompt API). Research only, not a requirement. | 16, H13 | no | Local route discarded; AI stays a remote opt-in future extension | Pending: not executed |

### Provisional measurement limitations (PoC-4 and PoC-7, 8 November 2026)

- All PoC-4 runs had the USB cable connected, so the CPU never suspended. Real unplugged battery cost and multi-hour Doze are not measured (PoC-3 pending).
- PoC-5 (device reboot) was not executed; reboot resume is not promised.
- Force-stop is never recovered automatically; detection resumes only when the Person opens FUGA.
- The "Restricted" background setting stopped the running service about 1 minute after it was applied and refused restarts from the background; `startForeground()` was then refused without an exception in the app. Detection state is therefore based on heartbeat age (4.26, 4.27).
- `START_STICKY` restarts (1.4, 4.5 and 16.5 s after `kill -9`; about 65 s after a crash; n=3, growing backoff) guarantee no recovery time.
- No `specialUse` time limit was observed in 35 minutes; this is not a proof (4.1).
- `ActivityManager.isBackgroundRestricted()` and `ApplicationExitInfo` are inferred from documentation and not yet tested.
- PoC-7: lock screen, audible check, shade under Do Not Disturb, cold start and reboot were not measured; real finger taps on the notification actions still need a manual check; choosing "Default" in the system channel settings re-enables the default sound (7.2).
- Single reference device (Android 16 / API 36), single OS build.

## Classification of technical claims

### Verified (official or third-party source consulted)

| ID | Claim | Source |
|---|---|---|
| V1 | Android 14+ requires declaring the foreground service type and the `FOREGROUND_SERVICE_<TYPE>` permission. | developer.android.com/develop/background-work/services/fgs/service-types |
| V2 | `specialUse` requires `FOREGROUND_SERVICE_SPECIAL_USE`, with no runtime prerequisites, with an explanation property that Google Play reviews. | same source as V1 |
| V3 | A foreground service can be started from the background after BOOT_COMPLETED, after a user action on a notification, or if the user disabled battery optimization. | developer.android.com/develop/background-work/services/fgs/restrictions-bg-start |
| V4 | Google Play requires declaring foreground service types. | support.google.com/googleplay/android-developer/answer/13392821 |
| V5 | `QUERY_ALL_PACKAGES` is subject to Google Play approval; the documentation recommends `<queries>` first. | developer.android.com/training/package-visibility |
| V6 | `queryUsageStats` is aggregated; `queryEvents` delivers events; there is no "app opened" callback; WorkManager has a 15-minute minimum; background activity launch restrictions exist. | developer.android.com/guide/components/activities/secure-bal |
| V7 | Deadline: 4 December 2026, 2:00 PM PT; Submission Period starts 30 October 2026, 9:00 AM PT; eligibility and delivery requirements as summarized from the official rules. | kiroween.devpost.com/rules (summary in docs/verified-rules.md); kiro.dev/events |
| V8 | Moto Unplugged is a manufacturer feature that hides apps and notifications. | help.motorola.com |
| V9 | Grayscale requires `WRITE_SECURE_SETTINGS` granted through ADB, according to several open-source projects (third-party source, not official documentation). | open-source projects |
| V10 | A launcher declares the HOME category and requires consent through RoleManager. | developer.android.com (RoleManager) |
| V11 | The ML Kit GenAI Prompt API over Gemini Nano (AICore) exists, API 26+, with availability limited to compatible devices. | developers.google.com/ml-kit/genai/prompt/android |

### Hypothesis (unverified)

H9 is not used.

| ID | Hypothesis |
|---|---|
| H1 | `PACKAGE_USAGE_STATS` is granted in Settings > Usage access and checked with AppOpsManager. |
| H2 | A `<queries>` declaration with a MAIN/LAUNCHER intent lists the apps with a launcher. |
| H3 | `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` allows a direct dialog; the Settings list is the alternative. |
| H4 | `specialUse` has no runtime limit. |
| H5 | Since Android 12 a terminated service does not restart on its own from the background, except for the exemptions of V3. |
| H6 | Revoking usage access may terminate the app process. |
| H7 | `allowBackup` disabled and `dataExtractionRules` that exclude cloud and transfer prevent automatic copies. |
| H8 | System storage encryption protects with the device locked, not against root, an unlocked device or debuggable builds. |
| H10 | Whether the notification appears as heads-up depends on the channel, Do Not Disturb and the manufacturer. |
| H11 | The retention of system usage data limits the query depth. |
| H12 | An NDEF tag can open or dispatch FUGA with the app closed. (Provisional evidence, PoC-8, 14 Nov 2026: observed with the probe on the reference device; not yet verified with FUGA.) |
| H13 | The Motorola Edge 60 Fusion may not be supported by Gemini Nano (unverified, research only). |

### Requires PoC

| Claim | PoC | Related hypotheses |
|---|---|---|
| Events and Session reconstruction | PoC-1 | H11 |
| Detection latency | PoC-2 | none |
| Battery consumption | PoC-3 | none |
| `specialUse` service and survival | PoC-4 | H4, H5 |
| Resume after restart | PoC-5 | H5 |
| Permissions and revocation | PoC-6 | H1, H3, H6 |
| Notifications, heads-up, Do Not Disturb | PoC-7 | H10 |
| NFC/NDEF, app closed, several tags | PoC-8 | H12 |
| Listing with `<queries>` | PoC-9 | H2 |
| Behavior of the Motorola Edge 60 Fusion with Android 16 | PoC-10 | none |
| Local-AI compatibility (research only) | PoC-11 | H13 |

## Decisions

The detail of each decision (rationale, evidence, impact) is in `decisions.md`; its statuses are mirrored here exactly. This table only reflects the status and the requirements that depend on it. The open items are listed in "Open items" below.

| ID | Decision | Status | Label | Affected requirements |
|---|---|---|---|---|
| D1 | Native Kotlin + Jetpack Compose, Android only | Closed | MVP | 14, 15 |
| D2 | Definition of a prolonged Session. Initial targets: same Observed_App; default Threshold 15 minutes, range 5 to 120 minutes; 30-second tolerance for brief interruptions; screen off ends the Session; Demo_Mode Threshold 15 seconds, separate and valid only in Demo_Mode | Initial targets, to be validated by PoC-1 and PoC-2 | MVP | 1.6, 1.7, 4.13 to 4.16, 11.1, 11.9, CL1 to CL3 |
| D3 | No overlay, accessibility service or `fullScreenIntent` | Closed | MVP | 7.14, RN3, 13.3 |
| D4 | No steps or QR | Closed (removed) | Out of scope | 13.3 |
| D5 | Category Frankenstein, with the thesis | Closed | MVP | Introduction |
| D6 | Distribution by APK (GitHub Release) | Closed | MVP | Introduction |
| D7 | Target minSdk 29 (API 29+); physically validated only on API 36 (Motorola Edge 60 Fusion); no claim of API 29 compatibility without a specific test; raising to API 33 is evaluated on real incompatibilities | Target (validated only on API 36) | MVP | 15.1, 15.2 |
| D8 | Motorola Edge 60 Fusion, Android 16, NFC available | Closed | MVP | 15.6, PoC |
| D9 | Language and appearance: English main, Spanish second (Portuguese and French FUTURE), all strings externalized, fallback to English for other system languages, Settings language option (Use system language [default], English, Español), Theme_Mode default System, Brand_Palette as four Landscapes (D26, D28), light/dark/system | Closed | MVP | 17, 14.3, all |
| D10 | Foreground service of type `specialUse`, a provisional option closed only after PoC-4; no promise of automatic survival; "detection stopped" is the fallback | Provisional (until PoC-4) | MVP | 4.1, 4.12, 15.3 |
| D11 | `<queries>` instead of `QUERY_ALL_PACKAGES` | Proposed | MVP | 1.1, 13.3 |
| D12 | Voluntary battery exemption: explained before it is requested; the Person may decline; FUGA keeps working | Open (to be confirmed with PoC-4 data) | MVP | 2.1, 2.11, 3.3 |
| D13 | Data protection: MVP baseline; STRETCH selective encryption with Android Keystore; SQLCipher out of the MVP | Closed | MVP + STRETCH | 5.8, 10.2, 13.1, 13.4, 13.7, 13.11 to 13.15 |
| D14 | History retention of 90 days | Closed | MVP | 10.6, 10.7, 10.8 |
| D15 | SHA-256 of the NFC token | Closed | MVP | 9.1, 13.1, 13.10 |
| D16 | No active Intention means no Invitation | Closed | MVP | 3.7, 5.10, 6.7, 7.15, 14.6, CL10, RN12 |
| D17 | Notification discretion (default importance, no sound, no vibration, no reliance on heads-up, the Invitation stays in the shade; service notification at minimum importance); final value depends on PoC-7 | Initial hypothesis | MVP | 4.1, 7.1, 7.2, 7.13 |
| D18 | Intervention limits and Rejection semantics (daily cap 1 to 6, default 3; quiet hours 1 to 12 hours, default 22:00 to 08:00; Person-chosen Pause 15 to 240 minutes or until the end of the day; "Later" = fixed 60-minute Pause; "Not now" and an ignored Invitation are Rejections; "not delivered" is not; 3 consecutive Rejections block until the next Local_Day; the counter resets at the change of Local_Day or when an Intention is chosen; Demo_Mode may have a separate, always visible profile and never disables the limits) | Closed | MVP | 7.9, 8, 11.7, RN11 |
| D19 | Intention of at most 80 characters; at most 5 active; at most 3 options shown at once; one optional preferred Intention per Observed_App | Closed | MVP | 5.1 to 5.4, 5.12, 5.13, 7.3, 7.6, 1.8 |
| D20 | 7-day descriptive view; out of the MVP, not built before the core is complete and stable | Closed | STRETCH | 10.18 to 10.20 |
| D21 | AI as a future extension, outside the MVP | Closed | FUTURE | 16 |
| D22 | Optional Observed_App → preferred Intention; optional Space → Intention; rotation without preference; no associations to archived Intentions | Closed | MVP | 1.8, 1.10, 5.6, 6.4, 6.5, 7.8, 9.3 |
| D23 | Open-source license: Apache-2.0 | Closed | MVP | Introduction |
| D24 | Observed app shown in the demo video: own, minimal, neutral demo app (`:demo-feed`) | Closed | Demo infrastructure | Introduction |
| D25 | SUPERSEDED by D26 on 28 Nov 2026 (kept as history): former base Brand_Palette from the owner's portfolio and its approved accessible variants; no longer an active authority | Superseded | MVP | history only (was 14.3, 17.8, 17.10) |
| D26 | Bosque palette and color roles (supersedes D25): 15 roles, green = action and active state, violet = Intention only, `contornoCampo`, decorative navigation indicator, contrast policy; `ContrastTest` authoritative | Approved by the owner, 28 Nov 2026 | MVP | 14.3, 17.8, 17.10 |
| D27 | Typography: Figtree for the app, static Fraunces for text the Person wrote, packaged locally under SIL OFL 1.1, no downloadable fonts, no new dependency | Approved by the owner, 28 Nov 2026 | MVP | 17.16 |
| D28 | Landscapes (Bosque default, Mar, Páramo, Atardecer) as an appearance option separate from Theme_Mode; persisted, live, no logic impact; no dynamic color; no free picker | Approved by the owner, 28 Nov 2026 | MVP (Bosque, P0); P1 (others) | 17.8, 17.9, 17.15 |
| D29 | Weekly reflection: STRETCH, phase P2, off by default, local, on demand, descriptive only; not built now | Approved by the owner, 28 Nov 2026 (classification) | STRETCH | 10.21, 10.22 |
| D30 | Navigation keeps five destinations; a four-destination change only after delivery and a usability test | Approved by the owner, 28 Nov 2026 | MVP | 14.1 |
| D31 | Visual implementation phases P0, P1, P2 (owner's final order; tasks 19.x) | Approved by the owner, 28 Nov 2026 | MVP / P1 / P2 | 14.1 to 14.6, 17.8 to 17.18 |

Design decisions DD1 to DD7 are detailed in `decisions.md`, section 4.10; decisions that depend on devices stay conditioned on PoC evidence, and DD1 to DD7 are reconfirmed after the critical PoCs. This document refers to DD3 only (9.17, 10.16). The link rule of DD3 is closed: 60 minutes after the acceptance response, the most recent accepted Invitation, a later Arrival independent, the label "Space removed" for deleted Spaces, and never proof of activity.

### Open items

These are the only open items:

- D2: validate the initial targets with PoC-1 and PoC-2.
- D10: close after PoC-4.
- D12: confirm with PoC-4 data; PoC-6 is verified in the onboarding.
- D17: final value, after PoC-7.
- D7: physical validation only on API 36; decide on raising to API 33 only on real incompatibilities.
- Reconfirmation of DD1 to DD7 after the critical PoCs.
- D20: only if it is built.

## Assumptions and verified facts

**Verified facts (no longer assumptions).** The former assumptions A1 (official rules unverified) and A5 (eligibility and prior work) are closed as verified: the official rules were read (https://kiroween.devpost.com/rules); the responsible person resides in Colombia, which is not an excluded region; no repository or commits existed before 30 October 2026; solo participant, already registered, Kiro credits requested. Rules are re-read before submitting.

| ID | Assumption |
|---|---|
| A3 | Foreground polling is acceptable in battery consumption; unmeasured (PoC-3). |
| A4 | The Person has at least one rewritable NFC tag (NDEF) to register a Space. |
| A6 | Closed (9.8): when a Space is deleted, the Arrivals already recorded are kept, showing their time and the label "Space removed"; the rest of the History is not modified retroactively. Applies to the Arrival record of 10.16. |
| A7 | Closed (7.15, 10.1): an Invitation closed because no alternative Intention remains is recorded with the response "closed_no_intention" and is not a Rejection. |

## Out of scope and future extensions

**Out of scope for the MVP:** backend, accounts, sync, AI (any provider other than RuleBasedInsightProvider), launcher, app blocking, grayscale mode, steps, QR, gamification, streaks, advanced statistics, machine learning, complex automatic recommendations, widgets, Internet in the main build, accessibility services, overlays, `fullScreenIntent`, SQLCipher for the whole database.

**Documented future extensions (not discarded):**
1. Local AI compatible with the device (research in PoC-11).
2. Online opt-in variant with the `INTERNET` permission.
3. Smart pattern summaries.
4. First-action suggestions.
5. Tone adaptation of Invitations.
6. Learning of explicit preferences.
7. Discreet widget.
8. Focus mode.
9. Social or group experiences.
10. Wearables integration.
11. Portuguese and French.
12. Rato v2 (D32, FUTURE, not built): 3-hour reminder, 12-hour automatic close, notes, hiding the time, chronometer notification, weekly phrase, Rato statistics, pause, change of Space during a Rato, advanced recovery after a restart, categories, goals, streaks and gamification (18.22).

Launcher, grayscale and app blocking were evaluated and are outside the plan: they act before an app is opened, need special permissions or consents (V9, V10) and overlap with manufacturer features (V8).
