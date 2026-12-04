import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss, ruleBodies } from './helpers/dist-css.mjs';

// D-L9 / tarea 18.3: ritmo y jerarquía (Requisito 23.5, 23.7). Sin más de tres <p> seguidos ni más de
// 600 caracteres de texto corrido sin una pausa; columnas de texto a 65ch; espaciado de sección.
const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const decode = (s) =>
  s
    .replace(/&#39;|&#x27;/g, "'")
    .replace(/&quot;/g, '"')
    .replace(/&nbsp;/g, ' ')
    .replace(/&amp;/g, '&');

/** Secciones <section ...>...</section> del <main>. */
function sections(html) {
  const main = /<main\b[^>]*>[\s\S]*?<\/main>/.exec(html)?.[0] ?? '';
  return [...main.matchAll(/<section\b[^>]*>[\s\S]*?<\/section>/g)].map((m) => m[0]);
}

for (const file of ['index.html', 'en/index.html']) {
  const html = readFileSync(here(`../dist/${file}`), 'utf8');

  test(`${file}: ninguna sección encadena más de tres <p> seguidos`, () => {
    for (const sec of sections(html)) {
      // Cuenta la racha máxima de <p> consecutivos separados solo por cierres (</p>) y espacios.
      let max = 0;
      let run = 0;
      // Tokeniza los elementos de bloque de nivel superior del flujo de texto.
      for (const m of sec.matchAll(/<(p|h2|h3|ul|ol|table|figure|svg|div|dl|details)\b/g)) {
        if (m[1] === 'p') {
          run += 1;
          max = Math.max(max, run);
        } else {
          run = 0;
        }
      }
      assert.ok(max <= 3, `una sección encadena ${max} <p> seguidos (máximo 3)`);
    }
  });

  test(`${file}: ninguna sección tiene más de 600 caracteres de texto corrido sin una pausa`, () => {
    for (const sec of sections(html)) {
      // Trocea por encabezados, párrafos, listas, tablas (y sus celdas), figuras, teléfonos, acordeones
      // o separadores: todas son pausas permitidas. Así solo cuenta la prosa corrida de verdad.
      const trozos = sec.split(
        /<\/?(?:h2|h3|p|ul|ol|li|table|thead|tbody|tr|th|td|caption|figure|figcaption|svg|dl|dt|dd|details|summary)\b[^>]*>/,
      );
      for (const trozo of trozos) {
        const texto = decode(trozo.replace(/<[^>]*>/g, ' ')).replace(/\s+/g, ' ').trim();
        assert.ok(texto.length <= 600, `bloque de texto corrido de ${texto.length} caracteres (máximo 600)`);
      }
    }
  });
}

test('el espaciado de sección y el ancho de columna de texto están en base.css', () => {
  const css = distCss();
  // --entre-secciones: clamp(64px, 10vw, 128px)
  assert.match(css, /--entre-secciones:\s*clamp\(\s*64px\s*,[^,]+,\s*128px\s*\)/);
  // .seccion usa ese espaciado.
  assert.ok(ruleBodies(css, '.seccion').some((b) => /padding-block:\s*var\(--entre-secciones\)/.test(b)));
  // Columnas de texto a 65ch.
  assert.ok(ruleBodies(css, '.columna-texto').some((b) => /max-width:\s*65ch/.test(b)));
});
