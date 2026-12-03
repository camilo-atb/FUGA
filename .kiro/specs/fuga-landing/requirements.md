# Requirements Document

## Introduction

Esta especificación define la **landing oficial de FUGA**, fase **P0**. La landing es la primera experiencia pública del producto: una pieza terminada, tranquila y con personalidad, que explica FUGA sin exagerar y sin inventar datos.

FUGA es una app Android local y privada que detecta cuándo una app observada se alarga y ofrece una Invitación voluntaria para volver a una Intención personal, con un Espacio NFC opcional y un Historial neutro. La landing es un **subproyecto Astro estático, independiente del código Android**, ubicado en `landing/` dentro del repositorio. No forma parte del APK y no cambia la lógica de la app.

**Alcance P0 (este documento):** estructura Astro; tokens visuales; navegación; selector de tema; ES/EN; héroe; escena del Claro; símbolo aprobado; explicación inicial de FUGA; sección "Cómo funciona" con ranuras para capturas reales; privacidad; CTA de descarga en estado "Próximamente"; pie de página; README con instrucciones locales. P0 termina con build sin errores, vista previa local, revisión responsive en móvil y escritorio, y **una parada para la revisión visual del propietario**.

**Fuera de alcance:** P1 y posteriores (ver "Fuera de alcance"). Documentadas, no construidas.

**Restricciones del propietario:** no hacer commits, push, tags ni Releases salvo que el propietario lo pida; no tocar el código de la app, el keystore, los APK ni la Release `v1.0.0`; el diseño y las tareas se crean después de cerrar estas decisiones; no se escribe código hasta la revisión del propietario.

**Estado de P0: reabierto por revisión visual del héroe (D-L8, 2 dic 2026).** El propietario no aprobó visualmente P0. Observó que el marcador "Screenshot pending" parece una caja puesta a la fuerza y domina el héroe, que la escena del Claro es una franja inferior y no el elemento principal, que hay espacio vacío y poca relación entre texto, escena e interacción, que la frase de intención queda aislada, que el encabezado concentra demasiados controles y que el conjunto se siente como una plantilla genérica de documentación o SaaS. Esta revisión modifica solo los criterios del héroe, del encabezado, del selector de tema y del CTA (Requisitos 3, 4, 5, 7, 8, 10, 12 y 19) y añade el Requisito 20 "Composición del héroe". Todos los demás criterios, los IDs de requisitos y las decisiones D-L1 a D-L7 se conservan sin cambios. P1 no cambia.

### Fuentes de verdad y orden de precedencia

| Prioridad | Fuente | Rige |
|---|---|---|
| 1 | Petición del propietario para esta spec | Alcance P0 y restricciones |
| 2 | `landing/landing-design.md` | Diseño y contenido de la landing |
| 3 | `.kiro/steering/visual-design.md` (el propietario lo llamó `docs/visual-design.md`, que no existe) | Paleta, tipografía, formas, voz y vocabulario |
| 4 | `.kiro/steering/rato-spec.md` (el propietario lo llamó `docs/rato-spec.md`, que no existe) y `.kiro/steering/product.md` | Vocabulario del Rato y reglas de producto |
| 5 | `branding/fuga-brand-spec.md` y `branding/fuga-symbol*.svg` | Símbolo C aprobado (D33) |
| 6 | `README.md` y `docs/delivery-state.md` | Hechos del producto: permisos, límites, estado |

### Conflictos detectados entre fuentes (no resueltos en silencio)

| # | Conflicto | Resolución usada en estos requisitos |
|---|---|---|
| C1 | `landing-design.md` 8.0 dice usar solo el wordmark "FUGA" "hasta que se apruebe el logo". El logo (símbolo C) ya fue aprobado el 1 dic 2026 (D33, `fuga-brand-spec.md`, `visual-design.md` 7). | Se sigue D33: símbolo + wordmark (Requisito 6). |
| C2 | `landing-design.md` 8.3 y 15 usan "session" como equivalente inglés de Rato. `rato-spec.md` (D32-N1) fija "Stay" y prohíbe "Session" como nombre de producto. | Se sigue `rato-spec.md`: "Stay" (Requisito 17). |
| C3 | `landing-design.md` 7 y `escena-dia/noche.svg` pintan el disco de luz en violeta (`intencion`). `visual-design.md` 3.1 reserva el violeta para la Intención y 8.1 usa `primario` para el disco del Claro de la app; la excepción de marca del violeta se limita al símbolo (`fuga-brand-spec.md`). | **Resuelto (D-L1, 2 dic 2026):** el propietario aprobó el disco de luz violeta en la escena. Representa la Intención y conecta con el símbolo C. Usa el token `--intencion` del Tema (`#5A48A6` en `dia`, `#BBA9F0` en `noche`), sin colores adicionales (Requisito 5). |
| C4 | `landing-design.md` 5 hace que el modo Auto siga la hora local. `visual-design.md` 11 hace que el tema de la app siga al sistema. | Se sigue `landing-design.md`: son productos distintos y el selector manual compensa. Se documenta en el README (Requisito 4). |
| C5 | `visual-design.md` 12 prohíbe las palabras "bloquear", "racha", "límite", etc., y deja pendiente la excepción para negaciones tranquilizadoras (17.2, punto 9). `landing-design.md` 8.3 y 8.4 las usan en negaciones. La petición del propietario las admite en negaciones. | Se admiten solo en negaciones listadas en una lista cerrada (Requisito 17). La petición del propietario prevalece sobre la excepción pendiente. |
| C6 | `landing-design.md` 8.2 propone el texto "esas apps están hechas para eso", una afirmación causal no respaldada por el repositorio. Las reglas de producto piden no afirmar efectos sobre la atención ni inventar datos. | **Resuelto (D-L4, 2 dic 2026):** el propietario aprobó el texto neutral, que no afirma causas (Requisito 9). |
| C7 | `landing-design.md` 8.10 propone como idea "Planear una intención con un momento del día", que `visual-design.md` 1 retiró (choca con "sin fechas"). | Esa sección es P1. Se deberá reconciliar al construirla. |
| C8 | La tabla de permisos de `landing-design.md` 8.5 es un ejemplo de formato y menciona "lista de apps instaladas", que no es un permiso declarado. `README.md` lista cinco permisos reales. | Se sigue el `AndroidManifest.xml` real y `README.md` (Requisito 11). |
| C9 | `landing-design.md` 8.3, paso 4, dice "Mide cuánto dura lo que querías hacer". `rato-spec.md` 1 prohíbe afirmar que se hizo una actividad. | Se usa texto neutral: tiempo en un Espacio o con una Intención (Requisito 10). |
| C10 | Opacidad de las crestas: `landing-design.md` 5 usa 0,20 y 0,36 en día; `visual-design.md` 8.1 usa 0,14 y 0,26 en la app. | Se sigue `landing-design.md` (decorativo, sin umbral WCAG). |
| C11 | `landing-design.md` 17 reparte el plan en días (miércoles a viernes) e incluye en P0 elementos que la petición reordena. | Se sigue el alcance P0 de la petición. |
| C12 | `landing-design.md` usa "Apps observadas" y `visual-design.md` 12 deja pendiente "Watched apps" en inglés. | Inglés: "Observed apps" (valor vigente). |
| C13 | `landing-design.md` 8.8 y 16 dicen "preguntar al autor" la licencia. `README.md` declara Apache License 2.0. | La licencia se toma del repositorio (Requisito 13). |
| C14 | `landing-design.md` menciona rutas `referencia/` y `docs/visual-design.md`. Los archivos reales están en `landing/` y `.kiro/steering/`. | Se usan las rutas reales. |
| C15 | Los colores del símbolo de dos tintas (`#8ED1AA`, `#BBA9F0`) tienen bajo contraste sobre el fondo del tema día (`#F2F6F3`). | **Resuelto (D-L2, 2 dic 2026):** en Tema `dia` se usa la variante monocroma con `--primario`; en `noche`, el símbolo de dos tintas aprobado. El favicon usa fondo sólido `#0E1B20` (Requisito 6). |
| C16 | Los títulos de `landing-design.md` 12 (63 y 61 caracteres) superan el límite de 60 del Requisito 15. | **Resuelto (D-L7, 2 dic 2026):** el propietario aprobó los títulos acortados del Requisito 15, criterio 6. |
| C17 | `landing-design.md` 8.1 y los Requisitos 7 y 8 originales componían el héroe con una Ranura_Captura de teléfono, la escena del Claro como franja inferior y un encabezado con anclas, Selector_Tema de tres opciones e idioma. El propietario no aprobó esa composición. | **Resuelto (D-L8, 2 dic 2026):** se sigue la revisión visual del héroe (Requisitos 5, 7, 8 y 20). Prevalece sobre `landing-design.md` 8.1 en lo que lo contradiga. |

### Decisiones del propietario (2 dic 2026)

- **D-L1 (Q1).** Se aprueba el disco de luz violeta en la escena: representa la Intención y conecta con el símbolo C. Usa `--intencion` (`#5A48A6` en `dia`, `#BBA9F0` en `noche`, valores de `visual-design.md` 3.2 Bosque), sin colores adicionales (Requisito 5, criterio 3).
- **D-L2 (Q2).** Se aprueba el símbolo monocromo con `--primario` en Tema `dia`; en `noche`, el símbolo de dos tintas aprobado. El favicon tiene fondo sólido `#0E1B20`, con el símbolo C de dos tintas centrado dentro de un área central de como máximo 70 % del lado, y nunca es transparente (Requisito 6, criterio 8).
- **D-L3 (Q3).** Los textos en inglés los redacta el implementador y quedan pendientes de revisión del propietario antes de P1 y antes de publicar la landing. La revisión comprueba vocabulario, tono, precisión y naturalidad (Requisito 2, criterio 10; Requisito 19, criterios 6 y 17).
- **D-L4 (Q4).** Se aprueba el texto neutral de "Qué es FUGA" en lugar del texto de `landing-design.md` 8.2 (Requisito 9).
- **D-L5 (Q5).** La URL pública y la ruta base siguen pendientes. No se inventan `canonical`, `hreflang`, `site`, `base`, URL de Release ni URL de APK. La configuración queda preparada para una futura publicación (probablemente GitHub Pages con `base` `/FUGA`), sin fijarla: `site` y `base` quedan vacíos o no definidos por defecto y el README documenta cómo fijarlos (Requisito 1, criterio 12; Requisito 2, criterios 8 y 9; Requisito 15, criterio 9).
- **D-L6 (Q6).** Node 24.12.0 se fija con `.nvmrc` (versión exacta `24.12.0`) y `engines.node` (`>=24.12.0`). npm 11.6.2 se documenta en el README y, opcionalmente, `packageManager: "npm@11.6.2"` (Requisito 1, criterio 11; Requisito 19, criterio 1).
- **D-L7 (Q7).** Se aprueban los títulos SEO: ES "FUGA: app para Android que te ayuda a volver a lo importante" y EN "FUGA: an Android app to help you come back to what matters" (Requisito 15, criterio 6).
- **D-L8 (revisión visual del héroe, 2 dic 2026).** Se reabre P0 por la revisión visual del propietario. Decisiones: (1) ningún marcador de captura con borde discontinuo ni marco de teléfono dentro del primer viewport; la ranura `hero-inicio` deja de renderizarse en el héroe y permanece solo en `media.json`, el Registro de Pendientes y el informe del Verificador; las capturas reales entran en P1; (2) la escena del Claro es el elemento visual principal del héroe, a sangre como fondo integrado, con el texto superpuesto y contraste de al menos 4,5:1 comprobado; (3) composición editorial asimétrica, sin dos columnas, que relaciona el símbolo C, la luz violeta, las crestas, la frase de intención y el mensaje de volver a lo importante; (4) h1 grande, subtítulo breve y una sola línea compacta de plataforma y dispositivo; (5) la frase de intención rotatoria forma parte de la escena; (6) encabezado reducido a marca, idioma y un único control compacto de tema, con las anclas fuera del encabezado; (7) el CTA "Próximamente" es una acción secundaria temporal (tonal o con contorno) con una sola línea de explicación, y vuelve a ser primario cuando exista la Release; (8) se conservan privacidad, accesibilidad, presupuesto de rendimiento, CSP, ausencia de datos inventados y movimiento reducido, sin paralaje, sin estrellas animadas, sin video y sin QR; (9) no se simulan capturas ni interfaces de la App. El inglés sigue pendiente de revisión del propietario (D-L3).
- **D-L8, ajustes de implementación (propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario).** Detalle en `design.md`, "Hero composition (D-L8)", tabla "Desviaciones a confirmar por el propietario". Donde estos ajustes contradicen un criterio de abajo, prevalece el ajuste, y el criterio afectado lo indica: (1) el disco se mapea en la caja del Héroe y no con la fórmula de `x` del `viewBox` (Requisito 5, criterio 7); (2) posiciones por defecto sin JavaScript (Requisito 5, criterio 10); (3) el encabezado es transparente solo con la página arriba del todo (Requisito 7, criterio 3); (4) las ranuras pendientes usan una superficie tonal y no un borde discontinuo, y `dashed` queda prohibido en todo el sitio (Requisito 10, criterios 7 y 8; Requisito 20, criterios 7 y 8); (5) la escena añade un arco estático del anillo C y el Héroe un velo de legibilidad, y el enlace al repositorio pasa al pie (Requisito 5, criterios 3 y 17; Requisito 7, criterios 10 y 11).

### Pendientes reales

- URL pública y ruta base del sitio.
- Release publicada: URL de Release, URL de APK, versión, tamaño y SHA-256 en la landing.
- Capturas reales.
- Video.
- Datos de contacto.
- Revisión final del inglés por el propietario.

## Glossary

- **Landing**: subproyecto Astro estático en `landing/` que produce el sitio público de FUGA.
- **Sitio_Compilado**: salida de `npm run build` (`landing/dist/`).
- **App**: la aplicación Android FUGA (módulos `:app`, `:domain`, `:demo-feed`). Fuera del alcance de esta spec.
- **Claro_Escena**: ilustración SVG en línea del héroe (cielo, disco de luz, tres crestas, estrellas de noche), inspirada en `escena-dia.svg` y `escena-noche.svg`.
- **Tema**: valor `dia` o `noche` aplicado al documento mediante `data-tema`.
- **Modo_Tema**: elección de la persona: `auto`, `dia` o `noche`. Se guarda en `localStorage` con la clave `fuga-tema` (ausente = auto).
- **Selector_Tema**: un único botón compacto del encabezado, con icono y nombre accesible, que cicla entre los tres Modo_Tema "Automático por hora", "Día" y "Noche" y expone el Modo_Tema vigente como estado (D-L8).
- **Héroe**: primera sección de la página. Contiene el `<h1>`, el subtítulo, la línea de plataforma, el CTA primario de descarga, la frase rotatoria y, como fondo a sangre, el Claro_Escena (D-L8).
- **Config_Release**: archivo único `landing/src/data/release.json` con versión, fecha, `apkUrl`, `releaseUrl`, `repoUrl`, tamaño, SHA-256, `minAndroid`, `demoUrl` y `devpostUrl`.
- **Release**: GitHub Release del APK. A la fecha de esta spec no es pública.
- **Ranura_Captura**: componente que reserva el lugar de una captura o foto real de la App y la muestra como pendiente mientras no exista el archivo.
- **Config_Medios**: archivo `landing/src/data/media.json` que lista las Ranuras_Captura y el archivo real de cada una (vacío = pendiente).
- **Config_Contacto**: archivo `landing/src/data/contact.json` con nombre, portafolio, GitHub, LinkedIn y correo (vacíos mientras estén pendientes).
- **Verificador**: script `npm run check` de `landing/` que ejecuta las comprobaciones automáticas citadas en estos requisitos y no usa dependencias de red.
- **Lista_Negaciones**: archivo `landing/src/i18n/negations.json` con las frases exactas donde se admiten palabras de la lista prohibida.
- **Palabras_Prohibidas**: lista de `visual-design.md` 12 y su equivalente en inglés: bloquear/block, restringir/restrict, límite/limit, tiempo de pantalla/screen time, racha/streak, logro/achievement, puntos/points, adicción/addiction, debes/must, castigo/punishment, fallaste/you failed.
- **Vocabulario_Oficial**: Intención/Intention, Invitación/Invitation, Espacio/Space, Llegada/Arrival, Rato/Stay, Historial/History, Detección/Detection, Apps observadas/Observed apps.
- **Fuente_Autoalojada**: archivo de fuente servido desde `public/fonts/` del propio sitio.
- **Tabla_Fuentes**: tabla del README de `landing/` que asocia cada afirmación factual de la landing con su archivo de origen y su estado (Confirmada o Pendiente).
- **Pendiente**: dato o material que el propietario aún no ha entregado. Nunca se rellena con un valor inventado.

## Requirements

### Requirement 1: Estructura e independencia del subproyecto

**User Story:** Como propietario del repositorio, quiero que la landing sea un subproyecto Astro separado del código Android, para que no entre al APK ni altere la lógica de la app.

#### Acceptance Criteria

1. THE Landing SHALL residir en `landing/` con su propio `package.json`, `package-lock.json`, `astro.config.mjs`, `tsconfig.json`, `src/`, `public/` y `README.md`.
2. THE Landing SHALL usar Astro en modo estático (`output: 'static'`), TypeScript y CSS plano con variables, sin integraciones de React, Vue ni Svelte en `package.json` ni en `astro.config.mjs`.
3. THE Landing SHALL limitar sus dependencias de ejecución y desarrollo a `astro` y a los paquetes de TypeScript que `astro check` o `tsc` requieran, y cada dependencia adicional SHALL justificarse en el README con una línea que indique el motivo.
4. THE Landing SHALL organizar sus fuentes en `src/data/`, `src/i18n/`, `src/layouts/`, `src/components/`, `src/pages/` y `src/styles/`, y sus recursos públicos en `public/fonts/`, `public/media/` y `public/licenses/`.
5. WHEN se ejecuta `npm install` y luego `npm run build` en `landing/` sobre un árbol limpio sin `node_modules/` ni `dist/`, THE Landing SHALL producir `landing/dist/` con al menos un `index.html` y terminar ambos comandos con código de salida 0.
6. IF `npm run build` falla, THEN THE Landing SHALL terminar con código de salida distinto de 0 y no dejar un `landing/dist/` presentado como compilación válida.
7. THE Landing SHALL no estar referenciada por `settings.gradle`, `settings.gradle.kts` ni por ningún `build.gradle*` del repositorio, comprobado con una búsqueda de la cadena `landing` en esos archivos que devuelva 0 coincidencias.
8. WHEN se ejecuta `gradlew :app:assembleDebug` con `landing/` presente, THE App SHALL compilar con código de salida 0 y el APK resultante SHALL contener 0 entradas cuya ruta provenga de `landing/`.
9. WHEN termina el trabajo de P0, THE Landing SHALL haber modificado solo archivos bajo `landing/`, `.kiro/specs/fuga-landing/` y, como máximo, una línea nueva en `.gitignore`, comprobado con `git status` y `git diff --stat` sin entradas fuera de esas rutas.
10. THE Landing SHALL mantener `escena-dia.svg`, `escena-noche.svg`, `referencia-escena.png` y `landing-design.md` fuera de `landing/public/` y fuera de `landing/dist/`, comprobado con 0 coincidencias de esos nombres en ambos directorios.
11. THE Landing SHALL fijar Node 24.12.0 con un archivo `.nvmrc` cuyo contenido sea exactamente `24.12.0` y con `engines.node` igual a `>=24.12.0` en `package.json`, SHALL documentar en el README esa versión y npm 11.6.2, y MAY declarar `packageManager: "npm@11.6.2"` en `package.json`.
12. THE Landing SHALL entregar `astro.config.mjs` con `site` y `base` vacíos o no definidos por defecto, sin ninguna URL pública ni ruta base inventadas (la publicación probable es GitHub Pages con `base` `/FUGA`, pero no se fija), y el README SHALL documentar cómo fijar ambos valores. WHERE el sitio se publique bajo una subruta, THE Landing SHALL tomar `site` y `base` de `astro.config.mjs` y construir todas las rutas de recursos, enlaces internos y fuentes relativas a `base`, de modo que `landing/dist/` no contenga ningún enlace interno ni ruta de recurso que empiece por `/` sin el prefijo de `base`.

### Requirement 2: Internacionalización español e inglés

**User Story:** Como visitante de habla hispana o inglesa, quiero leer la landing en mi idioma, para entender FUGA sin traducir por mi cuenta.

#### Acceptance Criteria

1. THE Landing SHALL servir el español en la ruta `/` (idioma predeterminado) y el inglés en la ruta `/en/`.
2. THE Landing SHALL almacenar todo texto visible, atributo `alt`, `aria-label`, título y descripción meta en `src/i18n/es.json` y `src/i18n/en.json`, sin texto fijo en los componentes.
3. IF `es.json` y `en.json` no tienen exactamente el mismo conjunto de claves (incluidas las claves anidadas), THEN THE Verificador SHALL terminar con código de salida distinto de cero y listar cada clave que falta, indicando en qué archivo falta.
4. IF algún valor de `es.json` o `en.json` es una cadena vacía o contiene solo espacios en blanco, THEN THE Verificador SHALL terminar con código de salida distinto de cero y listar la clave y el archivo afectados.
5. THE Landing SHALL declarar el atributo `lang` con el valor `es` en el elemento `<html>` de las páginas bajo `/` y con el valor `en` en las páginas bajo `/en/`.
6. THE Landing SHALL mostrar en el encabezado de cada página un selector de idioma, visible sin desplazamiento ni interacción previa, cuyo enlace apunte a la página equivalente del otro idioma (`/` ↔ `/en/`), con un área táctil de al menos 48 × 48 px CSS y un texto accesible que nombre el idioma de destino.
7. WHEN una persona abre una ruta de la Landing, THE Landing SHALL responder con el contenido del idioma de esa ruta y con una respuesta sin redirección, sea cual sea el idioma configurado en el navegador.
8. WHERE la configuración define la URL pública del sitio, THE Landing SHALL emitir en cada página `<link rel="alternate" hreflang>` para `es`, `en` y `x-default` (este último apuntando a la versión en español) con URLs absolutas, y `<link rel="canonical">` con la URL absoluta de la propia página.
9. IF la URL pública del sitio no está definida (estado por defecto, D-L5: `site` y `base` sin fijar), THEN THE Landing SHALL omitir `canonical` y `hreflang` en lugar de emitir URLs inventadas, y la compilación SHALL completarse sin error.
10. THE Landing SHALL marcar en el README que los textos en inglés fueron redactados por el implementador (D-L3) y están pendientes de revisión del propietario antes de P1 y antes de publicar la landing; la revisión comprueba vocabulario, tono, precisión y naturalidad.

### Requirement 3: Tokens visuales y tipografía autoalojada

**User Story:** Como propietario, quiero que la landing use la misma identidad visual que la app, para que ambas se reconozcan como un solo producto.

#### Acceptance Criteria

1. THE Landing SHALL definir en `src/styles/tokens.css` todas las variables CSS listadas en `landing-design.md` sección 5 para el Tema `dia` (valores de Bosque claro) y para el Tema `noche` (valores de Bosque oscuro), con los valores hexadecimales idénticos a los de `visual-design.md` 3.2 para cada rol equivalente.
2. WHILE el atributo `data-tema` no está presente en el elemento raíz, THE Landing SHALL aplicar el Tema `dia`, de modo que la página se muestre completa y legible con JavaScript desactivado.
3. WHILE el Tema `dia` está activo, THE Landing SHALL declarar `color-scheme: light`; WHILE el Tema `noche` está activo, THE Landing SHALL declarar `color-scheme: dark`.
4. THE Landing SHALL usar Figtree para títulos, cuerpo y botones, y Fraunces únicamente para las frases en voz de la persona (intenciones y citas), sin usar Fraunces en ningún otro elemento.
5. THE Landing SHALL servir Figtree (pesos 400, 500 y 600) y Fraunces (peso 400) desde archivos propios del sitio como Fuente_Autoalojada con `font-display: swap`, sin ninguna solicitud de fuente a un origen externo. El formato preferido es `woff2`; IF solo existe la fuente de la app en TTF u OTF (instancia estática de Fraunces con peso 400, SOFT 100 y WONK 0), THEN THE Landing SHALL servir ese formato disponible, declarado con su formato real en `@font-face`, hasta que exista una conversión a `woff2` aprobada por el propietario.
6. THE Landing SHALL incluir en `public/licenses/` el texto completo de la licencia SIL Open Font License 1.1 y el aviso de derechos de Figtree y de Fraunces, y SHALL enlazar ambos documentos desde el pie de página de cada página, con enlaces que respondan sin error.
7. THE Landing SHALL precargar (`preload`) como máximo dos archivos de fuente por página.
8. THE Landing SHALL aplicar la escala tipográfica de `landing-design.md` sección 6: H1 `clamp(2.75rem, 9vw, 6rem)` (D-L8: protagonismo del lenguaje visual), frase rotatoria `clamp(1.5rem, 3vw, 2.25rem)`, H2 `clamp(1.75rem, 3.5vw, 2.5rem)`, cuerpo de 18 px con interlineado de 28 px y nota de 13 px como mínimo.
9. THE Landing SHALL limitar el contenido a un ancho máximo de 1120 px y las columnas de texto a un máximo de 65 caracteres por línea (`max-width: 65ch`).
10. THE Landing SHALL aplicar botones en píldora de 56 px de alto, superficies con radio de 20 px, espaciados múltiplos de 4 px y márgenes laterales de 20 px en anchos menores a 768 px y de 32 px en anchos de 768 px o más, sin ninguna sombra (`box-shadow` y `text-shadow` ausentes).
11. THE Landing SHALL mostrar como máximo un botón primario (relleno `--primario`) por vista. WHILE el CTA de descarga está en estado "Próximamente" (Requisito 12, criterio 3), THE Landing SHALL no mostrar ningún botón con relleno `--primario` en la vista, y WHEN el CTA se habilita (Requisito 12, criterio 5), THE CTA SHALL ser el único botón primario (D-L8).
12. THE Verificador SHALL calcular la razón de contraste WCAG 2.x de los pares siguientes en los Temas `dia` y `noche`, y SHALL fallar con un resultado que indique el par y el Tema afectados IF algún par de texto tiene una razón menor que 4,5:1 o algún componente o borde funcional tiene una razón menor que 3:1. Pares de texto (4,5:1): `--texto` sobre `--fondo`, `--texto-suave` sobre `--fondo`, `--texto-suave` sobre `--superficie`, `--sobre-primario` sobre `--primario`, `--sobre-primario-suave` sobre `--primario-suave`, `--primario` sobre `--fondo` (cuando se use como texto) e `--intencion` sobre `--fondo`. Pares de componente o borde funcional (3:1): `--primario` sobre `--fondo` (cuando se use como icono, foco o borde).

### Requirement 4: Tema automático por hora, selector manual y sin parpadeo

**User Story:** Como visitante, quiero que la página se vea de día o de noche según mi hora y poder cambiarlo, para leer con comodidad a cualquier hora.

#### Acceptance Criteria

1. THE Landing SHALL incluir en el `<head>`, antes del primer pintado, un script en línea que lea `localStorage` (`fuga-tema`), calcule la hora local con `new Date()` y asigne `data-tema` (`dia` o `noche`), `data-modo` (`auto`, `dia` o `noche`) y `data-hora` (entero de 0 a 23) al elemento raíz.
2. WHEN la página se carga y `fuga-tema` no contiene exactamente `dia` ni `noche` (valor ausente, vacío o cualquier otro texto) y la hora local es mayor o igual que 6:00 y menor que 18:00, THE Landing SHALL aplicar el Tema `dia` con Modo_Tema `auto`.
3. WHEN la página se carga y `fuga-tema` no contiene exactamente `dia` ni `noche` y la hora local es menor que 6:00 o mayor o igual que 18:00, THE Landing SHALL aplicar el Tema `noche` con Modo_Tema `auto`.
4. WHEN `fuga-tema` contiene exactamente `dia` o `noche`, THE Landing SHALL aplicar ese Tema, con Modo_Tema igual a ese valor, sin considerar la hora.
5. IF la lectura, la escritura o la eliminación en `localStorage` lanza una excepción, THEN THE Landing SHALL continuar en Modo_Tema `auto`, aplicar el Tema `dia` o `noche` según la hora local, mantener operable el Selector_Tema para la sesión en curso sin persistir la elección, y no mostrar ningún mensaje de error ni escribir en la consola.
6. THE Landing SHALL obtener la hora únicamente del reloj del navegador, con 0 solicitudes de red, sin geolocalización y sin consulta de IP, para determinar el Tema.
7. THE Selector_Tema SHALL ser un único botón de al menos 48×48 px CSS con un icono distinto para cada Modo_Tema (sin emoji), que cicle en el orden "Automático por hora", "Día", "Noche" y vuelva a "Automático por hora" (en inglés "Automatic by time", "Day" y "Night"), operable con teclado (Tab, Enter y Espacio), con indicador de foco visible, con un nombre accesible que incluya el Modo_Tema vigente (por ejemplo "Tema: Día. Cambiar tema") y con el Modo_Tema vigente expuesto también como texto accesible o `aria-label` actualizado, sin depender solo del icono ni del color. WHEN el Modo_Tema cambia, THE Landing SHALL anunciarlo con un elemento `role="status"` de texto oculto visualmente (D-L8).
8. WHEN el Modo_Tema pasa a "Día" o "Noche", THE Landing SHALL guardar `dia` o `noche` en `fuga-tema` y aplicar el Tema elegido en menos de 100 ms.
9. WHEN el Modo_Tema pasa a "Automático por hora", THE Landing SHALL eliminar `fuga-tema` y aplicar en menos de 100 ms el Tema `dia` o `noche` que corresponda a la hora local de ese momento.
10. WHEN cambia el Tema, THE Landing SHALL actualizar el atributo `content` de `<meta name="theme-color">` al valor de color de `--fondo` del nuevo Tema.
11. WHEN la página se carga por primera vez, THE Landing SHALL mostrarse ya en el Tema final, con 0 fotogramas pintados en el Tema predeterminado y sin transición visible desde él.
12. WHEN el Tema cambia por acción de la persona, THE Landing SHALL transicionar colores y fondo en 600 ms.
13. WHILE el visitante tiene `prefers-reduced-motion: reduce`, THE Landing SHALL aplicar el cambio de Tema con una transición de 0 ms.
14. WHILE JavaScript está desactivado, THE Landing SHALL mostrarse en el Tema `dia` y ocultar el Selector_Tema.
15. WHEN la persona cambia de idioma o recarga la página, THE Landing SHALL conservar el Modo_Tema elegido, y en Modo_Tema `auto` SHALL recalcular el Tema con la hora local de ese momento.
16. WHILE el Modo_Tema es `auto` y la página permanece abierta, THE Landing SHALL mantener el Tema calculado en la carga, sin reevaluar la hora ni cambiar de Tema al cruzar las 6:00 o las 18:00, hasta que la persona recargue la página, cambie de idioma o vuelva a elegir "Automático por hora" (en P0 no hay temporizador ni reevaluación al recuperar el foco).
17. THE Landing SHALL documentar en el README que el Modo_Tema `auto` obedece a la hora local y no a `prefers-color-scheme` (conflicto C4), y que en P0 el Tema `auto` no se reevalúa con la página abierta.

### Requirement 5: Escena del Claro y movimiento reducido

**User Story:** Como visitante, quiero ver una escena de crestas y luz que cambia con la hora, para sentir la calma de FUGA desde el primer momento.

#### Acceptance Criteria

1. THE Claro_Escena SHALL ser un único SVG en línea, con `viewBox` de proporción 1440×720 y `preserveAspectRatio="xMidYMid slice"`, que cubra el Héroe completo a sangre en sus cuatro lados como fondo integrado (ancho del SVG igual a 100 % del ancho de la ventana y alto igual al alto del Héroe, sin márgenes ni barra de desplazamiento horizontal), de modo que el texto del Héroe se superponga a la escena y la escena no sea una franja inferior (D-L8).
2. THE Claro_Escena SHALL tomar todos sus colores de las variables CSS del Tema vigente y SHALL no duplicarse en dos SVG separados por Tema (un solo elemento `<svg>` en el documento).
3. THE Claro_Escena SHALL contener: un cielo con degradado vertical de `--fondo` a una mezcla de 55 % `--fondo` y 45 % `--primario-suave`; un disco de luz de 30 px de radio con resplandor radial de 260 px de radio, ambos en `--intencion` (D-L1: `#5A48A6` en Tema `dia` y `#BBA9F0` en Tema `noche`, sin colores adicionales); dos crestas lejanas en `--primario` con opacidades `--cresta-lejana` y `--cresta-media`; y una cresta cercana rellena con `--fondo`. Las medidas en px se expresan en unidades del `viewBox` (1440×720). Propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario: la escena añade, entre el resplandor y el disco, un único arco estático de trazo (`--primario` al 40 % de opacidad, 2,5 unidades de grosor, 270° de apertura, radio de 64 unidades, centrado en el disco, abertura orientada como la C de `branding/fuga-symbol.svg`) que evoca el anillo del símbolo C; es decorativo, no se anima por sí mismo y no añade colores.
4. THE Claro_Escena SHALL reproducir la geometría de las tres crestas de `escena-dia.svg` y `escena-noche.svg` (curvas de las rutas con base en y≈430, 525 y 615, en unidades del `viewBox`), con una tolerancia de ±4 unidades en los puntos de control respecto a los archivos de origen.
5. WHILE el Tema es `noche`, THE Claro_Escena SHALL mostrar entre 40 y 50 estrellas de radio entre 1 y 1,8 px y opacidad entre 0,25 y 0,70, en posiciones fijas definidas en el SVG (mismas posiciones en cada carga).
6. WHILE el Tema es `dia`, THE Claro_Escena SHALL ocultar las estrellas (opacidad 0 o `display: none`; ninguna estrella visible).
7. THE Claro_Escena SHALL posicionar el disco con `t = clamp(horasDesdeInicioDelPeriodo / 12, 0, 1)`, `x = ancho · (0,12 + 0,76·t)` e `y = alto · (0,50 − 0,34·sen(π·t))`, donde `ancho` y `alto` son las dimensiones del `viewBox` (1440 y 720), el periodo de día va de 6:00 a 18:00 y el de noche de 18:00 a 6:00 (hora local del dispositivo, con resolución de minutos; `horasDesdeInicioDelPeriodo` es fraccionaria, p. ej. 9:30 en día da 3,5). Propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario: `t` se calcula como se indica, pero la posición del disco se mapea en la caja del Héroe y no con las fórmulas de `x` e `y` del `viewBox`, que quedan superadas donde contradigan este mapeo: WHILE el ancho de la ventana es de 768 px o más, `x` está entre el 66 % y el 90 % del ancho del Héroe (`0,66 + 0,24·t`) e `y` entre el 16 % y el 44 % de su alto (`0,44 − 0,28·sen(π·t)`); WHILE el ancho es menor que 768 px, `x` está entre el 50 % y el 78 % del ancho (`0,50 + 0,28·t`) e `y` entre 96 y 136 px CSS (`136 − 40·sen(π·t)`), medida desde el borde superior del Héroe. El resultado se convierte a unidades del `viewBox` según `preserveAspectRatio="xMidYMid slice"`. Con este mapeo el núcleo del disco no queda bajo el bloque de texto. Los criterios 8 y 9 siguen determinando `t`.
8. WHERE el Tema coincide con el periodo de la hora local (`dia` entre 6:00 y 17:59, `noche` entre 18:00 y 5:59), THE Claro_Escena SHALL calcular el disco con la hora local actual según el criterio 7.
9. WHERE el Tema elegido por la persona no coincide con el periodo de la hora local, THE Claro_Escena SHALL calcular el disco con el periodo del Tema elegido y con `horasDesdeInicioDelPeriodo` igual a la hora local actual proyectada dentro de ese periodo, es decir, el mismo desplazamiento en horas desde el inicio del periodo de la hora local (p. ej. Tema `dia` a las 21:00: el desplazamiento es 3 h desde las 18:00, por lo que `t` = 0,25).
10. IF JavaScript no está disponible o falla antes de calcular la posición, THEN THE Claro_Escena SHALL mostrar el disco en la posición por defecto, en unidades del `viewBox`, de `x` = 1080 e `y` = 190 WHILE el ancho de la ventana es de 768 px o más, y de `x` = 800 e `y` = 100 WHILE es menor (propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario; sustituye a `t` = 0,5, `x` = 720, `y` = 115,2, que caería sobre el bloque de texto), y las estrellas según el Tema por defecto del documento, sin errores visibles ni contenido ausente.
11. WHEN la persona cambia el Tema, THE Claro_Escena SHALL mover el disco a su nueva posición con la misma transición de 600 ms de los colores, con la misma curva de aceleración.
12. THE Héroe, y con él el Claro_Escena, SHALL tener una altura de `100svh` con un mínimo de 560 px CSS, en escritorio y en móvil. IF el contenido del Héroe no cabe en esa altura (por ejemplo con tamaño de texto al 200 %), THEN THE Héroe SHALL crecer solo lo necesario para contenerlo, sin recortar texto y sin dejar bandas vacías (D-L8).
13. THE Claro_Escena SHALL ser decorativa y llevar `aria-hidden="true"`, sin elementos enfocables en su interior ni texto accesible (`<title>`, `<desc>`).
14. THE Claro_Escena SHALL omitir el bloque `<metadata>` y cualquier manifiesto C2PA presente en `escena-dia.svg` y `escena-noche.svg`, y su peso SHALL ser de 12 KB o menos sin comprimir.
15. WHILE el visitante tiene `prefers-reduced-motion: reduce`, THE Claro_Escena SHALL omitir toda transición y animación (duración 0 ms), incluido el cambio de Tema, y mostrar el disco ya asentado en su posición final.
16. THE Claro_Escena SHALL no incluir animación continua ni parpadeo de estrellas en P0.
17. THE Landing SHALL colocar todo texto del Héroe (`<h1>`, subtítulo, línea de plataforma, línea de explicación del CTA y frase rotatoria) sobre zonas de la escena cuyo color de fondo sea determinista, y THE Verificador SHALL calcular, en los Temas `dia` y `noche`, la razón de contraste de `--texto` y de `--texto-suave` (esta última solo para la línea de plataforma y la línea de explicación del CTA) contra cada uno de estos fondos, y SHALL fallar con el par y el Tema afectados IF alguna razón es menor que 4,5:1: `--fondo`; la mezcla del cielo (55 % `--fondo` y 45 % `--primario-suave`); `--intencion` al 35 % de opacidad sobre `--fondo` (resplandor máximo del disco); `--primario` con la opacidad `--cresta-lejana` sobre `--fondo`; `--primario` con la opacidad `--cresta-media` sobre `--fondo`. El texto SHALL no solaparse con el núcleo del disco (círculo de 30 unidades de radio) a ninguna hora, comprobado en la revisión visual del propietario con las horas 6, 12, 17, 18 y 0 (D-L8). Propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario: todo texto del Héroe en `--texto-suave` o `--intencion` SHALL llevar un velo de legibilidad, que es un fondo plano de `--fondo` al 70 % de opacidad con radio de 12 px, sin degradado, sombra ni desenfoque; con el velo, THE Verificador SHALL exigir 4,5:1 para esos textos también contra el solapamiento de la cresta media sobre la lejana y contra el resplandor máximo sobre ese solapamiento, y SHALL fallar IF un texto de esas dos tintas dentro del Héroe carece del velo. El arco del criterio 3 se incluye como fondo posible (`--primario` al 40 % sobre `--fondo`).
18. THE Claro_Escena SHALL expresar la relación con el símbolo C usando el mismo motivo geométrico (un punto circular de luz) y el color `--intencion` del Tema (D-L1); en Tema `noche` el disco y el punto de luz del símbolo comparten el mismo color `#BBA9F0`. En Tema `dia` el símbolo conserva su variante monocroma (Requisito 6, criterio 6) y el disco usa `--intencion`, sin añadir colores (D-L8).

### Requirement 6: Símbolo aprobado y wordmark

**User Story:** Como propietario, quiero que la landing use el símbolo C aprobado sin alterarlo, para mantener la identidad de marca.

#### Acceptance Criteria

1. THE Landing SHALL usar como fuente del símbolo los archivos `branding/fuga-symbol.svg` y `branding/fuga-symbol-mono.svg`, copiados a `src/` o `public/` con la geometría y los colores del archivo de dos tintas idénticos a los de origen. La única tinta que la Landing aplica fuera de los archivos es la de la variante monocroma, definida en el criterio 6.
2. THE Landing SHALL mostrar, en el encabezado y en el pie de página, el símbolo junto al texto "FUGA" en Figtree 600, escrito como texto real y no como imagen (conflicto C1: logo aprobado D33).
3. THE Landing SHALL mostrar el símbolo con proporción 1:1 y con un margen libre de al menos 25 % de su ancho en los cuatro lados, sin que ningún otro elemento invada ese margen.
4. THE Landing SHALL mostrar el símbolo sin degradados, sombras, filtros, contornos, rotaciones, deformaciones ni texto superpuesto.
5. WHILE el Tema es `noche`, THE Landing SHALL mostrar el símbolo de dos tintas (`#8ED1AA` y `#BBA9F0`).
6. WHILE el Tema es `dia`, THE Landing SHALL mostrar la variante monocroma con la tinta `--primario`, porque el símbolo de dos tintas no alcanza 3:1 sobre `#F2F6F3` (conflicto C15). El archivo monocromo de origen no se edita, y la razón de contraste entre la tinta aplicada y el fondo del Tema `dia` es de al menos 3:1.
7. WHEN el símbolo aparece junto al texto "FUGA", THE Landing SHALL marcarlo como decorativo con `aria-hidden="true"`. WHEN el símbolo aparece sin el texto "FUGA" al lado, THE Landing SHALL exponerlo con el nombre accesible "FUGA".
8. THE Landing SHALL publicar un favicon en formato SVG derivado de los archivos aprobados, con la geometría del símbolo sin cambios. El favicon SHALL tener fondo sólido `#0E1B20` con el símbolo C de dos tintas centrado, dentro de un área central de como máximo 70 % del lado, y nunca con fondo transparente (D-L2).
9. THE Landing SHALL no incluir el archivo de concepto `assets/brand/fuga-mark-concept.png` y no crear ningún logotipo, wordmark gráfico ni SVG de wordmark nuevos.
10. IF el contenido de un archivo de símbolo copiado en `src/` o `public/` difiere del de su origen en `branding/`, THEN THE Landing SHALL fallar la verificación de construcción e indicar cuál archivo difiere.

### Requirement 7: Navegación y encabezado

**User Story:** Como visitante, quiero moverme por la página con claridad desde el teclado o el dedo, para llegar a lo que busco.

#### Acceptance Criteria

1. THE Landing SHALL mostrar en el encabezado, en este orden visual de izquierda a derecha, únicamente el símbolo y el wordmark "FUGA" a la izquierda, y a la derecha el selector de idioma y el Selector_Tema (un único botón compacto, Requisito 4, criterio 7), sin enlaces de ancla ni menú en el encabezado (D-L8). THE Landing SHALL ofrecer los enlaces de ancla "Cómo funciona", "Privacidad" y "Descargar" en una lista de navegación `nav` con nombre accesible dentro del pie de página, y cada enlace de ancla SHALL llevar al `id` de la sección con ese nombre.
2. THE Landing SHALL ofrecer "Saltar al contenido" como primer elemento enfocable de la página; WHEN la persona lo activa, THE Landing SHALL mover el foco a `<main>` y desplazar la vista hasta él.
3. WHILE la página se desplaza, THE Landing SHALL mantener el encabezado fijo en la parte superior con fondo `--fondo` al 90 % de opacidad, sin desenfoque (`backdrop-filter` ausente), excepto mientras la página está arriba del todo, donde el encabezado SHALL ser transparente sobre el Héroe (propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario); sin JavaScript el encabezado conserva siempre el fondo al 90 %. Y el texto y los iconos del encabezado SHALL mantener una razón de contraste de al menos 4,5:1 (texto) y 3:1 (iconos y bordes) contra el color resultante de mezclar `--fondo` al 90 % sobre cualquier contenido que pase por debajo, en los dos temas.
4. WHEN la persona navega a un ancla (por clic, teclado o URL con fragmento), THE Landing SHALL dejar el título de la sección destino completamente visible, sin quedar tapado por el encabezado fijo, usando un margen de desplazamiento al menos igual a la altura del encabezado más 16 px.
5. THE Landing SHALL mantener la misma estructura del encabezado en todos los anchos (marca a la izquierda, idioma y tema a la derecha), sin menú móvil ni botón de menú (D-L8), y cada control del encabezado SHALL medir al menos 48×48 px CSS.
6. WHILE el ancho de la ventana es de 320 px, THE Landing SHALL mostrar el wordmark, el selector de idioma y el Selector_Tema en una sola fila, sin desbordamiento horizontal de la página.
7. WHEN la persona navega con teclado por el encabezado, THE Landing SHALL mantener el orden de foco igual al orden visual: marca, selector de idioma, Selector_Tema.
8. WHEN la persona activa un enlace de ancla del pie de página, THE Landing SHALL llevar el foco y la vista a la sección destino conforme al criterio 4.
9. WHILE JavaScript está desactivado, THE Landing SHALL mantener accesibles y visibles el selector de idioma y los enlaces de ancla del pie de página, y SHALL ocultar el Selector_Tema (Requisito 4, criterio 14).
10. WHERE `repoUrl` de Config_Release tenga un valor no vacío, THE Landing SHALL mostrar un enlace al repositorio en el pie de página, no en el encabezado, con `rel="noopener noreferrer"` (propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario).
11. IF `repoUrl` está vacío, THEN THE Landing SHALL omitir el enlace al repositorio, sin dejar un enlace roto, deshabilitado ni un espacio vacío en el pie de página.
12. THE Landing SHALL usar los elementos semánticos `header`, `nav` (con nombre accesible), `main`, `footer` y `section`, y cada `section` SHALL tener un encabezado propio al que esté asociada.

### Requirement 8: Héroe y contenido de los primeros 5 segundos

**User Story:** Como visitante, quiero entender en segundos qué es FUGA, que es solo para Android y cómo conseguirla, para decidir si me interesa.

#### Acceptance Criteria

1. THE Landing SHALL mostrar en el héroe exactamente un `<h1>` por idioma, con el texto "Vuelve a lo que querías hacer." (ES) y su equivalente inglés.
2. THE Landing SHALL mostrar bajo el `<h1>`, como texto visible en el HTML servido, un subtítulo breve de una sola oración y de 140 caracteres como máximo (puntos de código) que diga que FUGA te invita a volver a una intención tuya y que no bloquea nada. La mención de la etiqueta NFC pasa a la sección "Cómo funciona" (D-L8).
3. THE Landing SHALL mostrar dentro del primer viewport, en ventanas de 360×800 y de 1280×720, la frase "Para Android 10 o superior" (y su equivalente inglés), derivada de `minAndroid` de Config_Release.
4. THE Landing SHALL integrar esa frase y una nota veraz de que la App se ha probado en un solo dispositivo (Motorola Edge 60 Fusion, Android 16), según `README.md`, en una única línea compacta de texto (un solo párrafo de dos oraciones como máximo, de 13 px como mínimo y de dos líneas como máximo a 360 px de ancho), sin tarjeta ni borde (D-L8).
5. THE Landing SHALL mostrar el CTA primario de descarga (Requisito 12) dentro del primer viewport, sin desplazamiento, en ventanas de 360×800 y de 1280×720.
6. WHILE el CTA de descarga está en estado "Próximamente" ("Coming soon" en inglés), es decir, como el elemento no interactivo del Requisito 12, THE Landing SHALL presentarlo como una acción secundaria temporal con estilo tonal (`--primario-suave`) o con contorno, nunca con relleno `--primario`, y cualquier otra acción del héroe SHALL tener estilo secundario o terciario según `visual-design.md` sección 6. WHEN el CTA se habilita (Requisito 12, criterio 5), THE Landing SHALL presentarlo como la acción primaria del héroe (D-L8).
7. THE Landing SHALL mostrar bajo el `<h1>` una frase rotatoria en Fraunces con ejemplos de Intención en voz de la persona, tomados de `landing-design.md` 8.1: en el Tema `dia`, la lista de día (caminar, estudiar, entrenar, llamar a mi mamá, cocinar); en el Tema `noche`, la lista de noche (leer, dormir temprano, escribir, conversar sin pantallas, mirar el cielo).
8. WHILE la frase rotatoria está activa, THE Landing SHALL cambiarla cada 4 s con un fundido de 300 ms, durante un máximo de 6 cambios, y luego dejar visible la última frase mostrada sin más cambios.
9. THE Landing SHALL ofrecer un botón "Pausar" / "Reanudar" para la frase rotatoria que cumpla lo siguiente (WCAG 2.2.2, aplicable porque la rotación dura hasta 24 s, más de 5 s):
   - es operable con teclado (Tab y Enter o Espacio);
   - tiene un objetivo táctil de al menos 48×48 px CSS;
   - tiene un nombre accesible que cambia según el estado.

   Al pulsar "Pausar" la frase vigente se queda fija, y al pulsar "Reanudar" la rotación continúa con los cambios que quedaban de los 6.
10. WHILE el visitante tiene `prefers-reduced-motion: reduce`, THE Landing SHALL mostrar solo la primera frase de la lista vigente, sin rotación, sin fundido y sin el botón "Pausar" / "Reanudar".
11. IF JavaScript no está disponible, THEN THE Landing SHALL mostrar la primera frase de la lista vigente como texto fijo, sin el botón "Pausar" / "Reanudar", con el resto del héroe intacto.
12. THE Landing SHALL exponer a los lectores de pantalla un texto estático equivalente que enumere las 5 frases de la lista vigente, y SHALL marcar el contenedor de la frase rotatoria con `aria-live="off"`.
13. THE Landing SHALL ubicar la frase rotatoria dentro del Claro_Escena, anclada sobre la zona de las crestas y cerca del disco de luz, como el ritmo del héroe y no como una línea aislada al final (D-L8). THE Landing SHALL reservar para la frase rotatoria una altura igual a la de la frase más larga de la lista vigente, calculada a 360 px CSS de ancho y con escala de fuente de 200 %, de modo que ni el cambio de frase ni la carga de la fuente desplacen ningún otro elemento del héroe (cambio acumulado de diseño de 0 en el héroe).
14. THE Landing SHALL NOT renderizar en el héroe ninguna Ranura_Captura, marcador con borde discontinuo ni marco de teléfono, ni simular una pantalla de la App; la ranura `hero-inicio` permanece en Config_Medios y en el Registro de Pendientes, y el Verificador la informa como pendiente (Requisito 10, criterio 17; D-L8).
15. THE Landing SHALL mostrar el Claro_Escena como fondo a sangre del héroe, decorativo y oculto a las tecnologías de asistencia, según el Requisito 5, criterio 1.
16. WHEN un visitante lee solo el contenido visible del primer viewport en 360×800, THE Landing SHALL comunicar que es una app, que es para Android, cómo conseguirla (CTA) y que invita sin bloquear, y SHALL presentar el contenido del héroe en este orden de lectura en el DOM y en el visual: `<h1>`, subtítulo, línea de plataforma y dispositivo, CTA con su línea de explicación, frase rotatoria; el Claro_Escena es el fondo y no ocupa un lugar en ese orden, comprobado en la revisión visual del propietario.

### Requirement 9: Explicación inicial de FUGA

**User Story:** Como visitante, quiero una explicación breve y veraz de qué hace FUGA y qué no hace, para saber si encaja conmigo.

#### Acceptance Criteria

1. THE Landing SHALL incluir la sección "Qué es FUGA" cuyo cuerpo en español (D-L4) sea, literalmente: "A veces abres una app por un momento y terminas lejos de lo que querías hacer. FUGA no te regaña ni te bloquea: te recuerda, con tus propias palabras, a qué querías volver." El equivalente inglés lo redacta el implementador (D-L3) y queda pendiente de revisión del propietario. La sección SHALL tener un máximo de 4 frases por idioma (contando la cita opcional como una frase), sin cifras ni porcentajes, y sin ninguna palabra de las Palabras_Prohibidas fuera de la Lista_Negaciones, de modo que el Verificador pueda contar frases y detectar dígitos en las versiones `es` y `en`. La frase "no te regaña ni te bloquea" (y su equivalente inglés) SHALL figurar en la Lista_Negaciones.
2. WHERE la sección incluya una cita, THE Landing SHALL mostrarla en Fraunces como una sola frase en primera persona, idéntica a una de las Intenciones de ejemplo del Requisito 8, criterio 7 (`landing-design.md` 8.1), sin atribuirla a una persona real y sin comillas de testimonio. La cita es opcional: el texto aprobado tiene 2 frases, de modo que una cita Fraunces mantiene el total en 3, por debajo del máximo de 4. THE Landing SHALL NOT usar el texto original de `landing-design.md` 8.2.
3. THE Landing SHALL redactar esa sección sin atribuir intención ni diseño a otras apps y sin verbos de efecto sobre la atención, el bienestar o la salud (por ejemplo "mejora", "reduce", "aumenta", "cura", "ayuda a concentrarte" y sus equivalentes en inglés), de modo que el Verificador falle si encuentra alguno en la sección (conflicto C6 resuelto, D-L4).
4. THE Landing SHALL declarar, en la sección de explicación o en la de privacidad y en ambos idiomas, que FUGA no bloquea apps, que no tiene rachas, puntos ni metas, que no declara permiso de Internet y que no pide cuenta ni correo, y cada una de esas cinco afirmaciones SHALL tener una entrada en la Tabla_Fuentes con `README.md` ("What FUGA is not") o el manifiesto como origen.
5. THE Landing SHALL describir la Invitación como una notificación voluntaria con exactamente tres acciones ("Ver opciones", "Más tarde", "Ahora no", y sus equivalentes ingleses de la App), que aparece unos segundos en pantalla sin sonido ni vibración, y SHALL no usar expresiones de obligación ("debes", "tienes que", "must", "have to"); la afirmación sobre sonido y vibración SHALL tener una entrada en la Tabla_Fuentes cuyo origen sea `docs/delivery-state.md` y que indique que se verificó en el Motorola Edge 60 Fusion.
6. THE Landing SHALL describir la Llegada como el registro de que el teléfono estuvo cerca de una etiqueta NFC, sin afirmar que prueba una actividad y sin verbos que asuman la actividad (por ejemplo "leíste").
7. THE Landing SHALL mantener en `landing/README.md` una Tabla_Fuentes con una fila por cada afirmación factual de la sección, con columnas de identificador de afirmación, texto en español, texto en inglés, archivo de origen, ubicación en ese archivo y estado (`Confirmada` o `Pendiente`), y cada afirmación factual del texto SHALL llevar el identificador de su fila.
8. IF el Verificador encuentra en la sección una afirmación sin identificador, un identificador sin fila en la Tabla_Fuentes, una fila sin archivo de origen existente en el repositorio, o una fila `Confirmada` cuyo origen no sea `README.md`, `docs/delivery-state.md` o el manifiesto, THEN THE Verificador SHALL terminar con código de salida distinto de cero y listar cada incumplimiento.
9. IF una afirmación está en estado `Pendiente` en la Tabla_Fuentes, THEN THE Landing SHALL mantener el texto fuera de la página publicada, o marcado como pendiente en el README, hasta que el propietario la apruebe y la fila pase a `Confirmada`; la comprobación de que el texto de origen respalda realmente la afirmación es una revisión manual del propietario, no del Verificador.

### Requirement 10: Sección "Cómo funciona" con ranuras para capturas reales

**User Story:** Como visitante, quiero ver los cuatro pasos de FUGA en orden, para entender cómo se usa, y como propietario quiero reservar el lugar de cada captura real sin mostrar imágenes inventadas.

#### Acceptance Criteria

1. THE Landing SHALL mostrar una sección "Cómo funciona" con exactamente cuatro pasos numerados del 1 al 4, porque forman una secuencia real: (1) elegir apps e Intención; (2) recibir una Invitación; (3) llegar a un Espacio con NFC; (4) empezar un Rato.
2. THE Landing SHALL redactar los pasos en ES y EN con los textos de `landing-design.md` 8.3, ajustados a los hechos de `README.md` y al vocabulario oficial de `visual-design.md` sección 12, con cada texto de paso de 160 caracteres como máximo y sin concatenar cadenas.
3. THE Landing SHALL redactar el paso 4 describiendo el tiempo, en minutos, en un Espacio o con una Intención, sin afirmar que se realizó una actividad y sin usar verbos como "leíste", "lo lograste" o "completaste" (conflicto C9).
4. THE Landing SHALL mostrar bajo el paso 3 la aclaración "¿No tienes una etiqueta NFC? También puedes empezar un rato a mano." y su equivalente inglés, respaldada por `README.md` ("Try it without an NFC tag").
5. THE Landing SHALL representar cada paso con una Ranura_Captura cuyo contenido esperado sea: paso 1, Apps observadas e Intenciones; paso 2, Invitación; paso 3, foto real de la etiqueta NFC y Llegada; paso 4, Rato e Historial.
6. THE Config_Medios SHALL listar cada Ranura_Captura (incluida la del héroe) con un identificador único, el texto `alt` en ES y EN, el tipo de contenido (`captura` o `foto`), y la ruta del archivo real para Tema `dia` y Tema `noche`, con cadena vacía en cada ruta mientras la variante sea Pendiente.
7. WHILE ambas rutas de una Ranura_Captura están vacías en Config_Medios, THE Landing SHALL mostrar un marcador visible con el texto "Captura real próximamente" (y su equivalente inglés "Real screenshot coming soon") dentro de un marco de proporción fija, y el marcador SHALL mostrarse también en la versión publicada para revisión de la fase P0 (propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario; sustituye al texto "Captura pendiente" / "Screenshot pending").
8. THE Landing SHALL presentar el marcador de una Ranura_Captura como una superficie tonal (`--superficie`, radio de 20 px, sin borde, sin borde discontinuo y sin sombra) con el texto del criterio 7 y el contenido esperado en texto, sin simular barras, botones, listas ni ningún elemento de pantalla de la App (propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario; sustituye al marco con borde discontinuo y al identificador visible de la ranura).
9. WHERE una Ranura_Captura es de tipo `foto` (paso 3), THE Landing SHALL mostrar el archivo real en un marco de proporción fija sin bisel ni contorno de teléfono, y para tipo `captura` SHALL usar el marco de teléfono.
10. WHEN ambas rutas de una Ranura_Captura están definidas, THE Landing SHALL renderizar dos elementos `<img>` (uno por Tema) dentro de la ranura, cada uno con `width`, `height` y `alt` descriptivo en el idioma vigente, y SHALL ocultar mediante CSS el que no coincida con el valor de `data-tema` vigente, sin usar `media="(prefers-color-scheme)"`.
11. IF solo una de las dos rutas de una Ranura_Captura está definida, THEN THE Landing SHALL renderizar un único `<img>` con esa ruta y mostrarlo en ambos Temas, sin mostrar el marcador "Captura real próximamente".
12. IF una ruta definida en Config_Medios no corresponde a un archivo existente, THEN THE Verificador SHALL terminar con código de salida distinto de cero e imprimir el identificador de la ranura y la ruta faltante.
13. WHEN se ejecuta `npm run build` o `npm run check`, THE Verificador SHALL imprimir la lista de Ranuras_Captura Pendientes (ambas rutas vacías) con su identificador, y SHALL imprimir también las que tengan una sola variante.
14. THE Landing SHALL no incluir ninguna imagen, captura, maqueta o ilustración de pantallas de la App que no sea una captura o foto real aportada por el propietario.
15. THE Landing SHALL mostrar los cuatro pasos apilados en orden vertical en cualquier ancho de ventana de 320 px o más, sin disposición pegajosa (esa disposición es P2).
16. THE Landing SHALL no mostrar marcas de terceros en capturas, textos ni ejemplos (decisión D24), y SHALL nombrar la App de demostración "Demo Feed".
17. THE Landing SHALL NOT mostrar ninguna Ranura_Captura ni marcador "Captura real próximamente" dentro del primer viewport de 360×800 ni de 1280×720, y la ranura `hero-inicio` SHALL no renderizarse en ninguna parte visible de la página en P0 mientras no exista una captura real; THE Verificador SHALL informarla como pendiente y fallar IF el HTML compilado contiene un elemento de la ranura `hero-inicio` dentro del héroe (D-L8). Las capturas reales entran en P1.

### Requirement 11: Privacidad y permisos

**User Story:** Como visitante preocupado por mi privacidad, quiero saber qué datos usa FUGA y qué permisos pide, para confiar en instalarla.

#### Acceptance Criteria

1. THE Landing SHALL mostrar una sección de privacidad cuyo titular visible sea "Todo se queda en tu teléfono." en la versión en español y su equivalente en la versión en inglés.
2. THE Landing SHALL declarar en la sección de privacidad únicamente hechos respaldados por `README.md` y por el `AndroidManifest.xml` principal de `:app`, y SHALL incluir estos cinco: la App no declara el permiso `INTERNET`; los datos viven en el almacenamiento privado de la App (Room y DataStore); las copias de seguridad están excluidas; la transferencia entre dispositivos está excluida; no hay cuentas, analíticas ni servidor.
3. THE Landing SHALL declarar que la base de datos local no está cifrada y que los datos se pierden al desinstalar la App, según `README.md`.
4. THE Landing SHALL declarar que NFC no es un mecanismo de seguridad y que FUGA guarda el SHA-256 del token de la etiqueta y no el token.
5. THE Landing SHALL incluir una tabla de permisos con exactamente cinco filas, una por cada permiso de la plataforma Android declarado en el `AndroidManifest.xml` principal de `:app` en el momento de redactarla: `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC`, `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_SPECIAL_USE`, cada una con su motivo en una frase de como máximo 25 palabras y sin términos técnicos sin explicar (conflicto C8).
6. THE Landing SHALL incluir, junto a la tabla de permisos, una nota que indique que `com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` es un permiso interno que AndroidX añade a la App, que no es un permiso de la plataforma, que no concede acceso a datos del teléfono y que por eso no figura como fila de la tabla.
7. THE Landing SHALL indicar que el NFC es opcional y que la exención de batería es un paso voluntario que no corresponde a ningún permiso declarado.
8. THE Landing SHALL explicar que la ausencia del permiso `INTERNET` se comprueba leyendo los permisos declarados en el manifiesto, y SHALL NOT indicar la ruta "Ajustes → Apps → FUGA → Permisos" como medio de comprobación, porque `INTERNET` es un permiso normal que esa pantalla no muestra aunque la App lo declare.
9. WHERE `repoUrl` tenga un valor, THE Landing SHALL ofrecer un enlace al `AndroidManifest.xml` principal de `:app` en el repositorio como medio de verificación.
10. WHERE `repoUrl` tenga un valor, THE Landing SHALL ofrecer también la instrucción de listar los permisos del APK instalable con `aapt2 dump permissions` como medio de verificación adicional. Hecho verificado el 1 dic 2026: `aapt2 dump permissions` sobre el `fuga-1.0.0.apk` firmado no mostró `INTERNET` (origen: `docs/release-signing.md`, sección "Signed APKs (1 Dec 2026)").
11. IF `repoUrl` está vacío, THEN THE Landing SHALL NOT afirmar que el código está disponible para revisión ni enlazar al manifiesto, y SHALL limitar la verificación a la instrucción de `aapt2 dump permissions` sobre el APK.
12. THE Landing SHALL NOT afirmar mejoras de atención o salud, ni compatibilidad con dispositivos distintos de los indicados en `README.md`.
13. THE README de `landing/` SHALL incluir una regla de mantenimiento que exija revisar la tabla de permisos y la nota del permiso interno cada vez que cambie el `AndroidManifest.xml` principal de `:app`, y THE Verificador SHALL NOT leer ese manifiesto, para mantener la independencia del subproyecto.

### Requirement 12: CTA de descarga y configuración de la Release

**User Story:** Como visitante, quiero un botón de descarga honesto que no me lleve a enlaces falsos, y como propietario quiero activarlo cambiando un solo archivo cuando exista la Release.

#### Acceptance Criteria

1. THE Landing SHALL leer los datos de descarga exclusivamente de Config_Release (`landing/src/data/release.json`) con los campos `version`, `fecha`, `apkUrl`, `releaseUrl`, `repoUrl`, `tamanoMB`, `sha256`, `minAndroid`, `demoUrl` y `devpostUrl`, y SHALL describir en Config_Release únicamente el APK de FUGA; el APK de Demo Feed queda fuera de Config_Release en P0 (es P1).
2. THE Landing SHALL entregar Config_Release con todos los campos vacíos o nulos, salvo `minAndroid` con valor "10 (API 29)".
3. WHILE `apkUrl` o `releaseUrl` están vacíos en Config_Release, THE Landing SHALL mostrar el CTA en estado "Próximamente" ("Coming soon" en inglés) como un elemento no interactivo (`<span>`, sin `href`, sin `role="button"`, sin `tabindex` y fuera del orden de foco por teclado), con estilo tonal o con contorno y no con relleno `--primario` (Requisito 8, criterio 6), con una opacidad del 38 % aplicada solo a ese elemento, y SHALL mostrar junto a él una única línea de texto visible, de 60 caracteres como máximo, con opacidad del 100 % y contraste de al menos 4,5:1 sobre la escena en ambos Temas (Requisito 5, criterio 17), que explique que aún no hay un APK publicado (D-L8).
4. WHILE el CTA está en "Próximamente", THE Landing SHALL no incluir ningún atributo `href` ni URL, ni real ni de relleno, en ese elemento, y SHALL no emitir ninguna solicitud de red por ese elemento al cargar la página ni al interactuar con él (clic, toque o teclado).
5. WHEN `apkUrl` y `releaseUrl` contienen cada uno una URL absoluta con esquema `https://`, THE Landing SHALL mostrar el CTA "Descargar el APK" como un enlace `<a>` habilitado cuyo `href` es el valor de `releaseUrl`, con `rel="noopener noreferrer"`, y SHALL no usar `apkUrl` como destino de ese enlace.
6. IF `apkUrl` o `releaseUrl` contiene un valor no vacío que no es una URL `https://` válida (esquema distinto de `https`, sin host, con espacios o no analizable), THEN THE Verificador SHALL fallar con un mensaje que indique el campo y el motivo, y THE Landing SHALL mantener el CTA en estado "Próximamente".
7. IF `sha256` contiene un valor no vacío que no tiene exactamente 64 caracteres hexadecimales (0-9, a-f, A-F), o `tamanoMB` contiene un valor no vacío que no es un número finito mayor que 0, THEN THE Verificador SHALL fallar con un mensaje que indique el campo y el motivo, y THE Landing SHALL omitir el dato inválido.
8. WHERE `version`, `tamanoMB` y `sha256` tengan valor válido, THE Landing SHALL mostrar versión, tamaño en MB y huella SHA-256 junto con los comandos de verificación `Get-FileHash` y `sha256sum`, e indicar que la comparación de la huella no distingue entre mayúsculas y minúsculas (`Get-FileHash` devuelve mayúsculas y `sha256sum` minúsculas).
9. IF `version`, `tamanoMB` o `sha256` están vacíos, THEN THE Landing SHALL omitir ese dato, y los comandos de verificación si falta `sha256`, sin mostrar marcadores de relleno ni valores por defecto.
10. WHERE `demoUrl` o `devpostUrl` tengan una URL `https://` válida, THE Landing SHALL mostrar el enlace correspondiente con `rel="noopener noreferrer"`; IF están vacíos, THEN THE Landing SHALL omitirlo.
11. THE Landing SHALL no mostrar la insignia de Google Play, el logotipo del robot de Android ni afirmar distribución por Play Store; el texto de plataforma SHALL ser "Para Android".
12. THE Landing SHALL no usar acortadores de enlaces ni redirecciones en ninguna URL de descarga, y SHALL no exigir que `apkUrl` y `releaseUrl` compartan dominio con `repoUrl`, solo el esquema `https://`.
13. THE Landing SHALL no incluir en el repositorio ningún APK, keystore ni dato de firma, y Config_Release SHALL contener solo URLs públicas, versión, tamaño y huella.
14. WHERE el sitio se abra desde un iPhone o iPad, THE Landing SHALL mantener visible la frase "Para Android" (el aviso específico por dispositivo es P1).

**Nota de diseño (no es criterio):** el estado "Próximamente" usa un `<span>` y no un `<button disabled>` ni un `<a>` con `aria-disabled`. Un elemento no interactivo no crea un foco inútil ni promete una acción, y su texto lo leen los lectores de pantalla como texto normal. La opacidad del 38 % es aceptable en el control porque WCAG exime a los componentes inactivos. La explicación va fuera del control, con contraste completo, para que el motivo siempre sea legible.

### Requirement 13: Pie de página

**User Story:** Como visitante, quiero un pie de página sobrio con la información verificable del proyecto, para saber quién lo hizo y bajo qué licencia, sin datos inventados.

#### Acceptance Criteria

1. THE Landing SHALL mostrar en el pie de página el símbolo, el texto "FUGA" y la frase "Hecha con calma, para volver a lo importante." en español, o su equivalente inglés cuando el idioma activo sea el inglés.
2. THE Landing SHALL mostrar en el pie de página el texto "Hecha para Kiroween 2026" (y su equivalente inglés), dato respaldado por `README.md`, solo como texto y sin usar el logo ni la marca de Kiro o de Kiroween.
3. WHEN la Landing se construye y el archivo `LICENSE` existe en la raíz del repositorio (el directorio padre de `landing/`) en el momento de la construcción, THE Landing SHALL mostrar en el pie de página la línea "Apache License 2.0", tomada de `README.md`, y SHALL aplicarla también a la propia Landing, sin mostrar una segunda licencia distinta.
4. IF el archivo `LICENSE` no existe en la raíz del repositorio o no es accesible porque la Landing se construye fuera del repositorio, THEN THE Landing SHALL completar la construcción sin error, SHALL omitir la línea de licencia y SHALL registrarla como Pendiente en el README de `landing/`.
5. WHERE la línea de licencia se muestre y `repoUrl` de Config_Release tenga un valor, THE Landing SHALL enlazar la línea al archivo `LICENSE` de ese repositorio; si `repoUrl` está vacío, THE Landing SHALL mostrar la línea como texto sin enlace.
6. WHERE un campo de Config_Contacto (nombre, portafolio, GitHub, LinkedIn o correo) tenga valor, THE Landing SHALL mostrar ese campo en el pie de página; THE Landing SHALL omitir cada campo sin valor y SHALL omitir el bloque de contacto completo, incluido su encabezado, cuando ningún campo tenga valor. THE Landing SHALL NOT usar el nombre de ejemplo de `landing-design.md` 8.12 mientras el propietario no lo confirme.
7. WHERE el correo tenga valor, THE Landing SHALL enlazarlo con `mailto:` y SHALL NOT incluir un formulario de contacto.
8. THE Landing SHALL mostrar en el pie de página un único aviso de privacidad del sitio: "Esta página no usa cookies ni analíticas. Solo guarda tu preferencia de tema en este navegador." (y su equivalente inglés). El Requisito 16, criterio 11, remite a este aviso.
9. THE Landing SHALL mostrar en el pie de página los nombres de las fuentes "Figtree" y "Fraunces" y un enlace al texto de la licencia SIL OFL 1.1.
10. WHERE `version` de Config_Release tenga valor, THE Landing SHALL mostrar la versión en el pie de página; IF `version` no tiene valor, THEN THE Landing SHALL omitir esa línea.
11. THE Landing SHALL incluir en el atributo `rel` de todo enlace externo (con origen distinto al de la Landing) los valores `noopener` y `noreferrer`.

### Requirement 14: Accesibilidad

**User Story:** Como visitante con distintas capacidades y dispositivos, quiero que la landing sea operable y legible, para usarla con teclado, lector de pantalla, zoom o movimiento reducido.

#### Acceptance Criteria

1. THE Landing SHALL tener como objetivo el cumplimiento de WCAG 2.2 nivel AA en ambos Temas y en ambos idiomas, y ese objetivo SHALL considerarse verificado solo cuando los criterios 2 a 16 pasen y la revisión manual del criterio 17 quede registrada.
2. WHEN un elemento interactivo recibe foco por teclado (`:focus-visible`), THE Landing SHALL mostrar sobre él un anillo de foco de 2 px en `--primario` con una separación (offset) de 2 px.
3. THE Landing SHALL mantener una razón de contraste de al menos 3:1 entre el anillo de foco y el fondo adyacente, y entre los bordes o iconos que identifican un componente interactivo y su fondo adyacente (WCAG 1.4.11), en ambos Temas.
4. WHEN un elemento interactivo recibe foco por teclado, THE Landing SHALL mantenerlo al menos parcialmente visible, sin quedar oculto por el encabezado fijo ni por otro contenido superpuesto (WCAG 2.4.11).
5. THE Landing SHALL ofrecer en todo elemento interactivo un área táctil de al menos 24×24 px CSS sin solapamiento con otros objetivos (WCAG 2.5.8), y de al menos 48×48 px CSS como criterio propio de FUGA, excepto los enlaces dentro de un párrafo de texto, que quedan exentos del mínimo de 48×48 px.
6. THE Landing SHALL ser operable por completo con teclado, incluidos el Selector_Tema, el selector de idioma, el menú móvil y el control de pausa de la frase rotatoria, con orden de foco igual al orden visual y sin trampas de foco.
7. WHEN el menú móvil se abre o se cierra con teclado, THE Landing SHALL mover el foco al interior del menú al abrirlo y devolverlo al control que lo abrió al cerrarlo con la tecla Escape o con el control de cierre.
8. THE Landing SHALL usar una jerarquía de encabezados sin saltos de nivel, con un único `<h1>` por página.
9. THE Landing SHALL mostrar enlaces con texto descriptivo, sin textos genéricos como "haz clic aquí" o "leer más" sin contexto.
10. THE Landing SHALL declarar el idioma de la página en el atributo `lang` de `<html>` y, en el selector de idioma, SHALL marcar cada opción con su propio atributo `lang` y su nombre en ese idioma ("English" con `lang="en"` y "Español" con `lang="es"`).
11. WHILE el visitante tiene `prefers-reduced-motion: reduce`, THE Landing SHALL desactivar la rotación de frases, las transiciones de Tema y toda animación, y SHALL mostrar una sola frase estática.
12. THE Landing SHALL no transmitir información únicamente mediante color, y SHALL acompañar el estado seleccionado o activo del Selector_Tema y del selector de idioma con texto o un icono además del color.
13. WHEN la ventana mide 320 px CSS de ancho (equivalente a 400 % de zoom en una ventana de 1280 px), THE Landing SHALL mostrar todo el contenido y las funciones sin desplazamiento horizontal en dos dimensiones, con excepción de contenido que requiera esa disposición por su naturaleza (WCAG 1.4.10).
14. WHEN el visitante amplía la página al 200 % o aumenta el tamaño de texto del navegador al 200 %, THE Landing SHALL mostrar todo el contenido sin pérdida, sin solapamiento y sin desplazamiento horizontal.
15. WHEN el visitante aplica el espaciado de texto de WCAG 1.4.12 (interlineado 1,5, espacio entre párrafos 2 veces el tamaño de fuente, espaciado de letras 0,12 y de palabras 0,16 veces el tamaño de fuente), THE Landing SHALL mostrar todo el contenido y las funciones sin pérdida ni solapamiento.
16. THE Landing SHALL no incluir contenido que destelle más de 3 veces por segundo ni reproducir audio.
17. THE Landing SHALL incluir en el README de `landing/` el procedimiento manual de revisión con teclado, zoom al 200 % y 400 %, espaciado de texto y un lector de pantalla, con una tabla de resultados por Tema e idioma, y SHALL marcar como "no verificada" cualquier revisión que no se haya realizado.

### Requirement 15: Rendimiento y SEO

**User Story:** Como visitante en una conexión móvil, quiero que la página cargue rápido y que los buscadores y los enlaces compartidos la entiendan, para encontrarla y abrirla sin espera.

#### Acceptance Criteria

1. THE Sitio_Compilado SHALL pesar como máximo 600 KB (600 000 bytes) en la carga inicial de la página `/`, sin contar videos. La carga inicial es la suma de los bytes de HTML, CSS, JavaScript, fuentes e imágenes que el navegador pide al abrir `/` sin hacer scroll ni interactuar. Se mide sobre los archivos de `dist`: los textos (HTML, CSS, JavaScript) se cuentan comprimidos con gzip y las fuentes y las imágenes se cuentan tal como están en disco. Las imágenes con `loading="lazy"` quedan fuera de la suma.
2. THE Sitio_Compilado SHALL incluir como máximo 15 KB (15 360 bytes) de JavaScript en total, medido como la suma del tamaño gzip de todos los archivos `.js` de `dist`, incluido el JavaScript en línea del HTML.
3. THE Landing SHALL declarar los atributos `width` y `height` en el 100 % de las etiquetas `<img>` y reservar en el HTML o el CSS las dimensiones o la relación de aspecto de cada marcador de Ranura_Captura, de modo que el Cumulative Layout Shift atribuible a imágenes y marcadores sea 0.
4. THE Landing SHALL usar `loading="lazy"` en toda imagen que no esté en el primer viewport (360 × 800 px CSS) y SHALL NOT usarlo en la imagen que sí esté en él.
5. THE Landing SHALL emitir en cada página un `<title>` de entre 1 y 60 caracteres y un `<meta name="description">` de entre 1 y 155 caracteres, con texto distinto en español y en inglés. Los caracteres se cuentan como puntos de código Unicode.
6. THE Landing SHALL usar como título ES "FUGA: app para Android que te ayuda a volver a lo importante" (60 caracteres, contados como puntos de código) y como título EN "FUGA: an Android app to help you come back to what matters" (58 caracteres). Títulos aprobados por el propietario el 2 dic 2026 (D-L7). Los títulos originales de `landing-design.md` 12 ("FUGA: la app para Android que te ayuda a volver a lo importante", 63 caracteres, y "FUGA: an Android app that helps you come back to what matters", 61 caracteres) superaban el límite del criterio 5. El conflicto queda registrado como C16; `landing-design.md` no se modifica. Se resuelve acortando los títulos y no subiendo el límite.
7. IF algún `<title>` supera 60 caracteres o alguna descripción supera 155 caracteres, THEN THE Verificador SHALL terminar con un código de salida distinto de cero e indicar la página, el idioma y la longitud encontrada.
8. THE Landing SHALL emitir `<meta name="viewport">` y un `<link rel="icon">` que apunte al favicon SVG derivado del símbolo en cada página.
9. WHERE la URL pública del sitio esté definida, THE Landing SHALL emitir `canonical` y `hreflang` (`es`, `en` y `x-default`) en cada página, conforme al Requisito 2, criterio 8. IF la URL pública no está definida (estado por defecto, D-L5), THEN THE Landing SHALL NOT emitir `canonical` ni `hreflang` y SHALL NOT emitir URLs relativas o inventadas en su lugar; la URL pública y la ruta base siguen pendientes.
10. THE Landing SHALL NOT emitir en P0 datos estructurados `SoftwareApplication`, `sitemap.xml`, `robots.txt` ni imagen Open Graph (son P1 y requieren datos reales).
11. WHEN el propietario ejecuta Lighthouse sobre `npm run preview` en modo móvil, THE Landing SHALL registrar en el README las puntuaciones de Rendimiento, Accesibilidad, Buenas prácticas y SEO, junto con la fecha y la versión de Lighthouse. El objetivo registrado es 95 o más en cada categoría. Una puntuación menor, o la falta de medición, no bloquea P0.

### Requirement 16: Privacidad del propio sitio

**User Story:** Como visitante, quiero que la página cumpla lo que promete la app, para que visitarla no me rastree.

#### Acceptance Criteria

1. THE Landing SHALL no incluir analíticas, cookies, píxeles, rastreadores, banners de cookies ni iframes en ninguna página de Sitio_Compilado.
2. THE Landing SHALL cargar todos sus recursos (`script`, `link`, `img`, `source`, `video`, `@import`, `url()`, fuentes) desde su mismo origen, incluidos los archivos de fuentes y los enlaces a sus licencias.
3. THE Landing SHALL emitir sus hojas de estilo como archivos propios y SHALL no incrustar bloques `<style>` ni atributos `style` generados por el framework (configuración de Astro `build.inlineStylesheets: 'never'`).
4. THE Landing SHALL declarar, mediante `<meta http-equiv="Content-Security-Policy">` en el `<head>` de cada página, una política que incluya `default-src 'self'` y `style-src 'self'`, sin `'unsafe-inline'` ni `'unsafe-eval'` en `script-src` ni en `style-src`.
5. WHEN la página incluye el script en línea anti-parpadeo del tema en el `<head>`, THE Landing SHALL autorizarlo en `script-src` únicamente mediante su hash `sha256-...` calculado en la compilación, o SHALL cargarlo como archivo propio síncrono (sin `async` ni `defer`) en el `<head>`, de modo que no exista `'unsafe-inline'`.
6. THE Verificador SHALL fallar IF algún archivo de Sitio_Compilado referencia, mediante una etiqueta de carga o una regla CSS, un origen distinto del propio sitio.
7. THE Verificador SHALL fallar IF algún archivo HTML de Sitio_Compilado carece de la política del criterio 4, o IF el hash `sha256-...` declarado en `script-src` no coincide con el contenido del script en línea de esa misma página, o IF existe un script en línea sin hash declarado.
8. THE Landing SHALL permitir enlaces `<a href>` a orígenes externos únicamente cuando su destino provenga de Config_Release o Config_Contacto, y SHALL no usar sobre ellos `rel="preload"`, `rel="prefetch"`, `rel="preconnect"`, `rel="dns-prefetch"` ni `rel="prerender"`.
9. THE Landing SHALL permitir `<link rel="canonical">` y `<link rel="alternate" hreflang>` únicamente con destinos del propio sitio, y el Verificador SHALL tratarlos como referencias de navegación, no como cargas de recursos.
10. THE Landing SHALL guardar en `localStorage` únicamente la clave `fuga-tema`, con un valor limitado a los valores de tema definidos, y SHALL no usar `sessionStorage`, `IndexedDB` ni cookies.
11. THE Landing SHALL mostrar el aviso de privacidad del sitio definido en el Requisito 13, criterio 8, en español e inglés, y ese aviso SHALL ser veraz respecto de lo que el sitio guarda (solo la preferencia de tema) y de que no usa cookies ni rastreadores.
12. THE Landing SHALL no incorporar reproductores de video de plataformas de terceros incrustados, y SHALL enlazar esos videos mediante `<a href>` conforme al criterio 8.
13. THE Landing SHALL no invocar las API de geolocalización, huella digital del navegador ni identificadores persistentes del visitante, y el Verificador SHALL fallar IF el código compilado las referencia.
14. IF la posición del disco de luz u otro valor dinámico requiere estilos en atributos, THEN THE Landing SHALL aplicarlo mediante atributos SVG o propiedades del DOM desde el script propio, no mediante atributos `style` en el HTML servido.

### Requirement 17: Reglas de contenido, vocabulario y voz

**User Story:** Como propietario, quiero que cada texto de la landing hable con la voz de FUGA y use su vocabulario, para que la landing y la app se lean como una sola cosa y no inventen nada.

#### Acceptance Criteria

1. THE Landing SHALL usar el Vocabulario_Oficial en ambos idiomas: Intención/Intention, Invitación/Invitation, Espacio/Space, Llegada/Arrival, Rato/Stay, Historial/History, Detección/Detection y Apps observadas/Observed apps.
2. THE Landing SHALL no usar "Session" como nombre del Rato en inglés ni "Visita", "Visit" o sus plurales en lugar de Llegada o Arrival (conflicto C2).
3. THE Landing SHALL no usar las Palabras_Prohibidas salvo dentro de una frase exacta registrada en la Lista_Negaciones. La Lista_Negaciones SHALL contener solo negaciones o contrastes tranquilizadores (por ejemplo "no te bloquea", "sin rachas, puntos ni metas") y cada entrada SHALL indicar su idioma y la clave o el componente donde aparece.
4. THE Landing SHALL tratar como Palabras_Prohibidas, en español, las raíces y formas flexionadas de: bloquear (bloquea, bloqueo, bloqueos, bloqueado), restringir (restringe, restricción), límite (límite, límites), tiempo de pantalla, racha (racha, rachas), logro (logro, logros), punto (solo en el sentido de puntuación o puntos de juego; ver criterio 5), adicción, debes, castigo, fallaste. Y, en inglés: block (blocks, blocked, blocking), restrict (restricts, restriction), limit (limits, limited), screen time, streak (streaks), achievement (achievements), points, addiction, must, punishment, failed.
5. THE Landing SHALL aplicar a "límite/límites" y "limit/limits" la siguiente regla: se permite únicamente, si la Landing lo necesita, la frase exacta del nombre de ajuste del producto "límites diarios" / "daily limits" y las frases negadoras de la Lista_Negaciones; cualquier otro uso es una ocurrencia prohibida. "Punto" y "point" quedan permitidos en sentido no lúdico (por ejemplo "punto de luz", "punto de partida", "point of view") y prohibidos como puntuación ("puntos", "points" en contexto de recompensa), salvo en una frase de la Lista_Negaciones.
6. THE Landing SHALL tratar "debes" y "must" como Palabras_Prohibidas sin excepción en cualquier frase dirigida a la persona, y SHALL permitir "debe/must" solo en texto técnico dirigido a quien instala (por ejemplo requisitos de Android) y registrado en la Lista_Negaciones con su clave. Se SHALL preferir una formulación sin obligación ("puedes", "you can").
7. THE Verificador SHALL buscar las Palabras_Prohibidas del criterio 4 en `es.json`, `en.json` y en los componentes, por palabra completa, sin distinguir mayúsculas ni tildes (normalización Unicode NFD sin marcas diacríticas), incluyendo las formas flexionadas listadas, y SHALL fallar IF una ocurrencia no pertenece a una frase exacta de la Lista_Negaciones o a una excepción de los criterios 5 y 6. El mensaje de fallo SHALL indicar archivo, clave o línea, y la palabra encontrada.
8. THE Landing SHALL escribir títulos, botones y etiquetas en sentence case: solo la primera palabra y los nombres propios llevan mayúscula inicial. Los nombres propios exceptuados SHALL ser FUGA, Android, NFC, Kiro, Astro, Devpost y los nombres de paisajes del tema (Bosque, Mar, Páramo, Atardecer) cuando se citen como tales; "Intención", "Espacio", "Rato" e "Invitación" se escriben en minúscula a mitad de frase.
9. THE Landing SHALL escribir el nombre del producto siempre como "FUGA" en mayúsculas, en texto, títulos y metadatos. THE Verificador SHALL fallar IF encuentra "Fuga" o "fuga" como nombre del producto, salvo en identificadores técnicos (rutas, claves, nombre de paquete).
10. THE Landing SHALL usar voz tranquila en segunda persona, sin exclamaciones, sin emojis, sin culpa y sin mensajes de refuerzo (por ejemplo "¡Buen trabajo!").
11. THE Verificador SHALL fallar IF los valores de `es.json` y `en.json` contienen los caracteres "!" o "¡" en texto visible, o IF `es.json`, `en.json` o los componentes contienen el carácter "→" o "->" dentro de un botón o enlace, o cualquier carácter de los rangos Unicode de emoji (U+1F300 a U+1FAFF, U+2600 a U+27BF, U+FE0F, U+200D). La comprobación de "!" se limita a los valores de `es.json` y `en.json`, de modo que `<!DOCTYPE>`, los comentarios HTML y el código no producen falsos positivos. La revisión de tono (segunda persona, ausencia de culpa o refuerzo) SHALL ser manual.
12. THE Landing SHALL no usar etiquetas en mayúsculas sostenidas sobre los títulos (ni texto con `text-transform: uppercase` ni espaciado de letras ampliado), ni flechas en los botones, ni numeraciones fuera de la secuencia real de pasos.
13. THE Landing SHALL no incluir testimonios, métricas de usuarios, cuentas regresivas, listas de espera, logotipos de clientes, ni afirmaciones sobre mejora de atención, salud o efecto psicológico.
14. THE Landing SHALL no incluir como dato ninguna versión, tamaño, hash, URL, nombre de contacto, métrica ni permiso que no provenga de Config_Release, Config_Contacto, el manifiesto o los documentos del repositorio citados.
15. THE Landing SHALL no incluir degradados morados, neón, glassmorphism, ilustraciones de personas meditando, lotos, cerebros ni emojis como iconos. Los únicos degradados permitidos SHALL ser el degradado vertical del cielo del Claro_Escena y el degradado radial del resplandor del disco de luz del Claro_Escena, ambos con los colores del tema.
16. THE Landing SHALL no mostrar la intención como prueba de actividad cumplida y SHALL no usar verbos que asuman la actividad realizada (por ejemplo "leíste", "entrenaste", "lo lograste", "completaste", "you read").
17. THE Landing SHALL mantener un Registro de Pendientes en el README de `landing/` con todo dato o material aún no entregado (Release, APK, versión, tamaño, hash, video, Devpost, capturas, contacto, licencia si falta, URL del sitio), y cada entrada SHALL indicar qué texto o componente lo muestra como marcador.
18. THE Verificador SHALL cubrir de forma automática los criterios 2, 4 a 7, 9 y 11, y de forma parcial el criterio 15 (búsqueda de `linear-gradient`, `radial-gradient` y `backdrop-filter` fuera del componente Claro_Escena). Los criterios 1, 3 (calidad de cada negación), 10, 13, 14 (origen de cada dato), 15 (colores y estilo), 16 y 17 SHALL revisarse manualmente antes de dar la landing por terminada.

### Requirement 18: Higiene del repositorio y secretos

**User Story:** Como propietario, quiero que solo se versionen las fuentes de la landing y nunca artefactos ni secretos, para mantener el repositorio limpio y seguro.

#### Acceptance Criteria

1. THE Landing SHALL ignorar `landing/node_modules/`, `landing/dist/` y `landing/.astro/` mediante un `landing/.gitignore`. THE Landing SHALL modificar el `.gitignore` raíz solo si `git check-ignore -v` demuestra que `landing/.gitignore` no basta, y solo con entradas que empiecen por `/landing/`.
2. THE Landing SHALL versionar `landing/package.json`, `landing/package-lock.json`, `landing/astro.config.mjs`, `landing/src/`, `landing/public/`, `landing/README.md` y `landing/.gitignore`. THE Landing SHALL versionar también los archivos de referencia que ya están en `landing/`: `landing-design.md`, `escena-dia.svg`, `escena-noche.svg` y `referencia-escena.png`. Antes de implementar, el implementador SHALL ejecutar `git ls-files landing` y `git status --short landing` y registrar cuáles de esos archivos ya tienen seguimiento y cuáles no.
3. THE Landing SHALL mantener fuera del control de versiones los archivos temporales, los APK y AAB, los keystore (`*.jks`, `*.keystore`, `*.p12`), los `.env` y `.env.*`, y los datos privados. Para APK, keystore y `.env`, el `.gitignore` raíz ya cubre esos patrones en cualquier subdirectorio, así que `landing/.gitignore` no necesita repetirlos.
4. WHEN se ejecuta `git check-ignore -v` sobre cada archivo versionable de los criterios 1 y 2 (incluidos los archivos de referencia), THE repositorio SHALL devolver código de salida 1 (sin coincidencia) para todos ellos. WHEN se ejecuta sobre `landing/node_modules/x`, `landing/dist/x` y `landing/.astro/x`, SHALL devolver código de salida 0.
5. THE Landing SHALL conservar `.kiro/` sin ignorar: `git check-ignore -v .kiro/specs/fuga-mvp/requirements.md` SHALL devolver código de salida 1, y ningún cambio de la Landing SHALL añadir a ningún `.gitignore` una entrada que coincida con `.kiro/`.
6. THE Landing SHALL no contener secretos, claves de API, tokens ni credenciales en ningún archivo de `landing/`, salvo en `node_modules/`, que no se versiona. Esto incluye los patrones que busca el script de privacidad: claves `AIza…`, `sk-…`, `ghp_…`, `AKIA…`, bloques `BEGIN … PRIVATE KEY` y asignaciones `api_key`, `secret`, `token` o `password` con un valor entre comillas de 8 caracteres o más. Las URLs de enlaces externos (contacto y Config_Release), el `xmlns="http://www.w3.org/2000/svg"` de los SVG y las URLs del registro npm en `package-lock.json` no son secretos y SHALL permitirse.
7. WHEN se ejecuta `.kiro/hooks/scripts/check-privacy.ps1` con la Landing presente, THE script SHALL terminar con código 0 y la salida `privacy-check: OK.`. Ese script recorre solo `*.kt`, `*.java`, `*.xml`, `*.gradle`, `*.kts` y `*.properties`, y excluye las carpetas `build`, `.gradle`, `.git`, `.kiro`, `docs`, `node_modules` e `.idea`. Solo comprueba URLs en rutas `src/main` o en archivos `.gradle`, `.kts` y `.properties`, y comprueba patrones de secretos en todos los archivos de esas extensiones. Por eso las URLs de `landing/` en `.astro`, `.mjs`, `.json`, `.md` y `.svg` quedan fuera de su alcance. Los archivos `.xml`, `.kts`, `.properties`, `.gradle`, `.kt` o `.java` que se añadan a `landing/` sí se examinan para secretos. IF el script marca algún archivo de `landing/`, THEN el implementador SHALL informar al propietario del archivo y del patrón en lugar de modificar el script, el hook `privacy-check` o sus reglas.
8. THE Landing SHALL no modificar `.kiro/hooks/scripts/check-privacy.ps1` ni la configuración del hook `privacy-check`. El hook se dispara al guardar archivos y su ejecución sobre archivos de `landing/` no cuenta como modificación.
9. **Restricción del proceso de P0, no del producto:** THE Landing SHALL no realizar commits, push, tags ni Releases durante P0. El trabajo SHALL quedar como cambios sin confirmar en el árbol de trabajo, y `git log` SHALL no mostrar commits nuevos creados por la implementación. El propietario levantará esta restricción de forma explícita.
10. THE Landing SHALL no modificar el código de la App, el keystore, los APK, `docs/release-signing.md` ni la Release `v1.0.0`. WHEN termine P0, `git status --short` SHALL listar únicamente rutas bajo `landing/`, rutas bajo `.kiro/specs/fuga-landing/` (archivos de la spec) y, solo si el criterio 1 lo exige, el `.gitignore` raíz.

### Requirement 19: README, verificación local y criterio de aceptación de P0

**User Story:** Como propietario, quiero instrucciones claras y una parada de revisión, para probar la landing en mi PC y aprobar lo visual antes de seguir.

#### Acceptance Criteria

1. THE README de `landing/` SHALL documentar en español, con comandos escritos para Windows PowerShell, Node 24.12.0 (el mismo valor de `.nvmrc` y del campo `engines.node` `>=24.12.0` de `package.json`), npm 11.6.2 y los comandos `npm install`, `npm run dev`, `npm run build`, `npm run preview` y `npm run check`, indicando para cada comando qué hace y qué resultado esperar.
2. THE README de `landing/` SHALL indicar que `npm run dev` y `npm run preview` son procesos de larga duración que el propietario lanza en su propia terminal y detiene con Ctrl+C, y que el agente no los ejecuta en primer plano.
3. THE README de `landing/` SHALL explicar los pasos para activar el CTA de descarga rellenando Config_Release, para añadir capturas en Config_Medios y `public/media/` y para rellenar Config_Contacto, indicando para cada uno qué campos son obligatorios y qué muestra la Landing mientras el campo siga vacío.
4. THE README de `landing/` SHALL documentar el comportamiento del Tema (elegido por la hora local del visitante, persistido con la clave `fuga-tema`, sin consultar `prefers-color-scheme`), la configuración de `site` y `base`, las licencias de las fuentes empaquetadas y el Registro de Pendientes.
5. THE README de `landing/` SHALL listar el alcance P1 y posteriores bajo el rótulo "documentado, no construido", sin describirlo como funcionalidad disponible.
6. THE README de `landing/` SHALL indicar que los textos de interfaz en inglés (EN) los redactó el implementador y están pendientes de revisión del propietario (vocabulario, tono, precisión y naturalidad) antes de P1 y antes de publicar la landing (D-L3), y que el README mismo permanece en español.
7. WHEN se ejecuta `npm run build` en `landing/`, THE Landing SHALL terminar con código de salida 0, con 0 errores y 0 advertencias de `astro check` y de TypeScript, y SHALL generar `dist/` con `index.html` (ES) y `en/index.html` (EN). `astro check` requiere `@astrojs/check` y `typescript` como dependencias de desarrollo, que el Requisito 1, criterio 3, ya permite.
8. THE script `npm run build` SHALL NOT ejecutar `npm run check`; `npm run check` SHALL ejecutarse después de `npm run build` y leer el contenido de `dist/`, y el README SHALL documentar ese orden.
9. WHEN se ejecuta `npm run check` después de `npm run build`, THE Verificador SHALL terminar con código de salida 0 y SHALL imprimir un resultado individual (aprobado, fallido o pendiente) para cada una de estas comprobaciones: paridad de claves i18n entre ES y EN, valores i18n no vacíos, URLs externas y origen de recursos, Palabras_Prohibidas, nombre "FUGA" en mayúsculas y ausencia de "!" y de emoji (Requisito 17), contraste, títulos y descripciones, tamaño de JavaScript, identidad de los archivos de símbolo con su origen (Requisito 6, criterio 10), Tabla_Fuentes (Requisito 9, criterio 8), validación de Config_Release (Requisito 12, criterios 6 y 7), rutas de Config_Medios (Requisito 10, criterio 12), política CSP y hash del script en línea (Requisito 16, criterio 7) y Ranuras_Captura Pendientes.
10. IF alguna comprobación del Verificador falla, THEN THE Verificador SHALL terminar con código de salida distinto de 0 e imprimir, por cada fallo, el archivo y la clave o el valor que lo causó.
11. IF se ejecuta `npm run check` y `dist/` no existe, THEN THE Verificador SHALL terminar con código de salida distinto de 0 e imprimir un mensaje que indique ejecutar `npm run build` primero.
12. WHEN el propietario ejecuta `npm run preview` tras un `npm run build` correcto, THE Landing SHALL servir el sitio en local, respondiendo con HTTP 200 en la ruta del español (`/`, o `/` bajo el valor de `base` configurado) y en la ruta del inglés (`/en/`, con el mismo criterio de `base`).
13. WHEN termina la construcción de P0, THE implementador SHALL comprobar en anchos de 320, 360, 768 y 1280 px, en ambos Temas y en ambos idiomas (16 combinaciones), que `document.documentElement.scrollWidth` es menor o igual que `document.documentElement.clientWidth`, usando un navegador sin interfaz ya instalado en el equipo y sin añadir dependencias nuevas al proyecto.
14. IF no hay un navegador sin interfaz disponible en el equipo, THEN THE implementador SHALL registrar la comprobación de anchos como "NOT VERIFIED" y dejarla al propietario, con la lista de las 16 combinaciones por revisar en el README o en el Registro de Pendientes.
15. THE implementador SHALL registrar como "NOT VERIFIED", con el motivo, cada comprobación que no pudo realizar, incluidas la revisión visual (el agente no ve la pantalla), Lighthouse, lector de pantalla y dispositivo móvil real.
16. WHEN se completan las comprobaciones de P0 y se registran sus resultados, THE implementador SHALL detenerse sin iniciar ningún trabajo de P1 hasta recibir una aprobación escrita del propietario tras su revisión visual.
17. THE Landing SHALL no publicarse (no desplegarse en una URL pública) mientras la revisión del inglés por el propietario no esté registrada como hecha en el README.
18. WHEN se completa la revisión visual del héroe (D-L8, Requisito 20), THE implementador SHALL repetir las comprobaciones de los criterios 7, 9 y 13, registrar como "NOT VERIFIED" las que no pueda realizar (incluida la revisión visual del primer viewport en 360×800 y 1280×720 con las horas 6, 12, 17, 18 y 0), y detenerse de nuevo para la aprobación escrita del propietario conforme al criterio 16, sin iniciar P1.
19. THE Verificador SHALL incluir, además de las comprobaciones del criterio 9, las del Requisito 5, criterio 17 (contraste del texto del héroe sobre la escena), del Requisito 10, criterio 17 (ausencia de la ranura `hero-inicio` en el héroe) y del Requisito 20, criterio 8.

### Requirement 20: Composición del héroe (D-L8)

**User Story:** Como visitante, quiero que la primera pantalla se sienta como una experiencia de producto de bienestar digital, con el texto, la luz y las crestas relacionados entre sí, para entender FUGA y sentir su calma antes de leer más.

#### Acceptance Criteria

1. THE Héroe SHALL componerse como una sola escena a sangre (Requisito 5, criterios 1 y 12) con el contenido superpuesto, y SHALL NOT disponerse en dos columnas de texto e imagen en ningún ancho de ventana.
2. WHILE el ancho de la ventana es de 768 px o más, THE Héroe SHALL alinear el bloque de texto (`<h1>`, subtítulo, línea de plataforma y CTA) a la izquierda en un ancho máximo de 7 de 12 columnas de la rejilla de 1120 px, dejando el resto del ancho para la escena y el disco de luz, y SHALL anclar la frase rotatoria cerca de las crestas, desplazada respecto del bloque de texto.
3. WHILE el ancho de la ventana es menor que 768 px, THE Héroe SHALL apilar el bloque de texto en la mitad superior del Héroe sobre el cielo y SHALL anclar la frase rotatoria en la mitad inferior, sobre las crestas.
4. THE Héroe SHALL mostrar el `<h1>` con el tamaño definido en el Requisito 3, criterio 8, como el elemento tipográfico dominante, y SHALL limitar el texto visible del primer viewport a: `<h1>`, subtítulo, línea de plataforma y dispositivo, CTA con su línea de explicación, frase rotatoria y su botón de pausa.
5. THE Héroe SHALL relacionar visualmente la marca, la luz y la frase: el disco de luz violeta (D-L1) es el mismo punto de luz del símbolo C (Requisito 5, criterio 18), las crestas sostienen la frase de intención en Fraunces y el `<h1>` ocupa el cielo, de modo que la lectura de arriba abajo vaya de "volver a lo que querías hacer" a una intención en voz de la persona.
6. THE Héroe SHALL no dejar bandas de espacio vacío: la escena cubre el 100 % del área del Héroe y la separación vertical entre dos elementos consecutivos de contenido del Héroe SHALL ser de 64 px CSS como máximo (a escala de fuente de 100 %).
7. THE Héroe SHALL no incluir tarjetas, superficies con borde, marcos de teléfono, maquetas, capturas simuladas, marcadores con borde discontinuo, paralaje, estrellas animadas, video ni QR, y SHALL conservar la rotación de la frase y su fundido de 300 ms con las reglas del Requisito 8, criterios 7 a 13.
8. THE Verificador SHALL fallar con el archivo y el selector afectados IF cualquier CSS o HTML compilado del sitio, no solo del Héroe, contiene `dashed` (propuesta del implementador dentro de D-L8, sujeta a la revisión visual del propietario), y con el elemento afectado IF el HTML o el CSS compilados del Héroe contienen una Ranura_Captura, un marco de teléfono, un elemento `<video>`, un `<canvas>` de QR o una declaración `animation`/`@keyframes` distinta del fundido de 300 ms de la frase rotatoria.
9. THE Héroe SHALL conservar sin cambios las reglas de privacidad (Requisito 16), de rendimiento (Requisito 15, incluido el presupuesto de 600 000 bytes), de accesibilidad (Requisito 14, incluidos un único `<h1>`, foco visible, objetivos táctiles y movimiento reducido) y de contenido (Requisito 17, incluidos sentence case y vocabulario oficial), y SHALL no incluir datos, capturas ni interfaces de la App inventados.
10. WHEN el propietario revisa visualmente el Héroe, THE implementador SHALL presentar el primer viewport en 360×800 y 1280×720, en ambos Temas y en ambos idiomas, y esa revisión SHALL ser la condición para volver a dar por aprobado P0.

## Fuera de alcance (P1 y posteriores: documentado, no construido)

Según `landing-design.md`, estas piezas no se construyen en P0:

- **P1:** capturas reales (9 pantallas × 2 Temas), foto y clip real de la etiqueta NFC, animación del anillo de Llegada en el paso 3; comportamiento por dispositivo del CTA (QR en escritorio, aviso para iPhone); datos reales de Release (versión, tamaño, SHA-256, instrucciones de instalación y verificación); sección "Cómo probarla en 2 minutos"; tabla de especificaciones técnicas; "Detrás de FUGA" (cómo se construyó con Kiro); "Hacia dónde puede crecer" (reconciliar C7); preguntas frecuentes; contacto y autor completos; datos estructurados `SoftwareApplication`, `sitemap.xml`, `robots.txt`, imagen Open Graph y PNG de favicon; video de la demo enlazado; medición formal con Lighthouse.
- **P2:** teléfono pegajoso por pasos, paralaje, parpadeo de estrellas, video de bucle, dominio propio.
- **Fuera de la landing:** cualquier cambio en la App, el keystore, los APK o la Release `v1.0.0`.
