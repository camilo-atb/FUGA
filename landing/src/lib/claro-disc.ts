// Controlador del disco de luz del Claro. Recibe el entorno por inyección (sin tocar `window`
// ni `document`), de modo que las pruebas lo ejecutan con un DOM simulado mínimo.
// Solo escribe propiedades CSS con `setProperty` (nunca atributos `style`, Requisito 16.14).
// D-L8: la posición se calcula en la caja del héroe (`heroDiscPosition`) y se escribe en
// unidades del viewBox (1440 x 720).

import { type Theme } from './theme.ts';
import { heroDiscPosition, type HeroLayout } from './hero.ts';

export const TRANSITION_MS = 600;

export interface DiscEnv {
  /** Elemento raíz (html): se leen `data-tema` y `data-hora`. */
  root: { getAttribute(name: string): string | null };
  /** Elemento sobre el que se asignan --disc-x y --disc-y. */
  target: { style: { setProperty(name: string, value: string): void } };
  /** Hora local fraccionaria (0 a 24), usada si `data-hora` no es válido. */
  hourNow(): number;
  reducedMotion(): boolean;
  raf(cb: (timestamp: number) => void): number;
  cancelRaf(id: number): void;
  /** Reloj monotónico en ms (performance.now). */
  clock(): number;
  /** Registra `cb` para que se llame cuando cambie `data-tema` de la raíz. */
  onThemeChange(cb: () => void): void;
  /** Tamaño en píxeles de la caja del héroe. */
  box(): { vw: number; vh: number };
  /** Disposición vigente (matchMedia de 768 px). */
  layout(): HeroLayout;
  /** Registra `cb` para cuando cambie el tamaño del héroe o la disposición. */
  onResize(cb: () => void): void;
}

export interface DiscController {
  /** Posición actualmente aplicada, en unidades del viewBox. */
  readonly current: { x: number; y: number } | null;
  /** Recalcula el objetivo y se mueve hacia él (con transición si procede). */
  update(): void;
  /** Recalcula el objetivo y salta a él sin transición (redimensionado). */
  snap(): void;
}

/** Curva de suavizado (ease-in-out cuadrática) para igualar la sensación de `ease` de 600 ms. */
export function easeInOut(p: number): number {
  const c = Math.min(Math.max(p, 0), 1);
  return c < 0.5 ? 2 * c * c : 1 - Math.pow(-2 * c + 2, 2) / 2;
}

function readTheme(root: DiscEnv['root']): Theme {
  return root.getAttribute('data-tema') === 'noche' ? 'noche' : 'dia';
}

function readHour(env: DiscEnv): number {
  const raw = env.root.getAttribute('data-hora');
  const parsed = raw === null ? Number.NaN : Number.parseFloat(raw);
  return Number.isFinite(parsed) && parsed >= 0 && parsed < 24 ? parsed : env.hourNow();
}

export function mountDisc(env: DiscEnv): DiscController {
  let current: { x: number; y: number } | null = null;
  let frame: number | null = null;

  const apply = (x: number, y: number) => {
    current = { x, y };
    env.target.style.setProperty('--disc-x', `${x.toFixed(1)}px`);
    env.target.style.setProperty('--disc-y', `${y.toFixed(1)}px`);
  };

  const stop = () => {
    if (frame !== null) {
      env.cancelRaf(frame);
      frame = null;
    }
  };

  const target = (): { x: number; y: number } | null => {
    const { vw, vh } = env.box();
    // Sin caja medida (héroe sin maquetar) se conservan los valores por defecto del CSS.
    if (!(vw > 0) || !(vh > 0)) return null;
    return heroDiscPosition(readTheme(env.root), readHour(env), vw, vh, env.layout()).vb;
  };

  const go = (animate: boolean) => {
    try {
      const dest = target();
      if (dest === null) return;
      stop();
      if (!animate || current === null || env.reducedMotion()) {
        apply(dest.x, dest.y);
        return;
      }
      const from = current;
      const start = env.clock();
      const step = (now: number) => {
        const p = Math.min((now - start) / TRANSITION_MS, 1);
        if (p >= 1) {
          frame = null;
          apply(dest.x, dest.y);
          return;
        }
        const e = easeInOut(p);
        apply(from.x + (dest.x - from.x) * e, from.y + (dest.y - from.y) * e);
        frame = env.raf(step);
      };
      frame = env.raf(step);
    } catch {
      // Si algo falla se conservan los valores por defecto, Requisito 5.10.
    }
  };

  const update = () => go(true);
  const snap = () => go(false);

  go(false);
  env.onThemeChange(update);
  env.onResize(snap);
  return {
    get current() {
      return current;
    },
    update,
    snap,
  };
}
