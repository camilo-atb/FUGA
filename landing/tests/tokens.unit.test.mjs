import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const read = (rel) => readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8');
const css = read('../src/styles/tokens.css');
const steering = read('../../.kiro/steering/visual-design.md');

function block(selectorRegex) {
  const m = selectorRegex.exec(css);
  assert.ok(m, `no se encontró el bloque ${selectorRegex}`);
  const vars = {};
  for (const v of m[1].matchAll(/--([a-z-]+):\s*([^;]+);/g)) vars[v[1]] = v[2].trim();
  return vars;
}
const dia = block(/:root,\s*:root\[data-tema="dia"\]\s*\{([^}]*)\}/);
const noche = block(/:root\[data-tema="noche"\]\s*\{([^}]*)\}/);

// Tabla Bosque de visual-design.md 3.2 (solo lectura).
const bosqueStart = steering.indexOf('**Bosque** (predeterminado)');
const marStart = steering.indexOf('**Mar**', bosqueStart);
assert.ok(bosqueStart > 0 && marStart > bosqueStart, 'no se encontró la tabla Bosque');
const bosque = {};
for (const row of steering.slice(bosqueStart, marStart).matchAll(/^\|\s*`([A-Za-z]+)`\s*\|\s*`(#[0-9A-Fa-f]{6})`\s*\|\s*`(#[0-9A-Fa-f]{6})`\s*\|/gm)) {
  bosque[row[1]] = { oscuro: row[2].toUpperCase(), claro: row[3].toUpperCase() };
}

// Rol de la app -> variable de la landing.
const MAPA = {
  fondo: 'fondo',
  superficie: 'superficie',
  superficieElevada: 'elevada',
  contorno: 'contorno',
  texto: 'texto',
  textoSuave: 'texto-suave',
  primario: 'primario',
  sobrePrimario: 'sobre-primario',
  primarioSuave: 'primario-suave',
  sobrePrimarioSuave: 'sobre-primario-suave',
  intencion: 'intencion',
  intencionContenedor: 'intencion-contenedor',
  sobreIntencionContenedor: 'sobre-intencion-contenedor',
  error: 'error',
};

test('la tabla Bosque se leyó completa (15 roles)', () => {
  assert.equal(Object.keys(bosque).length, 15);
});

for (const [rol, variable] of Object.entries(MAPA)) {
  test(`--${variable} coincide con el rol ${rol} de Bosque en día y noche`, () => {
    assert.ok(bosque[rol], `rol ${rol} ausente en visual-design.md`);
    assert.equal(dia[variable]?.toUpperCase(), bosque[rol].claro, `día ${variable}`);
    assert.equal(noche[variable]?.toUpperCase(), bosque[rol].oscuro, `noche ${variable}`);
  });
}

test('opacidades de las crestas (landing-design.md 5)', () => {
  assert.equal(dia['cresta-lejana'], '0.20');
  assert.equal(dia['cresta-media'], '0.36');
  assert.equal(noche['cresta-lejana'], '0.14');
  assert.equal(noche['cresta-media'], '0.26');
});

test('color-scheme por tema, valores por defecto del disco y transición de 600 ms', () => {
  assert.match(css, /:root\[data-tema="dia"\]\s*\{[^}]*color-scheme:\s*light;/);
  assert.match(css, /:root\[data-tema="noche"\]\s*\{[^}]*color-scheme:\s*dark;/);
  assert.match(css, /--disc-x:\s*1080px/);
  assert.match(css, /--disc-y:\s*190px/);
  assert.match(css, /@media \(max-width: 767px\)\s*\{\s*:root\s*\{\s*--disc-x:\s*800px;\s*--disc-y:\s*100px;/);
  assert.match(css, /transition:\s*background-color 600ms ease,\s*color 600ms ease/);
});

test('prefers-reduced-motion anula las duraciones', () => {
  assert.match(css, /@media \(prefers-reduced-motion: reduce\)[\s\S]*transition-duration:\s*0ms !important/);
});
