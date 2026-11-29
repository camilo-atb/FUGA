# Design Document

> Status: draft for review (8 November 2026). Design of `fuga-mvp`. Sources: `requirements.md`, `decisions.md`, `product-brief.md`, `poc-plan.md`, `poc/results/poc-4-service-survival.md`, `poc/results/poc-7-notifications.md`. **PoC-1, PoC-2, PoC-4 and PoC-7 have provisional results** (Motorola Edge 60 Fusion, API 36, single device; see "Limitations of the PoC evidence"), PoC-8 has provisional results from 14 November 2026 (disposable probe, not FUGA's own flow, phone case on, single device; `poc/results/poc-8-nfc.md`), and PoC-3 and PoC-5 have not been executed: every other value that depends on a PoC is either an initial target to be validated, a PROVISIONAL value (D2, D10, D12 and D17 stay open) or marked `[PENDING: ID]` when it has no value yet (for example PoC-8 wait time, the heartbeat staleness value, the Invitation expiry value). Initial targets are injected parameters, never measured facts. Closed decisions (including D5, D9, D18, D23, D24, D26 [which supersedes D25] and the DD3 link rule) are applied as decided; the official rules, eligibility and prior work are verified facts (`docs/verified-rules.md`). The design decisions DD1 to DD7 are provisionally approved and are reconfirmed after the critical PoCs. This document closes no open decision and contains no implementation code, only signatures, tables and diagrams.
>
> Conventions: "R n" is Requirement n; "n.m" an acceptance criterion; "DDn" a design decision, provisionally approved (device-dependent parts conditioned on PoC evidence); "Dn" a decision of `decisions.md`; "PoC-n" a proof of concept; "RNn", "CLn" business rules and edge cases of `requirements.md`. Labels **Verified**, **Hypothesis**, **Requires PoC** follow `requirements.md`. Scope labels: **MVP** (mandatory), **STRETCH** (only if the core is stable), **FUTURE** (documented, outside this delivery); unlabeled means MVP.
>
> Terms follow the `requirements.md` Glossary: Person, Observed_App, Session, Threshold, Intention, Invitation, Space, Arrival, NFC_Tag, InsightEngine, InsightProvider, Skip, Template, Verifiable_Fact, Monitor_Service, Intervention_Limits, Rejection, Pause, Local_Day, History, Demo_Mode, Usage_Permission, Notification_Permission, Battery_Exemption, Language_Setting, Theme_Mode, Brand_Palette.

## Overview

### Product chain

Observed digital behavior → discreet Invitation → personal Intention → optional physical transition → neutral local record.

FUGA is a local, private Android app. A foreground service (Monitor_Service) reconstructs Sessions in Observed_Apps from `UsageEvents`. A deterministic local rules engine (InsightEngine) decides whether a prolonged Session deserves an Invitation, applying the Intervention_Limits first. The Invitation is a notification with three responses. The Person may choose an Intention; if it has a Space with an NFC_Tag, reading the tag records an Arrival. Everything is stored locally, in neutral language, with 90-day retention.

### Frankenstein [MVP]

**Thesis.** FUGA stitches together a potentially invasive digital signal, a human intention, a physical object and a private local architecture (D5, category Frankenstein, closed).

**Central tension.** Measure behavior without creating centralized surveillance; intervene without blocking; connect a digital moment with a physical transition; offer personalization without a backend; use future intelligence without letting a model decide about the person.

| # | Element | Role | Where in this design |
|---|---|---|---|
| 1 | Android `UsageEvents` | The digital signal of the automatic moment | `UsageEventsSource`, `SessionTracker` |
| 2 | Local InsightEngine | Deterministic; decides when an Invitation may exist; applies all limits; no AI | `:domain`: `InsightEngine`, `LimitsPolicy` |
| 3 | Intentions | Personal meaning, defined by the Person; no subtasks, dates or checkboxes | `IntentionRepository`, `OptionsScreen` |
| 4 | NFC | Connects the digital space with the physical world; registers proximity; proves neither activity nor fulfilment | `NfcSpaceManager`, `Arrival` |
| 5 | Privacy | No backend, no accounts, no `INTERNET` in the main build, no raw usage events persisted, SHA-256 of NFC tokens, backup exclusion; selective encryption of Intentions and Space names is STRETCH (priority) | "Privacy and security" |

**Why the combination.** `UsageEvents` alone is a surveillance and statistics signal. NFC alone is a trigger without meaning. Intentions alone are a to-do list. A rules engine alone has no reason to act. Together they make a private, bounded, person-chosen nudge with a physical anchor. The architecture itself (no network, deterministic engine, limits first) is part of the product promise. This document claims no judging criterion beyond the verified rules; Stage One is pass/fail on whether the project reasonably fits the theme and uses Kiro.

### Scope labels

| Label | Content |
|---|---|
| **MVP** | Observed apps with per-app Threshold; onboarding and permissions; Intentions (max 80 characters, max 5 active); service and Session reconstruction; InsightEngine and `RuleBasedInsightProvider`; Invitation by notification and options screen (max 3 options); Intervention_Limits; Spaces and Arrival via NFC; neutral History (90 days); Demo_Mode; offline operation; privacy baseline (D13); localization (English main, Spanish second) and Theme_Mode (R17); accessibility; `InsightProvider` abstraction |
| **STRETCH** | Selective encryption of Intention text and Space names (D13, priority); 7-day descriptive view (D20); "open associated app" button (7.8, 7.16) |
| **Demo infrastructure** | The own minimal neutral `:demo-feed` app (separate APK, one screen with scrollable content), used as the observed app in the PoCs and the demo video (D24). Not a product feature, not part of the main app, never in the main manifest. Built early in the PoC base project (task 1.1) |
| **FUTURE** | `LocalAiInsightProvider`, `RemoteAiInsightProvider` (separate online variant), pattern summaries, first-action suggestions, tone adaptation, learning of explicit preferences, widget, focus mode, social experiences, wearables, Portuguese and French |
| Out of scope | Backend, accounts, sync, launcher, app blocking, grayscale, steps, QR, gamification, streaks, advanced statistics, machine learning, accessibility services, overlays, `fullScreenIntent`, SQLCipher for the whole database |

### Design principles

1. **Limits come first.** No path publishes an Invitation without `InsightEngine.decide`, and `decide` applies the limits before any selection or wording (RN10, 8.1).
2. **Pure domain.** Decision and text are an exclusive function of the inputs, runnable on the JVM (6.8, 6.9).
3. **Prefer inviting too little over duplicating** (DD5).
4. **The minimum that satisfies a requirement.** Each layer, module and dependency is justified by a requirement.
5. **Privacy by construction** (R12, R13).
6. **Honesty about what is not measured.** PoC-dependent items are hypotheses with a fallback.
7. **No Invitation without a reason the Person chose:** without an active Intention the engine returns `Skip(NO_ACTIVE_INTENTION)` (D16, RN12).

### What depends on PoC

Only PoC-1, PoC-2, PoC-4, PoC-7 and PoC-8 are critical. The others are verified inside the related implementation task, each with a fallback, and never block the design.

| Topic | Depends on | Fallback if not confirmed | Critical |
|---|---|---|---|
| Events that reconstruct a Session; 30 s tolerance and "screen off ends the Session" (PROVISIONAL, D2 open; also depends on PoC-3 and PoC-4) | PoC-1, D2 | Coarser detection by accumulated foreground time per window (blocking product risk); revise the tolerance or the screen-off rule with the owner's approval | yes |
| Polling intervals, detection latency; polling interval well below the 15 s Demo Threshold | PoC-2 | Raise the Demo Threshold; raise the default Threshold if latency makes "during the Session" not credible; poll only with the screen on | yes |
| History write (500 ms) and provider time-out (500 ms) | PoC-2 + JVM unit test for 16.6 | Replace by measured values; review 10.1, 16.6 | yes |
| Service survival; `specialUse` type (PROVISIONAL, PoC-4 on one device with the USB cable connected; D10 open; no promise of automatic survival or restart time) | PoC-4, D10 | "Detection stopped" state, restart from the visible app or a notification action (4.12) | yes |
| Service start contexts: only from the visible app or from a notification action (background starts were refused with `ForegroundServiceStartNotAllowedException`) | PoC-4, D10 | Boot start and any other background start may be refused; "Detection stopped" and restart from the app | yes |
| Detection state from the age of a heartbeat written by the service (not from the result of `startForeground()`, which the system refused without an exception under the "Restricted" background setting) | PoC-4, D10, D12 | The state shows "Detection stopped" or "Restricted"; staleness is an injected parameter `[PENDING: implementation]` (provisional proposal: 3 × polling interval, at least 30 s in normal mode) | yes |
| Battery optimization (default; compatible with detection in the measured runs) versus the explicit "Restricted" background setting (stopped the running service in about 1 min) | PoC-4, D12 | Detect with `isBackgroundRestricted()` (documented API, not yet tested here); explain neutrally with a path to Settings; the Battery_Exemption stays voluntary | yes |
| `specialUse` time limit | PoC-4, official documentation (inferred) | None observed in 35 min; the documentation lists limits only for `dataSync`, `mediaProcessing` and `shortService`; a defensive `onTimeout` stays | yes |
| Notification importance (Invitation at HIGH importance, silent, since 29 Nov 2026, D17 option B; service at minimum), heads-up not relied on, expiry through `setTimeoutAfter` plus `deleteIntent`, truncation done by FUGA, options-screen opening time (2 s) | PoC-7 (PROVISIONAL, warm process), D17 (open) | The Invitation lives in the shade; `reconcilePending` closes it as `ignored`; if the Person re-enables the default sound in channel settings, FUGA does not recreate the channel | yes |
| NFC with the app closed (provisional: works through the manifest `NDEF_DISCOVERED` filter on the reference device), registration wait time (`[PROVISIONAL: owner 14 Nov 2026]`) and max Spaces (5, closed by the owner on 15 Nov 2026, D15-N2), Arrival message time (2 s; probe median 75 ms) | PoC-8 (PROVISIONAL, probe), H12, D15-N1 (approved 14 Nov 2026) | Arrival only with FUGA open (reader mode while visible); "open FUGA first" stays documented | yes |
| Reboot resume (PoC-5 was not executed; reboot resume is not promised; `BOOT_COMPLETED` was delivered without a reboot after a force-stop, cause not verified) | PoC-5 | "Detection stopped" and restart from the app. `BootReceiver` is idempotent and its start may be refused. Verify in the Monitor_Service task | no |
| Permission timing (60 s, 5 s) | PoC-6 | Detect when the app opens. Verify in the onboarding task | no |
| App listing, uninstall delay | PoC-9, D11 | Escalate to `QUERY_ALL_PACKAGES`. Verify in the app-catalog task | no |
| Battery cost and unplugged behavior (all PoC-4 runs had the USB cable connected, so the CPU never suspended; real unplugged consumption and multi-hour Doze are not measured) | PoC-3 | Longer interval or screen-on polling. Measure in the Monitor_Service task | no |
| Threshold default 15 min, range 5 to 120 min, Demo Threshold 15 s; polling 10 s normal and 1 s Demo (PROVISIONAL, PoC-1/PoC-2) | D2 (open), PoC-3, PoC-4 | Injected parameters; no value fixed in domain code; adjusted after PoC-3 and PoC-4 | no |
| Limit values and ranges | D18 (closed) | Values and ranges approved (see "Limit ranges"); limits cannot be turned off | no |
| Invitation–Arrival link | DD3 (rule closed) | 60-minute window counted from the acceptance response, a parameter of the link function; later Arrivals are independent; orphan Arrivals are closed by A6 (kept, time and label "Space removed") | no |

## Architecture

### Overview

```mermaid
flowchart TB
    subgraph UI["UI: Compose + controllers (module :app)"]
        F1[home]
        F2[onboarding]
        F3[observedapps]
        F4[intentions]
        F5[invitation / options]
        F6[spaces]
        F7[history]
        F8[settings]
    end
    subgraph DOMAIN["Domain: pure Kotlin JVM (module :domain)"]
        IE[InsightEngine]
        IP[InsightProvider / RuleBasedInsightProvider]
        ST[SessionTracker]
        LP[LimitsPolicy]
        TR[TemplateRenderer + TemplateCatalog via TemplateSource]
        VAL[Validators / NfcTokenCodec]
        DSP[DetectionStatusPolicy + HeartbeatStore interface]
    end
    subgraph DATA["Data (module :app)"]
        ROOM[(Room)]
        DS[(DataStore)]
        REPO[Repositories]
    end
    subgraph PLAT["Android platform (module :app)"]
        UES[UsageEventsSource]
        MS[MonitorService + MonitorLoop]
        NP[NotificationPublisher + ActionReceiver]
        NFC[NfcSpaceManager]
        PC[PermissionChecker]
        AC[AppCatalog]
        BR[BootReceiver]
        DSR[DetectionStatusReader + ExitReasonReader]
        CK[Clock]
        LOC[LocaleProvider]
    end
    UI --> REPO
    UI --> PC
    UI --> NFC
    MS --> UES
    MS --> ST
    MS --> COORD[InvitationCoordinator]
    COORD --> IE
    IE --> IP
    IE --> LP
    IP --> TR
    COORD --> REPO
    COORD --> NP
    NP --> LOC
    REPO --> ROOM
    REPO --> DS
    BR --> MS
    MS --> DSP
    DSR --> DSP
    DSR --> PC
    UI --> DSR
    NP --> REPO
    NFC --> REPO
    AC --> REPO
    CK --> MS
    CK --> COORD
```

The arrow means "knows about". The domain knows nobody; platform and data know the domain; the UI knows repositories and platform interfaces, never Room or `UsageStatsManager`. The `:demo-feed` APK module (Demo infrastructure, D24) is not part of this graph (see "Repository, hooks and build checks").

**Layers.** UI (Compose plus plain controllers, or state holders, obtained from `AppContainer`; a `ViewModel` per screen is not mandatory, see DD4), domain (pure rules, 6.8, 6.9), data (Room, DataStore, repositories), platform (thin adapters behind own interfaces so `UsageEvents`, clock, notifications, NFC and locale can be faked). Rejected: a one-class-per-operation `usecase` layer; domain logic in a controller, `ViewModel` or `Service` (breaks 6.9); a generic repository per entity.

### DD1: pure JVM module for the domain (provisionally approved)

Two Gradle modules: `:domain` (Kotlin/JVM, no Android plugin) and `:app`. `:app` depends on `:domain`; `:domain` depends on no AndroidX. A stray `import android.*` does not compile, which enforces 6.9 by the compiler; domain tests also run faster without the Android Gradle Plugin. Cost: one more `build.gradle` and a decision about what lives in `:domain`: value types, `InsightProvider`, `Clock` and `HeartbeatStore` interfaces, engine, limits, templates and catalog, tracker, validators, `NfcTokenCodec`, `Language`, `DetectionStatusPolicy`. It may use `java.time`, `MessageDigest`, `SecureRandom` (available from API 26; minSdk is 29).

If rejected: a single `:app` (applicationId and namespace `com.fuga.app`) with the domain code kept in a sub-package `com.fuga.app.domain` (the `app.fuga.domain` root would move with it) and an architecture test that fails when a file in that package imports `android.*` or `androidx.*`. The compile-time guarantee is lost; the rest does not change.

### Package structure (by feature)

The two package roots differ on purpose. `:app` uses applicationId and namespace `com.fuga.app` (approved by the owner). `:domain` keeps the package root `app.fuga.domain` (as in the code and `docs/domain-api.md`). The `:domain` package is not derived from the applicationId.

```
:domain  (app.fuga.domain)
  model/ engine/ session/ limits/ validation/ nfc/ detection/
  templates/    TemplateSource, TemplateCatalog, TemplateRenderer, ForbiddenTerms
                (+ classpath resources: templates/templates_en, templates/templates_es)
:app     (com.fuga.app)
  core/         AppContainer, AppScaffold, theme (FugaTheme, PaletteTokens), navigation
  home/ onboarding/ observedapps/ intentions/ invitation/ spaces/ history/ settings/
  data/         db (Room), settings (DataStore), repo, crypto (STRETCH)
  platform/     usage, service (incl. detection status, heartbeat store, exit reason), notifications, nfc, permissions, apps, boot, time, locale
:demo-feed  (Demo infrastructure, separate tiny APK; never part of :app or its manifest)
```

`home` is a screen beyond the brief's feature list: R3 requires permission notices and the `NoIntention` state (3.7), and 8.5 requires showing the Pause. Grouping is by feature because each requirement touches a screen, its controller (state holder) and its repository together.

### Process, threads and injection

- **One process** shared by `MonitorService`, `ActionReceiver`, `BootReceiver` and the UI, with one `AppContainer` and one Room instance. Two processes would need cross-process invalidation and no requirement asks for it.
- **DD4: manual injection, no Hilt; plain controllers (approved by the owner, 9 Nov 2026, amended form).** `AppContainer` is created in `Application.onCreate` and holds the dependencies. Each screen may use a plain controller (state holder) obtained from `AppContainer` (today `OnboardingController` and `IntentionsController`); controllers coordinate UI state and UI actions, expose `StateFlow`, and call domain rules and repositories without containing domain rules. A `ViewModel` per screen is not a mandatory rule; one may be used case by case where it brings a concrete benefit (for example configuration-change or `SavedStateHandle` needs). About twenty dependencies and a flat graph; Hilt adds a plugin and code generation without solving a requirement. Trade-off: controllers live as long as the process, not as long as a screen, so screen-local transient state uses `remember` / `rememberSaveable`, and process death resets in-memory controller state (persistent state lives in Room and DataStore).
- **Coroutines.** `MonitorLoop`, `ActionReceiver` and the UI controllers use a container-owned `CoroutineScope` (`SupervisorJob`, I/O dispatcher where the work is I/O); the UI observes `StateFlow`.
- **Shared state.** Repositories expose `Flow`s; `MonitorLoop` keeps in-memory snapshots of Intentions, associations, settings and `LimitState` so it never reads the database per cycle.

### Minimal dependencies

Compose BOM with Material 3, Navigation Compose, Room (KSP), DataStore Preferences, Lifecycle (only for lifecycle-aware collection of `StateFlow` if used; no `lifecycle-viewmodel` dependency is required), Kotlin coroutines, AndroidX Core KTX, a property-based testing library (DD7), JUnit, coroutines-test, room-testing, Compose UI test, AndroidX Test and UI Automator. AndroidX AppCompat only if the per-app language backport is needed (hypothesis, R17). No versions are fixed. Rejected: WorkManager (15 min minimum, V6), Hilt/Dagger/Koin (DD4), HTTP clients (R12), serialization and image-loading libraries (icons come from `PackageManager` into an in-memory LRU cache), Timber, SQLCipher and `security-crypto` (D13), Firebase or analytics (R12, R13), color-picker libraries (17.9).

### DD7: property-based testing library (provisionally approved)

Kotest property (standalone module: idiomatic Kotlin generators, shrinking, runs under JUnit), only in `:domain` and JVM tests of `:app`, at least 100 iterations per property. Alternatives: jqwik (own JUnit Platform engine, awkward next to JUnit 4 instrumented tests) and junit-quickcheck (less maintained).

## Components and Interfaces

Signatures are design contracts, not code. Types are in "Domain Contract" and "Data Models".

### Component map

| Component | Layer | Responsibility | Requirements | Scope |
|---|---|---|---|---|
| `MonitorService` + `MonitorLoop` | Platform | Foreground service; polling cycle | 4.1 to 4.12 | MVP |
| `UsageEventsSource` | Platform | Reads `queryEvents`, returns anonymized signals | 4.2, 4.10, 13.5 | MVP |
| `SessionTracker` | Domain | Reconstructs Sessions from signals | 4.4, 4.5, 4.7, CL1 to CL3 | MVP |
| `InvitationCoordinator` | App | Decision → record → publication → responses | 7.1, 7.9 to 7.12, 16.6 | MVP |
| `InsightEngine` | Domain | Classification, limits, selection | R6, R8 | MVP |
| `InsightProvider` / `RuleBasedInsightProvider` | Domain | Composes text, never decides | R16, 6.6 | MVP |
| `LimitsPolicy` | Domain | Evaluates limits, advances counters | R8 | MVP |
| `TemplateSource` (interface) + `TemplateCatalog` + `TemplateRenderer` | Domain | Per-language Template text resources read from the module classpath through `TemplateSource`; truncation, plurals | 6.6, 7.3, 7.4, 17.1, 17.5 | MVP |
| `NotificationPublisher` + `ActionReceiver` | Platform | Channels, notifications, actions | R7, 3.2, 14.5 | MVP |
| `OptionsScreen` | UI | Options screen (max 3 options) | 7.5 to 7.7, 7.15 | MVP (7.8, 7.16 STRETCH) |
| Repositories | Data | Persistence, transactions | R1, R5, R9, R10 | MVP |
| `NfcSpaceManager` | Platform | Space registration, Arrival read | R9 | MVP |
| `PermissionChecker` | Platform | State of the three permissions | R2, R3 | MVP |
| `AppCatalog` | Platform | Launcher apps, labels, icons, uninstalls | R1 | MVP |
| `BootReceiver` | Platform | Idempotent attempt to resume the service after boot; the start may be refused | 4.7, CL4 | MVP |
| `DetectionStatusPolicy` + `HeartbeatStore` (interface) | Domain | Pure derivation of the detection state (Active, Detection stopped, Restricted, Permission missing) from heartbeat age, permissions and restriction; staleness injected | 3.4, 3.8, 4.11, 4.12, 4.26, 4.27, 4.33, 4.35 | MVP |
| `DetectionStatusReader` + `ExitReasonReader` | Platform | Assembles the inputs (heartbeat store, `Clock`, `PermissionChecker`, service flag), exposes `StateFlow<DetectionStatus>`; reads the last process exit reason | 4.12, 4.27, 4.34 | MVP |
| `Clock` | Domain/Platform | Abstract time source | CL8, tests | MVP |
| Onboarding | UI | Step state machine | R2 | MVP |
| `LocaleProvider` + `FugaTheme` | Platform/UI | Language_Setting, Theme_Mode, localized `Context` for notifications | R17 | MVP |
| `TextProtector` | Data | Field cipher used only inside repositories | 13.13 to 13.15 | STRETCH |
| Open-associated-app action | UI | Launch `Intent` of an associated app | 7.8, 7.16 | STRETCH |
| `:demo-feed` | Separate APK | One screen with scrollable content; the neutral observed app of the PoCs and the video. Not a product feature, never in the `:app` manifest | D24 | Demo infrastructure |
| `LocalAiInsightProvider`, `RemoteAiInsightProvider` | Domain | Future composers | 16.7 to 16.10 | FUTURE |

### MonitorService and MonitorLoop [MVP]

**MonitorService** (foreground, type `specialUse`; D10 stays open and the choice is PROVISIONAL, source: PoC-4 on the Motorola Edge 60 Fusion, API 36, single device, USB cable connected in every run). FUGA does not promise automatic survival or recovery time if the manufacturer or the Person terminates the service.

- **Start contexts.** The service is started only (a) from the visible app, or (b) from a valid notification action (the `ActionReceiver` of an Invitation, which may request a start when `DetectionStatus` is not Active). Background starts, including from a broadcast, were refused with `ForegroundServiceStartNotAllowedException` in PoC-4, so no other context is relied on. Every `startForegroundService` call is wrapped: on a refusal the exception is caught, nothing is retried and no message is shown beyond the `DetectionStatus` (4.12). `BootReceiver` is one more start attempt that may be refused (see "PermissionChecker, AppCatalog, BootReceiver, Clock").
- **Persistent notification.** On the `service` channel at minimum importance (accepted by the platform for `specialUse` in PoC-7; D17 open), neutral text, built in the selected language, with the Demo indicator in Demo_Mode (11.2).
- **Preconditions.** It runs only if the Usage_Permission is granted and at least one Observed_App exists (4.1, 1.5), and stops and removes its notification if that stops being true (4.11).
- **`onStartCommand` returns `START_STICKY`.** With a null intent after a system restart the service re-checks the preconditions before doing anything. PoC-4 measured restarts after `kill -9` at 1.4, 4.5 and 16.5 s and about 65 s after a crash (n=3, growing backoff); this guarantees no recovery time, and a force-stop is never recovered automatically: detection resumes only when the Person opens FUGA.
- **Never trust `startForeground()` as a success signal.** Under the "Restricted" background setting the system refused `startForeground()` without any exception in the app (silent failure). The service therefore never marks itself active after that call; the first heartbeat is written only after the loop has started, and the detection state comes from the heartbeat age (see "DetectionStatus").
- **Defensive `onTimeout`.** The service overrides `onTimeout(startId, fgsType)` (API 35 and later): it stops the foreground state and itself, removes its notification and leaves no retry loop (a background restart would be refused). No `specialUse` time limit was observed in 35 min, and the official documentation lists limits only for `dataSync`, `mediaProcessing` and `shortService` (inferred, not tested), so this is a defensive measure and not an expected path.
- **Why the process ended.** `ExitReasonReader` reads the last process exit reason with `ApplicationExitInfo` (`getHistoricalProcessExitReasons`, API 30 and later; below API 30 it returns "unknown"). It only explains the stop in neutral words where possible (PoC-4 showed exit reasons are readable afterwards); it never changes the state, and no package name is read or shown.

**MonitorLoop** (coroutine in the service). One cycle: (0) **write the heartbeat** through `HeartbeatStore` at the start of every tick (at most once per tick, also on the immediate screen-on tick), even when the rest of the tick fails; (1) check permissions every N cycles (N undecided, PoC-6); (2) read screen state; (3) `UsageEventsSource.query(from = cursor)`; (3b) `dedupAtCursor` removes the boundary duplicate; (4) `SessionTracker.apply` over the **whole** batch; (5) persist `SessionState` and the cursor in one transaction **on every tick**, even if the state did not change; (6) only after the whole batch was applied, for each open Session, `InvitationCoordinator.onSessionEvaluated`; (7) wait per the adaptive strategy ("Battery and performance"). The engine runs once per open, not-yet-evaluated Session (DD2); below the Threshold it returns `Skip(NOT_PROLONGED)` with no effects and no writes.

```
interface MonitorController {
    fun start(); fun stop()
    val state: StateFlow<MonitorState>      // NoPermission, NoApps, Active, Stopped, Revoked (service-side view; the Person-facing state is DetectionStatus)
}
```

### DetectionStatus [MVP]

A small component that answers one question for the home screen: is detection working? It is based on the **age of a heartbeat written by the service**, never on the result of `startForeground()` (PoC-4: silent refusal under the "Restricted" background setting). The pure part lives in `:domain`; the Android part only gathers inputs.

```
interface HeartbeatStore {                       // :domain interface; implementation in :app
    fun write(atMs: Long)                        // called by MonitorLoop, at most once per tick
    fun read(): Long?                            // null if never written
}
data class DetectionPolicy(val stalenessMs: Long)        // injected [PENDING: implementation]
enum class DetectionStatus { ACTIVE, DETECTION_STOPPED, RESTRICTED, PERMISSION_MISSING }
data class DetectionInputs(
    val usagePermissionGranted: Boolean, val backgroundRestricted: Boolean,
    val serviceRunning: Boolean, val lastHeartbeatMs: Long?, val nowMs: Long
)
object DetectionStatusPolicy { fun evaluate(i: DetectionInputs, p: DetectionPolicy): DetectionStatus }
interface DetectionStatusReader { val status: StateFlow<DetectionStatus>; val lastExit: ExitExplanation? }
```

- **States and precedence.** (1) `PERMISSION_MISSING` if the Usage_Permission is not granted. (2) `RESTRICTED` if `isBackgroundRestricted` is true. (3) `ACTIVE` if a foreground service is running **and** a heartbeat exists **and** its age `nowMs − lastHeartbeatMs` is at most `stalenessMs` (a negative age after a clock change is treated as 0, CL8). (4) Otherwise `DETECTION_STOPPED`. The status is evaluated only while detection is expected (permission or restriction aside, at least one Observed_App exists); with no Observed_App the home screen shows the `NoApps` case instead (1.5).
- **Staleness is an injected parameter** `[PENDING: implementation]`. Provisional proposal: 3 × the polling interval, at least 30 s in normal mode (10 s polling). The Demo_Mode value is also injected and not fixed here. It is never a literal inside `:domain`.
- **Heartbeat contents.** One timestamp. No usage data, no package name; it is operating state, not a usage event (13.5, 13.6 are unaffected). Excluded from backup like all app data. The storage is an implementation choice (for example a column written in the transaction that already persists the cursor on every tick, or a tiny separate store); the interface hides it.
- **Heartbeat and screen off.** With the screen off there is no polling (DD6), so the heartbeat ages. The status is only read while the Person uses the app (screen on), and the immediate screen-on tick writes a fresh heartbeat first. A short stale reading right after screen-on is therefore possible and corrects itself on the next heartbeat; the reader re-evaluates when the heartbeat changes and on a timer. Whether this needs a grace period is verified in the Monitor_Service task on the device.
- **`serviceRunning`** comes from an in-process flag set by `MonitorService`. It is false in a new process, so after process death only a fresh heartbeat from a service that is running again yields `ACTIVE`.
- **Restart.** `DETECTION_STOPPED` offers a restart that works from the visible app (or from a notification action, see "MonitorService"). A refusal is possible; the state then stays `DETECTION_STOPPED` and the explanation below is shown.
- **Explanation.** Where `ExitReasonReader` has an exit reason, the home screen explains the stop in neutral words (for example "the system ended the process"). It does not blame the Person or the device and shows no package name. If the reason is unknown nothing is claimed.
- **Evidence and limits.** PoC-4 (single device, USB connected): a 1 s heartbeat from the service stayed continuous in every measured scenario that was not restricted (maximum gap 1 004 ms); the "Restricted" setting stopped the running service in about 1 min. The staleness value, the grace period and unplugged behavior are not measured.

### UsageEventsSource [MVP]

Wraps `UsageStatsManager.queryEvents` and returns `UsageSignal`s, **replacing the package (and class name) of every non-observed app with `null`**, so the domain never sees an unobserved app name and 4.10 holds by construction. Events used (PROVISIONAL, source: PoC-1 on the Motorola Edge 60 Fusion, API 36, single device): `ACTIVITY_RESUMED`, `ACTIVITY_PAUSED` and `ACTIVITY_STOPPED` of the Observed_App; `ACTIVITY_RESUMED` of any other package (anonymous signal that closes the Session of the observed app, CL1); `SCREEN_INTERACTIVE`, `SCREEN_NON_INTERACTIVE`. Ignored: `STANDBY_BUCKET_CHANGED`, `NOTIFICATION_*`, `FOREGROUND_SERVICE_*`, `USER_INTERACTION` and `KEYGUARD_*` (`KEYGUARD_*` were not delivered and not measured because the test device had no screen lock). The notification shade and quick settings produce no leave event. The package named in an event is not assumed to equal the package that was launched (a system Settings launch produced events from a different system package); the tracker reasons only about the package in the event.

**Contract (PoC-1, provisional).**
- `queryEvents(from, to)` is **inclusive of `from`**. After every resume of the loop the event whose timestamp equals the persisted cursor is returned again: exactly one boundary duplicate per resume in 10/10 restarts. The source does not hide it; it returns what the platform returns, in timestamp order, with a stable tie-break by arrival position.
- `toExclusiveMs` is the query time; events later than it are returned in the next call.
- The source applies no deduplication and keeps no state. Deduplication is done by the loop with `dedupAtCursor` (see "Cursor, overlap and deduplication").
- Each `UsageSignal` carries `atMs`, kind, `appId` (null for non-observed apps) and `className` (null for non-observed apps), used only for the in-memory deduplication key. Neither value is logged or persisted (4.10, 13.5).

```
interface UsageEventsSource {
    fun query(fromInclusiveMs: Long, toExclusiveMs: Long, observed: Set<String>): List<UsageSignal>
}
```

### SessionTracker (domain) [MVP]

Pure `apply(state, signals) -> TrackerStep` and `openSessions(state, nowMs)`; no clock, no I/O. The parameter `SessionPolicy(toleranceMs)` is injected; its PROVISIONAL value is 30 000 ms (PoC-1/PoC-2, single device; D2 stays open). The screen-off rule is not a parameter: a `ScreenNonInteractive` signal always closes the Session immediately and no tolerance applies to it.

**Inputs** (`UsageSignal`): `Foreground(app)` (from `ACTIVITY_RESUMED` of the Observed_App), `Background(app)` (`ACTIVITY_PAUSED`), `Stopped(app)` (`ACTIVITY_STOPPED`), `Foreground(null)` (`ACTIVITY_RESUMED` of any other package), `ScreenInteractive`, `ScreenNonInteractive`. All other event types never reach the tracker. Duration is computed from signal timestamps only (event to event), never from poll time, so the polling interval does not change it. See "Session reconstruction".

### InvitationCoordinator [MVP]

The only point that turns a decision into effects: *decide → record in a transaction → publish* (DD5).

```
interface InvitationCoordinator {
    suspend fun onSessionEvaluated(session: SessionSnapshot): CoordinatorResult
    suspend fun onResponse(invitationId: Long, response: UserResponse, chosenIntentionId: Long?)
    suspend fun reconcilePending()          // at start and in the periodic sweep
}
```

- `onSessionEvaluated` builds the `DecisionInput`, runs `InsightEngine.decide` under a 500 ms time-out (16.6) and acts on the result. **Skip** (any reason but `NOT_PROLONGED`): the Session is marked evaluated (DD2), nothing is written (6.12, 10.17). **Invite**: one Room transaction (a) inserts the pending `InvitationRecord`, (b) advances `LimitState` (daily count, last offered Intention), (c) marks the Session invited; only after the commit it calls `NotificationPublisher.publish`; if notifications are blocked the record is finalized as `NOT_DELIVERED` (7.12). **Provider error or time-out**: no Invitation, no record, no counter change.
- `onResponse`: in one transaction, closes the record, applies `LimitsPolicy.onResponse` (Rejection counter, `pausedUntil`) and removes the notification.

### Engine collaborators [MVP]

| Component | Decides | Does not decide |
|---|---|---|
| `InsightEngine` | Prolonged or not, which limit blocks, which Intention is offered, which Template | The concrete text |
| `LimitsPolicy` | Whether each limit blocks; how counters change on a response | Selection, wording |
| `InsightProvider` | Nothing: composes the text from facts and the selected Intention | When to invite, which Intention, what is blocked |
| `TemplateRenderer` | Nothing: fills, truncates, pluralizes in the requested language | |

`RuleBasedInsightProvider` composes with local Templates. Future AI providers would implement only this composition.

### NotificationPublisher and ActionReceiver [MVP]

```
interface NotificationPublisher {
    fun ensureChannels()
    fun publish(invitation: PublishedInvitation, language: Language): PublishResult   // Published | Blocked
    fun cancel(invitationId: Long)
    fun isDeliverable(): DeliveryState            // areNotificationsEnabled + channel importance; checked BEFORE posting
    fun activeInvitationIds(): Set<Long>          // from getActiveNotifications(); only ids FUGA posted for Invitations
}
```

`publish` calls `isDeliverable()` first. `notify()` is silently dropped by the system when notifications are off or the channel is blocked (PoC-7), so the result of `notify()` is never used as evidence of delivery. Details are in "Notifications".

### OptionsScreen [MVP; 7.8 and 7.16 STRETCH]

Input: `invitationId`. Shows **at most 3 active Intentions** as alternatives (D19): the engine's selection first, then up to two more in stable `id` order, plus "Other options" (all active Intentions), "Later" and "Not now" (7.6). Choosing an Intention calls `onResponse(ACCEPTED, chosen)`; if it has a Space, it shows "When you arrive, bring the phone close to the tag" (7.7). **[STRETCH]** If an associated app can be opened, a button launches it with a standard `Intent`; if unresolved it says the app is not available and keeps `ACCEPTED` (7.16). If the offered Intention was deleted or archived while pending, it is excluded; with no alternative active Intention the screen shows a neutral message and the Invitation is closed as `CLOSED_NO_INTENTION`, not a Rejection (7.15). Leaving without responding keeps the record pending; the notification expiry (`deleteIntent`) or `reconcilePending` closes it as `IGNORED`.

### Repositories [MVP]

| Repository | Operations and notes |
|---|---|
| `ObservedAppRepository` | observe, select, Threshold, preferred Intention (refuses an archived one, 1.8), reconcile uninstalled. Failure keeps the previous state (1.3) |
| `IntentionRepository` | create, edit, archive, reactivate, delete; validator and active maximum inside the write transaction. Archive or delete clears `ObservedApp.preferredIntentionId` (1.10) and `Space.intentionId` (5.6, 5.7). Reactivation restores no association |
| `SpaceRepository` | register with hash, edit, delete, find by hash (unique index); refuses an archived Intention (9.3) |
| `InvitationRepository` | insert pending, finalize, list, derivable counts; decision and response writes are transactions with `LimitState` |
| `ArrivalRepository` | record Arrival, link to Invitation, list (DD3) |
| `LimitStateRepository` | single row; writes only inside `InvitationCoordinator` transactions |
| `SettingsRepository` | limits, Demo_Mode, onboarding, Language_Setting, Theme_Mode (DataStore) |
| `RetentionJob` | deletes records older than 90 days when the app opens (10.8) |

Repositories exchange domain types, not Room entities, and are the only place the STRETCH encryption touches.

### NFC [MVP]

States are in "State machines and lifecycles".

- **App open (PoC-8, PROVISIONAL; D15-N1 APPROVED by the owner, 14 Nov 2026):** FUGA uses only the flow validated in PoC-8: **reader mode** (`NfcAdapter.enableReaderMode`) enabled while an NFC screen is visible (`onResume`) and disabled in `onPause`. FUGA never registers a foreground-dispatch override (`enableForegroundDispatch`). Reason: in PoC-8 the first probe build used foreground dispatch; it restarted polling around each tag (pause and resume) and broke the first writes, and its override pending intent stayed registered with the NFC service even after the process died, so Android 16 blocked the background launch ("Background activity launch blocked") until NFC was toggled off and on.
- **App closed or in the background (H12, PoC-8, PROVISIONAL):** an `NDEF_DISCOVERED` filter with an own MIME type (`application/vnd.fuga.space`) on the single-top main `Activity` in the manifest. On the reference device the system opened the probe with this filter alone, with no chooser, token intact, cold start message in 378 ms, also with another app in the foreground. `TECH_DISCOVERED` and `TAG_DISCOVERED` were not needed. Not tested: lock screen, FUGA's own flow, other devices. Until FUGA's own flow is verified (Increment F), "open FUGA first" stays the documented fallback (9.13).
- **Launch by NDEF_DISCOVERED (D15-N1, 9.13):** the `Activity` (single-top) handles the launch intent in `onCreate` and `onNewIntent`: it keeps the intent only as a pending read request (the payload is parsed once, never logged) and the reader is enabled in `onResume`, once the Activity is resumed and `NfcAdapter` is available. If NFC is off at that moment, the `NfcOff` outcome is shown. FUGA does not depend on the old foreground-dispatch override left registered in Android and works with FUGA open. **Screen off:** not available (nothing is read); the Person must turn on or unlock the screen to record an Arrival; this is documented (9.13).
- **Not a security feature (9.11, 9.21):** NFC reading is never presented as one. **Data written (9.22):** only the opaque random token (16 bytes, MIME record); never the Space name, the Intention text, History or personal data. A tag can be cloned; the interface and the documentation say so.
- **Dynamic Spaces (9.23):** "Space A" and numbered tags belong only to the PoC. The Person creates, names and links Spaces in FUGA. Renaming a Space or changing its Intention touches only the Room row, never the tag. Deleting a Space deletes the row and so its `tokenHash`; the physical tag then reads as `Unregistered`. A new tag is registered from the UI (same flow, a new token).
- **Write:** 16-byte token from `SecureRandom`, written as an NDEF MIME record (45-byte message; tags in hand report 492 bytes, so about 447 remain). **Verify in the same connection** (read back through `Ndef`; if the read-back returns stale data, fall back to a raw `MifareUltralight` read) and compare; one automatic retry of the write on `IOException`; only then the Space is saved with the SHA-256 (9.20). The token is never logged or stored.
- **Per-tag check (defective tag, 9.20):** the write plus verify is the test of the tag. If the write or the verification read fails after the one retry, the Space is not registered, the screen shows that the tag could not be registered and offers "try another tag" (a new `WaitingForTag` with a new token); nothing is saved. 2 of 10 coins did refuse the write while reading fine.
- **Read classification (9.5, 9.9, 9.18):** every tag event is classified into exactly one `ReadOutcome`: `Arrival(spaceId)` (valid FUGA record whose SHA-256 matches a Space), `Unregistered` (valid FUGA record, no matching hash, for example a deleted Space), `InvalidFormat` (a complete read whose content is not a FUGA token, for example a card with no NDEF: "this is not a FUGA Space tag"), `IncompleteRead` (empty or incomplete message, in particular after a slow read: the probe saw 647 to 966 ms for weak reads and 2 to 16 ms for genuine empty tags; the boundary is a parameter `[PENDING: PoC-8 follow-up]`; the screen asks to hold the phone still with the tag close, never shows "invalid format" right away, records no Arrival, and the reader stays enabled for a retry), `NfcOff` (NFC disabled: shows that NFC is off and offers the system NFC settings, `Settings.ACTION_NFC_SETTINGS`; changes no Space and records no Arrival) and `NoNfc` (no hardware). The registration wait timeout is a separate event of the registration (below). Only `Arrival` writes a record (9.4).
- **Registration state machine (9.1, 9.10, 9.19, 9.20):** `Idle → WaitingForTag → Writing → Verifying → Saved | Failed(reason) | Cancelled | TimedOut`. `WaitingForTag` shows "Waiting for NFC tag" with the Space name and a Cancel action. The timeout is an injected `Duration` (initial value 30 s `[PROVISIONAL: owner 14 Nov 2026]`, not measured), counted with the injected clock and never hard-coded in domain code. `Cancelled` and `TimedOut` drop the pending write (the probe had no timeout and wrote a tag tapped about 4.9 minutes after arming) and allow **retry** (back to `WaitingForTag`). `Writing` has one automatic retry; `Verifying` reads back in the same connection and compares; only if the comparison passes is the Space saved with the SHA-256 alone (`Saved`). `Failed(reason)` has the reasons `WriteFailed`, `VerifyFailed`, `IncompatibleTag`, `NfcOff` and `SaveFailed`; in every `Failed`, `Cancelled` and `TimedOut` case no Space and no hash are saved.
- **Physical position:** the NFC antenna of the reference device works with the tag in contact on the back near the camera (about 1 to 2 cm intermittent, 4 to 5 cm none, front none; phone case on). The onboarding and the Spaces help mention it.
- **What the hash protects:** a database copy cannot write a valid tag. It does not prevent cloning a tag (CL5, 9.11, confirmed in PoC-8); NFC is not a security mechanism. PoC-8 confirmed in the probe a hash-only registry and no token or tag id in the log; validation works offline.
- **Depends on PoC-8 and owner values:** the registration wait time has the initial value 30 s `[PROVISIONAL: owner 14 Nov 2026]` (not measured); the weak-read boundary stays `[PENDING: PoC-8 follow-up]`; the maximum number of Spaces is 5 (owner decision, 15 Nov 2026, D15-N2: one Space per active Intention, none for an archived Intention, archiving or deleting an Intention unlinks its Space, deleted Spaces never restored automatically; at the limit FUGA shows a message and writes nothing to the tag); the approved NFC notice (owner, 15 Nov 2026), string resource `spaces_note_copy` in English and Spanish: "A tag can be copied. NFC here is a proximity check, not a security feature." / "Una etiqueta se puede copiar. Aquí NFC es una comprobación de cercanía, no una función de seguridad."; no further NFC PoC is planned now; the 2 s Arrival message (9.4) was met in the probe (median 75 ms, maximum 1 101 ms, n=42) and still needs measuring in FUGA.

### Arrival as built (B3 part 1; built and tested on the PC, NOT verified on the device)
- **Table `arrival` (Room 7, `MIGRATION_6_7`, schema `7.json`):** `id` AUTOINCREMENT, `space_id` (nullable, FK to `space` `ON DELETE SET NULL`), `arrived_at_ms`, `invitation_id` (nullable, FK to `invitation_record` `ON DELETE SET NULL`, UNIQUE), `demo`. Indexed on `space_id`, `arrived_at_ms` and `invitation_id`. No token, hash or Space name column; no FK to `intention` (10.14). The row above says "no FK" for `spaceId`; task 3.2 asks for `SET NULL` and that is what is built, so a deleted Space cannot be confused with a live one and A6 is a null reference ("Space removed").
- **Write path:** `SpacesController` classifies the read (unchanged `ReadOutcomeClassifier`); on `Recognized` it calls `ArrivalRecorder`, which applies `ArrivalDebounce` (monotonic Clock, window injected, PROVISIONAL 5 s), then `ArrivalRepository.record(spaceId, wall time, demo)`. The repository does one transaction: read the Space, read the accepted Invitations whose `responded_at_ms` is at or after `arrival - window`, call `ArrivalLinker.link` (window injected, 60 min), insert. The write is not cancelled by a newer tag. A failed write shows "could not be noted" and releases the debounce so the next touch is recorded. `limit_state` and `invitation_record` are never written.
- **Link rule details:** see the implementation note under requirement 10.16. `LinkCandidate` gained `demo`; `ArrivalLinker.link` gained `arrivalDemo`.
- **Message:** `SpacesUiState.arrivalNotice`, removed after `DomainDefaults.ARRIVAL_MESSAGE_MS` (3 s, injected; changed from 2 s by owner decision on 28 Nov 2026, F10, and drawn as a bottom overlay of the Spaces screen that does not push the content) or on leaving the screen on purpose; it survives an Activity being destroyed (rotation). A `Recognized` read no longer uses the F3 result card.
- **Launch:** `MainActivity` ignores an NDEF launch intent that carries `FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`; during the onboarding `AppContainer.onTagLaunched` passes `recordArrival = false`.
- **Haptic confirmation (owner decision of 22 Nov 2026; built and tested on the PC, NOT verified on the device):** `SpacesController` takes an `ArrivalFeedback` (interface in `com.fuga.app.spaces`, default none) and calls `arrivalRecorded()` exactly once, right after `showArrivalNotice`, only for `ArrivalResult.Recorded` (not for `RepeatedTouch`, `SpaceMissing`, `NotSaved`, unregistered, invalid, incomplete, onboarding reads or registration-wait reads). `HapticArrivalFeedback` (`com.fuga.app.platform.haptics`, owned by `AppContainer`) holds a pending one-shot: it is cleared when delivered, so recomposition, rotation or a second delivery of the same touch cannot replay it. `SpacesScreen` attaches its `LocalView` in a `DisposableEffect`; with no screen yet (launch from a closed app) the signal waits and is delivered once to the first screen that attaches within `ARRIVAL_MESSAGE_MS`, otherwise dropped. It calls `View.performHapticFeedback(constant)` with no flags (`CONFIRM` from API 30, `CONTEXT_CLICK` on API 29). No `VIBRATE` permission, no `Vibrator`, no `VibrationEffect`, no `announceForAccessibility`: the polite live region of the card is the only announcement.
- **History and retention of Arrivals:** built in B3 part 2, see "History as built" below.

### History as built (B3 part 2; built and tested on the PC, NOT verified on the device)
- **No schema change (Room stays at 7).** Reads use LEFT JOINs: `invitation_record` with `observed_app` (the label `display_name`, never selected by package) and `intention` (text by id); `arrival` with `space` by id. A missing Intention row gives "Intention deleted" (10.14); a NULL `space_id` gives "Space removed" (A6). Ids are never reused (AUTOINCREMENT), so a new Space with an old name never picks up an old Arrival.
- **Domain (`app.fuga.domain.history`, pure):** `HistoryEntry` (Invitation, Arrival), `HistoryMerger` (total order: time descending, Arrival before Invitation at the same instant, higher id first; optional cap), `RetentionPolicy(days)` (cutoff = now minus days x 24 h, strictly older is expired; zone independent), `DailyGate` (once per local day, zone passed at each call, marked only after a successful run), `HistoryCounts` (10.11). `DomainDefaults.HISTORY_RETENTION_DAYS = 90` (closed, 10.8) and `HISTORY_LIST_CAP = 1000` (PROVISIONAL) are injected from `AppContainer`.
- **`HistoryRepository` (Room):** `observeEntries()` merges the two reads (ended records only: a pending record is not an entry); `deleteAll()` and `purgeExpired(nowMs)` each run in ONE transaction and return `Done(removed)` or `Failed` (a failure rolls back and keeps everything); `counts()` on demand. `limit_state` is never written by any of them (RN10). Retention keeps a record whose Session key belongs to a Session still open in `monitor_checkpoint.tracker_state` (the keys are recomputed with `SessionKeys`); an unreadable checkpoint protects nothing.
- **Triggers:** `HistoryRetention.onAppOpen()` on every `AppContainer.onResume`; `onMonitorCycle()` through the new optional `MonitorLoop(onCommitted = ...)` hook, after each committed tick, at most once per local day. A failed run is retried at the next check (10.10).
- **UI:** `HistoryScreen` (lazy list, one accessibility node per row that reads time, kind, response, app, Intention or Space in one sentence; "Demo" label; empty state; delete action and a two-option dialog) reached by the existing `Destination.History` (bottom bar and the side rail below 480 dp of height, unchanged). No counts, charts, trends or scores are shown (10.13).

### Demo profile as built (owner approval 21 Nov 2026; built and tested on the PC, NOT verified on the device)
- **Parameters (domain, injected):** `DomainDefaults.DEMO_DAILY_CAP = 6`, `DEMO_QUIET_START = 04:00`, `DEMO_QUIET_END = 05:00` (all inside the D18 ranges). `DemoLimitsProfile` (cap, quiet window, Pause length) refuses a value outside `LimitRanges` by running `LimitsSettings.validate` (the same rules as 8.10 and 8.11). `LimitProfiles(normal, demo).settingsFor(demoMode)` chooses the settings; `AppContainer.limitProfiles` builds it. "Later" (60 minutes) and the 3 consecutive Rejections stay in `LimitRules`, shared by both modes. `LimitsPolicy`, `QuietHours` and the `InsightEngine` are unchanged: the window 04:00 to 05:00 does not cross midnight, start included, end excluded, evaluated in the zone in effect at each decision.
- **Two states, never mixed:** `LimitsBook(normal, demo)` (pure data) and `InvitationPlanner.plan(request, book, profiles)` read only `book.of(request.demo)` and the settings of that mode, and return `limitsAfter` for that mode only. A property test (200 iterations, fixed seed) checks that a decision in one mode neither reads nor changes the other state.
- **Room 7 to 8:** new table `demo_limit_state` (same columns as `limit_state`: `id`, `daily_count`, `daily_date_key`, `consecutive_rejections`, `rejections_date_key`, `paused_until_ms`, `last_offered_intention_id`; one row, no row = empty). `MIGRATION_7_8` only creates the table; `limit_state` is not read or altered. Exported schema `8.json`; no destructive migration. `commitDecision` writes the row of `draft.demo`; `respond` applies the response to the row of the record's own `demo` flag (not the mode at the moment of the tap); `LimitStateRepository.load(demo)` reads one row; `clearDemo()` deletes only the Demo row.
- **Reset demo limits:** `DemoLimitsController` (request, cancel, confirm) in Settings, shown by `DemoLimitsSection` next to the Demo_Mode switch; unavailable while Demo_Mode is off; two-option confirmation; neutral done or not-completed message (live region). Nothing else is reachable from it.
- **Indicator:** `DemoBanner` on every main screen, on the options screen and on the onboarding; the service notification text already follows the mode (no restart). EN and ES strings only.

```
interface NfcSpaceManager {
    fun availability(): NfcAvailability                               // NoHardware, Disabled, Available
    fun registration(name: String, intentionId: Long?, timeout: Duration): Flow<RegistrationState>   // Idle, WaitingForTag, Writing, Verifying, Saved, Failed(reason), Cancelled, TimedOut
    fun cancelRegistration()
    fun readOutcomes(): Flow<ReadOutcome>                             // Arrival, Unregistered, InvalidFormat, IncompleteRead, NfcOff, NoNfc
    fun onLaunchIntent(intent: Intent)                                // NDEF_DISCOVERED launch; the reader is enabled in onResume
    fun openNfcSettings()
}
```

### PermissionChecker, AppCatalog, BootReceiver, Clock [MVP]

- **PermissionChecker.** Usage_Permission via `AppOpsManager`, not `checkSelfPermission` (H1), granted through the system "Usage access" screen (2.10). Notification_Permission via `areNotificationsEnabled` plus the Invitations channel; `POST_NOTIFICATIONS` at runtime from API 33 (15.4); on API 36 the app-level notification toggle also revokes it. Battery_Exemption via `isIgnoringBatteryOptimizations`, direct dialog (H3) or settings list (D12); it is optional, explained before it is requested and never blocks use (not needed in the measured PoC-4 scenarios; D12 stays open). **`isBackgroundRestricted()`** (`ActivityManager.isBackgroundRestricted()`; documented API, **not yet tested** on the device) is a separate signal from battery optimization: default battery optimization was compatible with detection in the measured runs, while the explicit "Restricted" background setting stopped the service about 1 min after it was applied and refused restarts from the background. When it is true, `DetectionStatus` is `RESTRICTED` and the home screen explains it in neutral words with a path to the system app settings. `PermissionsState` carries `backgroundRestricted` next to the three permissions. Exposes `StateFlow<PermissionsState>`, refreshed on `ON_RESUME` and from the service cycle. The 60 s and 5 s detection times (3.4, 3.5) are targets **[PENDING: PoC-6]**.
- **AppCatalog.** Lists launcher apps through a `MAIN/LAUNCHER` query covered by `<queries>` (D11, H2), sorted alphabetically and case-insensitively (1.1), with label and icon (in-memory LRU, never persisted). Uninstalls (1.9): a runtime-registered `ACTION_PACKAGE_REMOVED` receiver while the service lives, plus reconciliation at app open and service start; the delay is **[PENDING: PoC-9]**. If PoC-9 shows missing apps, escalate to `QUERY_ALL_PACKAGES` (D11) and update 13.3.
- **BootReceiver.** Exported only for `BOOT_COMPLETED` (and `MY_PACKAGE_REPLACED` if PoC-5 requires it). It is **idempotent**: `BOOT_COMPLETED` was delivered without a reboot after a force-stop in PoC-4 (cause not verified), so it may arrive at any time and must do nothing harmful twice. It checks the permission and a non-empty selection and does nothing if `DetectionStatus` is already `ACTIVE`; otherwise it attempts one start, which **may be refused** (background start): the exception is caught, nothing is retried and `DetectionStatus` shows "Detection stopped" when the app opens. PoC-5 (reboot) was not executed, so reboot resume is not promised (4.7, CL4).
- **Clock.** `nowWallMs()`, `elapsedRealtimeMs()` (monotonic), `zone()`. It exists because CL8 and 8.12 forbid depending on system time directly and the properties of R8 and 10.12 use a simulated clock. The interface lives in the domain; the Android implementation in `platform/time`.

### Onboarding, LocaleProvider and FugaTheme [MVP]

Onboarding is a state machine with progress in DataStore (`onboarding_step`), skippable steps and resume from the first unresolved step (2.8); see "Onboarding and permissions". `LocaleProvider` and `FugaTheme` are in "Localization and appearance (R17)".

## Domain Contract

Everything here lives in `:domain` (DD1) and runs on the JVM. Scope: MVP.

### Input types

```
enum class Language { EN, ES }                       // shipped languages

data class SessionFacts(
    val sessionKey: String,          // app + Session start
    val appId: String,               // package name; never displayed by the engine
    val appDisplayName: String,      // already resolved; the engine NEVER uses PackageManager
    val durationSeconds: Long,
    val alreadyInvited: Boolean      // 4.5, 8.2
)

data class IntentionRef(val id: Long, val text: String, val active: Boolean)   // text already trimmed

data class LimitsState(                // projection of the LimitState row
    val dailyCount: Int, val dailyDateKey: String?,                  // ISO local date the daily counter refers to
    val consecutiveRejections: Int, val rejectionsDateKey: String?,  // ISO local date the Rejection counter refers to
    val pausedUntilMs: Long?,                                        // single Pause instant (8.5)
    val lastOfferedIntentionId: Long?
)

data class LimitsSettings(
    val dailyCap: Int, val quietStart: LocalTime, val quietEnd: LocalTime,
    val pauseMinutes: Int            // Person-chosen Pause, 15..240 (default 60, D18); "until end of day" is not configurable
)
// "Later" is a fixed 60-minute Pause (LATER_PAUSE_MINUTES = 60, D18). It is not in LimitsSettings and not configurable.

data class DecisionInput(
    val session: SessionFacts,
    val thresholdSeconds: Long,       // effective Threshold (Person or Demo) * 60, chosen by the caller
    val intentions: List<IntentionRef>,
    val preferredIntentionId: Long?,  // association of the Observed_App (D22)
    val limits: LimitsState, val settings: LimitsSettings,
    val nowMs: Long, val zone: ZoneId,
    val language: Language,           // language selected at decision time (17.5)
    val demo: Boolean                 // only marks the result; changes no rule
)
```

The Threshold is shown in minutes (1.6); the engine receives seconds so Demo_Mode can use the 15-second Demo Threshold (initial target, D2). "duration ≥ Threshold" equals comparing whole minutes (6.1). Without active Intentions the result is always a Skip (D16).

### Output types

```
data class VerifiableFacts(           // 6.2
    val appId: String, val appDisplayName: String,
    val durationSeconds: Long, val durationMinutes: Long,   // ⌊seconds / 60⌋
    val thresholdMinutes: Long, val reachedThreshold: Boolean
)

enum class SkipReason {
    NOT_PROLONGED, PAUSE_ACTIVE, QUIET_HOURS, DAILY_CAP,
    REJECTION_SPACING, ALREADY_INVITED_IN_SESSION, NO_ACTIVE_INTENTION
}

sealed interface Decision {
    data class Invite(val content: InvitationContent, val facts: VerifiableFacts) : Decision
    data class Skip(val reason: SkipReason, val facts: VerifiableFacts) : Decision   // 6.7, 6.12
}

data class InvitationContent(
    val templateId: String, val body: String,
    val offeredIntentionId: Long,         // an Invitation always has an Intention
    val selectionSource: SelectionSource, // PREFERRED | ROTATION
    val actions: List<InvitationAction>   // VIEW_OPTIONS, LATER, NOT_NOW
)

enum class UserResponse { ACCEPTED, NOT_NOW, LATER, IGNORED, NOT_DELIVERED, CLOSED_NO_INTENTION }
```

`NOT_PROLONGED` is the result of 6.1, not a limit; it consumes nothing. `NO_ACTIVE_INTENTION` is not an Intervention_Limit either: it is a precondition evaluated after the five limits (6.7, RN12). A Skip is returned, never persisted (10.17).

### Contract

```
interface InsightEngine { fun decide(input: DecisionInput): Decision }
interface InsightProvider {                      // R16; only composes text
    fun compose(facts: VerifiableFacts, selected: IntentionRef, source: SelectionSource, language: Language): InvitationContent
}
```

`decide` is total and has no access to the clock, default `Locale`, `Random` or non-deterministic map order (everything is ordered by `id`; case mapping uses `Locale.ROOT`). Same inputs give the same facts and the same text byte for byte (6.8).

### Evaluation order

```mermaid
flowchart TD
    A[decide input] --> B{"duration at least Threshold?"}
    B -- no --> S0[Skip NOT_PROLONGED]
    B -- yes --> L1{Pause in effect?}
    L1 -- yes --> S1[Skip PAUSE_ACTIVE]
    L1 -- no --> L2{local time in quiet hours?}
    L2 -- yes --> S2[Skip QUIET_HOURS]
    L2 -- no --> L3{"daily count at least cap?"}
    L3 -- yes --> S3[Skip DAILY_CAP]
    L3 -- no --> L4{"3 consecutive Rejections today?"}
    L4 -- yes --> S4[Skip REJECTION_SPACING]
    L4 -- no --> L5{Session already invited?}
    L5 -- yes --> S5[Skip ALREADY_INVITED_IN_SESSION]
    L5 -- no --> E{any active Intention?}
    E -- no --> S6[Skip NO_ACTIVE_INTENTION]
    E -- yes --> SEL[Select Intention]
    SEL --> C1[provider.compose]
    C1 --> I[Invite]
```

1. **Classification (6.1):** `reachedThreshold = durationSeconds >= thresholdSeconds`; otherwise `Skip(NOT_PROLONGED)`.
2. **Limits (8.1), in this order:** (1) Pause in effect, (2) quiet hours, (3) daily cap, (4) Rejection spacing, (5) one Invitation per Session. The first that blocks gives the reason. State is first normalized with `LimitsPolicy.effective`.
3. **No provider or selector runs if a limit blocks** (6.3); tested with a spy provider.
4. **Precondition (D16):** with no active Intention, `Skip(NO_ACTIVE_INTENTION)` (6.7). No variant, no generic notice, no generic catalog.
5. **Selection:** active Intentions ordered by `id`. (a) D22: an active preferred Intention is the first candidate (6.4). (b) 8.9 is a **selection rule, not a block**: if more than one is active and the candidate equals `lastOfferedIntentionId`, it is dropped for rotation; with one active, that one is offered (6.5). (c) Rotation: first active `id` greater than `lastOfferedIntentionId`, else the first active one (deterministic, a design choice). (d) If the preferred equals the last offered and another is active, **8.9 prevails** (stated in 6.4).
6. **Composition:** `provider.compose(facts, selected, source, language)`.

### Effects of the result (outside the engine)

The engine does not write; the caller applies `LimitsPolicy`:

| Operation | Effect |
|---|---|
| `effective(state, nowMs, zone)` | `dailyDateKey` ≠ today → daily count 0. `rejectionsDateKey` ≠ today → Rejection counter 0 (the counter resets at the start of the next Local_Day, so a Rejection block ends at 00:00:00 with no extra field). Past `pausedUntilMs` → absent |
| `onDecision(state, offeredId, nowMs, zone)` | `dailyCount += 1` on the local date of `nowMs` (8.3); `lastOfferedIntentionId = offeredId` |
| `onResponse(state, response, nowMs, zone, settings)` | `NOT_NOW`, `IGNORED`: effective counter + 1, `rejectionsDateKey` = local date of `nowMs`; at 3 (D18) the spacing limit blocks until the date changes. `ACCEPTED`: counter 0 (8.8). `LATER`: counters unchanged; `pausedUntilMs = max(existing, nowMs + LATER_PAUSE_MINUTES)` with the fixed 60 minutes (7.9, D18). `NOT_DELIVERED`, `CLOSED_NO_INTENTION`: no change |
| `pause(state, kind, nowMs, zone, settings)` | Person-chosen Pause: end = `nowMs + pauseMinutes` (15 to 240) or `LocalDate.plusDays(1).atStartOfDay(zone)` (correct across DST); new `pausedUntilMs = max(existing effective, end)`: **a longer Pause is never shortened** (8.5) |
| `cancelPause(state)` | `pausedUntilMs = null` (8.6) |

An `IGNORED` Rejection is stamped with the local date when the record is finalized. "Later", "Not delivered" and `closed_no_intention` are never Rejections and never reset the counter. A Pause is an **instant** computed with the zone in effect at activation; a later zone change does not alter it. `dailyDateKey` and `rejectionsDateKey` stay fixed once assigned (8.12, CL8); the current date and quiet hours use the zone in effect at each evaluation.

**Quiet hours** (`start` included, `end` excluded): if `start < end`, `start ≤ t < end`; if `start > end` (crosses midnight), `t ≥ start` or `t < end`; `start == end` is invalid.

**Settings validation (8.10, 8.11):** `LimitsSettings.validate(proposed, ranges)` accepts or rejects and never clamps silently: `1 ≤ dailyCap ≤ capMax`; `start ≠ end` with interval length within `quietMin..quietMax` (`quietMin ≥ 1`, `quietMax < 1440`); `pauseMinutes` within `15..240`. `LimitRanges` are the approved D18 ranges, listed below. UI selectors offer only in-range values (defense in depth). The 3-Rejection threshold is not configurable, and no accepted value disables a limit. The Demo_Mode limits profile goes through the same `validate` and ranges (11.7).

**Limit ranges (D18, approved).** Defaults and ranges are the approved values. Cap, quiet hours and the Person-chosen Pause are configurable only inside these ranges, and no accepted value turns a limit off.

| Setting | Default (D18) | Range |
|---|---|---|
| `dailyCap` | 3 | 1 to 6 |
| Quiet hours | 22:00 to 08:00 | Interval length 1 h to 12 h (`quietMin` = 60, `quietMax` = 720 minutes) |
| `pauseMinutes` (Person-chosen Pause) | 60 | 15 to 240 minutes |
| Pause "until end of day" | Next local midnight | Not configurable |
| "Later" | 60-minute Pause | Fixed at 60 minutes, not configurable |
| Rejections before spacing | 3 | Not configurable |

The Demo profile uses the same ranges and the same `validate`.

**Limits settings screen (8.7) as designed** (owner approval 28 Nov 2026; D18 values and ranges unchanged; built on the PC 28 Nov 2026, NOT verified on the device).

- **Scope.** Settings "Limits" edits the NORMAL profile only: daily cap and quiet hours start and end. It shows as fixed text "Later" = 60 minutes and the 3-Rejection spacing until the next local day. It has a row "Thresholds per app" that navigates to Apps (the normal Threshold stays per app, 5 to 120 min, default 15, D2 open; no global default Threshold, so `default_threshold_minutes` is not used by this screen).
- **DataStore keys (normal profile only).** `limits_daily_cap` (Int, default 3), `limits_quiet_start_min` (Int, minutes since local midnight, default 1320 = 22:00), `limits_quiet_end_min` (Int, minutes since local midnight, default 480 = 08:00). They take the place of `quiet_start_min`, `quiet_end_min` and `daily_cap` in the DataStore table for the normal profile. The Demo profile stays in `DomainDefaults` and never reads these keys. A missing, non-integer or out-of-range stored value (cap outside 1 to 6, minutes outside 0 to 1439, start equal to end, duration outside 60 to 720 minutes) falls back to the defaults as a whole set with no error, never clamped. Person-chosen Pause lengths are not stored: the selector (15 to 240 min) is a one-shot action.
- **Validation.** The screen builds a proposed `LimitsSettings` and runs the existing `LimitsSettings.validate(proposed, LimitRanges)`; no second rule set. Refusal never clamps; each reason (cap out of range, start equal to end, duration under 1 h or over 12 h) shows a message next to its field (EN/ES) and keeps the previous saved value (8.11). Midnight crossing is valid when the duration is within 1 to 12 hours. A failed write keeps the previous values and shows the 8.11 message.
- **Planner.** `LimitProfiles.normal` is built from the stored values (one snapshot per decision); `settingsFor(demoMode)` still chooses Demo or normal; `LimitsPolicy`, `QuietHours` and the InsightEngine do not change.
- **Restore defaults.** An action with a two-option dialog (confirm, cancel). Confirming writes cap 3 and 22:00 to 08:00 to the three keys, and nothing else: `limit_state` (daily count, consecutive Rejections, `paused_until_ms`), `demo_limit_state`, the Demo profile and History are not touched.
- **Pause UI.** Settings offers a selector within 15 to 240 minutes and "Until the end of the day". Starting writes `paused_until_ms` of the normal `limit_state` through the existing rule of 8.5 (the later of the existing and the new instant; the same field as "Later"). Home shows a quiet line "Pause until HH:mm" or "until tomorrow" with a cancel action while `paused_until_ms` is in the future; cancel clears only that field in the normal state (8.6). Neither action reads or writes `demo_limit_state`.
- **UI checks.** Targets 48 dp or more, EN and ES strings, light and dark, 200 % font with scrolling, one primary action per state, field errors with icon and text.

### Template catalog [MVP]

**Templates are text resources (17.1).** Each shipped language has its own catalog with **the same ids and placeholders** `<app>`, `<n>` (whole minutes), `<intention>`. The catalog is one resource file per language in `:domain` (`templates_en`, `templates_es`), placed on the module classpath. `:domain` stays pure JVM: it reads them only through its own interface, with no Android API and no `Context`.

```
interface TemplateSource {
    fun load(language: Language): Map<String, String>     // key = templateId[.pluralCategory] -> text with placeholders
}
```

- `TemplateCatalog` is built from a `TemplateSource`. The production implementation reads the classpath resource of the requested language (the loader lives in `:domain`, uses `java.io` and `java.nio` only and fixes UTF-8). Tests pass an in-memory `TemplateSource`.
- No visible text is hard-coded in `:domain`, in the UI or in notification code. The renderer holds structure (placeholder substitution, truncation, plural category), never wording. The ellipsis "…" is not wording; it is a fixed truncation mark. If a key is missing the catalog fails at start-up in tests, never silently falls back to another language (17.5).
- Parity between `templates_en` and `templates_es`, and between the Android string resources, is checked automatically (see "Localization and appearance" and "Testing Strategy", 17.14).

| Id | Applies when | English | Spanish |
|---|---|---|---|
| `go_back_rotation` (`other`) | Rotation, `n ≥ 2` | `Back to: <intention> - Would you like to pick it up? You have been in <app> for <n> minutes.` | `Volver a: <intention> - ¿Quieres retomarlo? Llevas <n> minutos en <app>.` |
| `go_back_rotation` (`one`) | `n = 1` | `Back to: <intention> - Would you like to pick it up? You have been in <app> for 1 minute.` | `Volver a: <intention> - ¿Quieres retomarlo? Llevas 1 minuto en <app>.` |
| `go_back_rotation` (`zero`) | `n = 0` (sub-minute Demo Threshold, 15 s initial target, D2) | `Back to: <intention> - Would you like to pick it up? You have been in <app> for less than a minute.` | `Volver a: <intention> - ¿Quieres retomarlo? Llevas menos de un minuto en <app>.` |
| `linked_intention` | The Intention comes from the app association (D22) | `Back to: <intention> - Would you like to pick it up again? It is your intention for this moment.` | `Volver a: <intention> - ¿Quieres retomarlo? Es tu intención para este momento.` |

Actions are always View options, Later, Not now ("Ahora" is never an action label; owner decision 20-21 Nov 2026). There is no Template for the no-Intention case (D16). **Order of the text (B2 decision, 21 Nov 2026):** the Intention first, then a short invitation, then the time and context, so that the Intention shows in the collapsed view (about 40 characters): it starts at character 9 (English) or 10 (Spanish). The Template contract, the placeholders and the selection logic are unchanged; the Intention is truncated at a grapheme boundary when the 160-character limit needs it, and it then keeps its position at the start. 6.6 allows only app, duration and Intention as variable data.

**Renderer rules**
- Digits are ASCII without separators. Plural categories `zero`, `one`, `other` for both shipped languages; a new language defines its own.
- `<app>` is trimmed to 40 code points plus "…" if longer (a design value so the body can respect 160).
- **Length (7.3):** the body has at most 160 **code points**. If longer, **only the Intention text** is truncated: keep the longest run of whole **grapheme clusters** that fits in `k − 1` code points (never splitting a flag, ZWJ sequence or combining mark; D19-N1), strip trailing spaces, add "…", with `k` the space left after the rest of the rendered Template. Always satisfiable with `<app>` ≤ 40. The 160 is a platform limit in code points and is unchanged by D19-N1.
- **Grapheme counting (D19-N1, closed 10 Nov 2026):** the visible length of an Intention is its number of Unicode extended grapheme clusters, from ONE function, `Graphemes.count` (`app.fuga.domain.text`, `java.text.BreakIterator.getCharacterInstance(Locale.ROOT)`). `IntentionValidator` (also used by the Room store through `IntentionRules`), the on-screen counter (`IntentionValidator.visibleLength`) and the Renderer truncation (`Graphemes.boundaries`) all call it. `TextValidator` stays generic with an explicit `LengthUnit` (`GRAPHEMES` for Intentions, and, since D19-N2 (approved 14 Nov 2026), also `GRAPHEMES` for Space names; `SpaceNameValidator.visibleLength` feeds the future counter). **Caveat:** on the JVM used for tests (JBR 21, JDK 20 or later) `BreakIterator` follows extended grapheme clusters; on a device the result depends on the platform Unicode data (ICU) and can differ from the JVM for very new emoji sequences. The official Android docs consulted do not state the implementation of `java.text.BreakIterator`, so the device behaviour is checked manually by the owner, not assumed.
- **Forbidden terms,** two sets per language, compared after normalization (lowercase with `Locale.ROOT`, diacritics removed):

| Set | English roots | Spanish roots | Applied to |
|---|---|---|---|
| `NEUTRALITY` (10.5, 17.6) | success, failure, fulfilment, fulfillment, mission completed, streak, penalty | éxito, fracaso, cumplimiento, misión completada, racha, penalización | All UI and History strings of that language |
| `INVITATION_TONE` (6.10, 7.4) | the above plus punishment, guilt, wasted, you lost, you should, you must, you have to, you can't, block | lo anterior más castigo, culpa, desperdici-, perdiste, deberías, debes, tienes que, no puedes, bloque- | Fixed text of Templates and notification titles and actions |

These sets are reviewed on approval. They apply to **fixed text**; the Intention text belongs to the Person and is shown as written.

## Data Models

### Room entities

```mermaid
erDiagram
    INTENTION ||--o{ OBSERVED_APP : "preferred (SET NULL)"
    INTENTION ||--o| SPACE : "linked (SET NULL, unique)"
    INVITATION_RECORD ||--o| ARRIVAL : "optional link (SET NULL)"
    SPACE ||..o{ ARRIVAL : "spaceId without foreign key"
    INTENTION ||..o{ INVITATION_RECORD : "offered/chosen without foreign key"
    LIMIT_STATE
    SESSION_STATE
    MONITOR_CHECKPOINT
```

| Entity | Fields and rules | Req. | Scope |
|---|---|---|---|
| `ObservedApp` | `packageName` (key), `displayName` (label cache), `thresholdMinutes` (the Person's; the Demo one is **not** stored here, RN4), optional `preferredIntentionId` (FK `SET NULL`, indexed), `observed` (default 1; B2-H2: 0 = deselected, the row keeps its configuration and the app is not observed). Never an archived Intention: archiving clears it, deselected rows included | R1, 11.4 | MVP |
| `Intention` | `id` `AUTOINCREMENT` (ids **never reused**), `text` (trimmed, 1..80 visible characters = grapheme clusters, D19/D19-N1), `isActive`; no date, subtasks, checkbox or reminders (5.11). `encrypted` flag only if selective encryption is built | R5 | MVP (`encrypted`: STRETCH) |
| `Space` | `id`, `name` (1..50), `tokenHash` (32 bytes, **unique**), optional `intentionId` (FK `SET NULL`, **unique**: one Space per Intention, D22). Never an archived Intention. Never the clear token. `encrypted` flag as above | R9, D15 | MVP (flag: STRETCH) |
| `InvitationRecord` | The fields of 10.1: `decidedAtMs`, `packageName`, `sessionDurationSeconds`, `offeredIntentionId`, `chosenIntentionId`, `response` ∈ {accepted, not_now, later, ignored, not_delivered, closed_no_intention}, `demo`. **No FK** to `Intention` (10.14). Technical columns `id`, `publishedAtMs` (DD5) and `respondedAtMs` (the instant the response was recorded; the DD3 link window counts from it); `response` is `NULL` while pending. Index on `decidedAtMs` | R10 | MVP |
| `Arrival` | Own entity (10.16, DD3): `id`, `spaceId` (**no FK** here; built with FK `SET NULL`, see "Arrival as built"), `arrivedAtMs`, optional `invitationId` (FK `SET NULL`). Can exist without an Invitation. Indexed on `arrivedAtMs`, `invitationId` | 9.4, 9.8, 10.16 | MVP |
| `LimitState` | Single row. `dailyCount` + `dailyDateKey`; `consecutiveRejections` + `rejectionsDateKey` (the local date the Rejection counter refers to); `pausedUntilMs` (single instant for any Pause, including "Later"); `lastOfferedIntentionId`. No separate block column: the Rejection block is derived (counter ≥ 3 and `rejectionsDateKey` = today) | R8, 13.6 | MVP |
| `SessionState` | Per Observed_App with an open Session: `startedAtMs`, `lastActiveMs`, `invited`; deleted when the Session closes | 4.7, 13.6 | MVP |
| `MonitorCheckpoint` | Single row `lastProcessedEventMs` | 4.7, 13.6 | MVP |
| `Rato` (D32, NOT built; Room 9) | Time at a Space or with an Intention. Not a `Session`. Fields and rules in "Rato (MVP) as designed" below | R18 | MVP (names approved, D32-N1, 28 Nov 2026) |

There is no usage-events table. The 7-day view (STRETCH, D20) adds no table: it is computed from system data without persisting events or aggregates (10.20).

### As built in B2 (20 Nov 2026)

Implementation notes. They describe what Room schema version 5 (`MIGRATION_4_5`) and the B2 code contain; the entities, rules and Properties above are unchanged. Behavior on the reference device was checked on 20 Nov 2026 (`docs/validation/step-b-detection-device.md`); items marked PROVISIONAL were not confirmed there.

**Table `invitation_record`** (as built in B2):

| Column | Notes |
|---|---|
| `session_key` | Unique digest of the Session identity; the unique index is the second guard, after an in-memory set, that gives one record per Session |
| `decided_at_ms` | Instant of the decision |
| `local_day` | Local day of the decision |
| `package_name` | App of the Session (stored as in `InvitationRecord` above, never logged) |
| `session_duration_seconds` | Duration used for the evaluation (the frozen duration for a Session in tolerance) |
| `session_started_at_ms` | Start of the Session; measurement field: publication delay = `published_at_ms` minus (`session_started_at_ms` + Threshold) |
| `offered_intention_id`, `chosen_intention_id` | References without foreign key to `intention` (design 10.14) |
| `response` | Null while pending; otherwise one of the values in `InvitationRecord` above |
| `demo` | Demo_Mode flag at the decision |
| `published_at_ms`, `responded_at_ms` | Publication and response instants |
| `notification_id` | Id of the posted notification (rule below) |

**Table `limit_state`** (as built in B2): a single row with `daily_count`, `daily_date_key`, `consecutive_rejections`, `rejections_date_key`, `paused_until_ms` and `last_offered_intention_id`. The record and the counters change in one Room transaction.

**DataStore key `demo_enabled`** (Boolean, default false): as in the DataStore table below. In B2 it turns on the effective Threshold of 15 s and the 1 s polling; the normal limits still apply.

**Notification ids** (as built in B2): the id of an Invitation notification is the record id modulo 10^8, plus 1000. Id 1 is the service notification. Reconciliation ignores any id below 1000 (including the automatic group summary with id 0 seen in PoC-7) and any id FUGA did not post.

**Injected values, PROVISIONAL:**
- Expiry of a published Invitation: 30 minutes (`setTimeoutAfter`). Requirement 7.11 and D18 give no default; PoC-7 measured up to 30 minutes. Not exercised on the device in B2 (P7 not run).
- Reconciliation grace: 10 seconds. Not exercised on the device in B2 (P8 not run).

**Evaluation of a Session in tolerance:** a Session that left the app and is within the interruption tolerance is evaluated with its frozen duration (the duration at the last foreground instant), and only if that duration reached the Threshold. Covered by JVM tests; not observed on the device in B2.

**No retroactive Invitations (finding B2-H1, owner decision 20-21 Nov 2026):** on the device, the loop resumed from the persisted cursor and a Session that began before detection was started was evaluated at the first tick (209 s). Now `MonitorLoop` takes `freshStart`. `DetectionController.start()` asks for it (through `MonitorRunState.requestFreshStart`) only when the service is not running, and `AppContainer.newMonitorLoop()` consumes it once. With `freshStart` the first tick ignores the saved checkpoint, starts the cursor at `Clock.nowWallMs()` and starts with an empty tracker; the first committed tick overwrites the old checkpoint. A Session starting exactly at the start instant is read by the next query (the cursor is inclusive) and processed normally; a Session that began earlier produces no event in the new run and is never evaluated. When Android restarts the service (null intent), `freshStart` is false and the checkpoint resumes (4.7); it holds only what came after the Person's last start. `BootReceiver` does not exist yet; when it is built, a boot start is a system start, not a Person start (to be decided then). Covered by JVM tests; not verified on the device. Note for the owner in `decisions.md`, section 9.4.

**Deselected apps (finding B2-H2, owner decision 20-21 Nov 2026), schema version 6 (`MIGRATION_5_6`):** `observed_app.observed INTEGER NOT NULL DEFAULT 1`. `ObservedAppDao.observeAll`, `observeCount` and `byPackage` read `observed = 1` only, so the monitor set, the evaluation lookup, Home and the selection list treat a deselected app as not observed. `select` on a deselected row sets `observed = 1` (Threshold, preferred Intention and name are kept); `deselect` sets `observed = 0` and deletes nothing. `anyByPackage` reads the row regardless of the flag, and `delete` remains for the uninstall path (1.9). The checkpoint tracker drops the Sessions of an app that is no longer observed at the next tick, and the usage source maps non-observed apps to an anonymous signal, so no event of a non-observed app is persisted (4.10, 13.5).

### Why counters live in Room and settings in DataStore

Limit counters change in the same Room transaction as the `InvitationRecord` (DD5), and a counter derived from History rows could be bypassed by deleting the History (10.7, RN10). Settings are a few key-value entries with no relations, so DataStore fits; the engine receives a snapshot. Rejected: proto DataStore, `SharedPreferences`, settings duplicated in Room.

### DataStore keys

| Key | Type | Default | Notes |
|---|---|---|---|
| `quiet_start_min`, `quiet_end_min` | Int | 22:00, 08:00 (D18) | Validated against the ranges |
| `daily_cap` | Int | 3 (D18) | Validated against the ranges |
| `pause_minutes` | Int | 60 (D18) | Person-chosen Pause, 15 to 240; validated. "Later" is not stored: it is the fixed 60 minutes |
| `demo_enabled` | Boolean | false | Persists across restarts (11.2) |
| `demo_threshold_seconds` | Int | 15 (initial target, D2) | Global or per app; in seconds; outside the normal 5 to 120 minute range on purpose and valid only in Demo_Mode; never mixed with `thresholdMinutes` |
| `default_threshold_minutes` | Int | 15 (initial target, D2) | Default for a newly observed app; accepted range 5 to 120 minutes, injected as `ThresholdPolicy(default, min, max)` |
| `demo_limits_profile` | Values | Same defaults as the Person's profile unless the demo guide sets others inside the ranges | Separate, always visible, validated, never disabled |
| `language_setting` | SYSTEM / EN / ES | SYSTEM (D9) | Invalid or missing → SYSTEM; a system language other than English or Spanish shows English; no error (17.13) |
| `theme_mode` | SYSTEM / LIGHT / DARK | SYSTEM (D9) | Invalid or missing → SYSTEM, no error |
| `landscape` | BOSQUE / MAR / PARAMO / ATARDECER | BOSQUE (D28) | Invalid or missing → BOSQUE, no error (17.15); independent of `theme_mode`; no domain use |
| `onboarding_step`, `onboarding_done` | String / Boolean | first step / false | 2.8 |
| `permission_asked_*` | Boolean | false | "Not asked" versus "denied" |
| `ai_consent_*` | Boolean | n/a | **FUTURE:** name reserved, not created or read in the MVP (D21) |

### History, references and Arrivals

- **Deleted Intention (10.14).** No FK on the Intention ids; after deletion the History shows "Intention deleted"; non-reuse of ids prevents a later mismatch. Archived Intentions keep their text.
- **App of the record.** `packageName` is stored; the name is resolved on screen, falling back to the package name if uninstalled.
- **`closed_no_intention`** records appear with a neutral label and are not Rejections.

### DD3: Arrival as its own entity (provisionally approved; link rule closed)

An Arrival happens **after** the Invitation record is finalized, can take hours, and 9.4 requires recording it even without an Invitation. So: own `Arrival` entity with an optional link to `InvitationRecord` (10.16). The structure is reconfirmed with DD1 to DD7 after the critical PoCs; the link rule below is closed.

- **Link rule (closed):** an Arrival is linked to an `accepted` Invitation whose chosen Intention is linked to that Space and whose acceptance response happened at most 60 minutes before the Arrival. The 60 minutes are counted from the acceptance response (the instant the response was recorded), not from the decision or the publication. If several Invitations qualify, the most recent accepted one is linked. An Invitation that already has an Arrival is not linked again. The window is a parameter of the pure link function (`ArrivalLinker(windowMinutes = 60)`), not a literal inside it.
- A later Arrival (more than 60 minutes after the acceptance, or with no qualifying Invitation) is saved as an independent record and shown as its own entry ("Arrival at <Space>"); the History joins Arrivals to Invitations.
- An Arrival is presented as proximity to the Space only, never as proof that an activity was done (9.17).
- **A6 (9.8, closed):** deleting a Space leaves `spaceId` dangling on purpose. Previous Arrivals are kept and shown with their time and the label **"Space removed"** (a string resource). The rest of the History is not modified retroactively.
- 90-day retention also applies to `Arrival`.

Rejected: Arrival columns inside `InvitationRecord` (forces updating finalized records; no Arrival without an Invitation).

### Migrations and retention

`exportSchema` on, schema JSONs versioned; an explicit `Migration` and a `MigrationTestHelper` test per version; **never** `fallbackToDestructiveMigration` (no backup, RN6, 13.9). The STRETCH encryption adds an `encrypted` column and a startup data migration. `RetentionJob` deletes `InvitationRecord` and `Arrival` rows older than `now − 90 × 24 h` (D14, 10.8) when the app opens and at the first cycle of a new Local_Day, after finalizing expired pending records; on failure it keeps everything and retries (10.10).

## Rato (MVP) as designed (D32; scope and D32-N1 to D32-N17 APPROVED 28 Nov 2026; code in phases R1 to R3, NOT verified on the device)

Design for requirement 18. Names approved (D32-N1): the entity is `Rato`, the English label "Stay", and `Session` is never the product name of a Rato (the usage Session of an Observed_App keeps its name). Every `D32-Nx` tag is in `decisions.md` 4.15 and `docs/rato-reconciliation.md`. Rato v2 items (3-hour reminder, notes, hide the time, notification, weekly phrase, statistics, pause, Space change, advanced restart recovery, categories, goals, streaks, gamification) are FUTURE and not designed here.

### Domain model (`:domain`, package `app.fuga.domain.rato`, pure Kotlin)

- `RatoStartedBy` ∈ {`NFC`, `MANUAL`} and `RatoEndedBy` ∈ {`NFC`, `MANUAL`, `AUTO_CAP`}.
- `ActiveRato(id, spaceId?, startedAtMs)`: the facts the tap policy needs.
- `RatoDuration.seconds(startMs, endMs) = max(0, (endMs - startMs) / 1000)`; a negative span (clock change) is 0. `RatoDuration.minutes(seconds)` and `RatoDuration.display(seconds)` give a value type, not a string: `LessThanOneMinute`, `Minutes(n)` below 1 h, or `HoursMinutes(h, m)`; the app maps it to resources ("Less than 1 min", "42 min", "1 h 05 min"); no seconds ever; a Rato under 60 s is saved (D32-N5). Pure, locale-neutral (the app formats with plural resources).
- No default `Locale`, no `Random`, no direct clock access: instants are passed in (technical conventions).

### Tap policy (replaces `HandleSpaceTap`/`TapOutcome` of the original spec for the MVP)

`RatoTapPolicy.decide(active: ActiveRato?, tappedSpaceId: Long, ratoOfferPossible: Boolean): TapDecision` is a pure function; the debounce stays in `ArrivalDebounce` (5 s, monotonic, `[PROVISIONAL]`) and runs first.

| Situation | `TapDecision` | Effect in `:app` |
|---|---|---|
| Debounced repeat | `Ignored` (decided by `ArrivalDebounce`, before the policy) | Nothing |
| No active Rato | `RecordArrival(offerRato = ratoOfferPossible)` | Arrival recorded as today (9.4); the card shows the two actions when `offerRato` (18.1), else the 3 s card |
| Active Rato whose `spaceId` equals the tapped Space | `EndRato` | Rato ended with `ended_by = NFC`; NO Arrival recorded `[APPROVED: D32-N13]` |
| Active Rato of another Space, or a manual Rato (no Space) | `RecordArrival(offerRato = false)` | Arrival recorded as today; the Rato is unchanged; no prompt `[APPROVED: D32-N6]` |

Out of the MVP: `SpaceChangeNeedsChoice` and its bottom sheet (FUTURE).

`ratoOfferPossible` is true when no Rato is active and at least one active Intention exists (D16). The Intention used is the Space's linked one, else the most recently created active one; none means no offer `[APPROVED: D32-N12]`.

### Room (version 9, `MIGRATION_8_9`, schema `9.json`)

New table `rato` (singular, like `arrival`). The migration only creates the table and its indexes; no other table is read or altered; no destructive migration.

| Column | Type | Notes |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT | `Long`, never reused (corrects the UUID of the original spec) |
| `started_at_ms` | INTEGER NOT NULL | Epoch UTC ms from the injected Clock (wall time) |
| `ended_at_ms` | INTEGER NULL | NULL means active |
| `duration_seconds` | INTEGER NULL | Set when the Rato ends: `max(0, ...)`. Redundant with start and end, kept as the owner asked `[APPROVED: D32-N11]` |
| `started_by` | TEXT NOT NULL | `NFC` or `MANUAL` |
| `ended_by` | TEXT NULL | `NFC`, `MANUAL` or `AUTO_CAP`; NULL while active |
| `intention_id` | INTEGER NULL | NO foreign key (10.14; ids are never reused) |
| `space_id` | INTEGER NULL | FK to `space`, `ON DELETE SET NULL`; NULL for a manual Rato |
| `arrival_id` | INTEGER NULL | FK to `arrival`, `ON DELETE SET NULL`, UNIQUE; the Arrival that offered it |
| `intention_text_snapshot` | TEXT NOT NULL | Copy at the start; never logged; erased only by delete-all or the 90-day retention `[APPROVED: D32-N14]` |
| `space_name_snapshot` | TEXT NULL | Same |
| `demo` | INTEGER NOT NULL | Demo flag of the Arrival that started it; manual start: the Demo_Mode in effect `[APPROVED: D32-N15]` |

Indexes: `started_at_ms`, `ended_at_ms`, `arrival_id` (unique). Room has no partial unique index, so the "one active Rato" rule is a transaction, not a constraint.

### `RatoRepository` (`:app`, `data/repo`)

- `start(...)`: ONE `@Transaction` in the DAO: `SELECT ... WHERE ended_at_ms IS NULL LIMIT 1`; if a row exists return `AlreadyActive` and write nothing; otherwise insert. SQLite serializes writers, so two concurrent starts end with one row and one `AlreadyActive`.
- `end(endedBy, nowMs)`: one transaction that reads the active row, computes `duration_seconds` and updates it; returns `NoActive` when none.
- `closeExpired(nowMs)`: one transaction that closes every active row with `nowMs - started_at_ms >= 12 h` as `AUTO_CAP` (above). Called on opening, on the minute refresh and before any start or end; no service or alarm. of the active row (single source of truth; the process may die at any time).
- If a state with two active rows ever existed (corruption), `start` and `observeActive` take the newest and `end` closes all of them at `nowMs`; this is a defensive rule, not a feature.
- `HistoryRepository.deleteAll()` also deletes closed `rato` rows (same transaction; an active row stays). `purgeExpired(nowMs)` deletes closed rows with `started_at_ms` strictly older than 90 days; an active row is never purged. A failure rolls back everything (10.10).
- Nothing is persisted from a Skip, and no raw usage event is stored (4.10, 13.5).

### Planner: `SkipReason.RATO_ACTIVE`

`EvaluationRequest` gains `ratoActive: Boolean` (default false, so existing tests stay valid). In `InvitationPlanner.plan`, after `NO_ACTIVE_INTENTION` and `NOT_PROLONGED` and before the limits, `ratoActive` returns `Plan.Skip(RATO_ACTIVE, facts)`. It reads and changes no `LimitsBook` state and persists nothing (10.17). It applies to both profiles. Every exhaustive `when` over `SkipReason` is reviewed. A usage Session still prolonged after the Rato ends can invite once (the Skip does not mark the Session). Proposed Property 29 (D32-N4 is approved; it is numbered 29 in `tasks.md` 20.5): for every request with `ratoActive = true` the result is a Skip with `RATO_ACTIVE` unless the Skip reason is `NO_ACTIVE_INTENTION` or `NOT_PROLONGED`, and `limitsAfter` equals the input limits.

### History presentation

- The History reads `rato` joined to `arrival` by `arrival_id`. A closed Rato with an Arrival does NOT make its own row: the Arrival row gains the duration as one more line ("Time: 42 min", Spanish "Tiempo: 42 min", after the Space name and after "After an Invitation" when linked) and keeps "After an Invitation" when linked `[APPROVED: D32-N7]`. An `unclosed` Rato shows "Unfinished stay" and the 12 h duration is not presented as time spent. A closed Rato without an Arrival (manual, or its Arrival was removed by retention) is one row in THREE lines `[APPROVED PROVISIONALLY for delivery: D32-N7, row format, 29 Nov 2026]`: the kind (`history_kind_rato`: "Stay" / "Rato") with the time of day at the end; the Intention text copy in Fraunces, never truncated (with a Space copy, the Space name copy in Fraunces); and `history_rato_duration` ("Time: %1$s" / "Tiempo: %1$s") with "Less than 1 min" / "Menos de 1 min" or "42 min", or `rato_unfinished` ("Unfinished stay" / "Rato sin cerrar") for an `unclosed` Rato. Spoken sentence: ["Demo".] full date and time. kind. "Intention: <text>" (or "Space: <name>"). time line, joined in one sentence. The one-line form "Rato · <Intention> · 42 min" is superseded: three lines read better at a large font and never truncate the Intention.
- Order, "Demo" label, one-sentence TalkBack row, day headings and the 1 000-entry cap are unchanged. No "x N", no totals, no weekly phrase.
- The copies feed the Rato row, so an edit or deletion of the Intention or Space does not change it `[APPROVED: D32-N14]`; a plain Arrival without a Rato keeps "Space removed" and "Intention deleted" (9.8, 10.14).

### UI states (proposed; none built)

- **Arrival card with actions** (`SpacesUiState.arrivalNotice` gains `offerRato`): same bottom overlay, ring, haptic and polite live region; two actions of equal size, "Start a Rato" and "Just log the arrival"; no time limit while the offer is shown; closes on a choice or when the Person leaves the screen; without `offerRato` it stays the 3 s card of F10 `[APPROVED: D32-N2]`. It still does not show the Intention (9.8 table of `decisions.md`, point 6).
- **Home** (`leadRank`): active Rato first. States: no Intention (empty state, unchanged); Intention and no Rato (SECONDARY tonal action "Start a Rato", `primarioSuave`; "Stop detection" outlined); active Rato (line "At <Space> since 6:24 p. m. · 42 min", "End the Rato" is the only primary action, "Stop detection" outlined, detection chip, no "Start a Rato") `[APPROVED: D32-N8, changed]`.
- **Active-Rato screen**: a route from Home, not a destination (D30); small Claro (light on, no animation), Intention in `intencionDisplay`, Space and start time in `cuerpoSuave`, time in minutes, one primary "End the Rato" (56 dp). No eye, no padlock, no hide-time control `[APPROVED: D32-N17]`.
- **End**: brief non-blocking message with a polite live region, no "Done" button, no extra sound, about 3 s `[APPROVED: D32-N16]`.
- No new color role and no new animation (17.18). The time refreshes at most once a minute and is not a live region.

### What stays out

Everything in requirement 18.22 (the 12 h close of 18.24 is IN). No foreground service, notification, chronometer, DataStore key, permission or dependency is added. The backup exclusions already cover the database (13.x).

### Tests planned (see tasks 20.1 to 20.15)

Domain: duration (negative to 0, 59 and 60 s, boundaries, formatting), tap policy table above, planner `RATO_ACTIVE` (Kotest property, at least 100 iterations, with limits unchanged). Room: in-memory DAO (one active under two concurrent starts, end, double end), migration 8 to 9 with `MigrationTestHelper`, delete-all and retention with an active Rato. App: controller (debounce, end by tag creates no Arrival), History rows and merge, Home states, semantics, EN/ES parity and neutrality, font scale 2.0. Device checks stay manual and are not done.

## State machines and lifecycles

### Monitor_Service

```mermaid
stateDiagram-v2
    [*] --> NoPermission : start without Usage_Permission
    [*] --> NoApps : permission granted, no Observed_App
    [*] --> Active : permission and at least one app
    NoPermission --> NoApps : permission granted, no apps
    NoPermission --> Active : permission granted, with apps
    NoApps --> Active : first app selected
    Active --> NoApps : last app deselected
    Active --> Revoked : permission revoked (stop evaluating, remove notification)
    Revoked --> Active : granted again, with apps
    Revoked --> NoApps : granted again, no apps
    Active --> Stopped : service ended by the system, the Person or a restriction (seen as a stale heartbeat)
    Stopped --> Active : START_STICKY restart, the Person restarts it from the app or a notification action, or BootReceiver (may be refused)
    Stopped --> NoPermission : permission absent on restart
```

`Revoked` and `Stopped` show on the home screen through `DetectionStatus` (Permission missing, Detection stopped); `Stopped` offers restart (4.12). The explicit "Restricted" background setting is not a `MonitorState`: it is the `RESTRICTED` detection state, where a restart from the background is refused by the system. A force-stop is never recovered automatically; detection resumes only when the Person opens FUGA. Revocation may terminate the process (H6), so `Revoked` may be detected only at the next start. In `NoPermission` and `NoApps` the service does not run (1.5, 4.1).

### Session per app

```mermaid
stateDiagram-v2
    [*] --> Closed
    Closed --> Open : the observed app comes to the foreground
    Open --> InTolerance : the app leaves the foreground
    Open --> Closed : screen off (immediate, no tolerance)
    InTolerance --> Open : return gap at most 30 000 ms (PROVISIONAL, D2 open)
    InTolerance --> Closed : gap over 30 000 ms (closed at the leave timestamp), or screen off
    Open --> Prolonged : duration at least Threshold
    Prolonged --> Invited : Invite and record committed
    Prolonged --> Skipped : Skip (any reason except NOT_PROLONGED) (DD2)
    Prolonged --> InToleranceP : the app leaves the foreground
    Prolonged --> Closed : screen off (immediate, no tolerance)
    InToleranceP --> Prolonged : returns within tolerance
    InToleranceP --> Closed : tolerance expires, or screen off
    Invited --> Closed : the Session ends (including screen off)
    Skipped --> Closed : the Session ends (including screen off)
```

`Invited` and `Skipped` are terminal for evaluation (4.5, 8.2). Turning the screen off closes the Session at once from every state; it never enters tolerance (4.14). The 30 s tolerance is PROVISIONAL (source: PoC-1 and PoC-2 on the Motorola Edge 60 Fusion, API 36, single device). D2 stays open, and the value still depends on PoC-3 and PoC-4. The exact edge rule is in "Session reconstruction".

**DD2 (provisionally approved): a Skip closes the evaluation of that Session.** Alternative: re-evaluate every cycle. That would invite at exactly 08:00 inside a long Session that began in quiet hours with no change in behavior, and run the engine every cycle. Closing invites too little (principle 3) and works less. Cost: cancelling a Pause mid-Session does not yield an Invitation for that Session (8.6 is satisfied from the next Session), and the same closing applies to `NO_ACTIVE_INTENTION` (an Intention created mid-Session does not trigger an Invitation for it; see Alignment notes). The "skipped" mark lives in memory; after a process restart the Session may be evaluated once more, which is harmless because `invited` is persisted.

### Invitation lifecycle

```mermaid
stateDiagram-v2
    [*] --> Decided : Invite + transaction committed (pending row, response NULL)
    Decided --> Published : publish ok (publishedAtMs)
    Decided --> NotDelivered : notifications blocked
    Decided --> Orphan : the process dies before publishing
    Published --> Accepted : an Intention is chosen
    Published --> NotNow : Not now
    Published --> Later : Later
    Published --> Ignored : dismissed without acting, or expires
    Published --> ClosedNoIntention : offered Intention gone and no alternative
    Accepted --> Arrival : NFC read of the Space (optional)
    NotDelivered --> [*]
    NotNow --> [*]
    Later --> [*]
    Ignored --> [*]
    ClosedNoIntention --> [*]
    Arrival --> [*]
    Orphan --> [*] : kept without response, not shown
```

Counters: `Decided` increments the daily count and sets the last offered Intention; `NotNow` and `Ignored` add a date-stamped Rejection; `Later` sets `pausedUntil = max(existing, now + 60 min)` with no Rejection change; `NotDelivered` and `ClosedNoIntention` change nothing; `Accepted` resets the Rejection counter. `Arrival` is an `Arrival` row, not a record state (DD3).

### At-most-once publication (DD5, provisionally approved; PoC-7 behavior provisional)

```mermaid
sequenceDiagram
    participant L as MonitorLoop
    participant C as InvitationCoordinator
    participant E as InsightEngine
    participant DB as Room
    participant N as NotificationPublisher
    L->>C: onSessionEvaluated(session)
    C->>E: decide(input) with 500 ms time-out
    E-->>C: Invite(content, facts)
    C->>DB: transaction: pending record + LimitState + SessionState.invited
    DB-->>C: committed
    C->>N: publish(content, language)
    alt published
        N-->>C: Published
        C->>DB: publishedAtMs
    else blocked
        N-->>C: Blocked
        C->>DB: response = not_delivered
    end
```

- The decision is **recorded before** publishing. If the process dies after the commit and before `publish`, the Session is already invited and the counter advanced: nothing is duplicated, one Invitation is lost. Publish-then-record can duplicate after a restart and is rejected.
- **Orphans:** a row with `response = NULL` and `publishedAtMs = NULL` is decided but never published. It is kept without a response (no new response value is invented; `not_delivered` is used only for 7.12), not shown, counted as "decided" and not "published" in 10.11, and removed by retention.
- **Pending row:** 10.1 says to record when the Invitation ends with "exactly" its fields; DD5 needs an earlier row, so `response` is `NULL` while pending and `id`, `publishedAtMs` are technical columns. Person-visible fields are exactly those of 10.1.
- **`reconcilePending`** (app or service start, every few cycles): compares the published rows without response against `NotificationManager.getActiveNotifications()`. A row whose notification id is not among the active ones, and whose `publishedAtMs` is older than a short grace period `[PENDING: implementation]` (the post is asynchronous), is finalized as `ignored` with `onResponse` (`UPDATE … WHERE response IS NULL` keeps it safe against a concurrent action). It **ignores notification ids FUGA did not post** (including the auto-group summary id 0 and the service notification): they are never matched, cancelled or counted. This is how a force-stop, which removes notifications without a callback, is recovered. The decision "which rows to finalize" is a pure function of (rows, active ids, now, grace) covered by example tests.

### Onboarding

```mermaid
stateDiagram-v2
    [*] --> Welcome
    Welcome --> ExplainUsage
    ExplainUsage --> RequestUsage : continue
    ExplainUsage --> ExplainNotif : skip
    RequestUsage --> ExplainNotif : granted or not
    ExplainNotif --> RequestNotif : continue
    ExplainNotif --> ExplainBattery : skip
    RequestNotif --> ExplainBattery
    ExplainBattery --> RequestBattery : continue
    ExplainBattery --> Intention : skip
    RequestBattery --> Intention
    Intention --> Apps : create or skip
    Apps --> End : choose or skip
    End --> [*]
```

### NFC

```mermaid
stateDiagram-v2
    state "Space registration" as R {
        [*] --> Validating
        Validating --> WaitingTag : valid name and NFC available
        Validating --> RegError : invalid name or maximum reached
        WaitingTag --> Writing : tag detected
        WaitingTag --> TimedOut : time-out, initial 30 s [PROVISIONAL: owner 14 Nov 2026] (pending write dropped)
        TimedOut --> WaitingTag : retry
        TimedOut --> [*]
        WaitingTag --> Cancelled : Person cancels (pending write dropped)
        Cancelled --> [*]
        Writing --> Writing : one automatic retry on write failure
        Writing --> Verifying : write ok
        Writing --> RegError : failure after retry or incompatible tag (try another tag)
        Verifying --> Saving : read-back in the same connection matches
        Verifying --> RegError : mismatch
        Saving --> Registered : Room commits
        Saving --> RegError : Room fails
        RegError --> WaitingTag : retry
        Registered --> [*]
    }
    state "Read" as L {
        [*] --> Listening
        Listening --> Processing : tag read
        Processing --> ArrivalOk : hash matches
        Processing --> NotRegistered : unknown hash
        Processing --> InvalidFormat : invalid structure read quickly
        Processing --> WeakRead : empty or incomplete message, slow read [PENDING: PoC-8 follow-up]
        Listening --> NfcOffState : NFC off (open system NFC settings)
        ArrivalOk --> Listening
        NotRegistered --> Listening
        InvalidFormat --> Listening
        WeakRead --> Listening : hold the phone still with the tag close, retry
        NfcOffState --> Listening : NFC turned on, refreshed on resume
    }
```

In `RegError` (a `Failed(reason)`), in `Cancelled` and in `TimedOut` no Space or reference is saved (9.6, 9.20). `RegError --> WaitingTag` is "try another tag". The reader is active only while an NFC screen is resumed (D15-N1); a launch by `NDEF_DISCOVERED` stores the intent and the reader is enabled once the Activity is resumed. Without NFC, or with NFC off, neither flow is entered, no Space changes and no Arrival is recorded (9.9).

### Demo_Mode

```mermaid
stateDiagram-v2
    [*] --> Normal
    Normal --> Demo : turn on (Demo Thresholds apply from the next evaluation)
    Demo --> Normal : turn off (restores the Person's Thresholds)
    Demo --> Demo : app or device restart (persistent)
    Normal --> Normal : failure turning on (keeps state, error message)
```

### Home screen states

`HomeStateReducer` is a pure function of `PermissionsState`, number of apps, number of active Intentions, `NfcAvailability`, `MonitorState`, `DetectionStatus` and `LimitState`. The detection area always shows one of the four `DetectionStatus` states as text (Active, Detection stopped, Restricted, Permission missing) while detection is expected, never by color alone (14.7). The state **`NoIntention`** (3.7, D16) shows a neutral text that explains that creating an Intention turns on the personal experience, with an action to create one. It coexists with the other notices and is never presented as a fault.

*Note, 28 Nov 2026 (owner-approved fixes F5 to F7, ids unchanged):* the "Continue setup" notice is a quiet row and never the filled action; the battery notice is one line plus a text action and shows its explanation only when detection is restricted or stopped by the system and the exemption is not granted; on Home the top bar is transparent over the Claro. The filled action of Home is chosen among detection recovery or start, no apps, no Intention and notifications. Details in `docs/validation/p0-visual-device.md`.

## Session reconstruction

Design level. The event list and the values below are PROVISIONAL (source: PoC-1 and PoC-2 on the Motorola Edge 60 Fusion, API 36, single device). D2 stays open: the values do not close it, and they still depend on PoC-3 (battery cost of polling) and PoC-4 (foreground service survival, Doze, App Standby). Scope: MVP.

A Session is continuous foreground use of the same Observed_App. A leave longer than the tolerance (30 s, PROVISIONAL) ends it at the leave timestamp, and screen off ends it at the screen-off timestamp.

`UsageEventsSource` emits `Foreground`/`Background` (`ACTIVITY_RESUMED`/`ACTIVITY_PAUSED`, `appId` null for non-observed apps), `ScreenInteractive`/`ScreenNonInteractive` and the candidates `KeyguardShown`/`KeyguardHidden` **[Requires PoC-1]**. These events exist from API 29 (D7), so the deprecated `MOVE_TO_*` events are not used.

### Algorithm

1. **Incremental window:** query from the persisted cursor (inclusive) to now. The platform returns the event at the cursor timestamp again after every resume (PoC-1: exactly one boundary duplicate in 10/10 restarts); `dedupAtCursor` removes it (see "Cursor, overlap and deduplication"). Reprocessing is also safe because transitions are idempotent.
2. **Order:** by `atMs`, stable tie-break by arrival position.
3. **Fold:** `SessionTracker.apply` walks the signals per Observed_App with this table (the tolerance comes from `SessionPolicy`):

| State | Signal | Result |
|---|---|---|
| No Session | `Foreground(app)` | Open: `startedAtMs = lastActiveMs = atMs` |
| Open | `Foreground(app)` | No change |
| Open | `Background(app)`, `Stopped(app)` or `Foreground(other or null)` | `lastActiveMs = atMs` (the leave timestamp); in tolerance. `Stopped(app)` and `Foreground(other)` without a prior `Background(app)` are the forced-close case (force-stop produced `ACTIVITY_STOPPED` and no `ACTIVITY_PAUSED` in 5/5 PoC-1 runs) |
| In tolerance | `Background(app)`, `Stopped(app)` or `Foreground(other or null)` | No change; `lastActiveMs` keeps the first leave timestamp |
| In tolerance | `Foreground(app)` with gap `atMs − lastActiveMs ≤ toleranceMs` (30 000 ms, PROVISIONAL) | Same Session continues (CL3, 4.13) |
| In tolerance | any signal with gap `atMs − lastActiveMs > toleranceMs` | Close at `lastActiveMs`; a `Foreground(app)` opens a new one |
| Open | `ScreenNonInteractive` | Close the Session at `atMs`; no tolerance (4.14) |
| In tolerance | `ScreenNonInteractive` | Close the Session at `lastActiveMs`; no tolerance (4.14) |
| Closed or in tolerance | `ScreenInteractive` | No own effect and opens no Session; it is only the signal that the next `Foreground(app)` opens a new Session. A Session closed by screen off is never reopened |

   A switch between two Observed_Apps puts the previous one in tolerance and opens the new one; each is evaluated separately (CL1).
4. **Idempotence:** applying a transition twice leaves the same state; signals older than `state.lastEventMs` are ignored. So a whole batch, a batch split in any way, or a reprocessed overlap give the same result (Property 14).
5. **Duration:** foreground: `now − startedAtMs`; in tolerance: frozen at `lastActiveMs − startedAtMs`. When the Person returns within the tolerance, the Session continues and its duration is elapsed time since `startedAtMs`, so the interruption (at most 30 s) is included. This is a design choice that follows from "the same Session". Duration is computed from event timestamps only (event to event), never from poll time, so the polling interval does not change it.
6. **Output:** `TrackerStep(state, closed)` and `openSessions(state, nowMs)` (no mutation). Tolerance expiry with no new signal materializes at the next `apply` or in `settle(state, nowMs)`.

### Edge rule for the tolerance (PROVISIONAL)

- **Gap** = timestamp of the return `ACTIVITY_RESUMED` of the Observed_App minus the timestamp of the leave. The leave is the first of `ACTIVITY_PAUSED` of the Observed_App, `ACTIVITY_STOPPED` of the Observed_App, or `ACTIVITY_RESUMED` of another package that marked it.
- **Gap ≤ 30 000 ms:** the Session continues. **Gap > 30 000 ms:** the Session ends at the leave timestamp, and the return opens a new Session.
- **Evidence and limit.** The PoC observed a gap of 28.3 s that continued and a gap of 30.2 s that split. Exactly 30 000 ms was **not measured on the device**. The rule at that value is a deterministic definition covered by JVM unit tests and Property 14 with injected timestamps.
- **Forced close.** `ACTIVITY_STOPPED` of the Observed_App, or `ACTIVITY_RESUMED` of another package, marks the leave even if no `ACTIVITY_PAUSED` arrived. Without `ACTIVITY_STOPPED` a force-stopped Session stayed open about 40 s until screen off.
- **Screen events.** `SCREEN_NON_INTERACTIVE` ends the Session at its own timestamp. `SCREEN_INTERACTIVE` opens nothing; it only signals that the next `ACTIVITY_RESUMED` of the Observed_App opens a new Session. The notification shade and quick settings produce no leave event, so they neither end nor pause a Session.
- **Duration** comes from event timestamps only (event to event), never from poll time.

### Screen off and tolerance (D2 open; values PROVISIONAL)

**Screen-off option chosen: "screen off ends the Session".** A `ScreenNonInteractive` signal closes the Session immediately, from any state, and no tolerance applies to it. The earlier alternatives (screen off enters tolerance, screen off freezes the Session, screen state ignored) are no longer under consideration, so the tracker needs no screen-off parameter.

| Parameter | PROVISIONAL value | Where it lives |
|---|---|---|
| Interruption tolerance | 30 s (edge rule above) | `SessionPolicy.toleranceMs` (injected) |
| Screen off | Ends the Session; no tolerance | Fixed rule of the tracker table |
| Normal mode: Threshold and polling | Threshold 15 min (range 5 to 120 min), polling 10 s | `ThresholdPolicy` and the loop schedule (injected) |
| Demo_Mode: Threshold and polling | Threshold 15 s, polling 1 s; the Threshold is separate from the normal values and outside the 5 to 120 min range on purpose; valid only in Demo_Mode | Demo settings (DataStore) and the loop schedule (injected) |

All of these are injected parameters and are never hard-coded in `:domain`. They are provisional values from PoC-1 and PoC-2, not measured facts about other devices. **D2 stays open.** The values still depend on PoC-3 (battery cost of polling) and PoC-4 (foreground service survival, Doze, App Standby). If any PoC invalidates the tolerance or the screen-off rule, the values are revised with the owner's approval.

**Scheduling.** Ticks are scheduled with the monotonic clock (`SystemClock.elapsedRealtime` through `Clock.elapsedRealtimeMs()`), not the wall clock. Event timestamps from `UsageEvents` are wall-clock values and are used only for Session boundaries and duration.

**Polling latency (PoC-2, PROVISIONAL, single device).**

| Setting | Result |
|---|---|
| Demo polling 1 s, 15 s Threshold | Maximum detection latency 977 ms (n=10) |
| Polling 2 s | Maximum 1 793 ms |
| Polling 5 s | Maximum 4 679 ms |
| Normal polling 10 s, 15 s Threshold | Maximum 9 747 ms |
| Normal polling 10 s, 60 s surrogate Threshold | Maximum 5 292 ms (n=5) |
| One real 15-minute run, polling 5 s | Detected 4 091 ms late (n=1) |
| Polling 30 s and 60 s | Incompatible with the 15 s Demo Threshold |

**Risk: polling interval against the 15 s Demo Threshold.** Detecting a 15 s Threshold needs a polling interval well below 15 s (4.16). PoC-2 supports 1 s for Demo_Mode on this device; the battery cost is not yet known (PoC-3). **Fallback:** raise the Demo Threshold; the engine already receives the Threshold in seconds, so no structure changes. With the screen off there is no polling (DD6); the screen-off signal is read from the batch processed at screen-on and closes the Session at its own timestamp.

If PoC-1 shows `queryEvents` cannot reconstruct Sessions reliably (blocking product risk), the fallback is coarser detection by accumulated foreground time per window; the transition table changes, not the tracker interface or the engine.

### Cursor, overlap and deduplication

`queryEvents(from, to)` is inclusive of `from`, so the event at the cursor timestamp comes back after every resume (PoC-1: exactly one boundary duplicate per resume in 10/10 restarts). `dedupAtCursor` removes only the duplicates this overlap introduces.

- **Key:** `(timeStamp, eventType, packageName, className)`.
- **Key set:** kept only for events whose timestamp equals the persisted cursor timestamp (the overlap boundary). The set is cleared when the cursor advances.
- **No other dropping:** an event is never dropped merely for sharing a timestamp with another event. Two legitimate events with the same timestamp but a different type, package or class are both kept. Events with a timestamp later than the cursor are never filtered.
- **Cursor persistence:** the cursor is persisted on every tick, even if the state did not change (it survived `am force-stop` in PoC-1).
- **Evidence:** PoC-1 used the shorter key `(timestamp, type, package)` and found no collisions, but collisions were not specifically tested. `className` adds safety and is validated by unit tests.
- **Residual risk:** two truly identical events (same key) at the same millisecond are merged. This is judged harmless for Session decisions and is covered by Property 26.
- **Batch order:** the loop applies the deduplicated batch to the tracker in full before any Threshold check in the same tick (0 false detections in 15 race repetitions; Property 27).

### Limitations of the PoC evidence

The provisional values come from PoC-1 and PoC-2 and carry these limits:

- No real incoming call was measured. `adb` cannot simulate one, and the dialer UI was only a partial proxy.
- No screen lock was tested. The owner removed it, so `KEYGUARD_*` events are unmeasured.
- Battery was not measured without the charger. All runs were on AC at about 80 %.
- The real 15-minute run has n=1.
- Screen off longer than 90 s was not measured.
- A wall-clock jump during a Session was not measured.
- One probe-own notification event was missing in repetition 5 of both reader-restart series. The cause is unexplained.
- Single device and single OS build (Motorola Edge 60 Fusion, API 36).
- **PoC-4:** every run had the USB cable connected, so the CPU never suspended; real unplugged consumption and multi-hour Doze are not measured (PoC-3 pending).
- **PoC-5 (device reboot) was not executed;** reboot resume is not promised.
- **A force-stop is never recovered automatically;** detection resumes only when the Person opens FUGA.
- **The "Restricted" background setting** (`RUN_ANY_IN_BACKGROUND` not allow) stopped the running service about 1 minute after it was applied and refused restarts from the background; under it `startForeground()` was refused without an exception in the app (silent failure). The detection state is therefore based on heartbeat age, not on `startForeground()`.
- **`START_STICKY`** gave restarts after `kill -9` of 1.4, 4.5 and 16.5 s and about 65 s after a crash on this device (n=3, growing backoff); it guarantees no recovery time.
- **`specialUse` time limit:** none observed in 35 min; the official documentation lists limits only for `dataSync`, `mediaProcessing` and `shortService` (inferred), so a defensive `onTimeout` stays. `isBackgroundRestricted()` is a documented API, not yet tested on the device.
- **PoC-7:** lock screen, audible check, the shade under Do Not Disturb, cold start and reboot were not measured; real finger taps on the notification actions still need a manual check; choosing "Default" in the system channel settings re-enables the default sound. Publication and options-screen times were measured well below 2 s with a warm process only.
- The event retention of about 9.6 days is device-specific, and no longer History is promised.
- The Room History write and the provider call (500 ms targets) were not measured because they are not built. Heads-up timing belongs to PoC-7.

### Outside the tracker

- **Time:** `MonitorLoop` passes `nowMs` from `Clock` and, for a Session alive while the process lives, keeps a (wall, `elapsedRealtime`) pair to compute duration with the monotonic clock (CL8); after process death it falls back to wall time (**Hypothesis**: negligible). If `checkpoint > now`, the checkpoint is adjusted and a negative duration is clipped to zero.
- **Persistence:** `SessionState` and `MonitorCheckpoint` are written only when they change.
- **Resume (4.7):** load both, rebuild the tracker and reprocess from the persisted cursor with `dedupAtCursor`; the persisted `invited` flag prevents a duplicate Invitation.

## Onboarding and permissions

Scope: MVP. All text comes from string resources of each shipped language and is neutral: no guilt, urgency or negative consequences.

| # | Screen | Content | Skippable |
|---|---|---|---|
| 1 | Welcome | FUGA notifies discreetly, offers a way back to something you chose, blocks nothing, keeps everything on the phone | No |
| 2, 3 | Usage access: explanation, request | Why (detect time in the apps you choose), what is stored (no raw events), what if not granted; button opens the system screen, state shown on return | Yes |
| 4, 5 | Notifications: explanation, request | Why (deliver the Invitation); system dialog (API 33+) or pointer to settings | Yes |
| 6, 7 | Battery exemption: explanation, request | Explained first: it may help reliability on some devices, but it is voluntary, was not needed in the measured scenarios and never blocks use; then direct dialog (H3) or battery list (D12). If the Person declines, FUGA keeps working with all functions available (2.11) | Yes |
| 8 | "What would you like to get back?" | Create an Intention or skip with a visible action (2.5, 2.6) | Yes |
| 9 | Choose apps | `observedapps` list with default Threshold 15 minutes (initial target, D2) | Yes; home shows it is missing |

Each permission is explained **before** it is asked and asked one at a time, in the order of 2.1 (2.1, 2.2).

- **Step result:** `Granted`, `NotGranted` or `Skipped`, saved in `onboarding_step`; any result means "resolved".
- **Interruption (2.8):** results and Intentions are kept; the home screen shows a non-blocking "Continue setup" card leading to the first unresolved step, and settings has the same entry.
- **Denied permission:** not asked again in onboarding; the function that needs it shows which permission is missing (2.7).
- **State visible within 1 s (2.3):** `PermissionChecker` is re-read on `ON_RESUME`; the UI shows "granted" or "not granted" as text.
- **Dialog that cannot be shown (2.9):** the permission stays "not granted", a notice appears and retry is offered in settings; the system wait time is **[PENDING: PoC-6]** (verify in the onboarding task; fallback: state read when the app opens).
- **System settings access** uses settings `Intent`s with a generic fallback if a manufacturer `Activity` does not exist.

**Settings and home screen (2.4, 3.x).** Settings shows each permission as text, what it enables and an unlimited retry action. Home shows, through `HomeStateReducer`:

| Condition | Home text (meaning) | Action |
|---|---|---|
| Detection active (`ACTIVE`) | Detection is active | None |
| No usage access (`PERMISSION_MISSING`) | Detection is inactive | Open usage access settings |
| No notifications | Invitations cannot be delivered | Open notification settings |
| No battery exemption (optional hint, never blocks) | Android may limit background activity; this is optional | Exemption request or battery list |
| Background setting "Restricted" (`RESTRICTED`) | Android's "Restricted" background setting for FUGA keeps detection from running | Open the app settings in the system |
| Service stopped (`DETECTION_STOPPED`) | Detection stopped, with the neutral exit reason when known | Restart |
| Pause in effect | Paused until {time} | Cancel Pause |
| Rejection spacing active | Invitations are spaced | None |
| **NoIntention** (no active Intention, 3.7, D16) | Creating an Intention turns on the personal experience; until then no Invitations appear | Create an Intention |
| No NFC or off (Spaces screen) | How to turn NFC on, or the device is not supported | Open NFC settings |

## Notifications

Scope: MVP (the "open associated app" action is STRETCH).

### Channels

| Channel | Use | Importance | Notes |
|---|---|---|---|
| `invitations_v2` | Invitation | **HIGH importance, `setSound(null)`, `enableVibration(false)`, `enableLights(false)`; no reliance on heads-up** (D17 option B, approved 29 Nov 2026 and implemented; D17 stays OPEN until seen on the phone) | Neutral name. No badge. The notification has `setOnlyAlertOnce(true)`, category recommendation (never reminder, which can pass Do Not Disturb), `setPriority(HIGH)` for builder coherence, no `fullScreenIntent`, no ongoing flag, no `setBypassDnd`. Heads-up is suppressed by Do Not Disturb and with the screen off, and the Invitation stays in the shade, so FUGA never counts on it. Lock-screen visibility private with a generic public version ("An invitation from FUGA") so the Intention is not readable on a locked screen (the lock screen was **not measured** in PoC-7) |
| `service` | Monitor_Service | **Minimum importance** (D17 open; accepted by the platform for `specialUse` in PoC-7) | Fixed neutral text ("FUGA is active"); "Demo mode" added in Demo_Mode (11.2) |

Channels are created once. **The Person can change them in Android settings**; FUGA does not recreate them, change their importance, rely on heads-up or retry to obtain it (7.2, 7.13). **Channel migration (29 Nov 2026, `AndroidInvitationPublisher.ensureChannel`, called at startup and before each publish; idempotent because it only creates `invitations_v2` when it does not exist).** Android does not raise the importance of an existing channel, so the new id carries HIGH. Rule: old channel missing or untouched (DEFAULT, no sound, no vibration) gives HIGH; old channel blocked (NONE) gives a new channel created blocked, so nothing the Person turned off turns back on; old channel changed by hand gives a new channel with the same importance, sound and vibration. The old channel `invitations` is NOT deleted (its settings were carried over, and deleting it would also discard what the Person set there); FUGA only refreshes its name and description to "Invitations (old)", which Android allows without changing the Person's settings. It stays unused in the system settings. Deleting it is left as an open question for the owner. Known limit: choosing a sound in the system channel settings enables it; FUGA accepts this and does not override the Person's choice. No high priority, `fullScreenIntent` or overlay (D3, 7.14).

**Not measured in PoC-7:** lock screen, an audible check, the shade under Do Not Disturb, cold start of the process and reboot. Real finger taps on the notification actions still need a manual check on the device.

### Invitation

| Element | Design |
|---|---|
| Body | Template text, ≤ 160 code points (7.3), in the language selected **at publish time** (17.5). **FUGA truncates the body itself** (`TemplateRenderer`, "Renderer rules"): the platform never cuts the text. The notification uses `BigTextStyle` so the whole body is readable when expanded. The collapsed view shows only about 40 characters, so the Intention should appear early in the body; the Template wording is reviewed against this (see "Alignment notes") |
| Notification ids | The Invitation id (Room, never reused, greater than 0) maps to the notification id; the service notification has its own fixed id. FUGA only reads and acts on ids it posted; the system's auto-group summary (id 0 appeared with 3 or more active notifications) is ignored |
| `contentIntent` | Opens `OptionsScreen` with `invitationId`; back stack leads to home |
| Actions | Always "View options", "Later", "Not now" (7.1); there is no variant without an Intention |
| "View options" | Activity `PendingIntent`; removes the notification (7.5) |
| "Later", "Not now" | Broadcast `PendingIntent` to a non-exported `ActionReceiver`; handled with `goAsync` and a coroutine; records the response, removes the notification, **does not open the app** (14.6) |
| `PendingIntent` | Explicit, immutable, unique request codes per Invitation and action |
| `deleteIntent` | Records `ignored` if no earlier response (7.11). A swipe and an expiry both fire it (PoC-7), and both count as "ignored" |
| Expiry | `setTimeoutAfter(expiry)` plus the `deleteIntent`. In PoC-7 the `deleteIntent` fired within 0.1 s for timeouts from 15 s to 30 min, also with the process killed and under Do Not Disturb (PROVISIONAL, one device). The expiry value is an injected parameter `[PENDING: implementation]`. `reconcilePending` covers the cases where no callback arrives |
| Force-stop | Removes the notifications without any callback (PoC-7), so pending Invitations are reconciled when the service starts (see `reconcilePending`) |
| Persistence | `setAutoCancel`, no `setOngoing`; stays in the shade until the Person acts or dismisses it (7.13); `setOnlyAlertOnce`; no extra alert mechanism |

Actions are exposed to TalkBack by the system; each action's text is its announced label (14.5).

**Blocked notifications.** `isDeliverable()` runs **before** `notify()`, because the system drops a blocked notification silently (PoC-7). It checks `areNotificationsEnabled()` (covers a denied `POST_NOTIFICATIONS` and app notifications off; on API 36 the app toggle also revokes `POST_NOTIFICATIONS`) and that the channel importance is not none. If not deliverable, the record is `not_delivered`, not a Rejection (7.12), with no substitute alert. Do Not Disturb and missing heads-up are not "blocked" (CL6); without interaction the record becomes `ignored`.

**Options screen.** Content labels, the title marked as a heading, buttons with roles in reading order, "Not now" with the same visual weight as the others (14.6), messages in a polite live region.

## Localization and appearance (R17)

Scope: MVP. Portuguese and French are FUTURE (17.11); adding a language needs no structural change (17.1).

**Text resources (17.1).** There are exactly two sets of Text_Resources, and no visible text is hard-coded anywhere (UI, notifications, Templates):

| Set | Location | Files | Read by |
|---|---|---|---|
| Android string resources | `:app` | `res/values/strings.xml` (English, default), `res/values-es/strings.xml` (Spanish) | UI, notifications, accessibility labels, errors, through the Android resource system |
| Template files | `:domain` (module classpath) | `templates_en`, `templates_es` | `TemplateCatalog` through the domain-owned `TemplateSource` interface (see "Template catalog"); no Android API |

English is shown when the Language_Setting is unset and the system language is not shipped (17.2). A lint-style check finds 0 user-visible literals outside the two sets (17.1). No string falls back to another language (17.5). Text written by the Person is never translated (17.4).

**Neutrality check (17.6).** Forbidden-term sets exist per language; an automated JVM check finds 0 occurrences in both sets of resources of each language.

**English/Spanish parity check (17.14).** For each of the two sets, the check asserts: (1) the English and Spanish files have exactly the same keys (including plural categories in the Template files); (2) for each key, the same placeholders appear in both languages (`<app>`, `<n>`, `<intention>` in the Template files; the placeholders used by `strings.xml`, such as `%1$s` or `%1$d`, match in count and type); (3) no value is empty or blank. It also reports keys present in only one language. The Android set is checked for each translatable string; strings marked `translatable="false"` are excluded and listed.

**How the check lives.** It is a plain JVM test over the files, not an Android test: `:app` has a JVM test that parses `src/main/res/values/strings.xml` and `values-es/strings.xml` as XML files from the project directory, and `:domain` has a JVM test that reads `templates_en` and `templates_es` from the classpath (the same resources the app loads). Both run under `./gradlew check`. It is example-based over a closed list of keys, not property-based. It has a deliberate failure case in its own tests (a pair of fixture files with a missing key, a missing placeholder and an empty value must be reported), so the check is itself verified.

**Language_Setting.** `language_setting` in DataStore: SYSTEM ("Use system language", the default), EN or ES (D9, closed). Each option is labeled in its own language (17.3). SYSTEM with a system language other than English or Spanish falls back to English.
- **Applying the locale (technical verification in the localization task).** How the locale is applied is verified there; the options of the setting are not conditional.  The AndroidX per-app language APIs (`AppCompatDelegate.setApplicationLocales`, backed by the platform `LocaleManager` on Android 13+) are the first choice: they recreate the visible activity within the 2 s of 17.4. They may need an `AppCompatActivity` base on API 29 to 32. **Fallback:** wrap the activity and application `Context` with the selected locale (`createConfigurationContext`) in `attachBaseContext` and recreate the activity. The service is never restarted.
- **Accepted lint notice, `UnusedAttribute` for `android:localeConfig`.** The attribute (pointing to `res/xml/locales_config.xml`) only applies on API 33+. On API 29 to 32 the in-app language selector uses the AppCompat per-app locale backport (`AppCompatDelegate.setApplicationLocales` with `AppLocalesMetadataHolderService`), so the notice does not affect language switching. Documented and accepted; see "Repository, hooks and build checks".
- **Persistence failure (17.4):** previous language kept, error message, data unchanged.
- **Start-up (17.13):** one small blocking read of the preferences before the first screen, so no screen shows in another language or mode. Missing or invalid values give English and Theme_Mode system, without error.
- **Notification texts** are built with a `Context` localized to the Language_Setting **at publish time** (`LocaleProvider.localizedContext`), independent of the activity configuration; the engine receives the same `Language`.
- **Language change with a pending Invitation (17.12, CL12).** The published notification keeps its text (not republished); the options screen reads strings live and shows the new language; the Invitation record is untouched because it stores no text; `OptionsScreen` state is keyed by `invitationId` so activity recreation loses nothing.

**Theme_Mode, Landscape and Brand_Palette (D26 to D28; D26 supersedes D25).** `theme_mode`: SYSTEM (default), LIGHT or DARK (D9). `landscape`: BOSQUE (default), MAR, PARAMO or ATARDECER (D28). The two are independent: any Landscape works in any Theme_Mode. A change of either applies within 2 s without restarting the service; SYSTEM follows the device, including changes while the app is open (17.7, 17.15). No dynamic color (Material You) and no free color picker (17.9). The visual direction is `.kiro/steering/visual-design.md`.

### Color tokens

`PaletteTokens` holds the named ARGB values of the 15 roles for each Landscape and mode (120 values, in `:app`, never in `:domain`). `FugaColors` is the role object that `FugaTheme` provides through a `CompositionLocal`, and `FugaTheme` also maps what it can to the Material 3 color scheme so standard components inherit it. The enum `Landscape` lives in `:app`; `:domain` does not know it. Role names are the Spanish names used by the steering and the code.

Meaning of the roles (fixed): `primario` is the action and the active state; `intencion` is only for content that belongs to the Person's Intention; `error` only for destructive confirmations and real errors; `contorno` is for decorative dividers and the History line; `contornoCampo` is the 1 dp border of text fields.

Values are a calculation (WCAG 2.x, script of 28 Nov 2026), to be enforced by `ContrastTest` in the first P0 code commit. `ContrastTest` is authoritative: if a ratio here disagrees with the test, the test wins and this table is corrected. Bosque is the owner-approved base of the steering. The values of Mar, Páramo and Atardecer for `fondo`, `superficie`, `primario` and `primarioSuave` come from the steering; every other role was chosen explicitly (below) and checked.

**Bosque**

| Role | Dark | Light |
|---|---|---|
| `fondo` | `#0E1B20` | `#F2F6F3` |
| `superficie` | `#15262C` | `#E7EEE9` |
| `superficieElevada` | `#1D323A` | `#FFFFFF` |
| `contorno` | `#2F4851` | `#BCCBC4` |
| `contornoCampo` | `#548393` | `#6C8C7D` |
| `texto` | `#E6EEEA` | `#11242A` |
| `textoSuave` | `#A3B5B1` | `#4B615C` |
| `primario` | `#8ED1AA` | `#2B6A53` |
| `sobrePrimario` | `#0B1A14` | `#FFFFFF` |
| `primarioSuave` | `#1F4A3B` | `#CFE8DA` |
| `sobrePrimarioSuave` | `#CDEFDC` | `#12372A` |
| `intencion` | `#BBA9F0` | `#5A48A6` |
| `intencionContenedor` | `#2E2750` | `#E4DFF7` |
| `sobreIntencionContenedor` | `#E4DEFA` | `#2B2160` |
| `error` | `#F2A38F` | `#A63D2B` |

**Mar**

| Role | Dark | Light |
|---|---|---|
| `fondo` | `#0C1B25` | `#F1F6F8` |
| `superficie` | `#142A36` | `#E5EEF2` |
| `superficieElevada` | `#1B3746` | `#FFFFFF` |
| `contorno` | `#2D4A5A` | `#B8CCD5` |
| `contornoCampo` | `#5A869A` | `#5F8799` |
| `texto` | `#E4EEF2` | `#0F2630` |
| `textoSuave` | `#A2B8C2` | `#475F6A` |
| `primario` | `#84C9E0` | `#2A6477` |
| `sobrePrimario` | `#08171E` | `#FFFFFF` |
| `primarioSuave` | `#1B4658` | `#CBE6EF` |
| `sobrePrimarioSuave` | `#CDEBF5` | `#0F3442` |
| `intencion` | `#BBA9F0` | `#5A48A6` |
| `intencionContenedor` | `#2E2750` | `#E4DFF7` |
| `sobreIntencionContenedor` | `#E4DEFA` | `#2B2160` |
| `error` | `#F2A38F` | `#A63D2B` |

**Páramo**

| Role | Dark | Light |
|---|---|---|
| `fondo` | `#141A17` | `#F4F5EE` |
| `superficie` | `#1D2621` | `#E9ECDF` |
| `superficieElevada` | `#27322B` | `#FFFFFF` |
| `contorno` | `#3B4A40` | `#C5CBB4` |
| `contornoCampo` | `#6B8460` | `#7A8660` |
| `texto` | `#E9EDE4` | `#1C2418` |
| `textoSuave` | `#AAB5A2` | `#57604A` |
| `primario` | `#C2D28F` | `#55631F` |
| `sobrePrimario` | `#141A0A` | `#FFFFFF` |
| `primarioSuave` | `#3A4524` | `#DDE6BE` |
| `sobrePrimarioSuave` | `#E2EBC4` | `#2B3310` |
| `intencion` | `#BBA9F0` | `#5A48A6` |
| `intencionContenedor` | `#2E2750` | `#E4DFF7` |
| `sobreIntencionContenedor` | `#E4DEFA` | `#2B2160` |
| `error` | `#F2A38F` | `#A63D2B` |

**Atardecer**

| Role | Dark | Light |
|---|---|---|
| `fondo` | `#1B1618` | `#F7F2EF` |
| `superficie` | `#261E22` | `#EFE6E1` |
| `superficieElevada` | `#31272C` | `#FFFFFF` |
| `contorno` | `#4A3A41` | `#D4C3BB` |
| `contornoCampo` | `#8C6F78` | `#94766A` |
| `texto` | `#F0E8E6` | `#2A1C18` |
| `textoSuave` | `#BAA8A8` | `#6A524B` |
| `primario` | `#F0B98A` | `#8A4B1F` |
| `sobrePrimario` | `#24140A` | `#FFFFFF` |
| `primarioSuave` | `#4A3322` | `#F3DCC9` |
| `sobrePrimarioSuave` | `#F8DFC8` | `#4A2509` |
| `intencion` | `#BBA9F0` | `#5A48A6` |
| `intencionContenedor` | `#2E2750` | `#E4DFF7` |
| `sobreIntencionContenedor` | `#E4DEFA` | `#2B2160` |
| `error` | `#F2A38F` | `#A63D2B` |

**Rationale for the roles the steering left unspecified (Mar, Páramo, Atardecer).** Bosque values equal the steering.

| Role | Rule applied | Same as Bosque? |
|---|---|---|
| `superficieElevada` | Dark: `superficie` one step lighter, same hue (dialogs, sheets and the snackbar read above the page). Light: `#FFFFFF`, as in Bosque | Light only, deliberate |
| `contorno` | Decorative divider: the landscape hue between `fondo` and `texto`, ratio about 1.4 to 1.9, no threshold | No |
| `contornoCampo` | Landscape hue with only the lightness adjusted so it is at least 3:1 on `fondo`, `superficie` and `superficieElevada` | No |
| `texto` | Near-white (dark) or near-black (light) tinted slightly with the landscape hue; at least 10.59:1 | No |
| `textoSuave` | `texto` lowered toward the surface, same hue; at least 5.52:1 on every surface | No |
| `sobrePrimario` | Dark: very dark tint of the primary hue on a light accent. Light: `#FFFFFF` on a dark accent | Light only, deliberate |
| `sobrePrimarioSuave` | Light tint of the primary hue on dark `primarioSuave`; dark tint of it on light `primarioSuave` | No |
| `intencion`, `intencionContenedor`, `sobreIntencionContenedor` | Violet, deliberately constant in every landscape (the steering says the violet of Intention does not change); contrast was checked on every `fondo` and `superficie` | Yes, deliberate |
| `error` | Red, deliberately constant (red only for errors); checked on every `fondo`, `superficie` and `superficieElevada` | Yes, deliberate |

Notes: the light `fondo` of Páramo (`#F4F5EE`) and Atardecer (`#F7F2EF`) is warmer than the cool off-white of Bosque and Mar; both values come from the steering and are kept. Value changed against the first steering proposal: the dark `contornoCampo` of Bosque (`#4D7685` to `#548393`) and Mar (to `#5A869A`), because a field inside a dialog (on `superficieElevada`) gave 2.70:1 and 2.75:1.

### Contrast matrix

Calculation of 28 Nov 2026 (not a measurement on a screen). Every row is a pair name of `ContrastTest`; the test computes the same ratio for each of the 8 combinations (D = dark, L = light). Thresholds: 4.5:1 text, 3:1 graphics and borders (R14.3). `primaryIcon_on_primarioSuave` uses 4.5:1 because the icon accompanies a label in the navigation bar. `navLabel_on_navBar` uses `texto` on `superficie` (the bar). `focusBorder_on_superficie` is the 2 dp focus border. **All 26 pairs pass in all 8 combinations; the smallest ratio of each pair is in the Min column.**

| Pair (test name) | Fg / bg | Needs | Bosque D | Bosque L | Mar D | Mar L | Páramo D | Páramo L | Atardecer D | Atardecer L | Min | Result |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `text_on_fondo` | texto / fondo | 4.5:1 | 14.86 | 14.70 | 14.85 | 14.38 | 14.87 | 14.56 | 14.81 | 14.79 | 14.38 | Pass |
| `text_on_superficie` | texto / superficie | 4.5:1 | 13.22 | 13.59 | 12.59 | 13.31 | 13.10 | 13.33 | 13.47 | 13.36 | 12.59 | Pass |
| `text_on_superficieElevada` | texto / superficieElevada | 4.5:1 | 11.33 | 16.04 | 10.59 | 15.67 | 11.22 | 15.97 | 11.93 | 16.44 | 10.59 | Pass |
| `textSoft_on_fondo` | textoSuave / fondo | 4.5:1 | 8.19 | 6.09 | 8.48 | 6.19 | 8.27 | 6.02 | 7.88 | 6.47 | 6.02 | Pass |
| `textSoft_on_superficie` | textoSuave / superficie | 4.5:1 | 7.28 | 5.63 | 7.19 | 5.73 | 7.28 | 5.52 | 7.17 | 5.85 | 5.52 | Pass |
| `textSoft_on_superficieElevada` | textoSuave / superficieElevada | 4.5:1 | 6.24 | 6.64 | 6.05 | 6.75 | 6.24 | 6.61 | 6.35 | 7.19 | 6.05 | Pass |
| `onPrimary_on_primario` | sobrePrimario / primario | 4.5:1 | 10.11 | 6.38 | 9.91 | 6.59 | 10.92 | 6.58 | 10.18 | 6.76 | 6.38 | Pass |
| `onPrimarySoft_on_primarioSuave` | sobrePrimarioSuave / primarioSuave | 4.5:1 | 8.08 | 10.09 | 8.14 | 10.13 | 8.22 | 10.19 | 9.16 | 10.19 | 8.08 | Pass |
| `primaryText_on_fondo` | primario / fondo | 4.5:1 | 9.91 | 5.85 | 9.52 | 6.05 | 10.85 | 6.00 | 10.23 | 6.08 | 5.85 | Pass |
| `primaryText_on_superficie` | primario / superficie | 4.5:1 | 8.81 | 5.41 | 8.07 | 5.60 | 9.55 | 5.49 | 9.30 | 5.50 | 5.41 | Pass |
| `primaryText_on_superficieElevada` | primario / superficieElevada | 4.5:1 | 7.55 | 6.38 | 6.79 | 6.59 | 8.18 | 6.58 | 8.24 | 6.76 | 6.38 | Pass |
| `primaryGraphic_on_fondo` | primario / fondo | 3.0:1 | 9.91 | 5.85 | 9.52 | 6.05 | 10.85 | 6.00 | 10.23 | 6.08 | 5.85 | Pass |
| `primaryGraphic_on_superficie` | primario / superficie | 3.0:1 | 8.81 | 5.41 | 8.07 | 5.60 | 9.55 | 5.49 | 9.30 | 5.50 | 5.41 | Pass |
| `primaryIcon_on_primarioSuave` | primario / primarioSuave | 4.5:1 | 5.64 | 4.93 | 5.53 | 5.05 | 6.28 | 5.06 | 6.72 | 5.11 | 4.93 | Pass |
| `intention_on_fondo` | intencion / fondo | 4.5:1 | 8.40 | 6.61 | 8.38 | 6.62 | 8.44 | 6.57 | 8.55 | 6.49 | 6.49 | Pass |
| `intention_on_superficie` | intencion / superficie | 4.5:1 | 7.47 | 6.11 | 7.10 | 6.13 | 7.43 | 6.02 | 7.78 | 5.86 | 5.86 | Pass |
| `intention_on_intencionContenedor` | intencion / intencionContenedor | 4.5:1 | 6.60 | 5.56 | 6.60 | 5.56 | 6.60 | 5.56 | 6.60 | 5.56 | 5.56 | Pass |
| `onIntentionContainer_on_intencionContenedor` | sobreIntencionContenedor / intencionContenedor | 4.5:1 | 10.59 | 10.88 | 10.59 | 10.88 | 10.59 | 10.88 | 10.59 | 10.88 | 10.59 | Pass |
| `error_on_fondo` | error / fondo | 4.5:1 | 8.70 | 5.79 | 8.68 | 5.80 | 8.75 | 5.76 | 8.86 | 5.69 | 5.69 | Pass |
| `error_on_superficie` | error / superficie | 4.5:1 | 7.74 | 5.36 | 7.36 | 5.37 | 7.70 | 5.27 | 8.06 | 5.14 | 5.14 | Pass |
| `error_on_superficieElevada` | error / superficieElevada | 4.5:1 | 6.63 | 6.32 | 6.19 | 6.32 | 6.60 | 6.32 | 7.14 | 6.32 | 6.19 | Pass |
| `fieldBorder_on_fondo` | contornoCampo / fondo | 3.0:1 | 4.22 | 3.39 | 4.43 | 3.56 | 4.28 | 3.54 | 3.97 | 3.74 | 3.39 | Pass |
| `fieldBorder_on_superficie` | contornoCampo / superficie | 3.0:1 | 3.75 | 3.13 | 3.76 | 3.30 | 3.77 | 3.24 | 3.61 | 3.38 | 3.13 | Pass |
| `fieldBorder_on_superficieElevada` | contornoCampo / superficieElevada | 3.0:1 | 3.21 | 3.69 | 3.16 | 3.88 | 3.23 | 3.88 | 3.20 | 4.15 | 3.16 | Pass |
| `navLabel_on_navBar` | texto / superficie | 4.5:1 | 13.22 | 13.59 | 12.59 | 13.31 | 13.10 | 13.33 | 13.47 | 13.36 | 12.59 | Pass |
| `focusBorder_on_superficie` | primario / superficie | 3.0:1 | 8.81 | 5.41 | 8.07 | 5.60 | 9.55 | 5.49 | 9.30 | 5.50 | 5.41 | Pass |

| Decorative use (no threshold) | Bosque D | Bosque L | Mar D | Mar L | Páramo D | Páramo L | Atardecer D | Atardecer L |
|---|---|---|---|---|---|---|---|---|
| `divider_contorno_on_fondo` | 1.81 | 1.54 | 1.87 | 1.53 | 1.88 | 1.52 | 1.68 | 1.53 |
| `divider_contorno_on_superficie` | 1.61 | 1.43 | 1.58 | 1.41 | 1.66 | 1.39 | 1.53 | 1.39 |
| `navIndicator_primarioSuave_on_superficie` | 1.56 | 1.10 | 1.46 | 1.11 | 1.52 | 1.09 | 1.38 | 1.07 |
| `clearing_ridgeFar_14pct_on_fondo` | 1.34 | 1.22 | 1.33 | 1.22 | 1.37 | 1.21 | 1.35 | 1.22 |
| `clearing_ridgeMid_26pct_on_fondo` | 1.83 | 1.45 | 1.80 | 1.47 | 1.90 | 1.45 | 1.83 | 1.47 |
| `clearing_ridgeNear_superficie_on_ridgeMid` | 1.62 | 1.34 | 1.53 | 1.36 | 1.67 | 1.33 | 1.66 | 1.33 |

The decorative rows are listed for information only and have no threshold: dividers and the History line (`contorno`), the navigation indicator pill (`primarioSuave` on `superficie`, 1.07 to 1.56), and the ridges and light disc of the Claro. The contrast test also keeps negative cases for the decorative uses (the test confirms they are not used as the only carrier of meaning).

- **`ContrastTest` (JVM, example-based, authoritative).** It covers every pair name of the matrix in all 8 combinations, using the threshold of each row, and a completeness check that fails when a role has no value in any Landscape and mode, or a pair is missing. It replaces the former test of the navigation indicator (3:1) with the icon-and-label pairs (`primaryIcon_on_primarioSuave`, `navLabel_on_navBar`). In the first P0 commit only Bosque is encoded; each P1 task adds its Landscape to the same parameterized test. It is not property-based because the list is closed.
- **Landscape persistence.** `SettingsRepository` exposes `landscape: Flow<Landscape>` and `setLandscape(Landscape)`; the start-up reads it in the same small blocking read as `theme_mode` and `language_setting` (17.13), so there is no flash of another palette. An invalid or missing value gives BOSQUE. `FugaTheme(themeMode, landscape)` selects the token set `PaletteTokens[landscape][isDark]`; the choice never reaches `:domain`, the Monitor_Service, NFC or the History (17.15).

### Typography (D27)

Figtree is the voice of the app; static Fraunces is the voice of the Person (only Intention text and Space names the Person wrote). Both are in `res/font`, with the OFL 1.1 notices; no downloadable fonts, no new dependency, no network.

| Style | Family | Size / line height | Use |
|---|---|---|---|
| `intencionDisplay` | Fraunces 400 | 30 / 40 sp | The Intention as protagonist on Home, the Invitation options and the Arrival |
| `intencionMedia` | Fraunces 400 | 22 / 30 sp | Intentions in lists |
| `tituloPantalla` | Figtree 600 | 28 / 34 sp | Screen title |
| `tituloSeccion` | Figtree 600 | 18 / 24 sp | Section headings |
| `cuerpo` | Figtree 400 | 16 / 24 sp | General text |
| `cuerpoSuave` | Figtree 400 | 15 / 22 sp | Descriptions, in `textoSuave` |
| `etiqueta` | Figtree 600 | 15 / 20 sp | Buttons, chips, navigation |
| `nota` | Figtree 400 | 13 / 18 sp | Counters and metadata (absolute minimum 12 sp) |

All sizes are in `sp`; no fixed heights on containers with text; no `maxLines` on Intentions. Fraunces is a static instance generated once outside the project (weight 400, SOFT 100, WONK 0, one opsz, Latin subset with the Spanish glyphs ñ, tildes, ü, ¿ and ¡). Figtree may be the variable file (`wght`) or static 400, 500 and 600. The glyph check on the device is manual.

### Surfaces and action hierarchy

Three surfaces: the Intention surface (`intencionContenedor`, radius 28 dp, Fraunces text, at most one per screen); the base surface (`superficie`, radius 20 dp, no border); the row (no surface, no border, minimum height 64 dp). Never more than two consecutive base surfaces of the same weight. Other radii: dialogs and sheets 28 dp, text fields 16 dp, chips 12 dp, buttons a pill. Migration of the existing `SurfaceRole`: Neutral to base surface, Intention to the Intention surface, State to a chip, Setup to a base surface without a colored border. No shadows; depth is tonal (`superficie`, `superficieElevada`).

Actions: primary (filled `primario`, label `sobrePrimario`, 56 dp, one per screen or state), secondary (tonal `primarioSuave`, label `sobrePrimarioSuave`, 56 dp), tertiary (text in `primario`, at least 48 dp) and destructive (text in `error`, only inside the overflow menu and the confirmation dialog). Exception approved by the owner: while detection is active, "Stop detection" is an outlined secondary action and Home has no PRIMARY (filled `primario`) action while detection is active (clarified by D32-N8, 28 Nov 2026: the tonal secondary "Start a Rato" may be shown). Archiving or deleting one item runs and offers "Undo" in a snackbar; deleting the whole History uses a confirmation dialog. The state of the detection is a chip (dot plus text), never only color.

### The Claro (Home) and motion

A `Canvas` composable (no images), 220 dp high, bleeding to the edges, decorative (`clearAndSetSemantics`). A vertical sky gradient from `fondo` to `primarioSuave` (50 %); three ridges (`primario` 14 %, `primario` 26 %, `superficie`); a radial light disc in `primario`. The disc position follows the local hour from the injected Clock (6 h to 18 h; at the horizon outside that range); it is recomputed when the screen is shown and at most once every 15 minutes while visible, never continuously. Light level: 35 % when detection is active and 10 % when stopped, with a 400 ms fade (implementation note, 28 Nov 2026, owner-approved after the device review F3 and F4: the disc color and level depend on the theme; dark: `primario` at 45 % active and 18 % stopped; light: `primario` at 40 % and 18 % since the F4 correction of 29 Nov 2026, replacing `superficieElevada` at 85 % and 40 % that the owner could not see on the phone; decorative, no WCAG threshold, a non-normative JVM test requires a disc/sky luminance ratio of at least 1.3:1 when active in Bosque and Mar and a dimmer stopped state; pending a look on the phone); with `ANIMATOR_DURATION_SCALE` equal to 0 the duration is 0 ms. That fade is the only animation on Home. The state is also communicated by the chip text and a polite live region. The Intention is the protagonist under the Claro in `intencionDisplay`, with a chip (sprout icon plus the Space name when linked); Home shows the most recently created active Intention (no pinned Intention).

Motion table (the only allowed animations): light of the Claro 400 ms; Arrival ring 900 ms once; tab change 240 ms (P1); dialogs and sheets 240 ms (P1); the standard fade of the Invitation and the standard ripple. Easing is a smooth deceleration; no bounce, springs, parallax, particles or continuous animation. Reduced motion (scale 0) sets every duration to 0 ms and keeps the same state.

### Arrival ring

The brief Arrival card (about 2 s, approved earlier) keeps its text, the polite live region and the single haptic confirmation. A ring expands once from the center and settles in 900 ms inside that time; with reduced motion it appears already settled. The card does not show the Intention (an Arrival records proximity to a Space and proves no activity, R9.17); no confetti, badges or counters.

### Icons (own glyphs)

Own icons are `ImageVector` (or vector drawables), outlined with rounded caps, 24 dp, filled when selected, with `contentDescription = null` when a text label is next to them; the standard icon of `material-icons-core` is the fallback when a glyph is not ready. The set: sprout (Intention), ridges (motif and empty states), NFC tag (Space, a dot with two concentric arcs), arrival ring (a ring with a center point) and light disc (detection: full when active, dim with an outline when stopped; not an eye). No padlock and no heart. The detection icon as a light disc is an agent choice pending the owner's review. Dependency stays `material-icons-core`; `material-icons-extended` is not added.

### Navigation

The bottom bar keeps five destinations (Home, Intentions, Observed apps, Spaces, History) with Settings in the top bar (D30). `Destination.kt` and the route `observed_apps` do not change. A four-destination change is P2, only after delivery and only after a usability test shows it does not harm setup or the demo. Bar: `superficie`, 72 dp, decorative pill indicator 56 x 32 dp in `primarioSuave`, filled icon in `primario` and the label in `texto` always visible.

## Privacy and security

### Data inventory

| Data | Where | Retention | Leaves device |
|---|---|---|---|
| Observed apps, Intentions, Spaces (name, SHA-256), Invitation records and Arrivals, limit state, Session state, checkpoint | Room, private internal storage | Per entity; History 90 days (D14); `SessionState` deleted on Session close | Never |
| Settings, Demo_Mode, onboarding, Language_Setting, Theme_Mode | DataStore (private) | Until uninstall | Never |
| Clear NFC token | Only on the physical tag; memory during the operation | Not stored | Never |
| `UsageEvents` | Process memory | Discarded after processing | Never |
| Events of non-observed apps | Nothing: anonymized in `UsageEventsSource` | n/a | Never |
| Icon cache, logs | Memory; no personal data in logcat | n/a | Never |

### Manifest

- **Permissions (closed list, 13.3):** `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `NFC`, `RECEIVE_BOOT_COMPLETED`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`; `QUERY_ALL_PACKAGES` only if D11 escalates. Never `INTERNET`, `ACTIVITY_RECOGNITION`, `CAMERA`, `SYSTEM_ALERT_WINDOW`.
- **Service:** `specialUse` with the explanation property (V2), not exported. **NFC:** `uses-feature` not required (3.6). **`<queries>`:** `MAIN/LAUNCHER` (D11).
- **Backups:** `allowBackup` false plus `dataExtractionRules` excluding cloud backup and transfer (13.4, H7); `allowBackup` false covers API 29 and 30, the rules cover API 31+.
- **Exported components:** only the main `Activity` (launcher and NFC filter). Whether `BOOT_COMPLETED` reaches a non-exported receiver is a **Hypothesis (PoC-5, verified in the Monitor_Service task)**; if not, only that receiver is exported.
- **Build type:** the demo APK is a non-debuggable `release` build (H8). Demo_Mode is a runtime mode, not a flavor (R11).
- **Merged manifest:** libraries add entries (including `INTERNET`), so the authoritative check runs on the merged `release` manifest (see "Repository, hooks and build checks"); a dependency check fails on any network or AI artifact (12.2, 13.2, 13.3, 16.3).

### Logging policy

One entry point `FugaLog`; in `release` it emits only fixed neutral event codes, never package names, Intention texts, Space names, tokens or per-app durations (13.7). An architecture test fails if `android.util.Log` is used elsewhere. PoC logs stay outside the app (poc-plan.md, rule 6). Rejected: Timber.

### D13: data protection (closed)

**MVP baseline [MVP].** Android private storage (13.1), backup exclusion (13.4), SHA-256 of NFC tokens (9.1, D15), no Intention texts or Space names in logs (13.7). The public documentation states which protection the shipped build applies and that Room/SQLite does not encrypt by itself (13.11, 13.12). **SQLCipher for the whole database is out of scope.** There are no other options: D13 is closed as baseline plus the STRETCH below.

#### Selective encryption [STRETCH, priority]

Applies to **Intention text and Space names** only (13.13 to 13.15), built only if the core is stable. The change point is the repositories.

| Aspect | Design |
|---|---|
| Interface | `TextProtector { encrypt(plain): ByteArray; decrypt(stored): String }`, used **only inside** `IntentionRepository` and `SpaceRepository` |
| Key | Android Keystore AES key, **non-exportable**, 256-bit, created on first use, no user authentication |
| Algorithm and format | AES-GCM (`AES/GCM/NoPadding`), fresh random IV per encryption; stored as `version | IV | ciphertext + tag` (**the IV is stored with the ciphertext**) |
| Queries | **None on encrypted fields** (no `WHERE`, `ORDER BY` or uniqueness): Intentions and Spaces are ordered by `id`; neither the app list nor the History sorts by them |
| Migration | Schema adds `encrypted` (default false); a startup data migration encrypts rows with `encrypted = false` in small transactions and sets the flag, so it is idempotent and lossless (13.15); public docs are updated |
| Key invalidated or unreadable | `KeyPermanentlyInvalidatedException`, Keystore or GCM-tag failure: data **unchanged**, neutral "could not be read" message, **no plaintext fallback**, nothing logged (13.14). An unreadable Intention is excluded from selection and shown as unavailable so the Person can delete or rewrite it; an unreadable Space name shows a placeholder and the Space still works for Arrivals (the token hash is not encrypted) |
| Tests | `FakeTextProtector` (reversible, deterministic, failure injection) for repository and migration tests; real Keystore only in an instrumented round-trip test |

If the STRETCH is not reached, nothing else changes and the documentation keeps the baseline statement.

### Other rules

No secrets in the repository (signing keys, keystores, `local.properties`, tokens); the demo build is signed with a local keystore outside it, and `.gitignore` excludes them. The `Activity` with the NFC filter validates MIME type and payload length and discards unexpected extras; any app can fire that intent but only a matching hash produces an Arrival (and tags are cloneable anyway, CL5). Rejected as not required: `FLAG_SECURE`, biometric app lock, mandatory obfuscation.

## Repository, hooks and build checks

Scope: MVP (`:demo-feed` is Demo infrastructure, D24). The two hooks (`.kiro/hooks/domain-tests.json`, `.kiro/hooks/privacy-check.json`) and their scripts under `.kiro/hooks/scripts/` already exist and were tested against a temporary project. On the development machine `JAVA_HOME` is not set and `java` is not on PATH (observed 7 November 2026, not guaranteed), so `run-domain-tests.ps1` falls back to the JBR bundled with Android Studio (OpenJDK 21) when `JAVA_HOME` is unset; the merged-manifest Gradle check (`checkMergedManifest`) is created by a task. Only tools actually used count as Kiro usage.

**Accepted lint notices (documented, not defects).**

| Lint ID | Status | Rationale |
|---|---|---|
| `MissingApplicationIcon` | Accepted until final release | The launcher icon is a pending polish item that must be done before the final release. |
| `UnusedAttribute` (`android:localeConfig`) | Accepted | The attribute only applies on API 33+. On API 29 to 32 the AppCompat per-app locale backport (`AppCompatDelegate.setApplicationLocales` with `AppLocalesMetadataHolderService`) handles the in-app language selector, so language switching is unaffected. See "Localization and appearance (R17)". |

| Module | Type | Content | Scope |
|---|---|---|---|
| `:domain` | Kotlin/JVM | Engine, limits, templates, tracker, validators, token codec (DD1) | MVP |
| `:app` | Android application | UI, data, platform adapters, manifest | MVP |
| `:demo-feed` | Separate Android **APK** module with its own `applicationId` | A tiny self-made neutral app: one simple screen with scrollable content and no third-party branding. It is the Observed_App of the PoCs and the video (D24). Not a product feature | Demo infrastructure |

`:demo-feed` is **never** a dependency of `:app`, never changes the `:app` manifest, permissions or merged manifest, and is not in the checked `release` APK; it is installed separately on the demo device. It is built early, in the PoC base project (task 1.1), so the PoCs and the video use the same observed app. A future online variant (FUTURE) lives in its own source set or variant (for example `app/src/online`), excluded from the privacy check by path.

**Kiro hooks (two).**

| Hook | Trigger | Action |
|---|---|---|
| `domain-tests` | Save of Kotlin files under the domain module | Runs the JVM tests of `:domain` through the Gradle wrapper **only if the wrapper exists**; before the skeleton exists it does nothing and succeeds |
| `privacy-check` | Save of the manifest, Gradle files (`*.gradle`, `*.gradle.kts`, `libs.versions.toml`) or main-source files (`app/src/main/**`) | Fails if (a) the main build declares `INTERNET`, or (b) main sources or resources contain URL or secret patterns (`https?://` outside an allowlist for XML namespaces such as `http://schemas.android.com/`, key-like strings, `api_key`, `secret`, `password`, `BEGIN PRIVATE KEY`). It prints the file and line, never the matched value. Online-variant paths and `docs/` are excluded by path |

**Merged-manifest Gradle check.** `checkMergedManifest` depends on the `release` manifest-merge task and fails the build if the permission set differs from 13.3, if `INTERNET` or any excluded permission appears, if `allowBackup` is not false, if the extraction rules are missing, or if exported components differ from the allowed list. It is wired into `check` and runs before assembling the demo APK. The hook is the fast local warning; the Gradle task is authoritative.

**Repository rules.** `.gitignore` excludes build outputs, `local.properties`, keystores and IDE files but **must not ignore `/.kiro`**; a task verifies `git check-ignore -v .kiro` prints nothing and `git ls-files .kiro` lists files. Public repository with a detectable OSI license, README with install steps, APK as a GitHub Release (D6).

**License (D23, closed).** Apache-2.0. The unmodified `LICENSE` is at the repository root. The delivery tasks document it in the README license section, in the Release notes, and check that GitHub detects it in the About section once the repository exists.

**Project identity.** Display name: FUGA. Tagline: "Return to what matters." The GitHub About description and the tagline are set by a task, and the tagline goes at the top of the README.

**Remote.** The owner created the GitHub repository at https://github.com/camilo-atb/FUGA.git. It is private until delivery; the owner makes it public before delivery. The name `fuga-android` was requested, but the repository that exists is named `FUGA`. Renaming to `fuga-android` is optional (GitHub Settings > rename, then `git remote set-url origin <new-url>`).

**Repository state (7 November 2026).**
- Exists: a local Git repository (branch `main`); `LICENSE` (unmodified Apache-2.0 text); `.gitignore` (does not ignore `.kiro`); `README.md` (English, states the spec phase and that there is no code). Git `user.name` and `user.email` are configured globally.
- First commit: made on 7 November 2026 with the real date (dates are never altered). Order: local repository, commit, connect the remote (`git remote add origin https://github.com/camilo-atb/FUGA.git`), push (`git push -u origin main`), public before delivery. Connecting and pushing stay pending until verified in the following step.
- Not yet: the push verified, the public switch, the Release with the APK. GitHub CLI is no longer needed because the remote exists; it is optional for the Release and visibility steps.
- Checks that remain: GitHub detects Apache-2.0, `.kiro` is tracked, no secrets are committed.
- `reglas.txt` was removed and must never return. `docs/verified-rules.md` is the consolidated reference for the official rules; there is no raw rules source left in the repository.

**Hackathon constraints that affect the design**

| Constraint | Effect |
|---|---|
| Materials in English or with an English translation | Specs, steering, README, `docs/kiro-usage.md` in English; English is the default app language (D9) |
| Public demo video under 3 minutes, on the device | Demo_Mode, the visible limits profile and a short Threshold exist for it; the scene must not depend on heads-up (D17) |
| No third-party trademarks or copyrighted music | Neutral self-made `:demo-feed` (Demo infrastructure, D24); no third-party apps, names or icons on screen, including the app list and notification text |
| Downloadable APK via GitHub Release | Non-debuggable `release` build, local keystore; no Google Play dependency (D6) |
| `/.kiro` tracked | `.gitignore` rule above |

## Demo mode

Scope: MVP.

- **Separate Thresholds (RN4, 11.4).** `ObservedApp.thresholdMinutes` always holds the Person's Threshold; Demo Thresholds live in DataStore and are resolved in one place, `EffectiveThreshold(app, demoEnabled)`, which feeds `DecisionInput.thresholdSeconds`. The Demo Threshold is 15 seconds (initial target, D2, validated by PoC-1 and PoC-2): one global value or one per app. It is separate from the normal values and lies outside the normal 5 to 120 minute range on purpose; it is valid only in Demo_Mode and is never offered in the normal Threshold setting. If PoC-2 shows no polling interval well below 15 s, the Demo Threshold is raised.
- **On/off** changes the source from the next evaluation without restarting the service or losing Sessions (11.1, 11.3); on write failure the previous state is kept with an error (11.6).
- **Indicator (11.2, 11.5):** a `DemoBanner` in `AppScaffold` on every screen (including onboarding and options), unhideable, "Demo mode: does not represent real usage"; the service notification includes it; persisted in DataStore.
- **Marked records (11.8, 10.4):** `demo = true` and the "Demo" label.
- **Demo limits profile (D18, 11.7).** Limits are **never disabled** in Demo_Mode. It **may** use a separate profile (`demo_limits_profile`), **always visible** (with the Demo indicator and in limits settings), **clearly marked** and **validated by the same `LimitsSettings.validate` and ranges** (8.10, 8.11). It is separate from the Person's profile and never replaces it; its values stay inside the same ranges. The Demo Threshold is the D2 initial target above. It exists because a cap of 3 plus a block after 3 Rejections until midnight would exhaust a repeated demo. Rejected: a manual counter reset (approaches RN10).
- **Preparing a demo** uses the real device and real `UsageEvents`: turn on Demo_Mode, observe an app, use it until the Demo Threshold. The `release` app has **no** mechanism to inject fake events or preloaded data; Intentions and the Space are created in the UI. Fakes exist only in test source sets.

## Accessibility

Scope: MVP.

| Aspect | Design | Verification |
|---|---|---|
| Labels, roles, focus order (14.1) | Non-empty content label and role on every control; list rows merge children; headings marked; reading order from composition order | Compose semantics tests + TalkBack |
| Touch targets (14.2) | ≥ 48 dp × 48 dp, ≥ 8 dp apart | Compose size test |
| Contrast (14.3, 17.10) | Brand_Palette tokens in light and dark; no dynamic color | Contrast unit test + scanner |
| Font 200 % (14.4) | `sp` text, no fixed heights, scrollable containers | Compose tests at font scale 2.0 |
| Not by color alone, not by sound alone (14.7) | Text beside icons ("Granted", "Paused until…"); sound and vibration never the only channel | Review |
| Notification and options (14.5, 14.6) | Clear body and action text; heading and buttons; "Not now" and "Later" in one tap, no confirmation | Manual TalkBack, UI Automator |
| NFC (14.8) | No minimum distance; works with no Space | Example |
| Language and theme | Both languages and both modes meet the above | Screenshots per combination |

## Battery and performance

### Adaptive polling (DD6, provisionally approved; conditioned on PoC-2 and PoC-3 evidence) [MVP]

| State | Behavior |
|---|---|
| Screen off | **No polling.** A runtime-registered receiver (not declarable in the manifest) listens to `ACTION_SCREEN_ON/OFF`; on screen-on it queries immediately and processes the batch |
| Screen on, no observed app in foreground | Slow interval |
| Observed app in foreground | Fast interval, with the next cycle moved up: `wait = min(fastInterval, timeRemainingToThreshold)` above a minimum |

PROVISIONAL values (PoC-2; D2 open): normal polling 10 s, Demo_Mode polling 1 s, both injected (see "Screen off and tolerance"). Ticks use the monotonic clock. The minimum wait and the final default, minimum and maximum interval of 4.3 stay **[PENDING: PoC-3, PoC-4]**. **Fallback** if battery use is notable (PoC-3, non-critical, measured in the Monitor_Service task): poll only with the screen on, lengthen the slow interval, then raise the default Threshold and explain the latency.

Other decisions: no wake locks unless a PoC shows the need (**Hypothesis**); no `AlarmManager` or WorkManager (V6); `specialUse` service (D10 open, PoC-4 provisional; no time limit observed in 35 min, H4 inferred from documentation); one heartbeat write per tick (a single timestamp); optional battery exemption (D12), never insisted on; Room and DataStore on the I/O dispatcher; no database reads per cycle. Measurement plan (PoC-3): reset `batterystats`, 2 to 3 hour baseline without the service, same conditions per interval with and without the exemption, record the percentage per hour; the acceptance criterion is set after measuring.

### Time budgets (targets, not guarantees)

| Operation | Target | Req. | Verified in |
|---|---|---|---|
| Save a selection, Intention or setting | < 1 s | 1.2, 5.1, 5.5 | Related feature task |
| Change Language_Setting or Theme_Mode | ≤ 2 s | 17.4, 17.7 | Localization task (UI test) |
| Publish the Invitation after the decision | ≤ 2 s | 7.1 | PoC-7 (measured well below 2 s, warm process, provisional; cold start not measured) |
| Open the options screen from the notification | ≤ 2 s | 7.5 | PoC-7 (same limits) |
| Write the Invitation record | ≤ 500 ms | 10.1 | PoC-2 [PENDING] |
| `RuleBasedInsightProvider` call | ≤ 500 ms | 16.6 | PoC-2 + JVM unit test [PENDING] |
| Show the Arrival message | ≤ 2 s | 9.4 | PoC-8 (PROVISIONAL, probe: median 75 ms, max 1 101 ms, cold 378 ms; FUGA not measured) |

## Future AI [FUTURE]

D21 (closed) leaves AI out; nothing here is implemented. It only fixes where AI would plug in.

- **Where:** an explicit action on the options screen, invoked by the Person each time (16.7); **never** in the background flow `MonitorLoop → InsightEngine`, which keeps deciding when to invite and which Intention is offered (RN8, RN9, 16.9).
- **Context:** an `AiContext(appDisplayName, durationMinutes, intentionText, timeBand)` plus strictly necessary aggregates; no individual or full History (16.8).
- **Consent:** an opt-in flag in DataStore, off by default and reversible; the name `ai_consent_*` is reserved, not created.
- **Time-out and fallback:** on error or expiry the `RuleBasedInsightProvider` text is kept; whether composition becomes `suspend` is decided then.
- **Separate build variant** with its own manifest adding `INTERNET` only there (16.10, 12.2); the main build keeps the merged-manifest check. Pre-release tests: privacy, compatibility, quality (no reproachful tone, no decisions).
- **Outside AI's scope:** when to intervene, what to block, which Intention matters, whether time was wasted or an action fulfilled (RN8, RN9). PoC-11 (local-AI compatibility, V11, H13) is non-critical research and does not affect the MVP.

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system-essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

Applicability: property-based testing applies to the pure logic of `:domain` (engine, limits, templates, tracker, validators, token codec, retention) and to data transformations; all properties are MVP. It does not apply to Compose UI, the manifest, physical NFC, system notifications, simple CRUD, palette contrast (closed list of pairs) or localization parity (closed list of keys), which use examples and single checks (see "Testing Strategy").

Redundancy reflection: 4.5, 8.2 and 10.12(c) merge into Property 5; 8.3 and 10.12(a) into 6; 6.3, 6.12 and 8.1 into 4; 6.8 and 6.9 into 1; 5.1 to 5.3 and 5.5 into 19; 5.4, 5.12 and 5.13 into 20; 9.1, 9.2 and 9.4 into 16. Property 25 stays separate from 11 because it covers the precondition after the limits (10.12(e)). The tolerance edge rule at exactly 30 000 ms, the forced close without `ACTIVITY_PAUSED` and the timestamp-only duration extend Property 14 (earlier numbers stay stable); Properties 26 and 27 are appended because deduplication and batch ordering concern the loop, not the tracker alone. Property 28 is appended (the only new one; the count goes from 27 to 28) because the detection state derived from heartbeat age has boundary and precedence rules that no earlier property covers. The truncation to 160 code points of the notification body stays in Property 13; "which pending Invitations `reconcilePending` finalizes, ignoring foreign notification ids" is a small pure function covered by example tests, not a numbered property. Generators include edge cases: duration equal to the Threshold, quiet intervals crossing midnight, a single active Intention, surrogate pairs, a date change between two events.

### Property 1: Engine determinism

*For any* valid `DecisionInput`, two runs of `InsightEngine.decide` with the same input produce the same `Decision` (same type, facts, `templateId`, `body` byte for byte and actions).

**Validates: Requirements 6.8, 6.9**

### Property 2: Prolonged if and only if duration ≥ Threshold

*For any* duration in seconds and *for any* positive Threshold in minutes, `reachedThreshold` is true if and only if `⌊duration/60⌋ ≥ Threshold`, equivalent to `duration ≥ Threshold × 60`; if false, the result is `Skip(NOT_PROLONGED)`.

**Validates: Requirements 6.1**

### Property 3: Verifiable facts are complete and coherent

*For any* valid `DecisionInput`, the `VerifiableFacts` of the result (`Invite` or `Skip`) contains the app, the duration in minutes, the applied Threshold in minutes and a boolean equal to the result of Property 2.

**Validates: Requirements 6.2, 6.12**

### Property 4: Limit order and precedence

*For any* `DecisionInput` with a prolonged Session, if at least one limit blocks, the result is a `Skip` with the reason of the first blocking limit in the order Pause, quiet hours, daily cap, Rejection spacing, per-Session limit (even with no active Intentions); and *for any* such input neither Intention selection nor `InsightProvider.compose` is invoked.

**Validates: Requirements 8.1, 6.3, 6.12**

Related: RN10

### Property 5: At most one Invitation per Session

*For any* sequence of evaluations of one simulated Session through the decision-record pipeline, at most one result is `Invite`; and *for any* input with `alreadyInvited` true the result is never `Invite`.

**Validates: Requirements 4.5, 8.2, 10.12**

Related: 10.12(c), RN2

### Property 6: Daily cap

*For any* cap `c ≥ 1`, *for any* sequence of prolonged Sessions and *for any* simulated clock, the number of `Invite` results generated on each local date is at most `c`.

**Validates: Requirements 8.3, 10.12**

Related: 10.12(a)

### Property 7: Quiet hours, including midnight crossing

*For any* local time `t` and *for any* interval `[start, end)` with `start ≠ end`, `t` is inside if and only if (`start < end` and `start ≤ t < end`) or (`start > end` and (`t ≥ start` or `t < end`)); and *for any* input whose local time is inside, the result is not `Invite`.

**Validates: Requirements 8.4, 10.12**

Related: 10.12(b)

### Property 8: Pause

*For any* state with `pausedUntilMs` and *for any* instant `now`, the result is not `Invite` if `now < pausedUntilMs`. *For any* Pause activation (Person-chosen Pause, Pause until the end of the day, or the response "Later") the new `pausedUntilMs` is the later of the existing instant and the new end, so a Pause is never shortened by a shorter one; the "until end of day" end is 00:00:00 local of the next day in the given zone; the Person-chosen end is activation plus the configured pause minutes (15 to 240, default 60); the "Later" end is activation plus the fixed 60 minutes, whatever the configured pause minutes; "Later" changes no Rejection counter; and after cancelling the Pause the first evaluation is not blocked by Pause while still applying the other limits.

**Validates: Requirements 8.5, 8.6, 7.9, 10.12**

Related: RN11, CL13, 10.12(b)

### Property 9: Rejection spacing

*For any* sequence of responses from {`NOT_NOW`, `IGNORED`, `LATER`, `NOT_DELIVERED`, `CLOSED_NO_INTENTION`, `ACCEPTED` with a chosen Intention} and local dates, the effective consecutive Rejection counter equals the number of `NOT_NOW` and `IGNORED` responses on the current Local_Day after the last Intention choice; `LATER`, `NOT_DELIVERED` and `CLOSED_NO_INTENTION` neither add to nor reset it; an Intention choice resets it to zero; it is zero at the start of the next Local_Day (its `rejectionsDateKey` differs from the current date); and while it is at least 3 (D18) the result is not `Invite` until 00:00:00 local of the next day.

**Validates: Requirements 8.7, 8.8, 7.9, 7.10, 7.11, 7.12, 7.15**

Related: RN11

### Property 10: The same Intention is not repeated consecutively

*For any* set with more than one active Intention and *for any* `lastOfferedIntentionId`, the Intention offered in an `Invite` differs from `lastOfferedIntentionId`; if only one is active, that one is offered.

**Validates: Requirements 8.9, 6.5, 10.12**

Related: 10.12(d)

### Property 11: Selection offers only active Intentions and honors the preferred one

*For any* set of Intentions and association, the offered Intention is active; if the preferred Intention is active and differs from `lastOfferedIntentionId` (or is the only active one), it is the offered one; if it equals `lastOfferedIntentionId` and another is active, another active Intention is offered (8.9 prevails). The preferred Intention depends on D22.

**Validates: Requirements 6.4, 6.5, 5.6**

### Property 12: Limits cannot be disabled through settings

*For any* proposed `LimitsSettings` (the Person's profile or the Demo_Mode limits profile), `validate` accepts it only if `1 ≤ cap ≤ 6`, `start ≠ end` with interval length between 1 and 12 hours (60 to 720 minutes) and pause minutes between 15 and 240; *for any* rejected setting the previous state is kept; and *for any* accepted setting the engine still blocks per Properties 6, 7, 8 and 9. The ranges are those of the "Limit ranges" table (D18 closed); the 60-minute "Later" Pause and the 3-Rejection threshold are not settings and cannot be changed.

**Validates: Requirements 8.10, 8.11, 11.7**

Related: RN10

### Property 13: Templates respect length and forbidden terms in every language

*For any* shipped language, app label, duration and Intention text (arbitrary Unicode, including surrogate pairs, flags, ZWJ sequences, skin-tone modifiers and combining marks), the body has at most 160 code points; if the untruncated body exceeded it, the body ends in "…", only the Intention text was truncated, and the cut lies on a grapheme boundary of the Intention text; *for any* Template id, all shipped languages define the same placeholder set; and *for any* Template of any shipped language, its fixed text contains no term of that language's `INVITATION_TONE` set after normalization. The 160 depends on D19.

**Validates: Requirements 7.3, 7.4, 6.6, 6.10, 10.5, 17.5, 17.6**

Related: D19

### Property 14: Session reconstruction does not depend on batch slicing

*For any* ordered sequence of signals and *for any* partition into consecutive batches, the final `SessionTracker` state and the concatenated closed Sessions equal those from processing the whole sequence at once; and *for any* signal, applying it twice in a row leaves the same state as applying it once. With the tolerance of `SessionPolicy` (PROVISIONAL 30 000 ms, injected, D2 open): *for any* signal sequence and *for any* gap, defined as the return `Foreground(app)` timestamp minus the leave timestamp, a gap of at most the tolerance (including exactly 30 000 ms, which was not measured on the device) keeps one Session, and a gap above it closes the Session at the leave timestamp and opens a new one on return; *for any* leave marked only by `Stopped(app)` or `Foreground(other)` with no `Background(app)`, the leave is applied with the same rule (forced close); *for any* sequence, a `ScreenInteractive` signal opens no Session by itself; and a screen-off signal closes the open Session at once, with no tolerance applied, so that no Session contains time after a screen-off signal. The duration of a closed Session equals the difference of event timestamps and does not depend on when the batches were polled.

**Validates: Requirements 4.4, 4.7, 4.13, 4.14**

Related: CL1, CL3

### Property 15: No data of non-observed apps reaches the domain

*For any* list of system events and *for any* set of observed packages, the mapper's signals contain an `appId` only if the package is in the observed set, and `null` otherwise.

**Validates: Requirements 4.10, 13.5**

### Property 16: NFC token: hash round trip and uniqueness

*For any* token generated by `NfcTokenCodec`, it has 16 bytes; the stored hash equals the reference SHA-256 of the token and never equals the token; reading the payload and recomputing the hash matches the stored one; *for any* different payload the hash does not match; and *for any* set of N generated tokens there are no collisions.

**Validates: Requirements 9.1, 9.2, 9.4**

### Property 17: 90-day retention

*For any* set of records (Invitation records and Arrivals) and *for any* current instant, the retention policy marks for deletion exactly those dated earlier than `now − 90 × 24 h`; the exact boundary is kept.

**Validates: Requirements 10.8**

### Property 18: The History record has exactly the specified fields

*For any* finalized record, saving and retrieving an `InvitationRecord` returns the same values in the fields of 10.1 (date and time, app, duration in seconds, offered Intention, chosen Intention, response, Demo flag), with the response in {accepted, not now, later, ignored, not delivered, closed_no_intention}; and *for any* History in which a referenced Intention is deleted, the presentation shows "Intention deleted" for that reference and the text for the others.

**Validates: Requirements 10.1, 10.2, 10.14**

### Property 19: Intention text validation

*For any* string `s`, validation accepts if and only if the length of `trim(s)` in **Unicode extended grapheme clusters** (visible characters, D19-N1) is between 1 and 80 (D19); the stored text is `trim(s)`; on rejection the previous state and typed text do not change. The on-screen counter shows exactly that length (same function). A thumbs-up, a flag, a ZWJ family sequence and a letter with a combining accent count as 1 each. A Space name is validated by the same function and the same grapheme semantics with range 1 to 50 (D19-N2, approved 14 Nov 2026; `SpaceNameValidator`, with its own `visibleLength` for the counter; tested by `property19_spaceNameValidationMatchesGraphemeCountOfTrimmedText`). Generators mix ASCII, accented letters, combining marks, flags, ZWJ sequences and skin-tone modifiers. JVM-only: device ICU may differ for very new emoji (manual check).

**Validates: Requirements 5.1, 5.2, 5.3, 5.5, 9.15**

### Property 20: Maximum of active Intentions

*For any* sequence of create, archive, reactivate and delete operations, the number of active Intentions never exceeds 5 (D19); a creation or reactivation that would exceed it is rejected without changing state.

**Validates: Requirements 5.4, 5.12, 5.13**

### Property 21: Local_Day and time-zone change

*For any* instant and *for any* pair of zones, the local date and quiet-hours membership are computed with the zone in effect at evaluation time; the `dailyDateKey` and `rejectionsDateKey` assigned to recorded events do not change when the zone changes; and the effective daily counter and Rejection counter are zero when their date key differs from the current local date.

**Validates: Requirements 8.12, 8.3, 8.7**

Related: CL8

### Property 22: Effective Threshold and Demo mark

*For any* Person Threshold `u` (within the normal range, default 15 minutes) and Demo Threshold `d` (15 seconds by default, injected, separate from the normal values and outside the normal range), the effective Threshold is `d` if and only if Demo_Mode is active, else `u`; `d` is never accepted as a normal Threshold and `u` is never changed by `d`; turning Demo_Mode on and off restores exactly `u`; the Person's Threshold is never modified by the mode; and every record generated with the mode on has `demo = true`.

**Validates: Requirements 11.1, 11.3, 11.4, 11.8**

### Property 23: Reverse chronological History order

*For any* set of records, the presented list is ordered by date and time descending and contains the same records without repeats.

**Validates: Requirements 10.3**

### Property 24: Associations never point to inactive Intentions

*For any* sequence of operations on Intentions, app associations and Spaces, after archiving or deleting an Intention no Observed_App has it as preferred (the Threshold is kept) and no Space references it; creating an association with an archived Intention is rejected; reactivating an Intention restores no association; and an Intention has at most one Space (D22).

*Implementation status (14 Nov 2026, commit 91776bd): partial. The Observed_App part passes (ObservedAppsTest.property24AssociationsNeverPointToInactiveIntentions, 200 iterations). The Space part and the one-Space-per-Intention clause (D22) come with Increment F; task 6.7 stays open.*

**Validates: Requirements 1.8, 1.10, 5.6, 5.7, 5.12, 9.3**

### Property 25: No Invitation without an active Intention

*For any* `DecisionInput` with zero active Intentions (an empty list, or every Intention archived), the result is never `Invite`: it is `Skip(NO_ACTIVE_INTENTION)` when the Session is prolonged and no limit blocks, otherwise the Skip of the first blocking limit or `NOT_PROLONGED`; no provider is invoked.

**Validates: Requirements 6.7, 10.12**

Related: RN12, D16, 10.12(e)

### Property 26: Deduplication at the cursor keeps legitimate events

*For any* list of events in timestamp order and *for any* persisted cursor timestamp `c`, `dedupAtCursor` over the list returned by a query that starts at `c` (inclusive) removes exactly the repeats of keys `(timeStamp, eventType, packageName, className)` already processed at timestamp `c`, and removes nothing else: every event whose timestamp differs from `c` is kept, and two events that share a timestamp but differ in type, package or class are both kept. Feeding the result of a resumed query to the tracker gives the same state as feeding the events once. The key set holds only keys with timestamp `c` and is empty after the cursor advances. Two events with an identical key at the same millisecond are merged into one (documented residual risk).

**Validates: Requirements 4.2, 4.7**

Related: PoC-1 cursor overlap

### Property 27: The whole batch is applied before the Threshold check

*For any* batch of signals and *for any* split of it into the part read before and after a given instant, evaluating the Threshold only after the whole batch of one tick was applied gives the same `Invite` or `Skip` outcome as evaluating the sequence once from event timestamps; in particular, *for any* batch in which the Observed_App leaves, or the screen turns off, before the Session duration reaches the Threshold, the outcome is never `Invite`, even if the time of the poll is later than the Threshold.

**Validates: Requirements 4.4, 4.5**

Related: PoC-1 race repetitions

### Property 28: Detection status derives from heartbeat age and permissions

*For any* `DetectionInputs` and *for any* `DetectionPolicy` with `stalenessMs > 0`: the status is `PERMISSION_MISSING` if the Usage_Permission is not granted; otherwise `RESTRICTED` if the background restriction is on; otherwise `ACTIVE` if and only if the service flag is true, a heartbeat exists and its age (`nowMs − lastHeartbeatMs`, negative ages taken as 0) is at most `stalenessMs`; in every other case `DETECTION_STOPPED`. An age of exactly `stalenessMs` is `ACTIVE` and an age of `stalenessMs + 1` is `DETECTION_STOPPED`. *For any* fixed inputs other than `nowMs`, increasing `nowMs` never turns `DETECTION_STOPPED` into `ACTIVE`, and the result depends on no start-call outcome.

**Validates: Requirements 3.8, 4.11, 4.12, 4.26, 4.27, 4.29, 4.33, 4.35**

Related: PoC-4 heartbeat, D10 and D12 (open)

### Property 29: No Invitation while a Rato is active (D32-N4)

*For any* `EvaluationRequest` with `ratoActive = true`, in the normal profile and in Demo_Mode, `InvitationPlanner.plan` returns a `Plan.Skip` and never an `Invite`: `NOT_PROLONGED` when the duration is below the Threshold, otherwise `NO_ACTIVE_INTENTION` when no Intention is active, otherwise `RATO_ACTIVE`, whatever the Pause, quiet hours, daily cap, Rejection spacing or `alreadyInvited` state. A Skip carries no `limitsAfter` and no draft, so no counter, Pause or record changes, and nothing is persisted (10.17).

**Validates: Requirements 18.12, 6.7, 10.17**

Related: `RatoPlannerTest.property29_noInvitationWhileARatoIsActive`; the tests of the one-active-Rato rule and of the tap policy are labelled 29a to 29d in `RatoDomainTest`.

## Error Handling

Principle: on failure keep the previous state, inform in neutral text from the resources of the selected language, use no destination off the device (13.8), and prefer inviting too little over duplicating. All rows are MVP unless marked.

| Failure | Behavior and recovery | Req. |
|---|---|---|
| Saving the app selection fails | List returns to the previous state; message that it could not be saved; retry | 1.3 |
| Threshold out of range | Allowed range shown; previous Threshold kept | 1.7 |
| Intention text empty or too long | Required or maximum-length message; typed text kept | 5.2, 5.3 |
| Active Intention maximum exceeded | Message offering to archive or delete another (count checked in the transaction) | 5.4, 5.13 |
| Saving, editing, archiving, reactivating or deleting an Intention fails | Previous state kept; "not completed" message; retry | 5.9 |
| Limit setting invalid or not saved | Previous values kept; "not completed" message | 8.11 |
| Usage access revoked with the service active (cycle check, or process death, H6) | Evaluation stops, service notification removed, home shows "Detection is inactive"; resumes without duplicating Invitations when granted again | 4.11, 3.4 |
| The system terminates the service, or the heartbeat is older than the staleness parameter | `DetectionStatus` = "Detection stopped" with restart from the visible app or a notification action; neutral exit reason from `ApplicationExitInfo` where known; no automatic recovery is promised (a force-stop is never recovered automatically) | 4.12, 4.7, CL7 |
| A background start is refused (`ForegroundServiceStartNotAllowedException`, `BootReceiver` or any non-visible context) | Exception caught, no retry, no message from the receiver; "Detection stopped" when the app opens | 4.12, 4.7, CL4 |
| `startForeground()` is refused without an exception (the "Restricted" background setting) | No heartbeat appears; `DetectionStatus` = "Restricted" if `isBackgroundRestricted()` is true, otherwise "Detection stopped"; neutral explanation with a path to Settings | 4.12 |
| `onTimeout` is delivered to the service (defensive) | Stop foreground and service, remove its notification, no retry; "Detection stopped" | 4.12 |
| `queryEvents` throws a security exception or returns empty | Permission case: "Detection is inactive"; empty: cycle unchanged | 4.2 |
| Clock goes back or jumps (`checkpoint > now`) | Checkpoint adjusted, negative duration clipped, no message | CL8 |
| Provider fails or exceeds 500 ms | No Invitation, no record, no change to daily cap, Rejection counter, `pausedUntil` or last offered Intention; the app continues | 16.6, CL14 |
| No active Intention (`Skip(NO_ACTIVE_INTENTION)`) | No Invitation, no record; home shows `NoIntention` | 6.7, 3.7, CL10 |
| The decision transaction fails | Nothing is published; the Session is not marked invited and may be re-evaluated next cycle | 7.1, DD5 |
| The process dies between decision and publication | The row stays decided-not-published; not shown, not duplicated | DD5 |
| Notifications blocked (detected by `isDeliverable()` before `notify()`, which the system would drop silently) | No substitute alert; record `not_delivered` (not a Rejection); home notice | 7.12, 15.5, 3.2 |
| No `deleteIntent` arrives (force-stop removes notifications without a callback) | `reconcilePending` compares pending rows with `getActiveNotifications()` at service start, ignores ids FUGA did not post, and finalizes the missing ones as `ignored` | 7.11 |
| An action reaches an already answered Invitation | `UPDATE … WHERE response IS NULL` affects no rows; ignored | 7.9, 7.10 |
| The offered Intention is deleted or archived while pending | Excluded from options; with no alternative, a neutral message and the Invitation closes as `closed_no_intention` (not a Rejection) | 7.15 |
| The `Intent` of the associated app cannot be resolved (STRETCH) | "App not available" message; `accepted` kept | 7.16 |
| Writing a History record fails | App continues; "record not saved" notice; no partial record | 10.9 |
| Manual or automatic deletion fails | Records kept; notice if manual; automatic retry at the next check | 10.10 |
| NFC absent or off | How-to-enable or not-compatible text; other functions continue | 3.6, 9.9 |
| Tag write fails, tag incompatible, or read-back differs | Write-failure or incompatible-tag message; nothing saved; retry or another tag | 9.6 |
| Registration or read times out [PENDING: PoC-8] | Time-out message; nothing saved | 9.10 |
| Unregistered tag or invalid format | Message with the reason; no Arrival | 9.5 |
| Weak or partial read (empty message after a slow read) | "Could not read, hold the phone still on the tag"; no Arrival; not shown as invalid format | 9.18 |
| Registration cancelled, or write refused after one retry | "Not saved"; nothing written later; "try another tag" when the tag refuses writes | 9.19, 9.20 |
| Invalid Space name or maximum Spaces | Message; nothing written to the tag | 9.15, 9.16 |
| Saving the Space fails after writing the tag | Message; Space not registered; retry generates another token | 9.14 |
| The permission dialog cannot be shown | Permission "not granted"; notice; retry from settings | 2.9 |
| Changing Demo_Mode fails | Previous mode kept; "not completed" message | 11.6 |
| Persisting the Language_Setting fails | Previous language kept; message that the language could not be changed; data unchanged | 17.4 |
| Persisted language or theme value missing or invalid | Default (English; Theme_Mode system), no error | 17.13 |
| An observed app is uninstalled | Disappears from the list; the rest kept [PENDING: PoC-9] | 1.9 |
| The database cannot be opened or migrated | Neutral error screen; **nothing is deleted and the database is not recreated**; the notice of 13.9 applies | 13.8 |
| DataStore corrupted | Default limit values (never "no limits") and a notice | 8.10 |
| Key invalidated or ciphertext unreadable (STRETCH) | Data unchanged, neutral "could not be read" message, no plaintext fallback, nothing logged | 13.14 |

## Testing Strategy

### Dual approach

Example tests cover concrete cases, edges and integration; property-based tests cover the pure logic. Both are needed; what a property covers is not repeated in many examples.

### Property-based tests

- **Library:** Kotest property (DD7, provisionally approved); nothing is built from scratch. At least 100 iterations per property.
- **One test per property:** each of Properties 1 to 28 is a single property-based test, tagged in a comment **Feature: fuga-mvp, Property {n}: {property text}**.
- **Where:** `:domain` (JVM) and JVM tests of `:app` (event mapper, History presentation). Clocks and zones are generated parameters.
- **Generators:** exact-boundary durations and Thresholds; leave-to-return gaps of 29 999, 30 000 and 30 001 ms; leaves marked only by `Stopped` or another package's `Foreground`; events sharing a timestamp with different type, package or class, and with an identical key; batches that contain the leave before the Threshold; instants with DST changes and date rollovers; quiet intervals with start > end; Intention lists of size 0, 1 and N with active/archived states; response sequences including "Later", "Not delivered" and `closed_no_intention`; Unicode with emoji and surrogate pairs; random signal partitions; every shipped language; heartbeat ages of staleness − 1, staleness and staleness + 1, absent heartbeat, negative age, and all combinations of permission, restriction and service flag.
- **Pipeline simulator:** applies `decide` + `LimitsPolicy.onDecision/onResponse` over generated Sessions, responses and a simulated clock, and checks Properties 5 to 10 and 25 on the resulting records (the five of 10.12).
- **STRETCH:** if selective encryption is built, a round-trip test (13.13: decrypt(encrypt(x)) = x for any Intention text or Space name) runs with the fake cipher on the JVM and once with the real Keystore on the device, tagged **Feature: fuga-mvp, STRETCH round trip**; it is not part of the numbered set.

### Other tests

| Type | Covers | Where |
|---|---|---|
| Domain unit | Both Templates in both languages, plurals, truncation, validators, `NO_ACTIVE_INTENTION`, `HomeStateReducer` truth table (including `NoIntention`), a failing or slow fake provider with a fake clock (16.6) | JVM |
| Room | In-memory DAOs: decision+counter transactions, `WHERE response IS NULL`, `SET NULL`, unique indexes, retention of records and Arrivals, orphan History references, Arrival with and without an Invitation; one `MigrationTestHelper` test per migration | `androidTest` |
| Compose UI | Semantics, 48 dp targets, font scale 2.0, empty states, errors, Demo indicator on all screens, max-3 options, in-place language and theme switching | `androidTest` |
| Localization parity (17.14) | JVM test over the files, for both sets: Android `strings.xml` (`values` versus `values-es`, in `:app`) and `templates_en` versus `templates_es` (in `:domain`, read from the classpath). Same keys (including plural categories), same placeholders (`<app>`, `<n>`, `<intention>` for Templates; format arguments for `strings.xml`), no empty values. Fixture files with a missing key, a missing placeholder and an empty value prove the check fails when it should | JVM, `./gradlew check` |
| Localization and neutrality | 0 forbidden terms per language in both resource sets (17.6); 0 user-visible literals outside the two sets (17.1); `TemplateCatalog` with an in-memory `TemplateSource` and with the classpath one | JVM / build check |
| Contrast (authoritative) | WCAG ratio for **every** text and graphic pair of the token table in both modes, with 4.5:1 for normal text and 3:1 for large text and graphics; negative cases for the pairs the table forbids; completeness check against the token list | JVM |
| Example tests (JVM, fakes) | `reconcilePending` selection: pending row with its notification missing is finalized, row inside the grace period is kept, foreign ids (auto-group summary id 0, service notification) are ignored; `BootReceiver` idempotence with a fake starter that refuses; `HeartbeatStore` write at most once per tick with a fake clock; `isDeliverable()` with fake notification state; `ExitReasonReader` mapping to neutral text and "unknown" below API 30 | JVM |
| Instrumentation (UI Automator) | Channels (default importance, no sound, no vibration), `isDeliverable()` before posting, expiry through `setTimeoutAfter` and `deleteIntent`, publication, "Later" and "Not now" without opening the app, "View options", notifications off → `not_delivered`, dismissal → `ignored`, language change with a pending Invitation (17.12) | Reference device |
| Manifest and dependencies | `checkMergedManifest`: closed permission list, no `INTERNET`, `allowBackup`, extraction rules, exported components; no network or AI artifact in the `release` graph | Gradle task |
| Hooks | `domain-tests` does nothing without the wrapper; `privacy-check` fails on a seeded `INTERNET`, URL and key-like string and ignores the online-variant path | Manual, once |
| Architecture | `:domain` without `android.*`; `Log` only in `FugaLog` | JVM |
| Network, NFC, accessibility, device | 0 packets from FUGA in a full session (12.4); physical NFC (write, read-back, clone, interruption, several tags, app closed); TalkBack and scanner in both languages and modes; service survival (including unplugged runs), `START_STICKY` restart, the "Restricted" background setting and `isBackgroundRestricted()`, force-stop recovery by `reconcilePending`, reboot, revocation, heads-up, lock screen, Do Not Disturb, finger taps on notification actions, battery | Manual on the Motorola |

### Tests that depend on PoC

Written with injected parameters and completed when the PoC closes; no result is invented. Critical: `SessionTracker` table (PoC-1, D2); polling and latency (PoC-2); History write and provider time-out (PoC-2 + JVM unit test); heartbeat staleness, start contexts and `onTimeout` (PoC-4, D10, D12; staleness is injected, provisional proposal 3 × polling interval, at least 30 s in normal mode); channel importance, expiry value and options-screen opening time (PoC-7, D17); wait time, maximum Spaces, closed-app read and Arrival message time (PoC-8). Non-critical, verified in the related task with a fallback: battery (PoC-3), reboot resume (PoC-5), permission timing (PoC-6), app listing (PoC-9, fallback `QUERY_ALL_PACKAGES`). Also pending: whether the per-app language APIs work with the chosen activity base (skeleton task).

### What cannot be automated

Manufacturer behavior on background and battery over hours; heads-up and Do Not Disturb on the real device; physical NFC; TalkBack experience quality; the tone of the texts (the forbidden-terms test finds words, not implicit reproach); battery use over days; Android versions other than 16 (physical validation only on API 36, D7, D8).

## Pending design decisions, risks and traceability

### Design decisions DD1 to DD7 (provisionally approved)

Provisionally approved as recommended. Device-dependent parts stay conditioned on PoC evidence (DD5 on PoC-7 behavior, DD6 on PoC-2 and PoC-3; the others are structural); the gate task is to reconfirm DD1 to DD7 after the critical PoCs.

| ID | Decision | Recommendation | Alternative | If rejected |
|---|---|---|---|---|
| DD1 | Domain in a pure JVM module | `:domain` + `:app` | One module with an architecture test | Compile-time guarantee of 6.9 lost |
| DD2 | A Skip closes the evaluation of that Session | Evaluate once per Session | Re-evaluate every cycle | Possible Invitation when quiet hours end inside a long Session; more load |
| DD3 | `Arrival` as own entity with optional Invitation link; link rule closed (most recent accepted Invitation within 60 minutes of the acceptance response; later Arrivals independent; window is a parameter); orphan Arrival = time + "Space removed" (A6, closed) | Own entity | Arrival columns in `InvitationRecord`; delete the Space's Arrivals | Finalized records must be modified; no Arrival without an Invitation |
| DD4 | Manual dependency injection with plain controllers (approved, amended, 9 Nov 2026) | `AppContainer` + controllers | Hilt; mandatory `ViewModel` per screen | Plugin and code generation; controllers are process-scoped, not screen-scoped |
| DD5 | At-most-once publication: record in a transaction, then publish | Prefer inviting too little | Publish then record | Duplicate Invitations after a crash |
| DD6 | Adaptive polling with runtime screen state | No polling with the screen off | Fixed interval | More consumption or latency |
| DD7 | Kotest property | Kotest property | jqwik; junit-quickcheck | Dependency and generator names change |

### Risks

| Risk | Effect | Mitigation |
|---|---|---|
| `queryEvents` cannot reconstruct reliable Sessions (PoC-1) | Blocking product risk | Coarser detection; change confined to `SessionTracker`; reframe the demo |
| The system terminates the service, or the Person sets the "Restricted" background setting (PoC-4; PoC-5 not executed) | No detection; a force-stop is not recovered automatically; background restarts are refused | Heartbeat-based "Detection stopped" or "Restricted" state, restart from the visible app, optional battery exemption, device guide |
| Heads-up does not appear (PoC-7) | Invitation goes unnoticed | It lives in the shade; the demo does not depend on heads-up; it expires through `setTimeoutAfter` |
| NFC read with the app closed fails in FUGA's own flow (PoC-8 provisional: it worked in the probe through `NDEF_DISCOVERED`; a stale foreground-dispatch override blocked it until NFC was toggled) | Arrival only with FUGA open | Reader mode while visible, no foreground-dispatch override (D15-N1, approved 14 Nov 2026); "open FUGA first"; adapt the demo |
| No Invitations until an Intention exists (D16) | A new Person sees no activity | Onboarding step 8 and the `NoIntention` home state explain how to enable it |
| Free-text Intentions without field encryption | Sensitive data in clear on the device | Public statement; STRETCH encryption; repositories isolate the change |
| The demo exhausts the cap or the Rejection block | Demo without Invitations | Visible validated Demo limits profile (D18) and a demo guide |
| Official rules may change | Delivery changes | Re-read https://kiroween.devpost.com/rules before submitting (summary in `docs/verified-rules.md`) |

### Traceability: requirement → component → test

| Req. | Components | Tests |
|---|---|---|
| 1 | `AppCatalog`, `ObservedAppRepository`, `observedapps` | Room, Compose, Property 24, PoC-9 |
| 2 | `onboarding`, `PermissionChecker`, DataStore | Compose, manual |
| 3 | `HomeStateReducer`, `PermissionChecker` (incl. `isBackgroundRestricted`), `DetectionStatus`, `NfcSpaceManager.availability` | Truth table (3.8, 4.35), Property 28 (3.8, 4.33, 4.35), manual |
| 4 | `MonitorService`, `MonitorLoop`, `UsageEventsSource`, `SessionTracker`, `BootReceiver`, `DetectionStatusPolicy`, `DetectionStatusReader`, `HeartbeatStore` | Properties 14, 15, 26, 27, 28 (4.11, 4.12, 4.26, 4.27, 4.29, 4.33, 4.35); PoC-1, 2, 4 |
| 5 | `IntentionValidator`, `IntentionRepository`, `intentions` | Properties 19, 20, 24; Compose |
| 6 | `InsightEngine`, `LimitsPolicy`, `TemplateRenderer`, `RuleBasedInsightProvider` | Properties 1 to 4, 10, 11, 13, 25 |
| 7 | `InvitationCoordinator` (`reconcilePending`), `NotificationPublisher` (`isDeliverable`), `ActionReceiver`, `OptionsScreen` | Properties 8, 9, 13; reconcile examples; UI Automator; PoC-7 |
| 8 | `LimitsPolicy`, `LimitsSettings`, `LimitState` | Properties 4 to 10, 12, 21 |
| 9 | `NfcSpaceManager`, `NfcTokenCodec`, `SpaceRepository`, `ArrivalRepository` | Property 16; PoC-8 |
| 10 | `InvitationRecord`, `Arrival`, `HistoryRepository`, `RetentionJob`, `history` | Properties 5 to 10, 17, 18, 23, 25; Room |
| 11 | `EffectiveThreshold`, `DemoBanner`, DataStore | Properties 12, 22; Compose |
| 12 | Manifest without `INTERNET` | Merged manifest, traffic capture |
| 13 | Manifest, `FugaLog`, private Room, `UsageEventsSource`, `TextProtector` (STRETCH) | Merged manifest, architecture, Property 15, STRETCH round trip |
| 14 | Compose semantics, `PaletteTokens`, `NotificationPublisher`, `OptionsScreen` | Compose, contrast test, TalkBack |
| 15 | Manifest, `PermissionChecker`, `MonitorService` | Manifest, device |
| 16 | `InsightProvider`, `RuleBasedInsightProvider`, `InvitationCoordinator` | Wiring example, fake provider, dependencies |
| 17 | `LocaleProvider`, `FugaTheme`, `PaletteTokens`, `TemplateCatalog`, string resources | Property 13, resource checks, contrast test, UI tests |

## Alignment notes

This section replaces the former list of suggested adjustments to `requirements.md`. That file has since been updated; below are the points now resolved there and those still open.

### Resolved in requirements.md

| Former point | Resolution |
|---|---|
| 8.1 versus selection rules; 6.4 versus 8.9 | 8.1 lists the five limits in order; 8.9 and D22 selection are selection rules; 6.4 states that 8.9 prevails |
| Arrival inside the Invitation record | 10.1 excludes it; 10.16 defines the Arrival as its own record with an optional link (DD3, provisionally approved) |
| Semantics of "Later" | 7.9, 8.5, RN11: 60-minute Pause in a single `pausedUntil`, never shortened, not a Rejection; the 14.6 conflict disappeared with the no-Intention variant (D16) |
| Facts of a skipped evaluation | 6.12, 10.17: returned in the result, not persisted |
| `lastActiveMs` in the operating state | 13.6 lists the instant the Observed_App last left the foreground and the last anonymous signal |
| 4.10 discard wording | 4.10 allows the anonymous "another app in the foreground" signal without an app identifier |
| 16.6 and the counters | 16.6 states no record and no change to the cap, Rejection counter, `pausedUntil` or last offered Intention |
| Rules and eligibility (former A1, A5) | Verified facts, not risks |
| Closing an Invitation with no alternative (A7) | Closed: `closed_no_intention`, not a Rejection |
| 17.1 (0 hard-coded literals) versus Template text in the pure JVM `:domain` | Resolved: 17.1, 17.5, 17.6 and 17.14 count the Template files of `:domain` as Text_Resources, loaded from the module classpath through the domain-owned `TemplateSource`; the parity check covers both resource sets |
| Arrivals of a deleted Space (A6) | Closed: kept, with time and the label "Space removed"; the rest of the History is not modified |
| Intervention limit values and ranges (D18), license (D23), observed demo app (D24), Bosque palette, Landscapes and typography (D26 to D28; they supersede D25), language and Theme_Mode default (D9), DD3 link rule | Closed; see their sections |

### Platform target (D7)

minSdk 29 is the target. It is physically validated only on API 36, through the Motorola Edge 60 Fusion (Android 16). Other versions are untested (accepted risk). Raising minSdk to 33 is evaluated only if real incompatibilities appear, and FUGA never claims API 29 compatibility without a specific test (an emulator or device with API 29 to 33).

### Decisions that wait for evidence

| Decision | Design behavior until the evidence arrives |
|---|---|
| D10 (OPEN) | PROVISIONAL after PoC-4: keep `specialUse`; start the service only from the visible app or a notification action; no promise of automatic restart after a force-stop; keep the "Detection stopped" state, based on heartbeat age; defensive `onTimeout`. Not closed |
| D12 (OPEN) | PROVISIONAL after PoC-4: the Battery_Exemption stays voluntary, explained before it is requested, and never blocks use (not needed in the measured scenarios). Battery optimization (default) is distinguished from the explicit "Restricted" background setting, which is detected with `isBackgroundRestricted()` (not yet tested) and explained in neutral words. PoC-6 is verified in onboarding. Not closed |
| D17 (OPEN) | PROVISIONAL after PoC-7: Invitation channel at default importance, silent, no reliance on heads-up; service channel at minimum importance; expiry through `setTimeoutAfter` plus `deleteIntent`; FUGA truncates to 160 code points and uses `BigTextStyle`. Not closed |

### Open items

| Item | Status and design behavior |
|---|---|
| D2 validation | Open. PROVISIONAL values from PoC-1 and PoC-2 (tolerance 30 s, screen off ends the Session, normal Threshold 15 min with polling 10 s, range 5 to 120 min, Demo Threshold 15 s with polling 1 s); single device. They still depend on PoC-3 (battery) and PoC-4 (service survival) |
| D10 | Open. Provisional choices above; closing needs the owner's approval and unplugged evidence (PoC-3) |
| D12 | Open. Provisional choices above; PoC-6 verified in onboarding; `isBackgroundRestricted()` still to be tested |
| D17 | Open. Provisional choices above; lock screen, audible check, Do Not Disturb shade, cold start and reboot still unmeasured |
| Heartbeat staleness, Invitation expiry value and `reconcilePending` grace period | Injected parameters `[PENDING: implementation]`; staleness proposal 3 × polling interval, at least 30 s in normal mode |
| D7 physical validation | Only on API 36; raise to 33 only on real incompatibilities |
| DD reconfirmation | Reconfirm DD1 to DD7 after the critical PoCs |
| D20 if built | The 7-day view stays STRETCH; decided only if it is built |

### Design notes for requirements.md (not open decisions)

| Item | Status and design behavior |
|---|---|
| Glossary: `RuleBasedInsightProvider` versus `InsightEngine` | Minor. The glossary says the InsightEngine "generates Invitations from Templates" and the provider is "based on" it; the design has the engine decide and the provider compose. Suggest rewording |
| Template wording versus the collapsed notification (about 40 characters visible) | The current Templates start with the app and duration and place the Intention later. The design wants the Intention early in the body; the Template texts are not changed here and need review with the owner |
| 7.5 versus 7.11: leaving the options screen unanswered | Not defined. Design: the record stays pending and `reconcilePending` closes it as `ignored` after the expiry [PENDING: PoC-7] |
| 10.1 "when an Invitation ends" and the internal pending row | DD5 needs a pending row with null `response` and technical columns; Person-visible fields are exactly 10.1. Suggest allowing an internal pending state |
| DD2 and `NO_ACTIVE_INTENTION` | Under DD2 an Intention created mid-Session triggers no Invitation for that Session. Not stated in requirements |
| 16.6: what the 500 ms covers | 16.6 says the provider call; the design wraps `decide` (which contains it). Equivalent in practice; measured in PoC-2 and by a JVM unit test |
| Verified-rules file name | Resolved: `requirements.md` and this design both cite `docs/verified-rules.md` |
