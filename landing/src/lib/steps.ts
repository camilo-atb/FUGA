// Paso activo de la narrativa "Cómo funciona" (D-L9). Funciones puras: sin DOM, `window` ni `Date`.
// Las usan el módulo de cliente (how-steps.ts) y las pruebas.

/** Caja de un paso en coordenadas de viewport; `top` inclusivo, `bottom` exclusivo. */
export interface Box {
  top: number;
  bottom: number;
}

/**
 * Número del paso activo, de 1 a `boxes.length`.
 * - Antes de la primera caja: 1. Después de la última: n.
 * - Dentro de la caja i (top <= center < bottom): i.
 * - En un hueco entre cajas: `previous` (se conserva el paso activo), acotado a [1, n].
 */
export function activeStep(boxes: Box[], center: number, previous: number): number {
  const n = boxes.length;
  if (n === 0) return 1;
  if (center < boxes[0].top) return 1;
  if (center >= boxes[n - 1].bottom) return n;
  for (let i = 0; i < n; i++) {
    if (center >= boxes[i].top && center < boxes[i].bottom) return i + 1;
  }
  const p = Math.trunc(previous);
  return Math.min(n, Math.max(1, Number.isFinite(p) ? p : 1));
}

/** Paso en el que se dispara el Anillo de Llegada. */
export const RING_STEP = 3;

/**
 * Dispara el anillo una sola vez: `play` es verdadero únicamente la primera vez que `active` vale 3.
 * `played` se conserva en cuanto el anillo se ha disparado.
 */
export function ringTrigger(played: boolean, active: number): { play: boolean; played: boolean } {
  const play = !played && active === RING_STEP;
  return { play, played: played || play };
}
