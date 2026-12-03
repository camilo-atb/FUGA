import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss, ruleBodies } from './helpers/dist-css.mjs';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const cp = (s) => Array.from(s).length;

const css = distCss;

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = readFileSync(here(`../dist/${file}`), 'utf8');
  const d = dicts[lang].hero;
  const hero = /<section\b[^>]*aria-labelledby="hero-titulo"[\s\S]*?<\/section>/.exec(html)?.[0] ?? '';

  test(`${file}: un único <h1> por página, dentro del héroe, con el texto aprobado`, () => {
    assert.equal((html.match(/<h1\b/g) ?? []).length, 1);
    assert.ok(hero.includes(`>${d.h1}</h1>`));
    assert.match(hero, /<h1\b[^>]*id="hero-titulo"/);
    assert.match(hero, /^<section\b[^>]*\bid="hero"/);
  });

  test(`${file}: orden en el DOM: h1, subtítulo, plataforma, CTA con su línea, frase`, () => {
    const requisito = d.requirement.replace('{version}', '10');
    const marcas = [
      hero.indexOf('<h1'),
      hero.indexOf('class="hero__sub'),
      hero.indexOf('class="hero__meta'),
      hero.indexOf(requisito),
      hero.indexOf(d.deviceNote),
      hero.indexOf('class="hero__cta'),
      hero.indexOf('data-cta="soon"'),
      hero.indexOf('class="hero__phrase'),
      hero.indexOf('data-rotatoria'),
    ];
    for (const m of marcas) assert.ok(m >= 0, `falta un elemento del héroe: ${marcas}`);
    assert.deepEqual(marcas, [...marcas].sort((a, b) => a - b), `orden incorrecto: ${marcas}`);
  });

  test(`${file}: la escena del Claro es hijo directo del héroe, decorativa y anterior al contenido`, () => {
    const i = hero.indexOf('class="claro-scene"');
    assert.ok(i > 0);
    assert.match(hero.slice(i - 40, i + 300), /aria-hidden="true"/);
    // Hijo directo: entre el <section> y el <svg> solo está el centinela.
    const antes = hero.slice(0, hero.lastIndexOf('<svg', i));
    assert.ok(!/<div\b/.test(antes), 'el svg no está dentro de otro contenedor');
    assert.ok(i < hero.indexOf('<h1'));
    assert.ok(hero.includes('data-hero-sentinel'));
  });

  test(`${file}: sin ranura de captura, marco de teléfono, imagen, video ni borde discontinuo en el héroe`, () => {
    assert.ok(!/data-slot|screenshot|slot|phone-frame|<img\b|<picture\b|<video\b|<canvas\b|<iframe\b/i.test(hero));
    assert.ok(!/dashed|border/i.test(hero), 'el héroe no usa bordes');
  });

  test(`${file}: subtítulo de una oración (≤140 caracteres) y línea del CTA ≤60 caracteres`, () => {
    assert.ok(cp(d.subtitle) <= 140, d.subtitle);
    assert.equal(d.subtitle.split(/[.!?]+/).filter((s) => s.trim()).length, 1);
    assert.ok(cp(dicts[lang].cta.soonNote) <= 60, dicts[lang].cta.soonNote);
  });

  test(`${file}: "Para Android 10 o superior" sale de minAndroid; separador CSS, no "·"`, () => {
    assert.ok(hero.includes(d.requirement.replace('{version}', '10')));
    assert.ok(!hero.includes('{version}'));
    const meta = /<p class="hero__meta[^"]*"[\s\S]*?<\/p>/.exec(hero)?.[0] ?? '';
    assert.ok(!/·|•|\|/.test(meta));
    assert.match(meta, /class="hero__sep[^"]*"[^>]*aria-hidden="true"/);
  });

  test(`${file}: CTA "Próximamente" tonal, sin href ni relleno primario, con su línea con velo`, () => {
    const cta = /<span\b[^>]*data-cta="soon"[^>]*>[^<]*<\/span>/.exec(hero)?.[0] ?? '';
    assert.ok(cta.includes(`>${dicts[lang].cta.soon}</span>`), cta);
    assert.ok(cta.includes('btn--tonal'));
    assert.ok(!/href=|role=|tabindex=|btn--primario/.test(cta));
    assert.ok(!/btn--primario/.test(hero));
    assert.match(hero, new RegExp(`<p class="[^"]*hero-velo[^"]*"[^>]*>${dicts[lang].cta.soonNote.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}</p>`));
  });

  test(`${file}: todo texto en --texto-suave o --intencion del héroe lleva el velo (meta, nota del CTA, frase)`, () => {
    const velos = [...hero.matchAll(/class="[^"]*hero-velo[^"]*"/g)].length;
    assert.ok(velos >= 3, `${velos} velos`);
    assert.match(hero, /<div class="hero__phrase hero-velo"/);
  });
}

test('el CSS declara el velo de 70 % --fondo con radio 12 px y sin degradado ni sombra', () => {
  const c = css();
  const body = ruleBodies(c, '.hero-velo').find((b) => b.includes('background:')) ?? '';
  assert.match(body, /color-mix\(in srgb,\s*var\(--fondo\) 70%,\s*transparent\)/);
  assert.match(body, /border-radius:12px/);
  assert.ok(!/gradient|shadow|blur/.test(body));
});

test('el CSS del héroe: min-height clamp, 7/12 columnas, h1 enorme con tracking negativo', () => {
  const c = css();
  assert.match(c, /min-height:clamp\(560px,100svh,900px\)/);
  assert.match(c, /\.hero__copy\{grid-area:1\/1\/auto\/8\}/); // columnas 1 a 7 de 12
  assert.match(c, /\.hero__phrase\{grid-area:2\/8\/auto\/13;/); // columnas 8 a 12, fila de la base
  assert.match(c, /font-size:clamp\(2\.75rem,9vw,6rem\)/);
  assert.match(c, /line-height:1\.02/);
  assert.match(c, /letter-spacing:-\.02em/);
  assert.match(c, /margin-block:0 clamp\(160px,28vh,260px\)/);
});

test('Hero.astro no contiene texto literal: todo sale del diccionario', () => {
  const src = readFileSync(here('../src/components/Hero.astro'), 'utf8');
  const cuerpo = src.replace(/^---[\s\S]*?---/, '').replace(/<style[\s\S]*?<\/style>/g, '');
  const textos = [...cuerpo.matchAll(/>([^<>{}]+)</g)].map((m) => m[1].trim()).filter(Boolean);
  assert.deepEqual(textos, []);
  for (const frase of ['Vuelve a lo que querías hacer', 'Próximamente', 'Para Android']) {
    assert.ok(!src.includes(frase), frase);
  }
});

test('el CSS no usa sombras ni desenfoques ni mayúsculas sostenidas', () => {
  const c = css();
  assert.ok(!/box-shadow|text-shadow|backdrop-filter|filter:\s*blur/.test(c));
  assert.ok(!/text-transform:\s*uppercase|letter-spacing:\s*[.\d]/.test(c));
});
