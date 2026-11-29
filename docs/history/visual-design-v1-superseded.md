> **ARCHIVADO, SUPERADO por `.kiro/steering/visual-design.md`; no es regla activa.** Copia antigua conservada solo como historial (D32-N3, aprobado el 28 nov 2026). Sus reglas (ojo de detección, candado, "×N", Material You, barra de 4 destinos, botones "Voy a ello / Seguir un rato", luz 35 %/10 %) NO se aplican.

---

# FUGA — Dirección visual

Documento de reglas obligatorias para cualquier agente o persona que toque la interfaz.
Si algo no está aquí, no se inventa: se pregunta o se aplica el principio más cercano. No se añaden colores, fuentes, iconos ni animaciones fuera de lo definido.

---

## 1. Punto de partida

FUGA es una aplicación Android local de bienestar digital. Detecta sesiones prolongadas en aplicaciones elegidas por la persona y ofrece una invitación discreta para volver a una intención personal. Una intención puede conectarse con un espacio físico mediante NFC, registrando una llegada localmente.

**Sensación buscada**

- calma;
- claridad;
- autonomía;
- regreso a lo importante;
- conexión entre lo digital y lo físico;
- confianza y privacidad.

**La interfaz no debe parecer**

- un bloqueador de aplicaciones;
- una app de productividad;
- un sistema de vigilancia;
- un dashboard analítico;
- una aplicación gamificada;
- una lista genérica de tareas.

**Pinceladas permitidas de productividad:** planear una intención con un momento del día, una reflexión semanal en una frase. Nunca rachas, puntos, metas con porcentaje ni comparaciones.

**Tecnología:** Kotlin nativo, Jetpack Compose, Room, DataStore, dominio separado de Android, funcionamiento local y sin INTERNET.

Consecuencia directa de "sin INTERNET": ninguna fuente, imagen o recurso se descarga. Todo va empaquetado en la app.

---

## 2. Idea rectora: "El claro"

Un claro es el espacio abierto en el bosque donde entra la luz. Es la metáfora de FUGA: salir del ruido digital y volver a un lugar tranquilo, con una intención a la vista.

Esto se traduce en tres decisiones:

1. **La intención es la protagonista**, no el estado del sistema. La persona abre FUGA y ve lo que quiere recuperar, no una lista de avisos técnicos.
2. **Un solo elemento memorable:** el Claro, una ilustración de crestas de montaña y luz en la pantalla de inicio, dibujada en código con los colores del tema. Todo lo demás es silencioso y ordenado.
3. **La luz comunica estado.** Con la detección activa, la luz del Claro está encendida; con la detección detenida, está tenue. El movimiento y el color aportan comprensión, no decoración.

### Qué hay que corregir de la interfaz actual

| Problema observado | Regla que lo corrige |
|---|---|
| Inicio es una pila de avisos de sistema (configuración, detección detenida, batería) | Inicio abre con la intención y el Claro; el sistema pasa a un chip y a una línea (sección 8.1) |
| Todas las pantallas repiten la misma tarjeta azul-oscuro sin jerarquía | Tres tipos de superficie con peso distinto (sección 5) |
| Todos los botones tienen el mismo peso (contorno blanco o texto azul); "Eliminar" luce igual que "Renombrar" | Primario, secundario, terciario y destructivo diferenciados (sección 6) |
| Acciones apiladas y centradas dentro de cada tarjeta | Menú de overflow por fila; la acción principal se queda visible |
| Historial: cinco filas idénticas "Visita / Mesa de lectura" | Agrupar por día, colapsar repetidas, línea de recorrido (sección 8.4) |
| Párrafos de 2 a 3 líneas bajo cada título | Una línea como máximo; el resto va al estado vacío |
| Mayúsculas inconsistentes: "Eliminar el Historial", "Guardar Intención" | Sentence case en todo el texto (sección 12) |
| "Visita" en el historial, "Llegada" en el dominio | Un solo vocabulario (sección 12) |
| Corazón relleno para Intenciones | Icono propio (brote); el corazón evoca "me gusta" y redes sociales |
| Azul claro + violeta sin criterio (nav azul, etiqueta violeta) | Paleta con roles fijos (sección 3) |

---

## 3. Paleta aprobada

### 3.1 Roles de color

| Rol | Uso |
|---|---|
| `fondo` | Fondo de pantalla |
| `superficie` | Superficie base tonal |
| `superficieElevada` | Diálogos, hojas inferiores, snackbar |
| `contorno` | Línea de 1 dp en campos y elementos con contorno |
| `texto` | Texto principal |
| `textoSuave` | Texto secundario y notas |
| `primario` | Acción principal, estado activo, elemento seleccionado |
| `sobrePrimario` | Texto e iconos sobre `primario` |
| `primarioSuave` | Botón secundario, indicador de navegación, chips activos |
| `sobrePrimarioSuave` | Texto sobre `primarioSuave` |
| `intencion` | Violeta: SOLO para lo que pertenece a la intención de la persona (icono de intención, chip de intención, marca lateral) |
| `intencionContenedor` | Fondo tenue de la superficie de intención |
| `sobreIntencionContenedor` | Texto sobre `intencionContenedor` |
| `error` | Solo diálogos de confirmación destructiva y errores reales |

**Significado fijo:** verde/primario = acción y estado activo. Violeta = "lo que me importa a mí". Nunca se intercambian.

### 3.2 Tema base "Bosque"

| Rol | Oscuro | Claro |
|---|---|---|
| `fondo` | `#0E1B20` | `#F2F6F3` |
| `superficie` | `#15262C` | `#E7EEE9` |
| `superficieElevada` | `#1D323A` | `#FFFFFF` |
| `contorno` | `#2F4851` | `#BCCBC4` |
| `texto` | `#E6EEEA` | `#11242A` |
| `textoSuave` | `#A3B5B1` | `#4B615C` |
| `primario` | `#8ED1AA` | `#2B6A53` |
| `sobrePrimario` | `#0B1A14` | `#FFFFFF` |
| `primarioSuave` | `#1F4A3B` | `#CFE8DA` |
| `sobrePrimarioSuave` | `#CDEFDC` | `#12372A` |
| `intencion` | `#BBA9F0` | `#5A48A6` |
| `intencionContenedor` | `#2E2750` | `#E4DFF7` |
| `sobreIntencionContenedor` | `#E4DEFA` | `#2B2160` |
| `error` | `#F2A38F` | `#A63D2B` |

Los fondos oscuros son azul-verde tinta, no negro puro. Los claros son blanco verdoso frío, no crema.

### 3.3 Paisajes (cambio de color)

El usuario elige un "paisaje". Cambian `fondo`, `superficie`, `primario` y `primarioSuave`; el violeta de intención no cambia. Los roles que no aparecen aquí se derivan del tema Bosque ajustando solo el tono.

| Paisaje | Oscuro: fondo / superficie / primario / primarioSuave | Claro: fondo / superficie / primario / primarioSuave |
|---|---|---|
| **Bosque** (predeterminado) | `#0E1B20` / `#15262C` / `#8ED1AA` / `#1F4A3B` | `#F2F6F3` / `#E7EEE9` / `#2B6A53` / `#CFE8DA` |
| **Mar** | `#0C1B25` / `#142A36` / `#84C9E0` / `#1B4658` | `#F1F6F8` / `#E5EEF2` / `#2A6477` / `#CBE6EF` |
| **Páramo** | `#141A17` / `#1D2621` / `#C2D28F` / `#3A4524` | `#F4F5EE` / `#E9ECDF` / `#55631F` / `#DDE6BE` |
| **Atardecer** | `#1B1618` / `#261E22` / `#F0B98A` / `#4A3322` | `#F7F2EF` / `#EFE6E1` / `#8A4B1F` / `#F3DCC9` |

Si falta tiempo: entregar Bosque y Mar. Los otros dos son extra.

**Colores dinámicos de Android 12+ (Material You):** existe como opción en Ajustes, desactivada por defecto. Si fueran el predeterminado, FUGA perdería su identidad.

### 3.4 Uso moderado del color

- 90 % del área son `fondo`, `superficie` y texto.
- `primario` aparece en: la acción principal de la pantalla, el elemento seleccionado, el estado activo y el Claro. Nada más.
- `intencion` aparece solo en contenido ligado a una intención.
- Sin degradados decorativos. Única excepción: el cielo del Claro.
- Sin rojo salvo `error` en una confirmación destructiva.
- El color nunca es el único portador de significado: siempre acompaña a texto o icono.
- Contraste objetivo: 4,5:1 en texto y 3:1 en componentes y bordes. Los pares de la tabla se calcularon de forma aproximada; validarlos con una herramienta de contraste y Accessibility Scanner antes de entregar.

---

## 4. Tipografía

**Dos familias con funciones distintas. Ambas con licencia abierta (OFL) y empaquetadas en `res/font`** (no usar fuentes descargables: no hay INTERNET).

| Familia | Función | Regla |
|---|---|---|
| **Figtree** | Voz de la app: títulos, botones, etiquetas, cuerpo | Pesos 400, 500 y 600 |
| **Fraunces** | Voz de la persona: SOLO sus intenciones y el nombre de un espacio que ella nombró | Peso 400, ejes SOFT al máximo y WONK en 0 |

La regla es la que da identidad: **lo que escribió la persona se ve en serif; lo que dice la app, en sans.** Así su intención destaca sin color ni decoración. Verificar la licencia al empaquetar y usar instancias estáticas si las fuentes variables pesan demasiado.

### Escala

| Estilo | Familia | Tamaño / interlineado | Uso |
|---|---|---|---|
| `intencionDisplay` | Fraunces 400 | 30 / 40 sp | Intención protagonista en Inicio, Invitación y Llegada |
| `intencionMedia` | Fraunces 400 | 22 / 30 sp | Intenciones en listas |
| `tituloPantalla` | Figtree 600 | 28 / 34 sp | Título de cada pantalla |
| `tituloSeccion` | Figtree 600 | 18 / 24 sp | Encabezados de sección |
| `cuerpo` | Figtree 400 | 16 / 24 sp | Texto general |
| `cuerpoSuave` | Figtree 400 | 15 / 22 sp | Descripciones, en `textoSuave` |
| `etiqueta` | Figtree 600 | 15 / 20 sp | Botones, chips, navegación |
| `nota` | Figtree 400 | 13 / 18 sp | Contadores y metadatos. Mínimo absoluto: 12 sp |

- Sin mayúsculas sostenidas ni texto con espaciado ampliado.
- Sin acentuar una sola palabra de un título con otro color o cursiva.
- Ancho de línea máximo cercano a 70 caracteres; en pantallas grandes, el contenido se limita a 560 dp de ancho.
- Wordmark "FUGA": lo define el logo final. Mientras tanto, Figtree 600 de 20 sp.

---

## 5. Espaciado, formas y superficies

**Rejilla de 4 dp.** Valores: 4, 8, 12, 16, 20, 24, 32, 48, 64.

- Margen lateral: 20 dp.
- Entre secciones: 32 dp.
- Padding interno de superficie: 20 dp.

**Formas con jerarquía** (no un único radio para todo):

| Elemento | Radio |
|---|---|
| Superficie de intención | 28 dp |
| Diálogos y hojas inferiores | 28 dp |
| Superficie base | 20 dp |
| Campos de texto | 16 dp |
| Chips | 12 dp |
| Botones | Píldora (50 %) |

**Elevación tonal.** Sin sombras. La profundidad se logra con `superficie` y `superficieElevada`. Los bordes de 1 dp solo en campos y elementos con contorno.

### Tres tipos de superficie

1. **Superficie de intención.** Lo más importante de cada pantalla. Fondo `intencionContenedor`, radio 28 dp, texto en Fraunces. Máximo una por pantalla.
2. **Superficie base.** Agrupa contenido relacionado con una acción. Fondo `superficie`, radio 20 dp, sin borde.
3. **Fila.** Para listas: sin superficie, sin borde, solo espacio. Alto mínimo 64 dp.

Regla anticlonación: **nunca más de dos superficies base consecutivas con el mismo peso.** Si hay una lista, usar filas.

---

## 6. Componentes

### Acciones

| Tipo | Aspecto | Regla |
|---|---|---|
| **Primaria** | Relleno `primario`, texto `sobrePrimario`, 56 dp, píldora | Una por pantalla o estado. Si hay dos candidatas, solo una es primaria |
| **Secundaria** | Relleno `primarioSuave`, texto `sobrePrimarioSuave`, 56 dp | Sin contorno blanco |
| **Terciaria** | Solo texto `primario`, alto mínimo 48 dp | Para acciones de bajo peso |
| **Destructiva** | Texto `error`, solo dentro del menú de overflow y del diálogo de confirmación | Nunca como botón suelto en la tarjeta |

- Archivar o eliminar un elemento individual: ejecutar y ofrecer "Deshacer" en un snackbar. Eliminar el historial completo: diálogo de confirmación que explique la consecuencia.
- Deshabilitado: 38 % de opacidad y una línea que explique por qué.

### Navegación

- Barra inferior de 4 destinos (recomendado) o 5: **Inicio, Intenciones, Espacios, Historial** (+ Apps si no se mueve).
- Recomendación: **mover "Apps observadas" a Ajustes → Detección.** Es configuración que se toca poco, no un destino diario.
- Fondo `superficie`, alto 72 dp. Indicador píldora 56 × 32 dp en `primarioSuave`. Icono seleccionado relleno. Etiqueta siempre visible, en color `texto` (no violeta).
- Barra superior: wordmark a la izquierda, Ajustes a la derecha (48 dp). En Inicio es transparente sobre el Claro; en las demás, `fondo`.

### Campos de texto

Relleno `superficie`, radio 16 dp, contorno 1 dp `contorno`; en foco, 2 dp `primario`. Contador a la derecha en `nota`. Mensajes de error junto al campo, con icono y texto.

### Chips

- Estado ("Detección activa"): punto + texto. Nunca solo un punto de color.
- Intención vinculada: icono de brote en `intencion` + texto.

### Otros

- Snackbar: `superficieElevada`, sobre la barra de navegación.
- Switch en lugar de casilla para activar/desactivar algo.
- Diálogo: radio 28 dp, título 20 sp, acciones alineadas a la derecha.

---

## 7. Iconografía

- Estilo: contorno redondeado, 24 dp, trazo de 1,75 a 2 dp, puntas redondeadas. Basarse en Material Symbols Rounded (peso 400) pero **importar solo los iconos usados como vector drawables** (no incluir `material-icons-extended` completo).
- Seleccionado = versión rellena. No seleccionado = contorno.
- Siempre con etiqueta de texto en navegación. Iconos decorativos con `contentDescription = null`.
- No usar emojis como iconos. No usar corazón.

**Iconos propios** (dibujar o adaptar; si falta tiempo, usar estándar):

| Concepto | Glifo |
|---|---|
| Intención | Brote (dos hojas sobre un tallo corto) |
| Espacio | Etiqueta NFC: punto con 2 arcos concéntricos |
| Llegada | Anillo con un punto en el centro |
| Invitación | Hoja sencilla |
| Detección activa / detenida | Ojo abierto en reposo / ojo con pausa. Redactar con cuidado: es "atención", no "vigilancia" |

**Motivo gráfico recurrente:** las crestas del Claro (tres ondas suaves). Se usa en el estado vacío, el splash y el ícono adaptativo, siempre con los mismos trazos.

---

## 8. Pantallas

### 8.1 Inicio

Orden de prioridad (de arriba abajo):

1. El Claro (ilustración).
2. La intención activa.
3. El estado de la detección.
4. Pendientes (solo si existen).

```
┌────────────────────────────────┐
│ FUGA                        ⚙  │  barra transparente
│  ░░░░ cielo + disco de luz ░░░ │
│  ▁▂▃▂▁ crestas en 3 capas ▁▂▃▂ │  El Claro: 220 dp, sangra a los bordes
│                                │
│  Quiero volver a leer          │  intencionDisplay (Fraunces 30)
│  🌱 Mesa de lectura            │  chip: icono brote + espacio
│                                │
│  ● Detección activa            │  chip de estado
│                                │
│  Terminar la configuración  2/4│  fila terciaria (solo si faltan pasos)
└────────────────────────────────┘
```

**El Claro**

- Se dibuja con `Canvas` (sin imágenes). Cielo en degradado vertical de `fondo` a `primarioSuave` (50 %). Tres crestas: lejana (`primario` 14 %), media (`primario` 26 %), cercana (`superficie`).
- Un disco de luz (degradado radial de `primario`) que se mueve según la hora local entre las 6 h y las 18 h; fuera de ese rango queda en el horizonte.
- Detección activa: luz al 35 %. Detenida: al 10 %, con la transición de 400 ms. Eso es lo único que se anima en Inicio.
- Es decorativo para TalkBack; el estado se comunica por texto (ver sección 13).

**Reglas**

- El estado de la detección es un chip, no una tarjeta. Si está detenida: chip "Detección detenida" + botón primario "Iniciar la detección". Sin colores de alarma (ni rojo ni naranja).
- "Continuar la configuración": una fila terciaria con "2 de 4", que desaparece al completar. No ocupa una tarjeta.
- Batería: solo aparece (una línea + acción terciaria) cuando Android detuvo la detección. Si no, vive en Ajustes.
- Si hay varias intenciones, Inicio muestra una: la fijada por la persona o, si no hay, la más reciente. Las demás aparecen como filas en `intencionMedia`.
- Sin saludo ("Hola", "Bienvenido de nuevo") y sin etiqueta sobre la intención.
- Rato: sin rato activo y con una intención, botón secundario "Empezar un rato". Con un rato activo, la línea "En Mesa de lectura desde las 6:24 p. m. · 42 min" va bajo la intención y la acción primaria pasa a "Terminar el rato" (ver `rato-spec.md`).
- Debe caber en una pantalla de 360 × 800 dp a escala de fuente 1,0.

### 8.2 Invitaciones

La invitación es un aviso, no una barrera.

- **Entrega:** notificación con canal de importancia baja por defecto (sin sonido). La persona puede subirla. Sin superposición sobre otras apps, sin pantalla completa que bloquee.
- **Notificación:** título = intención en palabras de la persona; texto = "Llevas 25 min en Instagram."; acción = "Seguir un rato".
- **Pantalla al tocar:**

```
┌────────────────────────────────┐
│     (Claro pequeño, 140 dp)    │  luz encendida
│                                │
│  Llevas 25 min en Instagram.   │  cuerpoSuave
│                                │
│  Quiero volver a leer          │  intencionDisplay
│  Mesa de lectura               │
│                                │
│  [      Voy a ello       ]     │  primaria 56 dp
│  [   Seguir un rato      ]     │  secundaria 56 dp (misma altura)
└────────────────────────────────┘
```

- Ambas opciones tienen el mismo tamaño y dignidad. Sin cuenta regresiva, sin culpa en el texto, sin ocultar "Seguir un rato".
- Si no hay espacio vinculado, se omite esa línea.
- Cada invitación se registra en el historial sin juicio de valor.

### 8.3 Llegadas

Se activa al acercar el teléfono a una etiqueta NFC registrada.

```
┌────────────────────────────────┐
│          ◯  (anillo)           │  animación única de 900 ms
│                                │
│  Llegaste a Mesa de lectura    │  tituloSeccion
│  Quiero volver a leer          │  intencionDisplay
│  Registrado en este teléfono   │  nota + icono de candado
│                                │
│  [   Empezar un rato   ]       │  primaria
│  [ Solo registrar la llegada ] │  secundaria
└────────────────────────────────┘
```

- Un anillo se expande una vez desde el centro y se asienta (900 ms). Vibración breve de confirmación.
- No se cierra solo: la persona elige "Empezar un rato" o "Solo registrar la llegada". El detalle del rato (cronómetro, cierre, notificación) está en `rato-spec.md`.
- Etiqueta desconocida: "Esta etiqueta aún no es un espacio" + primaria "Registrar como espacio" + terciaria "Ahora no".
- Sin confeti, sin insignias, sin contador de llegadas.

### 8.4 Historial

Registro neutro. Responde "¿qué pasó?", no "¿cómo voy?".

```
Historial
Solo en este teléfono 🔒                    ⋮ (eliminar historial)

Hoy
 ●─ 6:24 p. m.  Llegada · Mesa de lectura
 │
 ○─ 2:25 p. m.  Invitación · Instagram
 │
Ayer
 ●─ 9:10 a. m.  Llegada · Mesa de lectura  ×3
```

- Agrupar por día con encabezados "Hoy", "Ayer" y fecha completa.
- Una línea vertical de 2 dp (`contorno`) conecta los nodos. Nodo relleno = llegada; nodo con anillo = invitación.
- Colapsar entradas del mismo tipo y espacio dentro de 30 minutos en una sola con "×N".
- Sin totales, sin rachas, sin gráficas, sin colores de juicio.
- "Eliminar el historial" va en el menú de overflow, con diálogo de confirmación.
- La hora va en `textoSuave`; el evento en `cuerpo`.
- Los ratos muestran su duración ("Llegada · Mesa de lectura · 42 min") y no se colapsan con "×N" (ver `rato-spec.md`).

### 8.5 Intenciones

- Campo de texto con contador `0/80`; botón primario "Guardar intención".
- Las intenciones guardadas son filas en `intencionMedia` (Fraunces), con icono de brote en `intencion` y overflow "Archivar / Eliminar". Quitar los botones grandes por tarjeta.
- Encabezado "1 de 5 activas".
- Pincelada de productividad (opcional): "¿Cuándo?" para asociar una hora del día a la intención.

### 8.6 Espacios

- Aviso de NFC apagado: una superficie base con explicación breve y botón secundario "Abrir ajustes de NFC". Desaparece cuando el NFC está encendido.
- Cada espacio es una fila: nombre (Fraunces si lo nombró la persona), chip de intención, overflow "Renombrar / Cambiar intención / Eliminar".
- Sin intención: "Sin intención" + acción terciaria "Vincular una intención".

### 8.7 Apps observadas

- Dos secciones: "Observadas" (arriba, cada fila con su umbral editable, p. ej. "Después de 20 min") y "Otras apps" (abajo, con búsqueda).
- Switch en lugar de casilla; la fila completa es tocable.
- Ocultar apps del sistema por defecto, con opción para mostrarlas.
- Iconos de las apps tal cual, a 40 dp.

### 8.8 Ajustes

- Tema: control segmentado **Sistema / Claro / Oscuro**.
- Paisaje: fila de muestras circulares de 48 dp con nombre; la seleccionada lleva icono de verificación.
- Colores del sistema (Android 12+): switch, desactivado por defecto.
- Detección: apps observadas, batería, notificaciones.
- Privacidad: borrar datos, explicación de que todo es local.
- Idioma: el del sistema (idioma por app de Android).

### 8.9 Primer arranque

Es la primera impresión y el primer fotograma del video de demo. El Claro ocupa casi toda la pantalla, con la luz encendida, y debajo un título corto, p. ej. "Un lugar para volver". Pasos mínimos: escribir una intención, elegir apps, (opcional) registrar un espacio. Cada paso tiene una acción primaria y una opción de saltar.

---

## 9. Estados vacíos

Cada estado vacío tiene: glifo de crestas de 96 dp (`primario` al 40 %), un título, una frase y, si hace falta, una sola acción. Es una invitación a actuar, no una disculpa.

| Estado | Español | English |
|---|---|---|
| Inicio sin intención | **Empieza con una intención** · Unas pocas palabras sobre aquello a lo que quieres volver. · [Escribir mi intención] | **Start with an intention** · A few words about what you'd like to come back to. · [Write my intention] |
| Intenciones vacías | **¿A qué te gustaría volver?** · Escríbelo con tus palabras. Se queda en este teléfono. · (foco en el campo) | **What would you like to come back to?** · Write it in your own words. It stays on this phone. · (focus on the field) |
| Espacios vacíos | **Un lugar para volver** · Pega una etiqueta NFC en tu escritorio o sillón y FUGA anotará cuándo llegas. · [Registrar un espacio] | **A place to come back to** · Stick an NFC tag on your desk or armchair and FUGA will note when you arrive. · [Register a space] |
| NFC apagado | **El NFC está apagado** · Enciéndelo para registrar un espacio. · [Abrir ajustes de NFC] | **NFC is off** · Turn it on to register a space. · [Open NFC settings] |
| Sin NFC en el teléfono | **Este teléfono no tiene NFC** · FUGA funciona igual; las invitaciones siguen activas. | **This phone has no NFC** · FUGA still works; invitations stay on. |
| Sin apps observadas | **Elige a qué apps presta atención FUGA** · Cada una tiene su propio umbral. · [Elegir apps] | **Choose which apps FUGA watches** · Each one has its own threshold. · [Choose apps] |
| Historial vacío | **Aún no hay nada** · Tus invitaciones y llegadas aparecerán aquí, solo en este teléfono. | **Nothing yet** · Your invitations and arrivals will appear here, only on this phone. |
| Detección detenida | **La detección está detenida** · FUGA no está atenta a tus apps ahora. · [Iniciar la detección] | **Detection is stopped** · FUGA isn't watching your apps right now. · [Start detection] |

---

## 10. Movimiento y háptica

**Regla:** el movimiento solo existe cuando ayuda a entender qué cambió. Nada se anima "para que se vea vivo".

| Momento | Movimiento | Duración |
|---|---|---|
| Llegada registrada | Anillo que se expande una vez y se asienta + vibración breve | 900 ms |
| Detección activa ↔ detenida | Fundido de la luz del Claro | 400 ms |
| Entrada de la Invitación | Fundido de opacidad | 300 ms |
| Cambio de pestaña | Fundido cruzado | 240 ms |
| Abrir/cerrar hoja o diálogo | Deslizamiento estándar | 240 ms |
| Pulsar un botón | Ondulación (ripple) estándar | 120 ms |

- Curva: desaceleración suave (`FastOutSlowInEasing` o equivalente). **Sin rebote, sin sobreimpulso, sin resortes.**
- **Prohibido:** entrada con deslizamiento hacia arriba en cada tarjeta, animaciones al hacer scroll, partículas, confeti, pulsos permanentes, parpadeos, contadores que suben.
- **Movimiento reducido:** si `Settings.Global.ANIMATOR_DURATION_SCALE == 0`, todas las animaciones se reducen a 0 ms; el estado se comunica igual (la luz cambia sin transición, el anillo aparece ya asentado).
- Háptica: solo en la confirmación de llegada. Si hay API 30 o superior, usar la constante de confirmación; si no, un tick corto.

---

## 11. Modo claro, oscuro y sistema

- Tres opciones en Ajustes: **Sistema** (predeterminado), **Claro**, **Oscuro**. Se guardan en DataStore.
- Ambos temas están definidos para todos los roles y todos los paisajes (sección 3). Nunca derivar uno invirtiendo el otro.
- El Claro (ilustración) se adapta con los colores del tema; sin imágenes distintas por modo.
- Probar cada pantalla en los dos modos y en los dos idiomas antes de dar algo por terminado.
- Sin parpadeo al cambiar de tema: aplicar antes del primer fotograma.

---

## 12. Idiomas (inglés y español) y voz

### Vocabulario único

| Dominio | Español | English |
|---|---|---|
| Intention | Intención | Intention |
| Space | Espacio | Space |
| Invitation | Invitación | Invitation |
| Arrival | Llegada (reemplaza "Visita") | Arrival |
| Observed apps | Apps observadas | Watched apps |
| History | Historial | History |
| Detection | Detección | Detection |
| Session | Rato | Session |

### Reglas de texto

- **Sentence case** en todo: "Guardar intención", "Eliminar el historial". El español no capitaliza sustantivos comunes a mitad de frase.
- Verbos claros en botones, y el mismo verbo en el flujo completo: "Guardar intención" → "Intención guardada".
- Voz: tranquila, en segunda persona, sin sermón, sin exclamaciones, sin emojis.
- Palabras que **no** se usan: bloquear, restringir, límite, tiempo de pantalla, racha, logro, puntos, adicción, debes, castigo, fallaste.
- Palabras que sí: invitación, intención, espacio, llegada, volver, cerca, a tu ritmo.
- Los errores explican qué pasó y qué hacer, sin disculpas ni tono de alarma.
- Toda cadena en `strings.xml` (`values/` y `values-es/`), con plurales y marcadores de posición. **Nunca concatenar cadenas** ni poner texto en imágenes.
- El español ocupa de 20 % a 30 % más que el inglés: los botones pueden pasar a dos líneas; ningún texto se corta con puntos suspensivos si es la intención de la persona.
- Fechas y horas con el formato de la configuración regional del dispositivo.

### Reflexión semanal (opcional, post-demo)

Una sola frase, descriptiva y opcional, en la que la persona reconoce sus hábitos sin que la app los juzgue: "Esta semana llegaste 4 veces a Mesa de lectura." No hay gráficas, comparaciones ni semáforos. Debe poder desactivarse y vive solo en el teléfono.

---

## 13. Accesibilidad

- **Touch targets de al menos 48 × 48 dp** en todo lo interactivo. Si el icono es más pequeño, ampliar el área táctil con `minimumInteractiveComponentSize()` o padding.
- **Fuente grande:** todo el texto en `sp`. Probar a escala 1,0, 1,3 y 2,0. Sin alturas fijas en contenedores con texto: usar `heightIn(min = …)`. Las pantallas deben poder hacer scroll. Sin `maxLines` sobre las intenciones.
- **TalkBack:**
  - Títulos de pantalla y de sección con `semantics { heading() }`.
  - El Claro es decorativo (`clearAndSetSemantics {}`); el estado se lee en el chip: "Detección activa".
  - Cuando cambia el estado de la detección o se registra una llegada, anunciarlo con `liveRegion`.
  - Las filas son un solo elemento enfocable; sus acciones (renombrar, eliminar) se exponen como `customActions`, no como botones diminutos.
  - Los switches con rol `Switch`, y la fila entera alternable.
  - Orden de foco = orden visual. Iconos con descripción solo si no hay texto al lado.
- **Contraste:** 4,5:1 para texto, 3:1 para componentes y bordes, en todos los paisajes y en ambos modos.
- **No depender del color:** estado = texto + icono + color.
- **Movimiento reducido** respetado (sección 10).
- **Sin límite de tiempo:** nada se cierra solo; la persona controla cuándo avanzar.
- Probar con Accessibility Scanner y recorrer todo con TalkBack al menos una vez antes de la entrega.

---

## 14. Prevención de diseños genéricos ("AI slop")

### Prohibido

- Degradados morados, neón, glassmorphism, brillos, sombras suaves idénticas bajo todo.
- Una pila de más de tres tarjetas idénticas en una pantalla.
- Un mismo radio de esquina para todos los elementos.
- Iconos de emoji, corazones, hojas de clipart, lotos, siluetas meditando, ilustraciones de stock.
- Etiquetas en mayúsculas encima de cada encabezado; puntos medios entre metadatos ("A · B · C"); flechas "→" añadidas a cada botón.
- Saludos y mensajes de refuerzo: "¡Bienvenido de nuevo! 👋", "¡Buen trabajo!".
- Fondo crema con serif de alto contraste y acento terracota; fondo casi negro con un único acento ácido.
- Texto de relleno ("Lorem ipsum"), nombres de ejemplo genéricos ("Usuario 1"), datos de ejemplo falsos en capturas.
- Cualquier numeración "01 / 02 / 03" donde el contenido no sea una secuencia real.

### Pruebas antes de dar una pantalla por terminada

1. **Prueba del logo tapado:** tapar el wordmark. ¿Se reconoce como FUGA por el Claro, el serif de la intención y el color? Si no, falta identidad.
2. **Prueba de un solo énfasis:** ¿hay un único elemento que destaque? Si hay tres, quitar dos.
3. **Prueba del botón:** ¿hay exactamente una acción primaria?
4. **Prueba del filtro de ruido:** ¿cada texto, icono y borde cumple una función? Si no, quitarlo.
5. **Prueba de coherencia:** ¿los nombres, verbos y mayúsculas coinciden con la sección 12?
6. **Prueba de sensación:** ¿se parece a un bloqueador, a un dashboard, a una app de tareas, a un juego? Si sí, rediseñar.

---

## 15. Tokens en Compose (punto de partida)

Usar un objeto de tema propio con `CompositionLocal` para los roles personalizados (intención, primarioSuave), y mapear lo posible a `MaterialTheme.colorScheme` para que los componentes estándar hereden los colores.

```kotlin
// Color.kt
@Immutable
data class FugaColors(
    val fondo: Color, val superficie: Color, val superficieElevada: Color,
    val contorno: Color, val texto: Color, val textoSuave: Color,
    val primario: Color, val sobrePrimario: Color,
    val primarioSuave: Color, val sobrePrimarioSuave: Color,
    val intencion: Color, val intencionContenedor: Color,
    val sobreIntencionContenedor: Color, val error: Color,
)

val BosqueOscuro = FugaColors(
    fondo = Color(0xFF0E1B20), superficie = Color(0xFF15262C),
    superficieElevada = Color(0xFF1D323A), contorno = Color(0xFF2F4851),
    texto = Color(0xFFE6EEEA), textoSuave = Color(0xFFA3B5B1),
    primario = Color(0xFF8ED1AA), sobrePrimario = Color(0xFF0B1A14),
    primarioSuave = Color(0xFF1F4A3B), sobrePrimarioSuave = Color(0xFFCDEFDC),
    intencion = Color(0xFFBBA9F0), intencionContenedor = Color(0xFF2E2750),
    sobreIntencionContenedor = Color(0xFFE4DEFA), error = Color(0xFFF2A38F),
)
// BosqueClaro, MarOscuro, MarClaro, ... siguen la tabla de la sección 3.

val LocalFugaColors = staticCompositionLocalOf<FugaColors> { error("Sin FugaTheme") }

object FugaTheme {
    val colors: FugaColors @Composable get() = LocalFugaColors.current
}
```

```kotlin
// Shape.kt
val FugaShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),  // chips
    small = RoundedCornerShape(16.dp),       // campos
    medium = RoundedCornerShape(20.dp),      // superficie base
    large = RoundedCornerShape(28.dp),       // intención, diálogos, hojas
)
```

```kotlin
// Boceto del Claro (ajustar visualmente; ridge() = extensión que dibuja una cresta suave)
@Composable
fun Claro(activo: Boolean, hora: Float, modifier: Modifier = Modifier) {
    val c = FugaTheme.colors
    val reducir = rememberReducirMovimiento()
    val brillo by animateFloatAsState(
        targetValue = if (activo) 0.35f else 0.10f,
        animationSpec = tween(if (reducir) 0 else 400),
        label = "brillo",
    )
    Canvas(modifier.fillMaxWidth().height(220.dp).clearAndSetSemantics { }) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(c.fondo, c.primarioSuave.copy(alpha = 0.5f))))
        val t = ((hora - 6f) / 12f).coerceIn(0f, 1f)
        val centro = Offset(w * (0.15f + 0.7f * t), h * (0.55f - 0.30f * sin(PI.toFloat() * t)))
        val radio = 90.dp.toPx()
        drawCircle(
            Brush.radialGradient(listOf(c.primario.copy(alpha = brillo), Color.Transparent), centro, radio),
            radio, centro,
        )
        ridge(base = h * 0.62f, amp = h * 0.10f, semilla = 1, color = c.primario.copy(alpha = 0.14f))
        ridge(base = h * 0.74f, amp = h * 0.12f, semilla = 2, color = c.primario.copy(alpha = 0.26f))
        ridge(base = h * 0.88f, amp = h * 0.10f, semilla = 3, color = c.superficie)
    }
}

@Composable
fun rememberReducirMovimiento(): Boolean {
    val ctx = LocalContext.current
    return remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
```

---

## 16. Orden de implementación (7 días)

| Días | Prioridad | Entregable |
|---|---|---|
| 1–2 | **P0: la base** | Tema (colores Bosque claro/oscuro, tipografías empaquetadas, formas), botones y barra de navegación corregidos, texto en sentence case y vocabulario unificado, **Inicio con el Claro y la intención** |
| 3–4 | **P1: los momentos** | Llegada (anillo + vibración), pantalla de Invitación, Historial con línea de recorrido y colapso, estados vacíos |
| 5 | **P2: personalización y filas** | Paisajes (mínimo Mar), tema Sistema/Claro/Oscuro en Ajustes, filas con overflow en Intenciones, Espacios y Apps |
| 6 | **P3: calidad** | Pruebas a escala de fuente 2,0 y con TalkBack, revisión de contraste, movimiento reducido |
| 7 | **Entrega** | Splash con el motivo de crestas, ícono adaptativo, capturas y video de demo |

**Línea de corte si falta tiempo:** conservar P0 y P1 completos (el Claro y el momento de llegada son lo que más se verá en el video). Recortar en este orden: iconos propios, paisajes extra (Páramo y Atardecer), reflexión semanal, mover Apps a Ajustes.

### Lista de aceptación

- [ ] Inicio abre con la intención y el Claro; el estado es un chip.
- [ ] Una sola acción primaria por pantalla.
- [ ] Ningún estado se comunica solo por color.
- [ ] Todo el texto en sentence case y con el vocabulario de la sección 12.
- [ ] Probado en claro, oscuro, español, inglés, fuente 2,0 y TalkBack.
- [ ] Todo interactivo mide al menos 48 dp.
- [ ] Sin INTERNET: ninguna fuente ni recurso externo.
- [ ] Pasa las seis pruebas de la sección 14.
- [ ] Las capturas del video de demo usan datos reales y nombres de ejemplo creíbles.
