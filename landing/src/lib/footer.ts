// Modelo de vista del pie de página (Requisito 13). Funciones puras: se prueban con fixtures.

import type { ContactConfig, ReleaseConfig } from './types.ts';
import { isHttpsUrl } from './release.ts';

export interface ContactItem {
  key: 'name' | 'portfolio' | 'github' | 'linkedin' | 'email';
  value: string;
  /** Enlace: https para portafolio, GitHub y LinkedIn; mailto: para el correo; null para el nombre. */
  href: string | null;
  /** `noopener noreferrer` en los enlaces externos (R13.11); el mailto no lo necesita. */
  rel?: string;
}

export interface FooterView {
  /** null = sin línea de licencia; href null = texto sin enlace. */
  license: { href: string | null } | null;
  version?: string;
  contact: ContactItem[];
}

const EMAIL = /^[^\s@<>"]+@[^\s@<>"]+\.[^\s@<>"]+$/;

export function footerView(input: {
  release: Pick<ReleaseConfig, 'version' | 'repoUrl'>;
  contact: ContactConfig;
  licenseExists: boolean;
}): FooterView {
  const { release, contact, licenseExists } = input;
  const repo = isHttpsUrl(release.repoUrl) ? release.repoUrl.replace(/\/+$/, '') : null;

  const items: ContactItem[] = [];
  const nombre = contact.nombre.trim();
  if (nombre !== '') items.push({ key: 'name', value: nombre, href: null });
  for (const [key, value] of [
    ['portfolio', contact.portafolio],
    ['github', contact.github],
    ['linkedin', contact.linkedin],
  ] as const) {
    if (isHttpsUrl(value)) items.push({ key, value, href: value, rel: 'noopener noreferrer' });
  }
  const correo = contact.correo.trim();
  if (EMAIL.test(correo)) items.push({ key: 'email', value: correo, href: `mailto:${correo}` });

  const view: FooterView = {
    license: licenseExists ? { href: repo ? `${repo}/blob/HEAD/LICENSE` : null } : null,
    contact: items,
  };
  if (release.version.trim() !== '') view.version = release.version.trim();
  return view;
}
