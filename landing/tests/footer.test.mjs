import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { footerView } from '../src/lib/footer.ts';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const decode = (s) => s.replace(/&#39;|&#x27;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, '&');

const RELEASE = { version: '', repoUrl: '' };
const CONTACTO_VACIO = { nombre: '', portafolio: '', github: '', linkedin: '', correo: '' };

// --- Modelo de vista con fixtures ---
test('sin LICENSE no hay línea de licencia (el build no falla)', () => {
  assert.equal(footerView({ release: RELEASE, contact: CONTACTO_VACIO, licenseExists: false }).license, null);
});

test('con LICENSE y sin repoUrl: línea de licencia como texto, sin enlace', () => {
  const v = footerView({ release: RELEASE, contact: CONTACTO_VACIO, licenseExists: true });
  assert.deepEqual(v.license, { href: null });
});

test('con LICENSE y repoUrl: la línea enlaza al archivo LICENSE del repositorio', () => {
  const v = footerView({ release: { ...RELEASE, repoUrl: 'https://example.org/FUGA/' }, contact: CONTACTO_VACIO, licenseExists: true });
  assert.deepEqual(v.license, { href: 'https://example.org/FUGA/blob/HEAD/LICENSE' });
});

test('versión solo si tiene valor', () => {
  assert.equal(footerView({ release: RELEASE, contact: CONTACTO_VACIO, licenseExists: false }).version, undefined);
  assert.equal(footerView({ release: { ...RELEASE, version: '1.2.3' }, contact: CONTACTO_VACIO, licenseExists: false }).version, '1.2.3');
});

test('contacto vacío: el bloque se omite entero', () => {
  assert.deepEqual(footerView({ release: RELEASE, contact: CONTACTO_VACIO, licenseExists: false }).contact, []);
});

test('contacto: solo los campos con valor, con mailto y enlaces https con rel seguro', () => {
  const v = footerView({
    release: RELEASE,
    licenseExists: false,
    contact: {
      nombre: 'Persona de prueba',
      portafolio: 'https://example.org/p',
      github: 'http://insegura.example/g',
      linkedin: '',
      correo: 'hola@example.org',
    },
  });
  assert.deepEqual(
    v.contact.map((c) => [c.key, c.value, c.href]),
    [
      ['name', 'Persona de prueba', null],
      ['portfolio', 'https://example.org/p', 'https://example.org/p'],
      ['email', 'hola@example.org', 'mailto:hola@example.org'],
    ],
  );
  assert.equal(v.contact.find((c) => c.key === 'portfolio').rel, 'noopener noreferrer');
  assert.equal(v.contact.find((c) => c.key === 'email').rel, undefined);
});

test('un correo mal formado se omite', () => {
  const v = footerView({ release: RELEASE, licenseExists: false, contact: { ...CONTACTO_VACIO, correo: 'no es un correo' } });
  assert.deepEqual(v.contact, []);
});

test('la configuración real de contacto está vacía y no usa el nombre de ejemplo del diseño', () => {
  const real = json('../src/data/contact.json');
  for (const v of Object.values(real)) assert.equal(v, '');
});

test('Footer.astro: el enlace al repositorio solo se renderiza con repoLinkView (https válido) y con rel seguro', async () => {
  const { repoLinkView } = await import('../src/lib/nav.ts');
  assert.equal(repoLinkView(dicts.es, ''), null);
  assert.equal(repoLinkView(dicts.es, 'http://x.example'), null);
  assert.deepEqual(repoLinkView(dicts.en, 'https://example.org/FUGA'), {
    href: 'https://example.org/FUGA',
    label: 'View the code',
    rel: 'noopener noreferrer',
  });
  const src = readFileSync(here('../src/components/Footer.astro'), 'utf8');
  assert.ok(src.includes('repo &&') && src.includes('rel={repo.rel}'));
});

// --- HTML construido ---
const licenciaExiste = existsSync(here('../../LICENSE'));

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = decode(readFileSync(here(`../dist/${file}`), 'utf8'));
  const f = dicts[lang].footer;
  const pie = /<footer\b[\s\S]*?<\/footer>/.exec(html)?.[0] ?? '';

  test(`${file}: símbolo, wordmark FUGA, frase de marca y "Hecha para Kiroween 2026" solo como texto`, () => {
    assert.ok(pie.length > 0);
    assert.match(pie, /class="simbolo simbolo--(dia|noche)/);
    assert.ok(pie.includes('>FUGA</span>'));
    assert.ok(pie.includes(f.tagline));
    assert.ok(pie.includes(f.kiroween));
    assert.ok(!/kiro\.dev|kiro-logo|kiroween\.(com|dev)/i.test(pie));
    assert.ok(!/<img\b/.test(pie));
  });

  test(`${file}: línea de licencia solo si LICENSE existe en la raíz del repositorio`, () => {
    assert.equal(pie.includes(f.license), licenciaExiste);
    assert.ok(!/MIT License|GPL|BSD/.test(pie), 'una sola licencia');
  });

  test(`${file}: un único aviso de privacidad del sitio, literal`, () => {
    assert.equal((pie.match(new RegExp(f.privacyNote.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), 'g')) ?? []).length, 1);
    const literal =
      lang === 'es'
        ? 'Esta página no usa cookies ni analíticas. Solo guarda tu preferencia de tema en este navegador.'
        : 'This page uses no cookies or analytics. It only stores your theme preference in this browser.';
    assert.equal(f.privacyNote, literal);
  });

  test(`${file}: Figtree y Fraunces con enlaces a sus licencias OFL, que existen en public/`, () => {
    for (const nombre of ['Figtree', 'Fraunces']) {
      // El enlace lleva el prefijo de base /FUGA/ (tarea 22.10); el archivo vive en public/ sin ese prefijo.
      const m = new RegExp(`<a\\b[^>]*href="/FUGA(/licenses/OFL-${nombre}\\.txt)"`).exec(pie);
      assert.ok(m, `enlace a la licencia de ${nombre}`);
      assert.ok(existsSync(here(`../public${m[1]}`)));
      assert.ok(pie.includes(nombre));
    }
  });

  test(`${file}: <nav aria-label> con las tres anclas (D-L8) que apuntan a ids existentes y sin repositorio si repoUrl está vacío`, () => {
    const nav = /<nav\b[^>]*aria-label="[^"]+"[^>]*>[\s\S]*?<\/nav>/.exec(pie)?.[0] ?? '';
    assert.ok(nav.length > 0, 'hay <nav> en el pie');
    const hrefs = [...nav.matchAll(/<a\b[^>]*href="(#[^"]+)"/g)].map((m) => m[1]);
    assert.deepEqual(
      hrefs,
      ['how', 'privacy', 'download'].map((k) => `#${dicts[lang].anchors[k]}`),
    );
    for (const h of hrefs) assert.ok(new RegExp(`\\bid="${h.slice(1)}"`).test(html), h);
    assert.ok(!/class="[^"]*\brepo\b/.test(nav), 'sin repoUrl no hay enlace');
    assert.equal((nav.match(/<a\b/g) ?? []).length, 3);
  });

  test(`${file}: sin contacto, versión ni enlaces externos con la configuración vacía`, () => {
    assert.ok(!pie.includes(f.contactTitle));
    assert.ok(!pie.includes('mailto:'));
    assert.ok(!/<form\b/.test(html));
    assert.ok(!/Versi(ó|o)n \d|Version \d/.test(pie));
    for (const a of pie.matchAll(/<a\b[^>]*href="https?:[^>]*>/g)) {
      assert.match(a[0], /rel="[^"]*noopener[^"]*noreferrer|rel="[^"]*noreferrer[^"]*noopener/);
    }
  });
}
