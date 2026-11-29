# GitHub Release and Devpost checklist

Prepared on 29 Nov 2026. Nothing here has been done yet. Sources: `docs/verified-rules.md` (summary of the official rules), `.kiro/steering/submission.md`, `docs/delivery-checklist.md` (day-by-day plan) and `docs/delivery-state.md` (verified items and limitations). Where the repository does not say something, the line is marked **confirm on the hackathon page** (https://kiroween.devpost.com/rules); do not assume it. Who: **owner** or **agent** (the agent writes text and commands, and never publishes, signs, uploads or deletes).

## 1. Before the Release

- [ ] Code frozen, final commit tested: `:domain:test`, `:app:testDebugUnitTest`, `:app:lintDebug`, `check-privacy.ps1` (agent runs them; `docs/delivery-checklist.md`).
- [ ] Signed APK built and checked: signature, not debuggable, permission list without INTERNET, SHA-256 (owner types the passwords; `docs/release-signing.md`, "Check the APK").
- [ ] The `versionName` of the APK (`1.0.0`) matches the tag.
- [ ] Repository public, license shown as Apache-2.0 in About, `.kiro` visible at the root, no `.jks`, no scratch files in the tree (owner; `docs/delivery-checklist.md` items 1 to 5).

## 2. GitHub Release `v1.0.0` (owner creates it; agent writes the notes)

- [ ] Tag `v1.0.0` on the final commit. Release title: "FUGA 1.0.0".
- [ ] Attach `app-release.apk` (give it a clear name such as `fuga-1.0.0.apk`) and the SHA-256 as text in the notes, or as a file `fuga-1.0.0.apk.sha256`.
- [ ] The Release is public and the download works logged out. The build must stay free and unrestricted until the end of judging (verified rule).
- [ ] The notes contain the sections below.

### Release notes template (English; fill the brackets)

```
FUGA 1.0.0 - Return to what matters.

FUGA is a privacy-first Android app that notices long sessions in apps you chose and offers a voluntary way back to a personal intention. It works only on the phone, with optional NFC spaces and no backend.

What it does
- Detects use of the apps you choose (usage events, no raw events stored) and offers a quiet Invitation: View options, Later, Not now.
- You write Intentions (80 characters). An NFC tag can mark a Space; touching it records an Arrival (proximity only).
- Optional stay ("Rato"): time at a Space or with an Intention, started from an Arrival or by hand, ended with the button or the same tag. Minutes only, no timer.
- A neutral local History. No streaks, points or scores. It never blocks apps.

Install
1. Download fuga-1.0.0.apk below. Check the SHA-256: [hash].
2. Allow installs from your browser or file manager. If a debug build of FUGA is installed, uninstall it first (this deletes its data: the signing key differs).
3. Open FUGA and follow the first launch steps. Each one is optional.
4. Write one Intention. Without an active Intention there is no Invitation.

Permissions and why
- Usage access (PACKAGE_USAGE_STATS): read usage events of the apps you observe.
- Notifications (POST_NOTIFICATIONS): show Invitations and the service notice.
- NFC: read and write the tag of a Space (optional).
- Foreground service (special use): keep local detection running.
- No INTERNET permission. No accounts. No analytics.

Limitations
[Paste the English block from docs/delivery-state.md, "Estado de limitaciones para Devpost", with the lines the owner has since verified removed.]

Tested on one device: Motorola Edge 60 Fusion, Android 16. Source: this repository. License: Apache-2.0.
```

## 3. README and links (agent, after the owner gives the URLs)

- [ ] README "Install the APK": replace the "not published yet" sentence with the Release link.
- [ ] README: add the video link and the Release link near the top; check that "Known limitations" matches `docs/delivery-state.md`.
- [ ] Check that every link in the README opens logged out.

## 4. Devpost form (owner fills it; agent prepares the text)

| Field | What to put | Source | Status |
|---|---|---|---|
| Project name, tagline | FUGA, "Return to what matters." | `docs/delivery-checklist.md` item 6 | pending |
| Category | **Frankenstein** (a chimera of technologies: usage events, local rules, notifications, NFC and Room in one app; wording is the owner's) | `submission.md`, `verified-rules.md` | owner |
| Text description of the features | The README sections "What FUGA is", "What FUGA is not" and "Features as built", in English. No claim that FUGA improves attention or health. | README | agent writes, owner reviews |
| How Kiro was used | Short version of `docs/kiro-usage.md`: specs (requirements, design, tasks, decisions), five steering files, two hooks (`domain-tests`, `privacy-check`), property-based testing with Kotest in `:domain`, spec-driven task execution. Only what was really used. Link the file in the public repository. | `docs/kiro-usage.md` | agent writes |
| Test build URL | The GitHub Release page | Section 2 | owner |
| Testing instructions for the judges | See the text below | this file | agent writes |
| Demo video URL | Public YouTube link, under 3:00, watched logged out | `docs/demo-video-script.md` | owner |
| Repository URL | The public GitHub repository | Section 1 | owner |
| Bonus categories | Bonus Blog, Social Blitz, Best Demo (pursued); others not pursued | `submission.md` | owner |
| Blog and social links | Blog post URL that mentions Kiroween 2026; post that starts with `#KiroweenHackathon26` | bonus table in `docs/delivery-checklist.md` | owner |
| Limitations | The English block of `docs/delivery-state.md` | `delivery-state.md` | agent writes |
| Description length limit, separate fields for build and Kiro write-up, accepted image formats, team field | **confirm on the hackathon page** (not in the repository) | - | owner |

### Testing instructions for the judges (English; works without an NFC tag)

```
Requirements: an Android 10+ phone (tested on Android 16). NFC is optional.
1. Install fuga-1.0.0.apk from the Release (check the SHA-256 in the notes). Allow installs from unknown sources when asked.
2. Open FUGA. Grant Usage access and Notifications when the first launch asks (both are needed for Invitations). Skip battery and NFC.
3. Intentions: write one short Intention (for example "Read a few pages").
4. Settings: turn Demo mode on (15-second Threshold, its own limits, records are labeled Demo). On Home, "Start detection".
5. Observed apps: choose the bundled demo feed app (:demo-feed) if it is installed from the second APK in the Release [confirm that this APK is attached], or any app you want to test with.
6. Use the observed app for about 15 seconds. FUGA posts an Invitation (no sound). Open it, choose the Intention.
7. Without a tag, use Home: "Start a stay", wait a minute, "End the stay". Open History: the stay shows in three lines with its time.
8. With an NFC tag: Spaces > Register a Space, touch the tag, link the Intention; touch the tag again to record an Arrival and optionally start a stay.
9. Everything stays on the phone. Settings > Delete the History removes the records.
```

(Step 5: today the repository builds `:demo-feed` as its own module. Decide before the Release whether its APK is attached, and fix the line. The text above is a draft, not a promise.)

## 5. Final checks before pressing Submit (owner)

- [ ] Open the repository, the Release APK download and the video logged out (private window).
- [ ] `/.kiro` is visible at the repository root, and `.gitignore` does not ignore it.
- [ ] The video is under 3:00 and has no third-party trademark or copyrighted music.
- [ ] All the text is in English, or has an English translation (see `verified-rules.md`; the Spanish steering and spec files such as `visual-design.md` and `rato-spec.md` are repository documents: whether they need an English summary is to **confirm on the hackathon page**).
- [ ] Re-read https://kiroween.devpost.com/rules once more for changes.
- [ ] Submit on 2 or 3 Dec; keep the confirmation. Deadline: 4 Dec 2026, 2:00 PM PT.
