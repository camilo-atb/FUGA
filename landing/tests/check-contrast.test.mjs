import { test, after } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { makeLanding, cleanup } from './helpers/tmp.mjs';
import { createContext } from '../scripts/lib/util.mjs';
import { contrastRatio, parseTokens } from '../scripts/lib/contrast.mjs';
import { checkContrast } from '../scripts/checks/contrast.mjs';

after(cleanup);
const tokensCss = readFileSync(fileURLToPath(new URL('../src/styles/tokens.css', import.meta.url)), 'utf8');
const ctxOf = (css) => createContext(makeLanding({ 'src/styles/tokens.css': css }).landing);

test('contraste: blanco sobre negro es 21:1 y el par de Bosque claro primario/fondo es unos 5,85:1', () => {
  assert.equal(Math.round(contrastRatio('#FFFFFF', '#000000') * 100) / 100, 21);
  assert.equal(contrastRatio('#2B6A53', '#F2F6F3').toFixed(2), '5.85');
  assert.equal(contrastRatio('#000', '#000'), 1);
});

test('contraste: parseTokens separa los temas día y noche y lee los hex', () => {
  const t = parseTokens(tokensCss);
  assert.equal(t.dia['--fondo'], '#F2F6F3');
  assert.equal(t.noche['--fondo'], '#0E1B20');
  assert.equal(t.noche['--primario'], '#8ED1AA');
});

test('contraste: los tokens reales pasan todos los pares en ambos temas', () => {
  const r = checkContrast(ctxOf(tokensCss));
  assert.equal(r.status, 'PASS', r.details.join('\n'));
});

test('contraste: un par que falla se reporta con el par y el tema', () => {
  const bad = tokensCss.replace('--texto-suave: #4B615C;', '--texto-suave: #E0E8E4;');
  const r = checkContrast(ctxOf(bad));
  assert.equal(r.status, 'FAIL');
  assert.match(r.details.join('\n'), /dia/);
  assert.match(r.details.join('\n'), /texto-suave/);
});
