import { test, after } from 'node:test';
import assert from 'node:assert/strict';
import { makeLanding, cleanup } from './helpers/tmp.mjs';
import { createContext } from '../scripts/lib/util.mjs';
import {
  checkForbiddenWords,
  checkProductName,
  checkPunctuationAndEmoji,
  checkGradients,
  checkVocabulary,
  checkUppercase,
} from '../scripts/checks/content.mjs';

after(cleanup);
const ctxOf = (files) => createContext(makeLanding(files).landing);
const msgs = (r) => r.details.join('\n');
const dicts = (es, en = es) => ({ 'src/i18n/es.json': JSON.stringify(es), 'src/i18n/en.json': JSON.stringify(en) });
const html = (lang, body) => `<!DOCTYPE html><html lang="${lang}"><head><title>t</title></head><body>${body}</body></html>`;

// --- Palabras_Prohibidas ------------------------------------------------------------------
test('Palabras_Prohibidas: "racha" en es.json falla con archivo, clave y palabra', () => {
  const r = checkForbiddenWords(ctxOf({ ...dicts({ a: { b: 'Sigue tu racha' } }, { a: { b: 'Keep going' } }) }));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /es\.json/);
  assert.match(msgs(r), /a\.b/);
  assert.match(msgs(r), /racha/);
});

test('Palabras_Prohibidas: la frase exacta de la Lista_Negaciones no falla, otra frase con la misma palabra sí', () => {
  const negs = { 'src/data/negations.json': JSON.stringify([{ lang: 'es', key: 'a.b', phrase: 'no bloquea apps' }]) };
  const ok = checkForbiddenWords(ctxOf({ ...dicts({ a: { b: 'FUGA no bloquea apps.' } }, { a: { b: 'ok' } }), ...negs }));
  assert.equal(ok.status, 'PASS', msgs(ok));
  const bad = checkForbiddenWords(ctxOf({ ...dicts({ a: { b: 'FUGA bloquea todo.' } }, { a: { b: 'ok' } }), ...negs }));
  assert.equal(bad.status, 'FAIL');
});

test('Palabras_Prohibidas: también se revisa el texto visible del HTML generado (y "límites diarios" se permite)', () => {
  const files = { ...dicts({ a: 'x' }, { a: 'y' }), 'dist/index.html': html('es', '<p>Racha de 3 días</p>') };
  const r = checkForbiddenWords(ctxOf(files));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /dist\/index\.html/);
  const ok = checkForbiddenWords(ctxOf({ ...dicts({ a: 'x' }, { a: 'y' }), 'dist/index.html': html('es', '<p>límites diarios</p>') }));
  assert.equal(ok.status, 'PASS', msgs(ok));
});

// --- FUGA en mayúsculas -------------------------------------------------------------------
test('FUGA: "Fuga" o "fuga" como nombre de producto falla; "com.fuga.app" y FUGA aprueban', () => {
  assert.equal(checkProductName(ctxOf(dicts({ a: 'La Fuga es una app' }, { a: 'ok' }))).status, 'FAIL');
  assert.equal(checkProductName(ctxOf(dicts({ a: 'ok' }, { a: 'fuga app' }))).status, 'FAIL');
  const ok = checkProductName(ctxOf(dicts({ a: 'FUGA y com.fuga.app.DYNAMIC' }, { a: 'FUGA' })));
  assert.equal(ok.status, 'PASS', msgs(ok));
});

// --- "!", emoji y flechas -------------------------------------------------------------------
test('signos: "!" y "¡" en un diccionario fallan; <!DOCTYPE> y comentarios HTML no son falsos positivos', () => {
  assert.equal(checkPunctuationAndEmoji(ctxOf(dicts({ a: '¡Hola!' }, { a: 'ok' }))).status, 'FAIL');
  const ok = checkPunctuationAndEmoji(ctxOf({ ...dicts({ a: 'Hola.' }, { a: 'Hi.' }), 'dist/index.html': html('es', '<!-- nota! --><p>Hola.</p>') }));
  assert.equal(ok.status, 'PASS', msgs(ok));
});

test('signos: emoji en el texto visible o en un diccionario falla', () => {
  const r = checkPunctuationAndEmoji(ctxOf({ ...dicts({ a: 'Hola.' }, { a: 'Hi.' }), 'dist/index.html': html('es', '<p>Listo \u{1F600}</p>') }));
  assert.equal(r.status, 'FAIL');
  assert.equal(checkPunctuationAndEmoji(ctxOf(dicts({ a: 'Sol \u2600\uFE0F' }, { a: 'ok' }))).status, 'FAIL');
});

test('signos: "→" o "->" en un botón o enlace falla; en un párrafo de HTML no', () => {
  assert.equal(checkPunctuationAndEmoji(ctxOf({ ...dicts({ a: 'x' }, { a: 'y' }), 'dist/index.html': html('es', '<a href="#a">Seguir →</a>') })).status, 'FAIL');
  assert.equal(checkPunctuationAndEmoji(ctxOf({ ...dicts({ a: 'x' }, { a: 'y' }), 'dist/index.html': html('es', '<button>Ir -></button>') })).status, 'FAIL');
  assert.equal(checkPunctuationAndEmoji(ctxOf({ ...dicts({ a: 'x' }, { a: 'y' }), 'dist/index.html': html('es', '<p>a -> b</p>') })).status, 'PASS');
});

// --- Degradados y backdrop-filter -----------------------------------------------------------
test('degradados: fuera de ClaroScene fallan; dentro de ClaroScene y en comentarios, no', () => {
  const grad = 'a { background: linear-gradient(red, blue); }';
  assert.equal(checkGradients(ctxOf({ 'src/styles/base.css': grad })).status, 'FAIL');
  assert.equal(checkGradients(ctxOf({ 'src/styles/base.css': 'a { backdrop-filter: blur(4px); }' })).status, 'FAIL');
  assert.equal(checkGradients(ctxOf({ 'src/components/Hero.astro': '<svg><radialGradient id="x"/></svg>' })).status, 'FAIL');
  assert.equal(checkGradients(ctxOf({ 'src/components/ClaroScene.astro': '<svg><linearGradient id="x"/></svg>' })).status, 'PASS');
  assert.equal(checkGradients(ctxOf({ 'src/styles/base.css': '/* sin backdrop-filter ni linear-gradient */ a { color: red; }' })).status, 'PASS');
});

test('degradados: en el HTML generado solo se admiten dentro del svg del Claro', () => {
  const claro = '<svg class="claro-scene"><linearGradient id="a"></linearGradient></svg>';
  assert.equal(checkGradients(ctxOf({ 'dist/index.html': html('es', claro) })).status, 'PASS');
  assert.equal(checkGradients(ctxOf({ 'dist/index.html': html('es', '<svg><linearGradient id="a"></linearGradient></svg>') })).status, 'FAIL');
});

// --- Vocabulario ------------------------------------------------------------------------------
test('vocabulario: "Visita" y "Session" como nombre de producto fallan; "Llegada" y "Stay" aprueban', () => {
  assert.equal(checkVocabulary(ctxOf(dicts({ a: 'Una Visita anotada' }, { a: 'Stay' }))).status, 'FAIL');
  assert.equal(checkVocabulary(ctxOf(dicts({ a: 'Llegada' }, { a: 'End the session' }))).status, 'FAIL');
  assert.equal(checkVocabulary(ctxOf(dicts({ a: 'Un visit' }, { a: 'Visit' }))).status, 'FAIL');
  assert.equal(checkVocabulary(ctxOf(dicts({ a: 'Llegada' }, { a: 'Stay and Arrival' }))).status, 'PASS');
});

// --- Mayúsculas sostenidas --------------------------------------------------------------------
test('uppercase: text-transform: uppercase falla; un comentario que lo menciona no', () => {
  assert.equal(checkUppercase(ctxOf({ 'src/styles/base.css': 'h2 { text-transform: uppercase; }' })).status, 'FAIL');
  assert.equal(checkUppercase(ctxOf({ 'src/styles/base.css': '/* sin text-transform: uppercase */ h2 { color: red }' })).status, 'PASS');
});
