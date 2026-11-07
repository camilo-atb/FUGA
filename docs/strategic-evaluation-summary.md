# Strategic evaluation: English summary

Full original (Spanish): `fuga-evaluacion-estrategica.md` at the repository root, written on 7 November 2026 before the product direction was consolidated. Where it differs from the specs in `.kiro/specs/fuga-mvp/`, the specs prevail. Its PoC and hypothesis numbering is the old one.

## Diagnosis
- The original "mission" idea (detect long use, demand a physical action, verify it) had three problems: the reason came from FUGA and not from the person; NFC proves proximity, not behavior; every intervention competed for attention.
- The risk of the new vision was scope: intentions, contexts, statistics, AI, focus modes and a launcher are six separate products. The cut criterion was what gives the invitation a personal reason and a credible physical demo.

## Conclusions that shaped the specs
- Product: one moment done well. A person is in an app, has been for a while, and is offered, without pressure, a way back to something they said matters.
- Vocabulary: Intention, Invitation, Space, Arrival instead of mission and verification.
- Flow: limits first (pause, quiet hours, daily cap, Rejection spacing, one per Session), then selection, then a discreet notification with a chance to say "Not now" without consequence.
- NFC: a Space anchors an Intention to a place. An Arrival records proximity only; it can be cloned and proves no activity.
- Statistics: only a simple, descriptive, observed-apps-only view, later and optional (STRETCH, D20).
- AI: useful only to turn a vague intention into a first step, on explicit user action, never to decide when to intervene. It needs INTERNET, so it is a separate future build variant (FUTURE, D21).
- Launcher, grayscale and app blocking: they act before an app opens, need special permissions or consent, and overlap with manufacturer features. Out of the plan.
- Stack: Kotlin, Jetpack Compose and Room remain correct because every hard part is native Android.
- Risks that survived into the specs: service survival, notification visibility, NFC with the app closed, free-text Intentions being sensitive, a tight solo schedule.

## Demo idea (about two minutes)
Intention and Space shown; scrolling in an observed app; a discreet notification; options screen; the person walks to the tagged place and taps; a neutral confirmation; airplane mode and the permissions screen showing no INTERNET. The observed app must show no third-party branding (D24).
