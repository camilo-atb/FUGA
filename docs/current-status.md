# Current status (9 November 2026)

This document is the short, honest state of the project. Device results are written only when they were observed on the Motorola. Anything that depends on the phone is marked **requires device**.

## Last commit

- Before this document: `42561f1` "app: increment C - onboarding, real permission states, honest detection status, home notices" (pushed, `main` equal to `origin/main`).
- Increment D is the commit that adds this file (`git log -1 -- docs/current-status.md`).

## Increments

| Increment | State | Evidence |
|---|---|---|
| A. Domain | Done | `d1c26e3`; JVM tests |
| B. `:app` structure | Implemented and pushed (`fe60b63`, `5883f2a`) | Automated device check 8 Nov 2026 (`docs/validation/increment-b-device.md`). Manual TalkBack check pending |
| C. Onboarding, permissions, Home | Implemented and pushed (`42561f1`); APK installed on the Motorola | `docs/validation/increment-c-device.md`. Owner review done 9 Nov 2026 |
| D. Intentions | Implemented and JVM-tested without the device (9 Nov 2026) | This document; `tasks.md` "Visible increments" row D. **Requires device:** install and owner review |
| E to H | Not started | |

## Tests that pass (9 Nov 2026, owner's work PC, no device)

| Command | Result |
|---|---|
| `:domain:test` | 121 tests, 0 failures (11 new in D, including Property 20) |
| `:app:testDebugUnitTest` | 55 tests, 0 failures. 19 come from B and C; 36 are new in D: `RoomIntentionRepositoryTest` 12, `IntentionsControllerTest` 13, `IntentionsScreenTest` 11 (Room and Compose on Robolectric) |
| `:app:assembleDebug` | Builds |
| `:app:assembleDebugAndroidTest` | Compiles (instrumented tests not run) |
| `:app:lintDebug` | 0 errors; 2 warnings, both already present in C (`localeConfig` is API 33+, no app icon) |
| `.kiro/hooks/scripts/check-privacy.ps1` | OK |
| Merged debug manifest | Same permissions as C: `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS` and the Compose self-defined receiver permission. No INTERNET |

Robolectric runs the real Room code and Compose UI on the JVM. It is not a substitute for the device: SQLite version, real fonts, TalkBack and the system UI were not exercised.

## Tests pending

- **Requires device:** manual TalkBack check of B, C and D.
- **Requires device:** 200 % font-scale readability review (B, C and the new Intentions screen).
- **Requires device:** instrumented tests of C (`NavigationTest`). It still compiles and still expects `body_intentions` on the Intentions screen, which D keeps.
- **Requires device:** Increment D on the Motorola: create, archive, reactivate, delete, the 5-active limit, the 80-character limit, and persistence after closing the app from Recents and reopening it.
- **Requires device:** PoC-6 permission timings (task 5.1).
- **Requires device and NFC tags:** PoC-8 (task 1.6). Stays open until the tags are in hand.
- Not started (no device needed): `MigrationTestHelper` tests. Pointless until a second schema version exists (Increment E).

## Open decisions

- D2 (prolonged-session definition; provisional values), D10 (`specialUse` service), D12 (battery exemption) and D17 (notification discretion) stay open as the evidence stands. Increment D did not touch them.
- Other gates listed in `tasks.md` stay as they are: D7 physical validation, DD1 to DD7 reconfirmation, D20 only if built.
- **Point for the owner (raised by D, not changed):** `design.md` (Layers, DD4, Coroutines) says one `ViewModel` per screen with a `ViewModelProvider.Factory` and `viewModelScope`. Since Increment C, the code uses plain state holders kept in `AppContainer` (`OnboardingController`, and now `IntentionsController`) with a container scope. No `lifecycle-viewmodel` dependency exists. Behaviour is the same, but the code and the design disagree. Options:
  - (a) move the controllers into `ViewModel`s before E;
  - (b) amend DD4 to "plain state holders in the container".
  Not decided here; `design.md` was not edited.

## Known limitations

- Intentions cannot be edited yet (requirement 5.5, task 6.4). Edit is not in Increment D's scope.
- Associations: archive and delete call `IntentionAssociationCleaner`s inside the same Room transaction (a failure rolls everything back). The list is empty because no table references an Intention yet. The real Observed_App and Space cleaners come with E and F.
- Home hides the "No active Intention" card while the count has not been read yet (first frame or a read error), so it never claims there is none without knowing.
- The InsightEngine is not wired to the app yet, so "archived Intentions are excluded from the selection" (5.6) is guaranteed only by the stored `is_active` flag and the domain tests.
- Detection is still "Detection stopped" (no service; tasks 7.10 to 7.12 on HOLD). No `UsageEvents`, no notifications, no NFC.
- No app icon yet.
- The work PC has no emulator, so no instrumented test can run there.

## Final verification of Increment D (9 Nov 2026, work PC)

- Last full run, with `--rerun-tasks` and after the final string change: `RoomIntentionRepositoryTest`, `IntentionsScreenTest`, `StringParityTest` and the rest of `:app:testDebugUnitTest` are green.
- Lint: 0 errors and 2 warnings (both from C). The 4 `PluralsCandidate` warnings are suppressed with a comment: the number is always the fixed D19 maximum.
- The terminal output on the work PC was unreliable (PowerShell 5.1 with UTF-16 logs). Results were read from the Gradle XML reports, not from the console.

## How to resume at home (PC with Android Studio)

1. `git pull` on `main`.
2. Build and test: `.\gradlew.bat :domain:test :app:testDebugUnitTest :app:assembleDebug`. The first run downloads Room, KSP and Robolectric.
3. Connect the Motorola and install `app\build\outputs\apk\debug\app-debug.apk`.
4. Run the "Tasks that require the Motorola" list below, in this order: TalkBack, 200 %, instrumented C test (`:app:connectedDebugAndroidTest`), PoC-6, then Increment D on the device. Do PoC-8 only once the NFC tags are in hand.
5. Write `docs/validation/increment-d-device.md` with what was observed.
6. Decide the DD4 / `ViewModel` point, then start Increment E.

## Next recommended step

1. When the Motorola is connected: install the Increment D APK, run the device checks listed below, and write `docs/validation/increment-d-device.md`.
2. The owner reviews Increment D and decides the `ViewModel` point (DD4).
3. Then Increment E (Observed apps): `ObservedApp` entity with `preferredIntentionId` (FK SET NULL), the first Room Migration (1 to 2) with `MigrationTestHelper`, and the real Observed_App association cleaner.

## Tasks that require the Motorola

1. Manual TalkBack review (B, C, D).
2. 200 % font-scale readability review.
3. Instrumented test of C (`:app:connectedDebugAndroidTest`).
4. PoC-6 (permission timings).
5. PoC-8, only once the NFC tags are in hand.
6. Install Increment D and check it on the device, including persistence after closing from Recents.

## Tasks that can run without the device

- Increment E code with `FakeAppCatalog`, the Room Migration 1 to 2, `MigrationTestHelper` on Robolectric, and the Observed_App association cleaner.
- Intention edit (5.5) if the owner wants it before E.
- The `ViewModel` alignment (DD4), if the owner chooses option (a).
- JVM tests, lint, the privacy check and builds on the work PC (JDK 17 and command-line SDK, see `docs/build-environment.md`).
