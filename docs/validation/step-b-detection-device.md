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

### Pending plan (evening session; results to be filled in after running)
Setup:
1. Phone connected. On Home, if the notifications card shows, press "Allow notifications" and accept.
2. Settings: Demo mode ON.
3. Apps: keep only the demo feed selected (the other observed app would also create Invitations after 15 s in Demo_Mode).
4. Home: Start detection. The agent starts the PC monitor (reads `invitation_record` and `limit_state`).

| # | Check | Expected | Result |
|---|-------|----------|--------|
| P1 | Invitation: demo feed, scroll 30 s | Notification at about 15 s. Read title, body (position of the Intention), actions without touching. Agent measures `published_at_ms - (session_started_at_ms + 15 000)` | NOT VERIFIED |
| P2 | Repeated polling: stay 60 s more | No second Invitation for the same Session | NOT VERIFIED |
| P3 | View options | Options screen within 2 s, offered Intention first; choosing it: accepted, chosen id stored, notification gone; state of the Session and the detection afterwards | NOT VERIFIED |
| P4 | Later: new Session after the 30 s tolerance | Pause 60 min, record `later`, no Rejection; a next Session is not invited while paused (limit skip, no record) | NOT VERIFIED |
| P5 | Not now (needs the Pause cleared: the agent clears only `limit_state` `paused_until`, documented, ONLY with the owner's approval; otherwise the test waits) | Record `not_now`, consecutive Rejections 1 | NOT VERIFIED |
| P6 | Swipe the notification away | `ignored` and a Rejection | NOT VERIFIED |
| P7 | Expiry: leave it 30 min (or note the time); long test, may be skipped or done in the background | `ignored` at expiry | NOT VERIFIED |
| P8 | Service restart reconcile: Invitation pending, force stop FUGA, reopen, start detection | The pending record is closed `ignored` if its notification is gone | NOT VERIFIED |
| P9 | Notifications denied: turn them off for FUGA (or deny the permission), new Session; turn them back on afterwards | `not_delivered`, no notification, no sound, no Rejection; the daily count still advanced | NOT VERIFIED |
| P10 | App without a preferred Intention (optional): the demo feed has none; the other observed app has one | Rotation selection; linked Template for the other app | NOT VERIFIED |
| P11 | Demo_Mode versus normal Threshold | Report the difference (15 s versus the app's minutes; polling 1 s versus 10 s). Do not wait 15 minutes unless the owner agrees | NOT VERIFIED |

After the tests:
1. Restore Demo_Mode OFF, notifications as before, detection stopped.
2. Clean the test Invitation records only with the owner's approval.
3. Update `decisions.md`, `requirements.md`, `design.md`, `tasks.md` and `docs/current-status.md` with the real results (owner request).
4. Stop before B3.
