# Implementation Plan: landing de FUGA

## Overview

Este plan convierte `requirements.md` (D-L1 a D-L7) y `design.md` en tareas de código para la landing de FUGA, subproyecto Astro estático en `landing/`. Tiene dos grupos:

- **P0 (tareas 1 a 16):** la landing construible para la revisión visual del propietario. Termina con una parada obligatoria.
- **P1 (tareas 17 a 23):** **iniciado por aprobación escrita del propietario (D-L9, 2 dic 2026), con prioridad visual.** Se implementa primero la narrativa de "Cómo funciona" (17.1 a 17.5) y se para en 17.6 para su revisión visual; el resto (18 a 23) sigue después de esa aprobación.
- **P2:** fuera de alcance (ver al final).

Estrategia de pruebas: el diseño tiene una sección "Correctness Properties" con 8 propiedades. Se implementan con `node --test` y generadores escritos a mano con semilla fija (sin `fast-check` ni otra dependencia), mínimo 100 iteraciones por propiedad, más los casos límite del diseño. Cada subtarea de propiedad está marcada como opcional con `*` según la convención de la plantilla y se coloca justo después del código que prueba. Las pruebas unitarias de cada módulo se escriben antes del módulo, dentro de la misma tarea de implementación.

Lo demás (marcado, CSS, textos) se valida con el Verificador (`npm run check`) y con revisión manual; no se añaden pruebas basadas en propiedades donde no aplican.

## Restricciones de P0 (aplican a todas las tareas 1 a 16)

- **Sin commits, push, tags ni Releases** durante P0. Todo queda como cambios sin confirmar en el árbol de trabajo (R18.9).
- **No tocar** el código de la app (`app/`, `domain/`, `demo-feed/`), el keystore, los APK, el tag `v1.0.0` ni la Release `v1.0.0` (R18.10).
- Los textos en inglés los redacta el implementador y quedan **pendientes de revisión del propietario** (D-L3). Marcarlo en el README.
- El CTA de descarga permanece en **"Próximamente"** (`release.json` vacío salvo `minAndroid`). Sin `href` ni URL inventada (R12).
- Las Ranuras_Captura permanecen **pendientes** (`media.json` con rutas vacías). No se crean capturas ni maquetas de pantallas de la app (R10.14).
- `site` y `base` quedan **sin definir** en `astro.config.mjs` (D-L5). Sin `canonical` ni `hreflang`. Todas las rutas internas pasan por `withBase()`.
- Entorno fijado: **Node 24.12.0 y npm 11.6.2** (D-L6). `.nvmrc` con `24.12.0` y `engines.node` `>=24.12.0`.
- **Favicon** sobre fondo sólido `#0E1B20` con el símbolo C de dos tintas centrado, como máximo 70 % del lado, nunca transparente (D-L2, R6.8). Esto sustituye a la nota "sin fondo / Q2 pendiente" de `design.md`, que quedó superada por D-L2; no hay que preguntar de nuevo.
- **Disco de luz del Claro** en `--intencion` (`#5A48A6` día, `#BBA9F0` noche), sin otros colores (D-L1).
- Texto de "Qué es FUGA" **literalmente el aprobado** (D-L4, R9.1). No usar el texto de `landing-design.md` 8.2.
- Títulos SEO **los aprobados** (D-L7): ES "FUGA: app para Android que te ayuda a volver a lo importante" (60) y EN "FUGA: an Android app to help you come back to what matters" (58).
- **Fuentes:** servir los TTF que ya existen en `app/src/main/res/font/` (`figtree_regular.ttf`, `figtree_medium.ttf`, `figtree_semibold.ttf`, `fraunces_soft_regular.ttf`) copiados a `landing/public/fonts/`, y las licencias de `app/src/main/assets/licenses/OFL-Figtree.txt` y `OFL-Fraunces.txt` copiadas a `landing/public/licenses/`. Solo se copia; los archivos de `app/` no se modifican. `@font-face` declara `format('truetype')`. La conversión a WOFF2 es P1 y requiere aprobación.
- No añadir dependencias fuera de `astro`, `@astrojs/check` y `typescript`. Los módulos `node:test`, `node:zlib`, `node:crypto`, `node:fs` son del núcleo de Node.
- No ejecutar `npm run dev` ni `npm run preview` en primer plano. Solo `preview` en segundo plano en el punto de parada (tarea 16).
- No modificar `.kiro/hooks/scripts/check-privacy.ps1` ni el hook `privacy-check` (R18.8).
- Codificación: todos los archivos de texto en UTF-8 **sin BOM**. Tras escribir archivos con tildes, buscar corrupción (`?` entre letras, U+FFFD, `Ã`).
- Si `scripts/*.mjs` o las pruebas importan `src/lib/*.ts` directamente, verificar en la tarea 3.1 que Node 24.12.0 lo admite (eliminación de tipos, solo sintaxis borrable y extensión `.ts` en los imports relativos). Si no funciona, escribir las funciones puras de `src/lib/` en `.js` con JSDoc y tipos en `types.ts`, sin cambiar su comportamiento.

## Tasks

### P0: landing construible para la revisión del propietario

- [x] 1. Estructura del subproyecto
  - [x] 1.1 Verificar el punto de partida y crear los archivos de configuración de `landing/`
    - Antes de escribir: ejecutar `node -v` y `npm -v` (esperado 24.12.0 y 11.6.2; si difieren, registrarlo en el README), `git ls-files landing` y `git status --short landing`; registrar qué archivos de referencia (`landing-design.md`, `escena-dia.svg`, `escena-noche.svg`, `referencia-escena.png`) tienen seguimiento (R18.2). No moverlos ni copiarlos a `public/`.
    - Crear `landing/package.json` (scripts: `dev`, `build` = `astro check && astro build`, `preview`, `check` = `node scripts/check.mjs`, `test` = `node --test tests/`; `engines.node` `>=24.12.0`, `engines.npm` `>=11.6.2`, `packageManager` `npm@11.6.2`; dependencias solo `astro`, `@astrojs/check`, `typescript`), `.nvmrc` con exactamente `24.12.0`, `tsconfig.json` (estricto, `allowImportingTsExtensions`), `astro.config.mjs` según el diseño (`output: 'static'`, `site` y `base` sin definir con el comentario de GitHub Pages `/FUGA`, `trailingSlash: 'always'`, `build.inlineStylesheets: 'never'`, `i18n` es/en con `prefixDefaultLocale: false`) y `landing/.gitignore` (`node_modules/`, `dist/`, `.astro/`).
    - `npm run build` NO ejecuta `npm run check` (R19.8).
    - Comprobar con `git check-ignore -v`: `landing/node_modules/x`, `landing/dist/x` y `landing/.astro/x` ignorados (código 0); `landing/package.json`, `landing/src/x`, `landing/public/x`, `landing/README.md`, `landing/.gitignore` y los cuatro archivos de referencia no ignorados (código 1); `.kiro/specs/fuga-mvp/requirements.md` no ignorado. Solo si `landing/.gitignore` no basta, añadir al `.gitignore` raíz entradas que empiecen por `/landing/` (R18.1).
    - Buscar la cadena `landing` en `settings.gradle*` y en todos los `build.gradle*`: debe dar 0 coincidencias; no editarlos.
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.7, 1.11, 1.12, 18.1, 18.2, 18.3, 18.4, 18.5_

  - [x] 1.2 Crear tipos, utilidad `withBase()` y archivos de datos
    - Crear `src/lib/types.ts` con `ReleaseConfig`, `MediaSlot`/`MediaConfig`, `ContactConfig`, `NegationEntry`/`NegationsConfig` e `I18nDict` tal como en el diseño.
    - Crear `src/lib/base.ts` con `withBase(path)` (devuelve `path` sin cambios mientras `base` sea `undefined`) y usarlo desde el primer componente que genere un `href`, `src` o `url()` interno.
    - Crear `src/data/release.json` (todos los campos vacíos o `null`, `minAndroid` `"10 (API 29)"`), `src/data/media.json` (cinco ranuras: `hero-inicio`, `paso-1`, `paso-2`, `paso-3` de tipo `foto`, `paso-4`; `dia` y `noche` vacíos; `alt` ES y EN), `src/data/contact.json` (todo vacío) y `src/data/negations.json` (lista inicial vacía; se rellena en las tareas 5.1 y 11.x con cada frase exacta).
    - Nota: la Lista_Negaciones del requisito se llama `src/i18n/negations.json` en el glosario y `src/data/negations.json` en el diseño. Usar la ruta del diseño (`src/data/`) y dejarlo anotado en el README.
    - _Requirements: 1.4, 1.12, 2.2, 12.1, 12.2, 13.6, 10.6, 17.3_

  - [x] 1.3 Primer build con páginas mínimas y scripts de prueba
    - Crear `src/pages/index.astro` y `src/pages/en/index.astro` con un `<html lang>` y un `<h1>` provisional (se reemplazan en la tarea 12.1).
    - Ejecutar `npm install` y `npm run build` sobre un árbol sin `node_modules/` ni `dist/`: código 0, `dist/index.html` y `dist/en/index.html` existen, `astro check` sin errores ni advertencias.
    - Crear `tests/smoke.test.mjs` (leer `dist/index.html` y `dist/en/index.html`, comprobar existencia y atributo `lang`) y ejecutar `npm test`.
    - Si `npm run build` falla, el código de salida debe ser distinto de 0 y no se debe dar `dist/` por válido.
    - _Requirements: 1.5, 1.6, 2.1, 2.5, 19.7, 19.8_

- [x] 2. Checkpoint: el esqueleto compila
  - `npm run build` y `npm test` terminan con código 0 en un árbol limpio. `git status --short` solo muestra rutas bajo `landing/` (y, si fue necesario, una línea en `.gitignore`).
  - Ensure all tests pass, ask the user if questions arise.

- [x] 3. Módulos puros y pruebas basadas en propiedades (`src/lib/`)
  - [x] 3.1 Crear el generador pseudoaleatorio sembrado y verificar la importación de `.ts` desde Node
    - Crear `tests/helpers/prng.mjs`: LCG o mulberry32 con semilla fija configurable, y utilidades `int(min,max)`, `float(min,max)`, `pick(arr)`, `string(alphabet, maxLen)`, `bool()`. Cada prueba imprime su semilla al fallar para poder reproducirla.
    - Crear una prueba mínima que importe un `.ts` de `src/lib/` desde `tests/` con `node --test` y confirmar que Node 24.12.0 lo admite; si no, aplicar la alternativa descrita en las restricciones.
    - _Requirements: 19.7_

  - [x] 3.2 Implementar `src/lib/theme.ts` (`resolveTheme`, `discPosition`)
    - Escribir primero `tests/theme.unit.test.mjs` con los casos del diseño: `resolveTheme(null, 6)` = `dia`; `(null, 17.999)` = `dia`; `(null, 18)` = `noche`; `(null, 5.999)` = `noche`; `('noche', 12)` = `noche` con modo `noche`; valor guardado inválido (`'x'`, `''`) = automático; `discPosition('dia', 6)` = `t 0, x 172.8, y 115.2`; `discPosition('dia', 21)` = `t 0.25`; `discPosition('noche', 0)` con `t = 0.5`; posición por defecto sin JS (`t 0.5` = `x 720`, `y 115.2`).
    - Implementar ambas funciones como en el diseño (periodo de 12 h, `x = ancho·(0,12+0,76·t)`, `y = alto·(0,50−0,34·sen(π·t))`, `t` acotado a `[0,1]`). Sin DOM ni `Date` interno: la hora entra como parámetro.
    - _Requirements: 4.2, 4.3, 4.4, 5.7, 5.8, 5.9, 5.10_

  - [x]* 3.3 Escribir la prueba de propiedad para `resolveTheme`
    - **Property 1: Resolución de tema consistente con hora y valor guardado**
    - `tests/prop-theme-resolve.test.mjs`: ≥100 iteraciones con hora en `[0,24)` y valores guardados `'dia'`, `'noche'`, `null` y cadenas arbitrarias; más los límites 5.999, 6, 17.999, 18, 0 y 23.999.
    - **Validates: Requirements 4.2, 4.3, 4.4**

  - [x]* 3.4 Escribir la prueba de propiedad para `discPosition`
    - **Property 2: La posición del disco permanece dentro del lienzo y es continua en los bordes de periodo**
    - `tests/prop-disc-position.test.mjs`: ≥100 iteraciones para ambos temas y hora en `[0,24)`: `t` en `[0,1]`, `x` en `[172.8, 1267.2]`, `y` en `[115.2, 360]`; caso explícito `('dia', 21)` con `t = 0.25`. Revisar la frontera del módulo 12 (hora exactamente igual al fin del periodo) y documentar el comportamiento observado en la prueba.
    - **Validates: Requirements 5.7, 5.8, 5.9**

  - [x] 3.5 Implementar `src/lib/i18n.ts` (`diffKeys`, `findEmpty`)
    - Escribir primero `tests/i18n.unit.test.mjs`: `diffKeys({a:{b:"x"}}, {a:{}})` informa la clave `a.b` faltante en el segundo; árboles iguales devuelven lista vacía; `findEmpty` detecta `""` y `"   "` con la ruta de la clave.
    - Implementar recorrido recursivo de rutas de clave (`a.b.c`) y la forma del mensaje con el archivo donde falta.
    - _Requirements: 2.2, 2.3, 2.4_

  - [x]* 3.6 Escribir la prueba de propiedad para `diffKeys`
    - **Property 3: Paridad de claves i18n es simétrica y detecta cualquier divergencia**
    - `tests/prop-i18n-parity.test.mjs`: generador de árboles anidados (profundidad ≤4, claves de un alfabeto pequeño para provocar colisiones), ≥100 pares; incluir `a === b`, y pares formados quitando o renombrando una clave de una copia. Comprobar la simetría entre `diffKeys(a,b)` y `diffKeys(b,a)`.
    - **Validates: Requirements 2.3**

  - [x] 3.7 Implementar `src/lib/release.ts` (validación de URL, `sha256`, `tamanoMB`, estado del CTA)
    - Escribir primero `tests/release.unit.test.mjs`: `apkUrl` válida y `releaseUrl` vacía = "Próximamente"; ambas `https://` válidas = habilitado; `http://x`, `ftp://x`, `https://` sin host, `https://a b` = inválidas; `sha256` de 63 y de 65 caracteres inválido, de 64 mixto mayúsculas/minúsculas válido; `tamanoMB` `0`, `-1`, `NaN`, `"12"` inválidos, `12.5` válido, `null` ausente.
    - Implementar `isHttpsUrl(s)`, `normalizeSha256(v)`, `normalizeSizeMB(v)` (resultados `valor`, `ausente`, `inválido`) y `parseReleaseConfig(raw)` que devuelve `{ value, errors }` y degrada sin lanzar excepciones. Esta lógica la reutiliza el Verificador (tarea 13).
    - _Requirements: 12.3, 12.5, 12.6, 12.7, 12.9, 16.6_

  - [x]* 3.8 Escribir la prueba de propiedad para la validación de URL
    - **Property 8: Validación de URL acepta únicamente `https://` bien formadas**
    - `tests/prop-url.test.mjs`: ≥100 combinaciones de esquema (`https`, `http`, `ftp`, vacío, ausente), host (válido, vacío, con espacios) y ruta arbitraria; aceptar si y solo si el esquema es `https`, el host no es vacío y no hay espacios internos.
    - **Validates: Requirements 12.6, 16.6**

  - [x]* 3.9 Escribir la prueba de propiedad para el estado del CTA
    - **Property 5: Validación de Config_Release determina el estado del CTA de forma determinista**
    - `tests/prop-cta-state.test.mjs`: ≥100 combinaciones de `apkUrl` y `releaseUrl` (vacío, `https://` válida, no vacía inválida); "habilitado" si y solo si ambas son válidas; ninguna combinación lanza excepción. Verificar además que el destino del enlace es `releaseUrl` y nunca `apkUrl`.
    - **Validates: Requirements 12.3, 12.5, 12.6**

  - [x]* 3.10 Escribir la prueba de propiedad para `sha256` y `tamanoMB`
    - **Property 6: Campos numéricos/hash inválidos o vacíos se omiten sin excepción**
    - `tests/prop-release-fields.test.mjs`: ≥100 valores de `sha256` (vacío, 64 hex válidos en mayúsculas/minúsculas, cadenas arbitrarias de otras longitudes o con caracteres no hex) y de `tamanoMB` (`null`, positivos finitos, `0`, negativos, `NaN`, `Infinity`, cadenas); resultado `valor`, `ausente` o `inválido` según la regla, sin excepciones.
    - **Validates: Requirements 12.7, 12.9**

  - [x] 3.11 Implementar `src/lib/palabras.ts` (detección de Palabras_Prohibidas con Lista_Negaciones)
    - Escribir primero `tests/palabras.unit.test.mjs`: "límites diarios" permitido (excepción 17.5); "racha" fuera de una frase listada = fallo; "RACHA", "Racha" y "rachá" (normalización NFD sin marcas) = fallo; formas flexionadas (`bloquea`, `bloqueado`, `restricción`, `streaks`, `blocked`); coincidencia solo por palabra completa ("bloqueador" no debe coincidir con `bloquear` si la regla es por palabra completa; fijar y documentar el comportamiento); "punto de luz" permitido y "puntos" como recompensa = fallo; "debes"/"must" sin excepción salvo clave registrada; frase exacta de la Lista_Negaciones en el idioma correcto = 0 ocurrencias.
    - Implementar la función con normalización NFD, listas ES/EN del criterio 17.4, la Lista_Negaciones (`lang`, `key`, `phrase`) y el formato de mensaje (archivo, clave o línea, palabra).
    - _Requirements: 17.3, 17.4, 17.5, 17.6, 17.7_

  - [x]* 3.12 Escribir la prueba de propiedad para Palabras_Prohibidas
    - **Property 4: Detección de Palabras_Prohibidas es invariante a mayúsculas y tildes, y respeta la Lista_Negaciones**
    - `tests/prop-forbidden.test.mjs`: ≥100 textos generados insertando una palabra prohibida (variaciones de mayúsculas y tildes) en texto arbitrario que no coincide con ninguna negación; debe haber al menos una ocurrencia. Para cada frase de una Lista_Negaciones de prueba, 0 ocurrencias en esa frase exacta.
    - **Validates: Requirements 17.3, 17.4, 17.7**

  - [x] 3.13 Implementar `src/lib/symbol.ts` (comparación de símbolos contra `branding/`)
    - Escribir primero `tests/symbol.unit.test.mjs`: un SVG comparado consigo mismo = idéntico; cambio de un carácter = diferente; integración ligera: la geometría (`d=` de las rutas) de la copia en `src/` o `public/` coincide con la de `branding/fuga-symbol.svg` y `fuga-symbol-mono.svg` reales.
    - Implementar `compareSymbol(a, b)` sobre la geometría y los colores del archivo de dos tintas; para la variante monocroma, la única diferencia admitida es la tinta `var(--primario)` (R6.1).
    - _Requirements: 6.1, 6.10_

  - [x]* 3.14 Escribir la prueba de propiedad para la comparación de símbolos
    - **Property 7: La comparación de identidad de los SVG de símbolo es reflexiva y detecta cualquier divergencia de un byte**
    - `tests/prop-symbol.test.mjs`: ≥100 contenidos SVG generados y modificaciones de un solo carácter; reflexividad (`c` contra `c` = idéntico) y detección (`c` contra `c'` = diferente).
    - **Validates: Requirements 6.10**

- [x] 4. Tokens, estilos base y fuentes
  - [x] 4.1 Crear `src/styles/tokens.css`
    - Variables del Tema `dia` (valores de Bosque claro) y `noche` (Bosque oscuro) con los hex exactos de `visual-design.md` 3.2, más `--cresta-lejana` y `--cresta-media` (0,20/0,36 día; 0,14/0,26 noche), `color-scheme` por tema y valores por defecto `--disc-x: 720px`, `--disc-y: 115.2px` sin JS. Sin `data-tema` se aplica `dia`.
    - Transición de fondo y texto de 600 ms y la regla `prefers-reduced-motion: reduce` con duración 0.
    - Prueba primero: `tests/tokens.unit.test.mjs` lee el CSS y compara cada hex con la tabla de la sección 3.2 de `.kiro/steering/visual-design.md` (solo lectura) para los roles que ambos comparten.
    - _Requirements: 3.1, 3.2, 3.3, 4.12, 4.13_

  - [x] 4.2 Copiar fuentes y licencias, y crear `src/styles/base.css`
    - Copiar con `Copy-Item` los cuatro TTF desde `app/src/main/res/font/` a `landing/public/fonts/` y los dos `OFL-*.txt` desde `app/src/main/assets/licenses/` a `landing/public/licenses/`. Confirmar con hash que son idénticos a los de origen y que `app/` no cambió.
    - `base.css`: `@font-face` de Figtree 400/500/600 y Fraunces 400 con `format('truetype')`, `font-display: swap` y rutas por `withBase`-compatible (si `base.css` no puede usar `withBase`, declarar las rutas desde el layout con variables CSS o generarlas en `Base.astro`); reseteo; escala tipográfica (H1 `clamp(2.5rem, 6vw, 4.5rem)`, frase rotatoria `clamp(1.5rem, 3vw, 2.25rem)`, H2 `clamp(1.75rem, 3.5vw, 2.5rem)`, cuerpo 18/28, nota 13 mínimo); ancho máximo 1120 px y `max-width: 65ch` en texto; márgenes 20 px (<768) y 32 px (≥768); botones píldora de 56 px; superficies de 20 px; sin `box-shadow` ni `text-shadow`; sin `text-transform: uppercase` ni espaciado de letras ampliado; anillo de foco de 2 px `--primario` con offset 2 px; `scroll-margin-top` de las secciones (altura del encabezado + 16 px); sin `backdrop-filter`; Fraunces solo en la clase de voz de la persona.
    - Medir el tamaño de los cuatro TTF (en disco) y anotarlo: si la carga inicial se acerca a 600 000 bytes, registrar en el Registro de Pendientes que la conversión a WOFF2 deja de ser opcional.
    - _Requirements: 3.4, 3.5, 3.6, 3.7, 3.8, 3.9, 3.10, 3.11, 7.4, 14.2, 14.3, 15.1, 17.12_

- [x] 5. Diccionarios y layout base
  - [x] 5.1 Escribir `src/i18n/es.json` y `src/i18n/en.json`
    - Todo texto visible, `alt`, `aria-label`, título y descripción meta en ambos archivos, con las mismas claves. Sentence case, sin `!` ni `¡`, sin emoji ni flechas, voz tranquila en segunda persona, vocabulario oficial (Rato/Stay, Llegada/Arrival, Observed apps; nunca Session ni Visit).
    - Textos obligatorios: H1 "Vuelve a lo que querías hacer." y su equivalente; subtítulo (app para Android, nota cuando una app se alarga, invita a volver a una intención tuya, ancla opcional a un lugar con etiqueta NFC, no bloquea nada); "Para Android 10 o superior" derivado de `minAndroid`; nota del dispositivo (probada en un solo dispositivo, Motorola Edge 60 Fusion, Android 16, según `README.md`); listas de frases de día y de noche (R8.7); "Qué es FUGA" con el texto de D-L4 literal y, opcionalmente, una cita que sea una de las frases de ejemplo; cuatro pasos de ≤160 caracteres sin verbos que asuman la actividad; aclaración "¿No tienes una etiqueta NFC? También puedes empezar un rato a mano."; titular "Todo se queda en tu teléfono." y hechos de privacidad (R11.2 a R11.8); cinco motivos de permiso de ≤25 palabras; textos del CTA ("Próximamente", "Descargar el APK", línea de que aún no hay APK publicado); pie ("Hecha con calma, para volver a lo importante.", "Hecha para Kiroween 2026", aviso de privacidad del sitio literal de R13.8); títulos y descripciones meta (títulos D-L7; descripciones ≤155 puntos de código, distintas por idioma); etiquetas del selector de tema (Automático por hora/Automatic by time, Día/Day, Noche/Night) y del idioma.
    - Cada afirmación factual lleva un identificador de Tabla_Fuentes. Registrar en `negations.json` cada frase exacta con palabra prohibida ("no te regaña ni te bloquea", "sin rachas, puntos ni metas", "no bloquea apps", etc.) con su idioma y clave.
    - Escribir primero `tests/i18n-files.test.mjs` (paridad con `diffKeys`, ninguna cadena vacía con `findEmpty`, ausencia de `!`/`¡`/emoji/`→`, longitud de títulos 1 a 60 y de descripciones 1 a 155 en puntos de código, ≤4 frases y sin dígitos en la sección "Qué es FUGA", sin las palabras prohibidas fuera de la Lista_Negaciones).
    - Marcar en `en.json`/README que el inglés está pendiente de revisión del propietario (D-L3).
    - _Requirements: 2.2, 2.3, 2.4, 8.1, 8.2, 8.3, 8.4, 8.7, 9.1, 9.2, 9.3, 9.4, 9.5, 9.6, 10.2, 10.3, 10.4, 11.1, 11.2, 11.3, 11.4, 11.5, 11.6, 11.7, 11.8, 12.3, 13.1, 13.2, 13.8, 15.5, 15.6, 17.1, 17.2, 17.3, 17.8, 17.10, 17.11, 17.16_

  - [x] 5.2 Crear `src/layouts/Base.astro`
    - `<html lang>` según la ruta; `<head>` con `charset`, `viewport`, `<title>` y `<meta description>` del diccionario, `<link rel="icon">` al favicon SVG (con `withBase`), `<meta name="theme-color">`, preload de como máximo dos fuentes (Figtree 400 y Fraunces 400), hoja de estilos como archivo propio.
    - Script anti-parpadeo en línea (constante única en el layout, con `try/catch` externo, que lee `localStorage['fuga-tema']`, calcula la hora y asigna `data-tema`, `data-modo`, `data-hora`), colocado antes del primer pintado.
    - CSP en `<meta http-equiv>`: `default-src 'self'; style-src 'self'; script-src 'self' 'sha256-…'; img-src 'self'; font-src 'self'; base-uri 'self'; form-action 'none'`, con el hash calculado con `node:crypto` a partir de la constante del script.
    - `canonical` y `hreflang` solo si `site` está definido; en P0 se omiten (condicional simple).
    - Enlace "Saltar al contenido" como primer elemento enfocable.
    - Prueba primero: `tests/base-head.test.mjs` sobre el HTML construido: hash del script en línea igual al declarado, ausencia de `canonical`/`hreflang`, un solo `<title>`, `lang` correcto en `/` y `/en/`.
    - _Requirements: 2.5, 2.8, 2.9, 4.1, 4.5, 4.6, 7.2, 15.5, 15.8, 15.9, 16.3, 16.4, 16.5_

- [x] 6. Selector de tema
  - [x] 6.1 Implementar `ThemeSelector.astro` y su script de cliente
    - Prueba primero: `tests/theme-selector.test.mjs` sobre el HTML construido (grupo de radio `fieldset` con tres `input[type=radio]` y etiquetas ES/EN, contenedor oculto por defecto y mostrado solo por script, nombre accesible del grupo).
    - Componente: tres opciones "Automático por hora", "Día", "Noche" (EN equivalentes); `localStorage` solo con la clave `fuga-tema` (valor `dia` o `noche`; "Automático" elimina la clave); todo acceso a `localStorage` en `try/catch` sin `console`; actualiza `data-tema`, `data-modo` y `<meta name="theme-color">` con el valor computado de `--fondo`; la elección se aplica en <100 ms; el estado activo lleva `checked` más un indicador de texto o icono además del color; el Tema `auto` no se reevalúa con la página abierta; script como archivo propio (sin `unsafe-inline`), reutilizando `resolveTheme`.
    - Sin JavaScript el selector no se muestra.
    - _Requirements: 4.5, 4.7, 4.8, 4.9, 4.10, 4.12, 4.13, 4.14, 4.15, 4.16, 14.6, 14.12, 16.10_

- [x] 7. Escena del Claro
  - [x] 7.1 Crear `ClaroScene.astro`
    - Prueba primero: `tests/claro-scene.test.mjs` sobre el HTML construido: un único `<svg>` con `viewBox="0 0 1440 720"`, `aria-hidden="true"`, sin `<title>`, sin `<desc>`, sin `<metadata>` ni `c2pa`, sin elementos enfocables, tamaño ≤12 KB sin comprimir, tres rutas de crestas con los puntos de control dentro de ±4 unidades de los de `escena-dia.svg` y `escena-noche.svg` (leídos desde `landing/`, solo lectura), entre 40 y 50 estrellas con `r` en `[1,1.8]` y opacidad en `[0.25,0.70]`, posiciones idénticas entre dos compilaciones, y colores solo con `var(--…)`.
    - Transcribir a mano la geometría y las estrellas fijas de los SVG de referencia (sin copiar el bloque `<metadata>`). Cielo con degradado de `--fondo` a la mezcla de 55 % `--fondo` y 45 % `--primario-suave`; disco de 30 de radio con resplandor de 260 de radio en `--intencion`; crestas lejana y media en `--primario` con `--cresta-lejana`/`--cresta-media`; cresta cercana en `--fondo`. Estrellas visibles solo con `data-tema="noche"` por CSS.
    - Altura de 70 vh con mínimo 520 px (≥768 px de ancho) y entre 55 vh y 65 vh en móvil. Ancho completo sin barra horizontal. Sin animación continua ni parpadeo de estrellas.
    - Los únicos degradados de toda la landing son el cielo y el resplandor de esta escena.
    - _Requirements: 5.1, 5.2, 5.3, 5.4, 5.5, 5.6, 5.10, 5.12, 5.13, 5.14, 5.16, 17.15_

  - [x] 7.2 Script de cliente del disco de luz
    - Prueba primero: reutilizar las pruebas de `discPosition` (3.2 a 3.4) y añadir un caso de integración que cargue el script con un DOM simulado mínimo (sin dependencias) para comprobar que asigna `--disc-x`/`--disc-y` por propiedades del DOM (nunca atributos `style` en el HTML servido).
    - Leer `data-tema` y `data-hora`/la hora actual, calcular con `discPosition`, aplicar la posición, y animar el cambio de tema en 600 ms con la misma curva que los colores (si `@property` no es uniforme, interpolar con `requestAnimationFrame`). Con `prefers-reduced-motion: reduce`, saltar directo a la posición final. Si falla, dejar los valores por defecto (`t = 0,5`).
    - _Requirements: 5.7, 5.8, 5.9, 5.10, 5.11, 5.15, 16.14_

- [x] 8. Checkpoint: tema y escena del Claro
  - `npm run build` y `npm test` terminan con código 0. Revisar el HTML generado: un solo `<svg class="claro-scene">`, hash CSP coincidente, selector de tema presente.
  - Ensure all tests pass, ask the user if questions arise.

- [x] 9. Símbolo, encabezado y navegación
  - [x] 9.1 Componentes del símbolo y favicon
    - Prueba primero: extender `tests/symbol.unit.test.mjs` para comparar con `compareSymbol` los SVG usados en componentes y el favicon contra `branding/`.
    - Copiar literalmente `branding/fuga-symbol.svg` (noche, dos tintas) y `fuga-symbol-mono.svg` (día; única tinta aplicada `var(--primario)`); mostrar la variante según `data-tema` por CSS (un solo símbolo visible). Proporción 1:1 con margen libre ≥25 % del ancho, sin degradados, sombras, filtros, contornos, rotaciones ni texto superpuesto. `aria-hidden="true"` junto al texto "FUGA"; nombre accesible "FUGA" si está solo.
    - Crear `public/favicon.svg`: `<rect>` de fondo sólido `#0E1B20` más el símbolo de dos tintas (`#8ED1AA`, `#BBA9F0`) centrado dentro de un área central de como máximo 70 % del lado, geometría sin cambios, nunca transparente.
    - No referenciar `fuga-mark-concept.png` ni crear un wordmark gráfico (el wordmark "FUGA" es texto real en Figtree 600).
    - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 6.7, 6.8, 6.9, 6.10_

  - [x] 9.2 Implementar `Header.astro` y `LangSwitch.astro`
    - Prueba primero: `tests/header.test.mjs` (orden: símbolo y wordmark, anclas "Cómo funciona", "Privacidad" y "Descargar" que apuntan a `id` existentes, `ThemeSelector`, `LangSwitch`; `<header>`, `<nav aria-label>`; sin enlace al repositorio cuando `repoUrl` está vacío y sin hueco; con `repoUrl` válido, enlace con `rel="noopener noreferrer"`; `LangSwitch` apunta a `/en/` desde `/` y a `/` desde `/en/`, con `lang` y nombre nativo en cada opción).
    - Encabezado fijo con `color-mix(in srgb, var(--fondo) 90%, transparent)`, sin `backdrop-filter`; `scroll-margin-top` en las secciones destino; el selector de idioma es un enlace de ≥48×48 px, visible sin interacción previa, con texto accesible que nombra el idioma de destino, usando `withBase`.
    - _Requirements: 2.6, 7.1, 7.3, 7.4, 7.10, 7.11, 7.12, 14.10_

  - [x] 9.3 Implementar `MobileMenu.astro`
    - Prueba primero: `tests/mobile-menu.test.mjs` sobre el HTML construido (botón con `aria-expanded="false"`, ≥48×48 en CSS, enlaces de ancla y selector de idioma presentes en el HTML sin necesitar JavaScript).
    - Botón de menú de ≥48×48 px (<768 px) con `aria-expanded`; Escape cierra y devuelve el foco al botón; el foco entra al menú al abrirlo; el orden de foco coincide con el visual; activar un ancla cierra el menú; sin JavaScript, los enlaces de ancla y el selector de idioma quedan visibles sin abrir el menú; sin trampas de foco.
    - A 320 px caben en una sola fila el wordmark, las tres opciones del selector de tema y el botón de menú, con cada control ≥48×48 y sin desbordamiento horizontal.
    - _Requirements: 7.5, 7.6, 7.7, 7.8, 7.9, 14.6, 14.7_

- [x] 10. Héroe
  - [x] 10.1 Implementar `ScreenshotSlot.astro`
    - Prueba primero: `tests/screenshot-slot.test.mjs` con fixtures de `MediaSlot`: ambas rutas vacías = marcador "Captura pendiente"/"Screenshot pending" con borde discontinuo, identificador y contenido esperado en texto, sin simular elementos de pantalla; ambas definidas = dos `<img>` con `width`, `height`, `alt` en el idioma vigente, y ocultación por `data-tema` (nunca `prefers-color-scheme`); una sola definida = un `<img>` sin marcador; marco de teléfono (CSS propio) para `captura` y marco de proporción fija sin bisel para `foto`; `aspect-ratio` reservado; `loading="lazy"` fuera del primer viewport y ausente dentro de él.
    - _Requirements: 10.6, 10.7, 10.8, 10.9, 10.10, 10.11, 10.14, 15.3, 15.4_

  - [x] 10.2 Implementar `RotatingPhrase.astro` y su script
    - Prueba primero: `tests/rotating-phrase.test.mjs` sobre el HTML (primera frase como texto fijo, texto estático con las 5 frases para lectores de pantalla, `aria-live="off"`, altura reservada por CSS) y pruebas unitarias de la lógica de rotación con reloj simulado (4 s, máximo 6 cambios, queda la última, pausar y reanudar conservan los cambios restantes, `prefers-reduced-motion` = una sola frase y sin botón).
    - Frase en Fraunces; fundido de 300 ms; lista de día o de noche según el Tema; botón "Pausar"/"Reanudar" de ≥48×48 px con nombre accesible que cambia y operable con teclado; sin JavaScript, primera frase fija y sin botón; altura igual a la de la frase más larga calculada a 360 px y escala de fuente 200 % (cambio acumulado de diseño 0).
    - _Requirements: 8.7, 8.8, 8.9, 8.10, 8.11, 8.12, 8.13, 14.11_

  - [x] 10.3 Implementar `DownloadCta.astro`
    - Prueba primero: `tests/download-cta.test.mjs` con fixtures de `release`: vacío = `<span>` "Próximamente" sin `href`, `role`, `tabindex`, con opacidad 38 % solo en el control y una línea visible aparte (contraste ≥4,5:1) que explica que aún no hay un APK publicado; ambas URLs válidas = `<a>` "Descargar el APK" con `href` = `releaseUrl` (nunca `apkUrl`) y `rel="noopener noreferrer"`; URL inválida = sigue en "Próximamente"; versión, tamaño y SHA-256 con los comandos `Get-FileHash` y `sha256sum` y la nota de mayúsculas/minúsculas solo cuando los tres son válidos; omitir cada dato ausente sin marcadores de relleno; enlaces a `demoUrl` y `devpostUrl` solo si son `https://` válidas; sin insignia de Google Play, sin logotipo de Android, texto "Para Android".
    - En P0 solo se renderiza la variante "Próximamente" con la configuración real; las demás se prueban con fixtures.
    - _Requirements: 12.3, 12.4, 12.5, 12.6, 12.8, 12.9, 12.10, 12.11, 12.12, 12.14, 3.11_

  - [x] 10.4 Implementar `Hero.astro`
    - Prueba primero: `tests/hero.test.mjs` sobre el HTML construido (un único `<h1>` por página; orden en el DOM: `<h1>`, subtítulo, "Para Android 10 o superior" con la nota del dispositivo, CTA, frase rotatoria, ranura `hero-inicio`, Claro; "Para Android 10 o superior" derivado de `minAndroid`; el CTA "Próximamente" es la única acción primaria del héroe y las demás son secundarias o terciarias).
    - Componer el héroe en ese orden. Verificar que ningún texto es literal en el componente.
    - La comprobación de que todo cabe en 360×800 y 1280×720 sin desplazarse es revisión visual del propietario; registrar como "NOT VERIFIED" en el README.
    - _Requirements: 8.1, 8.2, 8.3, 8.4, 8.5, 8.6, 8.14, 8.15, 8.16, 3.11_

- [x] 11. Secciones de contenido y pie de página
  - [x] 11.1 Implementar `WhatIs.astro`
    - Prueba primero: `tests/whatis.test.mjs`: texto literal de D-L4 en ES; ≤4 frases por idioma, sin dígitos, sin los verbos de efecto del criterio 9.3 ("mejora", "reduce", "aumenta", "cura", "ayuda a concentrarte" y equivalentes EN), sin atribuir intención a otras apps; la cita opcional en Fraunces, sin comillas de testimonio, idéntica a una de las frases del héroe; cada afirmación lleva su identificador de Tabla_Fuentes; la Invitación se describe con exactamente tres acciones ("Ver opciones", "Más tarde", "Ahora no") y sin obligación; la Llegada se describe como cercanía a una etiqueta NFC, sin "leíste".
    - _Requirements: 9.1, 9.2, 9.3, 9.4, 9.5, 9.6, 9.7, 17.13, 17.16_

  - [x] 11.2 Implementar `HowItWorks.astro`
    - Prueba primero: `tests/how-it-works.test.mjs`: exactamente cuatro pasos numerados 1 a 4 apilados verticalmente desde 320 px; cada texto ≤160 caracteres; paso 4 sin verbos que asuman la actividad; aclaración del paso 3 presente; cuatro `ScreenshotSlot` (paso 3 de tipo `foto`) en estado pendiente con la configuración de P0; "Demo Feed" sin marcas de terceros.
    - _Requirements: 10.1, 10.2, 10.3, 10.4, 10.5, 10.15, 10.16_

  - [x] 11.3 Implementar `Privacy.astro`
    - Prueba primero: `tests/privacy.test.mjs`: titular "Todo se queda en tu teléfono."; los cinco hechos (R11.2); base de datos sin cifrar y pérdida al desinstalar; NFC no es mecanismo de seguridad y se guarda el SHA-256 del token; tabla con exactamente cinco filas (`PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`), cada motivo ≤25 palabras; nota del permiso interno `com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` que no figura como fila; NFC opcional y exención de batería voluntaria; la verificación indica leer los permisos declarados y NO la ruta "Ajustes → Apps → FUGA → Permisos"; con `repoUrl` vacío no hay enlace al manifiesto ni afirmación de código disponible y se deja solo la instrucción `aapt2 dump permissions`; con `repoUrl` válido aparece el enlace al `AndroidManifest.xml` de `:app`.
    - El componente y las pruebas no leen `app/src/main/AndroidManifest.xml` (R11.13); la tabla se redactó a mano a partir del manifiesto y del `README.md` en el momento de escribir esta tarea (lectura puntual, solo lectura).
    - _Requirements: 11.1, 11.2, 11.3, 11.4, 11.5, 11.6, 11.7, 11.8, 11.9, 11.10, 11.11, 11.12, 11.13_

  - [x] 11.4 Implementar `Footer.astro`
    - Prueba primero: `tests/footer.test.mjs` con fixtures: símbolo, "FUGA", frase de marca y "Hecha para Kiroween 2026" (solo texto, sin logo de Kiro/Kiroween); línea "Apache License 2.0" solo si existe `LICENSE` en la raíz del repositorio al construir (se omite sin error y se registra como Pendiente si no), enlazada a `LICENSE` solo con `repoUrl`; bloque de contacto solo con campos con valor (se omite entero, con su encabezado, si no hay ninguno; correo con `mailto:` sin formulario; sin el nombre de ejemplo de `landing-design.md`); un único aviso de privacidad del sitio; nombres Figtree y Fraunces con enlaces a `licenses/OFL-*.txt` que resuelven; versión solo si `version` tiene valor; todo enlace externo con `rel` que incluye `noopener` y `noreferrer`.
    - _Requirements: 13.1, 13.2, 13.3, 13.4, 13.5, 13.6, 13.7, 13.8, 13.9, 13.10, 13.11, 3.6_

- [x] 12. Ensamblaje de páginas
  - [x] 12.1 Componer `src/pages/index.astro` y `src/pages/en/index.astro`
    - Orden: enlace "Saltar al contenido", `Header`, `<main id>` con `Hero`, `WhatIs`, `HowItWorks`, `Privacy`, sección "Descargar" (`DownloadCta` ampliado) y `Footer`. Un único `<h1>`, un `<h2>` por sección sin saltos de nivel, cada `<section>` con `aria-labelledby`, `id` de ancla coherentes con el encabezado.
    - "Saltar al contenido" mueve el foco a `<main>` y desplaza la vista.
    - Prueba primero: `tests/pages.test.mjs`: `lang` y títulos por idioma, un `<h1>`, jerarquía de encabezados sin saltos, anclas con destino, ausencia de `style=` en el HTML servido, cero `<iframe>`, cero `<script src>` externos, enlaces internos que pasan por `withBase`.
    - Ejecutar `npm run build` y `npm test`.
    - _Requirements: 2.1, 2.7, 7.1, 7.2, 7.12, 14.8, 14.9, 16.1, 16.3, 1.12_

- [x] 13. Verificador (`npm run check`)
  - [x] 13.1 Crear el orquestador `scripts/check.mjs` y comprobaciones estructurales
    - Estructura modular: `scripts/check.mjs` (orquestador, formato de salida aprobado/fallido/pendiente por comprobación, código de salida 1 si algo obligatorio falla, mensaje "ejecuta `npm run build` primero" y código ≠0 si no existe `dist/`) y `scripts/checks/*.mjs` por grupo. Node puro, sin dependencias de red.
    - Comprobaciones: paridad y no vacíos de i18n (reutilizando `src/lib/i18n.ts`), independencia de Gradle (la cadena `landing` en `settings.gradle*` y `build.gradle*`), identidad de símbolos con `branding/`, validación de `release.json` (reutilizando `src/lib/release.ts`), rutas de `media.json` (existencia en disco) y listado de ranuras pendientes o parciales (INFO), y Tabla_Fuentes (cada id referenciado tiene fila; cada fila `Confirmada` tiene origen en `README.md`, `docs/delivery-state.md` o el manifiesto y el archivo existe).
    - Prueba primero (fixtures en `tests/fixtures/`): un id sin fila, una fila sin archivo de origen, una ruta de medio inexistente y una URL `http://` hacen fallar con el archivo y el campo en el mensaje.
    - _Requirements: 1.7, 2.3, 2.4, 6.10, 9.7, 9.8, 10.12, 10.13, 12.6, 12.7, 19.9, 19.10, 19.11_

  - [x] 13.2 Comprobaciones de contenido y estilo
    - Palabras_Prohibidas (módulo `src/lib/palabras.ts`) sobre `es.json`, `en.json` y los componentes; "FUGA" siempre en mayúsculas como nombre de producto ("Fuga" y "fuga" fallan salvo identificadores técnicos); ausencia de `!`, `¡`, `→`, `->` en botones/enlaces y de caracteres emoji (U+1F300 a U+1FAFF, U+2600 a U+27BF, U+FE0F, U+200D), con `!` limitado a los valores de los diccionarios; `linear-gradient`, `radial-gradient` y `backdrop-filter` solo dentro de `ClaroScene`; no `Session`/`Visit`/`Visita` como nombre del Rato o la Llegada; ausencia de `text-transform: uppercase`.
    - Prueba primero con fixtures: cada categoría tiene un caso que falla y uno que pasa, y los falsos positivos de `<!DOCTYPE>` y comentarios HTML no ocurren.
    - _Requirements: 17.2, 17.3, 17.7, 17.9, 17.11, 17.12, 17.15, 17.18_

  - [x] 13.3 Comprobación de contraste WCAG
    - Calcular la razón de contraste con la fórmula WCAG 2.x (luminancia relativa) leyendo `tokens.css`, en ambos Temas, para los pares de R3.12: texto 4,5:1 (`--texto`/`--fondo`, `--texto-suave`/`--fondo`, `--texto-suave`/`--superficie`, `--sobre-primario`/`--primario`, `--sobre-primario-suave`/`--primario-suave`, `--primario`/`--fondo` como texto, `--intencion`/`--fondo`) y 3:1 (`--primario`/`--fondo` como icono, foco o borde). El mensaje de fallo indica par y Tema.
    - Añadir el par del símbolo monocromo (`--primario` sobre `#F2F6F3`, ≥3:1) y el de la línea explicativa del CTA.
    - Prueba primero: valores conocidos (blanco/negro = 21:1; el par de `visual-design.md` 3.5 `primaryText_on_fondo` de Bosque claro ≈ 5,85:1) y un par que falla.
    - _Requirements: 3.12, 6.6, 12.3_

  - [x] 13.4 Comprobaciones de rendimiento, CSP, recursos y almacenamiento
    - Títulos 1 a 60 y descripciones 1 a 155 puntos de código, distintos ES/EN, con página, idioma y longitud en el mensaje; JavaScript total ≤15 360 bytes gzip con `node:zlib` (incluido el script en línea); carga inicial ≤600 000 bytes (HTML/CSS/JS en gzip; fuentes e imágenes en disco; sin `loading="lazy"`); cada `<img>` con `width` y `height`.
    - CSP presente en cada HTML con `default-src 'self'` y `style-src 'self'` y sin `'unsafe-inline'`/`'unsafe-eval'`; recalcular el hash del script en línea y compararlo; fallar si hay un script en línea sin hash.
    - Ningún recurso (`script`, `link`, `img`, `source`, `video`, `@import`, `url()`) con origen externo; sin `rel` preload/prefetch/preconnect/dns-prefetch/prerender hacia externos (se permiten los preload de fuentes propias); enlaces `<a>` externos solo con destino de `release.json` o `contact.json`; sin `<iframe>`; en el JS compilado, solo la clave `fuga-tema` en `localStorage` y ninguna referencia a `sessionStorage`, `indexedDB`, `document.cookie`, `navigator.geolocation` ni identificadores del navegador.
    - Prueba primero con fixtures de `dist/` mínimos que violen cada regla.
    - _Requirements: 15.1, 15.2, 15.3, 15.5, 15.6, 15.7, 15.10, 16.1, 16.2, 16.4, 16.5, 16.6, 16.7, 16.8, 16.9, 16.10, 16.12, 16.13_

  - [x]* 13.5 Pruebas del Verificador sobre la landing real
    - `tests/check-integration.test.mjs`: tras `npm run build`, ejecutar `node scripts/check.mjs` y comprobar código de salida 0 con la configuración de P0 (release, media y contacto vacíos); con `dist/` ausente, código ≠0 y el mensaje esperado; cada comprobación imprime un resultado individual.
    - _Requirements: 19.9, 19.10, 19.11_

- [x] 14. README de `landing/`
  - [x] 14.1 Escribir `landing/README.md` (en español, comandos para Windows PowerShell)
    - Las 15 secciones del diseño: qué es y que es independiente del APK; requisitos (Node 24.12.0, npm 11.6.2, `.nvmrc`); comandos con qué hace cada uno y resultado esperado (`npm install`, `npm run dev`, `npm run build`, `npm run preview`, `npm run check`, `npm test`) con la nota de que `dev` y `preview` son procesos de larga duración que lanza el propietario y detiene con Ctrl+C, y el orden build → check; activar la descarga (`release.json`); añadir capturas (`media.json` y `public/media/`); contacto (`contact.json`); tema (hora local, `fuga-tema`, no usa `prefers-color-scheme`, `auto` no se reevalúa con la página abierta, conflicto C4); `site` y `base` (estado actual y cómo activarlos para GitHub Pages `/FUGA`); fuentes (TTF, licencias OFL, procedimiento manual de conversión a WOFF2 con fontTools como pendiente); Registro de Pendientes (Release, APK, versión, tamaño, SHA-256, video, Devpost, capturas, contacto, licencia si falta, URL del sitio, WOFF2, medición con Lighthouse, ancho de las 16 combinaciones si no se verificó) indicando qué marcador lo muestra; aviso de que el inglés está pendiente de revisión del propietario (D-L3); procedimiento de accesibilidad manual con la tabla de resultados por Tema e idioma marcando "no verificada" lo no hecho; regla de mantenimiento de la tabla de permisos; alcance P1/P2 bajo "documentado, no construido"; higiene (qué se versiona, qué se ignora, alcance de `check-privacy.ps1`); justificación de cada dependencia.
    - Registrar la nota de la ruta de `negations.json` (`src/data/`).
    - _Requirements: 1.3, 1.11, 1.12, 2.10, 4.17, 11.13, 12.2, 13.4, 14.17, 15.11, 17.17, 18.6, 18.7, 19.1, 19.2, 19.3, 19.4, 19.5, 19.6_

  - [x] 14.2 Añadir la Tabla_Fuentes al README
    - Columnas: identificador, texto ES, texto EN, archivo de origen, ubicación en el archivo, estado (`Confirmada` o `Pendiente`). Una fila por cada afirmación factual de "Qué es FUGA" y de privacidad (no bloquea apps; sin rachas, puntos ni metas; sin permiso `INTERNET`; sin cuenta ni correo; la Invitación sin sonido ni vibración verificada en el Motorola Edge 60 Fusion según `docs/delivery-state.md`; los cinco permisos; NFC opcional; SHA-256 del token; base de datos sin cifrar; copias y transferencia excluidas; probada en un solo dispositivo; "Try it without an NFC tag"; licencia Apache 2.0). Leer solo `README.md`, `docs/delivery-state.md` y el manifiesto para fijar origen y ubicación; marcar `Pendiente` lo que no se pueda respaldar.
    - Ejecutar `npm run check` y confirmar que la Tabla_Fuentes pasa.
    - _Requirements: 9.4, 9.5, 9.7, 9.8, 9.9, 11.2_

- [x] 15. Checkpoint: todas las secciones
  - `npm run build`, `npm test` y `npm run check` terminan con código 0. Revisar la salida del Verificador (ranuras pendientes listadas, sin fallos).
  - Ensure all tests pass, ask the user if questions arise.

- [x] 16. Checkpoint final de P0 y parada para la revisión visual del propietario
  - [x] 16.1 Crear `scripts/check-widths.mjs` (comprobación de las 16 combinaciones)
    - Usar un navegador sin interfaz ya instalado en el equipo (Edge o Chrome; buscar en las rutas habituales con `Get-Command`/`Test-Path`), controlado con el protocolo de depuración y el `WebSocket` global de Node 24, sin dependencias nuevas. Para 320, 360, 768 y 1280 px de ancho, Temas `dia` y `noche` (fijados con `localStorage['fuga-tema']` antes de cargar) y rutas `/` y `/en/`, comprobar `document.documentElement.scrollWidth <= document.documentElement.clientWidth`.
    - El script no se ejecuta en `npm run check` (necesita el servidor de `preview`); el README documenta cómo lanzarlo.
    - Prueba primero: una prueba con una página fixture que desborda a propósito debe fallar.
    - Si no hay navegador disponible: no escribir nada más, registrar "NOT VERIFIED" y la lista de las 16 combinaciones en el README (Registro de Pendientes).
    - _Requirements: 19.13, 19.14_

  - Pasos del checkpoint (ejecutar en este orden y registrar cada resultado en el README bajo "Estado de P0"):
    - `npm run build` y `npm run check` con código 0 (R19.7, R19.9).
    - Comprobación de las 16 combinaciones de ancho con un navegador ya instalado (`npm run preview` en segundo plano con `control_pwsh_process` y `check-widths.mjs`), o registrar "NOT VERIFIED" con la lista (R19.13, R19.14).
    - `git status --short` y `git diff --stat`: solo rutas bajo `landing/`, `.kiro/specs/fuga-landing/` y, si fue necesario, una línea `/landing/…` en el `.gitignore` raíz. `git log` sin commits nuevos. Cualquier otra ruta es un error que se corrige antes de seguir (R1.9, R18.9, R18.10).
    - `.kiro/hooks/scripts/check-privacy.ps1` debe imprimir `privacy-check: OK.` con código 0. Si marca un archivo de `landing/`, informar al propietario del archivo y del patrón sin modificar el script ni el hook (R18.7, R18.8).
    - Confirmar que la app Android no se ve afectada: la búsqueda de `landing` en `settings.gradle*` y en los `build.gradle*` da 0 coincidencias y los archivos de `app/`, el keystore y los APK no cambiaron (`git status` limpio fuera de `landing/` y de la spec). Opcionalmente, `gradlew :app:assembleDebug` con código 0 y 0 entradas del APK que provengan de `landing/` (R1.7, R1.8).
    - Registrar como "NOT VERIFIED", con el motivo, todo lo que no se pudo hacer: revisión visual, Lighthouse, lector de pantalla, dispositivo móvil real, ajuste al primer viewport de 360×800 y 1280×720, y la revisión del inglés (R19.15).
    - Buscar corrupción de acentos en todo `landing/` y en `.kiro/specs/fuga-landing/` (`?` entre letras, U+FFFD, `Ã`) y confirmar UTF-8 sin BOM.
    - Dejar `npm run preview` corriendo en segundo plano (`control_pwsh_process`, `cwd` = `landing`) y dar al propietario las URLs locales de `/` y `/en/` y el comando para detenerlo.
    - **DETENERSE.** No iniciar P1. Esperar la aprobación visual escrita del propietario (R19.16). No hacer commit, push ni tag. No publicar la landing (R19.17).
    - _Requirements: 1.7, 1.8, 1.9, 18.7, 18.8, 18.9, 18.10, 19.7, 19.9, 19.12, 19.13, 19.14, 19.15, 19.16, 19.17_

### P0-R: revisión visual del héroe (D-L8)

> **Orden de ejecución:** estas tareas (24 a 33) se ejecutan **ANTES de P1**. P0 quedó reabierto por la revisión visual del propietario (D-L8, 2 dic 2026). **P1 (tareas 17 a 23) sigue BLOQUEADO** hasta que el propietario apruebe por escrito el resultado de esta revisión (R19.16, R19.18). Las restricciones de P0 siguen vigentes: sin commit, push, tag ni Release; sin tocar `app/`, keystore, APK ni `v1.0.0`; CTA en "Próximamente"; ranuras pendientes; `site`/`base` sin definir; el inglés sigue pendiente de revisión del propietario (D-L3). Referencias de diseño: `design.md`, "Hero composition (D-L8)". Las tareas 1 a 16 no se modifican: donde un cambio sustituye algo ya construido (por ejemplo el grupo de radios o `MobileMenu`), se hace dentro de estas tareas.

- [x] 24. Posición del disco en la caja del héroe
  - [x] 24.1 Crear `src/lib/hero.ts` (`pxToViewBox`, `heroDiscPosition`)
    - Prueba primero: `tests/hero-lib.unit.test.mjs` con los ejemplos del diseño: `heroDiscPosition('dia', 12, 1280, 720, 'desktop')` da `px.x = 998,4` y `px.y = 115,2`; `'mobile'` a 360 de ancho da `x = 230,4` e `y = 96`; `pxToViewBox(998.4, 115.2, 1280, 720)` da `x = 1078,4` e `y = 115,2`; `t` igual al de `discPosition`.
    - Implementar ambas funciones puras como en el diseño (escritorio: `x = vw·(0,66+0,24·t)`, `y = vh·(0,44−0,28·sen(πt))`; móvil: `x = vw·(0,50+0,28·t)`, `y = 136−40·sen(πt)` en px; conversión con `s = max(vw/1440, vh/720)` y desplazamientos `ox`, `oy` de `slice`). Sin DOM ni `Date`. No cambiar `discPosition` ni `resolveTheme`.
    - _Requirements: 5.7, 5.8, 5.9, 5.12, 20.2, 20.3_

  - [x] 24.2 Actualizar el script del disco y las posiciones por defecto sin JavaScript
    - Prueba primero: ampliar `tests/claro-scene.test.mjs` (o el test de integración del script) para comprobar que el script escribe `--disc-x`/`--disc-y` en unidades del `viewBox` por propiedades del DOM (nunca `style=` en el HTML servido), que usa `heroDiscPosition` con `layout` según `matchMedia('(min-width: 768px)')`, y que recalcula al cambiar de Tema y al redimensionar (`ResizeObserver` sobre `#hero`, sin bucle continuo de `requestAnimationFrame`); el redimensionado no anima y el cambio de Tema usa la transición de 600 ms.
    - En `tokens.css`: valores por defecto sin JS `--disc-x: 1080; --disc-y: 190` y, en `@media (max-width: 767px)`, `--disc-x: 800; --disc-y: 100`. Con `prefers-reduced-motion: reduce`, el disco salta a su posición final. Mantener el script como archivo propio compatible con la CSP (sin `unsafe-inline`).
    - _Requirements: 5.7, 5.10, 5.11, 5.15, 16.4, 16.5, 16.14_

  - [x]* 24.3 Escribir la prueba de propiedad para `heroDiscPosition`
    - **Property 9: El disco del héroe permanece en su zona y la conversión a unidades del viewBox es invertible**
    - `tests/prop-hero-disc.test.mjs` con el PRNG sembrado de `tests/helpers/prng.mjs`, ≥100 iteraciones: tema, hora en `[0,24)`, `vw` en `[320,2560]`, `vh` en `[560,1400]`; comprobar los rangos de `px` por disposición, `t` igual al de `discPosition` y la inversión de `pxToViewBox` con error ≤1e-6; casos límite: horas 6, 12, 17,999, 18 y 0, y `vw` 320 y 768.
    - **Validates: Requirements 5.7, 5.12, 5.17, 20.2, 20.3**

- [x] 25. Escena del Claro a sangre
  - [x] 25.1 Actualizar `ClaroScene.astro` y su CSS
    - Añadir el arco estático del símbolo C: un `<circle class="claro-arc">` de radio 64, `fill="none"`, trazo `--primario` al 40 %, 2,5 unidades, `stroke-dasharray="301.6 100.5"`, centrado en el disco por CSS (`cx`/`cy`), con la abertura orientada como la C de `branding/fuga-symbol.svg` (leer la orientación del archivo, no inventar el ángulo), entre el resplandor y el disco. Sin animación propia ni colores nuevos.
    - El SVG pasa a cubrir el Héroe completo (`position:absolute; inset:0 0 -1px 0; width:100%; height:calc(100% + 1px)`), con `z-index` 0 y el contenido a 1; el Héroe con `min-height: clamp(560px, 100svh, 900px)` y `background: var(--fondo)`. Crear la clase `.hero-velo` (`color-mix(in srgb, var(--fondo) 70%, transparent)`, radio 12 px, padding `8px 12px`, margen inline `-12px`, sin degradado, sombra ni desenfoque). No cambiar la geometría de las crestas.
    - _Requirements: 5.1, 5.3, 5.12, 5.17, 5.18, 20.1, 20.6_

  - [x] 25.2 Actualizar `tests/claro-scene.test.mjs`
    - Comprobar: sigue habiendo un único `<svg>` con `aria-hidden="true"` y sin `<title>`, `<desc>` ni `<metadata>`; ≤12 KB; exactamente un `<circle class="claro-arc">` con `fill="none"`, `stroke-opacity` 0.40 y colores solo con `var(--…)`; geometría de crestas en la tolerancia de ±4; `.hero-velo` definida en el CSS compilado sin `linear-gradient`, `box-shadow` ni `backdrop-filter`; los únicos degradados siguen siendo el cielo y el resplandor.
    - _Requirements: 5.1, 5.3, 5.13, 5.14, 17.15_

- [x] 26. Selector de tema de un solo botón
  - [x] 26.1 Crear `ThemeToggle.astro` y reemplazar `ThemeSelector.astro`
    - Prueba primero: reescribir `tests/theme-selector.test.mjs` (renombrar a `tests/theme-toggle.test.mjs`): un único `<button type="button">` de ≥48×48 px, tres iconos SVG en línea (auto, día, noche; sin emoji) de los que CSS muestra solo el de `data-modo`, `aria-label` con el modo vigente ("Tema: Día. Cambiar tema" / EN equivalente), `role="status"` oculto visualmente, contenedor oculto sin JavaScript, sin `style=`; lógica de ciclo `auto → dia → noche → auto` probada en una función pura.
    - Implementar el script de cliente como archivo propio (sin `unsafe-inline`; no se añade ningún hash nuevo): guarda `dia`/`noche` en `fuga-tema` o elimina la clave en "auto", todo en `try/catch` sin `console`; actualiza `data-tema`, `data-modo` y `<meta name="theme-color">`; aplica en <100 ms; anuncia el cambio en el `role="status"`. Eliminar `ThemeSelector.astro` y actualizar los imports; añadir las claves i18n necesarias en `es.json` y `en.json` (paridad).
    - _Requirements: 4.5, 4.7, 4.8, 4.9, 4.10, 4.12, 4.13, 4.14, 14.12, 16.4, 16.5, 16.10, 16.14_

- [x] 27. Encabezado simplificado
  - [x] 27.1 Simplificar `Header.astro` y `LangSwitch.astro`
    - Prueba primero: reescribir `tests/header.test.mjs`: exactamente tres controles enfocables en este orden (marca, idioma, tema); sin `<nav>`, sin `href="#…"`, sin `aria-controls`/`aria-expanded`, sin enlace al repositorio; `LangSwitch` muestra "EN"/"ES" en una caja de 48×48 px con `lang` de destino y `aria-label` completo ("Read in English" / "Leer en español") y apunta a la página equivalente.
    - Fondo `color-mix(in srgb, var(--fondo) 90%, transparent)` por defecto (sin JS y al desplazarse); un `IntersectionObserver` sobre un centinela de 1 px al inicio del Héroe pone `data-over-hero="true"` y CSS lo vuelve transparente solo con la página arriba del todo. Sin `backdrop-filter`. A 320 px caben los tres controles en una fila sin desbordar.
    - _Requirements: 2.6, 7.1, 7.3, 7.5, 7.6, 7.7, 14.10_

  - [x] 27.2 Eliminar `MobileMenu.astro` y mover anclas y enlace al repositorio al `Footer`
    - Prueba primero: reescribir `tests/mobile-menu.test.mjs` como `tests/no-mobile-menu.test.mjs` (no existe `MobileMenu`, ni `id="mobile-menu"`, ni `data-mobile-menu` en el HTML) y ampliar `tests/footer.test.mjs`: `<nav aria-label>` con "Cómo funciona", "Privacidad" y "Descargar" cuyos destinos existen; enlace al repositorio solo si `repoUrl` es una URL `https://` válida (con `rel="noopener noreferrer"`) y sin hueco si está vacío; los enlaces a las anclas llevan el foco y la vista a la sección sin quedar tapados (`scroll-margin-top` = altura del encabezado + 16 px).
    - Borrar `MobileMenu.astro` y su CSS/JS; actualizar `src/pages/index.astro` y `src/pages/en/index.astro`.
    - _Requirements: 7.1, 7.4, 7.8, 7.9, 7.10, 7.11, 13.11_

- [x] 28. Héroe recompuesto
  - [x] 28.1 Actualizar `es.json`, `en.json` y la escala tipográfica
    - Prueba primero: ampliar `tests/i18n-files.test.mjs`: paridad ES/EN, subtítulo del héroe ≤140 puntos de código, una sola oración, línea del CTA ≤60 caracteres, sin `!`, `¡`, emoji ni palabras prohibidas fuera de `negations.json`.
    - Claves nuevas o cambiadas: `hero.sub` ("FUGA te invita a volver a una intención tuya, sin bloquear nada." y su equivalente; registrar "sin bloquear nada" en `negations.json` en ES y su equivalente en EN), `hero.platform`, `hero.device`, `hero.ctaNote` ("Aún no hay un APK publicado."), `hero.phraseLabel` ("Una intención, con tus palabras"), etiquetas de `ThemeToggle` y `LangSwitch`, y el texto de las ranuras. Quitar del héroe cualquier texto de tarjeta o ranura. En `base.css`: H1 `clamp(2.75rem, 9vw, 6rem)`. Registrar en el README que el inglés sigue pendiente (D-L3).
    - _Requirements: 3.8, 8.1, 8.2, 8.3, 8.4, 12.3, 15.5, 17.3, 17.10, 17.11_

  - [x] 28.2 Recomponer `Hero.astro` y `RotatingPhrase.astro`
    - Prueba primero: reescribir `tests/hero.test.mjs` y `tests/rotating-phrase.test.mjs`: un único `<h1>`; orden en el DOM `<h1>`, `.hero__sub`, `.hero__meta`, `.hero__cta` (con su línea), `.hero__phrase`; el `<svg class="claro-scene">` es hijo directo del Héroe; sin `ScreenshotSlot`, `.phone-frame`, `<img>`, `<video>`, `<canvas>` ni `dashed` en el Héroe; CTA "Próximamente" como `<span data-cta="soon">` tonal sin `href`, sin clase `btn-primary` y sin relleno `--primario`; textos en `--texto-suave` o `--intencion` con `hero-velo`; la frase apila las cinco frases en una celda de rejilla (altura de la más larga, CLS 0), con fundido de 300 ms por `transition` (sin `@keyframes`), botón Pausar/Reanudar de 48×48 px y etiqueta encima; sin JS o con movimiento reducido, una sola frase y sin botón.
    - Maquetación: ≥768 px, rejilla de 12 columnas con el texto en 1–7 y la frase en 8–12 anclada sobre la cresta media (`margin-bottom: clamp(160px, 28vh, 260px)`); <768 px, columna con 176 px superiores reservados al disco y la frase en la mitad inferior (`margin-top:auto`, 96 px sobre el borde). Línea de plataforma con separador CSS de 4 px y dos líneas como máximo a 360 px. No dejar bandas vacías (separación entre elementos ≤64 px).
    - _Requirements: 8.1, 8.2, 8.3, 8.4, 8.5, 8.6, 8.7, 8.8, 8.9, 8.10, 8.11, 8.12, 8.13, 8.14, 8.15, 8.16, 20.1, 20.2, 20.3, 20.4, 20.5, 20.6, 20.7_

- [x] 29. Ranuras de captura fuera del héroe
  - [x] 29.1 Rediseñar el marcador de `ScreenshotSlot.astro`
    - Prueba primero: actualizar `tests/screenshot-slot.test.mjs` y `tests/how-it-works.test.mjs`: con ambas rutas vacías, superficie tonal (`--superficie`, radio 20 px, sin borde ni sombra, `aspect-ratio` fija 9/16 para `captura` y 4/3 para `foto`), glifo de crestas decorativo, texto "Captura real próximamente" / "Real screenshot coming soon" y contenido esperado en texto; ninguna cadena `dashed` en el CSS compilado; sin elementos que simulen una pantalla de la App; el comportamiento con una o dos rutas definidas no cambia; la ranura `hero-inicio` permanece en `media.json` y no se renderiza en ninguna parte visible.
    - _Requirements: 10.5, 10.6, 10.7, 10.8, 10.9, 10.10, 10.11, 10.14, 10.17, 15.3_

- [x] 30. Continuidad héroe → siguiente sección
  - [x] 30.1 Unir el héroe con `WhatIs` y ajustar espaciado mínimo
    - Prueba primero: una prueba sobre el CSS compilado que verifique que `.hero` y la sección siguiente usan `background: var(--fondo)`, sin `border-top`, `box-shadow` ni margen negativo entre ellas, y que la cresta cercana se rellena con `--fondo`.
    - Ajustar solo el espaciado necesario (padding superior de `WhatIs`, separación entre bloques del Héroe ≤64 px) sin cambiar contenido.
    - _Requirements: 20.1, 20.6, 3.10_

- [x] 31. Verificador del héroe
  - [x] 31.1 Crear `scripts/checks/check-hero.mjs` (H1 a H10) y conectarlo
    - Prueba primero: `tests/check-hero.test.mjs` con fixtures de `dist/` mínimos, un caso que falla y uno que pasa por comprobación: H1 `dashed` en cualquier CSS; H2 ranura, marco de teléfono, `<img>`, `<picture>`, `<video>`, `<canvas>` o `<iframe>` en el Héroe; H3 `@keyframes`, `animation` o `transition` con duración distinta de 0, 300 ms o 600 ms; H4 relleno `--primario` o `.btn-primary` con el CTA en "Próximamente" (y exactamente un `.btn-primary` con el CTA habilitado); H5 `<nav>`, anclas `#`, `aria-controls`/`aria-expanded` o distinto de tres controles en el encabezado; H6 restos de `MobileMenu`; H7 orden del DOM del Héroe o distinto de un `<h1>`; H8 `svg.claro-scene` fuera del Héroe o sin `aria-hidden`; H9 contraste del héroe; H10 texto en `--texto-suave` o `--intencion` sin `hero-velo`.
    - Exportar `checkHero(distDir)` y llamarlo desde `scripts/check.mjs` como comprobación individual (PASS/FAIL con archivo y selector); añadir el script `check:hero` en `package.json`. Informar la ranura `hero-inicio` como pendiente y fallar si aparece en el HTML del héroe.
    - _Requirements: 10.17, 19.9, 19.19, 20.7, 20.8_

  - [x] 31.2 Ampliar la comprobación de contraste con la matriz del héroe
    - Prueba primero: ampliar `tests/contrast.test.mjs` (o el test de la comprobación #10) con valores conocidos de `design.md`: mínimos de `--texto` sin velo ≥4,5 sobre los fondos B1 a B6 y B8 en ambos Temas (B7 excluido por geometría); `--texto-suave` e `--intencion` con velo (70 % `--fondo`) ≥4,5 sobre B1 a B8; un par que falla sin velo.
    - Implementar la mezcla de los fondos B1 a B8 (`--fondo`, cielo 55/45, resplandor al 35 % sobre cielo y sobre `--fondo`, cresta lejana, cresta media, media sobre lejana, resplandor sobre ese solapamiento, arco al 40 %) en el script de contraste, leyendo `tokens.css`; el mensaje de fallo indica par, fondo y Tema. No añadir colores.
    - _Requirements: 3.12, 5.17, 19.19_

- [x] 32. README
  - [x] 32.1 Actualizar `landing/README.md`
    - Documentar la tabla "Desviaciones a confirmar por el propietario" de `design.md` (los 6 puntos: mapeo del disco, posición por defecto sin JS, encabezado transparente arriba, ranuras tonales sin `dashed`, arco y velo, enlace al repositorio en el pie), el nuevo `npm run check:hero`, el nuevo `ThemeToggle` (ciclo auto → día → noche) y que ya no hay menú móvil. Actualizar el Registro de Pendientes: ranura `hero-inicio` (entra en P1), revisión visual del héroe en 360×800 y 1280×720 con las horas 6, 12, 17, 18 y 0 ("NOT VERIFIED"), inglés pendiente de revisión (D-L3), conversión a WOFF2 si el peso se acerca a 600 000 bytes. El README sigue en español.
    - _Requirements: 14.17, 17.17, 19.4, 19.5, 19.6, 19.18_

- [x] 33. Checkpoint de P0-R y parada para la revisión visual del propietario
  - [x] 33.1 Verificación completa y parada
    - Ejecutar en este orden y registrar cada resultado en el README bajo "Estado de P0":
      - `npm run build`, `npm test` y `npm run check` con código 0.
      - `check-widths.mjs` en las 16 combinaciones (320, 360, 768 y 1280 px × `dia`/`noche` × `/` y `/en/`) sin desplazamiento horizontal, o "NOT VERIFIED" con la lista si no hay navegador.
      - Primer viewport en 360×800 y 1280×720, en ambos Temas e idiomas (capturas con el navegador sin interfaz si existe; si no, "NOT VERIFIED"): CTA visible sin desplazarse, sin ranura ni marco de teléfono, disco sin tapar texto (horas 6, 12, 17, 18 y 0).
      - CSP: hash del script en línea correcto en cada HTML y ningún script en línea sin hash; 0 apariciones de `style=` en el HTML servido; 0 `dashed` en `dist/`.
      - `.kiro/hooks/scripts/check-privacy.ps1` imprime `privacy-check: OK.`; si marca un archivo de `landing/`, informar al propietario sin modificar el script ni el hook.
      - La cadena `landing` aparece 0 veces en `settings.gradle*` y `build.gradle*`.
      - `git status --short` y `git diff --stat` solo con rutas bajo `landing/` y `.kiro/specs/fuga-landing/` (y, si fue necesario, una línea `/landing/…` en el `.gitignore` raíz); `git log` sin commits nuevos.
      - Buscar corrupción de acentos en `landing/` y en la spec; UTF-8 sin BOM.
    - Registrar como "NOT VERIFIED", con el motivo, todo lo que el agente no pueda hacer (revisión visual, Lighthouse, lector de pantalla, dispositivo real).
    - Iniciar `npm run preview` en segundo plano (`control_pwsh_process`, `cwd` = `landing`) y dar al propietario las URLs de `/` y `/en/` y el comando para detenerlo.
    - **DETENERSE.** No iniciar P1. Esperar la aprobación visual escrita del propietario (R19.16, R19.18, R20.10). Sin commit, push, tag ni Release; no publicar la landing.
    - _Requirements: 1.7, 1.9, 5.17, 16.4, 16.7, 18.7, 18.9, 18.10, 19.9, 19.13, 19.14, 19.15, 19.16, 19.18, 20.10_

### P1: iniciado por aprobación escrita del propietario (D-L9, 2 dic 2026; prioridad visual)

> **Compuerta (actualizada por D-L9):** el propietario aprobó por escrito empezar P1 con prioridad visual ("la página debe verse viva"). **Se implementa primero la narrativa visual de "Cómo funciona" (tareas 17.1 a 17.5) y el implementador se DETIENE en la tarea 17.6 para la revisión visual del propietario.** Las tareas 18 a 23 no empiezan hasta que el propietario apruebe por escrito el resultado de 17.6 (Requisito 19.21). Siguen vigentes las restricciones de P0: sin commits, push, tags ni Releases hasta que el propietario las levante; no tocar `app/`, `domain/`, `demo-feed/`, el keystore, los APK, el tag ni la Release `v1.0.0`; el CTA permanece en "Próximamente" hasta la tarea 21; el inglés sigue pendiente de revisión (D-L3); presupuesto de 600 000 bytes y de 15 360 bytes de JavaScript intactos; CSP con el hash existente y 0 `style=` en el HTML servido; módulos de cliente como archivos propios. No se inventan capturas, videos, enlaces ni datos: si falta un medio, el componente queda preparado y marcado como pendiente (Requisito 24.1).
>
> **Cada tarea indica "Necesita del propietario: …" o "No necesita nada del propietario".** Las que necesitan algo se pueden aplazar sin bloquear las demás; mientras falte el material, su componente queda como pendiente.
>
> **Reestructuración de IDs.** D-L9 reescribió el bloque P1. Equivalencias con el plan anterior (el contenido se conserva): 17.1 → 19.1; 18.1 → 21.1; 18.2 → 21.5; 19.1 → 21.3; 19.2 → 21.4; 20.1 → 22.1; 20.2 → 22.3; 20.3 → 22.4; 20.4 → 22.5; 20.5 → 22.2; 20.6 → 22.6; 21.1 → 22.9; 21.2 → 22.10; 21.3 → 22.7; 21.4 → 22.8; 21.5 → 20.1; 22.1 → 23.3; 22.2 → 23.1; 22.3 → 23.2; 22.4 → 22.10 y 23.4; 23 → 23.4. Las tareas 1 a 16 y 24 a 33 no cambian. Referencias de diseño: `design.md`, "How it works narrative (D-L9)".

- [ ] 17. Narrativa visual de "Cómo funciona" (D-L9; **no necesita nada del propietario**: las ranuras muestran "Captura real próximamente")
  - [x] 17.1 Crear `src/lib/steps.ts` con `activeStep` (cálculo del paso activo a partir de posiciones)
    - Prueba primero: `tests/steps.unit.test.mjs` con los ejemplos de `design.md` ("Cálculo del paso activo"): cajas contiguas de 600 px con `center = 650` → 2, `600` → 2 (límite superior inclusivo), `599.9` → 1, `-10` → 1, `2500` → 4; con hueco de 40 px entre las cajas 1 y 2, `center = 620` con `previous = 1` → 1 y con `previous = 2` → 2.
    - Prueba de propiedad (obligatoria en esta tarea por petición del propietario): `tests/prop-active-step.test.mjs` con el PRNG sembrado de `tests/helpers/prng.mjs`, ≥100 iteraciones, cuatro cajas ordenadas sin solapes (alturas en `[200, 1200]`, huecos en `[0, 80]`), `center` y `previous` arbitrarios; comprobar rango `[1,4]`, contención, antes de la primera caja → 1, después de la última → 4, hueco → `previous`, y no decrecimiento al barrer centros crecientes alimentando cada resultado como `previous`. Casos límite: `center = top_i`, `center = bottom_i`, huecos de 0.
    - Implementar `activeStep(boxes, center, previous)` y el tipo `Box` como funciones puras (sin DOM, `window` ni `Date`).
    - **Property 10: El paso activo es una función total, contenida y monótona de la posición**
    - **Validates: Requirements 21.3, 21.4**
    - _Requirements: 21.3, 21.4_

  - [x] 17.2 Componente `HowItWorks` narrativo, `PhoneFrame` y línea de recorrido
    - Prueba primero: reescribir `tests/how-it-works.test.mjs` y crear `tests/how-narrative.test.mjs` sobre `dist/`: `<ol class="pasos">` con exactamente cuatro `li.paso` (`data-paso` 1 a 4), cada uno con `<h3>`, frase de 160 caracteres o menos, nodo `aria-hidden`, texto "Paso N de 4" / "Step N of 4" y `.paso__captura` con su ranura; un único `.telefono-fijo` con cuatro capas y cada ranura `paso-N` exactamente dos veces (en línea y en la capa); la aclaración NFC bajo el paso 3 y el texto neutral del paso 4 sin cambios; ranuras pendientes con la superficie tonal; sin `style=` ni `dashed` en `dist/`; CSS compilado con `position: sticky` solo dentro de `@media (min-width: 960px)` y sin `overflow` de desplazamiento ni `scroll-snap`.
    - Crear `PhoneFrame.astro` (marco CSS genérico: `--elevada`, radio 36 px, relleno 10 px, pantalla interior 28 px, `aspect-ratio` 9/16, sin muesca, cámara, botones, modelo, marca ni sombra; la ranura `foto` del paso 3 se muestra 4/3 sin bisel dentro de la misma caja) y reescribir `HowItWorks.astro` con la estructura de `design.md` ("Estructura del DOM"): pasos con `min-height` de 75svh desde 960 px, Línea_Recorrido (2 px, `--contorno`, cuatro nodos reales), teléfono fijo y copias en línea ocultas con `display: none` según la condición opuesta. Sin JavaScript todo queda visible y apilado. Añadir las claves i18n "Paso N de 4" en `es.json` y `en.json` (paridad; el inglés queda pendiente de revisión, D-L3). Los textos de los pasos y la aclaración NFC no cambian.
    - Estilos en `base.css` (sin `style=`): texto activo en `--texto` e inactivo en `--texto-suave` solo con `.narrativa[data-viva]` desde 960 px; nodo activo relleno con `--primario`; capas con `opacity`/`visibility` y la transición de 300 ms de `design.md`. Sin sombras, sin degradados, sin borde discontinuo. `<img>` con `loading="lazy"` y `decoding="async"`.
    - _Requirements: 10.1, 10.2, 10.4, 10.5, 10.8, 10.9, 10.14, 10.18, 21.1, 21.2, 21.5, 21.6, 21.7, 21.8, 21.9, 21.11, 21.12, 21.13_

  - [x] 17.3 Script de cambio de pantalla (`src/lib/how-steps.ts`)
    - Prueba primero: `tests/how-steps-script.test.mjs`. Estructurar el módulo como una fábrica con dependencias inyectadas (`getBoxes`, `getCenter`, `setActive`) para probar la lógica con objetos simulados sin DOM: el paso activo inicial es 1; un cambio de centro mueve `data-activo` y `aria-current` solo cuando el paso cambia; un hueco conserva el paso; sin `IntersectionObserver` no se escribe `data-viva`. Sobre el JS compilado: sin `.style`, `setAttribute('style'`, `wheel`, `touchmove`, `preventDefault` ni `requestAnimationFrame`, y tamaño ≤1,5 KB gzip.
    - Implementar con `IntersectionObserver` (`rootMargin: '-50% 0px -50% 0px'`, umbral 0) como disparador; en cada callback, en `resize` (pasivo) y al iniciar, leer los cuatro `getBoundingClientRect()` y llamar a `activeStep`; escribir `data-viva` en `.narrativa`, y `data-activo` y `aria-current="step"` en el paso y en la capa del mismo número. Fundido cruzado de 300 ms por CSS; movimiento reducido: instantáneo (la regla global de `base.css` ya anula las duraciones). Archivo propio del mismo origen, sin hash nuevo en la CSP. Todo en `try/catch`, sin `console`. Comprobar el total de JS contra 15 360 bytes gzip e informar el margen restante.
    - _Requirements: 21.2, 21.3, 21.4, 21.8, 21.10, 21.12_

  - [x] 17.4 Paso NFC: glifo, anillo de Llegada (900 ms, una vez) y `ringTrigger`
    - Prueba primero: ampliar `tests/steps.unit.test.mjs` con `ringTrigger(false, 3)` → `{ play: true, played: true }`, `(true, 3)` → `{ play: false, played: true }`, `(false, 2)` → `{ play: false, played: false }`; crear `tests/prop-ring-trigger.test.mjs` (PRNG sembrado, ≥100 secuencias de longitud 0 a 50 con valores 1 a 4): como máximo un `play`, exactamente uno si la secuencia contiene el 3 y en el primer índice que vale 3, y `played` verdadero si y solo si hay un 3. Crear `tests/arrival-ring.test.mjs` sobre `dist/`: `ArrivalRing` presente en la copia en línea y en la capa 3 con ambos glifos `aria-hidden`, sin `<title>`, sin candado, ojo, corazón ni emoji; CSS compilado con las reglas del aro bajo `.anillo-llegada` con `transition` de 900 ms y `cubic-bezier(0.2, 0, 0, 1)`, sin `@keyframes` ni `animation`, y con la regla de `prefers-reduced-motion: reduce` que deja el aro asentado.
    - Añadir `ringTrigger` a `src/lib/steps.ts`; crear `ArrivalRing.astro` (Glifo_NFC: punto con dos arcos concéntricos, y Anillo_Llegada: anillo con un punto central; de `visual-design.md` 7; trazo 1,75 a 2, `--primario` y `--texto-suave`, sin colores nuevos); integrarlo en el paso 3 (encima de la ranura, sin cubrirla) y en `how-steps.ts` (escribir `data-anillo="asentado"` en `.narrativa` una sola vez). Sin JS o con movimiento reducido el aro aparece asentado; sin háptica ni sonido. Preparar el hueco de la foto real de la etiqueta (ranura `paso-3`, tipo `foto`) sin simularla.
    - **Property 11: El anillo de Llegada se dispara como máximo una vez y exactamente en la primera activación del paso 3**
    - **Validates: Requirements 22.2**
    - _Requirements: 22.1, 22.2, 22.3, 22.4, 22.5, 22.6_

  - [x] 17.5 Verificador `check-how` y ampliación de H3
    - Prueba primero: `tests/check-how.test.mjs` con fixtures mínimos de `dist/`, un caso que falla y uno que pasa por cada comprobación K1 a K10 de `design.md`, y un caso de H3 que admite 900 ms en `.anillo-llegada` y falla con 900 ms en otro selector.
    - Crear `scripts/check-how.mjs` (`checkHow(distDir)`), llamarlo desde `scripts/check.mjs` como comprobación individual (fila 22) y añadir el script `check:how` a `package.json`. Ampliar H3 en `scripts/check-hero.mjs` (junto a él; si el archivo vive en `scripts/checks/`, en esa carpeta) para admitir 900 ms solo si el selector contiene `.anillo-llegada`, ignorando el retardo. Las comprobaciones K8 (Claro_Reprise, separadores) y K10 (`<video>`) pasan sin elementos hasta las tareas 18 y 20. Ajustar el CSS de P0 si K6 encuentra un `overflow` en un ancestro del teléfono fijo.
    - Ejecutar `npm run build` y `npm run check`: sin fallos; informar las ranuras pendientes.
    - _Requirements: 19.9, 19.20, 22.7, 21.8, 21.10, 23.1_

  - [x] 17.6 Checkpoint de la narrativa y PARADA para revisión visual del propietario
    - Ejecutar en este orden y registrar cada resultado en el README bajo "Estado de P1":
      - `npm run build`, `npm test` y `npm run check` con código 0; margen de JavaScript (≤15 360 bytes gzip) y de carga inicial (≤600 000 bytes).
      - `check-widths.mjs` en las 16 combinaciones (320, 360, 768 y 1280 px × `dia`/`noche` × `/` y `/en/`), o "NOT VERIFIED" con la lista si no hay navegador.
      - Capturas con el navegador sin interfaz (si existe) de la narrativa en 1280×720 y 1440×900 (disposición con teléfono fijo) y en 360×800 y 768×1024 (apilado), en ambos Temas, o "NOT VERIFIED".
      - CSP: hash del script en línea correcto en cada HTML; 0 `style=`; 0 `dashed` en `dist/`.
      - `.kiro/hooks/scripts/check-privacy.ps1` imprime `privacy-check: OK.`; la cadena `landing` aparece 0 veces en `settings.gradle*` y `build.gradle*`; `git status --short` y `git diff --stat` solo con rutas bajo `landing/` y `.kiro/specs/fuga-landing/`; `git log` sin commits nuevos.
      - Buscar corrupción de acentos en `landing/` y en la spec; UTF-8 sin BOM.
    - Registrar como "NOT VERIFIED", con el motivo, lo que el agente no puede hacer: revisión visual del cambio de pantalla, del fundido, del anillo y del apilado en móvil real, movimiento reducido real, lector de pantalla, Lighthouse.
    - Actualizar el README: "Estado de P1", `npm run check:how`, el comportamiento de la narrativa por ancho y sin JS, y el Registro de Pendientes (capturas, foto NFC).
    - Iniciar `npm run preview` en segundo plano (`control_pwsh_process`, `cwd` = `landing`) y dar al propietario las URLs de `/` y `/en/` (la narrativa está bajo `#como-funciona`) y el comando para detenerlo.
    - **DETENERSE.** No iniciar las tareas 18 a 23. Esperar la aprobación visual escrita del propietario. Sin commit, push ni tag; no publicar.
    - _Requirements: 19.7, 19.9, 19.13, 19.14, 19.15, 19.21, 18.9, 18.10_

- [x] 18. Ritmo visual del resto de la página (D-L9; **no necesita nada del propietario**; solo después de aprobar 17.6)
  - [x] 18.1 Claro_Reprise en el cierre, antes de "Descargar"
    - Prueba primero: `tests/claro-reprise.test.mjs` sobre `dist/` y los dos HTML: un único `svg.claro-scene` (el del héroe), como máximo un `svg.claro-reprise` situado inmediatamente antes de `#descargar`, `aria-hidden="true"`, sin `<title>`, `<desc>`, `<metadata>`, degradados, texto, estrellas ni arco; colores solo con `var(--…)`; tres rutas de crestas dentro de ±4 unidades de la geometría de `ClaroScene` (escaladas al `viewBox` de 1440×280); un `<circle>` de radio 30 en `--intencion`, estático; ≤4 096 bytes; sin JS asociado; sin desbordamiento horizontal.
    - Crear `ClaroReprise.astro` (`viewBox="0 0 1440 280"`, `preserveAspectRatio="xMidYMax slice"`, ancho 100 %, altura `clamp(120px, 18vw, 240px)`, cresta cercana con `--fondo`, disco fijo en `cx=1080 cy=96`) e insertarlo en `src/pages/index.astro` y `src/pages/en/index.astro` justo antes de `DownloadSection`. Sin texto nuevo.
    - _Requirements: 5.19, 23.1, 23.2, 23.4, 23.8, 23.9_

  - [x] 18.2 Separadores de crestas entre secciones textuales
    - Prueba primero: `tests/crest-separator.test.mjs`: a lo sumo tres `svg.claro-sep`, cada uno `aria-hidden`, 32 a 48 px de alto, un solo `<path>`, `fill-opacity` igual a `--cresta-lejana`, sin degradados ni animación, ≤600 bytes; colocados entre `WhatIs` y `HowItWorks` y entre `HowItWorks` y `Privacy`, nunca dentro del héroe ni del pie.
    - Crear `CrestSeparator.astro` e insertarlo en las dos páginas en esos dos puntos.
    - _Requirements: 5.19, 23.1, 23.3, 23.4, 23.8_

  - [x] 18.3 Espaciado y jerarquía de "Qué es FUGA" y de "Descargar"
    - Prueba primero: `tests/rhythm.test.mjs` sobre `dist/`: en cada `section` textual, ninguna secuencia de más de tres `<p>` seguidos ni de más de 600 caracteres de texto corrido sin una pausa (encabezado, lista, tabla, figura, teléfono o separador); `max-width: 65ch` en las columnas de texto; el espaciado de sección en `base.css` es `clamp(64px, 10vw, 128px)` (64 px o más; 96 px o más desde 768 px).
    - Ajustar solo presentación en `WhatIs.astro`, `DownloadSection.astro` y `base.css`: el texto aprobado (D-L4) no cambia; la cita en Fraunces y la lista "lo que FUGA no es" hacen de pausa; "Descargar" muestra título, plataforma, CTA y línea de estado con espacio generoso y sin tarjetas apiladas. Sin sombras, desenfoque ni efectos decorativos.
    - _Requirements: 23.5, 23.7, 23.8, 17.13, 17.15_

  - [x] 18.4 "Privacidad" textual y legible
    - Prueba primero: `tests/privacy-layout.test.mjs`: se renderizan todos los hechos y las cinco filas de la tabla de permisos con los textos de `es.json`/`en.json` sin cambios; la lista de hechos lleva un glifo decorativo por línea del conjunto permitido (crestas, anillo de Llegada, teléfono) sin candado, ojo, corazón ni escudo; por debajo de 640 px la tabla apila "permiso" y "para qué sirve" (regla en el CSS compilado) y `check-widths.mjs` no detecta desplazamiento horizontal a 320 px.
    - Reordenar `Privacy.astro` en bloques cortos con `<h3>` (introducción, hechos, permisos, verificación) y mejorar la legibilidad de la tabla, sin cambiar textos ni afirmaciones (Requisito 11). La sección sigue siendo principalmente textual.
    - _Requirements: 23.5, 23.6, 11.1, 14.13_

  - [x] 18.5 Verificación del ritmo y del Claro recurrente
    - Ejecutar `npm run build`, `npm test`, `npm run check` (K8 con reprise y separadores presentes, contraste, presupuestos) y `check-widths.mjs` en las 16 combinaciones; registrar en el README el estado de la tarea 18 y los resultados "NOT VERIFIED" (revisión visual de la reprise y de los separadores en 360×800 y 1280×720, ambos Temas).
    - _Requirements: 19.9, 19.13, 19.20, 23.1, 23.2, 23.3_

- [x] 19. Capturas reales (**necesita del propietario:** capturas de las pantallas de los cuatro pasos en claro y oscuro, y una foto real de la etiqueta NFC; opcional, una captura de Inicio)
  - [x] 19.1 Integrar las capturas y la foto entregadas
    - **Necesita del propietario:** (a) capturas de Apps observadas e Intenciones (paso 1), Invitación (paso 2), Llegada (paso 3) y Rato e Historial (paso 4), cada una en Tema claro y en Tema oscuro; (b) una foto real de la etiqueta NFC (ranura `paso-3`, tipo `foto`); (c) opcional, una captura de Inicio (`hero-inicio`). Dimensiones recomendadas: 1080×2340 o la resolución nativa del Motorola Edge 60 Fusion, en PNG o WebP, sin datos personales ni marcas de terceros (D24; la app de demostración se llama "Demo Feed"). Si entrega PNG, se convierten a WebP fuera del build sin añadir dependencia (con una herramienta que el propietario ya tenga) o se aceptan como PNG. Mientras no lleguen, las ranuras siguen pendientes.
    - Copiar los archivos a `landing/public/media/`, leer `width` y `height` reales del archivo (no de memoria), rellenar `dia`, `noche` y `alt` ES y EN en `media.json`. La captura de Inicio no se muestra en el héroe (Requisito 20.7); su destino se acuerda con el propietario al recibirla. No generar ni simular imágenes de la App.
    - _Requirements: 10.6, 10.10, 10.11, 10.14, 10.16, 24.1, 24.2_

  - [x] 19.2 Pruebas y presupuesto con imágenes reales
    - **No necesita nada más del propietario** (depende de lo entregado en 19.1).
    - Prueba primero: `tests/media.test.mjs`: rutas existentes, `width`/`height` coinciden con el archivo, `alt` no vacío en ES y EN, dos variantes (día y noche) o una; en `dist/`, `<img>` con `loading="lazy"`, `decoding="async"` y solo rutas de `media.json` (K4); el teléfono fijo y las copias en línea no duplican la descarga (la copia oculta con `display: none` es perezosa).
    - Ejecutar `npm run check`; verificar la carga inicial ≤600 000 bytes e informar el peso total de imágenes de la página.
    - _Requirements: 10.10, 10.11, 10.12, 10.16, 15.1, 15.3, 21.11_

- [ ] 20. Video o clip (**necesita del propietario:** URL pública del video de demo y/o un clip corto MP4/WebM sin audio)
  - [x] 20.1 Enlace al video de la demo
    - **Necesita del propietario:** la URL pública `https://` del video de demo. Sin ella, no se muestra enlace.
    - Prueba primero: ampliar `tests/release.unit.test.mjs`: `demoUrl` válida muestra un `<a href>` con `rel="noopener noreferrer"` y sin reproductor de terceros ni `<iframe>`; vacía, se omite. Rellenar `demoUrl` en `release.json` y mostrar el enlace en el pie o en "Descargar".
    - _Requirements: 12.10, 16.8, 16.12, 24.3_

  - [ ] 20.2 (Opcional) Clip local
    - **Necesita del propietario:** un clip corto MP4 o WebM sin audio y una imagen de póster (o el cuadro del clip que prefiera). Sin clip, no se crea el elemento.
    - Prueba primero: ampliar `check-how` K10: `<video controls preload="none" poster width height>` sin `autoplay` ni `loop`, fuera del héroe, con `src` del mismo origen; fallar si falta alguno. Crear `VideoClip.astro`, copiar los archivos a `public/media/` y reflejarlos en `media.json` o en una clave propia tipada. Informar el peso del clip frente al presupuesto (no cuenta en el primer viewport).
    - _Requirements: 16.2, 20.7, 20.8, 24.3_

- [ ] 21. Release real y CTA (**necesita del propietario:** Release pública en GitHub con su URL y la URL del APK; los hashes y tamaños se toman de los APK reales en `C:\Users\USER\fuga-release\` y se verifican contra la Release)
  - [ ] 21.1 Rellenar `release.json` con datos reales
    - **Necesita del propietario:** confirmar que la Release está pública y entregar la URL de la Release, la URL del APK, la versión, la fecha y, si existen, `repoUrl` y `devpostUrl`.
    - Calcular con `Get-FileHash -Algorithm SHA256` y `(Get-Item).Length` el SHA-256 y el tamaño del APK real en `C:\Users\USER\fuga-release\`, y comprobar que coinciden con los datos de la Release publicada (`docs/release-signing.md`, "Signed APKs", como referencia cruzada, nunca como fuente única). No escribir ningún valor de memoria. Si no coinciden, informar al propietario y no rellenar.
    - Prueba primero: ampliar `tests/release.unit.test.mjs` con los valores reales (URL válidas, 64 hex, tamaño finito mayor que 0).
    - _Requirements: 12.5, 12.8, 12.10, 12.13, 24.4, 24.5_

  - [ ] 21.2 CTA real como `<a>` primario con datos de verificación
    - **No necesita nada más del propietario** (depende de 21.1).
    - Prueba primero: con `release.json` real, `dist/` contiene exactamente un `.btn-primary`, un `<a>` con `href` igual a `releaseUrl` y `rel="noopener noreferrer"` en el héroe y en "Descargar", ningún `href` igual a `apkUrl`, y los datos de versión, tamaño, SHA-256 y los comandos `Get-FileHash` y `sha256sum` con la nota de mayúsculas y minúsculas; H4 pasa con el CTA habilitado. El CTA del héroe vuelve a ser la acción principal (D-L8, punto 7).
    - Revisar la jerarquía de "Descargar" con los datos reales (sin tarjetas apiladas, Requisito 23.7).
    - _Requirements: 8.6, 12.3, 12.5, 12.8, 23.7, 24.4_

  - [x] 21.3 QR de escritorio generado en compilación
    - **Necesita del propietario:** aprobar la dependencia `qrcode` como `devDependency` usada solo en la compilación (justificada con una línea en el README, Requisito 1.3), o aprobar un generador propio sin dependencia. No se instala nada sin esa aprobación.
    - Prueba primero: la cadena codificada es exactamente `releaseUrl`; el QR no aparece si `releaseUrl` está vacío; ningún módulo del generador llega a `dist/*.js`; el SVG en línea se oculta con `@media not ((min-width: 960px) and (hover: hover) and (pointer: fine))`; sin peticiones externas. Revisar el presupuesto.
    - _Requirements: 1.3, 15.2, 16.2, 24.6_

  - [x] 21.4 Aviso para iPhone/iPad
    - **No necesita nada del propietario.**
    - Prueba primero: función pura `isAppleMobile(userAgent)` probada con cadenas de ejemplo (iPhone, iPad, Android, escritorio; el iPad que se identifica como Mac no se detecta y se documenta como límite, porque detectarlo exigiría leer más datos del dispositivo); el aviso es visible solo para iPhone/iPad, no oculta el CTA y no guarda ni envía el agente de usuario. Comprobar que la comprobación de huella digital del Requisito 16.13 no lo marca.
    - _Requirements: 12.14, 16.13, 24.7_

  - [ ] 21.5 (Opcional) APK de Demo Feed
    - **Necesita del propietario:** que lo pida y entregue URL, versión, tamaño y SHA-256 verificados del APK de Demo Feed (en `C:\Users\USER\fuga-release\`).
    - Ampliar `ReleaseConfig` y su validación con los campos propios del APK de Demo Feed y una sección de descarga secundaria con el nombre "Demo Feed". Pruebas primero en `tests/release.unit.test.mjs` y `types.ts`.
    - _Requirements: 12.1, 12.12, 10.16_

- [ ] 22. Secciones y metadatos extra (D-L9; parcialmente necesita datos del propietario, indicado en cada tarea)
  - [x] 22.1 "Cómo probarla en 2 minutos" — **no necesita nada del propietario**
    - Basada en `README.md` ("Try it without an NFC tag") y en `docs/delivery-state.md`. Textos ES/EN con el vocabulario oficial y el Rato como "Stay"; entradas en la Tabla_Fuentes; pruebas y Verificador al día.
    - _Requirements: 9.7, 17.1, 17.14_

  - [x] 22.2 Preguntas frecuentes — **no necesita nada del propietario**
    - Respuestas respaldadas por `README.md` y `docs/delivery-state.md`, con entradas en la Tabla_Fuentes. Acordeón con `details`/`summary`, accesible por teclado, sin JavaScript adicional.
    - _Requirements: 9.7, 14.6, 17.14_

  - [x] 22.3 Tabla de especificaciones técnicas — **no necesita nada más del propietario** (usa lo entregado en 21.1; mientras falte, solo las filas con origen: Android mínimo, permisos)
    - Solo hechos de `README.md`, el manifiesto y `release.json` (versión de Android mínima, permisos, almacenamiento, tamaño, firma). Sin datos sin origen; entradas en la Tabla_Fuentes.
    - _Requirements: 11.2, 12.2, 17.14_

  - [x] 22.4 "Detrás de FUGA" (cómo se construyó con Kiro) — **no necesita nada del propietario**
    - Contenido factual desde `.kiro/` y `README.md`, sin el logo de Kiro ni afirmaciones sin respaldo, sin métricas inventadas.
    - _Requirements: 13.2, 17.13, 17.14_

  - [x] 22.5 "Hacia dónde puede crecer" — **no necesita nada del propietario**
    - Reconciliar el conflicto C7: no incluir "planear una intención con un momento del día". Solo ideas coherentes con las reglas de producto, marcadas como futuras y sin fechas.
    - _Requirements: 17.13, 17.14_

  - [x] 22.6 Contacto y autor desde `contact.json` — **necesita del propietario:** nombre, portafolio, GitHub, LinkedIn y correo que quiera publicar
    - Rellenar `contact.json` solo con lo entregado, sin nombres de ejemplo. Probar con fixtures los campos presentes y ausentes y que el bloque se omite si no hay ninguno.
    - _Requirements: 13.6, 13.7_

  - [ ] 22.7 Imagen Open Graph 1200×630 — **no necesita nada del propietario** (`og:url` y URLs absolutas solo cuando exista `site`, tarea 22.10)
    - Hecho: `og:*` y `twitter:*` de texto sin URL absoluta (Base.astro). Pendiente: la imagen OG 1200×630 (requiere generar un archivo de imagen) y `og:image`/`og:url` (requieren `site`, tarea 22.10).
    - Reutilizar la geometría de `ClaroScene` en una ruta de generación de compilación o en un archivo estático generado una vez; añadir `og:*` y `twitter:*` sin URL absoluta mientras no haya `site`. Prueba primero sobre el `<head>`.
    - _Requirements: 15.10_

  - [ ] 22.8 Favicons PNG — **no necesita nada del propietario**
    - Derivarlos del favicon SVG (fondo sólido `#0E1B20`, símbolo ≤70 %); añadir `apple-touch-icon` y las variantes necesarias; el Verificador de símbolo (Requisito 6.10) sigue pasando.
    - _Requirements: 6.8, 15.8_

  - [x] 22.9 Datos estructurados `SoftwareApplication` — **no necesita nada más del propietario** (solo con datos reales de 21.1)
    - Solo con versión, sistema operativo mínimo y URL reales de `release.json`. Un `<script type="application/ld+json">` con hash en la CSP o un archivo propio. Sin valoraciones ni métricas inventadas; si faltan datos, no se emite.
    - _Requirements: 15.10, 16.5, 17.14_

  - [x] 22.10 `site`/`base`, `sitemap.xml` y `robots.txt` — **necesita del propietario:** la URL pública del sitio y la ruta base
    - Solo después de recibir la URL y la aprobación: fijar `site` y `base` (GitHub Pages `/FUGA`) en `astro.config.mjs`, activar `canonical` y `hreflang` (`es`, `en`, `x-default`), generar `sitemap.xml` y `robots.txt` con la URL real, comprobar que `dist/` no contiene enlaces ni rutas sin el prefijo de `base`, y repetir build, check y anchos. **No publicar** (ni commit, push ni despliegue) sin aprobación explícita; la revisión del inglés debe estar registrada (Requisito 19.17).
    - Prueba primero: ampliar `base-head.test.mjs` con `site` y `base` definidos y una prueba que recorra `dist/` buscando rutas sin `base`.
    - _Requirements: 1.12, 2.8, 15.9, 19.17_
    - **Hecho (publicación aprobada por el propietario; URL pública https://camilo-atb.github.io/FUGA/).** `site: 'https://camilo-atb.github.io'` y `base: '/FUGA'` fijados en `astro.config.mjs`; `canonical` y `hreflang` (`es`, `en`, `x-default`→es) activos; todas las rutas internas (páginas, CSS, JS, fuentes, favicon, licencias, imágenes de `media`) salen con `/FUGA/` (las `url()` del CSS de fuentes las reescribe Vite). Pruebas ajustadas (`base-head`, `pages`, `header`, `footer`, `readme`) y nueva prueba que recorre `dist/` buscando rutas sin `/FUGA/`; el Verificador (`recursos-externos`) admite `canonical`/`hreflang` del propio sitio. `npm run build`, `npm test` (594) y `npm run check` (26/0/3) en código 0. Workflow de publicación `.github/workflows/deploy-landing.yml` (raíz del repo) preparado: `push` a `main` con filtro `landing/**`, `workflow_dispatch`, permisos `pages: write`/`id-token: write`, Node 24, `npm ci` + `npm run build` en `landing/`, artefacto `landing/dist`, despliegue con `actions/deploy-pages` (entorno `github-pages`). **No se publicó manualmente** (ni commit, push, tag ni despliegue): lo hace el orquestador. **Pendiente dentro de 22.10:** `sitemap.xml` y `robots.txt` NO se generaron en este trabajo (quedan fuera del alcance delegado; se harán al publicar). `check-widths` (anchos) no se relanzó (necesita `preview` y navegador).

- [ ] 23. Cierre de P1 (D-L9)
  - [ ] 23.1 Revisión del inglés por el propietario y correcciones — **necesita del propietario:** su revisión de `en.json` y del README (vocabulario, tono, precisión y naturalidad)
    - Aplicar en `en.json` y en el README las correcciones que indique, marcar la revisión como hecha en el README y ejecutar el Verificador. Incluye los textos nuevos de P1 (pasos "Step N of 4", secciones de 22).
    - _Requirements: 2.10, 19.6, 19.17_
    - **Sin marcar (depende del propietario).** Hecho lo que no depende de él: pasada de naturalidad del implementador sobre `en.json` (3 cambios de tono: `cta.soonNote`, `how.step2.note`, `specs.intro`), sin tocar vocabulario oficial, hechos, claves ni frases de `negations.json`; filas S06 y S07 de la Tabla_Fuentes actualizadas para seguir coincidiendo; Verificador de paridad y de Palabras_Prohibidas en verde. El README deja el estado del inglés en **Pendiente** (no aprobado). Falta la revisión del propietario.

  - [ ] 23.2 Conversión a WOFF2 — **necesita del propietario:** aprobar la conversión (si el peso se acerca a 600 000 bytes o lo decide)
    - Convertir una sola vez, fuera del build, con el procedimiento de fontTools documentado en el README; copiar los `.woff2` a `public/fonts/`, cambiar `format('truetype')` por `format('woff2')` y las rutas en `base.css`, y repetir las mediciones de peso. No añadir dependencias de conversión al `package.json`.
    - _Requirements: 3.5, 15.1_
    - **Sin marcar (decisión: no convertir ahora).** fontTools y brotli están disponibles en el sistema, así que sería posible sin añadir dependencia, pero: la conversión está condicionada a la aprobación del propietario; el peso ya está muy por debajo del presupuesto (124 368 bytes de fuentes; ~143 800 de carga inicial de 600 000); tocar `@font-face` y los binarios añadiría cambio y riesgo sin beneficio medible. Documentado en el README (sección "Fuentes tipográficas").

  - [ ] 23.3 Medición con Lighthouse — **lo ejecuta el propietario**, o el agente solo si hay Chrome o Edge instalado (comprobar con `Test-Path`) **y** el propietario aprueba usar `npx lighthouse` (descarga temporal, fuera de `package.json`)
    - Registrar en el README las cuatro puntuaciones (modo móvil, sobre `npm run preview`), la fecha y la versión de Lighthouse. Objetivo 95 o más en cada categoría; una puntuación menor no bloquea, pero se anota qué la causa. Si nadie lo ejecuta, se registra "NOT VERIFIED".
    - _Requirements: 15.11, 19.15_
    - **Sin marcar (NOT VERIFIED).** No se ejecutó: `npx lighthouse` es una descarga temporal que la tarea condiciona a la aprobación del propietario y necesita `preview` en marcha (proceso de larga duración que el agente no lanza en primer plano). No se inventan puntuaciones. El README incluye el procedimiento y una tabla con "NOT VERIFIED" (sección "Medición con Lighthouse").

  - [ ] 23.4 Checkpoint final de P1 y parada antes de publicar — **no necesita nada del propietario** (lo que siga pendiente se registra)
    - `npm run build`, `npm test`, `npm run check` y `check-widths.mjs` (16 combinaciones) con código 0; `git status` solo con rutas bajo `landing/` y `.kiro/specs/fuga-landing/`; `privacy-check: OK.`; Registro de Pendientes actualizado (qué medio o dato sigue sin entregar y qué marcador lo muestra); "NOT VERIFIED" con motivo para lo no verificable. Dejar `npm run preview` en segundo plano para la revisión final.
    - **DETENERSE.** No publicar (ni commit, push, tag ni despliegue) sin aprobación explícita del propietario y sin la revisión del inglés registrada (Requisito 19.17).
    - _Requirements: 19.9, 19.13, 19.14, 19.15, 19.17, 18.9, 18.10_
    - **Sin marcar (parada cumplida, cierre dependiente del propietario).** `npm run build`, `npm test` (562, +20 de `tests/semantics.test.mjs`) y `npm run check` (26 aprobadas, 0 fallidas, 3 pendientes informativas) con código 0; `git status` solo bajo `landing/` y `.kiro/specs/fuga-landing/` (más lo preexistente sin seguir); `privacy-check: OK.`; Registro de Pendientes y "NOT VERIFIED" actualizados. NO se publica, ni commit/push/tag/Release. **Pendiente del propietario para cerrar 23.4:** la revisión del inglés registrada (condición de la parada, R19.17) y re-ejecutar `check-widths.mjs` (16 combinaciones; no se relanzó porque solo cambió texto, no la disposición, y necesita `preview` y navegador). No se dejó `npm run preview` en segundo plano (proceso de larga duración que lanza el propietario).

## Fuera de alcance (P2 y posteriores: documentado, no construido)

Paralaje, estrellas que titilan, video de bucle con reproducción automática y dominio propio. (El teléfono pegajoso por pasos salió de esta lista y entró en P1 por D-L9.) También queda fuera de la landing cualquier cambio en la app, el keystore, los APK o la Release `v1.0.0`.

## Notes

- Las subtareas con `*` son opcionales (pruebas basadas en propiedades y pruebas de integración) y se pueden omitir en un MVP más rápido; los módulos que prueban siguen siendo obligatorios.
- Cada tarea cita los criterios de aceptación de `requirements.md` que cubre.
- Los checkpoints validan de forma incremental; el checkpoint 16 es la parada obligatoria de P0.
- Las propiedades 1 a 8 del diseño se implementan en las subtareas 3.3, 3.4, 3.6, 3.12, 3.9, 3.10, 3.14 y 3.8 respectivamente; la 9 en 24.3; la 10 en 17.1 y la 11 en 17.4. Por petición del propietario (D-L9), las pruebas de propiedad de 17.1 y 17.4 no son opcionales.
- **D-L9:** el orden de P1 es 17 (narrativa) → parada en 17.6 → 18 a 23. El checkpoint 17.6 es la parada de revisión visual de la narrativa; el 23.4 es la parada antes de publicar. Cada tarea de P1 indica si necesita algo del propietario.
- Lo que el agente no puede verificar (revisión visual, Lighthouse, lector de pantalla, dispositivo real) se registra como "NOT VERIFIED".

## Task Dependency Graph

```json
{
  "waves": [
    { "id": 0, "tasks": ["1.1"] },
    { "id": 1, "tasks": ["1.2"] },
    { "id": 2, "tasks": ["1.3"] },
    { "id": 3, "tasks": ["3.1", "4.1", "5.1"] },
    { "id": 4, "tasks": ["3.2", "3.5", "3.7", "3.11", "3.13", "4.2"] },
    { "id": 5, "tasks": ["3.3", "3.4", "3.6", "3.8", "3.9", "3.10", "3.12", "3.14", "5.2"] },
    { "id": 6, "tasks": ["6.1", "7.1"] },
    { "id": 7, "tasks": ["7.2"] },
    { "id": 8, "tasks": ["9.1", "9.3", "10.1", "10.2", "10.3", "11.1", "11.3"] },
    { "id": 9, "tasks": ["9.2", "10.4", "11.2", "11.4"] },
    { "id": 10, "tasks": ["12.1"] },
    { "id": 11, "tasks": ["13.1"] },
    { "id": 12, "tasks": ["13.2", "13.3", "13.4", "16.1"] },
    { "id": 13, "tasks": ["13.5", "14.1"] },
    { "id": 14, "tasks": ["14.2"] },
    { "id": 15, "tasks": ["24.1"] },
    { "id": 16, "tasks": ["24.3", "25.1", "26.1"] },
    { "id": 17, "tasks": ["24.2", "25.2", "27.1", "28.1", "29.1"] },
    { "id": 18, "tasks": ["27.2", "28.2"] },
    { "id": 19, "tasks": ["30.1"] },
    { "id": 20, "tasks": ["31.1"] },
    { "id": 21, "tasks": ["31.2", "32.1"] },
    { "id": 22, "tasks": ["33.1"] },
    { "id": 23, "tasks": ["17.1"] },
    { "id": 24, "tasks": ["17.2"] },
    { "id": 25, "tasks": ["17.3"] },
    { "id": 26, "tasks": ["17.4"] },
    { "id": 27, "tasks": ["17.5"] },
    { "id": 28, "tasks": ["17.6"] },
    { "id": 29, "tasks": ["18.1", "19.1"] },
    { "id": 30, "tasks": ["18.2", "19.2", "20.1"] },
    { "id": 31, "tasks": ["18.3", "20.2", "21.1"] },
    { "id": 32, "tasks": ["18.4", "21.2"] },
    { "id": 33, "tasks": ["18.5", "21.3", "22.1", "22.8"] },
    { "id": 34, "tasks": ["21.4", "22.2", "22.6"] },
    { "id": 35, "tasks": ["21.5", "22.3", "22.7"] },
    { "id": 36, "tasks": ["22.4", "22.9"] },
    { "id": 37, "tasks": ["22.5", "22.10"] },
    { "id": 38, "tasks": ["23.1", "23.2"] },
    { "id": 39, "tasks": ["23.3"] },
    { "id": 40, "tasks": ["23.4"] }
  ]
}
```
