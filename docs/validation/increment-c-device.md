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

## 9 Nov 2026 re-check
- Build: HEAD `1e33bab`, versionName 0.1.0, same device and method as the Increment B re-check. `pm clear com.fuga.app` was run before the onboarding walk (allowed; FUGA's own data only). Language Spanish.
- Nothing in product code was changed.

| Check | Observed | Result |
|---|---|---|
| Welcome (step 1) | "Paso 1 de 5", welcome text, privacy line ("no tiene cuentas y no se conecta a internet"), "Empezar" and "Configurar más tarde". | Pass |
| Usage access (step 2) | Explanation with "Continuar" and "Omitir este paso", then the request screen with "Acceso al uso: No concedido". The link opened `Settings$AppUsageAccessSettingsActivity`; Back returned to FUGA, still "No concedido". `appops set GET_USAGE_STATS allow` while FUGA stayed in the foreground did not change the text (the state is read on resume); after Home and returning it advanced. Then restored to `default`. | Pass |
| Notifications (step 3) | "Notificaciones: No concedido". The button opened the real system dialog ("¿Permitir que FUGA te envíe notificaciones?"). "No permitir": still "No concedido", message "La solicitud se rechazó o no se pudo completar…" and a button to notification settings (opened `Settings$AppNotificationSettingsActivity`, Back returned). `pm grant`, then Home and return: "Concedido". `pm revoke` restored it: `dumpsys package` shows `granted=false, flags=[USER_SENSITIVE_WHEN_GRANTED|USER_SENSITIVE_WHEN_DENIED]`, identical to the original, so this revoke set no extra flags. | Pass |
| Skip a step | "Omitir este paso" on step 3 went to step 4 (Battery) without blocking. | Pass |
| Battery (step 4) | Explanation, then "Exención de batería: No concedido". The link opened the system battery optimisation list (`Settings$spa.SpaActivity`, "Todas las aplicaciones"); Back returned. | Pass |
| Close mid-onboarding | On step 4's request screen `am force-stop`, then relaunch: onboarding resumed at step 4 (explanation screen), not at step 1. Step 3 was skipped and not offered again. Explicit decision to note: resume goes to the first step not yet answered, skipped steps count as answered. | Pass |
| Intention step (5) and finish | "¿A qué te gustaría volver?" with "Crear una Intención" and "Omitir por ahora"; skip leads to "Todo listo" and "Ir a Inicio" ("Nada de esto es obligatorio"). | Pass |
| Home, usage default | "La detección está inactiva" + "Abrir ajustes de acceso al uso", "Ninguna app seleccionada", "Las notificaciones están desactivadas", Battery card. Never "Activa". | Pass |
| Home, usage allowed | After a fresh install (no `pm clear`), usage allowed: "Detección detenida / La detección aún no se ejecuta en esta versión de FUGA…". Never "Active" (no service exists). See issue 1 for the other observation. | Pass |
| "No active intention" card | "Ninguna Intención activa" + "Crear una Intención" on Home (seen once notifications were granted and the list was scrolled). | Pass |
| Links on Home | Usage access: `AppUsageAccessSettingsActivity`; notification settings: `AppNotificationSettingsActivity`; battery list: `spa.SpaActivity` (optimisation list); app details ("Abrir ajustes de la app", restricted state): `spa.SpaActivity` app page. Each time Back returned to FUGA's `MainActivity`. | Pass |

### Issues
| # | Severity | Issue | Status |
|---|---|---|---|
| 1 | Low, unexplained | In the session after `pm clear`, with usage allowed and `RUN_ANY_IN_BACKGROUND` at `default`, Home showed "Ajuste de segundo plano restringido" (the app reads `ActivityManager.isBackgroundRestricted`). With `RUN_ANY_IN_BACKGROUND allow` set explicitly it showed "Detección detenida", and on a fresh `install -r` with the same default it also showed "Detección detenida". So the app followed the system value each time; the cause of the system value in that one session is not known (suspects: `pm clear` or the earlier `pm grant`/`pm revoke`). Not reproduced. | Open: the owner should look at Ajustes > Apps > FUGA > Batería if a "restringido" notice ever shows on a normal install. |
| 2 | Info | The Notifications request screen goes back to its explanation page after the permission is revoked and the app returns (state is re-derived). Expected. | None |
| 3 | Info | My first scripted tap on a heading with the same text as a button hit the heading (no dialog appeared). The tests were repeated on the button. Tool problem only. | None |

### Not verified / needs the owner
Spoken TalkBack output on the onboarding screens (same steps as the Increment B sheet), the real heads-up look of notifications (not part of Increment C), subjective legibility. The onboarding at 200 % font was not walked this time.
