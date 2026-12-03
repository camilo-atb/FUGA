# Implementation Plan: landing de FUGA

## Overview

Este plan convierte `requirements.md` (D-L1 a D-L7) y `design.md` en tareas de código para la landing de FUGA, subproyecto Astro estático en `landing/`. Tiene dos grupos:

- **P0 (tareas 1 a 16):** la landing construible para la revisión visual del propietario. Termina con una parada obligatoria.
- **P1 (tareas 17 a 22):** **no empezar hasta que el propietario apruebe P0 visualmente, por escrito.**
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

### P1: no empezar hasta que el propietario apruebe P0 visualmente

> **Compuerta:** todas las tareas de este grupo requieren la aprobación escrita del propietario tras la revisión visual de P0. Cada tarea que publique algo o añada una dependencia requiere además aprobación explícita. Hasta que el propietario lo indique, siguen sin permitirse commits, push, tags y Releases, y sigue sin tocarse la app, el keystore, los APK, el tag y la Release `v1.0.0`.

- [ ] 17. Capturas reales
  - [ ] 17.1 Rellenar `media.json` con capturas reales y copiar los archivos
    - El propietario aporta las capturas (9 pantallas × 2 Temas) y la foto real de la etiqueta NFC; copiarlas a `landing/public/media/` (formatos web ligeros, dimensiones declaradas) y rellenar `dia`, `noche` y `alt` ES/EN en `media.json`. No generar ni simular imágenes de la app. Sin marcas de terceros.
    - Prueba primero: `tests/media.test.mjs` (rutas existentes, `width`/`height`, `alt` no vacío, una variante o dos). Verificar con `npm run check` y revisar el presupuesto de 600 000 bytes (imágenes del primer viewport).
    - _Requirements: 10.6, 10.10, 10.11, 10.12, 10.14, 10.16, 15.1, 15.3, 15.4_

- [ ] 18. Datos reales de la Release
  - [ ] 18.1 Rellenar `release.json` cuando la Release sea pública
    - Solo cuando el propietario confirme que la Release está pública y entregue URL de la Release, URL del APK, versión, fecha, tamaño y SHA-256 (de `docs/release-signing.md`, "Signed APKs", verificado por el propietario). Rellenar `releaseUrl`, `apkUrl`, `version`, `fecha`, `tamanoMB`, `sha256`, `repoUrl`, y `demoUrl`/`devpostUrl` si existen. No inventar ningún valor.
    - Prueba primero: ampliar `release.unit.test.mjs` con los valores reales; confirmar que el CTA pasa a `<a>` con `href` = `releaseUrl`, que se muestran versión, tamaño, huella y comandos de verificación, y que `npm run check` pasa.
    - _Requirements: 12.5, 12.8, 12.10, 12.12, 12.13, 13.5, 13.10_

  - [ ] 18.2 (Opcional) APK de Demo Feed
    - Solo si el propietario lo pide: ampliar `ReleaseConfig` y su validación con los campos del APK de Demo Feed (`demoFeedApkUrl`, tamaño y SHA-256 propios), una sección de descarga secundaria y nombre "Demo Feed". Pruebas primero en `release.unit.test.mjs` y `types.ts`.
    - _Requirements: 12.1, 12.12, 10.16_

- [ ] 19. CTA según dispositivo
  - [ ] 19.1 QR de escritorio
    - Proponer al propietario la dependencia `qrcode` (o un generador propio mínimo sin dependencia) y esperar su aprobación; justificarla en el README con una línea (R1.3). Mostrar un QR que apunte a `releaseUrl` solo en ventanas anchas sin pantalla táctil, generado en compilación, sin peticiones externas. Revisar el presupuesto de JavaScript.
    - Prueba primero: el QR codifica exactamente `releaseUrl` y no aparece si `releaseUrl` está vacío.
    - _Requirements: 1.3, 12.5, 15.2, 16.2_

  - [ ] 19.2 Aviso para iPhone/iPad
    - Mostrar un aviso visible de que FUGA es solo para Android cuando el sitio se abre desde un iPhone o iPad, sin ocultar el CTA, con detección en cliente sin identificadores persistentes. Probar la lógica de detección con cadenas de ejemplo.
    - _Requirements: 12.14, 16.13_

- [ ] 20. Secciones nuevas
  - [ ] 20.1 "Cómo probarla en 2 minutos"
    - Basada en `README.md` ("Try it without an NFC tag") y en `docs/delivery-state.md`. Textos ES/EN, entradas en Tabla_Fuentes, ranuras de captura si hacen falta. Pruebas y Verificador al día.
    - _Requirements: 9.7, 10.4, 17.14_

  - [ ] 20.2 Tabla de especificaciones técnicas
    - Solo hechos del `README.md`, el manifiesto y `release.json` (versión de Android mínima, permisos, almacenamiento, tamaño, firma). Sin datos sin origen. Entradas en Tabla_Fuentes.
    - _Requirements: 11.2, 12.2, 17.14_

  - [ ] 20.3 "Detrás de FUGA" (cómo se construyó con Kiro)
    - Contenido factual desde `.kiro/` y `README.md`, sin usar el logo de Kiro ni afirmaciones sin respaldo. Voz tranquila, sin puntuaciones de efectos ni métricas inventadas.
    - _Requirements: 13.2, 17.13, 17.14_

  - [ ] 20.4 "Hacia dónde puede crecer"
    - Reconciliar el conflicto C7: no incluir "planear una intención con un momento del día" (retirada por `visual-design.md` 1). Solo ideas coherentes con las reglas de producto y marcadas como futuras, sin prometer fechas.
    - _Requirements: 17.13, 17.14_

  - [ ] 20.5 Preguntas frecuentes
    - Respuestas respaldadas por `README.md` y `docs/delivery-state.md`, con entradas en Tabla_Fuentes. Elementos de acordeón accesibles por teclado (`details`/`summary`) sin JavaScript adicional.
    - _Requirements: 9.7, 14.6, 17.14_

  - [ ] 20.6 Contacto y autor desde `contact.json`
    - Rellenar `contact.json` con los datos que entregue el propietario; sin nombres de ejemplo. Probar con fixtures los campos presentes y ausentes y que el bloque se omite si no hay ninguno.
    - _Requirements: 13.6, 13.7_

- [ ] 21. SEO, medios y datos estructurados
  - [ ] 21.1 Datos estructurados `SoftwareApplication`
    - Solo con datos reales de `release.json` (versión, sistema operativo mínimo, URL). Un `<script type="application/ld+json">` con hash en el CSP o un archivo propio. Sin valoraciones ni métricas inventadas.
    - _Requirements: 15.10, 16.5, 17.14_

  - [ ] 21.2 `sitemap.xml` y `robots.txt`
    - Solo cuando el propietario entregue la URL pública (`site`); sin URLs inventadas.
    - _Requirements: 15.9, 15.10_

  - [ ] 21.3 Imagen Open Graph 1200×630
    - Reutilizar la geometría de `ClaroScene` en una ruta de generación de compilación o una imagen aportada por el propietario; añadir `og:*` y `twitter:*` con URL absoluta solo si hay `site`.
    - _Requirements: 15.10_

  - [ ] 21.4 Favicons PNG
    - Derivarlos del favicon SVG (fondo sólido `#0E1B20`, símbolo ≤70 %); añadir `apple-touch-icon` y las variantes necesarias.
    - _Requirements: 6.8, 15.8_

  - [ ] 21.5 Enlace al video de la demo
    - `<a href>` al video (sin reproductor de terceros incrustado) cuando el propietario entregue la URL, en `release.json` o `contact.json` según corresponda.
    - _Requirements: 16.8, 16.12_

- [ ] 22. Cierre de P1
  - [ ] 22.1 Medición con Lighthouse
    - El propietario ejecuta Lighthouse en modo móvil sobre `npm run preview`; registrar en el README las cuatro puntuaciones, la fecha y la versión de Lighthouse. Objetivo 95 o más; una puntuación menor no bloquea, pero se anota qué la causa.
    - _Requirements: 15.11_

  - [ ] 22.2 Revisión del inglés por el propietario y correcciones
    - Aplicar en `en.json` y en el README las correcciones de vocabulario, tono, precisión y naturalidad que indique el propietario, y marcar la revisión como hecha en el README. Ejecutar el Verificador.
    - _Requirements: 2.10, 19.6, 19.17_

  - [ ] 22.3 Conversión a WOFF2 (si el propietario la aprueba)
    - Convertir una sola vez, fuera del build, con el procedimiento de fontTools documentado en el README; copiar los `.woff2` a `public/fonts/`, cambiar `format('truetype')` por `format('woff2')` y las rutas en `base.css`, y repetir las mediciones de peso. No añadir dependencias de conversión al `package.json`.
    - _Requirements: 3.5, 15.1_

  - [ ] 22.4 Fijar `site`/`base` y preparar la publicación
    - Solo después de que el propietario entregue la URL pública y apruebe: fijar `site` y `base` (GitHub Pages `/FUGA`) en `astro.config.mjs`, activar `canonical` y `hreflang` (`es`, `en`, `x-default`), comprobar que `dist/` no contiene enlaces internos ni rutas de recursos sin el prefijo de `base`, y volver a ejecutar build, check y la comprobación de anchos. **No publicar** (ni commit, push o despliegue) sin aprobación explícita; la revisión del inglés debe estar registrada (R19.17).
    - Prueba primero: ampliar `base-head.test.mjs` con `site` y `base` definidos y una prueba que recorra `dist/` buscando rutas sin `base`.
    - _Requirements: 1.12, 2.8, 15.9, 19.17_

- [ ] 23. Checkpoint final de P1
  - Ensure all tests pass, ask the user if questions arise.

## Fuera de alcance (P2 y posteriores: documentado, no construido)

Teléfono pegajoso por pasos, paralaje, parpadeo de estrellas, video de bucle y dominio propio. También queda fuera de la landing cualquier cambio en la app, el keystore, los APK o la Release `v1.0.0`.

## Notes

- Las subtareas con `*` son opcionales (pruebas basadas en propiedades y pruebas de integración) y se pueden omitir en un MVP más rápido; los módulos que prueban siguen siendo obligatorios.
- Cada tarea cita los criterios de aceptación de `requirements.md` que cubre.
- Los checkpoints validan de forma incremental; el checkpoint 16 es la parada obligatoria de P0.
- Las propiedades 1 a 8 del diseño se implementan en las subtareas 3.3, 3.4, 3.6, 3.12, 3.9, 3.10, 3.14 y 3.8 respectivamente.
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
    { "id": 23, "tasks": ["17.1", "18.1"] },
    { "id": 24, "tasks": ["18.2", "19.2", "20.6"] },
    { "id": 25, "tasks": ["19.1", "20.1"] },
    { "id": 26, "tasks": ["20.2", "21.4"] },
    { "id": 27, "tasks": ["20.3", "21.1"] },
    { "id": 28, "tasks": ["20.4", "21.5"] },
    { "id": 29, "tasks": ["20.5", "21.3"] },
    { "id": 30, "tasks": ["22.1", "22.2", "22.3"] },
    { "id": 31, "tasks": ["22.4", "21.2"] }
  ]
}
```
