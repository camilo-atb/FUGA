# Demo video script

Target length 2:30. Hard limit 3:00 (official rule: public on YouTube, under 3 minutes). Show the real app on the real device in Demo_Mode. Captions in English. Do not show anything FUGA does not do.

## Rules for the recording

- **No third-party trademarks.** Hide other apps' icons and content: clear the notification shade, remove other apps' status bar icons if possible, use Do Not Disturb, and keep the home screen and recents off screen. The observed app is the neutral `:demo-feed`, not a third-party app.
- **No copyrighted music.** Use no music, or music you own or that is cleared for use.
- **English.** Record with the phone and FUGA in English and add English captions. A Spanish UI is acceptable only with English captions. Recording in English is recommended.
- **Real data only.** Real Intention, real Space, real tag, real Invitation. No faked screens. Test data may be cleaned first (see `docs/demo-data-cleanup.md`). Use a neutral Intention and Space name. Do not read out personal text you want kept private.
- **Demo label visible.** Demo_Mode shows a banner and a "Demo" label on the records. Say in a caption that Demo mode uses a 15-second Threshold and separate limits so the demo is short.
- **Make no claim** that FUGA improves attention. Say that NFC records proximity only.
- Do not show the device serial, a notification with private text, or the keystore or any password.

## Shot list

| Time | Screen | Action | Caption (English) |
|---|---|---|---|
| 0:00 to 0:12 | Home | Open FUGA. Show the Claro and the Intention in the serif font. Hold for 3 seconds. | "FUGA: Return to what matters." / "Local and private. No INTERNET permission." |
| 0:12 to 0:25 | Settings | Open Settings and switch Demo mode on. Show the Demo banner. | "Demo mode: a 15-second Threshold and its own limits, only for this demo." |
| 0:25 to 0:35 | Home | Start the detection. Show the "Detection active" chip and the lit Claro. | "FUGA watches only the apps you chose, on this phone." |
| 0:35 to 0:55 | `:demo-feed` | Open the demo feed and scroll it for about 20 seconds. | "A session in an observed app." |
| 0:55 to 1:10 | Notification shade | Pull down the shade when the Invitation appears. Show View options, Later and Not now. | "A quiet Invitation. Not now is always fine." |
| 1:10 to 1:30 | Options screen | Tap View options. Show the Intention and tap it. | "You choose what to return to." |
| 1:30 to 1:55 | Spaces / the tag | Walk to the desk with the tag. Touch the phone to the tag. Show the ring and the Arrival card. | "Arrival noted. Only that you were near is recorded." (The haptic cannot be seen: say it in the caption.) |
| 1:55 to 2:10 | History | Open History. Show the Invitation and the linked Arrival, both marked Demo. | "A neutral local record. No scores, no streaks." |
| 2:10 to 2:22 | Settings | Show Theme (System / Light / Dark) and Language. Switch the theme once. | "English and Spanish. Light and dark." |
| 2:22 to 2:30 | Home | Return to Home. Hold the final frame. | "No backend. No accounts. No INTERNET. Everything stays on this phone. NFC records proximity only." |

If the time is over 2:45 in the first take, shorten the feed scroll and the Settings shot first. Never cut the Invitation, the Intention choice or the Arrival.

## Checklist before recording

- [ ] Phone charged (above 60 %) and on a charger or a power bank during the take.
- [ ] NFC on. The tag is in place and is already registered as a Space linked to the Intention.
- [ ] FUGA and `:demo-feed` installed from the build you will publish (release build if possible).
- [ ] Usage access and notifications allowed. Detection runs without an error state on Home.
- [ ] Demo mode on, banner visible. Demo limits reset if the demo daily cap is used up (Settings > Reset demo limits).
- [ ] Test data cleaned, only with the owner's approval (`docs/demo-data-cleanup.md`).
- [ ] Do Not Disturb on, and the notification shade empty except FUGA. Status bar free of other apps' icons.
- [ ] Phone language English. Screen brightness fixed, auto-rotate off, screen timeout long enough.
- [ ] Recorder ready at 1080p: the phone's built-in recorder, or `adb shell screenrecord --bit-rate 12000000 /sdcard/fuga-demo.mp4` (add `--size` only if the default is not 1080p; each file is limited to 3 minutes, so record each part separately). Pull the file with `adb pull`. The tag touch is easier with the built-in recorder because the phone is not tethered to the cable.
- [ ] Do one dry run with the stopwatch. Record the real time.
- [ ] After recording: watch the video on a computer and check that no other app's name, logo or notification is visible and that no private text appears.
- [ ] Add English captions, no copyrighted music, upload as Public on YouTube, watch it logged out and confirm the length is under 3:00.

## Fallback if the Invitation is slow

1. Keep scrolling the feed. Demo mode checks every second and the Threshold is 15 seconds of continuous use, so the usual delay is short. Do not leave the feed: leaving for more than the interruption tolerance (30 seconds) ends the session (30 seconds is the initial target of D2, which is still open).
2. Check Home: detection must be active. If it says stopped, start it and repeat the take.
3. Check that the demo limits did not block it (cap, quiet hours, pause after "Later", three "Not now" in a row). Use Settings > Reset demo limits and repeat.
4. Check that notifications are allowed for FUGA and that Do Not Disturb is not hiding the notification.
5. If the Invitation still does not appear, record the take again and cut the waiting time in the edit. Do not stage or fake an Invitation.
6. If the Arrival is not read, check that NFC is on, touch the back of the phone again and wait a few seconds. A repeated read within 5 seconds counts once.
