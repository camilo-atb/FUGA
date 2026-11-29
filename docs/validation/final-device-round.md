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
| 5 | Arrival con oferta de Rato | BLOCKED | Requiere tocar la etiqueta NFC. Además, en este teléfono el NFC está apagado (Espacios muestra "El NFC está apagado"). Crea una fila `arrival`. |
| 6 | Inicio manual | BLOCKED | Crea una fila `rato` (intención activa, `started_by = MANUAL`, `space_id` nulo, `arrival_id` nulo, `demo` según el modo, con copia del texto de la intención). Si se pulsa y se termina crea además la actualización con `ended_at_ms`/`duration_seconds`. |
| 7 | Cierre con botón | BLOCKED | Cierra la fila anterior (`ended_by = MANUAL`). Depende del 6. |
| 8 | Cierre con la misma etiqueta | BLOCKED | NFC físico. |
| 9 | Antirrebote | BLOCKED | NFC físico (dos lecturas en menos de 5 s). Cubierto por pruebas JVM, no por dispositivo. |
| 10 | Rato activo tras cerrar y reabrir | BLOCKED | Necesita un Rato activo (ver 6). La persistencia en Room está cubierta por pruebas JVM y migración 8 a 9 verificada: `user_version` = 9 y la tabla `rato` existe (0 filas). |
| 11 | Historial con duración | NOT VERIFIED ON DEVICE | `ui_hist.xml`: encabezado "Hoy", 5 filas "Llegada", 0 apariciones de "Visita". Sin Rato en la base no hay duración que comprobar. |
| 12 | Invitaciones suspendidas con Rato | BLOCKED | Requiere un Rato activo y uso de una app observada. Cubierto por pruebas JVM (`SkipReason.RATO_ACTIVE`). |
| 13 | Cierre automático a 12 h | BLOCKED | No se espera 12 h ni se cambia la hora. Cubierto por pruebas JVM (12 h exactas y 12 h menos 1 ms). |
| 14 | Escala de animación 0 | NOT VERIFIED ON DEVICE | No se puso `animator_duration_scale` en 0 en esta ronda (sin verificación útil sin ver el Claro ni el anillo). Instrucciones abajo. |
| 15 | Corrida de 5 minutos de la cadena completa con Rato | BLOCKED | Crea Invitaciones, Llegadas y Ratos. La cadena sin Rato se validó antes en el Motorola: detección, Invitación, aceptar, Llegada NFC vinculada, Historial. |
| 16 | Límites normales y pausa | BLOCKED | Cambiar límites o pausas y pulsar "Más tarde"/"Ahora no" no está permitido. La fila `limit_state` existe (1). |
| 17 | F1 a F12 restantes | Ver tabla siguiente | |

### Bloque 17: F1 a F12

| Id | Estado | Evidencia |
|---|---|---|
| F1 Onboarding reaparece | NOT VERIFIED ON DEVICE | Al abrir, la app mostró Home con la fila "Continuar la configuración 1 de 5", no el onboarding. Sin reinstalar no se puede probar el caso completo. |
| F2 Un icono en el chip | BLOCKED | Juicio visual. |
| F3 y F4 Luz del Claro | BLOCKED | Juicio visual (luz detenida visible, disco legible en claro). |
| F5 "Continuar la configuración" tranquila | BLOCKED | Existe como fila clicable; si es discreta lo decide el ojo. |
| F6 Aviso de batería discreto | BLOCKED | Existe con una acción terciaria "Abrir ajustes de batería"; peso visual: ojo. |
| F7 Barra superior transparente | BLOCKED | Juicio visual. |
| F8 Horizontal sin franjas | BLOCKED | La estructura horizontal existe; los bordes se ven con el ojo. |
| F9 Espacios | PARTIAL | `ui_spaces.xml`: sin NFC apagado no hay tarjeta redundante, pero hoy el NFC está apagado y aparece el aviso con "Abrir ajustes de NFC". El resto, ojo. |
| F10 Tarjeta de Llegada de unos 3 s | BLOCKED | NFC físico. |
| F11 Historial | PARTIAL | Encabezado "Hoy" y filas "Llegada" presentes; el resto es visual. |
| F12 Llegada en lugar de Visita | VERIFIED | `ui_hist.xml` y `ui_spaces.xml`: 0 apariciones de "Visita"; 11 de "Llegada" en el Historial. |

## Instrucciones para el propietario (bloques BLOCKED)

Anota cada resultado en este archivo con fecha y la palabra OK, FALLO o duda, sin copiar el texto de tus intenciones.

1. **Bloques 1 y 2 (Home, Claro, Mar).** En Ajustes, elige Claro y luego Oscuro con Paisaje Bosque, después Mar. Mira Inicio. Esperado: el Claro con cielo y crestas, disco de luz visible con la detección activa y tenue con la detenida, texto legible, una sola acción rellena. Deja al final Sistema y Bosque.
2. **Bloque 3 (200 % y horizontal).** Ajustes del teléfono > Pantalla > Tamaño de fuente al máximo, o `adb shell settings put system font_scale 2.0`. Abre Inicio, Intenciones, Espacios, Historial y Ajustes y desplaza. Esperado: nada cortado con puntos suspensivos, todo accesible al desplazar, botones de al menos 48 dp. Gira el teléfono y repite. Vuelve a 1.0 con `adb shell settings put system font_scale 1.0`.
3. **Bloque 4 (TalkBack).** Activa TalkBack. Recorre Inicio de arriba abajo. Esperado: el Claro no se lee, el chip dice "Detección activa" o "Detección detenida", cada fila es un solo elemento, los títulos se anuncian como encabezados, los botones tienen nombre. Al terminar un Rato (bloque 7), debe anunciarse "Rato terminado" con los minutos. Desactívalo al acabar.
4. **Bloque 5 (Arrival con oferta de Rato).** Enciende el NFC. Toca la etiqueta registrada. Esperado: anillo, vibración breve y una tarjeta abajo con "Empezar un rato" y "Solo registrar la llegada", del mismo tamaño, que no se cierra sola. Se crea una fila `arrival` (y un `rato` si eliges empezar).
5. **Bloque 6 (inicio manual).** En Inicio sin Rato, pulsa "Empezar un rato". Esperado: aparece "Terminar el rato" como única acción rellena, la línea de inicio y la duración en minutos, sin "Empezar un rato". Se crea una fila `rato` con `started_by = MANUAL`.
6. **Bloque 7 (cierre con botón).** Pulsa "Terminar el rato". Esperado: mensaje breve de unos 3 s, la fila queda cerrada con `ended_by = MANUAL`.
7. **Bloques 8 y 9 (misma etiqueta y antirrebote).** Con un Rato iniciado en un Espacio, toca la etiqueta una vez: termina. Toca otra vez en menos de 5 s: no debe empezar ni terminar nada. Anota cuántos Ratos nuevos aparecen.
8. **Bloque 10 (persistencia).** Con un Rato activo, cierra la app desde Recientes y ábrela. Esperado: el Rato sigue activo con el tiempo correcto.
9. **Bloque 11 (Historial con duración).** Con un Rato terminado, abre Historial. Esperado: la Llegada que lo inició lleva "· N min", un Rato manual es una fila propia "Rato · … · N min", sin segundos.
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
