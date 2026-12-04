import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss, ruleBodies } from './helpers/dist-css.mjs';

// Revisión de semántica y accesibilidad automatizable sobre dist/ (tarea 23; R14.x, R19.6, R19.17).
// Consolida en un solo lugar las invariantes de estructura que una revisión técnica debe poder repetir:
// jerarquía de encabezados, landmarks, etiquetas de referencia, aria-current del paso, details/summary,
// objetivos táctiles de 48 px, foco visible y estado estático con prefers-reduced-motion.
// No simula un lector de pantalla ni un dispositivo real: esas revisiones quedan "no verificada" en el README.

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };

const pages = [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
];

// Elimina los atributos de alcance de Astro para que las expresiones sean legibles.
const strip = (s) => s.replace(/ data-astro-cid-[a-z0-9]+/g, '');
const readPage = (file) => strip(readFileSync(here(`../dist/${file}`), 'utf8'));

for (const [file, lang] of pages) {
  const html = readPage(file);
  const d = dicts[lang];

  test(`${file}: un único <h1> y <main> por página`, () => {
    assert.equal((html.match(/<h1\b/g) ?? []).length, 1, 'exactamente un h1');
    assert.equal((html.match(/<main\b/g) ?? []).length, 1, 'exactamente un main');
    assert.equal((html.match(/<footer\b/g) ?? []).length, 1, 'exactamente un footer');
    assert.equal((html.match(/<header\b/g) ?? []).length, 1, 'exactamente un header');
  });

  test(`${file}: jerarquía de encabezados sin saltos (h1 → h2 → h3, nunca de h1 a h3)`, () => {
    const levels = [...html.matchAll(/<h([1-6])\b/g)].map((m) => Number(m[1]));
    assert.ok(levels.length > 0, 'hay encabezados');
    assert.equal(levels[0], 1, 'el primer encabezado es h1');
    for (let i = 1; i < levels.length; i++) {
      // Un encabezado puede bajar de nivel sin límite, pero solo puede subir de a un nivel.
      assert.ok(levels[i] <= levels[i - 1] + 1, `salto de h${levels[i - 1]} a h${levels[i]} en la posición ${i}`);
    }
    // El documento no debe usar h4, h5 ni h6 (la profundidad real llega a h3).
    assert.ok(!levels.some((n) => n > 3), 'no hay encabezados por debajo de h3');
  });

  test(`${file}: cada <section> tiene id y aria-labelledby que apunta a un encabezado existente`, () => {
    const secs = [...html.matchAll(/<section\b[^>]*>/g)].map((m) => m[0]);
    assert.ok(secs.length >= 8, `hay varias secciones (${secs.length})`);
    for (const s of secs) {
      const id = /id="([^"]+)"/.exec(s)?.[1];
      const labelled = /aria-labelledby="([^"]+)"/.exec(s)?.[1];
      assert.ok(id, `la sección tiene id: ${s}`);
      assert.ok(labelled, `la sección ${id} tiene aria-labelledby`);
      // El id referenciado existe como atributo id de un encabezado.
      assert.match(html, new RegExp(`<h[1-6]\\b[^>]*id="${labelled}"`), `existe el encabezado #${labelled}`);
    }
  });

  test(`${file}: landmark de navegación con nombre accesible`, () => {
    const navs = [...html.matchAll(/<nav\b[^>]*>/g)].map((m) => m[0]);
    assert.ok(navs.length >= 1, 'hay al menos un <nav>');
    for (const n of navs) {
      assert.ok(/aria-label(?:ledby)?="[^"]+"/.test(n), `el <nav> tiene nombre accesible: ${n}`);
    }
    // El nav principal del pie lleva la etiqueta del diccionario.
    assert.ok(html.includes(`aria-label="${d.nav.label}"`), 'el nav usa la etiqueta del diccionario');
  });

  test(`${file}: enlace "Saltar al contenido" apunta al <main> y es el primer enlace`, () => {
    const skip = /<a\b[^>]*class="skip-link"[^>]*>/.exec(html)?.[0] ?? '';
    assert.ok(skip, 'existe el enlace de salto');
    assert.match(skip, /href="#contenido"/, 'apunta al id del main');
    assert.match(html, /<main\b[^>]*id="contenido"/, 'el main tiene ese id');
    assert.ok(html.includes(`>${d.skip}<`), 'el texto es el del diccionario');
  });

  test(`${file}: "Cómo funciona" marca exactamente un paso con aria-current="step" (no solo por color)`, () => {
    const sec = new RegExp(`<section\\b[^>]*id="${d.anchors.how}"[\\s\\S]*?</section>`).exec(html)?.[0] ?? '';
    assert.ok(sec, 'existe la sección de pasos');
    assert.equal((sec.match(/aria-current="step"/g) ?? []).length, 1, 'un solo paso activo en el HTML estático');
    // El estado accesible no depende del color: cada paso expone "Paso N de 4".
    for (let n = 1; n <= 4; n++) {
      const texto = d.how.stepOf.replace('{n}', String(n)).replace('{total}', '4');
      assert.ok(sec.includes(texto), `expone el texto "${texto}"`);
    }
    // Los nodos decorativos de la línea de recorrido están ocultos para la tecnología de asistencia.
    const nodos = [...sec.matchAll(/<span class="paso__nodo"[^>]*>/g)].map((m) => m[0]);
    assert.equal(nodos.length, 4, 'cuatro nodos');
    for (const nodo of nodos) assert.match(nodo, /aria-hidden="true"/);
  });

  test(`${file}: preguntas frecuentes con <details>/<summary> accesibles y sin trampa de color`, () => {
    const sec = new RegExp(`<section\\b[^>]*id="${d.anchors.faq}"[\\s\\S]*?</section>`).exec(html)?.[0] ?? '';
    const items = [...sec.matchAll(/<details\b[\s\S]*?<\/details>/g)].map((m) => m[0]);
    assert.equal(items.length, 6, 'seis preguntas con <details>');
    for (const it of items) {
      assert.match(it, /<summary\b/, 'cada <details> tiene <summary>');
      // El resumen es enfocable de forma nativa; no se le quita el rol con tabindex negativo.
      assert.ok(!/<summary\b[^>]*tabindex="-1"/.test(it), 'el summary conserva el foco nativo');
    }
  });

  test(`${file}: el idioma del documento y del selector de idioma están declarados`, () => {
    assert.match(html, new RegExp(`<html lang="${lang}"`), 'lang del documento');
    // El selector de idioma nombra el idioma de destino con su propio atributo lang y una etiqueta accesible.
    assert.match(html, new RegExp(`lang="${d.lang.targetLang}"`), 'opción de idioma con su lang');
    assert.ok(html.includes(`aria-label="${d.lang.switchLabel}"`), 'el selector de idioma tiene nombre accesible');
  });
}

// --- Invariantes de CSS que respaldan la accesibilidad (no dependen del idioma) ---

test('CSS: foco visible con anillo de 2 px en --primario y separación de 2 px', () => {
  const css = distCss();
  const cuerpos = ruleBodies(css, ':focus-visible');
  assert.ok(cuerpos.length >= 1, 'hay una regla :focus-visible');
  const unido = cuerpos.join(' ');
  assert.match(unido, /outline:\s*2px solid var\(--primario\)/);
  assert.match(unido, /outline-offset:\s*2px/);
});

test('CSS: los botones ofrecen un objetivo táctil de al menos 48 px', () => {
  const css = distCss();
  const btn = ruleBodies(css, '.btn').join(' ');
  assert.match(btn, /min-height:\s*56px/, 'botón de 56 px de alto');
  assert.match(btn, /min-width:\s*48px/, 'botón de 48 px de ancho mínimo');
  const terciario = ruleBodies(css, '.btn--terciario').join(' ');
  assert.match(terciario, /min-height:\s*48px/, 'botón terciario de 48 px de alto');
});

test('CSS: prefers-reduced-motion deja un estado estático (duraciones y animaciones a 0)', () => {
  const css = distCss();
  const bloque = /@media\s*\(prefers-reduced-motion:\s*reduce\)\s*\{([\s\S]*?\}\s*)\}/.exec(css)?.[1] ?? '';
  assert.ok(bloque, 'existe el bloque de movimiento reducido');
  // El minificador normaliza 0ms a 0s; ambas son duración cero.
  assert.match(bloque, /transition-duration:\s*0m?s\s*!important/);
  assert.match(bloque, /animation-duration:\s*0m?s\s*!important/);
  // La landing no debe traer animaciones continuas: sin @keyframes en el CSS compilado.
  assert.ok(!/@keyframes/.test(css), 'sin @keyframes en el CSS compilado');
});

test('CSS: el módulo de la frase rotatoria respeta prefers-reduced-motion (estado estático)', () => {
  const dir = here('../dist/_astro');
  const js = readdirSync(dir)
    .filter((f) => f.endsWith('.js'))
    .map((f) => readFileSync(`${dir}/${f}`, 'utf8'));
  const frase = js.filter((s) => s.includes('data-rotatoria'));
  assert.equal(frase.length, 1, 'un solo archivo con la lógica de la frase');
  assert.ok(frase[0].includes('prefers-reduced-motion'), 'la rotación consulta el movimiento reducido');
});
