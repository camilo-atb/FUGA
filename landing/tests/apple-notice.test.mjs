import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { isAppleMobile } from '../src/lib/apple.ts';

// D-L9 / tarea 21.4: aviso para iPhone/iPad (Requisito 24.7, 12.14, 16.13).
const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));

const IPHONE = 'Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15';
const IPAD = 'Mozilla/5.0 (iPad; CPU OS 16_0 like Mac OS X) AppleWebKit/605.1.15';
const IPAD_AS_MAC = 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15) AppleWebKit/605.1.15 Version/16.0 Safari';
const ANDROID = 'Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36';
const DESKTOP = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36';

test('isAppleMobile detecta iPhone, iPad y iPod; no Android ni escritorio', () => {
  assert.equal(isAppleMobile(IPHONE), true);
  assert.equal(isAppleMobile(IPAD), true);
  assert.equal(isAppleMobile('Mozilla/5.0 (iPod touch; CPU iPhone OS 15_0 like Mac OS X)'), true);
  assert.equal(isAppleMobile(ANDROID), false);
  assert.equal(isAppleMobile(DESKTOP), false);
});

test('un iPad que se declara como Mac no se detecta (límite documentado, R16.13)', () => {
  // Detectarlo exigiría leer touch/plataforma: huella prohibida. Queda documentado en el README.
  assert.equal(isAppleMobile(IPAD_AS_MAC), false);
});

test('entradas no textuales devuelven false sin lanzar', () => {
  assert.equal(isAppleMobile(undefined), false);
  assert.equal(isAppleMobile(null), false);
  assert.equal(isAppleMobile(42), false);
  assert.equal(isAppleMobile(''), false);
});

const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const decode = (s) => s.replace(/&#39;|&#x27;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, '&');
for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = decode(readFileSync(here(`../dist/${file}`), 'utf8'));
  const d = dicts[lang];

  test(`${file}: el aviso empieza oculto (hidden) y no oculta el CTA`, () => {
    const el = /<p\b[^>]*data-apple-notice[^>]*>[\s\S]*?<\/p>/.exec(html)?.[0];
    assert.ok(el, 'existe el aviso con data-apple-notice');
    assert.match(el, /\bhidden\b/, 'empieza oculto (sin JS no aparece)');
    assert.ok(el.includes(d.download.appleNotice), 'texto del diccionario');
    // El CTA sigue presente aparte (no lo sustituye).
    assert.ok(/data-cta="soon"/.test(html), 'el CTA sigue visible');
  });

  test(`${file}: el aviso no guarda ni envía el agente de usuario`, () => {
    // No debe haber escritura de UA a almacenamiento ni red en el HTML.
    assert.ok(!/localStorage[\s\S]{0,40}userAgent/.test(html));
    assert.ok(!/userAgent[\s\S]{0,40}(fetch|sendBeacon|localStorage)/.test(html));
  });
}
