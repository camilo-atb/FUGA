# Implementation Plan: FUGA MVP

## Overview

This document plans the work only. It contains no application code. Sources: `requirements.md` (R1 to R17), `design.md` (Properties 1 to 28, "Repository, hooks and build checks"), `decisions.md`, `poc-plan.md`, `product-brief.md`, `docs/verified-rules.md`, the steering files in `.kiro/steering/` and the hooks in `.kiro/hooks/`. Date of this plan: 7 November 2026 (Saturday). Updated 8 November 2026: PoC-4 and PoC-7 executed (provisional), `:domain` implemented (commit d1c26e3), tasks derived from PoC-4 and PoC-7 added, and the "Visible increments" section added.

**Deadline:** 4 December 2026, 2:00 PM PT (PST, UTC-8, equal to 22:00 UTC). **Internal target:** submit on 3 December. The Submission Period started on 30 October 2026, 9:00 AM PT. Eligibility and prior work are verified facts (`docs/verified-rules.md`), not open items.

**Calendar (estimate, not verified):**

| Phase | Dates | Tasks |
|---|---|---|
| Local repository files, first commit, private GitHub repository, remote and push | 7 November (done; the first commit has the real date of 7 November) | 0.4 to 0.8, 0.10 to 0.12 |
| Repository checks | 7 to 8 November (pending) | 0.9 (optional), 0.13 to 0.15, 0.19 |
| Critical PoCs (and `:demo-feed`) | Done 7 November: 1.1 (commit 3504158), 1.2 and 1.3 (results provisional, D2 open). Done 8 November: 1.4 (PoC-4, commit dc5bdfa) and 1.5 (PoC-7, commit 5fc7a78), executed on the reference device with provisional results (D10, D12, D17 open). 1.6 (PoC-8) done 14 November 2026 with the disposable probe (provisional) | 1.1 to 1.6 |
| Decision gate | 11 November | 1.7, 1.8 |
| Domain (`:domain`) | 8 November (done, commit d1c26e3) | most of 4 |
| Visible increments A to H (execution order F, detection chain, integration, end-to-end validation, then G and H, then visual work; see "Visible increments") | A to E done by 15 November; then in the owner order; each one stops for review | subsets of 2, 3, 5, 6, 7, 8, 9, 10, 11, 12 |
| Implementation | 12 to 26 November | 2 to 12, 14 (STRETCH, only after the go/no-go in 11.7) |
| Feature freeze | 26 November | end of task 14 |
| Polish and device tests | 27 to 29 November | 13, 15 |
| Documentation and video | 29 November to 1 December | 16, 17 |
| Submission buffer | 2 and 3 December | 18, 0.17, 0.18 |
| Hard deadline | 4 December, 2:00 PM PT | none |

Fifteen days (12 to 26 November) for increments 2 to 12 is tight for one person. The Cut plan below exists for that reason.

**Reading rules**
- Every task carries a scope label: **MVP**, **STRETCH**, **FUTURE** or **Demo infrastructure**. FUTURE items are never tasks; they appear only in "Not to build". Demo infrastructure (the `:demo-feed` app) is not a product feature and not STRETCH.
- A top-level task is an increment that runs on the Motorola Edge 60 Fusion with Android 16 (D8) unless it is repository, documentation or submission work.
- "Blocked by PoC-n" is used only for the critical PoCs: PoC-1 (SessionTracker and usage source), PoC-2 (polling interval and latency), PoC-4 (service type), PoC-7 (notification channel and expiry), PoC-8 (closed-app NFC). Every other dependency says "Verify in task X" and gives a fallback.
- Decision gates still open (D2 validation, D10, D12, D17 final, D7 physical validation on API 36 only, the reconfirmation of DD1 to DD7, and D20 only if built) are listed in the Gates table. D9, the approved palette variants, the default theme, the limit ranges, the DD3 link window, D18, D23, D24 and A6 are closed and are implemented as decided. The D2 values are initial targets until PoC-1 and PoC-2 validate them. This plan closes no open decision and invents no PoC result. PoC-1, PoC-2, PoC-4 and PoC-7 are executed with provisional results (D2, D10, D12 and D17 stay open; D2 also depends on PoC-3); PoC-6 was executed in part on 9 November 2026 (real app, no service, provisional); PoC-8 was executed on 14 November 2026 with the disposable probe (provisional, single device, phone case on), and PoC-3 and PoC-5 are not executed.
- Values marked `[PENDING: ID]` in `requirements.md` are injected parameters and are never hard-coded in domain code.
- Tasks marked "HOLD" (7.10 to 7.12, 8.12 to 8.16) come from the provisional PoC-4 and PoC-7 results. They are planned, and the ones the detection chain needs are scheduled right after Increment F (section "Visible increments", owner priority order of 15 Nov 2026).
- Tasks marked `*` are optional. Properties 1 to 10, 14, 25, 26, 27 and 28 and the domain unit tests are required.
- Already done (`[x]`): only what exists on disk on 7 November 2026 (0.1 to 0.7), plus 0.8 (first commit, made on 7 November 2026 with the real date), 0.10 (private GitHub repository created by the owner), and 0.11 and 0.12 (remote connected and commit pushed, done 7 November 2026, verified with `git ls-remote`), plus 1.1 (PoC base project and `:demo-feed`, commit 3504158), 1.2 (PoC-1) and 1.3 (PoC-2), all done 7 November 2026 (1.2 and 1.3 executed on the reference device with provisional results; D2 stays open), plus 1.4 (PoC-4, commit dc5bdfa) and 1.5 (PoC-7, commit 5fc7a78), done 8 November 2026 (executed on the reference device; results provisional; D10, D12 and D17 stay open), plus the `:domain` tasks 4.1 to 4.29, 4.32, 4.33 and 4.34, done 8 November 2026 in commit d1c26e3 (88 JVM tests green, including Properties 1 to 14, 26 and 27; Property 25 and the bonus Properties 16 and 19 are also covered; see `docs/domain-api.md`). Nothing else is marked done as of 7 November: 4.31 (Property 21, only its zone part exists) stays pending, and `:app` items are marked as the visible increments deliver them. 4.30 (Property 20) was done on 9 November 2026 in Increment D (see "Visible increments"). 1.6 (PoC-8) was done on 14 November 2026 (executed with the disposable probe, provisional). Tasks 0.13 to 0.15 remain pending. GitHub CLI (`gh`) is not installed and is optional (0.9).
- Each task carries `_Requirements: X.Y_` or an explicit justification (hackathon compliance, repository, documentation, video).

## Gates

| Gate | What is approved or decided | When | Task |
|---|---|---|---|
| D2 validation | Initial targets (Session = continuous use of the same Observed_App; default Threshold 15 minutes; range 5 to 120 minutes; tolerance 30 seconds; screen off ends the Session; Demo_Mode Threshold 15 seconds). PoC-1 and PoC-2 were executed with provisional evidence (7 Nov 2026). D2 also depends on PoC-3 and on PoC-4 conditions not covered (unplugged device). Stays OPEN | 11 November | 1.7 |
| D10 | `specialUse` stays provisional. PoC-4 was executed on 8 Nov 2026 with provisional evidence (`decisions.md` 4.4), always with the USB cable connected. Stays OPEN: still needs PoC-3 (unplugged), PoC-5 (reboot) and the owner's approval. No promise of automatic survival; "Detection stopped" is the fallback | 11 November | 1.7 |
| D12 | Battery exemption is voluntary and explained before it is requested. PoC-4 was executed on 8 Nov 2026 with provisional evidence (`decisions.md` 4.4). Stays OPEN: still needs PoC-3 and the `isBackgroundRestricted()` check on the device (PoC-6 verified in 5.1, check in 7.11) | 11 November | 1.7, 5.1, 7.11 |
| D17 final | Notification channel value (initial hypothesis: default importance, no sound, no vibration, no reliance on heads-up). PoC-7 was executed on 8 Nov 2026 with provisional evidence (`decisions.md` 4.5). Stays OPEN: still needs the lock-screen and manual tap checks and the owner's approval | 11 November, before 8.2 | 1.7, 8.1 |
| D7 physical validation | minSdk 29 stays the target; physically validated only on API 36 (Motorola Edge 60 Fusion). Raise to API 33 only on real incompatibilities; full API 29 compatibility is never claimed without a specific test | 11 November | 1.7 |
| Reconfirm DD1 to DD7 | Pure JVM `:domain`, one evaluation per Session, independent `Arrival` (link window of 60 minutes is closed), manual injection with plain controllers (DD4), at-most-once publication, adaptive polling (conditioned on PoC-2 and PoC-3), Kotest. Provisionally approved; reconfirmed after the critical PoCs. DD4 was approved in its amended form by the owner on 9 Nov 2026 (no `ViewModel` per screen required) and needs no further reconfirmation | Before task 2 | 1.8 |
| D20 | 7-day view approval (needed only if built; STRETCH) | Before 14.3 | 14.3 |
| STRETCH go/no-go | Core chain stable (tests green, demo chain works) | About 24 November | 11.7 |
| Feature freeze | No new features | 26 November | end of task 14 |

Closed and not gates: D9 (English main, Español second, "Use system language" default, no conditions), the Bosque palette and Landscapes (D26 to D28, which supersede the D25 palette and its derived variants; the WCAG `ContrastTest` is the final authority), the default theme "System", the limit ranges (daily cap 1 to 6, default 3; quiet hours duration 1 to 12 hours, default 22:00 to 08:00; Person-chosen Pause 15 to 240 minutes plus "until the end of the day"; "Later" fixed at 60 minutes), the DD3 link window (60 minutes from the acceptance response), D18 (values injected as parameters within documented ranges; limits cannot be turned off), D23 (Apache-2.0), D24 (`:demo-feed`, Demo infrastructure), A6 (Arrivals of a deleted Space are kept with their time and the label "Space removed").

## Submission and bonus opportunities

Source: `docs/verified-rules.md` and `.kiro/steering/submission.md`. Re-read the official rules (https://kiroween.devpost.com/rules) before submitting; the original text prevails.

**Mandatory**
- Functional app (installs and runs as shown in the video). Task 13, 15.
- Demo video under 3 minutes, public on YouTube, on the device. Task 17.
- Public GitHub repository (created private on 7 November, task 0.10 done; made public before delivery). Tasks 0.12, 0.17, 0.19.
- OSI license (Apache-2.0, D23 closed), unmodified in `LICENSE`, detectable in the repository About section. Tasks 0.6 (done), 0.13, 0.17. The license is also documented in the README (0.7 done, 16.1) and in the Release notes (0.18).
- README. Tasks 0.7 (done), 16.1.
- Install and test instructions. Task 16.2.
- Accessible APK (GitHub Release, free and unrestricted until judging ends). Tasks 18.1, 0.18.
- Explanation of how Kiro was used (`docs/kiro-usage.md`). Task 16.8.
- Visible `/.kiro` at the repository root, not in `.gitignore`. Tasks 0.5 (done), 0.14.
- All materials in English or with an English translation. Tasks 16.7, 16.8.
- Category: Frankenstein (D5).

**Optional, recommended**
- Bonus Blog: public post published during the Submission Period that mentions Kiroween 2026; URL goes in the form. Task 18.2.
- Social Blitz: post that starts with `#KiroweenHackathon26`; link goes in the form. Task 18.3.
- Best Demo: strongest Presentation. Tasks 17.1 to 17.5.

**Out (not pursued):** Student Project, Startup Project, Ghost of Kiroween Past, Best Kiro Crew App.

## Tasks

- [ ] 0. Repository, Kiro setup and compliance (MVP)
  - Increment: a private GitHub repository (https://github.com/camilo-atb/FUGA.git, created by the owner) holding the first commit of 7 November 2026, `/.kiro` tracked, steering and hooks working, made public before delivery. No credentials are stored in the repository.
  - [x] 0.1 Official rules read and verified (MVP, done)
    - `docs/verified-rules.md` exists (summary of https://kiroween.devpost.com/rules read on 7 November 2026).
    - _Requirements: hackathon compliance (Introduction, Hackathon constraints)_
  - [x] 0.2 Steering files (MVP, done)
    - `.kiro/steering/product.md`, `.kiro/steering/technical-conventions.md` and `.kiro/steering/submission.md` exist.
    - _Requirements: hackathon compliance (Kiro usage evidence); product rules 6.10, 6.11, 12.2_
  - [x] 0.3 Kiro hooks and scripts (MVP, done)
    - `.kiro/hooks/domain-tests.json`, `.kiro/hooks/privacy-check.json`, `.kiro/hooks/scripts/run-domain-tests.ps1` and `.kiro/hooks/scripts/check-privacy.ps1` exist. The scripts are no-ops until a Gradle project exists and were tested against a temporary project.
    - _Requirements: 6.9, 12.2, 13.3 (enforced by the hooks); hackathon compliance (Kiro usage evidence)_
  - [x] 0.4 Initialize the local git repository (MVP, done 7 Nov 2026)
    - Local repository on branch `main`. Git `user.name` and `user.email` are already configured globally and must not be changed. Nothing is back-dated.
    - _Requirements: repository compliance (public repository, Hackathon constraints)_
  - [x] 0.5 Create `.gitignore` (MVP, done 7 Nov 2026)
    - Ignores build outputs, `.gradle/`, `local.properties`, keystores, IDE files, APK/AAB outputs and PoC recordings. It does not ignore `/.kiro` (`git check-ignore -v .kiro` prints nothing).
    - _Requirements: repository compliance (`/.kiro` tracked); 13.2_
  - [x] 0.6 Create `LICENSE` (MVP, done 7 Nov 2026; D23 closed)
    - Apache-2.0, unmodified standard text, so the license is detectable in the repository About section.
    - _Requirements: repository compliance (OSI license)_
  - [x] 0.7 Create the initial `README.md` (MVP, done 7 Nov 2026)
    - English; definition, central chain, honest status (specification phase, no code), scope labels, link to `.kiro/specs/fuga-mvp/`, license section. Install steps come in 16.1 and 16.2.
    - _Requirements: documentation compliance (README)_
  - [x] 0.8 First commit (MVP, done 7 Nov 2026, real date, never altered)
    - Made on 7 November 2026 with the real date of the day. Dates are never altered or back-dated; `git log` shows the real date. The commit contains `.kiro`, `docs`, `README.md`, `LICENSE` and `.gitignore`, named explicitly.
    - Commit early and often afterwards; commit history is evidence of Kiro-assisted work. The commit was later pushed (0.12) without being altered.
    - _Requirements: repository compliance (work after the Submission Period start)_
  - [ ] 0.9 GitHub CLI (`gh`), optional (MVP)
    - The remote already exists (0.10), so `gh` is not needed for the repository itself. It is optional and useful for the Release (0.18) and the visibility change (0.17); the GitHub web UI covers both. If installed (https://cli.github.com): `gh auth login`, with credentials kept in the CLI's own store, never in the repository. Record whether the CLI or the web UI was used.
    - _Requirements: repository compliance_
  - [x] 0.10 Private GitHub repository created by the owner (MVP, done)
    - Created by the owner at https://github.com/camilo-atb/FUGA.git. The repository name is FUGA and the display name is FUGA. It stays PRIVATE during development so the work is not copied; the owner makes it public before delivery (0.17). Renaming to `fuga-android` is optional: GitHub Settings > rename, then `git remote set-url origin <new-url>`.
    - _Requirements: repository compliance_
  - [x] 0.11 Connect the remote (MVP, done 7 Nov 2026)
    - `git remote add origin https://github.com/camilo-atb/FUGA.git`; check with `git remote -v`. Done on 7 November 2026 and verified with `git ls-remote`. The repository is named FUGA and stays private until delivery.
    - _Requirements: repository compliance_
  - [x] 0.12 Push (MVP, done 7 Nov 2026)
    - `git push -u origin main`. Done on 7 November 2026 (commit a9bcdab pushed), verified with `git ls-remote`. Push at least at the end of each increment.
    - _Requirements: repository compliance_
  - [ ] 0.13 Verify GitHub detects the Apache-2.0 license (MVP)
    - After the first push, open the repository page (signed in as the owner while it is private) and confirm the About section shows Apache License 2.0. If it does not, check that `LICENSE` is unmodified at the repository root.
    - _Requirements: repository compliance (OSI license detectable in About)_
  - [ ] 0.14 Verify `/.kiro` is tracked and not ignored (MVP)
    - `git check-ignore -v .kiro` prints nothing; `git ls-files .kiro` lists the specs, steering and hooks. Repeat after any `.gitignore` change and before 0.17.
    - _Requirements: repository compliance (`/.kiro` visible, not in `.gitignore`)_
  - [ ] 0.15 Verify no secrets are committed (MVP)
    - The push in 0.12 is already done, so scan the tracked tree and the pushed history now. If a secret is found, treat it as exposed (rotate it) and ask the owner before any history rewrite. Run `.kiro/hooks/scripts/check-privacy.ps1` and a secret scan of the tree and history (for example `git grep -nIE "(api[_-]?key|secret|token|password)"` plus any scanner already installed; add none to the project). Review matches by hand.
    - Known history exposure: the reference device serial number appeared in early commits (`docs/build-environment.md` and `tasks.md`, pushed in commits up to 3504158). It was removed from the working tree in commit 498b96a but remains in history. Include it in the history scan and record the finding. Do not print the serial number in any document, log or report; refer to it as "the reference device serial number". Nothing in history is rewritten without the owner's explicit approval (see 0.17).
    - _Requirements: 13.2; repository compliance (no secrets)_
  - [ ] 0.16 Verify the hooks on the first real project files (MVP)
    - Execute after 2.1 and 2.5. Save a Kotlin file under `domain/src` and confirm `domain-tests` runs `:domain:test` through the Gradle wrapper. Save the manifest, a Gradle file and a main source file and confirm `privacy-check` passes. Add a temporary `INTERNET` permission to a scratch manifest copy and confirm it fails with file and line only, then remove it.
    - Check the known limits: the `domain-tests` matcher expects a top-level `domain/` directory (if DD1 is rejected the hook skips silently); `privacy-check` scans every `src/main` including `:demo-feed`, which must stay free of `INTERNET`, URLs and secret patterns; key-like names in `NfcTokenCodec` may need a code change, not an allowlist entry.
    - _Requirements: 6.9, 12.2, 13.3_
  - [ ] 0.17 Make the repository public before submission (MVP)
    - The owner keeps the repository private until delivery to avoid copying. Execute in the 2 to 3 December window, after 18.1. First review for third-party branding, PoC footage and personal data. Steps: `gh repo edit --visibility public --accept-visibility-change-consequences` (if `gh` is installed, 0.9), or Settings > General > Danger Zone > Change visibility in the web UI. Then open the repository in a private browser window and confirm the license shows in About, the description and tagline from 0.19 show, and `/.kiro` is visible.
    - Decision gate before making the repository public: the reference device serial number is in the history of `docs/build-environment.md` and `tasks.md` (commits up to 3504158; removed from the working tree in commit 498b96a). BEFORE changing visibility, the owner decides with explicit approval between (a) rewriting history to remove it (for example `git filter-repo` on those paths, then force-push; destructive, requires a backup branch first and the owner's approval) or (b) accepting the low-risk exposure. Nothing is rewritten and no force-push is made without that approval. Record the decision in `decisions.md`. Do not print the serial number anywhere; refer to it as "the reference device serial number".
    - _Requirements: repository compliance (public repository, visible `.kiro`)_
  - [ ] 0.18 Create a GitHub Release with the demo APK (MVP)
    - Execute after 0.17. Steps: `gh release create <tag> <path-to-apk> --title "<title>" --notes "<notes>"` (optional CLI, 0.9), or Releases > Draft a new release in the web UI. The Release notes state the license (Apache-2.0). Download the asset from a logged-out browser and install it on the Motorola. The APK is the non-debuggable `release` build from 18.1 (D6).
    - _Requirements: 15.1; D6; hackathon compliance (downloadable APK, license documented)_
  - [ ] 0.19 Set the GitHub About description and tagline; check the README tagline (MVP)
    - Execute after 0.12. In the repository About field set the description: "FUGA is a privacy-first Android app that detects prolonged use of selected apps and offers a voluntary transition back to a personal intention—entirely on-device, with optional NFC spaces and no backend." Set the tagline "Return to what matters." in the About field or as a topic. Check that the tagline is at the top of `README.md` (below the title); if it is missing, add it and commit. Re-check after 0.17 in a logged-out browser.
    - _Requirements: documentation compliance (README, repository description)_
- [ ] 1. Critical PoCs and decision gates (MVP)
  - Increment: evidence on the Motorola Edge 60 Fusion for the five critical PoCs. PoC code is disposable and lives in a separate project or an unmerged branch. No package names or Intention text in logcat. Record every run with the template in `poc-plan.md` section 1; write "not measured" for anything not measured. PoC footage is not demo material (`poc-plan.md` section 5).
  - Not covered here: PoC-3, PoC-5, PoC-6, PoC-9, PoC-10 (verified in tasks 5, 6, 7) and PoC-11 (optional research, not scheduled).
  - [x] 1.1 PoC base project, building `:demo-feed` first (MVP; `:demo-feed` is Demo infrastructure; done 7 Nov 2026, commit 3504158)
    - Observed environment (7 November 2026; observed, not guaranteed; record it in `poc-plan.md` as "PoC environment"): Android Studio AI-261.23567.138.2611.15646644 at `C:\Program Files\Android\Android Studio` with the bundled JBR OpenJDK 21.0.10; Android SDK at `%LOCALAPPDATA%\Android\Sdk` with platforms 34, 35, 36 and 36.1, build-tools up to 37.0.0 (35.0.0, 36.0.0, 36.1.0, 37.0.0), cmdline-tools, emulator, ndk, cmake and platform-tools (adb 37.0.0, at the SDK `platform-tools` directory). The reference device (Android 16, API 36) is connected and authorized in adb (7 November 2026). `java` and `adb` are not on PATH; `JAVA_HOME` and `ANDROID_HOME` are not set. The `run-domain-tests.ps1` hook script falls back to Android Studio's JBR when `JAVA_HOME` is unset. The Gradle project (AGP 9.1.1, Gradle 9.3.1, see `docs/build-environment.md`) was created by this task.
    - Owner actions: (a) enable USB debugging and authorize this computer: done (7 November 2026); (b) inventory the NFC tags in hand, recording type and capacity (needed by 1.6; done: inventory 12 Nov 2026, phone-reported values 14 Nov 2026); (c) Gradle JDK: the bundled Java 21 JBR is used only if the chosen AGP officially supports it (AGP 9.x requires JDK 17 minimum). Set `JAVA_HOME` (for example to the JBR path) or run Gradle from Android Studio, and document the AGP, Gradle and JDK combination in `docs/build-environment.md`, created by this task.
    - minSdk 29 is configured, but only API 36 is physically validated. Never claim API 29 compatibility without testing on an API 29 emulator or device.
    - Schedule: 8 November, before PoC-1 and PoC-2.
    - Steps: (1) create the Gradle project with its wrapper, the main module and the permanent `:demo-feed` app module (D24), plus the disposable PoC modules; (2) build `:demo-feed` and install it on the Motorola; (3) re-verify the device with `adb devices`, calling `adb` by its full path under the SDK `platform-tools` directory; it must appear as authorized before 1.2 to 1.6 start; (4) write `docs/build-environment.md`.
    - Explicit constraints: minimal Gradle project; Gradle Wrapper committed; minimal manifest for the main module; the main module declares no `INTERNET`; no network dependencies in any module; the `:demo-feed` manifest is its own and is never mixed into the main manifest.
    - `:demo-feed` (D24, approved as minimal demo infrastructure): a separate app module with its own manifest and its own scrollable screen, neutral text, no third-party marks or names, no product logic, its own `applicationId`, a separate APK, never a dependency of `:app` and never declared in the main manifest. It declares no permission (so no `INTERNET`). The PoCs and the video use this same observed app. It stays in the repository (it is not disposable); 2.1 adds `:domain` and `:app` to the same build.
    - The disposable PoC code: one module per PoC so manifests are not shared, observing `:demo-feed`. Note any manufacturer settings that change behavior as they appear; they feed PoC-10 in 7.7.
    - _Requirements: PoC section of `requirements.md` (enables 4.2, 4.9, 7.2, 9.13); video compliance (no third-party trademarks, D24)_
  - [x] 1.2 PoC-1: `UsageEvents` and Session reconstruction (MVP; done 7 Nov 2026)
    - Status: executed on the reference device; results provisional (poc/results/poc-1-usage-events.md, poc-2-latency.md); D2 stays open; limitations recorded.
    - Schedule: 8 November (with PoC-2, 1.3).
    - Scenarios from `poc-plan.md` (app switch, screen off, call, reader restart) and retention depth (H11). Validates the D2 initial targets: Session as continuous use of the same Observed_App, tolerance of 30 seconds for leaving and returning, and screen off ending the Session. These are targets, not measured facts.
    - Fallback if it fails: blocking product risk; coarse detection by accumulated foreground time per window and a reframed demo. Only `SessionTracker` (4.3) changes.
    - _Requirements: 4.2, 4.3, 4.10, 4.13, 4.14, 4.15, 13.6_
  - [x] 1.3 PoC-2: detection latency (MVP; done 7 Nov 2026)
    - Status: executed on the reference device; results provisional (poc/results/poc-1-usage-events.md, poc-2-latency.md); D2 stays open; limitations recorded.
    - Schedule: 8 November, after PoC-1.
    - Runs after PoC-1. Candidate polling intervals with repeated measurements; also time of the History write (10.1) and the provider call (16.6). Checks the risk of the D2 initial target of a 15-second Demo_Mode Threshold: the polling interval must be well below 15 seconds.
    - Fallback: raise the Demo_Mode Threshold (and, if needed, the default Threshold) and explain latency in the demo.
    - _Requirements: 4.3, 4.9, 4.16, 10.1, 11.1, 16.6_
  - [x] 1.4 PoC-4: `specialUse` foreground service (MVP; done 8 Nov 2026, commit dc5bdfa)
    - Status: executed on the reference device; results provisional (poc/results/poc-4-service-survival.md); D10 and D12 stay open; limitations recorded: every run had the USB cable connected (real unplugged consumption and multi-hour Doze not measured, PoC-3 pending), PoC-5 (reboot) not executed, force-stop never recovered automatically, the "Restricted" background setting stopped the service and refused restarts (silent `startForeground()` failure).
    - Schedule (original): 9 and 10 November (the survival observations need time with the screen off).
    - Survival with screen off, Doze, swipe from recents, with and without the Battery_Exemption. Feeds D10 and D12.
    - Fallback: no promise of continuous detection; "detection stopped" state; demo with exemption and a charged device.
    - _Requirements: 4.1, 4.12, 15.3_
  - [x] 1.5 PoC-7: notifications (MVP; done 8 Nov 2026, commit 5fc7a78)
    - Status: executed on the reference device; results provisional (poc/results/poc-7-notifications.md); D17 stays open; limitations recorded: lock screen, audible check, shade under Do Not Disturb, cold start and reboot not measured; real finger taps on the actions still need a manual check; choosing "Default" in the system channel settings re-enables the default sound.
    - Schedule (original): 9 November.
    - Importance levels, heads-up, Do Not Disturb, notifications turned off, expiry time, 160-character truncation, 2 s publication and 2 s options-screen targets. Feeds D17.
    - Fallback: the Invitation lives in the shade; the demo does not depend on heads-up.
    - _Requirements: 4.1, 7.1, 7.2, 7.3, 7.5, 7.11, 7.13_
  - [x] 1.6 PoC-8: NFC/NDEF (MVP; done 14 Nov 2026, provisional)
    - Status: DONE 14 Nov 2026, **provisional**: executed by the owner with the disposable probe `poc/nfc-probe` (not FUGA), on the reference device, single device, one tag model, phone case on. FUGA's own NFC flow is still to be built in Increment F (task 9). Result sheet: `poc/results/poc-8-nfc.md`. Proposed verdict (to be approved by the owner): success criterion met. No decision is closed.
    - Summary: the 45-byte message fits the 492 bytes reported; write median 134 ms, read median 26 ms; 2 of 10 coins refuse writes; clone accepted (CL5); closed and background reads work through the manifest `NDEF_DISCOVERED` filter with no chooser once a stale foreground-dispatch override was cleared (NFC off/on); Arrival message median 75 ms (max 1 101) in the probe. Not measured: lock screen, FUGA's NFC-off message, tap-to-intent, the phone without the case, registration wait time (stays `[PROVISIONAL: owner 14 Nov 2026]`) and maximum Spaces (closed by the owner on 15 Nov 2026: 5, D15-N2; the probe tested 4 and no limit).
    - Findings carried to task 9 (sub-items 9.1 to 9.3, 9.6): reader mode only while visible, no foreground-dispatch override (D15-N1, APPROVED by the owner on 14 Nov 2026; no further NFC PoC is planned now); weak-read message; registration waiting state with cancel and timeout; verify-after-write in the same connection with a raw fallback; "try another tag".
    - History: prepared 9 Nov 2026; probe built and installed 12 Nov 2026; the owner stopped before round 1 on 12 Nov (no marker to number the tags); executed 14 Nov 2026.
    - Schedule: executed 14 November 2026.
    - Needs NFC tags in hand (the owner inventories type and capacity in the 1.1 owner actions first). Write, read, read with FUGA closed, several tags, wait times, maximum number of Spaces.
    - Fallback (kept as documented fallback): Arrival only with FUGA open (reader mode while visible) and an adapted demo.
    - _Requirements: 9.1, 9.7, 9.10, 9.13, 9.16_
  - [ ] 1.7 Decision gate, 11 November: D2, D10, D12, D17 and D7 (MVP)
    - Runs on 11 November. PoC-1 and PoC-2 were executed on 7 November, and PoC-4 and PoC-7 on 8 November (all provisional). PoC-8 was executed on 14 November 2026 (provisional, probe).
    - Consolidate the results log in `poc-plan.md` section 4 (including the closed-app NFC result of PoC-8, recorded as evidence for 9.3). With the owner's explicit approval: validate the D2 initial targets (default Threshold 15 minutes, range 5 to 120 minutes, tolerance 30 seconds, screen off ends the Session, Demo_Mode Threshold 15 seconds) or adjust them to the PoC-1 and PoC-2 evidence; close D10 only after PoC-4 (no promise of automatic survival); confirm D12 with the PoC-4 data (the exemption is voluntary and explained first); set the final D17 value from PoC-7 (initial hypothesis: default importance, no sound, no vibration, no reliance on heads-up). D7: record that minSdk 29 is physically validated only on API 36 (Motorola Edge 60 Fusion); evaluate raising minSdk to 33 only if real incompatibilities appear; never claim full API 29 compatibility without a specific test. If a critical PoC failed, apply its fallback and review scope before task 2.
    - D2 evidence still depends on PoC-3 and PoC-4: the PoC-1 and PoC-2 results are provisional, so D2 is not closed at this gate unless those PoCs also support it.
    - Values stay initial targets or `[PENDING]` when evidence is missing; nothing is invented.
    - _Requirements: 1.6, 4.1, 4.3, 4.9, 4.13, 4.14, 7.2, 9.13, 11.1, 15.1_
  - [ ] 1.8 Reconfirm DD1 to DD7 after the critical PoCs (MVP)
    - DD1 to DD7 are provisionally approved as recommended, except DD4, which the owner approved in its amended form on 9 Nov 2026 (manual injection; plain controllers from `AppContainer`; a `ViewModel` per screen is not mandatory) and which is not reopened here. The DD3 link window (60 minutes) is closed and is not reopened here. Reconfirm each against the PoC evidence (DD5 and DD6 depend on PoC-2 and PoC-3 and the device). If DD1 is rejected: one module plus an architecture test against `android.*` and `androidx.*` imports in the domain package (and fix the `domain-tests` hook matcher). If DD7 is rejected: choose another property library.
    - _Requirements: 6.9, 10.16 (DD3); design decisions DD1 to DD7_

- [ ] 2. Skeleton (MVP)
  - Increment: a debug APK that opens an empty home screen in light and dark themes on the Motorola, with a Gradle wrapper so the hooks can run.
  - Not to build: Hilt (DD4), network libraries, analytics, WorkManager, SQLCipher.
  - [ ] 2.1 Gradle project with `:domain` and `:app`, and the wrapper (MVP)
    - Status (8 Nov 2026): the `:domain` module exists (commit d1c26e3). Increment B added `implementation(project(":domain"))` to `:app`. This task stays pending until the `domain-tests` hook run on the wrapper is checked and the remaining criteria below are in place.
    - Add `:domain` and `:app` to the root Gradle build and wrapper created in 1.1 (`gradlew.bat`, so `domain-tests` can run). `:domain` is Kotlin/JVM without `android.*` or `androidx.*` (DD1). minSdk 29 (D7 target; physically validated only on API 36 through the Motorola Edge 60 Fusion, as recorded in 1.7; if real incompatibilities appear, evaluate raising it to API 33; full API 29 compatibility is never claimed without a specific test).
    - _Requirements: 6.9, 15.1, 15.2_
  - [x] 2.2 `AppContainer`, `Application` and the `Clock` interface (MVP)
    - Manual dependency injection (DD4). Domain code gets time only through `Clock`.
    - _Requirements: 6.9, 8.12_
  - [x] 2.3 Theme, navigation and `AppScaffold` with externalized strings (MVP)
    - Material 3 light and dark, route skeleton. English default string resources from the first screen; no user-visible literal in code. Final palette and settings come in task 12.
    - _Requirements: 14.3, 14.4, 17.1, 17.2_
  - [x] 2.4 Room and DataStore base (MVP) (done 9 Nov 2026, Increment D)
    - Empty database version 1 with exported schema and no destructive migration.
    - Status (9 Nov 2026): DataStore exists since Increment C. Room `FugaDatabase` version 1 exists since Increment D, with its schema exported to `app/schemas` (committed) and no destructive fallback. Version 1 is not empty: it holds the Intention table (3.2). Verified by compilation and Robolectric JVM tests; not yet run on the device.
    - _Requirements: 13.1, 13.8_
  - [ ] 2.5 Manifest with the closed permission list (MVP)
    - Only `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `NFC`, `RECEIVE_BOOT_COMPLETED`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`; `<queries>` (D11); `allowBackup` off and extraction rules that exclude backup and device transfer. Service type per D10 as closed in 1.7 (fallback: the type PoC-4 supports). `QUERY_ALL_PACKAGES` only if 6.1 escalates D11.
    - _Requirements: 1.1, 13.3, 13.4, 15.3_
  - [ ] 2.6 Merged-manifest build check (MVP)
    - A `checkMergedManifest` task on the `release` manifest merge that fails on `INTERNET`, `ACTIVITY_RECOGNITION`, `CAMERA`, `SYSTEM_ALERT_WINDOW`, any permission outside the list, active backup, missing extraction rules or unexpected exported components. Wired into `check`. The hook is the fast warning; this task is authoritative.
    - _Requirements: 12.2, 13.3, 13.4, 16.3, 16.5_
  - [ ] 2.7 Logging policy and `release` configuration (MVP)
    - A log wrapper that refuses package names, Intention text and Space names; non-debuggable `release`; signing config reads a local keystore that is never committed.
    - _Requirements: 13.7, 15.1_

- [ ] 3. Persistence (MVP)
  - Increment: data that survives a restart, verified with Room tests.
  - Not to build: raw usage event tables, backup, export.
  - [ ] 3.1 Schema check: DD3, DD5 and A6 (MVP)
    - Apply Arrival as its own entity (DD3), the Invitation-Arrival link rule (closed: an Arrival within 60 minutes after the acceptance response is linked to the most recent accepted Invitation; a later Arrival stays independent), the pending row for at-most-once publication (DD5, both reconfirmed in 1.8) and A6 (closed): when a Space is deleted, previous Arrivals are kept with their time and shown as "Space removed", and the rest of the History is not modified retroactively.
    - _Requirements: 9.8, 10.1, 10.16_
  - [ ] 3.2 Minimal domain models, entities and DAOs (MVP)
    - Entities `ObservedApp`, `Intention`, `Space`, `InvitationRecord`, `Arrival`, `LimitState`, `SessionState`, `MonitorCheckpoint`; ids never reused; unique indexes; foreign keys `SET NULL` where the design says so (including the Space reference of an `Arrival`, so deleting a Space keeps the Arrival and its time). Models in `:domain` that repositories need are created here and completed in 4.2.
    - Status (9 Nov 2026): partial. Done in Increment D: `IntentionEntity` (`id` AUTOINCREMENT, so ids are never reused, plus `text` and `is_active`), `IntentionDao`, and the `:domain` model `Intention` (`app.fuga.domain.intentions`). The other seven entities are not started.
    - _Requirements: 9.3, 10.1, 10.14, 10.16, 13.6_
  - [ ] 3.3 Migrations and exported schemas (MVP)
    - One `Migration` per version, JSON schemas committed.
    - Status (9 Nov 2026): partial. The version 1 schema is exported to `app/schemas/com.fuga.app.data.db.FugaDatabase/1.json` through the Room Gradle plugin, and it is committed. No Migration existed because there was only one version.
    - Status (14 Nov 2026, Increment E): the first `Migration(1, 2)` exists (`FugaDatabase.MIGRATION_1_2`, adds `observed_app` and its index), `FugaDatabase.build` registers `ALL_MIGRATIONS` and has no destructive fallback, and `app/schemas/com.fuga.app.data.db.FugaDatabase/2.json` is exported and committed (commit 91776bd). `MigrationTest` (3 tests on Robolectric) builds a version 1 database from `1.json` with Intentions, opens the real Room database with the migration (Room validates the result against the version 2 schema) and checks that the Intentions survive. `MigrationTestHelper` (`room-testing`) was tried and dropped: on Robolectric the unit-test source set cannot see the schema JSON as assets, and putting them in the main assets would ship them in the APK. Verified on the real device on 14 Nov 2026: the upgrade with `adb install -r` kept the existing Intention (`docs/validation/increment-e-device.md`). Still open: the Space migration (F).
    - _Requirements: 13.8_
  - [ ] 3.4 Configuration repositories (MVP)
    - `ObservedAppRepository`, `IntentionRepository` (active maximum enforced inside the transaction) and `SpaceRepository`. A failed write keeps the previous state.
    - Status (9 Nov 2026): partial.
      - Done in Increment D: `IntentionRepository` / `RoomIntentionRepository`. It applies the domain `IntentionRules` (the `IntentionValidator` as is) inside one `withTransaction`, which also enforces the active maximum. A refused or failed write keeps the previous state. Archive and delete call `IntentionAssociationCleaner`s inside the same transaction; the list is empty until E and F add tables that reference an Intention. Reactivation restores nothing.
      - Done in Increment E (14 Nov 2026): `ObservedAppRepository` / `RoomObservedAppRepository` (select, deselect, Threshold with validation, preferred Intention that must be active, `count`), every write in one `withTransaction`; a refused or failed write keeps the state. The Observed_App `IntentionAssociationCleaner` (`observedAppAssociationCleaner`) is registered in `AppContainer`; the foreign key is also `ON DELETE SET NULL`.
      - Not started: `SpaceRepository` (F).
    - _Requirements: 1.2, 1.3, 1.4, 5.1, 5.8, 5.9, 9.14, 13.1_
  - [ ] 3.5 Invitation, Arrival, limit and settings repositories (MVP)
    - `InvitationRepository`, `ArrivalRepository`, `LimitStateRepository`, `SettingsRepository` (DataStore, including language and theme keys).
    - _Requirements: 8.10, 10.1, 10.16, 13.6, 17.4_
  - [ ] 3.6 `RetentionJob` (MVP)
    - Delete records older than 90 days; failure keeps data and retries at the next check.
    - _Requirements: 10.8, 10.10_
  - [ ] 3.7 Room tests (MVP)
    - In-memory database plus `MigrationTestHelper`: foreign keys, unique indexes, id reuse, failure keeps state, no destructive migration, deleting a Space keeps its Arrivals with their time (A6).
    - Status (9 Nov 2026): partial, Intention part only. `RoomIntentionRepositoryTest` has 12 tests. They run on Robolectric (JVM, no device) with an in-memory database and cover:
      - id reuse;
      - failure keeps state, including the rollback when an association cleaner fails;
      - the active maximum under 10 concurrent creations;
      - persistence after closing and reopening a file database;
      - Property 20 against the pure model.
      Not covered yet: `MigrationTestHelper` (only one version exists), foreign keys and unique indexes (no table has them yet), and A6. A run on the device is pending.
    - _Requirements: 1.10, 5.7, 10.14, 13.8_
  - [ ]* 3.8 Write property test for 90-day retention
    - **Property 17: 90-day retention**
    - **Validates: Requirements 10.8**
  - [ ]* 3.9 Write property test for the History record fields
    - **Property 18: The History record has exactly the specified fields**
    - **Validates: Requirements 10.1, 10.2, 10.14**

- [ ] 4. Domain and local InsightEngine (MVP)
  - Increment: the decision engine runs on the JVM with no device and no network. Required: Properties 1 to 10, 14, 25, 26, 27 and 28 and the unit tests (Property 28 is implemented in 7.10). Optional (`*`): Properties 11, 12, 13, 16, 19, 20, 21.
  - Status (8 Nov 2026): the `:domain` module was implemented in commit d1c26e3: SessionTracker, boundary deduplication, cursor, TickScheduler, LimitsPolicy, InsightEngine, RuleBasedInsightProvider, Templates EN/ES, validators, NfcTokenCodec and ArrivalLinker; 88 JVM tests green, including Properties 1 to 14, 26 and 27 (plus 25, and the bonus 16 and 19). Source of truth for what exists: `docs/domain-api.md`. Not covered and still pending: Properties 15, 17, 18, 20, 21 (zone part only), 22, 23, 24 and every `:app` adapter (`CursorStore`, `Clock`, `UsageEventsSource`, repositories, `HomeStateReducer`, retention). `:app` does not depend on `:domain` yet (see 2.1).
  - Not to build: AI, `android.*`, `Random`, default `Locale` or direct clock access inside the domain.
  - [x] 4.1 Parameters: D16, D18 and D19 (MVP) (done 8 Nov 2026, d1c26e3)
    - D16 (no Intention, no Invitation), D18 (3 Invitations per day, quiet hours 22:00 to 08:00, 60-minute "Later", three consecutive Rejections, "Not delivered" is not a Rejection) and D19 (80 characters, 5 active, 3 options) are closed. Their values still enter as injected `LimitsSettings` and `LimitRanges` (configurable only within the confirmed ranges: daily cap 1 to 6, default 3; quiet hours duration 1 to 12 hours, default 22:00 to 08:00; Person-chosen Pause 15 to 240 minutes plus "until the end of the day"; "Later" fixed at 60 minutes and not configurable; limits never turned off), never as constants in domain code. D2 values are injected too, as initial targets (default Threshold 15 minutes, range 5 to 120 minutes, tolerance 30 seconds, Demo_Mode Threshold 15 seconds) until 1.7 validates them.
    - _Requirements: 5.1, 5.4, 6.7, 8.3, 8.10_
  - [x] 4.2 Domain models (MVP) (done 8 Nov 2026, d1c26e3)
    - `SessionFacts`, `IntentionRef`, `LimitsState`, `LimitsSettings`, `LimitRanges`, `DecisionInput`, `Decision`, `VerifiableFacts`, `SkipReason` (including `NO_ACTIVE_INTENTION`), `InvitationContent`.
    - _Requirements: 6.2, 6.7, 6.12_
  - [x] 4.3 `SessionTracker` and `SessionPolicy` (MVP) (done 8 Nov 2026, d1c26e3)
    - Blocked by PoC-1 (event list and ambiguity cases) and D2 (initial targets). The tolerance (30 seconds) is an injected parameter; a screen-off event ends the Session with no tolerance applied; switching between Observed_Apps gives each its own Session with its own tolerance. Fallback if PoC-1 fails: coarse tracker by accumulated foreground time per window.
    - Provisional parameters and rules (`[PROVISIONAL: PoC-1/PoC-2]`, D2 open; values injected, not hard-coded):
      - Edge rule: Leave_Gap <= 30 000 ms continues the Session (exactly 30 000 ms continues); a longer gap ends it at the leave timestamp (4.13). Exactly 30 000 ms is not measured on the device; JVM unit tests with injected timestamps verify it.
      - Leave events: `ACTIVITY_PAUSED`, `ACTIVITY_STOPPED` of the Observed_App, or `ACTIVITY_RESUMED` of another package, even without a prior `ACTIVITY_PAUSED` (4.19). The Observed_App is decided only from the package named in the event (4.21). The notification shade and quick settings change nothing (4.20).
      - Screen: `SCREEN_NON_INTERACTIVE` ends the Session at its timestamp; `SCREEN_INTERACTIVE` opens nothing, the next `ACTIVITY_RESUMED` of an Observed_App does (4.14). Ignored events: `STANDBY_BUCKET_CHANGED`, `NOTIFICATION_*`, `FOREGROUND_SERVICE_*`, `USER_INTERACTION`, `KEYGUARD_*` (4.18).
      - Duration from event timestamps only, never from the poll instant (4.17).
      - Deduplication at the cursor boundary only: key (timestamp, type, package, class), kept only for events at the Event_Cursor timestamp and cleared when the cursor advances; events that differ in any key field are kept (4.23).
      - The Event_Cursor is persisted on every tick (4.22) through the `MonitorCheckpoint` repository.
      - The whole batch is processed before the Threshold check of the same tick (4.24).
      - Ticks are scheduled with the monotonic clock (`SystemClock.elapsedRealtime`), never the wall clock (4.25); this part lives in the `:app` adapter, not in `:domain`.
      - Demo_Mode pair (15 s Threshold, 1 s polling) is provisional (4.16).
      - Scope of the 8 Nov 2026 completion: `SessionTracker`, `SessionPolicy`, `Cursor` (with the `CursorStore` interface) and `TickScheduler` in `:domain`. The `CursorStore` implementation over `MonitorCheckpoint` and the monotonic tick loop remain `:app` work in 3.2, 3.5 and 7.3.
    - _Requirements: 4.4, 4.5, 4.7, 4.13, 4.14, 4.15, 4.16, 4.17, 4.18, 4.19, 4.20, 4.21, 4.22, 4.23, 4.24, 4.25, 13.6_
  - [x] 4.4 `LimitsPolicy` and settings validation (MVP) (done 8 Nov 2026, d1c26e3)
    - Order: pause, quiet hours, daily cap, Rejection spacing, one per Session. Limits can never be turned off. Ranges injected as confirmed in 4.1: daily cap 1 to 6 (default 3), quiet hours duration 1 to 12 hours (default 22:00 to 08:00), Person-chosen Pause 15 to 240 minutes or until the end of the day, "Later" fixed at 60 minutes. Three consecutive Rejections block until the next local day.
    - _Requirements: 8.1, 8.2, 8.3, 8.4, 8.5, 8.6, 8.7, 8.8, 8.10, 8.11, 8.12_
  - [x] 4.5 `TemplateSource`, `TemplateRenderer`, catalog and `ForbiddenTerms` (MVP) (done 8 Nov 2026, d1c26e3)
    - Templates are per-language text resource files (`templates_en`, `templates_es`) in `:domain`, loaded from the module classpath through a `TemplateSource` interface of the domain (explicit UTF-8, no default charset, no Android API); the catalog depends only on that interface, so tests can supply a fake source. Truncation to 160 code points, forbidden-term sets for both languages. Template files count as Text_Resources for the 17.1, 17.5 and 17.6 checks. `:domain` stays pure JVM.
    - _Requirements: 6.6, 6.10, 7.3, 7.4, 10.5, 17.1, 17.5, 17.6_
  - [x] 4.6 `InsightProvider` and `RuleBasedInsightProvider` (MVP) (done 8 Nov 2026, d1c26e3)
    - Composes text only; it does not decide. It is the only provider (AI providers are FUTURE).
    - _Requirements: 16.1, 16.2, 16.4, 16.6_
  - [x] 4.7 `InsightEngine.decide` (MVP) (done 8 Nov 2026, d1c26e3)
    - Classification, limits first, then selection (preferred Intention per D22, rotation, no consecutive repeat), `Skip` with facts, `NO_ACTIVE_INTENTION` evaluated after the limits.
    - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.5, 6.7, 6.8, 6.9, 6.11, 6.12, 8.9_
  - [x] 4.8 Validators (MVP) (done 8 Nov 2026, d1c26e3)
    - `IntentionValidator` (1 to 80 characters after trimming), `SpaceNameValidator` (1 to 50 visible characters, graphemes, D19-N2), `ThresholdValidator` (range injected from D2: initial target 5 to 120 minutes; the 15-second Demo_Mode value is outside that range on purpose and is accepted only in Demo_Mode, 11.9).
    - _Requirements: 1.7, 5.1, 5.2, 5.3, 5.4, 9.15_
  - [x] 4.9 `NfcTokenCodec` (MVP) (done 8 Nov 2026, d1c26e3)
    - 16-byte random token, NDEF payload build and parse, SHA-256. Name fields so the privacy hook does not flag them.
    - _Requirements: 9.1, 9.2, 9.4, 9.5_
  - [x] 4.10 Unit tests: engine, limits, templates (MVP) (done 8 Nov 2026, d1c26e3)
    - Literal Template examples, one test per `SkipReason`, a provider spy that is not called when a limit blocks.
    - _Requirements: 6.3, 6.6, 6.7, 7.3, 8.1_
  - [x] 4.11 Unit tests: tracker, validators, codec (MVP) (done 8 Nov 2026, d1c26e3)
    - _Requirements: 4.4, 5.1, 9.2, 9.15_
  - [x] 4.12 Kotest generators and configuration (MVP) (done 8 Nov 2026, d1c26e3)
    - Generators with edge cases: duration equal to the Threshold, quiet hours across midnight, zone changes, surrogate pairs. At least 100 iterations per property (DD7).
    - _Requirements: 6.8, 10.12_
  - [x] 4.13 Write property test for determinism (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 1: Engine determinism**
    - **Validates: Requirements 6.8, 6.9**
  - [x] 4.14 Write property test for classification (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 2: Prolonged if and only if duration >= Threshold**
    - **Validates: Requirements 6.1**
  - [x] 4.15 Write property test for verifiable facts (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 3: Verifiable facts are complete and coherent**
    - **Validates: Requirements 6.2, 6.12**
  - [x] 4.16 Write property test for limit order (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 4: Limit order and precedence**
    - **Validates: Requirements 8.1, 6.3, 6.12**
  - [x] 4.17 Write property test for one Invitation per Session (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 5: At most one Invitation per Session**
    - **Validates: Requirements 4.5, 8.2, 10.12**
  - [x] 4.18 Write property test for the daily cap (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 6: Daily cap**
    - **Validates: Requirements 8.3, 10.12**
  - [x] 4.19 Write property test for quiet hours (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 7: Quiet hours, including midnight crossing**
    - **Validates: Requirements 8.4, 10.12**
  - [x] 4.20 Write property test for Pause (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 8: Pause**
    - **Validates: Requirements 8.5, 8.6, 7.9, 10.12**
  - [x] 4.21 Write property test for Rejection spacing (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 9: Rejection spacing**
    - **Validates: Requirements 8.7, 8.8, 7.9, 7.10, 7.11, 7.12, 7.15**
  - [x] 4.22 Write property test for no consecutive repeat (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 10: The same Intention is not repeated consecutively**
    - **Validates: Requirements 8.9, 6.5, 10.12**
  - [x] 4.23 Write property test for Session reconstruction (MVP, required) (done 8 Nov 2026, d1c26e3)
    - Blocked by PoC-1 through 4.3.
    - **Property 14: Session reconstruction does not depend on batch slicing**
    - Property 14 also covers: the exact 30 000 ms edge (a gap of exactly 30 000 ms continues the Session), a forced close without `ACTIVITY_PAUSED` (`ACTIVITY_STOPPED` or another package's `ACTIVITY_RESUMED` marks the leave), `SCREEN_INTERACTIVE` opening no Session, and duration computed from event timestamps only.
    - **Validates: Requirements 4.4, 4.7, 4.13, 4.14, 4.17, 4.19**
  - [x] 4.24 Write property test for no Invitation without an Intention (MVP, required) (done 8 Nov 2026, d1c26e3)
    - **Property 25: No Invitation without an active Intention**
    - **Validates: Requirements 6.7, 10.12**
  - [x]* 4.25 Write property test for selection and preferred Intention (done 8 Nov 2026, d1c26e3)
    - **Property 11: Selection offers only active Intentions and honors the preferred one**
    - **Validates: Requirements 6.4, 6.5, 5.6**
  - [x]* 4.26 Write property test for non-disableable limits (done 8 Nov 2026, d1c26e3)
    - **Property 12: Limits cannot be disabled through settings**
    - **Validates: Requirements 8.10, 8.11, 11.7**
  - [x]* 4.27 Write property test for Templates in every language (done 8 Nov 2026, d1c26e3)
    - **Property 13: Templates respect length and forbidden terms in every language**
    - **Validates: Requirements 7.3, 7.4, 6.6, 6.10, 10.5, 17.5, 17.6**
  - [x]* 4.28 Write property test for the NFC token (done 8 Nov 2026, d1c26e3)
    - **Property 16: NFC token: hash round trip and uniqueness**
    - **Validates: Requirements 9.1, 9.2, 9.4**
  - [x]* 4.29 Write property test for Intention text validation (done 8 Nov 2026, d1c26e3)
    - **Property 19: Intention text validation**
    - **Validates: Requirements 5.1, 5.2, 5.3, 5.5, 9.15**
  - [x]* 4.30 Write property test for the active Intention maximum (done 9 Nov 2026, Increment D)
    - `IntentionsTest.property20_...` in `:domain` runs random sequences of operations over the pure `IntentionBook`, 200 iterations. `RoomIntentionRepositoryTest.property20_roomStoreMatchesThePureModel` in `:app` (Robolectric) checks that the Room store matches the pure model, 100 iterations.
    - **Property 20: Maximum of active Intentions**
    - **Validates: Requirements 5.4, 5.12, 5.13**
  - [ ]* 4.31 Write property test for Local_Day and zone changes
    - **Property 21: Local_Day and time-zone change**
    - **Validates: Requirements 8.12, 8.3, 8.7**
  - [x] 4.32 Write property test for the cursor-boundary deduplication (MVP, required) (done 8 Nov 2026, d1c26e3)
    - Blocked by PoC-1 through 4.3.
    - **Property 26: Deduplication keeps legitimate same-timestamp events**
    - **Validates: Requirements 4.23, 4.22**
  - [x] 4.33 Write property test for batch-before-Threshold processing (MVP, required) (done 8 Nov 2026, d1c26e3)
    - Blocked by PoC-1 through 4.3.
    - **Property 27: The whole batch is applied before the Threshold check**
    - **Validates: Requirements 4.24, 4.14, 4.17**
  - [x] 4.34 Checkpoint: ensure all tests pass, ask the user if questions arise (done 8 Nov 2026, d1c26e3)
    - Run `:domain:test`; confirm `:domain` has no `android.*` or `androidx.*` import.

- [ ] 5. Onboarding and permissions (MVP)
  - Increment: guided first launch and a home screen that states each missing permission.
  - Not to build: requesting a permission before its explanation screen; blocking the app when a permission is missing.
  - [ ] 5.1 `PermissionChecker` (MVP) (partial 8 Nov 2026: implemented and device-checked; PoC-6 executed in part on 9 Nov 2026, provisional)
    - Status (9 Nov 2026): PoC-6 was executed in part with the real FUGA app (no Monitor_Service), provisional, single device (sheet: `poc/results/poc-6-permissions.md`). Measured: grant and revoke of usage access and notifications, battery exemption state, dialog behavior; timings are upper bounds of about 2.3 s (about 3.2 s with a cold start). Revoking POST_NOTIFICATIONS terminated the process; revoking usage access did not. No periodic refresh in the foreground (state is read on resume). The notification dialog was not shown after the second denial. Not measured: revocation with the service active, the 60 s and 5 s targets for the service case, unplugged device, Doze, swiped task, direct battery exemption dialog in FUGA (D12). Still needed once the Monitor_Service exists: see "Needed once the Monitor_Service exists" in the sheet. D12 stays open. This task stays partial.
    - Usage access (`AppOpsManager`), notifications and battery exemption as `StateFlow`, refreshed on `ON_RESUME`. Verify in this task PoC-6: grant, revoke with the service active, 60 s and 5 s targets, direct exemption dialog versus list (D12). Record the result in the PoC-6 results log. Fallback: detect the state when the app opens.
    - _Requirements: 2.3, 2.10, 3.4, 3.5, 15.4_
  - [x] 5.2 Onboarding state machine (MVP) (done 8 Nov 2026, without the Apps step)
    - Progress in DataStore, skippable steps, resume from the first unresolved step.
    - _Requirements: 2.1, 2.2, 2.5, 2.6, 2.8_
  - [ ] 5.3 Onboarding screens (MVP)
    - Purpose, one screen per permission, "What would you like to get back?" step. Battery exemption flow follows D12 as verified in 5.1: explained on screen before it is requested, presented as voluntary, and FUGA keeps working with detection active if the Person declines.
    - _Requirements: 2.1, 2.4, 2.9, 2.10, 2.11, 3.3, 15.5_
  - [ ] 5.4 `HomeStateReducer` and home screen (MVP)
    - Notices for each missing permission with an action, the no-Intention text with a create action (D16), detection state. The detection state is one of "Active", "Detection stopped", "Restricted" or "Permission missing" (one at a time, R4.35), fed by `DetectionStatus` (7.10) and the Restricted check (7.11). Until those exist the reducer receives the state from a fake source that only ever yields "Detection stopped" or "Permission missing" (never "Active"); it never pretends the service runs.
    - _Requirements: 3.1, 3.2, 3.3, 3.5, 3.7, 3.8, 4.35_
  - [ ] 5.5 Permission and privacy settings (MVP)
    - State and unlimited retry; data-loss-on-uninstall text; statement that Intentions are sensitive; protection text per D13 (Room does not encrypt by itself).
    - _Requirements: 2.4, 13.9, 13.11, 13.12_
  - [x] 5.6 Unit tests: `HomeStateReducer` and onboarding (MVP) (done 8 Nov 2026)
    - Permission truth table and resume.
    - _Requirements: 2.7, 2.8, 3.1, 3.2, 3.3_
  - [ ]* 5.7 Compose tests for onboarding
    - _Requirements: 2.1, 2.6, 14.1_

- [ ] 6. Observed apps and Intentions (MVP)
  - Increment: choose apps with a Threshold and create Intentions, persisted across restarts.
  - Not to build: tasks, dates, subtasks, checkboxes or reminders on Intentions.
  - [ ] 6.1 `AppCatalog` with `<queries>` (MVP)
    - Status (14 Nov 2026, Increment E): partial. Done: `AppCatalog` interface, `FakeAppCatalog` (tests only, labelled "Simulated list" in the UI when used), real `PackageManagerAppCatalog` (MAIN/LAUNCHER query, `<queries>` in the manifest, FUGA excluded, sorted ignoring case, in-memory LRU icons, nothing logged). The APK uses the real catalog. On the device the system query returned 115 launcher packages (114 without FUGA) and the screen listed them. NOT done: the PoC-9 measurements (are all relevant apps there, how fast an uninstall is reflected) and the uninstall reconciliation (1.9, 6.5); D11 stays as <queries> with no evidence yet of missing apps.
    - Verify in this task PoC-9: do the relevant launcher apps appear, and how fast are uninstalls reflected. Fallback: escalate D11 to `QUERY_ALL_PACKAGES` (allowed with APK distribution) and update the manifest and the 2.6 check. In-memory icon cache only.
    - _Requirements: 1.1, 1.9, 1.11, 13.3_
  - [x] 6.2 Observed apps screen with per-app Threshold (MVP) (done 14 Nov 2026; owner TalkBack, 200 % font and rotation checks done 15 Nov 2026 with documented open findings: F-TB-9 medium, F-TB-4, F-TB-6, F-TB-8 low; F-TB-2, 3, 5 fixed in cc099a9 and confirmed by the owner)
    - Done: `observedapps/ObservedAppsScreen` + `ObservedAppsController` (plain controller from `AppContainer`, DD4). List with name, icon, state as text, toggle (1.1, 1.2), failed save keeps the previous state and shows a message (1.3), Threshold text field per selected app with default 15 and range from the injected `ThresholdConfig` (1.6), refusal with the range, previous value kept, message in the field's error semantics and a polite live region (1.7, F-TB-1 pattern), empty-list message (1.11), simulated label if a simulated catalog is used. 4.6 (Threshold read by the Monitor) comes with the main detection chain (step b of the owner priority order of 15 Nov 2026).
    - Status (21 Nov 2026, B2-H2 closed): deselecting an app keeps its Threshold, preferred Intention and name (`observed_app.observed`, Room 5 to 6); selecting it again restores them. JVM tests only, NOT verified on the device; the task stays as it was (done 14 Nov 2026 for the original scope).
    - Selection, default Threshold 15 minutes and range 5 to 120 minutes (D2 initial targets, as validated or adjusted in 1.7), error with state restore.
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.7, 4.6_
  - [x] 6.3 Preferred Intention per app (MVP) (done 14 Nov 2026)
    - Done: radio group per selected app with 'None' and the ACTIVE Intentions only (1.8); the repository refuses an archived or missing Intention (D22); archive or delete of an Intention clears the association and keeps the Threshold in the same transaction (1.10); reactivation restores nothing. The existing 'rotation among active Intentions' is not part of this task.
    - Optional association, removable, never to an archived Intention (D22).
    - _Requirements: 1.8, 1.10_
  - [ ] 6.4 Intentions screen (MVP)
    - Create, edit, archive, reactivate, delete with confirmation, neutral empty state.
    - Accessibility status (15 Nov 2026, owner TalkBack): F-TB-7 fixed in cc099a9 (the counter is its own text node, reachable by swiping, not spoken on each key) and confirmed; "Intención guardada" spoken on a valid save (one earlier single run did not speak it, not reproduced). Open: F-TB-9 (medium, an Intention over 80 characters did not speak its error by itself on 15 Nov; the same cc79831 build did on 14 Nov; cause not identified; re-test on another day), F-TB-4 and F-TB-6 (low), note 5.5 (long text in landscape with the keyboard puts the counter out of view; the owner does not consider it a problem). This task stays unticked (Intention edit, 5.5, is pending).
    - Status (9 Nov 2026): partial.
      - Done in Increment D (`intentions/IntentionsScreen.kt`, `IntentionsController.kt`):
        - create, archive, reactivate, and delete with a confirmation dialog;
        - a counter of trimmed characters;
        - the messages for 5.2, 5.3, 5.4, 5.9 and 5.13;
        - loading, error-with-retry and neutral empty states;
        - EN/ES strings;
        - actions named for screen readers, 48 dp targets, and a polite live region for results.
        Creating an Intention resolves the onboarding Intention step.
      - Pending: Intention edit (5.5). It is NOT part of the completed Increment D and stays a pending sub-item of this task until it is built and tested (validation, trimmed counter and active maximum rules reused from create).
      - Device: the 200 % list and the device run were checked on 9 Nov 2026. On 12 Nov 2026 the owner reviewed Intentions manually, including the delete dialog at 200 %, and reported all legible. Not checked: TalkBack spoken output (owner, not reviewed on 12 Nov).
      - DONE: **Define and test Intention length semantics (D19-N1)** (done 12 Nov 2026 on the JVM; checked on the device by the owner on 12 Nov 2026). The owner CLOSED D19-N1 on 10 Nov 2026: "An Intention can have at most 80 visible characters, defined as Unicode extended grapheme clusters." Implemented: `app.fuga.domain.text.Graphemes` (`count`, `boundaries`, `take`, `java.text.BreakIterator` with `Locale.ROOT`); `IntentionValidator` counts graphemes (`TextRules.intentionMaxGraphemes` = 80) and exposes `visibleLength` for the counter; `TextValidator` takes an explicit `LengthUnit` (Space names use the same unit since D19-N2, 14 Nov 2026); `TemplateRenderer` cuts the Intention text only on grapheme boundaries (body limit stays 160 code points); the `IntentionsScreen` counter calls the domain function. Tests (`ValidatorsTest`): `d19n1_79LettersPlusThumbsUpIs80Accepted`, `d19n1_80LettersPlusThumbsUpIs81Rejected`, `d19n1_79LettersPlusFlagIs80Accepted`, `d19n1_79LettersPlusFamilyZwjIs80Accepted`, `d19n1_79LettersPlusLetterWithCombiningAccentIs80Accepted`, `d19n1_emptyAndOnlySpacesAreRejectedAsEmpty`, `d19n1_leadingAndTrailingSpacesAreCountedAfterTrim`, `d19n1_exactly80VisibleAccepted_81Rejected`, `property19_validationMatchesGraphemeCountOfTrimmedText`; `GraphemesTest` (4); **D19-N2 (approved by the owner and implemented in `:domain` on 14 Nov 2026; Space name = 50 visible characters, graphemes):** `SpaceNameValidator` uses `LengthUnit.GRAPHEMES` and exposes `visibleLength(raw)` for the future Spaces counter (Increment F); `TextRules.spaceNameMaxCodePoints` renamed `spaceNameMaxGraphemes`. Tests (`ValidatorsTest`): `d19n2_49LettersPlusThumbsUpIs50Accepted`, `d19n2_50LettersPlusThumbsUpIs51Rejected`, `d19n2_49LettersPlusFlagIs50Accepted`, `d19n2_49LettersPlusFamilyZwjIs50Accepted`, `d19n2_49LettersPlusCombiningAccentIs50Accepted`, `d19n2_emptyAndOnlySpacesAreRejectedAsEmpty`, `d19n2_exactly50VisibleAccepted_51Rejected`, `property19_spaceNameValidationMatchesGraphemeCountOfTrimmedText` (replace the two old code-point tests); other tests of this task: `TemplateTest.d19n1_truncationNeverSplitsFlagZwjOrCombiningMark` and Property 13 with grapheme generators; `IntentionsScreenTest.theCounterCountsEmojiFlagFamilyAndCombiningAccentAsOneEach` (Robolectric, JVM BreakIterator). **Device check (12 Nov 2026, owner):** the counter on the phone accepted 79 letters + a thumbs-up, + a flag and + a family ZWJ emoji (80 each) and refused 80 letters + a thumbs-up (81). The combining-accent case was not typed on the device (covered by the JVM tests only). The device ICU may segment very new emoji differently from the JVM (`docs/validation/manual-review-checklist.md` section 9).

        Prepared test cases (maximum 80; counts double-checked; each text = N ASCII letters + the item shown):

        | # | Text | (a) code points | (b) UTF-16 units | (c) graphemes |
        |---|---|---|---|---|
        | 1 | 79 letters + one simple emoji (U+1F44D) | 80, accept | 81, reject | 80, accept |
        | 2 | 80 letters + one simple emoji (U+1F44D) | 81, reject | 82, reject | 81, reject |
        | 3 | 79 letters + ZWJ family emoji (U+1F468 U+200D U+1F469 U+200D U+1F467) | 84, reject | 87, reject | 80, accept |
        | 4 | 79 letters + "e" + U+0301 (combining acute) | 81, reject | 81, reject | 80, accept |
        | 5 | 79 letters + a flag (two regional indicators, e.g. U+1F1EA U+1F1F8) | 81, reject | 83, reject | 80, accept |

        Case 1 and 2 do not discriminate (a) from (c); cases 3 to 5 do. On the device the owner can type 1 to 3 and 5 with the Gboard emoji panel; a combining mark (case 4) is usually not produced by long-pressing a letter, so case 4 may need a JVM or Robolectric test instead. Graphemes depend on the Unicode version of the segmenter, so case 3 and 5 under (c) must be confirmed on both the JVM and the device.
      - TalkBack (owner, 14 Nov 2026, reference device): Archive and Delete buttons are announced with the Intention's name ("Archivar <text>", "Eliminar <text>"): confirmed. Delete dialog by swiping: title, text, "Cancelar, botón", "Eliminar, botón": confirmed. The "Intención guardada." announcement and the counter announcement were not checked.
      - **FIXED in code 14 Nov 2026 (tests: IntentionsScreenTest.emptyTextSetsTheFieldSemanticsErrorToTheRequiredMessage, tooLongTextSetsTheFieldSemanticsErrorToTheTooLongMessage, theCounterIsNotALiveRegionAndTheFieldHasNoErrorWhileTyping); owner TalkBack re-check pending.** (accessibility, severity medium, found 14 Nov 2026): **Announce field error messages to screen readers (Intentions now; Space names in F).** Saving with an empty field or with more than 80 characters makes TalkBack say only "Entrada no válida" (the field's error state); the reason ("text is required" / "An Intention can have up to 80 characters") is not announced automatically, and the owner had to move the focus to hear it. Fix: the message becomes part of the field's error semantics (for example Compose `semantics { error(message) }` plus the supporting text) and the notice is a polite live region. Small change in `IntentionsScreen`; scheduled before Increment E work and before or at its start. The same pattern is mandatory for the Space name field in Increment F (9.15, 9.4 registration UI). Test: a Compose semantics test that the error message is present in the field's semantics for the empty and the too-long cases; then the owner re-checks with TalkBack. The field now sets `semantics { error(message) }` and the error supporting text is a polite live region (only while an error shows; the counter is not).
      - _Requirements for the open item: 5.2, 5.3, 9.15, 14.1, 14.7_
    - _Requirements: 5.1, 5.2, 5.3, 5.4, 5.5, 5.6, 5.7, 5.9, 5.10, 5.11, 5.12, 5.13_
  - [ ] 6.5 Reconcile uninstalled apps (MVP)
    - Runs when the app opens and when the service starts. Timing target from PoC-9 as verified in 6.1.
    - _Requirements: 1.9_
  - [ ] 6.6 Repository and controller tests (MVP)
    - Archive or delete clears app and Space associations; active maximum; a failure keeps state.
    - Status (9 Nov 2026): partial, Intention part only.
      - Repository tests: the active maximum, a failure keeps state, and the cleaner is called on archive and delete but not on reactivate.
      - Increment E (14 Nov 2026), app part done: `RoomObservedAppRepositoryTest` (11 tests: select/deselect, Threshold bounds, preferred must be active, archive and delete clear the association and keep the Threshold, reactivation restores nothing, foreign key SET NULL without the cleaner, a failing cleaner rolls back, storage failure keeps state), `ObservedAppsControllerTest` (9), `MigrationTest` (3). The Space cleaner is still missing (F).
      - State-holder tests: `IntentionsControllerTest` (13 JVM tests). The screen uses a plain controller (state holder) from `AppContainer`, as decided in DD4 (approved by the owner, 9 Nov 2026); a `ViewModel` is not required.
    - Status (21 Nov 2026, B2-H2): repository tests added for deselect keeps the row and settings, reselect restores them, a deselected app is not observed and not counted, and the Room migration 5 to 6 test keeps existing rows as observed. JVM only; NOT verified on the device. Stays unticked.
    - _Requirements: 1.10, 5.4, 5.7, 5.9_
  - [ ]* 6.7 Write property test for associations
    - Status (14 Nov 2026): partial. The Observed_App part of Property 24 is implemented and passing (`ObservedAppsTest.property24AssociationsNeverPointToInactiveIntentions`, 200 iterations, random sequences of Intention and app operations on the pure domain models). The Space part and the 'one Space per Intention' clause (D22) come with Increment F.
    - **Property 24: Associations never point to inactive Intentions**
    - **Validates: Requirements 1.8, 1.10, 5.6, 5.7, 5.12, 9.3**
  - [ ]* 6.8 Compose tests for apps and Intentions
    - Status (9 Nov 2026): partial, Intentions part only. `IntentionsScreenTest` has 11 Compose tests on Robolectric (JVM, test fake behind `IntentionRepository`). They cover:
      - create, archive, reactivate, and delete with confirm and cancel;
      - the messages, the empty and error states, and 48 dp targets;
      - the Spanish texts.
      Increment E (14 Nov 2026): the apps part is done, `ObservedAppsScreenTest` (14 Compose tests on Robolectric: simulated label, real list without it, sorted list with state text, select, 48 dp toggle, failed save, Threshold 4 refused with the field error semantics and a polite live region, 20 accepted, preferred picker with only active Intentions, no active Intention, empty list, catalog error, Spanish).
      Still open: a run of these tests on the device (androidTest).
    - _Requirements: 1.1, 5.10, 14.1_

- [ ] 7. Monitor (MVP)
  - Increment: a foreground service reconstructs Sessions and the home screen shows its state.
  - Not to build: WorkManager, `queryUsageStats` for Sessions in progress, persisted raw events.
  - [x] 7.1 `UsageEventsSource` (MVP) (done 16 Nov 2026, B1)
    - Blocked by PoC-1 for the final event list. Replaces the package of every non-observed app with `null`; emits only the anonymous "another app" signal.
    - _Requirements: 4.2, 4.10, 13.5_
    - Status 16 Nov 2026 (B1, commit 927e6f6): DONE. Real `UsageStatsManager` source; the package of every non-observed app is replaced in memory by the anonymous "another app" signal and never stored. Ticked because every sentence of the task is covered: package replaced with `null`, only the anonymous signal emitted, JVM test `AndroidUsageEventsSourceTest`, and on the reference device (16 Nov, T1 to T4) the observed apps produced Sessions from event timestamps. Event list stays provisional (PoC-1, D2 open).
  - [ ] 7.2 `MonitorService` (MVP)
    - Blocked by PoC-4 for the service type (D10). Notification text and importance per D17 as closed in 1.7. Fallback: do not promise continuous detection; show "detection stopped".
    - PoC-4 (provisional, D10 open): `specialUse`; service notification at minimum importance; defensive `onTimeout` handler (no `specialUse` limit observed in 35 minutes; inferred from documentation); returns `START_STICKY` with no promised recovery time; `onTaskRemoved` only logs state; the service is started only from a visible FUGA screen or a valid FUGA notification action (7.12); a refused start is caught.
    - _Requirements: 4.1, 4.8, 4.11, 4.28, 4.30, 15.3_
    - Status 16 Nov 2026 (B1, commit 927e6f6): PARTIAL, stays unticked. Built: `specialUse` service (not exported, subtype property), `START_STICKY`, heartbeat every tick, self-stop when usage access is removed. Device-verified on 16 Nov: survived removal from Recents (T5), no recovery after force stop (T6), self-stop on missing usage access (T7), stopped by the system about 50 s after the Restricted setting (T8). Pending: the service notification was NOT seen on the device (FUGA notification permission was not granted); its text and importance (D17) are not verified; the defensive `onTimeout` handler and the refused-start path were not exercised in B1 runs. D10 stays OPEN.
  - [ ] 7.3 `MonitorLoop` with adaptive polling (MVP)
    - Blocked by PoC-1 and PoC-2 for interval and latency values (DD6). Verify in this task PoC-3 (battery): short measurement during development. Fallback: fixed longer interval, or polling only with the screen on. Session and checkpoint saved in one transaction.
    - _Requirements: 1.5, 4.3, 4.4, 4.5, 4.7, 4.9_
    - Status 16 Nov 2026 (B1, commit 927e6f6): PARTIAL, stays unticked. Built: loop with a persisted cursor and tracker state saved in one Room transaction (Room 3 to 4, `monitor_checkpoint`), 10 s polling `[PROVISIONAL]`, tolerance 30 s `[PROVISIONAL]`. Device-verified on 16 Nov (T1 to T4): Session start from event timestamps, tolerance freeze, return within tolerance, screen-off close. Pending: adaptive polling and the screen-off polling pause are NOT built (the loop polls every 10 s with the screen off); PoC-3 (battery, unplugged, Doze) NOT measured; latency not measured at 1 s precision (the PC script sampled about every 5 s).
    - Status (21 Nov 2026, B2 decisions): `MonitorLoop` takes `freshStart` (Person start = cursor at now, no old checkpoint; Android restart = resume). The monitor set contains observed apps only (B2-H2). JVM tests; NOT verified on the device. Stays unticked.
  - [ ] 7.4 "Detection stopped" state and restart from the visible app or a notification action (MVP)
    - Consumes `DetectionStatus` (7.10), the Restricted check (7.11) and the exit reason (7.12). Offers restart only from a visible FUGA screen or a valid FUGA notification action. Catches `ForegroundServiceStartNotAllowedException` and any other refusal without closing, keeps "Detection stopped" and keeps the restart offer. After a force-stop nothing is expected to recover; detection resumes only when the Person opens FUGA and restarts it. Never uses the result of `startForeground()` to decide that detection is active.
    - _Requirements: 3.4, 4.12, 4.28, 4.29, 4.31_
    - Status 16 Nov 2026 (B1, commit 927e6f6): PARTIAL, stays unticked. Home shows Active / Stopped (with exit explanation) / Restricted / Permission missing and a start action; device-verified in T1, T6, T7, T8 and T9 (after a reboot Home showed "Detection stopped"). Pending: the refusal paths (`ForegroundServiceStartNotAllowedException` and others) were not exercised on the device in B1; no start from a notification action (no Invitation notification yet, B2).
  - [ ] 7.5 `BootReceiver`, idempotent (MVP; HOLD until the owner reviews the increments)
    - Verify in this task PoC-5 (restart resume; not executed in PoC-4), after 7.2. Fallback: omit the receiver; show "detection stopped" with manual restart (4.12).
    - Idempotent: repeated deliveries create no duplicate service, no duplicate Invitation and no state change beyond one start attempt (BOOT_COMPLETED was delivered once without a reboot after a force-stop on the reference device, cause not verified). Attempts a start only if permissions and an Observed_App selection exist. A refused start is shown as "Detection stopped". Reboot resume is not promised until PoC-5 runs.
    - _Requirements: 4.7, 4.12, 4.29, 4.32_
    - Status 16 Nov 2026 (B1): NOT BUILT. No `BootReceiver` and no `RECEIVE_BOOT_COMPLETED` in B1. T9 (reboot) confirmed that the service does not resume and Home shows "Detection stopped". PoC-5 is not covered for resume. Reboot resume is not promised.
  - [ ] 7.6 Battery measurement with the real monitor (MVP)
    - Verify in this task PoC-3: a 2 to 3 hour baseline against the chosen interval; record results. Fallback: longer interval or screen-on polling. Repeated at the end in 13.8.
    - _Requirements: 4.3_
    - Status 16 Nov 2026: PENDING. No battery measurement with the real monitor was made in B1 (cable connected during the device run). PoC-3 not executed.
  - [ ] 7.7 Motorola manufacturer checklist and demo device guide (MVP)
    - Verify in this task PoC-10 (checklist only): per-app battery optimization, adaptive battery, power saving, and any Moto-specific setting that stops the service or hides notifications. Output: a short device setup guide for the demo and the README. Fallback: document the behavior.
    - _Requirements: 15.6_
    - Status 16 Nov 2026: PENDING. Input for the guide: finding B1-H1 (Home showed "Restricted background setting" while the app battery screen showed "Allow background usage" ON; the system reported backgroundRestricted=true and the app-op RUN_ANY_IN_BACKGROUND read "default"; switching the toggle off and on set the app-op to "allow" and cleared it; cause not known, hypothesis: an inconsistent saved state; a similar unexplained observation was recorded in Increment C). Guide step to add: if FUGA reports Restricted while the toggle looks allowed, switch "Allow background usage" off and on. Evidence: `docs/validation/step-b-detection-device.md`.
  - [ ] 7.8 Unit tests: `MonitorLoop` and event mapping (MVP)
    - Fake `UsageEventsSource` and `Clock`. Also: `DetectionStatus` truth table (fresh heartbeat, stale heartbeat, no service, Restricted, permission missing) with the staleness limit injected, and the idempotent boot handler. Device-only behavior (restart paths, Restricted, exit reasons) is verified manually on the reference device and recorded, never assumed.
    - _Requirements: 4.4, 4.7, 4.10, 4.26, 4.27, 4.32, 4.35_
    - Status 16 Nov 2026 (B1, commit 927e6f6): PARTIAL, stays unticked. Done: `MonitorLoopTest`, checkpoint store tests, `DetectionStatusReaderTest`, `AndroidUsageEventsSourceTest` with fakes; `:domain` 217 and `:app` 329 tests, 0 failures. Pending: the idempotent boot handler test (no `BootReceiver`, 7.5). Device-only behavior was verified manually on 16 Nov and recorded (T1 to T9).
  - [x] 7.10 `HeartbeatStore` and `DetectionStatus` with a staleness parameter (MVP; HOLD until the owner reviews the increments)
    - `HeartbeatStore` in `:app` (DataStore or the `MonitorCheckpoint` row): one timestamp, written by the Monitor_Service at most once per polling tick, no usage data, no package names, no Intention text. `DetectionStatus` is a pure function (JVM-testable) of heartbeat age, foreground-service-running flag, Restricted flag and permission state, with the staleness limit injected as a parameter `[PENDING: implementation]` (provisional proposal: 3 x polling interval, at least 30 s in normal mode). Detection is inactive when the heartbeat is older than the limit or no FUGA foreground service runs; it never depends on the result of `startForeground()`.
    - Source: PoC-4 provisional (D10 open): the heartbeat age is the signal that stayed truthful when the system refused `startForeground()` without an exception.
    - Required property test (Kotest property, at least 100 iterations): **Property 28: detection status derives from heartbeat age and permissions**. **Validates: Requirements 4.26 to 4.35, 3.8**
    - _Requirements: 4.26, 4.27, 4.35, 3.8_
    - Status 16 Nov 2026 (B1, commit 927e6f6): DONE, ticked. Heartbeat kept in the `monitor_checkpoint` row (no usage data, no package names, no Intention text), written every tick; `DetectionStatus` is a pure function in `:domain` with the staleness limit injected (30 s `[PROVISIONAL]`); Property 28 tests in `DetectionStatusTest` (property, boundary and monotonic parts); `DetectionStatusReaderTest` covers the reader. Device: heartbeat age 0 to 9 s while Active (T1), stopped after force stop (T6). Never uses the result of `startForeground()`.
  - [x] 7.11 "Restricted" background setting: detection and explanation (MVP; HOLD until the owner reviews the increments)
    - Detect the explicit "Restricted" setting (`ActivityManager.isBackgroundRestricted()`, API inferred from documentation, not yet tested on the device) behind `PermissionChecker`. Show the state "Restricted" on the home screen with a neutral explanation that the setting stops detection and an action that opens the app settings in Android Settings. Distinguish it from battery optimization (default, compatible with detection in the measured runs, voluntary exemption per D12). Never blocks use.
    - Verify on the reference device before trusting the API result; record it. D12 stays open.
    - _Requirements: 3.8, 4.33, 4.35_
    - Status 16 Nov 2026 (B1, commit 927e6f6): DONE, ticked. `isBackgroundRestricted()` sits behind `PermissionChecker`; Home shows "Restricted background setting" with a neutral explanation and an action that opens the app settings (`HomeContentTest`). Verified on the reference device: T8 (setting applied while Active: Home showed Restricted, the system stopped the service about 50 s later) and B1-H1 (the system reported restricted and FUGA showed it; cleared after the owner toggled the setting). The result matched the system state both times. D12 stays OPEN. Open observation: B1-H1 cause unknown.
  - [x] 7.12 `ApplicationExitInfo` reader (MVP; HOLD until the owner reviews the increments)
    - When the app is opened, read the last process exit reason (`ActivityManager.getHistoricalProcessExitReasons`, inferred API, not yet tested) and use it only to explain in neutral words why detection stopped. Store no package names and no usage data; log nothing sensitive. Where the system provides no reason, show the state without an explanation.
    - _Requirements: 4.34_
    - Status 16 Nov 2026 (B1, commit 927e6f6): DONE, ticked. `ExitExplanation` reads only the reason code and timestamp of the newest entry (no package names, no description); without a reason the state is shown with no explanation. Verified on the device in T6: after a force stop from the system settings Home showed "Detection stopped when FUGA was closed from the settings" (first device verification of the API).
  - [ ]* 7.9 Write property test for non-observed apps
    - **Property 15: No data of non-observed apps reaches the domain**
    - **Validates: Requirements 4.10, 13.5**

- [ ] 8. Invitations (MVP)
  - Increment: prolonged Session, notification and responses on the Motorola.
  - Not to build: `fullScreenIntent`, overlays, forced sound, retries of an Invitation, guilt messages.
  - [ ] 8.1 Parameter gate: D17 final (MVP)
    - Status (16 Nov 2026, B2): partial, NOT VERIFIED on the device. B2 wired the values as injected parameters: expiry 30 min (PROVISIONAL, D18/7.11 gives no default; PoC-7 measured up to 30 min), grace for reconciliation 10 s (PROVISIONAL), polling 1 s in Demo_Mode and 10 s normal (PROVISIONAL, D2 open). D17 is not closed.
    - Status (20 Nov 2026, B2 device check): partial. Demo_Mode polling of 1 s gave publication 351 to 635 ms after the Threshold (two samples). The expiry (30 min) and the grace (10 s) were NOT exercised (P6 to P8 not run); the normal polling of 10 s was not measured in B2. All stay PROVISIONAL; D17 and D2 stay OPEN. Not ticked.
    - D17 final value from PoC-7 (1.7). D18 values (closed) are wired as injected parameters within the documented ranges.
    - _Requirements: 7.2, 8.3, 8.7, 8.10_
  - [ ] 8.2 `NotificationPublisher` (MVP)
    - Status (16 Nov 2026, B2b): built as `AndroidInvitationPublisher`, NOT VERIFIED on the device. Channel `invitations` at IMPORTANCE_DEFAULT, no sound, no vibration; title "An invitation from FUGA"; actions "View options", "Later", "Not now"; auto-cancel; no `fullScreenIntent`. JVM tests pass; nothing was run on the device. Open point for the owner: whether the first action should read "Ahora" (the contract says "View options").
    - Status (20 Nov 2026, B2 device check): partial. Seen on the device (owner's reading): title "An invitation from FUGA", actions "View options", "Later", "Not now" (Spanish "Ver opciones", "Más tarde", "Ahora no"), no sound or vibration reported, auto-removal after a response. NOT verified: lock screen, heads-up (not relied on), Do Not Disturb, deliverability case `not_delivered`, the position of the Intention in the collapsed view. The "Ahora" question stays open for the owner. Not ticked.
    - Status (21 Nov 2026, B2 decisions, item 3 closed): the action stays "View options" / "Ver opciones"; "Ahora" is never an action label (JVM test). Body Template reworded with the Intention first (see 8.16). NOT verified on the device. Not ticked.
    - Blocked by PoC-7 for the channel importance and truncation behavior. Actions "View options", "Later", "Not now"; detect blocked notifications; no forced channel, no retry for heads-up. The PoC-7 derived behavior is split into 8.12 to 8.16 (HOLD): channel, deliverability check, truncation and BigText, expiry, reconciliation.
    - _Requirements: 7.1, 7.2, 7.3, 7.12, 7.13, 7.14_
  - [ ] 8.3 `InvitationCoordinator` (MVP)
    - Status (16 Nov 2026, B2a): built (decide, record in one transaction, then publish; one evaluation per Session through an in-memory set plus the unique `session_key` index), NOT VERIFIED on the device. The pure `InvitationPlanner` is in `:domain`. Room 5 (MIGRATION_4_5) was verified on the device (see `docs/validation/step-b-detection-device.md`); the coordinator itself was not run there. The provider-budget part and `reconcilePending` (8.15) are separate; B2 does not add an InsightEngine provider call.
    - Status (20 Nov 2026, B2 device check): partial. On the device: decide, record, then publish worked for three Invitations (records #1 to #3); one record per Session (unique `session_key`); limits blocked without writing a record (daily cap 3 and Pause). NOT verified: provider budget and provider error (not part of B2), `not_delivered` path, `reconcilePending` (8.15). Not ticked.
    - Decide, then record in a transaction, then publish (DD5). 500 ms provider budget (value from PoC-2 as closed in 1.7); provider error or timeout writes nothing and changes no counter; `reconcilePending` is detailed in 8.15 (HOLD).
    - _Requirements: 4.5, 7.1, 10.1, 16.6_
  - [ ] 8.4 `ActionReceiver` (MVP)
    - Status (16 Nov 2026, B2b): built (`ActionReceiver`, not exported, plus `InvitationResponder`; each response writes the record and the LimitState in one transaction, first response wins; Later = Pause 60 min with no Rejection; Not now and ignored = Rejection), NOT VERIFIED on the device. Finger taps on the actions were not run.
    - Status (20 Nov 2026, B2 device check): mostly verified, NOT ticked. Verified by finger tap on the device: "Not now" on record #1 (notification removed, record `not_now`) and "Later" on record #3 (record `later`, Pause until 22:11:15 = exactly 60 min, consecutive Rejections stayed 0, daily count 3); one tap, no confirmation reported. Not ticked because the Rejection counted by "Not now" was not read on its own: the counter read 0 only after #2 was accepted (accepted resets it), and the counter value right after #1 is not in the evidence. The swipe path (P6) was not run.
    - "Later" (fixed 60-minute Pause, not configurable) and "Not now" (Rejection) with one tap and no confirmation.
    - _Requirements: 7.9, 7.10, 14.6_
  - [ ] 8.5 `OptionsScreen` (MVP)
    - Status (16 Nov 2026, B2b): minimal version built (route `options/{recordId}`, up to 3 Intentions with the offered one first, "Other options", Later, Not now; choosing an Intention records accepted with the chosen id and shows a neutral confirmation; nothing else starts), NOT VERIFIED on the device. The `closed_no_intention` path is handled in the responder without changing a counter. Open-app button not built (STRETCH).
    - Status (20 Nov 2026, B2 device check): partial. Verified on the device with record #2: the screen "Your Invitation" opened at once (owner: "immediately"; the 2 s target is met by observation, not measured), message "Would you like to get back to one of these?", the offered Intention first, "Other options", "Later", "Not now"; choosing the Intention showed "That is your Intention: <Intention>" and Close; Close went to Home; record `accepted` with the chosen id. Not verified: "Other options" with several alternatives (only 1 active Intention exists), `closed_no_intention`, "Later" and "Not now" from this screen. Not ticked.
    - Up to 3 alternatives, "Other options", "Later", "Not now", a neutral message and `closed_no_intention` when no alternative remains. The open-app button is STRETCH (14.4).
    - _Requirements: 7.5, 7.6, 7.7, 7.15, 14.6_
  - [ ] 8.6 Expiry of ignored Invitations (MVP)
    - Status (16 Nov 2026, B2b): partial, NOT VERIFIED on the device. Expiry uses `setTimeoutAfter` 30 min (PROVISIONAL) plus a delete intent, and a reconciliation at service start and on resume closes published records with no response as ignored. No periodic sweep was reported as built.
    - Status (20 Nov 2026, B2 device check): NOT verified. P6 (swipe), P7 (expiry at 30 min) and P8 (force stop and reconcile) were not run. Not ticked.
    - Blocked by PoC-7 for the expiry time (the system mechanism is task 8.14, HOLD). Fallback: a sweep that closes pending Invitations as "ignored" if the system does not deliver the dismissal.
    - _Requirements: 7.11, 8.7_
  - [x] 8.7 Limits and Pause settings (MVP) (done on the PC 28 Nov 2026; device checks pending)
    - Status (16 Nov 2026): not changed by B2. The limits themselves (quiet hours 22:00 to 08:00, daily cap 3, 3 consecutive Rejections, Pause) are applied by the planner with default values and also in Demo_Mode; the settings screen for them is not part of B2.
    - Status (20 Nov 2026, B2 device check): the default limits were observed working on the device (Later = Pause of exactly 60 min; at the daily cap of 3 and while paused, no notification and no record). The settings screen is still not built. Not ticked.
    - Status (28 Nov 2026, scope approved by the owner; documents only, NOT built, not ticked; no D18 value or range changed): "Limits" screen for the NORMAL profile (cap 1 to 6, default 3; quiet start and end, may cross midnight, 1 to 12 hours, start different from end; no silent clamping, refusals explained next to the field, EN/ES); DataStore keys `limits_daily_cap`, `limits_quiet_start_min`, `limits_quiet_end_min` applied by the planner as the normal `LimitsSettings` (Demo profile separate and untouched); "Later" = 60 min and 3 Rejections shown as fixed text; Person-chosen Pause (15 to 240 min or until the end of the day) with cancel and a quiet line on Home, normal `limit_state` only; row "Thresholds per app" to Apps (no global threshold); "Restore defaults" with two-option confirmation that keeps counters, active Pause, Demo and History. Requirements 8.13 to 8.15, design "Limits settings screen (8.7) as designed", decisions 4.6.
    - Status (28 Nov 2026, built and tested on the PC, NOT VERIFIED ON THE DEVICE; ticked because every non-device item is done): Settings "Invitation pace" / "Ritmo de las invitaciones" section for the NORMAL profile: daily cap 1 to 6 (selector offering only those values), quiet hours start and end in a dialog (hour steppers and minutes in steps of 15; midnight crossing; 1 to 12 hours; start different from end), every proposal through `LimitsSettings.validate` (`LimitEdits`), refusal explained next to the field and the previous value kept (also when a write fails). DataStore keys `limits_daily_cap`, `limits_quiet_start_min`, `limits_quiet_end_min`; a missing, wrongly typed or invalid stored set gives the defaults as a whole, never clamped. The planner reads the stored settings through `LimitProfiles` (one snapshot per decision); the Demo profile never reads them. Fixed text for "Later" = 60 minutes and the 3-Rejection spacing; row "Thresholds per app" opens Apps; "Restore defaults" with a Cancel / Restore dialog writes only the three keys. Person-chosen Pause in Settings (15, 30, 60, 120, 240 minutes or until the end of the day; start and cancel) writes `paused_until_ms` of the normal `limit_state` only (later-of rule, `RoomPauseRepository`); Home shows "Invitations paused until HH:mm" or "until tomorrow" with a text cancel action. No Room migration, no new dependency. Commits de4ec2c (domain), 7370c06 (persistence, planner, Pause repository), 3033b54 (UI). Device checks: `docs/validation/p0-visual-device.md`, "Physical checks pending".
    - Planned tests: domain validation including midnight crossing and the 1 h and 12 h bounds (and 59 and 721 minutes refused, start equal to end refused); DataStore persistence round trip, and invalid stored values fall back to defaults; planner uses the stored normal settings and Demo is unaffected (and the reverse); restore defaults keeps counters, Pause, Demo and History; Pause start and cancel (later-of rule, normal state only); UI semantics (48 dp targets, one primary action, field errors), EN and ES, light and dark, 200 % font.
    - Daily cap (1 to 6, default 3), quiet hours duration (1 to 12 hours, default 22:00 to 08:00), Person-chosen Pause (15 to 240 minutes or until the end of the day), cancel Pause, Pause shown on home, spacing text. "Later" stays fixed at 60 minutes and is not a setting. No way to turn limits off.
    - _Requirements: 8.5, 8.6, 8.7, 8.10, 8.11_
  - [x] 8.8 Wire `MonitorLoop` to `InvitationCoordinator` (MVP)
    - Status (16 Nov 2026, B2a): built through `EvaluationSources` and the coordinator (a Session in tolerance is evaluated with its frozen duration only if it reached the Threshold), NOT VERIFIED on the device.
    - Status (20 Nov 2026, B2 device check): DONE, ticked. The task text is the wiring. Observed end to end on the device: real UsageEvents Sessions of an observed app reached the coordinator and produced records #1 to #3 and notifications (publication 351 to 635 ms after the Threshold in Demo_Mode); one record per Session; a Session already long when detection started was evaluated at the first tick (finding B2-H1, product decision open). Not observed: the evaluation of a Session in tolerance with its frozen duration (covered by JVM tests only).
    - Status (21 Nov 2026, B2 decisions, B2-H1 closed): no retroactive Invitations. A start requested by the Person begins at the current time (cursor at `Clock.nowWallMs()`, old checkpoint discarded); Android restarting the service still resumes the checkpoint. JVM tests (`MonitorFreshStartTest`, `DetectionControllerTest`). NOT verified on the device. Task stays ticked for the earlier wiring.
    - _Requirements: 4.4, 7.1_
  - [ ] 8.9 Unit tests: coordinator (MVP)
    - Status (16 Nov 2026, B2): JVM tests exist and pass (`:domain` 234, `:app` 469, 0 failures; `lintDebug` 0 errors; privacy-check OK). Heads-up, lock screen, DND and finger taps remain manual checks and are NOT VERIFIED on the device. Not ticked until the device plan (P1 to P11) is run.
    - Status (20 Nov 2026, B2 device check): the JVM tests are unchanged. The device plan was run in part (P1 to P5 and P8b done, P9 partial, P6, P7, P8, P10, P11 not run). Not ticked.
    - Order decide, record, publish; "not delivered" only when notifications are blocked; provider error leaves no record. Also, with fakes: `isDeliverable` false records "not delivered" without a Rejection and posts nothing; body truncation at 160 characters with the Intention early in the body; a delete intent and a swipe both finalize "ignored"; `reconcilePending` ignores ids FUGA did not post. Heads-up, lock screen, DND and finger taps stay manual checks on the device.
    - _Requirements: 7.3, 7.11, 7.12, 7.17, 7.18, 8.2, 16.6_
  - [ ]* 8.10 UI Automator tests for the notification
    - _Requirements: 7.1, 7.5, 14.5_
  - [ ] 8.12 Invitation channel at DEFAULT importance, silent (MVP; HOLD until the owner reviews the increments)
    - Status (16 Nov 2026, B2b): built in code, NOT VERIFIED on the device. D17 stays open.
    - Status (20 Nov 2026, B2 device check): partial. No sound or vibration was reported by the owner for three Invitations. Heads-up was not relied on and not verified; lock screen and Do Not Disturb not verified. D17 stays OPEN. Not ticked.
    - Create the Invitation channel at `IMPORTANCE_DEFAULT` with `setSound(null)` and `enableVibration(false)`; never rely on heads-up (seen only at HIGH or with user-enabled banners, suppressed by DND and screen off). A channel the Person changed is kept as is; FUGA does not force it back (choosing "Default" in system settings re-enables the default sound, a known platform behavior). The persistent service notification uses a separate minimum-importance channel. D17 stays open.
    - _Requirements: 7.2, 7.13, 7.19_
  - [ ] 8.13 `isDeliverable` check before posting (MVP; HOLD until the owner reviews the increments)
    - Status (16 Nov 2026, B2b): built in code (POST_NOTIFICATIONS on API 33+, `areNotificationsEnabled`, channel not NONE; a non-deliverable Invitation is recorded `not_delivered`, with no Rejection; it still counts toward the daily cap), NOT VERIFIED on the device (plan P9). A runtime "Allow notifications" request on the Home card was added.
    - Status (20 Nov 2026, B2 device check): partial. Verified: after the owner turned notifications off for FUGA in the system settings, Home showed "Notifications are off" with "Allow notifications"; pressing it showed the system permission dialog; granting it set POST_NOTIFICATIONS again. NOT verified: the `not_delivered` record, no Rejection and the daily count advancing (the daily cap and the Pause blocked earlier). Not ticked.
    - Before `notify()`, check `NotificationManagerCompat.areNotificationsEnabled()` and the channel importance (`notify()` is silently dropped otherwise; on API 36 the app toggle also revokes `POST_NOTIFICATIONS`). If not deliverable, record "not delivered" (not a Rejection), post nothing and use no substitute alert.
    - _Requirements: 7.12, 3.2_
  - [ ] 8.14 Expiry with `setTimeoutAfter` and a delete intent (MVP; HOLD until the owner reviews the increments)
    - Status (16 Nov 2026, B2b): built in code (30 min PROVISIONAL, delete intent, notification id = record id mod 10^8 + 1000), NOT VERIFIED on the device (plans P6 and P7). Open check: whether tapping the notification fires the delete intent, since a tap could then lose to "ignored" (PoC-7 saw it only on swipe and expiry).
    - Status (20 Nov 2026, B2 device check): partial. The open check is answered for one tap: tapping (action or body; the owner is not sure which) on record #2 did not finalize it as ignored; it stayed `accepted` and the notification was removed. Not verified: swipe (P6), expiry at 30 min (P7), and a tap on the body alone versus the action alone. Not ticked.
    - Publish each Invitation with `setTimeoutAfter(expiry)` and a delete `PendingIntent` (explicit, immutable, unique request code). On the reference device the delete intent fired within 0.1 s for 15 s to 30 min, also with the process killed and under DND; a swipe fires the same intent. Both record "ignored" and count as a Rejection; only the first response is kept. The expiry value stays `[PENDING: PoC-7]`.
    - _Requirements: 7.11, 8.7_
  - [ ] 8.15 `reconcilePending` with `getActiveNotifications()` (MVP; HOLD until the owner reviews the increments)
    - Status (16 Nov 2026, B2b): built in code at service start and on resume (10 s grace PROVISIONAL; foreign ids ignored; a never-published record is left pending per design 8.15), NOT VERIFIED on the device (plan P8).
    - Status (20 Nov 2026, B2 device check): NOT verified. P8 was not run. Not ticked.
    - When the Monitor_Service starts (and in the periodic sweep), reconcile pending Invitations with `getActiveNotifications()`: a pending Invitation whose notification is gone and whose expiry has passed is finalized as "ignored" (force-stop removes notifications without a callback). Act only on notification ids FUGA posted; ignore any other id (an automatic group summary with id 0 appeared with 3 or more active notifications).
    - _Requirements: 7.17, 7.18, 7.11_
  - [ ] 8.16 Body truncation to 160 characters and `BigTextStyle` (MVP; HOLD until the owner reviews the increments)
    - Status (16 Nov 2026, B2b): built in code (BigText, body at most 160 code points; measurement fields `session_started_at_ms` and `publicationDelayMs`), NOT VERIFIED on the device (plan P1). Open point: the rotation Template puts the Intention at about character 66, beyond the roughly 40 characters of the collapsed view (the linked Template: about 34); wording not changed.
    - Status (20 Nov 2026, B2 device check): partial. The owner read the body ("You have spent N minutes in the demo feed. Would you like to get back to <Intention>?"); the position of the Intention in the collapsed view was not measured and the rotation versus linked Template (P10) was not run. Publication delay 351 to 635 ms after the Threshold (Demo_Mode, two samples); options screen opened at once (by observation). Owner decision on the Template position stays open. Not ticked.
    - Status (21 Nov 2026, B2 decisions, item 4 closed): both Templates in English and Spanish now put the Intention first ("Back to: <Intention> - ...", "Volver a: <Intention> - ..."), at character 9 or 10; JVM tests check position, 160 limit, truncation at a grapheme boundary, determinism and forbidden terms. NOT verified on the device (how the collapsed view looks is still to be seen). Not ticked.
    - FUGA truncates the body to 160 characters itself (the platform never cuts) using the domain renderer, and uses `BigTextStyle` so the expanded view shows the full text. The Intention goes early in the body (the collapsed view shows about 40 characters). Publication within 2 s and options screen within 2 s stay as targets (measured well below with a warm process).
    - _Requirements: 7.3, 7.1, 7.5_
  - [ ] 8.11 Checkpoint: ensure all tests pass, ask the user if questions arise
    - Confirm the chain detection, invitation, intention works on the device before adding NFC.

- [ ] 9. NFC Spaces and Arrival (MVP)
  - Increment: register a tag as a Space and record an Arrival on the Motorola.
  - Not to build: NFC as a security mechanism, storing the clear token, verifying activity.
  - Status (15 Nov 2026, split of Increment F into blocks decided by the agent to work by parts, none renumbered; 9.1 and 9.2 ticked on 15 Nov 2026 after F3, see their status lines):
    - F1 status (15 Nov 2026): F1 done 15 Nov 2026. Migration verified on the device (Room 2 to 3, data kept, empty `space` table with the exported schema; `docs/validation/increment-f-device.md`). Owner screen check OK, reported by the owner in one global statement. Tests `:domain` 163, `:app` 162, 0 failures. Spaces limit decided: 5 (D15-N2); its message at the limit is checked in F2. F2 is next, after the owner's review; F3 not started. Tasks 9.1, 9.2 and 9.4 stay unticked because F2 and F3 are not built.
    - F1 (DONE 15 Nov 2026): Room `Migration(2,3)` with the `space` table (name, SHA-256 of the token only, optional Intention with at most one Space per Intention, foreign key SET NULL), `SpaceRepository`, the Space association cleaner, the Space side of Property 24, the NFC availability state (no hardware / off, with the action to open the system NFC settings / available, refreshed on resume), the `NFC` permission and the optional `android.hardware.nfc` feature, and the Spaces screen shell with the proximity-only and clonable statements and the empty state.
    - F2 status (15 Nov 2026): F2 done, closed by the owner with steps 8 and 11 documented as NOT REPRODUCED on the device (covered by automated tests). Registration with real tags works on the reference device (rounds 1 to 3; details and log evidence in `docs/validation/increment-f-device.md`, section "F2, 15 Nov 2026"). Two bugs found on the device and fixed in code: F2-B1 (reader mode disabled mid-I/O, system "no supported app" toast) and F2-B2 / finding F2-1 (weak contact reported as a defective tag; fix: presence-based classification, `PresenceClassifier`). Tests `:domain` 211, `:app` 216, 0 failures; `lintDebug` 0 errors; privacy-check OK; Room schema unchanged (`3.json`). Not tested on the device: the message at 5 Spaces (needs F3), a truly defective tag (tag 7 not re-tested), a weak read at the edge of range. The weak-read time boundary stays `[PENDING: PoC-8 follow-up]`. Device housekeeping (15 Nov 2026, owner's request): the disposable probes `com.fuga.poc.nfc` and `com.fuga.poc.usage` were uninstalled from the reference device; `com.fuga.app` and `com.fuga.demofeed` were kept; the probe source in `poc/` and `poc/results` stay in the repository. F3 is next after the owner's review. Tasks 9.1, 9.2 and 9.4 stay unticked because F3 is not built; 9.6 stays unticked because device-only checks 8 and 11 were not reproduced. D2, D10, D12 and D17 stay OPEN.
    - F2 (DONE 15 Nov 2026, see the F2 status line above): registration with real tags: "Waiting for NFC tag" with the name, Cancel, injected 30 s timeout `[PROVISIONAL]`, opaque token write, read-back in the same connection and compare, one automatic retry, defective tag leads to "try another tag", weak-read retry, hash-only save, reader mode only, no foreground dispatch.
    - F3 (DONE 15 Nov 2026): Spaces list editing (rename with the grapheme counter and the field-error pattern; change Intention with a radio group; remove the Intention; delete with a confirmation dialog saying the tag is not changed and will read as unregistered; results in a polite live region inside the edited Space's card), the 5-Space limit checked when "Register a Space" is pressed (message, no waiting state, no token), read classification without Arrival (`ReadOutcomeClassifier`: Recognized / Unregistered / InvalidFormat / IncompleteRead; nothing written to the tag or the database) and the manifest `NDEF_DISCOVERED` filter (MIME `application/vnd.fuga.space` only; `launchMode` singleTask; launches handled in `onCreate` and `onNewIntent`). Device findings fixed in code with tests: F3-1 (a tag landed on Home; every launch created a new Activity), F3-2 (edit messages far from the edited Space), F3-3 (FUGA closed: the result was ignored on the welcome screen; now kept in memory only and shown on Spaces after onboarding; cosmetic: Home flashes for an instant), F3-4 (NFC turned on from the quick settings did not update the state; receiver exported for `ACTION_ADAPTER_STATE_CHANGED` only, state also re-read on window focus). Owner results A1 to A5, B6, B7, C1 to C5 and the NFC toggle: OK. Tests `:domain` 217, `:app` 261, 0 failures; `lintDebug` 0 errors; privacy-check OK; Room schema unchanged (`3.json`). Not verified on the device: lock screen with the screen on, reboot, a truly defective tag, a weak read at the edge of range, the `EXTRA_TAG` cached-message fallback, FUGA's own Arrival message time (no Arrival), other devices or API levels, process death with a pending result. Test data on the device: 5 Spaces with test names (all except "Mesa de lectura" can be renamed or deleted by the owner); see the table in `docs/validation/increment-f-device.md`. Arrival recording, History and detection are NOT built (step c).
  - [x] 9.1 `NfcSpaceManager` and NDEF filter (MVP)
    - Status (15 Nov 2026): DONE. Hardware and enabled-state detection (F1), reader mode only while the Spaces screen is visible with no foreground dispatch (F2, D15-N1), NFC-off message with the action to open the system settings (F1), manifest `NDEF_DISCOVERED` filter verified with FUGA's own flow on the reference device open, in the background (also with another app in front) and closed (F3, owner results C1 to C4). Not part of this item and still pending in 9.6: lock screen, reboot. Screen off: nothing is read (C5), documented.
    - Hardware and enabled-state detection. Manifest `NDEF_DISCOVERED` filter with the own MIME type `application/vnd.fuga.space` for the closed and background app (PoC-8, provisional: worked on the reference device with no chooser; re-verify with FUGA's own flow in Increment F, which includes real NFC registration, and record it). Fallback: open FUGA first.
    - PoC-8 finding (a), D15-N1 (APPROVED by the owner 14 Nov 2026): in the foreground use reader mode only while an NFC screen is visible; never register a foreground-dispatch override (a stale override survived process death and Android 16 blocked the background launch until NFC was toggled off and on). Also refresh the NFC state on resume.
    - D15-N1 precisions (owner, 14 Nov 2026): only the PoC-8 flow (reader mode while visible plus the manifest `NDEF_DISCOVERED` filter); no dependence on the old foreground-dispatch override; it works with FUGA open; when the system opens FUGA from the background the `Activity` handles the launch intent (`onCreate`, `onNewIntent`) and the reader is enabled once it is resumed and available; NFC reading is never presented as a security feature; screen off is documented as not available (the Person unlocks or turns on the screen).
    - Behaviour (4) NFC off: show that NFC is off, offer to open the system NFC settings, change no Space, record no Arrival (9.9); `NoNfc` when there is no hardware.
    - _Requirements: 3.6, 9.9, 9.13, 9.21_
  - [x] 9.2 Space registration (MVP)
    - Status (15 Nov 2026): DONE (F2 and F3). Registration with real tags (F2), the 5-Space limit message without waiting state or token (B7, F3), delete removes the hash and the tag reads as unregistered (A5), rename and Intention change never rewrite the tag (A1 to A3). The defective-tag path (Behaviour 2) is covered by automated tests only and was NOT reproduced on the device (owner closed F2 that way); its device check stays in 9.6. The weak-read time boundary stays `[PENDING: PoC-8 follow-up]` and the 30 s timeout stays PROVISIONAL.
    - CLOSED owner decision (15 Nov 2026, D15-N2): at most 5 Spaces; one Space per active Intention; no Space for an archived Intention; archiving or deleting an Intention unlinks its Space; deleted Spaces are never restored automatically. At the limit FUGA shows "You already have 5 Spaces, the maximum. Delete one to register another." / "Ya tienes 5 Espacios, el máximo. Elimina uno para registrar otro." and writes nothing to the tag. The value is an injected parameter.
    - Write, verify in the same connection (raw `MifareUltralight` fallback when the read-back is stale), store the name and SHA-256 only; name 1 to 50 visible characters (graphemes, D19-N2; the counter calls `SpaceNameValidator.visibleLength`). The registration wait time is an injected parameter with the initial value 30 s `[PROVISIONAL: owner 14 Nov 2026]` (not measured); the maximum Spaces is 5 (owner decision, 15 Nov 2026, D15-N2; inject it as a parameter).
    - PoC-8 findings (d), (e), (f): an explicit "waiting for the tag" state with the Space name, a cancel action and a timeout `[PENDING]` (a cancelled or timed-out write must not write a tag tapped later); "not saved" on failure; one automatic retry; the write plus verify is the per-tag test, and a tag that refuses writes (2 of 10 did) leads to "try another tag".
    - Behaviour (1) Tag registration: state machine `Idle -> WaitingForTag -> Writing -> Verifying -> Saved | Failed(reason) | Cancelled | TimedOut`; show "Waiting for NFC tag" with a Cancel action; timeout 30 s (injected, initial); allow retry; write the token, read it back, compare, and store only the SHA-256 if the verification passes. _Requirements: 9.1, 9.10, 9.19, 9.20_
    - Behaviour (2) Defective tag: if the write or the verification read fails, do not register the Space; show that the tag could not be registered; offer to try another tag. _Requirements: 9.6, 9.20_
    - Behaviour (5) Written data: only the opaque random token; never the Space name, the Intention text, History or personal data; the interface and the documentation say the tag can be cloned. _Requirements: 9.2, 9.11, 9.22_
    - Behaviour (6) Dynamic Spaces: "Space A" and numbered tags belong only to the PoC; the Person creates, names and associates Spaces in FUGA; renaming a Space or changing its Intention never rewrites the tag; deleting a Space removes its hash (the tag then reads as unregistered); a new tag is registered from the UI. _Requirements: 9.3, 9.7, 9.8, 9.23_
    - _Requirements: 9.1, 9.2, 9.3, 9.6, 9.7, 9.10, 9.15, 9.16, 9.19, 9.20, 9.22, 9.23_
  - [ ] 9.3 Arrival read (MVP)
    - Status (15 Nov 2026): NOT DONE. Read classification without Arrival is done (F3: `ReadOutcomeClassifier` Recognized / Unregistered / InvalidFormat / IncompleteRead; nothing is recorded). Recording an Arrival is pending (step c of the owner order). `NfcOff` and `NoNfc` are handled by the NFC availability state (F1). The weak-read boundary stays `[PENDING: PoC-8 follow-up]`. B3 part 1 (built and tested on the PC, NOT verified on the device): a Recognized read now records an Arrival (see 9.5). Stays unticked: the closed-app read through `NDEF_DISCOVERED` in FUGA's own flow, the lock screen, the weak-read boundary and the 2 s message time have not been run on the device (`docs/validation/increment-b3-arrival-device.md`).
    - FUGA open: reader mode while visible (not foreground dispatch; D15-N1, approved 14 Nov 2026). FUGA closed or in the background: the manifest `NDEF_DISCOVERED` filter (PoC-8, provisional; 1.7 records it as evidence for 9.13). Fallback: open FUGA first and adapt the demo.
    - PoC-8 finding (c): an empty message after a slow read (above 500 ms in the probe) is a weak read: show "could not read, hold the phone still on the tag", never "invalid format"; the boundary is a parameter `[PENDING]`. A no-NDEF card is an invalid format ("this is not a FUGA Space tag").
    - Behaviour (3) Weak read: for an empty or incomplete read do not show "Invalid format" right away; ask the Person to hold the phone still with the tag close; classify exactly one of `Arrival`, `Unregistered`, `InvalidFormat`, `IncompleteRead`, `NfcOff`, `NoNfc` and, in registration, `TimedOut` (distinct messages for timeout, incomplete read, invalid format and unregistered token). _Requirements: 9.5, 9.10, 9.18_
    - PoC-8 finding (g): mention in onboarding and in the Spaces help that the NFC position is the back of the phone near the camera, in contact.
    - _Requirements: 9.4, 9.5, 9.13, 9.18, 9.21_
  - [x] 9.4 Spaces screen (MVP)
    - Status (15 Nov 2026): NOT TICKED. Done: list, rename, change Intention, delete with confirmation, NFC state text, proximity-only statement (F1 to F3, device-checked). Left: the delete confirmation says the tag is not changed and will read as unregistered, but it does not say that previous Arrivals are kept, because Arrivals do not exist yet (step c, with 9.5). B3 part 1: the delete confirmation now also says that the Arrivals already noted are kept, with their time, as "Space removed" (`spaces_delete_arrivals_kept`, English and Spanish; JVM test `SpacesEditingScreenTest`). Ticked because the left item is done and covered by JVM tests; the F1 to F3 device checks were reported by the owner earlier. The History label "Space removed" itself belongs to the History screen (next part).
    - List, edit name, change Intention, delete (the confirmation says previous Arrivals are kept), NFC state text, proximity-only statement.
    - _Requirements: 3.6, 9.7, 9.8, 9.11, 9.14_
  - [x] 9.5 Arrival link and arrival message (MVP)
    - Status (15 Nov 2026): NOT STARTED (step c). FUGA's own Arrival message time is not measured because F3 records no Arrival. B3 part 1: BUILT and tested on the PC, NOT verified on the device. `ArrivalLinker` is wired to `RoomArrivalRepository` (60 minutes injected; acceptance = `responded_at_ms` of an `accepted` record; both ends inclusive; most recent wins; one Arrival per Invitation; Demo flags must match; an acceptance after the Arrival never links); Room 6 to 7 with the `arrival` table (Space and Invitation references `SET NULL`, schema `7.json`); the neutral message (2 s, polite live region, English and Spanish); one Arrival per touch (5 s debounce `[PROVISIONAL]`, recents replay ignored); no Arrival during the onboarding. Ticked on the evidence of the JVM tests (`ArrivalLinkTest`, `RoomArrivalRepositoryTest`, `MigrationTest`, `SpacesArrivalControllerTest`, `SpacesArrivalScreenTest`, `TagLaunchTest`). The message time on the device is NOT measured (the 2 s is the injected display time; the probe median 75 ms is not FUGA's own).
    - Status (22 Nov 2026, owner-approved haptic confirmation; built and tested on the PC, NOT verified on the device): one short standard haptic (`performHapticFeedback`, no flags, no `VIBRATE` permission) after a recorded Arrival only, as a one-shot (`ArrivalFeedback`, `HapticArrivalFeedback`); see requirements 9.17 note, design "Arrival as built" and `decisions.md` 9.7. Nothing device-only is ticked; checks A19 to A22 are in `docs/validation/increment-b3-arrival-device.md`.
    - `ArrivalLinker` exists in `:domain` (8 Nov 2026, covered by `NfcTest`); this task wires it to the repositories. Link rule per DD3 (closed): an Arrival within 60 minutes after the acceptance response is linked to the most recent accepted Invitation; a later Arrival is kept as an independent record. A6 behavior per 3.1 (after a Space is deleted its previous Arrivals stay, with time and "Space removed"). Neutral 2 s message with the Space name. An Arrival is never presented as proof of activity.
    - _Requirements: 7.7, 9.4, 9.8, 9.17, 10.16_
  - [ ] 9.6 Tests: Spaces and Arrivals (MVP)
    - Status (15 Nov 2026): NOT DONE. Automated tests for Spaces and read classification exist (`:domain` 217, `:app` 261). Device-only checks still pending: a truly defective tag (tag 7), a weak read at the edge of range, lock screen, reboot, the `EXTRA_TAG` fallback path. Arrival tests wait for step c. B3 part 1: the Arrival tests now exist and pass on the PC (Arrival without an Invitation, link window edges, deletion of a Space keeps the Arrival, `limit_state` untouched, duplicate touch, migration 6 to 7). Still unticked: the device-only checks (a truly defective tag, a weak read at the edge of range, lock screen, reboot, the `EXTRA_TAG` fallback, an Arrival read with FUGA closed and open, 60-minute link on the device). `:domain` 252, `:app` 521.
    - Payload parsing, unregistered token, invalid format, write failure saves nothing, Arrival without an Invitation, Space deletion keeps previous Arrivals (A6). From PoC-8: weak read is not an invalid format; cancel drops the pending write; verification failure after one retry saves nothing; the log and the database hold no token and no tag id (hash only, finding (h)). Device-only checks (NFC, closed-app opening, no chooser, lock screen) are done manually on the reference device and recorded.
    - _Requirements: 9.1, 9.4, 9.5, 9.6, 9.12, 9.18, 9.19, 9.20_
  - [ ]* 9.7 Compose tests for Spaces
    - _Requirements: 9.11, 14.1_

- [ ] 10. Neutral History (MVP)
  - Increment: Invitation list with responses and confirmed delete.
  - Not to build: statistics, charts, trends. The 7-day view is STRETCH (14.3).
  - [x] 10.1 `HistoryRepository` and presentation model (MVP)
    - Status (21 Nov 2026, B3 part 2): BUILT and tested on the PC, NOT verified on the device. One merged list of ended Invitation records and Arrivals (`HistoryRepository`, domain `HistoryMerger`; order: time descending, Arrival before Invitation at the same instant, higher id first); neutral response labels; "Intention deleted" when the Intention row is gone (an archived one keeps its text); "Space removed" when `space_id` is NULL, time kept, other entries unchanged; a new Space with an old name never picks up an old Arrival; no package name shown ("an observed app" when the app is unknown); a list cap of 1 000 (PROVISIONAL). Ticked on the evidence of `HistoryTest` (:domain) and `RoomHistoryRepositoryTest`. See `decisions.md` 9.6.
    - Joins Invitation and Arrival; "Intention deleted"; Arrivals of a deleted Space keep their time and show "Space removed" per 3.1, with no retroactive change to other History entries.
    - _Requirements: 10.1, 10.14, 10.16_
  - [ ] 10.2 History screen (MVP)
    - Status (21 Nov 2026, B3 part 2): BUILT and tested on the PC, NOT verified on the device. `HistoryScreen` (lazy list, empty state, "Demo" label, one reading sentence per row, delete action and dialog, English and Spanish, 200 % font on Robolectric) reached by the existing History destination (bottom bar, side rail unchanged). `HistoryScreenTest`, `HistoryControllerTest` and `HistoryStringsTest` pass. NOT ticked: TalkBack, 200 % font, dark theme and the side rail below 480 dp of height were not checked on the device (`docs/validation/increment-b3-history-device.md`).
    - Reverse order, empty state, "Demo" label.
    - _Requirements: 10.3, 10.4, 10.5_
  - [x] 10.3 Delete-all with confirmation (MVP)
    - Status (21 Nov 2026, B3 part 2): BUILT and tested on the PC, NOT verified on the device. Two options (Delete, Cancel; dismissing is Cancel); the text says that Invitation records and arrivals are deleted and that Intentions, Spaces, observed apps and their settings, tags, the daily limit and any Pause are not. One transaction deletes ended records and Arrivals; a failure rolls back, informs and keeps everything. `limit_state` is never touched (RN10, 10.7; conservative choice listed in `decisions.md` 9.6, points 1 to 3). Ticked on the evidence of `RoomHistoryRepositoryTest`, `HistoryControllerTest` and `HistoryScreenTest`.
    - Two options only; cancel keeps everything; failure informs.
    - _Requirements: 10.6, 10.7, 10.10, 10.15_
  - [ ] 10.4 Retention triggers (MVP)
    - Status (21 Nov 2026, B3 part 2): BUILT and tested on the PC, NOT verified on the device. 90 days (10.8, closed) injected as `RetentionPolicy`; on every app open (`AppContainer.onResume`) and on the first committed monitor cycle of each local day (`MonitorLoop(onCommitted)` and `DailyGate`); atomic and idempotent; strictly older than the limit (exactly 90 days is kept); no time zone involved; a record of a Session still open in the checkpoint is kept, so the unique Session key still blocks a duplicate; a failure keeps everything and is retried at the next check. NOT ticked: the real first cycle of a day in the running service was not observed on the device.
    - On app open and in the first monitor cycle of each day.
    - _Requirements: 10.8, 10.10_
  - [x] 10.5 Local counts for the observable measures (MVP)
    - Status (21 Nov 2026, B3 part 2): BUILT and tested on the PC. `HistoryRepository.counts()` returns plain numbers (decided, published, by response, with a chosen Intention, Arrivals linked to an Invitation), computed on demand, not stored, shown nowhere; Skip results are not persisted. Ticked on the evidence of `HistoryTest` and `RoomHistoryRepositoryTest`.
    - Computable counts, no score UI. Skip results are not persisted.
    - _Requirements: 10.11, 10.13, 10.17_
  - [x] 10.6 Tests: History and neutrality (MVP)
    - Status (21 Nov 2026, B3 part 2): DONE on the PC. `HistoryTest` (:domain, seeded property-style tests of 200 iterations: order, no loss, no duplicate, input-order independence), `RoomHistoryRepositoryTest`, `HistoryControllerTest`, `HistoryScreenTest`, `HistoryStringsTest` (both forbidden-term sets plus the other retired and judging words, applied to ALL History strings in English and Spanish), `MonitorRetentionHookTest`. Property 23 (10.7, optional) is not written as a numbered property.
    - Resource test applying the forbidden-term sets to all strings (extended per language in 12.6); a deleted Space's Arrival shows its time and "Space removed" (A6).
    - _Requirements: 10.3, 10.5, 10.9_
  - [ ]* 10.7 Write property test for History order
    - **Property 23: Reverse chronological History order**
    - **Validates: Requirements 10.3**

- [ ] 11. Demo mode (MVP)
  - Increment: reduced Thresholds and visible limits that do not run out during the video.
  - Not to build: simulated events, pre-loaded sample data, disabled limits.
  - [ ] 11.1 `EffectiveThreshold` and separate Demo Thresholds (MVP)
    - Status (16 Nov 2026, B2a): partial, NOT VERIFIED on the device. Built: Demo_Mode setting (DataStore key `demo_enabled`, switch in Settings with an explanation, banner on the main screens, flag stored in every record) and the effective Threshold = Demo_Mode ? 15 s : the app's minutes (Property 22). Polling 1 s in Demo_Mode and 10 s normal are PROVISIONAL (D2 open). Demo_Mode is OFF on the device.
    - Status (20 Nov 2026, B2 device check): partial. Verified on the device: with Demo_Mode ON the effective Threshold was 15 s and the polling 1 s (publication 351 to 635 ms after the Threshold); the flag is stored (test records have demo 1); Demo_Mode was turned OFF afterwards. NOT verified: the normal Threshold (P11), the banner on the main screens (not reported), the service notification text with Demo_Mode. D2 stays OPEN. Not ticked.
    - Status (21 Nov 2026, Demo limits profile): unchanged in behavior; the effective Threshold and the Demo mark still hold (Property 22 tests in `InvitationPlannerTest`, `InvitationCoordinatorTest`, and the new `DemoLimitsProfileTest`, `DemoLimitsCoordinatorTest`). Not ticked: the normal Threshold (P11) and the service notification text with Demo_Mode are still NOT verified on the device; D2 stays OPEN.
    - Demo_Mode Threshold of 15 seconds (D2 initial target, as validated or raised in 1.7 per the PoC-2 polling result); stored separately from the Person's values. It is outside the normal 5 to 120 minute range on purpose, is accepted only while Demo_Mode is active and is never applied in normal mode.
    - _Requirements: 11.1, 11.3, 11.4, 11.9_
  - [x] 11.2 Demo limits profile (MVP)
    - Status (16 Nov 2026, B2): not built as a separate profile. The normal limits also apply in Demo_Mode (quiet hours, daily cap 3, 3 consecutive Rejections, Pause 60 min), which the demo script must account for.
    - Status (20 Nov 2026, B2 device check): the finding is confirmed on the device. In Demo_Mode, at the daily cap of 3 and with a Pause until 22:11:15, no further Invitation or record appeared; the demo script must account for this (and for the test records and counters kept on the device until the owner cleans them). Not ticked: no separate profile exists.
    - Status (21 Nov 2026, owner approval; BUILT and tested on the PC, NOT verified on the device): the profile is cap 6, quiet hours 04:00 to 05:00, "Later" 60 minutes, 3 consecutive Rejections, with its own LimitState (`demo_limit_state`, Room 7 to 8, schema `8.json`; the normal row is untouched). Injected from `AppContainer` through `DemoLimitsProfile` and `LimitProfiles`, validated by the 8.10 and 8.11 rules, never disabling a limit. Tests: `DemoLimitsProfileTest` (values, ranges, quiet window at 04:00 and 05:00, zone change, DST, cap 6 and 7th blocked, normal cap 3, independence, Later, Rejections, toggling, a seeded property of 200 iterations), `DemoLimitsRoomTest`, `DemoLimitsCoordinatorTest`, `MigrationTest` 7 to 8 (the normal row, daily count 3 of 2026-11-20, survives). Ticked on that JVM evidence; the device checks are in `docs/validation/increment-b3-demo-profile-device.md`. See decisions.md 9.7.
    - Always visible, marked, validated by the same rules as 8.10 and 8.11, never disabling limits. Values are injected parameters within the D18 ranges. If the normal limits already fit the recording, keep them and adjust the demo script.
    - _Requirements: 8.10, 11.4, 11.7_
  - [ ] 11.3 Persistent Demo indicator (MVP)
    - Status (21 Nov 2026): BUILT, NOT verified on the device, not ticked. The banner "Demo mode: does not represent real usage. Its limits are separate." (EN/ES) is on every main screen and the options screen (`AppScaffold`) and now on the onboarding; the service notification text follows the mode without a restart (`MonitorServiceTest`). No automated test renders the banner on every screen; the device checks are in `docs/validation/increment-b3-demo-profile-device.md`.
    - On every screen and in the service notification; "does not represent real usage" text.
    - _Requirements: 11.2, 11.5_
  - [x] 11.4 Demo settings and record flag (MVP)
    - Status (21 Nov 2026, B3 part 2): only the History part (10.4) is built: the "Demo" label on records and Arrivals made in Demo_Mode, tested in `HistoryScreenTest`; NOT verified on the device. The Demo limits profile and every Demo value are untouched. Not ticked.
    - Status (21 Nov 2026, Demo limits profile): the Settings block is built: the explanation (the Demo profile has its own limits and counters and affects only the demonstration) and the action "Reset demo limits", only while Demo_Mode is on, with a two-option confirmation and a neutral message; it clears only the Demo limit state (`DemoLimitsResetTest`, `DemoLimitsRoomTest` prove it never touches History, Arrivals, Intentions, Spaces, observed apps, tags or the normal state; a failure keeps the state). Ticked on JVM evidence (this and the History label above); NOT verified on the device.
    - A failed change keeps the previous state.
    - _Requirements: 10.4, 11.6, 11.8_
  - [x] 11.5 Unit tests: effective Threshold (MVP)
    - Status (21 Nov 2026): covered by existing and new JVM tests (`ValidatorsTest`, `InvitationPlannerTest` Property 22, `InvitationCoordinatorTest`, `DemoLimitsProfileTest`, `DemoLimitsCoordinatorTest`); all green. Ticked on that evidence only.
    - _Requirements: 11.1, 11.3, 11.4_
  - [ ]* 11.6 Write property test for the effective Threshold
    - **Property 22: Effective Threshold and Demo mark**
    - **Validates: Requirements 11.1, 11.3, 11.4, 11.8**
  - [ ] 11.7 Checkpoint: ensure all tests pass, ask the user if questions arise
    - Core chain stable? This is the STRETCH go/no-go (about 24 November). No-go: skip task 14 and go to 13 and 15.

- [ ] 12. Localization and appearance (MVP)
  - Increment: English and Spanish, a language setting, light/dark/system theme and the approved palette with its approved variants, on the Motorola.
  - Not to build: Portuguese, French, a free color picker.
  - [ ] 12.1 Spanish string resources and complete English set (MVP)
    - Layout status (14 Nov 2026, third session, not a tick): V-1 implemented (`AppNavigationLayout`, side rail below 480 dp of height, `AppNavigationLayoutTest` 3 tests) and device-checked in part; V-6 contrast pair added and passing. Owner review pending. Test totals: `:domain` 148, `:app` 103.
    - Partial (8 Nov 2026, increment B): `:app` strings for navigation, placeholders, theme and language exist in EN and ES. Notifications, service, permissions and the `:domain` Template check are still pending.
    - `:app` Android string resources: app strings, notifications, service notification, permission notices, accessibility labels. `:domain` Template files `templates_en` and `templates_es`, loaded through the `TemplateSource` of 4.5. No string falls back to another language.
    - _Requirements: 17.1, 17.2, 17.5_
  - [ ] 12.2 Automated check for string literals (MVP)
    - Fails when user-visible literals appear outside the Text_Resources (`:app` string resources and `:domain` Template files), in UI, notification or Template code.
    - _Requirements: 17.1_
  - [ ] 12.3 Language setting (MVP; D9 closed)
    - Partial (8 Nov 2026, increment B): `LocaleProvider` applies System/English/Español with `AppCompatDelegate.setApplicationLocales` (AppCompat 1.7.1 added for the API 29 to 32 backport; `MainActivity` is an `AppCompatActivity`; `locales_config.xml` and `AppLocalesMetadataHolderService` in the manifest). A minimal selector sits in Settings. Not yet verified on a device (not connected); DataStore persistence, the 2 s check and the notification `Context` come later.
    - Status (14 Nov 2026, second session): the language change no longer relaunches `MainActivity` (`android:configChanges="locale|layoutDirection"`). A black frame on each change was measured before the fix and 0 of 28 frames after it, on the reference device (API 36) only. `LanguageChangeTest` (2 Robolectric tests) added. Not verified on API 29 to 32 or 33 to 35. The task stays unticked: persistence, the 2 s check and the notification `Context` are not covered here. Details: `docs/validation/language-change-flicker.md`.
    - Options "Use system language" (default), "English" and "Español" (each in its own language), with no conditions (D9 final). English is the main language, Español the second; systems in other languages fall back to English. Persist, apply within 2 s, keep all data, apply before the first screen, a pending Invitation keeps its published text. Technical verification in this task: how the locale is applied (per-app language API on API 33 and later versus the AppCompat backport for API 29 to 32, and whether AppCompat is needed), including that the choice is applied before the first screen.
    - _Requirements: 17.2, 17.3, 17.4, 17.12, 17.13_
  - [ ] 12.4 Theme mode (MVP; default System, closed)
    - Partial (8 Nov 2026, increment B): System/Light/Dark with an in-memory `ThemeModeHolder` and a minimal selector in Settings; persistence is pending.
    - System (default), Light, Dark; no free color picker; follows the system live; persists; no service restart.
    - Note (28 Nov 2026, D28): the Landscape (Bosque, Mar, Páramo, Atardecer) is a separate option, persisted with its own key; see tasks 19.9 and 19.13. Theme_Mode stays as described here.
    - _Requirements: 17.7, 17.9, 17.13_
  - [x] 12.5 Approved palette, `PaletteTokens` and contrast test (MVP) **[SUPERSEDED on 28 Nov 2026 by D26 and tasks 19.2 and 19.9 to 19.12; the checkbox keeps the history of the D25 work and is not changed]**
    - Superseded (28 Nov 2026, owner): the D25 palette below is no longer an active authority. The Bosque palette, the four Landscapes, `contornoCampo` and the new `ContrastTest` pair list are in `design.md` ("Color tokens", "Contrast matrix") and are built by tasks 19.2 and 19.9 to 19.12. The text below is history.
    - Use the approved base palette (D25): primary `#1773CF`, secondary `#9333EA`, success green `#10B981`, dark background `#0F172A`, light background `#F8FAFC`, slate `#1E293B`, deep accent `#312E81`. Build the `PaletteTokens` table per mode with the usage rules of 17.8: green mainly as status or accent, never as normal text on the light background; deep accent only as a fill behind white text; slate on dark only for surface elevation. The derived variants are approved and used only where contrast needs them: green text or icon on light `#047857`, blue text on dark `#60A5FA`, purple text on dark `#C084FC`. A unit test computes the WCAG ratio over the closed list of text and graphic color pairs in both modes (4.5:1 normal text, 3:1 large text and graphics); it is authoritative over the ratios written in the documents. No color picker; Theme_Mode and Language_Setting are the only appearance options.
    - _Requirements: 14.3, 17.8, 17.9, 17.10_
    - Status (visual pass 1, PC only): the pairs table was extended with the tonal surface roles (neutral, state, Intention, setup border) and the Demo banner against the page, in both modes; ratios in docs/visual-direction.md. Still PC evidence only; contrast by eye on the device is not verified.
  - [ ] 12.6 Neutrality check per language (MVP)
    - Apply the English and Spanish forbidden-term sets to `:app` string resources and `:domain` Template files; zero hits (includes "exito", "fracaso", "cumplimiento", "racha", "penalizacion" with accents in the Spanish set). Extends Property 13 to resource files.
    - Status (21 Nov 2026, B2 decisions): the four Template files were reworded (Intention first). The forbidden-term check on the fixed text of every Template (both sets, both languages) passes in JVM tests (`TemplateTest`, `InvitationStringsTest`). Not ticked here; no device result.
    - _Requirements: 6.10, 10.5, 17.6_
  - [ ] 12.7 English and Spanish parity check (MVP)
    - Partial (8 Nov 2026, increment B): the `:app` part exists (`StringParityTest`, including a deliberate failure case). The `:domain` Template part is pending.
    - Automated check run by `check` for both sets of Text_Resources: the `:app` string resources (`values` against `values-es`) and the `:domain` Template files (`templates_en` against `templates_es`). Fails on a key present in one language only, a different set of placeholders (`<app>`, `<n>`, `<intention>`) for the same key, or an empty value. The domain part is a JVM test through `TemplateSource`; the app part is a JVM unit test or Gradle task that reads the resource XML files.
    - _Requirements: 17.14, 17.5_
  - [ ] 12.8 Tests: language and theme (MVP)
    - Persisted and invalid values, 2 s application, unsupported system language, Portuguese and French not offered.
    - _Requirements: 17.3, 17.4, 17.7, 17.11, 17.13_
  - [ ]* 12.9 Compose tests for settings and theme
    - _Requirements: 14.1, 17.7_
- [ ] 13. End-to-end and device tests (MVP)
  - Increment: full flow verified on the Motorola with a release-like build. Fix only; no new features. Run after the freeze, with any STRETCH items that were built.
  - [ ] 13.1 Central chain test (MVP)
    - Detection, Invitation, Intention, NFC Arrival, neutral record, with a device checklist.
    - _Requirements: 4.4, 7.1, 7.7, 9.4, 10.1_
  - [ ] 13.2 TalkBack pass (MVP)
    - Labels, order, notification and options screen read aloud.
    - _Requirements: 14.1, 14.5_
  - [ ] 13.3 200 % font, touch targets, contrast, no color-only state (MVP)
    - _Requirements: 14.2, 14.3, 14.4, 14.7, 14.8_
    - Status (visual pass 1, PC only): Robolectric tests cover 48 dp targets, headings, icon plus text states and a 200 % font smoke test for Home and the empty states. This task stays open: the device checks are listed in docs/validation/visual-pass-1-device.md and none was run.
  - [ ] 13.4 Airplane-mode test (MVP)
    - Every MVP function without a network.
    - _Requirements: 9.12, 12.1_
  - [ ] 13.5 Traffic capture for 12.4 (MVP)
    - Document the procedure and tool; session covers all MVP functions; expected 0 packets originated by FUGA. Record the real result.
    - _Requirements: 12.3, 12.4, 12.5, 13.2_
  - [ ] 13.6 Merged manifest and `release` logs (MVP)
    - No `INTERNET`; no package names, Intention text or Space names in logcat.
    - _Requirements: 12.2, 13.3, 13.4, 13.7_
  - [ ] 13.7 Privacy hook run and secret scan on the full tree (MVP)
    - Run `check-privacy.ps1` and the 0.15 scan again.
    - _Requirements: 13.2; hackathon compliance (no secrets)_
  - [ ] 13.8 Final battery measurement (MVP)
    - Repeat 7.6 on the final build.
    - _Requirements: 4.3_
  - [ ] 13.9 Demo rehearsal timing (MVP)
    - Full demo with Demo_Mode inside 3 minutes; daily cap and Rejection spacing must not block the recording.
    - _Requirements: 8.3, 8.7, 11.7_
  - [ ] 13.10 Checkpoint: ensure all tests pass, ask the user if questions arise
    - Development ends here; only polish and delivery remain.

- [ ] 14. STRETCH items (STRETCH; priority order, only after the 11.7 go/no-go)
  - Increment: optional improvements. Each item is shippable on its own; anything unfinished at the freeze is dropped, not half-shipped. Tests for these items are part of each task.
  - [ ] 14.1 Selective encryption of Intention text and Space names (STRETCH, priority; D13)
    - Android Keystore key, repository-level encryption, plaintext migration without data loss, decrypt failure shows a neutral message with no plaintext fallback and no logging. Update the privacy documentation (16.3). Not SQLCipher.
    - _Requirements: 13.13, 13.14, 13.15_
  - [ ] 14.2 Write round-trip test for encryption (STRETCH)
    - Generated Intention texts and Space names: decrypt(encrypt(x)) = x. `design.md` has no numbered property for this; propose "Property 26" for the owner to approve before it is added to `design.md`.
    - _Requirements: 13.13_
  - [ ] 14.3 7-day descriptive view (STRETCH; only if D20 is approved and time allows)
    - Observed apps only, aggregated, computed from system data with no persisted aggregates, descriptive language, no claim that FUGA improved attention. Data depth depends on H11 and PoC-1.
    - _Requirements: 10.18, 10.19, 10.20_
  - [ ] 14.4 "Open associated app" button (STRETCH)
    - Standard `Intent` after accepting an Intention; unresolved intent shows a message and keeps "accepted".
    - _Requirements: 7.8, 7.16_

- [ ] 15. Polish (MVP)
  - Increment: stable, consistent in tone. No new features after the 26 November freeze.
  - [ ] 15.1 Neutral texts review in both languages (MVP)
    - _Requirements: 6.10, 7.4, 10.5, 17.6_
  - [ ] 15.2 Error and empty states (MVP)
    - _Requirements: 1.3, 5.9, 9.14, 10.9, 13.8_
  - [ ] 15.3 Time budgets on the device (MVP)
    - Check 2 s publication and options screen, 2 s Arrival message, 500 ms History write and provider call, 2 s language and theme change against the measured values.
    - _Requirements: 7.1, 7.5, 9.4, 10.1, 16.6, 17.4, 17.7_
  - [ ] 15.4 Fix open defects and confirm the freeze (MVP)
    - _Requirements: 14.1_
  - [ ] 15.5 Clean install of the `release` build on the Motorola (MVP)
    - Non-debuggable, installs with no prior data, first launch works.
    - _Requirements: 13.7, 15.1_

- [ ] 16. Documentation and Kiro usage evidence (MVP)
  - Increment: a repository an evaluator can understand and run. Document only what exists.
  - [ ] 16.1 README (MVP)
    - What FUGA is, central chain, Frankenstein thesis, features, status, limitations, video link (added after 17.5), license.
    - _Requirements: documentation compliance (README)_
    - Status 28 Nov 2026: README rewritten (docs only). Not ticked: the Release and video links are not available yet.
  - [ ] 16.2 Install and test instructions (MVP)
    - APK from the GitHub Release, allowing installs from the browser or file manager, Android 16 reference device, permission steps, how to use the Demo mode, how to register and read a tag, how to test without a tag. These also go in the submission form.
    - _Requirements: documentation compliance (install and test instructions); 2.1, 9.1_
    - Status 28 Nov 2026: install and first-launch steps are in README.md. Not ticked: Demo mode and no-tag test steps, and the Release link, are still to add.
  - [ ] 16.3 Privacy documentation (MVP)
    - Local data, applied protection per D13 (Room does not encrypt; state whether 14.1 shipped), sensitive Intentions, loss on uninstall, no `INTERNET`.
    - _Requirements: 13.9, 13.10, 13.11, 13.12_
  - [ ] 16.4 NFC limits and device guide (MVP)
    - Proximity only, tags can be cloned, not a security mechanism, closed-app behavior per PoC-8, Motorola setup guide from 7.7.
    - _Requirements: 9.11, 9.13, 13.10_
  - [ ] 16.5 AI future-extension note (MVP)
    - `InsightProvider`, what AI could and could never decide, minimal data, opt-in, separate online build; nothing implemented.
    - _Requirements: 16.7, 16.8, 16.9, 16.10_
  - [ ] 16.6 Build, run and decisions summary (MVP)
    - Build and test commands; D1 to D31 (D25 superseded by D26) and DD1 to DD7 with final status.
    - _Requirements: documentation compliance_
  - [ ] 16.7 English versions or summaries of Spanish auxiliary documents (MVP)
    - `fuga-evaluacion-estrategica.md` and any other Spanish document that stays in the repository: provide an English version or summary, or remove it from the public repository.
    - _Requirements: documentation compliance (all materials in English)_
  - [ ] 16.8 `docs/kiro-usage.md`, written honestly at the end (MVP)
    - Only tools actually used: specs (requirements-first), steering (three files), hooks (`domain-tests`, `privacy-check`), property-based testing. No MCP, custom agents, powers or Crew unless they were used. Add the final video and blog links to the README.
    - _Requirements: hackathon compliance (Kiro usage write-up)_
    - Status 28 Nov 2026: `docs/kiro-usage.md` written from repository evidence only. Not ticked: re-read it at the end and add the final video and blog links.

- [ ] 17. Demo video (MVP)
  - Increment: public YouTube video under 3 minutes, recorded on the Motorola.
  - Not to build: show anything the app does not do.
  - [ ] 17.1 Script under 3 minutes (MVP)
    - Aim for about 2.5 minutes. Chain: the observed app, the Invitation, choose an Intention, tag Arrival, neutral History, offline and no `INTERNET` statement, NFC limits. English narration or captions.
    - _Requirements: video compliance (under 3 minutes, shows the working device); hackathon Presentation_
    - Status 28 Nov 2026: script written in `docs/demo-video-script.md` (target 2:30). Not ticked: not yet rehearsed with a stopwatch on the device (owner).
  - [ ] 17.2 Prepare device and scenario (MVP)
    - Observed app: the neutral `:demo-feed` built in 1.1 and installed on the demo device (D24, closed; no third-party apps or marks in the video). Check on screen the app list, Invitation text and icons for third-party branding. Demo_Mode on, battery exemption, charged device, tag in place, setup guide from 7.7.
    - _Requirements: 11.2, 15.6; video compliance (no third-party trademarks)_
    - Status 28 Nov 2026: checklist in `docs/demo-video-script.md` and `docs/demo-data-cleanup.md`. Not ticked: device preparation and data cleanup are owner actions and none was done.
  - [ ] 17.3 Record on the Motorola (MVP)
    - With the release build.
    - _Requirements: 15.6; video compliance_
  - [ ] 17.4 Edit (MVP)
    - English captions or narration; no copyrighted music; under 3:00.
    - _Requirements: video compliance_
  - [ ] 17.5 Upload as public on YouTube and verify (MVP)
    - Watch it logged out; confirm length under 3:00 and that the link works.
    - _Requirements: video compliance (public YouTube)_

- [ ] 18. Submission (MVP)
  - Increment: confirmed submission before 4 December 2026, 2:00 PM PT; target 3 December.
  - [ ] 18.1 Final checks and release APK (MVP)
    - All tests, merged manifest, secret scan, `.kiro` tracked, links in the documentation, rebuilt non-debuggable signed `release` APK.
    - _Requirements: 12.2, 13.3, 13.4; hackathon compliance_
  - [ ]* 18.2 Bonus Blog post (optional, recommended)
    - Public post published during the Submission Period (30 October to 4 December), mentions that the project is part of Kiroween 2026, no third-party branding. Keep its URL for the form. Can be drafted earlier.
    - _Requirements: bonus compliance (Bonus Blog)_
  - [ ]* 18.3 Social Blitz post (optional, recommended)
    - Public post that starts with `#KiroweenHackathon26`. Keep its link for the form.
    - _Requirements: bonus compliance (Social Blitz)_
  - [ ] 18.4 Final submission form checklist (MVP)
    - Repository URL (public, license in About, `.kiro` visible); release/APK URL; test instructions (16.2); YouTube URL (public, under 3 minutes); category Frankenstein; bonus categories (Blog URL, Social link, Best Demo); feature description; Kiro usage write-up (16.8); all materials in English. Convert the deadline to the local time zone of the submitter.
    - _Requirements: hackathon compliance (submission requirements)_
    - Status 28 Nov 2026: checklist in `docs/delivery-checklist.md`. Not ticked: the form is an owner action; `.kiro` tracked check done (15 files, not ignored).
  - [ ] 18.5 Submit with margin (MVP)
    - Submit on 2 or 3 December and keep the confirmation. Do not change features after submission.
    - _Requirements: hackathon compliance (deadline)_

- [ ] 19. Visual direction implementation (phases P0, P1, P2; D26 to D31)
  - Increment: the official visual direction (`.kiro/steering/visual-design.md`), approved by the owner on 28 Nov 2026, built in small commits. Each task is one commit and starts with its tests (test-first). Nothing here was done or verified on the device when this task list was written. The core chain (detection, Invitation, Arrival, History) is never sacrificed for design; each phase ends with a manual 5-minute run of the demo on the reference device. Cut line: steering section 16. No new permission, no INTERNET, no new dependency (fonts are resources). D2, D10, D12 and D17 stay open. Pending owner items (vocabulary Llegada/Arrival, sentence case, "Watched apps", History "x N", logo and splash) are NOT part of these tasks.
  - Not to build: dynamic color (Material You), a free color picker, a four-destination bar before delivery (D30), the weekly reflection before P2 (D29), a pinned Intention, a logo, splash or adaptive icon, "x N" History collapsing.
  - **Phase P0 (identity for the demo)**
  - [x] 19.1 Fonts packaged locally (P0, MVP)
    - Figtree (variable `wght` or static 400, 500, 600) and a static Fraunces instance (400, SOFT 100, WONK 0, one opsz, Latin subset with Spanish glyphs) in `res/font`; SIL OFL 1.1 notices shipped (a license file per family); `FugaTypography` with the scale of `design.md`; Fraunces only for Intention text and Space names the Person wrote. No downloadable fonts, no dependency.
    - Tests: resource check (font files and license notices exist; no `fontProvider` or downloadable font declaration); typography style test (families and sizes of the scale). Device checks (manual, not done): glyphs ñ, tildes, ü, ¿, ¡; APK size recorded.
    - Status 29 Nov 2026: code, fonts (Figtree static 400/500/600, Fraunces static opsz 28), OFL notices in `assets/licenses`, `FugaTypography`, tests and `docs/fonts.md` done; device glyph check remains manual.
    - _Requirements: 17.16, 14.4_
  - [x] 19.2 Bosque tokens, `FugaTheme` and `ContrastTest` (P0, MVP)
    - `PaletteTokens` and `FugaColors` with the 15 roles of Bosque in light and dark; `FugaTheme` provides them and maps the Material 3 scheme; replace the D25 values and the navigation indicator test; new `ContrastTest` with the pair names of `design.md` ("Contrast matrix") plus a completeness check; theme tests.
    - Tests (written first): `ContrastTest` (26 pairs for Bosque in both modes; the other Landscapes join in 19.10 to 19.12), `PaletteTokensTest` (every role present), theme test (system, light, dark). Manual: contrast by eye and Accessibility Scanner on the device (not done).
    - Status 29 Nov 2026: code and tests done (`PaletteTokensTest`, `ContrastTest`, `FugaThemeTest`); the Material mapping is documented in `FugaTheme.kt`; device checks remain manual.
    - _Requirements: 14.3, 17.8, 17.10, 17.7_
  - [ ] 19.3 Surfaces, chips and action hierarchy (P0, MVP)
    - Map `SurfaceRole` to the three surface types; state as a chip (dot plus text); action hierarchy (primary, secondary tonal, tertiary, destructive only in overflow and dialogs); `contornoCampo` on text fields; decorative navigation indicator with filled icon, icon in `primario` and label in `texto`; "Stop detection" stays outlined while detection is active.
    - Tests: semantics tests (one primary action per screen and state, 48 dp targets, state not only by color), existing Home state tests updated. Manual: TalkBack and 200 % font on the device (not done).
    - Status 29 Nov 2026 (not ticked): code and tests done for the surfaces (Intention, base, row), shapes, state chip component (StateChip, unit-tested, used by 19.4), action hierarchy (primary, secondary tonal, tertiary, outlined exception for Stop detection), text field colors and error message, navigation colors and outlined/filled icons, and Delete moved into overflow menus (Intentions, Spaces, History) with custom actions. Still open: the 72 dp bar (kept at the Material 80 dp, see docs/current-status.md), the one-item Undo snackbar (a behavior change, needs the owner), and the device checks.
    - _Requirements: 14.1, 14.2, 14.3, 17.8, 17.10_
  - [x] 19.4 The Claro and Intention-protagonist Home (P0, MVP)
    - `Claro` composable (Canvas, sky, three ridges, light disc; injected Clock; recompute when shown and at most every 15 minutes; 400 ms light fade; reduced motion through `ANIMATOR_DURATION_SCALE`; `clearAndSetSemantics`); Home order: Claro, active Intention (most recently created active one), state chip, pending items; no Intention gives the empty state and no Invitation (D16); the screen scrolls and fits 360 x 800 dp at font scale 1.0.
    - Tests: disc position function (hour to offset, including 6 h and 18 h edges, with a fake Clock), light level by state, reduced-motion duration, Claro semantics (hidden), Home at font scale 2.0 scrolls. Manual: look, light and dark, ES and EN, on the device (not done).
    - Status 29 Nov 2026 (ticked for the PC part; the manual device check is not done): `core/ui/Claro.kt` and the new Home in `home/HomeScreen.kt`, with JVM and Robolectric tests (`ClaroTest`, `HomeLayoutTest`, `HomeIntentionsTest`, `HomeStatesTest` updated). The protagonist is the active Intention with the highest id, because Intentions have no creation time and ids only grow. The top bar is still not transparent over the Claro (pending). The battery hint stays on Home as a tertiary row; moving it to Settings is still an owner item.
    - _Requirements: 17.17, 17.18, 14.1, 14.4_
  - [x] 19.5 Empty states, sprout and ridges icons (P0, MVP)
    - Empty states of the steering (section 9) with the ridges glyph; own `ImageVector` for the sprout (Intention) and the ridges; the standard icon stays as fallback; no heart, no padlock.
    - Tests: semantics (decorative icons have null description when text is next to them); string parity test for the new strings (EN and ES). Manual: both languages on the device (not done).
    - Status 29 Nov 2026 (ticked for the PC part; the manual device check is not done): core/ui/FugaIcons.kt (sprout outlined and filled, ridges), Intentions navigation uses the sprout, EmptyState shows the ridges at 96 dp (primario at 40 %), no heart or padlock in main sources. No new strings were needed. Tests: FugaIconsTest (new), EmptyStatesTest updated (badge 96 dp). Other P0 icons (NFC tag, arrival ring, detection disc) belong to 19.6 and 19.7.
    - _Requirements: 14.1, 17.1, 17.14_
  - [x] 19.6 Arrival ring and arrival glyph (P0, MVP)
    - The ring expands once and settles in 900 ms inside the brief card (about 2 s); existing haptic confirmation and polite live region unchanged; reduced motion shows the ring already settled; the card does not show the Intention; arrival ring glyph as `ImageVector`.
    - Tests: ring duration and reduced-motion state, card content (no Intention), live region present. Manual: NFC read, vibration and TalkBack announcement on the device (not done).
    - Status 29 Nov 2026 (ticked for the PC part; NFC read, vibration and TalkBack announcement on the device are not done): spaces/ArrivalRing.kt (ring in primario, 900 ms FastOutSlowInEasing, once per notice via key plus rememberSaveable, 0 ms and already settled with reduced motion, decorative), FugaIcons.ArrivalRing glyph, ring added to the existing card. Card duration, text, polite live region, haptic and debounce unchanged; no Intention in the card. Tests: ArrivalRingTest (new, 6); existing Arrival tests unchanged and green.
    - _Requirements: 9.4, 9.17, 17.18, 14.1_
  - [x] 19.7 Space and detection icons (P0, MVP)
    - NFC tag glyph (Space) and light disc glyph (detection: full when active, dim with outline when stopped; not an eye; agent choice pending the owner's review) as `ImageVector` with the standard icon as fallback.
    - Tests: semantics (text accompanies the icon), state test (icon variant follows the detection state).
    - Status 29 Nov 2026 (ticked for the PC part; look on the device not done): FugaIcons.NfcTagOutlined/Filled and LightDiscFull/LightDiscDim, `detectionGlyph(status)`; used in the Spaces destination (filled/outlined), the Home linked-Space chip (no `Icons.*.Place` left in Home) and the Home detection chip. The Spaces screen shows no place icon, so nothing to replace there. No logic or string changes. Tests: 6 new in FugaIconsTest; no existing expectation replaced.
    - _Requirements: 14.1, 14.3_
  - [ ] 19.8 P0 checkpoint (P0, MVP)
    - Run `:domain:test`, the `:app` unit tests and lint; confirm the manifest permission list is unchanged and there is no INTERNET; manual 5-minute demo run on the reference device and TalkBack, 200 % font, light and dark, ES and EN (manual, owner; not done).
    - Status 28 Nov 2026 (NOT ticked: TalkBack pending): owner-guided device review on the Motorola, record in `docs/validation/p0-visual-device.md`. Verified: data kept after install, Home dark and light, detection light stopped versus active, English, 200 % font (visual), landscape (visual), no duplicate Arrival within the 5 s debounce, full Demo_Mode flow. NOT verified: TalkBack, rotation during an Arrival, 900 ms ring timing measurement. Findings F1 to F12 await owner approval; no code changed.
    - _Requirements: 13.3, 14.1 to 14.4, 17.7_
  - **Phase P1 (variety and refinement)**
  - [x] 19.9 Landscape setting and persistence (P1)
    - Enum `Landscape` in `:app`, DataStore key `landscape` (default BOSQUE, invalid gives BOSQUE), `SettingsRepository` flow and setter, `FugaTheme(themeMode, landscape)`, applied before the first screen; no change in `:domain`.
    - Tests: persisted and invalid values, live change without relaunch, independence from `theme_mode`, no effect on detection state. 
    - Status 29 Nov 2026: code and tests done (`LandscapeSettingsTest`): key, fallback, `LandscapeHolder`, `FugaTheme(darkTheme, landscape)` applied from the start-up read in `MainActivity`. With only BOSQUE the live test proves the holder drives the theme; the Mar live test is in 19.10 and 19.13. Device look: NOT VERIFIED ON DEVICE.
    - _Requirements: 17.9, 17.13, 17.15_
  - [x] 19.10 Mar Landscape (P1)
    - Add Mar light and dark to `PaletteTokens` and `ContrastTest` (values in `design.md`).
    - Tests: `ContrastTest` for Mar (26 pairs x 2 modes). Manual look on the device (not done).
    - Status 29 Nov 2026: code and tests done. `Landscape.MAR` with the 15 roles in light and dark exactly as in `design.md` (it matches the steering); `ContrastTest` runs the 26 pairs and the 3 decorative pairs for Bosque and Mar (4 combinations), all pass and match the design ratios (tolerance 0.011); `PaletteTokensTest` and a live-recolor test in `FugaThemeTest`. Device look: NOT VERIFIED ON DEVICE.
    - _Requirements: 14.3, 17.8, 17.10_
  - [ ] 19.11 Páramo Landscape (P1)
    - Same as 19.10 for Páramo.
    - _Requirements: 14.3, 17.8, 17.10_
  - [ ] 19.12 Atardecer Landscape (P1)
    - Same as 19.10 for Atardecer.
    - _Requirements: 14.3, 17.8, 17.10_
  - [x] 19.13 Landscape selector in Settings (P1)
    - Row of 48 dp round swatches with the name; the selected one has a check icon; Theme_Mode control stays separate (System / Light / Dark); live change.
    - Tests: semantics (selected state by text and icon, 48 dp), selector changes the stored value. Manual (not done).
    - Status 29 Nov 2026: code and tests done (`LandscapeSelectorTest`). Settings has a "Landscape" / "Paisaje" section between Theme and Language with Bosque and Mar only (Páramo and Atardecer are not shipped yet); round 48 dp swatches drawn from each Landscape's own tokens, radio semantics in a selectable group, check icon on the selected one; choosing Mar stores `MAR` and recolors the app live. Names stay "Bosque" and "Mar" in both languages (no English names exist in the steering or design.md). Device look, TalkBack and 200 % font on the phone: NOT VERIFIED ON DEVICE.
    - _Requirements: 17.9, 17.15, 14.1_
  - [ ] 19.14 Local app search (P1)
    - Text field with a label that filters the loaded list by name (contains, ignoring case and accents), in memory; no new permission, no logging of names, no package names shown; works with large font and the keyboard.
    - Tests: filter function (case, accents, empty query), semantics. Manual (not done).
    - _Requirements: 1.1, 14.1, 14.4, 13.3_
  - [ ] 19.15 Onboarding improvements (P1)
    - The first screen with the Claro; keep the current steps; NFC and battery are never mandatory; resume at the first unresolved step; extra steps only if `OnboardingStep` and its tests are extended.
    - Tests: `OnboardingStep` resume tests extended; semantics. Manual: clean install on the device (not done).
    - _Requirements: 2.1, 2.8, 14.1_
  - [ ] 19.16 History refinement (P1)
    - Visual refinement of rows (time in `textoSuave`, event in `cuerpo`, phone icon next to "only on this phone", no padlock); each Invitation and each Arrival stays its own entry (no "x N").
    - Tests: existing History tests stay green; semantics (one row is one sentence).
    - Status (28 Nov 2026, F11, PC only, NOT VERIFIED ON DEVICE): time in `textoSuave`, glyph per kind, Fraunces Space name, violet Intention, dividers and the kebab on the title row are done; the phone icon next to "only on this phone" is not part of F11. Not ticked.
    - _Requirements: 10.1, 10.5, 10.16, 14.1_
  - [ ] 19.17 Remaining own icons (P1)
    - Remaining glyphs and refinements (for example the Invitation icon); the standard icon stays as fallback.
    - _Requirements: 14.1_
  - [ ] 19.18 P1 checkpoint (P1)
    - Tests, lint, permission list and no INTERNET check; manual 5-minute demo run on the device (manual, owner; not done).
    - _Requirements: 13.3, 14.1 to 14.4_
  - **Phase P2 (depth; optional)**
  - [ ] 19.19 Weekly reflection (STRETCH; P2; D29; not built now)
    - Optional, off by default, local, computed on demand from the Arrivals of the last 7 days, one descriptive sentence, no scores, streaks, percentages, comparisons or judgments, never claims improved attention; Settings switch; texts in both languages without concatenation; Demo records not counted with real ones; nothing shown with zero Arrivals.
    - Tests: counting function (7-day window, Demo excluded, zero gives nothing), switch default off, neutrality check of the new strings.
    - _Requirements: 10.21, 10.22, 17.6_
  - [ ] 19.20 Advanced History grouping (P2)
    - Day headings ("Today", "Yesterday", full date) with heading semantics and a decorative timeline line; the rows and their order stay the same.
    - Tests: grouping function by local day (midnight, zone change), heading semantics.
    - Status (28 Nov 2026, F11, PC only, NOT VERIFIED ON DEVICE): day headings, `groupByDay` and its tests are done; the timeline line was NOT built (1 dp dividers and glyphs instead). Not ticked.
    - _Requirements: 10.1, 14.2_
  - [ ] 19.21 Four-destination navigation (P2; post-delivery only; D30)
    - Only after the hackathon delivery and only if a usability test shows it does not harm setup or the demo; add the entry in Settings first, keep the route and the Home action, validate, and only then remove the destination from the bar.
    - Tests: navigation tests for both bars; usability test result recorded.
    - _Requirements: 14.1_

- [ ] 20. Rato MVP (phases R1, R2, R3; D32; requirement 18)
  - Increment: time at a Space or with an Intention, after an Arrival or started by hand. Approved scope on 28 Nov 2026 (D32); documents updated after the owner approved D32-N1 to D32-N17 on 28 Nov 2026; code starts with R1; NOTHING is verified on the device. Analysis, table and cut line: `docs/rato-reconciliation.md`; spec: `.kiro/steering/rato-spec.md`; design: `design.md` ("Rato (MVP) as designed"). Each task is one small commit and starts with its tests (test-first). The core chain (detection, Invitation, Arrival, History) is never sacrificed for the Rato. No new permission, no INTERNET, no new dependency, no notification, no foreground service. D2, D10, D12 and D17 stay open. All 17 points D32-N1 to D32-N17 are APPROVED (28 Nov 2026; N8 and N9 changed from the recommendation, see `decisions.md` 4.15).
  - Not to build (Rato v2 / FUTURE): 3-hour reminder (the 12-hour automatic close IS in the MVP, D32-N9), notes, hide the time, chronometer notification, weekly phrase, statistics, pause, Space change during a Rato, advanced recovery after a restart, categories, goals, streaks, gamification.
  - Time: about 14 to 18 hours in total (R1 5 to 6 h, R2 4 to 5 h, R3 5 to 7 h). Cut line: R3 polish, then the combined History row, then the intention sheet; never the end button, the manual start, the one-Rato rule or the Invitation suspension. If the checkpoint 20.10 is not through on 2 Dec, the Rato is left out of the delivery and the video.
  - **Phase R1 (domain, Room, one-Rato rule)**
  - [x] 20.1 Rato domain model and duration (R1, MVP)
    - `app.fuga.domain.rato`: `Rato`, `RatoStartedBy` and `RatoEndedBy` (NFC, MANUAL, AUTO_CAP), `ActiveRato`, `RatoDuration.seconds` (negative gives 0) and `RatoDuration.display` (value type: less than 1 min, minutes, hours and minutes; no UI strings), `RatoAutoClose` (12 h cap: `unclosed`, end = start + 12 h), `RatoIntentionChoice` (D32-N12), use cases `StartRato`, `EndRato`, `ObserveActiveRato` over a `RatoStore` interface and the injected Clock. Pure Kotlin, injected instants.
    - Tests (first): unit tests (0, 59 s saved, 60 s, 3 600 s, 3 900 s, negative span, exactly 12 h closes, 12 h minus 1 ms stays active, Intention choice) and Kotest properties (duration never negative, display never has seconds, one active Rato), at least 100 iterations.
    - Status (28 Nov 2026, commit 6b2c7ed): DONE on the PC (`:domain:test`: 323 tests, 0 failures; `RatoDomainTest` covers 59 s and 60 s, negative span, exactly 12 h and 12 h minus 1 ms, one active Rato under concurrency, Intention choice and properties 29a to 29d at 200 iterations). Not verified on the device. `ObserveActiveRato` is a suspend `current()` plus the app-side `Flow` in `RatoRepository.observeActive()` (the domain has no coroutines dependency).
    - _Requirements: 18.3, 18.8, 18.9, 18.13, 18.16, 18.24_
  - [x] 20.2 Tap policy (R1, MVP)
    - `RatoTapPolicy.decide` with the table of `design.md`: no active Rato gives `RecordArrival(offerRato)`; active Rato of the tapped Space gives `EndRato`; another Space or a manual Rato gives `RecordArrival(offerRato = false)`. `Ignored` stays in `ArrivalDebounce`.
    - Tests (first): table tests for every row, including a manual Rato with a tag, and a property that exactly one decision exists for every input. Decisions D32-N6, D32-N13 and D32-N12 are APPROVED.
    - Status (28 Nov 2026, commit 6b2c7ed): DONE on the PC. Table tests for every row, including a manual Rato with a tag, the offer rule, the debounce hand-off (`ArrivalDebounce` 5 s decides `Ignored` before the policy) and property 29c.
    - _Requirements: 18.1, 18.4, 18.10, 18.11, 18.17_
  - [x] 20.3 `rato` table, DAO and migration 8 to 9 (R1, MVP)
    - `RatoEntity` (columns of `design.md`, including `unclosed`), `RatoDao` with the transactional start (one active Rato), `end`, `observeActive`, `MIGRATION_8_9`, `FugaDatabase` version 9 and exported schema `9.json`. No destructive migration.
    - Tests (first): in-memory DAO (start, second start refused, two concurrent starts leave one row, end, double end, a space and an arrival deleted give NULL, the intention has no FK); `MigrationTestHelper` 8 to 9 keeps every existing row.
    - Status (28 Nov 2026, commit 8773311): DONE on the PC. Room 9, `MIGRATION_8_9`, `9.json` exported, `RatoDao.startIfNoneActive` transactional. `MigrationTest` 8 to 9 with prior data (13 tests) and `RoomRatoRepositoryTest` (16 tests, real in-memory Room). Not verified on the device.
    - _Requirements: 18.3, 18.7, 18.13_
  - [x] 20.4 `RatoRepository` and History cleanup (R1, MVP)
    - Repository over the DAO with the injected Clock, including `closeExpired` (12 h `AUTO_CAP`); `HistoryRepository.deleteAll` and `purgeExpired` include closed Ratos and never touch the active one; `limit_state` untouched.
    - Tests (first): delete-all and 90-day retention with one active and several closed Ratos (a failure rolls back everything); snapshots stay after the Intention is edited or deleted and after the Space is renamed or deleted. Decisions D32-N14 and D32-N11 are APPROVED.
    - Status (28 Nov 2026, commit 8773311): DONE on the PC. `HistoryRepository.deleteAll` and `purgeExpired` include closed Ratos in the same transaction (a failed run rolls back, the active Rato stays, `limit_state` is untouched, retention is by `started_at_ms`, strictly older than 90 days). `closeExpired` (12 h `AUTO_CAP`) is in `RatoRepository`.
    - _Requirements: 18.13, 18.19, 10.7, 10.8_
  - [x] 20.5 Invitations suspended while a Rato is active (R1, MVP)
    - `SkipReason.RATO_ACTIVE`, `EvaluationRequest.ratoActive` (default false), order after `NO_ACTIVE_INTENTION` and `NOT_PROLONGED`, before the limits; `limitsAfter` unchanged; nothing persisted; the app passes the flag from `observeActive`. Review every `when` over `SkipReason`.
    - Tests (first): planner unit tests in both profiles; Kotest property (Property 29): with `ratoActive = true` the result is a Skip and limits are unchanged, also with the Demo profile; existing planner tests stay green. D32-N4 is APPROVED.
    - Status (28 Nov 2026, commits ffd3e6e and 1f23a66): DONE on the PC. `SkipReason.RATO_ACTIVE`, `EvaluationRequest.ratoActive`; order NOT_PROLONGED, NO_ACTIVE_INTENTION, RATO_ACTIVE, then the limits; Property 29 in `RatoPlannerTest`; `InvitationCoordinator` takes `ratoActive` (AppContainer reads the Rato store after the 12 h close) and a Skip for a Rato does not mark the Session evaluated; `RatoCoordinatorTest` (5 tests). No exhaustive `when` over `SkipReason` exists in the app.
    - _Requirements: 18.12, 6.7, 10.17_
  - **Phase R2 (NFC, manual start, end, History)**
  - [x] 20.6 NFC tap connected to the tap policy (R2, MVP)
    - `SpacesController` and `ArrivalRecorder` call the policy after the debounce; `EndRato` ends the Rato without an Arrival; `RecordArrival(offerRato)` records as today and sets `offerRato` in the notice state. Reads during onboarding or a registration wait never start or end a Rato.
    - Tests (first): controller tests (end by tag creates no Arrival; repeated delivery within 5 s does nothing; another Space keeps the Rato; offer only with an active Intention and no active Rato). Existing Arrival tests stay green.
    - Status (28 Nov 2026, commit c78dd7c): DONE on the PC. `ArrivalRecorder` calls the tap policy through `RatoTapPort` after the 5 s debounce: the tag of the Space where the active Rato started ends it with `ended_by = NFC` and writes no Arrival (`ArrivalResult.RatoEnded`); another Space or a manual Rato records the Arrival and keeps the Rato; `RecordedWithOffer` only with an active Intention and no active Rato. A repeat of the end touch inside the window claims nothing (`RepeatedAfterRatoEnd`). A failure of the Rato side never stops the Arrival. `RatoTapFlowTest` (22 tests) and `RatoRoomFlowTest` (8 tests on real Room). The registration wait and the onboarding never start or end a Rato. NOT VERIFIED ON DEVICE.
    - _Requirements: 18.1, 18.2, 18.10, 18.11, 18.17, 9.4_
  - [x] 20.7 Start a Rato from the Arrival offer and by hand (R2, MVP)
    - `StartRato` use cases for `NFC` (with the Arrival id and the Intention rule) and `MANUAL` (no Space); the Intention rule of D32-N12; the demo flag from the Arrival that started it (manual start: from Demo_Mode).
    - Tests (first): start from an Arrival with and without a linked Intention; manual start with one and with several Intentions; refusal when one is active; the demo flag.
    - Status (28 Nov 2026, commits c78dd7c and 979fb95): DONE on the PC. `RatoController.startFromArrival` (linked Intention, else newest active, D32-N12; Space name and Intention text copied, D32-N14; Demo flag of the Arrival) and `startManual` (one Intention starts at once, several open a bottom sheet with the Intentions in Fraunces, no Intention means no offer, D16). One active Rato (second start refused). The Arrival card keeps its text and gains two actions of the same size ("Start a stay", "Just log the arrival"), neither primary, no timer while the offer is open, closed by a choice, a newer read or leaving the screen (no Rato then). `RatoControllerTest` (22 tests), `SpacesArrivalOfferScreenTest` (9), `HomeRatoTest`. NOT VERIFIED ON DEVICE.
    - _Requirements: 18.3, 18.4, 18.5, 18.18_
  - [x] 20.8 End with the button and persistence (R2, MVP)
    - `EndRato` use case with `MANUAL`; works with NFC off; the Rato survives closing the app (source of truth in Room); the unreadable-state defensive rule of `design.md`.
    - Tests (first): end with the button, duration stored, end twice, recreate the repository (process death) and the Rato is still active.
    - Status (28 Nov 2026, commits c78dd7c and 979fb95): DONE on the PC. "End the stay" on Home and on the active-Rato screen (route `rato`, not a destination of the bar, D32-N17) ends with `MANUAL`; it needs no NFC. Duration in whole minutes (59 s saved and shown as "Less than 1 min", 60 s = 1 min, negative span = 0); 12 h exactly closes as `AUTO_CAP` and "Unfinished stay", 12 h minus 1 ms stays active; the cap is evaluated when FUGA opens, once a minute while Home or the Rato screen is visible, and before every start or end. A new controller over the same store sees the same active Rato (process death). End message about 3 s, polite live region, no button, no praise. NOT VERIFIED ON DEVICE.
    - _Requirements: 18.7, 18.9_
  - [x] 20.9 History with Rato (R2, MVP)
    - `HistoryRepository` joins `rato` to `arrival`; the Arrival row gains the duration as one more line ("Time: N min" / "Tiempo: N min"); a manual Rato is its own row in three lines (kind "Stay" / "Rato"; the Intention copy in Fraunces, not truncated; "Time: N min", "Time: Less than 1 min" or "Unfinished stay"; format approved provisionally by the owner for delivery on 29 Nov 2026, D32-N7); an active Rato is not listed; "Demo" label; one sentence per row for TalkBack; order unchanged. D32-N7 is APPROVED; an `unclosed` Rato shows "Unfinished stay".
    - Tests (first): merger and repository tests (combined row, "After an Invitation" kept, manual row, Arrival removed by retention, active not listed, order, cap); History semantics test.
    - Status (28 Nov 2026, commit 7149f31): DONE on the PC. `HistoryEntry.Arrival.rato` carries the time of the closed Rato that started from it (one row, no duplicate); `HistoryEntry.RatoEntry` is the own row of a manual Rato or of one whose Arrival was removed (Space name copy kept); an active Rato is never listed; "Unfinished stay" never shows the 12 hours; "Demo" first; one sentence per row for TalkBack; no x N. Merge order Arrival, Rato, Invitation at equal times. `HistoryRatoTest` (domain), `RoomHistoryRepositoryTest` (+11), `HistoryRatoScreenTest` (10, EN, ES, dark, 200 % font). NOT VERIFIED ON DEVICE.
    - _Requirements: 18.14, 18.15, 18.18, 10.16, 10.17_
  - [x] 20.10 R2 checkpoint (R2)
    - All tests green (`:domain` and `:app`), lint, permission list unchanged, no INTERNET, privacy check; manual 5-minute run on the reference device: Arrival, start, end by tag, end by button, History, close the app and reopen (manual, owner; not done). Decision point for the cut line.
    - Status (28 Nov 2026): PC checkpoint DONE. `:domain:test` 334 tests and `:app:testDebugUnitTest` 1000 tests, 0 failures; `assembleDebug` and `assembleRelease` build; `lintDebug` 0 errors and 11 warnings (the base); privacy check OK; the manifest and the permission list did not change and there is no INTERNET. The manual 5-minute run on the Motorola (Arrival, start, end by tag, end by button, History, close and reopen) is NOT DONE: NOT VERIFIED ON DEVICE. Early R3 content delivered in R2 by the owner's request (card offer, Home states, active-Rato screen, strings) is listed under 20.11 to 20.13; their tasks stay open for the R3 pass.
    - _Requirements: 13.3, 18.1 to 18.19_
  - **Phase R3 (screens, accessibility, EN/ES, Bosque and Mar, 200 % font, TalkBack)**
  - [x] 20.11 Arrival card with actions (R3, MVP)
    - The two actions of equal size on the existing bottom overlay; ring, haptic and live region unchanged; no time limit while shown; the 3 s card otherwise; "Just log the arrival" closes the offer. D32-N2 is APPROVED.
    - Tests (first): semantics (two actions, 48 dp, polite live region, one announcement), reduced-motion ring, no Intention in the card; manual: NFC read and TalkBack (not done).
    - Early content (R2, commit e943e52): the two actions on the existing overlay, no time limit while the offer is shown, `SpacesArrivalOfferScreenTest` (semantics, sizes, live region, no Intention, 200 % font, dark and Mar, ES). Still open for R3: reduced-motion ring check and the manual NFC and TalkBack run.
    - R3 evidence (JVM): reduced-motion ring covered by ArrivalRingTest (duration 0, never starts); SpacesArrivalOfferScreenTest adds visual order (text, start, skip), 56 dp actions, exactly one polite live region in the card, the card without an offer as one sentence with no action, order at font scale 2.0. Manual NFC and TalkBack: NOT VERIFIED ON DEVICE (docs/validation/rato-r3-device.md).
    - _Requirements: 18.1, 18.2, 17.18, 14.1 to 14.4_
  - [x] 20.12 Home with and without a Rato, and the active-Rato screen (R3, MVP)
    - `leadRank` with the active Rato first; SECONDARY tonal action "Start a Rato" (`primarioSuave`; D32-N8 changed); the intention sheet for several Intentions; route for the active-Rato screen (not a destination); "End the Rato" primary; chip for detection; time in minutes refreshed once a minute, not a live region; end message. D32-N8, N16 and N17 are APPROVED.
    - Tests (first): Home state tests (one PRIMARY action per state, tonal "Start a Rato" is not primary, outlined "Stop detection" kept), screen semantics, font scale 2.0 scrolls, time description updated for focus.
    - Early content (R2, commit 979fb95): `leadRank` with `HomeNotice.RatoActive` first, tonal "Start a stay", sheet for several Intentions, "End the stay" as the only primary, outlined "Stop detection" kept, quiet "Start detection" during a Rato, route `rato` with the Intention in Fraunces, the time in whole minutes (not a live region, current description for focus), end message. D32-N8 stays PROVISIONAL until the owner sees it on the Motorola. Still open for R3: TalkBack and font checks on the device.
    - R3 evidence (JVM): HomeRatoTest adds focus order = visual order and 48 dp targets for Home with a Rato, Home without a Rato (detection active and stopped), the Intention sheet (rows of 64 dp, order, font scale 2.0) and Home without an Intention in Spanish (no offer, the only action leads to writing one); RatoA11yTest covers the route (order Intention, since line, state, time, End; 48 dp targets and the 56 dp action in Bosque and Mar, light and dark; font scales 1.3 and 2.0; no live region anywhere in it; no animation and the time does not change by itself; a manual Rato reads with no hole) and the new RatoRouteGuard (the route closes only when the state was read and there is no Rato). Physical checks: NOT VERIFIED ON DEVICE.
    - _Requirements: 18.5, 18.6, 18.8, 18.9, 14.1 to 14.6_
  - [x] 20.13 Strings EN/ES, empty states and neutrality (R3, MVP)
    - New strings with plurals and no concatenation; Spanish "Rato"; English label "Stay" (D32-N1); "Unfinished stay" / "Rato sin cerrar"; forbidden-term check extended; parity test.
    - Tests (first): EN/ES parity, neutrality check (no "leíste", "lo lograste", "buen trabajo", "completaste", "you read", no praise), no hard-coded literals.
    - Early content (R2, commit 979fb95): Rato strings in `values/` and `values-es/` ("stay" and "Rato", "Unfinished stay" and "Rato sin cerrar"), plural for the screen-reader time, no concatenation; `RatoStringsTest` (parity, slots, neutrality with the N10 words, no "visit"/"visita", sentence case, no hard-coded text in the Rato sources). Empty states stay for R3.
    - R3 evidence (JVM): empty states reuse EmptyState (96 dp ridges glyph at 40 % primario, one action at most; EmptyStatesTest); Home without an Intention offers no Rato; a manual Rato omits the Space; the active-Rato route closes when the Rato is gone; the Rato messages (started, start failed, ended, unfinished) in EN and ES with the N10 neutrality check (RatoStringsTest, RatoA11yTest); the Spanish since lines say desde with no article (RatoTimeLineTest).
    - _Requirements: 18.20, 17.1, 17.6, 17.14_
  - [x] 20.14 Accessibility and appearance pass (R3, MVP)
    - Bosque and Mar in light and dark, font scale 1.0, 1.3 and 2.0, TalkBack announcements "Rato started" and "Rato ended, n minutes" once, 48 dp targets, no new animation.
    - Tests: semantics and Robolectric checks where possible; manual on the device (not done).
    - R3 evidence (JVM): RatoContrastTest (19 pairs the Rato screens draw, in Bosque and Mar, light and dark) next to the unchanged ContrastTest (26 pairs); RatoA11yTest (one polite live region per message, none on the time); HistoryRatoScreenTest adds Mar dark. Only Bosque and Mar exist as landscapes, so there are 4 contrast cases, not 8. The announcement the live region speaks is the message card text of N16 (for example Stay ended: 42 min at Desk). TalkBack, 200 % font on screen, rotation and the system animation scale: NOT VERIFIED ON DEVICE.
    - _Requirements: 18.21, 14.1 to 14.6, 17.18_
  - [x] 20.15 Rato checkpoint (R3)
    - Tests, lint, permission list and no INTERNET; manual 5-minute demo run including the Rato (manual, owner; not done); cut decision for the video.
    - R3 state: all automated checks green (:domain, :app, lint 0 errors and 11 warnings, assembleDebug, privacy check, permission list unchanged, no INTERNET). The manual 5-minute run and every physical check are NOT VERIFIED ON DEVICE: the list is in docs/validation/rato-r3-device.md. The cut decision for the video stays with the owner.
    - _Requirements: 13.3, 18.1 to 18.23_

- [x] 21. Branding: adaptive icon, monochrome icon and splash (D33; owner thaw of 1 Dec 2026, visual identity only; verified by eye on 1 Dec 2026; monochrome N/A)
  - Increment: symbol C (`branding/`) as the launcher icon (adaptive, with monochrome layer) and as the Android splash through `androidx.core:core-splashscreen:1.2.0`. No change of detection, NFC, Rato, Arrival, Invitation, History or limits; no change of applicationId, versions or permissions; no keystore, signing or device work in the code step. Verified by eye by the owner on the Motorola on 1 Dec 2026 (monochrome N/A).
  - [x] 21.1 Resources
    - `ic_launcher_foreground.xml` (108 dp, symbol scaled and centered inside the 66 dp safe circle), color `ic_launcher_background` `#0E1B20`, `ic_launcher_monochrome.xml`, `mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml` (no `-v26` suffix: minSdk is 29 and lint flags it as obsolete), manifest `icon` and `roundIcon`. `ic_splash_symbol.xml` and the `Theme.Fuga.Starting` theme (parent `Theme.SplashScreen`; background `#0E1B20`; animated icon; `postSplashScreenTheme` = `Theme.Fuga`); `installSplashScreen()` before `super.onCreate()`.
    - _Requirements: 14.1, 13.3_
  - [x] 21.2 JVM tests
    - Manifest declares icon and roundIcon; the adaptive icon has background, foreground and monochrome; the splash theme resolves background `#0E1B20` and `postSplashScreenTheme` to the app theme; MainActivity starts under Robolectric and ends on the app theme; pure geometry test that the transformed symbol stays inside the 66 dp circle; existing tests (top bar "FUGA") stay green.
    - _Requirements: 14.1_
  - [x] 21.3 Checkpoint (PC checks green on 1 Dec 2026: :domain 334, :app 1048, lint 0 errors and 10 warnings, assemble, privacy, aapt2; the owner's visual check: verified by eye on 1 Dec 2026, PASS, monochrome N/A: docs/validation/brand-device-check.md)
    - `:domain:test`, `:app:testDebugUnitTest`, `:app:assembleDebug`, `:app:assembleRelease`, `:app:lintDebug` (baseline 0 errors, 11 warnings, not higher), privacy check, aapt2 read-only checks (icon, permissions unchanged, no INTERNET, version 1.0.0 and code 1), `:demo-feed` unchanged, no logic file touched. Owner's visual check on the Motorola (launcher icon, themed icon, cold-start splash, transition, top bar): done by eye on 1 Dec 2026, PASS; themed (monochrome) icon N/A because the owner's launcher offers none.
    - _Requirements: 13.3, 14.1_

## Visible increments (owner order, 8 Nov 2026; execution order updated 15 Nov 2026)

The owner wants to see the app grow in visible steps on the Motorola. The letters A to H are names, not the execution order after Increment E: the execution order is stated in "Owner priority decision (15 Nov 2026)" below and in the Status cells of rows F, G and H. It takes precedence over the numeric order of the tasks for the work it covers. The increments reuse the task list: each row names the tasks (or the part of a task) delivered. A task is marked done only when all of its own text is covered; partial progress is written in the task text. Technical dependencies in the Task Dependency Graph still apply.

**Procedure for every increment:** (1) build `:app`; (2) install on the Motorola Edge 60 Fusion; (3) show the visible screen to the owner; (4) run the related tests (`:domain:test` and the `:app` unit tests of the increment); (5) update `tasks.md` (checkboxes and notes); (6) stop for the owner's review. Do not start the next increment before the owner approves.

**Rules**
- Where the real integration does not exist yet, use a fake or in-memory repository or adapter, kept behind the interfaces of the technical conventions (`AppCatalog`, `NfcSpaceManager`, repositories). A fake is a debug or test implementation and is never presented as real.
- Never simulate that `UsageEvents`, the foreground service or NFC work. Without a service the home screen shows "Detection stopped" (or "Permission missing"), never "Active". Physical NFC is read and written only from Increment F, through the real `NfcSpaceManager`; before F none is.
- Persistence the increment promises (Intentions, Observed_Apps, Spaces, settings) is real (Room and DataStore) once task 2.4 and 3.2 exist; only the missing platform integrations are faked.
- Any sample records for the History exist only in a debug build or a test, are marked as sample data, and never ship in `release` (task 11 forbids pre-loaded sample data in Demo_Mode).
- Strings are externalized from the first screen (EN default, ES), no user-visible literals in code, neutral vocabulary (Intention, Invitation, Space, Arrival).
- HOLD tasks (7.10 to 7.12, 7.5, 8.12 to 8.16, derived from PoC-4 and PoC-7): those needed by the detection chain are scheduled right after Increment F, subject to the technical dependencies; the rest follow the order below.
- Not yet: 7-day statistics (14.3), AI of any kind, widget, selective encryption (14.1, 14.2). PoC-8 (1.6) was executed on 14 November 2026 with the probe; physical NFC in FUGA starts in Increment F (real registration, tasks 9.1 and 9.2).

| Increment | Visible result on the device | Tasks (or part) | Fakes and limits | Status |
|---|---|---|---|---|
| A. Domain | `:domain` implemented and tested on the JVM | 4.1 to 4.29, 4.32 to 4.34 | Not visible. 4.30 (Property 20) and 4.31 (Property 21) stay pending | Done 8 Nov 2026 (d1c26e3, 88 tests) |
| B. `:app` structure | App opens with System, Light and Dark themes, English and Spanish, main navigation, externalized strings and accessibility basics | 2.1, 2.2, 2.3, 2.4 (empty database and DataStore), 2.5, 2.7; from task 12: 12.1, 12.2, 12.3, 12.4, 12.5 (palette and contrast test), 12.7; accessibility basics of 14.x checked later in 13.2 and 13.3 | `Clock` real; no feature screens yet; 12.6 and 12.8 follow when the strings exist | Built and device-checked (automated) 8 Nov 2026; commits and progress confirmed by the owner on 9 Nov 2026. Device re-checked 9 Nov 2026 (HEAD `1e33bab`): navigation, theme, language, 200 % font and rotation pass; TalkBack was enabled and bound, but focus movement and spoken output are NOT verified by automation and need the owner; subjective legibility needs the owner. Not fully validated until the owner's TalkBack and legibility check (sheet: `docs/validation/increment-b-device.md`, section "9 Nov 2026 re-check"). Instrumented `NavigationTest`: 2/2 passed on the device (9 Nov 2026). Follow-up: bottom-bar labels ignore font scale above 1.0 to avoid mid-word wraps at 200 % in Spanish; the owner may prefer shorter labels. Done: 2.2, 2.3, 12.5. Partial: 2.1, 12.1, 12.3, 12.4, 12.7. Not started: 2.4, 2.5, 2.7, 12.2 |
| C. Onboarding, permissions, Home | First launch, one screen per permission, permission states, Home with the "No active Intention" state and the "Detection stopped" state, and a button to set an Intention | 5.1, 5.2, 5.3, 5.4 (with a fake detection-status source), 5.6; part of 5.5 | Permission states are real (`PermissionChecker`); "Detection stopped" is shown because no service exists; the button opens increment D. 7.4, 7.10 to 7.12 stay on HOLD | Built and device-checked 8 Nov 2026 (sheet: `docs/validation/increment-c-device.md`). On 9 Nov 2026 the owner confirmed the commits and the progress from the report; Device re-checked 9 Nov 2026: full onboarding, skip, resume at the first unanswered step, real permission states, Detection stopped (never Active), No active intention, and the links to system settings: pass. Open low issue: one unexplained "restricted background" observation after `pm clear` (not reproduced). Still pending: TalkBack spoken output and onboarding at 200 % (owner); PoC-6 executed in part on 9 Nov 2026 (see 5.1). Instrumented `NavigationTest` 2/2 passed on the device. Done: 5.2, 5.6. Partial: 2.4 (DataStore only: onboarding and Theme_Mode; no Room), 2.5 (2 of 7 permissions), 5.1 (PoC-6 timings not measured), 5.3 (no Apps step; Intention create opens the placeholder), 5.4 (real detection reader with a never-written heartbeat; NoApps shown next to the detection state), 5.5 (not started). Also added in `:domain`: `DetectionStatusPolicy`, `HeartbeatStore`, Property 28 test |
| D. Intentions | Create, archive, reactivate, delete with confirmation, at most 5 active, 80 visible characters (graphemes), persisted locally | 3.2 and 3.3 (Intention entity), 3.4 (`IntentionRepository`), 6.4, 6.6 (Intention part); optional 4.30 | Real Room; the domain `IntentionValidator` is used as is | Built and JVM-tested 9 Nov 2026 without the device (owner's work PC; the phone stays disconnected). `:domain:test` had 121 tests (11 new) and `:app:testDebugUnitTest` had 55 (36 new: Room 12, controller 13, Compose 11); after D19-N1 (12 Nov 2026) they have 136 and 56. All run on Robolectric. `assembleDebug` and `assembleDebugAndroidTest` compile. **Device-validated 9 Nov 2026** (sheet: `docs/validation/increment-d-device.md`): create, empty rejected, 81 characters refused and 80 accepted, 5 active and the sixth refused, archive, reactivate refused at 5 and allowed at 4, delete cancel and confirm, persistence after a real Recents swipe: pass. 200 % list: pass (the delete dialog at 200 % was not verified). Emoji input on the device not verified (domain tests cover surrogate pairs). TalkBack spoken output pending (owner). Instrumented `NavigationTest` 2/2 passed. Done: 2.4, 4.30. Partial: 3.2, 3.3, 3.4, 3.7, 6.4 (no edit, 5.5), 6.6, 6.8. **Intention EDIT (requirement 5.5) is NOT part of the completed Increment D**; it is a pending task (6.4, sub-item "Pending: Intention edit (5.5)"). Associations: the cleaner seam runs inside the transaction; the real cleaners come with E and F. **D19-N1 closed by the owner (10 Nov 2026), implemented and JVM-tested 12 Nov 2026** (sub-item of 6.4; `decisions.md` 4.12; graphemes). The owner checked the counter on the device on 12 Nov 2026 (thumbs-up, flag and family emoji accepted at 80, 81 refused; combining accent not typed, JVM only). Checkpoint: commit `8ee7f1f` (Increments B, C, D and PoC-6, pushed to origin/main on 9 Nov 2026). Status sheet: `docs/current-status.md` |
| E. Observed apps | List of apps (simulated first), selection, per-app Threshold, optional preferred Intention | 6.1 (`FakeAppCatalog` first, real `<queries>` list afterwards), 6.2, 6.3, 3.4 (`ObservedAppRepository`), 6.6 (app part) | Simulated app list is labelled as such in debug; nothing is detected. 6.5 and PoC-9 wait for the real catalog | **Implemented, committed and pushed as 91776bd (origin/main, 14 Nov 2026); JVM-tested and walked on the device by automation (uiautomator and database reads), NOT fully validated** (sheet: `docs/validation/increment-e-device.md`). The APK uses the REAL launcher-app catalog (`<queries>`); the simulated list exists only as a test fake. DB migration 1 to 2 ran on the device and kept the existing Intention. Walk: select the own demo feed, Threshold 4 refused and 20 saved (kept after restart), preferred Intention saved, deselect, Home 'No apps' notice returns. Nothing is detected (no service). Tests at 91776bd: `:domain:test` 148 and `:app:testDebugUnitTest` 97, 0 failures. **Second device session (14 Nov 2026, APK = 91776bd plus the language fix):** Apps screen re-checked in both languages and both themes, Threshold 4 refused and 20 accepted, select and deselect, preferred Intention, persistence after force-stop, 200 % font in portrait fits; in landscape at 200 % the content area is almost gone (finding V-1, scrolling not tested); see `docs/validation/increment-e-device.md` and `docs/visual-evaluation-14nov.md`. Tests now: `:domain:test` 148 and `:app:testDebugUnitTest` 99 (two new in `LanguageChangeTest`), 0 failures, `assembleDebug` and `lintDebug` green. Not executed: TalkBack on Apps, Compose androidTest on the device, PoC-9, uninstall reconciliation. Done: 6.2, 6.3. Partial: 3.3 (1 to 2 only), 3.4 (no `SpaceRepository`), 6.1 (PoC-9 not done), 6.6 (no Space cleaner), 6.7 (Observed_App part of Property 24 passes; Space part and D22 clause with F), 6.8 (no Compose androidTest run on the device). Open: 6.5 (uninstall reconciliation, 1.9) and the Intention edit (5.5, task 6.4 sub-item, not part of D or E). Owner checks pending: TalkBack on the Apps screen (toggles, Threshold error, radio group), 200 % font and rotation there, and the F-TB-1 re-check. Gate before E: all four conditions were met (F-TB-1 fixed in code 14 Nov, owner TalkBack re-check pending). **Update 14 Nov 2026 (third session): V-1 and V-6 implemented, tested and device-checked, waiting for the owner's manual review; E is still NOT fully validated.** V-1: new `AppNavigationLayout`; below 480 dp of screen height there is no top bar and no bottom bar, and a scrollable side rail (88 dp) holds Settings and the five destinations. V-6: the selected-label pair was added to the contrast test and passes (dark 5.54, light 5.14); no color change. Language regression: `LanguageChangeTest` has 3 tests (API 36 only on the device). Test totals: `:domain` 148, `:app` 103, 0 failures. Details: `docs/validation/increment-e-device.md` (third session). Owner review list: TalkBack on Apps and the threshold error announcement, F-TB-1 on Intentions, 200 % font in landscape, rotation, navigation and main actions (including the side rail). F not started. **Update 15 Nov 2026 (accessibility checkpoint, commit cc099a9 on top of 10ed472): E validated with documented open findings (the owner approved continuing on 15 Nov 2026); this is not a claim of zero issues.** The owner finished the manual review (sections 3 to 5 of the checklist OK, three with notes). Fixed in cc099a9 and confirmed by the owner with TalkBack: F-TB-2 (name spoken once in app rows and preferred-Intention options), F-TB-3 (the row state is a `stateDescription`; an extra `announceForAccessibility` was tried and removed because the owner heard the state twice), F-TB-5 ("Umbral guardado." polite live region inside the saved app's card, keyboard hidden and focus cleared after a valid save), F-TB-7 (the counter "N de 80 caracteres" is its own text node, reachable by swiping, not a live region). Open: F-TB-9 (medium; on 15 Nov an invalid Threshold save and an Intention over 80 characters did not speak the error by itself, on cc099a9 and on the previous cc79831 APK; on 14 Nov cc79831 did speak both, so the cause is probably the TalkBack or device state of 15 Nov, not identified; to re-test on another day), and low debt F-TB-4, F-TB-6, F-TB-8 plus note 5.5. Tests: `:domain` 148, `:app` 113, 0 failures; `assembleDebug` and `lintDebug` green; privacy-check OK. Details: `docs/validation/increment-e-device.md` (section "15 Nov 2026: owner review sections 3 to 5 and accessibility checkpoint"). D2, D10, D12 and D17 stay OPEN. |
| F. Spaces | Register and delete a Space, name validation, NFC state text | 9.4, the registration UI part of 9.2, 3.4 (`SpaceRepository`) | Real NFC registration (owner instruction after 14 Nov 2026): write the opaque token, read it back, store the SHA-256 only, using only the flow validated in PoC-8 (reader mode while an NFC screen is visible plus the manifest `NDEF_DISCOVERED` filter, no foreground-dispatch override, D15-N1) and the six behaviours of requirements 9.9, 9.10, 9.13 and 9.18 to 9.23. `FakeNfcSpaceManager` behind `NfcSpaceManager` (9.1) stays for tests. The 30 s registration timeout stays `[PROVISIONAL: owner 14 Nov 2026]` (not measured). Findings are listed in 9.1 to 9.3 and 9.6. FUGA's own flow is verified on the device in F and recorded. D2, D10, D12 and D17 stay OPEN | Execution order 1 (step a). **Split into blocks (agent, 15 Nov 2026, to work by parts; see task 9):** F1 = Room Migration(2,3) with the `space` table (name, SHA-256 only, optional Intention, at most one Space per Intention, FK SET NULL), `SpaceRepository`, Space association cleaner, Property 24 Space side, NFC availability state, `NFC` permission and optional `android.hardware.nfc` feature, Spaces screen shell with the proximity-only and clonable statements and the empty state; F2 = registration with real tags (waiting state with name and Cancel, 30 s timeout PROVISIONAL, opaque token, read-back and compare in the same connection, one automatic retry, try another tag, weak-read retry, hash-only save, reader mode only); F3 = list editing (rename, change Intention, delete) and the manifest `NDEF_DISCOVERED` filter. Arrival recording belongs to step (c). F1: DONE 15 Nov 2026 (Room migration 2 to 3 verified on the device with data kept, `docs/validation/increment-f-device.md`; owner screen check OK, reported by the owner in one global statement, not per point; tests `:domain` 163, `:app` 162, 0 failures). F2: DONE 15 Nov 2026 (registration with real tags; steps 8 and 11 not reproduced on the device, covered by tests). **F3: DONE 15 Nov 2026** (Space editing, 5-Space limit check, read classification without Arrival, manifest `NDEF_DISCOVERED` filter, `launchMode` singleTask; owner results A1 to A5, B6, B7, C1 to C5 and the NFC toggle all OK after fixes F3-1 to F3-4; tests `:domain` 217, `:app` 261, 0 failures; details in `docs/validation/increment-f-device.md`, section "F3, 15 Nov 2026"). **Increment F is complete with documented open items, pending the owner's review:** a truly defective tag, a weak read at the edge of range, the lock screen, a reboot, the `EXTRA_TAG` fallback path and process death with a pending result are not verified on the device; Arrival recording, the Arrival message and the History are NOT built (step c). Next step per the owner order: step (b), the detection chain, only after the owner's review. Maximum simultaneous Spaces: 5, decided by the owner on 15 Nov 2026 (D15-N2, see 9.2) |
| G. History | Empty state, simulated records, 90-day retention, manual delete-all with confirmation | 10.1, 10.2, 10.3, 10.4, 3.5 (History repositories), 3.6 (`RetentionJob`), 10.6 | Simulated records only in debug and marked as sample; real records come with task 8 | Pending. Execution order 5 (step e): after the end-to-end validation on the Motorola |
| H. Settings | Limits, quiet hours, Pause, language, theme, privacy text, demo mode | 8.7 (limits and Pause UI over `LimitsSettings.validate` and `LimitsPolicy`), 12.3 and 12.4 (language and theme), rest of 5.5 (privacy), 11.1 to 11.4 (demo-mode settings and indicator) | Demo mode changes only stored values and the indicator; no detection runs. Limits can never be turned off | Pending. Execution order 5 (step e): after the end-to-end validation on the Motorola, together with G |

**Owner priority decision (15 Nov 2026).** The order of work after Increment E is, with no task renumbered:
1. (a) Increment F: Spaces and real NFC registration.
2. (b) Main detection chain: UsageEvents -> SessionTracker -> Threshold -> InsightEngine -> Invitation. Status 16 Nov 2026: in progress. B1 (real UsageEvents source, MonitorLoop with checkpoint, specialUse MonitorService, Home detection states, exit explanation) is DONE and verified on the device (commit 927e6f6; `docs/validation/step-b-detection-device.md`). B2 (Threshold, InsightEngine, RuleBasedInsightProvider, Invitation notification, Demo_Mode 15 s) is NEXT, not started, after the owner's review of B1.
3. (c) Integration of the Invitation with the Intention and the History record.
4. (d) End-to-end validation on the Motorola.
5. (e) Then Increment G (History screen) and Increment H (Settings).
6. (f) Finally V-2, V-3, I-4 and the visual identity pass (app icon, wordmark, brand accents).

**Order statement (15 Nov 2026): the execution order is F, then the main detection chain, then the integration of the Invitation with the Intention and the History record, then the end-to-end validation on the Motorola, then G and H, then the visual improvements (V-2, V-3, I-4, identity pass). The HOLD tasks needed by the detection chain (7.x, 8.x) are scheduled right after F, subject to the technical dependencies. G and H come after the end-to-end validation.** Secondary screens are not built before detection works. The demo must show a real prolonged session detected and a real Invitation. Out of the MVP: backend, AI, Internet, widget, advanced statistics, gamification, app search, large illustrations. V-2, V-3 and I-4 stay documented as pending visual improvements and are not implemented (`docs/visual-evaluation-14nov.md`). D2, D10, D12 and D17 stay OPEN.

**Gate before Increment E (owner rule, 9 Nov 2026).** Increment E starts only after all of these conditions are met. State on 14 Nov 2026 (updated after the TalkBack review): (a) the owner reviews TalkBack (B, C, D): **DONE 14 Nov 2026 (owner) with one finding, F-TB-1** (medium: field error messages were not announced automatically; **fixed in code 14 Nov 2026, owner TalkBack re-check pending**, see 6.4, "Announce field error messages to screen readers"; parts 1 and 2 were reported "all good" without confirmed per-element swipe navigation, except the swipe re-checks of Home and the delete dialog; details in `docs/validation/manual-review-checklist.md`); (b) the owner reviews legibility (light and dark, normal font and 200 %): **DONE 12 Nov 2026 (owner)**, parts 1 to 4 of the manual review reported "all good" and "legible at 200 %"; (c) PoC-8 (1.6) executed: **DONE 14 Nov 2026** (provisional, probe, single device, phone case on; the owner still reviews its results before Increment E, see `docs/current-status.md`); (d) D19-N1: **CLOSED** (owner decision 10 Nov 2026, implemented 12 Nov 2026, counter checked on the device by the owner on 12 Nov 2026); (e) 14 Nov 2026: D15-N1 **APPROVED** and D19-N2 **APPROVED and implemented in `:domain`** (they do not change the gate). All four conditions are now met, so Increment E may start after the commit; the TalkBack finding fix was done first (14 Nov 2026) and Increment E started the same day and was committed and pushed as 91776bd (implemented, not fully validated). Files: owner checklist `docs/validation/manual-review-checklist.md`; visual review notes (record only, no UI change) `docs/validation/visual-review-notes.md`; PoC-8 sheet (executed 14 Nov 2026, provisional) `poc/results/poc-8-nfc.md`. Status: `docs/current-status.md`.

**Device session of 9 Nov 2026 (restoration).** All original device settings were verified equal at the end: locale, theme, font scale, rotation, accessibility, permissions, battery whitelist, NFC off, lock untouched (tables in the Increment D sheet and in the PoC-6 sheet). Side effects: TalkBack was enabled and disabled once; the Android Accessibility Suite notification dialog was answered "No permitir"; the owner removed the screen lock and must set it again himself. PoC-8 (1.6) was not run; the owner chose a later session with the tags in hand.

The HOLD tasks needed by the detection chain and the real chain (tasks 7 and 8) are scheduled right after Increment F; Increments G and H follow the end-to-end validation. The Cut plan and the calendar are reviewed after the end-to-end validation.
## Cut plan

**Status: the order below is a proposal and awaits approval.** The demo chain (detection, invitation, intention, NFC Arrival, neutral record) and the Intervention_Limits are never cut. Any cut of an MVP requirement also needs a matching edit in `requirements.md`.

Cut in this order when time runs short:
1. Optional `*` tasks (property tests other than 1 to 10, 14, 25; Compose tests; UI Automator tests). Keep required tests.
2. STRETCH 14.3, the 7-day view.
3. STRETCH 14.4, the open-associated-app button.
4. STRETCH 14.1 and 14.2, selective encryption (D13 baseline plus documentation remains).
5. The "Use system language" option in 12.3 (English and Español remain selectable).
6. 15.2 beyond errors that block the flow.
7. 6.5, reconciliation of uninstalled apps.
8. 6.3, preferred Intention per app (rotation among active Intentions remains).
9. 7.5, `BootReceiver` ("detection stopped" with manual restart remains).
10. 9.4, editing Spaces (register and delete remain).
11. 9.2, several Spaces (one Space remains).
12. 7.3, adaptive polling (fixed interval).
13. 10.4 daily retention trigger (on app open only) and 10.5 local counts.
14. 8.7, configurable limits (fixed defaults plus Pause).
15. Last: the Language setting UI and Spanish resources (R17 keeps English; Spanish is the second language of D9). Theme stays light, dark, system.

Note: the `:demo-feed` app (1.1) is Demo infrastructure, not a product feature, and is not a cut candidate: it is tiny and protects the video (D24).

Never cut: tasks 4 (required tests), 8.2 to 8.5, 8.9, 9.3, 10.1 to 10.3, 12.4, 13.5, 13.6, 2.6, and the repository, documentation, video and submission tasks.

## Traceability

| Requirement | Tasks |
|---|---|
| R1 Observed apps and Threshold | 1.7, 2.5, 3.4, 3.7, 4.8, 6.1, 6.2, 6.3, 6.5, 6.6, 6.7, 6.8 |
| R2 Onboarding and permissions | 5.1, 5.2, 5.3, 5.5, 5.6, 5.7, 16.2 |
| R3 States without permission | 5.1, 5.3, 5.4, 5.6, 7.4, 7.11, 8.13, 9.1, 9.4 |
| R4 Monitoring and Sessions | 1.2, 1.3, 1.4, 1.7, 6.2, 4.3, 4.23, 4.32, 4.33, 7.1 to 7.12, 8.3, 8.8, 13.1, 13.8 |
| R5 Intentions | 3.4, 4.8, 4.29, 4.30, 6.4, 6.6, 6.8 |
| R6 InsightEngine | 4.1, 4.2, 4.5, 4.6, 4.7, 4.10, 4.13 to 4.16, 4.22, 4.24, 4.25, 12.6 |
| R7 Invitations | 1.5, 4.5, 8.1 to 8.6, 8.9, 8.10, 8.12 to 8.16, 9.5, 14.4 |
| R8 Intervention limits | 4.4, 4.16 to 4.21, 4.26, 4.31, 8.1, 8.7, 11.2, 13.9 |
| R9 Spaces and Arrival | 1.6, 3.1, 4.9, 4.28, 9.1 to 9.7, 13.4 |
| R10 History | 3.1, 3.2, 3.5, 3.6, 3.8, 3.9, 10.1 to 10.7, 14.3 |
| R11 Demo mode | 1.3, 1.7, 11.1 to 11.6, 13.9 |
| R12 Offline operation | 2.6, 13.4, 13.5, 13.6, 18.1 |
| R13 Privacy and security | 2.4 to 2.7, 5.5, 7.1, 7.9, 13.5 to 13.7, 14.1, 14.2, 16.3, 0.15 |
| R14 Accessibility | 2.3, 5.7, 6.8, 8.4, 8.5, 8.10, 9.7, 12.5, 12.8, 13.2, 13.3, 19.2 to 19.8, 19.13 to 19.16 |
| R15 Platform compatibility | 1.4, 2.1, 2.5, 5.1, 5.3, 7.2, 7.7, 15.5, 0.18 |
| R16 InsightProvider, AI outside MVP | 2.6, 4.6, 8.3, 8.9, 16.5 |
| R17 Localization and appearance | 2.3, 3.5, 4.5, 4.27, 12.1 to 12.9, 15.1, 19.1 to 19.13 |

Tasks justified without a requirement: 0.1 to 0.19 (repository and hackathon compliance), 16.1, 16.6, 16.7, 16.8 (documentation), 17.x (video), 18.2 to 18.5 (submission and bonuses), 1.1 (PoC enabling and `:demo-feed`, video compliance).

## Not to build

AI of any kind (`LocalAiInsightProvider`, `RemoteAiInsightProvider`, D21), backend, accounts, sync, widgets, launcher, blocking of apps, grayscale mode, step counting, QR, gamification (streaks, points, badges), statistics beyond the D20 STRETCH view, accessibility services, overlays, `fullScreenIntent`, `INTERNET` in the main build, export or import of data, automatic cloud backup, SQLCipher for the whole database, Portuguese and French.

FUTURE (documented, not built): LocalAiInsightProvider (if the device is compatible), RemoteAiInsightProvider (separate online opt-in build with `INTERNET`), smart pattern summaries, first-action suggestions, tone adaptation, learning of explicit preferences, discreet widget, focus mode, social or group experiences, wearables integration. PoC-11 (local AI research) is optional and not scheduled.

## Notes

- Tasks marked `*` are optional. Do not implement them when running the mandatory tasks.
- Execution order differs from numbering in two places: 14 (STRETCH) runs before 13 and 15 because it must finish before the 26 November freeze, and 0.16, 0.17 and 0.18 run later than their position (after 2.5, and in the 2 to 3 December window). Within task 0, the first commit (0.8), the repository (0.10), the remote (0.11) and the push (0.12) are done; the pending checks 0.13, 0.14, 0.15 and 0.19 can run now. The owner keeps the repository private until 0.17.
- Properties 15, 17, 18, 22, 23 and 24 are placed in the increment where the component they test exists (7, 3, 3, 11, 10, 6). Properties 1 to 10, 14, 25, 26, 27 and 28 are required (Property 28 in 7.10); the rest are optional. Properties 26 and 27 are required because they protect the SessionTracker input handling (cursor-boundary deduplication and batch-before-Threshold), where an error would create false or missed detections.
- Property 25 and R17 had no task in the earlier plan; both now have tasks.
- Deduplication coverage: tasks 4.32 and 4.33 and the property tests (Properties 26 and 27) cover deduplication. Repeated events at the cursor boundary are removed, and legitimate events with the same timestamp but a different type, package or class are kept. These tasks are not cut.
- Contradictions found in the source documents: the earlier plan assigned the 500 ms and 2 s measurements to PoC-10, which now only holds the manufacturer checklist (moved to PoC-2 and PoC-7); R16 is labeled MVP while 16.7 to 16.10 are FUTURE; `design.md` names `TemplateCatalog` where this plan adds a `TemplateSource` interface behind it (to be aligned in the design); `poc-plan.md` still describes the PoC project as disposable while `:demo-feed` is kept (see 1.1).
- Interpretation recorded: "Later" is a fixed 60-minute Pause; the 15 to 240 minute range applies to Person-chosen Pauses.
- Open assumptions: the hook scripts live in `.kiro/hooks/scripts/`; the `domain-tests` hook needs a top-level `domain/` directory; `privacy-check` scans every `src/main`, including `:demo-feed`, which must stay free of `INTERNET`, URLs and secrets (a future online variant lives in `src/online`, excluded by path); the remote is https://github.com/camilo-atb/FUGA.git (private; connected and pushed on 7 November, verified with `git ls-remote`) and `gh` is optional and not installed; dates are estimates.
- Decision gates are listed as tasks only to stop progress without approval.
- Dependency graph (14 Nov 2026): 1.6 (PoC-8) was done and removed from the waves; the wave ids were renumbered to stay contiguous (0 to 68). Earlier (8 Nov 2026): completed tasks (1.4, 1.5 and the done 4.x tasks) are removed from the waves, as were 0.1 to 0.8 and 1.1 to 1.3 before; the empty waves were dropped and the wave ids renumbered to stay contiguous. New tasks 7.10 to 7.12 and 8.12 to 8.16 are placed after the tasks whose files they extend (7.2, 7.3, 8.2, 8.3). 7.4 moved one wave later because it consumes 7.10 to 7.12. The graph keeps technical order; the owner order of the visible increments is a separate overlay.

## Task Dependency Graph

```json
{
  "waves": [
    { "id": 0, "tasks": ["0.9", "0.13", "0.14", "0.15", "0.19"] },
    { "id": 1, "tasks": ["1.7"] },
    { "id": 2, "tasks": ["1.8"] },
    { "id": 3, "tasks": ["2.1"] },
    { "id": 4, "tasks": ["2.2", "2.3", "2.4", "2.5"] },
    { "id": 5, "tasks": ["0.16", "2.6", "2.7"] },
    { "id": 6, "tasks": ["3.1"] },
    { "id": 7, "tasks": ["3.2"] },
    { "id": 8, "tasks": ["3.3", "3.4"] },
    { "id": 9, "tasks": ["3.5", "3.6"] },
    { "id": 10, "tasks": ["3.7", "3.8", "3.9"] },
    { "id": 11, "tasks": ["4.30", "4.31"] },
    { "id": 12, "tasks": ["5.1", "5.2"] },
    { "id": 13, "tasks": ["5.3"] },
    { "id": 14, "tasks": ["5.4"] },
    { "id": 15, "tasks": ["5.5"] },
    { "id": 16, "tasks": ["5.6", "5.7"] },
    { "id": 17, "tasks": ["6.1", "6.4"] },
    { "id": 18, "tasks": ["6.2"] },
    { "id": 19, "tasks": ["6.3", "6.5"] },
    { "id": 20, "tasks": ["6.6", "6.7", "6.8"] },
    { "id": 21, "tasks": ["7.1", "7.2"] },
    { "id": 22, "tasks": ["7.3"] },
    { "id": 23, "tasks": ["7.5", "7.6", "7.7", "7.10", "7.11", "7.12"] },
    { "id": 24, "tasks": ["7.4", "7.8", "7.9"] },
    { "id": 25, "tasks": ["8.1"] },
    { "id": 26, "tasks": ["8.2"] },
    { "id": 27, "tasks": ["8.3", "8.12"] },
    { "id": 28, "tasks": ["8.4", "8.5", "8.13"] },
    { "id": 29, "tasks": ["8.6", "8.7", "8.16"] },
    { "id": 30, "tasks": ["8.8", "8.14"] },
    { "id": 31, "tasks": ["8.9", "8.10", "8.15"] },
    { "id": 32, "tasks": ["9.1"] },
    { "id": 33, "tasks": ["9.2"] },
    { "id": 34, "tasks": ["9.3"] },
    { "id": 35, "tasks": ["9.4"] },
    { "id": 36, "tasks": ["9.5"] },
    { "id": 37, "tasks": ["9.6", "9.7"] },
    { "id": 38, "tasks": ["10.1"] },
    { "id": 39, "tasks": ["10.2", "10.5"] },
    { "id": 40, "tasks": ["10.3", "10.4"] },
    { "id": 41, "tasks": ["10.6", "10.7"] },
    { "id": 42, "tasks": ["11.1"] },
    { "id": 43, "tasks": ["11.2", "11.3"] },
    { "id": 44, "tasks": ["11.4"] },
    { "id": 45, "tasks": ["11.5", "11.6"] },
    { "id": 46, "tasks": ["12.1"] },
    { "id": 47, "tasks": ["12.2", "12.3", "12.4", "12.5"] },
    { "id": 48, "tasks": ["12.6", "12.7", "12.8", "12.9"] },
    { "id": 49, "tasks": ["14.1", "14.3", "14.4"] },
    { "id": 50, "tasks": ["14.2"] },
    { "id": 51, "tasks": ["13.1", "13.2", "13.3", "13.4", "13.5", "13.6", "13.7", "13.8"] },
    { "id": 52, "tasks": ["13.9"] },
    { "id": 53, "tasks": ["15.1", "15.2", "15.3"] },
    { "id": 54, "tasks": ["15.4"] },
    { "id": 55, "tasks": ["15.5"] },
    { "id": 56, "tasks": ["16.1", "16.2", "16.3", "16.4", "16.5", "16.6", "16.7"] },
    { "id": 57, "tasks": ["17.1"] },
    { "id": 58, "tasks": ["17.2"] },
    { "id": 59, "tasks": ["17.3"] },
    { "id": 60, "tasks": ["17.4"] },
    { "id": 61, "tasks": ["17.5"] },
    { "id": 62, "tasks": ["16.8"] },
    { "id": 63, "tasks": ["18.1"] },
    { "id": 64, "tasks": ["0.17"] },
    { "id": 65, "tasks": ["0.18"] },
    { "id": 66, "tasks": ["18.2", "18.3"] },
    { "id": 67, "tasks": ["18.4"] },
    { "id": 68, "tasks": ["18.5"] },
    { "id": 69, "tasks": ["19.1", "19.2"] },
    { "id": 70, "tasks": ["19.3"] },
    { "id": 71, "tasks": ["19.4", "19.5"] },
    { "id": 72, "tasks": ["19.6", "19.7"] },
    { "id": 73, "tasks": ["19.8"] },
    { "id": 74, "tasks": ["19.9"] },
    { "id": 75, "tasks": ["19.10", "19.11", "19.12"] },
    { "id": 76, "tasks": ["19.13", "19.14", "19.15", "19.16", "19.17"] },
    { "id": 77, "tasks": ["19.18"] },
    { "id": 78, "tasks": ["19.19", "19.20", "19.21"] },
    { "id": 79, "tasks": ["20.1", "20.2"] },
    { "id": 80, "tasks": ["20.3"] },
    { "id": 81, "tasks": ["20.4", "20.5"] },
    { "id": 82, "tasks": ["20.6", "20.7", "20.8"] },
    { "id": 83, "tasks": ["20.9"] },
    { "id": 84, "tasks": ["20.10"] },
    { "id": 85, "tasks": ["20.11", "20.12", "20.13"] },
    { "id": 86, "tasks": ["20.14"] },
    { "id": 87, "tasks": ["20.15"] }
  ]
}
```
