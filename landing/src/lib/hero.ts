// Posición del disco de luz dentro de la caja del héroe (D-L8). Funciones puras, sin DOM ni
// Date: la hora entra como parámetro. Solo sintaxis borrable (Node las carga sin compilar).

import { discPosition, type Theme } from './theme.ts';

export type HeroLayout = 'desktop' | 'mobile';

export interface HeroDisc {
  /** Fracción recorrida del periodo del Tema (igual que `discPosition`). */
  t: number;
  /** Posición en píxeles CSS dentro de la caja del héroe. */
  px: { x: number; y: number };
  /** Posición en unidades del viewBox 1440 x 720. */
  vb: { x: number; y: number };
}

/**
 * Convierte píxeles de la caja del héroe (`vw` x `vh`) a unidades del viewBox 1440 x 720
 * con `preserveAspectRatio="xMidYMid slice"`.
 */
export function pxToViewBox(
  x: number,
  y: number,
  vw: number,
  vh: number,
): { x: number; y: number } {
  const s = Math.max(vw / 1440, vh / 720);
  const ox = (vw - 1440 * s) / 2;
  const oy = (vh - 720 * s) / 2;
  return { x: (x - ox) / s, y: (y - oy) / s };
}

/**
 * Disco del héroe: en escritorio recorre la banda derecha del cielo (66 a 90 % del ancho,
 * 16 a 44 % del alto); en móvil, la franja superior reservada (50 a 78 % del ancho,
 * y de 96 a 136 px). `t` sale de `discPosition` (Requisito 5.9 se conserva).
 */
export function heroDiscPosition(
  theme: Theme,
  hourFloat: number,
  vw: number,
  vh: number,
  layout: HeroLayout,
): HeroDisc {
  const { t } = discPosition(theme, hourFloat);
  const k = Math.sin(Math.PI * t);
  const px =
    layout === 'desktop'
      ? { x: vw * (0.66 + 0.24 * t), y: vh * (0.44 - 0.28 * k) }
      : { x: vw * (0.5 + 0.28 * t), y: 136 - 40 * k };
  return { t, px, vb: pxToViewBox(px.x, px.y, vw, vh) };
}
