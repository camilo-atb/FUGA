# Revisión visual del logo, ícono y splash en el Motorola (D33)

Estado: **PASS (verificado a ojo por el propietario el 1 dic 2026)**. Build debug `0b93084`, APK SHA-256 `683F2DE807C4DFABFBF7D778C975466E7CBD5A683587363D689997894E1D959B`, instalado en el Motorola de referencia. El agente no vio la pantalla; el resultado es la verificación del propietario.

- [x] **PASS. Ícono en el launcher, forma de círculo.** El símbolo (punto de luz violeta y dos crestas verdes sobre fondo `#0E1B20`) se ve entero, centrado y con margen; nada queda cortado.
- [x] **PASS (el propietario aprobó el ícono tal como lo muestra su launcher). Ícono en la forma del tema del teléfono** (cuadrado redondeado, gota u otra). Igual: entero y con margen.
- **N/A. Ícono temático monocromo (Android 13+).** El launcher del propietario no ofrece íconos temáticos; el recurso monocromo existe en el APK (aapt2) pero no se pudo ver. No es un fallo. Criterio original: Con "Íconos temáticos" activado, el símbolo se tiñe de una sola tinta y se reconoce (punto y dos crestas).
- [x] **PASS. Splash al abrir en frío.** Con la app cerrada del todo: fondo `#0E1B20`, símbolo centrado, sin texto, sin animación propia.
- [x] **PASS (sin parpadeo nuevo ni fondo blanco). Transición al tema de la app.** Del splash a la primera pantalla (claro y oscuro) no aparece un parpadeo nuevo ni un fondo blanco. El parpadeo conocido al cambiar de idioma (F13) es otro tema.
- [x] **PASS. Barra superior "FUGA" en Figtree 600.** Sigue mostrando el texto "FUGA" en Figtree 600.
- **Notificaciones: sin cambios.** El ícono pequeño de la notificación no se tocó (círculo simple); cambiarlo es opcional y no se pidió.
- Nota: si algo no gustara, solo cambian recursos (`app/src/main/res/drawable/ic_launcher_*.xml`, `ic_splash_symbol.xml`, `values/colors.xml`); no hay lógica implicada.

## Instalación del 1 dic 2026

Instalación del debug con `adb install -r` (conserva datos) en el Motorola de referencia. Sin desinstalar, sin `pm clear`, sin release ni keystore, sin cambios de código ni de ajustes del teléfono.

- **Commit:** `0b93084` (contiene `c7621b6`, comprobado con `git merge-base --is-ancestor`). `git status --short`: solo `.validation-scratch/` y `assets/` sin seguimiento.
- **APK:** `app/build/outputs/apk/debug/app-debug.apk`, 1 dic 2026 8:37:05 p. m. (`assembleDebug` salió UP-TO-DATE: ya estaba compilado desde estas fuentes). SHA-256: `683F2DE807C4DFABFBF7D778C975466E7CBD5A683587363D689997894E1D959B`.
- **aapt2 (build-tools 37.0.0):**
  - `badging`: paquete `com.fuga.app`, `versionName` 1.0.0, `versionCode` 1, minSdk 29, targetSdk 36; `application-icon` presente (`res/mipmap-anydpi-v21/ic_launcher.xml`).
  - Recursos presentes: `mipmap/ic_launcher`, `mipmap/ic_launcher_round`, `drawable/ic_launcher_foreground`, `drawable/ic_launcher_monochrome`, `drawable/ic_splash_symbol`, `color/ic_launcher_background`, `color/splash_background`, `style/Theme.Fuga.Starting` (con `windowSplashScreenAnimatedIcon` = `ic_splash_symbol` y `windowSplashScreenBackground` = `splash_background`).
  - Manifiesto: `application` con `icon` y `roundIcon`; `MainActivity` con el tema `Theme.Fuga.Starting`.
  - Dependencia: `androidx.core:core-splashscreen:1.2.0` resuelta en `debugRuntimeClasspath`; la cadena `androidx/core/splashscreen/SplashScreen` aparece en 2 de los archivos `classes*.dex`.
  - Permisos (`dump permissions`): `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` (más el permiso interno `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` que añade AndroidX). Sin `INTERNET`.
- **Instalación:** `adb devices` con 1 dispositivo. Antes: versión 1.0.0 (1), `lastUpdateTime` 2026-11-29 10:51:54. `adb install -r`: `Success`. Después: misma versión, `lastUpdateTime` 2026-12-01 20:57:45.
- **Arranque en frío** (`force-stop`, `logcat -c`, `am start -W`): `Status: ok`, `LaunchState: COLD`, `TotalTime` 1191 ms, `WaitTime` 1192 ms. `logcat -d`: sin `AndroidRuntime` ni `FATAL`; solo la línea `Displayed com.fuga.app/.MainActivity +1s191ms`. `MainActivity` es la `topResumedActivity`.
- **Inicio por XML (uiautomator):** hay un nodo con texto `FUGA` en la barra superior (límites [45,170][256,266]) y las etiquetas de navegación Inicio, Intenciones, Espacios e Historial; sin pantalla de error. La captura `scratch/brand-home.png` se guardó como evidencia para el propietario; el agente no la leyó.
- **Datos (copia de solo lectura antes y después):** intention 1, observed_app 2, space 5, invitation_record 9, arrival 13, rato 5, iguales antes y después. El DataStore `fuga_settings.preferences_pb` es idéntico byte a byte (SHA-256 `5048774D58D971201F2CA2621AB1634BB0337FFF94F71A767C428EE28A80466E`).
- **Resultado:** verificado a ojo por el propietario el 1 dic 2026 (ícono en el launcher, forma, splash y transición: PASS). Monocromo: N/A, porque su launcher no ofrece íconos temáticos; el recurso existe en el APK pero no se pudo ver, y no es un fallo.
