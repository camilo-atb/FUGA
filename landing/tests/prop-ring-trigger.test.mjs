import { test } from 'node:test';
import assert from 'node:assert/strict';
import { ringTrigger } from '../src/lib/steps.ts';
import { forAll } from './helpers/prng.mjs';

// Feature: fuga-landing, Property 11: El anillo se dispara como máximo una vez, en la primera visita al paso 3
// **Validates: Requirements 22.1, 22.2**
test('Property 11: ringTrigger sobre secuencias de pasos', () => {
  forAll(200, (rng) => {
    const largo = rng.int(0, 50);
    const secuencia = Array.from({ length: largo }, () => rng.int(1, 4));
    let played = false;
    const plays = [];
    secuencia.forEach((active, i) => {
      const r = ringTrigger(played, active);
      if (r.play) plays.push(i);
      played = r.played;
    });
    const primero3 = secuencia.indexOf(3);
    assert.ok(plays.length <= 1, `como máximo un play: ${plays}`);
    assert.equal(plays.length, primero3 >= 0 ? 1 : 0, 'exactamente uno si hay un 3');
    if (primero3 >= 0) assert.equal(plays[0], primero3, 'en el primer índice que vale 3');
    assert.equal(played, primero3 >= 0, 'played si y solo si hay un 3');
  });
});
