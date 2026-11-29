# FUGA

**Return to what matters.**

FUGA is a privacy-first Android app that detects prolonged use of apps you chose and offers a voluntary transition back to a personal intention. It works entirely on the device, with optional NFC spaces and no backend. It is built with [Kiro](https://kiro.dev) for Kiroween 2026, category **Frankenstein**.

> Status (28 Nov 2026): the app is built and tested on the development PC. Behavior was checked by hand on one device only. Items not checked on a device are marked "not verified" below and in `docs/current-status.md`.

## What FUGA is

A chain of small, local steps:

digital usage signal -> local rules -> voluntary Invitation -> personal Intention -> optional NFC Space -> neutral local History

- **Intention**: something you want to get back to. A short phrase you write (80 characters, up to 5 active). No subtasks, dates or checkboxes.
- **Invitation**: a notification offered after a long session in an observed app. It has three actions: View options, Later and Not now. "Not now" is always a valid answer.
- **Space**: a physical place with an NFC tag, optionally linked to an Intention.
- **Arrival**: an NFC read that records that the phone was near a Space. It does not prove any activity.
- **History**: a neutral list of Invitations, Arrivals and stays, grouped by day. No totals, streaks or scores.

## What FUGA is not

- Not an app blocker. It never blocks or closes an app.
- No AI decides anything. A deterministic local engine decides when an Invitation may exist, and it applies the limits first.
- No backend, no accounts, no analytics, and no `INTERNET` permission.
- Not a task manager, a points system or a judge of your screen time. It makes no claim that it improves attention.

## Features as built

- **Detection** with `UsageEvents` and a foreground service (type `specialUse`). Only apps you observe are tracked, and raw usage events are not stored.
- **Invitations** as notifications (no sound, no vibration) with View options / Later / Not now, and an options screen with up to 3 Intentions.
- **Limits**: daily cap, quiet hours, a 60-minute pause after "Later", and no new Invitation for the rest of the day after three consecutive "Not now". Defaults are in `.kiro/specs/fuga-mvp/decisions.md` (D18).
- **Intentions**: create, archive, delete.
- **Observed apps**: choose apps, set a Threshold per app, and set an optional preferred Intention per app.
- **NFC Spaces**: register a tag as a Space and link an Intention. FUGA stores the SHA-256 of the tag token, not the token.
- **Arrivals**: touching a registered tag shows a brief card (about 3 seconds) with a ring and a haptic confirmation. Repeated reads within 5 seconds count once.
- **Stay ("Rato")**: optional time at a Space or with an Intention, started from an Arrival or by hand from Home, ended with the button or by touching the same tag. Time in whole minutes, no notification, no timer, no weekly sentence. Invitations are paused while a stay is active. Only the manual start, the end button, persistence and the History duration are checked on the device; the NFC flow is not.
- **History** with 90-day retention and a delete-all action with confirmation.
- **Demo_Mode** with a 15-second Threshold and its own limits and counters, always labeled "Demo".
- **English and Spanish**, with a system / light / dark theme setting.
- **Visual direction "El claro"** (Bosque palette): an illustrated Home with the Intention first, Figtree and Fraunces fonts packaged in the app.

## Privacy

- Everything stays on the phone: Room (SQLite) and DataStore in app-private storage.
- Backups and device transfer are excluded (`allowBackup="false"` plus extraction rules).
- NFC tags hold a random token. FUGA stores its SHA-256. NFC is not a security mechanism, and tags can be cloned.
- FUGA does not log package names, Intention text or Space names.
- Data is lost on uninstall. Room is not encrypted: selective encryption (D13) is a STRETCH item and is not built.

## Permissions

The manifest declares only these, and never `INTERNET`:

| Permission | Why |
|---|---|
| `PACKAGE_USAGE_STATS` | Read usage events of observed apps (granted by you in Usage access) |
| `POST_NOTIFICATIONS` | Show Invitations and the service notification |
| `NFC` | Read and write the tag of a Space |
| `FOREGROUND_SERVICE` | Keep detection running |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Service type `specialUse` for local detection |

NFC is optional (`required="false"`). The battery exemption is a voluntary step that opens the system settings list; FUGA does not declare `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.

## Requirements

- Android 10 (API 29) or later.
- **Tested only on a Motorola Edge 60 Fusion with Android 16.** Other devices and Android versions are untested.
- NFC is needed only for Spaces and Arrivals.

## Install the APK

1. Download the APK from the GitHub Release. The Release is not published yet; this line will link to it.
2. Allow installs from the browser or file manager when Android asks.
3. Open FUGA and follow the first launch steps. Each is optional and can be done later:
   - Usage access: needed for detection.
   - Notifications: needed to see Invitations.
   - Battery exemption: optional, may help detection survive on some phones.
   - NFC: optional, needed to register a Space.
4. Write at least one Intention. Without an active Intention there is no Invitation.
5. To try it quickly, turn on Demo mode in Settings and observe the `:demo-feed` app (see below).

## Build from source

The build uses the JDK bundled with Android Studio (JBR, OpenJDK 21). Versions are in `docs/build-environment.md`.

```
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
gradlew.bat :app:assembleDebug
gradlew.bat :domain:test :app:testDebugUnitTest
```

The Gradle wrapper is in the repository. No keystore or secret is committed.

## Project structure

| Module | Content |
|---|---|
| `:domain` | Pure Kotlin/JVM: rules engine, limits, session tracking, templates, validators, NFC token codec. No Android classes. |
| `:app` | Compose UI and view models, Room and DataStore, platform adapters (usage events, notifications, NFC). |
| `:demo-feed` | A neutral demo app that FUGA observes during the demo, so no third-party app appears. Demo infrastructure, not part of the product. |

Specs, steering and hooks are in `.kiro/`. Other documents are in `docs/`.

## How Kiro was used

Requirements-first specs, five steering files, two hooks and spec-driven task execution. The details, with paths to the evidence, are in [docs/kiro-usage.md](docs/kiro-usage.md).

## Known limitations

- Validated on one device. OEM battery behavior on other phones is unknown.
- NFC records proximity. It proves no activity, and tags can be cloned.
- TalkBack checks are not done for the latest visual changes, and 200 % font and landscape were checked by eye only. See `docs/current-status.md`.
- Open decisions: D2 (definition of a prolonged session), D10 (service type `specialUse`), D12 (battery exemption) and D17 (notification importance). They stay open until there is evidence. See `.kiro/specs/fuga-mvp/decisions.md`.
- No logo, splash or adaptive icon yet. They wait for an approved logo.

## Documents

| File | Purpose |
|---|---|
| `.kiro/specs/fuga-mvp/` | Requirements, design, tasks, decisions, PoC plan, product brief |
| `docs/current-status.md` | Newest status and what is verified on a device |
| `docs/validation/` | Device validation records |
| `docs/kiro-usage.md` | How Kiro was used |
| `docs/demo-video-script.md` | Script for the demo video |
| `docs/delivery-checklist.md` | Delivery checklist for the hackathon |
| `docs/release-devpost-checklist.md` | GitHub Release and Devpost checklist |
| `docs/verified-rules.md` | Summary of the official Kiroween rules |

## License

Apache License 2.0. See [LICENSE](LICENSE). Fonts are under the SIL Open Font License 1.1; see [docs/fonts.md](docs/fonts.md).
