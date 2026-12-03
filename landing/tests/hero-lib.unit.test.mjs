import { test } from 'node:test';
import assert from 'node:assert/strict';
import { heroDiscPosition, pxToViewBox } from '../src/lib/hero.ts';
import { discPosition } from '../src/lib/theme.ts';

const close = (a, b, eps = 1e-6) => assert.ok(Math.abs(a - b) <= eps, `${a} vs ${b}`);

test('escritorio 1280x720 a las 12 h (tema día): px = (998,4; 115,2)', () => {
  const d = heroDiscPosition('dia', 12, 1280, 720, 'desktop');
  close(d.px.x, 998.4);
  close(d.px.y, 115.2);
  close(d.t, 0.5);
});

test('móvil 360 de ancho a las 12 h: x = 230,4 e y = 96', () => {
  const d = heroDiscPosition('dia', 12, 360, 800, 'mobile');
  close(d.px.x, 230.4);
  close(d.px.y, 96);
});

test('pxToViewBox(998,4; 115,2; 1280; 720) da (1078,4; 115,2)', () => {
  const v = pxToViewBox(998.4, 115.2, 1280, 720);
  close(v.x, 1078.4);
  close(v.y, 115.2);
});

test('t coincide con el de discPosition y vb es la conversión de px', () => {
  for (const [theme, h] of [['dia', 6], ['dia', 17.999], ['noche', 18], ['noche', 0]]) {
    const d = heroDiscPosition(theme, h, 1280, 720, 'desktop');
    assert.equal(d.t, discPosition(theme, h).t);
    const v = pxToViewBox(d.px.x, d.px.y, 1280, 720);
    close(d.vb.x, v.x);
    close(d.vb.y, v.y);
  }
});

test('en el borde del periodo (t = 0) el disco queda a la izquierda de la banda y más bajo', () => {
  const d = heroDiscPosition('dia', 6, 1280, 720, 'desktop');
  close(d.px.x, 0.66 * 1280);
  close(d.px.y, 0.44 * 720);
});
