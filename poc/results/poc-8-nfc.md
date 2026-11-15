# PoC-8: NFC read/write and closed-app reading (result sheet)

> **EXECUTED 14 Nov 2026 (provisional, single device, phone case on).** Executed by the owner with the disposable probe `poc/nfc-probe`, not with FUGA (FUGA has no NFC code until Increment F). Every value below comes from the probe log and from the owner's answers during the session. A cell says "not measured" where nothing was observed. History: prepared 9 Nov 2026; probe built and installed 12 Nov 2026; execution moved to 14 Nov 2026 because the owner had no marker to number the tags on 12 Nov.

Critical PoC (poc-plan.md section 2, PoC-8). Validates H12. Affects requirements 9.1, 9.2, 9.4, 9.5, 9.6, 9.7, 9.9, 9.10, 9.13, 9.16, assumption A4 and decisions D15, D22 (the Space-to-Intention link is not exercised here). No decision is closed by this sheet.

## Record (template from poc-plan.md section 1)

| Field | Content |
|---|---|
| Date | 14 Nov 2026 |
| Build version | Probe `com.fuga.poc.nfc` (disposable, `poc/nfc-probe`). Rebuilt and reinstalled twice during the session (reader-mode build, then same-connection read-back with a raw fallback); the first build of the day used foreground dispatch. Version string not recorded. |
| Device and Android version | Motorola edge 60 fusion, Android 16 (API 36) |
| Conditions (battery, charging, screen, manufacturer settings) | Phone case on for every test. Screen on except the screen-off case. No screen lock set. Battery and charging state not recorded. Wi-Fi on; airplane mode on only for the offline case. |
| Measurements | Tables below; probe log of the day: 667 lines, no 32-character hexadecimal token and no full tag id found in it |
| Observed result | Reliable write and read with the probe open (reader mode). The 45-byte message fits the 492 bytes reported. Closed and background reads work through the manifest `NDEF_DISCOVERED` filter, with no chooser, after a stale foreground-dispatch override was cleared. 2 of 10 coins refuse writes. |
| Conclusion | Proposal: success criterion met (see Verdict). Provisional. |
| Decisions affected | D15 (hash-only storage confirmed in the probe), H12 (closed-app reading works on the reference device), new proposed note D15-N1 (reader mode only). 9.13 `[PROVISIONAL: PoC-8]`; 9.7 and 9.10 wait time still `[PENDING: PoC-8]`. Nothing closed. |
| Attached evidence (screenshots, dumps, notes) | Probe log (`files/probe.log`, app-private on the phone, hash8 values only) and the working notes taken during the session (git-ignored). No screenshots. |

## Probe

- The probe is a **disposable project in `poc/`** (`poc/nfc-probe`), with **no `INTERNET` permission**. No NFC code was added to FUGA for this PoC.
- The probe declares only the NFC permission and an `NDEF_DISCOVERED` filter with the MIME type under test. MIME type used: `application/vnd.fuga.space` (own type, as in the design hypothesis).
- The token is a random 16-byte (128-bit) value from `SecureRandom`. The probe logs only lengths and "hash8" (a short form of the SHA-256 hash); never the token or the full tag id.
- The probe manifest declares no `INTERNET` (`privacy-check` OK).

### Probe built and installed (12 Nov 2026)

- Project: `poc/nfc-probe`, application id `com.fuga.poc.nfc`, disposable, not part of FUGA. Manifest: only `android.permission.NFC`, no INTERNET.
- Intent filter: `NDEF_DISCOVERED` for MIME `application/vnd.fuga.space`. The 12 Nov build used foreground dispatch while open; this changed on 14 Nov (see "Probe defects found and fixed").
- Modes, started with `am start --es mode ...`: READ, REGISTER, REWRITE, WRITE_FOREIGN (`kind` = text, othermime, wronglength, empty), CLONE, DELETE, LIST, RESET, DUMP.
- Log: app-private `files/probe.log`, read with `run-as`.
- Codec re-implemented to match the `NfcTokenCodec` layout: 16-byte `SecureRandom` token, SHA-256, MIME `application/vnd.fuga.space`. Registry in `SharedPreferences` (probe only, not FUGA).
- Helper script `scratch/p8.ps1` is git-ignored (content below).

Limitations of the probe compared with FUGA:

- FUGA has no NFC code yet (Increment F); the probe stands in for FUGA's flow.
- The registry is in `SharedPreferences`, not Room.
- The codec is re-implemented, not the `:domain` one.
- Strings are hard-coded in English.
- `tap_to_draw_ms` starts when the intent is received; the physical tap-to-intent part is not measurable from the app.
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

| Field | As printed on the package | As reported by the phone |
|---|---|---|
| Tag model / chip name | Package: "X10 Etiquetas NFC Ntag 215 Tag Moneda redondo de proximidad"; chip NTAG215 (as printed) | Not reported by name. Phone reports the technologies below. |
| NFC tech list (`Tag.getTechList()`) | n/a | NfcA, MifareUltralight, Ndef |
| NTAG type / memory | NTAG215, 504 bytes (as printed); 13.56 MHz | NDEF type `org.nfcforum.ndef.type2` |
| Capacity in bytes (`Ndef.getMaxSize()`) | n/a | 492 bytes |
| Writable (`Ndef.isWritable()`), can be made read-only | n/a | Writable: true. Can be made read-only: true. Formatable (NdefFormatable): false |
| Form (coin / card / sticker / other) | Coin: white laminated PVC, 25 mm diameter | Not applicable |
| Quantity | 10 | 10 handled; 2 refuse writes (tags 2 and 7) |
| Written before | Never (owner's statement, 12 Nov 2026) | Factory state: formatted with an empty NDEF message, not unformatted (blank tag 9 classified as empty, not as "no NDEF"). Tag id length: 7 bytes (the id itself is never recorded). |

Inventory source: the owner (12 Nov 2026) and the probe (14 Nov 2026). The printed values are claims on the package; the right column is what the phone reported.

### Tag map (14 Nov 2026)

| Tag | Use in the session |
|---|---|
| 1 | Space A |
| 2 | Defective: reads fine, refuses every write (3 attempts) |
| 3 | Space B |
| 4 | Foreign contents (text, other MIME, wrong length, empty) |
| 5 | Unregistered valid token (registered as a temporary Space, then the Space was deleted) |
| 6 | Clone of A |
| 7 | Defective: reads fine, refuses every write |
| 8 | Space "Cut" (interrupted-write case) |
| 9 | Blank (factory state, never written) |
| 10 | Wait / retries (Space "Wait") |

## Setup and owner actions

| Item | Original value | Action | Final value |
|---|---|---|---|
| NFC | OFF | The owner turned NFC ON before the session and toggled it OFF then ON once to clear the stale override (case 9) | OFF (`mState=off`, turned off by the owner) |
| Screen lock | Disabled (no lock) | Untouched; the locked-screen case was not run | Disabled (untouched) |
| FUGA / probe installed | Probe installed 12 Nov | Probe rebuilt and reinstalled during the session | Probe kept installed, force-stopped |
| Battery, charging, screen timeout | Screen timeout 1 800 000 ms; battery and charging not recorded | None | Screen timeout 1 800 000 ms |
| Anything else changed | See Device restoration | Airplane mode on for the offline case; Wi-Fi toggled by the owner | See Device restoration |

## Cases

Result column: pass / fail / not measured.

| n | Case | Procedure | Expected | Observed | Result |
|---|---|---|---|---|---|
| 1 | NDEF write of a 128-bit token | Write one MIME record with a random 16-byte token on each tag. Record the record type, the encoding and the encoded NDEF message length | Write succeeds; the message fits `Ndef.getMaxSize()`. Record bytes used and remaining | One MIME record of type `application/vnd.fuga.space`, raw 16-byte payload. Message 45 bytes. Capacity 492 bytes, about 447 bytes remain. 13 successful writes; `write_ms` min 45 / median 134 / max 1266 (the max includes one retry). 7 tags accepted writes (1, 3, 4, 5, 6, 8, 10); tags 2 and 7 refused; tag 9 was left blank (see case 13 and findings) | Pass (on the 7 tags that accept writes; 2 of 10 refuse) |
| 2 | Read back intact | Read the tag; compare all 128 bits with what was written | Identical payload, same length | Read of tag 1 after the write returned a token with the same short hash as the one written (hash8 equal). Read-back in the same connection matched (23 ms) once the probe was fixed | Pass |
| 3 | Rewrite | Overwrite a written tag with a new token; read back | The new token is read; the old one is gone | Tag 1 rewritten as A: write ok (45 bytes, 131 ms), read-back matched, the stored hash was replaced by the new one, and a later read gave the Arrival with the new hash | Pass |
| 4 | Invalid token | Read tags with foreign content | Each classified as invalid format (9.5); no Arrival | Text record: invalid format (`well_known`, 16 bytes). Other MIME type: invalid format (`other_mime`, 45 bytes). Wrong length: invalid format (`wrong_length`, 37 bytes). Empty message: invalid format (`empty`). Blank tag 9: invalid format (`empty`, factory-formatted with an empty message, not unformatted). A local transit card (tech IsoDep and NfcA, no NDEF): invalid format (`no_ndef`, 7 ms). No Arrival recorded in any of them. URL record: not tested | Pass (URL record not measured) |
| 5 | Unregistered valid token | Read a valid token that no Space has registered | Classified as unregistered token (9.5), distinct from invalid format | Tag 5 registered as a temporary Space and read (Arrival); the Space was deleted and the same tag was read again: classified as unregistered, not as invalid format. 2 unregistered classifications in the day | Pass |
| 6 | NFC turned off | Owner turns NFC OFF; try to write and read | A clear message that NFC is off (9.9, 3.6); the rest of the app keeps working | With NFC off, tapping tag 1 did nothing at all (no sound, no dispatch). The probe's own "NFC disabled" message was not observable because the probe was closed. FUGA's message cannot be tested: FUGA has no NFC code yet | Not measured (FUGA message); system behaviour recorded |
| 7 | Read, app open (reader mode) | App in the foreground; hold a written tag | Token reaches the app intact; no system chooser | Reader mode: 81 tag discoveries in the day. Tag 1, 18 reads with the probe open: 13 Arrivals (`read_ms` 22 to 34, classify 59 to 80 ms, one at 1076 ms) and 5 weak or partial reads reported as an empty message (`read_ms` 647 to 966). No chooser. The first build used foreground dispatch (3 discoveries) and restarted polling during writes (see defects) | Pass (reader mode); weak reads at the edge of range, see finding (c) |
| 8 | Read, app in background | App in the background (Home pressed); hold a written tag | Record what happens: nothing / chooser / app opened | First attempt: nothing happened. The system log showed a stale foreground-dispatch override (a pending intent registered by the earlier build) matched first, and Android 16 blocked the background activity launch. The manifest path was not exercised. After the owner toggled NFC off and on: the system opened the probe by itself through `NDEF_DISCOVERED`, no chooser, token intact (Arrival), also with a third-party video app in the foreground (owner: "it opened our app" both times). 3 tag taps in this configuration, all Arrivals (`read_ms` 30 to 36) | Pass after the override was cleared |
| 9 | Read, app closed (swiped from Recents), `NDEF_DISCOVERED` | Swipe the app from Recents; hold a written tag | Record whether the app opens or is offered, whether the token arrives intact, what the system shows | Closed via Recents: still blocked, twice, even after the process died (the NFC service kept the stale override). After NFC off/on: the system opened the probe through `NDEF_DISCOVERED` with the own MIME type, cold start (process age 164 ms), no chooser, token intact (Arrival, `read_ms` 51), message drawn 378 ms after the intent was received (cold). `TECH_DISCOVERED` / `TAG_DISCOVERED` fallback not needed | Pass after the override was cleared |
| 10 | Read with the screen locked (optional) | Only if the owner sets a lock; app closed | Record the system behaviour | Screen off (no lock set): tapping tag 1 gave nothing, no read. After turning the screen on, the tag opened the probe and recorded an Arrival as before (owner). Lock screen not tested (no lock was set) | Screen off: recorded. Lock screen: not measured |
| 11 | Several tags told apart | Write at least 2 tags; read each; identify by SHA-256 | Each identified correctly; none confused | Tags 1 (A) and 3 (B) read alternately: A 4, B 4, invalid 0, unregistered 0. Owner: always the correct Space. After the restart, 2 more reads of each, also correct. Tag 8 ("Cut") and tag 10 ("Wait") also registered. 4 registered Spaces in total | Pass (4 tags registered, A and B alternated) |
| 12 | Cloned tag (CL5) | Copy the content of one tag to another and read the copy | The copy is accepted (documented limitation CL5, 9.11) | The content of A was copied to tag 6 (write ok, 134 ms, read-back matched). Reading tag 6 gave the Arrival for Space A (one weak read first, 935 ms, reported as empty). NFC is not a security mechanism | Pass (copy accepted, CL5 confirmed) |
| 13 | Interrupted write | Remove the tag during the write | Record the result: error message, tag state, whether a retry works (9.6). No Space saved | Many writes failed midway during the day (tags 1, 2 and 7). Each failure reported a write error and saved no Space; the registry never held a half-saved Space. Tag 1 recovered on a later attempt. The write error appeared 1.9 to 2.9 s after discovery (retry included). A deliberate fast removal on tag 8 was too slow: a write takes about 130 ms, so the tag was written before it was removed (rewritten afterwards). Tags 2 and 7 refuse every write (see finding (e)) | Pass (never half-saved; retry works on a good tag) |
| 14 | Wait times | Try candidate wait times for registration and for reading | Record the values tried and the one that feels adequate; input for the maximum number of Spaces | Registration armed, then the owner waited about 4.9 minutes (293.2 s) before tapping tag 10: the write still happened (2 attempts, 1266 ms). The probe has no timeout, so a tag tapped much later, or the wrong tag, would be overwritten. No value for the wait time was chosen. Maximum number of Spaces: 4 registered without trouble; no limit tested | Recorded; wait time and maximum Spaces: not measured |
| 15 | Time from tap to read | Time from bringing the tag close to the read callback | Record min / median / max in ms | Read time (`read_ms`) over 42 Arrivals: min 22 / median 26 / max 51 ms. The physical tap-to-intent part is not measurable from the app. Weak reads at the edge of range took 647 to 966 ms and returned an empty message | Pass (read time); tap-to-intent not measured |
| 16 | Arrival message latency | Time from the read to the neutral Arrival message on screen (target 2 s in 9.4) | Record min / median / max in ms; compare with 2 s | Intent receipt to message drawn (`tap_to_draw_ms`), 42 Arrivals: min 63 / median 75 / max 1101 ms (cold start 378 ms). The 2 s target is met. Measured in the probe, not in FUGA | Pass in the probe; FUGA not measured |
| 17 | Read distance and orientation | Find the distance and orientation where reads are reliable, front/back, with and without a case | Record distances and orientations that work and fail | Owner: reliable in contact on the back of the phone near the camera. About 1 to 2 cm: intermittent. 4 to 5 cm: no read. Front: no read. All with the phone case on. Without the case: not tested | Pass (recorded; without case not measured) |

### Extra rows (not numbered in the plan)

| Case | Observed | Result |
|---|---|---|
| Airplane mode (offline validation) | After the restart, airplane mode on (the owner checked that NFC stayed on): 4 reads gave correct Arrivals (A and B alternating), 1 weak read gave an empty message. Airplane mode back to 0. No network needed to validate a tag | Pass |
| Restart (force-stop and relaunch) | The registry was kept: 3 Spaces listed with their hashes only, in the same state as before | Pass |
| Incompatible card (a local transit card) | Tech IsoDep and NfcA, id length 4, no NDEF, max size -1. Classified as invalid format (`no_ndef`) in 7 ms. Only the tech list and the id length were logged, never the id | Pass (FUGA should say "this is not a FUGA Space tag") |
| Deleting a Space | The deleted Space's tag became "unregistered", distinct from invalid format | Pass |

## Session script (as prepared; the executed order differed)

The prepared script below was not followed round by round: the order changed because of the defects found. The numbering R1 to R17 of the working notes does not match this table row by row; the Cases table above is authoritative. Tags were numbered 1 to 10 with tape; tag 10 for retries; tag 9 blank until read.

### Round 1 (owner text, kept verbatim, Spanish)

> PoC-8, ronda 1: etiqueta en blanco y primer registro
> La sonda "FUGA NFC probe" está abierta en el teléfono (si no, ábrela desde el cajón de apps).
> Numera las etiquetas del 1 al 10 (con marcador o un papelito debajo). La 10 queda para reintentos.
> Activa NFC en los ajustes rápidos. La sonda debe pasar a "NFC: enabled".
> Etiqueta en blanco: acerca la etiqueta 9 al teléfono, sin escribirla todavía. Mantenla unos 2 segundos y retírala. La sonda debe mostrar que no es válida. Así pruebo el caso de etiqueta sin formato.
> Cuando termines, elige "Listo" y paso a escribir la etiqueta 1.
> ¿Dónde está la antena NFC? En la mayoría de Motorola está detrás, a media altura, cerca de la cámara. Si no la detecta, mueve la etiqueta despacio por la espalda del teléfono y dime dónde funcionó.

Round 1 result: the probe classified blank tag 9 as invalid format, reason empty (factory-formatted with an empty NDEF message). The probe logged "disabled" at discovery and "enabled" right after because the NFC state was refreshed only on resume (NFC was turned on while the probe was in the foreground). The owner reported that the tag was detected; the antenna position was not specified in that round.

### Rounds R2 to R17 (prepared plan)

| Round | What the owner does | Orchestrator commands | Record | Cases |
|---|---|---|---|---|
| R2 | Register tag 1 as Space A; read it back 5 times; try distances and orientations | `-Mode REGISTER -Name A -Tail 10`, then `-Mode READ -Tail 10` after each tap | Write result, bytes, read-back, times, success rate, distances | 1, 2, 7, 15, 16, 17 |
| R3 | Register tag 2 as Space B; alternate reads | `-Mode REGISTER -Name B`, then `-Mode READ` | Which Space each tap identified | 11 |
| R4 | Rewrite tag 1 | `-Mode REWRITE -Name A`, then `-Mode READ` | New hash read, old hash gone | 3 |
| R5 | Invalid formats on one tag, each followed by a read; blank tag 9 | `-Mode WRITE_FOREIGN -Kind ...` then `-Mode READ` | Classification of each | 4 |
| R6 | Valid but unregistered token | `-Mode REGISTER -Name Temp`, `-Mode DELETE -Name Temp`, `-Mode READ` | Unregistered vs invalid | 5 |
| R7 | Clone | `-Mode READ`, `-Mode CLONE`, `-Mode READ` | The copy is accepted | 12 |
| R8 | Interrupted write | `-Mode REGISTER -Name ...` and pull the tag | Error, tag state, retry | 13 |
| R9 | Probe in the background, tap | `-Mode READ`, tap, read the log | What happens | 8 |
| R10 | Probe closed from Recents, tap | Log read only | Whether the probe opens | 9 |
| R11 | Screen off (lock only if the owner sets one) | Log read only | System behaviour | 10 |
| R12 | Restart | `-Mode LIST`, `-Mode READ` | Registry kept | restart |
| R13 | Airplane mode | `-Mode READ` | Offline validation works | offline |
| R14 | NFC off | `-Mode READ` | Nothing happens | 6 |
| R15 | Optional incompatible card | `-Mode READ` | Tech list and id length only | incompatible tag |
| R16 | Wait times | `-Mode REGISTER -Name Wait` | Delays tried | 14 |
| R17 | End: DUMP, NFC off, restore | `-Mode DUMP`, read the log | Final state | all |

## Metrics

From the probe log of 14 Nov 2026 (667 lines, from the first app start of the day; no 32-character hexadecimal token or full tag id found in the log):

- Tag discoveries: reader mode 81; `launch` (the system opened the closed or background probe through `NDEF_DISCOVERED`) 5; foreground dispatch 3 (old build).
- Classifications: 69 in total. ARRIVAL 42, UNREGISTERED 2, INVALID_FORMAT 25. Of the 25 invalid, 9 are "empty" with `read_ms` above 500 ms (weak or partial reads at the edge of range); the other 16 are genuine (blank tags, foreign contents, the no-NDEF card).
- Read time, ARRIVAL (n=42): min 22 / median 26 / max 51 ms.
- Intent receipt to message drawn, ARRIVAL (n=42): min 63 / median 75 / max 1101 ms; cold start 378 ms. Target 2 s met (in the probe).
- Successful writes: 13. `write_ms` min 45 / median 134 / max 1266 ms (the max includes one retry). Write errors: 7. Automatic retries: 5.
- Capacity: message 45 bytes; capacity reported 492 bytes; about 447 bytes remain.
- Tags told apart without error: 2 alternated 4 and 4 times, plus 2 more registered (4 Spaces), none confused.
- Defective coins: tags 2 and 7 read but refuse every write (2 of 10).
- Reads of tag 1 with the probe open (n=18): 13 Arrivals, 5 weak reads reported as empty.
- Closed or background app: manifest `NDEF_DISCOVERED` worked after the stale override was cleared; no chooser; cold start 378 ms.

## Probe defects found and fixed during the session

1. **Foreground dispatch restarted polling.** Every tag discovery made the probe pause and resume, which disabled and re-enabled foreground dispatch around the tag and restarted polling during the write. Two writes failed after about 2 to 3 s. Fix (14 Nov): reader mode instead of foreground dispatch, plus one write retry with the error logged.
2. **Stale cached read-back.** With reader mode, the write succeeded (138 ms) but the read-back returned stale data and the registration was reported as failed although the tag held the right token (a later read showed the same hash). Fix: read back in the same connection, with a raw `MifareUltralight` read as fallback; the first Space was then saved correctly.
3. **Retry counter.** The retry was logged, but the register line still said one attempt (a counter bug in the probe). Not fixed; the log lines `write_retry` are authoritative.

## Findings for FUGA

(a) **Use reader mode only while FUGA is visible and never leave a foreground-dispatch override registered.** A stale override pending intent survived even the death of the process, and Android 16 blocked the background launch (BAL) until the owner toggled NFC off and on. Proposed as D15-N1 (decisions.md).

(b) **Rely on the manifest `NDEF_DISCOVERED` filter for a closed or background app.** It worked on the reference device with no chooser, also with another app in the foreground.

(c) **A weak or partial read returns an empty message slowly (above 500 ms).** FUGA must show "could not read, hold the phone still on the tag" instead of "invalid format", and distinguish a truly empty or blank tag (fast read, 2 to 16 ms) from a weak read.

(d) **Registration UI.** An explicit "waiting for the tag" state, a cancel action and a timeout (value `[PENDING]`), which tag and which name are being written, and "not saved" on failure. The owner read the probe's "mode set" text as "already registered". One automatic retry of the write.

(e) **Some coins refuse writes (2 of 10).** Test each tag during registration (write plus verify) and tell the person to try another tag.

> Note, 15 Nov 2026: in FUGA's own F2 flow, tag 2 accepted a write and passed verification; the PoC-8 classification of tags 2 and 7 may be affected by the probe defects of that day (hypothesis, not verified; tag 7 not re-tested).

(f) **The read-back right after a write can return cached data.** Verify in the same connection, with a raw fallback.

(g) **NFC position.** Back of the phone, near the camera, in contact. Mention it in onboarding and in the Spaces help.

(h) **FUGA stores only the SHA-256.** The probe confirmed a hash-only registry and no token or id in the log. Validation works offline (airplane mode).

## Limitations

- Single device (Motorola edge 60 fusion), single Android version, single tag model.
- Phone case on for every test; without the case not tested.
- The probe is not FUGA. The results about FUGA's own flow must be re-checked when task 9 is built.
- Lock screen not tested (no lock set).
- Small n for several rows (for example 2 tags alternated, 3 background taps, one 4.9-minute wait).
- Tap-to-intent time not measurable from the app. FUGA's NFC-off message not measurable yet.
- Cold-start and closed-app behaviour of FUGA itself may differ from the probe (task manager state, process priority).
- NFC is not a security mechanism. An Arrival proves proximity to a tag only. Tags can be cloned (CL5, confirmed).

## Success and failure criteria (copied from `poc-plan.md`, labelled proposal, to be approved)

- **Success (proposal, to be approved).** Reliable write and read with the app open; the 128-bit token fits the tags in hand; the closed-app behaviour is documented, whatever it is.
- **Failure.** Write or read is unreliable with the available tags, or the token does not fit.
- **Impact if it fails and fallback.** Without closed-app reading, the Arrival is only recorded with FUGA open and the demo adapts (open FUGA before bringing the phone close). If the token does not fit, shortening it below 128 bits needs the approval of the owner (9.2); an alternative is another tag type.

## Verdict

**Proposal (provisional, to be approved by the owner): success criterion met.** Write and read are reliable with the app open, in reader mode, on every coin that accepts writes (2 of 10 refuse; a per-tag test at registration handles this). The 45-byte message fits the 492 bytes reported. The closed-app and background behaviour is documented and works through the manifest `NDEF_DISCOVERED` filter once no stale foreground-dispatch override exists. The fallback "open FUGA before bringing the tag close" stays documented as a fallback. Nothing is closed by this verdict.

## Device restoration

| Setting | Original | Final |
|---|---|---|
| NFC | off | off (`mState=off`, turned off by the owner) |
| Airplane mode | 0 | 0 |
| Wi-Fi | not recorded (the owner toggled it himself during the offline case) | on (`wifi_on=1`) |
| Font scale | 1.0 | 1.0 |
| Night mode | yes | yes |
| Rotation | 0/0 | 0/0 |
| Accessibility | null / 0 | null / 0 |
| Locale | es-US | es-US |
| Do not disturb (zen) | 0 | 0 |
| Low power | 0 | 0 |
| Stay awake | 0 | 0 |
| Screen-off timeout | 1 800 000 ms | 1 800 000 ms |
| Screen lock | disabled (untouched) | disabled (untouched) |
| FUGA usage default, background default, battery whitelist | default, default, 0 | default, default, 0 |
| Probe | installed 12 Nov | force-stopped, kept installed; registry holds 4 Spaces (A, B, Cut, Wait), hashes only |
