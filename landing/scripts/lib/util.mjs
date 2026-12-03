// Utilidades compartidas del Verificador. Node puro (node:fs, node:path); sin red.
import { readFileSync, readdirSync, existsSync, statSync } from 'node:fs';
import { join, resolve, relative, sep } from 'node:path';

/** Estados: PASS (aprobado), FAIL (fallido, obligatorio), PENDIENTE (informativo; no falla). */
export const result = (id, name, status, details = []) => ({ id, name, status, details });
export const pass = (id, name, details = []) => result(id, name, 'PASS', details);
export const fail = (id, name, details = []) => result(id, name, 'FAIL', details);
export const pending = (id, name, details = []) => result(id, name, 'PENDIENTE', details);
/** PASS si no hay problemas; FAIL con la lista de problemas si los hay. */
export const verdict = (id, name, problems, okDetails = []) =>
  problems.length > 0 ? fail(id, name, problems) : pass(id, name, okDetails);

export function createContext(landingDir) {
  const landing = resolve(landingDir);
  const repo = resolve(landing, '..');
  return {
    landingDir: landing,
    repoDir: repo,
    distDir: join(landing, 'dist'),
    srcDir: join(landing, 'src'),
    publicDir: join(landing, 'public'),
    dataDir: join(landing, 'src', 'data'),
    i18nDir: join(landing, 'src', 'i18n'),
    brandingDir: join(repo, 'branding'),
  };
}

export const exists = (p) => existsSync(p);
export const readText = (p) => readFileSync(p, 'utf8').replace(/^\uFEFF/, '');
export const readBytes = (p) => readFileSync(p);
export const fileSize = (p) => statSync(p).size;

/** Lee un JSON; si falta o es inválido devuelve `fallback` (la comprobación decide si eso es un fallo). */
export function readJson(p, fallback = undefined) {
  try {
    return JSON.parse(readText(p));
  } catch {
    return fallback;
  }
}

/** Rutas relativas (con `/`) de todos los archivos bajo `dir`, omitiendo directorios por nombre. */
export function walk(dir, skip = []) {
  const out = [];
  const visit = (current) => {
    let entries;
    try {
      entries = readdirSync(current, { withFileTypes: true });
    } catch {
      return;
    }
    for (const e of entries) {
      if (e.isDirectory()) {
        if (!skip.includes(e.name)) visit(join(current, e.name));
      } else if (e.isFile()) {
        out.push(relative(dir, join(current, e.name)).split(sep).join('/'));
      }
    }
  };
  visit(dir);
  return out.sort();
}

/** Páginas HTML de dist/: [{ rel, file, html, lang }]. */
export function loadPages(ctx) {
  return walk(ctx.distDir)
    .filter((f) => f.endsWith('.html'))
    .map((rel) => {
      const file = join(ctx.distDir, rel);
      const html = readText(file);
      const lang = /<html\b[^>]*\blang="([^"]*)"/i.exec(html)?.[1] ?? '';
      return { rel, file, html, lang };
    });
}

/** Archivos de dist/ con una extensión dada: [{ rel, file, text }]. */
export function loadDistText(ctx, ext) {
  return walk(ctx.distDir)
    .filter((f) => f.endsWith(ext))
    .map((rel) => ({ rel, file: join(ctx.distDir, rel), text: readText(join(ctx.distDir, rel)) }));
}

/** Resuelve una referencia de un HTML (`/_astro/x.css`) a un archivo de dist/ (tolera un `base`). */
export function resolveAsset(ctx, ref) {
  const clean = ref.split('#')[0].split('?')[0].replace(/^\/+/, '');
  const direct = join(ctx.distDir, clean);
  if (existsSync(direct) && statSync(direct).isFile()) return direct;
  const noBase = clean.split('/').slice(1).join('/');
  const alt = join(ctx.distDir, noBase);
  return noBase !== '' && existsSync(alt) && statSync(alt).isFile() ? alt : null;
}

/** Cuenta puntos de código Unicode. */
export const codePoints = (s) => [...s].length;
