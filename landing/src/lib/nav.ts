// Modelos de vista del encabezado: enlaces de ancla, cambio de idioma y enlace al repositorio.
// Funciones puras sobre un diccionario i18n (sin importar JSON, sin DOM, sin Astro), de modo
// que las pruebas de node:test las ejecutan con fixtures. Los componentes aplican withBase().

import type { I18nDict } from './types.ts';
import { getPath } from './i18n.ts';
import { isHttpsUrl } from './release.ts';

function str(dict: I18nDict, path: string): string {
  const v = getPath(dict, path);
  if (v === undefined) throw new Error(`Clave i18n inexistente: ${path}`);
  return v;
}

export interface NavLink {
  /** Identificador de la sección destino (sin #). */
  id: string;
  href: string;
  label: string;
}

export type AnchorName = 'what' | 'how' | 'privacy' | 'try' | 'specs' | 'faq' | 'behind' | 'roadmap' | 'download';

const ANCHOR_KEYS = [
  ['how', 'nav.how'],
  ['privacy', 'nav.privacy'],
  ['download', 'nav.download'],
] as const;

/** Id de ancla de una sección en el idioma del diccionario (coherente con su encabezado). */
export function anchorId(dict: I18nDict, name: AnchorName): string {
  return str(dict, `anchors.${name}`);
}

/** Anclas del pie (D-L8), en el orden de R7.1: Cómo funciona, Privacidad, Descargar. */
export function navLinks(dict: I18nDict): NavLink[] {
  return ANCHOR_KEYS.map(([name, label]) => {
    const id = anchorId(dict, name);
    return { id, href: `#${id}`, label: str(dict, label) };
  });
}

export interface LangSwitch {
  /** Ruta sin `base`: "/" para español, "/en/" para inglés. */
  href: string;
  lang: string;
  /** Nombre nativo del idioma de destino (para pruebas y documentación). */
  name: string;
  /** Texto visible corto: EN o ES. */
  code: string;
  /** Nombre accesible completo, redactado en el idioma de destino. */
  label: string;
}

/** Enlace a la ruta equivalente del otro idioma. */
export function langSwitchView(dict: I18nDict): LangSwitch {
  const lang = str(dict, 'lang.targetLang');
  return {
    href: lang === 'en' ? '/en/' : '/',
    lang,
    name: str(dict, 'lang.targetName'),
    code: str(dict, 'lang.targetCode'),
    label: str(dict, 'lang.switchLabel'),
  };
}

export interface RepoLink {
  href: string;
  label: string;
  rel: string;
}

/** Enlace al repositorio solo con `repoUrl` https válida (R7.10, R7.11). */
export function repoLinkView(dict: I18nDict, repoUrl: string): RepoLink | null {
  if (!isHttpsUrl(repoUrl)) return null;
  return { href: repoUrl, label: str(dict, 'nav.repo'), rel: 'noopener noreferrer' };
}

/** "10 (API 29)" -> "10". Cadena vacía si no hay un número al principio. */
export function androidVersion(minAndroid: string): string {
  return /^\s*(\d+)/.exec(minAndroid)?.[1] ?? '';
}
