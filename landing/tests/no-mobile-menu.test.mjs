import { test } from 'node:test';
import assert from 'node:assert/strict';
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

// D-L8: el menú móvil ya no existe. Las anclas y el repositorio viven en el pie.
const here = (p) => fileURLToPath(new URL(p, import.meta.url));

test('no existe MobileMenu.astro ni queda su rastro en los componentes', () => {
  assert.ok(!existsSync(here('../src/components/MobileMenu.astro')));
  const dir = here('../src/components');
  for (const f of readdirSync(dir)) {
    const s = readFileSync(`${dir}/${f}`, 'utf8');
    assert.ok(!/MobileMenu|data-menu|menu-btn/.test(s), f);
  }
});

for (const file of ['index.html', 'en/index.html']) {
  const html = readFileSync(here(`../dist/${file}`), 'utf8');
  test(`${file}: sin menu-panel, data-menu-* ni botón de menú en el HTML`, () => {
    assert.ok(!/id="menu-panel"|data-menu|menu-btn|mobile-menu/.test(html));
  });
}

test('los diccionarios ya no tienen claves de menú', () => {
  for (const l of ['es', 'en']) {
    const d = JSON.parse(readFileSync(here(`../src/i18n/${l}.json`), 'utf8'));
    assert.equal(d.nav.menuOpen, undefined);
    assert.equal(d.nav.menuClose, undefined);
  }
});
