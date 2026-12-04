import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const decode = (s) => s.replace(/&#39;|&#x27;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, '&');

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = decode(readFileSync(here(`../dist/${file}`), 'utf8'));
  const d = dicts[lang];
  const id = d.anchors.how;
  const seccion = new RegExp(`<section\\b[^>]*id="${id}"[\\s\\S]*?</section>`).exec(html)?.[0] ?? '';
  const pasos = [...seccion.matchAll(/<li\b[^>]*class="paso[^"]*"[^>]*>[\s\S]*?<\/li>/g)].map((m) => m[0]);

  test(`${file}: sección "${id}" con h2 propio y aria-labelledby`, () => {
    assert.ok(seccion.length > 0);
    assert.ok(seccion.includes(`aria-labelledby="${id}-titulo"`));
    assert.equal((seccion.match(/<h2\b/g) ?? []).length, 1);
    assert.ok(seccion.includes(`>${d.how.title}</h2>`));
  });

  test(`${file}: exactamente cuatro pasos numerados 1 a 4 en una lista ordenada`, () => {
    assert.match(seccion, /<ol\b[^>]*class="pasos/);
    assert.equal(pasos.length, 4);
    pasos.forEach((p, i) => {
      assert.match(p, new RegExp(`<span\\b[^>]*class="paso__n"[^>]*aria-hidden="true"[^>]*>${i + 1}</span>`));
      assert.ok(p.includes(`>${d.how[`step${i + 1}`].title}</h3>`), `título del paso ${i + 1}`);
      assert.ok(p.includes(d.how[`step${i + 1}`].text), `texto del paso ${i + 1}`);
    });
  });

  test(`${file}: cada texto de paso ≤160 caracteres y el paso 4 no asume la actividad`, () => {
    for (let i = 1; i <= 4; i++) assert.ok(Array.from(d.how[`step${i}`].text).length <= 160, `paso ${i}`);
    assert.ok(!/le[ií]ste|lo lograste|completaste|you read|you completed/i.test(d.how.step4.text));
    assert.ok(/minutos|minutes/.test(d.how.step4.text));
  });

  test(`${file}: la aclaración de la etiqueta NFC está en el paso 3`, () => {
    assert.ok(pasos[2].includes(d.how.nfcHint));
    assert.equal((seccion.match(new RegExp(d.how.nfcHint.replace(/[?¿]/g, '\\$&'), 'g')) ?? []).length, 1);
  });

  test(`${file}: cuatro ranuras en línea (paso 3 de tipo foto) con captura real (tarea 19.1)`, () => {
    for (let i = 1; i <= 4; i++) {
      assert.ok(pasos[i - 1].includes(`data-slot="paso-${i}"`), `ranura paso-${i}`);
    }
    assert.match(pasos[2], /slot--photo/);
    for (const i of [0, 1, 3]) assert.match(pasos[i], /slot--phone/);
    // tarea 19.1: los cuatro pasos tienen captura, ninguna ranura queda pendiente.
    assert.equal((seccion.match(/slot--pendiente/g) ?? []).length, 0, 'ninguna ranura pendiente tras integrar las capturas');
  });

  test(`${file}: sin marcas de terceros (la app de demostración es Demo Feed)`, () => {
    assert.ok(!/instagram|tiktok|youtube|facebook|twitter|whatsapp|netflix/i.test(seccion));
  });
}

test('el componente declara la disposición pegajosa una sola vez y solo dentro de @media (min-width: 960px)', () => {
  const src = readFileSync(here('../src/components/HowItWorks.astro'), 'utf8');
  const css = src.slice(src.indexOf('<style>'));
  const media = css.indexOf('@media (min-width: 960px)');
  assert.ok(media > 0);
  assert.equal((css.match(/position:\s*sticky/g) ?? []).length, 1);
  assert.ok(css.indexOf('position: sticky') > media);
});
