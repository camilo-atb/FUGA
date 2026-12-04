import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

// D-L9 / tarea 22: secciones extra (probarla, especificaciones, preguntas, detrás de FUGA, futuro)
// y metadatos (Open Graph/Twitter, JSON-LD). Sobre dist/.
const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const decode = (s) => s.replace(/&#39;|&#x27;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, '&');

const sectionOf = (html, id) => new RegExp(`<section\\b[^>]*id="${id}"[\\s\\S]*?</section>`).exec(html)?.[0] ?? '';

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = decode(readFileSync(here(`../dist/${file}`), 'utf8'));
  const d = dicts[lang];

  test(`${file}: "Cómo probarla en 2 minutos" tiene cuatro pasos ordenados (22.1)`, () => {
    const sec = sectionOf(html, d.anchors.try);
    assert.ok(sec, 'existe la sección probarla');
    assert.ok(sec.includes(d.try.title));
    const ol = /<ol\b[\s\S]*?<\/ol>/.exec(sec)?.[0] ?? '';
    assert.equal((ol.match(/<li\b/g) ?? []).length, 4, 'cuatro pasos');
    for (const k of ['step1', 'step2', 'step3', 'step4']) assert.ok(sec.includes(d.try[k]), `falta ${k}`);
  });

  test(`${file}: la tabla de especificaciones solo muestra hechos (sin versión ni tamaño sin Release) (22.3)`, () => {
    const sec = sectionOf(html, d.anchors.specs);
    assert.ok(sec, 'existe la sección especificaciones');
    assert.ok(sec.includes(d.specs.androidLabel) && sec.includes(d.specs.permissionsLabel));
    assert.ok(sec.includes(d.specs.storageLabel) && sec.includes(d.specs.networkLabel));
    // Android mínimo muestra la versión 10 derivada de minAndroid.
    assert.ok(/\b10\b/.test(sec), 'Android mínimo 10');
    // Sin datos de Release: no aparecen las filas de versión ni tamaño.
    assert.ok(!sec.includes(d.specs.versionLabel), 'sin fila de versión mientras no haya Release');
    assert.ok(!sec.includes(d.specs.sizeLabel), 'sin fila de tamaño mientras no haya Release');
    assert.ok(!/\bMB\b/.test(sec), 'sin tamaño inventado');
  });

  test(`${file}: las preguntas frecuentes usan <details>/<summary> accesibles (22.2)`, () => {
    const sec = sectionOf(html, d.anchors.faq);
    assert.ok(sec, 'existe la sección preguntas');
    const items = [...sec.matchAll(/<details\b[\s\S]*?<\/details>/g)].map((m) => m[0]);
    assert.equal(items.length, 6, 'seis preguntas');
    for (const it of items) assert.match(it, /<summary\b/, 'cada pregunta tiene <summary>');
    for (let n = 1; n <= 6; n++) {
      assert.ok(sec.includes(d.faq[`q${n}`]), `falta la pregunta ${n}`);
      assert.ok(sec.includes(d.faq[`a${n}`]), `falta la respuesta ${n}`);
    }
    // Sin JavaScript adicional: no hay <script> dentro de la sección.
    assert.ok(!/<script\b/.test(sec), 'el acordeón no necesita JavaScript');
  });

  test(`${file}: "Detrás de FUGA" es factual y sin logo de Kiro ni métricas (22.4)`, () => {
    const sec = sectionOf(html, d.anchors.behind);
    assert.ok(sec, 'existe la sección detrás');
    assert.ok(sec.includes(d.behind.intro));
    for (const k of ['point1', 'point2', 'point3']) assert.ok(sec.includes(d.behind[k]), `falta ${k}`);
    assert.ok(!/<img\b/.test(sec), 'sin logo ni imágenes');
    assert.ok(!/\d+\s*%/.test(sec), 'sin métricas inventadas');
  });

  test(`${file}: "Hacia dónde puede crecer" no incluye planear con un momento del día (C7, 22.5)`, () => {
    const sec = sectionOf(html, d.anchors.roadmap);
    assert.ok(sec, 'existe la sección futuro');
    for (const k of ['idea1', 'idea2', 'idea3']) assert.ok(sec.includes(d.roadmap[k]), `falta ${k}`);
    assert.ok(!/momento del día|time of day|hora del día/i.test(sec), 'no promete planear con un momento del día');
  });

  test(`${file}: Open Graph y Twitter sin URL absoluta (no hay site) (22.7)`, () => {
    assert.match(html, /<meta\s+property="og:title"\s+content="[^"]+"/);
    assert.match(html, /<meta\s+property="og:description"\s+content="[^"]+"/);
    assert.match(html, /<meta\s+property="og:type"\s+content="website"/);
    assert.match(html, /<meta\s+name="twitter:card"\s+content="summary"/);
    assert.ok(!/property="og:url"/.test(html), 'sin og:url mientras no haya site');
    assert.ok(!/property="og:image"/.test(html), 'sin og:image mientras no haya imagen OG');
  });

  test(`${file}: sin datos estructurados mientras falten datos reales de la Release (22.9)`, () => {
    assert.ok(!/application\/ld\+json/.test(html), 'JSON-LD solo con datos reales');
  });
}
