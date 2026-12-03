import { test } from 'node:test';
import assert from 'node:assert/strict';
import { discPosition } from '../src/lib/theme.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 200;
const EPS = 1e-9;

// Feature: fuga-landing, Property 2: La posición del disco permanece dentro del lienzo
// **Validates: Requirements 5.7, 5.8, 5.9**
test('Property 2: t, x e y quedan dentro de sus rangos para ambos temas y cualquier hora', () => {
  forAll(ITERATIONS, (rng) => {
    const theme = rng.pick(['dia', 'noche']);
    const hour = rng.float(0, 24);
    const { t, x, y } = discPosition(theme, hour, 1440, 720);
    assert.ok(t >= 0 && t <= 1, `t=${t}`);
    assert.ok(x >= 172.8 - EPS && x <= 1267.2 + EPS, `x=${x}`);
    assert.ok(y >= 115.2 - EPS && y <= 360 + EPS, `y=${y}`);
  });
});

test('Property 2 (ejemplo 5.9): tema día a las 21 h da t = 0,25', () => {
  assert.ok(Math.abs(discPosition('dia', 21).t - 0.25) < EPS);
});

test('Property 2 (frontera módulo 12): el fin exacto del periodo vuelve a t = 0', () => {
  // Comportamiento observado y documentado: a las 18:00 en tema día (y a las 6:00 en noche)
  // el desplazamiento es 12 h; el módulo 12 lo lleva a 0, es decir, al inicio del periodo.
  // Justo antes (17.999) t es casi 1, de modo que no hay posiciones fuera del lienzo.
  assert.equal(discPosition('dia', 18).t, 0);
  assert.equal(discPosition('noche', 6).t, 0);
  assert.ok(discPosition('dia', 17.999).t > 0.999);
  assert.ok(discPosition('noche', 5.999).t > 0.999);
});
