# Owner manual review checklist (prepared 9 Nov 2026)

For the owner, on the Motorola. Everything here needs a person: the automation cannot hear TalkBack, cannot judge legibility and cannot type emoji. Tick a box only for what you observed. Write problems in the **Findings** table at the end.

This review is one of the conditions of the gate before Increment E (`docs/current-status.md`, `tasks.md` "Gate before Increment E").

Nothing in this checklist changes FUGA's code. If you find something, record it; the decision comes afterwards.

## Session 12 Nov 2026 (owner)

Recorded from the owner's own answers in the session. Ticks below mark only what the owner reported as observed.

- Part 1 (onboarding and Home: welcome text, full walk without granting, skip, close from Recents mid-onboarding and resume, Home notices and their buttons): "all good".
- Part 2 (Intentions with the grapheme counter): create, empty and spaces-only rejected, 5 active and the sixth refused, archive, reactivate refused at 5 and allowed at 4, delete cancel/confirm, persistence after Recents: all good. Counter on the device: see section 9.
- Part 3 (Settings): theme Light/Dark/System (kept after closing from Recents), English/Español/System language, bottom bar labels and selected item in light and dark, rotation: all good.
- Part 4 (font 200 %, set from the computer and restored to 1.0 afterwards): onboarding (after `pm clear`), Home, Intentions including the delete dialog, Settings: "all legible at 200 %". Bar decision: keep capped labels ("the bar is fine as it is").
- **Part 5 (TalkBack): not reviewed (12 Nov).** The owner could not review TalkBack; TalkBack was never enabled in this session. Every TalkBack item in sections 1, 2 and 3 stays UNTICKED and is marked 'not reviewed (12 Nov)'.
- The checklist items of sections 1 to 3 are TalkBack items: all of them are 'not reviewed (12 Nov)'. The non-TalkBack observations of parts 1 to 3 (Home notices and their buttons, Intentions flow, Settings) are recorded in the list above and in sections 7 and 8.
- Section 5 (Spanish wording) was not itemised by the owner and stays unticked.

## Session 14 Nov 2026 (owner, TalkBack)

Reference device. Recorded exactly as the owner reported; nothing else is claimed.

- How TalkBack behaves here (owner's explanation): TalkBack reads only what is inside its focus box. On a screen change the focus goes to the title, and the rest is reached by swiping right, one element per swipe.
- Parts 1 (onboarding) and 2 (Home, bar, Settings): **reviewed by the owner, all good reported; per-element swipe navigation not confirmed at that time.** The owner first answered "all good" and later said he was not sure he had navigated by swiping. Exception: what was re-checked by swiping (next point). Items of these parts that were not re-checked stay unticked.
- Re-checked by swiping right (confirmed):
  - (a) Home: starting with the focus on the bottom bar after coming from Intentions, swiping right went through the bar buttons first, then reached the "Inicio" heading and then every element in order (FUGA, the gear "Abrir ajustes, botón", the heading, each card with its button), with nothing skipped.
  - (b) Delete dialog: focus on the title, swiping right moved to the text, then "Cancelar, botón", then "Eliminar, botón".
- Intentions: the Archive and Delete buttons are announced with the Intention's name ("Archivar <text>", "Eliminar <text>"): confirmed.
- **Finding (accessibility, medium; fixed in code 14 Nov 2026, owner TalkBack re-check pending):** saving with an empty field or with more than 80 characters, TalkBack says only "Entrada no válida" (the field's error state). The reason ("text is required" / "An Intention can have up to 80 characters") is not announced automatically; the owner had to move the focus to hear it ("one has to know where to press"). Expected (requirement 14 and the design, polite live region): the message is announced automatically and is part of the field's error semantics (for example Compose `semantics { error(message) }` or supporting text, and a polite live region for the notice). Fixed in code on 14 Nov 2026 (field semantics error plus polite live region, covered by Compose tests); the owner re-check with TalkBack is pending. The same pattern is required for the Space name field in Increment F. Task: `tasks.md` 6.4, "Announce field error messages to screen readers".
- Not checked with TalkBack this time: the Settings radio options' state announced by swipe (the owner reported part 2 all good; not re-checked by swipe), the "Intención guardada." live-region announcement (not reported), the counter announcement.
- Legibility: no problems reported (consistent with the 12 Nov review). No visual issues reported.
- TalkBack was turned on by the owner for the review. The orchestrator asked him to turn it off at the end; no later line confirms it: **owner asked to turn it off; verify at the start of the next session.**
- Ticks in sections 1 to 3 below mark only the swipe-confirmed items. Gate condition (a): TalkBack review done 14 Nov 2026 with one open finding.

## 0. Before you start

- [ ] FUGA is installed (debug 0.1.0). Its data was cleared on 9 Nov, so you will see onboarding first.
- [ ] Note the current font size (it was the default, scale 1.0) and display language (Spanish, es-US) so you can restore them: ______
- [ ] Have the sheets at hand if you want to compare: `increment-b-device.md`, `increment-c-device.md`, `increment-d-device.md`.

### How to turn TalkBack on and off

- On: Ajustes > Accesibilidad > TalkBack > turn the switch on, then confirm. The first time, TalkBack may open its tutorial and ask about notifications of the "Android Accessibility Suite" (on 9 Nov this was answered "No permitir"; answer as you prefer).
- Off: Ajustes > Accesibilidad > TalkBack > switch off. With TalkBack on you need a double tap to activate and a two-finger swipe to scroll.
- Basic gestures: one finger swipe right or left = next or previous item; double tap = activate; touch and drag = explore.
- Headings navigation: use TalkBack's reading controls (change the reading control to "Headings", then swipe up or down) or its menu. The exact gesture depends on the TalkBack version (17.1 is installed); use whichever your version offers.
- Turn it off at the end of the TalkBack sections. Record if you could not turn it off easily.

## 1. TalkBack in Increment B (Home, bar, gear, Settings)

**Reviewed 14 Nov (owner).** Not reviewed on 12 Nov. Only the items confirmed by swiping are ticked; the others are unticked with the note "all good reported, swipe navigation not confirmed (14 Nov)" or "not checked".

TalkBack on. Open FUGA (finish or skip onboarding first if it is showing; onboarding is checked in section 3).

- [x] Home: swiping right reads "FUGA", then "Abrir ajustes, botón" (the gear), then the heading, then the body/cards, then the five bar items. (14 Nov, owner, by swiping from the bar: bar buttons first, then "Inicio" heading, FUGA, gear, heading, each card with its button, nothing skipped. The order differs from the line above in where the bar comes; nothing was skipped.)
- [ ] The Home heading is announced as a heading and can be reached with headings navigation. (The heading was reached by swiping; headings navigation not checked.)
- [x] The bar buttons are reached by swiping right and announced. (14 Nov, owner, re-check by swiping, Home.)
- [ ] The bar: each of Inicio, Intenciones, Apps, Espacios, Historial is announced with its name; the current one is announced as selected ("seleccionado"). (Names of each button and the "selected" state were not itemised on 14 Nov; part 2 "all good" reported, swipe navigation not confirmed.)
- [ ] Nothing is read twice (icon plus label, or label twice).
- [ ] Double-tap each bar item: the new screen's heading is announced.
- [x] Gear: announced as "Abrir ajustes, botón" when swiping (14 Nov, owner).
- [ ] Gear: double-tap opens "Ajustes"; the "Ajustes" heading is announced. (Not itemised; swipe navigation not confirmed.)
- [ ] Settings: "Tema" and "Idioma" are reachable as headings.
- [ ] Settings, Tema: each option (sistema/claro/oscuro) is announced as a radio button, with its label and selected or not selected.
- [ ] Settings, Idioma: each option is announced as a radio button, with its label and state.
- [ ] Back from Settings returns to Home and does not leave the app.
- [ ] Focus order is logical (top to bottom, no jumps, no trapped focus).

## 2. TalkBack in Increment D (Intentions)

**Reviewed 14 Nov (owner). Only the confirmed items are ticked.** The others were not checked or not reported.

Go to Intenciones.

- [ ] The headings "Nueva Intención" and "Activas (n de 5)" are reachable with headings navigation.
- [ ] The text field is announced with its label.
- [ ] The counter ("n de 80 caracteres") is reachable and its meaning is clear. Note whether it is announced as you type.
- [ ] Press the save button ("Guardar Intención"): the notice "Intención guardada." is read aloud when it appears (polite live region) without you having to search for it.
- [ ] Try saving with an empty field: the "texto obligatorio" message is read. **FAILED 14 Nov (finding F-TB-1; fixed in code 14 Nov, owner TalkBack re-check pending): only "Entrada no válida" is announced; the message is not read automatically.** The same for more than 80 characters.
- [ ] With 5 active Intentions, try a sixth: the limit message is read.
- [x] Each "Archivar" button is announced together with the Intention's name ("Archivar <texto>"). (14 Nov, owner)
- [x] Each "Eliminar" button is announced together with the Intention's name ("Eliminar <texto>"). (14 Nov, owner)
- [ ] Archived section: the "Reactivar" button is announced with the name too.
- [x] Delete dialog: focus on the title, swiping right moves to the text, then "Cancelar, botón", then "Eliminar, botón". (14 Nov, owner, by swiping.) Cancel returning to the list with TalkBack was not itemised.
- [ ] After archive, reactivate and delete, the result notice is read.

## 3. TalkBack in Increment C (onboarding, permissions, Home notices)

**Every item in this section is unticked.** 12 Nov: not reviewed with TalkBack. 14 Nov: part 1 (onboarding) reviewed by the owner, "all good" reported; per-element swipe navigation not confirmed at that time, so no item is ticked. The Home part was re-checked by swiping (section 1).

FUGA's data was cleared on 9 Nov, so onboarding should show on first open. To see it again, clear FUGA's data yourself (Ajustes > Apps > FUGA > Almacenamiento > Borrar datos). This deletes FUGA's own data only (including any Intentions).

- [ ] Step 1 (welcome): "Paso 1 de 5", the text and the privacy line are read; "Empezar" and "Configurar más tarde" are announced as buttons.
- [ ] Step 2 (usage access): explanation then request screen; "Acceso al uso: No concedido" / "Concedido" is read; the link to system settings is announced as a button.
- [ ] Step 3 (notifications): the state text is read. Open the request: the system dialog is TalkBack-friendly. After "No permitir", the message "La solicitud se rechazó o no se pudo completar..." is read and the settings button is announced.
- [ ] Step 4 (battery): "Exención de batería: ..." is read; skipping works.
- [ ] Step 5 ("¿A qué te gustaría volver?"): "Crear una Intención" and "Omitir por ahora" are announced.
- [ ] Finish screen ("Todo listo", "Ir a Inicio") is read.
- [ ] Permission states are never conveyed only by color: each state is read as text.
- [ ] Home notices (each card title is read as a heading, then the body, then its button): "Continuar la configuración", "Detección detenida" (or "La detección está inactiva"), "Ninguna app seleccionada", "Las notificaciones están desactivadas", the battery card, "Ninguna Intención activa".
- [ ] Each Home button opens the right place (usage access settings, notification settings, battery list, app details, the Intentions screen) and Back returns to FUGA.
- [ ] Detection never says "Activa" (there is no service yet).

## 4. Font 200 %

Set the font size to the maximum (Ajustes > Pantalla > Tamaño de fuente; the automated checks used scale 2.0 set from the computer. If the phone's own slider does not reach 200 %, record the largest size you used).

Walk every screen in light and dark if you can, in portrait:

- [x] Home: all cards readable, buttons full width, nothing cut off, the page scrolls to the last card above the bar. (12 Nov, owner: "all legible at 200 %")
- [x] Intenciones: heading, field, counter, "Guardar Intención", cards and their buttons are whole; the list scrolls; the last button ends above the bar. (12 Nov, owner)
- [ ] Apps, Espacios, Historial (placeholders): heading and sentence fully visible. (Not reported by the owner on 12 Nov.)
- [x] Ajustes: Tema and Idioma options fully visible and tappable. (12 Nov, owner)
- [x] Onboarding walked fully (all 5 steps and the finish screen): text wraps, nothing clipped, buttons reachable. (12 Nov, owner, after `pm clear`.)
- [x] Delete dialog at 200 %: title, text, "Cancelar" and "Eliminar" fully visible and tappable. (12 Nov, owner)
- [x] Home cards: titles and bodies wrap without overlapping. (12 Nov, owner: Home legible at 200 %)
- [x] Bottom bar: all five labels visible and not split mid-word (see section 8). (12 Nov, owner: "the bar is fine as it is")
- [ ] Legibility: light and dark, normal font and 200 %: contrast feels fine for you; write anything hard to read. (Owner reported "legible at 200 %" in the screens reviewed; light and dark at 200 % were not itemised, so left unticked.)

### Restore the font size afterwards

- [x] Put the font size back to the value you noted in section 0 (original: default, scale 1.0). Check the display size was not changed. (12 Nov: font restored to 1.0 from the computer and verified equal at the end of the session.)
- [ ] Confirm FUGA looks normal again at the default size.

## 5. Spanish

Language of FUGA set to Español (Ajustes of FUGA > Idioma), and also with "Usar el idioma del sistema".

- [ ] All screens: no English text remains (except proper names).
- [ ] Wording is neutral and natural, not translated word for word, with no reproachful tone.
- [ ] No text is truncated (buttons, cards, bar labels, dialog).
- [ ] Plurals and forms read correctly ("Activas (1 de 5)", "Archivadas (n)", counters with 1 and with several).
- [ ] Vocabulary: the words "misión", "cumplimiento", "fallo", "obligación" and "penalización" must not appear anywhere; Intención, Invitación and Espacio are the terms in use.
- [ ] The counter wording "n de 80 caracteres" is acceptable (it may change if D19-N1 changes the unit).

## 6. Delete dialog (Intentions)

- [ ] Open "Eliminar" on an Intention: the dialog text reads "\"<texto>\" se borrará de este teléfono. No se puede deshacer." with "Cancelar" and "Eliminar".
- [x] Cancel keeps the Intention. (12 Nov, owner: delete cancel/confirm all good)
- [x] Confirm deletes it and shows "Intención eliminada.". (12 Nov, owner)
- [ ] With TalkBack: see section 2.
- [ ] At 200 %: see section 4.
- [ ] The tone feels neutral, not alarming.

## 7. Onboarding (whole flow)

- [x] Whole flow, first launch: Welcome, Usage access, Notifications, Battery, Intention, Finish. (12 Nov, owner: full walk without granting, "all good")
- [x] Skip: "Omitir este paso" on a step goes to the next one without blocking. (12 Nov, owner)
- [ ] "Configurar más tarde" leaves the flow and the app works. (Not reported separately on 12 Nov.)
- [x] Resume: close FUGA from Recents in the middle of onboarding, reopen it: it resumes at the first step not yet answered (skipped steps count as answered). (12 Nov, owner)
- [ ] After finishing, onboarding does not appear again.
- [ ] No screen blocks the app when a permission is missing, and none uses a reproachful tone.

## 8. Bottom bar

- [x] Labels at 100 %: Inicio, Intenciones, Apps, Espacios, Historial are fully visible, single line. (12 Nov, owner: bottom bar labels all good)
- [x] Labels at 200 %: they stay whole and are not cut or split mid-word. Note: since 8 Nov the bar labels do not grow above scale 1.0 (they are capped to avoid mid-word breaks in Spanish), so they look smaller than the rest of the text at 200 %. (12 Nov, owner: "the bar is fine as it is")
- [x] Decision needed (record in Findings, do not change anything yet): keep the capped label scaling, or use shorter labels, or icons only at large scales. **Decision 12 Nov 2026 (owner): keep the current behaviour, labels capped at font scale 1.0. No UI change.**
- [ ] Touch targets of the bar items are comfortable. (Not reported by the owner on 12 Nov.)
- [x] The selected item is clearly distinguishable in light and dark. (12 Nov, owner)

## 9. Intention length counter test cases (D19-N1 decided: graphemes)
**D19-N1 was decided by the owner on 10 Nov 2026: an Intention has at most 80 visible characters, counted as Unicode extended grapheme clusters.** The counter and the validation were implemented and JVM-tested on 12 Nov 2026. **The device check below was done by the owner on 12 Nov 2026 (cases 1, 2, 3 and 5 observed; case 4 not typed; see "Device result, 12 Nov 2026").** The JVM and the device may segment very new emoji differently (the device uses its own Unicode data), so this check is the evidence for the phone. Detail: `decisions.md` section 4.12.

Max is 80. Text = N ASCII letters + the item shown. Type 79 or 80 letters first (watch the counter), then add the item.

| # | Text | Expected counter | Expected on Save |
|---|---|---|---|
| 1 | 79 letters + one simple emoji (U+1F44D) | 80 | accept |
| 2 | 80 letters + one simple emoji (U+1F44D) | 81 | reject (too long message) |
| 3 | 79 letters + ZWJ family emoji (U+1F468 U+200D U+1F469 U+200D U+1F467) | 80 | accept |
| 4 | 79 letters + "e" + U+0301 (combining acute) | 80 | accept |
| 5 | 79 letters + a flag (two regional indicators, e.g. U+1F1EA U+1F1F8) | 80 | accept |

The counter must never show an emoji as 2 or 4 characters.
How to type them:

- Cases 1, 2, 3 and 5: the Gboard emoji panel (emoji and flag tabs; a family emoji is in the people/family section). Gboard may offer variants of an emoji; note which one you used.
- Case 4: a combining accent usually cannot be produced by long-pressing a letter (that gives a precomposed letter such as "é", which is 1 code point and is a different test). This case may need a JVM or Robolectric test instead. Say so in Findings if you cannot type it.
- The JVM tests already cover all five cases (`ValidatorsTest`, `d19n1_*`); the device run checks the phone keyboard and the device Unicode data.

Record for each case the counter shown by FUGA and whether Save was accepted:

| # | Counter shown | Accepted or refused | Matches expected? | Notes |
|---|---|---|---|---|
| 1 | | | | |
| 2 | | | | |
| 3 | | | | |
| 4 | | | | |
| 5 | | | | |

- [x] Note anything odd about how the counter behaves with emoji on the phone (observation). (12 Nov, owner: nothing odd reported; "80/80/80 accepted and 81 refused".)

### Device result, 12 Nov 2026 (owner)

The owner typed the cases on the phone with the new grapheme counter (implemented 12 Nov 2026). Only what the owner reported is recorded; the exact counter text shown on screen was not itemised beyond the values below.

| # | Counter shown | Accepted or refused | Matches expected? | Notes |
|---|---|---|---|---|
| 1 | 80 | accepted | yes | 79 letters + thumbs-up |
| 2 | 81 | refused | yes | 80 letters + thumbs-up |
| 3 | 80 | accepted | yes | 79 letters + family ZWJ emoji |
| 4 | not typed | not typed | not observed | Combining accent not typed on the device; covered by JVM tests only |
| 5 | 80 | accepted | yes | 79 letters + flag |

Result: consistent with the JVM for the thumbs-up, the flag and the family ZWJ emoji. D19-N2 (Space name unit) stays OPEN.

## Findings

Fill one row per observation. Severity: blocker / high / medium / low / info. Decision: leave empty until the owner decides.

| Area | Step | Observed | Severity | Decision |
|---|---|---|---|---|
| Parts 1 to 4 | Whole review | No findings reported by the owner in parts 1 to 4 (12 Nov) | info | |
| TalkBack | Sections 1 to 3 | TalkBack not reviewed (12 Nov) | info | Superseded by the 14 Nov review |
| TalkBack (F-TB-1) | Section 2, Intentions, save with an empty field or more than 80 characters | TalkBack says only "Entrada no válida" (the field's error state). The reason ("text is required" / "An Intention can have up to 80 characters") is not announced automatically; the owner had to move the focus to hear it ("one has to know where to press"). Expected per requirement 14 / design: automatic announcement and part of the field's error semantics (polite live region). Status: fixed in code 14 Nov 2026, re-check pending. The same pattern is needed for the Space name field in Increment F. | medium | fixed in code, re-check pending (`tasks.md` 6.4) |
| TalkBack | Parts 1 and 2 | Reviewed by the owner, all good reported; per-element swipe navigation not confirmed at that time, except the Home and delete dialog re-checks | info | Not re-checked: Settings radio state by swipe, "Intención guardada." announcement, counter announcement |
| Visual | TalkBack review 14 Nov | No visual issues reported | info | |
| | | | | |
| | | | | |
| | | | | |
| | | | | |
| | | | | |

## End of review

- [ ] TalkBack is off again. (14 Nov: owner asked to turn it off; verify at the start of the next session.)
- [ ] Font size restored.
- [ ] Display language of the phone unchanged.
- [ ] Findings table filled in.
- [ ] Tell the next session which gate conditions are met: TalkBack reviewed [x] (14 Nov, owner, with one open finding F-TB-1), legibility reviewed [x] (12 Nov, owner), F-TB-1 fixed in code 14 Nov (owner TalkBack re-check pending), D19-N1 decided: graphemes [x] (done 10 Nov 2026; device check by the owner 12 Nov 2026, combining accent JVM only) (PoC-8 is done separately with `poc/results/poc-8-nfc.md`).
