// Datos estructurados SoftwareApplication (Requisito 15.10, tarea 22.9). Función pura: solo devuelve
// un objeto JSON-LD cuando hay datos reales de la Release (versión, sistema operativo mínimo y URL);
// si faltan, devuelve null y la página no emite nada (nunca valoraciones ni métricas inventadas).
import type { ReleaseConfig } from './types.ts';
import { isHttpsUrl } from './release.ts';

export interface SoftwareApplicationLd {
  '@context': 'https://schema.org';
  '@type': 'SoftwareApplication';
  name: 'FUGA';
  applicationCategory: 'LifestyleApplication';
  operatingSystem: string;
  softwareVersion: string;
  url: string;
}

/** JSON-LD solo con datos reales de release.json; null si falta alguno (no se emite). */
export function softwareApplicationLd(release: ReleaseConfig): SoftwareApplicationLd | null {
  const version = release.version.trim();
  const os = release.minAndroid.trim();
  const url = release.releaseUrl;
  if (version === '' || os === '' || !isHttpsUrl(url)) return null;
  return {
    '@context': 'https://schema.org',
    '@type': 'SoftwareApplication',
    name: 'FUGA',
    applicationCategory: 'LifestyleApplication',
    operatingSystem: `Android ${os}`,
    softwareVersion: version,
    url,
  };
}
