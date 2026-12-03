import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const decode = (s) => s.replace(/&#39;|&#x27;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, '&');

const PERMISOS = [
  ['usageStats', 'PACKAGE_USAGE_STATS'],
  ['notifications', 'POST_NOTIFICATIONS'],
  ['nfc', 'NFC'],
  ['foregroundService', 'FOREGROUND_SERVICE'],
  ['specialUse', 'FOREGROUND_SERVICE_SPECIAL_USE'],
];

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = decode(readFileSync(here(`../dist/${file}`), 'utf8'));
  const d = dicts[lang];
  const p = d.privacy;
  const id = d.anchors.privacy;
  const seccion = new RegExp(`<section\\b[^>]*id="${id}"[\\s\\S]*?</section>`).exec(html)?.[0] ?? '';

  test(`${file}: sección con titular "${p.title}" como único h2 y aria-labelledby`, () => {
    assert.ok(seccion.length > 0);
    assert.ok(seccion.includes(`aria-labelledby="${id}-titulo"`));
    assert.equal((seccion.match(/<h2\b/g) ?? []).length, 1);
    assert.ok(seccion.includes(`>${p.title}</h2>`));
  });

  test(`${file}: los siete hechos de privacidad están presentes`, () => {
    for (const k of ['noInternet', 'storage', 'backups', 'transfer', 'noServer', 'unencrypted', 'nfc']) {
      assert.ok(seccion.includes(p.facts[k]), k);
    }
  });

  test(`${file}: tabla con exactamente cinco filas de permisos reales y motivos de ≤25 palabras`, () => {
    const tabla = /<table\b[\s\S]*?<\/table>/.exec(seccion)?.[0] ?? '';
    assert.ok(tabla.length > 0);
    const filas = [...tabla.matchAll(/<tbody\b[\s\S]*?<\/tbody>/g)].flatMap((m) => [...m[0].matchAll(/<tr\b[\s\S]*?<\/tr>/g)]);
    assert.equal(filas.length, 5);
    PERMISOS.forEach(([key, name], i) => {
      assert.ok(filas[i][0].includes(`>${name}</code>`), name);
      assert.ok(filas[i][0].includes(p.permissions[key].reason), `motivo de ${name}`);
      assert.ok(p.permissions[key].reason.trim().split(/\s+/).length <= 25, name);
    });
    assert.ok(!/INTERNET/.test(tabla), 'INTERNET no figura en la tabla');
    assert.ok(!/DYNAMIC_RECEIVER/.test(tabla), 'el permiso interno no es una fila');
    assert.match(tabla, /<th\b[^>]*scope="col"/);
    assert.match(tabla, /<th\b[^>]*scope="row"/);
  });

  test(`${file}: nota del permiso interno de AndroidX fuera de la tabla`, () => {
    const fuera = seccion.replace(/<table\b[\s\S]*?<\/table>/, '');
    assert.ok(fuera.includes(p.permissions.internalNote));
    assert.ok(fuera.includes('com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'));
  });

  test(`${file}: NFC opcional y exención de batería voluntaria`, () => {
    assert.ok(seccion.includes(p.permissions.optionalNote));
  });

  test(`${file}: la verificación remite al manifiesto y NO a Ajustes > Apps`, () => {
    assert.ok(seccion.includes(p.verify.manifest));
    assert.ok(!/Ajustes|Settings|Permisos de la app|App permissions/.test(seccion));
    assert.ok(seccion.includes(p.verify.aapt));
  });

  test(`${file}: con repoUrl vacío no hay enlace al manifiesto ni se afirma que el código esté disponible`, () => {
    assert.ok(!seccion.includes(p.verify.manifestLink));
    assert.ok(!/<a\b[^>]*href="https?:/.test(seccion));
    assert.ok(!/AndroidManifest\.xml/.test(seccion));
  });
}

// El componente solo lee release.json: nunca el manifiesto de :app (R11.13).
test('Privacy.astro y sus pruebas no leen app/src/main/AndroidManifest.xml', () => {
  const src = readFileSync(here('../src/components/Privacy.astro'), 'utf8');
  assert.ok(!/AndroidManifest/.test(src.replace(/\/\*[\s\S]*?\*\/|\/\/[^\n]*|<!--[\s\S]*?-->/g, '').replace(/blob\/HEAD[^'"`]*/g, '')));
  assert.ok(!/readFileSync|node:fs/.test(src));
});
