import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss, ruleBodies } from './helpers/dist-css.mjs';

// D-L9 / tarea 17.4: Glifo NFC y Anillo de Llegada en el paso 3, sobre dist/.
const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const dicts = {
  es: JSON.parse(readFileSync(here('../src/i18n/es.json'), 'utf8')),
  en: JSON.parse(readFileSync(here('../src/i18n/en.json'), 'utf8')),
};

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = readFileSync(here(`../dist/${file}`), 'utf8');
  const seccion = new RegExp(`<section\\b[^>]*id="${dicts[lang].anchors.how}"[\\s\\S]*?</section>`).exec(html)?.[0] ?? '';
  const anillos = [...seccion.matchAll(/<div\b[^>]*class="anillo-llegada anillo-llegada--(inline|fijo)"[^>]*>[\s\S]*?<\/svg>\s*<\/div>/g)];

  test(`${file}: el anillo está en la copia en línea y en la capa 3, y nada más`, () => {
    assert.equal(anillos.length, 2);
    assert.deepEqual(anillos.map((m) => m[1]).sort(), ['fijo', 'inline']);
    const paso3 = /<li\b[^>]*data-paso="3"[\s\S]*?<\/li>/.exec(seccion)?.[0] ?? '';
    assert.ok(paso3.includes('anillo-llegada--inline'), 'en el paso 3 en línea');
    const capa3 = /<div\b[^>]*class="telefono-fijo__capa"[^>]*data-paso="3"[\s\S]*?data-slot="paso-3"/.exec(seccion)?.[0] ?? '';
    assert.ok(capa3.includes('anillo-llegada--fijo'), 'en la capa 3');
    assert.equal((seccion.match(/anillo-llegada anillo-llegada--/g) ?? []).length, 2);
  });

  test(`${file}: ambos glifos aria-hidden, sin <title>, sin candado, ojo, corazón ni emoji`, () => {
    for (const [bloque] of anillos) {
      const svgs = [...bloque.matchAll(/<svg\b[^>]*>/g)].map((m) => m[0]);
      assert.equal(svgs.length, 2, 'dos glifos');
      for (const s of svgs) assert.match(s, /aria-hidden="true"/);
      assert.ok(!/<title|<desc|<metadata|role=|aria-label/.test(bloque));
      assert.ok(!/lock|candado|eye|ojo|heart|coraz|\p{Extended_Pictographic}/iu.test(bloque));
      assert.match(bloque, /anillo-llegada__nfc/);
      assert.match(bloque, /anillo-llegada__llegada/);
      assert.ok(!/style=|fill="#|stroke="#/.test(bloque), 'sin colores en línea');
    }
  });
}

test('CSS compilado: aro con transición de 900 ms y curva cubic-bezier(0.2, 0, 0, 1), sin keyframes ni animation', () => {
  const css = distCss();
  assert.ok(!/@keyframes/.test(css));
  assert.ok(!/animation:/.test(css.replace(/animation-(duration|delay):\s*0ms\s*!important/g, '')));
  const aro = ruleBodies(css, '.anillo-llegada__aro').join(';');
  assert.match(aro, /transition:[^;]*transform (900ms|\.9s)[^;]*cubic-bezier\(\.?0?\.2,\s*0,\s*0,\s*1\)/);
  assert.match(aro, /opacity (900ms|\.9s)/);
});

test('CSS compilado: estado inicial del aro solo con la narrativa viva y reglas de movimiento reducido', () => {
  const css = distCss();
  assert.match(css, /\.narrativa\[data-viva\]:not\(\[data-anillo\]\)\s+\.anillo-llegada__aro\s*\{[^}]*scale\(\.55\)/);
  const i = css.search(/prefers-reduced-motion:\s*reduce\)\s*\{\s*\.narrativa\[data-viva\]:not\(\[data-anillo\]\)\s+\.anillo-llegada__aro/);
  assert.ok(i >= 0, 'regla de movimiento reducido para el aro');
  const cuerpo = /\{([^{}]*)\}/.exec(css.slice(css.indexOf('{', i + 30)))?.[1] ?? '';
  assert.match(cuerpo, /transform:\s*none/);
  assert.match(cuerpo, /opacity:\s*1/);
});

test('CSS del anillo: solo --primario y --texto-suave, trazo entre 1,75 y 2', () => {
  const css = distCss();
  const cuerpos = ruleBodies(css, '.anillo-llegada').join(';');
  const vars = new Set([...cuerpos.matchAll(/var\((--[\w-]+)\)/g)].map((m) => m[1]));
  assert.deepEqual([...vars].sort(), ['--primario', '--texto-suave']);
  assert.ok(!/#[0-9a-f]{3,8}\b|rgb\(|hsl\(/i.test(cuerpos), 'sin colores literales');
  for (const m of cuerpos.matchAll(/stroke-width:\s*([\d.]+)/g)) {
    assert.ok(Number(m[1]) >= 1.75 && Number(m[1]) <= 2, `trazo ${m[1]}`);
  }
});
