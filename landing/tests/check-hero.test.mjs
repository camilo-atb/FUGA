import { test, after } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { makeLanding, cleanup } from './helpers/tmp.mjs';
import { createContext } from '../scripts/lib/util.mjs';
import { checkHero, checkHeroSlot, heroFragment } from '../scripts/checks/hero.mjs';

after(cleanup);
const real = (rel) => readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8');
const tokens = real('../src/styles/tokens.css');

const HEADER =
  '<header><div><a href="/">FUGA</a><a href="/en/" lang="en">EN</a><button type="button">Tema</button></div></header>';
const CTA_SOON = '<span class="btn btn--tonal btn--inactivo cta-soon" data-cta="soon">Próximamente</span>';
const heroHtml = ({ cta = CTA_SOON, extra = '', scene = '<svg class="claro-scene" aria-hidden="true"><circle></circle></svg>', velo = ' hero-velo' } = {}) =>
  `<section id="hero" class="hero">${scene}<div class="hero__inner"><div class="hero__copy">` +
  `<h1>Título</h1><p class="hero__sub">Sub</p><p class="hero__meta${velo}">Meta</p>` +
  `<div class="hero__cta">${cta}</div></div><div class="hero__phrase${velo}"><p class="nota">Frase</p></div>${extra}</div></section>`;
const page = (hero, header = HEADER) => `<!doctype html><html lang="es"><body>${header}<main>${hero}</main></body></html>`;
const CSS_OK =
  '.hero{background:var(--fondo)}.nota{color:var(--texto-suave)}.hero__meta{color:var(--texto-suave)}' +
  '.claro-scene{transition:fill .6s,opacity .3s}.btn--tonal{background-color:var(--primario-suave)}';

function ctxWith({ html = page(heroHtml()), css = CSS_OK, enHtml = html } = {}) {
  const { landing } = makeLanding({
    'dist/index.html': html,
    'dist/en/index.html': enHtml,
    'dist/_astro/a.css': css,
    'src/styles/tokens.css': tokens,
    'src/data/media.json': JSON.stringify([{ id: 'hero-inicio', tipo: 'captura', alt: { es: 'a', en: 'a' }, dia: '', noche: '' }]),
  });
  return createContext(landing);
}
const run = (opts) => checkHero(ctxWith(opts));
const expectFail = (r, code) => {
  assert.equal(r.status, 'FAIL', 'debería fallar');
  assert.ok(r.details.some((d) => d.startsWith(`[${code}]`)), `${code} no aparece en: ${r.details.join(' | ')}`);
};

test('base: el fixture correcto pasa todas las comprobaciones', () => {
  const r = run();
  assert.equal(r.status, 'PASS', r.details.join('\n'));
});

test('H1: "dashed" en el CSS falla', () => {
  expectFail(run({ css: CSS_OK + '.x{border:2px dashed red}' }), 'H1');
});

test('H2: ranura, marco de teléfono, <img>, <video>, <canvas> o <iframe> en el héroe fallan', () => {
  for (const extra of [
    '<figure data-slot="hero-inicio"></figure>',
    '<div class="phone-frame"></div>',
    '<img src="/x.png" alt="">',
    '<picture></picture>',
    '<video></video>',
    '<canvas></canvas>',
    '<iframe></iframe>',
  ]) {
    expectFail(run({ html: page(heroHtml({ extra })) }), 'H2');
  }
});

test('H3: @keyframes, animation y transiciones de duración no permitida fallan; 0, 300 y 600 ms pasan', () => {
  expectFail(run({ css: CSS_OK + '@keyframes a{from{opacity:0}to{opacity:1}}' }), 'H3');
  expectFail(run({ css: CSS_OK + '.x{animation:a 1s}' }), 'H3');
  expectFail(run({ css: CSS_OK + '.x{transition:opacity .5s}' }), 'H3');
  expectFail(run({ css: CSS_OK + '.x{transition:opacity 250ms ease}' }), 'H3');
  const ok = run({ css: CSS_OK + '.x{transition:opacity 300ms ease,visibility 0s linear .3s}@media(prefers-reduced-motion:reduce){*{transition-duration:0s!important;animation-duration:0s!important}}' });
  assert.equal(ok.status, 'PASS', ok.details.join('\n'));
});

test('H4: con el CTA "Próximamente", btn--primario, <a>, href o fondo --primario fallan', () => {
  expectFail(run({ html: page(heroHtml({ extra: '<a class="btn btn--primario" href="/x">x</a>' })) }), 'H4');
  expectFail(run({ html: page(heroHtml({ cta: '<a class="btn btn--tonal" data-cta="soon" href="/x">Próximamente</a>' })) }), 'H4');
  expectFail(run({ html: page(heroHtml({ cta: '<span data-cta="soon" role="button">P</span>' })) }), 'H4');
  expectFail(run({ css: CSS_OK + '.cta-soon{background-color:var(--primario)}' }), 'H4');
});

test('H4: con el CTA habilitado debe haber exactamente un btn--primario', () => {
  const uno = heroHtml({ cta: '<a class="btn btn--primario" href="https://x.test/r">Descargar</a>' });
  assert.equal(run({ html: page(uno) }).status, 'PASS');
  const dos = heroHtml({ cta: '<a class="btn btn--primario" href="https://x.test/r">D</a><a class="btn btn--primario" href="https://x.test/s">E</a>' });
  expectFail(run({ html: page(dos) }), 'H4');
});

test('H5: <nav>, anclas "#", aria-controls/aria-expanded o un número distinto de controles en el encabezado fallan', () => {
  expectFail(run({ html: page(heroHtml(), HEADER.replace('<div>', '<nav>').replace('</div>', '</nav>')) }), 'H5');
  expectFail(run({ html: page(heroHtml(), HEADER.replace('<a href="/">', '<a href="#como">')) }), 'H5');
  expectFail(run({ html: page(heroHtml(), HEADER.replace('<button type="button">', '<button type="button" aria-expanded="false">')) }), 'H5');
  expectFail(run({ html: page(heroHtml(), HEADER.replace('</div>', '<a href="https://r.test">Repo</a></div>')) }), 'H5');
});

test('H6: restos de MobileMenu fallan', () => {
  expectFail(run({ html: page(heroHtml(), HEADER.replace('<div>', '<div id="mobile-menu">')) }), 'H6');
  expectFail(run({ html: page(heroHtml(), HEADER.replace('<div>', '<div data-mobile-menu>')) }), 'H6');
});

test('H7: orden del DOM incorrecto o más de un <h1> falla', () => {
  const mal = heroHtml().replace('<p class="hero__sub">Sub</p>', '').replace('<p class="hero__meta hero-velo">Meta</p>', '<p class="hero__meta hero-velo">Meta</p><p class="hero__sub">Sub</p>');
  expectFail(run({ html: page(mal) }), 'H7');
  expectFail(run({ html: page(heroHtml({ extra: '<h1>Otro</h1>' })) }), 'H7');
});

test('H8: svg.claro-scene fuera del héroe, anidado o sin aria-hidden falla', () => {
  expectFail(run({ html: page(heroHtml({ scene: '' })) }), 'H8');
  expectFail(run({ html: page(heroHtml({ scene: '<div><svg class="claro-scene" aria-hidden="true"></svg></div>' })) }), 'H8');
  expectFail(run({ html: page(heroHtml({ scene: '<svg class="claro-scene"></svg>' })) }), 'H8');
});

test('H9: tokens con contraste insuficiente en el héroe fallan', () => {
  const { landing } = makeLanding({
    'dist/index.html': page(heroHtml()),
    'dist/en/index.html': page(heroHtml()),
    'dist/_astro/a.css': CSS_OK,
    'src/styles/tokens.css': tokens.replace('--cresta-media: 0.36;', '--cresta-media: 0.95;'),
  });
  expectFail(checkHero(createContext(landing)), 'H9');
});

test('H10: texto suave o de intención sin .hero-velo falla; con velo en un ancestro pasa', () => {
  expectFail(run({ html: page(heroHtml({ velo: '' })) }), 'H10');
  const ok = run({ html: page(heroHtml()) });
  assert.equal(ok.status, 'PASS', ok.details.join('\n'));
});

test('heroFragment recorta la sección del héroe y checkHeroSlot informa la ranura pendiente', () => {
  assert.match(heroFragment(page(heroHtml())), /^<section id="hero"[\s\S]*<\/section>$/);
  assert.equal(heroFragment('<main></main>'), null);
  assert.equal(checkHeroSlot(ctxWith()).status, 'PENDIENTE');
});

test('la landing real compilada pasa check-hero (si hay dist/)', () => {
  const ctx = createContext(fileURLToPath(new URL('..', import.meta.url)));
  const r = checkHero(ctx);
  assert.equal(r.status, 'PASS', r.details.join('\n'));
});
