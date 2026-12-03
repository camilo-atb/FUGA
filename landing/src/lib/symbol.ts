// Comparación del símbolo C aprobado (branding/) con sus copias en la Landing.
// Funciones puras: reciben el texto de los SVG, no leen archivos.

export type SymbolComparison = 'idéntico' | 'diferente';

/** Quita el BOM y unifica saltos de línea; no toca nada más (un byte de diferencia cuenta). */
function canon(svg: string): string {
  return svg.replace(/^\uFEFF/, '').replace(/\r\n/g, '\n').replace(/\n+$/, '');
}

/**
 * Comparación estricta: "idéntico" si y solo si el contenido es igual
 * (salvo BOM, saltos de línea CRLF y saltos finales). Es reflexiva y
 * cualquier divergencia de un carácter da "diferente".
 */
export function compareSymbol(a: string, b: string): SymbolComparison {
  return canon(a) === canon(b) ? 'idéntico' : 'diferente';
}

export interface SymbolPath {
  d: string;
  fill: string;
}

/** Extrae, en orden, la geometría (`d`) y la tinta (`fill`) de cada `<path>`. */
export function extractPaths(svg: string): SymbolPath[] {
  const out: SymbolPath[] = [];
  for (const m of svg.matchAll(/<path\b([^>]*?)\/?>/g)) {
    const attrs = m[1] ?? '';
    const d = /\bd="([^"]*)"/.exec(attrs)?.[1] ?? '';
    const fill = /\bfill="([^"]*)"/.exec(attrs)?.[1] ?? '';
    out.push({ d, fill });
  }
  return out;
}

export interface GeometryResult {
  identical: boolean;
  differences: string[];
}

/**
 * Compara la geometría y las tintas de `candidate` contra `reference`.
 * `inkMap` traduce tintas del candidato a las del origen (p. ej. la variante
 * monocroma de día usa `var(--primario)` en lugar de `#8ED1AA`, Requisito 6.1).
 * No se admite ninguna otra diferencia.
 */
export function compareGeometry(
  reference: string,
  candidate: string,
  inkMap: Record<string, string> = {},
): GeometryResult {
  const ref = extractPaths(reference);
  const cand = extractPaths(candidate);
  const differences: string[] = [];
  if (ref.length !== cand.length) {
    differences.push(`número de rutas: origen ${ref.length}, copia ${cand.length}`);
  }
  const n = Math.min(ref.length, cand.length);
  for (let i = 0; i < n; i++) {
    const r = ref[i]!;
    const c = cand[i]!;
    if (r.d !== c.d) differences.push(`ruta ${i + 1}: la geometría (d) difiere`);
    const mapped = inkMap[c.fill] ?? c.fill;
    if (mapped.toLowerCase() !== r.fill.toLowerCase()) {
      differences.push(`ruta ${i + 1}: la tinta difiere (origen ${r.fill}, copia ${c.fill})`);
    }
  }
  return { identical: differences.length === 0, differences };
}
