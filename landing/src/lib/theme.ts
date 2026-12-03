// Funciones puras del tema y del disco de luz. Sin DOM, sin Date interno:
// la hora entra como parámetro. Las usan el script del cliente, el Verificador
// y las pruebas (solo sintaxis borrable: Node las carga sin compilar).

export type Theme = 'dia' | 'noche';
export type ThemeMode = 'auto' | 'dia' | 'noche';

export interface ResolvedTheme {
  theme: Theme;
  mode: ThemeMode;
}

export interface DiscPosition {
  t: number;
  x: number;
  y: number;
}

/** Duración del periodo de cada Tema, en horas. */
export const PERIOD_HOURS = 12;

/**
 * Resuelve el Tema efectivo a partir del valor guardado y la hora local
 * (Requisitos 4.2 a 4.4). Día: 6 <= hora < 18. Un valor guardado que no sea
 * exactamente 'dia' o 'noche' se trata como automático.
 */
export function resolveTheme(saved: string | null | undefined, hourFloat: number): ResolvedTheme {
  if (saved === 'dia' || saved === 'noche') return { theme: saved, mode: saved };
  const theme: Theme = hourFloat >= 6 && hourFloat < 18 ? 'dia' : 'noche';
  return { theme, mode: 'auto' };
}

/** Siguiente modo del botón de tema: auto → dia → noche → auto (Requisito 4.7). */
export function nextThemeMode(mode: string | null | undefined): ThemeMode {
  if (mode === 'auto') return 'dia';
  if (mode === 'dia') return 'noche';
  return 'auto';
}

/**
 * Posición del disco de luz dentro de un lienzo de `width` x `height`.
 * `t` es la fracción recorrida del periodo del Tema mostrado (12 h):
 * día empieza a las 6 h, noche a las 18 h. Si el Tema mostrado no coincide con
 * el periodo real, se usa el mismo desplazamiento en horas desde el inicio del
 * periodo (Requisito 5.9). Al llegar exactamente al final del periodo el
 * desplazamiento vuelve a 0 (módulo 12).
 */
export function discPosition(
  theme: Theme,
  hourFloat: number,
  width: number = 1440,
  height: number = 720,
): DiscPosition {
  const periodStart = theme === 'dia' ? 6 : 18;
  let elapsed = (hourFloat - periodStart) % 24;
  if (elapsed < 0) elapsed += 24;
  elapsed = elapsed % PERIOD_HOURS;
  const t = Math.min(Math.max(elapsed / PERIOD_HOURS, 0), 1);
  const x = width * (0.12 + 0.76 * t);
  const y = height * (0.5 - 0.34 * Math.sin(Math.PI * t));
  return { t, x, y };
}
