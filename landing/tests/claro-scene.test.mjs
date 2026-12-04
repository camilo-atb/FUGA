import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const read = (p) => readFileSync(here(p), 'utf8');

const pages = [
  ['index.html', read('../dist/index.html')],
  ['en/index.html', read('../dist/en/index.html')],
];
const refDia = read('../escena-dia.svg');
const refNoche = read('../escena-noche.svg');
const componente = read('../src/components/ClaroScene.astro');

const SVG_RE = /<svg\b[^>]*\bclass="claro-scene"[^>]*>[\s\S]*?<\/svg>/g;
const svgOf = (html) => [...html.matchAll(SVG_RE)].map((m) => m[0]);
const numbers = (d) => (d.match(/-?\d+(?:\.\d+)?/g) ?? []).map(Number);
const pathDs = (svg) => [...svg.matchAll(/<path\b[^>]*\bd="([^"]+)"/g)].map((m) => m[1]);

// Estrellas de la referencia de noche: círculos de color #E6EEEA (el resto son disco y resplandor).
function starsOf(svg) {
  return [...svg.matchAll(/<circle\b[^>]*>/g)]
    .map((m) => m[0])
    .filter((c) => /fill="#E6EEEA"/i.test(c))
    .map((c) => ({
      cx: Number(/cx="([\d.]+)"/.exec(c)[1]),
      cy: Number(/cy="([\d.]+)"/.exec(c)[1]),
      r: Number(/\br="([\d.]+)"/.exec(c)[1]),
      o: Number(/opacity="([\d.]+)"/.exec(c)[1]),
    }));
}
const refStars = starsOf(refNoche);

for (const [file, html] of pages) {
  const svgs = svgOf(html);
  const svg = svgs[0] ?? '';

  test(`${file}: un único <svg class="claro-scene">, decorativo y sin elementos accesibles`, () => {
    assert.equal(svgs.length, 1);
    assert.match(svg, /viewBox="0 0 1440 720"/);
    assert.match(svg, /aria-hidden="true"/);
    for (const prohibido of ['<title', '<desc', '<metadata', 'c2pa', '<a ', '<button', 'tabindex', 'role=']) {
      assert.ok(!svg.includes(prohibido), `contiene ${prohibido}`);
    }
  });

  test(`${file}: pesa como máximo 12 KB sin comprimir`, () => {
    assert.ok(Buffer.byteLength(svg, 'utf8') <= 12 * 1024, `${Buffer.byteLength(svg, 'utf8')} bytes`);
  });

  test(`${file}: tres crestas con puntos de control a ±4 unidades de las referencias`, () => {
    const ds = pathDs(svg);
    assert.equal(ds.length, 3);
    for (const ref of [refDia, refNoche]) {
      const refDs = pathDs(ref);
      assert.equal(refDs.length, 3);
      ds.forEach((d, i) => {
        const a = numbers(d);
        const b = numbers(refDs[i]);
        assert.equal(a.length, b.length, `cresta ${i + 1}`);
        a.forEach((n, k) => assert.ok(Math.abs(n - b[k]) <= 4, `cresta ${i + 1}, número ${k}: ${n} vs ${b[k]}`));
      });
    }
  });

  test(`${file}: entre 40 y 50 estrellas con radio y opacidad en rango, idénticas a la referencia`, () => {
    const g = /<g class="estrellas"[^>]*>([\s\S]*?)<\/g>/.exec(svg)?.[1] ?? '';
    const stars = [...g.matchAll(/<circle\b[^>]*>/g)].map((m) => ({
      cx: Number(/cx="([\d.]+)"/.exec(m[0])[1]),
      cy: Number(/cy="([\d.]+)"/.exec(m[0])[1]),
      r: Number(/\br="([\d.]+)"/.exec(m[0])[1]),
      o: Number(/opacity="([\d.]+)"/.exec(m[0])[1]),
    }));
    assert.ok(stars.length >= 40 && stars.length <= 50, `${stars.length} estrellas`);
    for (const s of stars) {
      assert.ok(s.r >= 1 && s.r <= 1.8, `r=${s.r}`);
      assert.ok(s.o >= 0.25 && s.o <= 0.7, `opacidad=${s.o}`);
    }
    assert.deepEqual(stars, refStars);
  });

  test(`${file}: exactamente un arco del símbolo C, sin relleno y con colores por variable`, () => {
    const arcs = [...svg.matchAll(/<circle\b[^>]*\bclass="claro-arc"[^>]*>/g)].map((m) => m[0]);
    assert.equal(arcs.length, 1);
    const arc = arcs[0];
    assert.match(arc, /\bfill="none"/);
    assert.match(arc, /\br="64"/);
    assert.match(arc, /stroke="var\(--primario\)"/);
    assert.match(arc, /stroke-opacity="0\.40"/);
    assert.match(arc, /stroke-width="2\.5"/);
    assert.match(arc, /stroke-dasharray="301\.6 100\.5"/);
    // entre el resplandor y el disco
    assert.ok(svg.indexOf('class="resplandor"') < svg.indexOf('class="claro-arc"'));
    assert.ok(svg.indexOf('class="claro-arc"') < svg.indexOf('class="disco"'));
  });

  test(`${file}: sin colores literales ni atributos style; solo dos degradados`, () => {
    assert.ok(!/#[0-9a-fA-F]{3,8}\b/.test(svg.replace(/url\(#[^)]*\)/g, '')), 'hay un color literal');
    assert.ok(!/rgba?\(|hsla?\(/.test(svg));
    assert.ok(!/\sstyle="/.test(html));
    assert.equal((svg.match(/<(linear|radial)Gradient\b/g) ?? []).length, 2);
  });
}

test('la hoja de estilos del componente solo usa variables de color del tema', () => {
  const style = /<style>([\s\S]*?)<\/style>/.exec(componente)?.[1] ?? '';
  assert.ok(style.length > 0);
  assert.ok(!/#[0-9a-fA-F]{3,8}\b/.test(style), 'hay un color literal en el CSS');
  assert.ok(!/rgba?\(|hsla?\(/.test(style));
  assert.ok(!/animation|@keyframes/.test(style), 'sin animación continua');
});

test('.hero-velo está definida en el CSS compilado como color plano (sin degradado, sombra ni desenfoque)', () => {
  const dir = here('../dist/_astro');
  const css = readdirSync(dir)
    .filter((f) => f.endsWith('.css'))
    .map((f) => readFileSync(`${dir}/${f}`, 'utf8'))
    .join('\n');
  const rule = /\.hero-velo\s*\{([^}]*)\}/.exec(css)?.[1] ?? '';
  assert.ok(rule.length > 0, 'falta .hero-velo');
  assert.match(rule, /color-mix\(in srgb,\s*var\(--fondo\)\s*70%,\s*transparent\)/);
  assert.match(rule, /border-radius:\s*12px/);
  assert.match(rule, /padding:\s*8px 12px/);
  assert.match(rule, /margin-inline:\s*-12px/);
  assert.ok(!/gradient|shadow|blur|backdrop/.test(rule));
});

test('el SVG cubre el héroe a sangre (posición absoluta, preserveAspectRatio slice)', () => {
  const style = /<style>([\s\S]*?)<\/style>/.exec(componente)?.[1] ?? '';
  assert.match(style, /position:\s*absolute/);
  assert.match(style, /inset:\s*0 0 -1px 0/);
  assert.match(style, /height:\s*calc\(100% \+ 1px\)/);
  assert.match(componente, /preserveAspectRatio="xMidYMid slice"/);
});

test('el componente no usa aleatoriedad (posiciones fijas entre compilaciones)', () => {
  assert.ok(!/Math\.random|crypto\.getRandomValues/.test(componente));
});

test('respiración y paralaje: variables en reposo neutras y gating de visibilidad y scroll en el script', () => {
  const style = /<style>([\s\S]*?)<\/style>/.exec(componente)?.[1] ?? '';
  // Valores por defecto neutros (sin JS o con movimiento reducido no hay movimiento).
  assert.match(style, /--resp-vivo:\s*1/);
  assert.match(style, /--resp-escala:\s*1/);
  assert.match(style, /--parallax:\s*0px/);
  // El resplandor modula opacidad y escala por esas variables; las crestas, el paralaje.
  assert.match(style, /\.resplandor\s*\{[^}]*opacity:\s*var\(--resp-vivo\)/);
  assert.match(style, /\.resplandor\s*\{[^}]*transform:\s*scale\(var\(--resp-escala\)\)/);
  assert.match(style, /\.crestas\s*\{[^}]*translateY\(calc\(-1 \* var\(--parallax\)\)\)/);
  // Sin animación continua por CSS: el movimiento vivo es rAF, no @keyframes.
  assert.ok(!/@keyframes|animation\s*:/.test(style));
  // El script inyecta la visibilidad (document.hidden) y el scroll pasivo para gating.
  assert.match(componente, /document\.hidden/);
  assert.match(componente, /visibilitychange/);
  assert.match(componente, /addEventListener\('scroll'[^)]*passive:\s*true/);
  assert.match(componente, /prefers-reduced-motion/);
});

test('solo la cresta cercana (--fondo) queda fuera del grupo de paralaje para sellar el borde inferior', () => {
  // Las crestas lejana y media van dentro de <g class="crestas">; la cercana, fuera.
  const grupo = /<g class="crestas">([\s\S]*?)<\/g>/.exec(componente)?.[1] ?? '';
  assert.match(grupo, /cresta-lejana/);
  assert.match(grupo, /cresta-media/);
  assert.ok(!grupo.includes('cresta-cercana'), 'la cresta cercana no debe moverse con el paralaje');
});

test('referencias: la de día y la de noche comparten la geometría de las crestas', () => {
  assert.deepEqual(pathDs(refDia), pathDs(refNoche));
});
