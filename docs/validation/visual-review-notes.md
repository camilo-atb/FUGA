# Visual review notes (prepared 9 Nov 2026)

Purpose: RECORD a visual review of the current app. **No UI change is made until the owner decides.** This note changes no code, no strings and no palette.

How to use: "Current state" lists only facts verifiable from the code (`app/src/main`) and the validation sheets. "Owner observations" and "Proposed follow-up (not decided)" are empty on purpose. Subjective impressions go in the owner column, not in the facts.

Related: `docs/validation/manual-review-checklist.md` (TalkBack, 200 % font, Spanish), `docs/validation/increment-b-device.md`, `increment-c-device.md`, `increment-d-device.md`.

## 1. Visual hierarchy

**Current state (observed facts only)**
- Screens use Material 3 text styles: headings use `headlineMedium` on placeholder screens; card titles use `titleMedium` and are marked as headings for screen readers; Intention text uses `bodyLarge`.
- Placeholder screens (Apps, Spaces, History, and Settings around the appearance options) show a heading and one neutral sentence (`PlaceholderScreen`).
- Home shows its notices as a vertical list of cards, one per notice (`HomeScreen`, `NoticeCard`), in the order produced by `HomeStateReducer`.
- The state (granted, stopped, restricted) is always given as text, not only by color (`NoticeCard` comment, requirement 14.7).

| Owner observations | Proposed follow-up (not decided) |
|---|---|
| | |
| | |

## 2. Use of cards

**Current state (observed facts only)**
- One component, `NoticeCard` (Material 3 `Card`, full width, 16 dp padding, 8 dp spacing between its parts, a title, a body and an optional action button).
- Home renders every notice as a `NoticeCard`: continue setup, detection state, no apps selected, notifications off, battery hint, no active Intention.
- The Intentions screen uses cards for each Intention (text plus Archive/Delete or Reactivate/Delete buttons) and `NoticeCard` for the empty and error states.
- Detection state is a card like any other notice; there is no separate status header.

| Owner observations | Proposed follow-up (not decided) |
|---|---|
| | |
| | |

## 3. Empty states

**Current state (observed facts only)**
- Home without an active Intention: card "Ninguna Intención activa" with an action to create one (8 Nov and 9 Nov sheets).
- Intentions with none active: a neutral empty-state card (`intentions_empty_title` / `intentions_empty_body`); loading and error-with-retry states also exist.
- Apps, Spaces and History are placeholders: a heading and one sentence about what the screen will hold. They show no data and simulate nothing.
- Home hides the "No active Intention" card until the count has been read, so it never claims there is none without knowing.

| Owner observations | Proposed follow-up (not decided) |
|---|---|
| | |
| | |

## 4. Palette use

**Current state (observed facts only)**
- Base palette tokens (D25): blue `#1773CF`, purple `#9333EA`, green `#10B981`, dark background `#0F172A`, light background `#F8FAFC`, slate `#1E293B`, deep accent `#312E81`, white (`PaletteTokens`).
- Approved derived variants, used only where the contrast test requires: green text on light `#047857`, blue on dark `#60A5FA`, purple on dark `#C084FC`.
- Three theme modes: system, light, dark. No free color picker.
- The JVM `ContrastTest` over a closed list of foreground/background pairs is the authority for contrast. It was green on 8 Nov 2026. Subjective legibility has not been judged by the automation.
- In dark mode, slate is used only as surface elevation (card/bar background), never as text.

| Owner observations | Proposed follow-up (not decided) |
|---|---|
| | |
| | |

## 5. Iconography

**Current state (observed facts only)**
- No launcher icon: the manifest has no `android:icon` (lint warning noted in the Increment C sheet).
- Navigation icons come from the Material icons core set: Home, Favorite (Intentions), Search (Apps), Place (Spaces), DateRange (History), Settings (gear in the top bar).
- The five bar items always show their label (`alwaysShowLabel = true`). Bar labels are capped at font scale 1.0 so they do not break mid-word at 200 % (8 Nov fix); the owner may prefer shorter labels.
- The gear has the content description "Abrir ajustes"; it is a 48 dp target. Bar items measured 80 dp, radio rows 48 dp (Increment B sheet).

| Owner observations | Proposed follow-up (not decided) |
|---|---|
| Bar fine as it is with capped labels (12 Nov, owner) | |
| | |

## 6. Spacing

**Current state (observed facts only)**
- Screens use 24 dp horizontal and 16 dp vertical padding (`PlaceholderScreen`); cards use 16 dp inner padding and 8 dp between inner elements.
- Long screens scroll and, at font scale 2.0, the last card or button ends above the bottom bar (Increment B and D sheets, 9 Nov).
- Touch targets measured on the device: 48 dp or more.

| Owner observations | Proposed follow-up (not decided) |
|---|---|
| | |
| | |

## 7. Legibility

**Current state (observed facts only)**
- At font scale 2.0 no node leaves the screen on any screen checked; text wraps and buttons are full width (Increments B, C, D sheets). The delete dialog and the onboarding at 200 % were not verified.
- Contrast: JVM `ContrastTest` green. A visual note from 8 Nov (bar crops at 200 %) said the text looked legible, marked subjective and not a substitute for the owner's check.
- Owner review of legibility in light and dark, at normal font and 200 %, was pending; the owner reported on 12 Nov 2026 (condition (b) of the gate before Increment E, see the owner observation below).

| Owner observations | Proposed follow-up (not decided) |
|---|---|
| Legible at 200 % in the screens reviewed (12 Nov, owner) | |
| | |

## Decision log

| Date | Decision by the owner | Applies to |
|---|---|---|
| 12 Nov 2026 | Keep the capped bottom-bar labels (font scale capped at 1.0); no UI change | Bottom bar labels |

## Observations log

| Date | Observation |
|---|---|
| 14 Nov 2026 | TalkBack review 14 Nov: no visual issues reported |
