// Lógica de la frase rotatoria del héroe (R8.8, R8.9): un cambio cada 4 s, como máximo 6 cambios,
// con Pausar y Reanudar. Sin DOM: los temporizadores entran por inyección para probarla con un reloj simulado.

export const INTERVAL_MS = 4000;
export const MAX_CHANGES = 6;

export interface RotationEnv {
  setTimeout(cb: () => void, ms: number): number;
  clearTimeout(id: number): void;
}

export interface RotationOptions {
  /** Número de frases de la lista vigente. */
  count: number;
  /** Se llama tras cada cambio con el índice mostrado y el número de cambios hechos. */
  onChange(index: number, changes: number): void;
  /** Se llama una vez cuando no quedan más cambios. */
  onDone?(): void;
}

export interface RotationState {
  index: number;
  changes: number;
  paused: boolean;
  done: boolean;
}

export interface Rotation {
  readonly state: Readonly<RotationState>;
  start(): void;
  pause(): void;
  resume(): void;
}

export function createRotation(env: RotationEnv, opts: RotationOptions): Rotation {
  const state: RotationState = { index: 0, changes: 0, paused: false, done: false };
  let timer: number | null = null;

  const clear = (): void => {
    if (timer !== null) {
      env.clearTimeout(timer);
      timer = null;
    }
  };

  const finish = (): void => {
    clear();
    if (!state.done) {
      state.done = true;
      opts.onDone?.();
    }
  };

  const schedule = (): void => {
    clear();
    timer = env.setTimeout(tick, INTERVAL_MS);
  };

  function tick(): void {
    timer = null;
    state.changes += 1;
    state.index = state.changes % opts.count;
    opts.onChange(state.index, state.changes);
    if (state.changes >= MAX_CHANGES) finish();
    else schedule();
  }

  return {
    state,
    start() {
      if (state.done || timer !== null) return;
      if (opts.count < 2) {
        finish();
        return;
      }
      schedule();
    },
    pause() {
      if (state.done) return;
      state.paused = true;
      clear();
    },
    resume() {
      if (state.done || !state.paused) return;
      state.paused = false;
      schedule();
    },
  };
}
