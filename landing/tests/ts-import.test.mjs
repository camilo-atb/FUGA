import { test } from 'node:test';
import assert from 'node:assert/strict';
import { withBase } from '../src/lib/base.ts';
import { createRng, forAll } from './helpers/prng.mjs';

test('Node admite importar .ts de src/lib desde las pruebas', () => {
  assert.equal(withBase('/x', '/'), '/x');
  assert.equal(withBase('/x', '/FUGA'), '/FUGA/x');
});

test('el PRNG es reproducible con la misma semilla', () => {
  const a = createRng(42);
  const b = createRng(42);
  for (let i = 0; i < 20; i++) assert.equal(a.next(), b.next());
});

test('forAll informa la semilla y la iteración al fallar', () => {
  assert.throws(
    () =>
      forAll(5, (_rng, i) => {
        if (i === 3) throw new Error('boom');
      }, 7),
    /semilla=7.*iteración=3/s,
  );
});
