import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss } from './helpers/dist-css.mjs';
import { createRotation, INTERVAL_MS, MAX_CHANGES } from '../src/lib/rotation.ts';

const dist = (p) => fileURLToPath(new URL(`../dist/${p}`, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8'));

/** Reloj simulado: avanza el tiempo y dispara los temporizadores vencidos. */
function fakeClock() {
  let now = 0;
  let nextId = 1;
  const timers = new Map();
  return {
    env: {
      setTimeout(cb, ms) {
        const id = nextId++;
        timers.set(id, { at: now + ms, cb });
        return id;
      },
      clearTimeout(id) {
        timers.delete(id);
      },
    },
    advance(ms) {
      const end = now + ms;
      for (;;) {
        const due = [...timers.entries()].filter(([, t]) => t.at <= end).sort((a, b) => a[1].at - b[1].at)[0];
        if (!due) break;
        timers.delete(due[0]);
        now = due[1].at;
        due[1].cb();
      }
      now = end;
    },
    pending: () => timers.size,
  };
}

function setup() {
  const clock = fakeClock();
  const changes = [];
  let done = 0;
  const r = createRotation(clock.env, {
    count: 5,
    onChange: (index, n) => changes.push([index, n]),
    onDone: () => done++,
  });
  return { clock, changes, r, done: () => done };
}

test('constantes de R8.8: 4 s y un máximo de 6 cambios', () => {
  assert.equal(INTERVAL_MS, 4000);
  assert.equal(MAX_CHANGES, 6);
});

test('cambia cada 4 s, hace como máximo 6 cambios y deja la última frase', () => {
  const { clock, changes, r, done } = setup();
  r.start();
  clock.advance(3999);
  assert.equal(changes.length, 0);
  clock.advance(1);
  assert.deepEqual(changes, [[1, 1]]);
  clock.advance(4000 * 20);
  assert.equal(changes.length, 6);
  assert.deepEqual(changes.map((c) => c[0]), [1, 2, 3, 4, 0, 1]);
  assert.equal(r.state.done, true);
  assert.equal(r.state.index, 1, 'queda visible la última frase mostrada');
  assert.equal(done(), 1);
  assert.equal(clock.pending(), 0, 'sin más temporizadores');
});

test('pausar detiene los cambios y reanudar conserva los que quedaban', () => {
  const { clock, changes, r } = setup();
  r.start();
  clock.advance(4000 * 2); // 2 cambios
  r.pause();
  assert.equal(r.state.paused, true);
  clock.advance(60000);
  assert.equal(changes.length, 2, 'pausada: no cambia');
  r.resume();
  assert.equal(r.state.paused, false);
  clock.advance(4000 * 10);
  assert.equal(changes.length, MAX_CHANGES, 'completa exactamente los 6 cambios en total');
});

test('pausar o reanudar repetidos no duplican temporizadores', () => {
  const { clock, r } = setup();
  r.start();
  r.pause();
  r.pause();
  r.resume();
  r.resume();
  assert.equal(clock.pending(), 1);
});

test('con una sola frase no hay rotación', () => {
  const clock = fakeClock();
  const changes = [];
  const r = createRotation(clock.env, { count: 1, onChange: (i) => changes.push(i) });
  r.start();
  clock.advance(100000);
  assert.deepEqual(changes, []);
  assert.equal(r.state.done, true);
});

test('reanudar tras terminar no hace nada', () => {
  const { clock, changes, r } = setup();
  r.start();
  clock.advance(4000 * 10);
  r.resume();
  clock.advance(4000 * 10);
  assert.equal(changes.length, MAX_CHANGES);
});

// --- HTML construido ---
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = readFileSync(dist(file), 'utf8');
  const d = dicts[lang].hero;
  const dia = Object.values(d.phrasesDay);
  const noche = Object.values(d.phrasesNight);
  const bloque = /<div\b[^>]*data-rotatoria[^>]*>[\s\S]*?class="sr-only sr-noche[^>]*>[\s\S]*?<\/p>/.exec(html)?.[0] ?? '';

  test(`${file}: contenedor con aria-live="off" y primera frase de día activa como texto fijo`, () => {
    assert.ok(bloque.length > 0, 'bloque data-rotatoria');
    assert.match(/<div\b[^>]*data-rotatoria[^>]*>/.exec(bloque)[0], /aria-live="off"/);
    const activas = [...bloque.matchAll(/<span\b[^>]*data-activa="true"[^>]*>([^<]*)<\/span>/g)].map((m) => m[1]);
    assert.deepEqual(activas, [dia[0], noche[0]], 'una activa por lista (CSS muestra una según el tema)');
  });

  test(`${file}: texto estático para lectores de pantalla con las 5 frases de cada lista`, () => {
    const sr = [...bloque.matchAll(/<p\b[^>]*class="sr-only[^"]*"[^>]*>([\s\S]*?)<\/p>/g)].map((m) => m[1]);
    assert.equal(sr.length, 2);
    for (const [texto, lista] of [[sr[0], dia], [sr[1], noche]]) {
      for (const frase of lista) assert.ok(texto.includes(frase), frase);
      assert.ok(texto.includes(d.phrasesIntro));
    }
  });

  test(`${file}: las frases visibles son aria-hidden y están en Fraunces (clase voz)`, () => {
    assert.match(bloque, /<p\b[^>]*class="[^"]*\bvoz\b[^"]*"[^>]*aria-hidden="true"|<p\b[^>]*aria-hidden="true"[^>]*class="[^"]*\bvoz\b/);
    for (const f of [...dia, ...noche]) assert.ok(bloque.includes(`>${f}</span>`), f);
  });

  test(`${file}: el botón Pausar sale oculto del servidor (sin JS no hay botón) y con nombre accesible`, () => {
    const btn = /<button\b[^>]*data-pausa[^>]*>/.exec(bloque)?.[0] ?? '';
    assert.match(btn, /\bhidden\b/);
    assert.match(btn, /type="button"/);
    assert.ok(btn.includes(`aria-label="${d.pauseLabel}"`), btn);
    assert.ok(btn.includes(`data-resume-label="${d.resumeLabel}"`));
    assert.ok(bloque.includes(`<span class="sr-only" data-pausa-texto`) && bloque.includes(`>${d.pause}</span>`));
    assert.ok(/<svg\b[^>]*aria-hidden="true"/.test(bloque.slice(bloque.indexOf('data-pausa'))));
  });
}

test('etiqueta pequeña antes de la frase y botón de pausa de 48×48 (D-L8)', () => {
  for (const [file, lang] of [['index.html', 'es'], ['en/index.html', 'en']]) {
    const html = readFileSync(dist(file), 'utf8');
    const i = html.indexOf('data-rotatoria');
    const etiqueta = html.indexOf(dicts[lang].hero.phraseLabel, i);
    assert.ok(etiqueta > i && etiqueta < html.indexOf('class="voz frase pila"', i), file);
    assert.match(html.slice(i, etiqueta), /class="etiqueta nota"/);
  }
  const dir = dist('_astro');
  const css = distCss();
  const pausa = /\.pausa\{([^}]*)\}/.exec(css)?.[1] ?? '';
  assert.match(pausa, /width:48px/);
  assert.match(pausa, /height:48px/);
  assert.ok(!/@keyframes|animation:/.test(css));
});

test('el JavaScript de la frase omite la rotación con prefers-reduced-motion', () => {
  const dir = dist('_astro');
  const todo = readdirSync(dir)
    .filter((f) => f.endsWith('.js'))
    .map((f) => readFileSync(`${dir}/${f}`, 'utf8'))
    .filter((s) => s.includes('data-rotatoria'));
  assert.equal(todo.length, 1, 'un solo archivo contiene la lógica de la frase');
  assert.ok(todo[0].includes('prefers-reduced-motion'));
});
