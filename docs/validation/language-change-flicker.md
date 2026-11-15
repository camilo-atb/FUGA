# Language change flicker (14 November 2026)

Facts only. Device: reference device, Android 16 (API 36). Related task: 12.3 in `tasks.md`.

## Reproduction

Raw screencaps were taken in a device-side loop, 28 frames per language change, roughly 100 to 150 ms apart. Sampling cannot prove sub-frame blips.

Before the fix, English to Español and system to English each produced exactly one fully black frame (all sampled pixels (0,0,0)). The other frames were the normal navy dark screen. 2 of 2 changes showed it.

## Cause (measured with `logcat -b events`)

`wm_relaunch_resume_activity`, then pause, stop, destroy and create of `MainActivity` within about 50 ms, with focus returning about 225 ms later.

`AppCompatDelegate.setApplicationLocales` makes the system relaunch the Activity because `MainActivity` did not declare `locale` in `configChanges`. The new window shows no content until the first Compose frame, so one frame is black.

Not the cause: Compose recomposition, resource loading, the domain module, or navigation state (the NavHost route is restored). No artificial animation is involved. Mixed-language text was not observed: all strings come from one resource configuration and the Activity is rebuilt as a whole.

## Fix

`android:configChanges="locale|layoutDirection"` on `MainActivity` in `app/src/main/AndroidManifest.xml`.

The Activity is no longer relaunched. Compose reads the new Configuration through `LocalConfiguration` and recomposes in place, so the current screen (Settings) stays.

This applies to API 33 and later (the system LocaleManager respects `configChanges`) and to the AppCompat backport on API 29 to 32 (AppCompat only recreates when the Activity does not handle the change). Only API 36 was verified on the device.

## Tests

`LanguageChangeTest` (Robolectric, 3 tests, updated 14 Nov 2026, third session):
1. es to English to Español keeps the same Activity instance (not destroyed) and gives distinct texts (it failed before the fix with a relaunch and passes after).
2. The resources return different texts per language.
3. es to en to es to the original (system) configuration in a row: same instance, not destroyed, distinct texts, and the final locale equals the system one.

The tests cover the no-relaunch rule and the resource switch, not pixels. The black-frame check and "no mixed texts" are device-only checks. Device verification was done on API 36 only; API 29 to 35 are not verified.

## After the fix, on the device

Three changes (es to English, English to Español, Español to system language) each had 0 black frames out of 28 and no new `wm_relaunch` event. All visible text was in the new language and the Settings screen was kept. The language was restored to "Use system language".

## Limits

- `layoutDirection` is declared although only LTR languages ship.
- A relaunch caused by other configuration changes (font scale, orientation, night mode) is unchanged and out of scope.
- API 29 to 35 were not verified on a device.
