// PRNG sembrado (mulberry32) para las pruebas basadas en propiedades.
// Sin dependencias. Un fallo debe imprimir la semilla y la iteración con `describeFailure`.

export const DEFAULT_SEED = 0xf06a2026;

export function createRng(seed = DEFAULT_SEED) {
  let a = seed >>> 0;
  const next = () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
  return {
    seed,
    /** Flotante en [0, 1). */
    next,
    /** Entero en [min, max] (ambos inclusivos). */
    int(min, max) {
      return min + Math.floor(next() * (max - min + 1));
    },
    /** Flotante en [min, max). */
    float(min, max) {
      return min + next() * (max - min);
    },
    /** Elemento al azar de un arreglo no vacío. */
    pick(arr) {
      return arr[Math.floor(next() * arr.length)];
    },
    /** Cadena de 0..maxLen caracteres (puntos de código) tomados de `alphabet`. */
    string(alphabet, maxLen) {
      const chars = Array.from(alphabet);
      const len = Math.floor(next() * (maxLen + 1));
      let out = '';
      for (let i = 0; i < len; i++) out += chars[Math.floor(next() * chars.length)];
      return out;
    },
    bool() {
      return next() < 0.5;
    },
  };
}

/**
 * Ejecuta `fn(rng, i)` `iterations` veces con una semilla fija.
 * Si lanza, relanza el error con la semilla y la iteración para poder reproducirlo.
 */
export function forAll(iterations, fn, seed = DEFAULT_SEED) {
  const rng = createRng(seed);
  for (let i = 0; i < iterations; i++) {
    try {
      fn(rng, i);
    } catch (err) {
      const e = err instanceof Error ? err : new Error(String(err));
      e.message = `${describeFailure(seed, i)}\n${e.message}`;
      throw e;
    }
  }
}

export function describeFailure(seed, iteration) {
  return `[semilla=${seed} (0x${(seed >>> 0).toString(16)}), iteración=${iteration}]`;
}
