# Current status (updated 29 Nov 2026; the sections below it are the previous state)

The newest dated section below (the first one) wins. Older sections are historical and may say that Increment E was not started or not committed. The 16 Nov section below describes the state before the B2 device check; where it says "NOT VERIFIED", the 20 Nov section and `docs/validation/step-b-detection-device.md` supersede it.

## Visual identity integrated (1 Dec 2026, code unfrozen only for this; verified by eye by the owner on the Motorola on 1 Dec 2026, monochrome N/A)
- **What:** D33 (owner, 1 Dec 2026). Symbol C from `branding/` as the adaptive launcher icon (background `#0E1B20`, symbol `#8ED1AA`, light dot `#BBA9F0`, monochrome layer for Android 13+) and as the splash (option B: `androidx.core:core-splashscreen:1.2.0`, approved by the owner). The top-bar wordmark stays the text "FUGA" in Figtree 600. `assets/brand/fuga-mark-concept.png` is not used.
- **Resources:** `ic_launcher_foreground`, `ic_launcher_monochrome` (108 dp; scale 0.66, translate 22.32, 21; the symbol fits a circle of 25.08 dp radius inside the 33 dp radius of the 66 dp safe zone), `ic_splash_symbol` (288 dp canvas, scale 2.0, translate 48, 44; radius 76 dp inside 96 dp), `colors.xml`, `mipmap-anydpi/ic_launcher*.xml`, theme `Theme.Fuga.Starting` (parent `Theme.SplashScreen`, `postSplashScreenTheme` = `Theme.Fuga`, the existing app theme), `installSplashScreen()` before `super.onCreate()`. Manifest: `icon`, `roundIcon` and the activity theme only; permissions identical, no INTERNET.
- **Tests on the PC:** `:domain` 334, `:app` 1048, 0 failures (new: `BrandingResourcesTest`, `AdaptiveIconGeometryTest`, `SplashStartupTest`); debug and unsigned release assemble; lint 0 errors, 10 warnings (the missing-launcher-icon warning is gone); privacy-check OK. aapt2: package `com.fuga.app`, versionName 1.0.0, versionCode 1, release not debuggable, same permission list, no INTERNET.
- **Device result:** the owner verified it by eye on the Motorola on 1 Dec 2026 (debug build `0b93084`, APK SHA-256 `683F2DE807C4DFABFBF7D778C975466E7CBD5A683587363D689997894E1D959B`): launcher icon, shape, splash, transition and top bar PASS; the monochrome icon is N/A (the owner's launcher offers no themed icons; the resource exists in the APK but could not be seen; not a failure). See `docs/validation/brand-device-check.md`.
- **Signed APKs (1 Dec 2026, read-only verification):** the owner created the keystore (`C:\Users\USER\.fuga-signing\fuga-release.jks`, alias `fuga`, two copies, one off the PC) and signed both APKs from commit `e278336` (same code as the approved build `0b93084`), in `C:\Users\USER\fuga-release\`. `fuga-1.0.0.apk`: SHA-256 `9DA8BD1FE04637D897FDA21145B844F5A46C3FF40483F37B9384195BE2D4BDA4`. `fuga-demo-feed-0.1.0.apk`: SHA-256 `88473D36AD93C93014819F115FEFF6A3B0330871B5039C7228BFC9C9395D8C17`. Same signer certificate (SHA-256 `638fbdd8e898e515e6c80753d4d8031e4270a8d6ed7694b3b75610b71998aa2a`), not debuggable, no INTERNET. The `.idsig` is not attached. Details: `docs/release-signing.md`, "Signed APKs (1 Dec 2026)".
- **Next step (pending the owner's confirmation):** clean install of the signed release on the phone (it deletes the app data; not authorized yet) and the Release `v1.0.0` (tag and upload; the repository stays private until then).

## Corrections of 29 Nov 2026 (code unfrozen for three owner-approved fixes; visual parts NOT VERIFIED ON DEVICE)
- **What:** (1) D17 option B: the Invitations channel is now `invitations_v2` at HIGH importance with no sound, no vibration and no lights; the old channel `invitations` is migrated once (blocked stays blocked, hand-changed settings are copied, untouched becomes HIGH) and is never deleted. (2) F4: in light theme the Claro disc uses `primario` at 40 % / 18 % instead of white at 85 % / 40 %. (3) Language-change flicker: reproduced exactly by the owner (only from "System language" to a concrete language), investigated again with the phone, cause NOT established with evidence, no code change.
- **Last build:** `:domain:test` 334, `:app:testDebugUnitTest` 1036, 0 failures; debug and unsigned release assemble; lint 0 errors / 11 warnings; privacy-check OK. Installed over the existing debug build on the Motorola (no uninstall); DataStore identical before and after.
- **Verified on the phone (by `dumpsys`, before the owner's visual check):** `invitations_v2` exists with importance 4 and no sound or vibration; `invitations` still exists (importance 3); with POST_NOTIFICATIONS revoked the app does not crash and Home shows the notifications notice; permission restored.
- **Verified by eye by the owner (29 Nov 2026):** D17 option B (the Invitation peeks in for a few seconds without sound or vibration, then stays in the shade, does not repeat in the same session; with Do Not Disturb it only stays in the shade) and F4 (light-theme disc visible, stronger active than stopped, calm; dark unchanged). **F13, language-change flicker (dark flash only when changing from "System language" to a concrete language): ACCEPTED FINDING, option A, owner decision of 29 Nov 2026.** Minor visual limitation associated with Android; the `windowBackground` mitigation is neither tested nor implemented. No Activity recreation and no FUGA internal failure were observed (the only difference is the system message `PackageConfigPersister: App-specific configuration not found`). It is not among the main limitations in Devpost, README or the Release notes. Details in `docs/validation/final-device-round.md`.
- **Open decisions:** D2, D10 and D12. D17 and F4 were CLOSED by the owner on 29 Nov 2026. The old channel `invitations` is KEPT for this delivery (not deleted; no further migration or channel change). Functional development is FROZEN.
- **Unsigned release APKs pre-check (29 Nov 2026, read-only):** results in `docs/release-signing.md`. The delivery plan is `docs/delivery-runbook.md`.
- **See:** `docs/delivery-state.md`.
## Rato MVP reconciliation (28 Nov 2026, documents only)
- **What:** the owner approved the Rato MVP scope (decision D32): Arrival, start a Rato, active Rato, end the Rato, History. Rato v2 / FUTURE (not built): reminder, 12-hour close, notes, hide the time, notification, weekly phrase, statistics, pause, Space change, advanced restart recovery, categories, goals, streaks. New: requirement 18, "Rato (MVP) as designed" in `design.md`, D32 and the pending list D32-N1 to D32-N17 in `decisions.md` (4.15, 9.9), tasks 20.1 to 20.15 (phases R1, R2, R3, none ticked), `docs/rato-reconciliation.md`, status block in `.kiro/steering/rato-spec.md` and Rato sections in `.kiro/steering/visual-design.md`.
- **Not done:** no code, resources, Gradle, tests or phone were touched; nothing is built or verified. The English label, the Arrival card with actions, Home with a Rato, the under-60 s rule and the other pending points wait for the owner (recommendations are in the reconciliation document). `visual-design (2).md` is a second steering file with superseded rules; it was not modified, moved or committed (D32-N3).
- **Time:** about 14 to 18 hours of work against about 4 working days; cut line in the reconciliation document, section g.
## Task 8.7 Limits and Pause settings done on the PC (device check not done)
- Settings has an "Invitation pace" / "Ritmo de las invitaciones" section for the normal profile: daily cap 1 to 6, quiet hours in a dialog (crossing midnight allowed, 1 to 12 hours, start different from end), refusals explained next to the field with the old value kept, fixed text for "Later" (60 min) and the 3-answer spacing, a row "Thresholds per app" to Apps, and "Restore defaults" with a two-option dialog. Person-chosen Pause (15 to 240 minutes or until the end of the day) with cancel; Home shows a quiet line "Invitations paused until HH:mm" / "until tomorrow" with a text cancel action.
- Storage: DataStore keys `limits_daily_cap`, `limits_quiet_start_min`, `limits_quiet_end_min` (invalid stored set gives the defaults, never clamped); the Pause uses the existing `limit_state.paused_until_ms` of the normal row only. The planner reads the stored settings; the Demo profile, its counters and the History are never touched by these settings. No Room migration, no new dependency, no new permission.
- Tests: domain 295, app 856, 0 failures; lint 0 errors. NOT verified on the device: the checks are listed in `docs/validation/p0-visual-device.md`. Changed expectation: the Settings body text (`body_settings`) no longer says limits "will appear here".

## Task 19.13 Landscape selector in Settings done on the PC (device check not done)
- Settings has a "Landscape" / "Paisaje" section (separate from Theme) with round 48 dp swatches for Bosque and Mar, each drawn from its own tokens in the current mode, with the name below, a check on the selected one and radio semantics in a selectable group. Choosing one stores the `landscape` key and recolors the app live. The names are proper names and stay "Bosque" and "Mar" in English and Spanish. Páramo and Atardecer are not shipped. Not done: look, TalkBack and 200 % font on the device.
## Task 19.10 Mar Landscape done on the PC (device check not done)
- `Landscape.MAR` with the 15 roles in dark and light, the values of `design.md` (equal to the steering). `ContrastTest` now covers Bosque and Mar: 26 pairs in 4 combinations all pass, ratios equal to the design table within 0.011; smallest Mar ratios by type: text 10.59, soft text 5.73, label on primary 6.59, label on soft primary 8.14, primary as text 5.60, primary icon on soft primary 5.05, Intention 5.56, error 5.37, field border 3.16, focus border 5.60 (calculation, not a measurement on a screen). The selector comes in 19.13, so Mar cannot be chosen in the app yet. Not done: look on the device.
## Task 19.9 Landscape setting and persistence done on the PC (device check not done)
- DataStore key `landscape` (enum name; missing or invalid gives BOSQUE), `SettingsStore.landscape` flow and `setLandscape`, `Initial.landscape` read in the start-up read, `LandscapeHolder` (same pattern as `ThemeModeHolder`) and `FugaTheme(darkTheme, landscape)` in `MainActivity`, so the first frame already has the stored Landscape. Independent from `theme_mode`; nothing in `:domain`, detection, NFC, Invitations, Arrivals or History changed. Only BOSQUE exists until 19.10, so the live-change test only proves the holder drives the theme; the Mar live test comes with 19.10 and 19.13. Not done: no selector yet, no look on the device.
## Release build type prepared (28 Nov 2026, PC only)
- **What:** release signing is read from outside the repository (env FUGA_KEYSTORE_* or a properties file path); with no data the release builds unsigned. versionName is now 1.0.0 (versionCode stays 1). No keystore exists yet; the owner creates it later. A release signed with a new key cannot be installed over the debug build, and uninstalling deletes the data (see `docs/release-signing.md`).
## Delivery docs prepared (28 Nov 2026)
- **What:** documents only. `README.md` rewritten, and new `docs/kiro-usage.md`, `docs/demo-video-script.md` (target 2:30), `docs/demo-data-cleanup.md` and `docs/delivery-checklist.md`. No code, Gradle, keystore, password, phone or data was touched, and no cleanup action was executed (each needs the owner's approval).
- **Checked (read-only):** `git check-ignore -v .kiro` prints nothing; `git ls-files .kiro` lists 15 files; the repository URL returns HTTP 404 when logged out (private); `LICENSE` is tracked. Build results on disk: `:domain` 286 and `:app` 801 tests, 0 failures (they may predate HEAD).
- **Not done / owner:** make the repository public and confirm the Apache-2.0 detection, GitHub About text, signed release APK and GitHub Release, recording and YouTube upload, Devpost form, TalkBack and other device checks. The README has no Release or video link yet.
## F8 Landscape Claro and edge-to-edge backgrounds (28 Nov 2026, PC only)
- **What:** owner-approved. In compact height the Claro is 30 % of the window height (96 to 140 dp; portrait 220 dp), the side rail background and Home's Claro reach the window edges (cutout, status bar, gesture bar) while items and text stay inside the insets, and Home's column starts at the left with a 20 dp margin. Insets are tested by simulation. Not verified on the device; physical checks for F1 to F12 are listed in `docs/validation/p0-visual-device.md`.
## F11 History day headings, clearer rows, overflow in the header (28 Nov 2026, PC only)
- **What:** owner-approved. Day headings (Today / Yesterday / full date, pure `groupByDay` in `:domain`), rows with a glyph, time in `textoSuave`, Fraunces names and violet Intention, dividers, the kebab on the title row. Order, retention, deletion and the one-sentence TalkBack row are unchanged. Not verified on the device.
## F9 Spaces rows (28 Nov 2026, PC only)
- **What:** owner-approved. Rows separated by a divider, names in Fraunces, linked Intention in violet with the sprout, Rename / Change Intention / Delete in the row overflow menu (and as custom actions), quiet "NFC is on" line instead of the card. No logic or string change. Not verified on the device.
## F12 Visit/Visita becomes Arrival/Llegada (28 Nov 2026, PC only)
- **What:** owner-approved. Every user-visible string now says Arrival (EN) / Llegada (ES): 10 strings per language (history kind label, arrival noted, not saved, setup-open, kept on Space delete, History body and empty body, delete body, demo reset body, and a comment). Tests and documents that quote the texts were updated; a new test fails if any string contains visit or visita. Historical validation records keep what the app said at the time. Not verified on the device.
## F10 Arrival card about 3 s, as a bottom overlay (28 Nov 2026, PC only)
- **What:** owner-approved. The Arrival card lasts 3 000 ms (was 2 000) and is drawn over the Spaces screen at the bottom, so the list no longer jumps. Not verified on the device.
## F1 "Configure later" no longer reopens the onboarding (28 Nov 2026, PC only)

- **What:** owner-approved fix F1. "Configure later" stores `onboarding_deferred` (DataStore, default false), so later launches go to Home; a kill mid-way still resumes at the first unresolved step. Home's "Continue setup" row and a new Settings entry (shown only while steps are pending) reopen the onboarding at the first unresolved step. No new strings, steps, screens or Room change. Details: `docs/validation/p0-visual-device.md` ("Fixes after the review"); note under requirement 2.8.
- **Not done:** nothing was verified on the device.

## F5, F6, F7 quiet setup row, quiet battery notice, top bar over the Claro (28 Nov 2026, PC only)

- **What:** owner-approved. F5: "Continue setup" is a quiet row (whole row a button, at least 48 dp, "N of M"), never the filled action; Home has no filled button while detection is active and only setup or battery is pending. F6: the battery notice is one line plus a text action, and the full explanation (base surface) only when detection is `RESTRICTED` or stopped by the system (`SYSTEM_STOPPED`) and the exemption is not granted. F7: on Home the top bar is transparent and the Claro starts at the top of the window; other screens keep the opaque bar. Added beyond the request: the bar turns opaque once Home scrolls, and with the Demo banner on the Claro stays below the bar. Details: `docs/validation/p0-visual-device.md` ("Fixes after the review").
- **Not done:** nothing was verified on the device.

## F2, F3, F4 detection chip and Claro light (28 Nov 2026, PC only)

- **What:** owner-approved. The detection chip keeps one icon (the light-disc glyph) and no dot. The Claro disc is now `primario` at 45 % / 18 % (active / stopped) in dark and `superficieElevada` at 85 % / 40 % in light; a test checks the disc center is lighter than the sky and active is brighter than stopped. No string, logic or animation change. Details: `docs/validation/p0-visual-device.md` ("Fixes after the review").
- **Not done:** nothing was verified on the device.

## P0 device review (28 Nov 2026)
- **What:** owner-guided look at build 6d3dc7d on the Motorola Edge 60 Fusion (Android 16), 07:46 to 08:28, installed with `adb install -r` (data kept). Full record: `docs/validation/p0-visual-device.md`. No code, resource, test or Gradle change was made.
- **Verified:** database identical before and after (user_version 8, integrity ok); no crash; Home in dark and light theme; detection light stopped versus active; English; 200 % font (visual); landscape (visual); one tag touch read twice gave exactly one Arrival (5 s debounce); full Demo_Mode flow (Invitation, linked Arrival, History). The owner's reaction to Home was very positive.
- **NOT VERIFIED:** TalkBack (declined for time; A21 and Home/empty-state order pending); rotation during an Arrival; the 900 ms ring duration (not measured). Task 19.8 is NOT ticked.
- **Provisional owner decisions:** bottom bar 80 dp; no Undo; battery notice stays on Home; "Llegada" / "Arrival" approved and implemented (F12, 28 Nov 2026).
- **Findings for approval:** F1 onboarding reappears; F2 duplicated circles in the detection chip; F3 stopped light too faint; F4 light-theme disc reads as a smudge; F5 "Continue setup" dominates Home; F6 battery notice too dominant; F7 top bar not transparent; F8 landscape (tall Claro, offset content, backgrounds not edge-to-edge); F9 Spaces rows and styling; F10 Arrival card too short and layout jump; F11 History rows, length, grouping, styling; F12 vocabulary pending.
## Task 19.7 Space and detection icons done on the PC (device check not done)
- FugaIcons.NfcTagOutlined/Filled (Space: dot plus two arcs; navigation, Home space chip) and LightDiscFull/LightDiscDim (detection chip via `detectionGlyph(status)`: full when active, dim with outline otherwise). Not an eye; the disc is the agent's choice pending the owner's review. No logic or string changes. Not done: look on the device.

## Task 19.6 arrival ring done on the PC (device check not done)

- spaces/ArrivalRing.kt: decorative ring in primario inside the existing Arrival card, expands once and settles in 900 ms (FastOutSlowInEasing, no bounce), once per notice, already settled with reduced motion; FugaIcons.ArrivalRing glyph. Card time (2 s), text, live region, haptic and debounce unchanged; the card does not show the Intention. Not done: NFC read, vibration and TalkBack on the device.

## Task 19.5 sprout, ridges and empty states done on the PC (device check not done)

- core/ui/FugaIcons.kt: own ImageVector sprout (outlined and filled) and ridges, 24 dp viewport, 1.75 stroke, round caps and joins. The Intentions destination uses the sprout (filled selected, outlined unselected); the heart is gone from main sources. EmptyState shows the ridges at 96 dp in primario at 40 %, decorative; existing strings kept. No padlock was in use. Not done: both languages on the device.

## Task 19.4 the Claro and the Intention-protagonist Home done on the PC (device check not done)
- **Done:** `core/ui/Claro.kt` draws the sky, three fixed ridges and a light disc on a Canvas. The disc follows the local time from `AppContainer.clock` and its zone, and is recomputed when Home is shown and every 15 minutes. The light fades over 400 ms (0 ms when the system animation scale is 0), and the Claro is hidden from TalkBack. Home order: Claro, protagonist Intention in Fraunces (the active Intention with the highest id) with a Space chip when one is linked, detection state chip (polite live region) with one line and its action, pending rows, then the other active Intentions as read-only rows. With no Intention, Home shows the "Start with an intention" empty state. The `home_nointention_*` strings were removed (unused).
- **Not done:** the top bar is not transparent over the Claro yet; the battery hint stays on Home (moving it to Settings is an owner item); no look check on the phone (light, dark, ES, EN, 200 % font, TalkBack).

## Task 19.3 surfaces, chips and action hierarchy done on the PC (not ticked: 72 dp bar and Undo open)
- **Done:** shared components in `core/ui/Components.kt` (`IntentionSurface`, `BaseSurface`, `ListRow`, `StateChip`, `PrimaryAction`, `SecondaryAction` tonal, `OutlinedAction` for Stop detection only, `TertiaryAction`, `DestructiveDialogButton`, `OverflowMenu`, field colors and `FieldErrorMessage`); role palettes in `core/theme/ComponentPalettes.kt`; shapes in `Shapes.kt` (12/16/20/28 dp); navigation colors with filled selected and outlined unselected icons. Delete moved into overflow menus on Intentions, Spaces and History (also custom actions for TalkBack); the three delete dialogs use the destructive button. `SurfaceRole` maps onto the surface types (`Surfaces.kt`).
- **Not done (needs the owner or the device):** the navigation bar stays at the Material 80 dp (72 dp needs the insets handled by hand and there is no device check of two-line labels at 200 % font); no Undo snackbar (behavior change); the chip is not on Home yet (19.4); Fraunces is not applied to Intentions yet (19.4 and 19.6); TalkBack and 200 % font on the phone.

## Task 19.2 Bosque tokens, FugaTheme and ContrastTest done (PC only)
- `PaletteTokens` (15 roles, Bosque dark and light, `Landscape` enum with only BOSQUE), `FugaColors` through `FugaTheme.colors` and `MaterialTheme.fugaColors`, Material 3 scheme mapped (the mapping is a 19.2 decision documented in `FugaTheme.kt`, since design.md does not define it). D25 values are gone from main sources. `ContrastTest` covers the 26 pairs of design.md in both modes. Pass-1 surfaces map onto Bosque (Neutral, State, Setup = superficie; Intention = intencionContenedor); the redesign is 19.3. Device checks (Accessibility Scanner, eye) remain manual.

## Task 19.1 fonts and typography done (PC only)
- **What:** Figtree (static 400, 500, 600) and a static Fraunces (400, SOFT 100, WONK 0, opsz 28) in `res/font`; OFL notices in `assets/licenses`; `FugaTypography` (scale of the visual direction, Figtree mapped into `MaterialTheme.typography`, Fraunces through `MaterialTheme.fugaText`, not used by any screen yet); `docs/fonts.md` has sources, commands, glyph coverage and sizes.
- **Not done:** the device glyph check (ñ, tildes, ü, ¿, ¡) is manual. Colors (19.2) and screens (19.4 on) are unchanged.
## Visual direction approved (28 Nov 2026), docs updated, P0 next
- **What:** the owner approved the visual direction decisions D26 to D31 on 28 Nov 2026. This step changed documents only: `decisions.md` (D25 marked SUPERSEDED, new D26 to D31, section 4.14 and 9.8), `requirements.md` (17.8 to 17.10 amended, 17.15 to 17.18 and 10.21 to 10.22 added, new decision rows), `design.md` (complete token tables for 4 landscapes x 2 modes, contrast matrix, typography, landscape persistence, the Claro, surfaces and actions, Arrival ring, icons, navigation), `tasks.md` (12.5 marked superseded, new task 19 with 19.1 to 19.21), `.kiro/steering/visual-design.md` and `docs/visual-direction-review.md`.
- **Decisions:** Bosque replaces D25 (green = action and state, violet = Intention only); Figtree and static Fraunces packaged locally (SIL OFL 1.1); landscapes Bosque, Mar, Páramo and Atardecer are separate from Theme mode (persisted, live, no logic impact, no dynamic color); weekly reflection is STRETCH, P2, not built; navigation stays at five destinations; phases P0, P1, P2.
- **Contrast:** a script (calculation, not a measurement on a screen) checked 26 pairs in 8 combinations; all pass. The smallest ratios: field border 3.13:1, primary icon on soft primary 4.93:1, error 5.14:1. One value differs from the first proposal: the dark field border of Bosque (`#548393`, was `#4D7685`) and Mar (`#5A869A`).
- **Next:** P0, test-first, one commit per task 19.1 to 19.7, then the checkpoint 19.8. The first code commit updates `ContrastTest` and the theme tests.
- **Not done:** no app code, resources, Gradle or tests changed; the device was not touched; nothing was verified on the device. D2, D10, D12 and D17 stay OPEN.
- **Still pending owner approval (not applied):** sentence-case string changes; "Watched apps" wording; History "×N" collapsing (recommended no); detection icon as a light disc instead of an eye (agent choice pending review); Intention on the Arrival card (not shown); pinned Intention on Home (not built); logo, splash and adaptive icon (blocked); forbidden-word exceptions; MVP/STRETCH label of the P1 items.
## Visual pass 1 adjustments (PC only)
- **What:** on Home, "Stop detection" is now an outlined (secondary) action while detection is active, so an active state has no filled button. The other Home states keep exactly one filled action (start, configure, allow, continue setup, or the Intention and app actions). Button behavior, detection, NFC, Arrival, Invitations and History logic are unchanged. `DestinationsReachableTest` no longer triggers the new lint warning: the compact mode is passed in per test instead of read from `LocalConfiguration`.
- **Tests on the PC:** `:domain` 280, `:app` 653, 0 failures, 0 errors; `lintDebug` 0 errors, 11 warnings (same as before the visual pass; the 12th warning is gone); privacy-check OK. `HomeStatesTest` asserts that the active state has no primary action and that Stop is present, clickable and at least 48 dp.
- **Not done:** the logo, no new dependency, animation, permission or string.
- **NOT verified on the device. The device was not touched in this step** (no adb, no install, no settings). Checks are in `docs/validation/visual-pass-1-device.md`; A19 to A22 remain PENDING.

## Visual pass 1 (PC only)
- **What:** tonal surface roles and icon-led states on Home, plus empty states for Intentions, Spaces and History. Details, tokens and ratios: `docs/visual-direction.md` ("Implemented in the first visual pass"). Home keeps what it showed and what its buttons do; each state now has exactly one filled action.
- **Tests on the PC:** `:domain` 280, `:app` 653, 0 failures; `lintDebug` 0 errors, 12 warnings (was 11: one new `ConfigurationScreenWidthHeight` in a test that copies an existing pattern); privacy-check OK. New tests: `HomeStatesTest`, `EmptyStatesTest`, `VisualPassStringsTest`, `DestinationsReachableTest`, and surface pairs in `ContrastTest`.
- **Not done:** the logo (not approved), other screens, any new data on Home. No dependency, animation, permission or string was added.
- **NOT verified on the device. The device was not touched in this pass.** Physical checks and the still pending A19 to A22, Arrival card about 2 s, app-closed read and rotation during Arrival are listed in `docs/validation/visual-pass-1-device.md`.
## Update 22 Nov 2026: Arrival haptic confirmation, built and tested on the PC, NOT verified on the device
- **Owner decision (22 Nov 2026):** a brief haptic confirmation when an Arrival is recorded successfully. It reverses his earlier "no vibration" answer for the Arrival (recorded as superseded in `decisions.md` 9.7). The Invitation channel keeps no sound and no vibration. D2, D10, D12 and D17 stay OPEN.
- **Built:** `ArrivalFeedback` (interface) called by `SpacesController` once, right after the card state is set, only for `ArrivalResult.Recorded`; `HapticArrivalFeedback` (platform, owned by `AppContainer`) is a one-shot: consumed when delivered, attached by `SpacesScreen` through its view, and kept for the first screen when FUGA is launched from a closed app (dropped after the 2 s card time). It uses `View.performHapticFeedback` with `CONFIRM` (API 30 and later) or `CONTEXT_CLICK` (API 29), no flags, so the touch-feedback setting is respected. No `VIBRATE` permission (closed list of 13.3 unchanged), no `Vibrator`, no custom effect, no sound, no extra notification, no extra announcement call; the polite live region stays. Card time unchanged (2 000 ms). No new strings.
- **Tests on the PC:** `:domain` 280, `:app` 623, 0 failures; `lintDebug` 0 errors, 11 warnings (unchanged); privacy-check OK. New: `SpacesArrivalFeedbackTest` (once on Recorded, after the card; zero for unregistered, invalid, incomplete, repeated, SpaceMissing, NotSaved, onboarding, registration wait; one for a duplicate delivery; none on recreation), `HapticArrivalFeedbackTest` (one-shot, no replay, closed-app wait and drop, constants, no flags), `SpacesArrivalHapticScreenTest` (once, no repeat on recomposition, one polite live region with the text once). `SpacesArrivalNoticeTimingTest` and `SpacesArrivalNoticeVisibilityTest` unchanged and green; `ManifestPermissionsTest` unchanged and green.
- **NOT verified on the device:** the vibration itself, TalkBack announcing once, and the behavior with silent mode, Do Not Disturb or touch vibration off (A19 to A22 in `docs/validation/increment-b3-arrival-device.md`).
## Update 21 Nov 2026: B3 Arrival message follow-up, Motorola validation round

- **Scope and build:** short non-destructive round on the already installed build ed403ca (code 7b70032, Room 8), Motorola Edge 60 Fusion, Android 16. No visual direction document was prepared and G/H were not started. All ADB output was redirected to `.validation-scratch`; database copies were read-only. No system clock or time zone was changed.
- **Read-only baseline:** the device answered ADB and Room reported `user_version` 8, integrity `ok`, and zero foreign-key violations. The run began with the owner-reported end state of 4 Invitations and 1 linked Arrival. No deletion, reset or migration was performed.
- **Arrival reads:** with FUGA visible on Spaces, one read of Space 1 added one Arrival. With FUGA on another screen, one read added one Arrival and returned FUGA to the app. With FUGA in the background and not force-stopped, one read added one Arrival and restored FUGA to the foreground. Two reads within 5 seconds added one new Arrival for the pair, confirming the observed debounce behavior. One read followed immediately by rotation added one Arrival and did not create a rotation duplicate. The final read-only copy reported 6 Arrivals total, exactly 1 with an Invitation link, 4 Invitations, and one normal plus one Demo limit row. The Arrival schema contained no token, hash, package, text or name field; no raw usage-event table was present. Existing limit and Invitation counts were not changed by the reads.
- **Neutral message finding:** the neutral Arrival message was **NOT VERIFIED** in this round. UIAutomator dumps taken before and after the reads, at approximately 250 ms and 3 s after the first read, contained no matching message, Snackbar, toast or live-region marker. The current implementation presents the message as a Compose card with a polite live region and removes it after the injected approximately 2-second duration; it is not a notification. The most likely explanation for the missing observation is that the transient card had expired before the dump after the manual NFC action, especially when the background read first had to bring FUGA forward. This is a timing/observation cause only, not proof that the code failed to publish. The text was not changed.
- **Accessibility and optional checks:** TalkBack was initially off and was not enabled; therefore announcement behavior is **NOT VERIFIED**. Font scale was 1.0 and was not changed; 200% behavior is **NOT VERIFIED**. Unregistered tag was **SKIPPED** because no known safe test tag was available. Expiry, notification dismissal, not-delivered and normal 15-minute checks are **PENDING**; no Demo notification test was run in this round.
- **Restoration:** FUGA was brought back to the foreground. Detection remained off, Demo_Mode remained off, notifications and accessibility settings were not changed, and no Space, History, Intention or Demo reset action was performed. The final observed device date was 2026-11-21. No crash, migration or integrity anomaly occurred.

## B3 main flow device validation
- **Observed on 22 Nov 2026:** the owner completed onboarding with Configure later, associated the demo feed with the approved Intention, enabled Demo_Mode, started detection, and received a Demo Invitation after the Demo threshold. Options showed the approved Intention, Other options, Later and Not now; selecting the approved Intention showed the confirmation screen, which the owner closed to Home.
- **Arrival and History:** the owner read the registered tag for Space 1 once. Read-only inspection found exactly one Arrival linked to the accepted Demo Invitation. The History screenshot showed the Demo visit at 1:56 pm, the relation "After an Invitation", and the corresponding accepted Demo Invitation at 1:49 pm. The neutral Arrival message was not visibly observed. The accepted/link portion of A9 and the observed linked-visit portion of H2 are VERIFIED; A1 remains NOT VERIFIED because the closed-app attempt did not foreground FUGA and produced no Arrival.
- **Read-only database result:** Room `user_version` 8 and integrity check OK; four Invitation records total (two accepted, one not_now, one later, no ignored or pending); all four are Demo records. `demo_limit_state.daily_count` was 1 while the normal `limit_state.daily_count` remained 3; there were no consecutive rejections or active Demo pause. The newest Arrival had a non-null matching Invitation link and matching Demo flag. The app was still running at inspection.
- **What remains pending:** A2–A8 and A10–A18 remain NOT VERIFIED unless already marked otherwise in their checklists; A1 remains NOT VERIFIED. The neutral Arrival message is NOT VERIFIED. D4 and D6–D10 remain NOT VERIFIED, including the cap, Later, rejection, quiet-hours and service-notification checks. H2 is VERIFIED only for the observed linked visit and Invitation; H4–H5 and H8–H15 remain NOT VERIFIED, and H16 remains partial. D2 remains partial because the Settings banner was observed but not every required screen and language was checked. D13–D18 remain NOT VERIFIED.
- **Restored end state:** detection was stopped and Demo_Mode was turned off after validation. No Space, History, Intention or Demo reset action was performed, and no system time or time zone was changed.

## Update 21 Nov 2026: B3 device check, part 1 (agent side)
- **Installed:** build ed403ca (code of 7b70032, Room 8) with `adb install -r` on the Motorola Edge 60 Fusion, data kept, 21 Nov 2026, phone time 12:42. The device database was at version 5 (installed 16 Nov), so the first launch migrated 5 to 8 in one step. Result: `user_version` 8; `arrival` and `demo_limit_state` exist and are empty; `observed_app.observed` = 1 on both rows; the normal `limit_state` row is identical (daily count 3 of 2026-11-20); Intention (1, active), Spaces (5), Invitation records (3) and `monitor_checkpoint` have equal digests before and after; `integrity_check` ok; no fatal exception in the app. Tests on the PC for this build: `:domain` 280, `:app` 595, 0 failures; `lintDebug` 0 errors, 11 warnings; privacy-check OK; the built APK has no INTERNET permission and `allowBackup` is false.
- **Verified on the device (agent side, no tag read, no Session):** setup rows of the three checklists, D1, D11, D12 (Cancel and back; Reset never confirmed), H7 (Cancel and back; Delete never pressed). Partial: D2 (banner on six screens, Spanish), H2, H3, H6, H16. Skipped on purpose (the phone clock and time zone were not changed): D10, D18, H15.
- **Observations for the owner:** the other observed app and the demo feed both have no preferred Intention (`preferred_intention_id` is NULL on both; the other lost it in B2-H2); only 1 of the 5 Spaces is linked to the Intention; NFC on the phone is off; the onboarding is shown on launch because `onboarding_done` was never set (the app settings file was left byte-identical to how it was found).
- **NOT verified on the device:** every check that needs a tag read (A1 to A18), Invitations and Sessions (D3 to D9, D13, D14), the empty History (H1, H8), "Space removed" (H4, A13), "Intention deleted" (H5), retention (H9, H10), TalkBack, font, theme and rail checks. The owner's steps are prepared outside the repository; detection was not started and Demo_Mode is off again.
## Update 21 Nov 2026: Demo limits profile, built and tested on the PC, NOT verified on the device
- **Owner approval (21 Nov 2026):** while Demo_Mode is on, daily cap 6, quiet hours 04:00 to 05:00, "Later" = 60-minute Pause, 3 consecutive Rejections (same rule as normal). Normal values (cap 3, quiet hours 22:00 to 08:00) are unchanged. Nine minor decisions of 9.4 to 9.6 are now approved (`decisions.md` 9.7); the 5 s Arrival debounce and the 1 000 History list cap stay PROVISIONAL. D2, D10, D12 and D17 stay OPEN.
- **Built:** `DemoLimitsProfile` and `LimitProfiles` (domain, injected from `AppContainer`, validated by the 8.10 and 8.11 rules); `LimitsBook` and `InvitationPlanner.plan(request, book, profiles)`; a separate Demo LimitState in the new table `demo_limit_state` (Room 7 to 8, `MIGRATION_7_8`, schema `8.json`; the normal `limit_state` row is untouched; no destructive migration). A decision reads and writes the row of its mode; a response follows the record's Demo flag. Settings: explanation of the Demo profile and the action "Reset demo limits" (only while Demo_Mode is on, confirmation with Cancel / Reset, neutral message; clears only the Demo state). The Demo banner now also shows on the onboarding and says its limits are separate. EN and ES strings.
- **Tests on the PC:** `:domain` 280, `:app` 595, 0 failures, `lintDebug` 0 errors (11 warnings), privacy-check OK. New: `DemoLimitsProfileTest` (:domain, includes a seeded property of 200 iterations: a decision in one mode never reads or changes the other state), `DemoLimitsRoomTest`, `DemoLimitsCoordinatorTest`, `DemoLimitsResetTest`, `MigrationTest` 7 to 8 (the normal row, daily count 3 of 2026-11-20, survives unchanged).
- **Specs:** implementation notes under requirements 8.10, 11.2 and 11.7, `design.md` "Demo profile as built", `decisions.md` 9.7 (approval and the nine minor decisions; 9.4 to 9.6 updated), `tasks.md` 11.1 to 11.5 (11.2, 11.4 and 11.5 ticked on JVM evidence; 11.1 and 11.3 stay unticked because of device-only checks). Ids unchanged. No spec format validator exists in this workspace, so none was run.
- **NOT verified on the device:** everything above. The checklist is `docs/validation/increment-b3-demo-profile-device.md`. The installed build on the device is still the previous one.
- **Not built:** the settings screen for the normal limits (task 8.7); no AI; no FUTURE item.

# Previous state (after B3 part 2)

The newest dated section below (the first one) wins. Older sections are historical and may say that Increment E was not started or not committed. The 16 Nov section below describes the state before the B2 device check; where it says "NOT VERIFIED", the 20 Nov section and `docs/validation/step-b-detection-device.md` supersede it.

## Update B3 part 2: local History, built and tested on the PC, NOT verified on the device
- **Built:** the History screen (one list of ended Invitation records and visits, newest first; "Demo" label; "Intention deleted"; "Space removed"; neutral empty state; no counts, charts or scores), delete-all with a two-option confirmation that says what is and is not deleted, 90-day retention (on every app open and on the first committed monitor cycle of each local day), plain local counts with no screen. No Room change (version 7). `limit_state` is never touched by delete-all or retention.
- **Tests on the PC:** `:domain` 266, `:app` 574, 0 failures, `lintDebug` 0 errors (10 warnings), privacy-check OK. New: `HistoryTest` (:domain, seeded property-style tests), `RoomHistoryRepositoryTest`, `HistoryControllerTest`, `HistoryScreenTest`, `HistoryStringsTest`, `MonitorRetentionHookTest`.
- **Specs:** implementation note after requirement 10.17, `design.md` "History as built", `decisions.md` section 9.6 (16 choices for the owner's review; no decision closed; D2, D10, D12 and D17 stay OPEN), `tasks.md` status lines of 10.1 to 10.6 and 11.4 (10.1, 10.3, 10.5, 10.6 ticked on JVM evidence; 10.2 and 10.4 stay unticked because of device-only checks). Ids unchanged. No spec format validator exists in this workspace, so none was run.
- **NOT verified on the device:** everything above. The checklist is `docs/validation/increment-b3-history-device.md` (empty state, mixed list, Demo label, "Space removed", "Intention deleted", delete-all and cancel, retention, TalkBack, 200 % font, dark theme, side rail, time zone).
- **Not built:** the 7-day view (STRETCH), the Demo limits profile (the owner reviews a proposal), no Demo value was changed.
## Update B3 part 1: Arrival recorded on a tag read, built and tested on the PC, NOT verified on the device
- **Built (commit 7c88724):** a Recognized tag read records an Arrival (Space reference, injected Clock time, Demo flag, link to an Invitation when the rule applies; never the token, hash or Space name). Room 6 to 7 (`MIGRATION_6_7`, schema `7.json`, table `arrival`; Space and Invitation references `ON DELETE SET NULL`, so a deleted Space keeps its Arrivals with a null reference). DD3 wired: 60 minutes (injected) from `responded_at_ms` of an accepted record, both ends inclusive, most recent wins, one Arrival per Invitation, Demo flags must match, an acceptance after the Arrival never links. One Arrival per touch (5 s debounce, PROVISIONAL, agent choice; a task restored from the recents list is ignored). A neutral message "Visit noted: <Space>. Only that you were near is recorded." (about 2 s, polite live region, English and Spanish; not a notification). The delete confirmation says the Arrivals already noted are kept. No Arrival while the onboarding is on screen. An Arrival changes no limit and no Invitation record.
- **Tests on the PC:** `:domain` 252, `:app` 521, 0 failures, `lintDebug` 0 errors (10 warnings), privacy-check OK. New: `ArrivalLinkTest` (edges and a seeded property, 200 iterations), `RoomArrivalRepositoryTest`, `MigrationTest` 6 to 7, `SpacesArrivalControllerTest`, `SpacesArrivalScreenTest`, `ArrivalStringsTest`, `TagLaunchTest` additions. The existing tests that expected the F3 card for a Recognized read were changed to expect the new message.
- **Specs:** implementation notes under requirements 9.17 and 10.16, `design.md` "Arrival as built", `decisions.md` section 9.5 (nine choices for the owner's review; no decision closed; D2, D10, D12 and D17 stay OPEN), `tasks.md` status lines of 9.3 to 9.6 (9.4 and 9.5 ticked on the evidence of JVM tests; 9.3 and 9.6 stay unticked because of device-only checks). Requirement and decision ids unchanged. No spec format validator exists in this workspace, so none was run.
- **NOT verified on the device:** everything above. The checklist is `docs/validation/increment-b3-arrival-device.md` (reads with FUGA closed, open and on the lock screen, link within and beyond 60 minutes, Space deleted, no duplicate, TalkBack, 200 % font, message time). The installed build on the device is still the previous one.
- **Not built:** the History screen (next part) and the Demo limits profile (the owner reviews a proposal first).## Update 21 Nov 2026: B2 decisions closed by the owner, built and tested on the PC, NOT verified on the device

- **Decisions closed (owner, 20-21 Nov 2026):** (1) B2-H1: no retroactive Invitations; a Person start begins at the current time and ignores Sessions that began before it (Android restarting the service still resumes the checkpoint; a note for the owner is in `decisions.md`, section 9.4). (2) B2-H2: deselecting an app keeps its Threshold, preferred Intention and name; reselecting restores them; a deselected app is not observed. (3) The action stays "View options" / "Ver opciones"; "Ahora" is never an action label. (4) The Templates put the Intention first ("Back to: ..." / "Volver a: ..."). D2, D10, D12 and D17 stay OPEN.
- **Code:** `MonitorLoop(freshStart)` with `DetectionController` and `AppContainer`; `observed_app.observed` with Room 5 to 6 (`MIGRATION_5_6`, schema `6.json`); `ObservedApp`, `ObservedAppBook`, `ObservedAppDao` and `RoomObservedAppRepository`; the two Template files. Details: `docs/validation/step-b-detection-device.md`, last section.
- **Tests on the PC:** `:domain` 240, `:app` 482, 0 failures; `lintDebug` 0 errors; privacy-check OK. None of this code has run on the device.
- **Specs:** `requirements.md` (1.2, 1.5, 1.9, 1.10, 4.4, 4.7, 7.1, 7.3 and the Template examples), `design.md` (Template table, `ObservedApp` entity, B2 notes) and `decisions.md` (section 9.4 closed) updated; requirement and decision ids unchanged. `tasks.md` has status lines under 6.2, 6.6, 7.3, 8.2, 8.8, 8.16 and 12.6; nothing new is ticked.
- **Pending device checks (owner priorities before the final demo):** P6 notification dismissal (swipe away), P7 expiry at 30 min, P9 `not_delivered`, P11 the normal 15-minute Threshold, P8 force stop with a pending Invitation. Also P10 (rotation versus linked Template), lock screen, Do Not Disturb, and the new checks listed in the validation file (migration 5 to 6 with data kept, start while already in the app, deselect and reselect, the collapsed notification). The daily count of 3 (2026-11-20) and the 3 test records are still on the device.
- **Next:** install this build with data kept and run the pending checks, then B3 after the owner's review.

## Update 20 Nov 2026: step (b) block B2 verified on the device (partial)

- **Summary:** B2 (commit ee1dd85, installed on 16 Nov with data kept) was run on the reference device on 20 Nov 2026, phone time 20:47 to 21:19. Full details are in `docs/validation/step-b-detection-device.md`, section "B2, 20 Nov 2026: device results".
- **Verified:** one Invitation per Session (two Sessions, two records; a stay of 198 s in the feed gave one Invitation); publication 635 ms and 351 ms after the 15 s Threshold in Demo_Mode (polling 1 s); notification title and actions as read by the owner, no sound or vibration reported; Not now (record `not_now`, notification removed); a tap on the action or the body opened the options screen at once, choosing the Intention recorded `accepted` with the chosen Intention, and the record was not finalized as ignored (the open check "does a tap fire the delete intent" is answered: no, for this tap); Later (record `later`, Pause exactly 60 min, no Rejection); the limits block without writing (paused and at the daily cap of 3: no notification and no record); the Home card "Notifications are off" with the runtime request.
- **Pending tests (another day, between 08:00 and 22:00, with the daily count reset):** P6 swipe away; P7 expiry at 30 min; P8 force stop with a pending Invitation and reconcile; P9 complete (the `not_delivered` record); P10 rotation versus the linked Template on the other observed app; P11 the normal 15 min Threshold. Also not verified: lock screen, heads-up, Do Not Disturb, the service notification text with Demo_Mode, the position of the Intention in the collapsed view, and which of the action or the body was tapped for P3.
- **First attempt:** no notification because detection was not running (last heartbeat 4.5 days old). Cause not determined (hypotheses: Start not pressed, or the button not shown). ADB was not visible at first and worked after the owner re-enabled the USB connection; cause not determined.
- **Owner decisions open at the time (four; closed on 20-21 Nov, see the section above):** (1) "Ahora" versus the contract action "View options" (Spanish "Ver opciones" kept). (2) The rotation Template puts the Intention at about character 66, beyond the roughly 40 characters of the collapsed view. (3) B2-H1: the loop resumes from the persisted cursor and evaluates a Session that began before detection was started, so an Invitation can arrive right at start (options: ignore Sessions that began before the start, or start the cursor at "now" when the service starts). (4) B2-H2: deselecting an observed app removes its row, so its preferred Intention and custom Threshold are lost (consider a warning, or keeping the settings).
- **Data note:** the other observed app has lost its preferred Intention; the owner must set it again. 3 test invitation records are kept (`not_now`, `accepted`, `later`, demo flag 1) and `limit_state` holds daily count 3 on 2026-11-20, 0 consecutive Rejections and a Pause until 22:11:15. They are not deleted; the owner asked to clean the data before the demo. Device at the end: detection stopped, Demo mode OFF, notifications and usage access granted, NFC off, 0 crash lines, `user_version` 5, integrity checks clean.
- **Tasks:** only 8.8 is ticked (the wiring of the monitor loop to the coordinator was observed end to end; see its status line in `tasks.md`). 8.4 is not ticked because the Rejection count after "Not now" was not read on its own. The other B2 tasks (8.1 to 8.7, 8.9, 8.12 to 8.16, 11.1, 11.2) stay unticked with their remaining items listed. D2, D10, D12 and D17 stay OPEN (evidence notes added).
- **Next:** finish the pending B2 tests on another day, then B3 after the owner's review.

## Update 16 Nov 2026: step (b) block B2 built and committed, device verification pending

**How to resume tonight:** connect the phone and tell the agent "conectado". The agent will check the state of the phone and of FUGA (read only) and start the PC monitor that reads `invitation_record` and `limit_state`. Then follow the checklist below.

- **State:** B2 (B2a + B2b) is built, committed and pushed (the B2 commit, the HEAD after d6eb315). Tests: `:domain` 234, `:app` 469, 0 failures; `lintDebug` 0 errors; privacy-check OK. No INTERNET, no `fullScreenIntent`, the receiver is not exported, permissions unchanged (PACKAGE_USAGE_STATS, POST_NOTIFICATIONS, NFC, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SPECIAL_USE).
- **B2a built:** Room 5 (MIGRATION_4_5: `invitation_record` with unique `session_key`, single-row `limit_state`), pure `InvitationPlanner` in `:domain`, `InvitationCoordinator` (decide, record in one transaction, then publish; one evaluation per Session through an in-memory set plus the unique index), `EvaluationSources`, Demo_Mode (DataStore key `demo_enabled`, switch in Settings with an explanation, banner on the main screens, flag stored in every record). Effective Threshold = Demo_Mode ? 15 s : the app's minutes (Property 22). Polling 1 s in Demo_Mode and 10 s normal (both PROVISIONAL, D2 open). A Session in tolerance is evaluated with its frozen duration only if it reached the Threshold.
- **B2b built:** `AndroidInvitationPublisher` (channel `invitations`, IMPORTANCE_DEFAULT, no sound, no vibration; deliverability check before posting; BigText body of at most 160 code points; title "An invitation from FUGA"; actions "View options", "Later", "Not now"; auto-cancel; `setTimeoutAfter` 30 min PROVISIONAL plus a delete intent; notification id = record id mod 10^8 + 1000), `ActionReceiver` (not exported) and `InvitationResponder` (record and LimitState written in one transaction, first response wins; Later = Pause 60 min with no Rejection; Not now and ignored = Rejection; accepted resets the Rejection counter; `closed_no_intention` and `not_delivered` change no counter), minimal `OptionsScreen` (route `options/{recordId}`; choosing an Intention records accepted with the chosen id and shows a neutral confirmation; nothing else starts: no Space dispatch, no Arrival, no History), reconciliation at service start and on resume (10 s grace PROVISIONAL), the "Allow notifications" request on the Home card, and the measurement fields `session_started_at_ms` and `publicationDelayMs`.
- **Verified on the device (16 Nov, 12:51 phone time):** the build was installed with `adb install -r`, data kept. Migration 4 to 5: `user_version` 5; tables `intention`, `invitation_record`, `limit_state`, `monitor_checkpoint`, `observed_app`, `space`; the Intention, 2 observed apps and 5 Spaces rows are byte for byte equal to before; `foreign_key_check` empty; `integrity_check` ok; no crash lines.
- **State of the device now:** the system shows POST_NOTIFICATIONS granted for the user (the owner expected to be asked; the Home card state was not looked at). Usage access granted; detection stopped; Demo_Mode NOT enabled; no Invitation record exists; `limit_state` empty (daily cap untouched).
- **NOT VERIFIED on the device:** the notification, its actions, the options screen, expiry, reconciliation, the denied-notifications case and every latency. Nothing of these was run.
- **Open points for the owner:** (1) "Ahora": the existing contract action is "View options" ("Ver opciones" in Spanish). (2) The rotation Template puts the Intention at about character 66, beyond the roughly 40 characters of the collapsed notification (the linked Template: about 34); wording not changed. (3) Needs a device check: whether tapping the notification fires the delete intent (PoC-7 saw it only on swipe and expiry), because a tap could then lose to "ignored".
- **Limits the Person must know for the demo:** quiet hours 22:00 to 08:00 local time; daily cap 3 Invitations; 3 consecutive Rejections stop Invitations until midnight; Later = 60 min Pause. The limits also apply in Demo_Mode. `not_delivered` still counts toward the daily cap.
- **Tasks:** none ticked. 8.1 to 8.9, 8.12 to 8.16, 11.1 and 11.2 have status lines saying what B2 built and "NOT VERIFIED on the device". D2, D10, D12 and D17 stay OPEN.
- **Pending updates to the specs (owner's request: only AFTER B2 is verified on the device; `requirements.md`, `design.md` and `decisions.md` are not edited now):** record the real results of P1 to P11; the PROVISIONAL values (expiry 30 min, grace 10 s, polling 1 s and 10 s) and whether they hold; the decision on "Ahora" versus "View options"; the Template wording and the position of the Intention in the collapsed view; the result of the tap versus delete intent check; the Demo_Mode and limits behavior (Demo_Mode does not lift the limits); the new tables `invitation_record` and `limit_state` in the design data model; the `demo_enabled` setting. Then update `decisions.md`, `requirements.md`, `design.md`, `tasks.md` and this file.

### Evening session plan (checklist, nothing below has been run)
Setup:
1. Phone connected. On Home, if the notifications card shows, press "Allow notifications" and accept.
2. Settings: turn Demo mode ON.
3. Apps: keep only the demo feed selected (the other observed app would also create Invitations after 15 s in Demo_Mode).
4. Home: Start detection. The agent starts the PC monitor.

Tests:
1. **P1 Invitation.** Demo feed, scroll 30 s. A notification should appear at about 15 s. Read it without touching: title, body (position of the Intention), actions. The agent measures `published_at_ms - (session_started_at_ms + 15 000)`.
2. **P2 repeated polling.** Stay in the feed 60 s more. No second Invitation for the same Session.
3. **P3 View options.** Tap the action. The options screen should appear within 2 s, with the offered Intention first. Choose it: record accepted, chosen id stored, notification gone. Check the state of the Session and of the detection afterwards.
4. **P4 Later.** New Session (after the 30 s tolerance), Invitation, tap Later: Pause 60 min, record `later`, no Rejection. A next Session must not be invited while paused (limit skip, no record).
5. **P5 Not now.** Needs the Pause cleared: the agent clears only `limit_state` `paused_until`, in a documented way, ONLY with the owner's approval; otherwise the test waits. Invitation, tap Not now: record `not_now`, consecutive Rejections 1.
6. **P6 swipe away.** Invitation, swipe it: `ignored` and a Rejection.
7. **P7 expiry.** Invitation, leave it 30 min (or note the time): `ignored` at expiry. Long test, may be skipped or done in the background.
8. **P8 service restart reconcile.** Invitation pending, force stop FUGA, reopen and start detection: the pending record is closed `ignored` if its notification is gone.
9. **P9 notifications denied.** Turn notifications off for FUGA (or deny the permission), new Session. Expect `not_delivered`, no notification, no sound, no Rejection; the daily count still advanced. Turn them back on afterwards.
10. **P10 app without a preferred Intention (optional).** The demo feed has none: expect rotation selection. With the other observed app (preferred Intention set) expect the linked Template.
11. **P11 Demo_Mode versus normal Threshold.** Report the difference (15 s versus the app's minutes; polling 1 s versus 10 s). Do not wait 15 minutes unless the owner agrees.

After the tests:
1. Restore Demo_Mode OFF, notifications as before, detection stopped.
2. Clean the test Invitation records only with the owner's approval.
3. Update `decisions.md`, `requirements.md`, `design.md`, `tasks.md` and this file with the real results (owner request).
4. Stop before B3.

## Update 16 Nov 2026: step (b) block B1 verified on the device
- **State:** step (b), the detection chain, is in progress. Block B1 is done and verified on the reference device (Motorola Edge 60 Fusion, Android 16), commit 927e6f6, installed with `adb install -r` (data kept). B2 is not started.
- **Built in B1:** real UsageEvents source (non-observed apps anonymised in memory), MonitorLoop with a persisted cursor and tracker state saved in one Room transaction (Room 3 to 4, `monitor_checkpoint`), `specialUse` MonitorService with a heartbeat every tick (10 s polling and 30 s tolerance PROVISIONAL, staleness 30 s), Home detection states (Active, Stopped with exit explanation, Restricted, Permission missing) and the ApplicationExitInfo explanation.
- **Device results (T1 to T9, details in `docs/validation/step-b-detection-device.md`):** start and heartbeat OK; one Session closed after the 30 s tolerance; return within tolerance continues the same Session and two observed apps are tracked independently; screen off closes the Session with no tolerance; removal from Recents did not stop the service; force stop stopped it with no recovery and Home explained the exit; removing usage access stopped the service by itself; the Restricted setting made the system stop the service about 50 s later and Home showed Restricted; after a reboot the service did not resume (no BootReceiver in B1). All with the cable connected.
- **Finding B1-H1:** Home showed Restricted while the app battery screen showed "Allow background usage" ON; toggling it off and on cleared it. Cause not known (hypothesis only). Input for the device guide (task 7.7).
- **Not verified on the device:** the service notification (FUGA notification permission was not granted); unplugged battery and long Doze (PoC-3); screen-off polling pause (not built); lock screen; reboot resume (not built); detection latency at 1 s precision; other devices.
- **Tests and checks:** `:domain` 217, `:app` 329, 0 failures; `lintDebug` 0 errors; privacy-check OK. No INTERNET, no RECEIVE_BOOT_COMPLETED.
- **Device and data at the end:** usage access granted (kept for B2); `RUN_ANY_IN_BACKGROUND` is "allow" (it was "default" before B1-H1); NFC off; detection stopped; 2 observed apps (the demo feed was added for the tests); 1 Intention and 5 Spaces unchanged; `foreign_key_check` empty; `integrity_check` ok; `user_version` 4.
- **Tasks:** 7.1, 7.10, 7.11 and 7.12 ticked. 7.2, 7.3, 7.4 and 7.8 are partial with status lines; 7.5, 7.6 and 7.7 pending. D2, D10, D12 and D17 stay OPEN.
- **Next:** B2 (Threshold, InsightEngine, RuleBasedInsightProvider, Invitation notification, Demo_Mode 15 s), after the owner's review of B1.

## Update 15 Nov 2026: F3 done, Increment F complete pending owner review
- **State:** F3 is done on the reference device (Motorola Edge 60 Fusion, Android 16; builds installed with `adb install -r`, data kept). Increment F is complete with documented open items, pending the owner's review.
- **Built in F3:** Space editing (rename, change or remove the Intention, delete with confirmation), the 5-Space limit checked on "Register a Space", read classification without Arrival (nothing is written to the tag or the database), and the manifest `NDEF_DISCOVERED` filter (own MIME type only, `launchMode` singleTask).
- **Device findings, fixed in code with tests:** F3-1 (a tag landed on Home; each launch created a new Activity), F3-2 (edit messages far from the edited Space; now inside its card), F3-3 (FUGA closed: result ignored on the welcome screen; owner decision: keep it in memory and show it on Spaces after onboarding; cosmetic: Home flashes for an instant, not fixed), F3-4 (NFC turned on from the quick settings did not update the state; the cause is a hypothesis). Evidence in `docs/validation/increment-f-device.md`.
- **Owner results:** A1 to A5, B6, B7, C1 to C5 and the NFC toggle: all OK after the fixes.
- **Not verified on the device:** lock screen with the screen on, reboot, a truly defective tag and a weak read at the edge of range (from F2), the `EXTRA_TAG` fallback path, FUGA's own Arrival message time, other devices or API levels, process death with a pending result.
- **Tests and checks:** `:domain` 217, `:app` 261, 0 failures; `lintDebug` 0 errors; privacy-check OK; Room schema `3.json` unchanged; no INTERNET, no foreground dispatch.
- **Test data:** 5 Spaces on the device; all names except "Mesa de lectura" are test names the owner may rename or delete. Database checks clean. NFC is ON; the owner turns it off.
- **Tasks:** 9.1 and 9.2 ticked. 9.3 (Arrival read: classification done, recording pending), 9.4 (the delete confirmation does not mention kept Arrivals, which do not exist yet), 9.5 and 9.6 stay unticked, each with a status line. D2, D10, D12 and D17 stay OPEN.
- **Not built:** Arrival recording, History and detection.
- **Next (owner order):** step (b), the detection chain, only after the owner's review. Arrival recording is step (c).

## Update 15 Nov 2026: F2 done (registration with real tags)
- **State:** F2 is done and closed by the owner on 15 Nov 2026, with steps 8 (defective tag) and 11 (weak read) documented as NOT REPRODUCED on the device (covered by automated tests). Reference device: Motorola Edge 60 Fusion, Android 16; the F2 build was installed with `adb install -r`, data kept.
- **Device results:** registration works with real tags: waiting state with the name, Cancel, 30 s timeout with Retry, "Space saved", duplicate tag refused ("already registered, nothing was written", no duplicate), no system "no supported app" toast, reader mode stayed on during the write. Tag 2, recorded as defective in PoC-8, wrote and passed verification in FUGA's flow.
- **Bugs found on the device and fixed in code:** F2-B1 (reader mode was disabled while the write was in progress, so the system dispatcher handled the tag) and F2-B2 / finding F2-1 (a weak contact was reported as a defective tag; the RF field was lost about 300 ms after detection). Details and log evidence in `docs/validation/increment-f-device.md`.
- **Database at the end:** 3 Spaces (test names, kept for the owner to rename or delete in F3); every `token_hash` is 32 bytes; no duplicate hashes; the owner's Intention and the observed app unchanged; `foreign_key_check` empty; `integrity_check` ok; 0 FUGA crash lines.
- **Device housekeeping:** at the owner's request the two disposable probes (`com.fuga.poc.nfc`, `com.fuga.poc.usage`) were uninstalled; `com.fuga.app` and `com.fuga.demofeed` were kept. NFC is still ON on the device (the agent cannot switch it off through adb); the owner turns it off.
- **Tests:** `:domain` 211, `:app` 216, 0 failures; `lintDebug` 0 errors; privacy-check OK; Room schema `3.json` unchanged.
- **Open items:** truly defective tag (try tag 7) and a weak read at the edge of range on the device; weak-read boundary stays `[PENDING: PoC-8 follow-up]`; limit message at 5 Spaces needs F3; Cancel is not available once the write has started; an Activity recreation during the wait cancels it (nothing written). Tasks 9.1, 9.2 and 9.4 stay unticked (F3 not built); 9.6 stays unticked (checks 8 and 11 not reproduced). D2, D10, D12 and D17 stay OPEN.
- **Next:** F3 (Spaces list editing and the `NDEF_DISCOVERED` filter), after the owner's review.

## Update 15 Nov 2026: F1 done and reviewed
- **State:** Increment F block F1 is done and reviewed by the owner. The corrected APK (approved Spanish notice and the 5-Space limit) was installed with `adb install -r`, data kept. After it: `user_version` 3; the Intention and observed-app rows are identical to before the migration (same digest); the `space` table is empty; `foreign_key_check` empty; `integrity_check` ok; no FUGA crash lines.
- **Tests:** `:domain` 163, `:app` 162, 0 failures; `lintDebug` 0 errors; privacy-check OK; Room schema `3.json` identity hash `0c956dc26e7ce1db2031e37af7eb2e9a` unchanged.
- **Owner screen check:** the agent asked for NFC off (notice and "Open NFC settings" action), NFC on and back to FUGA, the copy notice with the approved text, the camera hint, the screen-off note and the empty state, optionally the same in English, and NFC off at the end. The owner answered with one global statement, "Todo lo vi bien". Recorded as OK as reported in one statement, not per point; the optional English check was not confirmed separately.
- **Device restored (agent):** NFC off, app locales empty (system language), font_scale 1.0, auto-rotate 0, accessibility services empty, 0 FUGA crash lines.
- **Pending:** the Spaces limit message at 5 Spaces is checked in F2 (it cannot be shown before registration exists). Tasks 9.1, 9.2 and 9.4 stay unticked because F2 and F3 are not built. D2, D10, D12 and D17 stay OPEN.
- **Next:** F2 (registration with real tags), after the owner's review. F3 is not started. Details: `docs/validation/increment-f-device.md`.

## Update 15 Nov 2026 (earlier): F1 migration verified on the device, Spaces limit decided
- **Migration verified (agent, read-only database copies before and after `adb install -r` without clearing data):** `user_version` 2 to 3; the Intention row and the observed-app row are unchanged (same digest); the new `space` table is empty with the exported schema; no orphans; `foreign_key_check` empty; `integrity_check` ok; no FUGA crash lines in logcat. Details: `docs/validation/increment-f-device.md`.
- **Owner decision, 15 Nov 2026 (D15-N2):** at most 5 Spaces; one Space per active Intention; none for an archived Intention; archiving or deleting an Intention unlinks its Space; deleted Spaces are never restored automatically; a clear message at the limit. Weak-read boundary stays `[PENDING: PoC-8 follow-up]`; the 30 s registration timeout stays PROVISIONAL.
- **Approved NFC notice (owner, 15 Nov 2026):** string resource `spaces_note_copy` in English and Spanish, recorded in requirements 9.22 and the design NFC section.
- **Build note:** the APK used for the migration check had the Spanish notice with an extra word; it is being corrected and the limit added before the owner's screen check. The schema does not change.
- **Pending:** owner checks of the Spaces screen (NFC off, on, off again; both languages). F2 and F3 not started. D2, D10, D12 and D17 stay OPEN.
## Update 15 Nov 2026 (later): tasks.md aligned, database checked, Increment F started (block F1)
- **Owner decisions on the accessibility checkpoint:** the owner approved the accessibility checkpoint. E is validated with documented open findings. F-TB-9 is debt to re-test in another session and does not block. F-TB-4, F-TB-6, F-TB-8 and the landscape counter note are not fixed unless a bigger impact appears.
- **Database check on the reference device** (read-only copy, 15 Nov 2026, after the owner deleted the test Intentions): `user_version` 2; tables `intention` and `observed_app`; `intention` rows 0 (0 active, 0 archived); `observed_app` rows 0; no `observed_app` row points to a missing or archived Intention; `PRAGMA foreign_key_check` empty; `PRAGMA integrity_check` ok; the Intentions screen on the device shows "Todavía no hay ninguna Intención activa".
- **Consequence:** the legitimate Intention the owner wanted to keep is NOT in the database; all Intentions were deleted. The agent cannot restore it: backups are excluded by design (D13) and the agent does not know its text. The owner is asked to create it again before F is installed, so that Migration(2,3) is checked on the device with a real Intention.
- **`assets/` folder:** untracked folder at the repository root, not created by the agent. It contains one file, `assets/brand/fuga-mark-concept.png` (599 459 bytes, dated 14 Nov 2026 22:26). It is a provisional logo concept. It is not committed, not integrated into the app and not deleted. It is the input for the later visual identity pass (step f of the order).
- **Priority order:** F (Spaces and real NFC registration), main detection chain, integration of the Invitation with the Intention and the History record, end-to-end validation on the Motorola, then G (History) and H (Settings), then visual improvements (V-2, V-3, I-4, identity pass). `tasks.md` now states this order in "Visible increments".
- **Increment F split (agent, 15 Nov 2026, to work by parts):** F1 = Room Migration(2,3) with the `space` table, `SpaceRepository`, Space association cleaner, Property 24 Space side, NFC availability state, `NFC` permission and optional `android.hardware.nfc` feature, Spaces screen shell with the empty state (IN PROGRESS). F2 = registration with real tags (pending). F3 = Spaces list editing and the manifest `NDEF_DISCOVERED` filter (pending). Arrival recording belongs to step (c).
- **Open owner decision:** the maximum number of simultaneous Spaces stays `[PENDING: PoC-8]`; F2 needs a value or an explicit "no limit in the MVP" decision. D2, D10, D12 and D17 stay OPEN.

## Update 15 Nov 2026: accessibility checkpoint closed, new priority order
- **State:** Increment E is implemented, device-checked and the owner's manual review is done. It is recorded as "E validated with documented open findings" (the owner approved continuing on 15 Nov 2026). This does not claim zero issues. Code: commit cc099a9 (accessibility checkpoint) on top of 10ed472.
- **Fixed in cc099a9 and confirmed by the owner with TalkBack:** F-TB-2 (name spoken once in app rows and preferred-Intention options), F-TB-3 (check and uncheck speak "Observada" or "No observada" once; an extra announcement was removed because the state was heard twice), F-TB-5 ("Umbral guardado" spoken, keyboard closes, focus leaves the field), F-TB-7 (the counter is reachable by swiping and is not spoken on each key). "Intención guardada" is spoken on a valid save (one earlier single run did not speak it; not reproduced).
- **Checklist:** sections 3, 4 and 5 done on 15 Nov: 3.1 OK with note, 3.2 OK, 3.3 OK with note, 3.4 OK, 4.1 to 4.7 OK, 5.1 to 5.4 OK, 5.5 OK with note.
- **Open findings:** F-TB-9 (medium): on 15 Nov, on both builds (cc099a9 and the previous cc79831 APK), an invalid Threshold (4) and an Intention over 80 characters did not speak the error by itself. On 14 Nov the same cc79831 build did speak both. The probable cause is the TalkBack or device state on 15 Nov, not a code regression; the cause is not identified. The message is visible and is part of the field's error semantics. To re-test on another day before closing. Low debt, not fixed: F-TB-4 (error spoken twice on focus), F-TB-6 (repeated invalid save silent), F-TB-8 (landscape focus lands on the first visible element, not the title), note 5.5 (counter out of view with keyboard and long text in landscape).
- **Tests:** `:domain` 148, `:app` 113, 0 failures; `assembleDebug` and `lintDebug` green; privacy-check OK.
- **Device after the session:** font_scale 1.0, auto-rotate 0, user_rotation 0, accessibility services empty, accessibility_enabled 0, observed_app 0 rows. The Intentions table has 4 active Intentions (1 before the review); the extra ones were created by the owner during the tests and were not deleted by the agent.
- **New priority order (owner decision, 15 Nov 2026):** (a) Increment F: Spaces and real NFC registration; (b) main detection chain UsageEvents -> SessionTracker -> Threshold -> InsightEngine -> Invitation; (c) integration of the Invitation with the Intention and the History record; (d) end-to-end validation on the Motorola; (e) then Increment G (History screen) and Increment H (Settings); (f) finally V-2, V-3, I-4 and the visual identity pass (app icon, wordmark, brand accents). Secondary screens are not built before detection works. The demo must show a real prolonged session detected and a real Invitation. Out of the MVP: backend, AI, Internet, widget, advanced statistics, gamification, app search, large illustrations. V-2, V-3 and I-4 are documented as pending visual improvements, not implemented. Recorded in `.kiro/specs/fuga-mvp/tasks.md` ("Owner priority decision (15 Nov 2026)"); no task renumbered.
- **Next step:** Increment F (Spaces and real NFC registration). D2, D10, D12 and D17 stay OPEN. No task was ticked.
- Details: `docs/validation/increment-e-device.md` (section "15 Nov 2026: owner review sections 3 to 5 and accessibility checkpoint") and `docs/validation/manual-review-e-checklist.md`.
## Update 14 Nov 2026 (owner manual review, paused)

- **F-TB-1 reverified as fixed** for empty and too long text (checks 2.1, 2.2, 2.4 reported OK by the owner).
- **New findings F-TB-2 to F-TB-7 documented, not fixed** (name spoken twice, app check/uncheck not announced, error spoken twice, no confirmation after saving a Threshold, silent repeated invalid save, counter not available to TalkBack). Details and proposed corrections: `docs/validation/increment-e-device.md`, section "14 Nov 2026, owner manual review (partial, paused)". The owner decides what to fix.
- **Review paused.** It resumes at step 3 (side rail with TalkBack), then 4 (200 % font, both orientations) and 5 (rotation, persistence, keyboard), and then restoring the device. Checklist: `docs/validation/manual-review-e-checklist.md`.
- **State:** Increment E is NOT fully validated. V-2, V-3, I-4 and Increment F wait. D2, D10, D12 and D17 stay OPEN. No task was ticked.
- **Device:** TalkBack is left in whatever state the owner leaves it. The owner restores the device at the end of the review.

## Update 14 Nov 2026 (third session): V-1 and V-6 done, waiting for the owner's manual review

- **State:** V-1 and V-6 are implemented, tested and device-checked as recorded in `docs/validation/increment-e-device.md` (section "14 Nov 2026, third session: V-1 and V-6"). Increment E is still NOT fully validated. Increment F is not started and waits. D2, D10, D12 and D17 stay OPEN.
- **V-1:** new `AppNavigationLayout`. Below 480 dp of screen height there is no top bar and no bottom bar; a scrollable 88 dp side rail holds Settings and the five destinations. Device check in landscape at 200 % (Spanish, dark): Home, Apps with the numeric keyboard open and the Threshold refusal for 4 were seen working. Not checked: Intentions and Settings in landscape at 200 %, landscape at font 1.0, a display with a cutout, 3-button navigation, TalkBack in the rail.
- **V-6:** the selected-label pair was added to the contrast test: dark 5.54, light 5.14, both pass. No color change; the palette is untouched.
- **Language regression:** `LanguageChangeTest` has 3 tests. Device verification on API 36 only.
- **Tests:** `:domain` 148, `:app` 103, 0 failures.
- **Owner review list:** TalkBack on Apps and the threshold error announcement; F-TB-1 on Intentions; 200 % font in landscape; rotation; navigation and main actions, including the new side rail.
- **Planned only (not implemented):** V-2, V-3 and I-4, after the owner reviews V-1 and V-6. See `docs/visual-evaluation-14nov.md`, "Planned changes (not implemented)".

## Update 14 Nov 2026 (second session): Increment E re-check, language flicker fixed, visual evaluation

- **State:** Increment E is implemented and partly device-checked, NOT fully validated. Increment F is not started. D2, D10, D12 and D17 stay OPEN.
- **Increment E re-check** (`docs/validation/increment-e-device.md`, new section): Apps screen seen in Spanish and English, dark and light. Threshold 4 refused and 20 accepted, select and deselect, preferred Intention, persistence after force-stop: all as expected. 200 % font in portrait fits. In landscape at 200 % the content area is almost gone (finding V-1; scrolling not tested; landscape at font 1.0 not checked). Device restored.
- **Language flicker** (`docs/validation/language-change-flicker.md`): one black frame per language change was measured on the reference device. Cause: the Activity was relaunched because `locale` was not in `configChanges`. Fix: `android:configChanges="locale|layoutDirection"` on `MainActivity`. After the fix: 0 black frames out of 28 in three changes. Only API 36 verified. `LanguageChangeTest` added (2 tests).
- **Visual evaluation** (`docs/visual-evaluation-14nov.md`): evaluation only, nothing implemented. Items V-1 to V-6 (usability) and I-1 to I-5 (identity). Recommendation: V-1 to V-4 and I-4 before the demo only if the core stays stable; the owner decides.
- **Tests:** `:domain` 148, `:app` 99, 0 failures; `assembleDebug` and `lintDebug` green.
- **Still pending:** owner TalkBack on the Apps screen; F-TB-1 re-check; Compose androidTest on the device; PoC-9; uninstall reconciliation (1.9, 6.5); Intention edit (5.5); Property 24 Space part (with F); finding V-1.

### Backlog additions (evaluation only, not started)

- V-1 landscape at 200 % content area; V-2 light-theme card surface; V-3 one primary action per screen and Home card order; V-4 selected app row; V-5 Apps search, selected first, duplicate-label hint; V-6 bottom-bar indicator contrast.
- I-1 wordmark in the top bar; I-2 tonal surface levels; I-3 status icons on Home cards; I-4 empty states; I-5 section headers.

## Update 14 Nov 2026 (Increment E committed and pushed as 91776bd, implemented but not fully validated): Observed apps

- **Visible:** the Apps tab lists the real launcher apps (`<queries>`, 114 on the reference device), each with name, icon and a text state; select or deselect, a Threshold per selected app (default 15, range 5 to 120, both PROVISIONAL and injected), and an optional preferred Intention (only active ones, or none). Home's "No apps selected" notice follows the real selection. Nothing is detected: Home still says detection is stopped.
- **Data:** Room version 2 with an `observed_app` table and an explicit `Migration(1, 2)`; archiving or deleting an Intention clears the preferred Intention of every app in the same transaction. The upgrade ran on the real device and kept the existing Intention.
- **Catalog:** the APK uses the real `PackageManagerAppCatalog`. The simulated list (`FakeAppCatalog`) exists only in tests. PoC-9 (missing apps, uninstall speed) and uninstall reconciliation (1.9) are still open.
- **Tests:** `:domain:test` 148, `:app:testDebugUnitTest` 97, `assembleDebug` and `lintDebug` green (2 warnings, both older). Commit 91776bd on origin/main; at that commit 0 failures. Device sheet: `docs/validation/increment-e-device.md` (walked by automation with uiautomator and database reads).
- **Owner checks pending:** TalkBack on the Apps screen (toggles, Threshold error, radio group), 200 % font and rotation there, the F-TB-1 re-check on Intentions (fixed in code 14 Nov), and Compose androidTest on the device.
- **Not done:** PoC-9; uninstall reconciliation (1.9, task 6.5); Intention edit (5.5, pending task, not part of D or E). Property 24 is partly implemented: the Observed_App part passes (ObservedAppsTest.property24AssociationsNeverPointToInactiveIntentions, 200 iterations); the Space part and the one-Space-per-Intention clause (D22) come with F; task 6.7 stays open. D2, D10, D12 and D17 stay OPEN.
- **Gate for F:** Increment F (Spaces) waits for the owner's review of E. F includes real NFC registration, limited to the flow validated in PoC-8 (reader mode while visible plus the manifest NDEF_DISCOVERED filter, no foreground-dispatch override, D15-N1); the 30 s timeout stays PROVISIONAL.

### Backlog / stretch (not started, out of the current scope)

- Intention edit (5.5): not started.
- 7-day statistics view: not started.
- AI (remote opt-in, future only): not started.
- Widget: not started.
- Selective encryption (D13 stretch): not started.
- Larger visual redesign: not started.

## Update 14 Nov 2026 (documentation only): TalkBack review done, gate met

- **TalkBack review done by the owner on 14 Nov 2026** (reference device). Parts 1 (onboarding) and 2 (Home, bar, Settings): reviewed, all good reported; per-element swipe navigation was not confirmed at that time (the owner later said he was not sure he had navigated by swiping). Re-checked by swiping right and confirmed: (a) Home, starting from the bottom bar: bar buttons, then the "Inicio" heading, then FUGA, the gear "Abrir ajustes, botón", the heading and each card with its button, nothing skipped; (b) the delete dialog: title, text, "Cancelar, botón", "Eliminar, botón". Intentions: Archive and Delete are announced with the Intention's name. Not checked: Settings radio state by swipe, the "Intención guardada." announcement, the counter announcement. No legibility or visual issues reported.
- **One open finding (accessibility, medium).** Saving with an empty field or more than 80 characters, TalkBack says only "Entrada no válida"; the reason is not announced automatically and the owner had to move the focus to hear it. Expected: the message is part of the field's error semantics and the notice is a polite live region. Task: `tasks.md` 6.4, "Announce field error messages to screen readers (Intentions now; Space names in F)". Not fixed. It is scheduled first, before Increment E work on Intentions/Spaces fields; the Space name field in Increment F must use the same pattern.
- **Gate before Increment E: all four conditions met** (TalkBack reviewed with an open finding; legibility done 12 Nov; PoC-8 done 14 Nov; D19-N1 closed). Increment E may start after the commit. It is not started. D2, D10, D12 and D17 stay OPEN.
- TalkBack: the owner asked to turn it off at the end; verify at the start of the next session.
- **Next:** commit; fix the announcement finding in `IntentionsScreen` (and re-check with TalkBack); then Increment E.

## Update 14 Nov 2026 (owner decisions): D15-N1 and D19-N2 approved

- **D15-N1 approved.** FUGA uses only the NFC flow validated in PoC-8: reader mode while visible plus the manifest `NDEF_DISCOVERED` filter. No dependence on the old foreground-dispatch override. When the system opens FUGA from the background, the Activity handles the launch intent and enables the reader once resumed. NFC is never presented as a security feature. Screen off is documented as not available (unlock or turn on the screen). No further NFC PoC is planned (owner: evidence sufficient).
- **D19-N2 approved and implemented in `:domain`.** Space names: 50 visible characters (graphemes), same function as Intentions. `SpaceNameValidator` uses `LengthUnit.GRAPHEMES` and has `visibleLength`; `spaceNameMaxCodePoints` is now `spaceNameMaxGraphemes`. New tests `d19n2_*` and `property19_spaceNameValidationMatchesGraphemeCountOfTrimmedText` replace the two code-point tests. `:domain` 142 tests and `:app` 56 tests, 0 failures (XML reports). No UI or NFC code changed.
- **Six NFC behaviours specified for Increment F** (requirements 9.9, 9.10, 9.13, 9.18 to 9.23; design NFC section; tasks 9.1 to 9.3): registration (waiting state, Cancel, 30 s initial timeout, retry, write, read back, compare, hash only), defective tag, weak read, NFC off, written data (opaque token only, clonable), dynamic Spaces (rename and re-associate without rewriting; delete removes the hash). The 30 s is `[PROVISIONAL: owner 14 Nov 2026]`, not measured. Property count unchanged (28).
- **Gate unchanged at the time (superseded by the TalkBack update above).** TalkBack (a) was pending. D2, D10, D12 and D17 stay OPEN. Nothing committed. Increment E is not started.

## Update 14 Nov 2026 (documentation only): PoC-8 executed

- **PoC-8 executed on 14 Nov 2026 (provisional).** The owner ran it with the disposable probe `poc/nfc-probe` (not FUGA), on the reference device (Android 16), one tag model (10 coins), phone case on. Sheet: `poc/results/poc-8-nfc.md`. Proposed verdict (the owner decides): success criterion met. No decision was closed.
- **Results.** The 45-byte message fits the 492 bytes the tags report (about 447 bytes remain). Write time median 134 ms, read time median 26 ms. Tags A and B were never confused (4 and 4 alternating reads). A rewrite replaces the stored hash. A cloned tag is accepted (CL5). Invalid formats (text, other MIME type, wrong length, empty, blank, a local transit card) are classified as invalid; an unregistered valid token is a separate result. The registry survived a restart and validation works in airplane mode. Arrival message, intent receipt to drawn: median 75 ms, max 1 101 ms (probe; 2 s target met; FUGA not measured).
- **Defective tags.** 2 of the 10 coins (tags 2 and 7) read fine and refuse every write.
- **Open app against closed app.** Open = reader mode. Background or closed (swiped from Recents) = the system opens the app through the manifest `NDEF_DISCOVERED` filter, with no chooser, token intact, also with another app in the foreground (cold start message 378 ms). Screen off: no read. Lock screen: not tested.
- **The stale-override problem and its fix.** The first probe build used foreground dispatch. Its override stayed registered with the NFC service, survived the death of the process, and Android 16 blocked the background launch until the owner toggled NFC off and on. After that the manifest filter worked. The fix for FUGA is proposed as D15-N1 (reader mode only, no foreground dispatch; status Proposed, for the owner). Foreground dispatch also restarted polling during writes; reader mode fixed it.
- **Other findings for FUGA.** A weak read at the edge of range returns an empty message slowly (above 500 ms) and must not be shown as "invalid format". The registration needs an explicit "waiting for the tag" state, a cancel action and a timeout (the probe had none: an armed write stayed pending about 4.9 minutes and still wrote). Verify the write in the same connection, with a raw fallback, and tell the person to try another tag when a coin refuses writes. NFC position: back of the phone near the camera, in contact (about 1 to 2 cm intermittent, 4 to 5 cm none, front none).
- **Spec updates.** `requirements.md` (9.4, 9.13 provisional; 9.7 and 9.10 values still `[PENDING: PoC-8]`; new 9.18 to 9.20), `design.md` (NFC section and states), `decisions.md` (4.13, D15-N1 Proposed), `poc-plan.md` (PoC-8 results), `tasks.md` (1.6 done; findings added to 9.1 to 9.3 and 9.6).
- **Not measured.** Lock screen; FUGA's own NFC-off message; tap-to-intent time; the phone without the case; a URL record; other tag models and devices; the registration wait time and the maximum number of Spaces (no values chosen).
- **Device restored.** NFC off (turned off by the owner), airplane mode 0, font 1.0, night yes, rotation, accessibility, locale es-US, zen, low power, stay awake, screen-off timeout, lock (untouched), FUGA permissions and whitelist unchanged. Wi-Fi is on; its original state was not recorded because the owner toggled it himself. The probe is force-stopped and kept installed (registry: 4 Spaces, hashes only). No code in FUGA changed.

### Gate before Increment E (state 14 Nov 2026)

| Condition | State |
|---|---|
| (a) TalkBack review (B, C, D) | **Done 14 Nov 2026 (owner), one open finding** (field error messages not announced; `tasks.md` 6.4) |
| (b) Legibility review | **Done 12 Nov 2026 (owner)** |
| (c) PoC-8 executed | **Done 14 Nov 2026** (provisional, probe; the owner still reviews the results) |
| (d) D19-N1 | **Closed 12 Nov 2026** |

All four met after the TalkBack review. Increment E is not started. D2, D10, D12 and D17 stay OPEN.

### Next step

1. Commit.
2. Fix the TalkBack finding (6.4) first, then the owner re-checks it.
3. Increment E.

The sections below are older; where they conflict with this update, this update wins.

---

## Update 12 Nov 2026 (documentation only)

- **Owner manual review, parts 1 to 4: all good.** Onboarding and Home, Intentions (with the grapheme counter), Settings (theme, language, bar, rotation) and font 200 % (onboarding, Home, Intentions including the delete dialog, Settings: "all legible at 200 %"). No individual findings were reported. Bottom bar: the owner keeps the current behaviour (labels capped at font scale 1.0), "the bar is fine as it is".
- **Part 5, TalkBack: NOT reviewed.** The owner could not review it; TalkBack was never enabled in the session. Gate condition (a) stays pending.
- **D19-N1 closed and checked on the device.** Owner decision 10 Nov 2026 (graphemes); implemented 12 Nov 2026; device check by the owner on 12 Nov 2026: 79 letters + thumbs-up, + flag and + family ZWJ emoji accepted at 80, 80 letters + thumbs-up (81) refused. The combining-accent case was not typed on the device (JVM tests only). **D19-N2 (Space name unit) stays OPEN.**
- **PoC-8: prepared, NOT EXECUTED.** The probe `poc/nfc-probe` is installed on the phone (force-stopped, empty registry). Round 1 was not started: the owner had no marker to number the tags and continues tomorrow at home. Tags (as printed): 10 NTAG215 coins, 25 mm. See `poc/results/poc-8-nfc.md`.
- Tests (verified from the XML reports on 12 Nov): `:domain` 136, `:app` 56, 0 failures; `assembleDebug` OK; privacy OK.
- Device restored: the original state (locale es-US, font 1.0, rotation, accessibility, airplane, zen, low power, stay on, screen-off timeout, lock untouched, permissions, whitelist, NFC off) was recorded and verified equal at the end of the session.
- FUGA data was cleared (`pm clear`) twice for the onboarding reviews; the D19-N1 build was installed with `install -r`.
- Starting HEAD of the session: `8cfefab`. No code was changed by this documentation update.

### Gate before Increment E (state 12 Nov 2026)

| Condition | State |
|---|---|
| (a) TalkBack review (B, C, D) | **Pending** (not reviewed on 12 Nov) |
| (b) Legibility review | **Done 12 Nov 2026 (owner)** |
| (c) PoC-8 executed | **Pending** (probe installed, round 1 not started) |
| (d) D19-N1 | **Closed 12 Nov 2026** (decided 10 Nov, implemented and checked on the device 12 Nov) |

Increment E is not started.

### Next session plan

1. PoC-8, rounds R1 to R17 (`poc/results/poc-8-nfc.md`, section "Session script (next session)"), with the tags numbered 1 to 10 (tag 10 for retries).
2. TalkBack review (`docs/validation/manual-review-checklist.md` sections 1 to 3).
3. Owner review of the PoC-8 results, the TalkBack issues, the counter semantics (D19-N2) and the open/closed-app NFC differences, before Increment E.

The sections below were written on 9 Nov 2026; where they conflict with the update above, the update above wins.

---

# Earlier status (9 November 2026, evening)

This document is the short, honest state of the project. Device results are written only when they were observed on the Motorola. Anything that depends on the phone and was not observed is marked **requires device** or **needs the owner**.

## Last commit and checkpoint

- **Checkpoint: commit `8ee7f1f`** is the checkpoint of Increments B, C, D and PoC-6 (pushed to origin/main, 9 Nov 2026).
- HEAD during today's device session was `1e33bab` (Increment D). No product code was changed during the device session.
- Tonight's work (9 Nov 2026) is documentation only: no code, no Gradle, no device commands.

## Where things stand (summary)

- B, C and D are validated on the Motorola by automated checks (see the three sheets). TalkBack spoken output is pending manual review. Legibility at 200 % font is pending manual review.
- PoC-6 executed in part, with limitations (below). PoC-8 is pending until the next session; its sheet is prepared: `poc/results/poc-8-nfc.md` (NOT EXECUTED).
- Increment E is not started.
- **D19-N1 closed** by the owner on 10 Nov 2026: an Intention has at most 80 visible characters (Unicode extended grapheme clusters). Implemented and JVM-tested on 12 Nov 2026 (`Graphemes`, validator, counter, Renderer truncation). Open note D19-N2 (Space name counting unit) is OPEN. The device check was done by the owner on 12 Nov 2026 (thumbs-up, flag and family emoji consistent with the JVM; combining accent not typed).

## Gate before Increment E (owner rule)

Increment E starts only after all of these are done (state on 12 Nov 2026):

1. TalkBack reviewed by the owner (B, C, D): PENDING.
2. ~~Legibility reviewed by the owner (light and dark, normal font and 200 %).~~ Done 12 Nov 2026 (owner).
3. PoC-8 executed: PENDING.
4. ~~The Unicode counting semantics of an Intention is defined (D19-N1).~~ Closed: decided 10 Nov 2026 (graphemes), checked on the device 12 Nov 2026.

Files:
- Owner checklist: `docs/validation/manual-review-checklist.md`
- Visual review notes (record only, no UI change): `docs/validation/visual-review-notes.md`
- PoC-8 sheet (prepared): `poc/results/poc-8-nfc.md`

## Closed point: Intention length counting semantics (D19-N1)
- Owner decision, 10 Nov 2026: "An Intention can have at most 80 visible characters, defined as Unicode extended grapheme clusters." The value 80 does not change. Detail in `decisions.md` section 4.12.
- The validator, the on-screen counter and the Renderer truncation use the same domain function (`Graphemes`). The notification body limit stays 160 code points.
- Caveat: JVM and device Unicode data can differ for very new emoji. Device check done by the owner on 12 Nov 2026 (checklist section 9): thumbs-up, flag and family emoji consistent with the JVM; the combining accent was not typed (JVM only).
- New open note D19-N2: Space name counting unit (still code points, 50). The owner decides.
## Increments

| Increment | State | Evidence |
|---|---|---|
| A. Domain | Done | `d1c26e3`; JVM tests |
| B. `:app` structure | Implemented and pushed. Device re-checked 9 Nov 2026: navigation, theme, language, 200 % font, rotation pass. TalkBack was enabled and bound, but focus movement and spoken output are NOT verified by automation. **Not fully validated** until the owner's TalkBack and legibility check | `docs/validation/increment-b-device.md` (section "9 Nov 2026 re-check") |
| C. Onboarding, permissions, Home | Implemented and pushed. Device re-checked 9 Nov 2026: full onboarding, skip, resume at the first unanswered step, real permission states, Detection stopped (never Active), No active intention, links to system settings: pass. Open low issue: one unexplained "restricted background" observation after `pm clear` (not reproduced). TalkBack spoken output and onboarding at 200 % pending | `docs/validation/increment-c-device.md` (section "9 Nov 2026 re-check") |
| D. Intentions | Device-validated 9 Nov 2026: create, empty rejected, 81 refused / 80 accepted, 5 active and sixth refused, archive, reactivate refused at 5 / allowed at 4, delete cancel and confirm, persistence after a real Recents swipe: pass. 200 % list: pass (delete dialog at 200 % not verified). Emoji input on the device not verified (domain tests cover surrogate pairs). TalkBack spoken output pending. Intention EDIT (5.5) is a separate PENDING task, not part of Increment D | `docs/validation/increment-d-device.md` |
| E to H | **E not started** (gated: see "Gate before Increment E"). F to H not started | |

Instrumented `NavigationTest`: 2/2 passed on the device (9 Nov 2026).

## Tests that passed today (9 Nov 2026, owner's work PC)

| Command | Result |
|---|---|
| `:domain:test` | 121 tests, 0 failures |
| `:app:testDebugUnitTest` | 55 tests, 0 failures |
| `:app:assembleDebug` | Builds |
| `.kiro/hooks/scripts/check-privacy.ps1` | OK |
| Merged debug manifest | Permissions `PACKAGE_USAGE_STATS` and `POST_NOTIFICATIONS` only (plus the Compose self-defined receiver permission). No INTERNET |

Robolectric runs the real Room code and Compose UI on the JVM. It is not a substitute for the device.

## Device results (Motorola edge 60 fusion, Android 16, 9 Nov 2026)

- B, C, D checks and the instrumented test: see the table above and the three sheets.
- Observed by automation only: `uiautomator` dumps, `adb input`, `appops`, `pm`. Real TalkBack speech cannot be heard by the automation.

## PoC-6 (permissions): executed in part, provisional

Sheet: `poc/results/poc-6-permissions.md`. Real FUGA app, no Monitor_Service. No decision is closed.

- Timings are upper bounds of about 2.3 s (the `uiautomator dump` itself takes about 2.2 s); about 3.2 s at most including a cold start.
- Revoking POST_NOTIFICATIONS kills the process (foreground and background). Revoking usage access does not.
- No periodic refresh in the foreground: state is read on resume (and after the notification dialog returns).
- The system notification dialog is not shown after the second denial; FUGA shows the same "declined or could not be completed" message with a settings button.
- Not measured: revocation with the service active (60 s and 5 s targets), unplugged device, Doze, swiped task, direct battery exemption dialog in FUGA. These need the Monitor_Service.
- Requirement 3.4 was amended (process-termination sentence only) and keeps the 60 s and 5 s targets as `[PENDING: PoC-6]` for the service case.

## What still needs the owner

- Spoken TalkBack output in B, C and D (steps are in the B and D sheets). Still pending on 12 Nov 2026.
- ~~Subjective legibility; onboarding and delete dialog at 200 %.~~ Done 12 Nov 2026 (owner).
- ~~D19-N1 device check.~~ Done 12 Nov 2026 except the combining accent (JVM only).
- PoC-8 with the numbered tags.
- All of the above are laid out step by step in `docs/validation/manual-review-checklist.md`.
- If a "restricted background" notice ever shows on a normal install: Ajustes > Apps > FUGA > Batería.

## Device restoration

All original settings were verified equal at the end of the session: locale, theme, font scale, rotation, accessibility, permissions, battery whitelist, NFC off, lock untouched (full tables in the Increment D and PoC-6 sheets).

Side effects:
- TalkBack was enabled and disabled once.
- The Android Accessibility Suite notification dialog was answered "No permitir".
- The owner removed the screen lock and must set it again himself.

FUGA was left installed with its data cleared, so the owner sees onboarding.

## Pending

- **PoC-8 (task 1.6):** pending until the next session. Probe built and installed 12 Nov 2026; sheet with the round script, NOT EXECUTED: `poc/results/poc-8-nfc.md`.
- PoC-3 (battery) and PoC-5 (reboot) are not executed.
- `MigrationTestHelper` tests: pointless until a second schema version exists (Increment E).

## Open decisions

- D2 (prolonged-session definition; provisional values), D10 (`specialUse` service), D12 (battery exemption) and D17 (notification discretion) stay open as the evidence stands. PoC-6 data say nothing about reliability, only about detection of the exemption state.
- Other gates listed in `tasks.md` stay as they are: D7 physical validation, DD1 to DD7 reconfirmation, D20 only if built.
- **DD4 decided (9 Nov 2026): option (b) approved.** The owner approved amending DD4: `AppContainer` plus plain controllers (state holders) with a container scope; a `ViewModel` per screen is not mandatory. `design.md`, `decisions.md` and `tasks.md` were aligned; no code changed.

## Known limitations

- Intentions cannot be edited yet (requirement 5.5, task 6.4). Edit is not in Increment D's scope.
- Associations: archive and delete call `IntentionAssociationCleaner`s inside the same Room transaction. The list is empty because no table references an Intention yet. The real Observed_App and Space cleaners come with E and F.
- Home hides the "No active Intention" card while the count has not been read yet, so it never claims there is none without knowing.
- The InsightEngine is not wired to the app yet, so "archived Intentions are excluded from the selection" (5.6) is guaranteed only by the stored `is_active` flag and the domain tests.
- Detection is still "Detection stopped" (no service; tasks 7.10 to 7.12 on HOLD). No `UsageEvents`, no notifications, no NFC.
- Bottom-bar labels ignore font scale above 1.0. The owner decided on 12 Nov 2026 to keep this behaviour.
- No app icon yet.
- The work PC has no emulator; instrumented tests run only on the Motorola.

## How to resume

Next session plan, in this order:

1. Owner manual review with `docs/validation/manual-review-checklist.md` (TalkBack, 200 % font, Spanish, delete dialog, onboarding, bottom bar). Findings go in the table at its end. Visual impressions go in `docs/validation/visual-review-notes.md` (no UI change until the owner decides).
2. ~~Decide the counting semantics (D19-N1).~~ Done (10 Nov 2026). Pending: D19-N2 (Space name unit).
3. PoC-8 with `poc/results/poc-8-nfc.md`: the owner turns NFC on, holds the tags, and NFC is turned off again at the end.
4. Only then Increment E (Observed apps): `ObservedApp` entity with `preferredIntentionId` (FK SET NULL), the first Room Migration (1 to 2) with `MigrationTestHelper`, and the real Observed_App association cleaner.

Routine start: `git pull` on `main`, then `.\gradlew.bat :domain:test :app:testDebugUnitTest :app:assembleDebug`.

## Next step

Owner manual review (step 1 above). Nothing from E is started.

## Update 22 Nov 2026: B3 requested session stopped at pending onboarding
- **Device availability:** the Motorola Edge 60 Fusion was authorized and connected through the approved adb path. Device time was read as 13:06:27 at the baseline and 13:22:25 at the final check. NFC was enabled. No system time or time zone was changed.
- **Read-only baseline:** existing build ed403ca (code 7b70032, Room 8); integrity check OK; 1 Intention, 2 observed apps, 5 Spaces, 3 Invitation records, 0 Arrivals, 1 normal limit row and 0 Demo limit rows. Preferred Intention associations were absent for both observed-app rows. The prior 3 Invitation records remained. The Arrival schema had no token/hash/package/raw-usage fields and no raw usage-event table was present in the pulled copy.
- **Block 1:** an A1 read was attempted with FUGA closed and outside Recents, but FUGA did not come to the foreground and no Arrival was written, so A1 is NOT VERIFIED. Onboarding was then opened normally and remained visible; the owner read Space 1 once while onboarding was visible. No Arrival was written, so A15 is VERIFIED for this run. A2–A7 and A9–A14, A16–A18 remain NOT VERIFIED. A8 was SKIPPED because no unregistered, foreign or weak tag was used. The neutral message and timing were not observed.
- **Block 2:** not started. The requested approved-Intention re-association could not be reached safely while onboarding remained pending. Demo_Mode and detection were left unchanged; no reset, deletion, data cleanup, or other destructive action was performed.
- **Owner action required before continuation:** explicitly complete the existing onboarding without resetting it, or provide another approved non-destructive route to the normal UI. The requested session must then be resumed from the baseline; no onboarding reset is permitted.
- **Pending:** all requested History and Demo-flow checks in this session, plus P6/P7/P8/P9/P10/P11 and all accessibility/font/lock-screen/foreign-tag checks unless separately run. The destructive-data list remains awaiting confirmation: deleting a Space (Arrivals remain with Space removed), deleting all History (Invitations/Arrivals only; limits remain), deleting a temporary Intention (causes Intention deleted), and resetting demo_limit_state only. None was executed.
## Update 22 Nov 2026: Arrival message investigation (owner saw no message)
- **Observed:** during the watcher window (phone 18:21:25 to 18:24:35) the owner touched the Space 1 tag once with FUGA open on Spaces and saw no message. The database copy shows the Arrival count went from 6 to 7. The new row is for Space 1, has no linked Invitation (the 60-minute window had passed) and Demo flag 0. The previous Arrival was about 14,000 s earlier, so the debounce did not apply. The touch was delivered and recorded.
- **Screen evidence:** screenshots at +1 to +1257 ms after the watcher noticed the new row show the Spaces screen with the visit-noted card directly under the NFC card, in the top third of the screen, fully legible, not under system bars. From +1703 ms on the card is gone and the list moves up. The screen did not navigate. The compositor log shows the Activity buffer queue was idle, drew the frame with the card at 18:24:17.413 and the next frame 2012 ms later, so the card was visible about 2 s. The two uiautomator dumps finished after the card was gone and contain no card text. The screenrecord file was pulled and then removed from the phone; its variable frame rate made the card duration read about 1 s there, so it is not used for the duration.
- **Logcat:** no exception and no Activity recreation around the touch. The NFC service reported an NDEF detection timeout on the tag at 18:24:17.30 right before the Arrival write; the Arrival was still recorded.
- **Conclusion (certainty: high for what happened, medium for why it was not noticed):** the message was shown for the designed 2 s at the designed place. It is a perception problem (short, no sound or vibration, the phone is held against the tag while it appears), not a delivery or state problem. A1 and A3 were not exercised. No production code was changed.
- **Tests added (JVM):** SpacesArrivalNoticeTimingTest (real 2000 ms in virtual time: set at t=0, present at 1999 ms, gone at 2000 ms; leaving the screen clears it, a destroyed Activity keeps it) and SpacesArrivalNoticeVisibilityTest (card in the semantics tree with a polite live region, displayed on a 360x640 dp viewport with content taller than the viewport). All pass.
- **Proposed, not applied:** see the owner report; any change to the duration or the wording needs approval.