# Ronda final de validación en dispositivo (28 nov 2026)

Dispositivo: Motorola Edge 60 Fusion, Android 16 (un solo dispositivo). Build: HEAD `cde8c1b`, `versionName 1.0.0`, `versionCode 1`, instalado con `adb install -r` el 28 nov 2026 a las 23:27 (los datos no se tocaron). Nada de esta ronda usó TalkBack, NFC, Demo, ni creó, editó o borró datos.

Estados: **VERIFIED** (evidencia real), **NOT VERIFIED ON DEVICE**, **FAILED**, **BLOCKED** (necesita una acción física u el ojo del propietario).

## Estado del teléfono

| Ajuste | Encontrado | Final |
|---|---|---|
| `system font_scale` | 1.0 | 1.0 |
| `global animator_duration_scale` | 1.0 | 1.0 (no se tocó) |
| `global transition_animation_scale` | 1.0 | 1.0 (no se tocó) |
| `global window_animation_scale` | 1.0 | 1.0 (no se tocó) |
| `system accelerometer_rotation` | 1 | 1 |
| `system user_rotation` | 0 | 0 |
| `secure enabled_accessibility_services` | vacío | vacío |
| Tema / Paisaje / Idioma en Ajustes | Sistema / Bosque / idioma del sistema | Sistema / Bosque / idioma del sistema (restaurado y comprobado en el XML) |

La ejecución anterior no dejó ningún ajuste alterado. Valores previos guardados en `scratch\prev-settings.txt`.

## Verificación sobre el PC (cde8c1b)

| Comprobación | Resultado |
|---|---|
| `:domain:test` | 334 pruebas, 0 fallos |
| `:app:testDebugUnitTest` | 1028 pruebas, 0 fallos, 0 omitidas |
| `:app:assembleDebug`, `:app:assembleRelease` | BUILD SUCCESSFUL |
| `:app:lintDebug` | 0 errores, 11 warnings (igual que la base) |
| `check-privacy.ps1` | OK |

Nota: las tareas de prueba salieron `UP-TO-DATE` en la última corrida porque las entradas no cambiaron desde la corrida anterior que pasó con las mismas fuentes. Los totales se leyeron de los XML de resultados.

## Base de datos (copia de solo lectura, sin textos)

`PRAGMA user_version` = 9. Conteos: intention 1, observed_app 2, space 5, invitation_record 5, arrival 9, rato 0, limit_state 1, demo_limit_state 1. Coincide con lo esperado antes de la ronda. La app abrió sin cierres (sin `AndroidRuntime` ni `FATAL` en logcat).

## Tabla por bloque

| # | Bloque | Estado | Evidencia o motivo |
|---|---|---|---|
| 1 | Home y Claro en Bosque claro y oscuro | NOT VERIFIED ON DEVICE (estructura VERIFIED) | `scratch\ui_home1.xml`: Home sin Rato con chip "Detección detenida", dos botones ("Iniciar la detección" y "Empezar un rato"), fila "Continuar la configuración 1 de 5", aviso de batería, barra con 5 destinos. El tema nocturno del sistema estaba activo. El Claro y los colores no aparecen en el XML: ver instrucciones. |
| 2 | Mar y selector | PARTIAL: selector VERIFIED; apariencia BLOCKED | `ui_set_claro/oscuro/mar.xml`: Tema Sistema/Claro/Oscuro y Paisaje Bosque/Mar existen y cambian su estado `checked` al tocarlos. Solo hay dos paisajes (Páramo y Atardecer no construidos). Se restauró Sistema + Bosque. Cómo se ve Mar: BLOCKED. |
| 3 | Fuente 200 % y horizontal | PARTIAL: BLOCKED para el juicio visual | Fuente 2,0 (`ui_font2_home.xml`): Home sigue teniendo un contenedor desplazable, el chip, "Iniciar la detección" y "Empezar un rato". Hallazgo: con 2,0 el borde inferior de "Empezar un rato" (y=2419) toca el borde superior de la barra de navegación; hace falta desplazar para verlo entero. Horizontal (`ui_land_home.xml`, rotation=1): desplazable y con rail; "Iniciar la detección" queda en el borde inferior (altura visible 15 px), hay que desplazar. Si se ve cortado o es aceptable lo decide el propietario. Ajustes restaurados. |
| 4 | TalkBack | BLOCKED | Activar TalkBack no está permitido en esta ronda. Pasos abajo. |
| 5 | Arrival con oferta de Rato | VERIFIED (29 nov 2026, ronda manual guiada, M2) | Antes BLOCKED (NFC apagado y etiqueta física). El propietario encendió el NFC y tocó la etiqueta: anillo, vibración breve, tarjeta con las dos acciones del mismo tamaño, sin cierre automático. Ver "Ronda manual guiada del propietario". |
| 6 | Inicio manual | BLOCKED | Crea una fila `rato` (intención activa, `started_by = MANUAL`, `space_id` nulo, `arrival_id` nulo, `demo` según el modo, con copia del texto de la intención). Si se pulsa y se termina crea además la actualización con `ended_at_ms`/`duration_seconds`. |
| 7 | Cierre con botón | BLOCKED | Cierra la fila anterior (`ended_by = MANUAL`). Depende del 6. |
| 8 | Cierre con la misma etiqueta | VERIFIED (29 nov 2026, M3) | Antes BLOCKED (NFC físico). Rato 3 terminado por NFC a las 09:40:57 (216 s), sin Llegada nueva. |
| 9 | Antirrebote | VERIFIED (29 nov 2026, M4) | Antes BLOCKED. Un tercer toque a menos de 5 s no produjo tarjeta, Llegada ni Rato nuevos. |
| 10 | Rato activo tras cerrar y reabrir | BLOCKED | Necesita un Rato activo (ver 6). La persistencia en Room está cubierta por pruebas JVM y migración 8 a 9 verificada: `user_version` = 9 y la tabla `rato` existe (0 filas). |
| 11 | Historial con duración | NOT VERIFIED ON DEVICE | `ui_hist.xml`: encabezado "Hoy", 5 filas "Llegada", 0 apariciones de "Visita". Sin Rato en la base no hay duración que comprobar. |
| 12 | Invitaciones suspendidas con Rato | VERIFIED (29 nov 2026, M5, con Demo activado) | Antes BLOCKED. Con el Rato 5 manual activo y Demo Feed usada unos 40 s no hubo Invitación; con el Rato terminado, la Invitación 6 se publicó a 15 s de sesión. Sin Demo (umbral de 15 min) no se probó. |
| 13 | Cierre automático a 12 h | BLOCKED | No se espera 12 h ni se cambia la hora. Cubierto por pruebas JVM (12 h exactas y 12 h menos 1 ms). |
| 14 | Escala de animación 0 | NOT VERIFIED ON DEVICE | No se puso `animator_duration_scale` en 0 en esta ronda (sin verificación útil sin ver el Claro ni el anillo). Instrucciones abajo. |
| 15 | Corrida de 5 minutos de la cadena completa con Rato | BLOCKED | Crea Invitaciones, Llegadas y Ratos. La cadena sin Rato se validó antes en el Motorola: detección, Invitación, aceptar, Llegada NFC vinculada, Historial. |
| 16 | Límites normales y pausa | PARCIAL: "Ahora no" y "Más tarde" VERIFIED con Demo (29 nov 2026, M6); límites normales sin probar | Antes BLOCKED. Invitación 6 `not_now` (rechazos 1); Invitación 7 `later` (pausa de 60 min en `demo_limit_state`, rechazos siguen en 1). `limit_state` normal sin cambios. Las pausas de 3 rechazos seguidos y el tope diario normal no se probaron en el teléfono. |
| 17 | F1 a F12 restantes | Ver tabla siguiente | |

### Bloque 17: F1 a F12

| Id | Estado | Evidencia |
|---|---|---|
| F1 Onboarding reaparece | NOT VERIFIED ON DEVICE | Al abrir, la app mostró Home con la fila "Continuar la configuración 1 de 5", no el onboarding. Sin reinstalar no se puede probar el caso completo. |
| F2 Un icono en el chip | BLOCKED | Juicio visual. |
| F3 y F4 Luz del Claro | F4 FAILED (29 nov 2026); F3 sin juicio nuevo | En la ronda manual guiada el propietario vio que en modo claro el disco de luz no se distingue (en oscuro sí). F3 (luz detenida visible) no se juzgó por separado. |
| F5 "Continuar la configuración" tranquila | BLOCKED | Existe como fila clicable; si es discreta lo decide el ojo. |
| F6 Aviso de batería discreto | BLOCKED | Existe con una acción terciaria "Abrir ajustes de batería"; peso visual: ojo. |
| F7 Barra superior transparente | BLOCKED | Juicio visual. |
| F8 Horizontal sin franjas | BLOCKED | La estructura horizontal existe; los bordes se ven con el ojo. |
| F9 Espacios | PARTIAL | `ui_spaces.xml`: sin NFC apagado no hay tarjeta redundante, pero hoy el NFC está apagado y aparece el aviso con "Abrir ajustes de NFC". El resto, ojo. |
| F10 Tarjeta de Llegada de unos 3 s | PARCIAL (29 nov 2026) | VERIFIED: con la oferta de Rato la tarjeta se muestra abajo y no se cierra sola (siguió abierta más de 10 s). No se midió la tarjeta de unos 3 s sin oferta. |
| F11 Historial | PARTIAL | Encabezado "Hoy" y filas "Llegada" presentes; el resto es visual. |
| F12 Llegada en lugar de Visita | VERIFIED | `ui_hist.xml` y `ui_spaces.xml`: 0 apariciones de "Visita"; 11 de "Llegada" en el Historial. |

## Instrucciones para el propietario (bloques BLOCKED)

Anota cada resultado en este archivo con fecha y la palabra OK, FALLO o duda, sin copiar el texto de tus intenciones.

1. **Bloques 1 y 2 (Home, Claro, Mar).** En Ajustes, elige Claro y luego Oscuro con Paisaje Bosque, después Mar. Mira Inicio. Esperado: el Claro con cielo y crestas, disco de luz visible con la detección activa y tenue con la detenida, texto legible, una sola acción rellena. Deja al final Sistema y Bosque.
2. **Bloque 3 (200 % y horizontal).** Ajustes del teléfono > Pantalla > Tamaño de fuente al máximo, o `adb shell settings put system font_scale 2.0`. Abre Inicio, Intenciones, Espacios, Historial y Ajustes y desplaza. Esperado: nada cortado con puntos suspensivos, todo accesible al desplazar, botones de al menos 48 dp. Gira el teléfono y repite. Vuelve a 1.0 con `adb shell settings put system font_scale 1.0`.
3. **Bloque 4 (TalkBack).** Activa TalkBack. Recorre Inicio de arriba abajo. Esperado: el Claro no se lee, el chip dice "Detección activa" o "Detección detenida", cada fila es un solo elemento, los títulos se anuncian como encabezados, los botones tienen nombre. Al terminar un Rato (bloque 7), debe anunciarse "Rato terminado" con los minutos. Desactívalo al acabar.
4. **Bloque 5 (Arrival con oferta de Rato).** Enciende el NFC. Toca la etiqueta registrada. Esperado: anillo, vibración breve y una tarjeta abajo con "Empezar un rato" y "Solo registrar la llegada", del mismo tamaño, que no se cierra sola. Se crea una fila `arrival` (y un `rato` si eliges empezar).
5. **Bloque 6 (inicio manual).** En Inicio sin Rato, pulsa "Empezar un rato". Esperado: aparece "Terminar el rato" como única acción rellena, la línea de inicio y la duración en minutos, sin "Empezar un rato". Se crea una fila `rato` con `started_by = MANUAL`.
6. **Bloque 7 (cierre con botón).** Pulsa "Terminar el rato". Esperado: mensaje breve (duración aproximada de 3 s implementada; medición física exacta pendiente), la fila queda cerrada con `ended_by = MANUAL`.
7. **Bloques 8 y 9 (misma etiqueta y antirrebote).** Con un Rato iniciado en un Espacio, toca la etiqueta una vez: termina. Toca otra vez en menos de 5 s: no debe empezar ni terminar nada. Anota cuántos Ratos nuevos aparecen.
8. **Bloque 10 (persistencia).** Con un Rato activo, cierra la app desde Recientes y ábrela. Esperado: el Rato sigue activo con el tiempo correcto.
9. **Bloque 11 (Historial con duración).** Con un Rato terminado, abre Historial. Esperado: la Llegada que lo inició lleva una línea "Tiempo: N min", un Rato manual es una fila propia de tres líneas ("Rato", la Intención, "Tiempo: N min"), sin segundos.
10. **Bloque 12 (Invitaciones suspendidas).** Con un Rato activo, usa la app observada pasado el umbral. Esperado: no hay Invitación ni fila en el Historial.
11. **Bloque 13 (12 h).** No se puede acelerar sin cambiar la hora. Si lo quieres probar, deja un Rato activo más de 12 h y abre la app: debe mostrarse "Rato sin cerrar".
12. **Bloque 14 (animación 0).** `adb shell settings put global animator_duration_scale 0`. Cambia la detección entre activa y detenida y toca una etiqueta. Esperado: la luz cambia sin transición y el anillo aparece asentado. Restaura con `... animator_duration_scale 1.0`.
13. **Bloque 15 (cadena completa de 5 minutos).** Detección activa, abre la app observada hasta que llegue la Invitación, acepta, toca la etiqueta, empieza un Rato, termínalo, revisa el Historial. Anota la hora de cada paso.
14. **Bloque 16 (límites y pausa).** Con Demo apagado, pulsa "Más tarde" en una Invitación y comprueba que no llega otra durante la pausa; pulsa "Ahora no" tres veces seguidas y comprueba la pausa más larga.
15. **Bloque 17.** Para F2 a F11, compara con los criterios de `docs/validation/p0-visual-device.md`.

## Hallazgos de la ronda

1. A fuente 2,0, "Empezar un rato" en Inicio queda pegado a la barra de navegación hasta desplazar (posible recorte visual; decide el propietario).
2. En horizontal, "Iniciar la detección" queda en el borde inferior hasta desplazar.
3. El NFC está apagado en el teléfono, lo cual bloquea los bloques 5, 8 y 9 hasta encenderlo.
4. La detección está detenida en el estado actual de la app (Home muestra "Iniciar la detección"); no se pulsó para no cambiar el estado.

Evidencia: `scratch\ui_*.xml`, `scratch\fin-*.db`, `scratch\final1.txt`, `scratch\fincounts.py` (no se versionan).

## Ronda autorizada 5 a 16 (29 nov 2026)

Build instalado `cde8c1b` (debug, Room 9), Motorola Edge 60 Fusion, hora del dispositivo entre 08:23 y 08:47. Solo adb y XML de uiautomator. Sin desinstalar, sin `pm clear`, sin borrar ni reescribir filas, sin cambiar hora ni zona. Evidencia en `scratch\` (no se versiona): `pre-r5-*` y `post-r5-*` (copias de la base, DataStore y teléfono), `r_*.xml` (volcados), `r1`, `r2`, `r4`, `r7p`, `r7c`, `r8-fuga.db` (copias intermedias), `walk_f_*.txt` (auditoría a fuente 2,0).

**Estado previo.** Base versión 9, conteos intention/observed_app/space/invitation_record/arrival/rato/limit_state/demo_limit_state = 1/2/5/5/9/0/1/1. `limit_state`: daily_count 3, consecutive_rejections 0, paused_until_ms con un valor ya vencido. NFC apagado, detección detenida, Sistema + Bosque, Demo apagado, font_scale 1.0, escalas de animación 1.0, TalkBack apagado.

| # | Prueba | Estado | Evidencia |
|---|---|---|---|
| 1 | Inicio manual | VERIFIED | 08:25:42. `r_r1_home_rato.xml`: "Terminar el rato" presente, "Empezar un rato" ausente, línea "Desde 8:25 a. m. · Menos de 1 min" (sin "las"), una sola acción primaria ("Iniciar la detección" quedó como terciaria). `r1-fuga.db`: 1 fila `rato`, `ended_at_ms` NULL, MANUAL, `space_id` y `arrival_id` NULL, demo 0, copia de la intención no vacía. Ruta del Rato activo (`r_r1_route.xml`): un botón "Terminar el rato", descripción "En curso, menos de un minuto". Que la intención sea un encabezado no se ve en uiautomator: queda para TalkBack. |
| 2 | Terminar con botón | VERIFIED | 08:37:11 (Rato de 11 min). `r_s4_t1.xml` (≈1 s): mensaje "Rato terminado: 11 min con (intención)", sin botón "Listo", "Empezar un rato" de vuelta. `r_s4_t5.xml` (≈7 s): el mensaje ya no está. `r4-fuga.db`: `ended_by` MANUAL, `duration_seconds` 688 (11 min 28 s de reloj), unclosed 0. Duración aproximada de 3 s implementada; medición física exacta pendiente (solo se observó que el mensaje está a ≈1 s y ya no está a ≈7 s). |
| 3 | Persistencia | VERIFIED | 08:26 `am force-stop` y reapertura: Rato activo ("Menos de 1 min", luego "2 min" a las 08:28:23, sin segundos). `r2-fuga.db`: misma fila, activa. |
| 4 | Llegada con oferta | BLOCKED | `svc nfc enable` no encendió el NFC (`mState=off` después). No se puede tocar la etiqueta desde adb. |
| 5 | Misma etiqueta termina sin Llegada nueva | BLOCKED | Mismo motivo. |
| 6 | Antirrebote (menos de 5 s) | BLOCKED | Mismo motivo. |
| 7 | Historial con duración | VERIFIED (según el contrato oficial de tres líneas, aprobado provisionalmente para la entrega el 29 nov 2026) | `r_s5_hist.xml`: Rato manual en fila propia con título "Rato", la intención y "Tiempo: 11 min" (descripción: "…Rato. Intención: … Tiempo: 11 min"), sin segundos, sin "Visita". Con un Rato activo (`r_f_hist_active.xml`, 08:42) solo aparece el Rato cerrado. Contrato oficial (D32-N7, aprobado el 29 nov 2026): tres líneas, "Rato", la Intención y "Tiempo: N min"; coincide con lo observado. "Menos de 1 min" y "Rato sin cerrar" no se vieron en el Historial. |
| 8 | Invitaciones suspendidas | BLOCKED | La app observada de demo (`com.fuga.demofeed`) está instalada, pero los dos umbrales son de 15 min y Demo está apagado. Cambiarlos modifica la configuración del propietario. Para probarlo: activar el modo demostración (umbral de 15 segundos), "Iniciar la detección", empezar un Rato, usar la app de demo más de 15 s y comprobar que no llega Invitación ni fila nueva en `invitation_record`; después, apagar Demo. |
| 9 | Límites y Pausa | PARCIAL: lectura y Pausa VERIFIED, "Más tarde"/"Ahora no" BLOCKED | `r_s7_settings_b.xml`: "de 22:00 a 08:00" (descripción "De 22:00 a 08:00", sin artículo), selector de 1 a 6 invitaciones al día, textos fijos "Más tarde" 60 min y 3 respuestas seguidas, sin control para desactivar los límites. Pausa de 15 min a las 08:29:41: "Invitaciones en pausa hasta las 8:44 a. m." en Ajustes y en Inicio (`r_s7_after_pause.xml`, `r_s7_home_pause.xml`), cancelada con "Cancelar la pausa". `limit_state` antes: `paused_until_ms` 1795230675400 (vencido); durante: 1795959878841; después: NULL. Pulsar "Más tarde" o "Ahora no" exige una Invitación real y no hubo ninguna: BLOCKED. |
| 10a | Fuente 200 % | VERIFIED por XML (estructura) | `font_scale 2.0`. Inicio, Inicio con Rato, ruta del Rato, Intenciones, Espacios, Historial y Ajustes (`walk_f_*.txt`, `r_f_*.xml`): ningún texto con "…", todo alcanzable desplazando (hasta "Abrir ajustes de batería" y el final de Ajustes con el modo demostración), clicables de 135 px (48 dp) o más. Los únicos menores son filas recortadas por el borde al desplazar. Ajustes se recorrió con saltos de 1300 px y puede haber saltado un tramo. El juicio visual y el corte de texto a ojo: BLOCKED. |
| 10b | Claro/Oscuro, Bosque/Mar | VERIFIED por XML | Claro+Bosque, Oscuro+Bosque, Oscuro+Mar y Claro+Mar (`r_t_*.xml`): la estructura de Inicio es la misma y el cambio es en vivo. El DataStore final es idéntico byte a byte al previo. El juicio visual: BLOCKED. |
| 10c | TalkBack | BLOCKED | No se activa por adb. Ajustes del teléfono > Accesibilidad > TalkBack. Recorrer Inicio con y sin Rato, la ruta del Rato activo y el Historial. Esperado: la intención se anuncia como encabezado, el tiempo se lee "En curso, N minutos" solo al enfocarlo, "Rato terminado" se anuncia una vez, una fila del Historial es una oración. Apagarlo al terminar. |
| 11 | Animación 0 | PARCIAL: chip VERIFIED, transición BLOCKED | Con `animator`, `transition` y `window` en 0: "Detección detenida" pasó a "La detección está activa" con "Detener la detección" (`r_a0_active.xml`, 08:46:30) y volvió (`r_a0_stopped2.xml`). Que la luz cambie sin transición y que el anillo aparezca asentado: BLOCKED (ojo). |
| 12 | Cierre a 12 h | BLOCKED | Exige cambiar el reloj. Cubierto por pruebas JVM. |

**Filas creadas.** Tabla `rato`: id 1 (MANUAL, 688 s, unclosed 0, cerrada) e id 2 (MANUAL, 88 s, unclosed 0, cerrada; se creó para comprobar la ruta y el Historial a fuente 2,0). Sin filas nuevas en `arrival`, `invitation_record`, `intention`, `space` ni `observed_app`.

**Filas modificadas.** `limit_state.paused_until_ms`: de 1795230675400 (vencido, de una ronda anterior) a NULL, al iniciar y cancelar la Pausa. El resto de `limit_state` (daily_count 3, rejections 0, fechas, última intención) igual. `demo_limit_state` igual. Ningún Rato activo al final.

**Valores restaurados y comprobados** (`post-r5-phone.txt`, 08:47): font_scale 1.0; las tres escalas de animación 1.0; user_rotation 0; TalkBack sin servicios y `accessibility_enabled` 0; NFC `mState=off` (nunca se encendió); Sistema + Bosque (DataStore byte a byte igual a `pre-r5-settings.pb`, Demo apagado); detección detenida. Incidente: `accelerometer_rotation` pasó de 0 a 1 durante la ronda sin que lo cambiara ningún comando mío (lo cambió algo ajeno al script, posiblemente el propio teléfono o la persona); se devolvió a 0 y se leyó 0. Nota: `accelerometer_rotation` quedó en 0, el valor con el que empezó esta ronda (en la ronda del 28 nov estaba en 1); si el propietario lo quiere en 1, lo cambia a mano. La detección volvió a "detenida", pero el motivo guardado cambió: antes decía "El sistema detuvo la detección" (y después de mi `force-stop`, "La detección se detuvo cuando FUGA se cerró desde los ajustes"); ahora, tras Detener, el texto es el neutro sin motivo.

**Fallos.** Ninguno funcional. Observaciones: "Desde 8:25 a. m. · Menos de 1 min" muestra el Rato manual sin espacio, como se esperaba.

**Pendiente para el propietario.** Con el NFC encendido, la etiqueta registrada y FUGA > Espacios en pantalla: toque 1, tarjeta con "Empezar un rato" y "Solo registrar la llegada" del mismo tamaño y sin cierre automático; elegir "Empezar un rato"; toque 2 de la misma etiqueta termina el Rato sin crear una Llegada; toque 3 en menos de 5 s no hace nada. Después TalkBack (10c), el juicio visual (Bosque y Mar, fuente 200 %, animación 0), Invitaciones suspendidas (prueba 8) y "Más tarde"/"Ahora no" (prueba 9). Dejar el NFC como estaba.

## Ronda manual guiada del propietario (29 nov 2026, 09:23 a 10:15)

Build `cde8c1b`, Motorola Edge 60 Fusion, Android 16. El propietario hizo los toques y miró la pantalla; el agente leyó copias de solo lectura de la base por adb `run-as` y volcados XML de uiautomator. Sin cambiar código, sin Gradle. Copia previa: `scratch\pre-m-fuga.db` (con wal y shm) y `scratch\pre-m-settings.pb` (09:23); copia final: `scratch\post-m.db` (10:15). No se versionan.

**Estado previo (09:23).** Base versión 9; conteos intention 1 (activa), observed_app 2, space 5 (1 con intención), invitation_record 5, arrival 9, rato 2 (cerrados). NFC apagado, fuente 1,0, TalkBack apagado, `accelerometer_rotation` 0, Sistema + Bosque, Demo apagado, detección detenida.

| Id | Prueba | Resultado | Evidencia |
|---|---|---|---|
| M1 | NFC encendido | VERIFIED | Lo encendió el propietario; el aviso de NFC apagado desapareció según su relato. |
| M2 | Llegada con oferta, luego "Empezar un rato" | VERIFIED | Propietario: vibración breve sentida, anillo visible, tarjeta abajo "Llegada anotada: Mesa de lectura. Solo se anota que estuviste cerca." con "Empezar un rato" y "Solo registrar la llegada" del mismo tamaño; no se cerró sola (más de 10 s; la base muestra 2 min 20 s entre la Llegada 12 a las 09:35:00 y el inicio del Rato a las 09:37:20); no muestra la Intención. Inicio: "En Mesa de lectura desde 9:37 a. m. · Menos de 1 min" y "Terminar el rato". Base: rato 3, `started_by` NFC, `arrival_id` 12, `space_id` 1, Intención del Espacio (N12), copias de nombres guardadas, demo 0. Las Llegadas 10, 11 y 12 (09:33:59, 09:34:42, 09:35:00) vienen de tres toques con más de 5 s entre sí, cerrando y reabriendo la app: comportamiento correcto, no es fallo. |
| M3 | Terminar con la misma etiqueta | VERIFIED | Mensaje "Rato terminado: 3 minutos en Mesa de lectura", se cerró solo, sin botón "Listo" (según recuerda el propietario); Inicio vuelve a "Empezar un rato". Rato 3 `ended_by` NFC a las 09:40:57, 216 s, unclosed 0; sin Llegada nueva (siguen 12). La vibración al terminar no se recuerda (no se exige). El sonido oído es probablemente el del sistema Android al leer NFC; FUGA no reproduce sonidos. |
| M4 | Antirrebote | VERIFIED | Toque 1 a las 09:45:26: Llegada 13 y oferta. Rato 4 NFC 09:45:28, terminado por NFC 09:45:48 (20 s, "Menos de 1 min"). Toque 3 a menos de 5 s: sin tarjeta, sin oferta, sin Llegada (siguen 13), sin Rato nuevo (siguen 4), "Empezar un rato" en Inicio. "Rato terminado" salió una sola vez. |
| M5 | Invitaciones suspendidas con Demo | VERIFIED | Demo activado, detección iniciada, Rato 5 manual a las 09:48:43 (demo 1); Demo Feed usada unos 40 s; ninguna Invitación (siguen 5). Control: tras terminar el Rato 5 con el botón (09:51:56, 192 s), Invitación 6 publicada a las 09:52:19 a 15 s de sesión, demo 1. |
| M6 | "Ahora no" y "Más tarde" | VERIFIED | Invitación 6 `not_now` a las 09:53:23 (`demo_limit` rechazos 1). Invitación 7 publicada a las 09:55:52, `later` a las 09:56:47; `demo_limit` `paused_until` ≈ 10:56:47 (60 min), rechazos siguen en 1 ("Más tarde" no es rechazo, RN11). `limit_state` normal sin cambios (3, 2026-11-20, 0, sin pausa). |
| M7 | Apariencia (Claro/Oscuro × Bosque/Mar en Inicio, a ojo) | PARCIAL | Texto legible sin cortes: OK. "Empezar un rato" se ve secundaria y no compite: N8 VERIFIED a ojo (la confirmación provisional pasa a validada por el propietario). El propietario identificó la tarjeta morada de la Intención (no es un botón). FAILED: en modo claro el disco de luz del Claro no se distingue (en oscuro sí); F4 con la luz clara al 85 % y 40 % sobre `superficieElevada` (blanco) en cielo claro. El paisaje solo cambia la paleta (D28); el dibujo y la composición no cambian: es lo esperado. |
| M7 | TalkBack | BLOCKED | El propietario decidió no hacerlo por falta de tiempo. Sigue como limitación. |
| - | Cierre automático a 12 h | BLOCKED | Sin cambiar el reloj. |
| - | Escala de animación 0, parte visual | BLOCKED | Sigue pendiente. |

**Filas creadas.** `arrival` 10, 11, 12 y 13 (space 1, demo 0); `rato` 3 (NFC, 216 s), 4 (NFC, 20 s) y 5 (MANUAL, 192 s, demo 1); `invitation_record` 6 (`not_now`, demo 1) y 7 (`later`, demo 1).

**Filas modificadas.** `demo_limit_state`: fecha 2026-11-29, daily_count 2, rechazos 1, `paused_until` ≈ 10:56:47. `limit_state` normal sin cambios. Nada borrado.

**Restaurado y comprobado (10:15).** NFC `mState=off`; `font_scale` 1.0; sin servicios de accesibilidad; `accelerometer_rotation` 0; DataStore idéntico byte a byte al previo (tema Sistema, paisaje Bosque, Demo apagado, idioma); Inicio muestra "Detección detenida", "Iniciar la detección" y "Empezar un rato", sin Rato activo ni Demo.

**Hallazgos.**

1. **FAILED (F4).** Disco de luz del Claro no distinguible en modo claro.
2. **FAILED, visual menor.** Al cambiar el idioma de FUGA justo después de reiniciar la app hay un parpadeo oscuro fuerte una vez; los cambios siguientes no lo producen. Contradice `visual-design.md` 11 ("Sin parpadeo al cambiar de tema"). Causa no confirmada (hipótesis: fondo de ventana oscuro antes del primer fotograma al recrear la actividad). No se cambió código.
3. **Evidencia para D17 (sigue ABIERTA).** Con el canal de Invitaciones de importancia por defecto sin sonido ni vibración, en este Motorola la Invitación no se asoma (no hay heads-up) y queda en la barra; el propietario observó que la persona no se entera si no baja la barra. Opciones para el propietario, sin decidir: A mantener; B importancia alta sin sonido ni vibración (heads-up silencioso; requiere un canal nuevo porque Android no cambia la importancia de un canal existente), recomendada por el agente; C importancia alta con una vibración corta. Registrado en `decisions.md`.
4. **Pendiente en el teléfono.** Etiqueta de otro Espacio con un Rato activo (R-7); pantalla del Historial con una Llegada con Rato tras el flujo NFC (la duración se vio en la base, la pantalla no se revisó); TalkBack; cierre a 12 h; animación 0 en lo visual.

## Correcciones del 29 nov 2026

Código descongelado solo para tres correcciones aprobadas. Teléfono: Motorola Edge 60 Fusion, Android 16. Se instaló el debug con `adb install -r` (sin desinstalar). Antes de tocar nada se guardó copia de solo lectura de la base y del DataStore en `scratch\pre-fix-*`. Estado previo anotado: tema SYSTEM, paisaje BOSQUE, sin idioma propio de la app (sigue el del sistema, es-US), sistema en modo noche, fuente 1,0, rotación automática activada, No molestar apagado (`zen_mode` 0), escala de animación 1,0, TalkBack apagado, NFC apagado, POST_NOTIFICATIONS concedido, detección sin ejecutarse. No se activó Demo ni No molestar.

### Corrección 1: D17, opción B (canal `invitations_v2`)

| Comprobación | Resultado |
|---|---|
| Pruebas JVM (Robolectric) del canal, la migración y la notificación | VERIFIED en PC: nuevo canal HIGH sin sonido, vibración ni luces; canal antiguo bloqueado da canal nuevo bloqueado; importancia, sonido o vibración cambiados a mano se copian; idempotente; el canal antiguo no se borra; la notificación usa el canal nuevo, `setOnlyAlertOnce`, sin `fullScreenIntent`, sin sonido ni vibración |
| Canal nuevo en el teléfono (`dumpsys notification`) | VERIFIED: `invitations_v2` con importancia 4, sin sonido, sin vibración, sin luces, `mBypassDnd=false` |
| Canal antiguo | VERIFIED: `invitations` sigue existiendo con importancia 3 y sin sonido ni vibración; no se borró. El nombre sale censurado en `dumpsys`, así que no se comprobó la etiqueta "(antiguo)" |
| Invitaciones duplicadas | VERIFIED: 0 notificaciones de FUGA en la barra tras instalar (la detección no estaba en marcha) |
| Permiso denegado (`pm revoke` y `pm grant`) | VERIFIED: antes `granted=true`; tras revocar `granted=false` con los mismos indicadores; la app se reabrió sin FATAL ni líneas en el buffer de fallos; Inicio mostró el aviso "Las notificaciones están desactivadas". Restaurado a `granted=true` con los mismos indicadores. Ajustes no se recorrió |
| Una Invitación con permiso, Demo y una sola por Session; No molestar | BLOCKED: exige usar Demo Feed y ver la pantalla; no se activó Demo ni No molestar |

**Pasos para el propietario (BLOCKED, ver a ojo).**
1. Abrir FUGA, Ajustes, activar Demo. Iniciar la detección.
2. Abrir Demo Feed y usarla unos 40 s con la pantalla encendida y desbloqueada.
3. Comprobar que la Invitación asoma arriba unos segundos, sin sonido ni vibración, y que luego queda en la barra.
4. Seguir en Demo Feed en la misma sesión: la Invitación no debe repetirse ni volver a asomar.
5. Activar No molestar desde ajustes rápidos y repetir con una sesión nueva: la Invitación no debe asomar y debe quedar en la barra según Android.
6. Al terminar: desactivar No molestar, desactivar Demo y detener la detección.
7. Opcional: en Ajustes de Android, Notificaciones de FUGA, confirmar que aparecen "Invitaciones" (importancia alta) e "Invitaciones (antiguo)".

### Corrección 2: F4, disco de luz en modo claro

Regla nueva: en claro el disco usa `primario` del paisaje con alfa 40 % (activa) y 18 % (detenida); oscuro sin cambios (45 % y 18 %). Es la opción más simple con tokens aprobados (sin capa de halo ni colores nuevos). Cálculo de la razón de luminancia disco/cielo en el centro del disco: unos 1,8:1 activa y 1,3:1 detenida en Bosque y Mar (decorativo, sin umbral WCAG). Las pruebas `ClaroTest` exigen al menos 1,3:1 activa, detenida menor y una diferencia de 0,3 entre ambas. Verificación visual en el teléfono: VERIFIED a ojo por el propietario el 29 nov 2026 (ver abajo).

**Pasos para el propietario.** Con la build instalada, abrir Inicio en Claro y Oscuro, en Bosque y Mar, con la detección activa y detenida (cuatro combinaciones por tema). En claro el disco debe verse, más fuerte activo que detenido, sin parecer alarma ni mancha.

### Corrección 3: parpadeo al cambiar el idioma

Causa NO establecida; no se cambió código. Lo observado:
- El idioma se cambia con `AppCompatDelegate.setApplicationLocales`, que en Android 13 o superior llama a `LocaleManager`. La actividad declara `android:configChanges="locale|layoutDirection"`, así que el sistema no debería recrearla.
- En el teléfono (force-stop, abrir, esperar 4 s, cambiar el idioma), tanto con `cmd locale set-app-locales` como pulsando "English" en Ajustes de FUGA, el buffer de eventos no registró ningún destroy, restart ni relaunch de `MainActivity`. No hubo recreación de la actividad.
- El tema de la actividad es `Theme.AppCompat.DayNight.NoActionBar` sin `windowBackground` propio ni `values-night`; el fondo de ventana sale de AppCompat (por la documentación de la biblioteca, gris oscuro `#303030` con el sistema en noche y `#FAFAFA` de día, no medido), mientras que el fondo de FUGA es `fondo` (`#0E1B20` en Bosque oscuro, `#F2F6F3` en claro). Esa diferencia solo se vería al arrancar en frío o al recrearse la actividad, y la recreación no ocurrió en las pruebas. Es una hipótesis, no una causa confirmada.
- No se pudo ver ni grabar la pantalla (sin herramientas de vídeo; `screencap` tarda unos 2 s por imagen, demasiado lento para un parpadeo). Con esto no hay evidencia suficiente para un cambio sin especular.

**Pasos para el propietario.**
1. Cerrar FUGA desde recientes. Abrirla y, sin esperar, ir a Ajustes y cambiar el idioma a English; repetir con Español. Anotar si el parpadeo ocurre y en qué tema (Sistema, Claro, Oscuro) y con el sistema en día o en noche.
2. Repetir con la app ya abierta desde hace un minuto.
3. Si el parpadeo solo ocurre justo después de abrir, probablemente es la ventana de arranque (fondo de ventana distinto de `fondo`); el arreglo propuesto sería fijar `windowBackground` del tema al color de `fondo` en claro y oscuro. No se aplicó sin evidencia.

### Estado restaurado

Idioma de la app: [] (sistema, como al inicio; verificado con `cmd locale get-app-locales`). DataStore: idéntico byte a byte a la copia previa. Permiso de notificaciones: concedido con los mismos indicadores. No molestar 0, fuente 1,0, rotación automática, escala de animación 1,0, modo noche del sistema sin cambios, NFC sin tocar (apagado). Demo y detección no se tocaron. La app quedó detenida con `force-stop`.

### Verificación visual del propietario (29 nov 2026) y reproducción exacta del parpadeo

Resultados que el propietario comunicó tras mirar la build instalada en el Motorola (un solo dispositivo, a ojo, sin grabación):

| Punto | Resultado |
|---|---|
| D17, opción B (Invitación con importancia alta, sin sonido ni vibración) | VERIFIED a ojo: la Invitación asoma unos segundos sin sonido ni vibración y luego queda en la barra; no se repite en la misma sesión. Con No molestar solo queda en la barra. Con esto D17 se cierra (ver `decisions.md`). |
| F4, disco de luz en modo claro | VERIFIED a ojo: en claro el disco se ve, más fuerte activa que detenida, tranquilo; oscuro sin cambios. |
| Parpadeo al cambiar el idioma | Sigue FAILED (visual menor). Reproducción exacta: el parpadeo oscuro fuerte ocurre SOLO al pasar de "Idioma del sistema" (lista de locales de la app vacía) a English o Español. De English a Español, o de Español a English, no ocurre. Pasa con Oscuro+Bosque y con Claro. La condición real NO es "justo tras abrir la app" (lo que se supuso antes). Sistema en es-US y en modo noche. |

**Investigación con el teléfono (29 nov 2026, sin cambiar datos; sin código nuevo).** Código: `LocaleProvider.apply` llama a `AppCompatDelegate.setApplicationLocales`, que en Android 13 o superior delega en `LocaleManager`; `MainActivity` es `AppCompatActivity` con `configChanges="locale|layoutDirection"`; no hay `onConfigurationChanged` propio, ni `recreate`, ni `key(...)` sobre la configuración; el tema es `Theme.AppCompat.DayNight.NoActionBar` sin `windowBackground` ni `values-night`; `FugaTheme` lee tema y paisaje de `StateFlow` ya cargados. En el teléfono se compararon los dos casos con `dumpsys window`, `dumpsys activity`, `logcat -b all`, `gfxinfo` y capturas de pantalla seriadas (guardadas solo en `scratch\flicker-*`, no se commitean):

| Dato | Idioma del sistema a English | English a Español (control) |
|---|---|---|
| Ventana de FUGA antes y después | misma ventana (`Window{38d143f}`), misma superficie (`@0x79377ed`), `HAS_DRAWN` | idéntico |
| Registro de la actividad | el mismo `ActivityRecord`; ningún destroy, relaunch ni nueva ventana | idéntico |
| Configuración reportada a la ventana | `[es_US]` a `[en,es_US]`, `night` sin cambio | `[en,es_US]` a `[es,es_US]`, `night` sin cambio |
| Mensajes del sistema (`logcat`) | `PackageConfigPersister: App-specific configuration not found` (primera vez que la app recibe una configuración propia) y `DeferredDisplayUpdater: partially applying DisplayInfo` | solo `DeferredDisplayUpdater: partially applying DisplayInfo` |
| `gfxinfo` | 1 fotograma lento, 99.º percentil 97 ms | 1 fotograma lento, 99.º percentil 113 ms |
| Brillo de las capturas (unas 25 a 40 por segundo en la parte alta de la pantalla, 4 bucles en paralelo, Claro y Oscuro, sistema a English) | sin ningún fotograma oscuro: Claro estable en 241,6 (fondo `#F2F6F3`), Oscuro estable en 29,9 y luego 28,7 (el texto cambia) | no medido con esa tasa |

**Conclusión.** La única diferencia observable entre los dos casos está en el sistema (el aviso `PackageConfigPersister` al pasar de lista vacía a no vacía); en la app no cambia nada: no se recrea la actividad, no se crea otra ventana y ningún fotograma capturado por el compositor es oscuro. Por eso la causa NO se estableció con evidencia, y la hipótesis anterior (fondo de ventana de AppCompat al recrear la actividad) queda descartada porque no hay recreación. Un destello de uno o dos fotogramas a nivel de panel o de transición del sistema (el mensaje `DeferredDisplayUpdater` aparece en ambos casos) no se puede ver con `screencap`, y no se grabó vídeo. **No se cambió código**: `windowBackground`, `setDefaultNightMode` o `configChanges` extra serían cambios especulativos sin una diferencia medible que los respalde. Si el propietario quiere probar una mitigación (por ejemplo fijar `windowBackground` al color de `fondo`), es una prueba a ojo en una build aparte y requiere su aprobación.

**Estado restaurado tras esta investigación.** Idioma de la app: [] (sistema). Tema DARK y paisaje BOSQUE como al inicio (el DataStore real tenía `theme_mode` DARK; se comprobó idéntico byte a byte a la copia `scratch\pre-flk-settings.pb`). No molestar 0, Demo apagado, detección detenida, sin cambios de código ni reinstalación.

## Decisiones del propietario (29 nov 2026, después de la verificación visual)

Desarrollo funcional congelado. Los hallazgos de arriba que dicen "FAILED" o "sigue ABIERTA" son el registro de la ronda; lo que vale ahora es esto:

| Punto | Decisión | Estado |
|---|---|---|
| D17 (importancia de la notificación) | Opción B verificada a ojo; la cerró el propietario | CERRADA |
| F4 (disco de luz en modo claro) | Corregido y verificado a ojo; lo cerró el propietario | CERRADA |
| Canal antiguo `invitations` ("Invitaciones (antiguo)") | Se conserva sin eliminar para esta entrega; sin migraciones ni cambios de canal adicionales | Decidido |
| F13, parpadeo al pasar de "Idioma del sistema" a un idioma concreto | Opción A: limitación visual menor asociada a Android. No se prueba ni se implementa la mitigación de `windowBackground` | HALLAZGO ACEPTADO |

**F13, hallazgo aceptado.** Observado: no hubo recreación de la actividad (misma ventana, misma superficie, mismo `ActivityRecord`, sin destroy ni relaunch) ni fallo interno de FUGA. La única diferencia entre "Idioma del sistema a English" y "English a Español" es un mensaje del sistema, `PackageConfigPersister: App-specific configuration not found`. La causa no se estableció. Este hallazgo se queda en este archivo y en `docs/delivery-state.md`; NO va entre las limitaciones principales de Devpost, del README ni de las notas de la Release.

Decisiones abiertas: D2, D10 y D12. No se cerró nada más.
