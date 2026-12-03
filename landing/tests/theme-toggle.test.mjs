import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { nextThemeMode } from '../src/lib/theme.ts';

const dist = (p) => fileURLToPath(new URL(`../dist/${p}`, import.meta.url));
const CFG = {
  es: { toggle: 'Tema: Automático por hora. Cambiar tema', modes: ['Automático por hora', 'Día', 'Noche'] },
  en: { toggle: 'Theme: Automatic by time. Change theme', modes: ['Automatic by time', 'Day', 'Night'] },
};

function jsBundle() {
  const dir = dist('_astro');
  return readdirSync(dir)
    .filter((f) => f.endsWith('.js'))
    .map((f) => readFileSync(`${dir}/${f}`, 'utf8'))
    .join('\n');
}

test('el ciclo del botón es auto → dia → noche → auto', () => {
  assert.equal(nextThemeMode('auto'), 'dia');
  assert.equal(nextThemeMode('dia'), 'noche');
  assert.equal(nextThemeMode('noche'), 'auto');
  assert.equal(nextThemeMode(null), 'auto');
  assert.equal(nextThemeMode('x'), 'auto');
});

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = readFileSync(dist(file), 'utf8');
  const cfg = CFG[lang];
  const wrap = /<div[^>]*\bdata-tema-selector\b[\s\S]*?<\/div>/.exec(html)?.[0] ?? '';

  test(`${file}: un único botón con tres iconos SVG y sin radios`, () => {
    assert.ok(wrap.length > 0);
    assert.equal((wrap.match(/<button\b/g) ?? []).length, 1);
    assert.match(wrap, /<button[^>]*type="button"/);
    assert.equal((wrap.match(/<svg\b/g) ?? []).length, 3);
    for (const c of ['ico--auto', 'ico--dia', 'ico--noche']) assert.ok(wrap.includes(c), c);
    assert.ok(!/type="radio"|<fieldset/.test(html));
    assert.ok(!/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}]/u.test(wrap), 'sin emoji');
  });

  test(`${file}: aria-label con el modo vigente y role=status oculto visualmente`, () => {
    assert.ok(wrap.includes(`aria-label="${cfg.toggle}"`), wrap);
    assert.match(wrap, /<span[^>]*class="sr-only"[^>]*role="status"|<span[^>]*role="status"[^>]*class="sr-only"/);
    for (const [i, key] of ['auto', 'dia', 'noche'].entries()) {
      assert.ok(wrap.includes(`data-m-${key}="${cfg.modes[i]}"`), key);
    }
  });

  test(`${file}: el contenedor está oculto por defecto y sin atributos style`, () => {
    assert.match(html, /<div[^>]*\bdata-tema-selector\b[^>]*\bhidden\b/);
    assert.ok(!/\sstyle="/.test(html));
  });

  test(`${file}: el script es un archivo propio, no está en línea`, () => {
    const enLinea = [...html.matchAll(/<script(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/g)].map((m) => m[1]);
    assert.equal(enLinea.length, 1, 'solo el script anti-parpadeo puede estar en línea');
    assert.match(html, /<script type="module" src="[^"]+\.js">/);
  });
}

test('el botón mide al menos 48x48 px en el CSS del componente', () => {
  const src = readFileSync(fileURLToPath(new URL('../src/components/ThemeToggle.astro', import.meta.url)), 'utf8');
  assert.match(src, /width:\s*48px/);
  assert.match(src, /height:\s*48px/);
});

test('el JavaScript compilado solo toca la clave fuga-tema de localStorage y no usa consola', () => {
  const js = jsBundle();
  assert.ok(js.includes('fuga-tema'));
  const claves = [...js.matchAll(/localStorage\.(?:getItem|setItem|removeItem)\(([^)]*)\)/g)].map((m) => m[1].split(',')[0].trim());
  assert.ok(claves.length >= 1);
  for (const c of claves) assert.match(c, /^(["'`]fuga-tema["'`]|[A-Za-z_$][\w$]*)$/);
  assert.ok(!/console\./.test(js), 'el script del selector no debe escribir en consola');
});

test('ThemeSelector.astro ya no existe', () => {
  assert.throws(() => readFileSync(fileURLToPath(new URL('../src/components/ThemeSelector.astro', import.meta.url))));
});
