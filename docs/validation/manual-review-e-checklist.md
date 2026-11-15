# Manual review of Increment E (owner), checklist and results

Prepared 14 Nov 2026. The installed APK is the one built at commit cc79831 (V-1 side rail, V-6 contrast pair). Nothing is recorded as passed until the owner reports it. Result values: OK, PROBLEM (write what you heard or saw), NOT DONE.

Device state at the start (verified before this review): font scale 1.0, portrait, auto-rotate off, TalkBack off, language "system", theme "System". The app opens on the onboarding welcome while onboarding is not complete: tap "Configurar más tarde".

Changes you will make on the phone: TalkBack on/off, font size, auto-rotate or rotation. Put them back at the end (section 6).

## 1. TalkBack on Apps (portrait, font 1.0)

Turn TalkBack on. Open Apps. Swipe right to move the focus.

| # | Check | Result | Notes |
|---|---|---|---|
| 1.1 | Order: bar buttons, FUGA, "Abrir ajustes", heading "Apps observadas", intro, "Apps instaladas", then the rows. Nothing skipped, nothing repeated | PROBLEM | Row spoken with the name twice ("Not checked. Observar <app>. Observar <app> not observed. Checkbox..."). Rest of the flow correct. F-TB-2 |
| 1.2 | Each row is announced with the app name and its state ("Observada" or "No observada"), as one item or a clear pair | PROBLEM | Same cause as 1.1: name and action repeated. F-TB-2 |
| 1.3 | Two rows with the same name: can you tell them apart? (known gap V-5, just note it) | NOT DONE | No duplicate labels tried. |
| 1.4 | Select an app (double tap): the state change is announced; the Threshold field appears and its name includes the app | PROBLEM | Checking announces nothing; only touching the already checked row again speaks "Item checked...". Threshold field appears and its name includes the app. F-TB-3 |
| 1.5 | Deselect it: the change is announced and the field disappears | PROBLEM | Unchecking announces nothing (only "keyboard hidden" once); another touch needed to hear "Not checked...". F-TB-3 |
| 1.6 | Select again. In the Threshold field type 4, then activate "Guardar umbral". TalkBack announces the reason by itself (5 to 120 minutes, previous value kept) without you moving the focus | OK | Spoken by itself: "El umbral debe ser un número entero de 5 a 120 minutos. Se mantiene el anterior". |
| 1.7 | Move the focus to the field: it is announced as invalid with the same reason | OK with note | "Error. <message>", then "editing. 4, edit box, Umbral en minutos para <app>", then the message again at the end. F-TB-4 |
| 1.8 | Type 20, save: the error goes away; the field announces 20 | PROBLEM | Error disappears, but after "Guardar umbral" the numeric keyboard and cursor stay, nothing is announced, and the owner cannot tell whether it was saved. F-TB-5 |
| 1.9 | Preferred Intention: the group has a name; "Ninguna" and each Intention are announced with the selected/not selected state; choosing one announces the change | OK with notes | Group "Intención preferida, heading"; options spoken with "Selected" and "Radio button, one of two"; choosing the other speaks "Selected". Moving back speaks the Intention name twice. F-TB-2 |
| 1.10 | Deselect the app at the end (to leave the list clean) | Done | Deselected; only "keyboard hidden" was spoken. |

## 2. F-TB-1 on Intentions (TalkBack on, portrait)

| # | Check | Result | Notes |
|---|---|---|---|
| 2.1 | Save with the field empty: the cause is announced automatically (not only "Entrada no válida") | OK | Spoken by itself: "Error: el texto es obligatorio. Escribe unas pocas palabras para tu intención". Saving again with the error active says nothing (F-TB-6). Focusing the field speaks the error twice (F-TB-4). |
| 2.2 | Type more than 80 visible characters (the counter should show it) and save: the "too long" cause is announced automatically | OK | "Error. Una intención puede tener hasta 80 caracteres" spoken by itself. |
| 2.3 | The counter ("N de 80 caracteres") is understandable when the focus is on it, and it does not talk on every key press | PROBLEM | The counter ("83 de 80 caracteres") is never spoken and cannot be focused alone; field and counter are one item. F-TB-7 |
| 2.4 | A valid text saves and "Intención guardada." is announced | OK | "Intención guardada" spoken. Delete dialog: only the title "¿Eliminar esta Intención?" on opening (rest reached by swiping, no verdict); after confirming "Intención eliminada" with the name: OK. |

## 3. Side rail with TalkBack (landscape)

Turn auto-rotate on, or rotate the phone, with TalkBack still on and font 1.0 first.

| # | Check | Result | Notes |
|---|---|---|---|
| 3.1 | The focus order in the rail: Abrir ajustes, then Inicio, Intenciones, Apps, Espacios, Historial, then the content. Nothing skipped | OK with note | Rail first, then the content; after the list the focus returns to the rail. |
| 3.2 | Each rail item is announced with its name and whether it is selected | OK | |
| 3.3 | Activating an item moves to that screen and the focus goes to the content in a sensible place | OK with note | The focus stays on the rail item; the new content is not announced. |
| 3.4 | Settings: "Abrir ajustes" opens Ajustes | OK | |

Results recorded on 15 Nov 2026 (owner).

## 4. Font 200 %, landscape (TalkBack off for this part is fine)

Settings > Display > Font size: largest. Landscape.

| # | Screen | Everything readable, nothing cut, scrolls to the end | Notes |
|---|---|---|---|
| 4.1 | Inicio | OK | |
| 4.2 | Intenciones (including the delete dialog) | OK | |
| 4.3 | Apps (with an app selected: field, helper, Save, preferred Intention) | OK | |
| 4.4 | Espacios | OK | |
| 4.5 | Historial | OK | |
| 4.6 | Ajustes (theme and language options) | OK | |
| 4.7 | The rail: all items reachable; if they do not fit, it scrolls | OK | All rail items reachable. Owner: "todo salió bien". |

Results recorded on 15 Nov 2026 (owner).

## 5. Rotation, persistence, keyboard

| # | Check | Result | Notes |
|---|---|---|---|
| 5.1 | With Apps open and an app selected, rotate portrait to landscape and back: you stay on Apps, the selection and the value in the field stay | OK | |
| 5.2 | Set the Threshold to 25, save, close the app from Recents, open it: Apps shows the app selected with 25 | OK | |
| 5.3 | Landscape, 200 %: tap the Threshold field. The keyboard does not hide the field. Type 4 and save: the error is visible, and "Guardar umbral" is reachable (scroll if needed) | OK | |
| 5.4 | Same in portrait at 200 % | OK | |
| 5.5 | Intentions field with the keyboard open in landscape at 200 %: field, counter, error and Save reachable | OK with note | With long text the field grows and the counter goes out of view behind the keyboard. The owner does not consider it a problem. |

Results recorded on 15 Nov 2026 (owner).

## 6. Put the phone back

Font size to your normal one (it was 1.0 before this review), auto-rotate as you had it (it was off), TalkBack off, deselect any test app. Then say "listo".

Result (15 Nov 2026): done. Device state after the session: font_scale 1.0, auto-rotate 0, user_rotation 0, accessibility services empty, accessibility_enabled 0, observed_app 0 rows. The Intentions table has 4 active Intentions (1 before the review). The extra ones were created by the owner during the tests and were not deleted by the agent (owner's data).

## 7. Findings

If something fails, do not fix it silently: write the finding here with the screen, what you heard or saw, and the proposed correction. Findings found in the review (14 Nov 2026, then 15 Nov 2026). The owner decides what to fix. Rows F-TB-2, F-TB-3, F-TB-5 and F-TB-7 below describe the 14 Nov state; they were fixed in cc099a9 (see the status list after the table).

| ID | Screen | What the owner heard | Severity | Proposed correction |
|---|---|---|---|---|
| F-TB-2 | Apps rows, preferred-Intention options | The name is spoken twice (description plus visible text). | low/medium | One merged item per row ("<app>, not observed, checkbox, double tap to toggle"); same for the radio options. Fixed in cc099a9, confirmed by the owner 15 Nov. |
| F-TB-3 | Apps rows | Checking or unchecking an app is not announced (radio buttons do announce). | medium | Hypothesis (unverified): the row changes structure when the Threshold and picker appear. Give the row an explicit state description and a polite announcement, or keep the toggle node stable, then re-test with TalkBack. Fixed in cc099a9, confirmed by the owner 15 Nov. |
| F-TB-4 | Threshold field, Intentions field | The error is spoken twice when the field is focused. | low | Expose the message once (error semantics or supporting text, not both). |
| F-TB-5 | Threshold save | A valid save gives no confirmation; keyboard and cursor stay. | medium | Clear focus and hide the keyboard on save, and a polite confirmation such as "Umbral guardado". Fixed in cc099a9, confirmed by the owner 15 Nov. |
| F-TB-6 | Threshold and Intentions save | Repeating an invalid save with an unchanged error is silent. | low | Re-announce the error. |
| F-TB-7 | Intentions counter | The counter is not available to TalkBack. | medium-low | Include "N de 80 caracteres" in the field's state description (not announced on every key), or a separate focusable counter. Fixed in cc099a9, confirmed by the owner 15 Nov. |
| F-TB-8 | Settings, Intentions, Apps (landscape) | In landscape TalkBack lands on the first visible element of the screen, not on the title (found 15 Nov 2026). | low | Move the focus to the title on screen change. Not implemented. |
| F-TB-9 | Apps (Threshold) and Intentions | On 15 Nov 2026, on both builds, saving an invalid Threshold (4) and saving an Intention over 80 characters did not speak the error by itself. The message is visible and is part of the field's error semantics (read when the field is focused, per 14 Nov check 1.7). | medium | Cause not identified. See the comparison in `increment-e-device.md`, section of 15 Nov 2026. To re-test on another day before closing. |

Status of the findings after 15 Nov 2026:
- F-TB-2, F-TB-3, F-TB-5, F-TB-7: fixed in cc099a9, confirmed by the owner 15 Nov.
- F-TB-9: open (medium).
- F-TB-4, F-TB-6, F-TB-8 and note 5.5: open, low debt, not fixed.

The review is complete (sections 1 to 6). Increment E is recorded as "validated with documented open findings"; the owner approved continuing on 15 Nov 2026.
