# B3 part 1, Arrival: device validation checklist

> Note (F12, 28 Nov 2026): the app now says Arrival / Llegada instead of visit / Visita. Mentions of "visit" below are the wording at the time of the checks.
Reference device: Motorola Edge 60 Fusion, Android 16. **Only setup 1 was run on the device (21 Nov 2026, agent side); every check row is not verified, because no tag was read.** Every row is "NOT verified on the device" until the owner or the agent runs it and writes the real result under it. Do not record a result that was not observed.

What was built (PC, JVM tests only): an Arrival is recorded when a registered tag is read; Room 6 to 7 (`arrival` table); the DD3 link rule (60 minutes) wired to the repositories; one Arrival per touch; a neutral "visit noted" message. See `docs/current-status.md` and `design.md` "Arrival as built".

Rules while testing: do not print the device serial, tokens, hashes or Intention text. Reading the database from the PC is read-only (a copy). Use Demo_Mode only if the limits allow Invitations; the Arrival checks that do not need an Invitation can be done without it.

## Setup
1. Install the build with `adb install -r` (data kept). Expected: `PRAGMA user_version` = 7, table `arrival` exists and is empty, the earlier rows (Intentions, observed apps, Spaces, Invitation records, `limit_state`) are unchanged. Result: **Verified on the device, with a different version** (Build ed403ca (code of 7b70032), 21 Nov 2026, phone time 12:42 to 12:55, agent side (no tag, no session).) This build also contains the Demo profile, so the version is 8 (the device was at 5 before). `arrival` exists with 0 rows; Intention 1, observed apps 2, Spaces 5, Invitation records 3, `limit_state` 1 row: digests equal before and after. Observation for the owner: only 1 of the 5 Spaces has an Intention linked (the other four say "Sin Intención vinculada"); NFC on the phone is off (the Spaces screen says so); the onboarding is shown on launch because `onboarding_done` was never set (relevant to A15).
2. NFC on. At least one registered Space linked to an active Intention (for the link checks) and one Space with no Intention. Do not delete the data the owner wants to keep.

## Checks
| # | Check | Expected | Result |
|---|---|---|---|
| A1 | Read a registered tag with FUGA closed (not in recents) | FUGA opens on the Spaces screen, one `arrival` row, the message "Visit noted: <Space>. Only that you were near is recorded." for about 2 s, no chooser | NOT verified on the device |
| A2 | Read the same tag with FUGA open on the Spaces screen (reader mode) | One more row, same message | PARTIAL (22 Nov 2026, one touch, Spaces screen open): Arrival count 6 to 7, linked Invitation empty, Demo flag 0, newest Arrival 172 s after the watcher start (device clock). The card was on screen (screenshots) but the owner did not notice it. Whether it came by reader mode or by the NDEF intent was not determined. No second touch (debounce case) was done |
| A3 | Read it with FUGA open on another screen (Intentions) | FUGA goes to Spaces, one row, same message | NOT verified on the device |
| A4 | Read it with the screen on and the phone on the lock screen | Record what happens (the design says nothing is read while the screen is off; lock screen was never tested) | NOT verified on the device |
| A5 | Touch the same tag once and hold it, or tap twice within 5 s | One row only (debounce window 5 s is PROVISIONAL); the message may show again | NOT verified on the device |
| A6 | Rotate the phone right after a touch | No second row; the message is not shown again | NOT verified on the device |
| A7 | Open FUGA from the recents list after a tag launch | No new row | NOT verified on the device |
| A8 | Read an unregistered tag, a foreign tag, and a weak read | The F3 card (not the visit message); no row | NOT verified on the device |
| A9 | Accept an Invitation (choose the Intention that the Space is linked to), then read the Space within 60 minutes | The Arrival row has `invitation_id` = that record; `limit_state` and the Invitation record are unchanged by the Arrival | **VERIFIED for the accepted/link portion on the device** (22 Nov 2026 owner-assisted run; the neutral Arrival message was not observed) |
| A10 | Same, but read it after more than 60 minutes (measured from the `responded_at_ms` of the record) | The row has `invitation_id` NULL | NOT verified on the device |
| A11 | Read the same Space again after A9 (more than 5 s later) | A second row with `invitation_id` NULL (one Arrival per Invitation) | NOT verified on the device |
| A12 | Read a Space with no Intention after accepting an Invitation | `invitation_id` NULL | NOT verified on the device |
| A13 | Delete the Space of an existing Arrival (confirmation text says the Arrivals already noted are kept) | The Arrival row remains with its time and `space_id` NULL; the History screen shows "Space removed" with that time (check H4 in `docs/validation/increment-b3-history-device.md`) | NOT verified on the device |
| A14 | Read the tag of the deleted Space | "not registered" card; no row | NOT verified on the device |
| A15 | Read a registered tag while the onboarding is visible (only possible on a fresh install or after resetting the onboarding) | No row; after leaving the onboarding the Spaces screen says to touch the tag again | NOT verified on the device |
| A16 | TalkBack on: touch a registered tag | The message is announced politely; no focus jump | NOT verified on the device |
| A17 | Font scale 200 %: touch a registered tag | The message is fully visible | NOT verified on the device |
| A18 | Time from the touch to the message | Measure and write the number; the target is "within 2 s" (9.4) | PARTIAL (22 Nov 2026): from the NFC service sound (device 18:24:16.48) to the first frame of FUGA after the Arrival write (18:24:17.41) is about 0.9 s; the Arrival row is stamped 18:24:17.34. The card stayed 2012 ms (frame gap in the compositor log). Not measured with a stopwatch protocol; the card was not noticed by the owner |

## Notes for the owner
- The 60-minute window is counted from the acceptance response (`responded_at_ms`), both ends inclusive.
- With Demo_Mode on, Invitations and Arrivals carry the Demo flag; a Demo Invitation links only to a Demo Arrival (the spec is silent; see `decisions.md` 9.5).
- The "Space removed" label is shown by the History screen (B3 part 2); the device check is H4 in `docs/validation/increment-b3-history-device.md`.

## Update 22 Nov 2026: owner-assisted session, partial device results

Build observed: ed403ca (code 7b70032, Room 8), existing installation; device time 13:06–13:22. NFC was enabled and the device was available. A read was attempted with FUGA closed and outside Recents, but FUGA did not come to the foreground and the database still had 0 Arrivals, so A1 remains **NOT VERIFIED**. The onboarding was then opened normally and was visibly pending; the owner read Space 1 once while onboarding was visible. The database remained unchanged at 0 Arrivals, 3 Invitation records, one normal limit row and zero Demo limit rows. A15 is **VERIFIED** for this run: no Arrival was written while onboarding was visible. The neutral Arrival message was not observed.

A2–A7 and A9–A14, A16–A18 are **NOT VERIFIED**. A8 is **SKIPPED** because no unregistered, foreign or weak test tag was used. A4 and A17 remain **PENDING** because no accessibility or font setting was changed. A18 was not measured. No device time or time zone was changed. The onboarding was not reset or completed, and no Space, Intention, History, limit or Invitation data was deleted or reset.


## Update 22 Nov 2026: owner-assisted B3 main flow

Build observed: ed403ca (code 7b70032, Room 8), Motorola Edge 60 Fusion, existing installation. The owner completed onboarding with Configure later, selected the approved Intention as the demo feed's preferred Intention, and pressed Save. This changed only that association; no deletion occurred. Demo_Mode was enabled, the blue Demo banner was visible in Settings, detection was started, and a Demo Invitation appeared after the demo feed reached the Demo threshold. In Options, the approved Intention, Other options, Later and Not now were visible. The owner selected the approved Intention, saw the confirmation screen, and closed it to Home.

The owner then read the registered tag for Space 1 once. Read-only inspection found exactly one Arrival. The newest Arrival had a non-null `invitation_id` linked to the accepted Demo Invitation, and its Demo flag matched the linked Invitation. Therefore A9 is **VERIFIED for the accepted/link portion**. The neutral Arrival message was not visibly observed, so that part of A9 and A18 remain **NOT VERIFIED**. A1 remains **NOT VERIFIED** because the closed-app attempt did not foreground FUGA and produced no Arrival. A2–A8 and A10–A17 remain **NOT VERIFIED**. The earlier A15 result remains valid: the onboarding-visible tag read produced no Arrival.

No device time or time zone was changed. Detection was stopped and Demo_Mode was turned off after validation. No Space, History or Intention was deleted, and no Demo reset was performed.


## Update 21 Nov 2026: short follow-up round, Arrival message and debounce

Build observed: ed403ca (code 7b70032), Room 8, Motorola Edge 60 Fusion, Android 16. Device time approximately 14:15–14:27. This was a non-destructive run. The owner-reported starting state was 4 Invitations and 1 linked Arrival. No clock, time zone, notification, TalkBack or font setting was changed.

A read of Space 1 with FUGA visible on Spaces added one Arrival. A read with FUGA on another screen added one Arrival and returned FUGA to the app. A read with FUGA in the background, without force-stop, added one Arrival and brought FUGA forward. The final read-only copy contained 6 Arrivals total and exactly 1 Invitation-linked Arrival; the Arrival schema had no token, hash, package, text or name field. Invitation and limit counts were unchanged by the reads.

A5 is **VERIFIED for the observed pair**: two reads within 5 seconds produced one new Arrival. A6 is **VERIFIED for the observed rotation**: one read followed immediately by rotation produced one new Arrival and no second row. A2 and A3 are **VERIFIED for the database write and navigation portions**. The background behavior is **VERIFIED for the database write and return-to-FUGA observation**. The neutral message itself remains **NOT VERIFIED**. UIAutomator dumps before and after the first read, at approximately 250 ms and 3 seconds, contained no matching message, Snackbar, toast or live-region marker. The current code presents this as a Compose card with a polite live region and removes it after about 2 seconds; it is not a notification. The likely cause is that the transient card had expired before the dump after the manual NFC action, especially for the background launch. This is an observation-timing explanation, not proof of a publication failure. Text was not changed.

A1, A4, A7, A8, A10–A14 and A15 remain as previously recorded. A16 is **NOT VERIFIED** because TalkBack was not enabled. A17 is **NOT VERIFIED** because font scale was not changed. A18 remains **NOT VERIFIED** because the message was not observed and no touch-to-message measurement was possible. Unregistered-tag testing was **SKIPPED** because no known safe test tag was available. No crash, migration or integrity anomaly occurred. FUGA was restored to the foreground; detection and Demo_Mode remained off.
## Haptic confirmation of a recorded Arrival (owner decision of 22 Nov 2026): checks A19 to A22
Built and tested on the PC only. Every row below is **NOT verified on the device**. The haptic is one short standard system haptic (`performHapticFeedback`, no flags) after a saved Arrival; it needs no `VIBRATE` permission. Do not print the serial, tokens, hashes, Intention text, Space names or other apps' package names.

| # | Check | Expected | Result |
|---|---|---|---|
| A19 | TalkBack off. With FUGA on Spaces, touch the registered tag of Space 1 once. | One short, subtle vibration at the moment the "visit noted" card appears; the card stays about 2 s; no sound; no extra notification. | NOT verified on the device |
| A20 | Touch an unregistered tag, a weak or incomplete read (move away early), and the same registered tag twice within 5 s. | No vibration for the unregistered, weak or incomplete read. For the second touch within 5 s, no second vibration (the card may show again). | NOT verified on the device |
| A21 | TalkBack on. Touch the registered tag of Space 1 once. | TalkBack announces the card text once (no repeat); the card stays about 2 s. | NOT verified on the device |
| A22 | Repeat A19 with the phone in silent mode, then with Do Not Disturb on, then with touch vibration off. | The system decides; FUGA does not detect or override it. Record the actual behavior for each case (vibration felt or not). | NOT verified on the device |

Also to record: a tag touch that launches FUGA from a closed app (one vibration at most, only if the Spaces screen appears within about 2 s), and a rotation right after a touch (no second vibration).
