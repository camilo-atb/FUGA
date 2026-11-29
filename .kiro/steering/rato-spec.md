# FUGA — Spec: Rato

Spec de implementación de una función nueva. Se lee junto con `visual-design.md` (colores, tipografía, componentes, movimiento y accesibilidad se toman de ahí; este documento no los redefine).

> **Estado (28 de noviembre de 2026).** **Alcance MVP aprobado por el propietario: decisión D32** (`.kiro/specs/fuga-mvp/decisions.md`, 4.15). **El propietario aprobó los 17 puntos D32-N1 a D32-N17 el 28 de noviembre de 2026** (dos cambiaron frente a la recomendación: N8 y N9). Nada está verificado en el teléfono; el código empieza en la fase R1.
>
> **Qué está dentro.** Llegada, empezar un Rato, Rato activo, terminar el Rato, Historial. Inicio manual desde Inicio; terminar con un botón o con la misma etiqueta; guardar inicio, fin, duración, ids de intención y espacio y copias de sus nombres; un solo Rato activo (transacción del DAO); Invitaciones suspendidas mientras hay un Rato activo; duración en minutos sin segundos; el Historial muestra la duración sin duplicar la Llegada.
>
> **Marcas en este documento.** **[MVP]** = dentro del alcance. **[Rato v2 / FUTURE]** = documentado, NO se construye (recordatorio de 3 h, notas, ocultar el tiempo, notificación con cronómetro, frase semanal, estadísticas, pausa, cambio de espacio durante un Rato, recuperación avanzada tras reinicio, categorías, metas, rachas, gamificación). **[APROBADO: D32-Nx]** = decisión del propietario del 28 de noviembre de 2026. Ya no queda ningún punto pendiente. El cierre automático de 12 h **entra** en el MVP (N9).
>
> **Reconciliación.** Este documento se alineó con la dirección visual oficial (`visual-design.md`): Llegada y Arrival (nunca "Visita"), tarjeta de Llegada no bloqueante, sin candado, sin icono de ojo, minutos sin segundos, tokens Bosque. El análisis completo, la tabla y las fases R1, R2 y R3 están en `docs/rato-reconciliation.md`. Los 17 puntos aprobados (D32-N1 a D32-N17) están en `decisions.md` 4.15. El nombre del código es `Rato` (aprobado, N1; no `Session`, porque `Session` ya significa el uso continuo de una app observada); el texto original de este documento se conserva donde se indica como historial.
>
> **Prevalece.** Si este documento y `visual-design.md` discrepan, manda `visual-design.md`. Si discrepan con `requirements.md` (requisito 18) o `design.md`, mandan esos.

---

## 1. Qué es y por qué existe

Hoy el ciclo de FUGA termina en la llegada: la persona toca la etiqueta NFC, se registra la llegada y no pasa nada más. Pero lo importante empieza ahí: leer, entrenar, estar sin el celular.

Un **rato** es el tiempo que la persona decide pasar en un espacio o con una intención. Se empieza al llegar a un espacio (si ella lo elige) o a mano, y se termina volviendo a tocar la etiqueta o con un botón. FUGA mide cuánto duró y lo muestra sin juzgar. **Nunca afirma que se hizo una actividad** (R9.17): dice "42 min en Mesa de lectura", no "leíste" [MVP].

**Ciclo MVP:** invitación → llegada → rato → historial. (El original terminaba en "reflexión"; la frase semanal es Rato v2 / FUTURE.)

### Qué NO es

- No es un pomodoro: no hay intervalos, descansos ni objetivos de duración.
- No es una lista de tareas: no hay casillas, vencimientos ni "pendiente".
- No es un tablero de estadísticas: no hay gráficas, rachas, metas, puntos ni comparaciones.
- No bloquea nada ni exige nada: un rato nunca es obligatorio.

### Prueba de pertenencia

Esta función existe solo porque FUGA tiene intenciones y espacios. Si se quitara el NFC y las intenciones, el rato no tendría sentido. Esa es la señal de que no es productividad genérica.

---

## 2. Vocabulario

| Dominio (código, **APROBADO: D32-N1**) | Español (UI) | English (UI, **APROBADO: D32-N1**) |
|---|---|---|
| `Rato` (antes `Session` en este documento) | Rato | Stay ("Session" nunca como nombre de producto) |
| Empezar | Empezar un rato | Start a stay |
| Terminar | Terminar el rato | End the stay |
| En curso | En curso | In progress |

- **`Session` ya existe en FUGA**: es el uso continuo de una app observada (`SessionTracker`, `session_key`, requisito 4, glosario). Por eso el código del Rato **no** usa `Session` ni en la entidad ni en la etiqueta en inglés **[APROBADO: D32-N1]**. Casos de uso: `StartRato`, `EndRato`, `ObserveActiveRato`.
- En español se usa "rato" porque suena a tiempo propio, no a trabajo. El original de este documento proponía "Session" en inglés; se conserva aquí como historial.
- Nunca usar: temporizador, sesión de trabajo, tarea, meta, productividad, enfoque (en el sentido de rendimiento).
- Nunca asumir el verbo de la actividad. La intención es texto libre ("Quiero volver a leer"); la app no puede decir "Leíste 42 min". Copy neutro: "42 min en Mesa de lectura".

---

## 3. Reglas de negocio (dominio)

Estas reglas viven en el módulo de dominio (Kotlin puro, sin Android) y se prueban con un `Clock` inyectado.

1. **[MVP]** **Un solo rato activo a la vez** (garantizado en una transacción del DAO).
2. **[MVP]** Un rato empieza por **toque NFC** (`startedBy = NFC`, solo si la persona elige "Empezar un rato" en la tarjeta de Llegada) o **a mano desde Inicio** (`startedBy = MANUAL`).
3. **[MVP]** Un rato termina por **toque NFC de la misma etiqueta** (`NFC`), por **botón** (`MANUAL`) o por el **cierre automático a las 12 h** (`AUTO_CAP`, regla 7).
4. **[MVP]** **Antirrebote:** una lectura NFC puede dispararse dos veces. Se usa el antirrebote que ya existe (`ArrivalDebounce`, 5 s, tiempo monotónico, PROVISIONAL): un toque repetido de la misma etiqueta ni empieza ni termina un rato.
5. **[APROBADO: D32-N5]** Un rato de **menos de 60 segundos** se guarda y se muestra "Menos de 1 min". Sin descarte, sin "Deshacer", sin logros ni estadísticas. (Texto original superado: se descartaba con "Deshacer" 5 s.)
6. **[MVP]** **Duración = fin − inicio**, con la hora de pared inyectada (epoch UTC). Si por un cambio de hora resulta negativa, se trata como 0. Se guarda en `duration_seconds` al terminar.
7. **[MVP, APROBADO: D32-N9, CAMBIO frente a la recomendación]** **Cierre automático a las 12 h:** un rato activo desde hace 12 h o más (reloj inyectado) se cierra con `ended_by = AUTO_CAP`, `unclosed = true` y fin = inicio + 12 h (`duration_seconds = 43 200`); se muestra como "Rato sin cerrar" (EN "Unfinished stay") y no entra en ninguna frase semanal. Se evalúa al abrir la app, en el refresco por minuto y antes de empezar o terminar; no hay servicio, alarma ni notificación. 12 h menos 1 ms sigue activo. "Ajustar la hora de fin" es Rato v2.
8. **[Rato v2 / FUTURE]** ~~Recordatorio a las 3 h~~ (notificación, "Sigo aquí"). Pasa a Rato v2 (N9).
9. **[MVP]** **Invitaciones suspendidas** mientras hay un rato activo, también en Demo_Mode **[APROBADO: D32-N4]**. Se implementa como un motivo nuevo del planificador (`SkipReason.RATO_ACTIVE`). Las invitaciones suprimidas no se registran en el historial ni como rechazadas o ignoradas (R10.17).
10. **[MVP]** Eliminar una intención o un espacio con un rato activo **no lo interrumpe** ni cambia el historial: el rato guarda una copia del texto de la intención y del nombre del espacio **[APROBADO: D32-N14]** (consecuencia de privacidad: borrar el espacio no borra su nombre de los ratos ya guardados; lo borran "Eliminar el historial" y la retención de 90 días).
11. **[MVP]** El toque que **termina** un rato no anota una Llegada nueva **[APROBADO: D32-N13]**. Una etiqueta de **otro** espacio (o cualquier etiqueta durante un rato manual) anota la Llegada como hoy y deja el rato sin cambios, sin pregunta, con confirmación neutral **[APROBADO: D32-N6]**.

### Resultado de un toque NFC

**MVP (nombres aprobados, `:domain` puro).** La función pura `RatoTapPolicy.decide(active, tappedSpaceId, ratoOfferPossible)` devuelve `RecordArrival(offerRato)` (sin rato activo, o con un rato de otro espacio o manual) o `EndRato` (rato activo del mismo espacio). `Ignored` lo decide antes `ArrivalDebounce`. No hay `SpaceChangeNeedsChoice` en el MVP. Detalle en `design.md`, "Rato (MVP) as designed".

**Texto original de este documento (historial, SUPERADO en lo que contradice lo anterior):**

```kotlin
sealed interface TapOutcome {
    data class ArrivalRegistered(val arrival: Arrival, val space: Space) : TapOutcome  // la UI ofrece "Empezar un rato"
    data class SessionEnded(val session: Session) : TapOutcome                         // mismo espacio, rato activo
    data class SpaceChangeNeedsChoice(val active: Session, val newSpace: Space) : TapOutcome
    data object Ignored : TapOutcome                                                    // antirrebote
}

interface HandleSpaceTap { operator fun invoke(spaceId: String): TapOutcome }
```

Lógica:

```
al leer etiqueta del espacio S, ahora = clock.now():
  si hubo toque de S hace menos de 5 s            -> Ignored
  active = repo.active()
  si active == null                                -> registrar llegada; ArrivalRegistered
  si active.spaceId == S                           -> cerrar (NFC); SessionEnded
  si no                                            -> SpaceChangeNeedsChoice
```

**[Rato v2 / FUTURE]** `SpaceChangeNeedsChoice` y su hoja inferior ("Terminar el rato y empezar aquí" / "Seguir con el rato actual").

### Casos de uso

**[MVP, aprobados]** `StartRato(intentionId, spaceId?, arrivalId?, startedBy)`, `EndRato(endedBy, endedAt)`, `ObserveActiveRato`.

**[Rato v2 / FUTURE]** `DiscardSession`, `AddNoteToSession`, `AdjustSessionEnd`, `GetWeekSummary` (descartar con "Deshacer" depende de D32-N5).

---

## 4. Datos (Room)

**MVP (Room 9, `MIGRATION_8_9`, esquema `9.json`) [APROBADO: D32-N11].** Tabla `rato` (singular, como `arrival`), ids `Long` autogenerados (corrección de coherencia: el original usa UUID y todas las tablas de FUGA usan `Long`). Columnas: `id`, `started_at_ms`, `ended_at_ms` (NULL = activo), `duration_seconds`, `started_by` (NFC o MANUAL), `ended_by` (NFC, MANUAL o AUTO_CAP), `unclosed` (0 o 1), `intention_id` (sin clave foránea, 10.14), `space_id` (clave foránea `SET NULL`), `arrival_id` (clave foránea `SET NULL`, único), `intention_text_snapshot`, `space_name_snapshot`, `demo`. Sin `note` (Rato v2). `unclosed` es 1 solo cuando FUGA cerró el rato a las 12 h. "Un solo rato activo" se garantiza con una transacción del DAO (Room no tiene índice parcial único). "Eliminar el historial" borra también los ratos cerrados; la retención de 90 días cuenta desde `started_at_ms`; un rato activo no se borra. Detalle en `design.md`.

**Texto original de este documento (historial, SUPERADO por la propuesta anterior en lo que contradice):**

```kotlin
@Entity(
    tableName = "sessions",
    indices = [Index("startedAtEpochMs"), Index("endedAtEpochMs")]
)
data class SessionEntity(
    @PrimaryKey val id: String,                 // UUID
    val intentionId: String?,
    val spaceId: String?,
    val arrivalId: String?,                     // llegada que lo originó, si hubo
    val intentionTextSnapshot: String,          // copia: el historial no cambia si se edita o borra
    val spaceNameSnapshot: String?,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long?,                  // null = en curso
    val startedBy: String,                      // NFC | MANUAL
    val endedBy: String?,                       // NFC | MANUAL | AUTO_CAP
    val unclosed: Boolean = false,              // true si lo cerró AUTO_CAP y nadie lo ajustó
    val note: String?                           // máx. 140 caracteres
)
```

- Guardar siempre en **epoch UTC**. El formato local se aplica al mostrar.
- Consulta del rato activo: `SELECT * FROM sessions WHERE endedAtEpochMs IS NULL LIMIT 1` como `Flow`.
- Garantizar el "un solo rato activo" dentro de una **transacción** en el DAO (`@Transaction`): comprobar y escribir juntos.
- Añadir una migración de Room (nueva tabla) y probarla.
- Todo local. Sin INTERNET. Sin sincronización.

---

## 5. Pantallas

### 5.1 Llegada [MVP] (completa `visual-design.md` 8.3 con las dos acciones; ver abajo)

```
┌────────────────────────────────┐
│          ◯  (anillo)           │  animación única de 900 ms
│                                │
│  Llegada anotada: Mesa de      │  cuerpo (texto vigente)
│  lectura.                      │
│  Solo se anota que estuviste   │  nota (texto vigente; sin candado)
│  cerca.                        │
│                                │
│  [   Empezar un rato   ]       │  misma jerarquía y tamaño que la otra
│  [ Solo registrar la llegada ] │  (ninguna es obligatoria)
└────────────────────────────────┘
```

**[MVP] Alineado con `visual-design.md` 8.3 (los bocetos de arriba son el original de este documento, SUPERADOS donde contradicen esto):**

- **No es una pantalla completa ni una hoja con "Listo".** Es la tarjeta de Llegada vigente (superpuesta abajo, no modal, no bloquea el resto de la pantalla) con el anillo de 900 ms una vez, la vibración breve de confirmación y la región en vivo cortés, y sin sonido. No muestra la intención (R9.17).
- La llegada ya quedó registrada al tocar. "Solo registrar la llegada" cierra la oferta sin más y no crea ningún rato. Ninguna acción es obligatoria; ir a otra pantalla también cierra la oferta.
- **[APROBADO: D32-N2]** Con la oferta visible la tarjeta no se cierra sola (una elección no puede tener un límite de tiempo). Sin oferta (ya hay un rato activo, o no hay ninguna intención activa) se conserva la confirmación de unos 3 s.
- **[APROBADO: D32-N12]** El rato usa la intención vinculada al espacio; si no hay, la intención activa más reciente; si no hay ninguna, no se ofrece el rato.
- Si no hay espacio vinculado a la etiqueta (etiqueta sin registrar), se mantiene el flujo "Registrar como espacio" y no hay rato.

### 5.2 Rato en curso

```
┌────────────────────────────────┐
│ ←                              │  (sin icono de ojo: el ojo está prohibido)
│     (Claro pequeño, 140 dp)    │  luz encendida, sin animación
│                                │
│  Quiero volver a leer          │  intencionDisplay
│  Mesa de lectura · desde 6:24  │  cuerpoSuave
│                                │
│          42 min                │  Figtree 600, 48 sp, cifras tabulares
│                                │
│  [   Terminar el rato   ]      │  primaria
└────────────────────────────────┘
```

- **[MVP]** El tiempo se muestra en minutos ("42 min", "1 h 05 min", "Menos de 1 min") y se actualiza como máximo cada minuto. **Sin segundos**: contar segundos genera ansiedad.
- **[Rato v2 / FUTURE]** ~~Ocultar el tiempo~~ (icono de ojo y preferencia en DataStore). El ojo está prohibido por la dirección visual; si algún día se construye, necesita otro icono.
- **[MVP]** Sin botón de pausa (la pausa es Rato v2). Si se interrumpe, se termina el rato y se empieza otro.
- **[MVP]** El Claro no se anima. La pantalla comunica calma, no cuenta regresiva.
- **[MVP]** Salir de la pantalla no termina el rato. Es una **ruta**, no un destino de la barra (D30: siguen cinco destinos) **[APROBADO: D32-N17]**.

### 5.3 Inicio con un rato activo

- **[APROBADO: D32-N8]** La intención sigue siendo la protagonista, con una línea debajo: "En Mesa de lectura desde 6:24 p. m. · 42 min".
- **[APROBADO: D32-N8]** La única acción primaria (relleno `primario`) pasa a ser **"Terminar el rato"**; "Empezar un rato" no se muestra; "Detener la detección" conserva su contorno (excepción aprobada); si la detección está detenida, "Iniciar la detección" pasa a ser una acción terciaria y el estado un chip.
- **[APROBADO: D32-N8, CAMBIO frente a la recomendación]** Sin rato activo y con al menos una intención: "Empezar un rato" es una acción **SECUNDARIA tonal visible** (`primarioSuave`, 56 dp), no terciaria. No es la acción primaria, así que la regla "con la detección activa no hay botón primario relleno en Inicio" se mantiene; "Detener la detección" sigue con contorno. Conflicto con 6 y 8.1 de `visual-design.md` reconciliado allí (el tonal no cuenta como primaria).

### 5.4 Inicio manual

- Toque en "Empezar un rato" en Inicio.
- Si hay una sola intención activa: empieza directamente. Si hay varias: hoja inferior para elegir una (filas en `intencionMedia`).
- `spaceId = null`, `startedBy = MANUAL`.
- Importante para la demo: permite probar la función **sin etiqueta NFC**. Cualquier jurado puede verla funcionando.

### 5.5 Cierre del rato

**[MVP, APROBADO: D32-N16]** Un mensaje breve y no bloqueante (unos 3 s, región en vivo cortés, el mismo patrón que la Llegada, sin botón "Listo"): "Rato terminado: 42 min en Mesa de lectura" (o con la intención si el rato fue manual). Sin notas, sin elogios, sin comparaciones.

**[Rato v2 / FUTURE]** La nota ("Añadir una nota", hasta 140 caracteres) y todo lo que sigue en esta sección hasta el final de 5.5. Original de este documento:

Hoja inferior o pantalla breve tras terminar:

```
  Rato terminado                   tituloSeccion
  42 min en Mesa de lectura        tituloPantalla
  Quiero volver a leer             intencionMedia

  Añadir una nota                  terciaria (opcional, no se muestra el campo por defecto)

  [          Listo          ]      primaria
```

- La nota es **opcional y escondida**: un campo de hasta 140 caracteres con el texto de ayuda "¿Algo que quieras recordar?". Sin puntuaciones, sin estados de ánimo, sin etiquetas.
- Sin elogios ("¡Buen trabajo!") ni comparaciones con ratos anteriores.

### 5.6 Notificación del rato [Rato v2 / FUTURE: no se construye]

En el MVP el rato no usa notificación, cronómetro, servicio en primer plano ni permiso nuevo; la lista de permisos (R13.3) no cambia. La fuente de verdad es la hora de inicio guardada en Room. Original de este documento:

- Canal "Rato en curso", importancia **baja**, sin sonido ni vibración.
- Título: la intención. Texto: "En Mesa de lectura". Acción: "Terminar el rato".
- Cronómetro del sistema: `setUsesChronometer(true)`, `setWhen(startedAtEpochMs)`, `setShowWhen(true)`, `setOngoing(true)`, `setOnlyAlertOnce(true)`.
- Con "ocultar el tiempo" activado: sin cronómetro, solo "En curso".
- Si el permiso de notificaciones (Android 13+) está denegado, el rato funciona igual: la fuente de verdad es la hora de inicio guardada, no la notificación.
- No se necesita servicio en primer plano: no hay trabajo continuo.

### 5.7 Historial [MVP; APROBADO: D32-N7]

- Si el rato empezó con una Llegada, **la fila de esa Llegada gana la duración** y no hay una fila de rato aparte: una línea más en la fila de la Llegada: nombre del Espacio (Fraunces), "Después de una Invitación" si estaba ligada (DD3) y "Tiempo: 42 min". La Llegada sigue siendo una entrada (R10.16). El original decía que el rato "reemplaza" la entrada; eso se reinterpreta así para no contradecir R10.
- **Formato de la fila de un Rato, tres líneas [APROBADO provisionalmente para la entrega: D32-N7, 29 nov 2026]** (EN entre paréntesis), para un rato manual (sin espacio) o con espacio cuya Llegada ya fue purgada por la retención: (1) "Rato" ("Stay") con la hora al final de la línea; (2) el nombre de la Intención (copia) en Fraunces, sin truncar (si el rato tiene espacio, la copia del nombre del Espacio en esa línea); (3) "Tiempo: 42 min" ("Time: 42 min"), "Tiempo: Menos de 1 min" ("Time: Less than 1 min") o "Rato sin cerrar" ("Unfinished stay"). Motivo: más legible a fuente grande y no trunca la Intención. Descripción para TalkBack: una sola oración ("Demo" primero si corresponde, fecha y hora, "Rato", "Intención: …" o "Espacio: …", "Tiempo: …"). La forma de una línea "Rato · … · 42 min" queda superada.
- Un rato activo no aparece en el Historial. Etiqueta "Demo" cuando corresponde (10.4). Nombres tomados de las copias [APROBADO: D32-N14]. Un rato `unclosed` muestra "Rato sin cerrar" y no presenta las 12 h como tiempo pasado.
- Los ratos no se colapsan con "×N" (tampoco las Llegadas).
- Nodos: el Historial vigente usa un glifo por tipo y divisores de 1 dp (F11); la línea de recorrido de 2 dp no está construida y no es parte del Rato. "Rato sin cerrar" entra en el MVP (N9); ~~"Ajustar la hora"~~ **[Rato v2 / FUTURE]**.

### 5.8 Frase semanal [Rato v2 / FUTURE: no entra en el MVP]

La reflexión semanal es STRETCH, P2 (D29) y habla de Llegadas, no de ratos. Esta frase queda como idea posterior; no se construye. Original de este documento (historial):

- Se muestra en el encabezado del Historial, solo si hay al menos un rato cerrado en los últimos 7 días.
- Formato: **"Esta semana: 4 ratos, 3 h 20 min en total."**
- Sin comparaciones con la semana anterior, sin objetivos, sin "0 min" (si no hay datos, no se muestra).
- No cuenta los ratos "sin cerrar".
- Se puede desactivar en Ajustes → Privacidad.

---

## 6. Textos

**[MVP]** Claves propuestas con prefijo `rato_` en lugar de `session_` (para no chocar con la Sesión de uso). Entran en el MVP: empezar, terminar, en curso, desde, "Solo registrar la llegada", terminado y resumen, y "Menos de 1 min" (clave nueva). **[Rato v2 / FUTURE]**: notas, ocultar o mostrar el tiempo, recordatorio, "Sigo aquí", ajustar la hora, cambiar de espacio, `week_summary`. Entra en el MVP "Rato sin cerrar" (N9). **Eliminadas por N5:** descartado y deshacer. La columna English es el original (historial); la etiqueta inglesa aprobada es "Stay" y "Session" **no se usa** (**[APROBADO: D32-N1]**). Prohibido (N10): "leíste", "lo lograste", "buen trabajo", "completaste" y equivalentes. Todas las cadenas pasan la prueba de neutralidad (R17.6): sin "leíste", sin elogios.

| Clave | Español | English |
|---|---|---|
| `session_start` | Empezar un rato | Start a session |
| `session_end` | Terminar el rato | End session |
| `session_in_progress` | En curso | In progress |
| `session_since` | En %1$s desde %2$s | At %1$s since %2$s |
| `session_skip_start` | Solo registrar la llegada | Just log the arrival |
| `session_done_title` | Rato terminado | Session ended |
| `session_done_summary` | %1$s en %2$s | %1$s at %2$s |
| `session_add_note` | Añadir una nota | Add a note |
| `session_note_hint` | ¿Algo que quieras recordar? | Anything you'd like to remember? |
| `session_discarded` | Rato descartado (menos de 1 min) | Session discarded (under 1 min) |
| `session_undo` | Deshacer | Undo |
| `session_hide_time` | Ocultar el tiempo | Hide time |
| `session_show_time` | Mostrar el tiempo | Show time |
| `session_reminder` | ¿Sigues en %1$s? | Still at %1$s? |
| `session_still_here` | Sigo aquí | Still here |
| `session_unclosed` | Rato sin cerrar | Unfinished session |
| `session_adjust_end` | Ajustar la hora | Adjust the time |
| `session_change_space` | Terminar el rato y empezar aquí | End session and start here |
| `session_keep_current` | Seguir con el rato actual | Keep the current session |
| `week_summary` | Esta semana: %1$s, %2$s en total. | This week: %1$s, %2$s in total. |

- Duración: menos de 1 h → "42 min"; 1 h o más → "1 h 05 min". Usar plurales de Android para "rato / ratos" y "session / sessions". Nunca concatenar.
- Todo en sentence case, voz tranquila, sin exclamaciones.

---

## 7. Movimiento y accesibilidad

**Movimiento** (se rige por la sección 10 de `visual-design.md`)

- Empezar un rato: el anillo de la llegada se asienta (900 ms). Con movimiento reducido, aparece ya asentado.
- ~~Terminar: fundido de 300 ms hacia el cierre.~~ No está en la tabla de movimiento de `visual-design.md` (sección 10), así que **no se añade** ninguna animación nueva.
- El tiempo **no se anima** (sin contadores que ruedan ni dígitos que giran).
- Háptica: solo la que ya existe en la confirmación de la Llegada. No se añade háptica al empezar o terminar un rato (la dirección visual la limita a la Llegada).

**Accesibilidad**

- El tiempo **no es una `liveRegion`**: si TalkBack lo anunciara cada minuto, sería insoportable. Actualizar su `contentDescription` ("En curso, 42 minutos") para cuando la persona lo enfoque.
- Anunciar una sola vez, con `liveRegion` educada, "Rato empezado" y "Rato terminado, 42 minutos".
- ~~Botón de ojo con descripción de estado~~ **[Rato v2 / FUTURE]** (ocultar el tiempo; el ojo está prohibido).
- Botones primarios de 56 dp; todo lo interactivo de al menos 48 dp.
- Probar a escala de fuente 2,0: el tiempo grande (48 sp) debe poder partirse en dos líneas sin cortarse.
- Sin límite de tiempo en ninguna pantalla de decisión: nada que la persona deba elegir se cierra solo. Excepción aprobada: la confirmación de unos 3 s de la Llegada sin acciones, y (propuesta, D32-N16) el mensaje breve de rato terminado, que no tienen acción pendiente y se anuncian con región en vivo cortés.

---

## 8. Casos borde

**[MVP]** salvo donde diga lo contrario. Las filas con notificación, aviso a las 3 h, hoja de elección de espacio y permiso de notificaciones son **[Rato v2 / FUTURE]**. Reiniciar el teléfono: el rato sigue activo porque vive en Room; la recuperación avanzada (receptor de arranque, notificación) es Rato v2.

| Caso | Comportamiento |
|---|---|
| Doble lectura del NFC | Antirrebote de 5 s por etiqueta |
| El teléfono se reinicia con un rato activo | El rato sigue activo (está en Room). La notificación se recrea al abrir la app; opcional: receptor de arranque |
| La app es cerrada por el sistema | Sin efecto: el rato vive en Room, no en memoria |
| Cambio de hora o de zona horaria | Epoch UTC; duración negativa = 0 |
| Cambio de hora de verano | Sin efecto (epoch) |
| Se toca la etiqueta de otro espacio con un rato activo | Hoja de elección (sección 3) |
| Se elimina la intención o el espacio durante el rato | El rato continúa; el historial conserva los nombres copiados |
| NFC apagado al terminar | Se termina con el botón; siempre disponible |
| Rato olvidado | Cierre automático a las 12 h (`AUTO_CAP`, `unclosed`), mostrado como "Rato sin cerrar" (N9). El aviso a las 3 h es Rato v2 |
| Dos ratos "activos" por un error | La transacción del DAO lo impide; si ocurriera, el más antiguo se cierra como `AUTO_CAP` |
| "Eliminar el historial" | Elimina también los ratos |
| Permiso de notificaciones denegado | El rato funciona igual, sin notificación |
| Etiqueta sin espacio registrado | Flujo "Registrar como espacio" (sin rato) |

---

## 9. Pruebas

**[MVP]** Las pruebas del MVP están en `tasks.md`, grupo 20 (tareas 20.1 a 20.15, fases R1, R2 y R3). En las listas de abajo (original) quedan fuera las de frase semanal, notificación y permiso de notificaciones (**[Rato v2 / FUTURE]**); "Toque de otro espacio" se prueba con el comportamiento propuesto (la Llegada se anota y el rato sigue, **[APROBADO: D32-N6]**); "Rato de 59 s" se guarda y se muestra "Menos de 1 min" (**[APROBADO: D32-N5]**); el cierre automático a las 12 h se prueba en 12 h exactas y 12 h menos 1 ms (**[APROBADO: D32-N9]**). El guion de demo del MVP no incluye la notificación con cronómetro ni la frase semanal.

**Unitarias del dominio** (con `FakeClock` y repositorio en memoria)

- Toque sin rato activo → `ArrivalRegistered`.
- Toque del mismo espacio con rato activo → `SessionEnded` con la duración correcta.
- Dos toques a menos de 5 s → el segundo es `Ignored`.
- Toque de otro espacio con rato activo → `SpaceChangeNeedsChoice`.
- Rato de 59 s → descartado; de 60 s → guardado.
- Duración negativa → 0.
- Cierre automático a las 12 h → `unclosed = true`, excluido de la frase semanal.
- Invitación con rato activo → suprimida y sin registro.
- Frase semanal: ignora ratos de hace más de 7 días y ratos sin cerrar.

**Instrumentadas / manuales**

- Migración de Room con datos previos.
- Empezar con NFC, cerrar la app, volver a abrirla: el rato sigue.
- Reiniciar el teléfono con un rato activo.
- Revocar el permiso de notificaciones durante un rato.
- Escala de fuente 2,0 y TalkBack en las pantallas 5.1, 5.2 y 5.5.

**Guion de demo (2 minutos)**

1. Invitación al pasar el umbral en una app observada.
2. Toque NFC → llegada → "Empezar un rato".
3. Notificación con el cronómetro.
4. Tocar de nuevo → cierre: "42 min en Mesa de lectura".
5. Historial con la línea de recorrido y la frase semanal.

(Si no hay etiqueta a mano, se usa el inicio manual de 5.4.)

---

## 10. Fuera de alcance (esta versión) = Rato v2 / FUTURE

Aprobado por el propietario el 28 de noviembre de 2026 (D32): **no se construye** el recordatorio de 3 horas (el cierre automático de 12 horas SÍ entra, N9), las notas, ocultar el tiempo, la notificación con cronómetro, la frase semanal, las estadísticas, la pausa, el cambio de espacio durante un rato, la recuperación avanzada tras un reinicio, las categorías, las metas, las rachas ni ninguna gamificación. Lista original:

Pausa del rato, categorías o etiquetas, metas de duración, rachas, puntos, calendario, programación de ratos, estadísticas por app, gráficas, compartir, sincronización, copias de seguridad y exportación, tiempo lejos de las redes, fricción (pantalla en grises, launcher).

Posibles ideas posteriores (cada una debe pasar la prueba de pertenencia de la sección 1): tiempo lejos de las apps observadas, programar un rato con un momento del día, exportación local de los datos, pausa de invitaciones por horario.

---

## 11. Orden de implementación

**[MVP] Fases vigentes (sustituyen a la tabla original de abajo):** **R1** dominio, entidad Room, migración 8 a 9, repositorio, regla de un solo rato y pruebas unitarias (tareas 20.1 a 20.5, unas 5 a 6 h). **R2** integración del toque NFC, inicio manual, terminar con la etiqueta y con el botón, Historial, persistencia y pruebas de duplicados (20.6 a 20.10, unas 4 a 5 h). **R3** pantallas, accesibilidad, estados vacíos, EN/ES, Bosque y Mar, fuente al 200 % y TalkBack (20.11 a 20.15, unas 5 a 7 h). Total del MVP: unas 14 a 18 h. Línea de corte en `docs/rato-reconciliation.md`, sección g: se recorta primero el pulido de R3; no se recorta el botón de terminar, el inicio manual, la regla de un solo rato ni la suspensión de Invitaciones; la cadena central no se sacrifica.

Original de este documento (historial): estimación aproximada, no un compromiso: unas 16 a 18 horas.

| Paso | Qué | Horas |
|---|---|---|
| 1 | Dominio: `Session`, reglas, `HandleSpaceTap`, `Clock`, pruebas unitarias | 3–4 |
| 2 | Room: entidad, DAO transaccional, migración, repositorio | 2–3 |
| 3 | Manejo del toque NFC conectado al dominio, antirrebote | 2 |
| 4 | Notificación (cronómetro, acción, canal, recordatorio a las 3 h) | 2 |
| 5 | Pantallas: Llegada actualizada, Rato en curso, cierre, Inicio con rato, inicio manual | 4–5 |
| 6 | Historial con ratos y "sin cerrar" | 1–2 |
| 7 | Casos borde y pruebas manuales | 2–3 |
| 8 | (Opcional) frase semanal | 1 |

**Encaje con el plan de 7 días de `visual-design.md`:** los pasos 1–3 se pueden hacer mientras se construye el tema base (P0). Los pasos 4–6 sustituyen a una parte de P1. Si falta tiempo, recortar en este orden: frase semanal, nota al cerrar, recordatorio a las 3 h, ocultar el tiempo. **No recortar** el inicio manual ni el cierre del rato.

---

## 12. Prompt para el agente

**Actualización (28 nov 2026):** donde el prompt dice `Session` léase `Rato` (propuesta, D32-N1); el alcance es solo el MVP (fases R1, R2, R3 y `tasks.md` grupo 20); la sección 10 es Rato v2 / FUTURE. Trabaja una tarea de `tasks.md` a la vez, con sus pruebas primero, y detente para revisión al final de R1 y de R2. Original:

```
Implementa la función "Rato" en FUGA siguiendo rato-spec.md y visual-design.md.

Restricciones:
- Android nativo con Kotlin y Jetpack Compose; Room y DataStore.
- El dominio (Session, reglas, HandleSpaceTap, casos de uso) va en un módulo
  Kotlin puro, sin imports de Android, con Clock inyectado.
- Sin permiso de INTERNET. Todo local.
- Una sola fuente de verdad: la hora de inicio guardada en Room. La
  notificación es solo una vista.
- Un solo rato activo, garantizado dentro de una transacción del DAO.
- Antirrebote de 5 s para lecturas NFC repetidas.
- Textos en strings.xml (es y en) con plurales; sin concatenar cadenas.
- Colores, tipografía, formas, botones, movimiento y accesibilidad según
  visual-design.md: una sola acción primaria por pantalla, objetivos táctiles
  de al menos 48 dp, soporte de fuente grande y TalkBack, movimiento reducido.
- No añadir pausa, metas, rachas, puntos, gráficas ni nada de la sección 10.

Haz primero los pasos 1 a 3 del orden de implementación, con sus pruebas
unitarias, y detente para que yo los revise antes de continuar con la interfaz.
```

---

## 13. Criterios de aceptación

- [ ] Tocar una etiqueta empieza una llegada y ofrece "Empezar un rato"; volver a tocarla termina el rato.
- [ ] Un rato también se puede empezar y terminar a mano, sin NFC.
- [ ] El tiempo se muestra en minutos, sin segundos. (Ocultarlo: Rato v2 / FUTURE.)
- [ ] Una lectura NFC duplicada no termina el rato por error.
- [ ] Un rato de menos de 1 minuto se guarda y se muestra "Menos de 1 min", sin descarte ni "Deshacer" [APROBADO: D32-N5].
- [ ] Un rato olvidado se cierra a las 12 h como "Rato sin cerrar" [APROBADO: D32-N9]. El aviso a las 3 h es [Rato v2 / FUTURE].
- [ ] La tarjeta de Llegada ofrece las dos acciones sin bloquear y ninguna es obligatoria [APROBADO: D32-N2].
- [ ] La Llegada guarda su anillo, vibración y anuncio accesible; la lista de permisos no cambió y no hay INTERNET.
- [ ] El rato sobrevive a cerrar la app y a reiniciar el teléfono.
- [ ] Las invitaciones se suspenden durante un rato.
- [ ] El historial muestra la duración sin colapsar ratos ni mostrar totales (la frase semanal es Rato v2 / FUTURE).
- [ ] Ninguna pantalla tiene pausa, metas, rachas, puntos ni gráficas.
- [ ] Probado en claro, oscuro, español, inglés, fuente 2,0 y TalkBack.
- [ ] Todo funciona sin INTERNET.
