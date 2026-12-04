import { test, after } from 'node:test';
import assert from 'node:assert/strict';
import { createHash, randomBytes } from 'node:crypto';
import { makeLanding, cleanup } from './helpers/tmp.mjs';
import { createContext } from '../scripts/lib/util.mjs';
import {
  checkMeta,
  checkJsBudget,
  checkInitialLoad,
  checkImages,
  checkCsp,
  checkExternalResources,
  checkStorage,
} from '../scripts/checks/perf.mjs';

after(cleanup);
const ctxOf = (files) => createContext(makeLanding(files).landing);
const msgs = (r) => r.details.join('\n');
const sha = (s) => `sha256-${createHash('sha256').update(s).digest('base64')}`;
const csp = (extra = '') =>
  `<meta http-equiv="Content-Security-Policy" content="default-src 'self'; style-src 'self'; script-src 'self'${extra}; img-src 'self'; font-src 'self'; base-uri 'self'; form-action 'none'">`;
const page = ({ lang = 'es', title = 'Título', desc = 'Descripción', head = csp(), body = '<p>x</p>' } = {}) =>
  `<!DOCTYPE html><html lang="${lang}"><head><meta charset="utf-8"><title>${title}</title><meta name="description" content="${desc}">${head}</head><body>${body}</body></html>`;
const two = (es = {}, en = {}) => ({
  'dist/index.html': page({ lang: 'es', title: 'Título es', desc: 'Descripción es', ...es }),
  'dist/en/index.html': page({ lang: 'en', title: 'Title en', desc: 'Description en', ...en }),
});

// --- títulos y descripciones ---------------------------------------------------------------
test('meta: título de 61 puntos de código o descripción de 156 falla, con página, idioma y longitud', () => {
  const r = checkMeta(ctxOf(two({ title: 'a'.repeat(61) })));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /index\.html/);
  assert.match(msgs(r), /es/);
  assert.match(msgs(r), /61/);
  assert.equal(checkMeta(ctxOf(two({ desc: 'd'.repeat(156) }))).status, 'FAIL');
  assert.equal(checkMeta(ctxOf(two({ title: 'a'.repeat(60), desc: 'd'.repeat(155) }))).status, 'PASS');
});

test('meta: se cuentan puntos de código (no unidades UTF-16) y el título vacío falla', () => {
  assert.equal(checkMeta(ctxOf(two({ title: '\u{1F600}'.repeat(60) }))).status, 'PASS');
  assert.equal(checkMeta(ctxOf(two({ title: '' }))).status, 'FAIL');
});

test('meta: título o descripción iguales en ES y EN falla', () => {
  const r = checkMeta(ctxOf(two({ title: 'Igual', desc: 'a' }, { title: 'Igual', desc: 'b' })));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /título/);
});

// --- JavaScript ------------------------------------------------------------------------------
test('JavaScript: más de 15 360 bytes gzip falla; poco JavaScript aprueba', () => {
  const big = randomBytes(20000).toString('base64');
  assert.equal(checkJsBudget(ctxOf({ ...two(), 'dist/_astro/a.js': `var x="${big}";` })).status, 'FAIL');
  assert.equal(checkJsBudget(ctxOf({ ...two(), 'dist/_astro/a.js': 'var x=1;' })).status, 'PASS');
});

test('JavaScript: el script en línea cuenta en el presupuesto', () => {
  const big = randomBytes(20000).toString('base64');
  const inline = `<script>var x="${big}";</script>`;
  assert.equal(checkJsBudget(ctxOf(two({ body: inline }))).status, 'FAIL');
});

// --- carga inicial ------------------------------------------------------------------------------
test('carga inicial: más de 600 000 bytes (fuentes en disco) falla; una página ligera aprueba', () => {
  const css = '@font-face{font-family:A;src:url(/fonts/a.ttf) format("truetype")}';
  const files = { ...two({ head: csp() + '<link rel="stylesheet" href="/_astro/a.css">' }), 'dist/_astro/a.css': css };
  assert.equal(checkInitialLoad(ctxOf({ ...files, 'dist/fonts/a.ttf': randomBytes(650000) })).status, 'FAIL');
  assert.equal(checkInitialLoad(ctxOf({ ...files, 'dist/fonts/a.ttf': randomBytes(30000) })).status, 'PASS');
});

test('carga inicial: una imagen sin loading="lazy" cuenta en disco; con lazy no', () => {
  const img = (attrs) => `<img src="/media/a.png" width="10" height="10" alt="x"${attrs}>`;
  const big = { 'dist/media/a.png': randomBytes(650000) };
  assert.equal(checkInitialLoad(ctxOf({ ...two({ body: img('') }), ...big })).status, 'FAIL');
  assert.equal(checkInitialLoad(ctxOf({ ...two({ body: img(' loading="lazy"') }), ...big })).status, 'PASS');
});

// --- imágenes -------------------------------------------------------------------------------------
test('imágenes: un <img> sin width o height falla', () => {
  assert.equal(checkImages(ctxOf(two({ body: '<img src="/a.png" alt="x" width="1">' }))).status, 'FAIL');
  assert.equal(checkImages(ctxOf(two({ body: '<img src="/a.png" alt="x" width="1" height="1">' }))).status, 'PASS');
});

// --- CSP -------------------------------------------------------------------------------------------
test('CSP: ausente falla; con script en línea y hash correcto aprueba; con hash distinto falla', () => {
  assert.equal(checkCsp(ctxOf(two({ head: '' }))).status, 'FAIL');
  const body = 'var a=1;';
  assert.equal(checkCsp(ctxOf(two({ head: csp(` '${sha(body)}'`), body: `<script>${body}</script>` }))).status, 'PASS');
  const wrong = checkCsp(ctxOf(two({ head: csp(` '${sha('otro')}'`), body: `<script>${body}</script>` })));
  assert.equal(wrong.status, 'FAIL');
  assert.match(msgs(wrong), /hash/);
});

test('CSP: un script en línea sin hash, unsafe-inline, un <style> en línea o style="" fallan', () => {
  assert.equal(checkCsp(ctxOf(two({ body: '<script>var a=1;</script>' }))).status, 'FAIL');
  assert.equal(checkCsp(ctxOf(two({ head: csp(" 'unsafe-inline'") }))).status, 'FAIL');
  assert.equal(checkCsp(ctxOf(two({ body: '<style>a{}</style>' }))).status, 'FAIL');
  assert.equal(checkCsp(ctxOf(two({ body: '<p style="color:red">x</p>' }))).status, 'FAIL');
});

// --- recursos externos -------------------------------------------------------------------------------
test('externos: script, imagen, hoja de estilos o preconnect externos fallan', () => {
  for (const body of [
    '<script src="https://cdn.example/a.js"></script>',
    '<img src="//cdn.example/a.png" width="1" height="1" alt="">',
    '<link rel="stylesheet" href="https://cdn.example/a.css">',
    '<link rel="preconnect" href="https://fonts.example">',
    '<iframe src="/a"></iframe>',
  ]) {
    assert.equal(checkExternalResources(ctxOf(two({ body }))).status, 'FAIL', body);
  }
});

test('externos: @import y url() externos en CSS fallan; url() relativo aprueba', () => {
  const link = csp() + '<link rel="stylesheet" href="/_astro/a.css">';
  assert.equal(checkExternalResources(ctxOf({ ...two({ head: link }), 'dist/_astro/a.css': '@import "https://x.example/a.css";' })).status, 'FAIL');
  assert.equal(checkExternalResources(ctxOf({ ...two({ head: link }), 'dist/_astro/a.css': 'a{background:url(https://x.example/a.png)}' })).status, 'FAIL');
  assert.equal(checkExternalResources(ctxOf({ ...two({ head: link }), 'dist/_astro/a.css': 'a{background:url(/fonts/a.ttf)}' })).status, 'PASS');
});

test('externos: un <a> externo solo se admite si su destino está en release.json o contact.json', () => {
  const body = '<a href="https://github.example/r" rel="noopener noreferrer">x</a>';
  const r = checkExternalResources(ctxOf({ ...two({ body }), 'src/data/release.json': '{}', 'src/data/contact.json': '{}' }));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /github\.example/);
  const ok = checkExternalResources(ctxOf({ ...two({ body }), 'src/data/release.json': JSON.stringify({ releaseUrl: 'https://github.example/r' }), 'src/data/contact.json': '{}' }));
  assert.equal(ok.status, 'PASS', msgs(ok));
  const mailto = checkExternalResources(ctxOf({ ...two({ body: '<a href="mailto:a@b.co">x</a>' }), 'src/data/release.json': '{}', 'src/data/contact.json': '{}' }));
  assert.equal(mailto.status, 'PASS');
});

test('externos: fetch, XMLHttpRequest o sendBeacon en el JavaScript fallan', () => {
  assert.equal(checkExternalResources(ctxOf({ ...two(), 'dist/_astro/a.js': 'fetch("/x")' })).status, 'FAIL');
  assert.equal(checkExternalResources(ctxOf({ ...two(), 'dist/_astro/a.js': 'navigator.sendBeacon("/x")' })).status, 'FAIL');
});

// --- almacenamiento ---------------------------------------------------------------------------------------
test('almacenamiento: solo la clave fuga-tema en localStorage aprueba (literal o constante)', () => {
  const ok1 = checkStorage(ctxOf({ ...two(), 'dist/_astro/a.js': 'var t=`fuga-tema`;localStorage.getItem(t);localStorage.setItem(t,"x")' }));
  assert.equal(ok1.status, 'PASS', msgs(ok1));
  const ok2 = checkStorage(ctxOf(two({ body: "<script>localStorage.getItem('fuga-tema')</script>" })));
  assert.equal(ok2.status, 'PASS', msgs(ok2));
});

test('almacenamiento: otra clave, acceso no estático o APIs de seguimiento fallan', () => {
  for (const js of [
    'localStorage.getItem("otra")',
    'var k=f();localStorage.getItem(k)',
    'localStorage.clear()',
    'sessionStorage.setItem("a","b")',
    'indexedDB.open("x")',
    'var c=document.cookie',
    'navigator.geolocation.getCurrentPosition(f)',
    'var p=navigator.platform',
    'var h=navigator.hardwareConcurrency',
  ]) {
    assert.equal(checkStorage(ctxOf({ ...two(), 'dist/_astro/a.js': js })).status, 'FAIL', js);
  }
});

// R24.7 permite leer la cadena del agente de usuario para el aviso de iPhone/iPad, sin guardarla ni
// enviarla. La lectura sola aprueba; cualquier exfiltración la sigue marcando (fetch, sendBeacon, ...).
test('almacenamiento: leer navigator.userAgent aprueba (aviso de Apple, R24.7)', () => {
  assert.equal(checkStorage(ctxOf({ ...two(), 'dist/_astro/a.js': 'var u=navigator.userAgent;if(/iPhone/.test(u)){}' })).status, 'PASS');
});
