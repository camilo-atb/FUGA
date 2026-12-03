import { test } from 'node:test';
import assert from 'node:assert/strict';
import { compareSymbol } from '../src/lib/symbol.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 300;
const PATH_CHARS = 'MmLlCcZz0123456789.- ';

function genSvg(rng) {
  const paths = Array.from({ length: rng.int(1, 4) }, () => {
    const fill = `#${rng.string('0123456789ABCDEF', 6).padEnd(6, '0')}`;
    const d = rng.string(PATH_CHARS, 40) || 'M0 0Z';
    return `  <path fill="${fill}" d="${d}"/>`;
  });
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 96 96">\n${paths.join('\n')}\n</svg>\n`;
}

// Feature: fuga-landing, Property 7: La comparación de identidad de los SVG de símbolo es reflexiva y detecta cualquier divergencia
// **Validates: Requirements 6.10**
test('Property 7: reflexiva y detecta la modificación de un solo carácter', () => {
  forAll(ITERATIONS, (rng) => {
    const c = genSvg(rng);
    assert.equal(compareSymbol(c, c), 'idéntico');
    // Cambia un carácter dentro del contenido significativo (antes del salto final).
    const limite = c.trimEnd().length;
    const i = rng.int(0, limite - 1);
    const original = c[i];
    let nuevo = rng.pick(Array.from('MmLlCcZz0123456789.-xyz'));
    if (nuevo === original) nuevo = original === 'q' ? 'w' : 'q';
    const c2 = c.slice(0, i) + nuevo + c.slice(i + 1);
    assert.equal(compareSymbol(c, c2), 'diferente', `posición ${i}: ${JSON.stringify(original)} -> ${JSON.stringify(nuevo)}`);
  });
});
