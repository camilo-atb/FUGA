import { test } from 'node:test';
import assert from 'node:assert/strict';
import { isHttpsUrl, normalizeSha256, normalizeSizeMB, parseReleaseConfig, ctaState } from '../src/lib/release.ts';

test('CTA: solo apkUrl válida y releaseUrl vacía = Próximamente', () => {
  assert.equal(ctaState({ apkUrl: 'https://example.com/a.apk', releaseUrl: '' }).enabled, false);
  assert.equal(ctaState({ apkUrl: '', releaseUrl: 'https://example.com/r' }).enabled, false);
});

test('CTA: ambas https válidas = habilitado y el destino es releaseUrl', () => {
  const s = ctaState({ apkUrl: 'https://example.com/a.apk', releaseUrl: 'https://example.com/r' });
  assert.deepEqual(s, { enabled: true, href: 'https://example.com/r' });
});

test('URLs inválidas', () => {
  for (const bad of ['http://x', 'ftp://x', 'https://', 'https://a b', '', 'example.com', 'https:///x']) {
    assert.equal(isHttpsUrl(bad), false, bad);
  }
  assert.equal(isHttpsUrl('https://example.com/ruta?x=1#a'), true);
});

test('sha256: 63 y 65 caracteres inválidos; 64 mixto válido', () => {
  assert.equal(normalizeSha256('a'.repeat(63)).kind, 'inválido');
  assert.equal(normalizeSha256('a'.repeat(65)).kind, 'inválido');
  assert.equal(normalizeSha256('aB'.repeat(32)).kind, 'valor');
  assert.equal(normalizeSha256('').kind, 'ausente');
});

test('tamanoMB: 0, -1, NaN y "12" inválidos; 12.5 válido; null ausente', () => {
  for (const bad of [0, -1, Number.NaN, '12', Infinity]) assert.equal(normalizeSizeMB(bad).kind, 'inválido', String(bad));
  assert.deepEqual(normalizeSizeMB(12.5), { kind: 'valor', value: 12.5 });
  assert.equal(normalizeSizeMB(null).kind, 'ausente');
});

test('parseReleaseConfig: estado P0 sin errores; campos inválidos se omiten con mensaje', () => {
  const vacio = parseReleaseConfig({ version: '', apkUrl: '', releaseUrl: '', tamanoMB: null, sha256: '', minAndroid: '10 (API 29)' });
  assert.deepEqual(vacio.errors, []);
  assert.equal(vacio.value.minAndroid, '10 (API 29)');
  const malo = parseReleaseConfig({ apkUrl: 'http://x', sha256: 'zz', tamanoMB: -3 });
  assert.equal(malo.value.apkUrl, '');
  assert.equal(malo.value.sha256, '');
  assert.equal(malo.value.tamanoMB, null);
  assert.equal(malo.errors.length, 3);
  assert.match(malo.errors[0], /^apkUrl:/);
  assert.doesNotThrow(() => parseReleaseConfig(null));
  assert.doesNotThrow(() => parseReleaseConfig(42));
});
