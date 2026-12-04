// Lectura mínima de CSS compilado (minificado por Astro) para el Verificador. Sin dependencias.
// El minificador reescribe `(min-width: 960px)` como `(width>=960px)` y `300ms` como `.3s`: se aceptan ambas formas.

/** Reglas del CSS con su contexto de @media: [{ selector, body, media: ['@media (…)', …] }]. Quita comentarios y `[data-astro-cid-…]`. */
export function parseRules(css) {
  const src = css.replace(/\/\*[\s\S]*?\*\//g, '').replace(/\[data-astro-cid-[a-z0-9]+\]/g, '');
  const out = [];
  const walk = (s, media) => {
    let i = 0;
    while (i < s.length) {
      const open = s.indexOf('{', i);
      if (open < 0) break;
      const head = s.slice(i, open).trim();
      let depth = 1;
      let j = open + 1;
      while (j < s.length && depth > 0) {
        if (s[j] === '{') depth++;
        else if (s[j] === '}') depth--;
        j++;
      }
      const inner = s.slice(open + 1, j - 1);
      if (/^@(media|supports|layer)\b/i.test(head)) walk(inner, [...media, head]);
      else out.push({ selector: head, body: inner, media });
      i = j;
    }
  };
  walk(src, []);
  return out;
}

/** Declaraciones de un cuerpo de regla: [{ prop, value }] (sin `!important` en el valor). */
export function declarations(body) {
  return body
    .split(';')
    .map((d) => {
      const k = d.indexOf(':');
      return k < 0 ? null : { prop: d.slice(0, k).trim().toLowerCase(), value: d.slice(k + 1).replace(/!\s*important/i, '').trim() };
    })
    .filter((d) => d && d.prop !== '');
}

/** Duraciones (ms) de un valor con tiempos (`300ms`, `.3s`), en orden de aparición. */
export function durationsMs(value) {
  const out = [];
  for (const m of value.replace(/cubic-bezier\([^)]*\)|steps\([^)]*\)/g, '').matchAll(/(?<![\w.#-])(\d*\.?\d+)(ms|s)\b/g)) {
    out.push(Math.round(Number(m[1]) * (m[2] === 's' ? 1000 : 1)));
  }
  return out;
}

/** Parte un valor por comas que no estén dentro de paréntesis. */
export function splitTopLevel(value) {
  const parts = [];
  let depth = 0;
  let cur = '';
  for (const ch of value) {
    if (ch === '(') depth++;
    if (ch === ')') depth--;
    if (ch === ',' && depth === 0) {
      parts.push(cur);
      cur = '';
    } else cur += ch;
  }
  parts.push(cur);
  return parts;
}

/**
 * Duraciones de transición de una declaración, IGNORANDO el retardo: en `transition` solo cuenta el primer
 * tiempo de cada elemento (el segundo es el retardo); `transition-delay` no aporta duraciones.
 */
export function transitionMs(prop, value) {
  if (prop === 'transition-delay') return [];
  if (prop === 'transition-duration') return durationsMs(value);
  if (prop !== 'transition') return [];
  return splitTopLevel(value)
    .map((item) => durationsMs(item)[0])
    .filter((ms) => ms !== undefined);
}

/** Clases (sin punto) y etiqueta del sujeto (último compuesto) de cada selector de una lista: [{ classes:Set, tag }]. */
export function subjects(selector) {
  return splitTopLevel(selector).map((sel) => {
    const compound = sel.trim().split(/\s*[>+~]\s*|\s+(?![^[]*\])/).filter(Boolean).pop() ?? '';
    return {
      classes: new Set([...compound.matchAll(/\.([\w-]+)/g)].map((m) => m[1])),
      tag: /^[a-z][\w-]*/i.exec(compound)?.[0]?.toLowerCase() ?? '',
    };
  });
}

/** ¿La condición de @media equivale a (min-width: 960px)? */
export const isDesktopMedia = (m) => /\(\s*(min-width\s*:\s*960px|width\s*>=\s*960px)\s*\)/i.test(m);
