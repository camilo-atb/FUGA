import { test } from 'node:test';
import assert from 'node:assert/strict';
import { findForbidden, checkEntries, checkLines, normalizeText } from '../src/lib/palabras.ts';

const NEG = [
  { lang: 'es', key: 'whatIs.body', phrase: 'no te regaña ni te bloquea' },
  { lang: 'es', key: 'x', phrase: 'sin rachas, puntos ni metas' },
  { lang: 'en', key: 'whatIs.body', phrase: "doesn't scold or block you" },
];
const words = (text, lang = 'es', neg = NEG, opts) => findForbidden(text, lang, neg, opts).map((o) => o.word);

test('"límites diarios" está permitido (excepción 17.5)', () => {
  assert.deepEqual(words('Ajusta tus límites diarios cuando quieras'), []);
  assert.deepEqual(words('your daily limits', 'en'), []);
});

test('"racha" fuera de una frase listada es un fallo, sin importar mayúsculas ni tildes', () => {
  for (const t of ['una racha', 'RACHA', 'Racha', 'rachá']) assert.deepEqual(words(t), ['racha'], t);
});

test('formas flexionadas en español e inglés', () => {
  for (const w of ['bloquea', 'bloqueado', 'restricción', 'rachas', 'logros', 'castigo', 'adicción', 'fallaste']) {
    assert.equal(words(`texto ${w} texto`).length, 1, w);
  }
  for (const w of ['blocked', 'blocks', 'streaks', 'restriction', 'achievements', 'failed', 'punishment']) {
    assert.equal(words(`text ${w} text`, 'en').length, 1, w);
  }
});

test('coincidencia por palabra completa: "bloqueador" no coincide con "bloquear"', () => {
  assert.deepEqual(words('un bloqueador de anuncios'), []);
});

test('"punto de luz" está permitido y "puntos" como recompensa es un fallo', () => {
  assert.deepEqual(words('un punto de luz'), []);
  assert.deepEqual(words('gana puntos cada día'), ['puntos']);
});

test('"debes" y "must" fallan sin excepción, salvo que estén registrados', () => {
  assert.deepEqual(words('debes volver'), ['debes']);
  assert.deepEqual(words('you must come back', 'en'), ['must']);
  const reg = [{ lang: 'en', key: 'req', phrase: 'the device must have NFC' }];
  assert.deepEqual(words('the device must have NFC', 'en', reg), []);
});

test('una frase exacta de la Lista_Negaciones del idioma correcto no produce ocurrencias', () => {
  for (const n of NEG) assert.deepEqual(words(n.phrase, n.lang), [], n.phrase);
  assert.deepEqual(words('FUGA no te regaña ni te bloquea: te recuerda.'), []);
});

test('una negación de otro idioma no se aplica', () => {
  assert.deepEqual(words('no te regaña ni te bloquea', 'en'), []); // palabras ES no son EN
  assert.deepEqual(words("doesn't scold or block you", 'es'), []); // 'block' no es palabra prohibida ES
  assert.deepEqual(words("doesn't scold or block you", 'en', []), ['block']);
});

test('el filtro por clave restringe qué negaciones valen', () => {
  assert.deepEqual(words('no te regaña ni te bloquea', 'es', NEG, { key: 'otra.clave' }), ['bloquea']);
  assert.deepEqual(words('no te regaña ni te bloquea', 'es', NEG, { key: 'whatIs.body' }), []);
});

test('formato del mensaje con archivo, clave o línea y palabra', () => {
  assert.deepEqual(checkEntries([['a.b', 'una racha']], 'es', [], 'es.json'), [
    'es.json: clave a.b: palabra prohibida "racha"',
  ]);
  assert.deepEqual(checkLines('ok\nuna racha', 'es', [], 'Hero.astro'), [
    'Hero.astro: línea 2: palabra prohibida "racha"',
  ]);
});

test('normalizeText quita tildes y pasa a minúsculas', () => {
  assert.equal(normalizeText('Límite RACHÁ'), 'limite racha');
});
