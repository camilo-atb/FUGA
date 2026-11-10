# Current status (9 November 2026, evening)

This document is the short, honest state of the project. Device results are written only when they were observed on the Motorola. Anything that depends on the phone and was not observed is marked **requires device** or **needs the owner**.

## Last commit

- HEAD during today's device session: `1e33bab` (Increment D). No product code was changed during the device session.

## Increments

| Increment | State | Evidence |
|---|---|---|
| A. Domain | Done | `d1c26e3`; JVM tests |
| B. `:app` structure | Implemented and pushed. Device re-checked 9 Nov 2026: navigation, theme, language, 200 % font, rotation pass. TalkBack was enabled and bound, but focus movement and spoken output are NOT verified by automation. **Not fully validated** until the owner's TalkBack and legibility check | `docs/validation/increment-b-device.md` (section "9 Nov 2026 re-check") |
| C. Onboarding, permissions, Home | Implemented and pushed. Device re-checked 9 Nov 2026: full onboarding, skip, resume at the first unanswered step, real permission states, Detection stopped (never Active), No active intention, links to system settings: pass. Open low issue: one unexplained "restricted background" observation after `pm clear` (not reproduced). TalkBack spoken output and onboarding at 200 % pending | `docs/validation/increment-c-device.md` (section "9 Nov 2026 re-check") |
| D. Intentions | Device-validated 9 Nov 2026: create, empty rejected, 81 refused / 80 accepted, 5 active and sixth refused, archive, reactivate refused at 5 / allowed at 4, delete cancel and confirm, persistence after a real Recents swipe: pass. 200 % list: pass (delete dialog at 200 % not verified). Emoji input on the device not verified (domain tests cover surrogate pairs). TalkBack spoken output pending. Intention EDIT (5.5) is a separate PENDING task, not part of Increment D | `docs/validation/increment-d-device.md` |
| E to H | **E not started** (owner's rule: start only after this report and the owner's review). F to H not started | |

Instrumented `NavigationTest`: 2/2 passed on the device (9 Nov 2026).

## Tests that passed today (9 Nov 2026, owner's work PC)

| Command | Result |
|---|---|
| `:domain:test` | 121 tests, 0 failures |
| `:app:testDebugUnitTest` | 55 tests, 0 failures |
| `:app:assembleDebug` | Builds |
| `.kiro/hooks/scripts/check-privacy.ps1` | OK |
| Merged debug manifest | Permissions `PACKAGE_USAGE_STATS` and `POST_NOTIFICATIONS` only (plus the Compose self-defined receiver permission). No INTERNET |

Robolectric runs the real Room code and Compose UI on the JVM. It is not a substitute for the device.

## Device results (Motorola edge 60 fusion, Android 16, 9 Nov 2026)

- B, C, D checks and the instrumented test: see the table above and the three sheets.
- Observed by automation only: `uiautomator` dumps, `adb input`, `appops`, `pm`. Real TalkBack speech cannot be heard by the automation.

## PoC-6 (permissions): executed in part, provisional

Sheet: `poc/results/poc-6-permissions.md`. Real FUGA app, no Monitor_Service. No decision is closed.

- Timings are upper bounds of about 2.3 s (the `uiautomator dump` itself takes about 2.2 s); about 3.2 s at most including a cold start.
- Revoking POST_NOTIFICATIONS kills the process (foreground and background). Revoking usage access does not.
- No periodic refresh in the foreground: state is read on resume (and after the notification dialog returns).
- The system notification dialog is not shown after the second denial; FUGA shows the same "declined or could not be completed" message with a settings button.
- Not measured: revocation with the service active (60 s and 5 s targets), unplugged device, Doze, swiped task, direct battery exemption dialog in FUGA. These need the Monitor_Service.
- Requirement 3.4 was amended (process-termination sentence only) and keeps the 60 s and 5 s targets as `[PENDING: PoC-6]` for the service case.

## What still needs the owner

- Spoken TalkBack output in B, C and D (steps are in the B and D sheets).
- Subjective legibility in light and dark, at normal font and 200 %.
- Emoji or combining-accent input in the Intention field, to confirm the 80-character counter.
- Onboarding at 200 % font (not walked) and the delete dialog at 200 %.
- If a "restricted background" notice ever shows on a normal install: Ajustes > Apps > FUGA > Batería.

## Device restoration

All original settings were verified equal at the end of the session: locale, theme, font scale, rotation, accessibility, permissions, battery whitelist, NFC off, lock untouched (full tables in the Increment D and PoC-6 sheets).

Side effects:
- TalkBack was enabled and disabled once.
- The Android Accessibility Suite notification dialog was answered "No permitir".
- The owner removed the screen lock and must set it again himself.

FUGA was left installed with its data cleared, so the owner sees onboarding.

## Pending

- **PoC-8 (task 1.6):** pending. The owner chose to run it in a later session with the NFC tags in hand.
- PoC-3 (battery) and PoC-5 (reboot) are not executed.
- `MigrationTestHelper` tests: pointless until a second schema version exists (Increment E).

## Open decisions

- D2 (prolonged-session definition; provisional values), D10 (`specialUse` service), D12 (battery exemption) and D17 (notification discretion) stay open as the evidence stands. PoC-6 data say nothing about reliability, only about detection of the exemption state.
- Other gates listed in `tasks.md` stay as they are: D7 physical validation, DD1 to DD7 reconfirmation, D20 only if built.
- **DD4 decided (9 Nov 2026): option (b) approved.** The owner approved amending DD4: `AppContainer` plus plain controllers (state holders) with a container scope; a `ViewModel` per screen is not mandatory. `design.md`, `decisions.md` and `tasks.md` were aligned; no code changed.

## Known limitations

- Intentions cannot be edited yet (requirement 5.5, task 6.4). Edit is not in Increment D's scope.
- Associations: archive and delete call `IntentionAssociationCleaner`s inside the same Room transaction. The list is empty because no table references an Intention yet. The real Observed_App and Space cleaners come with E and F.
- Home hides the "No active Intention" card while the count has not been read yet, so it never claims there is none without knowing.
- The InsightEngine is not wired to the app yet, so "archived Intentions are excluded from the selection" (5.6) is guaranteed only by the stored `is_active` flag and the domain tests.
- Detection is still "Detection stopped" (no service; tasks 7.10 to 7.12 on HOLD). No `UsageEvents`, no notifications, no NFC.
- Bottom-bar labels ignore font scale above 1.0 (B follow-up; the owner may prefer shorter labels).
- No app icon yet.
- The work PC has no emulator; instrumented tests run only on the Motorola.

## How to resume

1. `git pull` on `main`.
2. Build and test: `.\gradlew.bat :domain:test :app:testDebugUnitTest :app:assembleDebug`.
3. Owner review of today's report and sheets, including the TalkBack checks.
4. Then Increment E (Observed apps): `ObservedApp` entity with `preferredIntentionId` (FK SET NULL), the first Room Migration (1 to 2) with `MigrationTestHelper`, and the real Observed_App association cleaner.
5. Run PoC-8 in its own session once the tags are in hand.

## Next step

Owner review of this report, then Increment E. Nothing from E is started.
