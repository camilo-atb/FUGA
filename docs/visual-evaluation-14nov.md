# Visual evaluation (14 November 2026)

Evaluation only. Nothing was implemented, there is no redesign proposal and no free color picker. Source: screenshots in dark and light, Spanish and English, at font 1.0 and 2.0.

## Observations

**Surfaces and elevation**
- In dark, the cards are a slightly lighter navy than the background, with no border or elevation.
- In light, the Apps rows and the Intentions item have no visible surface (same color as the background). The same screen looks structured in dark and bare in light.
- The cards on Home all look equal.

**Hierarchy**
- Large screen titles and body text are clear.
- On Home, "Continue setup", "Detection is inactive", "Notifications are off" and "Battery" are four equal cards with the same outlined button. The main next action is not distinguishable, and the stack reads like a list of problems, which clashes with the neutral tone of FUGA.

**Primary actions**
- Only "Save Intention" is a filled button (blue in light). Home and Apps actions are outlined.
- Brand color appears mainly in the bottom-bar selection (indigo pill in light, light-blue pill in dark with a purple label that looks weak on it) and in the primary button. The selection indicator differs between themes.

**Status cards**
- No icon and no state color beyond text.
- "Observada" is the only difference between a selected and an unselected app row besides the checkbox.

**Empty states**
- Spaces and History show one line of placeholder text ("Your spaces will appear here").
- Settings has the sentence "Limits, quiet hours and privacy information will appear here."
- Intentions has no empty illustration or invitation to create the first one (not seen empty on this device, since one exists).

**Iconography**
- Bottom bar icons only. No brand mark in the top bar ("FUGA" is plain text). No icons in cards or rows other than app icons.

**Consistency**
- Home, Intentions, Apps and Settings share title style and spacing. Settings radio rows are lighter than on other screens.

**Apps list**
- 114 rows without search or grouping.
- Two different apps with the same label "Authenticator" are indistinguishable.
- Selected apps are not grouped at the top.

**Spanish**
- Longer labels fit at 1.0 and 2.0. The bottom bar labels are intentionally capped at font 1.0 (owner decision 12 Nov).

## Prioritized list

Cost: S = small, M = medium.

### 1. Usability fixes

| ID | Item | Value | Cost |
|---|---|---|---|
| V-1 | Landscape at 200 % leaves almost no content area. Collapse or hide the top bar and use a navigation rail or a smaller bar in landscape. Test scrolling. | High (content unreachable or nearly so) | M |
| V-2 | Give light-theme cards a visible surface (tonal container color or a hairline border) so light matches dark. | High | S |
| V-3 | One primary (filled) action per screen, tonal or outlined for the rest. Order Home cards by priority and group the pending setup items. | High | M |
| V-4 | Make the selected app row visibly different (container tint; the state text already exists). | Medium | S |
| V-5 | Apps: search field and selected apps first. Show a package-independent hint for duplicate labels, without logging or persisting package names beyond the observed table. | Medium | M |
| V-6 | Check the contrast of the selected bottom-bar label on the indicator in dark (purple on light blue) with the existing ContrastTest, and use the same indicator logic in both themes. | Medium | S |

### 2. Identity improvements

| ID | Item | Value | Cost |
|---|---|---|---|
| I-1 | FUGA wordmark or glyph in the top bar, using brand tokens. | Medium | S |
| I-2 | Tonal surface levels from the brand palette instead of flat fills. | Medium | M |
| I-3 | Small status icons on Home cards (neutral, never alarming colors). | Medium | S |
| I-4 | Empty states with one icon, one sentence and one action (Intentions, Apps no results, Spaces, History). | Medium | M |
| I-5 | Consistent section header style. | Low | S |

### 3. Optional after the MVP

- Illustrations.
- Shared-element transitions that are not decorative.
- Material dynamic color as an opt-in.
- Themed app icon.
- Larger redesign of Home.
- Widget (stretch).
- 7-day statistics (stretch).

## Status

None of these items is implemented. Recommendation: do V-1 to V-4 and I-4 before the demo only if the core stays stable. The owner decides.
