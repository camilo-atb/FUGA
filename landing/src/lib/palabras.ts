import type { NegationEntry } from './types.ts';

export type Lang = 'es' | 'en';

/**
 * Palabras_Prohibidas (Requisito 17.4), ya sin tildes y en minúsculas.
 * La coincidencia es por palabra completa y solo con las formas listadas:
 * "bloqueador" no coincide con "bloquear" (comportamiento fijado a propósito).
 * "punto"/"point" en singular quedan permitidos (sentido no lúdico, criterio 17.5);
 * "puntos"/"points" están prohibidos como puntuación.
 */
export const FORBIDDEN: Record<Lang, string[]> = {
  es: [
    'bloquear', 'bloquea', 'bloquean', 'bloquees', 'bloquearse', 'bloqueamos', 'bloqueo', 'bloqueos',
    'bloqueado', 'bloqueada', 'bloqueados', 'bloqueadas', 'bloqueando',
    'restringir', 'restringe', 'restringen', 'restringido', 'restriccion', 'restricciones',
    'limite', 'limites', 'limitar', 'limita', 'limitan', 'limitado', 'limitada', 'limitados', 'limitadas',
    'tiempo de pantalla',
    'racha', 'rachas',
    'logro', 'logros',
    'puntos',
    'adiccion', 'adicciones',
    'debes', 'tienes que',
    'castigo', 'castigos', 'castigar',
    'fallaste',
  ],
  en: [
    'block', 'blocks', 'blocked', 'blocking',
    'restrict', 'restricts', 'restricted', 'restriction', 'restrictions',
    'limit', 'limits', 'limited', 'limiting',
    'screen time',
    'streak', 'streaks',
    'achievement', 'achievements',
    'points',
    'addiction',
    'must', 'have to',
    'punishment',
    'failed',
  ],
};

/**
 * Excepciones fijas del Requisito 17.5: el nombre de ajuste del producto.
 * (Las frases negadoras viven en negations.json.)
 */
export const ALLOWED_PHRASES: Record<Lang, string[]> = {
  es: ['límites diarios'],
  en: ['daily limits'],
};

/** Minúsculas y NFD sin marcas diacríticas, para comparar sin distinguir mayúsculas ni tildes. */
export function normalizeText(s: string): string {
  return s.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
}

export interface Occurrence {
  word: string;
  /** Posición aproximada (en el texto normalizado). */
  index: number;
}

export interface FindOptions {
  /** Si se indica, solo valen las entradas de la Lista_Negaciones con esta clave (o sin clave). */
  key?: string;
}

function escapeRegex(s: string): string {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

const regexCache = new Map<Lang, RegExp>();
function forbiddenRegex(lang: Lang): RegExp {
  let re = regexCache.get(lang);
  if (!re) {
    const alts = [...FORBIDDEN[lang]]
      .sort((a, b) => b.length - a.length)
      .map((w) => escapeRegex(w).replace(/ /g, '\\s+'));
    re = new RegExp(`(?<![\\p{L}\\p{N}])(?:${alts.join('|')})(?![\\p{L}\\p{N}])`, 'gu');
    regexCache.set(lang, re);
  }
  return new RegExp(re.source, re.flags);
}

function mask(text: string, phrase: string): string {
  const p = normalizeText(phrase);
  if (p === '') return text;
  return text.split(p).join(' '.repeat(p.length));
}

/**
 * Busca Palabras_Prohibidas en `text`. Las frases exactas de la Lista_Negaciones para ese idioma
 * y las excepciones del criterio 17.5 se descuentan antes de buscar.
 */
export function findForbidden(
  text: string,
  lang: Lang,
  negations: readonly NegationEntry[] = [],
  options: FindOptions = {},
): Occurrence[] {
  let n = normalizeText(text);
  for (const phrase of ALLOWED_PHRASES[lang]) n = mask(n, phrase);
  for (const entry of negations) {
    if (entry.lang !== lang) continue;
    if (options.key !== undefined && entry.key !== '' && entry.key !== options.key) continue;
    n = mask(n, entry.phrase);
  }
  const out: Occurrence[] = [];
  const re = forbiddenRegex(lang);
  for (const m of n.matchAll(re)) out.push({ word: m[0].replace(/\s+/g, ' '), index: m.index ?? 0 });
  return out;
}

/** Mensaje de fallo con archivo, clave o línea y la palabra encontrada (Requisito 17.7). */
export function formatOccurrence(file: string, where: string, word: string): string {
  return `${file}: ${where}: palabra prohibida "${word}"`;
}

/** Revisa un diccionario i18n (pares [ruta, texto]) y devuelve los mensajes de fallo. */
export function checkEntries(
  list: ReadonlyArray<readonly [string, string]>,
  lang: Lang,
  negations: readonly NegationEntry[],
  file: string,
): string[] {
  const out: string[] = [];
  for (const [path, text] of list) {
    for (const o of findForbidden(text, lang, negations, { key: path })) {
      out.push(formatOccurrence(file, `clave ${path}`, o.word));
    }
  }
  return out;
}

/** Revisa un archivo de texto línea por línea (componentes) y devuelve los mensajes de fallo. */
export function checkLines(
  content: string,
  lang: Lang,
  negations: readonly NegationEntry[],
  file: string,
): string[] {
  const out: string[] = [];
  content.split(/\r?\n/).forEach((line, i) => {
    for (const o of findForbidden(line, lang, negations, { key: file })) {
      out.push(formatOccurrence(file, `línea ${i + 1}`, o.word));
    }
  });
  return out;
}
