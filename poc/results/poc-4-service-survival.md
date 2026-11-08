# PoC-4: `specialUse` foreground service survival

**Status: complete for the agreed scope (2026-11-08, about 12:15 to 18:40 local time). Provisional. D10 and D12 stay OPEN.** Scenario H (reboot) is not measured by the owner's choice (PoC-5 territory). Power saving on, multi-hour Doze and an unplugged phone are not measured.

Harness: `poc/service-probe` (separate disposable Gradle project, applicationId `com.fuga.poc.service`, no INTERNET, not in the root build). Foreground service of type `specialUse` with `FOREGROUND_SERVICE_SPECIAL_USE` and the `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` property, minimum-importance ongoing notification with neutral text, heartbeat every 1 s (elapsed, uptime and wall clock to a probe-private file), `UsageStatsManager.queryEvents` polling every 10 s observing `Observed_App (demo-feed)` (counters only), sticky mode selectable (`START_STICKY` or `START_NOT_STICKY`), a control receiver driven by adb, a boot receiver, and an `onTimeout` logger. Logcat gets numeric counters only. Scripts and raw data are in git-ignored `scratch/` (`p4lib.ps1`, `p4safe.ps1`, `p4-*.ps1`, `p4-*.tsv`, `p4-*-trace.txt`). The probe was uninstalled at the end.

## Result record (template)

| Field | Content |
|---|---|
| Date | 2026-11-08, about 12:15 to 18:40 |
| Build version | `poc/service-probe` debug build, not a FUGA build |
| Device and Android version | Reference device (Motorola Edge 60 Fusion), Android 16 |
| Conditions | AC powered over the USB cable during every run (B3 simulated unplug only); battery 92 to 79 % (readings, not a measurement); no screen lock; `low_power` 0; adaptive battery setting not set (`null`); `screen_off_timeout` 1 800 000; `stay_on_while_plugged_in` 0; probe not exempt from battery optimization except in D3 and F1 |
| Measurements | Groups A to G below |
| Observed result | The service survived every scenario except the background restriction (RUN_ANY_IN_BACKGROUND not `allow`), which stopped it within about 1 minute and blocked restarts. Background starts are refused; starts from the visible activity and from a notification action are allowed |
| Conclusion | Proposal: success criterion met for the measured scope (cable connected). Not valid for an unplugged phone in a pocket or multi-hour Doze |
| Decisions affected | D10, D12 (both stay OPEN), requirement 4.12, 4.1, 15.3, CL7 |
| Attached evidence | `scratch/p4-*` raw files (git-ignored). No screenshots kept (they contained other apps' content and were deleted) |

## A. Screen on, started from the activity (n = 1)

Conditions: AC powered, battery 91 %, screen on, `START_STICKY`, no battery exemption, service started by the visible probe activity.

| Phase | Duration | Heartbeats (expected) | Max gap | Gaps > 2 s | Polls (10 s) | Max poll gap |
|---|---|---|---|---|---|---|
| Probe activity in foreground | 120 s | 120 (120) | 1 003 ms | 0 | 12 | 10 002 ms |
| Home screen (probe in background) | 180 s | 181 (181) | 1 003 ms | 0 | 18 | 10 002 ms |
| `Observed_App (demo-feed)` in foreground | 120 s | 120 (120) | 1 003 ms | 0 | 12 (2 observed-app events seen) | 10 001 ms |

Service process stayed the same (same pid) through the three phases. `dumpsys activity services` reported `isForeground=true`, `types=0x40000000` (specialUse), flags `ONGOING_EVENT|NO_CLEAR|FOREGROUND_SERVICE`, `startCommandResult=1` (sticky), and `startingBgTimeout=--`.

## B. Screen off (service started from the activity, `START_STICKY`, no exemption)

Screen turned off with `input keyevent KEYCODE_SLEEP` (wakefulness read back as `Dozing`), probe sent to the home screen first. The host sampled `cmd deviceidle get deep/light/charging` once a minute (observer effect; the device was also connected by USB).

| Run | Conditions | Screen-off duration | Heartbeats (expected) | Max gap | Gaps > 2 s | Polls (10 s) | Max poll gap | Suspended time | Same pid | Battery |
|---|---|---|---|---|---|---|---|---|---|---|
| B1 | AC powered, deep/light idle ACTIVE throughout | 304 s | 305 (304) | 1 004 ms | 0 | 30 | 10 003 ms | 0 ms | yes | 91 to 91 % |
| B2 | AC powered, deep/light idle ACTIVE throughout | 914 s | 915 (915) | 1 004 ms | 0 | 91 | 10 004 ms | 0 ms | yes | 91 to 90 % |
| B3 | Simulated unplug (`dumpsys battery unplug`, reset afterwards; the battery was really charging), natural Doze allowed, phone stationary | 1 537 s longest contiguous (about 25.6 min); about 1 832 s off in a 2 123 s window | 2 124 (2 124) | 1 004 ms | 0 | 213 | 10 006 ms | 0 ms | yes | 90 to 89 % |

- Suspended time = elapsed realtime minus uptime over the run.
- B3 natural Doze: `deep` went `SENSING` then `IDLE` within 123 s of screen off, stayed `IDLE` with `light=OVERRIDE`, reached `IDLE_MAINTENANCE` once (about 1 150 s) and later `INACTIVE`. Heartbeat and polling did not change in any state. Probable reason: the USB cable and adb kept the CPU awake (suspended time 0). This says nothing about an unplugged phone.
- The 30-minute screen-off target was not reached contiguously (25.6 min) because of the B3 incidents (see Incidents).

## C. Forced Doze (cable connected, `START_STICKY`, no exemption)

| Run | Forcing | Duration | Result |
|---|---|---|---|
| C1 | `dumpsys deviceidle force-idle deep` ("Now forced in to deep idle mode"), wakefulness `Asleep` | 491 s | Same pid; no heartbeat gap > 2 s and no poll gap above the cadence (analysis note in `progress-poc4.md`) |
| C2 | `force-idle light` ("Now forced in to light idle mode"), wakefulness `Dozing` | 365 s | Same pid; no gaps |

Both unforced afterwards (deep and light ACTIVE). Forced Doze is not real multi-hour Doze, and the CPU stayed awake on the cable.

## D. Swipe from recents

| Run | Exemption | Swipes | Result |
|---|---|---|---|
| D1 | none, bucket 10 | 3 (card swiped up, checked 42 s after each) | Service survived every time (same pid); `onTaskRemoved` called each time; no new `CREATE` |
| D2 | Real exemption dialog | n/a | `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` opened a Settings dialog (Spanish UI): "Allow app to always run in background?" with a battery warning and Deny / Allow. Allow tapped by automation; the probe then appeared in the user whitelist, bucket became 5 (exempted) |
| D3 | user exemption, bucket 5 | 3 | Survived every time (same pid), `onTaskRemoved` each time |

The exemption was removed after group F and verified absent from the whitelist; at the end the whitelist had no probe entry.

## E. Standby bucket and background restriction (`START_STICKY`, no exemption)

| Run | Condition | Running service | Start from background (shell broadcast) | Start from visible activity |
|---|---|---|---|---|
| E1 | `am set-standby-bucket rare` (40) | Survived 90 s; the bucket read back as 10 (active) after 90 s | not tested | not tested |
| E2 | `set-standby-bucket restricted` (45) | Survived 90 s, bucket stayed 45 | Outcome not recorded (only the pid was logged, and the life log was later cleared): not measured | not tested |
| E2 | inexact alarm (20 s) while restricted | n/a | Outcome not recorded: not measured | n/a |
| E3 | `RUN_ANY_IN_BACKGROUND ignore` (redo 17:55) | **Stopped**: heartbeat froze about 18 s after the change (process frozen, gap 49.6 s), `onDestroy` about 56 s after the change; no `onTimeout` | **Refused**: `ForegroundServiceStartNotAllowedException` | Allowed while visible (`startForegroundService` and `startForeground` did not throw). In E3b the service was destroyed about 72 s after start (60 s after going home) |

- RUN_ANY_IN_BACKGROUND is what the Settings "Restricted" battery option controls (inferred, not verified on this device's Settings screen).
- **Important (observed in logcat):** under background restriction, `Service.startForeground()` was refused by the system with "not allowed due to bg restriction" while the app call did not throw (the probe logged `FG_OK`). The system then logged "Stopping service due to app idle" about 1.5 minutes later. An app cannot trust a successful `startForeground()` call; it needs its own heartbeat.
- The E3 redo restored the app-op in a `finally` block; the restore value `default` turned out to be restrictive too (see Incidents and G).

## F. Process kills and restart

| Run | Condition | `am kill` | `kill -9` restarts (delay to new pid seen by host) | Crash (uncaught exception) | `am force-stop` |
|---|---|---|---|---|---|
| F1 | `START_STICKY`, exempt (bucket 5) | No effect (same pid) | 1.4 / 4.5 / 16.6 s | Restart after 64.8 s | No restart in 60 s; service gone from dumpsys |
| F2 | `START_STICKY`, no exemption (bucket 10) | No effect | 1.4 / 4.6 / 16.5 s | Restart after 64.6 s | No restart in 60 s |
| F3 | `START_NOT_STICKY`, no exemption | No effect | No restart within 150 s | not tested | not tested |

- Sticky restarts re-ran `onStartCommand` with a null intent (`nullIntent=true`), as documented for `START_STICKY`.
- Exit reasons from `getHistoricalProcessExitReasons`: kill -9 = reason 2 (signaled, status 9), crash = reason 4, force-stop = reason 10 with description "[FORCE STOP]". These are readable on the next app start (useful for 4.12).
- The delays grew (backoff); n = 3 per run, single device.

## G. Start paths and time limits (Android 16)

| Case | `RUN_ANY_IN_BACKGROUND` | Result |
|---|---|---|
| g1a start from background, warm process (shell broadcast to the probe receiver, app not visible) | `default` | Refused: `ForegroundServiceStartNotAllowedException` |
| g1b same, cold process after force-stop | `default` | Refused: `ForegroundServiceStartNotAllowedException` (boot receiver also refused) |
| g1 repeated | `allow` (18:28) | Refused: `ForegroundServiceStartNotAllowedException` |
| g2 notification action, `PendingIntent.getForegroundService` ("Restart A") | `default` | System logged "Background started FGS: Allowed", service created, but `startForeground()` refused "due to bg restriction" and service stopped "due to app idle" about 90 s later |
| g2 notification action, broadcast that calls `startForegroundService` ("Restart B") | `default` | `startForegroundService` did not throw; same refusal of `startForeground()` and stop about 90 s later |
| g2 notification action "Restart A" | `allow` (18:28) | **Allowed and kept**: `isForeground=true`, `types=0x40000000`, heartbeat regular for 150 s (and still foreground 6 min after start), status `runningServices=true`, `notifActive=true` |

- Taps: the action buttons only appear after the notification is expanded. Dumps showed the probe row; a downward drag on the row expanded it, then `input tap` on the button bounds worked. Two earlier attempts missed (button not in the dump, then the shade was not expanded), as in PoC-7. A manual tap check is still pending.
- **g3 time limits.** Verified (observed): no `onTimeout` callback in any life log (all groups, including B3 with a 2 123 s window, and the final 6-minute run); `dumpsys activity services` showed `startingBgTimeout=--` and no timeout field for the `specialUse` service. Inferred from documentation: [Foreground service timeouts](https://developer.android.com/develop/background-work/services/fgs/timeout) says the 6-hour per 24-hour limit currently applies only to `dataSync` and `mediaProcessing` (and `shortService` has its own limit); `specialUse` is not listed. Runs longer than 35 minutes were not done, so a limit after hours is not excluded by measurement.
- Inferred from documentation: [Restrictions on starting a foreground service from the background](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start) lists user interaction with a notification and `BOOT_COMPLETED` among the exemptions. The notification exemption matched (g2 with `allow`). The boot receiver deliveries in this PoC were not after a reboot (see the BOOT_COMPLETED oddity) and were refused.

## H. Reboot

Not measured (owner chose no reboot). PoC-5.

## BOOT_COMPLETED oddity (observed, cause not verified)

The probe's `BOOT_COMPLETED` receiver fired without a reboot: right after the first launch following `pm clear`, and whenever the process cold-started after a force-stop. When the activity was visible (F2, F3), the resulting `startForegroundService` succeeded (`START_CMD src=boot`); when the process started in the background (E3, G), it was refused with `ForegroundServiceStartNotAllowedException`. Inferred: the platform may deliver a pending boot broadcast to an app leaving the stopped state. Not verified. Consequence for FUGA: a boot receiver can run at unexpected times and must be idempotent.

## Manufacturer settings and behaviour encountered

- Battery optimization at the default setting (probe not exempt) in all runs except D3 and F1. Adaptive battery setting key not set.
- The exemption dialog (Settings, Spanish UI) as described in D2.
- Logcat shows a vendor process freezer (`moto_freezer`) freezing the cached probe process and unfreezing it for broadcasts. It did not touch the running foreground service in A to D (heartbeat continuous); it froze the process under background restriction (E3).
- A vendor security notice reported that it had checked the sideloaded probe (seen in the shade, not acted on).
- A system "overcharge protection" notice was present in the shade (charging, not investigated).
- Power saving was never turned on (`low_power` 0): not measured.

## Incidents

- **B3 screen-on events** (cause not verified): screen on for about 3.4 s at +295 s with no notification event; at +1 835 s a notification was enqueued and alerted 0.2 s before the screen turned on, and it stayed on until a sleep request at 13:33:33 not issued by the harness.
- **Probable adb hang after 14:26** during the first E run (cause not verified). The interrupted E3 left `RUN_ANY_IN_BACKGROUND` at `ignore` until the orchestrator restored it at 17:49.
- **Restore value.** The 17:49 restore and the E3 redo used `default`. The original value was `allow` (E1 trace). Under `default` the system applied the background restriction (logcat "bg restriction" in G). Inferred, not verified: this platform treats any mode other than `allow` as restricted. Consequence: the E3 redo baseline and g1a, g1b, g2 (`default`) ran restricted; G was repeated under `allow` at 18:28. Group E3 therefore shows restricted behaviour, but `default` and `ignore` cannot be separated with this data.
- Two G scripts aborted on a null `pidof` result and one dump missed the notification; reruns are the recorded data.
- Shell output was often garbled; all results were read from files.

## Limitations

- The USB cable kept the CPU awake in every run (suspended time 0). No real unplugged or in-pocket behaviour was measured.
- Forced Doze (C) is not real multi-hour Doze; the natural Doze of B3 lasted under 35 minutes.
- Single device, n = 1 to 3 per case; the procedure asked for 2 repetitions per scenario, done only for D (3 swipes) and F (3 kills).
- Battery percentages are readings, not a measurement (PoC-3).
- Power saving on, reboot (H), lock screen and long runs (hours) not measured.
- Automation taps on notification actions are fragile (PoC-7 limit).

## Verified vs inferred

Verified (observed on the device):
- `specialUse` FGS with a MIN-importance ongoing notification starts from the visible activity and runs with continuous 1 s heartbeat and 10 s polling: screen on, home, observed app in front, screen off up to 25.6 min contiguous, natural Doze `IDLE`, forced deep and light Doze, standby buckets rare and restricted (90 s), swipe from recents (with and without exemption). All with the cable connected.
- Background restriction (`ignore`, and `default` on this device) stops the running FGS within about 1 minute, refuses background starts, and refuses `startForeground()` without an exception in the app.
- Background start (shell broadcast) is refused with `ForegroundServiceStartNotAllowedException` even with `allow`; notification action start is allowed and stays foreground with `allow`.
- `START_STICKY` restarts after kill -9 (1.4 to 16.6 s, growing) and after a crash (about 65 s); none after force-stop; `am kill` does not affect it; `START_NOT_STICKY` does not restart.
- No `onTimeout` within the measured runs.
- The "detection stopped" state is detectable from the app side: status rows read `runningServices=false`, `notifActive=false` and a heartbeat age of 37 to 103 s after the stop; exit reasons are readable afterwards.

Inferred (documentation or reasoning, not verified here):
- `specialUse` has no FGS time limit on Android 15/16 (documentation lists only `dataSync`, `mediaProcessing`, `shortService`).
- The Settings "Restricted" battery option equals `RUN_ANY_IN_BACKGROUND` not `allow`.
- Behaviour unplugged, in a pocket, over hours, and with power saving on.
- Cause of the BOOT_COMPLETED deliveries without reboot.

## Verdict (proposal, to be approved)

- Success criterion ("survives the demo scenarios with the exemption; without it, the behaviour is documented"): **met for the measured scope**. The service survived every demo-like scenario, with and also without the exemption, on the cable. The behaviour without the exemption is documented above.
- Failure criterion ("terminated in the demo scenarios even with the exemption"): **not met**. The only termination by the system was the background restriction, which is a separate user setting (not tested together with the exemption; the exemption dialog and the restriction are mutually exclusive in Settings: inferred).
- Not covered: unplugged multi-hour use. This remains the main risk.

## Provisional recommendations (D10 and D12 stay OPEN)

- **D10 (`specialUse`).** Keep `specialUse` as the service type. It started, kept `types=0x40000000` and showed no timeout. Start it only from a visible activity or from a notification action; never from a background receiver (refused).
- **D12 (battery exemption).** Not required for the measured scenarios on this device. Proposal: offer it as optional for the demo and for unplugged use (to be measured in PoC-3), never mandatory. The real blocker is the "Restricted" background setting: detect it (inferred API: `ActivityManager.isBackgroundRestricted()`, not tested) and explain it.
- **4.12 ("Detection stopped" fallback).** Required and feasible. Base it on the service's own heartbeat age plus a running check, not on the result of `startForeground()`. Show "Detection stopped" when the app opens and offer a restart from the visible app; a restart action in a notification also works when the app is not restricted. Read the last exit reason for the explanation (force-stop, crash, restriction). Use `START_STICKY` (restarts in seconds after a kill); force-stop needs the person to open the app.

## Changes needed in requirements, design and decisions (list only, not applied)

1. requirements 4.12: define detection by heartbeat age (and the threshold), state that `startForeground()` success is not proof, and add the restart from a notification action and from the opened app.
2. requirements 4.1 / 15.3: the service must be started from a visible activity or a notification action; background or boot starts may be refused and must degrade to "Detection stopped".
3. requirements (onboarding, R3): detect and explain the "Restricted" background setting; the battery exemption stays optional.
4. design: SessionTracker/service adapter gets a heartbeat file or DataStore mark and a status reader; `START_STICKY`; read `ApplicationExitInfo` on start; boot receiver idempotent (unexpected BOOT_COMPLETED deliveries).
5. design: the service notification at MIN importance is accepted by the platform for `specialUse` (no change), and needs no time-limit handling for `specialUse` (inferred, keep `onTimeout` defensive).
6. decisions D10 and D12: record this evidence, keep OPEN until PoC-3 (unplugged) and PoC-5 (reboot) and owner approval.
7. CL7 / device setup guide: document the "Restricted" setting, the exemption dialog wording, and that force-stop ends detection until the app is opened.
8. poc-plan PoC-4 procedure: the `RUN_ANY_IN_BACKGROUND` restore value must be the original (`allow`), not `default`.

## Device state at the end (18:34)

Probe uninstalled (package list empty for it); `dumpsys deviceidle unforce` (light and deep ACTIVE); `dumpsys battery reset` applied, AC powered true; no probe in the deviceidle whitelist; `low_power` 0; `screen_off_timeout` 1 800 000; `stay_on_while_plugged_in` 0; wakefulness Awake. Screenshots and UI dumps that could contain other apps' content were deleted from `scratch/`.
