import type { ReleaseConfig } from './types.ts';

/** Resultado de normalizar un campo opcional: valor válido, ausente (vacío) o inválido. */
export type FieldResult<T> =
  | { kind: 'valor'; value: T }
  | { kind: 'ausente' }
  | { kind: 'inválido'; reason: string };

/**
 * Una URL es válida solo si tiene esquema `https://` en minúsculas, un host no vacío,
 * ningún espacio ni carácter de control, y es analizable.
 */
export function isHttpsUrl(value: unknown): boolean {
  if (typeof value !== 'string') return false;
  if (/[\s\u0000-\u001f\u007f]/.test(value)) return false;
  if (!/^https:\/\/[^/?#\\]+/.test(value)) return false;
  try {
    const url = new URL(value);
    return url.protocol === 'https:' && url.hostname !== '';
  } catch {
    return false;
  }
}

/** Motivo legible por el que una URL no vacía es inválida. */
export function urlProblem(value: string): string {
  if (/\s/.test(value)) return 'contiene espacios';
  if (!/^https:\/\//.test(value)) return 'el esquema debe ser https://';
  return 'no es una URL analizable o no tiene host';
}

/** `sha256`: vacío = ausente; exactamente 64 caracteres hexadecimales = valor; otro = inválido. */
export function normalizeSha256(value: unknown): FieldResult<string> {
  if (value === undefined || value === null || value === '') return { kind: 'ausente' };
  if (typeof value !== 'string') return { kind: 'inválido', reason: 'debe ser una cadena' };
  if (/^[0-9a-fA-F]{64}$/.test(value)) return { kind: 'valor', value };
  return { kind: 'inválido', reason: 'debe tener exactamente 64 caracteres hexadecimales' };
}

/** `tamanoMB`: null/vacío = ausente; número finito mayor que 0 = valor; otro = inválido. */
export function normalizeSizeMB(value: unknown): FieldResult<number> {
  if (value === undefined || value === null || value === '') return { kind: 'ausente' };
  if (typeof value === 'number' && Number.isFinite(value) && value > 0) return { kind: 'valor', value };
  return { kind: 'inválido', reason: 'debe ser un número finito mayor que 0' };
}

const URL_FIELDS = ['apkUrl', 'releaseUrl', 'repoUrl', 'demoUrl', 'devpostUrl'] as const;

/**
 * Valida y normaliza Config_Release sin lanzar excepciones. Un campo con un valor no vacío
 * pero inválido se devuelve vacío (la Landing lo omite) y se lista en `errors`
 * con el campo y el motivo (el Verificador falla con esos mensajes).
 */
export function parseReleaseConfig(raw: unknown): { value: ReleaseConfig; errors: string[] } {
  const src = (typeof raw === 'object' && raw !== null ? raw : {}) as Record<string, unknown>;
  const errors: string[] = [];
  const value: ReleaseConfig = {
    version: '',
    fecha: '',
    apkUrl: '',
    releaseUrl: '',
    repoUrl: '',
    tamanoMB: null,
    sha256: '',
    minAndroid: '10 (API 29)',
    demoUrl: '',
    devpostUrl: '',
  };

  for (const field of ['version', 'minAndroid'] as const) {
    const v = src[field];
    if (typeof v === 'string' && v.trim() !== '') value[field] = v;
    else if (v !== undefined && v !== null && v !== '' && typeof v !== 'string') {
      errors.push(`${field}: debe ser una cadena`);
    }
  }

  const fecha = src.fecha;
  if (typeof fecha === 'string' && fecha !== '') {
    if (/^\d{4}-\d{2}-\d{2}$/.test(fecha) && !Number.isNaN(Date.parse(fecha))) value.fecha = fecha;
    else errors.push('fecha: debe ser una fecha ISO (YYYY-MM-DD)');
  } else if (fecha !== undefined && fecha !== null && fecha !== '') {
    errors.push('fecha: debe ser una cadena');
  }

  for (const field of URL_FIELDS) {
    const v = src[field];
    if (v === undefined || v === null || v === '') continue;
    if (isHttpsUrl(v)) value[field] = v as string;
    else errors.push(`${field}: ${typeof v === 'string' ? urlProblem(v) : 'debe ser una cadena'}`);
  }

  const sha = normalizeSha256(src.sha256);
  if (sha.kind === 'valor') value.sha256 = sha.value;
  else if (sha.kind === 'inválido') errors.push(`sha256: ${sha.reason}`);

  const size = normalizeSizeMB(src.tamanoMB);
  if (size.kind === 'valor') value.tamanoMB = size.value;
  else if (size.kind === 'inválido') errors.push(`tamanoMB: ${size.reason}`);

  return { value, errors };
}

export interface CtaState {
  enabled: boolean;
  /** Destino del enlace cuando está habilitado: siempre `releaseUrl`, nunca `apkUrl` (Requisito 12.5). */
  href: string | null;
}

/** El CTA está habilitado si y solo si `apkUrl` y `releaseUrl` son URLs https válidas. */
export function ctaState(config: Pick<ReleaseConfig, 'apkUrl' | 'releaseUrl'>): CtaState {
  const enabled = isHttpsUrl(config.apkUrl) && isHttpsUrl(config.releaseUrl);
  return { enabled, href: enabled ? config.releaseUrl : null };
}
