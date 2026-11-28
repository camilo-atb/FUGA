# Revisión de la dirección visual de FUGA ("El claro")

**Fecha:** 28 nov 2026 (quedan unos 6 días hasta el 4 dic 2026, 2:00 p. m. PT).
**Tipo de documento:** revisión técnica. No cambia código, recursos, pruebas, Gradle ni los archivos `requirements.md`, `design.md`, `tasks.md` y `decisions.md`. Las propuestas de cambio a esas especificaciones están en la sección 3 y esperan tu aprobación.
**Archivo hermano:** `.kiro/steering/visual-design.md` (la dirección visual oficial, ya actualizada con esta revisión).
**Teléfono:** no se tocó. Todo lo que dice "en el teléfono" está pendiente de validar.

Fuentes leídas para esta revisión: `.kiro/steering/visual-design.md` (versión original), `product.md`, `technical-conventions.md`, `docs/visual-direction.md`, `docs/current-status.md` (secciones recientes), de `requirements.md` los requisitos 1, 2, 7, 9, 10, 14 y 17, `decisions.md` (D2, D11, D14, D17, D19, D20, D24, D25), `tasks.md` (12.x a 15.x) y el código de `core/theme`, `core/navigation`, `home`, `onboarding`, `history`, `spaces`, `platform/catalog`, `data/settings`, el manifiesto y los `strings.xml`. No leí `design.md` ni `poc-plan.md` completos: sus datos se tomaron de `current-status.md` y del código. Si algún dato de `design.md` contradice lo escrito aquí, manda el código.

---

## Decisiones aprobadas (28 nov 2026)

El propietario aprobó el 28 nov 2026 lo siguiente; quedó registrado en `decisions.md` (D26 a D31, sección 4.14) y en `.kiro/steering/visual-design.md`. **Donde esta sección contradice las secciones 4 y 6 de esta revisión, manda esta sección.** Solo se cambiaron documentos: ni código, ni recursos, ni Gradle, ni pruebas, ni el teléfono.

**Aprobado**

1. La paleta Bosque REEMPLAZA a D25 (D25 queda SUPERADA y como historial). Verde = acción y estado activo; violeta = solo Intención (D26).
2. Fraunces como instancia estática (400, SOFT 100, WONK 0, un `opsz`, Latín con glifos del español) y Figtree, empaquetadas en local bajo SIL OFL 1.1, sin fuentes descargables ni dependencia nueva (D27).
3. Contraste recalculado con un script (26 pares x 8 casos, todos pasan); nuevo rol `contornoCampo` (el oscuro de Bosque pasa de `#4D7685` a `#548393` y el de Mar es `#5A869A`, porque un campo dentro de un diálogo daba menos de 3:1); indicador de navegación decorativo, con prueba de icono y etiqueta en lugar de la prueba de 3:1 del indicador (D26).
4. Los paisajes (Bosque, Mar, Páramo, Atardecer) son una opción SEPARADA del tema (Sistema / Claro / Oscuro); se guardan, se aplican en vivo, no afectan la lógica; Bosque predeterminado; sin selector libre; sin colores dinámicos (D28). Las 120 combinaciones de valores están en `design.md`.
5. Reflexión semanal: STRETCH, P2, apagada por defecto, no se construye ahora (D29).
6. La navegación sigue en cinco destinos; Apps no pasa a Ajustes; el cambio a cuatro es P2, después de la entrega y con prueba de usabilidad (D30).
7. Fases: P0 = Bosque, fuentes, el Claro, intención protagonista, chips y superficies, jerarquía de acciones, estados vacíos, Llegada con anillo, vibración y anuncio accesible, iconos principales. P1 = Mar, Páramo y Atardecer, selector, búsqueda de apps, onboarding, refinamiento del Historial, iconos restantes. P2 = reflexión semanal, agrupación avanzada del Historial, cambio a cuatro destinos (D31).

**Siguen pendientes (no aprobados, no se aplican)**

Vocabulario "Llegada" / "Arrival" frente a "Visita" / "Visit"; cambios a sentence case; "Watched apps"; colapsar el Historial con "×N" (recomendado: no); icono de detección como disco de luz en lugar de ojo (elección conservadora del agente, pendiente de revisión); mostrar la intención en la tarjeta de Llegada (no se muestra); intención fijada en Inicio (no se construye); logo, splash e ícono adaptativo (bloqueados); excepciones de palabras prohibidas; etiqueta de alcance (MVP o STRETCH) de los elementos P1. D2, D10, D12 y D17 siguen ABIERTAS.

## 1. Resumen y qué cambió en el archivo de dirección visual

**Resumen en seis líneas**

1. La dirección visual es viable sin backend, sin Internet y sin IA. Todo se puede dibujar en Compose y empaquetar.
2. **Hay tres choques reales con lo que ya está cerrado:** la paleta (D25 y requisitos 17.8 a 17.10), el contrato de la Invitación (requisito 7) y la regla de tipos de apariencia (17.9: solo Tema e Idioma). Los tres necesitan tu aprobación explícita antes de escribir código.
3. **Contraste:** con los colores de la guía, todos los pares de texto pasan (mínimo 4,93:1). Fallan solo los bordes de campos (1,4:1 a 1,8:1, necesitan 3:1) y el indicador de la barra de navegación (1,07:1 a 1,56:1). Hay un ajuste mínimo propuesto (sección 4).
4. **Fuentes:** Figtree y Fraunces son OFL y están en el repositorio oficial de Google Fonts. Pesan poco si se usan bien (sección 5).
5. **Tiempo:** caben P0 completo y una parte de P1. P2 casi no cabe antes del 4 dic si quieres dejar los dos últimos días para congelar, instalar limpio y grabar el video (sección 9).
6. **No se debe tocar ahora:** el cambio de navegación a 4 destinos, los colores dinámicos y el logo.

**Qué cambió en `.kiro/steering/visual-design.md`**

- Bloque de estado al inicio: es la dirección oficial, sujeta a las decisiones de la sección 6 de este documento.
- Las ideas marcadas como opcionales o "si falta tiempo" pasaron a ser objetivos con fase P0, P1 o P2, como los definiste.
- Correcciones por validación: la Invitación conserva "Ver opciones / Más tarde / Ahora no" del contrato; la Llegada es una tarjeta breve de unos 2 s (anillo, vibración y región en vivo cortés), no una pantalla que nunca se cierra; el vocabulario pasa de "Visita" a "Llegada" / "Arrival"; el icono de detección ya no es un ojo; "Detener la detección" sigue siendo contorno (decisión aprobada en el primer pase visual); el candado se reemplaza; la lista cerrada de permisos no cambia.
- Los ajustes de contraste calculados están marcados como PROPUESTOS hasta que los apruebes.
- Nuevas secciones: "Fases de implementación" y "Decisiones pendientes del propietario".
- No se agregó ningún color, fuente ni icono fuera de lo analizado. Sí se quitó una cosa: el "¿Cuándo?" de las intenciones, que choca con la regla "sin fechas" del producto (sección 3, conflicto C14).

---

## 2. Tabla de impacto

Convenciones: **Riesgo** = bajo / medio / alto con la razón. **Aprobación** = si necesita tu decisión antes de implementarse. Las pruebas actuales (según `current-status.md`: `:domain` 280 y `:app` 653, 0 fallos) son la red de seguridad.

| Propuesta | Valor para la persona | Impacto arquitectónico | Impacto en accesibilidad | Impacto en pruebas | Riesgo | Fase | Aprobación |
|---|---|---|---|---|---|---|---|
| Tema Bosque reemplaza la paleta D25 | Identidad propia y calmada; verde = acción | Nuevo `PaletteTokens` (roles `fondo`, `superficie`, `intencion`...), mapeo a `ColorScheme`; D25 y 17.8 a 17.10 se enmiendan | Mejora el contraste de texto; hay que corregir bordes e indicador (sección 4) | `ContrastTest` y pruebas de tema se reescriben; matriz 4 paisajes x 2 modos | Medio: toca todas las pantallas a la vez; D25 está cerrada y viene de tu portafolio | P0 | Sí |
| Fuentes Figtree (voz de la app) y Fraunces (voz de la persona) | La intención se distingue sin color ni adorno | `res/font`, `Typography` propia; sin descarga | Texto sigue en `sp`; Fraunces no debe cortarse (sin `maxLines` en intenciones) | Prueba de que no hay fuentes descargables; las pruebas Robolectric no dibujan fuentes reales | Bajo a medio: eje SOFT/WONK solo se ve en dispositivo | P0 | Sí (variable o estática) |
| El Claro dibujado con Canvas | Un elemento memorable; la luz indica el estado | Un composable `Claro`; hora local por `Clock` inyectado | Decorativo para TalkBack; sin información solo visual | Prueba de semántica vacía y de movimiento reducido | Bajo: dibujo estático más un fundido de 400 ms | P0 | No |
| Intención como protagonista de Inicio | Al abrir FUGA ves lo que quieres recuperar | Inicio hoy lee solo el conteo de intenciones; hay que leer el texto (existe `observeAll()`); sin cambio de Room si se usa "la más reciente" | Texto en `intencionDisplay` sin `maxLines`; Inicio con scroll | `HomeStatesTest` se amplía; sin intención activa, estado vacío | Medio: hoy "una acción rellena por estado" depende de `leadRank` y debe seguir igual | P0 | No (salvo "fijar" una intención, ver C13) |
| Estado de detección como chip | Menos avisos técnicos | Reordena `HomeNotice`; los avisos siguen existiendo | Chip = punto + icono + texto + región en vivo | `HomeStatesTest` (Stop sigue siendo 48 dp o más y sin botón relleno al estar activa) | Medio: es el estado que más pruebas tiene | P0 | No |
| Tres tipos de superficie | Jerarquía clara | `SurfaceRole` pasa de 4 (Neutral, State, Intention, Setup) a 3 tipos; Setup pierde su borde | Sin cambio de contraste si se usan los pares calculados | Pares de superficie en `ContrastTest` | Bajo | P0 | No |
| Botones: primario, secundario, terciario, destructivo | Cada acción tiene su peso | `Components.kt`; el destructivo solo en overflow o diálogo | Mínimo 48 dp (56 dp en primario y secundario) | `HomeStatesTest`, nueva prueba de "una acción primaria por pantalla" | Medio: el secundario tonal choca con el Stop con contorno aprobado (C9) | P0 | Sí (C9) |
| Estados vacíos con icono, frase y acción | Invitación a actuar, no disculpa | Reusa `EmptyState` | Icono decorativo, texto lleva el significado | `EmptyStatesTest` se actualiza | Bajo | P0 | No |
| Llegada: anillo, vibración y anuncio | Confirmación visible y táctil | Tarjeta de `SpacesScreen`; vibración ya existe (`HapticArrivalFeedback`) | Región en vivo cortés se mantiene; movimiento reducido: anillo ya asentado | Pruebas de tiempo y visibilidad existentes siguen; nueva de anillo | Medio: 2 s es corto; no verificado en el teléfono | P0 | No (2 s se conserva, decisión 7 de la sección 6) |
| Iconos básicos (brote, crestas, estándar de respaldo) | Reemplaza el corazón | `ImageVector` propios; `material-icons-core` ya está | `contentDescription = null` si hay texto al lado | Prueba de etiquetas de navegación | Bajo | P0 | No |
| Vocabulario Llegada/Arrival y sentence case | Un solo vocabulario | 9 cadenas EN y 9 ES con "visit/visita"; mayúsculas internas en ES | Ninguno | `ArrivalStringsTest`, `HistoryStringsTest`, paridad EN/ES, neutralidad | Medio: muchas pruebas citan las cadenas actuales | P0 | Sí (Llegada vs Visita) |
| Paisaje Bosque | Es el tema base | Ver Tema Bosque | Ver Tema Bosque | Ver Tema Bosque | Ver Tema Bosque | P0 | Sí |
| Paisaje Mar | Elección personal | Clave DataStore nueva; cambio en vivo como el tema | Pasa contraste con los roles de Bosque (sección 4) | Matriz 2 modos | Bajo | P1 | Sí (17.9) |
| Paisaje Páramo | Elección personal | Igual que Mar | Pasa, pero sus roles derivados están sin especificar | Matriz 2 modos | Medio: faltan roles definidos | P2 | Sí |
| Paisaje Atardecer | Elección personal | Igual que Mar | Pasa, pero sus roles derivados están sin especificar | Matriz 2 modos | Medio: faltan roles definidos | P2 | Sí |
| Colores dinámicos (Material You) | Ninguno para la identidad | `dynamicColorScheme` (API 31+), sin dependencia nueva | Pierde la garantía de contraste calculada | Imposible de cubrir con matriz fija | Alto para la identidad | No construir | Sí |
| Navegación a 4 destinos (Apps pasa a Ajustes) | Barra más simple | `Destination`, onboarding, Inicio (aviso "sin apps"), requisitos 1 y 3, pruebas de navegación | Menos destinos ayuda a fuente grande; esconder Apps puede dañar la configuración inicial | `DestinationsReachableTest`, `AppNavigationLayoutTest`, `NavigationTest` | Alto antes del plazo: Apps es parte del flujo de la demo | Evaluar en P1; aplicar solo después | Sí |
| Historial: agrupar por día y línea de recorrido | El historial deja de ser una lista idéntica | Encabezados y nodos en `HistoryScreen`; sin cambio de Room | Cada fila sigue siendo una oración; encabezados con `heading()` | `HistoryScreenTest` | Bajo a medio | P2 | No |
| Historial: colapsar repetidos con "×N" | Menos filas repetidas | Lógica de agrupación | Una fila con varias entradas necesita ser expandible o contar en la oración | Pruebas nuevas y reglas de Demo | Medio a alto: choca con R10 (cada registro es una entrada) | No recomendado | Sí |
| Reflexión semanal opcional | Una frase descriptiva | Una clave DataStore (interruptor) y un cálculo al abrir, desde Room, sin tabla nueva | Una frase, sin gráfica | Pruebas de redacción (sin "mejoró", sin porcentajes) | Medio: es un conteo; choca con R10.13 y la regla de FUTURE | P2 | Sí |
| Búsqueda local en Apps | Encontrar una app rápido | Filtro en memoria sobre `AppCatalog.list()`; sin permiso nuevo | Campo con etiqueta, IME y fuente 200 % | Pruebas de filtro (mayúsculas, acentos) | Bajo | P1 | No |
| Onboarding rediseñado | Primera impresión con el Claro | Hoy 5 pasos y sin paso de apps ni de Espacios; `OnboardingStep` está en `:domain` | Cada paso se puede saltar; sin límite de tiempo | Pruebas de onboarding y de recuperación | Alto: es el primer fotograma del video y afecta la demo | P1 | Sí |
| Iconos propios (Intención, Espacio, Llegada, Invitación, detección) | Coherencia | `ImageVector` o XML vectorial; estándar como respaldo | Etiqueta de texto siempre | Prueba de etiquetas | Bajo a medio (dibujo a mano) | Principales en P1, resto en P2 | Sí (detección) |
| Cambios visuales de la notificación | Coherencia | Solo ícono y color de acento; el contrato no cambia | Texto y acciones iguales | `ManifestPermissionsTest` y pruebas de notificación sin cambio | Bajo | P1 | No |
| Canal de notificación a importancia BAJA | Más discreción | Cambiar el canal actual (DEFAULT, sin sonido) | Cambia lo visible en la barra | Pruebas del publicador | Medio: D17 está ABIERTA | No | Sí (D17 queda abierta) |
| Logo, splash y ícono adaptativo con crestas | Identidad de marca | Recurso nuevo; splash de Android 12+ pide `core-splashscreen` | Ninguno | Ninguna automática | Medio: el logo no está aprobado | Bloqueado | Sí |
| Movimiento (cuatro movimientos permitidos) | Entender cambios | Hoy el código no tiene ninguna animación | Respetar la escala del sistema | Prueba de escala 0 | Bajo | P0 (luz y anillo), P1 (pestañas y diálogos) | No |
| "¿Cuándo?" en una intención | Planear | Campo nuevo en Room | Un campo más | Migración 8 a 9 | Medio: choca con "sin fechas" | No recomendado | Sí |

---

## 3. Conflictos con requisitos y decisiones existentes

| ID | Conflicto | Resolución propuesta |
|---|---|---|
| C1 | **Paleta.** D25 (cerrada) y R17.8 fijan azul `#1773CF`, morado `#9333EA`, verde `#10B981`, fondos `#0F172A` y `#F8FAFC`, pizarra `#1E293B` y acento profundo `#312E81`. Bosque usa verdes y un violeta distinto (`#BBA9F0` y `#5A48A6`). | Necesita tu aprobación explícita. Si apruebas, enmendar R17.8 (paleta), R17.10 (variantes derivadas), D25, tarea 12.5 (ya marcada hecha), `ContrastTest`, `PaletteTokens` y las pruebas de tema. Hoy "azul = acción" y "verde = estado". En Bosque el primario es verde. **Pregunta:** ¿el color de acción es el verde de Bosque o conservas el azul D25? Recomendación: verde de Bosque, porque las superficies y el Claro se calcularon con ese primario. Si quieres azul, el paisaje Mar ya tiene un primario azul-verdoso y podría ser el predeterminado. |
| C2 | **Tipos de apariencia.** R17.9 dice que solo hay Tema e Idioma. Los paisajes y los colores dinámicos son opciones nuevas. | Enmendar R17.9: Tema, Idioma y Paisaje (paletas cerradas, sin selector libre). Colores dinámicos: no construir. Tarea 12.4 sigue siendo el modo de tema. |
| C3 | **Contrato de la Invitación (R7 y decisiones cerradas el 20 nov).** La guía 8.2 muestra dos botones ("Voy a ello" y "Seguir un rato") y una pantalla propia. El contrato son las acciones "Ver opciones", "Más tarde" y "Ahora no", y la pantalla de opciones (R7.5, R7.6, R7.9, R7.10). | Gana el contrato. Cambios solo visuales: el Claro pequeño en la pantalla de opciones, `intencionDisplay` para la intención, botones con el mismo tamaño. "Ahora no" y "Más tarde" siguen a un solo toque (R14.6). |
| C4 | **Importancia del canal.** La guía dice importancia BAJA. R7.2 usa DEFAULT sin sonido y D17 sigue ABIERTA. | No cambiar. D17 queda abierta. |
| C5 | **Plantillas (D19, R7.3).** La guía propone el título con la intención y el texto "Llevas 25 min en (nombre de una app de terceros)". Las plantillas actuales ponen la intención primero y tienen 160 caracteres como máximo. | Se mantienen las plantillas. Ningún nombre de app de terceros debe aparecer en capturas ni en el video (D24: sin marcas de terceros). La demo usa la app `:demo-feed`. |
| C6 | **Llegada (R9.4, R9.17, pase visual del 22 nov).** La guía 8.3 propone una pantalla que no se cierra sola con "Listo". Tú aprobaste una tarjeta breve de unos 2 s con anillo, vibración y región en vivo cortés. | Se conserva tu decisión. La guía ahora describe la tarjeta. Además, la guía muestra la intención debajo de la llegada. Eso sugiere que la persona hizo algo, y R9.17 dice que una llegada es solo cercanía. Propuesta: no mostrar la intención en la tarjeta de llegada. |
| C7 | **Tiempo límite (WCAG 2.2.1) y "sin límite de tiempo".** La guía exige que nada se cierre solo. La tarjeta de Llegada se cierra a los 2 s. | La tarjeta es un mensaje de estado, no un límite para completar una tarea (no hay nada que la persona deba hacer). El lector de pantalla recibe el anuncio y el Historial guarda la fila. Recomendación: conservar 2 s. Alternativa a decidir por ti: más tiempo solo con TalkBack encendido. |
| C8 | **Vocabulario.** El producto dice Arrival. La interfaz dice "Visit noted" y "Visita". | Cambiar 9 cadenas por idioma (claves `body_history`, `settings_demo_limits_reset_body`, `spaces_delete_arrivals_kept`, `spaces_arrival_noted`, `spaces_arrival_not_saved`, `spaces_read_setup_open`, `history_empty_body`, `history_kind_arrival`, `history_delete_body`) y 3 líneas de `requirements.md` que usan "visit". Hay que actualizar las pruebas que citan el texto (`ArrivalStringsTest`, `HistoryStringsTest`, `HistoryScreenTest` y las `SpacesArrival*Test`). |
| C9 | **Botón secundario y "Detener la detección".** La guía define el secundario como relleno tonal. El primer pase visual aprobó que "Detener la detección" sea con contorno y que el estado activo no tenga botón relleno. | Se conserva lo aprobado: "Detener la detección" queda con contorno. El secundario tonal se usa en otros sitios. La guía actualizada lo dice. |
| C10 | **Historial (R10, R10.1, R10.3, R10.13, A6, D14).** La guía colapsa entradas con "×N" dentro de 30 minutos. R10 dice que cada Invitación y cada Llegada es una entrada. Además hay un debounce de 5 s, "Espacio eliminado", "Intención eliminada", retención de 90 días y un tope de 1000 filas. | Agrupar por día y línea de recorrido: sí (P2). Colapsar con "×N": no recomendado (ver sección 6, decisión 8). Las etiquetas Demo no se mezclan nunca con las que no son Demo. |
| C11 | **Reflexión semanal.** Es un conteo. R10.13 excluye agregados del MVP y R10.18 a R10.20 y D20 definen una vista de 7 días como STRETCH. La regla de producto dice que no se construye lo FUTURO. La referencia "14.3" del encargo corresponde a la tarea 14.3 de `tasks.md` (vista de 7 días), no al requisito R14.3 (contraste). | Necesita que la clasifiques (sugiero STRETCH nuevo, P2) y un identificador nuevo (propongo D26, sin editar `decisions.md`). Debe calcularse al abrir desde Room, sin tabla nueva ni agregados guardados (R10.20). |
| C12 | **Navegación.** R1.1 y el texto de R3 hablan de la pantalla de apps. Inicio navega a Apps desde el aviso "sin apps". La guía recomienda mover Apps a Ajustes. | No aplicar antes de la demo. Seguir el camino seguro de la sección 7. |
| C13 | **"Intención fijada".** La guía dice que Inicio muestra la fijada por la persona. No existe ese campo. | Sin cambio de Room: Inicio muestra la intención activa más reciente. Fijar una exigiría un campo nuevo y una migración; se deja fuera. |
| C14 | **"¿Cuándo?" en una intención.** El producto dice "sin subtareas, fechas ni casillas". | No implementar. No estaba en tu lista. Se quita de la guía. |
| C15 | **Iconos.** El ojo para la detección contradice "sin vigilancia" (producto y `visual-direction.md`). El candado para "solo en este teléfono" sugiere seguridad o cifrado, y el cifrado de intenciones (tarea 14.1) es STRETCH y no está hecho. La hoja de Invitación se parece al brote de Intención. | Ver sección 7, punto 9. |
| C16 | **Permisos (R13.3, lista cerrada).** La guía no pide permisos. `core-splashscreen` sería dependencia nueva. | No se agrega permiso ni dependencia. Sin `INTERNET`, `QUERY_ALL_PACKAGES` ni `VIBRATE`. |
| C17 | **Superficie "Setup" con borde.** El primer pase usa un borde de color primario. La guía permite bordes solo en campos. | Quitar el borde y mantener icono más texto. |
| C18 | **Palabras prohibidas.** La guía prohíbe "bloquear" y "límite". El onboarding dice "No bloquea nada" (tranquiliza) y los Ajustes usan "límites" para el tope diario. | Proponer excepción: se permite una negación tranquilizadora ("no bloquea nada") y el nombre de ajustes "límites diarios". El resto de usos se revisa. Decisión tuya (sección 6, decisión 17). |

---

## 4. Cálculo de contraste (WCAG 2.x)

**Es un cálculo, no una medición en pantalla.** Script desechable en `scratch/contrast.py` (no se sube). Fórmula de luminancia relativa de WCAG 2.x. Objetivos: 4,5:1 texto, 3:1 componentes y bordes.

**Supuesto importante:** la guía solo define `fondo`, `superficie`, `primario` y `primarioSuave` para Mar, Páramo y Atardecer. Para el resto de roles (`texto`, `textoSuave`, `sobrePrimario`, `sobrePrimarioSuave`, `contorno`, `superficieElevada`, `intencion*`, `error`) usé los valores de Bosque sin cambios. Es el mejor caso posible: si luego "ajustas el tono" de esos roles, hay que recalcular.

| Par (mínimo) | Bosque claro | Bosque oscuro | Mar claro | Mar oscuro | Páramo claro | Páramo oscuro | Atardecer claro | Atardecer oscuro |
|---|---|---|---|---|---|---|---|---|
| texto/fondo (4,5:1) | 14,70 | 14,86 | 14,72 | 14,83 | 14,62 | 14,94 | 14,43 | 15,14 |
| texto/superficie (4,5:1) | 13,59 | 13,22 | 13,63 | 12,57 | 13,38 | 13,16 | 13,04 | 13,77 |
| textoSuave/fondo (4,5:1) | 6,09 | 8,19 | 6,09 | 8,17 | 6,05 | 8,24 | 5,97 | 8,35 |
| textoSuave/superficie (4,5:1) | 5,63 | 7,28 | 5,64 | 6,93 | 5,54 | 7,25 | 5,40 | 7,59 |
| sobrePrimario/primario (4,5:1) | 6,38 | 10,11 | 6,59 | 9,74 | 6,58 | 11,01 | 6,76 | 10,25 |
| sobrePrimarioSuave/primarioSuave (4,5:1) | 10,09 | 8,08 | 10,03 | 8,23 | 10,05 | 8,25 | 9,90 | 9,50 |
| primario como texto/fondo (4,5:1) | 5,85 | 9,91 | 6,05 | 9,52 | 6,00 | 10,85 | 6,08 | 10,23 |
| primario como texto/superficie (4,5:1) | 5,41 | 8,81 | 5,60 | 8,07 | 5,49 | 9,55 | 5,50 | 9,30 |
| primario gráfico/fondo (3:1) | 5,85 | 9,91 | 6,05 | 9,52 | 6,00 | 10,85 | 6,08 | 10,23 |
| intención texto/fondo (4,5:1) | 6,61 | 8,40 | 6,62 | 8,38 | 6,57 | 8,44 | 6,49 | 8,55 |
| intención texto o icono/intencionContenedor (4,5:1) | 5,56 | 6,60 | 5,56 | 6,60 | 5,56 | 6,60 | 5,56 | 6,60 |
| sobreIntencionContenedor/intencionContenedor (4,5:1) | 10,88 | 10,59 | 10,88 | 10,59 | 10,88 | 10,59 | 10,88 | 10,59 |
| error/superficieElevada (4,5:1) | 6,32 | 6,63 | 6,32 | 6,63 | 6,32 | 6,63 | 6,32 | 6,63 |
| primario/primarioSuave, icono en chip (3:1) | 4,93 | 5,64 | 5,05 | 5,53 | 5,06 | 6,28 | 5,11 | 6,72 |
| contorno/fondo (3:1) | **1,54 ✗** | **1,81 ✗** | **1,54 ✗** | **1,81 ✗** | **1,53 ✗** | **1,82 ✗** | **1,51 ✗** | **1,84 ✗** |
| contorno/superficie, campo (3:1) | **1,43 ✗** | **1,61 ✗** | **1,43 ✗** | **1,53 ✗** | **1,40 ✗** | **1,60 ✗** | **1,37 ✗** | **1,68 ✗** |
| primarioSuave/superficie, indicador de navegación (3:1) | **1,10 ✗** | **1,56 ✗** | **1,11 ✗** | **1,46 ✗** | **1,09 ✗** | **1,52 ✗** | **1,07 ✗** | **1,38 ✗** |

**Pares de texto: todos pasan** en los ocho casos. El más bajo es el icono primario sobre el chip primarioSuave de Bosque claro (4,93:1).

**Pares que fallan y ajuste mínimo PROPUESTO (hasta que lo apruebes)**

1. **`contorno` como borde de campo (1 dp).** Falla en los ocho casos. Propuesta sin inventar paleta: separar dos usos. `contorno` queda para divisores y la línea de recorrido del Historial (decorativos, no necesitan 3:1). Un rol nuevo `contornoCampo`, que es `contorno` con solo la luminosidad cambiada: **`#6C8C7D` en claro** y **`#4D7685` en oscuro**. Esos dos valores cumplen 3:1 contra los ocho fondos y superficies. El borde en foco de 2 dp ya usa `primario` y pasa.
2. **Indicador de la barra de navegación (`primarioSuave` sobre `superficie`).** Falla en los ocho casos (1,07 a 1,56). No se arregla cambiando solo la luminosidad sin dañar el texto que va encima (`sobrePrimarioSuave`). Propuesta: el indicador es decorativo y el estado seleccionado lo lleva el icono relleno, el icono en `primario` (pasa 4,93 o más sobre el indicador) y la etiqueta. El pase visual actual exige 3:1 para el indicador (`ContrastTest`, "secondaryContainer vs surfaceContainer"). Habría que decidir si esa prueba se cambia por la de icono más etiqueta. Alternativa: pintar el indicador con `primario` al 24 % sobre la barra, pero eso es un tono nuevo y no lo calculé.
3. **Páramo y Atardecer: roles sin especificar.** La guía dice que se derivan de Bosque "ajustando solo el tono". Eso no es calculable. Propuesta: la tabla de cada paisaje define los 14 roles completos (aunque varios repitan Bosque), igual que Bosque. Las cifras de arriba muestran que repetir Bosque funciona para texto. Falta decidir si `sobrePrimarioSuave` (verdoso) sobre un contenedor oliva o marrón se ve bien: pasa el contraste, pero es una decisión de gusto.
4. **Decorativos.** Las crestas al 14 % y 26 % y el disco de luz no llevan información. No necesitan contraste y el estado se dice con el chip.

---

## 5. Fuentes y tamaño del APK

**Licencias (solo lectura):**

- Figtree: SIL Open Font License 1.1, "Copyright 2022 The Figtree Project Authors". Texto en [OFL.txt de Google Fonts](https://github.com/google/fonts/blob/main/ofl/figtree/OFL.txt). Metadatos en [METADATA.pb](https://github.com/google/fonts/blob/main/ofl/figtree/METADATA.pb): subconjuntos latin y latin-ext, eje `wght` de 300 a 900. Repositorio original: `github.com/erikdkennedy/figtree`.
- Fraunces: SIL OFL 1.1, "Copyright 2018 The Fraunces Project Authors". Texto en [OFL.txt de Google Fonts](https://github.com/google/fonts/blob/main/ofl/fraunces/OFL.txt). Metadatos en [METADATA.pb](https://github.com/google/fonts/blob/main/ofl/fraunces/METADATA.pb): latin, latin-ext y vietnamese; ejes `SOFT` 0 a 100, `WONK` 0 a 1, `opsz` 9 a 144, `wght` 100 a 900.
- Ninguno de los dos archivos OFL declara un "Reserved Font Name". Las condiciones de la OFL: se puede incluir en una app, se deben conservar el aviso de derechos y el texto de la licencia con cada copia, y las fuentes no se venden por separado. Crear una instancia estática es una "versión modificada", que la OFL permite. Resultado: hay que empaquetar `OFL.txt` y el aviso de cada fuente (por ejemplo en `res/raw` o en la pantalla de Ajustes → Licencias, a decidir).
- Content was rephrased for compliance with licensing restrictions.

**Tamaños de los archivos oficiales variables** (API de GitHub, repositorio de Google Fonts): `Figtree[wght].ttf` 62 712 bytes; `Fraunces[SOFT,WONK,opsz,wght].ttf` 360 440 bytes. Las versiones cursivas no se necesitan (no se usa cursiva).

| Opción | Estimación de tamaño | Comentario |
|---|---|---|
| Figtree variable + Fraunces variable | cerca de 0,42 MB | Medida de los archivos oficiales. Más simple de empaquetar. |
| Figtree variable + Fraunces estática (400, SOFT 100, WONK 0, un solo `opsz`), recortada a Latín | Figtree 0,06 MB más Fraunces estimada en 0,05 a 0,15 MB (estimación mía, no medida) | Recomendada: la fuente se ve igual en todos los teléfonos. Requiere correr una herramienta de fuentes una vez fuera del proyecto. |
| Figtree en tres estáticas (400, 500, 600) | estimada 0,1 a 0,2 MB | Innecesaria: el archivo variable ya pesa 63 KB. |

**Riesgo de ejes en Compose.** `Font(...)` con `FontVariation.Settings` funciona desde API 26 (el proyecto tiene `minSdk` 29), así que no depende de la versión del teléfono. El Compose BOM del proyecto es `2026.01.00`. No pude confirmar en el código de Compose cómo trata etiquetas de ejes propias como SOFT y WONK ni el eje `opsz` automático, y las pruebas Robolectric del proyecto no dibujan fuentes reales. **Es un punto a verificar en el teléfono con una prueba corta.** Por eso recomiendo la instancia estática de Fraunces: elimina el riesgo de los ejes y baja el tamaño. Si el propietario prefiere no usar una herramienta externa, se empaqueta la variable y se acepta el riesgo.

**Cobertura del español:** ambos incluyen el subconjunto latin y latin-ext según sus metadatos, que cubre ñ, vocales con tilde, ü, ¿ y ¡. No descargué los archivos, así que **la cobertura no se verificó glifo por glifo**. Se verifica al preparar las fuentes: una prueba corta que renderice "¿Qué quieres recuperar? ¡Hola! ñ á é í ó ú ü" y compare con la fuente del sistema.

**Sin descargas:** las fuentes se copian a `app/src/main/res/font/` (nunca fuentes descargables). El hook de privacidad no cambia. **No se añade ninguna dependencia.**

**Iconos de Material.** El proyecto ya depende de `androidx.compose.material:material-icons-core` (`gradle/libs.versions.toml`), que da `Icons.Filled.Home`, `Favorite`, `Search`, `Place`, `DateRange` y `Settings` usados en `Destination.kt`. No depende de `material-icons-extended`. La compilación tiene `isMinifyEnabled = false` (`app/build.gradle.kts`), así que no se recorta nada: ya se paga el tamaño de la biblioteca core. Los iconos propios son vectores pequeños adicionales (cada uno son unos cientos de bytes).

---

## 6. Decisiones que requieren tu aprobación

Cada una trae una recomendación. Ninguna de estas decisiones se cierra sin ti. D2, D10, D12 y D17 siguen ABIERTAS.

1. **Reemplazar la paleta D25 por Bosque y enmendar R17.8 a R17.10, D25, tareas 12.4 y 12.5, `ContrastTest` y las pruebas de tema.** Recomendado: sí, porque todo el diseño se calculó sobre Bosque. Riesgo: D25 viene de tu portafolio.
2. **Color de acción: verde de Bosque o azul de D25.** Recomendado: verde. Si prefieres azul, usa Mar como paisaje predeterminado.
3. **Paisajes como tercera opción de apariencia (enmienda de R17.9).** Recomendado: sí, empezando con Bosque y Mar. Páramo y Atardecer solo si queda tiempo y con los 14 roles definidos.
4. **Colores dinámicos del sistema.** Recomendado: no construir. Cambian los colores y la garantía de contraste, y contradicen "una sola paleta".
5. **Fuentes: Fraunces variable con ejes o instancia estática.** Recomendado: Figtree variable y Fraunces estática recortada. Requiere tu visto bueno para usar una herramienta de fuentes una sola vez, fuera del proyecto, y para empaquetar los avisos OFL.
6. **Contrato de la Invitación.** Recomendado: se mantiene "Ver opciones / Más tarde / Ahora no" y la pantalla de opciones. Solo cambia lo visual. El canal queda como está (D17 abierta).
7. **Tarjeta de Llegada de 2 s.** Recomendado: conservar 2 s, con anillo de 900 ms, vibración y región en vivo cortés, sin mostrar la intención. Alternativa: duración mayor solo con TalkBack encendido. Hallazgo anterior del teléfono: la tarjeta no se observó (UIAutomator tomó la captura tarde), lo cual no prueba que no apareciera.
8. **Historial.** Recomendado: encabezados por día y línea de recorrido (P2). Colapsar con "×N": no. Si lo quieres, regla mínima: solo Llegadas del mismo Espacio, mismo valor de Demo, dentro de 30 minutos y del mismo día; nunca Invitaciones; la fila dice "3 llegadas a (Espacio), entre 9:10 y 9:40" y se expande con un toque o con una acción personalizada para TalkBack.
9. **Reflexión semanal.** Recomendado: clasificarla como STRETCH nuevo, fase P2, no antes de la demo, con una clave de DataStore que la apaga y cálculo al abrir. Redacción en la sección 7, punto 13.
10. **Momento del cambio de navegación.** Recomendado: no antes del 4 dic. Hacerlo después de validar la demo, o nunca (sección 7, punto 10).
11. **Alcance del onboarding y qué es obligatorio.** Recomendado: ver sección 7, punto 12. Mínimo obligatorio: ninguno bloquea; NFC y batería siempre opcionales.
12. **Icono de detección.** Recomendado: disco de luz lleno (activa) y disco de luz tenue con contorno (detenida), ligado al Claro. Sin ojo.
13. **Alcance del juego de iconos propios.** Recomendado: P0 brote y crestas; P1 Espacio, Llegada y detección; P2 Invitación. Si no hay tiempo, iconos estándar.
14. **Logo, splash e ícono adaptativo.** Recomendado: no hacerlos sin un logo aprobado (el archivo de concepto en `assets/brand/` no está aprobado y no se usó). Un splash con `core-splashscreen` sería una dependencia nueva.
15. **Vocabulario: "Llegada" frente a "Visita" en español.** Recomendado: Llegada (y Arrival en inglés), como pide el producto.
16. **Importancia del canal de notificación (D17).** Recomendado: queda ABIERTA. No se cambia.
17. **Excepción de palabras prohibidas.** Recomendado: permitir "no bloquea nada" (tranquilizador) y "límites diarios" en Ajustes; revisar el resto.
18. **"¿Cuándo?" en las intenciones.** Recomendado: no hacerlo (choca con "sin fechas").
19. **Intención fijada en Inicio.** Recomendado: no; Inicio muestra la más reciente activa.
20. **Candado.** Recomendado: no usarlo. Un icono de teléfono más el texto "Solo en este teléfono".

---

## 7. Validación técnica por punto

**1. Paleta.** Ver C1 y C2 (sección 3). Hoy `PaletteTokens.kt` tiene los valores D25 y `ModeTokens` con 22 roles y 27 pares en `pairs()`. Bosque tiene 14 roles. Los roles del primer pase (`neutralSurface`, `stateSurface`, `intentionSurface`) se reemplazan por `superficie`, `superficieElevada` e `intencionContenedor`.

**2. Contraste.** Sección 4.

**3. Fuentes.** Sección 5.

**4. El Claro.** Costo por fotograma: un dibujo estático de un degradado de cielo, un disco radial y tres trazados; no se redibuja salvo (a) el fundido de 400 ms al cambiar el estado de la detección (unos 24 fotogramas, una vez por cambio) y (b) un cambio de la posición del sol. La posición depende de la hora local; con un `Clock` inyectado se calcula una vez al mostrar la pantalla y cada 15 minutos mientras la pantalla está visible (la propuesta del propietario permitía hasta una vez por minuto; cada 15 minutos mueve el disco en pasos de unos píxeles y gasta menos). Nunca una animación continua. Movimiento reducido: leer `Settings.Global.ANIMATOR_DURATION_SCALE`, que no requiere permiso. Compose probablemente ya consulta esa escala en su reloj de animación (a verificar), pero conviene una función explícita (como en el boceto de la guía) y una prueba con escala 0. TalkBack: `clearAndSetSemantics {}` en el dibujo; el chip lleva el texto. Cabida en 360 x 800 dp a escala 1,0: estimación de altura = barra de estado 24 + Claro 220 + intención de 3 líneas a 40 sp (120) + chip de espacio (32) + chip de estado (48) + fila de configuración (48) + separaciones (64) + barra de navegación 72 = unos 630 dp, dentro de 800. A escala 2,0 no cabe y la pantalla debe tener scroll (hoy `HomeScreen` es la que decide; hay que verificarlo en la implementación).

**5. Inicio: una sola intención.** Hoy Inicio no muestra el texto de ninguna intención: lee `activeCount` y muestra avisos (`HomeNotice`) con `leadRank` para decidir cuál lleva el botón relleno (`HomeScreen.kt`). El repositorio ya ofrece `observeAll()` (`IntentionRepository.kt`), así que mostrar la más reciente activa no necesita Room nuevo. Sin intención activa: se muestra el Claro con la luz y la tarjeta "Empieza con una intención" con una acción primaria; no hay Invitaciones sin intención (D16). **Conflicto con el pase 1:** la guía pide "Iniciar la detección" como primaria cuando está detenida (coincide) y no menciona "Detener". El pase 1 aprobó que el estado activo no tenga botón relleno y que "Detener la detección" tenga contorno (`HomeStatesTest`). Se conserva lo aprobado.

**6. Invitación.** Ver C3 a C5. Solo visual: el Claro pequeño de 140 dp en la pantalla de opciones, la intención en `intencionDisplay`, el mismo tamaño para todas las acciones. La Invitación en la notificación no cambia de texto.

**7. Llegada.** Ver C6 y C7. La tarjeta actual (`ArrivalNotice` en `SpacesScreen.kt`) es una `Card` con región en vivo cortés, se retira a los 2 s, y la vibración se entrega una vez (`HapticArrivalFeedback`, `CONFIRM` en API 30 o superior, `CONTEXT_CLICK` en API 29). El anillo de 900 ms cabe dentro de los 2 s. Cadenas por cambiar (inglés y español, 9 claves): ver C8. "Registrado en este teléfono" no se agrega con candado (C15). No se agrega contador ni insignia.

**8. Historial.** Hoy `HistoryScreen.kt` es una `LazyColumn` de filas `FugaCard`, cada una un único nodo con una oración para TalkBack, con "Demo" primero, el botón "Eliminar el historial" encima, tope de 1000 filas y 90 días de retención. Encabezados de día: se agregan con `stickyHeader` o un ítem con `heading()`. Línea y nodos: se dibujan en la fila. Agrupar repetidas: no recomendado, porque cada registro es un hecho (R10), y una fila con varias entradas rompe "una fila = una oración". La etiqueta Demo nunca se colapsa con la que no es Demo.

**9. Iconos de detección y significado.** El ojo evoca vigilancia y está prohibido por `docs/visual-direction.md` y por el producto. Alternativa: el disco de luz del Claro (lleno = activa, tenue con contorno = detenida) con texto. El candado sugiere seguridad o cifrado que FUGA no promete (R9.11 dice que NFC no es seguridad y el cifrado es STRETCH). El brote para la Intención es adecuado. La "hoja" de la Invitación se confunde con el brote: usar el icono estándar de notificación como respaldo hasta tener uno distinto. **Seis iconos propios como `ImageVector`:** brote, etiqueta NFC (punto y dos arcos), anillo con punto, hoja, disco de luz y crestas. Se dibujan con `PathBuilder` en un archivo `FugaIcons.kt` o como XML en `res/drawable`. Regla de descripción: `contentDescription = null` cuando hay texto al lado; el texto lleva el significado. Costo de tamaño: cada vector son unos cientos de bytes. Dependencia actual: `material-icons-core` (sección 5).

**10. Navegación.** Mover Apps a Ajustes (4 destinos) afectaría: el aviso de Inicio "sin apps" (`home_noapps_action` navega a `Destination.ObservedApps`), el onboarding (hoy sin paso de apps), R1.1 y R3, `DestinationsReachableTest`, `AppNavigationLayoutTest`, el riel lateral, la pila de retroceso y TalkBack. La demo necesita que el propietario marque la app `:demo-feed` y la intención preferida en Apps. **Camino seguro:** (a) conservar la ruta `observed_apps`; (b) añadir primero una entrada "Apps observadas" en Ajustes y la acción en el aviso de Inicio, sin quitar la barra; (c) validar la configuración inicial, la demo y TalkBack; (d) solo entonces quitar el destino de la barra. Recomendación: no hacer el paso (d) antes del 4 dic. El paso (b) es seguro y barato (S), pero no es necesario para la demo.

**11. Búsqueda de apps.** `PackageManagerAppCatalog.list()` usa `queryIntentActivities` con `MAIN` y `LAUNCHER`, visible por el elemento `<queries>` del manifiesto. No hay `QUERY_ALL_PACKAGES`. Un filtro "el nombre contiene" sobre la lista ya cargada es viable sin permisos, normalizando mayúsculas y acentos (descomposición Unicode y quitar marcas) y sin registrar nombres. Fuente grande: un campo con etiqueta y la lista con scroll. Ocultar apps del sistema: el catálogo hoy no distingue sistema; haría falta leer `ApplicationInfo.flags`, que es información de las apps ya visibles (sin permiso nuevo). No se muestran nombres de paquete (`CatalogApp.toString()` ya los oculta). Es P1.

**12. Onboarding.** Hoy `OnboardingStep` (en `:domain`) tiene `WELCOME`, `USAGE_ACCESS`, `NOTIFICATIONS`, `BATTERY_EXEMPTION` e `INTENTION`. Cada resultado se guarda en DataStore (`onboarding_step_<PASO>`), y el flujo se reanuda en el primer paso sin resolver (`firstUnresolved()`), también tras cerrar el proceso. `leave()` solo oculta el flujo; Inicio ofrece continuar. Hoy ningún paso bloquea la app. No hay paso de apps ni de Espacios. **Propuesta:** pasos Bienvenida con el Claro (luz encendida) y "Un lugar para volver", Intención, Apps observadas (nuevo, con la búsqueda), Acceso de uso, Notificaciones, Batería (opcional) y Espacio con NFC (opcional). Todos saltables. "Completo" significa que cada paso tiene un resultado, como ahora. Agregar pasos cambia `OnboardingStep` (dominio) y exige pruebas nuevas; un `Paso` desconocido ya se ignora al leer (`mapNotNull`). Impacto en la demo: el video puede empezar con instalación limpia, así que el primer fotograma importa. Aun así es la tarea más grande de P1: recomiendo hacer primero solo la primera pantalla con el Claro y dejar los pasos como están.

**13. Reflexión semanal.** Una frase de la forma "Esta semana anotaste 4 llegadas a (Espacio)." Reglas: descriptiva; sin comparación con otras semanas; sin porcentajes; sin "mejoró", "más que", "solo" ni "ya"; no afirma que FUGA mejore la atención (R10.19); un interruptor en Ajustes, apagado por defecto; se calcula al abrir desde Room (conteo de `arrival` en los últimos 7 días; sin tabla nueva, sin agregados guardados, R10.20); respeta el filtro de Demo (no cuenta registros Demo con los reales); no se muestra si el conteo es 0; se borra con el Historial. R10.11 permite los conteos como números locales sin pantalla; esta frase sería la primera pantalla, por eso necesita tu aprobación y su ID (propongo D26).

**14. Paisajes.** Persistencia: una clave de DataStore `landscape` (como `theme_mode` en `SettingsStore.kt`). Cambio en vivo sin relanzar: el tema ya se aplica antes del primer fotograma; basta con leerlo del mismo flujo. Pruebas: matriz 4 paisajes x 2 modos en `ContrastTest`. Costo: un `enum` y cuatro tablas de 14 roles. Recomendación: Bosque y Mar primero, como dice la guía.

**15. Movimiento.** Hoy el código no tiene animaciones (búsqueda de `animate*`, `AnimatedVisibility`, `Crossfade`, `tween`: 0 resultados). Los cuatro movimientos permitidos: fundido de la luz del Claro (400 ms), anillo de la llegada (900 ms), fundido cruzado de pestañas (240 ms) y deslizamiento de diálogos (240 ms, el estándar de Material). Todos a 0 ms con la escala del sistema en 0. Curva `FastOutSlowInEasing`; sin rebote.

**16. Texto y voz.** Tamaño del cambio: 307 cadenas en inglés. Violaciones vistas: "Observed apps" (nombre de pantalla; el vocabulario pide "Watched apps"), "Save Intention" y "Delete the History" (mayúsculas internas), 9 cadenas con "visit/visita", "bloquea" y "límite(s)" en 11 líneas del español, y mayúsculas en medio de frase en español ("Invitaciones", "Espacios", "Intenciones" en `values-es/strings.xml`). Con la guía actual el español debería escribir "invitaciones" y "espacios" en minúscula. Es un cambio mecánico pero amplio, y toca pruebas de paridad y de neutralidad.

**17. Splash, ícono adaptativo y wordmark.** El logo no está aprobado. Un ícono adaptativo con las crestas es un recurso nuevo que debes aprobar; no se crea. El splash de Android 12 y posteriores ya muestra el ícono de la app sin dependencia; uno propio exigiría `core-splashscreen`.

**18. Las "pruebas" de la sección 14 de la guía (explicadas sin tecnicismos).** Son revisiones de diseño que haces con los ojos, no pruebas automáticas.

| Prueba de la guía | Qué significa | Ejemplo cotidiano | Automática o manual |
|---|---|---|---|
| Del logo tapado | Si tapas el nombre FUGA, ¿aún se reconoce la app? | Reconoces un refresco por su botella aunque tapes la etiqueta | Manual |
| De un solo énfasis | En cada pantalla debe haber una sola cosa que llame la atención | Un cartel con una sola palabra grande se lee mejor que uno con tres | Manual |
| Del botón | Debe haber exactamente una acción principal | En una puerta, una sola manija grande | Automática (cuenta de botones rellenos por pantalla) y manual |
| Del filtro de ruido | Cada texto, icono y borde debe servir para algo | Quitar de la mesa lo que no usas | Manual |
| De coherencia | Mismos nombres, verbos y mayúsculas en toda la app | Llamar siempre "llegada" a lo mismo | Parcial: la paridad EN/ES, los términos prohibidos y las mayúsculas se pueden automatizar; el criterio lo revisas tú |
| De sensación | La app no debe parecer un bloqueador, un tablero, una lista de tareas ni un juego | Una sala tranquila frente a una oficina ruidosa | Manual |

Se automatizan: la matriz de contraste, la paridad de cadenas, la semántica de accesibilidad (títulos, descripciones, tamaño de toque) y la regla de una acción primaria por pantalla. Siguen siendo manuales: las seis de arriba en su parte de criterio, TalkBack real, fuente a 200 %, y las pruebas en el teléfono.

---

## 8. Qué se puede implementar y qué no

**Todo lo que pide la dirección visual se puede hacer sin backend, sin Internet y sin IA.** En concreto:

- Tema Bosque, tres paisajes más (Mar, Páramo, Atardecer), claro, oscuro y sistema.
- Fuentes empaquetadas en `res/font`.
- El Claro con `Canvas`, dibujado con los colores del tema.
- Superficies, botones, chips, estados vacíos, iconos como vectores.
- Llegada con anillo, vibración (ya existe) y región en vivo.
- Historial agrupado por día con línea de recorrido.
- Búsqueda local en Apps con la lista ya cargada.
- Onboarding rediseñado con progreso en DataStore.
- Reflexión semanal calculada al abrir desde Room, con interruptor en DataStore.

**Lo que NO se debe añadir:**

- El permiso `INTERNET`, o cualquier cliente HTTP.
- `QUERY_ALL_PACKAGES` (el elemento `<queries>` basta, D11).
- `VIBRATE` (la vibración usa `performHapticFeedback`, sin permiso, y la lista del R13.3 es cerrada).
- Fuentes descargables o de red.
- Analítica, IA, bibliotecas de animación (Lottie y similares) o imágenes de fuera.
- `material-icons-extended` completo.
- Una dependencia para el splash (`core-splashscreen`) sin tu aprobación.
- `assets/brand/fuga-mark-concept.png` (no aprobado).

---

## 9. Plan de implementación en commits pequeños

**Regla de todas las fases:** cada commit mantiene funcionando la cadena central (detección, Invitación, Llegada, Historial). Guardia de regresión: las pruebas existentes (`:domain` 280 y `:app` 653 al día de hoy) más una corrida manual de 5 minutos de la demo en el Motorola al final de cada fase. Tamaños: S = menos de medio día, M = medio día a un día, L = más de un día.

**Fase P0: identidad esencial (después de aprobar las decisiones 1, 2 y 5)**

| # | Título del commit | Áreas | Pruebas que se añaden | Qué se verifica en la PC | Qué necesita el teléfono | Reversión | Tamaño |
|---|---|---|---|---|---|---|---|
| 1 | Fuentes empaquetadas y tipografía | `res/font`, `Typography` propia, avisos OFL | No hay fuentes descargables; escala de texto | Compilación y pruebas | Ver Fraunces y la ñ | Revertir el commit | M |
| 2 | Tema Bosque (claro y oscuro) y formas | `PaletteTokens`, `FugaTheme`, `Shapes` | `ContrastTest` con la matriz (ahora Bosque) y `contornoCampo` | Contraste y pruebas de tema | Modo claro y oscuro a ojo | Revertir; D25 sigue en el código anterior | L |
| 3 | Botones y superficies jerárquicas | `Components.kt`, `Surfaces.kt` | Una acción primaria por pantalla; 48 dp | `HomeStatesTest` | Revisión visual | Revertir | M |
| 4 | El Claro e Inicio con la intención | `home`, nuevo `Claro` | Semántica vacía del Claro; movimiento reducido; Inicio sin intención | `HomeStatesTest` | Cabida 360 x 800 y fuente 2,0 | Revertir | L |
| 5 | Estados vacíos e iconos básicos | `EmptyState`, `Destination` (icono de Intención) | Etiquetas de navegación | `EmptyStatesTest` | Revisión visual | Revertir | M |
| 6 | Llegada: anillo y vocabulario | `SpacesScreen`, 9 cadenas EN y ES | `ArrivalStringsTest` actualizado; anillo con escala 0 | Pruebas de Llegada | Llegada real con la etiqueta, vibración, TalkBack | Revertir | M |
| 7 | Texto en minúsculas y vocabulario | `strings.xml` (EN y ES) | Paridad y neutralidad | Pruebas de cadenas | Revisión rápida | Revertir | M |

**Compuerta de P0:** corrida de 5 minutos de la demo en el Motorola. Si algo falla, no se pasa a P1.

**Fase P1: diferenciación**

| # | Título del commit | Áreas | Pruebas que se añaden | PC | Teléfono | Reversión | Tamaño |
|---|---|---|---|---|---|---|---|
| 8 | Paisaje Mar y selector | `SettingsStore` (clave nueva), `AppearanceSettings` | Matriz de contraste Mar | Contraste y cambio en vivo | Cambio de paisaje en vivo | Revertir | M |
| 9 | Búsqueda en Apps | `observedapps` | Filtro con acentos y mayúsculas | Pruebas del filtro | Fuente 200 % e IME | Revertir | M |
| 10 | Primera pantalla del onboarding con el Claro | `onboarding` | Recuperación tras cerrar el proceso | Pruebas de onboarding | Instalación limpia | Revertir | M |
| 11 | Iconos propios principales (Espacio, Llegada, detección) | `FugaIcons` | Etiquetas | Pruebas de iconos | Revisión visual | Revertir | M |
| 12 | Entrada "Apps observadas" en Ajustes (sin quitar el destino) | `settings` | Navegación | `DestinationsReachableTest` | Alcanzable | Revertir | S |

**Fase P2: profundidad**

| # | Título del commit | Áreas | Pruebas que se añaden | PC | Teléfono | Reversión | Tamaño |
|---|---|---|---|---|---|---|---|
| 13 | Historial por día con línea de recorrido | `HistoryScreen` | Encabezados, una oración por fila | `HistoryScreenTest` | TalkBack | Revertir | M |
| 14 | Reflexión semanal | `settings`, `data` | Redacción y apagado | Pruebas de redacción | Revisión | Revertir | M |
| 15 | Páramo y Atardecer | `PaletteTokens` | Matriz | Contraste | Revisión | Revertir | S cada uno |
| 16 | Iconos propios restantes | `FugaIcons` | Etiquetas | Pruebas | Revisión | Revertir | S |

**Estimación realista contra 6 días (28 nov a 4 dic, 2:00 p. m. PT).** Cuenta aproximada, dependiente de que apruebes rápido: día 1 decisiones y commits 1 y 2; día 2 commits 3 y 4; día 3 commits 5 a 7 y la compuerta de P0 en el Motorola; día 4 commits 8 y 9, y quizá 10; día 5 congelar, instalación limpia de la versión release, ensayo de la demo (tareas 13.x y 15.x); día 6 grabar el video y entregar. P0 cabe. De P1 caben realistamente los commits 8, 9, 10 y 12. P2 no cabe sin poner en riesgo la entrega.

**Línea de corte recomendada (se recorta en este orden):** primero los paisajes Páramo y Atardecer; después la reflexión semanal; después los iconos propios que no sean brote y crestas; después el colapso en el Historial (ya no se hace); después el Historial por día; después el rediseño completo del onboarding (solo la primera pantalla); después el selector de paisajes; nunca se toca la cadena central.

---

## 10. Validación manual más simple para ti (máximo 10 puntos)

Cuando tengas tiempo, con el teléfono en la mano, mira estas diez cosas. No hace falta ningún paso técnico.

1. Abre FUGA. ¿Lo primero que ves es la intención y un paisaje de montañas con luz?
2. ¿Hay un solo botón que llama la atención en la pantalla?
3. Pon la detección en marcha y detenla. ¿La luz del paisaje cambia y el texto del estado dice lo mismo?
4. Cambia a modo oscuro y claro. ¿Todo se lee bien y sin esfuerzo?
5. Agranda el texto del teléfono al máximo. ¿Todo se puede leer y alcanzar con el dedo desplazando la pantalla?
6. Activa TalkBack un minuto en Inicio y en Historial. ¿Cada fila se lee como una frase completa?
7. Acerca el teléfono a una etiqueta registrada. ¿Ves el anillo, sientes la vibración y se lee "llegada"?
8. Mira Historial. ¿Se entiende sin sentirte juzgado (sin totales, sin colores de aprobado o error)?
9. Cambia el idioma entre español e inglés. ¿Las palabras (llegada, espacio, intención) son siempre las mismas?
10. Lanza la demo completa de 5 minutos. ¿La cadena detección, invitación, llegada e historial sigue igual que antes?

---

## 11. Riesgos y preguntas abiertas

**Riesgos**

- **Tiempo.** Quedan unos 6 días y el 4 dic llega con la demo y el video por hacer. Cambiar la paleta y las fuentes toca todas las pantallas a la vez: un error visible en un commit grande (el 2) puede costar un día.
- **No se verificó nada en el teléfono.** Ni el Claro, ni el anillo, ni las fuentes, ni la tarjeta de Llegada. El pase visual 1 tampoco se validó en el teléfono (A19 a A22 pendientes).
- **Pruebas que citan texto.** Cambiar "Visit" por "Arrival" y poner minúsculas en el español rompe varias pruebas existentes (unos 14 archivos de prueba mencionan "visit"; no todos dependen del texto). Se actualizan en el mismo commit.
- **Ejes de Fraunces.** Solo se confirman en el teléfono. Mitigación: instancia estática.
- **Indicador de navegación.** No cumple 3:1 en ningún caso; hay que decidir cómo se prueba.
- **Roles sin especificar** de Páramo y Atardecer.
- **Lectura del tamaño de la intención:** `intencionDisplay` a 30 sp en Fraunces a escala 2,0 ocupa mucho: Inicio debe desplazarse.

**Preguntas abiertas**

1. ¿Verde de Bosque o azul D25 como color de acción?
2. ¿Quieres que el paisaje predeterminado sea Bosque, o Mar si prefieres azul?
3. ¿Se acepta la herramienta de fuentes de una sola vez fuera del proyecto para producir la instancia estática de Fraunces?
4. ¿Dónde se muestran los avisos de licencia OFL (archivo, pantalla de licencias o ambos)?
5. ¿Se aprueba un identificador nuevo (propongo D26) para la reflexión semanal?
6. ¿Hay un logo aprobado antes del 4 dic?

**Nota sobre los pases anteriores:** el pase 1 sigue siendo válido de forma provisional. Este documento no cambia ninguna decisión cerrada. No cierra D2, D10, D12 ni D17.
