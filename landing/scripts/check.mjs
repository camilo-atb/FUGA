// Verificador de la landing (`npm run check`). Node puro: sin paquetes de terceros y sin red.
// Uso: node scripts/check.mjs [ruta-de-landing]
// Lee dist/ (ejecuta `npm run build` antes), src/data/, src/i18n/ y branding/.
// Código de salida: 0 si ninguna comprobación obligatoria falla; 1 en otro caso.
import { fileURLToPath } from 'node:url';
import { createContext, exists, walk } from './lib/util.mjs';
import * as structure from './checks/structure.mjs';
import * as content from './checks/content.mjs';
import * as contrast from './checks/contrast.mjs';
import * as perf from './checks/perf.mjs';
import * as hero from './checks/hero.mjs';
import * as how from './checks/how.mjs';

const landingDir = process.argv[2] ?? fileURLToPath(new URL('..', import.meta.url));
const ctx = createContext(landingDir);

if (!exists(ctx.distDir) || walk(ctx.distDir).filter((f) => f.endsWith('.html')).length === 0) {
  console.error('FUGA landing: no hay dist/. ejecuta `npm run build` primero.');
  process.exit(1);
}

const LABEL = { PASS: 'APROBADO', FAIL: 'FALLIDO', PENDIENTE: 'PENDIENTE' };
const results = [];
for (const [group, mod] of [['estructura', structure], ['contenido', content], ['contraste', contrast], ['rendimiento', perf], ['héroe', hero], ['cómo funciona', how]]) {
  try {
    results.push(...mod.run(ctx));
  } catch (e) {
    results.push({ id: `${group}-error`, name: `Error interno en las comprobaciones de ${group}`, status: 'FAIL', details: [String(e?.stack ?? e)] });
  }
}

console.log('FUGA landing: Verificador (npm run check)');
console.log(`Landing: ${ctx.landingDir}`);
console.log('');
for (const r of results) {
  console.log(`[${LABEL[r.status]}] ${r.id}: ${r.name}`);
  const show = r.status === 'PASS' ? r.details.slice(0, 3) : r.details;
  for (const d of show) console.log(`    ${d}`);
}

const count = (s) => results.filter((r) => r.status === s).length;
const failed = results.filter((r) => r.status === 'FAIL');
console.log('');
console.log('Resumen');
console.log(`  Aprobadas: ${count('PASS')}`);
console.log(`  Fallidas:  ${count('FAIL')}`);
console.log(`  Pendientes (informativas, no bloquean): ${count('PENDIENTE')}`);
if (failed.length > 0) {
  console.log('');
  console.log('Fallos (archivo, clave o valor causante):');
  for (const r of failed) for (const d of r.details) console.log(`  - [${r.id}] ${d}`);
  process.exit(1);
}
console.log('');
console.log('Resultado: aprobado.');
