import { test } from 'node:test';
import assert from 'node:assert/strict';
import { softwareApplicationLd } from '../src/lib/seo.ts';

// D-L9 / tarea 22.9: datos estructurados SoftwareApplication solo con datos reales.
const BASE = {
  version: '',
  fecha: '',
  apkUrl: '',
  releaseUrl: '',
  repoUrl: '',
  tamanoMB: null,
  sha256: '',
  minAndroid: '10 (API 29)',
  demoUrl: '',
  devpostUrl: '',
};

test('sin versión ni releaseUrl no se emite JSON-LD', () => {
  assert.equal(softwareApplicationLd(BASE), null);
});

test('con versión pero sin releaseUrl válida, tampoco', () => {
  assert.equal(softwareApplicationLd({ ...BASE, version: '1.0.0' }), null);
  assert.equal(softwareApplicationLd({ ...BASE, version: '1.0.0', releaseUrl: 'http://x' }), null);
});

test('con versión y releaseUrl https válida se emite con datos reales', () => {
  const ld = softwareApplicationLd({ ...BASE, version: '1.0.0', releaseUrl: 'https://example.org/r' });
  assert.ok(ld);
  assert.equal(ld['@type'], 'SoftwareApplication');
  assert.equal(ld.name, 'FUGA');
  assert.equal(ld.softwareVersion, '1.0.0');
  assert.equal(ld.url, 'https://example.org/r');
  assert.equal(ld.operatingSystem, 'Android 10 (API 29)');
  // Nunca valoraciones ni métricas inventadas.
  assert.ok(!('aggregateRating' in ld));
  assert.ok(!('ratingValue' in ld));
});
