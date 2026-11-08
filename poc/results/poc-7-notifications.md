# PoC-7: notifications

**Status: complete for the scope run (levels, heads-up conditions, DND, notifications turned off, user-changed channel, permission flow, timings, actions, expiry up to 30 min, truncation). Not measured: lock screen (no lock on the device), audible check, visual shade under DND, cold start, reboot.** Measured on 2026-11-08 on the reference device. Provisional: D17 stays OPEN.

Data validity: the probe sources from the interrupted earlier run were reviewed and reused; no data from that run existed and none was reused. One permission run and the first publication/tap runs of this session were discarded (a script variable bug sent commands to the wrong target); only runs after the fix are reported.

Harness: `poc/notif-probe` (separate disposable Gradle project, applicationId `com.fuga.poc.notif`, no INTERNET, neutral placeholder texts only, logcat gets event names and numeric ids only). Control by `adb shell am broadcast` to an exported control receiver; scripts in git-ignored `scratch/` (`n7lib.ps1`, `n7cap.ps1`, `n7-*.ps1`). Observation: `dumpsys notification`, the system event log (`notification_enqueue`, `notification_alert` with buzz/beep/blink flags, `note_peek` = heads-up shown), the SystemUI dump (section of the shade list: HeadsUp, Alerting, Silent, Minimized), `uiautomator dump`, `getActiveNotifications()` from the probe, and a probe-private log file with device-clock timestamps. Package names of other apps appear nowhere in this sheet.

## Result record

| Field | Content |
|---|---|
| Date | 2026-11-08, about 08:40 to 11:30 local time |
| Build version | `notif-probe` debug, versionName `poc7-0.1`, built 2026-11-08 from the final sources (`N7.kt`, `Components.kt`); all data below was collected with this APK |
| Device and Android version | Motorola Edge 60 Fusion, Android 16 (API 36) |
| Conditions | AC powered, battery 78 to 97 %; screen lock removed (no keyguard); `screen_off_timeout` 1 800 000 and `stay_on_while_plugged_in` 0 unchanged; DND off at start (`zen_mode` 0, filter ALL), ringer NORMAL; automatic DND rules present and all inactive (bedtime, Moto Unplugged, driving and others); `:demo-feed` used as observed foreground app |
| Measurements | See sections 1 to 9 |
| Observed result | See section 10 |
| Conclusion | See section 11 |
| Decisions affected | D17 (open), D18 ignored expiry, D19 truncation; requirements 4.1, 7.1, 7.2, 7.3, 7.5, 7.11, 7.12, 7.13 |
| Attached evidence | Raw TSV/logs in git-ignored `scratch/` (`n7-levels.tsv`, `n7-recheck.tsv`, `n7-dnd.tsv`, `n7-pub.tsv`, `n7-taps*.tsv`, `n7-nn.tsv`, `n7-agg-out.txt`, `n7-trunc.tsv`, `n7-expiry.tsv`, `n7-long.tsv`, `n7-set4-out.txt`, `n7-set2-out.txt`, `n7-s0b-out.txt`, `n7-s0c-out.txt`). Screenshots were viewed once and deleted; UI dumps containing other apps' notifications were deleted. |

## 1. Importance levels (channel created with `setSound(null)`, `enableVibration(false)`, 3 actions, content intent)

n = 2 per cell (n7-levels.tsv), plus 1 recheck per cell (n7-recheck.tsv, n7-hu.tsv) and 1 per cell in the DND-off baseline (n7-dnd.tsv). "Peek" = the system event `note_peek`, i.e. a heads-up was shown. Alert = `notification_alert` flags buzz,beep,blink ("none" = no alert event at all).

| Level | Shade section (SystemUI) | Heads-up, screen on (demo-feed fg / probe fg / home) | Sound / vibration / light | Screen off |
|---|---|---|---|---|
| MIN | Minimized (bottom, collapsed) | no / no / no | no alert event | no peek; after wake: Minimized |
| LOW | Silent ("Silenciosas" group) | no / no / no | no alert event | no peek; after wake: Silent |
| DEFAULT | Alerting (main list) | no / no / no (0 of 7) | alert 0,0,0: no sound, no vibration, no light | no peek, alert 0,0,0, screen stayed off (Dozing); after wake: Alerting |
| HIGH | HeadsUp, then Alerting (moved within 12 s) | yes / yes / yes (7 of 7) | alert 0,0,0 | no peek, screen stayed off; after wake: Alerting |

- Visual check (one screenshot each, deleted): HIGH showed a heads-up banner over demo-feed with title, body and the three actions; DEFAULT showed nothing over demo-feed (only the status-bar icon).
- `uiautomator dump` does not capture the heads-up window on this ROM (0 of 8 attempts found the title while the system logged `note_peek`); heads-up evidence therefore comes from `note_peek` plus the SystemUI section, backed by the two screenshots.
- Lock screen: **not measured**. The device has no screen lock (keyguard never showing), so lock-screen visibility cannot be observed without changing the owner's security settings. Owner check: with a lock set, post a DEFAULT notification and look at the lock screen (notification visibility default is PRIVATE).
- Always-on display / ambient icon with the screen off: **not measured** (the wakefulness was "Dozing", no pulse event observed).
- Sound and vibration are inferred from the system alert flags, not from listening. No sound was expected and none was flagged, except the one incident in section 6.

**D17 initial hypothesis (default importance, no sound, no vibration, no reliance on heads-up), tested explicitly:** confirmed on this device. A DEFAULT channel with sound null and vibration off lands in the main (Alerting) section, raises no heads-up in any screen-on condition, has buzz=0 beep=0 blink=0, and stays in the shade until acted on (section 7 and 8).

## 2. Heads-up conditions

| Condition | DEFAULT | HIGH | Evidence |
|---|---|---|---|
| Screen on, demo-feed in foreground | no | yes | note_peek, SystemUI section, screenshot |
| Screen on, probe in foreground | no | yes | note_peek, SystemUI section |
| Screen on, home screen | no | yes | note_peek, SystemUI section |
| Screen off (Doze display state) | no | no | no note_peek; screen not woken |
| DND priority / alarms / total silence | no | no (suppressed) | section 4 |
| User turned on "Mostrar en la pantalla" (banners) for the DEFAULT channel | yes | n/a | section 6 |

Heads-up stays a system and user choice: FUGA cannot rely on it at DEFAULT, and HIGH loses it under DND and with the screen off.

## 3. Permission POST_NOTIFICATIONS (API 36, targetSdk 36)

- Fresh install (and after `pm clear`): not granted; `areNotificationsEnabled()` false; `notify()` returns normally but is silently dropped (0 active, no enqueue).
- The runtime request shows the system dialog (permissioncontroller, "Permitir" / "No permitir").
- First "No permitir": denied, flag USER_SET; a new request (after process restart) shows the dialog again. Second "No permitir": USER_FIXED; the third request shows no dialog and the result arrives denied after 132 ms.
- "Permitir": granted; the next post was active.
- `pm revoke` while a notification was active: the active notification was removed and later `notify()` calls were dropped.
- Note: re-launching the already running activity did not fire a new request; the probe process was force-stopped between requests.
- An earlier permission run in this session was contaminated (the dialog had been answered by a tap meant for another screen) and was discarded.

## 4. Do Not Disturb (`cmd notification set_dnd`, restored to off; `zen_mode` 0 verified)

n = 1 per cell (n7-dnd.tsv), demo-feed in foreground.

| Mode (zen_mode) | MIN | DEFAULT | HIGH |
|---|---|---|---|
| off (0) | Minimized, no alert | Alerting, no peek, 0,0,0 | HeadsUp |
| priority only (1) | Minimized, no alert | Alerting, no peek, 0,0,0 | Alerting, **no peek** |
| alarms only (3) | Minimized, no alert | Alerting, no peek, 0,0,0 | Alerting, **no peek** |
| total silence (2) | Minimized, no alert | Alerting, no peek, 0,0,0 | Alerting, **no peek** |

- NotificationManager marked the records as intercepted (`!priority`, `alarmsOnly`, `none`). They were still enqueued and still listed in SystemUI's shade list in every mode. Whether the DND visual policy hides them from the user's view of the shade in total silence was **not verified visually** (owner check: enable DND total silence, post, pull the shade).
- `setTimeoutAfter` and the delete intent still worked under DND total silence (section 8).

## 5. Notifications turned off for the app or the channel (Settings UI, restored)

| Case | Observed | Restored |
|---|---|---|
| App toggle "Todas las notificaciones" off | `areNotificationsEnabled()` false and POST_NOTIFICATIONS became granted=false; DEFAULT and HIGH posts dropped (no enqueue, 0 active) | Toggle on: enabled true, posts active again |
| Channel `n7_def` switch off | channel importance 0 (NONE); posts to it dropped; another channel of the app (LOW) still delivered | Switch on: importance 3, sound off |
| Permission revoked (`pm revoke`) | active notification removed, posts dropped | permission granted again |

The app can detect all three cases before posting: `areNotificationsEnabled()` and `getNotificationChannel(id).importance == IMPORTANCE_NONE`. That is what 7.12 ("not delivered") needs. `notify()` itself never throws or reports the drop.

## 6. Channel changed by the user in system settings

| Change (Settings, channel page) | Channel state read by the app | After the app calls `createNotificationChannel` again | Next post |
|---|---|---|---|
| "Silencio" | importance 2 | still 2 (the app cannot override) | Silent section, no alert |
| back to "Ajuste predeterminado" | importance 3, **sound = default ringtone** | not tested | not posted in this state before S4 |
| "Mostrar en la pantalla" (banners) on | importance 4, sound default | not tested | **heads-up and beep=1** |
| banners off again | importance 3, sound default | | |

- The platform keeps the user's choice; recreating the channel does not undo it (7.2 holds without any extra code).
- Choosing "Ajuste predeterminado" in Settings re-enables the default notification sound even though the app created the channel with no sound. **Incident: one notification sound played** during the banner test (about 10:24 local time). It was not intended; the probe was then reset with `pm clear` and the channels recreated silent. All other posts in this PoC had no sound flag.

## 7. Timings (target 2 s each)

Publication (n = 20, DEFAULT, home screen, process warm; device clock for all stamps):

| Interval | n | min | median | max (ms) |
|---|---|---|---|---|
| `notify()` call to return | 20 | 3 | 4.5 | 10 |
| `notify()` start to `notification_enqueue` in the system | 20 | 3 | 5 | 10 |
| `notify()` start to record visible in `dumpsys notification` (upper bound: includes the shell `am broadcast` return and the first dumpsys; the record was already present at the first poll in 20 of 20) | 20 | 103 | 121 | 152 |

One HIGH sample (n = 1): enqueue to `notification_alert` 209 ms, enqueue to `note_peek` 400 ms.

Tap to effect (DEFAULT, shade expanded with `cmd statusbar expand-notifications`, tap by `input tap` on the node from `uiautomator dump`; the start stamp is taken on the device just before `input tap`, so the values include the `input` command start-up and are upper bounds):

| Action | taps | fired | removed after firing | tap to event, min / median / max (ms) |
|---|---|---|---|---|
| Content tap to OptionsActivity `onResume` | 37 | 9 | 9 of 9 | 110 / 134 / 191 |
| "View options" to OptionsActivity `onResume` | 18 | 8 | 8 of 8 | 87 / 124 / 138 |
| "Later" to broadcast received | 9 (+7 untimed debug taps, all fired) | 5 (+7) | 5 of 5 | 56 / 62 / 79 |
| "Not now" to broadcast received | 14 | 4 | 4 of 4 | 56 / 81.5 / 95 |
| Swipe away to delete intent received | 11 | 4 | 4 of 4 | 181 / 187.5 / 194 |

- Every tap that fired met the 2 s targets with a wide margin (max 194 ms). Process warm in all cases; a cold start was **not measured**.
- Many injected taps did nothing: for the missed content taps ActivityTaskManager logged no activity start at all and the notification stayed, i.e. SystemUI did not treat the injected tap as a click (shade still settling or touch rejection). This is a limit of the automation, not of the PendingIntents; every PendingIntent that fired worked. Owner check: tap each action by hand a few times.
- The content intent and "View options" open the options Activity; the Activity cancels the notification (auto-cancel also on). "Later" and "Not now" call `cancel(id)` in the receiver; they did not fire the delete intent. Swipe fired the delete intent.

## 8. Expiry ("ignored", D18) and process death

`setTimeoutAfter` with the delete intent as the detection mechanism (n = 1 each, n7-expiry.tsv):

| Case | Notification gone from dumpsys | Delete intent received (after post) |
|---|---|---|
| timeout 15 s | between +14.0 and +16.2 s | +15.04 s |
| timeout 60 s | between +59.2 and +64.7 s | +60.05 s |
| timeout 15 s, probe process killed 1 s after posting | between +12.9 and +15.3 s | +15.31 s (system restarted the process to deliver it) |
| timeout 15 s, DND total silence | (presence column not reliable for this case) | +15.06 s |
| no timeout, process killed | still present; `getActiveNotifications()` from the restarted process listed it (n = 1) | n/a |
| `am force-stop` | removed | not delivered |

- The delete intent fires both on timeout and on user swipe and carries no reason. Both cases map to "ignored" in 7.11, so the distinction is not needed. App-side `cancel()` (options, Later, Not now) did not fire it.
- Force-stop (and app update or data clear) removes the notification without any callback: the record would stay "published" without a response. The service needs a reconciliation step at start (compare open Invitations with `getActiveNotifications()`).
Long unattended run (n = 1 each, n7-long.tsv; three DEFAULT notifications posted together from the home screen at about 10:43, nobody touched the phone, AC powered; the screen went off by the owner's 30-minute timeout before the end, final wakefulness Dozing):

| Notification | Delete intent received | Present in `getActiveNotifications()` |
|---|---|---|
| timeout 10 min | +600.03 s | until the sample before; absent after |
| timeout 30 min | +1 800.01 s | until the sample before; absent after |
| no timeout | none | yes at every sample, last at +2 133 s |

- **Longest unattended duration observed: 2 133 s (35.6 min)** for a notification without timeout; it was still present at the end. Longest timeout observed firing: 30 min, accurate to 12 ms, still delivered after the screen had gone off (the off time was not logged precisely).
- `getActiveNotifications()` also listed an extra entry with id 0 on the same channel whenever 3 or more probe notifications were active (also seen earlier with 3). It looks like the system auto-group summary; the cause was **not verified**. Reconciliation code must ignore ids it did not post.
- Hours-long expiry, Doze deep idle and battery saver during a pending timeout: **not measured**.

## 9. Truncation and long text (160 / 200 characters)

Body built from neutral words, ending with the marker `END` (n7-trunc.tsv). `uiautomator` text attribute and the screenshot (viewed, deleted).

| Body | Style | Shade first view (expanded, newest) | Collapsed |
|---|---|---|---|
| 160 chars | plain | 2 lines, ellipsized (node height 109 px) | 1 line, ellipsized "…chec…" |
| 160 chars | BigText | full text, about 4 lines (221 px), END visible | 1 line, ellipsized |
| 200 chars | plain | 2 lines (109 px) | 1 line |
| 200 chars | BigText | about 5 lines (277 px) | 1 line |

- The platform never cuts the string: the node text was 160 or 200 characters in every state, the cut is visual. So the 160-character limit (D19, 7.3) must be applied by FUGA itself before posting; the check of the "…" rule belongs to the Template unit tests, not to the platform.
- With BigTextStyle a 160-character body is fully readable when expanded. Collapsed, only about 40 characters of the first line show, so the Intention should come early in the body.
- Newest notification is shown expanded at the top of the shade on this ROM.

## 10. Not measured

- Lock screen visibility (no screen lock on the device).
- Real perceived sound and vibration (inferred from system flags; nobody listened).
- Visual shade content under DND total silence.
- Cold-start latency of the options screen.
- Behaviour after reboot, app update, battery saver.
- The persistent service notification at minimum importance (PoC-4 scope; only the MIN channel of the probe was observed: Minimized section, no alert).

Open risks: a Person (or the owner during the demo) who taps "Default" in the channel settings gets a sound back; other ROMs or a future Motorola update may treat DEFAULT differently; force-stop loses the response; the automated tap hit rate says nothing about real finger taps, which still need a manual check.

Device state at the end: probe uninstalled (channels and permission gone with it), Settings and demo-feed force-stopped, DND off (`zen_mode` 0, filter ALL), ringer NORMAL, `screen_off_timeout` 1 800 000 and `stay_on_while_plugged_in` 0 unchanged, screen awake on the home screen, no temporary files left on the device.

## 11. Provisional recommendation (D17 stays OPEN)

- **Invitation channel: DEFAULT importance, `setSound(null)`, `enableVibration(false)`, no heads-up requested.** The D17 initial hypothesis is confirmed on the reference device: visible in the main section of the shade, no heads-up, no sound, no vibration, no light, and it stays until acted on (35.6 min observed). LOW is a valid fallback but puts the Invitation in the collapsed "Silent" group at the bottom of the shade (less visible); MIN hides it further; HIGH gives heads-up, which D17 does not want and which DND and screen-off suppress anyway.
- **Do not rely on heads-up** in the demo: it appears only at HIGH, or when the Person enables banners for the channel.
- **Ignored detection:** `setTimeoutAfter(expiry)` plus a delete intent works (timeouts 15 s to 30 min fired within 0.1 s; delivered with the process dead and under DND total silence). Swipe also fires the delete intent; both are "ignored". The expiry value itself (D18) is a product choice: this PoC shows that any value up to at least 30 min is honoured. Force-stop and data clear give no callback: reconcile at service start.
- **Not delivered (7.12):** check `areNotificationsEnabled()` and the channel importance before posting; `notify()` gives no signal.
- **Truncation:** FUGA must cut to 160 characters itself; use BigTextStyle so that the expanded view shows the full body.
- **Timings:** publication well under the 2 s target (enqueue median 5 ms, visible in dumpsys at most 152 ms); options screen from a tap at most 191 ms (warm process).
- Success criterion (proposal): met for "a level visible without being intrusive and not depending on heads-up", "ignored detectable with a documented expiry", "truncation possible at 160". The 160-character cut is FUGA's responsibility, not the platform's.

Changes suggested for the specs (list only; not applied here, owner approval needed):
- decisions.md D17: record the evidence and propose closing with DEFAULT, no sound, no vibration (owner decides).
- requirements.md 7.2: note that choosing "Default" in system settings re-enables the default sound; FUGA must not fight it (consistent with 7.2), and the demo setup guide should say so.
- requirements.md 7.11 / D18: mechanism = `setTimeoutAfter` + delete intent; add reconciliation of open Invitations with `getActiveNotifications()` at service start (force-stop gives no callback); fill the expiry value.
- requirements.md 7.12: detection by `areNotificationsEnabled()` and channel importance before posting; the app-level toggle also revokes POST_NOTIFICATIONS on API 36.
- requirements.md 7.3 / design Templates: truncation is done by FUGA, BigTextStyle for the expanded view, Intention early in the body (collapsed view shows about 40 characters).
- requirements.md 7.1 and 7.5: targets can stay at 2 s; measured values are far below.
- design.md NotificationPublisher: ignore notification ids it did not post (auto-group summary id 0 seen).
