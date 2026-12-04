import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss, ruleBodies } from './helpers/dist-css.mjs';

// D-L9 / tarea 18.2: Separador_Crestas sobre dist/ (Requisito 23.1, 23.3, 23.4, 23.8).
const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = readFileSync(here(`../dist/${file}`), 'utf8');
  const d = dicts[lang];
  const seps = [...html.matchAll(/<svg\b[^>]*class="claro-sep"[\s\S]*?<\/svg>/g)].map((m) => m[0]);

  test(`${file}: a lo sumo tres svg.claro-sep, y exactamente dos aquí`, () => {
    assert.ok(seps.length <= 3, `hay ${seps.length} separadores (máximo 3)`);
    assert.equal(seps.length, 2, 'uno entre Qué es y Cómo funciona, otro entre Cómo funciona y Privacidad');
  });

  test(`${file}: cada separador es decorativo, un solo <path>, sin degradado ni animación, ≤600 bytes`, () => {
    for (const svg of seps) {
      assert.match(svg, /aria-hidden="true"/);
      assert.equal((svg.match(/<path\b/g) ?? []).length, 1, 'un único <path>');
      assert.ok(!/gradient/i.test(svg), 'sin degradado');
      assert.ok(!/<animate|@keyframes|animation/i.test(svg), 'sin animación');
      assert.ok(!/<title|<desc|<metadata/i.test(svg), 'sin metadatos');
      assert.ok(Buffer.byteLength(svg, 'utf8') <= 600, `pesa ${Buffer.byteLength(svg, 'utf8')} bytes`);
    }
  });

  test(`${file}: los separadores están entre secciones textuales, nunca en el héroe ni el pie`, () => {
    for (const svg of seps) {
      const i = html.indexOf(svg);
      const antes = html.slice(0, i).replace(/(?:\s*<script\b[^>]*>[\s\S]*?<\/script>)+\s*$/i, '');
      const despues = html.slice(i + svg.length);
      assert.match(antes.trimEnd().slice(-20), /<\/section>$/, 'sigue a un </section>');
      assert.match(despues, /^\s*<section\b/, 'precede a un <section>');
      // Nunca dentro del pie.
      const enPie = antes.lastIndexOf('<footer') > antes.lastIndexOf('</footer>');
      assert.ok(!enPie, 'no está dentro del pie');
    }
  });

  test(`${file}: están entre Qué es↔Cómo funciona y Cómo funciona↔Privacidad`, () => {
    const posWhat = html.indexOf(`id="${d.anchors.what}"`);
    const posHow = html.indexOf(`id="${d.anchors.how}"`);
    const posPriv = html.indexOf(`id="${d.anchors.privacy}"`);
    // Los dos separadores son HTML idéntico: se buscan en orden, cada uno tras el anterior.
    const re = /<svg\b[^>]*class="claro-sep"[\s\S]*?<\/svg>/g;
    const posSeps = [...html.matchAll(re)].map((m) => m.index);
    assert.ok(posSeps[0] > posWhat && posSeps[0] < posHow, 'el primero entre Qué es y Cómo funciona');
    assert.ok(posSeps[1] > posHow && posSeps[1] < posPriv, 'el segundo entre Cómo funciona y Privacidad');
  });
}

test('el separador usa --primario a la opacidad --cresta-lejana, sin degradado', () => {
  const css = distCss();
  const bodies = ruleBodies(css, '.claro-sep path');
  assert.ok(bodies.length >= 1, 'hay una regla .claro-sep path');
  const body = bodies.join(' ');
  assert.match(body, /fill:\s*var\(--primario\)/);
  assert.match(body, /fill-opacity:\s*var\(--cresta-lejana\)/);
  // Altura 32 a 48 px por clamp.
  const alto = ruleBodies(css, '.claro-sep').join(' ');
  assert.match(alto, /height:\s*clamp\(\s*32px\s*,[^,]+,\s*48px\s*\)/);
});
