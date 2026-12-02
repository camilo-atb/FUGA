# Estado de entrega de FUGA (28 nov 2026, actualizado el 29 nov 2026)

Fecha límite: 4 dic 2026, 2:00 p. m. PT. Build de referencia: `cde8c1b`. Detalle del dispositivo en `docs/validation/final-device-round.md`.

## Correcciones del 29 nov 2026 (PC y teléfono; todo lo visual NOT VERIFIED ON DEVICE)

Código descongelado solo para tres correcciones aprobadas por el propietario. Detalle en `docs/validation/final-device-round.md` ("Correcciones del 29 nov 2026").

| Corrección | Estado |
|---|---|
| D17, opción B (canal `invitations_v2`, importancia alta, sin sonido ni vibración, migración del canal antiguo) | Implementada y probada en JVM. En el teléfono, VERIFIED por `dumpsys`: el canal nuevo existe con importancia 4, sin sonido ni vibración; el antiguo sigue existiendo (importancia 3), no se borró; permiso denegado sin cierres. VERIFIED a ojo por el propietario el 29 nov 2026: la Invitación asoma unos segundos sin sonido ni vibración, luego queda en la barra, no se repite en la misma sesión y con No molestar solo queda en la barra. D17 CERRADA por el propietario tras esa verificación visual. |
| F4, disco de luz en modo claro (`primario` al 40 % activa y 18 % detenida) | Implementada y probada en JVM (razón de luminancia disco/cielo de unos 1,8:1 activa y 1,3:1 detenida, decorativa). VERIFIED a ojo por el propietario el 29 nov 2026: en claro el disco se ve, más fuerte activa que detenida, tranquilo; oscuro sin cambios. |
| F13, parpadeo al cambiar el idioma (HALLAZGO ACEPTADO, opción A del propietario, 29 nov 2026) | Reproducción exacta del propietario: ocurre solo al pasar de "Idioma del sistema" a English o Español (no de English a Español ni al revés), en Oscuro+Bosque y en Claro. Limitación visual menor asociada a Android: no se observó recreación de la actividad ni fallo interno de FUGA (misma ventana, misma superficie, sin relaunch); la única diferencia es el mensaje del sistema `PackageConfigPersister: App-specific configuration not found`. Causa no establecida. No se prueba ni se implementa la mitigación de `windowBackground`. Sin cambios de código. No va entre las limitaciones principales de Devpost, README ni Release. Detalle en `final-device-round.md`. |

Pruebas en el PC tras las correcciones: `:domain:test` 334 (0 fallos), `:app:testDebugUnitTest` 1036 (0 fallos), `:app:assembleDebug` y `:app:assembleRelease` (sin firmar) correctos, lint 0 errores y 11 advertencias, privacy-check OK. Sin keystore ni APK firmado.

### Decisiones del propietario (29 nov 2026) y estado de la entrega

- **Desarrollo funcional congelado.** Desde aquí solo se tocan documentos.
- **D17 CERRADA y F4 CERRADA.**
- **Canal antiguo `invitations` ("Invitaciones (antiguo)"):** se conserva sin eliminar para esta entrega; sin migraciones ni cambios de canal adicionales.
- **F13, parpadeo al pasar de "Idioma del sistema" a un idioma concreto: HALLAZGO ACEPTADO** (opción A). Limitación visual menor asociada a Android; no se prueba ni se implementa la mitigación de `windowBackground`. No se observó recreación de la actividad ni fallo interno de FUGA; la única diferencia es el mensaje del sistema `PackageConfigPersister: App-specific configuration not found`. Se documenta aquí y en `docs/validation/final-device-round.md`; no va entre las limitaciones principales de Devpost, README ni Release.
- **Decisiones abiertas:** D2, D10 y D12.
- **APK sin firmar (pre-check del 29 nov 2026, solo lectura):** ver `docs/release-signing.md`, sección "Pre-check of the unsigned release APKs (29 Nov 2026)".
- **APK firmados (1 dic 2026, verificación de solo lectura):** keystore creado y respaldado por el propietario (`C:\Users\USER\.fuga-signing\fuga-release.jks`, alias `fuga`, dos copias). Dos APK firmados desde el commit `e278336` (mismo código que la build aprobada `0b93084`), en `C:\Users\USER\fuga-release\`: `fuga-1.0.0.apk` (SHA-256 `9DA8BD1FE04637D897FDA21145B844F5A46C3FF40483F37B9384195BE2D4BDA4`) y `fuga-demo-feed-0.1.0.apk` (SHA-256 `88473D36AD93C93014819F115FEFF6A3B0330871B5039C7228BFC9C9395D8C17`). Mismo certificado (SHA-256 `638fbdd8e898e515e6c80753d4d8031e4270a8d6ed7694b3b75610b71998aa2a`), sin debuggable, sin INTERNET. El `.idsig` no se adjunta. Detalle en `docs/release-signing.md`, "Signed APKs (1 Dec 2026)".
- **Pendiente de confirmación del propietario:** instalación limpia del release firmado (borra los datos del teléfono; no autorizada) y tag y Release `v1.0.0` (el repositorio sigue privado).
- **Siguiente paso:** `docs/delivery-runbook.md` (quién hace qué hasta el 4 dic 2026, 2:00 p. m. PT).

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
- **VERIFIED en el Motorola en la ronda manual guiada del propietario (29 nov 2026, 09:23 a 10:15, build `cde8c1b`; el propietario hizo los toques y miró la pantalla, el agente leyó copias de solo lectura de la base por adb `run-as` y XML de uiautomator)**: flujo NFC del Rato (Llegada con oferta, "Empezar un rato", cierre con la misma etiqueta sin Llegada nueva), antirrebote de 5 s, Invitaciones suspendidas durante un Rato con Demo activado, "Ahora no" y "Más tarde", y la jerarquía visual N8 ("Empezar un rato" tonal secundaria, validada a ojo). Detalle en la tabla M1 a M7 de abajo y en `docs/validation/final-device-round.md`.
- **Siguen PENDIENTES o BLOCKED**: (1) TalkBack (BLOCKED: el propietario decidió no hacerlo por falta de tiempo; sigue como limitación); (2) cierre automático a 12 h (BLOCKED sin cambiar el reloj); (3) escala de animación 0 en lo visual (la luz sin transición y el anillo asentado; BLOCKED); (4) el resto del juicio visual (F2, F5 a F9, F11 y la fuente 200 % a ojo); (5) etiqueta de otro Espacio con un Rato activo (R-7) y la pantalla del Historial con una Llegada con Rato tras el flujo NFC (la duración se vio en la base, la pantalla no se revisó).
- **Hallazgos de la ronda manual, estado final (29 nov 2026)**: el disco de luz del Claro en modo claro (F4) falló en la ronda, se corrigió y el propietario lo verificó a ojo y lo cerró; el parpadeo al cambiar de "Idioma del sistema" a un idioma concreto (F13) es un hallazgo aceptado por el propietario. Ver "Hallazgos de la ronda manual".
- **Notas del teléfono tras la ronda del 29 nov**: `accelerometer_rotation` quedó en 0, el valor con el que empezó la ronda (en la ronda del 28 nov estaba en 1). El motivo mostrado de la detección detenida cambió al texto neutro (antes decía "El sistema detuvo la detección"; tras detenerla a mano, el texto es el neutro, sin motivo).

### Resumen de validación (sin nada inventado)

| Nivel | Qué cubre |
|---|---|
| **VERIFIED PC** | Pruebas de `:domain` y `:app`, `assembleDebug`, `assembleRelease` (sin firmar), lint y `check-privacy.ps1` (tabla de arriba). Lista de permisos del APK release sin firmar: sin INTERNET (`aapt2 dump permissions`, 29 nov 2026). |
| **VERIFIED dispositivo** | Cadena central (antes de la ronda). 28 y 29 nov 2026, por adb y XML: instalación, migración a la versión 9, selectores de Tema y Paisaje, sin "Visita" en la interfaz, inicio manual del Rato, cierre con el botón, persistencia tras `force-stop`, Historial en el contrato de tres líneas, Pausa de 15 min, textos fijos de límites y estructura a fuente 2,0. 29 nov 2026, ronda manual guiada del propietario (adb `run-as` y XML, más lo que el propietario vio y sintió): flujo NFC del Rato (Llegada con oferta, empezar, terminar con la misma etiqueta), antirrebote, Invitaciones suspendidas durante un Rato con Demo, "Ahora no" y "Más tarde", y N8 a ojo. |
| **Hallazgos cerrados o aceptados** | F4 (disco de luz en claro): corregido, verificado a ojo y CERRADO por el propietario. F13 (parpadeo al pasar de "Idioma del sistema" a un idioma concreto): HALLAZGO ACEPTADO, limitación visual menor asociada a Android, sin mitigación. D17: CERRADA. |
| **PENDIENTE / BLOCKED** | TalkBack (BLOCKED, no se hará por falta de tiempo), cierre automático a 12 h (BLOCKED sin cambiar el reloj), escala de animación 0 en lo visual (BLOCKED), resto del juicio visual, etiqueta de otro Espacio con un Rato activo (NOT VERIFIED ON DEVICE). |

Comportamiento del Historial aprobado provisionalmente para la entrega (29 nov 2026, D32-N7): un Rato manual es una fila de tres líneas (tipo, Intención, "Tiempo: N min"); un Rato iniciado desde NFC se ve en la fila de la Llegada, con el Espacio y la duración, sin fila duplicada; un Rato con Espacio cuya Llegada se purgó muestra el nombre del Espacio en la segunda línea.

### Ronda manual guiada del propietario

Realizada el 29 nov 2026, de 09:23 a 10:15, sobre el build `cde8c1b` en el Motorola Edge 60 Fusion (Android 16). El propietario hizo los toques y miró la pantalla; el agente leyó copias de solo lectura de la base por adb `run-as` y volcados XML de uiautomator. Copia previa: `scratch\pre-m-fuga.db` (con wal y shm) y `scratch\pre-m-settings.pb` (09:23); copia final: `scratch\post-m.db` (10:15). Ninguno de esos archivos se versiona. Detalle completo en `docs/validation/final-device-round.md` ("Ronda manual guiada del propietario").

| Id | Prueba | Resultado | Evidencia |
|---|---|---|---|
| M1 | NFC encendido en el teléfono | VERIFIED | Lo encendió el propietario; según su relato, el aviso de NFC apagado desapareció. |
| M2 | Llegada con una etiqueta registrada, luego "Empezar un rato" | VERIFIED | Propietario: vibración breve sentida, anillo visible, tarjeta abajo "Llegada anotada: Mesa de lectura. Solo se anota que estuviste cerca." con "Empezar un rato" y "Solo registrar la llegada" del mismo tamaño; no se cerró sola (siguió abierta más de 10 s; la base muestra 2 min 20 s entre la Llegada 12 a las 09:35:00 y el inicio del Rato a las 09:37:20); no muestra la Intención. Inicio: "En Mesa de lectura desde 9:37 a. m. · Menos de 1 min" y "Terminar el rato". Base: rato 3, `started_by` NFC, `arrival_id` 12, `space_id` 1, Intención del Espacio (N12), copias de nombres guardadas, demo 0. El propietario acercó la etiqueta tres veces (Llegadas 10, 11 y 12 a las 09:33:59, 09:34:42 y 09:35:00, todas a más de 5 s entre sí, cerrando y reabriendo la app): comportamiento correcto, no es fallo. |
| M3 | Terminar el Rato con la misma etiqueta (sin Llegada nueva) | VERIFIED | Mensaje "Rato terminado: 3 minutos en Mesa de lectura", se cerró solo, sin botón "Listo" (según recuerda el propietario); Inicio vuelve a "Empezar un rato". Base: rato 3 `ended_by` NFC a las 09:40:57, 216 s, unclosed 0; sin Llegada nueva (siguen 12). La vibración al terminar no se recuerda (no se exige). El sonido oído es probablemente el del sistema Android al leer NFC; FUGA no reproduce sonidos. |
| M4 | Antirrebote: dos toques en menos de 5 s no empiezan ni terminan nada | VERIFIED | Toque 1 a las 09:45:26: Llegada 13 y oferta. Rato 4 NFC 09:45:28, terminado por NFC 09:45:48 (20 s, "Menos de 1 min"). Toque 3 a menos de 5 s: sin tarjeta nueva, sin oferta, sin Llegada (siguen 13), sin Rato nuevo (siguen 4), "Empezar un rato" en Inicio. "Rato terminado" salió una sola vez. |
| M5 | Invitaciones suspendidas durante un Rato, con Demo activado | VERIFIED | Demo activado, detección iniciada, Rato 5 manual a las 09:48:43 (demo 1); Demo Feed usada unos 40 s; ninguna Invitación (siguen 5). Control: tras terminar el Rato 5 con el botón (09:51:56, 192 s), la Invitación 6 se publicó a las 09:52:19, a 15 s de sesión, demo 1. |
| M6 | "Más tarde" y "Ahora no" en una Invitación real | VERIFIED | Invitación 6 respondida `not_now` a las 09:53:23 (`demo_limit` rechazos 1). Invitación 7 publicada a las 09:55:52, respondida `later` a las 09:56:47; `demo_limit` `paused_until` ≈ 10:56:47 (60 min) y rechazos siguen en 1 ("Más tarde" no es rechazo, RN11). `limit_state` normal sin cambios (3, 2026-11-20, 0, sin pausa). |
| M7 | TalkBack y apariencia (Bosque y Mar, claro y oscuro, fuente 2,0) | Apariencia: PARCIAL (texto OK, disco en claro FAILED; N8 VERIFIED a ojo). TalkBack: BLOCKED | A ojo del propietario, Claro/Oscuro × Bosque/Mar en Inicio: texto legible y sin cortes; "Empezar un rato" se ve secundaria y no compite (N8 validada por el propietario); identificó la tarjeta morada de la Intención como lo que no es un botón. FAILED: en modo claro el disco de luz del Claro no se distingue (en oscuro sí), F4. El paisaje solo cambia la paleta (D28): el dibujo y la composición no cambian, es lo esperado. TalkBack: el propietario decidió no hacerlo por falta de tiempo. |

Filas creadas en la ronda: `arrival` 10, 11, 12 y 13 (space 1, demo 0); `rato` 3 (NFC, 216 s), 4 (NFC, 20 s) y 5 (MANUAL, 192 s, demo 1); `invitation_record` 6 (`not_now`, demo 1) y 7 (`later`, demo 1). Modificado: `demo_limit_state` (fecha 2026-11-29, daily_count 2, rechazos 1, `paused_until` ≈ 10:56:47). Nada borrado; `limit_state` normal sin cambios. Restaurado y comprobado a las 10:15: NFC `mState=off`, `font_scale` 1.0, sin servicios de accesibilidad, `accelerometer_rotation` 0, DataStore idéntico byte a byte al previo (Sistema, Bosque, Demo apagado, idioma), Inicio con "Detección detenida", "Iniciar la detección" y "Empezar un rato", sin Rato activo ni Demo.

### Hallazgos de la ronda manual

1. **Disco de luz en modo claro (FAILED, F4; corregido el 29 nov 2026 y VERIFIED a ojo por el propietario ese día).** En modo claro el disco de luz del Claro no se distingue; en oscuro sí. Criterio incumplido: "disco legible en claro" con la luz clara al 85 % y 40 % sobre `superficieElevada` (blanco) en un cielo claro. Sin cambio de código en esta ronda.
2. **Parpadeo al cambiar el idioma (F13; FAILED en la ronda, luego HALLAZGO ACEPTADO por el propietario el 29 nov 2026, opción A; causa no establecida, sin cambios de código).** Reproducción exacta del propietario (29 nov 2026): el parpadeo oscuro fuerte ocurre solo al pasar de "Idioma del sistema" a un idioma concreto; de English a Español y al revés no. Contradice `visual-design.md` 11 ("Sin parpadeo al cambiar de tema"). Causa no confirmada: la hipótesis del fondo de ventana al recrear la actividad quedó descartada por evidencia (no hay recreación). Sin cambio de código.
3. **Evidencia para D17 (CERRADA por el propietario el 29 nov 2026: opción B implementada y verificada a ojo).** Con el canal de Invitaciones de importancia por defecto, sin sonido ni vibración, en este Motorola la Invitación no se asoma (no hay heads-up) y queda en la barra de notificaciones; el propietario observó que la persona no se entera si no baja la barra. Opciones para el propietario, sin decidir: A mantener; B importancia alta sin sonido ni vibración (heads-up silencioso; exige un canal nuevo porque Android no cambia la importancia de un canal existente), recomendada por el agente; C importancia alta con una vibración corta. Registrado en `decisions.md` (D17).
4. Sin fallo: tres toques de la etiqueta con más de 5 s entre sí crean tres Llegadas (10, 11 y 12); es el comportamiento esperado.

## PENDIENTE

| Elemento | Estado y nota |
|---|---|
| Logo e ícono adaptativo | Aprobados por el propietario el 1 dic 2026 (D33, símbolo C en `branding/`). Implementados: ícono adaptativo con capa monocromo, fondo `#0E1B20`. Verificado a ojo por el propietario en el Motorola el 1 dic 2026 (build debug `0b93084`): ícono y forma PASS; monocromo N/A (su launcher no ofrece íconos temáticos; el recurso existe en el APK). `docs/validation/brand-device-check.md`. |
| Splash propio | Aprobado (D33, opción B, `core-splashscreen:1.2.0` aprobada por el propietario). Implementado en el PC: tema `Theme.Fuga.Starting`, fondo `#0E1B20`, símbolo C, sin wordmark ni animación propia. Verificado a ojo por el propietario el 1 dic 2026 (splash en frío y transición: PASS). |
| Keystore y APK firmado | `docs/release-signing.md`. **Keystore creado y respaldado por el propietario el 1 dic 2026 (alias `fuga`, dos copias); dos APK firmados y verificados (hashes arriba). Siguiente paso, pendiente de confirmación: instalación limpia (borra datos) y Release `v1.0.0`.** No se regenera el keystore. Instalar el release sobre el debug exige desinstalar y borra los datos del teléfono. |
| APK de `:demo-feed` | Módulo `:demo-feed` (`com.fuga.demofeed`, versión 0.1.0, sin configuración de firma ni permisos). Construido y firmado con la misma clave el 1 dic 2026 (`fuga-demo-feed-0.1.0.apk`, 0.1.0 / 1, sin permisos propios ni INTERNET, icono por defecto de Android). **Se adjuntará a la Release (decisión del propietario).** |
| Limpieza de datos de demo | `docs/demo-data-cleanup.md`. Requiere la aprobación del propietario. |
| Vídeo de menos de 3 min | `docs/demo-video-script.md` (actualizado con el Rato). Falta grabar, editar y subir. |
| GitHub Release | Los dos APK firmados existen (1 dic 2026, solo los `.apk`, sin `.idsig`). Falta, con confirmación del propietario, el tag `v1.0.0` y la subida. Pasos en `docs/release-devpost-checklist.md`; plan por días en `docs/delivery-checklist.md`. |
| README | Añadir enlaces a la Release y al vídeo cuando existan. |
| Formulario de Devpost | Descripción, instrucciones de prueba, enlaces. |
| Repositorio público | Hoy privado. Lo hace el propietario. |
| Bloques BLOCKED de la ronda final | La ronda manual guiada del 29 nov 2026 resolvió el flujo NFC, el antirrebote, las Invitaciones suspendidas y "Más tarde"/"Ahora no". Siguen BLOCKED: TalkBack, cierre a 12 h y animación 0 en lo visual. |
| Disco de luz del Claro en modo claro | F4 CERRADA por el propietario (29 nov 2026). |

## LIMITACIONES a mencionar (solo las ciertas)

- TalkBack no se verificó en el dispositivo (solo pruebas de semántica en JVM).
- Las Invitaciones asoman en pantalla unos segundos, sin sonido ni vibración; con No molestar quedan en la barra.
- NFC no es un mecanismo de seguridad: la Llegada registra cercanía a una etiqueta, no prueba ninguna actividad.
- Probado en un solo dispositivo.
- Los paisajes Páramo y Atardecer, la búsqueda de apps y la reflexión semanal no están construidos.
- El build release no está minificado.
- Las decisiones D2, D10 y D12 siguen abiertas. D17 la cerró el propietario el 29 nov 2026 tras verla a ojo en el teléfono.
- El cierre automático del Rato a las 12 h se evalúa al abrir la app, al leer y al escribir; no hay servicio, alarma ni notificación.
- El Rato no tiene notificación ni cronómetro, ni pausa, ni notas, ni frase semanal.
- Las capturas y la validación visual dependen del ojo del propietario; el contraste es un cálculo, no una medición en pantalla.
- Sin INTERNET: no hay actualizaciones, respaldo ni sincronización.

## Estado de limitaciones para Devpost (solo limitaciones ciertas, tono neutro, listas para copiar)

Cada línea se puede quitar cuando el propietario la compruebe en el teléfono. Si una prueba pendiente falla, hay que cambiar la línea, no ocultarla.

### Español

- FUGA se probó en un solo dispositivo (Motorola Edge 60 Fusion, Android 16). El comportamiento en otros teléfonos, sobre todo el ahorro de batería de cada fabricante, no se conoce.
- La Llegada registra que el teléfono estuvo cerca de una etiqueta NFC. No prueba ninguna actividad, y una etiqueta se puede clonar. NFC no es un mecanismo de seguridad.
- Se comprobó en el teléfono (29 nov 2026) el flujo del Rato con una etiqueta NFC (oferta al llegar, empezar, cierre con la misma etiqueta y antirrebote de 5 s), el inicio manual, el cierre con el botón, la persistencia tras cerrar la app, el Historial con la duración, las Invitaciones suspendidas durante un Rato y las respuestas "Más tarde" y "Ahora no". Quedó sin comprobar en el teléfono tocar la etiqueta de otro Espacio con un Rato activo.
- Las Invitaciones asoman en pantalla unos segundos, sin sonido ni vibración; con No molestar quedan en la barra.
- TalkBack se revisó con pruebas automáticas de semántica, pero no se ha recorrido en el teléfono con TalkBack encendido.
- El cierre automático de un Rato a las 12 h se evalúa al abrir la app y al leer o escribir el Rato. No hay servicio, alarma ni notificación para el Rato. Este cierre solo se probó con pruebas automáticas.
- Hay dos paisajes de color (Bosque y Mar). La búsqueda de apps y la reflexión semanal no están construidas.
- La base de datos local no está cifrada. FUGA no tiene INTERNET, así que no hay copia de seguridad, sincronización ni actualizaciones automáticas; al desinstalar se pierden los datos.
- El build es un APK de prueba sin minificar.
- Tres decisiones de diseño siguen abiertas por falta de evidencia en más dispositivos: definición de sesión prolongada (D2), tipo de servicio `specialUse` (D10) y exención de batería (D12). La importancia de la notificación (D17) la cerró el propietario el 29 nov 2026 tras verla a ojo.
- FUGA no afirma mejorar la atención ni la salud.

### English

- FUGA was tested on a single device (Motorola Edge 60 Fusion, Android 16). Behavior on other phones, especially each manufacturer's battery management, is unknown.
- An Arrival records that the phone was near an NFC tag. It does not prove any activity, and a tag can be cloned. NFC is not a security mechanism.
- The following were checked on the phone (29 Nov 2026): the Stay ("Rato") flow with an NFC tag (the offer on arrival, starting, ending with the same tag, 5-second debounce), the manual start, ending with the button, persistence after closing the app, the History duration, Invitations being suspended during a Stay, and the "Later" and "Not now" answers. Touching the tag of a different Space during an active Stay was not checked on the phone.
- Invitations are silent (no sound or vibration). The channel uses high importance so they peek in for a few seconds without noise; the owner checked this by eye on the phone on 29 Nov 2026 (D17 closed). With Do Not Disturb on they only stay in the notification shade.
- TalkBack was reviewed through automated semantics tests, but the app has not been walked through on the phone with TalkBack turned on.
- A Stay is closed automatically after 12 hours; this is evaluated when the app opens and when the Stay is read or written. There is no service, alarm or notification for a Stay. This automatic close was tested only with automated tests.
- There are two color landscapes ("Bosque" and "Mar", the same names in both languages). App search and the weekly reflection are not built.
- The local database is not encrypted. FUGA has no INTERNET permission, so there is no backup, sync or automatic update; uninstalling deletes the data.
- The build is an unminified test APK.
- Three design decisions stay open because there is no evidence from more devices: the definition of a prolonged session (D2), the `specialUse` service type (D10) and the battery exemption (D12).
- FUGA makes no claim to improve attention or health.
