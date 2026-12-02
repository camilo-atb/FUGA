# FUGA Decision Log

## 1. Header

**Purpose.** This document details every decision D1 to D33, which `requirements.md` summarizes in its "Decisions" table: rationale, evidence needed, impact if the evidence does not support it, and affected requirements. It does not repeat requirement text; it refers to requirements by ID. It also records the design decisions DD1 to DD7 of `design.md`, which are provisionally approved (device-dependent parts conditioned on PoC evidence). DD4 is now approved by the owner in its amended form (9 November 2026).

**Date:** 7 November 2026 (Saturday). Updated 8 November 2026 with the provisional PoC-4 and PoC-7 evidence.

**Sources:** `requirements.md`, `design.md`, `tasks.md`, `poc-plan.md`, `product-brief.md`, `docs/verified-rules.md` (verified summary of the official rules) and `fuga-evaluacion-estrategica.md`. PoC-1 and PoC-2 were run on 7 November 2026, and PoC-4 and PoC-7 on 8 November 2026. Their results are PROVISIONAL (source: `poc/results/poc-1-usage-events.md`, `poc/results/poc-2-latency.md`, `poc/results/poc-4-service-survival.md` and `poc/results/poc-7-notifications.md`, Motorola Edge 60 Fusion, API 36, single device). They are recorded in subsections 4.2, 4.4 and 4.5 and do not close any decision. PoC-8 was executed on 14 November 2026 with a disposable probe (provisional, single device, phone case on; `poc/results/poc-8-nfc.md`; recorded in subsection 4.13, nothing closed). The other PoCs have not been executed (see `poc-plan.md`), so no other evidence in this document comes from tests on the device.

**Legend of statuses:**

| Status | Meaning |
|---|---|
| Closed | Decided. Changed only with new evidence and explicit approval. |
| Provisionally approved | Approved by the owner as recommended. Device-dependent parts stay conditioned on PoC evidence and are reconfirmed at the decision gate. |
| Initial hypothesis | A starting position whose final value depends on a PoC. |
| Initial targets, to be validated | Concrete values chosen by the owner as targets. They are not measured facts. The decision is not closed until the named PoCs validate or adjust them. |
| Proposed | A reasoned recommendation awaiting approval and, where noted, evidence. Requirements use it as a provisional baseline. |
| Open | Not decided. Affected requirements carry `[PENDING: Dxx]`. |

**Rule.** An open decision is never closed without evidence or explicit approval from the product owner. A proposed decision does not become closed by inertia. This document records approvals; it does not close decisions by itself.

**Conventions.** "R" followed by a number is a Requirement of `requirements.md` (for example, R8 is Requirement 8). "X.Y" is an acceptance criterion. Labels MVP, STRETCH, FUTURE and Demo infrastructure are defined in section 3.

### 1.1 Verified facts (no longer open)

These replace the former assumptions A1 (official rules unverified) and A5 (eligibility and prior work unconfirmed). They are not pending items any more.

| Fact | Detail |
|---|---|
| Official rules read | https://kiroween.devpost.com/rules, summarized in `docs/verified-rules.md`. Rules may change, so they are re-read before submitting. |
| Residence | The responsible person lives in Colombia. Colombia is not in the list of excluded regions of Kiroween 2026. |
| Prior work | No repository or commits existed before 30 October 2026. The documented work started after the Submission Period began (30 October 2026, 9:00 AM PT). |
| Team | Solo participant (team of 1). Already registered in the hackathon. Kiro credits already requested. |
| Deadline | 4 December 2026, 2:00 PM PT (PST in December). Submission Period starts 30 October 2026, 9:00 AM PT. No extensions and no late entries. |
| Not pursued | Student Project, Startup Project, Ghost of Kiroween Past and Best Kiro Crew App bonuses. |
| Pursued | Bonus Blog, Social Blitz, Best Demo, strong Kiro usage evidence, downloadable APK, public documented repository. |
| Delivery requirements | Public GitHub repository with a detectable OSI open-source license; `/.kiro` at the repository root and NOT in `.gitignore`; functional app; public YouTube demo video under 3 minutes showing the project on the device, without third-party trademarks or copyrighted music; all materials in English or with an English translation; write-up of how Kiro was used (only what is actually used); maximum 3 people per team. |

### 1.2 Repository

**Remote.** The owner created the GitHub repository at https://github.com/camilo-atb/FUGA.git. It is currently PRIVATE, to avoid copying, and the owner makes it public before delivery.

**Name.** The name `fuga-android` was requested, but the repository that exists is named `FUGA`. The display name of the project is FUGA. Renaming to `fuga-android` is optional: GitHub Settings > rename, then `git remote set-url origin <new-url>`.

**Project identity.**
- Display name: FUGA.
- Tagline: "Return to what matters."
- Description: "FUGA is a privacy-first Android app that detects prolonged use of selected apps and offers a voluntary transition back to a personal intention—entirely on-device, with optional NFC spaces and no backend."

**On disk (7 November 2026).**
- A local Git repository (branch `main`).
- `LICENSE`: unmodified Apache-2.0 text (11,358 bytes) at the repository root (D23).
- `.gitignore`: does not ignore `.kiro` (`git check-ignore -v .kiro` prints nothing).
- `README.md`: English, states the spec phase and that there is no code.
- `docs/verified-rules.md` is the consolidated reference for the official rules. The owner's raw paste of the rules (`reglas.txt`) was deleted and must never return.
- Git `user.name` and `user.email` are configured globally.

**Order and status of the Git steps.** The first commit does not wait for 8 November. It is made on 7 November 2026 with the real date; dates are never altered. The order is: local repository first, commit, then connect the remote and push, then make the repository public before delivery.

| Step | Status |
|---|---|
| 0.4 to 0.7 (local repository, license, `.gitignore`, README) | Done |
| 0.8 First commit | Done on 7 November 2026 (made by the assistant once the documents were ready) |
| 0.9 GitHub CLI | No longer needed, because the remote exists. Optional for the Release and visibility steps |
| 0.10 Private GitHub repository | Done (created by the owner) |
| 0.11 Connect the remote: `git remote add origin https://github.com/camilo-atb/FUGA.git` | Done on 7 November 2026 (verified with `git ls-remote`) |
| 0.12 Push: `git push -u origin main` | Done on 7 November 2026 (verified with `git ls-remote`) |

**Remaining checks and steps.**
- Verify that GitHub detects the Apache-2.0 license.
- Verify that `.kiro` is tracked: `git ls-files .kiro` lists files and `git check-ignore -v .kiro` prints nothing.
- Verify that no secrets are committed.
- Set the GitHub About description and the tagline, and put the tagline at the top of the README (task in `tasks.md`).
- Make the repository public before delivery.
- Create a GitHub Release with the APK.

### 1.3 PoC environment (observed on 7 November 2026)

These facts were observed on the development machine. They are observed, not guaranteed, and may change. The same facts are in `poc-plan.md`, section "PoC environment".

| Item | Observed |
|---|---|
| Android Studio | Installed at `C:\Program Files\Android\Android Studio`, product-info version AI-261.23567.138.2611.15646644. Bundled JBR: OpenJDK 21.0.10 at `...\jbr` |
| Android SDK | `%LOCALAPPDATA%\Android\Sdk` with platforms android-34, android-35, android-36 and android-36.1; build-tools 35.0.0, 36.0.0, 36.1.0 and 37.0.0; cmdline-tools, emulator, ndk, cmake and platform-tools (adb 37.0.0) |
| PATH and variables | `java` is not on PATH. `JAVA_HOME` and `ANDROID_HOME` are not set. `adb` is not on PATH (use the SDK platform-tools path). The hook script `run-domain-tests.ps1` falls back to Android Studio's JBR when `JAVA_HOME` is unset |
| Device | `adb devices` lists no device at this time. The Motorola Edge 60 Fusion still needs USB debugging enabled and the computer authorized |
| NFC tags | Not inventoried yet |
| Gradle | No Gradle project exists yet. The wrapper is generated by task 1.1 |

**Update, 8 November 2026.** The device is connected and authorized (serial number not recorded here). A Gradle project exists (AGP 9.1.1, Gradle 9.3.1; see `docs/build-environment.md`). The NFC tags arrive on 9 November 2026. The 7 November observations above are kept as historical.

**Owner actions (as of 7 November; the first is now done).**
1. Enable USB debugging on the Motorola Edge 60 Fusion and authorize the computer.
2. Inventory the NFC tags in hand (record type and capacity).

---

## 2. Decision table

| ID | Decision | Status | Label | Rationale | Evidence needed | Impact if evidence fails | Affected requirements |
|---|---|---|---|---|---|---|---|
| D1 | Kotlin native + Jetpack Compose, Android only (with Room/SQLite and DataStore where enough) | Closed | MVP | NFC, foreground service, `UsageEvents`, notifications and special permissions are native APIs. A cross-platform bridge adds risk and no value. | None. | No expected impact. Reopen only if a requirement needs another platform. | 14, 15 |
| D2 | Formal definition of "prolonged session". **Initial targets, to be validated:** a Session is continuous use of the same Observed_App; default normal Threshold 15 minutes; configurable range 5 to 120 minutes; interruption tolerance 30 seconds (leaving the app and returning within 30 s does not end the Session); screen off ends the Session (no tolerance applies to screen off); Demo_Mode Threshold 15 seconds. Demo values stay separate from normal values: the Demo value is outside the normal 5 to 120 minute range on purpose and is valid only in Demo_Mode. | Initial targets, to be validated | MVP | Gives the numeric values of R1, R4 and R11 a concrete starting point. They are targets, not measured facts. They depend on which events the system delivers and on the viable polling frequency. | PoC-1 (events, screen off, calls, app switches) and PoC-2 (latency at several intervals, including whether a polling interval compatible with the 15-second Demo Threshold exists). The decision is not closed until both PoCs validate or adjust the targets. Provisional PoC-1 and PoC-2 evidence (7 Nov 2026) is in subsection 4.2; D2 stays Open for the owner's approval at the 11 November gate and still depends on PoC-3 and PoC-4. | If PoC-1 shows that `queryEvents` cannot reconstruct Sessions reliably, this is a **blocking product risk**: switch to coarser detection (accumulated foreground time per app in a time window), accept lower precision, and reframe the demo so it does not depend on minute-level precision. If PoC-2 shows that no polling interval is well below 15 seconds at acceptable cost, raise the Demo Threshold. If PoC-1 or PoC-2 invalidate the 30-second tolerance or the screen-off rule, those values are revised with the owner's approval. | 1.6, 1.7, 4, 11, CL1 to CL3 |
| D3 | No overlay, accessibility service or `fullScreenIntent`; the intervention is a notification | Closed | MVP | Consistent with low intrusion and user control (RN1, RN3). Background activity launch restrictions already prevent a screen over arbitrary apps (V6). | None. | No impact. The Invitation lives in the shade even without heads-up (see D17). | 7.14, RN3, 13.3 |
| D4 | Removed: no steps or QR verification | Closed | Out of scope | NFC records proximity, not activity (RN7). Removes the `ACTIVITY_RECOGNITION` and `CAMERA` permissions. | None. | No impact. Any future verification would need a new decision. | 13.3 |
| D5 | Hackathon category: Frankenstein, with the thesis in subsection 4.1 | Closed | MVP | The product stitches together a potentially invasive digital signal, a human intention, a physical object and a private local architecture. See subsection 4.1. | None for the choice. Re-read the official rules before submitting. | If the rules changed and the category no longer fits, choose another or rewrite the justification; the product does not change. | Introduction |
| D6 | Distribution by APK (GitHub Release) | Closed | MVP | The project is a hackathon deliverable; the demo APK is published as a GitHub Release. Google Play policies do not apply now. | None. | If it were ever published on Google Play: review `specialUse` (V2, V4) and `QUERY_ALL_PACKAGES` (V5). | Introduction |
| D7 | minSdk 29 (API 29+) is the target. It is physically validated only on API 36, through the Motorola Edge 60 Fusion (Android 16). Other versions are untested (accepted risk). If real incompatibilities appear, evaluate raising minSdk to 33. FUGA never claims full API 29 compatibility without a specific test. | Proposed | MVP | Widens reach at no obvious cost. The tracker design relies on `ACTIVITY_RESUMED` and `ACTIVITY_PAUSED`, available from API 29. | Physical validation on API 36 (Motorola). Optional: an emulator or device with API 29 to 33, which would be the specific test needed before claiming compatibility there. | Raise minSdk to 33 (where `POST_NOTIFICATIONS` is already a runtime permission) only on real incompatibilities, and document it. | 15.1, 15.2 |
| D8 | Reference device: Motorola Edge 60 Fusion, Android 16, NFC available | Closed | MVP | It is the only available device and the demo device. | None. PoC folds device behavior into the other PoCs. | No impact on the decision. Manufacturer settings go into a demo-device setup guide. | 15.6, PoC |
| D9 | Language and appearance. Main app language: English. Second language: Español. Systems set to other languages fall back to English. The Person can change the language in Settings with three options: "Use system language" (default), English and Español. Portuguese and French are FUTURE. All strings are externalized from the start. Brand palette: originally the owner's portfolio palette (D25), SUPERSEDED on 28 Nov 2026 by the Bosque palette and the four landscapes (D26, D28); no free color picker. Theme modes: System (default), Light and Dark. Contrast and accessibility respected. Main spec documents, steering, specs and delivery documentation are in English. | Closed | MVP | The rules require English or an English translation of all materials. Externalized strings make the second language cheap. A fixed brand palette keeps contrast verifiable. | Technical verification in the localization task of how the locale is applied. Contrast check of the palette in light and dark modes (R14.3, see D26). | If a palette use fails contrast, adjust the token, not the rule. | All; 14.3; Settings |
| D10 | Foreground service of type `specialUse`, kept as a provisional option until PoC-4. FUGA does not promise automatic survival if the manufacturer terminates the service. The "Detection stopped" state is the fallback. | Proposed (provisional; PoC-4 evidence recorded in 4.4; OPEN) | MVP | No standard type describes usage detection. V1 and V2 indicate `specialUse` needs a permission and an explanation property, with no runtime prerequisites. | PoC-4 (manifest accepted, survival with screen off, Doze, with and without battery exemption). Provisional PoC-4 evidence (8 Nov 2026, cable connected) is in 4.4. Still needed: PoC-3 unplugged, PoC-5 reboot and owner approval. | If it does not survive: continuous detection is not promised, "detection stopped" is shown (4.12), and the demo is done with the exemption and a charged device. | 4.1, 15.3 |
| D11 | `<queries>` instead of `QUERY_ALL_PACKAGES` for app listing; escalate to `QUERY_ALL_PACKAGES` only if it fails (APK distribution allows it) | Proposed | MVP | V5: `QUERY_ALL_PACKAGES` needs Google Play approval and the documentation recommends `<queries>` first. Not a blocking PoC. | PoC-9 during implementation (apps with launcher listed, missing apps, delay after uninstall). | If `<queries>` is insufficient: escalate to `QUERY_ALL_PACKAGES` (acceptable under D6) and update 13.3. | 1.1, 13.3 |
| D12 | The battery exemption is voluntary. It improves reliability but is not mandatory. It is explained before it is requested, and FUGA keeps working if the Person declines. Direct request with fallback to the battery optimization settings list. | Proposed | MVP | Improves service reliability without forcing the person. | Confirmation with PoC-4 data (effect on the Motorola). Provisional PoC-4 evidence (8 Nov 2026) is in 4.4. Still needed: PoC-3 and the `isBackgroundRestricted()` check. PoC-6 (direct dialog vs settings list) is verified in onboarding. Status: OPEN. | If the direct dialog does not work, use the settings list. If the exemption does not change survival, remove the warning of 3.3 or soften its tone. | 3.3 |
| D13 | Data protection. MVP: Android private storage, backup exclusion, SHA-256 of NFC tokens, no Intentions or Space names in logs. STRETCH (priority): selective encryption of Intention text and Space names with Android Keystore. SQLCipher for the whole database is outside the MVP. | Closed | MVP + STRETCH | Free-text Intentions are more sensitive than a package name. The MVP baseline protects against backup leakage and casual access. Field encryption protects mainly against a compromised device or a debuggable build (H8) and has product value as a privacy improvement. | MVP: manifest inspection (H7). STRETCH: Keystore test and a check of the encryption library currently recommended by the documentation. | If encryption is not reached, the public documentation states that Room/SQLite does not encrypt by itself and that Intentions are potentially sensitive (13.11, 13.12). | 5.8, 10.2, 13.1, 13.4, 13.7, 13.11, 13.12 |
| D14 | History retention of 90 days, with manual delete-all always available | Closed | MVP | Limits the volume of sensitive data and needs no long statistics. | None. | No impact. | 10.6, 10.7, 10.8 |
| D15 | Store the SHA-256 of the NFC token, not the token in clear; documented that it does not prevent tag cloning | Closed | MVP | Reduces the usefulness of a database copy. NFC is not a security mechanism (RN7, CL5). | None. PoC-8 checks that the 128-bit token fits the available tags. Provisional PoC-8 evidence (14 Nov 2026, probe, not FUGA; see 4.13): the 45-byte message fits the 492 bytes reported by the tags in hand; the probe stored only hashes and logged no token or id. The status stays Closed. D15-N1 (reader mode only, no foreground dispatch) APPROVED by the owner on 14 Nov 2026, see 4.13. | If the token does not fit a tag, shorten it only with approval (9.2 requires at least 128 bits). | 9.1, 13.1, 13.10 |
| D16 | No active Intention means no Invitation. FUGA generates no invitation; the home screen explains that an Intention must be created to enable the personal experience; there is no generic catalog imposed by FUGA; a person is not interrupted without a reason they chose. This removes the "neutral threshold notice" variant everywhere. | Closed | MVP | Without an Intention there is nothing to return to. A generic catalog would put the "why" back in FUGA, which the product removed along with missions. | None. | No impact. | 6.7, 7.15, CL10; design `NoIntentionPolicy`, template `umbral_sin_intencion` |
| D17 | Notification discretion. **29 Nov 2026: option B approved by the owner and implemented (HIGH importance, no sound, no vibration, new channel `invitations_v2` with migration; verified by eye by the owner on the Motorola on 29 Nov 2026; D17 CLOSED by the owner after that visual check, 4.5).** Earlier hypothesis (the final value depends on PoC-7): default-importance channel, no sound, no vibration, no reliance on heads-up; the Invitation stays in the shade; the person can change the channel in Android settings. The service notification uses minimum importance and neutral text. | Closed (option B verified by eye on 29 Nov 2026; see 4.5) | MVP | Heads-up depends on the channel, Do Not Disturb and the manufacturer (H10). The final value is decided by comparing, not assuming. | PoC-7 (importance levels, heads-up over a social app, Do Not Disturb, notifications disabled, expiry). Provisional PoC-7 evidence (8 Nov 2026) is in 4.5. Still needed: lock screen and manual tap checks, owner approval. | If heads-up does not appear, the Invitation lives in the shade and D17 is fixed with that evidence; the demo must not depend on heads-up. | 4.1, 7.1, 7.2, 7.13 |
| D18 | Intervention limits. Approved values: maximum 3 invitations per day; quiet hours 22:00 to 08:00; "Later" activates a 60-minute pause; "Not now" counts as a Rejection; an ignored invitation counts as a Rejection; three consecutive Rejections block new invitations until the next local day; "Not delivered" is NOT a Rejection; the Rejection counter resets at the start of the next local day (and when an Intention is chosen). Demo mode may use a separate profile, always visible and clearly marked, never disabling limits. | Closed | MVP | Limits protect against fatigue (RN10). Structure and values approved by the owner. | None for the values. The expiry time of the "ignored" response comes from PoC-7 (D17). The ranges of configurable values are in subsection 4.6.1. | Values are adjusted without changing the structure. What is not negotiable is that limits cannot be turned off (RN10, 8.10). | 7.9, 8, 11.7 |
| D19 | An Intention has a maximum of 80 characters; at most 5 active Intentions; at most 3 options shown at once; one optional preferred Intention per observed app | Closed | MVP | 80 characters fit in a 160-character notification with the template (7.3). Five allow rotation. Three options keep the options screen manageable. | None. PoC-7 checks truncation on the Motorola. D19-N1 (what a "character" is) was CLOSED by the owner on 10 November 2026: visible characters = Unicode extended grapheme clusters, see section 4.12; the value 80 does not change. D19-N2 (Space name counting unit) was CLOSED (approved) by the owner on 14 November 2026: Space name = 50 visible characters, extended grapheme clusters, see section 4.12. | If text does not fit the notification, it is truncated with "…" (7.3). | 5.1 to 5.4, 5.12, 5.13, 7.3, 7.6, 1.8 |
| D20 | 7-day descriptive view. Out of the MVP (STRETCH): not built before the core is complete and stable. If built: limited to observed apps, aggregated data, descriptive language, no psychological claims, no claim that FUGA improved attention. | Closed | STRETCH | `requirements.md` leaves it out because of three conflicts with privacy (see 4.8). | If built: PoC-1 on data depth (H11) and review of 10.13, 13.5 and 13.6. | No impact on the core. The demo omits the statistics scene. | 10.13 |
| D21 | AI is a documented future extension, not in the MVP | Closed | FUTURE | An external call needs `INTERNET` and contradicts RN5, 12.2 and 12.4. See section 5. | None to keep it out. PoC-11 is research only. | No impact on the MVP. | 16 |
| D22 | Optional ObservedApp → preferred Intention; optional Space → Intention; rotation across active Intentions when there is no preference; no associations to archived Intentions | Closed | MVP | Allows choosing the Intention per app and linking a place. Keeps the model minimal: an Intention has at most one Space. | None. | If problems appear, remove 1.8, 1.10, 6.4 and 7.8; 9.3 remains valid for Spaces. | 1.8, 1.10, 6.4, 6.5, 7.8, 9.3 |
| D23 | Open-source license: Apache-2.0. The unmodified `LICENSE` exists at the repository root. The delivery tasks document it: README license section, Release notes, and license detectable in the GitHub About section. | Closed | MVP | The rules require a detectable OSI open-source license in the public repository. Apache-2.0 is OSI approved and includes a patent grant. | Check on GitHub, after the repository exists, that the license is detected. | If GitHub does not detect the license, fix the file format; do not submit without detection. | Introduction; repository tasks |
| D24 | Observed app shown in the PoCs and in the demo video: an own, minimal, neutral app in a separate APK module `:demo-feed` (one simple screen with scrollable content). It is demo infrastructure, not a product feature and not a STRETCH feature. No third-party marks (no Instagram, YouTube, Chrome or other third-party apps) appear in the video. `:demo-feed` never affects the main app manifest. It is built early, with the PoC base project (task 1.1), so the PoCs and the video use the same observed app. | Closed | Demo infrastructure | The video rules forbid third-party trademarks without permission. A neutral self-made app removes the risk and gives the PoCs and the video the same observed app. | Check that the recording shows no third-party branding (including notification text and the app list). | No expected impact. If the module slips, a system app without branding is the fallback and the scene is reframed. | 15.x (video), Introduction |
| D25 | **[SUPERSEDED by D26, 28 Nov 2026; kept as history]** Base palette from the owner's portfolio: primary blue `#1773CF`; secondary purple `#9333EA`; success green `#10B981`; dark background `#0F172A`; light background `#F8FAFC`; dark text/slate `#1E293B`; deep accent `#312E81`. No free color picker in the MVP. Contrast rule: normal text 4.5:1, large text and graphics 3:1, verified in light and dark modes; green is mainly a status/accent, not normal text on the light background. Derived accessible variants APPROVED: green text on light `#047857`; blue text on dark `#60A5FA`; purple text on dark `#C084FC`. They are used only where needed for contrast (see 4.11). | **SUPERSEDED by D26 on 28 Nov 2026** (was: Closed). History only; its values are no longer an active authority | MVP | A fixed palette keeps contrast verifiable and supports D9 and R14.3. | The WCAG contrast unit test is the final authority over the ratios in 4.11. | A token that fails is replaced by a derived variant; the base palette is not changed. | 14.3; Settings; theme |
| D26 | Bosque palette and color roles. The Bosque palette REPLACES D25 formally. 15 color roles (`fondo`, `superficie`, `superficieElevada`, `contorno`, `contornoCampo`, `texto`, `textoSuave`, `primario`, `sobrePrimario`, `primarioSuave`, `sobrePrimarioSuave`, `intencion`, `intencionContenedor`, `sobreIntencionContenedor`, `error`) with explicit values per landscape and mode (D28). Green (`primario`) is the color of actions and active state; violet (`intencion`) is reserved for Intention-linked content only; `error` only for destructive confirmations and real errors. New role `contornoCampo` for the 1 dp border of text fields; `contorno` is for decorative dividers and the History line. The navigation indicator pill is decorative: the selected state is carried by the filled icon, the icon in `primario` and the label. Contrast policy: 4.5:1 for text, 3:1 for graphics and borders, recomputed for every landscape and mode; the `ContrastTest` over the pair list of `design.md` is authoritative. | Approved by the owner, 28 Nov 2026 (supersedes D25) | MVP | Identity "El claro", calm, green = action and state, violet reserved for the Person's Intention; contrast recomputed with a script (26 pairs x 8 combinations, all pass). | `ContrastTest` and theme tests in the first P0 code commit (task 19.2); contrast by eye and Accessibility Scanner on the device (manual). | A failing token is adjusted in that landscape and mode; the rule is not relaxed. | 14.3, 17.8, 17.10, 17.15 |
| D27 | Typography. Figtree is the voice of the app (titles, buttons, labels, body; variable `wght` or static 400, 500 and 600). Fraunces, a STATIC instance (weight 400, SOFT 100, WONK 0, one opsz, Latin subset including Spanish glyphs), is the voice of the Person: only Intentions and Space names the Person wrote. Both fonts are packaged locally in `res/font` under SIL OFL 1.1 with the license notices shipped; no downloadable fonts; no new dependency. | Approved by the owner, 28 Nov 2026 | MVP | Text written by the Person is serif; text said by the app is sans. A static Fraunces does not depend on Compose applying custom axes on the phone; local packaging respects "no INTERNET" (R12). | Task 19.1: glyph check (n with tilde, accents, u with diaeresis, inverted marks) and APK size recorded; license files present (manual and unit test). | If a glyph is missing, the subset is regenerated; no fallback to downloadable fonts. | 17.16, 12.2, 14.4 |
| D28 | Landscapes. A landscape is an appearance option SEPARATE from Theme mode. Theme = System / Light / Dark. Landscape = Bosque / Mar / Páramo / Atardecer; Bosque is the default. The combination is persisted locally (DataStore key `landscape`), applied live without relaunch, and does not affect detection, NFC, Invitations, Arrivals or History logic. No free color picker. Material You dynamic color is NOT built. Complete token tables for the four landscapes are in `design.md`. | Approved by the owner, 28 Nov 2026 | MVP (Bosque, P0); P1 (Mar, Páramo, Atardecer, selector) | Gives identity variation without a free picker and keeps contrast verifiable. | Tasks 19.9 to 19.13 (tests for persistence, invalid value, live change; `ContrastTest` for each landscape). | A landscape that fails contrast is not shipped; Bosque stays. | 17.8, 17.9, 17.15 |
| D29 | Weekly reflection. Classified STRETCH, phase P2. Off by default, local, optional, computed on demand from the last 7 days of Arrivals; no scores, streaks, percentages, comparisons or judgments; never claims FUGA improved attention. NOT built now. Distinct from the 7-day view of D20. | Approved by the owner, 28 Nov 2026 (classification only; not built) | STRETCH | Allows one descriptive sentence without turning FUGA into a dashboard. | If built: review of 10.13, 13.5, 13.6 and R10.20 (no persisted aggregates); Demo records not counted with real ones. | Not built; no impact on the core. | 10.21, 10.22 |
| D30 | Navigation. FUGA keeps five destinations (Home, Intentions, Watched or Observed apps, Spaces, History); Apps is NOT moved to Settings. A 4-destination change is P2, only after the hackathon delivery and only if a usability test shows it does not harm setup or the demo. | Approved by the owner, 28 Nov 2026 | MVP | The five-destination bar is already built and verified; moving Apps risks the setup and the demo. | Usability test before any change (post-delivery). | No change. | 14.1 |
| D31 | Visual implementation phases. P0 = Bosque light and dark; Figtree and Fraunces; the Claro on Home; Intention as protagonist; chips and surfaces; action hierarchy; empty states; Arrival with ring, haptic and accessible announcement; main icons. P1 = Mar, Páramo and Atardecer; landscape selector; app search; onboarding improvements; History refinement; remaining own icons. P2 = optional weekly reflection; advanced History grouping; the 4-destination change (post-delivery only). | Approved by the owner, 28 Nov 2026 | MVP / P1 / P2 | The owner's final order. The core chain (detection, Invitation, Arrival, History) is never sacrificed for design. | Tasks 19.x; a manual 5-minute run of the demo on the reference device at the end of each phase (not done). | Cut line of `.kiro/steering/visual-design.md`, section 16. | 14.1 to 14.6, 17.8 to 17.18 |
| D32 | Rato MVP scope. A Rato is time the Person chooses to spend at a Space or with an Intention. IN: Arrival offers "Start a Rato" and "Just log the arrival" (neither mandatory); start by Arrival or by hand from Home; active Rato; end with a button or with the same NFC tag; stored start, end, duration, Intention and Space ids and name copies; one active Rato (DAO transaction); Invitations suspended while a Rato is active; 12-hour automatic close (`unclosed`); time in whole minutes; History shows the duration without duplicating the Arrival. OUT (Rato v2 / FUTURE, not built): 3-hour reminder, notes, hide the time, chronometer notification, weekly phrase, statistics, pause, change of Space during a Rato, advanced recovery after a restart, categories, goals, streaks, gamification. Phases R1 (domain, Room, one-Rato rule), R2 (NFC integration, manual start, end by tag and button, History), R3 (screens, accessibility, EN/ES, Bosque and Mar, 200 % font, TalkBack). Local only: no INTERNET, no backend, no AI, no new permission. The 17 points D32-N1 to D32-N17 were APPROVED on 28 Nov 2026 (4.15; N8 and N9 changed from the recommendation). | Approved by the owner, 28 Nov 2026 (scope and D32-N1 to D32-N17) | MVP (v2 items FUTURE) | Continues the chain Arrival, then time at the Space, without becoming a task manager or a judge: no goals, no streaks, time only. Reuses the Arrival, History and planner code. | Tasks 20.1 to 20.15; a manual 5-minute demo run on the reference device after R2 and after R3 (not done). Time risk: about 14 to 18 hours against about 4 working days; cut line in `docs/rato-reconciliation.md`, section g. | If time runs out, R3 polish is cut first, then the combined History row, then the intention sheet; the core chain is never sacrificed; if R2 is not through its checkpoint on 2 Dec, the Rato is left out of the delivery and the video. | 18, 9.4, 9.17, 10.14 to 10.17, 14.1 to 14.6, 6.7, 17 |
| D33 | Visual identity: symbol C, adaptive icon and splash. The approved mark is option C (circle / return) in `branding/fuga-symbol.svg` and `branding/fuga-symbol-mono.svg`. Adaptive icon background `#0E1B20`, symbol `#8ED1AA`, light dot `#BBA9F0`; monochrome layer for Android 13+. Splash: option B, `androidx.core:core-splashscreen:1.2.0` (approved dependency, an exception to "no new dependencies"); `windowSplashScreenBackground` `#0E1B20` in light and dark; animated icon = symbol C; `postSplashScreenTheme` = the app theme; `installSplashScreen()` before `super.onCreate()`; no separate SplashActivity, no wordmark in the splash, no full-screen image, no custom animation, no `setKeepOnScreenCondition`. The top-bar wordmark stays the text "FUGA" in Figtree 600 (no wordmark SVG). The violet `#BBA9F0` in the logo's light dot is a brand decision of the owner: an exception to "violet only for Intention" (`visual-design.md` 3.1), limited to the symbol. No change of applicationId or versions. `assets/brand/fuga-mark-concept.png` is not used. | Approved by the owner, 1 Dec 2026; verified and approved by eye by the owner on the Motorola on 1 Dec 2026 (monochrome icon N/A) | MVP | Identity for the delivery. The splash option A (no new dependency on Android 10 to 11) written in `branding/fuga-brand-spec.md` is superseded by option B. | Task 21; JVM resource tests; the owner's visual check on the Motorola (done by eye on 1 Dec 2026, PASS; monochrome N/A). | If the owner rejects the look, only resources change; no logic is involved. | 14.1 to 14.6, 13.3 |

---

## 3. Scope labels

Applied to every document. MVP = mandatory for the deliverable product. STRETCH = valuable, implemented only if the core is stable. FUTURE = documented, outside this delivery. Demo infrastructure = supporting material for the PoCs and the demo video; it is not a product feature, it is not part of the main app and it never affects the main manifest. Valuable ideas are not deleted just because they are not MVP.

| Label | Content |
|---|---|
| **MVP** | Observed apps with per-app Threshold; onboarding and permissions; Intentions (free text, maximum 80 characters, maximum 5 active); foreground service session reconstruction; local InsightEngine and RuleBasedInsightProvider; invitation by notification and options screen (maximum 3 options); intervention limits; Spaces and Arrival via NFC; neutral History with 90-day retention; Demo mode; offline operation; privacy baseline (private storage, backup exclusion, SHA-256 tokens, no sensitive logs); localization (English main, Spanish second, fallback to English) with externalized strings and a Settings language option (Use system language by default, English, Español); theme System (default), Light and Dark with the brand palette (D25) and accessible contrast; InsightProvider abstraction (RuleBased only). |
| **STRETCH** | Selective encryption of Intention text and Space names with Android Keystore (priority STRETCH, D13); 7-day descriptive view (D20); "open associated app" button after accepting an Intention. |
| **Demo infrastructure** | The own minimal neutral `:demo-feed` app (separate APK module, one screen with scrollable content), used as the observed app in the PoCs and in the demo video (D24). Built early with the PoC base project (task 1.1). Not a product feature. |
| **FUTURE** | LocalAiInsightProvider (if the device is compatible); RemoteAiInsightProvider (separate online opt-in build variant with `INTERNET`); smart pattern summaries; first-action suggestions; tone adaptation; learning of explicit preferences; discreet widget; focus mode; social or group experiences; wearables integration; Portuguese and French. |
| Out of scope (not planned) | Backend, accounts, sync, launcher, app blocking, grayscale mode, step counting, QR, gamification, streaks, advanced statistics, machine learning, complex automatic recommendations, accessibility services, overlays, `fullScreenIntent`, SQLCipher for the whole database. |

---

## 4. Decision details

Subsections exist for decision D5 (the Frankenstein thesis), for the decisions that are still open, proposed or awaiting a PoC, and for decisions closed in this round that need more detail (D18, D23, D24, D25 [superseded], D26 to D31). Other closed decisions are fully described in the table.

### 4.1 D5: category Frankenstein (Closed)

**Decision.** FUGA is submitted in the Frankenstein category. The official rules describe the category as a chimera of technologies in a single app, seemingly incompatible elements (see `docs/verified-rules.md`). Stage One is pass/fail on whether the project reasonably fits the theme and uses Kiro. This document does not claim any judging criterion beyond the verified rules.

#### Frankenstein thesis

FUGA stitches together a potentially invasive digital signal, a human intention, a physical object and a private local architecture.

**Central tension.** Measure behavior without creating centralized surveillance; intervene without blocking; connect a digital moment with a physical transition; offer personalization without a backend; use future intelligence without letting a model decide about the person.

**Elements and roles.**

| # | Element | Role |
|---|---|---|
| 1 | Android `UsageEvents` | The digital signal of the automatic moment. |
| 2 | Local InsightEngine | Deterministic. Decides when an invitation may exist. Applies all limits. Uses no AI. |
| 3 | Intentions | Give personal meaning. Defined by the person. No subtasks, dates or completion checkboxes. |
| 4 | NFC | Connects the digital space with the physical world. Registers proximity. Does not prove activity or fulfilment. |
| 5 | Privacy | No backend; no accounts; no `INTERNET` permission in the main build; no raw usage events persisted; SHA-256 of NFC tokens; backup exclusion; selective encryption of Intentions and Space names (STRETCH, priority). |

**Why the combination.** `UsageEvents` alone is a surveillance and statistics signal. NFC alone is a trigger without meaning. Intentions alone are a to-do list. A rules engine alone has no reason to act. Together they make a private, bounded, person-chosen nudge with a physical anchor. The architecture itself (no network, deterministic engine, limits first) is part of the product promise.

**Impact if the rules change.** If a later reading of the official rules shows the category no longer fits, a different category is chosen or the justification is rewritten. The product does not change.

### 4.2 D2: definition of a prolonged session (Initial targets, to be validated)

**Initial targets.** These are targets, not measured facts. The decision is not closed until PoC-1 and PoC-2 validate or adjust them.

| Element | Initial target |
|---|---|
| Session | Continuous use of the same Observed_App |
| Default normal Threshold | 15 minutes |
| Configurable range | 5 to 120 minutes |
| Interruption tolerance | 30 seconds. Leaving the app and returning within 30 seconds does not end the Session |
| Screen off | Ends the Session. No tolerance applies to screen off |
| Demo_Mode Threshold | 15 seconds |

**Screen-off option chosen.** "Screen off ends the Session". This replaces the earlier options (A: screen off enters tolerance like any exit; B: screen off freezes the Session; C: ignore screen state), which are no longer under consideration.

**Demo values.** Demo values stay separate from normal values. The 15-second Demo Threshold is outside the normal 5 to 120 minute range on purpose and is valid only in Demo_Mode.

**Risk: 15-second Demo Threshold against the polling interval.** Detecting a 15-second Threshold needs a polling interval well below 15 seconds. PoC-2 decides whether such an interval exists at acceptable latency and battery cost (PoC-3 repeats the cost measurement). Fallback: raise the Demo Threshold.

**Impact if PoC-1 or PoC-2 fail.**
- PoC-1 fails (Sessions cannot be reconstructed reliably): blocking product risk. Fall back to coarse detection by accumulated foreground time per window and reframe the demo. The 30-second tolerance and the screen-off rule would then be revised.
- PoC-2 fails (no suitable polling interval): raise the Demo Threshold, and the default Threshold if latency makes "during the session" not credible. Explain the latency in the demo.

Values are injected as parameters (`[PENDING: D2]` in the requirements). The owner approves changes to the targets after the PoCs (section 9).

#### Evidence so far (provisional, PoC-1 and PoC-2, 7 Nov 2026)

**Status of this block.** D2 stays Open (status "Initial targets, to be validated"). Every value below is PROVISIONAL. Source: PoC-1 and PoC-2 on the Motorola Edge 60 Fusion, API 36, single device, single OS build (`poc/results/poc-1-usage-events.md`, `poc/results/poc-2-latency.md`). Nothing here is approved by the owner.

**Session definition (provisional).** A Session is continuous foreground use of the same Observed_App.
- A leave longer than the tolerance of 30 s (provisional) ends the Session at the leave timestamp.
- Screen off ends the Session at the screen-off timestamp.
- Duration is computed from event timestamps only (event to event), never from poll time, so the polling interval does not change it.

**Edge rule for exactly 30 000 ms.** Gap = timestamp of the return `ACTIVITY_RESUMED` minus the timestamp of the leave event (`ACTIVITY_PAUSED`, or `ACTIVITY_STOPPED` or the `ACTIVITY_RESUMED` of another package that marked the leave). A gap <= 30 000 ms continues the Session; a gap > 30 000 ms ends it. Exactly 30 000 ms was NOT measured on the device: observed gaps were 28.3 s (continued) and 30.2 s (split). The rule is a deterministic definition, tested by JVM unit tests with injected timestamps.

**Provisional values.**

| Parameter | Normal mode | Demo_Mode |
|---|---|---|
| Threshold | 15 min | 15 s |
| Polling interval | 10 s | 1 s |
| Interruption tolerance | 30 s | 30 s |

**Supporting numbers (PoC-2).**

| Measurement | Result |
|---|---|
| Demo polling 1 s, max detection latency | 977 ms (n=10) |
| Polling 2 s, max latency | 1 793 ms |
| Polling 5 s, max latency | 4 679 ms |
| Normal polling 10 s, max latency at a 15 s Threshold | 9 747 ms |
| Normal polling 10 s, max latency at a 60 s surrogate | 5 292 ms (n=5) |
| One real 15-minute run (5 s interval, n=1) | detected 4 091 ms late |
| Intervals of 30 s and 60 s | incompatible with the 15 s Demo Threshold |

**What still depends on other PoCs.**
- PoC-3 (battery cost of polling): the 10 s normal interval, the 1 s Demo interval and DD6 (adaptive polling) cannot be confirmed without it. All runs were on AC at about 80 %.
- PoC-4 (foreground service survival, Doze, App Standby): detection while the screen is off or the app is in the background, and D10 and D12, depend on it. Doze was ACTIVE during the PoC-1 and PoC-2 runs.

**Limitations (explicit).**
- No real incoming call was measured (adb cannot simulate one; the dialer UI was only a partial proxy).
- No screen lock was tested (the owner removed it), so `KEYGUARD_*` events were not delivered and not measured.
- Battery was not measured without the charger (all runs on AC at about 80 %).
- The real 15-minute run has n=1.
- Screen off longer than 90 s was not measured.
- A wall-clock jump during a Session was not measured.
- One probe-own notification event was missing in repetition 5 of both reader-restart series and is not explained.
- Single device, single OS build.
- Retention of about 9.6 days is device-specific; no longer history is promised.
- Room History write and provider call (500 ms targets) were not measured (not built).
- Heads-up timing belongs to PoC-7.

**Gate action, 11 November 2026 (task 1.7).** The owner reviews this block and either validates the D2 targets or adjusts them to the evidence. D2 is not closed at that gate unless the owner approves explicitly; PoC-3 and PoC-4 dependencies are recorded as open if their results are not yet available.

#### D2 evidence note, B2 device check (20 Nov 2026). D2 stays OPEN.

In the built app (commit ee1dd85) on the reference device, Demo_Mode with the 15 s Threshold and 1 s polling published two Invitations 635 ms and 351 ms after the Threshold instant (two samples, one device; `published_at_ms` minus session start plus 15 s). A third Invitation was a catch-up case (the Session was already long when detection was started) and is not a latency. These samples agree with the PoC-2 range for 1 s polling (maximum 977 ms, n=10). Not measured in B2: normal mode (10 s polling, the app's minutes as Threshold), battery cost, tolerance returns with an Invitation. Related finding B2-H1 (Sessions that began before detection was started are evaluated at start) is listed in section 9.4. Nothing is approved by this note. Source: `docs/validation/step-b-detection-device.md`.

#### Proposed sub-decisions and notes under D2 (Proposed, NOT approved)

These are tracker design notes derived from the provisional evidence. They carry no new decision ID, are subject to the same gate, and are not closed.

| Note | Proposal | Evidence | Open point |
|---|---|---|---|
| D2-N1 SessionTracker event set | Use `ACTIVITY_RESUMED` and `ACTIVITY_PAUSED` of the Observed_App; `ACTIVITY_STOPPED` of the Observed_App to detect forced closes; `ACTIVITY_RESUMED` of any other package to detect app switches; `SCREEN_NON_INTERACTIVE` to end the Session; `SCREEN_INTERACTIVE` only as a signal that the next `ACTIVITY_RESUMED` of the Observed_App opens a new Session (it does not open one by itself). Ignore `STANDBY_BUCKET_CHANGED`, `NOTIFICATION_*`, `FOREGROUND_SERVICE_*`, `USER_INTERACTION` and `KEYGUARD_*`. Notification shade and quick settings produce no leave event. Never assume the launched package equals the package named in the event. | Force-stop produced STOPPED but no PAUSED in 5/5 runs; without STOPPED the Session stayed open about 40 s until screen off. A system Settings launch produced events from a different system package. | `KEYGUARD_*` not delivered and not measured (no lock on the test device). |
| D2-N2 Deduplication key and boundary-only rule | Key: (timeStamp, eventType, packageName, className). Keep a set of keys only for events whose timestamp equals the persisted cursor timestamp (the overlap boundary) and clear it when the cursor advances. Do not drop events elsewhere merely for sharing a timestamp. Two events with the same timestamp but different type, package or class are both kept. | `queryEvents(from, to)` is inclusive of `from`, so the event at the cursor timestamp is returned again after every resume: exactly 1 boundary duplicate per resume in 10/10 restarts. PoC-1 used the shorter key (timestamp, type, package) and found no collisions, but collisions were not specifically tested. | `className` adds safety and must be validated by unit tests. Residual risk: two truly identical events (same key) in the same millisecond would be merged. This is judged harmless for Session decisions and is to be covered by a property test. |
| D2-N3 Cursor persistence per tick | Persist the cursor on every tick. | The cursor survived `am force-stop` (5/5 process-kill runs). | Depends on PoC-4 for behavior when the OS kills the service. |
| D2-N4 Batch processing order | Process ALL events of the batch before checking the Threshold in the same tick. | 0 false detections in 15 race repetitions. | None recorded. |
| D2-N5 Monotonic scheduling | Schedule ticks with the monotonic clock (`SystemClock.elapsedRealtime`), not the wall clock. Event timestamps remain wall-clock values. | Event timestamps are in the wall-clock domain; a wall-clock jump during a Session was not measured. | Wall-clock jump behavior is a listed limitation. |
| D2-N6 Retention caveat | The system retained about 9.6 days of events on this device. No history longer than that is promised, and FUGA does not rely on `UsageEvents` for the 90-day History (D14), which FUGA stores itself without raw events. | Oldest event returned 229.85 h old; nothing older than 10 days. | Single device and single moment; other devices not measured. |

### 4.3 D7: minSdk (Proposed)

**Recommendation.** minSdk 29 stays as the target. It is physically validated only on API 36, through the Motorola Edge 60 Fusion with Android 16. Other versions are untested and that risk is accepted and documented. If real incompatibilities appear, evaluate raising minSdk to API 33. Full API 29 compatibility is never claimed without a specific test (an emulator or device with API 29). The owner decides any raise (section 9).

### 4.4 D10, D11, D12: service type, app listing and battery exemption (Proposed)

- **D10.** `specialUse` is a provisional option. PoC-4 (a critical PoC) was executed with provisional results, but D10 stays open until PoC-3 unplugged, PoC-5 and owner approval. FUGA does not promise automatic survival if the manufacturer terminates the service. Fallback: no promise of continuous detection; "Detection stopped" state; demo with exemption and charged device.
- **D11.** `<queries>` first. This is verified during implementation (PoC-9, non-blocking), with the documented fallback `QUERY_ALL_PACKAGES`. Not in the owner's approval list because the fallback is already approved by D6.
- **D12.** The exemption is voluntary. It improves reliability but is not mandatory, it is explained before it is requested, and FUGA keeps working if the Person declines. Direct request with fallback to the settings list. To be confirmed with PoC-4 data; PoC-6 is verified in onboarding (section 9).

#### D10 Evidence so far (provisional, 8 Nov 2026)

**Status.** D10 stays OPEN. Source: PoC-4 (`poc/results/poc-4-service-survival.md`), probe on the Motorola Edge 60 Fusion, Android 16 (API 36), single device. Nothing here is approved by the owner.

**Provisional proposal.**
- Keep `specialUse` as the service type.
- Start the service only from the visible app or from a notification action. Background starts were refused with `ForegroundServiceStartNotAllowedException`.
- No promise of automatic restart after force-stop. Detection resumes only when the Person opens FUGA.
- Keep the "Detection stopped" state (4.12), based on the age of a heartbeat written by the service, not on the result of `startForeground()`.
- Use `START_STICKY` without promising a recovery time. Restarts after `kill -9` took 1.4, 4.5 and 16.5 s (16.6 s in one run) and about 65 s after a crash (n=3, growing backoff).
- No `specialUse` time limit was observed in the measured runs (longest window 2 123 s, about 35 min). The official documentation lists limits only for `dataSync`, `mediaProcessing` and `shortService` (inferred, not verified here), so a defensive `onTimeout` is kept.
- The boot receiver must be idempotent: `BOOT_COMPLETED` was delivered without a reboot (cause not verified), and a start from boot may be refused.
- Read the last process exit reason (`ApplicationExitInfo`) to explain a stop where possible.

**Limitations.**
- Every run had the USB cable connected (CPU never suspended). Unplugged consumption and multi-hour Doze are not measured.
- PoC-5 (reboot) was not executed; reboot resume is not promised.
- Power saving on and the lock screen were not measured.
- Under the "Restricted" background setting (`RUN_ANY_IN_BACKGROUND` not `allow`) the running service stopped about 1 minute after the change and restarts from the background were refused.
- Under that restriction `startForeground()` was refused by the system without an exception in the app (silent failure).
- Single device, n = 1 to 3 per case.

#### D10 evidence note, 16 Nov 2026 (B1, provisional)

**Status.** D10 stays OPEN. FUGA's own specialUse service (B1, commit 927e6f6) was observed on the reference device (Motorola Edge 60 Fusion, Android 16), always with the USB cable connected: it survived removal from Recents (heartbeat continued every about 10 s); it stopped on a force stop from the system settings and did not come back by itself; it was stopped by the system about 50 s after the Restricted background setting was applied; and it did not resume after a reboot (no BootReceiver in B1). Single device, one run per case. Unplugged battery and long Doze (PoC-3) and PoC-5 resume are still not covered. Details: docs/validation/step-b-detection-device.md.

**Needed to close D10.**
- PoC-3 with the phone unplugged, including multi-hour Doze.
- PoC-5 (reboot and `BOOT_COMPLETED` behavior).
- Owner approval.

#### D12 Evidence so far (provisional, 8 Nov 2026)

**Status.** D12 stays OPEN. Source: PoC-4, same conditions as D10. Nothing here is approved by the owner.

**Provisional proposal.**
- The battery exemption stays voluntary. It is explained before it is requested and never blocks use. It was not needed in the measured scenarios (the service survived with and without it, with the cable connected).
- Distinguish battery optimization at its default setting (compatible with detection in the measured runs) from the explicit "Restricted" background setting (stopped detection).
- Detect the restriction with `ActivityManager.isBackgroundRestricted()` (API inferred from documentation, not yet tested) and explain it in neutral words with a path to Settings.

**Limitations.**
- No unplugged measurement, so the benefit of the exemption for a phone in a pocket is unknown.
- That the Settings "Restricted" option equals `RUN_ANY_IN_BACKGROUND` not `allow` is inferred, not verified on the Settings screen.
- The exemption and the restriction were not tested together.
- `isBackgroundRestricted()` has not been tested.
- Single device.

#### D12 evidence note, 16 Nov 2026 (B1, provisional)

**Status.** D12 stays OPEN. Same conditions as the D10 note of the same date (cable connected, single device). isBackgroundRestricted() reported the system state correctly in FUGA's own app (first device check outside the probe): Restricted after the setting was applied (the service was stopped by the system about 50 s later) and not Restricted after it was turned back on. Finding B1-H1: before the test FUGA reported Restricted while the app battery screen showed Allow background usage ON (system backgroundRestricted=true, app-op RUN_ANY_IN_BACKGROUND read default); the owner switched the toggle off and on, the app-op became llow and the report cleared. Cause not known (hypothesis: an inconsistent saved state on this device; a similar unexplained observation was recorded in Increment C). The benefit of the battery exemption when unplugged is still unmeasured.

**Needed to close D12.**
- PoC-3 (effect of the exemption on unplugged consumption and survival).
- The `isBackgroundRestricted()` check on the device.
- Owner approval.

#### Procedural lesson from PoC-4

When a PoC changes an app-op or a similar system setting, the harness restores the ORIGINAL value, not a generic one. The `RUN_ANY_IN_BACKGROUND` original was `allow`; a restore to `default` left the app restricted on this device, so the E3 redo baseline and several start-path runs ran under restriction and G was repeated under `allow`. Rule: read and record the original value before changing it, restore exactly that value (in a `finally` block), and verify it afterwards. Whether `default` and `ignore` behave differently could not be separated with this data.

### 4.5 D17: notification discretion (Initial hypothesis)

**Options.**
- (a) Default importance, no sound, no vibration, no reliance on heads-up (current hypothesis).
- (b) Low importance (shade only).
- (c) High importance with heads-up (conflicts with low intrusion).

**Recommendation.** (a) as the starting position; the final value depends on PoC-7 (critical). The earlier version of this document recommended (b) as the starting hypothesis; this round replaces it with (a). If PoC-7 shows that (a) behaves like an alerting notification on the Motorola, fall back to (b). 7.2 and 7.13 already state that FUGA does not force the channel and does not require heads-up. The final value depends on PoC-7.

#### D17 Evidence so far (provisional, 8 Nov 2026)

**Status.** D17 stays OPEN (status "Initial hypothesis"). Source: PoC-7 (`poc/results/poc-7-notifications.md`), probe on the Motorola Edge 60 Fusion, Android 16 (API 36), single device, AC powered, no screen lock. Nothing here is approved by the owner.

**Provisional proposal.**
- Invitation channel at DEFAULT importance, `setSound(null)`, `enableVibration(false)`. The hypothesis was confirmed on this device: main (Alerting) section of the shade, heads-up 0 of 7, no sound, vibration or light flagged, and the notification stayed until acted on (longest unattended presence 35.6 min). LOW is the fallback (Silent group, less visible).
- Never rely on heads-up. It appeared only at HIGH (7 of 7 with the screen on) or when the Person enabled banners for the channel. It is suppressed by Do Not Disturb and by screen off.
- Detect "not delivered" before posting with `areNotificationsEnabled()` and the channel importance. `notify()` is silently dropped. On API 36 the app-level toggle also revokes `POST_NOTIFICATIONS`.
- "Ignored": `setTimeoutAfter` plus a delete intent. It fired within 0.1 s for 15 s, 60 s, 10 min and 30 min, also with the process killed (15 s case) and under Do Not Disturb. A swipe fires the same delete intent; both count as "ignored". The expiry value stays a product choice within D18.
- Force-stop removes notifications without a callback, so FUGA reconciles open Invitations with `getActiveNotifications()` when the service starts, and ignores notification ids it did not post (an auto-group summary with id 0 appeared with 3 or more active; cause not verified).
- FUGA truncates the body to 160 characters itself (the platform never cuts the text) and uses `BigTextStyle`, with the Intention early in the body (the collapsed view shows about 40 characters).
- The 2 s targets for publication and options screen are kept. Measured: system enqueue median 5 ms (max 10), visible in `dumpsys` at most 152 ms, tap to options screen 87 to 191 ms (warm process).
- The persistent service notification uses minimum importance.

**Limitations.**
- Lock screen visibility not measured (no screen lock on the device).
- Real sound and vibration not listened to; inferred from system flags.
- Visual shade under Do Not Disturb, cold start, reboot, app update and battery saver not measured.
- Real finger taps on the notification actions need a manual check; many injected taps were not taken by SystemUI.
- Choosing "Default" in the system channel settings re-enables the default sound (one unintended sound played during the test); the demo setup guide should say so.
- Expiry beyond 30 min and during deep Doze not measured.
- Single device and ROM; another ROM or update may treat DEFAULT differently.

**Needed to close D17.**
- Lock screen check (with a screen lock set) and manual tap checks of the actions.
- Owner approval of the value.

#### D17 evidence note, B2 device check (20 Nov 2026). D17 stays OPEN.

The built Invitation channel uses DEFAULT importance with no sound and no vibration. For three Invitations the owner reported no sound or vibration. The notifications were read by the owner in the shade (title, body, three actions); heads-up was not relied on and was not verified. Not verified: lock screen, Do Not Disturb, the position of the Intention in the collapsed view (the rotation Template puts it at about character 66, see section 9.4). Needed to close D17 is unchanged: lock screen check and owner approval. Source: `docs/validation/step-b-detection-device.md`.

#### D17 evidence note, guided manual round (29 Nov 2026). D17 stays OPEN.

On the Motorola Edge 60 Fusion (Android 16, build `cde8c1b`), with the Invitation channel at DEFAULT importance, no sound and no vibration, the Invitation does not pop up on screen (no heads-up) and stays in the notification shade. The owner observed that the person does not notice it unless the shade is pulled down. Single device. Options for the owner, NOT decided: **A** keep DEFAULT; **B** HIGH importance with no sound and no vibration (silent heads-up; needs a NEW channel because Android does not change the importance of an existing channel), recommended by the agent; **C** HIGH importance with one short vibration. Nothing is approved and the channel is not changed. Source: `docs/validation/final-device-round.md` (guided manual round).

#### D17 update, option B approved and implemented (29 Nov 2026). D17 stays OPEN.

The owner approved option B on 29 Nov 2026: HIGH importance, no sound, no vibration, no lights, in a NEW channel invitations_v2 (Android never raises the importance of an existing channel). The notification keeps setOnlyAlertOnce(true), the same id per Invitation, no ullScreenIntent, no overlay, no ongoing flag, no setBypassDnd, and gets the recommendation category (never reminder, which can pass Do Not Disturb) and setPriority(HIGH) for builder coherence. Text, actions, templates, the InsightEngine and the limits (one Invitation per Session) did not change. **Channel migration (one time, idempotent):** old channel blocked gives a new one created blocked; old channel changed by hand (importance, sound or vibration) gives a new one with the same settings; old channel untouched or missing gives HIGH. The old channel is NOT deleted (its settings were carried over; deleting would also lose what the Person set there): it stays unused and its label becomes Invitations (old) / Invitaciones (antiguo). **Question for the owner:** delete the old channel after a few builds so it does not stay as an orphan in Android settings? FUGA does not do it without approval. **D17 stays OPEN until the owner sees on the phone that the Invitation peeks in for a few seconds without sound or vibration, does not repeat in the same Session, and respects Do Not Disturb (NOT VERIFIED ON DEVICE).** Tests: JVM (Robolectric) tests of the channel, the migration and the notification. Source: docs/validation/final-device-round.md (section "Correcciones del 29 nov 2026").

**Device evidence, 29 Nov 2026 (PC and dumpsys; NOT VERIFIED ON DEVICE by eye).** After installing over the existing build: invitations_v2 importance 4, no sound, no vibration, no lights; invitations still present (importance 3), not deleted. With POST_NOTIFICATIONS revoked and granted again (same flags) the app did not crash and Home showed the notifications notice. The peek-in, the one-per-Session behavior and Do Not Disturb are BLOCKED for the owner (steps in inal-device-round.md). D17 stays OPEN.

**Related, same date.** F4 (light-theme disc): corrected with primario at 40 % / 18 %, VERIFIED by eye by the owner on 29 Nov 2026 (disc visible in light, stronger active than stopped, calm; dark unchanged). Language-change flicker: reproduced exactly by the owner (only from "System language" to a concrete language), cause NOT established with evidence, no code change; see `docs/validation/final-device-round.md`.

#### D17 closure, visual verification by the owner (29 Nov 2026). D17 CLOSED.

The closing condition recorded for option B was that the owner sees on the phone that the Invitation peeks in for a few seconds without sound or vibration, does not repeat in the same Session, and respects Do Not Disturb. On 29 Nov 2026 the owner reported on the Motorola Edge 60 Fusion (Android 16): the Invitation peeks in for a few seconds without sound or vibration and then stays in the notification shade; it does not repeat in the same Session; with Do Not Disturb on it only stays in the shade. Single device, by eye, no recording. D17 is CLOSED by the owner after that visual verification (option B, channel invitations_v2). The older list in "Needed to close D17" (lock screen check) was superseded by the condition above and is not a closing condition. Still open and separate from D17: whether to delete the old invitations channel after a few builds (FUGA does not do it without approval). Source: docs/validation/final-device-round.md ("Correcciones del 29 nov 2026").

#### Owner decisions of 29 Nov 2026 after the D17 closure (development functionally FROZEN)

1. **D17 CLOSED** (option B, channel `invitations_v2`; see the closure above). **F4 CLOSED** (light-theme disc: `primario` at 40 % / 18 %, verified by eye by the owner on 29 Nov 2026; see `docs/validation/p0-visual-device.md`).
2. **Old channel `invitations` ("Invitations (old)" / "Invitaciones (antiguo)"): KEPT for this delivery, not deleted.** No further migration or channel change. This answers the earlier question about deleting it: no, not for this delivery. It stays unused as an orphan entry in Android's notification settings for FUGA.
3. **F13, language-change flicker: ACCEPTED FINDING (option A).** Id: **F13**. Observation: a strong dark flash happens only when the language changes from "System language" to a concrete language (English or Español), in Dark+Bosque and in Light. It does not happen from English to Español or the reverse. Owner decision: accepted as a minor visual limitation associated with Android. The `windowBackground` mitigation is NOT tested and NOT implemented. Evidence for the record: no Activity recreation was observed (same window, same surface, same `ActivityRecord`, no destroy or relaunch) and no FUGA internal failure was found; the only difference between the two cases is the system message `PackageConfigPersister: App-specific configuration not found`. The cause is not established. It is kept in `docs/validation/final-device-round.md` and `docs/delivery-state.md` as an accepted finding and is NOT listed among the main limitations in Devpost, README or the Release notes. It still contradicts the wording of `visual-design.md` 11 ("no flicker when changing theme"); this is accepted by the owner for this delivery.
4. **Open decisions: D2, D10 and D12 only.** Nothing else was closed.

### 4.6 D18: intervention limits (Closed)

**Approved values.**

| Limit | Value | Notes |
|---|---|---|
| Daily cap | 3 Invitations | Configurable within the range in 4.6.1 |
| Quiet hours | 22:00 to 08:00 local time | Start included, end excluded; crosses midnight. Duration configurable within the range in 4.6.1 |
| Spacing after Rejections | 3 consecutive Rejections | Block until 00:00:00 of the next local day (8.7) |
| "Later" | 60-minute pause | Fixed, not configurable. Does not count as a Rejection |
| Pauses chosen by the person | Configurable 15 to 240 minutes, or until the end of the day | Range in 4.6.1 |

**Rejection semantics (closed with this version).**
- "Not now" counts as a Rejection.
- An ignored invitation counts as a Rejection.
- "Not delivered" is NOT a Rejection: the person received nothing.
- "closed_no_intention" is NOT a Rejection: it is the response recorded when an Invitation is closed because no alternative active Intention remains (7.15, 10.1). This closes assumption A7.
- "Later" is not a Rejection and activates a 60-minute pause (7.9, 8.1, 8.5).
- The Rejection counter resets at the start of the next local day and when an Intention is chosen. This closes the "counter value after the block ends" question of 8.7.

**Demo mode.** May use a separate limits profile, always visible and clearly marked, which passes through the same validation and never disables limits.

**Ranges.** See 4.6.1. Limits can never be turned off completely (8.10). The Demo profile values (11.7) are set in the design within the same rule.

**Dependency.** The "ignored" response needs the expiry time found in PoC-7. That value is part of D17, not a reopening of D18.

#### 4.6.1 Limit ranges

| Limit | Range | Default |
|---|---|---|
| Daily cap | 1 to 6 Invitations | 3 |
| Quiet hours duration | 1 to 12 hours | 22:00 to 08:00 |
| Pause chosen by the Person | 15 to 240 minutes, plus "until the end of the day" (as already specified) | Not applicable (the Person chooses) |
| "Later" | Fixed at 60 minutes, not configurable | 60 minutes |
| Consecutive Rejections that block | Three, until the next local day | 3 |

**Interpretation.** "Later" is fixed at 60 minutes. The 15 to 240 minute range applies only to Pauses the Person chooses, not to "Later". Limits can never be turned off completely.

#### D18 evidence note, B2 device check (20 Nov 2026). The decision stays Closed; no value changes.

- Verified on the device: "Later" set a Pause of exactly 60 minutes (21:11:15 to 22:11:15) and did not count as a Rejection (consecutive Rejections stayed 0).
- Verified on the device: the daily cap of 3 was reached (3 records on 2026-11-20) and, together with the Pause, blocked further Invitations without writing a notification or a record.
- Verified on the device: an accepted response left the consecutive Rejections at 0.
- The limits also apply in Demo_Mode.
- Not verified on the device: the 3-consecutive-Rejections block, quiet hours (the session ended before 22:00), `not_delivered` counting toward the daily cap.
- The notification expiry of 30 minutes and the reconciliation grace of 10 seconds are PROVISIONAL injected values (D18 and 7.11 give no default; PoC-7 measured up to 30 minutes). They have NOT been verified on the device (P7 and P8 not run).

Source: `docs/validation/step-b-detection-device.md`.

#### 8.7 scope approved by the owner, 28 Nov 2026. D18 stays Closed; no D18 value or range changed.

1. Settings screen "Limits" for the NORMAL profile: daily cap editable within 1 to 6 (default 3); quiet hours start and end editable (local time, start included, end excluded, may cross midnight, duration 1 to 12 hours, start different from end); validation never clamps silently and explains each refusal next to the field (EN/ES); values persisted locally in DataStore and applied by the planner as the normal `LimitsSettings`. Demo_Mode keeps its separate profile (D28 and 9.7); the normal settings never read or change the Demo profile.
2. Shown as FIXED information, not editable: "Later" = 60 minutes; three consecutive Rejections pause Invitations until the next local day (Property 12 unchanged).
3. Person-chosen Pause included: 15 to 240 minutes or "until the end of the day"; cancel an active Pause; the active Pause shown on Home as a quiet line with a cancel action; it writes the normal `limit_state` only. "Later" and the Person-chosen Pause share the single `paused_until_ms` field, as in the current model.
4. The normal Threshold stays per app on the Apps screen (5 to 120 minutes, default 15; D2 stays OPEN). Settings shows a row "Thresholds per app" that opens Apps. No global default Threshold.
5. "Restore defaults" with a two-option confirmation: cap 3 and quiet hours 22:00 to 08:00. It never resets today's counters, never cancels an active Pause, never touches the Demo profile or Demo counters, never deletes History. Limits can never be turned off (8.10).

Recorded in requirements 8.13 to 8.15 (and the note under 8.10), design "Limits settings screen (8.7) as designed" and task 8.7. Not built yet.

### 4.7 D23: license (Closed)

Apache-2.0 is chosen. It is OSI approved and includes an explicit patent grant. The unmodified `LICENSE` file exists at the repository root. The delivery tasks document the license in the README (license section), in the Release notes, and in the GitHub About section, where GitHub must detect it once the repository exists.

### 4.8 D20: 7-day view (Closed as STRETCH)

**Status.** The 7-day view stays out of the MVP. It is STRETCH and is not built before the core is complete and stable.

**Reasons it stays out of the MVP.** Three conflicts with `requirements.md`: 4.10 and 13.5 discard events from non-observed apps, 13.6 forbids persisting raw events, and 10.13 excludes statistics from the MVP. Data depth is also a hypothesis (H11) that only PoC-1 can confirm.

**If built (STRETCH).** Observed apps only; computed from system data without persisting events; aggregated; descriptive language; no psychological claims; no claim that FUGA improved attention. Aggregates stored per hour are not recommended because they add a new category of persisted data.

### 4.9 D24: observed app in the PoCs and the demo video (Closed, Demo infrastructure)

**Decision.** The own minimal neutral app `:demo-feed`. Options considered: (b) an existing app without third-party branding, and (c) a well-known third-party app, which is not allowed without permission.

**Scope.** It is labeled Demo infrastructure, not a product feature and not STRETCH. It is extremely small: one simple screen with scrollable content. It is a separate APK module that never affects the main app manifest (no shared permissions, no changes to the closed permission list). It is built early, in the PoC base project (task 1.1), so the PoCs and the video use the same neutral observed app. No third-party marks appear in the video.

### 4.10 Design decisions DD1 to DD7 (provisionally approved; DD4 approved in its amended form)

Defined in `design.md`. Status: **Provisionally approved, device-dependent parts conditioned on PoC evidence.** DD4 is the exception: it is **Approved (owner, 9 Nov 2026)** in the amended form described below. The gate task becomes "reconfirm DD1 to DD7 after the critical PoCs". DD6 (adaptive polling) depends on PoC-2 and PoC-3 and DD5 on PoC-7 behavior; the others are structural.

| ID | Design decision | Alternative if reversed |
|---|---|---|
| DD1 | Pure JVM `:domain` module separate from `:app` | One module with an architecture test that fails on `android.*` imports in the domain package |
| DD2 | One evaluation per Session: a `Skip` by limit closes the evaluation of that Session | Re-evaluate the Session on each cycle while open |
| DD3 | `Arrival` is an independent entity with an optional link to the invitation record. Link rule (window closed): an Arrival within 60 minutes after the Person accepted an Invitation, counted from the acceptance response, is linked to that Invitation. If several accepted Invitations qualify, the most recent one is used. A later Arrival is kept as an independent record. Deleting a Space keeps its Arrivals with their time and the label "Space removed". An Arrival is never presented as proof of activity. | Arrival columns inside the invitation record |
| DD4 | Manual dependency injection, no Hilt, with plain controllers (state holders) obtained from `AppContainer`. Status: **Approved (owner, 9 Nov 2026)**, amended form; see the DD4 text below the table | Hilt; one `ViewModel` per screen (not a mandatory rule) |
| DD5 | At-most-once publication: record the decision in a transaction, then publish | Publish then record (can duplicate after a restart) |
| DD6 | Adaptive polling (no polling with the screen off, fast interval with an observed app in the foreground) | Fixed interval |
| DD7 | Kotest property library for property-based tests | jqwik or junit-quickcheck |

**DD4 text (Approved, owner, 9 Nov 2026; option (b)).**

- `AppContainer` (created in `Application.onCreate`) holds the dependencies. Manual dependency injection, no Hilt (unchanged).
- Each screen may use a plain controller (state holder) obtained from `AppContainer`. Controllers coordinate UI state and UI actions, expose `StateFlow`, and run work on a container-owned `CoroutineScope` (`SupervisorJob`).
- The domain stays independent of Android (pure `:domain`, DD1). Controllers call domain rules and repositories; they contain no domain rules.
- A `ViewModel` per screen is NOT a mandatory rule. A `ViewModel` may still be used where it brings a concrete benefit (for example configuration-change or `SavedStateHandle` needs), as a later, case-by-case choice.
- **Rationale.** The current structure (`OnboardingController`, `IntentionsController`, in place since Increment C) works, is tested (`IntentionsControllerTest`, the `OnboardingController` tests and `HomeStateReducer`) and keeps domain logic separate. Migrating artificially adds code without solving a requirement.
- **Trade-off.** Controllers live as long as the process, not as long as a screen. Screen-local transient state must be handled with `remember` / `rememberSaveable` in Compose. Process death resets in-memory controller state; persistent state lives in Room and DataStore.
- **Replaces** the earlier text "`ViewModel`s use a `ViewModelProvider.Factory`" and "`viewModelScope`".

### 4.11 D25: palette and contrast

> **SUPERSEDED on 28 Nov 2026 by D26 (Bosque palette and color roles) and D28 (landscapes). Approved by the owner. Kept as history only.** Why: identity "El claro", calm, green as the color of action and state, violet reserved for Intention-linked content, and the contrast was recomputed with the new palette (section 4.14). The D25 values below (and the derived variants) are NO LONGER an active authority: no requirement, test or design table uses them. `ContrastTest` and the token tables of `design.md` replace them.

**Base palette (Closed).** Primary blue `#1773CF`; secondary purple `#9333EA`; success green `#10B981`; dark background `#0F172A`; light background `#F8FAFC`; dark text/slate `#1E293B`; deep accent `#312E81`. Taken from the owner's portfolio. Themes: light, dark and system. No free color picker in the MVP.

**Contrast ratios** (WCAG relative luminance, computed on 7 November 2026). These are computed facts to be re-verified by the contrast unit test, which is authoritative.

Light mode (background `#F8FAFC`):

| Pair | Ratio | 4.5:1 text | 3:1 graphics / large text |
|---|---|---|---|
| Text `#1E293B` | 13.98 | Pass | Pass |
| Primary `#1773CF` as text | 4.57 | Pass | Pass |
| White on primary `#1773CF` | 4.78 | Pass | Pass |
| Purple `#9333EA` as text | 5.14 | Pass | Pass |
| White on purple `#9333EA` | 5.38 | Pass | Pass |
| Deep accent `#312E81` as text | 10.92 | Pass | Pass |
| White on deep accent `#312E81` | 11.42 | Pass | Pass |
| Green `#10B981` as text or graphic | 2.42 | Fail | Fail |
| White on green `#10B981` | 2.54 | Fail | Fail |
| Slate `#1E293B` on green `#10B981` | 5.77 | Pass | Pass |

Dark mode (background `#0F172A`):

| Pair | Ratio | 4.5:1 text | 3:1 graphics / large text |
|---|---|---|---|
| Text `#F8FAFC` | 17.06 | Pass | Pass |
| Green `#10B981` as text/accent | 7.04 | Pass | Pass |
| Primary `#1773CF` as text | 3.73 | Fail | Pass |
| Purple `#9333EA` as text | 3.32 | Fail | Pass |
| Deep accent `#312E81` as text or border | 1.56 | Fail | Fail |
| White on deep accent `#312E81` (fill) | 11.42 | Pass | Pass |
| Slate `#1E293B` on dark background | 1.22 | Fail | Fail |

**Token rules from the base palette (approved with the palette).**
- Green is mainly a status/accent. It is not normal text on the light background.
- Deep accent `#312E81` is only a fill or surface behind white text, in both modes. It is never text or border on dark.
- Slate `#1E293B` on the dark background is surface elevation only, never text.
- Buttons keep the `#1773CF` fill with a white label (4.78).

**Derived variants: approved.** They are used only where needed for contrast. The WCAG contrast unit test is the final authority.

| Use | Derived value | Ratio | Reason |
|---|---|---|---|
| Green text or status icon on light | `#047857` | 5.24 | Base green fails on light |
| Primary as text/links/icons on dark | `#60A5FA` | 7.02 | Base primary is 3.73 as text on dark |
| Purple as text/links/icons on dark | `#C084FC` | 6.76 | Base purple is 3.32 as text on dark |
| Green as a fill on light | `#10B981` with slate `#1E293B` text | 5.77 | No new color needed |

### 4.12 D19-N1: what an Intention "character" is (CLOSED by the owner, 10 November 2026)

**Status.** CLOSED by the owner on 10 November 2026 (recorded 12 November 2026, machine date). Decision, exact words: "An Intention can have at most 80 visible characters, defined as Unicode extended grapheme clusters." This is option (c). The text below the decision is the original analysis, kept as history. Raised 9 November 2026. D19 itself (maximum 80, at most 5 active, at most 3 options, one preferred Intention per app) stays Closed and its values do not change. This point only defines the counting unit of the "80 characters". 

**Problem.** `requirements.md` 5.1 and 5.3, the glossary and D19 say "80 characters" without defining a character. `design.md` (Property 19 and "Renderer rules") says code points. The implementation counts Unicode code points after trimming: `TextValidator.validate` in `:domain` (`trimmed.codePointCount(0, trimmed.length)`, `TextRules.intentionMaxCodePoints` = 80) and the on-screen counter in `IntentionsScreen.kt` (same call). So today the implementation follows option (a). On 9 November 2026 emoji input was not tested on the device (`adb input text` cannot type an emoji).

**Options.**

| Option | Unit | Examples of the count | Consequences |
|---|---|---|---|
| (a) Unicode code points (current implementation) | `String.codePointCount` | simple emoji (U+1F44D) = 1; ZWJ family emoji (U+1F468 U+200D U+1F469 U+200D U+1F467) = 5; flag (two regional indicators) = 2; "e" + U+0301 combining acute = 2 | Deterministic and identical on the JVM and on Android. A person can see a different number from what looks like the length: a family emoji uses 5 of the 80, a flag uses 2, a decomposed accent uses 2. Already implemented and covered by the domain tests. |
| (b) UTF-16 code units | `String.length` | simple emoji = 2; ZWJ family emoji = 8; flag = 4; "e" + U+0301 = 2 | Simplest, but a simple emoji costs 2 and a split surrogate pair is possible if text is cut by units. Not recommended. |
| (c) User-perceived characters (grapheme clusters) | a grapheme breaker such as `java.text.BreakIterator` or ICU | simple emoji = 1; ZWJ family emoji = 1; flag = 1; "e" + U+0301 = 1 | Matches what the person sees. Needs a grapheme breaker. Behaviour depends on the Unicode version of the platform or JVM; the `:domain` JVM and Android may disagree on newer emoji and on ZWJ sequences, which would break the single source of truth in `:domain` (DD1) unless the segmentation is injected or one implementation is used for both. Not verified here which JDK/ICU versions group ZWJ sequences. |

**Related rule that must stay consistent.** The 160-unit limit of the notification body (7.3, Property 13) uses the same unit. Today the design says 160 code points. Whatever the owner chooses for the Intention must be applied to the notification body and to the `TemplateRenderer` truncation (which also cuts the Intention text), and the truncation must never split a character of the chosen unit. With (c), the 40-unit trimming of `<app>` in the Renderer rules would also change.

**What the decision touches.** `requirements.md` 5.1, 5.3, 5.5, 7.3 and the glossary; `design.md` Property 19, Property 13 and "Renderer rules"; `TextValidator`, `IntentionsScreen` counter, `TemplateRenderer`; the counter string ("N de 80 caracteres" / "N of 80 characters") if the unit changes.

**Evidence needed.** The prepared test cases in `tasks.md` (task 6.4, sub-item "Define and test Intention length semantics (D19-N1)") and in `docs/validation/manual-review-checklist.md`, typed on the device by the owner where possible (done 12 Nov 2026 for emoji, flag and family emoji), plus JVM tests for every case once the unit is decided.

**Decision and consequences (12 November 2026).**
- A thumbs-up emoji = 1, a flag (two regional indicators) = 1, a ZWJ family sequence = 1, a letter plus a combining acute accent = 1. The value 80 does not change.
- One function, `Graphemes.count` in `:domain` (`app.fuga.domain.text`), implemented with `java.text.BreakIterator.getCharacterInstance(Locale.ROOT)`, is used by the validator (`IntentionValidator`, including the Room store through `IntentionRules`) and by the on-screen counter (`IntentionValidator.visibleLength`). The counter never shows an emoji as 2 or 4 characters.
- The notification body limit stays 160 code points (platform side, 7.3, Property 13). The `TemplateRenderer` truncation of the Intention text cuts only on grapheme boundaries, never splitting a flag, ZWJ sequence or combining mark. The 40 code-point trimming of `<app>` is unchanged.
- Caveat: `BreakIterator` follows extended grapheme clusters on JDK 20 and later (JBR 21 used for tests, confirmed by `GraphemesTest`). On the device the segmentation depends on the platform Unicode data (ICU); very new emoji can be segmented differently from the JVM. The official Android docs consulted do not state how `java.text.BreakIterator` is implemented, so device behaviour is not claimed. The device check (counter with emoji, flag, family emoji, accent) was part of the owner's manual review (`docs/validation/manual-review-checklist.md`, section 9). **Device check done by the owner on 12 November 2026:** thumbs-up, flag and family ZWJ emoji counted as 1 each (80 accepted) and 81 refused, consistent with the JVM; the combining-accent case was not typed on the device (JVM tests only).
- The Space name (50) is not covered by this decision: see D19-N2.

**Note D19-N2: Space name counting unit (CLOSED, approved by the owner, 14 November 2026).** Raised 12 November 2026. **Decision:** Space names have at most 50 visible characters, with the same semantics as Intentions (Unicode extended grapheme clusters, D19-N1): an emoji, a flag, a ZWJ sequence or a letter with a combining accent counts as one. Validation and the UI counter use the same function. **Implemented 14 Nov 2026 in `:domain` only:** `SpaceNameValidator` uses `LengthUnit.GRAPHEMES`; `TextRules.spaceNameMaxCodePoints` renamed `spaceNameMaxGraphemes` (50); `SpaceNameValidator.visibleLength(raw)` is exposed for the future Spaces counter (Increment F). Tests (`ValidatorsTest`): `d19n2_49LettersPlusThumbsUpIs50Accepted`, `d19n2_50LettersPlusThumbsUpIs51Rejected`, `d19n2_49LettersPlusFlagIs50Accepted`, `d19n2_49LettersPlusFamilyZwjIs50Accepted`, `d19n2_49LettersPlusCombiningAccentIs50Accepted`, `d19n2_emptyAndOnlySpacesAreRejectedAsEmpty`, `d19n2_exactly50VisibleAccepted_51Rejected`, `property19_spaceNameValidationMatchesGraphemeCountOfTrimmedText`. The two old code-point tests were removed. The value 50 does not change. Same JVM versus device ICU caveat as D19-N1.

### 4.13 PoC-8 evidence: NFC and closed-app reading (provisional, 14 November 2026) and note D15-N1 (APPROVED by the owner, 14 November 2026)

**Status of this block.** PROVISIONAL. Source: `poc/results/poc-8-nfc.md`, executed on 14 November 2026 by the owner with the disposable probe `poc/nfc-probe` (not FUGA), on the reference device (Android 16), with the phone case on, one tag model (10 coins), one device. D15 stays Closed; H12 stays a hypothesis with provisional evidence; nothing is approved by this block.

**Evidence on H12 (closed-app NFC).**
- With the app open, reader mode read and wrote reliably (read time median 26 ms, write time median 134 ms; a 45-byte message on tags reporting 492 bytes).
- With the app in the background or closed, the system opened the probe through the manifest `NDEF_DISCOVERED` filter (own MIME type), with no chooser, token intact, cold start message in 378 ms; also with another app in the foreground. This was observed only after a stale foreground-dispatch override was cleared (D15-N1 below). The `TECH_DISCOVERED` and `TAG_DISCOVERED` fallbacks were not needed.
- Screen off: no read. Lock screen: not tested.
- The fallback "open FUGA before bringing the tag close" stays documented as a fallback, because the result covers one device, one tag model and the probe, not FUGA.

**Evidence on D15 (SHA-256 only).** The probe kept a hash-only registry and the log held no token and no full tag id. Validation worked offline (airplane mode) and the registry survived a restart.

**Other evidence that affects NFC design (see `design.md` NFC section and requirements 9.x).** 2 of 10 coins read fine and refuse every write; weak reads at the edge of range return an empty message slowly (above 500 ms); the read-back right after a write can return cached data; an armed registration with no timeout stayed pending about 4.9 minutes and still wrote; reads are reliable in contact on the back near the camera. The registration wait time and the maximum number of Spaces stay `[PENDING: PoC-8]`: no value was chosen.

**Note D15-N1: reader mode only, no foreground dispatch (APPROVED by the owner, 14 November 2026).**
- **Owner decision with precisions (14 Nov 2026).** (1) FUGA uses only the NFC flow validated in PoC-8: reader mode while visible plus the manifest `NDEF_DISCOVERED` filter for the own MIME type. (2) It must not depend on the old foreground-dispatch override left registered in Android. (3) The flow must work with FUGA open. (4) If the system opens FUGA from the background, the Activity must handle the launch intent and enable the NFC reader once it is resumed and available. (5) NFC reading is never presented as a security feature. (6) Reading with the screen off is documented as not available: the Person must unlock or turn on the screen to record an Arrival. No further NFC PoC is planned now (the owner considers the evidence sufficient); FUGA's own flow is verified on the device in Increment F.
- The text below is the original proposal and evidence, kept as history.
- **Proposal.** FUGA reads tags in the foreground with reader mode only while its NFC screens are visible and never registers a foreground-dispatch override (no pending-intent dispatch). Closed and background reads rely only on the manifest `NDEF_DISCOVERED` filter.
- **Evidence.** In PoC-8 the first build used foreground dispatch. Its override pending intent stayed registered with the NFC service: with the probe in the background and after the process was killed from Recents, the tag was matched to that override and Android 16 blocked the background activity launch ("Background activity launch blocked"), so nothing happened until the owner toggled NFC off and on. After that, the manifest filter opened the app with no chooser. Foreground dispatch also restarted polling around each tag during writes (pause and resume), and the first writes failed; reader mode fixed this.
- **Consequence if approved.** Design: reader mode while visible (`design.md`, NFC section); task 9.x implements it. The risk "a stale override blocks closed-app reads" is removed by construction.
- **Open point.** Confirm on FUGA's own NFC flow in Increment F; behaviour on other devices and Android versions is not measured.
- **Status.** APPROVED by the owner on 14 November 2026 (with the precisions above). D2, D10, D12 and D17 stay OPEN; no other decision is closed by this note.

**Note D15-N2: Maximum number of Spaces (CLOSED, owner decision, 15 November 2026).** Previously `[PENDING: PoC-8]`, no value chosen.
- **Decision.** At most 5 Spaces. One Space per active Intention. No Space for an archived Intention. Archiving or deleting an Intention unlinks its Space. Deleted Spaces are never restored automatically. When the limit is reached, FUGA writes nothing to the tag, saves nothing and shows: English "You already have 5 Spaces, the maximum. Delete one to register another."; Spanish "Ya tienes 5 Espacios, el máximo. Elimina uno para registrar otro." (localized string resources).
- **Rationale.** 5 equals the maximum number of active Intentions (D19), so one Space per active Intention always fits.
- **Evidence.** Owner decision, 15 Nov 2026. PoC-8 registered 4 Spaces without trouble in the probe; no limit was tested.
- **Status.** Closed. Updates requirements 9.7 and 9.16, design (NFC section), poc-plan and tasks 1.6, 9.2 and the Increment F row. The weak-read boundary stays `[PENDING: PoC-8 follow-up]` and the 30 s registration timeout stays PROVISIONAL. D2, D10, D12 and D17 stay OPEN.


### 4.14 D26 to D31: visual direction approved by the owner (28 Nov 2026)

**Status.** Approved by the owner on 28 Nov 2026. Documents only in this step: no code, resources, Gradle or tests were changed, and nothing was verified on the device. D2, D10, D12 and D17 stay OPEN. The official direction is `.kiro/steering/visual-design.md`; the review is `docs/visual-direction-review.md`.

| ID | Title | One-line summary |
|---|---|---|
| D26 | Bosque palette and color roles (supersedes D25) | 15 roles, green = action and active state, violet = Intention only, `contornoCampo`, decorative navigation indicator, contrast policy |
| D27 | Typography | Figtree (app voice) and static Fraunces (the Person's voice), packaged locally under SIL OFL 1.1, no downloadable fonts, no new dependency |
| D28 | Landscapes | Bosque, Mar, Páramo, Atardecer; separate from Theme mode; persisted, live, no logic impact, no dynamic color, Bosque default |
| D29 | Weekly reflection | STRETCH, P2, off by default, local, on demand, descriptive only; not built now |
| D30 | Navigation | Five destinations stay; four destinations only post-delivery and after a usability test |
| D31 | Visual implementation phases | P0, P1 and P2 as listed in the decision table |

**Contrast evidence (calculation, not a measurement on a screen).** A script computed WCAG 2.x ratios for 26 pairs in 4 landscapes x 2 modes = 8 combinations. Every required pair passes. Minimum ratios per pair type: text on backgrounds 10.59 (`texto`) and 5.52 (`textoSuave`); label on primary 6.38; label on soft primary 8.08; primary as text 5.41; primary icon on soft primary 4.93; Intention 5.56; text on the Intention container 10.59; error 5.14; field border 3.13 (vs `fondo`, `superficie` and `superficieElevada`); focus border 5.41. The full matrix is in `design.md` ("Contrast matrix"). Values changed against the first steering proposal: the dark `contornoCampo` of Bosque (`#4D7685` to `#548393`) and Mar (to `#5A869A`), because a field inside a dialog (on `superficieElevada`) gave 2.70 and 2.75, below 3:1. The `ContrastTest` of the first P0 code commit enforces the same pair names.

**Choices made by the agent, pending review by the owner.** (1) The detection icon is a light disc (full when active, dim with outline when stopped), not an eye, because the eye is already forbidden by the visual rules. (2) The values of the roles the steering left unspecified for Mar, Páramo and Atardecer (`superficieElevada`, `contorno`, `contornoCampo`, `texto`, `textoSuave`, `sobrePrimario`, `sobrePrimarioSuave`) are explicit in the tables, with a rationale per role in `design.md`. `intencion*` and `error` are deliberately the same in every landscape.

---

### 4.15 D32: Rato MVP (scope approved 28 Nov 2026; points D32-N1 to D32-N17 APPROVED by the owner on 28 Nov 2026)

**Status.** The scope and the 17 points are APPROVED (28 Nov 2026). Two points changed against the agent's recommendation: **D32-N8** (the start action is a visible tonal secondary action, not a text action) and **D32-N9** (the 12-hour automatic close is IN the MVP; only the 3-hour reminder moves to Rato v2). The documents were updated first; the code follows in phases R1 to R3 (tasks 20.1 to 20.15). Nothing was verified on the device. D2, D10, D12 and D17 stay OPEN. Sources: `.kiro/steering/rato-spec.md`, `docs/rato-reconciliation.md`, requirement 18, `design.md` ("Rato (MVP) as designed"), tasks 20.1 to 20.15.

**Corrections of consistency applied without a decision** (they follow existing rules): ids are `Long` like every table (not UUID); "Llegada" and "Arrival", never "Visita"; no padlock and no eye icon; no weekly phrase in the MVP (D29 is the STRETCH reflection); minutes only, no seconds; the injected Clock; no new animation outside 17.18; no new permission and no notification for the Rato.

**APPROVED owner decisions (28 Nov 2026).**

| ID | Topic | Final value (APPROVED) |
|---|---|---|
| D32-N1 | Name | Domain `Rato` (table `rato`, `StartRato`, `EndRato`, `ObserveActiveRato`). Spanish label "Rato". English label "Stay" ("Start a stay", "End the stay"). `Session` is never used as the product name of a Rato (it keeps meaning a usage Session of an Observed_App). |
| D32-N2 | Arrival card with a Rato offer | While the Arrival offers a Rato, the card does NOT close by itself: the Person chooses "Start a Rato" or "Just log the arrival" (or leaves the screen). With no offer, the 3-second confirmation stays. |
| D32-N3 | `visual-design (2).md` | DONE: archived as `docs/history/visual-design-v1-superseded.md` with an ARCHIVED, SUPERSEDED note. Not an active rule. |
| D32-N4 | Invitations during a Rato | Suspended while a Rato is active, also in Demo_Mode. New `SkipReason.RATO_ACTIVE`. A suppressed evaluation is not recorded as rejected or ignored and is not persisted (10.17). |
| D32-N5 | A Rato under 60 s | It is saved and shown as "Less than 1 min". No discard, no "Undo", no achievements, no statistics. |
| D32-N6 | A tag of another Space (or any tag during a manual Rato) | The new Arrival is recorded as today, the Rato continues, the confirmation is neutral. No prompt. |
| D32-N7 | History | The Arrival row gains the duration; a manual Rato has its own row; no duplication. DD3 unchanged. **D32-N7, formato de la fila: tres líneas, aprobado provisionalmente para la entrega (29 nov 2026)** (el tipo "Rato" / "Stay"; el nombre de la Intención en Fraunces, sin truncar; "Tiempo: N min" / "Time: N min", "Menos de 1 min" o "Rato sin cerrar"). |
| D32-N8 | Home (CHANGED from the recommendation) | No Rato and an active Intention: "Start a Rato" is a visible SECONDARY tonal action (`primarioSuave`), not a text action. Active Rato: "End the Rato" is the only primary (filled `primario`) action. "Stop detection" keeps its outline. See the conflict note below. |
| D32-N9 | Forgotten Rato (CHANGED from the recommendation) | The 12-hour automatic close is IN the MVP: `ended_by = AUTO_CAP`, `unclosed = true`, end = start + 12 h, shown as "Unfinished stay" ("Rato sin cerrar"), excluded from any weekly phrase. The 3-hour reminder (notification) moves to Rato v2 / FUTURE. |
| D32-N10 | A Rato does not prove an activity | Neutral text in Spanish and English. Forbidden: "leíste", "you read", "lo lograste", "buen trabajo", "completaste" and equivalents. The neutrality check (R17.6) covers every new string. |
| D32-N11 | Data model | Table `rato`, `Long` ids, Room 8 to 9 (`MIGRATION_8_9`, schema `9.json`), `arrival_id` and `space_id` with `SET NULL`, `intention_id` without FK, copies, `duration_seconds`, `demo`, and the new column `unclosed`. Delete-all and retention include closed Ratos. |
| D32-N12 | Which Intention | The Space's linked Intention; else the most recent active one; none means no offer. A sheet when starting by hand with several. |
| D32-N13 | The tag read that ends a Rato | Creates no new Arrival (exception to 9.4). |
| D32-N14 | Name copies | The Rato keeps copies of the Intention text and the Space name. Erased by "Delete history" or by the 90-day retention; never logged. |
| D32-N15 | Demo flag | The Rato inherits the Demo flag of the Arrival that started it (manual start: the Demo_Mode in effect). |
| D32-N16 | Ending message | Brief non-blocking message (about 3 s), no "Done" button, no extra sound. |
| D32-N17 | Active-Rato screen | A route from Home, not a destination of the bar. D30 unchanged (five destinations). |

**Conflict note on D32-N8 (to report).** The approved rule in `visual-design.md` 6 and 8.1 says that with detection active Home has no filled button, and that Home keeps one filled action per state. A tonal `primarioSuave` button IS a filled surface, so the old wording contradicts N8. Reconciliation applied: the rule counts only the PRIMARY action (`primario`); the tonal secondary action is allowed because it is not the primary one; "Stop detection" keeps the outline. With a Rato active the only primary is "End the Rato", and "Start a Rato" is not shown. Home can show "Start a Rato" (tonal) and "Stop detection" (outline) together with no primary action, which stays consistent. The owner should confirm this reading when reviewing the screen on the device.

**D32-N8, validated by eye by the owner on 29 Nov 2026.** In the guided manual round on the Motorola (light and dark theme, Bosque and Mar, Home) the owner saw "Start a Rato" as a secondary action that does not compete with the other actions. The provisional confirmation becomes validated by the owner. The reading of the conflict note (the rule counts only the primary action) stands.

**D32-N8, PROVISIONAL confirmation (28 Nov 2026, before R2).** "Start a Rato" is a visible SECONDARY tonal action (`primarioSuave`). It is NOT the primary action and must not compete visually with "Start detection" or with "End the Rato". Hierarchy per state: Rato active = "End the Rato" is the only primary; detection active and no Rato = no primary, "Stop detection" keeps its outline, "Start a Rato" tonal; detection stopped and no Rato = "Start detection" is the primary and "Start a Rato" is tonal, placed below it with less emphasis. The owner will validate this visually on the Motorola; until then it stays provisional (NOT VERIFIED ON DEVICE).

D2, D10, D12 and D17 stay OPEN. D18 is untouched: the Rato suspension is not a limit.

### 4.16 D33: visual identity, symbol C, adaptive icon and splash (approved by the owner, 1 Dec 2026)

The owner thawed the code on 1 Dec 2026 ONLY to integrate the approved visual identity. Detection, NFC, Rato, Arrival, Invitation, History and limits are not touched.

| Item | Value |
|---|---|
| Symbol | Option C, circle / return. Sources: `branding/fuga-symbol.svg` (two colors) and `branding/fuga-symbol-mono.svg` (one ink); viewBox 0 0 96 96; three paths (light dot and two ridges). |
| Adaptive icon | Background `#0E1B20`; symbol `#8ED1AA`; light dot `#BBA9F0`; monochrome layer (Android 13+). minSdk is 29, so a plain `mipmap-anydpi` folder is enough (the `-v26` suffix is obsolete for lint; no per-density PNG). |
| Splash | Option B (CHANGE from option A in `branding/fuga-brand-spec.md`): `androidx.core:core-splashscreen:1.2.0`; `windowSplashScreenBackground` `#0E1B20` (the same in light and dark); `windowSplashScreenAnimatedIcon` = symbol C; `postSplashScreenTheme` = the existing app theme `Theme.Fuga`; `installSplashScreen()` before `super.onCreate()`. Forbidden: separate SplashActivity, wordmark, full-screen image, custom animation, `setKeepOnScreenCondition`. |
| Wordmark | The text "FUGA" in Figtree 600 in the top bar is confirmed. No wordmark SVG. |
| Dependency exception | `core-splashscreen:1.2.0` is approved by the owner (exception to "no new dependencies"). No other dependency, permission or string is added. |
| Violet exception | The light dot of the logo uses `#BBA9F0`. This is a brand decision of the owner and an exception to "violet only for Intention" (`visual-design.md` 3.1), limited to the symbol. The in-app violet keeps its rule. |
| Not used | `assets/brand/fuga-mark-concept.png` (concept, not approved, not committed). |
| Notification icon | `ic_notification` is not changed; replacing it with the symbol is optional and needs the owner's request. |

Status: documents first, then resources, then JVM tests. Verified and approved by eye by the owner on the Motorola on 1 Dec 2026 (build `0b93084`; launcher icon, shape, splash, transition and top bar PASS; monochrome N/A because the owner's launcher offers no themed icons). D2, D10, D12 and D17 stay OPEN.

---

## 5. AI as a future extension (D21)

**Status.** Closed, FUTURE. The main build includes no AI dependencies and no `INTERNET` permission (R12, 16.3, 16.5). Nothing about AI is implemented in this delivery.

**Abstraction.** The content of Invitations is obtained through the `InsightProvider` interface (16.1):

| Provider | Status |
|---|---|
| `RuleBasedInsightProvider` | MVP, implemented; the only active implementation |
| `LocalAiInsightProvider` | FUTURE, if the device is compatible |
| `RemoteAiInsightProvider` | FUTURE, separate online opt-in build variant with `INTERNET` |

**AI never decides:** when to intervene; which app to block; which Intention matters; whether the person wasted time; whether an action was fulfilled; what behavior to impose (RN8, RN9, 6.11, 16.9).

**AI could:** convert a vague Intention into a first action; summarize patterns; suggest better moments; adapt tone; generate reflections.

**Minimal context and explicit action.** It would receive only the app, the duration, the selected Intention, the time band and the strictly necessary aggregates. It would not receive the full history, and only after an explicit user action each time (16.7, 16.8).

**Conditions.** Optional and off by default; no impact on offline operation; separated by the interface; compatible with a local variant or with an online build distinct from the main one, with the `INTERNET` permission only in that build (16.10); subject to privacy, compatibility and quality tests before release.

**Not implemented in the MVP:** any AI provider; any AI dependency; any HTTP client; any API key; any online variant; any AI settings screen.

**Criteria to reconsider.** Reopened only if all hold: (1) the MVP core is finished, tested and frozen; (2) a concrete function exists that templates do not cover, such as turning an Intention into a first step of about 10 minutes; (3) a route keeps the privacy promise (local variant, or a separate online build verifiable without `INTERNET` in the main one); (4) PoC-11 or an equivalent test shows compatibility; (5) the owner approves changing D21.

**PoC-11.** Research only on local-AI compatibility (V11, H13). Optional, outside the critical path.

---

## 6. Traceability with the previous version

### 6.1 Requirements

| Previous version | Current version | Note |
|---|---|---|
| Req. 1 (observed apps) | R1 | Adds per-app Threshold and optional preferred Intention (D22) |
| Req. 2 (onboarding and permissions) | R2 | Optional, skippable step "What would you like to get back?" |
| Req. 3 (states without permission) | R3 | Kept; adds the no-NFC case |
| Req. 4 (monitoring) | R4 | No change in substance; service notification subject to D17 |
| Req. 5 (notification intervention) | R7 | Becomes a voluntary Invitation with "View options", "Later", "Not now" |
| Req. 6 (NFC mission) | R9 (Spaces and Arrival) | From verification to optional proximity record |
| Req. 7 (alternative mission, D4) | Removed | Withdrawn with the mission; D4 closed as removed |
| Req. 8 (skip or change) | R7 and R8 | Responses move to R7; usage limits to R8 |
| Req. 9 (History) | R10 | Adds chosen Intention and Arrival; neutral wording |
| Req. 10 (Demo mode) | R11 | No change in substance |
| Req. 11 (offline) | R12 | No change in substance |
| Req. 12 (privacy) | R13 | Adjusted for Intentions (D13 closed with MVP baseline plus STRETCH) |
| Req. 13 (accessibility) | R14 | No change in substance |
| Req. 14 (platform) | R15 | No change in substance |
| (new) | R5 (Intentions), R6 (local InsightEngine), R8 (limits), R16 (InsightProvider and AI outside the MVP) | |

### 6.2 Proofs of concept

| Previous PoC | Current PoC |
|---|---|
| PoC-1 | PoC-1 and PoC-2 |
| PoC-2 | PoC-4 and PoC-5 |
| PoC-3 | PoC-7 |
| PoC-4 | PoC-8 |
| PoC-5 | PoC-9 |
| PoC-6 | PoC-6 |
| (new) | PoC-3 (battery), PoC-10 (Motorola with Android 16), PoC-11 (local AI, research only) |

### 6.3 Changes to decisions in this version (against the 6 November 2026 version)

| Decision | Change |
|---|---|
| D5 | Proposed → Closed. Thesis added (4.1). |
| D9 | Open → Closed. Palette supplied (see D25). In the 7 November confirmation round the conditions on the Settings language options were removed (options: Use system language [default], English, Español) and the theme default was set to System. |
| D13 | Reopened → Closed. MVP baseline plus STRETCH (priority) encryption. |
| D16 | Open → Closed. No active Intention means no Invitation; the "neutral threshold notice" variant is removed. |
| D17 | Open → Initial hypothesis. Starting position is now default importance, no sound, no vibration. |
| D18 | Proposed → Closed. Rejection semantics fixed. Values approved in the 7 November round. |
| D19 | Proposed → Closed. |
| D20 | Open → Closed as STRETCH. |
| D22 | Proposed → Closed. |
| D23 | New, Proposed → Closed (Apache-2.0) in the 7 November round. |
| D24 | New, Proposed → Closed as Demo infrastructure (own `:demo-feed` app) in the 7 November round. Moved out of STRETCH. |
| D25 | New in the 7 November round. Closed for the base palette; the derived variants were approved in the confirmation round. |
| D2 | Open → Initial targets, to be validated (confirmation round): concrete values, "screen off ends the Session". Closes only after PoC-1 and PoC-2. On 7 November 2026 provisional PoC-1 and PoC-2 evidence was added (4.2) with Proposed notes D2-N1 to D2-N6. D2 stays open. |
| D10, D12, D7 | Remain Proposed with the refinements of the confirmation round (D10 provisional until PoC-4; D12 voluntary; D7 validated only on API 36). |
| D10, D12, D17 | 8 November 2026: provisional PoC-4 (D10, D12) and PoC-7 (D17) evidence blocks added (4.4, 4.5). Statuses unchanged, all three stay OPEN. PoC-4 procedural lesson recorded (restore app-ops to the original value). |
| D18 | Ranges added (4.6.1). |
| DD3 | Arrival link window closed (60 minutes after acceptance). |
| A6 | Open → Closed in the 7 November round (see section 7). |
| DD1 to DD7 | Pending → Provisionally approved in the 7 November round, device-dependent parts conditioned on PoC evidence. DD4 was then approved by the owner in its amended form on 9 November 2026. |
| D1, D3, D4, D6, D8, D14, D15, D21 | Unchanged (Closed). |
| D7, D10, D11, D12 | Still Proposed. |
| A1, A5 | Removed as pending; recorded as verified facts (1.1). |

---

## 7. Open points

1. **A6: fate of an Arrival whose Space was deleted. Closed.** If a Space is deleted, previous Arrivals are kept. The History shows the time and the label "Space removed" (analogous to 10.14) and the rest of the History is not modified retroactively. `requirements.md` 9.8 and 10.1 must be aligned with this outcome (remove their pending marker).
2. **Scope of 8.1.** 8.1 lists five limits in evaluation order (pause, quiet hours, daily cap, Rejection spacing, per-Session limit). "Do not repeat the same Intention" (8.9) is a selection rule, not a block. Clarify in the design which is a block and which is selection.
3. **"Later" activates a 60-minute pause (D18, Closed).** 7.9 and 8.1 describe it.
4. **Nothing is invented for PoCs.** PoC-1 and PoC-2 have provisional results (7 November 2026, subsection 4.2); PoC-4 and PoC-7 have provisional results (8 November 2026, subsections 4.4 and 4.5); PoC-8 waits for the NFC tags (arriving 9 November 2026); every other PoC is "Pending: not executed". Numeric values that depend on a PoC stay `[PENDING: PoC-n]`.
5. **Dependency of the Session on numbers.** The numeric values of R1, R4 and R11 use the D2 initial targets as parameters until PoC-1 and PoC-2 validate or adjust them.
6. **16.6 and the 500 ms of `RuleBasedInsightProvider`.** No critical PoC covers it. Cover it with JVM unit tests and with the PoC-2 measurement (PoC-10 is only the manufacturer-settings checklist).

---

## 8. PoC-to-claim mapping

Critical PoCs block the design and implementation gates. Non-blocking PoCs are verified during implementation, each with a documented fallback, and their measurement is folded into the related task. Only tasks that truly depend on a critical PoC may say "Blocked by PoC-n"; everything else says "Verify in task X" and gives the fallback. The full classification (Verified / Hypothesis / Requires PoC) is in `requirements.md`, section "Classification of technical claims".

| PoC | Class | Related verified claims | Hypotheses it validates | Decisions it closes or adjusts | Fallback |
|---|---|---|---|---|---|
| PoC-1 UsageEvents and session reconstruction | **Critical** | V6 | H11 | D2, D20 | Coarse detection by foreground time per window; reframe the demo |
| PoC-2 Detection latency | **Critical** | V6 | none | D2 | Raise the default Threshold; explain latency in the demo |
| PoC-4 `specialUse` service survival | **Critical** | V1, V2, V4 | H4, H5 | D10, D12 | "Detection stopped" state; demo with exemption and charged device |
| PoC-7 Notifications | **Critical** | none | H10 | D17, D19 | The Invitation lives in the shade; the demo does not depend on heads-up |
| PoC-8 NFC read/write (+ closed-app case) | **Critical** | none | H12 (provisional evidence 14 Nov 2026: closed-app read works through `NDEF_DISCOVERED` on the reference device, see 4.13) | D15 (stays Closed; evidence only) | Arrival only with FUGA open (reader mode while visible); demo adapted. Documented fallback, kept: "open FUGA first" |
| PoC-3 Battery | Non-blocking (measure during the monitor increment) | assumption A3 | none | D2, D12 | Longer interval or polling only with the screen on |
| PoC-5 Reboot | Non-blocking | V3 | H5 | D10 | "Detection stopped" with manual restart (4.12) |
| PoC-6 Permissions | Non-blocking (verify in onboarding) | V3 | H1, H3, H6 | D12 | State detected when the app opens |
| PoC-9 `<queries>` listing | Non-blocking | V5 | H2 | D11 | Escalate to `QUERY_ALL_PACKAGES` |
| PoC-10 Motorola behavior | Non-blocking (folded into the other PoCs) | none | none (manufacturer behavior) | D8, D12 | Document the device setup guide; revise deadlines |
| PoC-11 Local-AI compatibility research | Non-blocking, optional, outside the critical path | V11 | H13 | D21 (no change) | Local route discarded; AI stays a remote opt-in future extension |

H7 (backups) and H8 (storage encryption) have no PoC: H7 is checked by inspecting the manifest and extraction rules (13.4), and H8 is a threat analysis linked to D13. PoC-1 and PoC-2 have provisional results (7 November 2026, see 4.2; D2 stays open). PoC-4 and PoC-7 have provisional results (8 November 2026, see 4.4 and 4.5; D10, D12 and D17 stay open). PoC-8 has provisional results (14 November 2026, see 4.13; nothing closed). Every other PoC is "Pending: not executed".

---

## 9. Decisions awaiting approval

### 9.1 Still pending

Only the items below remain open. Nothing here is closed by this document.

| # | Item | What is pending | Precondition |
|---|---|---|---|
| 1 | D2 | Validate the initial targets (section 4.2). Provisional PoC-1 and PoC-2 evidence is recorded there; owner review at the 11 November gate (task 1.7). Also approve or reject the Proposed notes D2-N1 to D2-N6 (event set, dedup key, cursor, batch order, monotonic scheduling, retention caveat) | PoC-1 and PoC-2 (provisional results available); PoC-3 and PoC-4 dependencies remain open |
| 2 | D10 | Close the `specialUse` foreground service type. Provisional PoC-4 evidence (8 Nov 2026) is in 4.4: keep `specialUse`, start from the visible app or a notification action, no promise of restart after force-stop | PoC-3 unplugged (including multi-hour Doze), PoC-5 reboot, owner approval |
| 3 | D12 | Confirm the voluntary battery exemption. Provisional PoC-4 evidence is in 4.4 | PoC-3 and the `isBackgroundRestricted()` check; PoC-6 is verified in onboarding; owner approval |
| 4 | D17 | Final notification discretion value. Provisional PoC-7 evidence (8 Nov 2026) is in 4.5: DEFAULT, no sound, no vibration, no reliance on heads-up | Lock screen check and manual tap checks; owner approval |
| 5 | D7 | Physical validation only on API 36; raise to API 33 only on real incompatibilities | Real incompatibilities, if any |
| 6 | DD1 to DD7 | Reconfirmation after the critical PoCs (device-dependent parts conditioned on PoC evidence); DD4 already approved in amended form on 9 Nov 2026 | At the decision gate |
| 7 | D20 | Stays STRETCH; approval only if it is built | Only if built |

### 9.2 Owner actions

1. Enable USB debugging on the Motorola Edge 60 Fusion and authorize the computer.
2. Inventory the NFC tags in hand (record type and capacity).

Optional: rename the GitHub repository to `fuga-android` (see 1.2).

### 9.3 Closed in this round

- Palette derived variants (D25; superseded on 28 Nov 2026 by D26, see 9.8).
- D9 conditions (Settings language options) and the Theme default (System).
- Limit ranges (4.6.1).
- DD3 link window (60 minutes after acceptance).
- A6 (fate of an Arrival whose Space was deleted).
- D23 (Apache-2.0 license).
- D24 (`:demo-feed` as minimal demo infrastructure).

### 9.4 Owner decisions from the B2 device check (20 Nov 2026). Status: CLOSED by the owner on 20-21 Nov 2026; implemented, NOT verified on the device

These come from the device check described in `docs/validation/step-b-detection-device.md`. The owner closed the four items on 20-21 Nov 2026. The code and the JVM tests were changed in the commit that follows `cb324ea` (domain 240 tests, app 482 tests, all green). None of the changed behavior has been run on the device.

| # | Item | Decision (owner, 20-21 Nov 2026) | Where it is specified |
|---|---|---|---|
| 1 | B2-H1: catch-up on start | **Closed, options (a) and (b).** No retroactive Invitations. When the Person starts detection, the monitor cursor starts at the current time (injected `Clock`), the saved checkpoint (cursor and open Sessions) is discarded, a Session that began before the start is ignored and a Session that begins at or after the start is processed normally. See the rules below. | requirements 4.4, 4.7; design "MonitorLoop" |
| 2 | B2-H2: settings lost on deselect | **Closed, option (b).** Deselecting an app stops observing it and keeps its row, Threshold, preferred Intention, name and package. Selecting it again restores them. A deselected app is not an Observed_App for any purpose. Nothing is deleted silently. Room migration 5 to 6 adds `observed_app.observed` (existing rows are observed). | requirements 1.2, 1.4, 1.5, 1.9, 1.10; design "Room entities" |
| 3 | "Ahora" versus "View options" | **Closed, keep the contract.** The action stays "View options" (Spanish "Ver opciones"). "Ahora" is never used as an action label, because it would sit next to "Ahora no". A JVM test checks that no action label is the bare word. | requirements 7.1 |
| 4 | Template position of the Intention | **Closed, reword.** Both Templates (the linked one and the rotation one, English and Spanish) now put the Intention first, then a short invitation, then the time and context (example: "Back to: read the Bible - Would you like to pick it up? You have been in Feed for 20 minutes."). The Intention starts at character 9 (English) or 10 (Spanish), and a normal Intention is fully visible in the first 40 characters. The 160-character limit and the truncation rule (D19) are unchanged. | requirements 7.3; design "Template catalog" |

Rules of item 1 (what "start" means):

- **Person start or re-enable.** The Person starts detection from a visible screen (`DetectionController.start()`) while the service is not running. This includes starting again after stopping detection, after the service ended because the last Observed_App was deselected or the permission was revoked, and after Android ended the process and the Person starts it from the app. The loop then ignores the stored checkpoint, starts the cursor at `Clock.nowWallMs()` and starts with an empty tracker. The first committed tick overwrites the old checkpoint.
- **Session at the start instant.** The cursor is inclusive, so an event with exactly the start timestamp is read by the next query and opens a Session that began at the start; it is processed normally.
- **Session before the start that continues after it.** No event opens it in the new run, so it is never evaluated, however long it lasts. A later `ACTIVITY_RESUMED` after a screen off or another app opens a new Session, which is processed normally.
- **Service restarted by Android (null intent, for example after a crash or a process kill).** The persisted checkpoint resumes (requirement 4.7). This is consistent with "no Invitation from a Session that began before the Person started detection", because the checkpoint holds only events and Sessions that came after the Person's last start. Events that happened while the service was dead are read from the cursor and processed as Sessions that began after the start. There is no `BootReceiver` yet, so a reboot does not restart the service; the Person starts it again from the app, which is a Person start.
- **Note for the owner.** A resume after a very long gap (hours) reads the events of the gap and settles Sessions at the current time; only a Session that is still open at the end of the batch can receive an Invitation. If the owner prefers the strictest reading, "any restart begins at now", it is a one-line change (always `freshStart`), at the cost of losing a Session that was in progress when the service was killed. The conservative choice taken here keeps the B1 resume behavior (D2-N3). If the first committed tick of a Person start fails before saving and the process dies, a later Android restart would resume the old checkpoint (a very small window). Not verified on the device.
- **Not applied to a running service.** Pressing Start while the service already runs resets nothing.

Rules of item 2:

- The Room column `observed_app.observed` is `INTEGER NOT NULL DEFAULT 1`. `observeAll`, the count, the monitor set and the evaluation lookup read `observed = 1` only. A Threshold or preferred-Intention write on a deselected app is refused as "app not selected".
- Selecting again sets `observed = 1` and keeps the stored name (the label cache is not refreshed).
- Archiving or deleting an Intention clears it as preferred Intention on every row, deselected ones included (1.10).
- Uninstalled apps (1.9) keep their documented behavior: the row is removed (the removal itself is not built yet).
- Persisted data never holds events of a non-observed app: the checkpoint tracker drops the Sessions of an app that is no longer observed at the next tick, and the usage source maps non-observed apps to an anonymous signal.
- There is no limit on the number of observed apps in the requirements; the only counts are "at least one observed app" (1.5, 4.1, `DetectionController`), and they now count observed apps only.

The conservative choice of the "Note for the owner" (a restart by Android resumes the checkpoint; a Person start begins at now) was approved on 21 Nov 2026, see 9.7.

Related D17 and D2 notes are in sections 4.5 and 4.2. D2, D10, D12 and D17 stay OPEN. Pending device checks are listed in `docs/validation/step-b-detection-device.md`.

### 9.5 B3 part 1: Arrival, implementation choices for the owner's review (points 2, 3, 6 and 7 approved on 21 Nov 2026, see 9.7)
The owner approved B3 on 20-21 Nov 2026. DD3 (the 60-minute link rule) and A6 (Arrivals of a deleted Space are kept) are applied as already closed. D2, D10, D12 and D17 stay OPEN. The points below were not specified and were decided conservatively by the agent; each is listed for the owner to confirm or change. Built and tested on the PC, NOT verified on the device. Details: requirement notes under 9.17 and 10.16, `design.md` "Arrival as built", `docs/validation/increment-b3-arrival-device.md`.
| # | Point | Choice made |
|---|---|---|
| 1 | Acceptance timestamp | `invitation_record.responded_at_ms` of a record with `response = accepted`. |
| 2 | Same Invitation, second Arrival | Independent (unique `arrival.invitation_id`). The rule then falls back to an older accepted Invitation that still qualifies and has no Arrival; this is how the existing `ArrivalLinker` behaved. Stricter alternative: link only to the most recent one, else independent. **Approved by the owner, 21 Nov 2026 (see 9.7).** |
| 3 | Demo versus normal | Link only when the Demo flags are equal (the spec is silent). **Approved by the owner, 21 Nov 2026 (see 9.7).** |
| 4 | Clock going backwards | An acceptance stamped after the Arrival never links; the debounce uses the monotonic clock. |
| 5 | Arrival to Space reference | `arrival.space_id` with `ON DELETE SET NULL` (design.md drew "no FK"; task 3.2 asks for `SET NULL`). A null reference is "Space removed". |
| 6 | One Arrival per touch | Same Space within 5 s (monotonic) is one touch. The 5 s is PROVISIONAL (agent choice). A repeated touch still shows the "arrival noted" message. An intent restored from the recents list is ignored. The 5 s stays PROVISIONAL (approved to keep, 21 Nov 2026, see 9.7). |
| 7 | Onboarding | A Recognized tag read while the onboarding is visible records no Arrival; the Person sees "touch it again after setup". Alternative: keep the tag and record when the onboarding ends (the time would then be the end of the onboarding). **Approved by the owner, 21 Nov 2026 (see 9.7).** |
| 8 | Message | About 2 s, polite live region, no action. A touch that could not be saved says so ("could not be noted"). The F3 card is kept for every other outcome. |
| 9 | Unlinked Space | A Space with no Intention records an independent Arrival. |

### 9.6 B3 part 2: History, implementation choices for the owner's review (points 1, 8 and 12 approved on 21 Nov 2026, see 9.7)
The owner approved B3 on 20-21 Nov 2026. A6 (Arrivals of a deleted Space are kept and shown as "Space removed"), 10.8 (90 days) and RN10 (deleting the History cannot reset the limits) are applied as already closed. D2, D10, D12 and D17 stay OPEN. The points below were not specified and were decided conservatively by the agent; each is listed for the owner to confirm or change. Built and tested on the PC, NOT verified on the device. Details: requirement note after 10.17, `design.md` "History as built", `docs/validation/increment-b3-history-device.md`.
| # | Point | Choice made |
|---|---|---|
| 1 | `limit_state` on delete-all and on retention | Never touched: the daily count, the consecutive Rejections, the Pause and the last offered Intention survive (10.7, RN10, D18). The confirmation text tells the Person that the daily limit and any Pause stay as they are. Alternative: reset the counters on delete-all (rejected: it would let the limits be bypassed). **Approved by the owner, 21 Nov 2026 (see 9.7).** |
| 2 | Pending records | An Invitation with no response yet is a live Invitation, not a History entry: not listed, and neither delete-all nor retention removes it. Consequence: a pending record that never gets a response (published but never reconciled, or never published) stays until it ends. |
| 3 | Delete-all and an open Session | Delete-all removes every ended record, as 10.7 says. Residual risk: if it runs while a Session that already produced an Invitation is still open and the process then restarts, the unique Session key is gone and one more Invitation could be created for that same Session (the daily cap still applies). Alternatives: keep the records of open Sessions in delete-all too (the History would not be empty after "delete"), or add a small tombstone table (Room 8). |
| 4 | Retention and an open Session | Retention keeps a record whose Session is still open in the monitor checkpoint, so the unique Session key still blocks a duplicate. A 90-day-old open Session is practically impossible; the rule exists so the edge cannot appear. An unreadable checkpoint protects nothing. |
| 5 | Retention clock | 90 x 24 h of elapsed time before now, measured on the decision time of a record and the arrival time of an Arrival; strictly older is removed, exactly 90 days is kept. No time zone is involved, so a zone change or DST never moves the limit. |
| 6 | Retention triggers | On every return to the foreground (idempotent) and on the first committed monitor cycle of each local day. The "once per day" gate is in memory (a new process runs it again) and is reopened by a zone change. A failed run marks nothing and is retried at the next check. |
| 7 | Arrival after its Invitation was removed | Each record has its own time. An Arrival outlives its Invitation (it is later), loses the link (`ON DELETE SET NULL`) and is then listed as an independent arrival without "After an Invitation". |
| 8 | Which Intention is shown | The chosen Intention only (nothing for responses without a choice). An archived Intention keeps its text (design.md); "Intention deleted" appears only when the Intention no longer exists (10.14). **Approved by the owner, 21 Nov 2026 (see 9.7).** |
| 9 | App of an Invitation | The label stored in the Person's own Observed_App row (also when the app is deselected); otherwise "an observed app". A package name is never shown. This replaces the design.md line "falling back to the package name". |
| 10 | Wording | An Arrival was first called a "visit" in the interface; since F12 (28 Nov 2026) it is "arrival" (Llegada in Spanish). Responses: Accepted, Later, Not now, Not answered (ignored), Not shown (not delivered), Closed without an Intention. Spanish: Aceptada, Más tarde, Ahora no, Sin respuesta, No mostrada, Cerrada sin una Intención. |
| 11 | Order and ties | Time descending; at the same instant an Arrival comes before an Invitation; then the higher id first. A total order, independent of the database. |
| 12 | List cap | 1 000 newest entries (PROVISIONAL). With the daily cap of 3 and 90 days the Invitation records stay under 300; the cap only bounds Arrivals. No paging. The 1 000 stays PROVISIONAL (approved to keep, 21 Nov 2026, see 9.7). |
| 13 | Counts (10.11) | Built as `HistoryRepository.counts()` (plain numbers, computed on demand, not stored) and shown nowhere. Tested only. |
| 14 | Delete action | Shown only when the list is not empty. Dismissing the dialog (back, outside tap) is the same as Cancel. |
| 15 | Property 23 (task 10.7, optional) | Not written as a numbered property. The order, no-loss and no-duplicate rules are covered by seeded property-style tests in `HistoryTest`. |
| 16 | Demo | Only the "Demo" label on records and Arrivals made in Demo_Mode. No Demo limits profile and no Demo value was changed here; the profile was approved on 21 Nov 2026 and built afterwards (see 9.7). |

### 9.7 Demo limits profile and minor decisions approved by the owner (21 Nov 2026). Status: APPROVED; the profile is built and tested on the PC, NOT verified on the device
The owner approved on 21 Nov 2026 a limits profile that applies ONLY while Demo_Mode is on (requirement 11.7, task 11.2). D2, D10, D12 and D17 stay OPEN. Nothing here was run on the device.

| Item | Approved value or rule |
|---|---|
| Daily cap | 6 Invitations per day (D18 range 1 to 6). Normal mode keeps 3. |
| Quiet hours | 04:00 to 05:00, a one-hour window that does not cross midnight (the D18 minimum of 1 hour). Start included, end excluded, as in 8.4. Normal mode keeps 22:00 to 08:00. |
| "Later" | The fixed 60-minute Pause, unchanged. |
| Consecutive Rejections | 3, the same rule as in normal mode. |
| Counters | A separate Demo LimitState (daily count, consecutive Rejections, Pause). Invitations decided while Demo_Mode is on read and write only the Demo state; while it is off, only the normal state. A response follows the Demo flag of its record, not the mode at the moment of the tap. Turning Demo_Mode on or off never copies, resets or merges counters. Stored in its own table demo_limit_state (Room 7 to 8, additive, no destructive migration); the normal limit_state row is not read, altered or copied by the migration. |
| Reset | A visible action "Reset demo limits" in Settings, available only while Demo_Mode is on, with a confirmation (Cancel / Reset) and a neutral message. It clears only the Demo state. It never deletes History records, Arrivals, Intentions, Spaces, observed apps and their configuration, tags, or the normal limit state. A failure informs and keeps the state. |
| Where the values live | Injected parameters (DemoLimitsProfile, LimitProfiles) built in AppContainer from DomainDefaults; validated by the same rules as 8.10 and 8.11 (the profile is refused outside the D18 ranges). The limits are never disabled. The profile only affects the demonstration. |

Minor decisions approved by the owner on 21 Nov 2026 (they move from "for review" to "approved" in 9.4 to 9.6):

| # | Decision | Where |
|---|---|---|
| 1 | Keep the checkpoint when Android restarts the service. | 9.4, note for the owner |
| 2 | The cursor starts at "now" on a Person start. | 9.4, item 1 |
| 3 | Later Arrivals stay independent (one Arrival per Invitation; the next one is independent). | 9.5, point 2 |
| 4 | Link an Arrival to an Invitation only when their Demo flags are equal. | 9.5, point 3 |
| 5 | No Arrival is recorded while the onboarding is on screen. | 9.5, point 7 |
| 6 | Delete-all and retention do not reset the limits. | 9.6, point 1 |
| 7 | An archived Intention keeps its text in the History. | 9.6, point 8 |
| 8 | The Arrival debounce of 5 s is kept as PROVISIONAL (not measured). | 9.5, point 6 |
| 9 | The History list cap of 1 000 is kept as PROVISIONAL. | 9.6, point 12 |

Owner decision of 22 Nov 2026 (Arrival haptic confirmation). The owner approved a brief haptic confirmation when an Arrival is recorded successfully. This reverses his earlier "no vibration" answer for the Arrival; that earlier answer is recorded here as SUPERSEDED. Conditions: it fires only after the Arrival was saved and the card state is set; one short vibration through the standard system haptics (`View.performHapticFeedback`, `CONFIRM` on API 30 and later, `CONTEXT_CLICK` on API 29, no flags, so the Person's touch-feedback setting is respected); no custom `VibrationEffect`, no `Vibrator`, no sound, no extra notification; the card stays about 2 s; the polite live region is the only announcement; no haptic for any other outcome; once per recorded Arrival; NO `VIBRATE` permission (the closed list of 13.3 is unchanged; if it were needed the work stops and is reported). Suppression by silent mode, Do Not Disturb or touch vibration off is left to the system. It applies to the Arrival confirmation only: the Invitation channel keeps no sound and no vibration. Built and tested on the PC, NOT verified on the device (`docs/validation/increment-b3-arrival-device.md`, A19 to A22). D2, D10, D12 and D17 stay OPEN.

Owner decision of 28 Nov 2026 (F10, after the P0 device review): the Arrival card time changed from about 2 s to about 3 s (`DomainDefaults.ARRIVAL_MESSAGE_MS` = 3 000 ms, so the haptic delivery window follows) because 2 s was too short to read while holding the phone to the tag. The card is now an overlay at the bottom of the Spaces screen and no longer pushes the content. It is still transient, has no close action, no sound and does not show the Intention. Not verified on the device. D2, D10, D12 and D17 are untouched.

### 9.8 Visual direction: approved on 28 Nov 2026 and still pending. Status: documents only; nothing was verified on the device

**Approved by the owner on 28 Nov 2026:** D26 (Bosque palette replaces D25; green action; `contornoCampo`; decorative nav indicator), D27 (fonts), D28 (landscapes), D29 (weekly reflection STRETCH, P2, not built), D30 (five destinations), D31 (phases P0, P1, P2). See 4.14 and the decision table.

**Still PENDING (NOT approved; not applied; the current behavior or wording stays):**

| # | Item | What stays meanwhile |
|---|---|---|
| 1 | Vocabulary "Llegada" (Spanish) and "Arrival" (English) instead of "Visita" and "Visit". **APPROVED and IMPLEMENTED on 28 Nov 2026 (F12)**, no longer pending | Every user-visible string, test and document uses Arrival / Llegada; PC only, NOT verified on the device |
| 2 | Sentence-case string changes | The current capitalization |
| 3 | "Watched apps" wording in English | "Observed apps" |
| 4 | Collapsing the History with "x N" (recommended: no) | Each Invitation and each Arrival is its own entry |
| 5 | Detection icon as a light disc instead of an eye (agent choice, pending review; the eye is already forbidden) | The light disc is the conservative default |
| 6 | Showing the Intention on the Arrival card | NOT shown (current behavior, kept) |
| 7 | Pinned Intention on Home (not built) | Home shows the most recently created active Intention |
| 8 | Logo, splash and adaptive icon | Blocked until a logo is approved |
| 9 | Exceptions to the forbidden words ("no bloquea nada", "límites diarios") | Current texts |
| 10 | Scope label (MVP or STRETCH) of the P1 items | They follow the cut line of the steering, section 16 |

D2, D10 and D12 stay OPEN (D17 was CLOSED by the owner on 29 Nov 2026, see 4.5). The decision table above is the authority for D26 to D31.

### 9.9 Rato MVP: approved scope and pending points (28 Nov 2026). Status: documents only; nothing was verified on the device

**Approved by the owner on 28 Nov 2026:** D32, the Rato MVP scope (Arrival, start a Rato, active Rato, end the Rato, History) with the exclusions of Rato v2 / FUTURE. See 4.15 and the decision table.

**Still PENDING (NOT approved; each is listed with its recommendation in 4.15 and in `docs/rato-reconciliation.md`):** D32-N1 (English label and code name), D32-N2 (Arrival card with actions), D32-N3 (the duplicate steering file `visual-design (2).md`; untracked; not touched), D32-N4 (Invitations suspended, including Demo_Mode), D32-N5 (Rato under 60 s), D32-N6 (tag of another Space), D32-N7 (combined History row), D32-N8 (Home), D32-N9 (time risk and the forgotten Rato), D32-N10 (wording), D32-N11 (data model), D32-N12 (which Intention), D32-N13 (end by tag versus 9.4), D32-N14 (name copies and privacy), D32-N15 (Demo flag), D32-N16 (confirmation at the end), D32-N17 (the screen is a route).

D2, D10 and D12 stay OPEN (D17 was CLOSED by the owner on 29 Nov 2026, see 4.5).
