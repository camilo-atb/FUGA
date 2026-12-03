import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { compareSymbol, compareGeometry, extractPaths } from '../src/lib/symbol.ts';

const branding = (f) => readFileSync(fileURLToPath(new URL(`../../branding/${f}`, import.meta.url)), 'utf8');
const dual = branding('fuga-symbol.svg');
const mono = branding('fuga-symbol-mono.svg');

test('un SVG comparado consigo mismo es idéntico', () => {
  assert.equal(compareSymbol(dual, dual), 'idéntico');
  assert.equal(compareSymbol(mono, mono), 'idéntico');
});

test('el cambio de un carácter da "diferente"', () => {
  assert.equal(compareSymbol(dual, dual.replace('M25 27', 'M25 28')), 'diferente');
  assert.equal(compareSymbol(dual, mono), 'diferente');
});

test('los SVG de branding tienen tres rutas', () => {
  assert.equal(extractPaths(dual).length, 3);
  assert.equal(extractPaths(mono).length, 3);
});

test('la copia monocroma de día solo puede diferir en la tinta var(--primario)', () => {
  const copia = mono.replaceAll('#8ED1AA', 'var(--primario)');
  assert.equal(compareGeometry(mono, copia).identical, false);
  assert.equal(compareGeometry(mono, copia, { 'var(--primario)': '#8ED1AA' }).identical, true);
});

test('un cambio en la geometría de la copia se detecta aun con la tinta permitida', () => {
  const copia = mono.replaceAll('#8ED1AA', 'var(--primario)').replace('M25 27', 'M25 28');
  const r = compareGeometry(mono, copia, { 'var(--primario)': '#8ED1AA' });
  assert.equal(r.identical, false);
  assert.match(r.differences[0], /ruta 1: la geometría/);
});

// --- Tarea 9.1: copias del símbolo en la Landing contra branding/ ---
import { SYMBOL_PATHS } from '../src/lib/symbol-paths.ts';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const MONO_INK = { 'var(--primario)': '#8ED1AA' };

test('symbol-paths.ts reproduce la geometría y las tintas de branding/fuga-symbol.svg', () => {
  const svg = `<svg>${SYMBOL_PATHS.map((p) => `<path fill="${p.dual}" d="${p.d}"/>`).join('')}</svg>`;
  const r = compareGeometry(dual, svg);
  assert.deepEqual(r.differences, []);
  // La variante monocroma de branding usa una sola tinta; su geometría es la misma.
  assert.deepEqual(compareGeometry(mono, svg.replaceAll(/fill="#[0-9A-F]{6}"/gi, 'fill="#8ED1AA"')).differences, []);
});

test('public/favicon.svg: fondo sólido #0E1B20, símbolo de dos tintas con la misma geometría y ≤70 % del lado', () => {
  const fav = readFileSync(here('../public/favicon.svg'), 'utf8');
  assert.match(fav, /<rect\b[^>]*\bwidth="96"[^>]*\bheight="96"[^>]*\bfill="#0E1B20"/i, 'rect de fondo sólido');
  assert.ok(!/opacity|<mask|<clipPath|filter=/.test(fav), 'sin transparencias ni filtros');
  const r = compareGeometry(dual, fav);
  assert.deepEqual(r.differences, []);
  const scale = Number(/scale\(([\d.]+)\)/.exec(fav)?.[1]);
  assert.ok(scale > 0 && scale <= 0.7, `escala ${scale}`);
  // Centrado: translate = (96 - 96·escala) / 2 en ambos ejes.
  const tr = /translate\(([\d.]+)[ ,]+([\d.]+)\)/.exec(fav);
  assert.ok(tr, 'translate presente');
  assert.ok(Math.abs(Number(tr[1]) - (96 - 96 * scale) / 2) < 0.01);
  assert.ok(Math.abs(Number(tr[2]) - (96 - 96 * scale) / 2) < 0.01);
});

for (const file of ['index.html', 'en/index.html']) {
  const html = readFileSync(here(`../dist/${file}`), 'utf8');
  const svgs = [...html.matchAll(/<svg\b[^>]*\bclass="simbolo simbolo--(noche|dia)[^"]*"[^>]*>[\s\S]*?<\/svg>/g)];

  test(`${file}: el símbolo de noche (dos tintas) es idéntico a branding/fuga-symbol.svg`, () => {
    const noche = svgs.filter((m) => m[1] === 'noche');
    assert.ok(noche.length >= 1);
    for (const m of noche) assert.deepEqual(compareGeometry(dual, m[0]).differences, []);
  });

  test(`${file}: el símbolo de día es el monocromo con var(--primario) como única tinta`, () => {
    const dia = svgs.filter((m) => m[1] === 'dia');
    assert.ok(dia.length >= 1);
    for (const m of dia) assert.deepEqual(compareGeometry(mono, m[0], MONO_INK).differences, []);
  });

  test(`${file}: cada símbolo es decorativo (aria-hidden) y sin efectos prohibidos`, () => {
    for (const m of svgs) {
      assert.match(m[0], /aria-hidden="true"/);
      assert.ok(!/filter|<text|transform=|<linearGradient|<radialGradient|stroke=/.test(m[0]));
    }
  });

  test(`${file}: no se usa el concepto fuga-mark-concept.png`, () => {
    assert.ok(!html.includes('fuga-mark-concept'));
  });
}
