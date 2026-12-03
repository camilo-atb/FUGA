import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { distCss } from './helpers/dist-css.mjs';

// Cuerpos de las reglas cuyo selector es exactamente `sel` (CSS minificado; sin anidar).
const bodiesOf = (css, sel) =>
  [...css.matchAll(/([^{}]+)\{([^{}]*)\}/g)]
    .filter((m) => m[1].trim().split(',').map((s) => s.trim()).includes(sel))
    .map((m) => m[2]);

test('D-L8: el héroe y la cresta cercana usan --fondo y la sección siguiente continúa sin corte', () => {
  const css = distCss();
  const hero = bodiesOf(css, '.hero').join(';');
  assert.match(hero, /background:\s*var\(--fondo\)/);
  assert.ok(!/border|box-shadow|margin-block-end:\s*-|margin-bottom:\s*-/.test(hero), 'héroe sin borde, sombra ni margen negativo');
  const cercana = bodiesOf(css, '.cresta-cercana').join(';');
  assert.match(cercana, /fill:\s*var\(--fondo\)/);
  const siguiente = bodiesOf(css, '.hero+.seccion').join(';');
  assert.match(siguiente, /padding-block-start:/, 'espaciado mínimo tras el héroe');
  assert.ok(!/border|box-shadow|margin[^;]*:\s*-|background/.test(siguiente), 'sin línea, sombra, margen negativo ni fondo propio');
  const seccion = bodiesOf(css, '.seccion').join(';');
  assert.ok(!/border|box-shadow|background/.test(seccion), '.seccion sin borde, sombra ni fondo propio');
});

test('D-L8: la sección que sigue al héroe es una .seccion sin borde ni separador', () => {
  for (const f of ['index.html', 'en/index.html']) {
    const html = readFileSync(new URL(`../dist/${f}`, import.meta.url), 'utf8');
    const i = html.indexOf('</section>', html.indexOf('id="hero"'));
    const sig = html.slice(i, i + 400);
    assert.match(sig, /^<\/section>\s*<section class="seccion[^"]*"/, f);
    assert.ok(!/<hr\b|border/.test(sig), f);
  }
});
