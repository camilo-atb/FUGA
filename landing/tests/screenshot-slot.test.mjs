import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss, ruleBodies } from './helpers/dist-css.mjs';
import { slotView, expectedKey, FRAME_SIZE } from '../src/lib/slot.ts';

const dist = (p) => fileURLToPath(new URL(`../dist/${p}`, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8'));

const base = {
  id: 'hero-inicio',
  tipo: 'captura',
  alt: { es: 'Alt en español', en: 'Alt in English' },
  dia: '',
  noche: '',
};

// --- Modelo de vista con fixtures ---
test('ambas rutas vacías: marcador pendiente con identificador y sin imágenes', () => {
  const v = slotView({ ...base }, 'es');
  assert.equal(v.kind, 'pendiente');
  assert.equal(v.id, 'hero-inicio');
  assert.deepEqual(v.images, []);
});

test('ambas rutas definidas: dos <img>, una por tema, con alt del idioma y dimensiones', () => {
  const v = slotView({ ...base, dia: 'inicio-dia.png', noche: 'inicio-noche.png' }, 'en');
  assert.equal(v.kind, 'imagenes');
  assert.deepEqual(
    v.images.map((i) => [i.theme, i.src, i.alt]),
    [
      ['dia', '/media/inicio-dia.png', 'Alt in English'],
      ['noche', '/media/inicio-noche.png', 'Alt in English'],
    ],
  );
  for (const i of v.images) {
    assert.equal(i.width, FRAME_SIZE.phone.width);
    assert.equal(i.height, FRAME_SIZE.phone.height);
  }
});

test('una sola ruta definida: un único <img> para ambos temas y sin marcador', () => {
  for (const [dia, noche] of [['solo.png', ''], ['', 'solo.png']]) {
    const v = slotView({ ...base, dia, noche }, 'es');
    assert.equal(v.kind, 'imagenes');
    assert.equal(v.images.length, 1);
    assert.equal(v.images[0].theme, 'ambos');
    assert.equal(v.images[0].src, '/media/solo.png');
  }
});

test('tipo foto usa un marco de proporción fija sin bisel; captura usa marco de teléfono', () => {
  assert.equal(slotView({ ...base, tipo: 'foto' }, 'es').frame, 'photo');
  assert.equal(slotView({ ...base, tipo: 'captura' }, 'es').frame, 'phone');
  const foto = slotView({ ...base, tipo: 'foto', dia: 'a.jpg', noche: 'b.jpg' }, 'es');
  assert.equal(foto.images[0].width, FRAME_SIZE.photo.width);
});

test('expectedKey: ids de ranura a claves del diccionario', () => {
  assert.equal(expectedKey('hero-inicio'), 'slot.expected.heroInicio');
  assert.equal(expectedKey('paso-3'), 'slot.expected.paso3');
});

test('la configuración real (tarea 19.1) integra las capturas entregadas y deja hero-inicio pendiente', () => {
  const media = json('../src/data/media.json');
  assert.equal(media.length, 5);
  const byId = Object.fromEntries(media.map((s) => [s.id, s]));
  // hero-inicio sigue pendiente: no se entregó captura de Inicio y no se renderiza (D-L8).
  assert.equal(slotView(byId['hero-inicio'], 'es').kind, 'pendiente');
  // paso-1: día y noche (dos variantes).
  const p1 = slotView(byId['paso-1'], 'es');
  assert.equal(p1.kind, 'imagenes');
  assert.deepEqual(p1.images.map((i) => i.theme), ['dia', 'noche']);
  // paso-2, paso-3 y paso-4: una sola imagen para ambos temas.
  for (const id of ['paso-2', 'paso-3', 'paso-4']) {
    const v = slotView(byId[id], 'es');
    assert.equal(v.kind, 'imagenes', id);
    assert.equal(v.images.length, 1, id);
    assert.equal(v.images[0].theme, 'ambos', id);
  }
});

// --- HTML construido (tarea 19.1: los cuatro pasos tienen captura; solo hero-inicio sigue pendiente) ---
for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = readFileSync(dist(file), 'utf8');
  const texto = lang === 'es' ? 'Captura real próximamente' : 'Real screenshot coming soon';

  test(`${file}: los cuatro pasos muestran su captura y ya no el marcador pendiente`, () => {
    const marcadores = html.match(new RegExp(`>${texto}</`, 'g')) ?? [];
    assert.equal(marcadores.length, 0, 'tarea 19.1: ninguna ranura de los pasos sigue pendiente');
    for (const id of ['paso-1', 'paso-2', 'paso-3', 'paso-4']) {
      assert.ok(html.includes(`data-slot="${id}"`), id);
    }
    assert.ok(!html.includes('data-slot="hero-inicio"'), 'D-L8: la ranura del héroe no se renderiza');
  });

  test(`${file}: cada figura de paso contiene su <img> real con alt, width, height y decoding`, () => {
    const figuras = [...html.matchAll(/<figure\b[^>]*data-slot="paso-\d"[\s\S]*?<\/figure>/g)].map((m) => m[0]);
    // 4 pasos × 2 apariciones (en línea y en la capa del teléfono fijo).
    assert.equal(figuras.length, 8);
    for (const f of figuras) {
      assert.ok(/<img\b/.test(f), 'la figura del paso lleva su imagen real');
      assert.ok(!/<button\b|<input\b|<ul\b|<li\b/.test(f), 'sin elementos que imiten una pantalla');
      assert.ok(!/dashed/.test(f), 'sin borde discontinuo');
      for (const img of f.match(/<img\b[^>]*>/g) ?? []) {
        for (const attr of ['src', 'alt', 'width', 'height']) {
          assert.ok(new RegExp(`\\s${attr}=`).test(img), `${attr} en ${img}`);
        }
        assert.ok(/decoding="async"/.test(img), `decoding en ${img}`);
      }
    }
  });

  test(`${file}: tipos de marco: pasos 1, 2 y 4 de teléfono; paso 3 de foto`, () => {
    const tipoDe = (id) => new RegExp(`<figure[^>]*class="slot slot--(phone|photo)[^"]*"[^>]*data-slot="${id}"`).exec(html)?.[1];
    // Las copias del teléfono fijo repiten el mismo tipo (se comprueba en how-narrative.test.mjs).
    assert.equal(tipoDe('paso-1'), 'phone');
    assert.equal(tipoDe('paso-2'), 'phone');
    assert.equal(tipoDe('paso-3'), 'photo');
    assert.equal(tipoDe('paso-4'), 'phone');
  });
}

test('no se oculta por prefers-color-scheme: el CSS usa data-tema', () => {
  const dir = dist('_astro');
  const css = readFileSync(`${dir}/${readFileSync(dist('index.html'), 'utf8').match(/_astro\/([^"]+\.css)/)[1]}`, 'utf8');
  assert.ok(!/prefers-color-scheme/.test(css));
});

test('D-L8: el marcador es una superficie tonal sin borde y no hay `dashed` en el CSS ni en el HTML compilados', () => {
  const css = distCss();
  assert.ok(!/dashed/.test(css), 'sin dashed en el CSS');
  for (const f of ['index.html', 'en/index.html']) assert.ok(!/dashed/.test(readFileSync(dist(f), 'utf8')), f);
  const cuerpo = ruleBodies(css, '.slot--phone .marco--pendiente').join(';');
  assert.match(cuerpo, /background-color:\s*var\(--superficie\)/);
  assert.match(cuerpo, /border-radius:\s*20px/);
  assert.ok(!/border:|box-shadow/.test(cuerpo), 'sin borde ni sombra');
});