# PoC-8: NFC read/write and closed-app reading (result sheet)

> **NOT EXECUTED — prepared 9 Nov 2026. Update 12 Nov 2026: probe built and installed on 12 Nov 2026; execution moved to the next session (the owner stopped before round 1 because he had no marker to number the tags).** Every "Observed" and result cell is empty on purpose. Nothing in this sheet has been measured. Results must never be invented: a cell stays empty or says "not measured" until it was observed on the device.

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

### Probe built and installed (12 Nov 2026)

Facts (prepared and installed, not run against any tag):

- Project: `poc/nfc-probe`, application id `com.fuga.poc.nfc`, disposable, not part of FUGA. Manifest: only `android.permission.NFC`, no INTERNET; `privacy-check` OK.
- Intent filter: `NDEF_DISCOVERED` for MIME `application/vnd.fuga.space`. Foreground dispatch while the probe is open.
- Modes, started with `am start --es mode ...`: READ, REGISTER, REWRITE, WRITE_FOREIGN (`kind` = text, othermime, wronglength, empty), CLONE, DELETE, LIST, RESET, DUMP.
- Log: app-private `files/probe.log`, read with `run-as`. It never logs the token or the full tag id; only "hash8" (a short form of the SHA-256 hash).
- Codec re-implemented to match the `NfcTokenCodec` layout: 16-byte `SecureRandom` token, SHA-256, MIME `application/vnd.fuga.space`. Registry in `SharedPreferences` (probe only, not FUGA).
- State after installing: the probe is force-stopped; registry empty (spaces=0, arrivals=0); the log shows only `nfc_state=disabled`.
- Helper script `scratch/p8.ps1` is git-ignored (see its content below).

Limitations of the probe compared with FUGA:

- FUGA has no NFC code yet (Increment F); the probe stands in for FUGA's flow.
- The registry is in `SharedPreferences`, not Room.
- The codec is re-implemented, not the `:domain` one.
- Strings are hard-coded in English.
- No `TECH_DISCOVERED` / `TAG_DISCOVERED` fallback unless case 9 needs it.
- Blank (NdefFormatable) tags need a re-tap for the read-back after formatting.
- `tap_to_draw_ms` starts when the intent is received; the physical tap-to-intent part is not measurable from the app.
- On a REWRITE failure the old hash is kept.
- The probe has no timeout for a pending write (case 14).

Commands (PowerShell, from the workspace root):

```
powershell -NoProfile -File scratch\p8.ps1 -Mode READ -Tail 10
powershell -NoProfile -File scratch\p8.ps1 -Mode REGISTER -Name A -Tail 10
powershell -NoProfile -File scratch\p8.ps1 -Mode WRITE_FOREIGN -Kind text -Tail 10
adb shell run-as com.fuga.poc.nfc cat files/probe.log
```

`-Mode` plus the last log lines; REGISTER, REWRITE and DELETE need `-Name`; WRITE_FOREIGN needs `-Kind text|othermime|wronglength|empty`.

Content of `scratch/p8.ps1` (recreate it if missing; the file is git-ignored):

```powershell
param(
  [Parameter(Mandatory = $true)][string]$Mode,
  [string]$Name,
  [string]$Kind,
  [int]$Tail = 10
)
$cmd = @('shell', 'am', 'start', '-n', 'com.fuga.poc.nfc/.ProbeActivity', '--es', 'mode', $Mode)
if ($Name) { $cmd += @('--es', 'name', $Name) }
if ($Kind) { $cmd += @('--es', 'kind', $Kind) }
adb @cmd
Start-Sleep -Seconds 1
adb shell run-as com.fuga.poc.nfc tail -n $Tail files/probe.log | Out-File -Encoding utf8 scratch\p8-tail.txt
Get-Content scratch\p8-tail.txt
```

(The adb path may need the SDK `platform-tools` directory; `adb` is not on PATH on the work PC. This is a reconstruction of the described behaviour; the original file on the work PC is authoritative.)

## Tags in hand (owner inventory, task 1.1 owner action 2)

Fill in from the package and from what the phone reports. Do not fill "expected" values as facts.

| Field | As printed on the package | As reported by the phone |
|---|---|---|
| Tag model / chip name | Package: "X10 Etiquetas NFC Ntag 215 Tag Moneda redondo de proximidad"; chip NTAG215 (as printed) | |
| NFC tech list (`Tag.getTechList()`) | n/a | |
| NTAG type / memory | NTAG215, 504 bytes (as printed); 13.56 MHz | |
| Capacity in bytes (`Ndef.getMaxSize()`) | n/a | |
| Writable (`Ndef.isWritable()`), can be made read-only | n/a | |
| Form (coin / card / sticker / other) | Coin: white laminated PVC, 25 mm diameter | |
| Quantity | 10 | |
| Written before | Never (owner's statement, 12 Nov 2026) | |

Inventory source: the owner, 12 Nov 2026. The phone has a case (relevant to case 17). The column "As reported by the phone" is empty: the tags were not read yet. The printed values are claims on the package, not measurements. If the tags are NTAG215, the datasheet capacity is larger than needed for a 16-byte payload, but record what `Ndef.getMaxSize()` actually reports.

## Setup and owner actions

| Item | Original value (record before changing) | Action | Final value (verify) |
|---|---|---|---|
| NFC | OFF originally (9 Nov 2026; off again on 12 Nov 2026 per the device restore record) | The owner turns NFC ON in quick settings before the session | **Turned OFF again at the end** |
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

## Session script (next session)

Nothing here has been run. In every round the orchestrator commands use `powershell -NoProfile -File scratch\p8.ps1 -Mode X -Name Y -Kind Z -Tail N`. Record what the log and the owner report; leave a cell "not measured" if it was not observed.

**Numbering the tags without a marker.** Put a numbered piece of paper or tape under each coin, or keep the coins in separate labelled spots (for example ten marked places on a table). Tags are numbered 1 to 10. **Tag 10 is kept for retries.** Tag 9 stays blank (not written) until R1 has read it.

### Round 1 (owner text, kept verbatim, Spanish)

> PoC-8, ronda 1: etiqueta en blanco y primer registro
> La sonda "FUGA NFC probe" está abierta en el teléfono (si no, ábrela desde el cajón de apps).
> Numera las etiquetas del 1 al 10 (con marcador o un papelito debajo). La 10 queda para reintentos.
> Activa NFC en los ajustes rápidos. La sonda debe pasar a "NFC: enabled".
> Etiqueta en blanco: acerca la etiqueta 9 al teléfono, sin escribirla todavía. Mantenla unos 2 segundos y retírala. La sonda debe mostrar que no es válida. Así pruebo el caso de etiqueta sin formato.
> Cuando termines, elige "Listo" y paso a escribir la etiqueta 1.
> ¿Dónde está la antena NFC? En la mayoría de Motorola está detrás, a media altura, cerca de la cámara. Si no la detecta, mueve la etiqueta despacio por la espalda del teléfono y dime dónde funcionó.

Orchestrator: `powershell -NoProfile -File scratch\p8.ps1 -Mode READ -Tail 10` after the owner taps tag 9. Record: nfc_state enabled, the tech list and the classification of the blank tag (invalid format, not an Arrival), where the antenna works (owner), and the values "as reported by the phone" for the inventory table (tech list, capacity, writable) if the probe logs them. Case: 4 (unformatted tag).

### Rounds R2 to R17

| Round | What the owner does | Orchestrator commands | Record | Cases |
|---|---|---|---|---|
| R2 | Register tag 1 as Space A; read it back 5 times; try distances and orientations (front/back, with the case) | `-Mode REGISTER -Name A -Tail 10`, then `-Mode READ -Tail 10` after each tap (5 times) | Write result, bytes used and remaining, read-back identical, times, success rate over 5, distances (mm) and orientations that work or fail | 1, 2, 7, 15, 16, 17 |
| R3 | Register tag 2 as Space B; alternate reads of tag 1 and tag 2 | `-Mode REGISTER -Name B -Tail 10`, then `-Mode READ -Tail 10` after each tap | Which Space each tap identified (hash8), any confusion | 11 |
| R4 | Rewrite tag 1 | `-Mode REWRITE -Name A -Tail 10`, then `-Mode READ -Tail 10` | New hash read, old hash gone | 3 |
| R5 | Invalid formats on tag 3, one after the other, each followed by a read; also the blank tag 9 read in R1 | `-Mode WRITE_FOREIGN -Kind text`, `-Kind othermime`, `-Kind wronglength`, `-Kind empty`, each followed by `-Mode READ -Tail 10` | Classification of each (invalid format), no Arrival recorded | 4 |
| R6 | Valid but unregistered token: register tag 4 as Temp, delete Temp, read tag 4 | `-Mode REGISTER -Name Temp`, `-Mode DELETE -Name Temp`, `-Mode READ -Tail 10` | Tag 4 classified as unregistered token (distinct from invalid format); behaviour after Space deletion | 5, Space deletion |
| R7 | Clone: read tag 1, clone it onto tag 5, read tag 5 | `-Mode READ`, `-Mode CLONE`, `-Mode READ -Tail 10` | The copy is accepted (documented limitation CL5, 9.11) | 12 |
| R8 | Interrupted write: register on tag 6 and pull it away immediately; check the error; retry with the command again | `-Mode REGISTER -Name Interrupted -Tail 10`, then again | Error message, tag state, whether the retry works, no Space saved on failure | 13 |
| R9 | Probe in the background (Home), then tap tag 1 | `-Mode READ` to arm, then the tap; read the log | What happens: nothing, chooser or probe opened; token intact | 8 |
| R10 | Probe closed with a real swipe from Recents (not `force-stop`), then tap tag 1 (NDEF_DISCOVERED) | Log read only: `adb shell run-as com.fuga.poc.nfc cat files/probe.log` | Whether the probe opens or is offered, token intact, what the system shows. If it does not open, document the fallback "open FUGA before bringing the tag close" and whether TECH_DISCOVERED / TAG_DISCOVERED is needed | 9 |
| R11 | Screen off, tap tag 1; optionally locked, only if the owner sets a lock himself | Log read only | System behaviour (prompt to unlock or nothing) | 10 (optional) |
| R12 | Restart: force-stop and relaunch the probe; read tag 1 | `-Mode LIST -Tail 15`, then `-Mode READ -Tail 10` | Registry kept after restart; the read gives an Arrival | behaviour after restarting |
| R13 | Owner turns airplane mode on (original 0), reads tag 1, turns it off | `-Mode READ -Tail 10` | Offline validation works; airplane mode back to 0 | offline |
| R14 | Owner turns NFC off, taps a tag | `-Mode READ -Tail 10` | Nothing happens; the probe shows NFC disabled. FUGA's Spaces screen is still a placeholder, so FUGA's NFC-off message cannot be tested yet: record as not measurable now | 6 |
| R15 | Optional: only if the owner chooses to tap a non-NDEF card (for example a transit card) | `-Mode READ -Tail 10` | The probe logs only the tech list and the id length, never the id | incompatible tag (optional) |
| R16 | Wait times: time between arming a write and the tag tap | `-Mode REGISTER -Name Wait -Tail 10` with different delays | Delays tried, whether a timeout is needed; the probe has no timeout | 14 |
| R17 | End: DUMP, read the log, owner turns NFC OFF, verify `mState=off`; restore everything; the owner decides to keep or uninstall the probe | `-Mode DUMP -Tail 30`; `adb shell run-as com.fuga.poc.nfc cat files/probe.log` | Final state; fill "Device restoration" below | all |

Cases 6 and 14 depend on the owner's physical actions; case 16 (Arrival message latency in FUGA) is not measurable with the probe and is recorded as not measured unless FUGA has the NFC code.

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
