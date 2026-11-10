# PoC-8: NFC read/write and closed-app reading (result sheet)

> **NOT EXECUTED — prepared 9 Nov 2026.** Every "Observed" and result cell is empty on purpose. Nothing in this sheet has been measured. Results must never be invented: a cell stays empty or says "not measured" until it was observed on the device.

Critical PoC (poc-plan.md section 2, PoC-8). Validates H12. Affects requirements 9.1, 9.2, 9.4, 9.5, 9.6, 9.7, 9.9, 9.10, 9.13, 9.16, assumption A4 and decisions D15, D22 (the Space-to-Intention link is not exercised here). No decision is closed by this sheet.

## Record (template from poc-plan.md section 1)

| Field | Content |
|---|---|
| Date | |
| Build version | |
| Device and Android version | Motorola edge 60 fusion, Android 16 (API 36) expected; confirm on the day |
| Conditions (battery, charging, screen, manufacturer settings) | |
| Measurements | Tables below |
| Observed result | |
| Conclusion | (label as proposal) |
| Decisions affected | D15, H12; 9.13 `[PENDING: PoC-8, H12]`; 9.7 and 9.10 `[PENDING: PoC-8]` |
| Attached evidence (screenshots, dumps, notes) | |

## Probe

- The probe must be a **disposable project in `poc/`** (for example `poc/nfc-probe`), with **no `INTERNET` permission**, unless FUGA already contains the NFC code by then. Do not add NFC code to FUGA for this PoC.
- The probe declares only the NFC permission it needs and an `NDEF_DISCOVERED` filter with the MIME type under test. Record the MIME type used: ______ (design hypothesis: an own type such as `application/vnd.fuga.space`).
- The token is a random 16-byte (128-bit) value from `SecureRandom`. Log only lengths and the first byte of its SHA-256 if needed; never print the full token or a package/Space name to a shared log.
- If the probe lives under `poc/`, check that its manifest declares no `INTERNET` before building (the same rule as FUGA's main build).

## Tags in hand (owner inventory, task 1.1 owner action 2)

Fill in from the package and from what the phone reports. Do not fill "expected" values as facts.

| Field | As printed on the package | As reported by the phone |
|---|---|---|
| Tag model / chip name | | |
| NFC tech list (`Tag.getTechList()`) | n/a | |
| NTAG type / memory | | |
| Capacity in bytes (`Ndef.getMaxSize()`) | | |
| Writable (`Ndef.isWritable()`), can be made read-only | | |
| Form (coin / card / sticker / other) | | |
| Quantity | | |

Expected, to be confirmed: NTAG215 coins (the owner discussed buying them; **not confirmed**). If the tags are NTAG215, the datasheet capacity is larger than needed for a 16-byte payload, but record what `Ndef.getMaxSize()` actually reports.

## Setup and owner actions

| Item | Original value (record before changing) | Action | Final value (verify) |
|---|---|---|---|
| NFC | OFF originally (9 Nov 2026) | The owner turns NFC ON in quick settings before the session | **Turned OFF again at the end** |
| Screen lock | | Lock state of the day; the locked-screen case is optional and only if the owner sets a lock | The owner restores his own lock state himself |
| FUGA / probe installed | | Install the probe (and FUGA if it has NFC code); note versions | |
| Battery, charging, screen timeout | | Note them | Restored to the original |
| Anything else changed (app-ops, settings) | | Read and record the original value first | Restore **exactly the original value**, in a `finally` block, and verify (PoC-4 rule: the original is restored, never a generic `default`) |

The owner holds the tags. The automation does not touch NFC settings other than reading the state; the owner turns NFC on and off.

## Cases

Result column: pass / fail / not measured. Write observations as seen. Leave empty until executed.

| n | Case | Procedure | Expected | Observed | Result |
|---|---|---|---|---|---|
| 1 | NDEF write of a 128-bit token | Write one MIME record with a random 16-byte token on each tag. Record the record type, the encoding chosen (raw bytes, or other) and the encoded NDEF message length in bytes | Write succeeds; the message fits `Ndef.getMaxSize()`. Record bytes used and bytes remaining | | |
| 2 | Read back intact | Read the tag; compare all 128 bits with what was written | Identical payload, same length | | |
| 3 | Rewrite | Overwrite a written tag with a new token; read back | The new token is read; the old one is gone | | |
| 4 | Invalid token | Read tags with foreign content: a URL record, a text record, a MIME record with another type, a payload of the wrong length, an empty NDEF message, an unformatted tag | Each is classified as invalid format (9.5); nothing is recorded as an Arrival | | |
| 5 | Unregistered valid token | Read a valid 16-byte token of the right MIME type that no Space has registered | Classified as unregistered token (9.5), distinct from invalid format | | |
| 6 | NFC turned off | Owner turns NFC OFF; try to write and read | A clear message that NFC is off (9.9, 3.6); the rest of the app keeps working | | |
| 7 | Read, app open (foreground dispatch) | App in the foreground with foreground dispatch enabled; hold a written tag | Token reaches the app intact; no system chooser | | |
| 8 | Read, app in background | App in the background (Home pressed); hold a written tag | Record what happens: nothing / system chooser / app opened. Token intact? | | |
| 9 | Read, app closed (swiped from Recents), `NDEF_DISCOVERED` | Swipe the app from Recents (a real swipe, not `force-stop`); hold a written tag | Record whether the app opens or is offered, whether the token arrives intact, and what the system shows. Compare with case 7. Record whether `TECH_DISCOVERED` or `TAG_DISCOVERED` is needed as a fallback | | |
| 10 | Read with the screen locked (optional) | Only if the owner sets a lock; app closed; hold a written tag | Record the system behaviour (prompt to unlock or nothing) | | |
| 11 | Several tags told apart | Write at least 2 tags (more if available); read each; identify by SHA-256 | Each identified correctly; none confused. Record the number tested | | |
| 12 | Cloned tag (CL5) | Copy the content of one tag to another and read the copy | The copy is accepted (documented limitation CL5, 9.11); NFC is not a security mechanism | | |
| 13 | Interrupted write | Remove the tag during the write | Record the result: error message, tag state, whether a retry works (9.6). No Space saved | | |
| 14 | Wait times | Try candidate wait times for registration and for reading (values to be chosen on the day; record them); also how many tags/Spaces are practical | Record the values tried and the one that feels adequate; input for the maximum number of Spaces `[PENDING: PoC-8]` | | |
| 15 | Time from tap to read | Time from bringing the tag close to the read callback, N attempts per tag (N: ______) | Record min / median / max in ms | | |
| 16 | Arrival message latency | Time from the read to the neutral Arrival message on screen (target 2 s in 9.4) | Record min / median / max in ms; compare with 2 s | | |
| 17 | Read distance and orientation | Find the distance and the phone orientation where reads are reliable, front/back, with and without a case | Record distances (mm) and orientations that work and fail | | |

## Metrics

To be computed from the cases, only if measured:

- Write and read success rate over N attempts per tag: ______
- Write time, read time (case 15): ______
- Capacity used and remaining per tag (case 1): ______
- Whether the app opens from closed and under which lock state (cases 9 and 10): ______
- Number of tags told apart without error (case 11): ______
- Arrival message latency (case 16): ______

## Limitations

- Single device (Motorola edge 60 fusion), single Android version, single tag model (or the models in hand).
- NFC is not a security mechanism. An Arrival proves proximity to a tag only; it does not prove any activity.
- Tags can be cloned (CL5).
- Closed-app behaviour may differ by manufacturer, lock state and Android version; this PoC covers only this device.
- The probe is not FUGA. Results about FUGA's own flow still need to be re-checked when task 9 is built.

## Success and failure criteria (copied from `poc-plan.md`, labelled proposal, to be approved)

- **Success (proposal, to be approved).** Reliable write and read with the app open; the 128-bit token fits the tags in hand; the closed-app behaviour is documented, whatever it is.
- **Failure.** Write or read is unreliable with the available tags, or the token does not fit.
- **Impact if it fails and fallback.** Without closed-app reading, the Arrival is only recorded with FUGA open (foreground dispatch) and the demo adapts (open FUGA before bringing the phone close). If the token does not fit, shortening it below 128 bits needs the approval of the owner (9.2); an alternative is another tag type.

## Verdict

Not applicable: NOT EXECUTED.

## Device restoration (fill at the end)

| Setting | Original | Final |
|---|---|---|
| NFC | off | |
| Screen lock | | |
| Battery / charging | | |
| Other changes made | | |
| Probe uninstalled (if wanted) | | |
