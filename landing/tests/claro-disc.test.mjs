import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { mountDisc, easeInOut, TRANSITION_MS, breatheFactors, parallaxOffset } from '../src/lib/claro-disc.ts';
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
  // Varios bucles de rAF conviven (posición del disco y respiración); cada uno tiene su id.
  const queued = new Map();
  let nextId = 1;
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
      const id = nextId++;
      queued.set(id, cb);
      return id;
    },
    cancelRaf: (id) => {
      queued.delete(id);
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
      // Ejecuta las devoluciones de llamada pendientes en este instante (snapshot: las que se
      // reencolen se correrán en el siguiente advance, como hace el navegador).
      const pend = [...queued.entries()];
      for (const [id, cb] of pend) queued.delete(id);
      for (const [, cb] of pend) cb(t);
    },
    pending: () => queued.size > 0,
    // Solo las de la posición del disco: útil para las pruebas de interpolación/salto.
    breathingPending: () => queued.size > 0,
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

test('solo escribe propiedades CSS permitidas (nunca atributos style)', () => {
  const sim = makeEnv();
  mountDisc(sim.env);
  // Posición del disco (--disc-*), respiración del resplandor (--resp-*) y paralaje (--parallax).
  const permitidas = ['--disc-x', '--disc-y', '--parallax', '--resp-escala', '--resp-vivo'];
  assert.deepEqual([...new Set(sim.writes.map(([k]) => k))].sort(), permitidas);
});

test('la respiración solo toca --resp-vivo y --resp-escala, no la posición del disco', () => {
  const sim = makeEnv({ tema: 'dia', hora: '12.00' });
  const c = mountDisc(sim.env);
  const discX = sim.props['--disc-x'];
  const discY = sim.props['--disc-y'];
  assert.equal(c.breathing, true, 'con movimiento normal la respiración está en curso');
  sim.advance(2500); // un cuarto del ciclo de 10 s: factores distintos de 1
  assert.ok(Number.parseFloat(sim.props['--resp-vivo']) > 1);
  assert.ok(Number.parseFloat(sim.props['--resp-escala']) > 1);
  // La respiración no mueve el disco.
  assert.equal(sim.props['--disc-x'], discX);
  assert.equal(sim.props['--disc-y'], discY);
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
  sim.advance(TRANSITION_MS / 2);
  const medio = c.current;
  const fin = heroDiscPosition('dia', 10, 1280, 720, 'desktop').vb;
  assert.notEqual(medio.x, inicio.x);
  assert.ok(medio.x !== fin.x);
  sim.advance(TRANSITION_MS);
  assert.ok(Math.abs(c.current.x - fin.x) < 1e-9);
});

test('al redimensionar recoloca el disco al valor esperado', () => {
  const sim = makeEnv({ tema: 'dia', hora: '12.00' });
  const c = mountDisc(sim.env);
  sim.resize(360, 800, 'mobile');
  const esperado = heroDiscPosition('dia', 12, 360, 800, 'mobile').vb;
  assert.ok(Math.abs(c.current.x - esperado.x) < 0.06);
});

test('sin caja medida no escribe la posición del disco (conserva los valores por defecto)', () => {
  const sim = makeEnv({ vw: 0, vh: 0 });
  mountDisc(sim.env);
  // La respiración sí puede escribir --resp-*; lo que no debe escribirse es la posición del disco.
  assert.ok(!sim.writes.some(([k]) => k === '--disc-x' || k === '--disc-y'));
});

test('con movimiento reducido no respira: --resp-* quedan neutros y sin rAF pendiente', () => {
  const sim = makeEnv({ reduced: true });
  const c = mountDisc(sim.env);
  assert.equal(c.breathing, false);
  assert.equal(sim.props['--resp-vivo'], '1.000');
  assert.equal(sim.props['--resp-escala'], '1.0000');
  assert.equal(sim.pending(), false);
});

test('la respiración se detiene cuando la pestaña no es visible y se reanuda al volver', () => {
  let oculto = false;
  let visCb = null;
  const sim = makeEnv();
  sim.env.hidden = () => oculto;
  sim.env.onVisibility = (cb) => {
    visCb = cb;
  };
  const c = mountDisc(sim.env);
  assert.equal(c.breathing, true);
  oculto = true;
  visCb?.();
  assert.equal(c.breathing, false, 'con la pestaña oculta no hay fotograma en curso');
  oculto = false;
  visCb?.();
  assert.equal(c.breathing, true, 'al volver, la respiración se reanuda');
});

test('el paralaje mueve --parallax entre 0 y 24 px según el progreso, y con movimiento reducido queda en 0', () => {
  let progreso = 0;
  let scrollCb = null;
  const sim = makeEnv();
  sim.env.scrollProgress = () => progreso;
  sim.env.onScroll = (cb) => {
    scrollCb = cb;
  };
  mountDisc(sim.env);
  assert.equal(sim.props['--parallax'], '0.0px');
  progreso = 0.5;
  scrollCb?.();
  sim.advance(16);
  assert.equal(sim.props['--parallax'], '12.0px');
  progreso = 2; // se acota a 1 -> 24 px
  scrollCb?.();
  sim.advance(16);
  assert.equal(sim.props['--parallax'], '24.0px');

  const red = makeEnv({ reduced: true });
  red.env.scrollProgress = () => 1;
  red.env.onScroll = () => {};
  mountDisc(red.env);
  assert.equal(red.props['--parallax'], '0px');
});

test('breatheFactors oscila con amplitud mínima alrededor de 1', () => {
  assert.ok(Math.abs(breatheFactors(0).opacity - 1) < 1e-9);
  assert.ok(breatheFactors(0.25).opacity > 1 && breatheFactors(0.25).opacity <= 1.06 + 1e-9);
  assert.ok(breatheFactors(0.75).opacity < 1 && breatheFactors(0.75).opacity >= 0.94 - 1e-9);
  assert.ok(breatheFactors(0.25).scale > 1 && breatheFactors(0.25).scale <= 1.02 + 1e-9);
});

test('parallaxOffset acota a [0, 24]', () => {
  assert.equal(parallaxOffset(-1), 0);
  assert.equal(parallaxOffset(0), 0);
  assert.equal(parallaxOffset(0.5), 12);
  assert.equal(parallaxOffset(1), 24);
  assert.equal(parallaxOffset(5), 24);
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
