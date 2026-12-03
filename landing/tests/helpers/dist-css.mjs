import { readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

/** CSS compilado de dist/ sin los atributos de alcance de Astro (`[data-astro-cid-…]`). */
export function distCss() {
  const dir = fileURLToPath(new URL('../../dist/_astro', import.meta.url));
  return readdirSync(dir)
    .filter((f) => f.endsWith('.css'))
    .map((f) => readFileSync(`${dir}/${f}`, 'utf8'))
    .join('\n')
    .replace(/\[data-astro-cid-[a-z0-9]+\]/g, '');
}

/** Cuerpo de todas las reglas cuyo selector contiene `sel` (CSS minificado, sin anidar). */
export function ruleBodies(css, sel) {
  const esc = sel.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  return [...css.matchAll(new RegExp(`${esc}[^{}]*\\{([^}]*)\\}`, 'g'))].map((m) => m[1]);
}
