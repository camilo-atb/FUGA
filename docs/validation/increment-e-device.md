# Increment E, device validation (14 November 2026)

Facts only. Device: Motorola Edge 60 Fusion, Android 16 (API 36), locale es-US, connected by adb. Build: debug APK of the working tree after Increment E (commit 91776bd on origin/main; the APK was built from the working tree before that commit). Method: `adb install -r` without clearing data, then uiautomator dumps and taps; the database was read with `run-as` (debug build) to confirm what was saved. No screenshots were taken. No device setting was changed; only FUGA's own data (see "Changes to FUGA data").

## Catalog used by the APK

The real `PackageManagerAppCatalog` (MAIN/LAUNCHER query covered by `<queries>`, D11). The simulated `FakeAppCatalog` exists only in the unit tests; the APK never shows the "Simulated list" label because it never uses the simulated list.

## Manifest evidence (aapt2 on the debug APK)

- `uses-permission`: `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS` only (plus the AndroidX-generated `com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, which was already there). No `INTERNET`, no `QUERY_ALL_PACKAGES`.
- `<queries>` with one `<intent>`: action `android.intent.action.MAIN`, category `android.intent.category.LAUNCHER`. No `<package>` or `<provider>` entries.
- `.kiro/hooks/scripts/check-privacy.ps1`: `privacy-check: OK.`

## Database migration 1 to 2 on the real device

| Step | Result |
|---|---|
| Before installing: Intentions screen of the installed (version 1) build | 1 active Intention (`Activas (1 de 5)`), listed by name |
| `adb install -r` (no data cleared) | `Success` |
| App opens after the upgrade | Yes. No crash. `logcat` has no `FATAL EXCEPTION` for `com.fuga.app` (the FATAL entries present belong to uiautomator itself, started twice at once, and to an older PoC process) |
| Intentions screen after the upgrade | Same 1 active Intention, same text |
| Database after the walk (read with `run-as` and `sqlite3` from Python) | `user_version` 2; table `observed_app` exists; the Intention row is intact |

Result: the migration ran on the real device without losing the Intention. The app showed the onboarding welcome screen both before and after the install (onboarding is not complete on this device); it was left with "Configurar más tarde" (FUGA's own flow).

## Walk of the Apps screen (real list)

| Check | Result |
|---|---|
| List shown | Yes. 114 launcher apps expected (`cmd package query-activities` for MAIN/LAUNCHER gave 115 packages, minus FUGA itself). The screen listed them by label, sorted ignoring case, each with "No observada" as text. Not counted one by one on screen |
| Select `Feed de demostración` (own `:demo-feed`) | Row shows "Observada"; Threshold field appears with 15; the help text says "De 5 a 120 minutos" |
| Threshold 4, "Guardar umbral" | Refused. Message: "El umbral debe ser un número entero de 5 a 120 minutos. Se mantiene el anterior." The field keeps 4 |
| Threshold 20, "Guardar umbral" | Accepted; the error disappears |
| Restart (force-stop, reopen) | The Threshold field shows 20 after restart |
| Preferred Intention | The picker offered "Ninguna" and the one active Intention. After the tap, the database held `preferred_intention_id` = that Intention's id and `threshold_minutes` = 20 |
| Deselect | Row shows no Threshold field or picker; the database `observed_app` table has 0 rows; the Intention is still there |
| Home | With the app selected there was no "Ninguna app seleccionada" notice. After deselecting, the notice and "Elegir apps" were shown again. Detection stays "inactiva/detenida": no service exists in this increment |

Limits of these checks:

- uiautomator reports the Compose controls (toggle rows, buttons, radio rows) as plain views with `checkable`/`clickable`/`checked` false, also the existing Intentions buttons from Increment D. The selected state of the toggles and radios was therefore confirmed through the database and the visible state text ("Observada"), not through the accessibility attributes.
- The semantics of the controls (field error text, live regions, toggle and radio states, 48 dp height) are covered by the Robolectric Compose tests, not by this device walk.
- TalkBack spoken output, 200 % font and rotation on the new screen: not verified on the device. The owner's TalkBack re-check also covers the new Threshold field error (same pattern as F-TB-1).
- Icons: loaded in memory. Whether every row shows an icon was not inspected (no screenshots of third-party apps).
- Uninstall reflection (1.9, PoC-9) was not tested.

## Changes to FUGA data on the device

- The test app `Feed de demostración` was selected, changed and deselected; the `observed_app` table ended empty.
- "Configurar más tarde" was tapped twice on the onboarding welcome screen (the app opens on it while onboarding is not complete). No other FUGA setting changed.
- Not changed: locale, font scale, night mode, rotation, accessibility services, NFC (original state in `scratch/restore-14nov.txt`).

## 14 Nov 2026, second session (re-check with the current APK)

Facts only. The APK was built from the working tree = 91776bd plus the language fix described in `docs/validation/language-change-flicker.md`. Device: reference device, Android 16.

Results (measured):

- Apps screen: Spanish and English text seen on screenshots of Apps, Home, Intentions, Settings, Spaces and History. Dark and light themes seen.
- Threshold: 4 was refused with "El umbral debe ser un número entero de 5 a 120 minutos. Se mantiene el anterior." shown under the field (red outline). 20 was accepted and the error disappeared.
- Select and deselect of the own `Feed de demostración` demo feed worked. After deselect, `observed_app` had 0 rows (the Intention was untouched, count 1).
- Preferred Intention: the radio group showed "Ninguna" and the one active Intention. Choosing it stored `preferred_intention_id` (database read, user_version 2).
- Persistence: after `am force-stop` and reopen, the database still held Threshold 20 and the preferred Intention. The screen showed 20 and the radio selected.
- 200 % font (font_scale 2.0), portrait: the Apps card with the selected app is readable, the name wraps to two lines, and the field, helper text, button and radio group fit with no clipping. The bottom bar labels stay capped.
- Rotation to landscape with 200 % font: the Apps screen stays on Apps, but the content area is almost gone. The top bar and the bottom bar take most of the height, and only the heading and the intro text fit above the bottom bar. Scrolling of the list in that state was NOT tested. Logged as usability finding V-1 (see `docs/visual-evaluation-14nov.md`). Landscape at font 1.0 was not checked.
- Empty state of the Apps list (no launcher apps) cannot be produced on the device. It is covered only by the Robolectric tests. The Home "no apps" notice was already walked on 14 Nov (first session).

Not executed:

- TalkBack spoken output on the Apps screen (toggle state, Threshold error announcement, radio group). Spoken output cannot be captured by adb, so this stays with the owner.
- Compose androidTest on the device, PoC-9, uninstall reconciliation.

Therefore Increment E is NOT declared fully validated.

Device restored: font_scale 1.0, accelerometer_rotation 0, user_rotation 0, locale system (app locales empty), theme System, TalkBack untouched (accessibility null), observed_app 0 rows. Not changed: NFC, airplane mode, zen, lock.

Build and tests at this point: `:domain` 148, `:app` 99 (two new tests in `LanguageChangeTest`), 0 failures, `assembleDebug` and `lintDebug` green.

## 14 Nov 2026, third session: V-1 and V-6

Facts only. Reference device: Motorola Edge 60 Fusion, Android 16 (API 36). All values measured 14 Nov 2026.

### V-1 (owner: mandatory before F)

- **Cause:** with a window shorter than 480 dp (landscape phone), the top bar plus the bottom bar left almost no content height at 200 % font.
- **Fix (minimal):** new `AppNavigationLayout` (`app/src/main/kotlin/com/fuga/app/core/AppNavigationLayout.kt`). Below `COMPACT_HEIGHT_DP` = 480 dp of screen height it shows no top bar and no bottom bar. A side rail, 88 dp wide and scrolling by itself, holds Settings (icon, contentDescription "Abrir ajustes") and the five destinations with their labels. The labels stay capped at font scale 1.0 (owner decision, 12 Nov). The content gets the full height; all screens were already vertically scrollable. With enough height, the top bar and bottom bar are unchanged. Rotation is not locked and text is not reduced. `AppScaffold` now calls the new layout.
- **Tests** (Robolectric, `AppNavigationLayoutTest`, 3 tests; windows 891x411 dp landscape and 411x891 portrait; font scale 2.0):
  - In the short window the scrollable content uses at least 95 % of the window height.
  - Every destination and Settings are reachable and displayed (the rail scrolls).
  - The Threshold select toggle and the "Guardar umbral" button can be scrolled to, displayed and clicked in the short window.
  - In the tall window the bars exist and the content is smaller than the window.

### Device check (landscape, font 2.0, Spanish, dark)

| Check | Result |
|---|---|
| Home | The rail shows Settings and all five labels fully visible. The content (title, intro, first card with its button) uses the full height. |
| Apps, demo feed (`Feed de demostración`) selected | Card, Threshold field, helper text, Save button and the "Intención preferida" heading are visible. |
| Numeric keyboard open | The window resizes, the field stays visible and the list scrolls. "Guardar umbral" could be scrolled to and tapped with the keyboard open. |
| Refusal for 4 | The message shows below the field in full, with the red outline. Save and the preferred-Intention heading are below it. |
| Portrait at font 1.0 after rotating back | Top bar and bottom bar as before; the Apps screen was kept. |

### Not checked on the device

- Intentions and Settings in landscape at 200 %.
- Landscape at font 1.0.
- A display with a cutout.
- 3-button navigation.
- TalkBack in the rail (owner).

### V-6 (formal check, no device needed)

The selected label is drawn in `secondary` on the bar, not on the pill. The pair was added to the contrast test: dark #C084FC on #1E293B = 5.54, light #9333EA on #F8FAFC = 5.14, both PASS (4.5:1). No color change. Details: `docs/visual-evaluation-14nov.md`.

### Language regression

`LanguageChangeTest` now has 3 tests (see `docs/validation/language-change-flicker.md`). Device verification of es to English, English to Español and Español to system was done on API 36 only (0 black frames out of 28, no relaunch event). API 29 to 35 are not verified.

### Test totals

`:domain` 148, `:app` 103 (99 + 3 layout + 1 language), 0 failures.

### Device restored

font_scale 1.0, accelerometer_rotation 0, user_rotation 0, accessibility null, observed_app 0 rows.

## 14 Nov 2026, owner manual review (partial, paused)

Facts only. The owner did the review on the reference device with TalkBack on. The APK was built at commit cc79831. Checklist: `docs/validation/manual-review-e-checklist.md`. The results below are what the owner reported (spoken text translated from Spanish; `<app>` stands for the app the owner selected). Sections 3, 4 and 5 of the checklist are NOT DONE yet. The review resumes in the next session at checklist step 3. Nothing here is inferred; any check not listed as OK was not reported as OK.

### Results

| Check | Result | Owner report |
|---|---|---|
| 1.1 | PROBLEM | Each Apps row is spoken as "Not checked. Observar <app>. Observar <app> not observed. Checkbox. Double tap to toggle". The name is read twice. The rest of the focus flow was reported as correct. |
| 1.2 | PROBLEM | Same cause as 1.1: name and action repeated. |
| 1.3 | NOT DONE | No duplicate labels were tried. |
| 1.4 | PROBLEM | Checking the box announces nothing. Only touching an already checked row again speaks "Item checked. Observar <app>. <app> observed. Checkbox. Double tap to toggle". The Threshold field appears and its name includes the app ("15, edit box, Umbral en minutos para <app>, Umbral en minutos, helper text..., then the list of available actions"). |
| 1.5 | PROBLEM | Unchecking announces nothing. The owner only heard "keyboard hidden" in one case. Another touch is needed to hear "Not checked...". |
| 1.6 | OK | Saving 4 speaks by itself "El umbral debe ser un número entero de 5 a 120 minutos. Se mantiene el anterior". |
| 1.7 | OK with note | Focusing the field says "Error. <message>", then "editing. 4, edit box, Umbral en minutos para <app>", then repeats the message at the end. |
| 1.8 | PROBLEM | With 20 the error disappears. After "Guardar umbral" the numeric keyboard and the text cursor stay in the field, nothing is announced on a successful save, and the owner cannot tell whether it was saved. |
| 1.9 | OK with notes | The group is announced "Intención preferida, heading". Options are spoken, for example "Selected, sin Intención preferida para <app>. Ninguna. Radio button, one of two. In list, two items". Choosing the other option speaks "Selected". Moving back to it speaks "Selected. Intención preferida para <app>. <name>. <name>. Radio button 2 of 2" (the name twice). |
| 1.10 | Done | Deselected. Only "keyboard hidden" was spoken. |
| 2.1 | OK | Saving empty speaks by itself "Error: el texto es obligatorio. Escribe unas pocas palabras para tu intención". Saving again with the error already active says nothing. Focusing the field speaks the error, then the field label, then the error again, then the actions. |
| 2.2 | OK | Over 80 characters speaks "Error. Una intención puede tener hasta 80 caracteres" by itself. |
| 2.3 | PROBLEM | The counter ("83 de 80 caracteres") is never spoken and cannot be focused alone. The field takes input and counter together. |
| 2.4 | OK | A valid text speaks "Intención guardada". Delete: opening the dialog speaks only the title "¿Eliminar esta Intención?" (text and buttons are reached by swiping, normal dialog behavior, no verdict). After confirming it speaks "Intención eliminada" with the Intention's name: OK. |
| Sections 3, 4, 5 | NOT DONE | Not started. |

### Findings (none fixed; the owner decides)

| ID | Finding | Severity | Proposed correction |
|---|---|---|---|
| F-TB-2 | The name is spoken twice in app rows and in the preferred-Intention options (description plus visible text). | low/medium | One merged item per row ("<app>, not observed, checkbox, double tap to toggle"). Same for the radio options. |
| F-TB-3 | Checking or unchecking an app is not announced (radio buttons do announce). | medium | Hypothesis (unverified): the row changes structure when the Threshold and picker appear. Give the row an explicit state description and a polite announcement, or keep the toggle node stable. Then re-test with TalkBack. |
| F-TB-4 | The error is spoken twice when the field is focused (Threshold and Intentions). | low | Expose the message once (error semantics or supporting text, not both). |
| F-TB-5 | Saving a valid Threshold gives no confirmation, and the keyboard and cursor stay. | medium | Clear focus and hide the keyboard on save, and give a polite confirmation such as "Umbral guardado". |
| F-TB-6 | Repeating an invalid save with an unchanged error is silent. | low | Re-announce the error. |
| F-TB-7 | The counter is not available to TalkBack. | medium-low | Include "N de 80 caracteres" in the field's state description (not announced on every key), or add a separate focusable counter. |

None of these findings is fixed. F-TB-1 (empty and too long) was re-verified as fixed by 2.1, 2.2 and 2.4. Increment E remains NOT fully validated. D2, D10, D12 and D17 stay OPEN. No task was ticked.

## 15 Nov 2026: owner review sections 3 to 5 and accessibility checkpoint

Reference device, Android 16. Code: commit cc099a9 (accessibility checkpoint) on top of 10ed472. Owner review with TalkBack on the build with the fixes. Results are the owner's reports. Third-party app names are written as "an app".

### Sections 3, 4 and 5 of the checklist

| Check | Result | Notes |
|---|---|---|
| 3.1 | OK with note | The rail is read first, then the content. After the list the focus returns to the rail. |
| 3.2 | OK | |
| 3.3 | OK with note | The focus stays on the rail item; the new content is not announced. |
| 3.4 | OK | |
| 4.1 to 4.7 | OK | Owner: "todo salió bien". All rail items reachable. |
| 5.1 to 5.4 | OK | |
| 5.5 | OK with note | With long text the field grows and the counter goes out of view behind the keyboard in landscape. The owner does not consider it a problem. |

F-TB-8 recorded (low): in landscape TalkBack lands on the first visible element of Settings, Intentions and Apps, not on the title. Proposal: move the focus to the title on screen change. Not implemented.

### Changes in cc099a9 and owner results

- F-TB-2: app rows expose the name once (row contentDescription "Observar <app>" plus stateDescription "Observada" or "No observada"; the visible texts are cleared from semantics). Preferred-Intention options expose the name once. Owner: name once in rows OK, preferred options name once OK.
- F-TB-3: the row's state is a stateDescription, so TalkBack speaks the change itself. An extra announceForAccessibility was tried and removed because the owner heard the state twice ("Observada, <app> observada"). After the removal, check and uncheck speak "Observada" and "No observada" once: OK.
- F-TB-5: the "Umbral guardado." confirmation is a polite live region inside the card of the saved app, under the Save button (before, it was above the whole list, off screen). After a valid save the field clears focus and the keyboard hides; a refusal keeps focus and keyboard. Owner: "Umbral guardado" spoken, keyboard closes, cursor leaves the field: OK.
- F-TB-7: the Intentions counter "N de 80 caracteres" is its own text node under the field (reachable by swiping), not a live region; on a refusal the message replaces it. Owner: counter reachable by swiping OK. While typing, TalkBack speaks the typed letters and words (keyboard echo of TalkBack); the counter is not spoken on each key: OK.
- "Intención guardada" is spoken on a valid save: OK. One single run on 15 Nov with the first fixed build had not spoken it; the re-test after the duplicate removal spoke it. Recorded as observed once, not reproduced.

### Comparison test and F-TB-9

On 15 Nov, on the build with the fixes, saving an invalid Threshold (4) and saving an Intention over 80 characters did not speak the error by itself. To compare, the previous APK built from cc79831 (without the 15 Nov changes) was installed and showed the same: invalid Threshold not spoken, over-80 not spoken, valid Intention "Intención guardada" spoken. On 14 Nov the same cc79831 build did speak both errors (checks 1.6 and 2.2).

Recorded conclusion: the same code behaved differently on two days, so the cause is probably the TalkBack or device state on 15 Nov, not a code regression. The cause is not identified.

**F-TB-9 (open, medium):** field error not announced by itself on 15 Nov on both builds. The message is visible and is part of the field's error semantics (read when the field is focused, per 14 Nov check 1.7). To re-test on another day before closing.

### Findings status after this review

| ID | Status |
|---|---|
| F-TB-2, F-TB-3, F-TB-5, F-TB-7 | Fixed in cc099a9, confirmed by the owner 15 Nov |
| F-TB-9 | Open, medium, environment suspected, to re-test |
| F-TB-4 (error spoken twice on focus), F-TB-6 (repeated invalid save silent), F-TB-8 (landscape focus), note 5.5 | Open, low, debt, not fixed |

### Tests and builds

`:domain` 148 and `:app` 113 tests, 0 failures. `assembleDebug` and `lintDebug` green. privacy-check OK.

### Device state after the session

font_scale 1.0, auto-rotate 0, user_rotation 0, accessibility services empty, accessibility_enabled 0, observed_app 0 rows. The Intentions table has 4 active Intentions (1 before the review). The extra ones were created by the owner during the tests and were not deleted by the agent (owner's data).

### Increment E status

Implemented, device-checked, owner manual review done. Recorded as "E validated with documented open findings" (the owner approved continuing on 15 Nov 2026). This does not claim zero issues. D2, D10, D12 and D17 stay OPEN. No task was ticked.
