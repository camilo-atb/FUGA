# Estado de entrega de FUGA (28 nov 2026, actualizado el 29 nov 2026)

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
- Verificado en la ronda autorizada 5 a 16 (29 nov 2026, por adb y XML, build `cde8c1b`): Rato manual (empezar, línea "Desde <hora>" en minutos, una sola acción primaria, ruta del Rato activo), persistencia tras `force-stop` con el tiempo creciendo en minutos, terminar con el botón (mensaje breve sin "Listo": duración aproximada de 3 s implementada, medición física exacta pendiente; fila cerrada con `ended_by = MANUAL`), Historial con duración en el contrato oficial de tres líneas (D32-N7, aprobado provisionalmente para la entrega el 29 nov 2026: "Rato", la Intención, "Tiempo: N min"), Rato activo ausente del Historial, Pausa de 15 min desde Ajustes y su cancelación, textos fijos de límites, estructura a fuente 2,0, Claro/Oscuro y Bosque/Mar, y el cambio del chip de detección con las escalas de animación en 0. Detalle en `docs/validation/final-device-round.md` (sección "Ronda autorizada 5 a 16").
- **VERIFIED en el Motorola (29 nov 2026, por adb y XML)**: inicio manual del Rato, cierre con botón, persistencia tras cerrar la app (`force-stop`) e Historial con duración (tres líneas). La duración exacta del mensaje breve (aproximada de 3 s) no se midió con cronómetro.
- **Siguen PENDIENTES (propietario, en el teléfono)**: (1) flujo NFC: Llegada con oferta de Rato, cierre con la misma etiqueta y antirrebote (el NFC no se puede encender por adb ni tocar la etiqueta desde aquí); (2) TalkBack; (3) Invitaciones suspendidas durante un Rato (umbral de la app observada de 15 min, Demo apagado); (4) "Más tarde" y "Ahora no"; (5) juicio visual y de movimiento (Bosque y Mar, fuente 200 %, animación 0, jerarquía N8, criterios F2 a F11); (6) cierre automático a 12 h. Es el contenido de los bloques BLOCKED de la ronda, con instrucciones para el propietario.
- **Notas del teléfono tras la ronda del 29 nov**: `accelerometer_rotation` quedó en 0, el valor con el que empezó la ronda (en la ronda del 28 nov estaba en 1). El motivo mostrado de la detección detenida cambió al texto neutro (antes decía "El sistema detuvo la detección"; tras detenerla a mano, el texto es el neutro, sin motivo).

### Resumen de validación (sin nada inventado)

| Nivel | Qué cubre |
|---|---|
| **VERIFIED PC** | Pruebas de `:domain` y `:app`, `assembleDebug`, `assembleRelease` (sin firmar), lint y `check-privacy.ps1` (tabla de arriba). Lista de permisos del APK release sin firmar: sin INTERNET (`aapt2 dump permissions`, 29 nov 2026). |
| **VERIFIED dispositivo** | Cadena central (antes de la ronda). 28 y 29 nov 2026, por adb y XML: instalación, migración a la versión 9, selectores de Tema y Paisaje, sin "Visita" en la interfaz, inicio manual del Rato, cierre con el botón, persistencia tras `force-stop`, Historial en el contrato de tres líneas, Pausa de 15 min, textos fijos de límites y estructura a fuente 2,0. |
| **PENDIENTE (propietario)** | NFC con Rato (Llegada, oferta, cierre con la misma etiqueta), antirrebote, Invitaciones suspendidas durante un Rato, "Más tarde" y "Ahora no", TalkBack, juicio visual y de movimiento, cierre automático a 12 h. |

Comportamiento del Historial aprobado provisionalmente para la entrega (29 nov 2026, D32-N7): un Rato manual es una fila de tres líneas (tipo, Intención, "Tiempo: N min"); un Rato iniciado desde NFC se ve en la fila de la Llegada, con el Espacio y la duración, sin fila duplicada; un Rato con Espacio cuya Llegada se purgó muestra el nombre del Espacio en la segunda línea.

### Ronda manual guiada del propietario

Vacía. La rellena el propietario después de probar en el Motorola (instrucciones en `docs/validation/final-device-round.md`). Resultado: `pendiente`, `OK` o `FALLA`. Evidencia: captura, nota o ruta del archivo.

| Id | Prueba | Resultado | Evidencia |
|---|---|---|---|
| M1 | NFC encendido en el teléfono | pendiente | |
| M2 | Llegada con una etiqueta registrada, luego "Empezar un rato" | pendiente | |
| M3 | Terminar el Rato con la misma etiqueta (sin Llegada nueva) | pendiente | |
| M4 | Antirrebote: dos toques en menos de 5 s no empiezan ni terminan nada | pendiente | |
| M5 | Invitaciones suspendidas durante un Rato, con Demo activado | pendiente | |
| M6 | "Más tarde" y "Ahora no" en una Invitación real | pendiente | |
| M7 | TalkBack y apariencia (Bosque y Mar, claro y oscuro, fuente 2,0) | pendiente | |

## PENDIENTE

| Elemento | Estado y nota |
|---|---|
| Logo e ícono adaptativo | Bloqueado hasta que el propietario apruebe un logo. |
| Splash propio | `core-splashscreen` no está aprobada como dependencia. Alternativa sin dependencia: un tema de arranque con `windowBackground`. |
| Keystore y APK firmado | `docs/release-signing.md`. No se crea keystore sin el propietario. Instalar el release sobre el debug exige desinstalar y borra los datos del teléfono. |
| APK de `:demo-feed` | Módulo `:demo-feed` (`com.fuga.demofeed`, versión 0.1.0, sin configuración de firma ni permisos). Hay que construirlo y firmarlo con la misma clave (`docs/release-signing.md`, "Demo feed APK"). Recomendación: adjuntarlo a la Release. **Decisión del propietario.** |
| Limpieza de datos de demo | `docs/demo-data-cleanup.md`. Requiere la aprobación del propietario. |
| Vídeo de menos de 3 min | `docs/demo-video-script.md` (actualizado con el Rato). Falta grabar, editar y subir. |
| GitHub Release | Faltan los dos APK firmados (`fuga-1.0.0.apk` y `fuga-demo-feed-0.1.0.apk`) y la subida. Pasos en `docs/release-devpost-checklist.md`; plan por días en `docs/delivery-checklist.md`. |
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
- Las capturas y la validación visual dependen del ojo del propietario; el contraste es un cálculo, no una medición en pantalla.
- Sin INTERNET: no hay actualizaciones, respaldo ni sincronización.

## Estado de limitaciones para Devpost (solo limitaciones ciertas, tono neutro, listas para copiar)

Cada línea se puede quitar cuando el propietario la compruebe en el teléfono. Si una prueba pendiente falla, hay que cambiar la línea, no ocultarla.

### Español

- FUGA se probó en un solo dispositivo (Motorola Edge 60 Fusion, Android 16). El comportamiento en otros teléfonos, sobre todo el ahorro de batería de cada fabricante, no se conoce.
- La Llegada registra que el teléfono estuvo cerca de una etiqueta NFC. No prueba ninguna actividad, y una etiqueta se puede clonar. NFC no es un mecanismo de seguridad.
- El flujo completo del Rato con una etiqueta NFC (oferta al llegar, cierre con la misma etiqueta, antirrebote) está cubierto por pruebas automáticas, pero no se ha comprobado todavía en el teléfono. Sí se comprobó en el teléfono el inicio manual, el cierre con el botón, la persistencia tras cerrar la app y el Historial con la duración.
- TalkBack se revisó con pruebas automáticas de semántica, pero no se ha recorrido en el teléfono con TalkBack encendido.
- El cierre automático de un Rato a las 12 h se evalúa al abrir la app y al leer o escribir el Rato. No hay servicio, alarma ni notificación para el Rato. Este cierre solo se probó con pruebas automáticas.
- Hay dos paisajes de color (Bosque y Mar). La búsqueda de apps y la reflexión semanal no están construidas.
- La base de datos local no está cifrada. FUGA no tiene INTERNET, así que no hay copia de seguridad, sincronización ni actualizaciones automáticas; al desinstalar se pierden los datos.
- El build es un APK de prueba sin minificar. Aún no hay logo propio ni ícono adaptativo.
- Cuatro decisiones de diseño siguen abiertas por falta de evidencia en más dispositivos: definición de sesión prolongada (D2), tipo de servicio `specialUse` (D10), exención de batería (D12) e importancia de la notificación (D17).
- FUGA no afirma mejorar la atención ni la salud.

### English

- FUGA was tested on a single device (Motorola Edge 60 Fusion, Android 16). Behavior on other phones, especially each manufacturer's battery management, is unknown.
- An Arrival records that the phone was near an NFC tag. It does not prove any activity, and a tag can be cloned. NFC is not a security mechanism.
- The full Stay ("Rato") flow with an NFC tag (the offer on arrival, ending with the same tag, debounce) is covered by automated tests but has not yet been checked on the phone. The manual start, ending with the button, persistence after closing the app and the History duration were checked on the phone.
- TalkBack was reviewed through automated semantics tests, but the app has not been walked through on the phone with TalkBack turned on.
- A Stay is closed automatically after 12 hours; this is evaluated when the app opens and when the Stay is read or written. There is no service, alarm or notification for a Stay. This automatic close was tested only with automated tests.
- There are two color landscapes ("Bosque" and "Mar", the same names in both languages). App search and the weekly reflection are not built.
- The local database is not encrypted. FUGA has no INTERNET permission, so there is no backup, sync or automatic update; uninstalling deletes the data.
- The build is an unminified test APK. There is no custom logo or adaptive icon yet.
- Four design decisions stay open because there is no evidence from more devices: the definition of a prolonged session (D2), the `specialUse` service type (D10), the battery exemption (D12) and the notification importance (D17).
- FUGA makes no claim to improve attention or health.
