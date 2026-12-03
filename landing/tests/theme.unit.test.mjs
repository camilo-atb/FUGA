import { test } from 'node:test';
import assert from 'node:assert/strict';
import { resolveTheme, discPosition } from '../src/lib/theme.ts';

const close = (a, b, eps = 1e-9) => assert.ok(Math.abs(a - b) < eps, `${a} no es cercano a ${b}`);

test('resolveTheme: límites horarios del modo automático', () => {
  assert.deepEqual(resolveTheme(null, 6), { theme: 'dia', mode: 'auto' });
  assert.deepEqual(resolveTheme(null, 17.999), { theme: 'dia', mode: 'auto' });
  assert.deepEqual(resolveTheme(null, 18), { theme: 'noche', mode: 'auto' });
  assert.deepEqual(resolveTheme(null, 5.999), { theme: 'noche', mode: 'auto' });
});

test('resolveTheme: un valor guardado válido manda sobre la hora', () => {
  assert.deepEqual(resolveTheme('noche', 12), { theme: 'noche', mode: 'noche' });
  assert.deepEqual(resolveTheme('dia', 23), { theme: 'dia', mode: 'dia' });
});

test('resolveTheme: un valor guardado inválido se trata como automático', () => {
  assert.deepEqual(resolveTheme('x', 12), { theme: 'dia', mode: 'auto' });
  assert.deepEqual(resolveTheme('', 3), { theme: 'noche', mode: 'auto' });
});

test('discPosition: inicio del periodo de día (t = 0)', () => {
  const p = discPosition('dia', 6);
  close(p.t, 0);
  close(p.x, 172.8);
  // y = 720 * (0,5 - 0,34 * sen(0)) = 360: el disco parte del horizonte.
  close(p.y, 360);
});

test('discPosition: mitad del periodo (t = 0,5) es la cima y coincide con el valor por defecto sin JS', () => {
  const p = discPosition('dia', 12);
  close(p.t, 0.5);
  close(p.x, 720);
  close(p.y, 115.2);
  const n = discPosition('noche', 0);
  close(n.t, 0.5);
  close(n.x, 720);
  close(n.y, 115.2);
});

test('discPosition: Tema día mostrado a las 21 h da t = 0,25 (Requisito 5.9)', () => {
  close(discPosition('dia', 21).t, 0.25);
});

test('discPosition: el final exacto del periodo vuelve a t = 0 (módulo 12)', () => {
  close(discPosition('dia', 18).t, 0);
  close(discPosition('noche', 6).t, 0);
  assert.ok(discPosition('dia', 17.999).t > 0.999);
});
