import { test } from 'node:test';
import assert from 'node:assert/strict';
import { activeStep, ringTrigger } from '../src/lib/steps.ts';

// Cuatro cajas contiguas de 600 px desde 0.
const contiguas = [0, 600, 1200, 1800].map((top) => ({ top, bottom: top + 600 }));

test('activeStep: ejemplos de design.md con cajas contiguas', () => {
  assert.equal(activeStep(contiguas, 650, 1), 2);
  assert.equal(activeStep(contiguas, 600, 1), 2, 'límite superior inclusivo');
  assert.equal(activeStep(contiguas, 599.9, 1), 1);
  assert.equal(activeStep(contiguas, -10, 3), 1, 'antes de la primera caja');
  assert.equal(activeStep(contiguas, 2500, 1), 4, 'después de la última caja');
  assert.equal(activeStep(contiguas, 2400, 1), 4, 'bottom exclusivo de la última');
});

test('activeStep: un hueco conserva el paso previo', () => {
  const hueco = [
    { top: 0, bottom: 600 },
    { top: 640, bottom: 1240 },
  ];
  assert.equal(activeStep(hueco, 620, 1), 1);
  assert.equal(activeStep(hueco, 620, 2), 2);
});

test('activeStep: lista vacía devuelve 1 y un previous fuera de rango se acota', () => {
  assert.equal(activeStep([], 100, 3), 1);
  const hueco = [
    { top: 0, bottom: 10 },
    { top: 20, bottom: 30 },
  ];
  assert.equal(activeStep(hueco, 15, 9), 2);
  assert.equal(activeStep(hueco, 15, 0), 1);
});

test('ringTrigger: dispara una sola vez al llegar al paso 3', () => {
  assert.deepEqual(ringTrigger(false, 3), { play: true, played: true });
  assert.deepEqual(ringTrigger(true, 3), { play: false, played: true });
  assert.deepEqual(ringTrigger(false, 2), { play: false, played: false });
  assert.deepEqual(ringTrigger(true, 1), { play: false, played: true });
  assert.deepEqual(ringTrigger(false, 4), { play: false, played: false });
});
