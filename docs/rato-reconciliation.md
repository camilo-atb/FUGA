# Rato MVP: reconciliación con la dirección visual y las especificaciones

Estado: documento de trabajo del 28 de noviembre de 2026, **actualizado el mismo día tras la aprobación de D32-N1 a D32-N17** (sección h). Nada está verificado en el dispositivo; el código empieza en la fase R1.

Fuentes leídas: `.kiro/steering/rato-spec.md` (nuevo), `.kiro/steering/visual-design.md` (oficial), `.kiro/steering/visual-design (2).md` (copia antigua, sin tocar), `product.md`, `technical-conventions.md`, `requirements.md`, `design.md`, `decisions.md`, `tasks.md`, `docs/current-status.md` y, solo para ver el estado actual, el código de `:domain` (historial, invitaciones, límites) y de `:app` (llegadas, historial, inicio, base de datos).

## a) Resumen

- El propietario aprobó el **Rato MVP** el 28 de noviembre de 2026 (decisión **D32**). Alcance aprobado: Llegada, empezar un Rato, Rato activo, terminar el Rato, Historial. Todo lo demás de `rato-spec.md` queda como **Rato v2 / FUTURE** (sección c del propietario, tabla en 5 de este documento).
- Los **17 puntos** (D32-N1 a D32-N17) fueron **APROBADOS por el propietario el 28 de noviembre de 2026** (valores finales en la sección h; N8 y N9 cambiaron frente a la recomendación). El análisis original se conserva como historial.
- Los cambios que son solo de coherencia (ids `Long` en lugar de UUID, vocabulario Llegada, sin candado ni ojo, sin frase semanal en el MVP, minutos sin segundos, tiempo de pared inyectado) se aplicaron sin pedir permiso y se marcan como "corrección de coherencia".
- El archivo `visual-design (2).md` reintroducía reglas ya superadas. Por D32-N3 se archivó como `docs/history/visual-design-v1-superseded.md` con una nota de ARCHIVADO; no es regla activa.
- Riesgo principal: tiempo. Faltan 6 días para la entrega (4 de diciembre de 2026, 2:00 p. m. PT) y los dos últimos están reservados para congelar, instalar limpio y grabar. La estimación de `rato-spec.md` (16 a 18 horas) se reduce al alcance MVP a unas 14 a 18 horas con pruebas (sección g). La cadena central (detección, Invitación, Llegada, Historial) no se sacrifica.

## b) Tabla de reconciliación

Leyenda de "estado actual (código)": **Existe** = ya está construido y probado en el PC (no verificado en el teléfono); **Parcial** = existe una base reutilizable; **No existe** = hay que construirlo.

| Elemento visual | Comportamiento esperado | Requisito relacionado | Estado actual (código) | Conflicto detectado | Decisión necesaria |
|---|---|---|---|---|---|
| Tarjeta de Llegada con acciones | Al leer una etiqueta registrada se anota la Llegada y la tarjeta ofrece "Empezar un rato" y "Solo registrar la llegada". Ninguna es obligatoria. Superpuesta abajo, no modal | 9.4, 9.17, 18.1 a 18.3 | Parcial: `SpacesController.arrivalNotice` y la tarjeta (unos 3 s, `ARRIVAL_MESSAGE_MS`), sin acciones ni cierre | La tarjeta aprobada (F10) se cierra sola en unos 3 s y no puede alojar una elección | D32-N2 |
| "Solo registrar la llegada" | Cierra la oferta. La Llegada ya estaba guardada. No se crea ningún Rato | 18.2 | No existe | La palabra "registrar" sugiere que aún falta guardar; la Llegada ya está guardada | D32-N2 (texto) |
| Anillo, vibración y región en vivo | Se conservan: anillo 900 ms una vez, `performHapticFeedback`, región en vivo cortés, sin sonido | 9.17, 17.18 | Existe (`ArrivalRing`, `HapticArrivalFeedback`) | Ninguno. Con movimiento reducido el anillo aparece asentado | Ninguna |
| Pantalla de Rato activo | Ruta propia (no es un destino de la barra), Claro pequeño, intención, nombre del Espacio y hora de inicio, tiempo en minutos, un botón "Terminar el rato" | 18.5 a 18.8 | No existe | `rato-spec.md` dibuja el icono de ojo y un Claro sin animar; el ojo está prohibido | D32-N17 |
| Tiempo en minutos | "42 min", "1 h 05 min", "Menos de 1 min". Sin segundos. Se actualiza cada minuto. No es región en vivo | 18.8, 14.x | No existe | Ninguno (corrección de coherencia: sin segundos) | Ninguna |
| Terminar con botón | "Terminar el rato" siempre disponible, también con el NFC apagado | 18.9 | No existe | Ninguno | Ninguna |
| Terminar con la misma etiqueta | Tocar la etiqueta del Espacio donde empezó cierra el Rato | 18.10 | No existe | R9.4 dice que toda lectura registrada anota una Llegada | D32-N13 |
| Inicio manual desde Inicio | Con una intención activa y sin Rato: acción secundaria tonal "Empezar un rato" (N8 aprobado). Varias intenciones: hoja para elegir. `spaceId` nulo | 18.4 | No existe | La regla "sin botón relleno con la detección activa" se entiende como "sin acción primaria"; el tonal no es primaria | D32-N8 (aprobado, cambiado) |
| Inicio con Rato activo | La intención sigue siendo la protagonista; una línea con el Espacio y el tiempo; acción principal "Terminar el rato"; el estado de la detección es un chip | 18.6, 8.1 | Parcial: `HomeScreen`, `leadRank`, chip de estado | Cambia la regla "una acción principal por estado" y `leadRank` | D32-N8 |
| Invitaciones suspendidas | Mientras hay un Rato activo no se genera ninguna Invitación. El resultado no se guarda | 18.12, 10.17, 6.7 | Parcial: `InvitationPlanner`, `SkipReason` (7 motivos), `LimitsBook` | Hace falta un motivo nuevo y una regla de orden; Demo_Mode | D32-N4 |
| Fila de Historial del Rato | Tres líneas (aprobado provisionalmente para la entrega, 29 nov 2026): "Rato" con la hora al final; la Intención (copia) en Fraunces, sin truncar; "Tiempo: 42 min", "Tiempo: Menos de 1 min" o "Rato sin cerrar". Hora en `textoSuave` | 18.14, 10.x | Parcial: `HistoryRepository`, `HistoryMerger`, filas de F11 | Una fila es una oración para TalkBack | D32-N7 |
| Fusión Llegada + Rato en Historial | La fila de la Llegada gana una línea de duración ("Tiempo: 42 min") bajo el nombre del Espacio y, si hay, "Después de una Invitación". No hay una fila de Rato aparte para esa Llegada | 18.15, 10.16, 10.17 | Parcial (la fila de Llegada existe) | `rato-spec.md` dice que "reemplaza" la entrada; R10 dice que cada Llegada es una entrada | D32-N7 |
| Copias de nombres (snapshots) | El Rato guarda una copia del texto de la intención y del nombre del Espacio. El Historial no cambia si se edita o elimina | 18.13, 10.14, 9.8 | No existe | Una Llegada suelta muestra "Espacio eliminado"; la fila del Rato mostraría el nombre. Los nombres quedan guardados tras borrar el Espacio | D32-N14 |
| Un solo Rato activo | Garantizado en una transacción del DAO | 18.3 | No existe (hay transacciones en `ArrivalRepository` como modelo) | Room no admite índice parcial único; se garantiza con `@Transaction` | Ninguna (nota de diseño) |
| Antirrebote | Mismo valor que hoy: 5 s por etiqueta, tiempo monotónico | 9.17 nota, 18.11 | Existe (`ArrivalDebounce`, 5 s PROVISIONAL) | Ninguno; el valor sigue sin aprobación del propietario | Ninguna |
| Rato de menos de 60 s | Se guarda y se muestra "Menos de 1 min" (N5 aprobado; el descarte con "Deshacer" de `rato-spec.md` original queda superado) | 18.16 | No existe | El "Deshacer" en snackbar no está aprobado; descartar oculta un registro | D32-N5 |
| Etiqueta de otro Espacio durante un Rato | La Llegada se anota como hoy. El Rato sigue. Sin pregunta | 18.17 | No existe | `SpaceChangeNeedsChoice` queda fuera del MVP | D32-N6 |
| Demo_Mode durante un Rato | La suspensión de Invitaciones aplica en ambos perfiles. El Rato guarda la marca Demo y el Historial la muestra | 18.12, 18.18, 11.x, 10.4 | Parcial (`demo` en `arrival` y `invitation_record`) | `rato-spec.md` no menciona Demo | D32-N4 y D32-N15 |
| Borrar historial y retención | "Eliminar el historial" borra también los Ratos. Retención de 90 días por `started_at_ms`. Un Rato activo no se borra ni se purga | 18.19, 10.7, 10.8 | Parcial (`HistoryRepository.deleteAll`, `purgeExpired`) | Los Ratos activos no son entradas; hay que excluirlos de ambas operaciones | D32-N11 |
| Vocabulario Rato / Session / Llegada | Código: `Rato`. Español: "Rato". Inglés: etiqueta pendiente. "Llegada" y "Arrival", nunca "Visita" | 17.2, glosario | Existe "Llegada/Arrival" (F12) | `Session` ya es el término de dominio del uso de una app observada | D32-N1 |
| Notificación del Rato (cronómetro) | Fuera del MVP. No hay notificación ni servicio | R13.3 sin cambios | No existe | Ninguno | Rato v2 / FUTURE |
| Recordatorio a las 3 h | Fuera del MVP (pasa a Rato v2 por N9) | n/a | No existe | Ninguno | Rato v2 / FUTURE |
| Cierre automático a las 12 h ("sin cerrar") | **Dentro del MVP (N9 aprobado)**: `AUTO_CAP`, `unclosed`, fin = inicio + 12 h | 18.24 | No existe | Ninguno | D32-N9 (aprobado, cambiado) |
| Notas del Rato | Fuera del MVP | n/a | No existe | Ninguno | Rato v2 / FUTURE |
| Ocultar el tiempo | Fuera del MVP; el icono de ojo está prohibido | n/a | No existe | El ojo evoca vigilancia (`visual-design.md`, sección 7) | Rato v2 / FUTURE |
| Frase semanal | Fuera del MVP. La reflexión semanal es STRETCH, P2, D29 | 10.21, 10.22 | No existe | `rato-spec.md` 5.8 la describe con ratos y minutos; D29 habla de Llegadas | Rato v2 / FUTURE |
| Icono de ojo (copia (2)) | No se usa. Detección = disco de luz | 14.1 | Existe el disco | La copia (2) lo reintroduce | D32-N3 |
| Candado (copia (2) y `rato-spec.md` 5.1) | No se usa. "Solo en este teléfono" con icono de teléfono | 14.1 | Sin candado en el código | Ambos archivos lo dibujan | D32-N3 (la copia (2)); corregido en `rato-spec.md` |
| "x N" en el Historial (copia (2)) | No aprobado. Cada Llegada e Invitación es una entrada | 10.16, 10.17 | No existe | La copia (2) lo exige | D32-N3 |
| Botones "Voy a ello / Seguir un rato" (copia (2)) | No se usan. Las acciones vigentes son "Ver opciones", "Más tarde" y "Ahora no" | 7.x | Las acciones vigentes existen | La copia (2) cambia el contrato de la Invitación; además "Seguir un rato" choca con el nuevo "Rato" | D32-N3 |
| Luz 35 % / 10 % (copia (2)) | Vigente: oscuro 45 % y 18 %; claro `superficieElevada` al 85 % y 40 % (revisión en el teléfono, F3 y F4) | 17.17 | Existe | La copia (2) vuelve a 35 % y 10 % | D32-N3 |
| Llegada que nunca se cierra (copia (2)) | No. La tarjeta no bloquea la pantalla | 9.4 | Existe la tarjeta breve | La copia (2) dibuja una pantalla completa con dos botones | D32-N3 y D32-N2 |
| "Visita" y "Llegada" mezclados (copia (2)) | Solo "Llegada" y "Arrival" | 17.6 | Corregido (F12) | La copia (2) usa ambos | D32-N3 |
| Opción Material You (copia (2)) | No se construye (D28) | 17.9 | No existe | La copia (2) la lista como opción | D32-N3 |
| Barra de 4 destinos (copia (2)) | Siguen cinco destinos (D30) | 14.1 | Cinco destinos | La copia (2) recomienda mover Apps | D32-N3 |
| Confirmación al terminar el Rato | Mensaje breve y no bloqueante: "Rato terminado: 42 min en <Espacio o intención>" | 18.9 | No existe | `rato-spec.md` 5.5 pide una hoja con botón "Listo" | D32-N16 |
| Intención del Rato iniciado desde una Llegada | La intención vinculada al Espacio. Sin ella, la intención activa más reciente. Sin ninguna, no se ofrece el Rato | 18.1, D16 | No existe | `rato-spec.md` no dice qué pasa si el Espacio no tiene intención | D32-N12 |

## c) Conflictos numerados

Cada conflicto lleva su identificador `D32-Nx`. Todos están **APROBADOS** (sección h); el texto de cada uno es el análisis original.
> **APROBADO por el propietario el 28 de noviembre de 2026 (D32-N1 a D32-N17).** Las "Recomendación" y "Decisión necesaria" de abajo son el análisis original y se conservan como historial. **Los valores finales son los de la sección h.** Dos puntos cambiaron frente a la recomendación: **N8** (acción secundaria tonal, no terciaria) y **N9** (el cierre automático a las 12 h entra en el MVP).

### D32-N1. Nombre: `Session` ya existe

- **Conflicto.** `Session` es el término de dominio de un uso continuo de una app observada (`SessionTracker`, `SessionState`, `session_key`, requisito 4, glosario). `rato-spec.md` llama `Session` a la entidad nueva y "Session" a la etiqueta en inglés. Un lector no sabría de cuál se habla, y un cambio futuro en una afectaría a la otra.
- **Recomendación.** Código: entidad `Rato`, tabla `rato`, casos de uso `StartRato`, `EndRato`, `ObserveActiveRato`. Español de la interfaz: "Rato". Inglés de la interfaz: **"Stay"** ("Start a stay", "End the stay") como propuesta. Alternativas: "Time here" (no sirve para un Rato manual sin Espacio) o "Session" (choca con el glosario).
- **Qué se aplicó.** `rato-spec.md` usa `Rato` como nombre propuesto. El texto original se conserva como historial. La etiqueta en inglés queda **pendiente** y no se añade a `product.md`.
- **Decisión necesaria del propietario.** Nombre en inglés de la interfaz y si "Rato" se añade al vocabulario de `product.md`.

### D32-N2. Tarjeta de Llegada breve frente a acciones

- **Conflicto.** La tarjeta aprobada se cierra sola en unos 3 s (F10) y no tiene acciones. Con dos acciones que la persona debe poder elegir, un cierre automático la deja sin tiempo (criterio de éxito 2.2.1 de WCAG: la persona controla cuándo avanzar). La instrucción del propietario exige también que la Llegada siga siendo breve y no bloqueante.
- **Opción (a), recomendada.** Si se puede empezar un Rato, la tarjeta se queda (no modal, no tapa el resto de la pantalla, sin tiempo límite) hasta que la persona elige "Empezar un rato" o "Solo registrar la llegada", o se va a otra pantalla. Si ya hay un Rato activo o no hay ninguna intención activa, se conserva la confirmación actual de unos 3 s. Esto sustituye la regla de 3 s **solo** para el caso con acciones. "Breve" se cumple por tamaño (compacta) y no por duración.
- **Opción (b).** Mantener la confirmación de 3 s y mostrar una fila discreta "Empezar un rato en <Espacio>" en Espacios o en Inicio durante una ventana (por ejemplo 60 minutos, como DD3). No cambia la tarjeta aprobada, pero separa la oferta del momento del toque.
- **Qué se aplicó.** La opción (a) aparece como propuesta pendiente en `visual-design.md` 8.3, `design.md` y el requisito 18.1. La regla de 3 s sigue vigente en el código.
- **Decisión necesaria del propietario.** Elegir (a) o (b), y confirmar el texto "Solo registrar la llegada".

### D32-N3. Dos archivos de dirección visual con reglas contradictorias

- **Conflicto.** `.kiro/steering/visual-design.md` (oficial) y `.kiro/steering/visual-design (2).md` (copia anterior más las adiciones del Rato) se incluyen siempre como steering y se contradicen: ojo de detección, candado, "x N", Material You, barra de 4 destinos, botones "Voy a ello / Seguir un rato", Llegada que nunca se cierra, luz 35 %/10 %, "Visita/Llegada". Ambos archivos aparecen sin seguimiento en git.
- **Recomendación.** Integrar lo que sirva del Rato en `visual-design.md` (hecho en este paso) y retirar `visual-design (2).md` del steering. O bien moverlo a `docs/archive/` como historial, o bien borrarlo, con aprobación del propietario.
- **Qué se hizo.** Nada sobre el archivo (ni se modificó, ni se movió, ni se añadió al commit).
- **Decisión necesaria del propietario.** Mover a `docs/archive/`, borrar o dejar. Mientras tanto, cualquier agente que lea los dos debe tratar `visual-design.md` como la única autoridad.

### D32-N4. Invitaciones suspendidas durante un Rato

- **Conflicto.** Es una regla nueva del planificador. No es un límite (D18) y no debe tocar contadores.
- **Recomendación.** `EvaluationRequest` recibe `ratoActive: Boolean`. Nuevo `SkipReason.RATO_ACTIVE`, evaluado **después** de `NO_ACTIVE_INTENTION` y `NOT_PROLONGED` y **antes** de los límites, para que no cambie ningún contador. La Invitación suprimida no se guarda (10.17). Vale igual en el perfil normal y en Demo_Mode. Propiedad nueva (propuesta) en el diseño: "no hay Invitación mientras hay un Rato activo". Una Sesión de uso que siga prolongada cuando termine el Rato todavía puede invitar una vez, porque la omisión no marca la Sesión como invitada. Hay que revisar todos los `when` exhaustivos sobre `SkipReason`.
- **Decisión necesaria del propietario.** Confirmar que Demo_Mode sigue la misma regla y que una Sesión puede invitar después de terminar el Rato.

### D32-N5. Rato de menos de 60 s

- **Conflicto.** `rato-spec.md` lo descarta con "Deshacer" 5 s. El "Deshacer" en snackbar no está aprobado, y descartar oculta un registro mientras que cada Llegada e Invitación es una entrada.
- **Recomendación.** Guardarlo y mostrarlo como "Menos de 1 min". Hay menos estados y no hay datos ocultos. **Alternativa:** descartarlo en silencio con un mensaje neutro y sin "Deshacer".
- **Decisión necesaria del propietario.** Guardar o descartar.

### D32-N6. Etiqueta de otro Espacio durante un Rato

- **Conflicto.** `SpaceChangeNeedsChoice` queda fuera del MVP.
- **Recomendación.** La Llegada se anota como hoy (es independiente), el Rato actual no cambia y no hay pregunta ni oferta de empezar otro. Lo mismo para la etiqueta de cualquier Espacio mientras corre un Rato manual (sin Espacio). Terminar sigue siendo con el botón o con la etiqueta del Espacio donde empezó.
- **Decisión necesaria del propietario.** Confirmar.

### D32-N7. Rato frente a DD3 y a "cada Llegada es una entrada"

- **Conflicto.** `rato-spec.md` dice que el Rato "reemplaza" la fila de la Llegada. R10.16 y R10.17 mantienen cada Llegada como entrada y DD3 la liga a una Invitación.
- **Recomendación.** DD3 no cambia. El Rato guarda `arrival_id`. El Historial muestra **una sola fila** que es la Llegada con su duración en una línea más ("Tiempo: 42 min"). Así la Llegada sigue siendo una entrada y no hay duplicado. Si la Llegada estaba ligada a una Invitación, la fila conserva "Tras una invitación". Un Rato manual tiene su propia fila de tres líneas: "Rato", la Intención (copia, Fraunces, sin truncar) y "Tiempo: 42 min". Un Rato activo no aparece. Redacción sin elogios ni verbos de actividad ("no leíste", "no entrenaste"). Un caso límite: si la retención borra la Llegada antes que el Rato, la fila pasa a ser un Rato propio de tres líneas; hoy el código muestra en la segunda línea la copia del nombre del Espacio (no la Intención) cuando el Rato tiene Espacio.
- **Decisión del propietario.** Aprobada. **D32-N7, formato de la fila: tres líneas, aprobado provisionalmente para la entrega (29 nov 2026)** (más legible a fuente grande; no trunca la Intención).

### D32-N8. Inicio con un Rato activo y sin él

- **Conflicto.** Con la detección activa, la regla aprobada es: "Detener la detección" con contorno y ningún botón relleno en Inicio. `rato-spec.md` pide un botón primario "Terminar el rato" y un secundario relleno "Empezar un rato", y ordena quitar "Iniciar la detección".
- **Recomendación.** Sin Rato y con intención activa: acción **terciaria** de solo texto "Empezar un rato" (no rellena, respeta la regla). Con Rato activo: "Terminar el rato" es la única acción rellena; "Detener la detección" sigue con contorno y el estado de la detección es un chip. Si la detección está detenida, "Iniciar la detección" sigue disponible como acción terciaria durante el Rato. `leadRank` pone el Rato activo primero. Se mantiene "una acción principal por pantalla y estado".
- **Decisión necesaria del propietario.** Confirmar y actualizar la excepción aprobada ("mientras la detección está activa no hay ningún botón relleno") para el caso del Rato activo.

- **Confirmación PROVISIONAL (28 nov 2026, antes de R2).** "Empezar un rato" es una acción tonal SECUNDARIA visible (`primarioSuave`); no es la primaria y no compite con "Iniciar la detección" ni con "Terminar el rato". Con un Rato activo, "Terminar el rato" es la única primaria y "Detener la detección" conserva el contorno. Con la detección detenida y sin Rato, "Iniciar la detección" es la primaria y "Empezar un rato" va debajo, tonal y con menos énfasis. El propietario lo validará visualmente en el Motorola (NOT VERIFIED ON DEVICE).

### D32-N9. Etiqueta de alcance y riesgo de tiempo (decisión D32)

- **Estado.** El propietario aprobó el alcance B y excluyó el alcance C el 28 de noviembre de 2026. Está registrado como **D32**. Lo que queda es el riesgo.
- **Riesgo.** Unas 14 a 18 horas de trabajo contra unos 4 días útiles. Línea de corte (sección g). Aviso: sin el cierre automático a las 12 h ni el recordatorio, un Rato olvidado sigue "activo" hasta que la persona lo cierra y suspende las Invitaciones todo ese tiempo. Es una consecuencia real de excluir C. Mitigaciones propuestas, ninguna construida: Inicio muestra siempre el Rato activo con su tiempo, y cerrar es una acción siempre visible.
- **Decisión necesaria del propietario.** Aceptar el riesgo del Rato olvidado o pedir el cierre automático a las 12 h como excepción dentro del MVP.

### D32-N10. El Rato no prueba actividad

- **Conflicto.** R9.17 y la regla de producto dicen que una Llegada no prueba ninguna actividad. Un Rato podría leerse como "cumplimiento".
- **Recomendación.** Los textos hablan de **tiempo en un Espacio o con una intención**: "42 min en Mesa de lectura", nunca "leíste". Sin metas, sin comparación, sin rachas, sin elogios. La prueba de neutralidad (17.6) cubre las cadenas nuevas en español e inglés. Corrección de coherencia aplicada en los criterios.
- **Decisión necesaria del propietario.** Ninguna, salvo revisar los textos.

### D32-N11. Modelo de datos y migración 8 a 9

- **Recomendación (resumen; detalle en `design.md`).** Tabla `rato`, ids `Long` autogenerados (corrección de coherencia: `rato-spec.md` propone UUID, todas las tablas usan `Long`). Instantes en milisegundos de época UTC. `started_by` y `ended_by` ∈ {NFC, MANUAL}. `arrival_id` con clave foránea `SET NULL` y único. `space_id` con clave foránea `SET NULL`. `intention_id` sin clave foránea (10.14). Copias de nombres. `duration_seconds` guardada al terminar (el propietario pidió guardar la duración; es redundante con inicio y fin, y se calcula con mínimo 0). Marca `demo`. "Eliminar el historial" borra los Ratos terminados. La retención de 90 días se cuenta desde `started_at_ms`. Un Rato activo no se borra.
- **Decisión necesaria del propietario.** Confirmar las claves foráneas y la columna `duration_seconds`.

### D32-N12. Qué intención usa un Rato que empieza desde una Llegada (conflicto adicional)

- **Conflicto.** Un Espacio puede no tener intención vinculada y un Rato guarda una copia del texto de una intención.
- **Recomendación.** Usar la intención vinculada al Espacio. Si no hay, la intención activa más reciente (la protagonista de Inicio). Si no hay ninguna intención activa, no se ofrece el Rato (coherente con D16). En el inicio manual con varias intenciones, una hoja pide elegir una.
- **Decisión necesaria del propietario.** Confirmar.

### D32-N13. El toque que termina el Rato y R9.4 (conflicto adicional)

- **Conflicto.** R9.4 anota una Llegada en toda lectura de una etiqueta registrada. Si el toque que cierra el Rato también anotara una Llegada, el Historial tendría una Llegada extra sin sentido.
- **Recomendación.** El toque que termina un Rato **no** anota una Llegada nueva. Hay que añadir esa excepción a R9.4 (se añade como criterio 18.10).
- **Decisión necesaria del propietario.** Confirmar.

### D32-N14. Copias de nombres frente a "Espacio eliminado" y privacidad (conflicto adicional)

- **Conflicto.** R9.8 borra el nombre del Espacio y muestra "Espacio eliminado" en las Llegadas. R10.14 hace lo mismo con la intención. El propietario pidió que el Historial del Rato **no cambie** al editar o eliminar. Resultado: una Llegada sin Rato dice "Espacio eliminado" y la fila combinada diría el nombre. Además, el texto de la intención y el nombre del Espacio quedan guardados después de que la persona los borrara.
- **Recomendación.** Seguir la instrucción del propietario: la fila del Rato usa las copias. La Llegada sola sigue como hoy. Documentar que borrar un Espacio o una intención no borra su nombre de los Ratos ya guardados; lo borran "Eliminar el historial" y la retención de 90 días. Las copias nunca se registran en el registro de depuración. Si algún día se construye el cifrado selectivo (D13, STRETCH), debe cubrirlas.
- **Decisión necesaria del propietario.** Aceptar esa consecuencia de privacidad o elegir que la fila combinada use "Espacio eliminado".

### D32-N15. Marca Demo en el Rato (conflicto adicional)

- **Recomendación.** Columna `demo`, con la marca "Demo" en el Historial como en las otras filas (10.4). Un Rato Demo no se mezcla con uno real en ningún conteo futuro.
- **Decisión necesaria del propietario.** Confirmar.

### D32-N16. Confirmación al terminar (conflicto adicional)

- **Conflicto.** `rato-spec.md` 5.5 usa una hoja con "Rato terminado", la duración y un botón "Listo". Un botón "Listo" suma una pantalla y una segunda acción principal.
- **Recomendación.** Mensaje breve, no bloqueante, con región en vivo cortés, de unos 3 s (el mismo patrón que la Llegada sin acciones): "Rato terminado: 42 min en Mesa de lectura". Sin intención en el mensaje cuando hay Espacio. Sin notas (Rato v2). **Alternativa:** hoja con "Listo".
- **Decisión necesaria del propietario.** Elegir.

### D32-N17. La pantalla de Rato activo no es un destino (conflicto adicional)

- **Conflicto.** D30 mantiene cinco destinos. Una pantalla nueva podría empujar a añadir un sexto.
- **Recomendación.** Es una ruta sin entrada en la barra, abierta desde Inicio. Salir de ella no termina el Rato. El estado vive en Room, no en memoria.
- **Decisión necesaria del propietario.** Confirmar.

## d) Qué ya recoge la dirección visual oficial y qué no

| Tema | ¿Ya recogido? | Dónde |
|---|---|---|
| Llegada y Arrival, sin "Visita" | Sí | `visual-design.md` 12 (F12) |
| Sin candado ni ojo; disco de luz | Sí | secciones 7 y 8.4 |
| Sin "x N" | Sí | 8.4 y 17.2 |
| Tarjeta de Llegada de unos 3 s, no bloqueante, anillo, vibración, región en vivo | Sí | 8.3 |
| Cinco destinos, sin Material You, Bosque y Mar | Sí | 3.3, 6, 17.1 |
| Reflexión semanal STRETCH, P2 | Sí | 12 (D29) |
| Rato en el vocabulario | **No hasta este paso.** Añadido como propuesta | 12 |
| Inicio con Rato | **No.** Añadido como pendiente (D32-N8) | 8.1 |
| Llegada con dos acciones | **No.** Añadido como pendiente (D32-N2) | 8.3 |
| Filas de Rato en el Historial | **No.** Añadido | 8.4 |
| Pantalla de Rato activo y confirmación al terminar | **No.** Añadido como pendiente (D32-N16, N17) | 8.10 (nueva) |
| Tiempo en minutos sin segundos | **No.** Añadido | 8.10 |

## e) Qué existe hoy en el código y qué es nuevo

**Rato: no existe nada.** Ni tabla, ni dominio, ni pantalla. La versión de Room es 8 (esquemas 1 a 8 exportados).

**Se reutiliza:**
- `ArrivalRecorder` y `ArrivalDebounce` (5 s, tiempo monotónico) para las lecturas repetidas.
- `ArrivalRepository` (transacción de lectura y escritura, ligadura con `ArrivalLinker`, ventana de 60 minutos) como modelo del repositorio transaccional.
- `HistoryRepository`, `HistoryMerger`, `groupByDay` y las filas de F11. Hay que unir `rato` con `arrival` y `space`/`intention`.
- `InvitationPlanner`, `SkipReason`, `EvaluationRequest` y `LimitsBook` para la suspensión de Invitaciones.
- `HapticArrivalFeedback`, `ArrivalRing` y la región en vivo de la tarjeta.
- `HomeScreen`, `leadRank` y el chip de estado, `Claro`, tokens Bosque y Mar, `EmptyState`.
- La retención y el borrado de `HistoryRepository`.

**Es nuevo:**
- Dominio puro: modelo `Rato`, `RatoTapPolicy` (decide el resultado de un toque), formato de duración, reglas de duración y de un solo Rato activo, `SkipReason.RATO_ACTIVE`.
- Room: entidad `RatoEntity`, `RatoDao`, `MIGRATION_8_9`, esquema `9.json`, `RatoRepository`.
- UI: oferta en la tarjeta de Llegada, acción de Inicio, hoja para elegir intención, pantalla de Rato activo, mensaje al terminar, fila de Historial.
- Cadenas en inglés y español, con plurales.
- DataStore: ninguna clave nueva en el MVP (la preferencia de ocultar el tiempo queda fuera).

## f) Fases R1, R2 y R3

Cada tarea es un commit pequeño y empieza por sus pruebas. Detalle en `tasks.md`, grupo 20.

| Fase | Contenido | Pruebas principales |
|---|---|---|
| **R1: dominio y datos** (20.1 a 20.5) | Modelo `Rato`, reglas, formato de duración, `RatoTapPolicy`; entidad, DAO transaccional, migración 8 a 9, repositorio; `SkipReason.RATO_ACTIVE` en el planificador | Pruebas unitarias y de propiedades (Kotest) de duración, antirrebote, un solo Rato, planificador; prueba de migración con `MigrationTestHelper`; DAO con base en memoria |
| **R2: integración** (20.6 a 20.10) | Lectura NFC conectada a `RatoTapPolicy`; inicio manual desde Inicio; terminar con la etiqueta y con el botón; Historial con Ratos y fila combinada; persistencia | Pruebas del controlador, duplicados, un solo activo bajo concurrencia, Historial, eliminar historial y retención con un Rato activo |
| **R3: pantallas y calidad** (20.11 a 20.14) | Oferta en la tarjeta de Llegada, Inicio con Rato, pantalla de Rato activo, mensaje al terminar, estados vacíos, accesibilidad, EN/ES, Bosque y Mar, fuente al 200 %, TalkBack | Pruebas de semántica y de cadenas (paridad y neutralidad), Robolectric; revisión manual en el teléfono (no hecha) |

El punto de control (20.15) repite las pruebas, la lista de permisos y la ausencia de INTERNET, y una corrida manual de 5 minutos.

## g) Tiempo y línea de corte

| Fase | Estimación con pruebas |
|---|---|
| R1 | 5 a 6 h |
| R2 | 4 a 5 h |
| R3 | 5 a 7 h |
| Total | 14 a 18 h |

Es una estimación, no un compromiso. Hay unos 6 días, y los dos últimos se reservan para congelar, instalar limpio y grabar. Los cuatro restantes ya tienen trabajo pendiente de P0 y P1 y las comprobaciones en el teléfono.

**Línea de corte** (se recorta de lo primero a lo último):
1. El pulido de R3: estados vacíos propios, transiciones, mensaje al terminar (queda un texto simple).
2. La fila combinada del Historial más elegante (queda una fila de Rato aparte para cada Rato).
3. La hoja para elegir intención en el inicio manual (queda la intención protagonista).
4. R2 por completo, quedándose solo con R1 y un inicio manual mínimo.

**No se recorta:** terminar el Rato con el botón, el inicio manual (permite probar sin etiqueta NFC), la regla de un solo Rato activo y la suspensión de Invitaciones. **La cadena central no se sacrifica por el Rato.** Si al llegar al 2 de diciembre el Rato no pasó el punto de control, se deja fuera de la entrega y no se muestra en el video.

## h) Decisiones aprobadas el 28 de noviembre de 2026 (valores finales)

| ID | Valor final aprobado |
|---|---|
| D32-N1 | Dominio `Rato`; español "Rato"; inglés "Stay" ("Start a stay", "End the stay"); nunca "Session" como nombre de producto. |
| D32-N2 | Mientras la Llegada ofrece Rato, la tarjeta NO se cierra sola: la persona elige "Empezar un rato" o "Solo registrar la llegada". Sin oferta: unos 3 s. |
| D32-N3 | Hecho: `visual-design (2).md` archivado como `docs/history/visual-design-v1-superseded.md` con nota de ARCHIVADO. No es regla activa. |
| D32-N4 | Invitaciones suspendidas con un Rato activo, también en Demo. `SkipReason.RATO_ACTIVE`. No se registran como rechazadas ni ignoradas. |
| D32-N5 | Un Rato de menos de 60 s se guarda y se muestra "Menos de 1 min". Sin descarte, sin "Deshacer", sin logros ni estadísticas. |
| D32-N6 | Otra etiqueta durante un Rato: registra la nueva Llegada, conserva el Rato y confirma de forma neutral. |
| D32-N7 | La fila de la Llegada gana la duración; un Rato manual tiene fila propia; sin duplicar. |
| D32-N8 (CAMBIA) | "Empezar un rato" es una acción **SECUNDARIA tonal visible** (`primarioSuave`), no terciaria. Con un Rato activo, "Terminar el rato" es la única primaria. "Detener la detección" conserva el contorno. |
| D32-N9 (CAMBIA) | El cierre automático a las 12 h **entra** en el MVP: `ended_by = AUTO_CAP`, `unclosed = true`, fin = inicio + 12 h, mostrado como "Rato sin cerrar" y excluido de cualquier frase semanal. El recordatorio de 3 h pasa a Rato v2. |
| D32-N10 | Texto neutral ES/EN. Prohibido "leíste", "lo lograste", "buen trabajo", "completaste" y equivalentes; la prueba de neutralidad (R17.6) cubre todas las cadenas nuevas. |
| D32-N11 | Tabla `rato`, ids `Long`, Room 8 a 9, con la columna nueva `unclosed`. |
| D32-N12 | Intención del Espacio; si no, la activa más reciente; si no hay, sin oferta. |
| D32-N13 | El toque que termina un Rato no crea Llegada. |
| D32-N14 | Copias de nombres de Intención y Espacio; se borran con "Eliminar el historial" o con la retención de 90 días. |
| D32-N15 | El Rato hereda la marca Demo de la Llegada que lo inició (manual: del modo actual). |
| D32-N16 | Mensaje breve de unos 3 s, sin "Listo", sin sonido extra. |
| D32-N17 | El Rato activo es una ruta, no un destino de la barra. |

**Conflicto de reglas reconciliado (N8).** `visual-design.md` 6 y 8.1 decían que con la detección activa no había "ningún botón relleno" en Inicio. Un botón tonal (`primarioSuave`) es un botón relleno, así que la frase chocaba con N8. Se reconcilió así: la regla prohíbe la acción **primaria** (`primario`) con la detección activa; el tonal "Empezar un rato" no es la primaria; "Detener la detección" sigue con contorno. Se reporta al propietario para que confirme esta lectura al ver la pantalla.

**Consecuencia de N9 en el código.** Hace falta `closeExpired` (dominio puro y repositorio) y la columna `unclosed`; la evaluación ocurre al abrir, en el refresco por minuto y antes de empezar o terminar. Sin servicio, alarma ni notificación.