// Controlador del disco de luz del Claro. Recibe el entorno por inyección (sin tocar `window`
// ni `document`), de modo que las pruebas lo ejecutan con un DOM simulado mínimo.
// Solo escribe propiedades CSS con `setProperty` (nunca atributos `style`, Requisito 16.14).
// D-L8: la posición se calcula en la caja del héroe (`heroDiscPosition`) y se escribe en
// unidades del viewBox (1440 x 720).

import { type Theme } from './theme.ts';
import { heroDiscPosition, type HeroLayout } from './hero.ts';

export const TRANSITION_MS = 600;

// Respiración del resplandor (mejora progresiva, D-L9 "Pulido visual"): un latido muy lento y de
// amplitud mínima que insinúa que la detección/el tiempo están presentes, sin parecer decoración.
// Ciclo de 10 s; la opacidad del resplandor oscila ±6 % y su escala ±2 %. Se anula por completo con
// movimiento reducido y se detiene mientras la pestaña no es visible (document.hidden).
export const BREATHE_MS = 10000;
const BREATHE_OPACITY_AMP = 0.06;
const BREATHE_SCALE_AMP = 0.02;

// Paralaje muy suave de las crestas del héroe (mejora progresiva por JS, D-L9 "Pulido visual").
// Un único listener de scroll pasivo coalescido en rAF mueve las crestas como máximo 24 px en total
// a lo largo del recorrido del héroe. Se anula por completo con movimiento reducido (crestas quietas).
export const PARALLAX_MAX_PX = 24;

/** Desplazamiento de paralaje (px, 0..PARALLAX_MAX_PX) para un progreso 0..1 del héroe. Expuesto para pruebas. */
export function parallaxOffset(progress: number): number {
  const p = Math.min(Math.max(progress, 0), 1);
  return p * PARALLAX_MAX_PX;
}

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
  /** true si la pestaña no es visible (document.hidden); la respiración se pausa. (Opcional.) */
  hidden?(): boolean;
  /** Registra `cb` para cuando cambie la visibilidad de la pestaña. (Opcional.) */
  onVisibility?(cb: () => void): void;
  /** Progreso de scroll del héroe (0 arriba del todo, 1 cuando el héroe ya salió). (Opcional.) */
  scrollProgress?(): number;
  /** Registra `cb` como listener de scroll pasivo coalescido en rAF. (Opcional.) */
  onScroll?(cb: () => void): void;
}

/** Factores de respiración (opacidad y escala) en la fase `phase` (0..1 del ciclo). Expuesto para pruebas. */
export function breatheFactors(phase: number): { opacity: number; scale: number } {
  const s = Math.sin(phase * Math.PI * 2);
  return { opacity: 1 + BREATHE_OPACITY_AMP * s, scale: 1 + BREATHE_SCALE_AMP * s };
}

export interface DiscController {
  /** Posición actualmente aplicada, en unidades del viewBox. */
  readonly current: { x: number; y: number } | null;
  /** true mientras el resplandor está respirando (hay un fotograma en curso). */
  readonly breathing: boolean;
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

  // --- Respiración del resplandor (rAF, sin @keyframes) ---
  let breatheFrame: number | null = null;
  const applyBreathe = (opacity: number, scale: number) => {
    env.target.style.setProperty('--resp-vivo', opacity.toFixed(3));
    env.target.style.setProperty('--resp-escala', scale.toFixed(4));
  };
  const stopBreathe = () => {
    if (breatheFrame !== null) {
      env.cancelRaf(breatheFrame);
      breatheFrame = null;
    }
  };
  const canBreathe = () => !env.reducedMotion() && !(env.hidden?.() ?? false);
  const runBreathe = () => {
    try {
      stopBreathe();
      if (!canBreathe()) {
        applyBreathe(1, 1);
        return;
      }
      const start = env.clock();
      const tick = (now: number) => {
        const phase = (((now - start) % BREATHE_MS) + BREATHE_MS) % BREATHE_MS / BREATHE_MS;
        const f = breatheFactors(phase);
        applyBreathe(f.opacity, f.scale);
        breatheFrame = env.raf(tick);
      };
      breatheFrame = env.raf(tick);
    } catch {
      // Ante cualquier fallo el resplandor queda en reposo (factores neutros).
    }
  };

  // --- Paralaje de las crestas (scroll pasivo coalescido en rAF) ---
  let parallaxScheduled = false;
  const applyParallax = () => {
    parallaxScheduled = false;
    try {
      if (env.reducedMotion() || env.scrollProgress === undefined) {
        env.target.style.setProperty('--parallax', '0px');
        return;
      }
      env.target.style.setProperty('--parallax', `${parallaxOffset(env.scrollProgress()).toFixed(1)}px`);
    } catch {
      // Ante cualquier fallo las crestas quedan quietas.
    }
  };
  const scheduleParallax = () => {
    if (parallaxScheduled) return;
    parallaxScheduled = true;
    env.raf(() => applyParallax());
  };

  go(false);
  env.onThemeChange(update);
  env.onResize(snap);
  // La respiración y el paralaje son puramente decorativos: si algo falla, el disco sigue
  // posicionado por hora y las crestas quietas. Todo el arranque va en un try/catch.
  try {
    applyBreathe(1, 1);
    runBreathe();
    env.onVisibility?.(runBreathe);
    // Paralaje: quieto por defecto; el listener de scroll lo actualiza (nunca con movimiento reducido).
    if (env.onScroll && env.scrollProgress && !env.reducedMotion()) {
      applyParallax();
      env.onScroll(scheduleParallax);
    } else {
      env.target.style.setProperty('--parallax', '0px');
    }
  } catch {
    // Mejora progresiva: sin respiración ni paralaje, el disco posicionado por hora basta.
  }
  return {
    get current() {
      return current;
    },
    get breathing() {
      return breatheFrame !== null;
    },
    update,
    snap,
  };
}
