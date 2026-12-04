# Documento de diseño

## Overview

Este diseño implementa la landing de FUGA, fase P0, como un subproyecto Astro estático independiente en `landing/`, descrito en `requirements.md` (aprobado, decisiones D-L1 a D-L7, 2 dic 2026). La landing es una pieza de marketing informativa de bajo riesgo técnico: no hay backend, no hay estado mutable del lado del servidor, no hay autenticación y no hay persistencia de datos de la persona salvo una preferencia de tema en `localStorage`. El reto de diseño no es algorítmico sino de **disciplina de datos y de contenido**: cada afirmación factual debe provenir de un archivo del repositorio, cada palabra prohibida debe detectarse, cada configuración incompleta debe degradar a un estado honesto ("Próximamente", "Captura pendiente") en vez de inventar algo.

Por eso este diseño define dos piezas con la misma importancia:

1. **El sitio** (componentes Astro, tokens de tema, la escena del Claro, el sistema de datos tipados).
2. **El Verificador** (`npm run check`), un script Node sin dependencias de red que convierte una buena parte de los 20 requisitos en comprobaciones automáticas repetibles, porque la mayoría de los criterios de aceptación de `requirements.md` son del tipo "SHALL fallar/terminar con código distinto de 0 si...".

### Decisiones heredadas de las fuentes de verdad

- Paleta Bosque, tipografía Figtree/Fraunces, formas y movimiento: `.kiro/steering/visual-design.md` sección 3.2, 4, 5, 10.
- Vocabulario y reglas de producto: `.kiro/steering/product.md`, `.kiro/steering/rato-spec.md` (D32-N1: "Stay", nunca "Session").
- Símbolo C aprobado: `branding/fuga-symbol.svg`, `fuga-symbol-mono.svg`, `fuga-brand-spec.md` (D33).
- Hechos verificables: `README.md`, `docs/delivery-state.md`.
- Decisiones del propietario cerradas el 2 dic 2026 (`requirements.md`, "Decisiones del propietario"): disco de luz violeta en la escena (D-L1); monocromo del símbolo en tema día y favicon con fondo sólido `#0E1B20` (D-L2); inglés redactado por el implementador y sujeto a revisión del propietario antes de P1 y de publicar (D-L3); texto literal aprobado de "Qué es FUGA" (D-L4); URL pública y base sin definir (D-L5); Node 24.12.0 y npm 11.6.2 (D-L6); títulos SEO (D-L7).
- **D-L8 (revisión visual del héroe, 2 dic 2026).** P0 se reabrió porque el héroe "ni siquiera parece una landing": marcador de captura dominante, escena como franja inferior, texto sin relación con la escena, demasiado texto y un encabezado sobrecargado. Este diseño responde con la sección "Hero composition (D-L8)": una sola escena a sangre, encabezado reducido a marca, idioma y un botón de tema, y sin `ScreenshotSlot` ni `MobileMenu`. Las secciones afectadas (Architecture, File/folder layout, Theme system, Claro scene component, Components and Interfaces, Accessibility approach, Verificador, Properties, Mapeo a fases) se actualizaron; el resto no cambió.
- **D-L9 (inicio de P1 con prioridad visual, 2 dic 2026).** Aprobación escrita del propietario: "la página debe verse viva". Este documento añade la sección "How it works narrative (D-L9)" (teléfono pegajoso por pasos, línea de recorrido, anillo de Llegada de 900 ms, Claro_Reprise y separadores de crestas), las comprobaciones `check-how` K1 a K10, la ampliación de H3 a 900 ms solo para el anillo, y las propiedades 10 y 11. El teléfono pegajoso pasa de P2 a P1; los requisitos 5.2 y 10.15 se modifican en `requirements.md` y se registran en el conflicto C18. Lo demás de este documento (héroe, tema, CSP, presupuesto) no cambia.
- **Todas las decisiones están cerradas.** Solo quedan pendientes los datos reales: URL pública y `base` (D-L5), Release publicada (URL de Release, URL de APK, versión, tamaño y SHA-256), capturas reales, video, datos de contacto y la revisión del inglés por el propietario (D-L3). Ninguno es una pregunta abierta: cada uno se muestra como "Pendiente" y nunca se rellena con un valor inventado.

### Fuera de alcance de este documento

No se escribe código. No se tocan `app/`, el keystore, los APK, el tag ni la Release `v1.0.0`. El diseño cubre solo P0; P1 y P2 quedan documentados como puntos de extensión (sección "Mapeo a fases").

## Architecture

### Independencia del subproyecto

```mermaid
graph TD
    subgraph Repositorio FUGA
        A[app/ :app :domain :demo-feed] -->|Gradle| B[gradlew assembleDebug/Release]
        C[landing/] -->|npm| D[landing/dist/]
        E[.kiro/] --- A
        E --- C
    end
    B -.->|0 referencias a landing/| F[APK]
    D -.->|publicado aparte| G[GitHub Pages u otro hosting estático]
```

- `landing/` no aparece en `settings.gradle.kts` ni en ningún `build.gradle*` (Requisito 1.7). Gradle nunca visita ese directorio porque ningún `include()` lo referencia y porque Gradle solo empaqueta lo que un módulo declara en sus `sourceSets`.
- El APK no puede contener rutas de `landing/` porque `:app` solo empaqueta `app/src/main/**` y las dependencias declaradas; no hay una tarea que copie `landing/` a un recurso de Android (Requisito 1.8).
- La construcción de la landing (`npm install && npm run build`) no depende de Gradle, del JDK ni de Android SDK. Su única dependencia de entorno es Node.
- La verificación de independencia (Requisito 1.9) es un procedimiento documentado en el README de la landing, no una herramienta nueva: `git status --porcelain` y `git diff --stat` después del trabajo de P0, revisados a mano por el implementador antes de parar para la revisión del propietario.

### Por qué Astro y por qué estas restricciones

Astro en modo `output: 'static'` genera HTML en tiempo de compilación sin runtime de framework en el cliente (a diferencia de Next.js o SvelteKit, que asumen por defecto un componente hidratable). Esto encaja con el presupuesto de 15 KB de JavaScript (Requisito 15.2): el único JavaScript que se envía es el que este diseño escribe a mano (script de tema, botón de tema, frase rotatoria, posición del disco de la Claro_Escena y estado del encabezado sobre el héroe; ya no hay menú móvil), nunca un runtime de framework. Astro soporta islas de React/Vue/Svelte, pero el Requisito 1.2 las prohíbe explícitamente: no se instalan esos paquetes ni se usan directivas `client:*` sobre componentes de otro framework. Todos los componentes de este diseño son `.astro` (renderizados en compilación) con, como mucho, una etiqueta `<script>` embebida que Astro extrae a un archivo `.js` propio del sitio (ver "Dependencias").

### Flujo de compilación

```mermaid
sequenceDiagram
    participant Dev as Propietario (PowerShell)
    participant Astro as astro build
    participant Dist as landing/dist/
    participant Check as npm run check

    Dev->>Astro: npm install && npm run build
    Astro->>Astro: astro check (0 errores TS)
    Astro->>Dist: HTML/CSS/JS estáticos, ES en /, EN en /en/
    Dev->>Check: npm run check
    Check->>Dist: lee HTML, JSON, assets generados
    Check-->>Dev: PASS/FAIL por comprobación (Requisito 19.9)
```

`npm run build` y `npm run check` son pasos separados (Requisito 19.8): el build no debe fallar por una regla de contenido todavía no resuelta (por ejemplo, una Config_Release vacía es válida para compilar, pero el Verificador reporta su estado). El Verificador lee el HTML ya generado, no el código fuente de los componentes, para comprobar exactamente lo que un visitante recibiría.

## File/folder layout

```
landing/
├─ .nvmrc                      # "24.12.0"
├─ .gitignore                  # node_modules/, dist/, .astro/
├─ package.json                # engines.node >=24.12.0, engines.npm >=11.6.2
├─ package-lock.json
├─ astro.config.mjs
├─ tsconfig.json
├─ README.md
├─ src/
│  ├─ data/
│  │  ├─ release.json          # Config_Release
│  │  ├─ media.json             # Config_Medios
│  │  ├─ contact.json           # Config_Contacto
│  │  └─ negations.json         # Lista_Negaciones
│  ├─ i18n/
│  │  ├─ es.json
│  │  └─ en.json
│  ├─ layouts/
│  │  └─ Base.astro             # <html>, <head>, script anti-parpadeo, CSP, hreflang
│  ├─ components/
│  │  ├─ Header.astro
│  │  ├─ ThemeToggle.astro      # antes ThemeSelector.astro (D-L8): un solo botón que cicla
│  │  ├─ LangSwitch.astro
│  │  ├─ Hero.astro
│  │  ├─ RotatingPhrase.astro
│  │  ├─ ClaroScene.astro
│  │  ├─ ScreenshotSlot.astro   # solo bajo "Cómo funciona"; nunca en el héroe (D-L8)
│  │  ├─ PhoneFrame.astro       # (D-L9) marco CSS genérico que contiene una ranura
│  │  ├─ ArrivalRing.astro      # (D-L9) Glifo_NFC + Anillo_Llegada, SVG en línea decorativos
│  │  ├─ ClaroReprise.astro     # (D-L9) crestas + disco estático, cierre antes de "Descargar"
│  │  ├─ CrestSeparator.astro   # (D-L9) separador de crestas entre secciones textuales
│  │  ├─ VideoClip.astro        # (D-L9, solo si hay clip local) <video> con poster y controles
│  │  ├─ WhatIs.astro
│  │  ├─ HowItWorks.astro       # (D-L9) narrativa: pasos, línea de recorrido, teléfono fijo
│  │  ├─ Privacy.astro
│  │  ├─ DownloadCta.astro
│  │  └─ Footer.astro           # incluye la nav de anclas (salen del encabezado, D-L8)
│  ├─ pages/
│  │  ├─ index.astro            # ES, ruta /
│  │  └─ en/
│  │     └─ index.astro         # EN, ruta /en/
│  ├─ styles/
│  │  ├─ tokens.css             # variables de Tema dia/noche
│  │  └─ base.css               # reseteo, tipografía, layout, componentes
│  └─ lib/
│     ├─ types.ts               # tipos de release.json, media.json, contact.json, i18n
│     ├─ i18n.ts                 # helpers de lectura de diccionarios, validación de paridad
│     ├─ release.ts              # validación de Config_Release (URLs, sha256, tamaño)
│     ├─ theme.ts                 # resolveTheme(), discPosition(): funciones puras reutilizadas
│     │                            # por el script del cliente y por el Verificador (ver nota)
│     ├─ hero.ts                  # heroDiscPosition(), pxToViewBox(): puras (D-L8, ver Hero composition)
│     ├─ steps.ts                 # (D-L9) activeStep(), ringTrigger(): puras (ver How it works narrative)
│     ├─ how-steps.ts             # (D-L9) módulo de cliente de la narrativa (mismo patrón que claro-disc.ts)
│     └─ symbol.ts                # lectura/comparación de los SVG de branding/
├─ public/
│  ├─ fonts/                     # Figtree/Fraunces autoalojadas (ver sección Fuentes)
│  ├─ media/                      # capturas y foto reales (vacío en P0, Config_Medios en Pendiente)
│  └─ licenses/
│     ├─ OFL-Figtree.txt
│     └─ OFL-Fraunces.txt
└─ scripts/
   ├─ check.mjs                  # el Verificador (npm run check), Node puro, sin dependencias
   ├─ check-hero.mjs             # check-hero (D-L8): lo importa check.mjs; también `npm run check:hero`
   └─ check-how.mjs              # check-how (D-L9): lo importa check.mjs; también `npm run check:how`
```

Nota sobre `negations.json`: la Lista_Negaciones vive en `src/data/negations.json` (ruta de este diseño). El glosario de `requirements.md` dice `src/i18n/negations.json`; la ruta del diseño prevalece y el README la registrará.

Nota sobre `src/lib/theme.ts`: Astro compila `.ts` importado desde `.astro` a JavaScript del lado del cliente solo si un `<script>` lo importa; estas funciones puras también se re-implementan (o se importan directamente, ver "Testing strategy") desde `scripts/check.mjs` y desde una suite `node --test`, de modo que la misma lógica matemática (resolución de tema, posición del disco) tiene una sola fuente de verdad revisada por ambos consumidores.

`landing-design.md`, `escena-dia.svg`, `escena-noche.svg` y `referencia-escena.png` permanecen en `landing/` (no en `landing/src/` ni `landing/public/`) como documentos de referencia versionados (Requisito 18.2); nunca se copian a `public/` ni aparecen en `dist/` (Requisito 1.10). Los componentes leen la geometría de las crestas transcribiéndola a mano en `ClaroScene.astro` (ver sección "Escena del Claro"), no importando esos archivos.

## Dependencies

| Paquete | Tipo | Motivo |
|---|---|---|
| `astro` | runtime/dev | Framework estático; genera el sitio sin runtime de cliente propio. |
| `@astrojs/check` | dev | Ejecuta la comprobación de tipos de archivos `.astro` que exige el Requisito 19.7 (`astro check`, 0 errores). |
| `typescript` | dev | Paquete que `@astrojs/check` requiere como par; también tipa `src/lib/*.ts`. |

No se añade ningún otro paquete: nada de frameworks de UI (React/Vue/Svelte), nada de generador de QR, nada de libreria de contraste, nada de framework de CSS, nada de librería de testing de terceros para el Verificador (ver "Testing strategy" sobre `node --test`). Cada dependencia nueva que un agente proponga en P1 (por ejemplo `qrcode` para el QR de escritorio, documentado como P1 en requirements.md) deberá justificarse en el README con una línea, tal como exige el Requisito 1.3; este diseño no reserva esa justificación por adelantado porque no se construye en P0.

**Versión de Node y npm.** `landing/.nvmrc` fija `24.12.0` (la versión instalada en la máquina de desarrollo, confirmada en el entorno de este diseño) y `package.json` declara:

```json
{
  "engines": {
    "node": ">=24.12.0",
    "npm": ">=11.6.2"
  }
}
```

Astro 7.x exige `node >=22.23.4`; `24.12.0` lo satisface con margen, de modo que esta fijación no es arbitraria sino la versión real verificada en el entorno del propietario (Requisito 1.11, D-L6). `.nvmrc` contiene exactamente `24.12.0`; `engines.node` es `>=24.12.0`. npm 11.6.2 se documenta en el README y `packageManager: "npm@11.6.2"` es opcional. El README documenta ambos valores y la instrucción de Windows PowerShell `nvm use` (o la carga manual de esa versión) antes de `npm install`.

## astro.config.mjs

```js
// astro.config.mjs
import { defineConfig } from 'astro/config';

// `site` y `base` quedan sin definir en P0 (la URL pública sigue pendiente, D-L5).
// Documentado para cuando el propietario decida publicar en GitHub Pages:
//   site: 'https://<usuario>.github.io',
//   base: '/FUGA',
// Todas las rutas de recursos, enlaces internos y <link href> de fuentes en este
// proyecto se construyen con el helper `withBase()` (src/lib/base.ts, ver nota)
// para que activar `base` más adelante no exija tocar cada componente.
export default defineConfig({
  output: 'static',
  site: undefined,
  base: undefined,
  trailingSlash: 'always',
  build: {
    inlineStylesheets: 'never', // Requisito 16.3: nunca <style> ni style= generado por el framework
  },
  i18n: {
    defaultLocale: 'es',
    locales: ['es', 'en'],
    routing: {
      prefixDefaultLocale: false, // es en /, en en /en/ (Requisito 2.1)
    },
  },
});
```

**Nota sobre `withBase()`.** Astro expone `import.meta.env.BASE_URL` dentro de componentes `.astro`; este diseño centraliza su uso en `src/lib/base.ts` (`export function withBase(path: string): string`) para que todo `href`, `src` y `url()` interno pase por esa función en vez de escribir rutas que empiecen por `/` directamente. Esto satisface el Requisito 1.12 cuando `base` se active en P1/P2 sin requerir una reescritura de componentes; mientras `base` sea `undefined`, `withBase('/x')` devuelve `/x` sin cambios.

**`trailingSlash: 'always'`** se alinea con `i18n.routing` para que `/en/` sea la ruta canónica exigida por el Requisito 2.1 y evita una redirección 301 que Astro insertaría de otro modo (coherente con el Requisito 2.7: "sin redirección").

## Data Models

Todos los datos factuales variables viven en `src/data/*.json`, tipados con TypeScript y validados por el Verificador. Ningún componente contiene un literal de dato factual (URL, versión, nombre de contacto): todo se lee de estos archivos o de `src/i18n/*.json`.

```ts
// src/lib/types.ts

/** Config_Release — landing/src/data/release.json (Requisito 12) */
export interface ReleaseConfig {
  version: string;       // "" si no hay dato; ej. "1.0.0"
  fecha: string;         // "" o fecha ISO (YYYY-MM-DD)
  apkUrl: string;        // "" o URL https:// absoluta
  releaseUrl: string;    // "" o URL https:// absoluta; destino real del CTA (12.5)
  repoUrl: string;       // "" o URL https:// absoluta
  tamanoMB: number | null;  // null si no hay dato; > 0 si lo hay
  sha256: string;        // "" o 64 hex chars (0-9a-fA-F)
  minAndroid: string;    // fijo: "10 (API 29)"
  demoUrl: string;       // "" o URL https://
  devpostUrl: string;    // "" o URL https://
}

/** Config_Medios — landing/src/data/media.json (Requisito 10) */
export interface MediaSlot {
  id: string;                 // identificador único, ej. "hero-inicio", "paso-1"
  tipo: 'captura' | 'foto';
  alt: { es: string; en: string };
  dia: string;                 // "" o ruta relativa a public/media/
  noche: string;                // "" o ruta relativa a public/media/
}
export type MediaConfig = MediaSlot[];

/** Config_Contacto — landing/src/data/contact.json (Requisito 13.6) */
export interface ContactConfig {
  nombre: string;     // "" si no hay dato
  portafolio: string; // "" o URL https://
  github: string;     // "" o URL https://
  linkedin: string;   // "" o URL https://
  correo: string;     // "" o dirección de correo (sin mailto:)
}

/** Lista_Negaciones — landing/src/data/negations.json (Requisito 17.3) */
export interface NegationEntry {
  lang: 'es' | 'en';
  key: string;      // clave i18n o nombre de componente donde aparece
  phrase: string;   // frase exacta admitida, tal como aparece en el texto visible
}
export type NegationsConfig = NegationEntry[];

/** Diccionarios i18n: claves anidadas, hoja siempre string no vacía (Requisito 2.2-2.4) */
export type I18nDict = { [key: string]: string | I18nDict };
```

### Validación de los modelos

La validación ocurre en dos capas con la misma lógica compartida (`src/lib/release.ts`, `src/lib/i18n.ts`):

1. **En tiempo de compilación** (dentro de los componentes `.astro`, vía `astro check`/TypeScript): los tipos arriba garantizan que un componente no pueda leer un campo que no existe, pero TypeScript **no** valida el contenido en runtime (no puede saber si una cadena es una URL `https://` válida). Por eso cada componente que consume `ReleaseConfig` llama a una función pura (`parseReleaseConfig(raw: unknown): { value: ReleaseConfig; errors: string[] }`) que normaliza y marca campos inválidos como vacíos para la renderización (Requisito 12.6-12.7: "el Verificador falla, la Landing omite el dato inválido"). El componente nunca lanza una excepción por un dato de configuración malo: degrada.
2. **En el Verificador** (`scripts/check.mjs`), que vuelve a ejecutar la misma validación pura sobre el JSON fuente y sobre el HTML ya construido, y esta vez **sí** produce un código de salida distinto de 0 si algo es inválido, con el archivo y el campo exactos (Requisito 12.6, 12.7, 19.10).

Esta separación (degradar al construir, fallar al verificar) es deliberada: el Requisito 1.6 exige que una construcción fallida no deje un `dist/` presentado como válido, pero una Config_Release a medio rellenar (algunos campos vacíos, ninguno inválido) **sí** debe compilar — es el estado normal de P0 (Requisito 12.2). Solo un campo con un valor no vacío pero inválido es un error de verificación.

### Validación de `es.json` / `en.json`

`src/lib/i18n.ts` expone `diffKeys(a: I18nDict, b: I18nDict): string[]` (recorrido recursivo de claves) y `findEmpty(dict: I18nDict): string[]`. El Verificador reporta cada clave faltante con el archivo donde falta (Requisito 2.3) y cada valor vacío con su clave y archivo (Requisito 2.4).

## Theme system

### Tokens CSS (`src/styles/tokens.css`)

Los valores son los de `visual-design.md` 3.2 "Bosque", traducidos del vocabulario de roles de la app (`--primario`, `--sobre-primario`, etc.) al vocabulario de `landing-design.md` 5, que usa los mismos nombres de rol salvo que la app agrega `--contorno-campo` (no aplica a la landing, que no tiene campos de formulario en P0) y los nombres `--elevada`/`--cresta-lejana`/`--cresta-media` que son propios de la landing. Se verifica cada hex contra `visual-design.md` 3.2 fila por fila:

```css
/* src/styles/tokens.css */
:root,
:root[data-tema="dia"] {
  --fondo: #F2F6F3;
  --superficie: #E7EEE9;
  --elevada: #FFFFFF;
  --contorno: #BCCBC4;
  --texto: #11242A;
  --texto-suave: #4B615C;
  --primario: #2B6A53;
  --sobre-primario: #FFFFFF;
  --primario-suave: #CFE8DA;
  --sobre-primario-suave: #12372A;
  --intencion: #5A48A6;
  --intencion-contenedor: #E4DFF7;
  --error: #A63D2B;
  --cresta-lejana: 0.20;
  --cresta-media: 0.36;
  color-scheme: light;
}

:root[data-tema="noche"] {
  --fondo: #0E1B20;
  --superficie: #15262C;
  --elevada: #1D323A;
  --contorno: #2F4851;
  --texto: #E6EEEA;
  --texto-suave: #A3B5B1;
  --primario: #8ED1AA;
  --sobre-primario: #0B1A14;
  --primario-suave: #1F4A3B;
  --sobre-primario-suave: #CDEFDC;
  --intencion: #BBA9F0;
  --intencion-contenedor: #2E2750;
  --error: #F2A38F;
  --cresta-lejana: 0.14;
  --cresta-media: 0.26;
  color-scheme: dark;
}

html {
  background-color: var(--fondo);
  color: var(--texto);
  transition: background-color 600ms ease, color 600ms ease;
}

@media (prefers-reduced-motion: reduce) {
  html, * {
    transition-duration: 0ms !important;
    animation-duration: 0ms !important;
  }
}
```

Nota sobre opacidades de crestas: confirmadas contra `landing-design.md` sección 5 (`--cresta-lejana:.20; --cresta-media:.36` en día y `.14` / `.26` en noche), tal como aparecen arriba. La app usa 0,14/0,26 en ambos modos; ver conflicto C10 de `requirements.md`, resuelto a favor de `landing-design.md` porque son valores decorativos sin umbral WCAG.

### Script anti-parpadeo (`src/layouts/Base.astro`, `<head>`, antes del primer pintado)

```html
<script is:inline>
  (function () {
    try {
      var d = new Date();
      var h = d.getHours() + d.getMinutes() / 60;
      var saved = null;
      try { saved = localStorage.getItem('fuga-tema'); } catch (e) {}
      var isDay = h >= 6 && h < 18;
      var auto = isDay ? 'dia' : 'noche';
      var tema = (saved === 'dia' || saved === 'noche') ? saved : auto;
      var root = document.documentElement;
      root.setAttribute('data-tema', tema);
      root.setAttribute('data-modo', saved ? saved : 'auto');
      root.setAttribute('data-hora', String(Math.floor(h)));
    } catch (e) {
      // Degradación total: data-tema ausente = CSS por defecto = dia (Requisito 4.5, 4.14)
    }
  })();
</script>
```

Este bloque cumple el Requisito 4.1 (lee `localStorage`, calcula hora local, asigna `data-tema`/`data-modo`/`data-hora`) y el Requisito 4.5 (cualquier excepción de `localStorage` no detiene el cálculo del tema por hora, no persiste, no escribe en consola). El `try/catch` exterior cubre también un fallo inesperado de `Date` o `documentElement`, dejando el documento en el Tema `dia` por CSS (criterio WHILE del Requisito 4.14 para "JavaScript desactivado" se cumple porque sin JavaScript este bloque nunca corre y el CSS por defecto ya es `dia`).

**Cálculo del hash CSP en la compilación.** El Requisito 16.5 exige autorizar este script en `script-src` mediante su hash `sha256-...`, calculado en la compilación. Astro con `is:inline` conserva el script literal en el HTML de salida; `scripts/check.mjs` (y, antes, un pequeño paso de postbuild) calcula `sha256(base64(contenido-exacto-del-script))` leyendo el nodo `<script>` del HTML generado y compara contra el valor declarado en el `<meta http-equiv="Content-Security-Policy">` de esa misma página (Requisito 16.7). Para que el hash sea estable y calculable sin un paso de build adicional complejo, el script se extrae a una constante compartida en `src/layouts/Base.astro` (una sola fuente del texto exacto) y el CSP de esa página se genera a partir de `sha256(constante)` calculado una vez por Astro en tiempo de render (usando el módulo `node:crypto`, disponible sin dependencias nuevas) e inyectado en la plantilla del `<meta>`. El Verificador repite el cálculo de forma independiente sobre el HTML final como comprobación cruzada (no confía en que el build haya acertado).

### Atributos y comportamiento

- `data-tema`: `dia` | `noche` — controla los tokens CSS.
- `data-modo`: `auto` | `dia` | `noche` — refleja qué opción tiene el Selector_Tema marcada.
- `data-hora`: entero 0-23 — hora local en el momento del cálculo; lo usa `ClaroScene` para posicionar el disco sin recalcular `Date()` dos veces.
- `ThemeToggle.astro` (D-L8, sustituye al grupo de radios) renderiza **un único** `<button type="button">` de 48×48 px con un icono SVG en línea (trazo de 1,75 px, `currentColor`, sin emoji) por Modo_Tema: **auto** = círculo partido mitad sol/mitad luna (o un reloj simple), **día** = sol, **noche** = luna. Los tres iconos están en el HTML y CSS muestra solo el de `data-modo` vigente (sin JS el botón completo está oculto, Requisito 4.14). Cada pulsación cicla `auto → dia → noche → auto` (Requisito 4.7). Nombre accesible: `aria-label` generado desde i18n con el modo vigente y el siguiente ("Tema: Día. Cambiar tema"); el cambio se anuncia en un `role="status"` oculto visualmente. El estado no depende del icono ni del color: el nombre accesible lo dice en texto.
- Al pasar a "Día"/"Noche": `localStorage.setItem('fuga-tema', value)`, `root.setAttribute('data-tema', value)`, `root.setAttribute('data-modo', value)`. Al pasar a "Automático": `localStorage.removeItem('fuga-tema')`, se recalcula con la hora actual y `data-modo` pasa a `auto`.
- `<meta name="theme-color">` se actualiza en el mismo controlador leyendo `getComputedStyle(root).getPropertyValue('--fondo')` tras el cambio de atributo (Requisito 4.10).
- Todas las transiciones de tema pasan por la regla CSS `transition` ya declarada; `prefers-reduced-motion: reduce` las anula globalmente (Requisito 4.13, 14.11).

### `no-JS` fallback

Sin JavaScript: no se ejecuta el script anti-parpadeo → `data-tema` nunca se asigna → las reglas `:root` (sin atributo) aplican el Tema `dia` por CSS puro (Requisito 4.14). El Selector_Tema (`ThemeToggle`) no se muestra (ver arriba) y la frase rotatoria muestra una sola frase fija (ver `RotatingPhrase`).

## Claro scene component

### Geometría

`ClaroScene.astro` reproduce a mano, como marcado JSX/Astro (no como importación de archivo), las rutas de `escena-dia.svg`/`escena-noche.svg` **sin** el bloque `<metadata>` ni el manifiesto C2PA que ambos archivos contienen (confirmado al leerlos: cada uno incluye `xmlns:c2pa` y un `<metadata><c2pa:manifest>...` de varios KB en base64, que este diseño descarta por completo — Requisito 5.14). Las tres crestas usan las mismas curvas Bézier de los archivos de referencia (bases en y≈430, 525, 615 sobre un `viewBox` de 1440×720), y las estrellas de la variante noche se transcriben de las posiciones fijas que `escena-noche.svg` ya define (confirmadas por lectura: 40-50 círculos con `cx`/`cy`/`r`/`opacity` fijos), sin generarlas con `Math.random()` en cada carga (Requisito 5.5).

```html
<!-- ClaroScene.astro (estructura; un único <svg>, colores por variable CSS) -->
<svg
  viewBox="0 0 1440 720"
  preserveAspectRatio="xMidYMid slice"
  aria-hidden="true"
  focusable="false"
  class="claro-scene"
>
  <defs>
    <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="var(--fondo)" />
      <stop offset="1" stop-color="var(--sky-mix)" /> <!-- 55% fondo / 45% primario-suave, precalculado -->
    </linearGradient>
    <radialGradient id="glow" cx="var(--disc-x)" cy="var(--disc-y)" r="260" gradientUnits="userSpaceOnUse">
      <stop offset="0" stop-color="var(--intencion)" stop-opacity="0.35" />
      <stop offset="1" stop-color="var(--intencion)" stop-opacity="0" />
    </radialGradient>
  </defs>
  <rect width="1440" height="720" fill="url(#sky)" />

  <!-- estrellas: solo visibles con data-tema="noche" (regla CSS, no condicional de render) -->
  <g class="claro-stars">
    <circle cx="473" cy="71" r="1" />
    <!-- … 40–50 círculos con cx/cy/r/opacity fijos, transcritos de escena-noche.svg … -->
  </g>

  <circle cx="var(--disc-x)" cy="var(--disc-y)" r="260" fill="url(#glow)" />
  <circle cx="var(--disc-x)" cy="var(--disc-y)" r="30" fill="var(--intencion)" />

  <path d="M0,430 C180,385 300,335 480,352 C700,376 800,300 1000,312 C1200,322 1320,382 1440,362 L1440,720 L0,720 Z"
        fill="var(--primario)" fill-opacity="var(--cresta-lejana)" />
  <path d="M0,525 C200,475 380,440 560,470 C760,505 900,425 1100,435 C1260,442 1360,482 1440,470 L1440,720 L0,720 Z"
        fill="var(--primario)" fill-opacity="var(--cresta-media)" />
  <path d="M0,615 C220,585 420,562 640,592 C860,622 1040,572 1240,582 C1340,588 1400,602 1440,598 L1440,720 L0,720 Z"
        fill="var(--fondo)" />
</svg>
```

`--disc-x`/`--disc-y` y `--sky-mix` son propiedades CSS personalizadas asignadas por el script del cliente (ver abajo), nunca un atributo `style=""` en el HTML servido inicialmente, salvo la asignación dinámica hecha por el propio script desde el DOM (permitido por el Requisito 16.14, que distingue "atributos `style` en el HTML servido" de asignaciones hechas por script propio vía propiedades del DOM, p. ej. `el.style.setProperty(...)`).

### Matemática de la posición del disco

```ts
// src/lib/theme.ts — función pura, sin DOM, reutilizada por el cliente y por el Verificador

export interface DiscPosition { t: number; x: number; y: number; }

/**
 * Calcula t, x, y del disco de luz.
 * - width/height: dimensiones del viewBox (1440, 720).
 * - theme: 'dia' | 'noche' — el Tema EFECTIVO mostrado (puede no coincidir con el periodo horario real).
 * - hourFloat: hora local fraccionaria (0–23.999...).
 *
 * Periodo de "dia": [6, 18). Periodo de "noche": [18, 30) en aritmética que envuelve medianoche
 * (equivalente a [18,24) U [0,6)).
 */
export function discPosition(theme: 'dia' | 'noche', hourFloat: number, width = 1440, height = 720): DiscPosition {
  const periodStart = theme === 'dia' ? 6 : 18;
  // horas transcurridas desde el inicio del periodo DEL TEMA MOSTRADO, proyectando
  // la hora local real dentro de ese periodo (Requisito 5.9: "mismo desplazamiento
  // en horas desde el inicio del periodo de la hora local").
  let elapsed = hourFloat - periodStart;
  if (elapsed < 0) elapsed += 24;
  elapsed = elapsed % 12; // el periodo dura 12 h; envuelve si el tema mostrado coincide con el real
  const t = Math.min(Math.max(elapsed / 12, 0), 1);
  const x = width * (0.12 + 0.76 * t);
  const y = height * (0.5 - 0.34 * Math.sin(Math.PI * t));
  return { t, x, y };
}

/** Resuelve el Tema efectivo a partir del valor guardado y la hora local (Requisito 4.2-4.4). */
export function resolveTheme(saved: string | null, hourFloat: number): { theme: 'dia' | 'noche'; mode: 'auto' | 'dia' | 'noche' } {
  if (saved === 'dia' || saved === 'noche') return { theme: saved, mode: saved };
  const theme = hourFloat >= 6 && hourFloat < 18 ? 'dia' : 'noche';
  return { theme, mode: 'auto' };
}
```

**Caso del Requisito 5.9 (Tema elegido no coincide con el periodo real).** Ejemplo del propio requisito: Tema `dia` elegido a las 21:00. `periodStart = 6`; `elapsed = 21 - 6 = 15`; `15 % 12 = 3`; `t = 3/12 = 0.25`. Coincide con el ejemplo del requisito ("el desplazamiento es 3 h desde las 18:00... t = 0,25" — aquí el desplazamiento equivalente desde las 6:00 también da 3 h porque ambos periodos duran 12 h y la hora local cae simétricamente). Se verifica con una prueba unitaria explícita para ese ejemplo (ver Testing strategy, Propiedad 2 y su caso de ejemplo).

**Valor por defecto sin JavaScript o si falla antes de calcular (Requisito 5.10).** `ClaroScene.astro` fija por defecto `--disc-x`/`--disc-y` como valores CSS estáticos (no calculados) en `tokens.css`; solo un `<script>` que se ejecuta correctamente los sobrescribe. **Actualizado por D-L8:** el valor `t = 0.5` literal (720, 115.2) caería sobre el bloque de texto, así que los valores por defecto pasan a ser `--disc-x: 1080; --disc-y: 190` (escritorio) y, bajo `@media (max-width: 767px)`, `--disc-x: 800; --disc-y: 100` (ambos en unidades del `viewBox`; ver "Hero composition (D-L8)", "Posición del disco"). Es una desviación del texto literal del Requisito 5.10 que busca el mismo objetivo (disco visible y sin tocar texto sin JavaScript); queda **para confirmar por el propietario**.

**Nota sobre el boceto de arriba.** `cx="var(--disc-x)"` no es válido como atributo SVG; la implementación expresa la posición como propiedades CSS `cx`/`cy` del elemento (`.claro-disc { cx: var(--disc-x); cy: var(--disc-y); }`, soportadas por los navegadores actuales) y el script solo escribe `--disc-x`/`--disc-y`. En D-L8 el gradiente radial usa `gradientUnits="userSpaceOnUse"` con `cx`/`cy` también como propiedades CSS; el boceto no cambia por lo demás, salvo por el arco del símbolo (siguiente subsección).

### Arco del símbolo C alrededor del disco (D-L8)

Para que disco + arco evoquen el símbolo C a gran escala, la escena añade **un solo elemento** entre el resplandor y el disco:

```html
<circle class="claro-arc" r="64"
        fill="none" stroke="var(--primario)" stroke-opacity="0.40"
        stroke-width="2.5" stroke-linecap="round"
        stroke-dasharray="301.6 100.5" />
```

- Radio 64 unidades; el arco cubre 270° (`2π·64 = 402,1`; trazo visible 301,6, hueco 100,5). Centro = el del disco (`cx`/`cy` por CSS, igual que el disco). Estático: sin animación ni transición propia (se mueve con el disco solo cuando cambia el Tema, con la transición de 600 ms ya existente).
- **Orientación de la abertura:** la lee el implementador de `branding/fuga-symbol.svg` (hacia dónde abre la C) y la aplica con `transform="rotate(θ)"` sobre el centro; no se inventa un ángulo. El arco no es una copia del trazo del símbolo, solo su eco geométrico; no añade colores (`--primario` ya existe).
- Decorativo (`aria-hidden` heredado del SVG). Fondo bajo el arco para el contraste: `--primario` al 40 % sobre `--fondo` (entra en la matriz del Verificador, ver "Contraste del héroe").

### Tamaño y presupuesto

El SVG transcrito a mano (sin metadata, con 3 rutas, 2 círculos, un `<defs>` de 2 gradientes y hasta 50 círculos de estrellas con atributos cortos) se estima por debajo de 6 KB de marcado sin comprimir, dentro del presupuesto de 12 KB del Requisito 5.14. Se confirma en el Verificador contando bytes del nodo `<svg class="claro-scene">` extraído del HTML compilado.

### Transiciones

El cambio de Tema anima `--disc-x`/`--disc-y` con `transition: 600ms` declarado en la regla CSS del elemento `circle` (las propiedades personalizadas numéricas con `@property` registran el tipo `<length>` para que el navegador las anime; alternativa sin `@property`: animar mediante `requestAnimationFrame` interpolando manualmente durante 600 ms, usada si el soporte de `@property` no es uniforme en los navegadores objetivo). `prefers-reduced-motion: reduce` fuerza duración 0 y el disco salta directo a la posición final (Requisito 5.15).

## Symbol and favicon

- `src/components/Header.astro` y `Footer.astro` importan el símbolo como marcado SVG en línea, copiado **literalmente** de `branding/fuga-symbol.svg` (noche, dos tintas) y `branding/fuga-symbol-mono.svg` (día, una tinta reescrita a `var(--primario)` en vez de `#8ED1AA` fijo — la única tinta que la landing aplica fuera de los archivos de origen, tal como permite el Requisito 6.1).
- El Verificador compara el contenido de los SVG copiados en `src/components/` contra `branding/fuga-symbol.svg`/`fuga-symbol-mono.svg` byte a byte en su geometría (ruta `d=`), fallando si difieren (Requisito 6.10) — ver Property 7 abajo.
- **Contraste día.** `visual-design.md` ya calculó (sección 3.5) que `primario` Bosque claro (`#2B6A53`) sobre `#F2F6F3` da 5,41:1 (como texto/gráfico) y más de 3:1 incluso como componente — bien por encima del mínimo de 3:1 que exige el Requisito 6.6, de modo que el monocromo con `var(--primario)` en día es seguro.
- **Favicon (D-L2, cerrado).** `public/favicon.svg` tiene fondo sólido `#0E1B20` y nunca es transparente. Estructura:

  ```svg
  <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 96 96">
    <rect width="96" height="96" fill="#0E1B20"/>
    <g transform="translate(14.4 14.4) scale(0.7)">
      <!-- los tres <path> de branding/fuga-symbol.svg, con su `d` y sus colores (#BBA9F0, #8ED1AA) sin cambios -->
    </g>
  </svg>
  ```

  El `<rect>` rellena todo el cuadrado. El `<g transform>` escala el símbolo de 96 unidades a 0,7 (67,2 unidades, 70 % del lado) y lo centra con un margen de 14,4 unidades por lado; el área central del símbolo nunca supera el 70 % del lado. Los colores de dos tintas son los fijos del archivo de origen y no cambian con `data-tema`. El Verificador comprueba tres cosas: (a) existe un `<rect>` de fondo con `fill="#0E1B20"` que cubre el `viewBox`; (b) el atributo `d` de cada `<path>` del símbolo es idéntico al de `branding/fuga-symbol.svg`; (c) el factor de `scale` del `<g>` es menor o igual que 0,7 y el símbolo queda centrado. Falla si el favicon no tiene fondo o si el fondo es transparente.
- `fuga-mark-concept.png` nunca se referencia; no se crea wordmark gráfico (Requisito 6.9).

## Components and Interfaces

Cada componente lee solo de `src/i18n/*.json` y `src/data/*.json`; ningún texto literal en `.astro`.

### Base layout

`src/layouts/Base.astro` recibe `lang`, `title`, `description` y el contenido de la página. Emite `<html lang>`, el `<head>` (título, meta description, `theme-color`, favicon, precarga de hasta dos fuentes), el script anti-parpadeo en línea, el CSP con el hash de ese script, y `canonical`/`hreflang` solo si `site` está definido. Es la única fuente del texto exacto del script en línea.

### Componentes (props y responsabilidad)

Header, ThemeToggle, LangSwitch, Hero, RotatingPhrase, ClaroScene, ScreenshotSlot, WhatIs, HowItWorks, Privacy, DownloadCta y Footer se describen en la tabla siguiente. **`MobileMenu` se elimina (D-L8)**: el encabezado ya no tiene menú ni anclas. `ClaroScene` tiene su detalle en "Claro scene component" y la composición del héroe en "Hero composition (D-L8)".

| Componente | Props | Responsabilidad |
|---|---|---|
| `Header` | `lang: 'es'\|'en'`, `release: ReleaseConfig` | **D-L8:** exactamente tres controles: marca (símbolo + wordmark, enlace a la portada del idioma, nunca `href="#..."`) a la izquierda; `LangSwitch` y `ThemeToggle` a la derecha. Sin `<nav>`, sin anclas, sin menú, sin enlace a `repoUrl` (el repositorio pasa al pie, Requisito 7.10-7.11). Transparente sobre el héroe y con `color-mix(in srgb, var(--fondo) 90%, transparent)` al desplazarse (ver "Hero composition", Encabezado). |
| `ThemeToggle` | `lang` | Un único botón de 48×48 px con icono auto/día/noche que cicla (Requisito 4.7); oculto sin JS. Mismo archivo que cumple el papel del Selector_Tema del glosario. |
| `LangSwitch` | `lang`, `currentPath` | Un enlace de texto corto "EN" (en la página ES) o "ES" (en la página EN) de 48×48 px, con `lang` propio y `aria-label` completo del idioma de destino ("Read in English" / "Leer en español", Requisitos 2.6 y 14.10). |
| `Hero` | `lang`, `release: ReleaseConfig` | Orquesta, en este orden de DOM, `<h1>`, subtítulo, línea de plataforma y dispositivo, `DownloadCta` con su línea, `RotatingPhrase`; `ClaroScene` es el fondo absoluto. **Sin `ScreenshotSlot` y sin prop `media`** (Requisitos 8.14 y 10.17). Detalle en "Hero composition (D-L8)". |
| `RotatingPhrase` | `lang`, `theme-dependent list` (día/noche) | Etiqueta pequeña ("Una intención, con tus palabras"), frase en Fraunces con rotación de 4 s / 6 ciclos y fundido de 300 ms, botón compacto Pausar/Reanudar al lado, texto estático para lectores de pantalla, `aria-live="off"` (Requisito 8.7-8.13). Se ancla sobre las crestas y lleva el velo de legibilidad. |
| `ClaroScene` | — (lee `data-tema`/`data-hora` del DOM) | Ver sección dedicada; incluye el arco del símbolo C. |
| `ScreenshotSlot` | `slot: MediaSlot`, `frame: 'phone'\|'photo'` | Solo bajo "Cómo funciona". Dos `<img>` (día/noche) o, si la ranura está pendiente, una superficie tonal (ver "Ranuras de captura rediseñadas") con el texto "Captura real próximamente" (Requisito 10.6-10.13). |
| `WhatIs` | `lang` | Lee el cuerpo desde `es.json`/`en.json` (clave `whatIs.body`); en español es el texto literal aprobado (D-L4): "A veces abres una app por un momento y terminas lejos de lo que querías hacer. FUGA no te regaña ni te bloquea: te recuerda, con tus propias palabras, a qué querías volver." La frase "no te regaña ni te bloquea" se registra en `negations.json` (`lang: 'es'`, `key: 'whatIs.body'`) porque contiene "bloquea". La cita en Fraunces es opcional; si se incluye, es una intención de ejemplo en voz de la persona. Tabla_Fuentes referenciada por id (Requisito 9). |
| `HowItWorks` | `lang`, `media: MediaSlot[]` (4 slots) | **D-L9:** Narrativa_Pasos (Requisitos 10.1-10.5 y 21): 4 pasos con título corto, una frase, `PhoneFrame` en línea, Línea_Recorrido y un Marco_Telefono_Fijo. Detalle en "How it works narrative (D-L9)". El número del paso sigue siendo una nota de 13 px junto al título. Empieza con el mismo `--fondo` con el que termina el héroe. |
| `PhoneFrame` | `slot: MediaSlot`, `lang`, `variant: 'inline'\|'fijo'` | **D-L9:** marco CSS genérico (sin muesca, modelo ni marca, sin sombra) que envuelve un `ScreenshotSlot`. Reserva `aspect-ratio` 9/16 (la ranura `foto` se muestra 4/3 sin bisel dentro de la misma caja). |
| `ArrivalRing` | — | **D-L9:** Glifo_NFC y Anillo_Llegada (SVG en línea, `aria-hidden`), con el atributo de estado que dispara la transición de 900 ms. Solo se usa en el paso 3. |
| `ClaroReprise`, `CrestSeparator` | — | **D-L9:** motivos reducidos del Claro (Requisito 23). Sin JS, sin animación, sin degradados. |
| `VideoClip` | `clip: {src, poster, width, height}` | **D-L9, solo con clip local entregado:** `<video controls preload="none" poster>`, sin `autoplay` ni `loop` (Requisito 24.3). |
| `Privacy` | `lang` | Titular, 5 hechos, tabla de permisos (5 filas fijas), nota del permiso interno, verificación (Requisito 11). |
| `DownloadCta` | `lang`, `release: ReleaseConfig` | `<span>` "Próximamente" no interactivo o `<a>` habilitado según validación de `release` (Requisito 12.3-12.6). |
| `Footer` | `lang`, `contact: ContactConfig`, `release: ReleaseConfig` | **D-L8:** `<nav aria-label>` con las anclas "Cómo funciona", "Privacidad" y "Descargar" (Requisito 7.1), enlace al repositorio si `repoUrl` existe, símbolo+wordmark, frase de marca, "Hecha para Kiroween 2026", licencia condicional, contacto condicional, aviso de privacidad del sitio, fuentes+licencia (Requisito 13). |

### Verificador (interfaz)

`scripts/check.mjs` se ejecuta con `npm run check` después de `npm run build`. Contrato: lee `dist/` y los datos fuente, no escribe nada y no usa red; imprime PASS/FAIL/INFO por comprobación y termina con 0 o 1. La lista de comprobaciones está en la sección "Verificador (`npm run check`): comprobaciones".

### Orden de composición de la página y primer viewport

`src/pages/index.astro` (y su espejo `en/index.astro`) componen, en este orden de DOM = orden visual (Requisito 8.16, 7.12):

1. `<a>` "Saltar al contenido" (primer elemento enfocable; Requisito 7.2).
2. `Header` (fijo; transparente sobre el héroe mientras la página está arriba).
3. `<main id="contenido" tabindex="-1">`:
   - `Hero` (`<section id="hero">`) → `ClaroScene` como fondo absoluto; en el DOM: `<h1>`, subtítulo, línea de plataforma y dispositivo, `DownloadCta` con su línea, `RotatingPhrase`. **Sin `ScreenshotSlot`.**
   - `WhatIs` (`--fondo`, sin borde superior: continúa la cresta cercana del héroe).
   - `HowItWorks` (`id="como-funciona"`, 4 pasos con sus `ScreenshotSlot` fuera del primer viewport).
   - `Privacy` (`id="privacidad"`).
   - `DownloadCta` ampliado (`id="descargar"`, con huella SHA-256 si hay datos).
4. `Footer` (con la `nav` de anclas, Requisito 7.1).

La comprobación de que el contenido del héroe cabe en 360×800 y 1280×720 con el CTA visible es una revisión visual manual del propietario (Requisitos 8.16 y 20.10); el diseño fija tamaños (`clamp()`, rejilla de apilamiento de frases con altura de la más larga) para que esa revisión tenga alta probabilidad de pasar, pero no se automatiza con un navegador sin interfaz salvo la comprobación de ausencia de scroll horizontal del Requisito 19.13.

## Hero composition (D-L8)

Esta sección es la única fuente de verdad de la composición del héroe. Si otra sección de este documento la contradice, manda esta. Responde a la revisión del propietario: el héroe anterior no parecía una landing, sus elementos no se hablaban entre sí, había demasiado texto, la imagen inferior era pobre, el marcador de captura dominaba y el encabezado estaba sobrecargado.

### Decisiones de composición

1. **Una sola escena.** El héroe es el SVG `ClaroScene` a sangre como fondo absoluto; todo lo demás se superpone. No hay dos columnas, tarjetas, teléfono ni marcador de captura (Requisitos 8.14, 20.1, 20.7).
2. **Altura:** `min-height: clamp(560px, 100svh, 900px)`. Es un mínimo: si el contenido no cabe (fuente al 200 %), el héroe crece sin recortar (Requisito 5.12). El SVG ocupa `position:absolute; inset:0 0 -1px 0; width:100%; height:calc(100% + 1px)` para no dejar una línea de 1 px en el borde inferior.
3. **Reparto vertical.** El cielo ocupa la mitad superior. Las crestas suben hasta ~55–60 % de la altura medida desde abajo (la lejana alcanza y≈300–385 de 720; la media y≈435–505; la cercana y≈585–615). La geometría de las rutas no cambia (Requisito 5.4); solo cambian el tamaño de la escena y lo que se superpone.
4. **Continuidad con la sección siguiente.** La cresta cercana se rellena con `--fondo` y la sección siguiente empieza con `background: var(--fondo)`, sin borde, sin sombra y sin margen negativo. `.hero { background: var(--fondo) }` también, de modo que ningún redondeo de píxel deja una banda.
5. **Texto a la izquierda, luz a la derecha.** El bloque de texto ocupa las columnas 1–7 de 12 de la rejilla de 1120 px. El disco violeta vive a la derecha, en el cielo, y nunca bajo el texto (ver "Posición del disco").
6. **La escena habla con la marca.** El disco es el punto de luz del símbolo C y un arco fino de 270° a su alrededor (`ClaroScene`, "Arco del símbolo C") evoca la C a gran escala. En noche, el disco y el punto de luz del símbolo comparten `#BBA9F0` (Requisito 5.18).
7. **Menos texto.** El primer viewport contiene solo: h1, subtítulo (una oración, ≤140 caracteres), una línea de plataforma y dispositivo, CTA con una línea (≤60 caracteres), etiqueta de la frase, frase y botón de pausa (Requisito 20.4).
8. **Sin movimiento nuevo.** Solo existen el fundido de 300 ms de la frase y la transición de 600 ms del tema (colores y disco). Sin paralaje, sin estrellas animadas, sin video, sin `@keyframes`. Con `prefers-reduced-motion: reduce` todo dura 0 ms.

### Estructura y capas

```html
<section id="hero" class="hero" aria-labelledby="hero-title" data-hero>
  <ClaroScene />                         <!-- z-index 0; svg.claro-scene, aria-hidden -->
  <div class="hero__inner">              <!-- z-index 1; rejilla de 12 columnas, max-width 1120 -->
    <div class="hero__copy">             <!-- columnas 1–7 -->
      <h1 id="hero-title">…</h1>
      <p class="hero__sub">…</p>
      <p class="hero__meta hero-velo">
        <span>Para Android 10 o superior</span><span class="hero__sep" aria-hidden="true"></span><span>Probada en un Motorola Edge 60 Fusion</span>
      </p>
      <div class="hero__cta">
        <DownloadCta variant="hero" />   <!-- <span data-cta="soon"> + <p class="hero__cta-note hero-velo"> -->
      </div>
    </div>
    <div class="hero__phrase hero-velo"> <!-- columnas 8–12 en escritorio -->
      <RotatingPhrase />
    </div>
  </div>
</section>
```

- `z-index`: escena 0, `.hero__inner` 1, encabezado 10. El encabezado es hermano de `<main>` (fuera del héroe).
- Línea de plataforma: dos fragmentos de i18n (`hero.platform`, `hero.device`) en un solo párrafo. El separador es un punto de 4 px dibujado con CSS (`.hero__sep { display:inline-block; width:4px; height:4px; border-radius:50%; background:currentColor; margin:0 .75em; vertical-align:middle }`), no un carácter "·". En <768 px el segundo fragmento pasa a `display:block` y el punto se oculta, así que a 360 px son dos líneas cortas (Requisito 8.4: dos líneas como máximo, 13 px como mínimo).
- Textos propuestos (viven en `es.json` y `en.json`; el inglés queda pendiente de revisión, D-L3): subtítulo ES "FUGA te invita a volver a una intención tuya, sin bloquear nada." (60 caracteres); línea del CTA ES "Aún no hay un APK publicado." (28); etiqueta de la frase ES "Una intención, con tus palabras", EN "An intention, in your own words". Los textos definitivos los fija el propietario en la revisión visual.

### Dimensiones y tipografía

| Elemento | Regla |
|---|---|
| h1 | Figtree 600, `font-size: clamp(2.75rem, 9vw, 6rem)`, `line-height: 1.02`, `letter-spacing: -0.02em`, `max-width: 12ch`, `text-wrap: balance`, color `--texto`. "Vuelve a lo que querías hacer." cae en 3 líneas ("Vuelve a lo / que querías / hacer."). |
| Subtítulo | Figtree 400, 18/28 px, `max-width: 34ch`, color `--texto`, margen superior 24 px. |
| Línea de plataforma | Figtree 400, 13 px mínimo (`0.8125rem`), `--texto-suave`, con velo. Margen superior 16 px. |
| CTA | Píldora de 56 px (`min-height`), `padding: 0 24px`, fondo `--primario-suave`, texto `--sobre-primario-suave`, opacidad 38 % solo en el `<span>` (Requisito 12.3). Margen superior 24 px. Sin `--primario` de relleno (Requisito 3.11). Con la Release publicada pasa a `<a class="btn-primary">` con relleno `--primario`. |
| Línea del CTA | Figtree 400, 13–15 px, `--texto-suave`, opacidad 100 %, con velo, 8 px bajo la píldora. |
| Etiqueta de la frase | Figtree 400, 13 px, `--texto-suave`, sentence case. |
| Frase | Fraunces 400, `clamp(1.5rem, 3vw, 2.25rem)`, `line-height: 1.25`, color `--intencion`. |
| Botón de pausa | Área táctil de 48×48 px; icono de 24 px (pausa / reproducir) en trazo `--texto`; `aria-label` cambia entre "Pausar frases" y "Reanudar frases". Va a la derecha de la frase, alineado a su primera línea. |

**Velo de legibilidad (`.hero-velo`).** Todo texto en `--texto-suave` o `--intencion` del héroe lleva este fondo y ninguno más: `background: color-mix(in srgb, var(--fondo) 70%, transparent); border-radius: 12px; padding: 8px 12px; margin-inline: -12px;`. Sin degradado, sin sombra, sin desenfoque. Sobre el cielo es casi invisible (mismo color que el fondo); sobre las crestas aplana el fondo lo justo para pasar contraste. Justificación numérica en "Contraste del héroe". El h1 y el subtítulo (`--texto`) no lo necesitan.

### Layout por ancho

**≥768 px (escritorio y tableta).**

- `.hero__inner { display:grid; grid-template-columns: repeat(12, 1fr); column-gap: 24px; max-width: 1120px; margin-inline: auto; padding: 128px 32px 0; min-height: inherit; grid-template-rows: auto 1fr; }`.
- `.hero__copy { grid-column: 1 / 8; grid-row: 1 }`.
- `.hero__phrase { grid-column: 8 / 13; grid-row: 2; align-self: end; margin-bottom: clamp(160px, 28vh, 260px); }`. A 720 px de alto, el borde inferior de la frase queda en y≈519 (72 %), sobre la cresta media; en 900 px, en y≈648 (72 %). Es la alineación pedida "a la base de la cresta media".
- El bloque de texto empieza a 128 px (72 px de encabezado + 56 px de aire).

**<768 px (móvil).**

- `.hero__inner { display:flex; flex-direction:column; padding: 176px 20px 96px; min-height: inherit; }`. Los 176 px superiores reservan la zona del disco (ver abajo) para que el disco no toque el h1.
- `.hero__phrase { margin-top: auto; padding-top: 40px; }`: queda en la mitad inferior, sobre las crestas, y 96 px sobre el borde inferior para no caer sobre la cresta cercana.
- `hero__copy` ocupa el ancho completo.

### Posición del disco (`src/lib/hero.ts`)

`discPosition()` (Property 2) sigue calculando `t` a partir del tema y la hora. El héroe necesita además mantener el disco lejos del texto, así que añade una función pura que mapea `t` a píxeles de la caja del héroe y los convierte a unidades del `viewBox`:

```ts
// src/lib/hero.ts — puras, sin DOM
import { discPosition } from './theme';

export type HeroLayout = 'desktop' | 'mobile';

/** Convierte píxeles de la caja del héroe a unidades del viewBox 1440×720 con preserveAspectRatio="xMidYMid slice". */
export function pxToViewBox(x: number, y: number, vw: number, vh: number) {
  const s = Math.max(vw / 1440, vh / 720);
  const ox = (vw - 1440 * s) / 2;
  const oy = (vh - 720 * s) / 2;
  return { x: (x - ox) / s, y: (y - oy) / s };
}

export function heroDiscPosition(
  theme: 'dia' | 'noche', hourFloat: number, vw: number, vh: number, layout: HeroLayout,
) {
  const { t } = discPosition(theme, hourFloat);
  const k = Math.sin(Math.PI * t);
  const px = layout === 'desktop'
    ? { x: vw * (0.66 + 0.24 * t), y: vh * (0.44 - 0.28 * k) }   // derecha del cielo: 66–90 % de ancho, 16–44 % de alto
    : { x: vw * (0.50 + 0.28 * t), y: 136 - 40 * k };           // arriba a la derecha: y de 96 a 136 px (px CSS, no %)
  return { t, px, vb: pxToViewBox(px.x, px.y, vw, vh) };
}
```

- **Escritorio.** El borde izquierdo del disco queda siempre a la derecha de la columna de texto: a 1280 px, `x ≥ 0.66·1280 = 845`; la columna 1–7 termina en x≈733; el núcleo (radio 30 unidades) llega a x≈807 en el peor caso. El arco de 64 unidades puede rozar el extremo de la última línea del h1 en el extremo `t=0`; es decorativo y entra en la matriz de contraste. En `y`, el disco queda entre el 16 % y el 44 % de la altura, siempre por encima de la frase (tope superior de la frase ≈57 % a 720 px de alto).
- **Móvil.** El disco queda arriba a la derecha dentro de la franja reservada: `y` de 96 a 136 px CSS (el núcleo termina como máximo en y≈169 px, y el h1 empieza en 176 px) y por debajo de los controles del encabezado (que terminan en y=60 px; el borde superior del núcleo es ≥63 px). Con `y` en px y no en porcentaje, la franja no se desplaza si el héroe crece por la fuente grande.
- **Disposición:** `layout = matchMedia('(min-width: 768px)').matches ? 'desktop' : 'mobile'`. El script escribe `--disc-x` y `--disc-y` (unidades del `viewBox`) al cargar, al cambiar de Tema y al redimensionar (`ResizeObserver` sobre `#hero`, sin `requestAnimationFrame` continuo). La transición de 600 ms solo anima el cambio de Tema; un redimensionado coloca el disco sin transición.
- **Hora real y Tema elegido.** El criterio del Requisito 5.9 se conserva: `t` sale de `discPosition()`.
- **Sin JavaScript.** Valores CSS por defecto, ver "Claro scene component → Valor por defecto" (escritorio `1080, 190`; móvil `800, 100`, que equivalen a `x≈1000, y≈190` px a 1280×720 y `x≈269, y≈111` px a 360×800).

### Encabezado

- Tres controles, de izquierda a derecha: marca (símbolo de 32 px + wordmark "FUGA" en Figtree 600 de 20 px, un solo enlace de ≥48 px de alto a la portada del idioma), `LangSwitch` y `ThemeToggle`. Nada más: sin anclas, sin menú, sin botón de repositorio.
- `LangSwitch`: texto "EN" o "ES" en Figtree 600 de 15 px, caja de 48×48 px, `lang` del idioma de destino y `aria-label` completo ("Read in English", "Leer en español"). Sin bandera.
- `ThemeToggle`: ver "Theme system".
- Altura 72 px; separación entre controles ≥8 px; a 320 px caben marca (≈140 px) + 48 + 48 + márgenes de 20 px sin desbordar.
- **Fondo.** Por defecto `color-mix(in srgb, var(--fondo) 90%, transparent)` (así queda sin JavaScript y al desplazarse). Un `IntersectionObserver` sobre un centinela de 1 px al inicio del héroe pone `data-over-hero="true"` en el encabezado mientras la página está arriba, y CSS lo vuelve `transparent` (sin transición). Sin `backdrop-filter`. Sobre el cielo, el texto `--texto` del encabezado cumple ≥4,5:1 (matriz de contraste, fondos B1–B3 y B8).
- Las anclas (`#como-funciona`, `#privacidad`, `#descargar`) viven en la `nav` del pie (Requisito 7.1). Los destinos llevan `scroll-margin-top: calc(72px + 16px)`.

### Frase rotatoria

- **Pila sin salto:** las cinco frases ocupan la misma celda de una rejilla (`display:grid` en el contenedor; cada frase con `grid-area: 1 / 1`). La celda mide lo que mide la frase más larga, así que el cambio de frase y la carga de la fuente no mueven nada (CLS 0, Requisito 8.13). La frase activa tiene `opacity:1`; las demás `opacity:0; visibility:hidden`. El fundido es `transition: opacity 300ms ease` (sin `@keyframes`).
- Cinco frases del Tema vigente (Requisito 8.7). Las cinco se enumeran también en una lista `sr-only` estática y el contenedor visual lleva `aria-hidden="true"`; `aria-live="off"`.
- 6 cambios cada 4 s y se queda en la última (Requisito 8.8). Con `prefers-reduced-motion` o sin JavaScript: solo la primera frase, sin botón de pausa (Requisito 8.10-8.11).
- Posición: a la derecha en escritorio (columnas 8–12), sobre la cresta media; en móvil, en el ancho completo de la mitad inferior. Siempre con velo.

### Esquema 1280×720 (escritorio)

```
x:  0        80                              ~733  ~845          1152 1280
    ┌─────────────────────────────────────────────────────────────────┐ y=0
    │ ◐ FUGA                                              EN   (☼)    │ header 72 px, transparente
    │                                                                 │
    │  Vuelve a lo                                    ╭──╮            │ y=128
    │  que querías                                  ( ◉   ) disco 16–44 %
    │  hacer.                      h1 96 px          ╰──╯  + arco C   │
    │                                                                 │ cielo (mitad superior)
    │  FUGA te invita a volver a una intención                        │ subtítulo 18/28
    │  tuya, sin bloquear nada.                                       │
    │  Para Android 10 o superior • Probada en un Motorola…           │ meta 13 px (velo)
    │  ( Próximamente )  Aún no hay un APK publicado.                 │ y≈600–645
    │ ▁▂▃▂▁▁▂▃▃▂ cresta lejana (≈42–53 %) ▁▂▃▂▂▁▁▂▃▂▁▁▂▃▂▁            │
    │                                       Una intención, con tus    │ etiqueta (velo)
    │ ▃▄▅▄▃▃▄▅▅▄▃ cresta media (≈60–70 %)   palabras                  │ base de la frase
    │                                       «Caminar»            ⏸    │ ≈ y 519 (72 %)
    │ ▆▇▇▆▆▇▇▆ cresta cercana, relleno --fondo ▆▇▇▆▆▇▇▆               │ y≈585–615
    └─────────────────────────────────────────────────────────────────┘ y=720
      ← la siguiente sección empieza con el mismo --fondo, sin corte →
```

### Esquema 360×800 (móvil)

```
┌────────────────────────────┐ y=0
│ ◐ FUGA            EN  (☼)  │ header 72 px (controles hasta y=60)
│                       ╭─╮  │ y 96–136: disco + arco C
│                      ( ◉ ) │ x 50–78 % del ancho
│                       ╰─╯  │
│ (176 px reservados)        │
│ Vuelve a lo                │ y=176  h1 44 px, 3 líneas
│ que querías                │
│ hacer.                     │
│ FUGA te invita a volver a  │ subtítulo (≈4 líneas)
│ una intención tuya, sin    │
│ bloquear nada.             │
│ Para Android 10 o superior │ meta (velo), 2 líneas
│ Probada en un Motorola…    │
│ ( Próximamente )           │ CTA 56 px
│ Aún no hay un APK publicado│
│ ▁▂▃▂▁ cresta lejana ▁▂▃▂▁  │ (el texto de arriba pasa por encima)
│                            │
│ Una intención, con tus     │ ← margin-top:auto (mitad inferior)
│ palabras                   │
│ «Estudiar»            ⏸    │ frase Fraunces, velo
│ ▃▄▅▄▃ cresta media ▃▄▅▄▃   │
│ ▆▇▆ cresta cercana --fondo │ ← 96 px de margen inferior
└────────────────────────────┘ ≥ y=800 (el héroe crece si el contenido no cabe)
```

En 360×800 el contenido suma ≈ 176 + 135 (h1) + 112 (subtítulo) + 36 (meta) + 56 + 24 (CTA y línea) ≈ 600 px antes de la frase; el CTA queda por encima de y≈600, dentro del primer viewport (Requisito 8.5). La suma es una estimación de diseño; la comprobación real es la revisión visual del propietario.

### Contraste del héroe

Los fondos posibles bajo texto, con los tokens existentes (sin colores nuevos). `mezcla` = mezcla lineal sRGB como en `landing-design.md`.

| Id | Fondo | Cómo se calcula |
|---|---|---|
| B1 | `--fondo` | token |
| B2 | cielo | 55 % `--fondo` + 45 % `--primario-suave` |
| B3 | resplandor máximo sobre el cielo | `--intencion` al 35 % sobre B2 |
| B3b | resplandor máximo sobre `--fondo` | `--intencion` al 35 % sobre B1 |
| B4 | cresta lejana | `--primario` con `--cresta-lejana` sobre B1 |
| B5 | cresta media | `--primario` con `--cresta-media` sobre B1 |
| B6 | media sobre lejana (solapamiento real) | B5 aplicado sobre B4 |
| B7 | resplandor sobre B6 (caso de estrés) | `--intencion` al 35 % sobre B6 |
| B8 | arco del símbolo C | `--primario` al 40 % sobre B1 |

Reglas de uso (el Verificador las calcula y las exige):

- **Sin velo:** `--texto` (h1, subtítulo, encabezado) sobre B1, B2, B3, B3b, B4, B5, B6 y B8 en los dos Temas, ≥4,5:1. Mínimos calculados: día 6,94 (B6) y noche 5,83 (B3). B7 queda **excluido** a propósito: `--texto` sobre B7 da 4,75 en día y 3,84 en noche, así que el diseño garantiza por geometría que el resplandor no llega a la cresta media bajo texto sin velo (en móvil el resplandor, de 260 unidades ≈ 289 px de radio con el disco a y≤136 px, termina en y≈425 px, por encima de la cresta media, cuyo borde superior está en y≥480 px).
- **Con velo (70 % `--fondo`):** `--texto-suave` y `--intencion` sobre B1–B8 en los dos Temas, ≥4,5:1. Mínimos calculados: `--texto-suave` día 4,53 (B7) y noche 5,73; `--intencion` día 4,93 (B7) y noche 5,87.
- **Sin velo estos pares fallan**, y por eso el velo es obligatorio: `--texto-suave` sobre B5 3,57 (día) y 4,47 (noche); sobre B6 2,87 y 3,39; sobre B3 3,30 y 3,21. `--intencion` sobre B5 3,87 (día); sobre B6 3,12 y 3,48; sobre B3 3,58 y 3,29.
- **Ajuste si el Verificador falla** tras un cambio de tokens o de opacidades: (1) subir el velo de 70 % a 80 % (con 80 %, `--texto-suave` sobre B6 pasa a 5,32 en día); (2) bajar `stop-opacity` del resplandor de 0,35 a 0,22; (3) mover la frase o el bloque fuera de la zona del problema. No se añaden colores.
- El núcleo del disco (radio 30 unidades) no se solapa con texto a ninguna hora: se garantiza por la geometría de `heroDiscPosition` (Property 9) y se revisa a ojo con las horas 6, 12, 17, 18 y 0 (Requisito 5.17).

### Ranuras de captura rediseñadas (fuera del héroe)

Las ranuras de "Cómo funciona" siguen en `media.json` y se mantienen, pero el marcador deja de ser una caja punteada:

- Superficie tonal: `background: var(--superficie); border-radius: 20px; padding: 20px; display:grid; place-content:center; justify-items:center; gap:12px;` con `aspect-ratio` fija (9/16 para `captura`, 4/3 para `foto`) para CLS 0. Sin borde, sin borde discontinuo, sin sombra.
- Contenido: un glifo de crestas de 64 px (tres ondas, relleno `--primario` al 40 %, decorativo), el texto "Captura real próximamente" (EN "Real screenshot coming soon") en `--texto-suave` 15 px y, debajo, el contenido esperado en 13 px. No simula barras, botones ni listas.
- Con una o dos rutas definidas se comporta como en el Requisito 10.10-10.11.
- **Desviación a confirmar (Requisitos 10.7 y 10.8):** esos criterios piden el texto "Captura pendiente" y un borde discontinuo. Este diseño los sustituye por la superficie tonal y el texto "Captura real próximamente" porque el borde discontinuo es justo lo que el propietario rechazó. El Requisito 20.8 solo prohíbe el borde discontinuo en el héroe; `check-hero` lo prohíbe en todo el sitio. El propietario debe confirmar el cambio de texto y de estilo, y se actualizará `requirements.md` en consecuencia.

### Verificador `check-hero`

`scripts/check-hero.mjs` exporta `checkHero(distDir)`; `check.mjs` lo ejecuta y también existe `npm run check:hero`. Lee el HTML y el CSS compilados. Falla (con archivo y selector) si:

| # | Comprobación | Requisito |
|---|---|---|
| H1 | Aparece `dashed` en cualquier CSS de `dist/` | 20.8, 20.7 |
| H2 | `<section id="hero">` contiene `data-slot`, `.screenshot-slot`, `.phone-frame`, `<img>`, `<picture>`, `<video>`, `<canvas>` o `<iframe>` (solo se admite el `<svg class="claro-scene">`) | 8.14, 10.17, 20.7-20.8 |
| H3 | Existe `@keyframes` o una propiedad `animation` en el CSS; o un `transition` con duración distinta de 0, 300 ms o 600 ms. **Ampliado por D-L9:** se admite además 900 ms únicamente en reglas cuyo selector contiene `.anillo-llegada` (el retardo, segundo valor de tiempo de `transition`, no cuenta como duración; ver K5) | 20.7-20.8, 5.16, 22.7 |
| H4 | Con el CTA en "Próximamente": hay un elemento con clase `btn-primary` en el documento, el CTA no es un `<span data-cta="soon">` sin `href`/`tabindex`/`role`, o la regla `.cta-soon` usa `var(--primario)` como fondo. Con el CTA habilitado: no hay exactamente un `.btn-primary` | 3.11, 8.6, 12.3 |
| H5 | `<header>` contiene `<nav>`, algún `href` que empiece por `#`, `aria-controls`, `aria-expanded`, o no tiene exactamente tres controles enfocables (marca, idioma, tema) | 7.1, 7.5 |
| H6 | Queda cualquier resto de `MobileMenu` (`id="mobile-menu"`, `data-mobile-menu`) | 7.5 |
| H7 | El orden en el DOM del héroe no es h1 → `.hero__sub` → `.hero__meta` → `.hero__cta` → `.hero__phrase`, o no hay exactamente un `<h1>` | 8.16, 14.8 |
| H8 | `svg.claro-scene` no es hijo directo del héroe o carece de `aria-hidden="true"` | 5.1, 5.13 |
| H9 | La matriz de contraste de "Contraste del héroe" no cumple 4,5:1 (texto) en alguno de los dos Temas | 5.17 |
| H10 | Un texto con `--texto-suave` o `--intencion` dentro del héroe no tiene la clase `hero-velo` (en el elemento o en un ancestro dentro del héroe) | 5.17 |

H9 reutiliza la rutina de contraste de la comprobación #10 y añade las mezclas B2–B8. El detalle de qué es PASS/FAIL/INFO sigue el formato del Verificador general.

### Desviaciones a confirmar por el propietario

| # | Desviación | Requisito afectado |
|---|---|---|
| 1 | El disco se mapea en la caja del héroe (banda derecha en escritorio, franja superior en móvil) y no con la fórmula de `x` del `viewBox`; `t` y la hora no cambian. `y` también cambia de rango (16–44 % en escritorio) | 5.7 |
| 2 | Posición por defecto sin JavaScript: `1080,190` (escritorio) y `800,100` (móvil) en lugar de `720,115.2` | 5.10 |
| 3 | El encabezado es transparente solo mientras la página está arriba; al desplazarse y sin JavaScript usa `--fondo` al 90 % | 7.3 |
| 4 | Ranuras pendientes: superficie tonal y texto "Captura real próximamente" en lugar de "Captura pendiente" con borde discontinuo | 10.7, 10.8 |
| 5 | La escena añade un arco (`<circle>` de trazo) y el héroe añade un velo de legibilidad al 70 % de `--fondo` sobre los textos en `--texto-suave` e `--intencion` | 5.3 (contenido de la escena) |
| 6 | El enlace al repositorio pasa del encabezado al pie | 7.10 |

## How it works narrative (D-L9)

Esta sección es la fuente de verdad de "Cómo funciona" en P1 y sustituye al apilado simple de P0 en anchos de 960 px o más. Requisitos: 21, 22, 10.18 y 19.20. No se escribe código en este documento; los nombres de clases y atributos son contrato para las tareas 17.x.

### Principios

- **Mejora progresiva.** El HTML sin JavaScript ya es la versión completa: cuatro pasos apilados, cada uno con su teléfono en línea. El script solo añade el teléfono fijo, el Paso_Activo y el anillo.
- **Un solo mecanismo de movimiento por elemento:** fundido de 300 ms (teléfono) y transición de 900 ms (anillo). Nada se mueve con el desplazamiento: el scroll no se intercepta ni se anima.
- **Nada inventado.** Mientras no haya capturas, el teléfono muestra la superficie tonal "Captura real próximamente" con el contenido esperado del paso en texto. El cambio de pantalla se nota por ese texto; cuando lleguen las capturas, por la imagen.

### Estructura del DOM (contrato)

```
<section id="como-funciona" class="narrativa" aria-labelledby="…-titulo" data-viva?>   ← data-viva lo escribe el script
  <div class="contenedor">
    <h2>Cómo funciona</h2>
    <div class="narrativa__cuerpo">
      <ol class="pasos">                                   ← columna izquierda
        <span class="recorrido" aria-hidden="true"></span>  ← línea de 2 px
        <li class="paso" data-paso="1" [data-activo="true"] [aria-current="step"]>
          <span class="paso__nodo" aria-hidden="true"></span>
          <span class="sr-only">Paso 1 de 4</span>          ← clave i18n, EN "Step 1 of 4"
          <span class="paso__n" aria-hidden="true">1</span>
          <h3>…</h3><p>frase ≤160</p> [<p class="suave">detalle</p>]
          <div class="paso__captura"> PhoneFrame(variant="inline") → ScreenshotSlot </div>
        </li>
        … pasos 2 a 4 (el 3 incluye ArrivalRing en su copia en línea y la aclaración NFC)
      </ol>
      <div class="telefono-fijo">   ← columna derecha, un único elemento en el documento; sin aria-hidden: la copia que no se ve usa display:none, así solo una copia llega al lector de pantalla
        <div class="telefono-fijo__marco">                  ← PhoneFrame(variant="fijo")
          <div class="telefono-fijo__capa" data-paso="1" [data-activo="true"]> ScreenshotSlot </div>
          … capas 2 a 4 (la 3 incluye ArrivalRing)
        </div>
      </div>
    </div>
  </div>
</section>
```

El anillo se dispara con `data-anillo="asentado"` sobre `.narrativa` (un atributo, dos copias del glifo, ambas dentro de `.anillo-llegada`).

### Disposición por ancho (todo en `base.css`, sin `style=`)

| Condición | Pasos | Teléfono |
|---|---|---|
| `< 960 px` (con o sin JS) o sin JS a cualquier ancho | `<ol>` apilado; el paso es una columna: nodo, texto, `.paso__captura` en línea (`max-width: 280px`) | `.telefono-fijo { display: none }` |
| `≥ 960 px` con `.narrativa[data-viva]` | `.narrativa__cuerpo { display: grid; grid-template-columns: minmax(0,1fr) minmax(0,26rem); column-gap: clamp(48px, 6vw, 96px) }`; cada `.paso { min-height: 75svh; justify-content: center }` (rango admitido 70 a 80svh; respaldo `vh`) | `.telefono-fijo { display: block; position: sticky; align-self: start; top: max(80px, calc((100svh - var(--tel-alto)) / 2)) }` con `--tel-alto: min(78svh, 640px)` y `.paso__captura { display: none }` |

- **Sticky correcto.** Ningún ancestro entre `.telefono-fijo` y `<main>` usa `overflow: hidden|auto|scroll` (se admite `overflow-x: clip`). `check-how` K6 lo comprueba en el CSS.
- **Altura reservada.** El marco fija `aspect-ratio: 9/16` y `height: var(--tel-alto)`; la ranura `foto` del paso 3 (4/3, sin bisel) se centra dentro de esa misma caja, de modo que no hay saltos de diseño.
- **Capas.** Las cuatro `.telefono-fijo__capa` ocupan la misma celda de rejilla (`grid-area: 1 / 1`). Estado base `opacity: 0; visibility: hidden; transition: opacity 300ms var(--suave), visibility 0ms linear 300ms`. Con `data-activo="true"`: `opacity: 1; visibility: visible; transition: opacity 300ms var(--suave), visibility 0ms linear 0ms`. Así la capa saliente se desvanece y luego se oculta, y la entrante aparece de inmediato en opacidad creciente: fundido cruzado de 300 ms. `--suave` es la curva de desaceleración de `tokens.css` (si no existe, `cubic-bezier(0.2, 0, 0, 1)`).
- **Texto activo.** `.narrativa[data-viva] .paso { color: var(--texto-suave) }` y `.paso[data-activo="true"] { color: var(--texto) }`, solo desde 960 px. Por debajo, todos los pasos van en `--texto` (no hay estado activo visible). Ambos colores superan 4,5:1 sobre `--fondo` (K9).
- **Línea de recorrido.** `.pasos { position: relative; padding-inline-start: 48px }`; `.recorrido` es un `<span>` absoluto de 2 px en `--contorno`; `.paso__nodo` es un círculo de 14 px con borde de 2 px en `--contorno` y fondo `--fondo`; con `[data-activo="true"]` desde 960 px el nodo se rellena con `--primario` (borde `--primario`). El nodo no transporta el estado por sí solo: `aria-current="step"`, el texto en `--texto` y "Paso N de 4" lo repiten.
- **Marco.** `PhoneFrame` usa `background: var(--elevada)`, radio 36 px, relleno de 10 px y pantalla interior con radio 28 px. Sin muesca, sin cámara, sin botones, sin sombra, sin borde discontinuo. Tipo `foto`: sin marco (ver arriba).
- **Cabecera fija.** `top` del teléfono deja 80 px mínimos; las anclas siguen usando `scroll-margin-top` (Requisito 7.4).

### Cálculo del paso activo (`src/lib/steps.ts`, puro)

```ts
export interface Box { top: number; bottom: number }   // coordenadas de viewport; top inclusivo, bottom exclusivo

// 1..n. Antes de la primera caja → 1. Después de la última → n. Dentro de la caja i → i.
// En un hueco entre cajas → previous (se conserva el paso activo).
export function activeStep(boxes: Box[], center: number, previous: number): number

// Dispara el anillo una sola vez: play = !played && active === 3.
export function ringTrigger(played: boolean, active: number): { play: boolean; played: boolean }
```

Ejemplos (cajas contiguas de 600 px desde 0): `center = 650` → 2; `center = 600` → 2 (límite superior inclusivo); `center = 599.9` → 1; `center = -10` → 1; `center = 2500` → 4. Con un hueco de 40 px entre las cajas 1 y 2 (`[0,600)` y `[640,1240)`): `center = 620`, `previous = 1` → 1; `previous = 2` → 2. `ringTrigger(false, 3)` → `{ play: true, played: true }`; `ringTrigger(true, 3)` → `{ play: false, played: true }`; `ringTrigger(false, 2)` → `{ play: false, played: false }`. Sin DOM, sin `Date` y sin `window`: las usan el módulo de cliente y las pruebas.

### Módulo de cliente (`src/lib/how-steps.ts`)

- Se carga como archivo propio del mismo origen, con el mismo patrón que `claro-disc.ts` (sin `unsafe-inline`, sin hash nuevo). Al ejecutarse, escribe `data-viva` en `.narrativa`.
- Un `IntersectionObserver` con `rootMargin: '-50% 0px -50% 0px'` y `threshold: 0` observa los cuatro `.paso`; es solo el disparador: en cada callback (y en `resize`, pasivo, y al iniciar) lee los cuatro `getBoundingClientRect()`, llama a `activeStep(boxes, innerHeight / 2, previous)` y, si cambió, mueve `data-activo` y `aria-current` en el paso y en la capa del mismo número. No hay `requestAnimationFrame` continuo, `scroll` ni `wheel`.
- Anillo: tras cada cambio, `ringTrigger(played, active)`; si `play`, escribe `data-anillo="asentado"` en `.narrativa` una sola vez.
- Sin `.style`, sin `setAttribute('style')`; solo atributos `data-` y `aria-current`. Todo dentro de `try/catch` y sin `console`. Si `IntersectionObserver` no existe, el módulo no escribe `data-viva` y la página queda en el apilado estático.
- Presupuesto objetivo: ≤1,5 KB gzip. Si el total supera 15 360 bytes (Requisito 15.2) se informa antes de decidir qué recortar; no se sube el presupuesto en silencio.

### Anillo de Llegada y glifo NFC (`ArrivalRing`)

- Dos SVG en línea de 24 unidades de `viewBox`, trazo de 1,75 a 2, puntas redondeadas, `aria-hidden="true"`, `fill="none"`: Glifo_NFC (un punto con dos arcos concéntricos) y Anillo_Llegada (un anillo con un punto en el centro), de `visual-design.md` 7. Colores: Glifo_NFC en `--texto-suave`, aro y punto del anillo en `--primario`. No se usan candado, ojo, corazón ni emoji.
- Colocación: encima de la ranura del paso 3 (fila de dos glifos de 56 y 96 px, sin cubrir la ranura), tanto en la capa 3 del teléfono fijo como en la copia en línea.
- **Estado final = estado por defecto.** Sin JS o con movimiento reducido el aro está asentado (`transform: none; opacity: 1`). Con `.narrativa[data-viva]:not([data-anillo])` el aro parte de `transform: scale(0.55); opacity: 0` y, al escribirse `data-anillo="asentado"`, hace `transition: transform 900ms cubic-bezier(0.2, 0, 0, 1), opacity 900ms cubic-bezier(0.2, 0, 0, 1)` hacia `scale(1)` y `opacity: 1`. Una media query `prefers-reduced-motion: reduce` anula el estado inicial (aparece asentado) además de la regla global de duraciones a 0. Las reglas llevan el selector `.anillo-llegada…` para que H3 admita 900 ms (Requisito 22.7). Sin `@keyframes`; el punto central no se anima.
- Sin háptica ni sonido (esa háptica es de la App, `visual-design.md` 10).

### Movimiento de P1 (catálogo)

| Elemento | Propiedad | Duración | Curva | Movimiento reducido |
|---|---|---|---|---|
| Capas del teléfono fijo | `opacity` (más `visibility` con retardo) | 300 ms | suave | 0 ms (instantáneo) |
| Aro del Anillo_Llegada | `transform`, `opacity` | 900 ms, una vez | `cubic-bezier(0.2, 0, 0, 1)` | asentado, 0 ms |
| Claro_Reprise, separadores, glifos | ninguna | 0 | n/a | n/a |

Heredados y sin cambios: disco al cambiar de Tema (600 ms), frase rotatoria (300 ms). Ninguna otra animación nueva.

### Claro_Reprise y Separador_Crestas

- **Claro_Reprise** (`ClaroReprise.astro`, `svg.claro-reprise`): justo antes de `DownloadSection`. `viewBox="0 0 1440 280"`, `preserveAspectRatio="xMidYMax slice"`, `width: 100%`, `height: clamp(120px, 18vw, 240px)`. Contiene las tres rutas de crestas de `ClaroScene` (mismas curvas Bézier; se desplazan en y para caber en 280 unidades, con la tolerancia de ±4 unidades del Requisito 23.2), con `--primario` a `--cresta-lejana` y `--cresta-media` y la cresta cercana rellena con el fondo de "Descargar" (se usa `--fondo` para que la continuidad sea la del héroe). Un `<circle>` de radio 30 en `--intencion`, posición fija (por defecto `cx=1080 cy=96`, igual que el disco por defecto del héroe en escritorio), sin resplandor ni cielo ni estrellas ni arco. ≤4 096 bytes. Es el "regreso": la misma luz que abrió la página la cierra. No añade texto.
- **Separador_Crestas** (`CrestSeparator.astro`, `svg.claro-sep`): una ondulación (un solo `<path>`), altura 32 a 48 px, `fill: var(--primario)` con `fill-opacity` igual a `--cresta-lejana`, sin degradado, ≤600 bytes. Se coloca (a) entre `WhatIs` y `HowItWorks` y (b) entre `HowItWorks` y `Privacy`. Máximo tres en la página.
- Ambos comparten `aria-hidden="true"`, sin `<title>`/`<desc>`/`<metadata>` y sin JavaScript.

### Ritmo y jerarquía del resto de la página (Requisito 23.5 a 23.7)

- `base.css` define el espaciado vertical de sección como `clamp(64px, 10vw, 128px)` (mínimo 64 px; 96 px o más desde 768 px) y mantiene `max-width: 65ch` en columnas de texto.
- **WhatIs:** texto aprobado sin cambios (D-L4); la lista "lo que FUGA no es" se mantiene como lista corta, la cita en Fraunces actúa de pausa y el separador la cierra. Ninguna secuencia de más de tres `<p>`.
- **Privacy:** sigue principalmente textual. Se parte en bloques cortos con `h3` (introducción, hechos, permisos, verificación); los hechos pasan a una lista con un glifo decorativo por línea (crestas, anillo de Llegada, teléfono; sin candado, ojo, corazón ni escudo); la tabla de permisos apila "permiso" y "para qué sirve" por debajo de 640 px (`display: block` en fila y celda, sin scroll horizontal). Los textos y afirmaciones de Requisito 11 no cambian.
- **Descargar:** título, plataforma, CTA y línea de estado con espacio generoso; sin tarjetas. Los datos (versión, tamaño, SHA-256, comandos, QR) aparecen solo cuando existen (Requisito 24).

### Verificador `check-how` (K1 a K10)

`scripts/check-how.mjs` exporta `checkHow(distDir)`; `check.mjs` lo ejecuta (fila 22 de la tabla del Verificador) y existe `npm run check:how`. Lee HTML, CSS y JS compilados. Falla con archivo y selector si:

| # | Comprobación | Requisito |
|---|---|---|
| K1 | `#como-funciona` no contiene un `<ol class="pasos">` con exactamente cuatro `li.paso` numerados 1 a 4, cada uno con un `<h3>` y un `<p>` de 160 caracteres o menos | 21.1, 10.1, 10.2 |
| K2 | No hay exactamente un `.telefono-fijo`; no tiene cuatro capas `data-paso` 1 a 4; o `position: sticky` aparece fuera de un `@media (min-width: 960px)` o en un selector que no sea `.telefono-fijo` | 21.2, 21.7 |
| K3 | Cada ranura `paso-N` no aparece exactamente una vez en `.paso__captura` y una vez en `.telefono-fijo__capa[data-paso="N"]`; `.telefono-fijo` o `.paso__captura` no se ocultan con `display: none` en la condición opuesta (≥960 con `data-viva` / resto) | 10.18, 21.7 |
| K4 | Hay `dashed` en el CSS, un `<img>` de la narrativa sin `loading="lazy"`, `decoding="async"`, `width`, `height` o `alt`, o con una ruta que no esté en `media.json`; o falta el texto "Captura real próximamente" con ambas rutas vacías | 21.9, 21.11, 10.7 |
| K5 | Una `transition` con duración distinta de 0, 300 o 600 ms (900 ms solo si el selector contiene `.anillo-llegada`; el segundo valor de tiempo es el retardo y no cuenta), o hay `@keyframes`/`animation`; o falta en `prefers-reduced-motion: reduce` la regla que deja el aro asentado | 22.2 a 22.4, 22.7 |
| K6 | Hay `scroll-snap-*`, `scroll-behavior` forzado, o `overflow: auto|scroll|hidden` en `.narrativa`, `.narrativa__cuerpo`, `main` o `.contenedor` (se admite `clip`) | 21.8 |
| K7 | El JS compilado del módulo contiene `wheel`, `touchmove`, `preventDefault`, `.style`, `setAttribute('style'` o `requestAnimationFrame`; o el HTML contiene `style=` | 21.8, 21.10, 16.14 |
| K8 | Hay más de un `svg.claro-scene`, más de un `svg.claro-reprise` o más de tres `svg.claro-sep`; la Claro_Reprise no precede de inmediato a `#descargar`; alguno carece de `aria-hidden="true"`, contiene `gradient`, `<title>`, `<desc>` o `<metadata>`, o supera su peso (4 096 / 600 bytes); un separador queda fuera de entre secciones textuales | 23.1 a 23.4, 5.19 |
| K9 | `--texto` o `--texto-suave` sobre `--fondo` baja de 4,5:1 en un Tema; o el nodo activo (`--primario`) sobre `--fondo` baja de 3:1 | 21.5, 21.6 |
| K10 | No hay cuatro `.paso__nodo` con `aria-hidden="true"`, un texto "Paso N de 4"/"Step N of 4" por paso, ni `aria-current` en el paso 1 del HTML estático; o existe un `<video>` sin `controls`, sin `preload="none"`, sin `poster`, con `autoplay` o `loop`, o dentro del héroe | 21.6, 24.3, 20.8 |

### Datos, medios y descarga (P1)

- **Capturas:** `media.json` ya tiene las cinco ranuras. Las rutas se rellenan cuando el propietario entrega los archivos (tarea 19). La captura `hero-inicio` no se muestra en ningún sitio hasta que se acuerde su destino con el propietario.
- **Video:** un `<a href>` a `demoUrl` (ya existe en `release.json`); el clip local opcional usa `VideoClip.astro`. El clip no se precarga (`preload="none"`) y no pesa en el primer viewport.
- **Release real y QR:** el CTA ya cambia de `<span data-cta="soon">` a `<a>` por `parseReleaseConfig`; P1 solo rellena datos reales y verifica la vista. El QR se genera en compilación (dependencia `qrcode` como `devDependency` con aprobación del propietario, o un generador propio de ~100 líneas sin dependencia), se incrusta como SVG en línea y se oculta con `@media not ((min-width: 960px) and (hover: hover) and (pointer: fine))`.
- **iPhone/iPad:** un aviso visible que se muestra en cliente si el agente de usuario es de iPhone o iPad; no se guarda ni se envía. Hay que comprobar que la regla de huella digital del Verificador (Requisito 16.13) no lo marque.

### Desviaciones y puntos a confirmar con el propietario (D-L9)

| # | Punto | Requisito afectado |
|---|---|---|
| 1 | El teléfono pegajoso se activa a partir de 960 px y con JS; por debajo y sin JS vuelve al apilado de P0 con un teléfono por paso | 10.15 (modificado), 21.2, 21.7 |
| 2 | Hay dos copias de cada ranura (en línea y en el teléfono fijo), una de ellas siempre oculta con `display: none`; con imágenes reales y `loading="lazy"` el navegador no descarga la copia oculta | 10.18 |
| 3 | La Claro_Reprise usa el disco sin resplandor para no ampliar la excepción de degradados del Requisito 17.15 | 23.2, 23.4 |
| 4 | El fundido cruzado del teléfono usa 300 ms (ya admitido), no 240 ms | 21.4, 22.7 |
| 5 | Mientras no haya capturas, el cambio de pantalla se percibe por el texto del contenido esperado y no por una imagen | 21.9, 21.13 |

### Pulido visual (D-L9)

Última pasada de calidad visual bajo D-L9 (sin spec nueva). Solo CSS y mejoras progresivas por JS; sin colores, fuentes, iconos ni medios nuevos. Todo lo que sigue queda en estado estático completo con `prefers-reduced-motion: reduce` y se cubre con pruebas.

- **Respiración del resplandor del héroe.** `claro-disc.ts` modula por `requestAnimationFrame` la opacidad (±6 %) y la escala (±2 %) del resplandor del Claro con un seno de ciclo largo (10 s), escribiendo `--resp-vivo` y `--resp-escala` (nunca `style=`). Es un latido muy lento que insinúa que la detección/el tiempo están presentes. Se anula con movimiento reducido y se detiene con `document.hidden` (al volver la pestaña se reanuda). Sin `@keyframes`: H3/K5 siguen intactas. Las estrellas de noche siguen estáticas.
- **Paralaje muy suave de las crestas.** Un único listener de `scroll` pasivo coalescido en el `requestAnimationFrame` de `claro-disc.ts` escribe `--parallax` (0 a 24 px) y mueve solo las crestas lejana y media (`<g class="crestas">`); la cresta cercana (`--fondo`) queda anclada para sellar el borde inferior. Desactivado por completo con movimiento reducido. Sin librerías.
- **Cambio de pantalla del teléfono fijo.** Al fundido de 300 ms ya admitido se le suma un leve desplazamiento vertical (`transform: translateY(10px)` → `0`, 300 ms); K5/H3 solo admiten 0/300/600 ms (y 900 ms en `.anillo-llegada`), así que sigue dentro de la regla.
- **Entrada de los pasos al entrar en vista.** `HowItWorks` usa un segundo `IntersectionObserver` (una sola vez por paso, `unobserve` tras revelar) que escribe `data-visto`; el estado oculto inicial vive tras `.narrativa[data-reveal]`, atributo que el script solo pone con `IntersectionObserver` disponible y sin movimiento reducido. Sin JS o con movimiento reducido los pasos quedan visibles sin animación (sin FOUC).
- **Ritmo de cierre.** `.claro-reprise + .seccion` reduce el aire superior de "Descargar" (`clamp(24px, 4vw, 48px)`) para que la Claro_Reprise ("regreso": mismas crestas del héroe, disco estático en `--intencion`) entre en la sección sin una banda vacía, como ya hace el héroe con la sección siguiente. Límites de K8 intactos (≤1 reprise, ≤3 separadores).
- **Descartado:** nada se descartó; el paralaje se mantuvo por ser barato y estable (un listener pasivo, coalescido en rAF, una sola variable CSS, 24 px máximo).

## Accessibility approach

- **Foco visible:** anillo de 2 px `var(--primario)` con 2 px de separación en `:focus-visible` (Requisito 14.2); contraste del anillo contra el fondo adyacente ≥3:1 en ambos temas (ya garantizado porque `--primario` es el mismo color usado para `primaryGraphic_on_fondo`/`on_superficie` en la matriz de `visual-design.md` 3.5, que pasa 3:1 con amplio margen).
- **Objetivos táctiles:** 48×48 px mínimo en todo excepto enlaces de párrafo (24×24 px, Requisito 14.5); la marca, `LangSwitch`, `ThemeToggle` y el botón de pausa de `RotatingPhrase` se miden explícitamente (todos ≥48×48 px).
- **Teclado:** orden de foco = orden visual: enlace "Saltar al contenido", marca, idioma, tema, botón de pausa de la frase, CTA (no enfocable mientras sea "Próximamente"). Ya no hay menú móvil ni trampa de foco que gestionar (Requisito 7.7, 14.6).
- **Jerarquía de encabezados:** un único `<h1>` (en `Hero`), `<h2>` por sección, sin saltos de nivel (Requisito 14.8).
- **Semántica:** `header`, `nav[aria-label]`, `main`, `section[aria-labelledby]` (cada sección referencia su propio encabezado), `footer` (Requisito 7.12).
- **Movimiento reducido:** una sola media query global en `base.css` anula duraciones (tema, disco, frase rotatoria) y una condición explícita en `RotatingPhrase` que omite la rotación y el botón de pausa (Requisito 8.10, 14.11).
- **Narrativa de "Cómo funciona" (D-L9):** `<ol>` con un `<h3>` por paso; "Paso N de 4" como texto accesible; `aria-current="step"` en el Paso_Activo; nodos y línea `aria-hidden`; el teléfono fijo sin elementos enfocables y sin `aria-live` (el cambio de pantalla no se anuncia); una sola copia de cada ranura expuesta a la vez (la otra, `display: none`); el glifo NFC y el anillo son decorativos. A 200 % de zoom y 320 px rige el apilado.
- **Zoom y reflow:** `max-width: 65ch` en columnas de texto, unidades relativas (`rem`, `clamp()`), sin anchos fijos en `px` para contenedores de texto, probado a 320 px CSS (Requisito 14.13) y con el algoritmo de espaciado de texto de WCAG 1.4.12 (Requisito 14.15) mediante una hoja de prueba manual documentada en el README (no automatizada: Astro no incluye un motor de layout real).
- **Sin dependencia del color:** el Modo_Tema vigente de `ThemeToggle` se expone en su `aria-label` y en el icono (sol, luna o auto); `LangSwitch` nombra el idioma de destino en texto, no solo con color (Requisito 14.12).

## Performance budget y medición

| Presupuesto | Límite | Cómo se mide |
|---|---|---|
| Carga inicial de `/` | ≤600 000 bytes | Verificador: suma de bytes gzip de HTML/CSS/JS + bytes en disco de fuentes e imágenes del primer viewport referenciadas desde `dist/index.html`, excluyendo `loading="lazy"` (Requisito 15.1). |
| JavaScript total | ≤15 360 bytes gzip | Verificador: `gzipSync` (de `node:zlib`, sin dependencia nueva) sobre la concatenación de todos los `.js` de `dist/` más el script en línea (Requisito 15.2). |
| CLS atribuible a imágenes/marcadores | 0 | Revisión de que el 100% de `<img>` declara `width`/`height` y cada `ScreenshotSlot` reserva `aspect-ratio` en CSS (Requisito 15.3), verificado leyendo el HTML. |
| Lighthouse (Rendimiento/Accesibilidad/Buenas prácticas/SEO) | ≥95 | Manual, por el propietario, sobre `npm run preview`; registrado en el README con fecha y versión (Requisito 15.11). No bloquea P0. |

`node:zlib` y `node:crypto` son módulos del núcleo de Node, no dependencias nuevas (coherente con la restricción de dependencias del Requisito 1.3 y del Verificador "sin dependencias de red").

## CSP

```html
<meta http-equiv="Content-Security-Policy"
  content="default-src 'self'; style-src 'self'; script-src 'self' 'sha256-<hash-calculado>'; img-src 'self'; font-src 'self'; base-uri 'self'; form-action 'none';">
```

- `default-src 'self'` y `style-src 'self'` sin `'unsafe-inline'`/`'unsafe-eval'` (Requisito 16.4).
- `script-src` añade únicamente el hash del script anti-parpadeo; cualquier otro script (botón de tema, frase rotatoria, posición del disco, estado del encabezado) se sirve como archivo `.js` propio y síncrono en el `<head>` o al final de `<body>` sin `async`/`defer` cuando deba ejecutarse antes de interacción, igual que permite el Requisito 16.5.
- `form-action 'none'` porque no hay formularios (el correo de contacto es `mailto:`, Requisito 13.7).
- El Verificador recalcula el hash del script en línea de cada página HTML y compara con el `sha256-...` declarado, fallando si no coinciden o si hay un `<script>` embebido sin hash (Requisito 16.7).

## Verificador (`npm run check`): comprobaciones

Interfaz del Verificador (ver también "Components and Interfaces"): entrada = `landing/dist/`, `src/data/*.json`, `src/i18n/*.json` y `branding/`; salida = una línea PASS/FAIL/INFO por comprobación y un resumen; código de salida 0 solo si ninguna comprobación obligatoria falla, 1 en otro caso, y 1 con mensaje "ejecuta `npm run build` primero" si falta `dist/`.

`landing/scripts/check.mjs`, ejecutado con Node puro (`node scripts/check.mjs`), sin paquetes de terceros. Lee `landing/dist/` (debe existir; si no, falla con el mensaje del Requisito 19.11) y los archivos fuente de `src/data/`, `src/i18n/`. Cada comprobación imprime su propio resultado (aprobado/fallido/pendiente) y el código de salida final es 0 solo si ninguna comprobación obligatoria falló (Requisito 19.9-19.10).

| # | Comprobación | Requisito que valida | Resultado posible |
|---|---|---|---|
| 1 | Paridad de claves i18n ES/EN | 2.3 | PASS / FAIL (lista claves y archivo) |
| 2 | Valores i18n no vacíos / solo blancos | 2.4 | PASS / FAIL |
| 3 | Independencia de Gradle (`landing` ausente de `settings.gradle*`, `build.gradle*`) | 1.7 | PASS / FAIL |
| 4 | Identidad de los SVG de símbolo copiados vs. `branding/`; favicon con `<rect>` `#0E1B20`, `d` idéntico y `scale` ≤ 0,7 | 6.8, 6.10 | PASS / FAIL |
| 5 | URLs externas: esquema `https://`, origen permitido (Config_Release/Config_Contacto) | 12.6, 16.6, 16.8 | PASS / FAIL |
| 6 | Validación `sha256` (64 hex) y `tamanoMB` (número finito > 0) | 12.7 | PASS / FAIL |
| 7 | Palabras_Prohibidas (normalización NFD, por palabra completa, excepción Lista_Negaciones) | 17.4-17.7 | PASS / FAIL |
| 8 | "FUGA" en mayúsculas como nombre de producto | 17.9 | PASS / FAIL |
| 9 | Ausencia de "!"/"¡" en i18n visible y de emoji/flechas en botones | 17.11 | PASS / FAIL |
| 10 | Contraste WCAG de los pares de la matriz (Requisito 3.12) en ambos Temas | 3.12 | PASS / FAIL (par + tema) |
| 11 | `<title>` 1-60 y `<meta description>` 1-155 (puntos de código), distintos ES/EN | 15.5-15.7 | PASS / FAIL |
| 12 | Tamaño de JavaScript total (gzip) ≤15 360 bytes | 15.2 | PASS / FAIL |
| 13 | Rutas de `MediaSlot` existen en disco si no están vacías | 10.12 | PASS / FAIL |
| 14 | Listado de Ranuras_Captura pendientes / parciales | 10.13 | INFO (no bloquea) |
| 15 | Tabla_Fuentes: cada id referenciado tiene fila, cada fila `Confirmada` tiene origen válido | 9.7-9.8 | PASS / FAIL |
| 16 | CSP presente en cada HTML; hash del script en línea coincide | 16.4, 16.7 | PASS / FAIL |
| 17 | Ningún recurso (`script`/`link`/`img`/`@import`/`url()`) de origen externo | 16.2, 16.6 | PASS / FAIL |
| 18 | `localStorage`: solo clave `fuga-tema` referenciada en el JS compilado | 16.10 | PASS / FAIL |
| 19 | Degradados/`backdrop-filter` fuera de `ClaroScene` (el velo del héroe es un color plano, no degradado) | 17.15 (parcial) | PASS / FAIL |
| 20 | `check-hero` H1–H10 (ver "Hero composition (D-L8)": sin `dashed`, sin ranura ni video/canvas en el héroe, sin animación extra, sin relleno `--primario` con el CTA deshabilitado, encabezado sin `nav` de anclas, orden del DOM, contraste del héroe, velo) | 5.17, 8.14, 10.17, 20.7-20.8 | PASS / FAIL |
| 21 | Ranura `hero-inicio` pendiente: informada, y falla si aparece en el HTML del héroe | 10.17 | INFO / FAIL |
| 22 | `check-how` K1–K10 (D-L9; ver "How it works narrative (D-L9)"): estructura de los 4 pasos y ranuras, un único teléfono fijo solo desde 960 px, sin `dashed`/`scroll-snap`/`overflow` de scroll/`.style` en el módulo, duraciones permitidas (900 ms solo del anillo), reglas de movimiento reducido, recuento y ubicación de Claro_Reprise y separadores, atributos del `<video>` | 10.18, 19.20, 21, 22.7, 23, 24.3 | PASS / FAIL |

La comprobación #10 (contraste) se amplía con la matriz del héroe (fondos B1–B8, con y sin velo) definida en "Hero composition (D-L8)"; `check-hero` (#20) la reutiliza. La tabla cubre los 19 puntos que `requirements.md` 19.9 enumera; varios ítems de esa lista (p. ej. "política CSP y hash" o "Palabras_Prohibidas") son una sola fila aquí porque corresponden a una sola rutina de comprobación con varios casos internos. El script termina imprimiendo un resumen tabular y, si algo falló, una lista con archivo + clave/valor causante (Requisito 19.10), y sale con código 1.

## README structure (`landing/README.md`)

En español, con comandos de Windows PowerShell. Secciones obligatorias:

1. **Qué es** (una frase) y advertencia de que es un subproyecto independiente del APK.
2. **Requisitos**: Node ≥24.12.0 (`.nvmrc`), npm ≥11.6.2.
3. **Comandos**: `npm install`, `npm run dev` (nota: larga duración, lo ejecuta el propietario, Ctrl+C), `npm run build`, `npm run preview` (misma nota), `npm run check` (después del build).
4. **Activar la descarga**: qué campos de `release.json` rellenar y qué se ve mientras falten.
5. **Añadir capturas**: cómo editar `media.json` y dónde copiar archivos en `public/media/`.
6. **Contacto**: campos de `contact.json` y comportamiento si faltan.
7. **Tema**: hora local, `localStorage['fuga-tema']`, no usa `prefers-color-scheme`, auto no se reevalúa con la página abierta.
8. **`site`/`base`**: estado actual (sin definir) y cómo activarlos para GitHub Pages.
9. **Tabla_Fuentes**: tabla con columnas id | ES | EN | archivo de origen | ubicación | estado.
10. **Fuentes tipográficas**: formatos reales empaquetados (ver sección siguiente), licencias.
11. **Registro de Pendientes**: cada dato/material no entregado (Release, APK, versión, tamaño, hash, video, Devpost, capturas, contacto, licencia, URL del sitio) y qué marcador lo muestra.
12. **Revisión del inglés** (D-L3): registro que declara que los textos en inglés (`en.json`, títulos y descripciones meta, `alt`, `aria-label`) los redactó el implementador y que **bloquea P1 y la publicación** hasta que el propietario los revise. Campos del registro: estado (Pendiente / Revisado), fecha, revisor y notas; la revisión comprueba vocabulario, tono, precisión y naturalidad. El propio README queda en español.
13. **Accesibilidad**: procedimiento manual (teclado, zoom 200%/400%, espaciado de texto, lector de pantalla) con tabla de resultados por tema e idioma, marcando "no verificada" lo no hecho.
14. **Alcance P1/P2**: lista bajo "documentado, no construido".
15. **Higiene del repositorio**: qué se versiona, qué se ignora, alcance del hook `check-privacy.ps1`.

## Fuentes tipográficas: formato real y conversión

Se comprobó el contenido real de `app/src/main/res/font/`: existen únicamente `figtree_regular.ttf`, `figtree_medium.ttf`, `figtree_semibold.ttf` y `fraunces_soft_regular.ttf` — **todos en TrueType (TTF)**, no WOFF2. No existe ningún WOFF2 en el repositorio hoy. `docs/fonts.md` documenta que estos TTF se generaron con fontTools a partir de los archivos variables oficiales de Google Fonts (Figtree y Fraunces, SIL OFL 1.1), con un script Python ya ejecutado una vez como herramienta de desarrollador, no como dependencia del proyecto.

**Diseño para P0 (sin añadir una conversión al build de la landing):**

1. `public/fonts/` recibe copias directas de los cuatro TTF ya existentes en `app/src/main/res/font/` (mismos bytes, mismo nombre de familia, misma licencia). Esto no viola "sin fuentes descargables": es una copia de un archivo ya presente en el repositorio, sin red.
2. `@font-face` en `src/styles/base.css` declara el formato real:

   ```css
   @font-face {
     font-family: 'Figtree';
     src: url('/fonts/figtree_regular.ttf') format('truetype');
     font-weight: 400;
     font-display: swap;
   }
   /* … 500, 600, y Fraunces 400 con sus rutas y pesos … */
   ```

   Esto cumple el Requisito 3.5 literalmente: "el formato preferido es woff2; si solo existe la fuente de la app en TTF/OTF, la Landing SHALL servir ese formato disponible, declarado con su formato real, hasta que exista una conversión a woff2 aprobada por el propietario".
3. **Conversión a WOFF2, documentada como procedimiento de un solo uso, fuera del build.** Este diseño no añade un paso de build que convierta TTF→WOFF2 en cada `npm run build` (añadiría una dependencia nueva — `wawoff2` o similar — no justificada para P0, y contradice "sin fuentes descargables en build"). En su lugar, el README documenta el procedimiento manual exacto, ejecutable una vez por el propietario o el implementador con herramientas ya usadas en el proyecto (el mismo entorno Python/fontTools de `docs/fonts.md`, que ya sabe generar instancias estáticas y ya tiene `brotli` instalado, el códec que WOFF2 requiere):

   ```python
   # Ejecutar una sola vez, fuera del build de la landing, con el venv de docs/fonts.md
   from fontTools.ttLib import TTFont
   for src, out in [
       ("figtree_regular.ttf", "figtree_regular.woff2"),
       ("figtree_medium.ttf", "figtree_medium.woff2"),
       ("figtree_semibold.ttf", "figtree_semibold.woff2"),
       ("fraunces_soft_regular.ttf", "fraunces_soft_regular.woff2"),
   ]:
       f = TTFont(src)
       f.flavor = "woff2"
       f.save(out)
   ```

   Tras ejecutarlo, el propietario copia los `.woff2` resultantes a `landing/public/fonts/` y cambia `format('truetype')` por `format('woff2')` (y la ruta) en `base.css`; el README documenta este paso como parte del "Registro de Pendientes" (conversión a WOFF2: Pendiente, afecta peso de página) y no bloquea P0, porque el Requisito 3.5 permite explícitamente servir TTF mientras tanto. No se añade ninguna dependencia de conversión al `package.json` de la landing.
4. `public/licenses/OFL-Figtree.txt` y `OFL-Fraunces.txt` son copias idénticas de `app/src/main/assets/licenses/OFL-Figtree.txt`/`OFL-Fraunces.txt` (ya confirmados en el repositorio), enlazadas desde el pie de página (Requisito 3.6).
5. Precarga: como máximo dos `<link rel="preload" as="font">` por página — Figtree 400 (cuerpo, usado en todo) y Fraunces 400 (frase rotatoria del héroe, visible de inmediato) — (Requisito 3.7).

**Nota de peso:** los TTF actuales (26-44 KB cada uno, ~124 KB los cuatro) son más pesados que un WOFF2 equivalente (típicamente 30-40% del tamaño de un TTF). Esto se refleja en el presupuesto de 600 KB de la carga inicial como un riesgo a vigilar en la implementación (si el total con TTF se acerca al límite, la conversión a WOFF2 deja de ser opcional y pasa a ser necesaria antes de cerrar P0); se documenta en el Registro de Pendientes con esa condición explícita.

## Error Handling

| Situación | Manejo |
|---|---|
| `localStorage` lanza (modo privado, cuota, política del navegador) | `try/catch` en el script anti-parpadeo y en `ThemeToggle`; se continúa en modo `auto` sin persistir, sin `console.error` (Requisito 4.5). |
| Campo de `ReleaseConfig` con URL inválida | `parseReleaseConfig` lo trata como vacío al renderizar (CTA en "Próximamente" u omite el dato); el Verificador falla por separado señalando el campo (Requisito 12.6-12.7). |
| `site`/`base` sin definir | `canonical`/`hreflang` se omiten por completo en `Base.astro` (condicional simple: `if (!site) return null`), sin URLs relativas o inventadas (Requisito 2.9, 15.9). |
| `MediaSlot` con una sola variante (día u noche) definida | `ScreenshotSlot` renderiza un único `<img>` para ambos temas, sin marcador "pendiente" (Requisito 10.11). |
| `MediaSlot` con ambas variantes vacías | Superficie tonal con el texto "Captura real próximamente" / "Real screenshot coming soon" y proporción fija (D-L8; desviación a confirmar de los Requisitos 10.7-10.8, ver "Ranuras de captura rediseñadas"). |
| Ruta de `MediaSlot` no vacía pero inexistente en disco | El build de Astro no falla (Astro no resuelve imágenes referenciadas por ruta de cadena como un import estático salvo que se use `<Image>`; este diseño usa `<img src>` planas para mantener el control total sobre el marcado, por lo que una ruta rota no revienta el build); el Verificador sí falla señalando ranura y ruta (Requisito 10.12). |
| `LICENSE` no existe en la raíz al construir | `Footer.astro` omite la línea de licencia; el build no falla (Requisito 13.4), se registra como Pendiente. |
| `repoUrl` vacío | Se omiten todos los enlaces que dependerían de él (encabezado, verificación de permisos, licencia enlazada) sin dejar enlaces rotos o deshabilitados (Requisito 7.11, 11.11, 13.5). |
| Build de `astro check`/TypeScript con error | `npm run build` termina con código ≠0 (Requisito 19.7); no se genera un `dist/` parcial presentado como válido (coherente con 1.6). |
| `npm run check` ejecutado sin `dist/` previo | Mensaje explícito "ejecuta `npm run build` primero" y código ≠0 (Requisito 19.11). |

## Correctness Properties

*Una propiedad es una característica o comportamiento que debe cumplirse en todas las ejecuciones válidas de un sistema: un enunciado formal sobre lo que el sistema debe hacer. Las propiedades son el puente entre los requisitos legibles por personas y garantías de corrección verificables por máquina.*

### Por qué PBT aplica aquí (parcialmente)

La mayor parte de la landing es composición de contenido estático (HTML/CSS) y no se beneficia de pruebas basadas en propiedades: la disposición visual, el texto exacto y el marcado semántico se verifican mejor con revisión manual y con las comprobaciones puntuales del Verificador (snapshots implícitos: "el HTML generado contiene X"). Sin embargo, **sí** hay un núcleo de funciones puras con comportamiento que varía de forma significativa según el input y donde generar muchos casos encuentra más errores que 2-3 ejemplos:

- resolución de tema a partir de (hora, valor guardado) — dominio grande (0-24 horas × 3 valores posibles guardados);
- posición del disco a partir de (tema, hora) — trigonometría, fácil de romper en los bordes de periodo;
- paridad de claves i18n — estructuras anidadas arbitrarias;
- detección de palabras prohibidas con normalización Unicode — cadenas arbitrarias con acentos, mayúsculas, formas flexionadas;
- validación de Config_Release → estado del CTA — combinaciones de campos vacíos/válidos/inválidos;
- validación de URL y de sha256/tamaño — cadenas arbitrarias.

Estas funciones viven en `src/lib/*.ts`, son puras (sin DOM, sin red, sin fecha del sistema salvo como parámetro inyectado) y se prestan bien a "para todo input X, la propiedad P(X) se cumple".

### Revisión de redundancia entre propiedades

Antes de fijar la lista final se revisaron las propiedades candidatas para eliminar redundancia:

- "El tema calculado está en {dia, noche}" y "el tema calculado coincide con `resolveTheme` para la hora dada" son la misma propiedad expresada dos veces; se queda solo la segunda (más fuerte, implica la primera).
- "La posición x está en rango" y "la posición y está en rango" se combinan en una sola propiedad de invariante conjunta (Property 2) en vez de dos propiedades separadas, porque ambas provienen de la misma función y del mismo requisito.
- "Round-trip de paridad de claves ES→EN" y "round-trip EN→ES" se combinan en una sola propiedad simétrica (Property 3).
- Las comprobaciones de "campo vacío → se omite" y "campo inválido → se omite" para `tamanoMB` y `sha256` se combinan en una sola propiedad parametrizada por tipo de campo (Property 6) en lugar de una por campo.

### Property 1: Resolución de tema consistente con hora y valor guardado

*Para todo* valor de hora local `h` en `[0, 24)` y *para todo* valor guardado `saved` en `{'dia', 'noche', null, cadena-arbitraria-no-válida}`, `resolveTheme(saved, h)` SHALL devolver `theme = saved` y `mode = saved` si `saved` es exactamente `'dia'` o `'noche'`; en caso contrario SHALL devolver `theme = 'dia'` si `6 <= h < 18`, o `theme = 'noche'` en caso contrario, con `mode = 'auto'`.

**Validates: Requirements 4.2, 4.3, 4.4**

### Property 2: La posición del disco permanece dentro del lienzo y es continua en los bordes de periodo

*Para todo* tema `theme` en `{'dia', 'noche'}` y *para toda* hora local fraccionaria `h` en `[0, 24)`, `discPosition(theme, h, 1440, 720)` SHALL devolver `x` en `[172.8, 1267.2]` (es decir, dentro de `[0.12·1440, 0.88·1440]`) e `y` en `[115.2, 720·0.5]` (dentro de `[0.5 - 0.34, 0.5] · 720`), y el valor de `t` SHALL estar en `[0, 1]`. Además, para el caso de ejemplo del Requisito 5.9 (`theme = 'dia'`, `h = 21`), la función SHALL devolver `t = 0.25` exactamente.

**Validates: Requirements 5.7, 5.8, 5.9**

### Property 3: Paridad de claves i18n es simétrica y detecta cualquier divergencia

*Para todo* par de árboles de claves anidadas `a` y `b` generados aleatoriamente (incluyendo el caso `a === b`), `diffKeys(a, b)` SHALL devolver una lista vacía si y solo si `a` y `b` tienen exactamente el mismo conjunto de rutas de clave, y `diffKeys(a, b)` SHALL ser simétrico en el sentido de que toda clave presente en `a` y ausente en `b` aparece en el resultado marcada como faltante en `b` (y viceversa con `diffKeys(b, a)`).

**Validates: Requirements 2.3**

### Property 4: Detección de Palabras_Prohibidas es invariante a mayúsculas y tildes, y respeta la Lista_Negaciones

*Para toda* cadena `s` construida insertando una palabra de la lista cerrada de Palabras_Prohibidas (en cualquier combinación de mayúsculas/minúsculas y con o sin tildes donde aplique) dentro de un texto arbitrario que **no** coincide con ninguna frase de `negations.json`, la función de detección SHALL reportar al menos una ocurrencia. *Para toda* cadena `s` que es exactamente una frase registrada en `negations.json` para el idioma correspondiente, la función SHALL reportar cero ocurrencias para esa frase.

**Validates: Requirements 17.3, 17.4, 17.7**

### Property 5: Validación de Config_Release determina el estado del CTA de forma determinista

*Para toda* combinación de valores de `apkUrl` y `releaseUrl` (vacío, URL `https://` válida, o cadena no vacía inválida), la función de validación SHALL clasificar el CTA como "habilitado" si y solo si ambos campos son URLs `https://` válidas y no vacías, y SHALL clasificarlo como "Próximamente" en cualquier otro caso (incluyendo cuando alguno es inválido), sin lanzar una excepción para ninguna combinación.

**Validates: Requirements 12.3, 12.5, 12.6**

### Property 6: Campos numéricos/hash inválidos o vacíos se omiten sin excepción

*Para todo* valor de `sha256` (cadena vacía, 64 caracteres hexadecimales válidos en cualquier combinación de mayúsculas/minúsculas, o cualquier otra cadena) y *para todo* valor de `tamanoMB` (vacío/nulo, número finito positivo, número no positivo, `NaN`, o cadena no numérica), la función de normalización SHALL devolver el valor original cuando es válido, SHALL devolver "ausente" cuando el campo está vacío, y SHALL devolver "inválido" (y por tanto omitido en el render) en cualquier otro caso, sin lanzar una excepción.

**Validates: Requirements 12.7, 12.9**

### Property 7: La comparación de identidad de los SVG de símbolo es reflexiva y detecta cualquier divergencia de un byte

*Para todo* contenido de archivo SVG `c` y *para toda* modificación de un solo carácter `c'` de `c`, la función de comparación SHALL devolver "idéntico" cuando se compara `c` contra sí mismo, y SHALL devolver "diferente" cuando se compara `c` contra `c'`.

**Validates: Requirements 6.10**

### Property 8: Validación de URL acepta únicamente `https://` bien formadas

*Para toda* cadena generada combinando un esquema arbitrario (`https`, `http`, `ftp`, cadena vacía, sin esquema), un host arbitrario (válido, vacío, con espacios) y un path arbitrario, la función de validación de URL SHALL aceptar la cadena si y solo si el esquema es exactamente `https`, el host es no vacío y la cadena completa es analizable sin espacios internos.

**Validates: Requirements 12.6, 16.6**

### Property 9: El disco del héroe permanece en su zona y la conversión a unidades del viewBox es invertible (D-L8)

*Para todo* tema `theme` en `{'dia', 'noche'}`, *para toda* hora local fraccionaria `h` en `[0, 24)`, *para todo* ancho `vw` en `[320, 2560]` y alto `vh` en `[560, 1400]`: con `layout = 'desktop'`, `heroDiscPosition` SHALL devolver `px.x` en `[0.66·vw, 0.90·vw]` y `px.y` en `[0.16·vh, 0.44·vh]`; con `layout = 'mobile'`, `px.x` en `[0.50·vw, 0.78·vw]` y `px.y` en `[96, 136]`; en ambos casos `t` SHALL ser igual al `t` de `discPosition(theme, h)`. Además, *para todo* punto `(x, y)` en la caja `vw × vh`, aplicar a `pxToViewBox(x, y, vw, vh)` la transformación directa de `slice` (`x' = x_vb·s + ox`, `y' = y_vb·s + oy`, con `s = max(vw/1440, vh/720)`) SHALL devolver `(x, y)` con un error de 1e-6.

**Validates: Requirements 5.7, 5.12, 5.17, 20.2, 20.3**

### Property 10: El paso activo es una función total, contenida y monótona de la posición (D-L9)

*Para toda* lista de cuatro cajas `{top, bottom}` ordenadas, sin solapes y con huecos de 0 o más (alturas en `[200, 1200]`, huecos en `[0, 80]`), *para todo* `center` real y *para todo* `previous` en `{1,2,3,4}`: `activeStep(boxes, center, previous)` SHALL devolver un entero en `[1, 4]`; si `center` cae en `[top_i, bottom_i)` SHALL devolver `i`; si `center` es menor que `top_1` SHALL devolver 1 y si es mayor o igual que `bottom_4` SHALL devolver 4; si `center` cae en un hueco SHALL devolver `previous`. Además, *para toda* secuencia creciente de centros, alimentando cada resultado como `previous` de la llamada siguiente, la secuencia de resultados SHALL ser no decreciente.

**Validates: Requirements 21.3, 21.4**

### Property 11: El anillo de Llegada se dispara como máximo una vez y exactamente en la primera activación del paso 3 (D-L9)

*Para toda* secuencia de pasos activos `s` de longitud entre 0 y 50 con valores en `{1,2,3,4}`, plegando `ringTrigger` desde `played = false`, el número de resultados con `play = true` SHALL ser 1 si `s` contiene el valor 3 y 0 en caso contrario; cuando es 1, ocurre en el primer índice en que `s` vale 3; y `played` SHALL quedar en `true` si y solo si `s` contiene un 3.

**Validates: Requirements 22.2**

## Testing Strategy

**Enfoque dual.** Las propiedades 1 a 11 de "Correctness Properties" (la 9, de D-L8, cubre `heroDiscPosition`/`pxToViewBox` en `src/lib/hero.ts`; la 10 y la 11, de D-L9, cubren `activeStep` y `ringTrigger` en `src/lib/steps.ts`) se prueban con pruebas basadas en propiedades; los ejemplos, casos límite e integración se prueban con pruebas de ejemplo y revisión manual.

**Herramienta de PBT (decidido).** `node --test` (runner nativo de Node) con generadores escritos a mano y un PRNG con semilla fija (mulberry32) en el propio archivo de test, de modo que cada corrida es reproducible y un fallo imprime la semilla y la iteración. Cada propiedad ejecuta al menos 100 iteraciones con entradas generadas, más sus casos límite explícitos, y se implementa con una sola prueba etiquetada `Feature: fuga-landing, Property N: ...`. No se añade ninguna dependencia nueva (la lista sigue siendo `astro`, `@astrojs/check` y `typescript`, Requisito 1.3).

### Unit tests (ejemplos y casos límite)

Complementan las propiedades con casos concretos que una generación aleatoria podría no visitar con suficiente frecuencia:

- `resolveTheme(null, 6)` → `dia` (límite inferior inclusivo); `resolveTheme(null, 17.999)` → `dia`; `resolveTheme(null, 18)` → `noche` (Requisito 4.2-4.3, límites exactos).
- `discPosition('dia', 6, 1440, 720)` → `t = 0`, `x = 172.8`, `y = 115.2`; `discPosition('dia', 18, 1440, 720)` → equivalente a `t = 1` por el envoltorio módulo 12 (el periodo "dia" en el ejemplo 5.9 envuelve a las 18:00 exactas, frontera con "noche").
- `diffKeys({a:{b:"x"}}, {a:{}})` → `["a.b (falta en b)"]`.
- Detección de "límites diarios" como excepción permitida (Requisito 17.5) y de "racha" dentro de una frase no listada en `negations.json` como fallo.
- `parseReleaseConfig` con `apkUrl` válida pero `releaseUrl` vacía → CTA en "Próximamente" (12.5 exige ambas).
- Identidad de símbolo: `fuga-symbol.svg` copiado byte a byte en `src/components/Header.astro` compara igual contra `branding/fuga-symbol.svg` leído del repositorio real (prueba de integración ligera, no solo unitaria).

### Pruebas de integración / manuales

- `npm run build` sobre árbol limpio (sin `node_modules/`, sin `dist/`) termina en 0 y genera `index.html` + `en/index.html` (Requisito 1.5, 19.7).
- `npm run check` después de un build limpio termina en 0 con `release.json`/`media.json`/`contact.json` en su estado de P0 (todo vacío salvo `minAndroid`).
- `npm run preview` responde 200 en `/` y `/en/` (verificación manual del propietario, Requisito 19.12).
- Anchos 320/360/768/1280 × 2 temas × 2 idiomas sin scroll horizontal: se automatiza lo posible con un navegador sin interfaz ya instalado (Requisito 19.13); si no hay uno disponible, se registra "NOT VERIFIED" (Requisito 19.14).
- Revisión visual del propietario (parada obligatoria de fin de P0, Requisitos 19.16 y 19.18; Requisito 20.10): el primer viewport en 360×800 y 1280×720, en ambos Temas e idiomas, con las horas 6, 12, 17, 18 y 0 para confirmar que el núcleo del disco no toca texto. No automatizable por el agente.
- Pruebas de ejemplo de D-L8: `heroDiscPosition('dia', 12, 1280, 720, 'desktop')` da `px = (0.66+0.12)·1280 = 998,4` y `y = 0,16·720 = 115,2`; en `mobile` a 360 de ancho da `x = 0,64·360 = 230,4` y `y = 96`; `pxToViewBox(998.4, 115.2, 1280, 720)` da `x = 1078,4` (`s = 1`, `ox = −80`: el recorte lateral de la escena es de 80 unidades por lado) e `y = 115,2`.
- D-L9, pruebas de ejemplo de la narrativa: `activeStep` con los ejemplos de "Cálculo del paso activo" (contiguas, hueco, antes, después); `ringTrigger(false, 3)`, `(true, 3)`, `(false, 2)`; HTML de `dist/` con cuatro `li.paso`, un `.telefono-fijo` con cuatro capas y cada ranura `paso-N` dos veces; CSS compilado con `position: sticky` solo dentro de `@media (min-width: 960px)`; HTML sin `style=`; módulo de cliente sin `.style`, `wheel`, `touchmove` ni `requestAnimationFrame`. Las Propiedades 10 y 11 usan el PRNG sembrado de `tests/helpers/prng.mjs`.
- D-L9, revisión visual del propietario (parada de la tarea 17.6): cambio de pantalla al desplazarse en 1280×720 y 1440×900 (≥960 px), apilado en 360×800 y 768×1024, anillo de Llegada una sola vez, fundido de 300 ms y movimiento reducido (ajuste del sistema operativo). No automatizable por el agente.
- Lighthouse, TalkBack/lector de pantalla real, dispositivo Android/iPhone real: manuales, registrados como "NOT VERIFIED" si no se ejecutan (Requisito 19.15).

## Mapeo a fases P0 / P1 / P2

### P0 (este diseño, completo)

Estructura Astro; tokens de tema y script anti-parpadeo; `ThemeToggle`; i18n ES/EN con Verificador de paridad; `ClaroScene` con matemática de hora/tema, arco del símbolo C y posición del disco del héroe (`hero.ts`); símbolo y favicon (fondo sólido `#0E1B20`, símbolo ≤70 %, D-L2); `Header` (marca, idioma, tema) / `Footer` con anclas / `LangSwitch` (sin `MobileMenu`); `Hero` (escena a sangre, sin `ScreenshotSlot`) con `RotatingPhrase`; `check-hero`; `WhatIs`; `HowItWorks` con 4 `ScreenshotSlot` en estado "pendiente"; `Privacy` con tabla de 5 permisos reales; `DownloadCta` en "Próximamente" (Config_Release vacía); `Footer` con licencia condicional y contacto condicional (ambos vacíos en P0); CSP y hash; Verificador completo; README con las 15 secciones.

### P1 (iniciado por D-L9, 2 dic 2026; prioridad visual)

Orden de ejecución: (1) narrativa visual de "Cómo funciona" con teléfono pegajoso y anillo de Llegada (tareas 17.1 a 17.5) y **parada para revisión visual** (17.6); (2) ritmo visual del resto de la página y Claro recurrente (18); (3) en cuanto el propietario entregue material: capturas (19), video o clip (20), Release real, CTA, QR y datos (21); (4) secciones y metadatos extra (22); (5) cierre (23). Los componentes que esperan material quedan preparados y marcados como pendientes (Requisito 24.1). Los ganchos de P0 siguen valiendo:

| Punto P1 | Gancho dejado por este diseño |
|---|---|
| Capturas reales (9 pantallas × 2 temas) | `MediaSlot[]` ya tipado en `media.json`; `ScreenshotSlot` ya sabe renderizar dos `<img>` o el marcador; solo falta rellenar rutas y copiar archivos a `public/media/`. |
| Datos reales de Release (versión, tamaño, SHA-256, enlaces) | `ReleaseConfig` y su validación ya existen; rellenar `release.json` activa `DownloadCta` sin cambiar código. |
| QR de escritorio y aviso específico para iPhone | `DownloadCta` ya recibe `release: ReleaseConfig`; añadir la lógica de "ancho de ventana" o "user agent" y la dependencia `qrcode` (justificada en el README cuando se añada) es una extensión del mismo componente, no un rediseño. |
| Datos estructurados `SoftwareApplication`, `sitemap.xml`, `robots.txt` | `Base.astro` ya centraliza el `<head>`; estos se añaden como bloques condicionales adicionales cuando haya datos reales que no inventen nada. |
| Imagen Open Graph 1200×630 | Puede generarse reutilizando la misma geometría de `ClaroScene` (las mismas constantes de curvas) en una ruta de build separada; no se construye aquí. |
| Revisión del inglés por el propietario | El README ya marca el EN como traducción pendiente de revisión (Requisito 2.10, 19.6). |

### P2 y posteriores

Paralaje, parpadeo de estrellas, video de bucle con reproducción automática, dominio propio (el teléfono pegajoso por pasos salió de esta lista por D-L9 y se diseña arriba), cambio a 4 destinos de navegación (no aplica a la landing, es de la app) — no se diseñan aquí; `requirements.md` los deja fuera de alcance explícitamente.

## Pendientes reales (no son preguntas abiertas)

Las decisiones D-L1 a D-L7 están cerradas. Lo que sigue son datos o materiales que el propietario aún no entrega; cada uno se muestra como "Pendiente" y nunca se inventa:

- **URL pública y `base` (D-L5):** `site` y `base` quedan sin definir. `canonical`, `hreflang` y `withBase()` quedan condicionados a su futura existencia.
- **Release publicada:** URL de Release, URL de APK, versión, tamaño y SHA-256 (`release.json` vacío; CTA "Próximamente").
- **Capturas reales** (superficie tonal "Captura real próximamente", solo bajo "Cómo funciona"; en P1 dentro del teléfono de la narrativa), foto real de la etiqueta NFC, **video** o clip, aprobación de la dependencia de QR, APK reales de `C:\Users\USER\fuga-release\` verificados contra la Release (D-L9).
- **Datos de contacto** (`contact.json` vacío).
- **Revisión del inglés por el propietario (D-L3):** bloquea P1 y la publicación; ver el registro "Revisión del inglés" del README.
