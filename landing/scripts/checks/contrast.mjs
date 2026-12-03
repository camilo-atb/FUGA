// Comprobación 10: contraste WCAG de los pares de la matriz (Requisito 3.12) en ambos Temas.
import { join } from 'node:path';
import { readText, exists, pass, fail } from '../lib/util.mjs';
import { contrastRatio, parseTokens } from '../lib/contrast.mjs';
import { heroContrast, parseLuz, LUZ_POR_DEFECTO } from '../lib/hero-contrast.mjs';

const ID = 'contraste';
const NAME = 'Contraste WCAG de los pares de color en ambos Temas (R3.12)';

// [primer plano, fondo, mínimo, descripción]
const PAIRS = [
  ['--texto', '--fondo', 4.5, 'texto sobre fondo'],
  ['--texto-suave', '--fondo', 4.5, 'texto suave sobre fondo'],
  ['--texto-suave', '--superficie', 4.5, 'texto suave sobre superficie'],
  ['--sobre-primario', '--primario', 4.5, 'texto sobre primario'],
  ['--sobre-primario-suave', '--primario-suave', 4.5, 'texto sobre primario suave'],
  ['--primario', '--fondo', 4.5, 'primario como texto sobre fondo'],
  ['--intencion', '--fondo', 4.5, 'intención sobre fondo'],
  ['--primario', '--fondo', 3, 'primario como icono, foco o borde sobre fondo'],
  ['--texto-suave', '--fondo', 4.5, 'línea explicativa del CTA (texto suave sobre fondo)'],
];

export function checkContrast(ctx) {
  const file = join(ctx.srcDir, 'styles', 'tokens.css');
  if (!exists(file)) return fail(ID, NAME, ['src/styles/tokens.css: no existe']);
  const tokens = parseTokens(readText(file));
  const problems = [];
  let n = 0;
  for (const tema of ['dia', 'noche']) {
    const t = tokens[tema];
    for (const [fg, bg, min, what] of PAIRS) {
      if (!t[fg] || !t[bg]) {
        problems.push(`tema ${tema}: falta ${!t[fg] ? fg : bg} en tokens.css (${what})`);
        continue;
      }
      n++;
      const ratio = contrastRatio(t[fg], t[bg]);
      if (ratio < min) problems.push(`tema ${tema}: ${fg} sobre ${bg} (${what}) = ${ratio.toFixed(2)}:1, mínimo ${min}:1`);
    }
  }
  // Símbolo monocromo del Tema día: --primario sobre #F2F6F3, 3:1 como mínimo (R6.6).
  const prim = tokens.dia['--primario'];
  if (prim) {
    n++;
    const ratio = contrastRatio(prim, '#F2F6F3');
    if (ratio < 3) problems.push(`tema dia: símbolo monocromo --primario sobre #F2F6F3 = ${ratio.toFixed(2)}:1, mínimo 3:1`);
  }
  // Matriz del héroe (D-L8): texto sin velo, texto suave e intención con velo, sobre cielo, resplandor y crestas.
  const escena = join(ctx.srcDir, 'components', 'ClaroScene.astro');
  const luz = exists(escena) ? parseLuz(readText(escena)) : { dia: LUZ_POR_DEFECTO, noche: LUZ_POR_DEFECTO };
  const hero = heroContrast(tokens, luz);
  n += hero.n;
  problems.push(...hero.problems);
  return problems.length > 0 ? fail(ID, NAME, problems) : pass(ID, NAME, [`${n} pares comprobados (incluida la matriz del héroe)`]);
}

export const run = (ctx) => [checkContrast(ctx)];
