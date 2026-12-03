import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const dist = (p) => fileURLToPath(new URL(`../dist/${p}`, import.meta.url));

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  test(`dist/${file} existe y declara lang="${lang}"`, () => {
    assert.ok(existsSync(dist(file)), `falta dist/${file}; ejecuta npm run build`);
    const html = readFileSync(dist(file), 'utf8');
    assert.match(html, new RegExp(`<html[^>]*\\blang="${lang}"`));
  });
}
