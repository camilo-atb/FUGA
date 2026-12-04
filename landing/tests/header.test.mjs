import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss } from './helpers/dist-css.mjs';
import { navLinks, langSwitchView, repoLinkView, androidVersion } from '../src/lib/nav.ts';

const dist = (p) => fileURLToPath(new URL(`../dist/${p}`, import.meta.url));
const read = (p) => readFileSync(dist(p), 'utf8');
const json = (rel) => JSON.parse(readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8'));
const es = json('../src/i18n/es.json');
const en = json('../src/i18n/en.json');

// --- Modelo de vista (fixtures) ---
test('navLinks: tres anclas en orden con las etiquetas del idioma (ahora viven en el pie)', () => {
  assert.deepEqual(
    navLinks(es).map((l) => [l.label, l.href]),
    [
      ['Cómo funciona', '#como-funciona'],
      ['Privacidad', '#privacidad'],
      ['Descargar', '#descargar'],
    ],
  );
  assert.deepEqual(
    navLinks(en).map((l) => [l.label, l.href]),
    [
      ['How it works', '#how-it-works'],
      ['Privacy', '#privacy'],
      ['Download', '#download'],
    ],
  );
});

test('langSwitchView: otro idioma con código corto y nombre accesible en el idioma de destino', () => {
  assert.deepEqual(langSwitchView(es), { href: '/en/', lang: 'en', name: 'English', code: 'EN', label: 'Read in English' });
  assert.deepEqual(langSwitchView(en), { href: '/', lang: 'es', name: 'Español', code: 'ES', label: 'Leer en español' });
});

test('repoLinkView: sin repoUrl no hay enlace; con repoUrl https válido sí', () => {
  assert.equal(repoLinkView(es, ''), null);
  assert.equal(repoLinkView(es, 'http://x.example/r'), null);
  assert.deepEqual(repoLinkView(es, 'https://example.org/FUGA'), {
    href: 'https://example.org/FUGA',
    label: 'Ver el código',
    rel: 'noopener noreferrer',
  });
});

test('androidVersion toma el número principal de minAndroid', () => {
  assert.equal(androidVersion('10 (API 29)'), '10');
  assert.equal(androidVersion(''), '');
});

// --- HTML construido (D-L8: tres controles, sin anclas ni menú) ---
for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = read(file);
  const header = /<header\b[\s\S]*?<\/header>/.exec(html)?.[0] ?? '';
  const d = lang === 'es' ? es : en;

  test(`${file}: exactamente tres controles: marca, idioma y tema, en ese orden`, () => {
    assert.ok(header.length > 0, 'hay <header>');
    const controles = [...header.matchAll(/<(a|button)\b[^>]*>/g)].map((m) => m[0]);
    assert.equal(controles.length, 3, controles.join('\n'));
    assert.match(controles[0], /class="marca/);
    assert.match(controles[1], /class="idioma/);
    assert.match(controles[2], /data-tema-toggle/);
    assert.ok(header.includes('>FUGA</span>'), 'wordmark FUGA como texto real');
    assert.equal((header.match(/data-tema-selector/g) ?? []).length, 1);
  });

  test(`${file}: sin <nav>, sin anclas, sin aria-controls/aria-expanded, sin enlace al repositorio`, () => {
    assert.ok(!/<nav\b/.test(header));
    assert.ok(!/href="#/.test(header));
    assert.ok(!/aria-controls|aria-expanded/.test(header));
    assert.ok(!/class="repo|target="_blank"/.test(header));
    assert.ok(!/mobile-menu|data-menu/.test(header));
  });

  test(`${file}: idioma corto con lang del destino, ruta equivalente y nombre accesible completo`, () => {
    // Las rutas internas llevan el prefijo de base /FUGA/ (tarea 22.10).
    const destino =
      lang === 'es'
        ? { href: '/FUGA/en/', l: 'en', code: 'EN', label: 'Read in English' }
        : { href: '/FUGA/', l: 'es', code: 'ES', label: 'Leer en español' };
    const a = /<a[^>]*class="idioma[^"]*"[^>]*>[^<]*<\/a>/.exec(header)?.[0] ?? '';
    assert.ok(a.includes(`href="${destino.href}"`), a);
    assert.ok(a.includes(`lang="${destino.l}"`), a);
    assert.ok(a.includes(`aria-label="${destino.label}"`), a);
    assert.ok(a.endsWith(`>${destino.code}</a>`), a);
    assert.equal(d.lang.targetCode, destino.code);
  });

  test(`${file}: la marca enlaza a la portada del idioma, nunca a un ancla`, () => {
    const a = /<a[^>]*class="marca[^"]*"[^>]*>/.exec(header)?.[0] ?? '';
    assert.ok(a.includes(`href="${lang === 'es' ? '/FUGA/' : '/FUGA/en/'}"`), a);
  });
}

// --- CSS y script del encabezado ---
function assets(ext) {
  if (ext === '.css') return distCss();
  const dir = dist('_astro');
  return readdirSync(dir)
    .filter((f) => f.endsWith(ext))
    .map((f) => readFileSync(`${dir}/${f}`, 'utf8'))
    .join('\n');
}

test('CSS: el encabezado es fijo, usa --fondo al 90 % y solo es transparente con data-over-hero', () => {
  const c = assets('.css');
  assert.match(c, /\.enc\{[^}]*position:fixed/);
  assert.match(c, /color-mix\(in srgb,\s*var\(--fondo\) 90%,\s*transparent\)/);
  assert.match(c, /\.enc\[data-over-hero=true\]\{[^}]*background-color:(transparent|#0000)/);
  assert.ok(!/backdrop-filter/.test(c));
});

test('el script del encabezado cambia un atributo (nunca style) observando el centinela del héroe', () => {
  const j = assets('.js');
  assert.ok(j.includes('data-over-hero'));
  assert.ok(j.includes('data-hero-sentinel'));
  assert.ok(j.includes('IntersectionObserver'));
  assert.ok(!/console\./.test(j));
});

test('CSS: cada control del encabezado mide al menos 48×48', () => {
  const c = assets('.css');
  const body = (sel) => new RegExp(`${sel.replace(/\./g, '\\.')}[^{}]*\\{([^}]*)\\}`).exec(c)?.[1] ?? '';
  assert.match(body('.marca'), /min-height:48px/);
  assert.match(body('.idioma'), /min-height:48px/);
  assert.match(body('.idioma'), /min-width:48px/);
  assert.match(body('.boton'), /width:48px/);
  assert.match(body('.boton'), /height:48px/);
});
