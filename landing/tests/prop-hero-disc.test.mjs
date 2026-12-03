import { test } from 'node:test';
import assert from 'node:assert/strict';
import { heroDiscPosition, pxToViewBox } from '../src/lib/hero.ts';
import { discPosition } from '../src/lib/theme.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 200;
const EPS = 1e-6;

// Feature: fuga-landing, Property 9: El disco del héroe permanece en su zona y la conversión
// a unidades del viewBox es invertible
// **Validates: Requirements 5.7, 5.12, 5.17, 20.2, 20.3**
test('Property 9: rangos de px por disposición, t igual al de discPosition', () => {
  forAll(ITERATIONS, (rng) => {
    const theme = rng.pick(['dia', 'noche']);
    const h = rng.float(0, 24);
    const vw = rng.float(320, 2560);
    const vh = rng.float(560, 1400);
    const layout = rng.pick(['desktop', 'mobile']);
    const d = heroDiscPosition(theme, h, vw, vh, layout);
    assert.equal(d.t, discPosition(theme, h).t);
    if (layout === 'desktop') {
      assert.ok(d.px.x >= 0.66 * vw - EPS && d.px.x <= 0.9 * vw + EPS, `x=${d.px.x}`);
      assert.ok(d.px.y >= 0.16 * vh - EPS && d.px.y <= 0.44 * vh + EPS, `y=${d.px.y}`);
    } else {
      assert.ok(d.px.x >= 0.5 * vw - EPS && d.px.x <= 0.78 * vw + EPS, `x=${d.px.x}`);
      assert.ok(d.px.y >= 96 - EPS && d.px.y <= 136 + EPS, `y=${d.px.y}`);
    }
  });
});

test('Property 9: pxToViewBox es invertible respecto de la transformación slice', () => {
  forAll(ITERATIONS, (rng) => {
    const vw = rng.float(320, 2560);
    const vh = rng.float(560, 1400);
    const x = rng.float(0, vw);
    const y = rng.float(0, vh);
    const v = pxToViewBox(x, y, vw, vh);
    const s = Math.max(vw / 1440, vh / 720);
    const ox = (vw - 1440 * s) / 2;
    const oy = (vh - 720 * s) / 2;
    assert.ok(Math.abs(v.x * s + ox - x) < EPS);
    assert.ok(Math.abs(v.y * s + oy - y) < EPS);
  });
});

test('Property 9 (límites): horas 6, 12, 17,999, 18 y 0; anchos 320 y 768', () => {
  for (const theme of ['dia', 'noche']) {
    for (const h of [6, 12, 17.999, 18, 0]) {
      for (const vw of [320, 768]) {
        const m = heroDiscPosition(theme, h, vw, 800, 'mobile');
        assert.ok(m.px.y >= 96 - EPS && m.px.y <= 136 + EPS);
        const d = heroDiscPosition(theme, h, vw, 800, 'desktop');
        assert.ok(d.px.x >= 0.66 * vw - EPS && d.px.x <= 0.9 * vw + EPS);
      }
    }
  }
});
