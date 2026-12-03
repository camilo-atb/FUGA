import { test } from 'node:test';
import assert from 'node:assert/strict';
import { isHttpsUrl } from '../src/lib/release.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 300;
const HOSTS_OK = ['example.com', 'a-b.org', 'localhost', 'sub.dominio.es', '127.0.0.1'];
const SCHEMES = ['https', 'http', 'ftp', '', null];

// Feature: fuga-landing, Property 8: Validación de URL acepta únicamente https:// bien formadas
// **Validates: Requirements 12.6, 16.6**
test('Property 8: se acepta si y solo si esquema https, host no vacío y sin espacios', () => {
  forAll(ITERATIONS, (rng) => {
    const scheme = rng.pick(SCHEMES);
    const hostKind = rng.pick(['valido', 'vacio', 'espacios']);
    const host = hostKind === 'valido' ? rng.pick(HOSTS_OK) : hostKind === 'vacio' ? '' : 'ex ample.com';
    const path = rng.bool() ? '' : '/' + rng.string('abc/-_.=&%', 10);
    const url = scheme === null ? `${host}${path}` : `${scheme}://${host}${path}`;
    const esperado = scheme === 'https' && hostKind === 'valido';
    assert.equal(isHttpsUrl(url), esperado, JSON.stringify(url));
  });
});

test('Property 8 (espacios en la ruta): se rechaza', () => {
  assert.equal(isHttpsUrl('https://example.com/a b'), false);
});
