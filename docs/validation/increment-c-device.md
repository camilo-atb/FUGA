# Increment C device validation (8 Nov 2026)

Device: Motorola edge 60 fusion, Android 16 (API 36), device language Spanish, USB connected, night mode on.
Build: `:app:assembleDebug` after the final code change (commit state: uncommitted). Method: `adb`, `uiautomator dump` texts, `adb input tap`. Nothing was simulated in the app: every state below was read from the system by `PermissionChecker`.

## What is visible
- First launch: onboarding, one screen per step: Welcome, Usage access (explanation, then request), Notifications (explanation, then request), Battery (explanation, then request), "What would you like to get back?", Finish. "Set up later" and back leave the flow without blocking the app.
- Home: heading, then notices from the pure `HomeStateReducer`: Continue setup (if a step is open), detection state (text), No apps selected, Notifications off, Battery (optional), No active Intention. All buttons open real system screens or real app screens.
- No start button exists, because there is no service. Detection reads "Detection stopped" with "Detection is not running yet in this version of FUGA".

## Real states observed
| Situation | Shown |
|---|---|
| Usage request screen, before granting | "Acceso al uso: No concedido" |
| "Open usage access settings" | System page `AppUsageAccessSettingsActivity` for FUGA opened (package data form works). Back without granting: still "No concedido" |
| `appops set GET_USAGE_STATS allow`, app brought back | "Concedido" (state read on resume) |
| Home, usage allowed, no service | "Detección detenida" + not-running text + "Ninguna app seleccionada" |
| Home, usage default (original mode) | "La detección está inactiva" + action to usage access |
| Home, `RUN_ANY_IN_BACKGROUND deny` + usage allowed | "Ajuste de segundo plano restringido" + "Abrir ajustes de la app" (`isBackgroundRestricted` works on API 36) |
| Notifications step, before | "Notificaciones: No concedido"; Allow opens the real system dialog |
| Dialog: "No permitir" | Still "No concedido", notice "declined or could not be completed" + button to notification settings; Continue works |
| `pm grant POST_NOTIFICATIONS`, app brought back | "Concedido", Home notice gone |
| Battery step | "Exención de batería: No concedido"; opens the system battery list (Settings SpaActivity); back: unchanged |
| "Crear una Intención" | Leaves to the Intentions placeholder; step stays unresolved; Home shows "Continuar la configuración" |
| Force-stop and cold start mid-onboarding | Resumes at step 5 of 5 (first unresolved) |
| Font scale 2.0, onboarding screen | Text wraps, buttons full width, screen scrolls; nothing clipped (screenshot checked, then deleted) |

## Restored
font_scale 1.0, accelerometer_rotation 0, user_rotation 0, night mode yes (untouched). `GET_USAGE_STATS` back to `default`, `RUN_ANY_IN_BACKGROUND` back to `default`, `POST_NOTIFICATIONS` not granted, app data cleared. Battery exemption and other apps were not touched.

## Checks
- Declared permissions (`aapt2 dump permissions`): `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, plus the Compose self-defined `com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (known since B). No INTERNET.
- `.kiro/hooks/scripts/check-privacy.ps1`: OK.
- `:domain:test` 110 tests green (22 new: Property 28 x3 at 200 iterations, precedence and boundary examples, reducer truth table, onboarding progress). `:app:testDebugUnitTest` 19 green (StringParityTest included).
- Lint: see the final report; 3 warnings before the last fix (`localeConfig` API 33, missing app icon, obsolete SDK_INT check, last one fixed).
- Not run: instrumented tests (`NavigationTest` now marks onboarding finished first), TalkBack, `isBackgroundRestricted` through the system UI path (tested through appops only), PoC-6 timings (60 s / 5 s).

## Issues and notes
- The uiautomator tooling was slow on this device; one run advanced the Notifications step (recorded "not granted") before it could be observed, so that step was re-walked after `pm clear`.
- Home shows the detection state next to "No apps selected" (design says "instead"); see tasks note.
- No `android:icon` yet (lint warning, pre-existing).
