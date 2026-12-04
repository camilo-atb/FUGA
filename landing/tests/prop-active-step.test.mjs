import { test } from 'node:test';
import assert from 'node:assert/strict';
import { activeStep } from '../src/lib/steps.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 200;

function cajas(rng) {
  let top = rng.float(-500, 500);
  const boxes = [];
  for (let i = 0; i < 4; i++) {
    const alto = rng.float(200, 1200);
    boxes.push({ top, bottom: top + alto });
    // Huecos en [0, 80]; con probabilidad 1/4 el hueco es exactamente 0.
    top += alto + (rng.int(0, 3) === 0 ? 0 : rng.float(0, 80));
  }
  return boxes;
}

// Feature: fuga-landing, Property 10: El paso activo es una función total, contenida y monótona de la posición
// **Validates: Requirements 21.3, 21.4**
test('Property 10: rango [1,4], contención, extremos, hueco y monotonía', () => {
  forAll(ITERATIONS, (rng) => {
    const boxes = cajas(rng);
    const center = rng.float(boxes[0].top - 300, boxes[3].bottom + 300);
    const previous = rng.int(1, 4);
    const r = activeStep(boxes, center, previous);
    assert.ok(Number.isInteger(r) && r >= 1 && r <= 4, `rango: ${r}`);
    if (center < boxes[0].top) assert.equal(r, 1);
    if (center >= boxes[3].bottom) assert.equal(r, 4);
    const dentro = boxes.findIndex((b) => center >= b.top && center < b.bottom);
    if (dentro >= 0) assert.equal(r, dentro + 1, 'contención');
    else if (center >= boxes[0].top && center < boxes[3].bottom) assert.equal(r, previous, 'hueco');

    // Barrido creciente alimentando cada resultado como previous: no decrece.
    let prev = 1;
    let anterior = 1;
    const desde = boxes[0].top - 100;
    const hasta = boxes[3].bottom + 100;
    for (let c = desde; c <= hasta; c += (hasta - desde) / 120) {
      prev = activeStep(boxes, c, prev);
      assert.ok(prev >= anterior, `monotonía en c=${c}`);
      anterior = prev;
    }
  });
});

test('Property 10: casos límite top_i, bottom_i y huecos de 0', () => {
  forAll(ITERATIONS, (rng) => {
    const boxes = [];
    let top = rng.float(0, 100);
    for (let i = 0; i < 4; i++) {
      const alto = rng.float(200, 1200);
      boxes.push({ top, bottom: top + alto });
      top += alto; // huecos de 0
    }
    boxes.forEach((b, i) => {
      assert.equal(activeStep(boxes, b.top, 1), i + 1, `center = top_${i + 1}`);
      const enBottom = activeStep(boxes, b.bottom, 1);
      assert.equal(enBottom, Math.min(4, i + 2), `center = bottom_${i + 1}`);
    });
  });
});
