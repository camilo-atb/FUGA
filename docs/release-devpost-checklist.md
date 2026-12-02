# GitHub Release and Devpost checklist

Prepared on 29 Nov 2026. Nothing here has been done yet. The ordered plan with who does what is in `docs/delivery-runbook.md` (Spanish); the texts to paste stay here, in English. Sources: `docs/verified-rules.md` (summary of the official rules), `.kiro/steering/submission.md`, `docs/delivery-checklist.md` (day-by-day plan), `docs/delivery-state.md` (verified items and limitations) and `docs/release-signing.md` (keystore, signing, the two APKs). Where the repository does not say something, the line is marked **confirm on the hackathon page** (https://kiroween.devpost.com/rules); do not assume it. Who: **owner** or **agent** (the agent writes text and commands, and never publishes, signs, uploads or deletes).

## 1. Before the Release

- [ ] Code frozen, final commit tested: `:domain:test`, `:app:testDebugUnitTest`, `:app:lintDebug`, `check-privacy.ps1` (agent runs them; `docs/delivery-checklist.md`).
- [ ] Both APKs built (section 2), FUGA signed with the release key and the demo feed signed with the same key (owner types the passwords; `docs/release-signing.md`).
- [ ] Both APKs checked: signature, not debuggable, permission list without INTERNET, SHA-256 of each (`docs/release-signing.md`, "Check the APK" and "Demo feed APK").
- [ ] The `versionName` of `fuga-1.0.0.apk` (`1.0.0`) matches the tag `v1.0.0`.
- [ ] Repository public, license shown as Apache-2.0 in About, `.kiro` visible at the root, no `.jks`, no scratch files in the tree (owner; `docs/delivery-checklist.md` items 1 to 5).

## 2. The two APKs (real data from the repository, 29 Nov 2026)

| File on the Release | Gradle module | applicationId | Version | Signing | Permissions in the manifest |
|---|---|---|---|---|---|
| `fuga-1.0.0.apk` | `:app` | `com.fuga.app` | 1.0.0 (code 1) | Release key, from `FUGA_*` variables (the `:app` release build reads them) | `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`. No INTERNET. |
| `fuga-demo-feed-0.1.0.apk` | `:demo-feed` | `com.fuga.demofeed` | 0.1.0 (code 1) | The module has no signing configuration: sign the unsigned release APK with the same key using `apksigner` (or attach the debug APK with a warning) | None declared. No INTERNET. |

What `:demo-feed` does: FUGA's own small feed app, with no third-party brand, so the judges can test detection without observing a real social app.

Build and prepare (commands in `docs/release-signing.md`; the owner types the passwords):

```
.\gradlew.bat :app:assembleRelease :demo-feed:assembleRelease
# app\build\outputs\apk\release\app-release.apk                       -> copy as fuga-1.0.0.apk
# demo-feed\build\outputs\apk\release\demo-feed-release-unsigned.apk  -> zipalign check, apksigner sign -> fuga-demo-feed-0.1.0.apk
```

Check each file (see `docs/release-signing.md`): `apksigner verify --print-certs` (same signer digest on both), `aapt2 dump badging` has no `application-debuggable`, `aapt2 dump permissions` has no `android.permission.INTERNET`, and `(Get-FileHash <file> -Algorithm SHA256).Hash`.

- [x] SHA-256 of `fuga-1.0.0.apk` (verified read-only on 1 Dec 2026): `9DA8BD1FE04637D897FDA21145B844F5A46C3FF40483F37B9384195BE2D4BDA4`.
- [x] SHA-256 of `fuga-demo-feed-0.1.0.apk` (verified read-only on 1 Dec 2026): `88473D36AD93C93014819F115FEFF6A3B0330871B5039C7228BFC9C9395D8C17`.
- [x] Signer certificate SHA-256 (the same on both files; a record of the signing key): `638fbdd8e898e515e6c80753d4d8031e4270a8d6ed7694b3b75610b71998aa2a`.
- [x] Demo feed APK: **attached** (owner decision, 1 Dec 2026). Only the two `.apk` files are attached; the `.idsig` file is not.
- [ ] If Option B of `docs/release-signing.md` is used instead (debug APK), say in the notes that it is a debuggable test helper with a different signature.

## 3. GitHub Release `v1.0.0` (owner creates it; agent wrote the notes)

- [ ] Tag `v1.0.0` on the final commit. Release title: "FUGA 1.0.0".
- [ ] Attach `fuga-1.0.0.apk` and (if approved) `fuga-demo-feed-0.1.0.apk`. Put both SHA-256 values in the notes, or attach `.sha256` files.
- [ ] The Release is public and both downloads work logged out. The build must stay free and unrestricted until the end of judging (verified rule).
- [ ] Paste the notes below; replace the bracketed markers.

### Release notes (English, ready to paste)

````
# FUGA 1.0.0

**Return to what matters.**

FUGA is a privacy-first Android app that notices long sessions in apps you chose and offers a voluntary way back to a personal intention. It works only on the phone, with optional NFC spaces and no backend. Built with Kiro for Kiroween 2026 (Frankenstein).

## Downloads

| File | What it is | SHA-256 |
|---|---|---|
| `fuga-1.0.0.apk` | FUGA (`com.fuga.app`, version 1.0.0) | `9DA8BD1FE04637D897FDA21145B844F5A46C3FF40483F37B9384195BE2D4BDA4` |
| `fuga-demo-feed-0.1.0.apk` | Demo Feed (`com.fuga.demofeed`, version 0.1.0): FUGA's own small feed app with no third-party brand, so you can test detection. Optional. It uses Android's default icon and is named "Demo Feed". | `88473D36AD93C93014819F115FEFF6A3B0330871B5039C7228BFC9C9395D8C17` |

Both files are signed with the same key. Signer certificate SHA-256 (record of the signing key): `638fbdd8e898e515e6c80753d4d8031e4270a8d6ed7694b3b75610b71998aa2a`. Check a hash on Windows with `Get-FileHash <file> -Algorithm SHA256`, or on Linux and macOS with `sha256sum <file>`.

## What it does

- Detects use of the apps you choose (usage events; raw events are not stored) and offers a quiet Invitation with three answers: View options, Later and Not now. "Not now" is always valid.
- You write Intentions (80 characters, up to 5 active). Without an active Intention there is no Invitation.
- An NFC tag can mark a Space. Touching it records an Arrival, which only means the phone was near the tag.
- Optional stay ("Rato"): time at a Space or with an Intention. Start it from an Arrival or by hand from Home; end it with the button or by touching the same tag. Minutes only, no timer. Invitations pause while a stay is active.
- A neutral local History with no streaks, points or scores. FUGA never blocks apps.

## History format

- A manual stay is one row in three lines: the kind ("Stay"), your Intention, and "Time: N min".
- A stay started from an Arrival shows the Space and the duration on the Arrival row. There is no duplicate row.
- A stay whose Arrival was removed by the 90-day retention shows the Space name on the second line.
- A stay that was never closed and was ended automatically after 12 hours shows "Unfinished stay", not the 12 hours.

## Install

1. Download `fuga-1.0.0.apk` and check the SHA-256.
2. Allow installs from your browser or file manager when Android asks.
3. If a debug build of FUGA is installed, uninstall it first. The signing key differs, and uninstalling deletes its data.
4. Open FUGA and follow the first launch steps. Each one is optional.
5. Write one Intention.

## Try it without an NFC tag

1. Optional: install `fuga-demo-feed-0.1.0.apk` (Demo Feed).
2. In FUGA, Settings: turn on Demo mode (15-second Threshold; its records are labeled "Demo"). On Home, tap "Start detection".
3. Observed apps: choose Demo Feed (or any app). Use it for about 15 seconds; an Invitation arrives without sound.
4. On Home, tap "Start a stay", wait a minute, then tap "End the stay". Open History to see the stay in three lines.
5. Turn Demo mode off afterwards.

## Permissions

FUGA (`com.fuga.app`):

- Usage access (`PACKAGE_USAGE_STATS`): read usage events of the apps you observe.
- Notifications (`POST_NOTIFICATIONS`): show Invitations and the service notice.
- NFC (`NFC`): read and write the tag of a Space (optional; the app installs on phones without NFC).
- Foreground service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`): keep local detection running.
- **No `INTERNET` permission.** No accounts, no analytics, no backup.

Demo Feed (`com.fuga.demofeed`): no permissions, no `INTERNET`.

## Known limitations

- FUGA was tested on a single device (Motorola Edge 60 Fusion, Android 16). Behavior on other phones, especially each manufacturer's battery management, is unknown.
- An Arrival records that the phone was near an NFC tag. It does not prove any activity, and a tag can be cloned. NFC is not a security mechanism.
- The following were checked on the phone (29 Nov 2026): the stay flow with an NFC tag (the offer on arrival, starting, ending with the same tag, 5-second debounce), the manual start, ending with the button, persistence after closing the app, the History duration, Invitations being suspended during a stay, and the "Later" and "Not now" answers. Touching the tag of a different Space during an active stay was not checked on the phone.
- Invitations peek in on screen for a few seconds, without sound or vibration, and then stay in the notification shade. They do not repeat in the same session. With Do Not Disturb on they only stay in the shade (checked by eye on the phone on 29 Nov 2026, one device).
- TalkBack was reviewed through automated semantics tests, but the app has not been walked through on the phone with TalkBack turned on.
- A stay is closed automatically after 12 hours; this is evaluated when the app opens and when the stay is read or written. There is no service, alarm or notification for a stay. This automatic close was tested only with automated tests.
- There are two color landscapes ("Bosque" and "Mar"). App search and the weekly reflection are not built.
- The local database is not encrypted. FUGA has no INTERNET permission, so there is no backup, sync or automatic update; uninstalling deletes the data.
- The build is an unminified test APK.
- Three design decisions stay open because there is no evidence from more devices: the definition of a prolonged session (D2), the `specialUse` service type (D10) and the battery exemption (D12). The notification importance (D17) was closed by the owner on 29 Nov 2026 after checking it by eye on the phone.
- FUGA makes no claim to improve attention or health.

Tested on: Motorola Edge 60 Fusion, Android 16. Requires Android 10 (API 29) or later.

Source, specs and how Kiro was used: see the repository (`README.md`, `.kiro/`, `docs/kiro-usage.md`). License: Apache-2.0.
````

(Before pasting: delete from the limitations any line the owner has verified on the phone since 29 Nov, and keep `docs/delivery-state.md` in sync. The demo feed is attached, so its row stays.)

## 4. README and links (agent, after the owner gives the URLs)

- [ ] README: replace `[RELEASE_URL]` (top of the file and "Install the APK") and `[VIDEO_URL]`; remove the "not published yet" wording once the Release exists (the `[CONFIRM]` marker of the demo feed is already removed: it is attached).
- [ ] README "Known limitations" matches `docs/delivery-state.md`.
- [ ] Every link in the README opens logged out.

## 5. Devpost form (owner fills it; agent prepares the text)

| Field | What to put | Source | Status |
|---|---|---|---|
| Project name, tagline | FUGA, "Return to what matters." | `docs/delivery-checklist.md` item 6 | pending |
| Category | **Frankenstein** (a chimera of technologies: usage events, local rules, notifications, NFC and Room in one app; wording is the owner's) | `submission.md`, `verified-rules.md` | owner |
| Text description of the features | The README sections "What FUGA is", "What FUGA is not" and "Features as built", in English. No claim that FUGA improves attention or health. | README | agent writes, owner reviews |
| How Kiro was used | Short version of `docs/kiro-usage.md`: specs (requirements, design, tasks, decisions), five steering files, two hooks (`domain-tests`, `privacy-check`), property-based testing with Kotest in `:domain`, spec-driven task execution. Only what was really used. Link the file in the public repository. | `docs/kiro-usage.md` | agent writes |
| Test build URL | The GitHub Release page | Section 3 | owner |
| Testing instructions for the judges | See the text below | this file | agent writes |
| Demo video URL | Public YouTube link, under 3:00, watched logged out | `docs/demo-video-script.md` | owner |
| Repository URL | The public GitHub repository | Section 1 | owner |
| Bonus categories | Bonus Blog, Social Blitz, Best Demo (pursued); others not pursued | `submission.md` | owner |
| Blog and social links | Blog post URL that mentions Kiroween 2026; post that starts with `#KiroweenHackathon26` | bonus table in `docs/delivery-checklist.md` | owner |
| Limitations | The English block of `docs/delivery-state.md` (same as the Release notes) | `delivery-state.md` | agent writes |
| Description length limit, separate fields for build and Kiro write-up, accepted image formats, team field | **confirm on the hackathon page** (not in the repository) | - | owner |

### Testing instructions for the judges (English; works without an NFC tag)

```
Requirements: an Android 10+ phone (tested on Android 16). NFC is optional.
Files on the GitHub Release: fuga-1.0.0.apk (FUGA) and fuga-demo-feed-0.1.0.apk (Demo Feed, a small feed app made for this project; no third-party brand; no permissions). SHA-256 values are in the release notes.
Note: Demo Feed has no icon of its own, so Android shows its default icon; look for the app named "Demo Feed".
1. Install fuga-1.0.0.apk, then fuga-demo-feed-0.1.0.apk. Allow installs from unknown sources when asked.
2. Open FUGA. Grant Usage access and Notifications when the first launch asks (both are needed for Invitations). Skip battery and NFC.
3. Intentions: write one short Intention (for example "Read a few pages").
4. Settings: turn Demo mode on (15-second Threshold, its own limits; records are labeled Demo). On Home, "Start detection".
5. Observed apps: choose Demo Feed.
6. Open Demo Feed and use it for about 15 seconds. FUGA posts an Invitation (no sound). Open it and choose the Intention.
7. Without a tag, on Home tap "Start a stay", wait a minute, then tap "End the stay". Open History: the stay shows in three lines with its time.
8. With an NFC tag: Spaces > Register a Space, touch the tag, link the Intention; touch the tag again to record an Arrival and optionally start a stay. Touch the same tag to end it. The History shows the Space and the duration on the Arrival row.
9. Everything stays on the phone. Settings > Delete the History removes the records. Turn Demo mode off when done.
```

(The demo feed is attached to the Release, so these steps stand as written.)

## 6. Final checklist by day (until Fri 4 Dec 2026, 2:00 PM PT)

Details are in `docs/delivery-checklist.md`. Owner = the owner decides, types passwords, uploads or publishes. Agent = writes documents and commands; never signs, publishes, uploads, installs or deletes.

| Day | Task | Who |
|---|---|---|
| Sun 29 and Mon 30 Nov | Guided manual round M1 to M7 on the phone; fill the table in `docs/delivery-state.md` | owner |
| Sun 29 and Mon 30 Nov | Fix or write a limitation line for each failure | agent, owner approves |
| Tue 1 Dec | Decide the freeze; agent runs the final tests, lint and privacy check | owner decides, agent runs |
| Tue 1 Dec | Create the keystore and two backups outside the repository | owner |
| Tue 1 Dec | Build both APKs; sign `:app` through the `FUGA_*` variables; sign the demo feed with `apksigner`; verify; SHA-256 of each | agent prepares, owner types passwords |
| Tue 1 Dec | Decide whether the demo feed APK is attached (recommended: yes) | owner |
| Tue 1 Dec | Read-only backup, then data cleanup or clean install of the signed APK (loses data) | owner approves each step |
| Tue 1 Dec | Walk the signed release once on the phone | owner |
| Wed 2 Dec | Record, upload and watch the video logged out | owner |
| Wed 2 Dec | Make the repository public; check About shows Apache-2.0 | owner |
| Wed 2 Dec | Create the Release `v1.0.0`, attach the APK(s), paste the notes with the SHA-256 values | owner |
| Wed 2 Dec | README links, Devpost text and judge instructions updated | agent, after the owner gives the URLs |
| Wed 2 Dec | Fill the Devpost form as a saved draft; bonus posts | owner |
| Thu 3 Dec | Open repository, both downloads and video logged out; submit; keep the confirmation | owner |
| Fri 4 Dec | Emergency only, before 2:00 PM PT (convert to local time first) | owner |

## 7. Final checks before pressing Submit (owner)

- [ ] Open the repository, the Release APK downloads and the video logged out (private window).
- [ ] `/.kiro` is visible at the repository root, and `.gitignore` does not ignore it.
- [ ] The video is under 3:00 and has no third-party trademark or copyrighted music.
- [ ] All the text is in English, or has an English translation (see `verified-rules.md`; the Spanish steering and spec files such as `visual-design.md` and `rato-spec.md` are repository documents: whether they need an English summary is to **confirm on the hackathon page**).
- [ ] Re-read https://kiroween.devpost.com/rules once more for changes.
- [ ] Submit on 2 or 3 Dec; keep the confirmation. Deadline: 4 Dec 2026, 2:00 PM PT.
