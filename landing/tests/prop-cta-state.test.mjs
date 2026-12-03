import { test } from 'node:test';
import assert from 'node:assert/strict';
import { ctaState, isHttpsUrl, parseReleaseConfig } from '../src/lib/release.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 300;

function genUrlField(rng) {
  return rng.pick([
    '',
    `https://${rng.pick(['example.com', 'a.org'])}/${rng.string('abc', 5)}`,
    rng.pick(['http://x.com', 'ftp://x', 'https://', 'no es url', 'https://a b']),
  ]);
}

// Feature: fuga-landing, Property 5: Validación de Config_Release determina el estado del CTA de forma determinista
// **Validates: Requirements 12.3, 12.5, 12.6**
test('Property 5: el CTA se habilita si y solo si apkUrl y releaseUrl son https válidas', () => {
  forAll(ITERATIONS, (rng) => {
    const apkUrl = genUrlField(rng);
    const releaseUrl = genUrlField(rng);
    let estado;
    assert.doesNotThrow(() => {
      estado = ctaState({ apkUrl, releaseUrl });
      parseReleaseConfig({ apkUrl, releaseUrl });
    });
    const ambas = isHttpsUrl(apkUrl) && isHttpsUrl(releaseUrl);
    assert.equal(estado.enabled, ambas);
    // El destino es releaseUrl y nunca apkUrl.
    assert.equal(estado.href, ambas ? releaseUrl : null);
    if (ambas && apkUrl !== releaseUrl) assert.notEqual(estado.href, apkUrl);
    // Tras parsear, un campo inválido se omite y el CTA no se habilita.
    const { value } = parseReleaseConfig({ apkUrl, releaseUrl });
    assert.equal(ctaState(value).enabled, ambas);
  });
});
