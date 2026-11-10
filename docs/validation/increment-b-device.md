# Increment B: device validation (automated part)

- Date: 8 November 2026
- Build: `com.fuga.app` debug, versionName 0.1.0
- Device: Motorola edge 60 fusion, Android 16 (API 36), 1220x2712 px, density 450 (2.8125 px/dp). The device system language is Spanish (es-US), so "system language" renders Spanish.
- Method: `:app:connectedDebugAndroidTest`, uiautomator dumps, `adb input`, background pixel sampling from screencaps. No screenshots kept.
- Status: built and device-checked (automated). The manual TalkBack check is pending (owner). Not fully validated.

## Automated tests

| Test | Result |
|---|---|
| `:app:connectedDebugAndroidTest` (`NavigationTest`) | 2 run, 2 passed, 0 failed (also after the fix below). The first attempt failed 2/2 with "No compose hierarchies found" because the screen was off (device dozing); it passed after waking the screen. That was an environment problem, not an app or test bug. Note: the task uninstalls the app, so FUGA was reinstalled afterwards. |
| `:app:testDebugUnitTest` | 14 tests, 0 failures (`ContrastTest` 5, `StringParityTest` 3, `ThemeModeTest` 3, `LanguageTagsTest` 3) |
| `:domain:test` | up to date, green (88 tests from increment A) |

## Device checks

| Check | What was done / observed | Result |
|---|---|---|
| Install and launch | `:app:assembleDebug`, `adb install -r`, `MainActivity` resumed | Pass |
| a. Navigation | Home, Intentions, Apps, Spaces, History via the bottom bar, and Settings via the gear. Each heading matched its section. Back from Settings returns to Home and stays in the app. One early dump (first tap, from Settings) showed the Home body; four later repeats of that path (from Home and from Settings) showed the correct "Intenciones" screen. Treated as a stale dump while the transition ran. | Pass (one unreproduced observation) |
| b. Theme | Background sampled: System with night yes = (15,23,42) dark; System with night no = (248,250,252) light, live; Dark with night no = dark; Light with night yes = light; back to System = dark. Landscape and portrait keep the choice. | Pass |
| c. Language | System shows Spanish; English tap shows English at once; Español shows Spanish; "Use system language" shows Spanish and clears the app locale. English and Español choices survived `am force-stop` and relaunch. The choice persists. Device system language not changed. | Pass |
| d. Font scale 200 % | Every screen dumped: headings, bodies and all bottom-bar labels present with bounds inside 1220x2712. Settings content ends at y=2181, above the bar (2351), so it fits and nothing scrolls. **Issue found:** bottom-bar labels broke in the middle of words (Intenc-iones, Espaci-os, Histor-ial) in Spanish. Fixed, see below. | Pass after fix |
| e. Accessibility tree | Gear has content-desc "Abrir ajustes"; each bar item and radio row is a clickable node whose label is a child text; radio rows are `selectable` with role RadioButton in code; headings use `heading()` in code (uiautomator does not expose the heading flag, so this is read from source, not observed). Touch targets: gear 135x135 px = 48 dp; bar items 225x225 px = 80 dp; radio rows 135 px = 48 dp high. | Pass for tree and sizes; real TalkBack not verified |
| f. Contrast | JVM `ContrastTest` is the authority and is green. Visual note: dark and light bar text looked legible in the bar crops taken at 200 % (subjective, not a substitute for the owner's check). | Pass (JVM) / subjective pending |
| g. Rotation and recreation | With accelerometer_rotation 0, user_rotation 1 then 0: destination (Spaces), language and theme (Dark, later Light) survived rotation and returned in portrait. After `am force-stop` the destination returns to Home and the theme returns to System (Light turned dark again with night mode on). This is the expected, documented behaviour: theme is in memory until persistence (task 12.4/2.4) exists. | Pass (reset after process death is expected) |

## Issues found

| # | Severity | Issue | Status |
|---|---|---|---|
| 1 | Medium | At font scale 200 % the bottom-bar labels wrapped mid-word in Spanish ("Intenciones", "Espacios", "Historial"). Nothing was clipped, but it read badly. | Fixed in `AppScaffold.kt`: only the bar labels ignore font scale above 1.0 (`LocalDensity` capped at 1.0f). Trade-off: bar labels do not grow with the system font. Screen text keeps the full scale. Re-checked with a bar crop at 200 %; instrumented test re-run green. The owner may prefer another approach (shorter labels or icon-only bar at large scales); this stays open as a follow-up. |
| 2 | Low | Theme choice is lost on process death (in memory). | Expected until persistence exists (12.4, 2.4). |
| 3 | Info | The connected Android test uninstalls the app from the device. | Reinstall after running it. |

## Remains manual (owner)

TalkBack check, pending. Steps:
1. Settings > Accessibility > TalkBack, turn it on (and later off the same way).
2. Open FUGA. Swipe right through the screen: expect "FUGA", "Abrir ajustes, botón", the heading, the body text, and the five bar items announced with their names and "selected" for the current one.
3. Double-tap each bar item and check the new screen heading is announced.
4. In Settings, move through Theme and Language: each option should be announced as a radio button with its label and selected or not selected. Headings "Tema" and "Idioma" should be reachable with the headings navigation.
5. Check nothing is announced twice (icon plus label) and that Back from Settings behaves as expected.

Also manual: subjective legibility in light and dark at normal font and at 200 %.

## Device settings restored

font_scale 1.0 (original 1.0), accelerometer_rotation 0 and user_rotation 0 (original), night mode yes (original, toggled during the theme test and restored), enabled_accessibility_services unchanged (null; TalkBack was never enabled), system locale never changed. FUGA left installed and in the foreground; screen awake.

## 9 Nov 2026 re-check
- Build: `:app:assembleDebug` at HEAD `1e33bab` (the working tree only differed in `decisions.md`, which is not product code), `adb install -r`, versionName 0.1.0. `MainActivity` confirmed resumed.
- Device: Motorola edge 60 fusion, Android 16 (API 36), system language Spanish (es-US, never changed), night mode yes. Method: `uiautomator dump` texts and bounds, `adb input`, background pixel sampling (no screenshots kept).
- Checked in the owner's order. Nothing in product code was changed.

| Check | What was done / observed | Result |
|---|---|---|
| Navigation | Home, Intenciones, Apps, Espacios, Historial through the bar: each heading matched ("Intenciones" shows the new Intentions screen). Gear opens "Ajustes"; Back returns to "Inicio" and stays in FUGA. A second Back leaves the app (normal). | Pass |
| Theme | Pixel (600,1500): Light/night yes = (248,250,252); Dark/night yes = (15,23,42); System/night yes = dark; `cmd uimode night no` with System = light, live; Dark/night no = dark; Light/night no = light; System again with night yes = dark. Night mode restored to yes. | Pass |
| Language | English: heading, body, bar all English at once. Español: all Spanish at once. "Usar el idioma del sistema": Spanish (system is es-US). English and Español each survived `am force-stop` and relaunch. System locale untouched. | Pass |
| Theme persistence | After `force-stop` the choice was not asserted this time (the sample was taken on a screen that is not the settings background). The 8 Nov note (theme in memory until 12.4) is unchanged. | Not verified |
| Font 200 % | `font_scale 2.0`, all six screens dumped: no node outside 1220x2712, bar labels single-line and intact (Inicio, Intenciones, Apps, Espacios, Historial). Home and Intentions scroll; scrolled to the end, the last card/button ends at y=2306, above the bar. The populated Intentions screen is covered in the Increment D sheet. | Pass |
| Rotation | `accelerometer_rotation` 0, `user_rotation` 1: root bounds [0,0][2712,1220], destination (Espacios) kept. `user_rotation` 0: portrait again, same screen. | Pass |
| Legibility | `ContrastTest` (JVM) stays the authority (green on 8 Nov, not re-run today because no code changed). Subjective legibility was not judged by the automation. | Pass (JVM) / owner pending |
| TalkBack (automatable part) | Component exists (`com.google.android.marvin.talkback/.TalkBackService`, version 17.1). Enabled with the two `settings put secure` commands. `dumpsys accessibility` showed it in "Enabled services" and "Bound services" (label TalkBack). On first start TalkBack opened its own tutorial activity over FUGA and then an Android Accessibility Suite notification-permission dialog. Both were TalkBack's, not FUGA's. | Partly verified |
| TalkBack focus movement | Not observable: this device's `uiautomator dump` has no `accessibility-focused` attribute, and `input tap`/`input swipe` under TalkBack are touch-exploration events whose focus result cannot be read. Eight swipes and four explore taps returned no focused node. Not a FUGA defect. | Not verified (needs the owner) |
| TalkBack disabled | `enabled_accessibility_services` back to null, `accessibility_enabled` 0, `dumpsys accessibility` "Bound services:{}". The automation stayed usable throughout. | Pass |

### Issues
| # | Severity | Issue | Status |
|---|---|---|---|
| 1 | Info | Enabling TalkBack made the system ask whether "Android Accessibility Suite" may send notifications. It was answered "No permitir" so the dialog would not stay over the screen. That is a permission of another app (not FUGA, not in the original-state list). | Recorded; the owner can change it in system settings if wanted. |
| 2 | Info | Bar labels still do not scale above 1.0 (fix of 8 Nov); trade-off unchanged. | Open as noted on 8 Nov |

### What still needs the owner
Spoken TalkBack output cannot be heard by the automation. Steps (also in the 8 Nov list): turn TalkBack on in Settings > Accessibility; open FUGA; swipe right through Home and listen for "FUGA", "Abrir ajustes, botón", the heading, then the bar items with "seleccionado" on the current one; double-tap each bar item and listen for the new heading; in Ajustes check Tema and Idioma options announce as radio buttons with their state; check nothing is read twice; turn TalkBack off the same way. Also: subjective legibility in light and dark at normal and 200 % font.

### Restored
font_scale 1.0, rotation 0/0, accessibility null/0, night mode yes. Full table in the Increment D sheet.
