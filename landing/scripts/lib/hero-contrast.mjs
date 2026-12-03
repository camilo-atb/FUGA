// Matriz de contraste del héroe (D-L8, design.md "Contraste del héroe"). Sin colores nuevos:
// todo se mezcla a partir de los tokens de tokens.css y de las opacidades de la escena.
import { contrastRatio, blend } from './contrast.mjs';

/** Opacidad del velo de legibilidad (.hero-velo): 70 % de --fondo. */
export const VELO = 0.7;
/** Opacidad por defecto del resplandor si no se puede leer de ClaroScene.astro. */
export const LUZ_POR_DEFECTO = 0.35;

/** Opacidad máxima del resplandor por tema, leída de ClaroScene.astro (`--luz`). */
export function parseLuz(astroSource) {
  const noche = /data-tema=['"]noche['"]\]\)\s*\.claro-scene\s*\{[^}]*--luz:\s*([\d.]+)/.exec(astroSource)?.[1];
  const dia = /\.claro-scene\s*\{[^}]*?--luz:\s*([\d.]+)/.exec(astroSource)?.[1];
  return { dia: dia ? Number(dia) : LUZ_POR_DEFECTO, noche: noche ? Number(noche) : dia ? Number(dia) : LUZ_POR_DEFECTO };
}

/** Fondos posibles bajo el texto del héroe (B1..B8) para los tokens `t` de un tema. */
export function heroBackgrounds(t, luz) {
  const lejana = Number(t['--cresta-lejana']);
  const media = Number(t['--cresta-media']);
  const B1 = t['--fondo'];
  const B2 = blend(t['--primario-suave'], B1, 0.45); // cielo: 55 % fondo + 45 % primario-suave
  const B3 = blend(t['--intencion'], B2, luz);
  const B3b = blend(t['--intencion'], B1, luz);
  const B4 = blend(t['--primario'], B1, lejana);
  const B5 = blend(t['--primario'], B1, media);
  const B6 = blend(t['--primario'], B4, media);
  const B7 = blend(t['--intencion'], B6, luz);
  const B8 = blend(t['--primario'], B1, 0.4);
  return { B1, B2, B3, B3b, B4, B5, B6, B7, B8 };
}

/** Fondos donde se admite --texto SIN velo (B7 queda fuera: la geometría impide que el resplandor llegue a la cresta media bajo texto). */
const SIN_VELO = ['B1', 'B2', 'B3', 'B3b', 'B4', 'B5', 'B6', 'B8'];

/**
 * Comprueba la matriz del héroe. `tokens` = parseTokens(); `luzPorTema` = { dia, noche }.
 * Devuelve { problems, n, minimos } (n = pares comprobados).
 */
export function heroContrast(tokens, luzPorTema = { dia: LUZ_POR_DEFECTO, noche: LUZ_POR_DEFECTO }) {
  const problems = [];
  let n = 0;
  for (const tema of ['dia', 'noche']) {
    const t = tokens[tema];
    const faltan = ['--fondo', '--texto', '--texto-suave', '--intencion', '--primario', '--primario-suave', '--cresta-lejana', '--cresta-media'].filter((k) => !t[k]);
    if (faltan.length > 0) {
      problems.push(`tema ${tema}: faltan ${faltan.join(', ')} para la matriz del héroe`);
      continue;
    }
    const luz = luzPorTema[tema];
    const bg = heroBackgrounds(t, luz);
    for (const id of SIN_VELO) {
      n++;
      const r = contrastRatio(t['--texto'], bg[id]);
      if (r < 4.5) problems.push(`héroe, tema ${tema}: --texto sobre ${id} (${bg[id]}) sin velo = ${r.toFixed(2)}:1, mínimo 4.5:1`);
    }
    for (const id of Object.keys(bg)) {
      const veladoSobre = blend(t['--fondo'], bg[id], VELO);
      for (const fg of ['--texto-suave', '--intencion']) {
        n++;
        const r = contrastRatio(t[fg], veladoSobre);
        if (r < 4.5) problems.push(`héroe, tema ${tema}: ${fg} sobre ${id} con velo (${veladoSobre}) = ${r.toFixed(2)}:1, mínimo 4.5:1`);
      }
    }
  }
  return { problems, n };
}
