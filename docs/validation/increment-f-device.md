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
