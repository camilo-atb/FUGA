import { test, after } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { makeLanding, cleanup } from './helpers/tmp.mjs';
import { createContext } from '../scripts/lib/util.mjs';
import { contrastRatio, parseTokens, blend } from '../scripts/lib/contrast.mjs';
import { heroBackgrounds, heroContrast, parseLuz, VELO } from '../scripts/lib/hero-contrast.mjs';
import { checkContrast } from '../scripts/checks/contrast.mjs';

after(cleanup);
const read = (rel) => readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8');
const tokensCss = read('../src/styles/tokens.css');
const tokens = parseTokens(tokensCss);
const luz = parseLuz(read('../src/components/ClaroScene.astro'));

test('héroe: parseTokens lee también las opacidades de las crestas', () => {
  assert.equal(tokens.dia['--cresta-lejana'], '0.20');
  assert.equal(tokens.noche['--cresta-media'], '0.26');
});

test('héroe: blend interpola por canal (0 = fondo, 1 = primer plano)', () => {
  assert.equal(blend('#FFFFFF', '#000000', 0.5), '#808080');
  assert.equal(blend('#123456', '#ABCDEF', 1), '#123456');
  assert.equal(blend('#123456', '#ABCDEF', 0), '#ABCDEF');
});

test('héroe: la matriz B1 a B8 cumple 4,5:1 en ambos temas con los tokens reales', () => {
  const r = heroContrast(tokens, luz);
  assert.deepEqual(r.problems, []);
  assert.ok(r.n >= 50);
});

test('héroe: con el resplandor al 35 % (diseño) también pasa', () => {
  assert.deepEqual(heroContrast(tokens, { dia: 0.35, noche: 0.35 }).problems, []);
});

test('héroe: sin velo, --texto-suave sobre el solapamiento de crestas (B6) no llega a 4,5:1 y con velo sí', () => {
  for (const tema of ['dia', 'noche']) {
    const t = tokens[tema];
    const b6 = heroBackgrounds(t, luz[tema]).B6;
    assert.ok(contrastRatio(t['--texto-suave'], b6) < 4.5, `${tema} sin velo`);
    assert.ok(contrastRatio(t['--texto-suave'], blend(t['--fondo'], b6, VELO)) >= 4.5, `${tema} con velo`);
  }
});

test('héroe: una cresta demasiado opaca hace fallar el par, con tema, fondo y razón en el mensaje', () => {
  const bad = parseTokens(tokensCss.replace('--cresta-media: 0.36;', '--cresta-media: 0.95;'));
  const r = heroContrast(bad, luz);
  assert.ok(r.problems.length > 0);
  assert.match(r.problems.join('\n'), /tema dia/);
  assert.match(r.problems.join('\n'), /B[0-9b]+/);
});

test('héroe: checkContrast incluye la matriz del héroe y pasa con los archivos reales', () => {
  const files = {
    'src/styles/tokens.css': tokensCss,
    'src/components/ClaroScene.astro': read('../src/components/ClaroScene.astro'),
  };
  const ctx = createContext(makeLanding(files).landing);
  const r = checkContrast(ctx);
  assert.equal(r.status, 'PASS', r.details.join('\n'));
  assert.match(r.details.join(' '), /héroe/);
});
