import { test } from 'node:test';
import assert from 'node:assert/strict';
import { resolveTheme } from '../src/lib/theme.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 200;

// Feature: fuga-landing, Property 1: Resolución de tema consistente con hora y valor guardado
// **Validates: Requirements 4.2, 4.3, 4.4**
test('Property 1: resolveTheme es consistente con hora y valor guardado', () => {
  forAll(ITERATIONS, (rng) => {
    const hour = rng.float(0, 24);
    const saved = rng.pick(['dia', 'noche', null, '', 'x', 'DIA', 'Noche', rng.string('abcxyz 01', 8)]);
    const r = resolveTheme(saved, hour);
    if (saved === 'dia' || saved === 'noche') {
      assert.deepEqual(r, { theme: saved, mode: saved });
    } else {
      assert.equal(r.mode, 'auto');
      assert.equal(r.theme, hour >= 6 && hour < 18 ? 'dia' : 'noche');
    }
  });
});

test('Property 1 (límites): 5.999, 6, 17.999, 18, 0 y 23.999', () => {
  const casos = [
    [5.999, 'noche'],
    [6, 'dia'],
    [17.999, 'dia'],
    [18, 'noche'],
    [0, 'noche'],
    [23.999, 'noche'],
  ];
  for (const [h, esperado] of casos) {
    assert.equal(resolveTheme(null, h).theme, esperado, `hora ${h}`);
  }
});
