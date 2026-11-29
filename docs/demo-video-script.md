# Demo video script

Target length 2:40. Hard limit 3:00 (official rule: public on YouTube, under 3 minutes). Show the real app on the real device in Demo_Mode. Captions in English. Do not show anything FUGA does not do.

## Rules for the recording

- **No third-party trademarks.** Hide other apps' icons and content: clear the notification shade, remove other apps' status bar icons if possible, keep Do Not Disturb OFF (with Do Not Disturb the Invitation does not peek in) and silence or pause other apps' notifications from Android settings instead, and keep the home screen and recents off screen. The observed app is the neutral `:demo-feed`, not a third-party app.
- **No copyrighted music.** Use no music, or music you own or that is cleared for use.
- **English.** Record with the phone and FUGA in English and add English captions. A Spanish UI is acceptable only with English captions. Recording in English is recommended.
- **Real data only.** Real Intention, real Space, real tag, real Invitation. No faked screens. Test data may be cleaned first (see `docs/demo-data-cleanup.md`). Use a neutral Intention and Space name. Do not read out personal text you want kept private.
- **Demo label visible.** Demo_Mode shows a banner and a "Demo" label on the records. Say in a caption that Demo mode uses a 15-second Threshold and separate limits so the demo is short.
- **Make no claim** that FUGA improves attention. Say that NFC records proximity only.
- Do not show the device serial, a notification with private text, or the keystore or any password.

## Shot list (main plan, with the tag; total 2:40, limit 3:00)

Status column: **OK** = the step was checked on the Motorola (see `docs/validation/`); **PENDING** = depends on a manual test the owner has not done yet (`docs/validation/final-device-round.md`, `docs/delivery-checklist.md`). Do not film a PENDING shot as final until its test passed once.

| Time | Screen | Action | Caption (English) | Depends on |
|---|---|---|---|---|
| 0:00 to 0:10 | Home | Open FUGA. Show the Claro and the Intention in the serif font. Hold for 3 seconds. | "FUGA: Return to what matters." / "Local and private. No INTERNET permission." | OK (checked by eye by the owner on 29 Nov 2026, dark and light; F4 closed). The final theme is chosen by the owner before recording. |
| 0:10 to 0:20 | Settings | Switch Demo mode on. Show the Demo banner. | "Demo mode: a 15-second Threshold and its own limits, only for this demo." | OK (Demo profile, earlier rounds) |
| 0:20 to 0:28 | Home | Start the detection. Show the "Detection active" chip and the lit Claro. | "FUGA watches only the apps you chose, on this phone." | OK (chip and light, checked by eye on 29 Nov 2026) |
| 0:28 to 0:50 | `:demo-feed` | Scroll the neutral demo feed for about 20 seconds. | "A session in an observed app." | OK (detection chain, earlier rounds) |
| 0:50 to 1:05 | Notification shade | The Invitation peeks in for a few seconds without sound or vibration, then stays in the shade: pull down the shade to show View options, Later and Not now. | "A quiet Invitation. Not now is always fine." | OK (peek-in and shade, checked by eye on 29 Nov 2026; "Later" and "Not now" checked in round M6; they are not pressed in this shot) |
| 1:05 to 1:20 | Options screen | Tap View options. Show the Intention and tap it. | "You choose what to return to." | OK (earlier rounds) |
| 1:20 to 1:40 | The tag | Touch the phone to the tag. Show the ring and the card with "Start a stay" and "Just log the arrival". | "Arrival noted. Only that you were near is recorded. Starting a stay is optional." (The haptic cannot be seen: say it in the caption.) | OK (NFC flow, round M2 of 29 Nov 2026; the haptic and the ring were felt and seen by the owner) |
| 1:40 to 1:50 | Home | Choose "Start a stay". Home shows the Intention, the line with the Space and the time in minutes, and "End the stay". | "Time in minutes, no seconds. No notification, no timer." | OK (start from an Arrival, M2; the Home line of a stay, M2) |
| 1:50 to 2:00 | Any | Cut: use the real clock, stay at least 1 minute, and put "Time passes" on screen if you cut. Do not edit the minutes shown. | "Time passes (cut)." | OK (minutes shown) |
| 2:00 to 2:15 | The tag | Touch the same tag. The stay ends and the brief message shows the minutes. No new Arrival is created. | "Touch the same tag, or use the button, to end the stay." | OK (end with the same tag, no new Arrival, M3) |
| 2:15 to 2:30 | History | Open History. Show the day heading, the Invitation, and the Arrival row with its lines: the Space, "After an Invitation" and "Time: N min", marked Demo. | "A neutral local record. No scores, no streaks." | OK for the duration in the database and for a manual stay on screen; the History screen with an Arrival row that has a stay was not reviewed on screen after the NFC flow (PENDING: look at it once before recording) |
| 2:30 to 2:40 | Home | Return to Home and hold the final frame. | "No backend. No accounts. No INTERNET. Everything stays on this phone. NFC records proximity only." | OK |

History in this video follows the approved delivery behavior (D32-N7, provisional, 29 Nov 2026): with the tag, the stay shows on the **Arrival row** (Space, "After an Invitation" if linked, "Time: N min"), with no separate row; with the manual start (plan B), the stay is a **three-line row** (kind, Intention, "Time: N min"). Do not show both for the same stay.

Do not show: a notification with a stopwatch (a stay has none), a weekly sentence (not built), a third-party app, an Intention text you want to keep private, or any password or serial number.

## Plan B: no tag (manual start, all steps checked on the device)

Use it if the tag or NFC fails in the take, or if the NFC test is still pending when you must record. Replace the shots from 1:20 to 2:30 with these; shots 0:00 to 1:20 stay the same. Total about 2:40.

| Time | Screen | Action | Caption (English) | Depends on |
|---|---|---|---|---|
| 1:20 to 1:30 | Home | After choosing the Intention, tap "Start a stay" (a tonal button, not the primary one). | "No tag? Start a stay by hand." | OK (checked on 29 Nov 2026) |
| 1:30 to 1:45 | Home | Show the line "Since <time> · N min" and the single primary "End the stay". Optionally close and reopen the app to show the stay is still there. | "Time in minutes. It stays when you close the app." | OK (persistence checked) |
| 1:45 to 2:00 | Home | Tap "End the stay". Show the brief closing message. | "End it with the button." | OK |
| 2:00 to 2:25 | History | Open History. Show the stay row in three lines: "Stay" with the time of day, the Intention in the serif font, "Time: N min". Show the Invitation row too. | "Three lines, no seconds, no totals." | OK (checked on 29 Nov 2026) |
| 2:25 to 2:40 | Home | Return to Home, final frame. | Same final caption as the main plan. | OK |

If you want the three-line stay row in the main plan too, add a manual stay of at least 1 minute after the tag shots (about 20 seconds more: stay under 3:00).

The Invitations are paused while a stay is active (also in Demo mode), so end the stay before the next take (this suspension was checked on the phone on 29 Nov 2026, round M5 of `final-device-round.md`). Clean the stay rows afterwards (`docs/demo-data-cleanup.md`).

If the time is over 2:45 in the first take, shorten the feed scroll, the Settings shot and the "time passes" cut first (in that order). Never cut the Invitation, the Intention choice or the stay shots.
## Checklist before recording

- [ ] Phone charged (above 60 %) and on a charger or a power bank during the take.
- [ ] NFC on. The tag is in place and is already registered as a Space linked to the Intention.
- [ ] FUGA and `:demo-feed` installed from the build you will publish (release build if possible).
- [ ] Usage access and notifications allowed. Detection runs without an error state on Home.
- [ ] Demo mode on, banner visible. Demo limits reset if the demo daily cap is used up (Settings > Reset demo limits).
- [ ] Test data cleaned, only with the owner's approval (`docs/demo-data-cleanup.md`).
- [ ] Do Not Disturb OFF (with Do Not Disturb the Invitation does not peek in; silence or pause other apps' notifications from Android settings before recording), and the notification shade empty except FUGA. Status bar free of other apps' icons.
- [ ] Phone language English. Screen brightness fixed, auto-rotate off, screen timeout long enough.
- [ ] Recorder ready at 1080p: the phone's built-in recorder, or `adb shell screenrecord --bit-rate 12000000 /sdcard/fuga-demo.mp4` (add `--size` only if the default is not 1080p; each file is limited to 3 minutes, so record each part separately). Pull the file with `adb pull`. The tag touch is easier with the built-in recorder because the phone is not tethered to the cable.
- [ ] Do one dry run with the stopwatch. Record the real time.
- [ ] After recording: watch the video on a computer and check that no other app's name, logo or notification is visible and that no private text appears.
- [ ] Add English captions, no copyrighted music, upload as Public on YouTube, watch it logged out and confirm the length is under 3:00.

## Fallback if the Invitation is slow

1. Keep scrolling the feed. Demo mode checks every second and the Threshold is 15 seconds of continuous use, so the usual delay is short. Do not leave the feed: leaving for more than the interruption tolerance (30 seconds) ends the session (30 seconds is the initial target of D2, which is still open).
2. Check Home: detection must be active. If it says stopped, start it and repeat the take.
3. Check that the demo limits did not block it (cap, quiet hours, pause after "Later", three "Not now" in a row). Use Settings > Reset demo limits and repeat.
4. Check that notifications are allowed for FUGA and that Do Not Disturb is off (it stops the Invitation from peeking in).
5. If the Invitation still does not appear, record the take again and cut the waiting time in the edit. Do not stage or fake an Invitation.
6. If the Arrival is not read, check that NFC is on, touch the back of the phone again and wait a few seconds. A repeated read within 5 seconds counts once.
