import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { slotView } from '../src/lib/slot.ts';
import { attrsOf } from '../scripts/lib/html.mjs';

// Tarea 19.1 y 19.2: capturas reales integradas en media.json. Esta prueba comprueba que las rutas
// existen en public/media/, que el alt no está vacío en ES ni en EN, que cada ranura produce el
// número de imágenes esperado (una por tema o una sola para ambos), y que el width/height REAL del
// archivo (declarado por variante en media.json y emitido por el <img> en dist/) coincide con las
// dimensiones reales de cada captura. No se decodifica el binario de ninguna imagen.
const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const dist = (p) => here(`../dist/${p}`);
const media = JSON.parse(readFileSync(here('../src/data/media.json'), 'utf8'));
const byId = Object.fromEntries(media.map((s) => [s.id, s]));
const mediaFile = (name) => here(`../public/media/${name.replace(/^\/+/, '')}`);

// Dimensiones reales de los archivos entregados (px), tomadas del propio archivo durante 19.1.
// Fuente de verdad para el <img>: el navegador reserva esta proporción y evita el salto de layout (CLS).
const REAL_DIM = {
  'intention-light.webp': { w: 760, h: 1542 },
  'intention-dark.webp': { w: 760, h: 1565 },
  'invitation.webp': { w: 760, h: 1643 },
  'history.webp': { w: 760, h: 1689 },
  'nfc.webp': { w: 1024, h: 765 },
};

test('media.json tiene las cinco ranuras esperadas', () => {
  assert.deepEqual(
    media.map((s) => s.id).sort(),
    ['hero-inicio', 'paso-1', 'paso-2', 'paso-3', 'paso-4'],
  );
});

test('toda ruta de día/noche definida existe en public/media/', () => {
  for (const s of media) {
    for (const campo of ['dia', 'noche']) {
      const v = String(s[campo] ?? '').trim();
      if (v !== '') assert.ok(existsSync(mediaFile(v)), `${s.id}.${campo}: falta public/media/${v}`);
    }
  }
});

test('el alt de cada ranura está presente y no vacío en ES y EN (paridad)', () => {
  for (const s of media) {
    for (const lang of ['es', 'en']) {
      const alt = s.alt?.[lang];
      assert.equal(typeof alt, 'string', `${s.id}: alt.${lang} debe ser texto`);
      assert.ok(alt.trim().length > 0, `${s.id}: alt.${lang} vacío`);
    }
  }
});

test('asignación aprobada por el propietario: pasos 1 a 4 con captura, hero-inicio pendiente', () => {
  // paso-1: una imagen por tema (día y noche).
  assert.equal(byId['paso-1'].dia, 'intention-light.webp');
  assert.equal(byId['paso-1'].noche, 'intention-dark.webp');
  const p1 = slotView(byId['paso-1'], 'es');
  assert.equal(p1.kind, 'imagenes');
  assert.deepEqual(p1.images.map((i) => i.theme), ['dia', 'noche']);

  // paso-2 (Invitación), paso-3 (foto NFC) y paso-4 (Historial): una sola imagen para ambos temas.
  const unaImagen = {
    'paso-2': 'invitation.webp',
    'paso-3': 'nfc.webp',
    'paso-4': 'history.webp',
  };
  for (const [id, archivo] of Object.entries(unaImagen)) {
    const v = slotView(byId[id], 'es');
    assert.equal(v.kind, 'imagenes', id);
    assert.equal(v.images.length, 1, `${id}: una sola <img> para ambos temas`);
    assert.equal(v.images[0].theme, 'ambos', id);
    assert.ok(v.images[0].src.endsWith(archivo), `${id}: ${v.images[0].src}`);
  }

  // hero-inicio sigue pendiente (no se entregó captura de Inicio; no se renderiza, D-L8).
  assert.equal(slotView(byId['hero-inicio'], 'es').kind, 'pendiente');
});

test('paso-3 es una foto (proporción 4:3) y el resto capturas de teléfono', () => {
  assert.equal(byId['paso-3'].tipo, 'foto');
  for (const id of ['paso-1', 'paso-2', 'paso-4']) assert.equal(byId[id].tipo, 'captura', id);
});

// --- 19.2: dimensiones reales por variante ---

test('media.json declara el width/height REAL de cada variante entregada', () => {
  for (const s of media) {
    for (const variant of ['dia', 'noche']) {
      const file = String(s[variant] ?? '').trim();
      if (file === '') continue;
      const esperado = REAL_DIM[file];
      assert.ok(esperado, `${s.id}.${variant}: ${file} sin dimensión real conocida`);
      const d = s.dim?.[variant];
      assert.ok(d, `${s.id}.${variant}: falta dim en media.json`);
      assert.deepEqual({ w: d.w, h: d.h }, esperado, `${s.id}.${variant}: ${file}`);
    }
  }
});

test('slotView emite el width/height real del archivo de cada variante', () => {
  // paso-1: dos variantes con dimensiones distintas (claro 760x1542, oscuro 760x1565).
  const p1 = slotView(byId['paso-1'], 'es');
  assert.deepEqual(
    p1.images.map((i) => [i.theme, i.width, i.height]),
    [
      ['dia', 760, 1542],
      ['noche', 760, 1565],
    ],
  );
  // Una sola variante -> una <img> "ambos" con las dimensiones de esa variante.
  const esperados = {
    'paso-2': [760, 1643],
    'paso-3': [1024, 765],
    'paso-4': [760, 1689],
  };
  for (const [id, [w, h]] of Object.entries(esperados)) {
    const v = slotView(byId[id], 'es');
    assert.equal(v.images[0].width, w, `${id} width`);
    assert.equal(v.images[0].height, h, `${id} height`);
  }
});

// --- 19.2: el <img> en dist/ lleva las dimensiones reales, loading=lazy y decoding=async (K4) ---

/** Mapa de ruta de archivo -> dimensión real, derivado de media.json (fuente de verdad del build). */
const dimByPath = (() => {
  const out = {};
  for (const s of media) {
    for (const variant of ['dia', 'noche']) {
      const file = String(s[variant] ?? '').trim();
      if (file === '') continue;
      out[file] = s.dim?.[variant];
    }
  }
  return out;
})();

for (const file of ['index.html', 'en/index.html']) {
  const html = readFileSync(dist(file), 'utf8');
  const imgs = (html.match(/<img\b[^>]*>/g) ?? []).map(attrsOf).filter((a) => /\/media\//.test(a.src ?? ''));

  test(`${file}: hay <img> de media (teléfono fijo + copias en línea)`, () => {
    // 5 archivos de media (paso-1 día y noche, paso-2, paso-3, paso-4), cada uno en línea y en la capa del teléfono fijo.
    assert.equal(imgs.length, 10, `imágenes de media en ${file}`);
  });

  test(`${file}: cada <img> de media coincide en width/height con el archivo real`, () => {
    for (const a of imgs) {
      const src = String(a.src).split('?')[0].replace(/^.*\/media\//, '');
      const esperado = dimByPath[src];
      assert.ok(esperado, `${src}: ruta sin entrada con dim en media.json`);
      assert.equal(Number(a.width), esperado.w, `${src}: width`);
      assert.equal(Number(a.height), esperado.h, `${src}: height`);
    }
  });

  test(`${file}: K4 — cada <img> de media tiene loading="lazy", decoding="async" y ruta de media.json`, () => {
    const rutas = new Set(media.flatMap((s) => [s.dia, s.noche]).filter((p) => typeof p === 'string' && p.trim() !== ''));
    for (const a of imgs) {
      assert.equal(a.loading, 'lazy', `loading en ${a.src}`);
      assert.equal(a.decoding, 'async', `decoding en ${a.src}`);
      const src = String(a.src).split('?')[0];
      assert.ok([...rutas].some((p) => src.endsWith(p.replace(/^\/+/, ''))), `${src}: ruta fuera de media.json`);
    }
  });
}
