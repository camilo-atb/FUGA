// Utilidades mínimas para leer el HTML generado por Astro (sin dependencias de terceros).

export const stripComments = (html) => html.replace(/<!--[\s\S]*?-->/g, '');

/** Atributos de una etiqueta de apertura: { nombre: valor } (sin valor => ''). */
export function attrsOf(tag) {
  const out = {};
  const body = tag.replace(/^<\s*[\w:-]+/, '').replace(/\/?>$/, '');
  for (const m of body.matchAll(/([^\s=/"'<>]+)(?:\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'>]+)))?/g)) {
    out[m[1].toLowerCase()] = m[2] ?? m[3] ?? m[4] ?? '';
  }
  return out;
}

/** Etiquetas de apertura de un nombre dado: [{ tag, attrs }]. */
export function tagsOf(html, name) {
  const re = new RegExp(`<${name}\\b[^>]*>`, 'gi');
  return [...stripComments(html).matchAll(re)].map((m) => ({ tag: m[0], attrs: attrsOf(m[0]) }));
}

/** Elementos <script>: [{ attrs, body }]. */
export function scriptsOf(html) {
  return [...stripComments(html).matchAll(/<script\b([^>]*)>([\s\S]*?)<\/script>/gi)].map((m) => ({
    attrs: attrsOf(`<script ${m[1]}>`),
    body: m[2],
  }));
}

/** Contenido de los <style> en línea. */
export const styleBlocksOf = (html) =>
  [...stripComments(html).matchAll(/<style\b[^>]*>([\s\S]*?)<\/style>/gi)].map((m) => m[1]);

export const decode = (s) =>
  s
    .replace(/&nbsp;/g, ' ')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;/g, "'")
    .replace(/&#x([0-9a-f]+);/gi, (_, h) => String.fromCodePoint(parseInt(h, 16)))
    .replace(/&#(\d+);/g, (_, d) => String.fromCodePoint(Number(d)))
    .replace(/&amp;/g, '&');

/**
 * Textos visibles o legibles por una persona: contenido de texto, valores de alt, aria-label, title
 * y la descripción meta. Descarta scripts, estilos, comentarios y el marcado de las etiquetas.
 */
export function visibleTexts(html) {
  let h = stripComments(html)
    .replace(/<script\b[\s\S]*?<\/script>/gi, ' ')
    .replace(/<style\b[\s\S]*?<\/style>/gi, ' ')
    .replace(/<!DOCTYPE[^>]*>/gi, ' ');
  const out = [];
  for (const m of h.matchAll(/<[a-z][^>]*>/gi)) {
    const a = attrsOf(m[0]);
    for (const k of ['alt', 'aria-label', 'title']) if (a[k]) out.push(decode(a[k]));
    if (/^<meta\b/i.test(m[0]) && a.name === 'description' && a.content) out.push(decode(a.content));
  }
  for (const piece of h.replace(/<[^>]*>/g, '\n').split('\n')) {
    const t = decode(piece).replace(/\s+/g, ' ').trim();
    if (t !== '') out.push(t);
  }
  return out;
}

/** Texto de los elementos <a> y <button>: [{ kind, text }]. */
export function controlTexts(html) {
  const out = [];
  for (const m of stripComments(html).matchAll(/<(a|button)\b[^>]*>([\s\S]*?)<\/\1>/gi)) {
    const text = decode(m[2].replace(/<[^>]*>/g, ' ')).replace(/\s+/g, ' ').trim();
    out.push({ kind: m[1].toLowerCase(), text });
  }
  return out;
}

/** Quita comentarios de CSS y de Astro/HTML antes de buscar patrones en código. */
export const stripCodeComments = (s) => s.replace(/\/\*[\s\S]*?\*\//g, ' ').replace(/<!--[\s\S]*?-->/g, ' ');
