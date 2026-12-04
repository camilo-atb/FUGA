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
| `demoUrl`, `devpostUrl` | URL `https://`. | No se muestran esos enlaces. |
| `minAndroid` | Ya está en `10 (API 29)`; no lo cambies sin cambiar el requisito de la app. | |

Una URL con otro esquema (`http://`, `ftp://`) o un `sha256` de otra longitud no se muestra y hace fallar `npm run check`, con el campo en el mensaje. Los datos de la Release salen de `docs/release-signing.md` ("Signed APKs"), verificados por el propietario. No pongas ningún valor que no hayas comprobado.

## Añadir capturas (`media.json`)

`src/data/media.json` tiene cinco ranuras: `hero-inicio`, `paso-1`, `paso-2`, `paso-3` (una foto real de la etiqueta NFC) y `paso-4`. Cada una tiene `dia`, `noche` y un `alt` en español y en inglés.

1. Copia los archivos a `public/media/` (formatos web ligeros, con la proporción del marco: 360×780 para capturas y 640×480 para fotos).
2. Escribe en `dia` y `noche` el nombre del archivo, **relativo a `public/media/`** (por ejemplo `inicio-dia.png`).
3. Con ambas rutas se muestra una imagen por Tema; con una sola, esa imagen para los dos Temas; con ninguna, el marcador tonal "Captura real próximamente" (superficie `--superficie`, sin borde, con un glifo de crestas decorativo y el contenido esperado). `hero-inicio` se queda en `media.json` para P1, pero **no se renderiza** en ninguna parte (D-L8).
4. Revisa el `alt` de cada ranura en los dos idiomas. No uses capturas con marcas de terceros ni imágenes simuladas de la app.

`npm run check` falla si una ruta no existe y lista las ranuras pendientes o parciales como información.

## Contacto (`contact.json`)

`src/data/contact.json` admite `nombre`, `portafolio`, `github`, `linkedin` y `correo` (sin `mailto:`). Las URLs deben ser `https://`. Solo se muestran los campos con valor; si todos están vacíos, el bloque de contacto y su encabezado se omiten. Hoy está vacío.

## Tema (día y noche)

- El Tema `auto` se decide con la **hora local** del navegador: día de 6:00 a 17:59 y noche el resto.
- La elección manual (Día o Noche) se guarda solo en `localStorage['fuga-tema']`. "Automático por hora" borra esa clave. Es la única clave que usa el sitio.
- **No usa `prefers-color-scheme`.** La landing sigue la hora, no el modo del sistema (conflicto C4 de `requirements.md`, resuelto a favor de la hora local).
- Con `auto`, el Tema no se reevalúa mientras la página está abierta: se calcula una vez al cargar. Recargar la página lo recalcula.
- Sin JavaScript se aplica el Tema día y el selector no se muestra.

## `site` y `base`

Hoy `site` y `base` están **sin definir** en `astro.config.mjs` (decisión D-L5), así que no se generan `canonical` ni `hreflang` y las rutas internas empiezan por `/`. Todas las rutas internas pasan por `withBase()` (`src/lib/base.ts`).

Para publicar más adelante en GitHub Pages bajo `/FUGA`, el propietario decide la URL pública y entonces:

1. En `astro.config.mjs`, define `site: 'https://<usuario>.github.io'` y `base: '/FUGA'`.
2. Ejecuta `npm run build`, `npm test` y `npm run check` de nuevo y revisa los enlaces y las fuentes.
3. Revisa el Verificador: con `site` definido aparecerán `canonical` y `hreflang`, que apuntan a tu propio sitio. La comprobación de recursos externos tendrá que admitirlos explícitamente (hoy los trataría como externos).

Mientras no se defina, la URL pública y la base figuran en el Registro de Pendientes.

## Tabla_Fuentes

Cada afirmación factual del sitio ("Qué es FUGA" y la privacidad) tiene un identificador y una fila aquí. El mapa de claves de `es.json` a identificadores está en `src/data/fuentes.json`. `Confirmada` significa que el origen es `README.md`, `docs/delivery-state.md` o el manifiesto de `app/` y que el archivo existe. `Pendiente` significa que no hay respaldo en esas fuentes. El Verificador (comprobación `tabla-fuentes`) falla si un identificador usado no tiene fila, si una fila Confirmada no tiene un origen permitido y existente, o si el texto de la fila ya no coincide con el diccionario.

| Id | Texto ES | Texto EN | Origen | Ubicación | Estado |
|---|---|---|---|---|---|
| S01 | FUGA te invita a volver a una intención tuya, sin bloquear nada. | FUGA invites you back to an intention of yours, without blocking anything. | README.md | Introducción: app de Android centrada en la privacidad | Confirmada |
| S02 | No bloquea apps. | It doesn't block apps. | README.md | What FUGA is not: no bloquea ni cierra ninguna app | Confirmada |
| S03 | No tiene rachas, puntos ni metas. | It has no streaks, points or goals. | README.md | What FUGA is not (sin sistema de puntos) y What FUGA is (Historial sin totales, rachas ni puntuaciones) | Confirmada |
| S04 | No te vigila: no tiene permiso de Internet. | It doesn't watch you: it has no Internet permission. | README.md | What FUGA is not y Permissions: nunca INTERNET | Confirmada |
| S05 | No pide cuenta ni correo. | It doesn't ask for an account or an email. | README.md | What FUGA is not: sin backend ni cuentas | Confirmada |
| S06 | La invitación es una notificación voluntaria con tres acciones: Ver opciones, Más tarde y Ahora no. Asoma unos segundos, sin sonido ni vibración. | The invitation is a voluntary notification with three actions: View options, Later and Not now. It peeks in for a few seconds, with no sound or vibration. | README.md | What FUGA is e Invitations: tres acciones (View options, Later, Not now) | Confirmada |
| S07 | La invitación es una notificación voluntaria con tres acciones: Ver opciones, Más tarde y Ahora no. Asoma unos segundos, sin sonido ni vibración. | The invitation is a voluntary notification with three actions: View options, Later and Not now. It peeks in for a few seconds, with no sound or vibration. | docs/delivery-state.md | Limitaciones: las Invitaciones asoman unos segundos sin sonido ni vibración (verificado en el Motorola Edge 60 Fusion) | Confirmada |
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

La fila S19 queda **Pendiente**: el permiso interno `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` de AndroidX no consta en `README.md`, en `docs/delivery-state.md` ni en el manifiesto principal. El texto sigue en la página porque describe algo observable al listar los permisos del APK; el propietario decide si lo conserva, lo respalda en una fuente permitida o lo quita.

## Fuentes tipográficas

- Se sirven los cuatro archivos **TTF** que ya existen en `app/src/main/res/font/`, copiados sin cambios a `public/fonts/`: `figtree_regular.ttf`, `figtree_medium.ttf`, `figtree_semibold.ttf` y `fraunces_soft_regular.ttf` (124 368 bytes en total). `@font-face` declara `format('truetype')`.
- Las licencias **SIL OFL 1.1** de Figtree y Fraunces están en `public/licenses/` y el pie las enlaza.
- La conversión a **WOFF2** está **pendiente** (P1, necesita aprobación del propietario). No hay ningún WOFF2 en el repositorio ni dependencia para generarlo. Procedimiento manual, fuera del proyecto: con fontTools (`pip install fonttools brotli`), `python -c "from fontTools.ttLib import TTFont; f=TTFont('x.ttf'); f.flavor='woff2'; f.save('x.woff2')"` por cada archivo, y luego cambiar `@font-face` a `format('woff2')`.
- Con los TTF, la carga inicial medida por el Verificador queda muy por debajo de los 600 000 bytes (unos 138 000), así que la conversión no es obligatoria para cerrar P0.

## Registro de Pendientes

Todo esto falta y no se ha inventado. "Marcador" es lo que ve la persona que visita la página.

| Pendiente | Dónde se rellena | Marcador visible |
|---|---|---|
| URL pública y `base` (D-L5) | `astro.config.mjs` | Sin `canonical` ni `hreflang`; rutas desde `/`. |
| Release publicada: URL de la Release, URL del APK, versión, tamaño y SHA-256 | `src/data/release.json` | Botón "Próximamente" con la línea "Aún no hay un APK publicado". |
| Capturas reales (cuatro pantallas y la foto de la etiqueta NFC) | `src/data/media.json` y `public/media/` | Marcador tonal "Captura real próximamente" (sin borde discontinuo), solo bajo "Cómo funciona". |
| Video de la demo | `src/data/release.json` (`demoUrl`) | No aparece el enlace. |
| Devpost | `src/data/release.json` (`devpostUrl`) | No aparece el enlace. |
| Contacto | `src/data/contact.json` | El bloque de contacto no aparece. |
| Repositorio público | `src/data/release.json` (`repoUrl`) | Sin enlace al código ni al manifiesto; la verificación de permisos solo indica `aapt2 dump permissions`. |
| Revisión del inglés por el propietario | Sección "Revisión del inglés" | Ninguno: el texto inglés está escrito, sin revisar. **Bloquea P1 y la publicación.** |
| Conversión a WOFF2 (pendiente, sin dependencia nueva) | `public/fonts/` y `@font-face` | Ninguno: se sirven TTF. |
| Medición con Lighthouse | Manual | Ninguno. |
| Revisión visual del propietario, lector de pantalla y dispositivo real | Manual (ver Accesibilidad) | Ninguno. |
| Ancho de las 16 combinaciones: **verificado** con `scripts/check-widths.mjs` (16 PASS, Edge headless). Falta repetirlo si cambia el diseño | `scripts/check-widths.mjs` | Ninguno. |
| Ranura `hero-inicio` (captura del héroe): entra en P1; hoy no se renderiza en ninguna parte | `src/data/media.json` | Ninguno (el héroe es solo la escena del Claro). |
| Aspecto del héroe (D-L8) a 360×800 y 1280×720 con las horas 6, 12, 17, 18 y 0 (que el disco no toque texto): **NOT VERIFIED**; revisión visual del propietario | Revisión visual | Ninguno. |
| Aspecto del héroe a 360×800 y 1280×720: los cuadros del h1, "Para Android" y el CTA caben en el primer viewport (dato medido); el juicio visual es del propietario | Revisión visual | Ninguno. |
| Narrativa de "Cómo funciona" (D-L9): cambio de pantalla, fundido de 300 ms, anillo de 900 ms, apilado en móvil real, movimiento reducido real, lector de pantalla y capturas de pantalla del navegador: **NOT VERIFIED**; revisión visual del propietario. La foto real de la etiqueta NFC (ranura `paso-3`, tipo `foto`) y las cuatro capturas siguen pendientes | Revisión visual | Superficie tonal "Captura real próximamente" en las cuatro ranuras. |
| Fila S19 de la Tabla_Fuentes | Sección Tabla_Fuentes | La nota del permiso interno sigue visible. |

El Verificador lista como `[PENDIENTE]` las ranuras de captura y los campos vacíos de `release.json` y `contact.json`. Eso es información y no un fallo.

## Revisión del inglés

Los textos en inglés (`src/i18n/en.json`, título y descripción meta, `alt`, `aria-label`) los redactó el implementador, no el propietario (decisión D-L3). **Bloquea P1 y la publicación** hasta que el propietario los revise: vocabulario oficial (Stay, Arrival, Observed apps; nunca Session ni Visit), tono, precisión y naturalidad. Este README sigue en español.

- Estado: **Pendiente**
- Fecha: (sin revisar)
- Revisor: (sin asignar)
- Notas: (ninguna)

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

- **P1:** capturas reales; datos reales de la Release; APK de Demo Feed (opcional); QR de escritorio (necesita aprobar una dependencia); aviso para iPhone o iPad; sección "Cómo probarla en 2 minutos"; conversión a WOFF2; revisión del inglés.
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

P1 se inició por aprobación escrita del propietario (D-L9, 2 dic 2026) con prioridad visual. Tareas 17.1 a 17.6 ejecutadas (narrativa de "Cómo funciona"). **Parada en 17.6: a la espera de la aprobación visual escrita del propietario.** Las tareas 18 a 23 no se han empezado. Sin commits, push, tag ni publicación (`HEAD` sigue en `75bbc13`). Node 24.12.0, npm 11.6.2.

| Comprobación | Resultado |
|---|---|
| `npm run build` | Código 0; `astro check` sin errores; 2 páginas. |
| `npm test` | Código 0; 476 pruebas, 476 aprobadas. |
| `npm run check` | Código 0; 26 aprobadas, 0 fallidas, 3 pendientes informativas (capturas, datos de Release y contacto, ranura `hero-inicio`). La comprobación nueva `how` (K1 a K10) está aprobada. |
| Margen de JavaScript | 3 907 bytes gzip de 15 360: margen de 11 453 bytes. El módulo de la narrativa pesa 1 479 bytes sin comprimir. |
| Margen de carga inicial | 140 557 bytes (`/`) y 140 490 bytes (`/en/`) de 600 000: margen de 459 443 bytes. |
| `scripts/check-widths.mjs` (Edge headless, preview temporal ya detenido) | 16 PASS, 0 FAIL. |
| Edge headless a 1280×800 (script temporal en `%TEMP%`, ya borrado) | `.narrativa[data-viva]` presente; `.telefono-fijo` con `display: block` y `position: sticky`; su `top` queda en 88 px en tres posiciones de desplazamiento dentro de la sección (sticky comprobado); al centrar el paso 3 en la ventana, `.telefono-fijo__capa[data-paso="3"]`, el paso 3 y solo esa capa tienen `data-activo` y `.narrativa` tiene `data-anillo="asentado"`. Igual en `/` y `/en/`. |
| HTML generado | Hash de la CSP correcto en las dos páginas (lo recalcula la comprobación `csp` del Verificador); 0 `style=`; 0 recursos externos; 0 `dashed` en HTML y CSS; CTA `<span data-cta="soon">` sin `href`. |
| `check-privacy.ps1` | `privacy-check: OK.` |
| Gradle | `landing` aparece 0 veces en `settings.gradle*` y `build.gradle*`. |
| `git status --short` | Solo `landing/` y `.kiro/specs/fuga-landing/`, más `assets/` (preexistente, sin seguimiento). |
| Acentos | UTF-8 sin BOM; sin mojibake ni U+FFFD en `landing/` ni en la spec. |

**Ranuras pendientes:** `paso-1`, `paso-2`, `paso-3` (foto de la etiqueta NFC) y `paso-4` (más `hero-inicio`, que no se renderiza). Mientras no haya capturas, el cambio de pantalla se percibe por el texto "Captura real próximamente" y el contenido esperado de cada paso.

**Comportamiento de la narrativa por ancho.** Desde 960 px y con JavaScript: dos columnas, pasos a la izquierda con la línea de recorrido, y un único teléfono fijo (sticky) a la derecha cuyo contenido cambia con un fundido de 300 ms según el paso que cruza el centro de la ventana; las copias en línea se ocultan. Por debajo de 960 px, o sin JavaScript o sin `IntersectionObserver`: los cuatro pasos apilados, cada uno con su teléfono en línea, todo visible y estático. El anillo de Llegada se asienta una sola vez (900 ms) al llegar al paso 3, y aparece ya asentado sin JavaScript o con movimiento reducido.

**NOT VERIFIED** (no se ha hecho, y no se da por hecho): capturas de pantalla del navegador (no se tomaron); revisión visual del cambio de pantalla, del fundido, del anillo y del apilado en un móvil real; movimiento reducido real; lector de pantalla; Lighthouse; la comprobación sticky se hizo solo en Edge sin interfaz. Ninguna comprobación se relajó para que el Verificador pasara.

### Desviaciones de la narrativa (D-L9) a confirmar por el propietario

1. **Ruta y firma de `check-how`.** `design.md` decía `scripts/check-how.mjs` con `checkHow(distDir)`. El código vive en `scripts/checks/how.mjs` (como `hero`) y `scripts/check-how.mjs` es solo el comando de `npm run check:how`. `checkHow` acepta el contexto del Verificador o, por compatibilidad, la ruta de `dist/`. Dentro de `npm run check` sale como un resultado `how`.
2. **K6 y `scroll-behavior`.** `base.css` tiene `html { scroll-behavior: smooth }` desde P0 (para las anclas; movimiento reducido lo anula). K6 solo lo marca si se fuerza con `!important` o se pone en la narrativa o en sus ancestros distintos de `html`; el desplazamiento con rueda o tacto sigue siendo el nativo. Si prefieres prohibirlo también en `html`, hay que quitar esa línea y las anclas saltarán sin animación.
3. **H3 sin retardo.** Para `transition`, H3 cuenta el primer tiempo de cada elemento (la duración) y descarta el segundo (el retardo); `transition-delay` no cuenta. 900 ms solo se admite si el selector contiene `.anillo-llegada`. La lectura de CSS compartida está en `scripts/lib/css.mjs`.
4. **Formas del CSS compilado.** Se aceptan `(width>=960px)` y `.3s`, que son lo que produce el minificador de Astro, además de las formas sin compilar.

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
