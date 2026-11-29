# P0 visual device review (owner-guided)

- Date: 28 Nov 2026, phone time 07:46 to 08:28.
- Device: Motorola Edge 60 Fusion, Android 16.
- Build: commit 6d3dc7d, installed with `adb install -r` (data kept).
- Method: the owner looked at the phone while the agent captured screenshots and recorded the observations. Only observed facts are listed. Nothing here is a code change.
- Naming: "the approved Intention", "Space 1" and "the demo feed" stand for the real values, which are not recorded.

## 1. Install and data

| Check | Result |
|---|---|
| `adb install -r` | Success |
| Database before and after install | Identical: user_version 8, integrity ok, foreign keys ok |
| Rows before and after | intention 1, observed_app 2, space 5, invitation_record 4, arrival 7, limit_state 1, demo_limit_state 1, monitor_checkpoint 1 |
| FUGA crash at launch or at the end | None |
| End of session | integrity ok; invitation_record 5; arrival 9 (one Arrival from the standalone read, one linked Arrival from the full flow); nothing deleted |

Initial device state: dark mode on, font scale 1.0, auto-rotate off, TalkBack off, NFC off, detection stopped, Demo_Mode off, app language = system.

Final state, verified: the same (Demo_Mode off, app language system, dark mode, font 1.0, auto-rotate off, TalkBack off, NFC off, detection service not running).

## 2. Visual review

### 2.1 Home, dark theme, detection stopped

- Onboarding appeared first ("Step 1 of 5"), because only the Intention onboarding step is stored. "Configure later" only hides it (finding F1).
- Home shows the Claro (sky and three green ridges).
- The approved Intention is large, in Fraunces, and not cut.
- The linked Space is in a violet chip with the NFC glyph and the Space name in Fraunces.
- Detection chip: "Detection stopped". "Start detection" is the secondary tonal button.
- Row "Continue setup 1 of 5" carries the single filled primary button.
- Battery notice (title and three lines) is visible, partly under the bottom bar.
- Bottom bar shows the sprout and NFC glyphs.
- Owner's reaction: very positive ("es hermoso").

### 2.2 Detection active

- Owner started detection. The light disc is clearly visible as a soft sun at the upper left (device time 07:48, the morning position).
- Chip is green: "Detection is active".
- "Stop detection" is outlined. The detection state has no filled button.
- The filled button stayed on "Continue setup" because a setup step is pending (leadRank rule).
- Light change between stopped and active: VERIFIED. The stopped light (10 %) is almost invisible (F3).

### 2.3 Light theme

- Cool off-white background, all text legible.
- Space chip lilac with dark violet text. State chip light green. Primary is dark green with white text. Stop is outlined.
- The light disc reads as a grey-green smudge, not as light, because primario is dark green in light mode (F4).

### 2.4 English

- All app text is in English: Home, Intentions, Apps, Spaces, History, chips, buttons and "1 of 5".
- Only the person-written Intention and Space name stay in Spanish (correct by design). The app locale was en.
- The owner switched to Spanish afterwards. It was restored to system at the end.

### 2.5 Rotation (landscape)

Auto-rotate was enabled temporarily, then disabled.

- The side rail shows the six destinations with legible labels.
- The Intention and the Space chip are complete.
- "Stop detection" and "Continue setup" are reachable by scrolling (owner confirmed).
- The Claro takes more than half of the height.
- The content column is centred far from the left while the Claro spans the width.
- There is no FUGA wordmark in landscape (no top bar, by earlier design).
- Backgrounds do not reach the edges: a blank strip on the camera-cutout side, and the rail background ends above the gesture bar (insets are applied to backgrounds too). The owner noticed the edge problem (F8).

### 2.6 Spaces screen (owner comment)

- Rows have no separation (no divider, no surface).
- "Rename" and "Change Intention" are full-width centred text buttons, so the Spaces look stuck together.
- Space names are not in Fraunces. The Intention is not in violet.
- The "NFC is on" card takes space even with NFC on (F9).

### 2.7 Arrival (NFC on, Spaces open; recording and screenshot burst)

- One tag touch was read twice by the phone. Exactly ONE new Arrival was recorded (7 to 8, independent, normal). The second read fell inside the 5 s debounce: no duplicate, VERIFIED.
- The card shows the ring with the centre dot and the sentence "Visit noted: <Space>. Only that you were near is recorded."
- The owner saw the ring and felt one vibration. The sound is the standard Android NFC beep, not FUGA.
- The card is visible in the burst from about +0.5 s to +2.3 s after the write and gone at about +4.4 s. This is consistent with the ~2 s card.
- The owner could not read the text in time: 2 s is too short while holding the phone to the tag (F10).
- The card insertion pushes the content down and back up (layout jump) (F10).
- Ring duration of 900 ms: not measured from the frames (visual only).
- Rotation during an Arrival: NOT run.

### 2.8 Full flow (Demo_Mode on, detection active)

- Invitation from the demo feed at 08:22:54, accepted with the approved Intention. It was published 593 ms after the 15 s Demo threshold.
- Space 1 was read at 08:24:11 and created an Arrival linked to that Invitation, with the Demo flag set.
- History showed both: the Demo visit ("After an Invitation") and the Demo accepted Invitation with the demo feed label and the approved Intention.
- Demo daily count 1 on 2026-11-28. Normal limit_state unchanged (3 of 2026-11-20).
- Result: VERIFIED.

### 2.9 History (owner comment and screenshot)

- Rows are not separated.
- Each entry takes 3 to 5 lines (Demo label, date, kind, Space, relation).
- No grouping by day. The full date is repeated on each row.
- The overflow kebab sits alone on its own line with empty space above.
- Intention and Space are not in Fraunces, there is no violet and there are no nodes.
- Vocabulary is still "Visita" / "Visit".
- The Demo banner (light green) is visible on History (F11).

## 3. TalkBack

NOT VERIFIED. The owner declined for time. Task A21 and the TalkBack order of Home and the empty states stay pending.

## 4. 200 % font

Font scale 2.0.

- All FUGA text grows with no clipping.
- The Intention wraps to two full lines. Chips and "Stop detection" grow.
- The owner scrolled to the end and confirmed that "Continue setup" and the battery notice are reachable and complete.
- Bottom bar labels do not scale (earlier decision).
- The Claro (220 dp) and the top bar do not scale and take about a third of the screen.
- Result: VERIFIED (visual only).

## 5. Top bar

Observed: the wordmark sits on a dark (or light) band above the Claro. The bar is not transparent over the Claro (F7). Landscape has no top bar.

## 6. Light disc

Observed: see 2.2 and 2.3. The detection chip shows two circles (the state dot and the light-disc glyph) which look duplicated (F2).

## 7. Battery notice

Observed: the notice (title and three lines) appears on Home in every state, partly under the bottom bar, although Android did not stop detection (F6). At 200 % font it is reachable and complete.

## 8. Owner's requested notes

### (a) What happened visually

The direction reads well: the Claro, the Fraunces Intention and the violet Space chip look as intended in dark theme, and the owner's reaction was very positive. English text is complete. The problems are in layout and polish: Home carries the setup row and the battery notice (F5, F6), the top bar is not transparent (F7), landscape does not use edge-to-edge backgrounds (F8), Spaces and History rows are not separated and are not styled with Fraunces or violet (F9, F11), and the Arrival card is too short to read (F10). The full chain (Invitation, linked Arrival, History) works in Demo_Mode.

### (b) TalkBack

Nothing verified.

### (c) 200 % font

See section 4: text grows with no clipping and everything is reachable. The Claro and the top bar do not scale and take about a third of the screen. Visual check only.

### (d) Should the top bar be transparent?

Recommendation: yes. The wordmark sits on a dark or light band above the Claro. A transparent bar, with the Claro drawn behind the status bar, would integrate it. It has the same root cause as the landscape edge problem (F8). Owner decision: pending.

### (e) Does the light disc communicate detection?

- Dark theme, active: yes.
- Stopped: weak. The 10 % light is almost invisible. Suggestion: about 15 to 18 %.
- Light theme: fails. It looks like a smudge. Suggestion: a lighter disc colour in light mode.
- The chip shows two circles (state dot plus light-disc glyph) that look duplicated. Suggestion: keep one.
- Owner decision: pending.

### (f) Is the battery notice too dominant?

Yes. It shows a title and three lines on every Home state, though Android did not stop detection. The visual steering says it should appear only when Android stopped detection. The owner kept it on Home provisionally.

## 9. Results per area

| Area | Result |
|---|---|
| Install and data | VERIFIED (database identical, no crash) |
| Home, dark theme | VERIFIED (visual) |
| Detection light, stopped and active | VERIFIED, with findings F2, F3 |
| Light theme | VERIFIED, with finding F4 |
| English | VERIFIED |
| 200 % font | VERIFIED (visual only) |
| Rotation (landscape) | VERIFIED visually, with finding F8 |
| Spaces screen | Reviewed, with finding F9 |
| Arrival, no duplicate within 5 s | VERIFIED |
| Arrival card ring, vibration | Seen and felt by the owner; ring duration 900 ms NOT VERIFIED (not measured) |
| Arrival card readability | Fails (2 s too short for the owner), finding F10 |
| Rotation during an Arrival | NOT VERIFIED (not run) |
| Full flow in Demo_Mode | VERIFIED |
| History | Reviewed, with finding F11 |
| TalkBack | NOT VERIFIED |
| Top bar | Reviewed, with finding F7 |
| Battery notice | Reviewed, with finding F6 |

## 10. Provisional decisions kept by the owner

- Bottom bar stays at 80 dp.
- No "Undo" snackbar.
- The battery notice stays on Home.
- The vocabulary change to "Llegada" is approved in principle but NOT implemented. The app still says "Visita" / "Visit".

## 11. Findings for the owner's approval

No code was changed in this review.

| ID | Finding |
|---|---|
| F1 | Onboarding reappears; "Configure later" only hides it ("1 of 5") |
| F2 | Duplicated circles in the detection chip |
| F3 | Stopped light too faint |
| F4 | Light-theme disc reads as a smudge |
| F5 | "Continue setup" dominates every Home state while setup is pending |
| F6 | Battery notice too dominant |
| F7 | Top bar not transparent over the Claro |
| F8 | Landscape: Claro too tall, content offset, backgrounds not edge-to-edge (cutout and gesture bar) |
| F9 | Spaces: rows not separated, actions stacked, Space names and Intention not styled, "NFC is on" card redundant |
| F10 | Arrival card too short to read and causes a layout jump |
| F11 | History: rows not separated, entries too long, no day grouping, lone kebab, no Fraunces, violet or nodes, "Visita" |
| F12 | Vocabulary "Visita" to "Llegada" (implemented, see the fix below) |

## Fixes after the review

### F1 Onboarding reappears (28 Nov 2026, owner-approved; PC only, NOT verified on the device)

- What changed: "Configure later" now calls `OnboardingController.defer()`, which stores the DataStore boolean `onboarding_deferred` (default false). The next launch goes to Home. Stored step results are untouched and nothing is marked as resolved. Closing the app mid-way without choosing it still resumes at the first unresolved step. Back and the Intention step's exit still only hide the flow for the current process.
- Continue: the "Continue setup" row on Home (with "N of M") and a new quiet entry in Settings (same strings, shown only while steps are pending) call `resume()`, which reopens the onboarding at the first unresolved step and clears the flag. Finishing all steps removes the row and the entry. No new strings, steps or screens; no Room change.
- Tests: `OnboardingDeferTest` (fresh state, kill without deferring, deferred launch, continue from either entry, completion, flag persistence, Settings entry visible only while pending).

### F2 One icon in the detection chip (28 Nov 2026, owner-approved; PC only, NOT verified on the device)

- `StateChip` draws the dot only when no icon is given. The detection chip now shows the light-disc glyph (full when active, dim with outline otherwise) plus the text. The dot carries the test tag `state_dot`. Tests: `SharedComponentsTest` (icon chip has no dot, plain chip keeps it), `HomeStatesTest` (no dot in the four states).

### F3 and F4 The Claro light (28 Nov 2026, owner-approved; PC only, NOT verified on the device)

- `lightAlpha(active, dark)`, `discColor(colors, dark)`, `skyColorAt` and `discCenterColor` are pure. Dark: `primario` at 0.45 (active) and 0.18 (stopped). Light: `superficieElevada` (white) at 0.85 (active) and 0.40 (stopped). The 400 ms fade, reduced motion, ridges and decorative semantics are unchanged.
- Relative luminance of the disc center against the sky (Bosque, disc at y 0.25 / 0.55 of the Claro): dark sky 0.013 / 0.018, stopped 0.045 / 0.052, active 0.138 / 0.148. Light sky 0.890 / 0.867, stopped 0.930 / 0.918, active 0.980 / 0.980. `ClaroTest` requires the center to be lighter than the sky in both states and active lighter than stopped. A white disc on a pale sky is subtle by nature; the look needs the owner's eye on the device.

**F4 device result (29 Nov 2026, guided manual round, build `cde8c1b`, Motorola Edge 60 Fusion): FAILED.** The owner looked at Home in light and dark theme (Bosque and Mar). In light theme the light disc of the Claro cannot be told apart; in dark theme it can. Criterion not met: "disc legible in light" with the light color at 85 % (active) and 40 % (stopped) over a white `superficieElevada` on a pale sky. The landscape only changes the palette (D28), so the drawing is the same in Mar. No code was changed in that round. See `docs/validation/final-device-round.md`.

### F4 correction: light disc in light theme (29 Nov 2026, owner-approved; VERIFIED by eye by the owner on the Motorola on 29 Nov 2026)

- **Rule.** In light theme the disc uses `primario` of the landscape (the same token as in dark), at 40 % when detection is active and 18 % when stopped. Dark theme is unchanged (45 % / 18 %). Why this option: it is the simplest one with approved tokens only (no halo layer, no new draw call); the white disc (`superficieElevada`) could not stand out on a sky that is already almost white (about 1.1:1).
- **Numbers (calculation, Bosque and Mar light, disc center against the sky at the same height, y 0.25 to 0.55).** Active about 1.8:1, stopped about 1.3:1. The disc is decorative: there is no WCAG threshold; `ClaroTest` requires at least 1.3:1 when active, a stopped disc dimmer than the active one, and a gap of at least 0.3 between both. Same result in Paramo and Atardecer by calculation.
- **Unchanged.** 400 ms fade, reduced motion, ridges, decorative semantics, dark levels.
- **Owner check (done, 29 Nov 2026): F4 VERIFIED by eye.** In light theme the disc is visible, stronger when active than when stopped, and calm (not an alarm or a stain); dark theme is unchanged. Single device, no recording. **F4 CLOSED by the owner on 29 Nov 2026** (no further F4 work; development is functionally frozen).

### F5 "Continue setup" is a quiet row (28 Nov 2026, owner-approved; PC only, NOT verified on the device)

- The row is one button (role Button, at least 48 dp): the "Continue setup" text in `primario` and the "N of M" note. No title block, no explanation line, never the filled action. `leadRank` no longer lets `ContinueSetup` lead (like the battery hint). The filled action of Home is now: Start detection (stopped), the restricted or usage-access recovery, and, by rank among what remains, Choose apps, Write my intention, notifications. With detection active and only setup or battery pending, Home has no filled button. Reading order is unchanged: Claro, Intention, chip and its action, quiet rows, other Intentions.
- Strings: `home_continue_title` was removed (unused); `home_continue_body` stays unused by the UI and is only asserted absent by a test.
- Tests: `HomeStatesTest` (never primary; active plus pending setup has 0 primary; stopped plus pending setup has exactly one, Start detection; restricted keeps its recovery; the row is reachable, at least 48 dp, role Button, shows "N of M"), `HomeLayoutTest`.

### F6 Battery notice is low weight (28 Nov 2026, owner-approved; PC only, NOT verified on the device)

- Compact (default): one line (`home_battery_short`, new, EN and ES) and the text action "Open battery settings"; no title, no long explanation. Emphasized (the old block as a base surface: title, explanation, text action) only when `batteryNoticeEmphasized(status, exit, exemptionGranted)` is true: detection is `RESTRICTED`, or `DETECTION_STOPPED` with the exit explanation `SYSTEM_STOPPED`, and the exemption is not granted. The notice still exists only while the exemption is not granted (`HomeStateReducer` unchanged), so no information was removed from Home. Never a filled button.
- Tests: `HomeStatesTest` (compact in ACTIVE and in a stop that is not `SYSTEM_STOPPED`; emphasized in `RESTRICTED` and `SYSTEM_STOPPED`; truth table of the pure function).

### F7 Top bar over the Claro (28 Nov 2026, owner-approved; PC only, NOT verified on the device)

- On Home the top bar container is `Color.Transparent` (`topBarContainerColor(colors, home, scrolled)`) and the Claro is drawn from the top of the window: its height is 220 dp plus the status bar and bar height (`Claro(topExtra)`), with the disc and ridges kept in the lower 220 dp. Content is not under the bar. Wordmark and Settings use `texto` (4.5:1 and 3:1 on `skyColorAt(0)` = `fondo`, checked for Bosque light and dark in `HomeTopBarTest`). The Settings button is now sized to 48 dp (it was 40 dp plus invisible padding). Status bar icons use the existing `enableEdgeToEdge` with `SystemBarStyle.auto`.
- Not asked, added to avoid text under a transparent bar: once Home scrolls by one pixel the bar becomes opaque `fondo` (same color as the sky top, so nothing visibly changes at first). With the Demo banner on, the Claro keeps its place below the bar (the banner would otherwise be hidden). Other screens keep the opaque `fondo` bar. The compact-height side rail has no top bar and is unchanged.
- Tests: `HomeTopBarTest` (colors, Claro top at 0 on Home, content below the Claro, other screens start below the bar, Settings description and 48 dp, contrast); `DestinationsReachableTest` and `AppNavigationLayoutTest` unchanged and green.

### F9 Spaces rows separated, Fraunces names, violet Intention (28 Nov 2026, owner-approved; PC only, NOT VERIFIED ON DEVICE)

Each Space row is delimited by a 1 dp `contorno` divider (decorative) with 12 dp vertical padding and a 64 dp minimum height. The name is Fraunces `intencionMedia` in `texto`, never cut. A linked Intention shows the sprout glyph and its text in `intencion`; "No Intention linked" is `textoSuave`. Rename, Change Intention and Delete moved into the row overflow menu (Delete in `error`, still confirmed by the dialog) and are also custom actions of the row's name block; the loose buttons are gone and the rename and Intention panels still open under the row. When NFC is on, the card is replaced by one quiet `textoSuave` line; NFC off or missing keeps the card and its settings action. No logic, string or contract change. Needs a look on the phone.

### F10 Arrival card about 3 s, as an overlay (28 Nov 2026, owner-approved; PC only, NOT verified on the device)
- `DomainDefaults.ARRIVAL_MESSAGE_MS` is 3 000 ms (was 2 000); the haptic delivery window uses the same constant through `AppContainer`. The card is no longer inserted in the scrolling column: `SpacesScreen` draws it in a `Box` over the list, aligned at the bottom of the content area (above the bottom bar, 20 dp margin, `superficieElevada`, 20 dp radius, no shadow, max width 560 dp). It is not clickable, takes no focus and keeps its one polite live region. Ring, haptic, debounce, recording and the other read result cards are unchanged (they use their own composable).
- Tests: `SpacesArrivalOverlayTest` (list and first row do not move, card inside the window at font scale 1.0 and 2.0, one polite live region, no click, no Intention text); `SpacesArrivalNoticeTimingTest` (visible at 2 999 ms, gone at 3 000 ms with the real constant); `SpacesArrivalControllerTest` and `HapticArrivalFeedbackTest` expectations moved to 3 s.
### F12 Visit/Visita becomes Arrival/Llegada (28 Nov 2026, owner-approved; PC only, NOT verified on the device)
- What changed: 10 strings per language in `values/strings.xml` and `values-es/strings.xml` (same keys). The arrival confirmation now reads "Arrival noted: <Space>. Only that you were near is recorded." / "Llegada anotada: <Space>. Solo se anota que estuviste cerca."; the History kind label is Arrival / Llegada; the History, empty and delete texts say arrivals / llegadas. Meaning is unchanged (an Arrival records proximity only).
- Tests: `ArrivalStringsTest` (exact sentences and a new check that no string in either language contains visit or visita), plus the Arrival, History and tag-launch tests that quoted the old sentences.
- Note: the quotes of "Visit noted", "Visita" and "Visit" earlier in this file are what the app said during the device review; the UI now says Arrival / Llegada.
### F11 History day headings, clearer rows, overflow in the header (28 Nov 2026, owner-approved; PC only, NOT verified on the device)
- Day headings: the list (order unchanged, newest first) is grouped by the LOCAL day of each entry in the injected zone: "Today" / "Hoy", "Yesterday" / "Ayer", otherwise the full localized date. Headings have heading semantics. The grouping is the pure function `groupByDay(entries, zone, today)` in `:domain` (`app.fuga.domain.history.DayGrouping.kt`); nothing is counted, merged or collapsed (no "x N"). Repository queries, merge order, retention and deletion are untouched.
- Rows: a decorative glyph (arrival ring for an Arrival, standard notification icon for an Invitation, both `primario`), the kind and the time (`textoSuave`) on the first line, then the content: Arrival shows the Space name in Fraunces (or "Space removed" in `textoSuave`) and "After an Invitation" in `textoSuave`; Invitation shows the response, the app, and the chosen Intention in Fraunces and `intencion` with the sprout (or "Intention deleted" in `textoSuave`, never violet). "Demo" is a small `primarioSuave` label at the start of the first line. Rows are at least 64 dp and separated by a 1 dp `contorno` divider (simple divider plus glyph, not a timeline). The type is always also text.
- TalkBack: each row is one element with one sentence that still carries the full date and time ("Demo" first when it applies); the visual row shows only the time.
- The "Delete the History" kebab is now on the same row as the title (hidden when the list is empty); the heading keeps its custom action and the two-option confirmation and its texts are unchanged.
- Strings: `history_day_today`, `history_day_yesterday` (EN, ES), covered by the neutrality tests.
- Tests: `DayGroupingTest` (domain), `HistoryScreenTest` (headings and order, time only, glyph tags, dividers, violet and Fraunces, quiet labels, Demo first, no "x N", kebab on the title row, Spanish headings, 200 % font), `HistoryStringsTest`.
### F8 Landscape: shorter Claro and edge-to-edge backgrounds (28 Nov 2026, owner-approved; PC only, NOT VERIFIED ON DEVICE)
- Claro height: pure `claroHeight(windowHeight, compactHeight)`. Portrait (height 480 dp or more) keeps 220 dp. Compact height: 30 % of the window height, clamped to 96..140 dp (108 dp at 360 dp). The disc and ridge math are fractions of the height, unchanged.
- Insets: `AppNavigationLayout` takes `insets` (default `systemBars` union `displayCutout`; tests pass fixed ones). In compact height the Scaffold applies no insets; the side rail Surface covers the full window height and is `88 dp + start inset` wide, its items sit inside it with the start, top and bottom insets as padding (inside the scrolling column). Home's content box has no padding except the bottom inset; the Claro goes behind the status bar (`TopBarOverlay.inset` = top inset) and to the right edge, and Home pads its own elements by the new `TopBarOverlay.endInset`. Other screens receive the top, end and bottom insets as padding. Nothing is drawn under the cutout or the gesture bar except backgrounds.
- Content column: in compact height Home aligns it at the start (20 dp margin after the rail), max width 560 dp; portrait stays centred. Portrait frame, bottom bar and the transparent top bar of F7 are unchanged. The rail keeps six destinations, scroll, labels and 48 dp targets.
- Tests: `CompactEdgeToEdgeTest` (height rule; rail spans the full height and the cutout side while its first item is inside the insets; Home starts right after the rail with the Claro at y 0 and to the right edge, text clear of the right inset; other screens padded by the insets; Intention, chip and action reachable; 200 % font reaches the action and every destination). Insets are simulated by passing `WindowInsets(...)`, because Robolectric reports none. Real cutout and gesture-bar behavior is not verified.### Physical checks pending (NOT VERIFIED ON DEVICE), F1 to F12
- F1: "Configure later" goes to Home on the next launch; "Continue setup" (Home and Settings) resumes at the first unresolved step; closing mid-way resumes.
- F2: the detection chip shows one icon (light disc) and no extra dot.
- F3 and F4: the Claro light in dark and in light theme, stopped and active (disc visible, active clearly brighter). F4: FAILED on the device on 29 Nov 2026 (disc not visible in light theme; visible in dark); corrected on 29 Nov 2026 with `primario` at 40 % / 18 % in light, VERIFIED by eye by the owner on 29 Nov 2026; F4 CLOSED by the owner on 29 Nov 2026. F3: not judged separately.
- F5 and F6: the quiet setup row, and the battery notice (one line; full block only when restricted or stopped by the system).
- F7: transparent top bar over the Claro, status bar icons readable in light and dark, bar turns opaque after scrolling.
- F8: landscape Claro height, rail and Claro behind the cutout, status bar and gesture bar, no text under them, rotation back to portrait.
- F9: Spaces rows, dividers, overflow menu, Fraunces names.
- F10: the Arrival card stays about 3 s as an overlay, the list does not jump, and touches outside the card still reach the list.
- F11: History day headings, rows, kebab on the title row.
- F12: Arrival / Llegada wording in the screens.
- 19.9: the stored Landscape survives a kill and relaunch with no flash of another palette (no selector yet in this commit; see 19.13).
- 19.10: Mar in light and dark on Home, Intentions, Spaces, History, Settings and a dialog: text legible, the Claro reads as a blue-green sky, field borders visible (look only; contrast is calculated).
- 19.13: Settings, Landscape row: choosing Mar and Bosque recolors the whole app live (no relaunch, no flicker) in light and dark and survives a kill and relaunch; swatches look right; the selected one shows the check; TalkBack reads each swatch as a radio button with its name and "selected"; at 200 % font both swatches and their names stay reachable. Theme and Language rows behave as before.
- 8.7: Settings, "Invitation pace": change the daily cap (1 to 6) and see it applied to the next Invitation (cap 1 stops the second one of the day); edit the quiet hours (start and end steppers), save a window that crosses midnight (for example 23:30 to 00:30), and see that equal edges, under 1 hour and over 12 hours are refused with the reason next to the field and the old window kept; a quiet window around the current time stops an Invitation; values survive a kill and relaunch.
- 8.7: Pause: start 15 minutes, 1 hour and "until the end of the day", see "Invitations paused until HH:mm" or "until tomorrow" on Home and in Settings, cancel it from both, and see that no Invitation arrives while it is active and one can arrive after it is cancelled or ends; Demo mode shows no normal Pause line.
- 8.7: "Restore defaults": Cancel changes nothing; Restore sets 3 a day and 22:00 to 08:00 and leaves today's count, an active Pause, the History and the Demo profile as they were. "Thresholds per app" opens Apps. "Later" and the 3-answer text read as fixed.
- 8.7: TalkBack on the section (headings, cap options as a radio group, stepper buttons named, error read), 200 % font with scrolling, light and dark, English and Spanish, and that Demo mode keeps cap 6 and 04:00 to 05:00 whatever is set here.
- 200 % font on Home, Spaces, History in portrait and landscape.
- TalkBack on Home, Spaces, History, the Arrival announcement and the rail.## 12. Not verified

- TalkBack (including A21 and the Home and empty-state order).
- Rotation during an Arrival.
- Ring duration of 900 ms (not measured).
- Accessibility Scanner and Spanish look of every screen were not part of this review.
