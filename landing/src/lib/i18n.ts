import type { I18nDict } from './types.ts';

const isDict = (v: unknown): v is I18nDict => typeof v === 'object' && v !== null && !Array.isArray(v);

/**
 * Rutas de clave ("a.b.c") de las hojas de un diccionario. Una hoja es un valor que no es
 * un objeto; los subárboles vacíos no aportan rutas (no hay texto que traducir).
 */
export function leafPaths(dict: I18nDict, prefix: string = ''): string[] {
  const out: string[] = [];
  for (const key of Object.keys(dict)) {
    const path = prefix === '' ? key : `${prefix}.${key}`;
    const value = dict[key];
    if (isDict(value)) out.push(...leafPaths(value, path));
    else out.push(path);
  }
  return out;
}

/**
 * Diferencia simétrica de rutas de clave entre `a` y `b`.
 * Cada elemento indica en cuál de los dos falta la clave, p. ej. "a.b (falta en b)".
 * Devuelve una lista vacía si y solo si ambos tienen exactamente las mismas rutas.
 * `labelA` y `labelB` permiten nombrar los archivos (p. ej. "es.json", "en.json").
 */
export function diffKeys(a: I18nDict, b: I18nDict, labelA: string = 'a', labelB: string = 'b'): string[] {
  const pa = new Set(leafPaths(a));
  const pb = new Set(leafPaths(b));
  const out: string[] = [];
  for (const p of pa) if (!pb.has(p)) out.push(`${p} (falta en ${labelB})`);
  for (const p of pb) if (!pa.has(p)) out.push(`${p} (falta en ${labelA})`);
  return out;
}

/** Rutas de clave cuyo valor es una cadena vacía o solo espacios en blanco. */
export function findEmpty(dict: I18nDict, prefix: string = ''): string[] {
  const out: string[] = [];
  for (const key of Object.keys(dict)) {
    const path = prefix === '' ? key : `${prefix}.${key}`;
    const value = dict[key];
    if (isDict(value)) out.push(...findEmpty(value, path));
    else if (typeof value !== 'string' || value.trim() === '') out.push(path);
  }
  return out;
}

/** Lee una ruta "a.b.c" de un diccionario; undefined si no existe o no es una cadena. */
export function getPath(dict: I18nDict, path: string): string | undefined {
  let cur: string | I18nDict | undefined = dict;
  for (const part of path.split('.')) {
    if (!isDict(cur)) return undefined;
    cur = cur[part];
  }
  return typeof cur === 'string' ? cur : undefined;
}

/** Pares [ruta, texto] de todas las hojas de tipo cadena. */
export function entries(dict: I18nDict, prefix: string = ''): Array<[string, string]> {
  const out: Array<[string, string]> = [];
  for (const key of Object.keys(dict)) {
    const path = prefix === '' ? key : `${prefix}.${key}`;
    const value = dict[key];
    if (isDict(value)) out.push(...entries(value, path));
    else if (typeof value === 'string') out.push([path, value]);
  }
  return out;
}
