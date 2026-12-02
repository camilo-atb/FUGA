# FUGA — Dirección visual

Documento de reglas obligatorias para cualquier agente o persona que toque la interfaz.
Si algo no está aquí, no se inventa: se pregunta o se aplica el principio más cercano. No se añaden colores, fuentes, iconos ni animaciones fuera de lo definido.

> **Estado:** dirección visual oficial de FUGA. Aprobada por el propietario entre el 22 y el 28 de noviembre de 2026 como objetivo de implementación. **El 28 de noviembre de 2026 el propietario aprobó las decisiones D26 a D31** (ver `.kiro/specs/fuga-mvp/decisions.md`, sección 4.14): (1) la paleta Bosque REEMPLAZA formalmente a D25, que queda SUPERADA y sin valor de autoridad activa; (2) verde = acción y estado activo, violeta = solo contenido ligado a la Intención; (3) Figtree y Fraunces estática, empaquetadas en local bajo SIL OFL 1.1; (4) contraste recalculado, nuevo rol `contornoCampo` e indicador de navegación decorativo; (5) los paisajes son una opción SEPARADA del tema; (6) reflexión semanal clasificada STRETCH, P2, no se construye ahora; (7) la navegación sigue en cinco destinos; (8) fases P0, P1 y P2 en el orden final del propietario (sección 16).
>
> **Qué manda sobre qué.** Los requisitos 17.8 a 17.10 y 17.15 a 17.18, la decisión D25 (superada por D26) y las tareas 19.x ya recogen estas decisiones. Este documento no cambia el contrato de la Invitación (requisito 7), la lista cerrada de permisos (13.3) ni las decisiones abiertas D2, D10, D12 y D17. Lo que sigue **[APROBACIÓN PENDIENTE]** (sección 17) no se aplica: se mantiene el comportamiento y el texto actuales.
>
> **Las ideas ya no son opcionales.** Lo que antes decía "si falta tiempo", "opcional" o "post-demo" es ahora un objetivo de implementación con una fase (P0, P1 o P2, sección 16). El orden de recorte si falta tiempo está en la sección 16.
>
> **Validación:** esta dirección se revisó en papel y por cálculo (contraste, script del 28 nov 2026). No se verificó nada en el teléfono.
>
> **Rato MVP (28 nov 2026, decisión D32 aprobada; solo documentación; los 17 puntos D32-N1 a D32-N17 APROBADOS el 28 nov 2026).** El Rato es tiempo en un espacio o con una intención (`.kiro/steering/rato-spec.md`, requisito 18, `docs/rato-reconciliation.md`). Aquí se integran su vocabulario, Inicio (8.1), la Llegada (8.3), el Historial (8.4) y la pantalla de Rato activo (8.10). Todo lo marcado **[APROBADO: D32-Nx]** es decisión del propietario; ya no queda ningún punto pendiente (sección 17.2, punto 12). El código se construye por fases (R1 a R3) y nada está verificado en el teléfono. La frase semanal NO es parte del Rato MVP (STRETCH, P2, D29). Este documento sigue siendo la única autoridad visual: `visual-design (2).md` es una copia antigua con reglas superadas y no manda (D32-N3).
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

**Pincelada permitida de productividad:** una reflexión semanal en una frase (STRETCH, P2, decisión D29; no se construye ahora, sección 12). Nunca rachas, puntos, metas con porcentaje ni comparaciones. "Planear una intención con un momento del día" se retiró: choca con la regla de producto "sin fechas" y exige un campo nuevo en la base de datos.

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

> **Aprobado por el propietario el 28 nov 2026 (D26 y D28).** La paleta Bosque REEMPLAZA formalmente a la paleta D25 (azul `#1773CF`, morado `#9333EA`, etc.). D25 queda SUPERADA: se conserva como historial en `decisions.md` (4.11) y sus valores ya no son autoridad activa. Justificación: identidad "El claro", calma, verde = acción y estado, violeta reservado a la Intención y contraste recalculado. Los valores y las razones de contraste de esta sección son un **cálculo** (WCAG 2.x, script del 28 nov 2026) que `ContrastTest` hará cumplir en el primer commit de código P0; si la prueba y este texto discrepan, manda la prueba. Los textos de `docs/visual-direction.md` y de las especificaciones anteriores que mencionen D25 son historial.

### 3.1 Roles de color

Son 15 roles, con valor explícito en cada paisaje y modo (sección 3.2).

| Rol | Uso |
|---|---|
| `fondo` | Fondo de pantalla |
| `superficie` | Superficie base tonal |
| `superficieElevada` | Diálogos, hojas inferiores, snackbar |
| `contorno` | Divisores y la línea de recorrido del Historial (decorativos, sin umbral de contraste) |
| `contornoCampo` | Borde de 1 dp de los campos de texto (3:1 como mínimo sobre `fondo`, `superficie` y `superficieElevada`) |
| `texto` | Texto principal |
| `textoSuave` | Texto secundario y notas |
| `primario` | Acción principal, estado activo, elemento seleccionado |
| `sobrePrimario` | Texto e iconos sobre `primario` |
| `primarioSuave` | Botón secundario, indicador de navegación (decorativo), chips activos |
| `sobrePrimarioSuave` | Texto sobre `primarioSuave` |
| `intencion` | Violeta: SOLO para lo que pertenece a la intención de la persona (icono de intención, chip de intención, marca lateral) |
| `intencionContenedor` | Fondo tenue de la superficie de intención |
| `sobreIntencionContenedor` | Texto sobre `intencionContenedor` |
| `error` | Solo diálogos de confirmación destructiva y errores reales |

**Significado fijo:** verde (`primario`) = acción y estado activo. Violeta (`intencion`) = "lo que me importa a mí". Nunca se intercambian.

### 3.2 Tablas de tokens completas (4 paisajes x 2 modos = 120 valores)

Los fondos oscuros son azul-verde tinta (o el matiz del paisaje), no negro puro. Los claros son blanco frío (Bosque y Mar); Páramo y Atardecer tienen un blanco algo más cálido, y esos valores vienen de la propuesta aprobada. Cada rol está dado de forma explícita; nada se deriva en silencio de Bosque.

**Bosque** (predeterminado)

| Rol | Oscuro | Claro |
|---|---|---|
| `fondo` | `#0E1B20` | `#F2F6F3` |
| `superficie` | `#15262C` | `#E7EEE9` |
| `superficieElevada` | `#1D323A` | `#FFFFFF` |
| `contorno` | `#2F4851` | `#BCCBC4` |
| `contornoCampo` | `#548393` | `#6C8C7D` |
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

**Mar**

| Rol | Oscuro | Claro |
|---|---|---|
| `fondo` | `#0C1B25` | `#F1F6F8` |
| `superficie` | `#142A36` | `#E5EEF2` |
| `superficieElevada` | `#1B3746` | `#FFFFFF` |
| `contorno` | `#2D4A5A` | `#B8CCD5` |
| `contornoCampo` | `#5A869A` | `#5F8799` |
| `texto` | `#E4EEF2` | `#0F2630` |
| `textoSuave` | `#A2B8C2` | `#475F6A` |
| `primario` | `#84C9E0` | `#2A6477` |
| `sobrePrimario` | `#08171E` | `#FFFFFF` |
| `primarioSuave` | `#1B4658` | `#CBE6EF` |
| `sobrePrimarioSuave` | `#CDEBF5` | `#0F3442` |
| `intencion` | `#BBA9F0` | `#5A48A6` |
| `intencionContenedor` | `#2E2750` | `#E4DFF7` |
| `sobreIntencionContenedor` | `#E4DEFA` | `#2B2160` |
| `error` | `#F2A38F` | `#A63D2B` |

**Páramo**

| Rol | Oscuro | Claro |
|---|---|---|
| `fondo` | `#141A17` | `#F4F5EE` |
| `superficie` | `#1D2621` | `#E9ECDF` |
| `superficieElevada` | `#27322B` | `#FFFFFF` |
| `contorno` | `#3B4A40` | `#C5CBB4` |
| `contornoCampo` | `#6B8460` | `#7A8660` |
| `texto` | `#E9EDE4` | `#1C2418` |
| `textoSuave` | `#AAB5A2` | `#57604A` |
| `primario` | `#C2D28F` | `#55631F` |
| `sobrePrimario` | `#141A0A` | `#FFFFFF` |
| `primarioSuave` | `#3A4524` | `#DDE6BE` |
| `sobrePrimarioSuave` | `#E2EBC4` | `#2B3310` |
| `intencion` | `#BBA9F0` | `#5A48A6` |
| `intencionContenedor` | `#2E2750` | `#E4DFF7` |
| `sobreIntencionContenedor` | `#E4DEFA` | `#2B2160` |
| `error` | `#F2A38F` | `#A63D2B` |

**Atardecer**

| Rol | Oscuro | Claro |
|---|---|---|
| `fondo` | `#1B1618` | `#F7F2EF` |
| `superficie` | `#261E22` | `#EFE6E1` |
| `superficieElevada` | `#31272C` | `#FFFFFF` |
| `contorno` | `#4A3A41` | `#D4C3BB` |
| `contornoCampo` | `#8C6F78` | `#94766A` |
| `texto` | `#F0E8E6` | `#2A1C18` |
| `textoSuave` | `#BAA8A8` | `#6A524B` |
| `primario` | `#F0B98A` | `#8A4B1F` |
| `sobrePrimario` | `#24140A` | `#FFFFFF` |
| `primarioSuave` | `#4A3322` | `#F3DCC9` |
| `sobrePrimarioSuave` | `#F8DFC8` | `#4A2509` |
| `intencion` | `#BBA9F0` | `#5A48A6` |
| `intencionContenedor` | `#2E2750` | `#E4DFF7` |
| `sobreIntencionContenedor` | `#E4DEFA` | `#2B2160` |
| `error` | `#F2A38F` | `#A63D2B` |

**Razón de los roles que la propuesta original no especificaba (Mar, Páramo, Atardecer).** `fondo`, `superficie`, `primario` y `primarioSuave` son los valores aprobados.

| Rol | Regla aplicada | ¿Igual que Bosque? |
|---|---|---|
| `superficieElevada` | Oscuro: `superficie` un paso más claro, mismo matiz. Claro: `#FFFFFF` | Solo en claro, a propósito |
| `contorno` | Divisor decorativo: matiz del paisaje entre `fondo` y `texto`, razón de 1,4 a 1,9 | No |
| `contornoCampo` | Matiz del paisaje, con solo la luminosidad ajustada a 3:1 o más sobre `fondo`, `superficie` y `superficieElevada` | No |
| `texto` | Casi blanco (oscuro) o casi negro (claro) con un leve matiz del paisaje; 10,59:1 como mínimo | No |
| `textoSuave` | `texto` atenuado hacia la superficie, mismo matiz; 5,52:1 como mínimo | No |
| `sobrePrimario` | Oscuro: tono muy oscuro del matiz del primario. Claro: `#FFFFFF` | Solo en claro, a propósito |
| `sobrePrimarioSuave` | Tono claro del matiz del primario en oscuro; tono oscuro en claro | No |
| `intencion`, `intencionContenedor`, `sobreIntencionContenedor` | Violeta, **constante a propósito** en todos los paisajes (el violeta de intención no cambia) | Sí, a propósito |
| `error` | Rojo, **constante a propósito** (rojo solo para errores) | Sí, a propósito |

**Valor cambiado respecto a la propuesta inicial:** el `contornoCampo` oscuro de Bosque pasa de `#4D7685` a `#548393` (y el de Mar es `#5A869A`). Con el valor anterior, un campo dentro de un diálogo (sobre `superficieElevada`) daba 2,70:1 y 2,75:1, por debajo de 3:1. El claro `#6C8C7D` de Bosque se mantiene.

### 3.3 Paisajes (opción de apariencia separada del tema)

**Aprobado (D28).** El tema (Sistema / Claro / Oscuro) y el paisaje (Bosque / Mar / Páramo / Atardecer) son dos opciones independientes; cualquier paisaje funciona en cualquier tema. Bosque es el predeterminado. La combinación se guarda en local (DataStore, clave `landscape`), se aplica en vivo sin relanzar, antes del primer fotograma, y no afecta la detección, el NFC, las Invitaciones, las Llegadas ni el Historial. No hay selector libre de color. **Los colores dinámicos de Android 12+ (Material You) NO se construyen.** El selector del paisaje es una fila de muestras de 48 dp con nombre (sección 8.8).

| Paisaje | Fase |
|---|---|
| **Bosque** (predeterminado) | P0 |
| **Mar** | P1 |
| **Páramo** | P1 |
| **Atardecer** | P1 |

### 3.4 Uso moderado del color

- 90 % del área son `fondo`, `superficie` y texto.
- `primario` aparece en: la acción principal de la pantalla, el elemento seleccionado, el estado activo y el Claro. Nada más.
- `intencion` aparece solo en contenido ligado a una intención.
- Sin degradados decorativos. Única excepción: el cielo del Claro.
- Sin rojo salvo `error` en una confirmación destructiva o un error real.
- El color nunca es el único portador de significado: siempre acompaña a texto o icono.
- Contraste: 4,5:1 en texto y 3:1 en componentes y bordes (requisito 14.3), en los 8 casos (4 paisajes x 2 modos).
- **Borde de los campos (aprobado):** el borde de 1 dp usa `contornoCampo`, no `contorno` (que da entre 1,39:1 y 1,88:1).
- **Indicador de navegación (aprobado):** la píldora de `primarioSuave` sobre `superficie` (1,07:1 a 1,56:1) es decorativa. El estado seleccionado lo llevan el icono relleno, el icono en `primario` (4,93:1 o más sobre `primarioSuave`) y la etiqueta en `texto` (12,59:1 o más). La prueba antigua de 3:1 del indicador se sustituye por la prueba de icono y etiqueta (`primaryIcon_on_primarioSuave`, `navLabel_on_navBar`).
- Validar con una herramienta de contraste y Accessibility Scanner antes de entregar (manual). Las crestas y el disco de luz del Claro son decorativos y no llevan información.

### 3.5 Matriz de contraste (cálculo del 28 nov 2026)

**Resultado: los 26 pares pasan en los 8 casos.** Los nombres de la primera columna son los de `ContrastTest`. `primaryIcon_on_primarioSuave` exige 4,5:1 porque el icono acompaña a una etiqueta. `navLabel_on_navBar` es `texto` sobre `superficie` (la barra). `focusBorder_on_superficie` es el borde de foco de 2 dp. Es un cálculo, no una medición en pantalla. Mismos datos en `design.md` ("Contrast matrix"). D = oscuro, L = claro.

| Par (nombre en la prueba) | Texto o gráfico / fondo | Exige | Bosque D | Bosque L | Mar D | Mar L | Páramo D | Páramo L | Atardecer D | Atardecer L | Mín. | Resultado |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `text_on_fondo` | texto / fondo | 4.5:1 | 14.86 | 14.70 | 14.85 | 14.38 | 14.87 | 14.56 | 14.81 | 14.79 | 14.38 | Pasa |
| `text_on_superficie` | texto / superficie | 4.5:1 | 13.22 | 13.59 | 12.59 | 13.31 | 13.10 | 13.33 | 13.47 | 13.36 | 12.59 | Pasa |
| `text_on_superficieElevada` | texto / superficieElevada | 4.5:1 | 11.33 | 16.04 | 10.59 | 15.67 | 11.22 | 15.97 | 11.93 | 16.44 | 10.59 | Pasa |
| `textSoft_on_fondo` | textoSuave / fondo | 4.5:1 | 8.19 | 6.09 | 8.48 | 6.19 | 8.27 | 6.02 | 7.88 | 6.47 | 6.02 | Pasa |
| `textSoft_on_superficie` | textoSuave / superficie | 4.5:1 | 7.28 | 5.63 | 7.19 | 5.73 | 7.28 | 5.52 | 7.17 | 5.85 | 5.52 | Pasa |
| `textSoft_on_superficieElevada` | textoSuave / superficieElevada | 4.5:1 | 6.24 | 6.64 | 6.05 | 6.75 | 6.24 | 6.61 | 6.35 | 7.19 | 6.05 | Pasa |
| `onPrimary_on_primario` | sobrePrimario / primario | 4.5:1 | 10.11 | 6.38 | 9.91 | 6.59 | 10.92 | 6.58 | 10.18 | 6.76 | 6.38 | Pasa |
| `onPrimarySoft_on_primarioSuave` | sobrePrimarioSuave / primarioSuave | 4.5:1 | 8.08 | 10.09 | 8.14 | 10.13 | 8.22 | 10.19 | 9.16 | 10.19 | 8.08 | Pasa |
| `primaryText_on_fondo` | primario / fondo | 4.5:1 | 9.91 | 5.85 | 9.52 | 6.05 | 10.85 | 6.00 | 10.23 | 6.08 | 5.85 | Pasa |
| `primaryText_on_superficie` | primario / superficie | 4.5:1 | 8.81 | 5.41 | 8.07 | 5.60 | 9.55 | 5.49 | 9.30 | 5.50 | 5.41 | Pasa |
| `primaryText_on_superficieElevada` | primario / superficieElevada | 4.5:1 | 7.55 | 6.38 | 6.79 | 6.59 | 8.18 | 6.58 | 8.24 | 6.76 | 6.38 | Pasa |
| `primaryGraphic_on_fondo` | primario / fondo | 3.0:1 | 9.91 | 5.85 | 9.52 | 6.05 | 10.85 | 6.00 | 10.23 | 6.08 | 5.85 | Pasa |
| `primaryGraphic_on_superficie` | primario / superficie | 3.0:1 | 8.81 | 5.41 | 8.07 | 5.60 | 9.55 | 5.49 | 9.30 | 5.50 | 5.41 | Pasa |
| `primaryIcon_on_primarioSuave` | primario / primarioSuave | 4.5:1 | 5.64 | 4.93 | 5.53 | 5.05 | 6.28 | 5.06 | 6.72 | 5.11 | 4.93 | Pasa |
| `intention_on_fondo` | intencion / fondo | 4.5:1 | 8.40 | 6.61 | 8.38 | 6.62 | 8.44 | 6.57 | 8.55 | 6.49 | 6.49 | Pasa |
| `intention_on_superficie` | intencion / superficie | 4.5:1 | 7.47 | 6.11 | 7.10 | 6.13 | 7.43 | 6.02 | 7.78 | 5.86 | 5.86 | Pasa |
| `intention_on_intencionContenedor` | intencion / intencionContenedor | 4.5:1 | 6.60 | 5.56 | 6.60 | 5.56 | 6.60 | 5.56 | 6.60 | 5.56 | 5.56 | Pasa |
| `onIntentionContainer_on_intencionContenedor` | sobreIntencionContenedor / intencionContenedor | 4.5:1 | 10.59 | 10.88 | 10.59 | 10.88 | 10.59 | 10.88 | 10.59 | 10.88 | 10.59 | Pasa |
| `error_on_fondo` | error / fondo | 4.5:1 | 8.70 | 5.79 | 8.68 | 5.80 | 8.75 | 5.76 | 8.86 | 5.69 | 5.69 | Pasa |
| `error_on_superficie` | error / superficie | 4.5:1 | 7.74 | 5.36 | 7.36 | 5.37 | 7.70 | 5.27 | 8.06 | 5.14 | 5.14 | Pasa |
| `error_on_superficieElevada` | error / superficieElevada | 4.5:1 | 6.63 | 6.32 | 6.19 | 6.32 | 6.60 | 6.32 | 7.14 | 6.32 | 6.19 | Pasa |
| `fieldBorder_on_fondo` | contornoCampo / fondo | 3.0:1 | 4.22 | 3.39 | 4.43 | 3.56 | 4.28 | 3.54 | 3.97 | 3.74 | 3.39 | Pasa |
| `fieldBorder_on_superficie` | contornoCampo / superficie | 3.0:1 | 3.75 | 3.13 | 3.76 | 3.30 | 3.77 | 3.24 | 3.61 | 3.38 | 3.13 | Pasa |
| `fieldBorder_on_superficieElevada` | contornoCampo / superficieElevada | 3.0:1 | 3.21 | 3.69 | 3.16 | 3.88 | 3.23 | 3.88 | 3.20 | 4.15 | 3.16 | Pasa |
| `navLabel_on_navBar` | texto / superficie | 4.5:1 | 13.22 | 13.59 | 12.59 | 13.31 | 13.10 | 13.33 | 13.47 | 13.36 | 12.59 | Pasa |
| `focusBorder_on_superficie` | primario / superficie | 3.0:1 | 8.81 | 5.41 | 8.07 | 5.60 | 9.55 | 5.49 | 9.30 | 5.50 | 5.41 | Pasa |

| Uso decorativo (sin umbral) | Bosque D | Bosque L | Mar D | Mar L | Páramo D | Páramo L | Atardecer D | Atardecer L |
|---|---|---|---|---|---|---|---|---|
| `divider_contorno_on_fondo` | 1.81 | 1.54 | 1.87 | 1.53 | 1.88 | 1.52 | 1.68 | 1.53 |
| `divider_contorno_on_superficie` | 1.61 | 1.43 | 1.58 | 1.41 | 1.66 | 1.39 | 1.53 | 1.39 |
| `navIndicator_primarioSuave_on_superficie` | 1.56 | 1.10 | 1.46 | 1.11 | 1.52 | 1.09 | 1.38 | 1.07 |
| `clearing_ridgeFar_14pct_on_fondo` | 1.34 | 1.22 | 1.33 | 1.22 | 1.37 | 1.21 | 1.35 | 1.22 |
| `clearing_ridgeMid_26pct_on_fondo` | 1.83 | 1.45 | 1.80 | 1.47 | 1.90 | 1.45 | 1.83 | 1.47 |
| `clearing_ridgeNear_superficie_on_ridgeMid` | 1.62 | 1.34 | 1.53 | 1.36 | 1.67 | 1.33 | 1.66 | 1.33 |

Resumen de mínimos por tipo de par: texto principal 10,59:1; texto suave 5,52:1; etiqueta sobre primario 6,38:1; etiqueta sobre primario suave 8,08:1; primario como texto 5,41:1; icono primario sobre primario suave 4,93:1; intención 5,56:1; texto sobre contenedor de intención 10,59:1; error 5,14:1; borde de campo 3,13:1; borde de foco 5,41:1.

## 4. Tipografía

**Dos familias con funciones distintas. Ambas con licencia abierta (OFL) y empaquetadas en `res/font`** (no usar fuentes descargables: no hay INTERNET).

| Familia | Función | Regla |
|---|---|---|
| **Figtree** | Voz de la app: títulos, botones, etiquetas, cuerpo | Pesos 400, 500 y 600 |
| **Fraunces** | Voz de la persona: SOLO sus intenciones y el nombre de un espacio que ella nombró | Peso 400, ejes SOFT al máximo y WONK en 0 |

La regla es la que da identidad: **lo que escribió la persona se ve en serif; lo que dice la app, en sans.** Así su intención destaca sin color ni decoración.

**Licencias verificadas (solo lectura, repositorio oficial de Google Fonts):** Figtree y Fraunces son SIL Open Font License 1.1 (`OFL.txt` en `ofl/figtree` y `ofl/fraunces`); ninguna declara un nombre reservado. Cada copia debe llevar el aviso de derechos y el texto de la licencia. Tamaños oficiales de los archivos variables: Figtree 62 712 bytes, Fraunces 360 440 bytes.

**Decisión aprobada por el propietario el 28 nov 2026 (D27):** Figtree (archivo variable con eje de peso, o estáticas 400, 500 y 600) y Fraunces como **una instancia estática** (peso 400, SOFT 100, WONK 0, un solo `opsz`, recortada a Latín con los glifos del español: ñ, tildes, ü, ¿ y ¡), generada una vez con una herramienta de fuentes fuera del proyecto. Las fuentes van empaquetadas en local en `res/font` con los avisos de la licencia SIL OFL 1.1; nunca descargables, sin dependencia nueva. La comprobación de glifos y el tamaño del APK se verifican al preparar las fuentes (manual).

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
- Wordmark "FUGA": confirmado por el propietario el 1 dic 2026 (D33): el texto "FUGA" en Figtree 600 de 20 sp en la barra superior. No hay SVG de wordmark.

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
| **Secundaria** | Relleno `primarioSuave`, texto `sobrePrimarioSuave`, 56 dp | Sin contorno blanco. **Excepción aprobada por el propietario en el primer pase visual:** "Detener la detección" se queda con contorno (acción secundaria) y mientras la detección está activa no hay ninguna acción PRIMARIA rellena en Inicio. **Aclaración D32-N8 (28 nov 2026):** lo que se prohíbe es la acción primaria (`primario`); la acción secundaria tonal "Empezar un rato" (`primarioSuave`) sí puede mostrarse en Inicio sin rato activo, porque no es la primaria |
| **Terciaria** | Solo texto `primario`, alto mínimo 48 dp | Para acciones de bajo peso |
| **Destructiva** | Texto `error`, solo dentro del menú de overflow y del diálogo de confirmación | Nunca como botón suelto en la tarjeta |

- **N8 (confirmación provisional, 28 nov 2026):** "Empezar un rato" es una acción secundaria tonal; con un rato activo, "Terminar el rato" es la única primaria; la validación visual en el Motorola queda pendiente.
- Archivar o eliminar un elemento individual: ejecutar y ofrecer "Deshacer" en un snackbar. Eliminar el historial completo: diálogo de confirmación que explique la consecuencia.
- Deshabilitado: 38 % de opacidad y una línea que explique por qué.

### Navegación

- **Decisión aprobada (D30):** la barra inferior mantiene 5 destinos (Inicio, Intenciones, Apps observadas, Espacios, Historial) y Ajustes va en la barra superior (`Destination.kt`). Apps observadas NO se mueve a Ajustes.
- **Futuro (P2, solo después de la entrega del hackathon):** pasar a 4 destinos (Inicio, Intenciones, Espacios, Historial) solo si una prueba de usabilidad demuestra que no daña la configuración inicial ni la demo. Camino seguro: primero añadir la entrada en Ajustes y conservar la ruta `observed_apps` y la acción del aviso de Inicio; validar; solo después quitar el destino de la barra.
- Fondo `superficie`, alto 72 dp. Indicador píldora 56 × 32 dp en `primarioSuave` (decorativo; ver 3.4). Icono seleccionado relleno. Etiqueta siempre visible, en color `texto` (no violeta).
- Barra superior: wordmark a la izquierda, Ajustes a la derecha (48 dp). En Inicio es transparente sobre el Claro; en las demás, `fondo`.

### Campos de texto

Relleno `superficie`, radio 16 dp, contorno 1 dp `contornoCampo` (ver 3.4; con `contorno` no llega a 3:1); en foco, 2 dp `primario`. Contador a la derecha en `nota`. Mensajes de error junto al campo, con icono y texto.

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
| Espacio | Etiqueta NFC: punto con 2 arcos concéntricos | P0 |
| Llegada | Anillo con un punto en el centro | P0 |
| Detección activa / detenida | Disco de luz lleno (activa) / disco de luz tenue con contorno (detenida), igual que la luz del Claro. **No un ojo:** el ojo evoca vigilancia y contradice el producto y `docs/visual-direction.md` (elección del agente, pendiente de revisión del propietario) | P0 |
| Invitación | Hoja sencilla se parece demasiado al brote de Intención: mientras no haya un glifo distinto, icono estándar de notificación | P1 (iconos propios restantes) |

- **Candado:** no se usa. Sugiere seguridad o cifrado que FUGA no promete (NFC no es un mecanismo de seguridad, R9.11; el cifrado es STRETCH). Para "solo en este teléfono" se usa un icono de teléfono y el texto.
- **Corazón:** no se usa (ya se retiró de Intenciones).
- Dependencia actual: `material-icons-core`, no `material-icons-extended`. No se añade ninguna.

**Motivo gráfico recurrente:** las crestas del Claro (tres ondas suaves). Se usa en el estado vacío.

**Logo aprobado el 1 dic 2026 (D33).** El símbolo C ("círculo/retorno") está en `branding/fuga-symbol.svg` y `branding/fuga-symbol-mono.svg`, con las reglas en `branding/fuga-brand-spec.md`. Se usa en el ícono adaptativo (fondo `#0E1B20`, símbolo `#8ED1AA`, punto de luz `#BBA9F0`, capa monocromo) y en el splash (`core-splashscreen` 1.2.0, aprobado por el propietario; fondo `#0E1B20` en claro y oscuro; sin wordmark ni animación propia). El violeta del punto de luz es una decisión de marca del propietario y una excepción a la regla de la sección 3.1 limitada al símbolo. El archivo de concepto de `assets/brand/` no se usa. Nada está verificado en el teléfono.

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
- Detección activa: luz al 35 %. Detenida: al 10 %, con la transición de 400 ms. Eso es lo único que se anima en Inicio. *Nota de implementación (28 nov 2026, aprobada por el propietario tras la revisión en el teléfono, F3 y F4): el color y el nivel dependen del tema. Oscuro: `primario` al 45 % activa y 18 % detenida. Claro: `superficieElevada` al 85 % y 40 %.* *Corrección F4 (29 nov 2026, aprobada por el propietario; PENDIENTE DE VERIFICAR A OJO EN EL TELÉFONO, NOT VERIFIED ON DEVICE): en el teléfono el disco blanco no se distinguía del cielo claro (cerca de 1,1:1). En claro el disco usa ahora `primario` del paisaje, igual que en oscuro, con alfas moderadas: 40 % activa y 18 % detenida (el modo oscuro no cambia: 45 % y 18 %). Es decorativo, sin umbral WCAG; la prueba no normativa exige una razón de luminancia disco/cielo de al menos 1,3:1 en activa (cálculo: unos 1,8:1 en Bosque y Mar) y que la detenida sea menor (unos 1,3:1). Solo tokens aprobados, sin colores ni animaciones nuevas.*
- Es decorativo para TalkBack; el estado se comunica por texto (ver sección 13).

**Reglas**

- El estado de la detección es un chip, no una tarjeta. Si está detenida: chip "Detección detenida" + botón primario "Iniciar la detección". Sin colores de alarma (ni rojo ni naranja).
- "Continuar la configuración": una fila terciaria con "2 de 4", que desaparece al completar. No ocupa una tarjeta.
- Batería: solo aparece (una línea + acción terciaria) cuando Android detuvo la detección. Si no, vive en Ajustes.
- Si hay varias intenciones, Inicio muestra una: la intención activa más recientemente creada. No hay "intención fijada" (exigiría un campo nuevo en Room y una migración; no aprobado). Las demás aparecen como filas en `intencionMedia`.
- Sin intención activa: el Claro con la luz y una superficie con la frase de estado vacío y una única acción primaria ("Escribir mi intención"). Sin intención activa no hay Invitación (D16).
- **Detección activa:** el chip "Detección activa" y, sin acción primaria rellena, la acción "Detener la detección" con contorno (decisión aprobada en el primer pase visual; Home sigue con una sola acción PRIMARIA por estado, escogida por `leadRank`). Con D32-N8 se reconcilia así: sin rato activo y con una intención, "Empezar un rato" es secundaria tonal (`primarioSuave`) y no cuenta como primaria.
- El Claro y la lista deben poder hacer scroll: a escala de fuente 2,0 no caben en una pantalla.
- Sin saludo ("Hola", "Bienvenido de nuevo") y sin etiqueta sobre la intención.
- Debe caber en una pantalla de 360 × 800 dp a escala de fuente 1,0.
- **Rato (D32, MVP; los 17 puntos APROBADOS el 28 nov 2026):**
  - **[APROBADO: D32-N8, CAMBIO frente a la recomendación]** Sin rato activo y con una intención activa: "Empezar un rato" es una acción **SECUNDARIA tonal visible** (`primarioSuave`, texto `sobrePrimarioSuave`, 56 dp), no terciaria ni de solo texto. No es la acción primaria, así que no rompe la regla de que con la detección activa no hay acción primaria rellena en Inicio; "Detener la detección" sigue con contorno. Con varias intenciones, una hoja inferior para elegir (filas en `intencionMedia`).
  - **[APROBADO: D32-N8]** Con un rato activo: la intención sigue siendo la protagonista; una línea bajo ella ("En Mesa de lectura desde 6:24 p. m. · 42 min", sin concatenar cadenas); **"Terminar el rato" es la única acción primaria (relleno `primario`)** y "Empezar un rato" no se muestra (una acción principal por estado); "Detener la detección" conserva su contorno; el estado de la detección es un chip. Si la detección está detenida, "Iniciar la detección" pasa a ser terciaria durante el rato. `leadRank` pone el rato activo primero.
  - **[N8, CONFIRMACIÓN PROVISIONAL, 28 nov 2026]** "Empezar un rato" es tonal secundaria (`primarioSuave`), nunca primaria, y no compite con "Iniciar la detección" ni con "Terminar el rato". Con la detección detenida y sin rato, "Iniciar la detección" es la primaria y "Empezar un rato" va debajo, tonal y con menos énfasis. El propietario lo validará visualmente en el Motorola (NOT VERIFIED ON DEVICE).
  - El tiempo se muestra en minutos, sin segundos, sin animación y sin región en vivo (8.10).
  - Sin intención activa no hay oferta de rato (D16).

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

Se activa al acercar el teléfono a una etiqueta NFC registrada. **Decisión aprobada por el propietario:** la llegada se confirma con una **tarjeta breve de unos 3 segundos** (no una pantalla completa que nunca se cierra), con anillo, vibración breve y una región en vivo cortés para el lector de pantalla. La tarjeta no es una notificación, no pide ninguna acción y el registro duradero es la fila del Historial. La duración de 2 s no se cambia sin aprobación del propietario.

```
┌────────────────────────────────┐
│  ◯  (anillo, 900 ms, una vez)  │  tarjeta breve, unos 3 s
│  Llegada anotada: (Espacio).   │  texto vigente, cuerpo
│  Solo se anota que estuviste   │  nota
│  cerca.                        │
└────────────────────────────────┘
```

- **Nota del 28 nov 2026 (F10, aprobada por el propietario tras la revisión en el teléfono):** la tarjeta pasa de unos 2 s a unos 3 s porque 2 s no bastaba para leerla, y se dibuja como superficie superpuesta abajo (`superficieElevada`, 20 dp, sin sombra, no pulsable) para no empujar el contenido. Sigue sin acción de cierre ni sonido y sin mostrar la intención.
- Un anillo se expande una vez desde el centro y se asienta (900 ms, dentro de los 3 s de la tarjeta). Vibración breve de confirmación (ya implementada: `performHapticFeedback`, sin permiso `VIBRATE`).
- La tarjeta se cierra sola (unos 3 s) y se anuncia con una región en vivo cortés, una sola vez. Si la escala de animación del sistema es 0, el anillo aparece ya asentado.
- **Accesibilidad:** la tarjeta es un mensaje de estado, no un límite de tiempo para completar una tarea (la persona no tiene nada que hacer en ella), y el registro queda en el Historial. Si el propietario quisiera más tiempo con TalkBack encendido, es una decisión aparte.
- **No se muestra la intención en la tarjeta.** Una llegada registra cercanía a un Espacio; no prueba ninguna actividad (R9.17). Mostrar la intención debajo de la llegada sugeriría que la persona la cumplió.
- Se conserva el texto vigente ("Solo se anota que estuviste cerca"). No se usa candado.
- Etiqueta desconocida: se conserva el mensaje vigente de R9.5 (token no registrado o formato inválido) con el mismo lenguaje visual; el registro como Espacio sigue su flujo actual.
- Sin confeti, sin insignias, sin contador de llegadas.
- **Rato (D32, MVP; APROBADO D32-N2, 28 nov 2026; todavía no construido):** la llegada ya quedó anotada al leer la etiqueta. Cuando se puede ofrecer un Rato (hay una intención activa y no hay un Rato activo), la tarjeta ofrece dos acciones del mismo tamaño y peso, **"Empezar un rato"** y **"Solo registrar la llegada"**; ninguna es obligatoria. Con la oferta visible la tarjeta sigue siendo superpuesta abajo y no modal, NO se cierra sola (la persona elige "Empezar un rato" o "Solo registrar la llegada") y se cierra al elegir o al ir a otra pantalla. Conserva el anillo, la vibración y la región en vivo cortés, sin sonido, sin candado, sin mostrar la intención y sin botón "Listo". Si no se puede ofrecer un Rato, se conserva la confirmación de unos 3 s. Detalle en `.kiro/steering/rato-spec.md` (5.1).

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
- **Rato (D32, MVP; APROBADO D32-N7):** si el Rato empezó con una Llegada, la fila de esa Llegada añade una línea con la duración ("Tiempo: 42 min") y no hay una fila de Rato aparte; un Rato manual es una fila propia de tres líneas ("Rato"; la Intención en Fraunces, sin truncar; "Tiempo: 42 min"; formato aprobado provisionalmente para la entrega el 29 nov 2026, D32-N7). Los Ratos no se colapsan con "×N". Un Rato activo no aparece. Duración en minutos, sin segundos. Un Rato cerrado por el sistema a las 12 h se muestra como "Rato sin cerrar" (D32-N9) y no se presenta como tiempo pasado. Sin frase semanal en el MVP (D29, P2).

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
- Paisaje (opción separada del Tema, D28; P1): fila de muestras circulares de 48 dp con nombre (Bosque, Mar, Páramo, Atardecer); la seleccionada lleva icono de verificación y el texto la identifica. Cambio en vivo.
- Colores del sistema (Android 12+, Material You): **no se construye** (decisión D28).
- Reflexión semanal: interruptor, apagado por defecto (STRETCH, P2, D29; no se construye ahora).
- Detección: apps observadas (entrada adicional; el destino de la barra se conserva), batería, notificaciones.
- Privacidad: borrar datos, explicación de que todo es local.
- Idioma: el del sistema (idioma por app de Android).

### 8.9 Primer arranque

Es la primera impresión y el primer fotograma del video de demo (que puede empezar con una instalación limpia). Objetivo P1: rediseño completo. El Claro ocupa casi toda la primera pantalla, con la luz encendida, y debajo un título corto, p. ej. "Un lugar para volver".

**Hoy** (`OnboardingStep` en `:domain`): Bienvenida, Acceso de uso, Notificaciones, Exención de batería e Intención. Cada resultado se guarda en DataStore y el flujo se reanuda en el primer paso sin resolver, también tras cerrar el proceso. Ningún paso bloquea la app.

**Objetivo:** Bienvenida con el Claro, Intención, Apps observadas (con la búsqueda), Acceso de uso, Notificaciones, Batería y, al final, Espacio con NFC. Cada paso tiene una acción primaria y una opción de saltar. **NFC y batería nunca son obligatorios.** "Completo" significa que todos los pasos tienen un resultado, como hoy. Si se cierra a la mitad, se retoma en el primer paso sin resolver. Sin límite de tiempo. Al añadir pasos hay que ampliar `OnboardingStep` y sus pruebas; si falta tiempo, se hace solo la primera pantalla con el Claro y los pasos actuales se dejan como están.

### 8.10 Rato activo (D32, MVP; ruta, no destino de la barra, D32-N17)

- Se abre desde Inicio. Claro pequeño de 140 dp con la luz encendida y sin animación; la intención en `intencionDisplay`; una línea con el espacio (si hay) y la hora de inicio; el tiempo en minutos ("42 min", "1 h 05 min", "Menos de 1 min"), sin segundos, sin animación y sin región en vivo (su `contentDescription` se actualiza para quien lo enfoque).
- Una sola acción primaria: "Terminar el rato" (56 dp). Sin pausa, sin ojo, sin candado, sin metas, sin notas ni notificación con cronómetro (Rato v2 / FUTURE).
- Salir de la pantalla no termina el Rato. Se anuncia una vez "Rato empezado" y "Rato terminado, 42 minutos" con región en vivo cortés. Sin háptica nueva ni animaciones nuevas.
- Cierre: mensaje breve no bloqueante (unos 3 s), sin botón "Listo" y sin sonido extra **[APROBADO: D32-N16]**. Detalle en `.kiro/steering/rato-spec.md` (5.2 a 5.5).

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
| Llegada registrada | Anillo que se expande una vez y se asienta + vibración breve (dentro de la tarjeta de unos 3 s) | 900 ms |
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
| Arrival | Llegada (reemplaza "Visita"; aprobado y aplicado el 28 nov 2026, F12) | Arrival (reemplaza "Visit"; aprobado y aplicado el 28 nov 2026, F12) |
| Rato (D32; tiempo en un espacio o con una intención; NO es una Sesión de uso de una app) | Rato | **[APROBADO: D32-N1]** "Stay" ("Session" nunca como nombre de producto: choca con la Sesión de uso del glosario). Acciones: "Empezar un rato" / "Terminar el rato" |
| Observed apps | Apps observadas | Watched apps (**[APROBACIÓN PENDIENTE]**; hoy la interfaz y los requisitos dicen "Observed apps"; el cambio de nombre en inglés espera aprobación) |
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

### Reflexión semanal (STRETCH, P2, decisión D29, aprobada el 28 nov 2026; NO se construye ahora)

Una sola frase, descriptiva, en la que la persona ve una cuenta de lo que ocurrió sin que la app lo juzgue, por ejemplo "Esta semana anotaste 4 llegadas a (Espacio)." Es un conteo: los requisitos 10.11 y 10.13 permiten conteos locales pero sin pantalla, y la regla de producto prohíbe construir lo FUTURO, así que **el propietario la clasificó como STRETCH el 28 nov 2026 (D29), fase P2, y no se construye ahora ni antes de la demo**.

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
- **Sin límite de tiempo:** ningún paso ni decisión de la persona está limitado por tiempo; la persona controla cuándo avanzar. La única excepción aprobada es la tarjeta de confirmación de la Llegada (unos 3 s, 8.3): es un mensaje de estado sin acción pendiente, se anuncia con una región en vivo cortés y la fila del Historial guarda el registro.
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
    val contornoCampo: Color,
    val primario: Color, val sobrePrimario: Color,
    val primarioSuave: Color, val sobrePrimarioSuave: Color,
    val intencion: Color, val intencionContenedor: Color,
    val sobreIntencionContenedor: Color, val error: Color,
)

val BosqueOscuro = FugaColors(
    fondo = Color(0xFF0E1B20), superficie = Color(0xFF15262C),
    superficieElevada = Color(0xFF1D323A), contorno = Color(0xFF2F4851), contornoCampo = Color(0xFF548393),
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
| **P0: identidad esencial para la demo** | Tema Bosque claro y oscuro (con `contornoCampo` y la prueba de contraste nueva); fuentes locales Figtree y Fraunces estática; Inicio con el Claro; la intención como protagonista; chips y superficies; jerarquía de acciones; estados vacíos; Llegada con anillo, vibración y anuncio accesible; iconos principales (brote, crestas, etiqueta NFC, anillo de llegada, disco de luz). Logo e ícono de Android solo si existe una versión aprobada. Tareas 19.1 a 19.8. |
| **P1: variedad y refinamiento** | Paisajes Mar, Páramo y Atardecer; selector de paisaje (opción separada del tema); búsqueda de apps; mejoras del onboarding; refinamiento del Historial; iconos propios restantes. Tareas 19.9 a 19.18. |
| **P2: profundidad** | Reflexión semanal opcional (STRETCH, D29); agrupación avanzada del Historial por día; cambio a 4 destinos (solo después de la entrega y con prueba de usabilidad, D30). Tareas 19.19 a 19.21. |

**Línea de corte si falta tiempo** (se recorta en este orden, de lo primero a lo último): P2 completo (reflexión semanal, agrupación avanzada del Historial, 4 destinos); iconos propios restantes; refinamiento del Historial; mejoras del onboarding; búsqueda de apps; paisajes Atardecer, Páramo y Mar; selector de paisaje. P0 no se recorta, y la cadena central nunca se sacrifica por el diseño.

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

## 17. Decisiones del propietario

### 17.1 Aprobadas el 28 nov 2026 (registradas en `decisions.md`, D26 a D31)

1. D26: la paleta Bosque reemplaza a D25 (SUPERADA, historial). Verde = acción y estado activo; violeta = solo Intención; `contornoCampo`; indicador de navegación decorativo; política de contraste.
2. D27: Figtree y Fraunces estática, empaquetadas en local bajo SIL OFL 1.1, sin fuentes descargables ni dependencia nueva.
3. D28: los paisajes son una opción separada del tema; se guardan, se aplican en vivo, no afectan la lógica; Bosque predeterminado; sin selector libre de color; sin colores dinámicos.
4. D29: reflexión semanal STRETCH, P2, apagada por defecto, no se construye ahora.
5. D30: la navegación mantiene 5 destinos; el cambio a 4 es P2, después de la entrega y con prueba de usabilidad.
6. D31: fases P0, P1 y P2 (sección 16).

### 17.2 Siguen PENDIENTES (NO aprobadas; no se aplican)

1. (Resuelto: Llegada / Arrival se aprobó y se aplicó el 28 nov 2026, F12; ya no está pendiente.)
2. Cambios de cadenas a sentence case.
3. "Watched apps" en inglés (hoy "Observed apps").
4. Colapsar el Historial con "×N" (recomendado: no; cada Invitación y cada Llegada es una entrada).
5. Icono de detección como disco de luz en lugar de ojo (el ojo ya está prohibido; el disco es la opción conservadora por defecto; elección del agente, pendiente de revisión).
6. Mostrar la intención en la tarjeta de Llegada (NO se muestra: se conserva el comportamiento actual).
7. Intención fijada en Inicio (no se construye; Inicio muestra la intención activa creada más recientemente).
8. Logo, splash e ícono adaptativo (RESUELTO: aprobados el 1 dic 2026, D33; símbolo C en `branding/`).
9. Excepción de palabras prohibidas ("no bloquea nada" y "límites diarios").
10. Etiqueta de alcance (MVP o STRETCH) de los elementos P1.
11. Contrato de la Invitación y tarjeta de Llegada de unos 3 s con TalkBack: se mantienen como están.
12. Rato MVP (D32): D32-N1 a D32-N17 (`decisions.md` 4.15, `docs/rato-reconciliation.md`). Aprobados el 28 nov 2026 (N8 y N9 cambiaron frente a la recomendación). No cambia ningún texto ni comportamiento construido hasta que se implemente cada fase. **Conflicto reconciliado:** la regla "sin botón relleno en Inicio con la detección activa" se entiende como "sin acción primaria rellena"; el tonal "Empezar un rato" no es primaria.

Las decisiones D2, D10, D12 y D17 siguen ABIERTAS.
