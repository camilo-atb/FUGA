# Manual review of Increment E (owner), checklist and results

Prepared 14 Nov 2026. The installed APK is the one built at commit cc79831 (V-1 side rail, V-6 contrast pair). Nothing is recorded as passed until the owner reports it. Result values: OK, PROBLEM (write what you heard or saw), NOT DONE.

Device state at the start (verified before this review): font scale 1.0, portrait, auto-rotate off, TalkBack off, language "system", theme "System". The app opens on the onboarding welcome while onboarding is not complete: tap "Configurar más tarde".

Changes you will make on the phone: TalkBack on/off, font size, auto-rotate or rotation. Put them back at the end (section 6).

## 1. TalkBack on Apps (portrait, font 1.0)

Turn TalkBack on. Open Apps. Swipe right to move the focus.

| # | Check | Result | Notes |
|---|---|---|---|
| 1.1 | Order: bar buttons, FUGA, "Abrir ajustes", heading "Apps observadas", intro, "Apps instaladas", then the rows. Nothing skipped, nothing repeated | | |
| 1.2 | Each row is announced with the app name and its state ("Observada" or "No observada"), as one item or a clear pair | | |
| 1.3 | Two rows with the same name: can you tell them apart? (known gap V-5, just note it) | | |
| 1.4 | Select an app (double tap): the state change is announced; the Threshold field appears and its name includes the app | | |
| 1.5 | Deselect it: the change is announced and the field disappears | | |
| 1.6 | Select again. In the Threshold field type 4, then activate "Guardar umbral". TalkBack announces the reason by itself (5 to 120 minutes, previous value kept) without you moving the focus | | |
| 1.7 | Move the focus to the field: it is announced as invalid with the same reason | | |
| 1.8 | Type 20, save: the error goes away; the field announces 20 | | |
| 1.9 | Preferred Intention: the group has a name; "Ninguna" and each Intention are announced with the selected/not selected state; choosing one announces the change | | |
| 1.10 | Deselect the app at the end (to leave the list clean) | | |

## 2. F-TB-1 on Intentions (TalkBack on, portrait)

| # | Check | Result | Notes |
|---|---|---|---|
| 2.1 | Save with the field empty: the cause is announced automatically (not only "Entrada no válida") | | |
| 2.2 | Type more than 80 visible characters (the counter should show it) and save: the "too long" cause is announced automatically | | |
| 2.3 | The counter ("N de 80 caracteres") is understandable when the focus is on it, and it does not talk on every key press | | |
| 2.4 | A valid text saves and "Intención guardada." is announced | | |

## 3. Side rail with TalkBack (landscape)

Turn auto-rotate on, or rotate the phone, with TalkBack still on and font 1.0 first.

| # | Check | Result | Notes |
|---|---|---|---|
| 3.1 | The focus order in the rail: Abrir ajustes, then Inicio, Intenciones, Apps, Espacios, Historial, then the content. Nothing skipped | | |
| 3.2 | Each rail item is announced with its name and whether it is selected | | |
| 3.3 | Activating an item moves to that screen and the focus goes to the content in a sensible place | | |
| 3.4 | Settings: "Abrir ajustes" opens Ajustes | | |

## 4. Font 200 %, landscape (TalkBack off for this part is fine)

Settings > Display > Font size: largest. Landscape.

| # | Screen | Everything readable, nothing cut, scrolls to the end | Notes |
|---|---|---|---|
| 4.1 | Inicio | | |
| 4.2 | Intenciones (including the delete dialog) | | |
| 4.3 | Apps (with an app selected: field, helper, Save, preferred Intention) | | |
| 4.4 | Espacios | | |
| 4.5 | Historial | | |
| 4.6 | Ajustes (theme and language options) | | |
| 4.7 | The rail: all items reachable; if they do not fit, it scrolls | | |

## 5. Rotation, persistence, keyboard

| # | Check | Result | Notes |
|---|---|---|---|
| 5.1 | With Apps open and an app selected, rotate portrait to landscape and back: you stay on Apps, the selection and the value in the field stay | | |
| 5.2 | Set the Threshold to 25, save, close the app from Recents, open it: Apps shows the app selected with 25 | | |
| 5.3 | Landscape, 200 %: tap the Threshold field. The keyboard does not hide the field. Type 4 and save: the error is visible, and "Guardar umbral" is reachable (scroll if needed) | | |
| 5.4 | Same in portrait at 200 % | | |
| 5.5 | Intentions field with the keyboard open in landscape at 200 %: field, counter, error and Save reachable | | |

## 6. Put the phone back

Font size to your normal one (it was 1.0 before this review), auto-rotate as you had it (it was off), TalkBack off, deselect any test app. Then say "listo".

## 7. Findings

If something fails, do not fix it silently: write the finding here with the screen, what you heard or saw, and the proposed correction. Findings found so far: none.
