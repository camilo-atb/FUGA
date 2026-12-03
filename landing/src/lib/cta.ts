// Modelo de vista del CTA de descarga (Requisito 12). Funciones puras: se prueban con fixtures de
// Config_Release. Reutiliza la validación de release.ts: un dato inválido se trata como ausente.

import type { ReleaseConfig } from './types.ts';
import { ctaState, parseReleaseConfig, isHttpsUrl } from './release.ts';

export interface VerifyCommands {
  windows: string;
  unix: string;
}

export interface CtaView {
  state: 'proximamente' | 'habilitado';
  /** Destino del enlace habilitado: siempre releaseUrl, nunca apkUrl (R12.5). */
  href: string | null;
  rel: string;
  version?: string;
  sizeMB?: number;
  sha256?: string;
  /** Solo con huella válida (R12.9). */
  commands?: VerifyCommands;
  demoUrl?: string;
  devpostUrl?: string;
}

/** Comandos de verificación; el nombre de archivo sale de la versión publicada (fuga.apk si no hay versión). */
export function verifyCommands(version: string): VerifyCommands {
  const file = version === '' ? 'fuga.apk' : `fuga-${version}.apk`;
  return {
    windows: `Get-FileHash .\\${file} -Algorithm SHA256`,
    unix: `sha256sum ${file}`,
  };
}

export function ctaView(raw: ReleaseConfig): CtaView {
  const { value: release } = parseReleaseConfig(raw);
  const { enabled, href } = ctaState(release);
  const view: CtaView = {
    state: enabled ? 'habilitado' : 'proximamente',
    href,
    rel: 'noopener noreferrer',
  };
  // Demo y Devpost no dependen del estado del CTA (R12.10).
  if (isHttpsUrl(release.demoUrl)) view.demoUrl = release.demoUrl;
  if (isHttpsUrl(release.devpostUrl)) view.devpostUrl = release.devpostUrl;
  if (!enabled) return view;

  if (release.version !== '') view.version = release.version;
  if (release.tamanoMB !== null) view.sizeMB = release.tamanoMB;
  if (release.sha256 !== '') {
    view.sha256 = release.sha256;
    view.commands = verifyCommands(release.version);
  }
  return view;
}
