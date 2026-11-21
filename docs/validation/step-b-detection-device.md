# Step (b) detection chain, device validation

Reference device: Motorola Edge 60 Fusion, Android 16 (single device). Results are provisional and observed, not guaranteed. D2, D10, D12 and D17 stay OPEN.

## B1, 16 Nov 2026

### Method
- The build was installed with `adb install -r` on 15 Nov 2026 (data kept). Migration 3 to 4 was verified then: `user_version` 4, the Intention, observed app and 5 Space rows unchanged byte for byte, empty checkpoint table, `foreign_key_check` empty, `integrity_check` ok, no crash.
- On 16 Nov a script on the PC read a read-only copy of the database about every 5 s (checkpoint: heartbeat age, cursor age, open Sessions with start, tolerance flag and duration). The system event log was read with adb (`screen_toggled`, `am_kill`, `am_stop_idle_service`, `wm_task_removed`).
- Observed apps during the test: the own demo feed (`:demo-feed`) and the other observed app.
- The USB cable was connected for the whole session.
- FUGA's notification permission was NOT granted, so the service notification could not be seen (not checked).

### Build
Commit 927e6f6 (B1):
- Real UsageEvents source; non-observed apps are anonymised in memory.
- MonitorLoop with a persisted cursor and tracker state saved in one Room transaction (Room 3 to 4, table `monitor_checkpoint`).
- `specialUse` MonitorService with a heartbeat every tick. Polling 10 s (PROVISIONAL), tolerance 30 s (PROVISIONAL), staleness limit 30 s.
- Home detection states: Active, Stopped (with exit explanation), Restricted, Permission missing. ApplicationExitInfo explanation.
- Permissions in the APK: PACKAGE_USAGE_STATS, POST_NOTIFICATIONS, NFC, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SPECIAL_USE, plus androidx's private DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. No INTERNET, no RECEIVE_BOOT_COMPLETED. The service is not exported and declares `foregroundServiceType` specialUse with the `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` property.

### Setup and finding B1-H1
- Usage access was granted by the owner from the Home card (it was not granted before).
- **B1-H1.** Home showed "Restricted background setting" although the app battery screen showed "Allow background usage" ON. The system reported `backgroundRestricted=true` for FUGA while the app-op `RUN_ANY_IN_BACKGROUND` read "default". The owner switched the toggle off and on. The app-op became "allow", `backgroundRestricted` was no longer reported, and Home showed "Start detection".
- Cause not known. Hypothesis: an inconsistent saved state on this device. A similar unexplained "restricted" observation was recorded in Increment C after `pm clear`.
- FUGA's Restricted detection (`isBackgroundRestricted`) reported the system state correctly.
- Input for the device guide (task 7.7).

### Results

| # | Check | What happened | Result |
|---|---|---|---|
| T1 | Start detection | Message "Detection is active. FUGA is paying attention to the apps you chose." Heartbeat every about 10 s (age 0 to 9 s). | OK |
| T2 | One Session and tolerance close | Demo feed opened 09:18:06 (Session start). Left at about 09:21:01: the Session went into tolerance with 175 s from event timestamps, frozen at 175 s, closed at the first check after 30 s (09:21:43). | OK |
| T3 | Return within tolerance | Demo feed 09:23:03. Left about 09:23:45 (42 s, tolerance). The owner opened the other observed app at 09:23:47 (its own Session started, tracked separately). Back in the demo feed at about 09:24:00: the same Session continued from 09:23:03 (70 s and growing). The other app's Session closed after its tolerance. Left the feed about 09:24:45 (102 s, tolerance). | OK: one Session; two observed apps tracked independently |
| T4 | Screen off | Feed opened 09:26:18. Screen off at 09:26:50.5 (system log). The next check (09:26:55) showed the Session closed (about 32 s) with no tolerance. Screen on at 09:27:12. | OK |
| T5 | FUGA removed from Recents | At 09:28:32 (`wm_task_removed`). Heartbeat continued every about 10 s with no gap. Home still Active. | OK (same as PoC-4) |
| T6 | Force stop from system settings | At 09:30:15 (`am_kill`, "stop ... from com.android.settings"). Heartbeat stopped and the service did not come back by itself. FUGA reopened at 09:31:09 showing "Detection stopped" with the explanation "Detection stopped when FUGA was closed from the settings" (ApplicationExitInfo, first verification on the device) and Start detection. | OK |
| T7 | Usage access removed while Active | Active until 09:35:23. Access removed 09:35:26. At the next tick the loop stopped and the service stopped itself; no more heartbeat. Home showed "Detection is inactive" with the usage-access card. The process was not killed (consistent with PoC-6). After the owner granted access again, "Start detection" was shown. | OK |
| T8 | Restricted while Active | Started about 09:39:14. The owner turned "Allow background usage" OFF at about 09:39:55 and went to the launcher. The heartbeat stopped then. The system stopped the service at 09:40:47 (`am_stop_idle_service`, about 50 s later). On opening FUGA, Home showed "Restricted background setting". With the toggle back ON the app-op was "allow", `backgroundRestricted` was not reported, and B1-H1 did not recur. | OK (consistent with PoC-4: Restricted stops the service) |
| T9 | Reboot | Detection started, phone restarted at about 09:48. After boot the service was not running and there was no new heartbeat. FUGA opened without pressing anything showed "Detection stopped". | OK (expected: no BootReceiver in B1; reboot resume not promised; PoC-5 still not covered for resume) |

### Observations
- T4: after unlocking, the feed was in front for about 1 s before FUGA was opened, and FUGA counted a new 1 s Session in tolerance. This is correct by the rules (the feed was really resumed).
- Latency: the PC script sampled about every 5 s, so detection latency was not measured precisely. Session start times come from event timestamps (exact). The heartbeat interval observed was about 10 s.
- No FUGA crash lines in the crash log during the whole session.

### Not verified on the device
- The service notification (FUGA notification permission was not granted; not checked).
- Unplugged battery cost and long Doze (PoC-3).
- Screen-off polling pause (not built; the loop keeps polling at 10 s with the screen off).
- Lock screen.
- BootReceiver resume (not built).
- Detection latency at 1 s precision.
- Other devices.

### Device and data at the end
- Usage access GRANTED (kept for B2, the owner's choice).
- `RUN_ANY_IN_BACKGROUND` "allow" (it was "default" before B1-H1; changed by the owner's toggle).
- NFC off. Detection stopped (after the reboot).
- Observed apps: 2 (the demo feed added for the tests; the other observed app unchanged).
- Intention 1 and Spaces 5 unchanged. Checkpoint row present.
- `foreign_key_check` empty, `integrity_check` ok, `user_version` 4.
- The raw monitor log was kept only in scratch and is not committed.

### Tests at commit 927e6f6
- `:domain` 217 and `:app` 329 JVM tests, 0 failures.
- `lintDebug` 0 errors.
- privacy-check OK.

## B2, 16 Nov 2026 (built, NOT yet verified on the device)

Reference device: Motorola Edge 60 Fusion, Android 16. Code commit: the B2 commit (HEAD after d6eb315, pushed). D2, D10, D12 and D17 stay OPEN.

### Build (B2a + B2b)
- B2a: Room 5 (`MIGRATION_4_5`: `invitation_record` with unique `session_key`, single-row `limit_state`); pure `InvitationPlanner` in `:domain`; `InvitationCoordinator` (decide, record in one transaction, then publish; one evaluation per Session with an in-memory set plus the unique index); `EvaluationSources`; Demo_Mode (DataStore key `demo_enabled`, Settings switch with explanation, banner on the main screens, flag stored in every record). Effective Threshold = Demo_Mode ? 15 s : the app's minutes (Property 22). Polling 1 s in Demo_Mode and 10 s normal, both PROVISIONAL (D2 open). A Session in tolerance is evaluated with its frozen duration only if it reached the Threshold.
- B2b: `AndroidInvitationPublisher` (channel `invitations`, IMPORTANCE_DEFAULT, no sound, no vibration; deliverability check before posting: POST_NOTIFICATIONS on API 33+, `areNotificationsEnabled`, channel not NONE; BigText body of at most 160 code points; title "An invitation from FUGA"; actions "View options", "Later", "Not now"; auto-cancel; `setTimeoutAfter` 30 min PROVISIONAL, because D18/7.11 gives no default and PoC-7 measured up to 30 min; a delete intent; notification id = record id mod 10^8 + 1000). `ActionReceiver` (not exported) and `InvitationResponder` (record and LimitState in one transaction, first response wins: Later = Pause 60 min with no Rejection; Not now and ignored = Rejection; accepted resets the Rejection counter; `closed_no_intention` and `not_delivered` change no counter). Minimal `OptionsScreen` (route `options/{recordId}`, up to 3 Intentions with the offered one first, "Other options", Later, Not now; choosing an Intention records accepted with `chosen_intention_id` and shows a neutral confirmation; no Space dispatch, no Arrival, no History). Reconciliation at service start and on resume (published records with no response, notification gone and older than a 10 s grace PROVISIONAL are closed as ignored with a Rejection; foreign ids ignored; a never-published record stays pending, design 8.15). Runtime "Allow notifications" request on the Home card (API 33+, then system settings). Measurement field `session_started_at_ms` and `publicationDelayMs`.

### Checks run on the PC
- `:domain` 234 and `:app` 469 JVM tests, 0 failures; `lintDebug` 0 errors; privacy-check OK.
- No INTERNET, no `fullScreenIntent`, receiver not exported. Permissions unchanged: PACKAGE_USAGE_STATS, POST_NOTIFICATIONS, NFC, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SPECIAL_USE.

### Migration 4 to 5 on the device (verified, 16 Nov, 12:51 phone time)
- Installed with `adb install -r`, data kept.
- `user_version` 5. Tables: `intention`, `invitation_record`, `limit_state`, `monitor_checkpoint`, `observed_app`, `space`.
- The Intention row, the 2 observed-app rows and the 5 Space rows are byte for byte equal to before.
- `foreign_key_check` empty, `integrity_check` ok, no crash lines.

### State of the device after the install
- The system shows POST_NOTIFICATIONS granted for the user. The owner expected to be asked; the Home card state was not looked at.
- Usage access granted. Detection stopped. Demo_Mode NOT enabled.
- No Invitation record exists. `limit_state` is empty (daily cap untouched).

### NOT VERIFIED on the device
The notification and its look, the three actions (finger taps), the options screen and its 2 s target, expiry, reconciliation, the denied-notifications case, the publication latency, Demo_Mode behavior, the polling intervals and the effect of the limits. Nothing of these was run.

### Open points for the owner
1. "Ahora": the existing contract action is "View options" ("Ver opciones" in Spanish).
2. The rotation Template puts the Intention at about character 66, beyond the roughly 40 characters of the collapsed notification (linked Template: about 34). Wording not changed.
3. Needs a device check: whether tapping the notification fires the delete intent (PoC-7 saw it only on swipe and expiry). A tap could then lose to "ignored".

### Limits to know for the demo
Quiet hours 22:00 to 08:00 local time; daily cap 3 Invitations; 3 consecutive Rejections stop Invitations until midnight; Later = 60 min Pause. The limits also apply in Demo_Mode. `not_delivered` still counts toward the daily cap.

### Plan P1 to P11 and results (20 Nov 2026)
The plan below was run on 20 Nov 2026 (see "B2, 20 Nov 2026: device results"). The sections above, written on 16 Nov, describe the state before the device check; their "NOT VERIFIED" lines are superseded by the table below and by the "Not verified" list further down.

Plan setup used: Demo mode ON, only the demo feed kept selected, detection started by the owner.

| # | Check | What happened | Result |
|---|-------|---------------|--------|
| P1 | Invitation at the Threshold | Record #2: Session started 20:59:08, published 20:59:24, 635 ms after the 15 s Threshold. Record #3: Session started 21:09:28, published 21:09:43, 351 ms after the Threshold. Title, body and actions read by the owner (see "Notification content"). Record #1 was a catch-up case (finding B2-H1), not a latency. The position of the Intention in the collapsed view was not measured. | OK |
| P2 | One Invitation per Session | With #3 the owner stayed in the feed 198 s (more than 3 minutes): one Invitation only. Records #1 and #2 are two Sessions, one record each (unique `session_key`). | OK |
| P3 | View options / content tap | The owner is not sure whether he tapped the action or the notification body; both open the same screen. The options screen "Your Invitation" opened at once (owner: "immediately"; the 2 s target is met by observation, not measured). The offered Intention was first; choosing it showed "That is your Intention: <Intention>" and Close; Close went to Home. Record #2 accepted at 21:05:43 with `chosen_intention_id` = the offered Intention; the notification was removed; the record was NOT finalized as ignored. | OK |
| P4 | Later | Record #3 `later` at 21:11:15. `paused_until` 22:11:15 (exactly 60 min). Consecutive Rejections stayed 0. Daily count 3. | OK |
| P5 | Not now | Record #1 `not_now` at 21:03:17; the notification was removed. | OK |
| P6 | Swipe away | Not run (pending). | NOT RUN |
| P7 | Expiry at 30 min | Not run (pending). | NOT RUN |
| P8 | Force stop with a pending Invitation, then reconcile | Not run (pending). Limits are also checked here: while paused and at the daily cap the owner stayed in the feed and no notification and no record appeared (still 3). This is the limits-block check "P8b", not the reconcile check. | NOT RUN (P8b OK) |
| P9 | Notifications denied | Partial. The owner turned notifications off for FUGA in the system settings; Home showed "Notifications are off" with "Allow notifications"; pressing it showed the system permission dialog and the owner granted it there; POST_NOTIFICATIONS was granted again. The `not_delivered` record could not be tested because the daily cap and the Pause blocked earlier. | OK (partial) |
| P10 | Rotation versus linked Template (other observed app) | Not run (pending). | NOT RUN |
| P11 | Normal 15 min Threshold versus Demo_Mode | Not waited. Only the Demo_Mode values were measured (15 s Threshold, 1 s polling). | NOT RUN |

## B2, 20 Nov 2026: device results

Reference device: Motorola Edge 60 Fusion, Android 16. Build: commit ee1dd85 (B2), installed on 16 Nov with data kept (migration 4 to 5 verified then). Phone time of the session: 20:47 to 21:19 on Friday 20 Nov 2026 (quiet hours start at 22:00). D2, D10, D12 and D17 stay OPEN. These results are observations on one device, not guarantees.

### Method
- A PC script read a read-only copy of the database about every 3 s (tables `checkpoint`, `invitation_record`, `limit_state`).
- The system notification list was read with adb.
- What the owner saw (notification text, options screen, Home card) comes from the owner's reports.
- No database row was changed by the agent.

### Setup
- ADB was not visible at first: Windows saw the phone but adb listed no device. After the owner re-enabled the USB connection it worked. The cause was not determined.
- State before the tests: usage access granted; `RUN_ANY_IN_BACKGROUND` allow; POST_NOTIFICATIONS granted; NFC off; 1 active Intention; 2 observed apps (the other observed app, with that Intention as preferred, and the demo feed, without one); 0 invitation records; empty `limit_state`.
- The owner turned Demo mode ON, kept only the demo feed selected and started detection.

### Results
- **First attempt:** no notification, because detection was NOT running (no service; the last heartbeat was 4.5 days old). The owner was in the demo feed. Cause not determined: the owner may not have pressed Start, or the button was not shown (hypotheses). No error or crash in the logs.
- **After detection was started (20:58:35)** two Invitations arrived:
  - Record #1: for a Session that started at 20:54:35, before detection was started. It was evaluated at the first tick with a duration of 209 s; the body said "about 3 minutes". See finding B2-H1.
  - Record #2: for a new Session that started at 20:59:08 (the owner had been out of the feed for more than 30 s). Published at 20:59:24, 635 ms after the 15 s Threshold.
  - This is not a duplicate: two Sessions, one record each (unique `session_key`).
- **Notification content (as read by the owner):** title "An invitation from FUGA" (Spanish "Una invitación de FUGA"); body "You have spent N minutes in the demo feed. Would you like to get back to <Intention>?" (Spanish as the owner read it); actions "View options", "Later", "Not now" (Spanish "Ver opciones", "Más tarde", "Ahora no"). No sound or vibration was reported.
- **P5 Not now on #1 (21:03:17):** the notification was removed; the record is `not_now`.
- **P3 View options / content tap on #2:** see the table. The record was accepted at 21:05:43 with the offered Intention as `chosen_intention_id`; the notification was removed; the record was not finalized as ignored.
- **Rejection counter** after #1 `not_now` and #2 accepted: 0 (an accepted response resets consecutive Rejections, by design).
- **P1 and P2 with #3:** Session started 21:09:28, published 21:09:43 (351 ms after the Threshold); the owner stayed in the feed 198 s and only one Invitation appeared.
- **P4 Later on #3 (21:11:15):** record `later`; `paused_until` 22:11:15 (exactly 60 min); consecutive Rejections stayed 0; daily count 3.
- **P8b limits block without writing:** while paused and at the daily cap the owner stayed in the feed: no notification and no new record (the count stayed 3).
- **P9 partial:** see the table.

### Measured publication delays
Delay = `published_at_ms` minus (`session_started_at_ms` + 15 000 ms), in Demo_Mode (15 s Threshold, 1 s polling):

| Record | Delay |
|---|---|
| #2 | 635 ms |
| #3 | 351 ms |
| #1 | 224 s, a catch-up case (the Session was already long when detection started), not a latency |

Two samples on one device. They support, but do not close, D2 (polling interval).

### Answered check: tap versus delete intent
The open check "does tapping the notification fire the delete intent" is answered for this tap: no. After the tap on #2 the record stayed accepted and was not finalized as ignored. The owner is not sure whether the tap was on the action or on the body, so the answer is certain for one of them only; the two paths were not told apart.

### Findings
- **B2-H1 (catch-up on start).** The monitor loop resumes from the persisted cursor and evaluates a Session that was already long when detection was started, so an Invitation can arrive right at start (record #1: Session began 20:54:35, detection started 20:58:35, evaluated with 209 s). This is consistent with the current rules. It is a product decision for the owner. Options: (a) ignore Sessions that began before the start; (b) start the cursor at "now" when the service starts. Nothing was changed.
- **B2-H2 (deselecting an observed app loses its settings).** The other observed app no longer has its preferred Intention. The owner deselected it for the test and selected it again. Deselecting removes the row (by design, requirement 1.x), so the preferred Intention and any custom Threshold are lost. The owner must set the preferred Intention again. Product note: consider a warning on deselect, or keeping the settings. Decision for the owner. Nothing was changed.

### Not verified
- P6 swipe away, P7 expiry at 30 min, P8 force stop with a pending Invitation and reconcile, P9 complete (the `not_delivered` record, no Rejection, daily count advanced), P10 rotation versus the linked Template on the other observed app, P11 the normal 15 min Threshold.
- Lock screen, heads-up (not relied on), Do Not Disturb.
- The service notification text with Demo_Mode.
- The position of the Intention in the collapsed view (the owner saw the body; the position was not measured).
- Which of the action or the body was tapped for P3.
- The options screen time against the 2 s target (met by observation, not measured).

### Device and data at the end (21:19)
- Detection stopped (no service). Demo mode OFF (DataStore `demo_enabled` false).
- POST_NOTIFICATIONS granted; usage access granted; `RUN_ANY_IN_BACKGROUND` allow; NFC off.
- Font scale 1.0, auto-rotate 0, no accessibility services.
- 0 FUGA crash lines.
- Data: 1 Intention (active); 5 Spaces unchanged; 2 observed apps, both with Threshold 15 (the other observed app has lost its preferred Intention, finding B2-H2).
- 3 test invitation records kept: `not_now`, `accepted`, `later` (demo flag 1). They are NOT deleted; the owner asked to clean the data before the demo.
- `limit_state`: daily count 3 on 2026-11-20; consecutive Rejections 0; Pause until 22:11:15; last offered Intention = the owner's Intention.
- `foreign_key_check` empty; `integrity_check` ok; `user_version` 5.

### Owner decisions from B2 (all four closed on 20-21 Nov 2026, see the last section of this file)
1. "Ahora" versus the contract action "View options" (Spanish "Ver opciones" is kept).
2. The rotation Template puts the Intention at about character 66, beyond the roughly 40 characters of the collapsed view.
3. B2-H1 (catch-up on start).
4. B2-H2 (settings lost when an observed app is deselected).

### Pending (another day, between 08:00 and 22:00, with the daily count reset)
P6, P7, P8, P9 complete, P10 and P11 as listed under "Not verified". The test records on the device and the daily count of 3 (2026-11-20) block new Invitations until the next day or until the owner approves clearing them.

### Next
Finish the pending B2 tests on another day, then B3 after the owner's review.

## B2 decisions, 20-21 Nov 2026 (built and tested on the PC, NOT verified on the device)

The owner closed the four open items above. Nothing in this section was run on the device. The device still has the B2 build (commit ee1dd85, Room 5); the code below is in the commits after `cb324ea` and must be installed with data kept before any of it is checked.

### Decisions closed (owner, 20-21 Nov 2026)
1. **B2-H1, no retroactive Invitations.** When the Person starts detection, the cursor starts at the current time (injected `Clock`), the old checkpoint is discarded, a Session that began before the start is ignored and a Session that begins at or after the start is processed normally. Android restarting the service by itself still resumes the persisted checkpoint (see "Note for the owner" in `decisions.md`, section 9.4).
2. **B2-H2, a deselected app keeps its configuration.** The row stays with `observed = 0` (Room 5 to 6). Reselecting restores Threshold, preferred Intention and name. A deselected app is not observed, not monitored and not counted.
3. **Action label.** "View options" and "Ver opciones" stay. "Ahora" is never an action label.
4. **Templates.** The Intention comes first in the linked and the rotation Template, in English and Spanish, then a short invitation, then the time and context.

### What changed in the code
- `MonitorLoop(freshStart)`, `MonitorRunState.requestFreshStart` and `consumeFreshStart`, `DetectionController.start()` (asks for a fresh start only when the service is not running), `AppContainer.newMonitorLoop()`.
- `ObservedApp.observed`, `ObservedAppState.observed/findStored`, `ObservedAppBook.select/deselect` (domain); `observed_app.observed` column, `ObservedAppDao` (`observeAll`, `observeCount` and `byPackage` read observed rows only; `anyByPackage`, `setObserved`), `RoomObservedAppRepository.select/deselect`, `MIGRATION_5_6` and the exported schema `6.json` (app).
- `templates_en.properties` and `templates_es.properties`.

### Tests on the PC
- `:domain` 240 tests, `:app` 482 tests, 0 failures, 0 errors, 0 skipped (before this block: 234 and 469). `lintDebug` 0 errors (10 warnings). privacy-check OK. `assembleDebug` OK.
- New or changed tests: `MonitorFreshStartTest` (start instant, a Session before the start that continues, a new Session after the start, Android restart resumes), `DetectionControllerTest` (fresh start requested once, not when running or refused), `ObservedAppsTest` and `RoomObservedAppRepositoryTest` (deselect keeps row and settings, reselect restores, not counted, not configurable while deselected, archiving clears the Intention on deselected rows), `MigrationTest` (5 to 6 keeps rows as observed), `TemplateTest`, `EngineExamplesTest` and `InvitationPublisherTest` (Intention at index 12 or less, fully visible within 40 characters, 160 limit, forbidden terms, determinism, literal examples), `InvitationStringsTest` (no action label is "Ahora").

### Pending device checks (nothing below has been run)
Owner priorities before the final demo:
1. **P6** swipe away (notification dismissal).
2. **P7** expiry at 30 min.
3. **P9** `not_delivered` (notifications blocked): record, no Rejection, daily count advanced.
4. **P11** normal 15-minute Threshold (with a real 15-minute Session).
5. **P8** force stop with a pending Invitation and reconciliation.

Also pending: **P10** rotation versus the linked Template on the other observed app, lock screen, heads-up (not relied on), Do Not Disturb, the service notification text with Demo_Mode.

New checks for the code of this block:
- Install with data kept and confirm Room 5 to 6: both observed apps still observed with their Thresholds.
- Start detection while the app is already in use in the demo feed: no Invitation for that Session; leave and return: an Invitation after the Threshold.
- Force stop or kill the service (Android restart): detection resumes without a duplicate or lost Session.
- Deselect an app with a preferred Intention and a custom Threshold, then select it again: both are restored. Home shows "no observed app" when every app is deselected.
- Look at the collapsed notification: how much of the Intention shows.
- Daily count: the device still holds a daily count of 3 for 2026-11-20 and 3 test records; the next test day needs the daily count reset (owner approval to clear them).
