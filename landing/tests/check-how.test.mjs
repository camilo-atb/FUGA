import { test, after } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { makeLanding, cleanup } from './helpers/tmp.mjs';
import { createContext } from '../scripts/lib/util.mjs';
import { checkHow } from '../scripts/checks/how.mjs';
import { checkHero } from '../scripts/checks/hero.mjs';
import { transitionMs } from '../scripts/lib/css.mjs';

// Tarea 17.5: un caso que pasa y uno que falla por cada comprobación K1 a K10, y la ampliación de H3 (900 ms solo en .anillo-llegada).
after(cleanup);
const tokens = readFileSync(fileURLToPath(new URL('../src/styles/tokens.css', import.meta.url)), 'utf8');

const PENDING = 'Captura real próximamente';
const slot = (n) => `<figure data-slot="paso-${n}"><p>${PENDING}</p></figure>`;
const paso = (n) =>
  `<li class="paso" data-paso="${n}"${n === 1 ? ' data-activo="true" aria-current="step"' : ''}>` +
  `<span class="paso__nodo" aria-hidden="true"></span><div class="paso__cuerpo">` +
  `<span class="sr-only">Paso ${n} de 4</span><span class="paso__n" aria-hidden="true">${n}</span>` +
  `<h3>Título ${n}</h3><p class="paso__frase">Frase del paso ${n}.</p>` +
  `<div class="paso__captura">${slot(n)}</div></div></li>`;
const capa = (n) => `<div class="telefono-fijo__capa" data-paso="${n}">${slot(n)}</div>`;
const HERO = '<section id="hero" class="hero"><svg class="claro-scene" aria-hidden="true"></svg><h1>H</h1></section>';
const SEP = '<svg class="claro-sep" aria-hidden="true" viewBox="0 0 10 2"><path d="M0 0"/></svg>';
const REPRISE = '<svg class="claro-reprise" aria-hidden="true" viewBox="0 0 10 2"><path d="M0 0"/><circle r="30"/></svg>';
const NARRATIVA =
  '<section class="seccion narrativa" id="como-funciona" aria-labelledby="t"><div class="contenedor"><h2 id="t">Cómo funciona</h2>' +
  `<div class="narrativa__cuerpo"><ol class="pasos">${[1, 2, 3, 4].map(paso).join('')}</ol>` +
  `<div class="telefono-fijo"><div class="telefono-fijo__marco">${[1, 2, 3, 4].map(capa).join('')}</div></div></div></div></section>`;
const DESCARGAR = '<section id="descargar"><h2>Descargar</h2></section>';
const page = (narrativa = NARRATIVA, { before = '', after: aft = '', head = '', lang = 'es' } = {}) =>
  `<!doctype html><html lang="${lang}"><head>${head}</head><body><main>${HERO}${before}${narrativa}${aft}${DESCARGAR}</main><footer>f</footer></body></html>`;

const CSS_OK =
  '.telefono-fijo{display:none}' +
  '.telefono-fijo__capa{opacity:0;visibility:hidden;transition:opacity .3s cubic-bezier(.2,0,0,1),visibility 0s linear .3s}' +
  '.anillo-llegada__aro{transition:transform .9s cubic-bezier(.2,0,0,1),opacity .9s cubic-bezier(.2,0,0,1)}' +
  '@media (prefers-reduced-motion:reduce){.narrativa[data-viva]:not([data-anillo]) .anillo-llegada__aro[data-astro-cid-x]{opacity:1;transform:none}' +
  'html,*{scroll-behavior:auto!important;transition-duration:0s!important}}' +
  '@media (width>=960px){.narrativa[data-viva] .paso__captura{display:none}' +
  '.narrativa[data-viva] .telefono-fijo{display:block;position:sticky;top:80px}}' +
  'body{overflow-x:clip}.sr-only{overflow:hidden}';
const JS_OK = 'var r=document.querySelector(`.narrativa`);r.setAttribute(`data-viva`,``);new IntersectionObserver(()=>{},{});';

function ctxWith({ html = page(), enHtml, css = CSS_OK, js = JS_OK, tk = tokens, media } = {}) {
  const files = {
    'dist/index.html': html,
    'dist/en/index.html': enHtml ?? html.replace('lang="es"', 'lang="en"').replaceAll(/Paso (\d) de 4/g, 'Step $1 of 4').replaceAll(PENDING, 'Real screenshot coming soon'),
    'dist/_astro/a.css': css,
    'dist/_astro/how.js': js,
    'src/styles/tokens.css': tk,
    'src/data/media.json': media ?? JSON.stringify([1, 2, 3, 4].map((n) => ({ id: `paso-${n}`, tipo: 'captura', alt: { es: 'a', en: 'a' }, dia: '', noche: '' }))),
  };
  return createContext(makeLanding(files).landing);
}
const run = (o) => checkHow(ctxWith(o));
const expectFail = (r, code) => {
  assert.equal(r.status, 'FAIL', 'debería fallar');
  assert.ok(r.details.some((d) => d.startsWith(`[${code}]`)), `${code} no aparece en: ${r.details.join(' | ')}`);
};

test('base: el fixture correcto pasa todas las comprobaciones e informa las ranuras pendientes', () => {
  const r = run();
  assert.equal(r.status, 'PASS', r.details.join('\n'));
  assert.match(r.details.join(' '), /paso-1, paso-2, paso-3, paso-4/);
});

test('checkHow acepta también la ruta de dist/ (checkHow(distDir))', () => {
  const ctx = ctxWith();
  assert.equal(checkHow(ctx.distDir).status, 'PASS');
});

test('K1: ol.pasos con 3 pasos, sin h3 o con una frase de más de 160 caracteres falla', () => {
  expectFail(run({ html: page(NARRATIVA.replace(paso(4), '')) }), 'K1');
  expectFail(run({ html: page(NARRATIVA.replace('<h3>Título 2</h3>', '')) }), 'K1');
  expectFail(run({ html: page(NARRATIVA.replace('Frase del paso 2.', 'x'.repeat(161))) }), 'K1');
  expectFail(run({ html: page(NARRATIVA.replace('<ol class="pasos">', '<ol class="otra">')) }), 'K1');
  assert.equal(run({ html: page(NARRATIVA.replace('Frase del paso 2.', 'x'.repeat(160))) }).status, 'PASS');
});

test('K2: dos teléfonos fijos, capas incompletas o sticky fuera de 960 px / de .telefono-fijo fallan', () => {
  expectFail(run({ html: page(NARRATIVA.replace('</section>', '<div class="telefono-fijo"></div></section>')) }), 'K2');
  expectFail(run({ html: page(NARRATIVA.replace(capa(4), '')) }), 'K2');
  expectFail(run({ css: CSS_OK + '.paso{position:sticky}' }), 'K2');
  expectFail(run({ css: CSS_OK + '@media (width>=960px){.otro{position:sticky}}' }), 'K2');
  // Con la forma sin compilar de la condición también pasa.
  assert.equal(run({ css: CSS_OK.replace('(width>=960px)', '(min-width: 960px)') }).status, 'PASS');
});

test('K3: ranura repetida o ausente y ocultación incorrecta de las copias fallan', () => {
  expectFail(run({ html: page(NARRATIVA.replace(capa(2), capa(2).replace('paso-2', 'paso-3'))) }), 'K3');
  expectFail(run({ html: page(NARRATIVA.replace(slot(1), '')) }), 'K3');
  expectFail(run({ css: CSS_OK.replace('.telefono-fijo{display:none}', '') }), 'K3');
  expectFail(run({ css: CSS_OK.replace('.paso__captura{display:none}', '.paso__captura{display:block}') }), 'K3');
});

test('K4: dashed, <img> sin atributos o con ruta ajena y ranura pendiente sin texto fallan', () => {
  expectFail(run({ css: CSS_OK + '.x{border:1px dashed red}' }), 'K4');
  const img = (extra) => `<img src="/media/paso-1.png" alt="a" width="10" height="20" ${extra}>`;
  const media = JSON.stringify([{ id: 'paso-1', dia: 'media/paso-1.png', noche: '' }, ...[2, 3, 4].map((n) => ({ id: `paso-${n}`, dia: '', noche: '' }))]);
  const fig = (tag) => `<figure data-slot="paso-1">${tag}</figure>`;
  const conImg = (tag) => page(NARRATIVA.replace(slot(1), fig(tag)).replace(slot(1), fig(tag)));
  assert.equal(run({ html: conImg(img('loading="lazy" decoding="async"')), media }).status, 'PASS');
  expectFail(run({ html: conImg(img('decoding="async"')), media }), 'K4');
  expectFail(run({ html: conImg(img('loading="lazy"')), media }), 'K4');
  expectFail(run({ html: conImg(img('loading="lazy" decoding="async"').replace('media/paso-1.png', 'otra/x.png')), media }), 'K4');
  expectFail(run({ html: page(NARRATIVA.replaceAll(PENDING, 'nada')) }), 'K4');
});

test('K5: 900 ms solo en .anillo-llegada, @keyframes y falta de la regla de movimiento reducido fallan; el retardo se ignora', () => {
  expectFail(run({ css: CSS_OK + '.otro{transition:opacity .9s}' }), 'K5');
  expectFail(run({ css: CSS_OK + '.x{transition:opacity 250ms}' }), 'K5');
  expectFail(run({ css: CSS_OK + '@keyframes a{from{opacity:0}to{opacity:1}}' }), 'K5');
  expectFail(run({ css: CSS_OK + '.x{animation:a 1s}' }), 'K5');
  expectFail(run({ css: CSS_OK.replace('opacity:1;transform:none', 'opacity:0;transform:none') }), 'K5');
  assert.equal(run({ css: CSS_OK + '.x{transition:opacity 300ms ease 700ms}' }).status, 'PASS');
});

test('K6: scroll-snap, scroll-behavior forzado y overflow de scroll en ancestros fallan; clip y html smooth pasan', () => {
  expectFail(run({ css: CSS_OK + '.pasos{scroll-snap-type:y mandatory}' }), 'K6');
  expectFail(run({ css: CSS_OK + '.narrativa{scroll-behavior:smooth}' }), 'K6');
  expectFail(run({ css: CSS_OK + '.narrativa__cuerpo{overflow:hidden}' }), 'K6');
  expectFail(run({ css: CSS_OK + '.contenedor{overflow-y:auto}' }), 'K6');
  expectFail(run({ css: CSS_OK + 'main{overflow:scroll}' }), 'K6');
  assert.equal(run({ css: CSS_OK + '.contenedor{overflow-x:clip}html{scroll-behavior:smooth}' }).status, 'PASS');
});

test('K7: wheel, touchmove, preventDefault, .style, setAttribute(style), rAF y style= fallan', () => {
  for (const mal of ['addEventListener("wheel",f)', 'a("touchmove")', 'e.preventDefault()', 'el.style.top=1', "el.setAttribute('style','x')", 'requestAnimationFrame(f)']) {
    expectFail(run({ js: JS_OK + mal }), 'K7');
  }
  expectFail(run({ html: page(NARRATIVA.replace('class="telefono-fijo"', 'class="telefono-fijo" style="top:1px"')) }), 'K7');
  expectFail(run({ js: 'sin nada' }), 'K7');
});

test('K8: más de un claro-scene, de una reprise o de tres separadores, y sus restricciones, fallan', () => {
  const reprise = page(NARRATIVA, { after: REPRISE });
  assert.equal(run({ html: reprise }).status, 'PASS');
  expectFail(run({ html: page(NARRATIVA, { after: REPRISE + REPRISE }) }), 'K8');
  expectFail(run({ html: page(NARRATIVA, { before: REPRISE }) }), 'K8'); // no precede a #descargar
  expectFail(run({ html: reprise.replace('aria-hidden="true" viewBox="0 0 10 2"><path d="M0 0"/><circle', 'viewBox="0 0 10 2"><path d="M0 0"/><circle') }), 'K8');
  expectFail(run({ html: reprise.replace('<circle r="30"/>', '<linearGradient/>') }), 'K8');
  expectFail(run({ html: reprise.replace('<circle r="30"/>', `<title>t</title><!-- -->`) }), 'K8');
  expectFail(run({ html: reprise.replace('<circle r="30"/>', `<desc>${'x'.repeat(4100)}</desc>`) }), 'K8');
  expectFail(run({ html: page(NARRATIVA, { before: '<svg class="claro-scene"></svg>' }) }), 'K8');
  // Separadores: entre secciones, pasan; más de tres, dentro de una sección o pegados al héroe, fallan.
  const sec = (id) => `<section id="${id}"><p>x</p></section>`;
  const dos = `${sec('a')}${SEP}${sec('b')}`;
  assert.equal(run({ html: page(NARRATIVA, { before: dos }) }).status, 'PASS');
  expectFail(run({ html: page(NARRATIVA, { before: `${sec('a')}${SEP}${sec('b')}${SEP}${sec('c')}${SEP}${sec('d')}${SEP}${sec('e')}` }) }), 'K8');
  expectFail(run({ html: page(NARRATIVA, { before: `<section id="a"><p>x</p>${SEP}<p>y</p></section>` }) }), 'K8');
  expectFail(run({ html: page(NARRATIVA, { before: `${SEP}${sec('b')}` }) }), 'K8');
  expectFail(run({ html: page(NARRATIVA, { before: dos.replace('<path d="M0 0"/>', '<path d="M0 0"/><defs><radialGradient/></defs>') }) }), 'K8');
});

test('K9: texto, texto suave o primario sin contraste suficiente sobre --fondo fallan', () => {
  expectFail(run({ tk: tokens.replace('--texto-suave: #4B615C', '--texto-suave: #EEEEEE') }), 'K9');
  expectFail(run({ tk: tokens.replace('--primario: #2B6A53', '--primario: #F0F0F0') }), 'K9');
  assert.equal(run().status, 'PASS');
});

test('K10: nodos sin aria-hidden, sin "Paso N de 4", aria-current ausente y <video> mal configurado fallan', () => {
  expectFail(run({ html: page(NARRATIVA.replace('<span class="paso__nodo" aria-hidden="true">', '<span class="paso__nodo">')) }), 'K10');
  expectFail(run({ html: page(NARRATIVA.replace('Paso 3 de 4', 'Paso 3')) }), 'K10');
  expectFail(run({ html: page(NARRATIVA.replace(' aria-current="step"', '')) }), 'K10');
  const video = (a) => `<video ${a}></video>`;
  const bueno = 'controls preload="none" poster="/p.jpg"';
  assert.equal(run({ html: page(NARRATIVA, { before: video(bueno) }) }).status, 'PASS');
  for (const a of ['preload="none" poster="/p.jpg"', 'controls poster="/p.jpg"', 'controls preload="none"', `${bueno} autoplay`, `${bueno} loop`]) {
    expectFail(run({ html: page(NARRATIVA, { before: video(a) }) }), 'K10');
  }
  expectFail(run({ html: page(NARRATIVA).replace('<h1>H</h1>', `<h1>H</h1>${video(bueno)}`) }), 'K10');
});

// H3 ampliado (hero.mjs): 900 ms solo si el selector contiene .anillo-llegada, ignorando el retardo.
const HERO_HEADER = '<header><div><a href="/">FUGA</a><a href="/en/" lang="en">EN</a><button type="button">Tema</button></div></header>';
const HERO_PAGE =
  `<!doctype html><html lang="es"><body>${HERO_HEADER}<main><section id="hero" class="hero"><svg class="claro-scene" aria-hidden="true"></svg>` +
  '<div><h1>T</h1><p class="hero__sub">S</p><p class="hero__meta hero-velo">M</p><div class="hero__cta"><span class="btn btn--tonal btn--inactivo" data-cta="soon">P</span></div>' +
  '<div class="hero__phrase hero-velo"><p>F</p></div></div></section></main></body></html>';
const heroWith = (css) =>
  checkHero(createContext(makeLanding({ 'dist/index.html': HERO_PAGE, 'dist/en/index.html': HERO_PAGE, 'dist/_astro/a.css': css, 'src/styles/tokens.css': tokens }).landing));

test('H3: 900 ms se admite en .anillo-llegada y falla en otro selector; el retardo no cuenta', () => {
  const ok = heroWith('.anillo-llegada__aro{transition:transform .9s cubic-bezier(.2,0,0,1),opacity 900ms cubic-bezier(.2,0,0,1)}');
  assert.equal(ok.status, 'PASS', ok.details.join('\n'));
  const mal = heroWith('.otro{transition:opacity .9s}');
  assert.equal(mal.status, 'FAIL');
  assert.ok(mal.details.some((d) => d.startsWith('[H3]')));
  const retardo = heroWith('.x{transition:opacity 300ms ease 950ms}.y{transition-delay:1.2s}.z{transition:visibility 0s linear .3s}');
  assert.equal(retardo.status, 'PASS', retardo.details.join('\n'));
  assert.equal(heroWith('.x{transition-duration:.9s}').status, 'FAIL');
});

test('transitionMs separa duración y retardo', () => {
  assert.deepEqual(transitionMs('transition', 'opacity 300ms var(--s) 700ms, visibility 0ms linear 300ms'), [300, 0]);
  assert.deepEqual(transitionMs('transition-delay', '900ms'), []);
  assert.deepEqual(transitionMs('transition-duration', '.3s, 600ms'), [300, 600]);
});

test('la landing real compilada pasa check-how (si hay dist/)', () => {
  const r = checkHow(createContext(fileURLToPath(new URL('..', import.meta.url))));
  assert.equal(r.status, 'PASS', r.details.join('\n'));
});
