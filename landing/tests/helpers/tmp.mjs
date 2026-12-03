// Árboles temporales para probar el Verificador (tests/fixtures/run-*, se borran al terminar).
// Las claves son rutas relativas a `landing/`; con `../` se escribe en la raíz simulada del repositorio.
import { mkdirSync, writeFileSync, rmSync, rmdirSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const base = fileURLToPath(new URL('../fixtures/', import.meta.url));
const made = [];
let counter = 0;

export function makeLanding(files = {}) {
  const repo = join(base, `run-${process.pid}-${++counter}`);
  const landing = join(repo, 'landing');
  made.push(repo);
  mkdirSync(landing, { recursive: true });
  for (const [rel, content] of Object.entries(files)) {
    const target = resolve(landing, rel);
    if (!target.startsWith(repo)) throw new Error(`ruta fuera del árbol temporal: ${rel}`);
    mkdirSync(dirname(target), { recursive: true });
    writeFileSync(target, content);
  }
  return { landing, repo };
}

export function cleanup() {
  for (const dir of made.splice(0)) rmSync(dir, { recursive: true, force: true });
  try {
    rmdirSync(base); // solo si quedó vacío (otros procesos de prueba pueden estar usándolo)
  } catch {
    /* no vacío o inexistente */
  }
}
