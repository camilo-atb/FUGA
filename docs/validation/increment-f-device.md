# Increment F, device validation

Reference device: Motorola Edge 60 Fusion, Android 16.

## F1, 15 Nov 2026: Room migration 2 to 3 on the reference device

Measured by the agent. Method: read-only copies of the database before and after `adb install -r` (data not cleared), compared with a script.

**Before**
- `user_version` 2; tables `intention`, `observed_app`.
- 1 active Intention (id 10). The owner created it again the same day, after the test Intentions were deleted.
- 1 observed app with Threshold 15 and that Intention as preferred.
- 0 orphans; `PRAGMA foreign_key_check` empty; `PRAGMA integrity_check` ok.
- NFC off.

**Install**
- `adb install -r`: Success.
- No crash lines for FUGA in logcat.

**After**
- `user_version` 3; tables `intention`, `observed_app`, `space`.
- The Intention row and the observed-app row are byte-for-byte equal to before (same digest of all columns).
- Threshold 15; the preferred Intention is still id 10 and active.
- `space` table is empty and matches the exported schema: `id` AUTOINCREMENT, `name`, `token_hash` BLOB NOT NULL, `intention_id` nullable foreign key ON DELETE SET NULL; unique indexes `index_space_token_hash` and `index_space_intention_id`.
- 0 Space orphans; 0 Intentions with two Spaces.
- `PRAGMA foreign_key_check` empty; `PRAGMA integrity_check` ok.

**Note.** The stored Intention text equals the text the owner wrote in chat except for letter case (normalized comparison true).

## F1, owner checks (15 Nov 2026)

The agent asked the owner to check, on the reference device:
1. Spaces with NFC off: the notice "NFC is off" and the "Open NFC settings" action opening the NFC settings.
2. NFC on and back to FUGA: state on.
3. The copy notice with the approved text ("Una etiqueta se puede copiar. Aquí NFC es una comprobación de cercanía, no una función de seguridad."), the hint about the back of the phone near the camera, the screen-off note and the empty state.
4. Optional: the same texts in English, then back to "Use system language".
5. NFC off at the end.

**Result (owner):** one global statement, "Todo lo vi bien" (all looked fine). Recorded as OK for the checks as reported by the owner in one statement, not per point. Item 4 (English) was optional and was not confirmed separately.

**Device state after the check (agent):** NFC off; app locales empty (system language); font_scale 1.0; auto-rotate 0; accessibility services empty; 0 FUGA crash lines; database as described in "F1 build".

**Tests and checks (agent):** `:domain` 163 and `:app` 162, 0 failures; `lintDebug` 0 errors; privacy-check OK; Room schema `3.json` identity hash `0c956dc26e7ce1db2031e37af7eb2e9a` unchanged.

**Still PENDING for F2:** the Spaces limit message at 5 Spaces (English and Spanish, D15-N2). It cannot be shown before registration exists.

## F1 build

The corrected APK (Spanish notice "Una etiqueta se puede copiar. Aquí NFC es una comprobación de cercanía, no una función de seguridad." and the 5-Space limit) was installed with `adb install -r` (data kept) and verified on 15 Nov 2026. After the install: `user_version` 3; the Intention and observed-app rows identical to before the migration (same digest); `space` table empty; `foreign_key_check` empty; `integrity_check` ok; no FUGA crash lines.

F1 is complete and reviewed by the owner. F2 (registration with real tags) and F3 (editing and `NDEF_DISCOVERED`) are not started; work stops for the owner's review before F2.

## F2, 15 Nov 2026: registration with real tags

Reference device: Motorola Edge 60 Fusion, Android 16. F2 build installed with `adb install -r` (data kept). Tag identifiers, tokens, hashes and the Intention text are not recorded here.

### Before the tests: device housekeeping
At the owner's request to remove unused test apps, the agent listed four FUGA packages. With the owner's choice it uninstalled the two disposable probes: `com.fuga.poc.nfc` (PoC-8 probe; it reacted to the same MIME type and held 4 test hashes) and `com.fuga.poc.usage` (PoC-1 and PoC-2 probe; it still had usage access granted). Kept: `com.fuga.app` and `com.fuga.demofeed` (needed by the detection chain and the demo, D24). The probe source in `poc/` and `poc/results` stay in the repository.

### Round 1 (owner)
1. Form: OK.
2. "Waiting for NFC tag" with the name, the camera hint and Cancel: OK.
3. Cancel ("Registration cancelled. Nothing was written."), then tag 1 brought close: nothing registered. OK.
4. Timeout after 30 s with Retry: OK.
Database after round 1: 0 Spaces.

### Bug F2-B1 (found on the device, fixed in code)
After Retry, tag 1 gave "This tag could not be registered... Try another tag" together with the system toast "no supported app for this NFC tag". System NFC log: reader mode enabled (flags 15), FUGA received the tag, 92 ms later FUGA disabled reader mode (flags 0), "Tag lost", then the system dispatcher handled the tag (no app matched). Cause: the controller wanted reader mode only while the registration was in `WaitingForTag`, so the switch to `Writing` disabled it during I/O. Nothing was written.
Fix: reader mode follows the Spaces screen visibility (requirement 9.21), and the manager never cycles disable/enable when already enabled. Tags arriving while no registration waits are ignored. Tests added.

### Bug F2-B2, finding F2-1 (found on the device, fixed in code)
With the F2-B1 fix, two attempts with tag 1 still ended in "Try another tag". The owner then held the tag still and it saved. System log of the first failed attempt: the RF field was lost about 300 ms after detection while FUGA was doing I/O, and the automatic retry could not reach the tag. For the second failed attempt the log shows a tag contact with no FUGA I/O; probably it happened while the failure message was shown (tags are ignored then). This is not confirmed.
Fix: presence-based classification. If the tag cannot be reconnected after an I/O failure, it is a weak contact (`TAG_LOST`: "hold the phone still", same token, keep waiting). Only a tag that is still reachable and refuses the write or the verification twice in one contact is reported as defective. Pure `PresenceClassifier` plus tests.

### Round 2 (owner, after the fixes)
Steps 5 to 7, tag 1 held still: "Space saved: Mesa de lectura." No system toast. Database: 1 Space, name 15 characters, `token_hash` BLOB of 32 bytes, linked to the owner's Intention (id 10). No 16-byte blob (the token) in any table. Reader mode stayed on during the write (system log).

### Round 3 (owner)
- Step 8: tag 2 (recorded as defective in PoC-8) held still: "Space saved: Prueba 2." It wrote and passed the read-back verification (a Space is saved only after verification). The defective path was NOT reproduced on the device. Hypothesis only: PoC-8 marked tags 2 and 7 as refusing writes on a day when the probe had two defects (foreground dispatch restarting polling during writes; a stale cached read-back reported as failure), so tag 2 may not be defective. Not verified.
- Step 9: tag 3 registered OK (saved during step 11 under the name "Repetida").
- Step 10: tag 1 again with the name "Repetida": "This tag is already registered as a Space. Nothing was written." No duplicate.
- Step 11: weak read. Tag 3 passed quickly; the contact still lasted more than 1 s (system log 1.3 to 1.5 s) and it saved. The weak-read path was NOT reproduced on the device (covered by JVM tests). A real mid-I/O loss was observed in round 2 before the F2-1 fix.
- Step 12: no foreground dispatch (source test: no `enableForegroundDispatch` under `app/src/main`); no INTERNET. `aapt2` permissions: `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC` (plus the androidx.core library's private `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`). No "no supported app" toast after the fix.

### Results, steps 1 to 12
| Step | Check | Result |
|---|---|---|
| 1 | Registration form | OK |
| 2 | Waiting state: name, camera hint, Cancel | OK |
| 3 | Cancel writes nothing; a later tag is not registered | OK |
| 4 | Timeout after 30 s with Retry | OK |
| 5 | Tag 1 held still: Space saved | OK (after F2-B1 and F2-B2 fixes) |
| 6 | No system "no supported app" toast | OK |
| 7 | Database: hash only, 32 bytes, linked Intention, no token | OK |
| 8 | Defective tag path (tag 2) | NOT REPRODUCED (tag 2 saved) |
| 9 | Second tag registered (tag 3) | OK |
| 10 | Same tag again: refused, no duplicate | OK |
| 11 | Weak read path | NOT REPRODUCED (covered by JVM tests) |
| 12 | No foreground dispatch, no INTERNET, permission list | OK |

Owner decision: close F2 with steps 8 and 11 documented as not reproduced on the device. The 5-Space limit message is not tested on the device yet (needs F3 to create all cases).

### Database at the end (read-only check)
- 3 Spaces: "Mesa de lectura" (tag 1, linked to the owner's Intention), "Prueba 2" (tag 2, no Intention), "Repetida" (tag 3, no Intention). The names are test names, kept for the owner to rename or delete in F3.
- Every `token_hash` is 32 bytes; 0 duplicate hashes; 0 Intentions with two Spaces.
- The owner's Intention and the observed app (Threshold 15, preferred Intention) are unchanged.
- `PRAGMA foreign_key_check` empty; `PRAGMA integrity_check` ok; 0 FUGA crash lines.

### Device state at the end
NFC still ON (the agent cannot switch it off through adb; `svc nfc disable` had no effect), so the owner turns it off. font_scale 1.0; auto-rotate 0; accessibility services empty.

### Tests and checks (agent)
`:domain` 211 and `:app` 216, 0 failures; `lintDebug` 0 errors; privacy-check OK; Room schema `3.json` identity hash `0c956dc26e7ce1db2031e37af7eb2e9a` unchanged.

### Open items
- Verify a truly defective tag (try tag 7) on the device.
- Verify a weak read at the edge of range (1 to 2 cm, not in contact) on the device.
- The weak-read time boundary stays `[PENDING: PoC-8 follow-up]`.
- Cancel is not available once the write has started (design choice: the write is not interrupted).
- An Activity recreation (rotation) during the wait cancels it (nothing written).
- The limit message at 5 Spaces is checked with F3.
- Tasks 9.1, 9.2 and 9.4 stay unticked (F3 not built); 9.6 stays unticked (device-only checks 8 and 11 not reproduced). D2, D10, D12 and D17 stay OPEN.

F2 is closed. Next: F3 after the owner's review.
