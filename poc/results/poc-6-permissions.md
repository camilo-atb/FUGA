# PoC-6: permissions (result sheet)

Executed 2026-11-09 (about 20:41 to 21:14, local). Provisional: single reference device, Android 16. Non-blocking PoC; no decision is closed by this sheet.

## Record

| Field | Content |
|---|---|
| Date | 2026-11-09 |
| Build version | Real FUGA app `com.fuga.app` versionName 0.1.0, debug build installed 2026-11-09 20:36:38, repository HEAD `1e33bab` (Increment C: onboarding, Home, permission checker, no Monitor_Service). No product code changed; no probe built. |
| Device and Android version | Motorola edge 60 fusion, Android 16 (API 36), UI language Spanish (es-US) |
| Conditions | Battery 64 % at start, 73 % at end, AC powered (charging) over USB; screen on, no screen lock; night mode yes; font 1.0; rotation 0/0; no accessibility services; low_power 0; zen 0; NFC off; owner nearby. FUGA data cleared (`pm clear`) before each series that needed a fresh state. |
| Measurements | Tables below |
| Observed result | Summary below |
| Conclusion | Verdict section (labeled proposal) |
| Decisions affected | D12 (open, not closed), requirements 2.3, 2.9, 3.4, 3.5 (targets), H1, H3, H6 |
| Attached evidence | Raw logs in `scratch/p6-*.txt` (usage, fg, bg, n3, n4, n6, rev, bat2, six, six2, restore) |

## How the timings were taken

- On the device, a shell script (`sh`) records the device clock (`date +%s%3N`) just before the triggering action, then repeats `uiautomator dump` and greps the dump for the expected text, recording the clock before and after each dump.
- Start event: the instant just before the triggering command is issued (`input keyevent BACK` from the system screen, or `am start` of FUGA). Result columns: `dump_end` = instant the first dump that contained the expected text finished. In every run the first dump already contained it (iteration 0).
- A `uiautomator dump` takes about 2.2 s itself and the snapshot is taken at an unknown point inside it. So the figure is an upper bound with about 2.3 s resolution: FUGA showed the state at or before `dump_end`, and the real latency is somewhere between about 0.1 s (start of the first dump) and that value. These are NOT precise latencies. The permission refresh is a synchronous read in `onResume` (code reading, not measured separately).
- Text checked: "Acceso al uso: Concedido" / "No concedido" and "Notificaciones: Concedido" / "No concedido" on the onboarding step screens; on Home, the presence or absence of the cards "Las notificaciones están desactivadas" and the battery hint "Android puede limitar la actividad en segundo plano...".
- Process check: `pidof com.fuga.app` before and after.
- Min / median / max are of `dump_end` in ms.

## 1. Usage_Permission (Usage access)

Grant and revoke were done with the REAL toggle in the system "Usage access" screen opened from FUGA (button "Abrir ajustes de acceso al uso"; the page `AppUsageAccessSettingsActivity` opens directly on FUGA's toggle). The toggle was tapped by `input tap` (coordinates located from a dump); no confirmation dialog appeared. The toggle sets the app-op to `allow` on grant and to `ignore` (not `default`) on revoke.

| Case | n | Start event | End event | min / median / max (ms) | Process (pid before = after) |
|---|---|---|---|---|---|
| Grant via real toggle, BACK to FUGA | 5 | BACK from Settings | "Acceso al uso: Concedido" in dump | 2311 / 2351 / 2363 | same pid 5/5 |
| Revoke via real toggle, BACK to FUGA | 5 | BACK from Settings | "No concedido" in dump | 2328 / 2359 / 2373 | same pid 5/5 |
| Revoke by `appops set ... ignore` from shell, FUGA in background (Home), then `am start` | 5 | `am start` | "No concedido" | 2251 / 2364 / 2371 | same pid 5/5 |
| Grant by `appops set ... allow` from shell, FUGA in background, then `am start` | 5 | `am start` | "Concedido" | 2332 / 2351 / 2463 | same pid 5/5 |
| FUGA in foreground, `appops ... ignore` from shell, NO resume | 1 | the appops command | "No concedido" never appeared | not updated in 57.3 s (25 dumps) | same pid |
| FUGA in foreground, `appops ... allow` from shell, no resume | 1 | the appops command | (screen already showed "Concedido" because it had never changed) | n/a | same pid |

Finding: with the app in the foreground and the permission changed from outside, FUGA does not update. No periodic refresh exists (confirms the Increment C observation). Refresh happens on resume (`AppContainer.onResume`) and after the notification dialog returns.

## 2. POST_NOTIFICATIONS

Fresh state (`pm clear`), onboarding step 3, button "Permitir notificaciones". Device flags before: `[USER_SENSITIVE_WHEN_GRANTED|USER_SENSITIVE_WHEN_DENIED]`, granted=false.

| Step | Dialog | Permission flags after | FUGA showed |
|---|---|---|---|
| Request 1, tap "No permitir" | shown (PermissionController GrantPermissionsActivity) | `USER_SET` | "Notificaciones: No concedido", message "La solicitud se rechazó o no se pudo completar. Puedes permitir las notificaciones en los ajustes de Android cuando quieras.", button "Abrir ajustes de notificaciones" replaces the request button |
| Request 2 (after force-stop and relaunch, because FUGA hides the request button after a denial in the same screen), tap "No permitir" | shown | `USER_SET\|USER_FIXED` | same message and button |
| Request 3 (after force-stop and relaunch) | NOT shown (resumed activity was FUGA at +0.4 s and +2 s) | unchanged `USER_SET\|USER_FIXED` | immediately the same message ("declined or could not be completed") and the settings button |

So on this device the system stops showing the dialog after the second denial (USER_FIXED set on the second denial). FUGA's message does not distinguish a denial from "dialog not shown".

Enable from the app notification settings (opened by FUGA's button): page `AppNotificationSettingsActivity`, toggle "Todas las notificaciones de FUGA" (text "No permitiste las notificaciones de esta app" when off), tapped with `input tap`. After the grant the flags were `USER_SET` only (USER_FIXED cleared).

| Case | n | Start event | End event | min / median / max (ms) | Process |
|---|---|---|---|---|---|
| Grant via settings toggle, BACK to FUGA | 5 | BACK | "Notificaciones: Concedido" | 2258 / 2277 / 2326 | same pid 5/5 |
| Revoke via settings toggle, then BACK | 5 | BACK | "Notificaciones: No concedido" | 2794 / 2800 / 2812 | process was GONE before BACK in 5/5 (pidof empty); BACK started a new process (new pid) |

The revoke times above include a cold process start (about 0.5 s more than the warm resume).

## 3. Battery exemption

- FUGA does not declare `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (D12 open), so the direct dialog cannot be tested in FUGA. Not measured in FUGA.
- PoC-4 probe result, group D2 of `poc/results/poc-4-service-survival.md`: `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` opened a Settings dialog ("Allow app to always run in background?" with a battery warning, Deny and Allow); after Allow the probe appeared in the whitelist and the standby bucket became 5.
- Settings-list path from FUGA (Home card "Abrir ajustes de batería"): opens `com.android.settings/.spa.SpaActivity` ("Uso de batería de las apps", list of all apps; FUGA is not preselected). BACK returned to FUGA Home with the hint still present (state unchanged, 1 trial, dump_end 2632 ms).
- State read: exemption added by shell (`cmd deviceidle whitelist +com.fuga.app`, whitelist count 1) while FUGA was in the background, then resume with `am start`; hint removal and re-appearance after removal (`-com.fuga.app`, count 0):

| Case | n | End event | min / median / max (ms) |
|---|---|---|---|
| Exemption added, resume: battery hint gone | 5 | hint text absent from dump | 2571 / 2603 / 2640 |
| Exemption removed, resume: battery hint back | 5 | hint text present | 2593 / 2612 / 2649 |

Whitelist count for FUGA at the end: 0 (verified). A first run of the removal had a PowerShell argument bug (`-com...` swallowed as a parameter); the whitelist was cleaned by hand and the series repeated; only the repeated series is reported.

## 4. Revocation (no Monitor_Service)

'Revocation with the service active': **not measured (no service)**. The target of 3.4 (detect within 60 s, show within 5 s) refers to the service and cannot be confirmed here. Measured instead, on the Home screen (onboarding completed with every step skipped):

| Permission and way | App state | n | Process terminated? | Time until FUGA shows the new state |
|---|---|---|---|---|
| POST_NOTIFICATIONS, `pm revoke` | foreground (Home) | 3 | YES 3/3 (pidof empty at once). FUGA disappeared; the foreground became the launcher. No state shown | not shown: FUGA is no longer on screen; no notice within 8 dumps (about 18 s) |
| POST_NOTIFICATIONS, `pm revoke` | background | 3 | YES 3/3 (pidof empty 2 s after) | Cold start by `am start`, notice "Las notificaciones están desactivadas" present: 3131 / 3156 / 3161 ms (min / median / max, includes cold start) |
| POST_NOTIFICATIONS, settings toggle off | FUGA in background (Settings in front) | 5 | YES 5/5 (see section 2) | 2794 / 2800 / 2812 ms after BACK (cold start) |
| Usage access, real toggle (`ignore`) | background (Settings in front) | 5 | NO 5/5, same pid | 2328 / 2359 / 2373 ms after BACK |
| Usage access, `appops ignore` from shell | background | 5 | NO 5/5, same pid | 2251 / 2364 / 2371 ms after `am start` |
| Usage access, `appops ignore` from shell | foreground | 1 | NO, same pid | never updated within 57.3 s (no resume, no periodic refresh) |
| Battery exemption removed (`deviceidle`) | background | 5 | no process effect observed | 2593 / 2612 / 2649 ms (section 3) |

H6 on this device: revoking the notification permission terminates the process (foreground and background, by `pm revoke` and by the Settings toggle). Revoking usage access (app-op) did not. This is the opposite of the wording in 3.4, which says usage access may terminate the process; here it is the notification permission.

Not measured: revocation through the Settings "Permissions" screen of the app, revocation of the usage app-op with `appops set ... default` (the real toggle sets `ignore`; `default` was only used to restore), and anything with a service.

## 5. Grant again (notice removal)

| Case | n | Start event | End event | min / median / max (ms) | Process |
|---|---|---|---|---|---|
| `pm grant` POST_NOTIFICATIONS while in background, then `am start`: notice "Las notificaciones están desactivadas" removed | 3 | `am start` | notice absent from dump | 2579 / 2588 / 2666 | same pid 3/3 |
| Notifications granted via settings toggle (section 2) | 5 | BACK | "Concedido" | 2258 / 2277 / 2326 | same pid |
| Usage granted via real toggle / shell (section 1) | 5 + 5 | BACK / `am start` | "Concedido" | 2311 / 2351 / 2363 (toggle), 2332 / 2351 / 2463 (shell) | same pid |
| Exemption added (section 3) | 5 | `am start` | hint absent | 2571 / 2603 / 2640 | same pid |

The notice is removed on resume only. With FUGA in the foreground and the permission granted from outside, no update (section 1 for usage; same code path for the others, but only usage was timed without a resume).

## 6. Dialog cannot be shown

| Attempt | n | Observation |
|---|---|---|
| Tap "Permitir notificaciones" then HOME 150 ms later | 2 | HOME won first: at +1.5 s the launcher was resumed; the request was NOT lost: after `am start` of FUGA, the system dialog was the resumed activity (still pending). Permission and flags unchanged. FUGA showed no message |
| Tap then set `user_rotation` 1 (rotation) 150 ms later | 2 | Dialog shown regardless (rotation restored to 0 afterwards); permission and flags unchanged; no message |
| Dialog shown, then BACK (dismiss) | 3 (fresh state each time) | FUGA resumed with the message "La solicitud se rechazó o no se pudo completar..." and the settings button; permission flags unchanged (no USER_SET), so the dismissal is not counted as a denial |
| Request after USER_FIXED (section 2, request 3) | 1 | Dialog not shown; FUGA showed the same message at once |

A screen change did not make the dialog fail to appear. The "could not be completed" path was reached through BACK-dismiss and through the post-USER_FIXED request. The message and the "Abrir ajustes de notificaciones" button worked in both.

## Observations

- The refresh model is "on resume only" (and after the notification dialog result). There is no timer. State is always read from the system.
- FUGA's request button disappears after a denial until the screen is left and entered again; the second request needed a restart. This is a UI behavior of the current build, not a system limit.
- Granting through the Settings toggle cleared USER_FIXED. `pm grant` followed by `pm revoke` returned the flags to the original `[USER_SENSITIVE_WHEN_GRANTED|USER_SENSITIVE_WHEN_DENIED]` (verified at the end).
- In the foreground revoke case the user ends up on the launcher with no FUGA state; there is no trace in the app. Failure criterion check: "revocation terminates the process without a trace" is met for POST_NOTIFICATIONS on this device (the state is read correctly at the next start, so the fallback "state detected when the app opens" works).

## Limitations

- Timings are upper bounds with about 2.3 s resolution (the dump itself). Warm resume vs. cold start differ by about 0.5 s only in this resolution.
- Driven by `adb` and `input tap`, not a human finger. AC powered, screen on, no lock, Doze not engaged. One device, Android 16.
- No Monitor_Service: nothing about background detection, the 60 s target or the 5 s target after detection.
- Revocation was not tested through Android's own permission settings page or with the app killed (swiped) while the permission changed; the revoke with the process already dead was not separated.
- Battery: direct dialog not testable in FUGA; the Settings list lets the user choose the app but does not preselect FUGA.
- n = 5 for most series, n = 3 for `pm revoke` and `pm grant` series, n = 1 for the foreground no-resume wait and the battery list round trip.

## Verdict against criteria (proposal, to be approved)

- Success criterion ("the 60 s and 5 s targets of 3.4 are confirmed or replaced"): NOT confirmable now. They need the service. With no service, detection only happens on resume; the measured resume-to-state time was about 2.3 s or less (usage, notifications, battery) and about 3.2 s or less including a cold start after a killed process.
- Failure criterion: partly met for POST_NOTIFICATIONS: the revoke terminates the process (H6), but the state is correct at the next start. The state "takes longer than a coherent experience allows" was not observed (about 3 s maximum).
- Overall: executed in part, provisional. The fallback "state detected when the app is opened" is confirmed to work.

## Recommendation (proposal)

- 3.4: keep the 5 s target for showing a state after FUGA is on screen (measured at most about 3.2 s including a cold start, resolution about 2.3 s). Keep 60 s as a target only for the service case and mark it still `[PENDING: PoC-6]` until the service exists. State in 3.4 that the process can be terminated by revoking POST_NOTIFICATIONS (observed) and that revoking usage access did not terminate it on the reference device (the current wording names only usage access).
- 3.5: the removal of the notice on resume was at most about 2.7 s; 60 s is a safe upper target for resume-based removal. No removal happens while the app stays in the foreground, so the Home screen should refresh when the app resumes, as now, and optionally on a slow timer if the foreground case matters.
- 2.9 wait time: after a denial the second request still shows the dialog; after the second denial it does not. Offer the settings button immediately after the first denial, as FUGA does, and treat "not shown" and "denied" with the same message. No wait time is needed for the dialog; the settings page needs one resume (about 2.3 s upper bound) to be reflected.
- D12 stays open: the PoC-6 data say nothing about reliability, only about detection of the exemption state.

## Needed once the Monitor_Service exists

- Revocation with the service running: does the service stop, does the process die, how long until FUGA shows the state without being opened, with the screen off and with the app in the background (targets 60 s and 5 s).
- Whether the service notice and the Home state are removed within 60 s of a re-grant while the service runs.
- Revoking usage access while the service polls (11 in the Monitor_Service criteria): stop and notification removal.
- Unplugged device, Doze and a swiped-away task.
- Direct battery exemption request if `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` is ever declared (D12).

## Restoration (original vs final)

See the table in the final report; all values matched, including POST_NOTIFICATIONS `granted=false` with flags `[USER_SENSITIVE_WHEN_GRANTED|USER_SENSITIVE_WHEN_DENIED]`, GET_USAGE_STATS `default`, RUN_ANY_IN_BACKGROUND `default`, whitelist entries for FUGA 0, locale es-US, night yes, font 1.0, rotation 0/0, accessibility null/0, low_power 0, screen_off_timeout 1800000, stay_on 0, lock disabled true, zen 0, NFC off. FUGA installed, `pm clear` done (fresh onboarding "Paso 1 de 5"), screen awake, keyguard not showing, battery 73 %.
