import { test } from 'node:test';
import assert from 'node:assert/strict';
import { diffKeys } from '../src/lib/i18n.ts';
import { forAll } from './helpers/prng.mjs';

const ITERATIONS = 200;
const KEYS = ['a', 'b', 'c', 'd'];

function genTree(rng, depth) {
  const tree = {};
  const n = rng.int(0, 3);
  for (let i = 0; i < n; i++) {
    const key = rng.pick(KEYS);
    tree[key] = depth > 1 && rng.bool() ? genTree(rng, depth - 1) : rng.string('xyz', 3) || 'v';
  }
  return tree;
}

const clone = (o) => JSON.parse(JSON.stringify(o));

// Independiente de la implementación: conjunto de rutas de hojas de texto
// (los subárboles vacíos no aportan rutas).
function nodePaths(tree, prefix = '', out = new Set()) {
  for (const [k, v] of Object.entries(tree)) {
    const p = prefix ? `${prefix}.${k}` : k;
    if (v && typeof v === 'object') nodePaths(v, p, out);
    else out.add(p);
  }
  return out;
}
const sameSet = (x, y) => x.size === y.size && [...x].every((p) => y.has(p));

function allPaths(tree, prefix = '', out = []) {
  for (const [k, v] of Object.entries(tree)) {
    const p = prefix ? `${prefix}.${k}` : k;
    out.push([p, tree, k]);
    if (v && typeof v === 'object') allPaths(v, p, out);
  }
  return out;
}

// Feature: fuga-landing, Property 3: Paridad de claves i18n es simétrica y detecta cualquier divergencia
// **Validates: Requirements 2.3**
test('Property 3: diffKeys vacío si y solo si las rutas coinciden, y simétrico', () => {
  forAll(ITERATIONS, (rng) => {
    const a = genTree(rng, 4);
    const caso = rng.int(0, 3);
    let b;
    if (caso === 0) b = clone(a);
    else if (caso === 1) b = genTree(rng, 4);
    else {
      b = clone(a);
      const nodes = allPaths(b);
      if (nodes.length > 0) {
        const [, parent, key] = rng.pick(nodes);
        if (caso === 2) delete parent[key];
        else {
          parent[key + 'Z'] = parent[key];
          delete parent[key];
        }
      }
    }
    const ab = diffKeys(a, b, 'a', 'b');
    const ba = diffKeys(b, a, 'b', 'a');
    const iguales = sameSet(nodePaths(a), nodePaths(b));
    assert.equal(ab.length === 0, iguales, `ab=${JSON.stringify(ab)}`);
    assert.equal(ba.length === 0, iguales);
    assert.equal(ab.length, ba.length);
    // Simetría: lo que falta en b según (a,b) es lo que falta en b según (b,a).
    assert.deepEqual([...ab].sort(), [...ba].sort());
  });
});
