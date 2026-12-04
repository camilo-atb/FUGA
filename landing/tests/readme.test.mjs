import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { parseFuentesTable, ALLOWED_SOURCES } from '../scripts/checks/structure.mjs';

const file = fileURLToPath(new URL('../README.md', import.meta.url));
const bytes = readFileSync(file);
const md = bytes.toString('utf8');
const section = (title) => {
  const m = new RegExp(`^## [^\\n]*${title}[^\\n]*\\n([\\s\\S]*?)(?=^## |$(?![\\s\\S]))`, 'im').exec(md);
  assert.ok(m, `falta la sección "${title}"`);
  return m[1];
};

test('README: UTF-8 sin BOM y sin corrupción de acentos', () => {
  assert.notDeepEqual([...bytes.subarray(0, 3)], [0xef, 0xbb, 0xbf]);
  assert.ok(!md.includes('\uFFFD'));
  assert.ok(!md.includes('Ã'));
  assert.ok(!/\p{L}\?\p{L}/u.test(md), 'un "?" entre letras sugiere un acento perdido');
});

test('README: las 15 secciones del diseño están presentes', () => {
  for (const t of [
    'Qué es', 'Requisitos', 'Comandos', 'Activar la descarga', 'Añadir capturas', 'Contacto', 'Tema',
    'site', 'Tabla_Fuentes', 'Fuentes tipográficas', 'Registro de Pendientes', 'Revisión del inglés',
    'Accesibilidad', 'Alcance P1', 'Higiene del repositorio',
  ]) section(t);
  for (const t of ['Estado de P0', 'Dependencias', 'Desviaciones']) section(t);
});

test('README: entorno, comandos y orden build, test, check', () => {
  const s = section('Requisitos') + section('Comandos');
  for (const x of ['24.12.0', '11.6.2', '.nvmrc', 'npm install', 'npm run build', 'npm test', 'npm run check', 'npm run dev', 'npm run preview', 'Ctrl+C']) assert.ok(s.includes(x), x);
  assert.match(section('Comandos'), /build[\s\S]*test[\s\S]*check/i);
  assert.match(section('Comandos'), /larga duración/i);
});

test('README: cómo rellenar release.json, media.json y contact.json', () => {
  const s = section('Activar la descarga') + section('Añadir capturas') + section('Contacto');
  for (const x of ['release.json', 'releaseUrl', 'apkUrl', 'sha256', 'tamanoMB', 'Próximamente', 'media.json', 'public/media/', 'contact.json']) assert.ok(s.includes(x), x);
});

test('README: tema, site/base, fuentes y Lista_Negaciones', () => {
  const tema = section('Tema');
  for (const x of ['hora local', 'fuga-tema', 'prefers-color-scheme', 'C4']) assert.ok(tema.includes(x), x);
  assert.match(tema, /no se reeval/i);
  const sb = section('site');
  for (const x of ['astro.config.mjs', '/FUGA', 'withBase', 'https://camilo-atb.github.io/FUGA/', 'deploy-landing.yml']) assert.ok(sb.includes(x), x);
  const f = section('Fuentes tipográficas');
  for (const x of ['TTF', 'OFL', 'WOFF2', 'pendiente']) assert.ok(f.includes(x), x);
  assert.ok(md.includes('src/data/negations.json'));
});

test('README: Registro de Pendientes lista todo lo que falta y el marcador visible', () => {
  const s = section('Registro de Pendientes');
  for (const x of [
    'URL pública', 'base', 'Release publicada', 'URL de la Release', 'URL del APK', 'versión', 'tamaño', 'SHA-256',
    'capturas reales', 'video', 'Devpost', 'contacto', 'revisión del inglés', 'bloquea P1', 'WOFF2', 'Lighthouse',
    'revisión visual', 'lector de pantalla', 'dispositivo real', 'ancho',
  ]) assert.ok(s.toLowerCase().includes(x.toLowerCase()), x);
});

test('README: Revisión del inglés con estado pendiente', () => {
  const s = section('Revisión del inglés');
  assert.match(s, /estado:\s*\*{0,2}\s*pendiente/i);
  for (const x of ['fecha', 'revisor', 'notas', 'p1', 'publicación']) assert.ok(s.toLowerCase().includes(x), x);
});

test('README: accesibilidad manual con resultados "no verificada"', () => {
  const s = section('Accesibilidad');
  assert.ok((s.match(/no verificada/g) ?? []).length >= 4);
  for (const x of ['teclado', '200', '400', 'espaciado', 'lector de pantalla', 'día', 'noche']) assert.ok(s.toLowerCase().includes(x), x);
});

test('README: regla de mantenimiento de la tabla de permisos (escrita a mano, no se genera del manifiesto)', () => {
  const s = section('Mantenimiento de la tabla de permisos');
  for (const x of ['a mano', 'no se genera', 'manifiesto', 'privacy.permissions', 'build']) assert.ok(s.includes(x), x);
});

test('README: P1 y P2 documentado, no construido (parallax, estrellas, video, QR)', () => {
  const s = section('Alcance P1');
  assert.match(s, /documentado, no construido/i);
  for (const x of ['parallax', 'estrellas', 'video', 'QR', 'P2']) assert.ok(s.toLowerCase().includes(x.toLowerCase()), x);
});

test('README: higiene, dependencias y desviaciones registradas', () => {
  assert.ok(section('Higiene del repositorio').includes('check-privacy.ps1'));
  const d = section('Dependencias');
  for (const x of ['astro', '@astrojs/check', 'typescript']) assert.ok(d.includes(x), x);
  const dev = section('Desviaciones');
  for (const x of ['anchors', 'fuentes.json', 'node-crypto.d.ts', 'node-fs.d.ts', 'assetsInlineLimit', 'nav.ts', 'slot.ts', 'rotation.ts', 'cta.ts', 'footer.ts', 'LandingPage.astro', 'DownloadSection']) assert.ok(dev.includes(x), x);
  assert.match(dev, /un solo `?<nav>`?/i);
});

test('Tabla_Fuentes: S01 a S31, una fila cada una, estados válidos y orígenes permitidos', () => {
  const rows = parseFuentesTable(md);
  assert.deepEqual(rows.map((r) => r.id), Array.from({ length: 31 }, (_, i) => `S${String(i + 1).padStart(2, '0')}`));
  for (const r of rows) {
    assert.ok(['Confirmada', 'Pendiente'].includes(r.estado), `${r.id} estado ${r.estado}`);
    assert.ok(r.es && r.en && r.ubicacion, `${r.id} columnas vacías`);
    if (r.estado === 'Confirmada') assert.ok(ALLOWED_SOURCES.includes(r.origen), `${r.id} origen ${r.origen}`);
  }
  assert.equal(rows.find((r) => r.id === 'S19').estado, 'Pendiente');
});
