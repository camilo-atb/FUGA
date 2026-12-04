# Landing de FUGA

## Qué es

Sitio web estático (Astro) que presenta FUGA, en español (`/`) y en inglés (`/en/`). Es un subproyecto independiente del APK: vive en `landing/`, no forma parte del build de Gradle y no comparte código con `app/`, `domain/` ni `demo-feed/`. Compilarlo no cambia la app y compilar la app no cambia el sitio.

La landing no inventa datos. Todo lo que todavía no existe (Release, APK, capturas, video, contacto) se muestra como pendiente con un marcador honesto, nunca con un valor de relleno.

## Requisitos

- Node **24.12.0** y npm **11.6.2** (decisión D-L6). `.nvmrc` contiene exactamente `24.12.0`, `engines.node` es `>=24.12.0` y `packageManager` es `npm@11.6.2`.
- En Windows PowerShell, antes de instalar: `nvm use 24.12.0` (o carga esa versión de Node por tu medio habitual) y comprueba con `node -v` y `npm -v`.
- Si las versiones difieren, anótalo aquí antes de seguir.
- Las versiones de las dependencias están fijadas con `npm install --save-exact`: astro 7.4.14, @astrojs/check 0.9.12 y typescript 6.0.3.

## Comandos

Ejecútalos desde `landing/`:

```powershell
cd C:\Users\USER\Documents\kiroween\landing
npm install
npm run build
npm test
npm run check
```

El orden es **build, test, check**: `check` lee `dist/`, así que necesita un build previo. `npm run build` no ejecuta `npm run check` a propósito: una Config_Release a medio rellenar compila, y el Verificador es quien informa su estado.

| Comando | Qué hace | Resultado esperado |
|---|---|---|
| `npm install` | Instala las tres dependencias. | Código de salida 0; crea `node_modules/` (ignorada por Git). |
| `npm run dev` | Servidor de desarrollo de Astro. | **Proceso de larga duración.** Lo inicia y lo detiene el propietario con Ctrl+C. No se ejecuta en primer plano desde una automatización. |
| `npm run build` | `astro check && astro build`. | Código 0, sin errores ni advertencias; genera `dist/index.html` y `dist/en/index.html`. Si falla, `dist/` no es válido. |
| `npm run preview` | Sirve `dist/` en local. | **Proceso de larga duración.** Igual que `dev`: lo inicia el propietario y lo detiene con Ctrl+C. Requiere un build previo. |
| `npm test` | Pruebas de `node:test` sobre `tests/**/*.test.mjs` (módulos puros, propiedades con semilla fija, HTML generado, Verificador). | Código 0. Las pruebas del HTML generado y de integración necesitan `dist/`. |
| `npm run check:hero` | Solo las comprobaciones H1 a H10 del héroe (`scripts/check-hero.mjs`, que carga `scripts/checks/hero.mjs`). Necesita un build previo. | Código 0 si el héroe cumple D-L8. |
| `npm run check:how` | Solo las comprobaciones K1 a K10 de la narrativa de "Cómo funciona" (`scripts/check-how.mjs`, que carga `scripts/checks/how.mjs`). Necesita un build previo. | Código 0 si la narrativa cumple D-L9. |
| `npm run check` | Verificador (`scripts/check.mjs`): Node puro, sin red; incluye `check-hero` y `check-how`. | Código 0 si ninguna comprobación obligatoria falla. Sin `dist/`, imprime "ejecuta `npm run build` primero" y sale con código distinto de 0. |

El Verificador imprime una línea por comprobación: `[APROBADO]`, `[FALLIDO]` o `[PENDIENTE]`. Los pendientes (release, capturas, contacto) son informativos y no hacen fallar el comando. Al final lista cada fallo con el archivo y la clave o el valor causante.

### Comprobación de anchos (`scripts/check-widths.mjs`)

No forma parte de `npm run check`: necesita el servidor de `preview` y un navegador instalado. Usa Edge o Chrome sin interfaz (rutas habituales de Windows), el protocolo de depuración y el `WebSocket` global de Node, sin dependencias. Crea un perfil temporal en `%TEMP%` y lo borra al terminar.

```powershell
# terminal 1 (queda en marcha; se detiene con Ctrl+C)
npm run build
npm run preview

# terminal 2
node scripts/check-widths.mjs              # contra http://localhost:4321
node scripts/check-widths.mjs http://localhost:4322   # otro puerto
node scripts/check-widths.mjs --self-test  # prueba el script con una página que desborda a propósito
```

Para 320, 360, 768 y 1280 px, Temas `dia` y `noche` (fijados en `localStorage['fuga-tema']` antes de recargar) y las rutas `/` y `/en/`, comprueba `scrollWidth <= clientWidth` y que el Tema aplicado sea el pedido. Además imprime, como datos, si el h1, la línea "Para Android" y el CTA caben en el primer viewport de 360×800 y 1280×720. Código de salida 0 si las 16 combinaciones pasan, 1 si alguna falla y 2 si no pudo ejecutarse (`NOT VERIFIED`).

## Activar la descarga (`release.json`)

El botón de descarga está en **"Próximamente"** mientras `src/data/release.json` no tenga datos reales. Para activarlo, cuando la Release ya sea pública, rellena en `src/data/release.json`:

| Campo | Qué poner | Si falta |
|---|---|---|
| `releaseUrl` | URL `https://` de la página de la Release. Es el destino real del enlace. | El botón sigue en "Próximamente". |
| `apkUrl` | URL `https://` del archivo APK. | El botón sigue en "Próximamente" (hacen falta las dos URLs). |
| `version` | Por ejemplo `1.0.0`. | No se muestra la versión. |
| `fecha` | Fecha ISO `AAAA-MM-DD`. | No se muestra. |
| `tamanoMB` | Número mayor que 0, por ejemplo `12.5`. | No se muestra el tamaño. |
| `sha256` | Exactamente 64 caracteres hexadecimales (mayúsculas o minúsculas). | No se muestra la huella ni los comandos de verificación. |
| `repoUrl` | URL `https://` del repositorio. | No hay enlace al código ni al manifiesto. |
| `demoUrl` | URL `https://` del video de demo. **Ya enlazado (tarea 20.1):** `https://youtu.be/jxIrA9hohls`. | Enlace "Ver la demo" / "Watch the demo" en la sección "Descargar", aunque la Release siga vacía. |
| `devpostUrl` | URL `https://`. | No se muestra ese enlace. |
| `minAndroid` | Ya está en `10 (API 29)`; no lo cambies sin cambiar el requisito de la app. | |

Una URL con otro esquema (`http://`, `ftp://`) o un `sha256` de otra longitud no se muestra y hace fallar `npm run check`, con el campo en el mensaje. Los datos de la Release salen de `docs/release-signing.md` ("Signed APKs"), verificados por el propietario. No pongas ningún valor que no hayas comprobado.

## Añadir capturas (`media.json`)

`src/data/media.json` tiene cinco ranuras: `hero-inicio`, `paso-1`, `paso-2`, `paso-3` (una foto real de la etiqueta NFC) y `paso-4`. Cada una tiene `dia`, `noche` y un `alt` en español y en inglés.

1. Copia los archivos a `public/media/` (formatos web ligeros, con la proporción del marco: 360×780 para capturas y 640×480 para fotos).
2. Escribe en `dia` y `noche` el nombre del archivo, **relativo a `public/media/`** (por ejemplo `inicio-dia.png`).
3. Con ambas rutas se muestra una imagen por Tema; con una sola, esa imagen para los dos Temas; con ninguna, el marcador tonal "Captura real próximamente" (superficie `--superficie`, sin borde, con un glifo de crestas decorativo y el contenido esperado). `hero-inicio` se queda en `media.json` para P1, pero **no se renderiza** en ninguna parte (D-L8).
4. Revisa el `alt` de cada ranura en los dos idiomas. No uses capturas con marcas de terceros ni imágenes simuladas de la app.

`npm run check` falla si una ruta no existe y lista las ranuras pendientes o parciales como información.

**Estado (tarea 19.1, capturas entregadas por el propietario, ya optimizadas en WebP):** los cuatro pasos tienen captura real en `public/media/`.

| Ranura | Tipo | `dia` | `noche` | Qué muestra |
|---|---|---|---|---|
| `paso-1` | captura | `intention-light.webp` (760×1542) | `intention-dark.webp` (760×1565) | Intenciones y apps observadas, claro y oscuro |
| `paso-2` | captura | — | `invitation.webp` (760×870) | Notificación de Invitación, recortada, sin marcas de terceros (una imagen para ambos Temas) |
| `paso-3` | foto | `nfc.webp` (1024×765, 4:3) | — | Foto real de la etiqueta NFC (una imagen para ambos Temas) |
| `paso-4` | captura | `history.webp` (760×1689) | — | Pantalla del Historial con una Llegada anotada (una imagen para ambos Temas) |
| `hero-inicio` | captura | — | — | **Pendiente** (captura de Inicio opcional, no entregada). No se renderiza (D-L8). |

Las ranuras `paso-2`, `paso-3` y `paso-4` usan una sola imagen para los dos Temas (decisión del propietario), por lo que el Verificador las marca como "parcial" de forma informativa (no es un fallo).

**Dimensiones reales por imagen (tarea 19.2).** Cada variante de `media.json` lleva su `dim` (`{ "w", "h" }`) con el **tamaño real del archivo** en píxeles, y el `<img>` emite ese `width`/`height`. Así el navegador reserva la proporción exacta de cada captura y no hay salto de maqueta (CLS). La proporción del **marco** la fija el CSS (`aspect-ratio` 360/780 para capturas y 640/480 para fotos) y el recorte lo hace `object-fit: cover` (capturas) o el encuadre 4:3 (fotos); por eso el layout del marco **no depende** del `width`/`height` del `<img>`. `FRAME_SIZE` en `src/lib/slot.ts` queda como respaldo de proporción solo para una ranura sin `dim`. Al añadir una captura nueva hay que escribir su `dim` con las dimensiones reales del archivo (no de memoria).

**Peso de las imágenes.** Las cinco capturas suman **195 176 bytes** en disco (`history.webp` 57 402, `intention-light.webp` 39 152, `intention-dark.webp` 38 490, `nfc.webp` 31 186, `invitation.webp` 28 946). Van todas bajo "Cómo funciona", fuera del primer viewport y con `loading="lazy"` y `decoding="async"`; las copias ocultas (`display:none`) del teléfono fijo apuntan a la misma URL, así que no fuerzan una descarga extra. Por eso **no cuentan en la carga inicial**: el Verificador informa `imágenes 0` en `carga-inicial` (≈144 600 bytes, muy por debajo de los 600 000).

## Contacto (`contact.json`)

`src/data/contact.json` admite `nombre`, `portafolio`, `github`, `linkedin` y `correo` (sin `mailto:`). Las URLs deben ser `https://`. Solo se muestran los campos con valor; si todos están vacíos, el bloque de contacto y su encabezado se omiten. Hoy está vacío.

## Tema (día y noche)

- El Tema `auto` se decide con la **hora local** del navegador: día de 6:00 a 17:59 y noche el resto.
- La elección manual (Día o Noche) se guarda solo en `localStorage['fuga-tema']`. "Automático por hora" borra esa clave. Es la única clave que usa el sitio.
- **No usa `prefers-color-scheme`.** La landing sigue la hora, no el modo del sistema (conflicto C4 de `requirements.md`, resuelto a favor de la hora local).
- Con `auto`, el Tema no se reevalúa mientras la página está abierta: se calcula una vez al cargar. Recargar la página lo recalcula.
- Sin JavaScript se aplica el Tema día y el selector no se muestra.

## `site` y `base`

`site` y `base` ya están **fijados** en `astro.config.mjs` (tarea 22.10, publicación aprobada por el propietario): `site: 'https://camilo-atb.github.io'` y `base: '/FUGA'`. La URL pública del sitio es **https://camilo-atb.github.io/FUGA/** (español) y **https://camilo-atb.github.io/FUGA/en/** (inglés).

Con `site`/`base` definidos:

- Todas las rutas internas (páginas, CSS, JS, fuentes, favicon, licencias e imágenes de `media`) salen con el prefijo `/FUGA/`. Los enlaces y recursos pasan por `withBase()` (`src/lib/base.ts`); las `url()` absolutas del CSS de fuentes las reescribe Vite a `/FUGA/...` en el build.
- Se generan `canonical` y los `hreflang` `es`, `en` y `x-default` (este último apunta al español), todos hacia `https://camilo-atb.github.io/FUGA/...`. El Verificador admite esas URL del propio sitio en `canonical`/`alternate` sin tratarlas como recursos externos.
- La prueba `base-head.test` recorre `dist/` y falla si alguna ruta interna no empieza por `/FUGA/`.

**Cómo publica el sitio.** El flujo de trabajo `.github/workflows/deploy-landing.yml` (en la raíz del repositorio, no dentro de `landing/`) construye y despliega a GitHub Pages: se dispara en `push` a `main` cuando cambian `landing/**` o el propio workflow, y también a mano (`workflow_dispatch`). Un job `build` instala con `npm ci` y compila con `npm run build` dentro de `landing/`, y sube `landing/dist` como artefacto de Pages; un job `deploy` (entorno `github-pages`) lo publica con `actions/deploy-pages`. Solo se publica la landing; el APK y la app Android no se publican por Pages.

La URL pública y la base siguen anotadas en el Registro de Pendientes, ya como resueltas.

## Tabla_Fuentes

Cada afirmación factual del sitio ("Qué es FUGA" y la privacidad) tiene un identificador y una fila aquí. El mapa de claves de `es.json` a identificadores está en `src/data/fuentes.json`. `Confirmada` significa que el origen es `README.md`, `docs/delivery-state.md` o el manifiesto de `app/` y que el archivo existe. `Pendiente` significa que no hay respaldo en esas fuentes. El Verificador (comprobación `tabla-fuentes`) falla si un identificador usado no tiene fila, si una fila Confirmada no tiene un origen permitido y existente, o si el texto de la fila ya no coincide con el diccionario.

| Id | Texto ES | Texto EN | Origen | Ubicación | Estado |
|---|---|---|---|---|---|
| S01 | FUGA te invita a volver a una intención tuya, sin bloquear nada. | FUGA invites you back to an intention of yours, without blocking anything. | README.md | Introducción: app de Android centrada en la privacidad | Confirmada |
| S02 | No bloquea apps. | It doesn't block apps. | README.md | What FUGA is not: no bloquea ni cierra ninguna app | Confirmada |
| S03 | No tiene rachas, puntos ni metas. | It has no streaks, points or goals. | README.md | What FUGA is not (sin sistema de puntos) y What FUGA is (Historial sin totales, rachas ni puntuaciones) | Confirmada |
| S04 | No te vigila: no tiene permiso de Internet. | It doesn't watch you: it has no Internet permission. | README.md | What FUGA is not y Permissions: nunca INTERNET | Confirmada |
| S05 | No pide cuenta ni correo. | It doesn't ask for an account or an email. | README.md | What FUGA is not: sin backend ni cuentas | Confirmada |
| S06 | La invitación es una notificación voluntaria con tres acciones: Ver opciones, Más tarde y Ahora no. Asoma unos segundos, sin sonido ni vibración. | The invitation is a voluntary notification with three actions: View options, Later and Not now. It shows up for a few seconds, with no sound or vibration. | README.md | What FUGA is e Invitations: tres acciones (View options, Later, Not now) | Confirmada |
| S07 | La invitación es una notificación voluntaria con tres acciones: Ver opciones, Más tarde y Ahora no. Asoma unos segundos, sin sonido ni vibración. | The invitation is a voluntary notification with three actions: View options, Later and Not now. It shows up for a few seconds, with no sound or vibration. | docs/delivery-state.md | Limitaciones: las Invitaciones asoman unos segundos sin sonido ni vibración (verificado en el Motorola Edge 60 Fusion) | Confirmada |
| S08 | La llegada solo registra que el teléfono estuvo cerca de la etiqueta. No prueba ninguna actividad. | The arrival only records that the phone was near the tag. It does not prove any activity. | README.md | What FUGA is: la Llegada registra cercanía y no prueba ninguna actividad | Confirmada |
| S09 | Un rato mide, en minutos, el tiempo en un espacio o con una intención. Vuelve a tocar la etiqueta para terminarlo. | A stay measures, in minutes, the time at a space or with an intention. Touch the tag again to end it. | README.md | What FUGA is y Features as built: Rato, tiempo en minutos | Confirmada |
| S10 | Para Android {version} o superior | For Android {version} or later | README.md | Requirements: Android 10 (API 29) o superior | Confirmada |
| S11 | Probada solo en un Motorola Edge 60 Fusion. | Tested only on a Motorola Edge 60 Fusion. | README.md | Requirements: probada solo en un Motorola Edge 60 Fusion con Android 16 | Confirmada |
| S12 | Tus datos viven en el almacenamiento privado de la app: una base de datos local (Room) y un archivo de preferencias (DataStore). | Your data lives in the app's private storage: a local database (Room) and a preferences file (DataStore). | README.md | Privacy: Room y DataStore en almacenamiento privado de la app | Confirmada |
| S13 | Las copias de seguridad están excluidas. | Backups are excluded. | README.md | Privacy: copias de seguridad excluidas (allowBackup=false) | Confirmada |
| S14 | La transferencia a otro dispositivo está excluida. | Transfer to another device is excluded. | README.md | Privacy: transferencia entre dispositivos excluida | Confirmada |
| S15 | No hay cuentas, analíticas ni servidor. | There are no accounts, analytics or server. | README.md | What FUGA is not: sin analíticas ni backend | Confirmada |
| S16 | La base de datos local no está cifrada y los datos se pierden al desinstalar la app. | The local database is not encrypted, and the data is lost when you uninstall the app. | README.md | Privacy: los datos se pierden al desinstalar; Room no está cifrada | Confirmada |
| S17 | NFC no es un mecanismo de seguridad. FUGA guarda el SHA-256 del token de la etiqueta, no el token. | NFC is not a security mechanism. FUGA stores the SHA-256 of the tag's token, not the token. | README.md | Privacy: NFC no es un mecanismo de seguridad; se guarda el SHA-256 del token | Confirmada |
| S18 | Son cinco. Ninguno es Internet. | There are five. None of them is Internet. | README.md | Permissions: tabla de los cinco permisos declarados | Confirmada |
| S19 | Al listar los permisos del APK también verás com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. Es un permiso interno que AndroidX añade a la app: no es un permiso de la plataforma ni da acceso a datos del teléfono. Por eso no figura como fila. | When you list the APK's permissions you will also see com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION. It is an internal permission that AndroidX adds to the app: it is not a platform permission and gives no access to phone data. That is why it is not a row. | — | Sin respaldo en README.md, docs/delivery-state.md ni el manifiesto principal: el permiso interno de AndroidX solo consta en el manifiesto fusionado y en docs/build-environment.md (fuente no permitida) | Pendiente |
| S20 | Permite leer y escribir la etiqueta de un espacio. Es opcional: sin NFC, lo demás funciona. | Lets FUGA read and write the tag of a space. It is optional: without NFC, everything else works. | README.md | Permissions: NFC opcional (required=false) | Confirmada |
| S21 | El NFC es opcional. La exención de batería es un paso voluntario y no corresponde a ningún permiso declarado. | NFC is optional. The battery exemption is a voluntary step and does not match any declared permission. | README.md | Permissions: exención de batería voluntaria, sin REQUEST_IGNORE_BATTERY_OPTIMIZATIONS | Confirmada |
| S22 | ¿No tienes una etiqueta NFC? También puedes empezar un rato a mano. | No NFC tag? You can also start a stay by hand. | README.md | Install the APK: Try it without an NFC tag | Confirmada |
| S23 | Hecha para Kiroween 2026 | Made for Kiroween 2026 | README.md | Introducción: construida con Kiro para Kiroween 2026 | Confirmada |
| S24 | Apache License 2.0 | Apache License 2.0 | README.md | License: Apache License 2.0 | Confirmada |
| S25 | En Ajustes, activa el modo Demo: usa un umbral de 15 segundos y sus registros llevan la etiqueta "Demo". En Inicio, toca "Iniciar la detección". | In Settings, turn on Demo mode: it uses a 15-second threshold and its records are labeled "Demo". On Home, tap "Start detection". | README.md | Install the APK, Try it without an NFC tag: modo Demo (umbral de 15 s, etiqueta Demo), empezar un rato a mano, invitaciones pausadas y el rato en el Historial | Confirmada |
| S26 | FUGA se construyó con Kiro para Kiroween 2026, en la categoría Frankenstein. | FUGA was built with Kiro for Kiroween 2026, in the Frankenstein category. | README.md | Introducción: construida con Kiro para Kiroween 2026, categoría Frankenstein | Confirmada |
| S27 | Primero la especificación: requisitos, diseño y tareas en la carpeta .kiro, con cinco archivos de dirección y dos hooks. | Spec first: requirements, design and tasks in the .kiro folder, with five steering files and two hooks. | README.md | How Kiro was used: specs primero (requisitos, diseño, tareas), cinco archivos de dirección y dos hooks en .kiro/ | Confirmada |
| S28 | El dominio es Kotlin puro, sin Android. La app usa Jetpack Compose, Room y DataStore. | The domain is pure Kotlin, with no Android. The app uses Jetpack Compose, Room and DataStore. | README.md | Project structure: :domain es Kotlin puro sin Android; :app usa Jetpack Compose, Room y DataStore | Confirmada |
| S29 | Un motor local y determinista decide cuándo puede aparecer una invitación. Ninguna IA decide nada. | A local, deterministic engine decides when an invitation may show up. No AI decides anything. | README.md | What FUGA is not: un motor local y determinista decide cuándo puede existir una invitación; ninguna IA decide nada | Confirmada |
| S30 | Más paisajes de color, además de Bosque y Mar. | More color landscapes, beyond Bosque and Mar. | docs/delivery-state.md | LIMITACIONES: dos paisajes (Bosque y Mar); la búsqueda de apps y la reflexión semanal no están construidas | Confirmada |
| S31 | FUGA es solo para Android. En un iPhone o iPad no se puede instalar. | FUGA is for Android only. It can't be installed on an iPhone or iPad. | README.md | Requirements: app para Android; Install the APK se refiere solo a Android | Confirmada |

La fila S19 queda **Pendiente**: el permiso interno `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` de AndroidX no consta en `README.md`, en `docs/delivery-state.md` ni en el manifiesto principal. El texto sigue en la página porque describe algo observable al listar los permisos del APK; el propietario decide si lo conserva, lo respalda en una fuente permitida o lo quita.

## Fuentes tipográficas

- Se sirven los cuatro archivos **TTF** que ya existen en `app/src/main/res/font/`, copiados sin cambios a `public/fonts/`: `figtree_regular.ttf`, `figtree_medium.ttf`, `figtree_semibold.ttf` y `fraunces_soft_regular.ttf` (124 368 bytes en total). `@font-face` declara `format('truetype')`.
- Las licencias **SIL OFL 1.1** de Figtree y Fraunces están en `public/licenses/` y el pie las enlaza.
- La conversión a **WOFF2** está **pendiente** (tarea 23.2, necesita aprobación del propietario). No hay ningún WOFF2 en el repositorio ni dependencia para generarlo. Procedimiento manual, fuera del proyecto: con fontTools (`pip install fonttools brotli`), `python -c "from fontTools.ttLib import TTFont; f=TTFont('x.ttf'); f.flavor='woff2'; f.save('x.woff2')"` por cada archivo, copiarlos a `public/fonts/`, cambiar `@font-face` a `format('woff2')` y volver a medir el peso.
- Con los TTF, la carga inicial medida por el Verificador queda muy por debajo de los 600 000 bytes (124 368 bytes de fuentes; unos 143 800 en total, con un margen de ~456 000), así que la conversión **no es obligatoria** para cerrar P0 ni P1.
- **Decisión de la tarea 23.2 (no convertir ahora):** fontTools y brotli están disponibles en el sistema (fuera de `package.json`), así que la conversión sería técnicamente posible sin añadir dependencia. Aun así **no se hace**: (1) la tarea 23.2 la condiciona a la aprobación del propietario; (2) el peso ya está muy por debajo del presupuesto, así que no aporta nada medible; (3) tocar `@font-face` y los binarios añadiría cambio y riesgo sin beneficio. Queda documentada como pendiente y la tarea 23.2 **sin marcar**.

## Medición con Lighthouse (tarea 23.3)

**Estado: NOT VERIFIED.** No se ejecutó Lighthouse. Lo ejecuta el propietario, o el agente solo con Chrome o Edge instalado **y** con la aprobación del propietario para usar `npx lighthouse` (descarga temporal, fuera de `package.json`). Ninguna de las dos condiciones se cumple en este trabajo, así que no se registra ninguna puntuación: inventarlas estaría prohibido.

Procedimiento (modo móvil, sobre `npm run preview`):

```powershell
# terminal 1 (queda en marcha; se detiene con Ctrl+C)
npm run build
npm run preview        # sirve dist/ en http://localhost:4321

# terminal 2 (el propietario aprueba la descarga temporal de lighthouse)
npx lighthouse http://localhost:4321/ --only-categories=performance,accessibility,best-practices,seo --form-factor=mobile --screenEmulation.mobile --view
```

Registrar aquí las cuatro puntuaciones (Rendimiento, Accesibilidad, Buenas prácticas y SEO), la fecha y la versión de Lighthouse. El objetivo es 95 o más por categoría; una puntuación menor no bloquea, pero se anota qué la causa (R15.11).

| Categoría | Puntuación | Notas |
|---|---|---|
| Rendimiento | NOT VERIFIED | — |
| Accesibilidad | NOT VERIFIED | — |
| Buenas prácticas | NOT VERIFIED | — |
| SEO | NOT VERIFIED | — |

- Fecha: (sin medir)
- Versión de Lighthouse: (sin medir)

## Registro de Pendientes

Todo esto falta y no se ha inventado. "Marcador" es lo que ve la persona que visita la página.

| Pendiente | Dónde se rellena | Marcador visible |
|---|---|---|
| ~~URL pública y `base`~~ **RESUELTO (tarea 22.10)** | `astro.config.mjs` | Ya no hay pendiente: `site: 'https://camilo-atb.github.io'`, `base: '/FUGA'`; URL pública https://camilo-atb.github.io/FUGA/, con `canonical` y `hreflang` y todas las rutas internas bajo `/FUGA/`. Publica el workflow `.github/workflows/deploy-landing.yml`. |
| Release publicada: URL de la Release, URL del APK, versión, tamaño y SHA-256 | `src/data/release.json` | Botón "Próximamente" con la línea "Aún no hay un APK publicado". |
| ~~Capturas reales (cuatro pantallas y la foto de la etiqueta NFC)~~ **INTEGRADAS (tarea 19.1)** | `src/data/media.json` y `public/media/` | Ya no hay marcador: los pasos 1 a 4 muestran la captura real. Paso 1 con día y noche (`intention-light.webp`, `intention-dark.webp`); paso 2 (Invitación, `invitation.webp`), paso 3 (foto NFC 4:3, `nfc.webp`) y paso 4 (Historial, `history.webp`) con una sola imagen para ambos Temas, aprobado por el propietario. Falta la **revisión visual** del propietario de las capturas renderizadas. |
| ~~Video de la demo~~ **ENLAZADO (tarea 20.1, estado P1)** | `src/data/release.json` (`demoUrl`) | Ya no hay marcador para el video: `demoUrl` = `https://youtu.be/jxIrA9hohls` y la sección "Descargar" muestra el enlace saliente "Ver la demo" / "Watch the demo" (`<a href rel="noopener noreferrer">`, sin `<iframe>` ni reproductor de terceros), con independencia del CTA "Próximamente". El clip local `<video>` (tarea 20.2) sigue sin construirse: necesita material del propietario. |
| Devpost | `src/data/release.json` (`devpostUrl`) | No aparece el enlace. |
| QR de escritorio (tarea 21.3, PREPARADO) | `src/data/release.json` (`releaseUrl`) + aprobar generador o dependencia `qrcode` | No aparece: `QrCode.astro` solo se muestra con `releaseUrl` y en ventanas anchas con puntero fino. El SVG del QR se genera cuando haya `releaseUrl` y el propietario apruebe el generador o la dependencia. No se añadió dependencia. |
| Favicons PNG y `apple-touch-icon` (tarea 22.8) | `public/` + derivar del favicon SVG | Ninguno: se sirve el favicon SVG. Generar los PNG exige escribir binarios de imagen, fuera de este trabajo; queda pendiente. |
| Imagen Open Graph 1200×630 y `og:url` (tarea 22.7) | requiere `site` y la imagen generada | Hay `og:*`/`twitter:*` de texto sin URL absoluta; falta `og:image` y `og:url` (necesitan `site` y la imagen OG). |
| Contacto | `src/data/contact.json` | El bloque de contacto no aparece. |
| Repositorio público | `src/data/release.json` (`repoUrl`) | Sin enlace al código ni al manifiesto; la verificación de permisos solo indica `aapt2 dump permissions`. |
| Revisión del inglés por el propietario | Sección "Revisión del inglés" | Ninguno: el texto inglés está escrito, sin revisar. **Bloquea P1 y la publicación.** |
| Conversión a WOFF2 (pendiente, sin dependencia nueva) | `public/fonts/` y `@font-face` | Ninguno: se sirven TTF. |
| Medición con Lighthouse | Manual | Ninguno. |
| Revisión visual del propietario, lector de pantalla y dispositivo real | Manual (ver Accesibilidad) | Ninguno. |
| Ancho de las 16 combinaciones: **verificado** con `scripts/check-widths.mjs` (16 PASS, Edge headless). Falta repetirlo si cambia el diseño | `scripts/check-widths.mjs` | Ninguno. |
| Ranura `hero-inicio` (captura de Inicio): **pendiente** (el propietario no la entregó; es opcional). Hoy no se renderiza en ninguna parte (D-L8); su destino se acuerda con el propietario si llega | `src/data/media.json` | Ninguno (el héroe es solo la escena del Claro). |
| Aspecto del héroe (D-L8) a 360×800 y 1280×720 con las horas 6, 12, 17, 18 y 0 (que el disco no toque texto): **NOT VERIFIED**; revisión visual del propietario | Revisión visual | Ninguno. |
| Aspecto del héroe a 360×800 y 1280×720: los cuadros del h1, "Para Android" y el CTA caben en el primer viewport (dato medido); el juicio visual es del propietario | Revisión visual | Ninguno. |
| Narrativa de "Cómo funciona" (D-L9): cambio de pantalla, fundido de 300 ms, anillo de 900 ms, apilado en móvil real, movimiento reducido real, lector de pantalla y capturas de pantalla del navegador: **NOT VERIFIED**; revisión visual del propietario. Las cuatro capturas de los pasos y la foto real de la etiqueta NFC (ranura `paso-3`, tipo `foto`) ya están **integradas** (tarea 19.1); falta la revisión visual de cómo se ven renderizadas | Revisión visual | Capturas reales en los cuatro pasos (ya no hay marcador tonal). |
| Fila S19 de la Tabla_Fuentes | Sección Tabla_Fuentes | La nota del permiso interno sigue visible. |

El Verificador lista como `[PENDIENTE]` las ranuras de captura y los campos vacíos de `release.json` y `contact.json`. Eso es información y no un fallo.

## Revisión del inglés

Los textos en inglés (`src/i18n/en.json`, título y descripción meta, `alt`, `aria-label`) los redactó el implementador, no el propietario (decisión D-L3). **Bloquea P1 y la publicación** hasta que el propietario los revise: vocabulario oficial (Stay, Arrival, Observed apps; nunca Session ni Visit), tono, precisión y naturalidad. Este README sigue en español.

En la tarea 23.1 el implementador hizo una **pasada de naturalidad** sobre `en.json` (un borrador, no una aprobación): solo tono y fluidez, sin tocar el vocabulario oficial, los hechos, las claves ni las frases registradas en `negations.json`. Cambios de esta pasada (naturalidad, no significado):

- `how.step2.note`: "It peeks in for a few seconds" → "It shows up for a few seconds" (y las filas S06 y S07 de la Tabla_Fuentes se actualizaron para seguir coincidiendo).
- `cta.soonNote`: "There is no APK published yet." → "No APK has been published yet."
- `specs.intro`: "The file data arrives with the Release." → "The file's details arrive with the Release."

El Verificador de paridad de claves y de Palabras_Prohibidas pasa tras estos cambios. **El inglés sigue PENDIENTE de revisión del propietario**: esta pasada no equivale a su aprobación.

- Estado: **Pendiente** (borrador con pasada de naturalidad del implementador, sin aprobar)
- Fecha: (sin revisar por el propietario)
- Revisor: (sin asignar)
- Notas: pasada de naturalidad de 23.1 aplicada; falta la revisión del propietario.

## Accesibilidad

Procedimiento manual para el propietario, en cada Tema (día y noche) y en cada idioma (ES y EN):

1. **Teclado:** recorrer toda la página con Tab y Shift+Tab; el foco siempre se ve, el orden coincide con el visual, no hay menú móvil y no hay trampas de foco.
2. **Zoom al 200 %:** sin pérdida de contenido ni de función.
3. **Zoom al 400 % (equivale a 320 px de ancho):** sin desplazamiento horizontal.
4. **Espaciado de texto:** aplicar interlineado 1,5, párrafos 2×, letras 0,12 em y palabras 0,16 em; no se corta ni se superpone nada.
5. **Lector de pantalla** (NVDA o Narrador en Windows, TalkBack en Android): títulos, anclas, selector de tema y de idioma, frase rotatoria con su botón de pausa, tabla de permisos.
6. Anotar el resultado en la tabla. Todo está **no verificada** porque ninguna de estas pruebas se ha hecho.

| Prueba | Día ES | Día EN | Noche ES | Noche EN |
|---|---|---|---|---|
| Teclado | no verificada | no verificada | no verificada | no verificada |
| Zoom 200 % | no verificada | no verificada | no verificada | no verificada |
| Zoom 400 % | no verificada | no verificada | no verificada | no verificada |
| Espaciado de texto | no verificada | no verificada | no verificada | no verificada |
| Lector de pantalla | no verificada | no verificada | no verificada | no verificada |
| Dispositivo móvil real | no verificada | no verificada | no verificada | no verificada |

Lo que sí hace el Verificador de forma automática: el contraste WCAG de los pares de color y de la matriz del héroe (cielo, resplandor, crestas y velo) en ambos Temas, `check-hero` (H1 a H10), el foco por CSS, `lang` por página y la jerarquía de encabezados (en las pruebas). Eso no sustituye a las pruebas manuales.

## Mantenimiento de la tabla de permisos

La tabla de permisos de la sección de privacidad **se escribe a mano** y **no se genera** desde el manifiesto: ni el sitio ni el Verificador leen `app/src/main/AndroidManifest.xml`. Si cambia la lista de permisos declarados de la app, hay que actualizar a mano `privacy.permissions.*` en `src/i18n/es.json` y `src/i18n/en.json`, las filas S18 a S21 de la Tabla_Fuentes y las pruebas de `tests/privacy.test.mjs`, y después ejecutar build, test y check. Hoy son cinco: `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC`, `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_SPECIAL_USE`.

## Alcance P1 y P2

Lo siguiente está **documentado, no construido**. P1 empieza solo con la aprobación visual escrita del propietario sobre P0; P2 queda fuera de alcance.

- **P1 (en curso):** hecho el ritmo visual (Claro_Reprise, separadores, "Privacidad" en bloques), las secciones nuevas ("Cómo probarla en 2 minutos", "Especificaciones técnicas", "Preguntas frecuentes", "Detrás de FUGA", "Hacia dónde puede crecer"), el aviso para iPhone/iPad y los metadatos `og:*`/`twitter:*`; el CTA y el QR quedan preparados tras sus compuertas. Integradas las capturas reales de los cuatro pasos y la foto NFC (tarea 19.1), pendientes de revisión visual del propietario. **Pendiente** (necesita material o aprobación del propietario): captura opcional de Inicio (`hero-inicio`); datos reales de la Release y el CTA habilitado; video o clip; QR generado (dependencia o generador); favicons PNG; imagen Open Graph y `site`/`base`; conversión a WOFF2; revisión del inglés.
- **P2 (diferido):** parallax, estrellas que titilan, video incrustado y cualquier animación continua. Nada de eso está en el sitio.

## Higiene del repositorio

- **Se versiona:** todo `landing/` salvo lo que ignora `landing/.gitignore` (`node_modules/`, `dist/` y `.astro/`), incluido `package-lock.json`.
- **Archivos de referencia:** `landing-design.md`, `escena-dia.svg`, `escena-noche.svg` y `referencia-escena.png` se quedan en `landing/`, fuera de `public/` y de `dist/`. El Verificador comprueba que no se cuelen (por nombre y por contenido).
- **Hook `privacy-check`:** `.kiro/hooks/scripts/check-privacy.ps1` revisa manifiestos, URLs y secretos en archivos `*.kt`, `*.java`, `*.xml`, `*.gradle`, `*.kts` y `*.properties`, y omite `node_modules`, `build`, `.git`, `.kiro`, `docs` y similares. La landing no tiene archivos de esos tipos, así que el hook no la cubre; por eso el Verificador comprueba por su cuenta la CSP, los recursos externos y el almacenamiento. No se modificó el script ni el hook.
- **Sin commits en P0.** Todo queda como cambios sin confirmar hasta que el propietario lo decida.

## Dependencias

| Paquete | Motivo |
|---|---|
| `astro` | Generador estático. No se usa ningún runtime de framework en el cliente. |
| `@astrojs/check` | Ejecuta `astro check` dentro de `npm run build` (tipos y errores de plantillas). |
| `typescript` | Requerido por `@astrojs/check` y para los módulos `src/lib/*.ts`. |

No hay más. El Verificador y las pruebas usan módulos del núcleo de Node (`node:fs`, `node:path`, `node:zlib`, `node:crypto`, `node:test`), sin red y sin paquetes de terceros. Las pruebas basadas en propiedades usan un generador pseudoaleatorio propio con semilla fija, no `fast-check`.

## Estado de P0

Tareas 1 a 16 del plan de P0 ejecutadas. **P0 está a la espera de la aprobación visual escrita del propietario**; P1 no ha empezado y no hay commits, push, tag ni publicación. Resultados del checkpoint de la tarea 16, con Node 24.12.0 y npm 11.6.2:

| Paso | Comando o comprobación | Resultado |
|---|---|---|
| a | `npm run build` | Código 0; 2 páginas generadas; `astro check` sin errores. |
| a | `npm test` | Código 0; 369 pruebas, 369 aprobadas, 0 fallidas. |
| a | `npm run check` | Código 0; 24 aprobadas, 0 fallidas, 2 pendientes informativas (capturas y datos reales de Release y contacto). |
| b | HTML generado (`dist/index.html`, `dist/en/index.html`) | Un solo h1 por página; `lang` `es` y `en`; orden: encabezado, héroe, `que-es`, `como-funciona`, `privacidad`, `descargar`, pie (EN: `what-is`, `how-it-works`, `privacy`, `download`); CTA es un `<span>` "Próximamente" / "Coming soon" sin `href`; CSP presente; 0 atributos `style=` y 0 etiquetas `<style>`; enlace `rel="icon"` a `/favicon.svg`; 0 URLs `http(s)` en `src`, `href` o `action`. |
| c | `npm run preview` en segundo plano | HTTP 200 en `http://localhost:4321/` y `http://localhost:4321/en/`. Sigue en marcha para el propietario. |
| c | `node scripts/check-widths.mjs` (Edge headless) | **16 PASS, 0 FAIL.** Con el perfil de Edge, `clientWidth` es 15 px menor que el ancho pedido (barra de desplazamiento clásica) y `scrollWidth` es igual a `clientWidth` en todas. La autoprueba (`--self-test`, página que desborda a propósito) detectó el desbordamiento en 16 de 16. |
| c | Primer viewport (datos) | En 360×800 y 1280×720, en ES y EN, día y noche: el h1, la línea "Para Android" y el CTA caben dentro del primer viewport. Es un dato medido; si queda bien es una decisión visual del propietario. |
| d | `git status --short` | Solo `landing/` y `.kiro/specs/fuga-landing/` sin seguir, más los preexistentes `.validation-scratch/` y `assets/`. `git diff --stat` vacío. `git log -1`: `ea362eb`, sin commits nuevos. |
| e | `check-privacy.ps1` | `privacy-check: OK.`, código 0. No marcó nada de `landing/`. |
| f | Android | `landing` aparece 0 veces en `settings.gradle*` y en `build.gradle*`; `git status` de `app`, `domain`, `demo-feed`, `gradle` y `*.gradle*` / `*.kts` vacío. No se ejecutó Gradle (opcional). |
| g | Acentos | UTF-8 sin BOM; sin U+FFFD. Los 5 resultados de la búsqueda son legítimos: una URL de DevTools con parámetro en `check-widths.mjs`, una URL de ejemplo con parámetro en una prueba, y el carácter de la A con tilde que usan como patrón `readme.test.mjs` y el plan de tareas para describir la propia búsqueda. |

**NOT VERIFIED** (no se ha hecho, y no se da por hecho): revisión visual del propietario (incluido el juicio sobre el primer viewport); Lighthouse; lector de pantalla; dispositivo móvil real; revisión del inglés por el propietario; Gradle (`assembleDebug`); la comprobación de anchos solo se hizo en Edge sin interfaz, no en Chrome ni en un teléfono. Ninguna comprobación se relajó para que el Verificador pasara.

## Estado de P0-R (revisión visual del héroe, D-L8)

Tareas 24 a 33 ejecutadas. **A la espera de la aprobación visual escrita del propietario**; P1 sigue bloqueado y no hay commits, push, tag ni publicación (`HEAD` sigue en `ea362eb`).

| Comprobación | Resultado |
|---|---|
| `npm run build` | Código 0; `astro check` con 0 errores y 0 advertencias. |
| `npm test` | Código 0; 420 pruebas, 420 aprobadas. |
| `npm run check` | Código 0; 25 aprobadas, 0 fallidas, 3 pendientes informativas (release, contacto, ranura `hero-inicio`). La matriz de contraste (71 pares) incluye la del héroe. |
| `scripts/check-widths.mjs` (Edge headless, preview temporal ya detenido) | 16 PASS, 0 FAIL. En 360×800 y 1280×720, h1, "Para Android" y CTA caben en el primer viewport (dato, no juicio visual). |
| HTML generado | Hash de la CSP coincide con el script en línea en las dos páginas; 0 atributos `style=` y 0 `<style>`; 0 recursos externos; CTA `<span data-cta="soon">` sin `href`; 0 `dashed` en HTML y CSS. |
| `check-privacy.ps1` | `privacy-check: OK.` |
| Gradle | `landing` aparece 0 veces en `settings.gradle*` y `build.gradle*`. |
| `git status --short` | Solo `landing/` y `.kiro/specs/fuga-landing/`, más lo preexistente (`.validation-scratch/`, `assets/`) y un `tasks.md` suelto en la raíz (copia con acentos corruptos de un `Header.astro`, anterior a este trabajo; no se borró). |
| Acentos | UTF-8 sin BOM, sin U+FFFD ni mojibake en `landing/` ni en la spec. |

**NOT VERIFIED:** revisión visual del propietario (disco sin tocar texto con las horas 6, 12, 17, 18 y 0; orientación del arco C); Lighthouse; lector de pantalla; dispositivo móvil real; revisión del inglés (D-L3); anchos solo en Edge sin interfaz.

## Estado de P1

P1 se inició por aprobación escrita del propietario (D-L9, 2 dic 2026) con prioridad visual. La publicación en GitHub Pages fue aprobada: la tarea **22.10 está hecha** (`site: 'https://camilo-atb.github.io'`, `base: '/FUGA'`, `canonical` y `hreflang`, rutas internas bajo `/FUGA/`) y el workflow de despliegue vive en `.github/workflows/deploy-landing.yml`; la publicación manual (commit, push, tag y el despliegue en sí) la hace el orquestador, no esta tarea. Tareas 17.1 a 17.6 (narrativa de "Cómo funciona") y **18, 21 y 22 ejecutadas** (ritmo visual del resto; CTA/Release PREPARADO sin publicar; secciones y metadatos). La tarea **19 (capturas reales) está hecha: 19.1** (capturas integradas en `media.json`) **y 19.2** (dimensiones reales por imagen en el `<img>`, pruebas de `media.test.mjs` y presupuesto con imágenes reales). Las cinco capturas suman 195 176 bytes en disco y, por ser perezosas y estar fuera del primer viewport, no cuentan en la carga inicial (≈144 600 bytes ≤ 600 000). De la tarea **20 (video/clip)** se hizo **20.1 (enlace al video de la demo)**: el propietario entregó la URL pública del video (`https://youtu.be/jxIrA9hohls`), se puso en `demoUrl` de `release.json` y la sección "Descargar" muestra el enlace saliente "Ver la demo" / "Watch the demo" (`<a href rel="noopener noreferrer">`, sin `<iframe>` ni reproductor de terceros), con independencia del CTA "Próximamente". La subtarea **20.2 (clip local `<video>`) sigue sin hacerse**: necesita material del propietario; su componente queda preparado y marcado como pendiente. De la tarea **23 (cierre de P1)** se hizo lo que no depende del propietario: la pasada de naturalidad del inglés (23.1, el inglés sigue PENDIENTE de su revisión), la revisión de semántica/accesibilidad automatizable (pruebas nuevas en `tests/semantics.test.mjs`) y el checkpoint final (23.4, sin publicar). **WOFF2 (23.2) y Lighthouse (23.3) quedan sin marcar**: el primero es una decisión del propietario sin beneficio de presupuesto y el segundo es NOT VERIFIED (lo ejecuta el propietario). Sin commits, push, tag ni publicación. Node 24.12.0, npm 11.6.2.

### Tareas 18, 21 y 22 (lo hecho, lo pendiente honesto)

- **Tarea 18 (ritmo visual).** Se añadió una **Claro_Reprise** reducida (crestas + disco estático, `aria-hidden`, sin resplandor, estrellas, arco ni texto) justo antes de "Descargar", como "regreso", y **dos Separador_Crestas** (entre "Qué es" y "Cómo funciona", y entre "Cómo funciona" y "Privacidad"). La geometría de ambos reutiliza las crestas de la escena (`src/lib/crests.ts`, única fuente; `ClaroScene` ahora las importa). El espaciado de sección (`clamp(64px, 10vw, 128px)`) y el ancho de columna (`65ch`) ya venían de P0. "Privacidad" se reorganizó en bloques con `h3`, con un glifo decorativo del conjunto permitido (crestas, anillo de Llegada, teléfono; sin candado, ojo, corazón ni escudo) por hecho, y su tabla de permisos apila "permiso" y "para qué sirve" por debajo de 640 px. Sin efectos nuevos ni degradados.
- **Tarea 21 (CTA/Release PREPARADO, sin publicar).** `release.json` sigue vacío (solo `minAndroid`), así que el CTA sigue en "Próximamente". El CTA ya estaba listo para pasar a `<a href=releaseUrl>` con versión, tamaño, SHA-256 y los comandos `Get-FileHash`/`sha256sum` en cuanto haya datos reales (lógica pura en `src/lib/cta.ts`, probada con fixtures). Se añadió el **aviso para iPhone/iPad** (`src/lib/apple.ts` + `AppleNotice.astro`): detección en cliente que solo lee la cadena del agente de usuario, sin guardarla ni enviarla, no oculta el CTA y sin JavaScript no aparece. El **QR** (`QrCode.astro`) queda **preparado tras la compuerta de `releaseUrl`**: mientras `releaseUrl` esté vacío **no se muestra**, y no se añadió ninguna dependencia. **Decisión de dependencia (tarea 21.3):** no hay `releaseUrl` ni aprobación de dependencia, así que se dejó la compuerta y la posición listas; el SVG del QR se generará cuando exista `releaseUrl` y el propietario apruebe el generador o la dependencia `qrcode`. **No se tocó `C:\Users\USER\fuga-release\` ni la Release.**
- **Tarea 22 (secciones y metadatos).** Nuevas secciones: "Cómo probarla en 2 minutos" (de README "Try it without an NFC tag"), "Especificaciones técnicas" (solo hechos; versión y tamaño aparecen solo con datos reales de la Release), "Preguntas frecuentes" (`<details>`/`<summary>`, accesible sin JavaScript extra), "Detrás de FUGA" (cómo se construyó con Kiro, sin logo ni métricas) y "Hacia dónde puede crecer" (ideas futuras, sin fechas; reconcilia C7: no incluye "planear una intención con un momento del día"). El contacto ya salía de `contact.json` (vacío → bloque omitido). Metadatos: se añadieron `og:*` y `twitter:*` **sin URL absoluta** (no hay `site`); `og:url` y `og:image` quedan pendientes. Los datos estructurados `SoftwareApplication` solo se emiten con datos reales de la Release (`src/lib/seo.ts`): hoy no se emite nada. Cada afirmación factual nueva tiene su fila en la Tabla_Fuentes (S25 a S31) y su mapeo en `src/data/fuentes.json`.

**Favicons PNG (tarea 22.8): PENDIENTE documentado.** No se generaron los PNG del favicon: hacerlo exige leer o escribir binarios de imagen, fuera de las herramientas de este trabajo. Se conserva el favicon SVG (`public/favicon.svg`) y `apple-touch-icon`/variantes PNG quedan pendientes. Cuando se generen, derivarlos del SVG (fondo sólido `#0E1B20`, símbolo ≤70 %) y mantener la comprobación de símbolo del Verificador.

### Comprobación de las tareas 18, 21 y 22 (Node 24.12.0, npm 11.6.2)

| Comprobación | Resultado |
|---|---|
| `npm run build` | Código 0; `astro check` sin errores ni advertencias; 2 páginas. |
| `npm test` | Código 0; 594 pruebas, 594 aprobadas (tarea 22.10: se ajustaron `base-head`, `pages`, `header`, `footer` y `readme` al nuevo `site`/`base`, y se añadió la prueba que recorre `dist/` buscando rutas sin `/FUGA/`). Incluye las de P1: `claro-reprise`, `crest-separator`, `rhythm`, `privacy-layout`, `apple-notice`, `qr`, `extra-sections` y `seo.unit`. |
| `npm run check` | Código 0; 26 aprobadas, 0 fallidas, 3 pendientes informativas (capturas, datos de Release y contacto, ranura `hero-inicio`). `recursos-externos` aprueba con `canonical`/`hreflang` del propio sitio. `how` (K1 a K10) cubre la Claro_Reprise y los separadores. |
| Margen de JavaScript | 4 073 bytes gzip de 15 360: margen de **11 287 bytes**. El aviso de Apple y `isAppleMobile` apenas suman al total. |
| Margen de carga inicial | 143 881 bytes (`/`) y 143 800 bytes (`/en/`) de 600 000: margen de **≈456 119 bytes**. Las nuevas secciones y la reprise añaden solo HTML y CSS (gzip). |
| HTML generado | Un único `svg.claro-scene` (héroe); una `svg.claro-reprise` justo antes de `#descargar`; dos `svg.claro-sep` entre secciones textuales. Hash de la CSP correcto en las dos páginas; 0 `style=`; 0 recursos externos; 0 `dashed`; CTA `<span data-cta="soon">` sin `href`; `og:*`/`twitter:*` sin URL absoluta; sin JSON-LD (no hay datos reales); aviso de Apple con `hidden`. |
| `check-privacy.ps1` | `privacy-check: OK.` |
| Gradle | `landing` aparece 0 veces en `settings.gradle*` y `build.gradle*`. |
| `git status --short` | Solo `landing/` y `.kiro/specs/fuga-landing/`, más `assets/` (preexistente, sin seguimiento). |
| Acentos | UTF-8 sin BOM; sin mojibake ni U+FFFD en `landing/` ni en la spec. |

**Ritmo del resto de la página.** La Claro_Reprise cierra la página antes de "Descargar" como "regreso", con la misma luz del héroe; dos separadores de crestas marcan las pausas entre las secciones textuales. "Privacidad" pasó a bloques con `h3` y glifos decorativos; su tabla apila dos campos por fila en móvil.

**NOT VERIFIED** (no se ha hecho, y no se da por hecho): revisión visual de la reprise, los separadores y el ritmo en 360×800 y 1280×720 en ambos Temas; `scripts/check-widths.mjs` (no se relanzó en este bloque: necesita `preview` y un navegador); el aviso de Apple en un iPhone/iPad real; Lighthouse; lector de pantalla; dispositivo móvil real. Ninguna comprobación se relajó para que el Verificador pasara.

### Desviaciones de la narrativa (D-L9) a confirmar por el propietario

1. **Ruta y firma de `check-how`.** `design.md` decía `scripts/check-how.mjs` con `checkHow(distDir)`. El código vive en `scripts/checks/how.mjs` (como `hero`) y `scripts/check-how.mjs` es solo el comando de `npm run check:how`. `checkHow` acepta el contexto del Verificador o, por compatibilidad, la ruta de `dist/`. Dentro de `npm run check` sale como un resultado `how`.
2. **K6 y `scroll-behavior`.** `base.css` tiene `html { scroll-behavior: smooth }` desde P0 (para las anclas; movimiento reducido lo anula). K6 solo lo marca si se fuerza con `!important` o se pone en la narrativa o en sus ancestros distintos de `html`; el desplazamiento con rueda o tacto sigue siendo el nativo. Si prefieres prohibirlo también en `html`, hay que quitar esa línea y las anclas saltarán sin animación.
3. **H3 sin retardo.** Para `transition`, H3 cuenta el primer tiempo de cada elemento (la duración) y descarta el segundo (el retardo); `transition-delay` no cuenta. 900 ms solo se admite si el selector contiene `.anillo-llegada`. La lectura de CSS compartida está en `scripts/lib/css.mjs`.
4. **Formas del CSS compilado.** Se aceptan `(width>=960px)` y `.3s`, que son lo que produce el minificador de Astro, además de las formas sin compilar.

### Pulido visual final (D-L9, sin spec nueva)

Última pasada de calidad visual pedida por el propietario ("que se vea viva", con sobriedad). Solo `landing/`, solo CSS y mejoras progresivas por JS; sin colores, fuentes, iconos ni medios nuevos. Documentada en `design.md` → "Pulido visual (D-L9)". Todo queda estático con `prefers-reduced-motion: reduce` y con pruebas nuevas.

- **Escena viva (héroe).** El resplandor del Claro "respira" por `requestAnimationFrame` en `src/lib/claro-disc.ts`: opacidad ±6 % y escala ±2 %, ciclo de 10 s, muy sutil. Escribe `--resp-vivo`/`--resp-escala` (nunca `style=`). Se anula con movimiento reducido y se detiene con `document.hidden`. Sin `@keyframes`. Estrellas de noche estáticas.
- **Paralaje muy suave de las crestas.** Un solo listener de `scroll` pasivo coalescido en el mismo rAF escribe `--parallax` (0 a 24 px) y mueve solo las crestas lejana y media; la cercana queda anclada para sellar el borde. Desactivado por completo con movimiento reducido. Sin librerías. **No se descartó**: es barato y estable (un listener, una variable, 24 px máx.).
- **Cambio de pantalla del teléfono fijo.** Fundido de 300 ms + desplazamiento vertical de 10 px (`transform`, 300 ms). Dentro de K5/H3 (0/300/600; 900 solo en `.anillo-llegada`).
- **Entrada de los pasos al entrar en vista.** Segundo `IntersectionObserver` en `HowItWorks` (una vez por paso), opacidad + 10 px, tras `.narrativa[data-reveal]`; sin JS o con movimiento reducido los pasos quedan visibles sin animación.
- **Ritmo de cierre.** `.claro-reprise + .seccion` reduce el aire superior de "Descargar" para que el "regreso" entre sin banda vacía. K8 intacto (≤1 reprise, ≤3 separadores).

| Comprobación (Node 24.12.0, npm 11.6.2) | Resultado |
|---|---|
| `npm run build` | Código 0; `astro check` sin errores ni advertencias; 2 páginas. |
| `npm test` | Código 0; **573 pruebas, 573 aprobadas** (nuevas en `claro-disc`, `claro-scene` y `how-narrative` para respiración, paralaje, desplazamiento del fundido y entrada de pasos, todas con su caso de movimiento reducido). |
| `npm run check` | Código 0; `hero` (H1 a H10) y `how` (K1 a K10) aprobadas; sin relajar ninguna regla. |
| Margen de JavaScript | **4 510 bytes gzip** de 15 360: margen de **10 850 bytes** (la respiración y el paralaje suman ~440 bytes gzip). |
| Margen de carga inicial | **144 515 bytes** (`/`) y 144 448 (`/en/`) de 600 000: margen de **≈455 485 bytes**. |
| `scripts/check-widths.mjs` | **16 de 16 combinaciones PASS** (320/360/768/1280 px × día/noche × `/` y `/en/`), sin desbordamiento horizontal. Primer viewport 360×800 y 1280×720: h1, "Para Android" y CTA **dentro** en ambos Temas e idiomas. Edge sin interfaz, sobre `npm run preview`. |
| CSP / `style=` / `dashed` | Hash de la CSP intacto (sin script en línea nuevo); 0 `style=` (las posiciones van por `setProperty`); 0 `dashed`. |
| `check-privacy.ps1` | `privacy-check: OK.` |
| Gradle / git | `landing` 0 veces en `settings.gradle*`/`build.gradle*`; cambios solo en `landing/` y `.kiro/specs/fuga-landing/`. |
| Acentos | UTF-8 sin BOM; sin mojibake. |

**NOT VERIFIED** (no se ha hecho y no se da por hecho): revisión visual a ojo de la respiración, el paralaje, el cambio de pantalla y la entrada de pasos en un dispositivo real; que el latido se perciba "vivo" pero sobrio; movimiento reducido real del sistema; lector de pantalla; Lighthouse. El inglés sigue PENDIENTE de la revisión del propietario (D-L3). No se convirtió a WOFF2 (decisión pendiente). Sin P2 (sin estrellas animadas, sin video de bucle, sin dominio). Sin capturas, video, URLs ni datos inventados. Sin commit, push, tag ni Release.

## Desviaciones registradas

Cambios respecto de `design.md` y de la lista de tareas, anotados para que el propietario los vea:

- **Lista_Negaciones en `src/data/negations.json`** (ruta del diseño), no en `src/i18n/negations.json` como dice el glosario de los requisitos.
- **Script `test`:** `node --test "tests/**/*.test.mjs"`; en Node 24.12.0, `node --test tests/` falla con MODULE_NOT_FOUND.
- **`anchors` en los diccionarios:** las claves de las anclas (`que-es`, `como-funciona`, `privacidad`, `descargar`) viven en `es.json` y `en.json` bajo `anchors`.
- **`src/data/fuentes.json`:** asocia claves i18n con identificadores S01 a S24 y guarda su origen y ubicación. El estado de cada fila vive en este README.
- **`src/node-crypto.d.ts` y `src/node-fs.d.ts`:** declaraciones de tipos mínimas para los módulos de Node que usan los componentes en compilación, sin instalar `@types/node`.
- **`vite.build.assetsInlineLimit: 0`** en `astro.config.mjs`: evita que Vite incruste los scripts pequeños en el HTML, para poder mantener la CSP sin `'unsafe-inline'`.
- **Módulos `src/lib/nav.ts`, `slot.ts`, `rotation.ts`, `cta.ts` y `footer.ts`:** la lógica de presentación de esos componentes se extrajo a funciones puras para probarla sin DOM.
- **`src/layouts/LandingPage.astro`:** el ensamblaje de las dos páginas vive en este layout compartido; `index.astro` y `en/index.astro` solo le pasan el idioma.
- **Componente `DownloadSection`:** envuelve la sección "Descargar" alrededor de `DownloadCta`.
- **Un solo `<nav>`:** desde D-L8 el encabezado ya no tiene navegación ni menú móvil; las anclas y el enlace al repositorio viven en el `<nav aria-label>` del pie.
- **Verificador:** revisa las Palabras_Prohibidas en los diccionarios y en el texto visible del HTML generado (los componentes no contienen texto literal), no en el código de los componentes. La comprobación `release` se divide en `release-urls` y `release-campos`. Los fixtures de sus pruebas se crean en `tests/fixtures/run-*` durante la prueba y se borran al terminar.
- **Tabla_Fuentes:** el Verificador exige que el texto ES y EN de cada fila coincida con alguna clave del diccionario que use ese identificador; si cambias el texto del sitio, actualiza la fila.

### Desviaciones de las tareas 18, 21 y 22 (D-L9)

- **`src/lib/crests.ts`:** la geometría de las tres crestas es ahora una única fuente. `ClaroScene` la importa (las curvas no cambian) y `ClaroReprise` la reutiliza escalada a 280 de alto, así la reprise queda dentro de ±4 de la escena por construcción.
- **`navigator.userAgent` en el Verificador (`checks/perf.mjs`):** se retiró de la lista de huella prohibida porque R24.7 permite leer la cadena del agente de usuario para el aviso de iPhone/iPad. Siguen prohibidos `platform`, `hardwareConcurrency`, `deviceMemory`, `plugins`, `mimeTypes`, `userAgentData`, la geolocalización y las cookies, y cualquier exfiltración (fetch, sendBeacon, localStorage) la marca el escaneo de recursos externos. La prueba de almacenamiento se actualizó en consecuencia.
- **`check-how` K8 y los scripts colgados por Astro:** un separador entre dos secciones puede quedar precedido por el `<script>` de módulo que Astro cuelga tras un componente (p. ej. `HowItWorks`). La comprobación descarta esos scripts finales antes de verificar que el separador sigue a un `</section>`.
- **QR preparado tras la compuerta (tarea 21.3):** sin `releaseUrl` ni aprobación de dependencia, `QrCode.astro` no genera ni muestra nada; deja lista la compuerta, el `@media` de escritorio y la posición. No se añadió ninguna dependencia.
- **Datos estructurados y Open Graph:** `og:*`/`twitter:*` se emiten sin URL absoluta (no hay `site`); el JSON-LD `SoftwareApplication` (`src/lib/seo.ts`) solo se emite con datos reales de la Release, hoy no se emite. `og:image`, `og:url`, `sitemap.xml` y `robots.txt` quedan para cuando exista `site`.
- **Favicons PNG (tarea 22.8):** no se generaron; exigen escribir binarios de imagen. Se conserva el favicon SVG y quedan como pendiente documentado.

## Desviaciones D-L8 a confirmar por el propietario

Revisión visual del héroe (D-L8, 2 dic 2026). Cada punto se aparta del texto literal de `requirements.md` o de `design.md` y espera tu confirmación; después se actualizarán esos documentos.

1. **Disco de luz en la caja del héroe (R5.7).** `t` y la hora salen de `discPosition()` sin cambios, pero la posición se mapea a una banda de la caja del héroe (`src/lib/hero.ts`): zona derecha del cielo en escritorio y franja superior en móvil. El script escribe `--disc-x` y `--disc-y` **con sufijo `px`** (unidades del `viewBox`), porque el CSS de `cx` y `cy` lo exige.
2. **Posición por defecto sin JavaScript (R5.10).** `1080px, 190px` en escritorio y `800px, 100px` en móvil, en lugar de `t = 0,5` (720, 115,2), que caería sobre el texto.
3. **Arco del símbolo C (nuevo en la escena).** Un `<circle>` de trazo (270°, `--primario` al 40 %) alrededor del disco. La abertura mira hacia **arriba** (giro de −45°); **hay que revisarla a ojo** frente a `branding/fuga-symbol.svg`.
4. **Texto del dispositivo acortado.** `hero.deviceNote` dice "Probada solo en un Motorola Edge 60 Fusion." (sin "Android 16") para que la línea de plataforma quepa en dos líneas a 360 px.
5. **Línea del CTA.** `cta.soonNote` es "Aún no hay un APK publicado." (28 caracteres, límite 60), visible aparte con el velo.
6. **`hero-inicio` no se renderiza.** La ranura sigue en `media.json` (P1), pero el héroe no tiene ranura, marco de teléfono ni imágenes. `check-hero` falla si aparece (H2).
7. **CTA tonal al 38 % de opacidad.** "Próximamente" es un `<span>` tonal (`--primario-suave`) sin `href`, `role` ni `tabindex`; el 38 % se aplica solo al control, no a la línea explicativa. Nunca lleva relleno `--primario` (H4).
8. **Encabezado transparente solo arriba (R7.3).** Transparente mientras la página está arriba del todo; al desplazarse, y siempre sin JavaScript, usa `--fondo` al 90 %. Sin `backdrop-filter`.
9. **Repositorio y anclas en el pie (R7.1, R7.10).** El encabezado solo tiene marca, idioma y tema. Las anclas "Cómo funciona", "Privacidad" y "Descargar" y el enlace al repositorio (si `repoUrl` existe) viven en el `<nav aria-label>` del pie.
10. **Ranuras tonales, sin `dashed` (R10.7, R10.8).** El marcador pasa de borde discontinuo y "Captura pendiente" a una superficie `--superficie` de 20 px, sin borde, con un glifo de crestas decorativo (`aria-hidden`), "Captura real próximamente" / "Real screenshot coming soon" y el contenido esperado. Ya no muestra el identificador de la ranura. No hay `dashed` en ningún CSS ni HTML compilado (H1).
11. **Velo de legibilidad.** `.hero-velo` (70 % de `--fondo`, 12 px, color plano) obligatorio bajo `--texto-suave` e `--intencion` en el héroe (H10).
12. **Opacidad del resplandor.** `design.md` dice 0,35. La escena usa 0,30 de día y 0,42 de noche (`--luz`); la matriz de contraste del héroe se calcula con esos valores reales (también pasa con 0,35). No hizo falta aplicar la escalera del diseño ni añadir colores.
13. **Ruta de `check-hero`.** `design.md` decía `scripts/check-hero.mjs`; el código vive en `scripts/checks/hero.mjs` (como `structure`, `content`, `contrast` y `perf`) y `scripts/check-hero.mjs` es solo el comando de `npm run check:hero`. Dentro de `npm run check` salen dos resultados: `hero` y `hero-ranura` (pendiente, informativo).
14. **Clases del botón.** El diseño habla de `.btn-primary`; el código usa `.btn--primario` (y `check-hero` acepta ambos nombres).
