# :domain public API (task 2.1, 2.2 parts, 4.x)

Pure Kotlin/JVM module `:domain`, package root `app.fuga.domain`. No `android.*`, `androidx.*`, network, `Random`,
default `Locale` or direct clock access (checked by `ArchitectureTest`). `:app` does not depend on it yet.
Status marks: IMPLEMENTED (code and tests), NOT IMPLEMENTED (listed at the end).

Values from D2 are PROVISIONAL (D2 open). D10, D12 and D17 stay open: nothing here hard-codes a service type, a battery
exemption or a notification importance.

## model

| Name | Notes |
|---|---|
| `Language { EN, ES }`, `LanguageSetting { SYSTEM, EN, ES }`, `ThemeMode { SYSTEM, LIGHT, DARK }` | enums |
| `interface Clock { nowWallMs(); elapsedRealtimeMs(); zone(): ZoneId }` | implemented in `:app`. Wall clock = Session boundaries, local dates, quiet hours. Monotonic = tick scheduling only |
| `UsageSignal(atMs, kind: SignalKind, appId: String?, className: String?)` + factories `foreground/background/stopped/screenInteractive/screenNonInteractive` | `appId == null` on FOREGROUND means "another package". `toString` is redacted |
| `SignalKind { FOREGROUND, BACKGROUND, STOPPED, SCREEN_INTERACTIVE, SCREEN_NON_INTERACTIVE }` | other platform event types never reach the domain |
| `DomainDefaults` | the only place with starting numbers. D2 ones are named `PROVISIONAL_*` |
| `SessionPolicy(toleranceMs = 30_000)` | PROVISIONAL, D2 open |
| `ThresholdConfig(defaultMinutes = 15, minMinutes = 5, maxMinutes = 120, demoThresholdSeconds = 15)` | PROVISIONAL, D2 open; demo value must lie outside the normal range |
| `PollingConfig(intervalMs, slowIntervalMs = null, minWaitMs = 0)`, `provisionalNormal()` (10 s), `provisionalDemo()` (1 s) | slow interval and min wait are `[PENDING: PoC-3, PoC-4]` |
| `LimitRanges`, `LimitRules(laterPauseMinutes = 60, rejectionsBeforeSpacing = 3)`, `TextRules` | D18, D19 (closed) as injectable parameters |
| `LimitsSettings(dailyCap = 3, quietStart = 22:00, quietEnd = 08:00, pauseMinutes = 60)` + `LimitsSettings.validate(proposed, ranges): SettingsValidation` | `Accepted(settings)` / `Rejected(problems)`; never clamps |
| `LimitsState(dailyCount, dailyDateKey, consecutiveRejections, rejectionsDateKey, pausedUntilMs, lastOfferedIntentionId)` | projection of the Room row |
| `SessionFacts`, `IntentionRef`, `DecisionInput`, `VerifiableFacts`, `SkipReason`, `SelectionSource`, `InvitationAction`, `UserResponse`, `InvitationContent`, `Decision.Invite/Skip` | exactly the design "Domain Contract" shapes |
| `Hex.encode(bytes)` | lowercase hex without `String.format` |

## session

```kotlin
class SessionTracker(val policy: SessionPolicy = SessionPolicy()) {
    fun initialState(): TrackerState
    fun apply(state: TrackerState, signals: List<UsageSignal>): TrackerStep          // TrackerStep(state, closed: List<ClosedSession>)
    fun settle(state: TrackerState, nowMs: Long): TrackerStep                        // materializes tolerance expiry
    fun openSessions(state: TrackerState, nowMs: Long): List<SessionSnapshot>        // ordered by appId; excludes expired-in-tolerance
}
data class TrackerState(sessions: Map<String, OpenSession>, lastEventMs: Long?)
data class OpenSession(appId, startedAtMs, lastActiveMs, inTolerance)
data class ClosedSession(appId, startedAtMs, endedAtMs)       // durationMs
data class SessionSnapshot(appId, startedAtMs, durationMs, inTolerance)   // durationSeconds
```

Rules: leave = `BACKGROUND`/`STOPPED` of the app or `FOREGROUND` of another package (forced close included);
gap = return timestamp - leave timestamp; gap <= tolerance continues (exactly the tolerance continues); gap > tolerance
closes at the leave timestamp; `SCREEN_NON_INTERACTIVE` closes every Session at once (at the leave timestamp if it was
in tolerance); `SCREEN_INTERACTIVE` opens nothing; signals older than `lastEventMs` are ignored; every transition is
idempotent. Duration from event timestamps only. The caller must pass signals ordered by `atMs` (stable tie-break by
arrival) and apply the WHOLE batch before evaluating any Session.

Usage per tick (loop in `:app`):

```kotlin
val kept = Cursor.dedupAtCursor(cursor, signals)           // 1. boundary duplicate
val step = tracker.apply(state, kept)                      // 2. whole batch first
cursor = Cursor.advanceToLatest(cursor, kept); store.save(cursor)   // 3. every tick
val sessions = tracker.openSessions(step.state, nowWallMs) // 4. then evaluate each (DD2: once per Session)
```

```kotlin
@JvmInline value class EventKey(val digest: String)       // SHA-256 of (timeStamp, eventType, package, class); no names are stored
data class CursorState(cursorMs: Long, keysAtCursor: Set<EventKey>)
interface CursorStore { fun load(): CursorState?; fun save(state: CursorState) }   // implemented in :app
object Cursor {
    fun dedupAtCursor(cursor: CursorState, events: List<UsageSignal>): List<UsageSignal>
    fun advance(cursor: CursorState, kept: List<UsageSignal>, newCursorMs: Long): CursorState
    fun advanceToLatest(cursor: CursorState, kept: List<UsageSignal>): CursorState
}
class TickScheduler(val config: PollingConfig) {
    fun nextDelayMs(lastTickStartedElapsedMs: Long, nowElapsedMs: Long, observedAppInForeground: Boolean): Long   // monotonic, never sleeps
}
```

## limits

```kotlin
class LimitsPolicy(rules: LimitRules = LimitRules()) {
    fun effective(state, nowMs, zone): LimitsState
    fun firstBlock(state, settings, nowMs, zone, sessionAlreadyInvited): SkipReason?   // PAUSE_ACTIVE, QUIET_HOURS, DAILY_CAP, REJECTION_SPACING, ALREADY_INVITED_IN_SESSION
    fun onDecision(state, offeredIntentionId, nowMs, zone): LimitsState
    fun onResponse(state, response: UserResponse, nowMs, zone, settings): LimitsState
    fun pause(state, kind: PauseKind /* PERSON_CHOSEN | END_OF_DAY */, nowMs, zone, settings): LimitsState
    fun cancelPause(state): LimitsState
    fun isQuietHours(settings, nowMs, zone): Boolean
    fun dateKey(nowMs, zone): String      // ISO local date
}
object QuietHours { fun contains(start, end, t): Boolean; fun lengthSeconds(start, end): Long }
```

Fail-closed for settings that never pass `validate` (cap < 1 blocks; start == end counts as all day).

## engine

```kotlin
interface InsightEngine { fun decide(input: DecisionInput): Decision }
class DefaultInsightEngine(limits: LimitsPolicy, provider: InsightProvider) : InsightEngine
interface InsightProvider { fun compose(facts, selected: IntentionRef, source: SelectionSource, language: Language): InvitationContent }
class RuleBasedInsightProvider(renderer: TemplateRenderer) : InsightProvider
object IntentionSelector { fun select(intentions, preferredId, lastOfferedId): Selection? }
object InvitationOptions { fun select(intentions, offeredId, max): List<IntentionRef> }   // max 3 (D19), offered first
```

`VerifiableFacts.thresholdMinutes` is `thresholdSeconds / 60` rounded down (0 for the 15 s Demo Threshold). `DecisionInput.demo`
changes no rule. The 500 ms time-out around `decide` and provider errors are the caller's job (`InvitationCoordinator`).

## templates

```kotlin
interface TemplateSource { fun load(language: Language): Map<String, String> }
class ClasspathTemplateSource(classLoader = ...) : TemplateSource   // templates/templates_en.properties, templates_es.properties (UTF-8)
class TemplateCatalog(source: TemplateSource)    // throws TemplateCatalogException on missing/empty key, key-set or placeholder mismatch
class TemplateRenderer(catalog, rules: TextRules = TextRules()) { fun render(templateId, language, appName, minutes, intentionText): RenderedTemplate }
object ForbiddenTerms { fun find(language, set: ForbiddenSet, text): List<String>; fun terms(...); fun normalize(text) }   // NEUTRALITY, INVITATION_TONE
```

Template ids: `go_back_rotation` (`.zero`, `.one`, `.other`), `linked_intention`. Body limit 160 code points, only the
Intention is truncated (`...` mark U+2026). App label limit 40 code points plus the mark.

## validation, nfc

```kotlin
object TextValidator { fun validate(raw, maxCodePoints): TextValidation }        // Valid(trimmed) | Invalid(EMPTY | TOO_LONG)
class IntentionValidator(rules) { validate(raw); canActivate(currentActiveCount) }   // 80 code points, 5 active
class SpaceNameValidator(rules) { validate(raw) }                                    // 50 visible characters (graphemes, D19-N2); visibleLength(raw)
class ThresholdValidator(config) { isValidNormalMinutes(m); effectiveThresholdSeconds(personMinutes, demoMode) }
class NfcTokenCodec(random: RandomBytes, mimeType) { generate(); hash(v); hashHex(v); matches(v, storedHash); buildRecord(v); parseRecord(bytes): NdefParse }
class ArrivalLinker(windowMinutes = 60) { fun link(arrivalAtMs, spaceIntentionId, candidates: List<LinkCandidate>): Long? }
```

## Not implemented in :domain (by design or later)

- `UsageEventsSource`, `NotificationPublisher`, `NfcSpaceManager`, Room, DataStore, `MonitorLoop`, `InvitationCoordinator`, 500 ms time-out: `:app`.
- `HomeStateReducer`, retention policy (Property 17), History presentation (18, 23), association rules (20, 24), Local_Day
  record keys for Property 21 beyond `LimitsPolicy`: later tasks. Properties 15-25 other than listed in the test report are not covered here.
- Notification importance/channel (D17), service type (D10), battery exemption (D12): `:app`, open.
- `KEYGUARD_*` signals: not part of the tracker (unmeasured, D2-N1).

## Tests (`domain/src/test`)

88 tests, all green on two consecutive runs (random seeds; Kotest prints the seed on failure). Property tests run 200
iterations and carry `Feature: fuga-mvp, Property n` and `Validates` comments.

| Property | Test |
|---|---|
| 1, 2, 3, 4, 10, 11, 25 | `engine/EnginePropertiesTest` |
| 5, 6 | `engine/PipelineSimulationTest` |
| 7, 8, 9, 12 (+ zone change, supports 21) | `limits/LimitsPropertiesTest` |
| 13 (+ 19 as a bonus) | `templates/TemplateTest`, `validation/ValidatorsTest` |
| 14, 27 | `session/TrackerPropertiesTest` |
| 26 | `session/CursorTest` |
| 16 (bonus) | `nfc/NfcTest` |

Not covered here: Properties 15, 17, 18, 20, 21 (only the zone part), 22 (only example tests), 23, 24 (need `:app` data or
association code that does not exist yet).
