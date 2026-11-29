# Delivery checklist (Kiroween 2026)

Mapped to `docs/verified-rules.md`. Deadline: 4 Dec 2026, 2:00 PM PT, no extensions. Submit with margin on 2 or 3 Dec. Re-read the official rules at https://kiroween.devpost.com/rules before submitting.

Status values: **done** (verified), **pending** (agent work not done yet), **owner** (only the owner can do it or approve it).

Read-only checks run on 28 Nov 2026 at HEAD `a083bed`:

| Command | Result |
|---|---|
| `git check-ignore -v .kiro` | No output, exit code 1: `.kiro` is not ignored |
| `git ls-files .kiro` (counted with `Measure-Object`) | 15 tracked files (specs, steering, hooks and hook scripts) |
| Unauthenticated request to the repository URL | HTTP 404, consistent with a private repository |

## Required items

| # | Rule (verified-rules.md) | Item | Status | Notes |
|---|---|---|---|---|
| 1 | Public GitHub repository | Repository public before delivery | owner | Private on 28 Nov (HTTP 404 when logged out). Owner makes it public in GitHub Settings. After that, open the URL logged out to confirm. |
| 2 | Open-source license detectable | `LICENSE` (Apache-2.0) tracked at the root | pending | The file is tracked. GitHub must show "Apache-2.0" in the About section: only checkable after the repository is public. |
| 3 | `/.kiro` at the root, not in `.gitignore` | `.kiro` tracked | done | See the check table above. Re-run both commands before submitting. |
| 4 | All source, assets and instructions | README with install, build and test steps | done | `README.md` rewritten on 28 Nov. Re-read it after the Release exists and add the links. |
| 5 | Same | No secrets, no keystore, no scratch files committed | pending | Run `check-privacy.ps1` and a full-tree secret scan (task 13.7, 18.1). Do not commit `.validation-scratch/`, `scratch/` or `assets/`. |
| 6 | Repository identity | GitHub About description and tagline | owner | Tagline: "Return to what matters." Description: "FUGA is a privacy-first Android app that detects prolonged use of selected apps and offers a voluntary transition back to a personal intention, entirely on-device, with optional NFC spaces and no backend." (from `decisions.md` 1.2). |
| 7 | Working app, installable | Release APKs attached to a GitHub Release: `fuga-1.0.0.apk` and `fuga-demo-feed-0.1.0.apk` | owner | Needs a non-debuggable, signed release build (task 15.5, 18.1), a clean install on the Motorola, and the upload. No keystore or password goes in the repository. Build type prepared on 28 Nov (docs/release-signing.md); the owner still creates the keystore. The demo feed APK is signed with the same key (`docs/release-signing.md`, "Demo feed APK"); attaching it is the owner's decision (recommended). |
| 8 | Testing instructions in the form | Install and test steps (task 16.2) | pending | The base is in the README. The text is ready in `docs/release-devpost-checklist.md` (Demo mode, the demo feed APK and the no-tag test); paste it into the form after the owner decides whether the demo feed is attached. |
| 9 | Demo video under 3 minutes, public on YouTube | Script, recording, edit, upload | owner | Script: `docs/demo-video-script.md`. Cleanup first: `docs/demo-data-cleanup.md`. Verify logged out, length under 3:00. No third-party trademarks or copyrighted music. |
| 10 | Video link in the README | Add the YouTube link | pending | After the upload. |
| 11 | Write-up of how Kiro was used (only what was used) | Kiro usage text | done | `docs/kiro-usage.md`. Paste a short version in the form and link the file. |
| 12 | Text description of the features | Feature description for the form | pending | Take it from the README "Features as built". No claim that FUGA improves attention. |
| 13 | Category | Frankenstein | owner | Select in the form. |
| 14 | All materials in English | Documents and captions in English | pending | `fuga-evaluacion-estrategica.md` (tracked, Spanish) already has an English summary in `docs/strategic-evaluation-summary.md`; the owner decides whether to keep the Spanish original (task 16.7). Other documents and the validation records were not re-checked for Spanish text. Video captions in English. |
| 15 | Device validation before delivery | Final checks on the Motorola | owner | Tasks 13.x and 15.x: TalkBack, 200 % font, battery, airplane mode, traffic capture, and a 5-minute run of the central chain. Not done on the latest build. Round of 28 Nov: `docs/validation/final-device-round.md` (adb-only checks done, the rest BLOCKED for the owner, including the whole Stay ("Rato") flow). Delivery state: `docs/delivery-state.md`. |

## Bonus items (optional)

| Bonus | Item | Status | Notes |
|---|---|---|---|
| Bonus Blog | Public post during the Submission Period that mentions Kiroween 2026 | owner | Keep the URL for the form. Mention only tools actually used. |
| Social Blitz | Public post that starts with `#KiroweenHackathon26` | owner | Keep the link for the form. |
| Best Demo | Strong Presentation score | owner | Depends on the video. |
| Kiro credits | Request by 1 Dec 2026 12:00 PM PT, redeem by 4 Dec | owner | Only if still wanted. |

## Devpost form fields

| Field | Source | Status |
|---|---|---|
| Project name and tagline | FUGA, "Return to what matters." | pending |
| Description | Item 12 | pending |
| Repository URL | After item 1 | owner |
| Test build URL (Release) | After item 7 | owner |
| Testing instructions | Item 8 | pending |
| Demo video URL | After item 9 | owner |
| Category and bonus categories | Frankenstein, plus the bonuses above | owner |
| Kiro usage write-up | Item 11 | pending (text ready) |
| Blog and social links | Bonus items | owner |

## Final steps

| Step | Status |
|---|---|
| Convert the deadline to the owner's local time (2:00 PM PT) | owner |
| Submit on 2 or 3 Dec and keep the confirmation | owner |
| No feature changes after submitting | owner |

## Day-by-day plan to the deadline (updated 29 Nov 2026)

Deadline: **Fri 4 Dec 2026, 2:00 PM PT**. Plan to submit on **Wed 2 or Thu 3 Dec**; 4 Dec is only for an emergency. Who: **owner** = the owner does it or approves it; **agent** = the agent prepares it (documents, commands), and never runs a destructive step. Nothing below has been executed yet. Order matters: tests on the phone first, then freeze, then the signed APK (which needs an uninstall and loses data).

**Update, 29 Nov 2026 (owner decisions).** Functional development is FROZEN. D17 and F4 are CLOSED. The guided manual round (M1 to M7) is done; the owner decided not to do TalkBack (stays a limitation). The language-change flicker (F13) is an accepted finding and is not a main limitation. The old notification channel is kept. The unsigned release APKs were pre-checked read-only (docs/release-signing.md). The step-by-step plan, with who does what, is docs/delivery-runbook.md (in Spanish); where it differs from the list below, the runbook wins. The unchecked boxes of Sun 29 and Mon 30 Nov below are the tests the owner has not done (they are not blockers unless one fails).

### Sun 29 Nov and Mon 30 Nov: pending manual tests (owner)

Run on the phone that has the debug build `cde8c1b`. Write each result in `docs/validation/final-device-round.md` with the date and OK, FAIL or doubt, without copying the text of your Intentions. Instructions: "Instrucciones para el propietario" in that file and `docs/validation/rato-r3-device.md`.

- [ ] NFC flow with the tag: arrival card with "Start a stay" and "Just log the arrival", ending with the same tag, debounce under 5 s (owner; `final-device-round.md` blocks 5, 8, 9; `rato-r3-device.md` R-2 to R-7).
- [ ] TalkBack through Home with and without a stay, the active-stay route and the History (owner; block 4, R-16, R-17).
- [ ] Invitations suspended during a stay, with the neutral `:demo-feed` and Demo mode (owner; block 12, R-13). Turn Demo off afterwards.
- [ ] "Later" and "Not now" on a real Invitation, including the pause (owner; block 16).
- [ ] Visual and motion judgment: Bosque and Mar, light and dark, 200 % font, animation scale 0, action hierarchy N8, criteria F2 to F11 (owner; blocks 1 to 3, 14, 17; R-18 to R-21).
- [ ] Automatic close at 12 h (owner, optional: leave a stay active over 12 h; covered by JVM tests; block 13, R-14).
- [ ] Anything that fails: tell the agent. A failure means a limit line in `docs/delivery-state.md` or a fix before the freeze (agent, with the owner's approval).

### Tue 1 Dec: freeze, keystore, signed APK, cleanup

- [ ] Request Kiro credits before **12:00 PM PT** if still wanted (owner; bonus table below).
- [ ] Decide what the failed or doubtful tests mean and approve the freeze (owner).
- [ ] Freeze the code: no more feature changes; only documents after this point (agent proposes the commit, owner approves). Run `:domain:test`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleRelease`, `check-privacy.ps1` on the final commit (agent; `docs/build-environment.md`).
- [ ] Create the keystore outside the repository and make two backups (owner; `docs/release-signing.md`, "Create the key").
- [ ] Build the signed APK, verify the signature, confirm it is not debuggable, confirm no INTERNET, compute the SHA-256 (agent prepares the commands, owner types the passwords; `docs/release-signing.md`, "Build signed" and "Check the APK"). Name it `fuga-1.0.0.apk`.
- [ ] Prepare the second APK: build `:demo-feed:assembleRelease` (unsigned, `com.fuga.demofeed` 0.1.0, no permissions), sign it with the same key using `apksigner`, verify it, compute its SHA-256 and name it `fuga-demo-feed-0.1.0.apk` (agent prepares the commands, owner types the passwords; `docs/release-signing.md`, "Demo feed APK").
- [ ] Decide whether the demo feed APK is attached to the Release (owner; recommendation: yes; `docs/release-devpost-checklist.md`, section 2).
- [ ] Back up the phone data read-only, then clean the demo data or do a clean install of the signed APK (owner approves each step; `docs/demo-data-cleanup.md`). Installing the release over the debug build needs an uninstall: ALL data is lost.
- [ ] Walk the signed release once on the phone: first launch, Intention, detection, Demo mode (owner).

### Wed 2 Dec: video, Release, repository, Devpost

- [ ] Record the video with the signed build, under 3:00, with the shot list of `docs/demo-video-script.md`; upload as Public on YouTube and watch it logged out (owner).
- [ ] Make the repository public; open the URL logged out; confirm GitHub shows "Apache-2.0" in About (owner; items 1 and 2 above).
- [ ] Create the GitHub Release `v1.0.0` with `fuga-1.0.0.apk`, `fuga-demo-feed-0.1.0.apk` (if approved) and both SHA-256 values (owner; steps in `docs/release-devpost-checklist.md`; agent writes the notes).
- [ ] README: add the Release and video links, and replace the "not published yet" line in "Install the APK" (agent, after the owner gives the links).
- [ ] Fill the Devpost form from `docs/release-devpost-checklist.md` and `docs/delivery-state.md` (limitations); keep the draft saved (owner; agent writes the text).
- [ ] Optional bonuses: blog post and `#KiroweenHackathon26` post (owner; bonus table above).

### Thu 3 Dec: submit with margin

- [ ] Final check of both public links logged out: repository, Release APK download, video (owner).
- [ ] Submit the Devpost form and keep the confirmation (owner).
- [ ] Do not change code or the Release after submitting (owner and agent).

### Fri 4 Dec: only if something broke

- [ ] Emergency fixes only, before 2:00 PM PT. Convert the deadline to your local time first (owner).

Related documents: `docs/delivery-runbook.md`, `docs/delivery-state.md` (verified and pending, limitations for Devpost), `docs/release-signing.md`, `docs/demo-data-cleanup.md`, `docs/demo-video-script.md`, `docs/release-devpost-checklist.md`, `docs/verified-rules.md`, `.kiro/steering/submission.md`.
