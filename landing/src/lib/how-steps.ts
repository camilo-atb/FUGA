// Módulo de cliente de la narrativa "Cómo funciona" (D-L9). Fábrica con dependencias inyectadas: no toca
// `window` ni `document`, de modo que las pruebas lo ejecutan con objetos simulados.
// Solo escribe atributos `data-` y `aria-current` (a través de `setActive`, `settleRing` y `markAlive`);
// nunca estilos, y no intercepta el desplazamiento: el IntersectionObserver es solo el disparador.

import { activeStep, ringTrigger, RING_STEP, type Box } from './steps.ts';

export interface HowDeps {
  /** Registra `cb` como disparador (IntersectionObserver y resize pasivo). Devuelve false si no hay soporte. */
  observe(cb: () => void): boolean;
  /** Cajas de los pasos en coordenadas de viewport (getBoundingClientRect). */
  getBoxes(): Box[];
  /** Línea de referencia del viewport (la mitad de su alto). */
  getCenter(): number;
  /** Mueve `data-activo` y `aria-current` al paso y a la capa del número dado. */
  setActive(step: number): void;
  /** Escribe `data-viva` en `.narrativa`. */
  markAlive(): void;
  /** Escribe `data-anillo="asentado"` en `.narrativa`. */
  settleRing(): void;
}

export interface HowController {
  readonly active: number;
  readonly ringPlayed: boolean;
  refresh(): void;
}

/**
 * Monta la narrativa. Sin disparador disponible no se escribe `data-viva`: la página queda en el apilado estático.
 * Devuelve null si no se montó.
 */
export function mountHowSteps(deps: HowDeps): HowController | null {
  let active = 1;
  let ringPlayed = false;
  let settled = false;

  const settle = () => {
    if (settled) return;
    settled = true;
    deps.settleRing();
  };

  const refresh = () => {
    try {
      const next = activeStep(deps.getBoxes(), deps.getCenter(), active);
      if (next !== active) {
        active = next;
        deps.setActive(next);
      }
      const r = ringTrigger(ringPlayed, active);
      ringPlayed = r.played;
      // Si se salta de largo el paso 3 (carga a mitad de página), el aro de la copia en línea no puede quedar oculto.
      if (r.play || active > RING_STEP) settle();
    } catch {
      // Ante cualquier fallo se conserva el estado vigente.
    }
  };

  try {
    if (!deps.observe(refresh)) return null;
    deps.markAlive();
    deps.setActive(active);
    refresh();
  } catch {
    return null;
  }

  return {
    get active() {
      return active;
    },
    get ringPlayed() {
      return ringPlayed;
    },
    refresh,
  };
}
