import es from '../i18n/es.json';
import en from '../i18n/en.json';
import type { I18nDict } from './types.ts';
import { getPath } from './i18n.ts';

export type Lang = 'es' | 'en';

const dicts: Record<Lang, I18nDict> = { es: es as I18nDict, en: en as I18nDict };

export function getDict(lang: Lang): I18nDict {
  return dicts[lang];
}

/** Lee una cadena por ruta ("hero.h1"). Falla en la construcción si la clave no existe. */
export function t(lang: Lang, path: string): string {
  const value = getPath(dicts[lang], path);
  if (value === undefined) throw new Error(`Clave i18n inexistente: ${lang}:${path}`);
  return value;
}

/** Sustituye marcadores {nombre} en una cadena ya traducida (sin concatenar cadenas). */
export function fmt(text: string, vars: Record<string, string | number>): string {
  return text.replace(/\{([a-zA-Z]+)\}/g, (_m, k: string) => (k in vars ? String(vars[k]) : `{${k}}`));
}

/** Rutas por idioma: español en "/", inglés en "/en/". */
export function pathFor(lang: Lang): string {
  return lang === 'es' ? '/' : '/en/';
}
