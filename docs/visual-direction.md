# FUGA visual direction

**Status:** visual direction for the current MVP and B3 evidence  
**Product line:** *Return to what matters.*

## Purpose and emotional direction

FUGA should feel like a calm opening in a crowded moment. The interface notices a digital pattern, then gives the person room to choose. It should feel private, warm, and direct rather than urgent, clever, or corrective.

The emotional movement is:

1. **Notice:** make the current state legible without dramatizing it.
2. **Choose:** offer an Invitation with clear, voluntary paths.
3. **Return:** connect the chosen Intention with an optional Space.
4. **Remember:** keep a neutral local History of what FUGA presented and what the person chose to record.

FUGA never blocks an app, scolds the person, or competes with the screen already in use. The visual system must make “Not now” look as valid as every other choice. A quiet interface is part of the privacy promise.

## B3 evidence that shapes the direction

The Motorola Edge 60 Fusion, running Android 16, provides the current product evidence. The evidence is a guide for visual continuity, not a substitute for later accessibility checks.

- Home, Settings, the Invitation options, and the accepted Invitation confirmation were observed in the B3 flow.
- The B3 flow showed a clearly marked **Demo** state, a Demo banner, neutral wording, and a visible route back to Home.
- The options included the selected Intention, other options, Later, and Not now. The arrangement made choice visible without implying a preferred outcome.
- A registered NFC read produced an Arrival record. The observed linked Arrival appeared in History with the relation “After an Invitation”.
- History mixed Invitation records and Arrivals in reverse time order. Demo records carried a **Demo** label.
- The device evidence is partial for some transient presentation details, including the short Arrival confirmation. The visual direction therefore treats the Arrival confirmation as a brief, polite confirmation and keeps the durable record in History.

The visual language should preserve this chain: **signal → Invitation → Intention → optional Space → Arrival → neutral History**.

## Home hierarchy

Home is a place to understand the current state in one glance, not a dashboard of measurements.

1. **Top identity:** FUGA name and a small, stable context marker when needed. Keep the title quiet and leave room for the current state.
2. **Demo marker:** when Demo is active, show the Demo banner before ordinary content. It must remain visible while navigating through the main screens.
3. **Detection state:** show whether detection is active, stopped, restricted, or waiting for a permission. Use a short title, one explanatory sentence, and one next action where a next action exists.
4. **Person’s Intention:** show the active Intention as the reason FUGA can offer an Invitation. If none is active, explain that creating an Intention enables the personal experience. Do not invent a general suggestion.
5. **Observed app context:** show only the label the person recognizes. Never expose a package name or raw usage detail.
6. **Recent movement:** after an accepted Invitation or Arrival, show a small confirmation that links to the relevant place in History. Do not turn it into a tally.
7. **Navigation:** keep the destinations Home, Intentions, Apps, Spaces, History, and Settings easy to reach. Use labels with icons, not icons alone.

Use one primary action per state. Secondary actions can remain visible, but they should not compete with the next understandable step.

## Visual behavior of states

State changes should be communicated by structure, text, and color together. Color must never be the only signal.

### Ready and active

Use a calm blue status accent and a compact explanatory card. The active state should feel present but not urgent. The primary action can be “View options” when an Invitation is available.

### Waiting for setup

Use the same layout as the ready state, with a clear reason and an action such as “Create an Intention” or “Review permissions”. Do not show an empty technical dashboard.

### Paused or quiet

Keep the screen steady. Explain that FUGA will wait and state when the pause ends when that information is available. Do not use warning styling for a person-chosen pause.

### Detection stopped or restricted

Use a distinct status block with an explanatory sentence and a recovery action. Pair the state label with an icon and text. The visual treatment should be informative, not alarming.

### Invitation available

Give the Invitation its own visual focus. Present the Intention first, then the invitation, then brief context about the observed app and duration. The option to say “Not now” must have the same visual dignity as choosing an Intention.

### Accepted Invitation

Show a quiet confirmation that names the selected Intention and explains the optional next step when a Space is linked. The person can close the confirmation and return to Home. Do not imply that the next step is required.

### Arrival recorded

Use a short, polite confirmation such as “Arrival noted at this Space.” Keep it transient and non-blocking. It records proximity to a Space only. The durable representation is the Arrival row in History.

### Empty states

Use an illustrated or icon-led quiet area, a plain title, one useful sentence, and one action only when the person can act. Empty states should explain what will appear later rather than simulate content.

## Palette use

The palette is fixed. Tokens and contrast tests remain authoritative over this document and over visual judgment.

| Token | Hex | Use |
|---|---|---|
| Primary blue | `#1773CF` | Main actions, selected navigation, links on light surfaces, focused emphasis |
| Secondary purple | `#9333EA` | Secondary emphasis, selected supporting elements, expressive accent |
| Success/status green | `#10B981` | Status indicator, accent, or filled control with a readable text color |
| Approved accessible green | `#047857` | Green text or icon on light surfaces when normal-text contrast is needed |
| Dark background | `#0F172A` | Dark theme page background |
| Light background | `#F8FAFC` | Light theme page background |
| Slate | `#1E293B` | Dark-theme surface elevation and primary text on light surfaces |
| Deep accent | `#312E81` | Filled emphasis surface with white text |
| Dark-mode blue | `#60A5FA` | Blue text or icon on dark surfaces when contrast is needed |
| Dark-mode purple | `#C084FC` | Purple text or icon on dark surfaces when contrast is needed |

Use `#10B981` mainly as a status or accent on light surfaces. Use `#047857` for green text on light surfaces. Use `#60A5FA` and `#C084FC` for blue and purple text in dark mode when the base colors do not meet the target. Use `#312E81` only as a fill behind white text. In dark mode, slate is a surface color, not body text.

Contrast targets are **WCAG 4.5:1 for normal text** and **3:1 for large text and graphics** in both modes. The approved tokens and automated contrast tests remain the final authority.

## Surfaces and contrast

Use the page background as the quietest surface. Elevate only content that needs separation: a state card, an Invitation, a confirmation, or a dialog. Prefer a small number of surfaces with clear grouping over a stack of indistinguishable cards.

- Light mode: use `#F8FAFC` as the page field, white or a very light elevated surface for content, and slate for readable text.
- Dark mode: use `#0F172A` as the page field and slate as a restrained elevated surface. Keep text and icons bright enough for the contrast target.
- Use borders, spacing, and headings to separate content before adding stronger color.
- Keep status text beside its icon or indicator. A green mark alone must never carry meaning.
- Keep interactive targets at least 48 dp and preserve readable wrapping at 200% font scale.
- Do not use a full-screen color wash for an Invitation. A voluntary proposal should not resemble an alarm.

## Iconography

Use simple Material-style line icons with a consistent stroke and optical size. Icons should clarify a familiar destination or state:

- Home for the current overview.
- A heart or similarly gentle symbol for Intentions.
- Search or app-grid language for observed Apps.
- Place for Spaces and Arrivals.
- Calendar or history language for History.
- Gear for Settings.
- A small tag or location mark for an Arrival, always paired with a text label.

Do not use warning triangles, sirens, locks, timers, or surveillance-eye imagery as default FUGA symbols. A state icon should describe what is happening, not judge it. Every meaningful icon has a content description and a text counterpart.

## Logo style

The FUGA logo should be compact, human, and open. Use a rounded wordmark with a subtle break, opening, or outward path in the letterforms to suggest a way back. Avoid clocks, stop signs, crossed-out phones, eyes, targets, trophies, or footprints. The mark should work in one color first, then in the blue and purple brand accents.

Keep the logo quiet in the app chrome. It should identify FUGA without taking attention from an Intention or Invitation. The logo may use the deep accent as a filled shape with white lettering, but it must not become a decorative gradient that competes with content.

## Invitation design

An Invitation is a voluntary proposal, not a system alert. The notification and its options screen should share the same reading order:

1. Intention first, with enough space to read it.
2. A short invitation, such as “Would you like to pick it up?”
3. Brief context, such as “You have been in Feed for 20 minutes.”
4. Clear choices: the selected Intention, another Intention when available, **Later**, and **Not now**.

Use a calm blue leading accent and generous spacing. Keep the notification discreet and do not depend on sound, vibration, or a heads-up presentation. In the options screen, make the whole choice row understandable and keep “Not now” visible without making it visually weaker.

Neutral copy examples:

- “Back to: read a few pages. Would you like to pick it up?”
- “Your Intention is ready when you are.”
- “Choose an Intention, choose Later, or choose Not now.”
- “Your choice is saved on this device.”

These examples are deliberately generic. Never display a person’s private Intention in documentation, screenshots, examples, logs, or design reviews.

## Arrival presentation

A Space is a physical place that can be linked to an Intention. An Arrival is a small local record that the phone was near the Space’s tag.

When a registered tag is read, show a brief confirmation with the Space name and a neutral statement:

- “Arrival noted at this Space.”
- “Near this Space was recorded.”
- “You can see this Arrival in History.”

The confirmation should be a transient card or live-region message, not a modal interruption. It should not require an action and should not imply that anything else happened. If the read cannot be recorded, explain the issue plainly and suggest holding the phone near the tag again. An unregistered or incomplete read should use the same restrained visual language as other setup states.

When an Arrival is linked to an accepted Invitation, show the relationship in History as “After an Invitation”. Keep the Arrival visually distinct from the Invitation while allowing the shared timestamp and relationship to be understood.

## History design

History is a neutral local record, not a performance view. Use one reverse-chronological list with two readable row types:

- **Invitation row:** time, observed-app label when known, response, chosen Intention when one was chosen, and the Demo label when applicable.
- **Arrival row:** time, Space name or “Space removed”, the Demo label when applicable, and “After an Invitation” when the link exists.

Each row should read as one sentence with TalkBack. Keep the list free of charts, trend language, totals, or visual competition. The delete action belongs at the screen level and requires confirmation. The confirmation explains that Intentions, Spaces, observed apps, tag configuration, the daily limit, and any pause remain unchanged.

Empty History example:

> **No records yet**  
> Invitations and Arrivals will appear here when FUGA has something to record.

The empty state should not suggest that the person needs to produce a record. It should simply describe what the screen contains.

## Demo as a state marker

**Demo is a state marker, not decoration.** It tells the person that the current Threshold, limits profile, and records belong to a demonstration context. It must be visible at the top of Home, Intentions, Apps, Spaces, History, Settings, the onboarding flow, and the options screen while Demo is active. Records created in that state carry the same clear **Demo** label in History.

The banner should be visually distinct but quiet. Use a compact deep-accent or purple-tinted surface with readable white or accessible text, and include a sentence such as:

> “Demo mode: this does not represent real usage. Its limits are separate.”

Do not use Demo as a badge of quality or as a decorative ribbon. Removing the marker would make the screen’s records and thresholds ambiguous.

## Empty-state examples

### No active Intention

**Create an Intention**  
FUGA can offer an Invitation when you have something you want to return to.

### No Spaces

**No Spaces yet**  
Add a Space if you want an optional physical place connected to an Intention.

### No observed Apps

**Choose an app to observe**  
FUGA will use the selected app only to decide whether an Invitation may be offered.

### Detection stopped

**Detection is stopped**  
Start detection when you want FUGA to watch the apps you selected.

## Rules that keep the interface from becoming generic

- Begin every screen with the person’s current choice or state, not a generic product slogan.
- Give each screen one clear job and one primary action.
- Let an Intention provide the meaning of an Invitation. Do not add an automatic catalog of reasons.
- Keep the digital signal, the Invitation, the optional Space, the Arrival, and the History relationship visually connected.
- Make “Not now” calm, visible, and complete. It never opens a guilt path or a second prompt.
- Use Demo labels wherever demonstration data or limits are visible. Never hide context in a color treatment alone.
- Prefer one precise sentence over a motivational paragraph.
- Keep all wording neutral and positive in English and Spanish, with the same hierarchy in both languages.
- Show what FUGA knows and what it does not claim. An Arrival records proximity to a Space; it does not describe what the person did afterward.
- Keep privacy visible through restraint: no package names, no raw event detail, no private Intention text in examples, and no cloud-shaped metaphors.
- Avoid decorative gradients, dense metric panels, animated urgency, and visual patterns borrowed from blockers or competitive tracking tools.
- Treat accessibility as part of the visual direction: text labels, color-independent states, readable contrast, 48 dp targets, TalkBack order, and 200% font behavior are required qualities.

## Implemented in the first visual pass (PC only)

Scope: Home, the three empty states and the shared card components. Built and tested on the PC with Robolectric. **Nothing was checked on the device**; see `docs/validation/visual-pass-1-device.md`.

**Implemented**
- Surface roles (`SurfaceRole`, `FugaCard`, `LocalSurfaces`): *Neutral* (context, records, empty states), *State* (detection active), *Intention* (Intention cards and the "no active Intention" card), *Setup* (neutral fill with a primary-colored border: setup steps, stopped or restricted detection, notifications off).
- Home: reading order is the state, the Intention, observed apps, notifications, then the optional battery hint. Every card has an icon and text. Exactly one filled action per state (tag `primary_action`), chosen by `leadRank`: continue setup, then restricted or missing usage access, then no apps, no Intention, notifications off, detection stopped (start). A state with no such action has no filled button. The other actions are outlined (label in the on-surface color, outline in the primary color). The battery hint is a text button. Button behavior, notices and data are unchanged.
- Detection active (stop): the **Stop detection** action is a secondary (outlined) action, not the filled one, and it is 48 dp or taller. While detection is active and no other action needs attention, the state has no filled button at all. Home has no Invitation input, so this rule applies to every active state on Home. Other states keep exactly one filled action.
- `EmptyState` (Intentions, Spaces, History): decorative icon badge, heading, one sentence. Intentions keeps its create action (now filled). Spaces keeps the existing register action directly above the area (shown only with NFC on); it is not repeated. History has no action.
- `NoticeCard` takes a role, an icon, a prominence and an action emphasis. Existing callers keep working with the Neutral role.
- Intention cards, Space cards and History rows use `FugaCard`. No new strings: the existing texts were already neutral and positive.

**Tokens and blends (all from the approved palette; computed in `PaletteTokens.blend`)**

| Role | Light | Dark |
|---|---|---|
| Neutral surface | `#FFFFFF` (white) | `#1E293B` (slate) |
| State surface | 10 % `#1773CF` over `#F8FAFC` = `#E2EDF8` | 14 % `#60A5FA` over slate |
| Intention surface | 8 % `#9333EA` over `#F8FAFC` = `#F0EAFB` | 14 % `#C084FC` over slate |
| Setup border | `#1773CF` | `#60A5FA` |

Ratios (from `ContrastTest`, which is authoritative): light text on neutral 14.63, on state 12.33, on Intention 12.45; primary text on white 4.78; primary icon on state 4.03; secondary icon on Intention 4.58. Dark text on neutral 13.98, on state 10.99, on Intention 11.07; primary icon on state 4.52; secondary icon on Intention 4.38; Demo banner against the page 10.92 (light) and 7.02 (dark), banner text 11.42 and 7.02. Because `#1773CF` text on a tinted surface falls below 4.5, outlined and quiet buttons use the on-surface color for their label.

**Remaining**
- The logo is not integrated and not approved; no app mark was added.
- Not touched: the Invitation notification and options screen, the onboarding flow, the Arrival cards, Observed apps and Settings internals, and the "paused or quiet" Home state (Home shows no pause today, and no new data was added).
- Everything physical (light and dark by eye, TalkBack order, 200 % font, side rail) is pending.
