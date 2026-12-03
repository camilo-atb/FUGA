import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { readFileSync, readdirSync } from 'node:fs';
import { runInNewContext } from 'node:vm';
import { fileURLToPath } from 'node:url';
import { THEME_SCRIPT } from '../src/lib/theme-script.ts';
import { resolveTheme } from '../src/lib/theme.ts';
import { createRng } from './helpers/prng.mjs';

const dist = (p) => fileURLToPath(new URL(`../dist/${p}`, import.meta.url));
const pages = [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
];

function inlineScripts(html) {
  return [...html.matchAll(/<script(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/g)].map((m) => m[1]);
}

for (const [file, lang] of pages) {
  const html = readFileSync(dist(file), 'utf8');

  test(`${file}: lang correcto y un solo <title>`, () => {
    assert.match(html, new RegExp(`<html[^>]*\\blang="${lang}"`));
    assert.equal((html.match(/<title>/g) ?? []).length, 1);
  });

  test(`${file}: sin canonical ni hreflang mientras site no esté definido`, () => {
    assert.ok(!/rel="canonical"/.test(html));
    assert.ok(!/hreflang=/.test(html));
  });

  test(`${file}: el hash del script en línea coincide con la CSP`, () => {
    const scripts = inlineScripts(html);
    assert.equal(scripts.length, 1, 'debe haber exactamente un script en línea');
    const hash = createHash('sha256').update(scripts[0], 'utf8').digest('base64');
    const csp = /http-equiv="Content-Security-Policy" content="([^"]*)"/.exec(html)?.[1] ?? '';
    assert.ok(csp.includes(`script-src 'self' 'sha256-${hash}'`), `CSP: ${csp}`);
    assert.equal(scripts[0], THEME_SCRIPT);
  });

  test(`${file}: la CSP no usa unsafe-inline ni unsafe-eval y no hay style= ni <style>`, () => {
    const csp = /http-equiv="Content-Security-Policy" content="([^"]*)"/.exec(html)?.[1] ?? '';
    for (const directiva of ["default-src 'self'", "style-src 'self'", "img-src 'self'", "font-src 'self'", "base-uri 'self'", "form-action 'none'"]) {
      assert.ok(csp.includes(directiva), directiva);
    }
    assert.ok(!/unsafe-inline|unsafe-eval/.test(csp));
    assert.ok(!/<style[\s>]/.test(html));
    assert.ok(!/\sstyle="/.test(html));
  });

  test(`${file}: enlace "Saltar al contenido" primero y fuentes precargadas (máximo dos)`, () => {
    assert.match(html, /<body><a class="skip-link" href="#contenido">/);
    assert.ok((html.match(/rel="preload"/g) ?? []).length <= 2);
  });
}

test('el CSS construido declara las fuentes con format truetype y rutas a /fonts/', () => {
  const dir = dist('_astro');
  const css = readdirSync(dir).filter((f) => f.endsWith('.css')).map((f) => readFileSync(`${dir}/${f}`, 'utf8')).join('\n');
  for (const f of ['figtree_regular', 'figtree_medium', 'figtree_semibold', 'fraunces_soft_regular']) {
    assert.ok(css.includes(`/fonts/${f}.ttf`), f);
  }
  assert.match(css, /format\("truetype"\)|format\('truetype'\)/);
  assert.ok(!/@import|https?:\/\//.test(css.replace(/url\(data:[^)]*\)/g, '')), 'el CSS no debe tener recursos externos');
});

// Equivalencia entre el script en línea y resolveTheme().
function runThemeScript(saved, hours, minutes) {
  const attrs = {};
  const meta = { setAttribute: (k, v) => (attrs['meta:' + k] = v) };
  const sandbox = {
    Date: class extends Date {
      constructor() {
        super(2026, 11, 2, hours, minutes, 0);
      }
    },
    localStorage: { getItem: () => saved },
    document: {
      documentElement: { setAttribute: (k, v) => (attrs[k] = v) },
      querySelector: () => meta,
    },
  };
  runInNewContext(THEME_SCRIPT, sandbox);
  return attrs;
}

test('el script en línea concuerda con resolveTheme() para horas y valores guardados', () => {
  const rng = createRng(2026);
  for (let i = 0; i < 200; i++) {
    const hours = rng.int(0, 23);
    const minutes = rng.int(0, 59);
    const saved = rng.pick(['dia', 'noche', null, 'x', '']);
    const esperado = resolveTheme(saved, hours + minutes / 60);
    const a = runThemeScript(saved, hours, minutes);
    assert.equal(a['data-tema'], esperado.theme, `h=${hours}:${minutes} saved=${saved}`);
    assert.equal(a['data-modo'], esperado.mode);
    assert.equal(a['data-hora'], (hours + minutes / 60).toFixed(2));
    assert.equal(a['meta:content'], esperado.theme === 'noche' ? '#0E1B20' : '#F2F6F3');
  }
});

test('si localStorage lanza, el script sigue con el modo automático y no escribe en consola', () => {
  const attrs = {};
  const sandbox = {
    Date: class extends Date {
      constructor() {
        super(2026, 11, 2, 20, 0, 0);
      }
    },
    localStorage: {
      getItem: () => {
        throw new Error('bloqueado');
      },
    },
    document: { documentElement: { setAttribute: (k, v) => (attrs[k] = v) }, querySelector: () => null },
  };
  runInNewContext(THEME_SCRIPT, sandbox);
  assert.equal(attrs['data-tema'], 'noche');
  assert.equal(attrs['data-modo'], 'auto');
  assert.ok(!/console\./.test(THEME_SCRIPT));
});
