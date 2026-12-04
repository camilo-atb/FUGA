import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { CRESTAS, scaledCrests } from '../src/lib/crests.ts';

// D-L9 / tarea 18.1: Claro_Reprise sobre dist/ (Requisito 23.1, 23.2, 23.4, 23.8, 23.9, 5.19).
const here = (p) => fileURLToPath(new URL(p, import.meta.url));

/** Pares x,y de una ruta SVG (comandos M/C/L). */
function points(d) {
  return [...d.matchAll(/(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)/g)].map((m) => [Number(m[1]), Number(m[2])]);
}

const REPRISE_HEIGHT = 280;

for (const file of ['index.html', 'en/index.html']) {
  const html = readFileSync(here(`../dist/${file}`), 'utf8');
  const escenas = [...html.matchAll(/<svg\b[^>]*class="claro-scene"/g)];
  const reprises = [...html.matchAll(/<svg\b[^>]*class="claro-reprise"[\s\S]*?<\/svg>/g)].map((m) => m[0]);

  test(`${file}: un único svg.claro-scene y como máximo una svg.claro-reprise`, () => {
    assert.equal(escenas.length, 1, 'solo la escena del héroe es claro-scene');
    assert.ok(reprises.length <= 1, `hay ${reprises.length} svg.claro-reprise (máximo 1)`);
    assert.equal(reprises.length, 1, 'la reprise está presente (tarea 18.1)');
  });

  test(`${file}: la reprise precede de inmediato a la sección Descargar`, () => {
    const svg = reprises[0];
    const after = html.slice(html.indexOf(svg) + svg.length);
    const next = /^\s*<[a-z][\w-]*\b[^>]*>/i.exec(after)?.[0] ?? '';
    assert.match(next, /<section\b[^>]*\bid="(descargar|download)"/, 'tras la reprise viene #descargar');
  });

  test(`${file}: la reprise es decorativa, sin metadatos, degradados, texto, estrellas ni arco`, () => {
    const svg = reprises[0];
    assert.match(svg, /aria-hidden="true"/);
    assert.ok(!/<title|<desc|<metadata/i.test(svg), 'sin <title>/<desc>/<metadata>');
    assert.ok(!/gradient/i.test(svg), 'sin degradados');
    assert.ok(!/claro-arc|reprise-arc/.test(svg), 'sin arco');
    assert.ok(!/<text\b/i.test(svg), 'sin texto');
    // Estrellas: la escena tiene decenas de <circle>; la reprise solo el disco (un <circle>).
    assert.equal((svg.match(/<circle\b/g) ?? []).length, 1, 'un solo <circle> (el disco), sin estrellas');
  });

  test(`${file}: colores de la reprise solo por variables CSS del Tema`, () => {
    const svg = reprises[0];
    assert.ok(!/#[0-9a-fA-F]{3,8}\b/.test(svg), 'sin colores hex en línea');
    // El relleno real va por CSS (clases); el SVG no lleva fill="algo" distinto de var()/none.
    for (const m of svg.matchAll(/fill="([^"]+)"/g)) {
      assert.ok(m[1] === 'none' || m[1].startsWith('var('), `fill="${m[1]}" no es var() ni none`);
    }
  });

  test(`${file}: disco estático de radio 30 (el color --intencion lo pone el CSS)`, () => {
    const svg = reprises[0];
    const disco = /<circle\b[^>]*>/.exec(svg)?.[0] ?? '';
    assert.match(disco, /\br="30"/);
    assert.match(disco, /class="reprise-disco"/);
    assert.ok(!/<animate|@keyframes/i.test(svg), 'disco sin animación');
  });

  test(`${file}: viewBox 1440×280 y pesa 4096 bytes o menos`, () => {
    const svg = reprises[0];
    assert.match(svg, /viewBox="0 0 1440 280"/);
    assert.ok(Buffer.byteLength(svg, 'utf8') <= 4096, `la reprise pesa ${Buffer.byteLength(svg, 'utf8')} bytes`);
  });

  test(`${file}: las tres crestas quedan dentro de ±4 de la escena escalada a 280`, () => {
    const svg = reprises[0];
    const esperadas = scaledCrests(REPRISE_HEIGHT);
    for (const [clase, dEsperado] of [
      ['reprise-lejana', esperadas.lejana],
      ['reprise-media', esperadas.media],
      ['reprise-cercana', esperadas.cercana],
    ]) {
      const dReal = new RegExp(`<path\\b[^>]*class="${clase}"[^>]*\\bd="([^"]+)"`).exec(svg)?.[1];
      assert.ok(dReal, `falta la cresta ${clase}`);
      const a = points(dReal);
      const b = points(dEsperado);
      assert.equal(a.length, b.length, `${clase}: distinto número de puntos`);
      for (let i = 0; i < a.length; i++) {
        assert.ok(Math.abs(a[i][0] - b[i][0]) <= 4, `${clase}: x[${i}] fuera de ±4`);
        assert.ok(Math.abs(a[i][1] - b[i][1]) <= 4, `${clase}: y[${i}] fuera de ±4`);
      }
    }
  });
}

test('las crestas escaladas se derivan de las de ClaroScene (misma x, y·280/720)', () => {
  const s = scaledCrests(REPRISE_HEIGHT);
  const full = points(CRESTAS.lejana);
  const scaled = points(s.lejana);
  assert.equal(full.length, scaled.length);
  for (let i = 0; i < full.length; i++) {
    assert.equal(scaled[i][0], full[i][0], 'la x no cambia');
    assert.ok(Math.abs(scaled[i][1] - full[i][1] * (280 / 720)) < 0.001, 'la y se escala por 280/720');
  }
});
