# FUGA — Landing page: dirección y spec

Reglas obligatorias para quien construya la landing (Kiro u otra persona). Se lee junto con `visual-design.md` (colores, tipografía, formas, voz) y `rato-spec.md` (la función "rato"). Lo que no esté definido aquí ni allí no se inventa: se pregunta.

**Regla de oro:** no inventes datos. Ni versiones, ni tamaños, ni enlaces, ni permisos, ni métricas, ni testimonios, ni datos de contacto. Todo lo que sea un hecho sobre la app sale del repositorio (`AndroidManifest.xml`, `build.gradle`, la Release) o se le pide al autor (sección 16).

---

## 1. Objetivo y público

La landing es la primera impresión de FUGA para tres tipos de visitante:

| Visitante | Llega desde | Qué necesita |
|---|---|---|
| Jueces y evaluadores | Devpost, Kiroween | Entender la idea en segundos, ver que funciona, probarla rápido, ver cómo se construyó |
| Desarrolladores | GitHub, README | Repositorio, arquitectura, stack, Release, cómo se hizo con Kiro |
| Personas con Android | Enlace compartido | Qué hace, si es seguro, cómo instalarla |

**Prueba de los 5 segundos.** Quien llegue debe entender, sin hacer scroll:

1. qué es FUGA (te invita a volver a lo que querías hacer, sin bloquearte);
2. que es una **app móvil solo para Android**;
3. cómo conseguirla (botón de descarga visible).

---

## 2. Idea rectora: "El Claro, a tu hora"

La landing es el Claro de la app (las crestas con el disco de luz) a gran escala. **El cielo sigue la hora del visitante:** de día, un paisaje claro; de noche, uno oscuro con estrellas. Es la misma metáfora de la app (un lugar tranquilo al que volver) y le da a la página vida sin gastar rendimiento.

Referencia visual de la escena: `referencia/referencia-escena.png`, `escena-dia.svg` y `escena-noche.svg`. Son una guía de composición y color; la versión final se construye como un único SVG en línea cuyos colores salen de las variables CSS del tema.

### Decisiones y por qué

| Decisión | Razón |
|---|---|
| **La hora sale del reloj del navegador** (`new Date().getHours()`), no de geolocalización ni de IP | Así el "día o noche según el país" funciona solo, sin enviar ningún dato. Una landing que pide ubicación contradiría una app que presume de privacidad |
| **Control manual: Auto · Día · Noche** | Los jueces pueden ver ambos estados a cualquier hora; también es accesibilidad (quien necesita modo oscuro de día) |
| **La actividad se comunica con texto, no con ilustraciones de personas** | Una frase rotatoria en la voz de la persona ("Quiero volver a caminar") cambia con el día y la noche y explica el producto. Las ilustraciones de gente corriendo o meditando son el cliché del sector |
| **Una sola escena memorable** | Todo lo demás es sobrio y ordenado, como en la app |
| **Sin tracking, sin cookies, sin recursos de terceros** | La página debe cumplir lo que promete la app (ver sección 11) |

---

## 3. Qué no debe parecer ni hacer

- Una landing genérica de SaaS: héroe con degradado, tres tarjetas con icono ("Rápido, Seguro, Simple"), logos de clientes, testimonios.
- Métricas inventadas ("+10.000 usuarios"), cuentas regresivas, "lista de espera", banners de cookies.
- Emojis como iconos, ilustraciones de personas meditando, hojas de clipart, lotos, cerebros.
- Glassmorphism, neón, degradados morados, sombras suaves bajo todo.
- Etiquetas en mayúsculas sobre cada título, flechas "→" en cada botón, flecha rebotando para "hacer scroll".
- Cualquier cosa que sugiera bloqueo, vigilancia, gamificación o productividad genérica.
- La insignia "Disponible en Google Play" o el robot de Android: FUGA no está en Play Store. Usar texto: "Para Android".

---

## 4. Stack y estructura

**Astro (sitio estático)**, TypeScript, CSS plano con variables (sin framework de CSS salvo que el proyecto ya lo tenga), JavaScript mínimo escrito a mano.

```
landing/
├─ astro.config.mjs        # site, base, i18n, sitemap
├─ src/
│  ├─ data/release.json    # versión, apk, tamaño, sha256, fecha, enlaces (sección 10)
│  ├─ i18n/{es,en}.json    # TODOS los textos; nada de texto fijo en componentes
│  ├─ layouts/Base.astro   # <head>, script de tema, meta, JSON-LD
│  ├─ components/          # Header, Hero, Escena, Pasos, Telefono, Descarga, Privacidad, Specs, Futuro, Faq, Footer
│  ├─ pages/index.astro    # español (por defecto)
│  ├─ pages/en/index.astro # inglés
│  └─ styles/{tokens,base}.css
├─ public/
│  ├─ fonts/               # Figtree y Fraunces en woff2, autoalojadas
│  ├─ media/               # capturas, video, foto de la etiqueta
│  └─ og/                  # imágenes para compartir
└─ README.md
```

- **Idiomas:** español (predeterminado) e inglés. Los jueces probablemente leen en inglés, así que el inglés no es opcional: los textos viven desde el primer día en `i18n/*.json`. `<html lang>` correcto, `hreflang` entre versiones, selector visible en el encabezado. **No redirigir por idioma del navegador**; como mucho, un aviso discreto ofreciendo el otro idioma.
- **Hosting:** cualquier hosting estático (GitHub Pages, Cloudflare Pages, Netlify, Vercel). Si es GitHub Pages en `usuario.github.io/fuga`, configurar `base: '/fuga'` y usar rutas relativas al `base` para todos los recursos. Verificar la página publicada, no solo el servidor local.
- **Sin Astro islands de React/Vue/Svelte.** Todo se resuelve con HTML, CSS y scripts pequeños.

---

## 5. Tema día / noche

Los tokens son los de `visual-design.md` (Bosque). Día = Bosque claro; noche = Bosque oscuro.

```css
:root, :root[data-tema="dia"] {
  --fondo:#F2F6F3; --superficie:#E7EEE9; --elevada:#FFFFFF; --contorno:#BCCBC4;
  --texto:#11242A; --texto-suave:#4B615C;
  --primario:#2B6A53; --sobre-primario:#FFFFFF;
  --primario-suave:#CFE8DA; --sobre-primario-suave:#12372A;
  --intencion:#5A48A6; --intencion-contenedor:#E4DFF7;
  --cresta-lejana:.20; --cresta-media:.36;
  color-scheme: light;
}
:root[data-tema="noche"] {
  --fondo:#0E1B20; --superficie:#15262C; --elevada:#1D323A; --contorno:#2F4851;
  --texto:#E6EEEA; --texto-suave:#A3B5B1;
  --primario:#8ED1AA; --sobre-primario:#0B1A14;
  --primario-suave:#1F4A3B; --sobre-primario-suave:#CDEFDC;
  --intencion:#BBA9F0; --intencion-contenedor:#2E2750;
  --cresta-lejana:.14; --cresta-media:.26;
  color-scheme: dark;
}
html { transition: background-color .6s ease, color .6s ease; }
@media (prefers-reduced-motion: reduce) { html, * { transition: none !important; animation: none !important; } }
```

### Script de tema (en línea en el `<head>`, antes del primer pintado)

Evita el parpadeo de tema incorrecto. Todo con `try/catch`: `localStorage` puede fallar.

```html
<script is:inline>
  (() => {
    const d = new Date(), h = d.getHours() + d.getMinutes() / 60;
    let guardado = null;
    try { guardado = localStorage.getItem('fuga-tema'); } catch {}   // 'dia' | 'noche' | null (= auto)
    const auto = (h >= 6 && h < 18) ? 'dia' : 'noche';
    const tema = (guardado === 'dia' || guardado === 'noche') ? guardado : auto;
    const r = document.documentElement;
    r.dataset.tema = tema;
    r.dataset.modo = guardado ? 'manual' : 'auto';
    r.dataset.hora = h.toFixed(2);
  })();
</script>
```

- Sin JavaScript, la página se muestra en **día** (el estado predeterminado del CSS).
- Actualizar `<meta name="theme-color">` al cambiar de tema.
- **Control de tema:** tres opciones (Auto, Día, Noche) como grupo de radio accesible en el encabezado. Auto sigue la hora local; las otras fijan la elección en `localStorage` (`fuga-tema`).
- `prefers-color-scheme` **no** manda en modo Auto (la hora manda): hay que documentarlo en el README y el selector manual lo compensa.
- El horario por defecto es de 6:00 a 18:00 = día. No añadir amaneceres ni atardeceres con transiciones propias en esta versión.

---

## 6. Tipografía, espaciado y forma

- **Figtree** para la voz de la página (títulos, cuerpo, botones) y **Fraunces** solo para las frases en la voz de la persona (las intenciones y las citas). Es la misma regla que en la app.
- Autoalojadas en `public/fonts/` (woff2, solo los pesos usados: Figtree 400, 500, 600; Fraunces 400), `font-display: swap`, precarga de las dos más usadas. **Nada de Google Fonts.**
- Escala:

| Uso | Tamaño | Notas |
|---|---|---|
| H1 (hero) | `clamp(2.5rem, 6vw, 4.5rem)` Figtree 600, interlineado 1,05 | Una sola vez por página |
| Frase rotatoria | `clamp(1.5rem, 3vw, 2.25rem)` Fraunces 400 | Voz de la persona |
| H2 | `clamp(1.75rem, 3.5vw, 2.5rem)` Figtree 600 | |
| Cuerpo | 18 px / 28 px, Figtree 400 | Mínimo 16 px en móvil |
| Nota | 14 px | Nunca menos de 13 px |

- Ancho máximo del contenido: **1120 px**; columnas de texto de **65 caracteres** como máximo.
- Rejilla de 4 px. Espaciado entre secciones: `clamp(64px, 10vw, 128px)`. Margen lateral: 20 px en móvil, 32 px en escritorio.
- Formas: botones en píldora de 56 px; superficies de 20 px; marcos de teléfono con radio proporcional. Sin sombras: la profundidad es tonal.
- **Botones:** primario relleno `--primario`; secundario relleno `--primario-suave`; terciario solo texto. **Un solo botón primario por vista** (el de descarga).

---

## 7. La escena del Claro (héroe)

SVG en línea de ancho completo, que sangra a los bordes, con el tema controlado por variables CSS.

- **Altura:** 70 vh en escritorio (mín. 520 px), ~60 vh en móvil.
- **Cielo:** degradado vertical de `--fondo` a una mezcla 55 % `--fondo` / 45 % `--primario-suave`.
- **Tres crestas** de curvas suaves; las dos lejanas en `--primario` con la opacidad de `--cresta-lejana` y `--cresta-media`; la cercana rellena con `--fondo`, de modo que la escena se funde con el contenido que sigue.
- **Disco de luz:** núcleo sólido de 30 px en `--intencion` y resplandor radial del mismo color. Es el mismo violeta del símbolo y significa "lo que me importa a mí".
- **Posición del disco según la hora local** (misma idea que en la app): en día recorre el cielo de izquierda a derecha entre las 6 y las 18 h; en noche hace lo mismo entre las 18 y las 6 h. Fórmula: `t = clamp(horasDesdeInicioDelPeriodo / 12, 0, 1)`; `x = ancho · (0,12 + 0,76·t)`; `y = alto · (0,50 − 0,34·sen(π·t))`.
- **Noche:** 40–50 estrellas pequeñas (radio 1–1,8 px, opacidad 25–70 %), posiciones fijas definidas en el SVG (no aleatorias en cada carga). Opcional (P2): parpadeo muy lento en 5 de ellas.
- **Cambio de tema:** fundido de 600 ms de los colores. El disco no se "teletransporta": se reposiciona con la misma transición.
- **Paralaje (P2, opcional):** las crestas se desplazan como máximo 24 px con el scroll. Desactivado con movimiento reducido.
- La escena es decorativa: `aria-hidden="true"`.

---

## 8. Secciones

Orden fijo. Cada una tiene un solo objetivo.

### 8.0 Encabezado

```
FUGA  [símbolo]      Cómo funciona · Privacidad · Descargar · Próximamente        ◐ Auto/Día/Noche   ES|EN   GitHub
```

- Pegajoso, fondo `--fondo` al 90 % cuando hay scroll (sin desenfoque). Wordmark "FUGA" en Figtree 600 hasta que se apruebe el logo; después, el símbolo + wordmark.
- En móvil: wordmark, selector de tema, botón de menú (hoja inferior o menú desplegable, de al menos 48 px).
- Enlace "Saltar al contenido" como primer elemento enfocable.

### 8.1 Héroe

```
┌───────────────────────────────────────────────────────────────┐
│                                                               │
│  Vuelve a lo que querías hacer.            ┌──────────┐       │
│  (H1)                                      │  teléfono │      │
│                                            │  con la   │      │
│  Quiero volver a caminar                   │  pantalla │      │
│  (frase rotatoria, Fraunces)               │  Inicio   │      │
│                                            │  (mismo   │      │
│  FUGA es una app para Android que nota...  │  tema que │      │
│                                            │  la página)│     │
│  [ Descargar el APK ]  Ver el código       └──────────┘       │
│  Para Android 10 o superior · v0.x · 12 MB                    │
│  ░░░░░░░░░ escena del Claro (cielo + crestas) ░░░░░░░░░       │
└───────────────────────────────────────────────────────────────┘
```

- **Texto (ES):**
  - H1: **Vuelve a lo que querías hacer.**
  - Subtítulo: **FUGA es una app para Android que nota cuando una app se alarga y te invita, sin bloquear nada, a volver a una intención tuya. Puedes anclarla a un lugar real con una etiqueta NFC.**
- **Frase rotatoria** (la intención): aparece bajo el H1 en Fraunces. Las frases cambian según día o noche:

| | Español | English |
|---|---|---|
| Día | Quiero volver a caminar · …a estudiar · …a entrenar · …a llamar a mi mamá · …a cocinar | I want to get back to walking · …to studying · …to working out · …to calling my mom · …to cooking |
| Noche | Quiero volver a leer · …a dormir temprano · …a escribir · …a conversar sin pantallas · …a mirar el cielo | I want to get back to reading · …to sleeping early · …to writing · …to talking without screens · …to looking at the sky |

  Rota cada 4 s con fundido de 300 ms, hasta 6 cambios; luego se detiene. Debe tener un botón "Pausar / Reanudar" accesible (WCAG 2.2.2). Con movimiento reducido, muestra solo la primera, sin rotar. Para lectores de pantalla, un texto estático equivalente ("Una intención: volver a lo que quieres hacer") y `aria-live="off"` en la frase.
- **Teléfono:** marco CSS sencillo (sin imagen de un modelo comercial) con la **captura real de Inicio en el mismo tema que la página** (captura clara en día, oscura en noche; ver sección 9). En móvil va debajo del texto, recortado por la mitad inferior.
- **CTA primario:** "Descargar el APK" (con versión y tamaño reales leídos de `release.json`). Secundario: "Ver el código" (repositorio). Terciario: "Ver la demo" (video).
- Línea de requisitos bajo los botones: **"Para Android 10 o superior"**. Nunca ocultar que es solo Android.

### 8.2 Por qué existe

Tres o cuatro frases, no un sermón. Una cita en Fraunces como pieza central. Tono: sin culpa, sin estadísticas inventadas.

> **ES:** A veces abres una app "solo un momento" y se te va una hora. No es falta de voluntad: esas apps están hechas para eso. FUGA no te regaña ni te bloquea. Te recuerda, con tus propias palabras, a qué querías volver.
>
> **EN:** Sometimes you open an app "just for a minute" and an hour is gone. It isn't a lack of willpower: those apps are built that way. FUGA doesn't scold or block you. It reminds you, in your own words, what you wanted to come back to.

### 8.3 Cómo funciona (la sección clave)

Cuatro pasos. Aquí la numeración sí es legítima: es una secuencia real. Cada paso tiene un teléfono con la captura correspondiente (en el tema actual) y un texto corto.

```
┌────────────────────────────────────────────────────────┐
│  [teléfono: Apps + Intenciones]   1  Elige a qué le     │
│                                      presta atención    │
│                                      FUGA               │
│                                      Marcas las apps... │
├────────────────────────────────────────────────────────┤
│  2  FUGA te invita, no te bloquea   [teléfono:          │
│     Cuando pasas el tiempo que...    Invitación]        │
├────────────────────────────────────────────────────────┤
│  [foto/clip: teléfono sobre la      3  Llega a tu       │
│   etiqueta NFC + anillo animado]       espacio          │
├────────────────────────────────────────────────────────┤
│  4  Empieza un rato                 [teléfono: Rato +   │
│                                      Historial]         │
└────────────────────────────────────────────────────────┘
```

| Paso | ES | EN | Medio |
|---|---|---|---|
| 1 | **Elige a qué le presta atención FUGA.** Marcas las apps que más se te alargan y escribes, con tus palabras, aquello a lo que quieres volver. | **Choose what FUGA pays attention to.** Pick the apps that run long and write, in your own words, what you'd like to come back to. | Capturas de Apps e Intenciones |
| 2 | **FUGA te invita, no te bloquea.** Cuando pasas el tiempo que tú definiste en una de esas apps, llega una invitación discreta con tu intención. Puedes seguir un rato o volver: decides tú. | **FUGA invites you; it never blocks you.** When you reach the time you set in one of those apps, a quiet invitation arrives with your intention. Keep going a while or head back: your call. | Captura de la Invitación y de la notificación |
| 3 | **Llega a tu espacio.** Pega una etiqueta NFC en tu escritorio, tu sillón de lectura o donde quieras. Al acercar el teléfono, FUGA anota tu llegada. | **Arrive at your space.** Stick an NFC tag on your desk, your reading chair, anywhere. Tap your phone and FUGA logs your arrival. | Foto o clip real + anillo animado |
| 4 | **Empieza un rato.** Mide cuánto dura lo que querías hacer. Vuelve a tocar la etiqueta para terminar. Sin metas ni rachas. | **Start a session.** See how long what you wanted to do lasts. Tap the tag again to finish. No goals, no streaks. | Capturas del Rato e Historial |

- Aclaración visible: **"¿No tienes una etiqueta NFC? También puedes empezar un rato a mano."** (verificar que existe en la app antes de afirmarlo).
- Escritorio (P2): disposición pegajosa: un teléfono fijo al lado cambia de captura según el paso visible (con `IntersectionObserver`). Sin JavaScript o con movimiento reducido, los cuatro pasos se muestran apilados.
- **Animación del paso 3 (CSS puro):** el anillo de la Llegada se expande una vez al entrar en el viewport (900 ms, igual que en la app) y queda asentado. Con movimiento reducido, aparece ya asentado.
- Cada captura lleva `alt` descriptivo ("Pantalla Inicio de FUGA con la intención 'Quiero volver a leer' y el estado 'Detección activa'").

### 8.4 Lo que FUGA no es

Una frase de contraste, sin tarjetas: **No bloquea apps. No tiene rachas, puntos ni metas. No te vigila: no tiene permiso de Internet. No pide cuenta ni correo.** (Verificar cada afirmación contra la app antes de publicar.)

### 8.5 Privacidad y permisos

- Titular: **Todo se queda en tu teléfono.**
- Texto: FUGA funciona sin conexión; no tiene permiso de Internet. Tus intenciones, espacios e historial se guardan solo en el teléfono y puedes borrarlos en la app.
- **Cómo comprobarlo:** Ajustes → Apps → FUGA → Permisos (no aparece Internet), y el código está abierto en el repositorio.
- **Tabla de permisos.** Se rellena **leyendo el `AndroidManifest.xml` real**; la siguiente tabla es solo un ejemplo del formato:

| Permiso / acceso | Para qué lo usa FUGA | ¿Obligatorio? |
|---|---|---|
| Acceso al uso de apps | Detectar cuánto llevas en las apps que elegiste | Sí, para las invitaciones |
| Notificaciones | Mostrar la invitación y el rato en curso | Recomendado |
| NFC | Leer las etiquetas de tus espacios | Solo para espacios |
| Lista de apps instaladas | Mostrarte qué apps puedes observar | Sí, para elegir apps |

- Mencionar cualquier otro permiso que aparezca en el manifiesto. Si hay uno que no se justifica en la tabla, se avisa al autor.
- Aclaración sobre la propia landing: **esta página no usa cookies, ni analíticas, ni recursos de terceros.** (Solo guarda en `localStorage` tu preferencia de tema.)

### 8.6 Descargar

Ver sección 10.

### 8.7 Cómo probarla en 2 minutos (para jueces)

Un panel breve, con pasos reales de la app (**verificarlos con la app, no inferirlos**):

1. Instala el APK (ver instrucciones).
2. Concede el acceso al uso de apps y las notificaciones.
3. Escribe una intención y observa una app.
4. Sin etiqueta NFC: empieza un rato a mano desde Inicio.
5. Mira el historial.

Si el umbral mínimo de una app permite una prueba rápida (por ejemplo, 1 minuto), indicarlo. Enlace a la demo en video para quien no tenga un Android a mano.

### 8.8 Especificaciones técnicas

Tabla sobria, con datos reales:

| | |
|---|---|
| Plataforma | Android (minSdk 29: Android 10 o superior) |
| Versión actual | (de `release.json`) |
| Tamaño del APK | (de `release.json`) |
| Idiomas | Español, inglés |
| NFC | Opcional (necesario solo para los espacios) |
| Internet | No lo usa |
| Datos | Locales (Room y DataStore) |
| Stack | Kotlin, Jetpack Compose |
| Arquitectura | Dominio separado de Android |
| Licencia | (preguntar al autor) |

### 8.9 Detrás de FUGA (para desarrolladores y jueces)

Breve y concreto: el stack, la separación del dominio, y **cómo se construyó con Kiro** (specs, archivos de dirección como `visual-design.md` y `rato-spec.md`, lo que se haya usado de verdad: hooks, steering). **Solo afirmar lo que se hizo**: preguntar al autor qué partes se hicieron con Kiro. Enlaces: repositorio, Devpost, video de la demo.

### 8.10 Hacia dónde puede crecer

Encabezado: **Ideas, no promesas.** Lista simple (sin tarjetas con icono):

- **Tiempo lejos:** ver cuánto llevas sin abrir una app, como espejo y no como meta.
- **Planear una intención con un momento del día**, sin casillas ni "vencido".
- **Fricción elegida:** una pausa breve antes de abrir ciertas apps, solo si tú la activas.
- **Una frase de reflexión semanal**, opcional y local.
- **Exportar tus datos** desde el teléfono.
- **Más idiomas.**

Cierre: **¿Qué te serviría a ti?** Enlace a "Abrir un issue" en el repositorio (o correo).

### 8.11 Preguntas frecuentes

Con `<details>/<summary>` (sin JavaScript). **Cada respuesta se verifica contra la app.** Sugeridas:

- ¿Por qué solo Android? (FUGA usa capacidades de Android, como el acceso al uso de apps y la lectura de NFC. Es un proyecto que empieza por ahí.)
- ¿Por qué no está en Play Store? (Es un proyecto de hackathon; se instala desde el APK de la Release.)
- ¿Es seguro instalar un APK? (Cómo verificar la huella SHA-256 y la firma; sección 10.)
- ¿Qué datos guarda? ¿Puedo borrarlos?
- ¿Funciona sin NFC?
- ¿Gasta mucha batería? (Responder solo con lo que se haya medido; si no, decirlo con honestidad.)
- ¿Cómo desinstalo y borro todo?

### 8.12 Contacto y autor (pie de página)

```
Hecha por Camilo · [Desarrollador web y móvil]
Portafolio · GitHub · LinkedIn · Correo · Devpost
Hecha para Kiroween 2026 · Licencia · v0.x
```

- Datos de contacto reales que da el autor (sección 16). Sin formulario: un enlace `mailto:` (no hay backend ni datos que recoger).
- Cierre en voz de la marca, p. ej.: **"Hecha con calma, para volver a lo importante."**

---

## 9. Capturas, medios y animaciones

La landing se ve profesional si las capturas lo son. **Kiro no puede tomarlas: las toma el autor en su teléfono** (con la app ya rediseñada).

### Materiales necesarios

| # | Medio | Cantidad | Notas |
|---|---|---|---|
| 1 | Capturas de pantalla: Inicio, Intenciones, Apps, Espacios, Historial, Invitación, Llegada, Rato en curso, Cierre del rato | 9 pantallas × **2 temas** (claro y oscuro) | Con datos de ejemplo realistas, sin nombres personales ni notificaciones privadas; barra de estado limpia (hora fija, batería llena) |
| 2 | Foto real del teléfono sobre una etiqueta NFC (en un escritorio o una mesa de lectura) | 1 (2 si hay buena luz de día y de noche) | Luz natural, sin marcas |
| 3 | Clip corto de la llegada con NFC y el inicio del rato | 1, de 5 a 8 s | Grabación de pantalla o video del teléfono |
| 4 | Video de demo completo | 1 (lo que se entregue a Devpost) | Se enlaza; no se incrusta |
| 5 | Imagen para compartir (Open Graph) | 1200 × 630 px | Se genera a partir de la escena del Claro |

### Reglas de producción

- **Formato:** capturas en AVIF/WebP con `<picture>`, tamaños explícitos (`width`/`height`) para evitar saltos de diseño, `loading="lazy"` salvo la del héroe.
- **Cambio de tema:** cada captura tiene su variante clara y oscura; se muestra la que coincide con el tema activo de la página.
- **Video de bucle:** `<video muted loop playsinline preload="none" poster="...">`, WebM + MP4, **menos de 3 MB**, sin audio, se reproduce cuando entra en el viewport. Con movimiento reducido, solo el póster con botón de reproducción.
- **Marco del teléfono:** CSS propio, genérico (no un modelo de marca).
- No usar capturas de apps de terceros con su marca reconocible más allá de lo imprescindible (por ejemplo, en "Apps observadas" difuminar o recortar las que no sean necesarias).

---

## 10. Descarga, QR e instalación

### Datos de la Release (`src/data/release.json`)

```json
{
  "version": "",
  "fecha": "",
  "apkUrl": "",
  "releaseUrl": "",
  "repoUrl": "",
  "tamanoMB": 0,
  "sha256": "",
  "minAndroid": "10 (API 29)",
  "demoUrl": "",
  "devpostUrl": ""
}
```

Todos los campos se rellenan con datos reales; mientras falten, el botón se muestra deshabilitado con el texto "Próximamente" y **nunca apunta a un enlace falso**.

### Comportamiento según dispositivo (mejora progresiva)

| Visitante | Qué ve |
|---|---|
| Android | Botón "Descargar el APK" directo + instrucciones de instalación |
| Escritorio | Botón + **código QR** (generado en la compilación con una librería como `qrcode`, SVG en línea) que lleva a la página de la Release, con el texto "Escanéalo con tu Android" |
| iPhone / iPad | Aviso claro: **"FUGA es solo para Android."** + enlace a la demo y al código |
| Sin JavaScript | Todo visible: botón, QR y aviso; sin ocultar nada |

### Instalación (pasos)

1. Descarga el APK desde este botón o desde la Release.
2. Abre el archivo; Android te pedirá permitir instalar apps desde tu navegador o gestor de archivos.
3. Si Play Protect avisa de que es una app desconocida, es porque no está en Play Store. Puedes verificar la huella SHA-256 (abajo) antes de instalar.
4. Abre FUGA y sigue la configuración.

- **Verificación:** mostrar la **huella SHA-256** del APK y una línea con el comando para comprobarla (p. ej. `sha256sum fuga.apk` en Linux/macOS o `Get-FileHash` en Windows). Decir cómo está firmada la app solo si es cierto.
- **No usar** acortadores de enlaces ni redirecciones: el botón apunta directo a la Release.

---

## 11. Privacidad de la landing

- Sin analíticas, sin cookies, sin píxeles, sin fuentes ni scripts externos, sin iframes (no incrustar YouTube; enlazarlo).
- **Única solicitud de red:** los propios recursos de la página. El `Content-Security-Policy` (si el hosting permite cabeceras o con `<meta http-equiv>`) debería limitar `default-src 'self'`.
- `localStorage` solo para `fuga-tema`.
- Los enlaces externos llevan `rel="noopener noreferrer"`.
- Aviso breve en el pie de página: **"Esta página no usa cookies ni analíticas."**

---

## 12. SEO y compartir

- `<title>` de hasta 60 caracteres: **"FUGA: la app para Android que te ayuda a volver a lo importante"**. EN: **"FUGA: an Android app that helps you come back to what matters"**.
- `<meta name="description">` de hasta 155 caracteres, distinto por idioma.
- URL canónica, `hreflang` (es, en, x-default), `sitemap.xml` (`@astrojs/sitemap`) y `robots.txt`.
- **Open Graph y Twitter Card** con la imagen de 1200 × 630 px (escena del Claro, wordmark/símbolo y el texto "Vuelve a lo que querías hacer").
- **Datos estructurados `SoftwareApplication`** (JSON-LD): `name`, `applicationCategory` (por ejemplo `LifestyleApplication`), `operatingSystem: "Android 10+"`, `offers` con precio 0, `downloadUrl` (la Release), `author`, `inLanguage`. Solo con datos reales.
- Favicon e iconos: a partir del símbolo cuando se apruebe el logo (SVG + PNG 32/180/512). Mientras tanto, favicon de texto provisional.
- Una sola etiqueta `<h1>`; jerarquía de encabezados sin saltos; textos alternativos descriptivos; enlaces con texto claro (no "haz clic aquí").
- **Repositorio:** poner la URL de la landing en el campo "Website" de GitHub y subir una imagen de vista previa social (1280 × 640 px). Enlazar la landing desde el README y desde Devpost.

---

## 13. Accesibilidad

- Cumplir WCAG 2.2 nivel AA. Contraste: 4,5:1 en texto, 3:1 en componentes, en día y en noche.
- Estructura semántica: `header`, `nav`, `main`, `section` con encabezado, `footer`. Enlace "Saltar al contenido".
- Foco visible (anillo de 2 px en `--primario`, con separación). Todo operable con teclado, incluido el selector de tema, el idioma, la pausa de la frase rotatoria y el menú.
- Objetivos táctiles de **al menos 48 × 48 px**.
- El selector de tema es un grupo de radio con etiquetas ("Automático por hora", "Día", "Noche").
- **Movimiento reducido:** sin rotación, sin paralaje, sin parpadeo de estrellas, sin animación del anillo, video sin reproducción automática.
- Ningún contenido depende solo del color. Ningún destello. Ningún audio.
- Probar a zoom del 200 % y con tamaño de texto del navegador ampliado: sin pérdida de contenido ni scroll horizontal.
- Probar con lector de pantalla (TalkBack en móvil, NVDA o VoiceOver en escritorio).

---

## 14. Rendimiento

| Métrica | Objetivo |
|---|---|
| Lighthouse (Rendimiento, Accesibilidad, Buenas prácticas, SEO) | ≥ 95 en móvil |
| LCP | < 2,0 s en 4G simulada |
| CLS | < 0,05 |
| JavaScript total | < 15 KB comprimido |
| Peso inicial (sin el video) | < 600 KB |

- Fuentes: solo los pesos usados, precarga de dos.
- Imágenes: componente `<Image>` de Astro, AVIF/WebP, tamaños responsivos, dimensiones declaradas.
- La escena es un SVG en línea (unos pocos KB), sin imágenes.
- El video no se carga hasta que se acerca al viewport.

---

## 15. Voz y vocabulario

Los de `visual-design.md` sección 12: tono tranquilo, segunda persona, sin exclamaciones, sin emojis, sentence case. Vocabulario: intención, espacio, invitación, llegada, rato (EN: intention, space, invitation, arrival, session).

- **Nunca:** bloquear, restringir, límite, tiempo de pantalla, racha, logro, puntos, adicción, debes. Esto incluye los textos del SEO y de Devpost.
- Todo texto de la página en `i18n/es.json` y `i18n/en.json`. Si Kiro traduce una cadena, la traducción respeta este vocabulario.

---

## 16. Datos y materiales que debe dar el autor

Kiro debe **preguntar por estos datos** antes de rellenar los huecos; no los inventa.

| Dato | Estado |
|---|---|
| URL del repositorio (público antes de publicar la landing) | Pendiente |
| URL de la Release y del APK; versión, fecha, tamaño y SHA-256 | Pendiente |
| URL del video de la demo y de Devpost | Pendiente |
| Capturas (9 × 2 temas), foto de la etiqueta NFC, clip corto | Pendiente |
| Decisión del logo (`branding/`) | Pendiente |
| Licencia del proyecto | Pendiente |
| Nombre a mostrar, descripción corta, portafolio, GitHub, LinkedIn, correo | Pendiente |
| Qué partes se hicieron con Kiro (para 8.9) | Pendiente |
| Dominio propio, si lo hay | Opcional |

> **Aviso importante:** hoy el repositorio es privado. **Debe ser público y la Release debe existir antes de publicar la landing**; si no, el botón de descarga y el enlace al código darán error 404 justo cuando los jueces los prueben.

---

## 17. Plan de trabajo

Si la entrega sigue siendo el viernes 4 de diciembre, quedan unos dos días. El plan está pensado para eso.

| Cuándo | Prioridad | Entregable |
|---|---|---|
| **Hoy (miércoles)** | **P0: la base** | Proyecto Astro, tokens y tema día/noche con el selector, encabezado y pie, héroe con la escena y la frase rotatoria, sección de descarga con `release.json` (con datos reales o botón "Próximamente"), publicación de una vista previa |
| **Jueves** | **P1: el contenido** | Cómo funciona con las capturas reales, privacidad y permisos (leídos del manifiesto), especificaciones, ideas futuras, FAQ, versión en inglés, SEO, imagen para compartir, QR |
| **Viernes (mañana)** | **Pruebas y cierre** | Lighthouse, accesibilidad (teclado, lector de pantalla, zoom), prueba en un Android real, enlace desde el README y Devpost, ajustes |
| Si sobra tiempo | **P2** | Teléfono pegajoso por pasos, paralaje, estrellas con parpadeo, clip de video, dominio propio |

**Línea de corte** (recortar en este orden): paralaje y estrellas animadas, teléfono pegajoso, video de bucle, sección "Detrás de FUGA" ampliada, FAQ extendido. **No recortar:** el botón de descarga, la explicación de los 4 pasos con capturas, el inglés, la privacidad y los datos de contacto.

---

## 18. Prompt para el agente

```
Construye la landing de FUGA siguiendo landing-design.md, visual-design.md
y rato-spec.md.

Restricciones:
- Astro estático, TypeScript, CSS plano con variables. Sin frameworks de UI.
- Textos solo en src/i18n/es.json y en.json; español por defecto e inglés
  en /en/.
- Sin analíticas, cookies, fuentes ni scripts externos. Fuentes autoalojadas.
- Tema día/noche según la hora local del navegador, con selector manual
  (Auto, Día, Noche) y script en el <head> que evita el parpadeo.
- Movimiento reducido respetado en todo. Contraste AA. Objetivos de 48 px.
- NO inventes datos: versión, tamaño, SHA-256, enlaces, permisos, contacto,
  métricas. Lee los permisos del AndroidManifest.xml y las afirmaciones sobre
  la app del código. Lo que falte, pregúntamelo (sección 16).
- Si falta un enlace o el APK, el botón se muestra deshabilitado como
  "Próximamente", nunca con un enlace falso.
- No uses la insignia de Google Play ni el robot de Android.

Empieza por el plan P0 de la sección 17. Al terminar P0, detente, muéstrame
la vista previa y espera mi revisión antes de continuar con P1.
```

---

## 19. Criterios de aceptación

- [ ] En los primeros 5 segundos se entiende qué es FUGA, que es solo para Android y dónde descargarla.
- [ ] El cielo y el tema siguen la hora local del visitante; el selector manual permite ver día y noche.
- [ ] El tema se aplica sin parpadeo y se conserva al recargar.
- [ ] La escena del Claro cambia de colores y de posición del disco con el tema.
- [ ] Los cuatro pasos se explican con capturas reales en el tema activo.
- [ ] El botón de descarga lleva a la Release real; en escritorio hay un QR; en iPhone se avisa de que es solo Android.
- [ ] La huella SHA-256 del APK es visible y correcta.
- [ ] La tabla de permisos coincide con el `AndroidManifest.xml`.
- [ ] Hay una sección de ideas futuras, FAQ y datos de contacto reales.
- [ ] Versión en español y en inglés, con `hreflang`.
- [ ] Sin cookies, analíticas ni solicitudes a terceros (verificado en la pestaña Red).
- [ ] Lighthouse ≥ 95 en móvil; sin scroll horizontal a 320 px de ancho.
- [ ] Probada con teclado, TalkBack y a zoom del 200 %.
- [ ] Probada en un Android real, en día y en noche.
- [ ] Sin métricas, testimonios ni datos inventados.
- [ ] La landing está enlazada desde el README, el campo "Website" de GitHub y Devpost.
