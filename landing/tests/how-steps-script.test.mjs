import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { gzipSync } from 'node:zlib';
import { fileURLToPath } from 'node:url';
import { mountHowSteps } from '../src/lib/how-steps.ts';

// Cuatro cajas contiguas de 600 px desde 0; el centro es lo único que se mueve.
const cajas = [0, 600, 1200, 1800].map((top) => ({ top, bottom: top + 600 }));

function makeDeps({ soporte = true, center = 100, boxes = cajas } = {}) {
  const log = { active: [], viva: 0, anillo: 0 };
  const state = { center, cb: null };
  const deps = {
    observe: (cb) => {
      if (!soporte) return false;
      state.cb = cb;
      return true;
    },
    getBoxes: () => boxes,
    getCenter: () => state.center,
    setActive: (n) => log.active.push(n),
    markAlive: () => log.viva++,
    settleRing: () => log.anillo++,
  };
  const mover = (c) => {
    state.center = c;
    state.cb();
  };
  return { deps, log, mover };
}

test('el paso activo inicial es 1 y data-viva se escribe una vez', () => {
  const { deps, log } = makeDeps();
  const c = mountHowSteps(deps);
  assert.equal(c.active, 1);
  assert.equal(log.viva, 1);
  assert.deepEqual(log.active, [1], 'escritura inicial única');
  assert.equal(log.anillo, 0);
});

test('un cambio de centro mueve el paso solo cuando el paso cambia', () => {
  const { deps, log, mover } = makeDeps();
  mountHowSteps(deps);
  mover(300);
  mover(500);
  assert.deepEqual(log.active, [1], 'sigue en el paso 1');
  mover(650);
  mover(700);
  assert.deepEqual(log.active, [1, 2]);
  mover(100);
  assert.deepEqual(log.active, [1, 2, 1]);
});

test('un hueco entre cajas conserva el paso', () => {
  const hueco = [
    { top: 0, bottom: 600 },
    { top: 640, bottom: 1240 },
    { top: 1240, bottom: 1840 },
    { top: 1840, bottom: 2440 },
  ];
  const { deps, log, mover } = makeDeps({ boxes: hueco });
  const c = mountHowSteps(deps);
  mover(700);
  assert.equal(c.active, 2);
  mover(620);
  assert.equal(c.active, 2, 'en el hueco se conserva');
  assert.deepEqual(log.active, [1, 2]);
});

test('el anillo se asienta una sola vez al llegar al paso 3, aunque se vuelva a visitar', () => {
  const { deps, log, mover } = makeDeps();
  const c = mountHowSteps(deps);
  mover(650);
  assert.equal(log.anillo, 0);
  mover(1300);
  assert.equal(log.anillo, 1);
  assert.equal(c.ringPlayed, true);
  mover(100);
  mover(1300);
  mover(2000);
  assert.equal(log.anillo, 1);
});

test('si se salta de largo el paso 3, el anillo se asienta igualmente', () => {
  const { deps, log } = makeDeps({ center: 2000 });
  const c = mountHowSteps(deps);
  assert.equal(c.active, 4);
  assert.equal(log.anillo, 1);
});

test('sin IntersectionObserver no se escribe data-viva ni nada más', () => {
  const { deps, log } = makeDeps({ soporte: false });
  assert.equal(mountHowSteps(deps), null);
  assert.deepEqual(log, { active: [], viva: 0, anillo: 0 });
});

test('un fallo al medir no rompe el módulo', () => {
  const { deps, mover } = makeDeps();
  const c = mountHowSteps(deps);
  deps.getBoxes = () => {
    throw new Error('x');
  };
  assert.doesNotThrow(() => mover(900));
  assert.equal(c.active, 1);
});

// --- JS compilado -----------------------------------------------------------------------------
const dir = fileURLToPath(new URL('../dist/_astro', import.meta.url));
const archivo = readdirSync(dir).find((f) => /^HowItWorks\.astro_astro_type_script.*\.js$/.test(f));

test('JS compilado: módulo propio, sin .style, wheel, touchmove, preventDefault ni requestAnimationFrame', () => {
  assert.ok(archivo, 'existe el script compilado de HowItWorks');
  const js = readFileSync(`${dir}/${archivo}`, 'utf8');
  for (const prohibido of [/\.style\b/, /setAttribute\(\s*["']style/, /wheel/, /touchmove/, /preventDefault/, /requestAnimationFrame/, /console\./, /["']scroll["']/]) {
    assert.ok(!prohibido.test(js), `contiene ${prohibido}`);
  }
  assert.match(js, /IntersectionObserver/);
  assert.match(js, /-50% 0px -50% 0px/);
});

test('JS compilado: ≤1,5 KB gzip', () => {
  const js = readFileSync(`${dir}/${archivo}`);
  const gz = gzipSync(js, { level: 9 }).length;
  assert.ok(gz <= 1536, `${gz} bytes gzip`);
});

test('el HTML referencia el script como archivo del mismo origen (sin script en línea nuevo)', () => {
  const html = readFileSync(fileURLToPath(new URL('../dist/index.html', import.meta.url)), 'utf8');
  assert.ok(html.includes(archivo), 'enlazado por nombre');
  assert.match(html, new RegExp(`<script[^>]*type="module"[^>]*src="[^"]*${archivo.replace(/\./g, '\\.')}"`));
});
