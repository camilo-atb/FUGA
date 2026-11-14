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
