# FUGA — Dirección visual

Documento de reglas obligatorias para cualquier agente o persona que toque la interfaz.
Si algo no está aquí, no se inventa: se pregunta o se aplica el principio más cercano. No se añaden colores, fuentes, iconos ni animaciones fuera de lo definido.

> **Estado:** dirección visual oficial de FUGA, aprobada por el propietario entre el 22 y el 28 de noviembre de 2026 como objetivo de implementación, sujeta a las decisiones del propietario que siguen abiertas y que están listadas en `docs/visual-direction-review.md` (sección 6) y en la sección 17 de este documento.
>
> **Qué manda sobre qué.** Los requisitos y decisiones de `.kiro/specs/fuga-mvp/` siguen vigentes hasta que el propietario apruebe cada enmienda. Mientras tanto, este documento no cambia: el contrato de la Invitación (requisito 7), la lista cerrada de permisos (13.3), la paleta aprobada D25 (17.8 a 17.10) ni las decisiones abiertas D2, D10, D12 y D17. Donde este documento choca con ellos, está marcado con **[APROBACIÓN PENDIENTE]** o con la regla que gana.
>
> **Las ideas ya no son opcionales.** Lo que antes decía "si falta tiempo", "opcional" o "post-demo" es ahora un objetivo de implementación con una fase (P0, P1 o P2, sección 16). El orden de recorte si falta tiempo está en la sección 16.
>
> **Validación:** esta dirección se revisó en papel y por cálculo (contraste). No se verificó nada en el teléfono.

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

**Pincelada permitida de productividad:** una reflexión semanal en una frase (objetivo P2, sección 12; necesita aprobación y su propio identificador de decisión). Nunca rachas, puntos, metas con porcentaje ni comparaciones. "Planear una intención con un momento del día" se retiró: choca con la regla de producto "sin fechas" y exige un campo nuevo en la base de datos.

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
| Historial: cinco filas idénticas "Visita / Mesa de lectura" | Agrupar por día y línea de recorrido (sección 8.4). Colapsar repetidas con "×N" no está aprobado: cada registro es una entrada |
| Párrafos de 2 a 3 líneas bajo cada título | Una línea como máximo; el resto va al estado vacío |
| Mayúsculas inconsistentes: "Eliminar el Historial", "Guardar Intención" | Sentence case en todo el texto (sección 12) |
| "Visita" / "Visit" en la interfaz, "Llegada" / "Arrival" en el producto | Un solo vocabulario: Llegada en español y Arrival en inglés (sección 12) |
| Corazón relleno para Intenciones | Icono propio (brote); el corazón evoca "me gusta" y redes sociales |
| Azul claro + violeta sin criterio (nav azul, etiqueta violeta) | Paleta con roles fijos (sección 3) |

---

## 3. Paleta oficial

> **[APROBACIÓN PENDIENTE] Reemplazo de D25.** Esta paleta (Bosque) sustituye a la paleta aprobada D25 (azul `#1773CF`, morado `#9333EA`, verde `#10B981`, `#0F172A`, `#F8FAFC`, `#1E293B`, `#312E81`, con las variantes `#047857`, `#60A5FA` y `#C084FC`) que los requisitos 17.8 a 17.10 declaran cerrada. Hasta que el propietario apruebe el reemplazo, el código mantiene D25. Al aprobarlo hay que enmendar los requisitos 17.8 a 17.10, la decisión D25, las tareas 12.4 y 12.5, `ContrastTest` y las pruebas de tema. Pregunta abierta: el color de acción es el verde de Bosque (recomendado) o el azul D25.

### 3.1 Roles de color

| Rol | Uso |
|---|---|
| `fondo` | Fondo de pantalla |
| `superficie` | Superficie base tonal |
| `superficieElevada` | Diálogos, hojas inferiores, snackbar |
| `contorno` | Divisores y la línea de recorrido del Historial (decorativos). **PROPUESTO:** el borde de 1 dp de los campos usa `contornoCampo` (ver 3.4) |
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

El usuario elige un "paisaje" en Ajustes. Cambian `fondo`, `superficie`, `primario` y `primarioSuave`; el violeta de intención no cambia. **[APROBACIÓN PENDIENTE]** Los paisajes son una tercera opción de apariencia y exigen enmendar el requisito 17.9 (hoy solo Tema e Idioma); no hay selector libre de color.

**Roles sin especificar (a resolver antes de implementar Páramo y Atardecer).** La versión original decía que los demás roles "se derivan de Bosque ajustando solo el tono". Eso no se puede calcular. Regla: cada paisaje define sus 14 roles completos en una tabla, igual que Bosque. El cálculo de `docs/visual-direction-review.md` (sección 4) usó los valores de Bosque sin cambios para los roles no listados; todos los pares de texto pasan así. Si se cambia el tono de otro rol, se recalcula el contraste antes de usarlo.

| Paisaje | Oscuro: fondo / superficie / primario / primarioSuave | Claro: fondo / superficie / primario / primarioSuave |
|---|---|---|
| **Bosque** (predeterminado) | `#0E1B20` / `#15262C` / `#8ED1AA` / `#1F4A3B` | `#F2F6F3` / `#E7EEE9` / `#2B6A53` / `#CFE8DA` |
| **Mar** | `#0C1B25` / `#142A36` / `#84C9E0` / `#1B4658` | `#F1F6F8` / `#E5EEF2` / `#2A6477` / `#CBE6EF` |
| **Páramo** | `#141A17` / `#1D2621` / `#C2D28F` / `#3A4524` | `#F4F5EE` / `#E9ECDF` / `#55631F` / `#DDE6BE` |
| **Atardecer** | `#1B1618` / `#261E22` / `#F0B98A` / `#4A3322` | `#F7F2EF` / `#EFE6E1` / `#8A4B1F` / `#F3DCC9` |

**Fases:** Bosque es el tema base (P0). Mar es el primer paisaje alternativo (P1). Páramo y Atardecer son objetivos de P2, con los 14 roles definidos; si falta tiempo se recortan primero (sección 16). Cambio en vivo, sin relanzar, como el tema; la elección se guarda en DataStore con una clave propia.

**Colores dinámicos de Android 12+ (Material You): NO se construyen** salvo que el propietario lo pida. Contradicen "una sola paleta" (17.8 a 17.10), cambian la identidad y quitan la garantía de contraste calculada. Si el propietario los aprueba, serían un interruptor desactivado por defecto en Ajustes.

### 3.4 Uso moderado del color

- 90 % del área son `fondo`, `superficie` y texto.
- `primario` aparece en: la acción principal de la pantalla, el elemento seleccionado, el estado activo y el Claro. Nada más.
- `intencion` aparece solo en contenido ligado a una intención.
- Sin degradados decorativos. Única excepción: el cielo del Claro.
- Sin rojo salvo `error` en una confirmación destructiva.
- El color nunca es el único portador de significado: siempre acompaña a texto o icono.
- Contraste objetivo: 4,5:1 en texto y 3:1 en componentes y bordes (requisito 14.3).
- **Resultado del cálculo WCAG 2.x** (`docs/visual-direction-review.md`, sección 4; es un cálculo, no una medición en pantalla): en los cuatro paisajes, claro y oscuro, todos los pares de texto pasan (mínimo 4,93:1). Fallan dos usos de borde e indicador:
  - **PROPUESTO (pendiente de aprobación):** el borde de 1 dp de los campos de texto (`contorno` da entre 1,37:1 y 1,84:1, necesita 3:1). Se añade el rol `contornoCampo`, que es `contorno` con solo la luminosidad cambiada: `#6C8C7D` en claro y `#4D7685` en oscuro, válidos para los cuatro paisajes. `contorno` queda para divisores y la línea del Historial.
  - **PROPUESTO (pendiente de aprobación):** el indicador de la barra de navegación (`primarioSuave` sobre `superficie`, entre 1,07:1 y 1,56:1) es decorativo. El estado seleccionado lo lleva el icono relleno, el icono en `primario` (4,93:1 o más sobre `primarioSuave`) y la etiqueta. Hay que decidir si la prueba actual de 3:1 del indicador se sustituye por la de icono más etiqueta.
- Validar con una herramienta de contraste y Accessibility Scanner antes de entregar. Las crestas y el disco de luz del Claro son decorativos y no llevan información.

---

## 4. Tipografía

**Dos familias con funciones distintas. Ambas con licencia abierta (OFL) y empaquetadas en `res/font`** (no usar fuentes descargables: no hay INTERNET).

| Familia | Función | Regla |
|---|---|---|
| **Figtree** | Voz de la app: títulos, botones, etiquetas, cuerpo | Pesos 400, 500 y 600 |
| **Fraunces** | Voz de la persona: SOLO sus intenciones y el nombre de un espacio que ella nombró | Peso 400, ejes SOFT al máximo y WONK en 0 |

La regla es la que da identidad: **lo que escribió la persona se ve en serif; lo que dice la app, en sans.** Así su intención destaca sin color ni decoración.

**Licencias verificadas (solo lectura, repositorio oficial de Google Fonts):** Figtree y Fraunces son SIL Open Font License 1.1 (`OFL.txt` en `ofl/figtree` y `ofl/fraunces`); ninguna declara un nombre reservado. Cada copia debe llevar el aviso de derechos y el texto de la licencia. Tamaños oficiales de los archivos variables: Figtree 62 712 bytes, Fraunces 360 440 bytes.

**Recomendación (pendiente de aprobación):** Figtree variable (eje de peso, 400, 500 y 600) y Fraunces como **una instancia estática** (peso 400, SOFT 100, WONK 0, un solo `opsz`, recortada a Latín), generada una vez con una herramienta de fuentes fuera del proyecto. Con ello no se depende de que Compose aplique ejes personalizados en el teléfono. Si se usa Fraunces variable, los ejes `SOFT` y `WONK` se verifican en el Motorola antes de darlos por buenos. Cobertura del español (ñ, tildes, ü, ¿ y ¡): según los metadatos incluyen los subconjuntos latin y latin-ext, pero no se comprobó glifo por glifo; se comprueba al preparar las fuentes. Las fuentes van en `res/font`, nunca descargables, y no se añade ninguna dependencia.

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

**Migración desde el primer pase visual** (hoy hay cuatro roles `SurfaceRole`: Neutral, State, Intention y Setup): Neutral pasa a superficie base, Intention a superficie de intención, State pasa a ser un chip (no una tarjeta) y Setup pierde su borde de color primario (los bordes son solo para campos) y queda como superficie base con icono y texto.

---

## 6. Componentes

### Acciones

| Tipo | Aspecto | Regla |
|---|---|---|
| **Primaria** | Relleno `primario`, texto `sobrePrimario`, 56 dp, píldora | Una por pantalla o estado. Si hay dos candidatas, solo una es primaria |
| **Secundaria** | Relleno `primarioSuave`, texto `sobrePrimarioSuave`, 56 dp | Sin contorno blanco. **Excepción aprobada por el propietario en el primer pase visual:** "Detener la detección" se queda con contorno (acción secundaria) y mientras la detección está activa no hay ningún botón relleno en Inicio |
| **Terciaria** | Solo texto `primario`, alto mínimo 48 dp | Para acciones de bajo peso |
| **Destructiva** | Texto `error`, solo dentro del menú de overflow y del diálogo de confirmación | Nunca como botón suelto en la tarjeta |

- Archivar o eliminar un elemento individual: ejecutar y ofrecer "Deshacer" en un snackbar. Eliminar el historial completo: diálogo de confirmación que explique la consecuencia.
- Deshabilitado: 38 % de opacidad y una línea que explique por qué.

### Navegación

- **Hoy:** barra inferior de 5 destinos (Inicio, Intenciones, Apps observadas, Espacios, Historial) y Ajustes en la barra superior (`Destination.kt`). **Esto se mantiene hasta nueva orden.**
- **En evaluación (P1, no se aplica todavía):** pasar a 4 destinos (Inicio, Intenciones, Espacios, Historial) y mover "Apps observadas" a Ajustes → Detección. No se aplica hasta demostrar que no daña la configuración inicial, la demo ni la accesibilidad. Camino seguro: primero añadir la entrada en Ajustes y conservar la ruta `observed_apps` y la acción del aviso de Inicio; validar; solo después quitar el destino de la barra. Recomendación: no antes de la entrega del 4 de diciembre (`docs/visual-direction-review.md`, sección 7, punto 10).
- Fondo `superficie`, alto 72 dp. Indicador píldora 56 × 32 dp en `primarioSuave` (decorativo; ver 3.4). Icono seleccionado relleno. Etiqueta siempre visible, en color `texto` (no violeta).
- Barra superior: wordmark a la izquierda, Ajustes a la derecha (48 dp). En Inicio es transparente sobre el Claro; en las demás, `fondo`.

### Campos de texto

Relleno `superficie`, radio 16 dp, contorno 1 dp `contornoCampo` (PROPUESTO, ver 3.4; con `contorno` no llega a 3:1); en foco, 2 dp `primario`. Contador a la derecha en `nota`. Mensajes de error junto al campo, con icono y texto.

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

**Iconos propios** (objetivo de implementación; el icono estándar de `material-icons-core` queda como respaldo cuando uno propio no esté listo). Se dibujan como `ImageVector` o vector drawable. Un icono lleva `contentDescription = null` si hay texto al lado: el significado siempre está en el texto.

| Concepto | Glifo | Fase |
|---|---|---|
| Intención | Brote (dos hojas sobre un tallo corto) | P0 |
| Crestas (motivo y estados vacíos) | Tres ondas suaves | P0 |
| Espacio | Etiqueta NFC: punto con 2 arcos concéntricos | P1 |
| Llegada | Anillo con un punto en el centro | P1 |
| Detección activa / detenida | Disco de luz lleno (activa) / disco de luz tenue con contorno (detenida), igual que la luz del Claro. **No un ojo:** el ojo evoca vigilancia y contradice el producto y `docs/visual-direction.md` | P1 |
| Invitación | Hoja sencilla se parece demasiado al brote de Intención: mientras no haya un glifo distinto, icono estándar de notificación | P2 |

- **Candado:** no se usa. Sugiere seguridad o cifrado que FUGA no promete (NFC no es un mecanismo de seguridad, R9.11; el cifrado es STRETCH). Para "solo en este teléfono" se usa un icono de teléfono y el texto.
- **Corazón:** no se usa (ya se retiró de Intenciones).
- Dependencia actual: `material-icons-core`, no `material-icons-extended`. No se añade ninguna.

**Motivo gráfico recurrente:** las crestas del Claro (tres ondas suaves). Se usa en el estado vacío y, cuando el propietario apruebe un logo, en el splash y el ícono adaptativo, siempre con los mismos trazos. **El logo no está aprobado**: el archivo de concepto de `assets/brand/` no se usa y no se crea ningún ícono adaptativo ni splash propio hasta que haya una versión aprobada (un splash propio, además, necesitaría la dependencia `core-splashscreen`).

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
- Un disco de luz (degradado radial de `primario`) que se mueve según la hora local (reloj inyectado) entre las 6 h y las 18 h; fuera de ese rango queda en el horizonte. La posición se calcula al mostrar la pantalla y como máximo una vez cada 15 minutos mientras está visible; nunca hay una animación continua.
- Detección activa: luz al 35 %. Detenida: al 10 %, con la transición de 400 ms. Eso es lo único que se anima en Inicio.
- Es decorativo para TalkBack; el estado se comunica por texto (ver sección 13).

**Reglas**

- El estado de la detección es un chip, no una tarjeta. Si está detenida: chip "Detección detenida" + botón primario "Iniciar la detección". Sin colores de alarma (ni rojo ni naranja).
- "Continuar la configuración": una fila terciaria con "2 de 4", que desaparece al completar. No ocupa una tarjeta.
- Batería: solo aparece (una línea + acción terciaria) cuando Android detuvo la detección. Si no, vive en Ajustes.
- Si hay varias intenciones, Inicio muestra una: la intención activa más recientemente creada. No hay "intención fijada" (exigiría un campo nuevo en Room y una migración; no aprobado). Las demás aparecen como filas en `intencionMedia`.
- Sin intención activa: el Claro con la luz y una superficie con la frase de estado vacío y una única acción primaria ("Escribir mi intención"). Sin intención activa no hay Invitación (D16).
- **Detección activa:** el chip "Detección activa" y, sin botón relleno, la acción "Detener la detección" con contorno (decisión aprobada en el primer pase visual; Home sigue con una sola acción rellena por estado, escogida por `leadRank`).
- El Claro y la lista deben poder hacer scroll: a escala de fuente 2,0 no caben en una pantalla.
- Sin saludo ("Hola", "Bienvenido de nuevo") y sin etiqueta sobre la intención.
- Debe caber en una pantalla de 360 × 800 dp a escala de fuente 1,0.

### 8.2 Invitaciones

La invitación es un aviso, no una barrera.

**El contrato manda sobre este apartado** (requisito 7 y decisiones cerradas el 20 de noviembre de 2026). Aquí solo se define lo visual; no se cambian textos, acciones, canal ni plantillas.

- **Entrega (sin cambios):** notificación en el canal actual, importancia por defecto sin sonido ni vibración (R7.2). La versión original proponía importancia baja; D17 sigue ABIERTA y no se cambia. Sin superposición sobre otras apps, sin `fullScreenIntent`, sin pantalla completa que bloquee (R7.14).
- **Notificación (sin cambios de texto):** el título, el cuerpo y las plantillas son los vigentes (D19: la intención va primero y el cuerpo tiene como máximo 160 caracteres). Las acciones son **"Ver opciones", "Más tarde" y "Ahora no"**. Solo puede cambiar lo visual (ícono pequeño y color de acento). La versión original mostraba el nombre de una app de terceros: ni en ejemplos ni en capturas ni en el video aparece una marca de terceros (D24); la demo usa la app `:demo-feed`.
- **Pantalla de opciones al tocar** (la de R7.5 y R7.6, solo con cambios visuales):

```
┌────────────────────────────────┐
│     (Claro pequeño, 140 dp)    │  luz encendida
│                                │
│  Llevas 25 min en (app).       │  cuerpoSuave (texto vigente de la plantilla)
│                                │
│  (intención elegida por FUGA)  │  intencionDisplay (Fraunces)
│  (espacio vinculado, si hay)   │
│                                │
│  [ opción: la intención ]      │  primaria 56 dp (acepta esa intención)
│  [ Otras opciones ]            │  secundaria 56 dp
│  [ Más tarde ]                 │  secundaria 56 dp (mismo tamaño)
│  [ Ahora no ]                  │  secundaria 56 dp (mismo tamaño)
└────────────────────────────────┘
```

- Hasta 3 intenciones activas a la vez y "Otras opciones" (R7.6). "Más tarde" y "Ahora no" a un solo toque, sin pantallas intermedias (R14.6).
- Todas las acciones tienen el mismo tamaño y dignidad. Sin cuenta regresiva, sin culpa en el texto, sin ocultar "Ahora no". Una sola acción es primaria: la elección de la intención; las otras tres son secundarias del mismo tamaño.
- Si no hay espacio vinculado, se omite esa línea.
- Cada invitación se registra en el historial sin juicio de valor.
- El indicador de Demo sigue visible en esta pantalla mientras Demo_Mode esté activo.

### 8.3 Llegadas

Se activa al acercar el teléfono a una etiqueta NFC registrada. **Decisión aprobada por el propietario:** la llegada se confirma con una **tarjeta breve de unos 2 segundos** (no una pantalla completa que nunca se cierra), con anillo, vibración breve y una región en vivo cortés para el lector de pantalla. La tarjeta no es una notificación, no pide ninguna acción y el registro duradero es la fila del Historial. La duración de 2 s no se cambia sin aprobación del propietario.

```
┌────────────────────────────────┐
│  ◯  (anillo, 900 ms, una vez)  │  tarjeta breve, unos 2 s
│  Llegada anotada: (Espacio).   │  texto vigente, cuerpo
│  Solo se anota que estuviste   │  nota
│  cerca.                        │
└────────────────────────────────┘
```

- Un anillo se expande una vez desde el centro y se asienta (900 ms, dentro de los 2 s de la tarjeta). Vibración breve de confirmación (ya implementada: `performHapticFeedback`, sin permiso `VIBRATE`).
- La tarjeta se cierra sola (unos 2 s) y se anuncia con una región en vivo cortés, una sola vez. Si la escala de animación del sistema es 0, el anillo aparece ya asentado.
- **Accesibilidad:** la tarjeta es un mensaje de estado, no un límite de tiempo para completar una tarea (la persona no tiene nada que hacer en ella), y el registro queda en el Historial. Si el propietario quisiera más tiempo con TalkBack encendido, es una decisión aparte.
- **No se muestra la intención en la tarjeta.** Una llegada registra cercanía a un Espacio; no prueba ninguna actividad (R9.17). Mostrar la intención debajo de la llegada sugeriría que la persona la cumplió.
- Se conserva el texto vigente ("Solo se anota que estuviste cerca"). No se usa candado.
- Etiqueta desconocida: se conserva el mensaje vigente de R9.5 (token no registrado o formato inválido) con el mismo lenguaje visual; el registro como Espacio sigue su flujo actual.
- Sin confeti, sin insignias, sin contador de llegadas.

### 8.4 Historial

Registro neutro. Responde "¿qué pasó?", no "¿cómo voy?".

```
Historial
Solo en este teléfono (icono de teléfono)   ⋮ (eliminar historial)

Hoy
 ●─ 6:24 p. m.  Llegada · (Espacio)
 │
 ○─ 2:25 p. m.  Invitación · (app)
 │
Ayer
 ●─ 9:10 a. m.  Llegada · (Espacio)
```

- Agrupar por día con encabezados "Hoy", "Ayer" y fecha completa (con `heading()` para TalkBack). Fase P2.
- Una línea vertical de 2 dp (`contorno`, decorativa) conecta los nodos. Nodo relleno = llegada; nodo con anillo = invitación. El tipo siempre está también en el texto.
- **Cada Invitación y cada Llegada sigue siendo una entrada** (requisito 10): una fila = una oración para TalkBack, con "Demo" primero cuando corresponda, "Intención eliminada" y "Espacio eliminado" como hoy, retención de 90 días y tope de 1000 filas. **El colapso con "×N" no está aprobado**: oculta registros, rompe "una fila = una oración" y puede mezclar Demo con registros reales. Si el propietario lo aprueba, la regla mínima es: solo Llegadas, mismo Espacio, mismo valor de Demo, dentro de 30 minutos y del mismo día; nunca Invitaciones; la fila dice la cuenta dentro de la oración ("3 llegadas a (Espacio) entre 9:10 y 9:40") y se expande con un toque o una acción personalizada de accesibilidad.
- Sin totales, sin rachas, sin gráficas, sin colores de juicio.
- "Eliminar el historial" va en el menú de overflow, con diálogo de confirmación de dos opciones (R10.6).
- La hora va en `textoSuave`; el evento en `cuerpo`.
- **Sin candado.** "Solo en este teléfono" se acompaña con un icono de teléfono, no de candado.

### 8.5 Intenciones

- Campo de texto con contador `0/80`; botón primario "Guardar intención".
- Las intenciones guardadas son filas en `intencionMedia` (Fraunces), con icono de brote en `intencion` y overflow "Archivar / Eliminar". Quitar los botones grandes por tarjeta.
- Encabezado "1 de 5 activas".
- "¿Cuándo?" (asociar una hora del día a la intención) **se retiró**: contradice la regla de producto "sin subtareas, fechas ni casillas", exigiría un campo nuevo y una migración de Room, y no estaba entre los objetivos aprobados.

### 8.6 Espacios

- Aviso de NFC apagado: una superficie base con explicación breve y botón secundario "Abrir ajustes de NFC". Desaparece cuando el NFC está encendido.
- Cada espacio es una fila: nombre (Fraunces si lo nombró la persona), chip de intención, overflow "Renombrar / Cambiar intención / Eliminar".
- Sin intención: "Sin intención" + acción terciaria "Vincular una intención".

### 8.7 Apps observadas

- Dos secciones: "Observadas" (arriba, cada fila con su umbral editable, p. ej. "Después de 20 min") y "Otras apps" (abajo, con búsqueda).
- Switch en lugar de casilla; la fila completa es tocable.
- Ocultar apps del sistema por defecto, con opción para mostrarlas.
- Iconos de las apps tal cual, a 40 dp.
- **Búsqueda local (objetivo P1):** un campo de texto con etiqueta que filtra la lista ya cargada por el nombre (contiene, sin distinguir mayúsculas ni acentos), en memoria. Sin permiso nuevo (el catálogo usa `<queries>`, no `QUERY_ALL_PACKAGES`), sin registrar nombres y sin mostrar nombres de paquete. Debe funcionar con fuente grande y con el teclado en pantalla.
- Esta pantalla sigue siendo un destino de la barra mientras no se apruebe y valide el cambio de navegación (6, Navegación).

### 8.8 Ajustes

- Tema: control segmentado **Sistema / Claro / Oscuro**.
- Paisaje: fila de muestras circulares de 48 dp con nombre; la seleccionada lleva icono de verificación.
- Colores del sistema (Android 12+): **no se construye** (ver 3.3).
- Reflexión semanal: interruptor, apagado por defecto (objetivo P2, sección 12).
- Detección: apps observadas (entrada adicional; el destino de la barra se conserva), batería, notificaciones.
- Privacidad: borrar datos, explicación de que todo es local.
- Idioma: el del sistema (idioma por app de Android).

### 8.9 Primer arranque

Es la primera impresión y el primer fotograma del video de demo (que puede empezar con una instalación limpia). Objetivo P1: rediseño completo. El Claro ocupa casi toda la primera pantalla, con la luz encendida, y debajo un título corto, p. ej. "Un lugar para volver".

**Hoy** (`OnboardingStep` en `:domain`): Bienvenida, Acceso de uso, Notificaciones, Exención de batería e Intención. Cada resultado se guarda en DataStore y el flujo se reanuda en el primer paso sin resolver, también tras cerrar el proceso. Ningún paso bloquea la app.

**Objetivo:** Bienvenida con el Claro, Intención, Apps observadas (con la búsqueda), Acceso de uso, Notificaciones, Batería y, al final, Espacio con NFC. Cada paso tiene una acción primaria y una opción de saltar. **NFC y batería nunca son obligatorios.** "Completo" significa que todos los pasos tienen un resultado, como hoy. Si se cierra a la mitad, se retoma en el primer paso sin resolver. Sin límite de tiempo. Al añadir pasos hay que ampliar `OnboardingStep` y sus pruebas; si falta tiempo, se hace solo la primera pantalla con el Claro y los pasos actuales se dejan como están.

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
| Llegada registrada | Anillo que se expande una vez y se asienta + vibración breve (dentro de la tarjeta de unos 2 s) | 900 ms |
| Detección activa ↔ detenida | Fundido de la luz del Claro | 400 ms |
| Entrada de la Invitación | Fundido de opacidad | 300 ms |
| Cambio de pestaña | Fundido cruzado | 240 ms |
| Abrir/cerrar hoja o diálogo | Deslizamiento estándar | 240 ms |
| Pulsar un botón | Ondulación (ripple) estándar | 120 ms |

- Curva: desaceleración suave (`FastOutSlowInEasing` o equivalente). **Sin rebote, sin sobreimpulso, sin resortes.**
- **Prohibido:** entrada con deslizamiento hacia arriba en cada tarjeta, animaciones al hacer scroll, partículas, confeti, pulsos permanentes, parpadeos, contadores que suben.
- **Hoy el código no tiene ninguna animación.** Los movimientos de esta tabla son los únicos permitidos (luz del Claro 400 ms, anillo 900 ms, cambio de pestaña 240 ms y diálogos 240 ms; el fundido de la Invitación y la ondulación son los estándares). Los dos primeros son P0; los de pestañas y diálogos, P1.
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
| Arrival | Llegada (reemplaza "Visita") | Arrival (reemplaza "Visit"; hoy son 9 cadenas por idioma, ver la revisión, conflicto C8) |
| Observed apps | Apps observadas | Watched apps (hoy la interfaz y los requisitos dicen "Observed apps"; el cambio de nombre en inglés espera aprobación) |
| History | Historial | History |
| Detection | Detección | Detection |

### Reglas de texto

- **Sentence case** en todo: "Guardar intención", "Eliminar el historial". El español no capitaliza sustantivos comunes a mitad de frase.
- Verbos claros en botones, y el mismo verbo en el flujo completo: "Guardar intención" → "Intención guardada".
- Voz: tranquila, en segunda persona, sin sermón, sin exclamaciones, sin emojis.
- Palabras que **no** se usan: bloquear, restringir, límite, tiempo de pantalla, racha, logro, puntos, adicción, debes, castigo, fallaste. **[APROBACIÓN PENDIENTE] Excepciones propuestas:** una negación tranquilizadora ("No bloquea nada", ya en el onboarding) y el nombre de ajuste "límites diarios" de Ajustes, que describe el tope de Invitaciones y es vocabulario del producto. En español, además, hoy se escriben con mayúscula a mitad de frase "Invitaciones", "Espacios" e "Intenciones": pasan a minúscula.
- Palabras que sí: invitación, intención, espacio, llegada, volver, cerca, a tu ritmo.
- Los errores explican qué pasó y qué hacer, sin disculpas ni tono de alarma.
- Toda cadena en `strings.xml` (`values/` y `values-es/`), con plurales y marcadores de posición. **Nunca concatenar cadenas** ni poner texto en imágenes.
- El español ocupa de 20 % a 30 % más que el inglés: los botones pueden pasar a dos líneas; ningún texto se corta con puntos suspensivos si es la intención de la persona.
- Fechas y horas con el formato de la configuración regional del dispositivo.

### Reflexión semanal (objetivo P2; necesita aprobación y un identificador de decisión propio)

Una sola frase, descriptiva, en la que la persona ve una cuenta de lo que ocurrió sin que la app lo juzgue, por ejemplo "Esta semana anotaste 4 llegadas a (Espacio)." Es un conteo: los requisitos 10.11 y 10.13 permiten conteos locales pero sin pantalla, y la regla de producto prohíbe construir lo FUTURO, así que **no se construye hasta que el propietario la clasifique** (se propone STRETCH nuevo, no antes de la demo).

Reglas de redacción y de datos:

- Solo descriptiva: sin comparación con otras semanas, sin porcentajes, sin metas, sin rachas, sin puntos, sin "mejoró", "más que", "ya", "solo" ni "bien". No afirma que FUGA mejore la atención ni dice nada psicológico (como R10.19).
- Se calcula al abrir, desde las Llegadas de Room de los últimos 7 días. Sin tabla nueva y sin agregados guardados (R10.20). Los registros Demo no se cuentan con los reales.
- Un interruptor en Ajustes, **apagado por defecto**; al apagarla, la frase no se muestra. Vive solo en el teléfono y se guarda con una clave de DataStore.
- Si no hay llegadas en los 7 días, no se muestra nada (no se escribe "0 llegadas").
- Cadenas en inglés y en español, sin concatenar.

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
- **Sin límite de tiempo:** ningún paso ni decisión de la persona está limitado por tiempo; la persona controla cuándo avanzar. La única excepción aprobada es la tarjeta de confirmación de la Llegada (unos 2 s, 8.3): es un mensaje de estado sin acción pendiente, se anuncia con una región en vivo cortés y la fila del Historial guarda el registro.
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

Son revisiones de diseño que se hacen con los ojos, no pruebas automáticas. Las partes medibles (matriz de contraste, paridad de cadenas, semántica de accesibilidad, una acción primaria por pantalla) sí se automatizan; el resto es una lista manual. Explicación sin tecnicismos en `docs/visual-direction-review.md`, sección 7, punto 18.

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
    // PROPUESTO (pendiente de aprobación, ver 3.4): val contornoCampo: Color,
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

## 16. Fases de implementación

Las fases son las que definió el propietario. Todo lo que aparece en este documento tiene una fase; ya no hay ideas "opcionales". El detalle de commits, pruebas y reversión está en `docs/visual-direction-review.md` (sección 9).

**Regla de todas las fases:** cada cambio mantiene funcionando la cadena central (detección, Invitación, Llegada, Historial) y no degrada TalkBack, contraste, fuente al 200 % ni navegación. Al final de cada fase se hace una corrida manual de 5 minutos de la demo en el Motorola. Sin INTERNET, sin backend, sin IA, sin gamificación, sin bloquear apps, sin datos falsos en la demo.

| Fase | Contenido |
|---|---|
| **P0: identidad esencial para la demo** | Tema Bosque claro y oscuro, fuentes locales (Figtree y Fraunces), Inicio con el Claro, la intención como protagonista, jerarquía visual, botones y superficies, estados vacíos, Llegada visual con vibración y anuncio accesible, iconografía básica (brote y crestas), vocabulario Llegada/Arrival y sentence case. Logo e ícono de Android solo si existe una versión aprobada. |
| **P1: diferenciación y navegación** | Paisaje Mar y selector de paisaje, evaluación del cambio de navegación (sin aplicarlo hasta demostrar que no daña), búsqueda de apps, rediseño del onboarding, iconos propios principales (Espacio, Llegada, detección). |
| **P2: profundidad** | Historial agrupado por día con línea de recorrido, reflexión semanal (con interruptor, apagada por defecto), paisajes Páramo y Atardecer, iconos propios restantes y refinamientos. |

**Línea de corte si falta tiempo** (se recorta en este orden, de lo primero a lo último): paisajes Páramo y Atardecer, reflexión semanal, iconos propios más allá de brote y crestas, Historial agrupado por día, rediseño completo del onboarding (se conserva solo la primera pantalla con el Claro), selector de paisajes. P0 no se recorta, y la cadena central nunca se sacrifica por el diseño.

**Tiempo realista:** de los unos 6 días que quedan hasta el 4 de diciembre de 2026 (2:00 p. m. PT), caben P0 completo y una parte de P1. Los dos últimos días se reservan para congelar, instalar limpio y grabar el video.

### Lista de aceptación

- [ ] Inicio abre con la intención y el Claro; el estado es un chip.
- [ ] Una sola acción primaria por pantalla.
- [ ] Ningún estado se comunica solo por color.
- [ ] Todo el texto en sentence case y con el vocabulario de la sección 12.
- [ ] Probado en claro, oscuro, español, inglés, fuente 2,0 y TalkBack.
- [ ] Todo interactivo mide al menos 48 dp.
- [ ] Sin INTERNET: ninguna fuente ni recurso externo.
- [ ] Pasa las seis pruebas de la sección 14 (revisión de diseño manual; sus partes medibles son pruebas automáticas).
- [ ] Las capturas del video de demo usan datos reales y nombres de ejemplo creíbles, sin marcas de terceros.
- [ ] La cadena central (detección, Invitación, Llegada, Historial) funciona igual que antes en una corrida de 5 minutos en el Motorola.
- [ ] La lista de permisos del manifiesto no cambió y no hay INTERNET.

## 17. Decisiones pendientes del propietario

Cada una tiene su recomendación en `docs/visual-direction-review.md`, sección 6. Hasta que se decidan, manda lo vigente en las especificaciones.

1. Reemplazar la paleta D25 por Bosque y enmendar los requisitos 17.8 a 17.10, D25, las tareas 12.4 y 12.5 y las pruebas de contraste y de tema.
2. Color de acción: verde de Bosque (recomendado) o el azul de D25.
3. Paisajes como tercera opción de apariencia (enmienda del requisito 17.9).
4. Colores dinámicos del sistema (recomendado: no).
5. Fuentes: Fraunces variable con ejes, o instancia estática (recomendada), y dónde mostrar los avisos de licencia OFL.
6. Contrato de la Invitación (se mantiene "Ver opciones / Más tarde / Ahora no").
7. Tarjeta de Llegada de unos 2 s (se mantiene) o más tiempo con TalkBack.
8. Historial: colapso con "×N" (recomendado: no) y su regla si se aprueba.
9. Reflexión semanal: clasificación (STRETCH nuevo) y redacción.
10. Momento del cambio de navegación (recomendado: no antes de la entrega).
11. Alcance del onboarding y qué es obligatorio (recomendado: nada bloquea).
12. Icono de detección (disco de luz, no ojo).
13. Alcance del juego de iconos propios.
14. Logo, splash e ícono adaptativo (bloqueados hasta que haya una versión aprobada).
15. "Llegada" frente a "Visita" en español.
16. Importancia del canal de notificación (D17 sigue ABIERTA; D2, D10 y D12 también).
17. Excepción de palabras prohibidas ("no bloquea nada" y "límites diarios").
18. Ajuste propuesto de contraste (`contornoCampo` e indicador de navegación decorativo).
