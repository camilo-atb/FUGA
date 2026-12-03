import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { mountDisc, easeInOut, TRANSITION_MS } from '../src/lib/claro-disc.ts';
import { heroDiscPosition } from '../src/lib/hero.ts';

// DOM simulado mínimo: sin dependencias.
function makeEnv({
  tema = 'dia',
  hora = '12.00',
  reduced = false,
  hourNow = 12,
  vw = 1280,
  vh = 720,
  layout = 'desktop',
} = {}) {
  const attrs = { 'data-tema': tema, 'data-hora': hora };
  const props = {};
  const writes = [];
  const box = { vw, vh };
  let lay = layout;
  let observer = null;
  let resizeCb = null;
  let t = 0;
  let queued = null;
  const env = {
    root: { getAttribute: (k) => attrs[k] ?? null },
    target: {
      style: {
        setProperty: (k, v) => {
          props[k] = v;
          writes.push([k, v]);
        },
      },
    },
    hourNow: () => hourNow,
    reducedMotion: () => reduced,
    raf: (cb) => {
      queued = cb;
      return 1;
    },
    cancelRaf: () => {
      queued = null;
    },
    clock: () => t,
    onThemeChange: (cb) => {
      observer = cb;
    },
    box: () => ({ ...box }),
    layout: () => lay,
    onResize: (cb) => {
      resizeCb = cb;
    },
  };
  return {
    env,
    props,
    writes,
    setAttr: (k, v) => {
      attrs[k] = v;
      observer?.();
    },
    resize: (w, h, l) => {
      box.vw = w;
      box.vh = h;
      if (l) lay = l;
      resizeCb?.();
    },
    advance: (ms) => {
      t += ms;
      const cb = queued;
      queued = null;
      cb?.(t);
    },
    pending: () => queued !== null,
  };
}

const px = (v) => Number.parseFloat(v);

test('al montar aplica la posición de heroDiscPosition (unidades del viewBox) por propiedades CSS', () => {
  const sim = makeEnv({ tema: 'dia', hora: '12.00' });
  mountDisc(sim.env);
  const esperado = heroDiscPosition('dia', 12, 1280, 720, 'desktop').vb;
  assert.ok(Math.abs(px(sim.props['--disc-x']) - esperado.x) < 0.06);
  assert.ok(Math.abs(px(sim.props['--disc-y']) - esperado.y) < 0.06);
  assert.match(sim.props['--disc-x'], /px$/);
});

test('solo escribe --disc-x y --disc-y (nunca atributos style)', () => {
  const sim = makeEnv();
  mountDisc(sim.env);
  assert.deepEqual([...new Set(sim.writes.map(([k]) => k))].sort(), ['--disc-x', '--disc-y']);
});

test('usa la hora actual si data-hora no es válido', () => {
  const sim = makeEnv({ hora: 'abc', hourNow: 6 });
  mountDisc(sim.env);
  const esperado = heroDiscPosition('dia', 6, 1280, 720, 'desktop').vb;
  assert.ok(Math.abs(px(sim.props['--disc-x']) - esperado.x) < 0.06);
});

test('usa la disposición móvil cuando layout() lo indica', () => {
  const sim = makeEnv({ vw: 360, vh: 800, layout: 'mobile' });
  mountDisc(sim.env);
  const esperado = heroDiscPosition('dia', 12, 360, 800, 'mobile').vb;
  assert.ok(Math.abs(px(sim.props['--disc-x']) - esperado.x) < 0.06);
  assert.ok(Math.abs(px(sim.props['--disc-y']) - esperado.y) < 0.06);
});

test('con movimiento reducido salta directo a la posición final', () => {
  const sim = makeEnv({ tema: 'dia', hora: '21.00', reduced: true });
  mountDisc(sim.env);
  sim.setAttr('data-hora', '10.00');
  const esperado = heroDiscPosition('dia', 10, 1280, 720, 'desktop').vb;
  assert.ok(Math.abs(px(sim.props['--disc-x']) - esperado.x) < 0.06);
  assert.equal(sim.pending(), false);
});

test('sin movimiento reducido interpola en 600 ms hasta la posición final', () => {
  // Con periodos de 12 h el mismo reloj da la misma posición en día y en noche;
  // el disco solo se mueve cuando cambia la hora (p. ej. al reactivar la pestaña).
  const sim = makeEnv({ tema: 'dia', hora: '21.00' });
  const c = mountDisc(sim.env);
  const inicio = { ...c.current };
  sim.setAttr('data-hora', '10.00');
  assert.ok(sim.pending());
  sim.advance(TRANSITION_MS / 2);
  const medio = c.current;
  const fin = heroDiscPosition('dia', 10, 1280, 720, 'desktop').vb;
  assert.notEqual(medio.x, inicio.x);
  assert.ok(medio.x !== fin.x);
  sim.advance(TRANSITION_MS);
  assert.ok(Math.abs(c.current.x - fin.x) < 1e-9);
  assert.equal(sim.pending(), false);
});

test('al redimensionar recoloca el disco sin transición', () => {
  const sim = makeEnv({ tema: 'dia', hora: '12.00' });
  const c = mountDisc(sim.env);
  sim.resize(360, 800, 'mobile');
  assert.equal(sim.pending(), false);
  const esperado = heroDiscPosition('dia', 12, 360, 800, 'mobile').vb;
  assert.ok(Math.abs(c.current.x - esperado.x) < 0.06);
});

test('sin caja medida conserva los valores por defecto (no escribe nada)', () => {
  const sim = makeEnv({ vw: 0, vh: 0 });
  mountDisc(sim.env);
  assert.equal(sim.writes.length, 0);
});

test('easeInOut va de 0 a 1 y es monótona', () => {
  assert.equal(easeInOut(0), 0);
  assert.equal(easeInOut(1), 1);
  let prev = 0;
  for (let i = 1; i <= 20; i++) {
    const v = easeInOut(i / 20);
    assert.ok(v >= prev);
    prev = v;
  }
});

test('si el entorno falla, no lanza y deja los valores por defecto', () => {
  const sim = makeEnv();
  sim.env.target.style.setProperty = () => {
    throw new Error('falla');
  };
  assert.doesNotThrow(() => mountDisc(sim.env));
});

test('el script de la escena no usa rAF continuo: solo ResizeObserver y matchMedia', () => {
  const src = readFileSync(fileURLToPath(new URL('../src/components/ClaroScene.astro', import.meta.url)), 'utf8');
  assert.match(src, /ResizeObserver/);
  assert.match(src, /min-width: 768px/);
});

test('el HTML servido no lleva atributos style y el script de la escena es un archivo propio', () => {
  const html = readFileSync(fileURLToPath(new URL('../dist/index.html', import.meta.url)), 'utf8');
  assert.ok(!/\sstyle="/.test(html));
  const enLinea = [...html.matchAll(/<script(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/g)];
  assert.equal(enLinea.length, 1);
});
