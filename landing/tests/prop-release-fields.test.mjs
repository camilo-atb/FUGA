import { test } from 'node:test';
import assert from 'node:assert/strict';
import { normalizeSha256, normalizeSizeMB } from '../src/lib/release.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 300;
const HEX = '0123456789abcdefABCDEF';

function genSha(rng) {
  switch (rng.int(0, 4)) {
    case 0:
      return '';
    case 1:
      return rng.string(HEX, 0).padEnd(64, 'a').replace(/a/g, () => HEX[rng.int(0, HEX.length - 1)]);
    case 2:
      return rng.string(HEX, 80);
    case 3:
      return Array.from({ length: 64 }, () => rng.pick(Array.from(HEX + 'gxz '))).join('');
    default:
      return rng.string('abcdefghij0123456789', 70);
  }
}

function genSize(rng) {
  return rng.pick([
    null,
    undefined,
    '',
    rng.float(0.01, 500),
    0,
    -rng.float(0.01, 100),
    Number.NaN,
    Infinity,
    -Infinity,
    String(rng.int(1, 100)),
    'abc',
  ]);
}

// Feature: fuga-landing, Property 6: Campos numéricos/hash inválidos o vacíos se omiten sin excepción
// **Validates: Requirements 12.7, 12.9**
test('Property 6: sha256 se clasifica como valor, ausente o inválido sin excepciones', () => {
  forAll(ITERATIONS, (rng) => {
    const v = genSha(rng);
    let r;
    assert.doesNotThrow(() => (r = normalizeSha256(v)));
    if (v === '') assert.equal(r.kind, 'ausente');
    else if (/^[0-9a-fA-F]{64}$/.test(v)) assert.deepEqual(r, { kind: 'valor', value: v });
    else assert.equal(r.kind, 'inválido');
  });
});

test('Property 6: tamanoMB se clasifica como valor, ausente o inválido sin excepciones', () => {
  forAll(ITERATIONS, (rng) => {
    const v = genSize(rng);
    let r;
    assert.doesNotThrow(() => (r = normalizeSizeMB(v)));
    if (v === null || v === undefined || v === '') assert.equal(r.kind, 'ausente');
    else if (typeof v === 'number' && Number.isFinite(v) && v > 0) assert.deepEqual(r, { kind: 'valor', value: v });
    else assert.equal(r.kind, 'inválido');
  });
});
