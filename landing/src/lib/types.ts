/** Config_Release — landing/src/data/release.json (Requisito 12) */
export interface ReleaseConfig {
  version: string; // "" si no hay dato; ej. "1.0.0"
  fecha: string; // "" o fecha ISO (YYYY-MM-DD)
  apkUrl: string; // "" o URL https:// absoluta
  releaseUrl: string; // "" o URL https:// absoluta; destino real del CTA (12.5)
  repoUrl: string; // "" o URL https:// absoluta
  tamanoMB: number | null; // null si no hay dato; > 0 si lo hay
  sha256: string; // "" o 64 hex chars (0-9a-fA-F)
  minAndroid: string; // fijo: "10 (API 29)"
  demoUrl: string; // "" o URL https://
  devpostUrl: string; // "" o URL https://
}

/** Config_Medios — landing/src/data/media.json (Requisito 10) */
export interface MediaSlot {
  id: string; // identificador único, ej. "hero-inicio", "paso-1"
  tipo: 'captura' | 'foto';
  alt: { es: string; en: string };
  dia: string; // "" o ruta relativa a public/media/
  noche: string; // "" o ruta relativa a public/media/
}
export type MediaConfig = MediaSlot[];

/** Config_Contacto — landing/src/data/contact.json (Requisito 13.6) */
export interface ContactConfig {
  nombre: string; // "" si no hay dato
  portafolio: string; // "" o URL https://
  github: string; // "" o URL https://
  linkedin: string; // "" o URL https://
  correo: string; // "" o dirección de correo (sin mailto:)
}

/** Lista_Negaciones — landing/src/data/negations.json (Requisito 17.3) */
export interface NegationEntry {
  lang: 'es' | 'en';
  key: string; // clave i18n o nombre de componente donde aparece
  phrase: string; // frase exacta admitida, tal como aparece en el texto visible
}
export type NegationsConfig = NegationEntry[];

/** Diccionarios i18n: claves anidadas, hoja siempre string no vacía (Requisito 2.2-2.4) */
export type I18nDict = { [key: string]: string | I18nDict };
