# Increment D device validation (9 Nov 2026)
- Build: `:app:assembleDebug` at HEAD `1e33bab`, versionName 0.1.0. Device: Motorola edge 60 fusion, Android 16 (API 36), system language Spanish (es-US). Font 100 % unless stated.
- Method: `adb input text` into the real text field, `uiautomator dump`, taps by label. Neutral test texts only. Nothing in product code was changed.
- The soft keyboard auto-corrects some words typed with `input text` ("Call a" became "Calle a", "the plants" became "they plants", the first letter is capitalised). That is the keyboard, not FUGA. The list shows what the keyboard committed.

| Check | What was done / observed | Result |
|---|---|---|
| Valid Intention | "Read a chapter": counter "14 de 80 caracteres" while typing; Save: notice "Intención guardada.", field cleared (counter back to 0), card appears under "Activas (n de 5)" with "Archivar" and "Eliminar". | Pass |
| Empty text | Save with an empty field: "El texto es obligatorio. Escribe unas pocas palabras para tu Intención." in the field's supporting text; nothing created. | Pass |
| 81 characters | Counter "81 de 80 caracteres"; Save: "Una Intención puede tener hasta 80 caracteres.", typed text kept, nothing created. | Pass |
| Exactly 80 characters | After deleting one character: "80 de 80 caracteres"; Save created it. | Pass |
| Emoji / surrogate pair | `adb input text` cannot type an emoji, so this was not tested on the device. The domain property tests cover surrogate pairs (code point counting); the screen counts with `codePointCount`. | Not verified on device |
| Five active, sixth | Five active reached ("Activas (5 de 5)"). A sixth: "Ya tienes 5 Intenciones activas. Archiva o elimina una para añadir otra." Neutral, text kept in the field, nothing created. | Pass |
| Archive | "Archivar: <text>" moved the card to "Archivadas (n)" with notice "Intención archivada."; the active count dropped. | Pass |
| Reactivate at 5 active | Refused: "Ya tienes 5 Intenciones activas. Archiva o elimina otra antes de reactivar esta." The archived one stayed archived. | Pass |
| Reactivate with fewer than 5 | After archiving another: "Intención reactivada.", back to "Activas (5 de 5)". | Pass |
| Delete: cancel | Dialog "¿Eliminar esta Intención?" + "\"Take a walk\" se borrará de este teléfono. No se puede deshacer." with "Cancelar" and "Eliminar". Cancel: the Intention is still listed. | Pass |
| Delete: confirm | Confirm: "Intención eliminada."; the Intention and the "Archivadas" section are gone. | Pass |
| Close from Recents | `KEYCODE_APP_SWITCH`, then a real swipe up on the FUGA card (no `force-stop`): the card disappeared and `pidof` returned nothing (process gone). Relaunch from the launcher: new pid, the same 5 active Intentions listed. This is Recents, not `am force-stop`. | Pass |
| Font 200 % | Populated Intentions screen: no node outside 1220x2712; heading, field, counter, "Guardar Intención" and the cards' buttons are whole and full width; the list scrolls and its last button ends above the bar; bar labels intact. The delete dialog at 200 % was not captured (the target card had scrolled off); not verified. | Pass (list), dialog not verified |
| TalkBack | The accessibility tree is the evidence: every action has a content description that names its Intention ("Archivar: Read a chapter", "Eliminar: Read a chapter"), section headings use `heading()` in code, the status line is a polite live region, the field has a label. Real TalkBack on this screen was not driven (see the Increment B sheet: focus is not observable by automation). | Not verified (needs the owner) |

## Instrumented test
`:app:connectedDebugAndroidTest`: 1 class (`NavigationTest`), 2 tests run, 2 passed, 0 failed, 0 skipped (report XML `tests=2 failures=0 errors=0`). Screen was on. The task uninstalled FUGA; the APK was reinstalled afterwards.

## Issues
| # | Severity | Issue | Status |
|---|---|---|---|
| 1 | Info | Emoji input could not be automated; surrogate pairs rest on the domain tests. | The owner can type an emoji and watch the counter. |
| 2 | Info | The first scripted save after typing looked ignored because the dump was taken 0.8 s after the tap; saves were fine when waiting 1.2 s. Tool timing, not an app defect. | None |
| 3 | Info | Test data: the Intentions created here were left in place until the final `pm clear`, which removed them. | Done |

## What still needs the owner
- Spoken TalkBack output on the Intentions screen: each "Archivar/Eliminar" button should be announced with its Intention's name, the notices ("Intención guardada.", the limit message) should be read when they appear, the headings "Nueva Intención" and "Activas (n de 5)" should be reachable by heading navigation.
- Typing an emoji or a letter with combining accent to confirm the 80-character counter.
- Subjective look of the screen at 200 % in light and dark.

## Device state restored (9 Nov 2026)
FUGA was left installed, version 0.1.0, data cleared with `pm clear com.fuga.app` (so the owner sees onboarding), screen awake, no script of mine running. `pm clear` was also used before the onboarding walk (Increment C); that is FUGA's own data only.
Side effects recorded: TalkBack was enabled and disabled once; the "Android Accessibility Suite" notification dialog that appeared was answered "No permitir". `stay_on_while_plugged_in` was set to `usb` for a few seconds by mistake and set back to 0.

| Setting | Original | Final |
|---|---|---|
| system locale `persist.sys.locale` / `system_locales` | es-US | es-US / es-US |
| night mode | yes | yes |
| font_scale | 1.0 | 1.0 |
| accelerometer_rotation / user_rotation | 0 / 0 | 0 / 0 |
| enabled_accessibility_services | null | null |
| accessibility_enabled | 0 | 0 |
| low_power | 0 | 0 |
| screen_off_timeout | 1800000 | 1800000 |
| stay_on_while_plugged_in | 0 | 0 |
| lock | disabled (true) | true (untouched) |
| GET_USAGE_STATS (com.fuga.app) | default | default |
| RUN_ANY_IN_BACKGROUND | default | default |
| POST_NOTIFICATIONS | granted=false, flags USER_SENSITIVE_WHEN_GRANTED/DENIED | granted=false, same flags |
| deviceidle whitelist, fuga entries | 0 | 0 |
| zen_mode | 0 | 0 |
| NFC | off (untouched) | mState=off |
| keyguard | not showing | not showing |
| standby bucket (system managed, info) | 40 | 10 (active, from recent use) |
