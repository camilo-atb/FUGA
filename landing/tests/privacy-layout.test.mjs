import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss, ruleBodies } from './helpers/dist-css.mjs';

// D-L9 / tarea 18.4: Privacidad textual y legible (Requisito 23.5, 23.6, 11.1, 14.13).
const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const decode = (s) => s.replace(/&#39;|&#x27;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, '&');

const HECHOS = ['noInternet', 'storage', 'backups', 'transfer', 'noServer', 'unencrypted', 'nfc'];
const PERMISOS = ['usageStats', 'notifications', 'nfc', 'foregroundService', 'specialUse'];

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = decode(readFileSync(here(`../dist/${file}`), 'utf8'));
  const d = dicts[lang];
  const id = d.anchors.privacy;
  const sec = new RegExp(`<section\\b[^>]*id="${id}"[\\s\\S]*?</section>`).exec(html)?.[0] ?? '';

  test(`${file}: se renderizan todos los hechos y las cinco filas de permisos con sus textos`, () => {
    for (const k of HECHOS) assert.ok(sec.includes(d.privacy.facts[k]), `falta el hecho ${k}`);
    for (const k of PERMISOS) {
      assert.ok(sec.includes(d.privacy.permissions[k].name), `falta el permiso ${k}`);
      assert.ok(sec.includes(d.privacy.permissions[k].reason), `falta el motivo de ${k}`);
    }
    const filas = (sec.match(/<tr\b/g) ?? []).length;
    assert.equal(filas, 6, 'cabecera + cinco permisos');
  });

  test(`${file}: la lista de hechos lleva un glifo del conjunto permitido, sin candado/ojo/corazón/escudo`, () => {
    const lista = /<ul\b[^>]*class="hechos"[\s\S]*?<\/ul>/.exec(sec)?.[0] ?? '';
    const glifos = (lista.match(/<svg\b[^>]*class="glifo"/g) ?? []).length;
    assert.equal(glifos, HECHOS.length, 'un glifo por hecho');
    assert.ok(!/lock|candado|eye|ojo|heart|coraz|shield|escudo/i.test(lista), 'sin glifos prohibidos');
    for (const g of lista.matchAll(/<svg\b[^>]*class="glifo"[^>]*>/g)) assert.match(g[0], /aria-hidden="true"/);
  });

  test(`${file}: la sección sigue siendo principalmente textual, con bloques h3`, () => {
    const h3 = (sec.match(/<h3\b/g) ?? []).length;
    assert.ok(h3 >= 3, `se esperan al menos 3 <h3> (hechos, permisos, verificación); hay ${h3}`);
  });
}

test('la tabla de permisos apila "permiso" y "para qué sirve" por debajo de 640 px', () => {
  const css = distCss();
  // El minificador escribe (max-width: 640px) como (width<=640px); se admiten ambas formas.
  assert.ok(/@media[^{]*\b(max-width:\s*640px|width\s*<=\s*640px)[^{]*\{[\s\S]*?\.tabla[\s\S]*?display:\s*block/.test(css), 'tabla en display: block bajo 640 px');
});
