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
| 7 | Working app, installable | Release APK attached to a GitHub Release | owner | Needs a non-debuggable, signed release build (task 15.5, 18.1), a clean install on the Motorola, and the upload. No keystore or password goes in the repository. Build type prepared on 28 Nov (docs/release-signing.md); the owner still creates the keystore. |
| 8 | Testing instructions in the form | Install and test steps (task 16.2) | pending | The base is in the README. Add how to use Demo mode and how to test without a tag before filling the form. |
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
