# Estado de entrega de FUGA (28 nov 2026)

Fecha límite: 4 dic 2026, 2:00 p. m. PT. Build de referencia: `cde8c1b`. Detalle del dispositivo en `docs/validation/final-device-round.md`.

## VERIFICADO

### En el PC (sobre `cde8c1b`)

| Comprobación | Resultado |
|---|---|
| `:domain:test` | 334 pruebas, 0 fallos |
| `:app:testDebugUnitTest` | 1028 pruebas, 0 fallos |
| `:app:assembleDebug` y `:app:assembleRelease` | Correctos (el release sale sin firmar) |
| `:app:lintDebug` | 0 errores, 11 warnings (base) |
| `.kiro\hooks\scripts\check-privacy.ps1` | OK (sin INTERNET, sin URLs ni secretos) |

### En el dispositivo (Motorola Edge 60 Fusion, Android 16)

- Verificado antes: la cadena central, detección → Invitación → aceptar → Llegada NFC vinculada → Historial (ver `docs/validation/`).
- Verificado en la ronda final (solo por adb y XML de uiautomator, sin cambiar datos): el build `cde8c1b` se instala y abre sin cierres; la base de datos está en la versión 9 con la tabla `rato` (0 filas) y los conteos esperados; Inicio sin Rato muestra el chip de estado, "Iniciar la detección" y "Empezar un rato"; el selector de Tema (Sistema, Claro, Oscuro) y de Paisaje (Bosque, Mar) cambia y se restauró; no hay "Visita" en la interfaz; los ajustes del teléfono quedaron como estaban.
- **No verificado en el dispositivo**: todo el flujo del Rato (empezar, terminar, etiqueta, antirrebote, persistencia, Invitaciones suspendidas, cierre a 12 h, Historial con duración), TalkBack, aspecto visual en Bosque y Mar, animación 0 y los criterios F2 a F11. Es el contenido de los bloques BLOCKED de la ronda, con instrucciones para el propietario.

## PENDIENTE

| Elemento | Estado y nota |
|---|---|
| Logo e ícono adaptativo | Bloqueado hasta que el propietario apruebe un logo. |
| Splash propio | `core-splashscreen` no está aprobada como dependencia. Alternativa sin dependencia: un tema de arranque con `windowBackground`. |
| Keystore y APK firmado | `docs/release-signing.md`. No se crea keystore sin el propietario. Instalar el release sobre el debug exige desinstalar y borra los datos del teléfono. |
| Limpieza de datos de demo | `docs/demo-data-cleanup.md`. Requiere la aprobación del propietario. |
| Vídeo de menos de 3 min | `docs/demo-video-script.md` (actualizado con el Rato). Falta grabar, editar y subir. |
| GitHub Release | Falta el APK firmado y la subida. |
| README | Añadir enlaces a la Release y al vídeo cuando existan. |
| Formulario de Devpost | Descripción, instrucciones de prueba, enlaces. |
| Repositorio público | Hoy privado. Lo hace el propietario. |
| Bloques BLOCKED de la ronda final | Los ejecuta el propietario, incluido TalkBack. |

## LIMITACIONES a mencionar (solo las ciertas)

- TalkBack no se verificó en el dispositivo (solo pruebas de semántica en JVM).
- NFC no es un mecanismo de seguridad: la Llegada registra cercanía a una etiqueta, no prueba ninguna actividad.
- Probado en un solo dispositivo.
- Los paisajes Páramo y Atardecer, la búsqueda de apps y la reflexión semanal no están construidos.
- El build release no está minificado.
- Las decisiones D2, D10, D12 y D17 siguen abiertas.
- El cierre automático del Rato a las 12 h se evalúa al abrir la app, al leer y al escribir; no hay servicio, alarma ni notificación.
- El Rato no tiene notificación ni cronómetro, ni pausa, ni notas, ni frase semanal.
- El Rato en pantalla no se verificó en el dispositivo (ver arriba).
- Las capturas y la validación visual dependen del ojo del propietario; el contraste es un cálculo, no una medición en pantalla.
- Sin INTERNET: no hay actualizaciones, respaldo ni sincronización.
