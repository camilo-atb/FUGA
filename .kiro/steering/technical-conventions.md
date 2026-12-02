# FUGA technical conventions

## Stack
Kotlin, Jetpack Compose (Material 3), Room (SQLite), DataStore, UsageEvents, a foreground service (specialUse, pending PoC-4), NotificationManager, NFC/NDEF. minSdk 29 (D7, proposed). Reference device: Motorola Edge 60 Fusion, Android 16.
Approved addition (D33, owner, 1 Dec 2026): `androidx.core:core-splashscreen:1.2.0` for the splash (exception to "no new dependencies"). No other dependency is added.
No Flutter, Go, backend, HTTP client, analytics, Hilt (DD4 proposed), WorkManager or SQLCipher.

## Modules and layers (DD1, pending approval)
- `:domain` is pure Kotlin/JVM: no `android.*`, no `androidx.*`, no network, no `Random`, no default `Locale`, no direct clock access. It holds the InsightEngine, LimitsPolicy, SessionTracker, templates, validators and NfcTokenCodec.
- `:app` holds UI (Compose + ViewModels), data (Room, DataStore, repositories) and platform adapters behind interfaces (UsageEventsSource, Clock, NotificationPublisher, NfcSpaceManager, PermissionChecker, AppCatalog).
- Group by feature. Manual dependency injection through one AppContainer.

## Rules for code
- Values marked `[PENDING: ID]` in the specs are injected parameters, never hard-coded in domain code.
- All user-visible strings are in string resources (English default, Spanish). No string literals in UI or notification code.
- Never log package names, Intention text or Space names. Never persist raw usage events or events of non-observed apps.
- Store the SHA-256 of NFC tokens, never the token. NFC is not a security mechanism.
- The main manifest declares only the closed permission list of requirement 13.3. It must never declare INTERNET. Backups and device transfer are excluded.
- No secrets, API keys or tokens in the repository.
- The `/.kiro` directory is never ignored by `.gitignore`.

## Testing
- Domain: JUnit plus property-based tests (DD7, Kotest property proposed) for the properties in `design.md` (Properties 1 to 28), at least 100 iterations, with edge cases (duration equal to Threshold, quiet hours across midnight, zone changes, surrogate pairs).
- Data: Room tests with an in-memory database and migration tests (exported schemas, no destructive migration).
- UI: Compose semantics tests; manual TalkBack and 200 % font checks; notification checks with UI Automator.
- Device-only behavior (NFC, service survival, heads-up) is verified manually on the reference device and recorded, never assumed.

## Kiro hooks in this repository
- `domain-tests`: on save of Kotlin files under the domain module, runs `:domain:test` once the Gradle wrapper exists.
- `privacy-check`: on save of manifests, Gradle files or main sources, fails if the main build declares INTERNET or contains URLs or secret patterns. A future online variant must live in a separate source set (`src/online`) and is excluded by path.
