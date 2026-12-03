import { test } from 'node:test';
import assert from 'node:assert/strict';
import { diffKeys, findEmpty, getPath, entries } from '../src/lib/i18n.ts';

test('diffKeys informa la clave faltante en el segundo diccionario', () => {
  assert.deepEqual(diffKeys({ a: { b: 'x' } }, { a: {} }), ['a.b (falta en b)']);
});

test('diffKeys informa la clave faltante en el primero y usa las etiquetas de archivo', () => {
  assert.deepEqual(diffKeys({ a: 'x' }, { a: 'x', c: 'y' }, 'es.json', 'en.json'), ['c (falta en es.json)']);
});

test('diffKeys devuelve lista vacía con árboles iguales', () => {
  assert.deepEqual(diffKeys({ a: { b: 'x' }, c: 'y' }, { c: 'z', a: { b: 'w' } }), []);
});

test('findEmpty detecta cadenas vacías y de solo espacios con su ruta', () => {
  assert.deepEqual(findEmpty({ a: '', b: { c: '   ', d: 'ok' } }), ['a', 'b.c']);
  assert.deepEqual(findEmpty({ a: 'ok' }), []);
});

test('getPath y entries recorren rutas anidadas', () => {
  const d = { a: { b: 'x' }, c: 'y' };
  assert.equal(getPath(d, 'a.b'), 'x');
  assert.equal(getPath(d, 'a.z'), undefined);
  assert.deepEqual(entries(d), [['a.b', 'x'], ['c', 'y']]);
});
