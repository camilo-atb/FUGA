import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss, ruleBodies } from './helpers/dist-css.mjs';

// D-L9 / tarea 21.3: QR de escritorio PREPARADO tras la compuerta de releaseUrl (Requisito 24.6).
// Sin releaseUrl no se muestra QR, y no se añade dependencia ni se envía código de generador al cliente.
const here = (p) => fileURLToPath(new URL(p, import.meta.url));

for (const file of ['index.html', 'en/index.html']) {
  const html = readFileSync(here(`../dist/${file}`), 'utf8');

  test(`${file}: con releaseUrl vacío (hoy) no se muestra ningún QR`, () => {
    assert.ok(!/class="qr"/.test(html), 'la figura del QR no aparece sin releaseUrl');
    assert.ok(!/<canvas\b/.test(html), 'sin <canvas> de QR');
  });

  test(`${file}: no se filtra ningún código de generador de QR al cliente`, () => {
    assert.ok(!/qrcode|QRCode|qr-code/i.test(html));
  });
}

test('la figura del QR se oculta salvo en ventanas anchas con puntero fino y sin pantalla táctil', () => {
  const css = distCss();
  // La regla existe aunque hoy no se renderice (compuerta en el componente). El minificador de Astro
  // escribe (min-width: 960px) como (width>=960px); se admiten ambas formas.
  assert.ok(/@media[^{]*\b(min-width:\s*960px|width\s*>=\s*960px)[^{]*hover\s*:\s*hover[^{]*pointer\s*:\s*fine/.test(css), 'media query de escritorio con puntero fino');
  assert.ok(ruleBodies(css, '.qr').some((b) => /display:\s*none/.test(b)), '.qr parte oculta');
});
