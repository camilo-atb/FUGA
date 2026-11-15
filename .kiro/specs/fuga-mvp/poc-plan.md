# FUGA Proof-of-Concept Plan

## 1. Purpose, rules and template

**Purpose.** Obtain evidence on the real device to close or adjust the open decisions and the values marked `[PENDING: PoC-n]` in `requirements.md`. Decision IDs (D1 to D25) are detailed in `decisions.md`.

**Global status (8 November 2026): PoC-1 and PoC-2 were executed on 7 November 2026, and PoC-4 and PoC-7 on 8 November 2026. Their results are PROVISIONAL (single reference device) and close no decision. PoC-8 was executed on 14 November 2026 with the disposable probe (provisional, single device, phone case on; D15 and H12 evidence recorded, nothing closed). Every other PoC is "Pending: not executed".**

**Critical and non-blocking PoCs.**
- **Critical set: PoC-1, PoC-2, PoC-4, PoC-7 and PoC-8.** These gate the design and implementation decisions D2 (formal definition of a prolonged session), D10 (`specialUse` service), D17 (notification discretion) and the closed-app NFC behavior (H12). Only tasks that truly depend on a critical PoC may say "Blocked by PoC-n".
- **Non-blocking set: PoC-3, PoC-5, PoC-6, PoC-9, PoC-10 and PoC-11.** They are verified during the related implementation task, each with a documented fallback. Their measurements are folded into the related task. They never block design or implementation.

**Rules.**
1. PoC code is disposable. It lives in a branch or a separate project and is not reused in the app without review. The one exception is the neutral observed app: the own `:demo-feed` module (D24, Demo infrastructure) is built in the PoC base project (task 1.1) and kept, so that the PoCs and the demo video use the same observed app. Repository setup (including the date of the first commit) is handled in the repository tasks of `tasks.md`, not in this plan.
2. All PoCs run on the Motorola Edge 60 Fusion with Android 16 (D8). Wherever a PoC says "test observed app", it means the `:demo-feed` app. No third-party app is observed in any PoC that may be filmed.
3. Every run records: date, build version, battery state (percentage, charging or not) and the relevant manufacturer settings (per-app battery optimization, adaptive battery, power saving).
4. No results are invented. A value that was not measured is written "not measured".
5. The success and failure criteria in this document are **proposals, to be approved**. Numeric acceptance thresholds are not decided and are set after measuring. The one exception is the D2 initial targets (section 1.1), which PoC-1 and PoC-2 use as the values to validate. They are targets, not measured facts.
6. PoCs do not log third-party package names, Intention texts or usage data outside the test (13.7). Measurement logs stay on the development machine and are discarded at the end.
7. Efforts and dates are **estimates, not verified**.
8. Screenshots and screen recordings made during PoCs are working evidence. See the "Demo recording checklist" in section 5 before reusing any of them.

**Order and dates (estimate, not verified).** Written on 7 November 2026 and updated on 8 November 2026. Critical PoCs run 7 to 11 November (PoC-1, PoC-2, PoC-4 and PoC-7 are executed; PoC-8 needs the NFC tags). They depend on the owner actions in section 1.2. The decision gate is 11 November. Non-blocking PoCs are verified during implementation (12 to 26 November). See section 3.

**Result record template** (one per run):

| Field | Content |
|---|---|
| Date | |
| Build version | |
| Device and Android version | |
| Conditions (battery, charging, screen, manufacturer settings) | |
| Measurements | |
| Observed result | |
| Conclusion | |
| Decisions affected | |
| Attached evidence (screenshots, dumps, notes) | |

### 1.1 D2 initial targets (values to validate)

PoC-1 and PoC-2 validate these values from D2 (`decisions.md`, section 4.2). They are initial targets, not measured facts. A PoC may confirm or adjust them; it does not assume them.

| Element | Initial target |
|---|---|
| Session | Continuous use of the same Observed_App |
| Default normal Threshold | 15 minutes |
| Configurable range | 5 to 120 minutes |
| Interruption tolerance | 30 seconds (leaving the app and returning within 30 s does not end the Session) |
| Screen off | Ends the Session. No tolerance applies |
| Demo_Mode Threshold | 15 seconds, separate from the normal values and valid only in Demo_Mode |

### 1.2 PoC environment (observed on 7 November 2026)

Facts observed on the development machine. They are observed, not guaranteed.

- Android Studio is installed (product-info version AI-261.23567.138.2611.15646644) at `C:\Program Files\Android\Android Studio`. Its bundled JBR is OpenJDK 21.0.10, at `...\jbr`.
- The Android SDK is at `%LOCALAPPDATA%\Android\Sdk` with platforms android-34, android-35, android-36 and android-36.1; build-tools 35.0.0, 36.0.0, 36.1.0 and 37.0.0; cmdline-tools, emulator, ndk, cmake and platform-tools (adb 37.0.0).
- `java` is not on PATH. `JAVA_HOME` and `ANDROID_HOME` are not set. `adb` is not on PATH, so use the SDK platform-tools path. The hook script `run-domain-tests.ps1` falls back to Android Studio's JBR when `JAVA_HOME` is unset.
- `adb devices` lists no device at this time. The Motorola Edge 60 Fusion still needs USB debugging enabled and the computer authorized.
- NFC tags in hand are not inventoried yet.
- No Gradle project exists yet. The wrapper is generated by task 1.1.

**Update, 8 November 2026.** The device is connected and authorized. A Gradle project exists (AGP 9.1.1, Gradle 9.3.1; see `docs/build-environment.md`). The NFC tags arrive on 9 November 2026. The observations above are as of 7 November and are kept as historical.

**Owner actions before the critical PoCs can run (as of 7 November; the first is now done).**
1. Enable USB debugging on the Motorola Edge 60 Fusion and authorize the computer.
2. Inventory the NFC tags in hand and record the type and capacity of each (needed by PoC-8).

---

## 2. PoCs

### Critical PoCs (gate the decision on 11 November)

### PoC-1: `UsageEvents` and Session reconstruction

- **Class.** Critical.
- **Objective.** Determine which `queryEvents` events are needed to reconstruct a Session and which edge cases can be resolved.
- **Validates.** V6, H11.
- **Affected requirements and decisions.** 4.2, 4.3, 4.10, 13.5, 13.6, CL1 to CL3, D2, D20 (STRETCH; data depth only).
- **Values to validate (D2 initial targets, section 1.1).** Session definition (continuous use of the same Observed_App); default Threshold 15 minutes; range 5 to 120 minutes; interruption tolerance 30 seconds; screen off ends the Session; Demo_Mode Threshold 15 seconds.
- **Procedure.**
  1. Create a disposable project that requests the Usage_Permission (usage access) and reads `queryEvents` in memory, without persisting or logging package names.
  2. Record the event types received (`ACTIVITY_RESUMED`, `ACTIVITY_PAUSED`, `SCREEN_INTERACTIVE`, `SCREEN_NON_INTERACTIVE`, `KEYGUARD_SHOWN`, `KEYGUARD_HIDDEN` and any other) with their timestamps, using only the `:demo-feed` app as the observed app.
  3. Scenarios, each repeated at least 3 times: 5 minutes of continuous use in one app; switching between two observed apps; switching to a non-observed app and back; screen off and on with lock; incoming call in the middle of a Session; app sent to the background and returned; restart of the reading service. Add these D2-specific scenarios: leaving the observed app and returning after less than 30 seconds, at about 30 seconds, and after more than 30 seconds, to check whether the 30-second tolerance can be applied from the events; turning the screen off with the observed app in the foreground and turning it on again, to check that the events let the engine end the Session at screen off; continuous use long enough to cross the 15-minute default Threshold, and a short run against the 15-second Demo Threshold.
  4. Reconstruct the expected Session by hand from an external stopwatch and compare it with the reconstructed one, applying the D2 targets (30-second tolerance, screen off ends the Session).
  5. Query with the widest possible time range to estimate the event retention depth (H11).
  6. Check that events from non-observed apps are discarded in memory and never stored.
- **Metrics.** Difference between expected and reconstructed duration (seconds); events present or absent per scenario; maximum observable retention (hours or days); time cost of each query.
- **Success criterion (proposal, to be approved).** Every scenario produces a consistent, explainable reconstruction, and the D2 targets for tolerance and screen off can be applied from the delivered events. The duration error is set after measuring.
- **Failure criterion.** A frequent scenario (app switch, screen off) cannot be reconstructed without ambiguity, or the 30-second tolerance or the screen-off rule cannot be applied from the events.
- **Impact if it fails and fallback.** **Blocking product risk.** `queryEvents` does not reconstruct Sessions reliably: fall back to coarser detection (accumulated foreground time per window) and reframe the demo. D2 closes with the less precise rules, and the tolerance and screen-off targets are revised with the owner's approval.
- **Estimated effort (estimate, not verified).** 0.5 to 1 day.
- **Result.** Executed on 2026-11-07, see "Results" below. Not executed: lock-screen cases, real calls, other devices.

#### Results (PoC-1, executed 2026-11-07, provisional, D2 stays open)

Full sheet: `poc/results/poc-1-usage-events.md`. Reference device, Android 16, screen lock removed, only `:demo-feed` observed.
- Delivered event types: `ACTIVITY_RESUMED/PAUSED/STOPPED`, `SCREEN_INTERACTIVE/NON_INTERACTIVE`, `STANDBY_BUCKET_CHANGED`, `NOTIFICATION_SEEN/INTERRUPTION`, `FOREGROUND_SERVICE_START/STOP`, `USER_INTERACTION`. `KEYGUARD_*` not delivered (no lock; not measured with a lock).
- Reconstruction vs scripted ground truth: 51 sessions, duration error median 30 ms, p95 200 ms, max 204 ms. Tolerance applied from timestamps: gaps of 10, 25 and 28 s continued (3/3 each); 30.2, 32, 35 and 45 s split (3/3 each). Screen off ends the Session (PAUSED of the app arrives about 0.5 s after the screen-off event).
- Shade and quick settings produce no leave event; recents and dialer UI do. A real incoming call cannot be simulated with adb: not measured.
- Force-stopping the Observed_App produces `ACTIVITY_STOPPED` without `ACTIVITY_PAUSED` (5/5), so a tracker needs an extra leave rule.
- Reader restart (clean stop and process kill, 5 each): no loss for Observed_App or screen events; exactly one boundary duplicate per resume; the cursor persisted across `am force-stop`.
- Retention: oldest event returned 229.85 h (9.6 days); nothing older than 10 days. Single device.

### PoC-2: detection latency

- **Class.** Critical.
- **Objective.** Measure the time between the moment a Threshold is met and the moment the engine registers it, with different polling intervals, and determine explicitly whether a polling interval compatible with the 15-second Demo Threshold exists. Also cover two timings that no other critical PoC covers (folded in from the former PoC-10): the Invitation-record write and the provider call.
- **Validates.** V6.
- **Affected requirements and decisions.** 4.3, 4.9, 10.1, 11.1, 16.6, D2.
- **Procedure.**
  1. On top of PoC-1, set a reduced Threshold (for example 2 minutes) and record the expected fulfillment timestamp with an external stopwatch. Also run with the 15-second Demo Threshold and, for the normal values, with the 15-minute default Threshold (a single reference run, since the latency does not depend on the Threshold value).
  2. For each candidate polling interval (for example 1, 2, 5, 10, 15, 30 and 60 s; estimate, values to be adjusted), repeat 10 measurements. Include intervals well below 15 s, because a 15-second Threshold needs them.
  3. Record the timestamp at which the engine marks the Session as prolonged and the timestamp at which a test notification is published.
  4. Repeat with the screen on and the app in the foreground, and with the screen off and turned on at the end.
  5. Time a simple write to a test Room database (target 500 ms in 10.1).
  6. Time a stub provider equivalent to `RuleBasedInsightProvider` (target 500 ms in 16.6). The definitive check is a JVM unit test in the implementation tasks.
  7. **Demo Threshold feasibility.** With the 15-second Demo Threshold, determine the largest polling interval at which the latency stays small relative to 15 seconds (so that the Invitation still arrives during the Session in the demo), and note the battery and CPU cost qualitatively (PoC-3 measures cost later). Record whether such an interval exists. If none does, record the smallest Demo Threshold that works with the viable interval.
  8. Check that, at the viable interval, a 30-second tolerance and a screen-off end of the Session are detected within a delay that does not change the outcome (D2 targets).
- **Values to validate (D2 initial targets, section 1.1).** Default Threshold 15 minutes; tolerance 30 seconds; screen off ends the Session; Demo_Mode Threshold 15 seconds.
- **Metrics.** Latency = engine registration time minus fulfillment time (mean, minimum, maximum and 90th percentile); latency to the notification; write time (ms); stub provider time (ms).
- **Success criterion (proposal, to be approved).** Maximum acceptable latency set after the measurement, not before. No value is invented. The 500 ms targets are confirmed or replaced by measured values.
- **Failure criterion.** The latency at the viable interval exceeds what keeps the demo or the meaning of "during the session" credible, or no polling interval compatible with the 15-second Demo Threshold exists.
- **Impact if it fails and fallback.** If no interval fits the 15-second Demo Threshold, raise the Demo Threshold to a value the viable interval supports. Raise the default Threshold and explain the latency in the demo if the latency also affects normal values. If the required interval is costly, see PoC-3. If a 500 ms target fails, replace it by the measured value (requirements review).
- **Estimated effort (estimate, not verified).** 0.5 day.
- **Result.** Executed in part on 2026-11-07, see "Results" below. Room write and provider call: not measured (not built).

#### Results (PoC-2, executed 2026-11-07, provisional, D2 stays open)

Full sheet: `poc/results/poc-2-latency.md`. Screen on, AC powered, battery 79 to 80 %, Doze ACTIVE.
- Threshold 15 s, latency (ms) median / max by interval: 250: 131 / 242; 1 000: 348 / 977; 2 000: 1 459 / 1 793; 5 000: 1 842 / 4 679; 10 000: 5 517 / 9 747; 15 000: 10 170 / 14 495; 30 000: 13 458 / 26 064 (n = 7); 60 000: 39 534 / 59 740 (n = 5). n = 10 otherwise. Latency is bounded by the interval; median is about half of it.
- Threshold 60 s surrogate: 1 000: 594 / 913; 5 000: 2 476 / 4 600; 10 000: 4 742 / 5 292 (n = 5 each).
- Real 15-minute Threshold: one run, detected 4 091 ms late at a 5 000 ms interval (n = 1).
- Screen off 90 s: the foreground service kept its cadence (gaps 997 to 1 004 ms at 1 s; 4 997 to 5 003 ms at 5 s). Race with screen off 1 s before the Threshold: 0 false detections in 15 reps.
- Demo Threshold feasibility: a viable interval exists (1 000 ms, max latency 977 ms; 2 000 ms also fits). Provisional recommendation: Demo 1 000 ms, normal 10 000 ms (pending PoC-3 and PoC-4).
- Query cost median 5 to 12 ms. Not measured: Room write, provider call, battery cost, unplugged device, wall-clock jump.

### PoC-4: `specialUse` foreground service

- **Class.** Critical.
- **Objective.** Check that the `specialUse` service starts, is declared correctly and survives.
- **Validates.** V1, V2, V4, H4, H5.
- **Affected requirements and decisions.** 4.1, 4.12, 15.3, CL7, D10, D12.
- **Procedure.**
  1. Declare in the manifest `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, the `specialUse` type and the explanation property.
  2. Start the service with a persistent notification of minimum importance.
  3. Scenarios, 2 repetitions each: screen off for 30 minutes; screen off with the phone stationary for several hours (Doze); app swiped out of recents; Motorola battery optimization at its default setting; with the exemption granted; with power saving on.
  4. Record with a periodic in-memory mark (or on the development machine, with no usage data) whether the service is still alive and when it stopped.
  5. Check that, after termination, the "detection stopped" state is detectable when the app is opened (4.12).
  6. Note the Motorola manufacturer settings in force in each scenario (this absorbs the device checks of the former PoC-10).
  7. **Restore-original-value rule.** Before changing an app-op or any system setting (for example `RUN_ANY_IN_BACKGROUND`, standby bucket, battery whitelist, Doze), read and record its ORIGINAL value. Restore exactly that value (in a `finally` block or equivalent), not a generic one such as `default`, and verify the restore afterwards. On the reference device the original `RUN_ANY_IN_BACKGROUND` value was `allow`; restoring `default` left the app restricted and invalidated runs (see the PoC-4 sheet, Incidents).
- **Metrics.** Survival time per scenario; cause of termination when the system reports it; whether the app can detect the state.
- **Success criterion (proposal, to be approved).** The service survives the demo scenarios with the exemption. Without the exemption, the behavior is documented.
- **Failure criterion.** The service is terminated in the demo scenarios even with the exemption.
- **Impact if it fails and fallback.** Continuous detection is not promised; "detection stopped" is shown; the demo is done with the battery exemption and a charged device; the behavior is documented in the device setup guide.
- **Estimated effort (estimate, not verified).** 0.5 to 1 day, with waiting time (the Doze scenario can run overnight).
- **Result.** Executed on 2026-11-08, see "Results" below. Provisional; D10 and D12 stay open. Not executed: reboot (owner's choice, PoC-5), power saving on, lock screen, unplugged phone, multi-hour Doze (all runs had the USB cable connected).

#### Results (PoC-4, executed 2026-11-08, provisional, D10 and D12 stay open)

Full sheet: `poc/results/poc-4-service-survival.md`. Probe `poc/service-probe` (uninstalled afterwards), reference device, Android 16, AC powered over USB in every run (suspended time 0), no screen lock.
- `specialUse` FGS started from the visible activity kept a continuous 1 s heartbeat (max gap 1 004 ms) and 10 s polling: screen on, home, observed app in front, screen off up to 25.6 min contiguous (B3, natural Doze IDLE), forced deep (491 s) and light (365 s) Doze, buckets rare and restricted (90 s), 3 swipes from recents with and 3 without the exemption (`onTaskRemoved` only). No `onTimeout`.
- Background restriction (`RUN_ANY_IN_BACKGROUND` not `allow`): running service frozen and stopped within about 1 min; background start refused; `startForeground()` refused by the system without an exception in the app.
- Start paths: background broadcast refused (`ForegroundServiceStartNotAllowedException`) even with `allow`; notification action allowed and stayed foreground (with `allow`).
- `START_STICKY`: restart after kill -9 in 1.4 / 4.5 to 4.6 / 16.5 to 16.6 s (n = 3 per run), after a crash in about 65 s, none after force-stop; `am kill` no effect; `START_NOT_STICKY` no restart. Exit reasons readable afterwards.
- No `onTimeout` in any run (longest window 2 123 s). The documented limits for `specialUse` are inferred, not verified.
- `BOOT_COMPLETED` fired without a reboot (cause not verified); background deliveries were refused.
- Provisional: keep `specialUse` (D10); battery exemption optional, not required (D12); 4.12 based on heartbeat age, with restart from the opened app or a notification action.
- Incidents: B3 screen-on events (cause not verified); probable adb hang after 14:26; app-op restored to `default` instead of the original `allow`, which is restrictive on this device (G repeated under `allow`).
- Main risk: no unplugged or multi-hour behavior was measured.

### PoC-7: notifications

- **Class.** Critical.
- **Objective.** Decide the discretion level (D17) and measure notification behavior, including the checks required by D17 and D18. The starting hypothesis of D17 is a default-importance channel, no sound, no vibration, no reliance on heads-up, with the Invitation staying in the shade.
- **Validates.** H10.
- **Affected requirements and decisions.** 4.1, 7.1, 7.2, 7.3, 7.5, 7.11, 7.12, 7.13, D17, D18 (ignored expiry), D19 (80-character Intention, 160-character body).
- **Procedure.** Use hard-coded test text and the `:demo-feed` app as the observed app. No Intentions are stored (D16 and D13 are not exercised here).
  1. Create a test channel with **default importance** (the D17 hypothesis). For comparison, also create channels with minimum, low and high importance.
  2. With `:demo-feed` in the foreground, publish a notification from each channel with the actions "View options", "Later" and "Not now". Note per channel:
     - **No sound:** whether any sound plays.
     - **No vibration:** whether the phone vibrates.
     - **Shade-only presence:** whether it appears as heads-up or only in the shade, and whether it is visible on the lock screen. The Invitation must stay in the shade until the Person acts or dismisses it (7.13).
  3. **User-changed channel.** Change the channel importance and sound settings in Android system settings (for example, raise it to high or set it silent), publish again and check that FUGA does not override the change and does not retry to obtain heads-up (7.2). Record the behavior of the old and new settings.
  4. Repeat with Do Not Disturb in several modes, with the app notifications turned off, and with the channel set to no importance (7.12, "not delivered").
  5. Measure the time between the engine decision and the appearance in the shade (2 s target in 7.1).
  6. Measure the time to open the options screen from the notification (2 s target in 7.5; folded in from the former PoC-10).
  7. Check the actions, removal on tap and behavior on dismiss.
  8. **Ignored expiry time (D18).** Test candidate expiry times for the "ignored" response. For each, check: whether the notification disappears or stays; whether FUGA can learn of the expiry or the dismissal (candidate mechanisms to test: the dismissal callback of the notification, an expiry timeout on the notification, a timer inside the service); and whether the result is reliable when Do Not Disturb silenced the notification. An "ignored" Invitation counts as a Rejection, so a wrong detection is not harmless. Record what works and the candidate value.
  9. **Text truncation to 160 characters (D19, 7.3).** Publish bodies built from the templates with a long app name and an 80-character Intention, and with text over the limit. Check that the body has at most 160 characters including "…", and how the Motorola shows long text (collapsed and expanded).
  10. Compare the perceived discretion of each level (qualitative note) and review the persistent service notification at minimum importance.
- **Metrics.** Publication latency; options-screen latency; presence or absence of heads-up, sound and vibration per level; behavior after the Person changes the channel; behavior under Do Not Disturb and disabled notifications; observed expiry time and whether the "ignored" response is detectable; body length after truncation.
- **Success criterion (proposal, to be approved).** There is a level that is visible without being intrusive and does not depend on heads-up; the "ignored" response is detectable with a documented expiry time; truncation produces at most 160 characters.
- **Failure criterion.** No combination makes the notification usefully visible in the shade, or "ignored" cannot be detected reliably.
- **Impact if it fails and fallback.** If heads-up does not appear, the Invitation lives in the shade and D17 is fixed with that evidence; the demo does not depend on heads-up. If default importance behaves like an alerting notification on the Motorola, fall back to low importance (shade only). If "ignored" cannot be detected, D18 and 7.11 are revised with the approval of the owner.
- **Estimated effort (estimate, not verified).** 0.5 day.
- **Result.** Executed on 2026-11-08, see "Results" below. Provisional; D17 stays open. Not executed: lock screen (no lock on the device), audible check, visual shade under DND, cold start, reboot, app update, battery saver. Manual check of real finger taps on the actions is still pending.

#### Results (PoC-7, executed 2026-11-08, provisional, D17 stays open)

Full sheet: `poc/results/poc-7-notifications.md`. Probe `poc/notif-probe`, reference device, Android 16, AC powered, no screen lock, `:demo-feed` in the foreground.
- Levels (silent channels, 3 actions): MIN = Minimized section, LOW = Silent group, DEFAULT = main Alerting section, HIGH = heads-up then Alerting. Heads-up only at HIGH (7 of 7 with the screen on), never at DEFAULT (0 of 7). No sound, vibration or light flagged at any level. Screen off: no heads-up, the screen was not woken.
- D17 initial hypothesis (DEFAULT, no sound, no vibration, no reliance on heads-up): confirmed on this device. Provisional recommendation: keep it; LOW is the fallback.
- DND priority, alarms and total silence: records intercepted but still listed in the shade; HIGH loses its heads-up. Visual check under DND not done.
- Notifications off (app toggle, which on API 36 also revokes POST_NOTIFICATIONS; channel switch; `pm revoke`): `notify()` dropped silently; detectable before posting with `areNotificationsEnabled()` and channel importance.
- User-changed channel: kept by the platform after the app recreates it (7.2 holds). Choosing "Default" in Settings re-enables the default sound; one unintended sound played during this test.
- Timings: `notify()` to system enqueue median 5 ms (max 10, n = 20); visible in dumpsys at most 152 ms; tap to options screen 87 to 191 ms (warm, n = 17); "Later" and "Not now" broadcasts 56 to 95 ms (n = 9). Many injected taps were not taken by SystemUI (automation limit, manual check pending).
- Expiry: `setTimeoutAfter` plus delete intent fired at 15 s, 60 s, 10 min and 30 min (error at most 0.1 s), also with the process killed (15 s case) and under DND (15 s case). Swipe fires the same delete intent. Force-stop removes the notification without a callback, so open Invitations must be reconciled with `getActiveNotifications()` at service start. Longest unattended presence observed: 35.6 min without timeout. An extra entry with id 0 (probable auto-group summary, cause not verified) appeared with 3 or more active.
- Truncation: the platform never cuts the text (160 and 200 characters kept); collapsed shows 1 line (about 40 characters), BigText expanded shows the full 160 characters. FUGA must truncate itself.
- User-enabled banners on the DEFAULT channel produced a heads-up and a beep.
- Not measured: lock screen, audible check, visual shade under DND, cold start, reboot; real finger taps still need a manual check.

### PoC-8: NFC read/write and closed-app reading

- **Class.** Critical.
- **Objective.** Check writing and reading NDEF tokens, **reading with the app closed through `NDEF_DISCOVERED`**, whether the **128-bit token fits** the available tags, and the handling of several tags.
- **Validates.** H12.
- **Affected requirements and decisions.** 9.1, 9.2, 9.4, 9.5, 9.6, 9.7, 9.9, 9.10, 9.13, 9.16, A4, D15, D22 (the Space-to-Intention link is not exercised here).
- **Procedure.**
  1. With the available tags (note type and reported capacity), write a random 128-bit token in an NDEF record and read it back. Repeat on each tag.
  2. **128-bit token fit.** For each tag, compare the reported capacity with the size of the complete NDEF message (the 128-bit token in its chosen encoding, plus the record and message overhead and any record type needed by the intent filter). Record whether it fits, how many bytes remain, and the encoded length used. Check that the written value is read back with all 128 bits intact.
  3. Measure write and read times, and the distance and orientation of a reliable read.
  4. **Closed-app read through `NDEF_DISCOVERED`.** Add an intent filter for the `NDEF_DISCOVERED` action matching the record written in step 1 and test with the app in the background, fully closed (swiped out of recents) and with the screen locked. Record for each case: whether FUGA is opened or notified, whether the token reaches the app intact, and what the system shows (for example, a chooser or a prompt to unlock). Compare with reading through foreground dispatch with the app open. Record whether the broader `TECH_DISCOVERED` or `TAG_DISCOVERED` actions are needed as a fallback.
  5. With several written tags, check that each is identified correctly by its SHA-256, and the behavior with an unregistered tag.
  6. Cloned tag: copy the content to another tag and check that it is accepted (CL5), to document the limitation.
  7. Interrupted write: remove the tag during the write and observe the result.
  8. NFC turned off: check the message and that the rest of the app keeps working.
  9. Wait time: try candidate values for registration and reading; set the maximum number of Spaces with the available tags.
  10. Time how long the neutral Arrival message takes to appear after a read (2 s target in 9.4).
- **Metrics.** Write and read success rate (over N attempts per tag); times; capacity used and remaining; whether the app opens from closed and under which lock state; number of tags told apart without error; Arrival message latency.
- **Success criterion (proposal, to be approved).** Reliable write and read with the app open; the 128-bit token fits the tags in hand; the closed-app behavior is documented, whatever it is.
- **Failure criterion.** Write or read is unreliable with the available tags, or the token does not fit.
- **Impact if it fails and fallback.** Without closed-app reading, the Arrival is only recorded with FUGA open (foreground dispatch) and the demo adapts (open FUGA before bringing the phone close). If the token does not fit, shortening it below 128 bits needs the approval of the owner (9.2); an alternative is another tag type.
- **Estimated effort (estimate, not verified).** 0.5 to 1 day.
- **Result.** Executed on 2026-11-14 with the disposable probe `poc/nfc-probe` (not FUGA), provisional, single device, phone case on. See "Results (PoC-8)" below and `poc/results/poc-8-nfc.md`. Proposed verdict: success criterion met. No decision is closed.

#### Results (PoC-8, executed 2026-11-14, provisional)
**Owner decision, 14 Nov 2026: D15-N1 approved** (reader mode while visible plus the manifest NDEF_DISCOVERED filter; no dependence on foreground dispatch). **No further NFC PoC is planned now:** the owner considers the evidence sufficient; FUGA's own flow is verified on the device in Increment F. The registration wait time starts at 30 s `[PROVISIONAL: owner 14 Nov 2026]` (not measured); the weak-read boundary stays `[PENDING: PoC-8 follow-up]`. The maximum number of Spaces was closed by the owner on 15 Nov 2026: 5 (D15-N2); the probe tested 4 Spaces and no limit.


Full sheet: `poc/results/poc-8-nfc.md`. Probe `poc/nfc-probe`, reference device, Android 16, phone case on, 10 coins (NTAG215 as printed; the phone reports NfcA, MifareUltralight, Ndef, type 2, 492 bytes, writable).
- Token and capacity: the NDEF message is 45 bytes; 492 bytes reported, about 447 remain. Write time median 134 ms (13 writes); read time median 26 ms (42 Arrivals). Tags with a blank factory state hold an empty NDEF message (not unformatted).
- Defective coins: 2 of 10 read fine and refuse every write.
- Several tags: A and B alternated 4 and 4 times, never confused. Rewrite replaces the hash. A cloned tag is accepted (CL5). Invalid formats (text, other MIME, wrong length, empty, blank, no-NDEF card) are classified as invalid; an unregistered valid token is distinct. Registry kept after restart; validation works in airplane mode.
- Open app: reader mode works. Foreground dispatch restarted polling and broke the first writes.
- Background and closed app: a stale foreground-dispatch override survived process death and Android 16 blocked the background launch until NFC was toggled off and on. After that the system opened the probe through the manifest `NDEF_DISCOVERED` filter, with no chooser (cold start message in 378 ms; also with another app in the foreground). Screen off: no read; lock screen not tested.
- Arrival message latency, intent receipt to drawn: median 75 ms, max 1101 ms; 2 s target met in the probe, not measured in FUGA.
- Registration wait: an armed write stayed pending for about 4.9 minutes and still wrote; the probe has no timeout, so the wait time stays `[PENDING]`.
- Distance: reliable in contact on the back near the camera; about 1 to 2 cm intermittent; 4 to 5 cm none; front none. Without the case: not tested.
- Weak reads at the edge of range return an empty message slowly (above 500 ms): show "could not read", not "invalid format".
- Not measured: lock screen, FUGA's own NFC-off message, tap-to-intent time, a URL record, a case-free phone, other tag models or devices.

### Non-blocking PoCs (verified during implementation)

### PoC-3: battery consumption

- **Class.** Non-blocking. Verified in the monitor increment (the task that implements the monitor loop), repeating the measurement with the real app.
- **Objective.** Measure the battery cost of the service and of polling at different intervals.
- **Validates.** Assumption A3.
- **Affected requirements and decisions.** 4.3, A3, D2, D12.
- **Procedure.**
  1. Reset statistics with `dumpsys batterystats --reset` and unplug the cable.
  2. Measure a 2 to 3 hour baseline with the phone idle and without the service (estimate, not verified).
  3. Repeat with the service and polling at each interval (the ones from PoC-2), with and without the battery exemption, and with simulated light use.
  4. Read `dumpsys batterystats` and the system battery usage screen; note the percentage consumed by the service and the total consumption.
  5. Keep conditions constant: brightness, connectivity, background apps, approximate temperature.
- **Metrics.** Battery percentage per hour attributable to the service, against the baseline; number of wakeups if the dump allows it.
- **Success criterion (proposal, to be approved).** The incremental cost is low enough not to be noticeable over a day; the exact threshold is set after measuring.
- **Failure criterion.** Polling at the interval needed for the desired latency consumes visibly.
- **Impact if it fails and fallback.** A longer polling interval, with higher latency; or polling only with the screen on (DD6).
- **Estimated effort (estimate, not verified).** Half-days of measurement, spread out (duration is the factor).
- **Open follow-ups from PoC-4 and PoC-2 (provisional, no result yet).** Every PoC-1, PoC-2 and PoC-4 run had the USB cable connected (CPU never suspended), so the following are not measured and are inherited by PoC-3:
  1. Real unplugged consumption of the service and of the polling intervals (10 s normal, 1 s Demo), with and without the battery exemption (D10, D12, DD6).
  2. Multi-hour natural Doze with the phone unplugged and stationary (the longest natural Doze so far was under 35 minutes, on the cable).
  3. Behavior with power saving on.
- **Result.** Pending: not executed.

### PoC-5: resuming after restart

- **Class.** Non-blocking. Verified in the task that implements the boot receiver, after PoC-4.
- **Objective.** Check whether the service resumes after system events.
- **Validates.** V3, H5.
- **Affected requirements and decisions.** 4.7, CL4, D10.
- **Procedure.**
  1. Register a `BOOT_COMPLETED` receiver (permission `RECEIVE_BOOT_COMPLETED`) that starts the service.
  2. Restart the phone, with and without unlocking it afterwards; observe whether the service starts.
  3. Update the package (install a new version over it) and observe whether the service restarts.
  4. Force stop from Settings and check that the service does not restart until the Person acts.
  5. Kill the process from adb and observe the behavior.
  6. Test with and without the battery exemption.
- **Metrics.** Whether the service starts per scenario; time to start; whether it fails because of background start restrictions.
- **Success criterion (proposal, to be approved).** Start after restart works at least with the permissions granted; the other cases are documented.
- **Failure criterion.** The service does not start after a restart.
- **Impact if it fails and fallback.** Omit the receiver, show "detection stopped" when the app is opened and offer to restart the service (4.12); CL4 is adjusted.
- **Estimated effort (estimate, not verified).** 0.5 day.
- **Open follow-ups from PoC-4 (no result yet).**
  1. Device reboot was not executed in PoC-4 (owner's choice). Measure here whether the service resumes after a reboot; until then reboot resume is not promised.
  2. `BOOT_COMPLETED` oddity: the PoC-4 probe received `BOOT_COMPLETED` without a reboot (right after the first launch following `pm clear`, and when the process cold-started after a force-stop); cause not verified. Check when it is delivered, and that the receiver is idempotent and tolerates a refused start (`ForegroundServiceStartNotAllowedException` when the process started in the background).
  3. Check `ActivityManager.isBackgroundRestricted()` against the "Restricted" setting (also relevant to D12 and PoC-6).
- **Result.** Pending: not executed.

### PoC-6: permissions

- **Class.** Non-blocking. Verified in the onboarding and permission-checker tasks.
- **Objective.** Verify granting, checking and revoking the three permissions.
- **Validates.** H1, H3, H6; supports V3.
- **Affected requirements and decisions.** 2.9, 2.10, 3.3, 3.4, 3.5, 15.4, D12.
- **Procedure.**
  1. Usage_Permission: open the "Usage access" screen, grant, and check with `AppOpsManager`; measure the time until the app detects the change on return.
  2. `POST_NOTIFICATIONS` (Android 13+): request with the dialog; deny once and twice and observe whether the system stops showing it; then enable from settings.
  3. Battery exemption: try the direct dialog with `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and the optimization list as the alternative.
  4. Revocation with the service active: remove each permission with the service running; observe whether the process terminates (H6), how long the app takes to detect it and which state it shows.
  5. Grant again and measure the time until the notice is removed.
  6. Simulate a case in which the dialog cannot be shown (for example, a request launched during a screen change) and observe the result.
- **Metrics.** Time to detect granting and revocation (seconds); whether the process terminates; dialog behavior after repeated denials.
- **Success criterion (proposal, to be approved).** The 60 s and 5 s targets of 3.4 are confirmed or replaced by the measured values.
- **Failure criterion.** Revocation terminates the process without a trace, or the state takes longer than a coherent experience allows.
- **Impact if it fails and fallback.** Onboarding flows and the notices of R3 are adjusted; the state is detected when the app is opened instead of in the background.
- **Estimated effort (estimate, not verified).** 0.5 day.
- **Result.** Executed in part on 2026-11-09 with the real FUGA app (HEAD `1e33bab`), see "Results" below. Provisional. Not measured: anything with the Monitor_Service (revocation with the service active, 60 s background target), the direct battery dialog in FUGA, unplugged device.

#### Results (PoC-6, executed 2026-11-09, provisional)

Full sheet: `poc/results/poc-6-permissions.md`. Real FUGA 0.1.0 (no service), reference device, Android 16, AC powered, screen on, driven by `adb`. Timings are upper bounds with about 2.3 s resolution (a `uiautomator dump` takes about 2.2 s); start = just before BACK or `am start`, end = first dump containing the expected text.

- Usage access: real toggle in the system screen; return to FUGA shows the new state in 2.3 s or less (grant median 2351 ms, revoke 2359 ms, n=5 each); process unchanged. With FUGA in the foreground and the app-op changed from the shell, no update in 57 s: refresh is on resume only.
- POST_NOTIFICATIONS: the dialog was shown after the first and second denial and NOT shown the third time (second denial set `USER_FIXED`); FUGA showed its "declined or could not be completed" message and the settings button each time. Enabling in the app notification settings: state shown in 2258 to 2326 ms (n=5); that grant cleared `USER_FIXED`.
- Revocation (no service): `pm revoke` or the Settings toggle of POST_NOTIFICATIONS terminated the process in every case (foreground 3/3, background 3/3 plus 5/5); the state was correct at the next start (cold start, about 3.1 to 3.2 s). Revoking usage access did not terminate the process (10/10 background, 1 foreground). H6 holds for the notification permission on this device. 'Revocation with the service active': not measured (no service).
- Grant again: notice removed on resume in 2579 to 2666 ms (n=3), never while the app stays in the foreground.
- Battery: no `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` in FUGA, so the direct dialog was not testable (PoC-4 probe, group D2: dialog shown, Allow whitelists the app). The settings-list path opens the "all apps" battery list (FUGA not preselected); back leaves the state unchanged; an exemption added from the shell was reflected on resume in 2571 to 2640 ms (n=5), and removed again (whitelist count 0).
- Dialog that cannot be shown: HOME 150 ms after the request or a rotation did not cancel the request (dialog still pending or shown); dismissing the dialog with BACK gave FUGA's message and left the permission flags unchanged.
- Proposal for 3.4 and 3.5 (to be approved): the 5 s display target and 60 s removal target hold for resume-based detection (about 3.2 s at most, resolution 2.3 s); the 60 s service detection target stays `[PENDING: PoC-6]` until the service exists; 3.4 should name POST_NOTIFICATIONS as the revocation that terminated the process.

### PoC-9: app listing

- **Class.** Non-blocking. Verified in the app catalog task.
- **Objective.** Check that `<queries>` lists the relevant apps without `QUERY_ALL_PACKAGES`.
- **Validates.** H2; supports V5.
- **Affected requirements and decisions.** 1.1, 1.9, 1.11, 13.3, D11.
- **Procedure.**
  1. Declare `<queries>` with the MAIN/LAUNCHER intent and list the apps with a launcher.
  2. Compare with the list visible in the Motorola launcher; check the installed social and messaging apps, system apps and work-profile or cloned apps if any.
  3. Note the missing apps.
  4. Install and uninstall a test app and measure the delay with which the list reflects the change.
  5. Only if `<queries>` fails: repeat with `QUERY_ALL_PACKAGES` to compare.
- **Metrics.** Number of apps listed against the number expected; missing apps; delay after uninstall (seconds).
- **Success criterion (proposal, to be approved).** All the apps the Person would want to observe appear.
- **Failure criterion.** Relevant apps are missing.
- **Impact if it fails and fallback.** Escalate D11 to `QUERY_ALL_PACKAGES`, acceptable with APK distribution (D6), and update 13.3. The uninstall delay in 1.9 takes the measured value.
- **Estimated effort (estimate, not verified).** 0.25 day.
- **Result.** Pending: not executed.

### PoC-10: Motorola Edge 60 Fusion with Android 16 (checklist only)

- **Class.** Non-blocking. Kept only as a checklist of manufacturer settings. It has no measurements of its own: the measurements it used to hold are folded into the PoCs below.
- **Objective.** Document the reference-device settings that affect background execution and the demo experience.
- **Validates.** Manufacturer behavior (no V or H attached).
- **Affected requirements and decisions.** 15.6, 16.6, D8, D12.
- **Where the former measurements went.**

| Former PoC-10 measurement | Now measured in |
|---|---|
| Options screen opening latency (7.5, 2 s) | PoC-7 |
| Simple Room write (10.1, 500 ms) | PoC-2 |
| Provider response time (16.6, 500 ms) | PoC-2 (stub), then a JVM unit test in the implementation tasks |
| Arrival message latency (9.4, 2 s) | PoC-8 |
| Effect of manufacturer settings on service survival | PoC-4 |
| Font size at 200 % | The accessibility verification in the implementation tasks (R14) |

- **Checklist of manufacturer settings** (note the state of each in every run):
  1. Per-app battery optimization for the test app.
  2. Adaptive battery.
  3. Power saving mode.
  4. Background app management and any "sleeping apps" or similar list.
  5. Auto-start permission, if the device has one.
  6. Notification settings: app notifications, channel importance, Do Not Disturb.
  7. NFC enabled, and the NFC reading behavior when the screen is locked.
  8. Any Motorola-specific focus feature that hides notifications (V8, Moto Unplugged) that could hide the Invitation during the demo.
- **Output.** Draft the device setup guide for the demo (the settings to change before starting), reused by the demo preparation task.
- **Success criterion (proposal, to be approved).** The checklist is filled in and the setup guide is written.
- **Failure criterion.** Not applicable: the checklist has no pass or fail result.
- **Impact if it fails and fallback.** If a setting cannot be identified, document the behavior observed in PoC-4 and PoC-7 and adjust the setup guide. Deadlines that fail are revised in the PoC that now measures them.
- **Estimated effort (estimate, not verified).** 0.25 day, mostly spent while running the other PoCs.
- **Result.** Pending: not executed.

### PoC-11: local AI compatibility (research only)

- **Class.** Non-blocking, optional, outside the critical path.
- **Objective.** Learn whether the device allows a local AI route in the future. It is not a requirement and integrates no AI.
- **Validates.** V11, H13.
- **Affected requirements and decisions.** 16, D21 (closed, FUTURE).
- **Procedure.**
  1. Consult the current documentation of the ML Kit GenAI Prompt API and of AICore (V11) for the device requirements.
  2. In a disposable project, use the status API to check whether the device reports the feature as available, downloadable or unavailable. Do not generate content and do not integrate any function in FUGA.
  3. Note the result, the date and the library versions.
- **Metrics.** Status reported by the device; API requirements.
- **Success criterion (proposal, to be approved).** There is a documented answer, whatever it is.
- **Failure criterion.** Not applicable: no result counts as a failure.
- **Impact and fallback.** If unavailable, the local route is discarded for the reference device and AI stays a remote opt-in FUTURE extension. No impact on the MVP (D21). Skipped if time is short.
- **Estimated effort (estimate, not verified).** 0.25 day.
- **Result.** Pending: not executed.

---

## 3. Priority, schedule and dependencies

**Calendar (estimate, not verified).** Written on 7 November 2026 (Saturday), updated on 8 November 2026. Executed so far: PoC-1 and PoC-2 (7 November), PoC-4 and PoC-7 (8 November), all provisional.

| Window | Activity |
|---|---|
| 7 November | Prepare the disposable base project (task 1.1), including the `:demo-feed` module. Owner actions: enable USB debugging on the Motorola and authorize the computer; inventory the NFC tags in hand (type, capacity). Executed: PoC-1 and PoC-2. |
| 8 November | Executed: PoC-4 and PoC-7. |
| 9 November | NFC tags arrive. PoC-8 can start once they are inventoried. |
| 9 to 11 November | PoC-8, then the review of the provisional evidence for the gate. |
| **11 November** | **Decision gate.** Review the evidence and validate or adjust the D2 initial targets, close or adjust D10, confirm D12, set the D17 value, decide the closed-app NFC behavior, and reconfirm DD1 to DD7. D7 is not decided at the gate: it stays validated only on API 36. |
| 12 to 26 November | Implementation. Non-blocking PoCs are verified in their related tasks. |
| 26 November | Feature freeze. |

**Critical PoCs (estimate, not verified).**

| Order | PoC | Estimated date | Depends on | Gates | Decisions it closes or adjusts |
|---|---|---|---|---|---|
| 1 | PoC-1 | 8 November | Connected device with USB debugging; Usage_Permission granted | Detection design; validation of the D2 targets (R1, R4, R11) | D2, D20 |
| 2 | PoC-2 | 8 November (after PoC-1) | PoC-1 | Latency (4.9), polling (4.3), viability of the 15-second Demo Threshold, 500 ms targets of 10.1 and 16.6 | D2 |
| 3 | PoC-7 | 9 November | Base project | Notification channel and text, "ignored" expiry (7.11) | D17, D18 (expiry), D19 |
| 4 | PoC-4 | Starts 9 November, finishes 10 November (Doze scenario can run overnight) | Base project | Promise of continuous detection; demo guide | D10, D12 |
| 5 | PoC-8 | 10 November | NFC tags in hand, inventoried by the owner (A4) | Spaces and Arrival design; closed-app behavior | D15, H12 |

**Non-blocking PoCs.** None of these block design or implementation. Each is verified inside the related task, with its fallback.

| PoC | Verified in | Estimated window | Fallback if it fails |
|---|---|---|---|
| PoC-3 | Monitor increment (monitor loop task), repeated in the battery measurement task | 12 to 26 November, with long runs | Longer interval or polling only with the screen on |
| PoC-5 | Boot receiver task, after PoC-4 | 12 to 26 November | Omit the receiver; "detection stopped" with manual restart (4.12) |
| PoC-6 | Onboarding and permission-checker tasks | 12 to 26 November | State detected when the app opens |
| PoC-9 | App catalog task | 12 to 26 November | Escalate D11 to `QUERY_ALL_PACKAGES` |
| PoC-10 | Checklist filled in while running the other PoCs; setup guide in the demo preparation task | 8 to 11 November (checklist), then as needed | Document the behavior; adjust the setup guide |
| PoC-11 | Optional, only if time remains | After the feature freeze, if at all | Local route discarded |

**Schedule risk.** The five critical PoCs total 2.5 to 4 days of estimated effort and fit in the four days from 8 to 11 November only if they run back to back and the long waiting scenarios of PoC-4 run in parallel. If one critical PoC slips, the gate on 11 November approves what is evidenced and records the rest as open, rather than inventing values. The schedule also depends on the owner actions in section 1.2: if the Motorola is not connected and authorized, or the tags are not inventoried, the affected PoCs cannot start.

---

## 4. Results log

Updated 8 November 2026. A row is filled in only for a PoC that was run. All results are provisional (single reference device, Android 16).

| PoC | Class | Run date | Build version | Status | Summary of result | Decisions affected | Evidence |
|---|---|---|---|---|---|---|---|
| PoC-1 | Critical | 2026-11-07 | Disposable probe; see sheet | Executed, provisional | Session reconstruction duration error median 30 ms, max 204 ms (51 sessions); 30 s tolerance and screen-off rule applicable from event timestamps; force-stop gives `ACTIVITY_STOPPED` without `ACTIVITY_PAUSED`; retention about 9.6 days. Not measured: lock screen, real calls | D2 (open), D20 | `poc/results/poc-1-usage-events.md` |
| PoC-2 | Critical | 2026-11-07 | Disposable probe; see sheet | Executed in part, provisional | Latency bounded by the polling interval; 1 000 ms interval max 977 ms at the 15 s Demo Threshold. Not measured: Room write, provider call, battery, unplugged | D2 (open) | `poc/results/poc-2-latency.md` |
| PoC-3 | Non-blocking | | | Pending: not executed (follow-ups: unplugged consumption, multi-hour Doze) | | | |
| PoC-4 | Critical | 2026-11-08 | `poc/service-probe` debug | Executed, provisional | `specialUse` service survived every measured scenario with the cable connected; "Restricted" background setting stopped it in about 1 min; background starts refused; `START_STICKY` restarts after kill but not after force-stop. Not measured: unplugged, multi-hour Doze, reboot, power saving, lock screen | D10, D12 (both open), 4.12 | `poc/results/poc-4-service-survival.md` |
| PoC-5 | Non-blocking | | | Pending: not executed (follow-ups: reboot, `BOOT_COMPLETED` oddity) | | | |
| PoC-6 | Non-blocking | 2026-11-09 | Real FUGA 0.1.0, HEAD `1e33bab` (no service) | Executed in part, provisional | Resume-based state shown in about 2.3 s or less (usage, notifications, battery), about 3.2 s with cold start; no periodic refresh in the foreground (57 s); dialog not shown after the second denial (`USER_FIXED`); revoking POST_NOTIFICATIONS kills the process (foreground and background), revoking usage access does not. Not measured: anything with the service (60 s target), direct battery dialog in FUGA, unplugged | 2.9, 3.4, 3.5, D12 (open), H6 | `poc/results/poc-6-permissions.md` |
| PoC-7 | Critical | 2026-11-08 | `notif-probe` debug `poc7-0.1` | Executed, provisional | DEFAULT channel with no sound or vibration: main shade section, no heads-up (0 of 7); heads-up only at HIGH; `setTimeoutAfter` plus delete intent detects "ignored" (15 s to 30 min); FUGA must truncate to 160 characters. Not measured: lock screen, audible check, visual shade under DND, cold start, reboot; manual tap check pending | D17 (open), D18 (expiry), D19 | `poc/results/poc-7-notifications.md` |
| PoC-8 | Critical | 2026-11-14 | `nfc-probe` (`com.fuga.poc.nfc`), rebuilt twice during the session | Executed, provisional (single device, phone case on, probe not FUGA) | 45-byte message fits 492 bytes; write median 134 ms, read median 26 ms; 2 of 10 coins refuse writes; A and B never confused; clone accepted (CL5); open app works in reader mode; closed and background app opened through `NDEF_DISCOVERED` with no chooser once a stale foreground-dispatch override was cleared (NFC off/on); Arrival message median 75 ms (max 1101) in the probe; no registration timeout exists yet. Not measured: lock screen, FUGA's NFC-off message, tap-to-intent, without the case | H12, D15, note D15-N1 (approved by the owner 14 Nov 2026; no further NFC PoC planned); 9.13 and 9.4 provisional; 9.7 and 9.10 wait time still pending | `poc/results/poc-8-nfc.md` |
| PoC-9 | Non-blocking | | | Pending: not executed | | | |
| PoC-10 | Non-blocking (checklist) | | | Pending: not executed | | | |
| PoC-11 | Non-blocking (optional) | | | Pending: not executed | | | |

---

## 5. Demo recording checklist

PoC footage is working evidence, not demo material. The official rules forbid third-party trademarks without permission in the demo video (D24, closed).

- [ ] Use only the own `:demo-feed` app (Demo infrastructure, built in the PoC base project) as the observed app in every run that may be filmed. No Instagram, YouTube, Chrome or other third-party app appears on screen.
- [ ] Confirm that the `:demo-feed` module does not add permissions or components to the main app manifest.
- [ ] Use the same `:demo-feed` build in the PoCs and in the final video.
- [ ] Do not reuse PoC footage or screenshots in the demo video, the blog post or the repository if they show third-party branding (logos, app names or icons of third-party apps, including in the notification text or the app list).
- [ ] Check notifications and the app list on screen before recording: Invitation text built from a third-party app name, and the installed-app icons shown in the selection screen, are branding too.
- [ ] Check the device status bar and notification shade for other apps' notifications or icons before recording.
- [ ] Do not use copyrighted music.
- [ ] Keep PoC recordings out of the public repository unless they have been reviewed for branding and personal data.

---

## 6. What the PoCs do not cover

- **minSdk 29 and intermediate versions.** Only Android 16 on one device is tested (D7, D8). Behavior on API 29 to 35 is not verified unless another device or an emulator is available.
- **Other brands and manufacturers.** Background restrictions and battery settings vary by manufacturer.
- **Real multi-day use.** PoCs last hours. They do not show consumption or survival over days, or how they change with system updates.
- **Behavior with several people.** No test with other users, different habits, or real accessibility with TalkBack (R14 needs a separate review).
- **Google Play distribution.** The review of `specialUse` and `QUERY_ALL_PACKAGES` is not evaluated (D6 chooses APK).
- **Effectiveness of the product thesis.** PoCs validate technical feasibility. They do not show that an Invitation changes anyone's behavior.
