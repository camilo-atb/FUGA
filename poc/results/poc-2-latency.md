# PoC-2: detection latency

**Status: complete for the scope run (screen-on latency series, screen-off poll behavior, race at the Threshold, one real 15-minute run). Not measured: Room write, provider call, battery cost, Doze/service survival (PoC-4).** Measured on 2026-11-07 on the reference device. Provisional: D2 stays open.

Harness: `poc/usage-probe` (`poc2.ps1`, `an2.py`). The probe polls `queryEvents(cursor, now)` at a fixed interval in a foreground service, runs the D2 tracker online (continuous use of Observed_App (demo-feed), screen off ends the Session), and records when the Threshold is considered met and when `NotificationManager.notify()` returned for a test notification. Raw captures: git-ignored `scratch/raw/`. Package names appear nowhere in this sheet or in logcat.

## 1. Definitions

- **Ground truth, instant Threshold is met** = timestamp of the Session-start event (`ACTIVITY_RESUMED` of Observed_App, device clock) + Threshold. The scripted command time differs from the start event by about 60 ms (PoC-1) and is not used in the tables.
- **Instant detected** = `System.currentTimeMillis()` in the poll tick that first finds `now - sessionStart >= Threshold`.
- **Latency** = detected minus ground truth. Both come from the device clock, so there is no cross-clock skew in these numbers.
- **Event delivery lag** = tick time minus event timestamp, for every event the reader saw.
- **notify() return - detect**: time for `NotificationManager.notify()` to return. It is **not** the time to heads-up display (PoC-7, not run).
- Percentiles: 95th, linear interpolation. The plan asks for the 90th; it was not computed. With n = 5 to 10, p95 is near the maximum and is indicative only.

## 2. Conditions

Motorola Edge 60 Fusion, Android 16 (API 36). Screen lock removed. AC powered, battery 79 to 80 % (status "not charging", held at 80 % by Motorola adaptive charging; one snapshot at 79 % "charging"; 43 start/end snapshots checked), temperature 25 to 29 degrees C. `low_power` 0, adaptive battery setting absent on this ROM, app standby on, probe and Observed_App not on the Doze whitelist (default per-app optimization), `RUN_ANY_IN_BACKGROUND` default allow, Doze `deep`/`light` ACTIVE at the start and end of every run. Probe is a `specialUse` foreground service, minimum-importance ongoing notification. `screen_off_timeout` 1 800 000 and `stay_on_while_plugged_in` 0 unchanged. Per-run snapshots: `scratch/raw/poc2-*-cond.json`.

Tolerance parameter in the PoC-2 runs was 2 000 ms (script default). It does not affect the latency (the Session was continuous), but the Session-end reason in these captures is not the 30 s one; the 30 s rule is validated in PoC-1.

Probe APK: built 16:47 from the final `ProbeService.kt` (16:45). The 15 s series up to interval 30 000 were run earlier the same day with the same APK; the 60 s series, 60 000 interval, screen-off, race and the long run were run in the second session (20:50 to 21:55) with the same APK.

## 3. Latency, Demo_Mode Threshold 15 s, screen on, app in the foreground (all ms)

| Interval | n | min | median | mean | p95 | max |
|---|---|---|---|---|---|---|
| 250 | 10 | 16 | 131 | 130 | 232 | 242 |
| 1 000 | 10 | 101 | 348 | 482 | 959 | 977 |
| 2 000 | 10 | 100 | 1 459 | 1 218 | 1 770 | 1 793 |
| 5 000 | 10 | 163 | 1 842 | 2 114 | 4 517 | 4 679 |
| 10 000 | 10 | 522 | 5 517 | 5 226 | 9 448 | 9 747 |
| 15 000 | 10 | 1 814 | 10 170 | 9 166 | 14 419 | 14 495 |
| 30 000 | 7 | 1 914 | 13 458 | 13 388 | 24 280 | 26 064 |
| 60 000 | 5 | 13 710 | 39 534 | 37 035 | 57 449 | 59 740 |

Notes: the 30 000 series was interrupted at rep 8 in the first session, so its 7 complete reps were reused (n = 7, not 10). The 60 000 series was reduced to n = 5 to save time (the poll then has only about 7 ticks per run).

Per-rep values (ms) for the intervals that matter for the demo: 1 000: 977, 289, 341, 172, 869, 356, 938, 185, 595, 101. 2 000: 1653, 1793, 1691, 1265, 100, 707, 1079, 428, 1723, 1741. 5 000: 4679, 163, 313, 1240, 2042, 2588, 1641, 3790, 361, 4320.

Reading: latency is bounded by the interval (max stays at or below interval plus about 100 ms) and its median is about half the interval, as expected for an unsynchronized poll. Tick scheduling is accurate (lateness median 1 ms, p95 3 ms, max 7 ms; monotonic scheduling), so the interval dominates, not the platform.

## 4. Latency, normal-mode surrogate Threshold 60 s (n = 5 each, ms)

| Interval | min | median | mean | p95 | max |
|---|---|---|---|---|---|
| 1 000 | 260 | 594 | 597 | 878 | 913 |
| 5 000 | 771 | 2 476 | 2 457 | 4 248 | 4 600 |
| 10 000 | 4 115 | 4 742 | 4 797 | 5 292 | 5 292 |

Same bounded-by-interval behavior as with 15 s: the latency does not depend on the Threshold value (compare 1 000: median 348 vs 594; 5 000: 1 842 vs 2 476; differences are within the phase spread with n = 5).

## 5. Real default Threshold, 15 minutes (one run, interval 5 000 ms, screen on, AC)

Measured once, n = 1: Session of 920 s, Threshold met detected **4 091 ms** after the 15-minute instant (within the 5 s interval). `notify()` returned 73 ms after detection (the first `notify()` of the process; 3 to 19 ms in the later 15 s runs). 190 poll ticks over 953 s: lateness median 1 ms, max 3 ms; query cost median 10 ms, max 18 ms. No missed detection and no anomaly. One run does not give a distribution; the latency is only claimed to be below the interval. Screen-off or Doze during 15 minutes was **not measured**.

## 6. Screen on vs screen off

Screen off for 90 s with the Observed_App in the foreground first, screen turned on again afterwards; n = 3 per interval (AC powered, device not in Doze during these 90 s).

| Interval | Ticks while screen off | Gap between ticks (ms) | Lateness (ms) |
|---|---|---|---|
| 1 000 | 263 in 3 reps (89, 89, 88; expected about 88) | min 997, median 1 000, max 1 004 | median 1, max 4 |
| 5 000 | 50 in 3 reps (18, 18, 17; expected about 18) | min 4 997, median 5 000, max 5 003 | median 2, max 4 |

The foreground service kept polling at the configured cadence with the screen off; no tick was skipped. Events in the off period: `SCREEN_NON_INTERACTIVE` at +34..99 ms, `ACTIVITY_PAUSED(Obs)` at +487..607 ms after it, `ACTIVITY_STOPPED` about 60 ms later; on wake `SCREEN_INTERACTIVE` and `ACTIVITY_RESUMED(Obs)` about 190 ms apart. Seen by the reader within one interval (lag up to 4.7 s at 5 000, up to 0.94 s at 1 000). Behavior beyond 90 s, deep Doze and battery-saver are PoC-4/PoC-3 and **not measured**.

## 7. Race: screen off about 1 s before the Threshold is met (Threshold 15 s, n = 5 per interval)

Screen-off event at +13.9 to +14.1 s after the Session start in every rep.

| Interval | Detections despite the screen being off | Screen-off event lag at the reader (ms) |
|---|---|---|
| 1 000 | 0 / 5 | 95 to 985 |
| 5 000 | 0 / 5 | 28 to 4 433 |
| 10 000 | 0 / 5 | 177 to 9 958 |

No false "Threshold met" was produced. The tracker applies all events returned by the query before checking the Threshold in the same tick, so a screen-off that happened before the Threshold is honored as long as its event is already queryable at that tick. In these 15 reps it always was (maximum lag 9 958 ms at a 10 s interval, i.e. within one interval). A late event beyond one interval was never seen, but is not excluded.

## 8. Event delivery lag (tick time minus event timestamp), screen on

| Interval | n events | min | median | p95 | max |
|---|---|---|---|---|---|
| 250 | 64 | 3 | 141 | 234 | 241 |
| 1 000 | 67 | 61 | 587 | 968 | 994 |
| 2 000 | 62 | 3 | 785 | 1 764 | 1 998 |
| 5 000 | 65 | 4 | 2 031 | 4 760 | 4 965 |
| 10 000 | 62 | 321 | 4 606 | 9 615 | 9 985 |
| 15 000 | 59 | 1 120 | 6 991 | 14 319 | 14 493 |
| 30 000 | 49 | 2 725 | 15 526 | 28 965 | 29 664 |
| 60 000 (T=15 s) | 31 | 2 926 | 28 698 | 54 518 | 54 531 |

The system makes events available within a few milliseconds (minimum 3 ms with a 250 ms poll); the lag in the table is the poll phase. The system never held an event back by more than one polling interval in any series.

## 9. Cost and anomalies

- One cursor-based query plus iteration: median 5 to 12 ms across intervals, p95 10 to 23 ms, max 55 ms (one outlier at a 1 000 ms interval, 60 s Threshold). A full 10-day query is about 0.12 s (PoC-1).
- Battery and CPU: **not measured** (PoC-3). Duty cycle estimate from query cost only: about 0.6 % at 1 000 ms and about 0.1 % at 10 000 ms (median 6 ms and 10 ms); this is arithmetic from the measured cost, not a battery measurement.
- No missed detection and no skipped tick in the complete runs; no probe crash was observed. One run in the first session (30 000, rep 8) was cut short when the earlier agent run was cancelled.

## 10. Clock source and skew risk

- `UsageEvents.Event.timeStamp` is wall-clock (epoch) milliseconds written by the system; the probe's `currentTimeMillis`, the adb `date +%s%3N` marks and the Threshold arithmetic all use that same device clock, so no skew enters these numbers.
- Tick scheduling uses `SystemClock.elapsedRealtime` (monotonic) and is independent of wall-clock changes.
- Risk: if the user or the network changes the wall clock (manual change, NTP step, timezone does not matter for epoch) during a Session, `now - sessionStart` and the event timestamps are no longer comparable. A wall-clock jump during a run was **not measured**. Recommended mitigation: compute durations from event timestamps only (event-to-event), use the monotonic clock only for scheduling, and treat a negative or implausibly large jump as a Session break.

## 11. Not measured

- Room History write (target 500 ms) and provider call (target 500 ms): **not measured** (not built). The definitive check is the JVM unit test in the implementation tasks.
- Heads-up display time of the notification: PoC-7, not run.
- Doze, App Standby bucket effects over hours, service survival, battery cost: PoC-4 / PoC-3, not run.
- Unplugged device (battery state "discharging"): **not measured**; all runs were on AC at 80 %.
- Screen off beyond 90 s; real 15-minute Session with the screen off.

## 12. Provisional recommendation (D2 stays open)

- **Demo_Mode (Threshold 15 s):** a viable interval exists. 1 000 ms gives latency at most 977 ms (6.5 % of the Threshold), 2 000 ms gives at most 1 793 ms (12 %). 5 000 ms gives up to 4.7 s (31 %), which still arrives during the Session but is visibly late. Recommended: 1 000 ms in Demo_Mode only.
- **Normal mode (Threshold 15 min default):** any interval up to 10 s adds under 1.1 % to the Threshold (max 9.7 s of 900 s). Recommended provisional 10 000 ms, pending PoC-3 (cost) and PoC-4 (service survival). 5 000 ms is an acceptable alternative.
- **Tolerance 30 s, screen off ends the Session:** confirmed applicable (PoC-1 and Race above); the polling interval only delays the decision, not the duration, because the duration comes from event timestamps.
- Intervals 30 000 and 60 000 ms are not compatible with a 15 s Demo Threshold (latency up to 26 s and 60 s, i.e. longer than the Threshold itself).
