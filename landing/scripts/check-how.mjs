// `npm run check:how`: solo las comprobaciones K1 a K10 de la narrativa de "Cómo funciona" (D-L9). Requiere `npm run build` antes.
// Uso: node scripts/check-how.mjs [ruta-de-landing]
import { fileURLToPath } from 'node:url';
import { createContext, exists } from './lib/util.mjs';
import { run } from './checks/how.mjs';

const ctx = createContext(process.argv[2] ?? fileURLToPath(new URL('..', import.meta.url)));
if (!exists(ctx.distDir)) {
  console.error('FUGA landing: no hay dist/. ejecuta `npm run build` primero.');
  process.exit(1);
}
const LABEL = { PASS: 'APROBADO', FAIL: 'FALLIDO', PENDIENTE: 'PENDIENTE' };
let failed = 0;
for (const r of run(ctx)) {
  console.log(`[${LABEL[r.status]}] ${r.id}: ${r.name}`);
  for (const d of r.details) console.log(`    ${d}`);
  if (r.status === 'FAIL') failed++;
}
process.exit(failed > 0 ? 1 : 0);
