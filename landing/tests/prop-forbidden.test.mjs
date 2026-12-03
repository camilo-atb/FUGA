import { test } from 'node:test';
import assert from 'node:assert/strict';
import { findForbidden, FORBIDDEN } from '../src/lib/palabras.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 300;
const FILLER = 'abcdefghijklmnopqrstuvwxyz ,.:;áéíóúñ';
const NEG = [
  { lang: 'es', key: 'a', phrase: 'no te regaña ni te bloquea' },
  { lang: 'es', key: 'b', phrase: 'sin rachas, puntos ni metas' },
  { lang: 'en', key: 'a', phrase: "doesn't scold or block you" },
  { lang: 'en', key: 'b', phrase: 'no streaks, points or goals' },
];

// Variaciones de mayúsculas y tildes aplicables a una palabra prohibida.
function variant(rng, word) {
  const acentos = { a: 'á', e: 'é', i: 'í', o: 'ó', u: 'ú' };
  let out = '';
  for (const ch of word) {
    let c = ch;
    if (acentos[c] && rng.int(0, 3) === 0) c = acentos[c];
    if (rng.bool()) c = c.toUpperCase();
    out += c;
  }
  return out;
}

// Feature: fuga-landing, Property 4: Detección de Palabras_Prohibidas invariante a mayúsculas y tildes
// **Validates: Requirements 17.3, 17.4, 17.7**
test('Property 4: una palabra prohibida insertada en texto arbitrario siempre se detecta', () => {
  forAll(ITERATIONS, (rng) => {
    const lang = rng.pick(['es', 'en']);
    const word = rng.pick(FORBIDDEN[lang]);
    const antes = rng.string(FILLER, 20);
    const despues = rng.string(FILLER, 20);
    const texto = `${antes} ${variant(rng, word)} ${despues}`;
    // El relleno no contiene ninguna frase de la lista ni forma exacta de excepción.
    const found = findForbidden(texto, lang, NEG);
    assert.ok(found.length >= 1, `no se detectó "${word}" en ${JSON.stringify(texto)}`);
  });
});

test('Property 4: cada frase exacta de la Lista_Negaciones da 0 ocurrencias en su idioma', () => {
  forAll(ITERATIONS, (rng) => {
    const n = rng.pick(NEG);
    const texto = variant(rng, n.phrase);
    assert.equal(findForbidden(texto, n.lang, NEG).length, 0, JSON.stringify(texto));
    assert.equal(findForbidden(n.phrase, n.lang, NEG, { key: n.key }).length, 0);
  });
});
