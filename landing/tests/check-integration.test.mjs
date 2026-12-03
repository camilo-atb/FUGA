// Pruebas del Verificador sobre la landing real (tarea 13.5). Requieren `npm run build` previo.
import { test, after } from 'node:test';
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { makeLanding, cleanup } from './helpers/tmp.mjs';

after(cleanup);
const landing = fileURLToPath(new URL('..', import.meta.url));
const script = fileURLToPath(new URL('../scripts/check.mjs', import.meta.url));
const run = (dir) => spawnSync(process.execPath, [script, dir], { encoding: 'utf8' });

test('check.mjs sin dist/ sale con código distinto de 0 y pide ejecutar el build', () => {
  const { landing: empty } = makeLanding({ 'src/data/release.json': '{}' });
  const r = run(empty);
  assert.notEqual(r.status, 0);
  assert.match(r.stdout + r.stderr, /ejecuta `npm run build` primero/);
});

test('check.mjs sobre la landing real (release, medios y contacto vacíos) sale con 0 e imprime un resultado por comprobación', { skip: !existsSync(`${landing}dist/index.html`) && 'falta dist/: ejecutar npm run build' }, () => {
  const r = run(landing);
  assert.equal(r.status, 0, r.stdout + r.stderr);
  const lines = r.stdout.split(/\r?\n/);
  assert.ok(lines.filter((l) => /^\[(APROBADO|FALLIDO|PENDIENTE)\]/.test(l)).length >= 19, 'al menos 19 resultados individuales');
  assert.ok(!lines.some((l) => l.startsWith('[FALLIDO]')));
  assert.match(r.stdout, /Resumen/);
  assert.match(r.stdout, /PENDIENTE.*(captura|ranura|Release|release)/i);
});
