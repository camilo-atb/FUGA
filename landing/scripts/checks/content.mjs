// Comprobaciones de contenido y estilo: Palabras_Prohibidas, nombre del producto, signos, emoji,
// degradados, vocabulario y mayúsculas sostenidas.
import { join } from 'node:path';
import { entries } from '../../src/lib/i18n.ts';
import { checkEntries, findForbidden } from '../../src/lib/palabras.ts';
import { verdict, readText, readJson, walk, loadPages, loadDistText } from '../lib/util.mjs';
import { visibleTexts, controlTexts, stripCodeComments } from '../lib/html.mjs';

const LANGS = ['es', 'en'];
const dict = (ctx, lang) => readJson(join(ctx.i18nDir, `${lang}.json`), {}) ?? {};
const clip = (s) => (s.length > 60 ? `${s.slice(0, 57)}...` : s);

/** Textos legibles por idioma: [{ lang, where, text }] de los diccionarios, los alt de medios y las páginas. */
function collectTexts(ctx) {
  const out = [];
  for (const lang of LANGS) {
    for (const [path, text] of entries(dict(ctx, lang))) out.push({ lang, where: `src/i18n/${lang}.json: clave ${path}`, text, source: 'dict' });
  }
  const slots = readJson(join(ctx.dataDir, 'media.json'), []) ?? [];
  for (const s of Array.isArray(slots) ? slots : []) {
    for (const lang of LANGS) {
      if (typeof s.alt?.[lang] === 'string') out.push({ lang, where: `src/data/media.json: ranura ${s.id}, alt.${lang}`, text: s.alt[lang], source: 'media' });
    }
  }
  for (const page of loadPages(ctx)) {
    const lang = LANGS.includes(page.lang) ? page.lang : null;
    if (!lang) continue;
    for (const text of visibleTexts(page.html)) out.push({ lang, where: `dist/${page.rel}: "${clip(text)}"`, text, source: 'page' });
  }
  return out;
}

// --- 7: Palabras_Prohibidas -------------------------------------------------------------------
export function checkForbiddenWords(ctx) {
  const id = 'palabras-prohibidas';
  const name = 'Palabras_Prohibidas con excepción de la Lista_Negaciones (R17.3 a R17.7)';
  const negs = readJson(join(ctx.dataDir, 'negations.json'), []) ?? [];
  const problems = [];
  for (const lang of LANGS) {
    problems.push(...checkEntries(entries(dict(ctx, lang)), lang, negs, `src/i18n/${lang}.json`));
  }
  for (const t of collectTexts(ctx)) {
    if (t.source === 'dict') continue; // ya revisados con la clave exacta
    for (const o of findForbidden(t.text, t.lang, negs)) problems.push(`${t.where}: palabra prohibida "${o.word}"`);
  }
  return verdict(id, name, problems, [`${negs.length} frases en la Lista_Negaciones`]);
}

// --- 8: FUGA en mayúsculas --------------------------------------------------------------------
export function checkProductName(ctx) {
  const id = 'nombre-fuga';
  const name = '"FUGA" siempre en mayúsculas como nombre de producto (R17.9)';
  const problems = [];
  for (const t of collectTexts(ctx)) {
    for (const m of t.text.matchAll(/(?<![\w.-])fuga(?![\w-])/gi)) {
      if (m[0] !== 'FUGA') problems.push(`${t.where}: "${m[0]}" debe escribirse FUGA`);
    }
  }
  return verdict(id, name, problems);
}

// --- 9: signos, emoji y flechas ----------------------------------------------------------------
const EMOJI = /[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{FE0F}\u{200D}]/u;

export function checkPunctuationAndEmoji(ctx) {
  const id = 'signos-emoji';
  const name = 'Sin "!", "¡", emoji ni flechas en botones y enlaces (R17.11)';
  const problems = [];
  for (const lang of LANGS) {
    for (const [path, text] of entries(dict(ctx, lang))) {
      const where = `src/i18n/${lang}.json: clave ${path}`;
      if (/[!¡]/.test(text)) problems.push(`${where}: contiene "!" o "¡"`);
      if (EMOJI.test(text)) problems.push(`${where}: contiene un emoji`);
      if (text.includes('\u2192')) problems.push(`${where}: contiene una flecha`);
    }
  }
  for (const page of loadPages(ctx)) {
    for (const text of visibleTexts(page.html)) {
      if (EMOJI.test(text)) problems.push(`dist/${page.rel}: "${clip(text)}" contiene un emoji`);
    }
    for (const c of controlTexts(page.html)) {
      if (c.text.includes('\u2192') || c.text.includes('->')) problems.push(`dist/${page.rel}: ${c.kind === 'a' ? 'enlace' : 'botón'} "${clip(c.text)}" contiene una flecha`);
    }
  }
  return verdict(id, name, problems);
}

// --- 19: degradados y backdrop-filter ----------------------------------------------------------
const CSS_GRADIENT = /(?:repeating-)?(?:linear|radial|conic)-gradient\s*\(|backdrop-filter\s*:/gi;
const SVG_GRADIENT = /<(?:linear|radial)Gradient\b/gi;
const count = (re, s) => [...s.matchAll(re)].length;

export function checkGradients(ctx) {
  const id = 'degradados';
  const name = 'Degradados y backdrop-filter solo dentro de ClaroScene (R17.15)';
  const problems = [];
  let allowedCss = 0;
  for (const f of walk(ctx.srcDir).filter((p) => /\.(astro|css|ts|mjs|js)$/.test(p))) {
    const code = stripCodeComments(readText(join(ctx.srcDir, f)));
    const n = count(CSS_GRADIENT, code) + count(SVG_GRADIENT, code);
    if (f === 'components/ClaroScene.astro') {
      allowedCss = count(CSS_GRADIENT, code);
    } else if (n > 0) {
      problems.push(`src/${f}: contiene ${n} degradado(s) o backdrop-filter fuera de ClaroScene`);
    }
  }
  for (const page of loadPages(ctx)) {
    const withoutScene = page.html.replace(/<svg\b[^>]*class="claro-scene"[\s\S]*?<\/svg>/g, ' ');
    const n = count(SVG_GRADIENT, withoutScene) + count(CSS_GRADIENT, stripCodeComments(withoutScene));
    if (n > 0) problems.push(`dist/${page.rel}: ${n} degradado(s) o backdrop-filter fuera del svg del Claro`);
  }
  for (const css of loadDistText(ctx, '.css')) {
    const n = count(CSS_GRADIENT, stripCodeComments(css.text));
    if (n > allowedCss) problems.push(`dist/${css.rel}: ${n} degradado(s) o backdrop-filter, más de los de ClaroScene (${allowedCss})`);
  }
  return verdict(id, name, problems);
}

// --- Vocabulario ----------------------------------------------------------------------------------
const VOCAB = {
  es: [/\bvisitas?\b/i],
  en: [/\bvisits?\b/i, /\bsessions?\b/i],
};
export function checkVocabulary(ctx) {
  const id = 'vocabulario';
  const name = 'Vocabulario oficial: Llegada/Arrival y Rato/Stay, nunca Visita/Visit ni Session (R17.2)';
  const problems = [];
  for (const t of collectTexts(ctx)) {
    for (const re of VOCAB[t.lang]) {
      const m = re.exec(t.text);
      if (m) problems.push(`${t.where}: usa "${m[0]}" (vocabulario no permitido)`);
    }
  }
  return verdict(id, name, problems);
}

// --- Mayúsculas sostenidas -------------------------------------------------------------------------
export function checkUppercase(ctx) {
  const id = 'mayusculas';
  const name = 'Sin text-transform: uppercase (R17.12)';
  const re = /text-transform\s*:\s*uppercase/i;
  const problems = [];
  for (const f of walk(ctx.srcDir).filter((p) => /\.(astro|css)$/.test(p))) {
    if (re.test(stripCodeComments(readText(join(ctx.srcDir, f))))) problems.push(`src/${f}: usa text-transform: uppercase`);
  }
  for (const css of loadDistText(ctx, '.css')) {
    if (re.test(stripCodeComments(css.text))) problems.push(`dist/${css.rel}: usa text-transform: uppercase`);
  }
  return verdict(id, name, problems);
}

export const run = (ctx) => [
  checkForbiddenWords(ctx),
  checkProductName(ctx),
  checkPunctuationAndEmoji(ctx),
  checkGradients(ctx),
  checkVocabulary(ctx),
  checkUppercase(ctx),
];
