import { test, after } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { makeLanding, cleanup } from './helpers/tmp.mjs';
import { createContext } from '../scripts/lib/util.mjs';
import {
  checkI18nParity,
  checkI18nEmpty,
  checkGradle,
  checkSymbols,
  checkReleaseUrls,
  checkReleaseFields,
  checkContact,
  checkMedia,
  checkMediaPending,
  checkFuentes,
  checkReferenceFiles,
  checkReleasePending,
  parseFuentesTable,
} from '../scripts/checks/structure.mjs';

after(cleanup);
const real = (p) => readFileSync(fileURLToPath(new URL(p, import.meta.url)), 'utf8');
const ctxOf = (files) => createContext(makeLanding(files).landing);
const msgs = (r) => r.details.join('\n');

// --- i18n ---------------------------------------------------------------------------------
test('i18n: una clave que falta en en.json falla con la clave y el archivo', () => {
  const ctx = ctxOf({
    'src/i18n/es.json': JSON.stringify({ a: { b: 'x' } }),
    'src/i18n/en.json': JSON.stringify({ a: {} }),
  });
  const r = checkI18nParity(ctx);
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /a\.b/);
  assert.match(msgs(r), /en\.json/);
});

test('i18n: árboles iguales aprueban; un valor vacío o en blanco falla con clave y archivo', () => {
  const ok = ctxOf({
    'src/i18n/es.json': JSON.stringify({ a: 'x' }),
    'src/i18n/en.json': JSON.stringify({ a: 'y' }),
  });
  assert.equal(checkI18nParity(ok).status, 'PASS');
  assert.equal(checkI18nEmpty(ok).status, 'PASS');
  const bad = ctxOf({
    'src/i18n/es.json': JSON.stringify({ a: { b: '   ' } }),
    'src/i18n/en.json': JSON.stringify({ a: { b: '' } }),
  });
  const r = checkI18nEmpty(bad);
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /es\.json.*a\.b/);
  assert.match(msgs(r), /en\.json.*a\.b/);
});

// --- Gradle -------------------------------------------------------------------------------
test('Gradle: la cadena "landing" en settings o build.gradle falla; sin ella aprueba', () => {
  assert.equal(checkGradle(ctxOf({ '../settings.gradle.kts': 'include(":app")', '../app/build.gradle.kts': 'plugins {}' })).status, 'PASS');
  const a = checkGradle(ctxOf({ '../settings.gradle.kts': 'include(":app")\ninclude(":landing")' }));
  assert.equal(a.status, 'FAIL');
  assert.match(msgs(a), /settings\.gradle\.kts/);
  const b = checkGradle(ctxOf({ '../app/build.gradle.kts': 'srcDir("../landing/dist")' }));
  assert.equal(b.status, 'FAIL');
  assert.match(msgs(b), /build\.gradle\.kts/);
});

// --- Símbolos -----------------------------------------------------------------------------
const dual = real('../../branding/fuga-symbol.svg');
const mono = real('../../branding/fuga-symbol-mono.svg');
const favicon = real('../public/favicon.svg');
const pathsOf = (svg) => [...svg.matchAll(/<path\b[^>]*>/g)].map((m) => m[0]);
const inner = (svg) => svg.replace(/^[\s\S]*?<svg\b[^>]*>/, '').replace(/<\/svg>[\s\S]*$/, '');
const pageWith = (night, day) =>
  `<html lang="es"><body><svg class="simbolo simbolo--noche" viewBox="0 0 96 96" aria-hidden="true">${night}</svg>` +
  `<svg class="simbolo simbolo--dia" viewBox="0 0 96 96" aria-hidden="true">${day}</svg></body></html>`;
const monoInk = (svg) => inner(svg).replaceAll('#8ED1AA', 'var(--primario)');

function symbolTree({ night = inner(dual), day = monoInk(mono), fav = favicon } = {}) {
  const html = pageWith(night, day);
  return {
    '../branding/fuga-symbol.svg': dual,
    '../branding/fuga-symbol-mono.svg': mono,
    'public/favicon.svg': fav,
    'dist/index.html': html,
    'dist/en/index.html': html,
  };
}

test('símbolos: las copias exactas y el favicon de la landing aprueban', () => {
  assert.equal(checkSymbols(ctxOf(symbolTree())).status, 'PASS');
});

test('símbolos: un cambio en la geometría de la copia de noche falla', () => {
  const bad = inner(dual).replace('M25 27', 'M25 28');
  const r = checkSymbols(ctxOf(symbolTree({ night: bad })));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /noche/);
});

test('símbolos: favicon sin rect #0E1B20 o con escala mayor que 0,7 falla', () => {
  assert.equal(checkSymbols(ctxOf(symbolTree({ fav: favicon.replace('#0E1B20', '#000000') }))).status, 'FAIL');
  const big = checkSymbols(ctxOf(symbolTree({ fav: favicon.replace('scale(0.7)', 'scale(0.9)') })));
  assert.equal(big.status, 'FAIL');
  assert.match(msgs(big), /escala/);
  assert.ok(pathsOf(favicon).length === 3);
});

// --- Release / contacto -------------------------------------------------------------------
const rel = (o) => ({ 'src/data/release.json': JSON.stringify({ minAndroid: '10 (API 29)', ...o }) });

test('release: una URL http:// falla con el archivo y el campo', () => {
  const r = checkReleaseUrls(ctxOf(rel({ apkUrl: 'http://x.example/a.apk' })));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /release\.json/);
  assert.match(msgs(r), /apkUrl/);
  assert.equal(checkReleaseUrls(ctxOf(rel({ apkUrl: 'https://x.example/a.apk', releaseUrl: 'https://x.example/r' }))).status, 'PASS');
  assert.equal(checkReleaseUrls(ctxOf(rel({}))).status, 'PASS');
});

test('release: sha256 de 63 caracteres y tamanoMB no positivo fallan; valores válidos o vacíos aprueban', () => {
  assert.equal(checkReleaseFields(ctxOf(rel({ sha256: 'a'.repeat(63) }))).status, 'FAIL');
  assert.equal(checkReleaseFields(ctxOf(rel({ tamanoMB: 0 }))).status, 'FAIL');
  assert.equal(checkReleaseFields(ctxOf(rel({ sha256: 'aB'.repeat(32), tamanoMB: 12.5 }))).status, 'PASS');
  assert.equal(checkReleaseFields(ctxOf(rel({ sha256: '', tamanoMB: null }))).status, 'PASS');
});

test('release y contacto vacíos se reportan como PENDIENTE (no como fallo)', () => {
  const ctx = ctxOf({ ...rel({}), 'src/data/contact.json': JSON.stringify({ nombre: '', portafolio: '', github: '', linkedin: '', correo: '' }) });
  const r = checkReleasePending(ctx);
  assert.equal(r.status, 'PENDIENTE');
  assert.match(msgs(r), /apkUrl/);
  assert.match(msgs(r), /contact\.json/);
  assert.equal(checkContact(ctx).status, 'PASS');
});

test('contacto: una URL http:// o un correo inválido falla', () => {
  const r = checkContact(ctxOf({ 'src/data/contact.json': JSON.stringify({ nombre: '', portafolio: 'http://x.example', github: '', linkedin: '', correo: 'no-es-correo' }) }));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /portafolio/);
  assert.match(msgs(r), /correo/);
});

// --- Medios -------------------------------------------------------------------------------
const slot = (id, dia, noche) => ({ id, tipo: 'captura', alt: { es: 'a', en: 'b' }, dia, noche });

test('medios: una ruta inexistente falla con la ranura y el campo; una existente aprueba', () => {
  const missing = ctxOf({ 'src/data/media.json': JSON.stringify([slot('hero-inicio', 'no.png', '')]) });
  const r = checkMedia(missing);
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /hero-inicio/);
  assert.match(msgs(r), /dia/);
  const present = ctxOf({ 'src/data/media.json': JSON.stringify([slot('hero-inicio', 'si.png', '')]), 'public/media/si.png': 'x' });
  assert.equal(checkMedia(present).status, 'PASS');
});

test('medios: ranuras pendientes y parciales se listan como PENDIENTE', () => {
  const ctx = ctxOf({
    'src/data/media.json': JSON.stringify([slot('paso-1', '', ''), slot('paso-2', 'media/a.png', ''), slot('paso-3', 'media/a.png', 'media/b.png')]),
  });
  const r = checkMediaPending(ctx);
  assert.equal(r.status, 'PENDIENTE');
  assert.match(msgs(r), /paso-1.*pendiente/i);
  assert.match(msgs(r), /paso-2.*parcial/i);
  assert.ok(!/paso-3/.test(msgs(r)));
});

// --- Tabla_Fuentes ------------------------------------------------------------------------
const table = (rows) =>
  ['## Tabla_Fuentes', '', '| Id | Texto ES | Texto EN | Origen | Ubicación | Estado |', '|---|---|---|---|---|---|', ...rows].join('\n');
const fuentesTree = ({ rows, ids, afirmaciones, files = {} }) => ({
  'src/data/fuentes.json': JSON.stringify({ afirmaciones, ids }),
  'src/i18n/es.json': JSON.stringify({ k: 'Texto uno' }),
  'src/i18n/en.json': JSON.stringify({ k: 'Text one' }),
  'README.md': table(rows),
  '../README.md': '# FUGA',
  ...files,
});
const ROW = '| S01 | Texto uno | Text one | README.md | Introducción | Confirmada |';
const IDS = { S01: { origen: 'README.md', ubicacion: 'Introducción' } };

test('Tabla_Fuentes: parseFuentesTable lee las filas con sus seis columnas', () => {
  const rows = parseFuentesTable(table([ROW]));
  assert.deepEqual(rows, [{ id: 'S01', es: 'Texto uno', en: 'Text one', origen: 'README.md', ubicacion: 'Introducción', estado: 'Confirmada' }]);
});

test('Tabla_Fuentes: una fila Confirmada con origen permitido y archivo existente aprueba', () => {
  const r = checkFuentes(ctxOf(fuentesTree({ rows: [ROW], ids: IDS, afirmaciones: { k: ['S01'] } })));
  assert.equal(r.status, 'PASS', msgs(r));
});

test('Tabla_Fuentes: un id referenciado sin fila falla', () => {
  const r = checkFuentes(ctxOf(fuentesTree({ rows: [], ids: IDS, afirmaciones: { k: ['S01'] } })));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /S01/);
});

test('Tabla_Fuentes: una fila Confirmada sin archivo de origen o con origen no permitido falla', () => {
  const noFile = checkFuentes(ctxOf(fuentesTree({ rows: [ROW.replace('README.md |', 'docs/delivery-state.md |')], ids: { S01: { origen: 'docs/delivery-state.md', ubicacion: 'Introducción' } }, afirmaciones: { k: ['S01'] } })));
  assert.equal(noFile.status, 'FAIL');
  assert.match(msgs(noFile), /S01.*no existe/);
  const notAllowed = checkFuentes(ctxOf(fuentesTree({ rows: [ROW.replace('README.md |', 'docs/otro.md |')], ids: { S01: { origen: 'docs/otro.md', ubicacion: 'Introducción' } }, afirmaciones: { k: ['S01'] }, files: { '../docs/otro.md': 'x' } })));
  assert.equal(notAllowed.status, 'FAIL');
  assert.match(msgs(notAllowed), /origen no permitido/);
});

test('Tabla_Fuentes: una fila Pendiente aprueba pero queda listada', () => {
  const r = checkFuentes(ctxOf(fuentesTree({ rows: [ROW.replace('Confirmada', 'Pendiente')], ids: IDS, afirmaciones: { k: ['S01'] } })));
  assert.equal(r.status, 'PASS');
  assert.match(msgs(r), /Pendiente.*S01/);
});

test('Tabla_Fuentes: el texto de la fila debe coincidir con el diccionario', () => {
  const r = checkFuentes(ctxOf(fuentesTree({ rows: [ROW.replace('Texto uno', 'Otro texto')], ids: IDS, afirmaciones: { k: ['S01'] } })));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /S01.*ES/);
});

// --- Archivos de referencia fuera de dist/ y public/ ---------------------------------------
test('referencia: un archivo de referencia en dist/ o public/ falla', () => {
  assert.equal(checkReferenceFiles(ctxOf({ 'dist/index.html': '<html></html>', 'public/favicon.svg': '<svg/>' })).status, 'PASS');
  const r = checkReferenceFiles(ctxOf({ 'dist/escena-dia.svg': '<svg/>', 'public/referencia-escena.png': 'x' }));
  assert.equal(r.status, 'FAIL');
  assert.match(msgs(r), /escena-dia\.svg/);
  assert.match(msgs(r), /referencia-escena\.png/);
});
