# PoC-1: UsageEvents and Session reconstruction

**Status: complete for the scope run on 2026-11-07 (reference device). Provisional: D2 stays open.** Not measured items are listed in section 7. Captured in two sessions (first 17:10 to 18:05, reused after validity check; second 20:50 to 21:55 for PoC-2 only).

Disposable harness: `poc/usage-probe` (probe APK, no INTERNET, labels only: Observed_App (demo-feed), second app (system Settings), probe itself, system, other). Raw captures stay in git-ignored `scratch/raw/`. No package name is written in this sheet or in logcat.

## 1. Conditions

| Item | Value |
|---|---|
| Device | Motorola Edge 60 Fusion, Android 16 (API 36) |
| Screen lock | removed (`locksettings get-disabled` = true; `isKeyguardShowing=false` recorded at the start of every run). Consequence: no `KEYGUARD_SHOWN/HIDDEN` events were produced, so their behavior with a lock is **not measured**. |
| Battery | 79 to 80 %, AC powered, status "not charging" (4) in almost all snapshots because Motorola adaptive charging holds 80 % (43 snapshots checked; temperature 25 to 29 degrees C) |
| Power saving (`low_power`) | 0 |
| Adaptive battery | setting not present on this ROM (`null`) |
| App standby | enabled (1). Probe bucket 10 (active); Observed_App bucket 40 (rare) before first launch, 10 after |
| Per-app battery optimization | probe and Observed_App not on the Doze whitelist (default optimized); `RUN_ANY_IN_BACKGROUND` = default allow |
| Doze state | `deep` and `light` = ACTIVE (screen off periods are short; Doze is PoC-4) |
| Probe build | debug APK built 16:47, source `ProbeService.kt` last changed 16:45, so APK = final source |
| Data validity | all captures used here were taken after the lock was removed and with this APK (check: `lock_disabled=true` in every `*-cond.json`). Smoke capture (16:49) is not used. |
| Reader | foreground service polling `queryEvents(cursor, now)` every 1 s (PoC-1), in memory, labels only |
| Ground truth | device-clock timestamp (`date +%s%3N`) taken immediately before each scripted adb command |

## 2. Events actually delivered (all PoC-1 captures, reps pooled)

| Event type | Observed | Notes |
|---|---|---|
| `ACTIVITY_RESUMED` | yes | Observed_App 136, second/other 103, probe 12 |
| `ACTIVITY_PAUSED` | yes | Observed_App 131 (5 fewer than RESUMED: see section 4, S10) |
| `ACTIVITY_STOPPED` | yes | one per activity that leaves the screen, about 0.4 to 0.8 s after PAUSED |
| `SCREEN_INTERACTIVE` / `SCREEN_NON_INTERACTIVE` | yes (48 / 48) | package label "android" |
| `STANDBY_BUCKET_CHANGED` | yes | noise for Session purposes |
| `NOTIFICATION_SEEN`, `NOTIFICATION_INTERRUPTION` | yes | appear with shade expansion and with the probe's own test notifications |
| `FOREGROUND_SERVICE_START/STOP`, `USER_INTERACTION` | yes (rare) | not needed |
| `KEYGUARD_SHOWN/HIDDEN` | **not delivered** | no lock on the device; not measured with a lock |
| `ACTIVITY_DESTROYED`, `CONFIGURATION_CHANGE`, `DEVICE_SHUTDOWN/STARTUP` | not observed | |

Timing of the events relative to the scripted command (median, n = reps):

| Action | Events (offset from command, ms) |
|---|---|
| Launch Observed_App | PAUSED(previous) +61..68, RESUMED(Obs) +64..70, STOPPED(previous) +400..640 |
| Switch Observed_App -> second app / probe | PAUSED(Obs) +63..81, RESUMED(other) +67..83, STOPPED(Obs) +640 |
| Home press | PAUSED(Obs) +53..61, RESUMED(launcher) +46..61, STOPPED(Obs) +500 |
| Screen off with Observed_App in foreground | SCREEN_NON_INTERACTIVE +51..54, then PAUSED(Obs) +543..550 (about 0.5 s **after** the screen-off event), STOPPED +596..676 |
| Screen on (no lock) | SCREEN_INTERACTIVE +34..45, then RESUMED(Obs) +60..250. The app that was in the foreground is resumed again, so a new Session starts at screen on if the Observed_App was foreground. |

Event timestamps are device wall-clock milliseconds (`System.currentTimeMillis` domain).

## 3. Scenarios (n per scenario; script `poc1.ps1`, parts A, B, E)

| Scenario | n | Result |
|---|---|---|
| S1 continuous use, 5 min of Observed_App, swipes every 20 s | 2 scripted sessions in the pooled table (part A, ~196 s) | one Session each, duration error 17 and 192 ms |
| S1b 60 s of use ending with screen off | 5 (part A, 1 lost mark) + 2 (part E) = 6 used with ground truth in the pooled table | duration error up to 39 ms (5 reps in the by-scenario row: min 1, median 17, max 39 ms) |
| S2 Observed_App <-> probe app, gaps about 3 s | 5 switches (part A) + 5 (part E), each block is one Session | PAUSED(Obs) then RESUMED(self), then RESUMED(Obs): inside tolerance, Session continues |
| S3 Observed_App <-> second app (system Settings), gaps about 3 s | 5 switches (part A) + 5 (part E) | same pattern; the second app's RESUMED carries a different system-package label than expected (see section 7) |
| S4 Home press and return, 5 s away | 5 | PAUSED(Obs) and RESUMED(launcher) within 1 ms of each other; Session continues |
| S5 screen off with Observed_App foreground, then on | 5 | Session ends at SCREEN_NON_INTERACTIVE; new Session at screen on |
| S6a notification shade pulled down 4 s | 5 | **no PAUSED event for the Observed_App**; only NOTIFICATION_SEEN/INTERRUPTION (2 of 5): Session unaffected |
| S6b quick settings 4 s | 5 | no PAUSED event; Session unaffected |
| S6c recents screen 4 s | 5 | PAUSED(Obs) +549, RESUMED(launcher) +75, then RESUMED(Obs) on return: seen as a leave of about 4 s |
| S6d dialer UI opened 4 s (`ACTION_DIAL`) | 5 | PAUSED(Obs) +57, RESUMED(other) +61: seen as a leave of about 4 s |
| S7 leave (Home) and return after 10, 25, 28, 30, 32, 35, 45 s | 3 each (21) | see tolerance table |
| S8 reader stopped cleanly, reopened with stored cursor | 5 | section 5 |
| S9 reader process killed (`am force-stop`), restarted with stored cursor | 5 | section 5 |
| S10 Observed_App force-stopped while in foreground | 5 | section 4 |

**Brief interruption: what adb can simulate.** adb simulated: notification shade and quick settings expansion (`cmd statusbar`), recents key, opening the dialer UI (`am start ACTION_DIAL`). A real incoming call (telephony ringing, in-call UI, audio focus) **cannot** be simulated with adb on this unrooted device and is **not measured**. The dialer UI case is a partial proxy only.

### Tolerance (30 s) applied from event timestamps (S7)

Gap = time between `ACTIVITY_PAUSED(Obs)` and the next `ACTIVITY_RESUMED(Obs)` (from the events, not from the script).

| Script gap | Event gaps (ms), n=3 | Outcome (tolerance 30 000 ms, rule: gap <= tolerance continues) |
|---|---|---|
| 10 s | 10 252, 10 961, 10 192 | continued 3/3 |
| 25 s | 25 255, 25 218, 25 210 | continued 3/3 |
| 28 s | 28 225, 28 228, 28 277 | continued 3/3 |
| 30 s | 30 205, 30 217, 30 198 | split 3/3 (the realized gap is about 200 ms above 30 000) |
| 32 s | 32 333, 32 766, 32 240 | split 3/3 |
| 35 s | 35 493, 35 218, 35 267 | split 3/3 |
| 45 s | 45 204, 45 193, 45 395 | split 3/3 |

Gaps between 28.3 s and 30.2 s were not produced, so behavior exactly at 30 000 ms is **not measured** (the rule is deterministic given the timestamps).

## 4. Session reconstruction vs scripted ground truth

Online tracker in the probe (continuous use of Observed_App, 30 s tolerance, screen off ends the Session, leave = `ACTIVITY_PAUSED(Obs)`), compared with the sessions derived from the scripted marks. Sessions with a lost or contaminated ground-truth mark were excluded (2 in part A, replaced by part E).

| Quantity | n | min | median | mean | p95 | max |
|---|---|---|---|---|---|---|
| \|duration error\| (ms) | 51 | 0 | 30 | 81 | 200 | 204 |
| tracker START minus command time (ms) | 51 | 48 | 81 | 133 | 250 | 260 |
| tracker END minus command time (ms) | 51 | 33 | 52 | 53 | 67 | 82 |

Ending reasons: SCREEN_OFF 39, TOLERANCE_EXPIRED 12. All 51 matched sessions have the right start, end and reason. Tracker decision delay after a screen-off event (median 710 ms, p95 4 148 ms, max 6 569 ms) is poll-phase plus the 1 s poll in this harness. A TOLERANCE_EXPIRED decision is taken 30 065 to 30 958 ms after the leave.

**S10, Observed_App force-stopped (n = 5).** Force-stopping the app while it is in the foreground produces `ACTIVITY_STOPPED(Obs)` at +38..56 ms and `ACTIVITY_RESUMED(launcher)` at +48..62 ms, but **no `ACTIVITY_PAUSED(Obs)`**. A tracker that only looks at PAUSED keeps the Session open (5/5) until the screen turns off (about 40.3 s later). A tracker must also treat `ACTIVITY_STOPPED(Obs)` or any `ACTIVITY_RESUMED` of a different package as the end of foreground use.

## 5. Reader closed and reopened; process killed (S8, S9)

Method: poll run a, outage (events happen while no reader runs), poll run b with the stored cursor, then an independent full dump of the window to compare.

| | S8 clean stop (n=5) | S9 process killed (n=5) |
|---|---|---|
| Outage with no reader | 18.6 to 24.8 s (resume gap) | 18.6 to 20.5 s |
| Events in the window (dump) | 27 or 28 | 27 |
| Events lost (in dump, not in run a union run b) | 0 in 4 reps; 1 in rep 5 (a `NOTIFICATION_INTERRUPTION` of the probe itself, not of the Observed_App) | same: 0 in 4 reps, 1 in rep 5, same event type |
| Duplicates | exactly 1 per resume (the event at the cursor timestamp is returned again) in 5/5 | 1 per resume, 5/5 |

Reading: `queryEvents(from, to)` is inclusive of `from`, so the event stored as cursor is returned again after a restart; the reader de-duplicates by (timestamp, type, package). Persisting the cursor in SharedPreferences on every tick survived `am force-stop` (the cursor was read after the kill). Missing events at the outage: none for Observed_App or screen events, because the system keeps events independent of the reader. The unexplained single missing probe-own event in rep 5 of each series is recorded as an anomaly, not explained.

## 6. Temporal depth of `queryEvents` (H11)

| Window | Events returned | Oldest event returned (age) | Query + iterate time |
|---|---|---|---|
| last 1 day | 5 292 | 23.94 h | 38 ms |
| last 3 days | 11 773 | 71.95 h | 123 ms |
| last 7 days | 24 244 | 167.78 h | 109 ms |
| last 9 days | 29 779 | 215.93 h | 130 ms |
| 10 days or more, from epoch 0 | 31 950 | **229.85 h (9.6 days)** | 116 to 141 ms |
| only older than 7 days | 7 706 | 229.85 h | 47 ms |
| only older than 10 days | 0 | none | 0.6 ms |

On this device the oldest event returned is 9.6 days old and nothing older than 10 days exists, so the retention seen here is about 9.6 days (single device, single moment, not a guarantee; other devices and Android versions are **not measured**). The full-history query returns about 32 000 events in about 0.12 s. A cursor-based 1 s poll costs median 5 to 7 ms per query (1.5 to 34 ms range).

## 7. Limitations and open points

- No screen lock (owner removed it): KEYGUARD events and unlock flows are **not measured**.
- Real incoming call, split screen, picture-in-picture, a second user, work profile and a third-party app are **not measured**. Only `:demo-feed` was observed.
- Event delivery lag (time between the event timestamp and the moment the reader sees it) is bounded by the poll interval; see PoC-2.
- Part A lost one ground-truth mark for S1b (rep 2) and S6d (rep 0) because a reader held the marks file; S1b reps 6 and 7 and S2/S3 were re-run in part E. The pooled table uses 51 sessions.
- The second app (system Settings) produced events labelled "other", not the Settings label. A check after the run shows that launching the Settings component brings to the front a Settings task whose top activity belongs to a different system package (a Settings helper package), so the events are attributed to that package. A Session tracker must therefore not assume that the launched app and the app named in the event are the same. Event pattern is identical to an ordinary app switch.
- Single device, single OS build.

## 8. Result for the PoC-1 criterion (proposal, not decided)

Every scenario produced an explainable reconstruction, and both D2 targets (30 s tolerance, screen off ends the Session) can be applied from the delivered events with an error up to about 200 ms in duration. One scenario (S10, app killed) needs an additional rule (leave = PAUSED, or STOPPED of Observed_App, or RESUMED of another package). Proposal only, to be approved. Screen lock, real calls, other devices and third-party apps remain **not measured**.

## 9. Events chosen for the SessionTracker and provisional Session definition (proposal, D2 open)

Events used: `ACTIVITY_RESUMED` and `ACTIVITY_PAUSED` of the Observed_App (start, leave, return), `ACTIVITY_RESUMED` of any other package and `ACTIVITY_STOPPED` of the Observed_App (leave when no PAUSED is delivered, S10), `SCREEN_NON_INTERACTIVE` (ends the Session) and `SCREEN_INTERACTIVE` (the next RESUMED of the Observed_App starts a new Session). Ignored: `STANDBY_BUCKET_CHANGED`, `NOTIFICATION_*`, `FOREGROUND_SERVICE_*`, `USER_INTERACTION`. `KEYGUARD_*` is not required on this device (not measured with a lock).

Definition: a Session is continuous foreground use of the same Observed_App. A leave shorter than or equal to 30 s (event timestamp of the return minus the leave) continues the Session; a longer leave ends it at the leave timestamp. Screen off ends it at the screen-off timestamp. Duration comes from event timestamps only, so the polling interval does not change it. Shade and quick settings do not produce a leave.
